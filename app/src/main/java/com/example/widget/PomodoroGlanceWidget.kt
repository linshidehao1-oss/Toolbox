package com.example.widget

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.linshidehao.toolbox.R
import com.example.data.PreferencesRepository
import com.example.data.WidgetAppearanceSettings
import com.example.data.local.ToolboxDatabase
import com.example.model.ToolId
import com.example.service.ActiveTimerController
import com.example.util.ToolboxLinks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.Calendar

class PomodoroWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PomodoroGlanceWidget()
}

class PomodoroGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val todayStart = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val (records, style) = withContext(Dispatchers.IO) {
            val list = ToolboxDatabase.getInstance(context).pomodoroRecordDao().observeAll().first()
            val appearance = PreferencesRepository(context).getWidgetAppearanceSnapshot()
            list to appearance
        }
        val todayMinutes = records.filter { it.completedAt >= todayStart }.sumOf { it.minutes }
        val todayCount = records.count { it.completedAt >= todayStart }
        val timerState = ActiveTimerController.pomodoroState.value

        provideContent {
            GlanceTheme {
                PomodoroWidgetContent(
                    context = context,
                    todayMinutes = todayMinutes,
                    todayCount = todayCount,
                    isRunning = timerState.isRunning,
                    remainingSeconds = timerState.remainingSeconds,
                    style = style
                )
            }
        }
    }

    @Composable
    private fun PomodoroWidgetContent(
        context: Context,
        todayMinutes: Int,
        todayCount: Int,
        isRunning: Boolean,
        remainingSeconds: Int,
        style: WidgetAppearanceSettings
    ) {
        val openIntent = ToolboxLinks.createToolLaunchIntent(context, ToolId.POMODORO.key)
        val quickStartIntent = ToolboxLinks.createToolLaunchIntent(
            context,
            ToolId.POMODORO.key,
            ToolboxLinks.AUTO_ACTION_START_POMODORO
        )
        val primaryText = WidgetStyleHelper.primaryTextColor(style)
        val secondaryText = WidgetStyleHelper.secondaryTextColor(style)
        val accentText = WidgetStyleHelper.accentTextColor(style)

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .appWidgetBackground()
                .background(
                    if (isRunning) WidgetStyleHelper.surfaceColor(style, dayTintRgb = 0xEEF2FF, nightTintRgb = 0x1E1B4B)
                    else WidgetStyleHelper.surfaceColor(style)
                )
                .cornerRadius(22.dp)
                .padding(14.dp)
                .clickable(actionStartActivity(openIntent)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isRunning) "专注计时中" else "番茄专注",
                    style = TextStyle(
                        color = primaryText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = GlanceModifier.defaultWeight()
                )
                Text(
                    text = "今日 ${todayCount} 次",
                    style = TextStyle(
                        color = secondaryText,
                        fontSize = 11.sp
                    )
                )
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            if (isRunning && remainingSeconds > 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                val baseMs = SystemClock.elapsedRealtime() + remainingSeconds * 1000L
                val rv = RemoteViews(context.packageName, R.layout.widget_pomodoro_chronometer).apply {
                    setChronometerCountDown(R.id.pomodoro_widget_chronometer, true)
                    setChronometer(R.id.pomodoro_widget_chronometer, baseMs, "%s", true)
                    val colorInt = if (style.textMode == "LIGHT") 0xFFE0E7FF.toInt() else 0xFF4338CA.toInt()
                    setTextColor(R.id.pomodoro_widget_chronometer, colorInt)
                }
                AndroidRemoteViews(remoteViews = rv)
            } else {
                Text(
                    text = "已专注 $todayMinutes 分钟",
                    style = TextStyle(
                        color = accentText,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            Spacer(modifier = GlanceModifier.height(8.dp))

            Box(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .background(WidgetStyleHelper.chipColor(style, if (isRunning) 0x059669 else 0x4F46E5))
                    .cornerRadius(12.dp)
                    .padding(vertical = 8.dp, horizontal = 10.dp)
                    .clickable(actionStartActivity(if (isRunning) openIntent else quickStartIntent)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isRunning) "查看实时计时器" else "开始 25 分钟专注",
                    style = TextStyle(
                        color = GlanceTheme.colors.onPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
            }
        }
    }
}

