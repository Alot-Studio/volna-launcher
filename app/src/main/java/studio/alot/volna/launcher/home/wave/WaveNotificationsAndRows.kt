package studio.alot.volna.launcher.home.wave

import android.widget.Toast
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import studio.alot.volna.launcher.core.NoisyChannelOffender
import studio.alot.volna.launcher.core.NotificationOverloadAnalyzer
import studio.alot.volna.launcher.core.NotificationOverloadReport
import androidx.compose.runtime.collectAsState
import studio.alot.volna.launcher.core.AppSpamFilterMode
import studio.alot.volna.launcher.core.ClassifiedSpamNotification
import studio.alot.volna.launcher.core.SpamSwipeDecisionKind
import studio.alot.volna.launcher.core.VolnaSpamKind
import studio.alot.volna.launcher.core.VolnaSpamShieldEngine
import studio.alot.volna.launcher.core.WaveLauncherState
import studio.alot.volna.launcher.core.rememberVolnaPartitionedNotifications
import studio.alot.volna.launcher.theme.VolnaButtonTone
import studio.alot.volna.launcher.theme.VolnaDialogHeader
import studio.alot.volna.launcher.theme.VolnaDialogSecondaryButton
import studio.alot.volna.launcher.theme.VolnaGlassButton
import studio.alot.volna.launcher.theme.VolnaGlassDialog
import studio.alot.volna.launcher.theme.VolnaSelectBadge
import studio.alot.volna.launcher.theme.volnaTintedGlassSurface
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import studio.alot.volna.launcher.R
import studio.alot.volna.launcher.core.AppEntry
import studio.alot.volna.launcher.core.NotificationDot
import studio.alot.volna.launcher.core.BoundSecondaryAction
import studio.alot.volna.launcher.core.ExternalRouters
import studio.alot.volna.launcher.core.HapticsEngine
import studio.alot.volna.launcher.core.InlineFolderState
import studio.alot.volna.launcher.core.InlineNotificationAction
import studio.alot.volna.launcher.core.InlineNotificationItem
import studio.alot.volna.launcher.core.LauncherNotificationHub
import studio.alot.volna.launcher.core.PopupWidgetBinding
import studio.alot.volna.launcher.core.Shortcuts
import studio.alot.volna.launcher.core.WaveStateRepository
import studio.alot.volna.launcher.core.openApp
import studio.alot.volna.launcher.core.rememberAppIcon
import studio.alot.volna.launcher.theme.LocalIsDarkTheme
import studio.alot.volna.launcher.theme.MutedFrostText
import studio.alot.volna.launcher.theme.VolnaCloseCrossGlyph
import androidx.compose.material3.LocalTextStyle
import studio.alot.volna.launcher.theme.adaptiveIconJewelFrame
import studio.alot.volna.launcher.theme.adaptiveLabelShadow
import studio.alot.volna.launcher.theme.adaptivePrimaryTextColor
import studio.alot.volna.launcher.theme.specularGlass
import studio.alot.volna.launcher.widgets.HostedAppWidgetSlot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
private fun VolnaFrostedCountBadge(
    count: Int,
    expanded: Boolean,
    accent: Color,
    primaryText: Color,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val pillShape = RoundedCornerShape(50)
    val glassBase = if (isDark) {
        Color(0xFF0E131D).copy(alpha = if (expanded) 0.52f else 0.38f)
    } else {
        Color.White.copy(alpha = if (expanded) 0.80f else 0.68f)
    }
    val accentWash = if (isDark) {
        accent.copy(alpha = if (expanded) 0.34f else 0.22f)
    } else {
        accent.copy(alpha = if (expanded) 0.20f else 0.12f)
    }
    val borderAlpha = if (expanded) 0.66f else 0.38f

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minWidth = 28.dp, minHeight = 24.dp)
            .clip(pillShape)
            .background(glassBase)
            .background(accentWash)
            .border(width = 0.8.dp, color = accent.copy(alpha = borderAlpha), shape = pillShape)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(
            text = count.toString(),
            color = if (expanded) accent else primaryText,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
        )
    }
}

private val DesaturatedMindfulFilter: ColorFilter by lazy {
    ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.28f) })
}

/**
 * Single-Handed Favorite Row:
 * - Preserves `favorite-<package>` and `dot-<package>` test tags.
 * - Mindful Friction ("Дзен-запуск"): 1.5s hold ring with ascending hardware haptic ticks.
 * - Smart Right-Swipe: expands/collapses inline notifications if active, else triggers bound Pop-up Widget or Secondary Action.
 */
internal enum class WaveRowRightSwipeOutcome {
    POPUP_WIDGET,
    SECONDARY_ACTION,
    TOGGLE_NOTIFICATIONS,
    NONE,
}

internal fun resolveWaveRowRightSwipeOutcome(
    hasPopupWidget: Boolean,
    hasSecondaryAction: Boolean,
    hasNotifications: Boolean,
): WaveRowRightSwipeOutcome = when {
    hasPopupWidget -> WaveRowRightSwipeOutcome.POPUP_WIDGET
    hasSecondaryAction -> WaveRowRightSwipeOutcome.SECONDARY_ACTION
    hasNotifications -> WaveRowRightSwipeOutcome.TOGGLE_NOTIFICATIONS
    else -> WaveRowRightSwipeOutcome.NONE
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WaveFavoriteAppRow(
    app: AppEntry,
    displayLabel: String,
    isMindful: Boolean,
    rowDensity: Float,
    iconSizeDp: Int,
    showLabel: Boolean = true,
    notifications: List<InlineNotificationItem>,
    hasNotificationDot: Boolean,
    popupBinding: PopupWidgetBinding?,
    secondaryAction: BoundSecondaryAction?,
    accent: Color,
    onLongPressApp: (AppEntry) -> Unit,
    onOpenPopupWidget: (String, PopupWidgetBinding) -> Unit,
    onTriggerQuickNote: () -> Unit,
    isEphemeralNotificationRow: Boolean = false,
    hiddenSpamItems: List<ClassifiedSpamNotification> = emptyList(),
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    var expandedNotifs by remember(app.packageName) { mutableStateOf(false) }
    LaunchedEffect(notifications.isEmpty()) {
        if (notifications.isEmpty()) expandedNotifs = false
    }

    val swipeOffset = remember(app.key) { Animatable(0f) }
    val rowExitAlpha = remember(app.key) { Animatable(1f) }
    var rowWidthPx by remember { mutableFloatStateOf(960f) }
    var rowCollapsingAway by remember(app.key) { mutableStateOf(false) }
    var snoozingTeaserOut by remember(app.key) { mutableStateOf(false) }
    val rightCommitPx = with(density) { 58.dp.toPx() }
    val leftSnoozeCommitPx = with(density) { 62.dp.toPx() }
    var swipeTensionFired by remember { mutableStateOf(false) }
    var swipeCommitFired by remember { mutableStateOf(false) }

    val seenStackKeys = remember(app.packageName) { HashSet<String>() }
    var stackSeeded by remember(app.packageName) { mutableStateOf(false) }
    LaunchedEffect(expandedNotifs) {
        if (!expandedNotifs) {
            seenStackKeys.clear()
            stackSeeded = false
        }
    }

    // Mindful Friction 1.5s hold progress (0f..1f)
    var holdProgress by remember { mutableFloatStateOf(0f) }
    var isHolding by remember { mutableStateOf(false) }

    LaunchedEffect(isHolding, isMindful) {
        if (!isHolding || !isMindful) {
            holdProgress = 0f
            return@LaunchedEffect
        }
        val startNs = System.nanoTime()
        val durationNs = 1_500_000_000L
        var lastTickBucket = 0
        while (isHolding) {
            val nowNs = withFrameNanos { it }
            val p = ((nowNs - startNs).toFloat() / durationNs.toFloat()).coerceIn(0f, 1f)
            holdProgress = p
            val bucket = (p * 10f).toInt()
            if (bucket > lastTickBucket && bucket < 10) {
                lastTickBucket = bucket
                HapticsEngine.mindfulHoldPulse(context, p)
            }
            if (p >= 1f) {
                isHolding = false
                holdProgress = 0f
                HapticsEngine.mindfulUnlockRise(context)
                openApp(context, app, now = true)
                break
            }
        }
    }

    val rightOutcome = resolveWaveRowRightSwipeOutcome(
        hasPopupWidget = popupBinding != null,
        hasSecondaryAction = secondaryAction != null,
        hasNotifications = notifications.isNotEmpty(),
    )
    val canSwipeRight = rightOutcome != WaveRowRightSwipeOutcome.NONE
    val canSwipeLeft = notifications.isNotEmpty()
    val canSwipeHorizontally = canSwipeRight || canSwipeLeft

    val liveCanSwipeRight by rememberUpdatedState(canSwipeRight)
    val liveCanSwipeLeft by rememberUpdatedState(canSwipeLeft)
    val liveExecuteRightSwipe by rememberUpdatedState {
        when (rightOutcome) {
            WaveRowRightSwipeOutcome.POPUP_WIDGET -> popupBinding?.let { onOpenPopupWidget(displayLabel, it) }
            WaveRowRightSwipeOutcome.SECONDARY_ACTION -> secondaryAction?.let {
                executeBoundSecondaryAction(context, app, it, onTriggerQuickNote)
            }
            WaveRowRightSwipeOutcome.TOGGLE_NOTIFICATIONS -> {
                expandedNotifs = !expandedNotifs
            }
            WaveRowRightSwipeOutcome.NONE -> Unit
        }
    }
    val liveExecuteLeftSnoozeAll by rememberUpdatedState {
        val keys = notifications.map { it.key }
        if (keys.isNotEmpty() && !rowCollapsingAway && !snoozingTeaserOut) {
            expandedNotifs = false
            if (isEphemeralNotificationRow) {
                scope.launch {
                    launch { swipeOffset.animateTo(-rowWidthPx * 1.03f, tween(160, easing = FastOutLinearInEasing)) }
                    rowExitAlpha.animateTo(0f, tween(155))
                    rowCollapsingAway = true
                    kotlinx.coroutines.delay(175L)
                    LauncherNotificationHub.snoozeMany(keys, LauncherNotificationHub.SNOOZE_1_HOUR_MS)
                    Toast.makeText(context, R.string.snoozed_toast, Toast.LENGTH_SHORT).show()
                }
            } else {
                snoozingTeaserOut = true
                scope.launch {
                    swipeOffset.animateTo(0f, waveSpring())
                }
                scope.launch {
                    kotlinx.coroutines.delay(185L)
                    LauncherNotificationHub.snoozeMany(keys, LauncherNotificationHub.SNOOZE_1_HOUR_MS)
                    snoozingTeaserOut = false
                    Toast.makeText(context, R.string.snoozed_toast, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val verticalPad = (9f * rowDensity).coerceIn(5f, 15f).dp
    val effectiveIconDp = ((iconSizeDp * 0.78f).coerceIn(30f, 76f) * rowDensity.coerceIn(0.85f, 1.15f)).toInt()
    val tileSizeDp = effectiveIconDp + 4
    val tileCornerDp = (tileSizeDp * 0.30f).coerceIn(11f, 17f).dp
    val iconPx = with(density) { tileSizeDp.dp.roundToPx() }
    val iconBitmap = rememberAppIcon(app, iconPx)

    AnimatedVisibility(
        visible = !rowCollapsingAway,
        exit = shrinkVertically(
            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
            shrinkTowards = Alignment.Top,
        ) + fadeOut(tween(115)),
        modifier = modifier.fillMaxWidth(),
    ) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .onSizeChanged { if (it.width > 0) rowWidthPx = it.width.toFloat() }
            .graphicsLayer { alpha = rowExitAlpha.value },
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Visual cue revealed behind row during Left-Swipe (Snooze All Notifications) or Right-Swipe
            if (swipeOffset.value < -8f && canSwipeLeft) {
                val armed = swipeOffset.value <= -leftSnoozeCommitPx
                val snoozeAmber = Color(0xFFFFB74D)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 12.dp)
                        .clip(RoundedCornerShape(50))
                        .background(snoozeAmber.copy(alpha = if (armed) 0.28f else 0.14f))
                        .border(0.85.dp, snoozeAmber.copy(alpha = if (armed) 0.72f else 0.36f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    ClockSnoozeGlyph(size = 13.dp, color = snoozeAmber)
                    Text(
                        text = stringResource(R.string.snooze_1h),
                        color = if (armed) snoozeAmber else MutedFrostText,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        softWrap = false,
                    )
                }
            }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { translationX = swipeOffset.value }
                .clip(RoundedCornerShape(16.dp))
                .then(
                    if (canSwipeHorizontally) {
                        Modifier.pointerInput(app.key, canSwipeHorizontally) {
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    swipeTensionFired = false
                                    swipeCommitFired = false
                                },
                                onDragEnd = {
                                    val finalOffset = swipeOffset.value
                                    val triggeredRight = liveCanSwipeRight && finalOffset >= rightCommitPx
                                    val triggeredLeft = liveCanSwipeLeft && finalOffset <= -leftSnoozeCommitPx
                                    if (triggeredRight) {
                                        scope.launch { swipeOffset.animateTo(0f, waveSpring()) }
                                        liveExecuteRightSwipe()
                                    } else if (triggeredLeft) {
                                        liveExecuteLeftSnoozeAll()
                                    } else {
                                        scope.launch { swipeOffset.animateTo(0f, waveSpring()) }
                                    }
                                },
                                onDragCancel = {
                                    scope.launch { swipeOffset.animateTo(0f, waveSpring()) }
                                },
                            ) { change, dragAmount ->
                                val allowLeft = liveCanSwipeLeft
                                val allowRight = liveCanSwipeRight
                                val minBound = if (allowLeft) -leftSnoozeCommitPx * 1.45f else 0f
                                val maxBound = if (allowRight) rightCommitPx * 1.45f else 0f
                                val next = (swipeOffset.value + dragAmount * 0.82f).coerceIn(minBound, maxBound)
                                if (kotlin.math.abs(next) > 3f) change.consume()

                                if (next > 0f && allowRight) {
                                    if (!swipeTensionFired && next >= rightCommitPx * 0.5f) {
                                        swipeTensionFired = true
                                        HapticsEngine.swipeTensionTick(context)
                                    }
                                    if (!swipeCommitFired && next >= rightCommitPx) {
                                        swipeCommitFired = true
                                        HapticsEngine.stage1Snap(context)
                                    }
                                } else if (next < 0f && allowLeft) {
                                    val absLeft = -next
                                    if (!swipeTensionFired && absLeft >= leftSnoozeCommitPx * 0.5f) {
                                        swipeTensionFired = true
                                        HapticsEngine.swipeTensionTick(context)
                                    }
                                    if (!swipeCommitFired && absLeft >= leftSnoozeCommitPx) {
                                        swipeCommitFired = true
                                        HapticsEngine.stage2DeepSnoozeSnap(context)
                                    }
                                }
                                scope.launch { swipeOffset.snapTo(next) }
                            }
                        }
                    } else {
                        Modifier
                    },
                )
                .then(
                    if (isMindful) {
                        Modifier.pointerInput(app.key) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = true)
                                val downPos = down.position
                                val downTime = System.currentTimeMillis()
                                isHolding = true
                                var upSeen = false
                                while (!upSeen) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                    if (change == null || !change.pressed) {
                                        val consumedByChild = change?.isConsumed == true
                                        if (!consumedByChild) {
                                            change?.consume()
                                            val elapsed = System.currentTimeMillis() - downTime
                                            if (isHolding && elapsed < 350L) {
                                                Toast.makeText(context, R.string.mindful_hold_hint, Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                        upSeen = true
                                    } else if (
                                        change.isConsumed ||
                                        (change.position - downPos).getDistance() > viewConfiguration.touchSlop * 0.85f
                                    ) {
                                        // Do NOT consume move events so horizontal row swipes & vertical scroll take over cleanly!
                                        isHolding = false
                                        break
                                    }
                                }
                                isHolding = false
                            }
                        }
                    } else {
                        Modifier.combinedClickable(
                            onClick = {
                                HapticsEngine.stage1Snap(context)
                                openApp(context, app)
                            },
                            onLongClick = {
                                HapticsEngine.stage1Snap(context)
                                onLongPressApp(app)
                            },
                        )
                    },
                )
                .padding(start = 8.dp, end = 16.dp, top = verticalPad, bottom = verticalPad)
                .testTag("favorite-${app.packageName}"),
        ) {
            // App Icon + Mindful Friction Specular Progress Ring + Glowing Notification Dot
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(tileSizeDp.dp).adaptiveIconJewelFrame(RoundedCornerShape(tileCornerDp), accent),
            ) {
                if (iconBitmap != null) {
                    Image(
                        bitmap = iconBitmap,
                        contentDescription = displayLabel,
                        colorFilter = if (isMindful) DesaturatedMindfulFilter else null,
                        modifier = Modifier
                            .matchParentSize()
                            .graphicsLayer { alpha = if (isMindful) 0.80f else 1f },
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size((effectiveIconDp - 6).coerceAtLeast(18).dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(primaryText.copy(alpha = 0.08f)),
                    )
                }

                if (isMindful) {
                    Canvas(Modifier.matchParentSize()) {
                        val stroke = 2.dp.toPx()
                        drawCircle(
                            color = Color.White.copy(alpha = 0.14f),
                            style = Stroke(width = stroke),
                        )
                        if (holdProgress > 0.01f) {
                            drawArc(
                                color = accent,
                                startAngle = -90f,
                                sweepAngle = 360f * holdProgress,
                                useCenter = false,
                                style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
                            )
                        }
                    }
                }

                if (hasNotificationDot && notifications.isEmpty()) {
                    val ribbonDp = (tileSizeDp * 0.38f).coerceIn(18f, 23f).dp
                    NotificationDot(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .testTag("dot-${app.packageName}"),
                        size = ribbonDp,
                        cornerRadius = tileCornerDp,
                        tint = accent,
                        dimmed = isMindful,
                    )
                }
            }

            Spacer(Modifier.width(14.dp))

            // App Title + Collapsed 1-Line Inline Notification Teaser (full-width row launches app anywhere along row)
            Column(modifier = Modifier.weight(1f)) {
                if (showLabel) {
                    Text(
                        text = displayLabel,
                        color = if (isMindful) primaryText.copy(alpha = 0.78f) else primaryText,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium,
                        style = LocalTextStyle.current.copy(shadow = adaptiveLabelShadow()),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                val topNotif = notifications.firstOrNull()
                AnimatedVisibility(
                    visible = topNotif != null && !expandedNotifs && !snoozingTeaserOut,
                    enter = fadeIn(tween(150)) + expandVertically(waveSpring()),
                    exit = slideOutHorizontally(tween(165)) { -it / 3 } + fadeOut(tween(145)) + shrinkVertically(tween(170)),
                ) {
                    val teaserPair = remember(topNotif?.key, topNotif?.title, topNotif?.text) {
                        val t = topNotif
                        if (t == null) {
                            "" to ""
                        } else {
                            val built = buildString {
                                if (t.title.isNotEmpty()) {
                                    append(t.title)
                                    if (t.text.isNotEmpty()) append(": ")
                                }
                                append(t.text)
                            }
                            t.key to built
                        }
                    }
                    AnimatedContent(
                        targetState = teaserPair,
                        transitionSpec = {
                            (slideInVertically(tween(180)) { it / 2 } + fadeIn(tween(180))) togetherWith
                                (slideOutHorizontally(tween(150)) { -it / 4 } + fadeOut(tween(130)))
                        },
                        label = "collapsedTeaserAnim",
                    ) { (_, teaserText) ->
                        if (teaserText.isNotEmpty()) {
                            Text(
                                text = teaserText,
                                color = MutedFrostText,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            if (notifications.isNotEmpty() || popupBinding != null || secondaryAction != null || isMindful) {
                Spacer(Modifier.width(8.dp))
            }

            // Micro-indicators: notification count pill, bound pop-up widget glyph, secondary action chevron, or context button on Mindful rows
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AnimatedVisibility(
                    visible = notifications.isNotEmpty() && !snoozingTeaserOut,
                    enter = scaleIn(waveSpring()) + fadeIn(tween(140)),
                    exit = scaleOut(tween(150)) + fadeOut(tween(140)),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 34.dp, minHeight = 30.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                HapticsEngine.stage1Snap(context)
                                expandedNotifs = !expandedNotifs
                            }
                            .testTag("notif-count-${app.packageName}"),
                    ) {
                        VolnaFrostedCountBadge(
                            count = notifications.size.coerceAtLeast(1),
                            expanded = expandedNotifs,
                            accent = accent,
                            primaryText = primaryText,
                        )
                    }
                }
                if (notifications.isEmpty()) {
                    if (popupBinding != null) {
                        WidgetMiniGlyph(size = 12.dp, color = MutedFrostText.copy(alpha = 0.7f))
                    } else if (secondaryAction != null) {
                        ChevronRightGlyph(size = 12.dp, color = MutedFrostText.copy(alpha = 0.7f))
                    }
                }

                if (isMindful) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .clickable {
                                HapticsEngine.stage1Snap(context)
                                onLongPressApp(app)
                            },
                    ) {
                        Text("•••", color = MutedFrostText, fontSize = 10.sp)
                    }
                }
            }
        }
        }

        val recentSpamUndo by VolnaSpamShieldEngine.recentSwipeUndo.collectAsState()
        val rowUndoSurface = "wave_row:${app.packageName}"
        val rowSpamUndo = recentSpamUndo?.takeIf { it.surface == rowUndoSurface }
        val cardUndoSurface = if (isEphemeralNotificationRow && notifications.size <= 1) "capsule" else rowUndoSurface

        // Retain last non-empty slice during AnimatedVisibility exit so closing the final notification
        // animates smoothly out instead of emptying to 0px on frame 1!
        var retainedNotifSlice by remember(app.key) { mutableStateOf(notifications.take(4)) }
        if (notifications.isNotEmpty()) {
            retainedNotifSlice = notifications.take(4)
        }

        // Expanded Niagara-Pro+ Inline Notification Stack
        AnimatedVisibility(
            visible = expandedNotifs && notifications.isNotEmpty(),
            enter = fadeIn(tween(150)) + expandVertically(
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
                expandFrom = Alignment.Top,
            ),
            exit = fadeOut(tween(150)) + shrinkVertically(
                animationSpec = tween(durationMillis = 185, easing = FastOutSlowInEasing),
                shrinkTowards = Alignment.Top,
            ),
        ) {
            val visibleSlice = if (notifications.isNotEmpty()) notifications.take(4) else retainedNotifSlice
            SideEffectRecordStackKeys(
                items = visibleSlice,
                seenKeys = seenStackKeys,
                isSeeded = stackSeeded,
                onMarkSeeded = { stackSeeded = true },
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    )
                    .padding(start = 8.dp, end = 10.dp, top = 2.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                visibleSlice.forEach { notif ->
                    key(notif.key) {
                        val isReplacementCard = stackSeeded && notif.key !in seenStackKeys
                        TwoStageSwipeNotificationCard(
                            item = notif,
                            accent = accent,
                            appLabel = displayLabel,
                            undoSurface = cardUndoSurface,
                            animateReplacementEntrance = isReplacementCard,
                        )
                    }
                }
                if (hiddenSpamItems.isNotEmpty()) {
                    VolnaInlineAppSpamStrip(
                        hiddenSpamItems = hiddenSpamItems,
                        appLabel = displayLabel,
                        accent = accent,
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = rowSpamUndo != null,
            enter = fadeIn(tween(140)) + expandVertically(waveSpring()),
            exit = fadeOut(tween(130)) + shrinkVertically(tween(170, easing = FastOutSlowInEasing)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 10.dp, bottom = 6.dp),
            ) {
                VolnaSpamSwipeUndoBanner(
                    undo = rowSpamUndo,
                    accent = accent,
                )
            }
        }
    }
    }
}

@Composable
internal fun SideEffectRecordStackKeys(
    items: List<InlineNotificationItem>,
    seenKeys: MutableSet<String>,
    isSeeded: Boolean,
    onMarkSeeded: () -> Unit,
) {
    LaunchedEffect(items) {
        items.forEach { seenKeys.add(it.key) }
        if (!isSeeded && items.isNotEmpty()) {
            onMarkSeeded()
        }
    }
}

/**
 * Two-Axis Inline Notification Card across `Волна`, `Стекло`, and Foldables:
 * - Half Left Swipe (`68 dp`, Clock icon) -> Snooze (`15 мин / 1 ч / Вечером`, 1h default)
 * - Full Left Swipe (`140 dp`, Checkmark ✓) -> Dismiss (`cancelNotification(sbn.key)`)
 * - Right Swipe (`108 dp`, Shield 🛡) -> Reputation-Adaptive Spam Shield:
 *     * Layer 1 immune (chats, OTPs, pickup codes, orders, real charges) -> damped `56 dp` rubber-band bounce + inline hint
 *     * Trusted (`opens >= 2`), onboarding (`< 2` swipes), or neutral (`baseSuspicion < 24`) -> in-place morph (`Только это` / `Все «...»` / `×`, 6s safe auto-cancel)
 *     * Obvious promo (`baseSuspicion >= 24`, `opens == 0`, familiar gesture) -> instant fold into Spam Capsule + 1-tap `Отменить`
 * - Instant `0 ms` directional horizontal lock (no `210 ms` hold delay inside Glass `HorizontalPager`)!
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TwoStageSwipeNotificationCard(
    item: InlineNotificationItem,
    accent: Color,
    appLabel: String = "",
    undoSurface: String = "capsule",
    insideHorizontalPager: Boolean = false,
    animateReplacementEntrance: Boolean = false,
    onSwipeLockChanged: ((Boolean) -> Unit)? = null,
    onCollapseStack: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val shieldAmber = Color(0xFFF59E0B)

    val curWaveState by WaveStateRepository.state.collectAsState()
    val spamSwipeEnabled = curWaveState.spamShieldEnabled
    val swipeAssessment = remember(
        item,
        curWaveState.spamShieldEnabled,
        curWaveState.appSpamFilterModes,
        curWaveState.allowedSpamTypeRules,
        curWaveState.forcedSpamTypeRules,
        curWaveState.priorityNotificationChannels,
        curWaveState.spamLearner,
    ) {
        VolnaSpamShieldEngine.assessRightSwipeToSpam(item, curWaveState)
    }
    val resolvedAppLabel = remember(appLabel, item.packageName) {
        appLabel.ifBlank { item.packageName.substringAfterLast('.') }
    }

    val offsetX = remember(item.key) { Animatable(0f) }
    val exitAlpha = remember(item.key) { Animatable(1f) }
    val exitScale = remember(item.key) { Animatable(1f) }
    val enterProgress = remember(item.key) { Animatable(if (animateReplacementEntrance) 0f else 1f) }
    val enterRisePx = with(density) { 12.dp.toPx() }
    var cardWidthPx by remember { mutableFloatStateOf(960f) }
    // 0 = active, 1 = flying horizontally off-screen, 2 = collapsing vertical slot height
    var exitPhase by remember(item.key) { mutableIntStateOf(0) }

    LaunchedEffect(item.key) {
        if (enterProgress.value < 0.99f) {
            enterProgress.animateTo(
                targetValue = 1f,
                animationSpec = waveSpring(dampingRatio = 0.88f, stiffness = 420f),
            )
        }
    }

    val stage1Px = with(density) { 62.dp.toPx() }
    val stage2Px = with(density) { 122.dp.toPx() }
    val rightSpamCommitPx = with(density) { 102.dp.toPx() }
    val immuneRubberCapPx = with(density) { 64.dp.toPx() }
    val dismissFlickVelocityPx = with(density) { 1050.dp.toPx() }
    val liveItem by rememberUpdatedState(item)
    val liveSwipeAssessment by rememberUpdatedState(swipeAssessment)
    val liveSpamSwipeEnabled by rememberUpdatedState(spamSwipeEnabled)
    val liveResolvedAppLabel by rememberUpdatedState(resolvedAppLabel)
    val liveUndoSurface by rememberUpdatedState(undoSurface)

    // -2 = immune rubber-band stop, -1 = spam armed right, 0 = rest, 1 = snooze half-left, 2 = dismiss full-left
    var swipeStage by remember { mutableIntStateOf(0) }
    var tensionFired by remember { mutableStateOf(false) }
    var holdUnlocked by remember { mutableStateOf(false) }
    var pendingSnoozePicker by remember { mutableStateOf(false) }
    var pendingSpamConfirm by remember(item.key) { mutableStateOf(false) }
    var showImmuneHint by remember(item.key) { mutableStateOf(false) }
    var showChannelQuickStrip by remember { mutableStateOf(false) }
    var activeReplyAction by remember { mutableStateOf<InlineNotificationAction?>(null) }
    var replyDraft by remember { mutableStateOf("") }
    var autoSnoozeJob by remember { mutableStateOf<Job?>(null) }
    var autoSpamCancelJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(showImmuneHint) {
        if (showImmuneHint) {
            kotlinx.coroutines.delay(2800L)
            showImmuneHint = false
        }
    }

    fun animateExitAndCommit(isSnooze: Boolean, snoozeDurationMs: Long = 0L) {
        if (exitPhase != 0) return
        exitPhase = 1
        autoSnoozeJob?.cancel()
        autoSpamCancelJob?.cancel()
        val targetKey = liveItem.key
        scope.launch {
            val flyTargetX = if (isSnooze) -cardWidthPx * 0.56f else -cardWidthPx * 1.08f
            val flyJob = launch {
                offsetX.animateTo(
                    targetValue = flyTargetX,
                    animationSpec = tween(durationMillis = 185, easing = FastOutSlowInEasing),
                )
            }
            val fadeJob = launch {
                exitAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 175, easing = FastOutLinearInEasing),
                )
            }
            val scaleJob = launch {
                exitScale.animateTo(
                    targetValue = 0.93f,
                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                )
            }
            flyJob.join()
            fadeJob.join()
            scaleJob.join()
            // Collapse vertical slot height completely before mutating hub list so sibling cards glide up smoothly!
            exitPhase = 2
            kotlinx.coroutines.delay(195L)
            if (isSnooze) {
                LauncherNotificationHub.snooze(targetKey, snoozeDurationMs)
                Toast.makeText(context, R.string.snoozed_toast, Toast.LENGTH_SHORT).show()
            } else {
                VolnaSpamShieldEngine.recordNotificationDismissed(context, liveItem)
                LauncherNotificationHub.dismiss(targetKey)
            }
        }
    }

    fun animateSpamRightExitAndCommit(singleOnly: Boolean, kind: VolnaSpamKind) {
        if (exitPhase != 0) return
        exitPhase = 1
        autoSnoozeJob?.cancel()
        autoSpamCancelJob?.cancel()
        val targetItem = liveItem
        val targetLabel = liveResolvedAppLabel
        val targetSurface = liveUndoSurface
        scope.launch {
            val flyJob = launch {
                offsetX.animateTo(
                    targetValue = cardWidthPx * 1.08f,
                    animationSpec = tween(durationMillis = 185, easing = FastOutSlowInEasing),
                )
            }
            val fadeJob = launch {
                exitAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 175, easing = FastOutLinearInEasing),
                )
            }
            val scaleJob = launch {
                exitScale.animateTo(
                    targetValue = 0.93f,
                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                )
            }
            flyJob.join()
            fadeJob.join()
            scaleJob.join()
            exitPhase = 2
            kotlinx.coroutines.delay(195L)
            VolnaSpamShieldEngine.commitSwipeToSpam(
                context = context,
                item = targetItem,
                appLabel = targetLabel,
                kind = kind,
                singleOnly = singleOnly,
                surface = targetSurface,
            )
        }
    }

    DisposableEffect(item.key) {
        onDispose { onSwipeLockChanged?.invoke(false) }
    }

    val timeStr = remember(item.postTimeMs) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(item.postTimeMs))
    }

    fun applyHorizontalStep(dragDeltaX: Float): Boolean {
        if (exitPhase != 0) return false
        val curOffset = offsetX.value
        val movingRightZone = curOffset > 0f || (curOffset == 0f && dragDeltaX > 0f)
        if (movingRightZone) {
            if (!liveSpamSwipeEnabled) {
                scope.launch { offsetX.snapTo(0f) }
                return false
            }
            val assessment = liveSwipeAssessment
            if (assessment.decision == SpamSwipeDecisionKind.BLOCKED_IMMUNE) {
                val dampedNext = (curOffset + dragDeltaX * 0.36f).coerceIn(0f, immuneRubberCapPx)
                val newStage = if (dampedNext >= immuneRubberCapPx * 0.65f) -2 else 0
                if (newStage != swipeStage) {
                    if (newStage == -2) HapticsEngine.swipeTensionTick(context)
                    swipeStage = newStage
                }
                scope.launch { offsetX.snapTo(dampedNext) }
                return dampedNext > 2f
            } else {
                val maxRightTravel = cardWidthPx.coerceAtLeast(rightSpamCommitPx * 1.6f)
                val rightNext = (curOffset + dragDeltaX).coerceIn(0f, maxRightTravel)
                if (!tensionFired && rightNext >= rightSpamCommitPx * 0.5f) {
                    tensionFired = true
                    HapticsEngine.swipeTensionTick(context)
                }
                val newStage = if (rightNext >= rightSpamCommitPx) -1 else 0
                if (newStage != swipeStage) {
                    if (newStage == -1) {
                        HapticsEngine.stage2DeepSnoozeSnap(context)
                    } else {
                        HapticsEngine.swipeTensionTick(context)
                    }
                    swipeStage = newStage
                }
                scope.launch { offsetX.snapTo(rightNext) }
                return rightNext > 2f
            }
        }

        val maxLeftTravel = cardWidthPx.coerceAtLeast(stage2Px * 1.8f)
        val next = (curOffset + dragDeltaX).coerceIn(-maxLeftTravel, 0f)
        val absDrag = (-next).coerceAtLeast(0f)
        if (!tensionFired && absDrag >= stage1Px * 0.5f) {
            tensionFired = true
            HapticsEngine.swipeTensionTick(context)
        }
        val newStage = when {
            absDrag >= stage2Px -> 2
            absDrag >= stage1Px -> 1
            else -> 0
        }
        if (newStage != swipeStage) {
            if (newStage == 2) {
                HapticsEngine.stage2DeepSnoozeSnap(context)
            } else if (newStage == 1) {
                HapticsEngine.stage1Snap(context)
            }
            swipeStage = newStage
        }
        scope.launch { offsetX.snapTo(next) }
        return kotlin.math.abs(next) > 2f
    }

    fun commitOrResetSwipe(velocityX: Float = 0f) {
        val curX = offsetX.value
        val fastLeftDismissFlick = curX <= -stage1Px * 0.80f && velocityX <= -dismissFlickVelocityPx
        val fastRightSpamFlick = liveSpamSwipeEnabled &&
            liveSwipeAssessment.decision != SpamSwipeDecisionKind.BLOCKED_IMMUNE &&
            curX >= stage1Px * 0.90f &&
            velocityX >= dismissFlickVelocityPx

        val resolvedStage = when {
            fastLeftDismissFlick -> 2
            fastRightSpamFlick -> -1
            else -> swipeStage
        }

        when (resolvedStage) {
            -2 -> {
                swipeStage = 0
                showImmuneHint = true
                scope.launch { offsetX.animateTo(0f, waveSpring()) }
            }
            -1 -> {
                swipeStage = 0
                val assessment = liveSwipeAssessment
                if (assessment.decision == SpamSwipeDecisionKind.INSTANT_FOLD) {
                    animateSpamRightExitAndCommit(
                        singleOnly = false,
                        kind = assessment.effectiveKind,
                    )
                } else {
                    scope.launch { offsetX.animateTo(0f, waveSpring()) }
                    pendingSpamConfirm = true
                }
            }
            2 -> {
                swipeStage = 0
                if (fastLeftDismissFlick) {
                    HapticsEngine.stage2DeepSnoozeSnap(context)
                }
                animateExitAndCommit(isSnooze = false)
            }
            1 -> {
                swipeStage = 0
                scope.launch { offsetX.animateTo(0f, waveSpring()) }
                pendingSnoozePicker = true
            }
            else -> {
                swipeStage = 0
                scope.launch { offsetX.animateTo(0f, waveSpring()) }
            }
        }
    }

    val cardVisualMode = when {
        pendingSpamConfirm -> 2
        pendingSnoozePicker -> 1
        else -> 0
    }

    AnimatedVisibility(
        visible = exitPhase < 2,
        exit = shrinkVertically(
            animationSpec = tween(durationMillis = 185, easing = FastOutSlowInEasing),
            shrinkTowards = Alignment.Top,
        ) + fadeOut(tween(durationMillis = 135)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        AnimatedContent(
            targetState = cardVisualMode,
            transitionSpec = {
                (fadeIn(tween(150)) + scaleIn(initialScale = 0.96f, animationSpec = tween(150)))
                    .togetherWith(fadeOut(tween(110)) + scaleOut(targetScale = 0.96f, animationSpec = tween(110)))
                    .using(
                        SizeTransform(
                            clip = false,
                            sizeAnimationSpec = { _, _ ->
                                spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
                            },
                        ),
                    )
            },
            label = "notifCardModeMorph",
            modifier = Modifier.fillMaxWidth(),
        ) { activeMode ->
        if (activeMode == 2) {
            // Safe 6-second auto-cancel timeout: when in doubt, doing nothing returns the card untouched!
            LaunchedEffect(item.key) {
                autoSpamCancelJob = launch {
                    delay(6000L)
                    pendingSpamConfirm = false
                }
            }
            val isImmuneSingleOnly = swipeAssessment.decision == SpamSwipeDecisionKind.CONFIRM_IMMUNE_SINGLE_ONLY
            val confirmPromptText = when {
                isImmuneSingleOnly ->
                    stringResource(R.string.spam_swipe_confirm_immune_single_fmt, resolvedAppLabel)
                swipeAssessment.decision == SpamSwipeDecisionKind.CONFIRM_TRUSTED_CHANNEL && swipeAssessment.channelOpenCount >= 2 ->
                    stringResource(R.string.spam_swipe_confirm_trusted_count_fmt, swipeAssessment.channelOpenCount)
                swipeAssessment.decision == SpamSwipeDecisionKind.CONFIRM_TRUSTED_CHANNEL ->
                    stringResource(R.string.spam_swipe_confirm_trusted_app_fmt, resolvedAppLabel)
                else ->
                    stringResource(R.string.spam_swipe_confirm_generic_fmt, resolvedAppLabel)
            }
            val shortKindLabel = stringResource(swipeAssessment.effectiveKind.shortChipRes)

            Column(
                verticalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { if (it.width > 0) cardWidthPx = it.width.toFloat() }
                    .graphicsLayer {
                        translationX = offsetX.value
                        alpha = exitAlpha.value
                        scaleX = exitScale.value
                        scaleY = exitScale.value
                    }
                    .specularGlass(RoundedCornerShape(16.dp), accentTint = shieldAmber, fillAlpha = 0.74f, cornerRadiusDp = 16.dp)
                    .padding(horizontal = 12.dp, vertical = 9.5.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ShieldPrivateGlyph(size = 14.dp, color = shieldAmber)
                    Text(
                        text = confirmPromptText,
                        color = primaryText,
                        fontSize = 12.3.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(primaryText.copy(alpha = 0.08f))
                            .clickable(enabled = exitPhase == 0) {
                                autoSpamCancelJob?.cancel()
                                HapticsEngine.stage1Snap(context)
                                pendingSpamConfirm = false
                            },
                    ) {
                        VolnaCloseCrossGlyph(size = 9.dp, color = MutedFrostText)
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(primaryText.copy(alpha = 0.10f))
                            .border(0.75.dp, primaryText.copy(alpha = 0.20f), RoundedCornerShape(10.dp))
                            .clickable(enabled = exitPhase == 0) {
                                autoSpamCancelJob?.cancel()
                                HapticsEngine.stage1Snap(context)
                                animateSpamRightExitAndCommit(
                                    singleOnly = true,
                                    kind = swipeAssessment.effectiveKind,
                                )
                            }
                            .padding(horizontal = 10.dp, vertical = 5.5.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.spam_swipe_only_this_btn),
                            color = primaryText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    if (!isImmuneSingleOnly) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(shieldAmber.copy(alpha = 0.22f))
                                .border(0.8.dp, shieldAmber.copy(alpha = 0.52f), RoundedCornerShape(10.dp))
                                .clickable(enabled = exitPhase == 0) {
                                    autoSpamCancelJob?.cancel()
                                    HapticsEngine.stage1Snap(context)
                                    animateSpamRightExitAndCommit(
                                        singleOnly = false,
                                        kind = swipeAssessment.effectiveKind,
                                    )
                                }
                                .padding(horizontal = 10.dp, vertical = 5.5.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.spam_swipe_all_kind_fmt, shortKindLabel),
                                color = shieldAmber,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        } else if (activeMode == 1) {
            // Quick Snooze Duration Bar (15 мин / 1 ч / Вечером + Отмена ×)
            LaunchedEffect(item.key) {
                autoSnoozeJob = launch {
                    delay(4000L)
                    animateExitAndCommit(isSnooze = true, snoozeDurationMs = LauncherNotificationHub.SNOOZE_1_HOUR_MS)
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { if (it.width > 0) cardWidthPx = it.width.toFloat() }
                    .graphicsLayer {
                        translationX = offsetX.value
                        alpha = exitAlpha.value
                        scaleX = exitScale.value
                        scaleY = exitScale.value
                    }
                    .specularGlass(RoundedCornerShape(16.dp), accentTint = Color(0xFFFFB74D), fillAlpha = 0.74f, cornerRadiusDp = 16.dp)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
            ) {
                ClockSnoozeGlyph(size = 15.dp, color = Color(0xFFFFCC80))
                listOf(
                    stringResource(R.string.snooze_15m) to LauncherNotificationHub.SNOOZE_15_MIN_MS,
                    stringResource(R.string.snooze_1h) to LauncherNotificationHub.SNOOZE_1_HOUR_MS,
                    stringResource(R.string.snooze_evening) to LauncherNotificationHub.durationUntilEveningMs(),
                ).forEach { (label, durationMs) ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFFFB74D).copy(alpha = 0.22f))
                            .clickable(enabled = exitPhase == 0) {
                                autoSnoozeJob?.cancel()
                                HapticsEngine.stage1Snap(context)
                                animateExitAndCommit(isSnooze = true, snoozeDurationMs = durationMs)
                            }
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                    ) {
                        Text(label, color = primaryText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                    }
                }
                Spacer(Modifier.weight(1f))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(primaryText.copy(alpha = 0.08f))
                        .clickable(enabled = exitPhase == 0) {
                            autoSnoozeJob?.cancel()
                            HapticsEngine.stage1Snap(context)
                            pendingSnoozePicker = false
                        },
                ) {
                    VolnaCloseCrossGlyph(size = 9.dp, color = MutedFrostText)
                }
            }
        } else {
            // IMPORTANT: Attach `swipeGestureModifier` onto the stationary outer `Box` (BEFORE `graphicsLayer { translationX }`)!
            // Attaching pointerInput after `translationX` shifted the local pointer coordinate frame on every drag step,
            // creating an alternating +/- frame feedback loop that caused jitter and prevented full left-swipe from reaching Stage 2!
            val swipeGestureModifier = Modifier.pointerInput(item.key) {
                val slop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startPos = down.position
                    var lastX = startPos.x
                    var lockedHorizontal = false
                    val velocityTracker = VelocityTracker()
                    velocityTracker.addPosition(down.uptimeMillis, down.position)
                    try {
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ptr = ev.changes.firstOrNull { it.id == down.id } ?: break
                            velocityTracker.addPosition(ptr.uptimeMillis, ptr.position)
                            if (!ptr.pressed) {
                                if (lockedHorizontal) ptr.consume()
                                break
                            }
                            if (!lockedHorizontal) {
                                if (ptr.isConsumed) break
                                val totalDx = ptr.position.x - startPos.x
                                val totalDy = ptr.position.y - startPos.y
                                val absDx = kotlin.math.abs(totalDx)
                                val absDy = kotlin.math.abs(totalDy)
                                if (absDy > slop * 0.78f && absDy >= absDx) {
                                    break
                                }
                                if (absDx > slop * 0.55f && absDx > absDy * 1.15f) {
                                    lockedHorizontal = true
                                    tensionFired = false
                                    swipeStage = 0
                                    holdUnlocked = true
                                    onSwipeLockChanged?.invoke(true)
                                    lastX = ptr.position.x
                                    ptr.consume()
                                    applyHorizontalStep(totalDx)
                                }
                            } else {
                                val dx = ptr.position.x - lastX
                                lastX = ptr.position.x
                                ptr.consume()
                                applyHorizontalStep(dx)
                            }
                        }
                    } finally {
                        val wasLocked = lockedHorizontal
                        holdUnlocked = false
                        if (wasLocked) {
                            onSwipeLockChanged?.invoke(false)
                        }
                    }
                    if (lockedHorizontal) {
                        val vx = velocityTracker.calculateVelocity().x
                        commitOrResetSwipe(velocityX = vx)
                    } else if (offsetX.value != 0f && exitPhase == 0) {
                        scope.launch { offsetX.animateTo(0f, waveSpring()) }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { if (it.width > 0) cardWidthPx = it.width.toFloat() }
                    .then(swipeGestureModifier),
            ) {
                // Right-Swipe Background Cue: Spam Shield (amber) vs Hard-Safety Call/Alarm (cyan)
                if (offsetX.value > 6f) {
                    val isImmuneGuard = swipeAssessment.decision == SpamSwipeDecisionKind.BLOCKED_IMMUNE
                    val isSpamArmed = !isImmuneGuard && (swipeStage == -1 || exitPhase != 0)
                    val cueTint = if (isImmuneGuard) accent else shieldAmber
                    val revealProg = (offsetX.value / rightSpamCommitPx).coerceIn(0f, 1f)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 6.dp)
                            .graphicsLayer {
                                val sc = 0.88f + 0.12f * revealProg
                                scaleX = sc
                                scaleY = sc
                                alpha = ((offsetX.value - 6f) / (rightSpamCommitPx * 0.45f)).coerceIn(0f, 1f) * exitAlpha.value
                            }
                            .clip(RoundedCornerShape(50))
                            .background(cueTint.copy(alpha = if (isSpamArmed || isImmuneGuard) 0.24f else 0.13f))
                            .border(
                                0.85.dp,
                                cueTint.copy(alpha = if (isSpamArmed || isImmuneGuard) 0.65f else 0.34f),
                                RoundedCornerShape(50),
                            )
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        ShieldPrivateGlyph(size = 13.5.dp, color = cueTint)
                        Text(
                            text = stringResource(
                                if (isImmuneGuard) R.string.spam_swipe_immune_cue else R.string.spam_swipe_cue,
                            ),
                            color = if (isSpamArmed || isImmuneGuard) cueTint else MutedFrostText,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }

                // Left-Swipe Background Cue: Stage 1 (Half swipe = Clock / Snooze) vs Stage 2 (Full swipe = Check / Dismiss)
                if (offsetX.value < -6f) {
                    val absLeft = -offsetX.value
                    val isDismissFullStage = swipeStage >= 2 || exitPhase != 0
                    val isSnoozeHalfStage = swipeStage == 1
                    val leftProg = (absLeft / stage2Px).coerceIn(0f, 1f)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 10.dp)
                            .graphicsLayer {
                                val sc = 0.88f + 0.12f * leftProg
                                scaleX = sc
                                scaleY = sc
                                alpha = ((absLeft - 6f) / (stage1Px * 0.55f)).coerceIn(0f, 1f) * exitAlpha.value
                            },
                    ) {
                        if (isDismissFullStage) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(accent.copy(alpha = 0.22f))
                                    .border(0.85.dp, accent.copy(alpha = 0.54f), RoundedCornerShape(50))
                                    .padding(horizontal = 11.dp, vertical = 5.5.dp),
                            ) {
                                CheckVectorGlyph(size = 16.dp, color = accent)
                            }
                        } else {
                            val snoozeTint = if (isSnoozeHalfStage) Color(0xFFFFB74D) else MutedFrostText
                            ClockSnoozeGlyph(size = 17.dp, color = snoozeTint)
                            if (isSnoozeHalfStage) {
                                Text(
                                    text = stringResource(R.string.snooze_1h),
                                    color = snoozeTint,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }

        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    val ep = enterProgress.value
                    val curX = offsetX.value
                    translationX = curX
                    translationY = (1f - ep) * enterRisePx
                    val lift = (if (holdUnlocked) 1.012f else 1f) * exitScale.value * (0.97f + 0.03f * ep)
                    scaleX = lift
                    scaleY = lift
                    val dragEdgeFade = if (exitPhase == 0 && cardWidthPx > 1f) {
                        1f - (kotlin.math.abs(curX) / (cardWidthPx * 1.15f)).coerceIn(0f, 1f) * 0.26f
                    } else {
                        1f
                    }
                    alpha = (exitAlpha.value * ep * dragEdgeFade).coerceIn(0f, 1f)
                }
                .specularGlass(RoundedCornerShape(16.dp), accentTint = accent, fillAlpha = 0.68f, cornerRadiusDp = 16.dp)
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                )
                .clickable {
                    HapticsEngine.stage1Snap(context)
                    VolnaSpamShieldEngine.recordNotificationOpened(context, item)
                    LauncherNotificationHub.fireNotificationClick(
                        context = context,
                        intent = item.contentIntent,
                        notificationKey = item.key,
                        autoCancel = item.autoCancel,
                        fallbackPackage = item.packageName,
                        shortcutId = item.shortcutId,
                        userHandle = item.userHandle,
                    )
                }
                .padding(11.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (item.title.isNotEmpty()) {
                    Text(
                        text = item.title,
                        color = primaryText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                Text(
                    text = timeStr,
                    color = MutedFrostText,
                    fontSize = 11.sp,
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (showChannelQuickStrip) accent.copy(alpha = 0.22f) else primaryText.copy(alpha = 0.065f))
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            showChannelQuickStrip = !showChannelQuickStrip
                        },
                ) {
                    SlidersVectorGlyph(size = 11.dp, color = if (showChannelQuickStrip) accent else MutedFrostText)
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(primaryText.copy(alpha = 0.065f))
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            pendingSnoozePicker = true
                        },
                ) {
                    ClockSnoozeGlyph(size = 11.5.dp, color = MutedFrostText)
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(primaryText.copy(alpha = 0.065f))
                        .clickable(enabled = exitPhase == 0) {
                            HapticsEngine.stage1Snap(context)
                            animateExitAndCommit(isSnooze = false)
                        },
                ) {
                    VolnaCloseCrossGlyph(size = 8.5.dp, color = MutedFrostText)
                }
            }

            if (item.text.isNotEmpty()) {
                Text(
                    text = item.text,
                    color = primaryText.copy(alpha = 0.90f),
                    fontSize = 13.sp,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (showImmuneHint) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp))
                        .background(accent.copy(alpha = 0.13f))
                        .padding(horizontal = 8.dp, vertical = 4.5.dp),
                ) {
                    ShieldPrivateGlyph(size = 11.5.dp, color = accent)
                    Text(
                        text = stringResource(R.string.spam_swipe_immune_hint),
                        color = accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (showChannelQuickStrip) {
                val curState by WaveStateRepository.state.collectAsState()
                val liveEval = remember(item, curState.appSpamFilterModes, curState.allowedSpamTypeRules, curState.forcedSpamTypeRules) {
                    VolnaSpamShieldEngine.evaluate(item, curState)
                }
                val effectiveKind = if (liveEval.kind == VolnaSpamKind.MANUAL_RULE) VolnaSpamKind.BULK_DIGEST else liveEval.kind
                val shortKindLabel = stringResource(effectiveKind.shortChipRes)
                val shieldAmber = Color(0xFFF59E0B)
                val pushedToast = stringResource(R.string.spam_pushed_toast_fmt, shortKindLabel)

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (!liveEval.isImmune) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(shieldAmber.copy(alpha = 0.18f))
                                .border(0.75.dp, shieldAmber.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                .clickable {
                                    HapticsEngine.stage1Snap(context)
                                    showChannelQuickStrip = false
                                    VolnaSpamShieldEngine.pushTypeToSpam(
                                        context = context,
                                        packageName = item.packageName,
                                        kind = effectiveKind,
                                        sampleItem = item,
                                    )
                                    Toast.makeText(context, pushedToast, Toast.LENGTH_SHORT).show()
                                }
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.spam_push_type_fmt, shortKindLabel),
                                color = shieldAmber,
                                fontSize = 11.3.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(primaryText.copy(alpha = 0.08f))
                            .border(0.7.dp, primaryText.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                            .clickable {
                                HapticsEngine.stage1Snap(context)
                                showChannelQuickStrip = false
                                VolnaSpamShieldEngine.setAppMode(
                                    context = context,
                                    packageName = item.packageName,
                                    mode = AppSpamFilterMode.SPAM_ALL,
                                )
                                Toast.makeText(context, pushedToast, Toast.LENGTH_SHORT).show()
                            }
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.spam_push_all_app_btn),
                            color = primaryText.copy(alpha = 0.90f),
                            fontSize = 11.3.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(accent.copy(alpha = 0.15f))
                            .border(0.7.dp, accent.copy(alpha = 0.38f), RoundedCornerShape(10.dp))
                            .clickable {
                                HapticsEngine.stage1Snap(context)
                                showChannelQuickStrip = false
                                LauncherNotificationHub.openChannelOrAppSettings(
                                    context = context,
                                    packageName = item.packageName,
                                    channelId = item.channelId,
                                )
                            }
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.spam_os_channel_short_btn),
                            color = accent,
                            fontSize = 11.3.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }

            if (item.actions.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    item.actions.forEach { act ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(accent.copy(alpha = 0.16f))
                                .clickable {
                                    HapticsEngine.stage1Snap(context)
                                    if (act.supportsInlineReply) {
                                        activeReplyAction = if (activeReplyAction == act) null else act
                                    } else {
                                        LauncherNotificationHub.fireActionClick(context, act.actionIntent, notificationKey = item.key, actionTitle = act.title)
                                    }
                                }
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = act.title,
                                color = primaryText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }

            // Inline RemoteInput Quick Reply directly inside the notification card!
            activeReplyAction?.let { replyAct ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(primaryText.copy(alpha = 0.07f))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                ) {
                    BasicTextField(
                        value = replyDraft,
                        onValueChange = { replyDraft = it },
                        singleLine = true,
                        textStyle = TextStyle(color = primaryText, fontSize = 13.sp),
                        cursorBrush = SolidColor(accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (LauncherNotificationHub.sendInlineReply(context, replyAct, replyDraft, notificationKey = item.key)) {
                                    HapticsEngine.stage1Snap(context)
                                    replyDraft = ""
                                    activeReplyAction = null
                                }
                            },
                        ),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            Box {
                                if (replyDraft.isEmpty()) {
                                    Text(stringResource(R.string.reply_placeholder), color = MutedFrostText, fontSize = 13.sp)
                                }
                                inner()
                            }
                        },
                    )
                    Text(
                        text = stringResource(R.string.send_reply),
                        color = accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable {
                            if (LauncherNotificationHub.sendInlineReply(context, replyAct, replyDraft, notificationKey = item.key)) {
                                HapticsEngine.stage1Snap(context)
                                replyDraft = ""
                                activeReplyAction = null
                            }
                        },
                    )
                }
            }
        }
            }
        }
        }
    }
}

/**
 * Inline Mini-Folder Row (groups 2–5 apps into an expandable frosted sub-card right inside Favorites).
 * Preserves `folder-<name>` test tag.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WaveInlineFolderRow(
    folder: InlineFolderState,
    resolvedApps: List<AppEntry>,
    customNames: Map<String, String>,
    mindfulApps: Set<String>,
    notificationsByPkg: Map<String, List<InlineNotificationItem>>,
    rowDensity: Float,
    iconSizeDp: Int,
    accent: Color,
    onLongPressApp: (AppEntry) -> Unit,
    onOpenPopupWidget: (String, PopupWidgetBinding) -> Unit,
    onTriggerQuickNote: () -> Unit,
    spamByPkg: Map<String, List<ClassifiedSpamNotification>> = emptyMap(),
) {
    if (resolvedApps.isEmpty()) return
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    var expanded by remember(folder.id) { mutableStateOf(false) }
    var reorderingTop3 by remember(folder.id) { mutableStateOf(false) }
    val chevronDeg by animateFloatAsState(
        targetValue = if (expanded) 90f else 0f,
        animationSpec = waveSpring(dampingRatio = 0.78f, stiffness = 520f),
        label = "waveFolderChevronRot",
    )
    val swipeOffset = remember { Animatable(0f) }
    val rightCommitPx = with(density) { 68.dp.toPx() }
    val totalNotifs = remember(resolvedApps, notificationsByPkg) {
        resolvedApps.sumOf { notificationsByPkg[it.packageName]?.size ?: 0 }
    }
    val heroApps = remember(resolvedApps) { resolvedApps.take(3) }

    fun persistFolderAppOrder(nextPkgs: List<String>) {
        val clean = nextPkgs.distinct()
        WaveStateRepository.update(context) { st ->
            val idx = st.inlineFolders.indexOfFirst {
                it.id == folder.id || it.name.equals(folder.name, ignoreCase = true)
            }
            val nextList = if (idx >= 0) {
                st.inlineFolders.mapIndexed { i, item ->
                    if (i == idx) item.copy(apps = clean) else item
                }
            } else {
                st.inlineFolders + folder.copy(apps = clean)
            }
            st.copy(inlineFolders = nextList)
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { translationX = swipeOffset.value }
                .clip(RoundedCornerShape(16.dp))
                .pointerInput(folder.popupWidget, folder.secondaryAction) {
                    if (folder.popupWidget == null && folder.secondaryAction == null) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            val triggered = swipeOffset.value >= rightCommitPx
                            scope.launch { swipeOffset.animateTo(0f, waveSpring()) }
                            if (triggered) {
                                HapticsEngine.stage1Snap(context)
                                when {
                                    folder.popupWidget != null -> onOpenPopupWidget(folder.name, folder.popupWidget)
                                    folder.secondaryAction != null -> executeBoundSecondaryAction(
                                        context,
                                        resolvedApps.first(),
                                        folder.secondaryAction,
                                        onTriggerQuickNote,
                                    )
                                }
                            }
                        },
                        onDragCancel = { scope.launch { swipeOffset.animateTo(0f, waveSpring()) } },
                    ) { change, amount ->
                        val next = (swipeOffset.value + amount * 0.72f).coerceIn(0f, rightCommitPx * 1.4f)
                        if (next > 4f) change.consume()
                        scope.launch { swipeOffset.snapTo(next) }
                    }
                }
                .clickable {
                    HapticsEngine.stage1Snap(context)
                    expanded = !expanded
                    if (!expanded) reorderingTop3 = false
                }
                .padding(start = 8.dp, end = 10.dp, top = (7.5f * rowDensity).dp, bottom = (7.5f * rowDensity).dp)
                .testTag("folder-${folder.name}"),
        ) {
            // Left: Compact 2x2 Mini-Icon Cluster + Folder Title + Notification Count
            val boxSize = (iconSizeDp.coerceIn(36, 50) * rowDensity).toInt()
            val miniPx = with(density) { (boxSize / 2 - 3).coerceAtLeast(13).dp.roundToPx() }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(boxSize.dp)
                    .specularGlass(RoundedCornerShape(14.dp), accentTint = accent, fillAlpha = 0.56f, cornerRadiusDp = 14.dp)
                    .padding(4.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    resolvedApps.take(4).chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            pair.forEach { app ->
                                val bmp = rememberAppIcon(app, miniPx)
                                Box(Modifier.size(((boxSize - 10) / 2).dp).clip(RoundedCornerShape(5.dp))) {
                                    bmp?.let { Image(it, contentDescription = null, modifier = Modifier.fillMaxSize()) }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = folder.name,
                        color = primaryText,
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (resolvedApps.size > 3) {
                        Text(
                            text = "${resolvedApps.size}",
                            color = MutedFrostText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(primaryText.copy(alpha = 0.07f))
                                .padding(horizontal = 6.dp, vertical = 1.dp),
                        )
                    }
                }
            }

            if (totalNotifs > 0) {
                Spacer(Modifier.width(6.dp))
                VolnaFrostedCountBadge(
                    count = totalNotifs,
                    expanded = expanded,
                    accent = accent,
                    primaryText = primaryText,
                )
            }

            // Right (Ergonomic Thumb Zone): 3 Direct-Launch Priority App Icons!
            if (heroApps.isNotEmpty()) {
                Spacer(Modifier.width(8.dp))
                val quickDp = (34f * rowDensity.coerceIn(0.88f, 1.08f)).dp
                val quickPx = with(density) { quickDp.roundToPx() }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .specularGlass(
                            shape = RoundedCornerShape(14.dp),
                            accentTint = accent,
                            fillAlpha = 0.42f,
                            cornerRadiusDp = 14.dp,
                        )
                        .padding(horizontal = 5.dp, vertical = 4.dp),
                ) {
                    heroApps.forEach { heroApp ->
                        val qInteraction = remember(heroApp.key) { MutableInteractionSource() }
                        val qPressed by qInteraction.collectIsPressedAsState()
                        val qScale by animateFloatAsState(
                            targetValue = if (qPressed) 0.85f else 1f,
                            animationSpec = waveSpring(stiffness = 720f, dampingRatio = 0.68f),
                            label = "waveQuickHeroScale",
                        )
                        val heroBmp = rememberAppIcon(heroApp, quickPx)
                        val heroNotifs = notificationsByPkg[heroApp.packageName]?.isNotEmpty() == true
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(quickDp)
                                .graphicsLayer {
                                    scaleX = qScale
                                    scaleY = qScale
                                }
                                .adaptiveIconJewelFrame(RoundedCornerShape(10.dp), accent)
                                .combinedClickable(
                                    interactionSource = qInteraction,
                                    indication = null,
                                    onClick = {
                                        HapticsEngine.stage1Snap(context)
                                        openApp(context, heroApp)
                                    },
                                    onLongClick = {
                                        HapticsEngine.stage1Snap(context)
                                        onLongPressApp(heroApp)
                                    },
                                )
                                .testTag("wave-folder-quick-${heroApp.packageName}"),
                        ) {
                            heroBmp?.let {
                                Image(
                                    bitmap = it,
                                    contentDescription = customNames[heroApp.packageName] ?: heroApp.label,
                                    modifier = Modifier.matchParentSize(),
                                )
                            }
                            if (heroNotifs) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(8.5.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                        .border(1.dp, Color.White.copy(alpha = 0.85f), CircleShape),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier.graphicsLayer { rotationZ = chevronDeg },
            ) {
                ChevronRightGlyph(size = 13.dp, color = if (expanded) accent else MutedFrostText)
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(waveSpring()) + expandVertically(waveSpring()),
            exit = fadeOut(waveSpring()) + shrinkVertically(waveSpring()),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 6.dp, bottom = 8.dp)
                    .specularGlass(RoundedCornerShape(18.dp), accentTint = accent, fillAlpha = 0.54f, cornerRadiusDp = 18.dp)
                    .padding(vertical = 6.dp, horizontal = 6.dp)
                    .testTag("open-folder"),
            ) {
                if (resolvedApps.size > 1) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = folder.name,
                            color = MutedFrostText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (reorderingTop3) accent.copy(alpha = 0.20f) else primaryText.copy(alpha = 0.07f))
                                .border(
                                    0.75.dp,
                                    if (reorderingTop3) accent.copy(alpha = 0.55f) else primaryText.copy(alpha = 0.14f),
                                    RoundedCornerShape(50),
                                )
                                .clickable {
                                    HapticsEngine.stage1Snap(context)
                                    reorderingTop3 = !reorderingTop3
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = if (reorderingTop3) {
                                    androidx.compose.ui.res.stringResource(studio.alot.volna.launcher.R.string.done)
                                } else {
                                    "↑↓ " + androidx.compose.ui.res.stringResource(studio.alot.volna.launcher.R.string.folder_reorder_top3_btn)
                                },
                                color = if (reorderingTop3) accent else primaryText,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                resolvedApps.forEachIndexed { appIdx, app ->
                    key(app.key) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (reorderingTop3) {
                                val isTop3 = appIdx < 3
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .padding(start = 6.dp)
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(if (isTop3) accent.copy(alpha = 0.22f) else primaryText.copy(alpha = 0.07f)),
                                ) {
                                    Text(
                                        text = "${appIdx + 1}",
                                        color = if (isTop3) accent else MutedFrostText,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                WaveFavoriteAppRow(
                                    app = app,
                                    displayLabel = customNames[app.packageName] ?: app.label,
                                    isMindful = app.packageName in mindfulApps,
                                    rowDensity = rowDensity * 0.92f,
                                    iconSizeDp = (iconSizeDp * 0.88f).toInt(),
                                    notifications = notificationsByPkg[app.packageName].orEmpty(),
                                    hasNotificationDot = notificationsByPkg[app.packageName]?.isNotEmpty() == true,
                                    popupBinding = null,
                                    secondaryAction = null,
                                    accent = accent,
                                    onLongPressApp = onLongPressApp,
                                    onOpenPopupWidget = onOpenPopupWidget,
                                    onTriggerQuickNote = onTriggerQuickNote,
                                    hiddenSpamItems = spamByPkg[app.packageName].orEmpty(),
                                )
                            }
                            if (reorderingTop3) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(end = 6.dp),
                                ) {
                                    val canUp = appIdx > 0
                                    val canDown = appIdx < resolvedApps.lastIndex
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(primaryText.copy(alpha = if (canUp) 0.09f else 0.03f))
                                            .clickable(enabled = canUp) {
                                                HapticsEngine.stage1Snap(context)
                                                val pkgs = resolvedApps.map { it.packageName }.toMutableList()
                                                val tmp = pkgs[appIdx - 1]
                                                pkgs[appIdx - 1] = pkgs[appIdx]
                                                pkgs[appIdx] = tmp
                                                persistFolderAppOrder(pkgs)
                                            },
                                    ) {
                                        Text(
                                            text = "↑",
                                            color = if (canUp) primaryText else MutedFrostText.copy(alpha = 0.35f),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(primaryText.copy(alpha = if (canDown) 0.09f else 0.03f))
                                            .clickable(enabled = canDown) {
                                                HapticsEngine.stage1Snap(context)
                                                val pkgs = resolvedApps.map { it.packageName }.toMutableList()
                                                val tmp = pkgs[appIdx + 1]
                                                pkgs[appIdx + 1] = pkgs[appIdx]
                                                pkgs[appIdx] = tmp
                                                persistFolderAppOrder(pkgs)
                                            },
                                    ) {
                                        Text(
                                            text = "↓",
                                            color = if (canDown) primaryText else MutedFrostText.copy(alpha = 0.35f),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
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

/**
 * Floating Frosted Pop-up Widget Card triggered by right-swiping a bound Favorite row or folder.
 * Tap outside to dismiss.
 */
@Composable
fun WavePopupWidgetModal(
    title: String,
    binding: PopupWidgetBinding,
    accent: Color,
    onDismiss: () -> Unit,
) {
    studio.alot.volna.launcher.theme.VolnaGlassDialog(
        onDismissRequest = onDismiss,
        accent = accent,
        cardModifier = Modifier.testTag("popup-widget-overlay"),
    ) {
        studio.alot.volna.launcher.theme.VolnaDialogHeader(
            title = title,
            accent = accent,
            onClose = onDismiss,
        )
        HostedAppWidgetSlot(
            slot = binding.slotId,
            spec = binding.providerHint,
            explicitHeightDp = binding.heightDp,
            fillsArea = false,
        )
    }
}

internal fun executeBoundSecondaryAction(
    context: android.content.Context,
    app: AppEntry,
    action: BoundSecondaryAction,
    onTriggerQuickNote: () -> Unit,
) {
    when (action.type) {
        "shortcut" -> {
            kotlinx.coroutines.CoroutineScope(Dispatchers.Main).launch {
                val matched = withContext(Dispatchers.IO) {
                    Shortcuts.forApp(context, app, max = 10).firstOrNull { it.id == action.shortcutId }
                }
                if (matched != null) Shortcuts.start(context, matched) else openApp(context, app)
            }
        }
        "private_tab" -> ExternalRouters.openUrlAnonymously(context, "https://www.google.com/?hl=ru")
        "quick_note" -> onTriggerQuickNote()
        else -> openApp(context, app)
    }
}

/**
 * Compact 1-Line Calm Digest Pill shown whenever notifications pile up (`NotificationOverloadReport.isOverloaded`),
 * preventing the Home Screen from turning into a stressful notification dump while giving 1-tap access
 * to expand/peek or surgically mute spam channels!
 */
@Composable
fun VolnaCalmNotificationDigestBar(
    hiddenCount: Int,
    hasShownPriorityCardAbove: Boolean,
    expanded: Boolean,
    accent: Color,
    onToggleExpand: () -> Unit,
    onOpenDetox: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()
    val summaryText = if (hasShownPriorityCardAbove) {
        stringResource(R.string.notif_calm_digest_bg_fmt, hiddenCount)
    } else {
        stringResource(R.string.notif_calm_digest_collapsed_fmt, hiddenCount)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .specularGlass(RoundedCornerShape(18.dp), accentTint = accent, fillAlpha = 0.58f, cornerRadiusDp = 18.dp)
            .clickable {
                HapticsEngine.stage1Snap(context)
                onToggleExpand()
            }
            .padding(start = 12.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
    ) {
        SlidersVectorGlyph(size = 13.dp, color = accent)
        Text(
            text = summaryText,
            color = primaryText.copy(alpha = 0.90f),
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(accent.copy(alpha = 0.18f))
                .border(0.8.dp, accent.copy(alpha = 0.48f), RoundedCornerShape(50))
                .clickable {
                    HapticsEngine.stage1Snap(context)
                    onOpenDetox()
                }
                .padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
            Text(
                text = stringResource(R.string.notif_detox_action_chip),
                color = accent,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
            )
        }
        ChevronRightGlyph(
            size = 11.dp,
            color = if (expanded) accent else MutedFrostText,
        )
    }
}

private enum class NotifChannelFilterTab {
    SPAM,
    RULES,
    ALL,
    PRIORITY,
    PROMO,
    HIDDEN,
}

/**
 * High-Density Specular-Glass Notification & Channel Priority Studio (`b125`):
 * - Fits 5–6 channels simultaneously with ultra-compact 26dp inline controls (`★ Важное | Обычное | Скрыть | ⚙ | Отложить | ×`),
 * - Includes active notification channels AND saved `★ Важные` / `Скрытые` rules even when idle,
 * - Provides plain-Russian collapsible mode descriptions (`? Как работают режимы`) & screen behavior options,
 * - Uses smooth optical `BlendMode.DstIn` top/bottom scroll dissolve + live frosted scrollbar.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VolnaNotificationDetoxDialog(
    report: NotificationOverloadReport,
    allApps: List<AppEntry>,
    waveState: WaveLauncherState,
    accent: Color,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val primaryText = adaptivePrimaryTextColor()
    val iconPx = remember(density) { with(density) { 30.dp.roundToPx() } }
    val appByPkg = remember(allApps) { allApps.distinctBy { it.packageName }.associateBy { it.packageName } }
    val warnAmber = Color(0xFFF59E0B)
    val snoozeAmber = Color(0xFFFFB74D)

    val liveRawNotifs by LauncherNotificationHub.byPackage.collectAsState()
    val liveSpamPartition = rememberVolnaPartitionedNotifications(liveRawNotifs, waveState)
    val spamRulePkgs = remember(
        liveSpamPartition.spamByPkg,
        waveState.appSpamFilterModes,
        waveState.allowedSpamTypeRules,
        waveState.forcedSpamTypeRules,
    ) {
        buildSet {
            addAll(liveSpamPartition.spamByPkg.keys)
            addAll(waveState.appSpamFilterModes.keys)
            waveState.allowedSpamTypeRules.forEach { add(it.substringBefore('|')) }
            waveState.forcedSpamTypeRules.forEach { add(it.substringBefore('|')) }
        }.filter { it.isNotBlank() }.sorted()
    }

    var expandedChannels by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showHelpGuide by remember { mutableStateOf(false) }
    var showScreenOptions by remember { mutableStateOf(false) }
    var activeFilter by remember {
        mutableStateOf(
            if (liveSpamPartition.totalSpamCount > 0) NotifChannelFilterTab.SPAM else NotifChannelFilterTab.ALL,
        )
    }

    // Combine live active channels with saved Priority / Hidden channel rules so rules remain editable even at 0 unread!
    val allEntries = remember(
        report.offenders,
        waveState.priorityNotificationChannels,
        waveState.mutedNotificationChannels,
        waveState.mutedBottomNotificationPackages,
    ) {
        val list = ArrayList<NoisyChannelOffender>(report.offenders.size + 8)
        val seenKeys = HashSet<String>()
        val seenPackagesWithAnyRule = HashSet<String>()

        for (off in report.offenders) {
            list.add(off)
            seenKeys.add(off.channelKey)
            seenPackagesWithAnyRule.add(off.packageName)
        }

        val savedRuleKeys = buildSet {
            addAll(waveState.priorityNotificationChannels)
            addAll(waveState.mutedNotificationChannels)
            waveState.mutedBottomNotificationPackages.forEach { pkg ->
                if (pkg !in seenPackagesWithAnyRule) {
                    add(NotificationOverloadAnalyzer.buildChannelKey(pkg, ""))
                }
            }
        }

        for (rawKey in savedRuleKeys) {
            val pkg = rawKey.substringBefore('|').trim()
            val chId = rawKey.substringAfter('|', "").trim()
            if (pkg.isEmpty()) continue
            val normKey = NotificationOverloadAnalyzer.buildChannelKey(pkg, chId)
            if (normKey in seenKeys) continue
            if (chId.isEmpty() && list.any { it.packageName == pkg }) continue
            seenKeys.add(normKey)
            list.add(
                NoisyChannelOffender(
                    packageName = pkg,
                    channelId = chId,
                    channelKey = normKey,
                    channelName = chId,
                    sampleTitle = "",
                    count = 0,
                    isLikelyPromoOrBulk = false,
                    isUserPriority = NotificationOverloadAnalyzer.isChannelPriority(
                        pkg,
                        chId,
                        waveState.priorityNotificationChannels,
                    ),
                    dismissableKeys = emptyList(),
                    items = emptyList(),
                ),
            )
        }
        list
    }

    // Studio stays open even at 0 active notifications so users can configure spam rules & modes anytime!

    fun isEntryPriority(off: NoisyChannelOffender): Boolean =
        NotificationOverloadAnalyzer.isChannelPriority(
            packageName = off.packageName,
            channelId = off.channelId,
            priorityChannels = waveState.priorityNotificationChannels,
        )

    fun isEntryHidden(off: NoisyChannelOffender, prio: Boolean): Boolean =
        !prio && NotificationOverloadAnalyzer.isChannelMuted(
            packageName = off.packageName,
            channelId = off.channelId,
            mutedPackages = waveState.mutedBottomNotificationPackages,
            mutedChannels = waveState.mutedNotificationChannels,
        )

    val prioCount = allEntries.count { isEntryPriority(it) }
    val hiddenCount = allEntries.count { off -> isEntryHidden(off, isEntryPriority(off)) }
    val promoCount = allEntries.count { off -> off.isLikelyPromoOrBulk && !isEntryPriority(off) }

    val filteredEntries = remember(
        allEntries,
        activeFilter,
        waveState.priorityNotificationChannels,
        waveState.mutedNotificationChannels,
        waveState.mutedBottomNotificationPackages,
    ) {
        allEntries.filter { off ->
            val prio = isEntryPriority(off)
            val hid = isEntryHidden(off, prio)
            when (activeFilter) {
                NotifChannelFilterTab.SPAM -> false
                NotifChannelFilterTab.RULES -> false
                NotifChannelFilterTab.ALL -> true
                NotifChannelFilterTab.PRIORITY -> prio
                NotifChannelFilterTab.PROMO -> off.isLikelyPromoOrBulk && !prio
                NotifChannelFilterTab.HIDDEN -> hid
            }
        }
    }

    val scrollState = rememberScrollState()
    var listViewportPx by remember { mutableIntStateOf(0) }
    val canScrollUp = scrollState.canScrollBackward
    val canScrollDown = scrollState.canScrollForward
    val isListScrollable = scrollState.maxValue > 8
    val topFade by animateFloatAsState(if (canScrollUp) 1f else 0f, tween(160), label = "ndTopFade")
    val botFade by animateFloatAsState(if (canScrollDown) 1f else 0f, tween(160), label = "ndBotFade")
    val topFeatherPx = remember(density) { with(density) { 20.dp.toPx() } }
    val botFeatherPx = remember(density) { with(density) { 26.dp.toPx() } }

    VolnaGlassDialog(
        onDismissRequest = onDismiss,
        accent = accent,
        maxWidth = 468.dp,
        maxHeight = 760.dp,
    ) {
        // 1. Header with total notifications + app count + circular × close button
        VolnaDialogHeader(
            title = stringResource(R.string.notif_detox_dialog_title),
            accent = accent,
            badgeText = stringResource(R.string.notif_detox_header_badge_fmt, report.totalCount, report.appCount),
            onClose = onDismiss,
        )

        // 2. Concise human Russian explanation + collapsible "? Как работают режимы" guide
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.notif_detox_dialog_subtitle),
                color = MutedFrostText,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (showHelpGuide) accent.copy(alpha = 0.22f) else primaryText.copy(alpha = 0.07f))
                    .border(
                        width = 0.8.dp,
                        color = if (showHelpGuide) accent else accent.copy(alpha = 0.32f),
                        shape = RoundedCornerShape(50),
                    )
                    .clickable {
                        HapticsEngine.stage1Snap(context)
                        showHelpGuide = !showHelpGuide
                    }
                    .padding(horizontal = 9.dp, vertical = 4.5.dp),
            ) {
                Text(
                    text = stringResource(R.string.notif_detox_help_chip),
                    color = accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    softWrap = false,
                )
            }
        }

        AnimatedVisibility(
            visible = showHelpGuide,
            enter = fadeIn(waveSpring()) + expandVertically(waveSpring()),
            exit = fadeOut(tween(130)) + shrinkVertically(waveSpring()),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.09f))
                    .border(0.8.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 11.dp, vertical = 9.dp),
            ) {
                listOf(
                    R.string.notif_detox_help_prio_desc to accent,
                    R.string.notif_detox_help_norm_desc to primaryText.copy(alpha = 0.86f),
                    R.string.notif_detox_help_hide_desc to warnAmber,
                    R.string.notif_detox_help_sys_desc to MutedFrostText,
                ).forEach { (resId, dotCol) ->
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 5.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(dotCol),
                        )
                        Text(
                            text = stringResource(resId),
                            color = primaryText.copy(alpha = 0.90f),
                            fontSize = 11.5.sp,
                            lineHeight = 15.5.sp,
                        )
                    }
                }
            }
        }

        // 3. Compact 1-Line Sweep Spam Bar (when non-priority noise exists)
        if (report.dismissableNoiseKeys.isNotEmpty()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.11f))
                    .border(0.85.dp, accent.copy(alpha = 0.34f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 11.dp, vertical = 7.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.notif_detox_noise_bar_title_fmt, report.dismissableNoiseKeys.size),
                        color = primaryText,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.notif_detox_noise_bar_sub),
                        color = MutedFrostText,
                        fontSize = 10.8.sp,
                        lineHeight = 13.5.sp,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.24f))
                        .border(0.85.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            LauncherNotificationHub.dismissMany(report.dismissableNoiseKeys)
                            Toast.makeText(context, R.string.notif_detox_swept_toast, Toast.LENGTH_SHORT).show()
                        }
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.notif_detox_noise_clear_btn),
                        color = primaryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        softWrap = false,
                    )
                }
            }
        }

        // 4. Compact Filter Chips Row (Все / ★ Важные / Рассылки / Скрытые)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            val tabs = buildList {
                add(NotifChannelFilterTab.SPAM to stringResource(R.string.spam_detox_tab_spam_fmt, liveSpamPartition.totalSpamCount))
                add(NotifChannelFilterTab.RULES to stringResource(R.string.spam_detox_tab_rules_fmt, spamRulePkgs.size))
                add(NotifChannelFilterTab.ALL to stringResource(R.string.notif_detox_filter_all_fmt, allEntries.size))
                if (prioCount > 0 || activeFilter == NotifChannelFilterTab.PRIORITY) {
                    add(NotifChannelFilterTab.PRIORITY to stringResource(R.string.notif_detox_filter_prio_fmt, prioCount))
                }
                if (promoCount > 0 || activeFilter == NotifChannelFilterTab.PROMO) {
                    add(NotifChannelFilterTab.PROMO to stringResource(R.string.notif_detox_filter_promo_fmt, promoCount))
                }
                if (hiddenCount > 0 || activeFilter == NotifChannelFilterTab.HIDDEN) {
                    add(NotifChannelFilterTab.HIDDEN to stringResource(R.string.notif_detox_filter_hidden_fmt, hiddenCount))
                }
            }
            tabs.forEach { (tab, label) ->
                val sel = activeFilter == tab
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (sel) accent.copy(alpha = 0.22f) else primaryText.copy(alpha = 0.055f))
                        .border(
                            width = if (sel) 1.1.dp else 0.7.dp,
                            color = if (sel) accent else primaryText.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(50),
                        )
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            activeFilter = tab
                        }
                        .padding(horizontal = 10.dp, vertical = 4.5.dp),
                ) {
                    Text(
                        text = label,
                        color = if (sel) accent else primaryText.copy(alpha = 0.84f),
                        fontSize = 11.3.sp,
                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                        softWrap = false,
                    )
                }
            }
        }

        // 5. High-Density Feathered Scrollable Channel List (fits 5–6 channels at once!)
        Box(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .onSizeChanged { listViewportPx = it.height },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        if (topFade > 0.01f && size.height > topFeatherPx * 2f) {
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0f to Color.Black.copy(alpha = 1f - topFade),
                                    1f to Color.Black,
                                    startY = 0f,
                                    endY = topFeatherPx,
                                ),
                                topLeft = Offset.Zero,
                                size = Size(size.width, topFeatherPx),
                                blendMode = BlendMode.DstIn,
                            )
                        }
                        if (botFade > 0.01f && size.height > botFeatherPx * 2f) {
                            val ys = size.height - botFeatherPx
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0f to Color.Black,
                                    1f to Color.Black.copy(alpha = 1f - botFade),
                                    startY = ys,
                                    endY = size.height,
                                ),
                                topLeft = Offset(0f, ys),
                                size = Size(size.width, botFeatherPx),
                                blendMode = BlendMode.DstIn,
                            )
                        }
                    },
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                        .padding(end = if (isListScrollable) 9.dp else 0.dp, top = 2.dp, bottom = 4.dp),
                ) {
                    if (activeFilter == NotifChannelFilterTab.SPAM) {
                        if (liveSpamPartition.allSpamItems.isEmpty()) {
                            Text(
                                text = stringResource(R.string.spam_empty_caught_hint),
                                color = MutedFrostText,
                                fontSize = 12.3.sp,
                                lineHeight = 16.5.sp,
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
                            )
                        } else {
                            val clearableSpamKeys = remember(liveSpamPartition.allSpamItems) {
                                liveSpamPartition.allSpamItems.map { it.item }.filterNot { it.isOngoing }.map { it.key }
                            }
                            if (clearableSpamKeys.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(warnAmber.copy(alpha = 0.16f))
                                        .border(0.75.dp, warnAmber.copy(alpha = 0.42f), RoundedCornerShape(10.dp))
                                        .clickable {
                                            HapticsEngine.stage1Snap(context)
                                            LauncherNotificationHub.dismissMany(clearableSpamKeys)
                                            Toast.makeText(context, R.string.spam_capsule_cleared_toast, Toast.LENGTH_SHORT).show()
                                        }
                                        .padding(horizontal = 11.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.spam_capsule_clear_all_fmt, clearableSpamKeys.size),
                                        color = primaryText,
                                        fontSize = 11.8.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                            liveSpamPartition.allSpamItems.take(30).forEach { classified ->
                                key(classified.item.key) {
                                    val app = appByPkg[classified.item.packageName]
                                    val appLabel = waveState.customNames[classified.item.packageName]
                                        ?: app?.label
                                        ?: classified.item.packageName.substringAfterLast('.')
                                    val bmp = app?.let { rememberAppIcon(it, iconPx) }
                                    VolnaSpamCaughtItemCard(
                                        classified = classified,
                                        appLabel = appLabel,
                                        appIcon = bmp,
                                        accent = accent,
                                    )
                                }
                            }
                        }
                    } else if (activeFilter == NotifChannelFilterTab.RULES) {
                        val candidateRuleApps = remember(spamRulePkgs, allApps, liveRawNotifs) {
                            val activePkgs = liveRawNotifs.keys.sorted()
                            (spamRulePkgs + activePkgs).distinct().take(40)
                        }
                        if (candidateRuleApps.isEmpty()) {
                            Text(
                                text = stringResource(R.string.notif_detox_empty_filter),
                                color = MutedFrostText,
                                fontSize = 12.5.sp,
                                modifier = Modifier.padding(vertical = 14.dp, horizontal = 4.dp),
                            )
                        }
                        candidateRuleApps.forEach { pkg ->
                            key(pkg) {
                            val app = appByPkg[pkg]
                            val appLabel = waveState.customNames[pkg] ?: app?.label ?: pkg.substringAfterLast('.')
                            val bmp = app?.let { rememberAppIcon(it, iconPx) }
                            val pkgAllowedTypes = remember(pkg, waveState.allowedSpamTypeRules) {
                                waveState.allowedSpamTypeRules.filter { it.startsWith("$pkg|") }
                            }
                            val pkgForcedTypes = remember(pkg, waveState.forcedSpamTypeRules) {
                                waveState.forcedSpamTypeRules.filter { it.startsWith("$pkg|") }
                            }
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .volnaTintedGlassSurface(
                                        shape = RoundedCornerShape(14.dp),
                                        cornerRadiusDp = 14.dp,
                                        tint = accent,
                                        prominent = false,
                                    )
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = null,
                                            modifier = Modifier.size(26.dp).clip(RoundedCornerShape(8.dp)),
                                        )
                                    }
                                    Text(
                                        text = appLabel,
                                        color = primaryText,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                VolnaAppSpamModeSelector(
                                    packageName = pkg,
                                    waveState = waveState,
                                    accent = accent,
                                )
                                if (pkgAllowedTypes.isNotEmpty() || pkgForcedTypes.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        pkgAllowedTypes.forEach { rk ->
                                            val parsedKind = VolnaSpamShieldEngine.parseTypeRuleKey(rk)?.second
                                            val kindText = if (parsedKind != null) stringResource(parsedKind.shortChipRes) else rk.substringAfter('|')
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .background(accent.copy(alpha = 0.16f))
                                                    .border(0.75.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(50))
                                                    .clickable {
                                                        HapticsEngine.stage1Snap(context)
                                                        WaveStateRepository.update(context) { st ->
                                                            VolnaSpamShieldEngine.applyClearSingleTypeRule(st, rk)
                                                        }
                                                    }
                                                    .padding(horizontal = 9.dp, vertical = 4.dp),
                                            ) {
                                                Text(
                                                    text = "${stringResource(R.string.spam_rule_type_allowed_fmt, kindText)} ×",
                                                    color = accent,
                                                    fontSize = 10.8.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                )
                                            }
                                        }
                                        pkgForcedTypes.forEach { rk ->
                                            val parsedKind = VolnaSpamShieldEngine.parseTypeRuleKey(rk)?.second
                                            val kindText = if (parsedKind != null) stringResource(parsedKind.shortChipRes) else rk.substringAfter('|')
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .background(warnAmber.copy(alpha = 0.16f))
                                                    .border(0.75.dp, warnAmber.copy(alpha = 0.42f), RoundedCornerShape(50))
                                                    .clickable {
                                                        HapticsEngine.stage1Snap(context)
                                                        WaveStateRepository.update(context) { st ->
                                                            VolnaSpamShieldEngine.applyClearSingleTypeRule(st, rk)
                                                        }
                                                    }
                                                    .padding(horizontal = 9.dp, vertical = 4.dp),
                                            ) {
                                                Text(
                                                    text = "${stringResource(R.string.spam_rule_type_forced_fmt, kindText)} ×",
                                                    color = warnAmber,
                                                    fontSize = 10.8.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            }
                        }
                    } else if (filteredEntries.isEmpty()) {
                        Text(
                            text = stringResource(R.string.notif_detox_empty_filter),
                            color = MutedFrostText,
                            fontSize = 12.5.sp,
                            modifier = Modifier.padding(vertical = 14.dp, horizontal = 4.dp),
                        )
                    }

                    filteredEntries.take(50).forEach { offender ->
                        val app = appByPkg[offender.packageName]
                        val appLabel = waveState.customNames[offender.packageName]
                            ?: app?.label
                            ?: offender.packageName.substringAfterLast('.')
                        val bmp = app?.let { rememberAppIcon(it, iconPx) }

                        val chKey = offender.channelKey
                        val isPriority = isEntryPriority(offender)
                        val isHidden = isEntryHidden(offender, isPriority)
                        val isNormal = !isPriority && !isHidden
                        val isExpanded = chKey in expandedChannels

                        val cleanChannel = offender.channelName.trim()
                            .takeIf { it.isNotEmpty() && !it.equals(appLabel, ignoreCase = true) }
                            .orEmpty()
                        val cleanSample = offender.sampleTitle.trim()
                        val newestTime = offender.items.firstOrNull()?.postTimeMs?.let { ts ->
                            remember(ts) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(ts)) }
                        }

                        val cardTint = when {
                            isPriority -> accent
                            isHidden -> MutedFrostText
                            offender.isLikelyPromoOrBulk -> warnAmber
                            else -> accent
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .volnaTintedGlassSurface(
                                    shape = RoundedCornerShape(15.dp),
                                    cornerRadiusDp = 15.dp,
                                    tint = cardTint,
                                    prominent = isPriority,
                                )
                                .animateContentSize(
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow,
                                    ),
                                )
                                .padding(horizontal = 10.dp, vertical = 7.5.dp),
                        ) {
                            // Top + Preview clickable header (expands individual messages & mode explanation)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        HapticsEngine.stage1Snap(context)
                                        expandedChannels = if (isExpanded) expandedChannels - chKey else expandedChannels + chKey
                                    },
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(30.dp)
                                        .adaptiveIconJewelFrame(RoundedCornerShape(9.dp), accent),
                                ) {
                                    bmp?.let {
                                        Image(
                                            bitmap = it,
                                            contentDescription = null,
                                            modifier = Modifier
                                                .matchParentSize()
                                                .graphicsLayer { alpha = if (isHidden) 0.56f else 1f },
                                        )
                                    }
                                }

                                Column(
                                    verticalArrangement = Arrangement.spacedBy(1.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        val titleWithChannel = if (cleanChannel.isNotEmpty()) {
                                            "$appLabel · $cleanChannel"
                                        } else {
                                            appLabel
                                        }
                                        Text(
                                            text = titleWithChannel,
                                            color = if (isHidden) primaryText.copy(alpha = 0.68f) else primaryText,
                                            fontSize = 13.2.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (offender.isLikelyPromoOrBulk && !isPriority) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .background(warnAmber.copy(alpha = 0.18f))
                                                    .padding(horizontal = 6.dp, vertical = 1.5.dp),
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.notif_detox_promo_badge),
                                                    color = warnAmber,
                                                    fontSize = 9.8.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    softWrap = false,
                                                )
                                            }
                                        }
                                        if (newestTime != null) {
                                            Text(
                                                text = newestTime,
                                                color = MutedFrostText,
                                                fontSize = 10.5.sp,
                                                softWrap = false,
                                            )
                                        }
                                        if (offender.count > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .background(accent.copy(alpha = if (isExpanded) 0.24f else 0.14f))
                                                    .padding(horizontal = 7.dp, vertical = 1.5.dp),
                                            ) {
                                                Text(
                                                    text = if (isExpanded) "${offender.count} ▴" else "${offender.count} ▾",
                                                    color = accent,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    softWrap = false,
                                                )
                                            }
                                        }
                                    }

                                    if (!isExpanded) {
                                        Text(
                                            text = if (cleanSample.isNotEmpty()) {
                                                cleanSample
                                            } else {
                                                stringResource(R.string.notif_detox_saved_rule_idle)
                                            },
                                            color = MutedFrostText,
                                            fontSize = 11.4.sp,
                                            lineHeight = 14.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }

                            // Slim 1-Row Compact Action Bar: [ ★ Важное | Обычное | Скрыть ] + [ ⚙ ] + [ 💤 ] + [ × ]
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(primaryText.copy(alpha = 0.05f))
                                        .padding(2.dp),
                                ) {
                                    // ★ Важное
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isPriority) accent.copy(alpha = 0.25f) else Color.Transparent)
                                            .then(
                                                if (isPriority) Modifier.border(0.8.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                                                else Modifier,
                                            )
                                            .clickable {
                                                HapticsEngine.stage1Snap(context)
                                                WaveStateRepository.update(context) { st ->
                                                    st.copy(
                                                        priorityNotificationChannels = st.priorityNotificationChannels + chKey,
                                                        mutedNotificationChannels = st.mutedNotificationChannels - chKey,
                                                        mutedBottomNotificationPackages = st.mutedBottomNotificationPackages - offender.packageName,
                                                    )
                                                }
                                            }
                                            .padding(vertical = 4.5.dp, horizontal = 3.dp),
                                    ) {
                                        Text(
                                            text = "★ ${stringResource(R.string.notif_tier_priority)}",
                                            color = if (isPriority) accent else primaryText.copy(alpha = 0.78f),
                                            fontSize = 11.sp,
                                            fontWeight = if (isPriority) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }

                                    // Обычное
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isNormal) primaryText.copy(alpha = 0.13f) else Color.Transparent)
                                            .then(
                                                if (isNormal) Modifier.border(0.8.dp, primaryText.copy(alpha = 0.22f), RoundedCornerShape(8.dp))
                                                else Modifier,
                                            )
                                            .clickable {
                                                HapticsEngine.stage1Snap(context)
                                                WaveStateRepository.update(context) { st ->
                                                    st.copy(
                                                        priorityNotificationChannels = (st.priorityNotificationChannels - chKey) - offender.packageName,
                                                        mutedNotificationChannels = st.mutedNotificationChannels - chKey,
                                                        mutedBottomNotificationPackages = st.mutedBottomNotificationPackages - offender.packageName,
                                                    )
                                                }
                                            }
                                            .padding(vertical = 4.5.dp, horizontal = 3.dp),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.notif_tier_normal),
                                            color = if (isNormal) primaryText else primaryText.copy(alpha = 0.72f),
                                            fontSize = 11.sp,
                                            fontWeight = if (isNormal) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }

                                    // Скрыть
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isHidden) warnAmber.copy(alpha = 0.18f) else Color.Transparent)
                                            .then(
                                                if (isHidden) Modifier.border(0.8.dp, warnAmber.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                                else Modifier,
                                            )
                                            .clickable {
                                                HapticsEngine.stage1Snap(context)
                                                WaveStateRepository.update(context) { st ->
                                                    val nextMutedPkgs = if (offender.channelId.isBlank()) {
                                                        st.mutedBottomNotificationPackages + offender.packageName
                                                    } else {
                                                        st.mutedBottomNotificationPackages
                                                    }
                                                    st.copy(
                                                        mutedNotificationChannels = st.mutedNotificationChannels + chKey,
                                                        mutedBottomNotificationPackages = nextMutedPkgs,
                                                        priorityNotificationChannels = (st.priorityNotificationChannels - chKey) - offender.packageName,
                                                    )
                                                }
                                            }
                                            .padding(vertical = 4.5.dp, horizontal = 3.dp),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.notif_tier_hidden),
                                            color = if (isHidden) warnAmber else primaryText.copy(alpha = 0.72f),
                                            fontSize = 11.sp,
                                            fontWeight = if (isHidden) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }

                                // Compact Android OS Channel Settings button
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(27.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(primaryText.copy(alpha = 0.06f))
                                        .border(0.7.dp, primaryText.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                                        .clickable {
                                            HapticsEngine.stage1Snap(context)
                                            LauncherNotificationHub.openChannelOrAppSettings(
                                                context = context,
                                                packageName = offender.packageName,
                                                channelId = offender.channelId,
                                            )
                                        },
                                ) {
                                    SlidersVectorGlyph(size = 12.5.dp, color = accent)
                                }

                                // Compact 1-Hour Snooze Channel button (when active notifications exist)
                                if (offender.items.isNotEmpty()) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(27.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(snoozeAmber.copy(alpha = 0.12f))
                                            .border(0.7.dp, snoozeAmber.copy(alpha = 0.30f), RoundedCornerShape(8.dp))
                                            .clickable {
                                                HapticsEngine.stage2DeepSnoozeSnap(context)
                                                LauncherNotificationHub.snoozeMany(
                                                    offender.items.map { it.key },
                                                    LauncherNotificationHub.SNOOZE_1_HOUR_MS,
                                                )
                                                Toast.makeText(
                                                    context,
                                                    R.string.notif_detox_snooze_channel_toast,
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                            },
                                    ) {
                                        ClockSnoozeGlyph(size = 12.5.dp, color = snoozeAmber)
                                    }
                                }

                                // Compact Clear Channel button
                                val clearableKeys = remember(offender.items) {
                                    offender.items.filterNot { it.isOngoing }.map { it.key }
                                }
                                if (clearableKeys.isNotEmpty()) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(27.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(primaryText.copy(alpha = 0.06f))
                                            .border(0.7.dp, primaryText.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                                            .clickable {
                                                HapticsEngine.stage1Snap(context)
                                                LauncherNotificationHub.dismissMany(clearableKeys)
                                            },
                                    ) {
                                        VolnaCloseCrossGlyph(size = 8.5.dp, color = MutedFrostText)
                                    }
                                }
                            }

                            // Expandable Inspector: Plain-Russian explanation of selected mode + full messages list + OS link
                            AnimatedVisibility(
                                visible = isExpanded,
                                enter = fadeIn(waveSpring()) + expandVertically(waveSpring()),
                                exit = fadeOut(tween(120)) + shrinkVertically(waveSpring()),
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 2.dp),
                                ) {
                                    val tierHintRes = when {
                                        isPriority -> R.string.notif_tier_priority_hint
                                        isHidden -> R.string.notif_tier_hidden_hint
                                        else -> R.string.notif_tier_normal_hint
                                    }
                                    Text(
                                        text = stringResource(tierHintRes),
                                        color = MutedFrostText,
                                        fontSize = 11.2.sp,
                                        lineHeight = 15.sp,
                                    )

                                    offender.items.take(12).forEach { notifItem ->
                                        val itemTime = remember(notifItem.postTimeMs) {
                                            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(notifItem.postTimeMs))
                                        }
                                        Row(
                                            verticalAlignment = Alignment.Top,
                                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(primaryText.copy(alpha = 0.055f))
                                                .border(0.65.dp, primaryText.copy(alpha = 0.10f), RoundedCornerShape(10.dp))
                                                .clickable {
                                                    HapticsEngine.stage1Snap(context)
                                                    onDismiss()
                                                    LauncherNotificationHub.fireNotificationClick(
                                                        context = context,
                                                        intent = notifItem.contentIntent,
                                                        notificationKey = notifItem.key,
                                                        autoCancel = notifItem.autoCancel,
                                                        fallbackPackage = notifItem.packageName,
                                                        shortcutId = notifItem.shortcutId,
                                                        userHandle = notifItem.userHandle,
                                                    )
                                                }
                                                .padding(horizontal = 9.dp, vertical = 7.dp),
                                        ) {
                                            Column(
                                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    if (notifItem.title.isNotBlank()) {
                                                        Text(
                                                            text = notifItem.title,
                                                            color = primaryText,
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f),
                                                        )
                                                    } else {
                                                        Spacer(Modifier.weight(1f))
                                                    }
                                                    Text(
                                                        text = itemTime,
                                                        color = MutedFrostText,
                                                        fontSize = 10.2.sp,
                                                        softWrap = false,
                                                    )
                                                }
                                                if (notifItem.text.isNotBlank()) {
                                                    Text(
                                                        text = notifItem.text,
                                                        color = primaryText.copy(alpha = 0.88f),
                                                        fontSize = 11.6.sp,
                                                        lineHeight = 15.sp,
                                                        maxLines = 3,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(21.dp)
                                                    .clip(CircleShape)
                                                    .background(primaryText.copy(alpha = 0.08f))
                                                    .clickable {
                                                        HapticsEngine.stage1Snap(context)
                                                        LauncherNotificationHub.dismiss(notifItem.key)
                                                    },
                                            ) {
                                                VolnaCloseCrossGlyph(size = 7.5.dp, color = MutedFrostText)
                                            }
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(primaryText.copy(alpha = 0.045f))
                                            .clickable {
                                                HapticsEngine.stage1Snap(context)
                                                LauncherNotificationHub.openChannelOrAppSettings(
                                                    context = context,
                                                    packageName = offender.packageName,
                                                    channelId = offender.channelId,
                                                )
                                            }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.notif_system_channel_link),
                                            color = accent,
                                            fontSize = 11.2.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Live Frosted Glass Scrollbar Track & Thumb
            if (isListScrollable && listViewportPx > 0) {
                Canvas(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .padding(top = 6.dp, bottom = 6.dp, end = 1.dp)
                        .width(3.dp),
                ) {
                    val trackH = size.height
                    if (trackH > 20f) {
                        val cr = CornerRadius(size.width / 2f, size.width / 2f)
                        drawRoundRect(color = primaryText.copy(alpha = 0.12f), cornerRadius = cr)
                        val totalH = (listViewportPx + scrollState.maxValue).coerceAtLeast(1)
                        val ratio = (listViewportPx.toFloat() / totalH.toFloat()).coerceIn(0.14f, 0.78f)
                        val thumbH = (trackH * ratio).coerceAtLeast(18.dp.toPx())
                        val prog = (scrollState.value.toFloat() / scrollState.maxValue.coerceAtLeast(1).toFloat())
                            .coerceIn(0f, 1f)
                        drawRoundRect(
                            color = accent.copy(alpha = 0.85f),
                            topLeft = Offset(0f, (trackH - thumbH) * prog),
                            size = Size(size.width, thumbH),
                            cornerRadius = cr,
                        )
                    }
                }
            }
        }

        // 6. Compact Expandable "Настройки показа на экране ▾" Footer (reclaims ~110dp of permanent list space!)
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(primaryText.copy(alpha = 0.045f))
                .border(0.75.dp, primaryText.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
                .padding(horizontal = 11.dp, vertical = 8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        HapticsEngine.stage1Snap(context)
                        showScreenOptions = !showScreenOptions
                    },
            ) {
                SlidersVectorGlyph(size = 13.dp, color = accent)
                Text(
                    text = stringResource(R.string.notif_detox_screen_opts_btn),
                    color = primaryText.copy(alpha = 0.90f),
                    fontSize = 12.2.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = if (showScreenOptions) "▴" else "▾",
                    color = accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            AnimatedVisibility(
                visible = showScreenOptions,
                enter = fadeIn(waveSpring()) + expandVertically(waveSpring()),
                exit = fadeOut(tween(120)) + shrinkVertically(waveSpring()),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(11.dp))
                            .background(primaryText.copy(alpha = 0.04f))
                            .clickable {
                                HapticsEngine.stage1Snap(context)
                                WaveStateRepository.update(context) { st ->
                                    st.copy(spamShieldEnabled = !st.spamShieldEnabled)
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        VolnaSelectBadge(selected = waveState.spamShieldEnabled, accent = accent)
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = stringResource(R.string.spam_shield_master_toggle),
                                color = primaryText,
                                fontSize = 12.2.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = stringResource(R.string.spam_shield_master_sub),
                                color = MutedFrostText,
                                fontSize = 11.sp,
                                lineHeight = 14.5.sp,
                            )
                        }
                    }

                    VolnaGlassButton(
                        text = stringResource(R.string.spam_reset_learning_btn),
                        accent = accent,
                        tone = VolnaButtonTone.Neutral,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            HapticsEngine.stage1Snap(context)
                            WaveStateRepository.update(context) { st ->
                                VolnaSpamShieldEngine.applyResetLearnedWeights(st)
                            }
                            Toast.makeText(context, R.string.spam_reset_learning_toast, Toast.LENGTH_SHORT).show()
                        },
                    )

                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(11.dp))
                            .background(primaryText.copy(alpha = 0.04f))
                            .clickable {
                                HapticsEngine.stage1Snap(context)
                                WaveStateRepository.update(context) { st ->
                                    st.copy(calmOverloadDigestEnabled = !st.calmOverloadDigestEnabled)
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        VolnaSelectBadge(selected = waveState.calmOverloadDigestEnabled, accent = accent)
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = stringResource(R.string.notif_detox_toggle_calm_digest),
                                color = primaryText,
                                fontSize = 12.2.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = stringResource(R.string.notif_detox_toggle_calm_digest_sub),
                                color = MutedFrostText,
                                fontSize = 11.sp,
                                lineHeight = 14.5.sp,
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(11.dp))
                            .background(primaryText.copy(alpha = 0.04f))
                            .clickable {
                                HapticsEngine.stage1Snap(context)
                                val turningOff = waveState.showHomeNotificationsPanel
                                WaveStateRepository.update(context) { st ->
                                    st.copy(showHomeNotificationsPanel = !st.showHomeNotificationsPanel)
                                }
                                if (turningOff) onDismiss()
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        VolnaSelectBadge(selected = waveState.showHomeNotificationsPanel, accent = accent)
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = stringResource(R.string.notif_detox_toggle_show_panel),
                                color = primaryText,
                                fontSize = 12.2.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = stringResource(R.string.notif_detox_toggle_show_panel_sub),
                                color = MutedFrostText,
                                fontSize = 11.sp,
                                lineHeight = 14.5.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}
