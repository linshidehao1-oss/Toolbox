package com.example.ui.screens.tools.efficiency

import android.app.Activity
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.data.local.TeleprompterScriptEntity
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.BrandIndigoLight
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun TeleprompterScreen(
    scripts: List<TeleprompterScriptEntity>,
    onSaveScript: (String, String, Long?) -> Unit,
    onDeleteScript: (Long) -> Unit,
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    var activeScriptId by rememberSaveable { mutableLongStateOf(-1L) }
    var scriptTitle by rememberSaveable { mutableStateOf("新台本") }
    var scriptBody by rememberSaveable { mutableStateOf("") }
    var isEditing by rememberSaveable { mutableStateOf(false) }
    var isScrolling by remember { mutableStateOf(false) }
    var countdownSec by remember { mutableIntStateOf(0) }
    var scrollSpeed by rememberSaveable { mutableFloatStateOf(40f) }
    var fontSizeSp by rememberSaveable { mutableFloatStateOf(28f) }
    var mirrorMode by rememberSaveable { mutableStateOf(false) }
    var darkStudioMode by rememberSaveable { mutableStateOf(true) }
    var isFullscreen by rememberSaveable { mutableStateOf(false) }
    var showFullscreenControls by remember { mutableStateOf(true) }
    var showNewDialog by remember { mutableStateOf(false) }
    var newTitleInput by remember { mutableStateOf("") }

    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val density = LocalDensity.current
    val view = LocalView.current

    BackHandler(enabled = isFullscreen || isEditing) {
        if (isFullscreen) {
            isFullscreen = false
        } else {
            isEditing = false
        }
    }

    LaunchedEffect(scripts) {
        if (scripts.isNotEmpty() && scripts.none { it.id == activeScriptId }) {
            val first = scripts.first()
            activeScriptId = first.id
            scriptTitle = first.title
            scriptBody = first.content
        }
    }

    DisposableEffect(isScrolling, isFullscreen, view) {
        val prev = view.keepScreenOn
        if (isScrolling || isFullscreen) view.keepScreenOn = true
        onDispose { view.keepScreenOn = prev }
    }

    DisposableEffect(isFullscreen, view, context) {
        val activity = generateSequence(context) { (it as? ContextWrapper)?.baseContext }
            .filterIsInstance<Activity>()
            .firstOrNull()
        val controller = activity?.window?.let { WindowCompat.getInsetsController(it, view) }
        if (isFullscreen && controller != null) {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    LaunchedEffect(isScrolling, scrollSpeed, isEditing) {
        if (isScrolling && !isEditing) {
            if (countdownSec > 0) {
                while (countdownSec > 0 && isScrolling) {
                    delay(1000L)
                    countdownSec -= 1
                }
            }
            val pxPerSec = with(density) { scrollSpeed.dp.toPx() }
            var accumPx = 0f
            var lastNanos = withFrameNanos { it }
            while (isScrolling && !isEditing) {
                if (scrollState.value >= scrollState.maxValue) {
                    isScrolling = false
                    break
                }
                val nowNanos = withFrameNanos { it }
                val dt = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = nowNanos
                accumPx += pxPerSec * dt
                val intStep = accumPx.toInt()
                if (intStep >= 1) {
                    accumPx -= intStep
                    scrollState.scrollTo((scrollState.value + intStep).coerceAtMost(scrollState.maxValue))
                }
            }
        }
    }

    if (showNewDialog) {
        AlertDialog(
            onDismissRequest = { showNewDialog = false },
            title = { Text("新建台本") },
            text = {
                OutlinedTextField(
                    value = newTitleInput,
                    onValueChange = { newTitleInput = it },
                    label = { Text("台本标题") },
                    placeholder = { Text("例如：产品发布会演讲稿") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val title = newTitleInput.trim().ifEmpty { "未命名台本" }
                        onSaveScript(title, "在这里输入你的台本正文…", null)
                        newTitleInput = ""
                        showNewDialog = false
                        isEditing = true
                    }
                ) { Text("创建") }
            },
            dismissButton = {
                TextButton(onClick = { showNewDialog = false }) { Text("取消") }
            }
        )
    }

    if (isFullscreen) {
        TeleprompterFullscreenView(
            scriptTitle = scriptTitle,
            scriptBody = scriptBody,
            scrollState = scrollState,
            fontSizeSp = fontSizeSp,
            scrollSpeed = scrollSpeed,
            mirrorMode = mirrorMode,
            darkStudioMode = darkStudioMode,
            isScrolling = isScrolling,
            countdownSec = countdownSec,
            showControls = showFullscreenControls,
            onToggleControls = { showFullscreenControls = !showFullscreenControls },
            onToggleMirror = { mirrorMode = !mirrorMode },
            onToggleTheme = { darkStudioMode = !darkStudioMode },
            onFontSizeChange = { fontSizeSp = it },
            onScrollSpeedChange = { scrollSpeed = it },
            onResetScroll = {
                isScrolling = false
                countdownSec = 0
                scope.launch { scrollState.animateScrollTo(0) }
            },
            onTogglePlay = {
                if (isScrolling) {
                    isScrolling = false
                    countdownSec = 0
                } else {
                    countdownSec = 3
                    isScrolling = true
                }
            },
            onExitFullscreen = { isFullscreen = false }
        )
        return
    }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "提词器",
                isFavorite = isFavorite,
                hapticEnabled = hapticEnabled,
                onBack = onBack,
                onToggleFavorite = onToggleFavorite,
                actions = {
                    if (!isEditing) {
                        IconButton(
                            onClick = {
                                showFullscreenControls = true
                                isFullscreen = true
                            },
                            modifier = Modifier.testTag("teleprompter_fullscreen_button")
                        ) {
                            Icon(Icons.Rounded.Fullscreen, contentDescription = "全屏提词")
                        }
                    }
                    if (scripts.size > 1 && activeScriptId > 0L) {
                        IconButton(
                            onClick = {
                                isScrolling = false
                                onDeleteScript(activeScriptId)
                                scope.launch { snackbarHostState.showSnackbar("已删除台本「$scriptTitle」") }
                            }
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除台本")
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            val isLandscape = maxWidth > maxHeight && maxWidth >= 520.dp
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = if (isLandscape) 920.dp else 680.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Local Scripts Switcher
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    scripts.forEach { item ->
                        FilterChip(
                            selected = item.id == activeScriptId,
                            onClick = {
                                isScrolling = false
                                activeScriptId = item.id
                                scriptTitle = item.title
                                scriptBody = item.content
                                scope.launch { scrollState.scrollTo(0) }
                            },
                            label = { Text(item.title) }
                        )
                    }
                    FilterChip(
                        selected = false,
                        onClick = {
                            isScrolling = false
                            showNewDialog = true
                        },
                        leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("新建台本") }
                    )
                }

                val teleprompterCanvas: @Composable (Modifier) -> Unit = { surfaceModifier ->
                    Surface(
                        modifier = surfaceModifier,
                        shape = RoundedCornerShape(22.dp),
                        color = if (darkStudioMode && !isEditing) Color(0xFF101218) else MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        if (isEditing) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = scriptTitle,
                                    onValueChange = { scriptTitle = it },
                                    label = { Text("台本标题") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = scriptBody,
                                    onValueChange = { scriptBody = it },
                                    label = { Text("台本内容") },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .testTag("teleprompter_script_input")
                                )
                                Button(
                                    onClick = {
                                        onSaveScript(
                                            scriptTitle.trim().ifEmpty { "未命名台本" },
                                            scriptBody,
                                            activeScriptId.takeIf { it > 0L }
                                        )
                                        isEditing = false
                                        scope.launch { snackbarHostState.showSnackbar("台本已保存到本地") }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Save, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("保存台本并返回提词")
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(if (darkStudioMode) Color(0xFF101218) else MaterialTheme.colorScheme.surface)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(scrollState)
                                        .padding(horizontal = 20.dp, vertical = 72.dp)
                                        .graphicsLayer {
                                            scaleX = if (mirrorMode) -1f else 1f
                                        }
                                ) {
                                    Text(
                                        text = scriptBody.ifBlank { "请点击“编辑台本”输入内容" },
                                        fontSize = fontSizeSp.sp,
                                        lineHeight = (fontSizeSp * 1.5f).sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (darkStudioMode) Color(0xFFF8FAFC) else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.testTag("teleprompter_display_text")
                                    )
                                    Spacer(modifier = Modifier.height(220.dp))
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .align(Alignment.Center)
                                        .padding(horizontal = 8.dp)
                                ) {
                                    HorizontalDivider(
                                        color = BrandIndigoLight.copy(alpha = 0.45f),
                                        thickness = 1.5.dp
                                    )
                                }

                                if (isScrolling && countdownSec > 0) {
                                    Surface(
                                        modifier = Modifier.align(Alignment.Center),
                                        shape = RoundedCornerShape(24.dp),
                                        color = Color.Black.copy(alpha = 0.72f)
                                    ) {
                                        Text(
                                            text = "$countdownSec",
                                            fontSize = 56.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 32.dp, vertical = 14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                val controlsPanel: @Composable (Modifier) -> Unit = { panelModifier ->
                    Surface(
                        modifier = panelModifier,
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .then(if (isLandscape) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = mirrorMode,
                                    onClick = { mirrorMode = !mirrorMode },
                                    leadingIcon = { Icon(Icons.Rounded.Flip, contentDescription = null) },
                                    label = { Text("镜像") },
                                    modifier = Modifier.testTag("teleprompter_mirror_chip")
                                )
                                FilterChip(
                                    selected = darkStudioMode,
                                    onClick = { darkStudioMode = !darkStudioMode },
                                    label = { Text(if (darkStudioMode) "黑底" else "白底") }
                                )
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        isEditing = false
                                        showFullscreenControls = true
                                        isFullscreen = true
                                    },
                                    leadingIcon = { Icon(Icons.Rounded.Fullscreen, contentDescription = null) },
                                    label = { Text("全屏") },
                                    modifier = Modifier.testTag("teleprompter_fullscreen_chip")
                                )
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        isScrolling = false
                                        isEditing = true
                                    },
                                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                    label = { Text("编辑台本") },
                                    modifier = Modifier.testTag("teleprompter_edit_chip")
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("语速 ${scrollSpeed.toInt()}", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(64.dp))
                                Slider(
                                    value = scrollSpeed,
                                    onValueChange = { scrollSpeed = it },
                                    valueRange = 15f..120f,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("字号 ${fontSizeSp.toInt()}", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(64.dp))
                                Slider(
                                    value = fontSizeSp,
                                    onValueChange = { fontSizeSp = it },
                                    valueRange = 18f..48f,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        isScrolling = false
                                        countdownSec = 0
                                        scope.launch { scrollState.animateScrollTo(0) }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("teleprompter_reset_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("回到顶部")
                                }

                                Button(
                                    onClick = {
                                        if (isScrolling) {
                                            isScrolling = false
                                            countdownSec = 0
                                        } else {
                                            countdownSec = 3
                                            isScrolling = true
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1.4f)
                                        .height(48.dp)
                                        .testTag("teleprompter_play_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isScrolling) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = null
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isScrolling) "暂停滚动" else "3秒倒数开播")
                                }
                            }
                        }
                    }
                }

                if (isLandscape && !isEditing) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        teleprompterCanvas(
                            Modifier
                                .weight(1.3f)
                                .fillMaxHeight()
                        )
                        controlsPanel(
                            Modifier
                                .weight(0.95f)
                                .fillMaxHeight()
                        )
                    }
                } else {
                    teleprompterCanvas(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                    if (!isEditing) {
                        controlsPanel(Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}
