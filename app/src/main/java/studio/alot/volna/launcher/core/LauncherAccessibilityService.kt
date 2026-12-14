package studio.alot.volna.launcher.core

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import studio.alot.volna.launcher.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class LauncherAccessibilityService : AccessibilityService() {
    override fun onServiceConnected() {
        instance = this
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit

    companion object {
        @Volatile
        var instance: LauncherAccessibilityService? = null

        fun isConnected(): Boolean = instance != null || GestureService.instance != null

        fun ensureEnabledInManifest(context: Context, enabled: Boolean) {
            val component = ComponentName(context, LauncherAccessibilityService::class.java)
            val pm = context.packageManager
            val desired = if (enabled) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            if (pm.getComponentEnabledSetting(component) != desired) {
                pm.setComponentEnabledSetting(component, desired, PackageManager.DONT_KILL_APP)
            }
        }
    }
}

enum class RestrictedAccessTarget {
    NOTIFICATIONS,
    ACCESSIBILITY,
}

object SystemGestureExecutor {

    private val _restrictedGuideTarget = MutableStateFlow<RestrictedAccessTarget?>(null)
    val restrictedGuideTarget: StateFlow<RestrictedAccessTarget?> = _restrictedGuideTarget

    fun showRestrictedSettingsGuide(target: RestrictedAccessTarget) {
        _restrictedGuideTarget.value = target
    }

    fun dismissRestrictedSettingsGuide() {
        _restrictedGuideTarget.value = null
    }

    fun openAppDetailsForRestrictedUnlock(context: Context) {
        HapticsEngine.stage1Snap(context)
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    @SuppressLint("WrongConstant")
    fun expandNotificationShade(context: Context) {
        HapticsEngine.stage1Snap(context)
        val expandedViaStatusBar = runCatching {
            val statusBarService = context.getSystemService("statusbar") ?: return@runCatching false
            val method = runCatching { statusBarService.javaClass.getMethod("expandNotificationsPanel") }.getOrNull()
                ?: Class.forName("android.app.StatusBarManager").getMethod("expandNotificationsPanel")
            method.invoke(statusBarService)
            true
        }.getOrDefault(false)

        if (expandedViaStatusBar) return

        val acc = LauncherAccessibilityService.instance ?: GestureService.instance
        if (acc != null) {
            acc.performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
        } else {
            showRestrictedSettingsGuide(RestrictedAccessTarget.ACCESSIBILITY)
        }
    }

    @SuppressLint("WrongConstant")
    fun expandQuickSettings(context: Context) {
        HapticsEngine.stage1Snap(context)
        val expandedViaStatusBar = runCatching {
            val statusBarService = context.getSystemService("statusbar") ?: return@runCatching false
            val method = runCatching { statusBarService.javaClass.getMethod("expandSettingsPanel") }.getOrNull()
                ?: Class.forName("android.app.StatusBarManager").getMethod("expandSettingsPanel")
            method.invoke(statusBarService)
            true
        }.getOrDefault(false)

        if (expandedViaStatusBar) return

        val acc = LauncherAccessibilityService.instance ?: GestureService.instance
        if (acc != null) {
            acc.performGlobalAction(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)
        } else {
            showRestrictedSettingsGuide(RestrictedAccessTarget.ACCESSIBILITY)
        }
    }

    fun lockScreen(context: Context) {
        HapticsEngine.stage1Snap(context)
        LauncherAccessibilityService.ensureEnabledInManifest(context, true)
        val acc = LauncherAccessibilityService.instance ?: GestureService.instance
        if (acc != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                acc.performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
            } else {
                Toast.makeText(context, R.string.gesture_lock_old, Toast.LENGTH_SHORT).show()
            }
        } else {
            showRestrictedSettingsGuide(RestrictedAccessTarget.ACCESSIBILITY)
        }
    }
}
