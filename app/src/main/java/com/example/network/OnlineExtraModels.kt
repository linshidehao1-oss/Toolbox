package com.example.network

import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

data class DnsRecordItem(
    val name: String,
    val typeLabel: String,
    val ttl: Int,
    val data: String
)

data class DnsLookupResult(
    val domain: String,
    val resolver: String,
    val status: Int,
    val records: List<DnsRecordItem>
)

data class RdapDomainInfo(
    val domain: String,
    val registrar: String?,
    val statusList: List<String>,
    val registeredDate: String?,
    val expirationDate: String?,
    val lastChangedDate: String?
)

data class CityGeoItem(
    val name: String,
    val country: String,
    val admin1: String,
    val latitude: Double,
    val longitude: Double,
    val timezone: String
) {
    val displayLabel: String
        get() = listOf(name, admin1, country).filter { it.isNotBlank() }.distinct().joinToString(" · ")
}

data class WeatherDayForecast(
    val date: String,
    val weatherCode: Int,
    val tempMax: Double,
    val tempMin: Double,
    val precipProb: Int?
)

data class WeatherHourPoint(
    val timeLabel: String,
    val temp: Double,
    val weatherCode: Int
)

data class WeatherForecastBundle(
    val city: CityGeoItem,
    val currentTemp: Double,
    val apparentTemp: Double,
    val humidity: Int,
    val windSpeed: Double,
    val weatherCode: Int,
    val tempUnit: String,
    val windUnit: String,
    val euAqi: Int?,
    val pm25: Double?,
    val hourlyNext12: List<WeatherHourPoint>,
    val daily7: List<WeatherDayForecast>
)

data class HolidayCountry(
    val countryCode: String,
    val name: String
)

data class PublicHolidayItem(
    val date: String,
    val localName: String,
    val englishName: String,
    val global: Boolean
)

data class BookSearchItem(
    val title: String,
    val authors: String,
    val firstPublishYear: Int?,
    val isbn: String?,
    val publisher: String?
)

data class AcademicPaperItem(
    val title: String,
    val authors: String,
    val containerTitle: String?,
    val year: Int?,
    val doi: String?
)

data class GithubRepoItem(
    val fullName: String,
    val description: String,
    val stars: Int,
    val forks: Int,
    val language: String?,
    val licenseName: String?,
    val htmlUrl: String
)

data class GithubReleaseInfo(
    val tagName: String,
    val title: String,
    val publishedAt: String,
    val assetNames: List<String>,
    val htmlUrl: String
)

data class PackageInfoResult(
    val ecosystem: String,
    val name: String,
    val version: String,
    val description: String,
    val license: String?,
    val homepage: String?
)

data class EarthquakeEvent(
    val id: String,
    val magnitude: Double,
    val place: String,
    val timeMillis: Long,
    val depthKm: Double,
    val tsunamiAlert: Boolean,
    val detailUrl: String?
)

object OnlineExtraParsers {
    private val json = OnlinePayloadParsers.json

    private fun dnsTypeName(typeInt: Int): String = when (typeInt) {
        1 -> "A"
        2 -> "NS"
        5 -> "CNAME"
        6 -> "SOA"
        15 -> "MX"
        16 -> "TXT"
        28 -> "AAAA"
        257 -> "CAA"
        else -> "TYPE$typeInt"
    }

    fun parseDohDnsJson(body: String, domain: String, resolver: String): DnsLookupResult? = runCatching {
        val obj = json.parseToJsonElement(body).jsonObject
        val status = obj["Status"]?.jsonPrimitive?.intOrNull ?: -1
        val answers = obj["Answer"]?.jsonArray?.mapNotNull { el ->
            val ao = el.jsonObject
            val data = ao["data"]?.jsonPrimitive?.contentOrNull?.trim() ?: return@mapNotNull null
            DnsRecordItem(
                name = ao["name"]?.jsonPrimitive?.contentOrNull.orEmpty().trimEnd('.'),
                typeLabel = dnsTypeName(ao["type"]?.jsonPrimitive?.intOrNull ?: 0),
                ttl = ao["TTL"]?.jsonPrimitive?.intOrNull ?: 0,
                data = data.trim('"')
            )
        }.orEmpty()
        DnsLookupResult(domain = domain, resolver = resolver, status = status, records = answers)
    }.getOrNull()

    fun parseRdapJson(body: String, fallbackDomain: String): RdapDomainInfo? = runCatching {
        val obj = json.parseToJsonElement(body).jsonObject
        val domain = obj["ldhName"]?.jsonPrimitive?.contentOrNull ?: fallbackDomain
        val statuses = obj["status"]?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull }.orEmpty()
        var registered: String? = null
        var expires: String? = null
        var changed: String? = null
        obj["events"]?.jsonArray?.forEach { ev ->
            val eo = ev.jsonObject
            val action = eo["eventAction"]?.jsonPrimitive?.contentOrNull
            val date = eo["eventDate"]?.jsonPrimitive?.contentOrNull?.take(10)
            when (action) {
                "registration" -> registered = date
                "expiration" -> expires = date
                "last changed" -> changed = date
            }
        }
        var registrar: String? = null
        obj["entities"]?.jsonArray?.forEach { ent ->
            val roles = ent.jsonObject["roles"]?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull }.orEmpty()
            if ("registrar" in roles && registrar == null) {
                val vcard = ent.jsonObject["vcardArray"]?.jsonArray?.getOrNull(1)?.jsonArray
                vcard?.forEach { field ->
                    val arr = field.jsonArray
                    if (arr.getOrNull(0)?.jsonPrimitive?.contentOrNull == "fn") {
                        registrar = arr.getOrNull(3)?.jsonPrimitive?.contentOrNull
                    }
                }
            }
        }
        RdapDomainInfo(
            domain = domain,
            registrar = registrar,
            statusList = statuses,
            registeredDate = registered,
            expirationDate = expires,
            lastChangedDate = changed
        )
    }.getOrNull()

    fun parseGeocodingJson(body: String): List<CityGeoItem> = runCatching {
        val obj = json.parseToJsonElement(body).jsonObject
        obj["results"]?.jsonArray?.mapNotNull { el ->
            val ro = el.jsonObject
            val name = ro["name"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            val lat = ro["latitude"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
            val lon = ro["longitude"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
            CityGeoItem(
                name = name,
                country = ro["country"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                admin1 = ro["admin1"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                latitude = lat,
                longitude = lon,
                timezone = ro["timezone"]?.jsonPrimitive?.contentOrNull ?: "auto"
            )
        }.orEmpty()
    }.getOrDefault(emptyList())

    fun parseWeatherForecastBundle(
        forecastBody: String,
        airBody: String?,
        city: CityGeoItem,
        useFahrenheit: Boolean
    ): WeatherForecastBundle? = runCatching {
        val obj = json.parseToJsonElement(forecastBody).jsonObject
        val cur = obj["current"]?.jsonObject ?: return@runCatching null
        val currentTemp = cur["temperature_2m"]?.jsonPrimitive?.doubleOrNull ?: return@runCatching null
        val apparentTemp = cur["apparent_temperature"]?.jsonPrimitive?.doubleOrNull ?: currentTemp
        val humidity = cur["relative_humidity_2m"]?.jsonPrimitive?.intOrNull ?: 0
        val wind = cur["wind_speed_10m"]?.jsonPrimitive?.doubleOrNull ?: 0.0
        val code = cur["weather_code"]?.jsonPrimitive?.intOrNull ?: 0

        val hourlyObj = obj["hourly"]?.jsonObject
        val hTimes = hourlyObj?.get("time")?.jsonArray
        val hTemps = hourlyObj?.get("temperature_2m")?.jsonArray
        val hCodes = hourlyObj?.get("weather_code")?.jsonArray
        val hourlyPoints = mutableListOf<WeatherHourPoint>()
        if (hTimes != null && hTemps != null) {
            val count = minOf(12, hTimes.size, hTemps.size)
            for (i in 0 until count) {
                val rawTime = hTimes[i].jsonPrimitive.contentOrNull.orEmpty()
                val label = rawTime.substringAfter('T', rawTime).take(5)
                val t = hTemps[i].jsonPrimitive.doubleOrNull ?: continue
                val c = hCodes?.getOrNull(i)?.jsonPrimitive?.intOrNull ?: 0
                hourlyPoints.add(WeatherHourPoint(label, t, c))
            }
        }

        val dailyObj = obj["daily"]?.jsonObject
        val dDates = dailyObj?.get("time")?.jsonArray
        val dMax = dailyObj?.get("temperature_2m_max")?.jsonArray
        val dMin = dailyObj?.get("temperature_2m_min")?.jsonArray
        val dCodes = dailyObj?.get("weather_code")?.jsonArray
        val dProb = dailyObj?.get("precipitation_probability_max")?.jsonArray
        val dailyList = mutableListOf<WeatherDayForecast>()
        if (dDates != null && dMax != null && dMin != null) {
            val count = minOf(7, dDates.size, dMax.size, dMin.size)
            for (i in 0 until count) {
                dailyList.add(
                    WeatherDayForecast(
                        date = dDates[i].jsonPrimitive.contentOrNull.orEmpty(),
                        weatherCode = dCodes?.getOrNull(i)?.jsonPrimitive?.intOrNull ?: 0,
                        tempMax = dMax[i].jsonPrimitive.doubleOrNull ?: 0.0,
                        tempMin = dMin[i].jsonPrimitive.doubleOrNull ?: 0.0,
                        precipProb = dProb?.getOrNull(i)?.jsonPrimitive?.intOrNull
                    )
                )
            }
        }

        val airObj = airBody?.let {
            runCatching { json.parseToJsonElement(it).jsonObject["current"]?.jsonObject }.getOrNull()
        }
        val euAqi = airObj?.get("european_aqi")?.jsonPrimitive?.intOrNull
        val pm25 = airObj?.get("pm2_5")?.jsonPrimitive?.doubleOrNull

        WeatherForecastBundle(
            city = city,
            currentTemp = currentTemp,
            apparentTemp = apparentTemp,
            humidity = humidity,
            windSpeed = wind,
            weatherCode = code,
            tempUnit = if (useFahrenheit) "°F" else "°C",
            windUnit = "km/h",
            euAqi = euAqi,
            pm25 = pm25,
            hourlyNext12 = hourlyPoints,
            daily7 = dailyList
        )
    }.getOrNull()

    fun weatherCodeToZh(code: Int): String = when (code) {
        0 -> "晴朗"
        1 -> "大部晴朗"
        2 -> "局部多云"
        3 -> "阴天"
        45, 48 -> "有雾"
        51, 53, 55 -> "毛毛雨"
        61, 63, 65 -> "降雨"
        66, 67 -> "冻雨"
        71, 73, 75, 77 -> "降雪"
        80, 81, 82 -> "阵雨"
        85, 86 -> "阵雪"
        95, 96, 99 -> "雷暴"
        else -> "多云"
    }

    fun parseAvailableCountriesJson(body: String): List<HolidayCountry> = runCatching {
        json.parseToJsonElement(body).jsonArray.mapNotNull { el ->
            val obj = el.jsonObject
            val code = obj["countryCode"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            val name = obj["name"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            HolidayCountry(code, name)
        }
    }.getOrDefault(emptyList())

    fun parsePublicHolidaysJson(body: String): List<PublicHolidayItem> = runCatching {
        json.parseToJsonElement(body).jsonArray.mapNotNull { el ->
            val obj = el.jsonObject
            val date = obj["date"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            val local = obj["localName"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val en = obj["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val global = obj["global"]?.jsonPrimitive?.contentOrNull == "true"
            PublicHolidayItem(date, local.ifBlank { en }, en, global)
        }
    }.getOrDefault(emptyList())

    fun parseOpenLibrarySearchJson(body: String): List<BookSearchItem> = runCatching {
        val docs = json.parseToJsonElement(body).jsonObject["docs"]?.jsonArray ?: return@runCatching emptyList()
        docs.mapNotNull { el ->
            val obj = el.jsonObject
            val title = obj["title"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            val authors = obj["author_name"]?.jsonArray
                ?.mapNotNull { it.jsonPrimitive.contentOrNull }
                ?.take(3)
                ?.joinToString(", ")
                .orEmpty()
                .ifBlank { "未知作者" }
            val year = obj["first_publish_year"]?.jsonPrimitive?.intOrNull
            val isbn = obj["isbn"]?.jsonArray?.firstOrNull()?.jsonPrimitive?.contentOrNull
            val pub = obj["publisher"]?.jsonArray?.firstOrNull()?.jsonPrimitive?.contentOrNull
            BookSearchItem(title, authors, year, isbn, pub)
        }
    }.getOrDefault(emptyList())

    fun parseCrossrefSearchJson(body: String): List<AcademicPaperItem> = runCatching {
        val items = json.parseToJsonElement(body).jsonObject["message"]?.jsonObject
            ?.get("items")?.jsonArray ?: return@runCatching emptyList()
        items.mapNotNull { el ->
            val obj = el.jsonObject
            val title = obj["title"]?.jsonArray?.firstOrNull()?.jsonPrimitive?.contentOrNull
                ?: return@mapNotNull null
            val authors = obj["author"]?.jsonArray?.mapNotNull { a ->
                val ao = a.jsonObject
                listOfNotNull(
                    ao["given"]?.jsonPrimitive?.contentOrNull,
                    ao["family"]?.jsonPrimitive?.contentOrNull
                ).joinToString(" ").trim().takeIf { it.isNotBlank() }
            }?.take(4)?.joinToString(", ").orEmpty().ifBlank { "未知作者" }
            val container = obj["container-title"]?.jsonArray?.firstOrNull()?.jsonPrimitive?.contentOrNull
            val year = obj["published"]?.jsonObject?.get("date-parts")?.jsonArray
                ?.firstOrNull()?.jsonArray?.firstOrNull()?.jsonPrimitive?.intOrNull
            val doi = obj["DOI"]?.jsonPrimitive?.contentOrNull
            AcademicPaperItem(title, authors, container, year, doi)
        }
    }.getOrDefault(emptyList())

    fun parseGithubReposJson(body: String): List<GithubRepoItem> = runCatching {
        val items = json.parseToJsonElement(body).jsonObject["items"]?.jsonArray ?: return@runCatching emptyList()
        items.mapNotNull { el ->
            val obj = el.jsonObject
            val fullName = obj["full_name"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            val desc = obj["description"]?.jsonPrimitive?.contentOrNull.orEmpty().ifBlank { "暂无仓库简介" }
            val stars = obj["stargazers_count"]?.jsonPrimitive?.intOrNull ?: 0
            val forks = obj["forks_count"]?.jsonPrimitive?.intOrNull ?: 0
            val lang = obj["language"]?.jsonPrimitive?.contentOrNull
            val license = obj["license"]?.jsonObject?.get("spdx_id")?.jsonPrimitive?.contentOrNull
            val htmlUrl = obj["html_url"]?.jsonPrimitive?.contentOrNull ?: "https://github.com/$fullName"
            GithubRepoItem(fullName, desc, stars, forks, lang, license, htmlUrl)
        }
    }.getOrDefault(emptyList())

    fun parseGithubLatestReleaseJson(body: String): GithubReleaseInfo? = runCatching {
        val obj = json.parseToJsonElement(body).jsonObject
        val tag = obj["tag_name"]?.jsonPrimitive?.contentOrNull ?: return@runCatching null
        val title = obj["name"]?.jsonPrimitive?.contentOrNull ?: tag
        val published = obj["published_at"]?.jsonPrimitive?.contentOrNull?.take(10).orEmpty()
        val assets = obj["assets"]?.jsonArray?.mapNotNull {
            it.jsonObject["name"]?.jsonPrimitive?.contentOrNull
        }.orEmpty()
        val url = obj["html_url"]?.jsonPrimitive?.contentOrNull.orEmpty()
        GithubReleaseInfo(tag, title, published, assets, url)
    }.getOrNull()

    fun parseNpmPackageJson(body: String): PackageInfoResult? = runCatching {
        val obj = json.parseToJsonElement(body).jsonObject
        val name = obj["name"]?.jsonPrimitive?.contentOrNull ?: return@runCatching null
        val latest = obj["dist-tags"]?.jsonObject?.get("latest")?.jsonPrimitive?.contentOrNull ?: "-"
        val desc = obj["description"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val license = obj["license"]?.jsonPrimitive?.contentOrNull
        val homepage = obj["homepage"]?.jsonPrimitive?.contentOrNull
        PackageInfoResult("npm", name, latest, desc, license, homepage)
    }.getOrNull()

    fun parsePypiPackageJson(body: String): PackageInfoResult? = runCatching {
        val info = json.parseToJsonElement(body).jsonObject["info"]?.jsonObject ?: return@runCatching null
        val name = info["name"]?.jsonPrimitive?.contentOrNull ?: return@runCatching null
        val version = info["version"]?.jsonPrimitive?.contentOrNull ?: "-"
        val summary = info["summary"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val license = info["license"]?.jsonPrimitive?.contentOrNull?.take(40)
        val home = info["home_page"]?.jsonPrimitive?.contentOrNull
            ?: info["project_url"]?.jsonPrimitive?.contentOrNull
        PackageInfoResult("PyPI", name, version, summary, license, home)
    }.getOrNull()

    fun parseMavenSearchJson(body: String): List<PackageInfoResult> = runCatching {
        val docs = json.parseToJsonElement(body).jsonObject["response"]?.jsonObject
            ?.get("docs")?.jsonArray ?: return@runCatching emptyList()
        docs.mapNotNull { el ->
            val obj = el.jsonObject
            val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            val ver = obj["latestVersion"]?.jsonPrimitive?.contentOrNull ?: "-"
            val pkgType = obj["p"]?.jsonPrimitive?.contentOrNull ?: "jar"
            PackageInfoResult(
                ecosystem = "Maven",
                name = id,
                version = ver,
                description = "构件打包类型：$pkgType",
                license = null,
                homepage = "https://central.sonatype.com/artifact/${id.replace(':', '/')}"
            )
        }
    }.getOrDefault(emptyList())

    fun parseUsgsEarthquakeJson(body: String): List<EarthquakeEvent> = runCatching {
        val features = json.parseToJsonElement(body).jsonObject["features"]?.jsonArray ?: return@runCatching emptyList()
        features.mapNotNull { el ->
            val obj = el.jsonObject
            val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            val props = obj["properties"]?.jsonObject ?: return@mapNotNull null
            val mag = props["mag"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
            val place = props["place"]?.jsonPrimitive?.contentOrNull ?: "Unknown Location"
            val time = props["time"]?.jsonPrimitive?.longOrNull ?: 0L
            val tsunami = (props["tsunami"]?.jsonPrimitive?.intOrNull ?: 0) == 1
            val url = props["url"]?.jsonPrimitive?.contentOrNull
            val depth = obj["geometry"]?.jsonObject?.get("coordinates")?.jsonArray
                ?.getOrNull(2)?.jsonPrimitive?.doubleOrNull ?: 0.0
            EarthquakeEvent(id, mag, place, time, depth, tsunami, url)
        }
    }.getOrDefault(emptyList())
}
