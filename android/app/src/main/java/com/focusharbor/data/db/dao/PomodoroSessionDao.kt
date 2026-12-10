package com.focusharbor.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.focusharbor.data.db.entity.PomodoroSessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PomodoroSessionDao {

    @Query("SELECT * FROM pomodoro_sessions ORDER BY startedAt DESC, id DESC LIMIT :limit")
    fun observeRecent(limit: Int = 50): Flow<List<PomodoroSessionEntity>>

    @Query("SELECT * FROM pomodoro_sessions ORDER BY startedAt DESC, id DESC")
    suspend fun getAll(): List<PomodoroSessionEntity>

    @Query("SELECT * FROM pomodoro_sessions WHERE id = :id")
    suspend fun getById(id: Long): PomodoroSessionEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: PomodoroSessionEntity): Long

    @Update
    suspend fun update(entity: PomodoroSessionEntity)
}
