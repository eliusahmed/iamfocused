package com.iamfocused.app.service

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.iamfocused.app.util.PermissionHelper

/**
 * Lightweight full-screen SYSTEM_ALERT_WINDOW shield displayed the instant
 * the user leaves LockOverlayActivity (e.g. Home, Recents, or Settings).
 * Blocks touches to launcher/Recents/Settings while LockOverlayActivity re-launches.
 */
class LockWindowOverlay(private val context: Context) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var overlayView: LinearLayout? = null
    private var titleView: TextView? = null
    private var subtitleView: TextView? = null

    fun show(subjectLabel: String, onReturnClick: () -> Unit) {
        if (!PermissionHelper.hasOverlayPermission(context)) return
        if (overlayView != null) {
            titleView?.text = subjectLabel
            return
        }

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#F50B0F0E"))
            setPadding(64, 64, 64, 64)
            isClickable = true
            isFocusable = true
            setOnClickListener { onReturnClick() }
        }

        val badge = TextView(context).apply {
            text = "FOCUS LOCK ACTIVE"
            setTextColor(Color.parseColor("#6BD4B1"))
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
            setPadding(0, 20, 0, 12)
        }

        val hintTv = TextView(context).apply {
            text = "Tap anywhere to return to your study timer"
            setTextColor(Color.parseColor("#A7B5AF"))
            textSize = 14f
            gravity = Gravity.CENTER
        }

        container.addView(badge)
        container.addView(subjectTv)
        container.addView(hintTv)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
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
            subtitleView = hintTv
        }
    }

    fun hide() {
        val view = overlayView ?: return
        runCatching { windowManager.removeViewImmediate(view) }
        overlayView = null
        titleView = null
        subtitleView = null
    }
}

