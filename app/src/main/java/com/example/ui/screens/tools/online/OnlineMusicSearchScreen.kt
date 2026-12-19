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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.network.MusicTrackItem
import com.example.network.OnlineAudioRepository
import com.example.network.OnlinePhase2Repository
import com.example.network.PodcastShowItem
import com.example.network.RadioStationItem
import com.example.service.AudioQueueItem
import com.example.service.BackgroundMediaController
import com.example.ui.components.ToolTopAppBar
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnlineMusicSearchScreen(
    phase2Repo: OnlinePhase2Repository,
    audioRepo: OnlineAudioRepository,
    favoriteRadioStations: List<RadioStationItem>,
    subscribedPodcasts: List<PodcastShowItem>,
    onToggleFavoriteRadio: (RadioStationItem) -> Unit,
    onToggleSubscribePodcast: (PodcastShowItem) -> Unit,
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
    val mediaState by BackgroundMediaController.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        BackgroundMediaController.ensureLibraryPrefsLoaded(context)
    }

    var activeTab by rememberSaveable { mutableIntStateOf(0) }

    fun showMessage(msg: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    val tabs = remember {
        listOf(
            Triple(0, "本地", Icons.Rounded.LibraryMusic) to "audio_tab_local",
            Triple(1, "电台", Icons.Rounded.Radio) to "audio_tab_radio",
            Triple(2, "播客", Icons.Rounded.Podcasts) to "audio_tab_podcast",
            Triple(3, "试听", Icons.Rounded.MusicNote) to "audio_tab_itunes"
        )
    }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "音频播放器 · 电台",
                isFavorite = isFavorite,
                onBack = onBack,
                onToggleFavorite = onToggleFavorite,
                hapticEnabled = hapticEnabled
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    tabs.forEach { (tabInfo, tag) ->
                        val (idx, label, icon) = tabInfo
                        val selected = activeTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.surface else Color.Transparent
                                )
                                .clickable { activeTab = idx }
                                .padding(vertical = 10.dp)
                                .testTag(tag),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.TopCenter
            ) {
                when (activeTab) {
                    0 -> LocalMusicTab(
                        mediaState = mediaState,
                        onShowMessage = ::showMessage
                    )
                    1 -> RadioBrowserTab(
                        audioRepo = audioRepo,
                        mediaState = mediaState,
                        favoriteStations = favoriteRadioStations,
                        onToggleFavoriteStation = onToggleFavoriteRadio,
                        isOnline = isOnline,
                        onRefreshConnectivity = onRefreshConnectivity,
                        onShowMessage = ::showMessage
                    )
                    2 -> PodcastPlayerTab(
                        audioRepo = audioRepo,
                        mediaState = mediaState,
                        subscribedShows = subscribedPodcasts,
                        onToggleSubscribe = onToggleSubscribePodcast,
                        isOnline = isOnline,
                        onRefreshConnectivity = onRefreshConnectivity,
                        onShowMessage = ::showMessage
                    )
                    else -> ItunesPreviewTab(
                        phase2Repo = phase2Repo,
                        isOnline = isOnline,
                        onRefreshConnectivity = onRefreshConnectivity,
                        onShowMessage = ::showMessage
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ItunesPreviewTab(
    phase2Repo: OnlinePhase2Repository,
    isOnline: Boolean,
    onRefreshConnectivity: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val mediaState by BackgroundMediaController.state.collectAsStateWithLifecycle()

    val regions = remember { listOf("cn" to "中国区", "us" to "美国区", "jp" to "日本区", "gb" to "英国区") }
    var country by rememberSaveable { mutableStateOf("cn") }
    var query by rememberSaveable { mutableStateOf("周杰伦") }
    var tracks by remember { mutableStateOf<List<MusicTrackItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun searchMusic(q: String = query) {
        onRefreshConnectivity()
        scope.launch {
            isLoading = true
            errorMsg = null
            phase2Repo.searchItunesTracks(q, country).fold(
                onSuccess = {
                    tracks = it
                    if (it.isEmpty()) errorMsg = "未搜索到相关曲目或暂无可试听音频"
                },
                onFailure = { errorMsg = it.message ?: "曲库检索失败" }
            )
            isLoading = false
        }
    }

    fun playPreviewAt(index: Int) {
        val playable = tracks.filter { !it.previewUrl.isNullOrBlank() }
        val target = tracks.getOrNull(index) ?: return
        if (target.previewUrl.isNullOrBlank()) {
            onShowMessage("该曲目暂未提供官方试听流")
            return
        }
        val queue = playable.map { tr ->
            AudioQueueItem(
                id = "itunes_${tr.previewUrl.hashCode()}",
                title = tr.trackName,
                subtitle = "${tr.artistName} · 《${tr.albumName}》",
                streamUrl = tr.previewUrl!!,
                sourceLabel = "iTunes 30秒试听",
                isLive = false,
                durationHintMs = 30_000L
            )
        }
        val qIdx = playable.indexOfFirst { it.previewUrl == target.previewUrl }.coerceAtLeast(0)
        BackgroundMediaController.playQueue(context, queue, qIdx, onShowMessage)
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
                statusSubtitle = "iTunes 公开曲库元数据检索（因版权限制官方仅提供 30 秒原声试听，如需完整长听请切换至「全球电台」或「完整播客」）",
                onRefresh = onRefreshConnectivity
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
                        label = { Text("输入歌手名、歌名或专辑关键字") },
                        leadingIcon = { Icon(Icons.Rounded.MusicNote, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("music_query_input")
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
                        listOf("周杰伦", "陈奕迅", "Taylor Swift", "Joe Hisaishi", "Coldplay").forEach { hot ->
                            AssistChip(
                                onClick = {
                                    query = hot
                                    if (isOnline) searchMusic(hot)
                                },
                                label = { Text(hot) }
                            )
                        }
                    }

                    Button(
                        onClick = { searchMusic() },
                        enabled = isOnline && !isLoading && query.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("music_search_button")
                    ) {
                        Text(if (isLoading) "正在检索曲库…" else "搜索曲目与试听")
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
                    Text("正在从 iTunes 曲库拉取…", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        if (errorMsg != null) {
            item { OnlineErrorCard(errorMsg!!) }
        }

        itemsIndexed(tracks) { idx, track ->
            val tagId = "itunes_${track.previewUrl?.hashCode() ?: idx}"
            val isCurrent = mediaState.activeUtteranceId == tagId
            val isPlayingThis = isCurrent && (mediaState.isPlaying || mediaState.isBuffering)
            val mins = track.durationSec / 60
            val secs = track.durationSec % 60
            val durText = if (track.durationSec > 0) String.format("%d:%02d", mins, secs) else "-"

            Surface(
                modifier = Modifier.fillMaxWidth(),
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
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(track.trackName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text(
                            text = "${track.artistName} · 《${track.albumName}》",
                            style = MaterialTheme.typography.bodySmall
                        )
                        val meta = listOfNotNull(
                            track.genre,
                            track.releaseYear,
                            "原曲 $durText · 官方 30s 试听"
                        ).joinToString(" · ")
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    FilledTonalIconButton(onClick = { playPreviewAt(idx) }) {
                        Icon(
                            imageVector = if (isPlayingThis) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlayingThis) "暂停试听" else "试听 30 秒片段",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(76.dp)) }
    }
}
