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


/** WCAG 2.1 relative contrast ratio between two opaque colors (1.0 .. 21.0). */
fun wcagContrastRatio(fg: Color, bg: Color): Float {
    val l1 = fg.luminance()
    val l2 = bg.luminance()
    val lighter = maxOf(l1, l2)
    val darker = minOf(l1, l2)
    return (lighter + 0.05f) / (darker + 0.05f)
}

private fun rgbToHsl(r: Float, g: Float, b: Float): FloatArray {
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val l = (max + min) / 2f
    if (max == min) return floatArrayOf(0f, 0f, l)
    val d = max - min
    val s = if (l > 0.5f) d / (2f - max - min) else d / (max + min)
    val h = when (max) {
        r -> ((g - b) / d + (if (g < b) 6f else 0f)) / 6f
        g -> ((b - r) / d + 2f) / 6f
        else -> ((r - g) / d + 4f) / 6f
    }
    return floatArrayOf(h, s, l)
}

private fun hslToColor(h: Float, s: Float, l: Float): Color {
    if (s <= 0.0001f) return Color(l, l, l, 1f)
    fun hue2rgb(p: Float, q: Float, tIn: Float): Float {
        var t = tIn
        if (t < 0f) t += 1f
        if (t > 1f) t -= 1f
        return when {
            t < 1f / 6f -> p + (q - p) * 6f * t
            t < 1f / 2f -> q
            t < 2f / 3f -> p + (q - p) * (2f / 3f - t) * 6f
            else -> p
        }
    }
    val q = if (l < 0.5f) l * (1f + s) else l + s - l * s
    val p = 2f * l - q
    return Color(
        red = hue2rgb(p, q, h + 1f / 3f).coerceIn(0f, 1f),
        green = hue2rgb(p, q, h).coerceIn(0f, 1f),
        blue = hue2rgb(p, q, h - 1f / 3f).coerceIn(0f, 1f),
        alpha = 1f,
    )
}

/**
 * Guarantees crisp, high-contrast readability (WCAG AA+ >= 4.7:1) for any chosen accent
 * across both Light and Dark glass surfaces while preserving its hue family.
 * For example, white (#FFFFFF) on a Light theme adapts to refined deep graphite (#1E293B),
 * and pastel sky blue (#A8C7FA) deepens to vivid sapphire (~#1D5FD6) on white cards.
 */
fun resolveAdaptiveAccent(raw: Color, isDarkSurface: Boolean): Color {
    val surfaceRef = if (isDarkSurface) Color(0xFF141821) else Color(0xFFFFFFFF)
    val minContrast = 4.7f
    val hsl = rgbToHsl(raw.red, raw.green, raw.blue)
    val h = hsl[0]
    val s = hsl[1]
    val l = hsl[2]

    if (!isDarkSurface) {
        // Near-achromatic light/white swatch on light surfaces -> architectural graphite ink
        if (s < 0.12f && l > 0.50f) return Color(0xFF1E293B)
        if (wcagContrastRatio(raw, surfaceRef) >= minContrast) return raw
        val vividS = if (s < 0.12f) s else (s * 1.18f).coerceIn(0.52f, 0.90f)
        var lo = 0.08f
        var hi = l.coerceAtMost(0.65f)
        var best = hslToColor(h, vividS, lo)
        repeat(14) {
            val mid = (lo + hi) * 0.5f
            val cand = hslToColor(h, vividS, mid)
            if (wcagContrastRatio(cand, surfaceRef) >= minContrast) {
                best = cand
                lo = mid // stay as vibrant as possible while passing WCAG
            } else {
                hi = mid
            }
        }
        return best
    } else {
        // Near-achromatic very dark swatch on dark surfaces -> clean pearl white
        if (s < 0.12f && l < 0.40f) return Color(0xFFF1F5F9)
        if (wcagContrastRatio(raw, surfaceRef) >= minContrast) return raw
        val vividS = if (s < 0.12f) s else s.coerceIn(0.42f, 0.88f)
        var lo = l.coerceAtLeast(0.35f)
        var hi = 0.94f
        var best = hslToColor(h, vividS, hi)
        repeat(14) {
            val mid = (lo + hi) * 0.5f
            val cand = hslToColor(h, vividS, mid)
            if (wcagContrastRatio(cand, surfaceRef) >= minContrast) {
                best = cand
                hi = mid // keep rich saturation while passing WCAG
            } else {
                lo = mid
            }
        }
        return best
    }
}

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
    val accent = resolveAdaptiveAccent(hex(theme.accent), isDarkSurface = isDarkSurface)
    val onAccent = if (accent.luminance() > 0.45f) Color(0xFF0F172A) else Color.White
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
