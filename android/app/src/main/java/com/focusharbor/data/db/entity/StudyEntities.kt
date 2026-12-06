package com.focusharbor.data.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val color: String,
    val createdAt: Long,
    val archived: Boolean = false,
)

// TODO(agent): 05_Schema.md §2.5 defines Subject.id as String while §2.4/§2.6/§2.8 note linkedSubjectId/subjectId as Long?.
// Using String? here so Room foreign keys match SubjectEntity.id cleanly without a SQLite type mismatch.
@Entity(
    tableName = "pomodoro_sessions",
    indices = [
        Index(value = ["startedAt"]),
        Index(value = ["status"]),
        Index(value = ["linkedSubjectId"]),
    ],
    foreignKeys = [
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["linkedSubjectId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
)
data class PomodoroSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val segmentType: String,
    val plannedDurationSeconds: Int,
    val actualDurationSeconds: Int? = null,
    val status: String,
    val strict: Boolean = false,
    val linkedSubjectId: String? = null,
    val startedAt: Long,
    val endedAt: Long? = null,
    val cycleIndex: Int,
)

@Entity(
    tableName = "study_sessions",
    indices = [
        Index(value = ["subjectId", "startedAt"]),
        Index(value = ["startedAt"]),
        Index(value = ["pomodoroSessionId"]),
    ],
    foreignKeys = [
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subjectId"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = PomodoroSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["pomodoroSessionId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
)
data class StudySessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val subjectId: String? = null,
    val pomodoroSessionId: Long? = null,
    val durationSeconds: Int,
    val startedAt: Long,
    val endedAt: Long,
    val source: String,
)

@Entity(tableName = "study_goal")
data class StudyGoalEntity(
    @PrimaryKey
    val id: Int = 1,
    val dailyGoalMinutes: Int = 240,
    val updatedAt: Long,
)

@Entity(
    tableName = "todo_tasks",
    indices = [Index(value = ["subjectId"])],
    foreignKeys = [
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subjectId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
)
data class TodoTaskEntity(
    @PrimaryKey
    val id: String,
    val subjectId: String? = null,
    val title: String,
    val isCompleted: Boolean = false,
)
