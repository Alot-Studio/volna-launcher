package studio.alot.volna.launcher.home.glass

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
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
import studio.alot.volna.launcher.theme.adaptiveIconJewelFrame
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

    val safeIdx = selectedIdx.coerceIn(0, buckets.lastIndex)
    val activeBucket = buckets[safeIdx]

    val maxArchPx = with(density) { 26.dp.toPx() }
    val sigmaPx = with(density) { 46.dp.toPx() }

    var railRootLeftPx by remember { mutableFloatStateOf(0f) }
    var railWidthPx by remember { mutableFloatStateOf(1f) }
    val letterLocalCentersX = remember(buckets.size) { FloatArray(buckets.size) { Float.NaN } }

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

    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(veilBrush)
            .pointerInput(Unit) { detectTapGestures { onDismiss() } }
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 14.dp)
            .testTag("glass-az-overlay"),
    ) {
        var localScrubbing by remember { mutableStateOf(false) }
        var localScrubX by remember { mutableFloatStateOf(-1f) }
        var lastKnownWaveX by remember { mutableFloatStateOf(-1f) }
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
            animationSpec = waveSpring(dampingRatio = 0.76f, stiffness = 480f),
            label = "glassWaveProgress",
        )
        val waveTrackReserveHeightDp by animateDpAsState(
            targetValue = if (activeWaveScrubbing) 84.dp else 62.dp,
            animationSpec = waveSpring(dampingRatio = 0.78f, stiffness = 460f),
            label = "glassWaveTrackReserve",
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth(),
        ) {
            // 1. Floating Specular Lens Letter App Grid Card
            val cardShape = RoundedCornerShape(28.dp)
            val glassCardRimBrush = remember(isDark, accent) {
                Brush.verticalGradient(
                    listOf(
                        accent.copy(alpha = 0.66f),
                        Color.White.copy(alpha = if (isDark) 0.28f else 0.84f),
                        accent.copy(alpha = 0.36f),
                    ),
                )
            }
            val azScope = rememberCoroutineScope()
            val isRtlAz = LocalLayoutDirection.current == LayoutDirection.Rtl
            val horizPullAnim = remember { Animatable(0f) }
            val commitHorizPx = with(density) { 50.dp.toPx() }
            val minFlickHorizPx = with(density) { 20.dp.toPx() }
            val flickVelHorizPx = with(density) { 580.dp.toPx() }
            val liveSafeIdx by rememberUpdatedState(safeIdx)
            val liveOnSelectIdx by rememberUpdatedState(onSelectIdx)
            val liveWaveScrubbing by rememberUpdatedState(activeWaveScrubbing)
            var lastKnownIdx by remember { mutableIntStateOf(safeIdx) }
            var azSlideDir by remember { mutableIntStateOf(1) }
            if (safeIdx != lastKnownIdx) {
                azSlideDir = if (safeIdx > lastKnownIdx) 1 else -1
                lastKnownIdx = safeIdx
            }
            var horizArmedDir by remember { mutableIntStateOf(0) } // +1 = next letter, -1 = prev letter

            Box(
                modifier = Modifier
                    .graphicsLayer {
                        val sc = 1f - 0.022f * glassWaveProgress
                        scaleX = sc
                        scaleY = sc
                    }
                    .fillMaxWidth()
                    .specularGlass(
                        shape = cardShape,
                        accentTint = accent,
                        fillAlpha = if (isDark) 0.94f else 0.96f,
                        cornerRadiusDp = 28.dp,
                        borderWidth = 0.dp,
                    )
                    .drawWithContent {
                        drawContent()
                        val sw = 1.45.dp.toPx()
                        val half = sw * 0.5f
                        val cr = (28.dp.toPx() - half).coerceAtLeast(2f)
                        if (size.width > sw * 2f && size.height > sw * 2f) {
                            drawRoundRect(
                                brush = glassCardRimBrush,
                                topLeft = Offset(half, half),
                                size = Size(size.width - sw, size.height - sw),
                                cornerRadius = CornerRadius(cr, cr),
                                style = Stroke(width = sw),
                            )
                        }
                    }
                    .animateContentSize(animationSpec = waveSpring(dampingRatio = 0.82f, stiffness = 520f))
                    .pointerInput(buckets.size, isRtlAz) {
                        if (buckets.size <= 1) return@pointerInput
                        val slop = viewConfiguration.touchSlop
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            if (liveWaveScrubbing) return@awaitEachGesture
                            val startPos = down.position
                            var lastX = startPos.x
                            var lockedHoriz = false
                            var rejectedVert = false
                            var rawDragX = 0f
                            val velocityTracker = VelocityTracker()
                            velocityTracker.addPosition(down.uptimeMillis, down.position)

                            while (true) {
                                val ev = awaitPointerEvent(PointerEventPass.Initial)
                                val ptr = ev.changes.firstOrNull { it.id == down.id } ?: break
                                if (!ptr.pressed) {
                                    if (lockedHoriz) {
                                        ptr.consume()
                                        val velX = velocityTracker.calculateVelocity().x
                                        val curIdx = liveSafeIdx
                                        val targetIdx = resolveAdjacentHorizontalBucket(
                                            currentIndex = curIdx,
                                            bucketCount = buckets.size,
                                            dragXPx = rawDragX,
                                            velocityXPx = velX,
                                            commitDistancePx = commitHorizPx,
                                            flickVelocityPx = flickVelHorizPx,
                                            minFlickPullPx = minFlickHorizPx,
                                            isRtl = isRtlAz,
                                        )
                                        horizArmedDir = 0
                                        azScope.launch { horizPullAnim.animateTo(0f, waveSpring(0.84f, 520f)) }
                                        if (targetIdx != curIdx) {
                                            azSlideDir = if (targetIdx > curIdx) 1 else -1
                                            HapticsEngine.alphabetTick(context, targetIdx)
                                            liveOnSelectIdx(targetIdx)
                                        }
                                    }
                                    break
                                }
                                if (rejectedVert || liveWaveScrubbing) break
                                velocityTracker.addPosition(ptr.uptimeMillis, ptr.position)
                                val totalDx = ptr.position.x - startPos.x
                                val totalDy = ptr.position.y - startPos.y
                                if (!lockedHoriz) {
                                    if (abs(totalDy) > slop && abs(totalDy) >= abs(totalDx)) {
                                        rejectedVert = true
                                        break
                                    }
                                    if (abs(totalDx) > slop && abs(totalDx) > abs(totalDy) * 1.18f) {
                                        lockedHoriz = true
                                        lastX = ptr.position.x
                                        rawDragX = 0f
                                        horizArmedDir = 0
                                    }
                                }
                                if (lockedHoriz) {
                                    ptr.consume()
                                    val dx = ptr.position.x - lastX
                                    lastX = ptr.position.x
                                    val curIdx = liveSafeIdx
                                    val dirNext = if (isRtlAz) dx > 0f else dx < 0f
                                    val atBoundary = (dirNext && curIdx >= buckets.lastIndex) || (!dirNext && curIdx <= 0)
                                    rawDragX += if (atBoundary) dx * 0.25f else dx
                                    val dirDrag = if (isRtlAz) -rawDragX else rawDragX
                                    val newArmed = when {
                                        dirDrag <= -commitHorizPx && curIdx < buckets.lastIndex -> 1
                                        dirDrag >= commitHorizPx && curIdx > 0 -> -1
                                        else -> 0
                                    }
                                    if (newArmed != horizArmedDir) {
                                        if (newArmed != 0) HapticsEngine.swipeTensionTick(context)
                                        horizArmedDir = newArmed
                                    }
                                    azScope.launch {
                                        horizPullAnim.snapTo(
                                            (rawDragX * 0.36f).coerceIn(-commitHorizPx * 0.9f, commitHorizPx * 0.9f),
                                        )
                                    }
                                }
                            }
                            if (lockedHoriz && horizPullAnim.value != 0f) {
                                horizArmedDir = 0
                                azScope.launch { horizPullAnim.animateTo(0f, waveSpring(0.84f, 520f)) }
                            }
                        }
                    }
                    .pointerInput(Unit) { detectTapGestures { } }
                    .padding(horizontal = 14.dp, vertical = 14.dp),
            ) {
                AnimatedContent(
                    targetState = safeIdx,
                    transitionSpec = {
                        val forward = targetState >= initialState
                        val sign = if (isRtlAz) -1 else 1
                        val enterOffset = { fullW: Int ->
                            ((fullW * 0.38f).toInt()) * (if (forward) 1 else -1) * sign
                        }
                        val exitOffset = { fullW: Int ->
                            -((fullW * 0.38f).toInt()) * (if (forward) 1 else -1) * sign
                        }
                        (
                            slideInHorizontally(
                                animationSpec = waveSpring(dampingRatio = 0.86f, stiffness = 460f),
                                initialOffsetX = enterOffset,
                            ) + fadeIn(tween(165)) + scaleIn(waveSpring(), initialScale = 0.96f)
                        ).togetherWith(
                            slideOutHorizontally(
                                animationSpec = waveSpring(dampingRatio = 0.90f, stiffness = 500f),
                                targetOffsetX = exitOffset,
                            ) + fadeOut(tween(120)) + scaleOut(waveSpring(), targetScale = 0.96f),
                        ).using(
                            SizeTransform(clip = true) { _, _ ->
                                waveSpring(dampingRatio = 0.86f, stiffness = 460f)
                            },
                        )
                    },
                    label = "glassAzHorizontalPage",
                ) { pageIdx ->
                    val bucketForPage = buckets[pageIdx.coerceIn(0, buckets.lastIndex)]
                    val prevB = buckets.getOrNull(pageIdx - 1)
                    val nextB = buckets.getOrNull(pageIdx + 1)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { translationX = horizPullAnim.value },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        ) {
                            if (prevB != null) {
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
                            if (nextB != null) {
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
                                text = stringResource(R.string.glass_az_swipe_hint),
                                color = MutedFrostText,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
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

                        LazyVerticalGrid(
                            columns = GridCells.Fixed(4),
                            contentPadding = PaddingValues(vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 148.dp, max = 342.dp),
                        ) {
                            items(bucketForPage.apps, key = { it.first.key }) { (app, _) ->
                                val isHovered = hoveredAppKey == app.key
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (isHovered) accent.copy(alpha = 0.24f) else Color.Transparent)
                                        .then(
                                            if (isHovered) Modifier.border(1.2.dp, accent, RoundedCornerShape(16.dp))
                                            else Modifier,
                                        )
                                        .graphicsLayer {
                                            val s = if (isHovered) 1.10f else 1f
                                            scaleX = s
                                            scaleY = s
                                        }
                                        .padding(vertical = 4.dp)
                                        .onGloballyPositioned { coords ->
                                            onAppBoundsMeasured(app.key, coords.boundsInRoot())
                                        },
                                ) {
                                    GlassIcon(
                                        app = app,
                                        callbacks = callbacks.copyForLibrary(),
                                        iconSize = 46.dp,
                                        maxLabelWidth = 68.dp,
                                        labelColor = primaryText,
                                        onOpened = onDismiss,
                                    )
                                }
                            }
                        }
                    }
                }

                // Live Side Peek Capsule during horizontal drag across the open letter folder!
                val pullVal = horizPullAnim.value
                val dirPull = if (isRtlAz) -pullVal else pullVal
                val prevNeighbor = buckets.getOrNull(safeIdx - 1)
                val nextNeighbor = buckets.getOrNull(safeIdx + 1)
                if (dirPull < -6f && nextNeighbor != null) {
                    val prog = ((-dirPull) / (commitHorizPx * 0.36f)).coerceIn(0f, 1f)
                    val armed = horizArmedDir == 1
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .graphicsLayer {
                                alpha = prog
                                val s = 0.88f + 0.12f * prog
                                scaleX = s
                                scaleY = s
                            }
                            .clip(RoundedCornerShape(50))
                            .background(if (armed) accent else ObsidianSurface.copy(alpha = 0.90f))
                            .border(0.8.dp, accent.copy(alpha = if (armed) 0.92f else 0.42f), RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 4.5.dp),
                    ) {
                        Text(
                            text = "${nextNeighbor.letter} · ${nextNeighbor.apps.size} →",
                            color = if (armed) Color.White else accent,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                } else if (dirPull > 6f && prevNeighbor != null) {
                    val prog = (dirPull / (commitHorizPx * 0.36f)).coerceIn(0f, 1f)
                    val armed = horizArmedDir == -1
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .graphicsLayer {
                                alpha = prog
                                val s = 0.88f + 0.12f * prog
                                scaleX = s
                                scaleY = s
                            }
                            .clip(RoundedCornerShape(50))
                            .background(if (armed) accent else ObsidianSurface.copy(alpha = 0.90f))
                            .border(0.8.dp, accent.copy(alpha = if (armed) 0.92f else 0.42f), RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 4.5.dp),
                    ) {
                        Text(
                            text = "← ${prevNeighbor.letter} · ${prevNeighbor.apps.size}",
                            color = if (armed) Color.White else accent,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            // 2. Full-Width 120Hz Horizontal Gaussian Alphabet Wave Bar (Animated crest clearance above glass capsule!)
            Box(
                contentAlignment = Alignment.BottomCenter,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(waveTrackReserveHeightDp),
            ) {
                // Clipped Frosted Glass Track Background ONLY (does not clip the floating letters!)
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

                // Unclipped Foreground Letter Wave Row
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
                        .pointerInput(buckets) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                down.consume()
                                localScrubbing = true
                                fun updateFromX(x: Float) {
                                    localScrubX = x
                                    val ratio = (x / railWidthPx).coerceIn(0f, 0.9999f)
                                    val idx = (ratio * buckets.size).toInt().coerceIn(0, buckets.lastIndex)
                                    if (idx != safeIdx) {
                                        onSelectIdx(idx)
                                        HapticsEngine.alphabetTick(context, idx)
                                    }
                                }
                                updateFromX(down.position.x)
                                while (true) {
                                    val ev = awaitPointerEvent()
                                    val ptr = ev.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!ptr.pressed) {
                                        ptr.consume()
                                        break
                                    }
                                    ptr.consume()
                                    updateFromX(ptr.position.x)
                                }
                                localScrubbing = false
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

            // Reserve Dock height spacer so the horizontal alphabet wave sits right in the thumb command bar zone!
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
            .pointerInput(Unit) { detectTapGestures { onDismiss() } }
            .padding(start = 16.dp, end = 16.dp, top = safeTopPad, bottom = safeBotPad),
    ) {
        val gridMaxH = (maxHeight - 92.dp).coerceIn(120.dp, 440.dp)
        val fldScope = rememberCoroutineScope()
        val fldHorizPull = remember { Animatable(0f) }
        val fldCommitPx = with(density) { 54.dp.toPx() }
        val fldMinFlickPx = with(density) { 22.dp.toPx() }
        val fldFlickVelPx = with(density) { 600.dp.toPx() }
        val liveFldIdx by rememberUpdatedState(folderIndex)
        val liveFldTotal by rememberUpdatedState(totalFolderCount)
        val liveFldWiggling by rememberUpdatedState(wiggling)
        val liveSwitchFld by rememberUpdatedState(onSwitchFolderByIndex)
        var fldArmedDir by remember { mutableIntStateOf(0) }

        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .graphicsLayer { translationX = fldHorizPull.value }
                .specularGlass(
                    shape = cardShape,
                    accentTint = accent,
                    fillAlpha = if (isDark) 0.94f else 0.97f,
                    cornerRadiusDp = 28.dp,
                )
                .border(width = 1.15.dp, brush = rimBrush, shape = cardShape)
                .pointerInput(totalFolderCount, isRtl) {
                    if (totalFolderCount <= 1 || onSwitchFolderByIndex == null) return@pointerInput
                    val slop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        if (liveFldWiggling) return@awaitEachGesture
                        val downMs = SystemClock.uptimeMillis()
                        val startPos = down.position
                        var lastX = startPos.x
                        var lockedHoriz = false
                        var rejected = false
                        var rawDragX = 0f
                        val velocityTracker = VelocityTracker()
                        velocityTracker.addPosition(down.uptimeMillis, down.position)

                        while (true) {
                            val ev = awaitPointerEvent(PointerEventPass.Initial)
                            val ptr = ev.changes.firstOrNull { it.id == down.id } ?: break
                            if (!ptr.pressed) {
                                if (lockedHoriz) {
                                    ptr.consume()
                                    val velX = velocityTracker.calculateVelocity().x
                                    val curIdx = liveFldIdx
                                    val targetIdx = resolveAdjacentHorizontalBucket(
                                        currentIndex = curIdx,
                                        bucketCount = liveFldTotal,
                                        dragXPx = rawDragX,
                                        velocityXPx = velX,
                                        commitDistancePx = fldCommitPx,
                                        flickVelocityPx = fldFlickVelPx,
                                        minFlickPullPx = fldMinFlickPx,
                                        isRtl = isRtl,
                                    )
                                    fldArmedDir = 0
                                    fldScope.launch { fldHorizPull.animateTo(0f, waveSpring(0.84f, 520f)) }
                                    if (targetIdx != curIdx) {
                                        HapticsEngine.alphabetTick(context, targetIdx)
                                        liveSwitchFld?.invoke(targetIdx)
                                    }
                                }
                                break
                            }
                            if (rejected || liveFldWiggling) break
                            velocityTracker.addPosition(ptr.uptimeMillis, ptr.position)
                            val totalDx = ptr.position.x - startPos.x
                            val totalDy = ptr.position.y - startPos.y
                            if (!lockedHoriz) {
                                // Only lock horizontal folder swipe if finger moved horizontally BEFORE the 315ms icon hold!
                                if (SystemClock.uptimeMillis() - downMs > 280L) {
                                    rejected = true
                                    break
                                }
                                if (abs(totalDy) > slop && abs(totalDy) >= abs(totalDx)) {
                                    rejected = true
                                    break
                                }
                                if (abs(totalDx) > slop && abs(totalDx) > abs(totalDy) * 1.25f) {
                                    lockedHoriz = true
                                    lastX = ptr.position.x
                                    rawDragX = 0f
                                    fldArmedDir = 0
                                }
                            }
                            if (lockedHoriz) {
                                ptr.consume()
                                val dx = ptr.position.x - lastX
                                lastX = ptr.position.x
                                val curIdx = liveFldIdx
                                val tot = liveFldTotal
                                val dirNext = if (isRtl) dx > 0f else dx < 0f
                                val atEdge = (dirNext && curIdx >= tot - 1) || (!dirNext && curIdx <= 0)
                                rawDragX += if (atEdge) dx * 0.22f else dx
                                val dirDrag = if (isRtl) -rawDragX else rawDragX
                                val nextArm = when {
                                    dirDrag <= -fldCommitPx && curIdx < tot - 1 -> 1
                                    dirDrag >= fldCommitPx && curIdx > 0 -> -1
                                    else -> 0
                                }
                                if (nextArm != fldArmedDir) {
                                    if (nextArm != 0) HapticsEngine.swipeTensionTick(context)
                                    fldArmedDir = nextArm
                                }
                                fldScope.launch {
                                    fldHorizPull.snapTo(
                                        (rawDragX * 0.34f).coerceIn(-fldCommitPx * 0.85f, fldCommitPx * 0.85f),
                                    )
                                }
                            }
                        }
                        if (lockedHoriz && fldHorizPull.value != 0f) {
                            fldArmedDir = 0
                            fldScope.launch { fldHorizPull.animateTo(0f, waveSpring(0.84f, 520f)) }
                        }
                    }
                }
                .pointerInput(Unit) { detectTapGestures { } }
                .padding(horizontal = 16.dp, vertical = 18.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
            ) {
                if (prevFolderTitle != null && onSwitchFolderByIndex != null && !wiggling) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(primaryText.copy(alpha = 0.06f))
                            .clickable {
                                val t = (folderIndex - 1).coerceAtLeast(0)
                                HapticsEngine.alphabetTick(context, t)
                                onSwitchFolderByIndex(t)
                            },
                    ) {
                        Text("‹", color = if (fldArmedDir == -1) accent else MutedFrostText, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                }
                AnimatedContent(
                    targetState = title,
                    transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(110)) },
                    label = "glassFolderTitleAnim",
                    modifier = Modifier.weight(1f),
                ) { currentTitle ->
                    Text(
                        text = currentTitle,
                        color = primaryText,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (nextFolderTitle != null && onSwitchFolderByIndex != null && !wiggling) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(primaryText.copy(alpha = 0.06f))
                            .clickable {
                                val t = (folderIndex + 1).coerceAtMost(totalFolderCount - 1)
                                HapticsEngine.alphabetTick(context, t)
                                onSwitchFolderByIndex(t)
                            },
                    ) {
                        Text("›", color = if (fldArmedDir == 1) accent else MutedFrostText, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Text(
                    text = "${apps.size}",
                    color = MutedFrostText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(primaryText.copy(alpha = 0.08f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
                if (onEditFolder != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(primaryText.copy(alpha = 0.08f))
                            .border(0.75.dp, primaryText.copy(alpha = 0.16f), RoundedCornerShape(50))
                            .clickable {
                                HapticsEngine.stage1Snap(context)
                                onEditFolder()
                            }
                            .padding(horizontal = 11.dp, vertical = 6.dp),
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
                if (wiggling) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(accent.copy(alpha = 0.22f))
                            .border(0.95.dp, accent.copy(alpha = 0.58f), RoundedCornerShape(50))
                            .clickable {
                                HapticsEngine.stage1Snap(context)
                                onExitWiggle()
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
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
                if (onRemoveFolder != null) {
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

            // 120Hz Interactive Reorderable 4-Column Folder Grid with directional horizontal folder transition!
            Box(modifier = Modifier.fillMaxWidth()) {
            AnimatedContent(
                targetState = folderIndex,
                transitionSpec = {
                    val forward = targetState >= initialState
                    val sign = if (isRtl) -1 else 1
                    val enterOff = { fullW: Int -> ((fullW * 0.36f).toInt()) * (if (forward) 1 else -1) * sign }
                    val exitOff = { fullW: Int -> -((fullW * 0.36f).toInt()) * (if (forward) 1 else -1) * sign }
                    (
                        slideInHorizontally(waveSpring(0.86f, 460f), initialOffsetX = enterOff) +
                            fadeIn(tween(160)) + scaleIn(waveSpring(), initialScale = 0.96f)
                    ).togetherWith(
                        slideOutHorizontally(waveSpring(0.90f, 500f), targetOffsetX = exitOff) +
                            fadeOut(tween(115)) + scaleOut(waveSpring(), targetScale = 0.96f),
                    ).using(
                        SizeTransform(clip = true) { _, _ -> waveSpring(0.86f, 460f) },
                    )
                },
                label = "glassFolderBodyHorizAnim",
            ) { _ ->
            val cols = 4
            val cellHeight = 84.dp
            val topPadDp = 6.dp
            val totalRows = ((apps.size + cols - 1) / cols).coerceAtLeast(1)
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

                val liveApps by rememberUpdatedState(apps)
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

                // Smooth edge auto-scroll when dragging near top or bottom of a tall multi-row folder!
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

                val indexByKey = remember(apps) {
                    apps.mapIndexed { idx, a -> a.key to idx }.toMap()
                }
                val appByKey = remember(apps) {
                    apps.associateBy { it.key }
                }
                val renderKeys = remember(apps, draggedAppKey) {
                    val base = apps.map { it.key }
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
                                            val holdMs = 420L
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

                // Floating 1.10x Drag Ghost following finger 1:1 inside the open folder!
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

            val fPull = fldHorizPull.value
            val dirFPull = if (isRtl) -fPull else fPull
            if (dirFPull < -6f && nextFolderTitle != null) {
                val prog = ((-dirFPull) / (fldCommitPx * 0.34f)).coerceIn(0f, 1f)
                val armed = fldArmedDir == 1
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .graphicsLayer {
                            alpha = prog
                            val s = 0.88f + 0.12f * prog
                            scaleX = s
                            scaleY = s
                        }
                        .clip(RoundedCornerShape(50))
                        .background(if (armed) accent else ObsidianSurface.copy(alpha = 0.90f))
                        .border(0.8.dp, accent.copy(alpha = if (armed) 0.92f else 0.42f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 4.5.dp),
                ) {
                    Text(
                        text = "$nextFolderTitle →",
                        color = if (armed) Color.White else accent,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            } else if (dirFPull > 6f && prevFolderTitle != null) {
                val prog = (dirFPull / (fldCommitPx * 0.34f)).coerceIn(0f, 1f)
                val armed = fldArmedDir == -1
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .graphicsLayer {
                            alpha = prog
                            val s = 0.88f + 0.12f * prog
                            scaleX = s
                            scaleY = s
                        }
                        .clip(RoundedCornerShape(50))
                        .background(if (armed) accent else ObsidianSurface.copy(alpha = 0.90f))
                        .border(0.8.dp, accent.copy(alpha = if (armed) 0.92f else 0.42f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 4.5.dp),
                ) {
                    Text(
                        text = "← $prevFolderTitle",
                        color = if (armed) Color.White else accent,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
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
