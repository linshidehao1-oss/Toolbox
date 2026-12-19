package com.example.service

import android.content.Context
import android.os.SystemClock
import androidx.glance.appwidget.updateAll
import com.linshidehao.toolbox.R
import com.example.data.local.LocalToolboxRepository
import com.example.data.local.ToolboxDatabase
import com.example.model.ToolId
import com.example.util.SoundAlertHelper
import com.example.widget.PomodoroGlanceWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class PomodoroFocusMode(val label: String, val defaultMinutes: Int) {
    FOCUS("专注", 25),
    SHORT_BREAK("短休", 5),
    LONG_BREAK("长休", 15)
}

data class PomodoroTimerState(
    val mode: PomodoroFocusMode = PomodoroFocusMode.FOCUS,
    val customFocusMin: Int = 25,
    val remainingSeconds: Int = 25 * 60,
    val endElapsedMs: Long = 0L,
    val isRunning: Boolean = false,
    val soundEnabled: Boolean = true,
    val completedJustNow: Boolean = false
) {
    val activeMinutes: Int
        get() = if (mode == PomodoroFocusMode.FOCUS) customFocusMin else mode.defaultMinutes

    val totalSeconds: Int
        get() = (activeMinutes * 60).coerceAtLeast(60)
}

data class MultiCountdownItem(
    val id: Int,
    val label: String,
    val totalMs: Long,
    val remainingMs: Long,
    val isRunning: Boolean,
    val endElapsedMs: Long = 0L
)

object ActiveTimerController {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var appContext: Context? = null
    private var tickerJob: Job? = null
    private var nextCountdownId = 3

    private val _pomodoroState = MutableStateFlow(PomodoroTimerState())
    val pomodoroState: StateFlow<PomodoroTimerState> = _pomodoroState.asStateFlow()

    private val _countdownTimers = MutableStateFlow(
        listOf(
            MultiCountdownItem(1, "泡茶 / 咖啡", 3 * 60_000L, 3 * 60_000L, false),
            MultiCountdownItem(2, "煮面 / 面膜", 10 * 60_000L, 10 * 60_000L, false)
        )
    )
    val countdownTimers: StateFlow<List<MultiCountdownItem>> = _countdownTimers.asStateFlow()

    fun hasAnyRunningTimer(): Boolean =
        _pomodoroState.value.isRunning || _countdownTimers.value.any { it.isRunning }

    fun setPomodoroSoundEnabled(enabled: Boolean) {
        _pomodoroState.update { it.copy(soundEnabled = enabled) }
        if (!enabled) SoundAlertHelper.stop()
    }

    fun selectPomodoroMode(context: Context, mode: PomodoroFocusMode) {
        appContext = context.applicationContext
        SoundAlertHelper.stop()
        _pomodoroState.update { cur ->
            val mins = if (mode == PomodoroFocusMode.FOCUS) cur.customFocusMin else mode.defaultMinutes
            cur.copy(
                mode = mode,
                isRunning = false,
                endElapsedMs = 0L,
                remainingSeconds = mins * 60,
                completedJustNow = false
            )
        }
        syncServiceState(context.applicationContext)
    }

    fun setPomodoroCustomMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(5, 60)
        _pomodoroState.update { cur ->
            if (cur.isRunning) cur
            else cur.copy(
                customFocusMin = clamped,
                endElapsedMs = 0L,
                remainingSeconds = if (cur.mode == PomodoroFocusMode.FOCUS) clamped * 60 else cur.remainingSeconds,
                completedJustNow = false
            )
        }
    }

    fun togglePomodoroRunPause(context: Context) {
        appContext = context.applicationContext
        SoundAlertHelper.stop()
        val cur = _pomodoroState.value
        val nowMs = SystemClock.elapsedRealtime()
        if (cur.isRunning) {
            val frozenSec = if (cur.endElapsedMs > nowMs) {
                (((cur.endElapsedMs - nowMs) + 999L) / 1000L).toInt().coerceAtMost(cur.totalSeconds)
            } else {
                cur.remainingSeconds
            }
            _pomodoroState.update {
                it.copy(
                    isRunning = false,
                    endElapsedMs = 0L,
                    remainingSeconds = frozenSec,
                    completedJustNow = false
                )
            }
        } else {
            val rem = if (cur.remainingSeconds <= 0) cur.totalSeconds else cur.remainingSeconds
            _pomodoroState.update {
                it.copy(
                    remainingSeconds = rem,
                    endElapsedMs = nowMs + rem * 1000L,
                    isRunning = true,
                    completedJustNow = false
                )
            }
            ensureTickerRunning(context.applicationContext)
        }
        syncServiceState(context.applicationContext)
    }

    fun startPomodoroFocusPreset(context: Context, minutes: Int = 25) {
        appContext = context.applicationContext
        SoundAlertHelper.stop()
        val clamped = minutes.coerceIn(5, 60)
        val nowMs = SystemClock.elapsedRealtime()
        _pomodoroState.update { cur ->
            cur.copy(
                mode = PomodoroFocusMode.FOCUS,
                customFocusMin = clamped,
                remainingSeconds = clamped * 60,
                endElapsedMs = nowMs + clamped * 60_000L,
                isRunning = true,
                completedJustNow = false
            )
        }
        ensureTickerRunning(context.applicationContext)
        syncServiceState(context.applicationContext)
    }

    fun resetPomodoro(context: Context) {
        appContext = context.applicationContext
        SoundAlertHelper.stop()
        _pomodoroState.update { cur ->
            cur.copy(
                isRunning = false,
                endElapsedMs = 0L,
                remainingSeconds = cur.totalSeconds,
                completedJustNow = false
            )
        }
        syncServiceState(context.applicationContext)
    }

    fun addAndStartCountdown(context: Context, minutes: Int) {
        appContext = context.applicationContext
        val ms = minutes.coerceIn(1, 180) * 60_000L
        val nowMs = SystemClock.elapsedRealtime()
        val item = MultiCountdownItem(
            id = nextCountdownId++,
            label = "${minutes}分钟计时",
            totalMs = ms,
            remainingMs = ms,
            isRunning = true,
            endElapsedMs = nowMs + ms
        )
        _countdownTimers.update { it + item }
        ensureTickerRunning(context.applicationContext)
        syncServiceState(context.applicationContext)
    }

    fun toggleCountdownRunPause(context: Context, id: Int) {
        appContext = context.applicationContext
        val nowMs = SystemClock.elapsedRealtime()
        _countdownTimers.update { list ->
            list.map { timer ->
                if (timer.id != id) timer
                else if (timer.isRunning) {
                    val frozenRem = (timer.endElapsedMs - nowMs).coerceAtLeast(0L)
                    timer.copy(remainingMs = frozenRem, isRunning = false, endElapsedMs = 0L)
                } else {
                    val nextRem = if (timer.remainingMs <= 0L) timer.totalMs else timer.remainingMs
                    timer.copy(remainingMs = nextRem, isRunning = true, endElapsedMs = nowMs + nextRem)
                }
            }
        }
        if (hasAnyRunningTimer()) ensureTickerRunning(context.applicationContext)
        syncServiceState(context.applicationContext)
    }

    fun resetCountdown(context: Context, id: Int) {
        appContext = context.applicationContext
        _countdownTimers.update { list ->
            list.map { timer ->
                if (timer.id == id) timer.copy(remainingMs = timer.totalMs, isRunning = false, endElapsedMs = 0L)
                else timer
            }
        }
        syncServiceState(context.applicationContext)
    }

    fun removeCountdown(context: Context, id: Int) {
        appContext = context.applicationContext
        _countdownTimers.update { list -> list.filterNot { it.id == id } }
        syncServiceState(context.applicationContext)
    }

    fun handleNotificationPauseOrResume(context: Context) {
        appContext = context.applicationContext
        if (_pomodoroState.value.isRunning || _pomodoroState.value.remainingSeconds < _pomodoroState.value.totalSeconds) {
            togglePomodoroRunPause(context)
        } else {
            val target = _countdownTimers.value.firstOrNull { it.isRunning }
                ?: _countdownTimers.value.firstOrNull { it.remainingMs in 1 until it.totalMs }
            if (target != null) {
                toggleCountdownRunPause(context, target.id)
            }
        }
    }

    fun stopAllFromService(context: Context) {
        appContext = context.applicationContext
        SoundAlertHelper.stop()
        _pomodoroState.update { cur ->
            cur.copy(isRunning = false, endElapsedMs = 0L, remainingSeconds = cur.totalSeconds, completedJustNow = false)
        }
        _countdownTimers.update { list ->
            list.map { item ->
                if (item.isRunning) item.copy(isRunning = false, endElapsedMs = 0L, remainingMs = item.totalMs)
                else item
            }
        }
        tickerJob?.cancel()
        tickerJob = null
        TimerForegroundService.stop(context.applicationContext)
        PomodoroTileService.requestRefresh(context.applicationContext)
    }

    private fun ensureTickerRunning(context: Context) {
        appContext = context.applicationContext
        if (tickerJob?.isActive == true) return
        tickerJob = scope.launch {
            while (isActive && hasAnyRunningTimer()) {
                val nowMs = SystemClock.elapsedRealtime()
                val curPomodoro = _pomodoroState.value
                if (curPomodoro.isRunning) {
                    val remMs = (curPomodoro.endElapsedMs - nowMs).coerceAtLeast(0L)
                    val remSec = ((remMs + 999L) / 1000L).toInt().coerceAtMost(curPomodoro.totalSeconds)
                    if (remMs == 0L) {
                        _pomodoroState.update {
                            it.copy(
                                isRunning = false,
                                endElapsedMs = 0L,
                                remainingSeconds = 0,
                                completedJustNow = true
                            )
                        }
                        onPomodoroFinished(curPomodoro)
                    } else if (remSec != curPomodoro.remainingSeconds) {
                        _pomodoroState.update { it.copy(remainingSeconds = remSec) }
                    }
                }

                val finishedLabels = mutableListOf<String>()
                val currentCountdowns = _countdownTimers.value
                if (currentCountdowns.any { it.isRunning }) {
                    val updated = currentCountdowns.map { item ->
                        if (!item.isRunning) {
                            item
                        } else {
                            val nextRem = (item.endElapsedMs - nowMs).coerceAtLeast(0L)
                            if (nextRem == 0L) {
                                finishedLabels.add(item.label)
                                item.copy(remainingMs = 0L, isRunning = false, endElapsedMs = 0L)
                            } else {
                                item.copy(remainingMs = nextRem)
                            }
                        }
                    }
                    _countdownTimers.value = updated
                    if (finishedLabels.isNotEmpty()) {
                        onCountdownsFinished(finishedLabels)
                    }
                }
                delay(200L)
            }
            tickerJob = null
            appContext?.let { syncServiceState(it) }
        }
    }

    private fun onPomodoroFinished(finished: PomodoroTimerState) {
        val ctx = appContext ?: return
        if (finished.soundEnabled) {
            SoundAlertHelper.play(ctx, R.raw.pomodoro_bell)
        }
        val title = when (finished.mode) {
            PomodoroFocusMode.FOCUS -> "番茄专注已完成"
            PomodoroFocusMode.SHORT_BREAK -> "短休息已结束"
            PomodoroFocusMode.LONG_BREAK -> "长休息已结束"
        }
        val body = when (finished.mode) {
            PomodoroFocusMode.FOCUS -> "太棒了！刚刚完成了 ${finished.activeMinutes} 分钟专注。"
            else -> "休息完成，准备开启下一轮专注吧。"
        }
        ToolboxNotificationHelper.postTimerCompletedNotification(ctx, title, body, ToolId.POMODORO.key)

        if (finished.mode == PomodoroFocusMode.FOCUS) {
            scope.launch(Dispatchers.IO) {
                runCatching {
                    val repo = LocalToolboxRepository(ToolboxDatabase.getInstance(ctx))
                    repo.recordPomodoroSession(finished.activeMinutes)
                    PomodoroGlanceWidget().updateAll(ctx)
                }
            }
        }
        PomodoroTileService.requestRefresh(ctx)
    }

    private fun onCountdownsFinished(labels: List<String>) {
        val ctx = appContext ?: return
        SoundAlertHelper.play(ctx, R.raw.pomodoro_bell)
        val joined = labels.joinToString("、")
        ToolboxNotificationHelper.postTimerCompletedNotification(
            ctx,
            "倒计时时间到",
            "「$joined」已完成计时",
            ToolId.STOPWATCH_TIMER.key
        )
    }

    private fun syncServiceState(context: Context) {
        val hasPausedTimer = !_pomodoroState.value.isRunning &&
            _pomodoroState.value.remainingSeconds in 1 until _pomodoroState.value.totalSeconds
        if (hasAnyRunningTimer()) {
            TimerForegroundService.startOrUpdate(context)
        } else if (!hasPausedTimer) {
            TimerForegroundService.stop(context)
        } else {
            TimerForegroundService.updateIfRunning(context)
        }
        PomodoroTileService.requestRefresh(context)
    }
}
