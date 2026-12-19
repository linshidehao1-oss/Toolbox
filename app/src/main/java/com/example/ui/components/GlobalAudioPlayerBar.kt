package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forward30
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.service.AudioRepeatMode
import com.example.service.BackgroundMediaController
import com.example.service.BackgroundMediaUiState
import com.example.service.MediaPlaybackMode
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun MiniAudioPlayerBar(
    state: BackgroundMediaUiState,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val primaryAmbient by animateColorAsState(
        targetValue = Color(state.primaryColorArgb),
        animationSpec = tween(550),
        label = "mini_primary"
    )
    val accentAmbient by animateColorAsState(
        targetValue = Color(state.accentColorArgb),
        animationSpec = tween(550),
        label = "mini_accent"
    )
    val artBitmap = remember(state.artworkBitmap) { state.artworkBitmap?.asImageBitmap() }
    var dragAccumulator by remember { mutableFloatStateOf(0f) }

    AnimatedVisibility(
        visible = state.hasActiveMedia,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(20.dp))
                .pointerInput(state.queue.size) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragAccumulator = 0f },
                        onHorizontalDrag = { _, dragAmount -> dragAccumulator += dragAmount },
                        onDragEnd = {
                            if (state.queue.size > 1) {
                                if (dragAccumulator < -110f) {
                                    BackgroundMediaController.skipToNext(context)
                                } else if (dragAccumulator > 110f) {
                                    BackgroundMediaController.skipToPrevious(context)
                                }
                            }
                            dragAccumulator = 0f
                        }
                    )
                }
                .clickable { onExpand() }
                .testTag("mini_audio_player_bar"),
            shape = RoundedCornerShape(20.dp),
            color = primaryAmbient.copy(alpha = 0.94f),
            tonalElevation = 6.dp,
            shadowElevation = 8.dp,
            border = BorderStroke(0.9.dp, accentAmbient.copy(alpha = 0.5f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                primaryAmbient.copy(alpha = 0.96f),
                                Color(0xFF15161F).copy(alpha = 0.92f)
                            )
                        )
                    )
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Artwork thumbnail or equalizer emblem
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(
                                    Brush.linearGradient(listOf(primaryAmbient, accentAmbient))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (artBitmap != null) {
                                Image(
                                    bitmap = artBitmap,
                                    contentDescription = "封面",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (state.isBuffering) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color.Black.copy(alpha = 0.45f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = Color.White
                                        )
                                    }
                                }
                            } else if (state.isBuffering) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                            } else {
                                EqualizerBarsMini(
                                    active = state.isPlaying,
                                    color = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (state.isLive) {
                                    LivePulsePill(compact = true)
                                } else if (state.sourceLabel.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(5.dp),
                                        color = accentAmbient.copy(alpha = 0.35f)
                                    ) {
                                        Text(
                                            text = state.sourceLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = Color.White,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = state.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                            Text(
                                text = when {
                                    state.isBuffering -> "正在缓冲音频流…"
                                    state.sleepTimerRemainingSec != null ->
                                        "${state.subtitle.ifBlank { "后台播放中" }} · 定时 ${BackgroundMediaController.formatDurationMs(state.sleepTimerRemainingSec * 1000L)}"
                                    state.isPaused -> "已暂停 · 左右滑动可切歌"
                                    else -> state.subtitle.ifBlank { "点击展开沉浸式播放器" }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(
                            onClick = { BackgroundMediaController.togglePlayPause(context) },
                            modifier = Modifier.testTag("mini_player_toggle_button")
                        ) {
                            Icon(
                                imageVector = when {
                                    state.mode == MediaPlaybackMode.TTS -> Icons.Rounded.Stop
                                    state.isPlaying || state.isBuffering -> Icons.Rounded.Pause
                                    else -> Icons.Rounded.PlayArrow
                                },
                                contentDescription = if (state.isPlaying) "暂停" else "播放",
                                tint = Color.White
                            )
                        }

                        if (state.queue.size > 1) {
                            IconButton(
                                onClick = { BackgroundMediaController.skipToNext(context) },
                                modifier = Modifier.testTag("mini_player_next_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipNext,
                                    contentDescription = "下一首",
                                    tint = Color.White.copy(alpha = 0.9f)
                                )
                            }
                        }

                        IconButton(
                            onClick = { BackgroundMediaController.stopAll() },
                            modifier = Modifier.testTag("mini_player_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "停止并关闭播放器",
                                tint = Color.White.copy(alpha = 0.65f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    if (state.canSeek) {
                        val progress = (state.positionMs.toFloat() / state.durationMs.coerceAtLeast(1L).toFloat())
                            .coerceIn(0f, 1f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.5.dp)
                                .background(Color.White.copy(alpha = 0.14f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progress)
                                    .height(2.5.dp)
                                    .background(
                                        Brush.horizontalGradient(listOf(accentAmbient, Color.White))
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}

private enum class UtilityDrawer {
    NONE, SPEED, SLEEP, QUEUE
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NowPlayingBottomSheet(
    state: BackgroundMediaUiState,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // 0 = 封面(黑胶), 1 = 歌词, 2 = 音效
    var stageMode by remember { mutableIntStateOf(0) }
    var openUtility by remember { mutableStateOf(UtilityDrawer.NONE) }
    var showRemainingTime by remember { mutableStateOf(false) }
    var transientNotice by remember { mutableStateOf<String?>(null) }

    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val primaryAmbient by animateColorAsState(
        targetValue = Color(state.primaryColorArgb),
        animationSpec = tween(700),
        label = "sheet_primary"
    )
    val accentAmbient by animateColorAsState(
        targetValue = Color(state.accentColorArgb),
        animationSpec = tween(700),
        label = "sheet_accent"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        containerColor = Color(0xFF0E0F17)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            primaryAmbient.copy(alpha = 0.92f),
                            primaryAmbient.copy(alpha = 0.45f),
                            Color(0xFF0D0E16)
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(top = 12.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Sheet Handle
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.34f))
                )

                // Top Header: Source + Audio Quality Badge + Collapse
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "收起播放器",
                            tint = Color.White
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (state.isLive) {
                            LivePulsePill(compact = false)
                        } else {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = state.sourceLabel.ifBlank {
                                        if (state.mode == MediaPlaybackMode.TTS) "TTS 朗读" else "音频播放"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (state.audioFormatLabel.isNotBlank() && state.audioFormatLabel != "LIVE") {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = accentAmbient.copy(alpha = 0.28f),
                                border = BorderStroke(0.8.dp, accentAmbient.copy(alpha = 0.65f))
                            ) {
                                Text(
                                    text = state.audioFormatLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.size(48.dp))
                }

                // Segmented Mode Switcher: 封面 / 歌词 / 音效
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.1f),
                    border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.14f))
                ) {
                    Row(
                        modifier = Modifier.padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("封面", "歌词", "音效").forEachIndexed { idx, label ->
                            val selected = stageMode == idx
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (selected) Color.White.copy(alpha = 0.22f) else Color.Transparent)
                                    .clickable { stageMode = idx }
                                    .padding(horizontal = 18.dp, vertical = 7.dp)
                                    .testTag("player_stage_tab_$idx"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) Color.White else Color.White.copy(alpha = 0.68f)
                                )
                            }
                        }
                    }
                }

                // Main Stage Area
                AnimatedContent(
                    targetState = stageMode,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                    label = "stage_content"
                ) { mode ->
                    when (mode) {
                        0 -> VinylArtworkStage(
                            bitmap = state.artworkBitmap,
                            primaryColor = primaryAmbient,
                            accentColor = accentAmbient,
                            isPlaying = state.isPlaying,
                            isLive = state.isLive
                        )
                        1 -> SyncedLyricsView(
                            lines = state.lrcLines,
                            positionMs = state.positionMs,
                            accentColor = accentAmbient,
                            hasActiveTrack = state.activeUtteranceId != null,
                            onNotice = { transientNotice = it }
                        )
                        else -> StudioEqualizerPanel(accentColor = accentAmbient)
                    }
                }

                // Transient notice for lyrics import etc.
                if (!transientNotice.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = accentAmbient.copy(alpha = 0.26f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = transientNotice!!,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { transientNotice = null },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "关闭提示",
                                    tint = Color.White.copy(alpha = 0.8f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                // Track Title + Subtitle + Heart Like button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = state.title,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = state.subtitle.ifBlank { state.sourceLabel },
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.7f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (state.activeUtteranceId != null && state.mode != MediaPlaybackMode.TTS) {
                        IconButton(
                            onClick = {
                                val id = state.activeUtteranceId ?: return@IconButton
                                BackgroundMediaController.toggleLikeTrack(context, id)
                            },
                            modifier = Modifier.testTag("player_like_button")
                        ) {
                            Icon(
                                imageVector = if (state.isCurrentLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = if (state.isCurrentLiked) "取消喜欢" else "喜欢此曲目",
                                tint = if (state.isCurrentLiked) Color(0xFFFF5E84) else Color.White.copy(alpha = 0.8f),
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }

                if (!state.errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFB3261E).copy(alpha = 0.45f),
                        border = BorderStroke(0.6.dp, Color(0xFFFF8A80).copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = state.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                // Progress Slider / Live Status Card
                if (state.canSeek) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        val liveFraction = (state.positionMs.toFloat() / state.durationMs.coerceAtLeast(1L).toFloat())
                            .coerceIn(0f, 1f)
                        Slider(
                            value = if (dragging) dragFraction else liveFraction,
                            onValueChange = {
                                dragging = true
                                dragFraction = it
                            },
                            onValueChangeFinished = {
                                val targetMs = (dragFraction * state.durationMs).toLong()
                                BackgroundMediaController.seekTo(targetMs)
                                dragging = false
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = Color.White,
                                inactiveTrackColor = Color.White.copy(alpha = 0.24f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("player_progress_slider")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val shownMs = if (dragging) (dragFraction * state.durationMs).toLong() else state.positionMs
                            Text(
                                text = BackgroundMediaController.formatDurationMs(shownMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                            Text(
                                text = if (showRemainingTime) {
                                    "-" + BackgroundMediaController.formatDurationMs((state.durationMs - shownMs).coerceAtLeast(0L))
                                } else {
                                    BackgroundMediaController.formatDurationMs(state.durationMs)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { showRemainingTime = !showRemainingTime }
                                    .padding(horizontal = 4.dp)
                            )
                        }
                    }
                } else if (state.isLive) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Radio,
                                contentDescription = null,
                                tint = accentAmbient,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (state.isBuffering) "正在连接全球直播流…" else "实时广播中 · 熄屏后台不断连",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }
                }

                // Pro Transport Row: Shuffle · Prev · Play/Pause · Next · Repeat
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { BackgroundMediaController.toggleShuffle() },
                        modifier = Modifier.testTag("player_shuffle_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = if (state.isShuffle) "已开启随机播放" else "开启随机播放",
                            tint = if (state.isShuffle) accentAmbient else Color.White.copy(alpha = 0.62f)
                        )
                    }

                    IconButton(
                        onClick = { BackgroundMediaController.skipToPrevious(context) },
                        enabled = state.queue.isNotEmpty(),
                        modifier = Modifier.testTag("player_prev_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "上一首",
                            tint = if (state.queue.isNotEmpty()) Color.White else Color.White.copy(alpha = 0.3f),
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    FilledIconButton(
                        onClick = { BackgroundMediaController.togglePlayPause(context) },
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = Color.White,
                            contentColor = Color(0xFF10121A)
                        ),
                        modifier = Modifier
                            .size(68.dp)
                            .testTag("player_play_pause_button")
                    ) {
                        if (state.isBuffering) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(28.dp),
                                strokeWidth = 2.5.dp,
                                color = Color(0xFF10121A)
                            )
                        } else {
                            Icon(
                                imageVector = when {
                                    state.mode == MediaPlaybackMode.TTS -> Icons.Rounded.Stop
                                    state.isPlaying -> Icons.Rounded.Pause
                                    else -> Icons.Rounded.PlayArrow
                                },
                                contentDescription = if (state.isPlaying) "暂停" else "播放",
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = { BackgroundMediaController.skipToNext(context) },
                        enabled = state.queue.isNotEmpty(),
                        modifier = Modifier.testTag("player_next_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "下一首",
                            tint = if (state.queue.isNotEmpty()) Color.White else Color.White.copy(alpha = 0.3f),
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    IconButton(
                        onClick = { BackgroundMediaController.cycleRepeatMode() },
                        modifier = Modifier.testTag("player_repeat_button")
                    ) {
                        Icon(
                            imageVector = if (state.repeatMode == AudioRepeatMode.ONE) {
                                Icons.Rounded.RepeatOne
                            } else {
                                Icons.Rounded.Repeat
                            },
                            contentDescription = "循环模式：${state.repeatMode.label}",
                            tint = if (state.repeatMode == AudioRepeatMode.OFF) {
                                Color.White.copy(alpha = 0.62f)
                            } else {
                                accentAmbient
                            }
                        )
                    }
                }

                // Bottom Utility Dock
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (state.canSeek) {
                        IconButton(
                            onClick = { BackgroundMediaController.skipByMs(-15_000L) },
                            modifier = Modifier.testTag("player_rewind_15s_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Replay10,
                                contentDescription = "快退 15 秒",
                                tint = Color.White.copy(alpha = 0.8f)
                            )
                        }
                    }
                    if (!state.isLive) {
                        UtilityDockChip(
                            icon = Icons.Rounded.Speed,
                            label = "${state.speechRate}×",
                            active = openUtility == UtilityDrawer.SPEED || kotlin.math.abs(state.speechRate - 1f) > 0.05f,
                            accentColor = accentAmbient,
                            onClick = {
                                openUtility = if (openUtility == UtilityDrawer.SPEED) UtilityDrawer.NONE else UtilityDrawer.SPEED
                            }
                        )
                    }
                    UtilityDockChip(
                        icon = Icons.Rounded.Bedtime,
                        label = state.sleepTimerRemainingSec?.let {
                            BackgroundMediaController.formatDurationMs(it * 1000L)
                        } ?: "定时",
                        active = openUtility == UtilityDrawer.SLEEP || state.sleepTimerRemainingSec != null,
                        accentColor = accentAmbient,
                        onClick = {
                            openUtility = if (openUtility == UtilityDrawer.SLEEP) UtilityDrawer.NONE else UtilityDrawer.SLEEP
                        }
                    )
                    if (state.queue.isNotEmpty()) {
                        UtilityDockChip(
                            icon = Icons.AutoMirrored.Rounded.QueueMusic,
                            label = "队列 ${state.queue.size}",
                            active = openUtility == UtilityDrawer.QUEUE,
                            accentColor = accentAmbient,
                            onClick = {
                                openUtility = if (openUtility == UtilityDrawer.QUEUE) UtilityDrawer.NONE else UtilityDrawer.QUEUE
                            },
                            testTag = "player_queue_toggle_button"
                        )
                    }
                    if (state.canSeek) {
                        IconButton(
                            onClick = { BackgroundMediaController.skipByMs(30_000L) },
                            modifier = Modifier.testTag("player_forward_30s_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Forward30,
                                contentDescription = "快进 30 秒",
                                tint = Color.White.copy(alpha = 0.8f)
                            )
                        }
                    }
                }

                // Expandable Utility Drawer
                AnimatedVisibility(visible = openUtility != UtilityDrawer.NONE) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White.copy(alpha = 0.07f),
                        border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.padding(14.dp)) {
                            when (openUtility) {
                                UtilityDrawer.SPEED -> {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = "播放倍速",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                                                val selected = kotlin.math.abs(state.speechRate - spd) < 0.05f
                                                FilterChip(
                                                    selected = selected,
                                                    onClick = { BackgroundMediaController.setSpeechRate(spd) },
                                                    label = { Text("${spd}×") },
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        containerColor = Color.White.copy(alpha = 0.08f),
                                                        labelColor = Color.White,
                                                        selectedContainerColor = accentAmbient,
                                                        selectedLabelColor = Color.White
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                                UtilityDrawer.SLEEP -> {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = state.sleepTimerRemainingSec?.let {
                                                "睡眠定时（剩余 ${BackgroundMediaController.formatDurationMs(it * 1000L)}）"
                                            } ?: "睡眠定时关闭",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            listOf(null to "关闭", 15 to "15分", 30 to "30分", 45 to "45分", 60 to "60分").forEach { (mins, label) ->
                                                val active = if (mins == null) {
                                                    state.sleepTimerRemainingSec == null
                                                } else {
                                                    state.sleepTimerRemainingSec != null &&
                                                        state.sleepTimerRemainingSec in ((mins - 1) * 60 + 1)..(mins * 60)
                                                }
                                                FilterChip(
                                                    selected = active,
                                                    onClick = { BackgroundMediaController.setSleepTimerMinutes(mins) },
                                                    label = { Text(label) },
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        containerColor = Color.White.copy(alpha = 0.08f),
                                                        labelColor = Color.White,
                                                        selectedContainerColor = accentAmbient,
                                                        selectedLabelColor = Color.White
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                                UtilityDrawer.QUEUE -> {
                                    EditableQueuePanel(
                                        queue = state.queue,
                                        currentIndex = state.queueIndex,
                                        accentColor = accentAmbient,
                                        onPlayAt = { idx ->
                                            BackgroundMediaController.playQueue(context, state.queue, idx)
                                        }
                                    )
                                }
                                UtilityDrawer.NONE -> Unit
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UtilityDockChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String? = null
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (active) accentColor.copy(alpha = 0.3f) else Color.White.copy(alpha = 0.09f),
        border = BorderStroke(0.6.dp, if (active) accentColor.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.14f)),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable { onClick() }
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) Color.White else Color.White.copy(alpha = 0.78f),
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = if (active) Color.White else Color.White.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
private fun LivePulsePill(compact: Boolean) {
    val transition = rememberInfiniteTransition(label = "live_pulse")
    val pulse by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "live_pulse_alpha"
    )
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color(0xFFE53935).copy(alpha = if (compact) 0.88f else 0.32f),
        border = if (compact) null else BorderStroke(0.8.dp, Color(0xFFFF6E6A).copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 6.dp else 10.dp, vertical = if (compact) 1.5.dp else 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 5.dp else 7.dp)
                    .alpha(pulse)
                    .clip(CircleShape)
                    .background(if (compact) Color.White else Color(0xFFFF5252))
            )
            Text(
                text = "LIVE",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compact) 9.sp else 11.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White
            )
        }
    }
}

@Composable
private fun EqualizerBarsMini(
    active: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "mini_eq")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mini_eq_phase"
    )
    Canvas(modifier = modifier) {
        val count = 4
        val step = size.width / count
        val bw = step * 0.55f
        for (i in 0 until count) {
            val hFrac = if (active) {
                0.28f + 0.65f * ((sin(phase * 1.6f + i * 1.2f) + 1f) / 2f)
            } else {
                0.35f + (i % 2) * 0.25f
            }
            val h = size.height * hFrac
            drawRoundRect(
                color = color,
                topLeft = Offset(i * step + (step - bw) / 2f, size.height - h),
                size = Size(bw, h),
                cornerRadius = CornerRadius(bw / 2f, bw / 2f)
            )
        }
    }
}
