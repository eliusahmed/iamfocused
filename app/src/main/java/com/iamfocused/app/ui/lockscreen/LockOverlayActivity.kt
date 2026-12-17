package com.iamfocused.app.ui.lockscreen

import androidx.core.content.ContextCompat
import android.app.Activity
import android.app.ActivityOptions
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.Process
import android.os.SystemClock
import android.os.UserHandle
import android.view.WindowManager
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.iamfocused.app.FocusedApp
import com.iamfocused.app.MainActivity
import com.iamfocused.app.data.local.prefs.DeviceLockStateStore
import com.iamfocused.app.domain.model.ActiveLockState
import com.iamfocused.app.domain.model.AppLanguage
import com.iamfocused.app.domain.model.LockScreenPreset
import com.iamfocused.app.domain.model.PomodoroPhase
import com.iamfocused.app.domain.model.StrictnessLevel
import com.iamfocused.app.domain.model.ThemeMode
import com.iamfocused.app.service.FocusLockService
import com.iamfocused.app.ui.components.BRUTAL_QUOTES
import com.iamfocused.app.ui.components.NotesBottomSheet
import com.iamfocused.app.ui.components.bi
import com.iamfocused.app.ui.components.formatDurationMinutes
import com.iamfocused.app.ui.theme.FocusedTheme
import com.iamfocused.app.util.AmbientSoundPlayer
import com.iamfocused.app.util.AmbientSoundType
import com.iamfocused.app.util.PermissionHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.random.Random



class LockOverlayActivity : ComponentActivity() {

    private val soundPlayer = AmbientSoundPlayer()

    @Volatile
    private var isLockSessionActive = false

    @Volatile
    private var isLockdownSession = false

    @Volatile
    private var allowExternalSwitchUntilElapsedMs = 0L

    @Volatile
    private var isInternalDialogOpen = false

    @Volatile
    private var lastAppliedCallUiActive = false

    private var audioModeListener: AudioManager.OnModeChangedListener? = null
    private var dualProfileChoiceState by mutableStateOf<Pair<String, List<Pair<UserHandle, LauncherActivityInfo>>>?>(null)
    private var lastUserInteractionTick by mutableLongStateOf(0L)
    private var keepScreenOnActive by mutableStateOf(false)

    private val mainHandler = Handler(Looper.getMainLooper())
    private val settledFocusNotifyRunnable = Runnable {
        if (hasWindowFocus() && isActivityStarted && isForegroundVisible && isLockSessionActive && !isFinishing) {
            hasSettledFocus = true
            FocusLockService.notifyOverlayVisible(this)
        }
    }
    private val focusLostCheckRunnable = Runnable {
        if (!hasWindowFocus() &&
            isLockSessionActive &&
            !isInternalDialogOpen &&
            !isExternalSwitchAllowed() &&
            !isCallAudioActive() &&
            !isFinishing
        ) {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            if (pm.isInteractive) {
                FocusLockService.reassertLock(this, showWindowShield = true)
            }
        }
    }

    private val lockEndedReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == FocusLockService.ACTION_LOCK_ENDED) {
                val shouldReturn = intent.getBooleanExtra(FocusLockService.EXTRA_RETURN_TO_APP, isActivityStarted)
                isLockSessionActive = false
                if (shouldReturn) {
                    returnToMainApp()
                }
                finish()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (DeviceLockStateStore.readRemainingMs(this) > 0L) {
            suppressTransitionAnimation()
        }
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(false)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        }
        applyImmersiveLockBars()

        ViewCompat.setOnApplyWindowInsetsListener(window.decorView) { view, insets ->
            if (insets.isVisible(WindowInsetsCompat.Type.statusBars()) && !isCallAudioActive()) {
                view.post { applyImmersiveLockBars() }
            }
            ViewCompat.onApplyWindowInsets(view, insets)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val listener = AudioManager.OnModeChangedListener {
                mainHandler.post { syncCallBarsIfNeeded(force = true) }
            }
            audioModeListener = listener
            runCatching { audio.addOnModeChangedListener(mainExecutor, listener) }
        }

        val initialDpLock = DeviceLockStateStore.read(this)
        isLockSessionActive = initialDpLock.isLocked && initialDpLock.endAtMs > System.currentTimeMillis()
        isLockdownSession = initialDpLock.strictness == StrictnessLevel.LOCKDOWN

ContextCompat.registerReceiver(
    this,
    lockEndedReceiver,
    IntentFilter(FocusLockService.ACTION_LOCK_ENDED),
    ContextCompat.RECEIVER_NOT_EXPORTED
)

        val repo = (application as FocusedApp).container.repository

        setContent {
            val activeLock by repo.activeLockFlow.collectAsStateWithLifecycle(ActiveLockState())
            val settings by repo.userSettingsFlow.collectAsStateWithLifecycle(com.iamfocused.app.domain.model.UserSettings())

            LaunchedEffect(activeLock.isLocked, activeLock.endAtMs, activeLock.strictness) {
                isLockSessionActive = activeLock.isLocked && activeLock.endAtMs > System.currentTimeMillis()
                isLockdownSession = activeLock.strictness == StrictnessLevel.LOCKDOWN
                if (!activeLock.isLocked && activeLock.endAtMs == 0L) {
                    delay(500L)
                    if (!isFinishing && !repo.getActiveLock().isLocked) {
                        isLockSessionActive = false
                        if (isActivityStarted) {
                            returnToMainApp()
                        }
                        finish()
                    }
                }
            }

            LaunchedEffect(settings.lockScreenTimeoutSeconds) {
                keepScreenOnActive = settings.lockScreenTimeoutSeconds == -1
                if (keepScreenOnActive) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    restoreScreenBrightness()
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            FocusedTheme(themeMode = ThemeMode.DARK) {
                LockScreenContent(
                    activeLock = activeLock,
                    whitelistedPackages = settings.whitelistedPackages,
                    hasCustomWallpaper = settings.hasCustomWallpaper,
                    wallpaperDimAlpha = settings.wallpaperDimAlpha,
                    customPinnedQuote = settings.customPinnedQuote,
                    showLockScreenTodos = settings.showLockScreenTodos,
                    lockScreenTimeoutSeconds = settings.lockScreenTimeoutSeconds,
                    lockScreenPreset = settings.lockScreenPreset,
                    examTitle = settings.examTitle,
                    examEpochDay = settings.examEpochDay,
                    dailyGoalMinutes = settings.dailyGoalMinutes,
                    lastUserInteractionTick = lastUserInteractionTick,
                    isBangla = settings.language == AppLanguage.BANGLA,
                    soundPlayer = soundPlayer,
                    onDialogStateChanged = { open ->
                        isInternalDialogOpen = open
                        if (open) restoreScreenBrightness()
                    },
                    onScreenTimeoutExpired = {
                        if (isForegroundVisible && !isInternalDialogOpen && !isFinishing) {
                            dimScreenForSleep()
                        }
                    },
                    onTick = { syncCallBarsIfNeeded(force = false) },
                    onLaunchStudyApp = { pkg ->
                        val profiles = resolveStudyAppProfiles(pkg)
                        if (profiles.size > 1) {
                            dualProfileChoiceState = pkg to profiles
                        } else if (profiles.size == 1) {
                            val (userHandle, activityInfo) = profiles.first()
                            launchStudyAppProfile(pkg, userHandle, activityInfo)
                        } else {
                            val launchIntent = resolveStudyAppLaunchIntent(pkg)
                            if (launchIntent != null) {
                                allowExternalSwitchUntilElapsedMs = SystemClock.elapsedRealtime() + EXTERNAL_SWITCH_GRACE_MS
                                cancelPendingFocusHandlers()
                                FocusLockService.grantAllowedAppLaunchGrace(this, pkg)
                                launchIntent.addFlags(
                                    Intent.FLAG_ACTIVITY_NEW_TASK or
                                        Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
                                )
                                val balOptions = buildBalActivityOptionsBundle()
                                runCatching {
                                    if (balOptions != null) {
                                        startActivity(launchIntent, balOptions)
                                    } else {
                                        startActivity(launchIntent)
                                    }
                                }
                            }
                        }
                    },
                    onEmergencyCall = { phoneNumber ->
                        allowExternalSwitchUntilElapsedMs = SystemClock.elapsedRealtime() + EXTERNAL_SWITCH_GRACE_MS
                        cancelPendingFocusHandlers()
                        FocusLockService.grantDialerGrace(this)
                        PermissionHelper.launchEmergencyDialer(this, phoneNumber)
                    },
                    onUnlockConfirmed = {
                        isLockSessionActive = false
                        soundPlayer.stop()
                        if (FocusLockService.isRunning) {
                            FocusLockService.stopEarly(this, returnToApp = true)
                            mainHandler.postDelayed({
                                if (!isFinishing) {
                                    returnToMainApp()
                                    finish()
                                }
                            }, 600L)
                        } else {
                            returnToMainApp()
                            finish()
                        }
                    }
                )
            }

            dualProfileChoiceState?.let { (pkg, profiles) ->
                AlertDialog(
                    onDismissRequest = { dualProfileChoiceState = null },
                    title = {
                        Text(
                            if (settings.language == AppLanguage.BANGLA) "অ্যাপ প্রোফাইল বেছে নিন"
                            else "Choose App Profile"
                        )
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            profiles.forEachIndexed { idx, (userHandle, activityInfo) ->
                                val isPrimary = userHandle == Process.myUserHandle()
                                val profileLabel = if (isPrimary) {
                                    if (settings.language == AppLanguage.BANGLA) "প্রাইমারি (মূল অ্যাপ)" else "Primary"
                                } else {
                                    if (settings.language == AppLanguage.BANGLA) "ডুয়াল / ওয়ার্ক প্রোফাইল" else "Dual / Work Profile"
                                }
                                OutlinedButton(
                                    onClick = {
                                        dualProfileChoiceState = null
                                        launchStudyAppProfile(pkg, userHandle, activityInfo)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("${activityInfo.label} • $profileLabel")
                                }
                            }
                        }
                    },
                    confirmButton = {},
                    dismissButton = {
                        TextButton(onClick = { dualProfileChoiceState = null }) {
                            Text(if (settings.language == AppLanguage.BANGLA) "বাতিল" else "Cancel")
                        }
                    }
                )
            }
        }
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        lastUserInteractionTick++
        restoreScreenBrightness()
    }

    override fun onStart() {
        super.onStart()
        isActivityStarted = true
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (isLockSessionActive || DeviceLockStateStore.readRemainingMs(this) > 0L) {
            suppressTransitionAnimation()
        }
        isActivityStarted = true
        isForegroundVisible = true
        allowExternalSwitchUntilElapsedMs = 0L
        applyImmersiveLockBars()
        scheduleSettledFocusNotification()
    }

    override fun onResume() {
        super.onResume()
        isActivityStarted = true
        isForegroundVisible = true
        allowExternalSwitchUntilElapsedMs = 0L
        lastUserInteractionTick++
        restoreScreenBrightness()
        applyImmersiveLockBars()
        if (isLockSessionActive && !FocusLockService.isRunning) {
            runCatching { FocusLockService.resumeLock(this) }
        }
        if (hasWindowFocus()) {
            scheduleSettledFocusNotification()
        }
    }

    override fun onPause() {
        isForegroundVisible = false
        hasSettledFocus = false
        restoreScreenBrightness()
        cancelPendingFocusHandlers()
        super.onPause()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            mainHandler.removeCallbacks(focusLostCheckRunnable)
            applyImmersiveLockBars()
            scheduleSettledFocusNotification()
        } else {
            hasSettledFocus = false
            cancelPendingFocusHandlers()
            if (isLockSessionActive && !isInternalDialogOpen && !isExternalSwitchAllowed() && !isFinishing) {
                mainHandler.postDelayed(focusLostCheckRunnable, 250L)
            }
        }
    }

    override fun onMultiWindowModeChanged(isInMultiWindowMode: Boolean, newConfig: Configuration) {
        super.onMultiWindowModeChanged(isInMultiWindowMode, newConfig)
        if (isInMultiWindowMode && isLockSessionActive && !isFinishing) {
            reassertFullScreenOverlay()
        }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        if (isInPictureInPictureMode && isLockSessionActive && !isFinishing) {
            reassertFullScreenOverlay()
        }
    }

    private fun reassertFullScreenOverlay() {
        val intent = Intent(this, LockOverlayActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
        }
        val balOptions = buildBalActivityOptionsBundle()
        runCatching {
            if (balOptions != null) {
                startActivity(intent, balOptions)
            } else {
                startActivity(intent)
            }
        }
        FocusLockService.reassertLock(this, showWindowShield = true)
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        hasSettledFocus = false
        cancelPendingFocusHandlers()
        reassertIfLeavingInteractively(showWindowShield = true)
    }

    override fun onStop() {
        isActivityStarted = false
        isForegroundVisible = false
        hasSettledFocus = false
        restoreScreenBrightness()
        super.onStop()
        cancelPendingFocusHandlers()
        if (!isExternalSwitchAllowed()) {
            reassertIfLeavingInteractively(showWindowShield = true)
        }
    }

    private fun resolveStudyAppProfiles(pkg: String): List<Pair<UserHandle, LauncherActivityInfo>> {
        val launcherApps = getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps ?: return emptyList()
        val result = mutableListOf<Pair<UserHandle, LauncherActivityInfo>>()
        runCatching {
           val profiles = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
    launcherApps.profiles
} else {
    listOf(android.os.Process.myUserHandle())
}
profiles.forEach { userHandle ->
                val list = launcherApps.getActivityList(pkg, userHandle)
                val first = list.firstOrNull()
                if (first != null) {
                    result.add(userHandle to first)
                }
            }
        }
        return result
    }

    private fun suppressTransitionAnimation() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(Activity.OVERRIDE_TRANSITION_OPEN, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }

    private fun buildBalActivityOptionsBundle(): Bundle? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return null
        return ActivityOptions.makeBasic().apply {
            setPendingIntentBackgroundActivityStartMode(
                ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
            )
            setShareIdentityEnabled(false)
        }.toBundle()
    }

    private fun dimScreenForSleep() {
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val lp = window.attributes
        if (lp.screenBrightness != 0.01f) {
            lp.screenBrightness = 0.01f
            window.attributes = lp
        }
    }

    private fun restoreScreenBrightness() {
        if (!keepScreenOnActive) {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        val lp = window.attributes
        if (lp.screenBrightness != WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE) {
            lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            window.attributes = lp
        }
    }

    private fun launchStudyAppProfile(
        pkg: String,
        userHandle: UserHandle,
        activityInfo: LauncherActivityInfo
    ) {
        allowExternalSwitchUntilElapsedMs = SystemClock.elapsedRealtime() + EXTERNAL_SWITCH_GRACE_MS
        cancelPendingFocusHandlers()
        FocusLockService.grantAllowedAppLaunchGrace(this, pkg)
        val balOptions = buildBalActivityOptionsBundle()

        if (userHandle == Process.myUserHandle()) {
            val directIntent = (resolveStudyAppLaunchIntent(pkg) ?: Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                component = activityInfo.componentName
            }).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            }
            val directOk = runCatching {
                if (balOptions != null) {
                    startActivity(directIntent, balOptions)
                } else {
                    startActivity(directIntent)
                }
            }.isSuccess
            if (directOk) return

            val launcherApps = getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
            val launcherOk = runCatching {
                if (launcherApps != null) {
                    launcherApps.startMainActivity(activityInfo.componentName, userHandle, null, balOptions)
                    true
                } else {
                    false
                }
            }.getOrDefault(false)
            if (launcherOk) return

            val explicitFallback = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                component = activityInfo.componentName
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            }
            runCatching {
                if (balOptions != null) {
                    startActivity(explicitFallback, balOptions)
                } else {
                    startActivity(explicitFallback)
                }
            }
            return
        }

        val launcherApps = getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
        val launched = runCatching {
            if (launcherApps != null) {
                launcherApps.startMainActivity(activityInfo.componentName, userHandle, null, balOptions)
                true
            } else {
                false
            }
        }.getOrDefault(false)
        if (!launched) {
            resolveStudyAppLaunchIntent(pkg)?.let { fallback ->
                fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                runCatching {
                    if (balOptions != null) {
                        startActivity(fallback, balOptions)
                    } else {
                        startActivity(fallback)
                    }
                }
            }
        }
    }

    private fun resolveStudyAppLaunchIntent(pkg: String): Intent? {
        packageManager.getLaunchIntentForPackage(pkg)?.let { return it }
        val mainIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            setPackage(pkg)
        }
        val primaryMatches = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                mainIntent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)
        }
        val resolved = (primaryMatches.firstOrNull() ?: run {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.queryIntentActivities(
                    mainIntent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DISABLED_COMPONENTS.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.queryIntentActivities(mainIntent, PackageManager.MATCH_DISABLED_COMPONENTS)
            }.firstOrNull()
        })?.activityInfo ?: return null
        return Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = ComponentName(resolved.packageName, resolved.name)
        }
    }

    private fun isExternalSwitchAllowed(): Boolean =
        SystemClock.elapsedRealtime() < allowExternalSwitchUntilElapsedMs

    private fun scheduleSettledFocusNotification() {
        mainHandler.removeCallbacks(settledFocusNotifyRunnable)
        mainHandler.postDelayed(settledFocusNotifyRunnable, FOCUS_SETTLE_HIDE_MS)
    }

    private fun cancelPendingFocusHandlers() {
        mainHandler.removeCallbacks(settledFocusNotifyRunnable)
        mainHandler.removeCallbacks(focusLostCheckRunnable)
    }

    private fun returnToMainApp() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
        }
        runCatching { startActivity(intent) }
    }

    private fun syncCallBarsIfNeeded(force: Boolean) {
        val callActive = isCallAudioActive()
        if (force || callActive != lastAppliedCallUiActive) {
            applyImmersiveLockBars()
        }
    }

    private fun applyImmersiveLockBars() {
        val callActive = isCallAudioActive()
        lastAppliedCallUiActive = callActive
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        if (callActive) {
            // Temporarily un-hide status bar so compact incoming-call heads-up banners
            // (Xiaomi / HyperOS / Infinity-X / AOSP) render visibly and accept taps.
            window.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
            controller.show(WindowInsetsCompat.Type.statusBars())
        } else {
            window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                window.attributes = window.attributes.apply {
                    layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    private fun isCallAudioActive(): Boolean {
        if (isLockdownSession) return false
        val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        return audio.mode == AudioManager.MODE_RINGTONE ||
            audio.mode == AudioManager.MODE_IN_CALL ||
            audio.mode == AudioManager.MODE_IN_COMMUNICATION
    }

    private fun reassertIfLeavingInteractively(showWindowShield: Boolean) {
        if (
            !isLockSessionActive ||
            isInternalDialogOpen ||
            isExternalSwitchAllowed() ||
            isCallAudioActive() ||
            isFinishing
        ) return
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        if (pm.isInteractive) {
            FocusLockService.reassertLock(this, showWindowShield = showWindowShield)
        }
    }

    override fun onDestroy() {
        isActivityStarted = false
        isForegroundVisible = false
        hasSettledFocus = false
        keepScreenOnActive = false
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        restoreScreenBrightness()
        cancelPendingFocusHandlers()
        soundPlayer.stop()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            audioModeListener?.let { listener ->
                val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
                runCatching { audio.removeOnModeChangedListener(listener) }
            }
            audioModeListener = null
        }
        runCatching { unregisterReceiver(lockEndedReceiver) }
        super.onDestroy()
    }

    companion object {
        @Volatile
        var isActivityStarted: Boolean = false
            private set

        @Volatile
        var isForegroundVisible: Boolean = false
            private set

        @Volatile
        var hasSettledFocus: Boolean = false
            private set

        private const val EXTERNAL_SWITCH_GRACE_MS = 15_000L
        private const val FOCUS_SETTLE_HIDE_MS = 320L
    }
}

@Composable
private fun LockScreenContent(
    activeLock: ActiveLockState,
    whitelistedPackages: Set<String>,
    hasCustomWallpaper: Boolean,
    wallpaperDimAlpha: Float,
    customPinnedQuote: String,
    showLockScreenTodos: Boolean,
    lockScreenTimeoutSeconds: Int,
    lockScreenPreset: LockScreenPreset,
    examTitle: String,
    examEpochDay: Long,
    dailyGoalMinutes: Int,
    lastUserInteractionTick: Long,
    isBangla: Boolean,
    soundPlayer: AmbientSoundPlayer,
    onDialogStateChanged: (Boolean) -> Unit,
    onScreenTimeoutExpired: () -> Unit,
    onTick: () -> Unit,
    onLaunchStudyApp: (String) -> Unit,
    onEmergencyCall: (String?) -> Unit,
    onUnlockConfirmed: () -> Unit
) {
    // Intercept hardware back gesture so user stays locked in
    BackHandler(enabled = true) { }

    val scope = rememberCoroutineScope()
    val lockContext = LocalContext.current
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var activeSoundType by remember { mutableStateOf(soundPlayer.currentType) }
    var showSoundSheet by remember { mutableStateOf(false) }
    var showNotesSheet by remember { mutableStateOf(false) }
    var notesList by remember { mutableStateOf(DeviceLockStateStore.getNotes(lockContext)) }
    var showEmergencyDialog by remember { mutableStateOf(false) }
    var showExitChallenge by remember { mutableStateOf(false) }
    var lockdownNotice by remember { mutableStateOf(false) }
    var showMistakeUndoDialog by remember { mutableStateOf(false) }
    var quoteIndex by remember { mutableIntStateOf(Random.nextInt(BRUTAL_QUOTES.size)) }
    val pomodoroState = remember(activeLock.sessionId) {
        DeviceLockStateStore.readPomodoroState(lockContext)
    }
    var wallpaperBitmap by remember { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(hasCustomWallpaper, lockScreenPreset) {
        wallpaperBitmap = if (hasCustomWallpaper && lockScreenPreset != LockScreenPreset.AMOLED_MINIMAL) {
            withContext(Dispatchers.IO) {
                val file = File(lockContext.filesDir, "lock_wallpaper.jpg")
                if (file.exists()) {
                    runCatching {
                        android.graphics.BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
                    }.getOrNull()
                } else null
            }
        } else {
            null
        }
    }

    LaunchedEffect(
        showNotesSheet,
        showSoundSheet,
        showEmergencyDialog,
        showExitChallenge,
        lockdownNotice,
        showMistakeUndoDialog
    ) {
        onDialogStateChanged(
            showNotesSheet ||
                showSoundSheet ||
                showEmergencyDialog ||
                showExitChallenge ||
                lockdownNotice ||
                showMistakeUndoDialog
        )
    }

    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            onTick()
            delay(1000L)
        }
    }

    LaunchedEffect(
        lockScreenTimeoutSeconds,
        lastUserInteractionTick,
        showSoundSheet,
        showNotesSheet,
        showEmergencyDialog,
        showExitChallenge,
        lockdownNotice,
        showMistakeUndoDialog
    ) {
        val anyDialogOpen = showSoundSheet || showNotesSheet || showEmergencyDialog ||
            showExitChallenge || lockdownNotice || showMistakeUndoDialog
        if (lockScreenTimeoutSeconds > 0 && !anyDialogOpen) {
            delay(lockScreenTimeoutSeconds * 1000L)
            onScreenTimeoutExpired()
        }
    }

    // Automatically rotate random motivational quotes every 10 seconds
    LaunchedEffect(Unit) {
        while (true) {
            delay(10_000L)
            if (BRUTAL_QUOTES.size > 1) {
                var next = Random.nextInt(BRUTAL_QUOTES.size)
                if (next == quoteIndex) next = (quoteIndex + 1) % BRUTAL_QUOTES.size
                quoteIndex = next
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { soundPlayer.stop() }
    }

    val unlockTimeText = remember(activeLock.endAtMs, activeLock.startedAtMs) {
        if (activeLock.endAtMs <= 0L) "--:--"
        else {
            val isMultiDay = (activeLock.endAtMs - System.currentTimeMillis()) >= 24L * 3600L * 1000L
            val pattern = if (isMultiDay) "MMM d, hh:mm a" else "hh:mm a"
            DateTimeFormatter.ofPattern(pattern)
                .withZone(ZoneId.systemDefault())
                .format(Instant.ofEpochMilli(activeLock.endAtMs))
        }
    }

    val currentQuote = BRUTAL_QUOTES[quoteIndex.mod(BRUTAL_QUOTES.size)]
    val displayedQuote = remember(customPinnedQuote, isBangla, currentQuote) {
        when {
            customPinnedQuote.isNotBlank() -> customPinnedQuote
            isBangla -> currentQuote.bn
            else -> currentQuote.en
        }
    }

    val daysLeft = remember(examEpochDay) {
        ChronoUnit.DAYS.between(
            LocalDate.now(),
            LocalDate.ofEpochDay(examEpochDay)
        ).coerceAtLeast(0L)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (lockScreenPreset == LockScreenPreset.AMOLED_MINIMAL) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            )
        } else {
            val customBmp = wallpaperBitmap
            if (customBmp != null) {
                Image(
                    bitmap = customBmp,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = wallpaperDimAlpha.coerceIn(0.25f, 0.85f)))
                )
            } else if (lockScreenPreset == LockScreenPreset.AMBIENT_CLASSIC) {
                // Animated Aurora + Snow + Colorful Falling Leaves
                AuroraSnowAndLeavesBackground()
            } else if (lockScreenPreset == LockScreenPreset.ASPIRANT_MOTIVATION) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF060E12), Color(0xFF0B2228), Color(0xFF060E12))
                            )
                        )
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF070B10), Color(0xFF0F1824), Color(0xFF070B10))
                            )
                        )
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 22.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            val uncheckedItems = remember(notesList) {
                notesList.mapIndexedNotNull { idx, item -> if (!item.isDone) idx to item else null }
            }

            // Shared Top Header visible identically across ALL 4 presets
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Spacer(Modifier.height(8.dp))

                SharedLockTimeDatePill(
                    nowMsProvider = { nowMs },
                    isAmoledMinimal = lockScreenPreset == LockScreenPreset.AMOLED_MINIMAL
                )

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (lockScreenPreset == LockScreenPreset.AMOLED_MINIMAL) {
                                Brush.horizontalGradient(listOf(Color(0x22FFFFFF), Color(0x18FFFFFF)))
                            } else {
                                Brush.horizontalGradient(listOf(Color(0xAA0F766E), Color(0xAA4338CA)))
                            }
                        )
                        .padding(horizontal = 16.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = Color(0xFF99F6E4),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = if (isBangla) activeLock.subjectNameBn else activeLock.subjectNameEn,
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (DeviceLockStateStore.isScheduledSlotLock(lockContext)) {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0x33FFFFFF)
                        ) {
                            Text(
                                text = bi(isBangla, "Scheduled", "শিডিউলড"),
                                color = Color(0xFF99F6E4),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                if (examTitle.isNotBlank() || examEpochDay > 0L) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0x1A2DD4BF),
                        border = BorderStroke(1.dp, Color(0x382DD4BF))
                    ) {
                        Text(
                            text = bi(
                                isBangla,
                                "${examTitle.ifBlank { "Target Exam" }} • ${daysLeft}d left",
                                "${examTitle.ifBlank { "লক্ষ্য পরীক্ষা" }} • $daysLeft দিন বাকি"
                            ),
                            color = Color(0xFFCCFBF1),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            when (lockScreenPreset) {
                LockScreenPreset.AMOLED_MINIMAL -> {
                    AmoledMinimalCenter(
                        startedAtMs = activeLock.startedAtMs,
                        endAtMs = activeLock.endAtMs,
                        nowMsProvider = { nowMs },
                        unlockTimeText = unlockTimeText,
                        displayedQuote = displayedQuote,
                        isBangla = isBangla
                    )
                }

                LockScreenPreset.ASPIRANT_MOTIVATION -> {
                    AspirantMotivationCenter(
                        startedAtMs = activeLock.startedAtMs,
                        endAtMs = activeLock.endAtMs,
                        nowMsProvider = { nowMs },
                        unlockTimeText = unlockTimeText,
                        displayedQuote = displayedQuote,
                        dailyGoalMinutes = dailyGoalMinutes,
                        isBangla = isBangla
                    )
                    if (showLockScreenTodos && uncheckedItems.isNotEmpty()) {
                        LockScreenTodoCard(
                            uncheckedItems = uncheckedItems,
                            headerTitle = bi(isBangla, "STUDY MISSION", "স্টাডি মিশন"),
                            isBangla = isBangla,
                            onOpenSheet = {
                                notesList = DeviceLockStateStore.getNotes(lockContext)
                                showNotesSheet = true
                            },
                            onToggleItem = { origIdx ->
                                notesList = DeviceLockStateStore.toggleNote(lockContext, origIdx)
                            }
                        )
                    }
                }

                LockScreenPreset.POMODORO_CYCLE -> {
                    PomodoroCycleCenter(
                        startedAtMs = activeLock.startedAtMs,
                        endAtMs = activeLock.endAtMs,
                        nowMsProvider = { nowMs },
                        unlockTimeText = unlockTimeText,
                        displayedQuote = displayedQuote,
                        pomodoroState = pomodoroState,
                        subjectLabel = if (isBangla) activeLock.subjectNameBn else activeLock.subjectNameEn,
                        isBangla = isBangla
                    )
                }

                LockScreenPreset.AMBIENT_CLASSIC -> {
                    if (pomodoroState.isPomodoroActive && pomodoroState.phase == PomodoroPhase.WORK) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0x332DD4BF),
                            border = BorderStroke(1.dp, Color(0x662DD4BF))
                        ) {
                            Text(
                                text = bi(
                                    isBangla,
                                    "Pomodoro • Round ${pomodoroState.currentRound}/${pomodoroState.totalRounds}",
                                    "পোমোডোরো • রাউন্ড ${pomodoroState.currentRound}/${pomodoroState.totalRounds}"
                                ),
                                color = Color(0xFF99F6E4),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0x22FFFFFF),
                        border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(enabled = customPinnedQuote.isBlank()) {
                                if (BRUTAL_QUOTES.size > 1) {
                                    var next = Random.nextInt(BRUTAL_QUOTES.size)
                                    if (next == quoteIndex) next = (quoteIndex + 1) % BRUTAL_QUOTES.size
                                    quoteIndex = next
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = Color(0xFFFBBF24),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            AnimatedContent(
                                targetState = displayedQuote,
                                transitionSpec = {
                                    (fadeIn() + slideInVertically { it / 3 }) togetherWith
                                        (fadeOut() + slideOutVertically { -it / 3 })
                                },
                                label = "lock_quote"
                            ) { quoteText ->
                                Text(
                                    text = quoteText,
                                    color = Color(0xFFF1F5F9),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontStyle = FontStyle.Italic
                                )
                            }
                        }
                    }

                    AmbientClassicTimerSlot(
                        startedAtMs = activeLock.startedAtMs,
                        endAtMs = activeLock.endAtMs,
                        nowMsProvider = { nowMs },
                        unlockTimeText = unlockTimeText,
                        isBangla = isBangla
                    )

                    if (activeSoundType != AmbientSoundType.OFF) {
                        val soundTag = if (isBangla) {
                            "${activeSoundType.labelBn} • অফলাইন"
                        } else {
                            "${activeSoundType.labelEn} • Offline"
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0x2410B981),
                            border = BorderStroke(1.dp, Color(0x4410B981))
                        ) {
                            Text(
                                text = soundTag,
                                color = Color(0xFF99F6E4),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (showLockScreenTodos && uncheckedItems.isNotEmpty()) {
                        LockScreenTodoCard(
                            uncheckedItems = uncheckedItems,
                            headerTitle = bi(isBangla, "Notes & To-Do", "নোট ও টু-ডু"),
                            isBangla = isBangla,
                            onOpenSheet = {
                                notesList = DeviceLockStateStore.getNotes(lockContext)
                                showNotesSheet = true
                            },
                            onToggleItem = { origIdx ->
                                notesList = DeviceLockStateStore.toggleNote(lockContext, origIdx)
                            }
                        )
                    }
                }
            }

            // Bottom Allowed Study Apps + Glassmorphic Dock + Exit Option
            val isLockdown = activeLock.strictness == StrictnessLevel.LOCKDOWN
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isLockdown) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0x28FB7185),
                        border = BorderStroke(1.dp, Color(0x44FB7185))
                    ) {
                        Text(
                            text = bi(
                                isBangla,
                                "Lockdown Mode • Calls & Study Apps Restricted",
                                "লকডাউন মোড • কল ও পড়ার অ্যাপ বন্ধ"
                            ),
                            color = Color(0xFFFFE4E6),
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                } else if (whitelistedPackages.isNotEmpty()) {
                    val context = LocalContext.current
                    val allowedApps = remember(whitelistedPackages) {
                        whitelistedPackages.mapNotNull { pkg ->
                            runCatching {
                                val info = context.packageManager.getApplicationInfo(pkg, 0)
                                val label = context.packageManager.getApplicationLabel(info).toString()
                                pkg to label
                            }.getOrNull()
                        }.sortedBy { it.second.lowercase() }
                    }

                    if (allowedApps.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp)
                        ) {
                            items(allowedApps, key = { it.first }) { (pkg, label) ->
                                val iconBitmap = remember(pkg) {
                                    runCatching {
                                        context.packageManager.getApplicationIcon(pkg)
                                            .toBitmap(56, 56)
                                            .asImageBitmap()
                                    }.getOrNull()
                                }
                                Surface(
                                    onClick = { onLaunchStudyApp(pkg) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0x28FFFFFF),
                                    border = BorderStroke(1.dp, Color(0x36FFFFFF))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (iconBitmap != null) {
                                            Image(
                                                bitmap = iconBitmap,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                        }
                                        Text(
                                            text = label,
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0x20FFFFFF),
                    border = BorderStroke(1.dp, Color(0x2EFFFFFF)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val doneCount = notesList.count { it.isDone }
                        val notesLabel = if (notesList.isEmpty()) {
                            bi(isBangla, "Notes", "নোট")
                        } else {
                            bi(isBangla, "Notes ($doneCount/${notesList.size})", "নোট ($doneCount/${notesList.size})")
                        }
                        FilledTonalButton(
                            onClick = {
                                notesList = DeviceLockStateStore.getNotes(lockContext)
                                showNotesSheet = true
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = Color(0x3338BDF8),
                                contentColor = Color(0xFFE0F2FE)
                            )
                        ) {
                            Icon(Icons.Rounded.Checklist, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = notesLabel,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        val soundActive = activeSoundType != AmbientSoundType.OFF
                        FilledTonalButton(
                            onClick = { showSoundSheet = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = if (soundActive) Color(0x6610B981) else Color(0x33A78BFA),
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (isBangla) activeSoundType.labelBn else activeSoundType.labelEn,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                LockScreenExitPromptButton(
                    startedAtMs = activeLock.startedAtMs,
                    strictness = activeLock.strictness,
                    nowMsProvider = { nowMs },
                    isBangla = isBangla,
                    onClickMistakeUndo = { showMistakeUndoDialog = true },
                    onClickLockdownNotice = { lockdownNotice = true },
                    onClickExitChallenge = { showExitChallenge = true }
                )
            }
        }
    }

    if (showNotesSheet) {
        NotesBottomSheet(
            notes = notesList,
            isBangla = isBangla,
            onAddNote = { text -> notesList = DeviceLockStateStore.addNote(lockContext, text) },
            onToggleNote = { idx -> notesList = DeviceLockStateStore.toggleNote(lockContext, idx) },
            onDeleteNote = { idx -> notesList = DeviceLockStateStore.deleteNote(lockContext, idx) },
            onClearCompleted = { notesList = DeviceLockStateStore.clearCompletedNotes(lockContext) },
            onDismiss = { showNotesSheet = false }
        )
    }

    if (showSoundSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSoundSheet = false },
            containerColor = Color(0xFF0A0F1A),
            contentColor = Color(0xFFF1F5F9)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = bi(isBangla, "Ambient Study Sound", "পড়ার অ্যাম্বিয়েন্ট সাউন্ড"),
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                AmbientSoundType.entries.forEach { soundType ->
                    val selected = activeSoundType == soundType
                    val title = if (soundType == AmbientSoundType.OFF) {
                        bi(isBangla, "Off", "বন্ধ")
                    } else {
                        if (isBangla) soundType.labelBn else soundType.labelEn
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) Color(0x332DD4BF) else Color(0x14FFFFFF))
                            .clickable {
                                activeSoundType = soundPlayer.select(scope, soundType)
                                showSoundSheet = false
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF2DD4BF),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (showEmergencyDialog) {
        EmergencyCallDialog(
            isBangla = isBangla,
            onDial = { number ->
                showEmergencyDialog = false
                onEmergencyCall(number)
            },
            onDismiss = { showEmergencyDialog = false }
        )
    }

    if (showMistakeUndoDialog) {
        AlertDialog(
            onDismissRequest = { showMistakeUndoDialog = false },
            title = { Text(bi(isBangla, "Started by Mistake?", "ভুলে শুরু করেছেন?")) },
            text = {
                Text(
                    bi(
                        isBangla,
                        "You are within the 30-second grace window. Cancel this lock session immediately?",
                        "আপনি ৩০ সেকেন্ডের গ্রেস সময়ের মধ্যে আছেন। এখনই লক বাতিল করবেন?"
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showMistakeUndoDialog = false
                        onUnlockConfirmed()
                    }
                ) {
                    Text(bi(isBangla, "Cancel Lock", "লক বাতিল"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showMistakeUndoDialog = false }) {
                    Text(bi(isBangla, "Keep Studying", "পড়া চালিয়ে যাই"))
                }
            }
        )
    }

    if (lockdownNotice) {
        val isPureLockdown = activeLock.strictness == StrictnessLevel.LOCKDOWN
        AlertDialog(
            onDismissRequest = { lockdownNotice = false },
            title = {
                Text(
                    if (isPureLockdown) {
                        bi(isBangla, "Lockdown Active", "লকডাউন চালু আছে")
                    } else {
                        bi(isBangla, "Strict Mode Active", "কঠোর মোড চালু আছে")
                    }
                )
            },
            text = {
                Text(
                    if (isPureLockdown) {
                        bi(
                            isBangla,
                            "Lockdown mode cannot be cancelled early (max 12h). Emergency calls and study apps are disabled until the timer ends.",
                            "লকডাউন মোড সময় শেষের আগে বন্ধ করা যাবে না (সর্বোচ্চ ১২ ঘণ্টা)। কল ও অনুমোদিত অ্যাপও বন্ধ থাকবে।"
                        )
                    } else {
                        bi(
                            isBangla,
                            "Strict mode cannot be unlocked early until the timer ends. Emergency calls and your Allowed Study Apps remain accessible.",
                            "কঠোর মোড সময় শেষ হওয়ার আগে আনলক করা যাবে না। তবে জরুরি কল ও অনুমোদিত পড়ার অ্যাপ ব্যবহার করতে পারবেন।"
                        )
                    }
                )
            },
            confirmButton = {
                Button(onClick = { lockdownNotice = false }) { Text("OK") }
            }
        )
    }

    if (showExitChallenge) {
        val (_, exitClockText) = formatLiveCountdown((activeLock.endAtMs - nowMs).coerceAtLeast(0L))
        StandardExitChallengeDialog(
            remainingClockText = exitClockText,
            isBangla = isBangla,
            onUnlocked = {
                showExitChallenge = false
                onUnlockConfirmed()
            },
            onDismiss = { showExitChallenge = false }
        )
    }
}

@Composable
private fun StandardExitChallengeDialog(
    remainingClockText: String,
    isBangla: Boolean,
    onUnlocked: () -> Unit,
    onDismiss: () -> Unit
) {
    // STANDARD mode: Multi-step reflection (Motivational check -> 3-minute cooldown -> Focus pledge)
    var step by remember { mutableIntStateOf(1) }
    val quote = remember { BRUTAL_QUOTES[Random.nextInt(BRUTAL_QUOTES.size)] }

    when (step) {
        1 -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = {
                    Text(bi(isBangla, "Step 1/3 • Are You Sure?", "ধাপ ১/৩ • আপনি কি নিশ্চিত?"))
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = "\"${if (isBangla) quote.bn else quote.en}\"",
                                style = MaterialTheme.typography.bodyMedium,
                                fontStyle = FontStyle.Italic,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        Text(
                            text = bi(
                                isBangla,
                                "Time left in this session: $remainingClockText.\nAre you truly sure you want to break your study commitment?",
                                "সেশনে বাকি সময়: $remainingClockText।\nআপনি কি সত্যিই পড়া মাঝপথে থামাতে চান?"
                            ),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { step = 2 }) {
                        Text(bi(isBangla, "Yes, Continue", "হ্যাঁ, এগিয়ে যান"))
                    }
                },
                dismissButton = {
                    Button(onClick = onDismiss) {
                        Text(bi(isBangla, "Keep Studying", "পড়া চালিয়ে যাই"))
                    }
                }
            )
        }

        2 -> {
            val totalCooldownSec = 180
            var secondsLeft by remember { mutableIntStateOf(totalCooldownSec) }
            var quoteIdx by remember { mutableIntStateOf(Random.nextInt(BRUTAL_QUOTES.size)) }
            LaunchedEffect(Unit) {
                while (secondsLeft > 0) {
                    delay(1000L)
                    secondsLeft--
                    if (secondsLeft % 15 == 0 && BRUTAL_QUOTES.size > 1) {
                        quoteIdx = (quoteIdx + 1) % BRUTAL_QUOTES.size
                    }
                }
            }
            val activeQuote = BRUTAL_QUOTES[quoteIdx]
            val waitMins = secondsLeft / 60
            val waitSecs = secondsLeft % 60
            val waitClock = String.format(Locale.US, "%02d:%02d", waitMins, waitSecs)

            AlertDialog(
                onDismissRequest = onDismiss,
                title = {
                    Text(bi(isBangla, "Step 2/3 • Wait 3 Minutes", "ধাপ ২/৩ • ৩ মিনিট অপেক্ষা"))
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = bi(
                                isBangla,
                                "Please wait $waitClock. Closing this dialog resets the timer.",
                                "দয়া করে $waitClock অপেক্ষা করুন। এটি বন্ধ করলে সময় পুনরায় শুরু হবে।"
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        LinearProgressIndicator(
                            progress = { (totalCooldownSec - secondsLeft) / totalCooldownSec.toFloat() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = "\"${if (isBangla) activeQuote.bn else activeQuote.en}\"",
                                style = MaterialTheme.typography.bodyMedium,
                                fontStyle = FontStyle.Italic,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(enabled = secondsLeft == 0, onClick = { step = 3 }) {
                        Text(
                            if (secondsLeft == 0) bi(isBangla, "Next Step", "পরের ধাপ")
                            else waitClock
                        )
                    }
                },
                dismissButton = {
                    Button(onClick = onDismiss) {
                        Text(bi(isBangla, "Back to Study", "পড়ায় ফিরি"))
                    }
                }
            )
        }

        else -> {
            var pledgeInput by remember { mutableStateOf("") }
            val expectedPhrase = "QUIT STUDY"
            val matchesPhrase = pledgeInput.trim().equals(expectedPhrase, ignoreCase = true)

            AlertDialog(
                onDismissRequest = onDismiss,
                title = {
                    Text(bi(isBangla, "Step 3/3 • Final Verification", "ধাপ ৩/৩ • চূড়ান্ত যাচাই"))
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = bi(
                                isBangla,
                                "Type \"$expectedPhrase\" below to unlock early:",
                                "আগে আনলক করতে নিচে \"$expectedPhrase\" লিখুন:"
                            ),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        OutlinedTextField(
                            value = pledgeInput,
                            onValueChange = { pledgeInput = it },
                            placeholder = { Text(expectedPhrase) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(enabled = matchesPhrase, onClick = onUnlocked) {
                        Text(bi(isBangla, "Unlock Now", "আনলক করুন"))
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text(bi(isBangla, "Keep Studying", "পড়া চালিয়ে যাই"))
                    }
                }
            )
        }
    }
}

@Composable
private fun EmergencyCallDialog(
    isBangla: Boolean,
    onDial: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    var number by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(bi(isBangla, "Emergency Call", "জরুরি কল")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = bi(
                        isBangla,
                        "Dialer closes automatically after 20s unless a call is active.",
                        "কল চালু না হলে ২০ সেকেন্ড পর ডায়ালার স্বয়ংক্রিয়ভাবে বন্ধ হয়ে যাবে।"
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onDial("999") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("999")
                    }
                    OutlinedButton(
                        onClick = { onDial("112") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("112")
                    }
                }
                OutlinedTextField(
                    value = number,
                    onValueChange = { v -> number = v.filter { it.isDigit() || it == '+' || it == '*' || it == '#' } },
                    label = { Text(bi(isBangla, "Phone Number", "ফোন নম্বর")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = number.isNotBlank(),
                onClick = { onDial(number) }
            ) {
                Text(bi(isBangla, "Open Dialer", "ডায়াল করুন"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(bi(isBangla, "Cancel", "বাতিল"))
            }
        }
    )
}

@Composable
private fun LockScreenTodoCard(
    uncheckedItems: List<Pair<Int, com.iamfocused.app.data.local.prefs.StudyNoteItem>>,
    headerTitle: String,
    isBangla: Boolean,
    onOpenSheet: () -> Unit,
    onToggleItem: (Int) -> Unit
) {
    val visibleTodos = uncheckedItems.take(3)
    val extraCount = uncheckedItems.size - visibleTodos.size
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.Black.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, Color(0x28FFFFFF)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = headerTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF5EEAD4),
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable(onClick = onOpenSheet)
                )
                if (extraCount > 0) {
                    Text(
                        text = bi(isBangla, "+$extraCount more", "+${extraCount}টি আরও"),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFCBD5E1),
                        modifier = Modifier.clickable(onClick = onOpenSheet)
                    )
                }
            }
            visibleTodos.forEach { (origIdx, item) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onToggleItem(origIdx) }
                        .padding(vertical = 3.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = Color(0xFF5EEAD4),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = item.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

private fun formatLiveCountdown(remainingMs: Long): Pair<Long, String> {
    val totalSec = remainingMs / 1000L
    val hrs = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    val text = String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
    return hrs to text
}

@Composable
private fun SharedLockTimeDatePill(
    nowMsProvider: () -> Long,
    isAmoledMinimal: Boolean
) {
    val nowMs = nowMsProvider()
    val currentTimeFormatter = remember { DateTimeFormatter.ofPattern("hh:mm a") }
    val currentDateFormatter = remember { DateTimeFormatter.ofPattern("EEE, dd MMM yyyy") }
    val currentInstant = Instant.ofEpochMilli(nowMs).atZone(ZoneId.systemDefault())
    val currentTimeText = currentInstant.format(currentTimeFormatter)
    val currentDateText = currentInstant.format(currentDateFormatter)

    Surface(
        shape = RoundedCornerShape(50),
        color = if (isAmoledMinimal) Color(0x14FFFFFF) else Color(0x1EFFFFFF),
        border = BorderStroke(1.dp, Color(0x2EFFFFFF))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = currentTimeText,
                color = Color.White,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = "•",
                color = Color(0xFF5EEAD4)
            )
            Text(
                text = currentDateText,
                color = Color(0xFFCBD5E1),
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LockScreenExitPromptButton(
    startedAtMs: Long,
    strictness: StrictnessLevel,
    nowMsProvider: () -> Long,
    isBangla: Boolean,
    onClickMistakeUndo: () -> Unit,
    onClickLockdownNotice: () -> Unit,
    onClickExitChallenge: () -> Unit
) {
    val nowMs = nowMsProvider()
    val elapsedSec = ((nowMs - startedAtMs) / 1000L).coerceAtLeast(0L)
    val inGrace = startedAtMs > 0L && elapsedSec < 30L
    TextButton(
        onClick = {
            val elapsedSinceStart = System.currentTimeMillis() - startedAtMs
            when {
                startedAtMs > 0L && elapsedSinceStart < 30_000L -> onClickMistakeUndo()
                strictness == StrictnessLevel.LOCKDOWN || strictness == StrictnessLevel.STRICT -> onClickLockdownNotice()
                else -> onClickExitChallenge()
            }
        }
    ) {
        Text(
            text = if (inGrace) {
                bi(
                    isBangla,
                    "Started by mistake? Cancel (${30 - elapsedSec}s)",
                    "ভুলে শুরু? বাতিল করুন (${30 - elapsedSec}সে)"
                )
            } else {
                bi(isBangla, "Need to exit early?", "আগে বের হতে চান?")
            },
            color = if (inGrace) Color(0xFF5EEAD4) else Color(0xFF94A3B8),
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun AmbientClassicTimerSlot(
    startedAtMs: Long,
    endAtMs: Long,
    nowMsProvider: () -> Long,
    unlockTimeText: String,
    isBangla: Boolean
) {
    val totalMs = (endAtMs - startedAtMs).coerceAtLeast(1L)
    val remainingMs = (endAtMs - nowMsProvider()).coerceAtLeast(0L)
    val remainingRatio = (remainingMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
    val (hrs, clockText) = formatLiveCountdown(remainingMs)
    ColorfulCircularTimer(
        clockText = clockText,
        unlockTimeText = unlockTimeText,
        remainingRatio = remainingRatio,
        isLongHours = hrs >= 100,
        isBangla = isBangla
    )
}

@Composable
private fun AmoledMinimalCenter(
    startedAtMs: Long,
    endAtMs: Long,
    nowMsProvider: () -> Long,
    unlockTimeText: String,
    displayedQuote: String,
    isBangla: Boolean
) {
    val remainingMs = (endAtMs - nowMsProvider()).coerceAtLeast(0L)
    val (hrs, clockText) = formatLiveCountdown(remainingMs)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = clockText,
            color = Color.White,
            fontSize = if (hrs >= 100) 46.sp else 54.sp,
            fontWeight = FontWeight.ExtraLight,
            letterSpacing = 1.5.sp
        )
        Text(
            text = bi(isBangla, "Unlocks $unlockTimeText", "আনলক $unlockTimeText"),
            color = Color(0xFF64748B),
            style = MaterialTheme.typography.labelMedium
        )
        Text(
            text = bi(isBangla, "AMOLED Saver • Minimal Power", "AMOLED সেভার • সর্বনিম্ন ব্যাটারি"),
            color = Color(0xFF475569),
            style = MaterialTheme.typography.labelSmall
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = displayedQuote,
            color = Color(0xFF64748B),
            style = MaterialTheme.typography.bodySmall,
            fontStyle = FontStyle.Italic,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
    }
}

@Composable
private fun AspirantMotivationCenter(
    startedAtMs: Long,
    endAtMs: Long,
    nowMsProvider: () -> Long,
    unlockTimeText: String,
    displayedQuote: String,
    dailyGoalMinutes: Int,
    isBangla: Boolean
) {
    val remainingMs = (endAtMs - nowMsProvider()).coerceAtLeast(0L)
    val (hrs, clockText) = formatLiveCountdown(remainingMs)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = clockText,
            color = Color.White,
            fontSize = if (hrs >= 100) 40.sp else 48.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = bi(
                isBangla,
                "Unlocks $unlockTimeText • Goal: ${formatDurationMinutes(dailyGoalMinutes, false)}/day",
                "আনলক $unlockTimeText • লক্ষ্য: ${formatDurationMinutes(dailyGoalMinutes, true)}/দিন"
            ),
            color = Color(0xFF94A3B8),
            style = MaterialTheme.typography.labelMedium
        )
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0x22FFFFFF),
            border = BorderStroke(1.dp, Color(0x33FFFFFF)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = displayedQuote,
                color = Color(0xFFF1F5F9),
                style = MaterialTheme.typography.bodyLarge,
                fontStyle = FontStyle.Italic,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
            )
        }
    }
}

@Composable
private fun PomodoroCycleCenter(
    startedAtMs: Long,
    endAtMs: Long,
    nowMsProvider: () -> Long,
    unlockTimeText: String,
    displayedQuote: String,
    pomodoroState: com.iamfocused.app.domain.model.PomodoroState,
    subjectLabel: String,
    isBangla: Boolean
) {
    val totalMs = (endAtMs - startedAtMs).coerceAtLeast(1L)
    val remainingMs = (endAtMs - nowMsProvider()).coerceAtLeast(0L)
    val remainingRatio = (remainingMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
    val (hrs, clockText) = formatLiveCountdown(remainingMs)
    val isBreak = pomodoroState.isPomodoroActive && pomodoroState.phase == PomodoroPhase.BREAK
    val phaseTitle = when {
        isBreak -> bi(isBangla, "Short Break", "সংক্ষিপ্ত বিরতি")
        pomodoroState.isPomodoroActive -> bi(
            isBangla,
            "Focus Sprint ${pomodoroState.currentRound} / ${pomodoroState.totalRounds}",
            "ফোকাস স্প্রিন্ট ${pomodoroState.currentRound} / ${pomodoroState.totalRounds}"
        )
        else -> subjectLabel
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = if (isBreak) Color(0x3338BDF8) else Color(0x33F59E0B),
            border = BorderStroke(1.dp, if (isBreak) Color(0x6638BDF8) else Color(0x66F59E0B))
        ) {
            Text(
                text = phaseTitle,
                color = Color.White,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(188.dp)
        ) {
            val arcBrush = Brush.sweepGradient(
                if (isBreak) {
                    listOf(Color(0xFF38BDF8), Color(0xFF2DD4BF), Color(0xFF38BDF8))
                } else {
                    listOf(Color(0xFFF59E0B), Color(0xFF2DD4BF), Color(0xFF10B981), Color(0xFFF59E0B))
                }
            )
            androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = 7.dp.toPx(),
                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                )
                drawArc(
                    color = Color(0x28FFFFFF),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = stroke
                )
                drawArc(
                    brush = arcBrush,
                    startAngle = -90f,
                    sweepAngle = 360f * remainingRatio,
                    useCenter = false,
                    style = stroke
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = clockText,
                    color = Color.White,
                    fontSize = if (hrs >= 100) 30.sp else 36.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = unlockTimeText,
                    color = Color(0xFF94A3B8),
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }

        val nextPhaseText = if (pomodoroState.isPomodoroActive && !isBreak) {
            val breakMins = (pomodoroState.breakDurationSec / 60L).coerceAtLeast(1L)
            val remMins = (remainingMs / 60_000L).coerceAtLeast(1L)
            bi(
                isBangla,
                "Next: ${breakMins}m Break in ${remMins}m",
                "পরবর্তী: ${remMins}মি পর ${breakMins}মি বিরতি"
            )
        } else {
            bi(isBangla, "Unlocks $unlockTimeText", "আনলক $unlockTimeText")
        }
        Text(
            text = nextPhaseText,
            color = Color(0xFFFDE68A),
            style = MaterialTheme.typography.labelMedium
        )

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0x18FFFFFF),
            border = BorderStroke(1.dp, Color(0x26FFFFFF)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = displayedQuote,
                color = Color(0xFFE2E8F0),
                style = MaterialTheme.typography.bodySmall,
                fontStyle = FontStyle.Italic,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}

