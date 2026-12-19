package com.example.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.EventListener
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URLEncoder
import java.security.cert.X509Certificate
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLSocketFactory

class OnlinePhase2Repository(
    private val baseRepo: OnlineToolkitRepository
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaTypeOrNull()

    suspend fun fetchExchangeHistory(
        base: String,
        target: String,
        days: Int = 30
    ): Result<List<ExchangeHistoryPoint>> = withContext(Dispatchers.IO) {
        val cleanBase = base.uppercase().take(3)
        val cleanTarget = target.uppercase().take(3)
        if (cleanBase == cleanTarget) {
            return@withContext Result.success(emptyList())
        }
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        val end = fmt.format(cal.time)
        cal.add(Calendar.DAY_OF_YEAR, -days.coerceIn(7, 180))
        val start = fmt.format(cal.time)
        val url = "https://api.frankfurter.dev/v1/$start..$end?base=$cleanBase&symbols=$cleanTarget"
        baseRepo.getString(url).mapCatching { body ->
            OnlinePhase2Parsers.parseFrankfurterHistoryJson(body, cleanTarget)
        }
    }

    suspend fun probeNodeDetailed(
        rawHost: String,
        port: Int = 443,
        label: String = rawHost
    ): DetailedNodeProbe = withContext(Dispatchers.IO) {
        val cleanHost = SafeUrlValidator.validateSanitizedPingHost(rawHost)
            .getOrElse { err ->
                return@withContext DetailedNodeProbe(label, rawHost, port, false, null, null, null, null, err.message ?: "非法主机")
            }

        val dnsStart = System.nanoTime()
        val ipRes = SafeUrlValidator.resolvePublicAddresses(cleanHost)
        val dnsMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - dnsStart)
        val address = ipRes.getOrElse { err ->
            return@withContext DetailedNodeProbe(label, cleanHost, port, false, dnsMs, null, null, null, err.message ?: "DNS 解析失败")
        }.firstOrNull()
            ?: return@withContext DetailedNodeProbe(label, cleanHost, port, false, dnsMs, null, null, null, "无可用公网 IP")

        val tcpStart = System.nanoTime()
        var tcpMs: Long? = null
        var tlsMs: Long? = null
        var ttfbMs: Long? = null
        val ok = runCatching {
            Socket().use { sock ->
                sock.connect(InetSocketAddress(address, port), 3500)
                tcpMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - tcpStart)
            }
            if (port == 443 || port == 8443) {
                val tlsStart = System.nanoTime()
                val req = Request.Builder()
                    .url("https://$cleanHost${if (port != 443) ":$port" else ""}/")
                    .head()
                    .header("User-Agent", baseRepo.defaultUserAgent)
                    .build()
                baseRepo.safeUserUrlClient.newCall(req).execute().use { resp ->
                    val elapsed = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - tlsStart)
                    ttfbMs = elapsed
                    tlsMs = (elapsed / 2L).coerceAtLeast(1L)
                    resp.code
                }
            }
        }.isSuccess

        DetailedNodeProbe(
            label = label,
            host = cleanHost,
            port = port,
            reachable = ok,
            dnsMs = dnsMs,
            tcpMs = tcpMs,
            tlsMs = tlsMs,
            ttfbMs = ttfbMs,
            note = if (ok) "公网可达" else "连接超时或端口未开放"
        )
    }

    suspend fun probeAllNodesParallel(
        targets: List<Triple<String, String, Int>>
    ): List<DetailedNodeProbe> = coroutineScope {
        targets.map { (label, host, port) ->
            async { probeNodeDetailed(host, port, label) }
        }.awaitAll().sortedWith(compareBy<DetailedNodeProbe> { !it.reachable }.thenBy { it.tcpMs ?: Long.MAX_VALUE })
    }

    suspend fun executeHttpClientRequest(
        method: String,
        rawUrl: String,
        customHeaders: List<Pair<String, String>>,
        bodyText: String
    ): Result<HttpClientResponse> = withContext(Dispatchers.IO) {
        val validUrl = SafeUrlValidator.normalizeAndValidateHttpUrl(rawUrl)
            .getOrElse { return@withContext Result.failure(it) }

        var dnsStartNs = 0L
        var dnsMs = 0L
        var tcpStartNs = 0L
        var tcpMs = 0L
        var tlsStartNs = 0L
        var tlsMs = 0L
        var reqStartNs = 0L
        var ttfbMs = 0L

        val listener = object : EventListener() {
            override fun callStart(call: Call) { reqStartNs = System.nanoTime() }
            override fun dnsStart(call: Call, domainName: String) { dnsStartNs = System.nanoTime() }
            override fun dnsEnd(call: Call, domainName: String, inetAddressList: List<InetAddress>) {
                dnsMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - dnsStartNs)
            }
            override fun connectStart(call: Call, inetSocketAddress: InetSocketAddress, proxy: java.net.Proxy) {
                tcpStartNs = System.nanoTime()
            }
            override fun secureConnectStart(call: Call) {
                tlsStartNs = System.nanoTime()
            }
            override fun secureConnectEnd(call: Call, handshake: okhttp3.Handshake?) {
                tlsMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - tlsStartNs)
            }
            override fun connectEnd(call: Call, inetSocketAddress: InetSocketAddress, proxy: java.net.Proxy, protocol: okhttp3.Protocol?) {
                tcpMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - tcpStartNs)
            }
            override fun responseHeadersStart(call: Call) {
                if (reqStartNs > 0L) ttfbMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - reqStartNs)
            }
        }

        val timedClient = baseRepo.safeUserUrlClient.newBuilder()
            .eventListener(listener)
            .build()

        val upperMethod = method.uppercase()
        val requestBody = if (upperMethod in listOf("POST", "PUT", "PATCH")) {
            bodyText.toRequestBody(jsonMediaType)
        } else null

        val builder = Request.Builder()
            .url(validUrl)
            .method(upperMethod, requestBody)
            .header("User-Agent", baseRepo.defaultUserAgent)

        customHeaders.forEach { (k, v) ->
            val ck = k.trim()
            val cv = v.trim()
            if (ck.isNotBlank() && cv.isNotBlank()) {
                runCatching { builder.header(ck, cv) }
            }
        }

        runCatching {
            val totalStart = System.nanoTime()
            timedClient.newCall(builder.build()).execute().use { resp ->
                val rawBytes = resp.body?.bytes() ?: ByteArray(0)
                val totalMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - totalStart)
                val limitedText = rawBytes.take(120_000).toByteArray().toString(Charsets.UTF_8)
                val headers = resp.headers.names().take(30).map { name ->
                    name to (resp.headers[name] ?: "")
                }
                HttpClientResponse(
                    url = validUrl.toString(),
                    method = upperMethod,
                    statusCode = resp.code,
                    statusMessage = resp.message.ifBlank { "OK" },
                    headers = headers,
                    body = OnlinePhase2Parsers.formatPrettyJson(limitedText),
                    timings = HttpStageTimings(
                        dnsMs = dnsMs,
                        tcpMs = tcpMs,
                        tlsMs = tlsMs,
                        ttfbMs = if (ttfbMs > 0L) ttfbMs else totalMs,
                        totalMs = totalMs
                    ),
                    byteCount = rawBytes.size
                )
            }
        }
    }

    suspend fun inspectSslAndHeaders(rawInput: String): Result<SslCheckResult> = withContext(Dispatchers.IO) {
        val cleanHost = SafeUrlValidator.validateSanitizedPingHost(rawInput)
            .getOrElse { return@withContext Result.failure(it) }
        val url = "https://$cleanHost/"
        SafeUrlValidator.resolvePublicAddresses(cleanHost)
            .getOrElse { return@withContext Result.failure(it) }

        val req = Request.Builder()
            .url(url)
            .get()
            .header("User-Agent", baseRepo.defaultUserAgent)
            .build()

        runCatching {
            baseRepo.safeUserUrlClient.newCall(req).execute().use { resp ->
                val handshake = resp.handshake
                    ?: throw IllegalStateException("该站点未使用 HTTPS 或未返回 TLS 握手信息")
                val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                val nowMs = System.currentTimeMillis()
                val certs = handshake.peerCertificates.filterIsInstance<X509Certificate>().map { cert ->
                    val expiryMs = cert.notAfter.time
                    val daysLeft = TimeUnit.MILLISECONDS.toDays(expiryMs - nowMs)
                    val sans = runCatching {
                        cert.subjectAlternativeNames?.mapNotNull { entry ->
                            entry.getOrNull(1)?.toString()
                        }.orEmpty()
                    }.getOrDefault(emptyList()).take(12)
                    CertSummary(
                        subject = cert.subjectX500Principal.name,
                        issuer = cert.issuerX500Principal.name,
                        validFrom = dateFmt.format(cert.notBefore),
                        validUntil = dateFmt.format(cert.notAfter),
                        daysRemaining = daysLeft,
                        sanDomains = sans
                    )
                }
                val expectedHeaders = listOf(
                    "strict-transport-security",
                    "content-security-policy",
                    "x-frame-options",
                    "x-content-type-options",
                    "referrer-policy"
                )
                val checks = expectedHeaders.map { hName ->
                    val value = resp.headers[hName]
                    SecurityHeaderCheck(hName, !value.isNullOrBlank(), value)
                }
                SslCheckResult(
                    host = cleanHost,
                    tlsVersion = handshake.tlsVersion.javaName,
                    cipherSuite = handshake.cipherSuite.javaName,
                    httpStatusCode = resp.code,
                    certificates = certs,
                    securityHeaders = checks
                )
            }
        }
    }

    suspend fun lookupFoodByBarcode(barcode: String): Result<FoodProductInfo> = withContext(Dispatchers.IO) {
        val clean = barcode.trim().filter { it.isDigit() }
        if (clean.length < 4) return@withContext Result.failure(IllegalArgumentException("请输入有效食品条形码"))
        val url = "https://world.openfoodfacts.org/api/v2/product/$clean.json"
        baseRepo.getString(url).mapCatching { body ->
            OnlinePhase2Parsers.parseOpenFoodFactsProductJson(body)
                ?: throw IllegalStateException("未在 Open Food Facts 数据库找到该条形码商品")
        }
    }

    suspend fun searchFoodByKeyword(query: String): Result<List<FoodProductInfo>> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isBlank()) return@withContext Result.failure(IllegalArgumentException("请输入食品关键词"))
        val enc = URLEncoder.encode(clean, "UTF-8")
        val url = "https://world.openfoodfacts.org/cgi/search.pl?search_terms=$enc&search_simple=1&action=process&json=1&page_size=12"
        baseRepo.getString(url).map { body ->
            OnlinePhase2Parsers.parseOpenFoodFactsSearchJson(body)
        }
    }

    internal val restCountriesFieldsQuery =
        "name,cca2,flag,capital,region,population,area,idd,currencies,languages"

    @Volatile
    private var cachedAllCountries: List<CountryWikiInfo>? = null

    private val countriesClient by lazy {
        baseRepo.client.newBuilder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    private fun fetchCountriesBody(url: String): Result<String> {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", baseRepo.defaultUserAgent)
            .header("Accept", "application/json")
            .build()
        return runCatching {
            countriesClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("HTTP ${resp.code}")
                }
                resp.body?.string() ?: throw IllegalStateException("返回内容为空")
            }
        }
    }

    suspend fun searchCountries(query: String): Result<List<CountryWikiInfo>> = withContext(Dispatchers.IO) {
        val clean = query.trim()

        // Serve immediately from in-memory cache if full dataset already loaded
        cachedAllCountries?.takeIf { it.isNotEmpty() }?.let { cached ->
            return@withContext Result.success(OnlinePhase2Parsers.filterCountries(cached, clean))
        }

        // 1. Try full open-source country datasets (includes Chinese translations, driving side, area, dialing codes)
        val fullDatasetUrls = listOf(
            "https://cdn.jsdelivr.net/gh/mledoze/countries@master/countries.json",
            "https://raw.githubusercontent.com/mledoze/countries/master/countries.json",
            "https://restcountries.com/v3.1/all?fields=$restCountriesFieldsQuery"
        )
        var lastError: Throwable? = null
        for (url in fullDatasetUrls) {
            val res = fetchCountriesBody(url)
            if (res.isSuccess) {
                val parsedRes = OnlinePhase2Parsers.parseRestCountriesJsonResult(res.getOrThrow())
                if (parsedRes.isSuccess) {
                    val list = parsedRes.getOrThrow()
                    if (list.isNotEmpty()) {
                        cachedAllCountries = list
                        return@withContext Result.success(OnlinePhase2Parsers.filterCountries(list, clean))
                    }
                } else {
                    lastError = parsedRes.exceptionOrNull()
                }
            } else {
                lastError = res.exceptionOrNull()
            }
        }

        // 2. If user entered a specific keyword, also try targeted REST Countries search endpoints
        if (clean.isNotBlank()) {
            val hasCjk = clean.any { ch -> Character.UnicodeScript.of(ch.code) == Character.UnicodeScript.HAN }
            val enc = URLEncoder.encode(clean, "UTF-8").replace("+", "%20")
            val candidates = if (hasCjk) {
                listOf(
                    "https://restcountries.com/v3.1/translation/$enc?fields=$restCountriesFieldsQuery",
                    "https://restcountries.com/v3.1/name/$enc?fields=$restCountriesFieldsQuery"
                )
            } else {
                listOf(
                    "https://restcountries.com/v3.1/name/$enc?fields=$restCountriesFieldsQuery",
                    "https://restcountries.com/v3.1/translation/$enc?fields=$restCountriesFieldsQuery"
                )
            }
            for (url in candidates) {
                val res = fetchCountriesBody(url)
                if (res.isSuccess) {
                    val parsedRes = OnlinePhase2Parsers.parseRestCountriesJsonResult(res.getOrThrow())
                    if (parsedRes.isSuccess) {
                        val list = parsedRes.getOrThrow()
                        if (list.isNotEmpty()) {
                            return@withContext Result.success(OnlinePhase2Parsers.filterCountries(list, clean))
                        }
                    } else {
                        lastError = parsedRes.exceptionOrNull()
                    }
                } else {
                    lastError = res.exceptionOrNull()
                }
            }
        }

        val errDetail = lastError?.message ?: "连接失败"
        Result.failure(
            IllegalStateException("国家百科数据源连接失败（$errDetail）。请检查网络或代理设置后重试")
        )
    }

    suspend fun fetchRssFeed(rawUrl: String): Result<List<RssArticleItem>> = withContext(Dispatchers.IO) {
        val validUrl = SafeUrlValidator.normalizeAndValidateHttpUrl(rawInput = rawUrl)
            .getOrElse { return@withContext Result.failure(it) }

        val req = Request.Builder()
            .url(validUrl)
            .header("User-Agent", baseRepo.defaultUserAgent)
            .header("Accept", "application/rss+xml, application/atom+xml, application/xml, text/xml;q=0.9, */*;q=0.8")
            .build()

        runCatching {
            val safeFollowClient = baseRepo.safeUserUrlClient.newBuilder()
                .followRedirects(true)
                .followSslRedirects(true)
                .build()
            safeFollowClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                val finalValid = SafeUrlValidator.normalizeAndValidateHttpUrl(resp.request.url.toString())
                    .getOrElse { throw it }
                if (finalValid.host.isBlank()) throw IllegalStateException("非法跳转地址")
                val xml = resp.body?.string() ?: throw IllegalStateException("订阅源返回空内容")
                val items = OnlinePhase2Parsers.parseRssOrAtomXml(xml)
                if (items.isEmpty()) throw IllegalStateException("未解析到 RSS/Atom 文章条目")
                items
            }
        }
    }

    suspend fun searchArxivPapers(query: String, category: String = ""): Result<List<ArxivPaperItem>> =
        withContext(Dispatchers.IO) {
            val clean = query.trim()
            if (clean.isBlank()) return@withContext Result.failure(IllegalArgumentException("请输入检索关键词"))
            val searchExpr = if (category.isBlank()) {
                "all:$clean"
            } else {
                "cat:$category AND all:$clean"
            }
            val enc = URLEncoder.encode(searchExpr, "UTF-8")
            val url = "https://export.arxiv.org/api/query?search_query=$enc&start=0&max_results=12&sortBy=relevance&sortOrder=descending"
            baseRepo.getString(url, "application/atom+xml, application/xml").map { xml ->
                OnlinePhase2Parsers.parseArxivAtomXml(xml)
            }
        }

    suspend fun queryOsvVulnerabilities(
        ecosystem: String,
        packageName: String,
        version: String? = null
    ): Result<List<OsvVulnItem>> = withContext(Dispatchers.IO) {
        val osvEco = when (ecosystem) {
            "npm" -> "npm"
            "PyPI" -> "PyPI"
            "Maven" -> "Maven"
            else -> ecosystem
        }
        val cleanPkg = packageName.trim()
        if (cleanPkg.isBlank()) return@withContext Result.failure(IllegalArgumentException("缺少包名"))
        val safePkg = cleanPkg.replace("\"", "")
        val verField = version?.trim()?.takeIf { it.isNotBlank() && it != "-" }
            ?.let { ",\"version\":\"${it.replace("\"", "")}\"" }
            .orEmpty()
        val payload = "{\"package\":{\"name\":\"$safePkg\",\"ecosystem\":\"$osvEco\"}$verField}"
        val req = Request.Builder()
            .url("https://api.osv.dev/v1/query")
            .post(payload.toRequestBody(jsonMediaType))
            .header("User-Agent", baseRepo.defaultUserAgent)
            .build()
        runCatching {
            baseRepo.client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                val body = resp.body?.string() ?: "{}"
                OnlinePhase2Parsers.parseOsvQueryJson(body)
            }
        }
    }

    suspend fun searchItunesTracks(query: String, country: String = "cn"): Result<List<MusicTrackItem>> =
        withContext(Dispatchers.IO) {
            val clean = query.trim()
            if (clean.isBlank()) return@withContext Result.failure(IllegalArgumentException("请输入歌曲或歌手名"))
            val enc = URLEncoder.encode(clean, "UTF-8")
            val url = "https://itunes.apple.com/search?term=$enc&media=music&entity=song&country=$country&limit=20"
            baseRepo.getString(url).map { body ->
                OnlinePhase2Parsers.parseItunesSearchJson(body)
            }
        }

    suspend fun fetchHackerNewsStories(
        board: String = "topstories",
        limit: Int = 20,
        offset: Int = 0
    ): Result<List<HnStoryItem>> =
        withContext(Dispatchers.IO) {
            val cleanBoard = when (board) {
                "topstories", "beststories", "newstories", "showstories", "askstories" -> board
                else -> "topstories"
            }
            val idsRes = baseRepo.getString("https://hacker-news.firebaseio.com/v0/$cleanBoard.json")
            val ids = idsRes.getOrElse { return@withContext Result.failure(it) }
                .let { OnlinePhase2Parsers.parseHnIdList(it).drop(offset.coerceAtLeast(0)).take(limit) }
            val stories = coroutineScope {
                ids.map { id ->
                    async {
                        baseRepo.getString("https://hacker-news.firebaseio.com/v0/item/$id.json")
                            .getOrNull()
                            ?.let { OnlinePhase2Parsers.parseHnStoryJson(it) }
                    }
                }.awaitAll().filterNotNull()
            }
            Result.success(stories)
        }

    suspend fun fetchHackerNewsComments(kidIds: List<Long>): List<HnCommentItem> =
        withContext(Dispatchers.IO) {
            coroutineScope {
                kidIds.take(12).map { id ->
                    async {
                        baseRepo.getString("https://hacker-news.firebaseio.com/v0/item/$id.json")
                            .getOrNull()
                            ?.let { OnlinePhase2Parsers.parseHnCommentJson(it) }
                    }
                }.awaitAll().filterNotNull()
            }
        }

    suspend fun fetchHackerNewsCommentThreads(
        kidIds: List<Long>,
        maxTop: Int = 12,
        maxRepliesPerTop: Int = 3
    ): List<HnCommentThread> = withContext(Dispatchers.IO) {
        coroutineScope {
            val topComments = kidIds.take(maxTop).map { id ->
                async {
                    baseRepo.getString("https://hacker-news.firebaseio.com/v0/item/$id.json")
                        .getOrNull()
                        ?.let { OnlinePhase2Parsers.parseHnCommentJson(it) }
                }
            }.awaitAll().filterNotNull()

            topComments.map { comment ->
                async {
                    val replies = comment.kids.take(maxRepliesPerTop).map { replyId ->
                        async {
                            baseRepo.getString("https://hacker-news.firebaseio.com/v0/item/$replyId.json")
                                .getOrNull()
                                ?.let { OnlinePhase2Parsers.parseHnCommentJson(it) }
                        }
                    }.awaitAll().filterNotNull()
                    HnCommentThread(comment = comment, replies = replies)
                }
            }.awaitAll()
        }
    }

    suspend fun fetchIssPosition(): Result<IssPositionInfo> = withContext(Dispatchers.IO) {
        baseRepo.getString("https://api.wheretheiss.at/v1/satellites/25544").mapCatching { body ->
            OnlinePhase2Parsers.parseIssPositionJson(body)
                ?: throw IllegalStateException("空间站坐标解析失败")
        }
    }

    suspend fun fetchUpcomingLaunches(): Result<List<SpaceLaunchItem>> = withContext(Dispatchers.IO) {
        val url = "https://lldev.thespacedevs.com/2.2.0/launch/upcoming/?limit=10&mode=detailed"
        baseRepo.getString(url).map { body ->
            OnlinePhase2Parsers.parseSpaceDevsLaunchesJson(body)
        }
    }
}
