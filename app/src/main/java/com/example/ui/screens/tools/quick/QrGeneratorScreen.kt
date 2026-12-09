package com.example.ui.screens.tools.quick

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.BrandIndigo
import com.example.util.ImageExportHelper
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QrGeneratorScreen(
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    var content by rememberSaveable { mutableStateOf("https://developer.android.com") }
    var qrColor by remember { mutableStateOf(Color(0xFF14161D)) }
    var ecLevel by remember { mutableStateOf(ErrorCorrectionLevel.M) }

    val colorOptions = remember {
        listOf(
            Color(0xFF14161D),
            BrandIndigo,
            AccentEmerald,
            Color(0xFF6B21A8)
        )
    }

    val bitMatrix = remember(content, ecLevel) {
        if (content.isBlank()) null else encodeQrMatrix(content, ecLevel)
    }

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        val matrix = bitMatrix ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    val bmp = renderQrBitmap(matrix, qrColor)
                    try {
                        ImageExportHelper.writeBitmapToUri(context, uri, bmp)
                    } finally {
                        bmp.recycle()
                    }
                }
                snackbarHostState.showSnackbar(if (ok) "二维码图片已保存" else "保存失败")
            }
        }
    }

    @Composable
    fun QrPreviewBox(modifier: Modifier = Modifier) {
        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            shadowElevation = 4.dp
        ) {
            if (bitMatrix == null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "输入内容后即时生成二维码",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray
                    )
                }
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp)
                        .testTag("qr_code_canvas")
                ) {
                    val matrixWidth = bitMatrix.width
                    val matrixHeight = bitMatrix.height
                    val cellW = size.width / matrixWidth
                    val cellH = size.height / matrixHeight
                    for (y in 0 until matrixHeight) {
                        for (x in 0 until matrixWidth) {
                            if (bitMatrix.get(x, y)) {
                                drawRect(
                                    color = qrColor,
                                    topLeft = Offset(x * cellW, y * cellH),
                                    size = Size(cellW + 0.5f, cellH + 0.5f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun QrExportRow(compact: Boolean) {
        if (bitMatrix != null) {
            val btnHeight = if (compact) 44.dp else 50.dp
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        scope.launch {
                            val savedUri = withContext(Dispatchers.IO) {
                                val bmp = renderQrBitmap(bitMatrix, qrColor)
                                try {
                                    ImageExportHelper.saveBitmapToGalleryOrUri(
                                        context,
                                        bmp,
                                        "qr_code_${System.currentTimeMillis()}"
                                    )
                                } finally {
                                    bmp.recycle()
                                }
                            }
                            if (savedUri != null) {
                                snackbarHostState.showSnackbar("已保存高清二维码到相册 Pictures/LightToolbox")
                            } else {
                                createDocumentLauncher.launch("qr_code_${System.currentTimeMillis()}.png")
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(btnHeight)
                        .testTag("save_qr_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("保存高清图", maxLines = 1)
                }

                Button(
                    onClick = {
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) {
                                val bmp = renderQrBitmap(bitMatrix, qrColor)
                                try {
                                    ImageExportHelper.shareBitmap(
                                        context,
                                        bmp,
                                        "qr_share",
                                        "分享二维码"
                                    )
                                } finally {
                                    bmp.recycle()
                                }
                            }
                            if (!ok) {
                                snackbarHostState.showSnackbar("分享失败，未能启动系统分享")
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(btnHeight)
                        .testTag("share_qr_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("分享二维码", maxLines = 1)
                }
            }
        }
    }

    @Composable
    fun SampleChipsRow() {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = false,
                onClick = { content = "https://www.example.com" },
                label = { Text("网址示例") }
            )
            FilterChip(
                selected = false,
                onClick = { content = "WIFI:T:WPA;S:MyWiFi;P:12345678;;" },
                label = { Text("Wi-Fi 码") }
            )
            FilterChip(
                selected = false,
                onClick = { content = "欢迎联系我：13800138000" },
                label = { Text("名片文本") }
            )
        }
    }

    @Composable
    fun QrInputField() {
        OutlinedTextField(
            value = content,
            onValueChange = { content = it },
            label = { Text("输入文本、链接或 Wi-Fi 字符串") },
            trailingIcon = {
                if (content.isNotEmpty()) {
                    IconButton(onClick = { content = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "清空")
                    }
                }
            },
            maxLines = 4,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("qr_input_field")
        )
    }

    @Composable
    fun QrStyleCard() {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("码点颜色", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        colorOptions.forEach { c ->
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(
                                        width = if (qrColor == c) 3.dp else 1.dp,
                                        color = if (qrColor == c) MaterialTheme.colorScheme.primary else Color.LightGray,
                                        shape = CircleShape
                                    )
                                    .clickable { qrColor = c }
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("容错级别", style = MaterialTheme.typography.labelMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            ErrorCorrectionLevel.L to "L 7%",
                            ErrorCorrectionLevel.M to "M 15%",
                            ErrorCorrectionLevel.Q to "Q 25%",
                            ErrorCorrectionLevel.H to "H 30%"
                        ).forEach { (level, label) ->
                            FilterChip(
                                selected = ecLevel == level,
                                onClick = { ecLevel = level },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        }
    }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "二维码生成",
                isFavorite = isFavorite,
                hapticEnabled = hapticEnabled,
                onBack = onBack,
                onToggleFavorite = onToggleFavorite
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            val isLandscape = maxWidth > maxHeight && maxWidth >= 520.dp

            if (isLandscape) {
                val qrSize = (maxHeight - 76.dp).coerceIn(130.dp, 260.dp)
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 940.dp)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.85f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
                    ) {
                        QrPreviewBox(
                            modifier = Modifier
                                .size(qrSize)
                                .aspectRatio(1f)
                        )
                        QrExportRow(compact = true)
                    }

                    Column(
                        modifier = Modifier
                            .weight(1.15f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SampleChipsRow()
                        QrInputField()
                        QrStyleCard()
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 560.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SampleChipsRow()
                    QrInputField()
                    QrPreviewBox(
                        modifier = Modifier
                            .fillMaxWidth(0.76f)
                            .aspectRatio(1f)
                    )
                    QrStyleCard()
                    QrExportRow(compact = false)
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

fun encodeQrMatrix(
    text: String,
    ecLevel: ErrorCorrectionLevel = ErrorCorrectionLevel.M
): BitMatrix? = runCatching {
    val hints = mapOf(
        EncodeHintType.CHARACTER_SET to "UTF-8",
        EncodeHintType.ERROR_CORRECTION to ecLevel,
        EncodeHintType.MARGIN to 2
    )
    QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 0, 0, hints)
}.getOrNull()

private fun renderQrBitmap(matrix: BitMatrix, qrColor: Color): Bitmap {
    val sizePx = 1024
    val bitmap = createBitmap(sizePx, sizePx)
    val canvas = AndroidCanvas(bitmap)
    canvas.drawColor(android.graphics.Color.WHITE)

    val paint = AndroidPaint().apply {
        color = qrColor.toArgb()
        style = AndroidPaint.Style.FILL
    }
    val cellW = sizePx.toFloat() / matrix.width
    val cellH = sizePx.toFloat() / matrix.height
    for (y in 0 until matrix.height) {
        for (x in 0 until matrix.width) {
            if (matrix.get(x, y)) {
                canvas.drawRect(
                    x * cellW,
                    y * cellH,
                    (x + 1) * cellW,
                    (y + 1) * cellH,
                    paint
                )
            }
        }
    }
    return bitmap
}
