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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.NetworkPing
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.network.DetailedNodeProbe
import com.example.network.NetDiagIpInfo
import com.example.network.OnlinePhase2Repository
import com.example.network.OnlineToolkitRepository
import com.example.network.PingTargetResult
import com.example.network.SpeedTestResult
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentEmerald
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnlineNetDiagScreen(
    repo: OnlineToolkitRepository,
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

    // IP lookup: blank queries caller IP, custom host/IP queries that target
    var ipQueryInput by rememberSaveable { mutableStateOf("") }
    var ipInfo by remember { mutableStateOf<NetDiagIpInfo?>(null) }
    var ipLoading by remember { mutableStateOf(false) }
    var ipError by remember { mutableStateOf<String?>(null) }

    // Customizable ping hosts & port
    val pingTargets = remember {
        mutableStateListOf("1.1.1.1", "8.8.8.8", "github.com", "zh.wikipedia.org")
    }
    var newPingHostInput by rememberSaveable { mutableStateOf("") }
    var portInput by rememberSaveable { mutableStateOf("443") }
    var pingResults by remember { mutableStateOf<List<PingTargetResult>>(emptyList()) }
    var detailedProbes by remember { mutableStateOf<List<DetailedNodeProbe>>(emptyList()) }
    var pingLoading by remember { mutableStateOf(false) }

    // Selectable speed test payload size
    val speedSizes = remember {
        listOf(1_000_000 to "1 MB (省流)", 5_000_000 to "5 MB (标准)", 10_000_000 to "10 MB (深度)")
    }
    var selectedSpeedBytes by rememberSaveable { mutableIntStateOf(5_000_000) }
    var speedResult by remember { mutableStateOf<SpeedTestResult?>(null) }
    var speedLoading by remember { mutableStateOf(false) }
    var speedError by remember { mutableStateOf<String?>(null) }

    fun queryIpInfo(target: String = ipQueryInput) {
        onRefreshConnectivity()
        scope.launch {
            ipLoading = true
            ipError = null
            repo.fetchPublicIpInfo(target).fold(
                onSuccess = { ipInfo = it },
                onFailure = { ipError = it.message ?: "IP 查询失败" }
            )
            ipLoading = false
        }
    }

    fun runAllPings() {
        onRefreshConnectivity()
        scope.launch {
            pingLoading = true
            detailedProbes = emptyList()
            val port = portInput.toIntOrNull()?.coerceIn(1, 65535) ?: 443
            val extra = newPingHostInput.trim()
            if (extra.isNotBlank() && extra !in pingTargets) {
                pingTargets.add(extra)
                newPingHostInput = ""
            }
            val results = pingTargets.map { host ->
                async { repo.pingHost(host, port, host) }
            }.awaitAll()
            pingResults = results
            pingLoading = false
        }
    }

    fun runDetailedStageProbes() {
        onRefreshConnectivity()
        scope.launch {
            pingLoading = true
            pingResults = emptyList()
            val port = portInput.toIntOrNull()?.coerceIn(1, 65535) ?: 443
            val extra = newPingHostInput.trim()
            if (extra.isNotBlank() && extra !in pingTargets) {
                pingTargets.add(extra)
                newPingHostInput = ""
            }
            detailedProbes = phase2Repo.probeAllNodesParallel(
                pingTargets.map { host -> Triple(host, host, port) }
            )
            pingLoading = false
        }
    }

    fun runSpeedTest() {
        onRefreshConnectivity()
        scope.launch {
            speedLoading = true
            speedError = null
            repo.runDownloadSpeedTest(selectedSpeedBytes).fold(
                onSuccess = { speedResult = it },
                onFailure = { speedError = it.message ?: "下载测速失败" }
            )
            speedLoading = false
        }
    }

    LaunchedEffect(isOnline) {
        if (isOnline && ipInfo == null && !ipLoading) {
            queryIpInfo("")
        }
    }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "网络测速与诊断",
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
                        statusSubtitle = "支持本机或任意域名/IP归属反查、自选端口TCP延迟、多档下载测速",
                        onRefresh = { if (isOnline) queryIpInfo("") else onRefreshConnectivity() }
                    )
                }

                // IP Lookup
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Public, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("公网 IP 与归属查询", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                                }
                                if (ipInfo != null) {
                                    IconButton(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText("ip", ipInfo!!.ip))
                                            scope.launch { snackbarHostState.showSnackbar("已复制 IP：${ipInfo!!.ip}") }
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "复制 IP")
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = ipQueryInput,
                                onValueChange = { ipQueryInput = it },
                                label = { Text("留空查本机出口 IP，或输入任意域名/公网 IP") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (ipLoading) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Text("正在查询 IP 信息…", style = MaterialTheme.typography.bodySmall)
                                }
                            } else if (ipInfo != null) {
                                val info = ipInfo!!
                                Text(
                                    text = info.ip,
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text("位置：${info.country} · ${info.region} · ${info.city}", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "运营商 / ASN：${info.isp}（${info.source}）",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else if (ipError != null) {
                                Text(ipError!!, style = MaterialTheme.typography.bodySmall, color = AccentCoral)
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilledTonalButton(
                                    onClick = { queryIpInfo(ipQueryInput) },
                                    enabled = isOnline && !ipLoading,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("net_diag_ip_button")
                                ) {
                                    Text(if (ipQueryInput.isBlank()) "查本机 IP" else "查询目标归属")
                                }
                                if (ipQueryInput.isNotBlank()) {
                                    FilledTonalButton(
                                        onClick = {
                                            ipQueryInput = ""
                                            queryIpInfo("")
                                        },
                                        enabled = isOnline && !ipLoading
                                    ) {
                                        Text("本机")
                                    }
                                }
                            }
                        }
                    }
                }

                // Customizable Multi-host & Port Ping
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.NetworkPing, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("多节点多端口延迟探测", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                pingTargets.forEach { target ->
                                    InputChip(
                                        selected = false,
                                        onClick = { pingTargets.remove(target) },
                                        label = { Text(target) },
                                        trailingIcon = {
                                            Icon(Icons.Rounded.Close, contentDescription = "移除 $target", modifier = Modifier.size(16.dp))
                                        }
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = newPingHostInput,
                                    onValueChange = { newPingHostInput = it },
                                    label = { Text("添加域名或公网 IP") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("net_diag_host_input")
                                )
                                FilledTonalButton(
                                    onClick = {
                                        val clean = newPingHostInput.trim()
                                        if (clean.isNotBlank() && clean !in pingTargets) {
                                            pingTargets.add(clean)
                                            newPingHostInput = ""
                                        }
                                    }
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "添加节点", modifier = Modifier.size(18.dp))
                                    Text("添加")
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = portInput,
                                    onValueChange = { v -> portInput = v.filter { it.isDigit() }.take(5) },
                                    label = { Text("端口") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.width(100.dp)
                                )
                                FlowRow(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf("443" to "443 HTTPS", "80" to "80 HTTP", "22" to "22 SSH").forEach { (p, label) ->
                                        FilterChip(
                                            selected = portInput == p,
                                            onClick = { portInput = p },
                                            label = { Text(label) }
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { runAllPings() },
                                    enabled = isOnline && !pingLoading && pingTargets.isNotEmpty(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("net_diag_ping_button")
                                ) {
                                    Text(if (pingLoading) "探测中…" else "快速延迟探测")
                                }
                                FilledTonalButton(
                                    onClick = { runDetailedStageProbes() },
                                    enabled = isOnline && !pingLoading && pingTargets.isNotEmpty(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("net_diag_detailed_button")
                                ) {
                                    Text("阶段拆解测速")
                                }
                            }

                            if (pingResults.isNotEmpty()) {
                                pingResults.forEach { res ->
                                    val color = when {
                                        !res.success -> AccentCoral
                                        (res.rttMs ?: 999) < 120 -> AccentEmerald
                                        (res.rttMs ?: 999) < 300 -> AccentAmber
                                        else -> AccentCoral
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 3.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(res.host, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                        Text(res.statusText, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = color)
                                    }
                                }
                            }

                            if (detailedProbes.isNotEmpty()) {
                                Text(
                                    text = "全节点并发阶段耗时排行（DNS / TCP / TLS / TTFB）：",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                detailedProbes.forEach { p ->
                                    val tint = if (p.reachable) AccentEmerald else AccentCoral
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text("${p.host}:${p.port}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                                Text(p.note, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = tint)
                                            }
                                            val breakdown = buildList {
                                                p.dnsMs?.let { add("DNS ${it}ms") }
                                                p.tcpMs?.let { add("TCP ${it}ms") }
                                                p.tlsMs?.let { add("TLS ${it}ms") }
                                                p.ttfbMs?.let { add("TTFB ${it}ms") }
                                            }.joinToString(" · ").ifBlank { "-" }
                                            Text(breakdown, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Configurable Speed Test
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("多档下行带宽测速", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                speedSizes.forEach { (bytes, label) ->
                                    FilterChip(
                                        selected = selectedSpeedBytes == bytes,
                                        onClick = { selectedSpeedBytes = bytes },
                                        label = { Text(label) }
                                    )
                                }
                            }

                            if (speedResult != null) {
                                val r = speedResult!!
                                Text(
                                    text = String.format(Locale.US, "%.2f Mbps  (≈ %.2f MB/s)", r.mbps, r.mbps / 8.0),
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = AccentEmerald
                                )
                                Text(
                                    text = "${r.nodeLabel} · 下载 ${String.format(Locale.US, "%.2f", r.bytesRead / 1_048_576.0)} MB · 耗时 ${r.elapsedMs} ms",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else if (speedError != null) {
                                Text(speedError!!, style = MaterialTheme.typography.bodySmall, color = AccentCoral)
                            }

                            Button(
                                onClick = { runSpeedTest() },
                                enabled = isOnline && !speedLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("net_diag_speed_button")
                            ) {
                                Text(if (speedLoading) "正在测速，请稍候…" else "开始下载测速")
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }
}
