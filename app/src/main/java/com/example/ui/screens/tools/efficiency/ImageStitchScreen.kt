package com.example.ui.screens.tools.efficiency

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.AccentSky
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.util.ExportImageFormat
import com.example.util.ImageExportHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

private enum class StitchDirection(val label: String) {
    VERTICAL("纵向长图"),
    HORIZONTAL("横向拼图")
}

private enum class StitchBgColor(val label: String, val argb: Int) {
    WHITE("纯白", android.graphics.Color.WHITE),
    SOFT_GRAY("浅灰", 0xFFF1F5F9.toInt()),
    BLACK("纯黑", 0xFF11141C.toInt())
}

private data class StitchOutput(
    val exportBitmap: Bitmap,
    val previewBitmap: Bitmap,
    val width: Int,
    val height: Int
)

private sealed interface StitchBuildResult {
    data class Success(val output: StitchOutput) : StitchBuildResult
    data class Error(val message: String) : StitchBuildResult
}

@SuppressLint("ExifInterface")
private suspend fun decodeScaledOriented(
    context: Context,
    uri: Uri,
    targetCrossAxisPx: Int,
    vertical: Boolean
): Bitmap? = withContext(Dispatchers.IO) {
    var decoded: Bitmap? = null
    var oriented: Bitmap? = null
    try {
        val resolver = context.contentResolver
        var orientation = ExifInterface.ORIENTATION_NORMAL
        resolver.openInputStream(uri)?.use { stream ->
            orientation = ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

        val maxDim = max(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
        var sample = 1
        while ((maxDim / (sample * 2)) >= targetCrossAxisPx) {
            sample *= 2
        }
        decoded = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(
                stream,
                null,
                BitmapFactory.Options().apply { inSampleSize = sample }
            )
        } ?: return@withContext null

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.preScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.preScale(-1f, 1f)
            }
        }
        val baseDecoded = decoded
        oriented = if (!matrix.isIdentity) {
            Bitmap.createBitmap(baseDecoded, 0, 0, baseDecoded.width, baseDecoded.height, matrix, true).also {
                if (it !== baseDecoded) {
                    baseDecoded.recycle()
                    decoded = null
                }
            }
        } else {
            baseDecoded
        }

        val currentOriented = oriented
        val scaled = if (vertical) {
            val w = targetCrossAxisPx
            val h = ((currentOriented.height.toFloat() / currentOriented.width.coerceAtLeast(1)) * w).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(currentOriented, w, h, true)
        } else {
            val h = targetCrossAxisPx
            val w = ((currentOriented.width.toFloat() / currentOriented.height.coerceAtLeast(1)) * h).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(currentOriented, w, h, true)
        }
        if (scaled !== currentOriented) {
            currentOriented.recycle()
            oriented = null
        }
        scaled
    } catch (_: Throwable) {
        oriented?.recycle()
        decoded?.recycle()
        null
    }
}

private suspend fun buildStitchedBitmap(
    context: Context,
    uris: List<Uri>,
    direction: StitchDirection,
    spacingPx: Int,
    bgColorArgb: Int
): StitchBuildResult = withContext(Dispatchers.IO) {
    if (uris.isEmpty()) return@withContext StitchBuildResult.Error("未选择图片")
    val vertical = direction == StitchDirection.VERTICAL
    val crossAxisPx = 1080
    val tiles = mutableListOf<Bitmap>()
    var output: Bitmap? = null
    try {
        for (uri in uris) {
            val tile = decodeScaledOriented(context, uri, crossAxisPx, vertical)
            if (tile != null) {
                tiles.add(tile)
            }
        }
        if (tiles.isEmpty()) {
            return@withContext StitchBuildResult.Error("所选图片无法解码，请更换图片后重试")
        }

        val totalSpacing = spacingPx * (tiles.size + 1)
        val maxOutputPx = 14_000
        val outW = if (vertical) {
            crossAxisPx + spacingPx * 2
        } else {
            (tiles.sumOf { it.width } + totalSpacing).coerceAtMost(maxOutputPx)
        }
        val outH = if (vertical) {
            (tiles.sumOf { it.height } + totalSpacing).coerceAtMost(maxOutputPx)
        } else {
            crossAxisPx + spacingPx * 2
        }

        output = createBitmap(outW.coerceAtLeast(1), outH.coerceAtLeast(1))
        val canvas = Canvas(output)
        canvas.drawColor(bgColorArgb)
        var cursor = spacingPx.toFloat()
        for (tile in tiles) {
            if (vertical) {
                if (cursor < outH) {
                    canvas.drawBitmap(tile, spacingPx.toFloat(), cursor, null)
                }
                cursor += tile.height + spacingPx
            } else {
                if (cursor < outW) {
                    canvas.drawBitmap(tile, cursor, spacingPx.toFloat(), null)
                }
                cursor += tile.width + spacingPx
            }
        }
        tiles.forEach { it.recycle() }
        tiles.clear()

        val maxPreviewPx = 2048
        val longEdge = max(output.width, output.height)
        val preview = if (longEdge > maxPreviewPx) {
            val scale = maxPreviewPx.toFloat() / longEdge.toFloat()
            val pw = (output.width * scale).roundToInt().coerceAtLeast(1)
            val ph = (output.height * scale).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(output, pw, ph, true)
        } else {
            output
        }

        StitchBuildResult.Success(
            StitchOutput(
                exportBitmap = output,
                previewBitmap = preview,
                width = output.width,
                height = output.height
            )
        )
    } catch (_: OutOfMemoryError) {
        tiles.forEach { it.recycle() }
        output?.recycle()
        StitchBuildResult.Error("图片总尺寸过大导致内存不足，请减少图片数量或间距后重试")
    } catch (_: Throwable) {
        tiles.forEach { it.recycle() }
        output?.recycle()
        StitchBuildResult.Error("拼接失败，请检查所选图片格式是否受支持")
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImageStitchScreen(
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val selectedUris = remember { mutableStateListOf<Uri>() }
    var direction by remember { mutableStateOf(StitchDirection.VERTICAL) }
    var bgColor by remember { mutableStateOf(StitchBgColor.WHITE) }
    var spacingDp by remember { mutableIntStateOf(12) }
    var stitchOutput by remember { mutableStateOf<StitchOutput?>(null) }
    var stitchError by remember { mutableStateOf<String?>(null) }
    var isRendering by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }

    val multiPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(9)
    ) { uris ->
        if (uris.isNotEmpty()) {
            uris.forEach { uri ->
                if (selectedUris.size < 9 && uri !in selectedUris) {
                    selectedUris.add(uri)
                }
            }
        }
    }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/jpeg")
    ) { destUri ->
        val bmp = stitchOutput?.exportBitmap ?: return@rememberLauncherForActivityResult
        if (destUri != null) {
            scope.launch {
                isExporting = true
                val ok = withContext(Dispatchers.IO) {
                    ImageExportHelper.writeBitmapToUri(context, destUri, bmp, ExportImageFormat.JPEG, 92)
                }
                isExporting = false
                snackbarHostState.showSnackbar(if (ok) "拼接长图已保存" else "保存失败")
            }
        }
    }

    LaunchedEffect(selectedUris.toList(), direction, bgColor, spacingDp) {
        if (selectedUris.isEmpty()) {
            stitchOutput = null
            stitchError = null
            return@LaunchedEffect
        }
        isRendering = true
        stitchError = null
        when (
            val result = buildStitchedBitmap(
                context = context,
                uris = selectedUris.toList(),
                direction = direction,
                spacingPx = spacingDp * 2,
                bgColorArgb = bgColor.argb
            )
        ) {
            is StitchBuildResult.Success -> stitchOutput = result.output
            is StitchBuildResult.Error -> {
                stitchOutput = null
                stitchError = result.message
            }
        }
        isRendering = false
    }

    @Composable
    fun PreviewAndActionsCard() {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.8f)),
            shadowElevation = 1.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (selectedUris.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = null,
                                tint = AccentSky,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = "一次可选 2～9 张图片，纯本地纵向或横向无损拼接",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = {
                                    multiPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("stitch_pick_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("从相册选择图片")
                            }
                        }
                    }
                } else {
                    val out = stitchOutput
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp)
                            .clip(RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (out != null) {
                            Image(
                                bitmap = out.previewBitmap.asImageBitmap(),
                                contentDescription = "拼接效果预览",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (!isRendering && stitchError != null) {
                            Text(
                                text = stitchError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                        if (isRendering) {
                            CircularProgressIndicator()
                        }
                    }

                    if (out != null) {
                        Text(
                            text = "已拼 ${selectedUris.size} 张 · 输出尺寸 ${out.width} × ${out.height} px",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                enabled = !isExporting && !isRendering,
                                onClick = {
                                    scope.launch {
                                        isExporting = true
                                        val saved = withContext(Dispatchers.IO) {
                                            ImageExportHelper.saveBitmapToGalleryOrUri(
                                                context = context,
                                                bitmap = out.exportBitmap,
                                                displayName = "stitch_${System.currentTimeMillis()}",
                                                format = ExportImageFormat.JPEG,
                                                quality = 92
                                            )
                                        }
                                        isExporting = false
                                        if (saved != null) {
                                            snackbarHostState.showSnackbar("长图已保存到相册 Pictures/LightToolbox")
                                        } else {
                                            createDocumentLauncher.launch("stitch_${System.currentTimeMillis()}.jpg")
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .testTag("stitch_save_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("保存长图")
                            }
                            Button(
                                enabled = !isExporting && !isRendering,
                                onClick = {
                                    scope.launch {
                                        isExporting = true
                                        val ok = withContext(Dispatchers.IO) {
                                            ImageExportHelper.shareBitmap(
                                                context = context,
                                                bitmap = out.exportBitmap,
                                                fileName = "stitch_${System.currentTimeMillis()}",
                                                chooserTitle = "分享拼接长图",
                                                format = ExportImageFormat.JPEG,
                                                quality = 92
                                            )
                                        }
                                        isExporting = false
                                        if (!ok) {
                                            snackbarHostState.showSnackbar("分享失败，未能启动系统分享")
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("直接分享")
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun SettingsAndOrderCard() {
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
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    StitchDirection.entries.forEachIndexed { idx, dir ->
                        SegmentedButton(
                            selected = direction == dir,
                            onClick = { direction = dir },
                            shape = SegmentedButtonDefaults.itemShape(idx, StitchDirection.entries.size)
                        ) {
                            Text(dir.label)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("拼图边框间距", style = MaterialTheme.typography.titleMedium)
                    Text("${spacingDp}px", fontFamily = JetBrainsMonoFamily, color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = spacingDp.toFloat(),
                    onValueChange = { spacingDp = it.roundToInt().coerceIn(0, 36) },
                    valueRange = 0f..36f
                )

                Text("背景底色", style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StitchBgColor.entries.forEach { bg ->
                        FilterChip(
                            selected = bgColor == bg,
                            onClick = { bgColor = bg },
                            label = { Text(bg.label) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("已选顺序 (${selectedUris.size}/9)", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (selectedUris.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { selectedUris.clear() },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("清空")
                            }
                        }
                        if (selectedUris.size < 9) {
                            FilledTonalButton(
                                onClick = {
                                    multiPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("继续加图")
                            }
                        }
                    }
                }

                selectedUris.forEachIndexed { idx, _ ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("第 ${idx + 1} 张图片", style = MaterialTheme.typography.bodyMedium)
                            Row {
                                IconButton(
                                    onClick = {
                                        if (idx > 0) {
                                            val cur = selectedUris.removeAt(idx)
                                            selectedUris.add(idx - 1, cur)
                                        }
                                    },
                                    enabled = idx > 0
                                ) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "上移")
                                }
                                IconButton(
                                    onClick = {
                                        if (idx < selectedUris.lastIndex) {
                                            val cur = selectedUris.removeAt(idx)
                                            selectedUris.add(idx + 1, cur)
                                        }
                                    },
                                    enabled = idx < selectedUris.lastIndex
                                ) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "下移")
                                }
                                IconButton(onClick = { selectedUris.removeAt(idx) }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "移除")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            ToolTopAppBar(
                title = "长图拼接",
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
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    ) {
                        PreviewAndActionsCard()
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    ) {
                        SettingsAndOrderCard()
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
                    PreviewAndActionsCard()
                    SettingsAndOrderCard()
                }
            }
        }
    }
}
