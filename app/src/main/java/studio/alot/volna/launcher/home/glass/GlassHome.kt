package studio.alot.volna.launcher.home.glass

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import studio.alot.volna.launcher.R
import studio.alot.volna.launcher.core.ActiveDownloadItem
import studio.alot.volna.launcher.core.ActiveNavigationState
import studio.alot.volna.launcher.core.ActiveRideOrDeliveryState
import studio.alot.volna.launcher.core.LiveNotificationTelemetry
import studio.alot.volna.launcher.core.PostCallWidgetMode
import studio.alot.volna.launcher.core.RecentPostCallWidgetState
import studio.alot.volna.launcher.core.AppEntry
import studio.alot.volna.launcher.core.ClipboardAnalyzer
import studio.alot.volna.launcher.core.ClipboardInsight
import studio.alot.volna.launcher.core.ConnectedDeviceBridgeState
import studio.alot.volna.launcher.core.DeckWidgetSlot
import studio.alot.volna.launcher.core.HapticsEngine
import studio.alot.volna.launcher.core.InlineNotificationItem
import studio.alot.volna.launcher.core.LauncherConfig
import studio.alot.volna.launcher.core.LauncherNotificationHub
import studio.alot.volna.launcher.core.NotificationOverloadAnalyzer
import studio.alot.volna.launcher.home.wave.SlidersVectorGlyph
import studio.alot.volna.launcher.home.wave.VolnaCalmNotificationDigestBar
import studio.alot.volna.launcher.core.rememberVolnaPartitionedNotifications
import studio.alot.volna.launcher.home.wave.VolnaAutoSpamPromptBanner
import studio.alot.volna.launcher.home.wave.VolnaNotificationDetoxDialog
import studio.alot.volna.launcher.home.wave.VolnaSpamFilterCapsule
import studio.alot.volna.launcher.core.LocalVolnaPosture
import studio.alot.volna.launcher.core.NotificationDots
import studio.alot.volna.launcher.core.VolnaPostureKind
import studio.alot.volna.launcher.home.wave.VolnaTabletTaskbarDock
import studio.alot.volna.launcher.home.wave.VolnaTabletopFlexDeskDeck
import kotlin.math.roundToInt
import studio.alot.volna.launcher.core.NowPlayingState
import studio.alot.volna.launcher.core.SmartAppCategorizer
import studio.alot.volna.launcher.core.SystemAppCapabilitySets
import studio.alot.volna.launcher.core.SystemGestureExecutor
import studio.alot.volna.launcher.core.WaveLauncherState
import studio.alot.volna.launcher.core.WaveStateRepository
import studio.alot.volna.launcher.core.openApp
import studio.alot.volna.launcher.core.rememberAppIcon
import studio.alot.volna.launcher.core.uninstallApp
import studio.alot.volna.launcher.home.DefaultPrompt
import studio.alot.volna.launcher.home.VolnaSystemWallpaperRestoreBanner
import studio.alot.volna.launcher.home.LocalHomeGestures
import studio.alot.volna.launcher.home.LocalOpenCustomize
import studio.alot.volna.launcher.home.NotificationDotsPrompt
import studio.alot.volna.launcher.home.visibleInDrawer
import studio.alot.volna.launcher.home.wave.ChevronRightGlyph
import studio.alot.volna.launcher.home.wave.DownloadArrowVectorGlyph
import studio.alot.volna.launcher.home.wave.TwoStageSwipeNotificationCard
import studio.alot.volna.launcher.home.wave.WaveClipboardPill
import studio.alot.volna.launcher.home.wave.WaveHomeQuickMenuDialog
import studio.alot.volna.launcher.home.wave.WaveKdeConnectBottomBridgeCard
import studio.alot.volna.launcher.home.wave.WaveLiveActivitiesHub
import studio.alot.volna.launcher.home.wave.WaveStickyPinsStrip
import studio.alot.volna.launcher.home.wave.WaveTopWidgetDeck
import studio.alot.volna.launcher.home.wave.buildAlphabetBuckets
import studio.alot.volna.launcher.home.wave.resolveEffectiveDoubleTapAction
import studio.alot.volna.launcher.home.wave.waveSpring
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.isActive
import studio.alot.volna.launcher.home.wave.VolnaPullGestureGuard
import studio.alot.volna.launcher.home.wave.VolnaSearchPullOverlay
import studio.alot.volna.launcher.home.wave.VolnaSearchPullState
import studio.alot.volna.launcher.home.wave.rememberVolnaSearchPullState
import studio.alot.volna.launcher.home.wave.volnaInteractiveSearchPull
import studio.alot.volna.launcher.plugins.VolnaPluginHost
import studio.alot.volna.launcher.plugins.VolnaProtocolDeckSlotView
import studio.alot.volna.launcher.theme.GlassFill
import studio.alot.volna.launcher.theme.MutedFrostText
import studio.alot.volna.launcher.theme.VolnaDialogHeader
import studio.alot.volna.launcher.theme.VolnaDialogSecondaryButton
import studio.alot.volna.launcher.theme.VolnaGlassDialog
import studio.alot.volna.launcher.theme.VolnaStatusBarFrostCanopy
import studio.alot.volna.launcher.theme.adaptivePrimaryTextColor
import studio.alot.volna.launcher.theme.bottomSafeBlurStrength
import studio.alot.volna.launcher.theme.glassSurface
import studio.alot.volna.launcher.theme.VolnaButtonTone
import studio.alot.volna.launcher.theme.VolnaGlassButton
import studio.alot.volna.launcher.theme.volnaTintedGlassSurface
import studio.alot.volna.launcher.theme.specularGlass
import studio.alot.volna.launcher.theme.topSafeBlurStrength
import studio.alot.volna.launcher.theme.volnaProgressiveSafeAreaBlur
import studio.alot.volna.launcher.widgets.AppWidgets
import studio.alot.volna.launcher.widgets.HostedAppWidgetSlot
import studio.alot.volna.launcher.widgets.PendingDeckBindRequest
import studio.alot.volna.launcher.widgets.WidgetAt
import studio.alot.volna.launcher.widgets.WidgetPicker
import studio.alot.volna.launcher.widgets.WidgetRegistry
import kotlin.math.abs

private val IndicatorHeight = 40.dp
private val DockHeight = 76.dp
private val DockBottomGap = 8.dp
private const val MAX_DOCK = 5

private data class MenuTarget(
    val app: AppEntry,
    val anchor: Rect,
    val sourcePagerPage: Int?,
    val sourceCellId: String?,
    val sourceFolderId: String? = null,
)

private data class FolderMenuTarget(
    val folder: GlassFolderItem,
    val anchor: Rect,
    val pagerPage: Int,
)

private data class OpenFolderModal(
    val pagerPage: Int,
    val folder: GlassFolderItem,
)

private data class CrossPageDragSnapshot(
    val itemId: String,
    val startPage: Int,
    val activePage: Int,
    val cellSnapshot: GlassDesktopCell?,
    val widgetSnapshot: GlassDesktopWidgetItem?,
    val slotWidthDp: Dp,
    val slotHeightDp: Dp,
    val iconSizeDp: Dp,
    val maxLabelWidthDp: Dp,
    val grabOffsetPx: Offset,
)

/**
 * Flagship "Стекло" (`glass`) True Multi-Desktop Architecture:
 * - **Screen 1 (Page 0 — Volna Smart Hub)**: Clock + 120Hz Ringer Switch (`Звук/Вибро/Тишина`) + Focus Profile +
 *   Widget Carousel/Stack + Dynamic Live Activities + Copyboard (URL Normal/Anon + KDE Connect PC Bridge) +
 *   **Interactive Active Notifications Hub** + Hub Favorite Shortcuts.
 * - **Screens 2..N (Rightward Customizable Workspaces)**: Seeded out of the box with **Smart Category Folders**
 *   (`Общение`, `Финансы`, `Карты и путь`, `Музыка и видео`, `Покупки и сервисы`, `ИИ и работа`, `Фото и медиа`, `Игры`, `Инструменты`).
 *   Users can freely **`+ Ярлык`**, **`+ Папка`** (create/edit/delete app groups), **`+ Виджет`** (place hosted Android &
 *   Volna Native widgets directly onto Screen 2, 3, ...), **`+ Экран`**, drag items across slots/pages, and **`Убрать с экрана`**.
 * - **Continuous 1-Swipe `[А–Я]` Alphabet Wave**: Touch `[А–Я]` and slide immediately across letters with 120Hz Gaussian
 *   wave physics & haptics (and optionally slide up onto any app icon and release to launch in 1 continuous gesture!).
 */
@Composable
fun GlassHome(
    config: LauncherConfig,
    configProblems: List<String>,
    allApps: List<AppEntry>,
    waveState: WaveLauncherState,
    activeProfileName: String?,
    activeProfileFavoritesOverride: List<String>? = null,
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
    onLongPressAppWithRemove: ((AppEntry, String?, (() -> Unit)?) -> Unit)? = null,
    homePresses: Int,
    isDefaultLauncher: Boolean,
    onQuickSetColumns: ((Int) -> Unit)? = null,
    onQuickToggleLabels: (() -> Unit)? = null,
    sharedPullState: VolnaSearchPullState? = null,
    showWallpaperRestoreBanner: Boolean = false,
    onRestoreSystemWallpaper: () -> Unit = {},
    onDismissWallpaperRestoreBanner: () -> Unit = {},
) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val density = LocalDensity.current
    val accent = MaterialTheme.colorScheme.primary
    val gestures = LocalHomeGestures.current
    val store = remember { GlassStore(context, config.home.favorites) }
    val apps = remember(allApps, config) { visibleInDrawer(allApps, config, "") }
    val byKey = remember(apps) { apps.associateBy { it.key } }
    val posture = LocalVolnaPosture.current
    val isTabletopFlex = posture.kind == VolnaPostureKind.TABLETOP_FLEX
    val isFoldBookSpread = !isTabletopFlex && posture.isBookSpreadEligible && waveState.foldable.glassFoldSpreadMode == "spread"
    val isUnfoldedPanoramic = !isTabletopFlex && posture.isBookSpreadEligible && waveState.foldable.glassFoldSpreadMode != "spread"
    val useFoldTaskbarDock = !isTabletopFlex && posture.isLargeScreen && waveState.foldable.showTabletTaskbarDock && posture.heightDp >= 520
    val columns = if (isFoldBookSpread) {
        config.home.columns.coerceIn(3, 5)
    } else {
        posture.recommendedGridColumns(config.home.columns)
    }
    val legacyDots by NotificationDots.packages.collectAsState()

    var dock by remember { mutableStateOf(emptyList<String>()) }
    var dockReady by remember { mutableStateOf(false) }
    var workspace by remember { mutableStateOf(store.loadWorkspace()) }
    var wiggling by remember { mutableStateOf(false) }
    var focusedResizeWidgetId by remember { mutableStateOf<String?>(null) }
    var lastTouchedLogicalPage by remember { mutableIntStateOf(0) }
    LaunchedEffect(wiggling) {
        if (!wiggling) focusedResizeWidgetId = null
    }
    var menu by remember { mutableStateOf<MenuTarget?>(null) }
    var folderMenu by remember { mutableStateOf<FolderMenuTarget?>(null) }
    var openFolder by remember { mutableStateOf<OpenFolderModal?>(null) }
    var notifCardSwiping by remember { mutableStateOf(false) }
    var quickMenuOpen by remember { mutableStateOf(false) }
    var goToFirstPage by remember { mutableIntStateOf(0) }

    // Workspace Picker / Editor Dialog States
    var addingShortcutsForPage by remember { mutableStateOf<Int?>(null) }
    var editingFolderTarget by remember { mutableStateOf<Pair<Int, GlassFolderItem?>?>(null) }
    var addingDesktopWidgetTargetPage by remember { mutableStateOf<Int?>(null) }
    var desktopWidgetOptions by remember { mutableStateOf<List<AppWidgetProviderInfo>?>(null) }

    // Continuous 1-Swipe Alphabet Wave States
    val alphabetBuckets = remember(apps, waveState.customNames) {
        buildAlphabetBuckets(apps, waveState.customNames)
    }
    var azOpen by remember { mutableStateOf(false) }
    var azScrubbing by remember { mutableStateOf(false) }
    var azSelectedIdx by remember { mutableIntStateOf(0) }
    var azScrubRootX by remember { mutableFloatStateOf(-1f) }
    var azWaveTopRootY by remember { mutableFloatStateOf(Float.MAX_VALUE) }
    var azHoveredAppKey by remember { mutableStateOf<String?>(null) }
    val azAppBoundsMap = remember { mutableStateMapOf<String, Rect>() }

    val capabilities by produceState(SystemAppCapabilitySets.EMPTY, allApps.size) {
        value = withContext(Dispatchers.IO) { SmartAppCategorizer.querySystemIntentCapabilities(context) }
    }

    fun persistWorkspace(next: GlassWorkspaceState) {
        val clean = next.ensureAtLeastOneDesktopPage()
        workspace = clean
        store.saveWorkspace(clean)
    }

    fun resetToSmartCategoryFolders(dockPkgs: Set<String>) {
        val seeded = GlassWorkspaceState.buildDefaultSmartWorkspace(
            apps = apps,
            customNames = waveState.customNames,
            configFavorites = config.home.favorites,
            waveFavorites = waveState.favorites,
            dockPackages = dockPkgs,
            hubColumns = columns,
            categoryTitleResolver = { cat -> context.getString(cat.titleRes) },
            capabilities = capabilities,
        )
        // Preserve any existing desktop widgets when re-sorting folders
        val preservedWidgets = workspace.desktopPages.flatMap { it.widgets }
        val finalState = if (preservedWidgets.isNotEmpty() && seeded.desktopPages.isNotEmpty()) {
            val keptWidgets = preservedWidgets.take(GlassWorkspaceState.MAX_WIDGETS_PER_DESKTOP)
            val firstSeeded = seeded.desktopPages.first()
            val first = firstSeeded.copy(
                widgets = keptWidgets,
                itemOrder = keptWidgets.map { it.stableId } + firstSeeded.cells.map { it.stableId },
            )
            seeded.copy(desktopPages = listOf(first) + seeded.desktopPages.drop(1))
        } else {
            seeded
        }
        persistWorkspace(finalState)
    }

    LaunchedEffect(allApps) {
        if (allApps.isNotEmpty()) {
            val installedPkgs = allApps.map { it.packageName }.toSet()
            dock = store.loadDock(installedPkgs)
            dockReady = true
        }
    }

    val dockApps = remember(dock, apps) {
        dock.take(MAX_DOCK).mapNotNull { pkg -> apps.firstOrNull { it.packageName == pkg } }
    }
    val dockPkgSet = remember(dockApps) { dockApps.map { it.packageName }.toSet() }

    LaunchedEffect(apps, dockReady, dockPkgSet, capabilities) {
        if (apps.isEmpty() || !dockReady) return@LaunchedEffect
        val installedKeys = apps.map { it.key }.toSet()
        if (!workspace.initialized) {
            resetToSmartCategoryFolders(dockPkgSet)
        } else {
            var cleaned = workspace.pruneUninstalled(installedKeys)
            // Auto-clean legacy v105 race-seeded Screen 1 icons that merely duplicated the bottom Dock!
            val currentHub = cleaned.effectiveHubCells()
            if (currentHub.isNotEmpty() &&
                dockPkgSet.isNotEmpty() &&
                currentHub.all { it.kind == GlassDesktopCell.KIND_APP && it.appKey.substringBefore('/') in dockPkgSet }
            ) {
                cleaned = cleaned.copy(hubShortcutKeys = emptyList(), hubCells = emptyList())
            }
            if (cleaned != workspace) {
                persistWorkspace(cleaned)
            }
        }
    }

    val nowPlaying by LauncherNotificationHub.nowPlaying.collectAsState()
    val rawActiveCall by LauncherNotificationHub.activeCall.collectAsState()
    val rawPostCall by LauncherNotificationHub.recentPostCall.collectAsState()
    val rawNav by LauncherNotificationHub.activeNavigation.collectAsState()
    val rawDownloads by LauncherNotificationHub.activeDownloads.collectAsState()
    val rawDeliveries by LauncherNotificationHub.activeDeliveries.collectAsState()
    val rawNotificationsByPkg by LauncherNotificationHub.byPackage.collectAsState()
    val connectedBridge by LauncherNotificationHub.connectedDeviceBridge.collectAsState()
    val bridgePkgForPartition = connectedBridge?.takeIf {
        it.sendFilesIntent != null || it.sendClipboardIntent != null
    }?.packageName
    val glassSpamPartition = rememberVolnaPartitionedNotifications(
        rawByPkg = rawNotificationsByPkg,
        waveState = waveState,
        excludedBridgePkg = bridgePkgForPartition,
    )
    val notificationsByPkg = glassSpamPartition.visibleByPkg
    val clipboardInsight by ClipboardAnalyzer.activeInsight.collectAsState()

    val activeNav = if (waveState.ergonomics.showLiveActivities) rawNav else null
    val activeDownloads = if (waveState.ergonomics.showLiveActivities) rawDownloads else emptyList()
    val activeDeliveries = if (waveState.ergonomics.showLiveActivities) rawDeliveries else emptyList()
    val activePostCall = if (
        waveState.ergonomics.showLiveActivities &&
        waveState.ergonomics.showPostCallUnknownWidget &&
        rawActiveCall == null &&
        LiveNotificationTelemetry.isPostCallWidgetActive(
            state = rawPostCall,
            nowWallMs = System.currentTimeMillis(),
            blockedNumbers = waveState.blockedCallerNumbers,
        )
    ) {
        rawPostCall
    } else {
        null
    }

    val overlayOpen = menu != null ||
        folderMenu != null ||
        searchOpen ||
        openFolder != null ||
        quickMenuOpen ||
        azOpen ||
        addingShortcutsForPage != null ||
        editingFolderTarget != null ||
        desktopWidgetOptions != null
    val page0Scroll = rememberScrollState()

    val statusBarTopDp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottomDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val topBlurZoneDp = (if (statusBarTopDp > 4.dp) statusBarTopDp else 28.dp) + 6.dp
    val topRampPx = with(density) { 38.dp.toPx() }
    val bottomRampPx = with(density) { 34.dp.toPx() }

    var pendingBindSpans by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    // Unified 2D Grid Hosted Widget Binder (works across ALL Glass pages 0..N!)
    fun commitDesktopWidgetSlot(targetPagerPage: Int, slotId: String, snappedHeightDp: Int) {
        val (natC, natR) = pendingBindSpans ?: (columns.coerceAtMost(4) to if (snappedHeightDp >= 164) 2 else 1)
        pendingBindSpans = null
        val itemId = "gw_${System.currentTimeMillis()}"
        val item = GlassDesktopWidgetItem(
            id = itemId,
            slotId = slotId,
            spanCols = natC.coerceIn(1, columns),
            spanRows = natR.coerceIn(1, GlassDesktopWidgetItem.MAX_WIDGET_ROW_SPAN),
            unfoldedSpanCols = if (isUnfoldedPanoramic) natC.coerceIn(1, columns) else 0,
            unfoldedSpanRows = if (isUnfoldedPanoramic) natR.coerceIn(1, GlassDesktopWidgetItem.MAX_WIDGET_ROW_SPAN) else 0,
            heightDp = (natR * 96).coerceIn(96, 560),
            halfWidth = natC <= (columns / 2),
            isProtocolWidget = false,
        )
        val (nextWs, _) = workspace.addWidgetToDesktopPage(targetPagerPage, item)
        persistWorkspace(nextWs)
        wiggling = true
        focusedResizeWidgetId = itemId
    }

    fun finalizeDesktopWidgetBind(req: PendingDeckBindRequest) {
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

    val askToBindDesktopWidget = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val req = AppWidgets.pendingDeckBind ?: return@rememberLauncherForActivityResult
        AppWidgets.pendingDeckBind = null
        if (result.resultCode == Activity.RESULT_OK) {
            finalizeDesktopWidgetBind(req)
        } else {
            AppWidgets.host(context).deleteAppWidgetId(req.appWidgetId)
        }
    }

    fun beginDesktopWidgetBind(targetPagerPage: Int, info: AppWidgetProviderInfo) {
        val slotId = "glass_ws_${System.currentTimeMillis()}"
        val id = AppWidgets.host(context).allocateAppWidgetId()
        pendingBindSpans = AppWidgets.naturalGridSpans(info, density.density, columns, maxRows = 5)
        val snappedH = AppWidgets.snappedDeckHeightDp(info, density.density)
        val req = PendingDeckBindRequest(
            slotId = slotId,
            appWidgetId = id,
            info = info,
            snappedHeightDp = snappedH,
            onCommitted = { committedSlot, hDp -> commitDesktopWidgetSlot(targetPagerPage, committedSlot, hDp) },
        )
        if (AppWidgets.manager(context).bindAppWidgetIdIfAllowed(id, info.profile, info.provider, null)) {
            finalizeDesktopWidgetBind(req)
        } else {
            AppWidgets.pendingDeckBind = req
            askToBindDesktopWidget.launch(
                Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.profile),
            )
        }
    }

    LaunchedEffect(homePresses) {
        if (homePresses == 0) return@LaunchedEffect
        when {
            overlayOpen -> {
                menu = null
                folderMenu = null
                openFolder = null
                quickMenuOpen = false
                azOpen = false
                azScrubbing = false
                addingShortcutsForPage = null
                editingFolderTarget = null
                desktopWidgetOptions = null
            }
            editingDeck -> onEditingDeckChange(false)
            wiggling -> wiggling = false
            else -> goToFirstPage++
        }
    }

    BackHandler(enabled = overlayOpen || wiggling || editingDeck) {
        when {
            desktopWidgetOptions != null -> desktopWidgetOptions = null
            editingFolderTarget != null -> editingFolderTarget = null
            addingShortcutsForPage != null -> addingShortcutsForPage = null
            azOpen -> {
                azOpen = false
                azScrubbing = false
            }
            quickMenuOpen -> quickMenuOpen = false
            folderMenu != null -> folderMenu = null
            menu != null -> menu = null
            openFolder != null -> openFolder = null
            editingDeck -> onEditingDeckChange(false)
            wiggling -> wiggling = false
        }
    }

    val toggleDock: (AppEntry) -> Unit = { app ->
        when {
            app.packageName in dockPkgSet -> dock = dock - app.packageName
            dockApps.size >= MAX_DOCK -> Toast.makeText(context, R.string.dock_full, Toast.LENGTH_SHORT).show()
            else -> dock = (dock + app.packageName).distinct().take(MAX_DOCK)
        }
        store.saveDock(dock)
    }

    val dockCallbacks = IconCallbacks(
        wiggling = wiggling,
        allowUninstall = config.home.allowUninstall,
        onLongPress = { app, bounds -> menu = MenuTarget(app, bounds, sourcePagerPage = null, sourceCellId = null) },
        onRemove = { app ->
            dock = dock - app.packageName
            store.saveDock(dock)
        },
        removeRemovesFromScreen = true,
    )

    fun removeCellAndSyncProfile(targetPage: Int, cellId: String) {
        persistWorkspace(workspace.removeCellFromPagerPage(targetPage, cellId))
        if (targetPage <= 0 && cellId.startsWith("app:") && !activeProfileFavoritesOverride.isNullOrEmpty()) {
            val removedKey = cellId.removePrefix("app:")
            val removedPkg = byKey[removedKey]?.packageName ?: removedKey.substringBefore('/')
            WaveStateRepository.update(context) { st ->
                st.copy(
                    profiles = st.profiles.map { prof ->
                        if (prof.name == activeProfileName && removedPkg in prof.favoritesOverride) {
                            prof.copy(favoritesOverride = prof.favoritesOverride - removedPkg)
                        } else {
                            prof
                        }
                    },
                )
            }
        }
    }

    val blur by animateDpAsState(
        targetValue = if (overlayOpen) 22.dp else 0.dp,
        animationSpec = waveSpring(dampingRatio = 0.78f, stiffness = 460f),
        label = "blur",
    )
    val glassRecede by animateFloatAsState(
        targetValue = if (azOpen || openFolder != null) 1f else 0f,
        animationSpec = waveSpring(dampingRatio = 0.78f, stiffness = 460f),
        label = "glassRecede",
    )

    val activeDoubleTap = remember(waveState.gestures.doubleTap, config.gestures.doubleTap) {
        resolveEffectiveDoubleTapAction(waveState.gestures.doubleTap, config.gestures.doubleTap)
    }
    val outerGesturesAllowed = !wiggling && !editingDeck && !anyModalOpen && !overlayOpen

    fun runGlassGesture(action: String) {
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
            action != "none" && gestures.has("doubleTap") -> {
                HapticsEngine.stage1Snap(context)
                gestures.perform("doubleTap")
            }
        }
    }

    val effectiveDesktopPages = remember(workspace.desktopPages) {
        workspace.desktopPages.ifEmpty { listOf(GlassDesktopPageState(id = "ws_1")) }
    }
    val totalLogicalPageCount = 1 + effectiveDesktopPages.size
    val totalPagerSteps = if (isFoldBookSpread) {
        ((totalLogicalPageCount + 1) / 2).coerceAtLeast(1)
    } else {
        totalLogicalPageCount
    }
    val pager = rememberPagerState { totalPagerSteps }
    val scope = rememberCoroutineScope()

    fun logicalToPagerStep(logicalPage: Int): Int =
        if (isFoldBookSpread) (logicalPage.coerceAtLeast(0) / 2).coerceAtMost((totalPagerSteps - 1).coerceAtLeast(0))
        else logicalPage.coerceIn(0, (totalPagerSteps - 1).coerceAtLeast(0))

    val primaryActiveLogicalPage = if (isFoldBookSpread) {
        val left = pager.currentPage * 2
        val right = left + 1
        if (lastTouchedLogicalPage == right && right < totalLogicalPageCount) right else left
    } else {
        pager.currentPage
    }

    val effectiveHubCells = remember(workspace.hubCells, workspace.hubShortcutKeys, activeProfileFavoritesOverride, apps) {
        val baseCells = workspace.effectiveHubCells()
        val overridePkgs = activeProfileFavoritesOverride?.takeIf { it.isNotEmpty() }
        if (overridePkgs != null) {
            val overrideAppCells = overridePkgs
                .mapNotNull { pkg -> apps.firstOrNull { it.packageName == pkg }?.key }
                .distinct()
                .map { GlassDesktopCell.app(it) }
            val overrideIds = overrideAppCells.map { it.stableId }.toSet()
            val extraBaseCells = baseCells.filter { it.stableId !in overrideIds }
            overrideAppCells + extraBaseCells
        } else {
            baseCells
        }
    }

    fun requestAddWidgetForPage(targetPage: Int) {
        addingDesktopWidgetTargetPage = targetPage.coerceAtLeast(0)
        desktopWidgetOptions = AppWidgets.providers(context)
    }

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

    var crossDrag by remember { mutableStateOf<CrossPageDragSnapshot?>(null) }
    var dragFingerRoot by remember { mutableStateOf(Offset.Zero) }
    var dragEdgeHoverDir by remember { mutableIntStateOf(0) }
    var edgePortalProgress by remember { mutableFloatStateOf(0f) }
    var lastCrossReorderMs by remember { mutableLongStateOf(0L) }
    val gridBoundsByPage = remember { mutableStateMapOf<Int, Rect>() }
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    fun canFlipDragInDirection(fromPage: Int, itemId: String, direction: Int): Boolean {
        if (direction == 0) return false
        return if (direction < 0) {
            fromPage > 0
        } else {
            if (fromPage <= 0) {
                totalLogicalPageCount > 1
            } else {
                fromPage < totalLogicalPageCount - 1 ||
                    effectiveDesktopPages.size < GlassWorkspaceState.MAX_DESKTOP_WORKSPACES
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val rootScreenWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val edgeTriggerZonePx = with(density) { 42.dp.toPx() }
        val qaPullProg01 = if (searchPull.isQuickActionSession) searchPull.progress.coerceIn(0f, 1f) else 0f
        val combinedRecede = maxOf(glassRecede, qaPullProg01 * 0.68f)
        val combinedBlur = blur + (12f * qaPullProg01).dp

        Column(
            Modifier
                .volnaInteractiveSearchPull(
                    pullState = searchPull,
                    enabled = outerGesturesAllowed && crossDrag == null && !azScrubbing && !notifCardSwiping,
                    downActionId = when {
                        effectiveSwipeDown != "none" -> effectiveSwipeDown
                        gestures.has("swipeDown") -> "notifications"
                        else -> "none"
                    },
                    upActionId = effectiveSwipeUp,
                    onTriggerAction = { triggeredAction ->
                        if (effectiveSwipeDown == "none" && triggeredAction == "notifications" && gestures.has("swipeDown")) {
                            gestures.perform("swipeDown")
                        } else {
                            runGlassGesture(triggeredAction)
                        }
                    },
                )
                .graphicsLayer {
                    val sc = 1f - 0.065f * combinedRecede
                    scaleX = sc
                    scaleY = sc
                    alpha = 1f - 0.16f * combinedRecede
                    val pullShift = if (searchPull.isQuickActionSession) (searchPull.signedOffsetPx * 0.14f).coerceIn(-18.dp.toPx(), 18.dp.toPx()) else 0f
                    translationY = -9.dp.toPx() * glassRecede + pullShift
                    cameraDistance = 16f * this.density
                    rotationX = 2.0f * combinedRecede
                }
                .blur(combinedBlur)
                .fillMaxSize()
                .then(if (searchOpen) Modifier.clearAndSetSemantics {} else Modifier)
                .pointerInput(outerGesturesAllowed, activeDoubleTap) {
                    if (!outerGesturesAllowed) return@pointerInput
                    detectTapGestures(
                        onDoubleTap = if (activeDoubleTap != "none") {
                            { runGlassGesture(activeDoubleTap) }
                        } else {
                            null
                        },
                        onLongPress = {
                            if (!VolnaPullGestureGuard.isSuppressed() &&
                                folderMenu == null &&
                                menu == null &&
                                openFolder == null &&
                                crossDrag == null
                            ) {
                                HapticsEngine.stage1Snap(context)
                                quickMenuOpen = true
                            }
                        },
                    )
                }
                .padding(bottom = navBarBottomDp)
                .testTag("launcher-home"),
        ) {
            val hasTopPrompt = configProblems.isNotEmpty() ||
                (!isDefaultLauncher && config.home.showDefaultPrompt) ||
                showWallpaperRestoreBanner
            if (hasTopPrompt) {
                Spacer(Modifier.height(statusBarTopDp + 4.dp))
                configProblems.forEach {
                    Text("launcher.json: $it", color = Color(0xFFFF8A80), modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp))
                }
                DefaultPrompt(config, isDefaultLauncher)
                NotificationDotsPrompt(config)
                VolnaSystemWallpaperRestoreBanner(
                    visible = showWallpaperRestoreBanner,
                    accent = accent,
                    onActivate = onRestoreSystemWallpaper,
                    onDismiss = onDismissWallpaperRestoreBanner,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            if (wiggling) {
                Spacer(Modifier.height(if (hasTopPrompt) 4.dp else (statusBarTopDp + 6.dp)))
                EditBar(
                    visible = true,
                    currentPagerPage = primaryActiveLogicalPage,
                    canDeleteCurrentPage = primaryActiveLogicalPage >= 1 && effectiveDesktopPages.size > 1,
                    currentColumns = config.home.columns,
                    showLabels = config.home.showLabels,
                    showFoldModeToggle = posture.isBookSpreadEligible,
                    isFoldBookSpread = isFoldBookSpread,
                    onToggleFoldSpreadMode = {
                        val nextMode = if (isFoldBookSpread) "unified" else "spread"
                        WaveStateRepository.update(context) { st ->
                            st.copy(foldable = st.foldable.copy(glassFoldSpreadMode = nextMode))
                        }
                    },
                    onSetColumns = onQuickSetColumns,
                    onToggleLabels = onQuickToggleLabels,
                    onAddShortcut = { addingShortcutsForPage = primaryActiveLogicalPage },
                    onAddFolder = {
                        editingFolderTarget = primaryActiveLogicalPage to null
                    },
                    onAddWidget = { requestAddWidgetForPage(primaryActiveLogicalPage) },
                    onAddPage = {
                        val (nextWs, newDesktopCount) = workspace.addEmptyDesktopPage()
                        persistWorkspace(nextWs)
                        lastTouchedLogicalPage = newDesktopCount
                        scope.launch { pager.animateScrollToPage(logicalToPagerStep(newDesktopCount), animationSpec = waveSpring()) }
                    },
                    onDeleteCurrentPage = {
                        if (primaryActiveLogicalPage >= 1) {
                            val deletingPage = primaryActiveLogicalPage
                            val (nextWs, slotsToClear) = workspace.deleteDesktopPage(deletingPage)
                            slotsToClear.forEach { AppWidgets.clear(context, it) }
                            persistWorkspace(nextWs)
                            val prevLogical = (deletingPage - 1).coerceAtLeast(0)
                            lastTouchedLogicalPage = prevLogical
                            scope.launch { pager.animateScrollToPage(logicalToPagerStep(prevLogical), animationSpec = waveSpring()) }
                        }
                    },
                    onResetSmartFolders = { resetToSmartCategoryFolders(dockPkgSet) },
                    onDone = { wiggling = false },
                )
            }

            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val topSafeInsetForPages = if (hasTopPrompt || wiggling) 4.dp else (statusBarTopDp + 6.dp)
                val fullPagerHeight = (maxHeight - IndicatorHeight - DockHeight - DockBottomGap).coerceAtLeast(240.dp)
                val usableSecondaryHeight = (fullPagerHeight - topSafeInsetForPages).coerceAtLeast(200.dp)

                val targetCellH = (if (config.home.showLabels) 84.dp else 66.dp) *
                    config.theme.textScale.coerceIn(0.90f, 1.22f)
                val fullRows = (usableSecondaryHeight / targetCellH).toInt().coerceIn(3, 6)
                val cellHeight = usableSecondaryHeight / fullRows

                val blockBuiltInWidgetIndices = remember(config.home.widgets) {
                    config.home.widgets.indices.filter { idx ->
                        val t = config.home.widgets[idx].type
                        t == "android_widget" || t == "analog_clock"
                    }
                }
                val widgetRows = GlassLayout.widgetRows(blockBuiltInWidgetIndices) {
                    WidgetRegistry.isWide(config.home.widgets[it])
                }
                val dragging = crossDrag != null


                fun evaluateCrossPageSlotReorder(
                    activePage: Int,
                    itemId: String,
                    fingerRoot: Offset,
                    bypassCooldown: Boolean = false,
                ) {
                    val snap = crossDrag ?: return
                    val nowMs = SystemClock.uptimeMillis()
                    if (!bypassCooldown && nowMs - lastCrossReorderMs < 80L) return
                    val gridRect = gridBoundsByPage[activePage] ?: return
                    if (gridRect.width <= 1f || gridRect.height <= 1f) return

                    val safeCols = columns.coerceAtLeast(1)
                    val cellW = (gridRect.width / safeCols).coerceAtLeast(1f)
                    val cellH = with(density) { cellHeight.toPx() }.coerceAtLeast(1f)
                    val slotWPx = with(density) { snap.slotWidthDp.toPx() }
                    val slotHPx = with(density) { snap.slotHeightDp.toPx() }

                    val topLeftRoot = fingerRoot - snap.grabOffsetPx
                    val centerXRoot = topLeftRoot.x + slotWPx * 0.5f
                    val centerYRoot = topLeftRoot.y + slotHPx * 0.5f

                    val localVisualX = centerXRoot - gridRect.left
                    val logicalX = if (isRtl) (gridRect.width - localVisualX) else localVisualX
                    val builtinTopPx = if (activePage == 0) cellH * 2f * widgetRows.size else 0f
                    val logicalY = (centerYRoot - gridRect.top) - builtinTopPx

                    val specs: List<GlassGridSpec> = if (activePage == 0) {
                        workspace.buildHubPageState(effectiveHubCells).buildGridSpecs(safeCols, isUnfoldedPanoramic)
                    } else {
                        val pageState = workspace.desktopPages.getOrNull(activePage - 1) ?: return
                        pageState.buildGridSpecs(safeCols, isUnfoldedPanoramic)
                    }
                    if (specs.none { it.stableId == itemId }) return

                    val bestInsert = GlassDesktopGridPacker.findBestInsertionIndex(
                        specs = specs,
                        draggedId = itemId,
                        dragCenterXPx = logicalX,
                        dragCenterYPx = logicalY,
                        cellWidthPx = cellW,
                        cellHeightPx = cellH,
                        columns = safeCols,
                    )
                    val nextIds = GlassDesktopGridPacker.reorderIds(specs, itemId, bestInsert)
                    if (nextIds != specs.map { it.stableId }) {
                        lastCrossReorderMs = nowMs
                        HapticsEngine.swipeTensionTick(context)
                        workspace = workspace.reorderPageItems(activePage, nextIds)
                    }
                }

                // Live Edge-Dwell Desktop Switcher: holding an icon/folder/widget at the left or right screen edge
                // immediately switches HorizontalPager to the adjacent desktop WITHOUT lifting the finger!
                val liveWorkspaceForFlip by rememberUpdatedState(workspace)
                val liveTotalPagesForFlip by rememberUpdatedState(totalLogicalPageCount)
                val liveDesktopCountForFlip by rememberUpdatedState(effectiveDesktopPages.size)
                val liveFingerRootForFlip by rememberUpdatedState(dragFingerRoot)

                LaunchedEffect(crossDrag?.itemId, dragEdgeHoverDir) {
                    val activeId = crossDrag?.itemId
                    val dir = dragEdgeHoverDir
                    if (activeId == null || dir == 0) {
                        edgePortalProgress = 0f
                        return@LaunchedEffect
                    }
                    var firstHop = true
                    while (isActive && crossDrag?.itemId == activeId && dragEdgeHoverDir == dir) {
                        val curSnap = crossDrag ?: break
                        val allowedNow = if (dir < 0) {
                            curSnap.activePage > 0
                        } else {
                            if (curSnap.activePage <= 0) {
                                liveTotalPagesForFlip > 1
                            } else {
                                curSnap.activePage < liveTotalPagesForFlip - 1 ||
                                    liveDesktopCountForFlip < GlassWorkspaceState.MAX_DESKTOP_WORKSPACES
                            }
                        }
                        if (!allowedNow) {
                            edgePortalProgress = 0f
                            break
                        }

                        val dwellMs = if (firstHop) 250 else 440
                        firstHop = false
                        edgePortalProgress = 0f
                        animate(
                            initialValue = 0f,
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = dwellMs, easing = LinearEasing),
                        ) { value, _ ->
                            edgePortalProgress = value
                        }

                        val afterSnap = crossDrag ?: break
                        if (dragEdgeHoverDir != dir) break
                        val (nextWs, destPage) = liveWorkspaceForFlip.moveCellAcrossDesktopPages(
                            fromPagerPage = afterSnap.activePage,
                            stableId = activeId,
                            direction = dir,
                        )
                        edgePortalProgress = 0f
                        if (destPage == afterSnap.activePage) break

                        HapticsEngine.stage1Snap(context)
                        workspace = nextWs
                        crossDrag = afterSnap.copy(activePage = destPage)
                        // Wait 1 frame so PagerState.pageCount observes any newly created rightmost desktop page
                        withFrameNanos { }
                        lastTouchedLogicalPage = destPage
                        val destStep = logicalToPagerStep(destPage)
                        if (destStep != pager.currentPage) {
                            pager.animateScrollToPage(
                                page = destStep,
                                animationSpec = waveSpring(dampingRatio = 0.82f, stiffness = 420f),
                            )
                        }
                        evaluateCrossPageSlotReorder(
                            activePage = destPage,
                            itemId = activeId,
                            fingerRoot = liveFingerRootForFlip,
                            bypassCooldown = true,
                        )
                    }
                    edgePortalProgress = 0f
                }

                val handleCrossDragStart: (CrossPageDragSnapshot, Offset) -> Unit = { snapshot, fingerRoot ->
                    crossDrag = snapshot
                    dragFingerRoot = fingerRoot
                    dragEdgeHoverDir = 0
                    edgePortalProgress = 0f
                }

                val handleCrossDragMove: (String, Offset) -> Unit = { itemId, fingerRoot ->
                    var cur = crossDrag
                    if (cur != null && cur.itemId == itemId) {
                        dragFingerRoot = fingerRoot
                        if (isFoldBookSpread && !pager.isScrollInProgress) {
                            val leftLogical = pager.currentPage * 2
                            val rightLogical = leftLogical + 1
                            val siblingLogical = if (cur.activePage == leftLogical) rightLogical else if (cur.activePage == rightLogical) leftLogical else -1
                            val siblingRect = if (siblingLogical in 0 until totalLogicalPageCount) gridBoundsByPage[siblingLogical] else null
                            if (siblingRect != null && fingerRoot.x in siblingRect.left..siblingRect.right) {
                                val hopDir = if (siblingLogical > cur.activePage) 1 else -1
                                val (nextWs, landedPage) = workspace.moveCellAcrossDesktopPages(cur.activePage, itemId, hopDir)
                                if (landedPage == siblingLogical) {
                                    HapticsEngine.stage1Snap(context)
                                    workspace = nextWs
                                    lastTouchedLogicalPage = landedPage
                                    cur = cur.copy(activePage = landedPage)
                                    crossDrag = cur
                                }
                            }
                        }
                        val nearLeft = fingerRoot.x < edgeTriggerZonePx
                        val nearRight = fingerRoot.x > (rootScreenWidthPx - edgeTriggerZonePx)
                        val rawDir = when {
                            nearLeft -> if (isRtl) 1 else -1
                            nearRight -> if (isRtl) -1 else 1
                            else -> 0
                        }
                        dragEdgeHoverDir = if (rawDir != 0 && canFlipDragInDirection(cur.activePage, itemId, rawDir)) {
                            rawDir
                        } else {
                            0
                        }
                        if (!pager.isScrollInProgress) {
                            evaluateCrossPageSlotReorder(cur.activePage, itemId, fingerRoot, bypassCooldown = false)
                        }
                    }
                }

                val handleCrossDragEnd: (String, Boolean) -> Unit = { itemId, cancelled ->
                    val cur = crossDrag
                    if (cur != null && cur.itemId == itemId) {
                        if (!cancelled && !pager.isScrollInProgress) {
                            evaluateCrossPageSlotReorder(cur.activePage, itemId, dragFingerRoot, bypassCooldown = true)
                        }
                        persistWorkspace(workspace)
                        crossDrag = null
                        dragEdgeHoverDir = 0
                        edgePortalProgress = 0f
                    }
                }

                LaunchedEffect(goToFirstPage) {
                    if (goToFirstPage > 0) pager.animateScrollToPage(0, animationSpec = waveSpring())
                }
                LaunchedEffect(editingDeck, autoPickSlotId) {
                    if ((editingDeck || autoPickSlotId != null) && pager.currentPage != 0) {
                        pager.animateScrollToPage(0, animationSpec = waveSpring())
                    }
                }

                val gesturesAllowed = !wiggling && !dragging && !editingDeck && !anyModalOpen && !overlayOpen

                @Composable
                fun RenderLogicalGlassPage(logicalPage: Int, wingModifier: Modifier) {
                    val pageModifier = wingModifier
                        .pointerInput(logicalPage, wiggling, gesturesAllowed, activeDoubleTap) {
                            detectTapGestures(
                                onLongPress = {
                                    if (!VolnaPullGestureGuard.isSuppressed() &&
                                        !wiggling &&
                                        folderMenu == null &&
                                        menu == null &&
                                        openFolder == null &&
                                        crossDrag == null
                                    ) {
                                        lastTouchedLogicalPage = logicalPage
                                        HapticsEngine.stage1Snap(context)
                                        quickMenuOpen = true
                                    }
                                },
                                onDoubleTap = if (!wiggling && gesturesAllowed && activeDoubleTap != "none") {
                                    { runGlassGesture(activeDoubleTap) }
                                } else {
                                    null
                                },
                                onTap = {
                                    lastTouchedLogicalPage = logicalPage
                                    if (wiggling) wiggling = false
                                },
                            )
                        }

                    val hostedPluginCards by VolnaPluginHost.activeCards.collectAsState()

                    if (logicalPage == 0) {
                        val hubCells = effectiveHubCells
                        val hubPageState = remember(workspace.hubWidgets, workspace.hubItemOrder, hubCells) {
                            workspace.buildHubPageState(hubCells)
                        }
                        val hubGridSpecs = remember(hubPageState, columns, isUnfoldedPanoramic) {
                            hubPageState.buildGridSpecs(columns, isUnfoldedPanoramic)
                        }
                        val hubPacked = remember(hubGridSpecs, columns) {
                            GlassDesktopGridPacker.pack(hubGridSpecs, columns)
                        }
                        val hubRows = if (hubGridSpecs.isEmpty()) 0 else hubPacked.totalRows.coerceIn(1, 14)

                        GlassFirstHeroPage(
                            hubCells = hubCells,
                            hubWidgets = workspace.hubWidgets,
                            hubItemOrder = hubPageState.normalizedOrderIds(),
                            hostedPluginCards = hostedPluginCards,
                            byKey = byKey,
                            allApps = apps,
                            config = config,
                            waveState = waveState,
                            activeProfileName = activeProfileName,
                            editingDeck = editingDeck,
                            onEditingDeckChange = onEditingDeckChange,
                            autoPickSlotId = autoPickSlotId,
                            onConsumeAutoPickSlot = onConsumeAutoPickSlot,
                            onAddNewWidget = { requestAddWidgetForPage(0) },
                            onOpenSearch = onOpenSearch,
                            onOpenSettings = onOpenSettings,
                            onLongPressApp = onLongPressApp,
                            onDoubleTapEmpty = if (outerGesturesAllowed && activeDoubleTap != "none") {
                                { runGlassGesture(activeDoubleTap) }
                            } else {
                                null
                            },
                            nowPlaying = nowPlaying,
                            notificationsByPkg = notificationsByPkg,
                            connectedBridge = connectedBridge,
                            clipboardInsight = clipboardInsight,
                            accent = accent,
                            blockBuiltInIndices = blockBuiltInWidgetIndices,
                            widgetRows = widgetRows.size,
                            columns = columns,
                            isUnfoldedPanoramic = isUnfoldedPanoramic,
                            hubRows = hubRows,
                            cellHeight = cellHeight,
                            topSafeInsetDp = topSafeInsetForPages,
                            topBlurZoneDp = topBlurZoneDp,
                            topRampPx = topRampPx,
                            bottomRampPx = bottomRampPx,
                            page0Scroll = page0Scroll,
                            scrollEnabled = !dragging && !wiggling && !notifCardSwiping,
                            wiggling = wiggling,
                            focusedResizeWidgetId = focusedResizeWidgetId,
                            onFocusResizeWidget = { wId ->
                                lastTouchedLogicalPage = 0
                                focusedResizeWidgetId = wId
                            },
                            onResizeWidget = { wId, newC, newR ->
                                persistWorkspace(workspace.resizeWidgetOnPagerPage(0, wId, newC, newR, columns, isUnfoldedPanoramic))
                            },
                            dragging = dragging,
                            globalDraggedItemId = crossDrag?.itemId,
                            allowUninstall = config.home.allowUninstall,
                            onNotifSwipeLockChanged = { notifCardSwiping = it },
                            onEnterWiggle = {
                                lastTouchedLogicalPage = 0
                                wiggling = true
                            },
                            onOpenFolder = { folder -> openFolder = OpenFolderModal(0, folder) },
                            onEditFolder = { folder -> editingFolderTarget = 0 to folder },
                            onLongPressFolder = { folder, bounds ->
                                lastTouchedLogicalPage = 0
                                quickMenuOpen = false
                                folderMenu = FolderMenuTarget(folder = folder, anchor = bounds, pagerPage = 0)
                            },
                            onLongPressCellApp = { app, bounds, cellId ->
                                lastTouchedLogicalPage = 0
                                quickMenuOpen = false
                                menu = MenuTarget(app, bounds, sourcePagerPage = 0, sourceCellId = cellId)
                            },
                            onRemoveCellFromScreen = { cellId -> removeCellAndSyncProfile(0, cellId) },
                            onRemoveWidgetFromScreen = { widgetId ->
                                val (nextWs, removedSlot) = workspace.removeWidgetFromDesktopPage(0, widgetId)
                                if (removedSlot != null) AppWidgets.clear(context, removedSlot)
                                persistWorkspace(nextWs)
                            },
                            onGridBoundsMeasured = { rect -> gridBoundsByPage[0] = rect },
                            onCrossPageDragStart = handleCrossDragStart,
                            onCrossPageDragMove = handleCrossDragMove,
                            onCrossPageDragEnd = handleCrossDragEnd,
                            modifier = pageModifier,
                        )
                    } else {
                        val desktopState = effectiveDesktopPages.getOrNull(logicalPage - 1)
                            ?: GlassDesktopPageState(id = "ws_fallback")
                        val wsScroll = rememberScrollState()

                        Column(
                            modifier = pageModifier
                                .padding(top = topSafeInsetForPages)
                                .verticalScroll(wsScroll, enabled = !dragging && !wiggling),
                        ) {
                            if (!isFoldBookSpread || logicalPage > 1) {
                                GlassFloatingLiveOrbitBanner(
                                    activeNav = activeNav,
                                    activeDeliveries = activeDeliveries,
                                    activeDownloads = activeDownloads,
                                    recentPostCall = activePostCall,
                                    nowPlaying = nowPlaying,
                                    clipboardInsight = clipboardInsight,
                                    accent = accent,
                                    onJumpToFirstPage = {
                                        LauncherNotificationHub.setLiveSessionCollapsed(
                                            LiveNotificationTelemetry.SESSION_POST_CALL,
                                            false,
                                        )
                                        scope.launch { pager.animateScrollToPage(0, animationSpec = waveSpring()) }
                                    },
                                )
                            }

                            if (desktopState.cells.isEmpty() && desktopState.widgets.isEmpty() && !dragging) {
                                GlassEmptyWorkspaceCard(
                                    accent = accent,
                                    canDeletePage = effectiveDesktopPages.size > 1,
                                    onAddShortcut = {
                                        lastTouchedLogicalPage = logicalPage
                                        addingShortcutsForPage = logicalPage
                                    },
                                    onAddFolder = {
                                        lastTouchedLogicalPage = logicalPage
                                        editingFolderTarget = logicalPage to null
                                    },
                                    onAddWidget = {
                                        lastTouchedLogicalPage = logicalPage
                                        requestAddWidgetForPage(logicalPage)
                                    },
                                    onDeletePage = {
                                        val (nextWs, slotsToClear) = workspace.deleteDesktopPage(logicalPage)
                                        slotsToClear.forEach { AppWidgets.clear(context, it) }
                                        persistWorkspace(nextWs)
                                        val prevLogical = (logicalPage - 1).coerceAtLeast(0)
                                        scope.launch { pager.animateScrollToPage(logicalToPagerStep(prevLogical), animationSpec = waveSpring()) }
                                    },
                                )
                            } else {
                                val gridSpecs = remember(desktopState.widgets, desktopState.cells, desktopState.itemOrder, columns, isUnfoldedPanoramic) {
                                    desktopState.buildGridSpecs(columns, isUnfoldedPanoramic)
                                }
                                val packedPreview = remember(gridSpecs, columns) {
                                    GlassDesktopGridPacker.pack(gridSpecs, columns)
                                }
                                val neededRows = packedPreview.totalRows.coerceAtLeast(fullRows)

                                GlassWorkspaceGrid(
                                    pageIndex = logicalPage,
                                    cells = desktopState.cells,
                                    widgets = desktopState.widgets,
                                    itemOrder = desktopState.itemOrder,
                                    hostedPluginCards = hostedPluginCards,
                                    byKey = byKey,
                                    config = config,
                                    blockBuiltInIndices = emptyList(),
                                    builtinWidgetRows = 0,
                                    columns = columns,
                                    isUnfoldedPanoramic = isUnfoldedPanoramic,
                                    cellHeight = cellHeight,
                                    wiggling = wiggling,
                                    focusedResizeWidgetId = focusedResizeWidgetId,
                                    onFocusResizeWidget = { wId ->
                                        lastTouchedLogicalPage = logicalPage
                                        focusedResizeWidgetId = wId
                                    },
                                    onResizeWidget = { wId, newC, newR ->
                                        persistWorkspace(
                                            workspace.resizeWidgetOnPagerPage(
                                                logicalPage,
                                                wId,
                                                newC,
                                                newR,
                                                columns,
                                                isUnfoldedPanoramic,
                                            ),
                                        )
                                    },
                                    globalDraggedItemId = crossDrag?.itemId,
                                    allowUninstall = config.home.allowUninstall,
                                    accent = accent,
                                    onEnterWiggle = {
                                        lastTouchedLogicalPage = logicalPage
                                        wiggling = true
                                    },
                                    onOpenFolder = { folder -> openFolder = OpenFolderModal(logicalPage, folder) },
                                    onEditFolder = { folder -> editingFolderTarget = logicalPage to folder },
                                    onLongPressFolder = { folder, bounds ->
                                        lastTouchedLogicalPage = logicalPage
                                        quickMenuOpen = false
                                        folderMenu = FolderMenuTarget(folder = folder, anchor = bounds, pagerPage = logicalPage)
                                    },
                                    onLongPressApp = { app, bounds, cellId ->
                                        lastTouchedLogicalPage = logicalPage
                                        quickMenuOpen = false
                                        menu = MenuTarget(app, bounds, sourcePagerPage = logicalPage, sourceCellId = cellId)
                                    },
                                    onRemoveCellFromScreen = { cellId -> removeCellAndSyncProfile(logicalPage, cellId) },
                                    onRemoveWidgetFromScreen = { widgetId ->
                                        val (nextWs, removedSlot) = workspace.removeWidgetFromDesktopPage(logicalPage, widgetId)
                                        if (removedSlot != null) AppWidgets.clear(context, removedSlot)
                                        persistWorkspace(nextWs)
                                    },
                                    onGridBoundsMeasured = { rect -> gridBoundsByPage[logicalPage] = rect },
                                    onCrossPageDragStart = handleCrossDragStart,
                                    onCrossPageDragMove = handleCrossDragMove,
                                    onCrossPageDragEnd = handleCrossDragEnd,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(cellHeight * neededRows),
                                )
                            }
                        }
                    }
                }

                if (isTabletopFlex) {
                    val topHalfDp = (posture.hingeStartDp ?: (posture.heightDp / 2)).dp
                    val creaseDp = ((posture.hingeEndDp ?: 0) - (posture.hingeStartDp ?: 0)).coerceIn(16, 40).dp
                    val primaryGlassWidget = remember(workspace.hubWidgets, workspace.desktopPages) {
                        workspace.hubWidgets.firstOrNull()
                            ?: workspace.desktopPages.firstNotNullOfOrNull { it.widgets.firstOrNull() }
                    }
                    val hostedPluginCards by VolnaPluginHost.activeCards.collectAsState()
                    val flexTopScroll = rememberScrollState()
                    val flexBottomScroll = rememberScrollState()

                    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                        Spacer(Modifier.height(topSafeInsetForPages))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height((topHalfDp - topSafeInsetForPages - 8.dp).coerceAtLeast(160.dp)),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .weight(0.46f)
                                    .fillMaxHeight()
                                    .verticalScroll(flexTopScroll),
                            ) {
                                WaveTopWidgetDeck(
                                    config = config,
                                    waveState = waveState,
                                    activeProfileName = activeProfileName,
                                    editingDeck = false,
                                    onEditingDeckChange = {},
                                    autoPickSlotId = null,
                                    onConsumeAutoPickSlot = {},
                                    onAddNewWidget = { requestAddWidgetForPage(0) },
                                    onOpenSearch = onOpenSearch,
                                    onOpenSettings = { onOpenSettings(0) },
                                    onOpenFocusSettings = { onOpenSettings(4) },
                                    onDoubleTapEmpty = null,
                                    includeSearchButton = false,
                                    includeBuiltInWidgets = true,
                                )
                                WaveLiveActivitiesHub(
                                    waveState = waveState,
                                    nowPlaying = nowPlaying,
                                    accent = accent,
                                    allApps = apps,
                                )
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(0.54f)
                                    .fillMaxHeight()
                                    .specularGlass(RoundedCornerShape(24.dp), accentTint = accent, fillAlpha = 0.56f, cornerRadiusDp = 24.dp)
                                    .padding(8.dp),
                            ) {
                                if (primaryGlassWidget != null) {
                                    if (primaryGlassWidget.isProtocolWidget) {
                                        VolnaProtocolDeckSlotView(
                                            slot = DeckWidgetSlot(
                                                slotId = primaryGlassWidget.slotId,
                                                heightDp = 210,
                                                pluginGrantKey = primaryGlassWidget.protocolGrantKey,
                                                pluginCardId = primaryGlassWidget.protocolCardId,
                                            ),
                                            cards = hostedPluginCards,
                                            defaultAccent = accent,
                                            onLongPressDeck = { wiggling = true },
                                        )
                                    } else {
                                        HostedAppWidgetSlot(
                                            slot = primaryGlassWidget.slotId,
                                            spec = "",
                                            explicitHeightDp = 210,
                                            fillsArea = true,
                                            onExtraEditRequest = { wiggling = true },
                                            onRemovedSlot = {},
                                        )
                                    }
                                } else {
                                    VolnaGlassButton(
                                        text = stringResource(R.string.glass_add_widget),
                                        accent = accent,
                                        onClick = { requestAddWidgetForPage(0) },
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(creaseDp))

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(flexBottomScroll),
                        ) {
                            VolnaTabletopFlexDeskDeck(
                                favoriteApps = dockApps.ifEmpty { apps.take(8) },
                                allApps = apps,
                                customNames = waveState.customNames,
                                appPairs = waveState.foldable.appPairs,
                                accent = accent,
                                onOpenSearch = onOpenSearch,
                                onLongPressApp = onLongPressApp,
                            )
                        }
                    }
                } else {
                Column(Modifier.fillMaxSize()) {
                    HorizontalPager(
                        state = pager,
                        beyondViewportPageCount = if (dragging) totalPagerSteps.coerceAtLeast(2) else 1,
                        userScrollEnabled = !dragging && !azScrubbing && !notifCardSwiping,
                        modifier = Modifier.height(fullPagerHeight),
                    ) { stepIdx ->
                        val rawOffset = ((pager.currentPage - stepIdx) + pager.currentPageOffsetFraction)
                        val absOffset = abs(rawOffset).coerceIn(0f, 1f)

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val sc = 1f - 0.038f * absOffset
                                    scaleX = sc
                                    scaleY = sc
                                    alpha = 1f - 0.16f * absOffset
                                },
                        ) {
                            if (isFoldBookSpread) {
                                val (leftWeight, hingeGutterDp, rightWeight) = remember(posture) {
                                    posture.computeSymmetricBookSpreadSplit()
                                }
                                val leftLogical = stepIdx * 2
                                val rightLogical = leftLogical + 1
                                Row(Modifier.fillMaxSize()) {
                                    RenderLogicalGlassPage(
                                        logicalPage = leftLogical,
                                        wingModifier = Modifier.weight(leftWeight).fillMaxHeight(),
                                    )
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .width(hingeGutterDp.dp)
                                            .fillMaxHeight(),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(1.dp)
                                                .fillMaxHeight(0.86f)
                                                .background(accent.copy(alpha = 0.14f)),
                                        )
                                    }
                                    if (rightLogical < totalLogicalPageCount) {
                                        RenderLogicalGlassPage(
                                            logicalPage = rightLogical,
                                            wingModifier = Modifier.weight(rightWeight).fillMaxHeight(),
                                        )
                                    } else {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .weight(rightWeight)
                                                .fillMaxHeight()
                                                .padding(20.dp),
                                        ) {
                                            VolnaGlassButton(
                                                text = "+ " + stringResource(R.string.glass_add_page),
                                                accent = accent,
                                                onClick = {
                                                    val (nextWs, newCount) = workspace.addEmptyDesktopPage()
                                                    persistWorkspace(nextWs)
                                                    lastTouchedLogicalPage = newCount
                                                },
                                            )
                                        }
                                    }
                                }
                            } else {
                                RenderLogicalGlassPage(
                                    logicalPage = stepIdx,
                                    wingModifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }

                    GlassThumbCommandBar(
                        pager = pager,
                        buckets = alphabetBuckets,
                        rootScreenWidthPx = rootScreenWidthPx,
                        azWaveTopRootY = azWaveTopRootY,
                        azAppBoundsMap = azAppBoundsMap,
                        byKey = byKey,
                        accent = accent,
                        onSearch = {
                            HapticsEngine.stage1Snap(context)
                            onOpenSearch()
                        },
                        onJumpToPage = { targetPage ->
                            HapticsEngine.stage1Snap(context)
                            scope.launch { pager.animateScrollToPage(targetPage, animationSpec = waveSpring()) }
                        },
                        onAzGestureUpdate = { active, scrubbing, idx, rootX, hoveredKey ->
                            azOpen = active
                            azScrubbing = scrubbing
                            azSelectedIdx = idx
                            azScrubRootX = rootX
                            azHoveredAppKey = hoveredKey
                        },
                        onAzQuickLaunchApp = { app ->
                            azOpen = false
                            azScrubbing = false
                            azHoveredAppKey = null
                            HapticsEngine.stage1Snap(context)
                            openApp(context, app)
                        },
                    )

                    if (useFoldTaskbarDock) {
                        val recentForDock = remember(waveState.recentApps, apps, dockPkgSet) {
                            waveState.recentApps
                                .filter { it !in dockPkgSet }
                                .mapNotNull { pkg -> apps.firstOrNull { it.packageName == pkg } }
                                .take(3)
                        }
                        VolnaTabletTaskbarDock(
                            pinnedApps = dockApps,
                            recentApps = recentForDock,
                            notificationsByPkg = notificationsByPkg,
                            legacyDots = legacyDots,
                            accent = accent,
                            onOpenSearch = onOpenSearch,
                            onOpenSettings = { onOpenSettings(0) },
                            onLongPressApp = { dockApp ->
                                menu = MenuTarget(
                                    app = dockApp,
                                    anchor = Rect.Zero,
                                    sourcePagerPage = null,
                                    sourceCellId = null,
                                )
                            },
                            allApps = apps,
                            modifier = Modifier.padding(bottom = DockBottomGap),
                        )
                    } else {
                        Dock(
                            apps = dockApps,
                            configuredIconSize = config.home.iconSize,
                            callbacks = dockCallbacks,
                            onReorderDock = { nextPkgs ->
                                dock = nextPkgs.distinct().take(MAX_DOCK)
                                store.saveDock(dock)
                            },
                        )
                    }
                }
                }
            }
        }

        var rootOverlayOrigin by remember { mutableStateOf(Offset.Zero) }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { rootOverlayOrigin = it.boundsInRoot().topLeft },
        ) {
            crossDrag?.let { snap ->
                val canLeft = canFlipDragInDirection(snap.activePage, snap.itemId, if (isRtl) 1 else -1)
                val canRight = canFlipDragInDirection(snap.activePage, snap.itemId, if (isRtl) -1 else 1)
                val leftActive = (dragEdgeHoverDir == (if (isRtl) 1 else -1)) && canLeft
                val rightActive = (dragEdgeHoverDir == (if (isRtl) -1 else 1)) && canRight

                GlassCrossDesktopEdgePortals(
                    showLeftHint = canLeft,
                    showRightHint = canRight,
                    leftActive = leftActive,
                    rightActive = rightActive,
                    dwellProgress = edgePortalProgress,
                    accent = accent,
                )

                GlassFloatingCrossPageDragGhost(
                    snapshot = snap,
                    fingerRoot = dragFingerRoot,
                    rootOrigin = rootOverlayOrigin,
                    byKey = byKey,
                    showLabel = config.home.showLabels,
                    allowUninstall = config.home.allowUninstall,
                    accent = accent,
                )
            }
        }

        VolnaSearchPullOverlay(
            pullState = searchPull,
            accent = accent,
            bottomPadding = navBarBottomDp + DockHeight + IndicatorHeight,
        )

        VolnaStatusBarFrostCanopy(
            statusBarHeight = statusBarTopDp,
            accent = accent,
            strengthProvider = { if (overlayOpen) 0f else page0Scroll.topSafeBlurStrength(topRampPx) },
        )

        AnimatedVisibility(
            visible = openFolder != null,
            enter = fadeIn(waveSpring()) + scaleIn(waveSpring(), initialScale = 0.88f),
            exit = fadeOut(waveSpring()) + scaleOut(waveSpring(), targetScale = 0.88f),
            modifier = Modifier.zIndex(6f),
        ) {
            openFolder?.let { modal ->
                val liveLookup = remember(workspace, modal.folder.id) {
                    workspace.findFolderById(modal.folder.id)
                }
                val livePage = liveLookup?.first ?: modal.pagerPage
                val liveFolder = liveLookup?.second ?: modal.folder
                val orderedFolders = remember(workspace) { workspace.allOrderedFolders() }
                val curFldIdx = remember(orderedFolders, liveFolder.id) {
                    orderedFolders.indexOfFirst { it.second.id == liveFolder.id }.coerceAtLeast(0)
                }
                val resolvedApps = remember(liveFolder.appKeys, byKey) {
                    liveFolder.appKeys.mapNotNull { byKey[it] }
                }
                val allFolderPages = remember(orderedFolders, byKey) {
                    orderedFolders.map { (_, fld) ->
                        fld to fld.appKeys.mapNotNull { byKey[it] }
                    }
                }
                GlassGroupOverlay(
                    title = liveFolder.title,
                    apps = resolvedApps,
                    callbacks = dockCallbacks,
                    accent = accent,
                    wiggling = wiggling,
                    isEnlarged = liveFolder.enlarged,
                    onToggleEnlarged = {
                        val nextWs = workspace.toggleFolderEnlarged(liveFolder.id)
                        persistWorkspace(nextWs)
                        nextWs.findFolderById(liveFolder.id)?.let { (pg, updated) ->
                            openFolder = OpenFolderModal(pg, updated)
                        }
                    },
                    allFolderPages = allFolderPages,
                    folderIndex = curFldIdx,
                    totalFolderCount = orderedFolders.size.coerceAtLeast(1),
                    prevFolderTitle = orderedFolders.getOrNull(curFldIdx - 1)?.second?.title,
                    nextFolderTitle = orderedFolders.getOrNull(curFldIdx + 1)?.second?.title,
                    onSwitchFolderByIndex = if (orderedFolders.size > 1) {
                        { targetIdx ->
                            orderedFolders.getOrNull(targetIdx)?.let { (pg, nextFld) ->
                                openFolder = OpenFolderModal(pg, nextFld)
                            }
                        }
                    } else {
                        null
                    },
                    onEnterWiggle = { wiggling = true },
                    onExitWiggle = { wiggling = false },
                    onReorderApps = { nextAppKeys ->
                        val nextWs = workspace.reorderFolderApps(liveFolder.id, nextAppKeys)
                        persistWorkspace(nextWs)
                        nextWs.findFolderById(liveFolder.id)?.let { (pg, updated) ->
                            openFolder = OpenFolderModal(pg, updated)
                        }
                    },
                    onRemoveAppFromFolder = { app ->
                        val nextWs = workspace.removeAppFromFolder(liveFolder.id, app.key)
                        persistWorkspace(nextWs)
                        val remaining = nextWs.findFolderById(liveFolder.id)
                        if (remaining == null) {
                            openFolder = null
                        } else {
                            openFolder = OpenFolderModal(remaining.first, remaining.second)
                        }
                    },
                    onLongPressAppInFolder = { app, bounds ->
                        menu = MenuTarget(
                            app = app,
                            anchor = bounds,
                            sourcePagerPage = livePage,
                            sourceCellId = null,
                            sourceFolderId = liveFolder.id,
                        )
                    },
                    onEditFolder = {
                        val target = livePage to liveFolder
                        openFolder = null
                        editingFolderTarget = target
                    },
                    onRemoveFolder = {
                        persistWorkspace(workspace.removeCellFromPagerPage(livePage, "fld:${liveFolder.id}"))
                        openFolder = null
                    },
                    onDismiss = { openFolder = null },
                )
            }
        }

        AnimatedVisibility(
            visible = azOpen,
            enter = fadeIn(waveSpring()) + scaleIn(waveSpring(), initialScale = 0.94f),
            exit = fadeOut(waveSpring()) + scaleOut(waveSpring(), targetScale = 0.94f),
            modifier = Modifier.zIndex(8f),
        ) {
            if (azOpen) {
                GlassContinuousAlphabetOverlay(
                    buckets = alphabetBuckets,
                    selectedIdx = azSelectedIdx,
                    isScrubbing = azScrubbing,
                    scrubRootX = azScrubRootX,
                    hoveredAppKey = azHoveredAppKey,
                    callbacks = dockCallbacks,
                    accent = accent,
                    onSelectIdx = { azSelectedIdx = it },
                    onAppBoundsMeasured = { appKey, rect -> azAppBoundsMap[appKey] = rect },
                    onWaveTopRootYMeasured = { azWaveTopRootY = it },
                    onDismiss = {
                        azOpen = false
                        azScrubbing = false
                        azHoveredAppKey = null
                    },
                )
            }
        }

        folderMenu?.let { target ->
            val menuFolderApps = remember(target.folder.appKeys, byKey) {
                target.folder.appKeys.mapNotNull { byKey[it] }
            }
            GlassFolderMenu(
                folder = target.folder,
                anchor = target.anchor,
                resolvedApps = menuFolderApps,
                onDismiss = { folderMenu = null },
                onOpenFolder = { openFolder = OpenFolderModal(target.pagerPage, target.folder) },
                onToggleEnlarged = {
                    persistWorkspace(workspace.toggleFolderEnlarged(target.folder.id))
                },
                onEditFolder = { editingFolderTarget = target.pagerPage to target.folder },
                onEditHomeScreen = { wiggling = true },
                onRemoveFolder = {
                    persistWorkspace(workspace.removeCellFromPagerPage(target.pagerPage, "fld:${target.folder.id}"))
                },
            )
        }

        menu?.let { target ->
            val removeShortcutLabel = when {
                target.sourceFolderId != null -> stringResource(R.string.glass_remove_shortcut_from_folder)
                target.sourcePagerPage != null && target.sourceCellId != null -> stringResource(R.string.glass_remove_shortcut_from_desktop)
                else -> null
            }
            val removeShortcutAction: (() -> Unit)? = when {
                target.sourceFolderId != null -> {
                    {
                        val nextWs = workspace.removeAppFromFolder(target.sourceFolderId, target.app.key)
                        persistWorkspace(nextWs)
                        val remaining = nextWs.findFolderById(target.sourceFolderId)
                        if (openFolder?.folder?.id == target.sourceFolderId) {
                            openFolder = remaining?.let { OpenFolderModal(it.first, it.second) }
                        }
                    }
                }
                target.sourcePagerPage != null && target.sourceCellId != null -> {
                    {
                        removeCellAndSyncProfile(target.sourcePagerPage, target.sourceCellId)
                    }
                }
                else -> null
            }
            GlassMenu(
                app = target.app,
                anchor = target.anchor,
                inDock = target.app.packageName in dockPkgSet,
                dockApps = dockApps,
                onReorderDock = { nextPkgs ->
                    dock = nextPkgs.distinct().take(MAX_DOCK)
                    store.saveDock(dock)
                },
                allowUninstall = config.home.allowUninstall,
                showAnchorPreview = openFolder == null,
                onDismiss = { menu = null },
                onEditHomeScreen = { wiggling = true },
                onToggleDock = toggleDock,
                removeFromScreenLabel = removeShortcutLabel,
                onRemoveFromScreen = removeShortcutAction,
                onOpenWaveContext = { appEntry ->
                    if (onLongPressAppWithRemove != null) {
                        onLongPressAppWithRemove(appEntry, removeShortcutLabel, removeShortcutAction)
                    } else {
                        onLongPressApp(appEntry)
                    }
                },
            )
        }

        addingShortcutsForPage?.let { targetPage ->
            GlassWorkspaceAppPickerDialog(
                title = stringResource(R.string.glass_add_shortcut),
                allApps = apps,
                customNames = waveState.customNames,
                initialSelectedKeys = emptyList(),
                folderMode = false,
                accent = accent,
                onDismiss = { addingShortcutsForPage = null },
                onConfirm = { _, chosenKeys ->
                    addingShortcutsForPage = null
                    if (chosenKeys.isNotEmpty()) {
                        persistWorkspace(workspace.addShortcutsToPagerPage(targetPage, chosenKeys))
                    }
                },
            )
        }

        editingFolderTarget?.let { (targetPage, existingFolder) ->
            GlassWorkspaceAppPickerDialog(
                title = stringResource(if (existingFolder == null) R.string.glass_add_folder else R.string.glass_edit_folder),
                allApps = apps,
                customNames = waveState.customNames,
                initialSelectedKeys = existingFolder?.appKeys.orEmpty(),
                folderMode = true,
                initialFolderTitle = existingFolder?.title.orEmpty(),
                accent = accent,
                onDismiss = { editingFolderTarget = null },
                onConfirm = { newTitle, chosenKeys ->
                    editingFolderTarget = null
                    val updatedFolder = GlassFolderItem(
                        id = existingFolder?.id ?: "gfld_${System.currentTimeMillis()}",
                        title = newTitle,
                        appKeys = chosenKeys,
                        categoryId = existingFolder?.categoryId.orEmpty(),
                    )
                    persistWorkspace(workspace.upsertFolderOnPagerPage(targetPage, updatedFolder))
                },
                onDeleteFolder = if (existingFolder != null) {
                    {
                        editingFolderTarget = null
                        persistWorkspace(workspace.removeCellFromPagerPage(targetPage, "fld:${existingFolder.id}"))
                    }
                } else {
                    null
                },
            )
        }

        desktopWidgetOptions?.let { pickerOptions ->
            val targetPage = (addingDesktopWidgetTargetPage ?: primaryActiveLogicalPage).coerceAtLeast(0)
            WidgetPicker(
                options = pickerOptions,
                onDismiss = {
                    desktopWidgetOptions = null
                    addingDesktopWidgetTargetPage = null
                },
                onPick = { pickedInfo ->
                    desktopWidgetOptions = null
                    addingDesktopWidgetTargetPage = null
                    beginDesktopWidgetBind(targetPage, pickedInfo)
                },
                onPickProtocolWidget = { grantKey, cardId ->
                    desktopWidgetOptions = null
                    addingDesktopWidgetTargetPage = null
                    val pSlotId = "glass_volna_${System.currentTimeMillis()}"
                    VolnaPluginHost.enablePluginGrantForDesktop(context, grantKey)
                    val itemId = "gpw_${System.currentTimeMillis()}"
                    val item = GlassDesktopWidgetItem(
                        id = itemId,
                        slotId = pSlotId,
                        spanCols = columns.coerceAtMost(4),
                        spanRows = 2,
                        heightDp = 184,
                        isProtocolWidget = true,
                        protocolGrantKey = grantKey,
                        protocolCardId = cardId,
                    )
                    val (nextWs, _) = workspace.addWidgetToDesktopPage(targetPage, item)
                    persistWorkspace(nextWs)
                    wiggling = true
                    focusedResizeWidgetId = itemId
                },
            )
        }

        if (quickMenuOpen && folderMenu == null && menu == null && openFolder == null) {
            val activeLogical = primaryActiveLogicalPage
            val currentDesktopWidgetCount = if (activeLogical == 0) {
                workspace.hubWidgets.size + waveState.topWidgetDeck.size
            } else {
                effectiveDesktopPages.getOrNull(activeLogical - 1)?.widgets?.size ?: 0
            }
            WaveHomeQuickMenuDialog(
                widgetCount = currentDesktopWidgetCount,
                accent = accent,
                onAddFolder = {
                    quickMenuOpen = false
                    editingFolderTarget = activeLogical to null
                },
                onAddShortcut = {
                    quickMenuOpen = false
                    addingShortcutsForPage = activeLogical
                },
                onAddWidget = {
                    quickMenuOpen = false
                    requestAddWidgetForPage(activeLogical)
                },
                onEditWorkspace = {
                    quickMenuOpen = false
                    wiggling = true
                },
                onManageWidgets = {
                    quickMenuOpen = false
                    if (activeLogical == 0 && workspace.hubWidgets.isEmpty() && waveState.topWidgetDeck.isNotEmpty()) {
                        onEditingDeckChange(true)
                    } else {
                        wiggling = true
                    }
                },
                onOpenSettings = {
                    quickMenuOpen = false
                    onOpenSettings(0)
                },
                onDismiss = { quickMenuOpen = false },
            )
        }
    }
}

@Composable
private fun GlassWorkspaceWidgetFrame(
    widget: GlassDesktopWidgetItem,
    colSpan: Int,
    rowSpan: Int,
    maxCols: Int,
    slotWidthDp: Dp,
    slotHeightDp: Dp,
    cellWidthPx: Float,
    cellHeightPx: Float,
    wiggling: Boolean,
    isResizeFocused: Boolean,
    isDragged: Boolean,
    isGhostAnchorOnly: Boolean = false,
    accent: Color,
    hostedPluginCards: List<studio.alot.volna.launcher.plugins.HostedPluginCard>,
    visualTranslation: () -> Offset = { Offset.Zero },
    onEnterEdit: () -> Unit,
    onFocusResize: () -> Unit,
    onResizeWidget: (newCols: Int, newRows: Int) -> Unit,
    onRemoveWidget: () -> Unit,
    dragHandleModifier: Modifier = Modifier,
    editBodyDragModifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isDark = studio.alot.volna.launcher.theme.LocalIsDarkTheme.current
    val innerHeightInt = (slotHeightDp.value.toInt() - 14).coerceIn(56, 1200)
    val innerWidthInt = (slotWidthDp.value.toInt() - 14).coerceAtLeast(56)
    val showFullHandles = wiggling && isResizeFocused && !isDragged && !isGhostAnchorOnly

    val liveColSpan by rememberUpdatedState(colSpan)
    val liveRowSpan by rememberUpdatedState(rowSpan)
    val liveMaxCols by rememberUpdatedState(maxCols.coerceAtLeast(1))
    val liveCellWPx by rememberUpdatedState(cellWidthPx.coerceAtLeast(24f))
    val liveCellHPx by rememberUpdatedState(cellHeightPx.coerceAtLeast(24f))
    val liveResizeCb by rememberUpdatedState(onResizeWidget)

    val cardScale by animateFloatAsState(
        targetValue = when {
            isDragged -> 1.035f
            wiggling -> 0.99f
            else -> 1f
        },
        animationSpec = waveSpring(dampingRatio = 0.76f, stiffness = 520f),
        label = "widgetScale",
    )

    fun Modifier.gridEdgeResizeGesture(
        dirKey: String,
        east: Boolean = false,
        west: Boolean = false,
        south: Boolean = false,
        north: Boolean = false,
    ): Modifier {
        var handleCoords: LayoutCoordinates? = null
        return this
            .onGloballyPositioned { handleCoords = it }
            .pointerInput(widget.id, dirKey) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = true)
                    down.consume()
                    onFocusResize()
                    val startRoot = handleCoords?.takeIf { it.isAttached }?.localToRoot(down.position) ?: down.position
                    val startCols = liveColSpan
                    val startRows = liveRowSpan
                    var lastCols = startCols
                    var lastRows = startRows
                    HapticsEngine.stage1Snap(context)

                    while (true) {
                        val ev = awaitPointerEvent()
                        val ptr = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ptr.pressed) {
                            ptr.consume()
                            break
                        }
                        ptr.consume()
                        val curRoot = handleCoords?.takeIf { it.isAttached }?.localToRoot(ptr.position) ?: ptr.position
                        val dx = curRoot.x - startRoot.x
                        val dy = curRoot.y - startRoot.y

                        val dCols = when {
                            east -> (dx / liveCellWPx).roundToInt()
                            west -> (-dx / liveCellWPx).roundToInt()
                            else -> 0
                        }
                        val dRows = when {
                            south -> (dy / liveCellHPx).roundToInt()
                            north -> (-dy / liveCellHPx).roundToInt()
                            else -> 0
                        }

                        val nextC = (startCols + dCols).coerceIn(1, liveMaxCols)
                        val nextR = (startRows + dRows).coerceIn(1, GlassDesktopWidgetItem.MAX_WIDGET_ROW_SPAN)
                        if (nextC != lastCols || nextR != lastRows) {
                            lastCols = nextC
                            lastRows = nextR
                            HapticsEngine.stage1Snap(context)
                            liveResizeCb(nextC, nextR)
                        }
                    }
                }
            }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (!isGhostAnchorOnly) Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 5.dp, vertical = 5.dp)
                .graphicsLayer {
                    val d = visualTranslation()
                    translationX = d.x
                    translationY = d.y
                    scaleX = cardScale
                    scaleY = cardScale
                    alpha = if (isDragged) 0.42f else 1f
                }
                .then(
                    if (widget.isProtocolWidget || wiggling || isDragged) {
                        Modifier
                            .specularGlass(
                                shape = RoundedCornerShape(24.dp),
                                accentTint = accent,
                                fillAlpha = if (isDragged) 0.78f else 0.56f,
                                cornerRadiusDp = 24.dp,
                            )
                            .then(
                                if (wiggling || isDragged) {
                                    Modifier.border(
                                        width = if (showFullHandles || isDragged) 2.dp else 1.1.dp,
                                        color = accent.copy(alpha = if (showFullHandles || isDragged) 0.90f else 0.45f),
                                        shape = RoundedCornerShape(24.dp),
                                    )
                                } else {
                                    Modifier
                                },
                            )
                            .padding(start = 4.dp, end = 4.dp, top = if (wiggling || isDragged) 6.dp else 4.dp, bottom = 4.dp)
                    } else {
                        Modifier.clip(RoundedCornerShape(22.dp))
                    },
                ),
        ) {
            if (widget.isProtocolWidget) {
                VolnaProtocolDeckSlotView(
                    slot = DeckWidgetSlot(
                        slotId = widget.slotId,
                        heightDp = innerHeightInt,
                        pluginGrantKey = widget.protocolGrantKey,
                        pluginCardId = widget.protocolCardId,
                    ),
                    cards = hostedPluginCards,
                    defaultAccent = accent,
                    onLongPressDeck = {
                        onEnterEdit()
                        onFocusResize()
                    },
                )
            } else {
                HostedAppWidgetSlot(
                    slot = widget.slotId,
                    spec = "",
                    explicitHeightDp = innerHeightInt,
                    fillsArea = true,
                    onExtraEditRequest = {
                        onEnterEdit()
                        onFocusResize()
                    },
                    onRemovedSlot = onRemoveWidget,
                )
            }
        }

        // Center body drag surface while wiggling (insets by 18.dp so edge/corner resize handles have crisp priority!)
        if (wiggling) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp)
                    .then(editBodyDragModifier),
            )
        }

        if (!wiggling) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 2.dp)
                    .size(width = 64.dp, height = 20.dp)
                    .then(dragHandleModifier),
            )
        }

        if (wiggling && !isDragged && !isGhostAnchorOnly) {
            val handleFill = if (isDark) Color(0xFF1A233D) else Color.White

            // Top-Left Live 2D Grid Span & dp Telemetry Badge
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .zIndex(4f)
                    .padding(start = 12.dp, top = 1.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (showFullHandles) accent else Color(0xCC1E2436))
                    .border(0.8.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(50))
                    .clickable {
                        HapticsEngine.stage1Snap(context)
                        onFocusResize()
                    }
                    .padding(horizontal = 8.dp, vertical = 2.5.dp),
            ) {
                Text(
                    text = if (showFullHandles) "${colSpan}×${rowSpan} · ${innerWidthInt}×${innerHeightInt}" else "${colSpan}×${rowSpan}",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                )
            }

            // Top-Right Delete Button
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .zIndex(4f)
                    .padding(top = 8.dp, end = 10.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color(0xE63B3F4C))
                    .border(0.8.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                    .clickable {
                        HapticsEngine.stage1Snap(context)
                        onRemoveWidget()
                    },
            ) {
                CloseGlyph(size = 9.dp, color = Color.White)
            }

            if (showFullHandles) {
                // 4 Edge Pill Handles (East, West, South, North)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .zIndex(5f)
                        .size(width = 28.dp, height = 48.dp)
                        .gridEdgeResizeGesture("E", east = true),
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 9.dp, height = 28.dp)
                            .clip(CircleShape)
                            .background(handleFill)
                            .border(2.dp, accent, CircleShape),
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .zIndex(5f)
                        .size(width = 28.dp, height = 48.dp)
                        .gridEdgeResizeGesture("W", west = true),
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 9.dp, height = 28.dp)
                            .clip(CircleShape)
                            .background(handleFill)
                            .border(2.dp, accent, CircleShape),
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .zIndex(5f)
                        .size(width = 48.dp, height = 28.dp)
                        .gridEdgeResizeGesture("S", south = true),
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 28.dp, height = 9.dp)
                            .clip(CircleShape)
                            .background(handleFill)
                            .border(2.dp, accent, CircleShape),
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .zIndex(5f)
                        .size(width = 48.dp, height = 28.dp)
                        .gridEdgeResizeGesture("N", north = true),
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 28.dp, height = 9.dp)
                            .clip(CircleShape)
                            .background(handleFill)
                            .border(2.dp, accent, CircleShape),
                    )
                }

                // 4 Diagonal Corner Jewel Handles (SE, SW, NE, NW)
                Box(
                    contentAlignment = Alignment.BottomEnd,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .zIndex(5f)
                        .size(30.dp)
                        .padding(1.dp)
                        .gridEdgeResizeGesture("SE", east = true, south = true),
                ) {
                    Box(
                        modifier = Modifier
                            .size(13.dp)
                            .clip(CircleShape)
                            .background(handleFill)
                            .border(2.2.dp, accent, CircleShape),
                    )
                }

                Box(
                    contentAlignment = Alignment.BottomStart,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .zIndex(5f)
                        .size(30.dp)
                        .padding(1.dp)
                        .gridEdgeResizeGesture("SW", west = true, south = true),
                ) {
                    Box(
                        modifier = Modifier
                            .size(13.dp)
                            .clip(CircleShape)
                            .background(handleFill)
                            .border(2.2.dp, accent, CircleShape),
                    )
                }

                Box(
                    contentAlignment = Alignment.TopStart,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .zIndex(5f)
                        .size(30.dp)
                        .padding(1.dp)
                        .gridEdgeResizeGesture("NW", west = true, north = true),
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(handleFill)
                            .border(2.dp, accent, CircleShape),
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassEmptyWorkspaceCard(
    accent: Color,
    canDeletePage: Boolean,
    onAddShortcut: () -> Unit,
    onAddFolder: () -> Unit,
    onAddWidget: () -> Unit,
    onDeletePage: () -> Unit,
) {
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()
    val dangerTint = Color(0xFFEF4444)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 26.dp)
            .specularGlass(RoundedCornerShape(26.dp), accentTint = accent, fillAlpha = 0.56f, cornerRadiusDp = 26.dp)
            .border(0.9.dp, primaryText.copy(alpha = 0.11f), RoundedCornerShape(26.dp))
            .padding(horizontal = 16.dp, vertical = 20.dp),
    ) {
        Text(
            text = stringResource(R.string.glass_empty_page_hint),
            color = MutedFrostText,
            fontSize = 13.5.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 6.dp),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            listOf(
                stringResource(R.string.glass_add_shortcut) to onAddShortcut,
                stringResource(R.string.glass_add_folder) to onAddFolder,
                stringResource(R.string.glass_add_widget) to onAddWidget,
            ).forEach { (label, action) ->
                VolnaGlassButton(
                    text = label,
                    accent = accent,
                    compact = true,
                    onClick = action,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (canDeletePage) {
            VolnaGlassButton(
                text = stringResource(R.string.glass_delete_page),
                accent = accent,
                tone = VolnaButtonTone.Destructive,
                compact = true,
                onClick = onDeletePage,
            )
        }
    }
}

@Composable
private fun GlassFirstHeroPage(
    hubCells: List<GlassDesktopCell>,
    hubWidgets: List<GlassDesktopWidgetItem>,
    hubItemOrder: List<String>,
    hostedPluginCards: List<studio.alot.volna.launcher.plugins.HostedPluginCard>,
    byKey: Map<String, AppEntry>,
    allApps: List<AppEntry>,
    config: LauncherConfig,
    waveState: WaveLauncherState,
    activeProfileName: String?,
    editingDeck: Boolean,
    onEditingDeckChange: (Boolean) -> Unit,
    autoPickSlotId: String?,
    onConsumeAutoPickSlot: () -> Unit,
    onAddNewWidget: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: (Int) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    onDoubleTapEmpty: (() -> Unit)?,
    nowPlaying: NowPlayingState?,
    notificationsByPkg: Map<String, List<InlineNotificationItem>>,
    connectedBridge: ConnectedDeviceBridgeState?,
    clipboardInsight: ClipboardInsight?,
    accent: Color,
    blockBuiltInIndices: List<Int>,
    widgetRows: Int,
    columns: Int,
    isUnfoldedPanoramic: Boolean,
    hubRows: Int,
    cellHeight: Dp,
    topSafeInsetDp: Dp,
    topBlurZoneDp: Dp,
    topRampPx: Float,
    bottomRampPx: Float,
    page0Scroll: ScrollState,
    scrollEnabled: Boolean,
    wiggling: Boolean,
    focusedResizeWidgetId: String?,
    onFocusResizeWidget: (String) -> Unit,
    onResizeWidget: (String, Int, Int) -> Unit,
    dragging: Boolean,
    globalDraggedItemId: String?,
    allowUninstall: Boolean,
    onNotifSwipeLockChanged: (Boolean) -> Unit,
    onEnterWiggle: () -> Unit,
    onOpenFolder: (GlassFolderItem) -> Unit,
    onEditFolder: (GlassFolderItem) -> Unit,
    onLongPressFolder: (GlassFolderItem, Rect) -> Unit,
    onLongPressCellApp: (AppEntry, Rect, String) -> Unit,
    onRemoveCellFromScreen: (String) -> Unit,
    onRemoveWidgetFromScreen: (String) -> Unit,
    onGridBoundsMeasured: (Rect) -> Unit,
    onCrossPageDragStart: (CrossPageDragSnapshot, Offset) -> Unit,
    onCrossPageDragMove: (String, Offset) -> Unit,
    onCrossPageDragEnd: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val gridSlotHeight = cellHeight * (hubRows + widgetRows * 2).coerceAtLeast(1)

    Column(
        modifier = modifier
            .volnaProgressiveSafeAreaBlur(
                topBlurZoneDp = topBlurZoneDp,
                topStrength = { page0Scroll.topSafeBlurStrength(topRampPx) },
                bottomBlurZoneDp = 20.dp,
                bottomStrength = { page0Scroll.bottomSafeBlurStrength(bottomRampPx) },
            )
            .verticalScroll(page0Scroll, enabled = scrollEnabled),
    ) {
        Spacer(Modifier.height(topSafeInsetDp))

        Column(
            modifier = Modifier
                .widthIn(max = 920.dp)
                .fillMaxWidth()
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = 16.dp, vertical = 2.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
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
                onDoubleTapEmpty = onDoubleTapEmpty,
                includeSearchButton = false,
                includeBuiltInWidgets = true,
            )
            WaveLiveActivitiesHub(
                waveState = waveState,
                nowPlaying = nowPlaying,
                accent = accent,
                allApps = allApps,
                insideHorizontalPager = true,
            )
            WaveClipboardPill(
                insight = clipboardInsight,
                accent = accent,
                insideHorizontalPager = true,
                onOpenClipboardSettings = { onOpenSettings(2) },
            )
            WaveStickyPinsStrip(pins = waveState.stickyPins, accent = accent)
            GlassSmartHubNotificationsPanel(
                allApps = allApps,
                waveState = waveState,
                notificationsByPkg = notificationsByPkg,
                connectedBridge = connectedBridge,
                accent = accent,
                onSwipeLockChanged = onNotifSwipeLockChanged,
            )
        }

        Spacer(Modifier.height(6.dp))

        if (hubCells.isNotEmpty() || hubWidgets.isNotEmpty() || widgetRows > 0 || dragging) {
            GlassWorkspaceGrid(
                pageIndex = 0,
                cells = hubCells,
                widgets = hubWidgets,
                itemOrder = hubItemOrder,
                hostedPluginCards = hostedPluginCards,
                byKey = byKey,
                config = config,
                blockBuiltInIndices = blockBuiltInIndices,
                builtinWidgetRows = widgetRows,
                columns = columns,
                isUnfoldedPanoramic = isUnfoldedPanoramic,
                cellHeight = cellHeight,
                wiggling = wiggling,
                focusedResizeWidgetId = focusedResizeWidgetId,
                onFocusResizeWidget = onFocusResizeWidget,
                onResizeWidget = onResizeWidget,
                globalDraggedItemId = globalDraggedItemId,
                allowUninstall = allowUninstall,
                accent = accent,
                onEnterWiggle = onEnterWiggle,
                onOpenFolder = onOpenFolder,
                onEditFolder = onEditFolder,
                onLongPressFolder = onLongPressFolder,
                onLongPressApp = onLongPressCellApp,
                onRemoveCellFromScreen = onRemoveCellFromScreen,
                onRemoveWidgetFromScreen = onRemoveWidgetFromScreen,
                onGridBoundsMeasured = onGridBoundsMeasured,
                onCrossPageDragStart = onCrossPageDragStart,
                onCrossPageDragMove = onCrossPageDragMove,
                onCrossPageDragEnd = onCrossPageDragEnd,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(gridSlotHeight),
            )
        }

        // KDE Connect Bridge Card ALWAYS AT THE VERY BOTTOM of Screen 1!
        val showBottomBridge = connectedBridge != null &&
            connectedBridge.packageName !in waveState.mutedBottomNotificationPackages &&
            (connectedBridge.sendFilesIntent != null || connectedBridge.sendClipboardIntent != null)
        if (showBottomBridge && connectedBridge != null) {
            val bridgeApp = allApps.firstOrNull { it.packageName == connectedBridge.packageName }
            if (bridgeApp != null) {
                val localCtx = LocalContext.current
                Box(
                    modifier = Modifier
                        .widthIn(max = 920.dp)
                        .fillMaxWidth()
                        .align(Alignment.CenterHorizontally)
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    WaveKdeConnectBottomBridgeCard(
                        app = bridgeApp,
                        displayLabel = waveState.customNames[bridgeApp.packageName] ?: bridgeApp.label,
                        bridge = connectedBridge,
                        iconSizeDp = config.home.iconSize,
                        accent = accent,
                        onHideFromBottom = {
                            WaveStateRepository.update(localCtx) { st ->
                                st.copy(mutedBottomNotificationPackages = st.mutedBottomNotificationPackages + bridgeApp.packageName)
                            }
                        },
                        onLongPressApp = onLongPressApp,
                    )
                }
            }
        }
    }
}

/**
 * Interactive Active Notifications Section on Screen 1 (Page 0) of Glass Mode:
 * - Renders bespoke KDE Connect 1-tap `Отправить файлы` & `Передать буфер` card when connected.
 * - Shows compact notifying app chips + message teaser, expanding into full `TwoStageSwipeNotificationCard`
 *   cards (native BAL chat click, two-stage left-swipe dismiss/snooze, inline `RemoteInput` quick reply).
 */
@Composable
private fun GlassSmartHubNotificationsPanel(
    allApps: List<AppEntry>,
    waveState: WaveLauncherState,
    notificationsByPkg: Map<String, List<InlineNotificationItem>>,
    connectedBridge: ConnectedDeviceBridgeState?,
    accent: Color,
    onSwipeLockChanged: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val primaryText = adaptivePrimaryTextColor()

    val bridgePkg = connectedBridge?.takeIf {
        it.sendFilesIntent != null || it.sendClipboardIntent != null
    }?.packageName

    var detoxDialogOpen by remember { mutableStateOf(false) }
    val rawLiveByPkg by LauncherNotificationHub.byPackage.collectAsState()
    val spamPartition = rememberVolnaPartitionedNotifications(
        rawByPkg = rawLiveByPkg,
        waveState = waveState,
        excludedBridgePkg = bridgePkg,
    )
    val allInspectorByPkg = remember(rawLiveByPkg, bridgePkg) {
        rawLiveByPkg.filter { (pkg, list) -> list.isNotEmpty() && pkg != bridgePkg }
    }
    val activeByPkg = remember(
        spamPartition.visibleByPkg,
        bridgePkg,
        waveState.mutedBottomNotificationPackages,
        waveState.mutedNotificationChannels,
    ) {
        spamPartition.visibleByPkg
            .filterKeys { pkg -> pkg != bridgePkg && pkg !in waveState.mutedBottomNotificationPackages }
            .mapValues { (pkg, list) ->
                list.filterNot { item ->
                    NotificationOverloadAnalyzer.isChannelMuted(
                        packageName = pkg,
                        channelId = item.channelId,
                        mutedPackages = waveState.mutedBottomNotificationPackages,
                        mutedChannels = waveState.mutedNotificationChannels,
                    )
                }
            }
            .filterValues { it.isNotEmpty() }
    }
    val hasSpamOrPrompt = spamPartition.totalSpamCount > 0 || spamPartition.autoPromptCandidate != null
    if (!waveState.showHomeNotificationsPanel || (activeByPkg.isEmpty() && !hasSpamOrPrompt && !detoxDialogOpen)) return

    val overloadReport = remember(
        activeByPkg,
        waveState.calmOverloadDigestEnabled,
        waveState.priorityNotificationChannels,
    ) {
        NotificationOverloadAnalyzer.analyze(
            activeByPkg = activeByPkg,
            calmDigestEnabled = waveState.calmOverloadDigestEnabled,
            priorityChannels = waveState.priorityNotificationChannels,
        )
    }
    val dialogInspectorReport = remember(
        allInspectorByPkg,
        waveState.calmOverloadDigestEnabled,
        waveState.priorityNotificationChannels,
    ) {
        NotificationOverloadAnalyzer.analyze(
            activeByPkg = allInspectorByPkg,
            calmDigestEnabled = waveState.calmOverloadDigestEnabled,
            priorityChannels = waveState.priorityNotificationChannels,
        )
    }
    var forceExpandOverload by remember { mutableStateOf(false) }
    LaunchedEffect(overloadReport.isOverloaded) {
        if (!overloadReport.isOverloaded) forceExpandOverload = false
    }

    if (detoxDialogOpen) {
        VolnaNotificationDetoxDialog(
            report = dialogInspectorReport,
            allApps = allApps,
            waveState = waveState,
            accent = accent,
            onDismiss = { detoxDialogOpen = false },
        )
    }
    if (activeByPkg.isEmpty()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            VolnaAutoSpamPromptBanner(
                candidate = spamPartition.autoPromptCandidate,
                allApps = allApps,
                customNames = waveState.customNames,
                accent = accent,
            )
            VolnaSpamFilterCapsule(
                spamItems = spamPartition.allSpamItems,
                allApps = allApps,
                customNames = waveState.customNames,
                accent = accent,
                onOpenSettings = { detoxDialogOpen = true },
            )
        }
        return
    }

    // CALM OVERLOAD MODE: When notifications pile up (8+ items / 5+ apps / promo flood),
    // collapse the multi-chip panel into ONE quiet 1-line digest bar while keeping ★ Priority
    // channels and personal conversations visible right above it!
    if (overloadReport.isOverloaded && !forceExpandOverload) {
        val heroItems = overloadReport.priorityItems
        Column(
            verticalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            heroItems.forEach { heroItem ->
                key(heroItem.key) {
                    val heroAppLabel = waveState.customNames[heroItem.packageName]
                        ?: allApps.firstOrNull { it.packageName == heroItem.packageName }?.label
                        ?: heroItem.packageName.substringAfterLast('.')
                    TwoStageSwipeNotificationCard(
                        item = heroItem,
                        accent = accent,
                        appLabel = heroAppLabel,
                        undoSurface = "capsule",
                        insideHorizontalPager = true,
                        onSwipeLockChanged = onSwipeLockChanged,
                    )
                }
            }
            if (overloadReport.backgroundCount > 0) {
                VolnaCalmNotificationDigestBar(
                    hiddenCount = overloadReport.backgroundCount,
                    hasShownPriorityCardAbove = heroItems.isNotEmpty(),
                    expanded = false,
                    accent = accent,
                    onToggleExpand = { forceExpandOverload = true },
                    onOpenDetox = { detoxDialogOpen = true },
                )
            }
            VolnaAutoSpamPromptBanner(
                candidate = spamPartition.autoPromptCandidate,
                allApps = allApps,
                customNames = waveState.customNames,
                accent = accent,
            )
            VolnaSpamFilterCapsule(
                spamItems = spamPartition.allSpamItems,
                allApps = allApps,
                customNames = waveState.customNames,
                accent = accent,
                onOpenSettings = { detoxDialogOpen = true },
            )
        }
        return
    }

    // Preserve established horizontal chip order while packages remain active so live bot edits
    // NEVER reshuffle chips under the user's thumb!
    var stablePkgOrder by remember { mutableStateOf<List<String>>(emptyList()) }
    val orderedPackages = remember(activeByPkg, stablePkgOrder) {
        val sortedFresh = activeByPkg.entries
            .sortedByDescending { (_, list) -> list.maxOfOrNull { it.postTimeMs } ?: 0L }
            .map { it.key }
        val kept = stablePkgOrder.filter { it in activeByPkg }
        val added = sortedFresh.filter { it !in kept }
        kept + added
    }
    LaunchedEffect(orderedPackages) {
        if (orderedPackages != stablePkgOrder) {
            stablePkgOrder = orderedPackages
        }
    }

    var expandedPkg by remember { mutableStateOf<String?>(null) }
    var stickyPreviewPkg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(activeByPkg.keys) {
        if (expandedPkg != null && expandedPkg !in activeByPkg) {
            expandedPkg = null
        }
        if (stickyPreviewPkg == null || stickyPreviewPkg !in activeByPkg) {
            stickyPreviewPkg = orderedPackages.firstOrNull()
        }
    }

    val effectivePreviewPkg = when {
        expandedPkg != null && expandedPkg in activeByPkg -> expandedPkg
        stickyPreviewPkg != null && stickyPreviewPkg in activeByPkg -> stickyPreviewPkg
        else -> orderedPackages.firstOrNull()
    }
    val isExpanded = expandedPkg != null && expandedPkg in activeByPkg
    val totalCount = remember(activeByPkg) { activeByPkg.values.sumOf { it.size } }
    val miniPx = with(density) { 20.dp.roundToPx() }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .specularGlass(RoundedCornerShape(20.dp), accentTint = accent, fillAlpha = 0.62f, cornerRadiusDp = 20.dp)
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
            .padding(12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    HapticsEngine.stage1Snap(context)
                    if (isExpanded) {
                        expandedPkg = null
                    } else {
                        val target = effectivePreviewPkg ?: orderedPackages.firstOrNull()
                        expandedPkg = target
                        if (target != null) stickyPreviewPkg = target
                    }
                },
        ) {
            Text(
                text = stringResource(R.string.glass_notifs_header_fmt, totalCount),
                color = primaryText,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(primaryText.copy(alpha = 0.07f))
                    .clickable {
                        HapticsEngine.stage1Snap(context)
                        detoxDialogOpen = true
                    }
                    .padding(horizontal = 9.dp, vertical = 4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    SlidersVectorGlyph(size = 11.dp, color = accent)
                    Text(
                        text = stringResource(R.string.notif_detox_action_chip),
                        color = primaryText.copy(alpha = 0.88f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            if (overloadReport.isOverloaded && forceExpandOverload) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f))
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            forceExpandOverload = false
                        },
                ) {
                    CloseGlyph(size = 8.5.dp, color = accent)
                }
            }
            ChevronRightGlyph(
                size = 12.dp,
                color = if (isExpanded) accent else MutedFrostText,
            )
        }

        val chipScrollState = rememberScrollState()
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(chipScrollState, enabled = chipScrollState.maxValue > 0),
        ) {
            orderedPackages.forEach { pkg ->
                val list = activeByPkg[pkg].orEmpty()
                if (list.isNotEmpty()) {
                    key(pkg) {
                        val app = allApps.firstOrNull { it.packageName == pkg }
                        val label = app?.let { waveState.customNames[pkg] ?: it.label } ?: pkg.substringAfterLast('.')
                        val bmp = app?.let { rememberAppIcon(it, miniPx) }
                        val selected = if (isExpanded) expandedPkg == pkg else effectivePreviewPkg == pkg
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (selected) accent.copy(alpha = if (isExpanded) 0.24f else 0.14f)
                                    else primaryText.copy(alpha = 0.07f),
                                )
                                .then(
                                    if (selected) {
                                        Modifier.border(
                                            0.8.dp,
                                            accent.copy(alpha = if (isExpanded) 0.62f else 0.36f),
                                            RoundedCornerShape(50),
                                        )
                                    } else {
                                        Modifier
                                    },
                                )
                                .clickable {
                                    HapticsEngine.stage1Snap(context)
                                    stickyPreviewPkg = pkg
                                    expandedPkg = if (expandedPkg == pkg) null else pkg
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            bmp?.let {
                                Image(
                                    it,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp).clip(RoundedCornerShape(4.dp)),
                                )
                            }
                            Text(
                                text = label,
                                color = primaryText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false,
                            )
                            AnimatedContent(
                                targetState = list.size,
                                transitionSpec = { fadeIn(waveSpring()) togetherWith fadeOut(waveSpring()) },
                                label = "notifCountBadge",
                            ) { countVal ->
                                Text(
                                    text = countVal.toString(),
                                    color = accent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }

        val seenHubNotifKeys = remember(effectivePreviewPkg) { HashSet<String>() }
        var hubNotifsSeeded by remember(effectivePreviewPkg) { mutableStateOf(false) }

        val activeItems = remember(isExpanded, effectivePreviewPkg, activeByPkg) {
            val targetList = effectivePreviewPkg?.let { activeByPkg[it] }.orEmpty()
            if (isExpanded) {
                targetList.take(4)
            } else {
                listOfNotNull(targetList.firstOrNull())
            }
        }
        studio.alot.volna.launcher.home.wave.SideEffectRecordStackKeys(
            items = activeItems,
            seenKeys = seenHubNotifKeys,
            isSeeded = hubNotifsSeeded,
            onMarkSeeded = { hubNotifsSeeded = true },
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                ),
        ) {
            activeItems.forEach { notifItem ->
                key(notifItem.key) {
                    val isReplacement = hubNotifsSeeded && notifItem.key !in seenHubNotifKeys
                    val notifAppLabel = waveState.customNames[notifItem.packageName]
                        ?: allApps.firstOrNull { it.packageName == notifItem.packageName }?.label
                        ?: notifItem.packageName.substringAfterLast('.')
                    TwoStageSwipeNotificationCard(
                        item = notifItem,
                        accent = accent,
                        appLabel = notifAppLabel,
                        undoSurface = "capsule",
                        insideHorizontalPager = true,
                        animateReplacementEntrance = isReplacement,
                        onSwipeLockChanged = onSwipeLockChanged,
                    )
                }
            }
        }
        VolnaAutoSpamPromptBanner(
            candidate = spamPartition.autoPromptCandidate,
            allApps = allApps,
            customNames = waveState.customNames,
            accent = accent,
        )
        VolnaSpamFilterCapsule(
            spamItems = spamPartition.allSpamItems,
            allApps = allApps,
            customNames = waveState.customNames,
            accent = accent,
            onOpenSettings = { detoxDialogOpen = true },
        )
    }
}

@Composable
private fun GlassFloatingLiveOrbitBanner(
    activeNav: ActiveNavigationState?,
    activeDeliveries: List<ActiveRideOrDeliveryState> = emptyList(),
    activeDownloads: List<ActiveDownloadItem>,
    recentPostCall: RecentPostCallWidgetState? = null,
    nowPlaying: NowPlayingState?,
    clipboardInsight: ClipboardInsight?,
    accent: Color,
    onJumpToFirstPage: () -> Unit,
) {
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()
    val hasAny = activeNav != null || activeDeliveries.isNotEmpty() || activeDownloads.isNotEmpty() || recentPostCall != null || nowPlaying != null || clipboardInsight != null

    AnimatedVisibility(
        visible = hasAny,
        enter = fadeIn(waveSpring()) + expandVertically(waveSpring()),
        exit = fadeOut(waveSpring()) + shrinkVertically(waveSpring()),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .fillMaxWidth()
                .specularGlass(
                    shape = RoundedCornerShape(50),
                    accentTint = activeNav?.brandTint ?: activeDeliveries.firstOrNull()?.brandTint ?: nowPlaying?.accentTint ?: accent,
                    fillAlpha = 0.68f,
                    cornerRadiusDp = 50.dp,
                )
                .clickable {
                    HapticsEngine.stage1Snap(context)
                    when {
                        activeNav != null -> LauncherNotificationHub.fireNotificationClick(
                            context = context,
                            intent = activeNav.contentIntent,
                            notificationKey = activeNav.key,
                            autoCancel = activeNav.autoCancel,
                            fallbackPackage = activeNav.packageName,
                        )
                        activeDeliveries.isNotEmpty() -> {
                            val order = activeDeliveries.first()
                            LauncherNotificationHub.fireNotificationClick(
                                context = context,
                                intent = order.contentIntent,
                                notificationKey = order.key,
                                autoCancel = order.autoCancel,
                                fallbackPackage = order.packageName,
                            )
                        }
                activeDownloads.isNotEmpty() -> {
                            val dl = activeDownloads.first()
                            LauncherNotificationHub.fireNotificationClick(
                                context = context,
                                intent = dl.contentIntent,
                                notificationKey = dl.key,
                                autoCancel = dl.autoCancel,
                                fallbackPackage = dl.packageName,
                            )
                        }
                        recentPostCall != null -> onJumpToFirstPage()
                        nowPlaying != null -> LauncherNotificationHub.fireNotificationClick(
                            context = context,
                            intent = nowPlaying.notificationIntent ?: nowPlaying.sessionActivity,
                            fallbackPackage = nowPlaying.packageName,
                        )
                        else -> onJumpToFirstPage()
                    }
                }
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            when {
                activeNav != null -> {
                    activeNav.appIcon?.let {
                        Image(it, contentDescription = null, modifier = Modifier.size(16.dp).clip(RoundedCornerShape(4.dp)))
                    }
                    val navText = listOfNotNull(
                        activeNav.distanceStep,
                        activeNav.primaryInstruction.takeIf { it.isNotBlank() },
                        activeNav.arrivalTime ?: activeNav.remainingDuration,
                    ).joinToString(" · ")
                    Text(
                        text = navText,
                        color = primaryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
                activeDeliveries.isNotEmpty() -> {
                    val order = activeDeliveries.first()
                    order.appIcon?.let {
                        Image(it, contentDescription = null, modifier = Modifier.size(16.dp).clip(RoundedCornerShape(4.dp)))
                    }
                    val orderText = listOfNotNull(
                        order.primaryStatus.takeIf { it.isNotBlank() },
                        order.vehicleOrPlateBadge,
                        order.etaBadge,
                    ).joinToString(" · ")
                    Text(
                        text = orderText,
                        color = primaryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
                activeDownloads.isNotEmpty() -> {
                    val dl = activeDownloads.first()
                    DownloadArrowVectorGlyph(size = 14.dp, color = accent)
                    val pct = dl.progressPercent?.let { " · $it%" }.orEmpty()
                    Text(
                        text = "${dl.title}$pct",
                        color = primaryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
                recentPostCall != null -> {
                    val isMissed = recentPostCall.mode == PostCallWidgetMode.MISSED_CALL
                    val callTint = if (isMissed) Color(0xFFFB7185) else Color(0xFF38BDF8)
                    if (isMissed) {
                        studio.alot.volna.launcher.home.wave.MissedCallBounceVectorGlyph(size = 14.dp, color = callTint)
                    } else {
                        studio.alot.volna.launcher.home.wave.PhoneVectorGlyph(size = 14.dp, color = callTint)
                    }
                    val headerText = when {
                        isMissed && recentPostCall.isSavedContact -> stringResource(R.string.missed_call_saved_header)
                        isMissed -> stringResource(R.string.unknown_call_missed_header)
                        else -> stringResource(R.string.unknown_call_incoming_header)
                    }
                    val who = recentPostCall.contactName ?: recentPostCall.phone?.displayFormatted.orEmpty()
                    val countSuffix = if (isMissed && recentPostCall.missedCount > 1) " ×${recentPostCall.missedCount}" else ""
                    Text(
                        text = "$headerText · $who$countSuffix",
                        color = primaryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
                nowPlaying != null -> {
                    nowPlaying.albumArt?.let {
                        Image(it, contentDescription = null, modifier = Modifier.size(18.dp).clip(RoundedCornerShape(5.dp)))
                    }
                    val trackSummary = if (nowPlaying.artist.isNotBlank()) {
                        "${nowPlaying.title} — ${nowPlaying.artist}"
                    } else {
                        nowPlaying.title
                    }
                    Text(
                        text = trackSummary,
                        color = primaryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
                clipboardInsight != null -> {
                    val clipLabel = when (clipboardInsight) {
                        is ClipboardInsight.BankCard -> clipboardInsight.card.maskedPreview
                        is ClipboardInsight.Phone -> clipboardInsight.contact?.displayName ?: clipboardInsight.phone.displayFormatted
                        is ClipboardInsight.Email -> clipboardInsight.contact?.displayName ?: clipboardInsight.email.address
                        is ClipboardInsight.SocialHandle -> clipboardInsight.handle.handleWithAt
                        is ClipboardInsight.Location -> clipboardInsight.location.displayTitle
                        is ClipboardInsight.Url -> clipboardInsight.domain
                        is ClipboardInsight.TextSnippet -> clipboardInsight.preview
                    }
                    Text(
                        text = clipLabel,
                        color = primaryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Text(
                text = "1",
                color = accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.18f))
                    .clickable {
                        HapticsEngine.stage1Snap(context)
                        onJumpToFirstPage()
                    }
                    .padding(horizontal = 7.dp, vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun GlassWorkspaceGrid(
    pageIndex: Int,
    cells: List<GlassDesktopCell>,
    widgets: List<GlassDesktopWidgetItem>,
    itemOrder: List<String>,
    hostedPluginCards: List<studio.alot.volna.launcher.plugins.HostedPluginCard>,
    byKey: Map<String, AppEntry>,
    config: LauncherConfig,
    blockBuiltInIndices: List<Int>,
    builtinWidgetRows: Int,
    columns: Int,
    isUnfoldedPanoramic: Boolean = false,
    cellHeight: Dp,
    wiggling: Boolean,
    focusedResizeWidgetId: String? = null,
    onFocusResizeWidget: (String) -> Unit = {},
    onResizeWidget: (String, Int, Int) -> Unit = { _, _, _ -> },
    globalDraggedItemId: String?,
    allowUninstall: Boolean,
    accent: Color,
    onEnterWiggle: () -> Unit,
    onOpenFolder: (GlassFolderItem) -> Unit,
    onEditFolder: (GlassFolderItem) -> Unit,
    onLongPressFolder: (GlassFolderItem, Rect) -> Unit,
    onLongPressApp: (AppEntry, Rect, String) -> Unit,
    onRemoveCellFromScreen: (String) -> Unit,
    onRemoveWidgetFromScreen: (String) -> Unit,
    onGridBoundsMeasured: (Rect) -> Unit,
    onCrossPageDragStart: (CrossPageDragSnapshot, Offset) -> Unit,
    onCrossPageDragMove: (String, Offset) -> Unit,
    onCrossPageDragEnd: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Box(modifier.padding(horizontal = 10.dp)) {
        var gridBoundsInRoot by remember { mutableStateOf(Rect.Zero) }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coords ->
                    val b = coords.boundsInRoot()
                    gridBoundsInRoot = b
                    onGridBoundsMeasured(b)
                },
        ) {
            val density = LocalDensity.current
            val safeCols = columns.coerceAtLeast(1)
            val cellWidth = maxWidth / safeCols
            val cellWidthPx = with(density) { cellWidth.toPx() }.coerceAtLeast(1f)
            val cellHeightPx = with(density) { cellHeight.toPx() }.coerceAtLeast(1f)
            val top = cellHeight * 2 * builtinWidgetRows
            val topPx = with(density) { top.toPx() }

            val labelAllowance = if (config.home.showLabels) 26.dp else 10.dp
            val effectiveIconSize = minOf(
                config.home.iconSize.dp,
                cellWidth * 0.62f,
                cellHeight - labelAllowance,
            ).coerceIn(34.dp, 56.dp)
            val safeLabelMaxWidth = (cellWidth - 8.dp).coerceAtLeast(42.dp)

            val tempPage = remember(widgets, cells, itemOrder) {
                GlassDesktopPageState(id = "grid_$pageIndex", widgets = widgets, cells = cells, itemOrder = itemOrder)
            }
            val gridSpecs = remember(tempPage, safeCols, isUnfoldedPanoramic) {
                tempPage.buildGridSpecs(safeCols, isUnfoldedPanoramic)
            }
            val packedGrid = remember(gridSpecs, safeCols) { GlassDesktopGridPacker.pack(gridSpecs, safeCols) }
            val placementById = remember(packedGrid) { packedGrid.placements.associateBy { it.stableId } }
            val cellById = remember(cells) { cells.associateBy { it.stableId } }
            val widgetById = remember(widgets) { widgets.associateBy { it.stableId } }
            val measuredBoundsById = remember { mutableStateMapOf<String, Rect>() }
            val measuredHeroSlotBounds = remember { mutableStateMapOf<String, Rect>() }
            val pressedRootByItem = remember { mutableStateMapOf<String, Offset>() }
            val pressedQuadrantByItem = remember { mutableStateMapOf<String, Int>() }
            val measuredRemoveBadgeById = remember { mutableStateMapOf<String, Rect>() }
            val currentVisualPosById = remember { HashMap<String, Offset>() }

            // Local pointer-gesture owner stays mounted as a 0-alpha anchor even after item crosses to another desktop!
            var gestureOwnerId by remember { mutableStateOf<String?>(null) }

            val livePlacementById by rememberUpdatedState(placementById)
            val liveCellById by rememberUpdatedState(cellById)
            val liveWidgetById by rememberUpdatedState(widgetById)
            val liveWiggling by rememberUpdatedState(wiggling)
            val liveGridBounds by rememberUpdatedState(gridBoundsInRoot)
            val enterWiggle by rememberUpdatedState(onEnterWiggle)
            val dragStartCb by rememberUpdatedState(onCrossPageDragStart)
            val dragMoveCb by rememberUpdatedState(onCrossPageDragMove)
            val dragEndCb by rememberUpdatedState(onCrossPageDragEnd)

            val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
            fun placementOffset(p: GlassGridPlacement): Offset {
                val visualCol = if (rtl) (safeCols - p.col - p.colSpan).coerceAtLeast(0) else p.col
                return Offset(
                    visualCol * cellWidthPx,
                    topPx + p.row * cellHeightPx,
                )
            }

            fun beginItemDrag(itemId: String, localPtrPos: Offset, anchorCoords: LayoutCoordinates?) {
                val p = livePlacementById[itemId] ?: return
                val visualLocal = currentVisualPosById[itemId] ?: placementOffset(p)
                val fingerRoot = anchorCoords?.takeIf { it.isAttached }?.localToRoot(localPtrPos)
                    ?: (liveGridBounds.topLeft + visualLocal + localPtrPos)
                val tileVisualRoot = liveGridBounds.topLeft + visualLocal
                val grabOffset = fingerRoot - tileVisualRoot

                gestureOwnerId = itemId
                dragStartCb(
                    CrossPageDragSnapshot(
                        itemId = itemId,
                        startPage = pageIndex,
                        activePage = pageIndex,
                        cellSnapshot = liveCellById[itemId],
                        widgetSnapshot = liveWidgetById[itemId],
                        slotWidthDp = cellWidth * p.colSpan,
                        slotHeightDp = cellHeight * p.rowSpan,
                        iconSizeDp = effectiveIconSize,
                        maxLabelWidthDp = safeLabelMaxWidth,
                        grabOffsetPx = grabOffset,
                    ),
                    fingerRoot,
                )
            }

            fun updateItemDrag(itemId: String, localPtrPos: Offset, anchorCoords: LayoutCoordinates?) {
                if (gestureOwnerId != itemId) return
                val coords = anchorCoords?.takeIf { it.isAttached } ?: return
                dragMoveCb(itemId, coords.localToRoot(localPtrPos))
            }

            fun finishItemDrag(itemId: String, cancelled: Boolean) {
                if (gestureOwnerId != itemId) return
                gestureOwnerId = null
                dragEndCb(itemId, cancelled)
            }

            fun Modifier.unifiedTileGestures(
                itemId: String,
                coordsProvider: () -> LayoutCoordinates?,
                onPressedChange: (Offset?, Offset?) -> Unit = { _, _ -> },
                onTapNormal: (Offset, Offset) -> Unit,
                onTapWiggling: () -> Unit,
                onTapRemoveBadge: () -> Unit,
                onHoldWithoutDrag: () -> Unit,
            ): Modifier = this.pointerInput(itemId) {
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
                                    finishItemDrag(itemId, cancelled = false)
                                } else {
                                    val coords = coordsProvider()?.takeIf { it.isAttached }
                                    val upRoot = coords?.localToRoot(ptr.position)
                                    val badgeRect = measuredRemoveBadgeById[itemId]?.inflate(6.dp.toPx())
                                    val hitBadge = (upRoot != null && badgeRect != null && badgeRect.contains(upRoot)) ||
                                        (ptr.position.x <= badgeCornerZonePx && ptr.position.y <= badgeCornerZonePx)
                                    if (hitBadge) {
                                        onTapRemoveBadge()
                                    } else {
                                        onTapWiggling()
                                    }
                                }
                                break
                            }
                            val deltaFromStart = ptr.position - startPos
                            if (!draggingNow && deltaFromStart.getDistance() > slop * 0.55f) {
                                draggingNow = true
                                HapticsEngine.stage1Snap(context)
                                beginItemDrag(itemId, ptr.position, coordsProvider())
                                ptr.consume()
                            } else if (draggingNow) {
                                ptr.consume()
                                updateItemDrag(itemId, ptr.position, coordsProvider())
                            } else {
                                ptr.consume()
                            }
                        }
                    } else {
                        down.consume()
                        val initialRootPos = coordsProvider()?.takeIf { it.isAttached }?.localToRoot(startPos) ?: Offset.Zero
                        onPressedChange(startPos, initialRootPos)
                        var releaseLocalPos = startPos
                        var movedBeforeHold = false
                        var upBeforeHold = false
                        val preHoldMs = 315L
                        val dragWindowMs = 135L
                        val timedOut = withTimeoutOrNull(preHoldMs) {
                            while (true) {
                                val ev = awaitPointerEvent()
                                val ptr = ev.changes.firstOrNull { it.id == down.id } ?: break
                                if (ptr.isConsumed || VolnaPullGestureGuard.isSuppressed()) {
                                    movedBeforeHold = true
                                    break
                                }
                                if (!ptr.pressed) {
                                    releaseLocalPos = ptr.position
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
                        onPressedChange(null, null)

                        if (upBeforeHold && !movedBeforeHold && !VolnaPullGestureGuard.isSuppressed()) {
                            val tapRoot = coordsProvider()?.takeIf { it.isAttached }?.localToRoot(releaseLocalPos) ?: initialRootPos
                            onTapNormal(releaseLocalPos, tapRoot)
                        } else if (timedOut && !movedBeforeHold && !VolnaPullGestureGuard.isSuppressed()) {
                            var startedDrag = false
                            var releasedDuringWindow = false
                            var cancelledByScroll = false
                            var dragStartPtrPos = startPos

                            val stillStationaryAfterWindow = withTimeoutOrNull(dragWindowMs) {
                                while (true) {
                                    val ev = awaitPointerEvent()
                                    val ptr = ev.changes.firstOrNull { it.id == down.id } ?: run {
                                        releasedDuringWindow = true
                                        break
                                    }
                                    if (ptr.isConsumed || VolnaPullGestureGuard.isSuppressed()) {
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
                                        dragStartPtrPos = ptr.position
                                        ptr.consume()
                                        break
                                    }
                                    ptr.consume()
                                }
                            } == null

                            if (!cancelledByScroll && !VolnaPullGestureGuard.isSuppressed()) {
                                if (startedDrag) {
                                    HapticsEngine.stage1Snap(context)
                                    enterWiggle()
                                    beginItemDrag(itemId, dragStartPtrPos, coordsProvider())
                                    while (true) {
                                        val ev = awaitPointerEvent()
                                        val ptr = ev.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!ptr.pressed) {
                                            ptr.consume()
                                            finishItemDrag(itemId, cancelled = false)
                                            break
                                        }
                                        ptr.consume()
                                        updateItemDrag(itemId, ptr.position, coordsProvider())
                                    }
                                } else if (releasedDuringWindow || stillStationaryAfterWindow) {
                                    // Open the unified VolnaGlassDialog context menu LIVE right at 450ms!
                                    HapticsEngine.stage1Snap(context)
                                    onHoldWithoutDrag()
                                }
                            }
                        }
                    }
                }
            }

            fun Modifier.widgetSurfaceDragGestures(
                itemId: String,
                immediate: Boolean,
                coordsProvider: () -> LayoutCoordinates?,
            ): Modifier = this.pointerInput(itemId, immediate) {
                val slop = viewConfiguration.touchSlop * 0.6f
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = true)
                    down.consume()
                    val startPos = down.position
                    var draggingNow = false
                    var subBoxCoords: LayoutCoordinates? = null
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ptr = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ptr.pressed) {
                            ptr.consume()
                            if (draggingNow) {
                                finishItemDrag(itemId, cancelled = false)
                            } else if (!immediate) {
                                HapticsEngine.stage1Snap(context)
                                enterWiggle()
                            }
                            break
                        }
                        if (!draggingNow && (ptr.position - startPos).getDistance() > slop) {
                            draggingNow = true
                            HapticsEngine.stage1Snap(context)
                            if (!immediate && !liveWiggling) enterWiggle()
                            subBoxCoords = coordsProvider()
                            beginItemDrag(itemId, ptr.position, subBoxCoords)
                            ptr.consume()
                        } else if (draggingNow) {
                            ptr.consume()
                            updateItemDrag(itemId, ptr.position, subBoxCoords ?: coordsProvider())
                        } else {
                            ptr.consume()
                        }
                    }
                }
            }

            if (builtinWidgetRows > 0 && blockBuiltInIndices.isNotEmpty()) {
                Column(Modifier.fillMaxWidth()) {
                    val cfgWidgets = config.home.widgets
                    GlassLayout.widgetRows(blockBuiltInIndices) { WidgetRegistry.isWide(cfgWidgets[it]) }
                        .take(builtinWidgetRows)
                        .forEach { row ->
                            Row(Modifier.fillMaxWidth().height(cellHeight * 2)) {
                                row.forEach { index ->
                                    Box(
                                        Modifier.weight(1f).fillMaxHeight().padding(8.dp).testTag("widget-${cfgWidgets[index].type}"),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        WidgetAt(cfgWidgets, index, fillsArea = true)
                                    }
                                }
                            }
                        }
                }
            }

            // Subtle Specular 2D Snap-Grid Backdrop while editing/resizing widgets
            if (wiggling) {
                val totalBackdropRows = ((maxHeight / cellHeight).toInt()).coerceIn(1, 16)
                Canvas(Modifier.fillMaxSize()) {
                    val pad = 4.dp.toPx()
                    val cr = CornerRadius(16.dp.toPx(), 16.dp.toPx())
                    val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    for (r in 0 until totalBackdropRows) {
                        val y = topPx + r * cellHeightPx + pad
                        if (y + cellHeightPx - pad * 2f <= size.height + 4f) {
                            for (c in 0 until safeCols) {
                                val x = c * cellWidthPx + pad
                                drawRoundRect(
                                    color = accent.copy(alpha = 0.16f),
                                    topLeft = Offset(x, y),
                                    size = Size((cellWidthPx - pad * 2f).coerceAtLeast(8f), (cellHeightPx - pad * 2f).coerceAtLeast(8f)),
                                    cornerRadius = cr,
                                    style = Stroke(width = 1.dp.toPx(), pathEffect = dash),
                                )
                            }
                        }
                    }
                }
            }

            val renderIds = remember(packedGrid, gestureOwnerId) {
                val base = packedGrid.placements.map { it.stableId }
                val owner = gestureOwnerId
                if (owner != null && owner !in base) base + owner else base
            }

            renderIds.forEach { itemId ->
                key(itemId) {
                    val livePlacement = placementById[itemId]
                    var stickyPlacement by remember { mutableStateOf(livePlacement) }
                    if (livePlacement != null) stickyPlacement = livePlacement
                    val placement = livePlacement ?: stickyPlacement

                    if (placement != null) {
                        val isGhostAnchorOnly = (livePlacement == null)
                        val isGloballyDragged = (globalDraggedItemId == itemId)
                        val targetOffset = placementOffset(placement)
                        val visualAnim = remember { Animatable(targetOffset, Offset.VectorConverter) }
                        // Stationary layout anchor: NEVER moves while this grid owns the active touch gesture!
                        var layoutAnchor by remember { mutableStateOf(targetOffset.round()) }
                        var tileCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

                        LaunchedEffect(targetOffset, gestureOwnerId == itemId) {
                            visualAnim.animateTo(
                                targetValue = targetOffset,
                                animationSpec = waveSpring(dampingRatio = 0.77f, stiffness = 460f),
                            )
                            currentVisualPosById[itemId] = targetOffset
                            if (gestureOwnerId != itemId) {
                                layoutAnchor = targetOffset.round()
                            }
                        }

                        val slotW = cellWidth * placement.colSpan
                        val slotH = cellHeight * placement.rowSpan
                        val itemZ = when {
                            isGloballyDragged -> 2f
                            visualAnim.isRunning -> 1f
                            else -> 0f
                        }

                        if (itemId.startsWith("wid:")) {
                            var stickyWidget by remember { mutableStateOf(widgetById[itemId]) }
                            widgetById[itemId]?.let { stickyWidget = it }
                            val wItem = stickyWidget
                            if (wItem != null) {
                                var handleCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
                                var bodyCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(AbsoluteAlignment.TopLeft)
                                        .absoluteOffset { layoutAnchor }
                                        .size(slotW, slotH)
                                        .zIndex(itemZ),
                                ) {
                                    GlassWorkspaceWidgetFrame(
                                        widget = wItem,
                                        colSpan = placement.colSpan,
                                        rowSpan = placement.rowSpan,
                                        maxCols = safeCols,
                                        slotWidthDp = slotW,
                                        slotHeightDp = slotH,
                                        cellWidthPx = cellWidthPx,
                                        cellHeightPx = cellHeightPx,
                                        wiggling = wiggling,
                                        isResizeFocused = (focusedResizeWidgetId == null || focusedResizeWidgetId == wItem.id),
                                        isDragged = isGloballyDragged,
                                        isGhostAnchorOnly = isGhostAnchorOnly,
                                        accent = accent,
                                        hostedPluginCards = hostedPluginCards,
                                        visualTranslation = {
                                            val cur = visualAnim.value
                                            currentVisualPosById[itemId] = cur
                                            Offset(cur.x - layoutAnchor.x, cur.y - layoutAnchor.y)
                                        },
                                        onEnterEdit = onEnterWiggle,
                                        onFocusResize = { onFocusResizeWidget(wItem.id) },
                                        onResizeWidget = { newC, newR -> onResizeWidget(wItem.id, newC, newR) },
                                        onRemoveWidget = { onRemoveWidgetFromScreen(wItem.id) },
                                        dragHandleModifier = Modifier
                                            .onGloballyPositioned { handleCoords = it }
                                            .widgetSurfaceDragGestures(itemId, immediate = false, coordsProvider = { handleCoords }),
                                        editBodyDragModifier = Modifier
                                            .onGloballyPositioned { bodyCoords = it }
                                            .widgetSurfaceDragGestures(itemId, immediate = true, coordsProvider = { bodyCoords }),
                                    )
                                }
                            }
                        } else {
                            var stickyCell by remember { mutableStateOf(cellById[itemId]) }
                            cellById[itemId]?.let { stickyCell = it }
                            val cell = stickyCell
                            if (cell != null) {
                                val folder = cell.folder
                                val app = if (cell.kind == GlassDesktopCell.KIND_APP) byKey[cell.appKey] else null
                                val slotWPx = with(density) { slotW.toPx() }
                                val slotHPx = with(density) { slotH.toPx() }

                                // Always keep live callbacks updated across recompositions (e.g. toggling 1x1 <-> 2x2 or editing folder apps!)
                                val livePressedHandler by rememberUpdatedState<(Offset?, Offset?) -> Unit> { localPt, rootPt ->
                                    if (localPt == null || rootPt == null) {
                                        pressedRootByItem.remove(itemId)
                                        pressedQuadrantByItem.remove(itemId)
                                    } else {
                                        pressedRootByItem[itemId] = rootPt
                                        if (cell.kind == GlassDesktopCell.KIND_FOLDER && folder?.enlarged == true && placement.colSpan >= 2) {
                                            val q = resolveEnlargedFolderQuadrant(
                                                localTapX = localPt.x,
                                                localTapY = localPt.y,
                                                slotWidthPx = slotWPx,
                                                slotHeightPx = slotHPx,
                                                showLabel = config.home.showLabels,
                                                densityScale = density.density,
                                                isRtl = rtl,
                                            )
                                            if (q != null) pressedQuadrantByItem[itemId] = q else pressedQuadrantByItem.remove(itemId)
                                        }
                                    }
                                }
                                val liveTapNormalHandler by rememberUpdatedState<(Offset, Offset) -> Unit> { localPt, tapRoot ->
                                    if (!isGhostAnchorOnly) {
                                        if (cell.kind == GlassDesktopCell.KIND_FOLDER && folder != null) {
                                            val fApps = folder.appKeys.mapNotNull { byKey[it] }
                                            val isEnlarged = folder.enlarged && placement.colSpan >= 2 && placement.rowSpan >= 2
                                            var launchedHero: AppEntry? = null
                                            if (isEnlarged && fApps.isNotEmpty()) {
                                                // 1. Primary deterministic local-quadrant hit test (immune to stale bounds or pager scroll lag!)
                                                val localSlot = resolveEnlargedFolderTapSlot(
                                                    localTapX = localPt.x,
                                                    localTapY = localPt.y,
                                                    slotWidthPx = slotWPx,
                                                    slotHeightPx = slotHPx,
                                                    showLabel = config.home.showLabels,
                                                    densityScale = density.density,
                                                    isRtl = rtl,
                                                    appCount = fApps.size,
                                                )
                                                if (localSlot != null) {
                                                    launchedHero = fApps.getOrNull(localSlot)
                                                } else {
                                                    // 2. Fallback measured root bounds check
                                                    val directLimit = if (fApps.size <= 4) 4 else 3
                                                    val hitPadPx = with(density) { 5.dp.toPx() }
                                                    for (sIdx in 0 until minOf(directLimit, fApps.size)) {
                                                        val rect = measuredHeroSlotBounds["$itemId#$sIdx"]?.inflate(hitPadPx)
                                                        if (rect != null && rect.contains(tapRoot)) {
                                                            launchedHero = fApps[sIdx]
                                                            break
                                                        }
                                                    }
                                                }
                                            }
                                            HapticsEngine.stage1Snap(context)
                                            if (launchedHero != null) {
                                                openApp(context, launchedHero)
                                            } else {
                                                onOpenFolder(folder)
                                            }
                                        } else if (app != null) {
                                            HapticsEngine.stage1Snap(context)
                                            openApp(context, app)
                                        }
                                    }
                                }
                                val liveTapWigglingHandler by rememberUpdatedState {
                                    if (!isGhostAnchorOnly && cell.kind == GlassDesktopCell.KIND_FOLDER && folder != null) {
                                        HapticsEngine.stage1Snap(context)
                                        onOpenFolder(folder)
                                    }
                                }
                                val liveTapRemoveHandler by rememberUpdatedState {
                                    if (!isGhostAnchorOnly) {
                                        HapticsEngine.stage1Snap(context)
                                        onRemoveCellFromScreen(itemId)
                                    }
                                }
                                val liveHoldHandler by rememberUpdatedState {
                                    if (!isGhostAnchorOnly) {
                                        if (cell.kind == GlassDesktopCell.KIND_FOLDER && folder != null) {
                                            onLongPressFolder(folder, measuredBoundsById[itemId] ?: Rect.Zero)
                                        } else if (app != null) {
                                            onLongPressApp(app, measuredBoundsById[itemId] ?: Rect.Zero, itemId)
                                        }
                                    }
                                }

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(AbsoluteAlignment.TopLeft)
                                        .absoluteOffset { layoutAnchor }
                                        .size(slotW, slotH)
                                        .zIndex(itemZ)
                                        .onGloballyPositioned { tileCoords = it }
                                        .unifiedTileGestures(
                                            itemId = itemId,
                                            coordsProvider = { tileCoords },
                                            onPressedChange = { lPt, rPt -> livePressedHandler(lPt, rPt) },
                                            onTapNormal = { lPt, rPt -> liveTapNormalHandler(lPt, rPt) },
                                            onTapWiggling = { liveTapWigglingHandler() },
                                            onTapRemoveBadge = { liveTapRemoveHandler() },
                                            onHoldWithoutDrag = { liveHoldHandler() },
                                        )
                                        .graphicsLayer {
                                            val cur = visualAnim.value
                                            currentVisualPosById[itemId] = cur
                                            translationX = cur.x - layoutAnchor.x
                                            translationY = cur.y - layoutAnchor.y
                                            alpha = when {
                                                isGhostAnchorOnly -> 0f
                                                isGloballyDragged -> 0.24f
                                                else -> 1f
                                            }
                                        },
                                ) {
                                    if (isGloballyDragged && !isGhostAnchorOnly) {
                                        val isBigDrop = folder?.enlarged == true && placement.colSpan >= 2
                                        val dropCorner = if (isBigDrop) 26.dp else 18.dp
                                        Box(
                                            modifier = (
                                                if (isBigDrop) {
                                                    Modifier
                                                        .fillMaxSize()
                                                        .padding(horizontal = 8.dp, vertical = 10.dp)
                                                } else {
                                                    Modifier.size(effectiveIconSize + 10.dp)
                                                }
                                            )
                                                .clip(RoundedCornerShape(dropCorner))
                                                .background(accent.copy(alpha = 0.16f))
                                                .border(1.2.dp, accent.copy(alpha = 0.72f), RoundedCornerShape(dropCorner)),
                                        )
                                    }
                                    when (cell.kind) {
                                        GlassDesktopCell.KIND_FOLDER -> {
                                            if (folder != null) {
                                                val folderApps = remember(folder.appKeys, byKey) {
                                                    folder.appKeys.mapNotNull { byKey[it] }
                                                }
                                                GlassDesktopFolderTile(
                                                    folder = folder,
                                                    resolvedApps = folderApps,
                                                    wiggling = wiggling && !isGloballyDragged,
                                                    iconSize = effectiveIconSize,
                                                    maxLabelWidth = safeLabelMaxWidth,
                                                    showLabel = config.home.showLabels,
                                                    accent = accent,
                                                    slotWidthDp = slotW,
                                                    slotHeightDp = slotH,
                                                    pressedRootOffset = pressedRootByItem[itemId],
                                                    pressedQuadrant = pressedQuadrantByItem[itemId],
                                                    gridManagedGestures = true,
                                                    onOpenFolder = { onOpenFolder(folder) },
                                                    onLongPressFolder = {
                                                        onLongPressFolder(folder, measuredBoundsById[itemId] ?: Rect.Zero)
                                                    },
                                                    onRemoveFolderFromScreen = { onRemoveCellFromScreen(itemId) },
                                                    onBoundsMeasured = { rect -> measuredBoundsById[itemId] = rect },
                                                    onHeroSlotBoundsMeasured = { slotIdx, rect ->
                                                        measuredHeroSlotBounds["$itemId#$slotIdx"] = rect
                                                    },
                                                    onRemoveBadgeBoundsMeasured = { rect -> measuredRemoveBadgeById[itemId] = rect },
                                                )
                                            }
                                        }

                                        else -> {
                                            if (app != null) {
                                                val cellCallbacks = remember(wiggling, isGloballyDragged, allowUninstall, itemId) {
                                                    IconCallbacks(
                                                        wiggling = wiggling && !isGloballyDragged,
                                                        allowUninstall = allowUninstall,
                                                        onLongPress = { a, bounds -> onLongPressApp(a, bounds, itemId) },
                                                        onRemove = { onRemoveCellFromScreen(itemId) },
                                                        removeRemovesFromScreen = true,
                                                    )
                                                }
                                                GlassIcon(
                                                    app = app,
                                                    callbacks = cellCallbacks,
                                                    iconSize = effectiveIconSize,
                                                    maxLabelWidth = safeLabelMaxWidth,
                                                    showLabel = config.home.showLabels,
                                                    gridManagedGestures = true,
                                                    onBoundsMeasured = { rect -> measuredBoundsById[itemId] = rect },
                                                    onRemoveBadgeBoundsMeasured = { rect -> measuredRemoveBadgeById[itemId] = rect },
                                                    modifier = Modifier.testTag("glass-app-${app.packageName}"),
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
}

/**
 * Luminous Left & Right Edge Portal Strips displayed while dragging an icon, folder, or widget:
 * subtly hints that dragging to the screen edge switches desktops, and lights up with a radial
 * specular fill as the 250ms edge-dwell switch charges!
 */
@Composable
private fun GlassCrossDesktopEdgePortals(
    showLeftHint: Boolean,
    showRightHint: Boolean,
    leftActive: Boolean,
    rightActive: Boolean,
    dwellProgress: Float,
    accent: Color,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(11f),
    ) {
        if (showLeftHint) {
            val prog = if (leftActive) dwellProgress.coerceIn(0f, 1f) else 0f
            Canvas(
                modifier = Modifier
                    .align(AbsoluteAlignment.CenterLeft)
                    .width(if (leftActive) 34.dp else 14.dp)
                    .fillMaxHeight(0.68f),
            ) {
                val baseAlpha = if (leftActive) (0.26f + 0.42f * prog) else 0.10f
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            accent.copy(alpha = baseAlpha),
                            Color.Transparent,
                        ),
                    ),
                    cornerRadius = CornerRadius(24.dp.toPx()),
                )
                if (leftActive) {
                    val barH = size.height * (0.22f + 0.78f * prog)
                    drawRoundRect(
                        color = accent.copy(alpha = 0.88f),
                        topLeft = Offset(3.dp.toPx(), (size.height - barH) * 0.5f),
                        size = Size(3.5.dp.toPx(), barH),
                        cornerRadius = CornerRadius(4.dp.toPx()),
                    )
                }
            }
        }

        if (showRightHint) {
            val prog = if (rightActive) dwellProgress.coerceIn(0f, 1f) else 0f
            Canvas(
                modifier = Modifier
                    .align(AbsoluteAlignment.CenterRight)
                    .width(if (rightActive) 34.dp else 14.dp)
                    .fillMaxHeight(0.68f),
            ) {
                val baseAlpha = if (rightActive) (0.26f + 0.42f * prog) else 0.10f
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            accent.copy(alpha = baseAlpha),
                        ),
                    ),
                    cornerRadius = CornerRadius(24.dp.toPx()),
                )
                if (rightActive) {
                    val barH = size.height * (0.22f + 0.78f * prog)
                    drawRoundRect(
                        color = accent.copy(alpha = 0.88f),
                        topLeft = Offset(size.width - 6.5.dp.toPx(), (size.height - barH) * 0.5f),
                        size = Size(3.5.dp.toPx(), barH),
                        cornerRadius = CornerRadius(4.dp.toPx()),
                    )
                }
            }
        }
    }
}

/**
 * 120Hz Pager-Level Floating Drag Preview rendered above `HorizontalPager` so dragged shortcuts,
 * folders, and widgets glide seamlessly across page boundaries without clipping!
 */
@Composable
private fun GlassFloatingCrossPageDragGhost(
    snapshot: CrossPageDragSnapshot,
    fingerRoot: Offset,
    rootOrigin: Offset,
    byKey: Map<String, AppEntry>,
    showLabel: Boolean,
    allowUninstall: Boolean,
    accent: Color,
) {
    val topLeftInOverlay = fingerRoot - snapshot.grabOffsetPx - rootOrigin

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .zIndex(12f)
            .size(snapshot.slotWidthDp, snapshot.slotHeightDp)
            .graphicsLayer {
                translationX = topLeftInOverlay.x
                translationY = topLeftInOverlay.y
                scaleX = 1.08f
                scaleY = 1.08f
            },
    ) {
        val cell = snapshot.cellSnapshot
        val widget = snapshot.widgetSnapshot
        when {
            cell != null && cell.kind == GlassDesktopCell.KIND_FOLDER && cell.folder != null -> {
                val folderApps = remember(cell.folder.appKeys, byKey) {
                    cell.folder.appKeys.mapNotNull { byKey[it] }
                }
                GlassDesktopFolderTile(
                    folder = cell.folder,
                    resolvedApps = folderApps,
                    wiggling = false,
                    iconSize = snapshot.iconSizeDp,
                    maxLabelWidth = snapshot.maxLabelWidthDp,
                    showLabel = showLabel,
                    accent = accent,
                    slotWidthDp = snapshot.slotWidthDp,
                    slotHeightDp = snapshot.slotHeightDp,
                    gridManagedGestures = true,
                    onOpenFolder = {},
                    onLongPressFolder = {},
                    onRemoveFolderFromScreen = {},
                )
            }
            cell != null && cell.kind == GlassDesktopCell.KIND_APP -> {
                val app = byKey[cell.appKey]
                if (app != null) {
                    val ghostCallbacks = remember(allowUninstall) {
                        IconCallbacks(
                            wiggling = false,
                            allowUninstall = allowUninstall,
                            onLongPress = { _, _ -> },
                            onRemove = {},
                        )
                    }
                    GlassIcon(
                        app = app,
                        callbacks = ghostCallbacks,
                        iconSize = snapshot.iconSizeDp,
                        maxLabelWidth = snapshot.maxLabelWidthDp,
                        showLabel = showLabel,
                        gridManagedGestures = true,
                    )
                }
            }
            widget != null -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp)
                        .specularGlass(
                            shape = RoundedCornerShape(24.dp),
                            accentTint = accent,
                            fillAlpha = 0.78f,
                            cornerRadiusDp = 24.dp,
                        )
                        .border(1.5.dp, accent.copy(alpha = 0.85f), RoundedCornerShape(24.dp)),
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 8.dp)
                            .size(width = 36.dp, height = 4.dp)
                            .clip(CircleShape)
                            .background(accent),
                    )
                }
            }
        }
    }
}

/**
 * Thumb-zone command capsule above the Dock with **Continuous 1-Swipe `[А–Я]` Alphabet Gesture**:
 * - Touching `[А–Я]` immediately opens the 120Hz Horizontal Gaussian Alphabet Wave without lifting your finger!
 * - Sliding horizontally across the screen scrubs letters `A..Z`; sliding upward into the app grid hovers icons
 *   and releasing launches the hovered app in a single continuous touch-slide-release motion!
 */
@Composable
private fun GlassThumbCommandBar(
    pager: PagerState,
    buckets: List<studio.alot.volna.launcher.home.wave.AlphabetBucket>,
    rootScreenWidthPx: Float,
    azWaveTopRootY: Float,
    azAppBoundsMap: Map<String, Rect>,
    byKey: Map<String, AppEntry>,
    accent: Color,
    onSearch: () -> Unit,
    onJumpToPage: (Int) -> Unit,
    onAzGestureUpdate: (active: Boolean, scrubbing: Boolean, selectedIdx: Int, rootX: Float, hoveredAppKey: String?) -> Unit,
    onAzQuickLaunchApp: (AppEntry) -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val pText = adaptivePrimaryTextColor()

    var pillBoundsInRoot by remember { mutableStateOf(Rect.Zero) }
    val currentWaveTopY by rememberUpdatedState(azWaveTopRootY)
    val marginPx = with(density) { 22.dp.toPx() }
    val hoverEnterThresholdPx = with(density) { 14.dp.toPx() }

    Box(Modifier.fillMaxWidth().height(IndicatorHeight), contentAlignment = Alignment.Center) {
        AnimatedContent(
            targetState = pager.isScrollInProgress,
            transitionSpec = { fadeIn(waveSpring()) togetherWith fadeOut(waveSpring()) },
            label = "indicator",
        ) { scrolling ->
            if (scrolling) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(GlassFill)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    repeat(pager.pageCount) { i ->
                        val selected = i == pager.currentPage
                        val dotW by animateDpAsState(
                            if (selected) 16.dp else 6.dp,
                            animationSpec = waveSpring(),
                            label = "dot",
                        )
                        Box(
                            Modifier
                                .size(width = dotW, height = 6.dp)
                                .clip(CircleShape)
                                .background(if (selected) accent else Color.White.copy(alpha = 0.38f)),
                        )
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .glassSurface(RoundedCornerShape(50))
                            .clickable(onClick = onSearch)
                            .padding(horizontal = 13.dp, vertical = 6.dp)
                            .testTag("open-drawer"),
                    ) {
                        SearchGlyph(size = 12.dp, color = pText)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.search), color = pText, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                        if (pager.pageCount > 1) {
                            Spacer(Modifier.width(9.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                repeat(pager.pageCount.coerceAtMost(8)) { i ->
                                    val sel = i == pager.currentPage
                                    val w by animateDpAsState(if (sel) 12.dp else 5.dp, animationSpec = waveSpring(), label = "restDot")
                                    Box(
                                        Modifier
                                            .size(width = w, height = 5.dp)
                                            .clip(CircleShape)
                                            .background(if (sel) accent else pText.copy(alpha = 0.30f))
                                            .clickable { onJumpToPage(i) },
                                    )
                                }
                            }
                        }
                    }

                    // Continuous 1-Swipe Alphabet Wave Trigger Capsule ([А–Я])
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .specularGlass(RoundedCornerShape(50), accentTint = accent, fillAlpha = 0.62f, cornerRadiusDp = 50.dp)
                            .onGloballyPositioned { pillBoundsInRoot = it.boundsInRoot() }
                            .pointerInput(buckets, rootScreenWidthPx) {
                                if (buckets.isEmpty()) return@pointerInput
                                val slop = viewConfiguration.touchSlop * 0.5f
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    down.consume()
                                    HapticsEngine.resetAlphabetScrub()

                                    val usableSpan = (rootScreenWidthPx - marginPx * 2f).coerceAtLeast(1f)
                                    fun indexForRootX(rx: Float): Int {
                                        val ratio = ((rx - marginPx) / usableSpan).coerceIn(0f, 0.9999f)
                                        return (ratio * buckets.size).toInt().coerceIn(0, buckets.lastIndex)
                                    }

                                    val downRootX = pillBoundsInRoot.left + down.position.x
                                    var movedHorizontally = false
                                    // Start on first letter on gentle touch, then map 1:1 to screen X the instant thumb glides!
                                    var activeIdx = 0
                                    var hoveredKey: String? = null
                                    HapticsEngine.stage1Snap(context)
                                    onAzGestureUpdate(true, true, activeIdx, downRootX, null)

                                    while (true) {
                                        val ev = awaitPointerEvent()
                                        val ptr = ev.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!ptr.pressed) {
                                            ptr.consume()
                                            break
                                        }
                                        ptr.consume()
                                        val rootX = pillBoundsInRoot.left + ptr.position.x
                                        val rootY = pillBoundsInRoot.top + ptr.position.y

                                        if (!movedHorizontally && abs(ptr.position.x - down.position.x) > slop) {
                                            movedHorizontally = true
                                        }

                                        val inUpperGridZone = rootY < (currentWaveTopY - hoverEnterThresholdPx)
                                        if (inUpperGridZone) {
                                            // Freeze active letter while thumb explores the 4-column app grid above!
                                            val activeBucketKeys = buckets[activeIdx].apps.map { it.first.key }.toSet()
                                            val matchedKey = azAppBoundsMap.entries
                                                .firstOrNull { (k, rect) -> k in activeBucketKeys && rect.inflate(10f).contains(Offset(rootX, rootY)) }
                                                ?.key
                                            if (matchedKey != hoveredKey) {
                                                hoveredKey = matchedKey
                                                if (matchedKey != null) HapticsEngine.swipeTensionTick(context)
                                            }
                                        } else {
                                            hoveredKey = null
                                            if (movedHorizontally) {
                                                val nextIdx = indexForRootX(rootX)
                                                if (nextIdx != activeIdx) {
                                                    activeIdx = nextIdx
                                                    HapticsEngine.alphabetTick(context, nextIdx)
                                                }
                                            }
                                        }
                                        onAzGestureUpdate(true, true, activeIdx, rootX, hoveredKey)
                                    }

                                    HapticsEngine.resetAlphabetScrub()
                                    val finalHoveredApp = hoveredKey?.let { byKey[it] }
                                    if (finalHoveredApp != null) {
                                        onAzQuickLaunchApp(finalHoveredApp)
                                    } else {
                                        // Keep the letter card pinned open so the user can tap any app!
                                        onAzGestureUpdate(true, false, activeIdx, -1f, null)
                                    }
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .testTag("glass-az-btn"),
                    ) {
                        Text(
                            text = stringResource(R.string.glass_tab_az),
                            color = accent,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Dock(
    apps: List<AppEntry>,
    configuredIconSize: Int,
    callbacks: IconCallbacks,
    onReorderDock: ((List<String>) -> Unit)? = null,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val visibleDockApps = remember(apps) { apps.take(MAX_DOCK) }
    val latestPkgs by androidx.compose.runtime.rememberUpdatedState(visibleDockApps.map { it.packageName })
    val latestOnReorder by androidx.compose.runtime.rememberUpdatedState(onReorderDock)
    var draggingDockPkg by remember { mutableStateOf<String?>(null) }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }

    BoxWithConstraints(
        modifier = Modifier
            .padding(horizontal = 14.dp)
            .padding(bottom = DockBottomGap)
            .fillMaxWidth()
            .height(DockHeight)
            .glassSurface(RoundedCornerShape(28.dp))
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (visibleDockApps.isEmpty()) {
            Text(stringResource(R.string.dock_empty), color = adaptivePrimaryTextColor().copy(alpha = 0.75f), fontSize = 13.sp)
        } else {
            val slotW = maxWidth / visibleDockApps.size.coerceAtLeast(4)
            val slotStepPx = with(density) { (maxWidth / visibleDockApps.size.coerceAtLeast(1)).toPx().coerceAtLeast(44.dp.toPx()) }
            val dockIconSize = minOf(
                configuredIconSize.dp.coerceIn(40.dp, 50.dp),
                slotW * 0.72f,
                DockHeight - 24.dp,
            ).coerceIn(38.dp, 50.dp)

            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                visibleDockApps.forEach { app ->
                    key(app.packageName) {
                        val isDraggingThis = draggingDockPkg == app.packageName
                        GlassIcon(
                            app = app,
                            callbacks = callbacks,
                            iconSize = dockIconSize,
                            showLabel = false,
                            modifier = Modifier
                                .zIndex(if (isDraggingThis) 4f else 0f)
                                .graphicsLayer {
                                    if (isDraggingThis) {
                                        translationX = dragOffsetPx.coerceIn(-slotStepPx * 0.85f, slotStepPx * 0.85f)
                                        scaleX = 1.10f
                                        scaleY = 1.10f
                                    }
                                }
                                .then(
                                    if (callbacks.wiggling && visibleDockApps.size > 1 && onReorderDock != null) {
                                        Modifier.pointerInput(app.packageName, slotStepPx) {
                                            detectHorizontalDragGestures(
                                                onDragStart = {
                                                    draggingDockPkg = app.packageName
                                                    dragOffsetPx = 0f
                                                    HapticsEngine.swipeTensionTick(context)
                                                },
                                                onDragEnd = {
                                                    draggingDockPkg = null
                                                    dragOffsetPx = 0f
                                                },
                                                onDragCancel = {
                                                    draggingDockPkg = null
                                                    dragOffsetPx = 0f
                                                },
                                            ) { change, dragAmount ->
                                                change.consume()
                                                dragOffsetPx += dragAmount
                                                while (kotlin.math.abs(dragOffsetPx) >= slotStepPx * 0.72f) {
                                                    val step = if (dragOffsetPx > 0f) 1 else -1
                                                    val curList = latestPkgs
                                                    val curIdx = curList.indexOf(app.packageName)
                                                    val nextIdx = (curIdx + step).coerceIn(0, curList.lastIndex)
                                                    if (curIdx >= 0 && nextIdx != curIdx) {
                                                        HapticsEngine.alphabetTick(context, nextIdx)
                                                        latestOnReorder?.invoke(
                                                            studio.alot.volna.launcher.home.wave.moveItemInOrderedList(
                                                                curList,
                                                                curIdx,
                                                                nextIdx,
                                                            ),
                                                        )
                                                        dragOffsetPx -= step * slotStepPx * 0.72f
                                                    } else {
                                                        dragOffsetPx = dragOffsetPx.coerceIn(-slotStepPx * 0.35f, slotStepPx * 0.35f)
                                                        break
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        Modifier
                                    },
                                )
                                .testTag("favorite-${app.packageName}"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditBar(
    visible: Boolean,
    currentPagerPage: Int,
    canDeleteCurrentPage: Boolean,
    currentColumns: Int,
    showLabels: Boolean,
    showFoldModeToggle: Boolean = false,
    isFoldBookSpread: Boolean = true,
    onToggleFoldSpreadMode: (() -> Unit)? = null,
    onSetColumns: ((Int) -> Unit)?,
    onToggleLabels: (() -> Unit)?,
    onAddShortcut: () -> Unit,
    onAddFolder: () -> Unit,
    onAddWidget: () -> Unit,
    onAddPage: () -> Unit,
    onDeleteCurrentPage: () -> Unit,
    onResetSmartFolders: () -> Unit,
    onDone: () -> Unit,
) {
    if (!visible) return
    val context = LocalContext.current
    val accent = MaterialTheme.colorScheme.primary
    val primaryText = adaptivePrimaryTextColor()
    val openCustomize = LocalOpenCustomize.current
    var optionsDialogOpen by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(scrollState, enabled = scrollState.maxValue > 0),
        ) {
            GlassPill(stringResource(R.string.glass_add_shortcut)) {
                HapticsEngine.stage1Snap(context)
                onAddShortcut()
            }
            GlassPill(stringResource(R.string.glass_add_folder)) {
                HapticsEngine.stage1Snap(context)
                onAddFolder()
            }
            GlassPill(stringResource(R.string.glass_add_widget)) {
                HapticsEngine.stage1Snap(context)
                onAddWidget()
            }
            if (showFoldModeToggle && onToggleFoldSpreadMode != null) {
                GlassPill(
                    text = if (isFoldBookSpread) {
                        stringResource(R.string.glass_fold_spread_chip)
                    } else {
                        stringResource(R.string.glass_fold_unified_chip)
                    },
                ) {
                    HapticsEngine.stage1Snap(context)
                    onToggleFoldSpreadMode()
                }
            }
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .glassSurface(CircleShape)
                .clickable {
                    HapticsEngine.stage1Snap(context)
                    optionsDialogOpen = true
                },
        ) {
            Text(
                text = "•••",
                color = primaryText,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
            )
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .height(34.dp)
                .clip(RoundedCornerShape(17.dp))
                .background(accent.copy(alpha = 0.22f))
                .border(1.dp, accent.copy(alpha = 0.58f), RoundedCornerShape(17.dp))
                .clickable {
                    HapticsEngine.stage1Snap(context)
                    onDone()
                }
                .padding(horizontal = 13.dp),
        ) {
            Text(
                text = stringResource(R.string.done),
                color = accent,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
            )
        }
    }

    if (optionsDialogOpen) {
        VolnaGlassDialog(
            onDismissRequest = { optionsDialogOpen = false },
            accent = accent,
            maxWidth = 380.dp,
        ) {
            VolnaDialogHeader(
                title = stringResource(R.string.glass_workspace_options_title),
                accent = accent,
                badgeText = "${currentPagerPage + 1}",
                onClose = { optionsDialogOpen = false },
            )

            // Grid columns & Labels quick row
            if (onSetColumns != null || onToggleLabels != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (onSetColumns != null) {
                        listOf(4, 5).forEach { col ->
                            val active = currentColumns == col
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(if (active) accent.copy(alpha = 0.20f) else primaryText.copy(alpha = 0.06f))
                                    .border(
                                        width = if (active) 1.1.dp else 0.8.dp,
                                        color = if (active) accent.copy(alpha = 0.65f) else primaryText.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(13.dp),
                                    )
                                    .clickable {
                                        HapticsEngine.stage1Snap(context)
                                        onSetColumns(col)
                                    },
                            ) {
                                Text(
                                    text = "${col}×",
                                    color = if (active) accent else primaryText,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    if (onToggleLabels != null) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1.35f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(if (showLabels) accent.copy(alpha = 0.20f) else primaryText.copy(alpha = 0.06f))
                                .border(
                                    width = if (showLabels) 1.1.dp else 0.8.dp,
                                    color = if (showLabels) accent.copy(alpha = 0.65f) else primaryText.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(13.dp),
                                )
                                .clickable {
                                    HapticsEngine.stage1Snap(context)
                                    onToggleLabels()
                                }
                                .padding(horizontal = 8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.glass_labels_chip),
                                color = if (showLabels) accent else MutedFrostText,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                EditOptionSheetRow(text = stringResource(R.string.glass_add_page), accent = accent) {
                    optionsDialogOpen = false
                    onAddPage()
                }
                EditOptionSheetRow(text = stringResource(R.string.glass_smart_folders_reset)) {
                    optionsDialogOpen = false
                    onResetSmartFolders()
                }
                if (openCustomize != null) {
                    EditOptionSheetRow(
                        text = stringResource(R.string.customize),
                        modifier = Modifier.testTag("open-customize"),
                    ) {
                        optionsDialogOpen = false
                        openCustomize()
                    }
                }
                EditOptionSheetRow(text = stringResource(R.string.wallpaper)) {
                    optionsDialogOpen = false
                    openSystemScreen(context, Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), null))
                }
                EditOptionSheetRow(text = stringResource(R.string.change_home_app)) {
                    optionsDialogOpen = false
                    openSystemScreen(context, Intent(Settings.ACTION_HOME_SETTINGS))
                }
                if (canDeleteCurrentPage) {
                    EditOptionSheetRow(
                        text = stringResource(R.string.glass_delete_page),
                        isDestructive = true,
                    ) {
                        optionsDialogOpen = false
                        onDeleteCurrentPage()
                    }
                }
            }

            VolnaDialogSecondaryButton(
                text = stringResource(R.string.done),
                onClick = { optionsDialogOpen = false },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun EditOptionSheetRow(
    text: String,
    accent: Color? = null,
    isDestructive: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()
    val isDark = studio.alot.volna.launcher.theme.LocalIsDarkTheme.current
    val dangerTint = if (isDark) Color(0xFFFF7B72) else Color(0xFFDC2626)
    val neutralTint = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val rowTint = when {
        isDestructive -> dangerTint
        accent != null -> accent
        else -> neutralTint
    }
    val textColor = when {
        isDestructive -> dangerTint
        accent != null -> primaryText
        else -> primaryText.copy(alpha = 0.92f)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .volnaTintedGlassSurface(
                shape = RoundedCornerShape(15.dp),
                cornerRadiusDp = 15.dp,
                tint = rowTint,
                prominent = accent != null || isDestructive,
            )
            .clickable {
                HapticsEngine.stage1Snap(context)
                onClick()
            }
            .padding(horizontal = 14.dp),
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        ChevronRightGlyph(size = 11.dp, color = if (isDestructive) dangerTint else (accent ?: MutedFrostText))
    }
}

private fun openSystemScreen(context: Context, intent: Intent) {
    runCatching { context.startActivity(intent) }
        .onFailure { Toast.makeText(context, R.string.not_available, Toast.LENGTH_SHORT).show() }
}

@Composable
private fun GlassPill(text: String, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .height(34.dp)
            .glassSurface(RoundedCornerShape(17.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp),
    ) {
        Text(
            text = text,
            color = adaptivePrimaryTextColor(),
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
