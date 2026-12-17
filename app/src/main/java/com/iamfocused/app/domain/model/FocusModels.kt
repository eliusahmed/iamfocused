package com.iamfocused.app.domain.model

import java.time.DayOfWeek
import java.time.LocalDate

enum class StrictnessLevel(val titleEn: String, val titleBn: String, val descEn: String, val descBn: String) {
    STANDARD(
        titleEn = "Standard",
        titleBn = "সাধারণ",
        descEn = "Motivational check, 3-min wait & pledge to unlock early",
        descBn = "আগে বের হতে মোটিভেশনাল চেক, ৩ মিনিট অপেক্ষা ও অঙ্গীকার"
    ),
    STRICT(
        titleEn = "Strict",
        titleBn = "কঠোর",
        descEn = "Cannot unlock early • Calls & allowed study apps stay open",
        descBn = "সময় শেষের আগে খোলা যাবে না • কল ও অনুমোদিত অ্যাপ চলবে"
    ),
    LOCKDOWN(
        titleEn = "Lockdown",
        titleBn = "লকডাউন",
        descEn = "Pure lock (max 12h): No early exit, no calls & no allowed apps",
        descBn = "পূর্ণ লকডাউন (সর্বোচ্চ ১২ঘ): বের হওয়া, কল ও অ্যাপ বন্ধ"
    )
}

enum class SessionStatus {
    COMPLETED,
    CANCELLED_EARLY
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class LockScreenPreset(
    val titleEn: String,
    val titleBn: String,
    val tagEn: String,
    val tagBn: String
) {
    AMOLED_MINIMAL("Minimal AMOLED", "মিনিমাল AMOLED", "Battery Saver", "ব্যাটারি সেভার"),
    ASPIRANT_MOTIVATION("Aspirant", "অ্যাসপিরেন্ট", "Motivation", "মোটিভেশন"),
    POMODORO_CYCLE("Pomodoro", "পোমোডোরো", "Cycle", "সাইকেল"),
    AMBIENT_CLASSIC("Ambient", "অ্যাম্বিয়েন্ট", "Classic", "ক্লাসিক")
}

enum class AppLanguage(val code: String, val displayName: String) {
    ENGLISH("en", "English"),
    BANGLA("bn", "বাংলা")
}

enum class PomodoroPhase {
    WORK,
    BREAK
}

data class PomodoroState(
    val isPomodoroActive: Boolean = false,
    val totalRounds: Int = 4,
    val currentRound: Int = 1,
    val workDurationSec: Long = 1500L,
    val breakDurationSec: Long = 300L,
    val phase: PomodoroPhase = PomodoroPhase.WORK,
    val breakEndEpochMs: Long = 0L,
    val subjectId: Long = 1L,
    val strictness: StrictnessLevel = StrictnessLevel.STANDARD,
    val autoDnd: Boolean = true
)

data class ActiveLockState(
    val isLocked: Boolean = false,
    val sessionId: Long = 0L,
    val subjectId: Long = 1L,
    val subjectNameEn: String = "General Study",
    val subjectNameBn: String = "সাধারণ পড়াশোনা",
    val startedAtMs: Long = 0L,
    val endAtMs: Long = 0L,
    val strictness: StrictnessLevel = StrictnessLevel.STANDARD,
    val previousDndFilter: Int = -1,
    val blockedAttempts: Int = 0
)

data class UserSettings(
    val examTitle: String = "47th BCS Preliminary",
    val examEpochDay: Long = LocalDate.now().plusDays(120).toEpochDay(),
    val dailyGoalMinutes: Int = 480,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val defaultStrictness: StrictnessLevel = StrictnessLevel.STANDARD,
    val autoDndQuickLock: Boolean = true,
    val onboardingSeen: Boolean = false,
    val whitelistedPackages: Set<String> = emptySet(),
    val lockEndSoundEnabled: Boolean = true,
    val lockEndVibrationEnabled: Boolean = true,
    val hasCustomWallpaper: Boolean = false,
    val wallpaperDimAlpha: Float = 0.55f,
    val customPinnedQuote: String = "",
    val showLockScreenTodos: Boolean = true,
    val lastSeenVersionCode: Int = 0,
    val lockScreenTimeoutSeconds: Int = 0,
    val lockScreenPreset: LockScreenPreset = LockScreenPreset.AMBIENT_CLASSIC,
    val lockEndToneUri: String? = null
)

data class InstalledAppInfo(
    val packageName: String,
    val label: String
)

data class SubjectStudySummary(
    val subjectId: Long,
    val nameEn: String,
    val nameBn: String,
    val colorHex: Long,
    val totalMinutes: Int,
    val sessionCount: Int = 0
)

data class DailyStudyPoint(
    val epochDay: Long,
    val totalMinutes: Int
)

object DayBitmask {
    const val EVERYDAY = 0b1111111 // 127
    const val SAT_TO_THU = 0b1101111 // Mon..Thu (0..3) + Sat (5) + Sun (6) = Bangladesh workweek

    fun contains(mask: Int, day: DayOfWeek): Boolean {
        val bit = 1 shl (day.value - 1)
        return (mask and bit) != 0
    }

    fun toggle(mask: Int, day: DayOfWeek): Int {
        val bit = 1 shl (day.value - 1)
        return mask xor bit
    }

    fun formatShort(mask: Int, isBangla: Boolean): String {
        if (mask == EVERYDAY) return if (isBangla) "প্রতিদিন" else "Every day"
        if (mask == SAT_TO_THU) return if (isBangla) "শনি–বৃহঃ" else "Sat–Thu"
        val labelsEn = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        val labelsBn = listOf("সোম", "মঙ্গল", "বুধ", "বৃহঃ", "শুক্র", "শনি", "রবি")
        val selected = DayOfWeek.entries.filter { contains(mask, it) }
        if (selected.isEmpty()) return if (isBangla) "দিন নির্বাচিত নয়" else "No days"
        return selected.joinToString(", ") {
            if (isBangla) labelsBn[it.value - 1] else labelsEn[it.value - 1]
        }
    }
}

