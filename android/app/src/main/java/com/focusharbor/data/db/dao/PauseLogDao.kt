package com.focusharbor.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.focusharbor.data.db.entity.PauseLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PauseLogDao {
    @Query("SELECT * FROM pause_logs ORDER BY startedAt DESC, id DESC")
    fun observeAll(): Flow<List<PauseLogEntity>>

    @Query("SELECT * FROM pause_logs ORDER BY startedAt DESC, id DESC")
    suspend fun getAll(): List<PauseLogEntity>

    @Query("SELECT * FROM pause_logs WHERE endedAt IS NULL ORDER BY startedAt ASC, id ASC")
    suspend fun getActive(): List<PauseLogEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entry: PauseLogEntity): Long

    @Update
    suspend fun update(entry: PauseLogEntity)

    @Query("DELETE FROM pause_logs WHERE endedAt IS NOT NULL")
    suspend fun clearHistory()
}
