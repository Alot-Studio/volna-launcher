package studio.alot.volna.launcher.theme

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.RuntimeShader
import android.graphics.Shader as AndroidShader
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import android.os.Build
import androidx.annotation.DoNotInline
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import studio.alot.volna.launcher.core.LocalNightDimmerActive
import studio.alot.volna.launcher.core.LocalSpecularTiltAngle
import kotlin.math.cos
import kotlin.math.sin

val LocalIsDarkTheme = staticCompositionLocalOf { true }

val DarkObsidianSurface = Color(0xFF090B10)
val LightPearlSurface = Color(0xFFF4F7FC)
val ObsidianElevated = Color(0xFF10141D)
val WarmAlabasterText = Color(0xFFE8DFD1)
val CrispSnowText = Color(0xFFF5F7FA)
val DeepInkText = Color(0xFF0F172A)

@get:Composable
val ObsidianSurface: Color
    get() = if (LocalIsDarkTheme.current) DarkObsidianSurface else LightPearlSurface

@get:Composable
val MutedFrostText: Color
    get() = if (LocalIsDarkTheme.current) Color(0xC2D5DCE6) else Color(0xCC334155)

/**
 * Primary foreground text color adapting automatically to System/Launcher Dark & Light themes,
 * while respecting the Night Charging OLED Dimmer (23:00–07:00) in Dark mode.
 */
@Composable
fun adaptivePrimaryTextColor(): Color {
    return if (LocalIsDarkTheme.current) {
        if (LocalNightDimmerActive.current) WarmAlabasterText else CrispSnowText
    } else {
        DeepInkText
    }
}

/**
 * Subtle halo/drop-shadow that keeps clock digits and app labels engraved and crisp over
 * both dark obsidian auroras and bright pearlescent daylight auroras.
 */
@Composable
fun adaptiveLabelShadow(): Shadow {
    return if (LocalIsDarkTheme.current) {
        Shadow(color = Color.Black.copy(alpha = 0.52f), offset = Offset(0f, 1.2f), blurRadius = 6f)
    } else {
        Shadow(color = Color.White.copy(alpha = 0.88f), offset = Offset(0f, 1.0f), blurRadius = 6f)
    }
}

/**
 * Jewel-like micro-pedestal around app icons so white icons pop cleanly against bright Light-mode
 * dawn/daylight backgrounds and black/dark icons stand out crisply against Dark-mode midnight backgrounds.
 */
@Composable
fun Modifier.adaptiveIconJewelFrame(
    shape: Shape,
    accentTint: Color = Color(0xFF8AB4F8),
): Modifier {
    val isDark = LocalIsDarkTheme.current
    val pedestalFill = if (isDark) {
        Color.White.copy(alpha = 0.06f)
    } else {
        Color.White.copy(alpha = 0.56f)
    }
    val rimBrush = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.30f),
                accentTint.copy(alpha = 0.20f),
                Color.White.copy(alpha = 0.10f),
            ),
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.92f),
                accentTint.copy(alpha = 0.28f),
                Color(0xFF0F172A).copy(alpha = 0.15f),
            ),
        )
    }
    // Variant A (Single-Contour Flush Tile): clips icon & translucent base to ONE exact shape and draws
    // the frosted specular hairline rim ON TOP of the icon so opaque full-bleed tiles never hide the border!
    return this
        .clip(shape)
        .background(pedestalFill, shape)
        .drawWithContent {
            drawContent()
            val outline = shape.createOutline(size, layoutDirection, this)
            drawOutline(
                outline = outline,
                brush = rimBrush,
                style = Stroke(width = 1.75.dp.toPx()),
            )
        }
}

/**
 * AGSL RuntimeShader (Android 13+ / API 33+) computing anisotropic gyro-reactive specular rim lighting
 * across 1dp hairline borders, supporting both Dark Obsidian Glass and Light Pearl Quartz Glass.
 */
private const val SPECULAR_BORDER_AGSL = """
    uniform float2 uResolution;
    uniform float uAngle;
    uniform half4 uAccent;
    uniform half4 uBaseRim;
    uniform half4 uPeakRim;

    half4 main(float2 fragCoord) {
        float2 uv = (fragCoord / max(uResolution, float2(1.0, 1.0))) * 2.0 - 1.0;
        float2 dir = normalize(uv + float2(0.0001, 0.0001));
        float2 lightDir = float2(cos(uAngle), sin(uAngle));
        float primarySpec = pow(max(0.0, dot(dir, lightDir)), 4.0);
        float rimBounce = pow(max(0.0, dot(dir, -lightDir)), 6.0) * 0.38;
        half4 highlight = mix(uPeakRim, uAccent, 0.38);
        float intensity = clamp(primarySpec + rimBounce, 0.0, 1.0);
        return mix(uBaseRim, highlight, half(intensity));
    }
"""

/**
 * Adaptive Specular Glass surface:
 * - Dark Theme: Deep translucent obsidian & frosted glass (`#090B10`) with luminous specular rim.
 * - Light Theme: Frosted pearlescent quartz glass (`#FFFFFF` + delicate pastel sheen) with crisp jewel rim.
 */
@Composable
fun Modifier.specularGlass(
    shape: Shape,
    accentTint: Color = Color(0xFF90CAF9),
    fillAlpha: Float = 0.62f,
    cornerRadiusDp: Dp = 22.dp,
    borderWidth: Dp = 1.dp,
): Modifier {
    val tiltAngle = LocalSpecularTiltAngle.current
    val isDark = LocalIsDarkTheme.current

    val baseFill = if (isDark) {
        Color(0xFF0A0E17).copy(alpha = (fillAlpha + 0.16f).coerceIn(0.64f, 0.92f))
    } else {
        Color.White.copy(alpha = (fillAlpha + 0.20f).coerceIn(0.74f, 0.95f))
    }
    val topSheen = if (isDark) {
        Color.White.copy(alpha = 0.045f)
    } else {
        Color.White.copy(alpha = 0.42f)
    }
    val accentWash = accentTint.copy(alpha = if (isDark) 0.065f else 0.055f)
    val secondaryWash = if (isDark) {
        ObsidianElevated.copy(alpha = 0.32f)
    } else {
        LightPearlSurface.copy(alpha = 0.38f)
    }

    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val baseMod = this
            .clip(shape)
            .background(baseFill, shape)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(topSheen, accentWash, secondaryWash),
                    start = Offset.Zero,
                    end = Offset(520f, 560f),
                ),
                shape = shape,
            )
        Api33SpecularGlassHelper.applySpecularBorder(
            modifier = baseMod,
            tiltAngle = tiltAngle,
            accentTint = accentTint,
            isDark = isDark,
            cornerRadiusDp = cornerRadiusDp,
            borderWidth = borderWidth,
        )
    } else {
        val dx = cos(tiltAngle)
        val dy = sin(tiltAngle)
        val fallbackBrush = remember(tiltAngle, accentTint, isDark) {
            val c1 = if (isDark) Color.White.copy(alpha = 0.44f) else Color.White.copy(alpha = 0.92f)
            val c2 = accentTint.copy(alpha = 0.30f)
            val c3 = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF0F172A).copy(alpha = 0.12f)
            val c4 = if (isDark) Color.White.copy(alpha = 0.24f) else Color(0xFF0F172A).copy(alpha = 0.18f)
            Brush.linearGradient(
                colors = listOf(c1, c2, c3, c4),
                start = Offset(200f - dx * 220f, 200f - dy * 220f),
                end = Offset(200f + dx * 220f, 200f + dy * 220f),
            )
        }
        this
            .clip(shape)
            .background(baseFill, shape)
            .background(accentWash, shape)
            .border(borderWidth, fallbackBrush, shape)
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal object Api33SpecularGlassHelper {
    @DoNotInline
    fun applySpecularBorder(
        modifier: Modifier,
        tiltAngle: Float,
        accentTint: Color,
        isDark: Boolean,
        cornerRadiusDp: Dp,
        borderWidth: Dp,
    ): Modifier = modifier.drawWithCache {
        val brush: Brush? = runCatching {
            val shader = RuntimeShader(SPECULAR_BORDER_AGSL)
            shader.setFloatUniform("uResolution", size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
            shader.setFloatUniform("uAngle", tiltAngle)
            shader.setFloatUniform(
                "uAccent",
                accentTint.red,
                accentTint.green,
                accentTint.blue,
                if (isDark) 0.58f else 0.50f,
            )
            if (isDark) {
                shader.setFloatUniform("uBaseRim", 1f, 1f, 1f, 0.12f)
                shader.setFloatUniform("uPeakRim", 1f, 1f, 1f, 0.64f)
            } else {
                shader.setFloatUniform("uBaseRim", 0.06f, 0.09f, 0.16f, 0.13f)
                shader.setFloatUniform("uPeakRim", 1f, 1f, 1f, 0.92f)
            }
            ShaderBrush(shader)
        }.getOrNull()
        val strokePx = borderWidth.toPx()
        val rPx = cornerRadiusDp.toPx()
        onDrawWithContent {
            drawContent()
            if (brush != null) {
                drawRoundRect(
                    brush = brush,
                    cornerRadius = CornerRadius(rPx, rPx),
                    style = Stroke(width = strokePx),
                )
            }
        }
    }
}

/**
 * Extracts a vivid, readable adaptive accent tint from album artwork or an app icon bitmap
 * off the main thread without requiring external palette libraries.
 */
fun extractAdaptiveAccent(bitmap: Bitmap?, fallback: Color = Color(0xFF8AB4F8)): Color {
    if (bitmap == null || bitmap.width <= 0 || bitmap.height <= 0 || bitmap.isRecycled) return fallback
    var rSum = 0L
    var gSum = 0L
    var bSum = 0L
    var weightSum = 0L
    val stepX = (bitmap.width / 6).coerceAtLeast(1)
    val stepY = (bitmap.height / 6).coerceAtLeast(1)
    var x = stepX / 2
    while (x < bitmap.width) {
        var y = stepY / 2
        while (y < bitmap.height) {
            val px = bitmap.getPixel(x, y)
            val a = (px ushr 24) and 0xFF
            if (a > 96) {
                val r = (px ushr 16) and 0xFF
                val g = (px ushr 8) and 0xFF
                val b = px and 0xFF
                val maxC = maxOf(r, g, b)
                val minC = minOf(r, g, b)
                val satWeight = (maxC - minC + 24).toLong()
                rSum += r * satWeight
                gSum += g * satWeight
                bSum += b * satWeight
                weightSum += satWeight
            }
            y += stepY
        }
        x += stepX
    }
    if (weightSum == 0L) return fallback
    val avgRgb = (((rSum / weightSum).toInt() and 0xFF) shl 16) or
        (((gSum / weightSum).toInt() and 0xFF) shl 8) or
        ((bSum / weightSum).toInt() and 0xFF)
    val readable = WallpaperAccent.readable(avgRgb, darkBackground = true)
    return Color(0xFF000000 or readable.toLong())
}

/**
 * Signature visual grammar for **Dynamic / Ephemeral Contextual Cards**
 * (Clipboard reactions, Bluetooth Music & New Device prompt, Live Navigation, Downloads, KDE Connect):
 * - Visually distinguishes temporary contextual widgets from calm neutral permanent dashboard blocks
 *   via a prismatic diagonal tint wash, a glowing 3.5dp left vertical light-spine, and a 1.35dp iridescent rim.
 */
@Composable
fun Modifier.ephemeralLiveGlass(
    shape: Shape,
    accentTint: Color = Color(0xFF38BDF8),
    fillAlpha: Float = 0.70f,
    cornerRadiusDp: Dp = 20.dp,
): Modifier {
    val isDark = LocalIsDarkTheme.current
    val baseFill = if (isDark) {
        Color(0xFF0B101B).copy(alpha = (fillAlpha + 0.15f).coerceIn(0.84f, 0.93f))
    } else {
        Color.White.copy(alpha = (fillAlpha + 0.19f).coerceIn(0.86f, 0.95f))
    }
    val topPrism = accentTint.copy(alpha = if (isDark) 0.13f else 0.10f)
    val midPrism = accentTint.copy(alpha = if (isDark) 0.035f else 0.03f)
    val botPrism = accentTint.copy(alpha = if (isDark) 0.075f else 0.06f)
    val rimBrush = remember(accentTint, isDark) {
        Brush.linearGradient(
            colors = listOf(
                accentTint.copy(alpha = if (isDark) 0.62f else 0.54f),
                Color.White.copy(alpha = if (isDark) 0.28f else 0.88f),
                accentTint.copy(alpha = if (isDark) 0.34f else 0.28f),
            ),
            start = Offset.Zero,
            end = Offset(720f, 420f),
        )
    }

    return this
        .clip(shape)
        .background(baseFill, shape)
        .background(
            brush = Brush.linearGradient(
                colors = listOf(topPrism, midPrism, botPrism),
                start = Offset.Zero,
                end = Offset(680f, 460f),
            ),
            shape = shape,
        )
        .drawWithContent {
            drawContent()
            val spineW = 2.5.dp.toPx()
            val insetX = 5.5.dp.toPx()
            val insetY = 14.dp.toPx()
            val spineH = (size.height - insetY * 2f).coerceAtLeast(spineW * 2f)
            if (size.height > insetY * 2.4f) {
                drawRoundRect(
                    color = accentTint.copy(alpha = if (isDark) 0.16f else 0.13f),
                    topLeft = Offset(insetX - 1.5.dp.toPx(), insetY - 1.5.dp.toPx()),
                    size = Size(spineW + 3.dp.toPx(), spineH + 3.dp.toPx()),
                    cornerRadius = CornerRadius(spineW, spineW),
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            accentTint.copy(alpha = 0.88f),
                            Color.White.copy(alpha = if (isDark) 0.68f else 0.86f),
                            accentTint.copy(alpha = 0.76f),
                        ),
                        startY = insetY,
                        endY = insetY + spineH,
                    ),
                    topLeft = Offset(insetX, insetY),
                    size = Size(spineW, spineH),
                    cornerRadius = CornerRadius(spineW, spineW),
                )
            }
        }
        .border(width = 1.1.dp, brush = rimBrush, shape = shape)
}

/**
 * Zero-RuntimeShader, zero-offscreen-clip frosted card surface specifically engineered for 120Hz 3D-rotated
 * drum cards (`rotationX` / `rotationY`): draws base frosted plate, diagonal glass sheen, and front/neighbor
 * specular border directly inside a cached `drawWithCache` pass with **zero** native shader compilations.
 */
@Composable
fun Modifier.drumFrostedCardSurface(
    cornerRadiusDp: Dp,
    accentTint: Color,
    isFrontCard: Boolean,
    fillAlpha: Float = 0.96f,
): Modifier {
    val isDark = LocalIsDarkTheme.current
    val baseFill = if (isDark) {
        Color(0xFF0B101B).copy(alpha = fillAlpha.coerceIn(0.84f, 0.98f))
    } else {
        Color(0xFFF9FBFF).copy(alpha = fillAlpha.coerceIn(0.90f, 0.99f))
    }
    val topSheen = if (isDark) Color.White.copy(alpha = 0.055f) else Color.White.copy(alpha = 0.56f)
    val accentWash = accentTint.copy(alpha = if (isDark) 0.075f else 0.065f)
    val botWash = if (isDark) ObsidianElevated.copy(alpha = 0.34f) else LightPearlSurface.copy(alpha = 0.42f)
    val borderColor = if (isFrontCard) {
        accentTint.copy(alpha = if (isDark) 0.52f else 0.58f)
    } else {
        if (isDark) Color.White.copy(alpha = 0.14f) else Color(0xFF0F172A).copy(alpha = 0.15f)
    }
    val strokeDp = if (isFrontCard) 1.35.dp else 0.9.dp

    return this.drawWithCache {
        val rPx = cornerRadiusDp.toPx()
        val cr = CornerRadius(rPx, rPx)
        val sw = strokeDp.toPx()
        val sheenBrush = Brush.linearGradient(
            colors = listOf(topSheen, accentWash, botWash),
            start = Offset.Zero,
            end = Offset(size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f)),
        )
        onDrawBehind {
            drawRoundRect(color = baseFill, cornerRadius = cr)
            drawRoundRect(brush = sheenBrush, cornerRadius = cr)
            drawRoundRect(color = borderColor, cornerRadius = cr, style = Stroke(width = sw))
        }
    }
}

/**
 * Single-node GPU rounded app icon renderer for 120Hz 3D drums:
 * Uses a cached `BitmapShader` + `Matrix` to paint the rounded icon and jewel rim in **one** leaf draw pass,
 * completely eliminating `Modifier.clip(RoundedCornerShape)` child `RenderNode` offscreen FBO allocations
 * inside perspective-tilted (`rotationX` / `rotationY`) drum cards!
 */
@Composable
fun DrumFastRoundedAppIcon(
    bitmap: ImageBitmap?,
    size: Dp,
    cornerRadius: Dp,
    accentTint: Color,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val pedestalFill = if (isDark) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.56f)
    val cTop = if (isDark) Color.White.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.92f)
    val cMid = accentTint.copy(alpha = if (isDark) 0.20f else 0.28f)
    val cBot = if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFF0F172A).copy(alpha = 0.15f)

    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val rPx = cornerRadius.toPx()
                val cr = CornerRadius(rPx, rPx)
                val sw = 1.5.dp.toPx()
                val rimBrush = Brush.linearGradient(
                    colors = listOf(cTop, cMid, cBot),
                    start = Offset.Zero,
                    end = Offset(this.size.width.coerceAtLeast(1f), this.size.height.coerceAtLeast(1f)),
                )
                val bmpBrush: ShaderBrush? = bitmap?.let { img ->
                    val androidBmp = img.asAndroidBitmap()
                    val bw = androidBmp.width.coerceAtLeast(1).toFloat()
                    val bh = androidBmp.height.coerceAtLeast(1).toFloat()
                    val shader = BitmapShader(androidBmp, AndroidShader.TileMode.CLAMP, AndroidShader.TileMode.CLAMP)
                    val matrix = Matrix().apply {
                        setScale(this@drawWithCache.size.width / bw, this@drawWithCache.size.height / bh)
                    }
                    shader.setLocalMatrix(matrix)
                    ShaderBrush(shader)
                }
                onDrawBehind {
                    drawRoundRect(color = pedestalFill, cornerRadius = cr)
                    if (bmpBrush != null) {
                        drawRoundRect(brush = bmpBrush, cornerRadius = cr)
                    }
                    drawRoundRect(brush = rimBrush, cornerRadius = cr, style = Stroke(width = sw))
                }
            },
    )
}

/**
 * Pre-allocates discrete 1dp-step Compose [androidx.compose.ui.graphics.BlurEffect] instances (`1..maxBlurDp`)
 * once per screen density so animated backdrop blurs (`WaveHome` / `CompactFlagshipHome` behind the `A–Z` 3D Drum):
 * 1. Allocate **zero** `BlurEffect` / JNI `RenderEffect` objects during 120Hz spring animations.
 * 2. Hand the **exact same object reference** to `GraphicsLayer.renderEffect` once settled at `maxBlurDp`, allowing
 *    Android HWUI (`RenderNode`) to reuse the cached blurred backdrop FBO at `0.00ms` GPU cost during `A–Z` scrubbing!
 */
@Composable
fun rememberQuantizedBlurEffectTable(
    maxBlurDp: Int = 14,
): Array<androidx.compose.ui.graphics.BlurEffect?> {
    val density = androidx.compose.ui.platform.LocalDensity.current
    return remember(density.density, maxBlurDp) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            emptyArray()
        } else {
            Array(maxBlurDp + 1) { stepDp ->
                if (stepDp <= 0) {
                    null
                } else {
                    val rPx = with(density) { stepDp.dp.toPx() }.coerceAtLeast(1f)
                    androidx.compose.ui.graphics.BlurEffect(
                        radiusX = rPx,
                        radiusY = rPx,
                        edgeTreatment = androidx.compose.ui.graphics.TileMode.Clamp,
                    )
                }
            }
        }
    }
}

fun resolveQuantizedBlurEffect(
    table: Array<androidx.compose.ui.graphics.BlurEffect?>,
    blurDp: Float,
): androidx.compose.ui.graphics.RenderEffect? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || table.isEmpty() || blurDp < 0.55f) return null
    val idx = kotlin.math.round(blurDp).toInt().coerceIn(1, table.lastIndex)
    return table[idx]
}
