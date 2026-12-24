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
import kotlin.math.pow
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
    /**
     * Verifies that a candidate glyph mask contains a genuine, coherent symbol in the central focal zone
     * rather than seasonal particle overlays (winter snowflakes + bottom snowbank in `Яндекс Go`) or
     * corner promo ribbons (`NEW`, `2027`) where the real brand graphic lives in `AdaptiveIconDrawable.background`.
     */
    fun hasCoherentCentralSymbol(pixels: IntArray, width: Int, height: Int, alphaThreshold: Int = 56): Boolean {
        if (width <= 8 || height <= 8 || pixels.size < width * height) return false
        val bounds = measureGlyphBounds(pixels, width, height, alphaThreshold) ?: return false

        val cx0 = (width * 0.22f).toInt().coerceIn(0, width - 1)
        val cx1 = (width * 0.78f).toInt().coerceIn(cx0 + 1, width - 1)
        val cy0 = (height * 0.22f).toInt().coerceIn(0, height - 1)
        // Exclude the bottom > 0.74 floor where adaptive-icon winter snowdrifts / promo banners sit
        val cy1 = (height * 0.74f).toInt().coerceIn(cy0 + 1, height - 1)
        val cw = (cx1 - cx0 + 1).coerceAtLeast(1)
        val ch = (cy1 - cy0 + 1).coerceAtLeast(1)
        val centralArea = cw * ch

        val bottomFloorStart = bounds.minY + (bounds.height * 0.72f).toInt()
        val topCeilingEnd = bounds.minY + (bounds.height * 0.28f).toInt()

        var totalVisible = 0
        var centralVisible = 0
        var bottomFloorVisible = 0
        var topCeilingVisible = 0
        var sumY = 0.0
        for (y in 0 until height) {
            val row = y * width
            val inCY = y in cy0..cy1
            for (x in 0 until width) {
                val a = (pixels[row + x] ushr 24) and 0xFF
                if (a >= alphaThreshold) {
                    totalVisible++
                    sumY += y.toDouble()
                    if (inCY && x in cx0..cx1) {
                        centralVisible++
                    }
                    if (y >= bottomFloorStart) bottomFloorVisible++
                    if (y <= topCeilingEnd) topCeilingVisible++
                }
            }
        }
        if (totalVisible < 8 || centralVisible < 4) return false

        // Reject edge/bottom-heavy snowdrifts or corner ribbons where > 70% of ink sits outside the central focal window
        val centralShare = centralVisible.toFloat() / totalVisible.toFloat()
        if (centralShare < 0.30f) return false

        val meanY = (sumY / totalVisible.toDouble()).toFloat()
        val comY = meanY / height.toFloat()
        if (comY !in 0.22f..0.74f) return false

        // Inside the glyph's own tight bounding box, seasonal snowglobe layers (`ЯндексGo` winter alias: bottom snowdrift
        // + 25 tiny snowflakes above it) have `bboxComY ~ 0.82` (> 0.73), whereas every real centered symbol/triangle sits <= 0.72!
        if (bounds.height >= (height * 0.24f).toInt()) {
            val bboxComY = (meanY - bounds.minY.toFloat()) / bounds.height.coerceAtLeast(1).toFloat()
            if (bboxComY !in 0.24f..0.73f) return false
        }

        fun inspectComponentsInRect(rx0: Int, ry0: Int, rx1: Int, ry1: Int): Pair<Int, Int> {
            val rw = (rx1 - rx0 + 1).coerceAtLeast(1)
            val rh = (ry1 - ry0 + 1).coerceAtLeast(1)
            if (rx1 < rx0 || ry1 < ry0) return 0 to 0
            val area = rw * rh
            val visited = BooleanArray(area)
            val queue = IntArray(area)
            var best = 0
            var count = 0
            for (ly in 0 until rh) {
                val gy = ry0 + ly
                for (lx in 0 until rw) {
                    val lIdx = ly * rw + lx
                    if (visited[lIdx]) continue
                    val gx = rx0 + lx
                    if (((pixels[gy * width + gx] ushr 24) and 0xFF) < alphaThreshold) {
                        visited[lIdx] = true
                        continue
                    }
                    count++
                    var head = 0
                    var tail = 0
                    queue[tail++] = lIdx
                    visited[lIdx] = true
                    var compSize = 0
                    while (head < tail) {
                        val cur = queue[head++]
                        compSize++
                        val curY = cur / rw
                        val curX = cur % rw
                        for (dy in -1..1) {
                            val ny = curY + dy
                            if (ny !in 0 until rh) continue
                            for (dx in -1..1) {
                                if (dx == 0 && dy == 0) continue
                                val nx = curX + dx
                                if (nx !in 0 until rw) continue
                                val nIdx = ny * rw + nx
                                if (!visited[nIdx]) {
                                    visited[nIdx] = true
                                    val ga = (pixels[(ry0 + ny) * width + (rx0 + nx)] ushr 24) and 0xFF
                                    if (ga >= alphaThreshold) {
                                        queue[tail++] = nIdx
                                    }
                                }
                            }
                        }
                    }
                    if (compSize > best) best = compSize
                }
            }
            return best to count
        }

        val minRequiredComp = max(6, (centralArea * 0.016f).toInt())
        val (largestCentral, _) = inspectComponentsInRect(cx0, cy0, cx1, cy1)
        if (largestCentral < minRequiredComp) return false

        // Topological floor-drift + particle-dust guard:
        // Preserves single connected arches/cups (`Π`, `U`, headphones) that have <= 2 connected legs,
        // while rejecting seasonal snowdrifts / confetti where >= 45% of ink sits on the floor/ceiling
        // AND the remaining 72% body fractures into >= 4 tiny disconnected particle islands!
        if (bounds.height >= (height * 0.24f).toInt()) {
            val bottomShare = bottomFloorVisible.toFloat() / totalVisible.toFloat()
            if (bottomShare >= 0.45f) {
                val upperBodyEnd = (bottomFloorStart - 1).coerceAtLeast(bounds.minY)
                val (upperMaxComp, upperIslands) = inspectComponentsInRect(bounds.minX, bounds.minY, bounds.maxX, upperBodyEnd)
                if (upperIslands >= 4 && upperMaxComp < minRequiredComp) return false
            }
            val topShare = topCeilingVisible.toFloat() / totalVisible.toFloat()
            if (topShare >= 0.45f) {
                val lowerBodyStart = (topCeilingEnd + 1).coerceAtMost(bounds.maxY)
                val (lowerMaxComp, lowerIslands) = inspectComponentsInRect(bounds.minX, lowerBodyStart, bounds.maxX, bounds.maxY)
                if (lowerIslands >= 4 && lowerMaxComp < minRequiredComp) return false
            }
        }
        return true
    }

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
        if (!(borderTransRatio >= 0.62f && opaqueRatio <= 0.58f && visibleRatio in 0.001f..0.64f)) {
            return false
        }
        return hasCoherentCentralSymbol(pixels, width, height, alphaThreshold = 48)
    }

    /**
     * Detects whether a rendered foreground layer is an isolated silhouette/logo or single-color floating badge
     * (transparent perimeter + coherent central symbol) rather than:
     * - an opaque edge-to-edge square bitmap,
     * - a seasonal particle/snowdrift overlay (`Яндекс Go` winter snow foreground), or
     * - a full-bleed multi-color split artwork card packed inside `foreground` (`Яндекс Go` Yellow/White/Black taxi card).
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
        if (!(transparentBorderRatio >= 0.36f && visibleInteriorRatio >= 0.003f)) return false
        if (!hasCoherentCentralSymbol(pixels, width, height, alphaThreshold = 48)) return false

        // If `foreground` is a dense near-square card/squircle (`fillDensity >= 0.82` and `span >= 54%`),
        // only allow it as a Tier-2 duotone badge if its outer perimeter is a single cohesive badge color
        // (`VK Видео` red play badge, `Часы` dial), NOT a multi-color split artwork square (`Яндекс Go` Yellow/White/Black)!
        val b = measureGlyphBounds(pixels, width, height, alphaThreshold = 160)
        if (b != null && b.width >= (width * 0.54f).toInt() && b.height >= (height * 0.54f).toInt()) {
            val aspect = b.width.toFloat() / b.height.toFloat()
            if (aspect in 0.84f..1.18f) {
                var opq = 0
                for (y in b.minY..b.maxY) {
                    val rOff = y * width
                    for (x in b.minX..b.maxX) {
                        if (((pixels[rOff + x] ushr 24) and 0xFF) >= 170) opq++
                    }
                }
                val fillD = opq.toFloat() / (b.width * b.height).coerceAtLeast(1).toFloat()
                if (fillD >= 0.82f) {
                    // Large >= 75% square card inside foreground belongs in Tier-3 flush artwork!
                    if (b.maxSpan >= (min(width, height) * 0.75f).toInt()) return false
                    val inX = max(2, (b.width * 0.08f).roundToInt())
                    val inY = max(2, (b.height * 0.08f).roundToInt())
                    val mx0 = (b.minX + b.width * 0.25f).roundToInt().coerceIn(b.minX, b.maxX)
                    val mx1 = (b.minX + b.width * 0.75f).roundToInt().coerceIn(mx0, b.maxX)
                    val my0 = (b.minY + b.height * 0.25f).roundToInt().coerceIn(b.minY, b.maxY)
                    val my1 = (b.minY + b.height * 0.75f).roundToInt().coerceIn(my0, b.maxY)
                    val ty = (b.minY + inY).coerceIn(b.minY, b.maxY)
                    val by = (b.maxY - inY).coerceIn(ty, b.maxY)
                    val lx = (b.minX + inX).coerceIn(b.minX, b.maxX)
                    val rx = (b.maxX - inX).coerceIn(lx, b.maxX)
                    val ts = (mx0..mx1).map { pixels[ty * width + it] }.filter { ((it ushr 24) and 0xFF) >= 180 }
                    val bs = (mx0..mx1).map { pixels[by * width + it] }.filter { ((it ushr 24) and 0xFF) >= 180 }
                    val ls = (my0..my1).map { pixels[it * width + lx] }.filter { ((it ushr 24) and 0xFF) >= 180 }
                    val rs = (my0..my1).map { pixels[it * width + rx] }.filter { ((it ushr 24) and 0xFF) >= 180 }
                    if (ts.size >= 2 && bs.size >= 2 && ls.size >= 2 && rs.size >= 2) {
                        val edges = listOf(medianRgb(ts), medianRgb(bs), medianRgb(ls), medianRgb(rs))
                        var maxPairDist = 0f
                        for (i in edges.indices) {
                            for (j in i + 1 until edges.size) {
                                maxPairDist = max(maxPairDist, rgbDistance(edges[i], edges[j]))
                            }
                        }
                        if (maxPairDist > 0.26f) return false
                    }
                }
            }
        }
        return true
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
                // Semi-transparent boundary pixel where a white/bright glyph edge was pre-composited over the black radial shadow
                if (a <= 242 && sat <= 0.22f && lum < 0.72f) {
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

        // Case A: All 4 sides agree on a single flat plate color, OR top+left+right agree and only a narrow
        // bottom promo ribbon (`CapCut 2027` below 74% height) differs! Never dissects split geometric art (`Яндекс Go`).
        val allFourAgree = rgbDistance(topBg, leftBg) <= 0.13f &&
            rgbDistance(topBg, rightBg) <= 0.13f &&
            rgbDistance(topBg, botBg) <= 0.13f
        val topThreeAgree = rgbDistance(topBg, leftBg) <= 0.11f && rgbDistance(topBg, rightBg) <= 0.11f
        val hasNarrowBottomRibbonOnly = if (!allFourAgree && topThreeAgree) {
            val checkY = (bounds.minY + (bounds.height * 0.72f).toInt()).coerceIn(topY, botY)
            var rowTot = 0
            var rowMatch = 0
            for (x in midX0..midX1) {
                val p = pixels[checkY * width + x]
                if (((p ushr 24) and 0xFF) >= 195) {
                    rowTot++
                    if (rgbDistancePx(p, topBg) <= 0.13f) rowMatch++
                }
            }
            rowTot >= 3 && (rowMatch.toFloat() / rowTot.toFloat()) >= 0.75f
        } else {
            false
        }
        val consensusFlatBg: FloatArray? = if (allFourAgree || hasNarrowBottomRibbonOnly) topBg else null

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

        // Pass 1: measure both strong symbol contrast (`d > 0.14`) AND subtle pearl/silver 3D studio shading (`d in 0.020..0.14`)!
        val distSamples = ArrayList<Float>(bboxArea / 4)
        var subtleReliefSamples = 0
        for (y in bounds.minY..bounds.maxY step 2) {
            val row = y * width
            for (x in bounds.minX..bounds.maxX step 2) {
                val px = pixels[row + x]
                if (((px ushr 24) and 0xFF) >= 210 && isStrictlyInteriorToPlate(x, y)) {
                    val d = rgbDistancePx(px, expectedBgAt(x, y))
                    if (d > 0.14f) {
                        distSamples.add(d)
                    } else if (d >= 0.022f) {
                        subtleReliefSamples++
                    }
                }
            }
        }
        if (distSamples.size < 4) return null
        distSamples.sort()
        val p92Dist = distSamples[((distSamples.size - 1) * 0.92f).toInt()]
        val refPlate = consensusFlatBg ?: centerBg
        val plateHsl = rgbToHslLocal(refPlate[0].coerceIn(0f, 1f), refPlate[1].coerceIn(0f, 1f), refPlate[2].coerceIn(0f, 1f))
        val isAchromaticLightPlate = plateHsl[1] <= 0.16f && plateHsl[2] >= 0.78f
        // High-Key 3D White-on-White Studio Render (`StarLine 2`: pearl-white 3D car with 2.2%..14% silver body contours
        // surrounding dark windshield/headlight/pin): boost subtle 3D shading with a gamma relief curve so the car body stays solid!
        val isHighKey3dObjectOnWhite = isAchromaticLightPlate &&
            subtleReliefSamples >= max(10, (distSamples.size * 0.50f).toInt())

        val distGate = when {
            isHighKey3dObjectOnWhite -> 0.020f
            isAchromaticLightPlate -> 0.11f
            else -> max(0.15f, p92Dist * 0.34f)
        }
        val featherSpan = when {
            isHighKey3dObjectOnWhite -> 0.24f
            isAchromaticLightPlate -> 0.10f
            else -> max(0.14f, p92Dist * 0.22f)
        }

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
                    val linearT = ((dist - distGate) / featherSpan).coerceIn(0f, 1f)
                    val shapedT = if (isHighKey3dObjectOnWhite) linearT.pow(0.46f) else linearT
                    val normA = (shapedT * origA).roundToInt().coerceIn(0, 255)
                    if (normA >= 28) {
                        // Darken subtle silver 3D contour RGB slightly when lifted from white so harmonizeForegroundPixels
                        // renders the sculpted car body in rich readable Cobalt rather than washing it toward white!
                        val outRgb = if (isHighKey3dObjectOnWhite && dist < 0.22f) {
                            val shade = (180 - (shapedT * 110f).roundToInt()).coerceIn(48, 185)
                            (shade shl 16) or (shade shl 8) or shade
                        } else {
                            px and 0x00FFFFFF
                        }
                        extracted[row + x] = (normA shl 24) or outRgb
                        if (normA >= 110) strongMarkPixels++
                    }
                }
            }
        }

        val markRatio = strongMarkPixels.toFloat() / bboxArea.toFloat()
        if (markRatio !in 0.010f..0.64f) return null
        if (!hasCoherentCentralSymbol(extracted, width, height, alphaThreshold = 56)) return null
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
    fun harmonizeForegroundPixels(
        pixels: IntArray,
        palette: FrostedIconPalette,
        gridWidth: Int = 0,
        gridHeight: Int = 0,
    ): IntArray {
        val out = IntArray(pixels.size)
        var minLum = 1f
        var maxLum = 0f
        var visibleCount = 0
        val lumHist = IntArray(32)

        val inferredSide = sqrt(pixels.size.toDouble()).roundToInt()
        val w = if (gridWidth > 0 && gridHeight > 0 && gridWidth * gridHeight <= pixels.size) {
            gridWidth
        } else if (inferredSide * inferredSide == pixels.size) {
            inferredSide
        } else {
            0
        }
        val h = if (w > 0) (if (gridHeight > 0) gridHeight else w) else 0

        var boundaryTotal = 0
        var boundaryBright = 0

        for (i in pixels.indices) {
            val px = pixels[i]
            val a = (px ushr 24) and 0xFF
            if (a >= 64) {
                val lum = pixelPerceptualLum(px)
                if (lum < minLum) minLum = lum
                if (lum > maxLum) maxLum = lum
                val bin = (lum * 31f).roundToInt().coerceIn(0, 31)
                lumHist[bin]++
                visibleCount++

                // Inspect outer silhouette perimeter (opaque pixels directly bordering transparent space):
                // Distinguishes white-bodied icons with dark interior windows (`StarLine 2` white car!)
                // from dark/colored badges with white interior cutouts (`StarLine Ключ`, `VK Видео`, `Часы`)!
                if (a >= 110 && w >= 8 && h >= 8 && i < w * h) {
                    val x = i % w
                    val y = i / w
                    val touchesAir = x <= 1 || x >= w - 2 || y <= 1 || y >= h - 2 ||
                        ((pixels[(y - 2) * w + x] ushr 24) and 0xFF) < 36 ||
                        ((pixels[(y + 2) * w + x] ushr 24) and 0xFF) < 36 ||
                        ((pixels[y * w + (x - 2)] ushr 24) and 0xFF) < 36 ||
                        ((pixels[y * w + (x + 2)] ushr 24) and 0xFF) < 36
                    if (touchesAir) {
                        boundaryTotal++
                        if (lum >= 0.62f) boundaryBright++
                    }
                }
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
        val brightBoundaryRatio = if (boundaryTotal >= 8) {
            boundaryBright.toFloat() / boundaryTotal.toFloat()
        } else if (isWhiteDominant) {
            1f
        } else {
            0f
        }
        // True when the icon's outer silhouette touching the glass plate is white/light (`StarLine 2` car body, `Инструменты` toolbox),
        // while requiring `medianLum >= 0.42f` so dark central glyphs with peripheral bright sparkles never invert to white-on-white!
        val hasBrightOuterSilhouette = isWhiteDominant || (brightBoundaryRatio >= 0.24f && medianLum >= 0.42f)

        // Pole at t=0 (minLum) and Pole at t=1 (maxLum):
        val poleAtMin: Int
        val poleAtMax: Int

        if (palette.isDark) {
            if (isDenseBadge && !hasBrightOuterSilhouette) {
                // Dark/colored filled badge (`Часы`, `VK Видео`, `CDEK`) on dark glass -> deep sapphire badge + crisp ice-white hands/play
                poleAtMin = palette.secondaryGlyphArgb
                poleAtMax = palette.brightDetailArgb
            } else if (!hasBrightOuterSilhouette) {
                // Dark-dominant open logo (`Alot Pro` black text + mint pin) on dark glass -> flip so black text becomes bright primary!
                poleAtMin = palette.primaryGlyphArgb
                poleAtMax = darkenArgb(palette.primaryGlyphArgb, 0.30f)
            } else {
                // White-bodied logo (`StarLine 2` white car, `Инструменты`, `ВсеИнструменты`) on dark glass -> bright hero + deep sapphire windows/details
                poleAtMin = palette.secondaryGlyphArgb
                poleAtMax = palette.primaryGlyphArgb
            }
        } else {
            // Light Mode (bright frosted quartz plate): NEVER paint an outer silhouette boundary in ice-white!
            val richCobalt = darkenArgb(palette.primaryGlyphArgb, 0.10f)
            val vividSky = lightenArgb(palette.primaryGlyphArgb, 0.26f)
            if (isDenseBadge && !hasBrightOuterSilhouette && brightBoundaryRatio < 0.18f) {
                // Dark/colored outer badge (`StarLine Ключ`, `VK Видео`, `Transmission Remote`, `Часы`, `CDEK`) where
                // bright pixels are STRICTLY enclosed interior cutouts -> rich cobalt badge + crisp ice-white cutout!
                poleAtMin = darkenArgb(palette.primaryGlyphArgb, 0.22f)
                poleAtMax = palette.brightDetailArgb
            } else if (hasBrightOuterSilhouette) {
                // White-bodied outer silhouette (`StarLine 2` white car with dark windshield, `Инструменты` white toolbox, `ВсеИнструменты`):
                // FLIP figure-ground polarity so the white outer body (`t=1`) renders in solid high-contrast Cobalt Blue,
                // while interior dark windows/tools (`t=0`) shine as crisp frosted cutouts!
                poleAtMin = if (coverage >= 0.14f) palette.brightDetailArgb else vividSky
                poleAtMax = richCobalt
            } else {
                // Dark/color-dominant open glyph (`Alot Pro`, `Авито`, `Ассистент`) -> dark ink in rich Cobalt, bright accents in readable Sky!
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
        fallbackCanonicalDrawable: (() -> Drawable?)? = null,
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
                harmonizeForegroundPixels(deHaloed, palette, workSize, workSize)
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
        var fgRejectedAsSeasonalOverlay = false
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
                if (!hasCoherentCentralSymbol(fgPx, workSize, workSize, alphaThreshold = 48)) {
                    fgRejectedAsSeasonalOverlay = true
                }
            }
        }

        // Tier 2B: When `foreground` is a seasonal snowglobe / confetti / promo-ribbon overlay without a central symbol
        // (`ЯндексGo` winter `<activity-alias>`), prefer the clean brand symbol from:
        //  1) `drawable.background` alone (uncontaminated by the foreground snowbank!), OR
        //  2) `fallbackCanonicalDrawable` (`<application android:icon>`, e.g. canonical year-round `Яндекс Go` yellow "Go")!
        if (fgRejectedAsSeasonalOverlay && drawable is AdaptiveIconDrawable) {
            val bg = drawable.background
            if (bg != null) {
                val bgOnlyBmp = Bitmap.createBitmap(workSize, workSize, Bitmap.Config.ARGB_8888)
                val bgOnlyCanvas = Canvas(bgOnlyBmp)
                val inset = (workSize * 0.22f).toInt()
                drawLayerSafely(bg, bgOnlyCanvas, -inset, -inset, workSize + inset, workSize + inset, resources)
                val bgOnlyPx = IntArray(workSize * workSize)
                bgOnlyBmp.getPixels(bgOnlyPx, 0, workSize, 0, 0, workSize, workSize)
                val extractedFromBgOnly = extractGlyphFromUniformPlate(
                    pixels = bgOnlyPx,
                    width = workSize,
                    height = workSize,
                    allowColoredSubPlate = true,
                )
                if (extractedFromBgOnly != null && drawNormalizedHarmonizedGlyph(extractedFromBgOnly, isMonochromeMask = false)) {
                    return out
                }
            }
            val canonical = fallbackCanonicalDrawable?.invoke()
            if (canonical != null && canonical !== drawable) {
                return synthesizeIcon(
                    drawable = canonical,
                    sizePx = safeSize,
                    accent = accent,
                    isDark = isDark,
                    resources = resources,
                    fallbackCanonicalDrawable = null,
                )
            }
        }

        // Tier 3: Full composite inspection -> extract inner logo from flat or 2D planar-gradient brand plates
        // (`Магнит`, `ЕМИАС.ИНФО`, `Мой АШАН`, `Инструменты`, `ВсеИнструменты`, `Rutor`, `АЗС Роснефть`),
        // else render 100% flush full-bleed harmonized artwork!
        val compositeBmp = Bitmap.createBitmap(workSize, workSize, Bitmap.Config.ARGB_8888)
        val compositeCanvas = Canvas(compositeBmp)
        if (drawable is AdaptiveIconDrawable) {
            val inset = (workSize * 0.23f).toInt()
            val bgHasStandaloneArtwork = if (fgRejectedAsSeasonalOverlay && drawable.background != null) {
                val probeBmp = Bitmap.createBitmap(workSize, workSize, Bitmap.Config.ARGB_8888)
                val probeCanvas = Canvas(probeBmp)
                drawLayerSafely(drawable.background, probeCanvas, -inset, -inset, workSize + inset, workSize + inset, resources)
                val probePx = IntArray(workSize * workSize)
                probeBmp.getPixels(probePx, 0, workSize, 0, 0, workSize, workSize)
                var minL = 1f
                var maxL = 0f
                for (i in probePx.indices step 4) {
                    if (((probePx[i] ushr 24) and 0xFF) >= 180) {
                        val l = pixelPerceptualLum(probePx[i])
                        if (l < minL) minL = l
                        if (l > maxL) maxL = l
                    }
                }
                (maxL - minL) >= 0.18f
            } else {
                false
            }
            val layers = if (bgHasStandaloneArtwork) {
                listOfNotNull(drawable.background)
            } else {
                listOfNotNull(drawable.background, drawable.foreground)
            }
            layers.forEach { layer ->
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

        // Detect pre-masked squircle bounds (including AdaptiveIconDrawables with transparent <background> and squircle <foreground>)
        val preMaskedBounds = detectPreMaskedSquircleTileBounds(compPx, workSize, workSize)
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
