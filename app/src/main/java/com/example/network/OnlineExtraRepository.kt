package com.example.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class OnlineExtraRepository(private val baseRepo: OnlineToolkitRepository) {

    suspend fun lookupDns(
        domainInput: String,
        recordType: String,
        useGoogleResolver: Boolean
    ): Result<DnsLookupResult> = withContext(Dispatchers.IO) {
        val domain = SafeUrlValidator.validateSanitizedPingHost(domainInput)
            .getOrElse { return@withContext Result.failure(it) }
        val safeType = recordType.uppercase().takeIf {
            it in setOf("A", "AAAA", "CNAME", "MX", "TXT", "NS", "CAA")
        } ?: "A"
        val encodedDomain = URLEncoder.encode(domain, "UTF-8")
        val endpoint = if (useGoogleResolver) {
            "https://dns.google/resolve?name=$encodedDomain&type=$safeType"
        } else {
            "https://cloudflare-dns.com/dns-query?name=$encodedDomain&type=$safeType"
        }
        val resolverLabel = if (useGoogleResolver) "Google 8.8.8.8 DoH" else "Cloudflare 1.1.1.1 DoH"
        val res = baseRepo.getString(endpoint, "application/dns-json")
        val parsed = res.getOrNull()?.let {
            OnlineExtraParsers.parseDohDnsJson(it, domain, resolverLabel)
        }
        if (parsed != null) Result.success(parsed)
        else Result.failure(res.exceptionOrNull() ?: IllegalStateException("DNS 解析查询失败"))
    }

    suspend fun lookupRdap(domainInput: String): Result<RdapDomainInfo> =
        withContext(Dispatchers.IO) {
            val domain = SafeUrlValidator.validateSanitizedPingHost(domainInput)
                .getOrElse { return@withContext Result.failure(it) }
            val encodedDomain = URLEncoder.encode(domain, "UTF-8")
            val res = baseRepo.getString("https://rdap.org/domain/$encodedDomain", "application/rdap+json, application/json")
            val parsed = res.getOrNull()?.let { OnlineExtraParsers.parseRdapJson(it, domain) }
            if (parsed != null) Result.success(parsed)
            else Result.failure(res.exceptionOrNull() ?: IllegalStateException("未查询到该域名的 RDAP 注册档案"))
        }

    suspend fun searchCities(query: String): Result<List<CityGeoItem>> =
        withContext(Dispatchers.IO) {
            val clean = query.trim()
            if (clean.isBlank()) return@withContext Result.failure(IllegalArgumentException("请输入城市名"))
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val url = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=12&language=zh&format=json"
            val res = baseRepo.getString(url)
            res.map { OnlineExtraParsers.parseGeocodingJson(it) }
        }

    suspend fun fetchWeather(city: CityGeoItem, useFahrenheit: Boolean = false): Result<WeatherForecastBundle> =
        withContext(Dispatchers.IO) {
            val unitParam = if (useFahrenheit) "&temperature_unit=fahrenheit" else ""
            val forecastUrl =
                "https://api.open-meteo.com/v1/forecast?latitude=${city.latitude}&longitude=${city.longitude}" +
                    "&current=temperature_2m,apparent_temperature,relative_humidity_2m,wind_speed_10m,weather_code" +
                    "&hourly=temperature_2m,weather_code&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
                    "&timezone=auto$unitParam"
            val airUrl =
                "https://air-quality-api.open-meteo.com/v1/air-quality?latitude=${city.latitude}&longitude=${city.longitude}" +
                    "&current=european_aqi,pm2_5"

            val forecastRes = baseRepo.getString(forecastUrl)
            val airBody = baseRepo.getString(airUrl).getOrNull()
            val bundle = forecastRes.getOrNull()?.let {
                OnlineExtraParsers.parseWeatherForecastBundle(it, airBody, city, useFahrenheit)
            }
            if (bundle != null) Result.success(bundle)
            else Result.failure(forecastRes.exceptionOrNull() ?: IllegalStateException("获取天气预报失败"))
        }

    suspend fun fetchHolidayCountries(): Result<List<HolidayCountry>> =
        withContext(Dispatchers.IO) {
            val res = baseRepo.getString("https://date.nager.at/api/v3/AvailableCountries")
            res.map { OnlineExtraParsers.parseAvailableCountriesJson(it) }
        }

    suspend fun fetchPublicHolidays(year: Int, countryCode: String): Result<List<PublicHolidayItem>> =
        withContext(Dispatchers.IO) {
            val safeYear = year.coerceIn(2000, 2040)
            val safeCountry = countryCode.uppercase().take(2)
            val res = baseRepo.getString("https://date.nager.at/api/v3/PublicHolidays/$safeYear/$safeCountry")
            res.map { OnlineExtraParsers.parsePublicHolidaysJson(it) }
        }

    suspend fun searchBooks(query: String): Result<List<BookSearchItem>> =
        withContext(Dispatchers.IO) {
            val clean = query.trim()
            if (clean.isBlank()) return@withContext Result.failure(IllegalArgumentException("请输入书名、作者或 ISBN"))
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val res = baseRepo.getString("https://openlibrary.org/search.json?q=$encoded&limit=15")
            res.map { OnlineExtraParsers.parseOpenLibrarySearchJson(it) }
        }

    suspend fun searchPapers(query: String): Result<List<AcademicPaperItem>> =
        withContext(Dispatchers.IO) {
            val clean = query.trim()
            if (clean.isBlank()) return@withContext Result.failure(IllegalArgumentException("请输入论文关键词或 DOI"))
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val res = baseRepo.getString("https://api.crossref.org/works?query=$encoded&rows=12")
            res.map { OnlineExtraParsers.parseCrossrefSearchJson(it) }
        }

    suspend fun searchGithubRepos(
        query: String,
        language: String = "",
        sort: String = "stars"
    ): Result<List<GithubRepoItem>> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isBlank()) return@withContext Result.failure(IllegalArgumentException("请输入搜索关键词"))
        val fullQuery = if (language.isNotBlank()) "$clean language:$language" else clean
        val safeSort = if (sort in setOf("stars", "forks", "updated")) sort else "stars"
        val encoded = URLEncoder.encode(fullQuery, "UTF-8")
        val url = "https://api.github.com/search/repositories?q=$encoded&sort=$safeSort&order=desc&per_page=15"
        val res = baseRepo.getString(url, "application/vnd.github+json")
        res.map { OnlineExtraParsers.parseGithubReposJson(it) }
    }

    suspend fun fetchGithubLatestRelease(fullName: String): Result<GithubReleaseInfo> =
        withContext(Dispatchers.IO) {
            val clean = fullName.trim().removePrefix("https://github.com/").trim('/')
            if ('/' !in clean) {
                return@withContext Result.failure(IllegalArgumentException("请输入 owner/repo 格式"))
            }
            val url = "https://api.github.com/repos/$clean/releases/latest"
            val res = baseRepo.getString(url, "application/vnd.github+json")
            val parsed = res.getOrNull()?.let { OnlineExtraParsers.parseGithubLatestReleaseJson(it) }
            if (parsed != null) Result.success(parsed)
            else Result.failure(IllegalStateException("该仓库暂无公开发布的 Release 版本"))
        }

    suspend fun lookupPackage(ecosystem: String, query: String): Result<List<PackageInfoResult>> =
        withContext(Dispatchers.IO) {
            val clean = query.trim()
            if (clean.isBlank()) return@withContext Result.failure(IllegalArgumentException("请输入包名或依赖坐标"))
            val encoded = URLEncoder.encode(clean, "UTF-8")
            when (ecosystem) {
                "npm" -> {
                    val res = baseRepo.getString("https://registry.npmjs.org/$encoded")
                    val pkg = res.getOrNull()?.let { OnlineExtraParsers.parseNpmPackageJson(it) }
                    if (pkg != null) Result.success(listOf(pkg))
                    else Result.failure(IllegalStateException("npm 未找到包「$clean」"))
                }
                "PyPI" -> {
                    val res = baseRepo.getString("https://pypi.org/pypi/$encoded/json")
                    val pkg = res.getOrNull()?.let { OnlineExtraParsers.parsePypiPackageJson(it) }
                    if (pkg != null) Result.success(listOf(pkg))
                    else Result.failure(IllegalStateException("PyPI 未找到包「$clean」"))
                }
                else -> {
                    val res = baseRepo.getString("https://search.maven.org/solrsearch/select?q=$encoded&rows=12&wt=json")
                    res.map { OnlineExtraParsers.parseMavenSearchJson(it) }
                }
            }
        }

    suspend fun fetchEarthquakes(minMagnitude: Double, daysBack: Int): Result<List<EarthquakeEvent>> =
        withContext(Dispatchers.IO) {
            val nowMs = System.currentTimeMillis()
            val startMs = nowMs - daysBack.coerceIn(1, 30) * 86_400_000L
            val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val startStr = fmt.format(Date(startMs))
            val url =
                "https://earthquake.usgs.gov/fdsnws/event/1/query?format=geojson" +
                    "&starttime=$startStr&minmagnitude=$minMagnitude&orderby=time&limit=30"
            val res = baseRepo.getString(url)
            res.map { OnlineExtraParsers.parseUsgsEarthquakeJson(it) }
        }
}
