package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Build
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Real Android AccessibilityService enabling Asma AI to:
 * - read visible screen text
 * - tap elements by text or description
 * - type into focused input fields
 * - scroll up/down
 * - take screenshots (API 28+)
 * - lock the device (API 28+)
 */
class AsmaAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: AsmaAccessibilityService? = null
            private set

        val isRunning: Boolean
            get() = instance != null
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    fun readVisibleScreenText(): String {
        val root = rootInActiveWindow ?: return ""
        val sb = StringBuilder()
        collectText(root, sb, 0)
        return sb.toString().trim()
    }

    private fun collectText(node: AccessibilityNodeInfo?, sb: StringBuilder, depth: Int) {
        if (node == null || depth > 18 || sb.length > 1500) return
        val txt = node.text?.toString()?.trim()
        val desc = node.contentDescription?.toString()?.trim()
        if (!txt.isNullOrEmpty()) {
            sb.append(txt).append(" ")
        } else if (!desc.isNullOrEmpty()) {
            sb.append(desc).append(" ")
        }
        for (i in 0 until node.childCount) {
            collectText(node.getChild(i), sb, depth + 1)
        }
    }

    fun tapTextOnScreen(label: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val matches = root.findAccessibilityNodeInfosByText(label)
        val node = matches?.firstOrNull() ?: return false
        var current: AccessibilityNodeInfo? = node
        while (current != null) {
            if (current.isClickable) {
                val bounds = android.graphics.Rect()
                current.getBoundsInScreen(bounds)
                showTapIndicator(bounds.exactCenterX(), bounds.exactCenterY())
                return current.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            }
            current = current.parent
        }
        return false
    }

    private fun showTapIndicator(cx: Float, cy: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !android.provider.Settings.canDrawOverlays(this)) return
        val wm = getSystemService(WINDOW_SERVICE) as? android.view.WindowManager ?: return
        val size = (44 * resources.displayMetrics.density).toInt()
        val dot = android.view.View(this).apply {
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.OVAL
                setColor(android.graphics.Color.argb(110, 255, 126, 182))
                setStroke((2.5f * resources.displayMetrics.density).toInt(), android.graphics.Color.parseColor("#E8C87A"))
            }
        }
        val params = android.view.WindowManager.LayoutParams(
            size,
            size,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) android.view.WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else @Suppress("DEPRECATION") android.view.WindowManager.LayoutParams.TYPE_PHONE,
            android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or android.view.WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            android.graphics.PixelFormat.TRANSLUCENT
        ).apply {
            gravity = android.view.Gravity.TOP or android.view.Gravity.START
            x = (cx - size / 2f).toInt()
            y = (cy - size / 2f).toInt()
        }
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            try {
                wm.addView(dot, params)
                dot.postDelayed({
                    try { wm.removeView(dot) } catch (_: Exception) {}
                }, 650L)
            } catch (_: Exception) {
            }
        }
    }

    fun typeTextIntoFocusedField(text: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val focused = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT) ?: return false
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        return focused.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }

    fun scrollScreen(forward: Boolean): Boolean {
        val metrics = resources.displayMetrics
        val cx = metrics.widthPixels * 0.5f
        val startY = if (forward) metrics.heightPixels * 0.72f else metrics.heightPixels * 0.30f
        val endY = if (forward) metrics.heightPixels * 0.28f else metrics.heightPixels * 0.74f
        val path = Path().apply {
            moveTo(cx, startY)
            lineTo(cx, endY)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 260))
            .build()
        return dispatchGesture(gesture, null, null)
    }

    fun takeScreenShotCompat(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT)
        } else {
            false
        }
    }

    fun lockDeviceCompat(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
        } else {
            false
        }
    }

    fun goBackCompat(): Boolean = performGlobalAction(GLOBAL_ACTION_BACK)

    fun swipeHorizontal(leftToRight: Boolean): Boolean {
        val metrics = resources.displayMetrics
        val cy = metrics.heightPixels * 0.52f
        val startX = if (leftToRight) metrics.widthPixels * 0.18f else metrics.widthPixels * 0.82f
        val endX = if (leftToRight) metrics.widthPixels * 0.82f else metrics.widthPixels * 0.18f
        val path = Path().apply {
            moveTo(startX, cy)
            lineTo(endX, cy)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 260))
            .build()
        return dispatchGesture(gesture, null, null)
    }
}
