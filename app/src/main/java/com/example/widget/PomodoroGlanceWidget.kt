package com.example.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.clickable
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

        val records = withContext(Dispatchers.IO) {
            ToolboxDatabase.getInstance(context).pomodoroRecordDao().observeAll().first()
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
                    remainingSeconds = timerState.remainingSeconds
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
        remainingSeconds: Int
    ) {
        val openIntent = ToolboxLinks.createToolLaunchIntent(context, ToolId.POMODORO.key)
        val quickStartIntent = ToolboxLinks.createToolLaunchIntent(
            context,
            ToolId.POMODORO.key,
            ToolboxLinks.AUTO_ACTION_START_POMODORO
        )
        val mins = remainingSeconds / 60
        val secs = remainingSeconds % 60
        val clockStr = "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .appWidgetBackground()
                .background(GlanceTheme.colors.surface)
                .cornerRadius(20.dp)
                .padding(14.dp)
                .clickable(actionStartActivity(openIntent)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "番茄专注",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = GlanceModifier.defaultWeight()
                )
                Text(
                    text = "今日 ${todayCount} 次",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                )
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            Text(
                text = if (isRunning) "专注中 $clockStr" else "已专注 $todayMinutes 分钟",
                style = TextStyle(
                    color = GlanceTheme.colors.primary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
            )

            Spacer(modifier = GlanceModifier.height(8.dp))

            Box(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .background(GlanceTheme.colors.primaryContainer)
                    .cornerRadius(12.dp)
                    .padding(vertical = 8.dp, horizontal = 10.dp)
                    .clickable(actionStartActivity(if (isRunning) openIntent else quickStartIntent)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isRunning) "查看计时器" else "开始 25 分钟专注",
                    style = TextStyle(
                        color = GlanceTheme.colors.onPrimaryContainer,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
            }
        }
    }
}
