package com.example.ui.screens.tools.online

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.audio.AudioLibraryPrefs
import com.example.audio.LocalArtworkCache
import com.example.audio.SavedImportedTrack
import com.example.network.OnlineAudioParsers
import com.example.service.AudioQueueItem
import com.example.service.BackgroundMediaController
import com.example.service.BackgroundMediaUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class LocalAudioTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val folderName: String,
    val uriString: String,
    val durationMs: Long,
    val isManualImport: Boolean = false
)

private enum class LocalTrackSort(val label: String) {
    TITLE("按歌名"),
    ARTIST("按歌手"),
    DURATION("按时长")
}

private fun requiredAudioPermission(): String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

private suspend fun scanDeviceAudio(context: Context): List<LocalAudioTrack> =
    withContext(Dispatchers.IO) {
        val result = mutableListOf<LocalAudioTrack>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }
        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.DURATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.RELATIVE_PATH)
            } else {
                add(MediaStore.Audio.Media.DATA)
            }
        }.toTypedArray()

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= 10000"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        runCatching {
            context.contentResolver.query(collection, projection, selection, null, sortOrder)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val pathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                } else {
                    cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                }

                while (cursor.moveToNext()) {
                    val mediaId = cursor.getLong(idCol)
                    val title = cursor.getString(titleCol).orEmpty().ifBlank { "未知曲目" }
                    val rawArtist = cursor.getString(artistCol).orEmpty()
                    val artist = if (rawArtist.isBlank() || rawArtist == "<unknown>") "未知歌手" else rawArtist
                    val rawAlbum = cursor.getString(albumCol).orEmpty()
                    val album = if (rawAlbum.isBlank() || rawAlbum == "<unknown>") "本地音乐" else rawAlbum
                    val durMs = cursor.getLong(durCol).coerceAtLeast(0L)
                    val rawPath = if (pathCol >= 0) cursor.getString(pathCol).orEmpty() else ""
                    val folder = rawPath
                        .trim('/')
                        .substringBeforeLast('/', missingDelimiterValue = rawPath.trim('/'))
                        .substringAfterLast('/')
                        .ifBlank { "Music" }
                    val contentUri = ContentUris.withAppendedId(collection, mediaId)
                    result.add(
                        LocalAudioTrack(
                            id = "local_$mediaId",
                            title = title,
                            artist = artist,
                            album = album,
                            folderName = folder,
                            uriString = contentUri.toString(),
                            durationMs = durMs
                        )
                    )
                    if (result.size >= 500) break
                }
            }
        }
        result
    }

private fun resolveDisplayName(context: Context, uri: Uri): String {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()?.substringBeforeLast('.')?.takeIf { it.isNotBlank() } ?: "已选音频文件"
}

private fun LocalAudioTrack.toQueueItem(): AudioQueueItem = AudioQueueItem(
    id = id,
    title = title,
    subtitle = "$artist · $album",
    streamUrl = uriString,
    sourceLabel = "本地音乐",
    isLive = false,
    durationHintMs = durationMs
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LocalMusicTab(
    mediaState: BackgroundMediaUiState,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val perm = remember { requiredAudioPermission() }

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
        )
    }
    var tracks by remember { mutableStateOf<List<LocalAudioTrack>>(emptyList()) }
    var pickedTracks by remember {
        mutableStateOf(
            AudioLibraryPrefs.loadImportedTracks(context).map { saved ->
                LocalAudioTrack(
                    id = saved.id,
                    title = saved.title,
                    artist = saved.artist,
                    album = saved.album,
                    folderName = saved.folderName,
                    uriString = saved.uriString,
                    durationMs = saved.durationMs,
                    isManualImport = true
                )
            }
        )
    }
    var isScanning by remember { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf("全部") }
    var sortMode by rememberSaveable { mutableStateOf(LocalTrackSort.TITLE) }

    fun persistPicked(list: List<LocalAudioTrack>) {
        pickedTracks = list
        AudioLibraryPrefs.saveImportedTracks(
            context,
            list.map {
                SavedImportedTrack(
                    id = it.id,
                    title = it.title,
                    artist = it.artist,
                    album = it.album,
                    folderName = it.folderName,
                    uriString = it.uriString,
                    durationMs = it.durationMs
                )
            }
        )
    }

    fun scanNow() {
        scope.launch {
            isScanning = true
            tracks = scanDeviceAudio(context)
            isScanning = false
            if (tracks.isEmpty()) {
                onShowMessage("未扫描到本地音乐文件，可点击「导入音频」手动添加")
            }
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (granted) {
            scanNow()
        } else {
            onShowMessage("未授予音频权限，仍可通过「导入音频」免权限永久播放")
        }
    }

    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            val imported = uris.mapIndexed { idx, uri ->
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                LocalAudioTrack(
                    id = "picked_${uri.toString().hashCode()}_$idx",
                    title = resolveDisplayName(context, uri),
                    artist = "本地导入音频",
                    album = "手动导入",
                    folderName = "手动导入",
                    uriString = uri.toString(),
                    durationMs = 0L,
                    isManualImport = true
                )
            }
            persistPicked((imported + pickedTracks).distinctBy { it.uriString })
            BackgroundMediaController.playQueue(context, imported.map { it.toQueueItem() }, 0, onShowMessage)
            onShowMessage("已导入 ${imported.size} 首并保存至本地列表")
        }
    }

    LaunchedEffect(hasPermission) {
        if (hasPermission && tracks.isEmpty()) {
            scanNow()
        }
    }

    val allTracks by remember(tracks, pickedTracks) {
        derivedStateOf { (pickedTracks + tracks).distinctBy { it.uriString } }
    }
    val likedCount by remember(allTracks, mediaState.likedIds) {
        derivedStateOf { allTracks.count { it.id in mediaState.likedIds } }
    }
    val folders by remember(allTracks) {
        derivedStateOf { allTracks.map { it.folderName }.distinct().take(10) }
    }
    val filteredTracks by remember(allTracks, searchQuery, selectedFilter, sortMode, mediaState.likedIds, mediaState.recentIds) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            val base = when (selectedFilter) {
                "我喜欢" -> allTracks.filter { it.id in mediaState.likedIds }
                "最近播放" -> {
                    val map = allTracks.associateBy { it.id }
                    mediaState.recentIds.mapNotNull { map[it] }
                }
                "全部" -> allTracks
                else -> allTracks.filter { it.folderName == selectedFilter }
            }
            val searched = if (q.isEmpty()) base else base.filter { tr ->
                tr.title.lowercase().contains(q) ||
                    tr.artist.lowercase().contains(q) ||
                    tr.album.lowercase().contains(q)
            }
            when {
                selectedFilter == "最近播放" -> searched
                sortMode == LocalTrackSort.TITLE -> searched.sortedBy { it.title.lowercase() }
                sortMode == LocalTrackSort.ARTIST -> searched.sortedBy { it.artist.lowercase() }
                else -> searched.sortedByDescending { it.durationMs }
            }
        }
    }

    fun playList(list: List<LocalAudioTrack>, startIndex: Int, shuffleFirst: Boolean = false) {
        if (list.isEmpty()) return
        val queue = list.map { it.toQueueItem() }
        if (shuffleFirst) {
            if (!BackgroundMediaController.state.value.isShuffle) {
                BackgroundMediaController.toggleShuffle()
            }
            BackgroundMediaController.playQueue(context, queue, list.indices.random(), onShowMessage)
        } else {
            BackgroundMediaController.playQueue(context, queue, startIndex, onShowMessage)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Summary Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    MaterialTheme.colorScheme.surface
                                )
                            )
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LibraryMusic,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "我的本地音乐库",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                                )
                                Text(
                                    text = "${allTracks.size} 首曲目 · ${likedCount} 首喜欢 · 支持无损 FLAC",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (hasPermission) {
                            IconButton(onClick = { scanNow() }) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "重新扫描本地音乐")
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (filteredTracks.isNotEmpty()) {
                            Button(
                                onClick = { playList(filteredTracks, 0) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("local_music_play_all")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("播放全部", maxLines = 1)
                            }
                            FilledTonalButton(
                                onClick = { playList(filteredTracks, 0, shuffleFirst = true) },
                                modifier = Modifier.testTag("local_music_shuffle_all")
                            ) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = "随机播放", modifier = Modifier.size(18.dp))
                            }
                        } else if (!hasPermission) {
                            Button(
                                onClick = { permLauncher.launch(perm) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("local_music_scan_button")
                            ) {
                                Icon(Icons.Rounded.LibraryMusic, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("扫描曲库")
                            }
                        }
                        FilledTonalButton(
                            onClick = { docPicker.launch(arrayOf("audio/*")) },
                            modifier = Modifier
                                .then(if (filteredTracks.isEmpty()) Modifier.weight(1f) else Modifier)
                                .testTag("local_music_pick_files")
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("导入", maxLines = 1)
                        }
                    }

                    if (allTracks.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("搜索歌名、歌手或专辑") },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("local_music_search_input")
                            )
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        val next = when (sortMode) {
                                            LocalTrackSort.TITLE -> LocalTrackSort.ARTIST
                                            LocalTrackSort.ARTIST -> LocalTrackSort.DURATION
                                            LocalTrackSort.DURATION -> LocalTrackSort.TITLE
                                        }
                                        sortMode = next
                                        onShowMessage("已切换为${next.label}排序")
                                    }
                                    .padding(horizontal = 10.dp, vertical = 14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Sort,
                                        contentDescription = "切换排序",
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = sortMode.label.removePrefix("按"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Collection & Folder Filter Carousel
        if (allTracks.isNotEmpty()) {
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val quickFilters = listOf("全部", "我喜欢", "最近播放") + folders.filterNot { it in setOf("全部", "我喜欢", "最近播放") }
                    items(quickFilters) { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            leadingIcon = when (filter) {
                                "我喜欢" -> {
                                    { Icon(Icons.Rounded.Favorite, contentDescription = null, modifier = Modifier.size(15.dp)) }
                                }
                                "最近播放" -> {
                                    { Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(15.dp)) }
                                }
                                else -> null
                            },
                            label = { Text(filter) }
                        )
                    }
                }
            }
        }

        if (isScanning) {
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
                    Text("正在扫描设备音频文件…", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        if (!isScanning && filteredTracks.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = when {
                                selectedFilter == "我喜欢" -> "还没有收藏的本地歌曲，点右侧红心即可加入"
                                selectedFilter == "最近播放" -> "暂无最近播放记录"
                                !hasPermission -> "授权扫描本地音乐，或直接导入音频文件（自动记住列表）"
                                else -> "未找到匹配的本地音频"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!hasPermission && selectedFilter == "全部") {
                            OutlinedButton(onClick = { docPicker.launch(arrayOf("audio/*")) }) {
                                Text("免权限导入音频文件")
                            }
                        }
                    }
                }
            }
        }

        itemsIndexed(filteredTracks, key = { _, it -> it.id }) { idx, tr ->
            val isCurrent = mediaState.activeUtteranceId == tr.id
            val isPlayingThis = isCurrent && (mediaState.isPlaying || mediaState.isBuffering)
            val isLiked = tr.id in mediaState.likedIds
            val durText = OnlineAudioParsers.formatDurationMs(tr.durationMs)
            var menuOpen by remember { mutableStateOf(false) }

            LocalTrackRowCard(
                track = tr,
                isCurrent = isCurrent,
                isPlaying = isPlayingThis,
                isLiked = isLiked,
                durationText = durText,
                onClick = { playList(filteredTracks, idx) },
                onToggleLike = {
                    val nowLiked = BackgroundMediaController.toggleLikeTrack(context, tr.id)
                    onShowMessage(if (nowLiked) "已加入我喜欢" else "已取消喜欢")
                },
                menuOpen = menuOpen,
                onMenuOpenChange = { menuOpen = it },
                onPlayNext = {
                    BackgroundMediaController.playNextInQueue(tr.toQueueItem())
                    onShowMessage("已设为下一首播放：${tr.title}")
                },
                onRemoveImported = if (tr.isManualImport) {
                    {
                        persistPicked(pickedTracks.filterNot { it.id == tr.id })
                        onShowMessage("已从导入列表移除")
                    }
                } else null
            )
        }

        item { Spacer(modifier = Modifier.height(84.dp)) }
    }
}

@Composable
private fun LocalTrackRowCard(
    track: LocalAudioTrack,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isLiked: Boolean,
    durationText: String,
    onClick: () -> Unit,
    onToggleLike: () -> Unit,
    menuOpen: Boolean,
    onMenuOpenChange: (Boolean) -> Unit,
    onPlayNext: () -> Unit,
    onRemoveImported: (() -> Unit)?
) {
    val context = LocalContext.current
    var artBitmap by remember(track.uriString) {
        mutableStateOf<Bitmap?>(LocalArtworkCache.getCachedBitmap(track.uriString))
    }
    val (seedP, seedA) = remember(track.id) { LocalArtworkCache.paletteForSeed(track.id + track.title) }

    LaunchedEffect(track.uriString) {
        if (artBitmap == null) {
            val visual = LocalArtworkCache.loadVisual(context, track.uriString, track.id + track.title)
            artBitmap = visual.bitmap
        }
    }

    val imageBitmap = remember(artBitmap) { artBitmap?.asImageBitmap() }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = if (isCurrent) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (isCurrent) 1.2.dp else 0.6.dp,
            color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 2.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Album Art Thumbnail
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(listOf(Color(seedP), Color(seedA)))),
                contentAlignment = Alignment.Center
            ) {
                if (imageBitmap != null) {
                    Image(
                        bitmap = imageBitmap,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(22.dp)
                    )
                }
                if (isCurrent) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.42f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.Pause,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.SemiBold
                    ),
                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                val meta = listOfNotNull(
                    track.artist,
                    track.folderName.takeIf { it.isNotBlank() && it != track.artist },
                    durationText.takeIf { track.durationMs > 0L }
                ).joinToString(" · ")
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(onClick = onToggleLike) {
                Icon(
                    imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (isLiked) "取消喜欢" else "喜欢歌曲",
                    tint = if (isLiked) Color(0xFFE94D77) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(20.dp)
                )
            }

            Box {
                IconButton(onClick = { onMenuOpenChange(true) }) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "更多操作",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { onMenuOpenChange(false) }
                ) {
                    DropdownMenuItem(
                        text = { Text("下一首播放") },
                        leadingIcon = { Icon(Icons.Rounded.PlaylistPlay, contentDescription = null) },
                        onClick = {
                            onMenuOpenChange(false)
                            onPlayNext()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (isLiked) "取消喜欢" else "加入我喜欢") },
                        leadingIcon = {
                            Icon(
                                if (isLiked) Icons.Rounded.FavoriteBorder else Icons.Rounded.Favorite,
                                contentDescription = null
                            )
                        },
                        onClick = {
                            onMenuOpenChange(false)
                            onToggleLike()
                        }
                    )
                    if (onRemoveImported != null) {
                        DropdownMenuItem(
                            text = { Text("移出导入列表") },
                            onClick = {
                                onMenuOpenChange(false)
                                onRemoveImported()
                            }
                        )
                    }
                }
            }
        }
    }
}
