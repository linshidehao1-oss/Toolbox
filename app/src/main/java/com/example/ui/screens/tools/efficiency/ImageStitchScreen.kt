package com.example.ui.screens.tools.efficiency

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.AccentSky
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.util.ExportImageFormat
import com.example.util.ImageExportHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImageStitchScreen(
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val selectedUris = remember { mutableStateListOf<Uri>() }
    val thumbnailCache = remember { mutableStateMapOf<Uri, ImageBitmap>() }
    var selectedLayout by remember { mutableStateOf(StitchLayout.VERTICAL) }
    var bgColor by remember { mutableStateOf(StitchBgColor.WHITE) }
    var spacingDp by remember { mutableIntStateOf(10) }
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
                snackbarHostState.showSnackbar(if (ok) "拼接图片已保存" else "保存失败")
            }
        }
    }

    LaunchedEffect(selectedUris.toList(), selectedLayout, bgColor, spacingDp) {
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
                layout = selectedLayout,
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
    fun EmptyPickerCard() {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.8f)),
            shadowElevation = 1.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 44.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = null,
                        tint = AccentSky,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = "一次可选 2～9 张图片，支持长拼图、宽拼图与多种常用宫格",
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
        }
    }

    @Composable
    fun LayoutAndOrderCard() {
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("1. 选择拼接布局", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = if (selectedLayout.isStrip) {
                                "自适应全图"
                            } else {
                                "最多 ${selectedLayout.maxSlots} 张"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StitchLayout.entries.forEach { layout ->
                            val isSelected = selectedLayout == layout
                            LayoutOptionChip(
                                layout = layout,
                                selected = isSelected,
                                onClick = { selectedLayout = layout }
                            )
                        }
                    }

                    if (!selectedLayout.isStrip && selectedUris.size > selectedLayout.maxSlots) {
                        Text(
                            text = "当前「${selectedLayout.label}」布局展示前 ${selectedLayout.maxSlots} 张，长按下方缩略图可拖动调序",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DragIndicator,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "图片顺序 (${selectedUris.size}/9 · 长按拖动)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { selectedUris.clear() },
                                modifier = Modifier.height(38.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("清空", style = MaterialTheme.typography.labelMedium)
                            }
                            if (selectedUris.size < 9) {
                                FilledTonalButton(
                                    onClick = {
                                        multiPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier.height(38.dp),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("加图", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }

                    DraggableThumbnailGrid(
                        uris = selectedUris,
                        maxActiveSlots = selectedLayout.maxSlots,
                        thumbnailCache = thumbnailCache,
                        onSwap = { fromIdx, toIdx ->
                            if (fromIdx in selectedUris.indices && toIdx in selectedUris.indices && fromIdx != toIdx) {
                                val moved = selectedUris.removeAt(fromIdx)
                                selectedUris.add(toIdx, moved)
                                if (hapticEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        },
                        onDragStartHaptic = {
                            if (hapticEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                        },
                        onRemove = { idx ->
                            if (idx in selectedUris.indices) {
                                selectedUris.removeAt(idx)
                            }
                        }
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("统一间距", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text("${spacingDp}px", fontFamily = JetBrainsMonoFamily, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = spacingDp.toFloat(),
                        onValueChange = { spacingDp = it.roundToInt().coerceIn(0, 36) },
                        valueRange = 0f..36f
                    )

                    Text("背景颜色", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StitchBgColor.entries.forEach { bg ->
                            FilterChip(
                                selected = bgColor == bg,
                                onClick = { bgColor = bg },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(Color(bg.argb))
                                            .border(
                                                width = 1.dp,
                                                color = MaterialTheme.colorScheme.outline,
                                                shape = CircleShape
                                            )
                                    )
                                },
                                label = { Text(bg.label) }
                            )
                        }
                    }
                }
            }
        }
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("2. 拼接效果预览", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = selectedLayout.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                val out = stitchOutput
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 220.dp, max = 330.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (out != null) {
                        Image(
                            bitmap = out.previewBitmap.asImageBitmap(),
                            contentDescription = "拼接效果预览",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 220.dp, max = 330.dp)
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
                        text = "已拼 ${out.usedCount} 张 · ${out.width} × ${out.height} px",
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
                                        snackbarHostState.showSnackbar("图片已保存到相册 Pictures/LightToolbox")
                                    } else {
                                        createDocumentLauncher.launch("stitch_${System.currentTimeMillis()}.jpg")
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("stitch_save_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("保存图片")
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
                                            chooserTitle = "分享拼图",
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
                                .height(48.dp),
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
            if (selectedUris.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 580.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    EmptyPickerCard()
                }
            } else if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 980.dp)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1.05f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    ) {
                        LayoutAndOrderCard()
                    }
                    Column(
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    ) {
                        PreviewAndActionsCard()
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
                    LayoutAndOrderCard()
                    PreviewAndActionsCard()
                }
            }
        }
    }
}

@Composable
private fun LayoutOptionChip(
    layout: StitchLayout,
    selected: Boolean,
    onClick: () -> Unit
) {
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    }
    val cellFill = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.36f)
    }

    Surface(
        onClick = onClick,
        modifier = Modifier
            .width(68.dp)
            .height(74.dp)
            .testTag("stitch_layout_${layout.name.lowercase()}"),
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(if (selected) 1.5.dp else 0.8.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Canvas(modifier = Modifier.size(30.dp)) {
                val gap = if (layout.isStrip) 2.5f else 3f
                val cols = layout.cols
                val rows = layout.rows
                val unitW = (size.width - gap * (cols + 1)) / cols
                val unitH = (size.height - gap * (rows + 1)) / rows
                layout.cells.forEach { cell ->
                    val left = gap + cell.col * (unitW + gap)
                    val top = gap + cell.row * (unitH + gap)
                    val w = cell.colSpan * unitW + (cell.colSpan - 1) * gap
                    val h = cell.rowSpan * unitH + (cell.rowSpan - 1) * gap
                    drawRoundRect(
                        color = cellFill,
                        topLeft = Offset(left, top),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                }
            }
            Text(
                text = layout.label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = contentColorFor(containerColor),
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DraggableThumbnailGrid(
    uris: List<Uri>,
    maxActiveSlots: Int,
    thumbnailCache: MutableMap<Uri, ImageBitmap>,
    onSwap: (Int, Int) -> Unit,
    onDragStartHaptic: () -> Unit,
    onRemove: (Int) -> Unit
) {
    val context = LocalContext.current
    val currentUris by rememberUpdatedState(uris.toList())
    val currentOnSwap by rememberUpdatedState(onSwap)
    val currentOnDragStartHaptic by rememberUpdatedState(onDragStartHaptic)
    val layoutState = remember {
        object {
            var container: LayoutCoordinates? = null
            val children = mutableMapOf<Int, LayoutCoordinates>()
        }
    }
    var draggedIndex by remember { mutableStateOf<Int?>(null) }
    var dragOriginCenter by remember { mutableStateOf(Offset.Zero) }
    var dragStartPointer by remember { mutableStateOf(Offset.Zero) }
    var dragCurrentPointer by remember { mutableStateOf(Offset.Zero) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }

    fun slotRect(index: Int): Rect? {
        val parent = layoutState.container ?: return null
        val child = layoutState.children[index] ?: return null
        if (!parent.isAttached || !child.isAttached) return null
        return parent.localBoundingBoxOf(child, clipBounds = false)
    }

    LaunchedEffect(uris.size) {
        layoutState.children.keys.removeAll { it >= uris.size }
        if (draggedIndex != null && (draggedIndex ?: -1) >= uris.size) {
            draggedIndex = null
            dragOffset = Offset.Zero
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("stitch_thumbnail_grid")
            .onGloballyPositioned { layoutState.container = it }
            .pointerInput(uris.size) {
                val gapPadPx = 6.dp.toPx()
                detectDragGesturesAfterLongPress(
                    onDragStart = { startOffset ->
                        val activeSize = currentUris.size
                        val hit = (0 until activeSize).firstNotNullOfOrNull { index ->
                            val rect = slotRect(index)
                            if (rect != null && rect.inflate(gapPadPx).contains(startOffset)) {
                                index to rect
                            } else {
                                null
                            }
                        } ?: return@detectDragGesturesAfterLongPress
                        draggedIndex = hit.first
                        dragOriginCenter = hit.second.center
                        dragStartPointer = startOffset
                        dragCurrentPointer = startOffset
                        dragOffset = Offset.Zero
                        currentOnDragStartHaptic()
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val fromIdx = draggedIndex ?: return@detectDragGesturesAfterLongPress
                        val activeSize = currentUris.size
                        dragCurrentPointer += dragAmount
                        dragOffset = dragCurrentPointer - dragStartPointer
                        val visualCenter = dragOriginCenter + dragOffset

                        val targetIdx = (0 until activeSize).firstOrNull { index ->
                            if (index == fromIdx) return@firstOrNull false
                            val inflated = slotRect(index)?.inflate(gapPadPx) ?: return@firstOrNull false
                            inflated.contains(visualCenter) || inflated.contains(dragCurrentPointer)
                        }
                        if (targetIdx != null) {
                            currentOnSwap(fromIdx, targetIdx)
                            val nextOrigin = slotRect(targetIdx)?.center ?: dragCurrentPointer
                            draggedIndex = targetIdx
                            dragOriginCenter = nextOrigin
                            val preservedOffset = visualCenter - nextOrigin
                            dragStartPointer = dragCurrentPointer - preservedOffset
                            dragOffset = preservedOffset
                        }
                    },
                    onDragEnd = {
                        draggedIndex = null
                        dragOffset = Offset.Zero
                    },
                    onDragCancel = {
                        draggedIndex = null
                        dragOffset = Offset.Zero
                    }
                )
            }
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            uris.forEachIndexed { idx, uri ->
                val isDragging = draggedIndex == idx
                val isOverflow = idx >= maxActiveSlots
                val bmp = thumbnailCache[uri]
                LaunchedEffect(uri) {
                    if (thumbnailCache[uri] == null) {
                        val decoded = decodeThumbnailBitmap(context, uri)?.asImageBitmap()
                        if (decoded != null) {
                            thumbnailCache[uri] = decoded
                        }
                    }
                }

                // Outer stationary slot records clean layout bounds unaffected by graphicsLayer translation
                Box(
                    modifier = Modifier
                        .size(82.dp)
                        .zIndex(if (isDragging) 10f else 0f)
                        .onGloballyPositioned { coords ->
                            layoutState.children[idx] = coords
                        }
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                if (isDragging) {
                                    translationX = dragOffset.x
                                    translationY = dragOffset.y
                                    scaleX = 1.07f
                                    scaleY = 1.07f
                                }
                                alpha = if (isOverflow && !isDragging) 0.45f else 1f
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            width = if (isDragging) 2.dp else 0.8.dp,
                            color = if (isDragging) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                        ),
                        shadowElevation = if (isDragging) 8.dp else 0.dp
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = "第 ${idx + 1} 张图片",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(5.dp),
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.65f)
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(48.dp)
                                    .clickable { onRemove(idx) },
                                contentAlignment = Alignment.TopEnd
                            ) {
                                Surface(
                                    modifier = Modifier.padding(4.dp).size(22.dp),
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.68f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "移除第 ${idx + 1} 张图片",
                                        tint = Color.White,
                                        modifier = Modifier.padding(3.dp)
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
