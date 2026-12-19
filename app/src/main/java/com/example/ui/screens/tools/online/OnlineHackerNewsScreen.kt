package com.example.ui.screens.tools.online

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.network.HnCommentThread
import com.example.network.HnStoryItem
import com.example.network.OnlinePhase2Parsers
import com.example.network.OnlinePhase2Repository
import com.example.network.SafeUrlValidator
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentOrange
import com.example.util.rememberOnlineSpeechPlayer
import kotlinx.coroutines.launch

private enum class HnSortMode(val label: String) {
    DEFAULT("默认"),
    SCORE("高分"),
    COMMENTS("热议"),
    NEWEST("最新")
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun OnlineHackerNewsScreen(
    phase2Repo: OnlinePhase2Repository,
    bookmarks: List<HnStoryItem> = emptyList(),
    readIds: Set<Long> = emptySet(),
    onToggleBookmark: (HnStoryItem) -> Unit = {},
    onMarkRead: (Long) -> Unit = {},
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

    val boards = remember {
        listOf(
            "topstories" to "热门",
            "beststories" to "精选",
            "newstories" to "最新",
            "showstories" to "Show",
            "askstories" to "Ask",
            "bookmarks" to "收藏"
        )
    }
    var selectedBoard by rememberSaveable { mutableStateOf("topstories") }
    var sortMode by rememberSaveable { mutableStateOf(HnSortMode.DEFAULT) }
    var filterText by rememberSaveable { mutableStateOf("") }
    var stories by remember { mutableStateOf<List<HnStoryItem>>(emptyList()) }
    val threadsCache = remember { mutableStateMapOf<Long, List<HnCommentThread>>() }
    var loadingThreadsId by remember { mutableStateOf<Long?>(null) }
    var activeStory by remember { mutableStateOf<HnStoryItem?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var isLoadingMore by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val bookmarkIds = remember(bookmarks) { bookmarks.map { it.id }.toSet() }

    fun showTip(msg: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun openSafeUrl(rawUrl: String) {
        val safe = SafeUrlValidator.normalizeAndValidateHttpUrl(rawUrl).getOrNull()?.toString()
        if (safe != null) {
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safe))) }
        } else {
            showTip("链接未通过安全校验")
        }
    }

    fun copyLink(story: HnStoryItem) {
        val target = story.url ?: "https://news.ycombinator.com/item?id=${story.id}"
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("HN Link", target))
        showTip("已复制链接")
    }

    fun shareStory(story: HnStoryItem) {
        val target = story.url ?: "https://news.ycombinator.com/item?id=${story.id}"
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "${story.title}\n$target")
        }
        runCatching { context.startActivity(Intent.createChooser(shareIntent, "分享资讯")) }
    }

    fun loadStories(board: String = selectedBoard, append: Boolean = false) {
        if (board == "bookmarks") return
        onRefreshConnectivity()
        scope.launch {
            if (append) isLoadingMore = true else {
                isLoading = true
                errorMsg = null
            }
            val offset = if (append) stories.size else 0
            phase2Repo.fetchHackerNewsStories(board, limit = 20, offset = offset).fold(
                onSuccess = { fetched ->
                    stories = if (append) {
                        val existing = stories.map { it.id }.toSet()
                        stories + fetched.filterNot { it.id in existing }
                    } else {
                        fetched
                    }
                },
                onFailure = { errorMsg = it.message ?: "获取 Hacker News 榜单失败" }
            )
            isLoading = false
            isLoadingMore = false
        }
    }

    fun openReader(story: HnStoryItem) {
        activeStory = story
        onMarkRead(story.id)
        if (!threadsCache.containsKey(story.id) && story.kids.isNotEmpty() && isOnline) {
            loadingThreadsId = story.id
            scope.launch {
                val threads = phase2Repo.fetchHackerNewsCommentThreads(
                    kidIds = story.kids,
                    maxTop = 12,
                    maxRepliesPerTop = 3
                )
                threadsCache[story.id] = threads
                if (loadingThreadsId == story.id) loadingThreadsId = null
            }
        }
    }

    LaunchedEffect(isOnline) {
        if (isOnline && selectedBoard != "bookmarks" && stories.isEmpty() && !isLoading) {
            loadStories(selectedBoard)
        }
    }

    val displayedStories = remember(selectedBoard, stories, bookmarks, filterText, sortMode) {
        val base = if (selectedBoard == "bookmarks") bookmarks else stories
        val q = filterText.trim().lowercase()
        val filtered = if (q.isEmpty()) base else base.filter {
            it.title.lowercase().contains(q) ||
                it.by.lowercase().contains(q) ||
                OnlinePhase2Parsers.extractStoryDomain(it.url).orEmpty().contains(q)
        }
        when (sortMode) {
            HnSortMode.DEFAULT -> filtered
            HnSortMode.SCORE -> filtered.sortedByDescending { it.score }
            HnSortMode.COMMENTS -> filtered.sortedByDescending { it.descendants }
            HnSortMode.NEWEST -> filtered.sortedByDescending { it.timeSec }
        }
    }

    activeStory?.let { story ->
        val isSaved = story.id in bookmarkIds
        val domain = OnlinePhase2Parsers.extractStoryDomain(story.url) ?: "news.ycombinator.com"
        val timeLabel = OnlinePhase2Parsers.formatRelativeTimeZh(story.timeSec)
        val tagId = "hn_sheet_${story.id}"
        val isSpeaking = speechPlayer.isPlaying && speechPlayer.activeUtteranceId == tagId
        val threads = threadsCache[story.id]
        val isThreadsLoading = loadingThreadsId == story.id

        ModalBottomSheet(
            onDismissRequest = { activeStory = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 620.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = domain,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = listOf("▲ ${story.score}", "by ${story.by}", timeLabel)
                            .filter { it.isNotBlank() }.joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = story.title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )

                story.text?.let { body ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ) {
                        Text(
                            text = body,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            speechPlayer.speakText(
                                text = story.title + (story.text?.let { ". $it" } ?: ""),
                                langCode = "en",
                                tagId = tagId
                            ) { showTip(it) }
                        }
                    ) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isSpeaking) "停止朗读" else "朗读英文")
                    }
                    OutlinedButton(onClick = { onToggleBookmark(story) }) {
                        Icon(
                            imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isSaved) "已收藏" else "稍后读")
                    }
                    OutlinedButton(onClick = { copyLink(story) }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("复制")
                    }
                    OutlinedButton(onClick = { shareStory(story) }) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("分享")
                    }
                    Button(onClick = { openSafeUrl(story.url ?: "https://news.ycombinator.com/item?id=${story.id}") }) {
                        Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("打开原文")
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "精选讨论 (${story.descendants})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    TextButton(
                        onClick = { openSafeUrl("https://news.ycombinator.com/item?id=${story.id}") }
                    ) {
                        Text("HN 原帖")
                    }
                }

                when {
                    story.kids.isEmpty() -> Text(
                        text = "暂无评论",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    isThreadsLoading -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("正在加载嵌套讨论…", style = MaterialTheme.typography.bodySmall)
                    }
                    threads.isNullOrEmpty() -> Text(
                        text = if (isOnline) "暂未获取到有效评论" else "当前离线，无法加载评论",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    else -> threads.forEach { thread ->
                        HnCommentThreadCard(
                            thread = thread,
                            storyAuthor = story.by
                        )
                    }
                }
            }
        }
    }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "Hacker News",
                isFavorite = isFavorite,
                onBack = onBack,
                onToggleFavorite = onToggleFavorite,
                hapticEnabled = hapticEnabled,
                actions = {
                    if (selectedBoard != "bookmarks") {
                        IconButton(
                            onClick = { loadStories(selectedBoard) },
                            enabled = isOnline && !isLoading,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("hn_refresh_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "刷新榜单")
                        }
                    }
                }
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
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        boards.forEach { (key, label) ->
                            val chipText = if (key == "bookmarks" && bookmarks.isNotEmpty()) {
                                "$label (${bookmarks.size})"
                            } else {
                                label
                            }
                            FilterChip(
                                selected = selectedBoard == key,
                                onClick = {
                                    selectedBoard = key
                                    if (key != "bookmarks" && isOnline) {
                                        loadStories(key)
                                    }
                                },
                                label = { Text(chipText) },
                                modifier = Modifier.testTag("hn_board_$key")
                            )
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = filterText,
                        onValueChange = { filterText = it },
                        placeholder = { Text("筛选标题、作者或域名") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        trailingIcon = {
                            if (filterText.isNotEmpty()) {
                                IconButton(onClick = { filterText = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "清除筛选")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hn_filter_input")
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            HnSortMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = sortMode == mode,
                                    onClick = { sortMode = mode },
                                    label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                        if (speechPlayer.isPlaying) {
                            TextButton(onClick = { speechPlayer.stopAll() }) {
                                Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("停止")
                            }
                        }
                    }
                }

                if (selectedBoard != "bookmarks" && !isOnline) {
                    item {
                        OnlineStatusStrip(
                            isOnline = false,
                            statusSubtitle = "当前离线 · 切换至「收藏」可离线阅读已保存条目",
                            onRefresh = onRefreshConnectivity
                        )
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
                            Text("正在加载榜单…", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                if (errorMsg != null && selectedBoard != "bookmarks") {
                    item { OnlineErrorCard(errorMsg!!) }
                }

                if (displayedStories.isEmpty() && !isLoading) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (selectedBoard == "bookmarks") Icons.Rounded.BookmarkBorder else Icons.Rounded.Forum,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(34.dp)
                                )
                                Text(
                                    text = if (selectedBoard == "bookmarks") "还没有收藏的资讯" else "暂无匹配条目",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = if (selectedBoard == "bookmarks") "在任意榜单卡片点书签图标，即可离线稍后读" else "尝试清空筛选词或点击右上角刷新",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                itemsIndexed(displayedStories, key = { _, s -> s.id }) { idx, story ->
                    val isRead = story.id in readIds && selectedBoard != "bookmarks"
                    val isSaved = story.id in bookmarkIds
                    val domain = OnlinePhase2Parsers.extractStoryDomain(story.url)
                    val timeAgo = OnlinePhase2Parsers.formatRelativeTimeZh(story.timeSec)
                    val isHot = story.score >= 300 || story.descendants >= 100

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { openReader(story) }
                            .alpha(if (isRead) 0.68f else 1f)
                            .testTag("hn_story_${story.id}"),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "#${idx + 1}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (isHot) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = AccentOrange.copy(alpha = 0.14f)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Whatshot,
                                                    contentDescription = null,
                                                    tint = AccentOrange,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Text(
                                                    text = "热议",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = AccentOrange
                                                )
                                            }
                                        }
                                    }
                                    domain?.let {
                                        Text(
                                            text = it,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        onToggleBookmark(story)
                                        showTip(if (isSaved) "已移出稍后读" else "已收藏到稍后读")
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                        contentDescription = if (isSaved) "取消收藏" else "收藏稍后读",
                                        tint = if (isSaved) AccentAmber else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Text(
                                text = story.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = listOf("▲ ${story.score}", "💬 ${story.descendants}", story.by, timeAgo)
                                        .filter { it.isNotBlank() }.joinToString(" · "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (isRead) {
                                    Text(
                                        text = "已读",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                            }
                        }
                    }
                }

                if (selectedBoard != "bookmarks" && stories.isNotEmpty() && filterText.isBlank() && isOnline) {
                    item {
                        OutlinedButton(
                            onClick = { loadStories(selectedBoard, append = true) },
                            enabled = !isLoadingMore,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("hn_load_more_button")
                        ) {
                            if (isLoadingMore) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("正在加载更多…")
                            } else {
                                Text("加载更多资讯")
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(14.dp)) }
            }
        }
    }
}

@Composable
private fun HnCommentThreadCard(
    thread: HnCommentThread,
    storyAuthor: String
) {
    val c = thread.comment
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "@${c.by}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                if (c.by == storyAuthor) {
                    Text(
                        text = "楼主",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
                val ts = OnlinePhase2Parsers.formatRelativeTimeZh(c.timeSec)
                if (ts.isNotBlank()) {
                    Text(
                        text = ts,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(text = c.text, style = MaterialTheme.typography.bodySmall)

            if (thread.replies.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    thread.replies.forEach { reply ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .height(28.dp)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "@${reply.by}" + if (reply.by == storyAuthor) " · 楼主" else "",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = reply.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
