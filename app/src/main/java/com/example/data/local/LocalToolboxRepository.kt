package com.example.data.local

import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Calendar
import java.util.TimeZone

class LocalToolboxRepository(private val db: ToolboxDatabase) {
    private val calcDao = db.calcHistoryDao()
    private val decisionDao = db.decisionPresetDao()
    private val scriptDao = db.teleprompterScriptDao()
    private val scoreDao = db.scoreMatchDao()
    private val dayDao = db.dayEventDao()
    private val counterDao = db.counterItemDao()
    private val pomodoroDao = db.pomodoroRecordDao()
    private val todoDao = db.todoItemDao()

    val calcHistory: Flow<List<CalcHistoryEntity>> = calcDao.observeAll()
    val decisionPresets: Flow<List<DecisionPresetEntity>> = decisionDao.observeAll()
    val teleprompterScripts: Flow<List<TeleprompterScriptEntity>> = scriptDao.observeAll()
    val scoreMatches: Flow<List<ScoreMatchEntity>> = scoreDao.observeAll()
    val dayEvents: Flow<List<DayEventEntity>> = dayDao.observeAll()
    val counters: Flow<List<CounterItemEntity>> = counterDao.observeAll()
    val pomodoroRecords: Flow<List<PomodoroRecordEntity>> = pomodoroDao.observeAll()
    val todoItems: Flow<List<TodoItemEntity>> = todoDao.observeAll()

    suspend fun ensureSeeded() {
        if (decisionDao.count() == 0) {
            val defaults = listOf(
                DecisionPresetEntity(
                    title = "今天吃什么",
                    optionsJson = Json.encodeToString(listOf("麻辣烫", "黄焖鸡", "轻食沙拉", "牛肉面", "寿司", "盖浇饭")),
                    isBuiltIn = true,
                    updatedAt = 4L
                ),
                DecisionPresetEntity(
                    title = "周末干嘛",
                    optionsJson = Json.encodeToString(listOf("看电影", "逛公园", "宅家游戏", "喝咖啡", "去运动")),
                    isBuiltIn = true,
                    updatedAt = 3L
                ),
                DecisionPresetEntity(
                    title = "喝什么饮品",
                    optionsJson = Json.encodeToString(listOf("美式咖啡", "生椰拿铁", "杨枝甘露", "柠檬茶", "乌龙奶茶")),
                    isBuiltIn = true,
                    updatedAt = 2L
                ),
                DecisionPresetEntity(
                    title = "谁去拿外卖",
                    optionsJson = Json.encodeToString(listOf("猜拳决定", "上轮那位", "运气最差", "大冒险")),
                    isBuiltIn = true,
                    updatedAt = 1L
                )
            )
            decisionDao.insertAll(defaults)
        }

        if (scriptDao.count() == 0) {
            scriptDao.insert(
                TeleprompterScriptEntity(
                    title = "开场白示例台本",
                    content = "大家好，欢迎来到今天的分享！\n\n" +
                        "录制口播或演讲时，常常因为紧张而忘词。\n" +
                        "使用轻巧提词器，你可以自由调节滚动速度、字号大小，还可以开启镜像模式配合专业提词板使用。\n\n" +
                        "你的台本会自动保存在设备本地，随时打开继续录制！"
                )
            )
        }

        if (counterDao.count() == 0) {
            counterDao.insertAll(
                listOf(
                    CounterItemEntity(title = "日常计数", count = 0, step = 1, target = 100),
                    CounterItemEntity(title = "每日喝水 (杯)", count = 0, step = 1, target = 8)
                )
            )
        }

        if (dayDao.count() == 0) {
            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                val now = Calendar.getInstance()
                clear()
                set(now.get(Calendar.YEAR) + 1, Calendar.JANUARY, 1)
            }
            dayDao.insert(
                DayEventEntity(
                    title = "${Calendar.getInstance().get(Calendar.YEAR) + 1} 年元旦",
                    targetUtcMillis = cal.timeInMillis,
                    categoryTag = "节日",
                    isPinned = true
                )
            )
        }
    }

    // Calculator
    suspend fun addCalcStep(expression: String, result: String) {
        calcDao.insert(CalcHistoryEntity(expression = expression, result = result))
    }

    suspend fun deleteCalcStep(id: Long) = calcDao.deleteById(id)
    suspend fun clearCalcHistory() = calcDao.clearAll()

    // Decision Wheel
    suspend fun saveDecisionPreset(title: String, options: List<String>, existingId: Long? = null): Long {
        val json = Json.encodeToString(options)
        return if (existingId != null && existingId > 0L) {
            decisionDao.update(
                DecisionPresetEntity(
                    id = existingId,
                    title = title,
                    optionsJson = json,
                    isBuiltIn = false,
                    updatedAt = System.currentTimeMillis()
                )
            )
            existingId
        } else {
            decisionDao.insert(
                DecisionPresetEntity(
                    title = title,
                    optionsJson = json,
                    isBuiltIn = false,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun deleteDecisionPreset(id: Long) = decisionDao.deleteById(id)

    fun parseOptions(optionsJson: String): List<String> =
        runCatching { Json.decodeFromString<List<String>>(optionsJson) }.getOrDefault(emptyList())

    // Teleprompter
    suspend fun saveScript(title: String, content: String, existingId: Long? = null): Long {
        return if (existingId != null && existingId > 0L) {
            scriptDao.update(
                TeleprompterScriptEntity(
                    id = existingId,
                    title = title,
                    content = content,
                    updatedAt = System.currentTimeMillis()
                )
            )
            existingId
        } else {
            scriptDao.insert(
                TeleprompterScriptEntity(
                    title = title,
                    content = content,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun deleteScript(id: Long) = scriptDao.deleteById(id)

    // Scoreboard
    suspend fun addScoreMatch(teamA: String, teamB: String, scoreA: Int, scoreB: Int) {
        scoreDao.insert(
            ScoreMatchEntity(teamA = teamA, teamB = teamB, scoreA = scoreA, scoreB = scoreB)
        )
    }

    suspend fun deleteScoreMatch(id: Long) = scoreDao.deleteById(id)
    suspend fun clearScoreMatches() = scoreDao.clearAll()

    // Days Counter
    suspend fun saveDayEvent(
        title: String,
        targetUtcMillis: Long,
        categoryTag: String,
        isPinned: Boolean,
        existingId: Long? = null
    ) {
        if (existingId != null && existingId > 0L) {
            dayDao.update(
                DayEventEntity(
                    id = existingId,
                    title = title,
                    targetUtcMillis = targetUtcMillis,
                    categoryTag = categoryTag,
                    isPinned = isPinned
                )
            )
        } else {
            dayDao.insert(
                DayEventEntity(
                    title = title,
                    targetUtcMillis = targetUtcMillis,
                    categoryTag = categoryTag,
                    isPinned = isPinned
                )
            )
        }
    }

    suspend fun toggleDayPin(event: DayEventEntity) {
        dayDao.update(event.copy(isPinned = !event.isPinned))
    }

    suspend fun deleteDayEvent(id: Long) = dayDao.deleteById(id)

    // Counters
    suspend fun addCounter(title: String, step: Int, target: Int) {
        counterDao.insert(
            CounterItemEntity(title = title, count = 0, step = step, target = target)
        )
    }

    suspend fun updateCounter(item: CounterItemEntity) {
        counterDao.update(item.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteCounter(id: Long) = counterDao.deleteById(id)

    // Pomodoro
    suspend fun recordPomodoroSession(minutes: Int) {
        pomodoroDao.insert(PomodoroRecordEntity(minutes = minutes))
    }

    suspend fun clearPomodoroRecords() = pomodoroDao.clearAll()

    // Todos
    suspend fun addTodo(title: String, categoryTag: String) {
        todoDao.insert(TodoItemEntity(title = title, categoryTag = categoryTag, isDone = false))
    }

    suspend fun toggleTodo(item: TodoItemEntity) {
        todoDao.update(item.copy(isDone = !item.isDone))
    }

    suspend fun deleteTodo(id: Long) = todoDao.deleteById(id)

    suspend fun clearCompletedTodos() = todoDao.clearCompleted()

    // Clear all local user records & re-seed starter items
    suspend fun resetAllLocalData() {
        calcDao.clearAll()
        decisionDao.clearAll()
        scriptDao.clearAll()
        scoreDao.clearAll()
        dayDao.clearAll()
        counterDao.clearAll()
        pomodoroDao.clearAll()
        todoDao.clearAll()
        ensureSeeded()
    }
}
