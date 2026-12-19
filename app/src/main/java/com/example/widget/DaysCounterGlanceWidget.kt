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
import com.example.data.PreferencesRepository
import com.example.data.WidgetAppearanceSettings
import com.example.data.local.DayEventEntity
import com.example.data.local.LocalToolboxRepository
import com.example.data.local.ToolboxDatabase
import com.example.model.ToolId
import com.example.util.ToolboxLinks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class DaysCounterWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DaysCounterGlanceWidget()
}

class DaysCounterGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val (topEvent, style) = withContext(Dispatchers.IO) {
            val db = ToolboxDatabase.getInstance(context)
            LocalToolboxRepository(db).ensureSeeded()
            val ev = db.dayEventDao().observeAll().first().firstOrNull()
            val appearance = PreferencesRepository(context).getWidgetAppearanceSnapshot()
            ev to appearance
        }
        val local = Calendar.getInstance()
        val todayUtcMillis = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
        }.timeInMillis

        provideContent {
            GlanceTheme {
                DaysWidgetContent(context, topEvent, todayUtcMillis, style)
            }
        }
    }

    @Composable
    private fun DaysWidgetContent(
        context: Context,
        event: DayEventEntity?,
        todayUtcMillis: Long,
        style: WidgetAppearanceSettings
    ) {
        val launchIntent = ToolboxLinks.createToolLaunchIntent(context, ToolId.DAYS_COUNTER.key)
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val primaryText = WidgetStyleHelper.primaryTextColor(style)
        val secondaryText = WidgetStyleHelper.secondaryTextColor(style)
        val accentText = WidgetStyleHelper.accentTextColor(style, 0xFF0E7490, 0xFF67E8F9)

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .appWidgetBackground()
                .background(WidgetStyleHelper.surfaceColor(style, dayTintRgb = 0xECFEFF, nightTintRgb = 0x082F49))
                .cornerRadius(22.dp)
                .padding(14.dp)
                .clickable(actionStartActivity(launchIntent)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (event == null) {
                Text(
                    text = "数日子",
                    style = TextStyle(
                        color = primaryText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = "点击添加重要纪念日或倒数目标",
                    style = TextStyle(color = secondaryText, fontSize = 12.sp)
                )
            } else {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = event.title,
                        maxLines = 1,
                        style = TextStyle(
                            color = primaryText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = GlanceModifier.defaultWeight()
                    )
                    Box(
                        modifier = GlanceModifier
                            .background(WidgetStyleHelper.chipColor(style, 0x0891B2))
                            .cornerRadius(8.dp)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = event.categoryTag,
                            style = TextStyle(
                                color = GlanceTheme.colors.onPrimary,
                                fontSize = 10.sp
                            )
                        )
                    }
                }
                Spacer(modifier = GlanceModifier.height(8.dp))
                Text(
                    text = WidgetFormatters.formatDayEventHeadline(event.targetUtcMillis, todayUtcMillis),
                    style = TextStyle(
                        color = accentText,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = "目标日期 ${fmt.format(Date(event.targetUtcMillis))}",
                    style = TextStyle(
                        color = secondaryText,
                        fontSize = 11.sp
                    )
                )
            }
        }
    }
}

