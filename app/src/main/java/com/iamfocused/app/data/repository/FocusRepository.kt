package com.iamfocused.app.data.repository

import com.iamfocused.app.data.local.db.FocusedDatabase
import com.iamfocused.app.data.local.db.FocusSessionEntity
import com.iamfocused.app.data.local.db.SubjectEntity
import com.iamfocused.app.data.local.db.TimeSlotEntity
import com.iamfocused.app.data.local.prefs.FocusPreferences
import com.iamfocused.app.domain.model.ActiveLockState
import com.iamfocused.app.domain.model.AppLanguage
import com.iamfocused.app.domain.model.DailyStudyPoint
import com.iamfocused.app.domain.model.SessionStatus
import com.iamfocused.app.domain.model.StrictnessLevel
import com.iamfocused.app.domain.model.SubjectStudySummary
import com.iamfocused.app.domain.model.ThemeMode
import com.iamfocused.app.domain.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import kotlin.math.max

class FocusRepository(
    private val db: FocusedDatabase,
    private val prefs: FocusPreferences
) {
    private val subjectDao = db.subjectDao()
    private val slotDao = db.timeSlotDao()
    private val sessionDao = db.focusSessionDao()

    val activeLockFlow: Flow<ActiveLockState> = prefs.activeLockFlow
    val userSettingsFlow: Flow<UserSettings> = prefs.userSettingsFlow
    val subjectsFlow: Flow<List<SubjectEntity>> = subjectDao.observeActiveSubjects()
    val slotsFlow: Flow<List<TimeSlotEntity>> = slotDao.observeAllSlots()

    suspend fun ensureSeeded() {
        if (subjectDao.countAll() == 0) {
            subjectDao.insertAll(FocusedDatabase.DEFAULT_BCS_SUBJECTS)
        }
        if (slotDao.countAll() == 0) {
            slotDao.insertAll(FocusedDatabase.DEFAULT_STARTER_SLOTS)
        }
    }

    suspend fun addCustomSubject(nameEn: String, nameBn: String, colorHex: Long): Long {
        val count = subjectDao.countAll()
        return subjectDao.insert(
            SubjectEntity(
                nameEn = nameEn.trim(),
                nameBn = nameBn.ifBlank { nameEn }.trim(),
                colorHex = colorHex,
                isDefaultBcs = false,
                sortOrder = count + 1
            )
        )
    }

    suspend fun upsertTimeSlot(slot: TimeSlotEntity): Long {
        return if (slot.id == 0L) {
            slotDao.insert(slot)
        } else {
            slotDao.update(slot)
            slot.id
        }
    }

    suspend fun toggleTimeSlot(slot: TimeSlotEntity, enabled: Boolean) {
        slotDao.update(slot.copy(isEnabled = enabled))
    }

    suspend fun deleteTimeSlot(id: Long) {
        slotDao.deleteById(id)
    }

    suspend fun getEnabledSlots(): List<TimeSlotEntity> = slotDao.getEnabledSlots()

    suspend fun getSlotById(id: Long): TimeSlotEntity? = slotDao.getById(id)

    suspend fun getSubjectById(id: Long): SubjectEntity? = subjectDao.getById(id)

    suspend fun startLockSession(
        subjectId: Long,
        slotId: Long?,
        durationSeconds: Long,
        strictness: StrictnessLevel,
        previousDndFilter: Int
    ): ActiveLockState {
        val now = System.currentTimeMillis()
        val safeSeconds = durationSeconds.coerceAtLeast(6L)
        val durationMs = if (safeSeconds > (Long.MAX_VALUE - now) / 1000L) {
            Long.MAX_VALUE - now
        } else {
            safeSeconds * 1000L
        }
        val endAt = now + durationMs
        val subject = subjectDao.getById(subjectId)
        val sessionId = sessionDao.insert(
            FocusSessionEntity(
                subjectId = subjectId,
                slotId = slotId,
                startedAtMs = now,
                plannedEndAtMs = endAt,
                actualEndAtMs = endAt,
                status = SessionStatus.COMPLETED,
                blockedAttempts = 0,
                dateEpochDay = LocalDate.now().toEpochDay()
            )
        )
        val state = ActiveLockState(
            isLocked = true,
            sessionId = sessionId,
            subjectId = subjectId,
            subjectNameEn = subject?.nameEn ?: "General Study",
            subjectNameBn = subject?.nameBn ?: "সাধারণ পড়াশোনা",
            startedAtMs = now,
            endAtMs = endAt,
            strictness = strictness,
            previousDndFilter = previousDndFilter,
            blockedAttempts = 0
        )
        prefs.setActiveLock(state)
        return state
    }

    suspend fun finishLockSession(completedNaturally: Boolean): ActiveLockState {
        val active = prefs.getActiveLock()
        if (active.sessionId > 0L) {
            val actualEnd = if (completedNaturally) active.endAtMs else System.currentTimeMillis()
            sessionDao.finishSession(
                sessionId = active.sessionId,
                actualEndAtMs = max(active.startedAtMs, actualEnd),
                status = if (completedNaturally) SessionStatus.COMPLETED else SessionStatus.CANCELLED_EARLY,
                blockedAttempts = active.blockedAttempts
            )
        }
        prefs.clearActiveLock()
        return active
    }

    suspend fun incrementBlockedAttempts() = prefs.incrementBlockedAttempts()

    suspend fun getActiveLock(): ActiveLockState = prefs.getActiveLock()

    suspend fun getUserSettings(): UserSettings = prefs.getUserSettings()

    suspend fun updateSettings(transform: (UserSettings) -> UserSettings) =
        prefs.updateSettings(transform)

    fun observeTodayMinutes(): Flow<Int> {
        val today = LocalDate.now().toEpochDay()
        return sessionDao.observeSessionsForDay(today).combine(activeLockFlow) { sessions, active ->
            val finishedMins = sessions
                .filter { it.id != active.sessionId || !active.isLocked }
                .sumOf { sessionDurationMinutes(it) }
            val activeElapsedMins = if (active.isLocked && active.startedAtMs > 0L) {
                ((System.currentTimeMillis() - active.startedAtMs) / 60_000L).toInt().coerceAtLeast(0)
            } else 0
            finishedMins + activeElapsedMins
        }
    }

    fun observeStatsSince(daysBack: Long): Flow<StatsSnapshot> {
        val today = LocalDate.now().toEpochDay()
        val fromDay = today - daysBack
        return combine(
            sessionDao.observeSessionsSince(fromDay),
            subjectsFlow,
            activeLockFlow
        ) { sessions, subjects, active ->
            val finished = sessions.filter { !active.isLocked || it.id != active.sessionId }
            val subjectMap = subjects.associateBy { it.id }

            val todayMinutes = finished.filter { it.dateEpochDay == today }.sumOf { sessionDurationMinutes(it) }
            val weekMinutes = finished.filter { it.dateEpochDay >= today - 6 }.sumOf { sessionDurationMinutes(it) }
            val totalMinutes = finished.sumOf { sessionDurationMinutes(it) }
            val totalBlockedAttempts = finished.sumOf { it.blockedAttempts }

            val bySubject = finished
                .groupBy { it.subjectId }
                .map { (subId, list) ->
                    val sub = subjectMap[subId]
                    SubjectStudySummary(
                        subjectId = subId,
                        nameEn = sub?.nameEn ?: "Study",
                        nameBn = sub?.nameBn ?: "পড়াশোনা",
                        colorHex = sub?.colorHex ?: 0xFF1B5E4A,
                        totalMinutes = list.sumOf { sessionDurationMinutes(it) }
                    )
                }
                .filter { it.totalMinutes > 0 }
                .sortedByDescending { it.totalMinutes }

            val byDay = finished
                .groupBy { it.dateEpochDay }
                .mapValues { (_, list) -> list.sumOf { sessionDurationMinutes(it) } }

            val dailyPoints = (0..daysBack.toInt()).map { offset ->
                val day = fromDay + offset
                DailyStudyPoint(epochDay = day, totalMinutes = byDay[day] ?: 0)
            }

            val streakDays = computeStreak(byDay, today)

            StatsSnapshot(
                todayMinutes = todayMinutes,
                weekMinutes = weekMinutes,
                totalMinutes = totalMinutes,
                streakDays = streakDays,
                totalBlockedAttempts = totalBlockedAttempts,
                subjectBreakdown = bySubject,
                dailyHeatmap = dailyPoints,
                recentSessions = finished.take(15)
            )
        }
    }

    suspend fun clearAllStats() {
        sessionDao.deleteAll()
    }

    suspend fun exportBackupJson(): String {
        val settings = prefs.getUserSettings()
        val subjects = subjectDao.getAllOnce()
        val slots = slotDao.getAllOnce()
        val sessions = sessionDao.getAllOnce()

        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAtMs", System.currentTimeMillis())

        val settingsObj = JSONObject().apply {
            put("examTitle", settings.examTitle)
            put("examEpochDay", settings.examEpochDay)
            put("dailyGoalMinutes", settings.dailyGoalMinutes)
            put("language", settings.language.code)
            put("themeMode", settings.themeMode.name)
            put("defaultStrictness", settings.defaultStrictness.name)
            put("autoDndQuickLock", settings.autoDndQuickLock)
            put("whitelistedPackages", JSONArray(settings.whitelistedPackages.toList()))
        }
        root.put("settings", settingsObj)

        val subjectsArr = JSONArray()
        subjects.forEach { s ->
            subjectsArr.put(JSONObject().apply {
                put("id", s.id)
                put("nameEn", s.nameEn)
                put("nameBn", s.nameBn)
                put("colorHex", s.colorHex)
                put("isDefaultBcs", s.isDefaultBcs)
                put("sortOrder", s.sortOrder)
                put("isArchived", s.isArchived)
            })
        }
        root.put("subjects", subjectsArr)

        val slotsArr = JSONArray()
        slots.forEach { slot ->
            slotsArr.put(JSONObject().apply {
                put("id", slot.id)
                put("label", slot.label)
                put("startMinutes", slot.startMinutes)
                put("endMinutes", slot.endMinutes)
                put("daysBitmask", slot.daysBitmask)
                put("subjectId", slot.subjectId)
                put("strictness", slot.strictness.name)
                put("autoDnd", slot.autoDnd)
                put("isEnabled", slot.isEnabled)
            })
        }
        root.put("slots", slotsArr)

        val sessionsArr = JSONArray()
        sessions.forEach { sess ->
            sessionsArr.put(JSONObject().apply {
                put("id", sess.id)
                put("subjectId", sess.subjectId)
                put("slotId", sess.slotId ?: -1L)
                put("startedAtMs", sess.startedAtMs)
                put("plannedEndAtMs", sess.plannedEndAtMs)
                put("actualEndAtMs", sess.actualEndAtMs)
                put("status", sess.status.name)
                put("blockedAttempts", sess.blockedAttempts)
                put("dateEpochDay", sess.dateEpochDay)
            })
        }
        root.put("sessions", sessionsArr)

        return root.toString(2)
    }

    suspend fun importBackupJson(jsonText: String): Boolean {
        return runCatching {
            val root = JSONObject(jsonText)
            root.optJSONObject("settings")?.let { s ->
                val wlArr = s.optJSONArray("whitelistedPackages")
                val wlSet = mutableSetOf<String>()
                if (wlArr != null) {
                    for (i in 0 until wlArr.length()) {
                        wlSet += wlArr.getString(i)
                    }
                }
                prefs.updateSettings { current ->
                    current.copy(
                        examTitle = s.optString("examTitle", current.examTitle),
                        examEpochDay = s.optLong("examEpochDay", current.examEpochDay),
                        dailyGoalMinutes = s.optInt("dailyGoalMinutes", current.dailyGoalMinutes),
                        language = AppLanguage.entries.find { it.code == s.optString("language") } ?: current.language,
                        themeMode = ThemeMode.entries.find { it.name == s.optString("themeMode") } ?: current.themeMode,
                        defaultStrictness = StrictnessLevel.entries.find { it.name == s.optString("defaultStrictness") } ?: current.defaultStrictness,
                        autoDndQuickLock = s.optBoolean("autoDndQuickLock", current.autoDndQuickLock),
                        whitelistedPackages = wlSet
                    )
                }
            }

            root.optJSONArray("subjects")?.let { arr ->
                val list = mutableListOf<SubjectEntity>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    list += SubjectEntity(
                        id = o.getLong("id"),
                        nameEn = o.getString("nameEn"),
                        nameBn = o.getString("nameBn"),
                        colorHex = o.getLong("colorHex"),
                        isDefaultBcs = o.optBoolean("isDefaultBcs", false),
                        sortOrder = o.optInt("sortOrder", i + 1),
                        isArchived = o.optBoolean("isArchived", false)
                    )
                }
                if (list.isNotEmpty()) subjectDao.insertAll(list)
            }

            root.optJSONArray("slots")?.let { arr ->
                val list = mutableListOf<TimeSlotEntity>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    list += TimeSlotEntity(
                        id = o.getLong("id"),
                        label = o.getString("label"),
                        startMinutes = o.getInt("startMinutes"),
                        endMinutes = o.getInt("endMinutes"),
                        daysBitmask = o.getInt("daysBitmask"),
                        subjectId = o.getLong("subjectId"),
                        strictness = StrictnessLevel.entries.find { it.name == o.optString("strictness") }
                            ?: StrictnessLevel.STRICT,
                        autoDnd = o.optBoolean("autoDnd", true),
                        isEnabled = o.optBoolean("isEnabled", false)
                    )
                }
                if (list.isNotEmpty()) slotDao.insertAll(list)
            }

            root.optJSONArray("sessions")?.let { arr ->
                val list = mutableListOf<FocusSessionEntity>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val slotIdRaw = o.optLong("slotId", -1L)
                    list += FocusSessionEntity(
                        id = o.getLong("id"),
                        subjectId = o.getLong("subjectId"),
                        slotId = slotIdRaw.takeIf { it > 0L },
                        startedAtMs = o.getLong("startedAtMs"),
                        plannedEndAtMs = o.getLong("plannedEndAtMs"),
                        actualEndAtMs = o.getLong("actualEndAtMs"),
                        status = SessionStatus.entries.find { it.name == o.optString("status") }
                            ?: SessionStatus.COMPLETED,
                        blockedAttempts = o.optInt("blockedAttempts", 0),
                        dateEpochDay = o.getLong("dateEpochDay")
                    )
                }
                if (list.isNotEmpty()) sessionDao.insertAll(list)
            }
            true
        }.getOrDefault(false)
    }

    companion object {
        fun sessionDurationMinutes(session: FocusSessionEntity): Int {
            val end = minOf(session.actualEndAtMs, session.plannedEndAtMs)
            val diffMs = (end - session.startedAtMs).coerceAtLeast(0L)
            return (diffMs / 60_000L).toInt()
        }

        fun computeStreak(minutesByDay: Map<Long, Int>, todayEpochDay: Long): Int {
            var streak = 0
            var cursor = if ((minutesByDay[todayEpochDay] ?: 0) > 0) todayEpochDay else todayEpochDay - 1
            while ((minutesByDay[cursor] ?: 0) > 0) {
                streak++
                cursor--
            }
            return streak
        }
    }
}

data class StatsSnapshot(
    val todayMinutes: Int = 0,
    val weekMinutes: Int = 0,
    val totalMinutes: Int = 0,
    val streakDays: Int = 0,
    val totalBlockedAttempts: Int = 0,
    val subjectBreakdown: List<SubjectStudySummary> = emptyList(),
    val dailyHeatmap: List<DailyStudyPoint> = emptyList(),
    val recentSessions: List<FocusSessionEntity> = emptyList()
)

