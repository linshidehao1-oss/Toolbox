package com.example

import androidx.compose.ui.graphics.Color
import com.example.data.BackgroundSyncSettings
import com.example.data.WidgetAppearanceSettings
import com.example.model.ToolCategory
import com.example.model.ToolboxCatalog
import com.example.network.CityGeoItem
import com.example.network.EarthquakeEvent
import com.example.network.ExchangeRateSnapshot
import com.example.network.OnlineAudioParsers
import com.example.network.OnlineExtraParsers
import com.example.network.OnlinePayloadParsers
import com.example.network.OnlinePhase2Parsers
import com.example.network.OnlinePhase2Repository
import com.example.network.OnlineToolkitRepository
import com.example.network.SafeUrlValidator
import com.example.network.mergeCurrencyList
import com.example.util.ToolboxLinks
import com.example.widget.WidgetFormatters
import com.example.widget.WidgetStyleHelper
import com.example.worker.BackgroundSyncLogic
import com.example.ui.screens.tools.efficiency.BitWidth
import com.example.ui.screens.tools.efficiency.CompareDimension
import com.example.ui.screens.tools.efficiency.CompareItem
import com.example.ui.screens.tools.efficiency.CompareUnit
import com.example.ui.screens.tools.efficiency.RadixBase
import com.example.ui.screens.tools.efficiency.RepaymentMethod
import com.example.ui.screens.tools.efficiency.SplitMemberInput
import com.example.ui.screens.tools.efficiency.TextTransformAction
import com.example.ui.screens.tools.efficiency.UnitCatalog
import com.example.ui.screens.tools.efficiency.applyTextTransform
import com.example.ui.screens.tools.efficiency.calculateLoanSummary
import com.example.ui.screens.tools.efficiency.calculateSplitTransfers
import com.example.ui.screens.tools.efficiency.computeTextStats
import com.example.ui.screens.tools.efficiency.evaluateMathExpression
import com.example.ui.screens.tools.efficiency.formatCountdownSeconds
import com.example.ui.screens.tools.efficiency.formatStopwatchMillis
import com.example.ui.screens.tools.efficiency.formatValueInRadix
import com.example.ui.screens.tools.efficiency.parseRadixInput
import com.example.ui.screens.tools.games.MineCell
import com.example.ui.screens.tools.games.SwipeDir2048
import com.example.ui.screens.tools.games.applySwipe2048
import com.example.ui.screens.tools.games.generateMinefield
import com.example.ui.screens.tools.games.hasMovesRemaining2048
import com.example.ui.screens.tools.games.revealMineCell
import com.example.ui.screens.tools.quick.calculateContrastRatio
import com.example.ui.screens.tools.quick.convertRmbToUppercase
import com.example.ui.screens.tools.quick.decodeFromMorse
import com.example.ui.screens.tools.quick.encodeQrMatrix
import com.example.ui.screens.tools.quick.encodeToMorse
import com.example.ui.screens.tools.quick.evaluatePasswordStrength
import com.example.ui.screens.tools.quick.generateSecurePassword
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolboxLogicTest {

    @Test
    fun calculator_evaluatesExpressionsAndSqrtCorrectly() {
        assertEquals("14", evaluateMathExpression("2+3×4"))
        assertEquals("20", evaluateMathExpression("(2+3)×4"))
        assertEquals("2.5", evaluateMathExpression("5÷2"))
        assertEquals("0.25", evaluateMathExpression("25%"))
        assertEquals("5", evaluateMathExpression("√(9)+2"))
        assertNull(evaluateMathExpression("5÷0"))
        assertNull(evaluateMathExpression("√(-4)"))
    }

    @Test
    fun rmbConverter_formatsFinancialUppercase() {
        assertEquals("零元整", convertRmbToUppercase("0"))
        assertEquals("壹佰元整", convertRmbToUppercase("100"))
        assertEquals("壹仟贰佰叁拾肆元伍角陆分", convertRmbToUppercase("1234.56"))
        assertEquals("壹拾万零伍拾元捌角整", convertRmbToUppercase("100050.8"))
        assertEquals("伍分", convertRmbToUppercase("0.05"))
    }

    @Test
    fun unitConverter_convertsTemperatureAndWeight() {
        val tempUnits = UnitCatalog.categories.first { it.name == "温度" }.units
        val celsius = tempUnits.first { it.id == "c" }
        val fahrenheit = tempUnits.first { it.id == "f" }
        assertEquals(212.0, fahrenheit.fromBase(celsius.toBase(100.0)), 0.0001)

        val weightUnits = UnitCatalog.categories.first { it.name == "重量" }.units
        val kg = weightUnits.first { it.id == "kg" }
        val jin = weightUnits.first { it.id == "jin" }
        assertEquals(2.0, jin.fromBase(kg.toBase(1.0)), 0.0001)
    }

    @Test
    fun priceCompare_handlesCouponsAndMultiPacks() {
        val singlePack = CompareItem(1, "A", "19.9", "0", "1", "500", CompareUnit.GRAM)
        val multiPackWithCoupon = CompareItem(2, "B", "45.0", "5", "2", "600", CompareUnit.GRAM)
        val p1 = singlePack.unitPrice(CompareDimension.WEIGHT)!!
        val p2 = multiPackWithCoupon.unitPrice(CompareDimension.WEIGHT)!!
        assertEquals(3.98, p1, 0.001)
        assertEquals(3.333, p2, 0.001)
        assertTrue(p2 < p1)
    }

    @Test
    fun qrEncoder_generatesValidMatrixWithErrorCorrection() {
        val matrix = encodeQrMatrix("轻巧工具箱 https://example.com", ErrorCorrectionLevel.H)
        assertNotNull(matrix)
        assertTrue(matrix!!.width >= 21)
    }

    @Test
    fun catalog_separates46OfflineToolsAnd20OnlineToolsAcross4Categories() {
        assertEquals(46, ToolboxCatalog.offlineTools.size)
        assertEquals(20, ToolboxCatalog.onlineTools.size)
        assertEquals(66, ToolboxCatalog.allTools.size)
        assertEquals(12, ToolboxCatalog.efficiencyTools.size)
        assertEquals(14, ToolboxCatalog.lifeTools.size)
        assertEquals(10, ToolboxCatalog.quickTools.size)
        assertEquals(10, ToolboxCatalog.gameTools.size)
        assertEquals(ToolCategory.LIFE, ToolCategory.fromKey("life"))
        assertEquals(ToolCategory.GAMES, ToolCategory.fromKey("games"))
        assertEquals(ToolCategory.ONLINE_NET, ToolCategory.fromKey("online_net"))
        assertEquals(ToolCategory.ONLINE_FINANCE_LIFE, ToolCategory.fromKey("online_life"))
        assertEquals(ToolCategory.ONLINE_KNOWLEDGE, ToolCategory.fromKey("online_knowledge"))
        assertEquals(ToolCategory.ONLINE_EXPLORE, ToolCategory.fromKey("online_explore"))
        assertEquals(14, ToolboxCatalog.toolsForCategory(ToolCategory.LIFE).size)
        assertEquals(10, ToolboxCatalog.toolsForCategory(ToolCategory.GAMES).size)
        assertEquals(5, ToolboxCatalog.toolsForCategory(ToolCategory.ONLINE_NET).size)
        assertEquals(5, ToolboxCatalog.toolsForCategory(ToolCategory.ONLINE_FINANCE_LIFE).size)
        assertEquals(5, ToolboxCatalog.toolsForCategory(ToolCategory.ONLINE_KNOWLEDGE).size)
        assertEquals(5, ToolboxCatalog.toolsForCategory(ToolCategory.ONLINE_EXPLORE).size)
        assertTrue(ToolboxCatalog.onlineTools.all { it.isOnlineOnly })
        assertTrue(ToolboxCatalog.offlineTools.none { it.isOnlineOnly })
    }

    @Test
    fun passwordGenerator_respectsCharacterSetsAndAmbiguousFilter() {
        val pwd = generateSecurePassword(
            length = 20,
            includeUppercase = true,
            includeLowercase = true,
            includeDigits = true,
            includeSymbols = false,
            excludeAmbiguous = true
        )
        assertEquals(20, pwd.length)
        assertTrue(pwd.any { it.isUpperCase() })
        assertTrue(pwd.any { it.isLowerCase() })
        assertTrue(pwd.any { it.isDigit() })
        assertFalse(pwd.any { it in setOf('0', 'O', '1', 'l', 'I') })
        val strength = evaluatePasswordStrength(20, true, true, true, false, true)
        assertTrue(strength.entropyBits > 80.0)
    }

    @Test
    fun morseCodec_encodesAndDecodesSosAndWords() {
        assertEquals("... --- ...", encodeToMorse("SOS"))
        assertEquals("SOS", decodeFromMorse("... --- ..."))
        val roundTrip = decodeFromMorse(encodeToMorse("HELLO 2026"))
        assertEquals("HELLO 2026", roundTrip)
    }

    @Test
    fun contrastAndLoanCalculator_computeExpectedResults() {
        val bwRatio = calculateContrastRatio(Color.Black, Color.White)
        assertEquals(21.0, bwRatio, 0.05)

        val eqInstallment = calculateLoanSummary(100.0, 30, 3.10, RepaymentMethod.EQUAL_INSTALLMENT)!!
        assertEquals(4270.16, eqInstallment.firstMonthPayment, 1.0)
        assertEquals(360, eqInstallment.schedule.size)

        val eqPrincipal = calculateLoanSummary(100.0, 30, 3.10, RepaymentMethod.EQUAL_PRINCIPAL)!!
        assertTrue(eqPrincipal.totalInterest < eqInstallment.totalInterest)
        assertTrue(eqPrincipal.monthlyDecrease > 0.0)
    }

    @Test
    fun splitBillAndBaseConverter_computeCorrectOutputs() {
        val settlement = calculateSplitTransfers(
            listOf(
                SplitMemberInput(1, "A", "300", 1.0),
                SplitMemberInput(2, "B", "0", 1.0),
                SplitMemberInput(3, "C", "0", 1.0)
            )
        )
        assertEquals(100.0, settlement.perShareYuan, 0.01)
        assertEquals(2, settlement.transfers.size)
        assertEquals(200.0, settlement.transfers.sumOf { it.amountYuan }, 0.01)

        assertEquals(255L, parseRadixInput("FF", RadixBase.HEX))
        assertEquals("FF", formatValueInRadix(255L, RadixBase.HEX, BitWidth.BIT_8, signedDec = true))
        assertEquals("-1", formatValueInRadix(255L, RadixBase.DEC, BitWidth.BIT_8, signedDec = true))
        assertEquals("255", formatValueInRadix(255L, RadixBase.DEC, BitWidth.BIT_8, signedDec = false))
        assertEquals("1111 1111", formatValueInRadix(255L, RadixBase.BIN, BitWidth.BIT_8, signedDec = false))
    }

    @Test
    fun textToolsAndStopwatch_computeExpectedOutputs() {
        val sample = "你好 Android!\n\n你好 Android!\n  Kotlin   Code  "
        val stats = computeTextStats(sample)
        assertEquals(4, stats.cjkChars)
        assertEquals(4, stats.latinWords)
        assertEquals(3, stats.nonEmptyLines)

        val cleaned = applyTextTransform(sample, TextTransformAction.REMOVE_EMPTY_LINES)
        val deduped = applyTextTransform(cleaned, TextTransformAction.DEDUPLICATE_LINES)
        val collapsed = applyTextTransform(deduped, TextTransformAction.COLLAPSE_SPACES)
        assertEquals("你好 Android!\nKotlin Code", collapsed)

        assertEquals("01:05.34", formatStopwatchMillis(65_340L))
        assertEquals("03:00", formatCountdownSeconds(180_000L))
    }

    @Test
    fun game2048_mergesAndDetectsMovesCorrectly() {
        val rowBoard = listOf(
            2, 2, 4, 4,
            0, 0, 0, 0,
            0, 0, 0, 0,
            0, 0, 0, 0
        )
        val swipeLeft = applySwipe2048(rowBoard, SwipeDir2048.LEFT)
        assertTrue(swipeLeft.moved)
        assertEquals(12, swipeLeft.scoreGained)
        assertEquals(listOf(4, 8, 0, 0), swipeLeft.board.subList(0, 4))

        val deadBoard = listOf(
            2, 4, 2, 4,
            4, 2, 4, 2,
            2, 4, 2, 4,
            4, 2, 4, 2
        )
        assertFalse(hasMovesRemaining2048(deadBoard))
    }

    @Test
    fun minesweeper_safeStartAndFloodRevealWork() {
        val board = generateMinefield(gridSize = 9, mineCount = 10, safeIndex = 40, random = kotlin.random.Random(42))
        assertEquals(81, board.size)
        assertEquals(10, board.count { it.isMine })
        assertFalse(board[40].isMine)

        val step1 = revealMineCell(board, gridSize = 9, index = 40)
        assertFalse(step1.hitMine)
        assertTrue(step1.board[40].isRevealed)

        // Small deterministic win check on 3x3 with 1 mine at index 0
        val tinyBoard = listOf(
            MineCell(isMine = true), MineCell(adjacentMines = 1), MineCell(adjacentMines = 0),
            MineCell(adjacentMines = 1), MineCell(adjacentMines = 1), MineCell(adjacentMines = 0),
            MineCell(adjacentMines = 0), MineCell(adjacentMines = 0), MineCell(adjacentMines = 0)
        )
        val clearStep = revealMineCell(tinyBoard, gridSize = 3, index = 8)
        assertFalse(clearStep.hitMine)
        assertTrue(clearStep.won)
    }

    @Test
    fun safeUrlValidator_blocksSchemesAndPrivateIps() {
        assertTrue(SafeUrlValidator.normalizeAndValidateHttpUrl("file:///etc/passwd").isFailure)
        assertTrue(SafeUrlValidator.normalizeAndValidateHttpUrl("javascript:alert(1)").isFailure)
        assertTrue(SafeUrlValidator.normalizeAndValidateHttpUrl("http://localhost:8080/test").isFailure)
        assertTrue(SafeUrlValidator.normalizeAndValidateHttpUrl("https://user:pass@example.com").isFailure)
        assertTrue(SafeUrlValidator.normalizeAndValidateHttpUrl("example.com/path").isSuccess)

        assertTrue(SafeUrlValidator.validateSanitizedPingHost("localhost").isFailure)
        assertTrue(SafeUrlValidator.validateSanitizedPingHost("api.example.local").isFailure)
        assertEquals("github.com", SafeUrlValidator.validateSanitizedPingHost("https://github.com/org/repo").getOrNull())

        assertFalse(SafeUrlValidator.isPublicInetAddress(java.net.InetAddress.getByAddress(byteArrayOf(127, 0, 0, 1))))
        assertFalse(SafeUrlValidator.isPublicInetAddress(java.net.InetAddress.getByAddress(byteArrayOf(10, 0, 0, 1))))
        assertFalse(SafeUrlValidator.isPublicInetAddress(java.net.InetAddress.getByAddress(byteArrayOf(172.toByte(), 16, 0, 5))))
        assertFalse(SafeUrlValidator.isPublicInetAddress(java.net.InetAddress.getByAddress(byteArrayOf(192.toByte(), 168.toByte(), 1, 1))))
        assertFalse(SafeUrlValidator.isPublicInetAddress(java.net.InetAddress.getByAddress(byteArrayOf(169.toByte(), 254.toByte(), 169.toByte(), 254.toByte()))))
        assertFalse(SafeUrlValidator.isPublicInetAddress(java.net.InetAddress.getByAddress(byteArrayOf(100, 64, 0, 1))))
        assertTrue(SafeUrlValidator.isPublicInetAddress(java.net.InetAddress.getByAddress(byteArrayOf(1, 1, 1, 1))))
        assertTrue(SafeUrlValidator.isPublicInetAddress(java.net.InetAddress.getByAddress(byteArrayOf(8, 8, 8, 8))))
    }

    @Test
    fun onlineParsers_parsePublicApiPayloadsAndCrossRates() {
        val frankfurterJson = """
            {"amount":1.0,"base":"CNY","date":"2026-12-17","rates":{"USD":0.14,"EUR":0.13,"JPY":21.0}}
        """.trimIndent()
        val snap = OnlinePayloadParsers.parseFrankfurterRatesJson(frankfurterJson, 123456L)!!
        assertEquals("CNY", snap.base)
        assertEquals(14.0, OnlinePayloadParsers.computeCrossRate(100.0, "CNY", "USD", snap)!!, 0.001)
        assertEquals(15000.0, OnlinePayloadParsers.computeCrossRate(100.0, "USD", "JPY", snap)!!, 0.01)

        val encoded = OnlinePayloadParsers.encodeSnapshot(snap)
        val decoded = OnlinePayloadParsers.decodeSnapshot(encoded)!!
        assertEquals(snap.base, decoded.base)
        assertEquals(snap.rates["JPY"]!!, decoded.rates["JPY"]!!, 0.0001)

        val hitokoto = OnlinePayloadParsers.parseHitokotoJson(
            """{"hitokoto":"保持热爱，奔赴山海。","from":"轻巧工具箱","from_who":"开源","type":"d"}"""
        )!!
        assertEquals("保持热爱，奔赴山海。", hitokoto.text)
        assertEquals("文学", hitokoto.categoryLabel)

        val events = OnlinePayloadParsers.parseOnThisDayJson(
            """{"events":[{"year":1903,"text":"Wright brothers flight","pages":[{"normalizedtitle":"Wright_brothers"}]}]}""",
            "en"
        )
        assertEquals(1, events.size)
        assertEquals(1903, events[0].year)
        assertEquals("Wright brothers", events[0].title)

        val dict = OnlinePayloadParsers.parseDictionaryJson(
            """[{"word":"hello","phonetic":"/həˈləʊ/","phonetics":[{"text":"/həˈləʊ/","audio":"//ssl.gstatic.com/dictionary/static/sounds/20200429/hello--_gb_1.mp3"}],"meanings":[{"partOfSpeech":"exclamation","definitions":[{"definition":"used as a greeting","example":"hello there!"}]}]}]"""
        )!!
        assertEquals("hello", dict.word)
        assertEquals("/həˈləʊ/", dict.phonetic)
        assertEquals("https://ssl.gstatic.com/dictionary/static/sounds/20200429/hello--_gb_1.mp3", dict.audioUrl)
        assertEquals(1, dict.meanings.size)

        val title = OnlinePayloadParsers.extractHtmlTitle("<html><head><title>Open Source &amp; Kotlin</title></head></html>")
        assertEquals("Open Source & Kotlin", title)

        val cleanedUrl = OnlinePayloadParsers.stripTrackingParams("https://example.com/post?id=42&utm_source=x&fbclid=abc&spm=123")
        assertEquals("https://example.com/post?id=42", cleanedUrl)

        val openErSnap = OnlinePayloadParsers.parseOpenErRatesJson(
            """{"result":"success","base_code":"USD","time_last_update_utc":"Thu, 17 Dec 2026","rates":{"USD":1.0,"CNY":7.1,"ZZZ":12.34}}""",
            999L
        )!!
        assertTrue(mergeCurrencyList(openErSnap).any { it.code == "ZZZ" })
    }

    @Test
    fun onlineExtraParsers_parseDnsWeatherHolidayBooksGithubPackagesAndQuakes() {
        val dns = OnlineExtraParsers.parseDohDnsJson(
            """{"Status":0,"Answer":[{"name":"github.com.","type":1,"TTL":60,"data":"140.82.112.4"}]}""",
            "github.com",
            "Cloudflare DoH"
        )!!
        assertEquals(0, dns.status)
        assertEquals(1, dns.records.size)
        assertEquals("A", dns.records[0].typeLabel)
        assertEquals("140.82.112.4", dns.records[0].data)

        val cities = OnlineExtraParsers.parseGeocodingJson(
            """{"results":[{"name":"Shanghai","country":"China","admin1":"Shanghai","latitude":31.22,"longitude":121.46,"timezone":"Asia/Shanghai"}]}"""
        )
        assertEquals(1, cities.size)
        val weather = OnlineExtraParsers.parseWeatherForecastBundle(
            forecastBody = """{"current":{"temperature_2m":18.5,"apparent_temperature":17.2,"relative_humidity_2m":60,"wind_speed_10m":12.0,"weather_code":1},"hourly":{"time":["2026-12-17T10:00"],"temperature_2m":[18.5],"weather_code":[1]},"daily":{"time":["2026-12-17"],"temperature_2m_max":[20.0],"temperature_2m_min":[11.0],"weather_code":[1],"precipitation_probability_max":[10]}}""",
            airBody = """{"current":{"european_aqi":32,"pm2_5":11.4}}""",
            city = CityGeoItem("Shanghai", "China", "Shanghai", 31.22, 121.46, "Asia/Shanghai"),
            useFahrenheit = false
        )!!
        assertEquals(18.5, weather.currentTemp, 0.01)
        assertEquals(32, weather.euAqi)
        assertEquals(1, weather.daily7.size)

        val holidays = OnlineExtraParsers.parsePublicHolidaysJson(
            """[{"date":"2026-01-01","localName":"元旦","name":"New Year's Day","global":true}]"""
        )
        assertEquals(1, holidays.size)
        assertEquals("元旦", holidays[0].localName)

        val books = OnlineExtraParsers.parseOpenLibrarySearchJson(
            """{"docs":[{"title":"Clean Code","author_name":["Robert C. Martin"],"first_publish_year":2008,"isbn":["9780132350884"],"publisher":["Prentice Hall"]}]}"""
        )
        assertEquals(1, books.size)
        assertEquals("Clean Code", books[0].title)
        assertEquals("9780132350884", books[0].isbn)

        val repos = OnlineExtraParsers.parseGithubReposJson(
            """{"items":[{"full_name":"JetBrains/kotlin","description":"The Kotlin Programming Language","stargazers_count":50000,"forks_count":5800,"language":"Kotlin","license":{"spdx_id":"Apache-2.0"},"html_url":"https://github.com/JetBrains/kotlin"}]}"""
        )
        assertEquals(1, repos.size)
        assertEquals("JetBrains/kotlin", repos[0].fullName)
        assertEquals("Apache-2.0", repos[0].licenseName)

        val npmPkg = OnlineExtraParsers.parseNpmPackageJson(
            """{"name":"axios","dist-tags":{"latest":"1.7.9"},"description":"Promise based HTTP client","license":"MIT","homepage":"https://axios-http.com"}"""
        )!!
        assertEquals("1.7.9", npmPkg.version)

        val quakes = OnlineExtraParsers.parseUsgsEarthquakeJson(
            """{"features":[{"id":"us123","properties":{"mag":6.1,"place":"120 km E of Tokyo","time":1700000000000,"tsunami":0,"url":"https://earthquake.usgs.gov/earthquakes/eventpage/us123"},"geometry":{"coordinates":[141.0,35.5,35.2]}}]}"""
        )
        assertEquals(1, quakes.size)
        assertEquals(6.1, quakes[0].magnitude, 0.01)
        assertEquals(35.2, quakes[0].depthKm, 0.01)
    }

    @Test
    fun onlinePhase2Parsers_parseHistoryFoodCountriesRssArxivOsvMusicHnAndSpace() {
        val hist = OnlinePhase2Parsers.parseFrankfurterHistoryJson(
            """{"rates":{"2026-12-02":{"CNY":7.12},"2026-12-01":{"CNY":7.10}}}""",
            "CNY"
        )
        assertEquals(2, hist.size)
        assertEquals("2026-12-01", hist[0].date)
        assertEquals(7.10, hist[0].rate, 0.001)

        val food = OnlinePhase2Parsers.parseOpenFoodFactsProductJson(
            """{"status":1,"code":"3017620422003","product":{"product_name":"Nutella","brands":"Ferrero","nutriscore_grade":"e","nutriments":{"energy-kcal_100g":539,"sugars_100g":56.3}}}"""
        )!!
        assertEquals("Nutella", food.name)
        assertEquals("E", food.nutriScore)
        assertEquals(539.0, food.caloriesKcal!!, 0.1)

        val countries = OnlinePhase2Parsers.parseRestCountriesJson(
            """[{"name":{"common":"Japan"},"translations":{"zho":{"common":"日本"}},"cca2":"JP","flag":"🇯🇵","capital":["Tokyo"],"region":"Asia","subregion":"Eastern Asia","population":125000000,"area":377930.0,"idd":{"root":"+8","suffixes":["1"]},"currencies":{"JPY":{"name":"Japanese yen"}},"languages":{"jpn":"Japanese"},"timezones":["UTC+09:00"],"car":{"side":"left"}}]"""
        )
        assertEquals(1, countries.size)
        assertEquals("日本", countries[0].zhName)
        assertEquals("+81", countries[0].callingCode)
        assertEquals("靠左行驶", countries[0].drivingSide)

        val rssXml = """
            <!DOCTYPE rss [<!ENTITY xxe "bad">]>
            <rss version="2.0"><channel><item>
            <title>Kotlin 2.4 &amp; Compose</title>
            <link>https://kotlinlang.org/news</link>
            <pubDate>Tue, 15 Dec 2026</pubDate>
            <description>&lt;p&gt;Fast UI framework&lt;/p&gt;</description>
            </item></channel></rss>
        """.trimIndent()
        val rssItems = OnlinePhase2Parsers.parseRssOrAtomXml(rssXml)
        assertEquals(1, rssItems.size)
        assertEquals("Kotlin 2.4 & Compose", rssItems[0].title)
        assertEquals("Fast UI framework", rssItems[0].summary)

        val arxivXml = """
            <feed xmlns="http://www.w3.org/2005/Atom"><entry>
            <id>http://arxiv.org/abs/2601.00001v1</id>
            <title>  Attention Is All You Need  </title>
            <summary>We propose Transformer.</summary>
            <published>2026-01-01T00:00:00Z</published>
            <author><name>Ashish Vaswani</name></author>
            <category term="cs.AI" />
            <link title="pdf" href="https://arxiv.org/pdf/2601.00001v1" />
            </entry></feed>
        """.trimIndent()
        val arxiv = OnlinePhase2Parsers.parseArxivAtomXml(arxivXml)
        assertEquals(1, arxiv.size)
        assertEquals("2601.00001v1", arxiv[0].id)
        assertEquals("cs.AI", arxiv[0].primaryCategory)

        val vulns = OnlinePhase2Parsers.parseOsvQueryJson(
            """{"vulns":[{"id":"GHSA-1234","summary":"SSRF issue","database_specific":{"severity":"HIGH"},"aliases":["CVE-2026-0001"]}]}"""
        )
        assertEquals(1, vulns.size)
        assertEquals("GHSA-1234", vulns[0].id)
        assertEquals("HIGH", vulns[0].severityLabel)

        val tracks = OnlinePhase2Parsers.parseItunesSearchJson(
            """{"results":[{"trackName":"Mojito","artistName":"Jay Chou","collectionName":"Greatest Works","previewUrl":"https://audio-ssl.itunes.apple.com/test.m4a","primaryGenreName":"Mandopop","trackTimeMillis":185000,"releaseDate":"2020-06-12T07:00:00Z"}]}"""
        )
        assertEquals(1, tracks.size)
        assertEquals("Mojito", tracks[0].trackName)
        assertEquals(185, tracks[0].durationSec)

        assertEquals(listOf(101L, 102L), OnlinePhase2Parsers.parseHnIdList("[101, 102]"))
        val hnStory = OnlinePhase2Parsers.parseHnStoryJson(
            """{"id":101,"title":"Show HN: Open Source Toolbox","url":"https://github.com/test","by":"dev","score":256,"descendants":42,"time":1700000000,"kids":[201]}"""
        )!!
        assertEquals("Show HN: Open Source Toolbox", hnStory.title)
        assertEquals(256, hnStory.score)

        val iss = OnlinePhase2Parsers.parseIssPositionJson(
            """{"latitude":31.2,"longitude":121.4,"altitude":418.5,"velocity":27580.0,"visibility":"daylight","timestamp":1700000000}"""
        )!!
        assertEquals(31.2, iss.latitude, 0.01)
        assertEquals(418.5, iss.altitudeKm, 0.1)

        val launches = OnlinePhase2Parsers.parseSpaceDevsLaunchesJson(
            """{"results":[{"name":"Falcon 9 | Starlink","status":{"name":"Go for Launch"},"net":"2026-12-20T12:00:00Z","launch_service_provider":{"name":"SpaceX"},"pad":{"name":"LC-39A","location":{"name":"Kennedy Space Center"}}}]}"""
        )
        assertEquals(1, launches.size)
        assertEquals("SpaceX", launches[0].provider)
    }

    @Test
    fun backgroundSyncAndWidgets_handleAlertsFormattersAndDeepLinksCorrectly() {
        val defaults = BackgroundSyncSettings()
        assertFalse(defaults.syncEnabled)
        assertTrue(defaults.wifiOnly)
        assertFalse(defaults.earthquakeAlertEnabled)
        assertFalse(defaults.rssDigestEnabled)

        val now = 1_700_000_000_000L
        val events = listOf(
            EarthquakeEvent("q_small", 4.8, "Small Quake", now - 1_000L, 10.0, false, null),
            EarthquakeEvent("q_stale", 7.2, "Old Major Quake", now - 30 * 3_600_000L, 20.0, false, null),
            EarthquakeEvent("q_already", 6.5, "Alerted Quake", now - 2_000L, 15.0, false, null),
            EarthquakeEvent("q_fresh", 6.2, "Fresh Strong Quake", now - 5_000L, 12.0, true, null)
        )
        val picked = BackgroundSyncLogic.selectNewEarthquakeAlert(
            events = events,
            minMagnitude = 6.0,
            lastAlertedId = "q_already",
            nowMillis = now
        )
        assertNotNull(picked)
        assertEquals("q_fresh", picked!!.id)

        assertEquals("就是今天", WidgetFormatters.formatDayEventHeadline(now, now))
        assertEquals("还有 3 天", WidgetFormatters.formatDayEventHeadline(now + 3 * 86_400_000L, now))
        assertEquals("已过 2 天", WidgetFormatters.formatDayEventHeadline(now - 2 * 86_400_000L, now))

        val snap = ExchangeRateSnapshot(
            base = "USD",
            date = "2026-12-18",
            rates = mapOf("USD" to 1.0, "CNY" to 7.25),
            source = "test",
            fetchedAtMillis = now
        )
        assertEquals("100 USD ≈ 725.00 CNY", WidgetFormatters.formatCurrencyWidgetPrimary(snap, "CNY"))
        assertEquals("暂无缓存汇率", WidgetFormatters.formatCurrencyWidgetPrimary(null, "CNY"))
        assertEquals("未同步", WidgetFormatters.formatShortSyncTime(0L))

        val fromExtra = ToolboxLinks.parseToolKeyAndAction("pomodoro", "start_pomodoro")
        assertEquals("pomodoro" to "start_pomodoro", fromExtra)

        val fromUri = ToolboxLinks.parseToolKeyAndAction(
            extraToolKey = null,
            extraAction = null,
            dataScheme = "lighttoolbox",
            dataHost = "tool",
            dataLastSegment = "todo_list"
        )
        assertEquals("todo_list" to null, fromUri)

        assertNull(
            ToolboxLinks.parseToolKeyAndAction(
                extraToolKey = "non_existent_tool",
                extraAction = null
            )
        )
        assertNull(
            ToolboxLinks.parseToolKeyAndAction(
                extraToolKey = null,
                extraAction = null,
                dataScheme = "https",
                dataHost = "tool",
                dataLastSegment = "calculator"
            )
        )
    }

    @Test
    fun audioPlayerParsers_parseRadioPodcastsAndDurations() {
        val radioJson = """
            [
              {"stationuuid":"r1","name":"Lo-Fi Beats","url_resolved":"https://stream.example.com/lofi.mp3","country":"Japan","countrycode":"JP","tags":"lofi,chill,study","codec":"MP3","bitrate":128,"votes":500},
              {"stationuuid":"r2","name":"HLS Stream","url_resolved":"https://stream.example.com/live.m3u8","country":"US","countrycode":"US","tags":"pop","codec":"AAC","bitrate":64,"votes":10},
              {"stationuuid":"r3","name":"Dup URL","url_resolved":"https://stream.example.com/lofi.mp3","country":"JP","countrycode":"JP","tags":"lofi","codec":"MP3","bitrate":128,"votes":20}
            ]
        """.trimIndent()
        val stations = OnlineAudioParsers.parseRadioBrowserJson(radioJson)
        assertEquals(2, stations.size)
        assertEquals("Lo-Fi Beats", stations[0].name)
        assertEquals(128, stations[0].bitrateKbps)
        assertEquals("lofi · chill · study", stations[0].tags)
        assertTrue(stations.any { it.streamUrl.endsWith(".m3u8") })

        val podSearchJson = """
            {"results":[
              {"collectionId":12345,"collectionName":"Tech Talk","artistName":"Open Host","feedUrl":"https://pod.example.com/feed.xml","primaryGenreName":"Technology","trackCount":88}
            ]}
        """.trimIndent()
        val shows = OnlineAudioParsers.parseItunesPodcastSearchJson(podSearchJson)
        assertEquals(1, shows.size)
        assertEquals("Tech Talk", shows[0].title)
        assertEquals(88, shows[0].episodeCount)

        val podXml = """
            <!DOCTYPE rss [<!ENTITY xxe "bad">]>
            <rss version="2.0"><channel>
              <title>Open Source Cast</title>
              <item>
                <title>Ep 1 &amp; Android</title>
                <pubDate>Fri, 18 Dec 2026 08:00:00 GMT</pubDate>
                <itunes:duration>01:05:30</itunes:duration>
                <description>&lt;p&gt;Full episode audio&lt;/p&gt;</description>
                <enclosure url="https://cdn.example.com/ep1.mp3" type="audio/mpeg" length="123456" />
              </item>
            </channel></rss>
        """.trimIndent()
        val (showTitle, episodes) = OnlineAudioParsers.parsePodcastRssXml(podXml)
        assertEquals("Open Source Cast", showTitle)
        assertEquals(1, episodes.size)
        assertEquals("Ep 1 & Android", episodes[0].title)
        assertEquals(3930, episodes[0].durationSec)
        assertEquals("1:05:30", OnlineAudioParsers.formatDurationSec(episodes[0].durationSec))
        assertEquals("Full episode audio", episodes[0].summary)

        assertEquals(270, OnlineAudioParsers.parseItunesDurationToSec("04:30"))
        assertEquals(125, OnlineAudioParsers.parseItunesDurationToSec("125"))
        assertEquals("04:30", OnlineAudioParsers.formatDurationMs(270_000L))
        assertEquals("1:05:30", OnlineAudioParsers.formatDurationMs(3_930_000L))
    }

    @Test
    fun optimizationBatch_vpnFakeIpPodcastRssWidgetAndCountriesFields() {
        val fakeIp1 = java.net.InetAddress.getByAddress(byteArrayOf(127, 119, 101, 163.toByte()))
        val fakeIp2 = java.net.InetAddress.getByAddress(byteArrayOf(127, 34, 163.toByte(), 118))
        val fakeIpBench = java.net.InetAddress.getByAddress(byteArrayOf(198.toByte(), 18, 0, 12))
        val loopback = java.net.InetAddress.getByAddress(byteArrayOf(127, 0, 0, 1))
        val lan = java.net.InetAddress.getByAddress(byteArrayOf(192.toByte(), 168.toByte(), 1, 1))

        assertTrue(SafeUrlValidator.isLikelyVpnFakeIp(fakeIp1))
        assertTrue(SafeUrlValidator.isLikelyVpnFakeIp(fakeIp2))
        assertTrue(SafeUrlValidator.isLikelyVpnFakeIp(fakeIpBench))
        assertFalse(SafeUrlValidator.isLikelyVpnFakeIp(loopback))
        assertFalse(SafeUrlValidator.isLikelyVpnFakeIp(lan))

        assertTrue(SafeUrlValidator.validateResolvedAddresses("api.example.com", listOf(fakeIp1), allowFakeIpForDomain = true).isSuccess)
        assertTrue(SafeUrlValidator.validateResolvedAddresses("api.example.com", listOf(fakeIpBench), allowFakeIpForDomain = true).isSuccess)
        assertTrue(SafeUrlValidator.validateResolvedAddresses("api.example.com", listOf(fakeIp1), allowFakeIpForDomain = false).isFailure)
        assertTrue(SafeUrlValidator.validateResolvedAddresses("127.119.101.163", listOf(fakeIp1), allowFakeIpForDomain = true).isFailure)
        assertTrue(SafeUrlValidator.validateResolvedAddresses("api.example.com", listOf(loopback), allowFakeIpForDomain = true).isFailure)
        assertTrue(SafeUrlValidator.validateResolvedAddresses("api.example.com", listOf(lan), allowFakeIpForDomain = true).isFailure)

        val relaxedXml = """
            <rss version="2.0" xmlns:media="http://search.yahoo.com/mrss/">
              <channel>
                <title>Relaxed Feed</title>
                <item>
                  <title>Episode A</title>
                  <enclosure url="http://cdn.example.com/a.mp3" type="" />
                </item>
                <item>
                  <title>Episode B</title>
                  <media:content url="https://cdn.example.com/b.m4a" />
                </item>
              </channel>
            </rss>
        """.trimIndent()
        val (_, relaxedEpisodes) = OnlineAudioParsers.parsePodcastRssXml(relaxedXml)
        assertEquals(2, relaxedEpisodes.size)

        val dictDual = OnlinePayloadParsers.parseDictionaryJson(
            """[{"word":"water","phonetic":"/ˈwɔːtər/","phonetics":[{"audio":"https://example.com/water-uk.mp3"},{"audio":"https://example.com/water-us.mp3"}],"meanings":[]}]"""
        )!!
        assertEquals("https://example.com/water-uk.mp3", dictDual.audioUrlUk)
        assertEquals("https://example.com/water-us.mp3", dictDual.audioUrlUs)

        val widgetDefault = WidgetAppearanceSettings()
        assertEquals(25, widgetDefault.opacityPercent)
        assertEquals("AUTO", widgetDefault.textMode)
        assertEquals(64, WidgetStyleHelper.opacityAlpha(25))
        assertEquals(0, WidgetStyleHelper.opacityAlpha(0))
        assertEquals(255, WidgetStyleHelper.opacityAlpha(100))

        val repo = OnlinePhase2Repository(OnlineToolkitRepository())
        assertTrue(repo.restCountriesFieldsQuery.split(",").size <= 10)

        // Strict country parser rejects JSON error objects instead of returning emptyList
        assertTrue(OnlinePhase2Parsers.parseRestCountriesJsonResult("""{"status":400,"message":"Bad Request"}""").isFailure)
        assertTrue(OnlinePhase2Parsers.parseRestCountriesJsonResult("").isFailure)
        val parsedList = OnlinePhase2Parsers.parseRestCountriesJsonResult(
            """[
                {"name":{"common":"China"},"translations":{"zho":{"common":"中国"}},"cca2":"CN","flag":"🇨🇳","capital":["Beijing"],"region":"Asia","area":9706961.0},
                {"name":{"common":"Japan"},"translations":{"zho":{"common":"日本"}},"cca2":"JP","flag":"🇯🇵","capital":["Tokyo"],"region":"Asia","area":377930.0}
            ]"""
        ).getOrThrow()
        assertEquals("CN", OnlinePhase2Parsers.filterCountries(parsedList, "中国").first().code)
        assertEquals("JP", OnlinePhase2Parsers.filterCountries(parsedList, "tokyo").first().code)
        assertEquals("CN", OnlinePhase2Parsers.filterCountries(parsedList, "cn").first().code)
        assertEquals(2, OnlinePhase2Parsers.filterCountries(parsedList, "").size)
    }

    @Test
    fun hackerNewsEnhancementsAndLinksTest() {
        assertEquals("github.com", OnlinePhase2Parsers.extractStoryDomain("https://www.github.com/linshidehao/LightToolbox"))
        assertEquals(null, OnlinePhase2Parsers.extractStoryDomain(null))
        assertEquals(null, OnlinePhase2Parsers.extractStoryDomain("   "))

        val now = 1_700_000_000L
        assertEquals("刚刚", OnlinePhase2Parsers.formatRelativeTimeZh(now - 30, now))
        assertEquals("5 分钟前", OnlinePhase2Parsers.formatRelativeTimeZh(now - 300, now))
        assertEquals("3 小时前", OnlinePhase2Parsers.formatRelativeTimeZh(now - 10_800, now))
        assertEquals("2 天前", OnlinePhase2Parsers.formatRelativeTimeZh(now - 172_800, now))

        val comment = OnlinePhase2Parsers.parseHnCommentJson(
            """{"id":42,"by":"alice","text":"Great <b>post</b>!","time":1700000000,"kids":[101,102]}"""
        )!!
        assertEquals(listOf(101L, 102L), comment.kids)
        assertTrue(!comment.text.contains("<b>") && comment.text.contains("Great") && comment.text.contains("post"))

        val stories = listOf(
            com.example.network.HnStoryItem(
                id = 999L,
                title = "LightToolbox v0.0.1.rc.02",
                url = "https://github.com/linshidehao/LightToolbox",
                by = "dev",
                score = 128,
                descendants = 24,
                timeSec = now - 600,
                text = "Offline-first Android toolbox",
                kids = listOf(42L)
            )
        )
        val encoded = OnlinePhase2Parsers.encodeHnBookmarks(stories)
        val decoded = OnlinePhase2Parsers.decodeHnBookmarks(encoded)
        assertEquals(1, decoded.size)
        assertEquals(999L, decoded.first().id)
        assertEquals("LightToolbox v0.0.1.rc.02", decoded.first().title)
        assertEquals(listOf(42L), decoded.first().kids)

        assertEquals("com.linshidehao.toolbox.extra.TOOL_KEY", com.example.util.ToolboxLinks.EXTRA_TOOL_KEY)
        assertEquals("com.linshidehao.toolbox.extra.AUTO_ACTION", com.example.util.ToolboxLinks.EXTRA_AUTO_ACTION)
        val deepParsed = com.example.util.ToolboxLinks.parseToolKeyAndAction(
            extraToolKey = null,
            extraAction = "start_pomodoro",
            dataScheme = "lighttoolbox",
            dataHost = "tool",
            dataLastSegment = "pomodoro"
        )
        assertEquals("pomodoro" to "start_pomodoro", deepParsed)
    }

    @Test
    fun audioPlayerUpgrades_lrcParserFormatLabelsAndEqPresets() {
        val rawLrc = """
            [ti:Test Song]
            [ar:LightToolbox]
            [00:10.50]First line
            [00:25.00][01:05.20]Chorus line
            [00:40.123]Middle line
        """.trimIndent()
        val parsed = com.example.audio.AudioParsers.parseLrcLyrics(rawLrc)
        assertEquals(4, parsed.size)
        assertEquals(10_500L, parsed[0].timeMs)
        assertEquals("First line", parsed[0].text)
        assertEquals(25_000L, parsed[1].timeMs)
        assertEquals("Chorus line", parsed[1].text)
        assertEquals(40_123L, parsed[2].timeMs)
        assertEquals(65_200L, parsed[3].timeMs)

        assertEquals(-1, com.example.audio.AudioParsers.findActiveLyricIndex(parsed, 5_000L))
        assertEquals(0, com.example.audio.AudioParsers.findActiveLyricIndex(parsed, 15_000L))
        assertEquals(1, com.example.audio.AudioParsers.findActiveLyricIndex(parsed, 25_000L))
        assertEquals(3, com.example.audio.AudioParsers.findActiveLyricIndex(parsed, 90_000L))

        val flacLabel = com.example.audio.AudioParsers.formatAudioFormatLabel(
            mimeType = "audio/flac",
            bitrateBps = 960_000,
            sampleRateHz = 44_100,
            channelCount = 2,
            isLive = false
        )
        assertEquals("FLAC · 960k · 44.1kHz", flacLabel)

        val liveAac = com.example.audio.AudioParsers.formatAudioFormatLabel(
            mimeType = "audio/mp4a-latm",
            bitrateBps = 128_000,
            sampleRateHz = 48_000,
            channelCount = 2,
            isLive = true
        )
        assertEquals("AAC · 128k · 48kHz · LIVE", liveAac)

        assertEquals(com.example.audio.EqPreset.BASS_BOOST, com.example.audio.EqPreset.fromKey("bass"))
        assertEquals(com.example.audio.EqPreset.LATE_NIGHT, com.example.audio.EqPreset.fromKey("night"))
        assertEquals(com.example.audio.EqPreset.FLAT, com.example.audio.EqPreset.fromKey("unknown_key"))
        assertEquals(6, com.example.audio.EqPreset.selectablePresets.size)
    }
}
