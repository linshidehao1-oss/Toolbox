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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.network.DnsLookupResult
import com.example.network.OnlineExtraRepository
import com.example.network.RdapDomainInfo
import com.example.ui.components.ToolTopAppBar
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnlineDnsWhoisScreen(
    extraRepo: OnlineExtraRepository,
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

    var domainInput by rememberSaveable { mutableStateOf("github.com") }
    var recordType by rememberSaveable { mutableStateOf("A") }
    var useGoogleDoH by rememberSaveable { mutableStateOf(false) }
    var dnsResult by remember { mutableStateOf<DnsLookupResult?>(null) }
    var rdapInfo by remember { mutableStateOf<RdapDomainInfo?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val recordTypes = remember { listOf("A", "AAAA", "CNAME", "MX", "TXT", "NS", "CAA") }

    fun queryDns() {
        onRefreshConnectivity()
        scope.launch {
            isLoading = true
            errorMsg = null
            extraRepo.lookupDns(domainInput, recordType, useGoogleDoH).fold(
                onSuccess = { dnsResult = it },
                onFailure = { errorMsg = it.message ?: "DNS 查询失败" }
            )
            isLoading = false
        }
    }

    fun queryRdap() {
        onRefreshConnectivity()
        scope.launch {
            isLoading = true
            errorMsg = null
            extraRepo.lookupRdap(domainInput).fold(
                onSuccess = { rdapInfo = it },
                onFailure = { errorMsg = it.message ?: "RDAP 查询失败" }
            )
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "DNS 解析与 WHOIS",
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
                        statusSubtitle = "支持 Cloudflare 1.1.1.1 / Google 8.8.8.8 DoH 解析及 RDAP 域名注册档案",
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
                                value = domainInput,
                                onValueChange = { domainInput = it },
                                label = { Text("输入任意域名（如 wikipedia.org）") },
                                leadingIcon = { Icon(Icons.Rounded.Dns, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dns_domain_input")
                            )

                            Text("记录类型 & 上游解析器：", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                recordTypes.forEach { t ->
                                    FilterChip(
                                        selected = recordType == t,
                                        onClick = { recordType = t },
                                        label = { Text(t) }
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = !useGoogleDoH,
                                    onClick = { useGoogleDoH = false },
                                    label = { Text("Cloudflare 1.1.1.1") }
                                )
                                FilterChip(
                                    selected = useGoogleDoH,
                                    onClick = { useGoogleDoH = true },
                                    label = { Text("Google 8.8.8.8") }
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { queryDns() },
                                    enabled = isOnline && !isLoading && domainInput.isNotBlank(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("dns_query_button")
                                ) {
                                    Text("查询 DNS")
                                }
                                OutlinedButton(
                                    onClick = { queryRdap() },
                                    enabled = isOnline && !isLoading && domainInput.isNotBlank(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("rdap_query_button")
                                ) {
                                    Text("查 RDAP/WHOIS")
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
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("正在查询域名档案…", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                if (errorMsg != null) {
                    item { OnlineErrorCard(errorMsg!!) }
                }

                rdapInfo?.let { rdap ->
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("RDAP 注册信息 · ${rdap.domain}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                Text("注册商：${rdap.registrar ?: "未公开"}", style = MaterialTheme.typography.bodyMedium)
                                Text("注册日期：${rdap.registeredDate ?: "-"} · 到期：${rdap.expirationDate ?: "-"}", style = MaterialTheme.typography.bodySmall)
                                Text("最近变更：${rdap.lastChangedDate ?: "-"}", style = MaterialTheme.typography.bodySmall)
                                if (rdap.statusList.isNotEmpty()) {
                                    Text("状态：${rdap.statusList.joinToString(" / ")}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                dnsResult?.let { res ->
                    item {
                        Text(
                            text = "${res.domain} · ${res.resolver} (${res.records.size} 条记录)",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                    if (res.records.isEmpty()) {
                        item { OnlineErrorCard("当前记录类型 ($recordType) 无应答记录 (Status=${res.status})") }
                    } else {
                        items(res.records) { rec ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${rec.typeLabel} · TTL ${rec.ttl}s",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(rec.data, style = MaterialTheme.typography.bodyMedium)
                                    }
                                    IconButton(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText("dns", rec.data))
                                            scope.launch { snackbarHostState.showSnackbar("已复制记录值") }
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "复制")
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
