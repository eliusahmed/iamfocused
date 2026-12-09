package com.iamfocused.app.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.TypeConverter
import androidx.room.Update
import com.iamfocused.app.domain.model.SessionStatus
import com.iamfocused.app.domain.model.StrictnessLevel
import kotlinx.coroutines.flow.Flow

class FocusTypeConverters {
    @TypeConverter
    fun fromStrictness(value: StrictnessLevel): String = value.name

    @TypeConverter
    fun toStrictness(value: String): StrictnessLevel =
        StrictnessLevel.entries.find { it.name == value } ?: StrictnessLevel.STANDARD

    @TypeConverter
    fun fromStatus(value: SessionStatus): String = value.name

    @TypeConverter
    fun toStatus(value: String): SessionStatus =
        SessionStatus.entries.find { it.name == value } ?: SessionStatus.COMPLETED
}

@Dao
interface SubjectDao {
    @Query("SELECT * FROM subjects WHERE sortOrder >= 0 AND isArchived = 0 ORDER BY sortOrder ASC, id ASC")
    fun observeActiveSubjects(): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM subjects ORDER BY sortOrder ASC, id ASC")
    fun observeAllSubjects(): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM subjects ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllOnce(): List<SubjectEntity>

    @Query("SELECT COUNT(*) FROM subjects")
    suspend fun countAll(): Int

    @Query("SELECT * FROM subjects WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SubjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(subjects: List<SubjectEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(subject: SubjectEntity): Long

    @Update
    suspend fun update(subject: SubjectEntity)
}

@Dao
interface TimeSlotDao {
    @Query("SELECT * FROM time_slots ORDER BY startMinutes ASC")
    fun observeAllSlots(): Flow<List<TimeSlotEntity>>

    @Query("SELECT * FROM time_slots ORDER BY startMinutes ASC")
    suspend fun getAllOnce(): List<TimeSlotEntity>

    @Query("SELECT * FROM time_slots WHERE isEnabled = 1 ORDER BY startMinutes ASC")
    suspend fun getEnabledSlots(): List<TimeSlotEntity>

    @Query("SELECT * FROM time_slots WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): TimeSlotEntity?

    @Query("SELECT COUNT(*) FROM time_slots")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(slot: TimeSlotEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(slots: List<TimeSlotEntity>)

    @Update
    suspend fun update(slot: TimeSlotEntity)

    @Query("DELETE FROM time_slots WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE time_slots SET subjectId = :fallbackSubjectId WHERE subjectId = :oldSubjectId")
    suspend fun reassignSubject(oldSubjectId: Long, fallbackSubjectId: Long)
}

@Dao
interface FocusSessionDao {
    @Query("SELECT * FROM focus_sessions WHERE dateEpochDay >= :fromEpochDay ORDER BY startedAtMs DESC")
    fun observeSessionsSince(fromEpochDay: Long): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions WHERE dateEpochDay = :epochDay")
    fun observeSessionsForDay(epochDay: Long): Flow<List<FocusSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: FocusSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(sessions: List<FocusSessionEntity>)

    @Query("SELECT * FROM focus_sessions ORDER BY startedAtMs DESC")
    suspend fun getAllOnce(): List<FocusSessionEntity>

    @Query("DELETE FROM focus_sessions")
    suspend fun deleteAll()

    @Query(
        """
        UPDATE focus_sessions
        SET actualEndAtMs = :actualEndAtMs,
            status = :status,
            blockedAttempts = :blockedAttempts
        WHERE id = :sessionId
        """
    )
    suspend fun finishSession(
        sessionId: Long,
        actualEndAtMs: Long,
        status: SessionStatus,
        blockedAttempts: Int
    )
}

