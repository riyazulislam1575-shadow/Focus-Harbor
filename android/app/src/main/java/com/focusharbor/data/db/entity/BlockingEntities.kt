package com.focusharbor.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tracked_apps")
data class TrackedAppEntity(
    @PrimaryKey
    val packageName: String,
    val displayName: String,
    val blockMode: String = "none",
    val dailyLimitMinutes: Int? = null,
    val category: String = "general",
    val shortFormSubType: String? = null,
    val isNsfwScanTarget: Boolean = false,
    val isScrollDelayTarget: Boolean = false,
)

@Entity(tableName = "blocked_websites")
data class BlockedWebsiteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val domainOrUrlPattern: String,
    val createdAt: Long,
)

@Entity(tableName = "schedules")
data class ScheduleEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val fixed: Boolean = false,
    val type: String = "regular",
    val startTime: String,
    val endTime: String,
    val activeDays: String,
    val date: String? = null,
    val template: String = "custom",
    val apps: String = "[]",
    val silenceNotifications: Boolean = false,
    val honesty: Boolean = false,
    val isActive: Boolean = false,
)
