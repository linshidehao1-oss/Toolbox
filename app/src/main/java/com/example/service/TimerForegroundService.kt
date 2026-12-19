package com.example.service

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.linshidehao.toolbox.R
import com.example.model.ToolId
import com.example.ui.screens.tools.efficiency.formatCountdownSeconds
import com.example.util.ToolboxLinks
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class TimerForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var notifJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ToolboxNotificationHelper.ensureChannels(this)

        when (intent?.action) {
            ACTION_PAUSE_RESUME -> ActiveTimerController.handleNotificationPauseOrResume(this)
            ACTION_STOP_ALL -> {
                ActiveTimerController.stopAllFromService(this)
                return START_NOT_STICKY
            }
        }

        val notification = buildNotification()
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        runCatching {
            ServiceCompat.startForeground(
                this,
                ToolboxNotificationHelper.NOTIF_ID_TIMER_SERVICE,
                notification,
                fgsType
            )
        }.onFailure {
            stopSelf()
            return START_NOT_STICKY
        }

        if (!ActiveTimerController.hasAnyRunningTimer() && !hasPausedTimer()) {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        startNotificationLoop()
        return START_NOT_STICKY
    }

    private fun hasPausedTimer(): Boolean {
        val p = ActiveTimerController.pomodoroState.value
        val pomodoroPaused = !p.isRunning && p.remainingSeconds in 1 until p.totalSeconds
        val countdownPaused = ActiveTimerController.countdownTimers.value.any {
            !it.isRunning && it.remainingMs in 1 until it.totalMs
        }
        return pomodoroPaused || countdownPaused
    }

    private fun startNotificationLoop() {
        if (notifJob?.isActive == true) return
        notifJob = serviceScope.launch {
            while (isActive) {
                if (!ActiveTimerController.hasAnyRunningTimer() && !hasPausedTimer()) {
                    ServiceCompat.stopForeground(this@TimerForegroundService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    break
                }
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
                nm?.notify(ToolboxNotificationHelper.NOTIF_ID_TIMER_SERVICE, buildNotification())
                delay(1000L)
            }
        }
    }

    private fun buildNotification(): android.app.Notification {
        val p = ActiveTimerController.pomodoroState.value
        val runningCountdown = ActiveTimerController.countdownTimers.value.firstOrNull { it.isRunning }
            ?: ActiveTimerController.countdownTimers.value.firstOrNull { it.remainingMs in 1 until it.totalMs }

        val targetToolKey: String
        val title: String
        val text: String
        val isPaused: Boolean

        if (p.isRunning || p.remainingSeconds in 1 until p.totalSeconds) {
            targetToolKey = ToolId.POMODORO.key
            val mins = p.remainingSeconds / 60
            val secs = p.remainingSeconds % 60
            val clock = "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
            isPaused = !p.isRunning
            title = if (isPaused) "番茄${p.mode.label} · 已暂停" else "番茄${p.mode.label}中"
            text = "剩余 $clock（点击进入计时器）"
        } else if (runningCountdown != null) {
            targetToolKey = ToolId.STOPWATCH_TIMER.key
            isPaused = !runningCountdown.isRunning
            title = if (isPaused) "倒计时已暂停 · ${runningCountdown.label}" else "倒计时 · ${runningCountdown.label}"
            text = "剩余 ${formatCountdownSeconds(runningCountdown.remainingMs)}"
        } else {
            targetToolKey = ToolId.POMODORO.key
            isPaused = true
            title = "轻巧工具箱计时器"
            text = "点击查看计时状态"
        }

        val contentPi = ToolboxLinks.createToolPendingIntent(this, targetToolKey, 5001)
        val pauseResumePi = PendingIntent.getService(
            this,
            5002,
            Intent(this, TimerForegroundService::class.java).apply { action = ACTION_PAUSE_RESUME },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopPi = PendingIntent.getService(
            this,
            5003,
            Intent(this, TimerForegroundService::class.java).apply { action = ACTION_STOP_ALL },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, ToolboxNotificationHelper.CHANNEL_TIMER_RUNNING)
            .setSmallIcon(R.drawable.ic_notif_timer)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(contentPi)
            .addAction(0, if (isPaused) "继续" else "暂停", pauseResumePi)
            .addAction(0, "结束", stopPi)
            .build()
    }

    override fun onDestroy() {
        notifJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val ACTION_START_UPDATE = "com.example.action.TIMER_START_UPDATE"
        private const val ACTION_PAUSE_RESUME = "com.example.action.TIMER_PAUSE_RESUME"
        private const val ACTION_STOP_ALL = "com.example.action.TIMER_STOP_ALL"

        @Volatile
        private var isServiceLikelyActive = false

        fun startOrUpdate(context: Context) {
            val intent = Intent(context, TimerForegroundService::class.java).apply {
                action = ACTION_START_UPDATE
            }
            isServiceLikelyActive = true
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun updateIfRunning(context: Context) {
            if (!isServiceLikelyActive) return
            val intent = Intent(context, TimerForegroundService::class.java).apply {
                action = ACTION_START_UPDATE
            }
            runCatching { context.startService(intent) }
        }

        fun stop(context: Context) {
            isServiceLikelyActive = false
            runCatching {
                context.stopService(Intent(context, TimerForegroundService::class.java))
            }
        }
    }
}
