package studio.alot.volna.launcher.home.wave

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import studio.alot.volna.launcher.R
import studio.alot.volna.launcher.core.ActiveCallOrMeetingState
import studio.alot.volna.launcher.core.ActiveDownloadItem
import studio.alot.volna.launcher.core.CallActionRole
import studio.alot.volna.launcher.core.CallPhase
import studio.alot.volna.launcher.core.ActiveNavigationState
import studio.alot.volna.launcher.core.ActiveRideOrDeliveryState
import studio.alot.volna.launcher.core.RideDeliveryKind
import studio.alot.volna.launcher.theme.VolnaCompactActionPill
import studio.alot.volna.launcher.core.AppCatalogMemoryCache
import studio.alot.volna.launcher.core.AppEntry
import studio.alot.volna.launcher.core.BluetoothAudioStateBridge
import studio.alot.volna.launcher.core.HapticsEngine
import studio.alot.volna.launcher.core.LauncherNotificationHub
import studio.alot.volna.launcher.core.LiveNotificationTelemetry
import studio.alot.volna.launcher.core.ManeuverDirection
import studio.alot.volna.launcher.core.MeetingJoinLink
import android.widget.Toast
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import studio.alot.volna.launcher.core.ClipboardAnalyzer
import studio.alot.volna.launcher.core.ContactResolver
import studio.alot.volna.launcher.core.ExternalRouters
import studio.alot.volna.launcher.core.NowPlayingState
import studio.alot.volna.launcher.core.PhoneMessengerTarget
import studio.alot.volna.launcher.core.PostCallWidgetMode
import studio.alot.volna.launcher.core.RecentPostCallWidgetState
import studio.alot.volna.launcher.core.VolnaCalendarAgendaBridge
import studio.alot.volna.launcher.core.VolnaCalendarEvent
import studio.alot.volna.launcher.core.WaveLauncherState
import studio.alot.volna.launcher.theme.LocalIsDarkTheme
import studio.alot.volna.launcher.theme.MutedFrostText
import studio.alot.volna.launcher.theme.adaptivePrimaryTextColor
import studio.alot.volna.launcher.theme.ephemeralLiveGlass
import studio.alot.volna.launcher.theme.rememberNormalizedNavigatorBitmap
import studio.alot.volna.launcher.theme.resolveAdaptiveAccent
import studio.alot.volna.launcher.theme.specularGlass
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Unified 120Hz Live Activities Hub hosting:
 * 1. Rich Turn-by-Turn Navigation Cockpit (`WaveLiveNavigationCard` — Yandex Maps/Navigator, 2GIS, Google Maps, OSM)
 * 2. Shimmering GigaAM-style File & Store Downloads (`WaveLiveDownloadsCard`)
 * 3. Active Media Player (`WaveCollapsibleNowPlayingCard`)
 *
 * Every card supports:
 * - Elastic horizontal swipe-to-minimize OR 1-tap `−` minimize button, folding smoothly into a
 *   compact Dynamic-Island-style Orbit Micro-Chip strip (`WaveCollapsedLiveOrbitRow`) so the user
 *   can declutter Home anytime and restore in 1 tap (or long-press a micro-chip to jump straight to the app!).
 * - SystemUI-grade `PendingIntent` dispatching (`LauncherNotificationHub.fireNotificationClick`) with
 *   Android 14–16 `ActivityOptions` background-activity-start privileges, behaving identically to
 *   tapping the original notification in Android's notification shade.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WaveLiveActivitiesHub(
    waveState: WaveLauncherState,
    nowPlaying: NowPlayingState?,
    accent: Color,
    allApps: List<AppEntry> = AppCatalogMemoryCache.latest,
    insideHorizontalPager: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val liveEnabled = waveState.ergonomics.showLiveActivities
    val rawCall by LauncherNotificationHub.activeCall.collectAsState()
    val rawPostCall by LauncherNotificationHub.recentPostCall.collectAsState()
    val rawNav by LauncherNotificationHub.activeNavigation.collectAsState()
    val rawDownloads by LauncherNotificationHub.activeDownloads.collectAsState()
    val rawDeliveries by LauncherNotificationHub.activeDeliveries.collectAsState()
    val collapsedSessions by LauncherNotificationHub.collapsedLiveSessions.collectAsState()
    val btDevice by BluetoothAudioStateBridge.connectedDevice.collectAsState()
    val calendarGranted by VolnaCalendarAgendaBridge.permissionGranted.collectAsState()
    val rawCalendarEvents by VolnaCalendarAgendaBridge.upcomingEvents.collectAsState()

    var postCallNowWallMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(rawPostCall?.sessionKey) {
        val candidate = rawPostCall ?: return@LaunchedEffect
        while (true) {
            val now = System.currentTimeMillis()
            postCallNowWallMs = now
            if (now >= candidate.expiresAtWallMs) {
                LauncherNotificationHub.clearExpiredRecentPostCall(now)
                break
            }
            val cPhone = candidate.phone
            if (!candidate.isSavedContact && cPhone != null) {
                val newlySaved = withContext(Dispatchers.IO) {
                    ContactResolver.resolveByPhone(context, cPhone)
                }
                if (newlySaved != null) {
                    LauncherNotificationHub.upgradePostCallIfContactSaved(cPhone.e164, newlySaved)
                    if (candidate.mode == PostCallWidgetMode.UNKNOWN_INCOMING_ENDED) break
                }
            }
            delay(15_000L)
        }
    }

    val activeCall = if (liveEnabled) rawCall else null
    val activePostCall = if (
        liveEnabled &&
        waveState.ergonomics.showPostCallUnknownWidget &&
        activeCall == null &&
        LiveNotificationTelemetry.isPostCallWidgetActive(
            state = rawPostCall,
            nowWallMs = postCallNowWallMs,
            blockedNumbers = waveState.blockedCallerNumbers,
        )
    ) {
        rawPostCall
    } else {
        null
    }
    val activeNav = if (liveEnabled) rawNav else null
    val activeDownloads = if (liveEnabled) rawDownloads else emptyList()
    val activeDeliveries = if (liveEnabled) rawDeliveries else emptyList()
    val activeCalendarEvents = if (waveState.showHomeCalendarAgenda && calendarGranted) rawCalendarEvents else emptyList()
    val btMusicWidgetPinned = remember(waveState, btDevice, allApps) {
        isPinnedBluetoothMusicWidgetActive(waveState, btDevice, allApps)
    }

    val callCollapsed = activeCall != null && LiveNotificationTelemetry.SESSION_CALL in collapsedSessions
    val postCallCollapsed = activePostCall != null && LiveNotificationTelemetry.SESSION_POST_CALL in collapsedSessions
    val navCollapsed = activeNav != null && LiveNotificationTelemetry.SESSION_NAVIGATION in collapsedSessions
    val rideCollapsed = activeDeliveries.isNotEmpty() && LiveNotificationTelemetry.SESSION_RIDE_DELIVERY in collapsedSessions
    val dlCollapsed = activeDownloads.isNotEmpty() && LiveNotificationTelemetry.SESSION_DOWNLOADS in collapsedSessions
    val musicCollapsed = !btMusicWidgetPinned && nowPlaying != null && LiveNotificationTelemetry.SESSION_MUSIC in collapsedSessions
    val calendarCollapsed = activeCalendarEvents.isNotEmpty() && LiveNotificationTelemetry.SESSION_CALENDAR in collapsedSessions

    val hasAnyOrbitChip = callCollapsed || postCallCollapsed || navCollapsed || rideCollapsed || dlCollapsed || musicCollapsed || calendarCollapsed

    Column(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = waveSpring()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // 0. Top Bluetooth Audio Onboarding & Pinned Music Player Widget
        VolnaBluetoothMusicTopSection(
            waveState = waveState,
            allApps = allApps,
            nowPlaying = nowPlaying,
            accent = accent,
        )

        // 1. Compact Orbit Micro-Chip Strip for minimized live cards
        AnimatedVisibility(
            visible = hasAnyOrbitChip,
            enter = fadeIn(waveSpring()) + scaleIn(waveSpring(), initialScale = 0.92f) + expandVertically(waveSpring()),
            exit = fadeOut(waveSpring()) + scaleOut(waveSpring(), targetScale = 0.92f) + shrinkVertically(waveSpring()),
        ) {
            WaveCollapsedLiveOrbitRow(
                collapsedCall = if (callCollapsed) activeCall else null,
                collapsedPostCall = if (postCallCollapsed) activePostCall else null,
                collapsedNav = if (navCollapsed) activeNav else null,
                collapsedDeliveries = if (rideCollapsed) activeDeliveries else emptyList(),
                collapsedDownloads = if (dlCollapsed) activeDownloads else emptyList(),
                collapsedMusic = if (musicCollapsed) nowPlaying else null,
                collapsedCalendarLead = if (calendarCollapsed) activeCalendarEvents.firstOrNull() else null,
                accent = accent,
            )
        }

        // 1b. Priority #1 Expanded Live Phone Call & Video Conference Card (Phone, Yandex Telemost, Google Meet, Zoom, Telegram/WA/MAX/VK)
        AnimatedVisibility(
            visible = activeCall != null && !callCollapsed,
            enter = fadeIn(waveSpring()) + expandVertically(waveSpring()),
            exit = fadeOut(waveSpring()) + shrinkVertically(waveSpring()),
        ) {
            activeCall?.let { call ->
                SwipeCollapsibleLiveContainer(
                    sessionKey = "${LiveNotificationTelemetry.SESSION_CALL}:${call.key}",
                    insideHorizontalPager = insideHorizontalPager,
                    onMinimize = { LauncherNotificationHub.setLiveSessionCollapsed(LiveNotificationTelemetry.SESSION_CALL, true) },
                ) {
                    WaveLiveCallCard(
                        call = call,
                        onMinimize = {
                            LauncherNotificationHub.setLiveSessionCollapsed(LiveNotificationTelemetry.SESSION_CALL, true)
                        },
                    )
                }
            }
        }

        // 1c. Dual Post-Call Dynamic Widgets:
        // - Distinct Amber-Coral Missed Call Card (`↙` + `Перезвонить` lead action + `×N` count badge, 45-min TTL)
        // - Cool Sky-Blue Unknown Incoming Card (`Кто звонил?` + `Скопировать` + Messengers + `В чёрный список`, 18-min TTL)
        AnimatedVisibility(
            visible = activePostCall != null && !postCallCollapsed,
            enter = fadeIn(waveSpring()) + expandVertically(waveSpring()),
            exit = fadeOut(waveSpring()) + shrinkVertically(waveSpring()),
        ) {
            activePostCall?.let { postCall ->
                SwipeCollapsibleLiveContainer(
                    sessionKey = "${LiveNotificationTelemetry.SESSION_POST_CALL}:${postCall.sessionKey}",
                    insideHorizontalPager = insideHorizontalPager,
                    onMinimize = {
                        LauncherNotificationHub.setLiveSessionCollapsed(
                            LiveNotificationTelemetry.SESSION_POST_CALL,
                            true,
                        )
                    },
                ) {
                    if (postCall.mode == PostCallWidgetMode.MISSED_CALL) {
                        WaveMissedCallDynamicCard(
                            call = postCall,
                            waveState = waveState,
                            nowWallMs = postCallNowWallMs,
                            accent = accent,
                            onMinimize = {
                                LauncherNotificationHub.setLiveSessionCollapsed(
                                    LiveNotificationTelemetry.SESSION_POST_CALL,
                                    true,
                                )
                            },
                            onDismiss = {
                                LauncherNotificationHub.dismissRecentPostCall()
                            },
                        )
                    } else {
                        WaveUnknownIncomingPostCallCard(
                            call = postCall,
                            waveState = waveState,
                            nowWallMs = postCallNowWallMs,
                            accent = accent,
                            onMinimize = {
                                LauncherNotificationHub.setLiveSessionCollapsed(
                                    LiveNotificationTelemetry.SESSION_POST_CALL,
                                    true,
                                )
                            },
                            onDismiss = {
                                LauncherNotificationHub.dismissRecentPostCall()
                            },
                        )
                    }
                }
            }
        }

        // 2. Expanded Rich Navigation Cockpit Card
        AnimatedVisibility(
            visible = activeNav != null && !navCollapsed,
            enter = fadeIn(waveSpring()) + expandVertically(waveSpring()),
            exit = fadeOut(waveSpring()) + shrinkVertically(waveSpring()),
        ) {
            activeNav?.let { nav ->
                SwipeCollapsibleLiveContainer(
                    sessionKey = "${LiveNotificationTelemetry.SESSION_NAVIGATION}:${nav.key}",
                    insideHorizontalPager = insideHorizontalPager,
                    onMinimize = { LauncherNotificationHub.setLiveSessionCollapsed(LiveNotificationTelemetry.SESSION_NAVIGATION, true) },
                ) {
                    WaveLiveNavigationCard(
                        nav = nav,
                        onMinimize = {
                            LauncherNotificationHub.setLiveSessionCollapsed(LiveNotificationTelemetry.SESSION_NAVIGATION, true)
                        },
                    )
                }
            }
        }

        // 2b. Expanded Live Taxi, Carsharing & Courier Delivery Card
        AnimatedVisibility(
            visible = activeDeliveries.isNotEmpty() && !rideCollapsed,
            enter = fadeIn(waveSpring()) + expandVertically(waveSpring()),
            exit = fadeOut(waveSpring()) + shrinkVertically(waveSpring()),
        ) {
            if (activeDeliveries.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    activeDeliveries.take(2).forEach { order ->
                        key(order.key) {
                            SwipeCollapsibleLiveContainer(
                                sessionKey = "${LiveNotificationTelemetry.SESSION_RIDE_DELIVERY}:${order.key}",
                                insideHorizontalPager = insideHorizontalPager,
                                onMinimize = {
                                    LauncherNotificationHub.setLiveSessionCollapsed(
                                        LiveNotificationTelemetry.SESSION_RIDE_DELIVERY,
                                        true,
                                    )
                                },
                            ) {
                                WaveLiveRideDeliveryCard(
                                    order = order,
                                    onMinimize = {
                                        LauncherNotificationHub.setLiveSessionCollapsed(
                                            LiveNotificationTelemetry.SESSION_RIDE_DELIVERY,
                                            true,
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Expanded Shimmering Downloads Card
        AnimatedVisibility(
            visible = activeDownloads.isNotEmpty() && !dlCollapsed,
            enter = fadeIn(waveSpring()) + expandVertically(waveSpring()),
            exit = fadeOut(waveSpring()) + shrinkVertically(waveSpring()),
        ) {
            if (activeDownloads.isNotEmpty()) {
                SwipeCollapsibleLiveContainer(
                    sessionKey = "${LiveNotificationTelemetry.SESSION_DOWNLOADS}:${activeDownloads.first().key}",
                    insideHorizontalPager = insideHorizontalPager,
                    onMinimize = { LauncherNotificationHub.setLiveSessionCollapsed(LiveNotificationTelemetry.SESSION_DOWNLOADS, true) },
                ) {
                    WaveLiveDownloadsCard(
                        downloads = activeDownloads,
                        accent = accent,
                        onMinimize = {
                            LauncherNotificationHub.setLiveSessionCollapsed(LiveNotificationTelemetry.SESSION_DOWNLOADS, true)
                        },
                    )
                }
            }
        }

        // 3b. Expanded Specular-Glass Android Calendar & 1-Tap Webinar Agenda Card
        AnimatedVisibility(
            visible = activeCalendarEvents.isNotEmpty() && !calendarCollapsed,
            enter = fadeIn(waveSpring()) + expandVertically(waveSpring()),
            exit = fadeOut(waveSpring()) + shrinkVertically(waveSpring()),
        ) {
            if (activeCalendarEvents.isNotEmpty()) {
                SwipeCollapsibleLiveContainer(
                    sessionKey = "${LiveNotificationTelemetry.SESSION_CALENDAR}:${activeCalendarEvents.first().instanceId}",
                    insideHorizontalPager = insideHorizontalPager,
                    onMinimize = { LauncherNotificationHub.setLiveSessionCollapsed(LiveNotificationTelemetry.SESSION_CALENDAR, true) },
                ) {
                    VolnaCalendarAgendaCard(
                        events = activeCalendarEvents,
                        accent = accent,
                        onMinimize = {
                            LauncherNotificationHub.setLiveSessionCollapsed(LiveNotificationTelemetry.SESSION_CALENDAR, true)
                        },
                    )
                }
            }
        }

        // 4. Expanded Now Playing Media Card
        AnimatedVisibility(
            visible = !btMusicWidgetPinned && nowPlaying != null && !musicCollapsed,
            enter = fadeIn(waveSpring()) + expandVertically(waveSpring()),
            exit = fadeOut(waveSpring()) + shrinkVertically(waveSpring()),
        ) {
            nowPlaying?.let { media ->
                SwipeCollapsibleLiveContainer(
                    sessionKey = "${LiveNotificationTelemetry.SESSION_MUSIC}:${media.packageName}",
                    insideHorizontalPager = insideHorizontalPager,
                    onMinimize = { LauncherNotificationHub.setLiveSessionCollapsed(LiveNotificationTelemetry.SESSION_MUSIC, true) },
                ) {
                    WaveNowPlayingPill(
                        nowPlaying = media,
                        onMinimize = {
                            LauncherNotificationHub.setLiveSessionCollapsed(LiveNotificationTelemetry.SESSION_MUSIC, true)
                        },
                    )
                }
            }
        }
    }
}

/**
 * Wraps any Live Activity card with 120Hz elastic horizontal drag-to-minimize physics + haptic tick.
 */
@Composable
private fun SwipeCollapsibleLiveContainer(
    sessionKey: String,
    insideHorizontalPager: Boolean = false,
    onMinimize: () -> Unit,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val offsetX = remember(sessionKey) { Animatable(0f) }
    val thresholdPx = with(density) { 64.dp.toPx() }
    var tensionFired by remember(sessionKey) { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val progress = (abs(offsetX.value) / (thresholdPx * 1.6f)).coerceIn(0f, 1f)
                translationX = offsetX.value
                scaleX = 1f - 0.05f * progress
                scaleY = 1f - 0.05f * progress
                alpha = (1f - 0.55f * progress).coerceIn(0.35f, 1f)
            }
            .pointerInput(sessionKey, insideHorizontalPager) {
                if (insideHorizontalPager) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { tensionFired = false },
                    onDragEnd = {
                        if (abs(offsetX.value) >= thresholdPx) {
                            HapticsEngine.stage1Snap(context)
                            onMinimize()
                            scope.launch { offsetX.snapTo(0f) }
                        } else {
                            scope.launch { offsetX.animateTo(0f, waveSpring()) }
                        }
                    },
                    onDragCancel = {
                        scope.launch { offsetX.animateTo(0f, waveSpring()) }
                    },
                ) { change, dragAmount ->
                    change.consume()
                    val damped = offsetX.value + dragAmount * 0.85f
                    if (!tensionFired && abs(damped) >= thresholdPx) {
                        tensionFired = true
                        HapticsEngine.swipeTensionTick(context)
                    } else if (tensionFired && abs(damped) < thresholdPx * 0.8f) {
                        tensionFired = false
                    }
                    scope.launch { offsetX.snapTo(damped) }
                }
            },
    ) {
        content()
    }
}

/**
 * Dynamic-Island-inspired Orbit Row displaying compact living micro-chips for minimized
 * Navigation, Music, and Download cards:
 * - Single tap: smoothly expands the card back onto the Home screen.
 * - Long press: fires the original notification `PendingIntent` directly!
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun WaveCollapsedLiveOrbitRow(
    collapsedCall: ActiveCallOrMeetingState? = null,
    collapsedPostCall: RecentPostCallWidgetState? = null,
    collapsedNav: ActiveNavigationState?,
    collapsedDeliveries: List<ActiveRideOrDeliveryState> = emptyList(),
    collapsedDownloads: List<ActiveDownloadItem>,
    collapsedMusic: NowPlayingState?,
    collapsedCalendarLead: VolnaCalendarEvent? = null,
    accent: Color,
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val primaryText = adaptivePrimaryTextColor()

    val eqTransition = rememberInfiniteTransition(label = "orbitEq")
    val eqPhase by eqTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "orbitEqPhase",
    )

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("collapsed-live-orbit-row"),
    ) {
        // 0. Minimized Active Call / Video Conference Orbit Chip (with live ticking MM:SS timer!)
        if (collapsedCall != null) {
            val callTint = remember(collapsedCall.brandTint, isDark) {
                resolveAdaptiveAccent(collapsedCall.brandTint, isDarkSurface = isDark)
            }
            val liveTimer = rememberLiveCallTimerText(
                chronometerBaseWallMs = collapsedCall.chronometerBaseWallMs,
                inlineDurationBadge = collapsedCall.inlineDurationBadge,
            )
            val callChipText = buildString {
                if (!liveTimer.isNullOrBlank()) {
                    append(liveTimer)
                    append(" · ")
                }
                append(collapsedCall.callerOrMeetingTitle.take(16))
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .specularGlass(
                        shape = RoundedCornerShape(50),
                        accentTint = collapsedCall.brandTint,
                        fillAlpha = if (isDark) 0.74f else 0.88f,
                        cornerRadiusDp = 50.dp,
                    )
                    .border(0.95.dp, callTint.copy(alpha = 0.52f), RoundedCornerShape(50))
                    .combinedClickable(
                        onClick = {
                            HapticsEngine.stage1Snap(context)
                            LauncherNotificationHub.setLiveSessionCollapsed(LiveNotificationTelemetry.SESSION_CALL, false)
                        },
                        onLongClick = {
                            HapticsEngine.stage1Snap(context)
                            LauncherNotificationHub.fireNotificationClick(
                                context = context,
                                intent = collapsedCall.contentIntent,
                                notificationKey = collapsedCall.key,
                                fallbackPackage = collapsedCall.packageName,
                            )
                        },
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("orbit-chip-call"),
            ) {
                if (collapsedCall.isVideoCall) {
                    VideoCallVectorGlyph(size = 13.5.dp, color = callTint)
                } else {
                    PhoneVectorGlyph(size = 13.5.dp, color = callTint)
                }
                Text(
                    text = callChipText,
                    color = primaryText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                ExpandChevronMicroGlyph(color = callTint)
            }
        }

        // 0b. Minimized Missed-Call (`↙`) or Unknown-Incoming (`📞`) Orbit Chip
        if (collapsedPostCall != null) {
            val isMissed = collapsedPostCall.mode == PostCallWidgetMode.MISSED_CALL
            val baseTint = if (isMissed) Color(0xFFFB7185) else Color(0xFF38BDF8)
            val chipTint = remember(baseTint, isDark) {
                resolveAdaptiveAccent(baseTint, isDarkSurface = isDark)
            }
            val orbitLabel = buildString {
                val who = collapsedPostCall.contactName ?: collapsedPostCall.phone?.displayFormatted.orEmpty()
                append(who.take(18))
                if (isMissed && collapsedPostCall.missedCount > 1) {
                    append(" ×${collapsedPostCall.missedCount}")
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .specularGlass(
                        shape = RoundedCornerShape(50),
                        accentTint = baseTint,
                        fillAlpha = if (isDark) 0.74f else 0.88f,
                        cornerRadiusDp = 50.dp,
                    )
                    .border(0.95.dp, chipTint.copy(alpha = 0.50f), RoundedCornerShape(50))
                    .combinedClickable(
                        onClick = {
                            HapticsEngine.stage1Snap(context)
                            LauncherNotificationHub.setLiveSessionCollapsed(
                                LiveNotificationTelemetry.SESSION_POST_CALL,
                                false,
                            )
                        },
                        onLongClick = {
                            HapticsEngine.stage1Snap(context)
                            val ph = collapsedPostCall.phone
                            when {
                                ph != null -> ExternalRouters.dialPhone(context, ph)
                                collapsedPostCall.callBackActionIntent != null ->
                                    LauncherNotificationHub.fireNotificationClick(
                                        context = context,
                                        intent = collapsedPostCall.callBackActionIntent,
                                        notificationKey = collapsedPostCall.sourceNotificationKey,
                                        fallbackPackage = collapsedPostCall.packageName,
                                    )
                                collapsedPostCall.contentIntent != null ->
                                    LauncherNotificationHub.fireNotificationClick(
                                        context = context,
                                        intent = collapsedPostCall.contentIntent,
                                        notificationKey = collapsedPostCall.sourceNotificationKey,
                                        fallbackPackage = collapsedPostCall.packageName,
                                    )
                            }
                        },
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("orbit-chip-post-call"),
            ) {
                if (isMissed) {
                    MissedCallBounceVectorGlyph(size = 13.5.dp, color = chipTint)
                } else {
                    PhoneVectorGlyph(size = 13.5.dp, color = chipTint)
                }
                Text(
                    text = orbitLabel,
                    color = primaryText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                ExpandChevronMicroGlyph(color = chipTint)
            }
        }

        // 1. Minimized Navigation Orbit Chip
        if (collapsedNav != null) {
            val navSummary = buildString {
                if (!collapsedNav.distanceStep.isNullOrBlank()) {
                    append(collapsedNav.distanceStep)
                } else {
                    append(collapsedNav.primaryInstruction.take(18))
                }
                val tripPart = collapsedNav.remainingDuration ?: collapsedNav.arrivalTime
                if (!tripPart.isNullOrBlank()) {
                    append(" · ")
                    append(tripPart)
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .specularGlass(
                        shape = RoundedCornerShape(50),
                        accentTint = collapsedNav.brandTint,
                        fillAlpha = if (isDark) 0.72f else 0.86f,
                        cornerRadiusDp = 50.dp,
                    )
                    .border(0.9.dp, collapsedNav.brandTint.copy(alpha = 0.48f), RoundedCornerShape(50))
                    .combinedClickable(
                        onClick = {
                            HapticsEngine.stage1Snap(context)
                            LauncherNotificationHub.setLiveSessionCollapsed(LiveNotificationTelemetry.SESSION_NAVIGATION, false)
                        },
                        onLongClick = {
                            HapticsEngine.stage1Snap(context)
                            LauncherNotificationHub.fireNotificationClick(
                                context = context,
                                intent = collapsedNav.contentIntent,
                                notificationKey = collapsedNav.key,
                                autoCancel = collapsedNav.autoCancel,
                                fallbackPackage = collapsedNav.packageName,
                            )
                        },
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("orbit-chip-navigation"),
            ) {
                val orbitReadableBrand = remember(collapsedNav.brandTint, isDark) {
                    resolveAdaptiveAccent(collapsedNav.brandTint, isDarkSurface = isDark)
                }
                val orbitPedestalRef = if (isDark) Color(0xFF141923) else Color(0xFFF3F6FC)
                val normalizedOrbitArrow = rememberNormalizedNavigatorBitmap(
                    source = collapsedNav.maneuverBitmap,
                    brandColor = orbitReadableBrand,
                    pedestalBg = orbitPedestalRef,
                    isDark = isDark,
                )
                if (normalizedOrbitArrow != null) {
                    Image(
                        bitmap = normalizedOrbitArrow,
                        contentDescription = collapsedNav.appName,
                        modifier = Modifier.size(15.dp),
                    )
                } else {
                    ManeuverArrowGlyph(maneuver = collapsedNav.maneuver, size = 14.dp, color = orbitReadableBrand)
                }
                Text(
                    text = navSummary,
                    color = primaryText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                ExpandChevronMicroGlyph(color = collapsedNav.brandTint)
            }
        }

        // 1b. Minimized Taxi & Delivery Orbit Chip
        if (collapsedDeliveries.isNotEmpty()) {
            val leadOrder = collapsedDeliveries.first()
            val orderTint = remember(leadOrder.brandTint, isDark) {
                resolveAdaptiveAccent(leadOrder.brandTint, isDarkSurface = isDark)
            }
            val chipSummary = buildString {
                append(leadOrder.etaBadge ?: leadOrder.vehicleOrPlateBadge ?: leadOrder.primaryStatus.take(18))
                if (collapsedDeliveries.size > 1) {
                    append(" (+${collapsedDeliveries.size - 1})")
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .specularGlass(
                        shape = RoundedCornerShape(50),
                        accentTint = leadOrder.brandTint,
                        fillAlpha = if (isDark) 0.72f else 0.86f,
                        cornerRadiusDp = 50.dp,
                    )
                    .border(0.9.dp, orderTint.copy(alpha = 0.46f), RoundedCornerShape(50))
                    .combinedClickable(
                        onClick = {
                            HapticsEngine.stage1Snap(context)
                            LauncherNotificationHub.setLiveSessionCollapsed(LiveNotificationTelemetry.SESSION_RIDE_DELIVERY, false)
                        },
                        onLongClick = {
                            HapticsEngine.stage1Snap(context)
                            LauncherNotificationHub.fireNotificationClick(
                                context = context,
                                intent = leadOrder.contentIntent,
                                notificationKey = leadOrder.key,
                                autoCancel = leadOrder.autoCancel,
                                fallbackPackage = leadOrder.packageName,
                            )
                        },
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("orbit-chip-ride-delivery"),
            ) {
                RideOrDeliveryVectorGlyph(kind = leadOrder.kind, size = 14.dp, color = orderTint)
                Text(
                    text = chipSummary,
                    color = primaryText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                ExpandChevronMicroGlyph(color = orderTint)
            }
        }

        // 2. Minimized Downloads Orbit Chip
        if (collapsedDownloads.isNotEmpty()) {
            val lead = collapsedDownloads.first()
            val avgPct = collapsedDownloads.mapNotNull { it.progressPercent }.takeIf { it.isNotEmpty() }?.average()?.toInt()
            val dlLabel = buildString {
                if (avgPct != null) {
                    append("$avgPct%")
                } else {
                    append(lead.title.take(14))
                }
                if (collapsedDownloads.size > 1) {
                    append(" (${collapsedDownloads.size})")
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .specularGlass(
                        shape = RoundedCornerShape(50),
                        accentTint = accent,
                        fillAlpha = if (isDark) 0.72f else 0.86f,
                        cornerRadiusDp = 50.dp,
                    )
                    .border(0.9.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(50))
                    .combinedClickable(
                        onClick = {
                            HapticsEngine.stage1Snap(context)
                            LauncherNotificationHub.setLiveSessionCollapsed(LiveNotificationTelemetry.SESSION_DOWNLOADS, false)
                        },
                        onLongClick = {
                            HapticsEngine.stage1Snap(context)
                            LauncherNotificationHub.fireNotificationClick(
                                context = context,
                                intent = lead.contentIntent,
                                notificationKey = lead.key,
                                autoCancel = lead.autoCancel,
                                fallbackPackage = lead.packageName,
                            )
                        },
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("orbit-chip-downloads"),
            ) {
                Canvas(Modifier.size(14.dp)) {
                    val sw = 2.dp.toPx()
                    drawCircle(color = primaryText.copy(alpha = 0.16f), style = Stroke(width = sw))
                    val sweep = if (avgPct != null) (avgPct / 100f) * 360f else 110f
                    val start = if (avgPct != null) -90f else (eqPhase / (2f * PI.toFloat())) * 360f
                    drawArc(
                        color = accent,
                        startAngle = start,
                        sweepAngle = sweep.coerceAtLeast(24f),
                        useCenter = false,
                        style = Stroke(width = sw, cap = StrokeCap.Round),
                    )
                }
                Text(
                    text = dlLabel,
                    color = primaryText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                ExpandChevronMicroGlyph(color = accent)
            }
        }

        // 3. Minimized Music Orbit Chip (with inline Play/Pause tap + 1-tap restore!)
        if (collapsedMusic != null) {
            val mColor = collapsedMusic.accentTint
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .specularGlass(
                        shape = RoundedCornerShape(50),
                        accentTint = mColor,
                        fillAlpha = if (isDark) 0.72f else 0.86f,
                        cornerRadiusDp = 50.dp,
                    )
                    .border(0.9.dp, mColor.copy(alpha = 0.44f), RoundedCornerShape(50))
                    .combinedClickable(
                        onClick = {
                            HapticsEngine.stage1Snap(context)
                            LauncherNotificationHub.setLiveSessionCollapsed(LiveNotificationTelemetry.SESSION_MUSIC, false)
                        },
                        onLongClick = {
                            HapticsEngine.stage1Snap(context)
                            LauncherNotificationHub.fireNotificationClick(
                                context = context,
                                intent = collapsedMusic.notificationIntent ?: collapsedMusic.sessionActivity,
                                fallbackPackage = collapsedMusic.packageName,
                            )
                        },
                    )
                    .padding(start = 8.dp, end = 9.dp, top = 5.dp, bottom = 5.dp)
                    .testTag("orbit-chip-music"),
            ) {
                if (collapsedMusic.albumArt != null) {
                    Image(
                        bitmap = collapsedMusic.albumArt,
                        contentDescription = collapsedMusic.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(18.dp).clip(CircleShape),
                    )
                } else {
                    HeadphonesVectorGlyph(size = 14.dp, color = mColor)
                }

                // Animated 3-bar equalizer pulse when playing
                Canvas(Modifier.width(11.dp).height(12.dp)) {
                    val barW = 2.2.dp.toPx()
                    val xs = floatArrayOf(barW * 0.6f, size.width * 0.5f, size.width - barW * 0.6f)
                    xs.forEachIndexed { i, cx ->
                        val frac = if (collapsedMusic.isPlaying) {
                            0.35f + 0.65f * abs(sin(eqPhase + i * 1.05f))
                        } else {
                            0.30f
                        }
                        val bh = size.height * frac
                        drawLine(
                            color = mColor,
                            start = Offset(cx, (size.height + bh) / 2f),
                            end = Offset(cx, (size.height - bh) / 2f),
                            strokeWidth = barW,
                            cap = StrokeCap.Round,
                        )
                    }
                }

                Text(
                    text = collapsedMusic.title.take(18),
                    color = primaryText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(mColor.copy(alpha = 0.24f))
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            LauncherNotificationHub.playOrToggleMedia()
                        },
                ) {
                    PlayPauseVectorGlyph(isPlaying = collapsedMusic.isPlaying, size = 10.dp, color = primaryText)
                }
            }
        }

        // 4. Minimized Calendar Agenda Orbit Chip (with optional 1-tap webinar button!)
        if (collapsedCalendarLead != null) {
            val calColor = Color(collapsedCalendarLead.calendarColorArgb)
            val nowMs = System.currentTimeMillis()
            val timeShort = VolnaCalendarAgendaBridge.formatCompactEventTime(
                event = collapsedCalendarLead,
                nowMs = nowMs,
                tomorrowShortWord = stringResource(R.string.cal_tomorrow_short),
                allDayWord = stringResource(R.string.cal_all_day),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .specularGlass(
                        shape = RoundedCornerShape(50),
                        accentTint = calColor,
                        fillAlpha = if (isDark) 0.72f else 0.86f,
                        cornerRadiusDp = 50.dp,
                    )
                    .border(0.9.dp, calColor.copy(alpha = 0.46f), RoundedCornerShape(50))
                    .combinedClickable(
                        onClick = {
                            HapticsEngine.stage1Snap(context)
                            LauncherNotificationHub.setLiveSessionCollapsed(LiveNotificationTelemetry.SESSION_CALENDAR, false)
                        },
                        onLongClick = {
                            val link = collapsedCalendarLead.meetingLink
                            if (link != null) {
                                VolnaCalendarAgendaBridge.joinMeetingLink(context, link)
                            } else {
                                VolnaCalendarAgendaBridge.openCalendarEvent(context, collapsedCalendarLead)
                            }
                        },
                    )
                    .padding(start = 10.dp, end = 9.dp, top = 5.dp, bottom = 5.dp)
                    .testTag("orbit-chip-calendar"),
            ) {
                CalendarVectorGlyph(size = 13.5.dp, color = calColor)
                Text(
                    text = "$timeShort · ${collapsedCalendarLead.title.take(18)}",
                    color = primaryText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                collapsedCalendarLead.meetingLink?.let { link ->
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF10B981).copy(alpha = 0.24f))
                            .clickable {
                                VolnaCalendarAgendaBridge.joinMeetingLink(context, link)
                            },
                    ) {
                        VideoCallVectorGlyph(size = 11.dp, color = Color(0xFF10B981))
                    }
                } ?: ExpandChevronMicroGlyph(color = calColor)
            }
        }
    }
}

@Composable
fun MinimizeCardMicroButton(
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primaryText = adaptivePrimaryTextColor()
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(primaryText.copy(alpha = 0.08f))
            .border(0.7.dp, tint.copy(alpha = 0.28f), CircleShape)
            .clickable(
                onClickLabel = stringResource(R.string.live_card_minimize_cd),
                onClick = onClick,
            ),
    ) {
        Canvas(Modifier.size(10.dp)) {
            val sw = 1.6.dp.toPx()
            // Sleek collapse chevron-bar glyph
            drawLine(
                color = primaryText.copy(alpha = 0.78f),
                start = Offset(size.width * 0.16f, size.height * 0.50f),
                end = Offset(size.width * 0.84f, size.height * 0.50f),
                strokeWidth = sw,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun ExpandChevronMicroGlyph(color: Color) {
    Canvas(Modifier.size(9.dp)) {
        val p = Path().apply {
            moveTo(size.width * 0.20f, size.height * 0.36f)
            lineTo(size.width * 0.50f, size.height * 0.68f)
            lineTo(size.width * 0.80f, size.height * 0.36f)
        }
        drawPath(
            path = p,
            color = color,
            style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WaveLiveNavigationCard(
    nav: ActiveNavigationState,
    onMinimize: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val primaryText = adaptivePrimaryTextColor()
    val rawBrandColor = nav.brandTint
    val brandColor = remember(rawBrandColor, isDark) {
        resolveAdaptiveAccent(rawBrandColor, isDarkSurface = isDark)
    }
    val shape = RoundedCornerShape(22.dp)
    val arrowPedestalBase = if (isDark) {
        Color(0xFF0D111A).copy(alpha = 0.50f)
    } else {
        Color.White.copy(alpha = 0.74f)
    }
    val arrowPedestalRef = remember(rawBrandColor, isDark) {
        if (isDark) {
            Color(
                red = 0.07f + rawBrandColor.red * 0.16f,
                green = 0.09f + rawBrandColor.green * 0.16f,
                blue = 0.13f + rawBrandColor.blue * 0.16f,
                alpha = 1f,
            )
        } else {
            Color(
                red = (0.95f * 0.84f + rawBrandColor.red * 0.16f).coerceIn(0f, 1f),
                green = (0.96f * 0.84f + rawBrandColor.green * 0.16f).coerceIn(0f, 1f),
                blue = (0.98f * 0.84f + rawBrandColor.blue * 0.16f).coerceIn(0f, 1f),
                alpha = 1f,
            )
        }
    }
    val normalizedManeuverBitmap = rememberNormalizedNavigatorBitmap(
        source = nav.maneuverBitmap,
        brandColor = rawBrandColor,
        pedestalBg = arrowPedestalRef,
        isDark = isDark,
    )
    val laneStripRef = if (isDark) Color(0xFF10141E) else Color(0xFFE5E9F2)
    val normalizedLaneBitmap = rememberNormalizedNavigatorBitmap(
        source = nav.laneBitmap,
        brandColor = primaryText,
        pedestalBg = laneStripRef,
        isDark = isDark,
    )

    val pulseTransition = rememberInfiniteTransition(label = "navBeacon")
    val beaconAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "navBeaconAlpha",
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(9.dp),
        modifier = modifier
            .fillMaxWidth()
            .specularGlass(
                shape = shape,
                accentTint = brandColor,
                fillAlpha = if (isDark) 0.72f else 0.86f,
                cornerRadiusDp = 22.dp,
            )
            .border(1.dp, brandColor.copy(alpha = 0.40f), shape)
            .clickable {
                HapticsEngine.stage1Snap(context)
                LauncherNotificationHub.fireNotificationClick(
                    context = context,
                    intent = nav.contentIntent,
                    notificationKey = nav.key,
                    autoCancel = nav.autoCancel,
                    fallbackPackage = nav.packageName,
                )
            }
            .padding(13.dp)
            .testTag("live-navigation-card"),
    ) {
        // 1. Top Header Bar: App Badge + Camera/Alert or Public Transit Pill + Minimize Button
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (nav.appIcon != null) {
                Image(
                    bitmap = nav.appIcon,
                    contentDescription = nav.appName,
                    modifier = Modifier.size(15.dp).clip(RoundedCornerShape(4.dp)),
                )
            } else {
                Canvas(Modifier.size(6.5.dp)) {
                    drawCircle(color = brandColor.copy(alpha = beaconAlpha))
                }
            }
            Text(
                text = nav.appName,
                color = brandColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (!nav.roadAlertBadge.isNullOrBlank()) {
                val warnColor = Color(0xFFFFB74D)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(warnColor.copy(alpha = if (isDark) 0.22f else 0.18f))
                        .border(0.75.dp, warnColor.copy(alpha = 0.50f), RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = nav.roadAlertBadge,
                        color = if (isDark) warnColor else Color(0xFFB45309),
                        fontSize = 10.8.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            } else if (!nav.transitBadge.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(brandColor.copy(alpha = if (isDark) 0.20f else 0.14f))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = nav.transitBadge,
                        color = primaryText,
                        fontSize = 10.8.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            if (onMinimize != null) {
                MinimizeCardMicroButton(
                    tint = brandColor,
                    onClick = {
                        HapticsEngine.stage1Snap(context)
                        onMinimize()
                    },
                )
            }
        }

        // 2. Hero Maneuver Section: 52dp Turn Pedestal + Bold Distance & Street Hierarchy
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(arrowPedestalBase)
                    .background(rawBrandColor.copy(alpha = if (isDark) 0.24f else 0.15f))
                    .border(1.dp, brandColor.copy(alpha = 0.42f), RoundedCornerShape(15.dp)),
            ) {
                if (normalizedManeuverBitmap != null) {
                    Image(
                        bitmap = normalizedManeuverBitmap,
                        contentDescription = nav.primaryInstruction,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(32.dp),
                    )
                } else {
                    ManeuverArrowGlyph(
                        maneuver = nav.maneuver,
                        size = 26.dp,
                        color = brandColor,
                    )
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.weight(1f),
            ) {
                if (!nav.distanceStep.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = nav.distanceStep,
                            color = primaryText,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.4).sp,
                        )
                        if (!nav.nextTurnOrLaneHint.isNullOrBlank()) {
                            Text(
                                text = nav.nextTurnOrLaneHint,
                                color = brandColor,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(bottom = 2.5.dp),
                            )
                        }
                    }
                    val showDistinctInstruction = nav.primaryInstruction.isNotBlank() &&
                        !nav.primaryInstruction.equals(nav.distanceStep, ignoreCase = true) &&
                        !nav.primaryInstruction.equals(nav.appName, ignoreCase = true) &&
                        !nav.primaryInstruction.equals(nav.remainingDistance, ignoreCase = true)
                    if (showDistinctInstruction) {
                        Text(
                            text = nav.primaryInstruction,
                            color = primaryText.copy(alpha = 0.94f),
                            fontSize = 14.5.sp,
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                } else {
                    Text(
                        text = nav.primaryInstruction,
                        color = primaryText,
                        fontSize = 16.sp,
                        lineHeight = 20.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!nav.nextTurnOrLaneHint.isNullOrBlank()) {
                        Text(
                            text = nav.nextTurnOrLaneHint,
                            color = brandColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (!nav.secondaryDetail.isNullOrBlank()) {
                    Text(
                        text = nav.secondaryDetail,
                        color = MutedFrostText,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // 3. Visual Lane Guidance Strip / Route Bar extracted from custom RemoteViews (Yandex / 2GIS / Google Maps)
        if (normalizedLaneBitmap != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(11.dp))
                    .background(Color.Black.copy(alpha = if (isDark) 0.28f else 0.08f))
                    .border(0.75.dp, primaryText.copy(alpha = 0.10f), RoundedCornerShape(11.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Image(
                    bitmap = normalizedLaneBitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.height(24.dp),
                )
            }
        }

        // 4. Structured 3-Gauge Trip Dashboard (Time Left · Remaining Distance · Arrival Time)
        val hasStructuredGauges = !nav.remainingDuration.isNullOrBlank() ||
            !nav.remainingDistance.isNullOrBlank() ||
            !nav.arrivalTime.isNullOrBlank()

        if (hasStructuredGauges) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                nav.remainingDuration?.takeIf { it.isNotBlank() }?.let { dur ->
                    NavMetricPill(
                        label = stringResource(R.string.nav_metric_time),
                        value = dur,
                        accent = brandColor,
                        primaryText = primaryText,
                        isDark = isDark,
                        highlight = true,
                    )
                }
                nav.remainingDistance?.takeIf { it.isNotBlank() }?.let { dist ->
                    NavMetricPill(
                        label = stringResource(R.string.nav_metric_distance),
                        value = dist,
                        accent = brandColor,
                        primaryText = primaryText,
                        isDark = isDark,
                        highlight = false,
                    )
                }
                nav.arrivalTime?.takeIf { it.isNotBlank() }?.let { eta ->
                    NavMetricPill(
                        label = stringResource(R.string.nav_metric_eta),
                        value = eta,
                        accent = brandColor,
                        primaryText = primaryText,
                        isDark = isDark,
                        highlight = false,
                    )
                }
            }
        } else if (!nav.etaSummary.isNullOrBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(brandColor.copy(alpha = if (isDark) 0.18f else 0.12f))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Canvas(Modifier.size(5.5.dp)) {
                    drawCircle(color = brandColor.copy(alpha = beaconAlpha))
                }
                Text(
                    text = nav.etaSummary,
                    color = primaryText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // 5. Multi-Segment Traffic / Route Progress Bar (Android 16 ProgressStyle segments or classic progress)
        if (nav.trafficSegments.isNotEmpty()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.5.dp)
                    .clip(CircleShape),
            ) {
                nav.trafficSegments.forEach { seg ->
                    Box(
                        modifier = Modifier
                            .weight(seg.weight.coerceAtLeast(0.05f))
                            .fillMaxHeight()
                            .background(Color(seg.colorArgb)),
                    )
                }
            }
        } else if (nav.routeProgress != null) {
            val animRoute by animateFloatAsState(
                targetValue = nav.routeProgress.coerceIn(0.03f, 1f),
                animationSpec = waveSpring(),
                label = "navRouteProgress",
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(primaryText.copy(alpha = 0.10f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(animRoute)
                        .clip(CircleShape)
                        .background(brandColor),
                )
            }
        }

        // 6. Quick Action Buttons from the Original Navigator Notification (e.g. "Завершить", "Звук")
        if (nav.actions.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                nav.actions.forEach { act ->
                    val chipColor = if (act.isDestructive) Color(0xFFFF8A80) else brandColor
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(chipColor.copy(alpha = 0.16f))
                            .clickable {
                                HapticsEngine.stage1Snap(context)
                                LauncherNotificationHub.fireActionClick(context, act.actionIntent)
                            }
                            .padding(horizontal = 11.dp, vertical = 5.5.dp),
                    ) {
                        Text(
                            text = act.title,
                            color = if (act.isDestructive) chipColor else primaryText,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NavMetricPill(
    label: String,
    value: String,
    accent: Color,
    primaryText: Color,
    isDark: Boolean,
    highlight: Boolean,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (highlight) {
                    accent.copy(alpha = if (isDark) 0.22f else 0.15f)
                } else {
                    primaryText.copy(alpha = if (isDark) 0.07f else 0.06f)
                },
            )
            .border(
                width = 0.7.dp,
                color = if (highlight) accent.copy(alpha = 0.38f) else primaryText.copy(alpha = 0.10f),
                shape = RoundedCornerShape(10.dp),
            )
            .padding(horizontal = 9.dp, vertical = 4.5.dp),
    ) {
        Text(
            text = label,
            color = MutedFrostText,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
        Text(
            text = value,
            color = if (highlight) primaryText else primaryText.copy(alpha = 0.92f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

/**
 * GigaAM-inspired Shimmering Specular Glass Downloads & App Updates Card with Minimize support
 * and SystemUI-grade `PendingIntent` click handling.
 */
@Composable
fun WaveLiveDownloadsCard(
    downloads: List<ActiveDownloadItem>,
    accent: Color,
    onMinimize: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val primaryText = adaptivePrimaryTextColor()
    val visibleItems = downloads.take(3)
    val extraCount = (downloads.size - visibleItems.size).coerceAtLeast(0)

    val shimmerTransition = rememberInfiniteTransition(label = "dlCaustic")
    val shimmerPhase by shimmerTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "dlShimmerPhase",
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(9.dp),
        modifier = modifier
            .fillMaxWidth()
            .specularGlass(
                shape = RoundedCornerShape(18.dp),
                accentTint = accent,
                fillAlpha = if (isDark) 0.68f else 0.82f,
                cornerRadiusDp = 18.dp,
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("live-downloads-card"),
    ) {
        visibleItems.forEachIndexed { idx, item ->
            key(item.key) {
                if (idx > 0) {
                    HorizontalDivider(color = primaryText.copy(alpha = 0.08f))
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            LauncherNotificationHub.fireNotificationClick(
                                context = context,
                                intent = item.contentIntent,
                                notificationKey = item.key,
                                autoCancel = item.autoCancel,
                                fallbackPackage = item.packageName,
                            )
                        },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (item.appIcon != null) {
                            Image(
                                bitmap = item.appIcon,
                                contentDescription = item.appName,
                                modifier = Modifier.size(18.dp).clip(RoundedCornerShape(4.5.dp)),
                            )
                        } else {
                            DownloadArrowVectorGlyph(size = 15.dp, color = accent)
                        }

                        Text(
                            text = item.title,
                            color = primaryText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )

                        if (item.progressPercent != null) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(accent.copy(alpha = if (isDark) 0.22f else 0.15f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = "${item.progressPercent}%",
                                    color = accent,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        } else {
                            DownloadArrowVectorGlyph(size = 13.dp, color = accent)
                        }

                        if (idx == 0 && onMinimize != null) {
                            MinimizeCardMicroButton(
                                tint = accent,
                                onClick = {
                                    HapticsEngine.stage1Snap(context)
                                    onMinimize()
                                },
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = item.detailLine,
                            color = MutedFrostText,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        item.actions.forEach { act ->
                            Text(
                                text = act.title,
                                color = if (act.isDestructive) Color(0xFFFF8A80) else accent,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable {
                                        HapticsEngine.stage1Snap(context)
                                        LauncherNotificationHub.fireActionClick(context, act.actionIntent)
                                    }
                                    .padding(horizontal = 5.dp, vertical = 2.dp),
                            )
                        }
                    }

                    val targetFrac = (item.progressFraction ?: 0f).coerceIn(0.03f, 1f)
                    val smoothFrac by animateFloatAsState(
                        targetValue = targetFrac,
                        animationSpec = waveSpring(),
                        label = "dlSmoothFrac",
                    )

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.5.dp)
                            .clip(CircleShape),
                    ) {
                        val r = CornerRadius(size.height / 2f, size.height / 2f)
                        drawRoundRect(
                            color = primaryText.copy(alpha = 0.12f),
                            size = size,
                            cornerRadius = r,
                        )
                        if (item.isIndeterminate) {
                            val segW = size.width * 0.36f
                            val startX = -segW + (size.width + segW) * shimmerPhase
                            drawRoundRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(accent.copy(alpha = 0.25f), accent, accent.copy(alpha = 0.25f)),
                                    startX = startX,
                                    endX = startX + segW,
                                ),
                                topLeft = Offset(startX.coerceAtLeast(0f), 0f),
                                size = Size((startX + segW).coerceAtMost(size.width) - startX.coerceAtLeast(0f), size.height),
                                cornerRadius = r,
                            )
                        } else {
                            val barW = (size.width * smoothFrac).coerceAtLeast(size.height)
                            val sheenCenter = barW * shimmerPhase
                            val sheenHalf = (barW * 0.35f).coerceAtLeast(16.dp.toPx())
                            drawRoundRect(
                                color = accent,
                                size = Size(barW, size.height),
                                cornerRadius = r,
                            )
                            drawRoundRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.42f),
                                        Color.Transparent,
                                    ),
                                    startX = sheenCenter - sheenHalf,
                                    endX = sheenCenter + sheenHalf,
                                ),
                                size = Size(barW, size.height),
                                cornerRadius = r,
                            )
                        }
                    }
                }
            }
        }

        if (extraCount > 0) {
            Text(
                text = stringResource(R.string.live_downloads_more_fmt, extraCount),
                color = MutedFrostText,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

/**
 * Custom 120Hz Canvas Vector Maneuver Glyph for turn-by-turn navigation fallback when a navigator
 * notification omits a `largeIcon` or `RemoteViews` arrow bitmap.
 */
@Composable
fun ManeuverArrowGlyph(
    maneuver: ManeuverDirection,
    size: Dp,
    color: Color,
) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (maneuver) {
            ManeuverDirection.ARRIVED -> {
                drawCircle(color = color, radius = w * 0.30f, center = Offset(w * 0.5f, h * 0.44f), style = stroke)
                drawCircle(color = color, radius = w * 0.11f, center = Offset(w * 0.5f, h * 0.44f))
            }

            ManeuverDirection.ROUNDABOUT -> {
                drawCircle(color = color, radius = w * 0.23f, center = Offset(w * 0.5f, h * 0.52f), style = stroke)
                val p = Path().apply {
                    moveTo(w * 0.5f, h * 0.88f)
                    lineTo(w * 0.5f, h * 0.75f)
                    moveTo(w * 0.5f, h * 0.29f)
                    lineTo(w * 0.5f, h * 0.12f)
                    moveTo(w * 0.36f, h * 0.24f)
                    lineTo(w * 0.5f, h * 0.11f)
                    lineTo(w * 0.64f, h * 0.24f)
                }
                drawPath(p, color = color, style = stroke)
            }

            ManeuverDirection.UTURN -> {
                val p = Path().apply {
                    moveTo(w * 0.66f, h * 0.84f)
                    lineTo(w * 0.66f, h * 0.38f)
                    cubicTo(w * 0.66f, h * 0.16f, w * 0.30f, h * 0.16f, w * 0.30f, h * 0.38f)
                    lineTo(w * 0.30f, h * 0.70f)
                    moveTo(w * 0.17f, h * 0.57f)
                    lineTo(w * 0.30f, h * 0.72f)
                    lineTo(w * 0.43f, h * 0.57f)
                }
                drawPath(p, color = color, style = stroke)
            }

            ManeuverDirection.LEFT, ManeuverDirection.SHARP_LEFT -> {
                val p = Path().apply {
                    moveTo(w * 0.64f, h * 0.86f)
                    lineTo(w * 0.64f, h * 0.44f)
                    quadraticTo(w * 0.64f, h * 0.32f, w * 0.50f, h * 0.32f)
                    lineTo(w * 0.20f, h * 0.32f)
                    moveTo(w * 0.35f, h * 0.18f)
                    lineTo(w * 0.18f, h * 0.32f)
                    lineTo(w * 0.35f, h * 0.46f)
                }
                drawPath(p, color = color, style = stroke)
            }

            ManeuverDirection.RIGHT, ManeuverDirection.SHARP_RIGHT -> {
                val p = Path().apply {
                    moveTo(w * 0.36f, h * 0.86f)
                    lineTo(w * 0.36f, h * 0.44f)
                    quadraticTo(w * 0.36f, h * 0.32f, w * 0.50f, h * 0.32f)
                    lineTo(w * 0.80f, h * 0.32f)
                    moveTo(w * 0.65f, h * 0.18f)
                    lineTo(w * 0.82f, h * 0.32f)
                    lineTo(w * 0.65f, h * 0.46f)
                }
                drawPath(p, color = color, style = stroke)
            }

            ManeuverDirection.SLIGHT_LEFT -> {
                val p = Path().apply {
                    moveTo(w * 0.60f, h * 0.86f)
                    lineTo(w * 0.60f, h * 0.52f)
                    lineTo(w * 0.26f, h * 0.20f)
                    moveTo(w * 0.25f, h * 0.39f)
                    lineTo(w * 0.25f, h * 0.19f)
                    lineTo(w * 0.45f, h * 0.19f)
                }
                drawPath(p, color = color, style = stroke)
            }

            ManeuverDirection.SLIGHT_RIGHT -> {
                val p = Path().apply {
                    moveTo(w * 0.40f, h * 0.86f)
                    lineTo(w * 0.40f, h * 0.52f)
                    lineTo(w * 0.74f, h * 0.20f)
                    moveTo(w * 0.55f, h * 0.19f)
                    lineTo(w * 0.75f, h * 0.19f)
                    lineTo(w * 0.75f, h * 0.39f)
                }
                drawPath(p, color = color, style = stroke)
            }

            ManeuverDirection.STRAIGHT -> {
                val p = Path().apply {
                    moveTo(w * 0.50f, h * 0.86f)
                    lineTo(w * 0.50f, h * 0.16f)
                    moveTo(w * 0.32f, h * 0.34f)
                    lineTo(w * 0.50f, h * 0.15f)
                    lineTo(w * 0.68f, h * 0.34f)
                }
                drawPath(p, color = color, style = stroke)
            }
        }
    }
}


@Composable
fun VolnaCalendarAgendaCard(
    events: List<VolnaCalendarEvent>,
    accent: Color,
    onMinimize: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (events.isEmpty()) return
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val primaryText = adaptivePrimaryTextColor()
    var showAllMore by remember { mutableStateOf(false) }

    val nowMs = System.currentTimeMillis()
    val lead = events.first()
    val leadLive = VolnaCalendarAgendaBridge.isEventLiveNow(lead, nowMs)
    val leadMins = VolnaCalendarAgendaBridge.minutesUntilStart(lead, nowMs)
    val leadImminent = !lead.allDay && !leadLive && leadMins in 0..60
    val emerald = Color(0xFF10B981)
    val leadCalColor = Color(lead.calendarColorArgb)

    val todayWord = stringResource(R.string.cal_today)
    val tomorrowWord = stringResource(R.string.cal_tomorrow)
    val tomorrowShortWord = stringResource(R.string.cal_tomorrow_short)
    val allDayWord = stringResource(R.string.cal_all_day)

    val secondaryEvents = remember(events, showAllMore) {
        val tail = events.drop(1)
        if (showAllMore) tail else tail.take(2)
    }
    val hiddenMoreCount = (events.size - 1 - secondaryEvents.size).coerceAtLeast(0)

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .ephemeralLiveGlass(
                shape = RoundedCornerShape(20.dp),
                accentTint = if (leadLive) emerald else accent,
                fillAlpha = if (isDark) 0.68f else 0.84f,
                cornerRadiusDp = 20.dp,
            )
            .padding(horizontal = 13.dp, vertical = 11.dp)
            .animateContentSize(animationSpec = waveSpring())
            .testTag("home-calendar-agenda-card"),
    ) {
        // Header Row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            CalendarVectorGlyph(size = 14.5.dp, color = if (leadLive) emerald else accent)
            Text(
                text = stringResource(R.string.cal_card_header),
                color = primaryText,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )

            if (leadLive) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(emerald.copy(alpha = 0.20f))
                        .border(0.8.dp, emerald.copy(alpha = 0.50f), RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(emerald))
                    Text(
                        text = stringResource(R.string.cal_live_now_badge),
                        color = emerald,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            } else if (leadImminent) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(accent.copy(alpha = 0.18f))
                        .border(0.8.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = if (leadMins <= 1L) {
                            stringResource(R.string.cal_starting_now_badge)
                        } else {
                            stringResource(R.string.cal_in_minutes_fmt, leadMins.toInt())
                        },
                        color = accent,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Text(
                text = stringResource(R.string.cal_open_app_btn),
                color = MutedFrostText,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { VolnaCalendarAgendaBridge.openCalendarAtTime(context, lead.beginMs) }
                    .padding(horizontal = 6.dp, vertical = 3.dp),
            )

            MinimizeCardMicroButton(
                tint = accent,
                onClick = onMinimize,
            )
        }

        // Hero Nearest Event Spotlight
        val leadSchedule = VolnaCalendarAgendaBridge.formatEventScheduleLine(
            event = lead,
            nowMs = nowMs,
            todayWord = todayWord,
            tomorrowWord = tomorrowWord,
            allDayWord = allDayWord,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(primaryText.copy(alpha = if (isDark) 0.065f else 0.045f))
                .border(
                    width = 0.85.dp,
                    color = (if (leadLive) emerald else leadCalColor).copy(alpha = 0.30f),
                    shape = RoundedCornerShape(14.dp),
                )
                .clickable { VolnaCalendarAgendaBridge.openCalendarEvent(context, lead) }
                .padding(horizontal = 10.dp, vertical = 9.dp)
                .testTag("calendar-hero-event"),
        ) {
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height(if (lead.location != null) 42.dp else 32.dp)
                    .clip(CircleShape)
                    .background(leadCalColor),
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = leadSchedule,
                    color = if (leadLive) emerald else MutedFrostText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = lead.title,
                    color = primaryText,
                    fontSize = 13.8.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 17.5.sp,
                )
                lead.location?.let { loc ->
                    Text(
                        text = loc,
                        color = MutedFrostText,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            lead.meetingLink?.let { link ->
                CalendarWebinarJoinPill(
                    link = link,
                    highlighted = leadLive || (leadImminent && leadMins <= 15),
                    accent = accent,
                    onClick = { VolnaCalendarAgendaBridge.joinMeetingLink(context, link) },
                )
            }
        }

        // Compact Secondary Upcoming Rows
        if (secondaryEvents.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                secondaryEvents.forEach { ev ->
                    val evColor = Color(ev.calendarColorArgb)
                    val compactTime = VolnaCalendarAgendaBridge.formatCompactEventTime(
                        event = ev,
                        nowMs = nowMs,
                        tomorrowShortWord = tomorrowShortWord,
                        allDayWord = allDayWord,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { VolnaCalendarAgendaBridge.openCalendarEvent(context, ev) }
                            .padding(horizontal = 6.dp, vertical = 5.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.5.dp)
                                .clip(CircleShape)
                                .background(evColor),
                        )
                        Text(
                            text = compactTime,
                            color = MutedFrostText,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            softWrap = false,
                        )
                        Text(
                            text = ev.title,
                            color = primaryText.copy(alpha = 0.92f),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        ev.meetingLink?.let { link ->
                            CalendarWebinarJoinPill(
                                link = link,
                                highlighted = false,
                                compact = true,
                                accent = accent,
                                onClick = { VolnaCalendarAgendaBridge.joinMeetingLink(context, link) },
                            )
                        }
                    }
                }
            }
        }

        if (hiddenMoreCount > 0 || (showAllMore && events.size > 3)) {
            Text(
                text = if (showAllMore) {
                    stringResource(R.string.cal_show_less_btn)
                } else {
                    stringResource(R.string.cal_show_more_fmt, hiddenMoreCount)
                },
                color = accent,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        HapticsEngine.stage1Snap(context)
                        showAllMore = !showAllMore
                    }
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun CalendarWebinarJoinPill(
    link: MeetingJoinLink,
    highlighted: Boolean,
    accent: Color,
    compact: Boolean = false,
    onClick: () -> Unit,
) {
    val emerald = Color(0xFF10B981)
    val pillTint = if (highlighted) emerald else accent
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(if (compact) 9.dp else 12.dp))
            .background(pillTint.copy(alpha = if (highlighted) 0.24f else 0.17f))
            .border(
                width = if (highlighted) 1.1.dp else 0.85.dp,
                color = pillTint.copy(alpha = if (highlighted) 0.65f else 0.44f),
                shape = RoundedCornerShape(if (compact) 9.dp else 12.dp),
            )
            .clickable { onClick() }
            .padding(
                horizontal = if (compact) 7.dp else 10.dp,
                vertical = if (compact) 4.dp else 7.dp,
            )
            .testTag("calendar-join-webinar-btn"),
    ) {
        VideoCallVectorGlyph(
            size = if (compact) 11.5.dp else 13.5.dp,
            color = pillTint,
        )
        Text(
            text = link.label,
            color = pillTint,
            fontSize = if (compact) 10.8.sp else 11.8.sp,
            fontWeight = FontWeight.Bold,
            softWrap = false,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WaveLiveRideDeliveryCard(
    order: ActiveRideOrDeliveryState,
    onMinimize: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val primaryText = adaptivePrimaryTextColor()
    val brandColor = remember(order.brandTint, isDark) {
        resolveAdaptiveAccent(order.brandTint, isDarkSurface = isDark)
    }
    val shape = RoundedCornerShape(22.dp)

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .specularGlass(
                shape = shape,
                accentTint = brandColor,
                fillAlpha = if (isDark) 0.70f else 0.86f,
                cornerRadiusDp = 22.dp,
            )
            .border(0.9.dp, brandColor.copy(alpha = 0.36f), shape)
            .clickable {
                HapticsEngine.stage1Snap(context)
                LauncherNotificationHub.fireNotificationClick(
                    context = context,
                    intent = order.contentIntent,
                    notificationKey = order.key,
                    autoCancel = order.autoCancel,
                    fallbackPackage = order.packageName,
                )
            }
            .padding(13.dp)
            .testTag("live-ride-delivery-card"),
    ) {
        // 1. Header Row: App Icon + App Name + Kind/Plate/PIN Pill + ETA Badge + Minimize
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (order.appIcon != null) {
                Image(
                    bitmap = order.appIcon,
                    contentDescription = order.appName,
                    modifier = Modifier.size(16.dp).clip(RoundedCornerShape(4.5.dp)),
                )
            } else {
                RideOrDeliveryVectorGlyph(kind = order.kind, size = 14.dp, color = brandColor)
            }
            Text(
                text = order.appName,
                color = brandColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (!order.pickupCodeBadge.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(brandColor.copy(alpha = if (isDark) 0.20f else 0.14f))
                        .border(0.75.dp, brandColor.copy(alpha = 0.44f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.live_pickup_code_fmt, order.pickupCodeBadge),
                        color = primaryText,
                        fontSize = 10.8.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            if (!order.etaBadge.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(brandColor.copy(alpha = if (isDark) 0.20f else 0.14f))
                        .border(0.75.dp, brandColor.copy(alpha = 0.40f), RoundedCornerShape(50))
                        .padding(horizontal = 8.5.dp, vertical = 2.5.dp),
                ) {
                    Text(
                        text = order.etaBadge,
                        color = brandColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }

            if (onMinimize != null) {
                MinimizeCardMicroButton(
                    tint = brandColor,
                    onClick = {
                        HapticsEngine.stage1Snap(context)
                        onMinimize()
                    },
                )
            }
        }

        // 2. Main Status Body: Vector/Large Pedestal + Primary Status + Secondary Detail + License Plate Pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(brandColor.copy(alpha = if (isDark) 0.17f else 0.12f))
                    .border(0.85.dp, brandColor.copy(alpha = 0.34f), RoundedCornerShape(13.dp)),
            ) {
                if (order.largeBitmap != null) {
                    Image(
                        bitmap = order.largeBitmap,
                        contentDescription = order.primaryStatus,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(34.dp).clip(RoundedCornerShape(9.dp)),
                    )
                } else {
                    RideOrDeliveryVectorGlyph(
                        kind = order.kind,
                        size = 22.dp,
                        color = brandColor,
                    )
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = order.primaryStatus,
                    color = primaryText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!order.vehicleOrPlateBadge.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(primaryText.copy(alpha = if (isDark) 0.09f else 0.06f))
                            .border(0.75.dp, primaryText.copy(alpha = 0.16f), RoundedCornerShape(7.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = order.vehicleOrPlateBadge,
                            color = primaryText.copy(alpha = 0.92f),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (!order.secondaryDetail.isNullOrBlank()) {
                    Text(
                        text = order.secondaryDetail,
                        color = MutedFrostText,
                        fontSize = 12.5.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // 3. Clean Matte Progress Bar when stage/progress is available
        order.progressFraction?.let { rawFrac ->
            val animFrac by animateFloatAsState(
                targetValue = rawFrac.coerceIn(0.06f, 1f),
                animationSpec = waveSpring(),
                label = "orderProgressFrac",
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(primaryText.copy(alpha = if (isDark) 0.11f else 0.09f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animFrac)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(brandColor),
                )
            }
        }

        // 4. Compact Action Pills (Call driver / Chat / Cancel / Open door)
        if (order.actions.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                order.actions.forEach { act ->
                    val actTint = if (act.isDestructive) Color(0xFFEF4444) else brandColor
                    VolnaCompactActionPill(
                        label = act.title,
                        tint = actTint,
                        prominent = true,
                        onClick = {
                            LauncherNotificationHub.fireNotificationClick(
                                context = context,
                                intent = act.actionIntent ?: order.contentIntent,
                                fallbackPackage = order.packageName,
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
internal fun RideOrDeliveryVectorGlyph(
    kind: RideDeliveryKind,
    size: Dp = 18.dp,
    color: Color,
) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = (s * 0.105f).coerceAtLeast(1.4f)
        if (kind == RideDeliveryKind.RIDE) {
            // Sleek frontal car silhouette + headlights
            val bodyPath = Path().apply {
                moveTo(s * 0.16f, s * 0.56f)
                lineTo(s * 0.26f, s * 0.30f)
                lineTo(s * 0.74f, s * 0.30f)
                lineTo(s * 0.84f, s * 0.56f)
                lineTo(s * 0.84f, s * 0.76f)
                lineTo(s * 0.16f, s * 0.76f)
                close()
            }
            drawPath(
                path = bodyPath,
                color = color,
                style = Stroke(width = sw, join = StrokeJoin.Round),
            )
            drawCircle(color = color, radius = sw * 0.75f, center = Offset(s * 0.30f, s * 0.64f))
            drawCircle(color = color, radius = sw * 0.75f, center = Offset(s * 0.70f, s * 0.64f))
            drawLine(
                color = color,
                start = Offset(s * 0.40f, s * 0.20f),
                end = Offset(s * 0.60f, s * 0.20f),
                strokeWidth = sw,
                cap = StrokeCap.Round,
            )
        } else {
            // Clean courier parcel / shopping bag with handle
            drawRoundRect(
                color = color,
                topLeft = Offset(s * 0.20f, s * 0.34f),
                size = Size(s * 0.60f, s * 0.50f),
                cornerRadius = CornerRadius(s * 0.12f),
                style = Stroke(width = sw),
            )
            drawArc(
                color = color,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(s * 0.35f, s * 0.16f),
                size = Size(s * 0.30f, s * 0.34f),
                style = Stroke(width = sw, cap = StrokeCap.Round),
            )
        }
    }
}

@Composable
private fun rememberLiveCallTimerText(
    chronometerBaseWallMs: Long?,
    inlineDurationBadge: String?,
): String? {
    if (chronometerBaseWallMs == null) return inlineDurationBadge
    var nowMs by remember(chronometerBaseWallMs) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(chronometerBaseWallMs) {
        while (true) {
            nowMs = System.currentTimeMillis()
            val remainder = 1_000L - ((nowMs - chronometerBaseWallMs).coerceAtLeast(0L) % 1_000L)
            delay(remainder.coerceIn(200L, 1_000L))
        }
    }
    return formatCallElapsedDuration(((nowMs - chronometerBaseWallMs) / 1_000L).coerceAtLeast(0L))
}

internal fun formatCallElapsedDuration(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val hrs = safe / 3_600L
    val mins = (safe % 3_600L) / 60L
    val secs = safe % 60L
    return if (hrs > 0L) {
        "%d:%02d:%02d".format(hrs, mins, secs)
    } else {
        "%02d:%02d".format(mins, secs)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WaveLiveCallCard(
    call: ActiveCallOrMeetingState,
    onMinimize: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val primaryText = adaptivePrimaryTextColor()
    val emerald = Color(0xFF10B981)
    val amber = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
    val crimson = Color(0xFFEF4444)

    val phaseBaseTint = when (call.phase) {
        CallPhase.ON_HOLD -> amber
        CallPhase.INCOMING -> emerald
        else -> call.brandTint
    }
    val brandColor = remember(phaseBaseTint, isDark) {
        resolveAdaptiveAccent(phaseBaseTint, isDarkSurface = isDark)
    }

    val liveTimerText = rememberLiveCallTimerText(
        chronometerBaseWallMs = call.chronometerBaseWallMs,
        inlineDurationBadge = call.inlineDurationBadge,
    )

    val pulseTransition = rememberInfiniteTransition(label = "liveCallPulse")
    val dotPulse by pulseTransition.animateFloat(
        initialValue = 0.42f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (call.phase == CallPhase.INCOMING) 560 else 1050, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "liveCallDotAlpha",
    )

    val shape = RoundedCornerShape(22.dp)

    Column(
        verticalArrangement = Arrangement.spacedBy(9.dp),
        modifier = modifier
            .fillMaxWidth()
            .specularGlass(
                shape = shape,
                accentTint = brandColor,
                fillAlpha = if (isDark) 0.73f else 0.88f,
                cornerRadiusDp = 22.dp,
            )
            .border(1.dp, brandColor.copy(alpha = 0.42f), shape)
            .clickable {
                HapticsEngine.stage1Snap(context)
                LauncherNotificationHub.fireNotificationClick(
                    context = context,
                    intent = call.contentIntent,
                    notificationKey = call.key,
                    fallbackPackage = call.packageName,
                )
            }
            .padding(13.dp)
            .testTag("live-call-meeting-card"),
    ) {
        // 1. Top Bar: App Icon + Platform Name + Optional Mic-Muted Badge + Live Ticking MM:SS Pill + Minimize
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (call.appIcon != null) {
                Image(
                    bitmap = call.appIcon,
                    contentDescription = call.appName,
                    modifier = Modifier.size(16.dp).clip(RoundedCornerShape(4.5.dp)),
                )
            } else if (call.isVideoCall) {
                VideoCallVectorGlyph(size = 14.dp, color = brandColor)
            } else {
                PhoneVectorGlyph(size = 14.dp, color = brandColor)
            }

            Text(
                text = call.appName,
                color = brandColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (call.isMutedHint) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(amber.copy(alpha = if (isDark) 0.18f else 0.13f))
                        .border(0.75.dp, amber.copy(alpha = 0.42f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 6.5.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.live_call_mic_muted),
                        color = amber,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            val statusPillText = liveTimerText ?: when (call.phase) {
                CallPhase.INCOMING -> stringResource(R.string.live_call_incoming)
                CallPhase.ON_HOLD -> stringResource(R.string.live_call_hold)
                else -> stringResource(R.string.live_call_on_air)
            }
            val pillColor = if (call.phase == CallPhase.ON_HOLD) amber else emerald

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(pillColor.copy(alpha = if (isDark) 0.20f else 0.14f))
                    .border(0.75.dp, pillColor.copy(alpha = 0.46f), RoundedCornerShape(50))
                    .padding(horizontal = 8.5.dp, vertical = 2.5.dp)
                    .testTag("live-call-timer-pill"),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.5.dp)
                        .graphicsLayer { alpha = if (call.phase == CallPhase.ON_HOLD) 0.85f else dotPulse }
                        .clip(CircleShape)
                        .background(pillColor),
                )
                Text(
                    text = statusPillText,
                    color = pillColor,
                    fontSize = 11.2.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
                )
            }

            if (onMinimize != null) {
                MinimizeCardMicroButton(
                    tint = brandColor,
                    onClick = {
                        HapticsEngine.stage1Snap(context)
                        onMinimize()
                    },
                )
            }
        }

        // 2. Main Caller / Conference Room Row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(brandColor.copy(alpha = if (isDark) 0.18f else 0.12f))
                    .border(0.9.dp, brandColor.copy(alpha = 0.38f), RoundedCornerShape(14.dp)),
            ) {
                if (call.callerAvatar != null) {
                    Image(
                        bitmap = call.callerAvatar,
                        contentDescription = call.callerOrMeetingTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize().clip(RoundedCornerShape(14.dp)),
                    )
                } else if (call.isVideoCall) {
                    VideoCallVectorGlyph(size = 21.dp, color = brandColor)
                } else {
                    PhoneVectorGlyph(size = 20.dp, color = brandColor)
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(2.5.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = call.callerOrMeetingTitle,
                    color = primaryText,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee(),
                )
                Text(
                    text = call.statusSubtitle,
                    color = MutedFrostText,
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // 3. Active Call & Conference Controls (Mute, Speaker, Video, Answer, Hang Up / Leave)
        if (call.actions.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                call.actions.forEach { act ->
                    val actTint = when {
                        act.role == CallActionRole.HANG_UP -> crimson
                        act.role == CallActionRole.ANSWER -> emerald
                        act.role == CallActionRole.MUTE_MIC && act.isActiveToggle -> amber
                        act.isActiveToggle -> brandColor
                        else -> brandColor
                    }
                    val isProminent = act.role == CallActionRole.HANG_UP ||
                        act.role == CallActionRole.ANSWER ||
                        act.isActiveToggle
                    val glyphTint = when {
                        act.role == CallActionRole.HANG_UP -> crimson
                        act.role == CallActionRole.ANSWER -> emerald
                        act.role == CallActionRole.MUTE_MIC && act.isActiveToggle -> amber
                        act.isActiveToggle -> brandColor
                        else -> MutedFrostText
                    }
                    VolnaCompactActionPill(
                        label = act.displayLabel,
                        tint = actTint,
                        prominent = isProminent,
                        leadingGlyph = {
                            CallActionVectorGlyph(
                                role = act.role,
                                isActiveToggle = act.isActiveToggle,
                                isVideoCall = call.isVideoCall,
                                size = 12.5.dp,
                                color = glyphTint,
                            )
                        },
                        onClick = {
                            val sent = if (act.actionIntent != null) {
                                LauncherNotificationHub.fireActionClick(
                                    context = context,
                                    actionIntent = act.actionIntent,
                                )
                            } else {
                                false
                            }
                            if (!sent) {
                                LauncherNotificationHub.fireNotificationClick(
                                    context = context,
                                    intent = call.contentIntent,
                                    notificationKey = call.key,
                                    fallbackPackage = call.packageName,
                                )
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun rememberActivePhoneMessengers(
    waveState: WaveLauncherState,
): List<PhoneMessengerTarget> {
    val context = LocalContext.current
    val targets by produceState<List<PhoneMessengerTarget>>(
        initialValue = emptyList(),
        waveState.phoneMessengerPackages,
        waveState.phoneAppsCustomized,
        waveState.customNames,
    ) {
        value = withContext(Dispatchers.IO) {
            ExternalRouters.detectActivePhoneMessengers(
                context = context,
                selectedPackages = waveState.phoneMessengerPackages,
                customized = waveState.phoneAppsCustomized,
                customNames = waveState.customNames,
            )
        }
    }
    return targets
}

@Composable
private fun PostCallCloseMicroButton(
    primaryText: Color,
    tag: String,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(primaryText.copy(alpha = 0.08f))
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Canvas(Modifier.size(9.dp)) {
            val s = this.size.minDimension
            val sw = (s * 0.18f).coerceAtLeast(1.4f)
            drawLine(primaryText.copy(alpha = 0.78f), Offset(0f, 0f), Offset(s, s), strokeWidth = sw, cap = StrokeCap.Round)
            drawLine(primaryText.copy(alpha = 0.78f), Offset(s, 0f), Offset(0f, s), strokeWidth = sw, cap = StrokeCap.Round)
        }
    }
}

/**
 * Distinct Warm Coral-Amber Missed Call Dynamic Widget (`↙`):
 * - Purpose-built for missed calls (both unknown numbers and saved contacts!):
 *   - Features a warm rose-amber glass tint, bounce-arrow emblem (`↙`) or contact avatar with corner badge,
 *     optional `×2`/`×3` repeat-call counter pill, and a prominent emerald **`Перезвонить`** primary action button!
 *   - For **saved contacts** (`isSavedContact == true`), shows clean personal actions (`Перезвонить`, `СМС`, Messengers)
 *     without cluttering friends/family with `Кто звонил?`, `+ Контакт`, or `В чёрный список`.
 *   - For **unknown numbers**, adds `Кто звонил?`, `Скопировать`, `+ Контакт`, and `В чёрный список`.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WaveMissedCallDynamicCard(
    call: RecentPostCallWidgetState,
    waveState: WaveLauncherState,
    nowWallMs: Long,
    accent: Color,
    onMinimize: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val primaryText = adaptivePrimaryTextColor()
    val density = LocalDensity.current
    val msgIconPx = with(density) { 18.dp.roundToPx() }

    val missedBase = if (isDark) Color(0xFFFB7185) else Color(0xFFE11D48)
    val amberAccent = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
    val missedTint = remember(missedBase, isDark) {
        resolveAdaptiveAccent(missedBase, isDarkSurface = isDark)
    }
    val emeraldCallBack = remember(isDark) {
        resolveAdaptiveAccent(Color(0xFF10B981), isDarkSurface = isDark)
    }
    val blockColor = remember(isDark) {
        resolveAdaptiveAccent(Color(0xFFEF5350), isDarkSurface = isDark)
    }
    val lookupColor = remember(isDark) {
        resolveAdaptiveAccent(Color(0xFFA78BFA), isDarkSurface = isDark)
    }

    val elapsedMin = ((nowWallMs - call.detectedAtWallMs).coerceAtLeast(0L) / 60_000L).toInt()
    val timeLabel = if (elapsedMin <= 0) {
        stringResource(R.string.unknown_call_just_now)
    } else {
        stringResource(R.string.unknown_call_min_ago_fmt, elapsedMin)
    }
    val headerPrefix = if (call.isSavedContact) {
        stringResource(R.string.missed_call_saved_header)
    } else {
        stringResource(R.string.unknown_call_missed_header)
    }

    val messengerTargets = if (call.phone != null) {
        rememberActivePhoneMessengers(waveState)
    } else {
        emptyList()
    }

    val primaryDisplayTitle = call.contactName?.takeIf { it.isNotBlank() }
        ?: call.phone?.displayFormatted
        ?: call.appName
    val secondarySubtitle = when {
        !call.contactName.isNullOrBlank() && call.phone != null -> call.phone.displayFormatted
        !call.callerHint.isNullOrBlank() -> call.callerHint
        else -> null
    }

    val shape = RoundedCornerShape(22.dp)

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .specularGlass(
                shape = shape,
                accentTint = missedBase,
                fillAlpha = if (isDark) 0.75f else 0.89f,
                cornerRadiusDp = 22.dp,
            )
            .border(1.05.dp, missedTint.copy(alpha = 0.46f), shape)
            .clickable(enabled = call.contentIntent != null || call.phone != null) {
                HapticsEngine.stage1Snap(context)
                when {
                    call.contentIntent != null -> LauncherNotificationHub.fireNotificationClick(
                        context = context,
                        intent = call.contentIntent,
                        notificationKey = call.sourceNotificationKey,
                        fallbackPackage = call.packageName,
                    )
                    call.phone != null -> ExternalRouters.dialPhone(context, call.phone)
                }
            }
            .padding(start = 13.dp, end = 11.dp, top = 11.dp, bottom = 11.dp)
            .testTag("missed-call-dynamic-card"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (call.contactAvatar != null) {
                Box(modifier = Modifier.size(38.dp)) {
                    Image(
                        bitmap = call.contactAvatar,
                        contentDescription = primaryDisplayTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                            .clip(CircleShape)
                            .border(1.dp, missedTint.copy(alpha = 0.55f), CircleShape),
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(if (isDark) Color(0xFF1F1622) else Color.White)
                            .border(0.8.dp, missedTint.copy(alpha = 0.65f), CircleShape),
                    ) {
                        MissedCallBounceVectorGlyph(size = 10.dp, color = missedTint)
                    }
                }
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(missedTint.copy(alpha = if (isDark) 0.20f else 0.14f))
                        .border(0.85.dp, missedTint.copy(alpha = 0.48f), RoundedCornerShape(12.dp)),
                ) {
                    MissedCallBounceVectorGlyph(size = 16.dp, color = missedTint)
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "$headerPrefix · $timeLabel",
                        color = missedTint,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (call.missedCount > 1) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(amberAccent.copy(alpha = if (isDark) 0.22f else 0.15f))
                                .border(0.75.dp, amberAccent.copy(alpha = 0.48f), RoundedCornerShape(50))
                                .padding(horizontal = 6.5.dp, vertical = 1.dp),
                        ) {
                            Text(
                                text = "×${call.missedCount}",
                                color = amberAccent,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                }
                Text(
                    text = primaryDisplayTitle,
                    color = primaryText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!secondarySubtitle.isNullOrBlank()) {
                    Text(
                        text = secondarySubtitle,
                        color = MutedFrostText,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (onMinimize != null) {
                MinimizeCardMicroButton(
                    tint = missedTint,
                    onClick = {
                        HapticsEngine.stage1Snap(context)
                        onMinimize()
                    },
                )
            }

            if (onDismiss != null) {
                PostCallCloseMicroButton(
                    primaryText = primaryText,
                    tag = "missed-call-close-btn",
                    onClick = {
                        HapticsEngine.stage1Snap(context)
                        onDismiss()
                    },
                )
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.5.dp),
            verticalArrangement = Arrangement.spacedBy(5.5.dp),
        ) {
            // 1. Primary Missed-Call Action: Prominent Emerald "Перезвонить"
            if (call.phone != null || call.callBackActionIntent != null || call.contentIntent != null) {
                VolnaCompactActionPill(
                    label = stringResource(R.string.missed_call_callback_btn),
                    tint = emeraldCallBack,
                    onClick = {
                        val ph = call.phone
                        LauncherNotificationHub.markMissedCallHandledAndDismiss(call)
                        when {
                            ph != null -> ExternalRouters.dialPhone(context, ph)
                            call.callBackActionIntent != null -> LauncherNotificationHub.fireNotificationClick(
                                context = context,
                                intent = call.callBackActionIntent,
                                notificationKey = call.sourceNotificationKey,
                                fallbackPackage = call.packageName,
                            )
                            call.contentIntent != null -> LauncherNotificationHub.fireNotificationClick(
                                context = context,
                                intent = call.contentIntent,
                                notificationKey = call.sourceNotificationKey,
                                fallbackPackage = call.packageName,
                            )
                        }
                    },
                    modifier = Modifier.testTag("missed-call-callback"),
                    leadingGlyph = { PhoneVectorGlyph(size = 14.dp, color = emeraldCallBack) },
                )
            }

            // 2. SMS / Quick Reply
            if ((call.phone != null && "sms" in waveState.phoneSystemActions) || call.messageActionIntent != null) {
                VolnaCompactActionPill(
                    label = stringResource(R.string.phone_sms),
                    tint = Color(0xFF90CAF9),
                    onClick = {
                        val ph = call.phone
                        if (ph != null) {
                            ExternalRouters.sendSms(context, ph)
                        } else if (call.messageActionIntent != null) {
                            HapticsEngine.stage1Snap(context)
                            LauncherNotificationHub.fireNotificationClick(
                                context = context,
                                intent = call.messageActionIntent,
                                notificationKey = call.sourceNotificationKey,
                                fallbackPackage = call.packageName,
                            )
                        }
                    },
                    modifier = Modifier.testTag("missed-call-sms"),
                    leadingGlyph = { SmsVectorGlyph(size = 14.dp, color = Color(0xFFBBDEFB)) },
                )
            }

            // 3. Installed Messengers (Telegram, WhatsApp, MAX, VK) when phone number is available
            val phoneForMsg = call.phone
            if (phoneForMsg != null) {
                messengerTargets.forEach { msgTarget ->
                    val tintColor = Color(msgTarget.brandColorArgb)
                    val msgIconBmp by produceState<ImageBitmap?>(null, msgTarget.packageName) {
                        val pkg = msgTarget.packageName
                        value = if (pkg != null) {
                            withContext(Dispatchers.IO) {
                                runCatching {
                                    context.packageManager.getApplicationIcon(pkg).toBitmap(msgIconPx, msgIconPx).asImageBitmap()
                                }.getOrNull()
                            }
                        } else {
                            null
                        }
                    }
                    VolnaCompactActionPill(
                        label = msgTarget.label,
                        tint = tintColor,
                        onClick = { ExternalRouters.openPhoneInMessengerTarget(context, msgTarget, phoneForMsg) },
                        modifier = Modifier.testTag("missed-call-${msgTarget.id}"),
                        leadingGlyph = {
                            if (msgIconBmp != null) {
                                Image(
                                    bitmap = msgIconBmp!!,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp).clip(RoundedCornerShape(4.dp)),
                                )
                            } else {
                                SendPlaneVectorGlyph(size = 13.dp, color = tintColor)
                            }
                        },
                    )
                }
            }

            // 4. Unknown-only inspection & anti-spam toolkit (hidden for saved contacts like "Мама" / "Алексей"!)
            if (!call.isSavedContact && phoneForMsg != null) {
                VolnaCompactActionPill(
                    label = stringResource(R.string.unknown_call_who_called_btn),
                    tint = lookupColor,
                    onClick = {
                        ExternalRouters.lookupUnknownPhoneOnWeb(
                            context = context,
                            phone = phoneForMsg,
                            preferredEngineIds = waveState.searchAnonEngines,
                        )
                    },
                    modifier = Modifier.testTag("missed-call-who-called"),
                    leadingGlyph = { WhoCalledSearchGlyph(size = 13.5.dp, color = lookupColor) },
                )

                VolnaCompactActionPill(
                    label = stringResource(R.string.unknown_call_copy_btn),
                    tint = accent,
                    onClick = {
                        HapticsEngine.stage1Snap(context)
                        ClipboardAnalyzer.copyInternal(context, "Phone", phoneForMsg.e164)
                        Toast.makeText(
                            context,
                            context.getString(R.string.copied, phoneForMsg.displayFormatted),
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                    modifier = Modifier.testTag("missed-call-copy"),
                    leadingGlyph = { CopyClipboardVectorGlyph(size = 13.5.dp, color = accent) },
                )

                if ("contact" in waveState.phoneSystemActions) {
                    VolnaCompactActionPill(
                        label = stringResource(R.string.phone_contact),
                        tint = accent,
                        onClick = { ExternalRouters.openOrSaveContact(context, phoneForMsg, null) },
                        modifier = Modifier.testTag("missed-call-save-contact"),
                        leadingGlyph = { UserContactGlyph(size = 14.dp, color = primaryText) },
                    )
                }

                VolnaCompactActionPill(
                    label = stringResource(R.string.unknown_call_blacklist_btn),
                    tint = blockColor,
                    onClick = {
                        LauncherNotificationHub.blockAndDismissPostCall(context, phoneForMsg)
                        ExternalRouters.openSystemBlockNumberScreen(context, phoneForMsg)
                    },
                    modifier = Modifier.testTag("missed-call-blacklist"),
                    leadingGlyph = { BlockBlacklistVectorGlyph(size = 13.5.dp, color = blockColor) },
                )
            }
        }
    }
}

/**
 * Cool Sky-Blue Post-Call Unknown Incoming Dynamic Widget:
 * - Shown automatically for 18 minutes after an answered or manually declined incoming call from an unsaved number.
 * - Leads with quick verification & follow-up tools (`Кто звонил?`, `Скопировать`, Messengers, `Позвонить`, `СМС`,
 *   `+ Контакт`, `В чёрный список`) without SBP bank-transfer clutter.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WaveUnknownIncomingPostCallCard(
    call: RecentPostCallWidgetState,
    waveState: WaveLauncherState,
    nowWallMs: Long,
    accent: Color,
    onMinimize: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val phone = call.phone ?: return
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val primaryText = adaptivePrimaryTextColor()
    val density = LocalDensity.current
    val msgIconPx = with(density) { 18.dp.roundToPx() }

    val baseTint = Color(0xFF0EA5E9)
    val statusColor = remember(baseTint, isDark) {
        resolveAdaptiveAccent(baseTint, isDarkSurface = isDark)
    }
    val blockColor = remember(isDark) {
        resolveAdaptiveAccent(Color(0xFFEF5350), isDarkSurface = isDark)
    }
    val lookupColor = remember(isDark) {
        resolveAdaptiveAccent(Color(0xFFA78BFA), isDarkSurface = isDark)
    }

    val elapsedMin = ((nowWallMs - call.detectedAtWallMs).coerceAtLeast(0L) / 60_000L).toInt()
    val timeLabel = if (elapsedMin <= 0) {
        stringResource(R.string.unknown_call_just_now)
    } else {
        stringResource(R.string.unknown_call_min_ago_fmt, elapsedMin)
    }
    val headerLabel = stringResource(R.string.unknown_call_incoming_header)

    val messengerTargets = rememberActivePhoneMessengers(waveState)
    val shape = RoundedCornerShape(22.dp)

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .ephemeralLiveGlass(
                shape = shape,
                accentTint = baseTint,
                fillAlpha = if (isDark) 0.74f else 0.88f,
                cornerRadiusDp = 22.dp,
            )
            .border(1.dp, statusColor.copy(alpha = 0.40f), shape)
            .padding(start = 13.dp, end = 11.dp, top = 11.dp, bottom = 11.dp)
            .testTag("unknown-incoming-call-card"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(statusColor.copy(alpha = if (isDark) 0.20f else 0.14f))
                    .border(0.8.dp, statusColor.copy(alpha = 0.42f), CircleShape),
            ) {
                PhoneVectorGlyph(size = 15.dp, color = statusColor)
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$headerLabel · $timeLabel",
                    color = statusColor,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = phone.displayFormatted,
                    color = primaryText,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!call.callerHint.isNullOrBlank()) {
                    Text(
                        text = call.callerHint,
                        color = MutedFrostText,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (onMinimize != null) {
                MinimizeCardMicroButton(
                    tint = statusColor,
                    onClick = {
                        HapticsEngine.stage1Snap(context)
                        onMinimize()
                    },
                )
            }

            if (onDismiss != null) {
                PostCallCloseMicroButton(
                    primaryText = primaryText,
                    tag = "unknown-call-close-btn",
                    onClick = {
                        HapticsEngine.stage1Snap(context)
                        onDismiss()
                    },
                )
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.5.dp),
            verticalArrangement = Arrangement.spacedBy(5.5.dp),
        ) {
            VolnaCompactActionPill(
                label = stringResource(R.string.unknown_call_who_called_btn),
                tint = lookupColor,
                onClick = {
                    ExternalRouters.lookupUnknownPhoneOnWeb(
                        context = context,
                        phone = phone,
                        preferredEngineIds = waveState.searchAnonEngines,
                    )
                },
                modifier = Modifier.testTag("unknown-call-who-called"),
                leadingGlyph = { WhoCalledSearchGlyph(size = 13.5.dp, color = lookupColor) },
            )

            VolnaCompactActionPill(
                label = stringResource(R.string.unknown_call_copy_btn),
                tint = accent,
                onClick = {
                    HapticsEngine.stage1Snap(context)
                    ClipboardAnalyzer.copyInternal(context, "Phone", phone.e164)
                    Toast.makeText(
                        context,
                        context.getString(R.string.copied, phone.displayFormatted),
                        Toast.LENGTH_SHORT,
                    ).show()
                },
                modifier = Modifier.testTag("unknown-call-copy"),
                leadingGlyph = { CopyClipboardVectorGlyph(size = 13.5.dp, color = accent) },
            )

            messengerTargets.forEach { msgTarget ->
                val tintColor = Color(msgTarget.brandColorArgb)
                val msgIconBmp by produceState<ImageBitmap?>(null, msgTarget.packageName) {
                    val pkg = msgTarget.packageName
                    value = if (pkg != null) {
                        withContext(Dispatchers.IO) {
                            runCatching {
                                context.packageManager.getApplicationIcon(pkg).toBitmap(msgIconPx, msgIconPx).asImageBitmap()
                            }.getOrNull()
                        }
                    } else {
                        null
                    }
                }
                VolnaCompactActionPill(
                    label = msgTarget.label,
                    tint = tintColor,
                    onClick = { ExternalRouters.openPhoneInMessengerTarget(context, msgTarget, phone) },
                    modifier = Modifier.testTag("unknown-call-${msgTarget.id}"),
                    leadingGlyph = {
                        if (msgIconBmp != null) {
                            Image(
                                bitmap = msgIconBmp!!,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp).clip(RoundedCornerShape(4.dp)),
                            )
                        } else {
                            SendPlaneVectorGlyph(size = 13.dp, color = tintColor)
                        }
                    },
                )
            }

            if ("call" in waveState.phoneSystemActions) {
                VolnaCompactActionPill(
                    label = stringResource(R.string.phone_call),
                    tint = Color(0xFF81C784),
                    onClick = { ExternalRouters.dialPhone(context, phone) },
                    modifier = Modifier.testTag("unknown-call-dial"),
                    leadingGlyph = { PhoneVectorGlyph(size = 14.dp, color = Color(0xFFA5D6A7)) },
                )
            }

            if ("sms" in waveState.phoneSystemActions) {
                VolnaCompactActionPill(
                    label = stringResource(R.string.phone_sms),
                    tint = Color(0xFF90CAF9),
                    onClick = { ExternalRouters.sendSms(context, phone) },
                    modifier = Modifier.testTag("unknown-call-sms"),
                    leadingGlyph = { SmsVectorGlyph(size = 14.dp, color = Color(0xFFBBDEFB)) },
                )
            }

            if ("contact" in waveState.phoneSystemActions) {
                VolnaCompactActionPill(
                    label = stringResource(R.string.phone_contact),
                    tint = accent,
                    onClick = { ExternalRouters.openOrSaveContact(context, phone, null) },
                    modifier = Modifier.testTag("unknown-call-save-contact"),
                    leadingGlyph = { UserContactGlyph(size = 14.dp, color = primaryText) },
                )
            }

            VolnaCompactActionPill(
                label = stringResource(R.string.unknown_call_blacklist_btn),
                tint = blockColor,
                onClick = {
                    LauncherNotificationHub.blockAndDismissPostCall(context, phone)
                    ExternalRouters.openSystemBlockNumberScreen(context, phone)
                },
                modifier = Modifier.testTag("unknown-call-blacklist"),
                leadingGlyph = { BlockBlacklistVectorGlyph(size = 13.5.dp, color = blockColor) },
            )
        }
    }
}
