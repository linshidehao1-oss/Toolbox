package com.example

import androidx.compose.ui.graphics.Color
import com.example.model.ToolCategory
import com.example.model.ToolboxCatalog
import com.example.network.CityGeoItem
import com.example.network.OnlineExtraParsers
import com.example.network.OnlinePayloadParsers
import com.example.network.SafeUrlValidator
import com.example.network.mergeCurrencyList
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
    fun catalog_separates46OfflineToolsAnd12OnlineToolsAcross4Categories() {
        assertEquals(46, ToolboxCatalog.offlineTools.size)
        assertEquals(12, ToolboxCatalog.onlineTools.size)
        assertEquals(58, ToolboxCatalog.allTools.size)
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
        assertEquals(3, ToolboxCatalog.toolsForCategory(ToolCategory.ONLINE_NET).size)
        assertEquals(3, ToolboxCatalog.toolsForCategory(ToolCategory.ONLINE_FINANCE_LIFE).size)
        assertEquals(3, ToolboxCatalog.toolsForCategory(ToolCategory.ONLINE_KNOWLEDGE).size)
        assertEquals(3, ToolboxCatalog.toolsForCategory(ToolCategory.ONLINE_EXPLORE).size)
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
            """[{"word":"hello","phonetic":"/həˈləʊ/","meanings":[{"partOfSpeech":"exclamation","definitions":[{"definition":"used as a greeting","example":"hello there!"}]}]}]"""
        )!!
        assertEquals("hello", dict.word)
        assertEquals("/həˈləʊ/", dict.phonetic)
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
}
