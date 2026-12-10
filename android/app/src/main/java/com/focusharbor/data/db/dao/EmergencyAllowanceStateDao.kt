package com.focusharbor.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.focusharbor.data.db.entity.EmergencyAllowanceStateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface EmergencyAllowanceStateDao {
    @Query("SELECT * FROM emergency_allowance_state WHERE id = 1")
    suspend fun getOnce(): EmergencyAllowanceStateEntity?

    @Query("SELECT * FROM emergency_allowance_state WHERE id = 1")
    fun observe(): Flow<EmergencyAllowanceStateEntity?>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(state: EmergencyAllowanceStateEntity): Long

    @Update
    suspend fun update(state: EmergencyAllowanceStateEntity)
}
