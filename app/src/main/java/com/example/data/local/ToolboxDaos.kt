package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CalcHistoryDao {
    @Query("SELECT * FROM calc_history ORDER BY createdAt DESC LIMIT 100")
    fun observeAll(): Flow<List<CalcHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: CalcHistoryEntity)

    @Query("DELETE FROM calc_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM calc_history")
    suspend fun clearAll()
}

@Dao
interface DecisionPresetDao {
    @Query("SELECT * FROM decision_presets ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<DecisionPresetEntity>>

    @Query("SELECT COUNT(*) FROM decision_presets")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: DecisionPresetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<DecisionPresetEntity>)

    @Update
    suspend fun update(item: DecisionPresetEntity)

    @Query("DELETE FROM decision_presets WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM decision_presets")
    suspend fun clearAll()
}

@Dao
interface TeleprompterScriptDao {
    @Query("SELECT * FROM teleprompter_scripts ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<TeleprompterScriptEntity>>

    @Query("SELECT COUNT(*) FROM teleprompter_scripts")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: TeleprompterScriptEntity): Long

    @Update
    suspend fun update(item: TeleprompterScriptEntity)

    @Query("DELETE FROM teleprompter_scripts WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM teleprompter_scripts")
    suspend fun clearAll()
}

@Dao
interface ScoreMatchDao {
    @Query("SELECT * FROM score_matches ORDER BY createdAt DESC LIMIT 50")
    fun observeAll(): Flow<List<ScoreMatchEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ScoreMatchEntity)

    @Query("DELETE FROM score_matches WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM score_matches")
    suspend fun clearAll()
}

@Dao
interface DayEventDao {
    @Query("SELECT * FROM day_events ORDER BY isPinned DESC, targetUtcMillis ASC")
    fun observeAll(): Flow<List<DayEventEntity>>

    @Query("SELECT COUNT(*) FROM day_events")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: DayEventEntity): Long

    @Update
    suspend fun update(item: DayEventEntity)

    @Query("DELETE FROM day_events WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM day_events")
    suspend fun clearAll()
}

@Dao
interface CounterItemDao {
    @Query("SELECT * FROM counter_items ORDER BY id ASC")
    fun observeAll(): Flow<List<CounterItemEntity>>

    @Query("SELECT COUNT(*) FROM counter_items")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: CounterItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<CounterItemEntity>)

    @Update
    suspend fun update(item: CounterItemEntity)

    @Query("DELETE FROM counter_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM counter_items")
    suspend fun clearAll()
}

@Dao
interface PomodoroRecordDao {
    @Query("SELECT * FROM pomodoro_records ORDER BY completedAt DESC LIMIT 100")
    fun observeAll(): Flow<List<PomodoroRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: PomodoroRecordEntity)

    @Query("DELETE FROM pomodoro_records")
    suspend fun clearAll()
}

@Dao
interface TodoItemDao {
    @Query("SELECT * FROM todo_items ORDER BY isDone ASC, createdAt DESC")
    fun observeAll(): Flow<List<TodoItemEntity>>

    @Query("SELECT COUNT(*) FROM todo_items")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: TodoItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<TodoItemEntity>)

    @Update
    suspend fun update(item: TodoItemEntity)

    @Query("DELETE FROM todo_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM todo_items WHERE isDone = 1")
    suspend fun clearCompleted()

    @Query("DELETE FROM todo_items")
    suspend fun clearAll()
}
