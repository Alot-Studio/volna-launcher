package studio.alot.volna.launcher.home.wave

import androidx.compose.foundation.Canvas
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
        if (waveState.showHomeNotificationsPanel && (regularNotifyingApps.isNotEmpty() || waveDetoxOpen)) {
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
            val inspectorNotifsMap = remember(notificationsByPkg, activeBridge?.packageName) {
                notificationsByPkg.filter { (pkg, list) -> list.isNotEmpty() && pkg != activeBridge?.packageName }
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
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val primaryText = adaptivePrimaryTextColor()
    val density = LocalDensity.current
    val iconPx = remember(density) { with(density) { 38.dp.roundToPx() } }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .widthIn(max = 820.dp)
                .specularGlass(
                    shape = RoundedCornerShape(28.dp),
                    accentTint = accent,
                    fillAlpha = if (isDark) 0.68f else 0.78f,
                    cornerRadiusDp = 28.dp,
                )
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

            // 2. Pinned Dock Apps
            val shownPinned = pinnedApps.take(5)
            shownPinned.forEach { app ->
                TaskbarAppTile(
                    app = app,
                    iconPx = iconPx,
                    hasDot = notificationsByPkg[app.packageName]?.isNotEmpty() == true || app.packageName in legacyDots,
                    accent = accent,
                    onLongPressApp = onLongPressApp,
                )
            }

            // 3. Frosted Divider + Live Multitasking Recents
            val shownRecents = recentApps.take(4)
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
                    )
                }
            }

            // 4. Quick Settings Button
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
private fun TaskbarAppTile(
    app: AppEntry,
    iconPx: Int,
    hasDot: Boolean,
    accent: Color,
    onLongPressApp: (AppEntry) -> Unit,
) {
    val context = LocalContext.current
    val bmp = rememberAppIcon(app, iconPx)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(44.dp)
            .adaptiveIconJewelFrame(RoundedCornerShape(14.dp), accent)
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
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = app.label,
                modifier = Modifier.size(36.dp),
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
