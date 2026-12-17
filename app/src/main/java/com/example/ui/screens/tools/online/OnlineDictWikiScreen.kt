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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import com.example.network.DictLookupResult
import com.example.network.OnlineToolkitRepository
import com.example.network.SafeUrlValidator
import com.example.network.TranslateLanguages
import com.example.network.TranslateResult
import com.example.network.WikiSummaryResult
import com.example.ui.components.CopyableResultCard
import com.example.ui.components.ToolTopAppBar
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnlineDictWikiScreen(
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

    var activeTab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = remember { listOf("多语翻译", "英文词典", "维基百科") }

    // Tab 0: Free 25+ Language Translator
    var sourceLangCode by rememberSaveable { mutableStateOf("zh-CN") }
    var targetLangCode by rememberSaveable { mutableStateOf("en") }
    var showSrcLangPicker by remember { mutableStateOf(false) }
    var showDstLangPicker by remember { mutableStateOf(false) }
    var translateInput by rememberSaveable { mutableStateOf("开源自由、纯离线工具与网络助手") }
    var translateResult by remember { mutableStateOf<TranslateResult?>(null) }

    // Tab 1: English Dictionary
    var wordInput by rememberSaveable { mutableStateOf("serendipity") }
    var dictResult by remember { mutableStateOf<DictLookupResult?>(null) }

    // Tab 2: Multi-language Wikipedia + Live OpenSearch Suggestions
    val wikiLangs = remember { listOf("zh" to "中文", "en" to "English", "ja" to "日本語", "fr" to "Français", "de" to "Deutsch") }
    var wikiLang by rememberSaveable { mutableStateOf("zh") }
    var wikiInput by rememberSaveable { mutableStateOf("Android") }
    var wikiSuggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    var wikiResult by remember { mutableStateOf<WikiSummaryResult?>(null) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val langPickerOptions = remember {
        TranslateLanguages.map { PickerOption(it.code, it.label, "语言代码 ${it.code}") }
    }

    if (showSrcLangPicker) {
        SearchableOptionDialog(
            title = "选择源语言（共 ${langPickerOptions.size} 种）",
            searchPlaceholder = "搜索语言名称或代码（如 ja、法语、泰语）",
            options = langPickerOptions,
            selectedKey = sourceLangCode,
            onSelect = { sourceLangCode = it.key },
            onDismiss = { showSrcLangPicker = false }
        )
    }

    if (showDstLangPicker) {
        SearchableOptionDialog(
            title = "选择目标语言（共 ${langPickerOptions.size} 种）",
            searchPlaceholder = "搜索语言名称或代码（如 ko、德语、西班牙）",
            options = langPickerOptions,
            selectedKey = targetLangCode,
            onSelect = { targetLangCode = it.key },
            onDismiss = { showDstLangPicker = false }
        )
    }

    fun executeLookup(overrideWikiTitle: String? = null) {
        onRefreshConnectivity()
        scope.launch {
            isLoading = true
            errorMsg = null
            when (activeTab) {
                0 -> repo.translateText(translateInput, "$sourceLangCode|$targetLangCode").fold(
                    onSuccess = { translateResult = it },
                    onFailure = { errorMsg = it.message ?: "翻译失败" }
                )
                1 -> repo.lookupEnglishWord(wordInput).fold(
                    onSuccess = { dictResult = it },
                    onFailure = { errorMsg = it.message ?: "查询失败" }
                )
                2 -> {
                    val q = overrideWikiTitle ?: wikiInput
                    if (overrideWikiTitle == null) {
                        wikiSuggestions = repo.searchWikipediaTitles(q, wikiLang).getOrDefault(emptyList())
                    }
                    repo.lookupWikipedia(q, wikiLang).fold(
                        onSuccess = { wikiResult = it },
                        onFailure = { errorMsg = it.message ?: "百科查询失败" }
                    )
                }
            }
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "词典翻译与百科",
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
                        statusSubtitle = "25+语种自由组合互译 · 英文词典例句 · 5语维基实时候选联想",
                        onRefresh = { onRefreshConnectivity() }
                    )
                }

                item {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        tabs.forEachIndexed { index, title ->
                            SegmentedButton(
                                selected = activeTab == index,
                                onClick = {
                                    activeTab = index
                                    errorMsg = null
                                },
                                shape = SegmentedButtonDefaults.itemShape(index, tabs.size),
                                modifier = Modifier.testTag("dict_tab_$index")
                            ) {
                                Text(title)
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
                            when (activeTab) {
                                0 -> {
                                    val srcLabel = TranslateLanguages.firstOrNull { it.code == sourceLangCode }?.label ?: sourceLangCode
                                    val dstLabel = TranslateLanguages.firstOrNull { it.code == targetLangCode }?.label ?: targetLangCode
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        SelectorDropdownBox(
                                            label = "源语言 (搜索)",
                                            selectedText = srcLabel,
                                            onClick = { showSrcLangPicker = true },
                                            modifier = Modifier.weight(1f)
                                        )
                                        FilledTonalIconButton(
                                            onClick = {
                                                val tmp = sourceLangCode
                                                sourceLangCode = targetLangCode
                                                targetLangCode = tmp
                                            },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Rounded.SwapHoriz, contentDescription = "互换语言")
                                        }
                                        SelectorDropdownBox(
                                            label = "目标语言 (搜索)",
                                            selectedText = dstLabel,
                                            onClick = { showDstLangPicker = true },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    OutlinedTextField(
                                        value = translateInput,
                                        onValueChange = { translateInput = it },
                                        label = { Text("输入待翻译内容（单次上限 450 字）") },
                                        minLines = 3,
                                        maxLines = 6,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("dict_translate_input")
                                    )
                                }

                                1 -> {
                                    OutlinedTextField(
                                        value = wordInput,
                                        onValueChange = { wordInput = it },
                                        label = { Text("输入任意英文单词查询音标、释义与例句") },
                                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("dict_word_input")
                                    )
                                }

                                2 -> {
                                    OutlinedTextField(
                                        value = wikiInput,
                                        onValueChange = { wikiInput = it },
                                        label = { Text("输入百科关键词（自动联想相关词条）") },
                                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("dict_wiki_input")
                                    )
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        wikiLangs.forEach { (code, label) ->
                                            FilterChip(
                                                selected = wikiLang == code,
                                                onClick = { wikiLang = code },
                                                label = { Text(label) }
                                            )
                                        }
                                    }
                                    if (wikiSuggestions.isNotEmpty()) {
                                        Text("相关词条建议（点击直接查阅）：", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            wikiSuggestions.forEach { title ->
                                                AssistChip(
                                                    onClick = {
                                                        wikiInput = title
                                                        executeLookup(overrideWikiTitle = title)
                                                    },
                                                    label = { Text(title) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = { executeLookup() },
                                enabled = isOnline && !isLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dict_execute_button")
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                Text(
                                    when {
                                        isLoading -> "正在查询…"
                                        activeTab == 0 -> "立即翻译"
                                        activeTab == 1 -> "查询英文词典"
                                        else -> "检索维基百科"
                                    }
                                )
                            }
                        }
                    }
                }

                if (errorMsg != null) {
                    item { OnlineErrorCard(errorMsg!!) }
                }

                when (activeTab) {
                    0 -> translateResult?.let { tr ->
                        item {
                            CopyableResultCard(
                                label = "翻译结果 (${tr.langPair})",
                                value = tr.translatedText,
                                onCopy = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("translation", tr.translatedText))
                                    scope.launch { snackbarHostState.showSnackbar("已复制译文") }
                                }
                            )
                        }
                    }

                    1 -> dictResult?.let { dict ->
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
                                        Column {
                                            Text(dict.word, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
                                            if (!dict.phonetic.isNullOrBlank()) {
                                                Text(dict.phonetic, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val summary = buildString {
                                                    append(dict.word)
                                                    dict.phonetic?.let { append(" ($it)") }
                                                    append('\n')
                                                    dict.meanings.forEach { m ->
                                                        append("[${m.partOfSpeech}] ${m.definitions.firstOrNull().orEmpty()}\n")
                                                    }
                                                }
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                cm.setPrimaryClip(ClipData.newPlainText("dict", summary))
                                                scope.launch { snackbarHostState.showSnackbar("已复制词典释义") }
                                            }
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("复制")
                                        }
                                    }
                                    dict.meanings.forEach { group ->
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(group.partOfSpeech, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                                            group.definitions.forEachIndexed { idx, def ->
                                                Text("${idx + 1}. $def", style = MaterialTheme.typography.bodyMedium)
                                            }
                                            group.examples.forEach { ex ->
                                                Text("例句：$ex", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> wikiResult?.let { wiki ->
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.8f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(wiki.title, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
                                    if (!wiki.description.isNullOrBlank()) {
                                        Text(wiki.description, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Text(wiki.extract, style = MaterialTheme.typography.bodyMedium)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                cm.setPrimaryClip(ClipData.newPlainText("wiki", "${wiki.title}\n${wiki.extract}"))
                                                scope.launch { snackbarHostState.showSnackbar("已复制百科摘要") }
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("复制摘要")
                                        }
                                        if (!wiki.pageUrl.isNullOrBlank()) {
                                            OutlinedButton(
                                                onClick = {
                                                    val valid = SafeUrlValidator.normalizeAndValidateHttpUrl(wiki.pageUrl)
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
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("阅读全文")
                                            }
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
