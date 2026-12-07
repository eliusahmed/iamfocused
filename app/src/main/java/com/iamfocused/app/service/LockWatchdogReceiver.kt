package com.iamfocused.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.os.UserManager
import com.iamfocused.app.data.local.prefs.DeviceLockStateStore
import com.iamfocused.app.ui.lockscreen.LockOverlayActivity

/**
 * Survives Android 13+ Quick Settings "Active Apps -> Stop" and Doze mode.
 * If FocusLockService was killed while a lock session is still active,
 * this receiver immediately brings LockOverlayActivity back and restarts FocusLockService.
 */
class LockWatchdogReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val state = DeviceLockStateStore.read(context)
        val now = System.currentTimeMillis()

        if (!state.isLocked || state.endAtMs <= now) {
            DeviceLockStateStore.clear(context)
            LockWatchdogScheduler.cancel(context)
            return
        }

        // Re-arm immediately for the next watchdog check
        LockWatchdogScheduler.scheduleNext(context)
        LockWatchdogJobService.schedule(context)

        if (!FocusLockService.isRunning) {
            val um = context.getSystemService(Context.USER_SERVICE) as UserManager
            if (um.isUserUnlocked) {
                val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
                if (pm.isInteractive && !LockOverlayActivity.isForegroundVisible) {
                    val lockIntent = Intent(context, LockOverlayActivity::class.java).apply {
                        addFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                                Intent.FLAG_ACTIVITY_SINGLE_TOP
                        )
                    }
                    runCatching { context.startActivity(lockIntent) }
                }
                runCatching { FocusLockService.resumeLock(context) }
            }
        }
    }
}

