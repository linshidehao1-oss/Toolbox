package com.example

import androidx.compose.ui.graphics.Color
import com.example.model.ToolCategory
import com.example.model.ToolboxCatalog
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
    fun catalog_hasAll46ToolsAcross4Categories() {
        assertEquals(46, ToolboxCatalog.allTools.size)
        assertEquals(12, ToolboxCatalog.efficiencyTools.size)
        assertEquals(14, ToolboxCatalog.lifeTools.size)
        assertEquals(10, ToolboxCatalog.quickTools.size)
        assertEquals(10, ToolboxCatalog.gameTools.size)
        assertEquals(ToolCategory.LIFE, ToolCategory.fromKey("life"))
        assertEquals(ToolCategory.GAMES, ToolCategory.fromKey("games"))
        assertEquals(14, ToolboxCatalog.toolsForCategory(ToolCategory.LIFE).size)
        assertEquals(10, ToolboxCatalog.toolsForCategory(ToolCategory.GAMES).size)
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
}
