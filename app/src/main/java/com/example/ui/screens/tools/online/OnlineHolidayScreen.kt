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
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.network.HolidayCountry
import com.example.network.OnlineExtraRepository
import com.example.network.PublicHolidayItem
import com.example.ui.components.ToolTopAppBar
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnlineHolidayScreen(
    extraRepo: OnlineExtraRepository,
    isOnline: Boolean,
    onRefreshConnectivity: () -> Unit,
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }

    val fallbackCountries = remember {
        listOf(
            HolidayCountry("CN", "China"),
            HolidayCountry("US", "United States"),
            HolidayCountry("JP", "Japan"),
            HolidayCountry("GB", "United Kingdom"),
            HolidayCountry("SG", "Singapore"),
            HolidayCountry("DE", "Germany"),
            HolidayCountry("FR", "France"),
            HolidayCountry("KR", "South Korea"),
            HolidayCountry("AU", "Australia"),
            HolidayCountry("CA", "Canada")
        )
    }

    var countries by remember { mutableStateOf(fallbackCountries) }
    var selectedCountryCode by rememberSaveable { mutableStateOf("CN") }
    var selectedYear by rememberSaveable { mutableIntStateOf(currentYear) }
    var showCountryPicker by remember { mutableStateOf(false) }

    var holidays by remember { mutableStateOf<List<PublicHolidayItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    // World clock timezone search
    var tzFilter by rememberSaveable { mutableStateOf("") }
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val commonZones = remember {
        listOf(
            "Asia/Shanghai" to "北京 / 上海",
            "Asia/Tokyo" to "东京",
            "Asia/Seoul" to "首尔",
            "Asia/Singapore" to "新加坡",
            "Europe/London" to "伦敦",
            "Europe/Paris" to "巴黎 / 柏林",
            "America/New_York" to "纽约",
            "America/Los_Angeles" to "洛杉矶",
            "Australia/Sydney" to "悉尼",
            "UTC" to "UTC 世界标准时"
        )
    }

    val allZoneIds = remember { TimeZone.getAvailableIDs().sorted() }
    val matchingZones = remember(tzFilter, nowMillis) {
        val q = tzFilter.trim()
        val list = if (q.isEmpty()) {
            commonZones
        } else {
            allZoneIds.filter { it.contains(q, ignoreCase = true) }.take(20).map { it to it }
        }
        list.map { (id, label) ->
            val tz = TimeZone.getTimeZone(id)
            val fmt = SimpleDateFormat("MM-dd HH:mm:ss (z)", Locale.getDefault()).apply { timeZone = tz }
            Triple(id, label, fmt.format(Date(nowMillis)))
        }
    }

    val countryOptions = remember(countries) {
        countries.map { PickerOption(it.countryCode, "${it.countryCode} · ${it.name}") }
    }

    fun loadCountriesAndHolidays() {
        onRefreshConnectivity()
        scope.launch {
            isLoading = true
            errorMsg = null
            if (countries.size <= 15) {
                extraRepo.fetchHolidayCountries().onSuccess { fetched ->
                    if (fetched.isNotEmpty()) countries = fetched
                }
            }
            extraRepo.fetchPublicHolidays(selectedYear, selectedCountryCode).fold(
                onSuccess = { holidays = it },
                onFailure = { errorMsg = it.message ?: "获取节假日列表失败" }
            )
            isLoading = false
        }
    }

    LaunchedEffect(isOnline, selectedCountryCode, selectedYear) {
        if (isOnline) {
            loadCountriesAndHolidays()
        }
    }

    if (showCountryPicker) {
        SearchableOptionDialog(
            title = "选择国家或地区（共 ${countryOptions.size} 个）",
            searchPlaceholder = "搜索国家代码或英文名，如 JP、Germany、SG",
            options = countryOptions,
            selectedKey = selectedCountryCode,
            onSelect = { selectedCountryCode = it.key },
            onDismiss = { showCountryPicker = false }
        )
    }

    val selectedCountryLabel = countries.firstOrNull { it.countryCode == selectedCountryCode }
        ?.let { "${it.countryCode} · ${it.name}" } ?: selectedCountryCode

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "全球节假日与时区",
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
                        statusSubtitle = "覆盖 110+ 国家/地区多年份公共假期查询 + 全球任意 IANA 时区时钟",
                        isLoading = isLoading,
                        onRefresh = { loadCountriesAndHolidays() }
                    )
                }

                // Holiday Controls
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
                                Icon(Icons.Rounded.Public, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("公休日日历", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                            }

                            SelectorDropdownBox(
                                label = "国家 / 地区 (点按搜索 110+ 国家)",
                                selectedText = selectedCountryLabel,
                                onClick = { showCountryPicker = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("holiday_country_picker")
                            )

                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ((currentYear - 1)..(currentYear + 2)).forEach { y ->
                                    FilterChip(
                                        selected = selectedYear == y,
                                        onClick = { selectedYear = y },
                                        label = { Text("${y}年") }
                                    )
                                }
                            }

                            Button(
                                onClick = { loadCountriesAndHolidays() },
                                enabled = isOnline && !isLoading,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (isLoading) "正在查询…" else "查询 ${selectedCountryCode} ${selectedYear} 年节假日")
                            }
                        }
                    }
                }

                if (errorMsg != null) {
                    item { OnlineErrorCard(errorMsg!!) }
                }

                if (holidays.isNotEmpty()) {
                    item {
                        Text(
                            text = "${selectedCountryLabel} · ${selectedYear} 年公休日（${holidays.size} 项）",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                    items(holidays) { h ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(h.localName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                    if (h.englishName != h.localName) {
                                        Text(h.englishName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Text(
                                    text = h.date,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                // World Timezone Clock (works anytime + searchable IANA zones)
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
                                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("世界时区实时对照", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                            }
                            OutlinedTextField(
                                value = tzFilter,
                                onValueChange = { tzFilter = it },
                                label = { Text("搜索全球任意时区（如 America/、Berlin、Dubai）") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            matchingZones.forEach { (_, label, formattedTime) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                    Text(
                                        text = formattedTime,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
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
