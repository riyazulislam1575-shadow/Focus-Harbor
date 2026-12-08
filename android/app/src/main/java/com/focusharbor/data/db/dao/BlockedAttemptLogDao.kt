package com.focusharbor.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.focusharbor.data.db.entity.BlockedAttemptLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BlockedAttemptLogDao {

    @Insert
    suspend fun insert(entry: BlockedAttemptLogEntity): Long

    @Query("SELECT * FROM blocked_attempt_logs ORDER BY occurredAt DESC")
    fun observeAll(): Flow<List<BlockedAttemptLogEntity>>

    @Query("SELECT * FROM blocked_attempt_logs WHERE occurredAt >= :sinceEpochMs ORDER BY occurredAt ASC")
    suspend fun getSince(sinceEpochMs: Long): List<BlockedAttemptLogEntity>
}
