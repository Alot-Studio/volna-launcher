package studio.alot.volna.launcher.theme

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlin.math.max
import kotlin.math.min

/** Built-in opt-in icon pack identifier harmonizing any third-party app icon into Volna's Specular Glass style. */
const val VOLNA_GLASS_ICON_PACK_ID = "studio.alot.volna.glass"

/** Per-app override sentinel keeping an app's original system icon when Volna Glass is active globally. */
const val VOLNA_SYSTEM_ICON_OVERRIDE_ID = "studio.alot.volna.system"

data class FrostedIconPalette(
    val topPlateArgb: Int,
    val bottomPlateArgb: Int,
    val specularGlowArgb: Int,
    val rimBorderArgb: Int,
    val primaryGlyphArgb: Int,
    val secondaryGlyphArgb: Int,
    val isDark: Boolean,
)

/**
 * 3-Tier Adaptive Icon Harmonizer (`Стекло Волны`):
 * 1. Apps with Android 13+ `<monochrome>` layer -> crisp tinted vector glyph over Volna's frosted glass plate.
 * 2. Stubborn `AdaptiveIconDrawable` apps without `<monochrome>` (e.g. VK, Yandex, banking apps) -> isolates the
 *    foreground layer silhouette and maps flat or multi-tone glyphs into a high-contrast Volna Accent duotone curve.
 * 3. Full-bleed opaque raster / game icons -> hue-harmonizes color temperature toward Volna's accent while preserving
 *    100% luminance contrast and frames the artwork inside a frosted specular squircle mat.
 */
object VolnaGlassIconSynthesizer {

    fun computeFrostedIconPalette(accent: Color, isDark: Boolean): FrostedIconPalette {
        val glyphAccent = resolveAdaptiveAccent(accent.copy(alpha = 1f), isDarkSurface = isDark)
        return if (isDark) {
            val topPlate = mixColor(Color(0xFF1B2333), glyphAccent, 0.24f)
            val bottomPlate = mixColor(Color(0xFF0D111A), glyphAccent, 0.12f)
            val glow = mixColor(glyphAccent, Color.White, 0.35f).copy(alpha = 0.24f)
            val rim = glyphAccent.copy(alpha = 0.40f)
            val primaryGlyph = mixColor(glyphAccent, Color.White, 0.20f)
            val secondaryGlyph = mixColor(glyphAccent, Color(0xFF0A0E17), 0.36f)
            FrostedIconPalette(
                topPlateArgb = topPlate.toArgb(),
                bottomPlateArgb = bottomPlate.toArgb(),
                specularGlowArgb = glow.toArgb(),
                rimBorderArgb = rim.toArgb(),
                primaryGlyphArgb = primaryGlyph.toArgb(),
                secondaryGlyphArgb = secondaryGlyph.toArgb(),
                isDark = true,
            )
        } else {
            val topPlate = mixColor(Color(0xFFFFFFFF), glyphAccent, 0.08f)
            val bottomPlate = mixColor(Color(0xFFE9EFFA), glyphAccent, 0.18f)
            val glow = Color.White.copy(alpha = 0.64f)
            val rim = glyphAccent.copy(alpha = 0.34f)
            val primaryGlyph = glyphAccent
            val secondaryGlyph = mixColor(glyphAccent, Color.White, 0.42f)
            FrostedIconPalette(
                topPlateArgb = topPlate.toArgb(),
                bottomPlateArgb = bottomPlate.toArgb(),
                specularGlowArgb = glow.toArgb(),
                rimBorderArgb = rim.toArgb(),
                primaryGlyphArgb = primaryGlyph.toArgb(),
                secondaryGlyphArgb = secondaryGlyph.toArgb(),
                isDark = false,
            )
        }
    }

    /**
     * Detects whether a rendered foreground layer is an isolated silhouette/logo (transparent perimeter)
     * rather than an opaque edge-to-edge square bitmap.
     */
    fun hasTransparentSilhouette(pixels: IntArray, width: Int, height: Int): Boolean {
        if (width <= 4 || height <= 4 || pixels.size < width * height) return false
        val marginX = max(1, (width * 0.14f).toInt())
        val marginY = max(1, (height * 0.14f).toInt())
        var borderTotal = 0
        var borderTransparent = 0
        var interiorVisible = 0
        var interiorTotal = 0

        for (y in 0 until height) {
            val rowOffset = y * width
            val inBorderY = y < marginY || y >= height - marginY
            for (x in 0 until width) {
                val alpha = (pixels[rowOffset + x] ushr 24) and 0xFF
                val inBorder = inBorderY || x < marginX || x >= width - marginX
                if (inBorder) {
                    borderTotal++
                    if (alpha < 48) borderTransparent++
                } else {
                    interiorTotal++
                    if (alpha >= 48) interiorVisible++
                }
            }
        }
        if (borderTotal == 0 || interiorTotal == 0) return false
        val transparentBorderRatio = borderTransparent.toFloat() / borderTotal.toFloat()
        val visibleInteriorRatio = interiorVisible.toFloat() / interiorTotal.toFloat()
        return transparentBorderRatio >= 0.32f && visibleInteriorRatio >= 0.025f
    }

    /**
     * Maps an isolated foreground logo's pixels into Volna's high-contrast frosted accent duotone:
     * - Single-tone flat glyphs (e.g. pure-white VK / Telegram / WhatsApp foregrounds) map directly to
     *   [FrostedIconPalette.primaryGlyphArgb], preventing white-on-white invisibility on Light theme!
     * - Multi-tone / 3D / multicolor glyphs preserve 100% of their internal relative light-vs-dark structure
     *   while shifting cleanly into Volna's accent hue family.
     */
    fun harmonizeForegroundPixels(pixels: IntArray, palette: FrostedIconPalette): IntArray {
        val out = IntArray(pixels.size)
        var minLum = 1f
        var maxLum = 0f
        var visibleCount = 0

        for (px in pixels) {
            val a = (px ushr 24) and 0xFF
            if (a >= 36) {
                val lum = pixelPerceptualLum(px)
                if (lum < minLum) minLum = lum
                if (lum > maxLum) maxLum = lum
                visibleCount++
            }
        }
        if (visibleCount == 0) return out

        val lumSpan = maxLum - minLum
        val pR = (palette.primaryGlyphArgb ushr 16) and 0xFF
        val pG = (palette.primaryGlyphArgb ushr 8) and 0xFF
        val pB = palette.primaryGlyphArgb and 0xFF

        if (lumSpan < 0.18f) {
            // Flat / single-tone glyph: crisp monochrome tint with original anti-aliased alpha
            for (i in pixels.indices) {
                val a = (pixels[i] ushr 24) and 0xFF
                if (a == 0) {
                    out[i] = 0
                } else {
                    out[i] = (a shl 24) or (pR shl 16) or (pG shl 8) or pB
                }
            }
            return out
        }

        // Multi-tone glyph: preserve internal tonal contrast mapped across primary <-> secondary accent poles
        val darkPole = if (palette.isDark) palette.secondaryGlyphArgb else darkenArgb(palette.primaryGlyphArgb, 0.18f)
        val lightPole = if (palette.isDark) lightenArgb(palette.primaryGlyphArgb, 0.18f) else palette.secondaryGlyphArgb

        val dR = (darkPole ushr 16) and 0xFF
        val dG = (darkPole ushr 8) and 0xFF
        val dB = darkPole and 0xFF
        val lR = (lightPole ushr 16) and 0xFF
        val lG = (lightPole ushr 8) and 0xFF
        val lB = lightPole and 0xFF

        for (i in pixels.indices) {
            val px = pixels[i]
            val a = (px ushr 24) and 0xFF
            if (a == 0) {
                out[i] = 0
                continue
            }
            val t = ((pixelPerceptualLum(px) - minLum) / lumSpan).coerceIn(0f, 1f)
            val r = (dR + ((lR - dR) * t).toInt()).coerceIn(0, 255)
            val g = (dG + ((lG - dG) * t).toInt()).coerceIn(0, 255)
            val b = (dB + ((lB - dB) * t).toInt()).coerceIn(0, 255)
            out[i] = (a shl 24) or (r shl 16) or (g shl 8) or b
        }
        return out
    }

    /**
     * Softly harmonizes an opaque raster / game icon toward Volna's active accent temperature
     * while preserving natural luminance contrast and recognizability.
     */
    fun harmonizeFramedArtworkPixels(pixels: IntArray, accent: Color, isDark: Boolean): IntArray {
        val target = resolveAdaptiveAccent(accent.copy(alpha = 1f), isDarkSurface = isDark)
        val tHsl = rgbToHslLocal(target.red, target.green, target.blue)
        val targetHue = tHsl[0]
        val targetSat = tHsl[1].coerceIn(0.28f, 0.62f)
        val out = IntArray(pixels.size)

        for (i in pixels.indices) {
            val px = pixels[i]
            val a = (px ushr 24) and 0xFF
            if (a == 0) {
                out[i] = 0
                continue
            }
            val r = ((px ushr 16) and 0xFF) / 255f
            val g = ((px ushr 8) and 0xFF) / 255f
            val b = (px and 0xFF) / 255f
            val hsl = rgbToHslLocal(r, g, b)
            val origSat = hsl[1]
            val origLight = hsl[2]

            val blendedSat = if (origSat < 0.08f) {
                targetSat * 0.28f
            } else {
                (origSat * 0.35f + targetSat * 0.65f).coerceIn(0.12f, 0.58f)
            }
            val blendedHue = lerpHueCircular(hsl[0], targetHue, 0.72f)
            val argb = hslToArgbLocal(blendedHue, blendedSat, origLight, a)
            out[i] = argb
        }
        return out
    }

    fun synthesizeIcon(
        drawable: Drawable,
        sizePx: Int,
        accent: Color,
        isDark: Boolean,
    ): Bitmap {
        val safeSize = sizePx.coerceAtLeast(16)
        val palette = computeFrostedIconPalette(accent, isDark)
        val out = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        drawFrostedPlate(canvas, safeSize.toFloat(), palette)

        // Tier 1: Android 13+ native AdaptiveIconDrawable monochrome glyph
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && drawable is AdaptiveIconDrawable) {
            val mono = drawable.monochrome
            if (mono != null) {
                val monoLayer = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
                val monoCanvas = Canvas(monoLayer)
                val inset = (safeSize * 0.21f).toInt()
                val mutated = mono.constantState?.newDrawable()?.mutate() ?: mono.mutate()
                mutated.setBounds(-inset, -inset, safeSize + inset, safeSize + inset)
                mutated.draw(monoCanvas)
                val tintPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    colorFilter = PorterDuffColorFilter(palette.primaryGlyphArgb, PorterDuff.Mode.SRC_IN)
                }
                canvas.drawBitmap(monoLayer, 0f, 0f, tintPaint)
                return out
            }
        }

        // Tier 2: AdaptiveIconDrawable without monochrome -> inspect foreground silhouette
        if (drawable is AdaptiveIconDrawable) {
            val fg = drawable.foreground
            if (fg != null) {
                val fgBmp = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
                val fgCanvas = Canvas(fgBmp)
                val inset = (safeSize * 0.22f).toInt()
                val mutated = fg.constantState?.newDrawable()?.mutate() ?: fg.mutate()
                mutated.setBounds(-inset, -inset, safeSize + inset, safeSize + inset)
                mutated.draw(fgCanvas)

                val px = IntArray(safeSize * safeSize)
                fgBmp.getPixels(px, 0, safeSize, 0, 0, safeSize, safeSize)
                if (hasTransparentSilhouette(px, safeSize, safeSize)) {
                    val harmonized = harmonizeForegroundPixels(px, palette)
                    val glyphBmp = Bitmap.createBitmap(harmonized, safeSize, safeSize, Bitmap.Config.ARGB_8888)
                    canvas.drawBitmap(glyphBmp, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                    return out
                }
            }
        }

        // Tier 3: Legacy Drawable or full-bleed AdaptiveIconDrawable
        val rawBmp = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
        val rawCanvas = Canvas(rawBmp)
        if (drawable is AdaptiveIconDrawable) {
            val inset = safeSize / 4
            listOfNotNull(drawable.background, drawable.foreground).forEach { layer ->
                val m = layer.constantState?.newDrawable()?.mutate() ?: layer.mutate()
                m.setBounds(-inset, -inset, safeSize + inset, safeSize + inset)
                m.draw(rawCanvas)
            }
        } else {
            val m = drawable.constantState?.newDrawable()?.mutate() ?: drawable.mutate()
            m.setBounds(0, 0, safeSize, safeSize)
            m.draw(rawCanvas)
        }

        val rawPx = IntArray(safeSize * safeSize)
        rawBmp.getPixels(rawPx, 0, safeSize, 0, 0, safeSize, safeSize)
        if (drawable !is AdaptiveIconDrawable && hasTransparentSilhouette(rawPx, safeSize, safeSize)) {
            val harmonized = harmonizeForegroundPixels(rawPx, palette)
            val glyphBmp = Bitmap.createBitmap(harmonized, safeSize, safeSize, Bitmap.Config.ARGB_8888)
            val insetPad = safeSize * 0.14f
            val dst = RectF(insetPad, insetPad, safeSize - insetPad, safeSize - insetPad)
            canvas.drawBitmap(glyphBmp, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            return out
        }

        // Framed Specular Jewel Mat for opaque full-bleed artwork
        val artPx = harmonizeFramedArtworkPixels(rawPx, accent, isDark)
        val artBmp = Bitmap.createBitmap(artPx, safeSize, safeSize, Bitmap.Config.ARGB_8888)
        val pad = safeSize * 0.13f
        val rect = RectF(pad, pad, safeSize - pad, safeSize - pad)
        val corner = rect.width() * 0.24f

        val saveCount = canvas.save()
        val clipPath = Path().apply { addRoundRect(rect, corner, corner, Path.Direction.CW) }
        canvas.clipPath(clipPath)
        canvas.drawBitmap(artBmp, null, rect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        canvas.restoreToCount(saveCount)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = max(1f, safeSize * 0.022f)
            color = palette.rimBorderArgb
        }
        canvas.drawRoundRect(rect, corner, corner, borderPaint)
        return out
    }

    private fun drawFrostedPlate(canvas: Canvas, sizeF: Float, palette: FrostedIconPalette) {
        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                sizeF,
                sizeF,
                palette.topPlateArgb,
                palette.bottomPlateArgb,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, sizeF, sizeF, basePaint)

        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                sizeF * 0.25f,
                sizeF * 0.20f,
                sizeF * 0.78f,
                palette.specularGlowArgb,
                0x00000000,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, sizeF, sizeF, glowPaint)
    }

    private fun mixColor(a: Color, b: Color, t: Float): Color {
        val k = t.coerceIn(0f, 1f)
        return Color(
            red = a.red + (b.red - a.red) * k,
            green = a.green + (b.green - a.green) * k,
            blue = a.blue + (b.blue - a.blue) * k,
            alpha = 1f,
        )
    }

    private fun pixelPerceptualLum(argb: Int): Float {
        val r = ((argb ushr 16) and 0xFF) / 255f
        val g = ((argb ushr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        return (0.2126f * r + 0.7152f * g + 0.0722f * b).coerceIn(0f, 1f)
    }

    private fun darkenArgb(argb: Int, amount: Float): Int {
        val k = (1f - amount).coerceIn(0f, 1f)
        val r = (((argb ushr 16) and 0xFF) * k).toInt().coerceIn(0, 255)
        val g = (((argb ushr 8) and 0xFF) * k).toInt().coerceIn(0, 255)
        val b = ((argb and 0xFF) * k).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    private fun lightenArgb(argb: Int, amount: Float): Int {
        val k = amount.coerceIn(0f, 1f)
        val r = (((argb ushr 16) and 0xFF) + ((255 - ((argb ushr 16) and 0xFF)) * k)).toInt().coerceIn(0, 255)
        val g = (((argb ushr 8) and 0xFF) + ((255 - ((argb ushr 8) and 0xFF)) * k)).toInt().coerceIn(0, 255)
        val b = ((argb and 0xFF) + ((255 - (argb and 0xFF)) * k)).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    private fun lerpHueCircular(h1: Float, h2: Float, t: Float): Float {
        var diff = h2 - h1
        if (diff > 0.5f) diff -= 1f
        if (diff < -0.5f) diff += 1f
        var res = (h1 + diff * t) % 1f
        if (res < 0f) res += 1f
        return res
    }

    private fun rgbToHslLocal(r: Float, g: Float, b: Float): FloatArray {
        val maxC = max(r, max(g, b))
        val minC = min(r, min(g, b))
        val l = (maxC + minC) * 0.5f
        if (maxC == minC) return floatArrayOf(0f, 0f, l)
        val d = maxC - minC
        val s = if (l > 0.5f) d / (2f - maxC - minC) else d / (maxC + minC)
        val h = when (maxC) {
            r -> ((g - b) / d + (if (g < b) 6f else 0f)) / 6f
            g -> ((b - r) / d + 2f) / 6f
            else -> ((r - g) / d + 4f) / 6f
        }
        return floatArrayOf(h, s, l)
    }

    private fun hslToArgbLocal(h: Float, s: Float, l: Float, alpha: Int): Int {
        if (s <= 0.0001f) {
            val v = (l * 255f).toInt().coerceIn(0, 255)
            return ((alpha and 0xFF) shl 24) or (v shl 16) or (v shl 8) or v
        }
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
        val r = (hue2rgb(p, q, h + 1f / 3f) * 255f).toInt().coerceIn(0, 255)
        val g = (hue2rgb(p, q, h) * 255f).toInt().coerceIn(0, 255)
        val b = (hue2rgb(p, q, h - 1f / 3f) * 255f).toInt().coerceIn(0, 255)
        return ((alpha and 0xFF) shl 24) or (r shl 16) or (g shl 8) or b
    }
}
