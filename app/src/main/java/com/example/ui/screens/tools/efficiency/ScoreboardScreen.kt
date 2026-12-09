package com.example.ui.screens.tools.efficiency

import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ScoreMatchEntity
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ScoreboardScreen(
    matches: List<ScoreMatchEntity>,
    onSaveMatch: (String, String, Int, Int) -> Unit,
    onDeleteMatch: (Long) -> Unit,
    onClearMatches: () -> Unit,
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    var teamAName by rememberSaveable { mutableStateOf("红方") }
    var teamBName by rememberSaveable { mutableStateOf("蓝方") }
    var scoreA by rememberSaveable { mutableIntStateOf(0) }
    var scoreB by rememberSaveable { mutableIntStateOf(0) }
    var swappedColors by rememberSaveable { mutableStateOf(false) }
    val colorA = if (swappedColors) BrandIndigo else AccentCoral
    val colorB = if (swappedColors) AccentCoral else BrandIndigo
    var timerRunning by rememberSaveable { mutableStateOf(false) }
    var elapsedSeconds by rememberSaveable { mutableIntStateOf(0) }

    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    DisposableEffect(timerRunning, view) {
        val prev = view.keepScreenOn
        if (timerRunning) {
            view.keepScreenOn = true
        }
        onDispose {
            view.keepScreenOn = prev
        }
    }

    LaunchedEffect(timerRunning) {
        if (!timerRunning) return@LaunchedEffect
        val baseSeconds = elapsedSeconds
        val startElapsedMs = SystemClock.elapsedRealtime()
        while (timerRunning) {
            elapsedSeconds = baseSeconds + ((SystemClock.elapsedRealtime() - startElapsedMs) / 1000L).toInt()
            delay(250L)
        }
    }

    fun hapticClick() {
        if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    fun swapTeams() {
        hapticClick()
        val tmpN = teamAName
        teamAName = teamBName
        teamBName = tmpN
        val tmpS = scoreA
        scoreA = scoreB
        scoreB = tmpS
        swappedColors = !swappedColors
    }

    fun saveAndResetRound() {
        hapticClick()
        if (scoreA != 0 || scoreB != 0) {
            onSaveMatch(
                teamAName.ifBlank { "红方" },
                teamBName.ifBlank { "蓝方" },
                scoreA,
                scoreB
            )
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar("本局比分已保存到本地记录")
            }
        } else {
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar("当前尚未记分，无需归档")
            }
        }
        scoreA = 0
        scoreB = 0
    }

    val mins = (elapsedSeconds / 60).toString().padStart(2, '0')
    val secs = (elapsedSeconds % 60).toString().padStart(2, '0')

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "计分板",
                isFavorite = isFavorite,
                hapticEnabled = hapticEnabled,
                onBack = onBack,
                onToggleFavorite = onToggleFavorite,
                actions = {
                    if (matches.isNotEmpty()) {
                        IconButton(onClick = onClearMatches) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "清空历史局分")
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

            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 980.dp)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    ) {
                        TeamScoreCard(
                            name = teamAName,
                            score = scoreA,
                            accentColor = colorA,
                            onNameChange = { teamAName = it },
                            onDelta = { d ->
                                hapticClick()
                                scoreA = (scoreA + d).coerceAtLeast(0)
                            },
                            tagPrefix = "team_a",
                            compact = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(0.88f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    "比赛计时",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "$mins:$secs",
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FilledTonalButton(
                                        onClick = {
                                            hapticClick()
                                            timerRunning = !timerRunning
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(38.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (timerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (timerRunning) "暂停" else "计时", maxLines = 1)
                                    }
                                    TextButton(
                                        onClick = {
                                            hapticClick()
                                            timerRunning = false
                                            elapsedSeconds = 0
                                        },
                                        modifier = Modifier.height(38.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp)
                                    ) { Text("归零") }
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = ::swapTeams,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .testTag("swap_teams_button"),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("交换场地", maxLines = 1)
                        }

                        FilledTonalButton(
                            onClick = ::saveAndResetRound,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .testTag("next_round_button"),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("保存并清零", maxLines = 1)
                        }

                        if (matches.isNotEmpty()) {
                            MatchesHistoryCard(
                                matches = matches,
                                onDeleteMatch = onDeleteMatch,
                                compact = true
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    ) {
                        TeamScoreCard(
                            name = teamBName,
                            score = scoreB,
                            accentColor = colorB,
                            onNameChange = { teamBName = it },
                            onDelta = { d ->
                                hapticClick()
                                scoreB = (scoreB + d).coerceAtLeast(0)
                            },
                            tagPrefix = "team_b",
                            compact = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 780.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("比赛计时", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = "$mins:$secs",
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilledTonalButton(onClick = {
                                    hapticClick()
                                    timerRunning = !timerRunning
                                }) {
                                    Icon(
                                        imageVector = if (timerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (timerRunning) "暂停" else "计时")
                                }
                                TextButton(onClick = {
                                    hapticClick()
                                    timerRunning = false
                                    elapsedSeconds = 0
                                }) { Text("归零") }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TeamScoreCard(
                            name = teamAName,
                            score = scoreA,
                            accentColor = colorA,
                            onNameChange = { teamAName = it },
                            onDelta = { d ->
                                hapticClick()
                                scoreA = (scoreA + d).coerceAtLeast(0)
                            },
                            tagPrefix = "team_a",
                            compact = false,
                            modifier = Modifier.weight(1f)
                        )
                        TeamScoreCard(
                            name = teamBName,
                            score = scoreB,
                            accentColor = colorB,
                            onNameChange = { teamBName = it },
                            onDelta = { d ->
                                hapticClick()
                                scoreB = (scoreB + d).coerceAtLeast(0)
                            },
                            tagPrefix = "team_b",
                            compact = false,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = ::swapTeams,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("swap_teams_button"),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("交换场地", maxLines = 1)
                        }

                        FilledTonalButton(
                            onClick = ::saveAndResetRound,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("next_round_button"),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("保存并清零", maxLines = 1)
                        }
                    }

                    if (matches.isNotEmpty()) {
                        MatchesHistoryCard(
                            matches = matches,
                            onDeleteMatch = onDeleteMatch,
                            compact = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MatchesHistoryCard(
    matches: List<ScoreMatchEntity>,
    onDeleteMatch: (Long) -> Unit,
    compact: Boolean
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier.padding(if (compact) 10.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
        ) {
            Text(
                "本地比赛记录 (${matches.size})",
                style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium
            )
            matches.forEach { match ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${match.teamA} ${match.scoreA} : ${match.scoreB} ${match.teamB}",
                        style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                        fontFamily = JetBrainsMonoFamily,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { onDeleteMatch(match.id) },
                        modifier = Modifier.size(if (compact) 26.dp else 30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "删除记录",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TeamScoreCard(
    name: String,
    score: Int,
    accentColor: Color,
    onNameChange: (String) -> Unit,
    onDelta: (Int) -> Unit,
    tagPrefix: String,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(if (compact) 18.dp else 22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 10.dp else 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 10) onNameChange(it) },
                singleLine = true,
                textStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${tagPrefix}_name_input")
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(if (compact) 14.dp else 18.dp),
                color = accentColor.copy(alpha = 0.12f)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = if (compact) 10.dp else 22.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = score.toString(),
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = if (compact) 40.sp else 54.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        modifier = Modifier.testTag("${tagPrefix}_score_text")
                    )
                }
            }

            Button(
                onClick = { onDelta(1) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compact) 40.dp else 48.dp)
                    .testTag("${tagPrefix}_plus_one"),
                shape = RoundedCornerShape(if (compact) 12.dp else 14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
                Text(
                    "+1 分",
                    fontSize = if (compact) 15.sp else 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val secondaryBtnHeight = if (compact) 38.dp else 42.dp
                FilledTonalButton(
                    onClick = { onDelta(2) },
                    modifier = Modifier
                        .weight(1f)
                        .height(secondaryBtnHeight),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text("+2", fontWeight = FontWeight.SemiBold, maxLines = 1)
                }

                FilledTonalButton(
                    onClick = { onDelta(3) },
                    modifier = Modifier
                        .weight(1f)
                        .height(secondaryBtnHeight),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text("+3", fontWeight = FontWeight.SemiBold, maxLines = 1)
                }

                OutlinedButton(
                    onClick = { onDelta(-1) },
                    modifier = Modifier
                        .weight(1f)
                        .height(secondaryBtnHeight)
                        .testTag("${tagPrefix}_minus_one"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text("-1", fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        }
    }
}
