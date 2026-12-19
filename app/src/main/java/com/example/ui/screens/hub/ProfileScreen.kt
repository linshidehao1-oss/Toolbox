package com.example.ui.screens.hub

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.BackgroundSyncSettings
import com.example.data.WidgetAppearanceSettings
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentOrange
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.ThemeMode
import com.example.viewmodel.LocalDataSummary
import com.example.viewmodel.ToolboxUiState
import com.example.widget.WidgetStyleHelper
import com.linshidehao.toolbox.BuildConfig

internal enum class SettingsGroup(val title: String) {
    ACCOUNT_VERSION("账户与版本"),
    BACKGROUND_SYNC("后台同步"),
    NETWORK_SECURITY("网络与安全"),
    WIDGETS("小组件"),
    TOOLS_SHORTCUTS("工具与快捷入口"),
    APPEARANCE("外观"),
    DATA_MANAGEMENT("数据管理")
}

private data class SettingsGroupEntry(
    val group: SettingsGroup,
    val icon: ImageVector,
    val accent: Color,
    val statusText: String,
    val description: String,
    val testTag: String
)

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
    var activeGroupKey by rememberSaveable { mutableStateOf<String?>(null) }
    val activeGroup = activeGroupKey?.let { key ->
        SettingsGroup.entries.firstOrNull { it.name == key }
    }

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

    if (activeGroup != null) {
        ProfileSettingsSubScreen(
            group = activeGroup,
            uiState = uiState,
            localSummary = localSummary,
            backgroundSyncSettings = backgroundSyncSettings,
            vpnFakeIpCompat = vpnFakeIpCompat,
            widgetAppearance = widgetAppearance,
            notifGranted = notifGranted,
            onRequestNotifPermission = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            onThemeModeChange = onThemeModeChange,
            onDynamicColorChange = onDynamicColorChange,
            onHapticChange = onHapticChange,
            onVpnFakeIpCompatChange = onVpnFakeIpCompatChange,
            onUpdateWidgetAppearance = onUpdateWidgetAppearance,
            onUpdateSyncSettings = onUpdateSyncSettings,
            onTriggerImmediateSync = onTriggerImmediateSync,
            onShowMessage = onShowMessage,
            onResetLocalData = onResetLocalData,
            onBack = { activeGroupKey = null },
            modifier = modifier
        )
        return
    }

    val totalRecords = localSummary.calcHistoryCount +
        localSummary.decisionPresetsCount +
        localSummary.scriptsCount +
        localSummary.dayEventsCount +
        localSummary.countersCount +
        localSummary.scoreMatchesCount +
        localSummary.pomodoroCount +
        localSummary.todosCount

    val opacityLabel = WidgetStyleHelper.opacityPresets
        .firstOrNull { it.first == widgetAppearance.opacityPercent }
        ?.second ?: "${widgetAppearance.opacityPercent}%"

    val textModeLabel = WidgetStyleHelper.textModeOptions
        .firstOrNull { it.first == widgetAppearance.textMode }
        ?.second ?: "自动文字"

    val themeLabel = when (uiState.themeMode) {
        ThemeMode.SYSTEM -> "跟随系统"
        ThemeMode.LIGHT -> "浅色模式"
        ThemeMode.DARK -> "深色模式"
    }

    val entries = listOf(
        SettingsGroupEntry(
            group = SettingsGroup.ACCOUNT_VERSION,
            icon = Icons.Rounded.Info,
            accent = BrandIndigo,
            statusText = "v${BuildConfig.VERSION_NAME} · MIT 开源",
            description = "版本信息、检查更新、GitHub、许可证与隐私说明",
            testTag = "settings_group_account_version"
        ),
        SettingsGroupEntry(
            group = SettingsGroup.BACKGROUND_SYNC,
            icon = Icons.Rounded.Sync,
            accent = if (backgroundSyncSettings.syncEnabled) AccentEmerald else AccentAmber,
            statusText = if (backgroundSyncSettings.syncEnabled) {
                "已开启 · 每 ${backgroundSyncSettings.intervalHours} 小时"
            } else {
                "已关闭 · 不会后台联网"
            },
            description = "定时刷新汇率、天气、强震预警与 RSS 摘要",
            testTag = "settings_group_background_sync"
        ),
        SettingsGroupEntry(
            group = SettingsGroup.NETWORK_SECURITY,
            icon = Icons.Rounded.Shield,
            accent = AccentCyan,
            statusText = if (vpnFakeIpCompat) "VPN 兼容已开启" else "严格公网校验",
            description = "代理 Fake-IP 兼容与直连内网拦截保护",
            testTag = "settings_group_network_security"
        ),
        SettingsGroupEntry(
            group = SettingsGroup.WIDGETS,
            icon = Icons.Rounded.Widgets,
            accent = AccentViolet,
            statusText = "$opacityLabel · $textModeLabel",
            description = "6 款桌面小组件透明度、文字颜色与一键添加",
            testTag = "settings_group_widgets"
        ),
        SettingsGroupEntry(
            group = SettingsGroup.TOOLS_SHORTCUTS,
            icon = Icons.Rounded.Tune,
            accent = AccentOrange,
            statusText = "${if (uiState.hapticEnabled) "震动已开启" else "震动已关闭"} · 2 磁贴 / 4 快捷方式",
            description = "触感反馈、朗读语音包与控制中心快捷磁贴",
            testTag = "settings_group_tools_shortcuts"
        ),
        SettingsGroupEntry(
            group = SettingsGroup.APPEARANCE,
            icon = Icons.Rounded.DarkMode,
            accent = BrandIndigo,
            statusText = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && uiState.dynamicColor) {
                "$themeLabel · 动态取色"
            } else {
                themeLabel
            },
            description = "深浅主题模式与 Material You 动态配色",
            testTag = "settings_group_appearance"
        ),
        SettingsGroupEntry(
            group = SettingsGroup.DATA_MANAGEMENT,
            icon = Icons.Rounded.Storage,
            accent = MaterialTheme.colorScheme.error,
            statusText = "本地 $totalRecords 条记录",
            description = "查看本地存储概览并支持一键重置数据",
            testTag = "settings_group_data_management"
        )
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Column(modifier = Modifier.padding(bottom = 4.dp)) {
                    Text(
                        text = "设置",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "轻巧工具箱 · 本地优先、零广告零追踪",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(entries, key = { it.group.name }) { entry ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { activeGroupKey = entry.group.name }
                        .testTag(entry.testTag),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(entry.accent.copy(alpha = 0.13f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = entry.icon,
                                contentDescription = null,
                                tint = entry.accent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = entry.group.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(entry.accent.copy(alpha = 0.12f))
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = entry.statusText,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                        color = entry.accent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = entry.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "进入${entry.group.title}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}
