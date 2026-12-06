package com.iamfocused.app.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.iamfocused.app.domain.model.DayBitmask
import com.iamfocused.app.domain.model.StrictnessLevel

@Database(
    entities = [SubjectEntity::class, TimeSlotEntity::class, FocusSessionEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(FocusTypeConverters::class)
abstract class FocusedDatabase : RoomDatabase() {
    abstract fun subjectDao(): SubjectDao
    abstract fun timeSlotDao(): TimeSlotDao
    abstract fun focusSessionDao(): FocusSessionDao

    companion object {
        @Volatile
        private var INSTANCE: FocusedDatabase? = null

        fun getInstance(context: Context): FocusedDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FocusedDatabase::class.java,
                    "bcs_focus.db"
                ).build().also { INSTANCE = it }
            }
        }

        val DEFAULT_BCS_SUBJECTS = listOf(
            SubjectEntity(id = 1, nameEn = "Bangla", nameBn = "বাংলা", colorHex = 0xFF2E7D32, isDefaultBcs = true, sortOrder = 1),
            SubjectEntity(id = 2, nameEn = "English", nameBn = "ইংরেজি", colorHex = 0xFF1565C0, isDefaultBcs = true, sortOrder = 2),
            SubjectEntity(id = 3, nameEn = "Bangladesh Affairs", nameBn = "বাংলাদেশ বিষয়াবলি", colorHex = 0xFF00695C, isDefaultBcs = true, sortOrder = 3),
            SubjectEntity(id = 4, nameEn = "International Affairs", nameBn = "আন্তর্জাতিক বিষয়াবলি", colorHex = 0xFF4527A0, isDefaultBcs = true, sortOrder = 4),
            SubjectEntity(id = 5, nameEn = "Geography & Environment", nameBn = "ভূগোল ও পরিবেশ", colorHex = 0xFF558B2F, isDefaultBcs = true, sortOrder = 5),
            SubjectEntity(id = 6, nameEn = "General Science", nameBn = "সাধারণ বিজ্ঞান", colorHex = 0xFF0277BD, isDefaultBcs = true, sortOrder = 6),
            SubjectEntity(id = 7, nameEn = "Computer & IT", nameBn = "কম্পিউটার ও তথ্যপ্রযুক্তি", colorHex = 0xFF283593, isDefaultBcs = true, sortOrder = 7),
            SubjectEntity(id = 8, nameEn = "Mathematics", nameBn = "গাণিতিক যুক্তি", colorHex = 0xFFD84315, isDefaultBcs = true, sortOrder = 8),
            SubjectEntity(id = 9, nameEn = "Mental Ability", nameBn = "মানসিক দক্ষতা", colorHex = 0xFF6A1B9A, isDefaultBcs = true, sortOrder = 9),
            SubjectEntity(id = 10, nameEn = "Ethics & Good Governance", nameBn = "নৈতিকতা ও সুশাসন", colorHex = 0xFF5D4037, isDefaultBcs = true, sortOrder = 10)
        )

        val DEFAULT_STARTER_SLOTS = listOf(
            TimeSlotEntity(
                label = "Morning Literature & Grammar",
                startMinutes = 6 * 60,
                endMinutes = 9 * 60,
                daysBitmask = DayBitmask.EVERYDAY,
                subjectId = 2,
                strictness = StrictnessLevel.STRICT,
                autoDnd = true,
                isEnabled = false
            ),
            TimeSlotEntity(
                label = "Midday Affairs & Math",
                startMinutes = 10 * 60,
                endMinutes = 13 * 60,
                daysBitmask = DayBitmask.EVERYDAY,
                subjectId = 3,
                strictness = StrictnessLevel.STRICT,
                autoDnd = true,
                isEnabled = false
            ),
            TimeSlotEntity(
                label = "Afternoon Science & ICT",
                startMinutes = 15 * 60 + 30,
                endMinutes = 18 * 60,
                daysBitmask = DayBitmask.SAT_TO_THU,
                subjectId = 6,
                strictness = StrictnessLevel.STANDARD,
                autoDnd = true,
                isEnabled = false
            ),
            TimeSlotEntity(
                label = "Night Revision & Model Test",
                startMinutes = 20 * 60,
                endMinutes = 23 * 60,
                daysBitmask = DayBitmask.EVERYDAY,
                subjectId = 8,
                strictness = StrictnessLevel.STRICT,
                autoDnd = true,
                isEnabled = false
            )
        )
    }
}

