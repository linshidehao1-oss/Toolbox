package com.example.ui.screens.hub

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ToolCategory
import com.example.model.ToolSpec
import com.example.model.ToolboxCatalog
import com.example.ui.components.EfficiencyToolRowItem
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentOrange
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.BrandIndigo
import com.example.viewmodel.ToolboxUiState

@Composable
fun OnlineHubScreen(
    uiState: ToolboxUiState,
    isOnline: Boolean,
    hasCachedRates: Boolean,
    onRefreshNetwork: () -> Unit,
    onOpenCategory: (ToolCategory) -> Unit,
    onOpenTool: (ToolSpec) -> Unit,
    onToggleFavorite: (ToolSpec) -> Unit,
    onGoOfflineHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    var onlineQuery by rememberSaveable { mutableStateOf("") }
    val query = onlineQuery.trim()
    val onlineTools = ToolboxCatalog.onlineTools
    val onlineCategories = listOf(
        ToolCategory.ONLINE_NET,
        ToolCategory.ONLINE_FINANCE_LIFE,
        ToolCategory.ONLINE_KNOWLEDGE,
        ToolCategory.ONLINE_EXPLORE
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
        ) {
            val searchColumns = if (maxWidth >= 700.dp) 3 else 2

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header mirroring HomeScreen
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${stringResource(R.string.app_name)} · 联网",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "${onlineTools.size} 项 · 4 分类",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isOnline) {
                                    AccentEmerald.copy(alpha = 0.14f)
                                } else {
                                    AccentCoral.copy(alpha = 0.14f)
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(if (isOnline) AccentEmerald else AccentCoral)
                                    )
                                    Text(
                                        text = if (isOnline) "已联网" else "离线",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (isOnline) AccentEmerald else AccentCoral
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = onRefreshNetwork,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("online_refresh_status")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "刷新网络状态",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // Connectivity Banner
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = if (isOnline) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                        } else {
                            AccentAmber.copy(alpha = 0.14f)
                        },
                        border = BorderStroke(
                            0.8.dp,
                            if (isOnline) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                            else AccentAmber.copy(alpha = 0.45f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isOnline) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                                contentDescription = null,
                                tint = if (isOnline) MaterialTheme.colorScheme.primary else AccentAmber,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isOnline) {
                                        "零密钥公共接口通道就绪 · 与单机模块彻底隔离"
                                    } else {
                                        "当前处于离线状态"
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isOnline) {
                                        "支持自由搜索与参数自定义，仅在主动查询时请求公开数据源"
                                    } else {
                                        if (hasCachedRates) "「实时汇率」可使用上次缓存牌价；「单机」全部 46 项工具可离线畅用"
                                        else "「单机」内 46 项工具与小游戏无需网络，随时可用"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!isOnline) {
                                TextButton(onClick = onGoOfflineHome) {
                                    Text("去单机")
                                }
                            }
                        }
                    }
                }

                // Online Search Bar
                item {
                    OutlinedTextField(
                        value = onlineQuery,
                        onValueChange = { onlineQuery = it },
                        placeholder = {
                            Text(
                                text = "搜索联网工具（汇率、HTTP、SSL、天气、RSS、HN…）",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = {
                            if (onlineQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { onlineQuery = "" },
                                    modifier = Modifier.testTag("online_clear_search")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "清除搜索"
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.8f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("online_search_input")
                    )
                }

                if (query.isEmpty()) {
                    item {
                        Text(
                            text = "四大免密钥公共接口模块 · 按需联网（进入分类后长按卡片可收藏）",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        )
                    }

                    item {
                        OnlineCategoryHubCard(
                            title = stringResource(R.string.section_online_net),
                            subtitle = "网络测速诊断、DoH/WHOIS、短链展开、HTTP 接口调试台与 SSL 证书体检",
                            countLabel = "${ToolboxCatalog.toolsForCategory(ToolCategory.ONLINE_NET).size} 项工具",
                            previewChips = listOf("网络测速", "DNS/WHOIS", "短链展开", "HTTP调试", "SSL体检"),
                            accentColor = BrandIndigo,
                            icon = Icons.Rounded.Lan,
                            onClick = { onOpenCategory(ToolCategory.ONLINE_NET) },
                            testTag = "category_card_online_net"
                        )
                    }

                    item {
                        OnlineCategoryHubCard(
                            title = stringResource(R.string.section_online_life),
                            subtitle = "全币种汇率走势、全球天气趋势与收藏、国际节假日、食品营养码与国家百科",
                            countLabel = "${ToolboxCatalog.toolsForCategory(ToolCategory.ONLINE_FINANCE_LIFE).size} 项工具",
                            previewChips = listOf("实时汇率", "全球天气", "节假日时区", "食品营养码", "国家百科"),
                            accentColor = AccentEmerald,
                            icon = Icons.Rounded.WbSunny,
                            onClick = { onOpenCategory(ToolCategory.ONLINE_FINANCE_LIFE) },
                            testTag = "category_card_online_life"
                        )
                    }

                    item {
                        OnlineCategoryHubCard(
                            title = stringResource(R.string.section_online_knowledge),
                            subtitle = "多语语音翻译百科、一言历史语音播报、图书/arXiv文献、RSS订阅与音乐试听",
                            countLabel = "${ToolboxCatalog.toolsForCategory(ToolCategory.ONLINE_KNOWLEDGE).size} 项工具",
                            previewChips = listOf("语音翻译", "一言历史", "图书arXiv", "RSS订阅", "音乐试听"),
                            accentColor = AccentViolet,
                            icon = Icons.AutoMirrored.Rounded.MenuBook,
                            onClick = { onOpenCategory(ToolCategory.ONLINE_KNOWLEDGE) },
                            testTag = "category_card_online_knowledge"
                        )
                    }

                    item {
                        OnlineCategoryHubCard(
                            title = stringResource(R.string.section_online_explore),
                            subtitle = "GitHub雷达、包版本与OSV漏洞检测、USGS地震速报、Hacker News与空间站追踪",
                            countLabel = "${ToolboxCatalog.toolsForCategory(ToolCategory.ONLINE_EXPLORE).size} 项工具",
                            previewChips = listOf("GitHub雷达", "包与CVE", "地震速报", "HN热榜", "航天ISS"),
                            accentColor = AccentOrange,
                            icon = Icons.Rounded.Explore,
                            onClick = { onOpenCategory(ToolCategory.ONLINE_EXPLORE) },
                            testTag = "category_card_online_explore"
                        )
                    }

                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Public,
                                    contentDescription = null,
                                    tint = AccentCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "免密钥开放接口：Open ER · Frankfurter · DoH/RDAP · Open-Meteo · OpenFoodFacts · RESTCountries · arXiv · OSV.dev · iTunes · HackerNews · WhereTheISSAt · SpaceDevs · USGS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    var anyMatch = false
                    onlineCategories.forEach { category ->
                        val matches = ToolboxCatalog.toolsForCategory(category).filter {
                            it.title.contains(query, ignoreCase = true) ||
                                it.subtitle.contains(query, ignoreCase = true)
                        }
                        if (matches.isNotEmpty()) {
                            anyMatch = true
                            item(key = "header_${category.key}") {
                                OnlineSearchSectionHeader(
                                    title = category.title,
                                    hint = "${matches.size} 项"
                                )
                            }
                            val rows = matches.chunked(searchColumns)
                            items(rows.size, key = { idx -> "row_${category.key}_$idx" }) { rowIdx ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rows[rowIdx].forEach { tool ->
                                        EfficiencyToolRowItem(
                                            tool = tool,
                                            isFavorite = tool.id.key in uiState.favoriteKeys,
                                            hapticEnabled = uiState.hapticEnabled,
                                            onClick = { onOpenTool(tool) },
                                            onLongClick = { onToggleFavorite(tool) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    repeat(searchColumns - rows[rowIdx].size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    if (!anyMatch) {
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Spacer(modifier = Modifier.size(8.dp))
                                    Text(
                                        text = "未找到“$query”相关联网工具",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(modifier = Modifier.size(4.dp))
                                    Text(
                                        text = "试试搜索“汇率”、“DNS”、“天气”、“GitHub”或“地震”",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnlineCategoryHubCard(
    title: String,
    subtitle: String,
    countLabel: String,
    previewChips: List<String>,
    accentColor: Color,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.85f)),
        shadowElevation = 1.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            accentColor.copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 18.dp, vertical = 18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(accentColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(accentColor.copy(alpha = 0.14f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = countLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = accentColor
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "进入$title",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    previewChips.forEach { label ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlineSearchSectionHeader(
    title: String,
    hint: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = hint,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
