package com.iamfocused.app.data.local.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.iamfocused.app.domain.model.ActiveLockState
import com.iamfocused.app.domain.model.AppLanguage
import com.iamfocused.app.domain.model.LockScreenPreset
import com.iamfocused.app.domain.model.StrictnessLevel
import com.iamfocused.app.domain.model.ThemeMode
import com.iamfocused.app.domain.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate

private val Context.focusDataStore: DataStore<Preferences> by preferencesDataStore(name = "bcs_focus_prefs")

class FocusPreferences(private val context: Context) {

    private object Keys {
        val IS_LOCKED = booleanPreferencesKey("active_is_locked")
        val SESSION_ID = longPreferencesKey("active_session_id")
        val SUBJECT_ID = longPreferencesKey("active_subject_id")
        val SUBJECT_EN = stringPreferencesKey("active_subject_en")
        val SUBJECT_BN = stringPreferencesKey("active_subject_bn")
        val STARTED_AT = longPreferencesKey("active_started_at")
        val END_AT = longPreferencesKey("active_end_at")
        val STRICTNESS = stringPreferencesKey("active_strictness")
        val PREV_DND = intPreferencesKey("active_prev_dnd")
        val BLOCKED_ATTEMPTS = intPreferencesKey("active_blocked_attempts")

        val EXAM_TITLE = stringPreferencesKey("exam_title")
        val EXAM_EPOCH_DAY = longPreferencesKey("exam_epoch_day")
        val DAILY_GOAL_MINUTES = intPreferencesKey("daily_goal_minutes")
        val LANGUAGE = stringPreferencesKey("language_code")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DEFAULT_STRICTNESS = stringPreferencesKey("default_strictness")
        val AUTO_DND_QUICK = booleanPreferencesKey("auto_dnd_quick")
        val ONBOARDING_SEEN = booleanPreferencesKey("onboarding_seen")
        val WHITELISTED_PACKAGES = stringSetPreferencesKey("whitelisted_packages")
        val HAS_SEEDED_DEFAULT_SUBJECTS = booleanPreferencesKey("has_seeded_default_subjects")
        val LOCK_END_SOUND = booleanPreferencesKey("lock_end_sound_enabled")
        val LOCK_END_VIBRATION = booleanPreferencesKey("lock_end_vibration_enabled")
        val HAS_CUSTOM_WALLPAPER = booleanPreferencesKey("has_custom_wallpaper")
        val WALLPAPER_DIM_ALPHA = floatPreferencesKey("wallpaper_dim_alpha")
        val CUSTOM_PINNED_QUOTE = stringPreferencesKey("custom_pinned_quote")
        val SHOW_LOCK_SCREEN_TODOS = booleanPreferencesKey("show_lock_screen_todos")
        val LAST_SEEN_VERSION_CODE = intPreferencesKey("last_seen_version_code")
        val LOCK_SCREEN_TIMEOUT_SECONDS = intPreferencesKey("lock_screen_timeout_seconds")
        val LOCK_SCREEN_PRESET = stringPreferencesKey("lock_screen_preset")
        val LOCK_END_TONE_URI = stringPreferencesKey("lock_end_tone_uri")
    }

    val activeLockFlow: Flow<ActiveLockState> = context.focusDataStore.data.map { prefs ->
        ActiveLockState(
            isLocked = prefs[Keys.IS_LOCKED] ?: false,
            sessionId = prefs[Keys.SESSION_ID] ?: 0L,
            subjectId = prefs[Keys.SUBJECT_ID] ?: 1L,
            subjectNameEn = prefs[Keys.SUBJECT_EN] ?: "General Study",
            subjectNameBn = prefs[Keys.SUBJECT_BN] ?: "সাধারণ পড়াশোনা",
            startedAtMs = prefs[Keys.STARTED_AT] ?: 0L,
            endAtMs = prefs[Keys.END_AT] ?: 0L,
            strictness = StrictnessLevel.entries.find { it.name == prefs[Keys.STRICTNESS] }
                ?: StrictnessLevel.STANDARD,
            previousDndFilter = prefs[Keys.PREV_DND] ?: -1,
            blockedAttempts = prefs[Keys.BLOCKED_ATTEMPTS] ?: 0
        )
    }

    val userSettingsFlow: Flow<UserSettings> = context.focusDataStore.data.map { prefs ->
        UserSettings(
            examTitle = prefs[Keys.EXAM_TITLE] ?: "47th BCS Preliminary",
            examEpochDay = prefs[Keys.EXAM_EPOCH_DAY] ?: LocalDate.now().plusDays(120).toEpochDay(),
            dailyGoalMinutes = prefs[Keys.DAILY_GOAL_MINUTES] ?: 480,
            language = AppLanguage.entries.find { it.code == prefs[Keys.LANGUAGE] } ?: AppLanguage.ENGLISH,
            themeMode = ThemeMode.entries.find { it.name == prefs[Keys.THEME_MODE] } ?: ThemeMode.SYSTEM,
            defaultStrictness = StrictnessLevel.entries.find { it.name == prefs[Keys.DEFAULT_STRICTNESS] }
                ?: StrictnessLevel.STANDARD,
            autoDndQuickLock = prefs[Keys.AUTO_DND_QUICK] ?: true,
            onboardingSeen = prefs[Keys.ONBOARDING_SEEN] ?: false,
            whitelistedPackages = prefs[Keys.WHITELISTED_PACKAGES] ?: emptySet(),
            lockEndSoundEnabled = prefs[Keys.LOCK_END_SOUND] ?: true,
            lockEndVibrationEnabled = prefs[Keys.LOCK_END_VIBRATION] ?: true,
            hasCustomWallpaper = prefs[Keys.HAS_CUSTOM_WALLPAPER] ?: false,
            wallpaperDimAlpha = (prefs[Keys.WALLPAPER_DIM_ALPHA] ?: 0.55f).coerceIn(0.25f, 0.85f),
            customPinnedQuote = prefs[Keys.CUSTOM_PINNED_QUOTE] ?: "",
            showLockScreenTodos = prefs[Keys.SHOW_LOCK_SCREEN_TODOS] ?: true,
            lastSeenVersionCode = prefs[Keys.LAST_SEEN_VERSION_CODE] ?: 0,
            lockScreenTimeoutSeconds = prefs[Keys.LOCK_SCREEN_TIMEOUT_SECONDS] ?: 0,
            lockScreenPreset = LockScreenPreset.entries.find { it.name == prefs[Keys.LOCK_SCREEN_PRESET] }
                ?: LockScreenPreset.AMBIENT_CLASSIC,
            lockEndToneUri = prefs[Keys.LOCK_END_TONE_URI]?.takeIf { it.isNotBlank() }
        )
    }

    suspend fun getActiveLock(): ActiveLockState = activeLockFlow.first()

    suspend fun getUserSettings(): UserSettings = userSettingsFlow.first()

    suspend fun setActiveLock(state: ActiveLockState) {
        DeviceLockStateStore.save(context, state)
        context.focusDataStore.edit { prefs ->
            prefs[Keys.IS_LOCKED] = state.isLocked
            prefs[Keys.SESSION_ID] = state.sessionId
            prefs[Keys.SUBJECT_ID] = state.subjectId
            prefs[Keys.SUBJECT_EN] = state.subjectNameEn
            prefs[Keys.SUBJECT_BN] = state.subjectNameBn
            prefs[Keys.STARTED_AT] = state.startedAtMs
            prefs[Keys.END_AT] = state.endAtMs
            prefs[Keys.STRICTNESS] = state.strictness.name
            prefs[Keys.PREV_DND] = state.previousDndFilter
            prefs[Keys.BLOCKED_ATTEMPTS] = state.blockedAttempts
        }
    }

    suspend fun incrementBlockedAttempts() {
        context.focusDataStore.edit { prefs ->
            val current = prefs[Keys.BLOCKED_ATTEMPTS] ?: 0
            prefs[Keys.BLOCKED_ATTEMPTS] = current + 1
        }
    }

    suspend fun clearActiveLock() {
        DeviceLockStateStore.clear(context)
        context.focusDataStore.edit { prefs ->
            prefs[Keys.IS_LOCKED] = false
            prefs[Keys.SESSION_ID] = 0L
            prefs[Keys.END_AT] = 0L
            prefs[Keys.PREV_DND] = -1
            prefs[Keys.BLOCKED_ATTEMPTS] = 0
        }
    }

    suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
        val current = getUserSettings()
        val updated = transform(current)
        context.focusDataStore.edit { prefs ->
            prefs[Keys.EXAM_TITLE] = updated.examTitle
            prefs[Keys.EXAM_EPOCH_DAY] = updated.examEpochDay
            prefs[Keys.DAILY_GOAL_MINUTES] = updated.dailyGoalMinutes
            prefs[Keys.LANGUAGE] = updated.language.code
            prefs[Keys.THEME_MODE] = updated.themeMode.name
            prefs[Keys.DEFAULT_STRICTNESS] = updated.defaultStrictness.name
            prefs[Keys.AUTO_DND_QUICK] = updated.autoDndQuickLock
            prefs[Keys.ONBOARDING_SEEN] = updated.onboardingSeen
            prefs[Keys.WHITELISTED_PACKAGES] = updated.whitelistedPackages
            prefs[Keys.LOCK_END_SOUND] = updated.lockEndSoundEnabled
            prefs[Keys.LOCK_END_VIBRATION] = updated.lockEndVibrationEnabled
            prefs[Keys.HAS_CUSTOM_WALLPAPER] = updated.hasCustomWallpaper
            prefs[Keys.WALLPAPER_DIM_ALPHA] = updated.wallpaperDimAlpha.coerceIn(0.25f, 0.85f)
            prefs[Keys.CUSTOM_PINNED_QUOTE] = updated.customPinnedQuote.take(150)
            prefs[Keys.SHOW_LOCK_SCREEN_TODOS] = updated.showLockScreenTodos
            prefs[Keys.LAST_SEEN_VERSION_CODE] = updated.lastSeenVersionCode
            prefs[Keys.LOCK_SCREEN_TIMEOUT_SECONDS] = updated.lockScreenTimeoutSeconds
            prefs[Keys.LOCK_SCREEN_PRESET] = updated.lockScreenPreset.name
            val tone = updated.lockEndToneUri?.takeIf { it.isNotBlank() }
            if (tone != null) {
                prefs[Keys.LOCK_END_TONE_URI] = tone
            } else {
                prefs.remove(Keys.LOCK_END_TONE_URI)
            }
        }
        DeviceLockStateStore.saveWhitelist(context, updated.whitelistedPackages)
        DeviceLockStateStore.saveLockEndAlertPrefs(
            context,
            soundEnabled = updated.lockEndSoundEnabled,
            vibrationEnabled = updated.lockEndVibrationEnabled
        )
        DeviceLockStateStore.saveLockEndToneUri(context, updated.lockEndToneUri)
        DeviceLockStateStore.saveShowLockScreenTodos(context, updated.showLockScreenTodos)
    }

    val lastSeenVersionCodeFlow: Flow<Int> = context.focusDataStore.data.map { prefs ->
        prefs[Keys.LAST_SEEN_VERSION_CODE] ?: 0
    }

    suspend fun getLastSeenVersionCode(): Int = lastSeenVersionCodeFlow.first()

    suspend fun setLastSeenVersionCode(versionCode: Int) {
        context.focusDataStore.edit { prefs ->
            prefs[Keys.LAST_SEEN_VERSION_CODE] = versionCode
        }
    }

    val lockScreenTimeoutSecondsFlow: Flow<Int> = context.focusDataStore.data.map { prefs ->
        prefs[Keys.LOCK_SCREEN_TIMEOUT_SECONDS] ?: 0
    }

    suspend fun getLockScreenTimeoutSeconds(): Int = lockScreenTimeoutSecondsFlow.first()

    suspend fun setLockScreenTimeoutSeconds(seconds: Int) {
        val normalized = if (seconds <= 0) {
            if (seconds == -1) -1 else 0
        } else {
            seconds.coerceIn(5, 7200)
        }
        context.focusDataStore.edit { prefs ->
            prefs[Keys.LOCK_SCREEN_TIMEOUT_SECONDS] = normalized
        }
    }

    val lockScreenPresetFlow: Flow<LockScreenPreset> = context.focusDataStore.data.map { prefs ->
        LockScreenPreset.entries.find { it.name == prefs[Keys.LOCK_SCREEN_PRESET] }
            ?: LockScreenPreset.AMBIENT_CLASSIC
    }

    suspend fun getLockScreenPreset(): LockScreenPreset = lockScreenPresetFlow.first()

    suspend fun setLockScreenPreset(preset: LockScreenPreset) {
        context.focusDataStore.edit { prefs ->
            prefs[Keys.LOCK_SCREEN_PRESET] = preset.name
        }
    }

    val lockEndToneUriFlow: Flow<String?> = context.focusDataStore.data.map { prefs ->
        prefs[Keys.LOCK_END_TONE_URI]?.takeIf { it.isNotBlank() }
    }

    suspend fun getLockEndToneUri(): String? = lockEndToneUriFlow.first()

    suspend fun setLockEndToneUri(uri: String?) {
        val clean = uri?.takeIf { it.isNotBlank() }
        context.focusDataStore.edit { prefs ->
            if (clean != null) {
                prefs[Keys.LOCK_END_TONE_URI] = clean
            } else {
                prefs.remove(Keys.LOCK_END_TONE_URI)
            }
        }
        DeviceLockStateStore.saveLockEndToneUri(context, clean)
    }

    suspend fun hasSeededDefaultSubjects(): Boolean =
        context.focusDataStore.data.first()[Keys.HAS_SEEDED_DEFAULT_SUBJECTS] ?: false

    suspend fun markDefaultSubjectsSeeded() {
        context.focusDataStore.edit { prefs ->
            prefs[Keys.HAS_SEEDED_DEFAULT_SUBJECTS] = true
        }
    }
}

