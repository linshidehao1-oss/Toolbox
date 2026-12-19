package com.example.widget

import androidx.compose.ui.graphics.Color
import androidx.glance.color.ColorProvider
import androidx.glance.unit.ColorProvider as GlanceColorProvider
import com.example.data.WidgetAppearanceSettings
import kotlin.math.roundToInt

object WidgetStyleHelper {

    val opacityPresets: List<Pair<Int, String>> = listOf(
        0 to "全透明 0%",
        25 to "轻雾玻璃 25%",
        55 to "磨砂半透 55%",
        100 to "经典实底 100%"
    )

    val textModeOptions: List<Pair<String, String>> = listOf(
        "AUTO" to "自动",
        "LIGHT" to "浅色字",
        "DARK" to "深色字"
    )

    fun opacityAlpha(opacityPercent: Int): Int {
        val clamped = opacityPercent.coerceIn(0, 100)
        return ((clamped / 100f) * 255f).roundToInt().coerceIn(0, 255)
    }

    fun surfaceColor(settings: WidgetAppearanceSettings, dayTintRgb: Int = 0xFFFFFF, nightTintRgb: Int = 0x111827): GlanceColorProvider {
        val a = opacityAlpha(settings.opacityPercent)
        val day = Color((a shl 24) or (dayTintRgb and 0xFFFFFF))
        val night = Color((a shl 24) or (nightTintRgb and 0xFFFFFF))
        return ColorProvider(day = day, night = night)
    }

    fun chipColor(settings: WidgetAppearanceSettings, accentRgb: Int = 0x4F46E5): GlanceColorProvider {
        val chipAlpha = when {
            settings.opacityPercent <= 0 -> 0x44
            settings.opacityPercent <= 30 -> 0x52
            settings.opacityPercent <= 60 -> 0x6E
            else -> 0x99
        }
        val day = Color((chipAlpha shl 24) or (accentRgb and 0xFFFFFF))
        val night = Color((chipAlpha shl 24) or (accentRgb and 0xFFFFFF))
        return ColorProvider(day = day, night = night)
    }

    fun subtleBoxColor(settings: WidgetAppearanceSettings): GlanceColorProvider {
        val a = when {
            settings.opacityPercent <= 0 -> 0x26
            settings.opacityPercent <= 30 -> 0x33
            else -> 0x44
        }
        val day = if (settings.textMode == "LIGHT") Color((a shl 24) or 0xFFFFFF) else Color((a shl 24) or 0x0F172A)
        val night = if (settings.textMode == "DARK") Color((a shl 24) or 0x0F172A) else Color((a shl 24) or 0xFFFFFF)
        return ColorProvider(day = day, night = night)
    }

    fun primaryTextColor(settings: WidgetAppearanceSettings): GlanceColorProvider = when (settings.textMode) {
        "LIGHT" -> ColorProvider(day = Color(0xFFF8FAFC), night = Color(0xFFF8FAFC))
        "DARK" -> ColorProvider(day = Color(0xFF0F172A), night = Color(0xFF0F172A))
        else -> ColorProvider(day = Color(0xFF0F172A), night = Color(0xFFF8FAFC))
    }

    fun secondaryTextColor(settings: WidgetAppearanceSettings): GlanceColorProvider = when (settings.textMode) {
        "LIGHT" -> ColorProvider(day = Color(0xDDE2E8F0), night = Color(0xDDE2E8F0))
        "DARK" -> ColorProvider(day = Color(0xCC334155), night = Color(0xCC334155))
        else -> ColorProvider(day = Color(0xCC334155), night = Color(0xDDCBD5E1))
    }

    fun accentTextColor(
        settings: WidgetAppearanceSettings,
        dayHex: Long = 0xFF4338CA,
        nightHex: Long = 0xFFA5B4FC
    ): GlanceColorProvider = when (settings.textMode) {
        "LIGHT" -> ColorProvider(day = Color(nightHex), night = Color(nightHex))
        "DARK" -> ColorProvider(day = Color(dayHex), night = Color(dayHex))
        else -> ColorProvider(day = Color(dayHex), night = Color(nightHex))
    }

    fun weatherAccentColors(weatherCode: Int): Pair<Int, Int> = when (weatherCode) {
        0, 1 -> 0xF59E0B to 0x78350F // sunny / mostly clear
        2, 3 -> 0x64748B to 0x334155 // cloudy
        45, 48 -> 0x94A3B8 to 0x334155 // fog
        in 51..67, in 80..82 -> 0x0EA5E9 to 0x0C4A6E // rain
        in 71..77, 85, 86 -> 0x38BDF8 to 0x164E63 // snow
        in 95..99 -> 0x8B5CF6 to 0x3B0764 // storm
        else -> 0x4F46E5 to 0x1E1B4B
    }
}
