package studio.alot.volna.launcher.home

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.ShortcutInfo
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import studio.alot.volna.launcher.R
import studio.alot.volna.launcher.core.AppCatalogMemoryCache
import studio.alot.volna.launcher.core.AppEntry
import studio.alot.volna.launcher.core.ExternalRouters
import studio.alot.volna.launcher.core.InstalledAppStore
import studio.alot.volna.launcher.core.AudioReflexController
import studio.alot.volna.launcher.core.AudioReflexState
import studio.alot.volna.launcher.core.ClipboardAnalyzer
import studio.alot.volna.launcher.core.DeckWidgetSlot
import studio.alot.volna.launcher.core.FocusRules
import studio.alot.volna.launcher.core.Gestures
import studio.alot.volna.launcher.core.GigaModelState
import studio.alot.volna.launcher.core.GigaTranscribeManager
import studio.alot.volna.launcher.core.HapticsEngine
import studio.alot.volna.launcher.core.HardwareFoldSignal
import studio.alot.volna.launcher.core.LocalVolnaPosture
import studio.alot.volna.launcher.core.VolnaSpatialContinuum
import studio.alot.volna.launcher.core.IconPack
import studio.alot.volna.launcher.core.LauncherConfig
import studio.alot.volna.launcher.core.LauncherNotificationHub
import studio.alot.volna.launcher.core.LocalIconPack
import studio.alot.volna.launcher.core.LocalNightDimmerActive
import studio.alot.volna.launcher.core.LocalNotificationDots
import studio.alot.volna.launcher.core.LocalSpecularTiltAngle
import studio.alot.volna.launcher.core.LocalVolnaRingerBinding
import studio.alot.volna.launcher.core.VolnaRingerBinding
import studio.alot.volna.launcher.core.NotificationDots
import studio.alot.volna.launcher.core.NotificationOverloadAnalyzer
import studio.alot.volna.launcher.core.rememberVolnaPartitionedNotifications
import studio.alot.volna.launcher.home.wave.VolnaAutoSpamPromptBanner
import studio.alot.volna.launcher.home.wave.VolnaNotificationDetoxDialog
import studio.alot.volna.launcher.home.wave.VolnaSpamFilterCapsule
import studio.alot.volna.launcher.core.OpenGate
import studio.alot.volna.launcher.core.PopupWidgetBinding
import studio.alot.volna.launcher.core.PreIndexedCandidate
import studio.alot.volna.launcher.core.Profiles
import studio.alot.volna.launcher.core.RuEnSearchMatcher
import studio.alot.volna.launcher.core.Shortcuts
import studio.alot.volna.launcher.core.ContactResolver
import studio.alot.volna.launcher.core.SearchableContact
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract
import studio.alot.volna.launcher.core.SpecularSensorController
import studio.alot.volna.launcher.core.Speech
import studio.alot.volna.launcher.core.SystemGestureExecutor
import studio.alot.volna.launcher.core.WaveLauncherState
import studio.alot.volna.launcher.core.WaveStateRepository
import studio.alot.volna.launcher.core.categoryName
import studio.alot.volna.launcher.core.observeApps
import studio.alot.volna.launcher.core.openApp
import studio.alot.volna.launcher.core.prewarmAppIconsInBackground
import studio.alot.volna.launcher.core.writeAppListForTools
import studio.alot.volna.launcher.home.glass.CloseGlyph
import studio.alot.volna.launcher.home.glass.GlassHome
import studio.alot.volna.launcher.home.wave.SparkleAiGlyph
import studio.alot.volna.launcher.core.VolnaCalendarAgendaBridge
import studio.alot.volna.launcher.wallpaper.VolnaAuroraLiveWallpaperService
import studio.alot.volna.launcher.theme.VolnaNavBarFrostCanopy
import studio.alot.volna.launcher.theme.VolnaStatusBarFrostCanopy
import studio.alot.volna.launcher.theme.bottomSafeBlurStrength
import studio.alot.volna.launcher.theme.topSafeBlurStrength
import studio.alot.volna.launcher.theme.volnaProgressiveSafeAreaBlur
import studio.alot.volna.launcher.home.wave.COMMON_MESSENGER_AND_DAILY_FAVORITES
import studio.alot.volna.launcher.home.wave.WaveAppContextSheet
import studio.alot.volna.launcher.home.wave.resolveEffectiveWaveFavoritePackages
import studio.alot.volna.launcher.home.wave.WaveAudioReflexPill
import studio.alot.volna.launcher.home.wave.WaveBottomSearchPill
import studio.alot.volna.launcher.core.PhoneSettings
import studio.alot.volna.launcher.home.wave.WaveClipboardPill
import studio.alot.volna.launcher.home.wave.WaveGaussianAlphabetRail
import studio.alot.volna.launcher.home.wave.WaveHome
import studio.alot.volna.launcher.home.wave.WaveHomeQuickMenuDialog
import studio.alot.volna.launcher.home.wave.WaveKdeConnectBottomBridgeCard
import studio.alot.volna.launcher.home.wave.buildAlphabetBuckets
import studio.alot.volna.launcher.home.wave.WaveLiveActivitiesHub
import studio.alot.volna.launcher.home.wave.WavePopupWidgetModal
import studio.alot.volna.launcher.home.wave.WaveRestrictedSettingsDialog
import studio.alot.volna.launcher.home.wave.WaveSettingsSheet
import studio.alot.volna.launcher.home.wave.WaveStickyPinsStrip
import studio.alot.volna.launcher.home.wave.WaveTopWidgetDeck
import studio.alot.volna.launcher.home.wave.VolnaOnboardingOverlay
import studio.alot.volna.launcher.home.wave.VolnaTabletTaskbarDock
import studio.alot.volna.launcher.home.wave.WaveUniversalSearchOverlay
import studio.alot.volna.launcher.home.wave.resolveEffectiveDoubleTapAction
import studio.alot.volna.launcher.home.wave.waveSpring
import studio.alot.volna.launcher.plugins.VolnaHostContext
import studio.alot.volna.launcher.plugins.VolnaPluginHost
import studio.alot.volna.launcher.plugins.VolnaHostThemeProvider
import studio.alot.volna.launcher.home.wave.VolnaPullGestureGuard
import studio.alot.volna.launcher.home.wave.VolnaSearchBarMorphBridge
import studio.alot.volna.launcher.home.wave.VolnaSearchPullOverlay
import studio.alot.volna.launcher.home.wave.VolnaSearchPullState
import studio.alot.volna.launcher.home.wave.rememberVolnaSearchPullState
import studio.alot.volna.launcher.home.wave.volnaInteractiveSearchPull
import studio.alot.volna.launcher.plugins.VolnaThemeTokens
import studio.alot.volna.launcher.plugins.colorToHex6
import studio.alot.volna.launcher.theme.AmbientHorizonTelemetry
import studio.alot.volna.launcher.theme.GeminiLivingHorizon
import studio.alot.volna.launcher.theme.MutedFrostText
import studio.alot.volna.launcher.theme.adaptivePrimaryTextColor
import java.util.Locale
import studio.alot.volna.launcher.theme.GeminiLivingHorizonBackground
import studio.alot.volna.launcher.theme.VolnaFixedDesignerBackdrop
import studio.alot.volna.launcher.theme.LocalIsDarkTheme
import studio.alot.volna.launcher.theme.backgroundColor
import studio.alot.volna.launcher.theme.VolnaDialogPrimaryButton
import studio.alot.volna.launcher.theme.VolnaGlassPillButton
import studio.alot.volna.launcher.theme.specularGlass
import studio.alot.volna.launcher.widgets.AppWidgets
import studio.alot.volna.launcher.widgets.PendingDeckBindRequest
import studio.alot.volna.launcher.widgets.WidgetPicker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.time.LocalDateTime

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun HomeScreen(
    baseConfig: LauncherConfig,
    configProblems: List<String>,
    drawerOpen: Boolean,
    onDrawerOpenChange: (Boolean) -> Unit,
    debugSearchQuery: String? = null,
    skipOnboarding: Boolean = false,
    foldSignal: HardwareFoldSignal = HardwareFoldSignal.NONE,
    isDefaultLauncher: Boolean,
    homePresses: Int,
    resumes: Int,
    showHiddenApps: Boolean,
    onShowHiddenApps: () -> Unit,
    specularSensors: SpecularSensorController,
    audioReflex: AudioReflexController,
    controls: PhoneControls,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val posture = remember(configuration.screenWidthDp, configuration.screenHeightDp, density.density, foldSignal) {
        VolnaSpatialContinuum.resolvePosture(
            widthDp = configuration.screenWidthDp,
            heightDp = configuration.screenHeightDp,
            density = density.density,
            foldSignal = foldSignal,
        )
    }
    val accent = MaterialTheme.colorScheme.primary
    val apps by remember { observeApps(context.applicationContext) }.collectAsState(initial = AppCatalogMemoryCache.latest)

    var waveStateLoaded by remember { mutableStateOf(false) }
    LaunchedEffect(baseConfig.home.favorites) {
        WaveStateRepository.ensureLoaded(context, baseConfig.home.favorites)
        waveStateLoaded = true
        GigaTranscribeManager.refreshModelState(context)
    }

    val waveState by WaveStateRepository.state.collectAsState()
    LaunchedEffect(waveState.ergonomics.hapticIntensity) {
        HapticsEngine.intensity = waveState.ergonomics.hapticIntensity
    }

    var now by remember { mutableStateOf(LocalDateTime.now()) }
    var isSystemWallpaperActive by remember {
        mutableStateOf(VolnaAuroraLiveWallpaperService.isActiveSystemWallpaper(context))
    }
    LaunchedEffect(resumes, waveStateLoaded) {
        audioReflex.refreshConnectedDevices()
        fun syncSystemWallpaperState() {
            val activeNow = VolnaAuroraLiveWallpaperService.isActiveSystemWallpaper(context)
            isSystemWallpaperActive = activeNow
            if (!waveStateLoaded) return
            val devicePreferred = VolnaAuroraLiveWallpaperService.readDevicePreferredFlag(context)
            val currentState = WaveStateRepository.state.value
            if (activeNow) {
                VolnaAuroraLiveWallpaperService.writeDevicePreferredFlag(context, true)
                if (!currentState.volnaSystemWallpaperPreferred) {
                    WaveStateRepository.update(context) { it.copy(volnaSystemWallpaperPreferred = true) }
                }
            } else if (devicePreferred && !currentState.volnaSystemWallpaperPreferred) {
                WaveStateRepository.update(context) { it.copy(volnaSystemWallpaperPreferred = true) }
            } else if (currentState.volnaSystemWallpaperPreferred && !devicePreferred) {
                VolnaAuroraLiveWallpaperService.writeDevicePreferredFlag(context, true)
            }
        }
        syncSystemWallpaperState()
        delay(350L)
        syncSystemWallpaperState()
    }
    LaunchedEffect(resumes) {
        while (true) {
            now = LocalDateTime.now()
            VolnaCalendarAgendaBridge.refresh(context)
            delay(60_000L - System.currentTimeMillis() % 60_000L + 100)
        }
    }

    val activeProfile = remember(waveState, now) { waveState.resolveActiveProfile(now) }
    val focus = remember(apps, baseConfig.focus, now) {
        FocusRules.now(baseConfig.focus.rules, apps.map { it.packageName to categoryName(it.category) }, now)
    }

    val waveHiddenPkgs = remember(waveState.hiddenApps, activeProfile, showHiddenApps) {
        if (showHiddenApps) emptySet()
        else waveState.hiddenApps + (activeProfile?.hiddenPackages?.toSet().orEmpty())
    }

    val config = remember(baseConfig, focus.hidden, waveHiddenPkgs, showHiddenApps) {
        val private = baseConfig.drawer.privateApps.toSet()
        baseConfig.copy(
            hiddenNow = if (showHiddenApps) private else private + focus.hidden + waveHiddenPkgs,
        )
    }

    val hiddenPackages = remember(config) {
        config.drawer.hidden.toSet() + config.hiddenNow
    }

    val visibleApps = remember(apps, hiddenPackages, config.drawer.only) {
        apps.filter { app ->
            app.packageName !in hiddenPackages &&
                (config.drawer.only.isEmpty() || app.packageName in config.drawer.only)
        }
    }

    val searchableApps = remember(apps, baseConfig.drawer.privateApps, config.drawer.only) {
        val privateSet = baseConfig.drawer.privateApps.toSet()
        apps.filter { app ->
            app.packageName !in privateSet &&
                (config.drawer.only.isEmpty() || app.packageName in config.drawer.only)
        }
    }

    val appsByPackage = remember(searchableApps) {
        searchableApps.associateBy { it.packageName }
    }

    val activeMindfulPkgs = remember(waveState.mindfulApps, activeProfile) {
        waveState.mindfulApps + (activeProfile?.mindfulPackages?.toSet().orEmpty())
    }

    val effectiveIconPack = remember(waveState.iconPackPackage, config.theme.iconPack) {
        waveState.iconPackPackage.ifBlank { config.theme.iconPack }
    }

    val isDarkForIconPrewarm = LocalIsDarkTheme.current
    // Background icon pre-warming across ALL 3 launcher modes so opening Universal Search or swiping pages has 0ms stall
    LaunchedEffect(visibleApps, effectiveIconPack, waveState.perAppIconOverrides, config.home.iconSize, accent, isDarkForIconPrewarm) {
        if (visibleApps.isEmpty()) return@LaunchedEffect
        val pxHome = with(density) { config.home.iconSize.dp.roundToPx() }
        val px46 = with(density) { 46.dp.roundToPx() }
        val px42 = with(density) { 42.dp.roundToPx() }
        val px40 = with(density) { 40.dp.roundToPx() }
        val px36 = with(density) { 36.dp.roundToPx() }
        prewarmAppIconsInBackground(
            context = context,
            apps = visibleApps,
            sizesPx = listOf(pxHome, px46, px42, px40, px36).distinct(),
            effectivePack = effectiveIconPack,
            overrides = waveState.perAppIconOverrides,
            accent = accent,
            isDark = isDarkForIconPrewarm,
        )
    }

    // Shared background search pre-indexing across ALL non-private apps so Universal Search always finds hidden/focus apps!
    val preIndexedApps by produceState<List<PreIndexedCandidate<AppEntry>>>(
        initialValue = emptyList(),
        searchableApps,
        waveState.customNames,
    ) {
        value = withContext(Dispatchers.Default) {
            RuEnSearchMatcher.preIndex(
                items = searchableApps,
                originalLabel = { it.label },
                customLabel = { waveState.customNames[it.packageName] },
                packageName = { it.packageName },
            )
        }
    }

    val preIndexedShortcuts by produceState<List<PreIndexedCandidate<ShortcutInfo>>>(
        initialValue = emptyList(),
        config.search.shortcuts,
        appsByPackage,
    ) {
        if (!config.search.shortcuts || appsByPackage.isEmpty()) {
            value = emptyList()
        } else {
            value = withContext(Dispatchers.IO) {
                val allSc = Shortcuts.all(context).filter { it.`package` in appsByPackage }
                RuEnSearchMatcher.preIndex(
                    items = allSc,
                    originalLabel = { Shortcuts.label(it) },
                    packageName = { it.`package` },
                )
            }
        }
    }

    var contactsPermGranted by remember {
        mutableStateOf(ContactResolver.hasContactsPermission(context))
    }
    var contactsChangeEpoch by remember { mutableIntStateOf(0) }
    LaunchedEffect(resumes) {
        contactsPermGranted = ContactResolver.hasContactsPermission(context)
    }
    DisposableEffect(context, contactsPermGranted) {
        if (!contactsPermGranted) {
            onDispose { }
        } else {
            val mainHandler = Handler(Looper.getMainLooper())
            var pendingBump: Runnable? = null
            val observer = object : ContentObserver(mainHandler) {
                override fun onChange(selfChange: Boolean) {
                    pendingBump?.let { mainHandler.removeCallbacks(it) }
                    val r = Runnable { contactsChangeEpoch++ }
                    pendingBump = r
                    mainHandler.postDelayed(r, 450L)
                }
            }
            runCatching {
                context.contentResolver.registerContentObserver(
                    ContactsContract.Contacts.CONTENT_URI,
                    true,
                    observer,
                )
            }
            onDispose {
                pendingBump?.let { mainHandler.removeCallbacks(it) }
                runCatching { context.contentResolver.unregisterContentObserver(observer) }
            }
        }
    }

    val preIndexedContacts by produceState<List<PreIndexedCandidate<SearchableContact>>>(
        initialValue = emptyList(),
        contactsPermGranted,
        contactsChangeEpoch,
        resumes,
        waveState.customNames,
    ) {
        value = if (!contactsPermGranted) {
            emptyList()
        } else {
            withContext(Dispatchers.IO) {
                val contacts = ContactResolver.loadSearchableContacts(context, waveState.customNames)
                RuEnSearchMatcher.preIndex(
                    items = contacts,
                    originalLabel = { it.displayName },
                    customLabel = { c ->
                        c.phones.joinToString(" ") { p -> p.digitsWithoutPlus }.takeIf { it.isNotBlank() }
                    },
                )
            }
        }
    }

    val recentlyOpenedForSearch = remember(waveState.lastOpenedApps, appsByPackage) {
        waveState.lastOpenedApps.mapNotNull { appsByPackage[it] }.take(5)
    }

    val newlyInstalledForSearch = remember(visibleApps) {
        visibleApps
            .distinctBy { it.packageName }
            .filter { (!it.isSystem || it.isUpdatedSystem) && it.firstInstallTimeMs > 0L }
            .sortedByDescending { it.firstInstallTimeMs }
            .take(5)
    }

    val installedStores by produceState<List<InstalledAppStore>>(
        initialValue = emptyList(),
        apps.size,
    ) {
        value = withContext(Dispatchers.IO) {
            ExternalRouters.detectInstalledAppStores(context)
        }
    }

    val isSearchIndexing = apps.isEmpty() || (visibleApps.isNotEmpty() && preIndexedApps.isEmpty())

    LaunchedEffect(now) {
        val due = Profiles.active(baseConfig.profiles, controls.pickedProfile, now)?.name
        if (due != controls.activeProfile) controls.onProfileDue()
    }

    SideEffect {
        OpenGate.onOpen = { app ->
            WaveStateRepository.recordAppLaunch(
                context = context,
                packageName = app.packageName,
                configHidden = hiddenPackages,
            )
            if (baseConfig.home.speakAppNames) {
                Speech.say(context, context.getString(R.string.speak_opening, app.label))
            }
        }
    }
    SideEffect { OpenGate.pauseFor = { focus.pauses[it.packageName] ?: 0 } }
    val waiting by OpenGate.waiting.collectAsState()

    // Unified cross-mode UI modals: Settings Hub, App Context Sheet, Pop-up Widget, Widget Deck Editor, Search
    var customizing by remember { mutableStateOf(false) }
    var settingsCategory by remember { mutableIntStateOf(0) }
    var contextApp by remember { mutableStateOf<AppEntry?>(null) }
    var managingFavoritesQuick by remember { mutableStateOf(false) }
    var contextRemoveLabel by remember { mutableStateOf<String?>(null) }
    var contextRemoveAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var activePopupWidget by remember { mutableStateOf<Pair<String, PopupWidgetBinding>?>(null) }
    val activity = LocalActivity.current
    var editingDeck by remember { mutableStateOf(false) }
    var autoPickSlotId by remember { mutableStateOf<String?>(null) }
    var addingDeckWidgetOptions by remember { mutableStateOf<List<AppWidgetProviderInfo>?>(null) }
    var searchInitialQuery by remember { mutableStateOf("") }
    val globalRestrictedGuide by SystemGestureExecutor.restrictedGuideTarget.collectAsState()

    // Self-heal any previously stranded unbound `deck_*` slots so empty "Добавить виджет" boxes never persist!
    val widgetChangesTick by AppWidgets.changes.collectAsState()
    LaunchedEffect(waveStateLoaded, waveState.topWidgetDeck.size, widgetChangesTick) {
        if (!waveStateLoaded) return@LaunchedEffect
        val pendingSlot = AppWidgets.pendingSlotId()
        val hasOrphans = waveState.topWidgetDeck.any { slot ->
            !slot.isProtocolWidget &&
                slot.providerHint.isEmpty() &&
                slot.slotId != autoPickSlotId &&
                slot.slotId != pendingSlot &&
                !AppWidgets.hasBoundWidget(context, slot.slotId)
        }
        if (hasOrphans) {
            WaveStateRepository.update(context) { st ->
                st.copy(
                    topWidgetDeck = st.topWidgetDeck.filter { slot ->
                        slot.isProtocolWidget ||
                            slot.providerHint.isNotEmpty() ||
                            slot.slotId == autoPickSlotId ||
                            slot.slotId == pendingSlot ||
                            AppWidgets.hasBoundWidget(context, slot.slotId)
                    },
                )
            }
        }
    }

    fun appendCommittedDeckSlot(slotId: String, snappedHeightDp: Int) {
        WaveStateRepository.update(context) { st ->
            val exists = st.topWidgetDeck.any { it.slotId == slotId }
            val nextDeck = if (exists) {
                st.topWidgetDeck.map { if (it.slotId == slotId) it.copy(heightDp = snappedHeightDp) else it }
            } else {
                (st.topWidgetDeck + DeckWidgetSlot(slotId = slotId, heightDp = snappedHeightDp))
                    .take(WaveStateRepository.MAX_HOME_DECK_WIDGETS)
            }
            st.copy(
                widgetDeckCollapsed = false,
                topWidgetDeck = nextDeck,
            )
        }
        autoPickSlotId = slotId
    }

    fun finalizeDeckBindAfterGrant(req: PendingDeckBindRequest) {
        val startedConfig = activity != null && AppWidgets.startConfigure(
            activity = activity,
            slot = req.slotId,
            id = req.appWidgetId,
            spec = "",
            info = req.info,
            onConfigured = { configuredSlotId, _ ->
                req.onCommitted(configuredSlotId, req.snappedHeightDp)
            },
        )
        if (!startedConfig) {
            AppWidgets.save(context, req.slotId, req.appWidgetId, "")
            req.onCommitted(req.slotId, req.snappedHeightDp)
        }
    }

    val askToBindNewDeckWidget = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val req = AppWidgets.pendingDeckBind ?: return@rememberLauncherForActivityResult
        AppWidgets.pendingDeckBind = null
        if (result.resultCode == Activity.RESULT_OK) {
            finalizeDeckBindAfterGrant(req)
        } else {
            AppWidgets.host(context).deleteAppWidgetId(req.appWidgetId)
        }
    }

    fun beginRootDeckWidgetBind(info: AppWidgetProviderInfo) {
        val slotId = "deck_${System.currentTimeMillis()}"
        val id = AppWidgets.host(context).allocateAppWidgetId()
        val snappedH = AppWidgets.snappedDeckHeightDp(info, density.density)
        val req = PendingDeckBindRequest(
            slotId = slotId,
            appWidgetId = id,
            info = info,
            snappedHeightDp = snappedH,
            onCommitted = ::appendCommittedDeckSlot,
        )
        if (AppWidgets.manager(context).bindAppWidgetIdIfAllowed(id, info.profile, info.provider, null)) {
            finalizeDeckBindAfterGrant(req)
        } else {
            AppWidgets.pendingDeckBind = req
            askToBindNewDeckWidget.launch(
                Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.profile),
            )
        }
    }

    val openSettingsAt: (Int) -> Unit = { cat ->
        if (baseConfig.home.allowCustomize) {
            settingsCategory = cat.coerceIn(0, 7)
            customizing = true
        }
    }
    val openCustomize: (() -> Unit)? = if (baseConfig.home.allowCustomize) ({ openSettingsAt(0) }) else null

    val quickSetColumns: (Int) -> Unit = { newCols ->
        val safeCols = newCols.coerceIn(3, 6)
        val nextCfg = baseConfig.copy(
            home = baseConfig.home.copy(columns = safeCols),
            drawer = baseConfig.drawer.copy(columns = safeCols),
        )
        controls.onSaveSettings(PhoneSettings.changes(baseConfig, nextCfg), controls.pickedProfile)
    }

    val quickToggleLabels: () -> Unit = {
        val nextShow = !baseConfig.home.showLabels
        val nextCfg = baseConfig.copy(
            home = baseConfig.home.copy(showLabels = nextShow),
            drawer = baseConfig.drawer.copy(showLabels = nextShow),
        )
        controls.onSaveSettings(PhoneSettings.changes(baseConfig, nextCfg), controls.pickedProfile)
    }

    val openUniversalSearch: (String) -> Unit = { query ->
        searchInitialQuery = query
        onDrawerOpenChange(true)
    }

    // Picker-First Widget Addition: opens WidgetPicker directly at root HomeScreen without inserting
    // any empty placeholder slot beforehand!
    val addNewHomeWidget: () -> Unit = {
        val activeBoundSlotsCount = waveState.topWidgetDeck.count { slot ->
            slot.isProtocolWidget || slot.providerHint.isNotEmpty() || AppWidgets.hasBoundWidget(context, slot.slotId)
        }
        if (activeBoundSlotsCount >= WaveStateRepository.MAX_HOME_DECK_WIDGETS) {
            editingDeck = true
            customizing = false
        } else {
            customizing = false
            onDrawerOpenChange(false)
            addingDeckWidgetOptions = AppWidgets.providers(context)
        }
    }

    LaunchedEffect(homePresses) {
        if (homePresses > 0) {
            contextApp = null
            managingFavoritesQuick = false
            customizing = false
            activePopupWidget = null
            editingDeck = false
            SystemGestureExecutor.dismissRestrictedSettingsGuide()
            onDrawerOpenChange(false)
        }
    }

    val showOnboarding = waveStateLoaded && !skipOnboarding && !waveState.onboardingCompleted

    val anyModalOpen = drawerOpen ||
        addingDeckWidgetOptions != null ||
        customizing ||
        showOnboarding ||
        contextApp != null ||
        managingFavoritesQuick ||
        activePopupWidget != null ||
        globalRestrictedGuide != null

    BackHandler(enabled = anyModalOpen) {
        when {
            globalRestrictedGuide != null -> SystemGestureExecutor.dismissRestrictedSettingsGuide()
            activePopupWidget != null -> activePopupWidget = null
            contextApp != null -> contextApp = null
            managingFavoritesQuick -> managingFavoritesQuick = false
            customizing -> customizing = false
            drawerOpen -> onDrawerOpenChange(false)
        }
    }
    BackHandler(enabled = !anyModalOpen && !editingDeck && config.home.style != "glass") {}

    val gestures = HomeGestures(baseConfig.gestures) { action ->
        when {
            action == "drawer" || action == "search" -> openUniversalSearch("")
            action == "customize" -> openCustomize?.invoke()
            action == "notifications" -> SystemGestureExecutor.expandNotificationShade(context)
            action == "quick_settings" -> SystemGestureExecutor.expandQuickSettings(context)
            Gestures.isSystem(action) -> Gestures.runSystem(context, action, baseConfig.name)
            action.startsWith("app:") -> apps.firstOrNull { it.packageName == action.removePrefix("app:") }?.let { openApp(context, it) }
                ?: Toast.makeText(context, R.string.app_not_installed, Toast.LENGTH_SHORT).show()
        }
    }
    val focusNote = FocusNote(
        hiddenCount = if (showHiddenApps) 0 else focus.hidden.size + waveHiddenPkgs.size,
        until = focus.hiddenUntil,
        onShowAnyway = if (baseConfig.focus.allowShowAnyway) onShowHiddenApps else null,
    )

    val debuggable = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
    if (debuggable) {
        LaunchedEffect(apps) {
            if (apps.isEmpty()) return@LaunchedEffect
            delay(1800L)
            withContext(Dispatchers.IO) {
                writeAppListForTools(context, apps)
                AppWidgets.writeListForTools(context)
                IconPack.writeListForTools(context)
            }
        }
    }
    val isDarkResolved = LocalIsDarkTheme.current
    val primaryTextResolved = adaptivePrimaryTextColor()
    val mutedTextResolved = MutedFrostText
    val background = backgroundColor(config.theme, isDarkResolved)
    val pluginAmbient by VolnaPluginHost.activeAmbientSignal.collectAsState()

    val themeTokens = remember(isDarkResolved, accent, primaryTextResolved, mutedTextResolved, config.theme.textScale) {
        VolnaThemeTokens(
            isDark = isDarkResolved,
            accentHex = colorToHex6(accent),
            primaryTextHex = colorToHex6(primaryTextResolved),
            mutedTextHex = colorToHex6(mutedTextResolved),
            glassFillAlpha = if (isDarkResolved) 0.58f else 0.72f,
            cornerRadiusDp = 22,
            textScale = config.theme.textScale,
        )
    }
    val hostPluginContext = remember(activeProfile, waveState.selectedProfileMode, config.home.style, isDarkResolved, now.hour, posture.protocolId, posture.widthDp) {
        VolnaHostContext(
            activeProfileId = activeProfile?.id ?: "all",
            activeProfileName = activeProfile?.name ?: "Все",
            selectedProfileMode = waveState.selectedProfileMode,
            launcherStyle = config.home.style,
            isDark = isDarkResolved,
            dayPeriod = GeminiLivingHorizon.dayPeriodForHour(now.hour).name.lowercase(),
            localeTag = Locale.getDefault().toLanguageTag(),
            posture = posture.protocolId,
            windowWidthDp = posture.widthDp,
        )
    }
    var initialPluginSyncDone by remember { mutableStateOf(false) }
    LaunchedEffect(themeTokens, hostPluginContext, waveState.pluginGrants, apps.size) {
        if (!initialPluginSyncDone) {
            // Defer initial plugin discovery past Frame 1 so cold launcher startup stays locked at 120Hz!
            delay(150L)
            initialPluginSyncDone = true
        }
        VolnaPluginHost.syncHostEnvironment(
            context = context,
            tokens = themeTokens,
            hostContext = hostPluginContext,
            grants = waveState.pluginGrants,
            sandboxDemoEnabled = false,
            installedAppsCount = apps.size,
        )
    }

    LaunchedEffect(
        isDarkResolved,
        config.theme.mode,
        config.theme.background,
        config.home.style,
        activeProfile?.id,
        activeProfile?.name,
        accent,
        config.theme.font,
        config.theme.textScale,
    ) {
        VolnaHostThemeProvider.publishLiveTheme(
            context = context,
            isDark = isDarkResolved,
            configuredMode = config.theme.mode,
            backgroundMode = config.theme.background,
            launcherStyle = config.home.style,
            activeProfileId = activeProfile?.id ?: "all",
            activeProfileName = activeProfile?.name ?: "Все",
            accent = accent,
            fontFamily = config.theme.font,
            textScale = config.theme.textScale,
        )
    }

    val dots by NotificationDots.packages.collectAsState()
    val rootRawNotifs by LauncherNotificationHub.byPackage.collectAsState()
    val rootSpamPartition = rememberVolnaPartitionedNotifications(rootRawNotifs, waveState)
    val cleanDots = remember(dots, rootSpamPartition.pureSpamPackages) {
        dots - rootSpamPartition.pureSpamPackages
    }
    val tiltAngle by specularSensors.tiltAngleRad.collectAsState()
    val isCharging by specularSensors.isCharging.collectAsState()
    val batteryPercent by specularSensors.batteryLevelPercent.collectAsState()
    val isOfflineRadio by specularSensors.isOfflineRadio.collectAsState()
    val isWifiEnabled by specularSensors.isWifiEnabled.collectAsState()
    val isDoNotDisturb by specularSensors.isDoNotDisturb.collectAsState()
    val ringerMode by specularSensors.ringerMode.collectAsState()
    val ringerBinding = remember(ringerMode, specularSensors, context) {
        VolnaRingerBinding(
            mode = ringerMode,
            onSelect = { target -> specularSensors.applyRingerMode(context, target) },
        )
    }
    val nowPlayingState by LauncherNotificationHub.nowPlaying.collectAsState()
    val activeDownloadsForBg by LauncherNotificationHub.activeDownloads.collectAsState()
    val gigaModelStateForBg by GigaTranscribeManager.modelState.collectAsState()
    val nightDimmerActive = remember(waveState.ergonomics.nightChargingDimmer, isCharging, now) {
        SpecularSensorController.isNightChargingDimmerActive(
            enabled = waveState.ergonomics.nightChargingDimmer,
            isCharging = isCharging,
            time = now.toLocalTime(),
        )
    }

    CompositionLocalProvider(
        LocalVolnaPosture provides posture,
        LocalIconPack provides effectiveIconPack,
        LocalNotificationDots provides if (config.home.notificationDots || config.home.style == "wave") cleanDots else emptySet(),
        LocalFocusNote provides focusNote,
        LocalOpenCustomize provides openCustomize,
        LocalHomeGestures provides gestures,
        LocalSpecularTiltAngle provides tiltAngle,
        LocalNightDimmerActive provides nightDimmerActive,
        LocalVolnaRingerBinding provides ringerBinding,
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .then(if (background != null) Modifier.background(background) else Modifier)
                .semantics { testTagsAsResourceId = true },
        ) {
            val rootNavBarBottomDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            if (config.theme.background == "aurora") {
                GeminiLivingHorizonBackground(
                    time = now.toLocalTime(),
                    isDark = isDarkResolved,
                    bottomSafeInset = rootNavBarBottomDp,
                    telemetry = AmbientHorizonTelemetry(
                        batteryPercent = batteryPercent,
                        isCharging = isCharging,
                        isOfflineRadio = isOfflineRadio,
                        isWifiEnabled = isWifiEnabled,
                        isDoNotDisturb = isDoNotDisturb,
                        isAudioPlaying = nowPlayingState?.isPlaying == true,
                        isTransferring = gigaModelStateForBg is GigaModelState.Downloading || activeDownloadsForBg.isNotEmpty(),
                        pluginUrgency = pluginAmbient?.signal?.urgency ?: 0f,
                        pluginCalmCompleted = pluginAmbient?.signal?.calmCompleted == true,
                        ringerMode = ringerMode,
                    ),
                )
            } else if (background != null && config.theme.background.startsWith("#")) {
                VolnaFixedDesignerBackdrop(baseColor = background)
            }
            // Elegantly dissolve Home icons/clock/text while Onboarding is open so Onboarding floats
            // crystal-clear over pure text-free Living Aurora with zero background text bleed-through!
            val sharedHomePullState = rememberVolnaSearchPullState()
            val liveSearchPullProg01 = if (!sharedHomePullState.isQuickActionSession) {
                sharedHomePullState.progress.coerceIn(0f, 1f)
            } else {
                0f
            }
            val isSearchPullingNow = !sharedHomePullState.isQuickActionSession && sharedHomePullState.progress > 0.012f

            // Unified 120Hz Critically-Damped Master Search Continuum:
            // Governs Home recession, Home blur, Search scrim, and Search content fade from ONE monotonic curve
            // with zero Frame-0 reset spikes and zero premature unmount cuts!
            val searchOpenAnim = remember { androidx.compose.animation.core.Animatable(if (drawerOpen) 1f else 0f) }
            var searchDismissPullProgress by remember { mutableFloatStateOf(0f) }
            var keepSearchMountedForExit by remember { mutableStateOf(drawerOpen) }
            val lastLivePullHolder = remember { floatArrayOf(0f) }

            if (!drawerOpen && liveSearchPullProg01 > 0.01f) {
                lastLivePullHolder[0] = liveSearchPullProg01
            } else if (!drawerOpen && !keepSearchMountedForExit && liveSearchPullProg01 <= 0.004f) {
                lastLivePullHolder[0] = 0f
            }

            LaunchedEffect(drawerOpen) {
                if (drawerOpen) {
                    keepSearchMountedForExit = true
                    searchDismissPullProgress = 0f
                    val startFrom = maxOf(searchOpenAnim.value, lastLivePullHolder[0]).coerceIn(0f, 1f)
                    lastLivePullHolder[0] = 0f
                    if (kotlin.math.abs(searchOpenAnim.value - startFrom) > 0.002f) {
                        searchOpenAnim.snapTo(startFrom)
                    }
                    searchOpenAnim.animateTo(
                        targetValue = 1f,
                        animationSpec = waveSpring(dampingRatio = 1.0f, stiffness = 480f),
                    )
                } else {
                    lastLivePullHolder[0] = 0f
                    val currentEffective = (
                        searchOpenAnim.value * (1f - 0.58f * searchDismissPullProgress.coerceIn(0f, 1f))
                    ).coerceIn(0f, 1f)
                    // Snap searchOpenAnim AND clear searchDismissPullProgress atomically in the exact same frame!
                    searchOpenAnim.snapTo(currentEffective)
                    searchDismissPullProgress = 0f
                    if (currentEffective > 0.004f) {
                        keepSearchMountedForExit = true
                        searchOpenAnim.animateTo(
                            targetValue = 0f,
                            animationSpec = waveSpring(dampingRatio = 1.0f, stiffness = 520f),
                        )
                    }
                    keepSearchMountedForExit = false
                }
            }

            val rawSearchAnimFrac = if (drawerOpen) {
                maxOf(searchOpenAnim.value, lastLivePullHolder[0])
            } else {
                searchOpenAnim.value
            }
            val dismissAtten = 1f - 0.58f * searchDismissPullProgress.coerceIn(0f, 1f)
            val combinedSearchBackdropFrac = if (drawerOpen || keepSearchMountedForExit) {
                (rawSearchAnimFrac * dismissAtten).coerceIn(0f, 1f)
            } else {
                liveSearchPullProg01.coerceIn(0f, 1f)
            }

            val homeSearchParallaxPx by animateFloatAsState(
                targetValue = if (!drawerOpen && !sharedHomePullState.isQuickActionSession) {
                    (sharedHomePullState.signedOffsetPx * 0.10f).coerceIn(-34f, 34f)
                } else {
                    0f
                },
                animationSpec = waveSpring(dampingRatio = 1.0f, stiffness = 560f),
                label = "homeSearchParallax",
            )

            val onboardingAlpha by animateFloatAsState(
                targetValue = if (showOnboarding) 0f else 1f,
                animationSpec = waveSpring(stiffness = 540f),
                label = "onboardingHomeAlpha",
            )
            val homeForegroundAlpha = (onboardingAlpha * (1f - 0.56f * combinedSearchBackdropFrac)).coerceIn(0f, 1f)
            val homeForegroundScale = if (showOnboarding) {
                0.96f
            } else {
                (1f - 0.044f * combinedSearchBackdropFrac).coerceIn(0.94f, 1f)
            }
            val homeSearchBlurDp = (16f * combinedSearchBackdropFrac).dp

            val showSystemWallpaperRestoreBanner = waveStateLoaded &&
                VolnaAuroraLiveWallpaperService.shouldShowSystemWallpaperRestoreBanner(
                    onboardingCompleted = !showOnboarding,
                    preferred = waveState.volnaSystemWallpaperPreferred,
                    isActiveSystemWallpaper = isSystemWallpaperActive,
                    themeBackground = config.theme.background,
                )
            val restoreSystemWallpaper: () -> Unit = {
                VolnaAuroraLiveWallpaperService.launchApplySystemWallpaper(context)
            }
            val dismissSystemWallpaperRestoreBanner: () -> Unit = {
                HapticsEngine.stage1Snap(context)
                VolnaAuroraLiveWallpaperService.writeDevicePreferredFlag(context, false)
                WaveStateRepository.update(context) { it.copy(volnaSystemWallpaperPreferred = false) }
            }

            if (homeForegroundAlpha > 0.005f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = homeForegroundAlpha
                            scaleX = homeForegroundScale
                            scaleY = homeForegroundScale
                            translationY = homeSearchParallaxPx
                        }
                        .then(if (homeSearchBlurDp > 0.15.dp) Modifier.blur(homeSearchBlurDp) else Modifier),
                ) {
            when (config.home.style) {
                "wave" -> {
                    WaveHome(
                        config = config,
                        configProblems = configProblems,
                        allApps = apps,
                        visibleApps = visibleApps,
                        waveState = waveState,
                        activeProfileName = activeProfile?.name,
                        activeProfileFavoritesOverride = activeProfile?.favoritesOverride,
                        activeMindfulPkgs = activeMindfulPkgs,
                        hiddenPackages = hiddenPackages,
                        editingDeck = editingDeck,
                        onEditingDeckChange = { editingDeck = it },
                        autoPickSlotId = autoPickSlotId,
                        onConsumeAutoPickSlot = { autoPickSlotId = null },
                        onAddNewWidget = addNewHomeWidget,
                        anyModalOpen = anyModalOpen,
                        searchOpen = drawerOpen,
                        onOpenSearch = openUniversalSearch,
                        onOpenSettings = openSettingsAt,
                        onLongPressApp = { contextApp = it },
                        onOpenPopupWidget = { title, binding -> activePopupWidget = title to binding },
                        homePresses = homePresses,
                        isDefaultLauncher = isDefaultLauncher,
                        audioReflexFlow = audioReflex.activeReflex,
                        onDismissAudioReflex = { audioReflex.dismiss() },
                        now = now,
                        sharedPullState = sharedHomePullState,
                        showWallpaperRestoreBanner = showSystemWallpaperRestoreBanner,
                        onRestoreSystemWallpaper = restoreSystemWallpaper,
                        onDismissWallpaperRestoreBanner = dismissSystemWallpaperRestoreBanner,
                        onManageFavorites = { managingFavoritesQuick = true },
                    )
                }

                "glass" -> {
                    GlassHome(
                        config = config,
                        configProblems = configProblems,
                        allApps = apps,
                        waveState = waveState,
                        activeProfileName = activeProfile?.name,
                        activeProfileFavoritesOverride = activeProfile?.favoritesOverride,
                        editingDeck = editingDeck,
                        onEditingDeckChange = { editingDeck = it },
                        autoPickSlotId = autoPickSlotId,
                        onConsumeAutoPickSlot = { autoPickSlotId = null },
                        onAddNewWidget = addNewHomeWidget,
                        anyModalOpen = anyModalOpen,
                        searchOpen = drawerOpen,
                        onOpenSearch = { openUniversalSearch("") },
                        onOpenSettings = openSettingsAt,
                        onLongPressApp = {
                            contextRemoveLabel = null
                            contextRemoveAction = null
                            contextApp = it
                        },
                        onLongPressAppWithRemove = { targetApp, removeLabel, removeFn ->
                            contextRemoveLabel = removeLabel
                            contextRemoveAction = removeFn
                            contextApp = targetApp
                        },
                        homePresses = homePresses,
                        isDefaultLauncher = isDefaultLauncher,
                        onQuickSetColumns = quickSetColumns,
                        onQuickToggleLabels = quickToggleLabels,
                        sharedPullState = sharedHomePullState,
                        showWallpaperRestoreBanner = showSystemWallpaperRestoreBanner,
                        onRestoreSystemWallpaper = restoreSystemWallpaper,
                        onDismissWallpaperRestoreBanner = dismissSystemWallpaperRestoreBanner,
                    )
                }

                else -> {
                    CompactFlagshipHome(
                        config = config,
                        configProblems = configProblems,
                        allApps = apps,
                        visibleApps = visibleApps,
                        waveState = waveState,
                        activeProfileName = activeProfile?.name,
                        activeProfileFavoritesOverride = activeProfile?.favoritesOverride,
                        editingDeck = editingDeck,
                        onEditingDeckChange = { editingDeck = it },
                        autoPickSlotId = autoPickSlotId,
                        onConsumeAutoPickSlot = { autoPickSlotId = null },
                        onAddNewWidget = addNewHomeWidget,
                        anyModalOpen = anyModalOpen,
                        searchOpen = drawerOpen,
                        onOpenSearch = { openUniversalSearch("") },
                        onOpenSettings = openSettingsAt,
                        onLongPressApp = { contextApp = it },
                        audioReflexFlow = audioReflex.activeReflex,
                        onDismissAudioReflex = { audioReflex.dismiss() },
                        homePresses = homePresses,
                        isDefaultLauncher = isDefaultLauncher,
                        sharedPullState = sharedHomePullState,
                        showWallpaperRestoreBanner = showSystemWallpaperRestoreBanner,
                        onRestoreSystemWallpaper = restoreSystemWallpaper,
                        onDismissWallpaperRestoreBanner = dismissSystemWallpaperRestoreBanner,
                        onManageFavorites = { managingFavoritesQuick = true },
                    )
                }
            }

            }
            }

            activePopupWidget?.let { (title, binding) ->
                WavePopupWidgetModal(
                    title = title,
                    binding = binding,
                    accent = accent,
                    onDismiss = { activePopupWidget = null },
                )
            }

            // ONE Single Unified Universal Search Overlay & Persistent Specular Live-Glass Search Bar
            // across ALL THREE launcher modes (`Волна Pro`, `Стекло`, `Компактный`) — staying continuously
            // mounted from the first millimeter of Pull-to-Search through finger release, keyboard rise,
            // live typing/dictation, and swipe-down dismissal with ZERO bar swap or screen cut!
            val pullRestBottomClearanceDp = when {
                posture.isFloatingCommandSearch -> 76.dp
                config.home.style == "glass" -> 104.dp
                (posture.isLargeScreen && waveState.foldable.showTabletTaskbarDock && posture.heightDp >= 520) ||
                    waveState.ergonomics.showBottomSearchBar ||
                    waveState.recentApps.isNotEmpty() -> 68.dp
                else -> 24.dp
            }
            if (drawerOpen || isSearchPullingNow || keepSearchMountedForExit) {
                WaveUniversalSearchOverlay(
                    preIndexedApps = preIndexedApps,
                    preIndexedShortcuts = preIndexedShortcuts,
                    preIndexedContacts = preIndexedContacts,
                    contactsPermissionGranted = contactsPermGranted,
                    onContactsPermissionChanged = { granted ->
                        contactsPermGranted = granted || ContactResolver.hasContactsPermission(context)
                        if (contactsPermGranted) contactsChangeEpoch++
                    },
                    appsByPackage = appsByPackage,
                    recentlyOpenedApps = recentlyOpenedForSearch,
                    newlyInstalledApps = newlyInstalledForSearch,
                    recentSearches = waveState.recentSearches,
                    allApps = apps,
                    customNames = waveState.customNames,
                    config = config,
                    accent = accent,
                    isOpen = drawerOpen,
                    masterBackdropProgress = combinedSearchBackdropFrac,
                    pullState = sharedHomePullState,
                    pullRestBottomClearanceDp = pullRestBottomClearanceDp,
                    installedStores = installedStores,
                    isIndexingApps = isSearchIndexing,
                    gigaModelUrl = waveState.gigaModelUrl,
                    initialQuery = debugSearchQuery ?: searchInitialQuery,
                    onLongPressApp = { contextApp = it },
                    onOpenSettings = { openSettingsAt(2) },
                    onDismissPullProgress = { searchDismissPullProgress = it },
                    onDismiss = { onDrawerOpenChange(false) },
                )
            }

            contextApp?.let { targetApp ->
                WaveAppContextSheet(
                    app = targetApp,
                    waveState = waveState,
                    configFavorites = config.home.favorites,
                    allApps = apps,
                    allowUninstall = config.home.allowUninstall,
                    accent = accent,
                    removeShortcutLabel = contextRemoveLabel,
                    onRemoveShortcut = contextRemoveAction,
                    onOpenFavoritesManager = {
                        contextApp = null
                        contextRemoveLabel = null
                        contextRemoveAction = null
                        managingFavoritesQuick = true
                    },
                    onDismiss = {
                        contextApp = null
                        contextRemoveLabel = null
                        contextRemoveAction = null
                    },
                    onOpenPopupAfterBind = { title, binding ->
                        activePopupWidget = title to binding
                    },
                )
            }

            if (managingFavoritesQuick) {
                studio.alot.volna.launcher.home.wave.VolnaFavoritesOrderDialog(
                    allApps = apps,
                    waveState = waveState,
                    configFavorites = config.home.favorites,
                    accent = accent,
                    onSaveConfigFavorites = { updatedFavs ->
                        val nextCfg = baseConfig.copy(home = baseConfig.home.copy(favorites = updatedFavs))
                        controls.onSaveSettings(PhoneSettings.changes(baseConfig, nextCfg), controls.pickedProfile)
                    },
                    onDismiss = { managingFavoritesQuick = false },
                )
            }

            waiting?.let { app ->
                FocusPause(
                    app,
                    seconds = focus.pauses[app.packageName] ?: 5,
                    onOpen = {
                        OpenGate.waiting.value = null
                        openApp(context, app, now = true)
                    },
                    onCancel = { OpenGate.waiting.value = null },
                )
            }

            globalRestrictedGuide?.let { target ->
                WaveRestrictedSettingsDialog(
                    target = target,
                    accent = accent,
                    onDismiss = { SystemGestureExecutor.dismissRestrictedSettingsGuide() },
                )
            }

            AnimatedVisibility(
                visible = showOnboarding,
                enter = fadeIn(waveSpring()),
                exit = fadeOut(waveSpring()),
            ) {
                VolnaOnboardingOverlay(
                    baseConfig = baseConfig,
                    controls = controls,
                    allApps = apps,
                    waveState = waveState,
                    isDefaultLauncher = isDefaultLauncher,
                    accent = accent,
                    onFinish = {},
                )
            }
        }

        addingDeckWidgetOptions?.let { pickerOptions ->
            WidgetPicker(
                options = pickerOptions,
                onDismiss = { addingDeckWidgetOptions = null },
                onPick = { pickedInfo ->
                    addingDeckWidgetOptions = null
                    beginRootDeckWidgetBind(pickedInfo)
                },
                onPickProtocolWidget = { grantKey, cardId ->
                    addingDeckWidgetOptions = null
                    val newProtocolSlotId = "volna_${System.currentTimeMillis()}"
                    VolnaPluginHost.addProtocolWidgetToDeck(
                        context = context,
                        slotIdToBind = newProtocolSlotId,
                        grantKey = grantKey,
                        cardId = cardId,
                    )
                    autoPickSlotId = newProtocolSlotId
                },
            )
        }

        if (customizing) {
            WaveSettingsSheet(
                baseConfig = baseConfig,
                controls = controls,
                allApps = apps,
                waveState = waveState,
                accent = accent,
                initialCategory = settingsCategory,
                liveBatteryPercent = batteryPercent,
                liveIsCharging = isCharging,
                onAddWidgetToHome = addNewHomeWidget,
                onReplayOnboarding = {
                    customizing = false
                    WaveStateRepository.update(context) {
                        it.copy(onboardingCompleted = false, onboardingStep = 0)
                    }
                },
                onDismiss = { customizing = false },
            )
        }
    }
}

@Composable
fun VolnaSystemWallpaperRestoreBanner(
    visible: Boolean,
    accent: Color,
    onActivate: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!visible) return
    val primaryText = adaptivePrimaryTextColor()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .specularGlass(RoundedCornerShape(18.dp), accentTint = accent, fillAlpha = 0.68f, cornerRadiusDp = 18.dp)
            .clickable { onActivate() }
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("restore-system-wallpaper-banner"),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f))
                .border(0.8.dp, accent.copy(alpha = 0.36f), CircleShape),
        ) {
            SparkleAiGlyph(size = 14.dp, color = accent)
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = stringResource(R.string.wallpaper_restore_banner_title),
                color = primaryText,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = stringResource(R.string.wallpaper_restore_banner_sub),
                color = MutedFrostText,
                fontSize = 11.sp,
                lineHeight = 14.sp,
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = 0.22f))
                .border(1.dp, accent.copy(alpha = 0.46f), RoundedCornerShape(12.dp))
                .clickable { onActivate() }
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .testTag("restore-system-wallpaper-btn"),
        ) {
            Text(
                text = stringResource(R.string.wallpaper_restore_banner_btn),
                color = accent,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .clickable { onDismiss() }
                .testTag("dismiss-system-wallpaper-banner"),
        ) {
            CloseGlyph(size = 9.dp, color = MutedFrostText)
        }
    }
}

@Composable
fun DefaultPrompt(config: LauncherConfig, isDefaultLauncher: Boolean) {
    if (isDefaultLauncher || !config.home.showDefaultPrompt) return
    val context = LocalContext.current
    Box(Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
        VolnaGlassPillButton(
            text = stringResource(R.string.home_set_default, config.name),
            prominent = true,
            modifier = Modifier.testTag("set-default"),
            onClick = { context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) },
        )
    }
}

@Composable
fun NotificationDotsPrompt(config: LauncherConfig) {
    if (!config.home.notificationDots) return
    val context = LocalContext.current
    val connected by LauncherNotificationHub.connected.collectAsState()
    val allowed = remember(connected) { connected || LauncherNotificationHub.isListenerAllowed(context) }
    if (allowed) return
    Box(Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
        VolnaGlassPillButton(
            text = stringResource(R.string.home_allow_dots, config.name),
            prominent = true,
            modifier = Modifier.testTag("allow-notification-dots"),
            onClick = {
                runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                    .onFailure { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
            },
        )
    }
}

/**
 * Flagship "Компактный" (`simple`) mode elevated to full Wave Pro parity:
 * - Crisp top clock + profile chip + 1-tap Widget & Settings buttons + multi-widget carousel/stack.
 * - Live smart pills (Now Playing, Audio Reflex, Clipboard phone/URL detector, Sticky Notes).
 * - Multi-column Specular Glass Favorites & Folders grid honoring `columns`, `iconSize`, `showLabels`, custom names, and custom icons.
 * - Long-press empty space opens `WaveHomeQuickMenuDialog` (`+ Добавить виджет`, `Настроить виджеты`, `Настройки лаунчера`).
 */
@Composable
private fun CompactFlagshipHome(
    config: LauncherConfig,
    configProblems: List<String>,
    allApps: List<AppEntry>,
    visibleApps: List<AppEntry>,
    waveState: WaveLauncherState,
    activeProfileName: String?,
    activeProfileFavoritesOverride: List<String>?,
    editingDeck: Boolean,
    onEditingDeckChange: (Boolean) -> Unit,
    autoPickSlotId: String?,
    onConsumeAutoPickSlot: () -> Unit,
    onAddNewWidget: () -> Unit,
    anyModalOpen: Boolean,
    searchOpen: Boolean,
    onOpenSearch: () -> Unit,
    onOpenSettings: (Int) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    audioReflexFlow: StateFlow<AudioReflexState?>,
    onDismissAudioReflex: () -> Unit,
    homePresses: Int,
    isDefaultLauncher: Boolean,
    sharedPullState: VolnaSearchPullState? = null,
    showWallpaperRestoreBanner: Boolean = false,
    onRestoreSystemWallpaper: () -> Unit = {},
    onDismissWallpaperRestoreBanner: () -> Unit = {},
    onManageFavorites: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val posture = LocalVolnaPosture.current
    val effectiveColumns = remember(posture.kind, config.home.columns) {
        posture.recommendedGridColumns(config.home.columns)
    }
    val accent = MaterialTheme.colorScheme.primary
    val nowPlaying by LauncherNotificationHub.nowPlaying.collectAsState()
    val rawCompactNotifs by LauncherNotificationHub.byPackage.collectAsState()
    val compactSpamPartition = rememberVolnaPartitionedNotifications(rawCompactNotifs, waveState)
    val notificationsByPkg = compactSpamPartition.visibleByPkg
    var compactDetoxOpen by remember { mutableStateOf(false) }
    val legacyDots = LocalNotificationDots.current
    val clipboardInsight by ClipboardAnalyzer.activeInsight.collectAsState()
    val audioReflex by audioReflexFlow.collectAsState()

    var quickMenuOpen by remember { mutableStateOf(false) }

    LaunchedEffect(homePresses) {
        if (homePresses > 0) quickMenuOpen = false
    }

    BackHandler(enabled = quickMenuOpen || editingDeck) {
        when {
            quickMenuOpen -> quickMenuOpen = false
            editingDeck -> onEditingDeckChange(false)
        }
    }

    val topAudioApps = remember(visibleApps, waveState.recentApps) {
        AudioReflexController.topInstalledAudioApps(visibleApps, waveState.recentApps)
    }

    val effectiveFavorites = remember(
        config,
        waveState.favorites,
        waveState.favoritesCustomized,
        activeProfileFavoritesOverride,
        visibleApps,
        allApps,
    ) {
        val basePkgs = resolveEffectiveWaveFavoritePackages(
            waveState = waveState,
            configFavorites = config.home.favorites,
            activeProfileFavoritesOverride = activeProfileFavoritesOverride,
        )
        val resolved = basePkgs.filter { it !in config.hiddenNow }
            .mapNotNull { pkg -> visibleApps.firstOrNull { it.packageName == pkg } ?: allApps.firstOrNull { it.packageName == pkg } }
        if (resolved.isEmpty() && !waveState.favoritesCustomized && activeProfileFavoritesOverride.isNullOrEmpty()) {
            visibleApps.take(effectiveColumns * 2)
        } else {
            resolved
        }
    }

    var alphabetPopupOpen by remember { mutableStateOf(false) }
    val alphabetBuckets = remember(visibleApps, waveState.customNames) {
        buildAlphabetBuckets(visibleApps, waveState.customNames)
    }
    val gesturesEnabled = !anyModalOpen && !editingDeck && !quickMenuOpen && !alphabetPopupOpen
    val legacyGestures = LocalHomeGestures.current
    val activeDoubleTap = remember(waveState.gestures.doubleTap, config.gestures.doubleTap) {
        resolveEffectiveDoubleTapAction(waveState.gestures.doubleTap, config.gestures.doubleTap)
    }

    fun executeCompactDoubleTap() {
        when {
            activeDoubleTap == "notifications" -> SystemGestureExecutor.expandNotificationShade(context)
            activeDoubleTap == "quick_settings" -> SystemGestureExecutor.expandQuickSettings(context)
            activeDoubleTap == "lock" -> SystemGestureExecutor.lockScreen(context)
            activeDoubleTap == "search" || activeDoubleTap == "drawer" -> {
                HapticsEngine.stage1Snap(context)
                onOpenSearch()
            }
            activeDoubleTap == "customize" -> {
                HapticsEngine.stage1Snap(context)
                onOpenSettings(0)
            }
            activeDoubleTap != "none" && legacyGestures.has("doubleTap") -> {
                HapticsEngine.stage1Snap(context)
                legacyGestures.perform("doubleTap")
            }
        }
    }

    val density = LocalDensity.current
    val statusBarTopDp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottomDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val topBlurZoneDp = (if (statusBarTopDp > 4.dp) statusBarTopDp else 28.dp) + 24.dp
    val topRampPx = with(density) { 40.dp.toPx() }
    val bottomRampPx = with(density) { 36.dp.toPx() }
    val compactScroll = rememberScrollState()
    val hasPinnedCompactBottom = (posture.isLargeScreen && waveState.foldable.showTabletTaskbarDock && posture.heightDp >= 520) ||
        waveState.ergonomics.showBottomSearchBar ||
        config.home.drawerButton == "button"

    val compactSearchPull = sharedPullState ?: rememberVolnaSearchPullState()
    val compactSwipeDown = remember(waveState.gestures.swipeDown, config.gestures.swipeDown) {
        waveState.gestures.swipeDown.takeIf { it.isNotBlank() && it != "none" }
            ?: config.gestures.swipeDown.takeIf { it.isNotBlank() && it != "none" }
            ?: "none"
    }
    val compactSwipeUp = remember(waveState.gestures.swipeUp, config.home.swipeUpOpensDrawer) {
        when {
            waveState.gestures.swipeUp.isNotBlank() && waveState.gestures.swipeUp != "none" -> waveState.gestures.swipeUp
            config.home.swipeUpOpensDrawer -> "search"
            else -> "none"
        }
    }
    val compactDownIsSearch = compactSwipeDown == "search" || compactSwipeDown == "drawer"
    val compactUpIsSearch = compactSwipeUp == "search" || compactSwipeUp == "drawer"

    fun runCompactVerticalAction(action: String) {
        when {
            action == "notifications" -> SystemGestureExecutor.expandNotificationShade(context)
            action == "quick_settings" -> SystemGestureExecutor.expandQuickSettings(context)
            action == "lock" -> SystemGestureExecutor.lockScreen(context)
            action == "search" || action == "drawer" -> {
                HapticsEngine.stage1Snap(context)
                onOpenSearch()
            }
            action == "customize" -> {
                HapticsEngine.stage1Snap(context)
                onOpenSettings(0)
            }
            action != "none" && legacyGestures.has("swipeDown") -> legacyGestures.perform("swipeDown")
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .volnaInteractiveSearchPull(
                pullState = compactSearchPull,
                enabled = gesturesEnabled,
                downActionId = when {
                    compactSwipeDown != "none" -> compactSwipeDown
                    legacyGestures.has("swipeDown") -> "notifications"
                    else -> "none"
                },
                upActionId = compactSwipeUp,
                onTriggerAction = { triggeredAction ->
                    if (compactSwipeDown == "none" && triggeredAction == "notifications" && legacyGestures.has("swipeDown")) {
                        legacyGestures.perform("swipeDown")
                    } else {
                        runCompactVerticalAction(triggeredAction)
                    }
                },
            )
            .then(if (searchOpen) Modifier.clearAndSetSemantics {} else Modifier)
            .testTag("launcher-home")
            .compactHomeGestures(
                config = config,
                waveState = waveState,
                enabled = gesturesEnabled,
                onLongPressEmpty = {
                    if (!VolnaPullGestureGuard.isSuppressed()) {
                        HapticsEngine.stage1Snap(context)
                        quickMenuOpen = true
                    }
                },
                onOpenDrawer = onOpenSearch,
            ),
    ) {
    val compactStartPad = if (waveState.ergonomics.leftHanded) 42.dp else 14.dp
    val compactEndPad = if (waveState.ergonomics.leftHanded) 14.dp else 42.dp
    val maxCompactIconDp = when {
        effectiveColumns >= 6 -> 42
        effectiveColumns == 5 -> 46
        effectiveColumns == 4 -> 52
        else -> 58
    }
    val effectiveCompactIconSize = config.home.iconSize.coerceIn(36, maxCompactIconDp)

    val compactBlurTable = studio.alot.volna.launcher.theme.rememberQuantizedBlurEffectTable(maxBlurDp = 14)
    val compactAlphabetBlur by animateDpAsState(
        targetValue = if (alphabetPopupOpen) 14.dp else 0.dp,
        animationSpec = waveSpring(dampingRatio = 1.0f, stiffness = 520f),
        label = "compactAlphabetBlur",
    )
    val compactAlphabetRecede by animateFloatAsState(
        targetValue = if (alphabetPopupOpen) 1f else 0f,
        animationSpec = waveSpring(dampingRatio = 1.0f, stiffness = 500f),
        label = "compactAlphabetRecede",
    )

    val compactPullProg01 = compactSearchPull.progress.coerceIn(0f, 1f)
    val compactQaPullProg01 = if (compactSearchPull.isQuickActionSession) compactPullProg01 else 0f

    Column(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                val rec = maxOf(compactAlphabetRecede, compactQaPullProg01 * 0.68f)
                val sc = 1f - 0.068f * rec
                scaleX = sc
                scaleY = sc
                alpha = 1f - 0.16f * rec
                val dir = if (waveState.ergonomics.leftHanded) 1f else -1f
                val pullShift = if (compactSearchPull.isQuickActionSession) {
                    (compactSearchPull.signedOffsetPx * 0.14f).coerceIn(-18.dp.toPx(), 18.dp.toPx())
                } else {
                    0f
                }
                translationX = dir * 12.dp.toPx() * compactAlphabetRecede
                translationY = 4.dp.toPx() * compactAlphabetRecede + pullShift
                cameraDistance = 16f * this.density
                rotationY = -dir * 2.4f * compactAlphabetRecede
                rotationX = 1.6f * compactQaPullProg01
                val totalBlurDp = compactAlphabetBlur.value + (10f * compactQaPullProg01)
                renderEffect = studio.alot.volna.launcher.theme.resolveQuantizedBlurEffect(compactBlurTable, totalBlurDp)
            }
            .padding(start = compactStartPad, end = compactEndPad),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BoxWithConstraints(Modifier.weight(1f).widthIn(max = 980.dp).fillMaxWidth()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .volnaProgressiveSafeAreaBlur(
                        topBlurZoneDp = topBlurZoneDp,
                        topStrength = { compactScroll.topSafeBlurStrength(topRampPx) },
                        bottomBlurZoneDp = if (hasPinnedCompactBottom) 18.dp else (navBarBottomDp + 22.dp),
                        bottomStrength = { compactScroll.bottomSafeBlurStrength(bottomRampPx) },
                    )
                    .verticalScroll(compactScroll, enabled = gesturesEnabled)
                    .heightIn(min = maxHeight)
                    .padding(top = statusBarTopDp + 8.dp, bottom = if (hasPinnedCompactBottom) 4.dp else (navBarBottomDp + 12.dp)),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                configProblems.forEach { Text("launcher.json: $it", color = Color(0xFFFF8A80), modifier = Modifier.padding(top = 4.dp)) }
                DefaultPrompt(config, isDefaultLauncher)
                NotificationDotsPrompt(config)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    VolnaSystemWallpaperRestoreBanner(
                        visible = showWallpaperRestoreBanner,
                        accent = accent,
                        onActivate = onRestoreSystemWallpaper,
                        onDismiss = onDismissWallpaperRestoreBanner,
                    )
                    WaveTopWidgetDeck(
                        config = config,
                        waveState = waveState,
                        activeProfileName = activeProfileName,
                        editingDeck = editingDeck,
                        onEditingDeckChange = onEditingDeckChange,
                        autoPickSlotId = autoPickSlotId,
                        onConsumeAutoPickSlot = onConsumeAutoPickSlot,
                        onAddNewWidget = onAddNewWidget,
                        onOpenSearch = onOpenSearch,
                        onOpenSettings = { onOpenSettings(0) },
                        onOpenFocusSettings = { onOpenSettings(4) },
                        onDoubleTapEmpty = if (gesturesEnabled && activeDoubleTap != "none") {
                            { executeCompactDoubleTap() }
                        } else {
                            null
                        },
                    )
                    WaveLiveActivitiesHub(waveState = waveState, nowPlaying = nowPlaying, accent = accent, allApps = visibleApps)
                    WaveAudioReflexPill(
                        reflex = audioReflex,
                        audioApps = topAudioApps,
                        accent = accent,
                        onDismiss = onDismissAudioReflex,
                    )
                    WaveClipboardPill(insight = clipboardInsight, accent = accent, onOpenClipboardSettings = { onOpenSettings(2) })
                    WaveStickyPinsStrip(pins = waveState.stickyPins, accent = accent)
                    if (compactDetoxOpen) {
                        val compactDialogReport = remember(
                            rawCompactNotifs,
                            waveState.calmOverloadDigestEnabled,
                            waveState.priorityNotificationChannels,
                        ) {
                            NotificationOverloadAnalyzer.analyze(
                                activeByPkg = rawCompactNotifs,
                                calmDigestEnabled = waveState.calmOverloadDigestEnabled,
                                priorityChannels = waveState.priorityNotificationChannels,
                            )
                        }
                        VolnaNotificationDetoxDialog(
                            report = compactDialogReport,
                            allApps = allApps,
                            waveState = waveState,
                            accent = accent,
                            onDismiss = { compactDetoxOpen = false },
                        )
                    }
                    if (waveState.showHomeNotificationsPanel) {
                        VolnaAutoSpamPromptBanner(
                            candidate = compactSpamPartition.autoPromptCandidate,
                            allApps = allApps,
                            customNames = waveState.customNames,
                            accent = accent,
                        )
                        VolnaSpamFilterCapsule(
                            spamItems = compactSpamPartition.allSpamItems,
                            allApps = allApps,
                            customNames = waveState.customNames,
                            accent = accent,
                            onOpenSettings = { compactDetoxOpen = true },
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                val mergedCompactFolders = remember(visibleApps, config, waveState.inlineFolders, waveState.compactCollapsedConfigFolders) {
                    buildMergedCompactFolders(visibleApps, config, waveState)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .specularGlass(
                            RoundedCornerShape(24.dp),
                            accentTint = accent,
                            fillAlpha = 0.44f,
                            cornerRadiusDp = 24.dp,
                        )
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                ) {
                    CompactBentoHomeGrid(
                        favorites = effectiveFavorites,
                        compactFolders = mergedCompactFolders,
                        columns = effectiveColumns,
                        iconSizeDp = effectiveCompactIconSize,
                        config = config,
                        accent = accent,
                        onLongPressApp = onLongPressApp,
                    )
                }

                // KDE Connect Bridge Card ALWAYS AT THE VERY BOTTOM in Compact mode too!
                val compactConnectedBridge by LauncherNotificationHub.connectedDeviceBridge.collectAsState()
                val activeCompactBridge = compactConnectedBridge?.takeIf {
                    it.packageName !in waveState.mutedBottomNotificationPackages &&
                        (it.sendFilesIntent != null || it.sendClipboardIntent != null)
                }
                if (activeCompactBridge != null) {
                    val bridgeApp = allApps.firstOrNull { it.packageName == activeCompactBridge.packageName }
                    if (bridgeApp != null) {
                        Spacer(Modifier.height(10.dp))
                        WaveKdeConnectBottomBridgeCard(
                            app = bridgeApp,
                            displayLabel = waveState.customNames[bridgeApp.packageName] ?: bridgeApp.label,
                            bridge = activeCompactBridge,
                            iconSizeDp = config.home.iconSize,
                            accent = accent,
                            onHideFromBottom = {
                                WaveStateRepository.update(context) { st ->
                                    st.copy(mutedBottomNotificationPackages = st.mutedBottomNotificationPackages + bridgeApp.packageName)
                                }
                            },
                            onLongPressApp = onLongPressApp,
                        )
                    }
                }
            }
        }

        val recentDockApps = remember(waveState.recentApps, visibleApps, effectiveFavorites) {
            val favSet = effectiveFavorites.map { it.packageName }.toSet()
            waveState.recentApps.filter { it !in favSet }.mapNotNull { pkg -> visibleApps.firstOrNull { it.packageName == pkg } }.take(4)
        }
        if (posture.isLargeScreen && waveState.foldable.showTabletTaskbarDock && posture.heightDp >= 520) {
            Spacer(Modifier.height(8.dp))
            VolnaTabletTaskbarDock(
                pinnedApps = effectiveFavorites.take(5),
                recentApps = recentDockApps,
                notificationsByPkg = notificationsByPkg,
                legacyDots = legacyDots,
                accent = accent,
                onOpenSearch = onOpenSearch,
                onOpenSettings = { onOpenSettings(0) },
                onLongPressApp = onLongPressApp,
                allApps = visibleApps,
                modifier = Modifier.padding(bottom = navBarBottomDp + 8.dp),
            )
        } else if (waveState.ergonomics.showBottomSearchBar) {
            Spacer(Modifier.height(8.dp))
            Box(Modifier.padding(bottom = navBarBottomDp + 8.dp)) {
                WaveBottomSearchPill(
                    accent = accent,
                    onOpenSearch = onOpenSearch,
                    onOpenSettings = { onOpenSettings(0) },
                )
            }
        } else if (config.home.drawerButton == "button") {
            VolnaDialogPrimaryButton(
                text = stringResource(R.string.all_apps),
                accent = accent,
                onClick = onOpenSearch,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = navBarBottomDp + 8.dp),
            )
        }
    }

    VolnaStatusBarFrostCanopy(
        statusBarHeight = statusBarTopDp,
        accent = accent,
        strengthProvider = { compactScroll.topSafeBlurStrength(topRampPx) },
    )
    if (!hasPinnedCompactBottom) {
        VolnaNavBarFrostCanopy(
            navBarHeight = navBarBottomDp,
            accent = accent,
            strengthProvider = { compactScroll.bottomSafeBlurStrength(bottomRampPx) },
        )
    }

    WaveGaussianAlphabetRail(
        buckets = alphabetBuckets,
        edgeInsetDp = waveState.ergonomics.rightEdgeInsetDp,
        leftHanded = waveState.ergonomics.leftHanded,
        accent = accent,
        railAlpha = (1f - compactPullProg01 * 1.45f).coerceIn(0f, 1f),
        onPopupOpenChange = { alphabetPopupOpen = it },
        onLongPressApp = onLongPressApp,
    )

    VolnaSearchPullOverlay(
        pullState = compactSearchPull,
        accent = accent,
        bottomPadding = navBarBottomDp + if (hasPinnedCompactBottom) 64.dp else 14.dp,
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

@Composable
private fun Modifier.compactHomeGestures(
    config: LauncherConfig,
    waveState: WaveLauncherState,
    enabled: Boolean,
    onLongPressEmpty: () -> Unit,
    onOpenDrawer: () -> Unit,
): Modifier {
    if (!enabled) return this
    val context = LocalContext.current
    val gestures = LocalHomeGestures.current
    val sideways = gestures.has("swipeLeft") || gestures.has("swipeRight")

    val activeDoubleTap = resolveEffectiveDoubleTapAction(waveState.gestures.doubleTap, config.gestures.doubleTap)

    fun runWaveOrConfigGesture(action: String) {
        when {
            action == "notifications" -> SystemGestureExecutor.expandNotificationShade(context)
            action == "quick_settings" -> SystemGestureExecutor.expandQuickSettings(context)
            action == "lock" -> SystemGestureExecutor.lockScreen(context)
            action == "search" || action == "drawer" -> {
                HapticsEngine.stage1Snap(context)
                onOpenDrawer()
            }
            action != "none" && gestures.has("doubleTap") -> {
                HapticsEngine.stage1Snap(context)
                gestures.perform("doubleTap")
            }
        }
    }

    return this
        .pointerInput(activeDoubleTap, gestures) {
            detectTapGestures(
                onLongPress = { onLongPressEmpty() },
                onDoubleTap = if (activeDoubleTap != "none") {
                    { runWaveOrConfigGesture(activeDoubleTap) }
                } else {
                    null
                },
            )
        }
        .then(
            if (sideways) {
                Modifier.pointerInput(Unit) {
                    val distance = 64.dp.toPx()
                    var dragged = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { dragged = 0f },
                        onDragEnd = {
                            if (dragged > distance) gestures.perform("swipeRight") else if (dragged < -distance) gestures.perform("swipeLeft")
                        },
                    ) { _, amount -> dragged += amount }
                }
            } else {
                Modifier
            },
        )
}
