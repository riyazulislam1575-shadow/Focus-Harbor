package com.focusharbor.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.focusharbor.data.db.entity.ScheduleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ScheduleDao {

    @Query("SELECT * FROM schedules")
    fun observeAll(): Flow<List<ScheduleEntity>>

    @Query("SELECT * FROM schedules")
    suspend fun getAll(): List<ScheduleEntity>

    @Query("SELECT * FROM schedules WHERE id = :id")
    suspend fun getById(id: String): ScheduleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ScheduleEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(entity: ScheduleEntity): Long

    @Query("UPDATE schedules SET isActive = :enabled WHERE id = :id")
    suspend fun updateEnabled(id: String, enabled: Boolean)

    @Query("DELETE FROM schedules WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE schedules SET fixed = 1, name = :name WHERE id = :id")
    suspend fun enforceFixedMetadata(id: String, name: String)

    /**
     * Mirrors `core.js` `ensureFixedProfiles()`:
     * - Missing fixed profile -> insert with `enabled/isActive = false`, `fixed = true`, `name` unchanged, `date = today`.
     * - Existing fixed profile -> ensure `fixed = true` and canonical `name` remain unchanged while preserving user edits.
     */
    @Transaction
    suspend fun ensureFixedProfiles(defaults: List<ScheduleEntity>) {
        for (spec in defaults) {
            val existing = getById(spec.id)
            if (existing == null) {
                insertIfAbsent(spec)
            } else if (!existing.fixed || existing.name != spec.name) {
                enforceFixedMetadata(spec.id, spec.name)
            }
        }
    }
}
