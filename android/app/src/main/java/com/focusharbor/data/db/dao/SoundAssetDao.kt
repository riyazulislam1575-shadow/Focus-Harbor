package com.focusharbor.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.focusharbor.data.db.entity.SoundAssetEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SoundAssetDao {

    @Query("SELECT * FROM sound_assets")
    fun observeAll(): Flow<List<SoundAssetEntity>>

    @Query("SELECT COUNT(*) FROM sound_assets")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIfAbsent(assets: List<SoundAssetEntity>)
}
