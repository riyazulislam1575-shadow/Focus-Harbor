package com.focusharbor.data.db.entity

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
)

@Entity(tableName = "emergency_allowance_state")
data class EmergencyAllowanceStateEntity(
    @PrimaryKey
    val id: Int = 1,
    val remainingSecondsToday: Int = 1800,
    val extraGrant1UsedToday: Boolean = false,
    val extraGrant2UsedToday: Boolean = false,
    val lastResetAt: Long,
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
