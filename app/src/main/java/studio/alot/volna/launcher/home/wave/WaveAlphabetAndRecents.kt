package studio.alot.volna.launcher.home.wave

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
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
import studio.alot.volna.launcher.core.openApp
import studio.alot.volna.launcher.core.rememberAppIcon
import studio.alot.volna.launcher.theme.LocalIsDarkTheme
import studio.alot.volna.launcher.theme.MutedFrostText
import studio.alot.volna.launcher.theme.ObsidianSurface
import studio.alot.volna.launcher.theme.adaptiveIconJewelFrame
import studio.alot.volna.launcher.theme.adaptivePrimaryTextColor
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
 * Applies 1:1 continuous drum rotation inside `[0, count - 1]` and smooth 0.24x rubber-band damping past the ends.
 */
fun applyDrumRubberBandDelta(
    currentPos: Float,
    rawDeltaSteps: Float,
    count: Int,
): Float {
    if (count <= 1) {
        return (currentPos + rawDeltaSteps * 0.22f).coerceIn(-0.34f, 0.34f)
    }
    val maxIdx = (count - 1).toFloat()
    val candidate = currentPos + rawDeltaSteps
    return when {
        candidate < 0f -> {
            val insidePart = if (currentPos > 0f) -currentPos else 0f
            val overPart = rawDeltaSteps - insidePart
            (if (currentPos > 0f) overPart * 0.24f else currentPos + rawDeltaSteps * 0.24f).coerceAtLeast(-0.44f)
        }
        candidate > maxIdx -> {
            val insidePart = if (currentPos < maxIdx) (maxIdx - currentPos) else 0f
            val overPart = rawDeltaSteps - insidePart
            (if (currentPos < maxIdx) maxIdx + overPart * 0.24f else currentPos + rawDeltaSteps * 0.24f).coerceAtMost(maxIdx + 0.44f)
        }
        else -> candidate
    }
}

/**
 * Computes multi-bucket momentum target index on a 120Hz 3D Folder/Letter Drum:
 * - Negative `axisVelocityPx` (finger flicking UP in Wave or LEFT in LTR Glass) spins forward (`+1..+5` buckets).
 * - Positive `axisVelocityPx` (finger flicking DOWN in Wave or RIGHT in LTR Glass) spins backward (`-1..-5` buckets).
 */
fun resolveDrumFlingTargetIndex(
    startIndex: Int,
    currentDrumPos: Float,
    axisVelocityPx: Float,
    stepPx: Float,
    count: Int,
): Int {
    if (count <= 1) return 0
    val safeStart = startIndex.coerceIn(0, count - 1)
    val safeStep = stepPx.coerceAtLeast(40f)
    val velStepsPerSec = -axisVelocityPx / safeStep
    val projected = currentDrumPos + (velStepsPerSec * 0.20f).coerceIn(-5.5f, 5.5f)
    var target = projected.roundToInt()

    // Responsive single-step flick assist so a crisp short flick (>= 2.1 steps/sec) always turns at least 1 facet
    val disp = currentDrumPos - safeStart.toFloat()
    if (target == safeStart) {
        if (velStepsPerSec >= 2.1f && disp >= 0.07f && safeStart < count - 1) {
            target = safeStart + 1
        } else if (velStepsPerSec <= -2.1f && disp <= -0.07f && safeStart > 0) {
            target = safeStart - 1
        }
    }
    return target.coerceIn(0, count - 1)
}

/**
 * Smoothly interpolates rail pixel coordinate (`Y` on Wave's vertical rail, `X` on Glass's horizontal rail)
 * at any fractional `drumPos` so the Gaussian alphabet wave crest ripples in real-time sync with the 3D drum!
 */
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
    val letterCentersY = remember(buckets.size) { FloatArray(buckets.size) { Float.NaN } }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubY by remember { mutableFloatStateOf(-1f) }
    var selectedBucketIndex by remember(buckets.size) { mutableStateOf<Int?>(null) }

    // Continuous floating-point 120Hz 3D Vertical Drum position (`0f .. buckets.lastIndex`)
    val drumPos = remember(buckets.size) { Animatable(0f) }
    var isDrumDragging by remember { mutableStateOf(false) }
    var drumStartIdx by remember { mutableIntStateOf(0) }
    val drumStepPx = with(density) { 142.dp.toPx() }
    val cylinderRadiusPx = with(density) { 188.dp.toPx() }

    val currentBucket = selectedBucketIndex?.let { buckets.getOrNull(it) }
    var retainedIndexForExit by remember { mutableIntStateOf(0) }
    var retainedBucketForExit by remember { mutableStateOf<AlphabetBucket?>(null) }
    if (currentBucket != null && selectedBucketIndex != null) {
        retainedIndexForExit = selectedBucketIndex!!
        retainedBucketForExit = currentBucket
    }
    LaunchedEffect(currentBucket != null) {
        onPopupOpenChange(currentBucket != null)
    }

    val liveSelectedIdx by rememberUpdatedState(selectedBucketIndex)
    val liveBucketCount by rememberUpdatedState(buckets.size)

    fun syncSelectedAndTickFromDrum(posVal: Float) {
        if (liveSelectedIdx == null || liveBucketCount <= 0) return
        val rounded = posVal.roundToInt().coerceIn(0, liveBucketCount - 1)
        if (rounded != liveSelectedIdx) {
            selectedBucketIndex = rounded
            HapticsEngine.alphabetTick(context, rounded)
        }
    }

    fun rotateDrumByFingerDy(dy: Float) {
        if (liveBucketCount <= 0) return
        val nextPos = applyDrumRubberBandDelta(
            currentPos = drumPos.value,
            rawDeltaSteps = -dy / drumStepPx,
            count = liveBucketCount,
        )
        syncSelectedAndTickFromDrum(nextPos)
        scope.launch { drumPos.snapTo(nextPos) }
    }

    fun settleDrumWithVelocity(velocityY: Float): Boolean {
        val count = liveBucketCount
        if (count <= 0) return false
        val targetIdx = resolveDrumFlingTargetIndex(
            startIndex = drumStartIdx,
            currentDrumPos = drumPos.value,
            axisVelocityPx = velocityY,
            stepPx = drumStepPx,
            count = count,
        )
        val changed = targetIdx != drumStartIdx || abs(drumPos.value - targetIdx.toFloat()) > 0.04f
        if (selectedBucketIndex != null && targetIdx != selectedBucketIndex) {
            selectedBucketIndex = targetIdx
            HapticsEngine.alphabetTick(context, targetIdx)
        }
        scope.launch {
            drumPos.animateTo(
                targetValue = targetIdx.toFloat(),
                animationSpec = waveSpring(dampingRatio = 0.85f, stiffness = 430f),
            ) {
                syncSelectedAndTickFromDrum(value)
            }
        }
        return changed
    }

    val maxArchPx = with(density) { 46.dp.toPx() }
    val sigmaPx = with(density) { 54.dp.toPx() }
    val archDirection = if (leftHanded) 1f else -1f
    val railAlignment = if (leftHanded) Alignment.CenterStart else Alignment.CenterEnd

    val isDark = LocalIsDarkTheme.current
    val alphabetSyncSpring = waveSpring<Float>(dampingRatio = 1.0f, stiffness = 500f)

    // Layer 1 (zIndex = 1f): Full-Screen Interactive 3D Drum Backdrop Scrim
    // - Short stationary tap outside card dismisses the letter modal cleanly.
    // - Vertical drag ANYWHERE on the screen rotates the 120Hz 3D Letter Drum 1:1 with momentum fling!
    AnimatedVisibility(
        visible = currentBucket != null,
        enter = fadeIn(alphabetSyncSpring),
        exit = fadeOut(alphabetSyncSpring),
        modifier = Modifier.fillMaxSize().zIndex(1f),
    ) {
        val veilBrush = remember(isDark, accent) {
            if (isDark) {
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF060A14).copy(alpha = 0.54f),
                        accent.copy(alpha = 0.11f),
                        Color(0xFF060A14).copy(alpha = 0.60f),
                    ),
                )
            } else {
                Brush.verticalGradient(
                    listOf(
                        Color(0xFFEEF3FA).copy(alpha = 0.58f),
                        accent.copy(alpha = 0.10f),
                        Color(0xFFE4ECF7).copy(alpha = 0.64f),
                    ),
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(veilBrush)
                .pointerInput(buckets.size) {
                    val slop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        val startPos = down.position
                        var lastY = startPos.y
                        var spinning = false
                        var maxDist = 0f
                        val velocityTracker = VelocityTracker()
                        velocityTracker.addPosition(down.uptimeMillis, down.position)

                        while (true) {
                            val event = awaitPointerEvent()
                            val ptr = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull { it.pressed }
                            if (ptr == null || !ptr.pressed) {
                                event.changes.forEach { it.consume() }
                                if (spinning) {
                                    isDrumDragging = false
                                    val velY = velocityTracker.calculateVelocity().y
                                    settleDrumWithVelocity(velY)
                                } else if (maxDist < slop) {
                                    selectedBucketIndex = null
                                    isScrubbing = false
                                    isDrumDragging = false
                                }
                                break
                            }
                            ptr.consume()
                            velocityTracker.addPosition(ptr.uptimeMillis, ptr.position)
                            val dist = (ptr.position - startPos).getDistance()
                            if (dist > maxDist) maxDist = dist
                            val totalDy = ptr.position.y - startPos.y
                            val totalDx = ptr.position.x - startPos.x
                            if (!spinning && abs(totalDy) > slop * 0.62f && abs(totalDy) >= abs(totalDx) * 0.72f) {
                                spinning = true
                                isDrumDragging = true
                                drumStartIdx = (liveSelectedIdx ?: drumPos.value.roundToInt())
                                    .coerceIn(0, (liveBucketCount - 1).coerceAtLeast(0))
                                lastY = ptr.position.y
                            } else if (spinning) {
                                val dy = ptr.position.y - lastY
                                lastY = ptr.position.y
                                rotateDrumByFingerDy(dy)
                            }
                        }
                    }
                }
                .testTag("alphabet-outside-scrim"),
        )
    }

    val isWaveRippleActive = isScrubbing || isDrumDragging || (currentBucket != null && drumPos.isRunning)
    val animatedPopupClearanceDp by animateDpAsState(
        targetValue = ((if (isWaveRippleActive) 76 else 56) + edgeInsetDp).dp,
        animationSpec = waveSpring(dampingRatio = 0.78f, stiffness = 460f),
        label = "alphabetPopupClearance",
    )
    val waveScrubProgress by animateFloatAsState(
        targetValue = if (isWaveRippleActive) 1f else 0f,
        animationSpec = waveSpring(dampingRatio = 0.76f, stiffness = 480f),
        label = "alphabetWaveScrubProgress",
    )

    // Layer 2 (zIndex = 2f): 120Hz 3D Vertical Specular Cylinder / Drum rendering real neighbor letter folders!
    AnimatedVisibility(
        visible = currentBucket != null,
        enter = fadeIn(alphabetSyncSpring) + scaleIn(alphabetSyncSpring, initialScale = 0.94f),
        exit = fadeOut(alphabetSyncSpring) + scaleOut(alphabetSyncSpring, targetScale = 0.94f),
        modifier = Modifier
            .zIndex(2f)
            .align(if (leftHanded) Alignment.CenterStart else Alignment.CenterEnd)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(
                start = if (leftHanded) animatedPopupClearanceDp else 10.dp,
                end = if (leftHanded) 10.dp else animatedPopupClearanceDp,
                top = 20.dp,
                bottom = 20.dp,
            ),
    ) {
        val fallbackIdx = (selectedBucketIndex ?: retainedIndexForExit).coerceIn(0, buckets.lastIndex)
        if (buckets.getOrNull(fallbackIdx) == null && retainedBucketForExit == null) return@AnimatedVisibility

        val curDrumVal = if (selectedBucketIndex != null) drumPos.value else retainedIndexForExit.toFloat()
        val centerRound = curDrumVal.roundToInt().coerceIn(0, buckets.lastIndex)

        val nestedScrollConnection = remember(buckets.size) {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    if (source != NestedScrollSource.UserInput) return Offset.Zero
                    val anchor = (liveSelectedIdx ?: drumPos.value.roundToInt()).toFloat()
                    val diff = drumPos.value - anchor
                    // If the 3D drum is mid-rotation and finger reverses direction, unwind the drum first!
                    if ((diff > 0.004f && available.y > 0f) || (diff < -0.004f && available.y < 0f)) {
                        if (!isDrumDragging) {
                            isDrumDragging = true
                            drumStartIdx = anchor.roundToInt().coerceIn(0, (liveBucketCount - 1).coerceAtLeast(0))
                        }
                        rotateDrumByFingerDy(available.y)
                        return Offset(0f, available.y)
                    }
                    return Offset.Zero
                }

                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource,
                ): Offset {
                    if (source != NestedScrollSource.UserInput) return Offset.Zero
                    if (abs(available.y) > 0.2f) {
                        if (!isDrumDragging) {
                            isDrumDragging = true
                            drumStartIdx = (liveSelectedIdx ?: drumPos.value.roundToInt())
                                .coerceIn(0, (liveBucketCount - 1).coerceAtLeast(0))
                        }
                        rotateDrumByFingerDy(available.y)
                        return Offset(0f, available.y)
                    }
                    return Offset.Zero
                }

                override suspend fun onPreFling(available: Velocity): Velocity {
                    if (isDrumDragging || abs(drumPos.value - drumPos.value.roundToInt().toFloat()) > 0.01f) {
                        isDrumDragging = false
                        val moved = settleDrumWithVelocity(available.y)
                        return if (moved) available else Velocity.Zero
                    }
                    return Velocity.Zero
                }

                override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                    if (isDrumDragging || abs(drumPos.value - drumPos.value.roundToInt().toFloat()) > 0.005f) {
                        isDrumDragging = false
                        settleDrumWithVelocity(available.y)
                    }
                    return Velocity.Zero
                }
            }
        }

        BoxWithConstraints(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxHeight(),
        ) {
            val maxAllowedHeight = (maxHeight - 24.dp).coerceAtLeast(220.dp)
            val cardWidth = maxWidth.coerceAtMost(316.dp)
            val iconPx = with(density) { 40.dp.roundToPx() }
            val popupShape = RoundedCornerShape(26.dp)
            val popupRimBrush = remember(isDark, accent) {
                Brush.verticalGradient(
                    listOf(
                        accent.copy(alpha = 0.62f),
                        Color.White.copy(alpha = if (isDark) 0.26f else 0.84f),
                        accent.copy(alpha = 0.34f),
                    ),
                )
            }

            val visibleIndices = remember(centerRound, buckets.size) {
                listOf(centerRound - 1, centerRound + 1, centerRound)
                    .distinct()
                    .filter { it in buckets.indices }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .widthIn(min = 216.dp, max = cardWidth)
                    .fillMaxHeight()
                    .nestedScroll(nestedScrollConnection)
                    .pointerInput(buckets.size) {
                        var lastDy = 0f
                        detectVerticalDragGestures(
                            onDragStart = {
                                lastDy = 0f
                                isDrumDragging = true
                                drumStartIdx = (liveSelectedIdx ?: drumPos.value.roundToInt())
                                    .coerceIn(0, (liveBucketCount - 1).coerceAtLeast(0))
                            },
                            onDragEnd = {
                                isDrumDragging = false
                                settleDrumWithVelocity(lastDy * 42f)
                            },
                            onDragCancel = {
                                isDrumDragging = false
                                settleDrumWithVelocity(0f)
                            },
                        ) { change, dragAmount ->
                            change.consume()
                            lastDy = dragAmount
                            rotateDrumByFingerDy(dragAmount)
                        }
                    },
            ) {
                visibleIndices.forEach { pageIdx ->
                    key(buckets[pageIdx].letter) {
                        val pageBucket = buckets[pageIdx]
                        val rel = pageIdx.toFloat() - curDrumVal
                        if (abs(rel) <= 1.34f) {
                            val isFrontCard = (pageIdx == centerRound && abs(rel) < 0.46f)
                            val pageCols = when {
                                pageBucket.apps.size >= 7 -> 4
                                pageBucket.apps.size >= 3 -> 3
                                else -> pageBucket.apps.size.coerceAtLeast(2)
                            }
                            val rowsNeeded = ceil(pageBucket.apps.size.toFloat() / pageCols.toFloat()).toInt().coerceAtLeast(1)
                            val cardTargetMaxH = minOf((rowsNeeded * 78 + 58).dp, maxAllowedHeight)
                            val gridState = rememberLazyGridState()
                            val theta = (rel * 0.90f).coerceIn(-1.42f, 1.42f)

                            Box(
                                modifier = Modifier
                                    .zIndex(10f - abs(rel) * 4f)
                                    .graphicsLayer {
                                        cameraDistance = 15f * this.density
                                        translationY = sin(theta) * cylinderRadiusPx
                                        rotationX = -rel * 27f
                                        val cylScale = 0.76f + 0.24f * cos(theta).coerceAtLeast(0f)
                                        val sc = cylScale * (1f - 0.02f * waveScrubProgress)
                                        scaleX = sc
                                        scaleY = sc
                                        alpha = (1f - abs(rel) * 0.62f).coerceIn(0f, 1f)
                                        transformOrigin = TransformOrigin(if (leftHanded) 0f else 1f, 0.5f)
                                    }
                                    .widthIn(min = 216.dp, max = cardWidth)
                                    .heightIn(max = cardTargetMaxH)
                                    .specularGlass(
                                        shape = popupShape,
                                        accentTint = accent,
                                        fillAlpha = if (isDark) 0.95f else 0.97f,
                                        cornerRadiusDp = 26.dp,
                                        borderWidth = 0.dp,
                                    )
                                    .drawWithContent {
                                        drawContent()
                                        val sw = 1.35.dp.toPx()
                                        val half = sw * 0.5f
                                        val cr = (26.dp.toPx() - half).coerceAtLeast(2f)
                                        if (size.width > sw * 2f && size.height > sw * 2f) {
                                            drawRoundRect(
                                                brush = popupRimBrush,
                                                topLeft = Offset(half, half),
                                                size = Size(size.width - sw, size.height - sw),
                                                cornerRadius = CornerRadius(cr, cr),
                                                style = Stroke(width = sw),
                                            )
                                        }
                                    }
                                    .then(
                                        if (!isFrontCard) {
                                            Modifier.clickable {
                                                selectedBucketIndex = pageIdx
                                                HapticsEngine.alphabetTick(context, pageIdx)
                                                scope.launch {
                                                    drumPos.animateTo(
                                                        pageIdx.toFloat(),
                                                        waveSpring(dampingRatio = 0.85f, stiffness = 440f),
                                                    )
                                                }
                                            }
                                        } else {
                                            Modifier.testTag("alphabet-wave-popup")
                                        },
                                    )
                                    .padding(horizontal = 11.dp, vertical = 11.dp),
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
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
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .clickable {
                                                        selectedBucketIndex = null
                                                        isScrubbing = false
                                                        isDrumDragging = false
                                                    },
                                            ) {
                                                Text(text = "×", color = MutedFrostText, fontSize = 18.sp)
                                            }
                                        }
                                    }

                                    LazyVerticalGrid(
                                        state = gridState,
                                        userScrollEnabled = isFrontCard,
                                        columns = GridCells.Fixed(pageCols),
                                        contentPadding = PaddingValues(top = 6.dp, bottom = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        items(pageBucket.apps, key = { it.first.key }) { (app, displayName) ->
                                            val bmp = rememberAppIcon(app, iconPx)
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .then(
                                                        if (isFrontCard) {
                                                            Modifier.combinedClickable(
                                                                onClick = {
                                                                    HapticsEngine.stage1Snap(context)
                                                                    selectedBucketIndex = null
                                                                    isScrubbing = false
                                                                    isDrumDragging = false
                                                                    openApp(context, app)
                                                                },
                                                                onLongClick = {
                                                                    HapticsEngine.stage1Snap(context)
                                                                    selectedBucketIndex = null
                                                                    isScrubbing = false
                                                                    isDrumDragging = false
                                                                    onLongPressApp(app)
                                                                },
                                                            )
                                                        } else {
                                                            Modifier
                                                        },
                                                    )
                                                    .padding(horizontal = 3.dp, vertical = 4.dp),
                                            ) {
                                                Box(
                                                    Modifier
                                                        .size(42.dp)
                                                        .adaptiveIconJewelFrame(RoundedCornerShape(13.dp), accent),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    bmp?.let { Image(it, contentDescription = displayName, modifier = Modifier.matchParentSize()) }
                                                }
                                                Spacer(Modifier.height(4.dp))
                                                Text(
                                                    text = displayName,
                                                    color = primaryText,
                                                    fontSize = 10.5.sp,
                                                    lineHeight = 12.sp,
                                                    fontWeight = FontWeight.Normal,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier.fillMaxWidth(),
                                                )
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
    val effectiveWaveCenterY = if (isScrubbing && scrubY >= 0f) {
        scrubY
    } else {
        interpolateDrumCoordinate(
            drumPos = drumPos.value,
            centers = letterCentersY,
            count = buckets.size,
            fallbackSpanPx = railHeightPx,
        )
    }

    // Layer 3 (zIndex = 3f): Unified English A–Z Vertical Gaussian Alphabet Wave Rail (synced with 3D Drum!)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .zIndex(3f)
            .align(railAlignment)
            .graphicsLayer { alpha = effectiveRailAlpha }
            .fillMaxHeight(0.78f)
            .padding(
                start = if (leftHanded) edgeInsetDp.dp else 0.dp,
                end = if (leftHanded) 0.dp else edgeInsetDp.dp,
            )
            .width(44.dp)
            .systemGestureExclusion()
            .onSizeChanged { railHeightPx = it.height.toFloat().coerceAtLeast(1f) }
            .pointerInput(buckets) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    HapticsEngine.resetAlphabetScrub()
                    isScrubbing = true
                    isDrumDragging = false
                    scrubY = down.position.y
                    val firstIdx = resolveNearestLetterIndex(
                        touchY = down.position.y,
                        letterCentersY = letterCentersY,
                        count = buckets.size,
                        railHeightPx = railHeightPx,
                    )
                    selectedBucketIndex = firstIdx
                    scope.launch { drumPos.snapTo(firstIdx.toFloat()) }
                    HapticsEngine.alphabetTick(context, firstIdx)

                    var pressed = true
                    while (pressed) {
                        val event = awaitPointerEvent()
                        val ptr = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull { it.pressed }
                        if (ptr == null || !ptr.pressed) {
                            pressed = false
                        } else {
                            ptr.consume()
                            scrubY = ptr.position.y
                            val idx = resolveNearestLetterIndex(
                                touchY = ptr.position.y,
                                letterCentersY = letterCentersY,
                                count = buckets.size,
                                railHeightPx = railHeightPx,
                            )
                            if (selectedBucketIndex != idx) {
                                selectedBucketIndex = idx
                                scope.launch { drumPos.snapTo(idx.toFloat()) }
                                HapticsEngine.alphabetTick(context, idx)
                            }
                        }
                    }
                    isScrubbing = false
                    HapticsEngine.resetAlphabetScrub()
                }
            }
            .testTag("alphabet-wave-rail"),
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
                Text(
                    text = bucket.letter,
                    color = if (isSelected) accent else primaryText,
                    fontSize = 12.5.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.graphicsLayer {
                        val restScale = if (isSelected) 1.20f else 1f
                        val restAlpha = if (isSelected) 1f else 0.72f
                        if (waveScrubProgress > 0.002f && effectiveWaveCenterY >= 0f) {
                            val cy = letterCentersY[index].takeUnless { it.isNaN() }
                                ?: (((index + 0.5f) / buckets.size) * railHeightPx)
                            val dist = (cy - effectiveWaveCenterY) / sigmaPx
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
