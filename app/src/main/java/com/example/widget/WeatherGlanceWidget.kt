package com.example.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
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
import com.example.data.CachedWidgetWeather
import com.example.data.PreferencesRepository
import com.example.data.WidgetAppearanceSettings
import com.example.model.ToolId
import com.example.util.ToolboxLinks
import com.example.worker.BackgroundSyncScheduler
import com.example.worker.ToolboxSyncWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

class WeatherWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WeatherGlanceWidget()
}

class RefreshWeatherWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        BackgroundSyncScheduler.triggerImmediateSync(context, ToolboxSyncWorker.TARGET_WEATHER)
    }
}

class WeatherGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val (weather, style) = withContext(Dispatchers.IO) {
            val prefs = PreferencesRepository(context)
            prefs.getCachedWidgetWeatherSnapshot() to prefs.getWidgetAppearanceSnapshot()
        }
        provideContent {
            GlanceTheme {
                WeatherWidgetContent(context, weather, style)
            }
        }
    }

    @Composable
    private fun WeatherWidgetContent(
        context: Context,
        weather: CachedWidgetWeather?,
        style: WidgetAppearanceSettings
    ) {
        val openIntent = ToolboxLinks.createToolLaunchIntent(context, ToolId.ONLINE_WEATHER.key)
        val (dayTint, nightTint) = WidgetStyleHelper.weatherAccentColors(weather?.weatherCode ?: -1)
        val primaryText = WidgetStyleHelper.primaryTextColor(style)
        val secondaryText = WidgetStyleHelper.secondaryTextColor(style)
        val accentText = WidgetStyleHelper.accentTextColor(style, 0xFF0369A1, 0xFF7DD3FC)

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .appWidgetBackground()
                .background(WidgetStyleHelper.surfaceColor(style, dayTintRgb = dayTint, nightTintRgb = nightTint))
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
                    text = weather?.cityName ?: "城市天气",
                    maxLines = 1,
                    style = TextStyle(
                        color = primaryText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = GlanceModifier.defaultWeight()
                )
                Box(
                    modifier = GlanceModifier
                        .background(WidgetStyleHelper.chipColor(style, dayTint))
                        .cornerRadius(10.dp)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                        .clickable(actionRunCallback<RefreshWeatherWidgetAction>())
                ) {
                    Text(
                        text = "刷新",
                        style = TextStyle(
                            color = GlanceTheme.colors.onPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            if (weather == null) {
                Text(
                    text = "暂无缓存天气",
                    style = TextStyle(color = secondaryText, fontSize = 14.sp)
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = "点击右上角刷新或进入天气工具",
                    style = TextStyle(color = secondaryText, fontSize = 11.sp)
                )
            } else {
                val aqiLabel = weather.euAqi?.let { " · AQI $it" }.orEmpty()
                Text(
                    text = "${String.format(Locale.US, "%.1f", weather.currentTemp)}${weather.tempUnit} · ${weather.weatherDesc}",
                    style = TextStyle(
                        color = accentText,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = "${WidgetFormatters.formatShortSyncTime(weather.updatedAtMillis)}$aqiLabel",
                    style = TextStyle(
                        color = secondaryText,
                        fontSize = 11.sp
                    )
                )
            }
        }
    }
}

