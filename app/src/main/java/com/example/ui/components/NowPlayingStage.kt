package com.example.ui.components

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.AudioEffectsController
import com.example.audio.AudioParsers
import com.example.audio.EqPreset
import com.example.audio.LocalArtworkCache
import com.example.audio.LrcLine
import com.example.service.AudioQueueItem
import com.example.service.BackgroundMediaController
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Spinning vinyl record turntable with embedded album art label, concentric grooves,
 * specular sheen, and an animated pivoting tonearm that swings smoothly on play/pause.
 */
@Composable
internal fun VinylArtworkStage(
    bitmap: Bitmap?,
    primaryColor: Color,
    accentColor: Color,
    isPlaying: Boolean,
    isLive: Boolean,
    modifier: Modifier = Modifier
) {
    var rotationDeg by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val deltaSec = (nanos - lastNanos) / 1_000_000_000f
                    rotationDeg = (rotationDeg + deltaSec * 22f) % 360f
                }
                lastNanos = nanos
            }
        }
    }

    val tonearmAngle by animateFloatAsState(
        targetValue = if (isPlaying) 24f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "tonearm_angle"
    )

    val imageBitmap = remember(bitmap) { bitmap?.asImageBitmap() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.12f),
        contentAlignment = Alignment.Center
    ) {
        // Soft ambient glow halo behind vinyl
        Canvas(modifier = Modifier.fillMaxSize()) {
            val discRadius = size.minDimension * 0.44f
            val center = Offset(size.width * 0.46f, size.height * 0.54f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = if (isPlaying) 0.42f else 0.22f),
                        primaryColor.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = discRadius * 1.32f
                ),
                radius = discRadius * 1.32f,
                center = center
            )
        }

        // Rotating Vinyl Disc
        Box(
            modifier = Modifier
                .fillMaxSize(0.86f)
                .padding(end = 22.dp, top = 12.dp)
                .aspectRatio(1f)
                .align(Alignment.Center),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .rotate(rotationDeg)
            ) {
                val r = size.minDimension / 2f
                val c = Offset(size.width / 2f, size.height / 2f)

                // Outer translucent rim
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = r,
                    center = c
                )
                // Main vinyl body
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF1E1E24), Color(0xFF0D0D12), Color(0xFF191920)),
                        center = c,
                        radius = r * 0.96f
                    ),
                    radius = r * 0.96f,
                    center = c
                )
                // Vinyl micro-grooves
                val grooveRatios = listOf(0.91f, 0.85f, 0.79f, 0.73f, 0.67f, 0.61f)
                grooveRatios.forEachIndexed { idx, ratio ->
                    drawCircle(
                        color = Color.White.copy(alpha = if (idx % 2 == 0) 0.055f else 0.025f),
                        radius = r * ratio,
                        center = c,
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
                // Subtle diagonal specular reflection wedges
                drawArc(
                    color = Color.White.copy(alpha = 0.07f),
                    startAngle = -52f,
                    sweepAngle = 32f,
                    useCenter = true,
                    topLeft = Offset(c.x - r * 0.95f, c.y - r * 0.95f),
                    size = Size(r * 1.9f, r * 1.9f)
                )
                drawArc(
                    color = Color.White.copy(alpha = 0.06f),
                    startAngle = 128f,
                    sweepAngle = 32f,
                    useCenter = true,
                    topLeft = Offset(c.x - r * 0.95f, c.y - r * 0.95f),
                    size = Size(r * 1.9f, r * 1.9f)
                )
            }

            // Center album art label (rotates with vinyl)
            Box(
                modifier = Modifier
                    .fillMaxSize(0.56f)
                    .rotate(rotationDeg)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(primaryColor, accentColor))
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (imageBitmap != null) {
                    Image(
                        bitmap = imageBitmap,
                        contentDescription = "专辑封面",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = if (isLive) Icons.Rounded.Radio else Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.92f),
                        modifier = Modifier.size(48.dp)
                    )
                }
                // Inner rim & vinyl spindle hole
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF101015).copy(alpha = 0.9f))
                        .padding(3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.25f))
                    )
                }
            }
        }

        // Animated Tonearm overlay
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pivot = Offset(size.width * 0.84f, size.height * 0.14f)
            val armLength = size.minDimension * 0.44f
            val baseAngleRad = Math.toRadians((110f + tonearmAngle).toDouble())
            val elbow = Offset(
                x = pivot.x + (cos(baseAngleRad) * armLength * 0.62f).toFloat(),
                y = pivot.y + (sin(baseAngleRad) * armLength * 0.62f).toFloat()
            )
            val tipAngleRad = Math.toRadians((132f + tonearmAngle).toDouble())
            val stylus = Offset(
                x = elbow.x + (cos(tipAngleRad) * armLength * 0.36f).toFloat(),
                y = elbow.y + (sin(tipAngleRad) * armLength * 0.36f).toFloat()
            )

            // Pivot base
            drawCircle(color = Color.White.copy(alpha = 0.18f), radius = 15.dp.toPx(), center = pivot)
            drawCircle(color = Color(0xFF282834), radius = 11.dp.toPx(), center = pivot)
            drawCircle(color = Color.White.copy(alpha = 0.65f), radius = 4.5.dp.toPx(), center = pivot)

            // Arm shaft
            drawLine(
                color = Color(0xFFE6E6EE).copy(alpha = 0.9f),
                start = pivot,
                end = elbow,
                strokeWidth = 4.5.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFD0D0DC),
                start = elbow,
                end = stylus,
                strokeWidth = 3.5.dp.toPx(),
                cap = StrokeCap.Round
            )
            // Cartridge head
            drawCircle(color = accentColor, radius = 5.5.dp.toPx(), center = stylus)
            drawCircle(color = Color.White, radius = 2.dp.toPx(), center = stylus)
        }
    }
}

/**
 * Apple Music-style synced lyrics viewer with tap-to-seek and manual `.lrc` file import.
 */
@Composable
internal fun SyncedLyricsView(
    lines: List<LrcLine>,
    positionMs: Long,
    accentColor: Color,
    hasActiveTrack: Boolean,
    onNotice: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val lrcPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = LocalArtworkCache.readTextFromUri(context, uri)
                if (!text.isNullOrBlank()) {
                    val parsed = AudioParsers.parseLrcLyrics(text)
                    if (parsed.isNotEmpty()) {
                        BackgroundMediaController.setLyricsForCurrent(context, text)
                        onNotice("已导入 ${parsed.size} 行同步歌词")
                    } else {
                        onNotice("未识别到有效的时间轴歌词（支持标准 .lrc 格式）")
                    }
                } else {
                    onNotice("无法读取歌词文件")
                }
            }
        }
    }

    val activeIdx = remember(lines, positionMs) {
        AudioParsers.findActiveLyricIndex(lines, positionMs)
    }

    LaunchedEffect(activeIdx) {
        if (activeIdx >= 0 && lines.isNotEmpty()) {
            listState.animateScrollToItem(index = (activeIdx - 2).coerceAtLeast(0))
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(276.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (lines.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lyrics,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = "暂无同步歌词",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = "本地歌曲若同目录存在同名 .lrc 会自动加载，也可手动导入歌词文件",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.68f),
                            textAlign = TextAlign.Center
                        )
                        if (hasActiveTrack) {
                            OutlinedButton(
                                onClick = { lrcPicker.launch(arrayOf("text/*", "application/octet-stream", "*/*")) },
                                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.75f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                modifier = Modifier.testTag("import_lrc_button")
                            ) {
                                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("导入 .lrc 歌词文件")
                            }
                        }
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "点击任意歌词行跳转进度",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.52f)
                )
                TextButton(
                    onClick = { lrcPicker.launch(arrayOf("text/*", "application/octet-stream", "*/*")) },
                    colors = ButtonDefaults.textButtonColors(contentColor = accentColor),
                    modifier = Modifier.testTag("replace_lrc_button")
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("更换歌词", style = MaterialTheme.typography.labelSmall)
                }
            }
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(vertical = 28.dp, horizontal = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(lines) { idx, line ->
                    val isActive = idx == activeIdx
                    val dist = if (activeIdx >= 0) abs(idx - activeIdx) else 1
                    val alpha = when {
                        isActive -> 1f
                        dist == 1 -> 0.58f
                        dist == 2 -> 0.38f
                        else -> 0.24f
                    }
                    Text(
                        text = line.text,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = if (isActive) 20.sp else 16.sp,
                            fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Medium,
                            lineHeight = if (isActive) 28.sp else 24.sp
                        ),
                        color = if (isActive) Color.White else Color.White.copy(alpha = alpha),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { BackgroundMediaController.seekTo(line.timeMs) }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

/**
 * Hardware 5-band Equalizer + BassBoost + Virtualizer studio tuning console.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StudioEqualizerPanel(
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val eqState by AudioEffectsController.state.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 286.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + Master switch
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color.White.copy(alpha = 0.08f),
            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.12f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Equalizer,
                        contentDescription = null,
                        tint = if (eqState.enabled) accentColor else Color.White.copy(alpha = 0.6f)
                    )
                    Column {
                        Text(
                            text = "录音室音效引擎 · ${eqState.preset.label}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = if (eqState.available) {
                                "已连接硬件音频均衡器，即时生效"
                            } else {
                                "播放任意音轨后自动绑定设备音效（已保存偏好）"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.62f)
                        )
                    }
                }
                Switch(
                    checked = eqState.enabled,
                    onCheckedChange = { AudioEffectsController.setEnabled(context, it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = accentColor
                    ),
                    modifier = Modifier.testTag("eq_master_switch")
                )
            }
        }

        // Studio EQ Curve preview
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.05f))
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            val midY = size.height / 2f
            drawLine(
                color = Color.White.copy(alpha = 0.16f),
                start = Offset(0f, midY),
                end = Offset(size.width, midY),
                strokeWidth = 1.dp.toPx()
            )
            val levels = eqState.bandLevels
            if (levels.size >= 2) {
                val stepX = size.width / (levels.size - 1)
                val path = Path()
                levels.forEachIndexed { i, v ->
                    val x = i * stepX
                    val y = midY - (v.coerceIn(-1f, 1f) * midY * 0.85f)
                    if (i == 0) path.moveTo(x, y) else {
                        val prevX = (i - 1) * stepX
                        val prevY = midY - (levels[i - 1].coerceIn(-1f, 1f) * midY * 0.85f)
                        val cx = (prevX + x) / 2f
                        path.cubicTo(cx, prevY, cx, y, x, y)
                    }
                }
                drawPath(
                    path = path,
                    color = if (eqState.enabled) accentColor else Color.White.copy(alpha = 0.35f),
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )
                levels.forEachIndexed { i, v ->
                    val x = i * stepX
                    val y = midY - (v.coerceIn(-1f, 1f) * midY * 0.85f)
                    drawCircle(
                        color = if (eqState.enabled) Color.White else Color.White.copy(alpha = 0.45f),
                        radius = 3.5.dp.toPx(),
                        center = Offset(x, y)
                    )
                }
            }
        }

        // Preset chips
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            EqPreset.selectablePresets.forEach { preset ->
                val selected = eqState.preset == preset && eqState.enabled
                FilterChip(
                    selected = selected,
                    onClick = { AudioEffectsController.applyPreset(context, preset) },
                    label = {
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = Color.White.copy(alpha = 0.08f),
                        labelColor = Color.White.copy(alpha = 0.82f),
                        selectedContainerColor = accentColor.copy(alpha = 0.88f),
                        selectedLabelColor = Color.White
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = Color.White.copy(alpha = 0.16f),
                        selectedBorderColor = Color.Transparent
                    )
                )
            }
        }

        // Frequency band sliders
        eqState.bandLevels.forEachIndexed { idx, value ->
            val label = eqState.bandLabels.getOrElse(idx) { "${idx + 1}" }
            val dbDisplay = ((value * 12f).roundToInt()).let { if (it > 0) "+${it}dB" else "${it}dB" }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.72f),
                    modifier = Modifier.width(48.dp)
                )
                Slider(
                    value = value,
                    onValueChange = { AudioEffectsController.setBandLevel(context, idx, it) },
                    valueRange = -1f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = accentColor,
                        inactiveTrackColor = Color.White.copy(alpha = 0.18f)
                    ),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = dbDisplay,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.82f),
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(42.dp)
                )
            }
        }

        // Bass Boost & Virtualizer
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.White.copy(alpha = 0.06f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                EffectStrengthRow(
                    title = "低音增强",
                    value = eqState.bassBoost,
                    accentColor = accentColor,
                    onChange = { AudioEffectsController.setBassBoost(context, it) }
                )
                EffectStrengthRow(
                    title = "环绕声场",
                    value = eqState.virtualizer,
                    accentColor = accentColor,
                    onChange = { AudioEffectsController.setVirtualizer(context, it) }
                )
            }
        }
    }
}

@Composable
private fun EffectStrengthRow(
    title: String,
    value: Float,
    accentColor: Color,
    onChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.SurroundSound,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.86f),
            modifier = Modifier.width(58.dp)
        )
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = accentColor,
                inactiveTrackColor = Color.White.copy(alpha = 0.18f)
            ),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "${(value * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.78f),
            textAlign = TextAlign.End,
            modifier = Modifier.width(38.dp)
        )
    }
}

/**
 * Editable queue panel with tap-to-play, move up/down reordering, and track removal.
 */
@Composable
internal fun EditableQueuePanel(
    queue: List<AudioQueueItem>,
    currentIndex: Int,
    accentColor: Color,
    onPlayAt: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "播放队列 (${queue.size})",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = Color.White
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 220.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            itemsIndexed(queue, key = { idx, it -> "${it.id}_$idx" }) { idx, item ->
                val isCurrent = idx == currentIndex
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isCurrent) {
                        accentColor.copy(alpha = 0.28f)
                    } else {
                        Color.White.copy(alpha = 0.07f)
                    },
                    border = if (isCurrent) BorderStroke(0.8.dp, accentColor.copy(alpha = 0.65f)) else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onPlayAt(idx) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isCurrent) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        } else {
                            Text(
                                text = "${idx + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.45f),
                                modifier = Modifier.width(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.6f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (idx > 0) {
                            IconButton(
                                onClick = { BackgroundMediaController.moveInQueue(idx, idx - 1) }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowUpward,
                                    contentDescription = "上移",
                                    tint = Color.White.copy(alpha = 0.72f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (idx < queue.lastIndex) {
                            IconButton(
                                onClick = { BackgroundMediaController.moveInQueue(idx, idx + 1) }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDownward,
                                    contentDescription = "下移",
                                    tint = Color.White.copy(alpha = 0.72f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (queue.size > 1) {
                            IconButton(
                                onClick = { BackgroundMediaController.removeFromQueue(idx) }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "移出队列",
                                    tint = Color.White.copy(alpha = 0.6f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
