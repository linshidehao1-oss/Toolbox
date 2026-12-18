package com.example.ui.screens.tools.online

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.SatelliteAlt
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.network.IssPositionInfo
import com.example.network.OnlinePhase2Repository
import com.example.network.SpaceLaunchItem
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentViolet
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun OnlineSpaceIssScreen(
    phase2Repo: OnlinePhase2Repository,
    isOnline: Boolean,
    onRefreshConnectivity: () -> Unit,
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var issPosition by remember { mutableStateOf<IssPositionInfo?>(null) }
    var launches by remember { mutableStateOf<List<SpaceLaunchItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun refreshSpaceData() {
        onRefreshConnectivity()
        scope.launch {
            isLoading = true
            errorMsg = null
            val issDeferred = async { phase2Repo.fetchIssPosition() }
            val launchDeferred = async { phase2Repo.fetchUpcomingLaunches() }
            val issRes = issDeferred.await()
            val launchRes = launchDeferred.await()
            issRes.onSuccess { issPosition = it }
            launchRes.onSuccess { launches = it }
            if (issRes.isFailure && launchRes.isFailure) {
                errorMsg = issRes.exceptionOrNull()?.message ?: "空间站与航天数据加载失败"
            }
            isLoading = false
        }
    }

    LaunchedEffect(isOnline) {
        if (isOnline && issPosition == null && launches.isEmpty() && !isLoading) {
            refreshSpaceData()
        }
    }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "空间站与航天发射",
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
                        statusSubtitle = "免密钥实时追踪国际空间站 (ISS) 轨道经纬度与全球即将执行的火箭发射任务",
                        onRefresh = { if (isOnline) refreshSpaceData() else onRefreshConnectivity() }
                    )
                }

                item {
                    Button(
                        onClick = { refreshSpaceData() },
                        enabled = isOnline && !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("space_refresh_button")
                    ) {
                        Text(if (isLoading) "正在同步近地轨道与发射场数据…" else "刷新 ISS 位置与火箭发射表")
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
                            Text("正在连接地面观测站接口…", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                if (errorMsg != null) {
                    item { OnlineErrorCard(errorMsg!!) }
                }

                issPosition?.let { iss ->
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.8.dp, AccentViolet.copy(alpha = 0.55f))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.SatelliteAlt, contentDescription = null, tint = AccentViolet)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "国际空间站 (ISS · ZARYA)",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = String.format(Locale.US, "纬度 %.2f° · 经度 %.2f°", iss.latitude, iss.longitude),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = AccentViolet
                                    )
                                    Text(
                                        text = if (iss.visibility == "daylight") "☀ 日照区" else "☾ 地球阴影",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }

                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "轨道高度 %.1f km · 实时航速 %.0f km/h",
                                        iss.altitudeKm,
                                        iss.velocityKmh
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                // Equirectangular projection grid (-180..180, -90..90)
                                val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                val equatorColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                ) {
                                    Canvas(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(150.dp)
                                            .padding(10.dp)
                                    ) {
                                        val w = size.width
                                        val h = size.height
                                        val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                                        // Longitude lines (-120, -60, 0, 60, 120)
                                        for (lonDeg in listOf(-120f, -60f, 0f, 60f, 120f)) {
                                            val x = w * ((lonDeg + 180f) / 360f)
                                            drawLine(
                                                color = if (lonDeg == 0f) equatorColor else gridColor,
                                                start = Offset(x, 0f),
                                                end = Offset(x, h),
                                                strokeWidth = if (lonDeg == 0f) 2f else 1f,
                                                pathEffect = if (lonDeg == 0f) null else dash
                                            )
                                        }
                                        // Latitude lines (-60, -30, 0, 30, 60)
                                        for (latDeg in listOf(-60f, -30f, 0f, 30f, 60f)) {
                                            val y = h * ((90f - latDeg) / 180f)
                                            drawLine(
                                                color = if (latDeg == 0f) equatorColor else gridColor,
                                                start = Offset(0f, y),
                                                end = Offset(w, y),
                                                strokeWidth = if (latDeg == 0f) 2f else 1f,
                                                pathEffect = if (latDeg == 0f) null else dash
                                            )
                                        }
                                        val issX = w * (((iss.longitude.toFloat() + 180f) / 360f).coerceIn(0f, 1f))
                                        val issY = h * (((90f - iss.latitude.toFloat()) / 180f).coerceIn(0f, 1f))
                                        drawCircle(
                                            color = AccentViolet.copy(alpha = 0.28f),
                                            radius = 24f,
                                            center = Offset(issX, issY)
                                        )
                                        drawCircle(
                                            color = AccentViolet,
                                            radius = 9f,
                                            center = Offset(issX, issY)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (launches.isNotEmpty()) {
                    item {
                        Text(
                            text = "全球近期航天发射计划 (${launches.size})",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                    items(launches) { launch ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.RocketLaunch,
                                            contentDescription = null,
                                            tint = AccentEmerald,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = launch.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = AccentEmerald.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = launch.status,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = AccentEmerald,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "发射时间 (UTC)：${launch.windowStart} · 机构：${launch.provider}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "发射场：${launch.location}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (!launch.missionDesc.isNullOrBlank()) {
                                    Text(
                                        text = launch.missionDesc,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 3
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
