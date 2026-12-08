package com.example

import com.example.ui.screens.tools.efficiency.CompareDimension
import com.example.ui.screens.tools.efficiency.CompareItem
import com.example.ui.screens.tools.efficiency.CompareUnit
import com.example.ui.screens.tools.efficiency.UnitCatalog
import com.example.ui.screens.tools.efficiency.evaluateMathExpression
import com.example.ui.screens.tools.quick.convertRmbToUppercase
import com.example.ui.screens.tools.quick.encodeQrMatrix
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import org.junit.Assert.assertEquals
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
}
