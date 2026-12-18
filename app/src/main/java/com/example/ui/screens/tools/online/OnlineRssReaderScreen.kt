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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.getValue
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
import com.example.network.OnlinePhase2Repository
import com.example.network.RssArticleItem
import com.example.network.RssFeedSource
import com.example.network.SafeUrlValidator
import com.example.ui.components.ToolTopAppBar
import com.example.util.rememberOnlineSpeechPlayer
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnlineRssReaderScreen(
    phase2Repo: OnlinePhase2Repository,
    feeds: List<RssFeedSource>,
    onAddFeed: (title: String, url: String) -> Unit,
    onRemoveFeed: (id: String) -> Unit,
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

    var selectedFeedUrl by rememberSaveable { mutableStateOf(feeds.firstOrNull()?.url ?: "") }
    var customTitle by rememberSaveable { mutableStateOf("") }
    var customUrl by rememberSaveable { mutableStateOf("") }
    var articles by remember { mutableStateOf<List<RssArticleItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val activeFeed = feeds.find { it.url == selectedFeedUrl } ?: feeds.firstOrNull()

    fun loadFeed(feedUrl: String) {
        onRefreshConnectivity()
        scope.launch {
            isLoading = true
            errorMsg = null
            phase2Repo.fetchRssFeed(feedUrl).fold(
                onSuccess = { articles = it },
                onFailure = { errorMsg = it.message ?: "订阅源解析失败" }
            )
            isLoading = false
        }
    }

    fun detectTextLang(text: String): String =
        if (text.any { it.code in 0x4E00..0x9FFF }) "zh-CN" else "en"

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "RSS / Atom 订阅阅读",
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
                        statusSubtitle = "支持 RSS 2.0 & Atom 订阅源本地持久化、纯净排版与双语语音听读",
                        onRefresh = {
                            if (isOnline && activeFeed != null) loadFeed(activeFeed.url)
                            else onRefreshConnectivity()
                        }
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
                            Text("已订阅频道（点击即抓取）：", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                feeds.forEach { feed ->
                                    FilterChip(
                                        selected = activeFeed?.url == feed.url,
                                        onClick = {
                                            selectedFeedUrl = feed.url
                                            if (isOnline) loadFeed(feed.url)
                                        },
                                        label = { Text(feed.title) }
                                    )
                                }
                            }

                            if (activeFeed != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = { loadFeed(activeFeed.url) },
                                        enabled = isOnline && !isLoading,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("rss_load_button")
                                    ) {
                                        Icon(Icons.Rounded.RssFeed, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (isLoading) "正在拉取订阅…" else "读取：${activeFeed.title}")
                                    }
                                    if (feeds.size > 1) {
                                        IconButton(
                                            onClick = {
                                                onRemoveFeed(activeFeed.id)
                                                val next = feeds.firstOrNull { it.id != activeFeed.id }
                                                selectedFeedUrl = next?.url.orEmpty()
                                            },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "移除此订阅源")
                                        }
                                    }
                                }
                            }

                            SpeechSpeedStrip(
                                speechRate = speechPlayer.speechRate,
                                isPlaying = speechPlayer.isPlaying,
                                onRateChange = { speechPlayer.speechRate = it },
                                onStopAll = { speechPlayer.stopAll() }
                            )
                        }
                    }
                }

                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("添加自定义 RSS / Atom 订阅源", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            OutlinedTextField(
                                value = customTitle,
                                onValueChange = { customTitle = it },
                                label = { Text("订阅名称（可选，如 少数派）") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = customUrl,
                                onValueChange = { customUrl = it },
                                label = { Text("RSS / Atom Feed 地址 (https://...)") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("rss_custom_url_input")
                            )
                            FilledTonalButton(
                                onClick = {
                                    val valid = SafeUrlValidator.normalizeAndValidateHttpUrl(customUrl).getOrElse { err ->
                                        errorMsg = err.message
                                        return@FilledTonalButton
                                    }.toString()
                                    onAddFeed(customTitle, valid)
                                    selectedFeedUrl = valid
                                    customTitle = ""
                                    customUrl = ""
                                    if (isOnline) loadFeed(valid)
                                },
                                enabled = customUrl.isNotBlank(),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("保存并订阅该源")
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
                            Text("正在解析 XML 订阅条目…", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                if (errorMsg != null) {
                    item { OnlineErrorCard(errorMsg!!) }
                }

                itemsIndexed(articles) { idx, article ->
                    val speakTag = "rss_art_$idx"
                    val isSpeaking = speechPlayer.isPlaying && speechPlayer.activeUtteranceId == speakTag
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
                                val meta = listOfNotNull(
                                    article.author?.takeIf { it.isNotBlank() },
                                    article.pubDate.takeIf { it.isNotBlank() }
                                ).joinToString(" · ")
                                Text(
                                    text = meta.ifBlank { "RSS 文章" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Row {
                                    IconButton(
                                        onClick = {
                                            val text = "${article.title}. ${article.summary}"
                                            speechPlayer.speakText(text, detectTextLang(text), speakTag) { msg ->
                                                scope.launch { snackbarHostState.showSnackbar(msg) }
                                            }
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                            contentDescription = if (isSpeaking) "停止朗读" else "语音听读",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    if (article.link.isNotBlank()) {
                                        IconButton(
                                            onClick = {
                                                val safe = SafeUrlValidator.normalizeAndValidateHttpUrl(article.link).getOrNull()?.toString()
                                                if (safe != null) {
                                                    runCatching {
                                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safe)))
                                                    }
                                                }
                                            },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Rounded.OpenInBrowser, contentDescription = "打开原文")
                                        }
                                    }
                                }
                            }
                            Text(article.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            if (article.summary.isNotBlank()) {
                                Text(article.summary, style = MaterialTheme.typography.bodySmall, maxLines = 4)
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }
}
