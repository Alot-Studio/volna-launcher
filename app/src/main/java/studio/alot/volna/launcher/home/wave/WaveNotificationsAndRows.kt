package studio.alot.volna.launcher.home.wave

import android.widget.Toast
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import studio.alot.volna.launcher.core.NoisyChannelOffender
import studio.alot.volna.launcher.core.NotificationOverloadAnalyzer
import studio.alot.volna.launcher.core.NotificationOverloadReport
import studio.alot.volna.launcher.core.WaveLauncherState
import studio.alot.volna.launcher.theme.VolnaButtonTone
import studio.alot.volna.launcher.theme.VolnaDialogHeader
import studio.alot.volna.launcher.theme.VolnaDialogSecondaryButton
import studio.alot.volna.launcher.theme.VolnaGlassButton
import studio.alot.volna.launcher.theme.VolnaGlassDialog
import studio.alot.volna.launcher.theme.VolnaSelectBadge
import studio.alot.volna.launcher.theme.volnaTintedGlassSurface
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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

private val DesaturatedMindfulFilter: ColorFilter by lazy {
    ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.28f) })
}

/**
 * Single-Handed Favorite Row:
 * - Preserves `favorite-<package>` and `dot-<package>` test tags.
 * - Mindful Friction ("Дзен-запуск"): 1.5s hold ring with ascending hardware haptic ticks.
 * - Smart Right-Swipe: expands/collapses inline notifications if active, else triggers bound Pop-up Widget or Secondary Action.
 */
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

    val swipeOffset = remember { Animatable(0f) }
    val rightCommitPx = with(density) { 68.dp.toPx() }
    var rightTensionFired by remember { mutableStateOf(false) }
    var rightCommitFired by remember { mutableStateOf(false) }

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

    fun executeRightSwipe() {
        when {
            notifications.isNotEmpty() -> {
                expandedNotifs = !expandedNotifs
            }
            popupBinding != null -> {
                onOpenPopupWidget(displayLabel, popupBinding)
            }
            secondaryAction != null -> {
                executeBoundSecondaryAction(context, app, secondaryAction, onTriggerQuickNote)
            }
        }
    }

    val canSwipeRight = notifications.isNotEmpty() || popupBinding != null || secondaryAction != null
    val verticalPad = (9f * rowDensity).coerceIn(5f, 15f).dp
    val effectiveIconDp = ((iconSizeDp * 0.78f).coerceIn(30f, 76f) * rowDensity.coerceIn(0.85f, 1.15f)).toInt()
    val iconPx = with(density) { effectiveIconDp.dp.roundToPx() }
    val iconBitmap = rememberAppIcon(app, iconPx)

    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { translationX = swipeOffset.value }
                .clip(RoundedCornerShape(16.dp))
                .then(
                    if (canSwipeRight) {
                        Modifier.pointerInput(notifications.size, popupBinding, secondaryAction) {
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    rightTensionFired = false
                                    rightCommitFired = false
                                },
                                onDragEnd = {
                                    val triggered = swipeOffset.value >= rightCommitPx
                                    scope.launch { swipeOffset.animateTo(0f, waveSpring()) }
                                    if (triggered) executeRightSwipe()
                                },
                                onDragCancel = {
                                    scope.launch { swipeOffset.animateTo(0f, waveSpring()) }
                                },
                            ) { change, dragAmount ->
                                val next = (swipeOffset.value + dragAmount * 0.72f).coerceIn(0f, rightCommitPx * 1.45f)
                                if (next > 4f) change.consume()
                                if (!rightTensionFired && next >= rightCommitPx * 0.5f) {
                                    rightTensionFired = true
                                    HapticsEngine.swipeTensionTick(context)
                                }
                                if (!rightCommitFired && next >= rightCommitPx) {
                                    rightCommitFired = true
                                    HapticsEngine.stage1Snap(context)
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
                                val down = awaitFirstDown(requireUnconsumed = false)
                                down.consume()
                                val downTime = System.currentTimeMillis()
                                isHolding = true
                                var upSeen = false
                                while (!upSeen) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                    if (change == null || !change.pressed) {
                                        change?.consume()
                                        upSeen = true
                                    } else if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop * 1.6f) {
                                        isHolding = false
                                        break
                                    } else {
                                        change.consume()
                                    }
                                }
                                val elapsed = System.currentTimeMillis() - downTime
                                if (isHolding && elapsed < 350L) {
                                    Toast.makeText(context, R.string.mindful_hold_hint, Toast.LENGTH_SHORT).show()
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
                modifier = Modifier.size((effectiveIconDp + 8).dp).adaptiveIconJewelFrame(RoundedCornerShape(14.dp), accent),
            ) {
                if (iconBitmap != null) {
                    Image(
                        bitmap = iconBitmap,
                        contentDescription = displayLabel,
                        colorFilter = if (isMindful) DesaturatedMindfulFilter else null,
                        modifier = Modifier
                            .size(effectiveIconDp.dp)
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

                if (hasNotificationDot || notifications.isNotEmpty()) {
                    val ribbonDp = ((effectiveIconDp + 8) * 0.37f).coerceIn(19f, 23f).dp
                    NotificationDot(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .testTag("dot-${app.packageName}"),
                        size = ribbonDp,
                        cornerRadius = 14.dp,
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
                if (topNotif != null && !expandedNotifs) {
                    val teaser = buildString {
                        if (topNotif.title.isNotEmpty()) {
                            append(topNotif.title)
                            if (topNotif.text.isNotEmpty()) append(": ")
                        }
                        append(topNotif.text)
                    }
                    Text(
                        text = teaser,
                        color = MutedFrostText,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable {
                            HapticsEngine.stage1Snap(context)
                            expandedNotifs = true
                        },
                    )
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
                if (notifications.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(accent.copy(alpha = 0.22f))
                            .clickable {
                                HapticsEngine.stage1Snap(context)
                                expandedNotifs = !expandedNotifs
                            }
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = notifications.size.toString(),
                            color = primaryText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                } else if (popupBinding != null) {
                    WidgetMiniGlyph(size = 12.dp, color = MutedFrostText.copy(alpha = 0.7f))
                } else if (secondaryAction != null) {
                    ChevronRightGlyph(size = 12.dp, color = MutedFrostText.copy(alpha = 0.7f))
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

        // Expanded Niagara-Pro+ Inline Notification Stack
        AnimatedVisibility(
            visible = expandedNotifs && notifications.isNotEmpty(),
            enter = fadeIn(waveSpring()) + expandVertically(waveSpring()),
            exit = fadeOut(waveSpring()) + shrinkVertically(waveSpring()),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 4.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                notifications.take(4).forEach { notif ->
                    key(notif.key) {
                        TwoStageSwipeNotificationCard(item = notif, accent = accent)
                    }
                }
            }
        }
    }
}

/**
 * Niagara-Pro+ Inline Notification Card with:
 * - Short Left Swipe (Stage 1 + single click) -> `cancelNotification(sbn.key)`
 * - Deep Left Swipe (Stage 2 + double heavy snap, morphing Check -> Clock) -> native `snoozeNotification(sbn.key, durationMs)`
 *   plus instant snooze chip picker (`15 мин / 1 ч / Вечером`)
 * - Inline `RemoteInput` quick reply directly inside the card!
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TwoStageSwipeNotificationCard(
    item: InlineNotificationItem,
    accent: Color,
    insideHorizontalPager: Boolean = false,
    onSwipeLockChanged: ((Boolean) -> Unit)? = null,
) {
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val offsetX = remember { Animatable(0f) }
    val stage1Px = with(density) { 72.dp.toPx() }
    val stage2Px = with(density) { 146.dp.toPx() }

    var swipeStage by remember { mutableIntStateOf(0) } // 0 = rest, 1 = dismiss, 2 = snooze
    var tensionFired by remember { mutableStateOf(false) }
    var holdUnlocked by remember { mutableStateOf(false) }
    var pendingSnoozePicker by remember { mutableStateOf(false) }
    var showChannelQuickStrip by remember { mutableStateOf(false) }
    var activeReplyAction by remember { mutableStateOf<InlineNotificationAction?>(null) }
    var replyDraft by remember { mutableStateOf("") }
    var autoSnoozeJob by remember { mutableStateOf<Job?>(null) }

    DisposableEffect(item.key) {
        onDispose { onSwipeLockChanged?.invoke(false) }
    }

    val timeStr = remember(item.postTimeMs) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(item.postTimeMs))
    }

    fun applyHorizontalStep(dragDeltaX: Float): Boolean {
        val next = (offsetX.value + dragDeltaX).coerceAtMost(0f)
        val absDrag = -next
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
        return next < -4f
    }

    fun commitOrResetSwipe() {
        when (swipeStage) {
            2 -> {
                swipeStage = 0
                scope.launch { offsetX.animateTo(0f, waveSpring()) }
                pendingSnoozePicker = true
            }
            1 -> {
                swipeStage = 0
                LauncherNotificationHub.dismiss(item.key)
            }
            else -> {
                swipeStage = 0
                scope.launch { offsetX.animateTo(0f, waveSpring()) }
            }
        }
    }

    if (pendingSnoozePicker) {
        // Quick Snooze Duration Bar (15 мин / 1 ч / Вечером + Отмена ×)
        LaunchedEffect(item.key) {
            autoSnoozeJob = launch {
                delay(4000L)
                LauncherNotificationHub.snooze(item.key, LauncherNotificationHub.SNOOZE_1_HOUR_MS)
                Toast.makeText(context, R.string.snoozed_toast, Toast.LENGTH_SHORT).show()
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier
                .fillMaxWidth()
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
                        .clickable {
                            autoSnoozeJob?.cancel()
                            HapticsEngine.stage1Snap(context)
                            LauncherNotificationHub.snooze(item.key, durationMs)
                            Toast.makeText(context, R.string.snoozed_toast, Toast.LENGTH_SHORT).show()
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
                    .clickable {
                        autoSnoozeJob?.cancel()
                        HapticsEngine.stage1Snap(context)
                        pendingSnoozePicker = false
                    },
            ) {
                VolnaCloseCrossGlyph(size = 9.dp, color = MutedFrostText)
            }
        }
        return
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        // Background Stage 1 (Check / Dismiss) vs Stage 2 (Clock / Snooze) indicator revealed behind card
        if (offsetX.value < -8f) {
            val isSnoozeStage = swipeStage >= 2
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 14.dp),
            ) {
                if (isSnoozeStage) {
                    ClockSnoozeGlyph(size = 18.dp, color = Color(0xFFFFCC80))
                    Text(
                        text = stringResource(R.string.snooze_1h),
                        color = Color(0xFFFFCC80),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                } else {
                    CheckVectorGlyph(size = 18.dp, color = if (swipeStage >= 1) accent else MutedFrostText)
                }
            }
        }

        val swipeGestureModifier = if (insideHorizontalPager) {
            // Pager-safe interaction: immediate horizontal swipes pass 100% freely to HorizontalPager
            // so turning desktop screens NEVER snoozes or dismisses notifications by accident!
            // Resting your thumb for 210ms unlocks the tactile 2-stage left-swipe rail.
            Modifier.pointerInput(item.key) {
                val slop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = true)
                    val startPos = down.position
                    var abortedBeforeHold = false
                    val held = withTimeoutOrNull(210L) {
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ptr = ev.changes.firstOrNull { it.id == down.id } ?: run {
                                abortedBeforeHold = true
                                break
                            }
                            if (!ptr.pressed || ptr.isConsumed || (ptr.position - startPos).getDistance() > slop * 0.72f) {
                                abortedBeforeHold = true
                                break
                            }
                        }
                    } == null

                    if (held && !abortedBeforeHold) {
                        tensionFired = false
                        swipeStage = 0
                        holdUnlocked = true
                        onSwipeLockChanged?.invoke(true)
                        HapticsEngine.swipeTensionTick(context)
                        var lastX = startPos.x
                        var draggedHorizontally = false
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ptr = ev.changes.firstOrNull { it.id == down.id } ?: break
                            if (!ptr.pressed) {
                                if (draggedHorizontally) ptr.consume()
                                break
                            }
                            val dx = ptr.position.x - lastX
                            lastX = ptr.position.x
                            if (kotlin.math.abs(ptr.position.x - startPos.x) > slop * 0.45f) {
                                draggedHorizontally = true
                            }
                            if (draggedHorizontally) {
                                ptr.consume()
                                applyHorizontalStep(dx)
                            }
                        }
                        holdUnlocked = false
                        onSwipeLockChanged?.invoke(false)
                        if (draggedHorizontally) {
                            commitOrResetSwipe()
                        } else {
                            scope.launch { offsetX.animateTo(0f, waveSpring()) }
                        }
                    }
                }
            }
        } else {
            Modifier.pointerInput(item.key) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        tensionFired = false
                        swipeStage = 0
                    },
                    onDragEnd = { commitOrResetSwipe() },
                    onDragCancel = {
                        swipeStage = 0
                        scope.launch { offsetX.animateTo(0f, waveSpring()) }
                    },
                ) { change, dragAmount ->
                    if (applyHorizontalStep(dragAmount)) change.consume()
                }
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    translationX = offsetX.value
                    val lift = if (holdUnlocked) 1.014f else 1f
                    scaleX = lift
                    scaleY = lift
                }
                .then(swipeGestureModifier)
                .specularGlass(RoundedCornerShape(16.dp), accentTint = accent, fillAlpha = 0.68f, cornerRadiusDp = 16.dp)
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                )
                .clickable {
                    HapticsEngine.stage1Snap(context)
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
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            LauncherNotificationHub.dismiss(item.key)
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

            if (showChannelQuickStrip) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    val chLabel = if (item.channelName.isNotBlank()) {
                        stringResource(R.string.notif_detox_channel_named_fmt, item.channelName.take(22))
                    } else {
                        stringResource(R.string.notif_detox_channel_generic_btn)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .clip(RoundedCornerShape(10.dp))
                            .background(accent.copy(alpha = 0.18f))
                            .border(0.75.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(10.dp))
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
                            text = chLabel,
                            color = accent,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(primaryText.copy(alpha = 0.08f))
                            .clickable {
                                HapticsEngine.stage1Snap(context)
                                showChannelQuickStrip = false
                                WaveStateRepository.update(context) { st ->
                                    st.copy(mutedBottomNotificationPackages = st.mutedBottomNotificationPackages + item.packageName)
                                }
                            }
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.notif_detox_mute_from_home_btn),
                            color = primaryText.copy(alpha = 0.88f),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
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

/**
 * Inline Mini-Folder Row (groups 2–5 apps into an expandable frosted sub-card right inside Favorites).
 * Preserves `folder-<name>` test tag.
 */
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
) {
    if (resolvedApps.isEmpty()) return
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    var expanded by remember(folder.id) { mutableStateOf(false) }
    val swipeOffset = remember { Animatable(0f) }
    val rightCommitPx = with(density) { 68.dp.toPx() }
    val totalNotifs = remember(resolvedApps, notificationsByPkg) {
        resolvedApps.sumOf { notificationsByPkg[it.packageName]?.size ?: 0 }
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
                }
                .padding(start = 8.dp, end = 16.dp, top = (9f * rowDensity).dp, bottom = (9f * rowDensity).dp)
                .testTag("folder-${folder.name}"),
        ) {
            // 2x2 Mini-Icon Cluster
            val boxSize = (iconSizeDp.coerceIn(36, 52) * rowDensity).toInt()
            val miniPx = with(density) { (boxSize / 2 - 3).coerceAtLeast(14).dp.roundToPx() }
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
                                Box(Modifier.size(((boxSize - 10) / 2).dp)) {
                                    bmp?.let { Image(it, contentDescription = null, modifier = Modifier.fillMaxSize()) }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.width(14.dp))

            Text(
                text = folder.name,
                color = primaryText,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )

            Spacer(Modifier.width(8.dp))

            if (totalNotifs > 0) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(accent.copy(alpha = 0.24f))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(totalNotifs.toString(), color = primaryText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.width(6.dp))
            }
            ChevronRightGlyph(size = 13.dp, color = MutedFrostText)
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
                resolvedApps.forEach { app ->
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
                    )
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

/**
 * 1-Tap Notification & Spam-Channel Detox Sheet:
 * - Sweeps promo/bulk background noise in 1 tap without touching personal chats.
 * - Lists top noisy `(packageName, channelId)` offenders and opens Android's exact Channel Toggle (`ACTION_CHANNEL_NOTIFICATION_SETTINGS`).
 * - Lets users mute specific apps from the home screen or turn off the home notifications widget completely.
 */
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
    val iconPx = with(density) { 38.dp.roundToPx() }
    val appByPkg = remember(allApps) { allApps.distinctBy { it.packageName }.associateBy { it.packageName } }
    val warnColor = Color(0xFFF59E0B)
    val priorityGold = Color(0xFFF59E0B)
    var expandedChannels by remember { mutableStateOf<Set<String>>(emptySet()) }

    LaunchedEffect(report.totalCount) {
        if (report.totalCount == 0) onDismiss()
    }

    VolnaGlassDialog(
        onDismissRequest = onDismiss,
        accent = accent,
        maxWidth = 456.dp,
        maxHeight = 700.dp,
    ) {
        VolnaDialogHeader(
            title = stringResource(R.string.notif_detox_dialog_title),
            accent = accent,
            badgeText = "${report.totalCount}",
            onClose = onDismiss,
        )

        Text(
            text = stringResource(R.string.notif_detox_dialog_subtitle),
            color = MutedFrostText,
            fontSize = 12.5.sp,
            lineHeight = 16.5.sp,
        )

        if (report.dismissableNoiseKeys.isNotEmpty()) {
            VolnaGlassButton(
                text = stringResource(R.string.notif_detox_sweep_noise_fmt, report.dismissableNoiseKeys.size),
                accent = accent,
                tone = VolnaButtonTone.Tinted,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    HapticsEngine.stage1Snap(context)
                    LauncherNotificationHub.dismissMany(report.dismissableNoiseKeys)
                    Toast.makeText(context, R.string.notif_detox_swept_toast, Toast.LENGTH_SHORT).show()
                },
            )
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
        ) {
            report.offenders.take(14).forEach { offender ->
                val app = appByPkg[offender.packageName]
                val appLabel = waveState.customNames[offender.packageName]
                    ?: app?.label
                    ?: offender.packageName.substringAfterLast('.')
                val bmp = app?.let { rememberAppIcon(it, iconPx) }

                val chKey = offender.channelKey
                val isPriority = NotificationOverloadAnalyzer.isChannelPriority(
                    packageName = offender.packageName,
                    channelId = offender.channelId,
                    priorityChannels = waveState.priorityNotificationChannels,
                )
                val isHidden = !isPriority && NotificationOverloadAnalyzer.isChannelMuted(
                    packageName = offender.packageName,
                    channelId = offender.channelId,
                    mutedPackages = waveState.mutedBottomNotificationPackages,
                    mutedChannels = waveState.mutedNotificationChannels,
                )
                val isExpanded = chKey in expandedChannels

                val cleanChannel = offender.channelName.trim()
                    .takeIf { it.isNotEmpty() && !it.equals(appLabel, ignoreCase = true) }
                    .orEmpty()
                val cleanSample = offender.sampleTitle.trim()

                val cardTint = when {
                    isPriority -> accent
                    isHidden -> MutedFrostText
                    offender.isLikelyPromoOrBulk -> warnColor
                    else -> accent
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .volnaTintedGlassSurface(
                            shape = RoundedCornerShape(18.dp),
                            cornerRadiusDp = 18.dp,
                            tint = cardTint,
                            prominent = isPriority,
                        )
                        .animateContentSize(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow,
                            ),
                        )
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                ) {
                    // 1. Tappable Header: App Icon + Title/Channel/Preview + Expandable Count Pill ("4 шт. ▾" / "Свернуть ▴")
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                HapticsEngine.stage1Snap(context)
                                expandedChannels = if (isExpanded) expandedChannels - chKey else expandedChannels + chKey
                            }
                            .padding(vertical = 2.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .adaptiveIconJewelFrame(RoundedCornerShape(11.dp), accent),
                        ) {
                            bmp?.let {
                                Image(
                                    bitmap = it,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .graphicsLayer { alpha = if (isHidden) 0.58f else 1f },
                                )
                            }
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = appLabel,
                                    color = if (isHidden) primaryText.copy(alpha = 0.68f) else primaryText,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (offender.isLikelyPromoOrBulk && !isPriority) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(warnColor.copy(alpha = 0.18f))
                                            .padding(horizontal = 7.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.notif_detox_promo_badge),
                                            color = warnColor,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                                val expandBadgeLabel = if (isExpanded) {
                                    "${stringResource(R.string.notif_collapse_items_btn)} ▴"
                                } else {
                                    "${stringResource(R.string.notif_detox_count_badge_fmt, offender.count)} ▾"
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(accent.copy(alpha = if (isExpanded) 0.22f else 0.14f))
                                        .padding(horizontal = 9.dp, vertical = 3.dp),
                                ) {
                                    Text(
                                        text = expandBadgeLabel,
                                        color = accent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }

                            if (cleanChannel.isNotEmpty()) {
                                Text(
                                    text = cleanChannel,
                                    color = primaryText.copy(alpha = 0.72f),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (!isExpanded && cleanSample.isNotEmpty()) {
                                Text(
                                    text = cleanSample,
                                    color = MutedFrostText,
                                    fontSize = 12.sp,
                                    lineHeight = 15.5.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    // 2. Expandable Full Notification Inspector: read every message, tap to open, or × dismiss individual ones!
                    AnimatedVisibility(
                        visible = isExpanded && offender.items.isNotEmpty(),
                        enter = fadeIn(waveSpring()) + expandVertically(waveSpring()),
                        exit = fadeOut(waveSpring()) + shrinkVertically(waveSpring()),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            offender.items.take(8).forEach { notifItem ->
                                val itemTime = remember(notifItem.postTimeMs) {
                                    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(notifItem.postTimeMs))
                                }
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(primaryText.copy(alpha = 0.055f))
                                        .border(0.65.dp, primaryText.copy(alpha = 0.10f), RoundedCornerShape(12.dp))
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
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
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
                                                    fontSize = 12.5.sp,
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
                                                fontSize = 10.5.sp,
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        }
                                        if (notifItem.text.isNotBlank()) {
                                            Text(
                                                text = notifItem.text,
                                                color = primaryText.copy(alpha = 0.88f),
                                                fontSize = 12.sp,
                                                lineHeight = 15.5.sp,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(primaryText.copy(alpha = 0.08f))
                                            .clickable {
                                                HapticsEngine.stage1Snap(context)
                                                LauncherNotificationHub.dismiss(notifItem.key)
                                            },
                                    ) {
                                        VolnaCloseCrossGlyph(size = 8.dp, color = MutedFrostText)
                                    }
                                }
                            }
                        }
                    }

                    // 3. Crystal-Clear 3-State Segmented Priority Selector (short 1-word labels — zero truncation ever!):
                    //    [ ★ Важное ]  |  [ Обычное ]  |  [ Скрыть ]
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(13.dp))
                                .background(primaryText.copy(alpha = 0.055f))
                                .padding(3.dp),
                        ) {
                            // Segment A: ★ Важное (Priority)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isPriority) accent.copy(alpha = 0.24f) else Color.Transparent)
                                    .then(
                                        if (isPriority) Modifier.border(0.85.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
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
                                    .padding(vertical = 7.dp, horizontal = 4.dp),
                            ) {
                                Text(
                                    text = "★ ${stringResource(R.string.notif_tier_priority)}",
                                    color = if (isPriority) accent else primaryText.copy(alpha = 0.78f),
                                    fontSize = 11.8.sp,
                                    fontWeight = if (isPriority) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }

                            // Segment B: Обычное (Normal)
                            val isNormal = !isPriority && !isHidden
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isNormal) primaryText.copy(alpha = 0.12f) else Color.Transparent)
                                    .then(
                                        if (isNormal) Modifier.border(0.85.dp, primaryText.copy(alpha = 0.22f), RoundedCornerShape(10.dp))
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
                                    .padding(vertical = 7.dp, horizontal = 4.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.notif_tier_normal),
                                    color = if (isNormal) primaryText else primaryText.copy(alpha = 0.72f),
                                    fontSize = 11.8.sp,
                                    fontWeight = if (isNormal) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }

                            // Segment C: Скрыть (Hide from Home Screen)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isHidden) priorityGold.copy(alpha = 0.18f) else Color.Transparent)
                                    .then(
                                        if (isHidden) Modifier.border(0.85.dp, priorityGold.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                        else Modifier,
                                    )
                                    .clickable {
                                        HapticsEngine.stage1Snap(context)
                                        WaveStateRepository.update(context) { st ->
                                            st.copy(
                                                mutedNotificationChannels = st.mutedNotificationChannels + chKey,
                                                priorityNotificationChannels = (st.priorityNotificationChannels - chKey) - offender.packageName,
                                            )
                                        }
                                    }
                                    .padding(vertical = 7.dp, horizontal = 4.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.notif_tier_hidden),
                                    color = if (isHidden) priorityGold else primaryText.copy(alpha = 0.72f),
                                    fontSize = 11.8.sp,
                                    fontWeight = if (isHidden) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }

                        val tierHintRes = when {
                            isPriority -> R.string.notif_tier_priority_hint
                            isHidden -> R.string.notif_tier_hidden_hint
                            else -> R.string.notif_tier_normal_hint
                        }
                        Text(
                            text = stringResource(tierHintRes),
                            color = MutedFrostText,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }

                    // 4. Full-Width Quiet Link to Android OS Channel Settings (100% width — never truncates!)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(11.dp))
                            .background(primaryText.copy(alpha = 0.045f))
                            .clickable {
                                HapticsEngine.stage1Snap(context)
                                LauncherNotificationHub.openChannelOrAppSettings(
                                    context = context,
                                    packageName = offender.packageName,
                                    channelId = offender.channelId,
                                )
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.notif_system_channel_link),
                            color = accent.copy(alpha = 0.92f),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(13.dp))
                    .background(primaryText.copy(alpha = 0.045f))
                    .clickable {
                        HapticsEngine.stage1Snap(context)
                        WaveStateRepository.update(context) { st ->
                            st.copy(calmOverloadDigestEnabled = !st.calmOverloadDigestEnabled)
                        }
                    }
                    .padding(horizontal = 11.dp, vertical = 8.dp),
            ) {
                VolnaSelectBadge(selected = waveState.calmOverloadDigestEnabled, accent = accent)
                Text(
                    text = stringResource(R.string.notif_detox_toggle_calm_digest),
                    color = primaryText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(13.dp))
                    .background(primaryText.copy(alpha = 0.045f))
                    .clickable {
                        HapticsEngine.stage1Snap(context)
                        val turningOff = waveState.showHomeNotificationsPanel
                        WaveStateRepository.update(context) { st ->
                            st.copy(showHomeNotificationsPanel = !st.showHomeNotificationsPanel)
                        }
                        if (turningOff) onDismiss()
                    }
                    .padding(horizontal = 11.dp, vertical = 8.dp),
            ) {
                VolnaSelectBadge(selected = waveState.showHomeNotificationsPanel, accent = accent)
                Text(
                    text = stringResource(R.string.notif_detox_toggle_show_panel),
                    color = primaryText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                )
            }

            VolnaDialogSecondaryButton(
                text = stringResource(R.string.done),
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
