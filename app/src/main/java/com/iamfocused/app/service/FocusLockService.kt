package com.iamfocused.app.service

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.telecom.TelecomManager
import androidx.core.app.NotificationCompat
import com.iamfocused.app.FocusedApp
import com.iamfocused.app.MainActivity
import com.iamfocused.app.R
import com.iamfocused.app.data.local.prefs.DeviceLockStateStore
import com.iamfocused.app.domain.model.PomodoroPhase
import com.iamfocused.app.domain.model.StrictnessLevel
import com.iamfocused.app.ui.lockscreen.LockOverlayActivity
import com.iamfocused.app.util.PermissionHelper
import com.iamfocused.app.widget.FocusWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale

class FocusLockService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var timerJob: Job? = null
    private var guardJob: Job? = null
    private var lastOverlayLaunchMs: Long = 0L
    private lateinit var windowOverlay: LockWindowOverlay

    @Volatile
    private var activeEndAtMs: Long = 0L

    @Volatile
    private var activeEndElapsedMs: Long = 0L

    @Volatile
    private var dialerGraceUntilElapsedMs: Long = 0L

    private fun activeAppLaunchGraceUntilMs(): Long =
        maxOf(allowedAppLaunchGraceUntilElapsedMs, syncLaunchGraceUntilElapsedMs)

    private fun activeDialerGraceUntilMs(): Long =
        maxOf(dialerGraceUntilElapsedMs, syncDialerGraceUntilElapsedMs)

    @Volatile
    private var allowedAppLaunchGraceUntilElapsedMs: Long = 0L

    @Volatile
    private var pendingAllowedLaunchPkg: String? = null

    @Volatile
    private var activeSubjectLabel: String = "Study Focus"

    @Volatile
    private var activeStrictness: StrictnessLevel = StrictnessLevel.STANDARD

    @Volatile
    private var lastConfirmedAllowedExternalPkg: String? = null

    @Volatile
    private var escapeReassertAttempts: Int = 0

    @Volatile
    private var lastEscapePkg: String? = null

    @Volatile
    private var lastConfirmedUserPackage: String? = null

    @Volatile
    private var lastKnownResumedInfo: ForegroundAppInfo? = null

    @Volatile
    private var sessionStartWallMs: Long = 0L

    @Volatile
    private var activeFloatingBlockPkg: String? = null

    @Volatile
    private var activeFloatingBlockResumeWallMs: Long = 0L

    @Volatile
    private var cachedHomePkg: String? = null

    @Volatile
    private var cachedHomePkgUpdatedElapsedMs: Long = 0L

    @Volatile
    private var nonWhitelistedEscapeTicks: Int = 0

    @Volatile
    private var dynamicPickerPackages: Set<String> = emptySet()

    @Volatile
    private var isStoppingNormally: Boolean = false

    private val isScreenInteractive = MutableStateFlow(true)

    private var audioModeListener: AudioManager.OnModeChangedListener? = null

    private val screenWakeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    isScreenInteractive.value = false
                    windowOverlay.hide()
                    return
                }
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                    isScreenInteractive.value = true
                }
            }
            if (activeEndElapsedMs <= SystemClock.elapsedRealtime()) return
            LockWatchdogScheduler.scheduleNext(this@FocusLockService)
            // Short settle delay lets Telecom/InCallActivity set MODE_RINGTONE or resume before guard reasserts
            serviceScope.launch {
                delay(250L)
                val now = SystemClock.elapsedRealtime()
                if (activeEndElapsedMs <= now || !isScreenInteractiveNow()) return@launch
                val fgInfo = queryForegroundInfo()
                val fgAllowed = fgInfo != null && (
                    isAllowedPackage(fgInfo.pkg, fgInfo.className) ||
                        isAppLockOrBiometricPrompt(fgInfo.pkg, fgInfo.className)
                    )
                if (!LockOverlayActivity.isActivityStarted &&
                    lastConfirmedAllowedExternalPkg == null &&
                    now >= activeAppLaunchGraceUntilMs() &&
                    !isPhoneCallActive() &&
                    activeDialerGraceUntilMs() <= now &&
                    !fgAllowed
                ) {
                    lastOverlayLaunchMs = now
                    escapeReassertAttempts = 1
                    windowOverlay.show(activeSubjectLabel, formatRemainingClock()) { handleOverlayShieldTap() }
                    launchLockActivity()
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        isStoppingNormally = false
        windowOverlay = LockWindowOverlay(this)
        createNotificationChannels(this)
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        isScreenInteractive.value = pm.isInteractive
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        runCatching { registerReceiver(screenWakeReceiver, filter) }
        dynamicPickerPackages = resolveDynamicPickerPackages()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val listener = AudioManager.OnModeChangedListener { mode ->
                if (activeStrictness != StrictnessLevel.LOCKDOWN &&
                    (mode == AudioManager.MODE_RINGTONE ||
                        mode == AudioManager.MODE_IN_CALL ||
                        mode == AudioManager.MODE_IN_COMMUNICATION)
                ) {
                    windowOverlay.hide()
                }
            }
            audioModeListener = listener
            runCatching { audio.addOnModeChangedListener(mainExecutor, listener) }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_LOCK -> {
                val subjectId = intent.getLongExtra(EXTRA_SUBJECT_ID, 1L)
                val slotId = intent.getLongExtra(EXTRA_SLOT_ID, -1L).takeIf { it > 0L }
                val durationSeconds = intent.getLongExtra(EXTRA_DURATION_SEC, 3600L).coerceAtLeast(6L)
                val strictnessName = intent.getStringExtra(EXTRA_STRICTNESS) ?: StrictnessLevel.STANDARD.name
                val strictness = StrictnessLevel.entries.find { it.name == strictnessName }
                    ?: StrictnessLevel.STANDARD
                val enableDnd = intent.getBooleanExtra(EXTRA_ENABLE_DND, true)

                // Promote synchronously so Android 12+ never raises ForegroundServiceDidNotStartInTimeException
                activeStrictness = strictness
                promoteToForeground(durationSeconds * 1000L, activeSubjectLabel)
                startNewLockSession(subjectId, slotId, durationSeconds, strictness, enableDnd)
            }

            ACTION_RESUME_LOCK -> {
                val dpState = DeviceLockStateStore.read(this)
                activeStrictness = dpState.strictness
                activeSubjectLabel = dpState.subjectNameEn
                val remMs = (dpState.endAtMs - System.currentTimeMillis()).coerceAtLeast(1_000L)
                promoteToForeground(remMs, dpState.subjectNameEn)
                resumeExistingLock()
            }

            ACTION_REASSERT_LOCK -> {
                val showShield = intent.getBooleanExtra(EXTRA_SHOW_WINDOW_SHIELD, true)
                val now = SystemClock.elapsedRealtime()
                if (activeEndElapsedMs > now && isScreenInteractiveNow() && !isPhoneCallActive()) {
                    if (showShield) {
                        windowOverlay.show(activeSubjectLabel, formatRemainingClock()) {
                            handleOverlayShieldTap()
                        }
                    }
                    if (now - lastOverlayLaunchMs >= REASSERT_COOLDOWN_MS && escapeReassertAttempts < MAX_REASSERT_ATTEMPTS) {
                        lastOverlayLaunchMs = now
                        escapeReassertAttempts++
                        launchLockActivity()
                    }
                }
            }

            ACTION_LOCK_SCREEN_VISIBLE -> {
                dialerGraceUntilElapsedMs = 0L
                syncDialerGraceUntilElapsedMs = 0L
                allowedAppLaunchGraceUntilElapsedMs = 0L
                syncLaunchGraceUntilElapsedMs = 0L
                pendingAllowedLaunchPkg = null
                syncLaunchGracePkg = null
                lastConfirmedAllowedExternalPkg = null
                escapeReassertAttempts = 0
                lastEscapePkg = null
                if (activeFloatingBlockPkg == null) {
                    windowOverlay.hide()
                }
            }

            ACTION_GRANT_DIALER_GRACE -> {
                if (activeStrictness != StrictnessLevel.LOCKDOWN) {
                    val until = SystemClock.elapsedRealtime() + DIALER_GRACE_MS
                    dialerGraceUntilElapsedMs = until
                    syncDialerGraceUntilElapsedMs = until
                }
            }

            ACTION_ALLOW_APP_LAUNCH_GRACE -> {
                val pkg = intent.getStringExtra(EXTRA_ALLOWED_PKG)
                val whitelist = DeviceLockStateStore.readWhitelist(this)
                if (activeStrictness != StrictnessLevel.LOCKDOWN && pkg != null && whitelist.contains(pkg)) {
                    val until = SystemClock.elapsedRealtime() + ALLOWED_APP_LAUNCH_GRACE_MS
                    lastConfirmedUserPackage = pkg
                    pendingAllowedLaunchPkg = pkg
                    syncLaunchGracePkg = pkg
                    allowedAppLaunchGraceUntilElapsedMs = until
                    syncLaunchGraceUntilElapsedMs = until
                    escapeReassertAttempts = 0
                    lastEscapePkg = null
                    windowOverlay.hide()
                }
            }

            ACTION_STOP_EARLY -> {
                val returnToApp = intent.getBooleanExtra(EXTRA_RETURN_TO_APP, true)
                stopLockSession(completedNaturally = false, returnToApp = returnToApp)
            }

            null -> {
                val dpState = DeviceLockStateStore.read(this)
                activeStrictness = dpState.strictness
                activeSubjectLabel = dpState.subjectNameEn
                val remMs = DeviceLockStateStore.readRemainingMs(this).coerceAtLeast(1_000L)
                promoteToForeground(remMs, dpState.subjectNameEn)
                resumeExistingLock()
            }
        }
        return START_STICKY
    }

    private fun startNewLockSession(
        subjectId: Long,
        slotId: Long?,
        durationSeconds: Long,
        strictness: StrictnessLevel,
        enableDnd: Boolean
    ) {
        val repo = (application as FocusedApp).container.repository
        serviceScope.launch {
            val settings = repo.getUserSettings()
            DeviceLockStateStore.saveWhitelist(this@FocusLockService, settings.whitelistedPackages)
            val prevDnd = if (enableDnd) {
                applyFocusDnd(allowCallsAndCompactAlert = strictness != StrictnessLevel.LOCKDOWN)
            } else -1
            val state = repo.startLockSession(
                subjectId = subjectId,
                slotId = slotId,
                durationSeconds = durationSeconds,
                strictness = strictness,
                previousDndFilter = prevDnd
            )
            DeviceLockStateStore.saveScheduledSlotFlag(this@FocusLockService, slotId != null && slotId > 0L)
            val remainingMs = (state.endAtMs - System.currentTimeMillis()).coerceAtLeast(0L)
            activeEndAtMs = state.endAtMs
            activeEndElapsedMs = SystemClock.elapsedRealtime() + remainingMs
            activeSubjectLabel = state.subjectNameEn
            activeStrictness = state.strictness
            sessionStartWallMs = System.currentTimeMillis()
            activeFloatingBlockPkg = null
            activeFloatingBlockResumeWallMs = 0L
            lastConfirmedAllowedExternalPkg = null
            escapeReassertAttempts = 0
            lastEscapePkg = null
            isStoppingNormally = false
            LockWatchdogScheduler.scheduleNext(this@FocusLockService)
            LockWatchdogJobService.schedule(this@FocusLockService)
            SessionCompleteAlarmReceiver.scheduleExactAlarm(
                this@FocusLockService,
                activeEndAtMs,
                state.sessionId,
                state.subjectNameEn
            )
            FocusWidgetProvider.requestUpdate(this@FocusLockService)
            promoteToForeground(remainingMs, state.subjectNameEn)
            lastOverlayLaunchMs = SystemClock.elapsedRealtime()
            launchLockActivity()
            startMonitoringLoops(activeEndElapsedMs, state.subjectNameEn)
        }
    }

    private fun resumeExistingLock() {
        val repo = (application as FocusedApp).container.repository
        serviceScope.launch {
            val active = repo.getActiveLock()
            val dpRemaining = DeviceLockStateStore.readRemainingMs(this@FocusLockService)
            val remaining = if (DeviceLockStateStore.read(this@FocusLockService).isLocked) {
                dpRemaining
            } else {
                active.endAtMs - System.currentTimeMillis()
            }
            if (!active.isLocked || remaining <= 0L) {
                stopLockSession(completedNaturally = true)
                return@launch
            }
            val settings = repo.getUserSettings()
            DeviceLockStateStore.saveWhitelist(this@FocusLockService, settings.whitelistedPackages)
            activeEndAtMs = active.endAtMs
            activeEndElapsedMs = SystemClock.elapsedRealtime() + remaining
            activeSubjectLabel = active.subjectNameEn
            activeStrictness = active.strictness
            sessionStartWallMs = active.startedAtMs.takeIf { it > 0L } ?: System.currentTimeMillis()
            activeFloatingBlockPkg = null
            activeFloatingBlockResumeWallMs = 0L
            escapeReassertAttempts = 0
            lastEscapePkg = null
            isStoppingNormally = false
            LockWatchdogScheduler.scheduleNext(this@FocusLockService)
            LockWatchdogJobService.schedule(this@FocusLockService)
            SessionCompleteAlarmReceiver.scheduleExactAlarm(
                this@FocusLockService,
                activeEndAtMs,
                active.sessionId,
                active.subjectNameEn
            )
            FocusWidgetProvider.requestUpdate(this@FocusLockService)
            promoteToForeground(remaining, active.subjectNameEn)
            val fgInfo = queryForegroundInfo()
            val usingAllowedNow = fgInfo != null && (
                isAllowedPackage(fgInfo.pkg, fgInfo.className) ||
                    isAppLockOrBiometricPrompt(fgInfo.pkg, fgInfo.className)
                )
            if (usingAllowedNow) {
                if (fgInfo != null && fgInfo.pkg != packageName && !isAppLockOrBiometricPrompt(fgInfo.pkg, fgInfo.className)) {
                    lastConfirmedAllowedExternalPkg = fgInfo.pkg
                }
            } else {
                lastConfirmedAllowedExternalPkg = null
                lastOverlayLaunchMs = SystemClock.elapsedRealtime()
                launchLockActivity()
            }
            startMonitoringLoops(activeEndElapsedMs, active.subjectNameEn)
        }
    }

    private fun promoteToForeground(remainingMs: Long, subjectLabel: String) {
        val notification = buildNotification(remainingMs, subjectLabel)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun startMonitoringLoops(endElapsedMs: Long, subjectLabel: String) {
        timerJob?.cancel()
        guardJob?.cancel()

        timerJob = serviceScope.launch {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            isScreenInteractive.value = pm.isInteractive
            while (isActive) {
                val remaining = endElapsedMs - SystemClock.elapsedRealtime()
                if (remaining <= 0L) {
                    stopLockSession(completedNaturally = true)
                    break
                }
                if (pm.isInteractive) {
                    nm.notify(NOTIFICATION_ID, buildNotification(remaining, subjectLabel))
                    if (windowOverlay.isShowing()) {
                        windowOverlay.updateTimer(formatClock(remaining))
                    }
                    delay(1000L)
                } else {
                    // Sleep silently without notification Binder IPC while screen is off
                    withTimeoutOrNull(remaining.coerceAtMost(60_000L)) {
                        isScreenInteractive.first { it }
                    }
                }
            }
        }

        guardJob = serviceScope.launch(Dispatchers.Default) {
            val repo = (application as FocusedApp).container.repository
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            while (isActive) {
                if (!pm.isInteractive) {
                    isScreenInteractive.value = false
                    isScreenInteractive.first { it }
                    continue
                }
                var loopDelayMs = 250L
                runCatching {
                    val now = SystemClock.elapsedRealtime()
                    if (now < endElapsedMs) {
                        updateFloatingBypassState(now)
                        // Hide overlay only once LockOverlayActivity holds settled window focus (prevents show/hide ping-pong)
                        // and no pinned/floating app is active above it, or when a call rings outside Lockdown.
                        val floatingPkg = activeFloatingBlockPkg
                        if (floatingPkg != null) {
                            val clock = formatClock(endElapsedMs - now)
                            if (!windowOverlay.isShowing()) {
                                repo.incrementBlockedAttempts()
                            }
                            serviceScope.launch {
                                windowOverlay.show(subjectLabel, clock) { handleOverlayShieldTap() }
                            }
                        } else if (LockOverlayActivity.hasSettledFocus) {
                            escapeReassertAttempts = 0
                            lastEscapePkg = null
                            if (windowOverlay.isShowing()) {
                                serviceScope.launch { windowOverlay.hide() }
                            }
                        } else if (windowOverlay.isShowing() && isPhoneCallActive()) {
                            serviceScope.launch { windowOverlay.hide() }
                        }

                        if (!LockOverlayActivity.hasSettledFocus) {
                            val fgInfo = queryForegroundInfo()
                            val fgPkg = fgInfo?.pkg
                            val fgClass = fgInfo?.className
                            val whitelist = DeviceLockStateStore.readWhitelist(this@FocusLockService)
                            val prevUserPkg = lastConfirmedUserPackage
                            val wasInWhitelistedApp = prevUserPkg != null && isWhitelistAllowedPackage(prevUserPkg, whitelist)
                            if (wasInWhitelistedApp) {
                                loopDelayMs = 150L
                            }
                            val isTransientOrEmpty = fgPkg.isNullOrBlank() ||
                                fgPkg == "android" ||
                                fgPkg == getDefaultImePackage() ||
                                TRANSIENT_SYSTEM_PACKAGES.contains(fgPkg) ||
                                dynamicPickerPackages.contains(fgPkg) ||
                                isExplicitPhotosPickerClass(fgPkg, fgClass)

                            val needReassert = when {
                                fgPkg == packageName -> {
                                    lastConfirmedAllowedExternalPkg = null
                                    nonWhitelistedEscapeTicks = 0
                                    if (now >= activeAppLaunchGraceUntilMs()) {
                                        lastConfirmedUserPackage = null
                                        pendingAllowedLaunchPkg = null
                                        syncLaunchGracePkg = null
                                        allowedAppLaunchGraceUntilElapsedMs = 0L
                                        syncLaunchGraceUntilElapsedMs = 0L
                                    }
                                    escapeReassertAttempts = 0
                                    lastEscapePkg = null
                                    false
                                }
                                fgPkg != null && isLauncherPackage(fgPkg) -> {
                                    nonWhitelistedEscapeTicks = 0
                                    lastConfirmedAllowedExternalPkg = null
                                    pendingAllowedLaunchPkg = null
                                    syncLaunchGracePkg = null
                                    allowedAppLaunchGraceUntilElapsedMs = 0L
                                    syncLaunchGraceUntilElapsedMs = 0L
                                    true
                                }
                                fgPkg != null && isAllowedPackage(fgPkg, fgClass) -> {
                                    lastConfirmedAllowedExternalPkg = fgPkg
                                    lastConfirmedUserPackage = fgPkg
                                    nonWhitelistedEscapeTicks = 0
                                    if (fgPkg != SYSTEMUI_PACKAGE &&
                                        !isLauncherPackage(fgPkg) &&
                                        !isAppLockOrBiometricPrompt(fgPkg, fgClass)
                                    ) {
                                        pendingAllowedLaunchPkg = null
                                        syncLaunchGracePkg = null
                                        allowedAppLaunchGraceUntilElapsedMs = 0L
                                        syncLaunchGraceUntilElapsedMs = 0L
                                    }
                                    escapeReassertAttempts = 0
                                    lastEscapePkg = null
                                    false
                                }
                                isTransientOrEmpty && wasInWhitelistedApp -> {
                                    nonWhitelistedEscapeTicks = 0
                                    false
                                }
                                fgPkg == SYSTEMUI_PACKAGE && (LockOverlayActivity.isActivityStarted || now < activeAppLaunchGraceUntilMs()) -> {
                                    false
                                }
                                fgPkg != null && isAppLockOrBiometricPrompt(fgPkg, fgClass) -> {
                                    nonWhitelistedEscapeTicks = 0
                                    escapeReassertAttempts = 0
                                    lastEscapePkg = null
                                    false
                                }
                                fgPkg != null -> {
                                    if (!isTransientOrEmpty) {
                                        lastConfirmedUserPackage = fgPkg
                                    }
                                    if (wasInWhitelistedApp && nonWhitelistedEscapeTicks < 1) {
                                        nonWhitelistedEscapeTicks++
                                        false
                                    } else {
                                        nonWhitelistedEscapeTicks = 0
                                        lastConfirmedAllowedExternalPkg = null
                                        pendingAllowedLaunchPkg = null
                                        syncLaunchGracePkg = null
                                        allowedAppLaunchGraceUntilElapsedMs = 0L
                                        syncLaunchGraceUntilElapsedMs = 0L
                                        true
                                    }
                                }
                                // Only reassert on empty 20s UsageEvents when Activity is actually stopped (not during shade pull)
                                !LockOverlayActivity.isActivityStarted &&
                                    lastConfirmedAllowedExternalPkg == null &&
                                    !isPhoneCallActive() &&
                                    now >= activeDialerGraceUntilMs() &&
                                    now >= activeAppLaunchGraceUntilMs() -> true
                                else -> false
                            }
                            if (needReassert) {
                                val pkgChanged = fgPkg != null && fgPkg != lastEscapePkg
                                if (pkgChanged) {
                                    lastEscapePkg = fgPkg
                                    escapeReassertAttempts = 0
                                }
                                val clock = formatClock(endElapsedMs - now)
                                val wasShowing = windowOverlay.isShowing()
                                if (!wasShowing) {
                                    repo.incrementBlockedAttempts()
                                }
                                serviceScope.launch {
                                    windowOverlay.show(subjectLabel, clock) { handleOverlayShieldTap() }
                                }
                                // Attempt Activity relaunch at most twice per escape; afterwards keep the solid overlay
                                // shield up without fighting Recents/animations in an infinite ping-pong loop.
                                if (escapeReassertAttempts < MAX_REASSERT_ATTEMPTS &&
                                    now - lastOverlayLaunchMs >= REASSERT_COOLDOWN_MS
                                ) {
                                    lastOverlayLaunchMs = now
                                    escapeReassertAttempts++
                                    launchLockActivity()
                                }
                            }
                        }
                    } else if (activeFloatingBlockPkg != null) {
                        activeFloatingBlockPkg = null
                        activeFloatingBlockResumeWallMs = 0L
                    }
                }
                delay(loopDelayMs)
            }
        }
    }

    private fun stopLockSession(completedNaturally: Boolean, returnToApp: Boolean? = null) {
        isStoppingNormally = true
        val capturedEndAtMs = activeEndAtMs
        DeviceLockStateStore.clear(this)
        SessionCompleteAlarmReceiver.cancelExactAlarm(this)
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        val shouldReturnToApp = returnToApp ?: (
            pm.isInteractive && (LockOverlayActivity.isActivityStarted || windowOverlay.isShowing())
            )
        isRunning = false
        activeEndAtMs = 0L
        activeEndElapsedMs = 0L
        sessionStartWallMs = 0L
        activeFloatingBlockPkg = null
        activeFloatingBlockResumeWallMs = 0L
        timerJob?.cancel()
        guardJob?.cancel()
        windowOverlay.hide()
        LockWatchdogScheduler.cancel(this)
        val repo = (application as FocusedApp).container.repository
        serviceScope.launch {
            val previous = repo.finishLockSession(completedNaturally)
            restoreDnd(previous.previousDndFilter)
            if (completedNaturally) {
                val alertEndMs = capturedEndAtMs.takeIf { it > 0L } ?: previous.endAtMs
                SessionCompleteAlarmReceiver.triggerCompletionAlert(
                    this@FocusLockService,
                    alertEndMs,
                    previous.subjectNameEn
                )
                val pomo = DeviceLockStateStore.readPomodoroState(this@FocusLockService)
                if (pomo.isPomodoroActive && pomo.phase == PomodoroPhase.WORK) {
                    if (pomo.currentRound < pomo.totalRounds) {
                        val breakEnd = System.currentTimeMillis() + (pomo.breakDurationSec * 1000L)
                        val breakState = pomo.copy(
                            phase = PomodoroPhase.BREAK,
                            breakEndEpochMs = breakEnd
                        )
                        DeviceLockStateStore.savePomodoroState(this@FocusLockService, breakState)
                        PomodoroAlarmReceiver.scheduleBreakAlarms(this@FocusLockService, breakState)
                        PomodoroAlarmReceiver.showOngoingBreakNotification(this@FocusLockService, breakState)
                    } else {
                        PomodoroAlarmReceiver.cancelBreakAlarms(this@FocusLockService)
                        PomodoroAlarmReceiver.cancelBreakNotifications(this@FocusLockService)
                        DeviceLockStateStore.clearPomodoroState(this@FocusLockService)
                    }
                }
            } else {
                val pomo = DeviceLockStateStore.readPomodoroState(this@FocusLockService)
                if (pomo.isPomodoroActive) {
                    PomodoroAlarmReceiver.cancelBreakAlarms(this@FocusLockService)
                    PomodoroAlarmReceiver.cancelBreakNotifications(this@FocusLockService)
                    DeviceLockStateStore.clearPomodoroState(this@FocusLockService)
                }
            }
            FocusWidgetProvider.requestUpdate(this@FocusLockService)
            if (shouldReturnToApp) {
                val mainIntent = Intent(this@FocusLockService, MainActivity::class.java).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP
                    )
                }
                runCatching { startActivity(mainIntent) }
            }
            sendBroadcast(
                Intent(ACTION_LOCK_ENDED)
                    .setPackage(packageName)
                    .putExtra(EXTRA_RETURN_TO_APP, shouldReturnToApp)
            )
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (activeEndElapsedMs > SystemClock.elapsedRealtime()) {
            val restartIntent = Intent(applicationContext, FocusLockService::class.java).apply {
                action = ACTION_RESUME_LOCK
            }
            val pending = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                PendingIntent.getForegroundService(
                    applicationContext,
                    4799,
                    restartIntent,
                    PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE
                )
            } else {
                PendingIntent.getService(
                    applicationContext,
                    4799,
                    restartIntent,
                    PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE
                )
            }
            val am = getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.set(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                SystemClock.elapsedRealtime() + 150L,
                pending
            )
        }
        super.onTaskRemoved(rootIntent)
    }

    private fun formatRemainingClock(): String =
        formatClock((activeEndElapsedMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L))

    private fun formatClock(remainingMs: Long): String {
        val totalSec = (remainingMs / 1000L).coerceAtLeast(0L)
        val hrs = totalSec / 3600
        val mins = (totalSec % 3600) / 60
        val secs = totalSec % 60
        return String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
    }

    private fun handleOverlayShieldTap() {
        escapeReassertAttempts = 0
        lastEscapePkg = null
        lastOverlayLaunchMs = SystemClock.elapsedRealtime()
        if (LockOverlayActivity.hasSettledFocus && activeFloatingBlockPkg == null) {
            windowOverlay.hide()
        }
        launchLockActivity()
    }

    private fun isExplicitPhotosPickerClass(pkg: String, className: String?): Boolean {
        if (pkg != "com.google.android.apps.photos") return false
        val clsLower = className.orEmpty().lowercase(Locale.US)
        return clsLower.contains("picker") ||
            clsLower.contains("crop") ||
            clsLower.contains("getcontent")
    }

    private fun isTransientForBypass(pkg: String, className: String?): Boolean =
        pkg == "android" ||
            pkg == getDefaultImePackage() ||
            TRANSIENT_SYSTEM_PACKAGES.contains(pkg) ||
            dynamicPickerPackages.contains(pkg) ||
            isExplicitPhotosPickerClass(pkg, className)

    private fun updateFloatingBypassState(nowElapsed: Long) {
        if (isPhoneCallActive()) {
            if (activeFloatingBlockPkg != null) {
                activeFloatingBlockPkg = null
                activeFloatingBlockResumeWallMs = 0L
            }
            return
        }
        if (nowElapsed < activeAppLaunchGraceUntilMs() || nowElapsed < activeDialerGraceUntilMs()) {
            return
        }
        if (!PermissionHelper.hasUsageStatsPermission(this)) return

        val usm = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val end = System.currentTimeMillis()
        val begin = end - 20_000L
        val events = usm.queryEvents(begin, end)
        val event = UsageEvents.Event()

        val latestResumedByPkg = HashMap<String, Triple<String?, Long, Int>>()
        val latestEndedByPkg = HashMap<String, Pair<Long, Int>>()
        val latestStoppedByPkg = HashMap<String, Pair<Long, Int>>()
        var eventOrder = 0

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pkg = event.packageName ?: continue
            if (event.timeStamp < sessionStartWallMs) continue
            val isResume = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
            } else {
                @Suppress("DEPRECATION")
                event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
            }
            val isPause = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                event.eventType == UsageEvents.Event.ACTIVITY_PAUSED
            } else {
                @Suppress("DEPRECATION")
                event.eventType == UsageEvents.Event.MOVE_TO_BACKGROUND
            }
            val isStop = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                event.eventType == UsageEvents.Event.ACTIVITY_STOPPED

            val idx = eventOrder++
            if (isResume) {
                val prev = latestResumedByPkg[pkg]
                if (prev == null || event.timeStamp > prev.second || (event.timeStamp == prev.second && idx > prev.third)) {
                    latestResumedByPkg[pkg] = Triple(event.className, event.timeStamp, idx)
                }
            } else if (isPause || isStop) {
                val prev = latestEndedByPkg[pkg]
                if (prev == null || event.timeStamp > prev.first || (event.timeStamp == prev.first && idx > prev.second)) {
                    latestEndedByPkg[pkg] = event.timeStamp to idx
                }
                if (isStop) {
                    val prevStop = latestStoppedByPkg[pkg]
                    if (prevStop == null || event.timeStamp > prevStop.first || (event.timeStamp == prevStop.first && idx > prevStop.second)) {
                        latestStoppedByPkg[pkg] = event.timeStamp to idx
                    }
                }
            }
        }

        val currentBlocked = activeFloatingBlockPkg
        if (currentBlocked != null) {
            val stopped = latestStoppedByPkg[currentBlocked]
            if (stopped != null && stopped.first >= activeFloatingBlockResumeWallMs) {
                activeFloatingBlockPkg = null
                activeFloatingBlockResumeWallMs = 0L
            }
        }

        var newestDisallowedPkg: String? = null
        var newestDisallowedTs = activeFloatingBlockResumeWallMs
        for ((pkg, resumeTriple) in latestResumedByPkg) {
            val (cls, resumeTs, resumeIdx) = resumeTriple
            val ended = latestEndedByPkg[pkg]
            val hasNewerPauseOrStop = ended != null &&
                (ended.first > resumeTs || (ended.first == resumeTs && ended.second > resumeIdx))
            if (hasNewerPauseOrStop) continue
            if (pkg == packageName) continue
            if (isAllowedPackage(pkg, cls)) continue
            if (isAppLockOrBiometricPrompt(pkg, cls)) continue
            if (isLauncherPackage(pkg)) continue
            if (isTransientForBypass(pkg, cls)) continue
            if (resumeTs >= newestDisallowedTs) {
                newestDisallowedTs = resumeTs
                newestDisallowedPkg = pkg
            }
        }
        if (newestDisallowedPkg != null) {
            activeFloatingBlockPkg = newestDisallowedPkg
            activeFloatingBlockResumeWallMs = newestDisallowedTs
        }
    }

    private fun isScreenInteractiveNow(): Boolean =
        (getSystemService(Context.POWER_SERVICE) as PowerManager).isInteractive

    private fun launchLockActivity() {
        if (!isScreenInteractiveNow()) return
        val intent = Intent(this, LockOverlayActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_NO_ANIMATION
            )
        }
        runCatching { startActivity(intent) }
    }

    private fun queryForegroundInfo(): ForegroundAppInfo? {
        if (!PermissionHelper.hasUsageStatsPermission(this)) return null
        val usm = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val end = System.currentTimeMillis()
        val begin = end - 20_000L
        val events = usm.queryEvents(begin, end)
        val event = UsageEvents.Event()
        val whitelist = DeviceLockStateStore.readWhitelist(this)
        val activeWhitelistedKeys = mutableSetOf<String>()
        var latestResumedPkg: String? = null
        var latestResumedClass: String? = null
        var latestResumedTime = 0L
        var latestPausedPkg: String? = null
        var latestPausedTime = 0L
        var latestPausedOrStoppedTime = 0L
        var latestWhitelistedPausedOrStoppedTime = 0L
        var latestWhitelistedPausedPkg: String? = null
        var latestOwnResumedTime = 0L
        var latestAuthResumedTime = 0L
        val activeLauncherKeys = LinkedHashMap<String, Triple<String, String?, Long>>()

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pkg = event.packageName ?: continue
            val activityKey = "$pkg/${event.className ?: ""}"
            val isResume = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
            } else {
                @Suppress("DEPRECATION")
                event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
            }
            val isPause = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                event.eventType == UsageEvents.Event.ACTIVITY_PAUSED
            } else {
                @Suppress("DEPRECATION")
                event.eventType == UsageEvents.Event.MOVE_TO_BACKGROUND
            }
            val isStop = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                event.eventType == UsageEvents.Event.ACTIVITY_STOPPED

            if (isResume) {
                if (pkg == packageName) {
                    if (event.timeStamp >= latestOwnResumedTime) {
                        latestOwnResumedTime = event.timeStamp
                    }
                    if (event.timeStamp >= latestAuthResumedTime) {
                        latestAuthResumedTime = 0L
                    }
                } else if (isLauncherPackage(pkg)) {
                    activeLauncherKeys[activityKey] = Triple(pkg, event.className, event.timeStamp)
                } else if (isWhitelistAllowedPackage(pkg, whitelist, event.className)) {
                    activeWhitelistedKeys.add(activityKey)
                    if (event.timeStamp >= latestAuthResumedTime) {
                        latestAuthResumedTime = 0L
                    }
                } else if (isAppLockOrBiometricPrompt(pkg, event.className)) {
                    if (event.timeStamp >= latestAuthResumedTime) {
                        latestAuthResumedTime = event.timeStamp
                    }
                } else if (isAllowedPackage(pkg, event.className)) {
                    if (event.timeStamp >= latestAuthResumedTime) {
                        latestAuthResumedTime = 0L
                    }
                }
                if (event.timeStamp >= latestResumedTime) {
                    latestResumedTime = event.timeStamp
                    latestResumedPkg = pkg
                    latestResumedClass = event.className
                }
            } else if (isPause || isStop) {
                if (activeLauncherKeys.isNotEmpty() && isLauncherPackage(pkg)) {
                    activeLauncherKeys.remove(activityKey)
                } else {
                    activeWhitelistedKeys.remove(activityKey)
                }
                if (isPause && event.timeStamp >= latestPausedTime) {
                    latestPausedTime = event.timeStamp
                    latestPausedPkg = pkg
                }
                if ((isPause || isStop) && event.timeStamp >= latestPausedOrStoppedTime) {
                    latestPausedOrStoppedTime = event.timeStamp
                }
                if ((isPause || isStop) &&
                    isWhitelistAllowedPackage(pkg, whitelist, event.className) &&
                    event.timeStamp >= latestWhitelistedPausedOrStoppedTime
                ) {
                    latestWhitelistedPausedOrStoppedTime = event.timeStamp
                    latestWhitelistedPausedPkg = pkg
                }
            }
        }

        if (latestOwnResumedTime > 0L) {
            activeLauncherKeys.entries.removeAll { it.value.third <= latestOwnResumedTime }
        }

        val nowElapsed = SystemClock.elapsedRealtime()
        val inLaunchGrace = nowElapsed < activeAppLaunchGraceUntilMs()
        val inDialerGrace = nowElapsed < activeDialerGraceUntilMs()

        val newestLauncher = activeLauncherKeys.values.maxByOrNull { it.third }
        if (newestLauncher != null) {
            val leftAuthToLauncher = latestAuthResumedTime > 0L && newestLauncher.third >= latestAuthResumedTime
            if (leftAuthToLauncher || (!inLaunchGrace && !inDialerGrace)) {
                return ForegroundAppInfo(newestLauncher.first, newestLauncher.second)
            }
        }

        // Keep whitelisted app allowed while any of its activities stays resumed (handles internal A->B transitions)
        if (latestResumedPkg != null && isWhitelistAllowedPackage(latestResumedPkg, whitelist, latestResumedClass) && activeWhitelistedKeys.isNotEmpty()) {
            return ForegroundAppInfo(latestResumedPkg, latestResumedClass)
        }

        // If user just exited a whitelisted app (e.g. Home/Recents/gesture) without another app resuming yet,
        // lock immediately after a 450ms grace for internal activity transitions.
        if (activeWhitelistedKeys.isEmpty() &&
            latestPausedTime > latestResumedTime &&
            latestPausedPkg != null &&
            isWhitelistAllowedPackage(latestPausedPkg, whitelist) &&
            (end - latestPausedTime) > 450L &&
            !inLaunchGrace
        ) {
            return ForegroundAppInfo(EXITED_ALLOWED_APP_SENTINEL, null)
        }

        if (activeWhitelistedKeys.isEmpty() &&
            activeLauncherKeys.isEmpty() &&
            latestWhitelistedPausedOrStoppedTime >= latestResumedTime &&
            latestWhitelistedPausedPkg != null &&
            (end - latestWhitelistedPausedOrStoppedTime) > 500L &&
            !inLaunchGrace &&
            !inDialerGrace
        ) {
            return ForegroundAppInfo(EXITED_ALLOWED_APP_SENTINEL, null)
        }

        if (activeWhitelistedKeys.isEmpty() &&
            activeLauncherKeys.isEmpty() &&
            latestPausedOrStoppedTime >= latestResumedTime
        ) {
            lastKnownResumedInfo = null
            return null
        }

        if (latestResumedPkg != null) {
            if (isLauncherPackage(latestResumedPkg) && (inLaunchGrace || inDialerGrace)) {
                return null
            }
            val info = ForegroundAppInfo(latestResumedPkg, latestResumedClass)
            lastKnownResumedInfo = info
            return info
        }
        return lastKnownResumedInfo
    }

    private fun isLauncherPackage(pkg: String): Boolean {
        val now = SystemClock.elapsedRealtime()
        val homePkg = if (cachedHomePkgUpdatedElapsedMs > 0L && now - cachedHomePkgUpdatedElapsedMs < 5_000L) {
            cachedHomePkg
        } else {
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.resolveActivity(homeIntent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
            } else {
                @Suppress("DEPRECATION")
                packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
            }?.activityInfo?.packageName
            cachedHomePkg = resolved
            cachedHomePkgUpdatedElapsedMs = now
            resolved
        }
        return pkg == homePkg
    }

    private fun getDefaultImePackage(): String? {
        val imeId = runCatching {
            Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        }.getOrNull() ?: return null
        return imeId.substringBefore('/').takeIf { it.isNotBlank() }
    }

    private fun isWhitelistAllowedPackage(
        pkg: String,
        whitelist: Set<String>,
        className: String? = null
    ): Boolean {
        if (whitelist.contains(pkg)) return true
        // ColorOS / Realme / MIUI often route Contacts launcher alias into a sibling contacts package
        if (CONTACTS_PACKAGES.contains(pkg) && whitelist.any { CONTACTS_PACKAGES.contains(it) }) {
            return true
        }
        // Gemini (com.google.android.apps.bard) often runs inside Google Quick Search Box
        if (pkg == GEMINI_HOST_PACKAGE && whitelist.contains(GEMINI_BARD_PACKAGE)) {
            val clsLower = className?.lowercase(Locale.US)
            return clsLower.isNullOrBlank() ||
                clsLower.contains("robin") ||
                clsLower.contains("gemini") ||
                clsLower.contains("assistant")
        }
        return false
    }

    /**
     * Allows OS App Lock / Biometric / Fingerprint / PIN confirmation overlays to finish
     * when launching or actively using a whitelisted study app or emergency dialer.
     */
    private fun isAppLockOrBiometricPrompt(pkg: String, className: String?): Boolean {
        if (pkg == EXITED_ALLOWED_APP_SENTINEL || activeStrictness == StrictnessLevel.LOCKDOWN) {
            return false
        }
        val now = SystemClock.elapsedRealtime()
        val hasAuthContext =
            now < activeAppLaunchGraceUntilMs() ||
                now < activeDialerGraceUntilMs() ||
                lastConfirmedAllowedExternalPkg != null
        if (!hasAuthContext) return false

        val clsLower = className.orEmpty().lowercase(Locale.US)
        val pkgLower = pkg.lowercase(Locale.US)
        val classMatchesAuth = AUTH_CLASS_KEYWORDS.any { clsLower.contains(it) }

        // Keep general Settings, App Info, PackageInstaller, and Play Store strictly blocked;
        // permit Settings only for its ConfirmDeviceCredential / Biometric / AppLock prompt.
        if (NEVER_ALLOW_PACKAGES.contains(pkg)) {
            return pkg == "com.android.settings" && classMatchesAuth
        }

        if (pkg == SYSTEMUI_PACKAGE) return true

        if (pkg == "android") {
            return classMatchesAuth || clsLower.contains("resolveractivity") || clsLower.contains("chooseractivity")
        }

        if (pkg == "com.samsung.android.biometrics.app.setting" || pkg == "com.samsung.android.da.daagent") {
            return true
        }

        // Scoped OEM AppLock / Dual-App chooser packages: allow ONLY verification or dual-app chooser classes
        // (never general cleaner/settings/app-info/force-stop screens).
        if (SCOPED_OEM_APPLOCK_PACKAGES.contains(pkg)) {
            return classMatchesAuth ||
                (now < activeAppLaunchGraceUntilMs() && clsLower.isBlank())
        }

        return classMatchesAuth ||
            pkgLower.contains("applock") ||
            pkgLower.contains("ntapplocker") ||
            pkgLower.contains("biometric")
    }

    private fun isPhoneCallActive(): Boolean {
        if (activeStrictness == StrictnessLevel.LOCKDOWN) return false
        val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        return audio.mode == AudioManager.MODE_RINGTONE ||
            audio.mode == AudioManager.MODE_IN_CALL ||
            audio.mode == AudioManager.MODE_IN_COMMUNICATION
    }

    private fun isAllowedPackage(pkg: String, className: String? = null): Boolean {
        if (pkg == EXITED_ALLOWED_APP_SENTINEL) return false
        if (pkg == packageName) return true
        if (NEVER_ALLOW_PACKAGES.contains(pkg)) return false

        // Pure Lockdown restricts both allowed study apps and dialer/calls
        if (activeStrictness == StrictnessLevel.LOCKDOWN) {
            return false
        }

        val whitelist = DeviceLockStateStore.readWhitelist(this)
        if (isWhitelistAllowedPackage(pkg, whitelist, className)) return true

        // Dedicated InCall / Telecom packages only host active or incoming call screens
        if (INCALL_PACKAGES.contains(pkg)) {
            return true
        }

        val inCallOrRinging = isPhoneCallActive()
        val inDialerGrace = SystemClock.elapsedRealtime() < activeDialerGraceUntilMs()

        val telecom = getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
        val defaultDialer = telecom?.defaultDialerPackage
        if (pkg == defaultDialer || DIALER_PACKAGES.contains(pkg)) {
            return inCallOrRinging || inDialerGrace || isCallScreenClass(className)
        }

        // Allow third-party caller ID / call screen apps (e.g. Truecaller, Eyecon) while a call is ringing/active
        if (inCallOrRinging && CALLER_ID_PACKAGES.contains(pkg)) {
            return true
        }

        // All other apps (including Settings, App Info, PackageInstaller, Play Store) stay blocked even during calls
        return false
    }

    private fun isCallScreenClass(className: String?): Boolean {
        if (className.isNullOrBlank()) return false
        val cls = className.lowercase(Locale.US)
        return CALL_CLASS_KEYWORDS.any { cls.contains(it) }
    }

    private fun applyFocusDnd(allowCallsAndCompactAlert: Boolean): Int {
        if (!PermissionHelper.hasDndPolicyAccess(this)) return -1
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val previous = nm.currentInterruptionFilter
        if (allowCallsAndCompactAlert) {
            runCatching {
                val currentPolicy = nm.notificationPolicy
                DeviceLockStateStore.savePreviousDndPolicy(this, currentPolicy)
                val updatedCats = currentPolicy.priorityCategories or
                    NotificationManager.Policy.PRIORITY_CATEGORY_CALLS or
                    NotificationManager.Policy.PRIORITY_CATEGORY_REPEAT_CALLERS
                val updatedPolicy = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val allowBannerMask = NotificationManager.Policy.SUPPRESSED_EFFECT_PEEK or
                        NotificationManager.Policy.SUPPRESSED_EFFECT_FULL_SCREEN_INTENT
                    NotificationManager.Policy(
                        updatedCats,
                        NotificationManager.Policy.PRIORITY_SENDERS_ANY,
                        currentPolicy.priorityMessageSenders,
                        currentPolicy.suppressedVisualEffects and allowBannerMask.inv()
                    )
                } else {
                    NotificationManager.Policy(
                        updatedCats,
                        NotificationManager.Policy.PRIORITY_SENDERS_ANY,
                        currentPolicy.priorityMessageSenders
                    )
                }
                nm.notificationPolicy = updatedPolicy
            }
        }
        if (previous != NotificationManager.INTERRUPTION_FILTER_PRIORITY) {
            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
        }
        return previous
    }

    private fun restoreDnd(previousFilter: Int) {
        if (!PermissionHelper.hasDndPolicyAccess(this)) return
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        DeviceLockStateStore.takePreviousDndPolicy(this)?.let { prevPolicy ->
            runCatching { nm.notificationPolicy = prevPolicy }
        }
        if (previousFilter >= 0) {
            runCatching { nm.setInterruptionFilter(previousFilter) }
        }
    }

    private fun buildNotification(remainingMs: Long, subjectLabel: String): Notification {
        val totalSec = (remainingMs / 1000L).coerceAtLeast(0L)
        val hrs = totalSec / 3600
        val mins = (totalSec % 3600) / 60
        val secs = totalSec % 60
        val timeText = String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)

        val openIntent = Intent(this, LockOverlayActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            100,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_LOCK_ID)
            .setSmallIcon(R.drawable.ic_lock_notif)
            .setContentTitle("$subjectLabel • $timeText left")
            .setContentText("Phone locked for I Am Focused session. Incoming & emergency calls allowed.")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .build()
    }

    private fun resolveDynamicPickerPackages(): Set<String> {
        val intents = listOf(
            Intent("android.provider.action.PICK_IMAGES"),
            Intent(Intent.ACTION_OPEN_DOCUMENT).apply { type = "image/*" },
            Intent(Intent.ACTION_GET_CONTENT).apply { type = "image/*" }
        )
        val result = mutableSetOf<String>()
        intents.forEach { intent ->
            val resolved = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    packageManager.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    packageManager.queryIntentActivities(intent, 0)
                }
            }.getOrNull().orEmpty()
            resolved.forEach { info ->
                val activityInfo = info.activityInfo ?: return@forEach
                val pkg = activityInfo.packageName
                val appFlags = activityInfo.applicationInfo?.flags ?: 0
                val isSystemApp = (appFlags and (
                    android.content.pm.ApplicationInfo.FLAG_SYSTEM or
                        android.content.pm.ApplicationInfo.FLAG_UPDATED_SYSTEM_APP
                    )) != 0
                if (pkg.isNotBlank() && isSystemApp && pkg != "com.google.android.apps.photos") {
                    result.add(pkg)
                }
            }
        }
        return result
    }

    override fun onDestroy() {
        isRunning = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            audioModeListener?.let { listener ->
                val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
                runCatching { audio.removeOnModeChangedListener(listener) }
            }
            audioModeListener = null
        }
        runCatching { unregisterReceiver(screenWakeReceiver) }
        timerJob?.cancel()
        guardJob?.cancel()
        windowOverlay.hide()
        if (!isStoppingNormally) {
            val dpState = DeviceLockStateStore.read(this)
            if (dpState.isLocked && dpState.endAtMs > System.currentTimeMillis()) {
                // Unexpected stop (e.g. QS Active Apps -> Stop): schedule instant ~1.5s recovery
                LockWatchdogScheduler.scheduleNext(this, delayMs = 1_500L)
                LockWatchdogJobService.schedule(this, minLatencyMs = 2_000L, deadlineMs = 4_000L)
            }
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        @Volatile
        var isRunning: Boolean = false
            private set

        @Volatile
        private var syncLaunchGracePkg: String? = null

        @Volatile
        private var syncLaunchGraceUntilElapsedMs: Long = 0L

        @Volatile
        private var syncDialerGraceUntilElapsedMs: Long = 0L

        const val CHANNEL_LOCK_ID = "focus_lock_channel"
        const val CHANNEL_SLOT_ID = "slot_alert_channel"
        const val CHANNEL_COMPLETE_ID = "focus_complete_v2"
        private const val NOTIFICATION_ID = 4701
        private const val COMPLETION_NOTIFICATION_ID = 4702
        private const val GEMINI_BARD_PACKAGE = "com.google.android.apps.bard"
        private const val GEMINI_HOST_PACKAGE = "com.google.android.googlequicksearchbox"

        const val ACTION_START_LOCK = "com.iamfocused.app.ACTION_START_LOCK"
        const val ACTION_RESUME_LOCK = "com.iamfocused.app.ACTION_RESUME_LOCK"
        const val ACTION_REASSERT_LOCK = "com.iamfocused.app.ACTION_REASSERT_LOCK"
        const val ACTION_LOCK_SCREEN_VISIBLE = "com.iamfocused.app.ACTION_LOCK_SCREEN_VISIBLE"
        const val ACTION_GRANT_DIALER_GRACE = "com.iamfocused.app.ACTION_GRANT_DIALER_GRACE"
        const val ACTION_ALLOW_APP_LAUNCH_GRACE = "com.iamfocused.app.ACTION_ALLOW_APP_LAUNCH_GRACE"
        const val ACTION_STOP_EARLY = "com.iamfocused.app.ACTION_STOP_EARLY"
        const val ACTION_LOCK_ENDED = "com.iamfocused.app.ACTION_LOCK_ENDED"

        private const val DIALER_GRACE_MS = 20_000L
        private const val ALLOWED_APP_LAUNCH_GRACE_MS = 15_000L
        private const val REASSERT_COOLDOWN_MS = 900L
        private const val MAX_REASSERT_ATTEMPTS = 2
        private const val SYSTEMUI_PACKAGE = "com.android.systemui"
        private const val EXITED_ALLOWED_APP_SENTINEL = "__EXITED_ALLOWED_APP__"
        const val EXTRA_SHOW_WINDOW_SHIELD = "extra_show_window_shield"
        const val EXTRA_RETURN_TO_APP = "extra_return_to_app"
        const val EXTRA_ALLOWED_PKG = "extra_allowed_pkg"

        private val AUTH_CLASS_KEYWORDS = listOf(
            "applock",
            "app_lock",
            "biometric",
            "fingerprint",
            "faceunlock",
            "confirmlock",
            "confirmdevicecredential",
            "confirmpassword",
            "verifypassword",
            "privacyprotect",
            "lockconfirm",
            "patternlock",
            "pinlock",
            "credential",
            "authcontainer",
            "authactivity",
            "keyguardconfirm",
            "dualapp",
            "multiapp",
            "chooser",
            "resolver"
        )

        private val SCOPED_OEM_APPLOCK_PACKAGES = setOf(
            "com.miui.securitycore",
            "com.miui.securitycenter",
            "com.miui.guardprovider",
            "com.oplus.safecenter",
            "com.coloros.safecenter",
            "com.oplus.multiapp",
            "com.oplus.securitypermission",
            "com.oneplus.applock",
            "com.nothing.applock",
            "com.nothing.applocker",
            "com.nothing.securitycenter",
            "com.samsung.android.knox.containercore",
            "com.iqoo.secure",
            "com.vivo.abe",
            "com.vivo.permissionmanager",
            "com.huawei.systemmanager",
            "com.hihonor.systemmanager",
            "com.transsion.applock",
            "com.motorola.applock",
            "com.asus.mobilemanager",
            "com.lenovo.security",
            "com.google.android.gms",
            "com.oppo.safe",
            "com.coloros.appmanager",
            "com.android.permissioncontroller",
            "com.google.android.permissioncontroller",
            "com.android.intentresolver"
        )

        private val CONTACTS_PACKAGES = setOf(
            "com.android.contacts",
            "com.google.android.contacts",
            "com.coloros.contacts",
            "com.oplus.contacts",
            "com.samsung.android.contacts",
            "com.miui.contacts"
        )

        private data class ForegroundAppInfo(
            val pkg: String,
            val className: String?
        )

        private val TRANSIENT_SYSTEM_PACKAGES = setOf(
            "com.google.android.providers.media.module",
            "com.android.providers.media.module",
            "com.google.android.documentsui",
            "com.android.documentsui",
            "com.google.android.permissioncontroller",
            "com.android.permissioncontroller",
            "com.android.systemui",
            "com.google.android.gms",
            "com.google.android.photopicker",
            "com.android.photopicker",
            "com.android.providers.media"
        )

        private val NEVER_ALLOW_PACKAGES = setOf(
            "com.android.settings",
            "com.android.packageinstaller",
            "com.google.android.packageinstaller",
            "com.android.vending"
        )

        const val EXTRA_SUBJECT_ID = "extra_subject_id"
        const val EXTRA_SLOT_ID = "extra_slot_id"
        const val EXTRA_DURATION_SEC = "extra_duration_sec"
        const val EXTRA_STRICTNESS = "extra_strictness"
        const val EXTRA_ENABLE_DND = "extra_enable_dnd"

        private val CALL_CLASS_KEYWORDS = listOf(
            "incall",
            "callui",
            "callactivity",
            "answer",
            "returntocall",
            "videocall",
            "voip"
        )

        private val INCALL_PACKAGES = setOf(
            "com.android.incallui",
            "com.samsung.android.incallui",
            "com.oplus.incallui",
            "com.coloros.incallui",
            "com.miui.incallui",
            "com.android.server.telecom",
            "com.android.phone",
            "com.android.emergency"
        )

        private val DIALER_PACKAGES = setOf(
            "com.android.dialer",
            "com.google.android.dialer",
            "com.samsung.android.dialer",
            "com.oplus.dialer",
            "com.coloros.dialer",
            "com.oneplus.dialer",
            "com.android.contacts",
            "com.miui.contacts"
        )

        private val CALLER_ID_PACKAGES = setOf(
            "com.truecaller",
            "com.eyecon.global",
            "com.callapp.contacts",
            "com.hiya.star",
            "com.sh.smart.caller"
        )

        fun createNotificationChannels(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val lockChannel = NotificationChannel(
                CHANNEL_LOCK_ID,
                context.getString(R.string.channel_lock_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.channel_lock_desc)
                setShowBadge(false)
            }
            val slotChannel = NotificationChannel(
                CHANNEL_SLOT_ID,
                context.getString(R.string.channel_slot_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.channel_slot_desc)
            }
            val completeChannel = NotificationChannel(
                CHANNEL_COMPLETE_ID,
                "Focus Session Complete",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Sound and vibration alert when a focus lock finishes."
                val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                if (soundUri != null) {
                    setSound(
                        soundUri,
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                }
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 300, 150, 300, 150, 450)
            }
            nm.createNotificationChannel(lockChannel)
            nm.createNotificationChannel(slotChannel)
            nm.createNotificationChannel(completeChannel)
        }

        fun startLock(
            context: Context,
            subjectId: Long,
            slotId: Long?,
            durationSeconds: Long,
            strictness: StrictnessLevel,
            enableDnd: Boolean
        ) {
            val intent = Intent(context, FocusLockService::class.java).apply {
                action = ACTION_START_LOCK
                putExtra(EXTRA_SUBJECT_ID, subjectId)
                putExtra(EXTRA_SLOT_ID, slotId ?: -1L)
                putExtra(EXTRA_DURATION_SEC, durationSeconds)
                putExtra(EXTRA_STRICTNESS, strictness.name)
                putExtra(EXTRA_ENABLE_DND, enableDnd)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun resumeLock(context: Context) {
            val intent = Intent(context, FocusLockService::class.java).apply {
                action = ACTION_RESUME_LOCK
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopEarly(context: Context, returnToApp: Boolean = true) {
            val intent = Intent(context, FocusLockService::class.java).apply {
                action = ACTION_STOP_EARLY
                putExtra(EXTRA_RETURN_TO_APP, returnToApp)
            }
            context.startService(intent)
        }

        fun reassertLock(context: Context, showWindowShield: Boolean = true) {
            val intent = Intent(context, FocusLockService::class.java).apply {
                action = ACTION_REASSERT_LOCK
                putExtra(EXTRA_SHOW_WINDOW_SHIELD, showWindowShield)
            }
            runCatching { context.startService(intent) }
        }

        fun notifyOverlayVisible(context: Context) {
            val intent = Intent(context, FocusLockService::class.java).apply {
                action = ACTION_LOCK_SCREEN_VISIBLE
            }
            runCatching { context.startService(intent) }
        }

        fun grantDialerGrace(context: Context) {
            syncDialerGraceUntilElapsedMs = SystemClock.elapsedRealtime() + DIALER_GRACE_MS
            val intent = Intent(context, FocusLockService::class.java).apply {
                action = ACTION_GRANT_DIALER_GRACE
            }
            runCatching { context.startService(intent) }
        }

        fun grantAllowedAppLaunchGrace(context: Context, packageName: String) {
            val dp = DeviceLockStateStore.read(context)
            if (dp.strictness != StrictnessLevel.LOCKDOWN) {
                syncLaunchGracePkg = packageName
                syncLaunchGraceUntilElapsedMs = SystemClock.elapsedRealtime() + ALLOWED_APP_LAUNCH_GRACE_MS
            }
            val intent = Intent(context, FocusLockService::class.java).apply {
                action = ACTION_ALLOW_APP_LAUNCH_GRACE
                putExtra(EXTRA_ALLOWED_PKG, packageName)
            }
            runCatching { context.startService(intent) }
        }
    }
}

