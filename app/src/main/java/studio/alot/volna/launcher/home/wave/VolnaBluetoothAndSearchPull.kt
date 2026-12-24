package studio.alot.volna.launcher.home.wave

import androidx.compose.animation.AnimatedVisibility
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicBoolean
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.geometry.Rect
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.WindowInsets
import android.os.SystemClock
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.animation.core.Animatable
import kotlinx.coroutines.Job
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import studio.alot.volna.launcher.R
import studio.alot.volna.launcher.core.AppEntry
import studio.alot.volna.launcher.core.AudioReflexController
import studio.alot.volna.launcher.core.BluetoothAudioStateBridge
import studio.alot.volna.launcher.core.BluetoothDeviceMusicBinding
import studio.alot.volna.launcher.core.ConnectedBluetoothAudioDevice
import studio.alot.volna.launcher.core.HapticsEngine
import studio.alot.volna.launcher.core.LauncherNotificationHub
import studio.alot.volna.launcher.core.NowPlayingState
import studio.alot.volna.launcher.core.RuEnSearchMatcher
import studio.alot.volna.launcher.core.WaveLauncherState
import studio.alot.volna.launcher.core.WaveStateRepository
import studio.alot.volna.launcher.core.openApp
import studio.alot.volna.launcher.core.rememberAppIcon
import studio.alot.volna.launcher.theme.LocalIsDarkTheme
import studio.alot.volna.launcher.theme.MutedFrostText
import studio.alot.volna.launcher.theme.VolnaCloseCrossGlyph
import studio.alot.volna.launcher.theme.VolnaDialogHeader
import studio.alot.volna.launcher.theme.VolnaDialogSecondaryButton
import studio.alot.volna.launcher.theme.VolnaGlassDialog
import studio.alot.volna.launcher.theme.VolnaGlassTextField
import studio.alot.volna.launcher.theme.VolnaSelectBadge
import studio.alot.volna.launcher.theme.adaptiveIconJewelFrame
import studio.alot.volna.launcher.theme.adaptivePrimaryTextColor
import studio.alot.volna.launcher.theme.ephemeralLiveGlass
import studio.alot.volna.launcher.theme.specularGlass
import studio.alot.volna.launcher.theme.volnaTintedGlassSurface
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Returns true when a Bluetooth audio device is currently connected AND resolves to a pinned top
 * music player widget (so `WaveLiveActivitiesHub` suppresses its duplicate standalone `WaveNowPlayingPill`).
 */
fun isPinnedBluetoothMusicWidgetActive(
    waveState: WaveLauncherState,
    btDevice: ConnectedBluetoothAudioDevice?,
    allApps: List<AppEntry>,
): Boolean {
    if (!waveState.bluetoothMusicEnabled || btDevice == null) return false
    val binding = waveState.bluetoothMusicBindings[btDevice.deviceKey]
    if (binding?.ignored == true || binding?.pinTopPlayer == false) return false
    val chosenPkg = binding?.musicPackage?.takeIf { it.isNotBlank() }
        ?: waveState.defaultBluetoothMusicPackage.takeIf { it.isNotBlank() }
        ?: return false
    return allApps.any { it.packageName == chosenPkg }
}

/**
 * Top Bluetooth Audio Onboarding & Pinned Music Player Deck Component:
 * - On first connection of a new Bluetooth audio device (when no default is set): presents an
 *   ephemeral Specular Live Glass setup card with bespoke Bluetooth-Wave vector graphics,
 *   all installed music apps (Яндекс Музыка, VK Музыка, Spotify, etc.), and a checked-by-default
 *   "Применять это приложение ко всем новым Bluetooth-устройствам" option.
 * - Once chosen (or auto-applied for subsequent devices): pins a rich Volna Music Player Widget
 *   at the top of the Home Screen with live album art, Bluetooth device & battery badge, animated
 *   equalizer bars, and full `⏮  ⏯  ⏭` transport controls!
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun VolnaBluetoothMusicTopSection(
    waveState: WaveLauncherState,
    allApps: List<AppEntry>,
    nowPlaying: NowPlayingState?,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    if (!waveState.bluetoothMusicEnabled) return
    val context = LocalContext.current
    val btDevice by BluetoothAudioStateBridge.connectedDevice.collectAsState()
    val btBattery by BluetoothAudioStateBridge.batteryDisplay.collectAsState()
    val activeDevice = btDevice ?: return

    val explicitBinding = waveState.bluetoothMusicBindings[activeDevice.deviceKey]
    if (explicitBinding?.ignored == true || explicitBinding?.pinTopPlayer == false) return

    val installedByPkg = remember(allApps) {
        allApps.distinctBy { it.packageName }.associateBy { it.packageName }
    }
    val discoveredMusicApps = remember(allApps, waveState.recentApps) {
        AudioReflexController.discoverInstalledMusicApps(allApps, waveState.recentApps)
    }

    val resolvedApp: AppEntry? = remember(explicitBinding, waveState.defaultBluetoothMusicPackage, installedByPkg) {
        val explicitPkg = explicitBinding?.musicPackage?.takeIf { it.isNotBlank() }
        val fallbackPkg = waveState.defaultBluetoothMusicPackage.takeIf { it.isNotBlank() }
        (explicitPkg?.let { installedByPkg[it] }) ?: (fallbackPkg?.let { installedByPkg[it] })
    }

    // Auto-persist binding when defaultBluetoothMusicPackage applies to a newly connected Bluetooth device
    LaunchedEffect(activeDevice.deviceKey, activeDevice.deviceName, resolvedApp?.packageName, explicitBinding) {
        if (explicitBinding == null && resolvedApp != null) {
            WaveStateRepository.update(context) { st ->
                val nextMap = st.bluetoothMusicBindings + (
                    activeDevice.deviceKey to BluetoothDeviceMusicBinding(
                        deviceKey = activeDevice.deviceKey,
                        deviceName = activeDevice.deviceName,
                        musicPackage = resolvedApp.packageName,
                        ignored = false,
                        pinTopPlayer = true,
                        updatedAtMs = System.currentTimeMillis(),
                    )
                )
                st.copy(bluetoothMusicBindings = nextMap)
            }
        }
    }

    var pickerDialogOpen by remember { mutableStateOf(false) }
    var applyToAllFuture by remember(activeDevice.deviceKey) { mutableStateOf(true) }

    fun bindAppToDevice(chosenApp: AppEntry, applyAll: Boolean, launchImmediately: Boolean) {
        WaveStateRepository.update(context) { st ->
            val updatedBinding = BluetoothDeviceMusicBinding(
                deviceKey = activeDevice.deviceKey,
                deviceName = activeDevice.deviceName,
                musicPackage = chosenApp.packageName,
                ignored = false,
                pinTopPlayer = true,
                updatedAtMs = System.currentTimeMillis(),
            )
            st.copy(
                defaultBluetoothMusicPackage = if (applyAll) chosenApp.packageName else st.defaultBluetoothMusicPackage,
                bluetoothMusicBindings = st.bluetoothMusicBindings + (activeDevice.deviceKey to updatedBinding),
            )
        }
        if (launchImmediately) {
            AudioReflexController.playOrLaunchMusicApp(context, chosenApp)
        }
    }

    fun ignoreThisDevice() {
        WaveStateRepository.update(context) { st ->
            val ignoredBinding = BluetoothDeviceMusicBinding(
                deviceKey = activeDevice.deviceKey,
                deviceName = activeDevice.deviceName,
                musicPackage = "",
                ignored = true,
                pinTopPlayer = false,
                updatedAtMs = System.currentTimeMillis(),
            )
            st.copy(bluetoothMusicBindings = st.bluetoothMusicBindings + (activeDevice.deviceKey to ignoredBinding))
        }
    }

    if (pickerDialogOpen) {
        VolnaBluetoothMusicPickerDialog(
            title = stringResource(R.string.bt_music_picker_title, activeDevice.deviceName),
            musicApps = discoveredMusicApps,
            allApps = allApps,
            customNames = waveState.customNames,
            currentSelectedPackage = resolvedApp?.packageName.orEmpty(),
            initialApplyToAllFuture = applyToAllFuture,
            showUnpinDeviceButton = resolvedApp != null,
            accent = accent,
            onDismiss = { pickerDialogOpen = false },
            onPickApp = { app, applyAll ->
                applyToAllFuture = applyAll
                pickerDialogOpen = false
                bindAppToDevice(app, applyAll, launchImmediately = false)
            },
            onUnpinDevice = {
                pickerDialogOpen = false
                ignoreThisDevice()
            },
        )
    }

    AnimatedVisibility(
        visible = true,
        enter = fadeIn(waveSpring()) + expandVertically(waveSpring()),
        exit = fadeOut(waveSpring()) + shrinkVertically(waveSpring()),
        modifier = modifier.fillMaxWidth(),
    ) {
        if (resolvedApp == null) {
            VolnaBluetoothMusicOnboardingCard(
                device = activeDevice,
                batteryLabel = btBattery,
                musicApps = discoveredMusicApps,
                customNames = waveState.customNames,
                applyToAllFuture = applyToAllFuture,
                onToggleApplyToAll = { applyToAllFuture = !applyToAllFuture },
                onSelectMusicApp = { app ->
                    bindAppToDevice(app, applyToAllFuture, launchImmediately = false)
                },
                onOpenMoreApps = { pickerDialogOpen = true },
                onDismissDevice = { ignoreThisDevice() },
                accent = accent,
            )
        } else {
            VolnaBluetoothMusicDeckWidget(
                device = activeDevice,
                batteryLabel = btBattery,
                boundApp = resolvedApp,
                displayAppLabel = waveState.customNames[resolvedApp.packageName] ?: resolvedApp.label,
                nowPlaying = nowPlaying,
                accent = accent,
                onChangeMusicApp = { pickerDialogOpen = true },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VolnaBluetoothMusicOnboardingCard(
    device: ConnectedBluetoothAudioDevice,
    batteryLabel: String?,
    musicApps: List<AppEntry>,
    customNames: Map<String, String>,
    applyToAllFuture: Boolean,
    onToggleApplyToAll: () -> Unit,
    onSelectMusicApp: (AppEntry) -> Unit,
    onOpenMoreApps: () -> Unit,
    onDismissDevice: () -> Unit,
    accent: Color,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val primaryText = adaptivePrimaryTextColor()
    val btCyanViolet = Color(0xFF6366F1)
    val iconPx = with(density) { 34.dp.roundToPx() }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .ephemeralLiveGlass(
                shape = RoundedCornerShape(22.dp),
                accentTint = btCyanViolet,
                fillAlpha = 0.74f,
                cornerRadiusDp = 22.dp,
            )
            .padding(start = 15.dp, end = 12.dp, top = 12.dp, bottom = 12.dp)
            .testTag("bt-music-onboarding-card"),
    ) {
        // Header with bespoke Bluetooth Acoustic Wave Crest illustration
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            BluetoothAcousticCrestBadge(tint = btCyanViolet, size = 40.dp)

            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.weight(1f),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.bt_music_new_device_badge),
                        color = btCyanViolet,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                    if (!batteryLabel.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(btCyanViolet.copy(alpha = 0.16f))
                                .padding(horizontal = 6.dp, vertical = 1.dp),
                        ) {
                            Text(
                                text = batteryLabel,
                                color = btCyanViolet,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                }
                Text(
                    text = device.deviceName,
                    color = primaryText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(primaryText.copy(alpha = 0.07f))
                    .clickable {
                        HapticsEngine.stage1Snap(context)
                        onDismissDevice()
                    },
            ) {
                VolnaCloseCrossGlyph(size = 9.5.dp, color = MutedFrostText)
            }
        }

        Text(
            text = stringResource(R.string.bt_music_onboarding_sub),
            color = MutedFrostText,
            fontSize = 12.sp,
            lineHeight = 16.sp,
        )

        // Discovered Music Apps Showcase
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            musicApps.take(5).forEach { app ->
                val bmp = rememberAppIcon(app, iconPx)
                val label = customNames[app.packageName] ?: app.label
                val brandTint = AudioReflexController.brandTintForMusicPackage(app.packageName, accent)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier
                        .volnaTintedGlassSurface(
                            shape = RoundedCornerShape(14.dp),
                            cornerRadiusDp = 14.dp,
                            tint = brandTint,
                            prominent = true,
                        )
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            onSelectMusicApp(app)
                        }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                ) {
                    bmp?.let {
                        Image(
                            bitmap = it,
                            contentDescription = label,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(6.dp)),
                        )
                    }
                    Text(
                        text = label,
                        color = primaryText,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .volnaTintedGlassSurface(
                        shape = RoundedCornerShape(14.dp),
                        cornerRadiusDp = 14.dp,
                        tint = accent,
                        prominent = false,
                    )
                    .clickable {
                        HapticsEngine.stage1Snap(context)
                        onOpenMoreApps()
                    }
                    .padding(horizontal = 11.dp, vertical = 7.dp),
            ) {
                Text(
                    text = stringResource(R.string.bt_music_more_apps_btn),
                    color = primaryText,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }

        // Checked-by-default: Apply this music app to all future Bluetooth devices
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(13.dp))
                .background(if (applyToAllFuture) btCyanViolet.copy(alpha = 0.12f) else primaryText.copy(alpha = 0.04f))
                .border(
                    width = 0.8.dp,
                    color = if (applyToAllFuture) btCyanViolet.copy(alpha = 0.36f) else primaryText.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(13.dp),
                )
                .clickable {
                    HapticsEngine.stage1Snap(context)
                    onToggleApplyToAll()
                }
                .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            VolnaSelectBadge(selected = applyToAllFuture, accent = btCyanViolet)
            Text(
                text = stringResource(R.string.bt_music_apply_all_future),
                color = primaryText.copy(alpha = 0.92f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 15.sp,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * Pinned Top Volna Bluetooth Music Player Widget (`ephemeralLiveGlass`):
 * Stays pinned at the top while the configured Bluetooth device is connected,
 * smoothly combining idle 1-tap launch/play and live `NowPlayingState` album art & `⏮ ⏯ ⏭` controls!
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VolnaBluetoothMusicDeckWidget(
    device: ConnectedBluetoothAudioDevice,
    batteryLabel: String?,
    boundApp: AppEntry,
    displayAppLabel: String,
    nowPlaying: NowPlayingState?,
    accent: Color,
    onChangeMusicApp: () -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val primaryText = adaptivePrimaryTextColor()

    val brandTint = remember(boundApp.packageName, accent) {
        AudioReflexController.brandTintForMusicPackage(boundApp.packageName, accent)
    }
    val cardTint = nowPlaying?.accentTint ?: brandTint
    val isPlaying = nowPlaying?.isPlaying == true
    val iconPx = with(density) { 48.dp.roundToPx() }
    val appIcon = rememberAppIcon(boundApp, iconPx)

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .ephemeralLiveGlass(
                shape = RoundedCornerShape(22.dp),
                accentTint = cardTint,
                fillAlpha = 0.73f,
                cornerRadiusDp = 22.dp,
            )
            .combinedClickable(
                onClick = {
                    HapticsEngine.stage1Snap(context)
                    if (nowPlaying != null) {
                        LauncherNotificationHub.fireNotificationClick(
                            context = context,
                            intent = nowPlaying.notificationIntent ?: nowPlaying.sessionActivity,
                            fallbackPackage = nowPlaying.packageName,
                        )
                    } else {
                        openApp(context, boundApp)
                    }
                },
                onLongClick = {
                    HapticsEngine.stage1Snap(context)
                    onChangeMusicApp()
                },
            )
            .padding(start = 15.dp, end = 12.dp, top = 10.dp, bottom = 11.dp)
            .testTag("bt-pinned-music-widget"),
    ) {
        // Top Bluetooth Device Telemetry Bar + Live Acoustic Equalizer + 1-Tap Player Switcher
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .clip(RoundedCornerShape(50))
                    .background(cardTint.copy(alpha = 0.16f))
                    .border(0.75.dp, cardTint.copy(alpha = 0.42f), RoundedCornerShape(50))
                    .clickable {
                        HapticsEngine.stage1Snap(context)
                        onChangeMusicApp()
                    }
                    .padding(horizontal = 9.dp, vertical = 3.5.dp),
            ) {
                HeadphonesVectorGlyph(size = 12.dp, color = cardTint)
                Text(
                    text = device.deviceName,
                    color = primaryText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!batteryLabel.isNullOrBlank()) {
                    Text(
                        text = "· $batteryLabel",
                        color = cardTint,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            if (nowPlaying != null) {
                MediaFeedbackControlsCluster(
                    likeControl = nowPlaying.likeControl,
                    dislikeControl = nowPlaying.dislikeControl,
                    buttonHeight = 26.dp,
                    onLikeClick = {
                        HapticsEngine.stage1Snap(context)
                        LauncherNotificationHub.triggerMediaLike(context)
                    },
                    onDislikeClick = {
                        HapticsEngine.stage1Snap(context)
                        LauncherNotificationHub.triggerMediaDislike(context)
                    },
                )
            }

            LiveAcousticEqualizerBars(
                isPlaying = isPlaying,
                color = cardTint,
                modifier = Modifier.size(width = 18.dp, height = 13.dp),
            )

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(primaryText.copy(alpha = 0.07f))
                    .clickable {
                        HapticsEngine.stage1Snap(context)
                        onChangeMusicApp()
                    }
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text = stringResource(R.string.bt_music_change_app_cd),
                    color = MutedFrostText,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }

        // Main Cover + Track/App Metadata + Full Transport Controls (⏮  ⏯  ⏭)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (nowPlaying?.albumArt != null) {
                Image(
                    bitmap = nowPlaying.albumArt,
                    contentDescription = nowPlaying.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(0.85.dp, cardTint.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(46.dp)
                        .adaptiveIconJewelFrame(RoundedCornerShape(14.dp), cardTint),
                ) {
                    if (appIcon != null) {
                        Image(
                            bitmap = appIcon,
                            contentDescription = displayAppLabel,
                            modifier = Modifier.matchParentSize(),
                        )
                    } else {
                        HeadphonesVectorGlyph(size = 20.dp, color = cardTint)
                    }
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = nowPlaying?.title?.takeIf { it.isNotBlank() } ?: displayAppLabel,
                    color = primaryText,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee(),
                )
                Text(
                    text = when {
                        nowPlaying != null && nowPlaying.artist.isNotBlank() -> "${nowPlaying.artist} · $displayAppLabel"
                        nowPlaying != null -> displayAppLabel
                        else -> stringResource(R.string.bt_music_ready_subtitle)
                    },
                    color = MutedFrostText,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Transport Deck: Previous (⏮) · Play/Pause (⏯) · Next (⏭)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(primaryText.copy(alpha = 0.08f))
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            AudioReflexController.skipPreviousForApp(
                                context,
                                nowPlaying?.packageName ?: boundApp.packageName,
                            )
                        },
                ) {
                    SkipPreviousVectorGlyph(size = 13.5.dp, color = primaryText)
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(cardTint.copy(alpha = 0.26f))
                        .border(1.dp, cardTint.copy(alpha = 0.62f), CircleShape)
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            if (nowPlaying != null) {
                                if (!LauncherNotificationHub.playOrToggleMedia()) {
                                    AudioReflexController.playOrLaunchMusicApp(context, boundApp)
                                }
                            } else {
                                AudioReflexController.playOrLaunchMusicApp(context, boundApp)
                            }
                        },
                ) {
                    PlayPauseVectorGlyph(isPlaying = isPlaying, size = 16.5.dp, color = primaryText)
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(primaryText.copy(alpha = 0.08f))
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            AudioReflexController.skipNextForApp(
                                context,
                                nowPlaying?.packageName ?: boundApp.packageName,
                            )
                        },
                ) {
                    SkipNextVectorGlyph(size = 13.5.dp, color = primaryText)
                }
            }
        }
    }
}

@Composable
private fun BluetoothAcousticCrestBadge(
    tint: Color,
    size: Dp,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(13.dp))
            .background(
                Brush.linearGradient(
                    listOf(tint.copy(alpha = 0.26f), tint.copy(alpha = 0.10f)),
                ),
            )
            .border(0.9.dp, tint.copy(alpha = 0.48f), RoundedCornerShape(13.dp)),
    ) {
        Canvas(modifier = Modifier.size(size * 0.56f)) {
            val w = this.size.width
            val h = this.size.height
            val stroke = 1.6.dp.toPx()
            // Bluetooth rune core
            val rune = Path().apply {
                moveTo(w * 0.28f, h * 0.30f)
                lineTo(w * 0.64f, h * 0.68f)
                lineTo(w * 0.46f, h * 0.88f)
                lineTo(w * 0.46f, h * 0.12f)
                lineTo(w * 0.64f, h * 0.32f)
                lineTo(w * 0.28f, h * 0.70f)
            }
            drawPath(rune, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
            // Acoustic wave arc on right
            drawArc(
                color = tint.copy(alpha = 0.75f),
                startAngle = -45f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(w * 0.44f, h * 0.22f),
                size = Size(w * 0.48f, h * 0.56f),
                style = Stroke(width = stroke * 0.85f, cap = StrokeCap.Round),
            )
        }
    }
}

@Composable
private fun LiveAcousticEqualizerBars(
    isPlaying: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "btEq")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1150, easing = LinearEasing), RepeatMode.Restart),
        label = "btEqPhase",
    )

    Canvas(modifier = modifier) {
        val barCount = 4
        val barW = 2.4.dp.toPx()
        val gap = ((size.width - barW * barCount) / (barCount - 1).coerceAtLeast(1)).coerceAtLeast(1f)
        val phases = floatArrayOf(0f, 1.35f, 2.55f, 3.85f)
        val idleFracs = floatArrayOf(0.32f, 0.54f, 0.40f, 0.28f)
        for (i in 0 until barCount) {
            val frac = if (isPlaying) {
                (0.28f + 0.70f * ((sin(phase + phases[i]) + 1f) * 0.5f)).coerceIn(0.22f, 1f)
            } else {
                idleFracs[i]
            }
            val bh = (size.height * frac).coerceAtLeast(barW)
            val x = i * (barW + gap)
            val y = (size.height - bh) * 0.5f
            drawRoundRect(
                color = if (isPlaying) color else color.copy(alpha = 0.45f),
                topLeft = Offset(x, y),
                size = Size(barW, bh),
                cornerRadius = CornerRadius(barW, barW),
            )
        }
    }
}

@Composable
private fun SkipPreviousVectorGlyph(
    size: Dp,
    color: Color,
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = 1.8.dp.toPx()
        drawLine(
            color = color,
            start = Offset(w * 0.20f, h * 0.20f),
            end = Offset(w * 0.20f, h * 0.80f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        val tri = Path().apply {
            moveTo(w * 0.82f, h * 0.20f)
            lineTo(w * 0.34f, h * 0.50f)
            lineTo(w * 0.82f, h * 0.80f)
            close()
        }
        drawPath(tri, color = color)
    }
}

/**
 * Unified VolnaGlassDialog Picker for selecting a Bluetooth music app (music apps floated to top, full search below).
 */
@Composable
fun VolnaBluetoothMusicPickerDialog(
    title: String,
    musicApps: List<AppEntry>,
    allApps: List<AppEntry>,
    customNames: Map<String, String>,
    currentSelectedPackage: String,
    initialApplyToAllFuture: Boolean,
    showApplyToAllCheckbox: Boolean = true,
    showUnpinDeviceButton: Boolean = false,
    accent: Color,
    onDismiss: () -> Unit,
    onPickApp: (app: AppEntry, applyToAllFuture: Boolean) -> Unit,
    onUnpinDevice: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val primaryText = adaptivePrimaryTextColor()
    val iconPx = with(density) { 36.dp.roundToPx() }

    var searchQuery by remember { mutableStateOf("") }
    var applyAll by remember(initialApplyToAllFuture) { mutableStateOf(initialApplyToAllFuture) }

    val orderedCandidates = remember(musicApps, allApps, customNames) {
        val musicPkgs = musicApps.map { it.packageName }.toSet()
        val others = allApps
            .distinctBy { it.packageName }
            .filter { it.packageName !in musicPkgs }
            .sortedBy { (customNames[it.packageName] ?: it.label).lowercase() }
        musicApps + others
    }

    val filtered = remember(orderedCandidates, customNames, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            orderedCandidates
        } else {
            orderedCandidates.mapNotNull { app ->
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
        maxWidth = 440.dp,
        maxHeight = 620.dp,
    ) {
        VolnaDialogHeader(
            title = title,
            accent = accent,
            onClose = onDismiss,
        )

        VolnaGlassTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = stringResource(R.string.app_picker_search_hint),
            accent = accent,
            isSearch = true,
            modifier = Modifier.fillMaxWidth(),
        )

        if (showApplyToAllCheckbox) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (applyAll) accent.copy(alpha = 0.14f) else primaryText.copy(alpha = 0.045f))
                    .border(
                        width = 0.85.dp,
                        color = if (applyAll) accent.copy(alpha = 0.48f) else primaryText.copy(alpha = 0.11f),
                        shape = RoundedCornerShape(14.dp),
                    )
                    .clickable {
                        HapticsEngine.stage1Snap(context)
                        applyAll = !applyAll
                    }
                    .padding(horizontal = 12.dp, vertical = 9.dp),
            ) {
                VolnaSelectBadge(selected = applyAll, accent = accent)
                Text(
                    text = stringResource(R.string.bt_music_apply_all_future),
                    color = primaryText,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        val musicPkgSet = remember(musicApps) { musicApps.map { it.packageName }.toSet() }
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            items(filtered, key = { it.packageName }) { app ->
                val selected = app.packageName == currentSelectedPackage
                val isMusic = app.packageName in musicPkgSet
                val label = customNames[app.packageName] ?: app.label
                val bmp = rememberAppIcon(app, iconPx)
                val rowTint = if (isMusic) AudioReflexController.brandTintForMusicPackage(app.packageName, accent) else accent

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            when {
                                selected -> rowTint.copy(alpha = 0.18f)
                                isMusic -> rowTint.copy(alpha = 0.07f)
                                else -> primaryText.copy(alpha = 0.03f)
                            },
                        )
                        .then(
                            if (selected || isMusic) {
                                Modifier.border(
                                    width = if (selected) 1.2.dp else 0.75.dp,
                                    color = rowTint.copy(alpha = if (selected) 0.65f else 0.24f),
                                    shape = RoundedCornerShape(14.dp),
                                )
                            } else {
                                Modifier
                            },
                        )
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            onPickApp(app, applyAll)
                        }
                        .padding(horizontal = 11.dp, vertical = 8.dp),
                ) {
                    VolnaSelectBadge(selected = selected, accent = rowTint)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .adaptiveIconJewelFrame(RoundedCornerShape(10.dp), rowTint),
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
                        fontSize = 14.sp,
                        fontWeight = if (selected || isMusic) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (showUnpinDeviceButton && onUnpinDevice != null) {
                VolnaDialogSecondaryButton(
                    text = stringResource(R.string.bt_music_unpin_device_btn),
                    isDestructive = true,
                    onClick = onUnpinDevice,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            VolnaDialogSecondaryButton(
                text = stringResource(R.string.cancel),
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * Settings → Category 1 (`Главный экран`) Bluetooth Music Management Card.
 */
@Composable
fun VolnaBluetoothMusicSettingsSection(
    waveState: WaveLauncherState,
    allApps: List<AppEntry>,
    accent: Color,
    primaryText: Color,
) {
    val context = LocalContext.current
    val musicApps = remember(allApps, waveState.recentApps) {
        AudioReflexController.discoverInstalledMusicApps(allApps, waveState.recentApps)
    }
    val byPkg = remember(allApps) { allApps.distinctBy { it.packageName }.associateBy { it.packageName } }

    var pickingDefaultApp by remember { mutableStateOf(false) }
    var pickingForDevice by remember { mutableStateOf<BluetoothDeviceMusicBinding?>(null) }

    if (pickingDefaultApp) {
        VolnaBluetoothMusicPickerDialog(
            title = stringResource(R.string.bt_music_picker_default_title),
            musicApps = musicApps,
            allApps = allApps,
            customNames = waveState.customNames,
            currentSelectedPackage = waveState.defaultBluetoothMusicPackage,
            initialApplyToAllFuture = true,
            showApplyToAllCheckbox = false,
            showUnpinDeviceButton = waveState.defaultBluetoothMusicPackage.isNotBlank(),
            accent = accent,
            onDismiss = { pickingDefaultApp = false },
            onPickApp = { app, _ ->
                pickingDefaultApp = false
                WaveStateRepository.update(context) { it.copy(defaultBluetoothMusicPackage = app.packageName) }
            },
            onUnpinDevice = {
                pickingDefaultApp = false
                WaveStateRepository.update(context) { it.copy(defaultBluetoothMusicPackage = "") }
            },
        )
    }

    pickingForDevice?.let { targetBind ->
        VolnaBluetoothMusicPickerDialog(
            title = stringResource(R.string.bt_music_picker_title, targetBind.deviceName),
            musicApps = musicApps,
            allApps = allApps,
            customNames = waveState.customNames,
            currentSelectedPackage = targetBind.musicPackage,
            initialApplyToAllFuture = false,
            showApplyToAllCheckbox = true,
            showUnpinDeviceButton = true,
            accent = accent,
            onDismiss = { pickingForDevice = null },
            onPickApp = { app, applyAll ->
                pickingForDevice = null
                WaveStateRepository.update(context) { st ->
                    val updated = targetBind.copy(
                        musicPackage = app.packageName,
                        ignored = false,
                        pinTopPlayer = true,
                        updatedAtMs = System.currentTimeMillis(),
                    )
                    st.copy(
                        defaultBluetoothMusicPackage = if (applyAll) app.packageName else st.defaultBluetoothMusicPackage,
                        bluetoothMusicBindings = st.bluetoothMusicBindings + (targetBind.deviceKey to updated),
                    )
                }
            },
            onUnpinDevice = {
                pickingForDevice = null
                WaveStateRepository.update(context) { st ->
                    st.copy(bluetoothMusicBindings = st.bluetoothMusicBindings - targetBind.deviceKey)
                }
            },
        )
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(R.string.bt_music_settings_title),
            color = primaryText,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(primaryText.copy(alpha = 0.045f))
                .clickable {
                    HapticsEngine.stage1Snap(context)
                    WaveStateRepository.update(context) { it.copy(bluetoothMusicEnabled = !it.bluetoothMusicEnabled) }
                }
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            VolnaSelectBadge(selected = waveState.bluetoothMusicEnabled, accent = accent)
            Text(
                text = stringResource(R.string.bt_music_settings_toggle),
                color = primaryText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
        }

        if (waveState.bluetoothMusicEnabled) {
            val defaultAppLabel = waveState.defaultBluetoothMusicPackage
                .takeIf { it.isNotBlank() }
                ?.let { pkg -> waveState.customNames[pkg] ?: byPkg[pkg]?.label }
                ?: stringResource(R.string.bt_music_settings_ask_each)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.11f))
                    .border(0.85.dp, accent.copy(alpha = 0.34f), RoundedCornerShape(14.dp))
                    .clickable {
                        HapticsEngine.stage1Snap(context)
                        pickingDefaultApp = true
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                HeadphonesVectorGlyph(size = 15.dp, color = accent)
                Text(
                    text = stringResource(R.string.bt_music_settings_default_fmt, defaultAppLabel),
                    color = primaryText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(R.string.edit),
                    color = accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            waveState.bluetoothMusicBindings.values
                .sortedByDescending { it.updatedAtMs }
                .forEach { bind ->
                    val boundLabel = if (bind.ignored || bind.musicPackage.isBlank()) {
                        "—"
                    } else {
                        waveState.customNames[bind.musicPackage] ?: byPkg[bind.musicPackage]?.label ?: bind.musicPackage
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(primaryText.copy(alpha = 0.04f))
                            .clickable {
                                HapticsEngine.stage1Snap(context)
                                pickingForDevice = bind
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = bind.deviceName,
                                color = primaryText,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = boundLabel,
                                color = MutedFrostText,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(primaryText.copy(alpha = 0.07f))
                                .clickable {
                                    HapticsEngine.stage1Snap(context)
                                    WaveStateRepository.update(context) { st ->
                                        st.copy(bluetoothMusicBindings = st.bluetoothMusicBindings - bind.deviceKey)
                                    }
                                },
                        ) {
                            VolnaCloseCrossGlyph(size = 8.5.dp, color = MutedFrostText)
                        }
                    }
                }
        }
    }
}

// =========================================================================================
// 120Hz Interactive Elastic Pull-to-Search & Pull-to-Quick-Action Engine + Morph & Guards
// =========================================================================================

/**
 * Global exclusivity guard ensuring that once a vertical Pull-to-Quick-Action or Pull-to-Search
 * gesture engages, zero stray widget long-presses, shortcut long-presses, or background taps fire!
 */
private fun monotonicUptimeMs(): Long =
    runCatching { monotonicUptimeMs() }.getOrElse { System.nanoTime() / 1_000_000L }

object VolnaPullGestureGuard {
    private val pullActive = AtomicBoolean(false)
    private val lastPullReleaseUptimeMs = AtomicLong(0L)

    fun setPullActive(active: Boolean) {
        val prev = pullActive.getAndSet(active)
        if (prev && !active) {
            lastPullReleaseUptimeMs.set(monotonicUptimeMs())
        }
    }

    fun isSuppressed(graceMs: Long = 240L): Boolean {
        if (pullActive.get()) return true
        val elapsed = monotonicUptimeMs() - lastPullReleaseUptimeMs.get()
        return elapsed in 0..graceMs
    }
}

/**
 * Live `boundsInRoot()` coordinate handoff bridge so the rising Pull-to-Search glass capsule
 * morphs with 0.0px precision directly into the real Search input bar across devices with or
 * without soft keyboards, portrait/landscape phones, unfolded foldables, and tablets!
 */
object VolnaSearchBarMorphBridge {
    @Volatile
    private var latestPullCapsuleRect: Rect = Rect.Zero

    @Volatile
    private var armedOriginRect: Rect? = null

    @Volatile
    private var armedAtUptimeMs: Long = 0L

    fun recordPullCapsuleBounds(rect: Rect) {
        if (rect.width > 10f && rect.height > 10f) {
            latestPullCapsuleRect = rect
        }
    }

    fun armMorphOnCommit() {
        val snap = latestPullCapsuleRect
        if (snap.width > 10f && snap.height > 10f) {
            armedOriginRect = snap
            armedAtUptimeMs = monotonicUptimeMs()
        } else {
            armedOriginRect = null
        }
    }

    fun hasFreshOrigin(maxAgeMs: Long = 700L): Boolean {
        val rect = armedOriginRect ?: return false
        return rect.width > 10f && (monotonicUptimeMs() - armedAtUptimeMs) in 0..maxAgeMs
    }

    fun consumePendingOrigin(maxAgeMs: Long = 700L): Rect? {
        val rect = armedOriginRect ?: return null
        val age = monotonicUptimeMs() - armedAtUptimeMs
        armedOriginRect = null
        return if (rect.width > 10f && age in 0..maxAgeMs) rect else null
    }
}

@Stable
class VolnaSearchPullState(
    private val scope: CoroutineScope,
    private val commitThresholdPx: Float,
    private val restingBottomClutchPx: Float = 0f,
    private val spilloverBottomClutchPx: Float = 0f,
    private val restingTopClutchPx: Float = 0f,
    private val spilloverTopClutchPx: Float = 0f,
) {
    private var settleJob: Job? = null
    private var dragOffsetState by mutableFloatStateOf(0f)
    private var clutchAccumulatedPx by mutableFloatStateOf(0f)

    /**
     * True when the current touch stroke consumed real vertical list scroll pixels before reaching the
     * top/bottom boundary. Engages a firmer boundary stop (`spilloverBottomClutchPx`) and disables
     * velocity-fling auto-commit so scrolling down to read bottom notifications never opens Search by accident!
     */
    var touchSessionScrolledContent by mutableStateOf(false)
        private set

    /** Active touch session polarity: `+1` = downward pull, `-1` = upward pull, `0` = idle. */
    var gesturePolarity by mutableIntStateOf(0)
        private set

    /** Last active visual polarity (`+1` = top-down pull, `-1` = bottom-up pull) preserved during spring-back! */
    var lastVisualPolarity by mutableIntStateOf(-1)
        private set

    /** Configured base action for the active pull direction (`"search"`, `"notifications"`, `"quick_settings"`, `"lock"`, `"customize"`). */
    var sessionBaseActionId by mutableStateOf("search")
        private set

    /** Live targeted action during pull (can be steered horizontally across Quick Actions while holding!). */
    var activeActionId by mutableStateOf("search")
        private set

    /** Signed pull offset in pixels (`> 0` = pulling down, `< 0` = pulling up). */
    val signedOffsetPx: Float get() = dragOffsetState

    /** Normalized progress `0f..1.35f` where `1.0f` = ready to execute on release. */
    val progress: Float
        get() = (kotlin.math.abs(dragOffsetState) / commitThresholdPx.coerceAtLeast(1f)).coerceIn(0f, 1.35f)

    /**
     * Normalized `0f..1f` pre-release magnetic latch tension at the bottom floor, allowing the subtle
     * Specular Horizon Handle to glow and widen smoothly as the thumb leans against the stop!
     */
    val bottomClutchTensionFraction: Float
        get() {
            if (gesturePolarity < 0) return 1f
            if (clutchAccumulatedPx >= 0f) return 0f
            val req = requiredClutchFor(-1)
            if (req <= 1f) return 0f
            return ((-clutchAccumulatedPx) / req).coerceIn(0f, 1f)
        }

    private fun requiredClutchFor(intendedPolarity: Int): Float = when {
        intendedPolarity < 0 -> if (touchSessionScrolledContent) spilloverBottomClutchPx else restingBottomClutchPx
        intendedPolarity > 0 -> if (touchSessionScrolledContent) spilloverTopClutchPx else restingTopClutchPx
        else -> 0f
    }

    fun onTouchDown() {
        touchSessionScrolledContent = false
        if (gesturePolarity == 0 && kotlin.math.abs(dragOffsetState) < 0.5f) {
            clutchAccumulatedPx = 0f
        }
    }

    fun notifyContentScrolled(consumedY: Float) {
        if (kotlin.math.abs(consumedY) > 1.5f && gesturePolarity == 0) {
            touchSessionScrolledContent = true
            clutchAccumulatedPx = 0f
        }
    }

    fun clearClutchOnPointerUp() {
        if (gesturePolarity == 0 && kotlin.math.abs(dragOffsetState) < 0.5f) {
            clutchAccumulatedPx = 0f
            touchSessionScrolledContent = false
        }
    }

    val isPullFromTop: Boolean
        get() = when {
            dragOffsetState > 0.2f -> true
            dragOffsetState < -0.2f -> false
            else -> lastVisualPolarity > 0
        }

    val isQuickActionSession: Boolean
        get() {
            val base = sessionBaseActionId
            return base.isNotBlank() && base != "none" && base != "search" && base != "drawer"
        }

    /**
     * Unified 2-Card Horizontal Dual Palette `[Left = "notifications", Right = "quick_settings"]`:
     * Pulling down opens Notifications (left) or Quick Settings (right) with effortless left/right thumb rocking!
     */
    val quickActionPalette: List<String>
        get() = listOf("notifications", "quick_settings")

    /** Continuous normalized horizontal rocker position `-1f..+1f` (`-1f` = Left Notifications, `+1f` = Right Quick Settings). */
    var horizontalSteerNorm by mutableFloatStateOf(-1f)
        private set

    var thresholdArmed by mutableStateOf(false)
        private set
    var halfwayTicked by mutableStateOf(false)
        private set

    fun addDelta(
        deltaPx: Float,
        intendedPolarity: Int,
        intendedActionId: String = "search",
        onClutchDetentReleaseTick: () -> Unit = {},
        onHalfwayTick: () -> Unit,
        onCommitArmedTick: () -> Unit,
        onDisarmedTick: () -> Unit,
    ) {
        if (deltaPx == 0f) return
        settleJob?.cancel()
        settleJob = null

        var effectiveDeltaPx = deltaPx
        if (gesturePolarity == 0) {
            if (intendedPolarity == 0) return
            val requiredClutch = requiredClutchFor(intendedPolarity)
            if (requiredClutch > 0.5f) {
                val nextClutch = if (intendedPolarity < 0) {
                    (clutchAccumulatedPx + deltaPx).coerceAtMost(0f)
                } else {
                    (clutchAccumulatedPx + deltaPx).coerceAtLeast(0f)
                }
                clutchAccumulatedPx = nextClutch
                val absClutch = kotlin.math.abs(nextClutch)
                if (absClutch < requiredClutch) {
                    // Magnetically latched at the boundary stop: absorb micro-overscroll silently!
                    return
                }
                effectiveDeltaPx = if (intendedPolarity < 0) {
                    nextClutch + requiredClutch
                } else {
                    nextClutch - requiredClutch
                }
                onClutchDetentReleaseTick()
            }

            gesturePolarity = intendedPolarity
            lastVisualPolarity = intendedPolarity
            val cleanAction = when (intendedActionId) {
                "drawer" -> "search"
                "quick_settings" -> "quick_settings"
                "search", "none" -> intendedActionId
                else -> "notifications"
            }
            sessionBaseActionId = cleanAction
            activeActionId = cleanAction
            horizontalSteerNorm = if (cleanAction == "quick_settings") 1f else -1f
            VolnaPullGestureGuard.setPullActive(true)
            if (kotlin.math.abs(effectiveDeltaPx) < 0.01f) return
        }

        val current = dragOffsetState
        val absCur = kotlin.math.abs(current)
        val expanding = (gesturePolarity > 0 && effectiveDeltaPx > 0f) || (gesturePolarity < 0 && effectiveDeltaPx < 0f)
        val resist = if (!expanding) {
            // 1:1 responsive retraction when scrubbing back toward cancel!
            0.96f
        } else {
            when {
                absCur > commitThresholdPx -> 0.36f
                absCur > commitThresholdPx * 0.55f -> 0.68f
                else -> 0.88f
            }
        }

        val unclamped = current + effectiveDeltaPx * resist
        val next = if (gesturePolarity > 0) {
            unclamped.coerceIn(0f, commitThresholdPx * 1.42f)
        } else {
            unclamped.coerceIn(-commitThresholdPx * 1.42f, 0f)
        }
        val nextProg = kotlin.math.abs(next) / commitThresholdPx.coerceAtLeast(1f)

        if (!halfwayTicked && nextProg >= 0.45f) {
            halfwayTicked = true
            onHalfwayTick()
        } else if (halfwayTicked && nextProg < 0.22f) {
            halfwayTicked = false
        }

        if (!thresholdArmed && nextProg >= 1.0f) {
            thresholdArmed = true
            onCommitArmedTick()
        } else if (thresholdArmed && nextProg < 0.88f) {
            thresholdArmed = false
            onDisarmedTick()
        }

        dragOffsetState = next
    }

    fun updateDualRocker(relativeRockerPx: Float, halfSpanPx: Float): Boolean {
        if (gesturePolarity == 0 || !isQuickActionSession || halfSpanPx <= 1f) return false
        val norm = (relativeRockerPx / halfSpanPx).coerceIn(-1f, 1f)
        horizontalSteerNorm = norm
        val nextAction = when (activeActionId) {
            "quick_settings" -> if (norm <= -0.25f) "notifications" else "quick_settings"
            else -> if (norm >= 0.25f) "quick_settings" else "notifications"
        }
        if (nextAction != activeActionId) {
            activeActionId = nextAction
            return true
        }
        return false
    }

    fun settleOnRelease(
        velocityY: Float,
        onCommitAction: (String) -> Unit,
    ) {
        val cur = dragOffsetState
        val pol = gesturePolarity
        val prog = kotlin.math.abs(cur) / commitThresholdPx.coerceAtLeast(1f)
        val allowVelocityShortcut = !touchSessionScrolledContent
        val fastFlingSameDir = allowVelocityShortcut && (
            (pol > 0 && cur > 0f && velocityY > 1200f && prog >= 0.46f) ||
                (pol < 0 && cur < 0f && velocityY < -1450f && prog >= 0.58f)
            )
        val shouldOpen = (thresholdArmed || prog >= 1.0f || fastFlingSameDir) && prog >= 0.38f
        val committedAction = activeActionId

        clutchAccumulatedPx = 0f
        touchSessionScrolledContent = false
        thresholdArmed = false
        halfwayTicked = false
        gesturePolarity = 0
        VolnaPullGestureGuard.setPullActive(false)
        settleJob?.cancel()

        if (shouldOpen) {
            horizontalSteerNorm = 0f
            if (committedAction == "search" || committedAction == "drawer") {
                VolnaSearchBarMorphBridge.armMorphOnCommit()
            }
            // Latch commit action BEFORE zeroing dragOffsetState so HomeScreen captures exact pull progress with 0-frame gap!
            onCommitAction(committedAction)
            dragOffsetState = 0f
        } else if (kotlin.math.abs(cur) > 0.5f) {
            val startVal = cur
            settleJob = scope.launch {
                animate(
                    initialValue = startVal,
                    targetValue = 0f,
                    animationSpec = waveSpring(dampingRatio = 1.0f, stiffness = 500f),
                ) { value, _ ->
                    dragOffsetState = value
                }
                dragOffsetState = 0f
            }
        } else {
            dragOffsetState = 0f
        }
    }

    fun resetImmediate() {
        settleJob?.cancel()
        settleJob = null
        clutchAccumulatedPx = 0f
        touchSessionScrolledContent = false
        thresholdArmed = false
        halfwayTicked = false
        gesturePolarity = 0
        horizontalSteerNorm = 0f
        VolnaPullGestureGuard.setPullActive(false)
        dragOffsetState = 0f
    }
}

@Composable
fun rememberVolnaSearchPullState(
    commitThresholdDp: Dp = 118.dp,
    restingBottomClutchDp: Dp = 24.dp,
    spilloverBottomClutchDp: Dp = 68.dp,
    restingTopClutchDp: Dp = 8.dp,
    spilloverTopClutchDp: Dp = 48.dp,
): VolnaSearchPullState {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val thresholdPx = with(density) { commitThresholdDp.toPx() }
    val restBottomPx = with(density) { restingBottomClutchDp.toPx() }
    val spillBottomPx = with(density) { spilloverBottomClutchDp.toPx() }
    val restTopPx = with(density) { restingTopClutchDp.toPx() }
    val spillTopPx = with(density) { spilloverTopClutchDp.toPx() }
    return remember(thresholdPx, restBottomPx, spillBottomPx, restTopPx, spillTopPx) {
        VolnaSearchPullState(
            scope = scope,
            commitThresholdPx = thresholdPx,
            restingBottomClutchPx = restBottomPx,
            spilloverBottomClutchPx = spillBottomPx,
            restingTopClutchPx = restTopPx,
            spilloverTopClutchPx = spillTopPx,
        )
    }
}

/**
 * Attaches 120Hz bidirectional pull physics via `NestedScrollConnection` for BOTH Universal Search
 * AND all Quick Actions (`notifications`, `quick_settings`, `lock`, `customize`):
 * - Pull down past top when [downActionId] != `"none"` -> unfurls from the TOP!
 * - Pull up past bottom when [upActionId] != `"none"` -> unfurls from the BOTTOM & morphs into real Search bar!
 * - Consumes residual pointer events in `PointerEventPass.Final` while active so zero stray widget long-presses
 *   or taps can trigger underneath an active pull gesture!
 */
@Composable
fun Modifier.volnaInteractiveSearchPull(
    pullState: VolnaSearchPullState,
    enabled: Boolean,
    downActionId: String,
    upActionId: String,
    onTriggerAction: (String) -> Unit,
): Modifier {
    val context = LocalContext.current
    val density = LocalDensity.current
    val liveEnabled by rememberUpdatedState(enabled)
    val liveDownAction by rememberUpdatedState(downActionId)
    val liveUpAction by rememberUpdatedState(upActionId)
    val liveTrigger by rememberUpdatedState(onTriggerAction)
    val steerStepPx = with(density) { 26.dp.toPx() }

    LaunchedEffect(enabled) {
        if (!enabled) pullState.resetImmediate()
    }

    val connection = remember(pullState) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!liveEnabled || source != NestedScrollSource.UserInput) return Offset.Zero
                val pol = pullState.gesturePolarity
                val cur = pullState.signedOffsetPx

                if (pol > 0 && cur > 0.5f && available.y < 0f) {
                    val maxNeeded = -cur / 0.96f
                    val consumedY = available.y.coerceAtLeast(maxNeeded)
                    pullState.addDelta(
                        deltaPx = available.y,
                        intendedPolarity = 1,
                        intendedActionId = liveDownAction,
                        onHalfwayTick = { HapticsEngine.swipeTensionTick(context) },
                        onCommitArmedTick = { HapticsEngine.stage1Snap(context) },
                        onDisarmedTick = { HapticsEngine.swipeTensionTick(context) },
                    )
                    return Offset(0f, consumedY)
                }
                if (pol < 0 && cur < -0.5f && available.y > 0f) {
                    val maxNeeded = -cur / 0.96f
                    val consumedY = available.y.coerceAtMost(maxNeeded)
                    pullState.addDelta(
                        deltaPx = available.y,
                        intendedPolarity = -1,
                        intendedActionId = liveUpAction,
                        onHalfwayTick = { HapticsEngine.swipeTensionTick(context) },
                        onCommitArmedTick = { HapticsEngine.stage1Snap(context) },
                        onDisarmedTick = { HapticsEngine.swipeTensionTick(context) },
                    )
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (!liveEnabled || source != NestedScrollSource.UserInput) return Offset.Zero
                if (kotlin.math.abs(consumed.y) > 1.5f) {
                    pullState.notifyContentScrolled(consumed.y)
                }
                val pol = pullState.gesturePolarity

                if (available.y > 0.5f) {
                    if (pol < 0) {
                        return Offset(0f, available.y)
                    }
                    val act = liveDownAction
                    if (act.isNotBlank() && act != "none") {
                        pullState.addDelta(
                            deltaPx = available.y,
                            intendedPolarity = 1,
                            intendedActionId = act,
                            onClutchDetentReleaseTick = { HapticsEngine.swipeTensionTick(context) },
                            onHalfwayTick = { HapticsEngine.swipeTensionTick(context) },
                            onCommitArmedTick = { HapticsEngine.stage1Snap(context) },
                            onDisarmedTick = { HapticsEngine.swipeTensionTick(context) },
                        )
                        return Offset(0f, available.y)
                    }
                } else if (available.y < -0.5f) {
                    if (pol > 0) {
                        return Offset(0f, available.y)
                    }
                    val act = liveUpAction
                    if (act.isNotBlank() && act != "none") {
                        pullState.addDelta(
                            deltaPx = available.y,
                            intendedPolarity = -1,
                            intendedActionId = act,
                            onClutchDetentReleaseTick = { HapticsEngine.swipeTensionTick(context) },
                            onHalfwayTick = { HapticsEngine.swipeTensionTick(context) },
                            onCommitArmedTick = { HapticsEngine.stage1Snap(context) },
                            onDisarmedTick = { HapticsEngine.swipeTensionTick(context) },
                        )
                        return Offset(0f, available.y)
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pullState.gesturePolarity != 0 || kotlin.math.abs(pullState.signedOffsetPx) > 0.5f) {
                    pullState.settleOnRelease(available.y) { committedAction ->
                        HapticsEngine.stage1Snap(context)
                        liveTrigger(committedAction)
                    }
                    return available
                }
                pullState.clearClutchOnPointerUp()
                return Velocity.Zero
            }
        }
    }

    return this
        .pointerInput(pullState, enabled, steerStepPx) {
            if (!enabled) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                pullState.onTouchDown()
                var anchorX = down.position.x
                var anchorLocked = false
                var pullWasEngaged = false
                while (true) {
                    val initEv = awaitPointerEvent(PointerEventPass.Initial)
                    val ptr = initEv.changes.firstOrNull { it.id == down.id }
                        ?: initEv.changes.firstOrNull { it.pressed }
                    if (pullState.gesturePolarity != 0) {
                        pullWasEngaged = true
                        if (ptr != null && ptr.pressed && pullState.isQuickActionSession) {
                            if (!anchorLocked) {
                                // Start rocker biased to the initial side (`-steerStepPx` for Left Notifications, `+steerStepPx` for Right Quick Settings)
                                val initBias = if (pullState.activeActionId == "quick_settings") steerStepPx else -steerStepPx
                                anchorX = ptr.position.x - initBias
                                anchorLocked = true
                            } else {
                                // Clamp anchor within +/- steerStepPx of current finger X so reversing direction by ~32dp
                                // ALWAYS toggles immediately no matter how far left or right the thumb traveled!
                                val rawRel = ptr.position.x - anchorX
                                if (rawRel > steerStepPx) {
                                    anchorX = ptr.position.x - steerStepPx
                                } else if (rawRel < -steerStepPx) {
                                    anchorX = ptr.position.x + steerStepPx
                                }
                                val clampedRel = ptr.position.x - anchorX
                                val switched = pullState.updateDualRocker(
                                    relativeRockerPx = clampedRel,
                                    halfSpanPx = steerStepPx,
                                )
                                if (switched) {
                                    HapticsEngine.stage1Snap(context)
                                }
                            }
                        }
                    }
                    // After Main pass (so verticalScroll receives normal deltas), consume any unconsumed changes
                    // once a pull gesture is engaged so child taps / long-presses / widgets cannot fire!
                    val finalEv = awaitPointerEvent(PointerEventPass.Final)
                    if (pullWasEngaged || pullState.gesturePolarity != 0 || kotlin.math.abs(pullState.signedOffsetPx) > 1.5f) {
                        finalEv.changes.forEach { ch ->
                            if (!ch.isConsumed) ch.consume()
                        }
                    }
                    if (finalEv.changes.none { it.pressed }) {
                        pullState.clearClutchOnPointerUp()
                        break
                    }
                }
            }
        }
        .nestedScroll(connection)
}

@Composable
private fun quickActionAccentColor(actionId: String, fallbackAccent: Color): Color = when (actionId) {
    "notifications" -> Color(0xFF3B82F6)
    "quick_settings" -> Color(0xFF06B6D4)
    "search", "drawer" -> Color(0xFF8B5CF6)
    "lock" -> Color(0xFFF59E0B)
    "customize" -> Color(0xFF10B981)
    else -> fallbackAccent
}

@Composable
private fun quickActionTitleText(actionId: String): String = when (actionId) {
    "notifications" -> stringResource(R.string.gesture_opt_shade)
    "quick_settings" -> stringResource(R.string.gesture_opt_quick_settings)
    "search", "drawer" -> stringResource(R.string.gesture_opt_search)
    "lock" -> stringResource(R.string.gesture_opt_lock)
    "customize" -> stringResource(R.string.customize)
    else -> stringResource(R.string.gesture_opt_shade)
}

@Composable
private fun quickActionSubtitleText(actionId: String): String = when (actionId) {
    "notifications" -> stringResource(R.string.pull_qa_shade_sub)
    "quick_settings" -> stringResource(R.string.pull_qa_qs_sub)
    "search", "drawer" -> stringResource(R.string.pull_qa_search_sub)
    "lock" -> stringResource(R.string.pull_qa_lock_sub)
    "customize" -> stringResource(R.string.pull_qa_settings_sub)
    else -> stringResource(R.string.pull_qa_shade_sub)
}

/**
 * Directional Prismatic Specular Glass Capsule & Illustrated Bento Showcase:
 * - **Swipe DOWN (`isPullFromTop == true`)**: descends from the TOP (`Alignment.TopCenter`) below the status bar,
 *   leading with the glass action capsule, cancel/steer hint pill, and illustrated showcase below!
 * - **Swipe UP (`isPullFromTop == false`)**: rises from the BOTTOM (`Alignment.BottomCenter`), recording its exact
 *   live `boundsInRoot()` so releasing into Search morphs seamlessly into the real Search bar!
 */
@Composable
fun VolnaSearchPullOverlay(
    pullState: VolnaSearchPullState,
    accent: Color,
    bottomPadding: Dp = 28.dp,
    topPadding: Dp = 0.dp,
) {
    // Search pulls are rendered directly inside the single unified WaveUniversalSearchOverlay bar & sheet!
    if (!pullState.isQuickActionSession) return
    val rawProg = pullState.progress
    if (rawProg <= 0.012f) return

    val isDark = LocalIsDarkTheme.current
    val primaryText = adaptivePrimaryTextColor()
    val density = LocalDensity.current
    val p = rawProg.coerceIn(0f, 1.32f)
    val clamped01 = rawProg.coerceIn(0f, 1f)
    val armed = pullState.thresholdArmed || rawProg >= 1.0f
    val isFromTop = pullState.isPullFromTop
    val isQuickAction = pullState.isQuickActionSession
    val activeAction = pullState.activeActionId
    val isSearchTarget = activeAction == "search" || activeAction == "drawer"
    val heroAccent = if (isQuickAction) quickActionAccentColor(activeAction, accent) else accent

    val statusBarTopDp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val effectiveTopSafeDp = maxOf(topPadding, statusBarTopDp + 12.dp)

    val cornerDp = (28f - 4f * clamped01).dp
    val capsuleShape = RoundedCornerShape(cornerDp)
    val slideTravelPx = with(density) { (if (isFromTop) 86.dp else 104.dp).toPx() }
    val bottomSafePx = with(density) { (bottomPadding + 28.dp).toPx() }
    val topSafePx = with(density) { effectiveTopSafeDp.toPx() }

    BoxWithConstraints(
        contentAlignment = if (isFromTop) Alignment.TopCenter else Alignment.BottomCenter,
        modifier = Modifier
            .fillMaxSize()
            .zIndex(18f),
    ) {
        val showFullShowcase = maxHeight >= 500.dp

        // 1. Directional Atmospheric Aurora Glass Veil (top-down for swipe-down, bottom-up for swipe-up!)
        val veilColors = if (isFromTop) {
            listOf(
                (if (isDark) Color(0xFF050811) else Color(0xFFF1F5F9)).copy(alpha = 0.72f * clamped01),
                heroAccent.copy(alpha = if (isDark) 0.17f * clamped01 else 0.12f * clamped01),
                Color.Transparent,
            )
        } else {
            listOf(
                Color.Transparent,
                heroAccent.copy(alpha = if (isDark) 0.16f * clamped01 else 0.11f * clamped01),
                (if (isDark) Color(0xFF050811) else Color(0xFFF1F5F9)).copy(alpha = 0.68f * clamped01),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = (clamped01 * 0.92f).coerceIn(0f, 0.92f) }
                .background(Brush.verticalGradient(colors = veilColors)),
        )

        val searchBarWidthFraction = (0.76f + 0.18f * clamped01).coerceIn(0.76f, 0.94f)
        val barScale = if (armed) {
            1.018f + 0.022f * (p - 1f).coerceAtLeast(0f)
        } else {
            0.88f + 0.12f * clamped01
        }
        val stackOffsetY = if (isFromTop) {
            (topSafePx - (1f - clamped01) * slideTravelPx + (p - 1f).coerceAtLeast(0f) * 20f).roundToInt()
        } else {
            ((1f - clamped01) * slideTravelPx - (p - 1f).coerceAtLeast(0f) * 22f - bottomSafePx).roundToInt()
        }

        @Composable
        fun ShowcaseBlock() {
            if (showFullShowcase && clamped01 > 0.16f) {
                val cardProg = ((clamped01 - 0.16f) / 0.84f).coerceIn(0f, 1f)
                if (isQuickAction) {
                    VolnaQuickActionPullShowcase(
                        palette = pullState.quickActionPalette,
                        activeActionId = activeAction,
                        defaultActionId = pullState.sessionBaseActionId,
                        steerNorm = pullState.horizontalSteerNorm,
                        progress = cardProg,
                        sheenPhase = clamped01,
                        armed = armed,
                        fromTop = isFromTop,
                        fallbackAccent = accent,
                        primaryText = primaryText,
                        isDark = isDark,
                        modifier = Modifier.fillMaxWidth(0.95f),
                    )
                } else {
                    VolnaSearchPullCapabilitiesShowcase(
                        progress = cardProg,
                        sheenPhase = clamped01,
                        armed = armed,
                        fromTop = isFromTop,
                        accent = accent,
                        primaryText = primaryText,
                        isDark = isDark,
                        modifier = Modifier.fillMaxWidth(0.94f),
                    )
                }
            }
        }

        @Composable
        fun HintPillBlock() {
            if (clamped01 > 0.20f) {
                val hintAlpha = ((clamped01 - 0.20f) / 0.55f).coerceIn(0f, 1f)
                val hintRes = when {
                    isQuickAction -> R.string.pull_qa_steer_cancel_hint
                    isFromTop -> R.string.search_pull_top_cancel_hint
                    else -> R.string.search_pull_cancel_hint
                }
                Box(
                    modifier = Modifier
                        .graphicsLayer { alpha = hintAlpha }
                        .volnaTintedGlassSurface(
                            shape = RoundedCornerShape(50),
                            cornerRadiusDp = 20.dp,
                            tint = heroAccent,
                            prominent = armed,
                        )
                        .padding(horizontal = 14.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = stringResource(hintRes),
                        color = if (armed) heroAccent else primaryText.copy(alpha = 0.82f),
                        fontSize = 11.2.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        @Composable
        fun PrimaryCapsuleBlock() {
            Box(
                modifier = Modifier
                    .fillMaxWidth(searchBarWidthFraction)
                    .graphicsLayer {
                        scaleX = barScale
                        scaleY = barScale
                        alpha = (0.24f + 0.76f * clamped01).coerceIn(0f, 1f)
                    }
                    .then(
                        if (isSearchTarget) {
                            Modifier.onGloballyPositioned { coords ->
                                VolnaSearchBarMorphBridge.recordPullCapsuleBounds(coords.boundsInRoot())
                            }
                        } else {
                            Modifier
                        },
                    )
                    .heightIn(min = 52.dp)
                    .ephemeralLiveGlass(
                        shape = capsuleShape,
                        accentTint = heroAccent,
                        fillAlpha = if (armed) 0.90f else 0.82f,
                        cornerRadiusDp = cornerDp,
                    ),
            ) {
                Canvas(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(capsuleShape),
                ) {
                    val sheenCenter = size.width * (-0.15f + 1.30f * clamped01)
                    val bandW = size.width * 0.36f
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = if (isDark) 0.16f * clamped01 else 0.36f * clamped01),
                                heroAccent.copy(alpha = 0.18f * clamped01),
                                Color.Transparent,
                            ),
                            start = Offset(sheenCenter - bandW, 0f),
                            end = Offset(sheenCenter + bandW, size.height),
                        ),
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 15.dp, end = 14.dp, top = 11.dp, bottom = 11.dp),
                ) {
                    // Radial Progress Ring + Dynamic Action / Search Vector Icon
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(30.dp),
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val sw = 2.dp.toPx()
                            drawCircle(
                                color = primaryText.copy(alpha = 0.12f),
                                style = Stroke(width = sw),
                            )
                            drawArc(
                                color = heroAccent,
                                startAngle = -90f,
                                sweepAngle = 360f * clamped01,
                                useCenter = false,
                                style = Stroke(width = sw * 1.18f, cap = StrokeCap.Round),
                            )
                            val glyphCol = if (armed) heroAccent else primaryText
                            if (isQuickAction && !isSearchTarget) {
                                when (activeAction) {
                                    "notifications" -> {
                                        val bw = size.minDimension * 0.36f
                                        val cx = center.x
                                        val cy = center.y
                                        drawArc(
                                            color = glyphCol,
                                            startAngle = 180f,
                                            sweepAngle = 180f,
                                            useCenter = false,
                                            topLeft = Offset(cx - bw * 0.5f, cy - bw * 0.52f),
                                            size = Size(bw, bw * 0.95f),
                                            style = Stroke(width = 1.65.dp.toPx(), cap = StrokeCap.Round),
                                        )
                                        drawLine(
                                            color = glyphCol,
                                            start = Offset(cx - bw * 0.62f, cy + bw * 0.30f),
                                            end = Offset(cx + bw * 0.62f, cy + bw * 0.30f),
                                            strokeWidth = 1.65.dp.toPx(),
                                            cap = StrokeCap.Round,
                                        )
                                        drawCircle(color = glyphCol, radius = 1.4.dp.toPx(), center = Offset(cx, cy + bw * 0.52f))
                                    }
                                    "quick_settings" -> {
                                        val cx = center.x
                                        val cy = center.y
                                        val hw = size.minDimension * 0.21f
                                        val dy = size.minDimension * 0.12f
                                        drawLine(glyphCol, Offset(cx - hw, cy - dy), Offset(cx + hw, cy - dy), 1.6.dp.toPx(), StrokeCap.Round)
                                        drawCircle(heroAccent, radius = 2.1.dp.toPx(), center = Offset(cx + hw * 0.38f, cy - dy))
                                        drawLine(glyphCol, Offset(cx - hw, cy + dy), Offset(cx + hw, cy + dy), 1.6.dp.toPx(), StrokeCap.Round)
                                        drawCircle(heroAccent, radius = 2.1.dp.toPx(), center = Offset(cx - hw * 0.38f, cy + dy))
                                    }
                                    "lock" -> {
                                        val cx = center.x
                                        val cy = center.y
                                        val lw = size.minDimension * 0.34f
                                        val lh = size.minDimension * 0.26f
                                        drawRoundRect(
                                            color = glyphCol,
                                            topLeft = Offset(cx - lw * 0.5f, cy - lh * 0.15f),
                                            size = Size(lw, lh),
                                            cornerRadius = CornerRadius(2.dp.toPx()),
                                            style = Stroke(width = 1.6.dp.toPx()),
                                        )
                                        drawArc(
                                            color = glyphCol,
                                            startAngle = 180f,
                                            sweepAngle = 180f,
                                            useCenter = false,
                                            topLeft = Offset(cx - lw * 0.32f, cy - lh * 0.78f),
                                            size = Size(lw * 0.64f, lh * 1.1f),
                                            style = Stroke(width = 1.55.dp.toPx(), cap = StrokeCap.Round),
                                        )
                                    }
                                    else -> {
                                        val r = size.minDimension * 0.19f
                                        val cx = center.x - r * 0.18f
                                        val cy = center.y - r * 0.18f
                                        drawCircle(glyphCol, radius = r, center = Offset(cx, cy), style = Stroke(1.75.dp.toPx()))
                                        drawLine(glyphCol, Offset(cx + r * 0.72f, cy + r * 0.72f), Offset(cx + r * 1.55f, cy + r * 1.55f), 1.85.dp.toPx(), StrokeCap.Round)
                                    }
                                }
                            } else {
                                val r = size.minDimension * 0.19f
                                val cx = center.x - r * 0.18f
                                val cy = center.y - r * 0.18f
                                drawCircle(
                                    color = glyphCol,
                                    radius = r,
                                    center = Offset(cx, cy),
                                    style = Stroke(width = 1.75.dp.toPx()),
                                )
                                drawLine(
                                    color = glyphCol,
                                    start = Offset(cx + r * 0.72f, cy + r * 0.72f),
                                    end = Offset(cx + r * 1.55f, cy + r * 1.55f),
                                    strokeWidth = 1.85.dp.toPx(),
                                    cap = StrokeCap.Round,
                                )
                            }
                        }
                    }

                    val promptLabel = if (isQuickAction) {
                        val actionName = quickActionTitleText(activeAction)
                        stringResource(
                            if (armed) R.string.pull_qa_release_fmt else R.string.pull_qa_keep_pulling_fmt,
                            actionName,
                        )
                    } else {
                        stringResource(
                            if (armed) R.string.search_pull_release_to_open else R.string.search_pull_keep_pulling,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(18.dp)
                                .clip(CircleShape)
                                .background(heroAccent.copy(alpha = (0.35f + 0.65f * clamped01).coerceIn(0f, 1f))),
                        )
                        Text(
                            text = promptLabel,
                            color = if (armed) primaryText else MutedFrostText,
                            fontSize = 13.5.sp,
                            fontWeight = if (armed) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(31.dp)
                            .clip(CircleShape)
                            .background(heroAccent.copy(alpha = if (armed) 0.28f else 0.15f))
                            .border(0.8.dp, heroAccent.copy(alpha = if (armed) 0.65f else 0.28f), CircleShape),
                    ) {
                        Canvas(modifier = Modifier.size(13.5.dp)) {
                            val w = size.width
                            val h = size.height
                            val sw = 1.55.dp.toPx()
                            if (isQuickAction && !isSearchTarget) {
                                if (armed) {
                                    val check = Path().apply {
                                        moveTo(w * 0.20f, h * 0.52f)
                                        lineTo(w * 0.43f, h * 0.76f)
                                        lineTo(w * 0.82f, h * 0.26f)
                                    }
                                    drawPath(check, color = heroAccent, style = Stroke(width = sw * 1.1f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                                } else {
                                    val chev = Path().apply {
                                        moveTo(w * 0.22f, h * 0.36f)
                                        lineTo(w * 0.50f, h * 0.68f)
                                        lineTo(w * 0.78f, h * 0.36f)
                                    }
                                    drawPath(chev, color = heroAccent, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
                                }
                            } else {
                                drawRoundRect(
                                    color = heroAccent,
                                    topLeft = Offset(w * 0.30f, h * 0.08f),
                                    size = Size(w * 0.40f, h * 0.52f),
                                    cornerRadius = CornerRadius(w * 0.2f),
                                )
                                drawArc(
                                    color = heroAccent,
                                    startAngle = 0f,
                                    sweepAngle = 180f,
                                    useCenter = false,
                                    topLeft = Offset(w * 0.16f, h * 0.24f),
                                    size = Size(w * 0.68f, h * 0.50f),
                                    style = Stroke(width = sw, cap = StrokeCap.Round),
                                )
                                drawLine(
                                    color = heroAccent,
                                    start = Offset(w * 0.5f, h * 0.76f),
                                    end = Offset(w * 0.5f, h * 0.94f),
                                    strokeWidth = sw,
                                    cap = StrokeCap.Round,
                                )
                            }
                        }
                    }
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(9.dp),
            modifier = Modifier
                .offset { IntOffset(0, stackOffsetY) }
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
        ) {
            if (isFromTop) {
                // Swipe DOWN -> Top-down order: Capsule at the top, Hint pill below it, Showcase unfurling downward!
                PrimaryCapsuleBlock()
                HintPillBlock()
                ShowcaseBlock()
            } else {
                // Swipe UP -> Bottom-up order: Showcase above, Hint pill, Rising Search Capsule at the bottom!
                ShowcaseBlock()
                HintPillBlock()
                PrimaryCapsuleBlock()
            }
        }
    }
}

/**
 * Spacious 2-Card Horizontal Dual Specular Glass Deck (`VolnaQuickActionPullShowcase`):
 * - Left Card (`←`): **Шторка уведомлений** (Notifications Shade)
 * - Right Card (`→`): **Быстрые настройки** (Quick Settings)
 * - Live 1:1 Interactive Glass Rocker Track (`←  ●━━━━○  →`) so sliding the thumb left or right
 *   while pulling down toggles effortlessly and unmistakably between the two!
 */
@Composable
private fun VolnaQuickActionPullShowcase(
    palette: List<String>,
    activeActionId: String,
    defaultActionId: String,
    steerNorm: Float,
    progress: Float,
    sheenPhase: Float,
    armed: Boolean,
    fromTop: Boolean = true,
    fallbackAccent: Color,
    primaryText: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val outerShape = RoundedCornerShape(24.dp)
    val heroTint = quickActionAccentColor(activeActionId, fallbackAccent)
    val cardScale = 0.92f + 0.08f * progress
    val dirSign = if (fromTop) -1f else 1f
    val cardShiftPx = with(density) { (dirSign * (1f - progress) * 20f).dp.roundToPx() }
    val rowShiftPx = with(density) { (dirSign * (1f - progress) * 7f).dp.roundToPx() }

    val rimBrush = remember(isDark, heroTint, armed) {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (isDark) 0.30f else 0.94f),
                heroTint.copy(alpha = if (armed) 0.62f else 0.36f),
                heroTint.copy(alpha = if (armed) 0.30f else 0.16f),
            ),
        )
    }

    val leftAction = palette.getOrElse(0) { "notifications" }
    val rightAction = palette.getOrElse(1) { "quick_settings" }
    val leftTint = quickActionAccentColor(leftAction, fallbackAccent)
    val rightTint = quickActionAccentColor(rightAction, fallbackAccent)

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .offset { IntOffset(0, cardShiftPx) }
            .graphicsLayer {
                alpha = (progress * 1.08f).coerceIn(0f, 1f)
                scaleX = cardScale
                scaleY = cardScale
            }
            .specularGlass(
                shape = outerShape,
                accentTint = heroTint,
                fillAlpha = if (isDark) 0.85f else 0.91f,
                cornerRadiusDp = 24.dp,
            )
            .border(width = 1.05.dp, brush = rimBrush, shape = outerShape)
            .padding(horizontal = 11.dp, vertical = 10.dp),
    ) {
        // 1. Live 1:1 Interactive Dual Rocker Glass Track (`← Уведомления   ●━━━━○   Быстрые настройки →`)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .clip(RoundedCornerShape(50))
                .background(primaryText.copy(alpha = if (isDark) 0.075f else 0.055f))
                .border(0.75.dp, heroTint.copy(alpha = 0.30f), RoundedCornerShape(50)),
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
                val w = size.width
                val cy = size.height * 0.5f
                val leftX = w * 0.22f
                val rightX = w * 0.78f
                val midX = (leftX + rightX) * 0.5f
                val t01 = ((steerNorm.coerceIn(-1f, 1f) + 1f) * 0.5f).coerceIn(0f, 1f)
                val puckX = leftX + (rightX - leftX) * t01

                // Base track between Left & Right detents
                drawLine(
                    color = primaryText.copy(alpha = 0.16f),
                    start = Offset(leftX, cy),
                    end = Offset(rightX, cy),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                // Active colored glow trail
                val anchorStart = if (activeActionId == rightAction) rightX else leftX
                drawLine(
                    color = heroTint.copy(alpha = 0.72f),
                    start = Offset(midX, cy),
                    end = Offset(puckX, cy),
                    strokeWidth = 2.4.dp.toPx(),
                    cap = StrokeCap.Round,
                )

                // Left & Right Detent Dots
                drawCircle(
                    color = if (activeActionId == leftAction) leftTint else primaryText.copy(alpha = 0.32f),
                    radius = 3.2.dp.toPx(),
                    center = Offset(leftX, cy),
                )
                drawCircle(
                    color = if (activeActionId == rightAction) rightTint else primaryText.copy(alpha = 0.32f),
                    radius = 3.2.dp.toPx(),
                    center = Offset(rightX, cy),
                )

                // Live 1:1 Glowing Glass Thumb Puck!
                drawCircle(
                    color = heroTint.copy(alpha = 0.28f),
                    radius = 8.5.dp.toPx(),
                    center = Offset(puckX, cy),
                )
                drawCircle(
                    color = Color.White,
                    radius = 4.8.dp.toPx(),
                    center = Offset(puckX, cy),
                )
                drawCircle(
                    color = heroTint,
                    radius = 4.8.dp.toPx(),
                    center = Offset(puckX, cy),
                    style = Stroke(width = 1.65.dp.toPx()),
                )
            }
        }

        // 2. Two Spacious Side-by-Side Illustrated Cards: [ ← Шторка уведомлений ]  [ Быстрые настройки → ]
        Row(
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(0, rowShiftPx) },
        ) {
            QuickActionDualCardTile(
                actionId = leftAction,
                isLeft = true,
                isSelected = activeActionId == leftAction,
                armed = armed,
                sheenPhase = sheenPhase,
                fallbackAccent = fallbackAccent,
                primaryText = primaryText,
                isDark = isDark,
                modifier = Modifier.weight(1f),
            )
            QuickActionDualCardTile(
                actionId = rightAction,
                isLeft = false,
                isSelected = activeActionId == rightAction,
                armed = armed,
                sheenPhase = sheenPhase,
                fallbackAccent = fallbackAccent,
                primaryText = primaryText,
                isDark = isDark,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun QuickActionDualCardTile(
    actionId: String,
    isLeft: Boolean,
    isSelected: Boolean,
    armed: Boolean,
    sheenPhase: Float,
    fallbackAccent: Color,
    primaryText: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val tint = quickActionAccentColor(actionId, fallbackAccent)
    val selectedScale by animateFloatAsState(
        targetValue = if (isSelected) 1.028f else 0.968f,
        animationSpec = waveSpring(dampingRatio = 0.76f, stiffness = 520f),
        label = "qaDualTileScale",
    )
    val tileShape = RoundedCornerShape(17.dp)

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .graphicsLayer {
                scaleX = selectedScale
                scaleY = selectedScale
                alpha = if (isSelected) 1f else 0.76f
            }
            .volnaTintedGlassSurface(
                shape = tileShape,
                cornerRadiusDp = 17.dp,
                tint = tint,
                prominent = isSelected,
            )
            .then(
                if (isSelected) {
                    Modifier.border(
                        width = if (armed) 1.55.dp else 1.2.dp,
                        color = tint.copy(alpha = if (armed) 0.95f else 0.72f),
                        shape = tileShape,
                    )
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 9.dp, vertical = 8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(
                    tint.copy(
                        alpha = if (isSelected) (if (isDark) 0.26f else 0.17f) else (if (isDark) 0.11f else 0.075f),
                    ),
                )
                .border(0.8.dp, tint.copy(alpha = if (isSelected) 0.52f else 0.22f), RoundedCornerShape(11.dp)),
        ) {
            if (actionId == "quick_settings") {
                QuickActionTogglesIllustration(tint = tint, isDark = isDark, active = isSelected)
            } else {
                QuickActionShadeIllustration(tint = tint, isDark = isDark, active = isSelected, sheenPhase = sheenPhase)
            }

            // Corner Arrow (`←` / `→`) when inactive, glowing Checkmark (`✓`) when active!
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(if (isLeft) Alignment.TopStart else Alignment.TopEnd)
                    .padding(3.5.dp)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) tint else primaryText.copy(alpha = if (isDark) 0.16f else 0.11f)),
            ) {
                if (isSelected) {
                    Canvas(modifier = Modifier.size(9.dp)) {
                        val p = Path().apply {
                            moveTo(size.width * 0.16f, size.height * 0.54f)
                            lineTo(size.width * 0.42f, size.height * 0.80f)
                            lineTo(size.width * 0.84f, size.height * 0.22f)
                        }
                        drawPath(p, Color.White, style = Stroke(width = 1.45.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                } else {
                    Text(
                        text = if (isLeft) "←" else "→",
                        color = primaryText.copy(alpha = 0.84f),
                        fontSize = 9.5.sp,
                        lineHeight = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(1.5.dp)) {
            Text(
                text = quickActionTitleText(actionId),
                color = if (isSelected && armed) tint else primaryText,
                fontSize = 12.6.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = quickActionSubtitleText(actionId),
                color = MutedFrostText,
                fontSize = 10.6.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun QuickActionShadeIllustration(
    tint: Color,
    isDark: Boolean,
    active: Boolean,
    sheenPhase: Float,
) {
    val fg = if (isDark) Color.White else Color(0xFF0F172A)
    val amber = Color(0xFFF59E0B)
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val drop = if (active) sheenPhase * 1.5.dp.toPx() else 0f

        // Stacked frosted notification cards on left
        val cw = w * 0.50f
        val ch = h * 0.34f
        val cx0 = w * 0.08f
        drawRoundRect(
            color = fg.copy(alpha = if (isDark) 0.11f else 0.08f),
            topLeft = Offset(cx0 + 3.dp.toPx(), h * 0.52f + drop * 0.5f),
            size = Size(cw * 0.92f, ch),
            cornerRadius = CornerRadius(4.dp.toPx()),
        )
        drawRoundRect(
            color = fg.copy(alpha = if (isDark) 0.20f else 0.13f),
            topLeft = Offset(cx0, h * 0.18f + drop),
            size = Size(cw, ch * 1.08f),
            cornerRadius = CornerRadius(4.5.dp.toPx()),
        )
        drawRoundRect(
            color = tint.copy(alpha = 0.62f),
            topLeft = Offset(cx0, h * 0.18f + drop),
            size = Size(cw, ch * 1.08f),
            cornerRadius = CornerRadius(4.5.dp.toPx()),
            style = Stroke(0.9.dp.toPx()),
        )
        drawCircle(tint, radius = 2.4.dp.toPx(), center = Offset(cx0 + 6.dp.toPx(), h * 0.18f + drop + ch * 0.54f))
        drawLine(
            color = fg.copy(alpha = 0.78f),
            start = Offset(cx0 + 11.5.dp.toPx(), h * 0.18f + drop + ch * 0.42f),
            end = Offset(cx0 + cw - 5.dp.toPx(), h * 0.18f + drop + ch * 0.42f),
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = tint.copy(alpha = 0.72f),
            start = Offset(cx0 + 11.5.dp.toPx(), h * 0.18f + drop + ch * 0.72f),
            end = Offset(cx0 + cw * 0.68f, h * 0.18f + drop + ch * 0.72f),
            strokeWidth = 1.25.dp.toPx(),
            cap = StrokeCap.Round,
        )

        // Right ringing Bell Jewel Medallion
        val bx = w * 0.76f
        val by = h * 0.50f
        val br = h * 0.31f
        drawCircle(tint.copy(alpha = 0.24f), radius = br, center = Offset(bx, by))
        drawCircle(tint.copy(alpha = 0.68f), radius = br, center = Offset(bx, by), style = Stroke(0.95.dp.toPx()))
        val bw = br * 0.94f
        drawArc(
            color = if (isDark) Color.White else tint,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(bx - bw * 0.5f, by - bw * 0.52f),
            size = Size(bw, bw * 0.96f),
            style = Stroke(width = 1.45.dp.toPx(), cap = StrokeCap.Round),
        )
        drawLine(
            color = if (isDark) Color.White else tint,
            start = Offset(bx - bw * 0.60f, by + bw * 0.28f),
            end = Offset(bx + bw * 0.60f, by + bw * 0.28f),
            strokeWidth = 1.45.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawCircle(amber, radius = 1.6.dp.toPx(), center = Offset(bx + bw * 0.42f, by - bw * 0.36f))
    }
}

@Composable
private fun QuickActionTogglesIllustration(
    tint: Color,
    isDark: Boolean,
    active: Boolean,
) {
    val fg = if (isDark) Color.White else Color(0xFF0F172A)
    val indigo = Color(0xFF6366F1)
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // Two sleek Specular Control Sliders on left
        val sx1 = w * 0.10f
        val sx2 = w * 0.56f
        val y1 = h * 0.34f
        val y2 = h * 0.68f
        val sw = 2.6.dp.toPx()

        drawLine(fg.copy(alpha = 0.18f), Offset(sx1, y1), Offset(sx2, y1), sw, StrokeCap.Round)
        val k1 = sx1 + (sx2 - sx1) * (if (active) 0.74f else 0.64f)
        drawLine(tint, Offset(sx1, y1), Offset(k1, y1), sw, StrokeCap.Round)
        drawCircle(Color.White, radius = 3.3.dp.toPx(), center = Offset(k1, y1))
        drawCircle(tint, radius = 3.3.dp.toPx(), center = Offset(k1, y1), style = Stroke(1.1.dp.toPx()))

        drawLine(fg.copy(alpha = 0.18f), Offset(sx1, y2), Offset(sx2, y2), sw, StrokeCap.Round)
        val k2 = sx1 + (sx2 - sx1) * (if (active) 0.36f else 0.44f)
        drawLine(indigo, Offset(sx1, y2), Offset(k2, y2), sw, StrokeCap.Round)
        drawCircle(Color.White, radius = 3.3.dp.toPx(), center = Offset(k2, y2))
        drawCircle(indigo, radius = 3.3.dp.toPx(), center = Offset(k2, y2), style = Stroke(1.1.dp.toPx()))

        // Illuminated Wi-Fi / Toggle Pill on right
        val pw = w * 0.25f
        val ph = h * 0.54f
        val px = w * 0.66f
        val py = (h - ph) * 0.5f
        drawRoundRect(
            color = tint.copy(alpha = 0.24f),
            topLeft = Offset(px, py),
            size = Size(pw, ph),
            cornerRadius = CornerRadius(ph * 0.5f),
        )
        drawRoundRect(
            color = tint.copy(alpha = 0.72f),
            topLeft = Offset(px, py),
            size = Size(pw, ph),
            cornerRadius = CornerRadius(ph * 0.5f),
            style = Stroke(1.dp.toPx()),
        )
        drawCircle(
            color = if (isDark) Color.White else tint,
            radius = ph * 0.28f,
            center = Offset(px + pw - ph * 0.48f, h * 0.5f),
        )
    }
}

@Composable
private fun QuickActionLockIllustration(
    tint: Color,
    isDark: Boolean,
    active: Boolean,
) {
    val violet = Color(0xFF8B5CF6)
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cy = h * 0.52f

        // Ambient night halo
        val lcx = w * 0.34f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tint.copy(alpha = if (active) 0.36f else 0.24f), Color.Transparent),
                center = Offset(lcx, cy),
                radius = h * 0.62f,
            ),
            radius = h * 0.62f,
            center = Offset(lcx, cy),
        )

        // Specular Padlock Body & Shackle
        val bw = h * 0.48f
        val bh = h * 0.38f
        drawRoundRect(
            color = tint.copy(alpha = if (isDark) 0.34f else 0.24f),
            topLeft = Offset(lcx - bw * 0.5f, cy - bh * 0.20f),
            size = Size(bw, bh),
            cornerRadius = CornerRadius(3.8.dp.toPx()),
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(lcx - bw * 0.5f, cy - bh * 0.20f),
            size = Size(bw, bh),
            cornerRadius = CornerRadius(3.8.dp.toPx()),
            style = Stroke(1.3.dp.toPx()),
        )
        drawArc(
            color = if (isDark) Color.White else tint,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(lcx - bw * 0.30f, cy - bh * 0.78f),
            size = Size(bw * 0.60f, bh * 1.05f),
            style = Stroke(width = 1.45.dp.toPx(), cap = StrokeCap.Round),
        )
        drawCircle(if (isDark) Color.White else tint, radius = 1.6.dp.toPx(), center = Offset(lcx, cy + bh * 0.28f))

        // Sleeping Phone / Moon Pill on right
        val mcx = w * 0.73f
        val mr = h * 0.26f
        drawCircle(violet.copy(alpha = 0.22f), radius = mr * 1.15f, center = Offset(mcx, h * 0.5f))
        drawArc(
            color = violet,
            startAngle = 45f,
            sweepAngle = 250f,
            useCenter = false,
            topLeft = Offset(mcx - mr * 0.72f, h * 0.5f - mr * 0.72f),
            size = Size(mr * 1.44f, mr * 1.44f),
            style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round),
        )
    }
}

@Composable
private fun QuickActionSettingsIllustration(
    tint: Color,
    isDark: Boolean,
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val r = h * 0.28f
        drawCircle(tint.copy(alpha = 0.24f), radius = r * 1.35f, center = Offset(cx, cy))
        drawCircle(if (isDark) Color.White else tint, radius = r, center = Offset(cx, cy), style = Stroke(1.6.dp.toPx()))
        drawCircle(tint, radius = r * 0.36f, center = Offset(cx, cy))
    }
}

/**
 * Compact Illustrated Specular Glass Bento Showcase highlighting Volna Search's 5 core superpowers:
 * 1. Apps & Shortcuts (with RU <-> EN layout auto-fix)
 * 2. Offline Voice Dictation
 * 3. 1-Tap AI Assistants Prompting
 * 4. Contacts, Calls & Messengers
 * 5. Web Browser Search, Private Mode & Instant Calculator
 */
@Composable
internal fun VolnaSearchPullCapabilitiesShowcase(
    progress: Float,
    sheenPhase: Float,
    armed: Boolean,
    fromTop: Boolean = false,
    accent: Color,
    primaryText: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val outerShape = RoundedCornerShape(24.dp)
    val cardScale = 0.91f + 0.09f * progress
    val dirSign = if (fromTop) -1f else 1f
    val cardShiftPx = with(density) { (dirSign * (1f - progress) * 22f).dp.roundToPx() }
    val row1ShiftPx = with(density) { (dirSign * (1f - progress) * 10f).dp.roundToPx() }
    val row2ShiftPx = with(density) { (dirSign * (1f - progress) * 5f).dp.roundToPx() }

    val rimBrush = remember(isDark, accent, armed) {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (isDark) 0.30f else 0.94f),
                accent.copy(alpha = if (armed) 0.58f else 0.34f),
                accent.copy(alpha = if (armed) 0.28f else 0.14f),
            ),
        )
    }

    val appsTint = Color(0xFF3B82F6)
    val voiceTint = Color(0xFF0EA5E9)
    val aiTint = Color(0xFF8B5CF6)
    val contactsTint = Color(0xFF10B981)
    val webTint = Color(0xFF0284C7)

    Column(
        verticalArrangement = Arrangement.spacedBy(7.dp),
        modifier = modifier
            .offset { IntOffset(0, cardShiftPx) }
            .graphicsLayer {
                alpha = (progress * 1.08f).coerceIn(0f, 1f)
                scaleX = cardScale
                scaleY = cardScale
            }
            .specularGlass(
                shape = outerShape,
                accentTint = accent,
                fillAlpha = if (isDark) 0.84f else 0.90f,
                cornerRadiusDp = 24.dp,
            )
            .border(width = 1.05.dp, brush = rimBrush, shape = outerShape)
            .padding(horizontal = 11.dp, vertical = 10.dp),
    ) {
        // Eyebrow Header with 4-point prismatic vector star
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 3.dp),
        ) {
            Canvas(modifier = Modifier.size(12.dp)) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val rOut = size.minDimension * 0.48f
                val rIn = rOut * 0.28f
                val star = Path().apply {
                    moveTo(cx, cy - rOut)
                    quadraticTo(cx + rIn * 0.35f, cy - rIn * 0.35f, cx + rOut, cy)
                    quadraticTo(cx + rIn * 0.35f, cy + rIn * 0.35f, cx, cy + rOut)
                    quadraticTo(cx - rIn * 0.35f, cy + rIn * 0.35f, cx - rOut, cy)
                    quadraticTo(cx - rIn * 0.35f, cy - rIn * 0.35f, cx, cy - rOut)
                    close()
                }
                drawPath(path = star, color = accent)
            }
            Text(
                text = stringResource(R.string.search_feat_eyebrow),
                color = if (armed) accent else primaryText.copy(alpha = 0.84f),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Row 1: [Приложения] + [Голосовой поиск]
        Row(
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(0, row1ShiftPx) },
        ) {
            SearchFeatureBentoTile(
                title = stringResource(R.string.search_feat_apps_title),
                subtitle = stringResource(R.string.search_feat_apps_sub),
                tint = appsTint,
                primaryText = primaryText,
                armed = armed,
                modifier = Modifier.weight(1f),
            ) {
                SearchFeatureAppsIllustration(tint = appsTint, isDark = isDark, sheenPhase = sheenPhase)
            }

            SearchFeatureBentoTile(
                title = stringResource(R.string.search_feat_voice_title),
                subtitle = stringResource(R.string.search_feat_voice_sub),
                tint = voiceTint,
                primaryText = primaryText,
                armed = armed,
                modifier = Modifier.weight(1f),
            ) {
                SearchFeatureVoiceIllustration(tint = voiceTint, secondaryTint = aiTint, isDark = isDark, sheenPhase = sheenPhase)
            }
        }

        // Row 2: [Вызов ИИ] + [Контакты]
        Row(
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(0, row2ShiftPx) },
        ) {
            SearchFeatureBentoTile(
                title = stringResource(R.string.search_feat_ai_title),
                subtitle = stringResource(R.string.search_feat_ai_sub),
                tint = aiTint,
                primaryText = primaryText,
                armed = armed,
                modifier = Modifier.weight(1f),
            ) {
                SearchFeatureAiIllustration(tint = aiTint, cyanTint = voiceTint, isDark = isDark)
            }

            SearchFeatureBentoTile(
                title = stringResource(R.string.search_feat_contacts_title),
                subtitle = stringResource(R.string.search_feat_contacts_sub),
                tint = contactsTint,
                primaryText = primaryText,
                armed = armed,
                modifier = Modifier.weight(1f),
            ) {
                SearchFeatureContactsIllustration(tint = contactsTint, isDark = isDark)
            }
        }

        // Row 3: Full-Width Panoramic Tile [Поиск в браузере]
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .volnaTintedGlassSurface(
                    shape = RoundedCornerShape(15.dp),
                    cornerRadiusDp = 15.dp,
                    tint = webTint,
                    prominent = armed,
                )
                .padding(horizontal = 9.dp, vertical = 7.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(width = 62.dp, height = 34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(webTint.copy(alpha = if (isDark) 0.16f else 0.11f))
                    .border(0.7.dp, webTint.copy(alpha = 0.28f), RoundedCornerShape(10.dp)),
            ) {
                SearchFeatureBrowserIllustration(tint = webTint, isDark = isDark)
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(1.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = stringResource(R.string.search_feat_web_title),
                    color = primaryText,
                    fontSize = 12.2.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.search_feat_web_sub),
                    color = MutedFrostText,
                    fontSize = 10.6.sp,
                    lineHeight = 12.6.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SearchFeatureBentoTile(
    title: String,
    subtitle: String,
    tint: Color,
    primaryText: Color,
    armed: Boolean,
    modifier: Modifier = Modifier,
    illustration: @Composable () -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    Column(
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
            .volnaTintedGlassSurface(
                shape = RoundedCornerShape(15.dp),
                cornerRadiusDp = 15.dp,
                tint = tint,
                prominent = armed,
            )
            .padding(horizontal = 8.dp, vertical = 7.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(31.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(tint.copy(alpha = if (isDark) 0.15f else 0.10f))
                .border(0.7.dp, tint.copy(alpha = 0.26f), RoundedCornerShape(9.dp)),
        ) {
            illustration()
        }
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                color = primaryText,
                fontSize = 12.2.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                color = MutedFrostText,
                fontSize = 10.4.sp,
                lineHeight = 12.4.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SearchFeatureAppsIllustration(
    tint: Color,
    isDark: Boolean,
    sheenPhase: Float,
) {
    val fg = if (isDark) Color.White else Color(0xFF0F172A)
    val coral = Color(0xFFF97316)
    val mint = Color(0xFF10B981)
    val indigo = Color(0xFF6366F1)

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val tile = h * 0.56f
        val cr = CornerRadius(tile * 0.28f)

        // Subtle spotlight glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tint.copy(alpha = 0.32f), Color.Transparent),
                center = Offset(w * 0.34f, h * 0.5f),
                radius = h * 0.85f,
            ),
            radius = h * 0.85f,
            center = Offset(w * 0.34f, h * 0.5f),
        )

        // 3 layered floating app squircles
        val yBase = (h - tile) * 0.5f
        val x1 = w * 0.10f
        val x2 = x1 + tile * 0.86f
        val x3 = x2 + tile * 0.86f

        // Tile 1 (Indigo with play glyph)
        drawRoundRect(color = indigo.copy(alpha = 0.88f), topLeft = Offset(x1, yBase + 1.dp.toPx()), size = Size(tile, tile), cornerRadius = cr)
        val play = Path().apply {
            moveTo(x1 + tile * 0.38f, yBase + 1.dp.toPx() + tile * 0.30f)
            lineTo(x1 + tile * 0.70f, yBase + 1.dp.toPx() + tile * 0.50f)
            lineTo(x1 + tile * 0.38f, yBase + 1.dp.toPx() + tile * 0.70f)
            close()
        }
        drawPath(play, Color.White)

        // Tile 2 (Hero lifted Sky-Blue tile with grid dots)
        val liftY = yBase - 1.5.dp.toPx() - sheenPhase * 1.2.dp.toPx()
        drawRoundRect(color = tint, topLeft = Offset(x2, liftY), size = Size(tile, tile), cornerRadius = cr)
        for (gx in 0..1) {
            for (gy in 0..1) {
                drawCircle(
                    color = Color.White,
                    radius = tile * 0.085f,
                    center = Offset(x2 + tile * (0.36f + gx * 0.28f), liftY + tile * (0.36f + gy * 0.28f)),
                )
            }
        }

        // Tile 3 (Mint-Emerald squircle with check/bolt)
        drawRoundRect(color = mint.copy(alpha = 0.86f), topLeft = Offset(x3, yBase + 1.dp.toPx()), size = Size(tile, tile), cornerRadius = cr)
        drawCircle(color = Color.White.copy(alpha = 0.92f), radius = tile * 0.18f, center = Offset(x3 + tile * 0.5f, yBase + 1.dp.toPx() + tile * 0.5f))

        // Right-side floating RU<->EN glass keycap + magnifier ring
        val pillW = w * 0.32f
        val pillH = h * 0.54f
        val pillX = w - pillW - w * 0.07f
        val pillY = (h - pillH) * 0.5f
        drawRoundRect(
            color = fg.copy(alpha = if (isDark) 0.14f else 0.10f),
            topLeft = Offset(pillX, pillY),
            size = Size(pillW, pillH),
            cornerRadius = CornerRadius(pillH * 0.45f),
        )
        drawRoundRect(
            color = coral.copy(alpha = 0.65f),
            topLeft = Offset(pillX, pillY),
            size = Size(pillW, pillH),
            cornerRadius = CornerRadius(pillH * 0.45f),
            style = Stroke(width = 1.dp.toPx()),
        )
        // Bidirectional swap arrows inside keycap
        val cy = h * 0.5f
        val ax1 = pillX + pillW * 0.26f
        val ax2 = pillX + pillW * 0.74f
        val sw = 1.3.dp.toPx()
        drawLine(coral, Offset(ax1, cy - 2.dp.toPx()), Offset(ax2, cy - 2.dp.toPx()), sw, StrokeCap.Round)
        drawLine(coral, Offset(ax2 - 2.5.dp.toPx(), cy - 4.2.dp.toPx()), Offset(ax2, cy - 2.dp.toPx()), sw, StrokeCap.Round)
        drawLine(tint, Offset(ax2, cy + 2.2.dp.toPx()), Offset(ax1, cy + 2.2.dp.toPx()), sw, StrokeCap.Round)
        drawLine(tint, Offset(ax1 + 2.5.dp.toPx(), cy + 4.4.dp.toPx()), Offset(ax1, cy + 2.2.dp.toPx()), sw, StrokeCap.Round)
    }
}

@Composable
private fun SearchFeatureVoiceIllustration(
    tint: Color,
    secondaryTint: Color,
    isDark: Boolean,
    sheenPhase: Float,
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cy = h * 0.5f

        // Left Microphone Jewel Medallion
        val micCx = w * 0.20f
        val micR = h * 0.34f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tint.copy(alpha = 0.34f), tint.copy(alpha = 0.12f)),
                center = Offset(micCx, cy),
                radius = micR * 1.35f,
            ),
            radius = micR,
            center = Offset(micCx, cy),
        )
        drawCircle(
            color = tint.copy(alpha = 0.65f),
            radius = micR,
            center = Offset(micCx, cy),
            style = Stroke(width = 1.dp.toPx()),
        )
        val mw = micR * 0.52f
        val mh = micR * 0.74f
        drawRoundRect(
            color = if (isDark) Color.White else tint,
            topLeft = Offset(micCx - mw * 0.5f, cy - mh * 0.62f),
            size = Size(mw, mh),
            cornerRadius = CornerRadius(mw * 0.5f),
        )
        drawArc(
            color = if (isDark) Color.White else tint,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(micCx - mw * 0.85f, cy - mh * 0.36f),
            size = Size(mw * 1.7f, mh * 0.86f),
            style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round),
        )

        // Right 9 Harmonic Acoustic Soundwave Bars
        val amplitudes = floatArrayOf(0.24f, 0.46f, 0.76f, 0.54f, 0.86f, 0.62f, 0.40f, 0.68f, 0.30f)
        val startX = w * 0.39f
        val endX = w * 0.91f
        val step = (endX - startX) / (amplitudes.size - 1).coerceAtLeast(1)
        val barW = 2.3.dp.toPx()
        val waveBrush = Brush.horizontalGradient(
            colors = listOf(tint, secondaryTint),
            startX = startX,
            endX = endX,
        )
        amplitudes.forEachIndexed { i, amp ->
            val animBoost = 0.88f + 0.12f * sin((sheenPhase * PI * 2.0 + i * 0.7)).toFloat()
            val barH = (h * amp * animBoost).coerceIn(4.dp.toPx(), h * 0.80f)
            val bx = startX + i * step
            drawRoundRect(
                brush = waveBrush,
                topLeft = Offset(bx - barW * 0.5f, cy - barH * 0.5f),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barW * 0.5f),
            )
        }
    }
}

@Composable
private fun SearchFeatureAiIllustration(
    tint: Color,
    cyanTint: Color,
    isDark: Boolean,
) {
    val rose = Color(0xFFEC4899)
    val fg = if (isDark) Color.White else Color(0xFF1E1B4B)

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cy = h * 0.5f

        // Left miniature frosted prompt card with 2 lines
        val cardW = w * 0.36f
        val cardH = h * 0.56f
        val cardX = w * 0.09f
        val cardY = (h - cardH) * 0.5f
        drawRoundRect(
            color = fg.copy(alpha = if (isDark) 0.13f else 0.08f),
            topLeft = Offset(cardX, cardY),
            size = Size(cardW, cardH),
            cornerRadius = CornerRadius(5.dp.toPx()),
        )
        drawRoundRect(
            color = tint.copy(alpha = 0.45f),
            topLeft = Offset(cardX, cardY),
            size = Size(cardW, cardH),
            cornerRadius = CornerRadius(5.dp.toPx()),
            style = Stroke(width = 0.9.dp.toPx()),
        )
        drawLine(
            color = tint.copy(alpha = 0.85f),
            start = Offset(cardX + cardW * 0.18f, cardY + cardH * 0.38f),
            end = Offset(cardX + cardW * 0.82f, cardY + cardH * 0.38f),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = fg.copy(alpha = 0.42f),
            start = Offset(cardX + cardW * 0.18f, cardY + cardH * 0.66f),
            end = Offset(cardX + cardW * 0.60f, cardY + cardH * 0.66f),
            strokeWidth = 1.4.dp.toPx(),
            cap = StrokeCap.Round,
        )

        // Neural orbit halo on right
        val starCx = w * 0.72f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tint.copy(alpha = 0.34f), Color.Transparent),
                center = Offset(starCx, cy),
                radius = h * 0.60f,
            ),
            radius = h * 0.60f,
            center = Offset(starCx, cy),
        )
        drawCircle(
            color = tint.copy(alpha = 0.28f),
            radius = h * 0.36f,
            center = Offset(starCx, cy),
            style = Stroke(width = 0.8.dp.toPx()),
        )

        fun drawFourPointStar(cx: Float, sy: Float, r: Float, col: Color) {
            val rIn = r * 0.27f
            val p = Path().apply {
                moveTo(cx, sy - r)
                quadraticTo(cx + rIn * 0.35f, sy - rIn * 0.35f, cx + r, sy)
                quadraticTo(cx + rIn * 0.35f, sy + rIn * 0.35f, cx, sy + r)
                quadraticTo(cx - rIn * 0.35f, sy + rIn * 0.35f, cx - r, sy)
                quadraticTo(cx - rIn * 0.35f, sy - rIn * 0.35f, cx, sy - r)
                close()
            }
            drawPath(p, col)
        }

        drawFourPointStar(starCx, cy, h * 0.33f, tint)
        drawFourPointStar(starCx + h * 0.36f, cy - h * 0.20f, h * 0.17f, cyanTint)
        drawFourPointStar(starCx - h * 0.32f, cy + h * 0.20f, h * 0.14f, rose)
    }
}

@Composable
private fun SearchFeatureContactsIllustration(
    tint: Color,
    isDark: Boolean,
) {
    val teal = Color(0xFF0EA5E9)
    val fg = if (isDark) Color.White else Color(0xFF064E3B)

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cy = h * 0.5f

        // Secondary overlapping contact circle
        val r2 = h * 0.27f
        val c2x = w * 0.36f
        drawCircle(color = teal.copy(alpha = 0.22f), radius = r2, center = Offset(c2x, cy))
        drawCircle(color = teal.copy(alpha = 0.55f), radius = r2, center = Offset(c2x, cy), style = Stroke(0.9.dp.toPx()))
        drawCircle(color = teal, radius = r2 * 0.30f, center = Offset(c2x, cy - r2 * 0.18f))

        // Primary contact avatar medallion with crisp head & shoulders silhouette
        val r1 = h * 0.34f
        val c1x = w * 0.22f
        drawCircle(color = tint.copy(alpha = if (isDark) 0.34f else 0.24f), radius = r1, center = Offset(c1x, cy))
        drawCircle(color = tint.copy(alpha = 0.78f), radius = r1, center = Offset(c1x, cy), style = Stroke(1.1.dp.toPx()))
        drawCircle(color = if (isDark) Color.White else tint, radius = r1 * 0.30f, center = Offset(c1x, cy - r1 * 0.20f))
        drawArc(
            color = if (isDark) Color.White else tint,
            startAngle = 195f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(c1x - r1 * 0.54f, cy + r1 * 0.12f),
            size = Size(r1 * 1.08f, r1 * 0.80f),
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round),
        )

        // Right floating Chat Bubble + Call Pill
        val bubW = w * 0.33f
        val bubH = h * 0.52f
        val bubX = w * 0.56f
        val bubY = (h - bubH) * 0.5f
        drawRoundRect(
            color = fg.copy(alpha = if (isDark) 0.14f else 0.09f),
            topLeft = Offset(bubX, bubY),
            size = Size(bubW, bubH),
            cornerRadius = CornerRadius(bubH * 0.46f),
        )
        drawRoundRect(
            color = tint.copy(alpha = 0.60f),
            topLeft = Offset(bubX, bubY),
            size = Size(bubW, bubH),
            cornerRadius = CornerRadius(bubH * 0.46f),
            style = Stroke(width = 0.95.dp.toPx()),
        )
        // Three chat/call dots inside bubble
        for (i in -1..1) {
            drawCircle(
                color = if (i == 0) teal else tint,
                radius = 1.7.dp.toPx(),
                center = Offset(bubX + bubW * 0.5f + i * 5.2.dp.toPx(), cy),
            )
        }
    }
}

@Composable
private fun SearchFeatureBrowserIllustration(
    tint: Color,
    isDark: Boolean,
) {
    val amber = Color(0xFFF59E0B)
    val fg = if (isDark) Color.White else Color(0xFF0C4A6E)

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // Miniature Browser Window Frame on left
        val bw = w * 0.62f
        val bh = h * 0.68f
        val bx = w * 0.08f
        val by = h * 0.14f
        drawRoundRect(
            color = fg.copy(alpha = if (isDark) 0.14f else 0.09f),
            topLeft = Offset(bx, by),
            size = Size(bw, bh),
            cornerRadius = CornerRadius(4.5.dp.toPx()),
        )
        drawRoundRect(
            color = tint.copy(alpha = 0.55f),
            topLeft = Offset(bx, by),
            size = Size(bw, bh),
            cornerRadius = CornerRadius(4.5.dp.toPx()),
            style = Stroke(width = 0.95.dp.toPx()),
        )
        // Browser top dots + URL bar
        drawCircle(amber, radius = 1.3.dp.toPx(), center = Offset(bx + 4.dp.toPx(), by + 4.2.dp.toPx()))
        drawCircle(tint, radius = 1.3.dp.toPx(), center = Offset(bx + 8.dp.toPx(), by + 4.2.dp.toPx()))
        drawLine(
            color = tint.copy(alpha = 0.72f),
            start = Offset(bx + 4.dp.toPx(), by + bh * 0.56f),
            end = Offset(bx + bw * 0.72f, by + bh * 0.56f),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round,
        )

        // Overlapping Wireframe Meridian Globe on right
        val gr = h * 0.32f
        val gcx = w * 0.76f
        val gcy = h * 0.56f
        drawCircle(
            color = if (isDark) Color(0xFF0B1324) else Color(0xFFF8FAFC),
            radius = gr,
            center = Offset(gcx, gcy),
        )
        drawCircle(
            color = tint,
            radius = gr,
            center = Offset(gcx, gcy),
            style = Stroke(width = 1.15.dp.toPx()),
        )
        drawOval(
            color = tint.copy(alpha = 0.75f),
            topLeft = Offset(gcx - gr * 0.48f, gcy - gr),
            size = Size(gr * 0.96f, gr * 2f),
            style = Stroke(width = 0.85.dp.toPx()),
        )
        drawLine(
            color = tint.copy(alpha = 0.75f),
            start = Offset(gcx - gr, gcy),
            end = Offset(gcx + gr, gcy),
            strokeWidth = 0.85.dp.toPx(),
        )
    }
}
