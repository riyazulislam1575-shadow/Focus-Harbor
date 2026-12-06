package com.focusharbor.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

// Calm Space persistence carve-out: ONLY Brain Dump (WorryJournalEntry) and Worry Time (WorryTimeSchedule) persist (local-only).
// Breathing Exercise, Mindful Pause, Grounding Exercise, and Thought Labeling store zero rows (05_Schema.md §2.14).

@Entity(tableName = "worry_journal_entries")
data class WorryJournalEntryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val text: String,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(tableName = "worry_time_schedules")
data class WorryTimeScheduleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val scheduledTime: String = "18:00",
    val durationMinutes: Int = 15,
    val reminderEnabled: Boolean = true,
    val savedWorryText: String? = null,
    val createdAt: Long,
)
