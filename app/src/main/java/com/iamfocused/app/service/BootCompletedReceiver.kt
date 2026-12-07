package com.iamfocused.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.UserManager
import com.iamfocused.app.FocusedApp
import com.iamfocused.app.data.local.prefs.DeviceLockStateStore
import com.iamfocused.app.ui.lockscreen.LockOverlayActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (
            action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_LOCKED_BOOT_COMPLETED &&
            action != Intent.ACTION_USER_UNLOCKED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }

        // Direct-Boot safe check using Device-Protected Storage
        val dpState = DeviceLockStateStore.read(context)
        val now = System.currentTimeMillis()
        val hasActiveLock = dpState.isLocked && dpState.endAtMs > now

        if (hasActiveLock) {
            LockWatchdogScheduler.scheduleNext(context, delayMs = 1_500L)
            LockWatchdogJobService.schedule(context)
        } else if (dpState.isLocked) {
            DeviceLockStateStore.clear(context)
        }

        val um = context.getSystemService(Context.USER_SERVICE) as UserManager
        if (!um.isUserUnlocked) return

        // Credential-Encrypted storage is unlocked: restore slots + launch lock UI/service
        val pendingResult = goAsync()
        val repo = (context.applicationContext as FocusedApp).container.repository

        CoroutineScope(Dispatchers.IO).launch {
            try {
                FocusLockService.createNotificationChannels(context)
                repo.ensureSeeded()
                val slots = repo.getEnabledSlots()
                SlotScheduler.rescheduleAll(context, slots)

                val active = repo.getActiveLock()
                if (active.isLocked && active.endAtMs > System.currentTimeMillis()) {
                    LockWatchdogScheduler.scheduleNext(context, delayMs = 2_000L)
                    LockWatchdogJobService.schedule(context)
                    val lockIntent = Intent(context, LockOverlayActivity::class.java).apply {
                        addFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                                Intent.FLAG_ACTIVITY_SINGLE_TOP
                        )
                    }
                    runCatching { context.startActivity(lockIntent) }
                    runCatching { FocusLockService.resumeLock(context) }
                } else if (active.isLocked || dpState.isLocked) {
                    repo.finishLockSession(completedNaturally = true)
                    LockWatchdogScheduler.cancel(context)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

