package com.example.ui.screens.tools.online

import android.app.DatePickerDialog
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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import com.example.network.HitokotoQuote
import com.example.network.OnThisDayEvent
import com.example.network.OnlineToolkitRepository
import com.example.ui.components.ToolTopAppBar
import com.example.util.rememberOnlineSpeechPlayer
import kotlinx.coroutines.launch
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnlineDailyDigestScreen(
    repo: OnlineToolkitRepository,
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
    val speechPlayer = rememberOnlineSpeechPlayer()

    val categories = remember {
        listOf(
            "" to "全部",
            "d" to "文学",
            "i" to "诗词",
            "k" to "哲学",
            "a" to "动画",
            "b" to "漫画",
            "c" to "游戏",
            "h" to "影视",
            "e" to "原创",
            "f" to "网络",
            "j" to "网易云",
            "l" to "抖机灵"
        )
    }

    var selectedCat by rememberSaveable { mutableStateOf("") }
    var quote by remember { mutableStateOf<HitokotoQuote?>(null) }
    var quoteLoading by remember { mutableStateOf(false) }
    var quoteError by remember { mutableStateOf<String?>(null) }

    val todayCal = remember { Calendar.getInstance() }
    var month by rememberSaveable { mutableIntStateOf(todayCal.get(Calendar.MONTH) + 1) }
    var day by rememberSaveable { mutableIntStateOf(todayCal.get(Calendar.DAY_OF_MONTH)) }
    var feedType by rememberSaveable { mutableStateOf("events") }
    var wikiLang by rememberSaveable { mutableStateOf("zh") }
    var eventKeyword by rememberSaveable { mutableStateOf("") }

    var events by remember { mutableStateOf<List<OnThisDayEvent>>(emptyList()) }
    var eventsLoading by remember { mutableStateOf(false) }
    var eventsError by remember { mutableStateOf<String?>(null) }

    val filteredEvents = remember(events, eventKeyword) {
        val q = eventKeyword.trim()
        if (q.isEmpty()) events
        else events.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.description.contains(q, ignoreCase = true) ||
                it.year.toString().contains(q)
        }
    }

    fun stepDay(delta: Int) {
        val c = Calendar.getInstance().apply {
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            add(Calendar.DAY_OF_YEAR, delta)
        }
        month = c.get(Calendar.MONTH) + 1
        day = c.get(Calendar.DAY_OF_MONTH)
    }

    fun openDatePicker() {
        DatePickerDialog(
            context,
            { _, _, m, d ->
                month = m + 1
                day = d
            },
            todayCal.get(Calendar.YEAR),
            month - 1,
            day
        ).show()
    }

    fun loadQuote(cat: String = selectedCat) {
        onRefreshConnectivity()
        scope.launch {
            quoteLoading = true
            quoteError = null
            repo.fetchHitokoto(cat).fold(
                onSuccess = { quote = it },
                onFailure = { quoteError = it.message ?: "获取一言失败" }
            )
            quoteLoading = false
        }
    }

    fun loadHistory(m: Int = month, d: Int = day, type: String = feedType, lang: String = wikiLang) {
        onRefreshConnectivity()
        scope.launch {
            eventsLoading = true
            eventsError = null
            repo.fetchOnThisDay(m, d, type, lang).fold(
                onSuccess = { events = it },
                onFailure = { eventsError = it.message ?: "获取历史今天失败" }
            )
            eventsLoading = false
        }
    }

    LaunchedEffect(isOnline) {
        if (isOnline && quote == null && !quoteLoading) loadQuote()
    }

    LaunchedEffect(isOnline, month, day, feedType, wikiLang) {
        if (isOnline) loadHistory(month, day, feedType, wikiLang)
    }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "每日一言与历史今天",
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
                        statusSubtitle = "支持 12 类一言、任意月日选择器、历史事件/名人诞生/逝世及中英文切换",
                        onRefresh = {
                            loadQuote()
                            loadHistory()
                        }
                    )
                }

                // Hitokoto Quote Card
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
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("每日一言", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                                }
                                Row {
                                    if (quote != null) {
                                        val q = quote!!
                                        val qPlaying = speechPlayer.isPlaying && speechPlayer.activeUtteranceId == "quote_tts"
                                        IconButton(
                                            onClick = {
                                                speechPlayer.speakText(
                                                    text = "${q.text}。出自 ${q.from}",
                                                    langCode = "zh-CN",
                                                    tagId = "quote_tts",
                                                    onNotice = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                                                )
                                            },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(
                                                imageVector = if (qPlaying) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                                contentDescription = if (qPlaying) "停止朗读" else "朗读一言",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                val full = "「${q.text}」—— ${q.from}"
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                cm.setPrimaryClip(ClipData.newPlainText("quote", full))
                                                scope.launch { snackbarHostState.showSnackbar("已复制金句") }
                                            },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "复制金句")
                                        }
                                    }
                                    IconButton(
                                        onClick = { loadQuote() },
                                        enabled = isOnline && !quoteLoading,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("digest_refresh_quote")
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = "换一句")
                                    }
                                }
                            }

                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                categories.forEach { (code, label) ->
                                    FilterChip(
                                        selected = selectedCat == code,
                                        onClick = {
                                            selectedCat = code
                                            if (isOnline) loadQuote(code)
                                        },
                                        label = { Text(label) }
                                    )
                                }
                            }

                            if (quoteLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                            } else if (quote != null) {
                                val q = quote!!
                                Text(
                                    text = "“${q.text}”",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium)
                                )
                                val authorPart = listOfNotNull(q.fromWho, "《${q.from}》").joinToString(" · ")
                                Text(
                                    text = "[${q.categoryLabel}] $authorPart",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else if (quoteError != null) {
                                OnlineErrorCard(quoteError!!)
                            }
                        }
                    }
                }

                // On This Day controls
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { stepDay(-1) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "前一天")
                                }
                                OutlinedButton(onClick = { openDatePicker() }) {
                                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("${month}月${day}日（点选日期）")
                                }
                                IconButton(onClick = { stepDay(1) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = "后一天")
                                }
                            }

                            val feedOptions = listOf("events" to "大事件", "births" to "名人诞生", "deaths" to "历史逝世")
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                feedOptions.forEachIndexed { idx, (key, label) ->
                                    SegmentedButton(
                                        selected = feedType == key,
                                        onClick = { feedType = key },
                                        shape = SegmentedButtonDefaults.itemShape(idx, feedOptions.size)
                                    ) {
                                        Text(label)
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = wikiLang == "zh",
                                    onClick = { wikiLang = "zh" },
                                    label = { Text("中文维基") }
                                )
                                FilterChip(
                                    selected = wikiLang == "en",
                                    onClick = { wikiLang = "en" },
                                    label = { Text("English Wiki") }
                                )
                            }

                            OutlinedTextField(
                                value = eventKeyword,
                                onValueChange = { eventKeyword = it },
                                placeholder = { Text("按年份或关键词筛选当前列表…") },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                if (eventsLoading) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("正在加载历史档案…", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                } else if (eventsError != null) {
                    item {
                        OnlineErrorCard(eventsError!!)
                        Spacer(modifier = Modifier.height(6.dp))
                        FilledTonalButton(
                            onClick = { loadHistory() },
                            enabled = isOnline,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("重试加载")
                        }
                    }
                } else {
                    items(filteredEvents) { event ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "${event.year}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    if (event.title.isNotBlank()) {
                                        Text(
                                            text = event.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                    }
                                    Text(
                                        text = event.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                val evTag = "hist_${event.year}_${event.title.hashCode()}"
                                val evPlaying = speechPlayer.isPlaying && speechPlayer.activeUtteranceId == evTag
                                IconButton(
                                    onClick = {
                                        speechPlayer.speakText(
                                            text = "${event.year}年，${event.title}，${event.description}",
                                            langCode = if (event.language == "en") "en" else "zh-CN",
                                            tagId = evTag,
                                            onNotice = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                                        )
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = if (evPlaying) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = "播报此事件",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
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
