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
    val allSubjectsFlow: Flow<List<SubjectEntity>> = subjectDao.observeAllSubjects()
    val slotsFlow: Flow<List<TimeSlotEntity>> = slotDao.observeAllSlots()

    suspend fun ensureSeeded() {
        val count = subjectDao.countAll()
        if (count == 0 && !prefs.hasSeededDefaultSubjects()) {
            subjectDao.insertAll(FocusedDatabase.DEFAULT_BCS_SUBJECTS)
            prefs.markDefaultSubjectsSeeded()
        } else if (count > 0 && !prefs.hasSeededDefaultSubjects()) {
            prefs.markDefaultSubjectsSeeded()
        }
        if (slotDao.countAll() == 0) {
            slotDao.insertAll(FocusedDatabase.DEFAULT_STARTER_SLOTS)
        }
    }

    suspend fun addCustomSubject(nameEn: String, nameBn: String, colorHex: Long): Long {
        val maxSort = subjectDao.getAllOnce().maxOfOrNull { it.sortOrder } ?: 0
        return subjectDao.insert(
            SubjectEntity(
                nameEn = nameEn.trim(),
                nameBn = nameBn.ifBlank { nameEn }.trim(),
                colorHex = colorHex,
                isDefaultBcs = false,
                sortOrder = maxOf(0, maxSort) + 1
            )
        )
    }

    suspend fun updateSubject(subject: SubjectEntity, newName: String, newColorHex: Long) {
        val trimmed = newName.trim()
        if (trimmed.isBlank()) return
        subjectDao.update(
            subject.copy(
                nameEn = trimmed,
                nameBn = trimmed,
                colorHex = newColorHex,
                isDefaultBcs = false
            )
        )
    }

    suspend fun archiveSubject(subjectId: Long): Boolean {
        val active = subjectDao.getAllOnce().filter { it.sortOrder >= 0 && !it.isArchived }
        if (active.size <= 1) return false
        val target = active.firstOrNull { it.id == subjectId } ?: return false
        val fallback = active.first { it.id != subjectId }
        slotDao.reassignSubject(oldSubjectId = subjectId, fallbackSubjectId = fallback.id)
        subjectDao.update(target.copy(sortOrder = -1, isArchived = true))
        return true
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

    fun observeFullStats(daysBack: Long = 69L): Flow<StatsSnapshot> {
        val today = LocalDate.now().toEpochDay()
        val fromHeatmapDay = today - daysBack
        return combine(
            sessionDao.observeSessionsSince(0L),
            allSubjectsFlow,
            activeLockFlow
        ) { sessions, subjects, active ->
            val finished = sessions.filter { !active.isLocked || it.id != active.sessionId }
            val subjectMap = subjects.associateBy { it.id }

            val todayStats = computePeriodStats(finished.filter { it.dateEpochDay == today }, subjectMap)
            val weekStats = computePeriodStats(finished.filter { it.dateEpochDay >= today - 6 }, subjectMap)
            val monthStats = computePeriodStats(finished.filter { it.dateEpochDay >= today - 29 }, subjectMap)
            val allTimeStats = computePeriodStats(finished, subjectMap)

            val byDayAll = finished
                .groupBy { it.dateEpochDay }
                .mapValues { (_, list) -> list.sumOf { sessionDurationMinutes(it) } }

            val dailyPoints = (0..daysBack.toInt()).map { offset ->
                val day = fromHeatmapDay + offset
                DailyStudyPoint(epochDay = day, totalMinutes = byDayAll[day] ?: 0)
            }

            val weeklyTrend = (0..6).map { offset ->
                val day = (today - 6) + offset
                DailyStudyPoint(epochDay = day, totalMinutes = byDayAll[day] ?: 0)
            }

            val streakDays = computeStreak(byDayAll, today)
            val bestStreakDays = maxOf(streakDays, computeLongestStreak(byDayAll))

            val recentUi = finished.take(20).map { s ->
                val sub = subjectMap[s.subjectId]
                RecentSessionSummary(
                    id = s.id,
                    subjectNameEn = sub?.nameEn ?: "Study",
                    subjectNameBn = sub?.nameBn ?: "পড়াশোনা",
                    subjectColorHex = sub?.colorHex ?: 0xFF1B5E4A,
                    startedAtMs = s.startedAtMs,
                    durationMinutes = sessionDurationMinutes(s),
                    completed = s.status == SessionStatus.COMPLETED,
                    blockedAttempts = s.blockedAttempts,
                    epochDay = s.dateEpochDay
                )
            }

            val allDaySummaries = finished
                .groupBy { it.dateEpochDay }
                .mapValues { (epochDay, list) ->
                    DayStudySummary(
                        epochDay = epochDay,
                        totalMinutes = list.sumOf { sessionDurationMinutes(it) },
                        completedCount = list.count { it.status == SessionStatus.COMPLETED },
                        endedEarlyCount = list.count { it.status != SessionStatus.COMPLETED },
                        blockedAttempts = list.sumOf { it.blockedAttempts }
                    )
                }

            StatsSnapshot(
                totalMinutes = allTimeStats.totalMinutes,
                streakDays = streakDays,
                bestStreakDays = bestStreakDays,
                totalBlockedAttempts = allTimeStats.blockedAttempts,
                todayStats = todayStats,
                weekStats = weekStats,
                monthStats = monthStats,
                allTimeStats = allTimeStats,
                weeklyTrend = weeklyTrend,
                dailyHeatmap = dailyPoints,
                recentSessionSummaries = recentUi,
                allDaySummaries = allDaySummaries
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
            put("lockEndSoundEnabled", settings.lockEndSoundEnabled)
            put("lockEndVibrationEnabled", settings.lockEndVibrationEnabled)
            put("wallpaperDimAlpha", settings.wallpaperDimAlpha.toDouble())
            put("customPinnedQuote", settings.customPinnedQuote)
            put("showLockScreenTodos", settings.showLockScreenTodos)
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
                        whitelistedPackages = wlSet,
                        lockEndSoundEnabled = s.optBoolean("lockEndSoundEnabled", current.lockEndSoundEnabled),
                        lockEndVibrationEnabled = s.optBoolean("lockEndVibrationEnabled", current.lockEndVibrationEnabled),
                        wallpaperDimAlpha = s.optDouble("wallpaperDimAlpha", current.wallpaperDimAlpha.toDouble()).toFloat().coerceIn(0.25f, 0.85f),
                        customPinnedQuote = s.optString("customPinnedQuote", current.customPinnedQuote).take(150),
                        showLockScreenTodos = s.optBoolean("showLockScreenTodos", current.showLockScreenTodos)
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

        fun computePeriodStats(
            sessions: List<FocusSessionEntity>,
            subjectMap: Map<Long, SubjectEntity>
        ): PeriodStats {
            val totalMins = sessions.sumOf { sessionDurationMinutes(it) }
            val completed = sessions.count { it.status == SessionStatus.COMPLETED }
            val blocked = sessions.sumOf { it.blockedAttempts }
            val bySubject = sessions
                .groupBy { it.subjectId }
                .map { (subId, list) ->
                    val sub = subjectMap[subId]
                    SubjectStudySummary(
                        subjectId = subId,
                        nameEn = sub?.nameEn ?: "Study",
                        nameBn = sub?.nameBn ?: "পড়াশোনা",
                        colorHex = sub?.colorHex ?: 0xFF1B5E4A,
                        totalMinutes = list.sumOf { sessionDurationMinutes(it) },
                        sessionCount = list.size
                    )
                }
                .filter { it.totalMinutes > 0 }
                .sortedByDescending { it.totalMinutes }
            return PeriodStats(
                totalMinutes = totalMins,
                sessionCount = sessions.size,
                completedCount = completed,
                blockedAttempts = blocked,
                subjectBreakdown = bySubject
            )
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

        fun computeLongestStreak(minutesByDay: Map<Long, Int>): Int {
            val activeDays = minutesByDay.filterValues { it > 0 }.keys.sorted()
            if (activeDays.isEmpty()) return 0
            var longest = 1
            var current = 1
            for (i in 1 until activeDays.size) {
                if (activeDays[i] == activeDays[i - 1] + 1L) {
                    current++
                    if (current > longest) longest = current
                } else {
                    current = 1
                }
            }
            return longest
        }
    }
}

data class PeriodStats(
    val totalMinutes: Int = 0,
    val sessionCount: Int = 0,
    val completedCount: Int = 0,
    val blockedAttempts: Int = 0,
    val subjectBreakdown: List<SubjectStudySummary> = emptyList()
)

data class RecentSessionSummary(
    val id: Long,
    val subjectNameEn: String,
    val subjectNameBn: String,
    val subjectColorHex: Long,
    val startedAtMs: Long,
    val durationMinutes: Int,
    val completed: Boolean,
    val blockedAttempts: Int,
    val epochDay: Long
)

data class DayStudySummary(
    val epochDay: Long,
    val totalMinutes: Int = 0,
    val completedCount: Int = 0,
    val endedEarlyCount: Int = 0,
    val blockedAttempts: Int = 0
)

data class StatsSnapshot(
    val totalMinutes: Int = 0,
    val streakDays: Int = 0,
    val bestStreakDays: Int = 0,
    val totalBlockedAttempts: Int = 0,
    val todayStats: PeriodStats = PeriodStats(),
    val weekStats: PeriodStats = PeriodStats(),
    val monthStats: PeriodStats = PeriodStats(),
    val allTimeStats: PeriodStats = PeriodStats(),
    val weeklyTrend: List<DailyStudyPoint> = emptyList(),
    val dailyHeatmap: List<DailyStudyPoint> = emptyList(),
    val recentSessionSummaries: List<RecentSessionSummary> = emptyList(),
    val allDaySummaries: Map<Long, DayStudySummary> = emptyMap()
)

