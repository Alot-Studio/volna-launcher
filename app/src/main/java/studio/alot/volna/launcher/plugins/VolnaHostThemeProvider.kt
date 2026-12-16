package studio.alot.volna.launcher.plugins

import android.appwidget.AppWidgetManager
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Bundle
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import studio.alot.volna.launcher.wallpaper.VolnaAuroraLiveWallpaperService
import java.io.File

/**
 * Open Host Theme & Color Recommendation Contract (`VolnaHostThemeContract v1`)
 * exposed at `content://studio.alot.volna.launcher.theme`.
 *
 * Allows any external Android app, Assistant sheet, or native `AppWidgetProvider`
 * (such as **Zapomin.ai**) to adopt Volna Launcher's exact live Light/Dark frosted glass
 * surfaces, wallpaper/custom accent color, text contrast tokens, and corner radii without
 * converting its own widget to `VolnaPluginContract` cards.
 */
@Serializable
data class VolnaHostThemeTokens(
    val contractVersion: Int = 1,
    val themeMode: String = "dark",
    val configuredMode: String = "auto",
    val isDarkTheme: Boolean = true,
    val backgroundMode: String = "aurora",
    val launcherStyle: String = "glass",
    val activeProfileId: String = "all",
    val activeProfileName: String = "Все",
    val accentHex: String = "#5C9DFF",
    val accentArgb: Int = 0xFF5C9DFF.toInt(),
    val cardBackgroundHex: String = "#B8090B10",
    val cardBackgroundArgb: Int = 0xB8090B10.toInt(),
    val cardSolidSurfaceHex: String = "#0E121B",
    val cardSolidSurfaceArgb: Int = 0xFF0E121B.toInt(),
    val elevatedChipHex: String = "#14FFFFFF",
    val elevatedChipArgb: Int = 0x14FFFFFF,
    val accentContainerHex: String = "#295C9DFF",
    val accentContainerArgb: Int = 0x295C9DFF,
    val borderRimHex: String = "#29FFFFFF",
    val borderRimArgb: Int = 0x29FFFFFF,
    val primaryTextHex: String = "#F8FAFC",
    val primaryTextArgb: Int = 0xFFF8FAFC.toInt(),
    val secondaryTextHex: String = "#B3CBD5E1",
    val secondaryTextArgb: Int = 0xB3CBD5E1.toInt(),
    val onAccentTextHex: String = "#FFFFFF",
    val onAccentTextArgb: Int = 0xFFFFFFFF.toInt(),
    val cardCornerRadiusDp: Int = 22,
    val innerCornerRadiusDp: Int = 14,
    val fontFamily: String = "default",
    val textScale: Float = 1.0f,
    val updatedAtMs: Long = 0L,
)

class VolnaHostThemeProvider : ContentProvider() {

    override fun onCreate(): Boolean {
        context?.let { ensureCachedLoaded(it) }
        return true
    }

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        if (method != METHOD_GET_THEME_TOKENS && method != "get_theme") return null
        val ctx = context ?: return null
        return tokensToBundle(currentTokens(ctx))
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor {
        val ctx = context
        val tokens = if (ctx != null) currentTokens(ctx) else latestInMemory ?: VolnaHostThemeTokens()
        val cols = projection?.takeIf { it.isNotEmpty() } ?: CURSOR_COLUMNS
        val cursor = MatrixCursor(cols, 1)
        val valuesByCol = mapOf<String, Any>(
            "contract_version" to tokens.contractVersion,
            "theme_mode" to tokens.themeMode,
            "configured_mode" to tokens.configuredMode,
            "is_dark_theme" to if (tokens.isDarkTheme) 1 else 0,
            "background_mode" to tokens.backgroundMode,
            "launcher_style" to tokens.launcherStyle,
            "active_profile_id" to tokens.activeProfileId,
            "active_profile_name" to tokens.activeProfileName,
            "accent_hex" to tokens.accentHex,
            "accent_argb" to tokens.accentArgb,
            "card_background_hex" to tokens.cardBackgroundHex,
            "card_background_argb" to tokens.cardBackgroundArgb,
            "card_solid_surface_hex" to tokens.cardSolidSurfaceHex,
            "card_solid_surface_argb" to tokens.cardSolidSurfaceArgb,
            "elevated_chip_hex" to tokens.elevatedChipHex,
            "elevated_chip_argb" to tokens.elevatedChipArgb,
            "accent_container_hex" to tokens.accentContainerHex,
            "accent_container_argb" to tokens.accentContainerArgb,
            "border_rim_hex" to tokens.borderRimHex,
            "border_rim_argb" to tokens.borderRimArgb,
            "primary_text_hex" to tokens.primaryTextHex,
            "primary_text_argb" to tokens.primaryTextArgb,
            "secondary_text_hex" to tokens.secondaryTextHex,
            "secondary_text_argb" to tokens.secondaryTextArgb,
            "on_accent_text_hex" to tokens.onAccentTextHex,
            "on_accent_text_argb" to tokens.onAccentTextArgb,
            "card_corner_radius_dp" to tokens.cardCornerRadiusDp,
            "inner_corner_radius_dp" to tokens.innerCornerRadiusDp,
            "font_family" to tokens.fontFamily,
            "text_scale" to tokens.textScale,
            "updated_at_ms" to tokens.updatedAtMs,
            "theme_json" to jsonCodec.encodeToString(tokens),
        )
        cursor.addRow(cols.map { col -> valuesByCol[col] })
        ctx?.contentResolver?.let { cr -> cursor.setNotificationUri(cr, CONTENT_URI_CURRENT) }
        return cursor
    }

    override fun getType(uri: Uri): String = "vnd.android.cursor.item/vnd.studio.alot.volna.launcher.theme"
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0

    companion object {
        const val AUTHORITY = "studio.alot.volna.launcher.theme"
        const val METHOD_GET_THEME_TOKENS = "get_theme_tokens"
        const val ACTION_HOST_THEME_V1 = "studio.alot.volna.launcher.action.HOST_THEME_V1"
        const val ACTION_THEME_CHANGED = "studio.alot.volna.launcher.action.THEME_CHANGED"
        private const val CACHE_FILE_NAME = "volna-host-theme.json"

        val CONTENT_URI: Uri by lazy { Uri.parse("content://$AUTHORITY") }
        val CONTENT_URI_CURRENT: Uri by lazy { Uri.parse("content://$AUTHORITY/current") }

        private val CURSOR_COLUMNS = arrayOf(
            "contract_version",
            "theme_mode",
            "configured_mode",
            "is_dark_theme",
            "background_mode",
            "launcher_style",
            "active_profile_id",
            "active_profile_name",
            "accent_hex",
            "accent_argb",
            "card_background_hex",
            "card_background_argb",
            "card_solid_surface_hex",
            "card_solid_surface_argb",
            "elevated_chip_hex",
            "elevated_chip_argb",
            "accent_container_hex",
            "accent_container_argb",
            "border_rim_hex",
            "border_rim_argb",
            "primary_text_hex",
            "primary_text_argb",
            "secondary_text_hex",
            "secondary_text_argb",
            "on_accent_text_hex",
            "on_accent_text_argb",
            "card_corner_radius_dp",
            "inner_corner_radius_dp",
            "font_family",
            "text_scale",
            "updated_at_ms",
            "theme_json",
        )

        private val jsonCodec = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

        @Volatile
        private var latestInMemory: VolnaHostThemeTokens? = null

        @Volatile
        private var lastPublishedSignature: String = ""

        fun currentTokens(context: Context): VolnaHostThemeTokens {
            latestInMemory?.let { return it }
            return ensureCachedLoaded(context)
        }

        private fun ensureCachedLoaded(context: Context): VolnaHostThemeTokens {
            latestInMemory?.let { return it }
            val file = File(context.filesDir, CACHE_FILE_NAME)
            val decoded = if (file.exists()) {
                runCatching { jsonCodec.decodeFromString(VolnaHostThemeTokens.serializer(), file.readText()) }.getOrNull()
            } else {
                null
            }
            val resolved = decoded ?: VolnaHostThemeTokens()
            latestInMemory = resolved
            return resolved
        }

        private fun formatRgbHex(argb: Int): String = "#%06X".format(argb and 0xFFFFFF)
        private fun formatArgbHex(argb: Int): String = "#%08X".format(argb)

        fun buildTokens(
            isDark: Boolean,
            configuredMode: String,
            backgroundMode: String,
            launcherStyle: String,
            activeProfileId: String,
            activeProfileName: String,
            accent: Color,
            fontFamily: String,
            textScale: Float,
        ): VolnaHostThemeTokens {
            val accentOpaque = accent.copy(alpha = 1f)
            val accentArgb = accentOpaque.toArgb()
            val cardBgColor = if (isDark) Color(0xB8090B10) else Color(0xE0FFFFFF)
            val solidSurfaceColor = if (isDark) Color(0xFF0E121B) else Color(0xFFF4F7FB)
            val elevatedChipColor = if (isDark) Color(0x14FFFFFF) else Color(0x120F172A)
            val accentContainerColor = accentOpaque.copy(alpha = if (isDark) 0.18f else 0.14f)
            val borderRimColor = if (isDark) Color(0x2BFFFFFF) else Color(0x220F172A)
            val primaryTextColor = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
            val secondaryTextColor = if (isDark) Color(0xB3CBD5E1) else Color(0xB3475569)
            val onAccentColor = if (accentOpaque.luminance() > 0.54f) Color(0xFF0B101B) else Color(0xFFFFFFFF)

            return VolnaHostThemeTokens(
                contractVersion = 1,
                themeMode = if (isDark) "dark" else "light",
                configuredMode = configuredMode,
                isDarkTheme = isDark,
                backgroundMode = backgroundMode,
                launcherStyle = launcherStyle,
                activeProfileId = activeProfileId,
                activeProfileName = activeProfileName,
                accentHex = formatRgbHex(accentArgb),
                accentArgb = accentArgb,
                cardBackgroundHex = formatArgbHex(cardBgColor.toArgb()),
                cardBackgroundArgb = cardBgColor.toArgb(),
                cardSolidSurfaceHex = formatRgbHex(solidSurfaceColor.toArgb()),
                cardSolidSurfaceArgb = solidSurfaceColor.toArgb(),
                elevatedChipHex = formatArgbHex(elevatedChipColor.toArgb()),
                elevatedChipArgb = elevatedChipColor.toArgb(),
                accentContainerHex = formatArgbHex(accentContainerColor.toArgb()),
                accentContainerArgb = accentContainerColor.toArgb(),
                borderRimHex = formatArgbHex(borderRimColor.toArgb()),
                borderRimArgb = borderRimColor.toArgb(),
                primaryTextHex = formatRgbHex(primaryTextColor.toArgb()),
                primaryTextArgb = primaryTextColor.toArgb(),
                secondaryTextHex = formatArgbHex(secondaryTextColor.toArgb()),
                secondaryTextArgb = secondaryTextColor.toArgb(),
                onAccentTextHex = formatRgbHex(onAccentColor.toArgb()),
                onAccentTextArgb = onAccentColor.toArgb(),
                cardCornerRadiusDp = 22,
                innerCornerRadiusDp = 14,
                fontFamily = fontFamily,
                textScale = textScale,
                updatedAtMs = System.currentTimeMillis(),
            )
        }

        fun publishLiveTheme(
            context: Context,
            isDark: Boolean,
            configuredMode: String,
            backgroundMode: String,
            launcherStyle: String,
            activeProfileId: String,
            activeProfileName: String,
            accent: Color,
            fontFamily: String,
            textScale: Float,
        ) {
            val base = buildTokens(
                isDark = isDark,
                configuredMode = configuredMode,
                backgroundMode = backgroundMode,
                launcherStyle = launcherStyle,
                activeProfileId = activeProfileId,
                activeProfileName = activeProfileName,
                accent = accent,
                fontFamily = fontFamily,
                textScale = textScale,
            )
            val sig = listOf(
                base.themeMode,
                base.configuredMode,
                base.backgroundMode,
                base.launcherStyle,
                base.activeProfileId,
                base.activeProfileName,
                base.accentHex,
                base.fontFamily,
                "%.2f".format(base.textScale),
            ).joinToString("|")
            if (sig == lastPublishedSignature) return
            lastPublishedSignature = sig
            latestInMemory = base

            val appCtx = context.applicationContext
            runCatching {
                File(appCtx.filesDir, CACHE_FILE_NAME).writeText(jsonCodec.encodeToString(base))
            }
            runCatching {
                appCtx.contentResolver.notifyChange(CONTENT_URI_CURRENT, null)
                appCtx.contentResolver.notifyChange(CONTENT_URI, null)
            }
            dispatchThemeBroadcasts(appCtx, base)
            VolnaAuroraLiveWallpaperService.notifyThemeChanged()
        }

        private fun dispatchThemeBroadcasts(context: Context, tokens: VolnaHostThemeTokens) {
            val extras = tokensToBundle(tokens)
            runCatching {
                context.sendBroadcast(Intent(ACTION_THEME_CHANGED).putExtras(extras))
            }
            runCatching {
                val pm = context.packageManager
                val targetPackages = LinkedHashSet<String>()
                AppWidgetManager.getInstance(context).installedProviders.forEach { info ->
                    val pkg = info.provider.packageName
                    if (pkg != context.packageName) targetPackages.add(pkg)
                }
                VolnaPluginHost.discoveredPlugins.value.forEach { plugin ->
                    if (plugin.packageName != context.packageName) targetPackages.add(plugin.packageName)
                }
                // Also discover any standalone companion/3rd-party app subscribing to Volna's Open Host Theme Contract!
                listOf(ACTION_THEME_CHANGED, ACTION_HOST_THEME_V1).forEach { action ->
                    runCatching { pm.queryBroadcastReceivers(Intent(action), 0) }
                        .getOrDefault(emptyList())
                        .forEach { ri ->
                            val pkg = ri.activityInfo?.packageName
                            if (!pkg.isNullOrBlank() && pkg != context.packageName) {
                                targetPackages.add(pkg)
                            }
                        }
                }
                targetPackages.forEach { pkg ->
                    context.sendBroadcast(Intent(ACTION_THEME_CHANGED).setPackage(pkg).putExtras(extras))
                }
            }
        }

        internal fun tokensToBundle(tokens: VolnaHostThemeTokens): Bundle = Bundle().apply {
            putInt("contractVersion", tokens.contractVersion)
            putString("themeMode", tokens.themeMode)
            putString("configuredMode", tokens.configuredMode)
            putBoolean("isDarkTheme", tokens.isDarkTheme)
            putString("backgroundMode", tokens.backgroundMode)
            putString("launcherStyle", tokens.launcherStyle)
            putString("activeProfileId", tokens.activeProfileId)
            putString("activeProfileName", tokens.activeProfileName)
            putString("accentHex", tokens.accentHex)
            putInt("accentArgb", tokens.accentArgb)
            putString("cardBackgroundHex", tokens.cardBackgroundHex)
            putInt("cardBackgroundArgb", tokens.cardBackgroundArgb)
            putString("cardSolidSurfaceHex", tokens.cardSolidSurfaceHex)
            putInt("cardSolidSurfaceArgb", tokens.cardSolidSurfaceArgb)
            putString("elevatedChipHex", tokens.elevatedChipHex)
            putInt("elevatedChipArgb", tokens.elevatedChipArgb)
            putString("accentContainerHex", tokens.accentContainerHex)
            putInt("accentContainerArgb", tokens.accentContainerArgb)
            putString("borderRimHex", tokens.borderRimHex)
            putInt("borderRimArgb", tokens.borderRimArgb)
            putString("primaryTextHex", tokens.primaryTextHex)
            putInt("primaryTextArgb", tokens.primaryTextArgb)
            putString("secondaryTextHex", tokens.secondaryTextHex)
            putInt("secondaryTextArgb", tokens.secondaryTextArgb)
            putString("onAccentTextHex", tokens.onAccentTextHex)
            putInt("onAccentTextArgb", tokens.onAccentTextArgb)
            putInt("cardCornerRadiusDp", tokens.cardCornerRadiusDp)
            putInt("innerCornerRadiusDp", tokens.innerCornerRadiusDp)
            putString("fontFamily", tokens.fontFamily)
            putFloat("textScale", tokens.textScale)
            putLong("updatedAtMs", tokens.updatedAtMs)
            putString("theme_json", jsonCodec.encodeToString(tokens))
        }
    }
}
