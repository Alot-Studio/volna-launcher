package studio.alot.volna.launcher.home.wave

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
 * Unified English `A–Z` Gaussian Alphabet Wave:
 * - Displays letter apps in a spacious 3- or 4-column **Grid** with small captions.
 * - Supports seamless **Overscroll / Swipe Letter-to-Letter Transitions** (`O -> P` on swipe-up past bottom,
 *   `P -> O` on swipe-down past top) with elastic preview capsule, haptic detents, and directional 120Hz slide-morph!
 */
@OptIn(ExperimentalFoundationApi::class)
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
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    var railHeightPx by remember { mutableFloatStateOf(1f) }
    var railBoundsInRoot by remember { mutableStateOf(Rect.Zero) }
    var frontCardBoundsInRoot by remember { mutableStateOf(Rect.Zero) }
    var modalRootOrigin by remember { mutableStateOf(Offset.Zero) }
    var stageSizePx by remember { mutableStateOf(IntSize.Zero) }

    val letterCentersY = remember(buckets.size) { FloatArray(buckets.size) { Float.NaN } }
    val scrollStatesByIndex = remember(buckets.size) { HashMap<Int, ScrollState>() }
    val scrollableByIndex = remember(buckets.size) { HashMap<Int, Boolean>() }

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubY by remember { mutableFloatStateOf(-1f) }
    var selectedBucketIndex by remember(buckets.size) { mutableStateOf<Int?>(null) }

    // Synchronous 0ms 120Hz float state read strictly on RenderThread inside `.graphicsLayer { }`!
    var drumPosition by remember(buckets.size) { mutableFloatStateOf(0f) }
    var settleJob by remember { mutableStateOf<Job?>(null) }
    var isDrumDragging by remember { mutableStateOf(false) }
    val drumStepPx = with(density) { 92.dp.toPx() }
    val interCardGapPx = with(density) { 14.dp.toPx() }
    val jitterFloorPx = with(density) { 1.3.dp.toPx() }
    val iconPx = with(density) { 42.dp.roundToPx() }

    val allDrumApps = remember(buckets) {
        buckets.flatMap { b -> b.apps.map { it.first } }
    }
    val fastIconMap = rememberFastDrumIconMap(apps = allDrumApps, sizePx = iconPx)

    val currentBucket = selectedBucketIndex?.let { buckets.getOrNull(it) }
    var retainedIndexForExit by remember { mutableIntStateOf(0) }
    if (currentBucket != null && selectedBucketIndex != null) {
        retainedIndexForExit = selectedBucketIndex!!
    }
    LaunchedEffect(currentBucket != null) {
        onPopupOpenChange(currentBucket != null)
    }

    val liveBuckets by rememberUpdatedState(buckets)
    val liveSelectedIdx by rememberUpdatedState(selectedBucketIndex)
    val liveBucketCount by rememberUpdatedState(buckets.size)
    val liveIsScrubbing by rememberUpdatedState(isScrubbing)
    val liveOnLongPressApp by rememberUpdatedState(onLongPressApp)

    fun syncSelectedAndTickFromDrum(posVal: Float) {
        if (liveSelectedIdx == null || liveBucketCount <= 0) return
        val rounded = posVal.roundToInt().coerceIn(0, liveBucketCount - 1)
        if (rounded != liveSelectedIdx) {
            selectedBucketIndex = rounded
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

    val maxArchPx = with(density) { 46.dp.toPx() }
    val sigmaPx = with(density) { 54.dp.toPx() }
    val archDirection = if (leftHanded) 1f else -1f
    val railAlignment = if (leftHanded) Alignment.CenterStart else Alignment.CenterEnd

    val isDark = LocalIsDarkTheme.current
    val alphabetSyncSpring = waveSpring<Float>(dampingRatio = 1.0f, stiffness = 520f)

    // GPU-only scrub clearance shift (`0f .. 1f`) — ZERO animated padding / ZERO SubcomposeLayout passes!
    val waveScrubProgress by animateFloatAsState(
        targetValue = if (isScrubbing) 1f else 0f,
        animationSpec = waveSpring(dampingRatio = 0.84f, stiffness = 540f),
        label = "alphabetWaveScrubProgress",
    )
    val baseClearanceDp = (56 + edgeInsetDp).dp
    val extraScrubShiftPx = with(density) { 20.dp.toPx() } * archDirection

    // Layer 1 & 2 Unified (zIndex = 2f): Locked 120 FPS Zero-Layout-Thrash 3D Vertical Drum
    AnimatedVisibility(
        visible = currentBucket != null,
        enter = fadeIn(alphabetSyncSpring),
        exit = fadeOut(alphabetSyncSpring),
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

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(veilBrush)
                .onGloballyPositioned { modalRootOrigin = it.boundsInRoot().topLeft }
                .pointerInput(buckets.size) {
                    val slop = viewConfiguration.touchSlop
                    val velTracker = DrumTouchVelocityTracker(jitterFloorPx = jitterFloorPx, pauseResetMs = 55L)
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        val downRoot = modalRootOrigin + down.position
                        if (railBoundsInRoot.inflate(4.dp.toPx()).contains(downRoot)) return@awaitEachGesture
                        if (liveIsScrubbing) return@awaitEachGesture

                        val startedInsideFrontCard = frontCardBoundsInRoot.width > 1f &&
                            frontCardBoundsInRoot.contains(downRoot)
                        val startPos = down.position
                        var lastY = startPos.y
                        var maxDist = 0f
                        var spinningDrum = false
                        var delegatedToInnerScroll = false
                        var dragStartIdx = (liveSelectedIdx ?: drumPosition.roundToInt())
                            .coerceIn(0, (liveBucketCount - 1).coerceAtLeast(0))
                        var dragStartDrumPos = drumPosition

                        velTracker.reset(down.uptimeMillis)

                        try {
                            while (true) {
                                val ev = awaitPointerEvent(PointerEventPass.Initial)
                                val ptr = ev.changes.firstOrNull { it.id == down.id }
                                    ?: ev.changes.firstOrNull { it.pressed }
                                if (ptr == null || !ptr.pressed) {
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
                                        if (liveSelectedIdx != null && targetIdx != liveSelectedIdx) {
                                            selectedBucketIndex = targetIdx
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
                                    } else if (!startedInsideFrontCard && maxDist < slop) {
                                        ev.changes.forEach { it.consume() }
                                        settleJob?.cancel()
                                        selectedBucketIndex = null
                                        isScrubbing = false
                                        isDrumDragging = false
                                    }
                                    break
                                }
                                if (delegatedToInnerScroll || liveIsScrubbing) break

                                val dist = (ptr.position - startPos).getDistance()
                                if (dist > maxDist) maxDist = dist
                                val totalDx = ptr.position.x - startPos.x
                                val totalDy = ptr.position.y - startPos.y

                                if (!spinningDrum) {
                                    val thresh = if (startedInsideFrontCard) slop * 0.58f else slop * 0.40f
                                    if (abs(totalDx) > slop && abs(totalDx) > abs(totalDy) * 1.30f) {
                                        delegatedToInnerScroll = true
                                        break
                                    }
                                    if (abs(totalDy) > thresh && abs(totalDy) >= abs(totalDx) * 0.75f) {
                                        val curFrontIdx = (liveSelectedIdx ?: drumPosition.roundToInt())
                                            .coerceIn(0, (liveBucketCount - 1).coerceAtLeast(0))
                                        val canScrollFront = scrollableByIndex[curFrontIdx] == true
                                        val frontScroll = if (canScrollFront) scrollStatesByIndex[curFrontIdx] else null
                                        val delegateToFolderScroll = shouldDelegateFolderGestureToInnerScroll(
                                            startedInsideFrontCard = startedInsideFrontCard,
                                            alreadySpinningDrum = false,
                                            needsVerticalScroll = canScrollFront,
                                            scrollValuePx = frontScroll?.value ?: 0,
                                            scrollMaxPx = frontScroll?.maxValue ?: 0,
                                            totalDyPx = totalDy,
                                        )
                                        if (delegateToFolderScroll) {
                                            delegatedToInnerScroll = true
                                            break
                                        }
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
                            if (spinningDrum) {
                                isDrumDragging = false
                            }
                        }
                    }
                }
                .testTag("alphabet-outside-scrim"),
        ) {
            val centerRound by remember(buckets.size) {
                derivedStateOf {
                    if (selectedBucketIndex != null) {
                        drumPosition.roundToInt().coerceIn(0, buckets.lastIndex)
                    } else {
                        retainedIndexForExit.coerceIn(0, buckets.lastIndex)
                    }
                }
            }

            // Plain Box + onSizeChanged (ZERO BoxWithConstraints / ZERO SubcomposeLayout!)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(if (leftHanded) Alignment.CenterStart else Alignment.CenterEnd)
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(
                        start = if (leftHanded) baseClearanceDp else 12.dp,
                        end = if (leftHanded) 12.dp else baseClearanceDp,
                        top = 20.dp,
                        bottom = 20.dp,
                    )
                    .onSizeChanged { stageSizePx = it },
            ) {
                val stageHeightDp = if (stageSizePx.height > 0) {
                    with(density) { stageSizePx.height.toDp() }
                } else {
                    640.dp
                }
                val stageWidthDp = if (stageSizePx.width > 0) {
                    with(density) { stageSizePx.width.toDp() }
                } else {
                    316.dp
                }
                val maxAllowedHeight = (stageHeightDp - 32.dp).coerceAtLeast(220.dp)
                val maxAllowedHeightPx = with(density) { maxAllowedHeight.toPx() }
                val cardWidth = stageWidthDp.coerceAtMost(316.dp)
                val arcScaleRefPx = with(density) { 360.dp.toPx() }

                val cardNaturalHeightsDp = remember(buckets) {
                    buckets.map { b ->
                        val cols = when {
                            b.apps.size >= 7 -> 4
                            b.apps.size >= 3 -> 3
                            else -> b.apps.size.coerceAtLeast(2)
                        }
                        val rows = ceil(b.apps.size.toFloat() / cols.toFloat()).toInt().coerceAtLeast(1)
                        (rows * 78 + 66).dp
                    }
                }
                val cardHeightsDp = remember(cardNaturalHeightsDp, maxAllowedHeight) {
                    cardNaturalHeightsDp.map { minOf(it, maxAllowedHeight) }
                }
                val cumulativeCentersY = remember(cardHeightsDp, density, maxAllowedHeightPx, interCardGapPx) {
                    val heightsPx = FloatArray(cardHeightsDp.size) { i ->
                        with(density) { cardHeightsDp[i].toPx() }.coerceAtMost(maxAllowedHeightPx)
                    }
                    buildDrumCumulativeCenters(heightsPx, interCardGapPx)
                }

                // Pre-mounted 5-facet window (`centerRound - 2 .. centerRound + 2`) so incoming neighbors are
                // already composed and uploaded to GPU BEFORE entering the visible `|rel| <= 1.28f` arc!
                val visibleIndices = remember(centerRound, buckets.size) {
                    listOf(centerRound - 2, centerRound + 2, centerRound - 1, centerRound + 1, centerRound)
                        .distinct()
                        .filter { it in buckets.indices }
                }

                visibleIndices.forEach { pageIdx ->
                    val pageBucket = buckets[pageIdx]
                    key(pageBucket.letter) {
                        val isFrontCard = (pageIdx == centerRound)
                        val pageCols = when {
                            pageBucket.apps.size >= 7 -> 4
                            pageBucket.apps.size >= 3 -> 3
                            else -> pageBucket.apps.size.coerceAtLeast(2)
                        }
                        val pageRows = remember(pageBucket.apps, pageCols) {
                            pageBucket.apps.chunked(pageCols)
                        }
                        val needsVerticalScroll = cardNaturalHeightsDp[pageIdx] > maxAllowedHeight
                        val scrollState = rememberScrollState()
                        scrollableByIndex[pageIdx] = needsVerticalScroll
                        if (needsVerticalScroll) {
                            scrollStatesByIndex[pageIdx] = scrollState
                        } else {
                            scrollStatesByIndex.remove(pageIdx)
                        }

                        // Reset off-center tall folder scroll back to top so entering a letter always starts cleanly at row 1
                        LaunchedEffect(isFrontCard) {
                            if (!isFrontCard && needsVerticalScroll && scrollState.value != 0) {
                                scrollState.scrollTo(0)
                            }
                        }

                        var gridWidthPx by remember { mutableFloatStateOf(1f) }
                        val rowTopBottomPx = remember(pageBucket.letter, pageRows.size) {
                            FloatArray(pageRows.size * 2) { Float.NaN }
                        }
                        var pressedAppIdx by remember(pageBucket.letter) { mutableIntStateOf(-1) }

                        Box(
                            modifier = Modifier
                                .align(if (leftHanded) Alignment.CenterStart else Alignment.CenterEnd)
                                .zIndex(if (isFrontCard) 10f else if (abs(pageIdx - centerRound) == 1) 4f else 1f)
                                .graphicsLayer {
                                    val liveDrum = if (selectedBucketIndex != null) drumPosition else retainedIndexForExit.toFloat()
                                    val rel = pageIdx.toFloat() - liveDrum
                                    if (abs(rel) > 1.28f) {
                                        alpha = 0f
                                    } else {
                                        val rawDeltaY = computeSingleCardDrumOffset(
                                            cardIndex = pageIdx,
                                            drumPos = liveDrum,
                                            cumulativeCentersPx = cumulativeCentersY,
                                        )
                                        val normArc = (rawDeltaY / arcScaleRefPx).coerceIn(-1.35f, 1.35f)
                                        val curvedTy = (sin(normArc * 0.62f) / 0.62f) * arcScaleRefPx
                                        val theta = (rel * 0.85f).coerceIn(-1.35f, 1.35f)
                                        cameraDistance = 16f * this.density
                                        translationX = extraScrubShiftPx * waveScrubProgress
                                        translationY = curvedTy
                                        rotationX = (-rel * 20f).coerceIn(-26f, 26f)
                                        val cylScale = (0.86f + 0.14f * cos(theta).coerceAtLeast(0f)).coerceIn(0.84f, 1f)
                                        val sc = cylScale * (1f - 0.018f * waveScrubProgress)
                                        scaleX = sc
                                        scaleY = sc
                                        alpha = (1f - abs(rel) * 0.58f).coerceIn(0f, 1f)
                                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                                    }
                                }
                                .width(cardWidth)
                                .height(cardHeightsDp[pageIdx])
                                .then(
                                    if (isFrontCard) {
                                        Modifier
                                            .onGloballyPositioned { frontCardBoundsInRoot = it.boundsInRoot() }
                                            .testTag("alphabet-wave-popup")
                                    } else {
                                        Modifier
                                    },
                                )
                                .drumFrostedCardSurface(
                                    cornerRadiusDp = 26.dp,
                                    accentTint = accent,
                                    isFrontCard = isFrontCard,
                                    fillAlpha = if (isDark) 0.96f else 0.98f,
                                )
                                .padding(horizontal = 11.dp, vertical = 10.dp),
                        ) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(34.dp)
                                        .padding(horizontal = 6.dp),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(accent.copy(alpha = 0.18f)),
                                    ) {
                                        Text(
                                            text = pageBucket.letter,
                                            color = accent,
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    Text(
                                        text = "${pageBucket.apps.size}",
                                        color = MutedFrostText,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(primaryText.copy(alpha = 0.07f))
                                            .padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                    Spacer(Modifier.weight(1f))
                                    if (isFrontCard) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(primaryText.copy(alpha = 0.06f))
                                                .clickable {
                                                    HapticsEngine.stage1Snap(context)
                                                    settleJob?.cancel()
                                                    selectedBucketIndex = null
                                                    isScrubbing = false
                                                    isDrumDragging = false
                                                },
                                        ) {
                                            Text(text = "×", color = MutedFrostText, fontSize = 18.sp)
                                        }
                                    }
                                }

                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .onSizeChanged { gridWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                                        .then(
                                            if (isFrontCard && needsVerticalScroll) {
                                                Modifier.verticalScroll(scrollState, enabled = !isDrumDragging)
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .then(
                                            if (isFrontCard) {
                                                // Single grid-level tap & long-press controller (ZERO per-cell CombinedClickableNodes!)
                                                Modifier.pointerInput(pageBucket.letter, pageCols, pageRows.size, pageBucket.apps.size) {
                                                    val slop = viewConfiguration.touchSlop
                                                    awaitEachGesture {
                                                        val down = awaitFirstDown(requireUnconsumed = true)
                                                        val hitIdx = resolveDrumGridHitAppIndex(
                                                            localX = down.position.x,
                                                            localY = down.position.y,
                                                            gridWidthPx = gridWidthPx,
                                                            cols = pageCols,
                                                            rowTopBottomPx = rowTopBottomPx,
                                                            rowCount = pageRows.size,
                                                            totalApps = pageBucket.apps.size,
                                                        )
                                                        if (hitIdx < 0) return@awaitEachGesture
                                                        val startPos = down.position
                                                        pressedAppIdx = hitIdx
                                                        var cancelled = false
                                                        var upClean = false

                                                        try {
                                                            val completedBeforeLongPress = withTimeoutOrNull(420L) {
                                                                while (true) {
                                                                    val ev = awaitPointerEvent()
                                                                    val ch = ev.changes.firstOrNull { it.id == down.id }
                                                                    if (ch == null || !ch.pressed) {
                                                                        if (ch != null && !ch.isConsumed) {
                                                                            ch.consume()
                                                                            upClean = true
                                                                        } else {
                                                                            cancelled = true
                                                                        }
                                                                        break
                                                                    }
                                                                    if (ch.isConsumed || (ch.position - startPos).getDistance() > slop * 0.72f) {
                                                                        cancelled = true
                                                                        break
                                                                    }
                                                                }
                                                                true
                                                            } ?: false

                                                            if (completedBeforeLongPress) {
                                                                if (upClean && !cancelled) {
                                                                    val targetApp = pageBucket.apps.getOrNull(hitIdx)?.first
                                                                    if (targetApp != null) {
                                                                        HapticsEngine.stage1Snap(context)
                                                                        settleJob?.cancel()
                                                                        selectedBucketIndex = null
                                                                        isScrubbing = false
                                                                        isDrumDragging = false
                                                                        openApp(context, targetApp)
                                                                    }
                                                                }
                                                            } else if (!cancelled) {
                                                                val targetApp = pageBucket.apps.getOrNull(hitIdx)?.first
                                                                if (targetApp != null) {
                                                                    HapticsEngine.stage1Snap(context)
                                                                    pressedAppIdx = -1
                                                                    settleJob?.cancel()
                                                                    selectedBucketIndex = null
                                                                    isScrubbing = false
                                                                    isDrumDragging = false
                                                                    liveOnLongPressApp(targetApp)
                                                                }
                                                            }
                                                        } finally {
                                                            pressedAppIdx = -1
                                                        }
                                                    }
                                                }
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .padding(top = 6.dp, bottom = 4.dp),
                                ) {
                                    pageRows.forEachIndexed { rIdx, rowItems ->
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .onPlaced { coords ->
                                                    val base = rIdx * 2
                                                    if (base + 1 < rowTopBottomPx.size) {
                                                        val y0 = coords.positionInParent().y
                                                        rowTopBottomPx[base] = y0
                                                        rowTopBottomPx[base + 1] = y0 + coords.size.height
                                                    }
                                                },
                                        ) {
                                            rowItems.forEachIndexed { cIdx, (app, displayName) ->
                                                val flatIdx = rIdx * pageCols + cIdx
                                                val isCellPressed = isFrontCard && pressedAppIdx == flatIdx
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .then(
                                                            if (isCellPressed) {
                                                                Modifier.graphicsLayer {
                                                                    scaleX = 0.90f
                                                                    scaleY = 0.90f
                                                                }
                                                            } else {
                                                                Modifier
                                                            },
                                                        )
                                                        .padding(horizontal = 3.dp, vertical = 3.dp),
                                                ) {
                                                    DrumFastRoundedAppIcon(
                                                        bitmap = fastIconMap[app.key],
                                                        size = 42.dp,
                                                        cornerRadius = 13.dp,
                                                        accentTint = accent,
                                                    )
                                                    Spacer(Modifier.height(4.dp))
                                                    Text(
                                                        text = displayName,
                                                        color = primaryText,
                                                        fontSize = 10.5.sp,
                                                        lineHeight = 13.5.sp,
                                                        fontWeight = FontWeight.Normal,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        textAlign = TextAlign.Center,
                                                        modifier = Modifier.fillMaxWidth(),
                                                    )
                                                }
                                            }
                                            repeat(pageCols - rowItems.size) {
                                                Spacer(Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val effectiveRailAlpha = if (currentBucket != null || isScrubbing) 1f else railAlpha.coerceIn(0f, 1f)
    val railHitWidthDp = if (currentBucket != null || isScrubbing) 58.dp else 44.dp

    // Layer 3 (zIndex = 3f): Zero-Deadlock Unified English A–Z Vertical Gaussian Alphabet Wave Rail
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
            .onSizeChanged { railHeightPx = it.height.toFloat().coerceAtLeast(1f) }
            .pointerInput(buckets.size) {
                val dragLockSlopPx = 3.0.dp.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    HapticsEngine.resetAlphabetScrub()
                    val countNow = liveBuckets.size
                    if (countNow <= 0) return@awaitEachGesture
                    val wasAlreadyOpen = liveSelectedIdx != null
                    val downY = down.position.y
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
                        selectedBucketIndex = firstIdx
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
                                if (liveSelectedIdx != idx) {
                                    selectedBucketIndex = idx
                                    HapticsEngine.alphabetTick(context, idx)
                                }
                                if (slidingOnRail || !wasAlreadyOpen || settleJob?.isActive != true) {
                                    // Synchronous 0.00ms same-frame update — ZERO coroutine lag!
                                    drumPosition = contPos
                                }
                            }
                        }
                        val settledIdx = (liveSelectedIdx ?: firstIdx).coerceIn(0, (liveBuckets.size - 1).coerceAtLeast(0))
                        launchDrumSpring(settledIdx.toFloat(), stiffness = 840f, damping = 0.92f)
                    } finally {
                        // Bulletproof cleanup: guarantees isScrubbing NEVER stays stuck on edge gesture cancel or recomposition!
                        isScrubbing = false
                        HapticsEngine.resetAlphabetScrub()
                    }
                }
            }
            .testTag("alphabet-wave-rail"),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .width(44.dp)
                .fillMaxHeight(),
        ) {
            buckets.forEachIndexed { index, bucket ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .onPlaced { coords ->
                            letterCentersY[index] = coords.positionInParent().y + coords.size.height * 0.5f
                        },
                ) {
                    val isSelected = selectedBucketIndex == index
                    if (isSelected && !isScrubbing) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.18f)),
                        )
                    }
                    Text(
                        text = bucket.letter,
                        color = if (isSelected) accent else primaryText,
                        fontSize = 12.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.graphicsLayer {
                            val restScale = if (isSelected) 1.22f else 1f
                            val restAlpha = if (isSelected) 1f else 0.72f
                            if (waveScrubProgress > 0.002f && scrubY >= 0f) {
                                val cy = letterCentersY[index].takeUnless { it.isNaN() }
                                    ?: (((index + 0.5f) / buckets.size) * railHeightPx)
                                val dist = (cy - scrubY) / sigmaPx
                                val weight = exp(-(dist * dist))
                                val activeTx = archDirection * maxArchPx * weight
                                val activeScale = 1f + 0.44f * weight
                                val activeAlpha = (0.50f + 0.50f * weight).coerceIn(0.42f, 1f)
                                translationX = activeTx * waveScrubProgress
                                val s = restScale + (activeScale - restScale) * waveScrubProgress
                                scaleX = s
                                scaleY = s
                                alpha = restAlpha + (activeAlpha - restAlpha) * waveScrubProgress
                            } else {
                                translationX = 0f
                                scaleX = restScale
                                scaleY = restScale
                                alpha = restAlpha
                            }
                        },
                    )
                }
            }
        }
    }
}
