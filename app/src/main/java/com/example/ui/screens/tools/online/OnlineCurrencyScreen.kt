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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.network.ExchangeHistoryPoint
import com.example.network.ExchangeRateSnapshot
import com.example.network.OnlinePayloadParsers
import com.example.network.OnlinePhase2Repository
import com.example.network.OnlineToolkitRepository
import com.example.network.currencyDisplayName
import com.example.network.mergeCurrencyList
import com.example.ui.components.CopyableResultCard
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.AccentEmerald
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun OnlineCurrencyScreen(
    repo: OnlineToolkitRepository,
    phase2Repo: OnlinePhase2Repository,
    isOnline: Boolean,
    cachedSnapshot: ExchangeRateSnapshot?,
    onCacheSnapshot: (ExchangeRateSnapshot) -> Unit,
    onRefreshConnectivity: () -> Unit,
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var amountInput by rememberSaveable { mutableStateOf("100") }
    var fromCode by rememberSaveable { mutableStateOf("USD") }
    var toCode by rememberSaveable { mutableStateOf("CNY") }
    var listFilter by rememberSaveable { mutableStateOf("") }
    var showFromPicker by remember { mutableStateOf(false) }
    var showToPicker by remember { mutableStateOf(false) }

    var liveSnapshot by remember { mutableStateOf<ExchangeRateSnapshot?>(null) }
    var historyPoints by remember { mutableStateOf<List<ExchangeHistoryPoint>>(emptyList()) }
    var historyDays by rememberSaveable { mutableIntStateOf(30) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val activeSnapshot = liveSnapshot ?: cachedSnapshot
    val allCurrencies = remember(activeSnapshot) { mergeCurrencyList(activeSnapshot) }
    val pickerOptions = remember(allCurrencies) {
        allCurrencies.map { c ->
            PickerOption(
                key = c.code,
                title = "${c.code} · ${c.zhName}",
                subtitle = if (c.symbol != c.code) "符号 ${c.symbol}" else "ISO 4217 国际货币"
            )
        }
    }

    val filteredTableCurrencies = remember(allCurrencies, listFilter) {
        val q = listFilter.trim()
        if (q.isEmpty()) allCurrencies
        else allCurrencies.filter {
            it.code.contains(q, ignoreCase = true) || it.zhName.contains(q, ignoreCase = true)
        }
    }

    val amountValue = amountInput.toDoubleOrNull() ?: 0.0
    val convertedValue = activeSnapshot?.let {
        OnlinePayloadParsers.computeCrossRate(amountValue, fromCode, toCode, it)
    }
    val unitRate = activeSnapshot?.let {
        OnlinePayloadParsers.computeCrossRate(1.0, fromCode, toCode, it)
    }

    fun refreshRates(base: String = fromCode) {
        onRefreshConnectivity()
        scope.launch {
            isLoading = true
            errorMsg = null
            repo.fetchExchangeRates(base).fold(
                onSuccess = { snap ->
                    liveSnapshot = snap
                    onCacheSnapshot(snap)
                },
                onFailure = { err ->
                    errorMsg = err.message ?: "获取汇率失败"
                }
            )
            isLoading = false
        }
    }

    LaunchedEffect(isOnline) {
        if (isOnline && liveSnapshot == null && !isLoading) {
            refreshRates("USD")
        }
    }

    LaunchedEffect(isOnline, fromCode, toCode, historyDays) {
        if (isOnline && fromCode != toCode) {
            phase2Repo.fetchExchangeHistory(fromCode, toCode, historyDays).onSuccess { pts ->
                historyPoints = pts
            }.onFailure {
                historyPoints = emptyList()
            }
        } else {
            historyPoints = emptyList()
        }
    }

    if (showFromPicker) {
        SearchableOptionDialog(
            title = "选择源币种（共 ${pickerOptions.size} 种）",
            searchPlaceholder = "搜索币种代码或名称，如 THB、泰铢、EUR",
            options = pickerOptions,
            selectedKey = fromCode,
            onSelect = { opt ->
                fromCode = opt.key
                if (isOnline && activeSnapshot?.rates?.containsKey(opt.key) != true && activeSnapshot?.base != opt.key) {
                    refreshRates(opt.key)
                }
            },
            onDismiss = { showFromPicker = false }
        )
    }

    if (showToPicker) {
        SearchableOptionDialog(
            title = "选择目标币种（共 ${pickerOptions.size} 种）",
            searchPlaceholder = "搜索币种代码或名称，如 VND、越南盾、JPY",
            options = pickerOptions,
            selectedKey = toCode,
            onSelect = { opt -> toCode = opt.key },
            onDismiss = { showToPicker = false }
        )
    }

    val cacheTimeLabel = remember(activeSnapshot) {
        activeSnapshot?.let { snap ->
            val fmt = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
            val timeStr = fmt.format(Date(snap.fetchedAtMillis))
            val tag = if (liveSnapshot != null) "实时牌价" else "本地缓存"
            "$tag · ${snap.source} · 支持 ${snap.rates.size} 种货币 · $timeStr"
        } ?: if (isOnline) "点击刷新获取全球 160+ 实时汇率" else "离线且暂无缓存汇率，联网后自动保存"
    }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "全币种实时汇率",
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
                        statusSubtitle = cacheTimeLabel,
                        isLoading = isLoading,
                        onRefresh = { refreshRates(fromCode) }
                    )
                }

                if (errorMsg != null) {
                    item {
                        OnlineErrorCard(
                            message = if (activeSnapshot != null) {
                                "${errorMsg}（下方仍展示本地缓存汇率）"
                            } else {
                                errorMsg!!
                            }
                        )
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
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = amountInput,
                                onValueChange = { input ->
                                    if (input.length <= 16) amountInput = input.filter { it.isDigit() || it == '.' }
                                },
                                label = { Text("换算金额 ($fromCode)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("currency_amount_input")
                            )

                            val fromInfo = currencyDisplayName(fromCode)
                            val toInfo = currencyDisplayName(toCode)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SelectorDropdownBox(
                                    label = "源币种 (点按搜索)",
                                    selectedText = "${fromInfo.code} · ${fromInfo.zhName}",
                                    onClick = { showFromPicker = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("currency_from_picker")
                                )

                                FilledTonalIconButton(
                                    onClick = {
                                        val tmp = fromCode
                                        fromCode = toCode
                                        toCode = tmp
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("currency_swap_button")
                                ) {
                                    Icon(Icons.Rounded.SwapHoriz, contentDescription = "互换币种")
                                }

                                SelectorDropdownBox(
                                    label = "目标币种 (点按搜索)",
                                    selectedText = "${toInfo.code} · ${toInfo.zhName}",
                                    onClick = { showToPicker = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("currency_to_picker")
                                )
                            }

                            if (isLoading) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Text("正在同步全球 160+ 实时汇率…", style = MaterialTheme.typography.bodySmall)
                                }
                            } else {
                                Button(
                                    onClick = { refreshRates(fromCode) },
                                    enabled = isOnline,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("currency_refresh_button")
                                ) {
                                    Text(if (isOnline) "同步最新全球牌价 ($fromCode 为基准)" else "离线模式下请先连接网络")
                                }
                            }
                        }
                    }
                }

                if (convertedValue != null) {
                    item {
                        val resultStr = String.format(Locale.US, "%.4f %s", convertedValue, toCode)
                        val unitStr = unitRate?.let { String.format(Locale.US, "1 %s ≈ %.4f %s", fromCode, it, toCode) }.orEmpty()
                        CopyableResultCard(
                            label = "$amountInput $fromCode 折合（$unitStr）",
                            value = resultStr,
                            onCopy = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("currency", resultStr))
                                scope.launch { snackbarHostState.showSnackbar("已复制：$resultStr") }
                            }
                        )
                    }
                }

                if (historyPoints.size >= 2) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(7 to "近7天", 30 to "近30天", 90 to "近90天").forEach { (d, lbl) ->
                                    FilterChip(
                                        selected = historyDays == d,
                                        onClick = { historyDays = d },
                                        label = { Text(lbl) }
                                    )
                                }
                            }
                            SimpleLineTrendChart(
                                title = "$fromCode / $toCode 近 $historyDays 天走势 (ECB)",
                                points = historyPoints.map { it.date.substring(5) to it.rate },
                                accentColor = AccentEmerald,
                                valueDecimals = 4
                            )
                        }
                    }
                }

                if (activeSnapshot != null) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "全币种实时对照表（${filteredTableCurrencies.size} 种，基于 $amountInput $fromCode）",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                            OutlinedTextField(
                                value = listFilter,
                                onValueChange = { listFilter = it },
                                placeholder = { Text("筛选对照列表（如 THB、泰铢、GBP、卢布）") },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (listFilter.isNotEmpty()) {
                                        IconButton(onClick = { listFilter = "" }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "清除筛选")
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    items(filteredTableCurrencies, key = { it.code }) { currency ->
                        val converted = OnlinePayloadParsers.computeCrossRate(
                            amountValue,
                            fromCode,
                            currency.code,
                            activeSnapshot
                        )
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (currency.zhName != currency.code) "${currency.code} · ${currency.zhName}" else currency.code,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    val oneRate = OnlinePayloadParsers.computeCrossRate(
                                        1.0,
                                        fromCode,
                                        currency.code,
                                        activeSnapshot
                                    )
                                    Text(
                                        text = oneRate?.let { String.format(Locale.US, "1 %s = %.4f %s", fromCode, it, currency.code) } ?: "--",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = converted?.let { "${currency.symbol} ${String.format(Locale.US, "%.2f", it)}" } ?: "--",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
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
