package studio.alot.volna.launcher.home.wave

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import studio.alot.volna.launcher.R
import studio.alot.volna.launcher.core.AppEntry
import studio.alot.volna.launcher.core.AudioReflexController
import studio.alot.volna.launcher.core.AudioReflexState
import studio.alot.volna.launcher.core.ClipboardAnalyzer
import studio.alot.volna.launcher.core.ExternalRouters
import studio.alot.volna.launcher.core.GigaModelState
import studio.alot.volna.launcher.core.GigaTranscribeManager
import studio.alot.volna.launcher.core.HapticsEngine
import studio.alot.volna.launcher.core.InlineFolderState
import studio.alot.volna.launcher.core.LauncherConfig
import studio.alot.volna.launcher.core.LauncherNotificationHub
import studio.alot.volna.launcher.core.LocalNotificationDots
import studio.alot.volna.launcher.core.LocalVolnaPosture
import studio.alot.volna.launcher.core.VolnaPostureKind
import studio.alot.volna.launcher.core.PopupWidgetBinding
import studio.alot.volna.launcher.core.RestrictedAccessTarget
import studio.alot.volna.launcher.core.SystemGestureExecutor
import studio.alot.volna.launcher.core.WaveLauncherState
import studio.alot.volna.launcher.core.WaveStateRepository
import studio.alot.volna.launcher.home.DefaultPrompt
import studio.alot.volna.launcher.home.VolnaSystemWallpaperRestoreBanner
import studio.alot.volna.launcher.home.LocalHomeGestures
import studio.alot.volna.launcher.home.glass.CloseGlyph
import studio.alot.volna.launcher.theme.MutedFrostText
import studio.alot.volna.launcher.theme.VolnaNavBarFrostCanopy
import studio.alot.volna.launcher.theme.VolnaStatusBarFrostCanopy
import studio.alot.volna.launcher.theme.adaptivePrimaryTextColor
import studio.alot.volna.launcher.theme.bottomSafeBlurStrength
import studio.alot.volna.launcher.theme.specularGlass
import studio.alot.volna.launcher.theme.topSafeBlurStrength
import studio.alot.volna.launcher.theme.volnaProgressiveSafeAreaBlur
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDateTime
import kotlin.math.abs

/**
 * Unified Double-Tap background resolver honoring both `WaveLauncherState.gestures.doubleTap`
 * and `LauncherConfig.gestures.doubleTap` (`PhoneSettings` / `launcher.json`) across all 3 modes.
 */
fun resolveEffectiveDoubleTapAction(waveDoubleTap: String, configDoubleTap: String): String =
    waveDoubleTap.takeIf { it.isNotBlank() && it != "none" }
        ?: configDoubleTap.takeIf { it.isNotBlank() && it != "none" }
        ?: "none"

val COMMON_MESSENGER_AND_DAILY_FAVORITES = listOf(
    "org.telegram.messenger",
    "org.telegram.messenger.web",
    "org.thunderdog.challegram",
    "tw.nekomimi.nekogram",
    "ru.oneme.app",
    "com.whatsapp",
    "org.mozilla.firefox",
    "org.mozilla.fenix",
    "com.google.android.apps.bard",
    "com.deepseek.chat",
    "com.android.settings",
)

/**
 * Single authoritative Favorites resolver across Wave Home, Compact Home, Context Sheet, and Settings:
 * - Honors an active Focus Profile's non-empty `favoritesOverride` first.
 * - Once `waveState.favorites` is populated or `waveState.favoritesCustomized == true`, uses ONLY `waveState.favorites`
 *   (never re-merging `config.home.favorites` or `COMMON_MESSENGER_AND_DAILY_FAVORITES` over apps the user removed!).
 * - Falls back to `(configFavorites + COMMON_MESSENGER_AND_DAILY_FAVORITES)` ONLY on an uninitialized first boot.
 */
fun resolveEffectiveWaveFavoritePackages(
    waveState: WaveLauncherState,
    configFavorites: List<String>,
    activeProfileFavoritesOverride: List<String>? = null,
): List<String> {
    val profileFavs = activeProfileFavoritesOverride?.takeIf { it.isNotEmpty() }
    if (profileFavs != null) {
        return profileFavs.distinct()
    }
    if (waveState.favoritesCustomized || waveState.favorites.isNotEmpty()) {
        return waveState.favorites.distinct()
    }
    return (configFavorites + COMMON_MESSENGER_AND_DAILY_FAVORITES).distinct()
}

/**
 * Quiet, tactile Specular-Glass Horizon Floor Handle rendered inside the generous bottom scroll cushion
 * below notifications/favorites so users can comfortably work with bottom notifications without cramped edges,
 * while seeing and feeling the magnetic latch before Pull-to-Search engages.
 */
@Composable
private fun WaveBottomSearchDetentFooter(
    pullState: VolnaSearchPullState,
    accent: Color,
    primaryText: Color,
    bottomSpacerDp: androidx.compose.ui.unit.Dp,
    onOpenSearch: () -> Unit,
) {
    val tension = maxOf(
        pullState.bottomClutchTensionFraction,
        if (!pullState.isPullFromTop) pullState.progress.coerceIn(0f, 1f) else 0f,
    ).coerceIn(0f, 1f)
    val barWidth by animateDpAsState(
        targetValue = (34f + 22f * tension).dp,
        animationSpec = waveSpring(dampingRatio = 0.86f, stiffness = 520f),
        label = "waveSearchDetentBarW",
    )
    val barColor = androidx.compose.ui.graphics.lerp(
        primaryText.copy(alpha = 0.13f),
        accent.copy(alpha = 0.62f),
        tension,
    )
    val trailingPad = (bottomSpacerDp - 28.dp).coerceAtLeast(18.dp)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp, bottom = trailingPad),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable { onOpenSearch() }
                .padding(horizontal = 24.dp, vertical = 10.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(barWidth)
                    .height(3.5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(barColor),
            )
        }
    }
}

@Composable
fun WaveHome(
    config: LauncherConfig,
    configProblems: List<String>,
    allApps: List<AppEntry>,
    visibleApps: List<AppEntry>,
    waveState: WaveLauncherState,
    activeProfileName: String?,
    activeProfileFavoritesOverride: List<String>?,
    activeMindfulPkgs: Set<String>,
    hiddenPackages: Set<String>,
    editingDeck: Boolean,
    onEditingDeckChange: (Boolean) -> Unit,
    autoPickSlotId: String?,
    onConsumeAutoPickSlot: () -> Unit,
    onAddNewWidget: () -> Unit,
    anyModalOpen: Boolean,
    searchOpen: Boolean,
    onOpenSearch: (String) -> Unit,
    onOpenSettings: (Int) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    onOpenPopupWidget: (String, PopupWidgetBinding) -> Unit,
    homePresses: Int,
    isDefaultLauncher: Boolean,
    audioReflexFlow: StateFlow<AudioReflexState?>,
    onDismissAudioReflex: () -> Unit,
    now: LocalDateTime,
    sharedPullState: VolnaSearchPullState? = null,
    showWallpaperRestoreBanner: Boolean = false,
    onRestoreSystemWallpaper: () -> Unit = {},
    onDismissWallpaperRestoreBanner: () -> Unit = {},
    onManageFavorites: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val accent = MaterialTheme.colorScheme.primary
    val primaryText = adaptivePrimaryTextColor()

    val gigaModelState by GigaTranscribeManager.modelState.collectAsState()
    val rawNotificationsByPkg by LauncherNotificationHub.byPackage.collectAsState()
    val spamPartition = studio.alot.volna.launcher.core.rememberVolnaPartitionedNotifications(
        rawByPkg = rawNotificationsByPkg,
        waveState = waveState,
    )
    val notificationsByPkg = spamPartition.visibleByPkg
    val notifConnected by LauncherNotificationHub.connected.collectAsState()
    val notifAllowed = remember(notifConnected, now) {
        notifConnected || LauncherNotificationHub.isListenerAllowed(context)
    }
    val nowPlaying by LauncherNotificationHub.nowPlaying.collectAsState()
    val clipboardInsight by ClipboardAnalyzer.activeInsight.collectAsState()
    val audioReflex by audioReflexFlow.collectAsState()
    val legacyDots = LocalNotificationDots.current

    var alphabetPopupOpen by remember { mutableStateOf(false) }
    var quickMenuOpen by remember { mutableStateOf(false) }

    LaunchedEffect(homePresses) {
        if (homePresses > 0) {
            quickMenuOpen = false
        }
    }

    BackHandler(enabled = quickMenuOpen || editingDeck) {
        when {
            quickMenuOpen -> quickMenuOpen = false
            editingDeck -> onEditingDeckChange(false)
        }
    }

    val effectiveFavoritePkgs = remember(
        config.home.favorites,
        waveState.favorites,
        waveState.favoritesCustomized,
        activeProfileFavoritesOverride,
    ) {
        resolveEffectiveWaveFavoritePackages(
            waveState = waveState,
            configFavorites = config.home.favorites,
            activeProfileFavoritesOverride = activeProfileFavoritesOverride,
        )
    }

    val favoriteApps = remember(
        effectiveFavoritePkgs,
        visibleApps,
        allApps,
        hiddenPackages,
        waveState.favoritesCustomized,
        activeProfileFavoritesOverride,
    ) {
        val resolved = effectiveFavoritePkgs.mapNotNull { pkg ->
            visibleApps.firstOrNull { it.packageName == pkg }
                ?: allApps.firstOrNull { it.packageName == pkg }?.takeIf { pkg !in hiddenPackages }
        }
        if (resolved.isEmpty() && !waveState.favoritesCustomized && activeProfileFavoritesOverride.isNullOrEmpty()) {
            visibleApps.take(6)
        } else {
            resolved
        }
    }

    val mergedInlineFolders = remember(config.home.folders, waveState.inlineFolders) {
        val configMapped = config.home.folders.map { cf ->
            InlineFolderState(id = "cfg_${cf.name}", name = cf.name, apps = cf.apps)
        }
        val names = waveState.inlineFolders.map { it.name.lowercase() }.toSet()
        waveState.inlineFolders + configMapped.filter { it.name.lowercase() !in names }
    }

    val favoriteAndFolderPkgSet = remember(favoriteApps, mergedInlineFolders) {
        favoriteApps.map { it.packageName }.toSet() + mergedInlineFolders.flatMap { it.apps }.toSet()
    }

    val nonFavoriteNotifyingApps = remember(
        visibleApps,
        notificationsByPkg,
        favoriteAndFolderPkgSet,
        waveState.mutedBottomNotificationPackages,
        waveState.mutedNotificationChannels,
    ) {
        notificationsByPkg.entries
            .filter { (pkg, list) ->
                pkg !in favoriteAndFolderPkgSet &&
                    pkg !in waveState.mutedBottomNotificationPackages &&
                    list.any { item ->
                        !studio.alot.volna.launcher.core.NotificationOverloadAnalyzer.isChannelMuted(
                            packageName = pkg,
                            channelId = item.channelId,
                            mutedPackages = waveState.mutedBottomNotificationPackages,
                            mutedChannels = waveState.mutedNotificationChannels,
                        )
                    }
            }
            .mapNotNull { (pkg, _) -> visibleApps.firstOrNull { it.packageName == pkg } }
    }

    val recentResolvedApps = remember(waveState.recentApps, visibleApps, favoriteAndFolderPkgSet) {
        waveState.recentApps
            .filter { it !in favoriteAndFolderPkgSet }
            .mapNotNull { pkg -> visibleApps.firstOrNull { it.packageName == pkg } }
            .take(5)
    }

    val topAudioApps = remember(visibleApps, waveState.recentApps) {
        AudioReflexController.topInstalledAudioApps(visibleApps, waveState.recentApps)
    }

    val alphabetBuckets = remember(visibleApps, waveState.customNames) {
        buildAlphabetBuckets(visibleApps, waveState.customNames)
    }

    val legacyGestures = LocalHomeGestures.current
    val activeDoubleTap = remember(waveState.gestures.doubleTap, config.gestures.doubleTap) {
        resolveEffectiveDoubleTapAction(waveState.gestures.doubleTap, config.gestures.doubleTap)
    }

    fun executeHomeGesture(action: String) {
        when {
            action == "notifications" -> SystemGestureExecutor.expandNotificationShade(context)
            action == "quick_settings" -> SystemGestureExecutor.expandQuickSettings(context)
            action == "lock" -> SystemGestureExecutor.lockScreen(context)
            action == "search" || action == "drawer" -> {
                HapticsEngine.stage1Snap(context)
                onOpenSearch("")
            }
            action == "customize" -> {
                HapticsEngine.stage1Snap(context)
                onOpenSettings(0)
            }
            action != "none" && legacyGestures.has("doubleTap") -> {
                HapticsEngine.stage1Snap(context)
                legacyGestures.perform("doubleTap")
            }
        }
    }

    // Strict guard: gestures ONLY run when NO popup, alphabet card, quick menu, widget editor, context menu, or search is open!
    val favoritesSwipesEnabled = !anyModalOpen &&
        !alphabetPopupOpen &&
        !quickMenuOpen &&
        !editingDeck

    val posture = LocalVolnaPosture.current
    val scrollState = rememberScrollState()
    val leftWingScroll = rememberScrollState()
    val rightWingScroll = rememberScrollState()
    val searchPull = sharedPullState ?: rememberVolnaSearchPullState()
    val effectiveSwipeDown = remember(waveState.gestures.swipeDown, config.gestures.swipeDown) {
        waveState.gestures.swipeDown.takeIf { it.isNotBlank() && it != "none" }
            ?: config.gestures.swipeDown.takeIf { it.isNotBlank() && it != "none" }
            ?: "none"
    }
    val effectiveSwipeUp = remember(waveState.gestures.swipeUp, config.home.swipeUpOpensDrawer) {
        when {
            waveState.gestures.swipeUp.isNotBlank() && waveState.gestures.swipeUp != "none" -> waveState.gestures.swipeUp
            config.home.swipeUpOpensDrawer -> "search"
            else -> "none"
        }
    }
    val pullDownIsSearch = effectiveSwipeDown == "search" || effectiveSwipeDown == "drawer"
    val pullUpIsSearch = effectiveSwipeUp == "search" || effectiveSwipeUp == "drawer"

    @Composable
    fun ContextBannersAndPills() {
        if (!notifAllowed && !waveState.dismissedNotifBanner) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .specularGlass(RoundedCornerShape(16.dp), accentTint = accent, fillAlpha = 0.62f, cornerRadiusDp = 16.dp)
                    .clickable {
                        HapticsEngine.stage1Snap(context)
                        LauncherNotificationHub.ensureComponentEnabled(context)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            SystemGestureExecutor.showRestrictedSettingsGuide(RestrictedAccessTarget.NOTIFICATIONS)
                        } else {
                            runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 9.dp)
                    .testTag("allow-notification-dots"),
            ) {
                Text(
                    text = stringResource(R.string.enable_inline_notifs_banner),
                    color = accent,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .clickable {
                            WaveStateRepository.update(context) { it.copy(dismissedNotifBanner = true) }
                        },
                ) {
                    CloseGlyph(size = 9.dp, color = MutedFrostText)
                }
            }
        }

        if ((gigaModelState !is GigaModelState.Ready && !waveState.dismissedGigaBanner) ||
            gigaModelState is GigaModelState.Downloading
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .specularGlass(RoundedCornerShape(16.dp), accentTint = accent, fillAlpha = 0.64f, cornerRadiusDp = 16.dp)
                    .padding(horizontal = 12.dp, vertical = 9.dp)
                    .testTag("giga-home-banner"),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MicVectorGlyph(size = 15.dp, color = accent)
                    Text(
                        text = stringResource(R.string.giga_home_banner_title),
                        color = primaryText,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    if (gigaModelState !is GigaModelState.Downloading) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .clickable {
                                    WaveStateRepository.update(context) { it.copy(dismissedGigaBanner = true) }
                                },
                        ) {
                            CloseGlyph(size = 8.5.dp, color = MutedFrostText)
                        }
                    }
                }

                when (val st = gigaModelState) {
                    is GigaModelState.Downloading -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(R.string.giga_downloading_fmt, st.progressPercent, st.downloadedMb, st.totalMb),
                                color = MutedFrostText,
                                fontSize = 11.5.sp,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = stringResource(R.string.giga_cancel_download_btn),
                                color = Color(0xFFFF8A80),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable {
                                    HapticsEngine.stage1Snap(context)
                                    GigaTranscribeManager.cancelDownload(context)
                                },
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (st.progressPercent / 100f).coerceIn(0.02f, 1f) },
                            color = accent,
                            trackColor = Color.White.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                        )
                    }

                    else -> {
                        Text(
                            text = (st as? GigaModelState.Error)?.message
                                ?: stringResource(R.string.giga_home_banner_sub),
                            color = if (st is GigaModelState.Error) Color(0xFFFF8A80) else MutedFrostText,
                            fontSize = 11.5.sp,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(accent.copy(alpha = 0.20f))
                                    .clickable {
                                        HapticsEngine.stage1Snap(context)
                                        GigaTranscribeManager.startDownload(context, waveState.gigaModelUrl)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                                    .testTag("giga-home-download-btn"),
                            ) {
                                DownloadArrowVectorGlyph(size = 12.dp, color = accent)
                                Text(
                                    text = stringResource(R.string.giga_download_btn),
                                    color = accent,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Text(
                                text = stringResource(R.string.giga_open_link_btn),
                                color = primaryText,
                                fontSize = 11.5.sp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .clickable {
                                        ExternalRouters.openUrlAnonymously(context, waveState.gigaModelUrl)
                                    }
                                    .padding(horizontal = 9.dp, vertical = 5.dp),
                            )
                            Text(
                                text = stringResource(R.string.customize),
                                color = MutedFrostText,
                                fontSize = 11.5.sp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        HapticsEngine.stage1Snap(context)
                                        onOpenSettings(2)
                                    }
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }
        }

        WaveLiveActivitiesHub(waveState = waveState, nowPlaying = nowPlaying, accent = accent, allApps = visibleApps)
        WaveAudioReflexPill(
            reflex = audioReflex,
            audioApps = topAudioApps,
            accent = accent,
            onDismiss = onDismissAudioReflex,
        )
        WaveClipboardPill(insight = clipboardInsight, accent = accent, onOpenClipboardSettings = { onOpenSettings(2) })
        WaveStickyPinsStrip(pins = waveState.stickyPins, accent = accent)
    }

    @Composable
    fun TopDeckBlock() {
        WaveTopWidgetDeck(
            config = config,
            waveState = waveState,
            activeProfileName = activeProfileName,
            editingDeck = editingDeck,
            onEditingDeckChange = onEditingDeckChange,
            autoPickSlotId = autoPickSlotId,
            onConsumeAutoPickSlot = onConsumeAutoPickSlot,
            onAddNewWidget = onAddNewWidget,
            onOpenSearch = { onOpenSearch("") },
            onOpenSettings = { onOpenSettings(0) },
                        onOpenFocusSettings = { onOpenSettings(4) },
            onDoubleTapEmpty = if (favoritesSwipesEnabled && activeDoubleTap != "none") {
                { executeHomeGesture(activeDoubleTap) }
            } else {
                null
            },
        )
    }

    val density = LocalDensity.current
    val statusBarTopDp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottomDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val topBlurZoneDp = (if (statusBarTopDp > 4.dp) statusBarTopDp else 28.dp) + 26.dp
    val topRampPx = with(density) { 40.dp.toPx() }
    val bottomRampPx = with(density) { 36.dp.toPx() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .volnaInteractiveSearchPull(
                pullState = searchPull,
                enabled = favoritesSwipesEnabled,
                downActionId = when {
                    effectiveSwipeDown != "none" -> effectiveSwipeDown
                    legacyGestures.has("swipeDown") -> "notifications"
                    else -> "none"
                },
                upActionId = effectiveSwipeUp,
                onTriggerAction = { triggeredAction ->
                    if (effectiveSwipeDown == "none" && triggeredAction == "notifications" && legacyGestures.has("swipeDown")) {
                        legacyGestures.perform("swipeDown")
                    } else {
                        executeHomeGesture(triggeredAction)
                    }
                },
            )
            .then(if (searchOpen) Modifier.clearAndSetSemantics {} else Modifier)
            .pointerInput(favoritesSwipesEnabled, activeDoubleTap) {
                if (!favoritesSwipesEnabled) return@pointerInput
                detectTapGestures(
                    onDoubleTap = if (activeDoubleTap != "none") {
                        { executeHomeGesture(activeDoubleTap) }
                    } else {
                        null
                    },
                    onLongPress = {
                        if (!VolnaPullGestureGuard.isSuppressed()) {
                            HapticsEngine.stage1Snap(context)
                            quickMenuOpen = true
                        }
                    },
                )
            }
            .testTag("launcher-home"),
    ) {
        val sidePadStart = if (waveState.ergonomics.leftHanded) 46.dp else 18.dp
        val sidePadEnd = if (waveState.ergonomics.leftHanded) 18.dp else 46.dp
        val useDualWing = posture.isDualWingCandidate && waveState.foldable.largeScreenLayout == "auto"
        val showTabletDock = posture.isLargeScreen &&
            waveState.foldable.showTabletTaskbarDock &&
            posture.heightDp >= 520 &&
            posture.kind != VolnaPostureKind.TABLETOP_FLEX
        val hasPinnedBottomBar = showTabletDock ||
            recentResolvedApps.isNotEmpty() ||
            waveState.ergonomics.showBottomSearchBar
        val hasTopSystemPrompt = configProblems.isNotEmpty() ||
            (!isDefaultLauncher && config.home.showDefaultPrompt) ||
            showWallpaperRestoreBanner
        val hasActiveHomeNotifications = waveState.showHomeNotificationsPanel && (
            nonFavoriteNotifyingApps.isNotEmpty() ||
                favoriteApps.any { notificationsByPkg[it.packageName]?.isNotEmpty() == true }
            )
        val baseBottomCushionDp = if (hasActiveHomeNotifications) 88.dp else 52.dp
        val scrollBottomBlurZoneDp = if (hasPinnedBottomBar) 20.dp else (navBarBottomDp + 22.dp)
        val scrollTrailingSpacerDp = if (hasPinnedBottomBar) baseBottomCushionDp else (navBarBottomDp + baseBottomCushionDp + 8.dp)
        val showDetentFooterCue = pullUpIsSearch && !waveState.ergonomics.showBottomSearchBar

        val alphabetBgBlur by animateDpAsState(
            targetValue = if (alphabetPopupOpen) 20.dp else 0.dp,
            animationSpec = waveSpring(dampingRatio = 1.0f, stiffness = 500f),
            label = "waveAlphabetBgBlur",
        )
        val alphabetRecede by animateFloatAsState(
            targetValue = if (alphabetPopupOpen) 1f else 0f,
            animationSpec = waveSpring(dampingRatio = 1.0f, stiffness = 500f),
            label = "waveAlphabetRecede",
        )

        val qaPullProg01 = if (searchPull.isQuickActionSession) searchPull.progress.coerceIn(0f, 1f) else 0f

        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val rec = maxOf(alphabetRecede, qaPullProg01 * 0.68f)
                    val sc = 1f - 0.068f * rec
                    scaleX = sc
                    scaleY = sc
                    alpha = 1f - 0.16f * rec
                    val dir = if (waveState.ergonomics.leftHanded) 1f else -1f
                    val pullShift = if (searchPull.isQuickActionSession) (searchPull.signedOffsetPx * 0.14f).coerceIn(-18.dp.toPx(), 18.dp.toPx()) else 0f
                    translationX = dir * 12.dp.toPx() * alphabetRecede
                    translationY = 4.dp.toPx() * alphabetRecede + pullShift
                    cameraDistance = 16f * this.density
                    rotationY = -dir * 2.4f * alphabetRecede
                    rotationX = 1.6f * qaPullProg01
                    val blurPx = (alphabetBgBlur + (12f * qaPullProg01).dp).toPx()
                    renderEffect = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S && blurPx > 0.45f) {
                        androidx.compose.ui.graphics.BlurEffect(blurPx, blurPx, androidx.compose.ui.graphics.TileMode.Clamp)
                    } else {
                        null
                    }
                },
        ) {
            val maxContainerWidth = when {
                posture.kind == VolnaPostureKind.TABLET_STUDIO && useDualWing -> 1304.dp
                posture.isLargeScreen && !useDualWing -> 684.dp
                else -> 2400.dp
            }

            Column(
                modifier = Modifier
                    .widthIn(max = maxContainerWidth)
                    .fillMaxSize(),
            ) {
                if (hasTopSystemPrompt) {
                    Column(modifier = Modifier.padding(start = sidePadStart, end = sidePadEnd)) {
                        Spacer(Modifier.height(statusBarTopDp + 8.dp))
                        configProblems.forEach {
                            Text("launcher.json: $it", color = Color(0xFFFF8A80), modifier = Modifier.padding(bottom = 4.dp))
                        }
                        DefaultPrompt(config, isDefaultLauncher)
                        VolnaSystemWallpaperRestoreBanner(
                            visible = showWallpaperRestoreBanner,
                            accent = accent,
                            onActivate = onRestoreSystemWallpaper,
                            onDismiss = onDismissWallpaperRestoreBanner,
                        )
                    }
                }

                when {
                    // 1. TABLETOP FLEX MODE (Half-opened horizontal hinge: Top Viewing Canopy + Bottom Tactile Deck)
                    posture.kind == VolnaPostureKind.TABLETOP_FLEX -> {
                        val topCanopyDp = (posture.hingeStartDp ?: (posture.heightDp / 2))
                            .coerceIn(160, (posture.heightDp * 3 / 4).coerceAtLeast(180))
                        val hingeCreaseDp = ((posture.hingeEndDp ?: topCanopyDp) - topCanopyDp).coerceIn(16, 48)

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(topCanopyDp.dp)
                                .volnaProgressiveSafeAreaBlur(
                                    topBlurZoneDp = topBlurZoneDp,
                                    topStrength = { leftWingScroll.topSafeBlurStrength(topRampPx) },
                                    bottomBlurZoneDp = 18.dp,
                                    bottomStrength = { leftWingScroll.bottomSafeBlurStrength(bottomRampPx) },
                                )
                                .verticalScroll(leftWingScroll)
                                .padding(start = sidePadStart, end = sidePadEnd),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (!hasTopSystemPrompt) {
                                Spacer(Modifier.height(statusBarTopDp))
                            }
                            TopDeckBlock()
                            WaveLiveActivitiesHub(waveState = waveState, nowPlaying = nowPlaying, accent = accent, allApps = visibleApps)
                            WaveClipboardPill(insight = clipboardInsight, accent = accent, onOpenClipboardSettings = { onOpenSettings(2) })
                        }

                        Spacer(Modifier.height(hingeCreaseDp.dp))

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .volnaProgressiveSafeAreaBlur(
                                    topBlurZoneDp = 18.dp,
                                    topStrength = { rightWingScroll.topSafeBlurStrength(topRampPx) },
                                    bottomBlurZoneDp = scrollBottomBlurZoneDp,
                                    bottomStrength = { rightWingScroll.bottomSafeBlurStrength(bottomRampPx) },
                                )
                                .verticalScroll(rightWingScroll, enabled = favoritesSwipesEnabled)
                                .padding(start = sidePadStart, end = sidePadEnd),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            VolnaTabletopFlexDeskDeck(
                                favoriteApps = favoriteApps,
                                allApps = visibleApps,
                                customNames = waveState.customNames,
                                appPairs = waveState.foldable.appPairs,
                                accent = accent,
                                onOpenSearch = { onOpenSearch("") },
                                onLongPressApp = onLongPressApp,
                            )
                            VolnaActionWingFavoritesSection(
                                columns = waveState.foldable.largeScreenFavColumns.coerceIn(1, 3),
                                favoriteApps = favoriteApps,
                                visibleApps = visibleApps,
                                mergedInlineFolders = mergedInlineFolders,
                                nonFavoriteNotifyingApps = nonFavoriteNotifyingApps,
                                waveState = waveState,
                                config = config,
                                activeMindfulPkgs = activeMindfulPkgs,
                                notificationsByPkg = notificationsByPkg,
                                legacyDots = legacyDots,
                                accent = accent,
                                onLongPressApp = onLongPressApp,
                                onOpenPopupWidget = onOpenPopupWidget,
                                onOpenSearch = onOpenSearch,
                            )
                            if (showDetentFooterCue) {
                                WaveBottomSearchDetentFooter(
                                    pullState = searchPull,
                                    accent = accent,
                                    primaryText = primaryText,
                                    bottomSpacerDp = scrollTrailingSpacerDp,
                                    onOpenSearch = {
                                        HapticsEngine.stage1Snap(context)
                                        onOpenSearch("")
                                    },
                                )
                            } else {
                                Spacer(Modifier.height(scrollTrailingSpacerDp))
                            }
                        }
                    }

                    // 2. HINGE-SAFE DUAL-WING COCKPIT (Unfolded Book Fold, Studio Tablet, or Landscape Split)
                    useDualWing -> {
                        val actionOnRight = (!waveState.ergonomics.leftHanded) xor waveState.foldable.swapWings
                        val (leftWeight, hingeGutterDp, rightWeight) = remember(posture, actionOnRight) {
                            posture.computeDualWingSplit(contextOnLeft = actionOnRight)
                        }
                        val actionCols = if (posture.kind == VolnaPostureKind.COMPACT_LANDSCAPE) {
                            1
                        } else {
                            waveState.foldable.largeScreenFavColumns.coerceIn(1, 3)
                        }

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(leftWeight)
                                    .fillMaxHeight()
                                    .volnaProgressiveSafeAreaBlur(
                                        topBlurZoneDp = topBlurZoneDp,
                                        topStrength = { leftWingScroll.topSafeBlurStrength(topRampPx) },
                                        bottomBlurZoneDp = scrollBottomBlurZoneDp,
                                        bottomStrength = { leftWingScroll.bottomSafeBlurStrength(bottomRampPx) },
                                    )
                                    .verticalScroll(leftWingScroll, enabled = favoritesSwipesEnabled)
                                    .padding(start = sidePadStart),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                val topPad = (if (hasTopSystemPrompt) 0.dp else statusBarTopDp) +
                                    (waveState.ergonomics.topOffsetDp / 2).coerceAtMost(28).dp
                                if (topPad > 0.dp) Spacer(Modifier.height(topPad))
                                if (actionOnRight) {
                                    TopDeckBlock()
                                    ContextBannersAndPills()
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                                        horizontalArrangement = Arrangement.End,
                                    ) {
                                        VolnaWingSwapPill(
                                            swapped = waveState.foldable.swapWings,
                                            accent = accent,
                                            onToggleSwap = {
                                                HapticsEngine.stage1Snap(context)
                                                WaveStateRepository.update(context) { st ->
                                                    st.copy(foldable = st.foldable.copy(swapWings = !st.foldable.swapWings))
                                                }
                                            },
                                        )
                                    }
                                    VolnaActionWingFavoritesSection(
                                        columns = actionCols,
                                        favoriteApps = favoriteApps,
                                        visibleApps = visibleApps,
                                        mergedInlineFolders = mergedInlineFolders,
                                        nonFavoriteNotifyingApps = nonFavoriteNotifyingApps,
                                        waveState = waveState,
                                        config = config,
                                        activeMindfulPkgs = activeMindfulPkgs,
                                        notificationsByPkg = notificationsByPkg,
                                        legacyDots = legacyDots,
                                        accent = accent,
                                        onLongPressApp = onLongPressApp,
                                        onOpenPopupWidget = onOpenPopupWidget,
                                        onOpenSearch = onOpenSearch,
                                    )
                                }
                                Spacer(Modifier.height(scrollTrailingSpacerDp))
                            }

                            Spacer(Modifier.width(hingeGutterDp.dp))

                            Column(
                                modifier = Modifier
                                    .weight(rightWeight)
                                    .fillMaxHeight()
                                    .volnaProgressiveSafeAreaBlur(
                                        topBlurZoneDp = topBlurZoneDp,
                                        topStrength = { rightWingScroll.topSafeBlurStrength(topRampPx) },
                                        bottomBlurZoneDp = scrollBottomBlurZoneDp,
                                        bottomStrength = { rightWingScroll.bottomSafeBlurStrength(bottomRampPx) },
                                    )
                                    .verticalScroll(rightWingScroll, enabled = favoritesSwipesEnabled)
                                    .padding(end = sidePadEnd),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                val topPad = (if (hasTopSystemPrompt) 0.dp else statusBarTopDp) +
                                    (waveState.ergonomics.topOffsetDp / 2).coerceAtMost(28).dp
                                if (topPad > 0.dp) Spacer(Modifier.height(topPad))
                                if (actionOnRight) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                                        horizontalArrangement = Arrangement.End,
                                    ) {
                                        VolnaWingSwapPill(
                                            swapped = waveState.foldable.swapWings,
                                            accent = accent,
                                            onToggleSwap = {
                                                HapticsEngine.stage1Snap(context)
                                                WaveStateRepository.update(context) { st ->
                                                    st.copy(foldable = st.foldable.copy(swapWings = !st.foldable.swapWings))
                                                }
                                            },
                                        )
                                    }
                                    VolnaActionWingFavoritesSection(
                                        columns = actionCols,
                                        favoriteApps = favoriteApps,
                                        visibleApps = visibleApps,
                                        mergedInlineFolders = mergedInlineFolders,
                                        nonFavoriteNotifyingApps = nonFavoriteNotifyingApps,
                                        waveState = waveState,
                                        config = config,
                                        activeMindfulPkgs = activeMindfulPkgs,
                                        notificationsByPkg = notificationsByPkg,
                                        legacyDots = legacyDots,
                                        accent = accent,
                                        onLongPressApp = onLongPressApp,
                                        onOpenPopupWidget = onOpenPopupWidget,
                                        onOpenSearch = onOpenSearch,
                                    )
                                } else {
                                    TopDeckBlock()
                                    ContextBannersAndPills()
                                }
                                Spacer(Modifier.height(scrollTrailingSpacerDp))
                            }
                        }
                    }

                    // 3. CLASSIC COMPACT PORTRAIT / CENTERED SINGLE STREAM
                    else -> {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .volnaProgressiveSafeAreaBlur(
                                    topBlurZoneDp = topBlurZoneDp,
                                    topStrength = { scrollState.topSafeBlurStrength(topRampPx) },
                                    bottomBlurZoneDp = scrollBottomBlurZoneDp,
                                    bottomStrength = { scrollState.bottomSafeBlurStrength(bottomRampPx) },
                                )
                                .verticalScroll(scrollState, enabled = favoritesSwipesEnabled)
                                .padding(start = sidePadStart, end = sidePadEnd),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            val topLeadDp = (if (hasTopSystemPrompt) 0.dp else statusBarTopDp) +
                                waveState.ergonomics.topOffsetDp.dp
                            if (topLeadDp > 0.dp) {
                                Spacer(Modifier.height(topLeadDp))
                            }
                            TopDeckBlock()
                            ContextBannersAndPills()
                            Spacer(Modifier.height(4.dp))
                            VolnaActionWingFavoritesSection(
                                columns = 1,
                                favoriteApps = favoriteApps,
                                visibleApps = visibleApps,
                                mergedInlineFolders = mergedInlineFolders,
                                nonFavoriteNotifyingApps = nonFavoriteNotifyingApps,
                                waveState = waveState,
                                config = config,
                                activeMindfulPkgs = activeMindfulPkgs,
                                notificationsByPkg = notificationsByPkg,
                                legacyDots = legacyDots,
                                accent = accent,
                                onLongPressApp = onLongPressApp,
                                onOpenPopupWidget = onOpenPopupWidget,
                                onOpenSearch = onOpenSearch,
                                modifier = Modifier
                                    .heightIn(min = 260.dp),
                            )
                            if (showDetentFooterCue) {
                                WaveBottomSearchDetentFooter(
                                    pullState = searchPull,
                                    accent = accent,
                                    primaryText = primaryText,
                                    bottomSpacerDp = scrollTrailingSpacerDp,
                                    onOpenSearch = {
                                        HapticsEngine.stage1Snap(context)
                                        onOpenSearch("")
                                    },
                                )
                            } else {
                                Spacer(Modifier.height(scrollTrailingSpacerDp))
                            }
                        }
                    }
                }

                if (showTabletDock) {
                    Spacer(Modifier.height(8.dp))
                    VolnaTabletTaskbarDock(
                        pinnedApps = favoriteApps.take(5),
                        recentApps = recentResolvedApps,
                        notificationsByPkg = notificationsByPkg,
                        legacyDots = legacyDots,
                        accent = accent,
                        onOpenSearch = { onOpenSearch("") },
                        onOpenSettings = { onOpenSettings(0) },
                        onLongPressApp = onLongPressApp,
                        allApps = visibleApps,
                        modifier = Modifier.padding(start = sidePadStart, end = sidePadEnd, bottom = navBarBottomDp + 10.dp),
                    )
                } else if (hasPinnedBottomBar) {
                    Column(modifier = Modifier.padding(start = sidePadStart, end = sidePadEnd, bottom = navBarBottomDp + 10.dp)) {
                        if (recentResolvedApps.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = if (waveState.ergonomics.showBottomSearchBar) 8.dp else 2.dp),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                WaveRecentAppsStrip(
                                    recentApps = recentResolvedApps,
                                    accent = accent,
                                    onLongPressApp = onLongPressApp,
                                )
                            }
                        }

                        if (waveState.ergonomics.showBottomSearchBar) {
                            WaveBottomSearchPill(
                                accent = accent,
                                onOpenSearch = { onOpenSearch("") },
                                onOpenSettings = { onOpenSettings(0) },
                            )
                        }
                    }
                }
            }
        }

        VolnaStatusBarFrostCanopy(
            statusBarHeight = statusBarTopDp,
            accent = accent,
            strengthProvider = {
                when {
                    posture.kind == VolnaPostureKind.TABLETOP_FLEX -> leftWingScroll.topSafeBlurStrength(topRampPx)
                    useDualWing -> maxOf(
                        leftWingScroll.topSafeBlurStrength(topRampPx),
                        rightWingScroll.topSafeBlurStrength(topRampPx),
                    )
                    else -> scrollState.topSafeBlurStrength(topRampPx)
                }
            },
        )

        if (!hasPinnedBottomBar) {
            VolnaNavBarFrostCanopy(
                navBarHeight = navBarBottomDp,
                accent = accent,
                strengthProvider = {
                    when {
                        posture.kind == VolnaPostureKind.TABLETOP_FLEX -> rightWingScroll.bottomSafeBlurStrength(bottomRampPx)
                        useDualWing -> maxOf(
                            leftWingScroll.bottomSafeBlurStrength(bottomRampPx),
                            rightWingScroll.bottomSafeBlurStrength(bottomRampPx),
                        )
                        else -> scrollState.bottomSafeBlurStrength(bottomRampPx)
                    }
                },
            )
        }

        WaveGaussianAlphabetRail(
            buckets = alphabetBuckets,
            edgeInsetDp = waveState.ergonomics.rightEdgeInsetDp,
            leftHanded = waveState.ergonomics.leftHanded,
            accent = accent,
            railAlpha = (1f - searchPull.progress.coerceIn(0f, 1f) * 1.45f).coerceIn(0f, 1f),
            onPopupOpenChange = { alphabetPopupOpen = it },
            onLongPressApp = onLongPressApp,
        )

        VolnaSearchPullOverlay(
            pullState = searchPull,
            accent = accent,
            bottomPadding = navBarBottomDp + if (hasPinnedBottomBar) 68.dp else 14.dp,
        )
    }

    if (quickMenuOpen) {
        WaveHomeQuickMenuDialog(
            widgetCount = waveState.topWidgetDeck.size,
            accent = accent,
            onAddWidget = {
                quickMenuOpen = false
                onAddNewWidget()
            },
            onManageWidgets = {
                quickMenuOpen = false
                onEditingDeckChange(true)
            },
            onManageFavorites = if (onManageFavorites != null) {
                {
                    quickMenuOpen = false
                    onManageFavorites()
                }
            } else {
                null
            },
            onOpenSettings = {
                quickMenuOpen = false
                onOpenSettings(0)
            },
            onDismiss = { quickMenuOpen = false },
        )
    }
}
