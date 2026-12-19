package com.example.network

import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import org.w3c.dom.Element
import org.w3c.dom.Node
import org.xml.sax.InputSource
import java.io.StringReader
import javax.xml.parsers.DocumentBuilderFactory

data class ExchangeHistoryPoint(
    val date: String,
    val rate: Double
)

data class HttpStageTimings(
    val dnsMs: Long,
    val tcpMs: Long,
    val tlsMs: Long,
    val ttfbMs: Long,
    val totalMs: Long
)

data class HttpClientResponse(
    val url: String,
    val method: String,
    val statusCode: Int,
    val statusMessage: String,
    val headers: List<Pair<String, String>>,
    val body: String,
    val timings: HttpStageTimings,
    val byteCount: Int
)

data class CertSummary(
    val subject: String,
    val issuer: String,
    val validFrom: String,
    val validUntil: String,
    val daysRemaining: Long,
    val sanDomains: List<String>
)

data class SecurityHeaderCheck(
    val name: String,
    val present: Boolean,
    val value: String?
)

data class SslCheckResult(
    val host: String,
    val tlsVersion: String,
    val cipherSuite: String,
    val httpStatusCode: Int,
    val certificates: List<CertSummary>,
    val securityHeaders: List<SecurityHeaderCheck>
)

data class DetailedNodeProbe(
    val label: String,
    val host: String,
    val port: Int,
    val reachable: Boolean,
    val dnsMs: Long?,
    val tcpMs: Long?,
    val tlsMs: Long?,
    val ttfbMs: Long?,
    val note: String
)

data class FoodProductInfo(
    val barcode: String,
    val name: String,
    val brands: String,
    val nutriScore: String?,
    val caloriesKcal: Double?,
    val sugarsG: Double?,
    val saltG: Double?,
    val proteinG: Double?,
    val fatG: Double?,
    val ingredients: String?,
    val allergens: String?
)

data class CountryWikiInfo(
    val code: String,
    val commonName: String,
    val zhName: String?,
    val flagEmoji: String,
    val capital: String,
    val region: String,
    val population: Long,
    val areaKm2: Double,
    val callingCode: String,
    val currencies: String,
    val languages: String,
    val timezones: List<String>,
    val drivingSide: String
)

@Serializable
data class RssFeedSource(
    val id: String,
    val title: String,
    val url: String
)

data class RssArticleItem(
    val title: String,
    val link: String,
    val pubDate: String,
    val summary: String,
    val author: String?
)

@Serializable
data class SavedWeatherCity(
    val name: String,
    val country: String,
    val admin1: String,
    val latitude: Double,
    val longitude: Double,
    val timezone: String
) {
    fun toGeoItem(): CityGeoItem = CityGeoItem(
        name = name,
        country = country,
        admin1 = admin1,
        latitude = latitude,
        longitude = longitude,
        timezone = timezone
    )
}

data class ArxivPaperItem(
    val id: String,
    val title: String,
    val authors: String,
    val summary: String,
    val published: String,
    val primaryCategory: String?,
    val pdfUrl: String?
)

data class OsvVulnItem(
    val id: String,
    val summary: String,
    val severityLabel: String?,
    val aliases: List<String>
)

data class MusicTrackItem(
    val trackName: String,
    val artistName: String,
    val albumName: String,
    val previewUrl: String?,
    val genre: String?,
    val durationSec: Int,
    val releaseYear: String?
)

data class HnStoryItem(
    val id: Long,
    val title: String,
    val url: String?,
    val by: String,
    val score: Int,
    val descendants: Int,
    val timeSec: Long,
    val text: String?,
    val kids: List<Long>
)

data class HnCommentItem(
    val id: Long,
    val by: String,
    val text: String,
    val timeSec: Long,
    val kids: List<Long> = emptyList()
)

data class HnCommentThread(
    val comment: HnCommentItem,
    val replies: List<HnCommentItem> = emptyList()
)

data class IssPositionInfo(
    val latitude: Double,
    val longitude: Double,
    val altitudeKm: Double,
    val velocityKmh: Double,
    val visibility: String,
    val timestampSec: Long
)

data class SpaceLaunchItem(
    val name: String,
    val provider: String,
    val status: String,
    val windowStart: String,
    val location: String,
    val missionDesc: String?
)

object OnlinePhase2Parsers {
    private val json = OnlinePayloadParsers.json
    private val prettyJson = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        isLenient = true
    }

    val defaultRssFeeds: List<RssFeedSource> = listOf(
        RssFeedSource("hn_front", "Hacker News 精选", "https://hnrss.org/frontpage"),
        RssFeedSource("android_blog", "Android Developers", "https://android-developers.googleblog.com/atom.xml"),
        RssFeedSource("kotlin_blog", "Kotlin Blog", "https://blog.jetbrains.com/kotlin/feed/"),
        RssFeedSource("github_blog", "GitHub Blog", "https://github.blog/feed/"),
        RssFeedSource("ruanyifeng", "阮一峰的网络日志", "https://www.ruanyifeng.com/blog/atom.xml")
    )

    fun encodeRssFeeds(list: List<RssFeedSource>): String =
        json.encodeToString(ListSerializer(RssFeedSource.serializer()), list)

    fun decodeRssFeeds(raw: String?): List<RssFeedSource> {
        if (raw.isNullOrBlank()) return defaultRssFeeds
        return runCatching {
            json.decodeFromString(ListSerializer(RssFeedSource.serializer()), raw)
        }.getOrDefault(defaultRssFeeds).ifEmpty { defaultRssFeeds }
    }

    fun encodeSavedCities(list: List<SavedWeatherCity>): String =
        json.encodeToString(ListSerializer(SavedWeatherCity.serializer()), list)

    fun decodeSavedCities(raw: String?): List<SavedWeatherCity> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            json.decodeFromString(ListSerializer(SavedWeatherCity.serializer()), raw)
        }.getOrDefault(emptyList())
    }

    fun formatPrettyJson(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        return runCatching {
            val el = json.parseToJsonElement(trimmed)
            prettyJson.encodeToString(kotlinx.serialization.json.JsonElement.serializer(), el)
        }.getOrDefault(raw)
    }

    fun stripHtmlTags(raw: String): String {
        return raw
            .replace(Regex("(?is)<script[^>]*>.*?</script>"), " ")
            .replace(Regex("(?is)<style[^>]*>.*?</style>"), " ")
            .replace(Regex("(?is)<br\\s*/?>"), "\n")
            .replace(Regex("(?is)</p>"), "\n")
            .replace(Regex("<[^>]+>"), " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&#x27;", "'")
            .replace("&#x2F;", "/")
            .replace("&nbsp;", " ")
            .replace(Regex("[ \\t\\x0B\\f\\r]+"), " ")
            .replace(Regex("\\n\\s*\\n+"), "\n")
            .trim()
    }

    private fun parseSecureXmlDocument(rawXml: String): org.w3c.dom.Document? = runCatching {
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
        val builder = factory.newDocumentBuilder()
        builder.parse(InputSource(StringReader(sanitized)))
    }.getOrNull()

    private fun Element.firstChildText(vararg tagNames: String): String? {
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

    fun parseFrankfurterHistoryJson(body: String, targetCode: String): List<ExchangeHistoryPoint> = runCatching {
        val ratesObj = json.parseToJsonElement(body).jsonObject["rates"]?.jsonObject
            ?: return@runCatching emptyList()
        ratesObj.entries.mapNotNull { (date, value) ->
            val rate = value.jsonObject[targetCode]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
            ExchangeHistoryPoint(date = date, rate = rate)
        }.sortedBy { it.date }
    }.getOrDefault(emptyList())

    fun parseOpenFoodFactsProductJson(body: String): FoodProductInfo? = runCatching {
        val root = json.parseToJsonElement(body).jsonObject
        if (root["status"]?.jsonPrimitive?.intOrNull == 0) return@runCatching null
        val p = root["product"]?.jsonObject ?: return@runCatching null
        parseFoodObject(p, root["code"]?.jsonPrimitive?.contentOrNull.orEmpty())
    }.getOrNull()

    fun parseOpenFoodFactsSearchJson(body: String): List<FoodProductInfo> = runCatching {
        val arr = json.parseToJsonElement(body).jsonObject["products"]?.jsonArray
            ?: return@runCatching emptyList()
        arr.mapNotNull { el ->
            parseFoodObject(el.jsonObject, "")
        }
    }.getOrDefault(emptyList())

    private fun parseFoodObject(p: kotlinx.serialization.json.JsonObject, fallbackCode: String): FoodProductInfo? {
        val name = p["product_name_zh"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: p["product_name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: p["generic_name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: return null
        val code = p["code"]?.jsonPrimitive?.contentOrNull ?: fallbackCode
        val brands = p["brands"]?.jsonPrimitive?.contentOrNull.orEmpty().ifBlank { "未知品牌" }
        val nutri = p["nutriscore_grade"]?.jsonPrimitive?.contentOrNull?.uppercase()?.takeIf {
            it in listOf("A", "B", "C", "D", "E")
        }
        val nut = p["nutriments"]?.jsonObject
        return FoodProductInfo(
            barcode = code,
            name = name,
            brands = brands,
            nutriScore = nutri,
            caloriesKcal = nut?.get("energy-kcal_100g")?.jsonPrimitive?.doubleOrNull,
            sugarsG = nut?.get("sugars_100g")?.jsonPrimitive?.doubleOrNull,
            saltG = nut?.get("salt_100g")?.jsonPrimitive?.doubleOrNull,
            proteinG = nut?.get("proteins_100g")?.jsonPrimitive?.doubleOrNull,
            fatG = nut?.get("fat_100g")?.jsonPrimitive?.doubleOrNull,
            ingredients = p["ingredients_text_zh"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: p["ingredients_text"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() },
            allergens = p["allergens"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?.replace("en:", "")
        )
    }

    fun parseRestCountriesJsonResult(body: String): Result<List<CountryWikiInfo>> {
        val trimmed = body.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalStateException("国家百科接口返回空内容"))
        }
        return runCatching {
            val root = json.parseToJsonElement(trimmed)
            if (root !is kotlinx.serialization.json.JsonArray) {
                val msg = (root as? kotlinx.serialization.json.JsonObject)
                    ?.get("message")?.jsonPrimitive?.contentOrNull
                throw IllegalStateException(
                    if (!msg.isNullOrBlank()) "接口返回异常：$msg"
                    else "国家百科接口返回格式异常"
                )
            }
            root.mapNotNull { el ->
                val obj = el.jsonObject
                val nameObj = obj["name"]?.jsonObject ?: return@mapNotNull null
                val common = nameObj["common"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val zhName = obj["translations"]?.jsonObject?.get("zho")?.jsonObject
                    ?.get("common")?.jsonPrimitive?.contentOrNull
                val code = obj["cca2"]?.jsonPrimitive?.contentOrNull ?: "-"
                val flag = obj["flag"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val capitalEl = obj["capital"]
                val capital = when (capitalEl) {
                    is kotlinx.serialization.json.JsonArray ->
                        capitalEl.firstOrNull()?.jsonPrimitive?.contentOrNull
                    is kotlinx.serialization.json.JsonPrimitive ->
                        capitalEl.contentOrNull
                    else -> null
                }?.takeIf { it.isNotBlank() } ?: "-"
                val region = listOfNotNull(
                    obj["region"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() },
                    obj["subregion"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ).joinToString(" · ").ifBlank { "-" }
                val population = obj["population"]?.jsonPrimitive?.longOrNull ?: 0L
                val area = obj["area"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                val idd = obj["idd"]?.jsonObject
                val rootDial = idd?.get("root")?.jsonPrimitive?.contentOrNull.orEmpty()
                val suffix = idd?.get("suffixes")?.jsonArray?.firstOrNull()?.jsonPrimitive?.contentOrNull.orEmpty()
                val calling = (rootDial + suffix).ifBlank { "-" }
                val currencies = obj["currencies"]?.jsonObject?.entries?.joinToString("、") { (cCode, info) ->
                    val cName = info.jsonObject["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    if (cName.isBlank()) cCode else "$cCode ($cName)"
                }.orEmpty().ifBlank { "-" }
                val languages = obj["languages"]?.jsonObject?.values
                    ?.mapNotNull { it.jsonPrimitive.contentOrNull }
                    ?.joinToString("、")
                    .orEmpty()
                    .ifBlank { "-" }
                val timezones = obj["timezones"]?.jsonArray
                    ?.mapNotNull { it.jsonPrimitive.contentOrNull }
                    .orEmpty()
                val driving = when (obj["car"]?.jsonObject?.get("side")?.jsonPrimitive?.contentOrNull) {
                    "left" -> "靠左行驶"
                    "right" -> "靠右行驶"
                    else -> "-"
                }
                CountryWikiInfo(
                    code = code,
                    commonName = common,
                    zhName = zhName,
                    flagEmoji = flag,
                    capital = capital,
                    region = region,
                    population = population,
                    areaKm2 = area,
                    callingCode = calling,
                    currencies = currencies,
                    languages = languages,
                    timezones = timezones,
                    drivingSide = driving
                )
            }
        }
    }

    fun parseRestCountriesJson(body: String): List<CountryWikiInfo> =
        parseRestCountriesJsonResult(body).getOrDefault(emptyList())

    fun filterCountries(all: List<CountryWikiInfo>, query: String): List<CountryWikiInfo> {
        val clean = query.trim()
        if (clean.isEmpty()) {
            return all.sortedWith(
                compareByDescending<CountryWikiInfo> { it.population }
                    .thenByDescending { it.areaKm2 }
            ).take(40)
        }
        val lower = clean.lowercase()
        return all.filter { c ->
            c.code.equals(clean, ignoreCase = true) ||
                c.commonName.lowercase().contains(lower) ||
                (c.zhName?.lowercase()?.contains(lower) == true) ||
                c.capital.lowercase().contains(lower) ||
                c.region.lowercase().contains(lower)
        }.sortedWith(
            compareByDescending<CountryWikiInfo> {
                it.code.equals(clean, ignoreCase = true) ||
                    it.commonName.equals(clean, ignoreCase = true) ||
                    it.zhName.equals(clean, ignoreCase = true)
            }
                .thenByDescending { it.population }
                .thenByDescending { it.areaKm2 }
        ).take(40)
    }

    fun parseRssOrAtomXml(xml: String): List<RssArticleItem> {
        val doc = parseSecureXmlDocument(xml) ?: return emptyList()
        val items = mutableListOf<RssArticleItem>()
        val rssNodes = doc.getElementsByTagName("item")
        for (i in 0 until rssNodes.length) {
            val el = rssNodes.item(i) as? Element ?: continue
            val title = el.firstChildText("title")?.let(::stripHtmlTags).orEmpty()
            if (title.isBlank()) continue
            val link = el.firstChildText("link").orEmpty()
            val date = el.firstChildText("pubDate", "dc:date", "date").orEmpty().take(25)
            val descRaw = el.firstChildText("content:encoded", "encoded", "description", "summary").orEmpty()
            val summary = stripHtmlTags(descRaw).take(500)
            val author = el.firstChildText("dc:creator", "creator", "author")
            items.add(RssArticleItem(title, link, date, summary, author))
            if (items.size >= 30) break
        }
        if (items.isNotEmpty()) return items

        val atomNodes = doc.getElementsByTagName("entry")
        for (i in 0 until atomNodes.length) {
            val el = atomNodes.item(i) as? Element ?: continue
            val title = el.firstChildText("title")?.let(::stripHtmlTags).orEmpty()
            if (title.isBlank()) continue
            var link = ""
            val linkNodes = el.getElementsByTagName("link")
            for (j in 0 until linkNodes.length) {
                val le = linkNodes.item(j) as? Element ?: continue
                val rel = le.getAttribute("rel")
                val href = le.getAttribute("href")
                if (href.isNotBlank() && (rel.isBlank() || rel == "alternate")) {
                    link = href
                    break
                } else if (le.textContent.isNotBlank()) {
                    link = le.textContent.trim()
                }
            }
            val date = el.firstChildText("updated", "published").orEmpty().take(19).replace('T', ' ')
            val descRaw = el.firstChildText("content", "summary").orEmpty()
            val summary = stripHtmlTags(descRaw).take(500)
            val authorEl = el.getElementsByTagName("author").item(0) as? Element
            val author = authorEl?.firstChildText("name") ?: el.firstChildText("author")
            items.add(RssArticleItem(title, link, date, summary, author))
            if (items.size >= 30) break
        }
        return items
    }

    fun parseArxivAtomXml(xml: String): List<ArxivPaperItem> {
        val doc = parseSecureXmlDocument(xml) ?: return emptyList()
        val entries = doc.getElementsByTagName("entry")
        val list = mutableListOf<ArxivPaperItem>()
        for (i in 0 until entries.length) {
            val el = entries.item(i) as? Element ?: continue
            val rawId = el.firstChildText("id").orEmpty()
            val title = el.firstChildText("title")?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
            if (title.isBlank()) continue
            val summary = el.firstChildText("summary")?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
            val published = el.firstChildText("published").orEmpty().take(10)
            val authorNodes = el.getElementsByTagName("author")
            val authors = buildList {
                for (a in 0 until authorNodes.length) {
                    val ae = authorNodes.item(a) as? Element ?: continue
                    ae.firstChildText("name")?.let { add(it) }
                }
            }.take(4).joinToString(", ").ifBlank { "未知作者" }
            val catEl = el.getElementsByTagName("category").item(0) as? Element
            val cat = catEl?.getAttribute("term")?.takeIf { it.isNotBlank() }
            var pdfUrl: String? = null
            val links = el.getElementsByTagName("link")
            for (j in 0 until links.length) {
                val le = links.item(j) as? Element ?: continue
                if (le.getAttribute("title") == "pdf" || le.getAttribute("type") == "application/pdf") {
                    pdfUrl = le.getAttribute("href").takeIf { it.isNotBlank() }
                    break
                }
            }
            list.add(
                ArxivPaperItem(
                    id = rawId.substringAfterLast('/'),
                    title = title,
                    authors = authors,
                    summary = summary,
                    published = published,
                    primaryCategory = cat,
                    pdfUrl = pdfUrl ?: rawId.takeIf { it.startsWith("http") }
                )
            )
        }
        return list
    }

    fun parseOsvQueryJson(body: String): List<OsvVulnItem> = runCatching {
        val vulns = json.parseToJsonElement(body).jsonObject["vulns"]?.jsonArray
            ?: return@runCatching emptyList()
        vulns.mapNotNull { el ->
            val obj = el.jsonObject
            val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            val summary = obj["summary"]?.jsonPrimitive?.contentOrNull
                ?: obj["details"]?.jsonPrimitive?.contentOrNull?.take(220)
                ?: "存在已知安全漏洞公告"
            val dbSeverity = obj["database_specific"]?.jsonObject?.get("severity")?.jsonPrimitive?.contentOrNull
            val scoreSeverity = obj["severity"]?.jsonArray?.firstOrNull()?.jsonObject
                ?.get("score")?.jsonPrimitive?.contentOrNull
            val aliases = obj["aliases"]?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull }.orEmpty()
            OsvVulnItem(
                id = id,
                summary = summary,
                severityLabel = dbSeverity ?: scoreSeverity,
                aliases = aliases
            )
        }
    }.getOrDefault(emptyList())

    fun parseItunesSearchJson(body: String): List<MusicTrackItem> = runCatching {
        val results = json.parseToJsonElement(body).jsonObject["results"]?.jsonArray
            ?: return@runCatching emptyList()
        results.mapNotNull { el ->
            val obj = el.jsonObject
            val track = obj["trackName"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            val artist = obj["artistName"]?.jsonPrimitive?.contentOrNull ?: "未知艺人"
            val album = obj["collectionName"]?.jsonPrimitive?.contentOrNull ?: "-"
            val preview = obj["previewUrl"]?.jsonPrimitive?.contentOrNull?.takeIf { it.startsWith("http") }
            val genre = obj["primaryGenreName"]?.jsonPrimitive?.contentOrNull
            val millis = obj["trackTimeMillis"]?.jsonPrimitive?.longOrNull ?: 0L
            val year = obj["releaseDate"]?.jsonPrimitive?.contentOrNull?.take(4)
            MusicTrackItem(
                trackName = track,
                artistName = artist,
                albumName = album,
                previewUrl = preview,
                genre = genre,
                durationSec = (millis / 1000L).toInt(),
                releaseYear = year
            )
        }
    }.getOrDefault(emptyList())

    fun parseHnIdList(body: String): List<Long> = runCatching {
        json.parseToJsonElement(body).jsonArray.mapNotNull { it.jsonPrimitive.longOrNull }
    }.getOrDefault(emptyList())

    fun parseHnStoryJson(body: String): HnStoryItem? = runCatching {
        val obj = json.parseToJsonElement(body).jsonObject
        if (obj["deleted"]?.jsonPrimitive?.contentOrNull == "true" ||
            obj["dead"]?.jsonPrimitive?.contentOrNull == "true"
        ) return@runCatching null
        val id = obj["id"]?.jsonPrimitive?.longOrNull ?: return@runCatching null
        val title = obj["title"]?.jsonPrimitive?.contentOrNull ?: return@runCatching null
        val url = obj["url"]?.jsonPrimitive?.contentOrNull
        val by = obj["by"]?.jsonPrimitive?.contentOrNull ?: "anon"
        val score = obj["score"]?.jsonPrimitive?.intOrNull ?: 0
        val descendants = obj["descendants"]?.jsonPrimitive?.intOrNull ?: 0
        val time = obj["time"]?.jsonPrimitive?.longOrNull ?: 0L
        val text = obj["text"]?.jsonPrimitive?.contentOrNull?.let(::stripHtmlTags)?.takeIf { it.isNotBlank() }
        val kids = obj["kids"]?.jsonArray?.mapNotNull { it.jsonPrimitive.longOrNull }.orEmpty()
        HnStoryItem(id, title, url, by, score, descendants, time, text, kids)
    }.getOrNull()

    fun parseHnCommentJson(body: String): HnCommentItem? = runCatching {
        val obj = json.parseToJsonElement(body).jsonObject
        if (obj["deleted"]?.jsonPrimitive?.contentOrNull == "true" ||
            obj["dead"]?.jsonPrimitive?.contentOrNull == "true"
        ) return@runCatching null
        val id = obj["id"]?.jsonPrimitive?.longOrNull ?: return@runCatching null
        val by = obj["by"]?.jsonPrimitive?.contentOrNull ?: "anon"
        val text = obj["text"]?.jsonPrimitive?.contentOrNull?.let(::stripHtmlTags)?.takeIf { it.isNotBlank() }
            ?: return@runCatching null
        val time = obj["time"]?.jsonPrimitive?.longOrNull ?: 0L
        val kids = obj["kids"]?.jsonArray?.mapNotNull { it.jsonPrimitive.longOrNull }.orEmpty()
        HnCommentItem(id, by, text, time, kids)
    }.getOrNull()

    fun extractStoryDomain(url: String?): String? {
        val raw = url?.trim()?.takeIf { it.isNotBlank() } ?: return null
        return runCatching {
            val host = java.net.URI(raw).host?.lowercase().orEmpty()
            host.removePrefix("www.").takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    fun formatRelativeTimeZh(timeSec: Long, nowSec: Long = System.currentTimeMillis() / 1000L): String {
        if (timeSec <= 0L) return ""
        val diff = (nowSec - timeSec).coerceAtLeast(0L)
        return when {
            diff < 60L -> "刚刚"
            diff < 3600L -> "${diff / 60L} 分钟前"
            diff < 86400L -> "${diff / 3600L} 小时前"
            diff < 86400L * 30L -> "${diff / 86400L} 天前"
            else -> "${diff / (86400L * 30L)} 个月前"
        }
    }

    fun encodeHnBookmarks(stories: List<HnStoryItem>): String {
        val arr = kotlinx.serialization.json.buildJsonArray {
            stories.take(100).forEach { s ->
                add(kotlinx.serialization.json.buildJsonObject {
                    put("id", kotlinx.serialization.json.JsonPrimitive(s.id))
                    put("title", kotlinx.serialization.json.JsonPrimitive(s.title))
                    if (!s.url.isNullOrBlank()) put("url", kotlinx.serialization.json.JsonPrimitive(s.url))
                    put("by", kotlinx.serialization.json.JsonPrimitive(s.by))
                    put("score", kotlinx.serialization.json.JsonPrimitive(s.score))
                    put("descendants", kotlinx.serialization.json.JsonPrimitive(s.descendants))
                    put("time", kotlinx.serialization.json.JsonPrimitive(s.timeSec))
                    if (!s.text.isNullOrBlank()) put("text", kotlinx.serialization.json.JsonPrimitive(s.text))
                    put("kids", kotlinx.serialization.json.buildJsonArray {
                        s.kids.take(20).forEach { add(kotlinx.serialization.json.JsonPrimitive(it)) }
                    })
                })
            }
        }
        return arr.toString()
    }

    fun decodeHnBookmarks(raw: String?): List<HnStoryItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            json.parseToJsonElement(raw).jsonArray.mapNotNull { el ->
                val obj = el.jsonObject
                val id = obj["id"]?.jsonPrimitive?.longOrNull ?: return@mapNotNull null
                val title = obj["title"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                HnStoryItem(
                    id = id,
                    title = title,
                    url = obj["url"]?.jsonPrimitive?.contentOrNull,
                    by = obj["by"]?.jsonPrimitive?.contentOrNull ?: "anon",
                    score = obj["score"]?.jsonPrimitive?.intOrNull ?: 0,
                    descendants = obj["descendants"]?.jsonPrimitive?.intOrNull ?: 0,
                    timeSec = obj["time"]?.jsonPrimitive?.longOrNull ?: 0L,
                    text = obj["text"]?.jsonPrimitive?.contentOrNull,
                    kids = obj["kids"]?.jsonArray?.mapNotNull { it.jsonPrimitive.longOrNull }.orEmpty()
                )
            }
        }.getOrDefault(emptyList())
    }

    fun parseIssPositionJson(body: String): IssPositionInfo? = runCatching {
        val obj = json.parseToJsonElement(body).jsonObject
        val lat = obj["latitude"]?.jsonPrimitive?.doubleOrNull ?: return@runCatching null
        val lon = obj["longitude"]?.jsonPrimitive?.doubleOrNull ?: return@runCatching null
        val alt = obj["altitude"]?.jsonPrimitive?.doubleOrNull ?: 420.0
        val vel = obj["velocity"]?.jsonPrimitive?.doubleOrNull ?: 27600.0
        val vis = obj["visibility"]?.jsonPrimitive?.contentOrNull ?: "daylight"
        val ts = obj["timestamp"]?.jsonPrimitive?.longOrNull ?: 0L
        IssPositionInfo(lat, lon, alt, vel, vis, ts)
    }.getOrNull()

    fun parseSpaceDevsLaunchesJson(body: String): List<SpaceLaunchItem> = runCatching {
        val results = json.parseToJsonElement(body).jsonObject["results"]?.jsonArray
            ?: return@runCatching emptyList()
        results.mapNotNull { el ->
            val obj = el.jsonObject
            val name = obj["name"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            val status = obj["status"]?.jsonObject?.get("name")?.jsonPrimitive?.contentOrNull ?: "Scheduled"
            val net = obj["net"]?.jsonPrimitive?.contentOrNull.orEmpty().take(19).replace('T', ' ')
            val provider = obj["launch_service_provider"]?.jsonObject?.get("name")?.jsonPrimitive?.contentOrNull ?: "-"
            val padObj = obj["pad"]?.jsonObject
            val padName = padObj?.get("name")?.jsonPrimitive?.contentOrNull.orEmpty()
            val locName = padObj?.get("location")?.jsonObject?.get("name")?.jsonPrimitive?.contentOrNull.orEmpty()
            val location = listOf(padName, locName).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "-" }
            val mission = obj["mission"]?.jsonObject?.get("description")?.jsonPrimitive?.contentOrNull
            SpaceLaunchItem(name, provider, status, net, location, mission)
        }
    }.getOrDefault(emptyList())
}
