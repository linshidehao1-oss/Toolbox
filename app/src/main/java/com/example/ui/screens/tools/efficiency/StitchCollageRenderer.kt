package com.example.ui.screens.tools.efficiency

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.media.ExifInterface
import android.net.Uri
import androidx.core.graphics.createBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

internal data class CollageCellSpec(
    val col: Int,
    val row: Int,
    val colSpan: Int = 1,
    val rowSpan: Int = 1
)

internal enum class StitchLayout(
    val label: String,
    val isStrip: Boolean,
    val verticalStrip: Boolean,
    val cols: Int,
    val rows: Int,
    val canvasWidth: Int,
    val canvasHeight: Int,
    val cells: List<CollageCellSpec>
) {
    VERTICAL(
        label = "长拼图",
        isStrip = true,
        verticalStrip = true,
        cols = 1,
        rows = 3,
        canvasWidth = 1080,
        canvasHeight = 1620,
        cells = listOf(CollageCellSpec(0, 0), CollageCellSpec(0, 1), CollageCellSpec(0, 2))
    ),
    HORIZONTAL(
        label = "宽拼图",
        isStrip = true,
        verticalStrip = false,
        cols = 3,
        rows = 1,
        canvasWidth = 1620,
        canvasHeight = 1080,
        cells = listOf(CollageCellSpec(0, 0), CollageCellSpec(1, 0), CollageCellSpec(2, 0))
    ),
    GRID_2X2(
        label = "2×2",
        isStrip = false,
        verticalStrip = false,
        cols = 2,
        rows = 2,
        canvasWidth = 1440,
        canvasHeight = 1440,
        cells = listOf(
            CollageCellSpec(0, 0), CollageCellSpec(1, 0),
            CollageCellSpec(0, 1), CollageCellSpec(1, 1)
        )
    ),
    GRID_3X1(
        label = "3×1",
        isStrip = false,
        verticalStrip = false,
        cols = 3,
        rows = 1,
        canvasWidth = 1620,
        canvasHeight = 1080,
        cells = listOf(CollageCellSpec(0, 0), CollageCellSpec(1, 0), CollageCellSpec(2, 0))
    ),
    GRID_1X3(
        label = "1×3",
        isStrip = false,
        verticalStrip = false,
        cols = 1,
        rows = 3,
        canvasWidth = 1080,
        canvasHeight = 1620,
        cells = listOf(CollageCellSpec(0, 0), CollageCellSpec(0, 1), CollageCellSpec(0, 2))
    ),
    LEFT_1_RIGHT_2(
        label = "左1右2",
        isStrip = false,
        verticalStrip = false,
        cols = 2,
        rows = 2,
        canvasWidth = 1440,
        canvasHeight = 1200,
        cells = listOf(
            CollageCellSpec(col = 0, row = 0, colSpan = 1, rowSpan = 2),
            CollageCellSpec(col = 1, row = 0, colSpan = 1, rowSpan = 1),
            CollageCellSpec(col = 1, row = 1, colSpan = 1, rowSpan = 1)
        )
    ),
    TOP_1_BOTTOM_2(
        label = "上1下2",
        isStrip = false,
        verticalStrip = false,
        cols = 2,
        rows = 2,
        canvasWidth = 1200,
        canvasHeight = 1440,
        cells = listOf(
            CollageCellSpec(col = 0, row = 0, colSpan = 2, rowSpan = 1),
            CollageCellSpec(col = 0, row = 1, colSpan = 1, rowSpan = 1),
            CollageCellSpec(col = 1, row = 1, colSpan = 1, rowSpan = 1)
        )
    ),
    GRID_2X3(
        label = "2×3",
        isStrip = false,
        verticalStrip = false,
        cols = 2,
        rows = 3,
        canvasWidth = 1200,
        canvasHeight = 1600,
        cells = listOf(
            CollageCellSpec(0, 0), CollageCellSpec(1, 0),
            CollageCellSpec(0, 1), CollageCellSpec(1, 1),
            CollageCellSpec(0, 2), CollageCellSpec(1, 2)
        )
    ),
    GRID_3X2(
        label = "3×2",
        isStrip = false,
        verticalStrip = false,
        cols = 3,
        rows = 2,
        canvasWidth = 1600,
        canvasHeight = 1200,
        cells = listOf(
            CollageCellSpec(0, 0), CollageCellSpec(1, 0), CollageCellSpec(2, 0),
            CollageCellSpec(0, 1), CollageCellSpec(1, 1), CollageCellSpec(2, 1)
        )
    ),
    GRID_3X3(
        label = "3×3",
        isStrip = false,
        verticalStrip = false,
        cols = 3,
        rows = 3,
        canvasWidth = 1440,
        canvasHeight = 1440,
        cells = listOf(
            CollageCellSpec(0, 0), CollageCellSpec(1, 0), CollageCellSpec(2, 0),
            CollageCellSpec(0, 1), CollageCellSpec(1, 1), CollageCellSpec(2, 1),
            CollageCellSpec(0, 2), CollageCellSpec(1, 2), CollageCellSpec(2, 2)
        )
    );

    val maxSlots: Int get() = if (isStrip) 9 else cells.size
}

internal enum class StitchBgColor(val label: String, val argb: Int) {
    WHITE("纯白", android.graphics.Color.WHITE),
    SOFT_GRAY("浅灰", 0xFFF1F5F9.toInt()),
    WARM_CREAM("米白", 0xFFFAF6EE.toInt()),
    BLACK("纯黑", 0xFF11141C.toInt())
}

internal data class StitchOutput(
    val exportBitmap: Bitmap,
    val previewBitmap: Bitmap,
    val width: Int,
    val height: Int,
    val usedCount: Int
)

internal sealed interface StitchBuildResult {
    data class Success(val output: StitchOutput) : StitchBuildResult
    data class Error(val message: String) : StitchBuildResult
}

@SuppressLint("ExifInterface")
private fun decodeOrientedSampled(
    context: Context,
    uri: Uri,
    targetLongEdgePx: Int
): Bitmap? {
    var decoded: Bitmap? = null
    return try {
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
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val maxDim = max(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
        var sample = 1
        while ((maxDim / (sample * 2)) >= targetLongEdgePx) {
            sample *= 2
        }
        decoded = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(
                stream,
                null,
                BitmapFactory.Options().apply { inSampleSize = sample }
            )
        } ?: return null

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
        val base = decoded
        if (!matrix.isIdentity) {
            Bitmap.createBitmap(base, 0, 0, base.width, base.height, matrix, true).also {
                if (it !== base) {
                    base.recycle()
                    decoded = null
                }
            }
        } else {
            base
        }
    } catch (_: Throwable) {
        decoded?.recycle()
        null
    }
}

internal suspend fun decodeThumbnailBitmap(
    context: Context,
    uri: Uri,
    targetSizePx: Int = 220
): Bitmap? = withContext(Dispatchers.IO) {
    decodeOrientedSampled(context, uri, targetSizePx)
}

private suspend fun decodeScaledForStrip(
    context: Context,
    uri: Uri,
    targetCrossAxisPx: Int,
    vertical: Boolean
): Bitmap? = withContext(Dispatchers.IO) {
    val oriented = decodeOrientedSampled(context, uri, targetCrossAxisPx * 2) ?: return@withContext null
    return@withContext try {
        val scaled = if (vertical) {
            val w = targetCrossAxisPx
            val h = ((oriented.height.toFloat() / oriented.width.coerceAtLeast(1)) * w).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(oriented, w, h, true)
        } else {
            val h = targetCrossAxisPx
            val w = ((oriented.width.toFloat() / oriented.height.coerceAtLeast(1)) * h).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(oriented, w, h, true)
        }
        if (scaled !== oriented) {
            oriented.recycle()
        }
        scaled
    } catch (_: Throwable) {
        oriented.recycle()
        null
    }
}

internal suspend fun buildStitchedBitmap(
    context: Context,
    uris: List<Uri>,
    layout: StitchLayout,
    spacingPx: Int,
    bgColorArgb: Int
): StitchBuildResult = withContext(Dispatchers.IO) {
    if (uris.isEmpty()) return@withContext StitchBuildResult.Error("未选择图片")
    if (layout.isStrip) {
        buildStripBitmap(context, uris, layout.verticalStrip, spacingPx, bgColorArgb)
    } else {
        buildCollageGridBitmap(context, uris, layout, spacingPx, bgColorArgb)
    }
}

private suspend fun buildStripBitmap(
    context: Context,
    uris: List<Uri>,
    vertical: Boolean,
    spacingPx: Int,
    bgColorArgb: Int
): StitchBuildResult {
    val crossAxisPx = 1080
    val tiles = mutableListOf<Bitmap>()
    var output: Bitmap? = null
    return try {
        for (uri in uris) {
            val tile = decodeScaledForStrip(context, uri, crossAxisPx, vertical)
            if (tile != null) {
                tiles.add(tile)
            }
        }
        if (tiles.isEmpty()) {
            return StitchBuildResult.Error("所选图片无法解码，请更换图片后重试")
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
        val count = tiles.size
        tiles.forEach { it.recycle() }
        tiles.clear()

        val preview = createPreviewBitmap(output)
        StitchBuildResult.Success(
            StitchOutput(
                exportBitmap = output,
                previewBitmap = preview,
                width = output.width,
                height = output.height,
                usedCount = count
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

private fun buildCollageGridBitmap(
    context: Context,
    uris: List<Uri>,
    layout: StitchLayout,
    spacingPx: Int,
    bgColorArgb: Int
): StitchBuildResult {
    var output: Bitmap? = null
    return try {
        val outW = layout.canvasWidth
        val outH = layout.canvasHeight
        val s = spacingPx.toFloat()
        val unitW = ((outW - s * (layout.cols + 1)) / layout.cols.toFloat()).coerceAtLeast(16f)
        val unitH = ((outH - s * (layout.rows + 1)) / layout.rows.toFloat()).coerceAtLeast(16f)

        output = createBitmap(outW, outH)
        val canvas = Canvas(output)
        canvas.drawColor(bgColorArgb)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val drawMatrix = Matrix()
        var drawnCount = 0

        layout.cells.forEachIndexed { idx, cell ->
            val uri = uris.getOrNull(idx) ?: return@forEachIndexed
            val left = s + cell.col * (unitW + s)
            val top = s + cell.row * (unitH + s)
            val cellW = cell.colSpan * unitW + (cell.colSpan - 1) * s
            val cellH = cell.rowSpan * unitH + (cell.rowSpan - 1) * s
            val destRect = RectF(left, top, left + cellW, top + cellH)

            val src = decodeOrientedSampled(
                context = context,
                uri = uri,
                targetLongEdgePx = max(cellW, cellH).roundToInt().coerceAtLeast(360)
            ) ?: return@forEachIndexed

            try {
                val scale = max(cellW / src.width.coerceAtLeast(1), cellH / src.height.coerceAtLeast(1))
                val dx = left + (cellW - src.width * scale) / 2f
                val dy = top + (cellH - src.height * scale) / 2f
                drawMatrix.reset()
                drawMatrix.postScale(scale, scale)
                drawMatrix.postTranslate(dx, dy)

                canvas.save()
                canvas.clipRect(destRect)
                canvas.drawBitmap(src, drawMatrix, paint)
                canvas.restore()
                drawnCount++
            } finally {
                src.recycle()
            }
        }

        if (drawnCount == 0) {
            output.recycle()
            return StitchBuildResult.Error("所选图片无法解码，请更换图片后重试")
        }

        val preview = createPreviewBitmap(output)
        StitchBuildResult.Success(
            StitchOutput(
                exportBitmap = output,
                previewBitmap = preview,
                width = output.width,
                height = output.height,
                usedCount = drawnCount
            )
        )
    } catch (_: OutOfMemoryError) {
        output?.recycle()
        StitchBuildResult.Error("图片总尺寸过大导致内存不足，请重试")
    } catch (_: Throwable) {
        output?.recycle()
        StitchBuildResult.Error("拼图生成失败，请检查所选图片格式是否受支持")
    }
}

private fun createPreviewBitmap(output: Bitmap): Bitmap {
    val maxPreviewPx = 2048
    val longEdge = max(output.width, output.height)
    return if (longEdge > maxPreviewPx) {
        val scale = maxPreviewPx.toFloat() / longEdge.toFloat()
        val pw = (output.width * scale).roundToInt().coerceAtLeast(1)
        val ph = (output.height * scale).roundToInt().coerceAtLeast(1)
        Bitmap.createScaledBitmap(output, pw, ph, true)
    } else {
        output
    }
}
