package com.iamfocused.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.iamfocused.app.data.local.prefs.DeviceLockStateStore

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
        LockWatchdogScheduler.ensureLockActive(context)
    }
}
