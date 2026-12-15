package com.iamfocused.app.service

import android.accessibilityservice.AccessibilityService
import android.app.Activity
import android.app.ActivityOptions
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.core.content.ContextCompat
import com.iamfocused.app.data.local.prefs.DeviceLockStateStore
import com.iamfocused.app.ui.lockscreen.LockOverlayActivity
import java.util.Locale

class FocusAntiTamperService : AccessibilityService() {

    private var lastActionElapsedMs: Long = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        val lockState = DeviceLockStateStore.read(this)
        if (lockState.isLocked && lockState.endAtMs > System.currentTimeMillis()) {
            ensureFocusLockServiceRunning(this)
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Fast-exit (< 1 ms) with zero node traversal when no focus lock is active
        val lockState = DeviceLockStateStore.read(this)
        val nowMs = System.currentTimeMillis()
        if (!lockState.isLocked || lockState.endAtMs <= nowMs) {
            return
        }

        if (!FocusLockService.isRunning) {
            ensureFocusLockServiceRunning(this)
        }

        val pkg = event?.packageName?.toString()?.lowercase(Locale.US) ?: return
        val eventText = event.text?.joinToString(" ")?.lowercase(Locale.US).orEmpty()
        val className = event.className?.toString()?.lowercase(Locale.US).orEmpty()

        val root = runCatching { rootInActiveWindow }.getOrNull()
        val collectedText = StringBuilder(eventText)
        if (root != null) {
            try {
                collectNodeSignals(root, collectedText, depth = 0, nodeCounter = intArrayOf(0))
            } finally {
                @Suppress("DEPRECATION")
                runCatching { root.recycle() }
            }
        }

        val combined = collectedText.toString()
        val appPkgLower = packageName.lowercase(Locale.US)
        val referencesOurApp = combined.contains("i am focused") ||
            combined.contains("আই অ্যাম ফোকাসড") ||
            combined.contains(appPkgLower)

        if (pkg == SYSTEMUI_PACKAGE) {
            val isActiveAppsUi = SYSTEMUI_ACTIVE_APPS_KEYWORDS.any { combined.contains(it) }
            val hasStopOrApp = referencesOurApp || combined.contains("stop") || combined.contains("থামান")
            if (isActiveAppsUi && hasStopOrApp) {
                triggerTamperBlock(isSystemUi = true)
            }
            return
        }

        if (SETTINGS_OR_OEM_PACKAGES.contains(pkg)) {
            val isDeviceAdminScreen = className.contains("deviceadmin") && referencesOurApp
            val hasTamperControl = TAMPER_KEYWORDS.any { combined.contains(it) }
            if (isDeviceAdminScreen || (referencesOurApp && hasTamperControl)) {
                triggerTamperBlock(isSystemUi = false)
            }
        }
    }

    override fun onInterrupt() {
        // No-op
    }

    private fun collectNodeSignals(
        node: AccessibilityNodeInfo,
        out: StringBuilder,
        depth: Int,
        nodeCounter: IntArray
    ) {
        if (depth > MAX_TRAVERSAL_DEPTH || nodeCounter[0] >= MAX_TRAVERSAL_NODES) return
        nodeCounter[0]++

        node.text?.let {
            if (it.isNotBlank()) out.append(' ').append(it.toString().lowercase(Locale.US))
        }
        node.contentDescription?.let {
            if (it.isNotBlank()) out.append(' ').append(it.toString().lowercase(Locale.US))
        }
        node.viewIdResourceName?.let {
            if (it.isNotBlank()) out.append(' ').append(it.lowercase(Locale.US))
        }

        val count = node.childCount
        for (i in 0 until count) {
            if (nodeCounter[0] >= MAX_TRAVERSAL_NODES) break
            val child = node.getChild(i) ?: continue
            try {
                collectNodeSignals(child, out, depth + 1, nodeCounter)
            } finally {
                @Suppress("DEPRECATION")
                runCatching { child.recycle() }
            }
        }
    }

    private fun triggerTamperBlock(isSystemUi: Boolean) {
        val elapsed = SystemClock.elapsedRealtime()
        if (elapsed - lastActionElapsedMs < ACTION_COOLDOWN_MS) return
        lastActionElapsedMs = elapsed

        if (isSystemUi) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                performGlobalAction(GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE)
            } else {
                performGlobalAction(GLOBAL_ACTION_BACK)
            }
        } else {
            performGlobalAction(GLOBAL_ACTION_BACK)
            performGlobalAction(GLOBAL_ACTION_HOME)
        }

        reassertLockOverlay()
    }

    private fun reassertLockOverlay() {
        val intent = Intent(this, LockOverlayActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
            )
        }
        val balOptions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ActivityOptions.makeBasic().apply {
                setPendingIntentBackgroundActivityStartMode(
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                )
                setShareIdentityEnabled(false)
            }.toBundle()
        } else {
            null
        }
        runCatching {
            if (balOptions != null) {
                startActivity(intent, balOptions)
            } else {
                startActivity(intent)
            }
        }
    }

    private fun ensureFocusLockServiceRunning(context: Context) {
        val resumeIntent = Intent(context, FocusLockService::class.java).apply {
            action = FocusLockService.ACTION_RESUME_LOCK
        }
        val started = runCatching {
            ContextCompat.startForegroundService(context, resumeIntent)
        }.isSuccess
        if (!started) {
            LockWatchdogScheduler.scheduleNext(context, delayMs = 400L)
        }
    }

    companion object {
        private const val MAX_TRAVERSAL_DEPTH = 4
        private const val MAX_TRAVERSAL_NODES = 60
        private const val ACTION_COOLDOWN_MS = 450L
        private const val SYSTEMUI_PACKAGE = "com.android.systemui"

        private val SETTINGS_OR_OEM_PACKAGES = setOf(
            "com.android.settings",
            "com.miui.securitycenter",
            "com.oplus.safecenter",
            "com.coloros.safecenter",
            "com.samsung.android.lool",
            "com.hihonor.systemmanager",
            "com.huawei.systemmanager"
        )

        private val TAMPER_KEYWORDS = listOf(
            "force stop",
            "uninstall",
            "deactivate",
            "device admin",
            "app info",
            "ফোর্স স্টপ",
            "আনইনস্টল",
            "নিষ্ক্রিয়",
            "নিষ্ক্রিয়"
        )

        private val SYSTEMUI_ACTIVE_APPS_KEYWORDS = listOf(
            "active apps",
            "foreground service",
            "running apps",
            "সক্রিয় অ্যাপ",
            "সক্রিয় অ্যাপ"
        )

        fun isEnabled(context: Context): Boolean {
            val expected = ComponentName(context.applicationContext, FocusAntiTamperService::class.java)
            val enabledServices = runCatching {
                Settings.Secure.getString(
                    context.contentResolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
                )
            }.getOrNull().orEmpty()
            if (enabledServices.isBlank()) return false
            val full = expected.flattenToString()
            val short = expected.flattenToShortString()
            return enabledServices.split(':').any { entry ->
                entry.equals(full, ignoreCase = true) || entry.equals(short, ignoreCase = true)
            }
        }

        fun openAccessibilitySettings(context: Context) {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }

        fun openAppInfoSettings(context: Context) {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }
    }
}
