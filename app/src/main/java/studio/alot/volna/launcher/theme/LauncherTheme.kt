package studio.alot.volna.launcher.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import studio.alot.volna.launcher.core.ThemeConfig
import java.time.LocalTime

val LocalLauncherFontFamily = staticCompositionLocalOf<FontFamily> { FontFamily.Default }

private fun hex(value: String) = Color(0xFF000000 or value.removePrefix("#").toLong(16))

/** The screen's background, or null when rendered dynamically (system wallpaper or Gemini Living Horizon). */
fun backgroundColor(theme: ThemeConfig, dark: Boolean): Color? = when (theme.background) {
    "wallpaper", "aurora" -> null
    "auto" -> if (dark) Color.Black else Color.White
    else -> hex(theme.background)
}

/** Whether text and system bar icons must be dark: they follow the real background, whatever the mode says. */
fun usesDarkText(theme: ThemeConfig, dark: Boolean): Boolean =
    backgroundColor(theme, dark)?.let { it.luminance() > 0.5f } ?: !dark

fun resolveFontFamily(fontKey: String): FontFamily = when (fontKey) {
    "sans" -> FontFamily.SansSerif
    "serif" -> FontFamily.Serif
    "mono" -> FontFamily.Monospace
    else -> FontFamily.Default
}

@Composable
fun LauncherTheme(
    theme: ThemeConfig,
    resolvedDark: Boolean? = null,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val composeSystemDark = isSystemInDarkTheme()
    val dark = resolvedDark ?: GeminiLivingHorizon.resolveEffectiveDarkMode(
        theme = theme,
        systemDark = composeSystemDark || GeminiLivingHorizon.resolveLiveSystemDark(context),
        time = LocalTime.now(),
    )
    val darkText = usesDarkText(theme, dark)
    val isDarkSurface = !darkText
    val text = if (darkText) Color(0xFF0F172A) else Color(0xFFF5F7FA)
    val muted = text.copy(alpha = 0.72f)
    val surface = if (darkText) Color(0xFFF3F6FC) else Color(0xFF141821)
    val accent = hex(theme.accent)
    val onAccent = if (accent.luminance() > 0.5f) Color.Black else Color.White
    val colors = (if (darkText) lightColorScheme() else darkColorScheme()).copy(
        primary = accent,
        onPrimary = onAccent,
        background = surface,
        onBackground = text,
        surface = surface,
        onSurface = text,
        surfaceVariant = surface,
        onSurfaceVariant = muted,
        outline = muted,
    )
    val family = resolveFontFamily(theme.font)
    val base = Typography()
    val typography = base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = family),
        displayMedium = base.displayMedium.copy(fontFamily = family),
        displaySmall = base.displaySmall.copy(fontFamily = family),
        headlineLarge = base.headlineLarge.copy(fontFamily = family),
        headlineMedium = base.headlineMedium.copy(fontFamily = family),
        headlineSmall = base.headlineSmall.copy(fontFamily = family),
        titleLarge = base.titleLarge.copy(fontFamily = family),
        titleMedium = base.titleMedium.copy(fontFamily = family),
        titleSmall = base.titleSmall.copy(fontFamily = family),
        bodyLarge = base.bodyLarge.copy(fontFamily = family),
        bodyMedium = base.bodyMedium.copy(fontFamily = family),
        bodySmall = base.bodySmall.copy(fontFamily = family),
        labelLarge = base.labelLarge.copy(fontFamily = family),
        labelMedium = base.labelMedium.copy(fontFamily = family),
        labelSmall = base.labelSmall.copy(fontFamily = family),
    )
    val density = LocalDensity.current
    val scaledDensity = Density(density.density, (density.fontScale * theme.textScale).coerceIn(0.65f, 3.0f))
    CompositionLocalProvider(
        LocalDensity provides scaledDensity,
        LocalLauncherFontFamily provides family,
        LocalIsDarkTheme provides isDarkSurface,
    ) {
        MaterialTheme(colorScheme = colors, typography = typography) {
            val baseTextStyle = LocalTextStyle.current.copy(fontFamily = family)
            CompositionLocalProvider(
                LocalContentColor provides text,
                LocalTextStyle provides baseTextStyle,
                content = content,
            )
        }
    }
}
