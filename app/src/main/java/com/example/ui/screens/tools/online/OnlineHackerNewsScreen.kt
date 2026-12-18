package com.example.ui.screens.tools.online

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.network.HnCommentItem
import com.example.network.HnStoryItem
import com.example.network.OnlinePhase2Repository
import com.example.network.SafeUrlValidator
import com.example.ui.components.ToolTopAppBar
import com.example.util.rememberOnlineSpeechPlayer
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnlineHackerNewsScreen(
    phase2Repo: OnlinePhase2Repository,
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
            "topstories" to "Top 热门",
            "beststories" to "Best 精选",
            "newstories" to "New 最新",
            "showstories" to "Show HN",
            "askstories" to "Ask HN"
        )
    }
    var selectedBoard by rememberSaveable { mutableStateOf("topstories") }
    var stories by remember { mutableStateOf<List<HnStoryItem>>(emptyList()) }
    val commentsMap = remember { mutableStateMapOf<Long, List<HnCommentItem>>() }
    val commentsLoading = remember { mutableStateMapOf<Long, Boolean>() }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun loadStories(board: String = selectedBoard) {
        onRefreshConnectivity()
        scope.launch {
            isLoading = true
            errorMsg = null
            commentsMap.clear()
            phase2Repo.fetchHackerNewsStories(board, limit = 20).fold(
                onSuccess = { stories = it },
                onFailure = { errorMsg = it.message ?: "获取 Hacker News 热榜失败" }
            )
            isLoading = false
        }
    }

    fun loadComments(story: HnStoryItem) {
        if (commentsMap.containsKey(story.id)) {
            commentsMap.remove(story.id)
            return
        }
        scope.launch {
            commentsLoading[story.id] = true
            commentsMap[story.id] = phase2Repo.fetchHackerNewsComments(story.kids)
            commentsLoading[story.id] = false
        }
    }

    LaunchedEffect(isOnline) {
        if (isOnline && stories.isEmpty() && !isLoading) {
            loadStories(selectedBoard)
        }
    }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "Hacker News 科技热榜",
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
                        statusSubtitle = "直连 YC 官方开放接口：五大榜单、热门评论展开与英文标题朗读",
                        onRefresh = { if (isOnline) loadStories(selectedBoard) else onRefreshConnectivity() }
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
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                boards.forEach { (key, label) ->
                                    FilterChip(
                                        selected = selectedBoard == key,
                                        onClick = {
                                            selectedBoard = key
                                            if (isOnline) loadStories(key)
                                        },
                                        label = { Text(label) }
                                    )
                                }
                            }

                            SpeechSpeedStrip(
                                speechRate = speechPlayer.speechRate,
                                isPlaying = speechPlayer.isPlaying,
                                onRateChange = { speechPlayer.speechRate = it },
                                onStopAll = { speechPlayer.stopAll() }
                            )

                            Button(
                                onClick = { loadStories(selectedBoard) },
                                enabled = isOnline && !isLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("hn_refresh_button")
                            ) {
                                Text(if (isLoading) "正在拉取榜单…" else "刷新当前榜单")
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
                            Text("正在并发拉取 Top Stories…", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                if (errorMsg != null) {
                    item { OnlineErrorCard(errorMsg!!) }
                }

                items(stories, key = { it.id }) { story ->
                    val tagId = "hn_${story.id}"
                    val isSpeaking = speechPlayer.isPlaying && speechPlayer.activeUtteranceId == tagId
                    val expandedComments = commentsMap[story.id]
                    val loadingComments = commentsLoading[story.id] == true

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "▲ ${story.score} · by ${story.by}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row {
                                    IconButton(
                                        onClick = {
                                            speechPlayer.speakText(
                                                text = story.title + (story.text?.let { ". $it" } ?: ""),
                                                langCode = "en",
                                                tagId = tagId
                                            ) { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                            contentDescription = if (isSpeaking) "停止朗读" else "朗读英文",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    val openTarget = story.url ?: "https://news.ycombinator.com/item?id=${story.id}"
                                    IconButton(
                                        onClick = {
                                            val safe = SafeUrlValidator.normalizeAndValidateHttpUrl(openTarget).getOrNull()?.toString()
                                            if (safe != null) {
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safe)))
                                                }
                                            }
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Rounded.OpenInBrowser, contentDescription = "浏览器打开")
                                    }
                                }
                            }

                            Text(story.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))

                            story.text?.let { body ->
                                Text(body, style = MaterialTheme.typography.bodySmall, maxLines = 4)
                            }

                            if (story.kids.isNotEmpty()) {
                                TextButton(
                                    onClick = { loadComments(story) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Rounded.Forum, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        when {
                                            loadingComments -> "正在加载热门评论…"
                                            expandedComments != null -> "收起评论 (${expandedComments.size})"
                                            else -> "查看热门评论 (${story.descendants})"
                                        }
                                    )
                                }
                            }

                            if (expandedComments != null) {
                                expandedComments.take(6).forEach { c ->
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(
                                                text = "@${c.by}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(c.text, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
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
