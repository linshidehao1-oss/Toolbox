package com.example.ui.screens.tools.efficiency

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.linshidehao.toolbox.R
import com.example.data.local.DayEventEntity
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.util.SoundAlertHelper
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DaysCounterScreen(
    events: List<DayEventEntity>,
    onSaveEvent: (String, Long, String, Boolean, Long?) -> Unit,
    onTogglePin: (DayEventEntity) -> Unit,
    onDeleteEvent: (Long) -> Unit,
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    fun computeTodayUtcMillis(): Long {
        val local = Calendar.getInstance()
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
        }.timeInMillis
    }

    var todayUtcMillis by remember { mutableLongStateOf(computeTodayUtcMillis()) }
    var currentHour by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }

    val dateFormatter = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
    }

    var editingEvent by remember { mutableStateOf<DayEventEntity?>(null) }
    var showEditorDialog by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var titleInput by remember { mutableStateOf("") }
    var categoryInput by remember { mutableStateOf("纪念日") }
    var selectedDateMillis by remember { mutableLongStateOf(todayUtcMillis) }
    var pinnedInput by remember { mutableStateOf(false) }

    val categories = remember { listOf("纪念日", "生日", "节日", "考试", "工作") }
    var soundEnabled by rememberSaveable { mutableStateOf(true) }
    var quietNightEnabled by rememberSaveable { mutableStateOf(true) }
    var autoPlayedForToday by rememberSaveable { mutableStateOf(false) }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val playingResId by SoundAlertHelper.playingResId.collectAsStateWithLifecycle()
    val isDayAlertPlaying = playingResId == R.raw.day_alert

    val todayEvents = remember(events, todayUtcMillis) {
        events.filter { TimeUnit.MILLISECONDS.toDays(it.targetUtcMillis - todayUtcMillis) == 0L }
    }
    val isInQuietNightHours = quietNightEnabled && (currentHour >= 22 || currentHour < 8)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val updatedToday = computeTodayUtcMillis()
                if (updatedToday != todayUtcMillis) {
                    todayUtcMillis = updatedToday
                    autoPlayedForToday = false
                }
                currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            } else if (event == Lifecycle.Event.ON_STOP) {
                SoundAlertHelper.stop()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            SoundAlertHelper.stop()
        }
    }

    LaunchedEffect(todayEvents.size, soundEnabled, isInQuietNightHours) {
        if (todayEvents.isNotEmpty() && soundEnabled && !isInQuietNightHours && !autoPlayedForToday) {
            autoPlayedForToday = true
            SoundAlertHelper.play(context, R.raw.day_alert)
        }
    }

    fun openNewDialog() {
        editingEvent = null
        titleInput = ""
        categoryInput = "纪念日"
        selectedDateMillis = todayUtcMillis + TimeUnit.DAYS.toMillis(7)
        pinnedInput = false
        showEditorDialog = true
    }

    fun openEditDialog(event: DayEventEntity) {
        editingEvent = event
        titleInput = event.title
        categoryInput = event.categoryTag
        selectedDateMillis = event.targetUtcMillis
        pinnedInput = event.isPinned
        showEditorDialog = true
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { selectedDateMillis = it }
                    showDatePicker = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("取消") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showEditorDialog) {
        AlertDialog(
            onDismissRequest = { showEditorDialog = false },
            title = { Text(if (editingEvent == null) "添加重要日子" else "编辑日子") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = { Text("事件名称") },
                        placeholder = { Text("例如：结婚纪念日、考研倒计时") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("日期：${dateFormatter.format(selectedDateMillis)}")
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = categoryInput == cat,
                                onClick = { categoryInput = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val title = titleInput.trim()
                        if (title.isNotEmpty()) {
                            onSaveEvent(
                                title,
                                selectedDateMillis,
                                categoryInput,
                                pinnedInput,
                                editingEvent?.id
                            )
                            showEditorDialog = false
                        }
                    }
                ) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { showEditorDialog = false }) { Text("取消") }
            }
        )
    }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "数日子",
                isFavorite = isFavorite,
                hapticEnabled = hapticEnabled,
                onBack = onBack,
                onToggleFavorite = onToggleFavorite,
                actions = {
                    IconButton(
                        onClick = {
                            if (isDayAlertPlaying) {
                                SoundAlertHelper.stop()
                            } else {
                                SoundAlertHelper.play(context, R.raw.day_alert)
                            }
                        },
                        modifier = Modifier.testTag("days_preview_sound_button")
                    ) {
                        Icon(
                            imageVector = if (isDayAlertPlaying) Icons.Rounded.Stop else Icons.Rounded.MusicNote,
                            contentDescription = if (isDayAlertPlaying) "停止提醒音" else "试听提醒音"
                        )
                    }
                    IconButton(
                        onClick = {
                            soundEnabled = !soundEnabled
                            if (!soundEnabled && isDayAlertPlaying) {
                                SoundAlertHelper.stop()
                            }
                        },
                        modifier = Modifier.testTag("days_sound_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                            contentDescription = "今日到期提醒音开关"
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = ::openNewDialog,
                modifier = Modifier.testTag("add_day_event_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "添加日子")
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            if (events.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Event,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("还没有记录重要日子", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "点击右下角 + 添加倒计时或纪念日，全部安全保存在本地",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                val heroEvent = events.first()
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 640.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (isDayAlertPlaying || todayEvents.isNotEmpty() || soundEnabled) {
                        item {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isDayAlertPlaying || todayEvents.isNotEmpty()) {
                                    FilterChip(
                                        selected = isDayAlertPlaying,
                                        onClick = {
                                            if (isDayAlertPlaying) {
                                                SoundAlertHelper.stop()
                                            } else {
                                                SoundAlertHelper.play(context, R.raw.day_alert)
                                            }
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (isDayAlertPlaying) Icons.Rounded.NotificationsActive else Icons.Rounded.MusicNote,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = {
                                            Text(
                                                when {
                                                    isDayAlertPlaying -> "提醒音播放中 · 点击停止"
                                                    todayEvents.isNotEmpty() && isInQuietNightHours ->
                                                        "今天是「${todayEvents.first().title}」· 夜间静音保护中"
                                                    todayEvents.isNotEmpty() ->
                                                        "今天是「${todayEvents.first().title}」· 点此播放"
                                                    else -> "点击试听提醒音"
                                                }
                                            )
                                        },
                                        modifier = Modifier.testTag("days_stop_sound_chip")
                                    )
                                }
                                FilterChip(
                                    selected = quietNightEnabled,
                                    onClick = { quietNightEnabled = !quietNightEnabled },
                                    label = {
                                        Text(
                                            if (quietNightEnabled) "夜间免打扰 22:00-08:00" else "全时段可自动响铃"
                                        )
                                    },
                                    modifier = Modifier.testTag("days_quiet_hours_chip")
                                )
                            }
                        }
                    }

                    // Top Hero Card
                    item {
                        val diff = TimeUnit.MILLISECONDS.toDays(heroEvent.targetUtcMillis - todayUtcMillis)
                        val absDiff = abs(diff)
                        val statusLabel = when {
                            diff > 0 -> "距离「${heroEvent.title}」还有"
                            diff < 0 -> "「${heroEvent.title}」已经过去"
                            else -> "就是今天！"
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .clickable { openEditDialog(heroEvent) },
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        text = "$absDiff",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 56.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "天",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(bottom = 10.dp)
                                    )
                                }
                                Text(
                                    text = "${heroEvent.categoryTag} · ${dateFormatter.format(heroEvent.targetUtcMillis)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    items(events, key = { it.id }) { event ->
                        val diff = TimeUnit.MILLISECONDS.toDays(event.targetUtcMillis - todayUtcMillis)
                        val absDiff = abs(diff)
                        val isFuture = diff >= 0
                        val badgeColor = if (isFuture) BrandIndigo else AccentCoral
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { openEditDialog(event) },
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = event.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = event.categoryTag,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = dateFormatter.format(event.targetUtcMillis),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = if (diff == 0L) "今天" else "${if (isFuture) "剩" else "已"} $absDiff 天",
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = badgeColor
                                    )
                                }

                                IconButton(onClick = { onTogglePin(event) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.PushPin,
                                        contentDescription = "置顶",
                                        tint = if (event.isPinned) AccentAmber else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                    )
                                }
                                IconButton(onClick = { onDeleteEvent(event.id) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "删除"
                                    )
                                }
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(72.dp)) }
                }
            }
        }
    }
}
