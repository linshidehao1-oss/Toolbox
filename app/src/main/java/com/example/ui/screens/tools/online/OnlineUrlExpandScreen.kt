package com.example.ui.screens.tools.online

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.network.OnlinePayloadParsers
import com.example.network.OnlineToolkitRepository
import com.example.network.SafeUrlValidator
import com.example.network.UrlExpandResult
import com.example.ui.components.CameraBarcodeScannerDialog
import com.example.ui.components.CopyableResultCard
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.AccentAmber
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnlineUrlExpandScreen(
    repo: OnlineToolkitRepository,
    isOnline: Boolean,
    onRefreshConnectivity: () -> Unit,
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var urlInput by rememberSaveable { mutableStateOf("") }
    var maxHops by rememberSaveable { mutableIntStateOf(8) }
    var uaMode by rememberSaveable { mutableStateOf("default") }
    var qrRawDecoded by remember { mutableStateOf<String?>(null) }
    var expandResult by remember { mutableStateOf<UrlExpandResult?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showCameraScanner by remember { mutableStateOf(false) }

    val selectedUaString = when (uaMode) {
        "desktop" -> "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
        "curl" -> "LightToolbox-Tracer/0.0.1"
        else -> null
    }

    fun traceUrl(target: String = urlInput) {
        onRefreshConnectivity()
        scope.launch {
            isLoading = true
            errorMsg = null
            expandResult = null
            repo.expandUrlWithRedirects(target, maxHops = maxHops, userAgentOverride = selectedUaString).fold(
                onSuccess = { expandResult = it },
                onFailure = { errorMsg = it.message ?: "链接解析失败" }
            )
            isLoading = false
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                isLoading = true
                errorMsg = null
                qrRawDecoded = null
                repo.decodeBarcodeFromUri(context, uri).fold(
                    onSuccess = { decoded ->
                        qrRawDecoded = decoded
                        if (decoded.startsWith("http://", true) || decoded.startsWith("https://", true)) {
                            urlInput = decoded
                            if (isOnline) {
                                repo.expandUrlWithRedirects(decoded, maxHops = maxHops, userAgentOverride = selectedUaString).fold(
                                    onSuccess = { expandResult = it },
                                    onFailure = { errorMsg = it.message }
                                )
                            }
                        } else {
                            snackbarHostState.showSnackbar("已识别二维码文本内容")
                        }
                    },
                    onFailure = { err ->
                        errorMsg = err.message ?: "未能识别图片中的二维码"
                    }
                )
                isLoading = false
            }
        }
    }

    if (showCameraScanner) {
        CameraBarcodeScannerDialog(
            title = "扫描网址二维码",
            hintText = "将二维码或链接码放入框内即可自动识别还原",
            barcodeOnly = false,
            onDismiss = { showCameraScanner = false },
            onCodeDetected = { decoded ->
                showCameraScanner = false
                qrRawDecoded = decoded
                if (decoded.startsWith("http://", true) || decoded.startsWith("https://", true)) {
                    urlInput = decoded
                    if (isOnline) traceUrl(decoded)
                } else {
                    scope.launch { snackbarHostState.showSnackbar("已识别二维码文本内容") }
                }
            }
        )
    }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "短链展开与扫码",
                isFavorite = isFavorite,
                onBack = onBack,
                onToggleFavorite = onToggleFavorite,
                hapticEnabled = hapticEnabled
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    OnlineStatusStrip(
                        isOnline = isOnline,
                        statusSubtitle = "支持相册扫码、自定义最大跳数与请求标识、清理 UTM/追踪参数",
                        onRefresh = { onRefreshConnectivity() }
                    )
                }

                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.8f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = urlInput,
                                onValueChange = { urlInput = it },
                                label = { Text("输入任意短链或网址（支持清理追踪参数）") },
                                leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("url_expand_input")
                            )

                            Text("最大追踪跳数 & 请求头标识：", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(3, 5, 8, 12).forEach { hops ->
                                    FilterChip(
                                        selected = maxHops == hops,
                                        onClick = { maxHops = hops },
                                        label = { Text("${hops}跳") }
                                    )
                                }
                                listOf("default" to "默认UA", "desktop" to "桌面浏览器UA", "curl" to "精简UA").forEach { (key, label) ->
                                    FilterChip(
                                        selected = uaMode == key,
                                        onClick = { uaMode = key },
                                        label = { Text(label) }
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = { showCameraScanner = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("url_camera_scan_button")
                                ) {
                                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("相机扫码")
                                }
                                OutlinedButton(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("url_qr_pick_button")
                                ) {
                                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("相册扫码")
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val cleaned = OnlinePayloadParsers.stripTrackingParams(urlInput)
                                        if (cleaned != urlInput) {
                                            urlInput = cleaned
                                            scope.launch { snackbarHostState.showSnackbar("已清理追踪参数") }
                                        } else {
                                            scope.launch { snackbarHostState.showSnackbar("未发现常见追踪参数") }
                                        }
                                    },
                                    enabled = urlInput.isNotBlank(),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("去追踪")
                                }

                                Button(
                                    onClick = { traceUrl() },
                                    enabled = isOnline && !isLoading && urlInput.isNotBlank(),
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .testTag("url_expand_trace_button")
                                ) {
                                    Text(if (isLoading) "追踪中…" else "还原追踪")
                                }
                            }
                        }
                    }
                }

                if (isLoading) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("正在安全追踪重定向路径…", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                if (errorMsg != null) {
                    item { OnlineErrorCard(errorMsg!!) }
                }

                if (qrRawDecoded != null) {
                    item {
                        CopyableResultCard(
                            label = "二维码识别原始内容",
                            value = qrRawDecoded!!,
                            onCopy = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("qr", qrRawDecoded))
                                scope.launch { snackbarHostState.showSnackbar("已复制二维码内容") }
                            }
                        )
                    }
                }

                val res = expandResult
                if (res != null) {
                    val purifiedFinal = OnlinePayloadParsers.stripTrackingParams(res.finalUrl)
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("还原真实目标网址", style = MaterialTheme.typography.labelMedium)
                                Text(
                                    text = purifiedFinal,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                if (purifiedFinal != res.finalUrl) {
                                    Text("已自动去除终址中的追踪参数", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                if (!res.pageTitle.isNullOrBlank()) {
                                    Text("网页标题：${res.pageTitle}", style = MaterialTheme.typography.bodySmall)
                                }
                                if (res.responseHeaders.isNotEmpty()) {
                                    Text(
                                        text = res.responseHeaders.joinToString(" · ") { "${it.first}: ${it.second}" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (!res.warningNote.isNullOrBlank()) {
                                    Text(res.warningNote, style = MaterialTheme.typography.bodySmall, color = AccentAmber)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    FilledTonalButton(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText("final_url", purifiedFinal))
                                            scope.launch { snackbarHostState.showSnackbar("已复制目标网址") }
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("复制链接")
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            val valid = SafeUrlValidator.normalizeAndValidateHttpUrl(purifiedFinal)
                                            if (valid.isSuccess) {
                                                runCatching {
                                                    context.startActivity(
                                                        Intent(Intent.ACTION_VIEW, Uri.parse(valid.getOrThrow().toString()))
                                                    )
                                                }
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("浏览器打开")
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "跳转追踪链路（共 ${res.hops.size} 跳）",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }

                    items(res.hops) { hop ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "第 ${hop.stepIndex} 跳 · ${hop.statusNote}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(hop.url, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }
}
