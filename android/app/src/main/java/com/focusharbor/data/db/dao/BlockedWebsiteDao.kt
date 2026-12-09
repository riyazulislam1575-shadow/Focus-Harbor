package com.focusharbor.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.focusharbor.data.db.entity.BlockedWebsiteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BlockedWebsiteDao {

    @Query("SELECT * FROM blocked_websites ORDER BY createdAt ASC, id ASC")
    fun observeAll(): Flow<List<BlockedWebsiteEntity>>

    @Query("SELECT * FROM blocked_websites ORDER BY createdAt ASC, id ASC")
    suspend fun getAll(): List<BlockedWebsiteEntity>

    @Query("SELECT * FROM blocked_websites WHERE domainOrUrlPattern = :domain LIMIT 1")
    suspend fun getByDomain(domain: String): BlockedWebsiteEntity?

    @Query("SELECT COUNT(*) FROM blocked_websites")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: BlockedWebsiteEntity): Long

    @Query("DELETE FROM blocked_websites WHERE id = :id")
    suspend fun deleteById(id: Long)
}
