package com.iamfocused.app.service

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.iamfocused.app.MainActivity
import com.iamfocused.app.R
import com.iamfocused.app.data.local.prefs.DeviceLockStateStore

class SessionCompleteAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val wakeLock = runCatching {
            pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "IAmFocused:SessionComplete").apply {
                acquire(6_000L)
            }
        }.getOrNull()

        try {
            val dpState = DeviceLockStateStore.read(context)
            val endAtMs = intent.getLongExtra(EXTRA_END_AT_MS, dpState.endAtMs)
            val subjectLabel = intent.getStringExtra(EXTRA_SUBJECT_LABEL)
                ?.takeIf { it.isNotBlank() }
                ?: dpState.subjectNameEn

            if (endAtMs > 0L && System.currentTimeMillis() + 1_500L >= endAtMs) {
                triggerCompletionAlert(context, endAtMs, subjectLabel)
                if (FocusLockService.isRunning || dpState.isLocked) {
                    runCatching { FocusLockService.resumeLock(context) }
                }
            }
        } finally {
            Handler(Looper.getMainLooper()).postDelayed({
                runCatching {
                    if (wakeLock?.isHeld == true) wakeLock.release()
                }
            }, 4_500L)
        }
    }

    companion object {
        private const val ACTION_SESSION_COMPLETE = "com.iamfocused.app.ACTION_SESSION_COMPLETE"
        private const val EXTRA_END_AT_MS = "extra_end_at_ms"
        private const val EXTRA_SESSION_ID = "extra_session_id"
        private const val EXTRA_SUBJECT_LABEL = "extra_subject_label"
        private const val REQ_SESSION_COMPLETE = 4780
        private const val COMPLETION_NOTIFICATION_ID = 4702

        fun scheduleExactAlarm(
            context: Context,
            endAtMs: Long,
            sessionId: Long,
            subjectLabel: String
        ) {
            if (endAtMs <= System.currentTimeMillis()) return
            cancelExactAlarm(context)
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, SessionCompleteAlarmReceiver::class.java).apply {
                action = ACTION_SESSION_COMPLETE
                putExtra(EXTRA_END_AT_MS, endAtMs)
                putExtra(EXTRA_SESSION_ID, sessionId)
                putExtra(EXTRA_SUBJECT_LABEL, subjectLabel)
            }
            val pi = PendingIntent.getBroadcast(
                context,
                REQ_SESSION_COMPLETE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                am.canScheduleExactAlarms()
            } else {
                true
            }
            runCatching {
                if (canExact) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endAtMs, pi)
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endAtMs, pi)
                }
            }.onFailure {
                runCatching { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endAtMs, pi) }
            }
        }

        fun cancelExactAlarm(context: Context) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, SessionCompleteAlarmReceiver::class.java).apply {
                action = ACTION_SESSION_COMPLETE
            }
            val pi = PendingIntent.getBroadcast(
                context,
                REQ_SESSION_COMPLETE,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                am.cancel(pi)
                pi.cancel()
            }
        }

        fun triggerCompletionAlert(
            context: Context,
            sessionEndAtMs: Long,
            subjectLabel: String
        ) {
            val appCtx = context.applicationContext
            FocusLockService.createNotificationChannels(appCtx)
            if (!DeviceLockStateStore.markCompletionAlertedIfNew(appCtx, sessionEndAtMs)) {
                return
            }

            val soundEnabled = DeviceLockStateStore.isLockEndSoundEnabled(appCtx)
            val vibrationEnabled = DeviceLockStateStore.isLockEndVibrationEnabled(appCtx)

            if (soundEnabled) {
                val playedRingtone = runCatching {
                    val savedToneUri = DeviceLockStateStore.getLockEndToneUri(appCtx)?.let {
                        runCatching { Uri.parse(it) }.getOrNull()
                    }
                    val defaultUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    val ringtone = (savedToneUri?.let { RingtoneManager.getRingtone(appCtx, it) })
                        ?: defaultUri?.let { RingtoneManager.getRingtone(appCtx, it) }
                    if (ringtone != null) {
                        ringtone.audioAttributes = AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                        ringtone.play()
                        Handler(Looper.getMainLooper()).postDelayed({
                            runCatching { if (ringtone.isPlaying) ringtone.stop() }
                        }, 4_000L)
                        true
                    } else {
                        false
                    }
                }.getOrDefault(false)

                if (!playedRingtone) {
                    runCatching {
                        val tg = ToneGenerator(AudioManager.STREAM_ALARM, 90)
                        tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 800)
                        Handler(Looper.getMainLooper()).postDelayed({
                            runCatching { tg.release() }
                        }, 1_000L)
                    }
                }
            }

            if (vibrationEnabled) {
                runCatching {
                    val pattern = longArrayOf(0, 300, 150, 300, 150, 450)
                    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val vm = appCtx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                        vm.defaultVibrator
                    } else {
                        @Suppress("DEPRECATION")
                        appCtx.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val attrs = VibrationAttributes.Builder()
                            .setUsage(VibrationAttributes.USAGE_ALARM)
                            .build()
                        vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1), attrs)
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
                    } else {
                        @Suppress("DEPRECATION")
                        vibrator.vibrate(pattern, -1)
                    }
                }
            }

            runCatching {
                val openAppIntent = PendingIntent.getActivity(
                    appCtx,
                    COMPLETION_NOTIFICATION_ID,
                    Intent(appCtx, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val notif = NotificationCompat.Builder(appCtx, FocusLockService.CHANNEL_COMPLETE_ID)
                    .setSmallIcon(R.drawable.ic_lock_notif)
                    .setContentTitle("Focus session complete!")
                    .setContentText("Completed: $subjectLabel")
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setDefaults(NotificationCompat.DEFAULT_LIGHTS)
                    .setAutoCancel(true)
                    .setContentIntent(openAppIntent)
                    .build()
                val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.notify(COMPLETION_NOTIFICATION_ID, notif)
            }
        }
    }
}
