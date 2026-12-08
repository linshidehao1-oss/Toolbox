package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CalcHistoryEntity::class,
        DecisionPresetEntity::class,
        TeleprompterScriptEntity::class,
        ScoreMatchEntity::class,
        DayEventEntity::class,
        CounterItemEntity::class,
        PomodoroRecordEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ToolboxDatabase : RoomDatabase() {
    abstract fun calcHistoryDao(): CalcHistoryDao
    abstract fun decisionPresetDao(): DecisionPresetDao
    abstract fun teleprompterScriptDao(): TeleprompterScriptDao
    abstract fun scoreMatchDao(): ScoreMatchDao
    abstract fun dayEventDao(): DayEventDao
    abstract fun counterItemDao(): CounterItemDao
    abstract fun pomodoroRecordDao(): PomodoroRecordDao

    companion object {
        @Volatile
        private var INSTANCE: ToolboxDatabase? = null

        fun getInstance(context: Context): ToolboxDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ToolboxDatabase::class.java,
                    "toolbox.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
