package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.CurrencyYen
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.ExposurePlus1
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Scoreboard
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentAmberSoft
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentCoralSoft
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentCyanSoft
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentEmeraldSoft
import com.example.ui.theme.AccentOrange
import com.example.ui.theme.AccentOrangeSoft
import com.example.ui.theme.AccentRose
import com.example.ui.theme.AccentRoseSoft
import com.example.ui.theme.AccentSky
import com.example.ui.theme.AccentSkySoft
import com.example.ui.theme.AccentSlate
import com.example.ui.theme.AccentSlateSoft
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.AccentVioletSoft
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.BrandIndigoContainer

enum class ToolCategory {
    EFFICIENCY,
    QUICK_TOOLS
}

enum class ToolId(val key: String) {
    DECISION_WHEEL("decision_wheel"),
    FLIP_CLOCK("flip_clock"),
    CALCULATOR("calculator"),
    SCOREBOARD("scoreboard"),
    DAYS_COUNTER("days_counter"),
    TEXT_CARD("text_card"),
    FILL_LIGHT("fill_light"),
    TELEPROMPTER("teleprompter"),
    UNIT_CONVERTER("unit_converter"),
    PRICE_COMPARE("price_compare"),
    POMODORO("pomodoro"),
    LED_MARQUEE("led_marquee"),
    COUNTER("counter"),
    QR_GENERATOR("qr_generator"),
    RMB_UPPERCASE("rmb_uppercase"),
    TIME_CALC("time_calc"),
    DATE_CALC("date_calc");

    companion object {
        fun fromKey(key: String): ToolId? = entries.find { it.key == key }
    }
}

data class ToolSpec(
    val id: ToolId,
    val title: String,
    val subtitle: String,
    val category: ToolCategory,
    val icon: ImageVector,
    val tintColor: Color,
    val badgeBgColor: Color
)

object ToolboxCatalog {
    val allTools: List<ToolSpec> = listOf(
        // 效率 · efficiency (12 tools -> balanced 6x2 grid)
        ToolSpec(
            id = ToolId.DECISION_WHEEL,
            title = "帮我做决定",
            subtitle = "自定义转盘与方案",
            category = ToolCategory.EFFICIENCY,
            icon = Icons.Rounded.Casino,
            tintColor = AccentViolet,
            badgeBgColor = AccentVioletSoft
        ),
        ToolSpec(
            id = ToolId.FLIP_CLOCK,
            title = "数字时钟",
            subtitle = "沉浸式翻页时钟",
            category = ToolCategory.EFFICIENCY,
            icon = Icons.Rounded.AccessTime,
            tintColor = AccentSlate,
            badgeBgColor = AccentSlateSoft
        ),
        ToolSpec(
            id = ToolId.CALCULATOR,
            title = "计算器+",
            subtitle = "过程记录永久保存",
            category = ToolCategory.EFFICIENCY,
            icon = Icons.Rounded.Calculate,
            tintColor = BrandIndigo,
            badgeBgColor = BrandIndigoContainer
        ),
        ToolSpec(
            id = ToolId.SCOREBOARD,
            title = "计分板",
            subtitle = "比赛计时与局分档",
            category = ToolCategory.EFFICIENCY,
            icon = Icons.Rounded.Scoreboard,
            tintColor = AccentCoral,
            badgeBgColor = AccentCoralSoft
        ),
        ToolSpec(
            id = ToolId.DAYS_COUNTER,
            title = "数日子",
            subtitle = "重要日子正数倒数",
            category = ToolCategory.EFFICIENCY,
            icon = Icons.Rounded.Event,
            tintColor = AccentRose,
            badgeBgColor = AccentRoseSoft
        ),
        ToolSpec(
            id = ToolId.TEXT_CARD,
            title = "文字卡片",
            subtitle = "生成分享精美金句卡",
            category = ToolCategory.EFFICIENCY,
            icon = Icons.Rounded.Style,
            tintColor = AccentEmerald,
            badgeBgColor = AccentEmeraldSoft
        ),
        ToolSpec(
            id = ToolId.FILL_LIGHT,
            title = "补光灯",
            subtitle = "色温调节与夜灯模式",
            category = ToolCategory.EFFICIENCY,
            icon = Icons.Rounded.FlashlightOn,
            tintColor = AccentAmber,
            badgeBgColor = AccentAmberSoft
        ),
        ToolSpec(
            id = ToolId.TELEPROMPTER,
            title = "提词器",
            subtitle = "多台本管理与镜像",
            category = ToolCategory.EFFICIENCY,
            icon = Icons.Rounded.Subtitles,
            tintColor = AccentOrange,
            badgeBgColor = AccentOrangeSoft
        ),
        ToolSpec(
            id = ToolId.UNIT_CONVERTER,
            title = "单位换算",
            subtitle = "七大维度精准换算",
            category = ToolCategory.EFFICIENCY,
            icon = Icons.Rounded.CompareArrows,
            tintColor = AccentCyan,
            badgeBgColor = AccentCyanSoft
        ),
        ToolSpec(
            id = ToolId.PRICE_COMPARE,
            title = "商品比价",
            subtitle = "满减套装算单价",
            category = ToolCategory.EFFICIENCY,
            icon = Icons.Rounded.ShoppingBag,
            tintColor = AccentRose,
            badgeBgColor = AccentRoseSoft
        ),
        ToolSpec(
            id = ToolId.POMODORO,
            title = "番茄专注",
            subtitle = "专注统计与提示音",
            category = ToolCategory.EFFICIENCY,
            icon = Icons.Rounded.Timer,
            tintColor = AccentEmerald,
            badgeBgColor = AccentEmeraldSoft
        ),
        ToolSpec(
            id = ToolId.LED_MARQUEE,
            title = "手持弹幕",
            subtitle = "全屏滚屏应援灯牌",
            category = ToolCategory.EFFICIENCY,
            icon = Icons.Rounded.ViewCarousel,
            tintColor = AccentSky,
            badgeBgColor = AccentSkySoft
        ),

        // 小工具 · tools (5 quick tools)
        ToolSpec(
            id = ToolId.COUNTER,
            title = "计数器",
            subtitle = "多项目本地保存",
            category = ToolCategory.QUICK_TOOLS,
            icon = Icons.Rounded.ExposurePlus1,
            tintColor = AccentOrange,
            badgeBgColor = AccentOrangeSoft
        ),
        ToolSpec(
            id = ToolId.QR_GENERATOR,
            title = "二维码",
            subtitle = "生成并导出高清图",
            category = ToolCategory.QUICK_TOOLS,
            icon = Icons.Rounded.QrCode2,
            tintColor = AccentViolet,
            badgeBgColor = AccentVioletSoft
        ),
        ToolSpec(
            id = ToolId.RMB_UPPERCASE,
            title = "大写金额",
            subtitle = "人民币财务大写",
            category = ToolCategory.QUICK_TOOLS,
            icon = Icons.Rounded.CurrencyYen,
            tintColor = AccentSlate,
            badgeBgColor = AccentSlateSoft
        ),
        ToolSpec(
            id = ToolId.TIME_CALC,
            title = "时间计算",
            subtitle = "时分间隔与加减",
            category = ToolCategory.QUICK_TOOLS,
            icon = Icons.Rounded.Schedule,
            tintColor = AccentAmber,
            badgeBgColor = AccentAmberSoft
        ),
        ToolSpec(
            id = ToolId.DATE_CALC,
            title = "日期计算",
            subtitle = "天数差与日期推算",
            category = ToolCategory.QUICK_TOOLS,
            icon = Icons.Rounded.DateRange,
            tintColor = AccentSky,
            badgeBgColor = AccentSkySoft
        )
    )

    val efficiencyTools: List<ToolSpec> = allTools.filter { it.category == ToolCategory.EFFICIENCY }
    val quickTools: List<ToolSpec> = allTools.filter { it.category == ToolCategory.QUICK_TOOLS }

    fun findById(toolId: ToolId): ToolSpec = allTools.first { it.id == toolId }
    fun findByKey(key: String): ToolSpec? = ToolId.fromKey(key)?.let { findById(it) }
}
