package com.example.ui.screens.tools.online

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.network.AcademicPaperItem
import com.example.network.ArxivPaperItem
import com.example.network.BookSearchItem
import com.example.network.OnlineExtraRepository
import com.example.network.OnlinePhase2Repository
import com.example.network.SafeUrlValidator
import com.example.ui.components.ToolTopAppBar
import com.example.util.rememberOnlineSpeechPlayer
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnlineBookIsbnScreen(
    extraRepo: OnlineExtraRepository,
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

    var activeTab by rememberSaveable { mutableIntStateOf(0) }
    var query by rememberSaveable { mutableStateOf("Clean Code") }
    var arxivCategory by rememberSaveable { mutableStateOf("") }
    var books by remember { mutableStateOf<List<BookSearchItem>>(emptyList()) }
    var papers by remember { mutableStateOf<List<AcademicPaperItem>>(emptyList()) }
    var arxivPapers by remember { mutableStateOf<List<ArxivPaperItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val arxivCategories = remember {
        listOf("" to "全领域", "cs.AI" to "人工智能", "cs.SE" to "软件工程", "math" to "数学", "physics" to "物理")
    }

    fun search() {
        onRefreshConnectivity()
        scope.launch {
            isLoading = true
            errorMsg = null
            when (activeTab) {
                0 -> extraRepo.searchBooks(query).fold(
                    onSuccess = {
                        books = it
                        if (it.isEmpty()) errorMsg = "未搜索到相关图书，可尝试英文书名、作者或 ISBN"
                    },
                    onFailure = { errorMsg = it.message ?: "图书检索失败" }
                )
                1 -> extraRepo.searchPapers(query).fold(
                    onSuccess = {
                        papers = it
                        if (it.isEmpty()) errorMsg = "未搜索到相关学术论文或 DOI"
                    },
                    onFailure = { errorMsg = it.message ?: "文献检索失败" }
                )
                else -> phase2Repo.searchArxivPapers(query, arxivCategory).fold(
                    onSuccess = {
                        arxivPapers = it
                        if (it.isEmpty()) errorMsg = "未在 arXiv 找到相关预印本论文"
                    },
                    onFailure = { errorMsg = it.message ?: "arXiv 检索失败" }
                )
            }
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "图书 ISBN 与文献检索",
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
                        statusSubtitle = "免密钥接入 Open Library 书目、Crossref DOI 与 arXiv 预印本（支持摘要朗读）",
                        onRefresh = { onRefreshConnectivity() }
                    )
                }

                item {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        listOf("图书/ISBN", "Crossref", "arXiv 预印本").forEachIndexed { idx, label ->
                            SegmentedButton(
                                selected = activeTab == idx,
                                onClick = {
                                    activeTab = idx
                                    errorMsg = null
                                    if (idx == 2 && query == "Clean Code") {
                                        query = "transformer"
                                    }
                                },
                                shape = SegmentedButtonDefaults.itemShape(idx, 3)
                            ) {
                                Text(label, maxLines = 1)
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
                                label = {
                                    Text(
                                        when (activeTab) {
                                            0 -> "输入书名、作者名或 10/13 位 ISBN"
                                            1 -> "输入论文标题、关键词或 DOI 号"
                                            else -> "输入 arXiv 英文检索词（如 llm, diffusion）"
                                        }
                                    )
                                },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("book_search_input")
                            )

                            if (activeTab == 2) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    arxivCategories.forEach { (code, label) ->
                                        FilterChip(
                                            selected = arxivCategory == code,
                                            onClick = { arxivCategory = code },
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
                            }

                            Button(
                                onClick = { search() },
                                enabled = isOnline && !isLoading && query.isNotBlank(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("book_search_button")
                            ) {
                                Text(
                                    when {
                                        isLoading -> "正在检索…"
                                        activeTab == 0 -> "检索图书"
                                        activeTab == 1 -> "检索 Crossref 文献"
                                        else -> "检索 arXiv 预印本"
                                    }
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
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("正在查询开源文献库…", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                if (errorMsg != null) {
                    item { OnlineErrorCard(errorMsg!!) }
                }

                when (activeTab) {
                    0 -> items(books) { book ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(book.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text("作者：${book.authors}", style = MaterialTheme.typography.bodySmall)
                                    val meta = listOfNotNull(
                                        book.firstPublishYear?.let { "首版 $it" },
                                        book.publisher,
                                        book.isbn?.let { "ISBN $it" }
                                    ).joinToString(" · ")
                                    if (meta.isNotBlank()) {
                                        Text(meta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        val cite = "${book.authors}. ${book.title}" + (book.isbn?.let { " (ISBN: $it)" } ?: "")
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("book", cite))
                                        scope.launch { snackbarHostState.showSnackbar("已复制书目信息") }
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "复制书目")
                                }
                            }
                        }
                    }

                    1 -> items(papers) { paper ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(paper.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text("作者：${paper.authors}", style = MaterialTheme.typography.bodySmall)
                                    val meta = listOfNotNull(
                                        paper.year?.toString(),
                                        paper.containerTitle,
                                        paper.doi?.let { "DOI: $it" }
                                    ).joinToString(" · ")
                                    if (meta.isNotBlank()) {
                                        Text(meta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        val cite = "${paper.authors} (${paper.year ?: "-"}). ${paper.title}. DOI: ${paper.doi.orEmpty()}"
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("paper", cite))
                                        scope.launch { snackbarHostState.showSnackbar("已复制文献引用") }
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "复制引用")
                                }
                            }
                        }
                    }

                    else -> items(arxivPapers, key = { it.id }) { item ->
                        val speakTag = "arxiv_${item.id}"
                        val isSpeakingThis = speechPlayer.isPlaying && speechPlayer.activeUtteranceId == speakTag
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
                                        text = "${item.published} · ${item.primaryCategory ?: "arXiv"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Row {
                                        IconButton(
                                            onClick = {
                                                speechPlayer.speakText(
                                                    text = "${item.title}. ${item.summary}",
                                                    langCode = "en",
                                                    tagId = speakTag
                                                ) { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                                            },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(
                                                imageVector = if (isSpeakingThis) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                                contentDescription = if (isSpeakingThis) "停止朗读摘要" else "朗读英文摘要",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        if (!item.pdfUrl.isNullOrBlank()) {
                                            IconButton(
                                                onClick = {
                                                    val safe = SafeUrlValidator.normalizeAndValidateHttpUrl(item.pdfUrl).getOrNull()?.toString()
                                                    if (safe != null) {
                                                        runCatching {
                                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safe)))
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(Icons.Rounded.OpenInBrowser, contentDescription = "打开 PDF")
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                val cite = "${item.authors} (${item.published}). ${item.title}. arXiv:${item.id}"
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                cm.setPrimaryClip(ClipData.newPlainText("arxiv", cite))
                                                scope.launch { snackbarHostState.showSnackbar("已复制 arXiv 引用") }
                                            },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "复制引用")
                                        }
                                    }
                                }
                                Text(item.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text("作者：${item.authors}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(item.summary, style = MaterialTheme.typography.bodySmall, maxLines = 5)
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }
}
