package com.example.network

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import kotlin.math.roundToLong

@Serializable
data class ExchangeRateSnapshot(
    val base: String,
    val date: String,
    val rates: Map<String, Double>,
    val source: String,
    val fetchedAtMillis: Long
)

data class CurrencyInfo(
    val code: String,
    val zhName: String,
    val symbol: String
)

val SupportedCurrencies: List<CurrencyInfo> = listOf(
    CurrencyInfo("CNY", "人民币", "¥"),
    CurrencyInfo("USD", "美元", "$"),
    CurrencyInfo("EUR", "欧元", "€"),
    CurrencyInfo("JPY", "日元", "¥"),
    CurrencyInfo("HKD", "港币", "HK$"),
    CurrencyInfo("GBP", "英镑", "£"),
    CurrencyInfo("KRW", "韩元", "₩"),
    CurrencyInfo("TWD", "新台币", "NT$"),
    CurrencyInfo("SGD", "新加坡元", "S$"),
    CurrencyInfo("AUD", "澳元", "A$"),
    CurrencyInfo("CAD", "加元", "C$"),
    CurrencyInfo("CHF", "瑞士法郎", "CHF"),
    CurrencyInfo("MYR", "马来西亚林吉特", "RM"),
    CurrencyInfo("THB", "泰铢", "฿"),
    CurrencyInfo("VND", "越南盾", "₫"),
    CurrencyInfo("IDR", "印尼盾", "Rp"),
    CurrencyInfo("PHP", "菲律宾比索", "₱"),
    CurrencyInfo("INR", "印度卢比", "₹"),
    CurrencyInfo("RUB", "俄罗斯卢布", "₽"),
    CurrencyInfo("NZD", "新西兰元", "NZ$"),
    CurrencyInfo("AED", "阿联酋迪拉姆", "AED"),
    CurrencyInfo("SAR", "沙特里亚尔", "SAR"),
    CurrencyInfo("TRY", "土耳其里拉", "₺"),
    CurrencyInfo("BRL", "巴西雷亚尔", "R$"),
    CurrencyInfo("MXN", "墨西哥比索", "MX$"),
    CurrencyInfo("ZAR", "南非兰特", "R"),
    CurrencyInfo("SEK", "瑞典克朗", "kr"),
    CurrencyInfo("NOK", "挪威克朗", "kr"),
    CurrencyInfo("DKK", "丹麦克朗", "kr"),
    CurrencyInfo("PLN", "波兰兹罗提", "zł"),
    CurrencyInfo("CZK", "捷克克朗", "Kč"),
    CurrencyInfo("HUF", "匈牙利福林", "Ft"),
    CurrencyInfo("ILS", "以色列新谢克尔", "₪"),
    CurrencyInfo("ARS", "阿根廷比索", "$"),
    CurrencyInfo("CLP", "智利比索", "$"),
    CurrencyInfo("MOP", "澳门元", "MOP$"),
    CurrencyInfo("EGP", "埃及镑", "E£"),
    CurrencyInfo("KWD", "科威特第纳尔", "KWD"),
    CurrencyInfo("QAR", "卡塔尔里亚尔", "QAR"),
    CurrencyInfo("PKR", "巴基斯坦卢比", "₨"),
    CurrencyInfo("BDT", "孟加拉塔卡", "৳"),
    CurrencyInfo("UAH", "乌克兰格里夫纳", "₴"),
    CurrencyInfo("RON", "罗马尼亚列伊", "lei"),
    CurrencyInfo("BGN", "保加利亚列弗", "лв"),
    CurrencyInfo("ISK", "冰岛克朗", "kr")
)

private val CurrencyCatalogByCode = SupportedCurrencies.associateBy { it.code }

fun mergeCurrencyList(snapshot: ExchangeRateSnapshot?): List<CurrencyInfo> {
    if (snapshot == null) return SupportedCurrencies
    val knownOrder = SupportedCurrencies.filter { it.code == snapshot.base || it.code in snapshot.rates }
    val knownCodes = knownOrder.map { it.code }.toSet()
    val extraCodes = snapshot.rates.keys
        .filter { it !in knownCodes }
        .sorted()
        .map { code -> CurrencyInfo(code, code, code) }
    return knownOrder + extraCodes
}

fun currencyDisplayName(code: String): CurrencyInfo =
    CurrencyCatalogByCode[code] ?: CurrencyInfo(code, code, code)

data class TranslateLang(
    val code: String,
    val label: String
)

val TranslateLanguages: List<TranslateLang> = listOf(
    TranslateLang("zh-CN", "中文 (简体)"),
    TranslateLang("zh-TW", "中文 (繁体)"),
    TranslateLang("en", "英语 English"),
    TranslateLang("ja", "日语 日本語"),
    TranslateLang("ko", "韩语 한국어"),
    TranslateLang("fr", "法语 Français"),
    TranslateLang("de", "德语 Deutsch"),
    TranslateLang("es", "西班牙语 Español"),
    TranslateLang("ru", "俄语 Русский"),
    TranslateLang("it", "意大利语 Italiano"),
    TranslateLang("pt", "葡萄牙语 Português"),
    TranslateLang("ar", "阿拉伯语 العربية"),
    TranslateLang("th", "泰语 ไทย"),
    TranslateLang("vi", "越南语 Tiếng Việt"),
    TranslateLang("id", "印尼语 Indonesia"),
    TranslateLang("ms", "马来语 Melayu"),
    TranslateLang("nl", "荷兰语 Nederlands"),
    TranslateLang("sv", "瑞典语 Svenska"),
    TranslateLang("pl", "波兰语 Polski"),
    TranslateLang("tr", "土耳其语 Türkçe"),
    TranslateLang("hi", "印地语 हिन्दी"),
    TranslateLang("yue", "粤语 Cantonese"),
    TranslateLang("uk", "乌克兰语 Українська"),
    TranslateLang("el", "希腊语 Ελληνικά"),
    TranslateLang("cs", "捷克语 Čeština")
)

data class NetDiagIpInfo(
    val ip: String,
    val country: String,
    val region: String,
    val city: String,
    val isp: String,
    val source: String
)

data class PingTargetResult(
    val host: String,
    val port: Int,
    val label: String,
    val rttMs: Long?,
    val statusText: String,
    val success: Boolean
)

data class SpeedTestResult(
    val bytesRead: Long,
    val elapsedMs: Long,
    val mbps: Double,
    val nodeLabel: String
)

data class HitokotoQuote(
    val text: String,
    val from: String,
    val fromWho: String?,
    val categoryLabel: String
)

data class OnThisDayEvent(
    val year: Int,
    val description: String,
    val title: String,
    val language: String
)

data class UrlHopStep(
    val stepIndex: Int,
    val url: String,
    val statusCode: Int,
    val statusNote: String
)

data class UrlExpandResult(
    val initialUrl: String,
    val finalUrl: String,
    val hops: List<UrlHopStep>,
    val pageTitle: String?,
    val responseHeaders: List<Pair<String, String>> = emptyList(),
    val warningNote: String? = null
)

data class DictMeaningGroup(
    val partOfSpeech: String,
    val definitions: List<String>,
    val examples: List<String>
)

data class DictLookupResult(
    val word: String,
    val phonetic: String?,
    val audioUrl: String? = null,
    val audioUrlUs: String? = null,
    val audioUrlUk: String? = null,
    val meanings: List<DictMeaningGroup>
)

data class TranslateResult(
    val sourceText: String,
    val translatedText: String,
    val langPair: String
)

data class WikiSummaryResult(
    val title: String,
    val description: String?,
    val extract: String,
    val pageUrl: String?
)

object OnlinePayloadParsers {
    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val trackingParamKeys = setOf(
        "utm_source", "utm_medium", "utm_campaign", "utm_term", "utm_content", "utm_id",
        "fbclid", "gclid", "dclid", "msclkid", "mc_cid", "mc_eid",
        "spm", "scm", "from", "isappinstalled", "igsh", "si", "ref", "ref_src",
        "share_token", "share_id", "vd_source", "buvid"
    )

    fun stripTrackingParams(rawUrl: String): String {
        val httpUrl = rawUrl.trim().toHttpUrlOrNull() ?: return rawUrl
        val builder = httpUrl.newBuilder()
        var changed = false
        for (name in httpUrl.queryParameterNames) {
            val lower = name.lowercase()
            if (lower in trackingParamKeys || lower.startsWith("utm_")) {
                builder.removeAllQueryParameters(name)
                changed = true
            }
        }
        return if (changed) builder.build().toString() else rawUrl
    }

    fun computeCrossRate(
        amount: Double,
        fromCode: String,
        toCode: String,
        snapshot: ExchangeRateSnapshot
    ): Double? {
        if (!amount.isFinite()) return null
        if (fromCode == toCode) return amount
        val rates = snapshot.rates
        val fromRate = if (fromCode == snapshot.base) 1.0 else rates[fromCode] ?: return null
        val toRate = if (toCode == snapshot.base) 1.0 else rates[toCode] ?: return null
        if (fromRate <= 0.0 || toRate <= 0.0) return null
        val converted = amount * (toRate / fromRate)
        return (converted * 10_000.0).roundToLong() / 10_000.0
    }

    fun parseFrankfurterRatesJson(
        body: String,
        fetchedAtMillis: Long
    ): ExchangeRateSnapshot? = runCatching {
        val obj = json.parseToJsonElement(body).jsonObject
        val base = obj["base"]?.jsonPrimitive?.contentOrNull ?: return@runCatching null
        val date = obj["date"]?.jsonPrimitive?.contentOrNull ?: ""
        val ratesObj = obj["rates"]?.jsonObject ?: return@runCatching null
        val map = mutableMapOf(base to 1.0)
        for ((k, v) in ratesObj) {
            v.jsonPrimitive.doubleOrNull?.let { map[k] = it }
        }
        ExchangeRateSnapshot(
            base = base,
            date = date,
            rates = map,
            source = "Frankfurter (ECB)",
            fetchedAtMillis = fetchedAtMillis
        )
    }.getOrNull()

    fun parseOpenErRatesJson(
        body: String,
        fetchedAtMillis: Long
    ): ExchangeRateSnapshot? = runCatching {
        val obj = json.parseToJsonElement(body).jsonObject
        if (obj["result"]?.jsonPrimitive?.contentOrNull != "success") return@runCatching null
        val base = obj["base_code"]?.jsonPrimitive?.contentOrNull ?: return@runCatching null
        val dateRaw = obj["time_last_update_utc"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val ratesObj = obj["rates"]?.jsonObject ?: return@runCatching null
        val map = mutableMapOf(base to 1.0)
        for ((k, v) in ratesObj) {
            v.jsonPrimitive.doubleOrNull?.let { map[k] = it }
        }
        ExchangeRateSnapshot(
            base = base,
            date = dateRaw.take(16),
            rates = map,
            source = "Open ER (160+ 币种)",
            fetchedAtMillis = fetchedAtMillis
        )
    }.getOrNull()

    fun encodeSnapshot(snapshot: ExchangeRateSnapshot): String =
        json.encodeToString(ExchangeRateSnapshot.serializer(), snapshot)

    fun decodeSnapshot(raw: String): ExchangeRateSnapshot? = runCatching {
        json.decodeFromString(ExchangeRateSnapshot.serializer(), raw)
    }.getOrNull()

    fun parseHitokotoJson(body: String): HitokotoQuote? = runCatching {
        val obj = json.parseToJsonElement(body).jsonObject
        val hitokoto = obj["hitokoto"]?.jsonPrimitive?.contentOrNull?.trim() ?: return@runCatching null
        val from = obj["from"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty().ifBlank { "未知出处" }
        val fromWho = obj["from_who"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
        val type = obj["type"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val categoryLabel = when (type) {
            "a" -> "动画"
            "b" -> "漫画"
            "c" -> "游戏"
            "d" -> "文学"
            "e" -> "原创"
            "f" -> "网络"
            "g" -> "其他"
            "h" -> "影视"
            "i" -> "诗词"
            "j" -> "网易云"
            "k" -> "哲学"
            "l" -> "抖机灵"
            else -> "一言"
        }
        HitokotoQuote(
            text = hitokoto,
            from = from,
            fromWho = fromWho,
            categoryLabel = categoryLabel
        )
    }.getOrNull()

    fun parseOnThisDayJson(
        body: String,
        language: String,
        feedType: String = "events"
    ): List<OnThisDayEvent> = runCatching {
        val obj = json.parseToJsonElement(body).jsonObject
        val array = obj[feedType]?.jsonArray
            ?: obj["events"]?.jsonArray
            ?: obj["births"]?.jsonArray
            ?: obj["deaths"]?.jsonArray
            ?: return@runCatching emptyList()
        array.mapNotNull { el ->
            val item = el.jsonObject
            val year = item["year"]?.jsonPrimitive?.intOrNull ?: return@mapNotNull null
            val text = item["text"]?.jsonPrimitive?.contentOrNull?.trim() ?: return@mapNotNull null
            val pages = item["pages"]?.jsonArray
            val firstTitle = pages?.firstOrNull()?.jsonObject
                ?.get("normalizedtitle")?.jsonPrimitive?.contentOrNull
                ?: pages?.firstOrNull()?.jsonObject?.get("title")?.jsonPrimitive?.contentOrNull
                ?: ""
            OnThisDayEvent(
                year = year,
                description = text,
                title = firstTitle.replace('_', ' '),
                language = language
            )
        }.sortedByDescending { it.year }.take(40)
    }.getOrDefault(emptyList())

    fun parseIpWhoIsJson(body: String): NetDiagIpInfo? = runCatching {
        val obj = json.parseToJsonElement(body).jsonObject
        if (obj["success"]?.jsonPrimitive?.contentOrNull == "false") return@runCatching null
        val ip = obj["ip"]?.jsonPrimitive?.contentOrNull ?: return@runCatching null
        val country = obj["country"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val region = obj["region"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val city = obj["city"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val isp = obj["connection"]?.jsonObject?.get("isp")?.jsonPrimitive?.contentOrNull
            ?: obj["connection"]?.jsonObject?.get("org")?.jsonPrimitive?.contentOrNull
            ?: ""
        NetDiagIpInfo(
            ip = ip,
            country = country.ifBlank { "-" },
            region = region.ifBlank { "-" },
            city = city.ifBlank { "-" },
            isp = isp.ifBlank { "公共网络节点" },
            source = "ipwho.is"
        )
    }.getOrNull()

    fun parseIpSbJson(body: String): NetDiagIpInfo? = runCatching {
        val obj = json.parseToJsonElement(body).jsonObject
        val ip = obj["ip"]?.jsonPrimitive?.contentOrNull ?: return@runCatching null
        NetDiagIpInfo(
            ip = ip,
            country = obj["country"]?.jsonPrimitive?.contentOrNull.orEmpty().ifBlank { "-" },
            region = obj["region"]?.jsonPrimitive?.contentOrNull.orEmpty().ifBlank { "-" },
            city = obj["city"]?.jsonPrimitive?.contentOrNull.orEmpty().ifBlank { "-" },
            isp = obj["isp"]?.jsonPrimitive?.contentOrNull
                ?: obj["organization"]?.jsonPrimitive?.contentOrNull
                ?: "公共网络节点",
            source = "api.ip.sb"
        )
    }.getOrNull()

    fun parseDictionaryJson(body: String): DictLookupResult? = runCatching {
        val arr = json.parseToJsonElement(body).jsonArray
        val first = arr.firstOrNull()?.jsonObject ?: return@runCatching null
        val word = first["word"]?.jsonPrimitive?.contentOrNull ?: return@runCatching null
        val phonetic = first["phonetic"]?.jsonPrimitive?.contentOrNull
            ?: first["phonetics"]?.jsonArray?.firstNotNullOfOrNull { p ->
                p.jsonObject["text"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            }
        val allAudioUrls = first["phonetics"]?.jsonArray?.mapNotNull { p ->
            val raw = p.jsonObject["audio"]?.jsonPrimitive?.contentOrNull?.trim()
                ?.let { if (it.startsWith("//")) "https:$it" else it }
            raw?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
        }.orEmpty().distinct()
        val audioUs = allAudioUrls.firstOrNull { it.contains("-us.", true) || it.contains("_us", true) || it.contains("us-", true) }
        val audioUk = allAudioUrls.firstOrNull { it.contains("-uk.", true) || it.contains("-gb.", true) || it.contains("_uk", true) }
        val audioUrl = audioUs ?: audioUk ?: allAudioUrls.firstOrNull()
        val meanings = first["meanings"]?.jsonArray?.mapNotNull { m ->
            val mo = m.jsonObject
            val pos = mo["partOfSpeech"]?.jsonPrimitive?.contentOrNull ?: "meaning"
            val defs = mo["definitions"]?.jsonArray?.mapNotNull { d ->
                d.jsonObject["definition"]?.jsonPrimitive?.contentOrNull?.trim()
            }?.take(5).orEmpty()
            val examples = mo["definitions"]?.jsonArray?.mapNotNull { d ->
                d.jsonObject["example"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
            }?.take(2).orEmpty()
            if (defs.isEmpty()) null else DictMeaningGroup(pos, defs, examples)
        }.orEmpty()
        DictLookupResult(
            word = word,
            phonetic = phonetic,
            audioUrl = audioUrl,
            audioUrlUs = audioUs,
            audioUrlUk = audioUk,
            meanings = meanings
        )
    }.getOrNull()

    fun parseMyMemoryJson(body: String, sourceText: String, langPair: String): TranslateResult? = runCatching {
        val obj = json.parseToJsonElement(body).jsonObject
        val translated = obj["responseData"]?.jsonObject
            ?.get("translatedText")?.jsonPrimitive?.contentOrNull?.trim()
            ?: return@runCatching null
        if (translated.isBlank()) return@runCatching null
        TranslateResult(
            sourceText = sourceText,
            translatedText = translated,
            langPair = langPair
        )
    }.getOrNull()

    fun parseWikiOpenSearchJson(body: String): List<String> = runCatching {
        val root = json.parseToJsonElement(body).jsonArray
        val titlesArr = root.getOrNull(1)?.jsonArray ?: return@runCatching emptyList()
        titlesArr.mapNotNull { it.jsonPrimitive.contentOrNull?.trim()?.takeIf { s -> s.isNotBlank() } }
    }.getOrDefault(emptyList())

    fun parseWikiSummaryJson(body: String): WikiSummaryResult? = runCatching {
        val obj: JsonObject = json.parseToJsonElement(body).jsonObject
        val title = obj["title"]?.jsonPrimitive?.contentOrNull ?: return@runCatching null
        val extract = obj["extract"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        if (extract.isBlank()) return@runCatching null
        val desc = obj["description"]?.jsonPrimitive?.contentOrNull?.trim()
        val pageUrl = obj["content_urls"]?.jsonObject
            ?.get("mobile")?.jsonObject
            ?.get("page")?.jsonPrimitive?.contentOrNull
            ?: obj["content_urls"]?.jsonObject
                ?.get("desktop")?.jsonObject
                ?.get("page")?.jsonPrimitive?.contentOrNull
        WikiSummaryResult(
            title = title,
            description = desc,
            extract = extract,
            pageUrl = pageUrl
        )
    }.getOrNull()

    private val titleRegex = Regex("(?is)<title[^>]*>(.*?)</title>")

    fun extractHtmlTitle(htmlSnippet: String): String? {
        val raw = titleRegex.find(htmlSnippet)?.groupValues?.getOrNull(1) ?: return null
        return raw
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace(Regex("\\s+"), " ")
            .trim()
            .takeIf { it.isNotBlank() }
            ?.take(120)
    }
}
