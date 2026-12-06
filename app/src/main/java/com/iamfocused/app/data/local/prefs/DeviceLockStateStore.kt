package com.iamfocused.app.data.local.prefs

import android.content.Context
import com.iamfocused.app.domain.model.ActiveLockState
import com.iamfocused.app.domain.model.StrictnessLevel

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
    private const val KEY_WHITELIST = "whitelisted_packages"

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
}

