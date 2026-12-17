package com.example.ui.screens.tools.online

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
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
import com.example.network.EarthquakeEvent
import com.example.network.OnlineExtraRepository
import com.example.network.SafeUrlValidator
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentEmerald
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnlineEarthquakeScreen(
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

    var minMagnitude by rememberSaveable { mutableDoubleStateOf(4.5) }
    var daysBack by rememberSaveable { mutableIntStateOf(7) }
    var regionFilter by rememberSaveable { mutableStateOf("") }
    var events by remember { mutableStateOf<List<EarthquakeEvent>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val filteredEvents = remember(events, regionFilter) {
        val q = regionFilter.trim()
        if (q.isEmpty()) events
        else events.filter { it.place.contains(q, ignoreCase = true) }
    }

    fun loadQuakes() {
        onRefreshConnectivity()
        scope.launch {
            isLoading = true
            errorMsg = null
            extraRepo.fetchEarthquakes(minMagnitude, daysBack).fold(
                onSuccess = { events = it },
                onFailure = { errorMsg = it.message ?: "地震速报加载失败" }
            )
            isLoading = false
        }
    }

    LaunchedEffect(isOnline, minMagnitude, daysBack) {
        if (isOnline) {
            loadQuakes()
        }
    }

    val timeFmt = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "全球实时地震速报",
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
                        statusSubtitle = "数据源：USGS 美国地质调查局实时地震目录（支持震级与天数筛选）",
                        isLoading = isLoading,
                        onRefresh = { loadQuakes() }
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
                            Text("最低震级 & 时间范围：", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(2.5 to "M 2.5+", 4.5 to "M 4.5+", 5.5 to "M 5.5+", 6.0 to "M 6.0+").forEach { (m, label) ->
                                    FilterChip(
                                        selected = minMagnitude == m,
                                        onClick = { minMagnitude = m },
                                        label = { Text(label) }
                                    )
                                }
                                listOf(1 to "24小时", 7 to "7天", 30 to "30天").forEach { (d, label) ->
                                    FilterChip(
                                        selected = daysBack == d,
                                        onClick = { daysBack = d },
                                        label = { Text(label) }
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = regionFilter,
                                onValueChange = { regionFilter = it },
                                label = { Text("按地区英文名筛选（如 Japan、Chile、Indonesia）") },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Button(
                                onClick = { loadQuakes() },
                                enabled = isOnline && !isLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quake_refresh_button")
                            ) {
                                Text(if (isLoading) "正在同步地震速报…" else "刷新实时监测")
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
                            Text("正在拉取 USGS 实时数据…", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                if (errorMsg != null) {
                    item { OnlineErrorCard(errorMsg!!) }
                }

                items(filteredEvents, key = { it.id }) { q ->
                    val magColor = when {
                        q.magnitude >= 6.0 -> AccentCoral
                        q.magnitude >= 4.5 -> AccentAmber
                        else -> AccentEmerald
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = magColor.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = String.format(Locale.US, "M %.1f", q.magnitude),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = magColor,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(q.place, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                Text(
                                    text = "${timeFmt.format(Date(q.timeMillis))} · 震源深度 ${String.format(Locale.US, "%.1f", q.depthKm)} km",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (q.tsunamiAlert) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AccentCoral, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("附带海啸监测提示", style = MaterialTheme.typography.labelSmall, color = AccentCoral)
                                    }
                                }
                            }
                            if (!q.detailUrl.isNullOrBlank()) {
                                IconButton(
                                    onClick = {
                                        val valid = SafeUrlValidator.normalizeAndValidateHttpUrl(q.detailUrl)
                                        if (valid.isSuccess) {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, Uri.parse(valid.getOrThrow().toString()))
                                                )
                                            }
                                        }
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "查看 USGS 详情")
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
