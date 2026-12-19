package com.example.util

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.MainActivity
import com.example.model.ToolId

data class LaunchToolRequest(
    val toolKey: String,
    val autoAction: String? = null,
    val requestNonce: Long = System.nanoTime()
)

object ToolboxLinks {
    const val EXTRA_TOOL_KEY = "com.linshidehao.toolbox.extra.TOOL_KEY"
    const val EXTRA_AUTO_ACTION = "com.linshidehao.toolbox.extra.AUTO_ACTION"
    private const val LEGACY_EXTRA_TOOL_KEY = "com.example.extra.TOOL_KEY"
    private const val LEGACY_EXTRA_AUTO_ACTION = "com.example.extra.AUTO_ACTION"
    const val AUTO_ACTION_START_POMODORO = "start_pomodoro"

    fun parseToolKeyAndAction(
        extraToolKey: String?,
        extraAction: String?,
        dataScheme: String? = null,
        dataHost: String? = null,
        dataLastSegment: String? = null
    ): Pair<String, String?>? {
        val rawKey = extraToolKey?.trim()?.takeIf { it.isNotBlank() }
            ?: if (dataScheme == "lighttoolbox" && dataHost == "tool") {
                dataLastSegment?.trim()?.takeIf { it.isNotBlank() }
            } else {
                null
            }
            ?: return null

        val validKey = ToolId.fromKey(rawKey)?.key ?: return null
        val cleanAction = extraAction?.trim()?.takeIf { it.isNotBlank() }
        return validKey to cleanAction
    }

    fun parseLaunchIntent(intent: Intent?): LaunchToolRequest? {
        if (intent == null) return null
        val uri: Uri? = intent.data
        val parsed = parseToolKeyAndAction(
            extraToolKey = intent.getStringExtra(EXTRA_TOOL_KEY) ?: intent.getStringExtra(LEGACY_EXTRA_TOOL_KEY),
            extraAction = intent.getStringExtra(EXTRA_AUTO_ACTION) ?: intent.getStringExtra(LEGACY_EXTRA_AUTO_ACTION),
            dataScheme = uri?.scheme,
            dataHost = uri?.host,
            dataLastSegment = uri?.lastPathSegment
        ) ?: return null
        return LaunchToolRequest(
            toolKey = parsed.first,
            autoAction = parsed.second
        )
    }

    fun createToolLaunchIntent(
        context: Context,
        toolKey: String,
        autoAction: String? = null
    ): Intent {
        return Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = Uri.parse("lighttoolbox://tool/$toolKey")
            putExtra(EXTRA_TOOL_KEY, toolKey)
            if (!autoAction.isNullOrBlank()) {
                putExtra(EXTRA_AUTO_ACTION, autoAction)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
    }

    fun createToolPendingIntent(
        context: Context,
        toolKey: String,
        requestCode: Int,
        autoAction: String? = null
    ): PendingIntent {
        val intent = createToolLaunchIntent(context, toolKey, autoAction)
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
