package studio.alot.volna.launcher.theme

import android.graphics.RenderEffect as PlatformRenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.DoNotInline
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlin.math.roundToInt

/**
 * Single-pass 120Hz AGSL progressive safe-area optical defocus & dissolution (Status Bar & Navigation Bar).
 *
 * - Immediately returns transparent `half4(0.0)` outside `[0..uResolution)` so HWUI `TileMode.CLAMP`
 *   NEVER streaks widget/card edge pixels horizontally into adjacent margins (such as the A–Z rail).
 * - Uses a tight `6.5dp` optical radius with a dense 2-ring + center Gaussian kernel (sub-2px tap spacing,
 *   zero discrete ghost rings) paired with smooth cubic premultiplied alpha dissolution into the frost canopy.
 */
private const val PROGRESSIVE_SAFE_AREA_BLUR_AGSL = """
    uniform shader uContent;
    uniform float2 uResolution;
    uniform float uTopZonePx;
    uniform float uTopStrength;
    uniform float uBottomZonePx;
    uniform float uBottomStrength;
    uniform float uMaxRadiusPx;

    half4 sampleSafe(float2 pos) {
        if (pos.x < 0.0 || pos.y < 0.0 || pos.x >= uResolution.x || pos.y >= uResolution.y) {
            return half4(0.0);
        }
        return uContent.eval(pos);
    }

    half4 main(float2 fragCoord) {
        if (fragCoord.x < 0.0 || fragCoord.y < 0.0 || fragCoord.x >= uResolution.x || fragCoord.y >= uResolution.y) {
            return half4(0.0);
        }

        float topFactor = 0.0;
        if (uTopStrength > 0.001 && uTopZonePx > 1.0 && fragCoord.y < uTopZonePx) {
            float normTop = clamp(1.0 - (fragCoord.y / uTopZonePx), 0.0, 1.0);
            topFactor = normTop * normTop * (3.0 - 2.0 * normTop) * uTopStrength;
        }

        float bottomFactor = 0.0;
        float distFromBottom = uResolution.y - fragCoord.y;
        if (uBottomStrength > 0.001 && uBottomZonePx > 1.0 && distFromBottom < uBottomZonePx) {
            float normBot = clamp(1.0 - (distFromBottom / uBottomZonePx), 0.0, 1.0);
            bottomFactor = normBot * normBot * (3.0 - 2.0 * normBot) * uBottomStrength;
        }

        float blurFactor = max(topFactor, bottomFactor);
        if (blurFactor <= 0.002) {
            return uContent.eval(fragCoord);
        }

        float radius = blurFactor * uMaxRadiusPx;
        half4 acc = sampleSafe(fragCoord) * half(2.2);
        float weightSum = 2.2;

        // Inner Gaussian ring (8 taps at 0.46 * radius)
        float r1 = radius * 0.46;
        for (int i = 0; i < 8; i++) {
            float a = float(i) * 0.78539816;
            float2 off = float2(cos(a), sin(a)) * r1;
            acc += sampleSafe(fragCoord + off) * half(1.15);
            weightSum += 1.15;
        }

        // Outer Gaussian ring (12 taps at 0.95 * radius)
        float r2 = radius * 0.95;
        for (int j = 0; j < 12; j++) {
            float b = float(j) * 0.52359878 + 0.26179939;
            float2 off2 = float2(cos(b), sin(b)) * r2;
            acc += sampleSafe(fragCoord + off2) * half(0.65);
            weightSum += 0.65;
        }

        half4 blurred = acc / half(weightSum);
        float edgeFade = clamp(1.0 - 0.82 * blurFactor, 0.06, 1.0);
        return blurred * half(edgeFade);
    }
"""

internal class CachedProgressiveBlurHolder(
    val shaderRef: Any?,
) {
    var lastWidth: Int = -1
    var lastHeight: Int = -1
    var lastTopStep: Int = -1
    var lastBotStep: Int = -1
    var lastTopZonePx: Int = -1
    var lastBotZonePx: Int = -1
    var cachedEffect: RenderEffect? = null
}

fun ScrollState.topSafeBlurStrength(rampPx: Float): Float {
    if (rampPx <= 1f) return 0f
    return (value.toFloat() / rampPx).coerceIn(0f, 1f)
}

fun ScrollState.bottomSafeBlurStrength(rampPx: Float): Float {
    if (rampPx <= 1f) return 0f
    val max = maxValue
    if (max <= 0 || max == Int.MAX_VALUE) return 0f
    val remaining = (max - value).coerceAtLeast(0)
    return (remaining.toFloat() / rampPx).coerceIn(0f, 1f)
}

fun LazyListState.topSafeBlurStrength(rampPx: Float): Float {
    if (firstVisibleItemIndex > 0) return 1f
    if (rampPx <= 1f) return 0f
    return (firstVisibleItemScrollOffset.toFloat() / rampPx).coerceIn(0f, 1f)
}

fun LazyGridState.topSafeBlurStrength(rampPx: Float): Float {
    if (firstVisibleItemIndex > 0) return 1f
    if (rampPx <= 1f) return 0f
    return (firstVisibleItemScrollOffset.toFloat() / rampPx).coerceIn(0f, 1f)
}

fun Modifier.volnaProgressiveSafeAreaBlur(
    topBlurZoneDp: Dp,
    topStrength: () -> Float,
    bottomBlurZoneDp: Dp = 0.dp,
    bottomStrength: () -> Float = { 0f },
    maxBlurRadiusDp: Dp = 6.5.dp,
): Modifier = composed {
    val density = LocalDensity.current
    val topZonePx = with(density) { topBlurZoneDp.toPx().coerceAtLeast(0f) }
    val bottomZonePx = with(density) { bottomBlurZoneDp.toPx().coerceAtLeast(0f) }
    val maxRadiusPx = with(density) { maxBlurRadiusDp.coerceAtMost(8.dp).toPx().coerceAtLeast(1f) }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val holder = remember {
            CachedProgressiveBlurHolder(Api33SafeAreaBlurHelper.createShader())
        }
        if (holder.shaderRef != null) {
            return@composed Api33SafeAreaBlurHelper.applyBlurLayer(
                modifier = this.clipToBounds(),
                holder = holder,
                topZonePx = topZonePx,
                topStrength = topStrength,
                bottomZonePx = bottomZonePx,
                bottomStrength = bottomStrength,
                maxRadiusPx = maxRadiusPx,
            )
        }
    }

    this
        .clipToBounds()
        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        .drawWithContent {
            drawContent()
            val topS = topStrength().coerceIn(0f, 1f)
            if (topS > 0.004f && topZonePx > 1f && size.height > 2f) {
                val h = topZonePx.coerceAtMost(size.height * 0.45f)
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = (1f - 0.88f * topS).coerceIn(0.08f, 1f)),
                            Color.Black.copy(alpha = (1f - 0.45f * topS).coerceIn(0.35f, 1f)),
                            Color.Black,
                        ),
                        startY = 0f,
                        endY = h,
                    ),
                    topLeft = Offset.Zero,
                    size = Size(size.width, h),
                    blendMode = BlendMode.DstIn,
                )
            }
            val botS = bottomStrength().coerceIn(0f, 1f)
            if (botS > 0.004f && bottomZonePx > 1f && size.height > 2f) {
                val h = bottomZonePx.coerceAtMost(size.height * 0.45f)
                val startY = (size.height - h).coerceAtLeast(0f)
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Black,
                            Color.Black.copy(alpha = (1f - 0.42f * botS).coerceIn(0.35f, 1f)),
                            Color.Black.copy(alpha = (1f - 0.85f * botS).coerceIn(0.10f, 1f)),
                        ),
                        startY = startY,
                        endY = size.height,
                    ),
                    topLeft = Offset(0f, startY),
                    size = Size(size.width, h),
                    blendMode = BlendMode.DstIn,
                )
            }
        }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal object Api33SafeAreaBlurHelper {
    @DoNotInline
    fun createShader(): Any? = runCatching { RuntimeShader(PROGRESSIVE_SAFE_AREA_BLUR_AGSL) }.getOrNull()

    @DoNotInline
    fun applyBlurLayer(
        modifier: Modifier,
        holder: CachedProgressiveBlurHolder,
        topZonePx: Float,
        topStrength: () -> Float,
        bottomZonePx: Float,
        bottomStrength: () -> Float,
        maxRadiusPx: Float,
    ): Modifier = modifier.graphicsLayer {
        val topS = topStrength().coerceIn(0f, 1f)
        val botS = bottomStrength().coerceIn(0f, 1f)
        val w = size.width.roundToInt()
        val h = size.height.roundToInt()

        if ((topS <= 0.004f && botS <= 0.004f) || w <= 2 || h <= 2) {
            renderEffect = null
        } else {
            val topStep = (topS * 128f).roundToInt()
            val botStep = (botS * 128f).roundToInt()
            val tzInt = topZonePx.roundToInt()
            val bzInt = bottomZonePx.roundToInt()

            if (holder.cachedEffect == null ||
                holder.lastWidth != w ||
                holder.lastHeight != h ||
                holder.lastTopStep != topStep ||
                holder.lastBotStep != botStep ||
                holder.lastTopZonePx != tzInt ||
                holder.lastBotZonePx != bzInt
            ) {
                val shader = holder.shaderRef as? RuntimeShader
                if (shader != null) {
                    shader.setFloatUniform("uResolution", size.width, size.height)
                    shader.setFloatUniform("uTopZonePx", topZonePx.coerceAtMost(size.height * 0.48f))
                    shader.setFloatUniform("uTopStrength", topStep / 128f)
                    shader.setFloatUniform("uBottomZonePx", bottomZonePx.coerceAtMost(size.height * 0.48f))
                    shader.setFloatUniform("uBottomStrength", botStep / 128f)
                    shader.setFloatUniform("uMaxRadiusPx", maxRadiusPx)

                    holder.lastWidth = w
                    holder.lastHeight = h
                    holder.lastTopStep = topStep
                    holder.lastBotStep = botStep
                    holder.lastTopZonePx = tzInt
                    holder.lastBotZonePx = bzInt
                    holder.cachedEffect = runCatching {
                        PlatformRenderEffect
                            .createRuntimeShaderEffect(shader, "uContent")
                            .asComposeRenderEffect()
                    }.getOrNull()
                }
            }
            renderEffect = holder.cachedEffect
        }
    }
}

@Composable
fun BoxScope.VolnaStatusBarFrostCanopy(
    statusBarHeight: Dp,
    accent: Color,
    strengthProvider: () -> Float,
    featherExtraDp: Dp = 26.dp,
) {
    val isDark = LocalIsDarkTheme.current
    val effectiveBarDp = if (statusBarHeight > 4.dp) statusBarHeight else 28.dp
    val totalHeight = effectiveBarDp + featherExtraDp

    val baseSurface = if (isDark) DarkObsidianSurface else LightPearlSurface
    val sheenColor = Color.White

    Canvas(
        modifier = Modifier
            .zIndex(4f)
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .height(totalHeight),
    ) {
        val s = strengthProvider().coerceIn(0f, 1f)
        if (s <= 0.004f || size.height <= 1f) return@Canvas

        val barPx = effectiveBarDp.toPx().coerceIn(1f, size.height)
        val barRatio = (barPx / size.height).coerceIn(0.15f, 0.88f)

        val topAlpha = (if (isDark) 0.76f else 0.84f) * s
        val midAlpha = (if (isDark) 0.56f else 0.66f) * s
        val seamAlpha = (if (isDark) 0.26f else 0.34f) * s
        val accentTintAlpha = (if (isDark) 0.07f else 0.05f) * s

        drawRect(
            brush = Brush.verticalGradient(
                0.00f to baseSurface.copy(alpha = topAlpha),
                (barRatio * 0.72f) to baseSurface.copy(alpha = midAlpha),
                barRatio to baseSurface.copy(alpha = seamAlpha),
                1.00f to Color.Transparent,
            ),
        )

        drawRect(
            brush = Brush.verticalGradient(
                0.00f to accent.copy(alpha = accentTintAlpha),
                barRatio to accent.copy(alpha = accentTintAlpha * 0.45f),
                1.00f to Color.Transparent,
            ),
        )

        val hairlinePx = 0.85.dp.toPx()
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    accent.copy(alpha = 0.22f * s),
                    sheenColor.copy(alpha = (if (isDark) 0.16f else 0.48f) * s),
                    accent.copy(alpha = 0.18f * s),
                    Color.Transparent,
                ),
            ),
            topLeft = Offset(size.width * 0.06f, (barPx - hairlinePx * 0.5f).coerceAtLeast(0f)),
            size = Size(size.width * 0.88f, hairlinePx),
        )
    }
}

@Composable
fun BoxScope.VolnaNavBarFrostCanopy(
    navBarHeight: Dp,
    accent: Color,
    strengthProvider: () -> Float,
    featherExtraDp: Dp = 20.dp,
) {
    if (navBarHeight <= 2.dp) return
    val isDark = LocalIsDarkTheme.current
    val totalHeight = navBarHeight + featherExtraDp
    val baseSurface = if (isDark) DarkObsidianSurface else LightPearlSurface

    Canvas(
        modifier = Modifier
            .zIndex(4f)
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .height(totalHeight),
    ) {
        val s = strengthProvider().coerceIn(0f, 1f)
        if (s <= 0.004f || size.height <= 1f) return@Canvas

        val navPx = navBarHeight.toPx().coerceIn(1f, size.height)
        val seamRatio = ((size.height - navPx) / size.height).coerceIn(0.12f, 0.85f)
        val botAlpha = (if (isDark) 0.70f else 0.80f) * s
        val seamAlpha = (if (isDark) 0.24f else 0.32f) * s

        drawRect(
            brush = Brush.verticalGradient(
                0.00f to Color.Transparent,
                seamRatio to baseSurface.copy(alpha = seamAlpha),
                1.00f to baseSurface.copy(alpha = botAlpha),
            ),
        )
        drawRect(
            brush = Brush.verticalGradient(
                0.00f to Color.Transparent,
                1.00f to accent.copy(alpha = (if (isDark) 0.05f else 0.04f) * s),
            ),
        )
    }
}
