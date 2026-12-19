package com.example.ui.screens.tools.online

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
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
    val durationMs: Long
)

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
    var pickedTracks by remember { mutableStateOf<List<LocalAudioTrack>>(emptyList()) }
    var isScanning by remember { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFolder by rememberSaveable { mutableStateOf("全部") }

    fun scanNow() {
        scope.launch {
            isScanning = true
            tracks = scanDeviceAudio(context)
            isScanning = false
            if (tracks.isEmpty()) {
                onShowMessage("未扫描到本地音乐文件，可点击「选择文件」手动导入播放")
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
            onShowMessage("未授予音频权限，仍可通过「选择文件」免权限播放本地音乐")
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
                    artist = "手动选择音频",
                    album = "本地文件",
                    folderName = "手动导入",
                    uriString = uri.toString(),
                    durationMs = 0L
                )
            }
            pickedTracks = (imported + pickedTracks).distinctBy { it.uriString }
            val queue = imported.map { tr ->
                AudioQueueItem(
                    id = tr.id,
                    title = tr.title,
                    subtitle = tr.artist,
                    streamUrl = tr.uriString,
                    sourceLabel = "本地音乐",
                    isLive = false,
                    durationHintMs = tr.durationMs
                )
            }
            BackgroundMediaController.playQueue(context, queue, 0, onShowMessage)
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
    val folders by remember(allTracks) {
        derivedStateOf { listOf("全部") + allTracks.map { it.folderName }.distinct().take(12) }
    }
    val filteredTracks by remember(allTracks, searchQuery, selectedFolder) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            allTracks.filter { tr ->
                val folderOk = selectedFolder == "全部" || tr.folderName == selectedFolder
                val queryOk = q.isEmpty() ||
                    tr.title.lowercase().contains(q) ||
                    tr.artist.lowercase().contains(q) ||
                    tr.album.lowercase().contains(q)
                folderOk && queryOk
            }
        }
    }

    fun playList(list: List<LocalAudioTrack>, startIndex: Int) {
        if (list.isEmpty()) return
        val queue = list.map { tr ->
            AudioQueueItem(
                id = tr.id,
                title = tr.title,
                subtitle = "${tr.artist} · ${tr.album}",
                streamUrl = tr.uriString,
                sourceLabel = "本地音乐",
                isLive = false,
                durationHintMs = tr.durationMs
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
                            Icon(
                                imageVector = Icons.Rounded.LibraryMusic,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "本地无损音乐库 (${allTracks.size})",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "支持 MP3 / FLAC / M4A / WAV / OGG，零网络秒开",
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
                        if (!hasPermission) {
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
                        } else if (filteredTracks.isNotEmpty()) {
                            Button(
                                onClick = { playList(filteredTracks, 0) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("local_music_play_all")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("全部播放")
                            }
                        }
                        FilledTonalButton(
                            onClick = { docPicker.launch(arrayOf("audio/*")) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("local_music_pick_files")
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("选择文件")
                        }
                    }

                    if (allTracks.isNotEmpty()) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = { Text("搜索歌名、歌手或专辑") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("local_music_search_input")
                        )
                        if (folders.size > 2) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                folders.forEach { folder ->
                                    FilterChip(
                                        selected = selectedFolder == folder,
                                        onClick = { selectedFolder = folder },
                                        label = { Text(folder) }
                                    )
                                }
                            }
                        }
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
                            text = if (!hasPermission) "授权扫描本地音乐，或直接选择音频文件播放" else "未找到匹配的本地音频",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!hasPermission) {
                            OutlinedButton(onClick = { docPicker.launch(arrayOf("audio/*")) }) {
                                Text("免权限选择音频文件")
                            }
                        }
                    }
                }
            }
        }

        itemsIndexed(filteredTracks, key = { _, it -> it.id }) { idx, tr ->
            val isCurrent = mediaState.activeUtteranceId == tr.id
            val isPlayingThis = isCurrent && (mediaState.isPlaying || mediaState.isBuffering)
            val durText = OnlineAudioParsers.formatDurationMs(tr.durationMs)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { playList(filteredTracks, idx) },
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
                        .padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val meta = listOfNotNull(
                            tr.artist,
                            tr.folderName.takeIf { it.isNotBlank() },
                            durText.takeIf { tr.durationMs > 0L }
                        ).joinToString(" · ")
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    FilledTonalIconButton(onClick = { playList(filteredTracks, idx) }) {
                        Icon(
                            imageVector = if (isPlayingThis) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlayingThis) "暂停歌曲" else "播放歌曲",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(76.dp)) }
    }
}
