package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AvTimer
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.CurrencyYen
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.ExposurePlus1
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhotoSizeSelectLarge
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Scoreboard
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.material.icons.rounded.ViewStream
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

enum class ToolCategory(
    val key: String,
    val title: String,
    val englishTag: String,
    val description: String
) {
    EFFICIENCY(
        key = "efficiency",
        title = "效率 · efficiency",
        englishTag = "efficiency",
        description = "计算器、番茄专注、待办、文本与图像处理等高效工具"
    ),
    LIFE(
        key = "life",
        title = "生活 · life",
        englishTag = "life",
        description = "数日子、房贷比价分账、水平仪、指南针与助眠放松"
    ),
    QUICK_TOOLS(
        key = "tools",
        title = "小工具 · tools",
        englishTag = "tools",
        description = "计数器、二维码、大写金额、随机密码与取色板等便携工具"
    ),
    GAMES(
        key = "games",
        title = "小游戏 · games",
        englishTag = "games",
        description = "袋鼠酷跑、2048、贪吃蛇、扫雷等离线休闲解压游戏"
    );

    companion object {
        fun fromKey(key: String): ToolCategory = entries.find { it.key == key } ?: EFFICIENCY
    }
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
    SPIRIT_LEVEL("spirit_level"),
    COMPASS("compass"),
    SOUND_METER("sound_meter"),
    RULER("ruler"),
    LOAN_CALC("loan_calc"),
    SPLIT_BILL("split_bill"),
    METRONOME("metronome"),
    PHOTO_COMPRESS("photo_compress"),
    BREATHING("breathing"),
    TODO_LIST("todo_list"),
    BASE_CONVERTER("base_converter"),
    STOPWATCH_TIMER("stopwatch_timer"),
    IMAGE_STITCH("image_stitch"),
    TEXT_TOOLS("text_tools"),
    COUNTER("counter"),
    QR_GENERATOR("qr_generator"),
    RMB_UPPERCASE("rmb_uppercase"),
    TIME_CALC("time_calc"),
    DATE_CALC("date_calc"),
    PASSWORD_GEN("password_gen"),
    COLOR_PICKER("color_picker"),
    SCREEN_TESTER("screen_tester"),
    MORSE_SOS("morse_sos"),
    REACTION_TIMER("reaction_timer"),
    GAME_DINO_RUN("game_dino_run"),
    GAME_SNAKE("game_snake"),
    GAME_2048("game_2048"),
    GAME_BRICK_BREAKER("game_brick_breaker"),
    GAME_FLAPPY_HOP("game_flappy_hop"),
    GAME_MINESWEEPER("game_minesweeper"),
    GAME_WHACK_A_MOLE("game_whack_a_mole"),
    GAME_MEMORY_SIMON("game_memory_simon"),
    GAME_TETRIS("game_tetris"),
    GAME_SPACE_SHOOTER("game_space_shooter");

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
        // 生活 · life
        ToolSpec(
            id = ToolId.DECISION_WHEEL,
            title = "帮我做决定",
            subtitle = "自定义转盘与方案",
            category = ToolCategory.LIFE,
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
            category = ToolCategory.LIFE,
            icon = Icons.Rounded.Scoreboard,
            tintColor = AccentCoral,
            badgeBgColor = AccentCoralSoft
        ),
        ToolSpec(
            id = ToolId.DAYS_COUNTER,
            title = "数日子",
            subtitle = "重要日子正数倒数",
            category = ToolCategory.LIFE,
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
            category = ToolCategory.LIFE,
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
            category = ToolCategory.LIFE,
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
            category = ToolCategory.LIFE,
            icon = Icons.Rounded.ViewCarousel,
            tintColor = AccentSky,
            badgeBgColor = AccentSkySoft
        ),
        ToolSpec(
            id = ToolId.SPIRIT_LEVEL,
            title = "水平仪",
            subtitle = "双轴气泡倾角校准",
            category = ToolCategory.LIFE,
            icon = Icons.Rounded.Tune,
            tintColor = AccentEmerald,
            badgeBgColor = AccentEmeraldSoft
        ),
        ToolSpec(
            id = ToolId.COMPASS,
            title = "指南针",
            subtitle = "实时方位罗盘度数",
            category = ToolCategory.LIFE,
            icon = Icons.Rounded.Explore,
            tintColor = AccentCoral,
            badgeBgColor = AccentCoralSoft
        ),
        ToolSpec(
            id = ToolId.SOUND_METER,
            title = "分贝仪",
            subtitle = "环境噪音实时监测",
            category = ToolCategory.LIFE,
            icon = Icons.Rounded.GraphicEq,
            tintColor = BrandIndigo,
            badgeBgColor = BrandIndigoContainer
        ),
        ToolSpec(
            id = ToolId.RULER,
            title = "屏幕尺",
            subtitle = "实体直尺与量角器",
            category = ToolCategory.LIFE,
            icon = Icons.Rounded.Straighten,
            tintColor = AccentAmber,
            badgeBgColor = AccentAmberSoft
        ),
        ToolSpec(
            id = ToolId.LOAN_CALC,
            title = "房贷计算",
            subtitle = "等额本息与本金月供",
            category = ToolCategory.LIFE,
            icon = Icons.Rounded.AccountBalance,
            tintColor = AccentSlate,
            badgeBgColor = AccentSlateSoft
        ),
        ToolSpec(
            id = ToolId.SPLIT_BILL,
            title = "AA 分账",
            subtitle = "聚餐垫付最少转账算",
            category = ToolCategory.LIFE,
            icon = Icons.Rounded.ReceiptLong,
            tintColor = AccentOrange,
            badgeBgColor = AccentOrangeSoft
        ),
        ToolSpec(
            id = ToolId.METRONOME,
            title = "节拍器",
            subtitle = "BPM测速与强弱拍音",
            category = ToolCategory.LIFE,
            icon = Icons.Rounded.MusicNote,
            tintColor = AccentViolet,
            badgeBgColor = AccentVioletSoft
        ),
        ToolSpec(
            id = ToolId.PHOTO_COMPRESS,
            title = "图片压缩",
            subtitle = "体积压缩与清除EXIF",
            category = ToolCategory.EFFICIENCY,
            icon = Icons.Rounded.PhotoSizeSelectLarge,
            tintColor = AccentCyan,
            badgeBgColor = AccentCyanSoft
        ),
        ToolSpec(
            id = ToolId.BREATHING,
            title = "正念呼吸",
            subtitle = "4-7-8助眠与盒式放松",
            category = ToolCategory.LIFE,
            icon = Icons.Rounded.SelfImprovement,
            tintColor = AccentEmerald,
            badgeBgColor = AccentEmeraldSoft
        ),
        ToolSpec(
            id = ToolId.TODO_LIST,
            title = "待办清单",
            subtitle = "本地任务打卡与分类",
            category = ToolCategory.EFFICIENCY,
            icon = Icons.Rounded.Checklist,
            tintColor = BrandIndigo,
            badgeBgColor = BrandIndigoContainer
        ),
        ToolSpec(
            id = ToolId.BASE_CONVERTER,
            title = "进制计算",
            subtitle = "二八十六进制与位算",
            category = ToolCategory.EFFICIENCY,
            icon = Icons.Rounded.Code,
            tintColor = AccentSlate,
            badgeBgColor = AccentSlateSoft
        ),
        ToolSpec(
            id = ToolId.STOPWATCH_TIMER,
            title = "秒表计时",
            subtitle = "计圈秒表与多路倒计时",
            category = ToolCategory.EFFICIENCY,
            icon = Icons.Rounded.AvTimer,
            tintColor = AccentCoral,
            badgeBgColor = AccentCoralSoft
        ),
        ToolSpec(
            id = ToolId.IMAGE_STITCH,
            title = "长图拼接",
            subtitle = "多图纵向横向无缝拼图",
            category = ToolCategory.EFFICIENCY,
            icon = Icons.Rounded.ViewStream,
            tintColor = AccentSky,
            badgeBgColor = AccentSkySoft
        ),
        ToolSpec(
            id = ToolId.TEXT_TOOLS,
            title = "文本助手",
            subtitle = "字数统计与排版清理",
            category = ToolCategory.EFFICIENCY,
            icon = Icons.Rounded.TextFields,
            tintColor = AccentViolet,
            badgeBgColor = AccentVioletSoft
        ),

        // 小工具 · tools (10 quick tools -> 5x2 grid)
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
        ),
        ToolSpec(
            id = ToolId.PASSWORD_GEN,
            title = "随机密码",
            subtitle = "安全随机密码生成",
            category = ToolCategory.QUICK_TOOLS,
            icon = Icons.Rounded.Password,
            tintColor = BrandIndigo,
            badgeBgColor = BrandIndigoContainer
        ),
        ToolSpec(
            id = ToolId.COLOR_PICKER,
            title = "取色板",
            subtitle = "RGB调色与对比度",
            category = ToolCategory.QUICK_TOOLS,
            icon = Icons.Rounded.Palette,
            tintColor = AccentRose,
            badgeBgColor = AccentRoseSoft
        ),
        ToolSpec(
            id = ToolId.SCREEN_TESTER,
            title = "屏幕检测",
            subtitle = "坏点灰阶与触控测",
            category = ToolCategory.QUICK_TOOLS,
            icon = Icons.Rounded.PhoneAndroid,
            tintColor = AccentCyan,
            badgeBgColor = AccentCyanSoft
        ),
        ToolSpec(
            id = ToolId.MORSE_SOS,
            title = "摩斯手电",
            subtitle = "电码互转与SOS闪光",
            category = ToolCategory.QUICK_TOOLS,
            icon = Icons.Rounded.Highlight,
            tintColor = AccentOrange,
            badgeBgColor = AccentOrangeSoft
        ),
        ToolSpec(
            id = ToolId.REACTION_TIMER,
            title = "反应测试",
            subtitle = "毫秒级神经反应力",
            category = ToolCategory.QUICK_TOOLS,
            icon = Icons.Rounded.Bolt,
            tintColor = AccentEmerald,
            badgeBgColor = AccentEmeraldSoft
        ),

        // 小游戏 · games (10 offline mini-games)
        ToolSpec(
            id = ToolId.GAME_DINO_RUN,
            title = "袋鼠酷跑",
            subtitle = "离线跳跃俯冲躲路障飞鹰",
            category = ToolCategory.GAMES,
            icon = Icons.Rounded.DirectionsRun,
            tintColor = AccentEmerald,
            badgeBgColor = AccentEmeraldSoft
        ),
        ToolSpec(
            id = ToolId.GAME_2048,
            title = "2048 合体",
            subtitle = "滑动方块冲击更高分",
            category = ToolCategory.GAMES,
            icon = Icons.Rounded.GridView,
            tintColor = AccentAmber,
            badgeBgColor = AccentAmberSoft
        ),
        ToolSpec(
            id = ToolId.GAME_SNAKE,
            title = "霓虹贪吃蛇",
            subtitle = "手势控向吃果闯高分",
            category = ToolCategory.GAMES,
            icon = Icons.Rounded.Route,
            tintColor = AccentCyan,
            badgeBgColor = AccentCyanSoft
        ),
        ToolSpec(
            id = ToolId.GAME_BRICK_BREAKER,
            title = "极速打砖块",
            subtitle = "像素砖块分裂多球闯障碍关",
            category = ToolCategory.GAMES,
            icon = Icons.Rounded.ViewModule,
            tintColor = AccentCoral,
            badgeBgColor = AccentCoralSoft
        ),
        ToolSpec(
            id = ToolId.GAME_FLAPPY_HOP,
            title = "飞跃管道",
            subtitle = "轻触振翅穿越重重管道",
            category = ToolCategory.GAMES,
            icon = Icons.Rounded.FlightTakeoff,
            tintColor = AccentSky,
            badgeBgColor = AccentSkySoft
        ),
        ToolSpec(
            id = ToolId.GAME_MINESWEEPER,
            title = "经典扫雷",
            subtitle = "三种难度极速推理排雷",
            category = ToolCategory.GAMES,
            icon = Icons.Rounded.Flag,
            tintColor = AccentRose,
            badgeBgColor = AccentRoseSoft
        ),
        ToolSpec(
            id = ToolId.GAME_WHACK_A_MOLE,
            title = "极速打地鼠",
            subtitle = "30秒手速连击解压战",
            category = ToolCategory.GAMES,
            icon = Icons.Rounded.TouchApp,
            tintColor = AccentOrange,
            badgeBgColor = AccentOrangeSoft
        ),
        ToolSpec(
            id = ToolId.GAME_MEMORY_SIMON,
            title = "色彩记忆闪",
            subtitle = "听声辨色挑战瞬时记忆",
            category = ToolCategory.GAMES,
            icon = Icons.Rounded.Psychology,
            tintColor = AccentViolet,
            badgeBgColor = AccentVioletSoft
        ),
        ToolSpec(
            id = ToolId.GAME_TETRIS,
            title = "像素俄罗斯",
            subtitle = "全手势旋转直落消行挑战",
            category = ToolCategory.GAMES,
            icon = Icons.Rounded.Extension,
            tintColor = AccentCyan,
            badgeBgColor = AccentCyanSoft
        ),
        ToolSpec(
            id = ToolId.GAME_SPACE_SHOOTER,
            title = "星际战机",
            subtitle = "滑控穿梭躲弹幕升级火力",
            category = ToolCategory.GAMES,
            icon = Icons.Rounded.RocketLaunch,
            tintColor = AccentSky,
            badgeBgColor = AccentSkySoft
        )
    )

    val efficiencyTools: List<ToolSpec> = allTools.filter { it.category == ToolCategory.EFFICIENCY }
    val lifeTools: List<ToolSpec> = allTools.filter { it.category == ToolCategory.LIFE }
    val quickTools: List<ToolSpec> = allTools.filter { it.category == ToolCategory.QUICK_TOOLS }
    val gameTools: List<ToolSpec> = allTools.filter { it.category == ToolCategory.GAMES }

    fun toolsForCategory(category: ToolCategory): List<ToolSpec> = when (category) {
        ToolCategory.EFFICIENCY -> efficiencyTools
        ToolCategory.LIFE -> lifeTools
        ToolCategory.QUICK_TOOLS -> quickTools
        ToolCategory.GAMES -> gameTools
    }

    fun findById(toolId: ToolId): ToolSpec = allTools.first { it.id == toolId }
    fun findByKey(key: String): ToolSpec? = ToolId.fromKey(key)?.let { findById(it) }
}
