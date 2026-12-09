package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "calc_history")
data class CalcHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val expression: String,
    val result: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "decision_presets")
data class DecisionPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val optionsJson: String,
    val isBuiltIn: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "teleprompter_scripts")
data class TeleprompterScriptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "score_matches")
data class ScoreMatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val teamA: String,
    val teamB: String,
    val scoreA: Int,
    val scoreB: Int,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "day_events")
data class DayEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val targetUtcMillis: Long,
    val categoryTag: String = "纪念日",
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "counter_items")
data class CounterItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val count: Int = 0,
    val step: Int = 1,
    val target: Int = 100,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "pomodoro_records")
data class PomodoroRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val minutes: Int,
    val completedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "todo_items")
data class TodoItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val categoryTag: String = "今日",
    val isDone: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
