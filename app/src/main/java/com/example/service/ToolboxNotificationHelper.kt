package com.example.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.linshidehao.toolbox.R
import com.example.model.ToolId
import com.example.util.ToolboxLinks

object ToolboxNotificationHelper {
    const val CHANNEL_TIMER_RUNNING = "toolbox_timer_running"
    const val CHANNEL_TIMER_DONE = "toolbox_timer_done"
    const val CHANNEL_MEDIA_PLAYBACK = "toolbox_media_playback"
    const val CHANNEL_SYNC_ALERTS = "toolbox_sync_alerts"

    const val NOTIF_ID_TIMER_SERVICE = 3001
    const val NOTIF_ID_TIMER_DONE = 3002
    const val NOTIF_ID_MEDIA_SERVICE = 3003
    const val NOTIF_ID_EARTHQUAKE_ALERT = 3004
    const val NOTIF_ID_RSS_ALERT = 3005

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val runningChannel = NotificationChannel(
            CHANNEL_TIMER_RUNNING,
            "专注与倒计时进行中",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "显示番茄专注或倒计时实时进度与暂停控制"
            setShowBadge(false)
        }

        val doneChannel = NotificationChannel(
            CHANNEL_TIMER_DONE,
            "计时完成提醒",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "番茄专注或倒计时到达 00:00 时发出震动与提醒"
            enableVibration(true)
        }

        val mediaChannel = NotificationChannel(
            CHANNEL_MEDIA_PLAYBACK,
            "语音朗读与音频试听",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "支持百科、RSS、arXiv 朗读及音乐试听后台播放控制"
            setShowBadge(false)
        }

        val alertChannel = NotificationChannel(
            CHANNEL_SYNC_ALERTS,
            "后台地震预警与订阅更新",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "按用户自定义震级阈值或 RSS 新文章触发提醒"
        }

        nm.createNotificationChannels(listOf(runningChannel, doneChannel, mediaChannel, alertChannel))
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun postTimerCompletedNotification(
        context: Context,
        title: String,
        body: String,
        toolKey: String
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)
        val launchPi = ToolboxLinks.createToolPendingIntent(context, toolKey, 4100 + toolKey.hashCode())
        val notification = NotificationCompat.Builder(context, CHANNEL_TIMER_DONE)
            .setSmallIcon(R.drawable.ic_notif_timer)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(launchPi)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_TIMER_DONE, notification)
        }
    }

    fun postEarthquakeAlertNotification(
        context: Context,
        title: String,
        detail: String
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)
        val launchPi = ToolboxLinks.createToolPendingIntent(
            context,
            ToolId.ONLINE_EARTHQUAKE.key,
            4201
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_SYNC_ALERTS)
            .setSmallIcon(R.drawable.ic_notif_alert)
            .setContentTitle(title)
            .setContentText(detail)
            .setStyle(NotificationCompat.BigTextStyle().bigText(detail))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(launchPi)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_EARTHQUAKE_ALERT, notification)
        }
    }

    fun postRssDigestNotification(
        context: Context,
        feedTitle: String,
        headline: String
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)
        val launchPi = ToolboxLinks.createToolPendingIntent(
            context,
            ToolId.ONLINE_RSS_READER.key,
            4202
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_SYNC_ALERTS)
            .setSmallIcon(R.drawable.ic_notif_alert)
            .setContentTitle("RSS 新文章 · $feedTitle")
            .setContentText(headline)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .setContentIntent(launchPi)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_RSS_ALERT, notification)
        }
    }
}
