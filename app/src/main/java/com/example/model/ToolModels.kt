package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.AvTimer
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.CurrencyYen
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.ExposurePlus1
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhotoSizeSelectLarge
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Scoreboard
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.material.icons.rounded.WbSunny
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
    val description: String,
    val isOnlineCategory: Boolean = false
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
    ),
    ONLINE_NET(
        key = "online_net",
        title = "网络与极客 · net",
        englishTag = "net",
        description = "公网IP定位、多端口测速、DNS/WHOIS与短链安全还原",
        isOnlineCategory = true
    ),
    ONLINE_FINANCE_LIFE(
        key = "online_life",
        title = "天气与生活 · life",
        englishTag = "life",
        description = "全币种实时汇率、全球城市天气空气与国际节假日时区",
        isOnlineCategory = true
    ),
    ONLINE_KNOWLEDGE(
        key = "online_knowledge",
        title = "阅读与百科 · knowledge",
        englishTag = "knowledge",
        description = "多语自由互译词典、维基百科、一言历史与图书文献检索",
        isOnlineCategory = true
    ),
    ONLINE_EXPLORE(
        key = "online_explore",
        title = "开源与探索 · explore",
        englishTag = "explore",
        description = "GitHub开源仓库雷达、npm/PyPI/Maven查版本与全球地震速报",
        isOnlineCategory = true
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
    GAME_SPACE_SHOOTER("game_space_shooter"),
    ONLINE_CURRENCY("online_currency"),
    ONLINE_NET_DIAG("online_net_diag"),
    ONLINE_DAILY_DIGEST("online_daily_digest"),
    ONLINE_URL_EXPAND("online_url_expand"),
    ONLINE_DICT_WIKI("online_dict_wiki"),
    ONLINE_DNS_WHOIS("online_dns_whois"),
    ONLINE_WEATHER("online_weather"),
    ONLINE_HOLIDAY_CAL("online_holiday_cal"),
    ONLINE_BOOK_ISBN("online_book_isbn"),
    ONLINE_GITHUB_RADAR("online_github_radar"),
    ONLINE_PKG_QUERY("online_pkg_query"),
    ONLINE_EARTHQUAKE("online_earthquake"),
    ONLINE_HTTP_CLIENT("online_http_client"),
    ONLINE_SSL_CHECK("online_ssl_check"),
    ONLINE_FOOD_BARCODE("online_food_barcode"),
    ONLINE_COUNTRY_INFO("online_country_info"),
    ONLINE_RSS_READER("online_rss_reader"),
    ONLINE_MUSIC_SEARCH("online_music_search"),
    ONLINE_HACKER_NEWS("online_hacker_news"),
    ONLINE_SPACE_ISS("online_space_iss");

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
    val badgeBgColor: Color,
    val isOnlineOnly: Boolean = false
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
        ),

        // 网络与极客 · net (3 online tools)
        ToolSpec(
            id = ToolId.ONLINE_NET_DIAG,
            title = "网络测速与诊断",
            subtitle = "任意IP归属、自选端口延迟与多档测速",
            category = ToolCategory.ONLINE_NET,
            icon = Icons.Rounded.NetworkCheck,
            tintColor = AccentSky,
            badgeBgColor = AccentSkySoft,
            isOnlineOnly = true
        ),
        ToolSpec(
            id = ToolId.ONLINE_DNS_WHOIS,
            title = "DNS 解析与 WHOIS",
            subtitle = "DoH多记录查询与RDAP域名注册档案",
            category = ToolCategory.ONLINE_NET,
            icon = Icons.Rounded.Dns,
            tintColor = AccentCyan,
            badgeBgColor = AccentCyanSoft,
            isOnlineOnly = true
        ),
        ToolSpec(
            id = ToolId.ONLINE_URL_EXPAND,
            title = "短链展开与扫码",
            subtitle = "相册解码、追踪参数清理与逐跳链路",
            category = ToolCategory.ONLINE_NET,
            icon = Icons.Rounded.Link,
            tintColor = AccentViolet,
            badgeBgColor = AccentVioletSoft,
            isOnlineOnly = true
        ),
        ToolSpec(
            id = ToolId.ONLINE_HTTP_CLIENT,
            title = "HTTP 接口调试台",
            subtitle = "GET/POST请求、Header与JSON格式化",
            category = ToolCategory.ONLINE_NET,
            icon = Icons.Rounded.Code,
            tintColor = BrandIndigo,
            badgeBgColor = BrandIndigoContainer,
            isOnlineOnly = true
        ),
        ToolSpec(
            id = ToolId.ONLINE_SSL_CHECK,
            title = "SSL 证书与体检",
            subtitle = "TLS证书链、到期倒计时与安全响应头",
            category = ToolCategory.ONLINE_NET,
            icon = Icons.Rounded.Lock,
            tintColor = AccentEmerald,
            badgeBgColor = AccentEmeraldSoft,
            isOnlineOnly = true
        ),

        // 天气与生活 · life (3 online tools)
        ToolSpec(
            id = ToolId.ONLINE_CURRENCY,
            title = "全币种实时汇率",
            subtitle = "150+国际货币自由搜索互转与离线缓存",
            category = ToolCategory.ONLINE_FINANCE_LIFE,
            icon = Icons.Rounded.CurrencyExchange,
            tintColor = AccentEmerald,
            badgeBgColor = AccentEmeraldSoft,
            isOnlineOnly = true
        ),
        ToolSpec(
            id = ToolId.ONLINE_WEATHER,
            title = "全球天气与空气",
            subtitle = "自由搜索城市、24h趋势、7日预报与AQI",
            category = ToolCategory.ONLINE_FINANCE_LIFE,
            icon = Icons.Rounded.WbSunny,
            tintColor = AccentOrange,
            badgeBgColor = AccentOrangeSoft,
            isOnlineOnly = true
        ),
        ToolSpec(
            id = ToolId.ONLINE_HOLIDAY_CAL,
            title = "全球节假日与时区",
            subtitle = "百国公休日查询与世界多地实时时间",
            category = ToolCategory.ONLINE_FINANCE_LIFE,
            icon = Icons.Rounded.CalendarMonth,
            tintColor = AccentRose,
            badgeBgColor = AccentRoseSoft,
            isOnlineOnly = true
        ),
        ToolSpec(
            id = ToolId.ONLINE_FOOD_BARCODE,
            title = "食品条码营养查验",
            subtitle = "相册扫码查配料、热量糖钠与营养评级",
            category = ToolCategory.ONLINE_FINANCE_LIFE,
            icon = Icons.Rounded.Restaurant,
            tintColor = AccentAmber,
            badgeBgColor = AccentAmberSoft,
            isOnlineOnly = true
        ),
        ToolSpec(
            id = ToolId.ONLINE_COUNTRY_INFO,
            title = "全球国家百科速查",
            subtitle = "250+国家区号、币种语言、时区与驾驶",
            category = ToolCategory.ONLINE_FINANCE_LIFE,
            icon = Icons.Rounded.Public,
            tintColor = AccentSky,
            badgeBgColor = AccentSkySoft,
            isOnlineOnly = true
        ),

        // 阅读与百科 · knowledge (3 online tools)
        ToolSpec(
            id = ToolId.ONLINE_DICT_WIKI,
            title = "词典翻译与百科",
            subtitle = "25+语种自由互译、词典释义与多语百科",
            category = ToolCategory.ONLINE_KNOWLEDGE,
            icon = Icons.AutoMirrored.Rounded.MenuBook,
            tintColor = BrandIndigo,
            badgeBgColor = BrandIndigoContainer,
            isOnlineOnly = true
        ),
        ToolSpec(
            id = ToolId.ONLINE_DAILY_DIGEST,
            title = "每日一言与历史今天",
            subtitle = "12类一言语录与任意日期维基历史档案",
            category = ToolCategory.ONLINE_KNOWLEDGE,
            icon = Icons.Rounded.HistoryEdu,
            tintColor = AccentAmber,
            badgeBgColor = AccentAmberSoft,
            isOnlineOnly = true
        ),
        ToolSpec(
            id = ToolId.ONLINE_BOOK_ISBN,
            title = "图书 ISBN 与文献检索",
            subtitle = "OpenLibrary书籍、Crossref与arXiv预印本",
            category = ToolCategory.ONLINE_KNOWLEDGE,
            icon = Icons.AutoMirrored.Rounded.MenuBook,
            tintColor = AccentSlate,
            badgeBgColor = AccentSlateSoft,
            isOnlineOnly = true
        ),
        ToolSpec(
            id = ToolId.ONLINE_RSS_READER,
            title = "RSS / Atom 订阅阅读",
            subtitle = "自定义博客科技源、本地保存与语音听读",
            category = ToolCategory.ONLINE_KNOWLEDGE,
            icon = Icons.Rounded.RssFeed,
            tintColor = AccentOrange,
            badgeBgColor = AccentOrangeSoft,
            isOnlineOnly = true
        ),
        ToolSpec(
            id = ToolId.ONLINE_MUSIC_SEARCH,
            title = "音频播放器 · 电台与播客",
            subtitle = "全球免费电台、完整播客收听与曲库试听",
            category = ToolCategory.ONLINE_KNOWLEDGE,
            icon = Icons.Rounded.MusicNote,
            tintColor = AccentRose,
            badgeBgColor = AccentRoseSoft,
            isOnlineOnly = true
        ),

        // 开源与探索 · explore (3 online tools)
        ToolSpec(
            id = ToolId.ONLINE_GITHUB_RADAR,
            title = "GitHub 开源雷达",
            subtitle = "自由搜索仓库、语言排序筛选与Release版本",
            category = ToolCategory.ONLINE_EXPLORE,
            icon = Icons.Rounded.Terminal,
            tintColor = BrandIndigo,
            badgeBgColor = BrandIndigoContainer,
            isOnlineOnly = true
        ),
        ToolSpec(
            id = ToolId.ONLINE_PKG_QUERY,
            title = "开源包版本检索",
            subtitle = "npm / PyPI / Maven Central 最新包与协议",
            category = ToolCategory.ONLINE_EXPLORE,
            icon = Icons.Rounded.Inventory2,
            tintColor = AccentEmerald,
            badgeBgColor = AccentEmeraldSoft,
            isOnlineOnly = true
        ),
        ToolSpec(
            id = ToolId.ONLINE_EARTHQUAKE,
            title = "全球实时地震速报",
            subtitle = "USGS震级时间自由筛选与海啸预警监测",
            category = ToolCategory.ONLINE_EXPLORE,
            icon = Icons.Rounded.Sensors,
            tintColor = AccentCoral,
            badgeBgColor = AccentCoralSoft,
            isOnlineOnly = true
        ),
        ToolSpec(
            id = ToolId.ONLINE_HACKER_NEWS,
            title = "Hacker News 科技热榜",
            subtitle = "YC官方Top/Best榜单、评论阅读与语音",
            category = ToolCategory.ONLINE_EXPLORE,
            icon = Icons.Rounded.Forum,
            tintColor = AccentAmber,
            badgeBgColor = AccentAmberSoft,
            isOnlineOnly = true
        ),
        ToolSpec(
            id = ToolId.ONLINE_SPACE_ISS,
            title = "空间站与航天发射",
            subtitle = "ISS实时经纬度轨迹与全球火箭发射倒计时",
            category = ToolCategory.ONLINE_EXPLORE,
            icon = Icons.Rounded.RocketLaunch,
            tintColor = AccentViolet,
            badgeBgColor = AccentVioletSoft,
            isOnlineOnly = true
        )
    )

    val offlineTools: List<ToolSpec> = allTools.filter { !it.isOnlineOnly }
    val onlineTools: List<ToolSpec> = allTools.filter { it.isOnlineOnly }

    val efficiencyTools: List<ToolSpec> = allTools.filter { it.category == ToolCategory.EFFICIENCY }
    val lifeTools: List<ToolSpec> = allTools.filter { it.category == ToolCategory.LIFE }
    val quickTools: List<ToolSpec> = allTools.filter { it.category == ToolCategory.QUICK_TOOLS }
    val gameTools: List<ToolSpec> = allTools.filter { it.category == ToolCategory.GAMES }
    val onlineNetTools: List<ToolSpec> = allTools.filter { it.category == ToolCategory.ONLINE_NET }
    val onlineFinanceLifeTools: List<ToolSpec> = allTools.filter { it.category == ToolCategory.ONLINE_FINANCE_LIFE }
    val onlineKnowledgeTools: List<ToolSpec> = allTools.filter { it.category == ToolCategory.ONLINE_KNOWLEDGE }
    val onlineExploreTools: List<ToolSpec> = allTools.filter { it.category == ToolCategory.ONLINE_EXPLORE }

    fun toolsForCategory(category: ToolCategory): List<ToolSpec> = when (category) {
        ToolCategory.EFFICIENCY -> efficiencyTools
        ToolCategory.LIFE -> lifeTools
        ToolCategory.QUICK_TOOLS -> quickTools
        ToolCategory.GAMES -> gameTools
        ToolCategory.ONLINE_NET -> onlineNetTools
        ToolCategory.ONLINE_FINANCE_LIFE -> onlineFinanceLifeTools
        ToolCategory.ONLINE_KNOWLEDGE -> onlineKnowledgeTools
        ToolCategory.ONLINE_EXPLORE -> onlineExploreTools
    }

    fun findById(toolId: ToolId): ToolSpec = allTools.first { it.id == toolId }
    fun findByKey(key: String): ToolSpec? = ToolId.fromKey(key)?.let { findById(it) }
}
