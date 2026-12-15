package studio.alot.volna.launcher.core

import android.content.Context

/**
 * Gestures on empty home screen space (launcher.json `gestures`).
 * Uses StatusBarManager expansion without requiring AccessibilityService.
 */
object Gestures {
    private val SYSTEM = setOf("notifications", "quick_settings")

    fun runSystem(context: Context, action: String, @Suppress("UNUSED_PARAMETER") appName: String) {
        when (action) {
            "notifications" -> SystemGestureExecutor.expandNotificationShade(context)
            "quick_settings" -> SystemGestureExecutor.expandQuickSettings(context)
        }
    }

    fun isSystem(action: String) = action in SYSTEM
}
