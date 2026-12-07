package com.iamfocused.app.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import android.os.UserManager
import com.iamfocused.app.ui.lockscreen.LockOverlayActivity

object LockWatchdogScheduler {

    const val ACTION_WATCHDOG_TICK = "com.iamfocused.app.ACTION_WATCHDOG_TICK"
    private const val FAST_RECOVERY_MS = 1_500L
    private const val ACTIVE_WATCHDOG_MS = 45_000L
    private const val IDLE_SCREEN_OFF_WATCHDOG_MS = 120_000L
    private const val WATCHDOG_REQ_CODE = 4788
    private const val SHOW_LOCK_REQ_CODE = 4789

    fun scheduleNext(context: Context, delayMs: Long? = null) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val resolvedDelayMs = delayMs ?: when {
            !FocusLockService.isRunning -> FAST_RECOVERY_MS
            pm.isInteractive -> ACTIVE_WATCHDOG_MS
            else -> IDLE_SCREEN_OFF_WATCHDOG_MS
        }
        val triggerAtMs = System.currentTimeMillis() + resolvedDelayMs
        val watchdogPending = buildWatchdogPendingIntent(context)

        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            am.canScheduleExactAlarms()
        } else {
            true
        }

        // Use exact AlarmClock only for urgent kill recovery; use low-drain idle-aware alarms while service is healthy
        val urgentRecovery = delayMs != null || !FocusLockService.isRunning
        if (urgentRecovery && canExact) {
            val showLockIntent = Intent(context, LockOverlayActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            val showPending = PendingIntent.getActivity(
                context,
                SHOW_LOCK_REQ_CODE,
                showLockIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val alarmClockInfo = AlarmManager.AlarmClockInfo(triggerAtMs, showPending)
            am.setAlarmClock(alarmClockInfo, watchdogPending)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, watchdogPending)
        }
    }

    fun cancel(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(buildWatchdogPendingIntent(context))
        LockWatchdogJobService.cancel(context)
    }

    fun buildLockOverlayIntent(context: Context): Intent =
        Intent(context, LockOverlayActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_NO_ANIMATION
            )
        }

    fun ensureLockActive(context: Context) {
        if (FocusLockService.isRunning) return
        val um = context.getSystemService(Context.USER_SERVICE) as UserManager
        if (!um.isUserUnlocked) return

        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        if (pm.isInteractive && !LockOverlayActivity.isActivityStarted) {
            runCatching { context.startActivity(buildLockOverlayIntent(context)) }
        }
        runCatching { FocusLockService.resumeLock(context) }
    }

    private fun buildWatchdogPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, LockWatchdogReceiver::class.java).apply {
            action = ACTION_WATCHDOG_TICK
        }
        return PendingIntent.getBroadcast(
            context,
            WATCHDOG_REQ_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
