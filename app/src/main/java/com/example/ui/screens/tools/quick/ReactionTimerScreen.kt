package com.example.ui.screens.tools.quick

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlin.random.Random

private enum class ReactionPhase {
    IDLE,
    WAITING,
    GO,
    TOO_EARLY,
    RESULT
}

private fun ratingForMs(ms: Int): String = when {
    ms < 180 -> "闪电级 · 超快反应"
    ms < 240 -> "极快 · 竞技水准"
    ms < 320 -> "良好 · 正常敏捷"
    else -> "沉稳 · 从容不迫"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReactionTimerScreen(
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var phase by remember { mutableStateOf(ReactionPhase.IDLE) }
    var roundToken by remember { mutableIntStateOf(0) }
    var goTimestampNanos by remember { mutableLongStateOf(0L) }
    var lastResultMs by remember { mutableIntStateOf(0) }
    val history = remember { mutableStateListOf<Int>() }

    LaunchedEffect(phase, roundToken) {
        if (phase == ReactionPhase.WAITING) {
            val waitMillis = Random.nextLong(1500L, 4200L)
            delay(waitMillis)
            if (phase == ReactionPhase.WAITING) {
                goTimestampNanos = System.nanoTime()
                phase = ReactionPhase.GO
            }
        }
    }

    fun handleArenaPress() {
        when (phase) {
            ReactionPhase.IDLE,
            ReactionPhase.TOO_EARLY,
            ReactionPhase.RESULT -> {
                roundToken += 1
                phase = ReactionPhase.WAITING
            }

            ReactionPhase.WAITING -> {
                phase = ReactionPhase.TOO_EARLY
                if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }

            ReactionPhase.GO -> {
                val elapsedMs = ((System.nanoTime() - goTimestampNanos) / 1_000_000L)
                    .toInt()
                    .coerceAtLeast(1)
                lastResultMs = elapsedMs
                history.add(0, elapsedMs)
                if (history.size > 10) history.removeAt(history.lastIndex)
                phase = ReactionPhase.RESULT
                if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }

    val bestMs = history.minOrNull()
    val avgRecent = if (history.isEmpty()) null else history.take(5).average().roundToInt()

    @Composable
    fun ReactionArena(modifier: Modifier = Modifier) {
        val bgColor = when (phase) {
            ReactionPhase.IDLE -> BrandIndigo
            ReactionPhase.WAITING -> Color(0xFFB43030)
            ReactionPhase.GO -> AccentEmerald
            ReactionPhase.TOO_EARLY -> AccentAmber
            ReactionPhase.RESULT -> BrandIndigo
        }
        val fgColor = Color.White

        Surface(
            modifier = modifier
                .pointerInput(phase) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        handleArenaPress()
                    }
                }
                .testTag("reaction_arena"),
            shape = RoundedCornerShape(28.dp),
            color = bgColor,
            shadowElevation = 3.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val icon = when (phase) {
                        ReactionPhase.IDLE -> Icons.Rounded.TouchApp
                        ReactionPhase.WAITING -> Icons.Rounded.HourglassEmpty
                        ReactionPhase.GO -> Icons.Rounded.Bolt
                        ReactionPhase.TOO_EARLY -> Icons.Rounded.WarningAmber
                        ReactionPhase.RESULT -> Icons.Rounded.Bolt
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = fgColor,
                        modifier = Modifier.size(48.dp)
                    )

                    when (phase) {
                        ReactionPhase.IDLE -> {
                            Text(
                                text = "点击开始测试",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = fgColor
                            )
                            Text(
                                text = "屏幕变绿的瞬间立刻点击，测试毫秒级反应速度",
                                style = MaterialTheme.typography.bodyMedium,
                                color = fgColor.copy(alpha = 0.88f),
                                textAlign = TextAlign.Center
                            )
                        }

                        ReactionPhase.WAITING -> {
                            Text(
                                text = "保持专注，等待变绿…",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = fgColor
                            )
                            Text(
                                text = "请勿提前点击",
                                style = MaterialTheme.typography.bodyMedium,
                                color = fgColor.copy(alpha = 0.85f)
                            )
                        }

                        ReactionPhase.GO -> {
                            Text(
                                text = "就是现在 · 点击！",
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Bold,
                                color = fgColor
                            )
                        }

                        ReactionPhase.TOO_EARLY -> {
                            Text(
                                text = "抢跑了！",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = fgColor
                            )
                            Text(
                                text = "绿灯还未亮起，轻触重新开始本轮",
                                style = MaterialTheme.typography.bodyMedium,
                                color = fgColor.copy(alpha = 0.9f)
                            )
                        }

                        ReactionPhase.RESULT -> {
                            Text(
                                text = "$lastResultMs ms",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 48.sp,
                                fontWeight = FontWeight.Bold,
                                color = fgColor,
                                modifier = Modifier.testTag("reaction_result_text")
                            )
                            Text(
                                text = ratingForMs(lastResultMs),
                                style = MaterialTheme.typography.titleMedium,
                                color = fgColor.copy(alpha = 0.95f)
                            )
                            Text(
                                text = "轻触画面继续下一轮测试",
                                style = MaterialTheme.typography.bodySmall,
                                color = fgColor.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun StatsCard() {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("本次成绩统计", style = MaterialTheme.typography.titleMedium)
                    if (history.isNotEmpty()) {
                        OutlinedButton(
                            onClick = {
                                history.clear()
                                phase = ReactionPhase.IDLE
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("清零")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile(
                        label = "最快纪录",
                        value = bestMs?.let { "${it}ms" } ?: "--",
                        accent = AccentEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "近5次均值",
                        value = avgRecent?.let { "${it}ms" } ?: "--",
                        accent = BrandIndigo,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "完成次数",
                        value = "${history.size}",
                        accent = AccentCoral,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (history.isNotEmpty()) {
                    Text("历史记录", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        history.forEachIndexed { idx, value ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (value == bestMs) AccentEmerald.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ) {
                                Text(
                                    text = "#${history.size - idx} ${value}ms",
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (value == bestMs) AccentEmerald else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "反应测试",
                isFavorite = isFavorite,
                hapticEnabled = hapticEnabled,
                onBack = onBack,
                onToggleFavorite = onToggleFavorite
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            val isLandscape = maxWidth > maxHeight && maxWidth >= 520.dp
            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 960.dp)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ReactionArena(
                        modifier = Modifier
                            .weight(1.1f)
                            .fillMaxHeight()
                    )
                    Column(
                        modifier = Modifier
                            .weight(0.9f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    ) {
                        StatsCard()
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 580.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ReactionArena(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(290.dp)
                    )
                    StatsCard()
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.1f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
    }
}
