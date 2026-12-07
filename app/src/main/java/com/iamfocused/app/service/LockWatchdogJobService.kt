package com.iamfocused.app.service

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.os.UserManager
import com.iamfocused.app.data.local.prefs.DeviceLockStateStore
import com.iamfocused.app.ui.lockscreen.LockOverlayActivity

/**
 * Persisted JobScheduler backup watchdog. Runs across device reboots and
 * survives Quick Settings "Active Apps -> Stop" independently of AlarmManager.
 */
class LockWatchdogJobService : JobService() {

    override fun onStartJob(params: JobParameters?): Boolean {
        val state = DeviceLockStateStore.read(this)
        val now = System.currentTimeMillis()
        if (!state.isLocked || state.endAtMs <= now) {
            DeviceLockStateStore.clear(this)
            cancel(this)
            return false
        }

        // Re-arm alarm watchdog and next job check
        LockWatchdogScheduler.scheduleNext(this)
        schedule(this)

        if (!FocusLockService.isRunning) {
            val um = getSystemService(Context.USER_SERVICE) as UserManager
            if (um.isUserUnlocked) {
                val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
                if (pm.isInteractive && !LockOverlayActivity.isForegroundVisible) {
                    val lockIntent = Intent(this, LockOverlayActivity::class.java).apply {
                        addFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                                Intent.FLAG_ACTIVITY_SINGLE_TOP
                        )
                    }
                    runCatching { startActivity(lockIntent) }
                }
                runCatching { FocusLockService.resumeLock(this) }
            }
        }
        return false
    }

    override fun onStopJob(params: JobParameters?): Boolean = true

    companion object {
        private const val JOB_ID = 4791

        fun schedule(context: Context) {
            val js = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler
            val info = JobInfo.Builder(
                JOB_ID,
                ComponentName(context, LockWatchdogJobService::class.java)
            )
                .setMinimumLatency(12_000L)
                .setOverrideDeadline(20_000L)
                .setPersisted(true)
                .build()
            runCatching { js.schedule(info) }
        }

        fun cancel(context: Context) {
            val js = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler
            js.cancel(JOB_ID)
        }
    }
}

