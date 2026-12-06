package com.iamfocused.app.domain.model

import java.time.DayOfWeek
import java.time.LocalDate

enum class StrictnessLevel(val titleEn: String, val titleBn: String, val descEn: String, val descBn: String) {
    STANDARD(
        titleEn = "Standard",
        titleBn = "সাধারণ",
        descEn = "15s pause required to unlock early",
        descBn = "আগে বের হতে ১৫ সেকেন্ড অপেক্ষা"
    ),
    STRICT(
        titleEn = "Strict (BCS)",
        titleBn = "কঠোর (বিসিএস)",
        descEn = "Solve 3 math puzzles or pledge to exit early",
        descBn = "আগে বের হতে ৩টি অঙ্ক সমাধান করতে হবে"
    ),
    LOCKDOWN(
        titleEn = "Lockdown",
        titleBn = "লকডাউন",
        descEn = "Cannot unlock early until timer ends",
        descBn = "সময় শেষ হওয়ার আগে খোলা যাবে না"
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

enum class AppLanguage(val code: String, val displayName: String) {
    ENGLISH("en", "English"),
    BANGLA("bn", "বাংলা")
}

data class ActiveLockState(
    val isLocked: Boolean = false,
    val sessionId: Long = 0L,
    val subjectId: Long = 1L,
    val subjectNameEn: String = "General Study",
    val subjectNameBn: String = "সাধারণ পড়াশোনা",
    val startedAtMs: Long = 0L,
    val endAtMs: Long = 0L,
    val strictness: StrictnessLevel = StrictnessLevel.STRICT,
    val previousDndFilter: Int = -1,
    val blockedAttempts: Int = 0
)

data class UserSettings(
    val examTitle: String = "47th BCS Preliminary",
    val examEpochDay: Long = LocalDate.now().plusDays(120).toEpochDay(),
    val dailyGoalMinutes: Int = 480,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val defaultStrictness: StrictnessLevel = StrictnessLevel.STRICT,
    val autoDndQuickLock: Boolean = true,
    val onboardingSeen: Boolean = false,
    val whitelistedPackages: Set<String> = emptySet()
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
    val totalMinutes: Int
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

