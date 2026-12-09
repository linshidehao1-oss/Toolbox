package com.example.ui.screens.tools.efficiency

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatAlignLeft
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withTranslation
import com.example.ui.components.ToolTopAppBar
import com.example.util.ImageExportHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class CardStylePreset(
    val name: String,
    val bgColor: Color,
    val cardColor: Color,
    val textColor: Color,
    val accentColor: Color
)

@Composable
fun TextCardScreen(
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val styles = remember {
        listOf(
            CardStylePreset("极简白", Color(0xFFF3F5FA), Color(0xFFFFFFFF), Color(0xFF1A1D24), Color(0xFF2F56CB)),
            CardStylePreset("墨韵黑", Color(0xFF0E1015), Color(0xFF1A1D26), Color(0xFFF5F7FA), Color(0xFF60A5FA)),
            CardStylePreset("莫兰迪蓝", Color(0xFFE7EEFA), Color(0xFFF8FAFF), Color(0xFF1E3A5F), Color(0xFF3B82F6)),
            CardStylePreset("暖阳米", Color(0xFFF7EFE4), Color(0xFFFFFBF5), Color(0xFF3E2F23), Color(0xFFD97706)),
            CardStylePreset("森林绿", Color(0xFFE5F4ED), Color(0xFFF7FCF9), Color(0xFF163D2B), Color(0xFF10B981))
        )
    }

    var quoteText by remember {
        mutableStateOf("把复杂留给工具，把时间留给生活。保持专注与热爱，每一步都算数。")
    }
    var authorText by remember { mutableStateOf("轻巧笔记") }
    var selectedStyleIdx by remember { mutableIntStateOf(0) }
    var centerAlign by remember { mutableStateOf(false) }
    var showDateStamp by remember { mutableStateOf(true) }
    var fontSizeSp by remember { mutableFloatStateOf(20f) }

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val style = styles[selectedStyleIdx]
    val todayLabel = remember { SimpleDateFormat("yyyy.MM.dd", Locale.CHINA).format(Date()) }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    val bmp = renderTextCardBitmap(quoteText, authorText, todayLabel, showDateStamp, centerAlign, fontSizeSp, style)
                    try {
                        ImageExportHelper.writeBitmapToUri(context, uri, bmp)
                    } finally {
                        bmp.recycle()
                    }
                }
                snackbarHostState.showSnackbar(if (ok) "文字卡片已保存" else "保存失败")
            }
        }
    }

    @Composable
    fun PreviewCard(compact: Boolean) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(if (compact) 20.dp else 24.dp),
            color = style.bgColor
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (compact) 14.dp else 20.dp),
                shape = RoundedCornerShape(18.dp),
                color = style.cardColor,
                shadowElevation = 4.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = if (compact) 16.dp else 22.dp,
                            vertical = if (compact) 18.dp else 26.dp
                        ),
                    horizontalAlignment = if (centerAlign) Alignment.CenterHorizontally else Alignment.Start
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 32.dp, height = 4.dp)
                            .clip(CircleShape)
                            .background(style.accentColor)
                    )
                    Spacer(modifier = Modifier.height(if (compact) 12.dp else 18.dp))
                    Text(
                        text = quoteText.ifBlank { "输入你想记录的金句或想法…" },
                        color = style.textColor,
                        fontSize = fontSizeSp.sp,
                        lineHeight = (fontSizeSp * 1.55f).sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = if (centerAlign) TextAlign.Center else TextAlign.Start,
                        modifier = Modifier.testTag("text_card_preview")
                    )
                    Spacer(modifier = Modifier.height(if (compact) 14.dp else 22.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (authorText.isNotBlank()) "— $authorText" else "",
                            style = MaterialTheme.typography.labelMedium,
                            color = style.textColor.copy(alpha = 0.65f)
                        )
                        if (showDateStamp) {
                            Text(
                                text = todayLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = style.accentColor.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun ControlsCard() {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = quoteText,
                    onValueChange = { quoteText = it },
                    label = { Text("卡片正文") },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = authorText,
                    onValueChange = { authorText = it },
                    label = { Text("署名 / 出处（选填）") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("卡片配色", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        styles.forEachIndexed { idx, s ->
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(s.cardColor)
                                    .border(
                                        width = if (selectedStyleIdx == idx) 3.dp else 1.dp,
                                        color = if (selectedStyleIdx == idx) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.4f),
                                        shape = CircleShape
                                    )
                                    .clickable { selectedStyleIdx = idx }
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !centerAlign,
                        onClick = { centerAlign = false },
                        leadingIcon = { Icon(Icons.Rounded.FormatAlignLeft, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("左对齐") }
                    )
                    FilterChip(
                        selected = centerAlign,
                        onClick = { centerAlign = true },
                        leadingIcon = { Icon(Icons.Rounded.FormatAlignCenter, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("居中") }
                    )
                    FilterChip(
                        selected = showDateStamp,
                        onClick = { showDateStamp = !showDateStamp },
                        label = { Text("显示日期") }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("字号 ${fontSizeSp.toInt()}", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(64.dp))
                    Slider(
                        value = fontSizeSp,
                        onValueChange = { fontSizeSp = it },
                        valueRange = 15f..28f,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    @Composable
    fun ExportActionsRow(compact: Boolean) {
        val btnHeight = if (compact) 44.dp else 50.dp
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FilledTonalButton(
                onClick = {
                    scope.launch {
                        val savedUri = withContext(Dispatchers.IO) {
                            val bmp = renderTextCardBitmap(quoteText, authorText, todayLabel, showDateStamp, centerAlign, fontSizeSp, style)
                            try {
                                ImageExportHelper.saveBitmapToGalleryOrUri(
                                    context,
                                    bmp,
                                    "text_card_${System.currentTimeMillis()}"
                                )
                            } finally {
                                bmp.recycle()
                            }
                        }
                        if (savedUri != null) {
                            snackbarHostState.showSnackbar("已保存图片到相册 Pictures/LightToolbox")
                        } else {
                            createDocumentLauncher.launch("text_card_${System.currentTimeMillis()}.png")
                        }
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .height(btnHeight)
                    .testTag("save_text_card_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("保存图片", maxLines = 1)
            }

            Button(
                onClick = {
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) {
                            val bmp = renderTextCardBitmap(quoteText, authorText, todayLabel, showDateStamp, centerAlign, fontSizeSp, style)
                            try {
                                ImageExportHelper.shareBitmap(
                                    context,
                                    bmp,
                                    "text_card_share",
                                    "分享文字卡片"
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
                    .testTag("share_text_card_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("分享卡片", maxLines = 1)
            }
        }
    }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "文字卡片",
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
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 960.dp)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            contentAlignment = Alignment.Center
                        ) {
                            PreviewCard(compact = true)
                        }
                        ExportActionsRow(compact = true)
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ControlsCard()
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
                    PreviewCard(compact = false)
                    ControlsCard()
                    ExportActionsRow(compact = false)
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

private fun renderTextCardBitmap(
    quote: String,
    author: String,
    dateLabel: String,
    showDate: Boolean,
    centerAlign: Boolean,
    fontSizeSp: Float,
    style: CardStylePreset
): Bitmap {
    val width = 1080
    val paddingOuter = 88f
    val paddingInner = 84f
    val textWidth = (width - 2 * paddingOuter - 2 * paddingInner).toInt()

    val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = style.textColor.toArgb()
        textSize = fontSizeSp * 2.4f
    }
    val alignment = if (centerAlign) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL
    val staticLayout = StaticLayout.Builder
        .obtain(quote.ifBlank { " " }, 0, quote.ifBlank { " " }.length, bodyPaint, textWidth)
        .setAlignment(alignment)
        .setLineSpacing(0f, 1.45f)
        .build()

    val cardHeight = 160f + staticLayout.height + 160f
    val height = (cardHeight + 2 * paddingOuter).toInt().coerceAtLeast(1080)

    val bitmap = createBitmap(width, height)
    val canvas = Canvas(bitmap)
    canvas.drawColor(style.bgColor.toArgb())

    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = style.cardColor.toArgb() }
    val topCard = (height - cardHeight) / 2f
    val cardRect = RectF(paddingOuter, topCard, width - paddingOuter, topCard + cardHeight)
    canvas.drawRoundRect(cardRect, 48f, 48f, cardPaint)

    val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = style.accentColor.toArgb() }
    val barLeft = if (centerAlign) width / 2f - 48f else paddingOuter + paddingInner
    canvas.drawRoundRect(
        RectF(barLeft, topCard + 76f, barLeft + 96f, topCard + 86f),
        5f,
        5f,
        accentPaint
    )

    canvas.withTranslation(paddingOuter + paddingInner, topCard + 136f) {
        staticLayout.draw(this)
    }

    val footerY = topCard + cardHeight - 72f
    if (author.isNotBlank()) {
        val authorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.textColor.copy(alpha = 0.65f).toArgb()
            textSize = 36f
        }
        canvas.drawText("— $author", paddingOuter + paddingInner, footerY, authorPaint)
    }
    if (showDate) {
        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.accentColor.copy(alpha = 0.85f).toArgb()
            textSize = 32f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(dateLabel, width - paddingOuter - paddingInner, footerY, datePaint)
    }

    return bitmap
}
