package com.example.network

import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.w3c.dom.Element
import org.w3c.dom.Node
import org.xml.sax.InputSource
import java.io.StringReader
import javax.xml.parsers.DocumentBuilderFactory

@Serializable
data class RadioStationItem(
    val id: String,
    val name: String,
    val streamUrl: String,
    val country: String = "",
    val countryCode: String = "",
    val tags: String = "",
    val codec: String = "",
    val bitrateKbps: Int = 0,
    val votes: Int = 0
)

@Serializable
data class PodcastShowItem(
    val id: String,
    val title: String,
    val author: String,
    val feedUrl: String,
    val genre: String = "",
    val episodeCount: Int = 0
)

data class PodcastEpisodeItem(
    val id: String,
    val title: String,
    val showTitle: String,
    val audioUrl: String,
    val pubDate: String,
    val durationSec: Int,
    val summary: String
)

object OnlineAudioParsers {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun parseRadioBrowserJson(body: String): List<RadioStationItem> = runCatching {
        val arr = json.parseToJsonElement(body).jsonArray
        val seenUrls = mutableSetOf<String>()
        arr.mapNotNull { el ->
            val obj = el.jsonObject
            val rawName = obj["name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val stream = obj["url_resolved"]?.jsonPrimitive?.contentOrNull?.trim()
                ?.takeIf { it.startsWith("http") }
                ?: obj["url"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.startsWith("http") }
                ?: return@mapNotNull null
            if (rawName.isBlank()) return@mapNotNull null
            // ExoPlayer with media3-exoplayer-hls supports .m3u8 natively; skip only .pls text playlists
            if (stream.lowercase().endsWith(".pls")) {
                return@mapNotNull null
            }
            if (!seenUrls.add(stream)) return@mapNotNull null
            val id = obj["stationuuid"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: stream.hashCode().toString()
            val country = obj["country"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val countryCode = obj["countrycode"]?.jsonPrimitive?.contentOrNull.orEmpty().uppercase()
            val tags = obj["tags"]?.jsonPrimitive?.contentOrNull.orEmpty()
                .split(',')
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .take(3)
                .joinToString(" · ")
            val codec = obj["codec"]?.jsonPrimitive?.contentOrNull.orEmpty().uppercase()
            val bitrate = obj["bitrate"]?.jsonPrimitive?.intOrNull ?: 0
            val votes = obj["votes"]?.jsonPrimitive?.intOrNull ?: 0
            RadioStationItem(
                id = id,
                name = rawName.take(80),
                streamUrl = stream,
                country = country,
                countryCode = countryCode,
                tags = tags,
                codec = codec,
                bitrateKbps = bitrate,
                votes = votes
            )
        }.sortedWith(
            compareByDescending<RadioStationItem> { it.streamUrl.startsWith("https://", ignoreCase = true) }
                .thenByDescending { it.votes }
                .thenByDescending { it.bitrateKbps }
        )
    }.getOrDefault(emptyList())

    fun parseItunesPodcastSearchJson(body: String): List<PodcastShowItem> = runCatching {
        val results = json.parseToJsonElement(body).jsonObject["results"]?.jsonArray
            ?: return@runCatching emptyList()
        val seenFeeds = mutableSetOf<String>()
        results.mapNotNull { el ->
            val obj = el.jsonObject
            val feedUrl = obj["feedUrl"]?.jsonPrimitive?.contentOrNull?.trim()
                ?.takeIf { it.startsWith("http") } ?: return@mapNotNull null
            if (!seenFeeds.add(feedUrl)) return@mapNotNull null
            val title = obj["collectionName"]?.jsonPrimitive?.contentOrNull?.trim()
                ?: obj["trackName"]?.jsonPrimitive?.contentOrNull?.trim()
                ?: return@mapNotNull null
            val author = obj["artistName"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty().ifBlank { "播客节目" }
            val genre = obj["primaryGenreName"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val count = obj["trackCount"]?.jsonPrimitive?.intOrNull ?: 0
            val id = obj["collectionId"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: feedUrl.hashCode().toString()
            PodcastShowItem(
                id = id,
                title = title,
                author = author,
                feedUrl = feedUrl,
                genre = genre,
                episodeCount = count
            )
        }
    }.getOrDefault(emptyList())

    private val audioExtensions = listOf(".mp3", ".m4a", ".aac", ".ogg", ".opus", ".wav", ".flac", ".m3u8")

    private fun isLikelyAudioUrl(url: String, mimeType: String): Boolean {
        val m = mimeType.lowercase().trim()
        if (m.startsWith("audio/") || m.contains("mpeg") || m.contains("mp4") || m.contains("ogg") || m.contains("aac") || m.contains("m3u8")) {
            return true
        }
        val pathOnly = url.substringBefore('?').substringBefore('#').lowercase()
        if (audioExtensions.any { pathOnly.endsWith(it) }) return true
        // Accept empty or generic binary MIME types when from <enclosure>
        return m.isBlank() || m.contains("octet-stream") || m.contains("application/xml")
    }

    private fun extractEpisodeAudioUrl(el: Element): String? {
        val enclNodes = el.getElementsByTagName("enclosure")
        for (j in 0 until enclNodes.length) {
            val encl = enclNodes.item(j) as? Element ?: continue
            val url = encl.getAttribute("url").trim()
            if (url.startsWith("http") && isLikelyAudioUrl(url, encl.getAttribute("type"))) {
                return url
            }
        }
        val mediaNodes = el.getElementsByTagName("media:content")
        for (j in 0 until mediaNodes.length) {
            val mc = mediaNodes.item(j) as? Element ?: continue
            val url = mc.getAttribute("url").trim()
            if (url.startsWith("http") && isLikelyAudioUrl(url, mc.getAttribute("type"))) {
                return url
            }
        }
        val linkNodes = el.getElementsByTagName("link")
        for (j in 0 until linkNodes.length) {
            val lk = linkNodes.item(j) as? Element ?: continue
            val rel = lk.getAttribute("rel").lowercase()
            val href = lk.getAttribute("href").trim()
            if (rel == "enclosure" && href.startsWith("http") && isLikelyAudioUrl(href, lk.getAttribute("type"))) {
                return href
            }
        }
        return null
    }

    fun parsePodcastRssXml(xml: String, fallbackShowTitle: String = "播客节目"): Pair<String, List<PodcastEpisodeItem>> {
        val doc = parseSecureXml(xml) ?: return fallbackShowTitle to emptyList()
        val channelEl = doc.getElementsByTagName("channel").item(0) as? Element
        val feedEl = doc.getElementsByTagName("feed").item(0) as? Element
        val showTitle = (channelEl?.firstDirectChildText("title") ?: feedEl?.firstDirectChildText("title"))
            ?.let(OnlinePhase2Parsers::stripHtmlTags)
            ?.takeIf { it.isNotBlank() }
            ?: fallbackShowTitle

        val itemNodes = doc.getElementsByTagName("item")
        val entryNodes = if (itemNodes.length > 0) itemNodes else doc.getElementsByTagName("entry")
        val episodes = mutableListOf<PodcastEpisodeItem>()
        for (i in 0 until entryNodes.length) {
            val el = entryNodes.item(i) as? Element ?: continue
            val audioUrl = extractEpisodeAudioUrl(el) ?: continue
            val title = el.firstDirectChildText("title")
                ?.let(OnlinePhase2Parsers::stripHtmlTags)
                ?.takeIf { it.isNotBlank() }
                ?: "第 ${i + 1} 期"
            val pubDate = el.firstDirectChildText("pubDate", "published", "updated", "dc:date").orEmpty().take(16)
            val durationRaw = el.firstDirectChildText("itunes:duration", "duration").orEmpty()
            val durationSec = parseItunesDurationToSec(durationRaw)
            val descRaw = el.firstDirectChildText("itunes:subtitle", "description", "summary", "content:encoded", "content").orEmpty()
            val summary = OnlinePhase2Parsers.stripHtmlTags(descRaw).take(180)
            val guid = el.firstDirectChildText("guid", "id")?.takeIf { it.isNotBlank() } ?: audioUrl
            episodes.add(
                PodcastEpisodeItem(
                    id = "pod_${guid.hashCode()}_$i",
                    title = title,
                    showTitle = showTitle,
                    audioUrl = audioUrl,
                    pubDate = pubDate,
                    durationSec = durationSec,
                    summary = summary
                )
            )
            if (episodes.size >= 40) break
        }
        return showTitle to episodes
    }

    fun parseItunesDurationToSec(raw: String): Int {
        val clean = raw.trim()
        if (clean.isEmpty()) return 0
        if (clean.all { it.isDigit() }) {
            return clean.toIntOrNull()?.coerceAtLeast(0) ?: 0
        }
        val parts = clean.split(':').mapNotNull { it.trim().toIntOrNull() }
        return when (parts.size) {
            3 -> (parts[0] * 3600 + parts[1] * 60 + parts[2]).coerceAtLeast(0)
            2 -> (parts[0] * 60 + parts[1]).coerceAtLeast(0)
            1 -> parts[0].coerceAtLeast(0)
            else -> 0
        }
    }

    fun formatDurationSec(seconds: Int): String {
        if (seconds <= 0) return ""
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return if (h > 0) String.format("%d:%02d:%02d", h, m, s)
        else String.format("%02d:%02d", m, s)
    }

    fun formatDurationMs(ms: Long): String {
        val totalSec = (ms.coerceAtLeast(0L) / 1000L)
        val hours = totalSec / 3600L
        val mins = (totalSec % 3600L) / 60L
        val secs = totalSec % 60L
        return if (hours > 0L) {
            String.format("%d:%02d:%02d", hours, mins, secs)
        } else {
            String.format("%02d:%02d", mins, secs)
        }
    }

    fun encodeRadioStations(list: List<RadioStationItem>): String =
        json.encodeToString(ListSerializer(RadioStationItem.serializer()), list)

    fun decodeRadioStations(raw: String?): List<RadioStationItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            json.decodeFromString(ListSerializer(RadioStationItem.serializer()), raw)
        }.getOrDefault(emptyList())
    }

    fun encodePodcastShows(list: List<PodcastShowItem>): String =
        json.encodeToString(ListSerializer(PodcastShowItem.serializer()), list)

    fun decodePodcastShows(raw: String?): List<PodcastShowItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            json.decodeFromString(ListSerializer(PodcastShowItem.serializer()), raw)
        }.getOrDefault(emptyList())
    }

    private fun parseSecureXml(rawXml: String): org.w3c.dom.Document? = runCatching {
        val sanitized = rawXml
            .replace(Regex("(?is)<!DOCTYPE[^\\[>]*\\[.*?]\\s*>"), "")
            .replace(Regex("(?is)<!DOCTYPE[^>]*>"), "")
            .replace(Regex("(?is)<!ENTITY[^>]*>"), "")
            .trim()
        val factory = DocumentBuilderFactory.newInstance()
        runCatching { factory.isNamespaceAware = false }
        runCatching { factory.setExpandEntityReferences(false) }
        runCatching { factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
        runCatching { factory.setFeature("http://xml.org/sax/features/external-general-entities", false) }
        runCatching { factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
        factory.newDocumentBuilder().parse(InputSource(StringReader(sanitized)))
    }.getOrNull()

    private fun Element.firstDirectChildText(vararg tagNames: String): String? {
        val children = childNodes
        for (i in 0 until children.length) {
            val node = children.item(i)
            if (node.nodeType == Node.ELEMENT_NODE) {
                val local = node.nodeName.substringAfter(':')
                if (node.nodeName in tagNames || local in tagNames) {
                    val txt = node.textContent?.trim()
                    if (!txt.isNullOrBlank()) return txt
                }
            }
        }
        return null
    }
}
