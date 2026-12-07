package com.iamfocused.app

import com.iamfocused.app.data.local.db.FocusSessionEntity
import com.iamfocused.app.data.local.db.SubjectEntity
import com.iamfocused.app.data.local.db.TimeSlotEntity
import com.iamfocused.app.data.repository.FocusRepository
import com.iamfocused.app.domain.model.DayBitmask
import com.iamfocused.app.domain.model.SessionStatus
import com.iamfocused.app.domain.model.StrictnessLevel
import com.iamfocused.app.domain.model.UserSettings
import com.iamfocused.app.service.SlotScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDateTime

class FocusDomainTests {

    @Test
    fun `day bitmask sat to thu excludes friday only`() {
        assertFalse(DayBitmask.contains(DayBitmask.SAT_TO_THU, DayOfWeek.FRIDAY))
        assertTrue(DayBitmask.contains(DayBitmask.SAT_TO_THU, DayOfWeek.SATURDAY))
        assertTrue(DayBitmask.contains(DayBitmask.SAT_TO_THU, DayOfWeek.THURSDAY))
    }

    @Test
    fun `slot scheduler skips friday when using sat to thu schedule`() {
        val slot = TimeSlotEntity(
            id = 1,
            label = "Morning",
            startMinutes = 8 * 60,
            endMinutes = 11 * 60,
            daysBitmask = DayBitmask.SAT_TO_THU,
            subjectId = 1,
            isEnabled = true
        )
        // Thursday 2026-12-03 at 09:00 (after 08:00 start) -> should skip Friday and land on Saturday 2026-12-05 08:00
        val thursdayMorning = LocalDateTime.of(2026, 12, 3, 9, 0)
        val next = SlotScheduler.computeNextStartDateTime(slot, thursdayMorning)
        assertNotNull(next)
        assertEquals(DayOfWeek.SATURDAY, next!!.dayOfWeek)
        assertEquals(LocalDateTime.of(2026, 12, 5, 8, 0), next)
    }

    @Test
    fun `slot scheduler handles overnight duration`() {
        val overnightSlot = TimeSlotEntity(
            id = 2,
            label = "Late Night",
            startMinutes = 22 * 60,
            endMinutes = 1 * 60 + 30,
            daysBitmask = DayBitmask.EVERYDAY,
            subjectId = 2,
            isEnabled = true
        )
        assertEquals(210, SlotScheduler.computeSlotDurationMinutes(overnightSlot))
    }

    @Test
    fun `streak counts consecutive active days`() {
        val today = 20000L
        val map = mapOf(
            today to 120,
            today - 1 to 180,
            today - 2 to 90,
            today - 4 to 200
        )
        assertEquals(3, FocusRepository.computeStreak(map, today))
    }

    @Test
    fun `session duration caps at planned end`() {
        val session = FocusSessionEntity(
            id = 1,
            subjectId = 1,
            startedAtMs = 1_000_000L,
            plannedEndAtMs = 1_000_000L + 60 * 60_000L,
            actualEndAtMs = 1_000_000L + 75 * 60_000L,
            status = SessionStatus.COMPLETED,
            dateEpochDay = 20000L
        )
        assertEquals(60, FocusRepository.sessionDurationMinutes(session))
    }

    @Test
    fun `longest streak finds historical max across gaps`() {
        val map = mapOf(
            100L to 60,
            101L to 45,
            102L to 90,
            103L to 30,
            106L to 50,
            107L to 70
        )
        assertEquals(4, FocusRepository.computeLongestStreak(map))
    }

    @Test
    fun `period stats aggregates subject breakdown and completion`() {
        val subjectMap = mapOf(
            1L to SubjectEntity(id = 1L, nameEn = "Bangla", nameBn = "বাংলা", colorHex = 0xFF2E7D32),
            2L to SubjectEntity(id = 2L, nameEn = "English", nameBn = "ইংরেজি", colorHex = 0xFF1565C0)
        )
        val sessions = listOf(
            FocusSessionEntity(
                id = 1L,
                subjectId = 1L,
                startedAtMs = 0L,
                plannedEndAtMs = 45 * 60_000L,
                actualEndAtMs = 45 * 60_000L,
                status = SessionStatus.COMPLETED,
                blockedAttempts = 2,
                dateEpochDay = 20000L
            ),
            FocusSessionEntity(
                id = 2L,
                subjectId = 2L,
                startedAtMs = 0L,
                plannedEndAtMs = 60 * 60_000L,
                actualEndAtMs = 20 * 60_000L,
                status = SessionStatus.CANCELLED_EARLY,
                blockedAttempts = 5,
                dateEpochDay = 20000L
            ),
            FocusSessionEntity(
                id = 3L,
                subjectId = 1L,
                startedAtMs = 0L,
                plannedEndAtMs = 30 * 60_000L,
                actualEndAtMs = 30 * 60_000L,
                status = SessionStatus.COMPLETED,
                blockedAttempts = 1,
                dateEpochDay = 20000L
            )
        )
        val period = FocusRepository.computePeriodStats(sessions, subjectMap)
        assertEquals(95, period.totalMinutes)
        assertEquals(3, period.sessionCount)
        assertEquals(2, period.completedCount)
        assertEquals(8, period.blockedAttempts)
        assertEquals(2, period.subjectBreakdown.size)
        assertEquals(1L, period.subjectBreakdown[0].subjectId)
        assertEquals(75, period.subjectBreakdown[0].totalMinutes)
        assertEquals(2, period.subjectBreakdown[0].sessionCount)
    }

    @Test
    fun `default strictness is standard`() {
        assertEquals(StrictnessLevel.STANDARD, UserSettings().defaultStrictness)
    }
}

