package com.example.service

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.model.ToolId
import com.example.util.ToolboxLinks

class PomodoroTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        val pState = ActiveTimerController.pomodoroState.value
        val mins = pState.remainingSeconds / 60
        val secs = pState.remainingSeconds % 60
        val clock = "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"

        qsTile?.apply {
            state = if (pState.isRunning) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            label = "番茄专注"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                subtitle = if (pState.isRunning) "${pState.mode.label} $clock" else "轻触开始专注"
            }
            contentDescription = if (pState.isRunning) "番茄专注运行中 $clock" else "打开番茄专注"
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val launchIntent = ToolboxLinks.createToolLaunchIntent(this, ToolId.POMODORO.key).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pi = PendingIntent.getActivity(
                this,
                6002,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pi)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(launchIntent)
        }
    }

    companion object {
        fun requestRefresh(context: Context) {
            runCatching {
                requestListeningState(
                    context.applicationContext,
                    ComponentName(context.applicationContext, PomodoroTileService::class.java)
                )
            }
        }
    }
}
