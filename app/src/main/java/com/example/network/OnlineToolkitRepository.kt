package com.example.network

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Dns
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class OnlineToolkitRepository {

    val defaultUserAgent = "LightToolbox/0.0.1.rc.02 (Android; OpenSource)"

    internal val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(7, TimeUnit.SECONDS)
        .readTimeout(9, TimeUnit.SECONDS)
        .writeTimeout(7, TimeUnit.SECONDS)
        .build()

    // Dedicated HTTP client for user-supplied URLs & redirects:
    // - followRedirects(false) so every hop is surfaced & inspected
    // - custom Dns validating resolved IP addresses are public
    internal val safeUserUrlClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(7, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .dns(object : Dns {
            override fun lookup(hostname: String): List<InetAddress> {
                val res = SafeUrlValidator.resolvePublicAddresses(hostname)
                return res.getOrElse { err ->
                    throw java.net.UnknownHostException(err.message ?: "Unsafe host")
                }
            }
        })
        .build()

    internal fun getString(url: String, acceptHeader: String = "application/json"): Result<String> {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", defaultUserAgent)
            .header("Accept", acceptHeader)
            .build()
        return runCatching {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("HTTP ${resp.code}")
                }
                resp.body?.string() ?: throw IllegalStateException("Empty response")
            }
        }
    }

    suspend fun fetchExchangeRates(base: String = "USD"): Result<ExchangeRateSnapshot> =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val cleanBase = base.uppercase().take(3)
            // Primary: open.er-api.com returns 160+ global currencies cleanly
            val erUrl = "https://open.er-api.com/v6/latest/$cleanBase"
            val primary = getString(erUrl).getOrNull()?.let {
                OnlinePayloadParsers.parseOpenErRatesJson(it, now)
            }
            if (primary != null) return@withContext Result.success(primary)

            // Fallback: Frankfurter (ECB)
            val frankfurterUrl = "https://api.frankfurter.dev/v1/latest?base=$cleanBase"
            val fallbackRes = getString(frankfurterUrl)
            val parsedFallback = fallbackRes.getOrNull()?.let {
                OnlinePayloadParsers.parseFrankfurterRatesJson(it, now)
            }
            if (parsedFallback != null) {
                Result.success(parsedFallback)
            } else {
                Result.failure(
                    fallbackRes.exceptionOrNull()
                        ?: IllegalStateException("无法获取实时汇率，请检查网络连接")
                )
            }
        }

    suspend fun fetchPublicIpInfo(targetHostOrIp: String = ""): Result<NetDiagIpInfo> =
        withContext(Dispatchers.IO) {
            val targetSuffix = if (targetHostOrIp.isBlank()) {
                ""
            } else {
                val cleanHost = SafeUrlValidator.validateSanitizedPingHost(targetHostOrIp)
                    .getOrElse { return@withContext Result.failure(it) }
                val resolvedIp = SafeUrlValidator.resolvePublicAddresses(cleanHost)
                    .getOrElse { return@withContext Result.failure(it) }
                    .first().hostAddress ?: cleanHost
                URLEncoder.encode(resolvedIp, "UTF-8")
            }

            val primary = getString("https://ipwho.is/$targetSuffix").getOrNull()?.let {
                OnlinePayloadParsers.parseIpWhoIsJson(it)
            }
            if (primary != null) return@withContext Result.success(primary)

            if (targetSuffix.isEmpty()) {
                val fallback = getString("https://api.ip.sb/geoip").getOrNull()?.let {
                    OnlinePayloadParsers.parseIpSbJson(it)
                }
                if (fallback != null) return@withContext Result.success(fallback)

                val ipOnly = getString("https://api.ipify.org?format=text", "text/plain").getOrNull()?.trim()
                if (!ipOnly.isNullOrBlank()) {
                    return@withContext Result.success(
                        NetDiagIpInfo(
                            ip = ipOnly,
                            country = "-",
                            region = "-",
                            city = "-",
                            isp = "公共出口网络",
                            source = "api.ipify.org"
                        )
                    )
                }
            }
            Result.failure(IllegalStateException("获取 IP 归属信息失败，请检查网络或目标地址"))
        }

    suspend fun pingHost(hostInput: String, port: Int = 443, label: String = hostInput): PingTargetResult =
        withContext(Dispatchers.IO) {
            if (port !in 1..65535) {
                return@withContext PingTargetResult(hostInput, port, label, null, "端口号无效", false)
            }
            val hostRes = SafeUrlValidator.validateSanitizedPingHost(hostInput)
            val cleanHost = hostRes.getOrElse { err ->
                return@withContext PingTargetResult(
                    host = hostInput,
                    port = port,
                    label = label,
                    rttMs = null,
                    statusText = err.message ?: "域名非法",
                    success = false
                )
            }
            val addrRes = SafeUrlValidator.resolvePublicAddresses(cleanHost)
            val targetAddr = addrRes.getOrElse { err ->
                return@withContext PingTargetResult(
                    host = cleanHost,
                    port = port,
                    label = label,
                    rttMs = null,
                    statusText = err.message ?: "解析失败",
                    success = false
                )
            }.first()

            val startNs = System.nanoTime()
            runCatching {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(targetAddr, port), 3500)
                }
            }.fold(
                onSuccess = {
                    val ms = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
                    PingTargetResult(
                        host = cleanHost,
                        port = port,
                        label = label,
                        rttMs = ms,
                        statusText = "${ms} ms (TCP:$port)",
                        success = true
                    )
                },
                onFailure = {
                    PingTargetResult(
                        host = cleanHost,
                        port = port,
                        label = label,
                        rttMs = null,
                        statusText = "超时 / 端口 $port 未开放",
                        success = false
                    )
                }
            )
        }

    suspend fun runDownloadSpeedTest(targetBytes: Int = 5_000_000): Result<SpeedTestResult> =
        withContext(Dispatchers.IO) {
            val clampedBytes = targetBytes.coerceIn(500_000, 10_000_000)
            val labelMb = String.format("%.0fMB", clampedBytes / 1_000_000.0)
            val candidates = listOf(
                "Cloudflare 测速节点 ($labelMb)" to "https://speed.cloudflare.com/__down?bytes=$clampedBytes",
                "Wikimedia 资源节点" to "https://upload.wikimedia.org/wikipedia/commons/3/3f/Fronalpstock_big.jpg"
            )
            for ((label, url) in candidates) {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", defaultUserAgent)
                    .header("Cache-Control", "no-store")
                    .build()
                val result = runCatching {
                    val t0 = System.nanoTime()
                    var totalBytes = 0L
                    client.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                        val source = resp.body?.source() ?: throw IllegalStateException("Empty body")
                        val buffer = ByteArray(16 * 1024)
                        val stream = source.inputStream()
                        while (true) {
                            val read = stream.read(buffer)
                            if (read <= 0) break
                            totalBytes += read
                            if (totalBytes >= clampedBytes + 1_000_000L) break
                        }
                    }
                    val elapsedMs = ((System.nanoTime() - t0) / 1_000_000L).coerceAtLeast(1L)
                    val mbps = (totalBytes * 8.0) / (elapsedMs / 1000.0) / 1_000_000.0
                    SpeedTestResult(
                        bytesRead = totalBytes,
                        elapsedMs = elapsedMs,
                        mbps = mbps,
                        nodeLabel = label
                    )
                }
                if (result.isSuccess && (result.getOrNull()?.bytesRead ?: 0L) > 50_000L) {
                    return@withContext result
                }
            }
            Result.failure(IllegalStateException("测速节点连接失败，请稍后重试"))
        }

    suspend fun fetchHitokoto(category: String = ""): Result<HitokotoQuote> =
        withContext(Dispatchers.IO) {
            val suffix = if (category.isBlank()) "" else "&c=${URLEncoder.encode(category, "UTF-8")}"
            val res = getString("https://v1.hitokoto.cn/?encode=json$suffix")
            val parsed = res.getOrNull()?.let { OnlinePayloadParsers.parseHitokotoJson(it) }
            if (parsed != null) Result.success(parsed)
            else Result.failure(res.exceptionOrNull() ?: IllegalStateException("获取每日一言失败"))
        }

    suspend fun fetchOnThisDay(
        month: Int,
        day: Int,
        feedType: String = "events",
        language: String = "zh"
    ): Result<List<OnThisDayEvent>> =
        withContext(Dispatchers.IO) {
            val mm = month.toString().padStart(2, '0')
            val dd = day.toString().padStart(2, '0')
            val safeType = if (feedType in setOf("events", "births", "deaths")) feedType else "events"
            val primaryHost = if (language == "en") "en.wikipedia.org" else "zh.wikipedia.org"
            val secondaryHost = if (language == "en") "zh.wikipedia.org" else "en.wikipedia.org"

            val primaryUrl = "https://$primaryHost/api/rest_v1/feed/onthisday/$safeType/$mm/$dd"
            val primaryRes = getString(primaryUrl)
            val primaryEvents = primaryRes.getOrNull()?.let {
                OnlinePayloadParsers.parseOnThisDayJson(it, language, safeType)
            }
            if (!primaryEvents.isNullOrEmpty()) return@withContext Result.success(primaryEvents)

            val secondaryUrl = "https://$secondaryHost/api/rest_v1/feed/onthisday/$safeType/$mm/$dd"
            val secRes = getString(secondaryUrl)
            val secLang = if (language == "en") "zh" else "en"
            val secEvents = secRes.getOrNull()?.let {
                OnlinePayloadParsers.parseOnThisDayJson(it, secLang, safeType)
            }
            if (!secEvents.isNullOrEmpty()) {
                Result.success(secEvents)
            } else {
                Result.failure(secRes.exceptionOrNull() ?: IllegalStateException("获取历史记录失败"))
            }
        }

    suspend fun expandUrlWithRedirects(
        rawUrl: String,
        maxHops: Int = 8,
        userAgentOverride: String? = null
    ): Result<UrlExpandResult> =
        withContext(Dispatchers.IO) {
            var currentUrl: HttpUrl = SafeUrlValidator.normalizeAndValidateHttpUrl(rawUrl)
                .getOrElse { return@withContext Result.failure(it) }

            val initial = currentUrl.toString()
            val hops = mutableListOf<UrlHopStep>()
            var pageTitle: String? = null
            var lastHeaders: List<Pair<String, String>> = emptyList()
            var warningNote: String? = null
            val limit = maxHops.coerceIn(1, 15)
            val ua = userAgentOverride?.takeIf { it.isNotBlank() } ?: defaultUserAgent

            for (step in 1..limit) {
                SafeUrlValidator.resolvePublicAddresses(currentUrl.host)
                    .getOrElse { err ->
                        return@withContext if (hops.isEmpty()) {
                            Result.failure(err)
                        } else {
                            Result.success(
                                UrlExpandResult(
                                    initialUrl = initial,
                                    finalUrl = currentUrl.toString(),
                                    hops = hops,
                                    pageTitle = pageTitle,
                                    responseHeaders = lastHeaders,
                                    warningNote = err.message
                                )
                            )
                        }
                    }

                val req = Request.Builder()
                    .url(currentUrl)
                    .header("User-Agent", ua)
                    .header("Accept", "text/html,application/xhtml+xml,*/*")
                    .build()

                val stepOutcome = runCatching {
                    safeUserUrlClient.newCall(req).execute().use { resp ->
                        val code = resp.code
                        lastHeaders = listOf("Server", "Content-Type", "Cache-Control", "Location")
                            .mapNotNull { h -> resp.header(h)?.let { h to it } }
                        val location = resp.header("Location")
                        val isRedirect = code in 300..399 && !location.isNullOrBlank()
                        if (isRedirect) {
                            val resolved = currentUrl.resolve(location)
                            hops.add(UrlHopStep(step, currentUrl.toString(), code, "重定向 ($code)"))
                            Pair(resolved, null)
                        } else {
                            val contentType = resp.header("Content-Type").orEmpty()
                            val title = if (contentType.contains("html", ignoreCase = true)) {
                                val bytes = resp.body?.source()?.let { src ->
                                    val peek = src.peek()
                                    val buf = ByteArray(48 * 1024)
                                    val read = peek.read(buf, 0, buf.size)
                                    if (read > 0) String(buf, 0, read, Charsets.UTF_8) else ""
                                }.orEmpty()
                                OnlinePayloadParsers.extractHtmlTitle(bytes)
                            } else null
                            hops.add(UrlHopStep(step, currentUrl.toString(), code, "终点状态 ($code)"))
                            Pair(null, title)
                        }
                    }
                }

                if (stepOutcome.isFailure) {
                    val errMsg = stepOutcome.exceptionOrNull()?.message ?: "请求中断"
                    return@withContext if (hops.isEmpty()) {
                        Result.failure(IllegalStateException("链接访问失败：$errMsg"))
                    } else {
                        Result.success(
                            UrlExpandResult(
                                initialUrl = initial,
                                finalUrl = currentUrl.toString(),
                                hops = hops,
                                pageTitle = pageTitle,
                                responseHeaders = lastHeaders,
                                warningNote = "在第 $step 跳中断：$errMsg"
                            )
                        )
                    }
                }

                val (nextUrl, title) = stepOutcome.getOrThrow()
                if (title != null) pageTitle = title
                if (nextUrl == null) {
                    break
                }
                if (nextUrl.scheme != "http" && nextUrl.scheme != "https") {
                    warningNote = "重定向目标协议不受支持（${nextUrl.scheme}），已停止跟踪"
                    break
                }
                if (step == limit) {
                    warningNote = "已达到最大跟踪跳数（$limit 跳）"
                }
                currentUrl = nextUrl
            }

            Result.success(
                UrlExpandResult(
                    initialUrl = initial,
                    finalUrl = currentUrl.toString(),
                    hops = hops,
                    pageTitle = pageTitle,
                    responseHeaders = lastHeaders,
                    warningNote = warningNote
                )
            )
        }

    suspend fun decodeBarcodeFromUri(context: Context, uri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, options)
                }
                var sampleSize = 1
                while (options.outWidth / sampleSize > 1600 || options.outHeight / sampleSize > 1600) {
                    sampleSize *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val bmp: Bitmap = context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, decodeOpts)
                } ?: throw IllegalStateException("无法读取所选图片")

                try {
                    val w = bmp.width
                    val h = bmp.height
                    val pixels = IntArray(w * h)
                    bmp.getPixels(pixels, 0, w, 0, 0, w, h)
                    val source = RGBLuminanceSource(w, h, pixels)
                    val binary = BinaryBitmap(HybridBinarizer(source))
                    val result = MultiFormatReader().decode(binary)
                    result.text ?: throw IllegalStateException("未识别到二维码内容")
                } finally {
                    bmp.recycle()
                }
            }
        }

    suspend fun lookupEnglishWord(word: String): Result<DictLookupResult> =
        withContext(Dispatchers.IO) {
            val clean = word.trim()
            if (clean.isBlank()) return@withContext Result.failure(IllegalArgumentException("请输入英文单词"))
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val res = getString("https://api.dictionaryapi.dev/api/v2/entries/en/$encoded")
            val parsed = res.getOrNull()?.let { OnlinePayloadParsers.parseDictionaryJson(it) }
            if (parsed != null) Result.success(parsed)
            else Result.failure(IllegalStateException("未查到单词「$clean」的英文词典释义"))
        }

    suspend fun translateText(text: String, langPair: String): Result<TranslateResult> =
        withContext(Dispatchers.IO) {
            val clean = text.trim()
            if (clean.isBlank()) return@withContext Result.failure(IllegalArgumentException("请输入需要翻译的文本"))
            val encodedText = URLEncoder.encode(clean.take(450), "UTF-8")
            val encodedPair = URLEncoder.encode(langPair, "UTF-8")
            val res = getString("https://api.mymemory.translated.net/get?q=$encodedText&langpair=$encodedPair")
            val parsed = res.getOrNull()?.let { OnlinePayloadParsers.parseMyMemoryJson(it, clean, langPair) }
            if (parsed != null) Result.success(parsed)
            else Result.failure(res.exceptionOrNull() ?: IllegalStateException("翻译服务暂时不可用，请重试"))
        }

    suspend fun searchWikipediaTitles(query: String, wikiLang: String = "zh"): Result<List<String>> =
        withContext(Dispatchers.IO) {
            val clean = query.trim()
            if (clean.isBlank()) return@withContext Result.success(emptyList())
            val safeLang = if (wikiLang in setOf("zh", "en", "ja", "fr", "de", "es")) wikiLang else "zh"
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val url = "https://$safeLang.wikipedia.org/w/api.php?action=opensearch&search=$encoded&limit=8&namespace=0&format=json"
            val res = getString(url)
            res.map { OnlinePayloadParsers.parseWikiOpenSearchJson(it) }
        }

    suspend fun lookupWikipedia(query: String, wikiLang: String = "zh"): Result<WikiSummaryResult> =
        withContext(Dispatchers.IO) {
            val clean = query.trim()
            if (clean.isBlank()) return@withContext Result.failure(IllegalArgumentException("请输入词条关键词"))
            val safeLang = if (wikiLang in setOf("zh", "en", "ja", "fr", "de", "es")) wikiLang else "zh"
            val encoded = URLEncoder.encode(clean.replace(' ', '_'), "UTF-8").replace("+", "%20")
            val primary = getString("https://$safeLang.wikipedia.org/api/rest_v1/page/summary/$encoded")
                .getOrNull()?.let { OnlinePayloadParsers.parseWikiSummaryJson(it) }
            if (primary != null) return@withContext Result.success(primary)

            val fallbackLang = if (safeLang == "en") "zh" else "en"
            val secondary = getString("https://$fallbackLang.wikipedia.org/api/rest_v1/page/summary/$encoded")
                .getOrNull()?.let { OnlinePayloadParsers.parseWikiSummaryJson(it) }
            if (secondary != null) Result.success(secondary)
            else Result.failure(IllegalStateException("未在维基百科找到「$clean」相关词条"))
        }
}
