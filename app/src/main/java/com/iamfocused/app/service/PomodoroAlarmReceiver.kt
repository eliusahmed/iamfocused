package com.iamfocused.app.service

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.iamfocused.app.MainActivity
import com.iamfocused.app.R
import com.iamfocused.app.data.local.prefs.DeviceLockStateStore
import com.iamfocused.app.domain.model.PomodoroPhase
import com.iamfocused.app.domain.model.PomodoroState

class PomodoroAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_STOP_POMODORO -> {
                cancelBreakAlarms(context)
                cancelBreakNotifications(context)
                DeviceLockStateStore.clearPomodoroState(context)
            }

            ACTION_BREAK_WARNING_30S -> {
                val state = DeviceLockStateStore.readPomodoroState(context)
                if (!state.isPomodoroActive || state.phase != PomodoroPhase.BREAK) return
                val nextRound = (state.currentRound + 1).coerceAtMost(state.totalRounds)
                FocusLockService.createNotificationChannels(context)
                val openIntent = PendingIntent.getActivity(
                    context,
                    REQ_OPEN_APP,
                    Intent(context, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val notif = NotificationCompat.Builder(context, FocusLockService.CHANNEL_SLOT_ID)
                    .setSmallIcon(R.drawable.ic_lock_notif)
                    .setContentTitle("Break ending in 30s")
                    .setContentText("Get ready for Round $nextRound/${state.totalRounds}")
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setAutoCancel(true)
                    .setContentIntent(openIntent)
                    .build()
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.notify(NOTIF_BREAK_WARNING_ID, notif)

                if (DeviceLockStateStore.isLockEndVibrationEnabled(context)) {
                    triggerBriefWarningVibration(context)
                }
            }

            ACTION_BREAK_END_START_NEXT -> {
                val state = DeviceLockStateStore.readPomodoroState(context)
                if (!state.isPomodoroActive || state.phase != PomodoroPhase.BREAK) return
                cancelBreakNotifications(context)
                val nextRound = state.currentRound + 1
                if (nextRound > state.totalRounds) {
                    DeviceLockStateStore.clearPomodoroState(context)
                    return
                }
                val workState = state.copy(
                    currentRound = nextRound,
                    phase = PomodoroPhase.WORK,
                    breakEndEpochMs = 0L
                )
                DeviceLockStateStore.savePomodoroState(context, workState)
                runCatching {
                    FocusLockService.startLock(
                        context = context,
                        subjectId = workState.subjectId,
                        slotId = null,
                        durationSeconds = workState.workDurationSec,
                        strictness = workState.strictness,
                        enableDnd = workState.autoDnd
                    )
                }
            }
        }
    }

    companion object {
        const val ACTION_BREAK_WARNING_30S = "com.iamfocused.app.ACTION_POMODORO_BREAK_WARNING_30S"
        const val ACTION_BREAK_END_START_NEXT = "com.iamfocused.app.ACTION_POMODORO_BREAK_END_START_NEXT"
        const val ACTION_STOP_POMODORO = "com.iamfocused.app.ACTION_POMODORO_STOP"

        private const val REQ_WARNING = 4811
        private const val REQ_BREAK_END = 4812
        private const val REQ_STOP = 4813
        private const val REQ_OPEN_APP = 4814

        private const val NOTIF_BREAK_ONGOING_ID = 4801
        private const val NOTIF_BREAK_WARNING_ID = 4802

        fun scheduleBreakAlarms(context: Context, state: PomodoroState) {
            if (!state.isPomodoroActive || state.phase != PomodoroPhase.BREAK || state.breakEndEpochMs <= 0L) {
                return
            }
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val now = System.currentTimeMillis()
            if (state.breakDurationSec > 45L) {
                val warnAt = state.breakEndEpochMs - 30_000L
                if (warnAt > now) {
                    setExactSafe(am, warnAt, buildReceiverPending(context, ACTION_BREAK_WARNING_30S, REQ_WARNING))
                }
            }
            setExactSafe(
                am,
                state.breakEndEpochMs.coerceAtLeast(now + 1_000L),
                buildReceiverPending(context, ACTION_BREAK_END_START_NEXT, REQ_BREAK_END)
            )
        }

        fun cancelBreakAlarms(context: Context) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.cancel(buildReceiverPending(context, ACTION_BREAK_WARNING_30S, REQ_WARNING))
            am.cancel(buildReceiverPending(context, ACTION_BREAK_END_START_NEXT, REQ_BREAK_END))
        }

        fun showOngoingBreakNotification(context: Context, state: PomodoroState) {
            FocusLockService.createNotificationChannels(context)
            val nextRound = (state.currentRound + 1).coerceAtMost(state.totalRounds)
            val openIntent = PendingIntent.getActivity(
                context,
                REQ_OPEN_APP,
                Intent(context, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val stopIntent = buildReceiverPending(context, ACTION_STOP_POMODORO, REQ_STOP)
            val notif = NotificationCompat.Builder(context, FocusLockService.CHANNEL_LOCK_ID)
                .setSmallIcon(R.drawable.ic_lock_notif)
                .setContentTitle("Pomodoro Break • Next: Round $nextRound/${state.totalRounds}")
                .setContentText("Relax for ${state.breakDurationSec / 60}m before next focus round")
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setWhen(state.breakEndEpochMs)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setContentIntent(openIntent)
                .addAction(0, "Stop Pomodoro", stopIntent)
                .build()
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(NOTIF_BREAK_ONGOING_ID, notif)
        }

        fun cancelBreakNotifications(context: Context) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(NOTIF_BREAK_ONGOING_ID)
            nm.cancel(NOTIF_BREAK_WARNING_ID)
        }

        private fun setExactSafe(am: AlarmManager, triggerAtMs: Long, pending: PendingIntent) {
            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                am.canScheduleExactAlarms()
            } else true
            if (canExact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pending)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pending)
            }
        }

        private fun buildReceiverPending(context: Context, action: String, reqCode: Int): PendingIntent {
            val intent = Intent(context, PomodoroAlarmReceiver::class.java).apply {
                this.action = action
            }
            return PendingIntent.getBroadcast(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun triggerBriefWarningVibration(context: Context) {
            runCatching {
                val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                    vm.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val effect = VibrationEffect.createOneShot(200L, VibrationEffect.DEFAULT_AMPLITUDE)
                    val attrs = VibrationAttributes.Builder()
                        .setUsage(VibrationAttributes.USAGE_ALARM)
                        .build()
                    vibrator.vibrate(effect, attrs)
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(200L, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(200L)
                }
            }
        }
    }
}
