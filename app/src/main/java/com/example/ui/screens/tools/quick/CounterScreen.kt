package com.example.ui.screens.tools.quick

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CounterItemEntity
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun CounterScreen(
    counters: List<CounterItemEntity>,
    onAddCounter: (String, Int, Int) -> Unit,
    onUpdateCounter: (CounterItemEntity) -> Unit,
    onDeleteCounter: (Long) -> Unit,
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    var activeId by rememberSaveable { mutableLongStateOf(-1L) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var newTitle by remember { mutableStateOf("") }
    var newTarget by remember { mutableStateOf("100") }
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(counters) {
        if (counters.isNotEmpty() && counters.none { it.id == activeId }) {
            activeId = counters.first().id
        }
    }

    val activeCounter = counters.find { it.id == activeId }
        ?: CounterItemEntity(id = 0, title = "日常计数", count = 0, step = 1, target = 100)

    fun tapHaptic() {
        if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("新建计数器") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        label = { Text("名称") },
                        placeholder = { Text("例如：跳绳计数") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newTarget,
                        onValueChange = { if (it.all(Char::isDigit)) newTarget = it },
                        label = { Text("目标值（0 表示无目标）") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val title = newTitle.trim().ifEmpty { "新计数" }
                        val targetVal = newTarget.toIntOrNull() ?: 100
                        onAddCounter(title, 1, targetVal)
                        newTitle = ""
                        showCreateDialog = false
                    }
                ) { Text("创建") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("取消") }
            }
        )
    }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "计数器",
                isFavorite = isFavorite,
                hapticEnabled = hapticEnabled,
                onBack = onBack,
                onToggleFavorite = onToggleFavorite,
                actions = {
                    if (counters.size > 1 && activeCounter.id > 0L) {
                        IconButton(onClick = { onDeleteCounter(activeCounter.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除此计数器")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.Center
        ) {
            val isLandscape = maxWidth > maxHeight && maxWidth >= 520.dp
            val tapCircleSize = if (isLandscape) {
                (maxHeight * 0.56f).coerceIn(116.dp, 160.dp)
            } else {
                164.dp
            }

            val selectorSection: @Composable () -> Unit = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        counters.forEach { item ->
                            FilterChip(
                                selected = item.id == activeCounter.id,
                                onClick = { activeId = item.id },
                                label = { Text("${item.title} (${item.count})") }
                            )
                        }
                        FilterChip(
                            selected = false,
                            onClick = { showCreateDialog = true },
                            leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("新建") }
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("步长：", style = MaterialTheme.typography.labelMedium)
                        listOf(1, 5, 10).forEach { s ->
                            FilterChip(
                                selected = activeCounter.step == s,
                                onClick = {
                                    if (activeCounter.id > 0L) {
                                        onUpdateCounter(activeCounter.copy(step = s))
                                    }
                                },
                                label = { Text("+$s") },
                                modifier = Modifier.testTag("counter_step_$s")
                            )
                        }
                    }
                }
            }

            val countReadoutSection: @Composable () -> Unit = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = activeCounter.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = activeCounter.count.toString(),
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = if (isLandscape) 64.sp else 76.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("counter_value_text")
                    )

                    if (activeCounter.target > 0) {
                        Column(
                            modifier = Modifier.fillMaxWidth(0.8f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            LinearProgressIndicator(
                                progress = {
                                    (activeCounter.count.toFloat() / activeCounter.target.toFloat()).coerceIn(0f, 1f)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${activeCounter.count} / ${activeCounter.target}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            val tapCircleButton: @Composable () -> Unit = {
                Surface(
                    onClick = {
                        tapHaptic()
                        if (activeCounter.id > 0L) {
                            onUpdateCounter(activeCounter.copy(count = activeCounter.count + activeCounter.step))
                        }
                    },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .size(tapCircleSize)
                        .testTag("counter_tap_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "加 ${activeCounter.step}",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = "+${activeCounter.step}",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            val bottomActionsRow: @Composable () -> Unit = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            tapHaptic()
                            if (activeCounter.id > 0L) {
                                onUpdateCounter(
                                    activeCounter.copy(
                                        count = (activeCounter.count - activeCounter.step).coerceAtLeast(0)
                                    )
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("counter_minus_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("-${activeCounter.step}")
                    }
                    Button(
                        onClick = {
                            tapHaptic()
                            if (activeCounter.id > 0L) {
                                onUpdateCounter(activeCounter.copy(count = 0))
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("counter_reset_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("归零")
                    }
                }
            }

            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 820.dp)
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1.05f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceEvenly
                    ) {
                        selectorSection()
                        countReadoutSection()
                    }
                    Column(
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceEvenly
                    ) {
                        tapCircleButton()
                        bottomActionsRow()
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 520.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    selectorSection()
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        countReadoutSection()
                        tapCircleButton()
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    bottomActionsRow()
                }
            }
        }
    }
}
