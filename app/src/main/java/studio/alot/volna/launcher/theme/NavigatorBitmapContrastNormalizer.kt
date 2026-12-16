package studio.alot.volna.launcher.theme

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import kotlin.math.max
import kotlin.math.min

/**
 * Universal Contrast Normalizer for Turn-by-Turn Navigation Maneuver Arrows & Lane Guidance Strips
 * extracted from `Notification.getLargeIcon()` or custom `RemoteViews` (Yandex Maps, Yandex Navigator,
 * 2GIS, Google Maps, Waze, OsmAnd, Organic Maps):
 *
 * - Re-inks low-contrast or achromatic white/grey/black glyphs onto an AAA-contrast (`WCAG >= 6.8:1`)
 *   brand-harmonized ink on Light pedestals and crisp pure white on Dark pedestals.
 * - Preserves 2-tone active-turn vs inactive-branch hierarchy on highway forks and roundabouts
 *   (whether encoded via opaque grey RGB `#787878` + `#FFFFFF` or via alpha).
 * - Leaves opaque self-contained sign tiles and multicolor traffic progress bars (`[ ────➤══ ]`) untouched.
 */
object NavigatorBitmapContrastNormalizer {

    fun computeHighContrastPedestalInk(
        brandColor: Color,
        pedestalBg: Color,
        isDark: Boolean,
    ): Color {
        val opaqueBg = pedestalBg.copy(alpha = 1f)
        if (isDark) {
            var candidate = Color.White
            if (wcagContrastRatio(candidate, opaqueBg) >= 7.0f) return candidate
            repeat(8) {
                candidate = lerpRgb(candidate, Color.White, 0.35f)
            }
            return candidate
        }

        val adaptedBrand = resolveAdaptiveAccent(brandColor.copy(alpha = 1f), isDarkSurface = false)
        var candidate = lerpRgb(adaptedBrand, Color(0xFF0F172A), 0.32f)
        repeat(12) {
            if (wcagContrastRatio(candidate, opaqueBg) >= 6.8f) return candidate
            candidate = lerpRgb(candidate, Color(0xFF090D16), 0.25f)
        }
        return candidate
    }

    /**
     * Pure JVM-unit-testable pixel normalizer.
     * Returns a contrast-normalized ARGB pixel array, or `null` if [pixels] is an opaque badge or an
     * already-legible multicolor graphic (such as Yandex Maps' green/yellow/red traffic route progress bar).
     */
    fun normalizeNavigatorGraphicPixels(
        pixels: IntArray,
        width: Int,
        height: Int,
        pedestalBg: Color,
        targetInk: Color,
    ): IntArray? {
        if (width <= 2 || height <= 2 || pixels.size < width * height) return null

        val marginX = max(1, width / 7)
        val marginY = max(1, height / 7)
        var borderTotal = 0
        var borderTransparent = 0

        for (y in 0 until height) {
            val row = y * width
            val inBorderY = y < marginY || y >= height - marginY
            for (x in 0 until width) {
                if (inBorderY || x < marginX || x >= width - marginX) {
                    borderTotal++
                    val a = (pixels[row + x] ushr 24) and 0xFF
                    if (a < 48) borderTransparent++
                }
            }
        }
        if (borderTotal == 0) return null
        val transparentBorderRatio = borderTransparent.toFloat() / borderTotal.toFloat()
        // Opaque edge-to-edge tile/badge carries its own background -> keep as-is
        if (transparentBorderRatio < 0.25f) return null

        val opaqueBg = pedestalBg.copy(alpha = 1f)
        var visibleCount = 0
        var chromaticCount = 0
        var maxContrastAgainstBg = 1f
        var solidMinLum = 1f
        var solidMaxLum = 0f
        var solidCount = 0

        for (px in pixels) {
            val a = (px ushr 24) and 0xFF
            if (a < 40) continue
            visibleCount++

            val r = ((px ushr 16) and 0xFF) / 255f
            val g = ((px ushr 8) and 0xFF) / 255f
            val b = (px and 0xFF) / 255f
            val chroma = maxOf(r, g, b) - minOf(r, g, b)
            if (chroma > 0.24f) {
                chromaticCount++
            }
            if (a >= 140) {
                val cRatio = wcagContrastRatio(Color(r, g, b, 1f), opaqueBg)
                if (cRatio > maxContrastAgainstBg) maxContrastAgainstBg = cRatio
            }
            if (a >= 215) {
                val lum = 0.2126f * r + 0.7152f * g + 0.0722f * b
                if (lum < solidMinLum) solidMinLum = lum
                if (lum > solidMaxLum) solidMaxLum = lum
                solidCount++
            }
        }

        if (visibleCount == 0) return null
        val chromaticRatio = chromaticCount.toFloat() / visibleCount.toFloat()

        // Multicolor traffic bars (green/yellow/red + dark cursor outline) stay in full native color!
        if (chromaticRatio >= 0.05f && maxContrastAgainstBg >= 3.5f) {
            return null
        }

        val inkArgb = targetInk.copy(alpha = 1f).toArgb()
        val inkR = (inkArgb ushr 16) and 0xFF
        val inkG = (inkArgb ushr 8) and 0xFF
        val inkB = inkArgb and 0xFF

        val lumSpan = if (solidCount >= 4) (solidMaxLum - solidMinLum) else 0f
        val hasTwoToneBranches = lumSpan >= 0.14f
        val brightIsActive = solidMaxLum >= 0.50f

        val out = IntArray(pixels.size)
        for (i in pixels.indices) {
            val px = pixels[i]
            val a = (px ushr 24) and 0xFF
            if (a == 0) {
                out[i] = 0
                continue
            }
            val effectiveAlpha = if (!hasTwoToneBranches) {
                a
            } else {
                val r = ((px ushr 16) and 0xFF) / 255f
                val g = ((px ushr 8) and 0xFF) / 255f
                val b = (px and 0xFF) / 255f
                val lum = 0.2126f * r + 0.7152f * g + 0.0722f * b
                val t = if (brightIsActive) {
                    ((lum - solidMinLum) / lumSpan).coerceIn(0f, 1f)
                } else {
                    ((solidMaxLum - lum) / lumSpan).coerceIn(0f, 1f)
                }
                (a * (0.36f + 0.64f * t)).toInt().coerceIn(1, 255)
            }
            out[i] = (effectiveAlpha shl 24) or (inkR shl 16) or (inkG shl 8) or inkB
        }
        return out
    }

    fun normalizeImageBitmap(
        source: ImageBitmap,
        brandColor: Color,
        pedestalBg: Color,
        isDark: Boolean,
    ): ImageBitmap = runCatching {
        val raw = source.asAndroidBitmap()
        val sw = if (raw.config == Bitmap.Config.HARDWARE) {
            raw.copy(Bitmap.Config.ARGB_8888, false) ?: return source
        } else {
            raw
        }
        val w = sw.width
        val h = sw.height
        if (w <= 2 || h <= 2) return source
        val px = IntArray(w * h)
        sw.getPixels(px, 0, w, 0, 0, w, h)
        val ink = computeHighContrastPedestalInk(brandColor, pedestalBg, isDark)
        val normalized = normalizeNavigatorGraphicPixels(px, w, h, pedestalBg, ink) ?: return source
        Bitmap.createBitmap(normalized, w, h, Bitmap.Config.ARGB_8888).asImageBitmap()
    }.getOrDefault(source)

    private fun lerpRgb(a: Color, b: Color, t: Float): Color {
        val k = t.coerceIn(0f, 1f)
        return Color(
            red = a.red + (b.red - a.red) * k,
            green = a.green + (b.green - a.green) * k,
            blue = a.blue + (b.blue - a.blue) * k,
            alpha = 1f,
        )
    }
}

@Composable
fun rememberNormalizedNavigatorBitmap(
    source: ImageBitmap?,
    brandColor: Color,
    pedestalBg: Color,
    isDark: Boolean,
): ImageBitmap? {
    if (source == null) return null
    return remember(source, brandColor, pedestalBg, isDark) {
        NavigatorBitmapContrastNormalizer.normalizeImageBitmap(
            source = source,
            brandColor = brandColor,
            pedestalBg = pedestalBg,
            isDark = isDark,
        )
    }
}
