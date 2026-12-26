package studio.alot.volna.launcher.home.glass

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.VectorConverter
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.round
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withTimeoutOrNull
import studio.alot.volna.launcher.core.openApp
import kotlin.math.roundToInt
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.util.VelocityTracker
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import studio.alot.volna.launcher.theme.ObsidianSurface
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import studio.alot.volna.launcher.home.wave.waveSpring
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import studio.alot.volna.launcher.R
import studio.alot.volna.launcher.core.AppEntry
import studio.alot.volna.launcher.core.HapticsEngine
import studio.alot.volna.launcher.core.RuEnSearchMatcher
import studio.alot.volna.launcher.core.rememberAppIcon
import studio.alot.volna.launcher.home.wave.AlphabetBucket
import studio.alot.volna.launcher.home.wave.resolveContinuousLetterPosition
import studio.alot.volna.launcher.home.wave.computeSingleCardDrumOffset
import studio.alot.volna.launcher.home.wave.buildDrumCumulativeCenters
import androidx.compose.runtime.derivedStateOf
import studio.alot.volna.launcher.home.wave.applyDrumRubberBandDelta
import studio.alot.volna.launcher.home.wave.interpolateDrumCoordinate
import studio.alot.volna.launcher.home.wave.resolveDrumFlingTargetIndex
import studio.alot.volna.launcher.home.wave.DrumTouchVelocityTracker
import studio.alot.volna.launcher.home.wave.computeNonOverlappingDrumOffsets
import studio.alot.volna.launcher.home.wave.resolvePredictableDrumTargetIndex
import kotlin.math.cos
import kotlin.math.sin
import studio.alot.volna.launcher.theme.LocalIsDarkTheme
import studio.alot.volna.launcher.theme.MutedFrostText
import studio.alot.volna.launcher.theme.adaptivePrimaryTextColor
import studio.alot.volna.launcher.theme.glassSurface
import studio.alot.volna.launcher.theme.VolnaDialogHeader
import studio.alot.volna.launcher.theme.VolnaDialogPrimaryButton
import studio.alot.volna.launcher.theme.VolnaDialogSecondaryButton
import studio.alot.volna.launcher.theme.VolnaGlassDialog
import studio.alot.volna.launcher.theme.VolnaGlassTextField
import studio.alot.volna.launcher.theme.VolnaSelectBadge
import studio.alot.volna.launcher.core.openApp
import studio.alot.volna.launcher.core.rememberFastDrumIconMap
import studio.alot.volna.launcher.theme.DrumFastRoundedAppIcon
import studio.alot.volna.launcher.theme.adaptiveIconJewelFrame
import studio.alot.volna.launcher.theme.adaptiveLabelShadow
import studio.alot.volna.launcher.theme.drumFrostedCardSurface
import studio.alot.volna.launcher.theme.specularGlass
import kotlin.math.abs
import kotlin.math.exp

/**
 * Pure helper computing target horizontal folder/letter index when swiping horizontally on an open Glass folder:
 * - In LTR: swiping LEFT (`dragXPx < 0`) advances to `currentIndex + 1` (e.g. `O -> P`),
 *   swiping RIGHT (`dragXPx > 0`) returns to `currentIndex - 1` (e.g. `P -> O`).
 * - Automatically mirrors direction when `isRtl == true`.
 */
internal fun resolveAdjacentHorizontalBucket(
    currentIndex: Int,
    bucketCount: Int,
    dragXPx: Float,
    velocityXPx: Float,
    commitDistancePx: Float,
    flickVelocityPx: Float,
    minFlickPullPx: Float,
    isRtl: Boolean = false,
): Int {
    if (bucketCount <= 1 || currentIndex !in 0 until bucketCount) return currentIndex
    val dirDrag = if (isRtl) -dragXPx else dragXPx
    val dirVel = if (isRtl) -velocityXPx else velocityXPx

    val wantsNext = dirDrag <= -commitDistancePx ||
        (dirDrag <= -minFlickPullPx && dirVel <= -flickVelocityPx)
    if (wantsNext && currentIndex < bucketCount - 1) return currentIndex + 1

    val wantsPrev = dirDrag >= commitDistancePx ||
        (dirDrag >= minFlickPullPx && dirVel >= flickVelocityPx)
    if (wantsPrev && currentIndex > 0) return currentIndex - 1

    return currentIndex
}

/**
 * 120Hz Continuous 1-Swipe Horizontal Gaussian Alphabet Wave Overlay (`[А–Я]`):
 * - Activated the instant the user's thumb touches `[А–Я]` above the Dock — ZERO tap-then-tap required!
 * - Sliding horizontally across the thumb zone scrubs letters `A..Z` with a physical Gaussian wave arch
 *   and per-letter hardware haptic ticks.
 * - Sliding upward into the 4-column App Grid locks the active letter and highlights hovered app icons
 *   so lifting your finger over an icon launches it in **one continuous gesture** (or lifting on the letter
 *   rail leaves the card open for relaxed tapping).
 */
@Composable
fun GlassContinuousAlphabetOverlay(
    buckets: List<AlphabetBucket>,
    selectedIdx: Int,
    isScrubbing: Boolean,
    scrubRootX: Float,
    hoveredAppKey: String?,
    callbacks: IconCallbacks,
    accent: Color,
    onSelectIdx: (Int) -> Unit,
    onAppBoundsMeasured: (String, Rect) -> Unit,
    onWaveTopRootYMeasured: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    if (buckets.isEmpty()) return
    val context = LocalContext.current
    val density = LocalDensity.current
    val primaryText = adaptivePrimaryTextColor()
    val isDark = LocalIsDarkTheme.current
    val isRtlAz = LocalLayoutDirection.current == LayoutDirection.Rtl
    val azScope = rememberCoroutineScope()

    val safeIdx = selectedIdx.coerceIn(0, buckets.lastIndex)
    val maxArchPx = with(density) { 26.dp.toPx() }
    val sigmaPx = with(density) { 46.dp.toPx() }
    val drumStepPx = with(density) { 96.dp.toPx() }
    val jitterFloorPx = with(density) { 1.3.dp.toPx() }

    var railRootLeftPx by remember { mutableFloatStateOf(0f) }
    var railWidthPx by remember { mutableFloatStateOf(1f) }
    val letterLocalCentersX = remember(buckets.size) { FloatArray(buckets.size) { Float.NaN } }
    var frontCardBoundsInRoot by remember { mutableStateOf(Rect.Zero) }
    var waveBarBoundsInRoot by remember { mutableStateOf(Rect.Zero) }
    var overlayRootTopLeft by remember { mutableStateOf(Offset.Zero) }

    // Synchronous 0ms 120Hz float state: zero coroutine latency during scrubbing/dragging,
    // read strictly on RenderThread inside `.graphicsLayer { }`!
    var drumPosition by remember(buckets.size) { mutableFloatStateOf(safeIdx.toFloat()) }
    var settleJob by remember { mutableStateOf<Job?>(null) }
    var localDrumDragging by remember { mutableStateOf(false) }
    var localScrubbing by remember { mutableStateOf(false) }
    var localScrubX by remember { mutableFloatStateOf(-1f) }
    var lastKnownWaveX by remember { mutableFloatStateOf(-1f) }

    val liveSafeIdx by rememberUpdatedState(safeIdx)
    val liveOnSelectIdx by rememberUpdatedState(onSelectIdx)
    val liveExternalScrubbing by rememberUpdatedState(isScrubbing)

    fun syncAzIdxFromDrum(posVal: Float) {
        val rounded = posVal.roundToInt().coerceIn(0, buckets.lastIndex)
        if (rounded != liveSafeIdx) {
            HapticsEngine.alphabetTick(context, rounded)
            liveOnSelectIdx(rounded)
        }
    }

    fun launchHorizontalDrumSpring(
        targetFloat: Float,
        initialVelStepsPerSec: Float = 0f,
        stiffness: Float = 840f,
        damping: Float = 0.88f,
        tickAlongWay: Boolean = false,
    ) {
        val clamped = targetFloat.coerceIn(0f, buckets.lastIndex.coerceAtLeast(0).toFloat())
        settleJob?.cancel()
        val startVal = if (abs(clamped - drumPosition) > 1.6f) {
            val dir = if (clamped > drumPosition) 1f else -1f
            clamped - dir * 1.45f
        } else {
            drumPosition
        }
        drumPosition = startVal
        if (abs(clamped - startVal) < 0.003f && abs(initialVelStepsPerSec) < 0.05f) {
            drumPosition = clamped
            return
        }
        settleJob = azScope.launch {
            animate(
                initialValue = startVal,
                targetValue = clamped,
                initialVelocity = initialVelStepsPerSec.coerceIn(-18f, 18f),
                animationSpec = waveSpring(dampingRatio = damping, stiffness = stiffness),
            ) { value, _ ->
                drumPosition = value
                if (tickAlongWay) syncAzIdxFromDrum(value)
            }
        }
    }

    // 1. External 1-swipe glide from [А-Я] pill OR discrete external safeIdx updates:
    //    - Synchronous 0ms continuous tracking while sliding horizontally on [А-Я],
    //    - Instant smooth 1.45-facet drum roll if jumping from A (0) to thumb X (e.g. T = 18)!
    if (isScrubbing && !localDrumDragging && !localScrubbing) {
        val contTarget = if (scrubRootX >= 0f && railWidthPx > 20f) {
            val localX = (scrubRootX - railRootLeftPx).coerceIn(0f, railWidthPx)
            val cont = resolveContinuousLetterPosition(
                touchCoord = localX,
                letterCenters = letterLocalCentersX,
                count = buckets.size,
                railSpanPx = railWidthPx,
            )
            if (abs(cont - safeIdx.toFloat()) <= 1.2f) cont else safeIdx.toFloat()
        } else {
            safeIdx.toFloat()
        }
        if (abs(contTarget - drumPosition) <= 1.8f && settleJob?.isActive != true) {
            drumPosition = contTarget
        }
    }

    LaunchedEffect(safeIdx, isScrubbing) {
        if (!localDrumDragging && !localScrubbing) {
            if (isScrubbing) {
                // When [А-Я] first jumps from index 0 to the thumb's X letter, spin crisply into it!
                if (abs(safeIdx.toFloat() - drumPosition) > 1.8f) {
                    launchHorizontalDrumSpring(safeIdx.toFloat(), stiffness = 920f, damping = 0.90f)
                }
            } else {
                launchHorizontalDrumSpring(safeIdx.toFloat(), stiffness = 780f, damping = 0.90f)
            }
        }
    }

    val veilBrush = remember(isDark, accent) {
        if (isDark) {
            Brush.verticalGradient(
                listOf(
                    Color(0xFF050912).copy(alpha = 0.56f),
                    accent.copy(alpha = 0.10f),
                    Color(0xFF050912).copy(alpha = 0.66f),
                ),
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    Color(0xFFEEF3FA).copy(alpha = 0.62f),
                    accent.copy(alpha = 0.10f),
                    Color(0xFFE4ECF7).copy(alpha = 0.70f),
                ),
            )
        }
    }

    val activeWaveScrubbing = isScrubbing || localScrubbing
    val effectiveLocalScrubX = when {
        localScrubbing -> localScrubX
        isScrubbing -> (scrubRootX - railRootLeftPx)
        else -> -1f
    }
    if (effectiveLocalScrubX >= 0f) {
        lastKnownWaveX = effectiveLocalScrubX
    }
    val glassWaveProgress by animateFloatAsState(
        targetValue = if (activeWaveScrubbing) 1f else 0f,
        animationSpec = waveSpring(dampingRatio = 0.84f, stiffness = 540f),
        label = "glassWaveProgress",
    )
    // Constant reserve height prevents 30 layout passes of the 3D Drum Stage whenever the thumb touches/lifts!
    val waveTrackReserveHeightDp = 76.dp
    val icon46Px = with(density) { 46.dp.roundToPx() }
    val allGlassDrumApps = remember(buckets) { buckets.flatMap { b -> b.apps.map { it.first } } }
    val glassFastIconMap = rememberFastDrumIconMap(apps = allGlassDrumApps, sizePx = icon46Px)
    val liveBuckets by rememberUpdatedState(buckets)

    BoxWithConstraints(
        contentAlignment = Alignment.BottomCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(veilBrush)
            .onGloballyPositioned { overlayRootTopLeft = it.boundsInRoot().topLeft }
            .pointerInput(buckets.size, isRtlAz) {
                val slop = viewConfiguration.touchSlop
                val velTracker = DrumTouchVelocityTracker(jitterFloorPx = jitterFloorPx, pauseResetMs = 55L)
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    if (liveExternalScrubbing) return@awaitEachGesture
                    val downRoot = overlayRootTopLeft + down.position
                    val inWaveBar = waveBarBoundsInRoot.inflate(8.dp.toPx()).contains(downRoot)
                    if (inWaveBar) return@awaitEachGesture
                    val startedInsideFrontCard = frontCardBoundsInRoot.width > 1f &&
                        frontCardBoundsInRoot.contains(downRoot)

                    val startPos = down.position
                    var lastX = startPos.x
                    var spinning = false
                    var rejectedVert = false
                    var maxDist = 0f
                    var dragStartIdx = liveSafeIdx
                    var dragStartDrumPos = drumPosition
                    velTracker.reset(down.uptimeMillis)

                    try {
                    while (true) {
                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                        val ptr = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ptr.pressed) {
                            if (spinning) {
                                ptr.consume()
                                localDrumDragging = false
                                val relVelX = velTracker.computeReleaseVelocity(ptr.uptimeMillis)
                                val dirVelX = if (isRtlAz) -relVelX else relVelX
                                val targetIdx = resolvePredictableDrumTargetIndex(
                                    startIndex = dragStartIdx,
                                    dragStartPos = dragStartDrumPos,
                                    currentDrumPos = drumPosition,
                                    axisVelocityPx = dirVelX,
                                    stepPx = drumStepPx,
                                    count = buckets.size,
                                )
                                if (targetIdx != liveSafeIdx) {
                                    HapticsEngine.alphabetTick(context, targetIdx)
                                    liveOnSelectIdx(targetIdx)
                                }
                                val handoffVelSteps = -dirVelX / drumStepPx
                                launchHorizontalDrumSpring(
                                    targetFloat = targetIdx.toFloat(),
                                    initialVelStepsPerSec = handoffVelSteps,
                                    stiffness = 840f,
                                    damping = 0.90f,
                                    tickAlongWay = true,
                                )
                            } else if (!startedInsideFrontCard && maxDist < slop && !ptr.isConsumed) {
                                ptr.consume()
                                settleJob?.cancel()
                                onDismiss()
                            }
                            break
                        }
                        if (rejectedVert || liveExternalScrubbing) break
                        val dist = (ptr.position - startPos).getDistance()
                        if (dist > maxDist) maxDist = dist
                        val totalDx = ptr.position.x - startPos.x
                        val totalDy = ptr.position.y - startPos.y

                        if (!spinning && buckets.size > 1) {
                            if (startedInsideFrontCard && abs(totalDy) > slop && abs(totalDy) >= abs(totalDx)) {
                                rejectedVert = true
                                break
                            }
                            val horizThreshold = if (startedInsideFrontCard) slop * 0.70f else slop * 0.42f
                            val ratioReq = if (startedInsideFrontCard) 1.08f else 0.75f
                            if (abs(totalDx) > horizThreshold && abs(totalDx) >= abs(totalDy) * ratioReq) {
                                settleJob?.cancel()
                                spinning = true
                                localDrumDragging = true
                                dragStartIdx = liveSafeIdx
                                dragStartDrumPos = drumPosition
                                val dirTotalDx = if (isRtlAz) -totalDx else totalDx
                                drumPosition = applyDrumRubberBandDelta(drumPosition, -(dirTotalDx * 0.45f) / drumStepPx, buckets.size)
                                syncAzIdxFromDrum(drumPosition)
                                lastX = ptr.position.x
                                velTracker.reset(ptr.uptimeMillis)
                                ptr.consume()
                            }
                        } else if (spinning) {
                            ptr.consume()
                            val dx = ptr.position.x - lastX
                            lastX = ptr.position.x
                            velTracker.recordDelta(dx, ptr.uptimeMillis)
                            val dirDx = if (isRtlAz) -dx else dx
                            val nextPos = applyDrumRubberBandDelta(
                                currentPos = drumPosition,
                                rawDeltaSteps = -dirDx / drumStepPx,
                                count = buckets.size,
                            )
                            // Synchronous 0.00ms same-frame update!
                            drumPosition = nextPos
                            syncAzIdxFromDrum(nextPos)
                        }
                    }
                    } finally {
                        if (spinning || localDrumDragging) {
                            localDrumDragging = false
                        }
                    }
                }
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(vertical = 14.dp)
            .testTag("glass-az-overlay"),
    ) {
        val cardWidthDp = (maxWidth - 42.dp).coerceIn(260.dp, 430.dp)
        val cardWidthPx = with(density) { cardWidthDp.toPx() }
        val cylinderRadiusPx = cardWidthPx * 0.90f
        val frontBorderColor = accent.copy(alpha = if (isDark) 0.52f else 0.58f)
        val neighborBorderColor = primaryText.copy(alpha = if (isDark) 0.14f else 0.18f)

        val centerRound by remember(buckets.size) {
            derivedStateOf { drumPosition.roundToInt().coerceIn(0, buckets.lastIndex) }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
        ) {
            val visibleIndices = remember(centerRound, buckets.size) {
                listOf(centerRound - 2, centerRound + 2, centerRound - 1, centerRound + 1, centerRound)
                    .distinct()
                    .filter { it in buckets.indices }
            }

            // 1. Locked 120 FPS RenderThread Horizontal 3D Drum Stage
            Box(
                contentAlignment = Alignment.BottomCenter,
                modifier = Modifier.fillMaxWidth(),
            ) {
                visibleIndices.forEach { pageIdx ->
                    val bucketForPage = buckets[pageIdx]
                    key(bucketForPage.letter) {
                        val isFrontCard = (pageIdx == centerRound)
                        val prevB = buckets.getOrNull(pageIdx - 1)
                        val nextB = buckets.getOrNull(pageIdx + 1)
                        val appRows = remember(bucketForPage.apps) { bucketForPage.apps.chunked(4) }
                        val gridScroll = rememberScrollState()
                        val needsVertScroll = appRows.size > 4

                        LaunchedEffect(isFrontCard) {
                            if (!isFrontCard && needsVertScroll && gridScroll.value != 0) {
                                gridScroll.scrollTo(0)
                            }
                        }

                        Box(
                            modifier = Modifier
                                .zIndex(if (isFrontCard) 10f else if (abs(pageIdx - centerRound) == 1) 4f else 1f)
                                .graphicsLayer {
                                    val rel = pageIdx.toFloat() - drumPosition
                                    if (abs(rel) > 1.30f) {
                                        alpha = 0f
                                    } else {
                                        val signedRel = if (isRtlAz) -rel else rel
                                        val theta = (signedRel * 1.02f).coerceIn(-1.46f, 1.46f)
                                        cameraDistance = 14f * this.density
                                        translationX = sin(theta) * cylinderRadiusPx
                                        rotationY = (signedRel * 32f).coerceIn(-40f, 40f)
                                        val cylScale = (0.80f + 0.20f * cos(theta).coerceAtLeast(0f)).coerceIn(0.78f, 1f)
                                        val sc = cylScale * (1f - 0.018f * glassWaveProgress)
                                        scaleX = sc
                                        scaleY = sc
                                        alpha = (1f - abs(rel) * 0.46f).coerceIn(0f, 1f)
                                    }
                                }
                                .width(cardWidthDp)
                                .then(
                                    if (isFrontCard) {
                                        Modifier.onGloballyPositioned { frontCardBoundsInRoot = it.boundsInRoot() }
                                    } else {
                                        Modifier
                                    },
                                )
                                .drumFrostedCardSurface(
                                    cornerRadiusDp = 28.dp,
                                    accentTint = accent,
                                    isFrontCard = isFrontCard,
                                    fillAlpha = if (isDark) 0.96f else 0.98f,
                                )
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                ) {
                                    if (prevB != null && isFrontCard) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .height(28.dp)
                                                .clip(RoundedCornerShape(9.dp))
                                                .background(primaryText.copy(alpha = 0.06f))
                                                .clickable {
                                                    val target = (pageIdx - 1).coerceAtLeast(0)
                                                    HapticsEngine.alphabetTick(context, target)
                                                    onSelectIdx(target)
                                                    launchHorizontalDrumSpring(target.toFloat(), stiffness = 840f)
                                                }
                                                .padding(horizontal = 8.dp),
                                        ) {
                                            Text(
                                                text = "‹ ${prevB.letter}",
                                                color = MutedFrostText,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                        }
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(accent.copy(alpha = 0.22f)),
                                    ) {
                                        Text(
                                            text = bucketForPage.letter,
                                            color = accent,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    Text(
                                        text = "${bucketForPage.apps.size}",
                                        color = MutedFrostText,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(primaryText.copy(alpha = 0.08f))
                                            .padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                    if (nextB != null && isFrontCard) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .height(28.dp)
                                                .clip(RoundedCornerShape(9.dp))
                                                .background(primaryText.copy(alpha = 0.06f))
                                                .clickable {
                                                    val target = (pageIdx + 1).coerceAtMost(buckets.lastIndex)
                                                    HapticsEngine.alphabetTick(context, target)
                                                    onSelectIdx(target)
                                                    launchHorizontalDrumSpring(target.toFloat(), stiffness = 840f)
                                                }
                                                .padding(horizontal = 8.dp),
                                        ) {
                                            Text(
                                                text = "${nextB.letter} ›",
                                                color = MutedFrostText,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                        }
                                    }
                                    Text(
                                        text = stringResource(R.string.glass_az_drum_hint),
                                        color = MutedFrostText,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (isFrontCard) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(primaryText.copy(alpha = 0.08f))
                                                .clickable {
                                                    HapticsEngine.stage1Snap(context)
                                                    settleJob?.cancel()
                                                    onDismiss()
                                                },
                                        ) {
                                            CloseGlyph(size = 10.dp, color = MutedFrostText)
                                        }
                                    }
                                }

                                Column(
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 148.dp, max = 342.dp)
                                        .then(
                                            if (isFrontCard && needsVertScroll) {
                                                Modifier.verticalScroll(gridScroll, enabled = !localDrumDragging)
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .padding(vertical = 6.dp),
                                ) {
                                    appRows.forEach { rowItems ->
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            rowItems.forEach { (app, displayName) ->
                                                val isHovered = isFrontCard && hoveredAppKey == app.key
                                                var cellBoundsInRoot by remember(app.key) { mutableStateOf(Rect.Zero) }
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .then(
                                                            if (isHovered) {
                                                                Modifier
                                                                    .clip(RoundedCornerShape(16.dp))
                                                                    .background(accent.copy(alpha = 0.24f))
                                                                    .border(1.2.dp, accent, RoundedCornerShape(16.dp))
                                                            } else {
                                                                Modifier
                                                            },
                                                        )
                                                        .graphicsLayer {
                                                            val s = if (isHovered) 1.10f else 1f
                                                            scaleX = s
                                                            scaleY = s
                                                        }
                                                        .then(
                                                            if (isFrontCard) {
                                                                Modifier
                                                                    .onGloballyPositioned { coords ->
                                                                        val b = coords.boundsInRoot()
                                                                        cellBoundsInRoot = b
                                                                        onAppBoundsMeasured(app.key, b)
                                                                    }
                                                                    .pointerInput(app.key) {
                                                                        detectTapGestures(
                                                                            onTap = {
                                                                                HapticsEngine.stage1Snap(context)
                                                                                openApp(context, app)
                                                                                onDismiss()
                                                                            },
                                                                            onLongPress = {
                                                                                HapticsEngine.stage1Snap(context)
                                                                                callbacks.onLongPress(app, cellBoundsInRoot)
                                                                            },
                                                                        )
                                                                    }
                                                            } else {
                                                                Modifier
                                                            },
                                                        )
                                                        .padding(vertical = 4.dp, horizontal = 2.dp),
                                                ) {
                                                    Column(
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                    ) {
                                                        DrumFastRoundedAppIcon(
                                                            bitmap = glassFastIconMap[app.key],
                                                            size = 46.dp,
                                                            cornerRadius = 14.dp,
                                                            accentTint = accent,
                                                        )
                                                        Spacer(Modifier.height(4.dp))
                                                        Text(
                                                            text = displayName,
                                                            color = primaryText,
                                                            fontSize = 11.5.sp,
                                                            lineHeight = 14.5.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            style = androidx.compose.material3.LocalTextStyle.current.copy(
                                                                lineHeight = 14.5.sp,
                                                                shadow = adaptiveLabelShadow(),
                                                            ),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            textAlign = TextAlign.Center,
                                                            modifier = Modifier.widthIn(max = 68.dp),
                                                        )
                                                    }
                                                }
                                            }
                                            repeat(4 - rowItems.size) {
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

            // 2. Full-Width 120Hz Horizontal Gaussian Alphabet Wave Bar
            Box(
                contentAlignment = Alignment.BottomCenter,
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .height(waveTrackReserveHeightDp)
                    .onGloballyPositioned { waveBarBoundsInRoot = it.boundsInRoot() },
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .specularGlass(
                            shape = RoundedCornerShape(25.dp),
                            accentTint = accent,
                            fillAlpha = if (isDark) 0.88f else 0.94f,
                            cornerRadiusDp = 25.dp,
                        ),
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .padding(horizontal = 10.dp)
                        .onGloballyPositioned { coords ->
                            val b = coords.boundsInRoot()
                            railRootLeftPx = b.left
                            onWaveTopRootYMeasured(b.top - maxArchPx)
                        }
                        .onSizeChanged { railWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                        .pointerInput(buckets.size) {
                            val dragLockSlopPx = 3.0.dp.toPx()
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                down.consume()
                                val countNow = liveBuckets.size
                                if (countNow <= 0) return@awaitEachGesture
                                localScrubbing = true
                                localDrumDragging = false
                                val downX = down.position.x
                                localScrubX = downX

                                try {
                                    val firstCont = resolveContinuousLetterPosition(
                                        touchCoord = downX,
                                        letterCenters = letterLocalCentersX,
                                        count = countNow,
                                        railSpanPx = railWidthPx,
                                    )
                                    val firstIdx = firstCont.roundToInt().coerceIn(0, countNow - 1)
                                    if (firstIdx != liveSafeIdx) {
                                        liveOnSelectIdx(firstIdx)
                                        HapticsEngine.alphabetTick(context, firstIdx)
                                    }
                                    settleJob?.cancel()
                                    if (abs(firstCont - drumPosition) > 1.25f) {
                                        launchHorizontalDrumSpring(firstIdx.toFloat(), stiffness = 880f, damping = 0.88f)
                                    } else {
                                        drumPosition = firstCont
                                    }

                                    var slidingOnBar = false
                                    while (true) {
                                        val ev = awaitPointerEvent()
                                        val ptr = ev.changes.firstOrNull { it.id == down.id }
                                            ?: ev.changes.firstOrNull { it.pressed }
                                        if (ptr == null || !ptr.pressed) {
                                            ptr?.consume()
                                            break
                                        }
                                        ptr.consume()
                                        localScrubX = ptr.position.x
                                        if (!slidingOnBar && abs(ptr.position.x - downX) > dragLockSlopPx) {
                                            slidingOnBar = true
                                            settleJob?.cancel()
                                        }
                                        val cNow = liveBuckets.size.coerceAtLeast(1)
                                        val contPos = resolveContinuousLetterPosition(
                                            touchCoord = ptr.position.x,
                                            letterCenters = letterLocalCentersX,
                                            count = cNow,
                                            railSpanPx = railWidthPx,
                                        )
                                        val idx = contPos.roundToInt().coerceIn(0, cNow - 1)
                                        if (idx != liveSafeIdx) {
                                            liveOnSelectIdx(idx)
                                            HapticsEngine.alphabetTick(context, idx)
                                        }
                                        if (slidingOnBar || settleJob?.isActive != true) {
                                            drumPosition = contPos
                                        }
                                    }
                                    launchHorizontalDrumSpring(liveSafeIdx.toFloat(), stiffness = 840f, damping = 0.92f)
                                } finally {
                                    localScrubbing = false
                                }
                            }
                        },
                ) {
                    buckets.forEachIndexed { idx, bucket ->
                        val isSelected = idx == safeIdx
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .onPlaced { coords ->
                                    letterLocalCentersX[idx] = coords.positionInParent().x + coords.size.width * 0.5f
                                }
                                .graphicsLayer {
                                    clip = false
                                    val restTy = if (isSelected) -3f else 0f
                                    val restScale = if (isSelected) 1.22f else 1f
                                    val restAlpha = if (isSelected) 1f else 0.78f
                                    val anchorX = if (effectiveLocalScrubX >= 0f) effectiveLocalScrubX else lastKnownWaveX
                                    if (glassWaveProgress > 0.002f && anchorX >= 0f) {
                                        val cx = letterLocalCentersX[idx].takeUnless { it.isNaN() }
                                            ?: (((idx + 0.5f) / buckets.size) * railWidthPx)
                                        val dist = (cx - anchorX) / sigmaPx
                                        val weight = exp(-(dist * dist))
                                        val activeTy = -maxArchPx * weight
                                        val activeScale = 1f + 0.48f * weight
                                        val activeAlpha = (0.56f + 0.44f * weight).coerceIn(0.48f, 1f)
                                        translationY = restTy + (activeTy - restTy) * glassWaveProgress
                                        val s = restScale + (activeScale - restScale) * glassWaveProgress
                                        scaleX = s
                                        scaleY = s
                                        alpha = restAlpha + (activeAlpha - restAlpha) * glassWaveProgress
                                    } else {
                                        translationY = restTy
                                        scaleX = restScale
                                        scaleY = restScale
                                        alpha = restAlpha
                                    }
                                },
                        ) {
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(accent.copy(alpha = if (activeWaveScrubbing) 0.24f else 0.16f)),
                                )
                            }
                            Text(
                                text = bucket.letter,
                                color = if (isSelected) accent else primaryText,
                                fontSize = if (isSelected) 13.5.sp else 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(68.dp))
        }
    }
}

/** Non-wiggling callbacks for overlays & open folders. */
internal fun IconCallbacks.copyForLibrary() = IconCallbacks(
    wiggling = false,
    allowUninstall = allowUninstall,
    onLongPress = onLongPress,
    onRemove = onRemove,
    removeRemovesFromScreen = false,
)

/**
 * Opened Smart Folder / Custom Folder Overlay in Glass Mode — unified 28dp Specular Glass Lens design.
 */
@Composable
fun GlassGroupOverlay(
    title: String,
    apps: List<AppEntry>,
    callbacks: IconCallbacks,
    accent: Color,
    wiggling: Boolean = false,
    isEnlarged: Boolean = false,
    onToggleEnlarged: (() -> Unit)? = null,
    allFolderPages: List<Pair<GlassFolderItem, List<AppEntry>>> = emptyList(),
    folderIndex: Int = 0,
    totalFolderCount: Int = 1,
    prevFolderTitle: String? = null,
    nextFolderTitle: String? = null,
    onSwitchFolderByIndex: ((Int) -> Unit)? = null,
    onEnterWiggle: () -> Unit = {},
    onExitWiggle: () -> Unit = {},
    onReorderApps: (List<String>) -> Unit = {},
    onRemoveAppFromFolder: ((AppEntry) -> Unit)? = null,
    onLongPressAppInFolder: ((AppEntry, Rect) -> Unit)? = null,
    onEditFolder: (() -> Unit)? = null,
    onRemoveFolder: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val primaryText = adaptivePrimaryTextColor()
    val isDark = LocalIsDarkTheme.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val fldScope = rememberCoroutineScope()
    val backdropColor = if (isDark) Color(0xFF050912).copy(alpha = 0.58f) else Color(0xFF1E293B).copy(alpha = 0.28f)
    val cardShape = RoundedCornerShape(28.dp)
    val rimBrush = remember(isDark, accent) {
        Brush.verticalGradient(
            listOf(
                accent.copy(alpha = 0.52f),
                Color.White.copy(alpha = if (isDark) 0.20f else 0.78f),
                accent.copy(alpha = 0.24f),
            ),
        )
    }

    val effectivePages = remember(allFolderPages, title, apps, isEnlarged) {
        if (allFolderPages.isNotEmpty()) {
            allFolderPages
        } else {
            listOf(
                GlassFolderItem(
                    id = "single",
                    title = title,
                    appKeys = apps.map { it.key },
                    enlarged = isEnlarged,
                ) to apps,
            )
        }
    }
    val safeFolderCount = maxOf(totalFolderCount, effectivePages.size, 1)
    val safeFolderIdx = folderIndex.coerceIn(0, safeFolderCount - 1)
    val drumStepPx = with(density) { 96.dp.toPx() }
    val interCardGapPx = with(density) { 14.dp.toPx() }
    val jitterFloorPx = with(density) { 1.4.dp.toPx() }
    var cardSlotWidthPx by remember { mutableFloatStateOf(with(density) { 340.dp.toPx() }) }

    var folderDrumPos by remember(safeFolderCount) { mutableFloatStateOf(safeFolderIdx.toFloat()) }
    var folderSettleJob by remember { mutableStateOf<Job?>(null) }
    var drumDragging by remember { mutableStateOf(false) }
    var frontCardBoundsInRoot by remember { mutableStateOf(Rect.Zero) }
    var overlayRootOrigin by remember { mutableStateOf(Offset.Zero) }

    val liveFldIdx by rememberUpdatedState(safeFolderIdx)
    val liveFldTotal by rememberUpdatedState(safeFolderCount)
    val liveFldWiggling by rememberUpdatedState(wiggling)
    val liveSwitchFld by rememberUpdatedState(onSwitchFolderByIndex)

    fun animateFolderDrumTo(
        targetFloat: Float,
        initialVelSteps: Float = 0f,
        stiffness: Float = 820f,
        damping: Float = 0.90f,
        onFrame: ((Float) -> Unit)? = null,
    ) {
        folderSettleJob?.cancel()
        val startVal = folderDrumPos
        if (abs(targetFloat - startVal) < 0.003f && abs(initialVelSteps) < 0.05f) {
            folderDrumPos = targetFloat
            return
        }
        folderSettleJob = fldScope.launch {
            androidx.compose.animation.core.animate(
                initialValue = startVal,
                targetValue = targetFloat,
                initialVelocity = initialVelSteps.coerceIn(-18f, 18f),
                animationSpec = waveSpring(dampingRatio = damping, stiffness = stiffness),
            ) { v, _ ->
                folderDrumPos = v
                onFrame?.invoke(v)
            }
        }
    }

    LaunchedEffect(safeFolderIdx, wiggling) {
        if (wiggling) {
            folderSettleJob?.cancel()
            drumDragging = false
            folderDrumPos = safeFolderIdx.toFloat()
        } else if (!drumDragging && abs(folderDrumPos - safeFolderIdx.toFloat()) > 0.01f) {
            animateFolderDrumTo(safeFolderIdx.toFloat(), stiffness = 820f, damping = 0.90f)
        }
    }

    fun syncFolderFromDrum(posVal: Float) {
        val cb = liveSwitchFld ?: return
        val rounded = posVal.roundToInt().coerceIn(0, liveFldTotal - 1)
        if (rounded != liveFldIdx) {
            HapticsEngine.alphabetTick(context, rounded)
            cb(rounded)
        }
    }

    val statusTopDp = androidx.compose.foundation.layout.WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val cutoutTopDp = androidx.compose.foundation.layout.WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
    val navBottomDp = androidx.compose.foundation.layout.WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val safeTopPad = maxOf(statusTopDp, cutoutTopDp, 38.dp) + 14.dp
    val safeBotPad = navBottomDp.coerceAtLeast(14.dp) + 18.dp

    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(backdropColor)
            .onGloballyPositioned { overlayRootOrigin = it.boundsInRoot().topLeft }
            // Full-Screen Horizontal 120Hz 3D Folder Drum Gesture (backdrop OR card before 280ms icon hold!)
            .pointerInput(safeFolderCount, isRtl) {
                val slop = viewConfiguration.touchSlop
                val velTracker = DrumTouchVelocityTracker(jitterFloorPx = jitterFloorPx, pauseResetMs = 55L)
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val downRoot = overlayRootOrigin + down.position
                    val startedInsideFrontCard = frontCardBoundsInRoot.width > 1f &&
                        frontCardBoundsInRoot.contains(downRoot)
                    val downMs = SystemClock.uptimeMillis()
                    val startPos = down.position
                    var lastX = startPos.x
                    var spinning = false
                    var rejected = false
                    var maxDist = 0f
                    var dragStartIdx = liveFldIdx
                    var dragStartDrumPos = folderDrumPos
                    velTracker.reset(down.uptimeMillis)

                    try {
                        while (true) {
                            val ev = awaitPointerEvent(PointerEventPass.Initial)
                            val ptr = ev.changes.firstOrNull { it.id == down.id } ?: break
                            if (!ptr.pressed) {
                                if (spinning) {
                                    ptr.consume()
                                    drumDragging = false
                                    val relVelX = velTracker.computeReleaseVelocity(ptr.uptimeMillis)
                                    val dirVelX = if (isRtl) -relVelX else relVelX
                                    val targetIdx = resolvePredictableDrumTargetIndex(
                                        startIndex = dragStartIdx,
                                        dragStartPos = dragStartDrumPos,
                                        currentDrumPos = folderDrumPos,
                                        axisVelocityPx = dirVelX,
                                        stepPx = drumStepPx,
                                        count = liveFldTotal,
                                    )
                                    if (targetIdx != liveFldIdx) {
                                        HapticsEngine.alphabetTick(context, targetIdx)
                                        liveSwitchFld?.invoke(targetIdx)
                                    }
                                    val handoffVelSteps = -dirVelX / drumStepPx
                                    animateFolderDrumTo(
                                        targetFloat = targetIdx.toFloat(),
                                        initialVelSteps = handoffVelSteps,
                                        stiffness = 840f,
                                        damping = 0.90f,
                                        onFrame = { syncFolderFromDrum(it) },
                                    )
                                } else if (!startedInsideFrontCard && maxDist < slop && !ptr.isConsumed) {
                                    ptr.consume()
                                    folderSettleJob?.cancel()
                                    onDismiss()
                                }
                                break
                            }
                            if (rejected) break
                            val dist = (ptr.position - startPos).getDistance()
                            if (dist > maxDist) maxDist = dist
                            val totalDx = ptr.position.x - startPos.x
                            val totalDy = ptr.position.y - startPos.y

                            if (!spinning) {
                                val canSpinDrum = !liveFldWiggling && liveFldTotal > 1 && liveSwitchFld != null
                                if (!canSpinDrum) {
                                    if (startedInsideFrontCard) {
                                        rejected = true
                                        break
                                    }
                                } else {
                                    if (startedInsideFrontCard && SystemClock.uptimeMillis() - downMs > 280L) {
                                        rejected = true
                                        break
                                    }
                                    if (startedInsideFrontCard && abs(totalDy) > slop && abs(totalDy) >= abs(totalDx)) {
                                        rejected = true
                                        break
                                    }
                                    val horizThreshold = if (startedInsideFrontCard) slop * 0.70f else slop * 0.42f
                                    val ratioReq = if (startedInsideFrontCard) 1.12f else 0.78f
                                    if (abs(totalDx) > horizThreshold && abs(totalDx) >= abs(totalDy) * ratioReq) {
                                        folderSettleJob?.cancel()
                                        spinning = true
                                        drumDragging = true
                                        dragStartIdx = liveFldIdx
                                        dragStartDrumPos = folderDrumPos
                                        val dirTotalDx = if (isRtl) -totalDx else totalDx
                                        folderDrumPos = applyDrumRubberBandDelta(folderDrumPos, -(dirTotalDx * 0.45f) / drumStepPx, liveFldTotal)
                                        syncFolderFromDrum(folderDrumPos)
                                        lastX = ptr.position.x
                                        velTracker.reset(ptr.uptimeMillis)
                                        ptr.consume()
                                    }
                                }
                            } else {
                                ptr.consume()
                                val dx = ptr.position.x - lastX
                                lastX = ptr.position.x
                                velTracker.recordDelta(dx, ptr.uptimeMillis)
                                val dirDx = if (isRtl) -dx else dx
                                val nextPos = applyDrumRubberBandDelta(
                                    currentPos = folderDrumPos,
                                    rawDeltaSteps = -dirDx / drumStepPx,
                                    count = liveFldTotal,
                                )
                                folderDrumPos = nextPos
                                syncFolderFromDrum(nextPos)
                            }
                        }
                    } finally {
                        if (spinning || drumDragging) {
                            drumDragging = false
                        }
                    }
                }
            }
            .padding(start = 16.dp, end = 16.dp, top = safeTopPad, bottom = safeBotPad),
    ) {
        val gridMaxH = (maxHeight - 92.dp).coerceIn(120.dp, 440.dp)
        val centerRound by remember(effectivePages.size, wiggling, safeFolderIdx) {
            derivedStateOf {
                val v = if (wiggling) safeFolderIdx.toFloat() else folderDrumPos
                v.roundToInt().coerceIn(0, effectivePages.lastIndex.coerceAtLeast(0))
            }
        }
        val visibleIndices = remember(centerRound, effectivePages.size, wiggling, safeFolderIdx) {
            if (wiggling || effectivePages.size <= 1) {
                listOf(safeFolderIdx.coerceIn(0, effectivePages.lastIndex.coerceAtLeast(0)))
            } else {
                listOf(centerRound - 1, centerRound + 1, centerRound)
                    .distinct()
                    .filter { it in effectivePages.indices }
            }
        }

        val cumulativeFolderCentersX = remember(effectivePages.size, cardSlotWidthPx, interCardGapPx) {
            buildDrumCumulativeCenters(FloatArray(effectivePages.size) { cardSlotWidthPx }, interCardGapPx)
        }
        val folderArcRefPx = (cardSlotWidthPx * 1.15f).coerceAtLeast(240f)

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .onSizeChanged { cardSlotWidthPx = it.width.toFloat().coerceAtLeast(200f) },
        ) {
            visibleIndices.forEach { pageIdx ->
                val (pageFolder, pageAppsRaw) = effectivePages[pageIdx]
                val isActiveLogicalPage = (pageIdx == safeFolderIdx)
                val pageTitle = if (isActiveLogicalPage) title else pageFolder.title
                val pageApps = if (isActiveLogicalPage) apps else pageAppsRaw
                val pageEnlarged = if (isActiveLogicalPage) isEnlarged else pageFolder.enlarged

                key(pageFolder.id + "_$pageIdx") {
                    val isFrontCard = (pageIdx == centerRound)
                    run {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .zIndex(if (isFrontCard) 10f else 4f)
                                .graphicsLayer {
                                    val liveDrum = if (wiggling) safeFolderIdx.toFloat() else folderDrumPos
                                    val rel = pageIdx.toFloat() - liveDrum
                                    if (abs(rel) > 1.28f) {
                                        alpha = 0f
                                    } else {
                                        val signedRel = if (isRtl) -rel else rel
                                        val baseDelta = computeSingleCardDrumOffset(
                                            cardIndex = pageIdx,
                                            drumPos = liveDrum,
                                            cumulativeCentersPx = cumulativeFolderCentersX,
                                            fallbackExtentPx = cardSlotWidthPx,
                                        )
                                        val rawDeltaX = if (isRtl) -baseDelta else baseDelta
                                        val normArc = (rawDeltaX / folderArcRefPx).coerceIn(-1.35f, 1.35f)
                                        val curvedTx = (sin(normArc * 0.62f) / 0.62f) * folderArcRefPx
                                        val theta = (signedRel * 0.85f).coerceIn(-1.35f, 1.35f)
                                        cameraDistance = 16f * this.density
                                        translationX = curvedTx
                                        rotationY = (signedRel * 20f).coerceIn(-26f, 26f)
                                        val cylScale = (0.86f + 0.14f * cos(theta).coerceAtLeast(0f)).coerceIn(0.84f, 1f)
                                        scaleX = cylScale
                                        scaleY = cylScale
                                        alpha = (1f - abs(rel) * 0.60f).coerceIn(0f, 1f)
                                    }
                                }
                                .fillMaxWidth()
                                .then(
                                    if (isFrontCard) {
                                        Modifier
                                            .onGloballyPositioned { frontCardBoundsInRoot = it.boundsInRoot() }
                                            .pointerInput(Unit) { detectTapGestures { } }
                                    } else {
                                        Modifier
                                    },
                                )
                                .specularGlass(
                                    shape = cardShape,
                                    accentTint = accent,
                                    fillAlpha = if (isDark) 0.95f else 0.97f,
                                    cornerRadiusDp = 28.dp,
                                )
                                .border(width = 1.15.dp, brush = rimBrush, shape = cardShape)
                                .padding(horizontal = 16.dp, vertical = 18.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                            ) {
                                val hasPrev = pageIdx > 0 && onSwitchFolderByIndex != null && !wiggling && isFrontCard
                                if (hasPrev) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(primaryText.copy(alpha = 0.06f))
                                            .clickable {
                                                val t = (pageIdx - 1).coerceAtLeast(0)
                                                HapticsEngine.alphabetTick(context, t)
                                                onSwitchFolderByIndex?.invoke(t)
                                                animateFolderDrumTo(t.toFloat(), stiffness = 820f, damping = 0.92f)
                                            },
                                    ) {
                                        Text("‹", color = MutedFrostText, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Text(
                                    text = pageTitle,
                                    color = primaryText,
                                    fontSize = 18.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                val hasNext = pageIdx < safeFolderCount - 1 && onSwitchFolderByIndex != null && !wiggling && isFrontCard
                                if (hasNext) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(primaryText.copy(alpha = 0.06f))
                                            .clickable {
                                                val t = (pageIdx + 1).coerceAtMost(safeFolderCount - 1)
                                                HapticsEngine.alphabetTick(context, t)
                                                onSwitchFolderByIndex?.invoke(t)
                                                animateFolderDrumTo(t.toFloat(), stiffness = 820f, damping = 0.92f)
                                            },
                                    ) {
                                        Text("›", color = MutedFrostText, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Text(
                                    text = "${pageApps.size}",
                                    color = MutedFrostText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(primaryText.copy(alpha = 0.08f))
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                                if (isFrontCard && isActiveLogicalPage && onToggleEnlarged != null) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(if (pageEnlarged) accent.copy(alpha = 0.20f) else primaryText.copy(alpha = 0.08f))
                                            .border(
                                                0.75.dp,
                                                if (pageEnlarged) accent.copy(alpha = 0.55f) else primaryText.copy(alpha = 0.16f),
                                                RoundedCornerShape(50),
                                            )
                                            .clickable {
                                                HapticsEngine.stage1Snap(context)
                                                onToggleEnlarged()
                                            }
                                            .padding(horizontal = 9.dp, vertical = 5.dp),
                                    ) {
                                        Text(
                                            text = stringResource(
                                                if (pageEnlarged) R.string.folder_size_2x2_badge else R.string.folder_size_1x1_badge,
                                            ),
                                            color = if (pageEnlarged) accent else primaryText,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                                if (isFrontCard && isActiveLogicalPage && onEditFolder != null) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(primaryText.copy(alpha = 0.08f))
                                            .border(0.75.dp, primaryText.copy(alpha = 0.16f), RoundedCornerShape(50))
                                            .clickable {
                                                HapticsEngine.stage1Snap(context)
                                                onEditFolder()
                                            }
                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.edit),
                                            color = primaryText,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                                if (isFrontCard && isActiveLogicalPage && wiggling) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(accent.copy(alpha = 0.22f))
                                            .border(0.95.dp, accent.copy(alpha = 0.58f), RoundedCornerShape(50))
                                            .clickable {
                                                HapticsEngine.stage1Snap(context)
                                                onExitWiggle()
                                            }
                                            .padding(horizontal = 11.dp, vertical = 5.dp),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.done),
                                            color = accent,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                                if (isFrontCard && isActiveLogicalPage && onRemoveFolder != null) {
                                    val delColor = if (isDark) Color(0xFFFF8A80) else Color(0xFFDC2626)
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(delColor.copy(alpha = 0.12f))
                                            .clickable {
                                                HapticsEngine.stage1Snap(context)
                                                onRemoveFolder()
                                            },
                                    ) {
                                        MinusGlyph(size = 14.dp, color = delColor)
                                    }
                                }
                                if (isFrontCard) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(primaryText.copy(alpha = 0.08f))
                                            .clickable {
                                                HapticsEngine.stage1Snap(context)
                                                onDismiss()
                                            },
                                    ) {
                                        CloseGlyph(size = 10.dp, color = MutedFrostText)
                                    }
                                }
                            }

                            if (!isFrontCard || !isActiveLogicalPage) {
                                // Lightweight 3D Neighbor Drum Facet Grid displaying real app icons!
                                val cols = 4
                                val cellHeight = 84.dp
                                val totalRows = ((pageApps.size + cols - 1) / cols).coerceAtLeast(1)
                                BoxWithConstraints(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 92.dp, max = gridMaxH),
                                ) {
                                    val cellWidth = maxWidth / cols
                                    val maxLabelWidthDp = (cellWidth - 6.dp).coerceAtLeast(52.dp)
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 6.dp),
                                    ) {
                                        pageApps.take(cols * minOf(totalRows, 4)).chunked(cols).forEach { rowApps ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(cellHeight),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                rowApps.forEach { neighborApp ->
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier.size(cellWidth, cellHeight),
                                                    ) {
                                                        GlassIcon(
                                                            app = neighborApp,
                                                            callbacks = callbacks.copyForLibrary(),
                                                            iconSize = 46.dp,
                                                            maxLabelWidth = maxLabelWidthDp,
                                                            labelColor = primaryText,
                                                            gridManagedGestures = true,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                // Active Front Folder Card: Full 120Hz Interactive Reorderable 4-Column Grid!
                                val cols = 4
                                val cellHeight = 84.dp
                                val topPadDp = 6.dp
                                val totalRows = ((pageApps.size + cols - 1) / cols).coerceAtLeast(1)
                                val contentHeightDp = (cellHeight * totalRows + topPadDp * 2).coerceAtLeast(92.dp)
                                val folderScroll = rememberScrollState()

                                var viewportBoundsInRoot by remember { mutableStateOf(Rect.Zero) }
                                var draggedAppKey by remember { mutableStateOf<String?>(null) }
                                var dragFingerRoot by remember { mutableStateOf(Offset.Zero) }
                                var dragGrabOffsetPx by remember { mutableStateOf(Offset.Zero) }
                                var lastReorderMs by remember { mutableLongStateOf(0L) }

                                val measuredIconBounds = remember { mutableStateMapOf<String, Rect>() }
                                val measuredBadgeBounds = remember { mutableStateMapOf<String, Rect>() }
                                val currentVisualPosByKey = remember { HashMap<String, Offset>() }

                                BoxWithConstraints(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 92.dp, max = gridMaxH)
                                        .onGloballyPositioned { viewportBoundsInRoot = it.boundsInRoot() },
                                ) {
                                    val cellWidth = maxWidth / cols
                                    val cellWidthPx = with(density) { cellWidth.toPx() }.coerceAtLeast(1f)
                                    val cellHeightPx = with(density) { cellHeight.toPx() }.coerceAtLeast(1f)
                                    val topPadPx = with(density) { topPadDp.toPx() }
                                    val iconSizeDp = 46.dp
                                    val maxLabelWidthDp = (cellWidth - 6.dp).coerceAtLeast(52.dp)

                                    val liveApps by rememberUpdatedState(pageApps)
                                    val liveWiggling by rememberUpdatedState(wiggling)
                                    val liveViewportBounds by rememberUpdatedState(viewportBoundsInRoot)
                                    val liveReorderCb by rememberUpdatedState(onReorderApps)
                                    val liveEnterWiggle by rememberUpdatedState(onEnterWiggle)
                                    val liveRemoveAppCb by rememberUpdatedState(onRemoveAppFromFolder)
                                    val liveLongPressCb by rememberUpdatedState(onLongPressAppInFolder)

                                    fun slotOffsetForIndex(index: Int): Offset {
                                        val col = index % cols
                                        val row = index / cols
                                        val visualCol = if (isRtl) (cols - 1 - col).coerceAtLeast(0) else col
                                        return Offset(
                                            x = visualCol * cellWidthPx,
                                            y = topPadPx + row * cellHeightPx,
                                        )
                                    }

                                    fun evaluateFolderReorder(fingerRoot: Offset, bypassCooldown: Boolean) {
                                        val activeKey = draggedAppKey ?: return
                                        val currentList = liveApps
                                        if (currentList.size <= 1) return
                                        val nowMs = SystemClock.uptimeMillis()
                                        if (!bypassCooldown && nowMs - lastReorderMs < 85L) return
                                        val vp = liveViewportBounds
                                        if (vp.width <= 1f || vp.height <= 1f) return

                                        val topLeftRoot = fingerRoot - dragGrabOffsetPx
                                        val centerXRoot = topLeftRoot.x + cellWidthPx * 0.5f
                                        val centerYRoot = topLeftRoot.y + cellHeightPx * 0.5f

                                        val localVisualX = centerXRoot - vp.left
                                        val logicalX = if (isRtl) (vp.width - localVisualX) else localVisualX
                                        val logicalY = (centerYRoot - vp.top) + folderScroll.value - topPadPx

                                        val specs = currentList.map { GlassGridSpec(stableId = it.key, colSpan = 1, rowSpan = 1) }
                                        if (specs.none { it.stableId == activeKey }) return

                                        val bestInsert = GlassDesktopGridPacker.findBestInsertionIndex(
                                            specs = specs,
                                            draggedId = activeKey,
                                            dragCenterXPx = logicalX,
                                            dragCenterYPx = logicalY,
                                            cellWidthPx = cellWidthPx,
                                            cellHeightPx = cellHeightPx,
                                            columns = cols,
                                        )
                                        val nextKeys = GlassDesktopGridPacker.reorderIds(specs, activeKey, bestInsert)
                                        if (nextKeys != currentList.map { it.key }) {
                                            lastReorderMs = nowMs
                                            HapticsEngine.swipeTensionTick(context)
                                            liveReorderCb(nextKeys)
                                        }
                                    }

                                    val edgeZonePx = with(density) { 36.dp.toPx() }
                                    val stepScrollPx = with(density) { 7.dp.toPx() }
                                    LaunchedEffect(draggedAppKey != null) {
                                        if (draggedAppKey == null) return@LaunchedEffect
                                        while (isActive && draggedAppKey != null) {
                                            val vp = liveViewportBounds
                                            if (vp.height > edgeZonePx * 2f && folderScroll.maxValue > 0) {
                                                val relY = dragFingerRoot.y - vp.top
                                                val delta = when {
                                                    relY < edgeZonePx && folderScroll.value > 0 -> -stepScrollPx
                                                    relY > (vp.height - edgeZonePx) && folderScroll.value < folderScroll.maxValue -> stepScrollPx
                                                    else -> 0f
                                                }
                                                if (delta != 0f) {
                                                    folderScroll.dispatchRawDelta(delta)
                                                    evaluateFolderReorder(dragFingerRoot, bypassCooldown = false)
                                                }
                                            }
                                            delay(16L)
                                        }
                                    }

                                    val indexByKey = remember(pageApps) {
                                        pageApps.mapIndexed { idx, a -> a.key to idx }.toMap()
                                    }
                                    val appByKey = remember(pageApps) {
                                        pageApps.associateBy { it.key }
                                    }
                                    val renderKeys = remember(pageApps, draggedAppKey) {
                                        val base = pageApps.map { it.key }
                                        val owner = draggedAppKey
                                        if (owner != null && owner !in base) base + owner else base
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .verticalScroll(folderScroll, enabled = draggedAppKey == null)
                                            .height(contentHeightDp),
                                    ) {
                                        renderKeys.forEach { appKey ->
                                            key(appKey) {
                                                val liveIdx = indexByKey[appKey]
                                                var stickyIdx by remember { mutableStateOf(liveIdx ?: 0) }
                                                if (liveIdx != null) stickyIdx = liveIdx
                                                val liveApp = appByKey[appKey]
                                                var stickyApp by remember { mutableStateOf(liveApp) }
                                                if (liveApp != null) stickyApp = liveApp
                                                val app = stickyApp

                                                if (app != null) {
                                                    val isGhostOnly = (liveIdx == null)
                                                    val isDragged = (draggedAppKey == appKey)
                                                    val targetOffset = slotOffsetForIndex(liveIdx ?: stickyIdx)
                                                    val visualAnim = remember { Animatable(targetOffset, Offset.VectorConverter) }
                                                    var layoutAnchor by remember { mutableStateOf(targetOffset.round()) }
                                                    var tileCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

                                                    LaunchedEffect(targetOffset, isDragged) {
                                                        visualAnim.animateTo(
                                                            targetValue = targetOffset,
                                                            animationSpec = waveSpring(dampingRatio = 0.77f, stiffness = 480f),
                                                        )
                                                        currentVisualPosByKey[appKey] = targetOffset
                                                        if (!isDragged) {
                                                            layoutAnchor = targetOffset.round()
                                                        }
                                                    }

                                                    fun startDrag(localPos: Offset) {
                                                        val coords = tileCoords?.takeIf { it.isAttached }
                                                        val visualLocal = currentVisualPosByKey[appKey] ?: targetOffset
                                                        val tileRootTopLeft = Offset(
                                                            x = liveViewportBounds.left + visualLocal.x,
                                                            y = liveViewportBounds.top + visualLocal.y - folderScroll.value,
                                                        )
                                                        val fingerRoot = coords?.localToRoot(localPos) ?: (tileRootTopLeft + localPos)
                                                        dragGrabOffsetPx = fingerRoot - tileRootTopLeft
                                                        dragFingerRoot = fingerRoot
                                                        draggedAppKey = appKey
                                                    }

                                                    fun moveDrag(localPos: Offset) {
                                                        if (draggedAppKey != appKey) return
                                                        val coords = tileCoords?.takeIf { it.isAttached } ?: return
                                                        val fingerRoot = coords.localToRoot(localPos)
                                                        dragFingerRoot = fingerRoot
                                                        evaluateFolderReorder(fingerRoot, bypassCooldown = false)
                                                    }

                                                    fun endDrag(cancelled: Boolean) {
                                                        if (draggedAppKey != appKey) return
                                                        if (!cancelled) {
                                                            evaluateFolderReorder(dragFingerRoot, bypassCooldown = true)
                                                        }
                                                        draggedAppKey = null
                                                    }

                                                    val itemZ = when {
                                                        isDragged -> 2f
                                                        visualAnim.isRunning -> 1f
                                                        else -> 0f
                                                    }

                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier
                                                            .align(AbsoluteAlignment.TopLeft)
                                                            .absoluteOffset { layoutAnchor }
                                                            .size(cellWidth, cellHeight)
                                                            .zIndex(itemZ)
                                                            .onGloballyPositioned { tileCoords = it }
                                                            .pointerInput(appKey) {
                                                                val slop = viewConfiguration.touchSlop
                                                                val badgeCornerZonePx = 34.dp.toPx()
                                                                awaitEachGesture {
                                                                    val down = awaitFirstDown(requireUnconsumed = true)
                                                                    val startPos = down.position

                                                                    if (liveWiggling) {
                                                                        down.consume()
                                                                        var draggingNow = false
                                                                        while (true) {
                                                                            val ev = awaitPointerEvent()
                                                                            val ptr = ev.changes.firstOrNull { it.id == down.id } ?: break
                                                                            if (!ptr.pressed) {
                                                                                ptr.consume()
                                                                                if (draggingNow) {
                                                                                    endDrag(cancelled = false)
                                                                                } else {
                                                                                    val upRoot = tileCoords?.takeIf { it.isAttached }?.localToRoot(ptr.position)
                                                                                    val badgeRect = measuredBadgeBounds[appKey]?.inflate(6.dp.toPx())
                                                                                    val hitBadge = (upRoot != null && badgeRect != null && badgeRect.contains(upRoot)) ||
                                                                                        (ptr.position.x <= badgeCornerZonePx && ptr.position.y <= badgeCornerZonePx)
                                                                                    if (hitBadge && liveRemoveAppCb != null) {
                                                                                        HapticsEngine.stage1Snap(context)
                                                                                        liveRemoveAppCb?.invoke(app)
                                                                                    }
                                                                                }
                                                                                break
                                                                            }
                                                                            if (!draggingNow && (ptr.position - startPos).getDistance() > slop * 0.50f) {
                                                                                draggingNow = true
                                                                                HapticsEngine.stage1Snap(context)
                                                                                startDrag(ptr.position)
                                                                                ptr.consume()
                                                                            } else if (draggingNow) {
                                                                                ptr.consume()
                                                                                moveDrag(ptr.position)
                                                                            } else {
                                                                                ptr.consume()
                                                                            }
                                                                        }
                                                                    } else {
                                                                        down.consume()
                                                                        var movedBeforeHold = false
                                                                        var upBeforeHold = false
                                                                        val timedOut = withTimeoutOrNull(315L) {
                                                                            while (true) {
                                                                                val ev = awaitPointerEvent()
                                                                                val ptr = ev.changes.firstOrNull { it.id == down.id } ?: break
                                                                                if (ptr.isConsumed) {
                                                                                    movedBeforeHold = true
                                                                                    break
                                                                                }
                                                                                if (!ptr.pressed) {
                                                                                    ptr.consume()
                                                                                    upBeforeHold = true
                                                                                    break
                                                                                }
                                                                                if ((ptr.position - startPos).getDistance() > slop) {
                                                                                    movedBeforeHold = true
                                                                                    break
                                                                                }
                                                                            }
                                                                        } == null

                                                                        if (upBeforeHold && !movedBeforeHold && !isGhostOnly) {
                                                                            HapticsEngine.stage1Snap(context)
                                                                            openApp(context, app)
                                                                            onDismiss()
                                                                        } else if (timedOut && !movedBeforeHold && !isGhostOnly) {
                                                                            var startedDrag = false
                                                                            var releasedDuringWindow = false
                                                                            var cancelledByScroll = false
                                                                            var dragStartPos = startPos
                                                                            val stillStationary = withTimeoutOrNull(135L) {
                                                                                while (true) {
                                                                                    val ev = awaitPointerEvent()
                                                                                    val ptr = ev.changes.firstOrNull { it.id == down.id } ?: run {
                                                                                        releasedDuringWindow = true
                                                                                        break
                                                                                    }
                                                                                    if (ptr.isConsumed) {
                                                                                        cancelledByScroll = true
                                                                                        break
                                                                                    }
                                                                                    if (!ptr.pressed) {
                                                                                        ptr.consume()
                                                                                        releasedDuringWindow = true
                                                                                        break
                                                                                    }
                                                                                    if ((ptr.position - startPos).getDistance() > slop * 0.48f) {
                                                                                        startedDrag = true
                                                                                        dragStartPos = ptr.position
                                                                                        ptr.consume()
                                                                                        break
                                                                                    }
                                                                                    ptr.consume()
                                                                                }
                                                                            } == null

                                                                            if (!cancelledByScroll) {
                                                                                if (startedDrag) {
                                                                                    HapticsEngine.stage1Snap(context)
                                                                                    liveEnterWiggle()
                                                                                    startDrag(dragStartPos)
                                                                                    while (true) {
                                                                                        val ev = awaitPointerEvent()
                                                                                        val ptr = ev.changes.firstOrNull { it.id == down.id } ?: break
                                                                                        if (!ptr.pressed) {
                                                                                            ptr.consume()
                                                                                            endDrag(cancelled = false)
                                                                                            break
                                                                                        }
                                                                                        ptr.consume()
                                                                                        moveDrag(ptr.position)
                                                                                    }
                                                                                } else if (releasedDuringWindow || stillStationary) {
                                                                                    HapticsEngine.stage1Snap(context)
                                                                                    val b = measuredIconBounds[appKey] ?: Rect.Zero
                                                                                    if (liveLongPressCb != null) {
                                                                                        liveLongPressCb?.invoke(app, b)
                                                                                    } else {
                                                                                        callbacks.onLongPress(app, b)
                                                                                    }
                                                                                }
                                                                            }
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                            .graphicsLayer {
                                                                val cur = visualAnim.value
                                                                currentVisualPosByKey[appKey] = cur
                                                                translationX = cur.x - layoutAnchor.x
                                                                translationY = cur.y - layoutAnchor.y
                                                                alpha = when {
                                                                    isGhostOnly -> 0f
                                                                    isDragged -> 0.24f
                                                                    else -> 1f
                                                                }
                                                            },
                                                    ) {
                                                        if (isDragged && !isGhostOnly) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(iconSizeDp + 10.dp)
                                                                    .clip(RoundedCornerShape(16.dp))
                                                                    .background(accent.copy(alpha = 0.16f))
                                                                    .border(1.2.dp, accent.copy(alpha = 0.72f), RoundedCornerShape(16.dp)),
                                                            )
                                                        }
                                                        val folderItemCallbacks = remember(wiggling, isDragged, callbacks.allowUninstall, appKey, onRemoveAppFromFolder != null) {
                                                            IconCallbacks(
                                                                wiggling = wiggling && !isDragged,
                                                                allowUninstall = callbacks.allowUninstall,
                                                                onLongPress = { a, b ->
                                                                    if (onLongPressAppInFolder != null) onLongPressAppInFolder(a, b) else callbacks.onLongPress(a, b)
                                                                },
                                                                onRemove = { a ->
                                                                    onRemoveAppFromFolder?.invoke(a)
                                                                },
                                                                removeRemovesFromScreen = onRemoveAppFromFolder != null,
                                                            )
                                                        }
                                                        GlassIcon(
                                                            app = app,
                                                            callbacks = folderItemCallbacks,
                                                            iconSize = iconSizeDp,
                                                            maxLabelWidth = maxLabelWidthDp,
                                                            labelColor = primaryText,
                                                            gridManagedGestures = true,
                                                            onBoundsMeasured = { rect -> measuredIconBounds[appKey] = rect },
                                                            onRemoveBadgeBoundsMeasured = { rect -> measuredBadgeBounds[appKey] = rect },
                                                            onOpened = onDismiss,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    val activeDragApp = draggedAppKey?.let { key -> appByKey[key] }
                                    if (activeDragApp != null && viewportBoundsInRoot.width > 1f) {
                                        val ghostLocalTopLeft = dragFingerRoot - viewportBoundsInRoot.topLeft - dragGrabOffsetPx
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .align(AbsoluteAlignment.TopLeft)
                                                .absoluteOffset { IntOffset(ghostLocalTopLeft.x.roundToInt(), ghostLocalTopLeft.y.roundToInt()) }
                                                .size(cellWidth, cellHeight)
                                                .zIndex(25f)
                                                .graphicsLayer {
                                                    scaleX = 1.10f
                                                    scaleY = 1.10f
                                                    alpha = 0.96f
                                                },
                                        ) {
                                            GlassIcon(
                                                app = activeDragApp,
                                                callbacks = callbacks.copyForLibrary(),
                                                iconSize = iconSizeDp,
                                                maxLabelWidth = maxLabelWidthDp,
                                                labelColor = primaryText,
                                                gridManagedGestures = true,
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

/**
 * Unified Volna Specular Glass Multi-App Picker & Folder Editor Dialog (`+ Ярлык`, `+ Папка`, `Изменить папку`):
 * - Uses full-width floating lens (`usePlatformDefaultWidth = false`) so footer buttons NEVER squash or wrap vertically!
 * - Floats already-selected apps to the top and offers 1-tap `[Все | Выбрано]` filter pills.
 * - Replaces raw Material wireframe `OutlinedTextField` & `Checkbox` with `VolnaGlassTextField` and `VolnaSelectBadge`.
 */
@Composable
fun GlassWorkspaceAppPickerDialog(
    title: String,
    allApps: List<AppEntry>,
    customNames: Map<String, String>,
    initialSelectedKeys: List<String> = emptyList(),
    folderMode: Boolean = false,
    initialFolderTitle: String = "",
    accent: Color,
    onDismiss: () -> Unit,
    onConfirm: (folderTitle: String, selectedAppKeys: List<String>) -> Unit,
    onDeleteFolder: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val primaryText = adaptivePrimaryTextColor()
    val iconPx = with(density) { 36.dp.roundToPx() }

    var folderName by remember(initialFolderTitle) { mutableStateOf(initialFolderTitle) }
    var searchQuery by remember { mutableStateOf("") }
    var showSelectedOnly by remember { mutableStateOf(false) }
    val initialSet = remember(initialSelectedKeys) { initialSelectedKeys.toSet() }
    val selectedKeys = remember(initialSelectedKeys) {
        mutableStateListOf<String>().apply { addAll(initialSelectedKeys.distinct()) }
    }

    val baseOrderedApps = remember(allApps, customNames, initialSet) {
        val selectedFirst = allApps
            .filter { it.key in initialSet }
            .sortedBy { initialSelectedKeys.indexOf(it.key) }
        val remaining = allApps
            .filter { it.key !in initialSet }
            .sortedBy { (customNames[it.packageName] ?: it.label).lowercase() }
        selectedFirst + remaining
    }

    val filteredApps = remember(baseOrderedApps, customNames, searchQuery, showSelectedOnly, selectedKeys.size) {
        val pool = if (showSelectedOnly) {
            val currentSet = selectedKeys.toSet()
            baseOrderedApps.filter { it.key in currentSet }
        } else {
            baseOrderedApps
        }
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            pool
        } else {
            pool.mapNotNull { app ->
                val score = RuEnSearchMatcher.scoreCandidate(
                    query = q,
                    originalLabel = app.label,
                    customLabel = customNames[app.packageName],
                    packageName = app.packageName,
                )?.first
                if (score != null && score >= 0) app to score else null
            }.sortedByDescending { it.second }.map { it.first }
        }
    }

    VolnaGlassDialog(
        onDismissRequest = onDismiss,
        accent = accent,
        maxWidth = 460.dp,
        maxHeight = 640.dp,
    ) {
        VolnaDialogHeader(
            title = title,
            accent = accent,
            badgeText = stringResource(R.string.app_picker_selected_fmt, selectedKeys.size),
            onClose = onDismiss,
        )

        if (folderMode) {
            VolnaGlassTextField(
                value = folderName,
                onValueChange = { folderName = it },
                label = stringResource(R.string.glass_folder_title_label),
                placeholder = stringResource(R.string.folder_name_hint),
                accent = accent,
                isSearch = false,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        VolnaGlassTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = stringResource(R.string.app_picker_search_hint),
            accent = accent,
            isSearch = true,
            modifier = Modifier.fillMaxWidth(),
        )

        if (selectedKeys.isNotEmpty() || showSelectedOnly) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                listOf(
                    false to "${stringResource(R.string.profile_all)} (${allApps.size})",
                    true to stringResource(R.string.app_picker_selected_fmt, selectedKeys.size),
                ).forEach { (onlySel, chipText) ->
                    val active = showSelectedOnly == onlySel
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (active) accent.copy(alpha = 0.20f) else primaryText.copy(alpha = 0.06f))
                            .border(
                                width = 0.8.dp,
                                color = if (active) accent.copy(alpha = 0.52f) else primaryText.copy(alpha = 0.11f),
                                shape = RoundedCornerShape(50),
                            )
                            .clickable {
                                HapticsEngine.stage1Snap(context)
                                showSelectedOnly = onlySel
                            }
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = chipText,
                            color = if (active) accent else primaryText,
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }

        if (filteredApps.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
            ) {
                Text(
                    text = stringResource(R.string.app_picker_no_results),
                    color = MutedFrostText,
                    fontSize = 14.sp,
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                items(filteredApps, key = { it.key }) { app ->
                    val checked = app.key in selectedKeys
                    val label = customNames[app.packageName]?.takeIf { it.isNotBlank() } ?: app.label
                    val bmp = rememberAppIcon(app, iconPx)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (checked) accent.copy(alpha = 0.14f) else primaryText.copy(alpha = 0.03f))
                            .then(
                                if (checked) Modifier.border(0.75.dp, accent.copy(alpha = 0.34f), RoundedCornerShape(14.dp))
                                else Modifier,
                            )
                            .clickable {
                                HapticsEngine.stage1Snap(context)
                                if (checked) selectedKeys.remove(app.key) else selectedKeys.add(app.key)
                            }
                            .padding(horizontal = 11.dp, vertical = 8.dp),
                    ) {
                        VolnaSelectBadge(selected = checked, accent = accent)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .adaptiveIconJewelFrame(RoundedCornerShape(10.dp), accent),
                        ) {
                            bmp?.let {
                                Image(
                                    bitmap = it,
                                    contentDescription = null,
                                    modifier = Modifier.matchParentSize(),
                                )
                            }
                        }
                        Text(
                            text = label,
                            color = primaryText,
                            fontSize = 14.5.sp,
                            fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // Clean Footer: optional full-width destructive pill ABOVE a spacious 2-button [Отмена | Сохранить] row!
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (onDeleteFolder != null) {
                VolnaDialogSecondaryButton(
                    text = stringResource(R.string.glass_delete_folder),
                    isDestructive = true,
                    onClick = onDeleteFolder,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                VolnaDialogSecondaryButton(
                    text = stringResource(R.string.cancel),
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                VolnaDialogPrimaryButton(
                    text = stringResource(R.string.save),
                    accent = accent,
                    onClick = {
                        val cleanTitle = folderName.trim().ifEmpty { context.getString(R.string.ctx_tile_folder) }
                        onConfirm(cleanTitle, selectedKeys.toList())
                    },
                    modifier = Modifier.weight(1.25f),
                )
            }
        }
    }
}
