package com.example.ui.screens.tools.online

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AssistChip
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.network.CityGeoItem
import com.example.network.OnlineExtraParsers
import com.example.network.OnlineExtraRepository
import com.example.network.SavedWeatherCity
import com.example.network.WeatherForecastBundle
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.AccentOrange
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnlineWeatherScreen(
    extraRepo: OnlineExtraRepository,
    savedCities: List<SavedWeatherCity>,
    onToggleSaveCity: (SavedWeatherCity) -> Unit,
    onCacheWidgetWeather: (WeatherForecastBundle) -> Unit = {},
    isOnline: Boolean,
    onRefreshConnectivity: () -> Unit,
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val scope = rememberCoroutineScope()

    var cityQuery by rememberSaveable { mutableStateOf("上海") }
    var useFahrenheit by rememberSaveable { mutableStateOf(false) }
    var cityCandidates by remember { mutableStateOf<List<CityGeoItem>>(emptyList()) }
    var selectedCity by remember { mutableStateOf<CityGeoItem?>(null) }
    var forecast by remember { mutableStateOf<WeatherForecastBundle?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun loadCityWeather(city: CityGeoItem, fahrenheit: Boolean = useFahrenheit) {
        onRefreshConnectivity()
        scope.launch {
            isLoading = true
            errorMsg = null
            selectedCity = city
            extraRepo.fetchWeather(city, fahrenheit).fold(
                onSuccess = {
                    forecast = it
                    onCacheWidgetWeather(it)
                },
                onFailure = { errorMsg = it.message ?: "获取天气数据失败" }
            )
            isLoading = false
        }
    }

    fun searchCityAndFetch(query: String = cityQuery) {
        onRefreshConnectivity()
        scope.launch {
            isLoading = true
            errorMsg = null
            extraRepo.searchCities(query).fold(
                onSuccess = { list ->
                    cityCandidates = list
                    if (list.isNotEmpty()) {
                        extraRepo.fetchWeather(list.first(), useFahrenheit).fold(
                            onSuccess = {
                                selectedCity = list.first()
                                forecast = it
                                onCacheWidgetWeather(it)
                            },
                            onFailure = { errorMsg = it.message }
                        )
                    } else {
                        errorMsg = "未找到城市「$query」，可尝试拼音或英文名"
                    }
                },
                onFailure = { errorMsg = it.message ?: "城市检索失败" }
            )
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "全球天气与空气",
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
                        statusSubtitle = "支持全球城市搜索、常驻收藏、12h温度曲线、7日预报与空气质量",
                        onRefresh = { selectedCity?.let { loadCityWeather(it) } ?: onRefreshConnectivity() }
                    )
                }

                if (savedCities.isNotEmpty()) {
                    item {
                        Text(
                            text = "我收藏的常驻城市（离线本地已保存）",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(savedCities, key = { "${it.name}_${it.latitude}_${it.longitude}" }) { saved ->
                                val isCurrent = selectedCity?.name == saved.name &&
                                    kotlin.math.abs((selectedCity?.latitude ?: 0.0) - saved.latitude) < 0.05
                                FilterChip(
                                    selected = isCurrent,
                                    onClick = { if (isOnline) loadCityWeather(saved.toGeoItem()) },
                                    label = { Text(saved.name) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Bookmark,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                )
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
                                value = cityQuery,
                                onValueChange = { cityQuery = it },
                                label = { Text("搜索全球任意城市（中文 / 拼音 / 英文）") },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("weather_city_input")
                            )

                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("北京", "上海", "Tokyo", "London", "New York").forEach { quick ->
                                    AssistChip(
                                        onClick = {
                                            cityQuery = quick
                                            if (isOnline) searchCityAndFetch(quick)
                                        },
                                        label = { Text(quick) }
                                    )
                                }
                                FilterChip(
                                    selected = !useFahrenheit,
                                    onClick = {
                                        useFahrenheit = false
                                        selectedCity?.let { loadCityWeather(it, false) }
                                    },
                                    label = { Text("°C 摄氏") }
                                )
                                FilterChip(
                                    selected = useFahrenheit,
                                    onClick = {
                                        useFahrenheit = true
                                        selectedCity?.let { loadCityWeather(it, true) }
                                    },
                                    label = { Text("°F 华氏") }
                                )
                            }

                            Button(
                                onClick = { searchCityAndFetch() },
                                enabled = isOnline && !isLoading && cityQuery.isNotBlank(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("weather_search_button")
                            ) {
                                Text(if (isLoading) "正在获取气象数据…" else "搜索城市天气")
                            }
                        }
                    }
                }

                if (cityCandidates.size > 1) {
                    item {
                        Text("匹配城市（点选切换）：", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(4.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(cityCandidates) { city ->
                                FilterChip(
                                    selected = selectedCity == city,
                                    onClick = { loadCityWeather(city) },
                                    label = { Text(city.displayLabel) },
                                    leadingIcon = { Icon(Icons.Rounded.LocationCity, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                )
                            }
                        }
                    }
                }

                if (isLoading) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("正在拉取实况与 7 日预报…", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                if (errorMsg != null) {
                    item { OnlineErrorCard(errorMsg!!) }
                }

                forecast?.let { w ->
                    val isCitySaved = savedCities.any {
                        it.name == w.city.name && kotlin.math.abs(it.latitude - w.city.latitude) < 0.05
                    }
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = w.city.displayLabel,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            onToggleSaveCity(
                                                SavedWeatherCity(
                                                    name = w.city.name,
                                                    country = w.city.country,
                                                    admin1 = w.city.admin1,
                                                    latitude = w.city.latitude,
                                                    longitude = w.city.longitude,
                                                    timezone = w.city.timezone
                                                )
                                            )
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("weather_bookmark_city_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isCitySaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                            contentDescription = if (isCitySaved) "取消常驻收藏" else "收藏到常驻城市",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "${w.currentTemp}${w.tempUnit}",
                                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "${OnlineExtraParsers.weatherCodeToZh(w.weatherCode)} · 体感 ${w.apparentTemp}${w.tempUnit}",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                }
                                Text(
                                    text = "湿度 ${w.humidity}% · 风速 ${w.windSpeed} ${w.windUnit}" +
                                        (w.euAqi?.let { " · 空气指数 AQI $it" } ?: "") +
                                        (w.pm25?.let { " · PM2.5 ${it}" } ?: ""),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (w.hourlyNext12.isNotEmpty()) {
                        item {
                            SimpleLineTrendChart(
                                title = "未来 12 小时气温趋势曲线",
                                points = w.hourlyNext12.map { it.timeLabel to it.temp },
                                accentColor = AccentOrange,
                                valueDecimals = 1,
                                unitSuffix = w.tempUnit
                            )
                        }
                        item {
                            Text("逐小时预报", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                            Spacer(modifier = Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(w.hourlyNext12) { pt ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(pt.timeLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text("${pt.temp}${w.tempUnit}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                            Text(OnlineExtraParsers.weatherCodeToZh(pt.weatherCode), style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (w.daily7.isNotEmpty()) {
                        item {
                            Text("未来 7 日预报", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                        }
                        items(w.daily7) { day ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 11.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(day.date, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                    Text(
                                        text = OnlineExtraParsers.weatherCodeToZh(day.weatherCode) +
                                            (day.precipProb?.let { " · 降水 $it%" } ?: ""),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${day.tempMin} ~ ${day.tempMax}${w.tempUnit}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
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
