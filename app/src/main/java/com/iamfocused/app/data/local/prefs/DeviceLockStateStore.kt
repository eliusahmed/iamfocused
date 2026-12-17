package com.iamfocused.app.data.local.prefs

import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import com.iamfocused.app.domain.model.ActiveLockState
import com.iamfocused.app.domain.model.PomodoroPhase
import com.iamfocused.app.domain.model.PomodoroState
import com.iamfocused.app.domain.model.StrictnessLevel

data class StudyNoteItem(
    val text: String,
    val isDone: Boolean
)

/**
 * Mirrors ActiveLockState into Device-Protected Storage so Direct Boot,
 * BootCompletedReceiver, and kill-recovery watchdogs can read lock state
 * safely even before the user unlocks Credential-Encrypted storage.
 */
object DeviceLockStateStore {

    private const val PREF_NAME = "dp_active_lock_state"
    private const val KEY_IS_LOCKED = "is_locked"
    private const val KEY_SESSION_ID = "session_id"
    private const val KEY_SUBJECT_ID = "subject_id"
    private const val KEY_SUBJECT_EN = "subject_en"
    private const val KEY_SUBJECT_BN = "subject_bn"
    private const val KEY_STARTED_AT = "started_at"
    private const val KEY_END_AT = "end_at"
    private const val KEY_STRICTNESS = "strictness"
    private const val KEY_PREV_DND = "prev_dnd"
    private const val KEY_HAS_PREV_DND_POLICY = "has_prev_dnd_policy"
    private const val KEY_PREV_DND_CATS = "prev_dnd_cats"
    private const val KEY_PREV_DND_CALLS = "prev_dnd_calls"
    private const val KEY_PREV_DND_MSGS = "prev_dnd_msgs"
    private const val KEY_PREV_DND_EFFECTS = "prev_dnd_effects"
    private const val KEY_WHITELIST = "whitelisted_packages"
    private const val KEY_STUDY_NOTES = "study_notes_checklist"
    private const val KEY_LOCK_END_SOUND = "lock_end_sound_enabled"
    private const val KEY_LOCK_END_VIBRATION = "lock_end_vibration_enabled"
    private const val KEY_LOCK_END_TONE_URI = "lock_end_tone_uri"
    private const val KEY_SHOW_LOCK_TODOS = "show_lock_screen_todos"
    private const val KEY_LAST_COMPLETED_END_MS = "last_completed_session_end_ms"
    private const val KEY_END_ELAPSED_MS = "end_elapsed_ms"
    private const val KEY_BOOT_COUNT = "lock_boot_count"
    private const val KEY_IS_SCHEDULED_SLOT = "active_is_scheduled_slot"
    private const val KEY_POMO_ACTIVE = "pomo_active"
    private const val KEY_POMO_TOTAL_ROUNDS = "pomo_total_rounds"
    private const val KEY_POMO_CURRENT_ROUND = "pomo_current_round"
    private const val KEY_POMO_WORK_SEC = "pomo_work_sec"
    private const val KEY_POMO_BREAK_SEC = "pomo_break_sec"
    private const val KEY_POMO_PHASE = "pomo_phase"
    private const val KEY_POMO_BREAK_END_MS = "pomo_break_end_ms"
    private const val KEY_POMO_SUBJECT_ID = "pomo_subject_id"
    private const val KEY_POMO_STRICTNESS = "pomo_strictness"
    private const val KEY_POMO_AUTO_DND = "pomo_auto_dnd"

    private fun prefs(context: Context) =
        context.applicationContext
            .createDeviceProtectedStorageContext()
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    private fun readBootCount(context: Context): Int =
        runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1)
        }.getOrDefault(-1)

    fun save(context: Context, state: ActiveLockState) {
        val remainingMs = (state.endAtMs - System.currentTimeMillis()).coerceAtLeast(0L)
        val endElapsedMs = if (state.isLocked && remainingMs > 0L) {
            SystemClock.elapsedRealtime() + remainingMs
        } else {
            0L
        }
        prefs(context).edit()
            .putBoolean(KEY_IS_LOCKED, state.isLocked)
            .putLong(KEY_SESSION_ID, state.sessionId)
            .putLong(KEY_SUBJECT_ID, state.subjectId)
            .putString(KEY_SUBJECT_EN, state.subjectNameEn)
            .putString(KEY_SUBJECT_BN, state.subjectNameBn)
            .putLong(KEY_STARTED_AT, state.startedAtMs)
            .putLong(KEY_END_AT, state.endAtMs)
            .putLong(KEY_END_ELAPSED_MS, endElapsedMs)
            .putInt(KEY_BOOT_COUNT, readBootCount(context))
            .putString(KEY_STRICTNESS, state.strictness.name)
            .putInt(KEY_PREV_DND, state.previousDndFilter)
            .commit()
    }

    fun saveScheduledSlotFlag(context: Context, isScheduled: Boolean) {
        prefs(context).edit()
            .putBoolean(KEY_IS_SCHEDULED_SLOT, isScheduled)
            .commit()
    }

    fun isScheduledSlotLock(context: Context): Boolean =
        prefs(context).getBoolean(KEY_IS_SCHEDULED_SLOT, false)

    fun clear(context: Context) {
        prefs(context).edit()
            .putBoolean(KEY_IS_LOCKED, false)
            .putLong(KEY_END_AT, 0L)
            .putLong(KEY_END_ELAPSED_MS, 0L)
            .putInt(KEY_BOOT_COUNT, -1)
            .putBoolean(KEY_IS_SCHEDULED_SLOT, false)
            .commit()
    }

    fun readRemainingMs(context: Context): Long {
        val p = prefs(context)
        if (!p.getBoolean(KEY_IS_LOCKED, false)) return 0L
        val storedBoot = p.getInt(KEY_BOOT_COUNT, -1)
        val storedEndElapsed = p.getLong(KEY_END_ELAPSED_MS, 0L)
        val currentBoot = readBootCount(context)
        if (storedBoot >= 0 && currentBoot == storedBoot && storedEndElapsed > 0L) {
            return (storedEndElapsed - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
        }
        val endAtMs = p.getLong(KEY_END_AT, 0L)
        return (endAtMs - System.currentTimeMillis()).coerceAtLeast(0L)
    }

    fun reconcileAfterBoot(context: Context): Long {
        val p = prefs(context)
        if (!p.getBoolean(KEY_IS_LOCKED, false)) return 0L
        val currentBoot = readBootCount(context)
        val storedBoot = p.getInt(KEY_BOOT_COUNT, -1)
        val remaining = if (storedBoot >= 0 && currentBoot == storedBoot) {
            readRemainingMs(context)
        } else {
            val endAtMs = p.getLong(KEY_END_AT, 0L)
            (endAtMs - System.currentTimeMillis()).coerceAtLeast(0L)
        }
        if (remaining > 0L) {
            p.edit()
                .putInt(KEY_BOOT_COUNT, currentBoot)
                .putLong(KEY_END_ELAPSED_MS, SystemClock.elapsedRealtime() + remaining)
                .commit()
        }
        return remaining
    }

    fun read(context: Context): ActiveLockState {
        val p = prefs(context)
        val strictName = p.getString(KEY_STRICTNESS, StrictnessLevel.STRICT.name)
        return ActiveLockState(
            isLocked = p.getBoolean(KEY_IS_LOCKED, false),
            sessionId = p.getLong(KEY_SESSION_ID, 0L),
            subjectId = p.getLong(KEY_SUBJECT_ID, 1L),
            subjectNameEn = p.getString(KEY_SUBJECT_EN, "Study Focus") ?: "Study Focus",
            subjectNameBn = p.getString(KEY_SUBJECT_BN, "পড়াশোনা") ?: "পড়াশোনা",
            startedAtMs = p.getLong(KEY_STARTED_AT, 0L),
            endAtMs = p.getLong(KEY_END_AT, 0L),
            strictness = StrictnessLevel.entries.find { it.name == strictName } ?: StrictnessLevel.STRICT,
            previousDndFilter = p.getInt(KEY_PREV_DND, -1),
            blockedAttempts = 0
        )
    }

    fun saveWhitelist(context: Context, packages: Set<String>) {
        prefs(context).edit()
            .putStringSet(KEY_WHITELIST, packages.toSet())
            .commit()
    }

    fun readWhitelist(context: Context): Set<String> {
        return prefs(context).getStringSet(KEY_WHITELIST, emptySet())?.toSet() ?: emptySet()
    }

    fun getNotes(context: Context): List<StudyNoteItem> {
        val raw = prefs(context).getString(KEY_STUDY_NOTES, "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.lineSequence()
            .filter { it.isNotBlank() }
            .mapNotNull { line ->
                when {
                    line.startsWith("[x] ") -> StudyNoteItem(line.removePrefix("[x] "), isDone = true)
                    line.startsWith("[ ] ") -> StudyNoteItem(line.removePrefix("[ ] "), isDone = false)
                    else -> StudyNoteItem(line.trim(), isDone = false)
                }.takeIf { it.text.isNotBlank() }
            }
            .toList()
    }

    private fun saveNotes(context: Context, notes: List<StudyNoteItem>) {
        val serialized = notes.joinToString("\n") { item ->
            val prefix = if (item.isDone) "[x] " else "[ ] "
            prefix + item.text.replace('\n', ' ').trim()
        }
        prefs(context).edit().putString(KEY_STUDY_NOTES, serialized).commit()
    }

    fun addNote(context: Context, text: String): List<StudyNoteItem> {
        val clean = text.replace('\n', ' ').trim()
        if (clean.isBlank()) return getNotes(context)
        val updated = listOf(StudyNoteItem(clean, isDone = false)) + getNotes(context)
        saveNotes(context, updated)
        return updated
    }

    fun toggleNote(context: Context, index: Int): List<StudyNoteItem> {
        val current = getNotes(context).toMutableList()
        if (index !in current.indices) return current
        val item = current[index]
        current[index] = item.copy(isDone = !item.isDone)
        saveNotes(context, current)
        return current
    }

    fun deleteNote(context: Context, index: Int): List<StudyNoteItem> {
        val current = getNotes(context).toMutableList()
        if (index !in current.indices) return current
        current.removeAt(index)
        saveNotes(context, current)
        return current
    }

    fun clearCompletedNotes(context: Context): List<StudyNoteItem> {
        val remaining = getNotes(context).filterNot { it.isDone }
        saveNotes(context, remaining)
        return remaining
    }

    fun saveLockEndAlertPrefs(context: Context, soundEnabled: Boolean, vibrationEnabled: Boolean) {
        prefs(context).edit()
            .putBoolean(KEY_LOCK_END_SOUND, soundEnabled)
            .putBoolean(KEY_LOCK_END_VIBRATION, vibrationEnabled)
            .commit()
    }

    fun isLockEndSoundEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_LOCK_END_SOUND, true)

    fun isLockEndVibrationEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_LOCK_END_VIBRATION, true)

    fun saveLockEndToneUri(context: Context, uri: String?) {
        prefs(context).edit().apply {
            val clean = uri?.takeIf { it.isNotBlank() }
            if (clean != null) putString(KEY_LOCK_END_TONE_URI, clean) else remove(KEY_LOCK_END_TONE_URI)
        }.commit()
    }

    fun getLockEndToneUri(context: Context): String? =
        prefs(context).getString(KEY_LOCK_END_TONE_URI, null)?.takeIf { it.isNotBlank() }

    fun saveShowLockScreenTodos(context: Context, enabled: Boolean) {
        prefs(context).edit()
            .putBoolean(KEY_SHOW_LOCK_TODOS, enabled)
            .commit()
    }

    fun isShowLockScreenTodosEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SHOW_LOCK_TODOS, true)

    @Synchronized
    fun markCompletionAlertedIfNew(context: Context, sessionEndAtMs: Long): Boolean {
        val p = prefs(context)
        val prev = p.getLong(KEY_LAST_COMPLETED_END_MS, 0L)
        if (sessionEndAtMs > 0L && prev == sessionEndAtMs) {
            return false
        }
        p.edit().putLong(KEY_LAST_COMPLETED_END_MS, sessionEndAtMs).commit()
        return true
    }

    fun savePomodoroState(context: Context, state: PomodoroState) {
        prefs(context).edit()
            .putBoolean(KEY_POMO_ACTIVE, state.isPomodoroActive)
            .putInt(KEY_POMO_TOTAL_ROUNDS, state.totalRounds)
            .putInt(KEY_POMO_CURRENT_ROUND, state.currentRound)
            .putLong(KEY_POMO_WORK_SEC, state.workDurationSec)
            .putLong(KEY_POMO_BREAK_SEC, state.breakDurationSec)
            .putString(KEY_POMO_PHASE, state.phase.name)
            .putLong(KEY_POMO_BREAK_END_MS, state.breakEndEpochMs)
            .putLong(KEY_POMO_SUBJECT_ID, state.subjectId)
            .putString(KEY_POMO_STRICTNESS, state.strictness.name)
            .putBoolean(KEY_POMO_AUTO_DND, state.autoDnd)
            .commit()
    }

    fun readPomodoroState(context: Context): PomodoroState {
        val p = prefs(context)
        val phaseName = p.getString(KEY_POMO_PHASE, PomodoroPhase.WORK.name)
        val strictName = p.getString(KEY_POMO_STRICTNESS, StrictnessLevel.STANDARD.name)
        return PomodoroState(
            isPomodoroActive = p.getBoolean(KEY_POMO_ACTIVE, false),
            totalRounds = p.getInt(KEY_POMO_TOTAL_ROUNDS, 4),
            currentRound = p.getInt(KEY_POMO_CURRENT_ROUND, 1),
            workDurationSec = p.getLong(KEY_POMO_WORK_SEC, 1500L),
            breakDurationSec = p.getLong(KEY_POMO_BREAK_SEC, 300L),
            phase = PomodoroPhase.entries.find { it.name == phaseName } ?: PomodoroPhase.WORK,
            breakEndEpochMs = p.getLong(KEY_POMO_BREAK_END_MS, 0L),
            subjectId = p.getLong(KEY_POMO_SUBJECT_ID, 1L),
            strictness = StrictnessLevel.entries.find { it.name == strictName } ?: StrictnessLevel.STANDARD,
            autoDnd = p.getBoolean(KEY_POMO_AUTO_DND, true)
        )
    }

    fun clearPomodoroState(context: Context) {
        prefs(context).edit()
            .putBoolean(KEY_POMO_ACTIVE, false)
            .putLong(KEY_POMO_BREAK_END_MS, 0L)
            .commit()
    }

    fun savePreviousDndPolicy(context: Context, policy: NotificationManager.Policy) {
        val p = prefs(context)
        if (p.getBoolean(KEY_HAS_PREV_DND_POLICY, false)) return
        p.edit()
            .putBoolean(KEY_HAS_PREV_DND_POLICY, true)
            .putInt(KEY_PREV_DND_CATS, policy.priorityCategories)
            .putInt(KEY_PREV_DND_CALLS, policy.priorityCallSenders)
            .putInt(KEY_PREV_DND_MSGS, policy.priorityMessageSenders)
            .putInt(KEY_PREV_DND_EFFECTS, policy.suppressedVisualEffects)
            .commit()
    }

    fun takePreviousDndPolicy(context: Context): NotificationManager.Policy? {
        val p = prefs(context)
        if (!p.getBoolean(KEY_HAS_PREV_DND_POLICY, false)) return null
        val cats = p.getInt(KEY_PREV_DND_CATS, 0)
        val calls = p.getInt(KEY_PREV_DND_CALLS, NotificationManager.Policy.PRIORITY_SENDERS_ANY)
        val msgs = p.getInt(KEY_PREV_DND_MSGS, NotificationManager.Policy.PRIORITY_SENDERS_CONTACTS)
        val effects = p.getInt(KEY_PREV_DND_EFFECTS, 0)
        p.edit().putBoolean(KEY_HAS_PREV_DND_POLICY, false).commit()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            NotificationManager.Policy(cats, calls, msgs, effects)
        } else {
            NotificationManager.Policy(cats, calls, msgs)
        }
    }
}

