package studio.alot.volna.launcher.home.wave

import android.graphics.BitmapShader
import android.graphics.Matrix as AndroidMatrix
import android.graphics.Paint as AndroidPaint
import android.graphics.Shader as AndroidShader
import android.graphics.Typeface as AndroidTypeface
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.MutableIntState
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.delay
import studio.alot.volna.launcher.theme.LightPearlSurface
import studio.alot.volna.launcher.theme.ObsidianElevated

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.ScrollState
import kotlinx.coroutines.Job
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.geometry.Rect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.key
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.zIndex
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.launch
import studio.alot.volna.launcher.core.AppEntry
import studio.alot.volna.launcher.core.HapticsEngine
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.ui.unit.IntSize
import studio.alot.volna.launcher.core.openApp
import studio.alot.volna.launcher.core.rememberAppIcon
import studio.alot.volna.launcher.core.rememberFastDrumIconMap
import studio.alot.volna.launcher.theme.DrumFastRoundedAppIcon
import studio.alot.volna.launcher.theme.LocalIsDarkTheme
import studio.alot.volna.launcher.theme.MutedFrostText
import studio.alot.volna.launcher.theme.ObsidianSurface
import studio.alot.volna.launcher.theme.adaptiveIconJewelFrame
import studio.alot.volna.launcher.theme.adaptivePrimaryTextColor
import studio.alot.volna.launcher.theme.drumFrostedCardSurface
import studio.alot.volna.launcher.theme.specularGlass
import java.text.Normalizer
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp

@Immutable
data class AlphabetBucket(
    val letter: String,
    val apps: List<Pair<AppEntry, String>>,
)

fun transliterateToLatinForIndex(raw: String): String {
    if (raw.isBlank()) return ""
    val preFolded = buildString(raw.length) {
        for (c in raw.trim().lowercase()) {
            when (c) {
                'ё' -> append('e')
                'й' -> append('y')
                'ї' -> append("yi")
                'ў' -> append('u')
                else -> append(c)
            }
        }
    }
    val decomposed = Normalizer.normalize(preFolded, Normalizer.Form.NFD)
    val sb = StringBuilder(decomposed.length * 2)
    for (ch in decomposed) {
        val type = Character.getType(ch)
        if (type == Character.NON_SPACING_MARK.toInt() || type == Character.COMBINING_SPACING_MARK.toInt()) {
            continue
        }
        when (ch) {
            'а', 'ә' -> sb.append('a')
            'б' -> sb.append('b')
            'в' -> sb.append('v')
            'г', 'ґ', 'ғ' -> sb.append('g')
            'д' -> sb.append('d')
            'е', 'э', 'є' -> sb.append('e')
            'ж' -> sb.append("zh")
            'з' -> sb.append('z')
            'и', 'і' -> sb.append('i')
            'ы' -> sb.append('y')
            'к', 'қ' -> sb.append('k')
            'л' -> sb.append('l')
            'м' -> sb.append('m')
            'н', 'ң' -> sb.append('n')
            'о', 'ө' -> sb.append('o')
            'п' -> sb.append('p')
            'р' -> sb.append('r')
            'с' -> sb.append('s')
            'т' -> sb.append('t')
            'у', 'ү', 'ұ' -> sb.append('u')
            'ф' -> sb.append('f')
            'х', 'һ' -> sb.append('h')
            'ц' -> sb.append('c')
            'ч' -> sb.append("ch")
            'ш' -> sb.append("sh")
            'щ' -> sb.append("shch")
            'ъ', 'ь' -> Unit
            'ю' -> sb.append("yu")
            'я' -> sb.append("ya")
            else -> sb.append(ch)
        }
    }
    return sb.toString()
}

fun resolveEnglishIndexLetter(label: String): String {
    val latin = transliterateToLatinForIndex(label)
    val firstAlnum = latin.firstOrNull { it.isLetterOrDigit() } ?: return "#"
    val upper = firstAlnum.uppercaseChar()
    return if (upper in 'A'..'Z') upper.toString() else "#"
}

fun buildAlphabetBuckets(
    apps: List<AppEntry>,
    customNames: Map<String, String>,
): List<AlphabetBucket> {
    data class IndexedApp(
        val app: AppEntry,
        val displayName: String,
        val bucketLetter: String,
        val sortKey: String,
    )

    val indexed = apps.map { app ->
        val name = (customNames[app.packageName]?.takeIf { it.isNotBlank() } ?: app.label).trim()
        val sortLatin = transliterateToLatinForIndex(name)
            .dropWhile { !it.isLetterOrDigit() }
        val letter = resolveEnglishIndexLetter(name)
        IndexedApp(
            app = app,
            displayName = name,
            bucketLetter = letter,
            sortKey = sortLatin,
        )
    }

    val grouped = indexed.groupBy { it.bucketLetter }
    val latinOrder = ('A'..'Z').map { it.toString() } + "#"

    return latinOrder
        .filter { it in grouped }
        .map { letter ->
            val sortedApps = grouped[letter].orEmpty()
                .sortedWith(compareBy<IndexedApp> { it.sortKey }.thenBy { it.displayName.lowercase() })
                .map { it.app to it.displayName }
            AlphabetBucket(letter = letter, apps = sortedApps)
        }
}

fun resolveNearestLetterIndex(
    touchY: Float,
    letterCentersY: FloatArray,
    count: Int,
    railHeightPx: Float,
): Int {
    if (count <= 0) return 0
    var bestIdx = -1
    var bestDist = Float.MAX_VALUE
    for (i in 0 until minOf(count, letterCentersY.size)) {
        val cy = letterCentersY[i]
        if (!cy.isNaN()) {
            val d = abs(cy - touchY)
            if (d < bestDist) {
                bestDist = d
                bestIdx = i
            }
        }
    }
    if (bestIdx >= 0) return bestIdx
    if (railHeightPx <= 1f) return 0
    val ratio = (touchY / railHeightPx).coerceIn(0f, 0.9999f)
    return (ratio * count).toInt().coerceIn(0, count - 1)
}

/**
 * Pure helper computing target letter index when pulling/flicking vertically past an open letter folder's boundary:
 * - Negative `overscrollPx` (finger swiping UP / scrolling DOWN past bottom) advances to `currentIndex + 1` (e.g. `O -> P`).
 * - Positive `overscrollPx` (finger swiping DOWN / scrolling UP past top) returns to `currentIndex - 1` (e.g. `P -> O`).
 */
fun resolveAdjacentLetterFromOverscroll(
    currentIndex: Int,
    bucketCount: Int,
    overscrollPx: Float,
    velocityYPx: Float,
    commitDistancePx: Float,
    flickVelocityPx: Float,
    minFlickPullPx: Float,
): Int {
    if (bucketCount <= 1 || currentIndex !in 0 until bucketCount) return currentIndex
    val wantsNext = overscrollPx <= -commitDistancePx ||
        (overscrollPx <= -minFlickPullPx && velocityYPx <= -flickVelocityPx)
    if (wantsNext && currentIndex < bucketCount - 1) return currentIndex + 1

    val wantsPrev = overscrollPx >= commitDistancePx ||
        (overscrollPx >= minFlickPullPx && velocityYPx >= flickVelocityPx)
    if (wantsPrev && currentIndex > 0) return currentIndex - 1

    return currentIndex
}

/**
 * Applies 1:1 continuous drum rotation inside `[0, count - 1]` and smooth 0.22x rubber-band damping past the ends.
 */
fun applyDrumRubberBandDelta(
    currentPos: Float,
    rawDeltaSteps: Float,
    count: Int,
): Float {
    if (count <= 1) {
        return (currentPos + rawDeltaSteps * 0.20f).coerceIn(-0.30f, 0.30f)
    }
    val maxIdx = (count - 1).toFloat()
    val candidate = currentPos + rawDeltaSteps
    return when {
        candidate < 0f -> {
            val insidePart = if (currentPos > 0f) -currentPos else 0f
            val overPart = rawDeltaSteps - insidePart
            (if (currentPos > 0f) overPart * 0.22f else currentPos + rawDeltaSteps * 0.22f).coerceAtLeast(-0.36f)
        }
        candidate > maxIdx -> {
            val insidePart = if (currentPos < maxIdx) (maxIdx - currentPos) else 0f
            val overPart = rawDeltaSteps - insidePart
            (if (currentPos < maxIdx) maxIdx + overPart * 0.22f else currentPos + rawDeltaSteps * 0.22f).coerceAtMost(maxIdx + 0.36f)
        }
        else -> candidate
    }
}

/**
 * Pause-aware 1D gesture velocity smoother for 120Hz Drum controls:
 * - Filters out lift-off micro-twitches (`< jitterFloorPx`) that cause opposite-direction bounce on finger release.
 * - Zeroes velocity automatically when the user holds their finger stationary for `>= pauseResetMs` before lifting,
 *   guaranteeing "what is centered under your eye when you pause is 100% where it lands".
 */
class DrumTouchVelocityTracker(
    private val jitterFloorPx: Float = 3.5f,
    private val pauseResetMs: Long = 55L,
) {
    private var lastUptimeMs: Long = -1L
    private var lastSignificantMoveMs: Long = -1L
    private var smoothedVelocityPxPerSec: Float = 0f

    fun reset(downUptimeMs: Long) {
        lastUptimeMs = downUptimeMs
        lastSignificantMoveMs = downUptimeMs
        smoothedVelocityPxPerSec = 0f
    }

    fun recordDelta(deltaAxisPx: Float, uptimeMs: Long) {
        if (lastUptimeMs < 0L) {
            reset(uptimeMs)
            return
        }
        val dtMs = (uptimeMs - lastUptimeMs).coerceIn(4L, 90L)
        lastUptimeMs = uptimeMs

        if (abs(deltaAxisPx) >= jitterFloorPx) {
            val instVel = (deltaAxisPx / dtMs.toFloat()) * 1000f
            // If user distinctly reversed direction with meaningful travel, reset stale opposite momentum immediately
            if (smoothedVelocityPxPerSec * instVel < 0f && abs(deltaAxisPx) >= jitterFloorPx * 1.8f) {
                smoothedVelocityPxPerSec = instVel * 0.75f
            } else {
                smoothedVelocityPxPerSec = smoothedVelocityPxPerSec * 0.42f + instVel * 0.58f
            }
            lastSignificantMoveMs = uptimeMs
        } else if (uptimeMs - lastSignificantMoveMs > pauseResetMs) {
            smoothedVelocityPxPerSec = 0f
        }
    }

    fun computeReleaseVelocity(upUptimeMs: Long): Float {
        if (lastSignificantMoveMs < 0L || (upUptimeMs - lastSignificantMoveMs) > pauseResetMs) {
            return 0f
        }
        return smoothedVelocityPxPerSec.coerceIn(-4800f, 4800f)
    }
}

/**
 * Predictable Product-Grade Drum Target Solver (Pager-Detent + Capped Coast):
 * - Stationary pause before lift (`|velSteps| < 1.55`): snaps strictly to `currentDrumPos.roundToInt()`.
 * - Quick single-thumb flick (`|currentDrumPos - dragStartPos| < 0.85`): advances at most **±1** bucket (`startIndex ± 1`),
 *   so casual flicks step cleanly one letter/folder at a time (`N -> O -> P`) without flying 6 letters away!
 * - Long deliberate fast swipe (`|dragDisp| >= 0.85`): coasts smoothly by at most `±2` extra buckets strictly in the
 *   same direction as the swipe (never bouncing backward!).
 */
fun resolvePredictableDrumTargetIndex(
    startIndex: Int,
    dragStartPos: Float,
    currentDrumPos: Float,
    axisVelocityPx: Float,
    stepPx: Float,
    count: Int,
): Int {
    if (count <= 1) return 0
    val maxIdx = count - 1
    val safeStart = startIndex.coerceIn(0, maxIdx)
    val safeStep = stepPx.coerceAtLeast(40f)
    val velStepsPerSec = -axisVelocityPx / safeStep
    val dragDisp = currentDrumPos - dragStartPos
    val nearestNow = currentDrumPos.roundToInt().coerceIn(0, maxIdx)

    // 1. Finger paused or slow release -> snap strictly to the facet currently centered!
    if (abs(velStepsPerSec) < 1.55f) {
        return nearestNow
    }

    // 2. Short crisp flick -> strictly +/- 1 facet from startIndex (100% predictable 1-by-1 stepping!)
    if (abs(dragDisp) < 0.85f) {
        return when {
            velStepsPerSec >= 1.55f && dragDisp >= -0.04f -> minOf(maxIdx, maxOf(nearestNow, safeStart + 1))
            velStepsPerSec <= -1.55f && dragDisp <= 0.04f -> maxOf(0, minOf(nearestNow, safeStart - 1))
            else -> nearestNow
        }
    }

    // 3. Long deliberate drag + fast release -> bounded coast (+1..+2 extra max), never reversing against drag!
    val rawExtra = (velStepsPerSec * 0.11f).roundToInt().coerceIn(-2, 2)
    val alignedExtra = when {
        dragDisp > 0f && rawExtra < 0 -> 0
        dragDisp < 0f && rawExtra > 0 -> 0
        else -> rawExtra
    }
    return (nearestNow + alignedExtra).coerceIn(0, maxIdx)
}

/** Backwards-compatible wrapper used by callers with `dragStartPos = startIndex.toFloat()`. */
fun resolveDrumFlingTargetIndex(
    startIndex: Int,
    currentDrumPos: Float,
    axisVelocityPx: Float,
    stepPx: Float,
    count: Int,
): Int = resolvePredictableDrumTargetIndex(
    startIndex = startIndex,
    dragStartPos = startIndex.toFloat(),
    currentDrumPos = currentDrumPos,
    axisVelocityPx = axisVelocityPx,
    stepPx = stepPx,
    count = count,
)

/**
 * Computes continuous, strictly non-overlapping 1D arc displacements `deltaS` for every facet relative to `drumPos`
 * given each facet's extent (`heightPx` for vertical drum, `widthPx` for horizontal drum) and inter-card `gapPx`.
 * Guarantees zero double-exposure overlap even when adjacent cards have wildly different heights (e.g. 1-row `L` vs 4-row `S`)!
 */
/**
 * Maps a touch coordinate (`touchCoord`) on a vertical or horizontal `A–Z` rail to an exact continuous
 * floating-point bucket position `[0f .. (count - 1).toFloat()]` using measured per-letter centers.
 * - Guarantees `resolveContinuousLetterPosition(...).roundToInt() == resolveNearestLetterIndex(...)`
 *   so the active rail letter and the centered 3D drum card NEVER drift out of sync!
 * - Moves smoothly through fractional values (`12.00 -> 12.18 -> 12.45 -> 13.00`) as the finger slides,
 *   enabling 0ms 1:1 continuous 3D drum rotation without coroutine cancellation lag!
 */
fun resolveContinuousLetterPosition(
    touchCoord: Float,
    letterCenters: FloatArray,
    count: Int,
    railSpanPx: Float,
): Float {
    if (count <= 1) return 0f
    val maxIdx = count - 1
    var hasValidCenters = true
    for (i in 0 until count) {
        if (i >= letterCenters.size || letterCenters[i].isNaN()) {
            hasValidCenters = false
            break
        }
    }
    if (!hasValidCenters) {
        val safeSpan = railSpanPx.coerceAtLeast(1f)
        return ((touchCoord / safeSpan) * count - 0.5f).coerceIn(0f, maxIdx.toFloat())
    }
    if (touchCoord <= letterCenters[0]) return 0f
    if (touchCoord >= letterCenters[maxIdx]) return maxIdx.toFloat()
    for (i in 0 until maxIdx) {
        val c0 = letterCenters[i]
        val c1 = letterCenters[i + 1]
        if (touchCoord <= c1) {
            val seg = (c1 - c0).coerceAtLeast(1f)
            val frac = ((touchCoord - c0) / seg).coerceIn(0f, 1f)
            return i.toFloat() + frac
        }
    }
    return maxIdx.toFloat()
}

/**
 * Precomputes cumulative 1D card centers once (`O(N)` in `remember`) so per-frame `graphicsLayer`
 * computes any facet's non-overlapping offset in `O(1)` with **zero heap allocations**!
 */
fun buildDrumCumulativeCenters(
    cardExtentsPx: FloatArray,
    gapPx: Float,
): FloatArray {
    val n = cardExtentsPx.size
    if (n == 0) return FloatArray(0)
    val centers = FloatArray(n)
    centers[0] = 0f
    for (i in 1 until n) {
        val prevHalf = cardExtentsPx[i - 1] * 0.5f
        val curHalf = cardExtentsPx[i] * 0.5f
        centers[i] = centers[i - 1] + (prevHalf + curHalf) * 0.93f + gapPx
    }
    return centers
}

fun computeSingleCardDrumOffset(
    cardIndex: Int,
    drumPos: Float,
    cumulativeCentersPx: FloatArray,
    fallbackExtentPx: Float = 300f,
): Float {
    val n = cumulativeCentersPx.size
    if (n == 0 || cardIndex !in 0 until n) return 0f
    val maxIdx = (n - 1).toFloat()
    val camS = when {
        n == 1 -> 0f
        drumPos <= 0f -> {
            val firstStep = if (n > 1) (cumulativeCentersPx[1] - cumulativeCentersPx[0]) else fallbackExtentPx
            drumPos * firstStep
        }
        drumPos >= maxIdx -> {
            val lastStep = if (n > 1) (cumulativeCentersPx[n - 1] - cumulativeCentersPx[n - 2]) else fallbackExtentPx
            cumulativeCentersPx[n - 1] + (drumPos - maxIdx) * lastStep
        }
        else -> {
            val lo = drumPos.toInt().coerceIn(0, n - 2)
            val frac = (drumPos - lo.toFloat()).coerceIn(0f, 1f)
            cumulativeCentersPx[lo] + (cumulativeCentersPx[lo + 1] - cumulativeCentersPx[lo]) * frac
        }
    }
    return cumulativeCentersPx[cardIndex] - camS
}

fun computeNonOverlappingDrumOffsets(
    drumPos: Float,
    cardExtentsPx: FloatArray,
    gapPx: Float,
): FloatArray {
    val n = cardExtentsPx.size
    if (n == 0) return FloatArray(0)
    val centers = FloatArray(n)
    centers[0] = 0f
    for (i in 1 until n) {
        val prevHalf = cardExtentsPx[i - 1] * 0.5f
        val curHalf = cardExtentsPx[i] * 0.5f
        // Neighbor facet is scaled ~0.88x and tilted ~20deg (cos 20deg ~ 0.94), so 0.92x * halfExtent + gapPx guarantees clean air gap!
        centers[i] = centers[i - 1] + (prevHalf + curHalf) * 0.93f + gapPx
    }

    val maxIdx = (n - 1).toFloat()
    val camS = when {
        n == 1 -> 0f
        drumPos <= 0f -> {
            val firstStep = if (n > 1) (centers[1] - centers[0]) else cardExtentsPx[0]
            drumPos * firstStep
        }
        drumPos >= maxIdx -> {
            val lastStep = if (n > 1) (centers[n - 1] - centers[n - 2]) else cardExtentsPx[0]
            centers[n - 1] + (drumPos - maxIdx) * lastStep
        }
        else -> {
            val lo = drumPos.toInt().coerceIn(0, n - 2)
            val frac = (drumPos - lo.toFloat()).coerceIn(0f, 1f)
            centers[lo] + (centers[lo + 1] - centers[lo]) * frac
        }
    }
    return FloatArray(n) { idx -> centers[idx] - camS }
}

/**
 * Smoothly interpolates rail pixel coordinate (`Y` on Wave's vertical rail, `X` on Glass's horizontal rail).
 */
/**
 * Deterministic Product-Grade Gesture Priority Solver between inner letter-folder scrolling and 3D Drum rotation:
 * 1. Guards strictly against Compose's unmeasured `ScrollState().maxValue == Int.MAX_VALUE` default so non-scrolling
 *    folders (`needsVerticalScroll == false`) NEVER swallow upward finger swipes (`totalDyPx < 0`, "скролл вниз")!
 * 2. Gives priority to scrolling inside the open folder when `needsVerticalScroll == true` AND the scroll position
 *    has not yet hit the boundary in the user's swipe direction.
 * 3. As soon as the folder has no scroll OR is already at the bottom (`totalDyPx < 0` at `maxValue`) or top
 *    (`totalDyPx > 0` at `0`), returns `false` so the 3D Drum spins immediately.
 * 4. Once a gesture enters Drum Spin mode (`alreadySpinningDrum == true`), inner folder scroll is locked out (`false`)
 *    for the entire rest of that swipe gesture so the user picks their target letter first without scroll interference.
 */
fun shouldDelegateFolderGestureToInnerScroll(
    startedInsideFrontCard: Boolean,
    alreadySpinningDrum: Boolean,
    needsVerticalScroll: Boolean,
    scrollValuePx: Int,
    scrollMaxPx: Int,
    totalDyPx: Float,
): Boolean {
    if (!startedInsideFrontCard || alreadySpinningDrum || !needsVerticalScroll) return false
    if (scrollMaxPx <= 4 || scrollMaxPx >= Int.MAX_VALUE / 2) return false
    return when {
        // Finger moving UP (scrolling content DOWN toward bottom of folder)
        totalDyPx < 0f -> scrollValuePx < (scrollMaxPx - 3)
        // Finger moving DOWN (scrolling content UP toward top of folder)
        totalDyPx > 0f -> scrollValuePx > 3
        else -> false
    }
}

/**
 * Pure `O(1)` coordinate hit-tester resolving which app index (`0 until totalApps`) in a `cols`-column drum grid
 * lies under `(localX, localY)`, eliminating 100% of per-cell `Modifier.combinedClickable` node allocations.
 * [rowTopBottomPx] stores `[row0Top, row0Bottom, row1Top, row1Bottom, ...]`.
 */
fun resolveDrumGridHitAppIndex(
    localX: Float,
    localY: Float,
    gridWidthPx: Float,
    cols: Int,
    rowTopBottomPx: FloatArray,
    rowCount: Int,
    totalApps: Int,
): Int {
    if (cols <= 0 || totalApps <= 0 || gridWidthPx <= 4f || rowCount <= 0) return -1
    if (localX < 0f || localX > gridWidthPx) return -1
    val colIdx = ((localX / gridWidthPx) * cols.toFloat()).toInt().coerceIn(0, cols - 1)
    var hitRow = -1
    for (r in 0 until rowCount) {
        val base = r * 2
        if (base + 1 >= rowTopBottomPx.size) break
        val top = rowTopBottomPx[base]
        val bot = rowTopBottomPx[base + 1]
        if (!top.isNaN() && !bot.isNaN() && localY >= top - 4f && localY <= bot + 4f) {
            hitRow = r
            break
        }
    }
    if (hitRow < 0) return -1
    val appIdx = hitRow * cols + colIdx
    return if (appIdx in 0 until totalApps) appIdx else -1
}

fun interpolateDrumCoordinate(
    drumPos: Float,
    centers: FloatArray,
    count: Int,
    fallbackSpanPx: Float,
): Float {
    if (count <= 0) return -1f
    val clamped = drumPos.coerceIn(0f, (count - 1).coerceAtLeast(0).toFloat())
    val lo = clamped.toInt().coerceIn(0, count - 1)
    val hi = (lo + 1).coerceIn(0, count - 1)
    val frac = (clamped - lo.toFloat()).coerceIn(0f, 1f)
    fun centerAt(i: Int): Float {
        val c = if (i in centers.indices) centers[i] else Float.NaN
        return if (!c.isNaN()) c else (((i + 0.5f) / count.toFloat()) * fallbackSpanPx.coerceAtLeast(1f))
    }
    val cLo = centerAt(lo)
    val cHi = centerAt(hi)
    return cLo + (cHi - cLo) * frac
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WaveRecentAppsStrip(
    recentApps: List<AppEntry>,
    accent: Color,
    onLongPressApp: (AppEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (recentApps.isEmpty()) return
    val context = LocalContext.current
    val iconPx = with(LocalDensity.current) { 36.dp.roundToPx() }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .specularGlass(RoundedCornerShape(50), accentTint = accent, fillAlpha = 0.56f, cornerRadiusDp = 50.dp)
            .padding(horizontal = 14.dp, vertical = 7.dp)
            .testTag("recent-apps-strip"),
    ) {
        recentApps.take(5).forEach { app ->
            val icon = rememberAppIcon(app, iconPx)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .adaptiveIconJewelFrame(RoundedCornerShape(11.dp), accent)
                    .combinedClickable(
                        onClick = {
                            HapticsEngine.stage1Snap(context)
                            openApp(context, app)
                        },
                        onLongClick = {
                            HapticsEngine.stage1Snap(context)
                            onLongPressApp(app)
                        },
                    ),
            ) {
                icon?.let { Image(it, contentDescription = app.label, modifier = Modifier.matchParentSize()) }
            }
        }
    }
}

/**
 * Pure 3D cylinder + outer-margin-anchored scrub zoom transform solver for `WaveGaussianAlphabetRail` facets:
 * - Preserves the full outer screen margin (`>= 18.dp`, flush with `WaveHome` cards) at all times — NEVER shifting
 *   cards into or off the left screen bezel (`x < 18.dp`) when scrubbing the `A–Z` rail!
 * - Restores rich 3D optical lens zoom (`focusZoom`: `1.00x` on the centered active card vs `~0.81x` on adjacent
 *   upper/lower cards at `|rel| == 1.0`, receding to `0.75x`).
 * - Applies smooth scrub breathing zoom (`scrubZoom`: `1.00x -> 0.915x` while sliding on the `A–Z` rail, zooming
 *   forward `0.915x -> 1.00x` on release), anchored near the outer `18.dp` margin so the rail side opens `~21.dp`
 *   of extra clearance for the Gaussian `A–Z` wave arch while the left margin gently breathes `18.dp -> ~21.3.dp`.
 */
@Immutable
data class WaveDrumCardTransform(
    val visible: Boolean,
    val translationX: Float,
    val translationY: Float,
    val rotationX: Float,
    val scale: Float,
    val alpha: Float,
)

fun computeWaveDrumCardTransform(
    cardIndex: Int,
    liveDrumPos: Float,
    cumulativeCentersPx: FloatArray,
    arcScaleRefPx: Float,
    cardWidthPx: Float,
    waveScrubProgress: Float,
    leftHanded: Boolean,
): WaveDrumCardTransform {
    val rel = cardIndex.toFloat() - liveDrumPos
    if (abs(rel) > 1.35f) {
        return WaveDrumCardTransform(
            visible = false,
            translationX = 0f,
            translationY = 0f,
            rotationX = 0f,
            scale = 0.75f,
            alpha = 0f,
        )
    }
    val rawDeltaY = computeSingleCardDrumOffset(
        cardIndex = cardIndex,
        drumPos = liveDrumPos,
        cumulativeCentersPx = cumulativeCentersPx,
    )
    val safeArcRef = arcScaleRefPx.coerceAtLeast(1f)
    val normArc = (rawDeltaY / safeArcRef).coerceIn(-1.38f, 1.38f)
    val curvedTy = (sin(normArc * 0.62f) / 0.62f) * safeArcRef

    val focusZoom = (0.75f + 0.25f * exp(-(rel * rel) * 1.40f)).coerceIn(0.75f, 1f)
    val scrubProg = waveScrubProgress.coerceIn(0f, 1f)
    val scrubZoom = 1f - 0.085f * scrubProg
    val combinedScale = focusZoom * scrubZoom

    val archDir = if (leftHanded) 1f else -1f
    val halfScrubShrinkPx = cardWidthPx * 0.5f * (1f - scrubZoom)
    val tx = archDir * (halfScrubShrinkPx * 0.72f)

    val rotX = (-rel * 23f).coerceIn(-29f, 29f)
    val cardAlpha = (1f - abs(rel) * 0.56f).coerceIn(0f, 1f)

    return WaveDrumCardTransform(
        visible = cardAlpha > 0.005f,
        translationX = tx,
        translationY = curvedTy,
        rotationX = rotX,
        scale = combinedScale,
        alpha = cardAlpha,
    )
}

/**
 * Deterministic `O(1)` uniform-pitch app cell hit-tester for single-node `WaveDrumFacetCard` canvases.
 */
fun resolveUniformDrumGridHitAppIndex(
    localX: Float,
    localY: Float,
    gridWidthPx: Float,
    cols: Int,
    rowPitchPx: Float,
    totalApps: Int,
): Int {
    if (cols <= 0 || totalApps <= 0 || gridWidthPx <= 4f || rowPitchPx <= 4f) return -1
    if (localX < 0f || localX > gridWidthPx || localY < -4f) return -1
    val rowCount = ((totalApps + cols - 1) / cols).coerceAtLeast(1)
    val maxGridH = rowCount * rowPitchPx + 4f
    if (localY > maxGridH) return -1
    val colIdx = ((localX / gridWidthPx) * cols.toFloat()).toInt().coerceIn(0, cols - 1)
    val rowIdx = (localY.coerceAtLeast(0f) / rowPitchPx).toInt().coerceIn(0, rowCount - 1)
    val appIdx = rowIdx * cols + colIdx
    return if (appIdx in 0 until totalApps) appIdx else -1
}

private class CachedDrumCanvasCell(
    val cx: Float,
    val iconTopLeft: Offset,
    val iconBrush: ShaderBrush?,
    val rimBrush: Brush,
    val label: String,
    val labelBaselineY: Float,
)

/**
 * Single-node hardware-cached GPU drum card (`1` leaf `Spacer` `LayoutNode` for the entire card: frosted plate,
 * diagonal sheen, specular rim, letter badge, count pill, close glyph, rounded app icons & pre-ellipsized labels).
 * Eliminates 60+ child `LayoutNode`s and `MultiParagraph` text engines per letter card so `A–Z` scrubbing runs
 * with **zero** recompositions and **zero** layout passes at a locked 120 FPS!
 */
@Composable
private fun WaveDrumFacetCard(
    pageIdx: Int,
    bucket: AlphabetBucket,
    cols: Int,
    cardWidth: Dp,
    cardHeight: Dp,
    needsVerticalScroll: Boolean,
    maxScrollPx: Float,
    scrollState: MutableFloatState,
    pressedCardState: MutableIntState,
    pressedAppState: MutableIntState,
    fastIconMap: Map<String, ImageBitmap>,
    accent: Color,
    primaryText: Color,
    mutedText: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val baseFill = if (isDark) Color(0xFF0B101B).copy(alpha = 0.96f) else Color(0xFFF9FBFF).copy(alpha = 0.97f)
    val topSheen = if (isDark) Color.White.copy(alpha = 0.058f) else Color.White.copy(alpha = 0.62f)
    val accentWash = accent.copy(alpha = if (isDark) 0.08f else 0.068f)
    val botWash = if (isDark) ObsidianElevated.copy(alpha = 0.34f) else LightPearlSurface.copy(alpha = 0.44f)
    val rimTop = accent.copy(alpha = if (isDark) 0.54f else 0.56f)
    val rimMid = if (isDark) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.90f)
    val rimBot = accent.copy(alpha = if (isDark) 0.28f else 0.30f)

    val badgeFill = accent.copy(alpha = 0.18f)
    val countPillFill = primaryText.copy(alpha = 0.07f)
    val closeCircleFill = primaryText.copy(alpha = 0.06f)
    val pedestalFill = if (isDark) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.56f)
    val iconRimTop = if (isDark) Color.White.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.92f)
    val iconRimMid = accent.copy(alpha = if (isDark) 0.20f else 0.28f)
    val iconRimBot = if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFF0F172A).copy(alpha = 0.15f)
    val scrollThumbColor = mutedText.copy(alpha = 0.32f)

    val accentArgb = accent.toArgb()
    val primaryArgb = primaryText.toArgb()
    val mutedArgb = mutedText.toArgb()

    Spacer(
        modifier = modifier
            .width(cardWidth)
            .height(cardHeight)
            .drawWithCache {
                val rPx = 26.dp.toPx()
                val cardCr = CornerRadius(rPx, rPx)
                val cardStrokePx = 1.25.dp.toPx()
                val sheenBrush = Brush.linearGradient(
                    colors = listOf(topSheen, accentWash, botWash),
                    start = Offset.Zero,
                    end = Offset(size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f)),
                )
                val cardRimBrush = Brush.linearGradient(
                    colors = listOf(rimTop, rimMid, rimBot),
                    start = Offset.Zero,
                    end = Offset(size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f)),
                )

                val padX = 11.dp.toPx()
                val padY = 10.dp.toPx()
                val hdrH = 34.dp.toPx()
                val hdrCenterY = padY + hdrH * 0.5f

                val badgeSizePx = 30.dp.toPx()
                val badgeLeft = padX + 6.dp.toPx()
                val badgeTop = hdrCenterY - badgeSizePx * 0.5f
                val badgeCr = CornerRadius(10.dp.toPx(), 10.dp.toPx())

                val letterPaint = TextPaint(AndroidPaint.ANTI_ALIAS_FLAG or AndroidPaint.SUBPIXEL_TEXT_FLAG).apply {
                    color = accentArgb
                    textSize = 17.sp.toPx()
                    typeface = AndroidTypeface.DEFAULT_BOLD
                    textAlign = AndroidPaint.Align.CENTER
                }
                val letterFm = letterPaint.fontMetrics
                val letterBaselineY = hdrCenterY - (letterFm.ascent + letterFm.descent) * 0.5f

                val countStr = bucket.apps.size.toString()
                val countPaint = TextPaint(AndroidPaint.ANTI_ALIAS_FLAG or AndroidPaint.SUBPIXEL_TEXT_FLAG).apply {
                    color = mutedArgb
                    textSize = 12.sp.toPx()
                    typeface = AndroidTypeface.create("sans-serif-medium", AndroidTypeface.NORMAL)
                    textAlign = AndroidPaint.Align.CENTER
                }
                val countFm = countPaint.fontMetrics
                val countTextW = countPaint.measureText(countStr)
                val pillW = maxOf(26.dp.toPx(), countTextW + 16.dp.toPx())
                val pillH = 22.dp.toPx()
                val pillLeft = badgeLeft + badgeSizePx + 8.dp.toPx()
                val pillTop = hdrCenterY - pillH * 0.5f
                val pillCr = CornerRadius(pillH * 0.5f, pillH * 0.5f)
                val countBaselineY = hdrCenterY - (countFm.ascent + countFm.descent) * 0.5f

                val closeRadiusPx = 16.dp.toPx()
                val closeCenter = Offset(size.width - padX - 4.dp.toPx() - closeRadiusPx, hdrCenterY)
                val closeArmPx = 4.3.dp.toPx()
                val closeStrokePx = 1.6.dp.toPx()

                val gridLeft = padX
                val gridW = (size.width - padX * 2f).coerceAtLeast(1f)
                val gridTop = padY + hdrH + 6.dp.toPx()
                val gridBottom = (size.height - padY).coerceAtLeast(gridTop + 1f)
                val cellW = gridW / cols.coerceAtLeast(1).toFloat()
                val rowPitchPx = 76.dp.toPx()
                val iconSizePx = 42.dp.toPx()
                val iconSize = Size(iconSizePx, iconSizePx)
                val iconCr = CornerRadius(13.dp.toPx(), 13.dp.toPx())
                val iconRimStroke = 1.35.dp.toPx()

                val labelPaint = TextPaint(AndroidPaint.ANTI_ALIAS_FLAG or AndroidPaint.SUBPIXEL_TEXT_FLAG).apply {
                    color = primaryArgb
                    textSize = 10.5.sp.toPx()
                    typeface = AndroidTypeface.DEFAULT
                    textAlign = AndroidPaint.Align.CENTER
                }
                val labelFm = labelPaint.fontMetrics
                val maxLabelWidthPx = (cellW - 6.dp.toPx()).coerceAtLeast(12f)

                val cells = Array(bucket.apps.size) { idx ->
                    val r = idx / cols
                    val c = idx % cols
                    val cx = gridLeft + (c + 0.5f) * cellW
                    val iconLeft = cx - iconSizePx * 0.5f
                    val iconTop = gridTop + r * rowPitchPx + 4.dp.toPx()
                    val (app, displayName) = bucket.apps[idx]
                    val bmp = fastIconMap[app.key]
                    val shaderBrush = bmp?.let { img ->
                        val abmp = img.asAndroidBitmap()
                        val bw = abmp.width.coerceAtLeast(1).toFloat()
                        val bh = abmp.height.coerceAtLeast(1).toFloat()
                        val shader = BitmapShader(abmp, AndroidShader.TileMode.CLAMP, AndroidShader.TileMode.CLAMP)
                        val m = AndroidMatrix().apply {
                            setScale(iconSizePx / bw, iconSizePx / bh)
                            postTranslate(iconLeft, iconTop)
                        }
                        shader.setLocalMatrix(m)
                        ShaderBrush(shader)
                    }
                    val cellRimBrush = Brush.linearGradient(
                        colors = listOf(iconRimTop, iconRimMid, iconRimBot),
                        start = Offset(iconLeft, iconTop),
                        end = Offset(iconLeft + iconSizePx, iconTop + iconSizePx),
                    )
                    val ellipsized = TextUtils.ellipsize(
                        displayName,
                        labelPaint,
                        maxLabelWidthPx,
                        TextUtils.TruncateAt.END,
                    ).toString()
                    val labelBaseY = iconTop + iconSizePx + 4.dp.toPx() - labelFm.ascent
                    CachedDrumCanvasCell(
                        cx = cx,
                        iconTopLeft = Offset(iconLeft, iconTop),
                        iconBrush = shaderBrush,
                        rimBrush = cellRimBrush,
                        label = ellipsized,
                        labelBaselineY = labelBaseY,
                    )
                }

                val scrollbarW = 2.5.dp.toPx()
                val scrollbarRightX = size.width - 4.5.dp.toPx()

                onDrawBehind {
                    drawRoundRect(color = baseFill, cornerRadius = cardCr)
                    drawRoundRect(brush = sheenBrush, cornerRadius = cardCr)
                    drawRoundRect(brush = cardRimBrush, cornerRadius = cardCr, style = Stroke(width = cardStrokePx))

                    // Header: Letter Badge + App Count Pill + Crisp Vector Close Button
                    drawRoundRect(
                        color = badgeFill,
                        topLeft = Offset(badgeLeft, badgeTop),
                        size = Size(badgeSizePx, badgeSizePx),
                        cornerRadius = badgeCr,
                    )
                    drawContext.canvas.nativeCanvas.drawText(
                        bucket.letter,
                        badgeLeft + badgeSizePx * 0.5f,
                        letterBaselineY,
                        letterPaint,
                    )

                    drawRoundRect(
                        color = countPillFill,
                        topLeft = Offset(pillLeft, pillTop),
                        size = Size(pillW, pillH),
                        cornerRadius = pillCr,
                    )
                    drawContext.canvas.nativeCanvas.drawText(
                        countStr,
                        pillLeft + pillW * 0.5f,
                        countBaselineY,
                        countPaint,
                    )

                    drawCircle(color = closeCircleFill, radius = closeRadiusPx, center = closeCenter)
                    drawLine(
                        color = mutedText,
                        start = Offset(closeCenter.x - closeArmPx, closeCenter.y - closeArmPx),
                        end = Offset(closeCenter.x + closeArmPx, closeCenter.y + closeArmPx),
                        strokeWidth = closeStrokePx,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = mutedText,
                        start = Offset(closeCenter.x + closeArmPx, closeCenter.y - closeArmPx),
                        end = Offset(closeCenter.x - closeArmPx, closeCenter.y + closeArmPx),
                        strokeWidth = closeStrokePx,
                        cap = StrokeCap.Round,
                    )

                    val activePressApp = if (pressedCardState.intValue == pageIdx) pressedAppState.intValue else -1

                    fun drawSingleCell(idx: Int, cell: CachedDrumCanvasCell) {
                        if (idx == activePressApp) {
                            withTransform({
                                scale(
                                    scaleX = 0.90f,
                                    scaleY = 0.90f,
                                    pivot = Offset(cell.cx, cell.iconTopLeft.y + iconSizePx * 0.6f),
                                )
                            }) {
                                drawRoundRect(color = pedestalFill, topLeft = cell.iconTopLeft, size = iconSize, cornerRadius = iconCr)
                                if (cell.iconBrush != null) {
                                    drawRoundRect(brush = cell.iconBrush, topLeft = cell.iconTopLeft, size = iconSize, cornerRadius = iconCr)
                                }
                                drawRoundRect(
                                    brush = cell.rimBrush,
                                    topLeft = cell.iconTopLeft,
                                    size = iconSize,
                                    cornerRadius = iconCr,
                                    style = Stroke(width = iconRimStroke),
                                )
                                drawContext.canvas.nativeCanvas.drawText(cell.label, cell.cx, cell.labelBaselineY, labelPaint)
                            }
                        } else {
                            drawRoundRect(color = pedestalFill, topLeft = cell.iconTopLeft, size = iconSize, cornerRadius = iconCr)
                            if (cell.iconBrush != null) {
                                drawRoundRect(brush = cell.iconBrush, topLeft = cell.iconTopLeft, size = iconSize, cornerRadius = iconCr)
                            }
                            drawRoundRect(
                                brush = cell.rimBrush,
                                topLeft = cell.iconTopLeft,
                                size = iconSize,
                                cornerRadius = iconCr,
                                style = Stroke(width = iconRimStroke),
                            )
                            drawContext.canvas.nativeCanvas.drawText(cell.label, cell.cx, cell.labelBaselineY, labelPaint)
                        }
                    }

                    if (needsVerticalScroll && maxScrollPx > 1f) {
                        val scrollY = scrollState.floatValue.coerceIn(0f, maxScrollPx)
                        val visTop = gridTop + scrollY - rowPitchPx
                        val visBot = gridBottom + scrollY + 12f
                        clipRect(left = 0f, top = gridTop, right = size.width, bottom = gridBottom) {
                            withTransform({ translate(top = -scrollY) }) {
                                for (i in cells.indices) {
                                    val cell = cells[i]
                                    if (cell.iconTopLeft.y in visTop..visBot) {
                                        drawSingleCell(i, cell)
                                    }
                                }
                            }
                        }
                        val viewportH = (gridBottom - gridTop).coerceAtLeast(1f)
                        val totalH = viewportH + maxScrollPx
                        val thumbH = (viewportH * (viewportH / totalH)).coerceIn(22.dp.toPx(), viewportH * 0.75f)
                        val thumbTravel = (viewportH - thumbH).coerceAtLeast(0f)
                        val thumbTop = gridTop + (scrollY / maxScrollPx) * thumbTravel
                        drawRoundRect(
                            color = scrollThumbColor,
                            topLeft = Offset(scrollbarRightX - scrollbarW, thumbTop),
                            size = Size(scrollbarW, thumbH),
                            cornerRadius = CornerRadius(scrollbarW * 0.5f, scrollbarW * 0.5f),
                        )
                    } else {
                        for (i in cells.indices) {
                            drawSingleCell(i, cells[i])
                        }
                    }
                }
            },
    )
}

/**
 * Unified English `A–Z` Gaussian Alphabet Wave & Locked 120 FPS Zero-Recomposition 3D Vertical Drum:
 * - Preserves a generous `>= 18.dp` outer screen margin at rest and during active `A–Z` rail scrubbing.
 * - Combines 3D cylinder optical depth zoom (`1.00x` center vs `~0.81x` neighbors), scrub breathing zoom
 *   (`0.915x <-> 1.00x`), and modal open/close zoom (`0.91x <-> 1.00x`).
 * - Renders every letter card and the `A–Z` rail as single leaf GPU canvases (`0` recompositions and `0` layout
 *   passes across `A -> Z` transitions).
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalAnimationApi::class)
@Composable
fun BoxScope.WaveGaussianAlphabetRail(
    buckets: List<AlphabetBucket>,
    edgeInsetDp: Int,
    leftHanded: Boolean,
    accent: Color,
    railAlpha: Float = 1f,
    onPopupOpenChange: (Boolean) -> Unit = {},
    onLongPressApp: (AppEntry) -> Unit,
) {
    if (buckets.isEmpty()) return
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()
    val mutedText = MutedFrostText
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val scope = rememberCoroutineScope()

    var railHeightPx by remember { mutableFloatStateOf(1f) }
    var railBoundsInRoot by remember { mutableStateOf(Rect.Zero) }
    var stageBoundsInRoot by remember { mutableStateOf(Rect.Zero) }
    var modalRootOrigin by remember { mutableStateOf(Offset.Zero) }
    var stageSizePx by remember { mutableStateOf(IntSize.Zero) }

    val letterCentersY = remember(buckets.size) { FloatArray(buckets.size) { Float.NaN } }
    val cardScrollStates = remember(buckets.size) { Array(buckets.size) { mutableFloatStateOf(0f) } }
    val pressedCardState = remember(buckets.size) { mutableIntStateOf(-1) }
    val pressedAppState = remember(buckets.size) { mutableIntStateOf(-1) }

    // Strict state separation: `isPopupOpen` flips ONLY on open/close (once!), while `activeBucketIdx`,
    // `drumPosition`, and `scrubY` are NEVER read in composition scope — guaranteeing 0 recompositions during A->Z!
    var isPopupOpen by remember(buckets.size) { mutableStateOf(false) }
    var activeBucketIdx by remember(buckets.size) { mutableIntStateOf(0) }
    var retainedIndexForExit by remember { mutableIntStateOf(0) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubY by remember { mutableFloatStateOf(-1f) }

    var drumPosition by remember(buckets.size) { mutableFloatStateOf(0f) }
    var settleJob by remember { mutableStateOf<Job?>(null) }
    var innerFlingJob by remember { mutableStateOf<Job?>(null) }
    var isDrumDragging by remember { mutableStateOf(false) }

    val drumStepPx = with(density) { 92.dp.toPx() }
    val interCardGapPx = with(density) { 14.dp.toPx() }
    val jitterFloorPx = with(density) { 1.3.dp.toPx() }
    val rowPitchPx = with(density) { 76.dp.toPx() }
    val iconPx = with(density) { 42.dp.roundToPx() }

    val allDrumApps = remember(buckets) {
        buckets.flatMap { b -> b.apps.map { it.first } }
    }
    val fastIconMap = rememberFastDrumIconMap(apps = allDrumApps, sizePx = iconPx)

    LaunchedEffect(isPopupOpen) {
        onPopupOpenChange(isPopupOpen)
        if (!isPopupOpen) {
            pressedCardState.intValue = -1
            pressedAppState.intValue = -1
        }
    }

    val liveBuckets by rememberUpdatedState(buckets)
    val liveBucketCount by rememberUpdatedState(buckets.size)
    val liveIsPopupOpen by rememberUpdatedState(isPopupOpen)
    val liveIsScrubbing by rememberUpdatedState(isScrubbing)
    val liveOnLongPressApp by rememberUpdatedState(onLongPressApp)

    fun resetOffCenterScrolls(centerIdx: Int) {
        for (i in cardScrollStates.indices) {
            if (abs(i - centerIdx) > 1 && cardScrollStates[i].floatValue != 0f) {
                cardScrollStates[i].floatValue = 0f
            }
        }
    }

    fun syncSelectedAndTickFromDrum(posVal: Float) {
        if (!liveIsPopupOpen || liveBucketCount <= 0) return
        val rounded = posVal.roundToInt().coerceIn(0, liveBucketCount - 1)
        retainedIndexForExit = rounded
        if (rounded != activeBucketIdx) {
            activeBucketIdx = rounded
            resetOffCenterScrolls(rounded)
            HapticsEngine.alphabetTick(context, rounded)
        }
    }

    fun launchDrumSpring(
        targetIdxFloat: Float,
        initialVelStepsPerSec: Float = 0f,
        stiffness: Float = 820f,
        damping: Float = 0.88f,
        tickAlongWay: Boolean = false,
    ) {
        settleJob?.cancel()
        val startVal = if (abs(targetIdxFloat - drumPosition) > 1.6f) {
            val dir = if (targetIdxFloat > drumPosition) 1f else -1f
            targetIdxFloat - dir * 1.45f
        } else {
            drumPosition
        }
        drumPosition = startVal
        if (abs(targetIdxFloat - startVal) < 0.003f && abs(initialVelStepsPerSec) < 0.05f) {
            drumPosition = targetIdxFloat
            return
        }
        settleJob = scope.launch {
            animate(
                initialValue = startVal,
                targetValue = targetIdxFloat,
                initialVelocity = initialVelStepsPerSec.coerceIn(-18f, 18f),
                animationSpec = waveSpring(dampingRatio = damping, stiffness = stiffness),
            ) { value, _ ->
                drumPosition = value
                if (tickAlongWay) syncSelectedAndTickFromDrum(value)
            }
        }
    }

    val maxArchPx = with(density) { 44.dp.toPx() }
    val sigmaPx = with(density) { 54.dp.toPx() }
    val archDirection = if (leftHanded) 1f else -1f
    val railAlignment = if (leftHanded) Alignment.CenterStart else Alignment.CenterEnd

    val isDark = LocalIsDarkTheme.current
    val alphabetSyncSpring = waveSpring<Float>(dampingRatio = 0.90f, stiffness = 520f)
    val veilFadeSpring = waveSpring<Float>(dampingRatio = 1.0f, stiffness = 520f)

    // Smooth GPU-only scrub zoom state (`0f .. 1f`) read strictly in RenderThread `.graphicsLayer` and rail `Canvas`!
    val waveScrubProgressState = animateFloatAsState(
        targetValue = if (isScrubbing) 1f else 0f,
        animationSpec = waveSpring(dampingRatio = 0.84f, stiffness = 520f),
        label = "alphabetWaveScrubProgress",
    )

    // Outer non-rail margin is strictly 18.dp (matching WaveHome's sidePadStart = 18.dp)!
    val outerMarginDp = 18.dp
    val baseClearanceDp = (56 + edgeInsetDp).dp

    val fallbackStageWidthDp = (configuration.screenWidthDp.dp - outerMarginDp - baseClearanceDp).coerceAtLeast(220.dp)
    val fallbackStageHeightDp = (configuration.screenHeightDp.dp - 104.dp).coerceAtLeast(320.dp)
    val stageWidthDp = if (stageSizePx.width > 0) with(density) { stageSizePx.width.toDp() } else fallbackStageWidthDp
    val stageHeightDp = if (stageSizePx.height > 0) with(density) { stageSizePx.height.toDp() } else fallbackStageHeightDp
    val maxAllowedHeight = (stageHeightDp - 32.dp).coerceAtLeast(220.dp)
    val maxAllowedHeightPx = with(density) { maxAllowedHeight.toPx() }
    val cardWidth = stageWidthDp.coerceAtMost(316.dp)
    val cardWidthPx = with(density) { cardWidth.toPx() }
    val stageWidthPxResolved = with(density) { stageWidthDp.toPx() }
    val stageHeightPxResolved = with(density) { stageHeightDp.toPx() }
    val arcScaleRefPx = with(density) { 360.dp.toPx() }

    val bucketCols = remember(buckets) {
        IntArray(buckets.size) { i ->
            val sz = buckets[i].apps.size
            when {
                sz >= 7 -> 4
                sz >= 3 -> 3
                else -> sz.coerceAtLeast(2)
            }
        }
    }
    val cardNaturalHeightsDp = remember(buckets, bucketCols) {
        buckets.mapIndexed { i, b ->
            val cols = bucketCols[i]
            val rows = ceil(b.apps.size.toFloat() / cols.toFloat()).toInt().coerceAtLeast(1)
            (rows * 76 + 60).dp
        }
    }
    val cardHeightsDp = remember(cardNaturalHeightsDp, maxAllowedHeight) {
        cardNaturalHeightsDp.map { minOf(it, maxAllowedHeight) }
    }
    val cardHeightsPx = remember(cardHeightsDp, density, maxAllowedHeightPx) {
        FloatArray(cardHeightsDp.size) { i ->
            with(density) { cardHeightsDp[i].toPx() }.coerceAtMost(maxAllowedHeightPx)
        }
    }
    val cardMaxScrollPx = remember(cardNaturalHeightsDp, cardHeightsDp, density) {
        FloatArray(cardHeightsDp.size) { i ->
            with(density) { (cardNaturalHeightsDp[i] - cardHeightsDp[i]).coerceAtLeast(0.dp).toPx() }
        }
    }
    val cumulativeCentersY = remember(cardHeightsPx, interCardGapPx) {
        buildDrumCumulativeCenters(cardHeightsPx, interCardGapPx)
    }

    val liveCardWidthPx by rememberUpdatedState(cardWidthPx)
    val liveStageWidthPx by rememberUpdatedState(stageWidthPxResolved)
    val liveStageHeightPx by rememberUpdatedState(stageHeightPxResolved)
    val liveCardHeightsPx by rememberUpdatedState(cardHeightsPx)
    val liveCardMaxScrollPx by rememberUpdatedState(cardMaxScrollPx)
    val liveCumulativeCentersY by rememberUpdatedState(cumulativeCentersY)
    val liveBucketCols by rememberUpdatedState(bucketCols)

    // Layer 1 & 2 Unified (zIndex = 2f): Edge-to-Edge Frosted Veil + Zoom-In/Out 120 FPS Zero-Recomposition 3D Drum
    AnimatedVisibility(
        visible = isPopupOpen,
        enter = fadeIn(veilFadeSpring),
        exit = fadeOut(veilFadeSpring),
        modifier = Modifier
            .fillMaxSize()
            .zIndex(2f),
    ) {
        val veilBrush = remember(isDark, accent) {
            if (isDark) {
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF060A14).copy(alpha = 0.56f),
                        accent.copy(alpha = 0.11f),
                        Color(0xFF060A14).copy(alpha = 0.62f),
                    ),
                )
            } else {
                Brush.verticalGradient(
                    listOf(
                        Color(0xFFEEF3FA).copy(alpha = 0.60f),
                        accent.copy(alpha = 0.10f),
                        Color(0xFFE4ECF7).copy(alpha = 0.66f),
                    ),
                )
            }
        }

        val stageTransformOrigin = TransformOrigin(if (leftHanded) 0.16f else 0.84f, 0.5f)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(veilBrush)
                .onGloballyPositioned { modalRootOrigin = it.boundsInRoot().topLeft }
                .pointerInput(buckets.size, leftHanded) {
                    val slop = viewConfiguration.touchSlop
                    val closeZoneWidthPx = 54.dp.toPx()
                    val closeZoneHeightPx = 50.dp.toPx()
                    val gridPadXPx = 11.dp.toPx()
                    val gridTopInCardPx = 50.dp.toPx()
                    val gridBottomPadPx = 10.dp.toPx()
                    val velTracker = DrumTouchVelocityTracker(jitterFloorPx = jitterFloorPx, pauseResetMs = 55L)

                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        val downRoot = modalRootOrigin + down.position
                        if (railBoundsInRoot.inflate(4.dp.toPx()).contains(downRoot)) return@awaitEachGesture
                        if (liveIsScrubbing || liveBucketCount <= 0) return@awaitEachGesture

                        innerFlingJob?.cancel()
                        val curFrontIdx = drumPosition.roundToInt().coerceIn(0, liveBucketCount - 1)
                        val curW = liveCardWidthPx
                        val curH = liveCardHeightsPx.getOrElse(curFrontIdx) { 260f }
                        val stgW = liveStageWidthPx
                        val stgH = liveStageHeightPx
                        val baseLeft = if (leftHanded) 0f else (stgW - curW).coerceAtLeast(0f)
                        val baseTop = (stgH - curH) * 0.5f
                        val tf = computeWaveDrumCardTransform(
                            cardIndex = curFrontIdx,
                            liveDrumPos = drumPosition,
                            cumulativeCentersPx = liveCumulativeCentersY,
                            arcScaleRefPx = arcScaleRefPx,
                            cardWidthPx = curW,
                            waveScrubProgress = waveScrubProgressState.value,
                            leftHanded = leftHanded,
                        )
                        val cardCenterX = baseLeft + curW * 0.5f + tf.translationX
                        val cardCenterY = baseTop + curH * 0.5f + tf.translationY
                        val sx = downRoot.x - stageBoundsInRoot.left
                        val sy = downRoot.y - stageBoundsInRoot.top
                        val invScale = 1f / tf.scale.coerceAtLeast(0.5f)
                        val cardLocalX = (sx - cardCenterX) * invScale + curW * 0.5f
                        val cardLocalY = (sy - cardCenterY) * invScale + curH * 0.5f

                        val startedInsideFrontCard = stageBoundsInRoot.width > 1f &&
                            cardLocalX in 0f..curW &&
                            cardLocalY in 0f..curH

                        val hitCloseBtn = startedInsideFrontCard &&
                            cardLocalX >= (curW - closeZoneWidthPx) &&
                            cardLocalY <= closeZoneHeightPx

                        val frontBucket = liveBuckets.getOrNull(curFrontIdx)
                        val frontCols = liveBucketCols.getOrElse(curFrontIdx) { 4 }
                        val frontMaxScroll = liveCardMaxScrollPx.getOrElse(curFrontIdx) { 0f }
                        val needsScroll = frontMaxScroll > 2f
                        val gridW = (curW - gridPadXPx * 2f).coerceAtLeast(1f)

                        val hitAppIdx = if (startedInsideFrontCard && !hitCloseBtn && frontBucket != null &&
                            cardLocalY >= gridTopInCardPx && cardLocalY <= (curH - gridBottomPadPx)
                        ) {
                            resolveUniformDrumGridHitAppIndex(
                                localX = cardLocalX - gridPadXPx,
                                localY = (cardLocalY - gridTopInCardPx) + cardScrollStates[curFrontIdx].floatValue,
                                gridWidthPx = gridW,
                                cols = frontCols,
                                rowPitchPx = rowPitchPx,
                                totalApps = frontBucket.apps.size,
                            )
                        } else {
                            -1
                        }

                        if (hitAppIdx >= 0) {
                            pressedCardState.intValue = curFrontIdx
                            pressedAppState.intValue = hitAppIdx
                        } else {
                            pressedCardState.intValue = -1
                            pressedAppState.intValue = -1
                        }

                        var longPressFired = false
                        var longPressJob: Job? = if (hitAppIdx >= 0 && frontBucket != null) {
                            scope.launch {
                                delay(420L)
                                if (!longPressFired) {
                                    longPressFired = true
                                    pressedCardState.intValue = -1
                                    pressedAppState.intValue = -1
                                    val targetApp = frontBucket.apps.getOrNull(hitAppIdx)?.first
                                    if (targetApp != null) {
                                        HapticsEngine.stage1Snap(context)
                                        settleJob?.cancel()
                                        isPopupOpen = false
                                        isScrubbing = false
                                        isDrumDragging = false
                                        liveOnLongPressApp(targetApp)
                                    }
                                }
                            }
                        } else {
                            null
                        }

                        val startPos = down.position
                        var lastY = startPos.y
                        var maxDist = 0f
                        var spinningDrum = false
                        var scrollingInner = false
                        var abortedHorizontal = false
                        var dragStartIdx = curFrontIdx
                        var dragStartDrumPos = drumPosition

                        velTracker.reset(down.uptimeMillis)

                        try {
                            while (true) {
                                val ev = awaitPointerEvent(PointerEventPass.Initial)
                                val ptr = ev.changes.firstOrNull { it.id == down.id }
                                    ?: ev.changes.firstOrNull { it.pressed }

                                if (longPressFired) {
                                    ev.changes.forEach { it.consume() }
                                    if (ptr == null || !ptr.pressed) break
                                    continue
                                }

                                if (ptr == null || !ptr.pressed) {
                                    longPressJob?.cancel()
                                    longPressJob = null
                                    pressedCardState.intValue = -1
                                    pressedAppState.intValue = -1

                                    if (spinningDrum) {
                                        ev.changes.forEach { it.consume() }
                                        isDrumDragging = false
                                        val upTime = ptr?.uptimeMillis ?: System.currentTimeMillis()
                                        val relVelY = velTracker.computeReleaseVelocity(upTime)
                                        val targetIdx = resolvePredictableDrumTargetIndex(
                                            startIndex = dragStartIdx,
                                            dragStartPos = dragStartDrumPos,
                                            currentDrumPos = drumPosition,
                                            axisVelocityPx = relVelY,
                                            stepPx = drumStepPx,
                                            count = liveBucketCount,
                                        )
                                        retainedIndexForExit = targetIdx
                                        if (targetIdx != activeBucketIdx) {
                                            activeBucketIdx = targetIdx
                                            resetOffCenterScrolls(targetIdx)
                                            HapticsEngine.alphabetTick(context, targetIdx)
                                        }
                                        val handoffVelSteps = -relVelY / drumStepPx
                                        launchDrumSpring(
                                            targetIdxFloat = targetIdx.toFloat(),
                                            initialVelStepsPerSec = handoffVelSteps,
                                            stiffness = 820f,
                                            damping = 0.90f,
                                            tickAlongWay = true,
                                        )
                                    } else if (scrollingInner) {
                                        ev.changes.forEach { it.consume() }
                                        val upTime = ptr?.uptimeMillis ?: System.currentTimeMillis()
                                        val relVelY = velTracker.computeReleaseVelocity(upTime)
                                        if (abs(relVelY) > 140f && frontMaxScroll > 2f) {
                                            val startScroll = cardScrollStates[curFrontIdx].floatValue
                                            val targetScroll = (startScroll - relVelY * 0.22f).coerceIn(0f, frontMaxScroll)
                                            innerFlingJob = scope.launch {
                                                animate(
                                                    initialValue = startScroll,
                                                    targetValue = targetScroll,
                                                    initialVelocity = -relVelY,
                                                    animationSpec = waveSpring(dampingRatio = 0.96f, stiffness = 340f),
                                                ) { v, _ ->
                                                    cardScrollStates[curFrontIdx].floatValue = v.coerceIn(0f, frontMaxScroll)
                                                }
                                            }
                                        }
                                    } else if (!abortedHorizontal && maxDist < slop * 0.88f) {
                                        ev.changes.forEach { it.consume() }
                                        if (!startedInsideFrontCard || hitCloseBtn) {
                                            if (hitCloseBtn) HapticsEngine.stage1Snap(context)
                                            settleJob?.cancel()
                                            isPopupOpen = false
                                            isScrubbing = false
                                            isDrumDragging = false
                                        } else if (hitAppIdx >= 0 && frontBucket != null) {
                                            val targetApp = frontBucket.apps.getOrNull(hitAppIdx)?.first
                                            if (targetApp != null) {
                                                HapticsEngine.stage1Snap(context)
                                                settleJob?.cancel()
                                                isPopupOpen = false
                                                isScrubbing = false
                                                isDrumDragging = false
                                                openApp(context, targetApp)
                                            }
                                        }
                                    }
                                    break
                                }

                                if (liveIsScrubbing || abortedHorizontal) break

                                val dist = (ptr.position - startPos).getDistance()
                                if (dist > maxDist) maxDist = dist
                                if (maxDist > slop * 0.65f) {
                                    longPressJob?.cancel()
                                    longPressJob = null
                                    if (pressedAppState.intValue >= 0) {
                                        pressedCardState.intValue = -1
                                        pressedAppState.intValue = -1
                                    }
                                }

                                val totalDx = ptr.position.x - startPos.x
                                val totalDy = ptr.position.y - startPos.y

                                if (!spinningDrum && !scrollingInner) {
                                    val thresh = if (startedInsideFrontCard) slop * 0.56f else slop * 0.40f
                                    if (abs(totalDx) > slop && abs(totalDx) > abs(totalDy) * 1.30f) {
                                        abortedHorizontal = true
                                        break
                                    }
                                    if (abs(totalDy) > thresh && abs(totalDy) >= abs(totalDx) * 0.75f) {
                                        val curScrollPx = cardScrollStates[curFrontIdx].floatValue.roundToInt()
                                        val maxScrollInt = frontMaxScroll.roundToInt()
                                        val delegateToFolderScroll = shouldDelegateFolderGestureToInnerScroll(
                                            startedInsideFrontCard = startedInsideFrontCard,
                                            alreadySpinningDrum = false,
                                            needsVerticalScroll = needsScroll,
                                            scrollValuePx = curScrollPx,
                                            scrollMaxPx = maxScrollInt,
                                            totalDyPx = totalDy,
                                        )
                                        if (delegateToFolderScroll) {
                                            scrollingInner = true
                                            lastY = ptr.position.y
                                            velTracker.reset(ptr.uptimeMillis)
                                            ptr.consume()
                                        } else {
                                            settleJob?.cancel()
                                            spinningDrum = true
                                            isDrumDragging = true
                                            dragStartIdx = curFrontIdx
                                            dragStartDrumPos = drumPosition
                                            val initialStep = -(totalDy * 0.48f) / drumStepPx
                                            drumPosition = applyDrumRubberBandDelta(drumPosition, initialStep, liveBucketCount)
                                            syncSelectedAndTickFromDrum(drumPosition)
                                            lastY = ptr.position.y
                                            velTracker.reset(ptr.uptimeMillis)
                                            ptr.consume()
                                        }
                                    }
                                } else if (scrollingInner) {
                                    ptr.consume()
                                    val dy = ptr.position.y - lastY
                                    lastY = ptr.position.y
                                    velTracker.recordDelta(dy, ptr.uptimeMillis)
                                    val nextScroll = (cardScrollStates[curFrontIdx].floatValue - dy).coerceIn(0f, frontMaxScroll)
                                    cardScrollStates[curFrontIdx].floatValue = nextScroll
                                } else {
                                    // Strict Drum Mode Lock: ignore inner folder scroll for the entire rest of this swipe!
                                    ptr.consume()
                                    val dy = ptr.position.y - lastY
                                    lastY = ptr.position.y
                                    velTracker.recordDelta(dy, ptr.uptimeMillis)
                                    val nextPos = applyDrumRubberBandDelta(
                                        currentPos = drumPosition,
                                        rawDeltaSteps = -dy / drumStepPx,
                                        count = liveBucketCount,
                                    )
                                    drumPosition = nextPos
                                    syncSelectedAndTickFromDrum(nextPos)
                                }
                            }
                        } finally {
                            longPressJob?.cancel()
                            pressedCardState.intValue = -1
                            pressedAppState.intValue = -1
                            if (spinningDrum) {
                                isDrumDragging = false
                            }
                        }
                    }
                }
                .testTag("alphabet-outside-scrim"),
        ) {
            // Drum Stage: zooms in (0.91x -> 1.00x) on open & zooms out (1.00x -> 0.91x) on close,
            // keeping >= 18.dp outer safe margin on the non-rail side at all times!
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(if (leftHanded) Alignment.CenterStart else Alignment.CenterEnd)
                    .fillMaxSize()
                    .animateEnterExit(
                        enter = scaleIn(
                            animationSpec = alphabetSyncSpring,
                            initialScale = 0.91f,
                            transformOrigin = stageTransformOrigin,
                        ),
                        exit = scaleOut(
                            animationSpec = alphabetSyncSpring,
                            targetScale = 0.91f,
                            transformOrigin = stageTransformOrigin,
                        ),
                    )
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(
                        start = if (leftHanded) baseClearanceDp else outerMarginDp,
                        end = if (leftHanded) outerMarginDp else baseClearanceDp,
                        top = 20.dp,
                        bottom = 20.dp,
                    )
                    .onGloballyPositioned { stageBoundsInRoot = it.boundsInRoot() }
                    .onSizeChanged { stageSizePx = it }
                    .testTag("alphabet-wave-popup"),
            ) {
                // All <= 27 alphabet facets are single leaf GPU nodes mounted stably for the entire open session:
                // ZERO window mount/dispose churn, ZERO recompositions, and ZERO measurements during A->Z scrubbing!
                for (pageIdx in buckets.indices) {
                    val pageBucket = buckets[pageIdx]
                    key(pageBucket.letter) {
                        val maxScrollForCard = cardMaxScrollPx[pageIdx]
                        WaveDrumFacetCard(
                            pageIdx = pageIdx,
                            bucket = pageBucket,
                            cols = bucketCols[pageIdx],
                            cardWidth = cardWidth,
                            cardHeight = cardHeightsDp[pageIdx],
                            needsVerticalScroll = maxScrollForCard > 2f,
                            maxScrollPx = maxScrollForCard,
                            scrollState = cardScrollStates[pageIdx],
                            pressedCardState = pressedCardState,
                            pressedAppState = pressedAppState,
                            fastIconMap = fastIconMap,
                            accent = accent,
                            primaryText = primaryText,
                            mutedText = mutedText,
                            isDark = isDark,
                            modifier = Modifier
                                .align(if (leftHanded) Alignment.CenterStart else Alignment.CenterEnd)
                                .layout { measurable, constraints ->
                                    val placeable = measurable.measure(constraints)
                                    layout(placeable.width, placeable.height) {
                                        val livePos = if (isPopupOpen) drumPosition else retainedIndexForExit.toFloat()
                                        placeable.place(
                                            x = 0,
                                            y = 0,
                                            zIndex = 100f - abs(pageIdx.toFloat() - livePos) * 10f,
                                        )
                                    }
                                }
                                .graphicsLayer {
                                    val livePos = if (isPopupOpen) drumPosition else retainedIndexForExit.toFloat()
                                    val tf = computeWaveDrumCardTransform(
                                        cardIndex = pageIdx,
                                        liveDrumPos = livePos,
                                        cumulativeCentersPx = cumulativeCentersY,
                                        arcScaleRefPx = arcScaleRefPx,
                                        cardWidthPx = cardWidthPx,
                                        waveScrubProgress = waveScrubProgressState.value,
                                        leftHanded = leftHanded,
                                    )
                                    if (!tf.visible) {
                                        alpha = 0f
                                    } else {
                                        cameraDistance = 15.5f * this.density
                                        translationX = tf.translationX
                                        translationY = tf.translationY
                                        rotationX = tf.rotationX
                                        scaleX = tf.scale
                                        scaleY = tf.scale
                                        alpha = tf.alpha
                                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                                    }
                                },
                        )
                    }
                }
            }
        }
    }

    val effectiveRailAlpha = if (isPopupOpen || isScrubbing) 1f else railAlpha.coerceIn(0f, 1f)
    val railHitWidthDp = if (isPopupOpen || isScrubbing) 58.dp else 44.dp
    val railAccentArgb = accent.toArgb()
    val railPrimaryArgb = primaryText.toArgb()

    // Layer 3 (zIndex = 3f): Single-Node Zero-Recomposition English A–Z Vertical Gaussian Alphabet Wave Rail
    Box(
        contentAlignment = railAlignment,
        modifier = Modifier
            .zIndex(3f)
            .align(railAlignment)
            .graphicsLayer { alpha = effectiveRailAlpha }
            .fillMaxHeight(0.78f)
            .padding(
                start = if (leftHanded) edgeInsetDp.dp else 0.dp,
                end = if (leftHanded) 0.dp else edgeInsetDp.dp,
            )
            .width(railHitWidthDp)
            .systemGestureExclusion()
            .onGloballyPositioned { railBoundsInRoot = it.boundsInRoot() }
            .onSizeChanged { sz ->
                val h = sz.height.toFloat().coerceAtLeast(1f)
                railHeightPx = h
                val n = buckets.size
                for (i in 0 until n) {
                    letterCentersY[i] = ((i + 0.5f) / n.toFloat()) * h
                }
            }
            .pointerInput(buckets.size) {
                val dragLockSlopPx = 3.0.dp.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    HapticsEngine.resetAlphabetScrub()
                    val countNow = liveBuckets.size
                    if (countNow <= 0) return@awaitEachGesture
                    val wasAlreadyOpen = liveIsPopupOpen
                    val downY = down.position.y
                    innerFlingJob?.cancel()
                    isScrubbing = true
                    isDrumDragging = false
                    scrubY = downY

                    try {
                        val firstIdx = resolveNearestLetterIndex(
                            touchY = downY,
                            letterCentersY = letterCentersY,
                            count = countNow,
                            railHeightPx = railHeightPx,
                        )
                        val firstContinuous = resolveContinuousLetterPosition(
                            touchCoord = downY,
                            letterCenters = letterCentersY,
                            count = countNow,
                            railSpanPx = railHeightPx,
                        )
                        activeBucketIdx = firstIdx
                        retainedIndexForExit = firstIdx
                        if (!wasAlreadyOpen) {
                            isPopupOpen = true
                        }
                        settleJob?.cancel()
                        if (wasAlreadyOpen && abs(firstContinuous - drumPosition) > 1.25f) {
                            launchDrumSpring(firstIdx.toFloat(), stiffness = 880f, damping = 0.89f)
                        } else {
                            drumPosition = if (wasAlreadyOpen) firstContinuous else firstIdx.toFloat()
                        }
                        HapticsEngine.alphabetTick(context, firstIdx)

                        var slidingOnRail = false
                        var pressed = true
                        while (pressed) {
                            val event = awaitPointerEvent()
                            val ptr = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull { it.pressed }
                            if (ptr == null || !ptr.pressed) {
                                pressed = false
                            } else {
                                ptr.consume()
                                scrubY = ptr.position.y
                                if (!slidingOnRail && abs(ptr.position.y - downY) > dragLockSlopPx) {
                                    slidingOnRail = true
                                    settleJob?.cancel()
                                }
                                val cNow = liveBuckets.size.coerceAtLeast(1)
                                val idx = resolveNearestLetterIndex(
                                    touchY = ptr.position.y,
                                    letterCentersY = letterCentersY,
                                    count = cNow,
                                    railHeightPx = railHeightPx,
                                )
                                val contPos = resolveContinuousLetterPosition(
                                    touchCoord = ptr.position.y,
                                    letterCenters = letterCentersY,
                                    count = cNow,
                                    railSpanPx = railHeightPx,
                                )
                                if (activeBucketIdx != idx) {
                                    activeBucketIdx = idx
                                    retainedIndexForExit = idx
                                    resetOffCenterScrolls(idx)
                                    HapticsEngine.alphabetTick(context, idx)
                                }
                                if (slidingOnRail || !wasAlreadyOpen || settleJob?.isActive != true) {
                                    drumPosition = contPos
                                }
                            }
                        }
                        val settledIdx = activeBucketIdx.coerceIn(0, (liveBuckets.size - 1).coerceAtLeast(0))
                        retainedIndexForExit = settledIdx
                        launchDrumSpring(settledIdx.toFloat(), stiffness = 840f, damping = 0.92f)
                    } finally {
                        isScrubbing = false
                        HapticsEngine.resetAlphabetScrub()
                    }
                }
            }
            .testTag("alphabet-wave-rail"),
    ) {
        Spacer(
            modifier = Modifier
                .width(44.dp)
                .fillMaxHeight()
                .drawWithCache {
                    val textSizePx = 12.5.sp.toPx()
                    val mediumPaint = TextPaint(AndroidPaint.ANTI_ALIAS_FLAG or AndroidPaint.SUBPIXEL_TEXT_FLAG).apply {
                        textSize = textSizePx
                        typeface = AndroidTypeface.create("sans-serif-medium", AndroidTypeface.NORMAL)
                        textAlign = AndroidPaint.Align.CENTER
                    }
                    val boldPaint = TextPaint(AndroidPaint.ANTI_ALIAS_FLAG or AndroidPaint.SUBPIXEL_TEXT_FLAG).apply {
                        textSize = textSizePx
                        typeface = AndroidTypeface.DEFAULT_BOLD
                        textAlign = AndroidPaint.Align.CENTER
                    }
                    val medFm = mediumPaint.fontMetrics
                    val boldFm = boldPaint.fontMetrics
                    val medMidOffset = -(medFm.ascent + medFm.descent) * 0.5f
                    val boldMidOffset = -(boldFm.ascent + boldFm.descent) * 0.5f
                    val haloRadiusPx = 11.dp.toPx()
                    val centerX = size.width * 0.5f

                    onDrawBehind {
                        val n = buckets.size
                        if (n <= 0) return@onDrawBehind
                        val open = isPopupOpen
                        val selIdx = activeBucketIdx
                        val scrubProg = waveScrubProgressState.value
                        val curScrubY = scrubY
                        val h = size.height.coerceAtLeast(1f)

                        for (index in 0 until n) {
                            val cy = ((index + 0.5f) / n.toFloat()) * h
                            val isSelected = open && (selIdx == index)

                            if (isSelected && scrubProg < 0.22f) {
                                val haloAlpha = 0.18f * (1f - (scrubProg / 0.22f)).coerceIn(0f, 1f)
                                drawCircle(
                                    color = accent.copy(alpha = haloAlpha),
                                    radius = haloRadiusPx,
                                    center = Offset(centerX, cy),
                                )
                            }

                            val restScale = if (isSelected) 1.22f else 1f
                            val restAlpha = if (isSelected) 1f else 0.72f
                            var tx = 0f
                            var sc = restScale
                            var al = restAlpha
                            var waveWeight = 0f

                            if (scrubProg > 0.002f && curScrubY >= 0f) {
                                val dist = (cy - curScrubY) / sigmaPx
                                waveWeight = exp(-(dist * dist))
                                val activeTx = archDirection * maxArchPx * waveWeight
                                val activeScale = 1f + 0.44f * waveWeight
                                val activeAlpha = (0.50f + 0.50f * waveWeight).coerceIn(0.42f, 1f)
                                tx = activeTx * scrubProg
                                sc = restScale + (activeScale - restScale) * scrubProg
                                al = restAlpha + (activeAlpha - restAlpha) * scrubProg
                            }

                            val useBold = isSelected || (scrubProg > 0.35f && waveWeight > 0.62f)
                            val paint = if (useBold) boldPaint else mediumPaint
                            val baseColor = if (isSelected) railAccentArgb else railPrimaryArgb
                            val alphaInt = (al.coerceIn(0f, 1f) * 255f).roundToInt().coerceIn(0, 255)
                            paint.color = (baseColor and 0x00FFFFFF) or (alphaInt shl 24)
                            val baselineOffset = if (useBold) boldMidOffset else medMidOffset

                            val nc = drawContext.canvas.nativeCanvas
                            nc.save()
                            nc.translate(centerX + tx, cy)
                            nc.scale(sc, sc)
                            nc.drawText(buckets[index].letter, 0f, baselineOffset, paint)
                            nc.restore()
                        }
                    }
                },
        )
    }
}
