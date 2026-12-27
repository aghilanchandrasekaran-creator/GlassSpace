package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits ORDER BY createdAt ASC")
    fun observeAllHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits ORDER BY createdAt ASC")
    suspend fun getAllHabitsOnce(): List<HabitEntity>

    @Query("SELECT * FROM habits WHERE id = :habitId LIMIT 1")
    suspend fun getHabitById(habitId: Long): HabitEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertHabit(habit: HabitEntity): Long

    @Query("UPDATE habits SET title = :title WHERE id = :habitId")
    suspend fun updateHabitTitle(habitId: Long, title: String): Int

    @Query("UPDATE habits SET reminderEnabled = :enabled, reminderHour = :hour, reminderMinute = :minute WHERE id = :habitId")
    suspend fun updateHabitReminder(habitId: Long, enabled: Boolean, hour: Int?, minute: Int?): Int

    @Query("SELECT * FROM habits WHERE reminderEnabled = 1 AND reminderHour IS NOT NULL AND reminderMinute IS NOT NULL")
    suspend fun getHabitsWithReminders(): List<HabitEntity>

    @Query("DELETE FROM habits WHERE id = :habitId")
    suspend fun deleteHabitById(habitId: Long): Int

    @Query("SELECT * FROM habit_logs")
    fun observeAllLogs(): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs")
    suspend fun getAllLogsOnce(): List<HabitLogEntity>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND dateKey = :dateKey LIMIT 1")
    suspend fun getLog(habitId: Long, dateKey: Int): HabitLogEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLogIgnore(log: HabitLogEntity): Long

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND dateKey = :dateKey")
    suspend fun deleteLog(habitId: Long, dateKey: Int): Int

    @Transaction
    suspend fun toggleLogAtomic(
        habitId: Long,
        dateKey: Int,
        completedAt: Long = System.currentTimeMillis(),
    ): Boolean {
        val insertedRowId = insertLogIgnore(
            HabitLogEntity(
                habitId = habitId,
                dateKey = dateKey,
                completedAt = completedAt,
            )
        )
        return if (insertedRowId != -1L) {
            true
        } else {
            deleteLog(habitId, dateKey)
            false
        }
    }

    @Transaction
    suspend fun completeLogIfAbsent(
        habitId: Long,
        dateKey: Int,
        completedAt: Long = System.currentTimeMillis(),
    ): Boolean {
        return insertLogIgnore(
            HabitLogEntity(
                habitId = habitId,
                dateKey = dateKey,
                completedAt = completedAt,
            )
        ) != -1L
    }
}
