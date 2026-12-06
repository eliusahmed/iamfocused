package com.iamfocused.app.service

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.iamfocused.app.FocusedApp
import com.iamfocused.app.MainActivity
import com.iamfocused.app.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SlotAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val slotId = intent.getLongExtra(SlotScheduler.EXTRA_SLOT_ID, -1L)
        if (slotId <= 0L) return

        val pendingResult = goAsync()
        val container = (context.applicationContext as FocusedApp).container
        val repo = container.repository

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val slot = repo.getSlotById(slotId) ?: return@launch
                if (!slot.isEnabled) return@launch

                when (intent.action) {
                    SlotScheduler.ACTION_PRE_LOCK_WARNING -> {
                        FocusLockService.createNotificationChannels(context)
                        val openAppIntent = PendingIntent.getActivity(
                            context,
                            slot.id.toInt(),
                            Intent(context, MainActivity::class.java),
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        val notif = NotificationCompat.Builder(context, FocusLockService.CHANNEL_SLOT_ID)
                            .setSmallIcon(R.drawable.ic_lock_notif)
                            .setContentTitle("${slot.label} starts in 5 min")
                            .setContentText("Prepare your BCS notes. Phone will lock automatically.")
                            .setAutoCancel(true)
                            .setContentIntent(openAppIntent)
                            .build()
                        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                        nm.notify(5000 + slot.id.toInt(), notif)
                    }

                    SlotScheduler.ACTION_START_SLOT -> {
                        val active = repo.getActiveLock()
                        val now = System.currentTimeMillis()
                        if (!active.isLocked || active.endAtMs <= now) {
                            val durationSec = SlotScheduler.computeSlotDurationMinutes(slot).coerceAtLeast(1) * 60L
                            FocusLockService.startLock(
                                context = context,
                                subjectId = slot.subjectId,
                                slotId = slot.id,
                                durationSeconds = durationSec,
                                strictness = slot.strictness,
                                enableDnd = slot.autoDnd
                            )
                        }
                        SlotScheduler.scheduleSlot(context, slot)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

