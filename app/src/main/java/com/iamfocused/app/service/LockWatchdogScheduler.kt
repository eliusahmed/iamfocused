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
    private const val WATCHDOG_INTERVAL_MS = 12_000L
    private const val WATCHDOG_REQ_CODE = 4788
    private const val SHOW_LOCK_REQ_CODE = 4789

    fun scheduleNext(context: Context, delayMs: Long = WATCHDOG_INTERVAL_MS) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerAtMs = System.currentTimeMillis() + delayMs
        val watchdogPending = buildWatchdogPendingIntent(context)

        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            am.canScheduleExactAlarms()
        } else {
            true
        }

        if (canExact) {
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
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
        }

    fun ensureLockActive(context: Context) {
        if (FocusLockService.isRunning) return
        val um = context.getSystemService(Context.USER_SERVICE) as UserManager
        if (!um.isUserUnlocked) return

        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        if (pm.isInteractive && !LockOverlayActivity.isForegroundVisible) {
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

