package com.focusharbor.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "blocked_attempt_logs",
    indices = [Index(value = ["occurredAt"])],
)
data class BlockedAttemptLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val packageName: String,
    val shortFormSubType: String? = null,
    val attemptNumber: Int,
    val occurredAt: Long,
)

@Entity(
    tableName = "pause_logs",
    indices = [Index(value = ["startedAt"])],
)
data class PauseLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val durationMinutes: Int,
    val actualUsedSeconds: Int,
    val scopeDescription: String,
    val sourceAction: String,
    val drawnFrom: String,
    val startedAt: Long,
    val endedAt: Long? = null,
    @ColumnInfo(defaultValue = "0")
    val startedElapsedRealtimeMs: Long = 0L,
    val endedElapsedRealtimeMs: Long? = null,
    @ColumnInfo(defaultValue = "-1")
    val startedBootCount: Int = -1,
    @ColumnInfo(defaultValue = "0")
    val allowancePeriodStartAt: Long = 0L,
    val targetPackageName: String? = null,
)

@Entity(tableName = "emergency_allowance_state")
data class EmergencyAllowanceStateEntity(
    @PrimaryKey
    val id: Int = 1,
    val remainingSecondsToday: Int = 1800,
    val extraGrant1UsedToday: Boolean = false,
    val extraGrant2UsedToday: Boolean = false,
    val lastResetAt: Long,
    @ColumnInfo(defaultValue = "0")
    val lastMeteredWallTime: Long = 0L,
    @ColumnInfo(defaultValue = "0")
    val lastMeteredElapsedRealtimeMs: Long = 0L,
    @ColumnInfo(defaultValue = "-1")
    val lastMeteredBootCount: Int = -1,
    @ColumnInfo(defaultValue = "0")
    val lastMeteredRemainderMs: Int = 0,
    @ColumnInfo(defaultValue = "0")
    val lastObservedWallTime: Long = 0L,
    @ColumnInfo(defaultValue = "0")
    val lastObservedElapsedRealtimeMs: Long = 0L,
    @ColumnInfo(defaultValue = "-1")
    val lastObservedBootCount: Int = -1,
    @ColumnInfo(defaultValue = "'00:00'")
    val resetTimeSnapshot: String = "00:00",
    @ColumnInfo(defaultValue = "'UTC'")
    val resetZoneId: String = "UTC",
    @ColumnInfo(defaultValue = "0")
    val resetScheduleAnchorAt: Long = 0L,
    @ColumnInfo(defaultValue = "0")
    val resetScheduleAnchorElapsedRealtimeMs: Long = 0L,
    @ColumnInfo(defaultValue = "-1")
    val resetScheduleAnchorBootCount: Int = -1,
)

@Entity(tableName = "notification_silence_rules")
data class NotificationSilenceRuleEntity(
    @PrimaryKey
    val packageName: String,
    val isSilenced: Boolean = false,
)

@Entity(tableName = "report_aggregate_daily")
data class ReportAggregateDailyEntity(
    @PrimaryKey
    val date: String,
    val screenTimeMinutes: Int = 0,
    val focusMinutes: Int = 0,
    val studyMinutes: Int = 0,
    val blockedAttempts: Int = 0,
    val timeSavedMinutes: Int = 0,
)
