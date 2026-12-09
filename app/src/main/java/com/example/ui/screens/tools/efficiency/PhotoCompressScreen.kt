package com.example.ui.screens.tools.efficiency

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.provider.OpenableColumns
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
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.util.ExportImageFormat
import com.example.util.ImageExportHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

private data class SourcePhotoMetadata(
    val displayName: String,
    val originalBytes: Long,
    val width: Int,
    val height: Int,
    val privacyTagsFound: List<String>,
    val orientation: Int
)

private data class CompressedPhotoResult(
    val exportBitmap: Bitmap,
    val previewBitmap: Bitmap,
    val outputBytes: Int,
    val width: Int,
    val height: Int
)

private sealed interface CompressAttempt {
    data class Success(val result: CompressedPhotoResult) : CompressAttempt
    data class Error(val message: String) : CompressAttempt
}

private fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kb = bytes / 1024.0
    return if (kb >= 1024.0) {
        String.format(Locale.US, "%.2f MB", kb / 1024.0)
    } else {
        String.format(Locale.US, "%.1f KB", kb)
    }
}

@SuppressLint("ExifInterface")
private suspend fun inspectSourcePhoto(context: Context, uri: Uri): SourcePhotoMetadata? =
    withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            var name = "photo"
            var sizeBytes = 0L
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: "photo"
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) sizeBytes = cursor.getLong(sizeIdx)
                }
            }
            if (sizeBytes <= 0L) {
                resolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                    if (afd.length > 0) sizeBytes = afd.length
                }
            }

            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return@runCatching null

            val privacyTags = mutableListOf<String>()
            var orientation = ExifInterface.ORIENTATION_NORMAL
            resolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                orientation = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
                if (!exif.getAttribute(ExifInterface.TAG_GPS_LATITUDE).isNullOrEmpty() ||
                    !exif.getAttribute(ExifInterface.TAG_GPS_LONGITUDE).isNullOrEmpty()
                ) {
                    privacyTags.add("GPS位置坐标")
                }
                if (!exif.getAttribute(ExifInterface.TAG_MODEL).isNullOrEmpty() ||
                    !exif.getAttribute(ExifInterface.TAG_MAKE).isNullOrEmpty()
                ) {
                    privacyTags.add("相机机型")
                }
                if (!exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL).isNullOrEmpty() ||
                    !exif.getAttribute(ExifInterface.TAG_DATETIME).isNullOrEmpty()
                ) {
                    privacyTags.add("拍摄时间")
                }
            }

            val rotatedSwap = orientation == ExifInterface.ORIENTATION_ROTATE_90 ||
                orientation == ExifInterface.ORIENTATION_ROTATE_270 ||
                orientation == ExifInterface.ORIENTATION_TRANSPOSE ||
                orientation == ExifInterface.ORIENTATION_TRANSVERSE
            val finalW = if (rotatedSwap) boundsOpts.outHeight else boundsOpts.outWidth
            val finalH = if (rotatedSwap) boundsOpts.outWidth else boundsOpts.outHeight

            SourcePhotoMetadata(
                displayName = name,
                originalBytes = sizeBytes,
                width = finalW.coerceAtLeast(1),
                height = finalH.coerceAtLeast(1),
                privacyTagsFound = privacyTags,
                orientation = orientation
            )
        }.getOrNull()
    }

private suspend fun compressSourcePhoto(
    context: Context,
    uri: Uri,
    meta: SourcePhotoMetadata,
    maxEdgePx: Int,
    format: ExportImageFormat,
    quality: Int
): CompressAttempt = withContext(Dispatchers.IO) {
    var decoded: Bitmap? = null
    var oriented: Bitmap? = null
    var scaled: Bitmap? = null
    try {
        val resolver = context.contentResolver
        val rawLongest = max(meta.width, meta.height)
        var inSample = 1
        if (maxEdgePx > 0 && rawLongest > maxEdgePx) {
            while ((rawLongest / (inSample * 2)) >= maxEdgePx) {
                inSample *= 2
            }
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = inSample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        decoded = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return@withContext CompressAttempt.Error("无法解码该图片格式")

        oriented = rotateBitmapIfNeeded(decoded, meta.orientation)
        if (oriented !== decoded) {
            decoded.recycle()
            decoded = null
        }

        val currentOriented = oriented
        scaled = if (maxEdgePx > 0) {
            val curMax = max(currentOriented.width, currentOriented.height)
            if (curMax > maxEdgePx) {
                val scale = maxEdgePx.toFloat() / curMax.toFloat()
                val targetW = (currentOriented.width * scale).roundToInt().coerceAtLeast(1)
                val targetH = (currentOriented.height * scale).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(currentOriented, targetW, targetH, true).also {
                    if (it !== currentOriented) {
                        currentOriented.recycle()
                        oriented = null
                    }
                }
            } else {
                currentOriented
            }
        } else {
            currentOriented
        }

        val exportBmp = scaled
        val baos = ByteArrayOutputStream()
        val ok = exportBmp.compress(format.compressFormat, quality.coerceIn(10, 100), baos)
        if (!ok) {
            exportBmp.recycle()
            return@withContext CompressAttempt.Error("编码当前图片格式失败，请尝试切换格式")
        }

        val maxPreviewPx = 2048
        val exportLongest = max(exportBmp.width, exportBmp.height)
        val previewBmp = if (exportLongest > maxPreviewPx) {
            val pScale = maxPreviewPx.toFloat() / exportLongest.toFloat()
            val pw = (exportBmp.width * pScale).roundToInt().coerceAtLeast(1)
            val ph = (exportBmp.height * pScale).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(exportBmp, pw, ph, true)
        } else {
            exportBmp
        }

        CompressAttempt.Success(
            CompressedPhotoResult(
                exportBitmap = exportBmp,
                previewBitmap = previewBmp,
                outputBytes = baos.size(),
                width = exportBmp.width,
                height = exportBmp.height
            )
        )
    } catch (_: OutOfMemoryError) {
        scaled?.recycle()
        oriented?.recycle()
        decoded?.recycle()
        CompressAttempt.Error("原尺寸分辨率过高导致内存不足，建议选择 2048px 或 1440px")
    } catch (_: Throwable) {
        scaled?.recycle()
        oriented?.recycle()
        decoded?.recycle()
        CompressAttempt.Error("图片处理失败，请更换其他图片重试")
    }
}

private fun rotateBitmapIfNeeded(bitmap: Bitmap, orientation: Int): Bitmap {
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
        else -> return bitmap
    }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhotoCompressScreen(
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var sourceMeta by remember { mutableStateOf<SourcePhotoMetadata?>(null) }
    var compressed by remember { mutableStateOf<CompressedPhotoResult?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isProcessing by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }

    var exportFormat by remember { mutableStateOf(ExportImageFormat.JPEG) }
    var quality by remember { mutableIntStateOf(78) }
    var maxEdgePx by remember { mutableIntStateOf(1440) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            compressed = null
            errorMessage = null
        }
    }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(exportFormat.mimeType)
    ) { destUri ->
        val bmp = compressed?.exportBitmap ?: return@rememberLauncherForActivityResult
        if (destUri != null) {
            scope.launch {
                isExporting = true
                val ok = withContext(Dispatchers.IO) {
                    ImageExportHelper.writeBitmapToUri(context, destUri, bmp, exportFormat, quality)
                }
                isExporting = false
                snackbarHostState.showSnackbar(if (ok) "压缩图片已导出（已清除 EXIF）" else "保存失败")
            }
        }
    }

    LaunchedEffect(selectedUri) {
        val uri = selectedUri ?: return@LaunchedEffect
        isProcessing = true
        errorMessage = null
        val inspected = inspectSourcePhoto(context, uri)
        sourceMeta = inspected
        if (inspected == null) {
            errorMessage = "无法读取该图片信息，请重新选择图片"
            isProcessing = false
        }
    }

    LaunchedEffect(selectedUri, sourceMeta, exportFormat, quality, maxEdgePx) {
        val uri = selectedUri ?: return@LaunchedEffect
        val meta = sourceMeta ?: return@LaunchedEffect
        delay(150L)
        isProcessing = true
        errorMessage = null
        when (val attempt = compressSourcePhoto(context, uri, meta, maxEdgePx, exportFormat, quality)) {
            is CompressAttempt.Success -> compressed = attempt.result
            is CompressAttempt.Error -> {
                compressed = null
                errorMessage = attempt.message
            }
        }
        isProcessing = false
    }

    @Composable
    fun PreviewAndActionCard() {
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
                if (selectedUri == null) {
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
                                tint = AccentCyan,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = "零权限安全选图 · 纯本地压缩并清除 EXIF 隐私",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("photo_compress_pick_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("从相册选择图片")
                            }
                        }
                    }
                } else {
                    val comp = compressed
                    val meta = sourceMeta
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (comp != null) {
                            Image(
                                bitmap = comp.previewBitmap.asImageBitmap(),
                                contentDescription = "压缩预览",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (!isProcessing && errorMessage != null) {
                            Text(
                                text = errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                        if (isProcessing) {
                            CircularProgressIndicator()
                        }
                    }

                    if (errorMessage != null && comp == null && !isProcessing) {
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("重新选择图片")
                        }
                    }

                    if (meta != null && comp != null) {
                        val savedPct = if (meta.originalBytes > 0) {
                            (((meta.originalBytes - comp.outputBytes).toDouble() / meta.originalBytes) * 100)
                                .roundToInt()
                        } else 0

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("原图大小", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = "${formatFileSize(meta.originalBytes)} · ${meta.width}×${meta.height}",
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("处理后 (EXIF 已抹除)", style = MaterialTheme.typography.labelSmall, color = AccentEmerald)
                                Text(
                                    text = "${formatFileSize(comp.outputBytes.toLong())} · ${comp.width}×${comp.height} (${if (savedPct >= 0) "-$savedPct%" else "+${-savedPct}%"})",
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AccentEmerald
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = AccentEmerald.copy(alpha = 0.1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Security,
                                    contentDescription = null,
                                    tint = AccentEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (meta.privacyTagsFound.isEmpty()) {
                                        "导出时仅保留纯净像素，不含 EXIF 隐私信息"
                                    } else {
                                        "检测到 ${meta.privacyTagsFound.joinToString("、")}，导出时将自动彻底清除"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AccentEmerald
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                enabled = !isExporting,
                                onClick = {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.height(46.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("换图")
                            }
                            FilledTonalButton(
                                enabled = !isExporting && !isProcessing,
                                onClick = {
                                    scope.launch {
                                        isExporting = true
                                        val savedUri = withContext(Dispatchers.IO) {
                                            ImageExportHelper.saveBitmapToGalleryOrUri(
                                                context = context,
                                                bitmap = comp.exportBitmap,
                                                displayName = "compressed_${System.currentTimeMillis()}",
                                                format = exportFormat,
                                                quality = quality
                                            )
                                        }
                                        isExporting = false
                                        if (savedUri != null) {
                                            snackbarHostState.showSnackbar("已保存纯净压缩图到相册 Pictures/LightToolbox")
                                        } else {
                                            createDocumentLauncher.launch("compressed_${System.currentTimeMillis()}.${exportFormat.extension}")
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .testTag("photo_compress_save_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("保存")
                            }
                            Button(
                                enabled = !isExporting && !isProcessing,
                                onClick = {
                                    scope.launch {
                                        isExporting = true
                                        val ok = withContext(Dispatchers.IO) {
                                            ImageExportHelper.shareBitmap(
                                                context = context,
                                                bitmap = comp.exportBitmap,
                                                fileName = "share_${System.currentTimeMillis()}",
                                                chooserTitle = "分享去隐私压缩图片",
                                                format = exportFormat,
                                                quality = quality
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
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("分享")
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun SettingsCard() {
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
                Text("导出格式", style = MaterialTheme.typography.titleMedium)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ExportImageFormat.entries.forEachIndexed { idx, fmt ->
                        SegmentedButton(
                            selected = exportFormat == fmt,
                            onClick = { exportFormat = fmt },
                            shape = SegmentedButtonDefaults.itemShape(idx, ExportImageFormat.entries.size)
                        ) {
                            Text(
                                when (fmt) {
                                    ExportImageFormat.JPEG -> "JPEG"
                                    ExportImageFormat.WEBP -> "WEBP"
                                    ExportImageFormat.PNG -> "PNG 无损"
                                }
                            )
                        }
                    }
                }

                if (exportFormat != ExportImageFormat.PNG) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("压缩画质", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "$quality%",
                            fontFamily = JetBrainsMonoFamily,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Slider(
                        value = quality.toFloat(),
                        onValueChange = { quality = it.roundToInt().coerceIn(20, 100) },
                        valueRange = 20f..100f
                    )
                }

                Text("最大边长限制", style = MaterialTheme.typography.titleMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        0 to "原尺寸",
                        2048 to "2048px",
                        1440 to "1440px",
                        1080 to "1080px",
                        720 to "720px"
                    ).forEach { (px, label) ->
                        FilterChip(
                            selected = maxEdgePx == px,
                            onClick = { maxEdgePx = px },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            ToolTopAppBar(
                title = "图片压缩",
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
                            .weight(1.05f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    ) {
                        PreviewAndActionCard()
                    }
                    Column(
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    ) {
                        SettingsCard()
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
                    PreviewAndActionCard()
                    SettingsCard()
                }
            }
        }
    }
}
