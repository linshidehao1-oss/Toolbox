package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CalcHistoryEntity::class,
        DecisionPresetEntity::class,
        TeleprompterScriptEntity::class,
        ScoreMatchEntity::class,
        DayEventEntity::class,
        CounterItemEntity::class,
        PomodoroRecordEntity::class,
        TodoItemEntity::class
    ],
    version = 2,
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
    abstract fun todoItemDao(): TodoItemDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `todo_items` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `categoryTag` TEXT NOT NULL,
                        `isDone` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var INSTANCE: ToolboxDatabase? = null

        fun getInstance(context: Context): ToolboxDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ToolboxDatabase::class.java,
                    "toolbox.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
