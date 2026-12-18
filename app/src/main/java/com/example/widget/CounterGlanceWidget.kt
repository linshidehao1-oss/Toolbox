package com.example.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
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
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.data.local.CounterItemEntity
import com.example.data.local.LocalToolboxRepository
import com.example.data.local.ToolboxDatabase
import com.example.model.ToolId
import com.example.util.ToolboxLinks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class CounterWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CounterGlanceWidget()
}

class StepCounterWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val counterId = parameters[KEY_COUNTER_ID] ?: return
        val deltaSign = parameters[KEY_DELTA_SIGN] ?: 1
        withContext(Dispatchers.IO) {
            val dao = ToolboxDatabase.getInstance(context).counterItemDao()
            val item = dao.observeAll().first().firstOrNull { it.id == counterId }
            if (item != null) {
                val next = (item.count + item.step * deltaSign).coerceAtLeast(0)
                dao.update(item.copy(count = next, updatedAt = System.currentTimeMillis()))
            }
        }
        CounterGlanceWidget().updateAll(context)
    }

    companion object {
        val KEY_COUNTER_ID = ActionParameters.Key<Long>("counter_id")
        val KEY_DELTA_SIGN = ActionParameters.Key<Int>("delta_sign")
    }
}

class CounterGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val item = withContext(Dispatchers.IO) {
            val db = ToolboxDatabase.getInstance(context)
            LocalToolboxRepository(db).ensureSeeded()
            db.counterItemDao().observeAll().first().firstOrNull()
        }

        provideContent {
            GlanceTheme {
                CounterWidgetContent(context, item)
            }
        }
    }

    @Composable
    private fun CounterWidgetContent(context: Context, item: CounterItemEntity?) {
        val launchIntent = ToolboxLinks.createToolLaunchIntent(context, ToolId.COUNTER.key)
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .appWidgetBackground()
                .background(GlanceTheme.colors.surface)
                .cornerRadius(20.dp)
                .padding(14.dp)
                .clickable(actionStartActivity(launchIntent)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (item == null) {
                Text(
                    text = "计数器",
                    style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = "点击创建计数项目",
                    style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp)
                )
            } else {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.title,
                        maxLines = 1,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = GlanceModifier.defaultWeight()
                    )
                    Text(
                        text = "目标 ${item.target}",
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurfaceVariant,
                            fontSize = 11.sp
                        )
                    )
                }

                Spacer(modifier = GlanceModifier.height(8.dp))

                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = GlanceModifier
                            .size(40.dp)
                            .background(GlanceTheme.colors.surfaceVariant)
                            .cornerRadius(12.dp)
                            .clickable(
                                actionRunCallback<StepCounterWidgetAction>(
                                    actionParametersOf(
                                        StepCounterWidgetAction.KEY_COUNTER_ID to item.id,
                                        StepCounterWidgetAction.KEY_DELTA_SIGN to -1
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "−",
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurface,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }

                    Spacer(modifier = GlanceModifier.width(10.dp))

                    Text(
                        text = "${item.count}",
                        style = TextStyle(
                            color = GlanceTheme.colors.primary,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = GlanceModifier.defaultWeight()
                    )

                    Spacer(modifier = GlanceModifier.width(10.dp))

                    Box(
                        modifier = GlanceModifier
                            .size(40.dp)
                            .background(GlanceTheme.colors.primary)
                            .cornerRadius(12.dp)
                            .clickable(
                                actionRunCallback<StepCounterWidgetAction>(
                                    actionParametersOf(
                                        StepCounterWidgetAction.KEY_COUNTER_ID to item.id,
                                        StepCounterWidgetAction.KEY_DELTA_SIGN to 1
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "+",
                            style = TextStyle(
                                color = GlanceTheme.colors.onPrimary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }
    }
}
