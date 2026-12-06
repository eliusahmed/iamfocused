package com.iamfocused.app.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.iamfocused.app.data.local.db.TimeSlotEntity
import com.iamfocused.app.domain.model.DayBitmask
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

object SlotScheduler {

    const val ACTION_START_SLOT = "com.iamfocused.app.ACTION_START_SLOT"
    const val ACTION_PRE_LOCK_WARNING = "com.iamfocused.app.ACTION_PRE_LOCK_WARNING"
    const val EXTRA_SLOT_ID = "extra_slot_id"

    private const val PRE_WARNING_MINUTES = 5L

    fun rescheduleAll(context: Context, slots: List<TimeSlotEntity>) {
        slots.forEach { slot ->
            if (slot.isEnabled && slot.daysBitmask != 0) {
                scheduleSlot(context, slot)
            } else {
                cancelSlot(context, slot.id)
            }
        }
    }

    fun scheduleSlot(context: Context, slot: TimeSlotEntity) {
        if (!slot.isEnabled || slot.daysBitmask == 0) {
            cancelSlot(context, slot.id)
            return
        }
        val now = LocalDateTime.now()
        val nextStart = computeNextStartDateTime(slot, now) ?: return
        val startEpochMs = nextStart.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val startPending = buildPendingIntent(context, slot.id, ACTION_START_SLOT)
        setAlarmSafely(alarmManager, startEpochMs, startPending)

        val warningTime = nextStart.minusMinutes(PRE_WARNING_MINUTES)
        if (warningTime.isAfter(now)) {
            val warnEpochMs = warningTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val warnPending = buildPendingIntent(context, slot.id, ACTION_PRE_LOCK_WARNING)
            setAlarmSafely(alarmManager, warnEpochMs, warnPending)
        }
    }

    fun cancelSlot(context: Context, slotId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(buildPendingIntent(context, slotId, ACTION_START_SLOT))
        alarmManager.cancel(buildPendingIntent(context, slotId, ACTION_PRE_LOCK_WARNING))
    }

    private fun setAlarmSafely(
        alarmManager: AlarmManager,
        triggerAtMs: Long,
        pendingIntent: PendingIntent
    ) {
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else true

        if (canExact) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMs,
                pendingIntent
            )
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMs,
                pendingIntent
            )
        }
    }

    private fun buildPendingIntent(context: Context, slotId: Long, action: String): PendingIntent {
        val intent = Intent(context, SlotAlarmReceiver::class.java).apply {
            this.action = action
            putExtra(EXTRA_SLOT_ID, slotId)
        }
        val requestCode = (slotId.toInt() * 10) + if (action == ACTION_PRE_LOCK_WARNING) 1 else 0
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun computeNextStartDateTime(slot: TimeSlotEntity, from: LocalDateTime): LocalDateTime? {
        if (slot.daysBitmask == 0) return null
        val startTime = LocalTime.of(slot.startMinutes / 60, slot.startMinutes % 60)
        for (offset in 0..7) {
            val candidateDate: LocalDate = from.toLocalDate().plusDays(offset.toLong())
            if (DayBitmask.contains(slot.daysBitmask, candidateDate.dayOfWeek)) {
                val candidateDateTime = LocalDateTime.of(candidateDate, startTime)
                if (candidateDateTime.isAfter(from)) {
                    return candidateDateTime
                }
            }
        }
        return null
    }

    fun computeSlotDurationMinutes(slot: TimeSlotEntity): Int {
        val diff = slot.endMinutes - slot.startMinutes
        return if (diff > 0) diff else (24 * 60) + diff
    }
}

