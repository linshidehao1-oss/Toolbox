package com.example.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.net.URLEncoder

class OnlineAudioRepository(
    private val baseRepo: OnlineToolkitRepository
) {
    private val radioMirrors = listOf(
        "https://de1.api.radio-browser.info",
        "https://nl1.api.radio-browser.info",
        "https://at1.api.radio-browser.info"
    )

    suspend fun searchRadioStations(
        query: String = "",
        countryCode: String = "",
        tag: String = "",
        limit: Int = 30
    ): Result<List<RadioStationItem>> = withContext(Dispatchers.IO) {
        val params = mutableListOf(
            "hidebroken=true",
            "order=votes",
            "reverse=true",
            "limit=${limit.coerceIn(10, 50)}"
        )
        val cleanQuery = query.trim()
        val cleanCountry = countryCode.trim().uppercase()
        val cleanTag = tag.trim().lowercase()
        if (cleanQuery.isNotBlank()) {
            params.add("name=${URLEncoder.encode(cleanQuery, "UTF-8")}")
        }
        if (cleanCountry.isNotBlank()) {
            params.add("countrycode=${URLEncoder.encode(cleanCountry, "UTF-8")}")
        }
        if (cleanTag.isNotBlank()) {
            params.add("tag=${URLEncoder.encode(cleanTag, "UTF-8")}")
        }
        val path = "/json/stations/search?${params.joinToString("&")}"

        var lastError: Throwable? = null
        for (mirror in radioMirrors) {
            val res = baseRepo.getString("$mirror$path")
            val body = res.getOrNull()
            if (body != null) {
                val parsed = OnlineAudioParsers.parseRadioBrowserJson(body)
                return@withContext Result.success(parsed)
            } else {
                lastError = res.exceptionOrNull()
            }
        }
        Result.failure(lastError ?: IllegalStateException("全球电台服务暂时不可达，请稍后重试"))
    }

    suspend fun searchPodcastShows(
        query: String,
        country: String = "cn",
        limit: Int = 20
    ): Result<List<PodcastShowItem>> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isEmpty()) return@withContext Result.success(emptyList())
        val enc = URLEncoder.encode(clean, "UTF-8")
        val cleanCountry = country.lowercase().ifBlank { "cn" }
        val url = "https://itunes.apple.com/search?media=podcast&entity=podcast&country=$cleanCountry&limit=${limit.coerceIn(5, 30)}&term=$enc"
        baseRepo.getString(url).mapCatching { body ->
            OnlineAudioParsers.parseItunesPodcastSearchJson(body)
        }
    }

    suspend fun fetchPodcastEpisodes(
        feedUrl: String,
        fallbackShowTitle: String = "播客节目"
    ): Result<Pair<String, List<PodcastEpisodeItem>>> = withContext(Dispatchers.IO) {
        val candidates = buildList {
            val trimmed = feedUrl.trim()
            if (trimmed.startsWith("http://", ignoreCase = true)) {
                add("https://" + trimmed.substring(7))
            }
            add(trimmed)
        }.distinct()

        var lastError: Throwable? = null
        for (candidate in candidates) {
            val res = fetchPodcastEpisodesSingle(candidate, fallbackShowTitle)
            if (res.isSuccess) {
                val (title, eps) = res.getOrThrow()
                if (eps.isNotEmpty() || candidate == candidates.last()) {
                    return@withContext res
                }
            } else {
                lastError = res.exceptionOrNull()
            }
        }
        Result.failure(lastError ?: IllegalStateException("拉取播客单集失败"))
    }

    private fun fetchPodcastEpisodesSingle(
        feedUrl: String,
        fallbackShowTitle: String
    ): Result<Pair<String, List<PodcastEpisodeItem>>> {
        val validUrl = SafeUrlValidator.normalizeAndValidateHttpUrl(feedUrl)
            .getOrElse { return Result.failure(it) }
        val req = Request.Builder()
            .url(validUrl)
            .header("User-Agent", baseRepo.defaultUserAgent)
            .header("Accept", "application/rss+xml, application/atom+xml, application/xml, text/xml;q=0.9, */*;q=0.8")
            .build()
        return runCatching {
            var currentUrl = validUrl
            // Follow up to 4 public redirects safely
            for (hop in 0..4) {
                val hopReq = req.newBuilder().url(currentUrl).build()
                baseRepo.safeUserUrlClient.newCall(hopReq).execute().use { resp ->
                    if (resp.code in listOf(301, 302, 303, 307, 308)) {
                        val loc = resp.header("Location")
                            ?: throw IllegalStateException("播客源重定向地址无效")
                        val resolved = currentUrl.resolve(loc)?.toString()
                            ?: throw IllegalStateException("播客源重定向地址无效")
                        currentUrl = SafeUrlValidator.normalizeAndValidateHttpUrl(resolved)
                            .getOrThrow()
                    } else if (resp.isSuccessful) {
                        val raw = resp.body?.string() ?: throw IllegalStateException("播客 RSS 内容为空")
                        val body = raw.take(1_800_000)
                        return@runCatching OnlineAudioParsers.parsePodcastRssXml(body, fallbackShowTitle)
                    } else {
                        throw IllegalStateException("拉取播客单集失败 (HTTP ${resp.code})")
                    }
                }
            }
            throw IllegalStateException("播客 RSS 重定向次数过多")
        }
    }
}

