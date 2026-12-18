package studio.alot.volna.launcher.theme

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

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
    val brightDetailArgb: Int,
    val isDark: Boolean,
)

data class GlyphContentBounds(
    val minX: Int,
    val minY: Int,
    val maxX: Int,
    val maxY: Int,
    val visibleCount: Int,
) {
    val width: Int get() = (maxX - minX + 1).coerceAtLeast(1)
    val height: Int get() = (maxY - minY + 1).coerceAtLeast(1)
    val maxSpan: Int get() = max(width, height)
}

data class NormalizedGlyphBox(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
}

/**
 * Studio-Grade Adaptive Icon Harmonizer v3 (`✦ Стекло Волны`):
 * - Validates Android 13+ `<monochrome>` masks via [isValidMonochromeMask], rejecting buggy opaque background layers
 *   (`Магнит`, `ЕМИАС.ИНФО`).
 * - Inflates drawables with device [Resources] density, boosts fixed-gravity centered vector layers on `Canvas`,
 *   and normalizes optical glyph bounding boxes via [computeNormalizedDstBox] (`Диск`, `drivee`, `CDEK`).
 * - Strips both wide drop-shadows and high-alpha semi-transparent dark radial vignettes (`Уралсиб`) via
 *   [stripDropShadowHalo], un-compositing dark-fringed white emblem edges.
 * - Preserves floating colored badge emblems in Tier 2 (`VK Видео` layered play badge) while dissolving white/neutral
 *   wrapper sub-plates (`CapCut`, `Цифра банк`, `МегаФон`) and 2D planar-gradient brand plates (`Rutor`, `Инструменты`,
 *   `ВсеИнструменты`, `АЗС Роснефть`, `Мой АШАН`) with an adaptive contrast gate ignoring faint background bokeh/snowflakes.
 * - Enforces figure-ground polarity (`medianLum`) in [harmonizeForegroundPixels] so white-dominant glyphs (`Инструменты`,
 *   `ВсеИнструменты`) map to solid high-contrast Cobalt Blue in Light Mode instead of white-on-white outlines, while dense
 *   filled badges (`VK Видео`, `Часы`, `CDEK`) retain crisp ice-white inner cutouts.
 * - Harmonizes Tier-3 full-bleed 3D/illustrative artwork via continuous Linear RGB Atmospheric Glass Wash (zero hue-wheel
 *   branch-cut tearing) with pre-masked OEM squircle corner-bleed cropping (`isPreMaskedSquircleTile`).
 */
object VolnaGlassIconSynthesizer {

    fun computeFrostedIconPalette(accent: Color, isDark: Boolean): FrostedIconPalette {
        val glyphAccent = resolveAdaptiveAccent(accent.copy(alpha = 1f), isDarkSurface = isDark)
        return if (isDark) {
            val topPlate = mixColor(Color(0xFF1B2333), glyphAccent, 0.24f)
            val bottomPlate = mixColor(Color(0xFF0D111A), glyphAccent, 0.12f)
            val glow = mixColor(glyphAccent, Color.White, 0.35f).copy(alpha = 0.24f)
            val rim = glyphAccent.copy(alpha = 0.42f)
            val primaryGlyph = mixColor(glyphAccent, Color.White, 0.22f)
            val secondaryGlyph = mixColor(glyphAccent, Color(0xFF090D16), 0.46f)
            val brightDetail = mixColor(glyphAccent, Color.White, 0.80f)
            FrostedIconPalette(
                topPlateArgb = topPlate.toArgb(),
                bottomPlateArgb = bottomPlate.toArgb(),
                specularGlowArgb = glow.toArgb(),
                rimBorderArgb = rim.toArgb(),
                primaryGlyphArgb = primaryGlyph.toArgb(),
                secondaryGlyphArgb = secondaryGlyph.toArgb(),
                brightDetailArgb = brightDetail.toArgb(),
                isDark = true,
            )
        } else {
            val topPlate = mixColor(Color(0xFFF9FBFF), glyphAccent, 0.08f)
            val bottomPlate = mixColor(Color(0xFFE6EEFC), glyphAccent, 0.19f)
            val glow = Color.White.copy(alpha = 0.68f)
            val rim = glyphAccent.copy(alpha = 0.34f)
            val primaryGlyph = glyphAccent
            val secondaryGlyph = mixColor(glyphAccent, Color.White, 0.34f)
            val brightDetail = mixColor(glyphAccent, Color.White, 0.88f)
            FrostedIconPalette(
                topPlateArgb = topPlate.toArgb(),
                bottomPlateArgb = bottomPlate.toArgb(),
                specularGlowArgb = glow.toArgb(),
                rimBorderArgb = rim.toArgb(),
                primaryGlyphArgb = primaryGlyph.toArgb(),
                secondaryGlyphArgb = secondaryGlyph.toArgb(),
                brightDetailArgb = brightDetail.toArgb(),
                isDark = false,
            )
        }
    }

    /**
     * Validates an Android 13+ `<monochrome>` layer before alpha tinting:
     * Rejects broken full-bleed opaque plates (`opaqueRatio > 0.58f` or non-transparent perimeter)
     * and empty layers so apps like `Магнит` / `ЕМИАС.ИНФО` never turn into solid blue squares.
     */
    fun isValidMonochromeMask(pixels: IntArray, width: Int, height: Int): Boolean {
        if (width <= 4 || height <= 4 || pixels.size < width * height) return false
        val marginX = max(1, (width * 0.10f).toInt())
        val marginY = max(1, (height * 0.10f).toInt())
        var borderTotal = 0
        var borderTransparent = 0
        var opaqueCount = 0
        var visibleCount = 0

        for (y in 0 until height) {
            val row = y * width
            val inBY = y < marginY || y >= height - marginY
            for (x in 0 until width) {
                val a = (pixels[row + x] ushr 24) and 0xFF
                if (inBY || x < marginX || x >= width - marginX) {
                    borderTotal++
                    if (a < 48) borderTransparent++
                }
                if (a >= 48) visibleCount++
                if (a >= 180) opaqueCount++
            }
        }
        val total = width * height
        if (borderTotal == 0 || visibleCount < 8) return false
        val borderTransRatio = borderTransparent.toFloat() / borderTotal.toFloat()
        val opaqueRatio = opaqueCount.toFloat() / total.toFloat()
        val visibleRatio = visibleCount.toFloat() / total.toFloat()
        return borderTransRatio >= 0.62f && opaqueRatio <= 0.58f && visibleRatio in 0.001f..0.64f
    }

    /**
     * Detects whether a rendered foreground layer is an isolated silhouette/logo (transparent perimeter)
     * rather than an opaque edge-to-edge square bitmap.
     */
    fun hasTransparentSilhouette(pixels: IntArray, width: Int, height: Int): Boolean {
        if (width <= 4 || height <= 4 || pixels.size < width * height) return false
        val marginX = max(1, (width * 0.13f).toInt())
        val marginY = max(1, (height * 0.13f).toInt())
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
        return transparentBorderRatio >= 0.36f && visibleInteriorRatio >= 0.003f
    }

    /**
     * Detects OEM / MIUI / HyperOS pre-masked squircle or rounded-square icon tiles (`fillDensity >= 0.84` inside
     * a near-square bounding box with opaque straight mid-edges) so both System Original mode and Glass Tier-3
     * can crop away the OEM outer margin & squircle corners to fill Volna's tile 100% flush.
     */
    fun detectPreMaskedSquircleTileBounds(pixels: IntArray, width: Int, height: Int): GlyphContentBounds? {
        val b = measureGlyphBounds(pixels, width, height, alphaThreshold = 48) ?: return null
        if (b.maxSpan < (min(width, height) * 0.62f).toInt()) return null
        val aspect = b.width.toFloat() / b.height.toFloat()
        if (aspect !in 0.88f..1.14f) return null

        var opaqueCount = 0
        for (y in b.minY..b.maxY) {
            val row = y * width
            for (x in b.minX..b.maxX) {
                if (((pixels[row + x] ushr 24) and 0xFF) >= 180) opaqueCount++
            }
        }
        val fillDensity = opaqueCount.toFloat() / (b.width * b.height).coerceAtLeast(1).toFloat()
        // Circle has pi/4 = 0.7854 fill density; squircles & rounded squares (r <= 38%) have >= 0.855!
        if (fillDensity < 0.845f) return null
        return b
    }

    /**
     * Computes a source crop `Rect` inset by `3.8%` inside a pre-masked OEM squircle's bounds so
     * OEM outer grey rims (`Alot Pro`, `VK`) and transparent corner triangles (`АЗС Роснефть`, `Rutor`, `Инструменты`)
     * vanish completely inside Volna's `~30.5%` rounded-square tile.
     */
    fun computeFlushSquircleCropRect(bounds: GlyphContentBounds, srcWidth: Int, srcHeight: Int): Rect {
        val insetX = (bounds.width * 0.038f).roundToInt()
        val insetY = (bounds.height * 0.038f).roundToInt()
        val l = (bounds.minX + insetX).coerceIn(0, srcWidth - 2)
        val t = (bounds.minY + insetY).coerceIn(0, srcHeight - 2)
        val r = (bounds.maxX + 1 - insetX).coerceIn(l + 1, srcWidth)
        val b = (bounds.maxY + 1 - insetY).coerceIn(t + 1, srcHeight)
        return Rect(l, t, r, b)
    }

    /**
     * Strips both soft outer drop-shadows (`alpha <= 120`) AND semi-transparent dark radial shadow vignettes
     * up to `alpha = 242` behind bright/colored emblems (`Уралсиб`), un-compositing dark-fringed emblem edges
     * so drop shadows never turn into blurry blue clouds.
     */
    fun stripDropShadowHalo(pixels: IntArray, width: Int, height: Int): IntArray {
        val minCore = max(10, (width * height * 0.015f).toInt())
        var opaqueCoreCount = 0
        var brightOpaqueCoreCount = 0
        var softHaloCount = 0
        var semiTransDarkShadowCount = 0

        for (px in pixels) {
            val a = (px ushr 24) and 0xFF
            if (a == 0) continue
            val r = (px ushr 16) and 0xFF
            val g = (px ushr 8) and 0xFF
            val b = px and 0xFF
            val maxC = max(r, max(g, b))
            val minC = min(r, min(g, b))
            val lum = (0.2126f * r + 0.7152f * g + 0.0722f * b) / 255f
            val sat = if (maxC == 0) 0f else (maxC - minC).toFloat() / maxC.toFloat()

            if (a >= 210) {
                opaqueCoreCount++
                if (a >= 236 && (lum >= 0.30f || sat >= 0.32f)) {
                    brightOpaqueCoreCount++
                }
            }
            if (a in 10..146) softHaloCount++
            if (a in 10..242 && lum <= 0.18f && sat <= 0.25f) {
                semiTransDarkShadowCount++
            }
        }

        val hasDarkVignetteBehindBrightGlyph =
            brightOpaqueCoreCount >= minCore && semiTransDarkShadowCount >= (brightOpaqueCoreCount * 0.22f).toInt()
        val hasGenericSoftAlphaHalo =
            opaqueCoreCount >= minCore && softHaloCount >= (opaqueCoreCount * 0.26f).toInt()

        if (!hasDarkVignetteBehindBrightGlyph && !hasGenericSoftAlphaHalo) {
            return pixels
        }

        val out = IntArray(pixels.size)
        for (i in pixels.indices) {
            val px = pixels[i]
            val a = (px ushr 24) and 0xFF
            if (a == 0) continue
            val r = (px ushr 16) and 0xFF
            val g = (px ushr 8) and 0xFF
            val b = px and 0xFF

            if (hasDarkVignetteBehindBrightGlyph) {
                val maxC = max(r, max(g, b))
                val minC = min(r, min(g, b))
                val lum = (0.2126f * r + 0.7152f * g + 0.0722f * b) / 255f
                val sat = if (maxC == 0) 0f else (maxC - minC).toFloat() / maxC.toFloat()

                // Semi-transparent achromatic dark shadow/vignette pixel (all the way up to alpha = 242!)
                if (a <= 242 && lum <= 0.18f && sat <= 0.25f) {
                    out[i] = 0
                    continue
                }
                // Boundary pixel where a white/bright glyph edge was pre-composited over the black radial shadow
                if (sat <= 0.22f && lum < 0.72f) {
                    val cleanFactor = ((lum - 0.18f) / 0.54f).coerceIn(0f, 1f)
                    val cleanA = (cleanFactor * a).roundToInt().coerceIn(0, 255)
                    out[i] = if (cleanA < 28) 0 else (cleanA shl 24) or 0x00FFFFFF
                    continue
                }
            }

            if (hasGenericSoftAlphaHalo) {
                if (a <= 118) {
                    out[i] = 0
                } else if (a >= 224) {
                    out[i] = px
                } else {
                    val cleanA = (((a - 118) * 255) / 106).coerceIn(0, 255)
                    out[i] = (cleanA shl 24) or (px and 0x00FFFFFF)
                }
            } else {
                out[i] = px
            }
        }
        return out
    }

    /**
     * Measures the tight bounding box of visible glyph pixels (`alpha >= alphaThreshold`).
     */
    fun measureGlyphBounds(pixels: IntArray, width: Int, height: Int, alphaThreshold: Int = 64): GlyphContentBounds? {
        if (width <= 0 || height <= 0 || pixels.size < width * height) return null
        var minX = width
        var minY = height
        var maxX = -1
        var maxY = -1
        var count = 0
        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                val a = (pixels[row + x] ushr 24) and 0xFF
                if (a >= alphaThreshold) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                    count++
                }
            }
        }
        if (maxX < minX || maxY < minY || count == 0) return null
        return GlyphContentBounds(minX, minY, maxX, maxY, count)
    }

    /**
     * Pure-Kotlin destination bounding box on a `dstSize × dstSize` tile:
     * - Microscopic centered vectors (`Диск`) scale up cleanly to `52%` of the tile.
     * - Oversized edge-bleeding logos (`drivee`, `CDEK`) settle comfortably at `61%` of the tile.
     */
    fun computeNormalizedDstBox(bounds: GlyphContentBounds, srcSize: Int, dstSize: Int): NormalizedGlyphBox {
        val safeSrc = srcSize.coerceAtLeast(1).toFloat()
        val safeDst = dstSize.coerceAtLeast(1).toFloat()
        val spanFrac = bounds.maxSpan.toFloat() / safeSrc
        val desiredFrac = when {
            spanFrac < 0.44f -> 0.52f
            spanFrac > 0.64f -> 0.61f
            else -> spanFrac
        }
        val scale = (desiredFrac * safeDst) / bounds.maxSpan.toFloat().coerceAtLeast(1f)
        val drawW = bounds.width * scale
        val drawH = bounds.height * scale
        val left = (safeDst - drawW) * 0.5f
        val top = (safeDst - drawH) * 0.5f
        return NormalizedGlyphBox(left = left, top = top, right = left + drawW, bottom = top + drawH)
    }

    /**
     * Extracts a clean inner brand symbol from a flat, promo-ribbon (`CapCut 2027`), or smooth 2D planar-gradient
     * (`Rutor`, `Инструменты`, `ВсеИнструменты`, `АЗС Роснефть`, `Мой АШАН`, `Магнит`, `ЕМИАС`) square/squircle plate:
     * - When [allowColoredSubPlate] is `false` (floating Tier-2 foreground `< 74%` of `workSize`), ONLY white/light-neutral
     *   wrapper cards (`CapCut`, `Цифра банк`, `МегаФон`) are dissolved — preserving colored shaped badges like `VK Видео`!
     * - Uses an adaptive contrast gate `max(0.16f, peakDist * 0.34f)` so faint decorative background bokeh/snowflakes
     *   (`ВсеИнструменты`, `АЗС Роснефть`, `RuStore`) vanish while clean logos extract crisply.
     */
    fun extractGlyphFromUniformPlate(
        pixels: IntArray,
        width: Int,
        height: Int,
        allowColoredSubPlate: Boolean = true,
    ): IntArray? {
        val bounds = measureGlyphBounds(pixels, width, height, alphaThreshold = 170) ?: return null
        if (bounds.width < (width * 0.36f).toInt() || bounds.height < (height * 0.36f).toInt()) return null

        val bboxArea = (bounds.width * bounds.height).coerceAtLeast(1)
        var opaqueInBbox = 0
        for (y in bounds.minY..bounds.maxY) {
            val row = y * width
            for (x in bounds.minX..bounds.maxX) {
                if (((pixels[row + x] ushr 24) and 0xFF) >= 170) opaqueInBbox++
            }
        }
        val fillDensity = opaqueInBbox.toFloat() / bboxArea.toFloat()
        if (fillDensity < 0.72f) return null

        val edgeInsetX = max(2, (bounds.width * 0.06f).roundToInt())
        val edgeInsetY = max(2, (bounds.height * 0.06f).roundToInt())
        val topY = (bounds.minY + edgeInsetY).coerceIn(bounds.minY, bounds.maxY)
        val botY = (bounds.maxY - edgeInsetY).coerceIn(topY, bounds.maxY)
        val leftX = (bounds.minX + edgeInsetX).coerceIn(bounds.minX, bounds.maxX)
        val rightX = (bounds.maxX - edgeInsetX).coerceIn(leftX, bounds.maxX)

        val midX0 = (bounds.minX + bounds.width * 0.24f).roundToInt().coerceIn(leftX, rightX)
        val midX1 = (bounds.minX + bounds.width * 0.76f).roundToInt().coerceIn(midX0, rightX)
        val midY0 = (bounds.minY + bounds.height * 0.24f).roundToInt().coerceIn(topY, botY)
        val midY1 = (bounds.minY + bounds.height * 0.76f).roundToInt().coerceIn(midY0, botY)
        if (midX1 - midX0 < 3 || midY1 - midY0 < 3) return null

        val topSamples = ArrayList<Int>(midX1 - midX0 + 2)
        val botSamples = ArrayList<Int>(midX1 - midX0 + 2)
        for (x in midX0..midX1) {
            val pt = pixels[topY * width + x]
            if (((pt ushr 24) and 0xFF) >= 195) topSamples.add(pt)
            val pb = pixels[botY * width + x]
            if (((pb ushr 24) and 0xFF) >= 195) botSamples.add(pb)
        }
        val leftSamples = ArrayList<Int>(midY1 - midY0 + 2)
        val rightSamples = ArrayList<Int>(midY1 - midY0 + 2)
        for (y in midY0..midY1) {
            val pl = pixels[y * width + leftX]
            if (((pl ushr 24) and 0xFF) >= 195) leftSamples.add(pl)
            val pr = pixels[y * width + rightX]
            if (((pr ushr 24) and 0xFF) >= 195) rightSamples.add(pr)
        }
        if (topSamples.size < 3 || leftSamples.size < 3 || rightSamples.size < 3) return null

        val topBg = medianRgb(topSamples)
        val leftBg = medianRgb(leftSamples)
        val rightBg = medianRgb(rightSamples)
        val botBg = if (botSamples.size >= 3) medianRgb(botSamples) else topBg

        // Case A: 3+ sides agree on a single flat plate color (handles `CapCut` white plate with blue `2027` bottom ribbon)
        val sides = listOf(topBg, leftBg, rightBg, botBg)
        var consensusFlatBg: FloatArray? = null
        for (candidate in sides) {
            val agreeing = sides.count { rgbDistance(candidate, it) <= 0.13f }
            if (agreeing >= 3) {
                consensusFlatBg = candidate
                break
            }
        }

        // Case B: Smooth 2D planar brand gradient (vertical, horizontal, or diagonal — e.g. `Rutor` orange-to-gold!)
        val spanX = (rightX - leftX).coerceAtLeast(1).toFloat()
        val spanY = (botY - topY).coerceAtLeast(1).toFloat()
        val centerBg = floatArrayOf(
            0.25f * (topBg[0] + botBg[0] + leftBg[0] + rightBg[0]),
            0.25f * (topBg[1] + botBg[1] + leftBg[1] + rightBg[1]),
            0.25f * (topBg[2] + botBg[2] + leftBg[2] + rightBg[2]),
        )
        val gradDx = floatArrayOf(rightBg[0] - leftBg[0], rightBg[1] - leftBg[1], rightBg[2] - leftBg[2])
        val gradDy = floatArrayOf(botBg[0] - topBg[0], botBg[1] - topBg[1], botBg[2] - topBg[2])

        val isPlanarGradient = if (consensusFlatBg == null) {
            rgbDistance(leftBg, rightBg) <= 0.54f && rgbDistance(topBg, botBg) <= 0.54f
        } else {
            false
        }
        if (consensusFlatBg == null && !isPlanarGradient) return null

        // Check whether floating Tier-2 sub-plate is a colored emblem (`VK Видео`) vs a white/light-neutral wrapper card!
        if (!allowColoredSubPlate && bounds.maxSpan < (min(width, height) * 0.74f).toInt()) {
            val refBg = consensusFlatBg ?: centerBg
            val hsl = rgbToHslLocal(refBg[0].coerceIn(0f, 1f), refBg[1].coerceIn(0f, 1f), refBg[2].coerceIn(0f, 1f))
            val isNeutralLightWrapper = hsl[1] <= 0.16f && hsl[2] >= 0.78f
            if (!isNeutralLightWrapper) return null
        }

        fun expectedBgAt(x: Int, y: Int): FloatArray {
            consensusFlatBg?.let { return it }
            val u = ((x - leftX).toFloat() / spanX).coerceIn(-0.1f, 1.1f) - 0.5f
            val v = ((y - topY).toFloat() / spanY).coerceIn(-0.1f, 1.1f) - 0.5f
            return floatArrayOf(
                (centerBg[0] + gradDx[0] * u + gradDy[0] * v).coerceIn(0f, 1f),
                (centerBg[1] + gradDx[1] * u + gradDy[1] * v).coerceIn(0f, 1f),
                (centerBg[2] + gradDx[2] * u + gradDy[2] * v).coerceIn(0f, 1f),
            )
        }

        // Verify >= 68% of the mid-edge perimeter pixels actually fit expectedBgAt(x, y) (rejects split art like `Драйв` & marble `INSNC`)
        var edgeTotal = 0
        var edgeMatching = 0
        for (x in midX0..midX1) {
            val pt = pixels[topY * width + x]
            if (((pt ushr 24) and 0xFF) >= 195) {
                edgeTotal++
                if (rgbDistancePx(pt, expectedBgAt(x, topY)) <= 0.15f) edgeMatching++
            }
            if (consensusFlatBg == null) {
                val pb = pixels[botY * width + x]
                if (((pb ushr 24) and 0xFF) >= 195) {
                    edgeTotal++
                    if (rgbDistancePx(pb, expectedBgAt(x, botY)) <= 0.15f) edgeMatching++
                }
            }
        }
        for (y in midY0..midY1) {
            for (rx in intArrayOf(leftX, rightX)) {
                val px = pixels[y * width + rx]
                if (((px ushr 24) and 0xFF) >= 195) {
                    edgeTotal++
                    if (rgbDistancePx(px, expectedBgAt(rx, y)) <= 0.15f) edgeMatching++
                }
            }
        }
        if (edgeTotal < 10 || (edgeMatching.toFloat() / edgeTotal.toFloat()) < 0.68f) return null

        val rimRadius = max(2, (min(width, height) * 0.036f).roundToInt())
        fun isStrictlyInteriorToPlate(cx: Int, cy: Int): Boolean {
            if (cx < 2 || cx >= width - 2 || cy < 2 || cy >= height - 2) return false
            val yStart = max(0, cy - rimRadius)
            val yEnd = min(height - 1, cy + rimRadius)
            val xStart = max(0, cx - rimRadius)
            val xEnd = min(width - 1, cx + rimRadius)
            for (ny in yStart..yEnd) {
                val rOff = ny * width
                for (nx in xStart..xEnd) {
                    if (((pixels[rOff + nx] ushr 24) and 0xFF) < 205) return false
                }
            }
            return true
        }

        // Pass 1: find 98th-percentile-like peak interior symbol contrast so decorative bokeh/snowflakes (`ВсеИнструменты`, `АЗС Роснефть`) get filtered out!
        val distSamples = ArrayList<Float>(bboxArea / 4)
        for (y in bounds.minY..bounds.maxY step 2) {
            val row = y * width
            for (x in bounds.minX..bounds.maxX step 2) {
                val px = pixels[row + x]
                if (((px ushr 24) and 0xFF) >= 210 && isStrictlyInteriorToPlate(x, y)) {
                    val d = rgbDistancePx(px, expectedBgAt(x, y))
                    if (d > 0.14f) distSamples.add(d)
                }
            }
        }
        if (distSamples.size < 4) return null
        distSamples.sort()
        val p92Dist = distSamples[((distSamples.size - 1) * 0.92f).toInt()]
        val distGate = max(0.15f, p92Dist * 0.34f)
        val featherSpan = max(0.14f, p92Dist * 0.22f)

        val extracted = IntArray(pixels.size)
        var strongMarkPixels = 0
        for (y in bounds.minY..bounds.maxY) {
            val row = y * width
            for (x in bounds.minX..bounds.maxX) {
                val px = pixels[row + x]
                val origA = (px ushr 24) and 0xFF
                if (origA < 205) continue
                val dist = rgbDistancePx(px, expectedBgAt(x, y))
                if (dist > distGate && isStrictlyInteriorToPlate(x, y)) {
                    val normA = (((dist - distGate) / featherSpan).coerceIn(0f, 1f) * origA).roundToInt().coerceIn(0, 255)
                    if (normA >= 28) {
                        extracted[row + x] = (normA shl 24) or (px and 0x00FFFFFF)
                        if (normA >= 140) strongMarkPixels++
                    }
                }
            }
        }

        val markRatio = strongMarkPixels.toFloat() / bboxArea.toFloat()
        if (markRatio !in 0.010f..0.64f) return null
        return extracted
    }

    /**
     * Maps an isolated foreground logo's pixels into Volna's high-contrast frosted accent duotone with
     * automatic figure-ground polarity alignment:
     * - Single-tone flat glyphs map directly to [FrostedIconPalette.primaryGlyphArgb].
     * - White-dominant multi-tone glyphs (`Инструменты`, `ВсеИнструменты`, `Ростелеком`, `Умный Дом` where `medianLum >= 0.52`)
     *   flip polarity in Light Mode so the white hero shape renders in solid high-contrast Cobalt Blue (never white-on-white!),
     *   while secondary details render in vivid medium-sky blue.
     * - Dark/color-dominant dense badges (`VK Видео`, `Часы`, `CDEK`) render the badge body in rich Cobalt/Sapphire and
     *   inner cutouts (play triangle, clock hands) in crisp ice-white [FrostedIconPalette.brightDetailArgb].
     */
    fun harmonizeForegroundPixels(pixels: IntArray, palette: FrostedIconPalette): IntArray {
        val out = IntArray(pixels.size)
        var minLum = 1f
        var maxLum = 0f
        var visibleCount = 0
        val lumHist = IntArray(32)

        for (px in pixels) {
            val a = (px ushr 24) and 0xFF
            if (a >= 64) {
                val lum = pixelPerceptualLum(px)
                if (lum < minLum) minLum = lum
                if (lum > maxLum) maxLum = lum
                val bin = (lum * 31f).roundToInt().coerceIn(0, 31)
                lumHist[bin]++
                visibleCount++
            }
        }
        if (visibleCount == 0) return out

        val lumSpan = maxLum - minLum
        val pR = (palette.primaryGlyphArgb ushr 16) and 0xFF
        val pG = (palette.primaryGlyphArgb ushr 8) and 0xFF
        val pB = palette.primaryGlyphArgb and 0xFF

        if (lumSpan < 0.18f) {
            for (i in pixels.indices) {
                val a = (pixels[i] ushr 24) and 0xFF
                out[i] = if (a == 0) 0 else (a shl 24) or (pR shl 16) or (pG shl 8) or pB
            }
            return out
        }

        // Compute median luminance of visible pixels to know whether the hero glyph is white-dominant (`Инструменты`, `ВсеИнструменты`)
        // or dark/color-dominant (`Alot Pro`, `Часы`, `VK Видео`, `CDEK`)!
        var acc = 0
        val half = visibleCount / 2
        var medianBin = 0
        for (b in 0..31) {
            acc += lumHist[b]
            if (acc >= half) {
                medianBin = b
                break
            }
        }
        val medianLum = medianBin / 31f
        val coverage = visibleCount.toFloat() / pixels.size.coerceAtLeast(1).toFloat()
        val isDenseBadge = coverage >= 0.22f
        val isWhiteDominant = medianLum >= 0.54f

        // Pole at t=0 (minLum) and Pole at t=1 (maxLum):
        val poleAtMin: Int
        val poleAtMax: Int

        if (palette.isDark) {
            if (isDenseBadge && !isWhiteDominant) {
                // Dark/colored filled badge (`Часы`, `VK Видео`, `CDEK`) on dark glass -> deep sapphire badge + crisp ice-white hands/play
                poleAtMin = palette.secondaryGlyphArgb
                poleAtMax = palette.brightDetailArgb
            } else if (!isWhiteDominant) {
                // Dark-dominant open logo (`Alot Pro` black text + mint pin) on dark glass -> flip so black text becomes bright primary!
                poleAtMin = palette.primaryGlyphArgb
                poleAtMax = darkenArgb(palette.primaryGlyphArgb, 0.30f)
            } else {
                // White-dominant logo (`Инструменты`, `ВсеИнструменты`) on dark glass -> bright primary hero + medium sapphire detail
                poleAtMin = darkenArgb(palette.primaryGlyphArgb, 0.32f)
                poleAtMax = palette.primaryGlyphArgb
            }
        } else {
            // Light Mode (bright frosted quartz plate): EVERY open glyph pixel must stay clearly visible against white!
            val richCobalt = darkenArgb(palette.primaryGlyphArgb, 0.10f)
            val vividSky = lightenArgb(palette.primaryGlyphArgb, 0.34f)
            if (isDenseBadge && !isWhiteDominant) {
                // Filled dark/colored badge (`Часы` dial, `VK Видео` squircle, `CDEK` ball) -> rich cobalt badge + crisp ice-white inner cutout!
                poleAtMin = darkenArgb(palette.primaryGlyphArgb, 0.22f)
                poleAtMax = palette.brightDetailArgb
            } else if (isWhiteDominant) {
                // White-dominant hero (`Инструменты` white toolbox, `ВсеИнструменты` white `Ви`, `Ростелеком`, `Умный Дом`) ->
                // FLIP figure-ground polarity so white hero (`t=1`) renders in rich high-contrast Cobalt Blue!
                poleAtMin = vividSky
                poleAtMax = richCobalt
            } else {
                // Dark/color-dominant open glyph (`Alot Pro`, `Авито`, `Ассистент`) -> dark ink in rich Cobalt, bright accents in vivid Sky!
                poleAtMin = richCobalt
                poleAtMax = vividSky
            }
        }

        val dR = (poleAtMin ushr 16) and 0xFF
        val dG = (poleAtMin ushr 8) and 0xFF
        val dB = poleAtMin and 0xFF
        val lR = (poleAtMax ushr 16) and 0xFF
        val lG = (poleAtMax ushr 8) and 0xFF
        val lB = poleAtMax and 0xFF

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
     * Harmonizes full-bleed 3D / multi-hue artwork (`Дневник МЭШ`, `Драйв`, `INSNC`, games) via a continuous
     * **Linear RGB Atmospheric Glass Wash** (soft `28%` chroma calm + `24%` luminance-scaled RGB glass tint).
     * Never uses circular HSL hue rotation, completely eliminating antipodal magenta/neon-green hue tearing (`Rutor`).
     */
    fun harmonizeFramedArtworkPixels(pixels: IntArray, accent: Color, isDark: Boolean): IntArray {
        val target = resolveAdaptiveAccent(accent.copy(alpha = 1f), isDarkSurface = isDark)
        val tR = target.red
        val tG = target.green
        val tB = target.blue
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
            val lum = (0.2126f * r + 0.7152f * g + 0.0722f * b).coerceIn(0f, 1f)

            // 1. Calm harsh primary saturation slightly toward perceptual luminance
            val calmR = r * 0.72f + lum * 0.28f
            val calmG = g * 0.72f + lum * 0.28f
            val calmB = b * 0.72f + lum * 0.28f

            // 2. Continuous linear RGB glass wash scaled by pixel luminance (zero hue-wheel branch cuts!)
            val tintScale = (0.28f + 0.82f * lum).coerceIn(0.18f, 1.08f)
            val washR = (calmR * 0.76f + (tR * tintScale).coerceIn(0f, 1f) * 0.24f).coerceIn(0f, 1f)
            val washG = (calmG * 0.76f + (tG * tintScale).coerceIn(0f, 1f) * 0.24f).coerceIn(0f, 1f)
            val washB = (calmB * 0.76f + (tB * tintScale).coerceIn(0f, 1f) * 0.24f).coerceIn(0f, 1f)

            val ir = (washR * 255f).roundToInt().coerceIn(0, 255)
            val ig = (washG * 255f).roundToInt().coerceIn(0, 255)
            val ib = (washB * 255f).roundToInt().coerceIn(0, 255)
            out[i] = (a shl 24) or (ir shl 16) or (ig shl 8) or ib
        }
        return out
    }

    fun synthesizeIcon(
        drawable: Drawable,
        sizePx: Int,
        accent: Color,
        isDark: Boolean,
        resources: Resources? = null,
    ): Bitmap {
        val safeSize = sizePx.coerceAtLeast(16)
        val workSize = max(safeSize, 128)
        val palette = computeFrostedIconPalette(accent, isDark)
        val out = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        drawFrostedPlate(canvas, safeSize.toFloat(), palette)

        fun drawNormalizedHarmonizedGlyph(rawPixels: IntArray, isMonochromeMask: Boolean): Boolean {
            val deHaloed = if (isMonochromeMask) rawPixels else stripDropShadowHalo(rawPixels, workSize, workSize)
            val bounds = measureGlyphBounds(deHaloed, workSize, workSize, alphaThreshold = 56) ?: return false
            val colored = if (isMonochromeMask) {
                val pR = (palette.primaryGlyphArgb ushr 16) and 0xFF
                val pG = (palette.primaryGlyphArgb ushr 8) and 0xFF
                val pB = palette.primaryGlyphArgb and 0xFF
                IntArray(deHaloed.size) { i ->
                    val a = (deHaloed[i] ushr 24) and 0xFF
                    if (a == 0) 0 else (a shl 24) or (pR shl 16) or (pG shl 8) or pB
                }
            } else {
                harmonizeForegroundPixels(deHaloed, palette)
            }
            val glyphBmp = Bitmap.createBitmap(colored, workSize, workSize, Bitmap.Config.ARGB_8888)
            val srcRect = Rect(bounds.minX, bounds.minY, bounds.maxX + 1, bounds.maxY + 1)
            val dstBox = computeNormalizedDstBox(bounds, workSize, safeSize)
            val dstRect = RectF(dstBox.left, dstBox.top, dstBox.right, dstBox.bottom)
            canvas.drawBitmap(glyphBmp, srcRect, dstRect, paint)
            return true
        }

        // Tier 1: Validated Android 13+ AdaptiveIconDrawable <monochrome> layer
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && drawable is AdaptiveIconDrawable) {
            val mono = drawable.monochrome
            if (mono != null) {
                val monoPx = renderLayerToPixels(mono, workSize, insetFraction = 0.20f, resources = resources)
                if (isValidMonochromeMask(monoPx, workSize, workSize)) {
                    if (drawNormalizedHarmonizedGlyph(monoPx, isMonochromeMask = true)) {
                        return out
                    }
                }
            }
        }

        // Tier 2: AdaptiveIconDrawable foreground -> dissolve white/neutral wrapper sub-plates (`CapCut`, `Цифра банк`, `МегаФон`)
        // or large full-bleed plates (`Clot Wallet`, `Дом`, `EnerGO`), while keeping floating colored badges (`VK Видео`) intact!
        if (drawable is AdaptiveIconDrawable) {
            val fg = drawable.foreground
            if (fg != null) {
                val fgPx = renderLayerToPixels(fg, workSize, insetFraction = 0.21f, resources = resources)
                val unboxedFromFg = extractGlyphFromUniformPlate(
                    pixels = fgPx,
                    width = workSize,
                    height = workSize,
                    allowColoredSubPlate = false,
                )
                if (unboxedFromFg != null && drawNormalizedHarmonizedGlyph(unboxedFromFg, isMonochromeMask = false)) {
                    return out
                }
                if (hasTransparentSilhouette(fgPx, workSize, workSize)) {
                    if (drawNormalizedHarmonizedGlyph(fgPx, isMonochromeMask = false)) {
                        return out
                    }
                }
            }
        }

        // Tier 3: Full composite inspection -> extract inner logo from flat or 2D planar-gradient brand plates
        // (`Магнит`, `ЕМИАС.ИНФО`, `Мой АШАН`, `Инструменты`, `ВсеИнструменты`, `Rutor`, `АЗС Роснефть`),
        // else render 100% flush full-bleed harmonized artwork!
        val compositeBmp = Bitmap.createBitmap(workSize, workSize, Bitmap.Config.ARGB_8888)
        val compositeCanvas = Canvas(compositeBmp)
        if (drawable is AdaptiveIconDrawable) {
            val inset = (workSize * 0.23f).toInt()
            listOfNotNull(drawable.background, drawable.foreground).forEach { layer ->
                drawLayerSafely(layer, compositeCanvas, -inset, -inset, workSize + inset, workSize + inset, resources)
            }
        } else {
            drawLayerSafely(drawable, compositeCanvas, 0, 0, workSize, workSize, resources)
        }

        val compPx = IntArray(workSize * workSize)
        compositeBmp.getPixels(compPx, 0, workSize, 0, 0, workSize, workSize)

        val extractedFromBrandPlate = extractGlyphFromUniformPlate(
            pixels = compPx,
            width = workSize,
            height = workSize,
            allowColoredSubPlate = true,
        )
        if (extractedFromBrandPlate != null && drawNormalizedHarmonizedGlyph(extractedFromBrandPlate, isMonochromeMask = false)) {
            return out
        }

        // Free-form non-squircle legacy PNG silhouette (e.g. gear, mascot, circle): render as harmonized glyph!
        val preMaskedBounds = if (drawable !is AdaptiveIconDrawable) {
            detectPreMaskedSquircleTileBounds(compPx, workSize, workSize)
        } else {
            null
        }
        if (drawable !is AdaptiveIconDrawable && preMaskedBounds == null && hasTransparentSilhouette(compPx, workSize, workSize)) {
            if (drawNormalizedHarmonizedGlyph(compPx, isMonochromeMask = false)) {
                return out
            }
        }

        // True 3D / illustrative full-bleed icon (`Дневник МЭШ`, `Драйв`, `INSNC`, games):
        // crop OEM pre-masked squircle borders if present so all 4 corners sit 100% flush!
        val artPx = harmonizeFramedArtworkPixels(compPx, accent, isDark)
        val artBmp = Bitmap.createBitmap(artPx, workSize, workSize, Bitmap.Config.ARGB_8888)
        val srcCrop = preMaskedBounds?.let { computeFlushSquircleCropRect(it, workSize, workSize) }
        val fullDst = RectF(0f, 0f, safeSize.toFloat(), safeSize.toFloat())
        canvas.drawBitmap(artBmp, srcCrop, fullDst, paint)
        drawSubtleSpecularSheen(canvas, safeSize.toFloat(), palette)
        return out
    }

    private fun renderLayerToPixels(
        layer: Drawable,
        workSize: Int,
        insetFraction: Float,
        resources: Resources?,
    ): IntArray {
        val bmp = Bitmap.createBitmap(workSize, workSize, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val inset = (workSize * insetFraction).toInt()
        drawLayerSafely(layer, c, -inset, -inset, workSize + inset, workSize + inset, resources)
        val px = IntArray(workSize * workSize)
        bmp.getPixels(px, 0, workSize, 0, 0, workSize, workSize)

        val b = measureGlyphBounds(px, workSize, workSize, alphaThreshold = 48)
        if (b != null && b.maxSpan in 2..(workSize * 0.28f).toInt()) {
            val boost = ((workSize * 0.54f) / b.maxSpan.toFloat()).coerceIn(1.8f, 12f)
            val hiBmp = Bitmap.createBitmap(workSize, workSize, Bitmap.Config.ARGB_8888)
            val hiCanvas = Canvas(hiBmp)
            val cx = (b.minX + b.maxX) * 0.5f
            val cy = (b.minY + b.maxY) * 0.5f
            hiCanvas.save()
            hiCanvas.translate(workSize * 0.5f, workSize * 0.5f)
            hiCanvas.scale(boost, boost)
            hiCanvas.translate(-cx, -cy)
            drawLayerSafely(layer, hiCanvas, -inset, -inset, workSize + inset, workSize + inset, resources)
            hiCanvas.restore()
            val hiPx = IntArray(workSize * workSize)
            hiBmp.getPixels(hiPx, 0, workSize, 0, 0, workSize, workSize)
            val hiBounds = measureGlyphBounds(hiPx, workSize, workSize, alphaThreshold = 48)
            if (hiBounds != null && hiBounds.maxSpan > b.maxSpan) {
                return hiPx
            }
        }
        return px
    }

    private fun drawLayerSafely(
        layer: Drawable,
        canvas: Canvas,
        left: Int,
        top: Int,
        right: Int,
        bottom: Int,
        resources: Resources?,
    ) {
        val instance = runCatching {
            val cs = layer.constantState
            when {
                cs != null && resources != null -> cs.newDrawable(resources).mutate()
                cs != null -> cs.newDrawable().mutate()
                else -> null
            }
        }.getOrNull()

        if (instance != null) {
            val prev = Rect(instance.bounds)
            instance.setBounds(left, top, right, bottom)
            instance.colorFilter = null
            instance.draw(canvas)
            instance.bounds = prev
        } else {
            val prev = Rect(layer.bounds)
            layer.setBounds(left, top, right, bottom)
            layer.draw(canvas)
            layer.bounds = prev
        }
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
        drawSubtleSpecularSheen(canvas, sizeF, palette)
    }

    private fun drawSubtleSpecularSheen(canvas: Canvas, sizeF: Float, palette: FrostedIconPalette) {
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                sizeF * 0.24f,
                sizeF * 0.18f,
                sizeF * 0.78f,
                palette.specularGlowArgb,
                0x00000000,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, sizeF, sizeF, glowPaint)
    }

    private fun medianRgb(samples: List<Int>): FloatArray {
        val rs = FloatArray(samples.size)
        val gs = FloatArray(samples.size)
        val bs = FloatArray(samples.size)
        for (i in samples.indices) {
            val p = samples[i]
            rs[i] = ((p ushr 16) and 0xFF) / 255f
            gs[i] = ((p ushr 8) and 0xFF) / 255f
            bs[i] = (p and 0xFF) / 255f
        }
        rs.sort()
        gs.sort()
        bs.sort()
        val mid = samples.size / 2
        return floatArrayOf(rs[mid], gs[mid], bs[mid])
    }

    private fun rgbDistance(a: FloatArray, b: FloatArray): Float {
        val dr = a[0] - b[0]
        val dg = a[1] - b[1]
        val db = a[2] - b[2]
        return sqrt(dr * dr + dg * dg + db * db)
    }

    private fun rgbDistancePx(px: Int, bg: FloatArray): Float {
        val r = ((px ushr 16) and 0xFF) / 255f
        val g = ((px ushr 8) and 0xFF) / 255f
        val b = (px and 0xFF) / 255f
        val dr = r - bg[0]
        val dg = g - bg[1]
        val db = b - bg[2]
        return max(max(abs(dr), abs(dg)), max(abs(db), sqrt((dr * dr + dg * dg + db * db) / 3f)))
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
}
