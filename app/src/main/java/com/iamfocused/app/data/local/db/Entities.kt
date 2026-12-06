package com.iamfocused.app.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.iamfocused.app.domain.model.SessionStatus
import com.iamfocused.app.domain.model.StrictnessLevel

@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nameEn: String,
    val nameBn: String,
    val colorHex: Long,
    val isDefaultBcs: Boolean = false,
    val sortOrder: Int = 0,
    val isArchived: Boolean = false
)

@Entity(tableName = "time_slots")
data class TimeSlotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val startMinutes: Int, // 0..1439
    val endMinutes: Int,   // 0..1439 (supports overnight if end < start)
    val daysBitmask: Int,
    val subjectId: Long,
    val strictness: StrictnessLevel = StrictnessLevel.STRICT,
    val autoDnd: Boolean = true,
    val isEnabled: Boolean = false
)

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: Long,
    val slotId: Long? = null,
    val startedAtMs: Long,
    val plannedEndAtMs: Long,
    val actualEndAtMs: Long,
    val status: SessionStatus,
    val blockedAttempts: Int = 0,
    val dateEpochDay: Long
)

