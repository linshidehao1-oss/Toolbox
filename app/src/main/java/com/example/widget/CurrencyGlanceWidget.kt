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
import com.example.data.PreferencesRepository
import com.example.data.WidgetAppearanceSettings
import com.example.model.ToolId
import com.example.network.ExchangeRateSnapshot
import com.example.network.OnlinePayloadParsers
import com.example.util.ToolboxLinks
import com.example.worker.BackgroundSyncScheduler
import com.example.worker.ToolboxSyncWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

class CurrencyWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CurrencyGlanceWidget()
}

class RefreshCurrencyWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        BackgroundSyncScheduler.triggerImmediateSync(context, ToolboxSyncWorker.TARGET_CURRENCY)
    }
}

class CurrencyGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val (pair, style) = withContext(Dispatchers.IO) {
            val prefs = PreferencesRepository(context)
            val (raw, ts) = prefs.getCachedRatesRawSnapshot()
            val decoded = raw?.let { OnlinePayloadParsers.decodeSnapshot(it) }
            (decoded to ts) to prefs.getWidgetAppearanceSnapshot()
        }

        provideContent {
            GlanceTheme {
                CurrencyWidgetContent(context, pair.first, pair.second, style)
            }
        }
    }

    @Composable
    private fun CurrencyWidgetContent(
        context: Context,
        snapshot: ExchangeRateSnapshot?,
        updatedAt: Long,
        style: WidgetAppearanceSettings
    ) {
        val openIntent = ToolboxLinks.createToolLaunchIntent(context, ToolId.ONLINE_CURRENCY.key)
        val primaryText = WidgetStyleHelper.primaryTextColor(style)
        val secondaryText = WidgetStyleHelper.secondaryTextColor(style)
        val accentText = WidgetStyleHelper.accentTextColor(style, 0xFF047857, 0xFF6EE7B7)

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .appWidgetBackground()
                .background(WidgetStyleHelper.surfaceColor(style, dayTintRgb = 0xECFDF5, nightTintRgb = 0x064E3B))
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
                    text = "汇率速查",
                    style = TextStyle(
                        color = primaryText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = GlanceModifier.defaultWeight()
                )
                Box(
                    modifier = GlanceModifier
                        .background(WidgetStyleHelper.chipColor(style, 0x059669))
                        .cornerRadius(10.dp)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                        .clickable(actionRunCallback<RefreshCurrencyWidgetAction>())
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

            if (snapshot == null) {
                Text(
                    text = "暂无汇率缓存",
                    style = TextStyle(color = secondaryText, fontSize = 14.sp)
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = "点击刷新拉取 160+ 公共汇率",
                    style = TextStyle(color = secondaryText, fontSize = 11.sp)
                )
            } else {
                Text(
                    text = WidgetFormatters.formatCurrencyWidgetPrimary(snapshot, "CNY"),
                    style = TextStyle(
                        color = accentText,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                val eurRate = OnlinePayloadParsers.computeCrossRate(100.0, "EUR", "CNY", snapshot)
                val jpyRate = OnlinePayloadParsers.computeCrossRate(100.0, "JPY", "CNY", snapshot)
                val secondary = buildString {
                    if (eurRate != null) append("100 EUR ≈ ${String.format(Locale.US, "%.1f", eurRate)} CNY")
                    if (jpyRate != null) {
                        if (isNotEmpty()) append(" · ")
                        append("100 JPY ≈ ${String.format(Locale.US, "%.2f", jpyRate)}")
                    }
                }
                if (secondary.isNotBlank()) {
                    Spacer(modifier = GlanceModifier.height(3.dp))
                    Text(
                        text = secondary,
                        maxLines = 1,
                        style = TextStyle(color = primaryText, fontSize = 11.sp)
                    )
                }
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = "${snapshot.source} · ${WidgetFormatters.formatShortSyncTime(updatedAt)}",
                    maxLines = 1,
                    style = TextStyle(color = secondaryText, fontSize = 10.sp)
                )
            }
        }
    }
}

