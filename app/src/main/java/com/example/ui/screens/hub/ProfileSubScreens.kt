package com.example.ui.screens.hub

import android.app.StatusBarManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon as AndroidIcon
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
import com.linshidehao.toolbox.BuildConfig
import com.linshidehao.toolbox.R

private const val PROJECT_REPO_URL = "https://github.com/linshidehao/LightToolbox"
private const val PROJECT_RELEASES_URL = "$PROJECT_REPO_URL/releases"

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProfileSettingsSubScreen(
    group: SettingsGroup,
    uiState: ToolboxUiState,
    localSummary: LocalDataSummary,
    backgroundSyncSettings: BackgroundSyncSettings,
    vpnFakeIpCompat: Boolean,
    widgetAppearance: WidgetAppearanceSettings,
    notifGranted: Boolean,
    onRequestNotifPermission: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onHapticChange: (Boolean) -> Unit,
    onVpnFakeIpCompatChange: (Boolean) -> Unit,
    onUpdateWidgetAppearance: ((WidgetAppearanceSettings) -> WidgetAppearanceSettings) -> Unit,
    onUpdateSyncSettings: ((BackgroundSyncSettings) -> BackgroundSyncSettings) -> Unit,
    onTriggerImmediateSync: () -> Unit,
    onShowMessage: (String) -> Unit,
    onResetLocalData: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(bottom = 8.dp)
    ) {
        CenterAlignedTopAppBar(
            title = { Text(group.title) },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("profile_sub_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back)
                    )
                }
            },
            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (group) {
                    SettingsGroup.ACCOUNT_VERSION -> item {
                        AccountVersionSection(onShowMessage = onShowMessage)
                    }

                    SettingsGroup.BACKGROUND_SYNC -> item {
                        BackgroundSyncSection(
                            settings = backgroundSyncSettings,
                            notifGranted = notifGranted,
                            onRequestNotifPermission = onRequestNotifPermission,
                            onUpdateSyncSettings = onUpdateSyncSettings,
                            onTriggerImmediateSync = onTriggerImmediateSync,
                            onShowMessage = onShowMessage
                        )
                    }

                    SettingsGroup.NETWORK_SECURITY -> item {
                        NetworkSecuritySection(
                            vpnFakeIpCompat = vpnFakeIpCompat,
                            onVpnFakeIpCompatChange = onVpnFakeIpCompatChange
                        )
                    }

                    SettingsGroup.WIDGETS -> item {
                        WidgetsSection(
                            widgetAppearance = widgetAppearance,
                            onUpdateWidgetAppearance = onUpdateWidgetAppearance,
                            onShowMessage = onShowMessage
                        )
                    }

                    SettingsGroup.TOOLS_SHORTCUTS -> item {
                        ToolsShortcutsSection(
                            hapticEnabled = uiState.hapticEnabled,
                            onHapticChange = onHapticChange,
                            onShowMessage = onShowMessage
                        )
                    }

                    SettingsGroup.APPEARANCE -> item {
                        AppearanceSection(
                            themeMode = uiState.themeMode,
                            dynamicColor = uiState.dynamicColor,
                            onThemeModeChange = onThemeModeChange,
                            onDynamicColorChange = onDynamicColorChange
                        )
                    }

                    SettingsGroup.DATA_MANAGEMENT -> item {
                        DataManagementSection(
                            localSummary = localSummary,
                            onResetLocalData = onResetLocalData
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            content()
        }
    }
}

private fun openUrlSafely(context: Context, url: String, onShowMessage: (String) -> Unit) {
    val ok = runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }.isSuccess
    if (!ok) {
        onShowMessage("无法打开浏览器，请手动访问：$url")
    }
}

@Composable
private fun AccountVersionSection(onShowMessage: (String) -> Unit) {
    val context = LocalContext.current
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showLicenseDialog by remember { mutableStateOf(false) }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("隐私说明与权限清单") },
            text = {
                Text(
                    text = "1. 离线优先与模块隔离：「单机」共 ${ToolboxCatalog.offlineTools.size} 项效率工具与小游戏支持 100% 离线运行；「联网」共 ${ToolboxCatalog.onlineTools.size} 项工具按需请求免密钥公共接口。\n\n" +
                        "2. 开源零追踪：不集成广告或第三方追踪分析 SDK，不收集或上传个人身份信息与操作日志；所有本地记录保存在本机私有沙盒。\n\n" +
                        "3. 后台与前台服务：仅在主动开启番茄专注、倒计时或音频播放时启动前台通知服务；WorkManager 后台同步默认关闭。\n\n" +
                        "4. 最小权限：相册选图使用系统照片选择器；实时扫码按需请求 CAMERA；分贝仪按需请求 RECORD_AUDIO；通知提醒按需请求 POST_NOTIFICATIONS。",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("我知道了") }
            }
        )
    }

    if (showLicenseDialog) {
        AlertDialog(
            onDismissRequest = { showLicenseDialog = false },
            title = { Text("MIT 开源许可证") },
            text = {
                Text(
                    text = "Copyright (c) 2026 linshidehao\n\n" +
                        "本项目基于 MIT License 开源发布，允许在保留版权与许可声明的前提下自由使用、修改与分发，软件按“原样”提供，不附带任何明示或暗示担保。",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showLicenseDialog = false }) { Text("关闭") }
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.toolbox_app_icon),
                    contentDescription = "轻巧工具箱图标",
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "轻巧工具箱 · LightToolbox",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "当前版本 v${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "本地单机 ${ToolboxCatalog.offlineTools.size} 项 · 联网 ${ToolboxCatalog.onlineTools.size} 项 · 免登录",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        SettingsCard {
            ActionRow(
                icon = Icons.Rounded.SystemUpdate,
                title = "检查更新",
                subtitle = "前往 GitHub Releases 查看最新发布版本与校验值",
                testTag = "settings_check_updates",
                onClick = { openUrlSafely(context, PROJECT_RELEASES_URL, onShowMessage) }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ActionRow(
                icon = Icons.Rounded.Code,
                title = "GitHub 开源仓库",
                subtitle = "浏览源码、提交反馈与参与贡献",
                testTag = "settings_open_github",
                onClick = { openUrlSafely(context, PROJECT_REPO_URL, onShowMessage) }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ActionRow(
                icon = Icons.Rounded.Description,
                title = "开源许可证",
                subtitle = "MIT License",
                testTag = "settings_open_license",
                onClick = { showLicenseDialog = true }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ActionRow(
                icon = Icons.Rounded.PrivacyTip,
                title = "隐私说明",
                subtitle = "离线隔离、零追踪承诺与权限说明",
                testTag = "privacy_policy_card",
                onClick = { showPrivacyDialog = true }
            )
        }
    }
}

@Composable
private fun ActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BackgroundSyncSection(
    settings: BackgroundSyncSettings,
    notifGranted: Boolean,
    onRequestNotifPermission: () -> Unit,
    onUpdateSyncSettings: ((BackgroundSyncSettings) -> BackgroundSyncSettings) -> Unit,
    onTriggerImmediateSync: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    SettingsCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("启用后台定时同步", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "使用 WorkManager 低功耗调度，关闭后不会在后台联网",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = settings.syncEnabled,
                onCheckedChange = { enabled ->
                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifGranted) {
                        onRequestNotifPermission()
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
                            text = "授予通知权限后可接收计时结束与预警提醒",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    TextButton(
                        onClick = onRequestNotifPermission,
                        modifier = Modifier.testTag("request_notification_permission_button")
                    ) {
                        Text("去开启")
                    }
                }
            }
        }

        if (settings.syncEnabled) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("仅在 Wi-Fi 下执行", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = "避免消耗蜂窝移动数据流量",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = settings.wifiOnly,
                    onCheckedChange = { checked -> onUpdateSyncSettings { it.copy(wifiOnly = checked) } },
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
                            selected = settings.intervalHours == hours,
                            onClick = { onUpdateSyncSettings { it.copy(intervalHours = hours) } },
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
                    checked = settings.syncRatesAndWeather,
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
                    checked = settings.earthquakeAlertEnabled,
                    onCheckedChange = { checked ->
                        onUpdateSyncSettings { it.copy(earthquakeAlertEnabled = checked) }
                    },
                    modifier = Modifier.testTag("bg_sync_quake_switch")
                )
            }

            if (settings.earthquakeAlertEnabled) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(5.0, 5.5, 6.0, 6.5).forEach { mag ->
                        FilterChip(
                            selected = kotlin.math.abs(settings.earthquakeMinMagnitude - mag) < 0.05,
                            onClick = { onUpdateSyncSettings { it.copy(earthquakeMinMagnitude = mag) } },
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
                    checked = settings.rssDigestEnabled,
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
            Text(
                text = settings.lastSyncSummary.ifBlank { "尚未执行后台数据同步" },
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

@Composable
private fun NetworkSecuritySection(
    vpnFakeIpCompat: Boolean,
    onVpnFakeIpCompatChange: (Boolean) -> Unit
) {
    SettingsCard {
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
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "允许公网域名经代理返回 127.x.x.x / 198.18.x.x 虚拟地址",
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

        Text(
            text = "安全防护策略：\n• 直连 127.0.0.1、localhost 与私有局域网 IP（如 10.x / 192.168.x）始终会被拦截。\n• 开启 VPN 兼容仅放行通过域名解析出的 Fake-IP 映射，避免代理环境下联网工具误报。\n• XML/RSS 解析已禁用外部实体，防止 XXE 攻击。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WidgetsSection(
    widgetAppearance: WidgetAppearanceSettings,
    onUpdateWidgetAppearance: ((WidgetAppearanceSettings) -> WidgetAppearanceSettings) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val widgetEntries = remember {
        listOf(
            WidgetPinEntry("待办清单", "桌面直显未完成任务，一键勾选", TodoWidgetReceiver::class.java, "pin_widget_todo"),
            WidgetPinEntry("重要日子倒数", "置顶纪念日或目标日倒计时", DaysCounterWidgetReceiver::class.java, "pin_widget_days"),
            WidgetPinEntry("快捷计数器", "桌面直接 +1 / -1 步进同步", CounterWidgetReceiver::class.java, "pin_widget_counter"),
            WidgetPinEntry("番茄专注", "展示累计专注时长与一键直达", PomodoroWidgetReceiver::class.java, "pin_widget_pomodoro"),
            WidgetPinEntry("天气实况", "展示常驻城市温度与 AQI", WeatherWidgetReceiver::class.java, "pin_widget_weather"),
            WidgetPinEntry("实时汇率", "展示最新基准汇率与快捷刷新", CurrencyWidgetReceiver::class.java, "pin_widget_currency")
        )
    }

    fun requestPinWidget(entry: WidgetPinEntry) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = AppWidgetManager.getInstance(context)
            if (manager.isRequestPinAppWidgetSupported) {
                val ok = manager.requestPinAppWidget(ComponentName(context, entry.receiverClass), null, null)
                onShowMessage(
                    if (ok) "已向桌面发起「${entry.title}」小组件添加请求"
                    else "请长按系统桌面空白处，在「轻巧工具箱」中添加小组件"
                )
                return
            }
        }
        onShowMessage("当前桌面不支持应用内固定，请长按桌面空白处添加「${entry.title}」小组件")
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsCard {
            Text(
                text = "背景透明度（默认轻雾玻璃 25%）",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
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
                text = "文字颜色模式",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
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

        SettingsCard {
            widgetEntries.forEachIndexed { index, entry ->
                if (index > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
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
        }
    }
}

@Composable
private fun ToolsShortcutsSection(
    hapticEnabled: Boolean,
    onHapticChange: (Boolean) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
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

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsCard {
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
                        Text("触感震动反馈", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "点击计数器、计分板与按键时提供微震反馈",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = hapticEnabled,
                    onCheckedChange = onHapticChange,
                    modifier = Modifier.testTag("haptic_switch")
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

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
                            text = "可前往系统切换更自然的本地/云端语音引擎",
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
                    Text("切换")
                }
            }
        }

        SettingsCard {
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
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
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
                        Text("添加")
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            Text(
                text = "桌面长按应用图标可使用 4 项快捷方式：计算器+、待办清单、番茄专注、短链与扫码。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AppearanceSection(
    themeMode: ThemeMode,
    dynamicColor: Boolean,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit
) {
    SettingsCard {
        Text("主题模式", style = MaterialTheme.typography.titleMedium)
        val modes = listOf(
            ThemeMode.SYSTEM to "跟随系统",
            ThemeMode.LIGHT to "浅色模式",
            ThemeMode.DARK to "深色模式"
        )
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            modes.forEachIndexed { index, (mode, label) ->
                SegmentedButton(
                    selected = themeMode == mode,
                    onClick = { onThemeModeChange(mode) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                    modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}")
                ) {
                    Text(label, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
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
                        imageVector = Icons.Rounded.ColorLens,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("Material You 动态取色", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "跟随系统壁纸自动调整主题配色",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = dynamicColor,
                    onCheckedChange = onDynamicColorChange,
                    modifier = Modifier.testTag("dynamic_color_switch")
                )
            }
        }
    }
}

@Composable
private fun DataManagementSection(
    localSummary: LocalDataSummary,
    onResetLocalData: () -> Unit
) {
    var showResetConfirm by remember { mutableStateOf(false) }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("清空本地工具与游戏数据？") },
            text = {
                Text("将清除本地保存的计算记录、自定义转盘、提词台本、比赛局分、倒数日、计数器、待办事项、专注统计与小游戏最高纪录，并恢复初始默认数据。此操作不可撤销。")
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

    val rows = listOf(
        "计算历史" to "${localSummary.calcHistoryCount} 条",
        "决定转盘" to "${localSummary.decisionPresetsCount} 套",
        "提词台本" to "${localSummary.scriptsCount} 篇",
        "重要日子" to "${localSummary.dayEventsCount} 项",
        "计数器" to "${localSummary.countersCount} 个",
        "比赛记录" to "${localSummary.scoreMatchesCount} 场",
        "专注记录" to "${localSummary.pomodoroCount} 次",
        "待办事项" to "${localSummary.todosCount} 条"
    )

    SettingsCard {
        Text("本地存储概览", style = MaterialTheme.typography.titleMedium)
        rows.forEachIndexed { idx, (label, value) ->
            if (idx > 0) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedButton(
            onClick = { showResetConfirm = true },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("reset_local_data_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.DeleteForever,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("重置本地数据", color = MaterialTheme.colorScheme.error)
        }
    }
}
