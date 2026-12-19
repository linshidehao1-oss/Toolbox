package com.example.ui.screens.tools.online

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.network.OnlineAudioParsers
import com.example.network.OnlineAudioRepository
import com.example.network.PodcastEpisodeItem
import com.example.network.PodcastShowItem
import com.example.network.RadioStationItem
import com.example.service.AudioQueueItem
import com.example.service.BackgroundMediaController
import com.example.service.BackgroundMediaUiState
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RadioBrowserTab(
    audioRepo: OnlineAudioRepository,
    mediaState: BackgroundMediaUiState,
    favoriteStations: List<RadioStationItem>,
    onToggleFavoriteStation: (RadioStationItem) -> Unit,
    isOnline: Boolean,
    onRefreshConnectivity: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val countries = remember {
        listOf(
            "" to "全球",
            "CN" to "中国",
            "TW" to "台湾",
            "HK" to "香港",
            "JP" to "日本",
            "US" to "美国",
            "GB" to "英国",
            "DE" to "德国"
        )
    }
    val tags = remember {
        listOf(
            "" to "全部",
            "pop" to "流行",
            "lofi" to "Lo-Fi",
            "classical" to "古典",
            "jazz" to "爵士",
            "ambient" to "白噪音/氛围",
            "news" to "新闻",
            "rock" to "摇滚"
        )
    }

    var query by rememberSaveable { mutableStateOf("") }
    var selectedCountry by rememberSaveable { mutableStateOf("CN") }
    var selectedTag by rememberSaveable { mutableStateOf("") }
    var stations by remember { mutableStateOf<List<RadioStationItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var autoLoadedOnce by rememberSaveable { mutableStateOf(false) }

    fun loadStations(
        q: String = query,
        country: String = selectedCountry,
        tag: String = selectedTag
    ) {
        onRefreshConnectivity()
        scope.launch {
            isLoading = true
            errorMsg = null
            audioRepo.searchRadioStations(q, country, tag, limit = 30).fold(
                onSuccess = {
                    stations = it
                    if (it.isEmpty()) errorMsg = "未找到匹配且可用的在线电台，试试换个国家或流派"
                },
                onFailure = { errorMsg = it.message ?: "电台目录拉取失败" }
            )
            isLoading = false
        }
    }

    LaunchedEffect(isOnline) {
        if (isOnline && !autoLoadedOnce && stations.isEmpty()) {
            autoLoadedOnce = true
            loadStations()
        }
    }

    fun playStationList(list: List<RadioStationItem>, startIndex: Int) {
        val queue = list.map { st ->
            AudioQueueItem(
                id = "radio_${st.id}",
                title = st.name,
                subtitle = listOfNotNull(
                    st.country.takeIf { it.isNotBlank() },
                    st.codec.takeIf { it.isNotBlank() }?.let { c ->
                        if (st.bitrateKbps > 0) "$c ${st.bitrateKbps}k" else c
                    }
                ).joinToString(" · ").ifBlank { "全球免费电台" },
                streamUrl = st.streamUrl,
                sourceLabel = "电台直播",
                isLive = true
            )
        }
        BackgroundMediaController.playQueue(context, queue, startIndex, onShowMessage)
    }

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
                statusSubtitle = "全球免费电台直播（免 Key）· 点选下方氛围场景即刻开听，熄屏不断流",
                onRefresh = onRefreshConnectivity
            )
        }

        // Curated Radio Mood Carousel
        item {
            val moodPresets = remember {
                listOf(
                    RadioMoodCard("lofi", "深夜 Lo-Fi", "放松 / 学习", Color(0xFF4338CA), Color(0xFF7C3AED)),
                    RadioMoodCard("classical", "古典专注", "钢琴 / 交响", Color(0xFF0F766E), Color(0xFF14B8A6)),
                    RadioMoodCard("jazz", "咖啡爵士", "微醺 / 轻摇", Color(0xFF9A3412), Color(0xFFEA580C)),
                    RadioMoodCard("ambient", "自然白噪", "助眠 / 冥想", Color(0xFF1E3A8A), Color(0xFF3B82F6)),
                    RadioMoodCard("news", "国际新闻", "实时资讯", Color(0xFF334155), Color(0xFF64748B)),
                    RadioMoodCard("pop", "流行热播", "全球金曲", Color(0xFF9D174D), Color(0xFFEC4899))
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "精选氛围电台",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(moodPresets) { mood ->
                        val active = selectedTag == mood.tag
                        Box(
                            modifier = Modifier
                                .width(136.dp)
                                .height(74.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Brush.linearGradient(listOf(mood.startColor, mood.endColor)))
                                .clickable {
                                    selectedTag = mood.tag
                                    selectedCountry = ""
                                    query = ""
                                    if (isOnline) loadStations("", "", mood.tag)
                                    else onShowMessage("请先开启网络连接")
                                }
                                .padding(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.align(Alignment.BottomStart),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = mood.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White,
                                    maxLines = 1
                                )
                                Text(
                                    text = mood.subtitle,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = Color.White.copy(alpha = 0.82f),
                                    maxLines = 1
                                )
                            }
                            if (active) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (favoriteStations.isNotEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "我收藏的电台 (${favoriteStations.size})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        favoriteStations.forEachIndexed { idx, fav ->
                            val isActive = mediaState.activeUtteranceId == "radio_${fav.id}" &&
                                (mediaState.isPlaying || mediaState.isBuffering)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { playStationList(favoriteStations, idx) }
                                    .padding(vertical = 4.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isActive) Icons.Rounded.GraphicEq else Icons.Rounded.Radio,
                                    contentDescription = null,
                                    tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = fav.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val sub = listOf(fav.country, fav.tags).filter { it.isNotBlank() }.joinToString(" · ")
                                    if (sub.isNotBlank()) {
                                        Text(
                                            text = sub,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                IconButton(onClick = { onToggleFavoriteStation(fav) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Favorite,
                                        contentDescription = "取消收藏电台",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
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
                        value = query,
                        onValueChange = { query = it },
                        label = { Text("搜索电台名称（可留空按地区浏览）") },
                        leadingIcon = { Icon(Icons.Rounded.Radio, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("radio_query_input")
                    )

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        countries.forEach { (code, label) ->
                            FilterChip(
                                selected = selectedCountry == code,
                                onClick = {
                                    selectedCountry = code
                                    if (isOnline) loadStations(query, code, selectedTag)
                                },
                                label = { Text(label) }
                            )
                        }
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        tags.forEach { (tag, label) ->
                            FilterChip(
                                selected = selectedTag == tag,
                                onClick = {
                                    selectedTag = tag
                                    if (isOnline) loadStations(query, selectedCountry, tag)
                                },
                                label = { Text(label) }
                            )
                        }
                    }

                    Button(
                        onClick = { loadStations() },
                        enabled = isOnline && !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("radio_search_button")
                    ) {
                        Text(if (isLoading) "正在拉取在线电台…" else "探索 / 筛选全球电台")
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
                    Text("正在从 Radio Browser 获取直播源…", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        if (errorMsg != null) {
            item { OnlineErrorCard(errorMsg!!) }
        }

        itemsIndexed(stations, key = { _, it -> it.id }) { idx, st ->
            val queueId = "radio_${st.id}"
            val isCurrent = mediaState.activeUtteranceId == queueId
            val isPlayingThis = isCurrent && (mediaState.isPlaying || mediaState.isBuffering)
            val isFav = favoriteStations.any { it.id == st.id || it.streamUrl == st.streamUrl }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { playStationList(stations, idx) },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (isCurrent) 1.2.dp else 0.6.dp,
                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = st.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val meta = listOfNotNull(
                            st.country.takeIf { it.isNotBlank() },
                            st.codec.takeIf { it.isNotBlank() }?.let { c ->
                                if (st.bitrateKbps > 0) "$c · ${st.bitrateKbps}kbps" else c
                            },
                            st.tags.takeIf { it.isNotBlank() }
                        ).joinToString(" · ")
                        Text(
                            text = meta.ifBlank { "在线免费直播流" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(onClick = { onToggleFavoriteStation(st) }) {
                        Icon(
                            imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (isFav) "取消收藏" else "收藏电台",
                            tint = if (isFav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    FilledTonalIconButton(onClick = { playStationList(stations, idx) }) {
                        Icon(
                            imageVector = if (isPlayingThis) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlayingThis) "暂停电台" else "收听电台",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(76.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PodcastPlayerTab(
    audioRepo: OnlineAudioRepository,
    mediaState: BackgroundMediaUiState,
    subscribedShows: List<PodcastShowItem>,
    onToggleSubscribe: (PodcastShowItem) -> Unit,
    isOnline: Boolean,
    onRefreshConnectivity: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val regions = remember { listOf("cn" to "中国区", "us" to "美国区", "jp" to "日本区", "gb" to "英国区") }
    var country by rememberSaveable { mutableStateOf("cn") }
    var query by rememberSaveable { mutableStateOf("科技") }
    var shows by remember { mutableStateOf<List<PodcastShowItem>>(emptyList()) }
    var selectedShow by remember { mutableStateOf<PodcastShowItem?>(null) }
    var episodes by remember { mutableStateOf<List<PodcastEpisodeItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showAddRssDialog by remember { mutableStateOf(false) }
    var customRssUrl by remember { mutableStateOf("") }
    var customRssTitle by remember { mutableStateOf("") }

    fun searchShows(q: String = query, reg: String = country) {
        onRefreshConnectivity()
        selectedShow = null
        scope.launch {
            isLoading = true
            errorMsg = null
            audioRepo.searchPodcastShows(q, reg).fold(
                onSuccess = {
                    shows = it
                    if (it.isEmpty()) errorMsg = "未搜索到相关播客节目"
                },
                onFailure = { errorMsg = it.message ?: "播客搜索失败" }
            )
            isLoading = false
        }
    }

    fun openShowEpisodes(show: PodcastShowItem) {
        onRefreshConnectivity()
        selectedShow = show
        episodes = emptyList()
        scope.launch {
            isLoading = true
            errorMsg = null
            audioRepo.fetchPodcastEpisodes(show.feedUrl, show.title).fold(
                onSuccess = { (resolvedTitle, list) ->
                    if (show.title.isBlank() || show.title == "自定义播客") {
                        selectedShow = show.copy(title = resolvedTitle)
                    }
                    episodes = list
                    if (list.isEmpty()) errorMsg = "该播客 RSS 中未解析到可播放的音频单集"
                },
                onFailure = { errorMsg = it.message ?: "加载播客单集失败" }
            )
            isLoading = false
        }
    }

    fun playEpisodeQueue(list: List<PodcastEpisodeItem>, startIndex: Int) {
        val queue = list.map { ep ->
            AudioQueueItem(
                id = ep.id,
                title = ep.title,
                subtitle = listOf(ep.showTitle, ep.pubDate).filter { it.isNotBlank() }.joinToString(" · "),
                streamUrl = ep.audioUrl,
                sourceLabel = "完整播客",
                isLive = false,
                durationHintMs = ep.durationSec * 1000L,
                description = ep.summary
            )
        }
        BackgroundMediaController.playQueue(context, queue, startIndex, onShowMessage)
    }

    if (showAddRssDialog) {
        AlertDialog(
            onDismissRequest = { showAddRssDialog = false },
            title = { Text("添加自定义播客 RSS") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = customRssTitle,
                        onValueChange = { customRssTitle = it },
                        label = { Text("节目标题（可选）") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = customRssUrl,
                        onValueChange = { customRssUrl = it },
                        label = { Text("播客 RSS 地址 (https://...)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val url = customRssUrl.trim()
                        if (url.startsWith("http")) {
                            val show = PodcastShowItem(
                                id = "rss_${url.hashCode()}",
                                title = customRssTitle.trim().ifBlank { "自定义播客" },
                                author = "自定义 RSS 源",
                                feedUrl = url,
                                genre = "Podcast"
                            )
                            onToggleSubscribe(show)
                            showAddRssDialog = false
                            customRssUrl = ""
                            customRssTitle = ""
                            openShowEpisodes(show)
                        } else {
                            onShowMessage("请输入有效的 http/https 播客 RSS 地址")
                        }
                    }
                ) {
                    Text("加载并订阅")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddRssDialog = false }) { Text("取消") }
            }
        )
    }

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
                statusSubtitle = "检索全球免费播客并解析 RSS 完整音频流，支持进度拖动、倍速与睡眠定时",
                onRefresh = onRefreshConnectivity
            )
        }

        val activeShow = selectedShow
        if (activeShow != null) {
            item {
                val isSub = subscribedShows.any { it.feedUrl == activeShow.feedUrl }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { selectedShow = null; errorMsg = null }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "返回节目列表"
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeShow.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = activeShow.author,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        IconButton(onClick = { onToggleSubscribe(activeShow) }) {
                            Icon(
                                imageVector = if (isSub) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = if (isSub) "取消订阅" else "订阅播客",
                                tint = MaterialTheme.colorScheme.primary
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
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("正在解析播客 RSS 单集…", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (errorMsg != null) {
                item { OnlineErrorCard(errorMsg!!) }
            }

            itemsIndexed(episodes, key = { _, it -> it.id }) { idx, ep ->
                val isCurrent = mediaState.activeUtteranceId == ep.id
                val isPlayingThis = isCurrent && (mediaState.isPlaying || mediaState.isBuffering)
                val durStr = OnlineAudioParsers.formatDurationSec(ep.durationSec)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { playEpisodeQueue(episodes, idx) },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (isCurrent) 1.2.dp else 0.6.dp,
                        color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = ep.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            val meta = listOf(ep.pubDate, durStr.takeIf { it.isNotBlank() }?.let { "完整时长 $it" }.orEmpty())
                                .filter { it.isNotBlank() }
                                .joinToString(" · ")
                            if (meta.isNotBlank()) {
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (ep.summary.isNotBlank()) {
                                Text(
                                    text = ep.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        FilledTonalIconButton(onClick = { playEpisodeQueue(episodes, idx) }) {
                            Icon(
                                imageVector = if (isPlayingThis) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlayingThis) "暂停单集" else "播放完整单集",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        } else {
            if (subscribedShows.isNotEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bookmark,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "我的订阅播客 (${subscribedShows.size})",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                            subscribedShows.forEach { show ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { openShowEpisodes(show) }
                                        .padding(vertical = 4.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Podcasts,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(show.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(show.author, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                    }
                                    IconButton(onClick = { onToggleSubscribe(show) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Bookmark,
                                            contentDescription = "取消订阅",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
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
                            value = query,
                            onValueChange = { query = it },
                            label = { Text("搜索播客名称、主播或话题") },
                            leadingIcon = { Icon(Icons.Rounded.Podcasts, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("podcast_query_input")
                        )

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            regions.forEach { (code, label) ->
                                FilterChip(
                                    selected = country == code,
                                    onClick = { country = code },
                                    label = { Text(label) }
                                )
                            }
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("科技", "历史", "商业", "新闻", "英语", "心理学").forEach { hot ->
                                AssistChip(
                                    onClick = {
                                        query = hot
                                        if (isOnline) searchShows(hot, country)
                                    },
                                    label = { Text(hot) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { searchShows() },
                                enabled = isOnline && !isLoading && query.isNotBlank(),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("podcast_search_button")
                            ) {
                                Text(if (isLoading) "正在检索…" else "搜索播客节目")
                            }
                            OutlinedButton(
                                onClick = { showAddRssDialog = true },
                                modifier = Modifier.testTag("podcast_add_rss_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("RSS")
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
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("正在检索播客目录…", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (errorMsg != null) {
                item { OnlineErrorCard(errorMsg!!) }
            }

            itemsIndexed(shows, key = { _, it -> it.id }) { _, show ->
                val isSub = subscribedShows.any { it.feedUrl == show.feedUrl }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { openShowEpisodes(show) },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RssFeed,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = show.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val meta = listOfNotNull(
                                show.author,
                                show.genre.takeIf { it.isNotBlank() },
                                show.episodeCount.takeIf { it > 0 }?.let { "${it} 期" }
                            ).joinToString(" · ")
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { onToggleSubscribe(show) }) {
                            Icon(
                                imageVector = if (isSub) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = if (isSub) "取消订阅" else "订阅播客",
                                tint = if (isSub) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(84.dp)) }
    }
}

private data class RadioMoodCard(
    val tag: String,
    val title: String,
    val subtitle: String,
    val startColor: Color,
    val endColor: Color
)
