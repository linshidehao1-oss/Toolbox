package com.example.ui.screens.tools.online

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import com.example.network.OnlineExtraRepository
import com.example.network.OnlinePhase2Repository
import com.example.network.OsvVulnItem
import com.example.network.PackageInfoResult
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentEmerald
import kotlinx.coroutines.launch

@Composable
fun OnlinePackageScreen(
    extraRepo: OnlineExtraRepository,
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

    val ecosystems = remember { listOf("npm", "PyPI", "Maven") }
    var ecosystem by rememberSaveable { mutableStateOf("npm") }
    var pkgQuery by rememberSaveable { mutableStateOf("axios") }
    var results by remember { mutableStateOf<List<PackageInfoResult>>(emptyList()) }
    val osvMap = remember { mutableStateMapOf<String, List<OsvVulnItem>>() }
    val osvLoadingKey = remember { mutableStateMapOf<String, Boolean>() }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun queryPkg() {
        onRefreshConnectivity()
        scope.launch {
            isLoading = true
            errorMsg = null
            osvMap.clear()
            extraRepo.lookupPackage(ecosystem, pkgQuery).fold(
                onSuccess = {
                    results = it
                    if (it.isEmpty()) errorMsg = "未查到匹配软件包"
                },
                onFailure = { errorMsg = it.message ?: "软件源查询失败" }
            )
            isLoading = false
        }
    }

    fun scanOsv(pkg: PackageInfoResult) {
        val key = "${pkg.ecosystem}:${pkg.name}:${pkg.version}"
        onRefreshConnectivity()
        scope.launch {
            osvLoadingKey[key] = true
            phase2Repo.queryOsvVulnerabilities(pkg.ecosystem, pkg.name, pkg.version).fold(
                onSuccess = { list -> osvMap[key] = list },
                onFailure = { err ->
                    snackbarHostState.showSnackbar("OSV 查询失败：${err.message ?: "网络异常"}")
                }
            )
            osvLoadingKey[key] = false
        }
    }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "开源包版本检索",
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
                        statusSubtitle = "实时查 npm / PyPI / Maven 最新版本与协议，并集成 OSV.dev 漏洞扫描",
                        onRefresh = { onRefreshConnectivity() }
                    )
                }

                item {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ecosystems.forEachIndexed { idx, eco ->
                            SegmentedButton(
                                selected = ecosystem == eco,
                                onClick = {
                                    ecosystem = eco
                                    errorMsg = null
                                    if (eco == "PyPI" && pkgQuery == "axios") pkgQuery = "fastapi"
                                    else if (eco == "Maven" && pkgQuery == "fastapi") pkgQuery = "okhttp"
                                    else if (eco == "npm" && pkgQuery == "okhttp") pkgQuery = "axios"
                                },
                                shape = SegmentedButtonDefaults.itemShape(idx, ecosystems.size)
                            ) {
                                Text(eco)
                            }
                        }
                    }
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
                                value = pkgQuery,
                                onValueChange = { pkgQuery = it },
                                label = {
                                    Text(
                                        when (ecosystem) {
                                            "npm" -> "输入 npm 包名（如 axios、@vitejs/plugin-vue）"
                                            "PyPI" -> "输入 Python 包名（如 requests、fastapi）"
                                            else -> "输入 Maven 关键词或 groupId:artifactId"
                                        }
                                    )
                                },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pkg_search_input")
                            )
                            Button(
                                onClick = { queryPkg() },
                                enabled = isOnline && !isLoading && pkgQuery.isNotBlank(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pkg_search_button")
                            ) {
                                Text(if (isLoading) "正在查询 $ecosystem…" else "查询 $ecosystem 最新版本")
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
                            Text("正在拉取软件源元数据…", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                if (errorMsg != null) {
                    item { OnlineErrorCard(errorMsg!!) }
                }

                items(results) { pkg ->
                    val osvKey = "${pkg.ecosystem}:${pkg.name}:${pkg.version}"
                    val scannedVulns = osvMap[osvKey]
                    val isScanning = osvLoadingKey[osvKey] == true

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(pkg.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = pkg.version,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    if (pkg.description.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(pkg.description, style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (!pkg.license.isNullOrBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text("开源协议：${pkg.license}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        val copyText = "${pkg.name}:${pkg.version}"
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("pkg", copyText))
                                        scope.launch { snackbarHostState.showSnackbar("已复制：$copyText") }
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "复制坐标")
                                }
                            }

                            FilledTonalButton(
                                onClick = { scanOsv(pkg) },
                                enabled = isOnline && !isScanning,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isScanning) "正在向 OSV.dev 查询 CVE 漏洞…" else "检测当前版本漏洞 (OSV.dev)")
                            }

                            if (scannedVulns != null) {
                                if (scannedVulns.isEmpty()) {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(10.dp),
                                        color = AccentEmerald.copy(alpha = 0.12f)
                                    ) {
                                        Text(
                                            text = "OSV.dev 未收录 ${pkg.name}@${pkg.version} 的已知安全漏洞",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                            color = AccentEmerald,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                } else {
                                    scannedVulns.take(5).forEach { vuln ->
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(10.dp),
                                            color = AccentCoral.copy(alpha = 0.10f)
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                val aliasText = vuln.aliases.take(2).joinToString(", ")
                                                Text(
                                                    text = vuln.id +
                                                        (vuln.severityLabel?.let { " [$it]" } ?: "") +
                                                        (if (aliasText.isNotBlank()) " · $aliasText" else ""),
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = AccentCoral
                                                )
                                                Text(vuln.summary, style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }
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
