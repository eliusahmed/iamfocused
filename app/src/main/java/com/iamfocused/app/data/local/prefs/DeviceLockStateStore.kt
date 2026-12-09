package com.iamfocused.app.data.local.prefs

import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.iamfocused.app.domain.model.ActiveLockState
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

    private fun prefs(context: Context) =
        context.applicationContext
            .createDeviceProtectedStorageContext()
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun save(context: Context, state: ActiveLockState) {
        prefs(context).edit()
            .putBoolean(KEY_IS_LOCKED, state.isLocked)
            .putLong(KEY_SESSION_ID, state.sessionId)
            .putLong(KEY_SUBJECT_ID, state.subjectId)
            .putString(KEY_SUBJECT_EN, state.subjectNameEn)
            .putString(KEY_SUBJECT_BN, state.subjectNameBn)
            .putLong(KEY_STARTED_AT, state.startedAtMs)
            .putLong(KEY_END_AT, state.endAtMs)
            .putString(KEY_STRICTNESS, state.strictness.name)
            .putInt(KEY_PREV_DND, state.previousDndFilter)
            .commit()
    }

    fun clear(context: Context) {
        prefs(context).edit()
            .putBoolean(KEY_IS_LOCKED, false)
            .putLong(KEY_END_AT, 0L)
            .commit()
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

