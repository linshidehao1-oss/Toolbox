package com.example.ui.screens.hub

import android.Manifest
import android.app.StatusBarManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon as AndroidIcon
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.R
import com.example.data.BackgroundSyncSettings
import com.example.data.WidgetAppearanceSettings
import com.example.model.ToolboxCatalog
import com.example.service.FillLightTileService
import com.example.service.PomodoroTileService
import com.example.ui.theme.ThemeMode
import com.example.viewmodel.LocalDataSummary
import com.example.viewmodel.ToolboxUiState
import com.example.widget.CounterWidgetReceiver
import com.example.widget.CurrencyWidgetReceiver
import com.example.widget.DaysCounterWidgetReceiver
import com.example.widget.PomodoroWidgetReceiver
import com.example.widget.TodoWidgetReceiver
import com.example.widget.WeatherWidgetReceiver
import com.example.widget.WidgetStyleHelper

private data class WidgetPinEntry(
    val title: String,
    val subtitle: String,
    val receiverClass: Class<*>,
    val testTag: String
)

private data class QuickTilePinEntry(
    val title: String,
    val subtitle: String,
    val serviceClass: Class<*>,
    val iconRes: Int,
    val testTag: String
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    uiState: ToolboxUiState,
    localSummary: LocalDataSummary,
    backgroundSyncSettings: BackgroundSyncSettings = BackgroundSyncSettings(),
    vpnFakeIpCompat: Boolean = true,
    widgetAppearance: WidgetAppearanceSettings = WidgetAppearanceSettings(),
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onHapticChange: (Boolean) -> Unit,
    onVpnFakeIpCompatChange: (Boolean) -> Unit = {},
    onUpdateWidgetAppearance: ((WidgetAppearanceSettings) -> WidgetAppearanceSettings) -> Unit = {},
    onUpdateSyncSettings: ((BackgroundSyncSettings) -> BackgroundSyncSettings) -> Unit = {},
    onTriggerImmediateSync: () -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    onResetLocalData: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var notifGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifGranted = granted
        if (granted) {
            onShowMessage("已获得系统通知权限，可正常接收计时完成与后台预警通知")
        } else {
            onShowMessage("未授予通知权限，计时与预警通知将不会弹出")
        }
    }

    val widgetEntries = remember {
        listOf(
            WidgetPinEntry(
                title = "待办清单",
                subtitle = "桌面直显未完成任务，支持一键勾选打卡",
                receiverClass = TodoWidgetReceiver::class.java,
                testTag = "pin_widget_todo"
            ),
            WidgetPinEntry(
                title = "重要日子倒数",
                subtitle = "置顶纪念日或目标日倒计时看板",
                receiverClass = DaysCounterWidgetReceiver::class.java,
                testTag = "pin_widget_days"
            ),
            WidgetPinEntry(
                title = "快捷计数器",
                subtitle = "桌面直接 +1 / -1 步进并同步数据库",
                receiverClass = CounterWidgetReceiver::class.java,
                testTag = "pin_widget_counter"
            ),
            WidgetPinEntry(
                title = "番茄专注",
                subtitle = "展示累计专注时长与一键直达专注页面",
                receiverClass = PomodoroWidgetReceiver::class.java,
                testTag = "pin_widget_pomodoro"
            ),
            WidgetPinEntry(
                title = "天气实况",
                subtitle = "展示常驻城市温度、天气与 AQI，支持手动刷新",
                receiverClass = WeatherWidgetReceiver::class.java,
                testTag = "pin_widget_weather"
            ),
            WidgetPinEntry(
                title = "实时汇率",
                subtitle = "展示最新基准汇率速览与快捷刷新按钮",
                receiverClass = CurrencyWidgetReceiver::class.java,
                testTag = "pin_widget_currency"
            )
        )
    }

    val quickTileEntries = remember {
        listOf(
            QuickTilePinEntry(
                title = "屏幕补光灯",
                subtitle = "下拉控制中心一键打开全屏补光灯",
                serviceClass = FillLightTileService::class.java,
                iconRes = R.drawable.ic_tile_light,
                testTag = "pin_tile_light"
            ),
            QuickTilePinEntry(
                title = "番茄专注",
                subtitle = "查看实时计时状态或一键开启 25 分钟专注",
                serviceClass = PomodoroTileService::class.java,
                iconRes = R.drawable.ic_tile_pomodoro,
                testTag = "pin_tile_pomodoro"
            )
        )
    }

    fun requestPinWidget(entry: WidgetPinEntry) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = AppWidgetManager.getInstance(context)
            if (manager.isRequestPinAppWidgetSupported) {
                val ok = manager.requestPinAppWidget(
                    ComponentName(context, entry.receiverClass),
                    null,
                    null
                )
                onShowMessage(
                    if (ok) "已向桌面发起「${entry.title}」小组件添加请求"
                    else "请长按系统桌面空白处，在「轻巧工具箱」中添加小组件"
                )
                return
            }
        }
        onShowMessage("当前桌面不支持应用内固定，请长按桌面空白处添加「${entry.title}」小组件")
    }

    fun requestPinQuickTile(entry: QuickTilePinEntry) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val sbm = context.getSystemService(StatusBarManager::class.java)
            if (sbm != null) {
                sbm.requestAddTileService(
                    ComponentName(context, entry.serviceClass),
                    entry.title,
                    AndroidIcon.createWithResource(context, entry.iconRes),
                    context.mainExecutor
                ) { result ->
                    when (result) {
                        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ->
                            onShowMessage("已添加「${entry.title}」到系统快捷设置面板")
                        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED ->
                            onShowMessage("「${entry.title}」已在系统快捷设置面板中")
                    }
                }
                return
            }
        }
        onShowMessage("请下拉系统控制中心，点击编辑按钮添加「${entry.title}」快捷磁贴")
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("隐私政策与数据安全声明") },
            text = {
                Text(
                    text = "1. 离线优先与模块隔离：「单机」四大模块共 ${ToolboxCatalog.offlineTools.size} 项效率工具与小游戏支持 100% 离线本地运行；「联网」标签页四大分类共 ${ToolboxCatalog.onlineTools.size} 项工具按需请求免密钥公共接口。\n\n" +
                        "2. 开源零追踪承诺：本应用为开源项目，不集成广告或第三方追踪分析 SDK，绝不收集或上传任何个人身份信息与操作日志；所有计算历史、提词台本、待办、分账、小组件缓存与游戏最高纪录均保存在本机私有沙盒。\n\n" +
                        "3. 前台服务与省电同步说明：仅当您主动启动番茄专注、多路倒计时或语音/试听播放时，应用才按 Android 系统规范启动对应的前台通知服务并在结束时自动停止；低功耗后台定时同步（WorkManager）默认关闭，仅在您手动开启后按 Wi-Fi 与电量约束刷新汇率、天气或地震/RSS 摘要。\n\n" +
                        "4. 最小化权限说明：图片保存与相册扫码采用系统照片选择器及 MediaStore / FileProvider；实时扫码功能仅在您主动点击「相机扫码」时按需请求相机（CAMERA）；本地音乐扫描按需申请音频读取（READ_MEDIA_AUDIO / 旧版 READ_EXTERNAL_STORAGE），也支持零权限系统文档选择器；「分贝仪」按需请求麦克风（RECORD_AUDIO）；通知权限（POST_NOTIFICATIONS）仅在计时提醒或开启后台预警时按需申请。",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("我知道了") }
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("清空本地工具与游戏数据？") },
            text = {
                Text("将清除本地保存的计算记录、自定义转盘、提词台本、比赛局分、倒数日、计数器、待办事项、专注统计与小游戏最高纪录，并恢复初始默认示例数据。此操作不可撤销。")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetLocalData()
                        showResetConfirm = false
                    }
                ) {
                    Text("确认清空", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("取消") }
            }
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "我的与设置",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "后台运行、桌面小组件、外观自定义与合规信息",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Stats Banner
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "轻巧工具箱 v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "内置 ${ToolboxCatalog.offlineTools.size - ToolboxCatalog.gameTools.size} 款离线工具 · ${ToolboxCatalog.gameTools.size} 款小游戏 · ${ToolboxCatalog.onlineTools.size} 款联网工具",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.Build,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }

            // Background Sync & Notification Settings
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Sync,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "后台定时同步与预警",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "使用系统 WorkManager 低功耗调度，默认关闭不常驻",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = backgroundSyncSettings.syncEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifGranted) {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    onUpdateSyncSettings { it.copy(syncEnabled = enabled) }
                                },
                                modifier = Modifier.testTag("bg_sync_master_switch")
                            )
                        }

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifGranted) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.NotificationsActive,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "授予通知权限后可弹出计时结束与预警提醒",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    TextButton(
                                        onClick = {
                                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        },
                                        modifier = Modifier.testTag("request_notification_permission_button")
                                    ) {
                                        Text("去开启")
                                    }
                                }
                            }
                        }

                        if (backgroundSyncSettings.syncEnabled) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("仅在 Wi-Fi 下执行后台同步", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        text = "避免消耗蜂窝移动网络流量",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = backgroundSyncSettings.wifiOnly,
                                    onCheckedChange = { checked ->
                                        onUpdateSyncSettings { it.copy(wifiOnly = checked) }
                                    },
                                    modifier = Modifier.testTag("bg_sync_wifi_only_switch")
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "同步间隔周期",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    listOf(3, 6, 12, 24).forEach { hours ->
                                        FilterChip(
                                            selected = backgroundSyncSettings.intervalHours == hours,
                                            onClick = {
                                                onUpdateSyncSettings { it.copy(intervalHours = hours) }
                                            },
                                            label = { Text("每 ${hours} 小时") },
                                            modifier = Modifier.testTag("bg_sync_interval_${hours}h")
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("同步汇率缓存与常驻天气", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        text = "自动刷新桌面汇率与天气小组件数据",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = backgroundSyncSettings.syncRatesAndWeather,
                                    onCheckedChange = { checked ->
                                        onUpdateSyncSettings { it.copy(syncRatesAndWeather = checked) }
                                    },
                                    modifier = Modifier.testTag("bg_sync_rates_weather_switch")
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("全球强震预警通知 (USGS)", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        text = "发现高于设定震级的新近 24 小时地震时推送提醒",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = backgroundSyncSettings.earthquakeAlertEnabled,
                                    onCheckedChange = { checked ->
                                        onUpdateSyncSettings { it.copy(earthquakeAlertEnabled = checked) }
                                    },
                                    modifier = Modifier.testTag("bg_sync_quake_switch")
                                )
                            }

                            if (backgroundSyncSettings.earthquakeAlertEnabled) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    listOf(5.0, 5.5, 6.0, 6.5).forEach { mag ->
                                        FilterChip(
                                            selected = kotlin.math.abs(backgroundSyncSettings.earthquakeMinMagnitude - mag) < 0.05,
                                            onClick = {
                                                onUpdateSyncSettings { it.copy(earthquakeMinMagnitude = mag) }
                                            },
                                            label = { Text("≥ M$mag") },
                                            modifier = Modifier.testTag("bg_sync_quake_mag_${mag.toString().replace('.', '_')}")
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("RSS 订阅新文章摘要提醒", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        text = "首个已订阅 RSS 源有新标题时发送通知摘要",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = backgroundSyncSettings.rssDigestEnabled,
                                    onCheckedChange = { checked ->
                                        onUpdateSyncSettings { it.copy(rssDigestEnabled = checked) }
                                    },
                                    modifier = Modifier.testTag("bg_sync_rss_switch")
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VpnKey,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "兼容 VPN / Fake-IP 代理模式",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "允许公网域名经代理返回 127.x.x.x / 198.18.x.x，直连内网 IP 与 localhost 仍会被拦截",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = vpnFakeIpCompat,
                                onCheckedChange = onVpnFakeIpCompatChange,
                                modifier = Modifier.testTag("vpn_fake_ip_compat_switch")
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = backgroundSyncSettings.lastSyncSummary.ifBlank { "尚未执行后台数据同步" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            FilledTonalButton(
                                onClick = {
                                    onTriggerImmediateSync()
                                    onShowMessage("已加入后台同步队列，将在联网时自动更新缓存")
                                },
                                modifier = Modifier.testTag("bg_sync_now_button")
                            ) {
                                Text("立即同步")
                            }
                        }
                    }
                }
            }

            // Home Widgets & Quick Settings Tiles
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Widgets,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "桌面小组件与系统快捷入口",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "支持 6 款透明动态 Glance 小组件、4 项长按快捷方式与 2 个状态栏磁贴",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "小组件背景透明度（默认轻雾玻璃 25%）",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    WidgetStyleHelper.opacityPresets.forEach { (pct, label) ->
                                        FilterChip(
                                            selected = widgetAppearance.opacityPercent == pct,
                                            onClick = {
                                                onUpdateWidgetAppearance { it.copy(opacityPercent = pct) }
                                                onShowMessage("已切换小组件透明度：$label")
                                            },
                                            label = { Text(label) },
                                            modifier = Modifier.testTag("widget_opacity_$pct")
                                        )
                                    }
                                }
                                Text(
                                    text = "小组件文字颜色",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    WidgetStyleHelper.textModeOptions.forEach { (mode, label) ->
                                        FilterChip(
                                            selected = widgetAppearance.textMode == mode,
                                            onClick = {
                                                onUpdateWidgetAppearance { it.copy(textMode = mode) }
                                                onShowMessage("已切换小组件文字：$label")
                                            },
                                            label = { Text(label) },
                                            modifier = Modifier.testTag("widget_text_mode_${mode.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }

                        widgetEntries.forEachIndexed { index, entry ->
                            if (index > 0) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text(
                                        text = entry.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = { requestPinWidget(entry) },
                                    modifier = Modifier.testTag(entry.testTag)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AddToHomeScreen,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("添加")
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "控制中心快捷磁贴",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }

                        quickTileEntries.forEach { tile ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tile.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text(
                                        text = tile.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = { requestPinQuickTile(tile) },
                                    modifier = Modifier.testTag(tile.testTag)
                                ) {
                                    Text("添加磁贴")
                                }
                            }
                        }
                    }
                }
            }

            // Appearance Settings
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.DarkMode,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "外观主题",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        val modes = listOf(
                            ThemeMode.SYSTEM to "跟随系统",
                            ThemeMode.LIGHT to "浅色模式",
                            ThemeMode.DARK to "深色模式"
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            modes.forEachIndexed { index, (mode, label) ->
                                SegmentedButton(
                                    selected = uiState.themeMode == mode,
                                    onClick = { onThemeModeChange(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = modes.size
                                    ),
                                    modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}")
                                ) {
                                    Text(label, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ColorLens,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "Material You 动态取色",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = "跟随系统壁纸自动调整主题色",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = uiState.dynamicColor,
                                    onCheckedChange = onDynamicColorChange,
                                    modifier = Modifier.testTag("dynamic_color_switch")
                                )
                            }
                        }
                    }
                }
            }

            // Interaction Settings
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Vibration,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "触感震动反馈",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "点击计数器、计分板与按键时提供微震反馈",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = uiState.hapticEnabled,
                                onCheckedChange = onHapticChange,
                                modifier = Modifier.testTag("haptic_switch")
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RecordVoiceOver,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "系统朗读语音包 (TTS)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "应用已自动优选高质量语音；可前往系统切换更自然的语音引擎",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = {
                                    val launched = runCatching {
                                        context.startActivity(
                                            Intent("com.android.settings.TTS_SETTINGS")
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }.isSuccess
                                    if (!launched) {
                                        onShowMessage("无法直接打开系统语音设置，请在系统设置中搜索「文字转语音」")
                                    }
                                },
                                modifier = Modifier.testTag("profile_tts_settings_button")
                            ) {
                                Text("切换语音包")
                            }
                        }
                    }
                }
            }

            // Local Storage Overview & Management
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Storage,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("本地数据存储概览", style = MaterialTheme.typography.titleMedium)
                            }
                            TextButton(
                                onClick = { showResetConfirm = true },
                                modifier = Modifier.testTag("reset_local_data_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteForever,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("重置数据", color = MaterialTheme.colorScheme.error)
                            }
                        }

                        Text(
                            text = "计算记录 ${localSummary.calcHistoryCount} 条 · 决定转盘 ${localSummary.decisionPresetsCount} 套 · " +
                                "提词台本 ${localSummary.scriptsCount} 篇 · 重要日子 ${localSummary.dayEventsCount} 项 · " +
                                "计数器 ${localSummary.countersCount} 个 · 比赛记录 ${localSummary.scoreMatchesCount} 场 · " +
                                "专注记录 ${localSummary.pomodoroCount} 次 · 待办事项 ${localSummary.todosCount} 条",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Privacy & Play Store Compliance Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { showPrivacyDialog = true }
                        .testTag("privacy_policy_card"),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PrivacyTip,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "开源承诺 · 离线、联网与后台权限说明",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "46项单机纯离线 · ${ToolboxCatalog.onlineTools.size}项免密钥公共接口 · 按需前台服务（点击查看详情）",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

