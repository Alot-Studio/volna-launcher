package studio.alot.volna.launcher.home.wave

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import studio.alot.volna.launcher.core.FoldAppPairSpec
import studio.alot.volna.launcher.core.VolnaSpatialContinuum
import studio.alot.volna.launcher.theme.VolnaButtonTone
import studio.alot.volna.launcher.theme.VolnaDialogHeader
import studio.alot.volna.launcher.theme.VolnaGlassButton
import studio.alot.volna.launcher.theme.VolnaGlassDialog
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import studio.alot.volna.launcher.R
import studio.alot.volna.launcher.core.AppEntry
import studio.alot.volna.launcher.core.NotificationDot
import studio.alot.volna.launcher.core.BoundSecondaryAction
import studio.alot.volna.launcher.core.HapticsEngine
import studio.alot.volna.launcher.core.InlineFolderState
import studio.alot.volna.launcher.core.InlineNotificationItem
import studio.alot.volna.launcher.core.LauncherNotificationHub
import studio.alot.volna.launcher.core.NotificationOverloadAnalyzer
import studio.alot.volna.launcher.core.rememberVolnaPartitionedNotifications
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import studio.alot.volna.launcher.core.WaveStateRepository
import studio.alot.volna.launcher.core.LauncherConfig
import studio.alot.volna.launcher.core.PopupWidgetBinding
import studio.alot.volna.launcher.core.WaveLauncherState
import studio.alot.volna.launcher.core.openApp
import studio.alot.volna.launcher.core.rememberAppIcon
import studio.alot.volna.launcher.home.glass.SearchGlyph
import studio.alot.volna.launcher.theme.LocalIsDarkTheme
import studio.alot.volna.launcher.theme.MutedFrostText
import studio.alot.volna.launcher.theme.adaptiveIconJewelFrame
import studio.alot.volna.launcher.theme.adaptivePrimaryTextColor
import studio.alot.volna.launcher.theme.specularGlass

/**
 * Custom vector glyph for side-by-side Split-Screen multi-window launch on Foldables & Tablets.
 */
@Composable
fun SplitScreenVectorGlyph(size: Dp, color: Color) {
    Canvas(Modifier.size(size)) {
        val stroke = 1.6.dp.toPx()
        val gap = 2.2.dp.toPx()
        val halfW = (this.size.width - gap) / 2f
        val r = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        drawRoundRect(
            color = color,
            topLeft = Offset(0f, 1.dp.toPx()),
            size = Size(halfW, this.size.height - 2.dp.toPx()),
            cornerRadius = r,
            style = Stroke(width = stroke),
        )
        drawRoundRect(
            color = color.copy(alpha = 0.72f),
            topLeft = Offset(halfW + gap, 1.dp.toPx()),
            size = Size(halfW, this.size.height - 2.dp.toPx()),
            cornerRadius = r,
            style = Stroke(width = stroke),
        )
    }
}

/**
 * Responsive 1/2/3-Column Favorites, Inline Folders & Active Notifications renderer for the
 * Action Wing on Unfolded Foldables, Tabletop Flex decks, and Studio Tablets.
 */
@Composable
fun VolnaActionWingFavoritesSection(
    columns: Int,
    favoriteApps: List<AppEntry>,
    visibleApps: List<AppEntry>,
    mergedInlineFolders: List<InlineFolderState>,
    nonFavoriteNotifyingApps: List<AppEntry>,
    waveState: WaveLauncherState,
    config: LauncherConfig,
    activeMindfulPkgs: Set<String>,
    notificationsByPkg: Map<String, List<InlineNotificationItem>>,
    legacyDots: Set<String>,
    accent: Color,
    onLongPressApp: (AppEntry) -> Unit,
    onOpenPopupWidget: (String, PopupWidgetBinding) -> Unit,
    onOpenSearch: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val safeCols = columns.coerceIn(1, 3)
    val rawLiveNotifs by LauncherNotificationHub.byPackage.collectAsState()
    val connectedBridgeForSpam by LauncherNotificationHub.connectedDeviceBridge.collectAsState()
    val excludedBridgePkg = connectedBridgeForSpam?.takeIf {
        it.sendFilesIntent != null || it.sendClipboardIntent != null
    }?.packageName
    val spamPartition = rememberVolnaPartitionedNotifications(
        rawByPkg = rawLiveNotifs,
        waveState = waveState,
        excludedBridgePkg = excludedBridgePkg,
    )

    Column(modifier = modifier.fillMaxWidth()) {
        if (safeCols == 1) {
            favoriteApps.forEach { app ->
                key(app.key) {
                    val notifs = notificationsByPkg[app.packageName].orEmpty()
                    WaveFavoriteAppRow(
                        app = app,
                        displayLabel = waveState.customNames[app.packageName] ?: app.label,
                        isMindful = app.packageName in activeMindfulPkgs,
                        rowDensity = waveState.ergonomics.rowDensity,
                        iconSizeDp = config.home.iconSize,
                        showLabel = config.home.showLabels,
                        notifications = notifs,
                        hasNotificationDot = notifs.isNotEmpty() || app.packageName in legacyDots,
                        popupBinding = waveState.popupWidgets[app.packageName],
                        secondaryAction = waveState.secondaryActions[app.packageName],
                        accent = accent,
                        onLongPressApp = onLongPressApp,
                        onOpenPopupWidget = onOpenPopupWidget,
                        onTriggerQuickNote = { onOpenSearch(". ") },
                        isEphemeralNotificationRow = true,
                        hiddenSpamItems = spamPartition.spamByPkg[app.packageName].orEmpty(),
                    )
                }
            }
        } else {
            favoriteApps.chunked(safeCols).forEach { rowApps ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    rowApps.forEach { app ->
                        key(app.key) {
                            val notifs = notificationsByPkg[app.packageName].orEmpty()
                            WaveFavoriteAppRow(
                                app = app,
                                displayLabel = waveState.customNames[app.packageName] ?: app.label,
                                isMindful = app.packageName in activeMindfulPkgs,
                                rowDensity = waveState.ergonomics.rowDensity,
                                iconSizeDp = config.home.iconSize,
                                showLabel = config.home.showLabels,
                                notifications = notifs,
                                hasNotificationDot = notifs.isNotEmpty() || app.packageName in legacyDots,
                                popupBinding = waveState.popupWidgets[app.packageName],
                                secondaryAction = waveState.secondaryActions[app.packageName],
                                accent = accent,
                                onLongPressApp = onLongPressApp,
                                onOpenPopupWidget = onOpenPopupWidget,
                                onTriggerQuickNote = { onOpenSearch(". ") },
                                hiddenSpamItems = spamPartition.spamByPkg[app.packageName].orEmpty(),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    repeat(safeCols - rowApps.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        mergedInlineFolders.forEach { folder ->
            val folderApps = folder.apps.mapNotNull { pkg -> visibleApps.firstOrNull { it.packageName == pkg } }
            WaveInlineFolderRow(
                folder = folder,
                resolvedApps = folderApps,
                customNames = waveState.customNames,
                mindfulApps = activeMindfulPkgs,
                notificationsByPkg = notificationsByPkg,
                rowDensity = waveState.ergonomics.rowDensity,
                iconSizeDp = config.home.iconSize,
                accent = accent,
                onLongPressApp = onLongPressApp,
                onOpenPopupWidget = onOpenPopupWidget,
                onTriggerQuickNote = { onOpenSearch(". ") },
                spamByPkg = spamPartition.spamByPkg,
            )
        }

        val context = LocalContext.current
        val connectedBridge by LauncherNotificationHub.connectedDeviceBridge.collectAsState()
        val activeBridge = connectedBridge?.takeIf {
            it.packageName !in waveState.mutedBottomNotificationPackages &&
                (it.sendFilesIntent != null || it.sendClipboardIntent != null)
        }
        val regularNotifyingApps = remember(nonFavoriteNotifyingApps, activeBridge?.packageName) {
            if (activeBridge != null) {
                nonFavoriteNotifyingApps.filterNot { it.packageName == activeBridge.packageName }
            } else {
                nonFavoriteNotifyingApps
            }
        }

        var waveDetoxOpen by remember { mutableStateOf(false) }
        val hasSpamOrPrompt = spamPartition.totalSpamCount > 0 || spamPartition.autoPromptCandidate != null
        if (waveState.showHomeNotificationsPanel && (regularNotifyingApps.isNotEmpty() || hasSpamOrPrompt || waveDetoxOpen)) {
            val regularNotifsMap = remember(
                regularNotifyingApps,
                notificationsByPkg,
                waveState.mutedBottomNotificationPackages,
                waveState.mutedNotificationChannels,
            ) {
                regularNotifyingApps.associate { app ->
                    app.packageName to notificationsByPkg[app.packageName].orEmpty().filterNot { item ->
                        NotificationOverloadAnalyzer.isChannelMuted(
                            packageName = app.packageName,
                            channelId = item.channelId,
                            mutedPackages = waveState.mutedBottomNotificationPackages,
                            mutedChannels = waveState.mutedNotificationChannels,
                        )
                    }
                }.filterValues { it.isNotEmpty() }
            }
            val inspectorNotifsMap = remember(rawLiveNotifs, activeBridge?.packageName) {
                rawLiveNotifs.filter { (pkg, list) -> list.isNotEmpty() && pkg != activeBridge?.packageName }
            }
            val waveOverloadReport = remember(
                regularNotifsMap,
                waveState.calmOverloadDigestEnabled,
                waveState.priorityNotificationChannels,
            ) {
                NotificationOverloadAnalyzer.analyze(
                    activeByPkg = regularNotifsMap,
                    calmDigestEnabled = waveState.calmOverloadDigestEnabled,
                    priorityChannels = waveState.priorityNotificationChannels,
                )
            }
            val waveDialogReport = remember(
                inspectorNotifsMap,
                waveState.calmOverloadDigestEnabled,
                waveState.priorityNotificationChannels,
            ) {
                NotificationOverloadAnalyzer.analyze(
                    activeByPkg = inspectorNotifsMap,
                    calmDigestEnabled = waveState.calmOverloadDigestEnabled,
                    priorityChannels = waveState.priorityNotificationChannels,
                )
            }
            var waveExpandAllNoise by remember { mutableStateOf(false) }

            if (waveDetoxOpen) {
                VolnaNotificationDetoxDialog(
                    report = waveDialogReport,
                    allApps = visibleApps,
                    waveState = waveState,
                    accent = accent,
                    onDismiss = { waveDetoxOpen = false },
                )
            }

            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 2.dp),
            ) {
                Text(
                    text = stringResource(R.string.active_notifications_section),
                    color = MutedFrostText,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(R.string.notif_detox_action_chip),
                    color = accent,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            waveDetoxOpen = true
                        }
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }

            val visibleAppsToShow = if (waveOverloadReport.isOverloaded && !waveExpandAllNoise) {
                val prioSet = waveOverloadReport.priorityConversationPackages.toSet()
                regularNotifyingApps.filter { it.packageName in prioSet }.take(2)
            } else {
                regularNotifyingApps
            }

            visibleAppsToShow.forEach { app ->
                key(app.key) {
                    val notifs = regularNotifsMap[app.packageName].orEmpty()
                    WaveFavoriteAppRow(
                        app = app,
                        displayLabel = waveState.customNames[app.packageName] ?: app.label,
                        isMindful = app.packageName in activeMindfulPkgs,
                        rowDensity = waveState.ergonomics.rowDensity,
                        iconSizeDp = config.home.iconSize,
                        showLabel = config.home.showLabels,
                        notifications = notifs,
                        hasNotificationDot = true,
                        popupBinding = waveState.popupWidgets[app.packageName],
                        secondaryAction = waveState.secondaryActions[app.packageName],
                        accent = accent,
                        onLongPressApp = onLongPressApp,
                        onOpenPopupWidget = onOpenPopupWidget,
                        onTriggerQuickNote = { onOpenSearch(". ") },
                        hiddenSpamItems = spamPartition.spamByPkg[app.packageName].orEmpty(),
                    )
                }
            }

            val tuckedAppsCount = regularNotifyingApps.size - visibleAppsToShow.size
            if (waveOverloadReport.isOverloaded && (tuckedAppsCount > 0 || waveExpandAllNoise)) {
                Spacer(Modifier.height(4.dp))
                val shownItemCount = visibleAppsToShow.sumOf { notificationsByPkg[it.packageName]?.size ?: 0 }
                val hiddenNotifCount = (waveOverloadReport.totalCount - shownItemCount).coerceAtLeast(1)
                VolnaCalmNotificationDigestBar(
                    hiddenCount = hiddenNotifCount,
                    hasShownPriorityCardAbove = visibleAppsToShow.isNotEmpty(),
                    expanded = waveExpandAllNoise,
                    accent = accent,
                    onToggleExpand = { waveExpandAllNoise = !waveExpandAllNoise },
                    onOpenDetox = { waveDetoxOpen = true },
                )
            }

            if (spamPartition.autoPromptCandidate != null) {
                Spacer(Modifier.height(4.dp))
                VolnaAutoSpamPromptBanner(
                    candidate = spamPartition.autoPromptCandidate,
                    allApps = visibleApps,
                    customNames = waveState.customNames,
                    accent = accent,
                )
            }

            if (spamPartition.allSpamItems.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                VolnaSpamFilterCapsule(
                    spamItems = spamPartition.allSpamItems,
                    allApps = visibleApps,
                    customNames = waveState.customNames,
                    accent = accent,
                    onOpenSettings = { waveDetoxOpen = true },
                )
            }
        }

        // KDE Connect Bridge Card ALWAYS AT THE VERY BOTTOM in Wave Pro mode!
        if (activeBridge != null) {
            val bridgeApp = visibleApps.firstOrNull { it.packageName == activeBridge.packageName }
                ?: nonFavoriteNotifyingApps.firstOrNull { it.packageName == activeBridge.packageName }
            if (bridgeApp != null) {
                Spacer(Modifier.height(8.dp))
                WaveKdeConnectBottomBridgeCard(
                    app = bridgeApp,
                    displayLabel = waveState.customNames[bridgeApp.packageName] ?: bridgeApp.label,
                    bridge = activeBridge,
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

/**
 * Floating Specular Glass Multitasking Taskbar Dock for Unfolded Foldables & Tablets:
 * Combines a quick Universal Search & GigaAM Voice pill, pinned favorites, a frosted separator,
 * live recent multitasking apps, and 1-tap Settings.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VolnaTabletTaskbarDock(
    pinnedApps: List<AppEntry>,
    recentApps: List<AppEntry>,
    notificationsByPkg: Map<String, List<InlineNotificationItem>>,
    legacyDots: Set<String>,
    accent: Color,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    allApps: List<AppEntry> = emptyList(),
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val primaryText = adaptivePrimaryTextColor()
    val density = LocalDensity.current
    val iconPx = remember(density) { with(density) { 38.dp.roundToPx() } }
    val miniPairPx = remember(density) { with(density) { 24.dp.roundToPx() } }
    val waveState by WaveStateRepository.state.collectAsState()

    val candidateApps = remember(allApps, pinnedApps, recentApps) {
        if (allApps.isNotEmpty()) allApps else (pinnedApps + recentApps).distinctBy { it.packageName }
    }
    val byPkg = remember(candidateApps) { candidateApps.associateBy { it.packageName } }
    val resolvedPairs = remember(waveState.foldable.appPairs, byPkg) {
        waveState.foldable.appPairs.mapNotNull { spec ->
            val l = byPkg[spec.leftPackage] ?: return@mapNotNull null
            val r = byPkg[spec.rightPackage] ?: return@mapNotNull null
            Triple(spec, l, r)
        }
    }

    var pairDialogOpen by remember { mutableStateOf(false) }
    var pairPendingDelete by remember { mutableStateOf<FoldAppPairSpec?>(null) }
    var draggingWingApp by remember { mutableStateOf<AppEntry?>(null) }
    var draggingRightWing by remember { mutableStateOf(false) }
    val barScroll = rememberScrollState()

    if (draggingWingApp != null) {
        VolnaFoldSplitWingDropPopup(
            app = draggingWingApp!!,
            isRightHovered = draggingRightWing,
            accent = accent,
        )
    }

    if (pairDialogOpen && candidateApps.size >= 2) {
        VolnaAppPairCreatorDialog(
            allApps = candidateApps,
            customNames = waveState.customNames,
            accent = accent,
            onDismiss = { pairDialogOpen = false },
            onSavePair = { leftPkg, rightPkg ->
                pairDialogOpen = false
                val spec = FoldAppPairSpec(
                    id = "pair_${System.currentTimeMillis()}",
                    leftPackage = leftPkg,
                    rightPackage = rightPkg,
                )
                WaveStateRepository.update(context) { st ->
                    st.copy(
                        foldable = st.foldable.copy(
                            appPairs = (st.foldable.appPairs + spec).takeLast(4),
                        ),
                    )
                }
            },
        )
    }

    pairPendingDelete?.let { victim ->
        VolnaGlassDialog(
            onDismissRequest = { pairPendingDelete = null },
            accent = accent,
            maxWidth = 340.dp,
        ) {
            VolnaDialogHeader(
                title = stringResource(R.string.fold_app_pair_dialog_title),
                accent = accent,
                onClose = { pairPendingDelete = null },
            )
            VolnaGlassButton(
                text = stringResource(R.string.fold_app_pair_remove),
                accent = accent,
                tone = VolnaButtonTone.Destructive,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    pairPendingDelete = null
                    WaveStateRepository.update(context) { st ->
                        st.copy(
                            foldable = st.foldable.copy(
                                appPairs = st.foldable.appPairs.filterNot { it.id == victim.id },
                            ),
                        )
                    }
                },
            )
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            modifier = Modifier
                .widthIn(max = 880.dp)
                .specularGlass(
                    shape = RoundedCornerShape(28.dp),
                    accentTint = accent,
                    fillAlpha = if (isDark) 0.68f else 0.78f,
                    cornerRadiusDp = 28.dp,
                )
                .horizontalScroll(barScroll)
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .testTag("volna-tablet-taskbar"),
        ) {
            // 1. Compact Spotlight Search + Mic Pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(primaryText.copy(alpha = 0.08f))
                    .clickable {
                        HapticsEngine.stage1Snap(context)
                        onOpenSearch()
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("tablet-taskbar-search"),
            ) {
                SearchGlyph(size = 14.dp, color = accent)
                Text(
                    text = stringResource(R.string.search),
                    color = primaryText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                MicVectorGlyph(size = 13.dp, color = MutedFrostText)
            }

            // 2. Pinned Dock Apps (with upward Drag-to-Wing Split-Screen!)
            val shownPinned = pinnedApps.take(5)
            shownPinned.forEach { app ->
                TaskbarAppTile(
                    app = app,
                    iconPx = iconPx,
                    hasDot = notificationsByPkg[app.packageName]?.isNotEmpty() == true || app.packageName in legacyDots,
                    accent = accent,
                    onLongPressApp = onLongPressApp,
                    onWingDragState = { active, rightSide ->
                        draggingWingApp = if (active) app else null
                        if (active && rightSide != draggingRightWing) {
                            HapticsEngine.swipeTensionTick(context)
                        }
                        draggingRightWing = rightSide
                    },
                    onDropOnWing = { rightSide ->
                        draggingWingApp = null
                        VolnaSpatialContinuum.openAppInSplitScreen(context, app, preferRightHalf = rightSide)
                    },
                )
            }

            // 3. Frosted Divider + Live Multitasking Recents
            val shownRecents = recentApps.take(3)
            if (shownRecents.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(26.dp)
                        .background(primaryText.copy(alpha = 0.16f)),
                )
                shownRecents.forEach { app ->
                    TaskbarAppTile(
                        app = app,
                        iconPx = iconPx,
                        hasDot = notificationsByPkg[app.packageName]?.isNotEmpty() == true || app.packageName in legacyDots,
                        accent = accent,
                        onLongPressApp = onLongPressApp,
                        onWingDragState = { active, rightSide ->
                            draggingWingApp = if (active) app else null
                            if (active && rightSide != draggingRightWing) {
                                HapticsEngine.swipeTensionTick(context)
                            }
                            draggingRightWing = rightSide
                        },
                        onDropOnWing = { rightSide ->
                            draggingWingApp = null
                            VolnaSpatialContinuum.openAppInSplitScreen(context, app, preferRightHalf = rightSide)
                        },
                    )
                }
            }

            // 4. Saved 1-Tap Split-Screen App Pair Capsules + "+ Пара" Builder
            if (candidateApps.size >= 2) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(26.dp)
                        .background(primaryText.copy(alpha = 0.16f)),
                )
                resolvedPairs.forEach { (spec, leftApp, rightApp) ->
                    TaskbarAppPairCapsule(
                        leftApp = leftApp,
                        rightApp = rightApp,
                        miniIconPx = miniPairPx,
                        accent = accent,
                        onLaunchPair = {
                            VolnaSpatialContinuum.openAppPairInSplitScreen(context, leftApp, rightApp)
                        },
                        onLongPressPair = {
                            HapticsEngine.stage1Snap(context)
                            pairPendingDelete = spec
                        },
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(accent.copy(alpha = 0.14f))
                        .border(0.8.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(16.dp))
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            pairDialogOpen = true
                        }
                        .padding(horizontal = 9.dp, vertical = 7.dp),
                ) {
                    SplitScreenVectorGlyph(size = 13.dp, color = accent)
                    Text(
                        text = stringResource(R.string.fold_app_pair_add),
                        color = primaryText,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }

            // 5. Quick Settings Button
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(primaryText.copy(alpha = 0.07f))
                    .clickable {
                        HapticsEngine.stage1Snap(context)
                        onOpenSettings()
                    },
            ) {
                SlidersVectorGlyph(size = 15.dp, color = primaryText.copy(alpha = 0.85f))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TaskbarAppPairCapsule(
    leftApp: AppEntry,
    rightApp: AppEntry,
    miniIconPx: Int,
    accent: Color,
    onLaunchPair: () -> Unit,
    onLongPressPair: () -> Unit,
) {
    val leftBmp = rememberAppIcon(leftApp, miniIconPx)
    val rightBmp = rememberAppIcon(rightApp, miniIconPx)
    val primaryText = adaptivePrimaryTextColor()

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .height(38.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(primaryText.copy(alpha = 0.08f))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(15.dp))
            .combinedClickable(
                onClick = onLaunchPair,
                onLongClick = onLongPressPair,
            )
            .padding(horizontal = 7.dp),
    ) {
        if (leftBmp != null) {
            Image(
                bitmap = leftBmp,
                contentDescription = leftApp.label,
                modifier = Modifier.size(22.dp).clip(RoundedCornerShape(6.dp)),
            )
        }
        Box(
            modifier = Modifier
                .width(1.5.dp)
                .height(14.dp)
                .background(accent.copy(alpha = 0.65f)),
        )
        if (rightBmp != null) {
            Image(
                bitmap = rightBmp,
                contentDescription = rightApp.label,
                modifier = Modifier.size(22.dp).clip(RoundedCornerShape(6.dp)),
            )
        }
    }
}

@Composable
private fun VolnaFoldSplitWingDropPopup(
    app: AppEntry,
    isRightHovered: Boolean,
    accent: Color,
) {
    val primaryText = adaptivePrimaryTextColor()
    val isDark = LocalIsDarkTheme.current
    Popup(
        alignment = Alignment.TopCenter,
        properties = PopupProperties(focusable = false, clippingEnabled = false),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 54.dp)
                .height(220.dp),
        ) {
            listOf(false to stringResource(R.string.fold_drop_left_wing), true to stringResource(R.string.fold_drop_right_wing)).forEach { (isRight, title) ->
                val active = isRightHovered == isRight
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .specularGlass(
                            shape = RoundedCornerShape(28.dp),
                            accentTint = accent,
                            fillAlpha = if (active) (if (isDark) 0.82f else 0.90f) else 0.52f,
                            cornerRadiusDp = 28.dp,
                        )
                        .border(
                            width = if (active) 2.2.dp else 1.dp,
                            color = if (active) accent else primaryText.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(28.dp),
                        )
                        .padding(16.dp),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SplitScreenVectorGlyph(size = 24.dp, color = if (active) accent else primaryText.copy(alpha = 0.72f))
                        Text(
                            text = title,
                            color = if (active) accent else primaryText,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = app.label,
                            color = MutedFrostText,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VolnaAppPairCreatorDialog(
    allApps: List<AppEntry>,
    customNames: Map<String, String>,
    accent: Color,
    onDismiss: () -> Unit,
    onSavePair: (leftPkg: String, rightPkg: String) -> Unit,
) {
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()
    val density = LocalDensity.current
    val iconPx = remember(density) { with(density) { 30.dp.roundToPx() } }
    val sortedApps = remember(allApps, customNames) {
        allApps.distinctBy { it.packageName }
            .sortedBy { (customNames[it.packageName] ?: it.label).lowercase() }
    }
    var picked by remember { mutableStateOf<List<String>>(emptyList()) }
    val listScroll = rememberScrollState()

    VolnaGlassDialog(
        onDismissRequest = onDismiss,
        accent = accent,
        maxWidth = 420.dp,
    ) {
        VolnaDialogHeader(
            title = stringResource(R.string.fold_app_pair_dialog_title),
            accent = accent,
            badgeText = "${picked.size}/2",
            onClose = onDismiss,
        )
        Text(
            text = stringResource(R.string.fold_app_pair_dialog_sub),
            color = MutedFrostText,
            fontSize = 12.5.sp,
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 310.dp)
                .verticalScroll(listScroll),
        ) {
            sortedApps.forEach { app ->
                val idx = picked.indexOf(app.packageName)
                val isSelected = idx >= 0
                val bmp = rememberAppIcon(app, iconPx)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) accent.copy(alpha = 0.18f) else primaryText.copy(alpha = 0.05f))
                        .border(
                            width = if (isSelected) 1.1.dp else 0.6.dp,
                            color = if (isSelected) accent else primaryText.copy(alpha = 0.10f),
                            shape = RoundedCornerShape(14.dp),
                        )
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            picked = when {
                                isSelected -> picked - app.packageName
                                picked.size >= 2 -> listOf(picked[1], app.packageName)
                                else -> picked + app.packageName
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    if (bmp != null) {
                        Box(Modifier.size(30.dp).adaptiveIconJewelFrame(RoundedCornerShape(9.dp), accent)) {
                            Image(bitmap = bmp, contentDescription = null, modifier = Modifier.matchParentSize())
                        }
                    }
                    Text(
                        text = customNames[app.packageName] ?: app.label,
                        color = primaryText,
                        fontSize = 13.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (isSelected) {
                        Text(
                            text = if (idx == 0) "L" else "R",
                            color = accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }
        }
        if (picked.size == 2) {
            VolnaGlassButton(
                text = stringResource(R.string.fold_app_pair_save),
                accent = accent,
                tone = VolnaButtonTone.Tinted,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    HapticsEngine.stage1Snap(context)
                    onSavePair(picked[0], picked[1])
                },
            )
        }
    }
}

/**
 * 1-Tap Ergonomic Wing-Swap Capsule (`⇄ Крылья`) for unfolded Dual-Wing Foldables so users holding the
 * phone in their left or right hand can immediately pull the app list & notifications under their thumb.
 */
@Composable
fun VolnaWingSwapPill(
    swapped: Boolean,
    accent: Color,
    onToggleSwap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primaryText = adaptivePrimaryTextColor()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(if (swapped) accent.copy(alpha = 0.20f) else primaryText.copy(alpha = 0.08f))
            .border(0.9.dp, if (swapped) accent.copy(alpha = 0.55f) else primaryText.copy(alpha = 0.14f), RoundedCornerShape(50))
            .clickable(onClick = onToggleSwap)
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .testTag("fold-wing-swap-pill"),
    ) {
        Text(
            text = stringResource(R.string.fold_swap_wings_chip),
            color = if (swapped) accent else primaryText,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

/**
 * Tactile Desk Launchpad & Multitasking Control Deck for the bottom horizontal flat half of a
 * half-folded (`TABLETOP_FLEX` 90°..125°) Foldable sitting on a desk.
 */
@Composable
fun VolnaTabletopFlexDeskDeck(
    favoriteApps: List<AppEntry>,
    allApps: List<AppEntry>,
    customNames: Map<String, String>,
    appPairs: List<FoldAppPairSpec>,
    accent: Color,
    onOpenSearch: () -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()
    val density = LocalDensity.current
    val iconPx = remember(density) { with(density) { 40.dp.roundToPx() } }
    val miniPairPx = remember(density) { with(density) { 24.dp.roundToPx() } }
    val byPkg = remember(allApps) { allApps.associateBy { it.packageName } }
    val resolvedPairs = remember(appPairs, byPkg) {
        appPairs.mapNotNull { spec ->
            val l = byPkg[spec.leftPackage] ?: return@mapNotNull null
            val r = byPkg[spec.rightPackage] ?: return@mapNotNull null
            Triple(spec, l, r)
        }
    }
    var pairBuilderOpen by remember { mutableStateOf(false) }

    if (pairBuilderOpen && allApps.size >= 2) {
        VolnaAppPairCreatorDialog(
            allApps = allApps,
            customNames = customNames,
            accent = accent,
            onDismiss = { pairBuilderOpen = false },
            onSavePair = { lPkg, rPkg ->
                pairBuilderOpen = false
                val spec = FoldAppPairSpec(
                    id = "pair_${System.currentTimeMillis()}",
                    leftPackage = lPkg,
                    rightPackage = rPkg,
                )
                WaveStateRepository.update(context) { st ->
                    st.copy(foldable = st.foldable.copy(appPairs = (st.foldable.appPairs + spec).takeLast(4)))
                }
            },
        )
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .specularGlass(
                shape = RoundedCornerShape(26.dp),
                accentTint = accent,
                fillAlpha = 0.66f,
                cornerRadiusDp = 26.dp,
            )
            .padding(14.dp)
            .testTag("volna-tabletop-flex-deck"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.fold_tabletop_deck_title),
                color = primaryText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(accent.copy(alpha = 0.20f))
                    .border(1.dp, accent.copy(alpha = 0.50f), RoundedCornerShape(16.dp))
                    .clickable {
                        HapticsEngine.stage1Snap(context)
                        onOpenSearch()
                    }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                SearchGlyph(size = 13.dp, color = accent)
                Text(
                    text = stringResource(R.string.fold_tabletop_voice_btn),
                    color = primaryText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                MicVectorGlyph(size = 12.5.dp, color = accent)
            }
        }

        // Tactile 4-per-row Desk App Grid
        val shownApps = favoriteApps.ifEmpty { allApps }.take(8)
        shownApps.chunked(4).forEach { rowApps ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                rowApps.forEach { app ->
                    val bmp = rememberAppIcon(app, iconPx)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(primaryText.copy(alpha = 0.06f))
                            .combinedClickable(
                                onClick = {
                                    HapticsEngine.stage1Snap(context)
                                    openApp(context, app)
                                },
                                onLongClick = {
                                    HapticsEngine.stage1Snap(context)
                                    onLongPressApp(app)
                                },
                            )
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                    ) {
                        if (bmp != null) {
                            Box(Modifier.size(38.dp).adaptiveIconJewelFrame(RoundedCornerShape(11.5.dp), accent)) {
                                Image(bitmap = bmp, contentDescription = app.label, modifier = Modifier.matchParentSize())
                            }
                        }
                        Text(
                            text = customNames[app.packageName] ?: app.label,
                            color = primaryText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                repeat((4 - rowApps.size).coerceAtLeast(0)) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        // Saved Split-Screen App Pairs strip
        if (allApps.size >= 2) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                resolvedPairs.forEach { (spec, lApp, rApp) ->
                    TaskbarAppPairCapsule(
                        leftApp = lApp,
                        rightApp = rApp,
                        miniIconPx = miniPairPx,
                        accent = accent,
                        onLaunchPair = {
                            VolnaSpatialContinuum.openAppPairInSplitScreen(context, lApp, rApp)
                        },
                        onLongPressPair = {
                            WaveStateRepository.update(context) { st ->
                                st.copy(foldable = st.foldable.copy(appPairs = st.foldable.appPairs.filterNot { it.id == spec.id }))
                            }
                        },
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(primaryText.copy(alpha = 0.07f))
                        .border(0.8.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            pairBuilderOpen = true
                        }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                ) {
                    SplitScreenVectorGlyph(size = 13.dp, color = accent)
                    Text(
                        text = stringResource(R.string.fold_app_pair_add),
                        color = primaryText,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TaskbarAppTile(
    app: AppEntry,
    iconPx: Int,
    hasDot: Boolean,
    accent: Color,
    onLongPressApp: (AppEntry) -> Unit,
    onWingDragState: (active: Boolean, rightWing: Boolean) -> Unit = { _, _ -> },
    onDropOnWing: (rightWing: Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val bmp = rememberAppIcon(app, iconPx)
    var tileCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(44.dp)
            .onGloballyPositioned { tileCoords = it }
            .adaptiveIconJewelFrame(RoundedCornerShape(14.dp), accent)
            .pointerInput(app.key) {
                val upwardThresholdPx = with(density) { 26.dp.toPx() }
                val slop = viewConfiguration.touchSlop
                val screenWidthPx = context.resources.displayMetrics.widthPixels.coerceAtLeast(1)
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startPos = down.position
                    val downMs = System.currentTimeMillis()
                    var wingDragActive = false
                    var movedAny = false
                    var longFired = false

                    while (true) {
                        val ev = awaitPointerEvent()
                        val ptr = ev.changes.firstOrNull { it.id == down.id } ?: break
                        val winOrigin = tileCoords?.takeIf { it.isAttached }?.boundsInWindow()?.topLeft ?: Offset.Zero
                        val fingerWinX = winOrigin.x + ptr.position.x
                        val isRightHalf = fingerWinX >= (screenWidthPx * 0.5f)

                        if (!ptr.pressed) {
                            if (wingDragActive) {
                                ptr.consume()
                                onDropOnWing(isRightHalf)
                            } else if (!movedAny && !longFired) {
                                ptr.consume()
                                if (System.currentTimeMillis() - downMs >= 420L) {
                                    HapticsEngine.stage1Snap(context)
                                    onLongPressApp(app)
                                } else {
                                    HapticsEngine.stage1Snap(context)
                                    openApp(context, app)
                                }
                            } else {
                                onWingDragState(false, false)
                            }
                            break
                        }

                        val delta = ptr.position - startPos
                        if (delta.getDistance() > slop) movedAny = true
                        if (!wingDragActive && delta.y < -upwardThresholdPx) {
                            wingDragActive = true
                            HapticsEngine.stage1Snap(context)
                            ptr.consume()
                        }
                        if (wingDragActive) {
                            ptr.consume()
                            onWingDragState(true, isRightHalf)
                        } else if (!movedAny && !longFired && System.currentTimeMillis() - downMs >= 460L) {
                            longFired = true
                            HapticsEngine.stage1Snap(context)
                            onLongPressApp(app)
                        }
                    }
                }
            },
    ) {
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = app.label,
                modifier = Modifier.matchParentSize(),
            )
        }
        if (hasDot) {
            NotificationDot(
                modifier = Modifier.align(Alignment.TopEnd),
                size = 18.5.dp,
                cornerRadius = 14.dp,
                tint = accent,
            )
        }
    }
}
