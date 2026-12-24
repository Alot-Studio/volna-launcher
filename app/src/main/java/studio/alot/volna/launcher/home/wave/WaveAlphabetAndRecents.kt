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
    var transitionDirection by remember { mutableIntStateOf(1) }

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

    val maxArchPx = with(density) { 46.dp.toPx() }
    val sigmaPx = with(density) { 54.dp.toPx() }
    val archDirection = if (leftHanded) 1f else -1f
    val railAlignment = if (leftHanded) Alignment.CenterStart else Alignment.CenterEnd

    val isDark = LocalIsDarkTheme.current
    val alphabetSyncSpring = waveSpring<Float>(dampingRatio = 1.0f, stiffness = 500f)

    // Layer 1 (zIndex = 1f): Frosted-Glass Veil over blurred background when letter popup is open.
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
                        Color(0xFF060A14).copy(alpha = 0.52f),
                        accent.copy(alpha = 0.11f),
                        Color(0xFF060A14).copy(alpha = 0.58f),
                    ),
                )
            } else {
                Brush.verticalGradient(
                    listOf(
                        Color(0xFFEEF3FA).copy(alpha = 0.56f),
                        accent.copy(alpha = 0.10f),
                        Color(0xFFE4ECF7).copy(alpha = 0.62f),
                    ),
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(veilBrush)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        var released = false
                        while (!released) {
                            val event = awaitPointerEvent()
                            event.changes.forEach { it.consume() }
                            if (event.changes.none { it.pressed }) released = true
                        }
                        selectedBucketIndex = null
                        isScrubbing = false
                    }
                }
                .testTag("alphabet-outside-scrim"),
        )
    }

    val animatedPopupClearanceDp by animateDpAsState(
        targetValue = ((if (isScrubbing) 76 else 56) + edgeInsetDp).dp,
        animationSpec = waveSpring(dampingRatio = 0.78f, stiffness = 460f),
        label = "alphabetPopupClearance",
    )
    val waveScrubProgress by animateFloatAsState(
        targetValue = if (isScrubbing) 1f else 0f,
        animationSpec = waveSpring(dampingRatio = 0.76f, stiffness = 480f),
        label = "alphabetWaveScrubProgress",
    )

    // Layer 2 (zIndex = 2f): Elevated Specular Lens Popup Card with Overscroll Letter-to-Letter Continuity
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
        val activeIdx = (selectedBucketIndex ?: retainedIndexForExit).coerceIn(0, buckets.lastIndex)
        val bucket = buckets.getOrNull(activeIdx) ?: retainedBucketForExit ?: return@AnimatedVisibility

        val overscrollPx = remember { Animatable(0f) }
        var scrolledInTouchPx by remember { mutableFloatStateOf(0f) }
        var armedDir by remember { mutableIntStateOf(0) } // +1 = next letter, -1 = prev letter
        var tensionTicked by remember { mutableStateOf(false) }

        LaunchedEffect(activeIdx) {
            scrolledInTouchPx = 0f
            armedDir = 0
            tensionTicked = false
            overscrollPx.snapTo(0f)
        }

        val baseThresholdPx = with(density) { 46.dp.toPx() }
        val postScrollThresholdPx = with(density) { 64.dp.toPx() }
        val scrolledGuardPx = with(density) { 18.dp.toPx() }
        val maxPullVisualPx = with(density) { 94.dp.toPx() }
        val flickVelocityPx = with(density) { 820.dp.toPx() }
        val minFlickPullPx = with(density) { 16.dp.toPx() }

        val liveIdx by rememberUpdatedState(activeIdx)
        val liveBucketCount by rememberUpdatedState(buckets.size)

        fun accumulateOverscrollDelta(dy: Float) {
            val idx = liveIdx
            val hasNext = idx < liveBucketCount - 1
            val hasPrev = idx > 0
            val cur = overscrollPx.value
            val damping = when {
                (cur + dy < 0f && hasNext) || (cur + dy > 0f && hasPrev) -> 0.56f
                else -> 0.16f
            }
            val nextVal = (cur + dy * damping).coerceIn(-maxPullVisualPx, maxPullVisualPx)
            val commitPx = if (scrolledInTouchPx > scrolledGuardPx) postScrollThresholdPx else baseThresholdPx

            if (!tensionTicked && abs(nextVal) >= commitPx * 0.52f && ((nextVal < 0f && hasNext) || (nextVal > 0f && hasPrev))) {
                tensionTicked = true
                HapticsEngine.swipeTensionTick(context)
            }
            val newArmed = when {
                nextVal <= -commitPx && hasNext -> 1
                nextVal >= commitPx && hasPrev -> -1
                else -> 0
            }
            if (newArmed != armedDir) {
                if (newArmed != 0) {
                    HapticsEngine.alphabetTick(context, (idx + newArmed).coerceIn(0, liveBucketCount - 1))
                }
                armedDir = newArmed
            }
            scope.launch { overscrollPx.snapTo(nextVal) }
        }

        fun settleOverscroll(velocityY: Float): Boolean {
            val idx = liveIdx
            val commitPx = if (scrolledInTouchPx > scrolledGuardPx) postScrollThresholdPx else baseThresholdPx
            val nextIdx = resolveAdjacentLetterFromOverscroll(
                currentIndex = idx,
                bucketCount = liveBucketCount,
                overscrollPx = overscrollPx.value,
                velocityYPx = velocityY,
                commitDistancePx = commitPx,
                flickVelocityPx = flickVelocityPx,
                minFlickPullPx = minFlickPullPx,
            )
            scrolledInTouchPx = 0f
            tensionTicked = false
            armedDir = 0
            return if (nextIdx != idx) {
                transitionDirection = if (nextIdx > idx) 1 else -1
                selectedBucketIndex = nextIdx
                HapticsEngine.alphabetTick(context, nextIdx)
                scope.launch { overscrollPx.snapTo(0f) }
                true
            } else {
                scope.launch { overscrollPx.animateTo(0f, waveSpring(dampingRatio = 0.80f, stiffness = 520f)) }
                false
            }
        }

        val nestedScrollConnection = remember {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    if (source != NestedScrollSource.UserInput) return Offset.Zero
                    val cur = overscrollPx.value
                    if (cur < -0.5f && available.y > 0f) {
                        val consume = minOf(available.y, -cur / 0.56f)
                        accumulateOverscrollDelta(consume)
                        return Offset(0f, consume)
                    }
                    if (cur > 0.5f && available.y < 0f) {
                        val consume = maxOf(available.y, -cur / 0.56f)
                        accumulateOverscrollDelta(consume)
                        return Offset(0f, consume)
                    }
                    return Offset.Zero
                }

                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource,
                ): Offset {
                    if (source != NestedScrollSource.UserInput) return Offset.Zero
                    scrolledInTouchPx += abs(consumed.y)
                    if (abs(available.y) > 0.25f) {
                        accumulateOverscrollDelta(available.y)
                        return Offset(0f, available.y)
                    }
                    return Offset.Zero
                }

                override suspend fun onPreFling(available: Velocity): Velocity {
                    val switched = settleOverscroll(available.y)
                    return if (switched) available else Velocity.Zero
                }

                override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                    if (abs(overscrollPx.value) > 0.5f) {
                        settleOverscroll(0f)
                    }
                    return Velocity.Zero
                }
            }
        }

        BoxWithConstraints {
            val cols = when {
                bucket.apps.size >= 7 -> 4
                bucket.apps.size >= 3 -> 3
                else -> bucket.apps.size.coerceAtLeast(2)
            }
            val rowsNeeded = ceil(bucket.apps.size.toFloat() / cols.toFloat()).toInt().coerceAtLeast(1)
            val estimatedGridHeight = (rowsNeeded * 78 + 58).dp
            val maxAllowedHeight = (maxHeight - 16.dp).coerceAtLeast(240.dp)
            val cardWidth = maxWidth.coerceAtMost(316.dp)
            val iconPx = with(density) { 40.dp.roundToPx() }
            val popupShape = RoundedCornerShape(26.dp)

            val animatedCardMaxHeightDp by animateDpAsState(
                targetValue = minOf(estimatedGridHeight, maxAllowedHeight),
                animationSpec = waveSpring(dampingRatio = 0.84f, stiffness = 520f),
                label = "alphabetCardMaxHeight",
            )
            val popupRimBrush = remember(isDark, accent) {
                Brush.verticalGradient(
                    listOf(
                        accent.copy(alpha = 0.62f),
                        Color.White.copy(alpha = if (isDark) 0.26f else 0.84f),
                        accent.copy(alpha = 0.34f),
                    ),
                )
            }

            val prevNeighbor = buckets.getOrNull(activeIdx - 1)
            val nextNeighbor = buckets.getOrNull(activeIdx + 1)
            val curPull = overscrollPx.value

            Box(
                modifier = Modifier
                    .graphicsLayer {
                        val sc = 1f - 0.022f * waveScrubProgress
                        scaleX = sc
                        scaleY = sc
                        translationY = curPull * 0.26f
                        transformOrigin = TransformOrigin(if (leftHanded) 0f else 1f, 0.5f)
                    }
                    .widthIn(min = 216.dp, max = cardWidth)
                    .heightIn(max = animatedCardMaxHeightDp)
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
                    .animateContentSize(animationSpec = waveSpring(dampingRatio = 0.84f, stiffness = 520f))
                    .nestedScroll(nestedScrollConnection)
                    .pointerInput(Unit) {
                        var lastDy = 0f
                        detectVerticalDragGestures(
                            onDragStart = {
                                lastDy = 0f
                                scrolledInTouchPx = 0f
                            },
                            onDragEnd = { settleOverscroll(lastDy * 38f) },
                            onDragCancel = { settleOverscroll(0f) },
                        ) { change, dragAmount ->
                            change.consume()
                            lastDy = dragAmount
                            accumulateOverscrollDelta(dragAmount)
                        }
                    }
                    .padding(horizontal = 11.dp, vertical = 11.dp)
                    .testTag("alphabet-wave-popup"),
            ) {
                AnimatedContent(
                    targetState = activeIdx,
                    transitionSpec = {
                        val dir = if (targetState >= initialState) 1 else -1
                        (slideInVertically(waveSpring(dampingRatio = 0.86f, stiffness = 520f)) { h -> dir * (h * 2 / 5) } +
                            fadeIn(waveSpring(dampingRatio = 1.0f, stiffness = 580f)) +
                            scaleIn(waveSpring(dampingRatio = 0.88f, stiffness = 520f), initialScale = 0.95f))
                            .togetherWith(
                                slideOutVertically(waveSpring(dampingRatio = 0.90f, stiffness = 540f)) { h -> -dir * (h * 2 / 5) } +
                                    fadeOut(waveSpring(dampingRatio = 1.0f, stiffness = 640f)) +
                                    scaleOut(waveSpring(dampingRatio = 0.92f, stiffness = 540f), targetScale = 0.95f),
                            )
                            .using(SizeTransform(clip = true) { _, _ -> waveSpring(dampingRatio = 0.84f, stiffness = 520f) })
                    },
                    label = "alphabetFolderMorph",
                ) { pageIdx ->
                    val pageBucket = buckets.getOrNull(pageIdx) ?: bucket
                    val pageCols = when {
                        pageBucket.apps.size >= 7 -> 4
                        pageBucket.apps.size >= 3 -> 3
                        else -> pageBucket.apps.size.coerceAtLeast(2)
                    }
                    val gridState = rememberLazyGridState()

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
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        selectedBucketIndex = null
                                        isScrubbing = false
                                    },
                            ) {
                                Text(text = "×", color = MutedFrostText, fontSize = 18.sp)
                            }
                        }

                        LazyVerticalGrid(
                            state = gridState,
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
                                        .combinedClickable(
                                            onClick = {
                                                HapticsEngine.stage1Snap(context)
                                                selectedBucketIndex = null
                                                isScrubbing = false
                                                openApp(context, app)
                                            },
                                            onLongClick = {
                                                HapticsEngine.stage1Snap(context)
                                                selectedBucketIndex = null
                                                isScrubbing = false
                                                onLongPressApp(app)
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

                // Live tactile neighbor-letter peek pill during vertical overscroll pull
                if (curPull < -8f && nextNeighbor != null) {
                    val prog = ((-curPull) / baseThresholdPx).coerceIn(0f, 1f)
                    val armed = armedDir == 1
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .graphicsLayer {
                                alpha = prog
                                val s = 0.88f + 0.12f * prog
                                scaleX = s
                                scaleY = s
                            }
                            .clip(RoundedCornerShape(50))
                            .background(if (armed) accent else ObsidianSurface.copy(alpha = 0.92f))
                            .border(0.8.dp, accent.copy(alpha = if (armed) 0.9f else 0.4f), RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        val fg = if (armed) Color.White else accent
                        Text(
                            text = "↑ ${nextNeighbor.letter} · ${nextNeighbor.apps.size}",
                            color = fg,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                } else if (curPull > 8f && prevNeighbor != null) {
                    val prog = (curPull / baseThresholdPx).coerceIn(0f, 1f)
                    val armed = armedDir == -1
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .graphicsLayer {
                                alpha = prog
                                val s = 0.88f + 0.12f * prog
                                scaleX = s
                                scaleY = s
                            }
                            .clip(RoundedCornerShape(50))
                            .background(if (armed) accent else ObsidianSurface.copy(alpha = 0.92f))
                            .border(0.8.dp, accent.copy(alpha = if (armed) 0.9f else 0.4f), RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        val fg = if (armed) Color.White else accent
                        Text(
                            text = "↓ ${prevNeighbor.letter} · ${prevNeighbor.apps.size}",
                            color = fg,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }

    val effectiveRailAlpha = if (currentBucket != null || isScrubbing) 1f else railAlpha.coerceIn(0f, 1f)

    // Layer 3 (zIndex = 3f): Unified English A–Z Vertical Gaussian Alphabet Wave Rail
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
                    scrubY = down.position.y
                    val firstIdx = resolveNearestLetterIndex(
                        touchY = down.position.y,
                        letterCentersY = letterCentersY,
                        count = buckets.size,
                        railHeightPx = railHeightPx,
                    )
                    if (selectedBucketIndex != null && firstIdx != selectedBucketIndex) {
                        transitionDirection = if (firstIdx > selectedBucketIndex!!) 1 else -1
                    }
                    selectedBucketIndex = firstIdx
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
                                transitionDirection = if (selectedBucketIndex == null || idx > selectedBucketIndex!!) 1 else -1
                                selectedBucketIndex = idx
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
