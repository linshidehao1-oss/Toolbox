package com.example.ui.screens.tools.online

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
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.network.CountryWikiInfo
import com.example.network.OnlinePhase2Repository
import com.example.ui.components.ToolTopAppBar
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnlineCountryInfoScreen(
    phase2Repo: OnlinePhase2Repository,
    isOnline: Boolean,
    onRefreshConnectivity: () -> Unit,
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var query by rememberSaveable { mutableStateOf("") }
    var countries by remember { mutableStateOf<List<CountryWikiInfo>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var autoLoaded by rememberSaveable { mutableStateOf(false) }

    fun searchCountries(q: String = query) {
        onRefreshConnectivity()
        scope.launch {
            isLoading = true
            errorMsg = null
            phase2Repo.searchCountries(q).fold(
                onSuccess = {
                    countries = it
                    if (it.isEmpty()) errorMsg = "未匹配到该国家或地区（请检查拼写，或留空浏览全球人口 Top 40）"
                },
                onFailure = { errorMsg = it.message ?: "国家档案查询失败，请检查网络连接" }
            )
            isLoading = false
        }
    }

    LaunchedEffect(isOnline) {
        if (isOnline && !autoLoaded && countries.isEmpty()) {
            autoLoaded = true
            searchCountries("")
        }
    }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "全球国家百科速查",
                isFavorite = isFavorite,
                onBack = onBack,
                onToggleFavorite = onToggleFavorite,
                hapticEnabled = hapticEnabled
            )
        }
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
                        statusSubtitle = "免密钥多源查询全球 250+ 国家/地区（优先 jsDelivr 镜像，自动兜底 REST Countries）",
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
                                value = query,
                                onValueChange = { query = it },
                                label = { Text("输入中文或英文国家名（留空加载全球 Top 40）") },
                                leadingIcon = { Icon(Icons.Rounded.Public, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("country_query_input")
                            )

                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    "中国" to "中国",
                                    "日本" to "日本",
                                    "新加坡" to "新加坡",
                                    "美国" to "美国",
                                    "英国" to "英国",
                                    "德国" to "德国",
                                    "全部Top40" to ""
                                ).forEach { (label, value) ->
                                    AssistChip(
                                        onClick = {
                                            query = value
                                            if (isOnline) searchCountries(value)
                                        },
                                        label = { Text(label) }
                                    )
                                }
                            }

                            Button(
                                onClick = { searchCountries() },
                                enabled = isOnline && !isLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("country_search_button")
                            ) {
                                Text(if (isLoading) "正在拉取国家资料…" else "查询国家与地区百科")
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
                            Text("正在查询 REST Countries…", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                if (errorMsg != null) {
                    item { OnlineErrorCard(errorMsg!!) }
                }

                items(countries, key = { "${it.code}_${it.commonName}" }) { c ->
                    val nf = NumberFormat.getIntegerInstance(Locale.US)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.75f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${c.flagEmoji} ${c.zhName ?: c.commonName}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "${c.code} · ${c.callingCode}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${c.commonName} · 首都 ${c.capital} · ${c.region}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val statsLine = buildList {
                                if (c.population > 0L) add("人口 ${nf.format(c.population)}")
                                if (c.areaKm2 > 0.0) add("面积 ${nf.format(c.areaKm2.toLong())} km²")
                                if (c.drivingSide != "-") add(c.drivingSide)
                            }.joinToString(" · ")
                            if (statsLine.isNotEmpty()) {
                                Text(
                                    text = statsLine,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Text("货币：${c.currencies}", style = MaterialTheme.typography.bodySmall)
                            Text("官方语言：${c.languages}", style = MaterialTheme.typography.bodySmall)
                            if (c.timezones.isNotEmpty()) {
                                Text(
                                    text = "时区：${c.timezones.take(4).joinToString(", ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }
}
