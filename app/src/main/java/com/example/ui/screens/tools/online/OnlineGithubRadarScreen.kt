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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.network.GithubReleaseInfo
import com.example.network.GithubRepoItem
import com.example.network.OnlineExtraRepository
import com.example.network.SafeUrlValidator
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.AccentAmber
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnlineGithubRadarScreen(
    extraRepo: OnlineExtraRepository,
    isOnline: Boolean,
    onRefreshConnectivity: () -> Unit,
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var query by rememberSaveable { mutableStateOf("jetpack compose") }
    var selectedLang by rememberSaveable { mutableStateOf("") }
    var selectedSort by rememberSaveable { mutableStateOf("stars") }
    var repos by remember { mutableStateOf<List<GithubRepoItem>>(emptyList()) }
    var selectedRelease by remember { mutableStateOf<GithubReleaseInfo?>(null) }
    var selectedReleaseRepo by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val langs = remember { listOf("" to "全部语言", "Kotlin" to "Kotlin", "Python" to "Python", "TypeScript" to "TS", "Rust" to "Rust", "Go" to "Go") }
    val sorts = remember { listOf("stars" to "星标最高", "forks" to "Fork最多", "updated" to "最近更新") }

    fun searchRepos() {
        onRefreshConnectivity()
        scope.launch {
            isLoading = true
            errorMsg = null
            selectedRelease = null
            extraRepo.searchGithubRepos(query, selectedLang, selectedSort).fold(
                onSuccess = {
                    repos = it
                    if (it.isEmpty()) errorMsg = "未找到匹配仓库"
                },
                onFailure = { errorMsg = it.message ?: "GitHub 检索失败（注意免登录每分钟有速率限制）" }
            )
            isLoading = false
        }
    }

    fun inspectRelease(fullName: String) {
        scope.launch {
            isLoading = true
            errorMsg = null
            selectedReleaseRepo = fullName
            extraRepo.fetchGithubLatestRelease(fullName).fold(
                onSuccess = { selectedRelease = it },
                onFailure = { errorMsg = it.message }
            )
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "GitHub 开源雷达",
                isFavorite = isFavorite,
                onBack = onBack,
                onToggleFavorite = onToggleFavorite,
                hapticEnabled = hapticEnabled
            )
        }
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
                        statusSubtitle = "使用 GitHub 公共免鉴权接口自由搜仓库、按语言与星标排序及查看 Release",
                        onRefresh = { onRefreshConnectivity() }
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
                                label = { Text("输入仓库关键词或技术栈") },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("github_search_input")
                            )

                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                langs.forEach { (key, label) ->
                                    FilterChip(
                                        selected = selectedLang == key,
                                        onClick = { selectedLang = key },
                                        label = { Text(label) }
                                    )
                                }
                            }

                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                sorts.forEach { (key, label) ->
                                    FilterChip(
                                        selected = selectedSort == key,
                                        onClick = { selectedSort = key },
                                        label = { Text(label) }
                                    )
                                }
                            }

                            Button(
                                onClick = { searchRepos() },
                                enabled = isOnline && !isLoading && query.isNotBlank(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("github_search_button")
                            ) {
                                Text(if (isLoading) "正在检索仓库…" else "搜索 GitHub 开源仓库")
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
                            Text("正在查询 GitHub 公共数据…", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                if (errorMsg != null) {
                    item { OnlineErrorCard(errorMsg!!) }
                }

                selectedRelease?.let { rel ->
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "${selectedReleaseRepo.orEmpty()} 最新版本 · ${rel.tagName}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text("发布时间：${rel.publishedAt} · ${rel.title}", style = MaterialTheme.typography.bodySmall)
                                if (rel.assetNames.isNotEmpty()) {
                                    Text(
                                        text = "附件产物：${rel.assetNames.take(5).joinToString(" · ")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                items(repos) { repoItem ->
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
                                    text = repoItem.fullName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Star, contentDescription = null, tint = AccentAmber, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("${repoItem.stars}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                }
                            }
                            Text(repoItem.description, style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = listOfNotNull(
                                    repoItem.language,
                                    repoItem.licenseName,
                                    "Fork ${repoItem.forks}"
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { inspectRelease(repoItem.fullName) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.NewReleases, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("查看 Release")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val valid = SafeUrlValidator.normalizeAndValidateHttpUrl(repoItem.htmlUrl)
                                        if (valid.isSuccess) {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, Uri.parse(valid.getOrThrow().toString()))
                                                )
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("浏览器打开")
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
