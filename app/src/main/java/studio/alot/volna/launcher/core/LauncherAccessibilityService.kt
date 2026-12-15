package studio.alot.volna.launcher.core

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class RestrictedAccessTarget {
    NOTIFICATIONS,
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
        runCatching {
            val statusBarService = context.getSystemService("statusbar") ?: return@runCatching
            val method = runCatching { statusBarService.javaClass.getMethod("expandNotificationsPanel") }.getOrNull()
                ?: Class.forName("android.app.StatusBarManager").getMethod("expandNotificationsPanel")
            method.invoke(statusBarService)
        }
    }

    @SuppressLint("WrongConstant")
    fun expandQuickSettings(context: Context) {
        HapticsEngine.stage1Snap(context)
        runCatching {
            val statusBarService = context.getSystemService("statusbar") ?: return@runCatching
            val method = runCatching { statusBarService.javaClass.getMethod("expandSettingsPanel") }.getOrNull()
                ?: Class.forName("android.app.StatusBarManager").getMethod("expandSettingsPanel")
            method.invoke(statusBarService)
        }
    }

    fun lockScreen(context: Context) {
        HapticsEngine.stage1Snap(context)
    }
}
