package com.iamfocused.app.service

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.os.Build
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.iamfocused.app.util.PermissionHelper

/**
 * Full-screen SYSTEM_ALERT_WINDOW shield displayed when the user leaves
 * LockOverlayActivity (e.g. Home, Recents, notifications->app, or blocked apps).
 * Updates in-place without flickering until LockOverlayActivity regains settled focus.
 */
class LockWindowOverlay(private val context: Context) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var overlayView: LinearLayout? = null
    private var titleView: TextView? = null
    private var timerView: TextView? = null

    fun isShowing(): Boolean = overlayView != null

    fun show(subjectLabel: String, remainingText: String = "", onReturnClick: () -> Unit) {
        if (!PermissionHelper.hasOverlayPermission(context)) return
        if (overlayView != null) {
            titleView?.text = subjectLabel
            if (remainingText.isNotEmpty()) {
                timerView?.text = remainingText
            }
            return
        }

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#FF090D1F"))
            setPadding(64, 64, 64, 64)
            isClickable = true
            isFocusable = true
            setOnClickListener { onReturnClick() }
        }

        val badge = TextView(context).apply {
            text = "FOCUS LOCK ACTIVE"
            setTextColor(Color.parseColor("#5EEAD4"))
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }

        val subjectTv = TextView(context).apply {
            text = subjectLabel
            setTextColor(Color.WHITE)
            textSize = 24f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, 20, 0, 8)
        }

        val timerTv = TextView(context).apply {
            text = remainingText
            setTextColor(Color.parseColor("#E2E8F0"))
            textSize = 32f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 16)
        }

        val hintTv = TextView(context).apply {
            text = "Tap anywhere to return to study lock"
            setTextColor(Color.parseColor("#94A3B8"))
            textSize = 14f
            gravity = Gravity.CENTER
        }

        container.addView(badge)
        container.addView(subjectTv)
        container.addView(timerTv)
        container.addView(hintTv)

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
        }

        runCatching {
            windowManager.addView(container, params)
            overlayView = container
            titleView = subjectTv
            timerView = timerTv
        }
    }

    fun updateTimer(remainingText: String) {
        if (overlayView != null) {
            timerView?.text = remainingText
        }
    }

    fun hide() {
        val view = overlayView ?: return
        runCatching { windowManager.removeViewImmediate(view) }
        overlayView = null
        titleView = null
        timerView = null
    }
}
