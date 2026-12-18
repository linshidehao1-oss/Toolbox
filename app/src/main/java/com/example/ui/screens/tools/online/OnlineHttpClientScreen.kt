package com.example.ui.screens.tools.online

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.network.HttpClientResponse
import com.example.network.OnlinePhase2Repository
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentEmerald
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnlineHttpClientScreen(
    phase2Repo: OnlinePhase2Repository,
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

    val methods = remember { listOf("GET", "POST", "PUT", "DELETE", "HEAD") }
    var method by rememberSaveable { mutableStateOf("GET") }
    var urlInput by rememberSaveable { mutableStateOf("https://httpbin.org/get") }
    var headersInput by rememberSaveable { mutableStateOf("Accept: application/json") }
    var bodyInput by rememberSaveable { mutableStateOf("{\"hello\":\"toolbox\"}") }
    var response by remember { mutableStateOf<HttpClientResponse?>(null) }
    var showHeaders by rememberSaveable { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun parseHeaders(raw: String): List<Pair<String, String>> =
        raw.lines().mapNotNull { line ->
            val idx = line.indexOf(':')
            if (idx <= 0) null
            else line.substring(0, idx).trim() to line.substring(idx + 1).trim()
        }

    fun sendRequest() {
        onRefreshConnectivity()
        scope.launch {
            isLoading = true
            errorMsg = null
            phase2Repo.executeHttpClientRequest(
                method = method,
                rawUrl = urlInput,
                customHeaders = parseHeaders(headersInput),
                bodyText = bodyInput
            ).fold(
                onSuccess = { response = it },
                onFailure = { errorMsg = it.message ?: "请求失败" }
            )
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "HTTP 接口调试台",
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
                        statusSubtitle = "支持自定义 Method / Header / JSON Body、各阶段耗时拆解与响应格式化（拦截内网 SSRF）",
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
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                methods.forEach { m ->
                                    FilterChip(
                                        selected = method == m,
                                        onClick = { method = m },
                                        label = { Text(m) }
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = urlInput,
                                onValueChange = { urlInput = it },
                                label = { Text("请求 URL (仅允许公网 http/https)") },
                                leadingIcon = { Icon(Icons.Rounded.Code, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("http_url_input")
                            )

                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    "httpbin GET" to ("GET" to "https://httpbin.org/get"),
                                    "httpbin POST" to ("POST" to "https://httpbin.org/post"),
                                    "GitHub Zen" to ("GET" to "https://api.github.com/zen"),
                                    "汇率 API" to ("GET" to "https://api.frankfurter.dev/v1/latest")
                                ).forEach { (label, pair) ->
                                    AssistChip(
                                        onClick = {
                                            method = pair.first
                                            urlInput = pair.second
                                        },
                                        label = { Text(label) }
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = headersInput,
                                onValueChange = { headersInput = it },
                                label = { Text("自定义请求头（每行 Key: Value）") },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (method in listOf("POST", "PUT", "PATCH")) {
                                OutlinedTextField(
                                    value = bodyInput,
                                    onValueChange = { bodyInput = it },
                                    label = { Text("JSON 请求体 (Body)") },
                                    minLines = 3,
                                    maxLines = 6,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            Button(
                                onClick = { sendRequest() },
                                enabled = isOnline && !isLoading && urlInput.isNotBlank(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("http_send_button")
                            ) {
                                Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isLoading) "正在发送请求…" else "发送 $method 请求")
                            }
                        }
                    }
                }

                if (isLoading) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("正在等待远端响应…", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                if (errorMsg != null) {
                    item { OnlineErrorCard(errorMsg!!) }
                }

                response?.let { resp ->
                    val statusTint = when {
                        resp.statusCode in 200..299 -> AccentEmerald
                        resp.statusCode in 300..399 -> AccentAmber
                        else -> AccentCoral
                    }
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.8.dp, statusTint.copy(alpha = 0.5f))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = statusTint.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = "HTTP ${resp.statusCode} ${resp.statusMessage}",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = statusTint,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    Text(
                                        text = "${resp.byteCount} B · 总耗时 ${resp.timings.totalMs} ms",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                val t = resp.timings
                                Text(
                                    text = "DNS ${t.dnsMs}ms · TCP ${t.tcpMs}ms · TLS ${t.tlsMs}ms · TTFB ${t.ttfbMs}ms",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = !showHeaders,
                                        onClick = { showHeaders = false },
                                        label = { Text("响应正文 (${resp.body.length} 字符)") }
                                    )
                                    FilterChip(
                                        selected = showHeaders,
                                        onClick = { showHeaders = true },
                                        label = { Text("响应头 (${resp.headers.size})") }
                                    )
                                    Spacer(modifier = Modifier.weight(1f))
                                    IconButton(
                                        onClick = {
                                            val copy = if (showHeaders) {
                                                resp.headers.joinToString("\n") { "${it.first}: ${it.second}" }
                                            } else resp.body
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText("http_resp", copy))
                                            scope.launch { snackbarHostState.showSnackbar("已复制响应内容") }
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "复制响应")
                                    }
                                }

                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                ) {
                                    Text(
                                        text = if (showHeaders) {
                                            resp.headers.joinToString("\n") { "${it.first}: ${it.second}" }.ifBlank { "无响应头" }
                                        } else {
                                            resp.body.ifBlank { "(空响应体)" }
                                        },
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }
}
