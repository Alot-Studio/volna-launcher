package studio.alot.volna.launcher.core

import android.content.Context
import studio.alot.volna.launcher.R

/**
 * Backs up what the person set on the phone, delegating to [LauncherBackupManager] so both legacy
 * Customize and the Wave Settings backup format round-trip every setting seamlessly.
 */
object Backup {
    fun export(context: Context): String = LauncherBackupManager.exportFromContext(context)

    /** Restores a backup. Returns why it can't, as a string resource, or null when done. */
    fun import(context: Context, text: String): Int? =
        LauncherBackupManager.importToContext(context, text, R.string.backup_not_backup)
}

/** The profile picked on the phone, or "" for automatic. */
object PickedProfile {
    private fun prefs(context: Context) = context.getSharedPreferences("launcher", Context.MODE_PRIVATE)
    fun get(context: Context): String = prefs(context).getString("profile", "").orEmpty()
    fun set(context: Context, name: String) = prefs(context).edit().putString("profile", name).apply()
}
