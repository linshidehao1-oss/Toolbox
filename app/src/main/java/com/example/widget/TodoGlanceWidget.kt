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
import androidx.glance.text.TextDecoration
import androidx.glance.text.TextStyle
import com.example.data.PreferencesRepository
import com.example.data.WidgetAppearanceSettings
import com.example.data.local.TodoItemEntity
import com.example.data.local.ToolboxDatabase
import com.example.model.ToolId
import com.example.util.ToolboxLinks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class TodoWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodoGlanceWidget()
}

class ToggleTodoWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val todoId = parameters[KEY_TODO_ID] ?: return
        withContext(Dispatchers.IO) {
            val dao = ToolboxDatabase.getInstance(context).todoItemDao()
            val item = dao.observeAll().first().firstOrNull { it.id == todoId }
            if (item != null) {
                dao.update(item.copy(isDone = !item.isDone))
            }
        }
        TodoGlanceWidget().updateAll(context)
    }

    companion object {
        val KEY_TODO_ID = ActionParameters.Key<Long>("todo_id")
    }
}

class TodoGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val (items, style) = withContext(Dispatchers.IO) {
            val list = ToolboxDatabase.getInstance(context).todoItemDao().observeAll().first()
            val appearance = PreferencesRepository(context).getWidgetAppearanceSnapshot()
            list to appearance
        }
        val pendingCount = items.count { !it.isDone }
        val visibleItems = items.take(4)

        provideContent {
            GlanceTheme {
                TodoWidgetContent(
                    context = context,
                    pendingCount = pendingCount,
                    items = visibleItems,
                    style = style
                )
            }
        }
    }

    @Composable
    private fun TodoWidgetContent(
        context: Context,
        pendingCount: Int,
        items: List<TodoItemEntity>,
        style: WidgetAppearanceSettings
    ) {
        val launchIntent = ToolboxLinks.createToolLaunchIntent(context, ToolId.TODO_LIST.key)
        val primaryText = WidgetStyleHelper.primaryTextColor(style)
        val secondaryText = WidgetStyleHelper.secondaryTextColor(style)

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .appWidgetBackground()
                .background(WidgetStyleHelper.surfaceColor(style))
                .cornerRadius(22.dp)
                .padding(14.dp)
                .clickable(actionStartActivity(launchIntent)),
            verticalAlignment = Alignment.Top
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "待办清单",
                    style = TextStyle(
                        color = primaryText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = GlanceModifier.defaultWeight()
                )
                Box(
                    modifier = GlanceModifier
                        .background(WidgetStyleHelper.chipColor(style, 0x4F46E5))
                        .cornerRadius(10.dp)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                        .clickable(actionStartActivity(launchIntent))
                ) {
                    Text(
                        text = if (pendingCount > 0) "待完成 $pendingCount · +" else "+ 新建",
                        style = TextStyle(
                            color = GlanceTheme.colors.onPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(8.dp))

            if (items.isEmpty()) {
                Box(
                    modifier = GlanceModifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "暂无待办，点击添加今日任务",
                        style = TextStyle(
                            color = secondaryText,
                            fontSize = 13.sp
                        )
                    )
                }
            } else {
                items.forEach { todo ->
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable(
                                actionRunCallback<ToggleTodoWidgetAction>(
                                    actionParametersOf(ToggleTodoWidgetAction.KEY_TODO_ID to todo.id)
                                )
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = GlanceModifier
                                .size(22.dp)
                                .background(
                                    if (todo.isDone) WidgetStyleHelper.chipColor(style, 0x10B981)
                                    else WidgetStyleHelper.subtleBoxColor(style)
                                )
                                .cornerRadius(6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (todo.isDone) "✓" else "",
                                style = TextStyle(
                                    color = primaryText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                        Spacer(modifier = GlanceModifier.width(8.dp))
                        Text(
                            text = todo.title,
                            maxLines = 1,
                            style = TextStyle(
                                color = if (todo.isDone) secondaryText else primaryText,
                                fontSize = 13.sp,
                                textDecoration = if (todo.isDone) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            modifier = GlanceModifier.defaultWeight()
                        )
                    }
                }
            }
        }
    }
}

