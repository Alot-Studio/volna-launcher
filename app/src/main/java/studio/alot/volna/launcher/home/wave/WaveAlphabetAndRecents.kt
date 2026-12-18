package studio.alot.volna.launcher.home.wave

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import studio.alot.volna.launcher.core.AppEntry
import studio.alot.volna.launcher.core.HapticsEngine
import studio.alot.volna.launcher.core.openApp
import studio.alot.volna.launcher.core.rememberAppIcon
import studio.alot.volna.launcher.theme.LocalIsDarkTheme
import studio.alot.volna.launcher.theme.MutedFrostText
import studio.alot.volna.launcher.theme.adaptivePrimaryTextColor
import studio.alot.volna.launcher.theme.adaptiveIconJewelFrame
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
 * - Displays letter apps in a spacious 3- or 4-column **Grid** with small captions, expanding vertically
 *   so up to 20–24 apps fit with zero scroll (with smooth vertical grid scroll fallback for giant buckets).
 * - Reports [onPopupOpenChange] so Home vertical swipes never trigger while the popup is open.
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

    var railHeightPx by remember { mutableFloatStateOf(1f) }
    val letterCentersY = remember(buckets.size) { FloatArray(buckets.size) { Float.NaN } }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubY by remember { mutableFloatStateOf(-1f) }
    var selectedBucketIndex by remember(buckets.size) { mutableStateOf<Int?>(null) }

    val currentBucket = selectedBucketIndex?.let { buckets.getOrNull(it) }
    var retainedBucketForExit by remember { mutableStateOf<AlphabetBucket?>(null) }
    if (currentBucket != null) {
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
    // Layer 1 (zIndex = 1f): Signature Volna Frosted-Glass Veil over blurred background when letter popup is open.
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

    // Layer 2 (zIndex = 2f): Elevated Specular Lens Popup Card floating clearly over the blurred Home canvas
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
        val bucket = currentBucket ?: retainedBucketForExit ?: return@AnimatedVisibility
        BoxWithConstraints {
            val cols = when {
                bucket.apps.size >= 7 -> 4
                bucket.apps.size >= 3 -> 3
                else -> bucket.apps.size.coerceAtLeast(2)
            }
            val rowsNeeded = ceil(bucket.apps.size.toFloat() / cols.toFloat()).toInt().coerceAtLeast(1)
            val estimatedGridHeight = (rowsNeeded * 78 + 56).dp
            val maxAllowedHeight = (maxHeight - 16.dp).coerceAtLeast(240.dp)
            val cardWidth = maxWidth.coerceAtMost(316.dp)
            val iconPx = with(density) { 40.dp.roundToPx() }
            val popupShape = RoundedCornerShape(26.dp)

            val animatedCardMaxHeightDp by animateDpAsState(
                targetValue = minOf(estimatedGridHeight, maxAllowedHeight),
                animationSpec = waveSpring(dampingRatio = 0.82f, stiffness = 520f),
                label = "alphabetCardMaxHeight",
            )
            val popupRimBrush = remember(isDark, accent) {
                Brush.verticalGradient(
                    listOf(
                        accent.copy(alpha = 0.68f),
                        Color.White.copy(alpha = if (isDark) 0.30f else 0.86f),
                        accent.copy(alpha = 0.38f),
                    ),
                )
            }

            Column(
                modifier = Modifier
                    .graphicsLayer {
                        val sc = 1f - 0.022f * waveScrubProgress
                        scaleX = sc
                        scaleY = sc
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
                        val sw = 1.45.dp.toPx()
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
                    .animateContentSize(animationSpec = waveSpring(dampingRatio = 0.82f, stiffness = 520f))
                    .pointerInput(Unit) {
                        awaitEachGesture { awaitFirstDown(requireUnconsumed = true) }
                    }
                    .padding(horizontal = 11.dp, vertical = 11.dp)
                    .testTag("alphabet-wave-popup"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(accent.copy(alpha = 0.20f)),
                    ) {
                        Text(
                            text = bucket.letter,
                            color = accent,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = "${bucket.apps.size}",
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
                    columns = GridCells.Fixed(cols),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    items(bucket.apps, key = { it.first.key }) { (app, displayName) ->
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
