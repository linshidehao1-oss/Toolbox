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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Weekend
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentOrange
import com.example.ui.theme.AccentRose
import com.example.ui.theme.BrandIndigo
import com.example.viewmodel.ToolboxUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    uiState: ToolboxUiState,
    onSearchQueryChange: (String) -> Unit,
    onOpenCategory: (ToolCategory) -> Unit,
    onOpenTool: (ToolSpec) -> Unit,
    onToggleFavorite: (ToolSpec) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val query = uiState.searchQuery.trim()
    val filteredEfficiency = if (query.isEmpty()) emptyList() else {
        ToolboxCatalog.efficiencyTools.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.subtitle.contains(query, ignoreCase = true)
        }
    }
    val filteredLife = if (query.isEmpty()) emptyList() else {
        ToolboxCatalog.lifeTools.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.subtitle.contains(query, ignoreCase = true)
        }
    }
    val filteredQuick = if (query.isEmpty()) emptyList() else {
        ToolboxCatalog.quickTools.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.subtitle.contains(query, ignoreCase = true)
        }
    }
    val filteredGames = if (query.isEmpty()) emptyList() else {
        ToolboxCatalog.gameTools.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.subtitle.contains(query, ignoreCase = true)
        }
    }
    val filteredOnline = if (query.isEmpty()) emptyList() else {
        ToolboxCatalog.onlineTools.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.subtitle.contains(query, ignoreCase = true)
        }
    }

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
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${stringResource(R.string.app_name)} · 单机",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "${ToolboxCatalog.offlineTools.size - ToolboxCatalog.gameTools.size} 工具 · ${ToolboxCatalog.gameTools.size} 游戏",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("home_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = stringResource(R.string.cd_settings),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // Global Quick Search
                item {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.search_placeholder),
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
                            if (uiState.searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { onSearchQueryChange("") },
                                    modifier = Modifier.testTag("clear_search_button")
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
                            .testTag("home_search_input")
                    )
                }

                if (query.isEmpty()) {
                    // Balanced 4-module Hub
                    item {
                        Text(
                            text = "四大纯离线单机模块 · 零网随时可用",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        )
                    }

                    item {
                        CategoryHubCard(
                            title = stringResource(R.string.section_efficiency),
                            subtitle = "计算器+、番茄专注、待办清单、文本助手、图片压缩与长图拼接",
                            countLabel = "${ToolboxCatalog.efficiencyTools.size} 项工具",
                            previewChips = listOf("计算器+", "番茄专注", "待办清单", "文本助手", "长图拼接"),
                            accentColor = BrandIndigo,
                            icon = Icons.Rounded.AutoAwesome,
                            onClick = { onOpenCategory(ToolCategory.EFFICIENCY) },
                            testTag = "category_card_efficiency"
                        )
                    }

                    item {
                        CategoryHubCard(
                            title = stringResource(R.string.section_life),
                            subtitle = "数日子、房贷比价、AA分账、水平仪、指南针、分贝仪与正念呼吸",
                            countLabel = "${ToolboxCatalog.lifeTools.size} 项工具",
                            previewChips = listOf("数日子", "房贷计算", "AA 分账", "水平仪", "正念呼吸"),
                            accentColor = AccentRose,
                            icon = Icons.Rounded.Weekend,
                            onClick = { onOpenCategory(ToolCategory.LIFE) },
                            testTag = "category_card_life"
                        )
                    }

                    item {
                        CategoryHubCard(
                            title = stringResource(R.string.section_tools),
                            subtitle = "计数器、二维码、大写金额、时间日期计算、随机密码与屏幕检测",
                            countLabel = "${ToolboxCatalog.quickTools.size} 项便携工具",
                            previewChips = listOf("二维码", "计数器", "随机密码", "大写金额", "摩斯手电"),
                            accentColor = AccentOrange,
                            icon = Icons.Rounded.Build,
                            onClick = { onOpenCategory(ToolCategory.QUICK_TOOLS) },
                            testTag = "category_card_tools"
                        )
                    }

                    item {
                        val playedGamesCount = ToolboxCatalog.gameTools.count { it.id.key in uiState.gameHighScores }
                        val extraNote = if (playedGamesCount > 0) {
                            " · 已创 $playedGamesCount 项纪录"
                        } else {
                            " · 本地自动存分"
                        }
                        CategoryHubCard(
                            title = stringResource(R.string.section_games),
                            subtitle = "纯离线零网手势街机与益智合集，随时开局畅玩$extraNote",
                            countLabel = "${ToolboxCatalog.gameTools.size} 款小游戏",
                            previewChips = listOf("袋鼠酷跑", "2048 合体", "贪吃蛇", "打砖块", "经典扫雷"),
                            accentColor = AccentEmerald,
                            icon = Icons.Rounded.SportsEsports,
                            onClick = { onOpenCategory(ToolCategory.GAMES) },
                            testTag = "category_card_games"
                        )
                    }
                } else {
                    // Instant cross-category search results
                    if (filteredEfficiency.isNotEmpty()) {
                        item { SectionHeader(title = stringResource(R.string.section_efficiency), hint = "${filteredEfficiency.size} 项") }
                        val rows = filteredEfficiency.chunked(searchColumns)
                        items(rows.size) { rowIndex ->
                            ToolSearchRow(
                                rowItems = rows[rowIndex],
                                totalCols = searchColumns,
                                uiState = uiState,
                                onOpenTool = onOpenTool,
                                onToggleFavorite = onToggleFavorite
                            )
                        }
                    }

                    if (filteredLife.isNotEmpty()) {
                        item { SectionHeader(title = stringResource(R.string.section_life), hint = "${filteredLife.size} 项") }
                        val rows = filteredLife.chunked(searchColumns)
                        items(rows.size) { rowIndex ->
                            ToolSearchRow(
                                rowItems = rows[rowIndex],
                                totalCols = searchColumns,
                                uiState = uiState,
                                onOpenTool = onOpenTool,
                                onToggleFavorite = onToggleFavorite
                            )
                        }
                    }

                    if (filteredQuick.isNotEmpty()) {
                        item { SectionHeader(title = stringResource(R.string.section_tools), hint = "${filteredQuick.size} 项") }
                        val rows = filteredQuick.chunked(searchColumns)
                        items(rows.size) { rowIndex ->
                            ToolSearchRow(
                                rowItems = rows[rowIndex],
                                totalCols = searchColumns,
                                uiState = uiState,
                                onOpenTool = onOpenTool,
                                onToggleFavorite = onToggleFavorite
                            )
                        }
                    }

                    if (filteredGames.isNotEmpty()) {
                        item { SectionHeader(title = stringResource(R.string.section_games), hint = "${filteredGames.size} 项") }
                        val rows = filteredGames.chunked(searchColumns)
                        items(rows.size) { rowIndex ->
                            ToolSearchRow(
                                rowItems = rows[rowIndex],
                                totalCols = searchColumns,
                                uiState = uiState,
                                onOpenTool = onOpenTool,
                                onToggleFavorite = onToggleFavorite
                            )
                        }
                    }

                    if (filteredOnline.isNotEmpty()) {
                        item { SectionHeader(title = stringResource(R.string.section_online), hint = "${filteredOnline.size} 项") }
                        val rows = filteredOnline.chunked(searchColumns)
                        items(rows.size) { rowIndex ->
                            ToolSearchRow(
                                rowItems = rows[rowIndex],
                                totalCols = searchColumns,
                                uiState = uiState,
                                onOpenTool = onOpenTool,
                                onToggleFavorite = onToggleFavorite
                            )
                        }
                    }

                    if (filteredEfficiency.isEmpty() && filteredLife.isEmpty() && filteredQuick.isEmpty() && filteredGames.isEmpty() && filteredOnline.isEmpty()) {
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
                                        text = "未找到“$query”相关工具或游戏",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(modifier = Modifier.size(4.dp))
                                    Text(
                                        text = "试试搜索“袋鼠”、“水平仪”、“房贷”或“二维码”",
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
private fun CategoryHubCard(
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
                                overflow = TextOverflow.Ellipsis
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
private fun ToolSearchRow(
    rowItems: List<ToolSpec>,
    totalCols: Int,
    uiState: ToolboxUiState,
    onOpenTool: (ToolSpec) -> Unit,
    onToggleFavorite: (ToolSpec) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        rowItems.forEach { tool ->
            EfficiencyToolRowItem(
                tool = tool,
                isFavorite = tool.id.key in uiState.favoriteKeys,
                hapticEnabled = uiState.hapticEnabled,
                onClick = { onOpenTool(tool) },
                onLongClick = { onToggleFavorite(tool) },
                modifier = Modifier.weight(1f)
            )
        }
        repeat(totalCols - rowItems.size) {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun SectionHeader(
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
