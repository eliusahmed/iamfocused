package com.iamfocused.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.UserManager
import android.widget.RemoteViews
import com.iamfocused.app.FocusedApp
import com.iamfocused.app.MainActivity
import com.iamfocused.app.R
import com.iamfocused.app.data.local.prefs.DeviceLockStateStore
import com.iamfocused.app.domain.model.AppLanguage
import com.iamfocused.app.service.FocusLockService
import com.iamfocused.app.ui.components.formatDurationMinutes
import com.iamfocused.app.ui.lockscreen.LockOverlayActivity
import com.iamfocused.app.util.PermissionHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class FocusWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateAllAsync(context, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_LOCK_30M -> handleQuickLock(context, 30 * 60L)
            ACTION_LOCK_1H -> handleQuickLock(context, 60 * 60L)
        }
    }

    private fun handleQuickLock(context: Context, durationSeconds: Long) {
        if (!PermissionHelper.checkAll(context).isCoreLockReady) {
            val openIntent = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(openIntent)
            return
        }

        val pendingResult = goAsync()
        val repo = (context.applicationContext as FocusedApp).container.repository
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val active = repo.getActiveLock()
                if (active.isLocked && active.endAtMs > System.currentTimeMillis()) {
                    val lockIntent = Intent(context, LockOverlayActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    runCatching { context.startActivity(lockIntent) }
                } else {
                    val settings = repo.getUserSettings()
                    FocusLockService.startLock(
                        context = context,
                        subjectId = 1L,
                        slotId = null,
                        durationSeconds = durationSeconds,
                        strictness = settings.defaultStrictness,
                        enableDnd = settings.autoDndQuickLock
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun updateAllAsync(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val um = context.getSystemService(Context.USER_SERVICE) as UserManager
        if (!um.isUserUnlocked) return

        val pendingResult = goAsync()
        val repo = (context.applicationContext as FocusedApp).container.repository
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = repo.getUserSettings()
                val todayMins = repo.observeTodayMinutes().first()
                val active = DeviceLockStateStore.read(context)
                val isBangla = settings.language == AppLanguage.BANGLA

                val daysLeft = ChronoUnit.DAYS.between(
                    LocalDate.now(),
                    LocalDate.ofEpochDay(settings.examEpochDay)
                ).coerceAtLeast(0L)

                val now = System.currentTimeMillis()
                val isLockedNow = active.isLocked && active.endAtMs > now
                val progressText = if (isLockedNow) {
                    val remMins = ((active.endAtMs - now) / 60_000L).toInt().coerceAtLeast(1)
                    if (isBangla) {
                        "লক চালু • ${formatDurationMinutes(remMins, true)} বাকি"
                    } else {
                        "Locked • ${formatDurationMinutes(remMins, false)} left"
                    }
                } else {
                    val done = formatDurationMinutes(todayMins, isBangla)
                    val goal = formatDurationMinutes(settings.dailyGoalMinutes, isBangla)
                    if (isBangla) "আজ: $done / $goal" else "Today: $done / $goal"
                }

                for (widgetId in appWidgetIds) {
                    val views = RemoteViews(context.packageName, R.layout.widget_focus_card)
                    views.setTextViewText(R.id.widget_title, settings.examTitle.ifBlank { "I Am Focused" })
                    views.setTextViewText(
                        R.id.widget_days_left,
                        if (isBangla) "${daysLeft} দিন" else "${daysLeft}d left"
                    )
                    views.setTextViewText(R.id.widget_today_progress, progressText)
                    views.setTextViewText(
                        R.id.widget_btn_30m,
                        if (isBangla) "৩০মি লক" else "Lock 30m"
                    )
                    views.setTextViewText(
                        R.id.widget_btn_1h,
                        if (isBangla) "১ঘ লক" else "Lock 1h"
                    )

                    val openPending = PendingIntent.getActivity(
                        context,
                        0,
                        Intent(context, MainActivity::class.java),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.widget_root, openPending)

                    val lock30Pending = PendingIntent.getBroadcast(
                        context,
                        301,
                        Intent(context, FocusWidgetProvider::class.java).setAction(ACTION_LOCK_30M),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.widget_btn_30m, lock30Pending)

                    val lock1hPending = PendingIntent.getBroadcast(
                        context,
                        302,
                        Intent(context, FocusWidgetProvider::class.java).setAction(ACTION_LOCK_1H),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.widget_btn_1h, lock1hPending)

                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_LOCK_30M = "com.iamfocused.app.WIDGET_LOCK_30M"
        const val ACTION_LOCK_1H = "com.iamfocused.app.WIDGET_LOCK_1H"

        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, FocusWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                val intent = Intent(context, FocusWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(intent)
            }
        }
    }
}

