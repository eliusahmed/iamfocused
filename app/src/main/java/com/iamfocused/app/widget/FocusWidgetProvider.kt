package com.iamfocused.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.UserManager
import android.view.View
import android.widget.RemoteViews
import com.iamfocused.app.FocusedApp
import com.iamfocused.app.MainActivity
import com.iamfocused.app.R
import com.iamfocused.app.data.local.prefs.DeviceLockStateStore
import com.iamfocused.app.domain.model.AppLanguage
import com.iamfocused.app.ui.components.formatDurationMinutes
import com.iamfocused.app.ui.lockscreen.LockOverlayActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Calendar

class FocusWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateAllAsync(context, appWidgetManager, appWidgetIds)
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
                val stats = repo.observeFullStats().first()
                val active = DeviceLockStateStore.read(context)
                val isBangla = settings.language == AppLanguage.BANGLA

                val daysLeft = if (settings.examEpochDay > 0L) {
                    ChronoUnit.DAYS.between(
                        LocalDate.now(),
                        LocalDate.ofEpochDay(settings.examEpochDay)
                    ).coerceAtLeast(0L)
                } else -1L

                val badgeText = if (daysLeft > 0L) {
                    if (isBangla) "${daysLeft} দিন বাকি" else "${daysLeft}d left"
                } else {
                    val streak = stats.streakDays.coerceAtLeast(0)
                    if (isBangla) "${streak} দিন ধারা" else "${streak}d streak"
                }

                val done = formatDurationMinutes(todayMins, isBangla)
                val goal = formatDurationMinutes(settings.dailyGoalMinutes, isBangla)
                val progressText = if (isBangla) "আজ: $done / $goal" else "Today: $done / $goal"

                val dayIndex = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
                val quoteText = if (settings.customPinnedQuote.isNotBlank()) {
                    settings.customPinnedQuote
                } else {
                    val pool = if (isBangla) WIDGET_QUOTES_BN else WIDGET_QUOTES_EN
                    pool[dayIndex % pool.size]
                }

                val now = System.currentTimeMillis()
                val isLockedNow = active.isLocked && active.endAtMs > now
                val activeText = if (isLockedNow) {
                    val endClock = Instant.ofEpochMilli(active.endAtMs)
                        .atZone(ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofPattern("hh:mm a"))
                    if (isBangla) "ফোকাস চলছে • শেষ $endClock" else "Focusing • Ends $endClock"
                } else ""

                for (widgetId in appWidgetIds) {
                    val views = RemoteViews(context.packageName, R.layout.widget_focus_card)
                    views.setTextViewText(R.id.widget_title, settings.examTitle.ifBlank { "I Am Focused" })
                    views.setTextViewText(R.id.widget_today_progress, progressText)
                    views.setTextViewText(R.id.widget_days_left, badgeText)
                    views.setTextViewText(R.id.widget_quote, quoteText)

                    views.setTextViewText(R.id.widget_btn_25m, if (isBangla) "২৫মি" else "25m")
                    views.setTextViewText(R.id.widget_btn_45m, if (isBangla) "৪৫মি" else "45m")
                    views.setTextViewText(R.id.widget_btn_1h, if (isBangla) "১ঘ" else "1h")
                    views.setTextViewText(R.id.widget_btn_pomo, if (isBangla) "পোমো" else "Pomo")

                    if (isLockedNow) {
                        views.setViewVisibility(R.id.widget_idle_actions, View.GONE)
                        views.setViewVisibility(R.id.widget_active_bar, View.VISIBLE)
                        views.setTextViewText(R.id.widget_active_bar, activeText)
                    } else {
                        views.setViewVisibility(R.id.widget_idle_actions, View.VISIBLE)
                        views.setViewVisibility(R.id.widget_active_bar, View.GONE)
                    }

                    // 105: Card header / root opens MainActivity
                    views.setOnClickPendingIntent(
                        R.id.widget_root,
                        buildActivityPending(context, REQ_OPEN_APP, Intent(context, MainActivity::class.java))
                    )

                    // 101..104: Quick-lock & Pomodoro activity intents (Android 12-16 BAL/FGS safe)
                    views.setOnClickPendingIntent(
                        R.id.widget_btn_25m,
                        buildActivityPending(
                            context,
                            REQ_QUICK_25M,
                            Intent(context, MainActivity::class.java).putExtra(EXTRA_WIDGET_QUICK_MINUTES, 25)
                        )
                    )
                    views.setOnClickPendingIntent(
                        R.id.widget_btn_45m,
                        buildActivityPending(
                            context,
                            REQ_QUICK_45M,
                            Intent(context, MainActivity::class.java).putExtra(EXTRA_WIDGET_QUICK_MINUTES, 45)
                        )
                    )
                    views.setOnClickPendingIntent(
                        R.id.widget_btn_1h,
                        buildActivityPending(
                            context,
                            REQ_QUICK_1H,
                            Intent(context, MainActivity::class.java).putExtra(EXTRA_WIDGET_QUICK_MINUTES, 60)
                        )
                    )
                    views.setOnClickPendingIntent(
                        R.id.widget_btn_pomo,
                        buildActivityPending(
                            context,
                            REQ_QUICK_POMO,
                            Intent(context, MainActivity::class.java).putExtra(EXTRA_WIDGET_QUICK_POMODORO, true)
                        )
                    )

                    // 106: Active lock bar opens LockOverlayActivity directly
                    views.setOnClickPendingIntent(
                        R.id.widget_active_bar,
                        buildActivityPending(
                            context,
                            REQ_OPEN_LOCK,
                            Intent(context, LockOverlayActivity::class.java).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                            }
                        )
                    )

                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun buildActivityPending(context: Context, requestCode: Int, intent: Intent): PendingIntent {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val EXTRA_WIDGET_QUICK_MINUTES = "extra_widget_quick_minutes"
        const val EXTRA_WIDGET_QUICK_POMODORO = "extra_widget_quick_pomodoro"

        private const val REQ_QUICK_25M = 101
        private const val REQ_QUICK_45M = 102
        private const val REQ_QUICK_1H = 103
        private const val REQ_QUICK_POMO = 104
        private const val REQ_OPEN_APP = 105
        private const val REQ_OPEN_LOCK = 106

        private val WIDGET_QUOTES_EN = listOf(
            "One focused hour changes your entire day.",
            "Discipline is choosing what you want most.",
            "Phones wait; your future doesn't.",
            "Small daily wins build unshakable confidence.",
            "Stay locked in. Finish what you started.",
            "Silence the noise, master your craft."
        )

        private val WIDGET_QUOTES_BN = listOf(
            "একটি মনোযোগী ঘণ্টাই বদলে দিতে পারে আজকের দিন।",
            "শৃঙ্খলা মানেই ভবিষ্যতের জন্য আজকের ত্যাগ।",
            "ফোন অপেক্ষা করতে পারে, আপনার স্বপ্ন নয়।",
            "প্রতিদিনের ছোট সাফল্যই বড় অর্জনের ভিত্তি।",
            "মনোযোগ ধরে রাখুন, শুরু করা কাজ শেষ করুন।",
            "অপ্রয়োজনীয় কোলাহল থামিয়ে পড়ায় মন দিন।"
        )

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
