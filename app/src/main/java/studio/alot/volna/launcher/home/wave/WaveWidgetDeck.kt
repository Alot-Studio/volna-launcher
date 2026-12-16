package studio.alot.volna.launcher.home.wave

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.launch
import studio.alot.volna.launcher.core.LocalVolnaRingerBinding
import studio.alot.volna.launcher.core.VolnaRingerMode
import kotlin.math.abs
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import studio.alot.volna.launcher.R
import studio.alot.volna.launcher.core.DeckWidgetSlot
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.zIndex
import studio.alot.volna.launcher.core.HapticsEngine
import studio.alot.volna.launcher.core.LocalVolnaPosture
import studio.alot.volna.launcher.home.glass.GlassDesktopGridPacker
import studio.alot.volna.launcher.home.glass.GlassGridSpec
import studio.alot.volna.launcher.core.LauncherConfig
import studio.alot.volna.launcher.core.WaveLauncherState
import studio.alot.volna.launcher.core.WaveStateRepository
import studio.alot.volna.launcher.home.glass.SearchGlyph
import studio.alot.volna.launcher.theme.LocalIsDarkTheme
import studio.alot.volna.launcher.theme.MutedFrostText
import androidx.compose.material3.LocalTextStyle
import studio.alot.volna.launcher.theme.adaptiveLabelShadow
import studio.alot.volna.launcher.theme.adaptivePrimaryTextColor
import studio.alot.volna.launcher.theme.VolnaGlassButton
import studio.alot.volna.launcher.theme.VolnaGlassChip
import studio.alot.volna.launcher.theme.specularGlass
import studio.alot.volna.launcher.widgets.AppWidgets
import studio.alot.volna.launcher.widgets.HostedAppWidgetSlot
import android.os.SystemClock
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import studio.alot.volna.launcher.plugins.HostedPluginCard
import studio.alot.volna.launcher.plugins.VolnaChronoPulseCapsule
import studio.alot.volna.launcher.plugins.VolnaPluginGrant
import studio.alot.volna.launcher.plugins.VolnaPluginHost
import studio.alot.volna.launcher.plugins.VolnaPluginProtocol
import studio.alot.volna.launcher.plugins.VolnaProtocolDeckSlotView
import studio.alot.volna.launcher.widgets.WidgetAt
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WaveTopWidgetDeck(
    config: LauncherConfig,
    waveState: WaveLauncherState,
    activeProfileName: String?,
    editingDeck: Boolean,
    onEditingDeckChange: (Boolean) -> Unit,
    autoPickSlotId: String? = null,
    onConsumeAutoPickSlot: () -> Unit = {},
    onAddNewWidget: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFocusSettings: () -> Unit = onOpenSettings,
    onDoubleTapEmpty: (() -> Unit)? = null,
    includeSearchButton: Boolean = true,
    includeBuiltInWidgets: Boolean = true,
) {
    val context = LocalContext.current
    val accent = MaterialTheme.colorScheme.primary
    val primaryText = adaptivePrimaryTextColor()
    val pluginCards by VolnaPluginHost.activeCards.collectAsState()
    val ambientSignal by VolnaPluginHost.activeAmbientSignal.collectAsState()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val hasBuiltInClockWidget = remember(config.home.widgets) {
            config.home.widgets.any { it.type == "clock" || it.type == "analog_clock" }
        }
        val compactInlineWidgetIndices = remember(config.home.widgets, includeBuiltInWidgets, hasBuiltInClockWidget) {
            if (includeBuiltInWidgets && !hasBuiltInClockWidget) {
                config.home.widgets.indices.filter { config.home.widgets[it].type == "battery" }
            } else {
                emptyList()
            }
        }
        val standaloneBuiltInWidgetIndices = remember(config.home.widgets, includeBuiltInWidgets, hasBuiltInClockWidget) {
            if (includeBuiltInWidgets && !hasBuiltInClockWidget) {
                config.home.widgets.indices.filter { config.home.widgets[it].type != "battery" }
            } else {
                emptyList()
            }
        }
        val allLabel = stringResource(R.string.profile_all)
        val workTitle = resolveFocusProfileDisplayTitle(waveState.profiles.firstOrNull { it.id == "work" })
        val restTitle = resolveFocusProfileDisplayTitle(waveState.profiles.firstOrNull { it.id == "evening" })
        val resolvedAutoProf = remember(waveState, activeProfileName) {
            waveState.resolveActiveProfile(java.time.LocalDateTime.now())
        }
        val profileLabel = when (waveState.selectedProfileMode) {
            "work" -> workTitle
            "evening" -> restTitle
            "auto" -> {
                val sub = resolvedAutoProf?.takeIf { it.id != "all" }?.let { resolveFocusProfileDisplayTitle(it) }
                if (!sub.isNullOrBlank()) {
                    stringResource(R.string.profile_auto_active_fmt, sub)
                } else {
                    stringResource(R.string.automatic)
                }
            }
            else -> allLabel
        }
        val ringerBinding = LocalVolnaRingerBinding.current
        val hasClockOrHeaderWidgets = !hasBuiltInClockWidget || includeBuiltInWidgets

        @Composable
        fun HeaderLeftClockOrWidgets(mod: Modifier = Modifier) {
            if (!hasBuiltInClockWidget) {
                MinimalTypographicClock(
                    primaryText = primaryText,
                    modifier = mod,
                )
            } else if (includeBuiltInWidgets) {
                Row(
                    modifier = mod,
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    config.home.widgets.forEachIndexed { idx, w ->
                        Box(Modifier.testTag("widget-${w.type}")) {
                            WidgetAt(config.home.widgets, idx, fillsArea = false)
                        }
                    }
                }
            } else {
                Spacer(mod)
            }
        }

        var focusExplainerOpen by remember { mutableStateOf(false) }
        if (focusExplainerOpen) {
            VolnaFocusModeExplainerDialog(
                waveState = waveState,
                accent = accent,
                onDismiss = { focusExplainerOpen = false },
                onSelectMode = { chosen ->
                    WaveStateRepository.update(context) { it.copy(selectedProfileMode = chosen) }
                },
                onUpdateProfileSchedule = { updated, enableAuto ->
                    WaveStateRepository.update(context) { st ->
                        st.copy(
                            selectedProfileMode = if (enableAuto) "auto" else st.selectedProfileMode,
                            profiles = st.profiles.map { if (it.id == updated.id) updated else it },
                        )
                    }
                },
                onConfigureProfiles = {
                    focusExplainerOpen = false
                    onOpenFocusSettings()
                },
            )
        }

        @Composable
        fun ProfileCapsule(mod: Modifier = Modifier) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = mod
                    .heightIn(min = 32.dp)
                    .specularGlass(
                        RoundedCornerShape(50),
                        accentTint = accent,
                        fillAlpha = if (waveState.selectedProfileMode != "all") 0.64f else 0.50f,
                        cornerRadiusDp = 50.dp,
                    )
                    .combinedClickable(
                        onClick = {
                            HapticsEngine.stage1Snap(context)
                            focusExplainerOpen = true
                        },
                        onLongClick = {
                            HapticsEngine.stage1Snap(context)
                            onOpenFocusSettings()
                        },
                    )
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    text = profileLabel,
                    color = if (waveState.selectedProfileMode != "all") accent else primaryText,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = if (waveState.selectedProfileMode != "all") FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        @Composable
        fun CompactInlineWidgetCapsules() {
            compactInlineWidgetIndices.forEach { idx ->
                val w = config.home.widgets[idx]
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .heightIn(min = 32.dp)
                        .specularGlass(RoundedCornerShape(50), accentTint = accent, fillAlpha = 0.46f, cornerRadiusDp = 50.dp)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                        .testTag("widget-${w.type}"),
                ) {
                    WidgetAt(config.home.widgets, idx, fillsArea = false)
                }
            }
        }

        @Composable
        fun UtilityCircleButtons() {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .requiredSize(32.dp)
                        .specularGlass(
                            CircleShape,
                            accentTint = accent,
                            fillAlpha = if (editingDeck) 0.78f else 0.46f,
                            cornerRadiusDp = 16.dp,
                        )
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            if (waveState.topWidgetDeck.isEmpty() && !editingDeck) {
                                onAddNewWidget()
                            } else {
                                onEditingDeckChange(!editingDeck)
                            }
                        }
                        .testTag("open-widget-deck-btn"),
                ) {
                    WidgetMiniGlyph(
                        size = 13.5.dp,
                        color = if (editingDeck) accent else primaryText.copy(alpha = 0.84f),
                    )
                }

                if (includeSearchButton && !waveState.ergonomics.showBottomSearchBar) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .requiredSize(32.dp)
                            .specularGlass(CircleShape, accentTint = accent, fillAlpha = 0.44f, cornerRadiusDp = 16.dp)
                            .clickable {
                                HapticsEngine.stage1Snap(context)
                                onOpenSearch()
                            }
                            .testTag("open-drawer"),
                    ) {
                        SearchGlyph(size = 13.dp, color = primaryText.copy(alpha = 0.80f))
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .requiredSize(32.dp)
                        .specularGlass(CircleShape, accentTint = accent, fillAlpha = 0.48f, cornerRadiusDp = 16.dp)
                        .combinedClickable(
                            onClick = {
                                HapticsEngine.stage1Snap(context)
                                onOpenSettings()
                            },
                            onLongClick = {
                                HapticsEngine.stage1Snap(context)
                                onEditingDeckChange(!editingDeck)
                            },
                        )
                        .testTag("open-launcher-settings-btn"),
                ) {
                    SlidersVectorGlyph(size = 15.dp, color = primaryText)
                }
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(editingDeck, waveState.topWidgetDeck.size, onDoubleTapEmpty) {
                    detectTapGestures(
                        onDoubleTap = if (onDoubleTapEmpty != null) {
                            { onDoubleTapEmpty() }
                        } else {
                            null
                        },
                        onLongPress = {
                            if (VolnaPullGestureGuard.isSuppressed()) return@detectTapGestures
                            HapticsEngine.stage1Snap(context)
                            if (waveState.topWidgetDeck.isEmpty()) {
                                onAddNewWidget()
                            } else {
                                onEditingDeckChange(!editingDeck)
                            }
                        },
                    )
                },
        ) {
            val useTwoTierCompactHeader = hasClockOrHeaderWidgets && maxWidth < 500.dp
            if (useTwoTierCompactHeader) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HeaderLeftClockOrWidgets(
                            mod = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                        )
                        UtilityCircleButtons()
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (waveState.ergonomics.showRingerSwitch) {
                            WaveRingerPhysicsSwitch(
                                mode = ringerBinding.mode,
                                accent = accent,
                                onSelectMode = ringerBinding.onSelect,
                            )
                        }
                        ProfileCapsule(mod = Modifier.weight(1f, fill = false))
                        CompactInlineWidgetCapsules()
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (hasClockOrHeaderWidgets) {
                        HeaderLeftClockOrWidgets(
                            mod = Modifier
                                .weight(1f)
                                .widthIn(min = 175.dp),
                        )
                    }
                    Row(
                        modifier = if (!hasClockOrHeaderWidgets) Modifier.weight(1f) else Modifier,
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (waveState.ergonomics.showRingerSwitch) {
                            WaveRingerPhysicsSwitch(
                                mode = ringerBinding.mode,
                                accent = accent,
                                onSelectMode = ringerBinding.onSelect,
                            )
                        }
                        ProfileCapsule(mod = Modifier.weight(1f, fill = false))
                        CompactInlineWidgetCapsules()
                    }
                    UtilityCircleButtons()
                }
            }
        }

        // Full-width attributed Chrono-Pulse reminder capsule below the top clock bar
        VolnaChronoPulseCapsule(
            hostedSignal = ambientSignal,
            accent = accent,
        )

        if (standaloneBuiltInWidgetIndices.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                standaloneBuiltInWidgetIndices.forEach { idx ->
                    val w = config.home.widgets[idx]
                    Box(Modifier.testTag("widget-${w.type}")) {
                        WidgetAt(config.home.widgets, idx, fillsArea = false)
                    }
                }
            }
        }

        val activeProfileMode = if (waveState.selectedProfileMode == "auto") {
            resolvedAutoProf?.id ?: "all"
        } else {
            waveState.selectedProfileMode
        }
        val widgetBindVersion by AppWidgets.changes.collectAsState()
        val deckSlots = remember(waveState.topWidgetDeck, pluginCards, activeProfileMode, widgetBindVersion, autoPickSlotId) {
            waveState.topWidgetDeck.filter { slot ->
                if (!slot.isProtocolWidget) {
                    slot.providerHint.isNotEmpty() ||
                        slot.slotId == autoPickSlotId ||
                        slot.slotId == AppWidgets.pendingSlotId() ||
                        AppWidgets.hasBoundWidget(context, slot.slotId)
                } else {
                    val profileMatches = when (slot.pluginProfileFilter) {
                        "work" -> activeProfileMode == "work"
                        "evening" -> activeProfileMode == "evening"
                        else -> true
                    }
                    val hasLiveCard = pluginCards.any {
                        it.grantKey == slot.pluginGrantKey && !it.isSandbox &&
                            (slot.pluginCardId.isEmpty() || it.card.id == slot.pluginCardId)
                    } || pluginCards.any { it.grantKey == slot.pluginGrantKey && !it.isSandbox }
                    profileMatches && hasLiveCard
                }
            }
        }
        AnimatedVisibility(
            visible = editingDeck,
            enter = fadeIn(waveSpring()) + expandVertically(waveSpring()),
            exit = fadeOut(waveSpring()) + shrinkVertically(waveSpring()),
        ) {
            DeckEditorCard(
                waveState = waveState,
                accent = accent,
                primaryText = primaryText,
                onAddNewWidget = onAddNewWidget,
                onClose = { onEditingDeckChange(false) },
            )
        }

        val posture = LocalVolnaPosture.current
        val isUnfoldedFold = posture.isBookSpreadEligible
        val useBento2DGrid = waveState.widgetDeckLayout == "bento" ||
            (waveState.widgetDeckLayout == "stack") ||
            (isUnfoldedFold && editingDeck)

        if (deckSlots.isNotEmpty() && !waveState.widgetDeckCollapsed) {
            if (useBento2DGrid) {
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val density = LocalDensity.current
                    val bentoCols = 4
                    val gapDp = 8.dp
                    val cellW = ((maxWidth - gapDp * (bentoCols - 1)) / bentoCols).coerceAtLeast(48.dp)
                    val cellH = 92.dp
                    val cellStepWPx = with(density) { (cellW + gapDp).toPx() }.coerceAtLeast(36f)
                    val cellStepHPx = with(density) { (cellH + gapDp).toPx() }.coerceAtLeast(36f)

                    val specs = remember(deckSlots, isUnfoldedFold) {
                        deckSlots.map { sl ->
                            val (cs, rs) = sl.effectiveBentoSpans(isUnfoldedFold)
                            GlassGridSpec(stableId = sl.slotId, colSpan = cs, rowSpan = rs)
                        }
                    }
                    val packed = remember(specs) { GlassDesktopGridPacker.pack(specs, bentoCols) }
                    val totalH = (cellH * packed.totalRows) + (gapDp * (packed.totalRows - 1).coerceAtLeast(0))
                    val slotById = remember(deckSlots) { deckSlots.associateBy { it.slotId } }

                    Box(Modifier.fillMaxWidth().height(totalH)) {
                        packed.placements.forEach { p ->
                            val slot = slotById[p.stableId] ?: return@forEach
                            val wDp = (cellW * p.colSpan) + (gapDp * (p.colSpan - 1).coerceAtLeast(0))
                            val hDp = (cellH * p.rowSpan) + (gapDp * (p.rowSpan - 1).coerceAtLeast(0))
                            val xPx = with(density) { ((cellW + gapDp) * p.col).roundToPx() }
                            val yPx = with(density) { ((cellH + gapDp) * p.row).roundToPx() }

                            Box(
                                modifier = Modifier
                                    .align(AbsoluteAlignment.TopLeft)
                                    .absoluteOffset { IntOffset(xPx, yPx) }
                                    .size(wDp, hDp),
                            ) {
                                DeckSlotCard(
                                    slot = slot.copy(heightDp = hDp.value.toInt()),
                                    pluginCards = pluginCards,
                                    accent = accent,
                                    editingDeck = editingDeck,
                                    bentoColSpan = p.colSpan,
                                    bentoRowSpan = p.rowSpan,
                                    cellStepWPx = cellStepWPx,
                                    cellStepHPx = cellStepHPx,
                                    onResizeBento = { nextC, nextR ->
                                        val newH = (nextR * 92 + (nextR - 1).coerceAtLeast(0) * 8).coerceIn(88, 480)
                                        WaveStateRepository.update(context) { st ->
                                            st.copy(
                                                widgetDeckLayout = if (nextC < 4 && st.widgetDeckLayout == "pager") "bento" else st.widgetDeckLayout,
                                                topWidgetDeck = st.topWidgetDeck.map { item ->
                                                    if (item.slotId != slot.slotId) item
                                                    else if (isUnfoldedFold) {
                                                        item.copy(unfoldedSpanCols = nextC, unfoldedSpanRows = nextR)
                                                    } else {
                                                        item.copy(spanCols = nextC, spanRows = nextR, heightDp = newH)
                                                    }
                                                },
                                            )
                                        }
                                    },
                                    autoOpenPicker = autoPickSlotId == slot.slotId,
                                    onAutoOpenConsumed = onConsumeAutoPickSlot,
                                    onLongPressDeck = { if (!VolnaPullGestureGuard.isSuppressed()) onEditingDeckChange(true) },
                                    onUpdateNaturalHeight = { naturalH ->
                                        val natRows = ((naturalH + 44) / 92).coerceIn(1, 4)
                                        WaveStateRepository.update(context) { st ->
                                            st.copy(
                                                topWidgetDeck = st.topWidgetDeck.map {
                                                    if (it.slotId == slot.slotId) it.copy(heightDp = naturalH, spanRows = natRows) else it
                                                },
                                            )
                                        }
                                    },
                                    onPickedProtocol = { grantKey, cardId ->
                                        VolnaPluginHost.addProtocolWidgetToDeck(
                                            context = context,
                                            slotIdToBind = slot.slotId,
                                            grantKey = grantKey,
                                            cardId = cardId,
                                        )
                                    },
                                    onRemoved = {
                                        if (slot.isProtocolWidget) {
                                            VolnaPluginHost.removeProtocolSlotFromDeck(context, slot.slotId)
                                        } else {
                                            WaveStateRepository.update(context) { st ->
                                                st.copy(topWidgetDeck = st.topWidgetDeck.filterNot { it.slotId == slot.slotId })
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            } else {
                val pagerState = rememberPagerState { deckSlots.size }
                LaunchedEffect(deckSlots.size, autoPickSlotId) {
                    if (autoPickSlotId != null) {
                        val targetIdx = deckSlots.indexOfFirst { it.slotId == autoPickSlotId }
                        if (targetIdx >= 0) {
                            if (targetIdx != pagerState.currentPage) {
                                runCatching { pagerState.animateScrollToPage(targetIdx, animationSpec = waveSpring()) }
                            }
                            val targetSlot = deckSlots[targetIdx]
                            if (targetSlot.isProtocolWidget || AppWidgets.hasBoundWidget(context, targetSlot.slotId)) {
                                onConsumeAutoPickSlot()
                            }
                        }
                    }
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    HorizontalPager(
                        state = pagerState,
                        beyondViewportPageCount = 1,
                        pageSpacing = 10.dp,
                        key = { page -> deckSlots[page].slotId },
                        modifier = Modifier.fillMaxWidth(),
                    ) { page ->
                        val slot = deckSlots[page]
                        val pageOff = kotlin.math.abs((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).coerceIn(0f, 1f)
                        Box(
                            modifier = Modifier.graphicsLayer {
                                val sc = 1f - 0.035f * pageOff
                                scaleX = sc
                                scaleY = sc
                                alpha = 1f - 0.16f * pageOff
                            },
                        ) {
                        DeckSlotCard(
                            slot = slot,
                            pluginCards = pluginCards,
                            accent = accent,
                            autoOpenPicker = autoPickSlotId == slot.slotId,
                            onAutoOpenConsumed = onConsumeAutoPickSlot,
                            onLongPressDeck = { if (!VolnaPullGestureGuard.isSuppressed()) onEditingDeckChange(true) },
                            onUpdateNaturalHeight = { naturalH ->
                                WaveStateRepository.update(context) { st ->
                                    st.copy(
                                        topWidgetDeck = st.topWidgetDeck.map {
                                            if (it.slotId == slot.slotId) it.copy(heightDp = naturalH) else it
                                        },
                                    )
                                }
                            },
                            onPickedProtocol = { grantKey, cardId ->
                                VolnaPluginHost.addProtocolWidgetToDeck(
                                    context = context,
                                    slotIdToBind = slot.slotId,
                                    grantKey = grantKey,
                                    cardId = cardId,
                                )
                            },
                            onRemoved = {
                                if (slot.isProtocolWidget) {
                                    VolnaPluginHost.removeProtocolSlotFromDeck(context, slot.slotId)
                                } else {
                                    WaveStateRepository.update(context) { st ->
                                        st.copy(topWidgetDeck = st.topWidgetDeck.filterNot { it.slotId == slot.slotId })
                                    }
                                }
                            },
                        )
                        }
                    }
                    if (deckSlots.size > 1) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            repeat(deckSlots.size) { i ->
                                val selected = i == pagerState.currentPage
                                val pillW by animateDpAsState(
                                    targetValue = if (selected) 18.dp else 6.dp,
                                    animationSpec = waveSpring(),
                                    label = "deckIndicator",
                                )
                                Box(
                                    Modifier
                                        .height(5.dp)
                                        .width(pillW)
                                        .clip(CircleShape)
                                        .background(if (selected) accent else Color.White.copy(alpha = 0.25f)),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeckSlotCard(
    slot: DeckWidgetSlot,
    pluginCards: List<HostedPluginCard>,
    accent: Color,
    editingDeck: Boolean = false,
    bentoColSpan: Int = 4,
    bentoRowSpan: Int = 2,
    cellStepWPx: Float = 180f,
    cellStepHPx: Float = 96f,
    onResizeBento: ((Int, Int) -> Unit)? = null,
    autoOpenPicker: Boolean,
    onAutoOpenConsumed: () -> Unit,
    onLongPressDeck: () -> Unit,
    onUpdateNaturalHeight: (Int) -> Unit,
    onPickedProtocol: (grantKey: String, cardId: String) -> Unit,
    onRemoved: () -> Unit,
) {
    val context = LocalContext.current
    val isDark = studio.alot.volna.launcher.theme.LocalIsDarkTheme.current
    val liveC by rememberUpdatedState(bentoColSpan)
    val liveR by rememberUpdatedState(bentoRowSpan)
    val liveWPx by rememberUpdatedState(cellStepWPx.coerceAtLeast(28f))
    val liveHPx by rememberUpdatedState(cellStepHPx.coerceAtLeast(28f))
    val liveResize by rememberUpdatedState(onResizeBento)

    fun Modifier.bentoHandleDrag(keyTag: String, east: Boolean, south: Boolean): Modifier {
        var coords: LayoutCoordinates? = null
        return this
            .onGloballyPositioned { coords = it }
            .pointerInput(slot.slotId, keyTag) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = true)
                    down.consume()
                    val startRoot = coords?.takeIf { it.isAttached }?.localToRoot(down.position) ?: down.position
                    val sC = liveC
                    val sR = liveR
                    var lastC = sC
                    var lastR = sR
                    HapticsEngine.stage1Snap(context)
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ptr = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ptr.pressed) {
                            ptr.consume()
                            break
                        }
                        ptr.consume()
                        val curRoot = coords?.takeIf { it.isAttached }?.localToRoot(ptr.position) ?: ptr.position
                        val dc = if (east) ((curRoot.x - startRoot.x) / liveWPx).roundToInt() else 0
                        val dr = if (south) ((curRoot.y - startRoot.y) / liveHPx).roundToInt() else 0
                        val nC = (sC + dc).coerceIn(1, 4)
                        val nR = (sR + dr).coerceIn(1, 4)
                        if (nC != lastC || nR != lastR) {
                            lastC = nC
                            lastR = nR
                            HapticsEngine.stage1Snap(context)
                            liveResize?.invoke(nC, nR)
                        }
                    }
                }
            }
    }

    val shape = RoundedCornerShape(22.dp)
    Box(modifier = Modifier.fillMaxWidth()) {
        if (slot.isProtocolWidget) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (editingDeck && onResizeBento != null) {
                            Modifier.border(1.8.dp, accent.copy(alpha = 0.85f), shape)
                        } else {
                            Modifier
                        },
                    ),
            ) {
                VolnaProtocolDeckSlotView(
                    slot = slot,
                    cards = pluginCards,
                    defaultAccent = accent,
                    onLongPressDeck = onLongPressDeck,
                )
            }
        } else {
            val widgetVersion by AppWidgets.changes.collectAsState()
            val hasBoundAndroidWidget = remember(widgetVersion, slot.slotId, slot.providerHint) {
                AppWidgets.bound(context, slot.slotId, slot.providerHint) != null
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (hasBoundAndroidWidget) {
                            Modifier
                                .clip(shape)
                                .then(
                                    if (editingDeck && onResizeBento != null) {
                                        Modifier.border(1.8.dp, accent.copy(alpha = 0.88f), shape)
                                    } else {
                                        Modifier
                                    },
                                )
                        } else {
                            Modifier
                                .specularGlass(shape, accentTint = accent, fillAlpha = 0.64f, cornerRadiusDp = 22.dp)
                                .padding(6.dp)
                        },
                    ),
            ) {
                HostedAppWidgetSlot(
                    slot = slot.slotId,
                    spec = slot.providerHint,
                    explicitHeightDp = slot.heightDp,
                    fillsArea = false,
                    autoOpenPicker = autoOpenPicker,
                    onAutoOpenConsumed = onAutoOpenConsumed,
                    onPickedNaturalHeightDp = onUpdateNaturalHeight,
                    onPickedProtocolWidget = onPickedProtocol,
                    onPickerCancelledWhenUnbound = onRemoved,
                    onExtraEditRequest = onLongPressDeck,
                    onRemovedSlot = onRemoved,
                )
            }
        }

        if (editingDeck && onResizeBento != null) {
            val pillFill = if (isDark) Color(0xFF1A233D) else Color.White
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .zIndex(4f)
                    .padding(start = 10.dp, top = 6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(accent)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            ) {
                Text(
                    text = "${bentoColSpan}×${bentoRowSpan}",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .zIndex(5f)
                    .size(width = 24.dp, height = 44.dp)
                    .bentoHandleDrag("E", east = true, south = false),
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 8.dp, height = 26.dp)
                        .clip(CircleShape)
                        .background(pillFill)
                        .border(2.dp, accent, CircleShape),
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(5f)
                    .size(width = 44.dp, height = 24.dp)
                    .bentoHandleDrag("S", east = false, south = true),
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 26.dp, height = 8.dp)
                        .clip(CircleShape)
                        .background(pillFill)
                        .border(2.dp, accent, CircleShape),
                )
            }
            Box(
                contentAlignment = Alignment.BottomEnd,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .zIndex(5f)
                    .size(26.dp)
                    .bentoHandleDrag("SE", east = true, south = true),
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(pillFill)
                        .border(2.dp, accent, CircleShape),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeckEditorCard(
    waveState: WaveLauncherState,
    accent: Color,
    primaryText: Color,
    onAddNewWidget: () -> Unit,
    onClose: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val widgetVersion by AppWidgets.changes.collectAsState()
    val discoveredPlugins by VolnaPluginHost.discoveredPlugins.collectAsState()
    val activeCards by VolnaPluginHost.activeCards.collectAsState()
    val healthMap by VolnaPluginHost.healthByAuthority.collectAsState()
    var expandedExtraSlotIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .specularGlass(shape, accentTint = accent, fillAlpha = 0.78f, cornerRadiusDp = 20.dp)
            .padding(14.dp)
            .testTag("widget-deck-editor"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.widget_deck_edit),
                color = primaryText,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            if (waveState.topWidgetDeck.isNotEmpty()) {
                val modeLabel = when (waveState.widgetDeckLayout) {
                    "bento" -> stringResource(R.string.widget_layout_bento)
                    "stack" -> stringResource(R.string.widget_deck_stack)
                    else -> stringResource(R.string.widget_deck_pager)
                }
                Text(
                    text = modeLabel,
                    color = accent,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(accent.copy(alpha = 0.14f))
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            WaveStateRepository.update(context) {
                                val nextLayout = when (it.widgetDeckLayout) {
                                    "pager" -> "bento"
                                    "bento" -> "stack"
                                    else -> "pager"
                                }
                                it.copy(widgetDeckLayout = nextLayout)
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
            if (onClose != null) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.done),
                    color = primaryText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clickable { onClose() }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                )
            }
        }

        if (waveState.topWidgetDeck.isEmpty()) {
            Text(
                text = stringResource(R.string.home_widgets_empty_hint),
                color = MutedFrostText,
                fontSize = 12.sp,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 300.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
        waveState.topWidgetDeck.forEachIndexed { idx, slot ->
            if (slot.isProtocolWidget) {
                val plugin = discoveredPlugins.firstOrNull { it.grantKey == slot.pluginGrantKey }
                val liveCard = activeCards.firstOrNull {
                    it.grantKey == slot.pluginGrantKey && (slot.pluginCardId.isEmpty() || it.card.id == slot.pluginCardId)
                }
                val title = buildString {
                    append("#${idx + 1} · ")
                    append(plugin?.displayTitle ?: slot.pluginGrantKey.substringBefore('/'))
                    liveCard?.card?.title?.takeIf { it.isNotBlank() }?.let {
                        append(" · ")
                        append(it)
                    }
                }
                val extraOpen = slot.slotId in expandedExtraSlotIds
                val authority = slot.pluginGrantKey.substringAfter('/', "")
                val health = healthMap[authority]
                val nowElapsed = SystemClock.elapsedRealtime()

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(15.dp))
                        .background(accent.copy(alpha = 0.09f))
                        .border(1.dp, accent.copy(alpha = 0.34f), RoundedCornerShape(15.dp))
                        .padding(horizontal = 11.dp, vertical = 9.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SparkleAiGlyph(size = 13.dp, color = accent)
                        Text(
                            text = title,
                            color = primaryText,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (idx > 0) {
                            Text(
                                text = "↑",
                                color = primaryText,
                                fontSize = 14.sp,
                                modifier = Modifier
                                    .clickable {
                                        HapticsEngine.stage1Snap(context)
                                        WaveStateRepository.update(context) { st ->
                                            val list = st.topWidgetDeck.toMutableList()
                                            val item = list.removeAt(idx)
                                            list.add(idx - 1, item)
                                            st.copy(topWidgetDeck = list)
                                        }
                                    }
                                    .padding(horizontal = 6.dp),
                            )
                        }
                        Text(
                            text = stringResource(R.string.volna_widget_extra_btn),
                            color = accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(accent.copy(alpha = if (extraOpen) 0.24f else 0.12f))
                                .clickable {
                                    HapticsEngine.stage1Snap(context)
                                    expandedExtraSlotIds = if (extraOpen) {
                                        expandedExtraSlotIds - slot.slotId
                                    } else {
                                        expandedExtraSlotIds + slot.slotId
                                    }
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                        Text(
                            text = stringResource(R.string.remove_widget),
                            color = Color(0xFFFF8A80),
                            fontSize = 12.sp,
                            modifier = Modifier.clickable {
                                HapticsEngine.stage1Snap(context)
                                VolnaPluginHost.removeProtocolSlotFromDeck(context, slot.slotId)
                            },
                        )
                    }

                    AnimatedVisibility(
                        visible = extraOpen,
                        enter = fadeIn(waveSpring()) + expandVertically(waveSpring()),
                        exit = fadeOut(waveSpring()) + shrinkVertically(waveSpring()),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // 1. Visual Container Mode (Auto / Specular Glass / Frameless Floating Text)
                            Text(
                                text = stringResource(R.string.volna_widget_style_label),
                                color = MutedFrostText,
                                fontSize = 11.5.sp,
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    "auto" to stringResource(R.string.volna_widget_style_auto),
                                    "glass" to stringResource(R.string.volna_widget_style_glass),
                                    "frameless" to stringResource(R.string.volna_widget_style_frameless),
                                ).forEach { (styleId, label) ->
                                    VolnaGlassChip(text = label, selected = slot.pluginStyleOverride == styleId, accent = accent, compact = true, onClick = {
                                            HapticsEngine.stage1Snap(context)
                                            WaveStateRepository.update(context) { st ->
                                                st.copy(
                                                    topWidgetDeck = st.topWidgetDeck.map {
                                                        if (it.slotId == slot.slotId) it.copy(pluginStyleOverride = styleId) else it
                                                    },
                                                )
                                            }
                                        })
                                }
                            }

                            // 2. Accent Color Integration (Launcher Theme Harmony vs Plugin Brand Accent)
                            Text(
                                text = stringResource(R.string.volna_widget_accent_label),
                                color = MutedFrostText,
                                fontSize = 11.5.sp,
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    "launcher" to stringResource(R.string.volna_widget_accent_launcher),
                                    "plugin" to stringResource(R.string.volna_widget_accent_plugin),
                                ).forEach { (accId, label) ->
                                    VolnaGlassChip(text = label, selected = slot.pluginAccentMode == accId, accent = accent, compact = true, onClick = {
                                            HapticsEngine.stage1Snap(context)
                                            WaveStateRepository.update(context) { st ->
                                                st.copy(
                                                    topWidgetDeck = st.topWidgetDeck.map {
                                                        if (it.slotId == slot.slotId) it.copy(pluginAccentMode = accId) else it
                                                    },
                                                )
                                            }
                                        })
                                }
                            }

                            // 3. Content Block Density (2 / 3 / Full up to 5)
                            Text(
                                text = stringResource(R.string.volna_widget_density_label),
                                color = MutedFrostText,
                                fontSize = 11.5.sp,
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    2 to stringResource(R.string.volna_widget_density_compact),
                                    3 to stringResource(R.string.volna_widget_density_medium),
                                    0 to stringResource(R.string.volna_widget_density_full),
                                ).forEach { (maxBlk, label) ->
                                    VolnaGlassChip(text = label, selected = slot.pluginMaxBlocks == maxBlk, accent = accent, compact = true, onClick = {
                                            HapticsEngine.stage1Snap(context)
                                            WaveStateRepository.update(context) { st ->
                                                st.copy(
                                                    topWidgetDeck = st.topWidgetDeck.map {
                                                        if (it.slotId == slot.slotId) it.copy(pluginMaxBlocks = maxBlk) else it
                                                    },
                                                )
                                            }
                                        })
                                }
                            }

                            // 4. Context / Focus Profile Visibility Filter
                            Text(
                                text = stringResource(R.string.volna_widget_when_label),
                                color = MutedFrostText,
                                fontSize = 11.5.sp,
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    "all" to stringResource(R.string.profile_all),
                                    "work" to stringResource(R.string.profile_work),
                                    "evening" to stringResource(R.string.profile_evening),
                                ).forEach { (profId, label) ->
                                    VolnaGlassChip(text = label, selected = slot.pluginProfileFilter == profId, accent = accent, compact = true, onClick = {
                                            HapticsEngine.stage1Snap(context)
                                            WaveStateRepository.update(context) { st ->
                                                st.copy(
                                                    topWidgetDeck = st.topWidgetDeck.map {
                                                        if (it.slotId == slot.slotId) it.copy(pluginProfileFilter = profId) else it
                                                    },
                                                )
                                            }
                                        })
                                }
                            }

                            // 5. Companion Plugin Surfaces right here (Chrono-Pulse, Voice/Search, Clipboard) + SLA
                            if (plugin != null) {
                                val grant = waveState.pluginGrants[plugin.grantKey] ?: VolnaPluginGrant(
                                    enabled = true,
                                    enabledSurfaces = plugin.spec.declaredSurfaces().ifEmpty { VolnaPluginProtocol.ALL_SURFACES },
                                )
                                val companionSurfaces = buildList {
                                    if (plugin.spec.supportsAmbient) add(VolnaPluginProtocol.SURFACE_AMBIENT to stringResource(R.string.plugin_surface_ambient))
                                    if (plugin.spec.supportsCommands) add(VolnaPluginProtocol.SURFACE_COMMANDS to stringResource(R.string.plugin_surface_commands))
                                    if (plugin.spec.supportsClipboard) add(VolnaPluginProtocol.SURFACE_CLIPBOARD to stringResource(R.string.plugin_surface_clipboard))
                                }
                                if (companionSurfaces.isNotEmpty()) {
                                    Text(
                                        text = stringResource(R.string.volna_widget_surfaces_label),
                                        color = MutedFrostText,
                                        fontSize = 11.5.sp,
                                    )
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        companionSurfaces.forEach { (surfKey, label) ->
                                            val active = surfKey in grant.enabledSurfaces
                                            VolnaGlassChip(text = label, selected = active, accent = accent, compact = true, onClick = {
                                                    HapticsEngine.stage1Snap(context)
                                                    val nextSet = if (active) grant.enabledSurfaces - surfKey else grant.enabledSurfaces + surfKey
                                                    WaveStateRepository.update(context) { st ->
                                                        st.copy(
                                                            pluginGrants = st.pluginGrants + (
                                                                plugin.grantKey to grant.copy(enabled = true, enabledSurfaces = nextSet)
                                                            ),
                                                        )
                                                    }
                                                })
                                        }
                                    }
                                }
                            }

                            if (health != null && !health.isQuarantined(nowElapsed)) {
                                Text(
                                    text = stringResource(R.string.plugin_latency_fmt, health.ewmaLatencyMs.toInt().coerceAtLeast(1)),
                                    color = accent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
            } else {
                val boundTitle = remember(widgetVersion, slot.slotId) {
                    AppWidgets.bound(context, slot.slotId, slot.providerHint)?.let { b ->
                        val appName = AppWidgets.appLabel(context, b.info.provider.packageName)
                        val wLabel = b.info.loadLabel(context.packageManager)
                        if (wLabel.equals(appName, ignoreCase = true)) appName else "$appName · $wLabel"
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val slotHeader = buildString {
                            append("#${idx + 1} · ")
                            if (!boundTitle.isNullOrBlank()) {
                                append(boundTitle)
                                append(" · ")
                            }
                            append(context.getString(R.string.widget_height_dp, slot.heightDp))
                        }
                        Text(
                            text = slotHeader,
                            color = primaryText,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (idx > 0) {
                            Text(
                                text = "↑",
                                color = primaryText,
                                fontSize = 14.sp,
                                modifier = Modifier
                                    .clickable {
                                        HapticsEngine.stage1Snap(context)
                                        WaveStateRepository.update(context) { st ->
                                            val list = st.topWidgetDeck.toMutableList()
                                            val item = list.removeAt(idx)
                                            list.add(idx - 1, item)
                                            st.copy(topWidgetDeck = list)
                                        }
                                    }
                                    .padding(horizontal = 8.dp),
                            )
                        }
                        Text(
                            text = stringResource(R.string.remove_widget),
                            color = Color(0xFFFF8A80),
                            fontSize = 12.sp,
                            modifier = Modifier.clickable {
                                HapticsEngine.stage1Snap(context)
                                AppWidgets.clear(context, slot.slotId)
                                WaveStateRepository.update(context) { st ->
                                    st.copy(topWidgetDeck = st.topWidgetDeck.filterNot { it.slotId == slot.slotId })
                                }
                            },
                        )
                    }
                    val postureInEditor = LocalVolnaPosture.current
                    val isUnfoldedEditor = postureInEditor.isBookSpreadEligible
                    val (curCols, curRows) = slot.effectiveBentoSpans(isUnfoldedEditor)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 6.dp),
                    ) {
                        listOf(2 to "½ (2×)", 3 to "¾ (3×)", 4 to "100% (4×)").forEach { (cVal, cLbl) ->
                            VolnaGlassChip(
                                text = cLbl,
                                selected = curCols == cVal,
                                accent = accent,
                                compact = true,
                                onClick = {
                                    HapticsEngine.stage1Snap(context)
                                    WaveStateRepository.update(context) { st ->
                                        st.copy(
                                            widgetDeckLayout = if (cVal < 4 && st.widgetDeckLayout == "pager") "bento" else st.widgetDeckLayout,
                                            topWidgetDeck = st.topWidgetDeck.map { item ->
                                                if (item.slotId != slot.slotId) item
                                                else if (isUnfoldedEditor) item.copy(unfoldedSpanCols = cVal, unfoldedSpanRows = curRows)
                                                else item.copy(spanCols = cVal)
                                            },
                                        )
                                    }
                                },
                            )
                        }
                    }
                    Slider(
                        value = slot.heightDp.coerceIn(72, 480).toFloat(),
                        onValueChange = { h ->
                            val snapped = (h / 8f).roundToInt() * 8
                            val nextRows = ((snapped + 44) / 92).coerceIn(1, 4)
                            WaveStateRepository.update(context) { st ->
                                st.copy(
                                    topWidgetDeck = st.topWidgetDeck.map {
                                        if (it.slotId != slot.slotId) it
                                        else if (isUnfoldedEditor) it.copy(heightDp = snapped.coerceIn(72, 480), unfoldedSpanRows = nextRows)
                                        else it.copy(heightDp = snapped.coerceIn(72, 480), spanRows = nextRows)
                                    },
                                )
                            }
                        },
                        valueRange = 72f..480f,
                    )
                }
            }
        }

        }
        if (waveState.topWidgetDeck.size < WaveStateRepository.MAX_HOME_DECK_WIDGETS) {
            VolnaGlassButton(
                text = "+  " + stringResource(R.string.home_add_widget_action) +
                    " (${waveState.topWidgetDeck.size}/${WaveStateRepository.MAX_HOME_DECK_WIDGETS})",
                accent = accent,
                onClick = onAddNewWidget,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add-home-widget-btn"),
            )
        }
    }
}

@Composable
private fun MinimalTypographicClock(
    primaryText: Color,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(60_000L - nowMs % 60_000L + 50L)
        }
    }
    val date = remember(nowMs / 60_000L) { Date(nowMs) }
    val locale = Locale.getDefault()
    val is24 = DateFormat.is24HourFormat(context)
    val timeText = remember(date, locale, is24) {
        SimpleDateFormat(if (is24) "HH:mm" else "h:mm", locale).format(date)
    }
    val dateText = remember(date, locale) {
        SimpleDateFormat(DateFormat.getBestDateTimePattern(locale, "EEEEdMMMM"), locale)
            .format(date)
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
    }

    Column(modifier = modifier) {
        val shadow = adaptiveLabelShadow()
        Text(
            text = timeText,
            color = primaryText,
            fontSize = 40.sp,
            lineHeight = 44.sp,
            fontWeight = FontWeight.Light,
            letterSpacing = (-1).sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
            style = LocalTextStyle.current.copy(shadow = shadow, lineHeight = 44.sp),
        )
        Text(
            text = dateText,
            color = MutedFrostText,
            fontSize = 14.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            style = LocalTextStyle.current.copy(shadow = shadow, lineHeight = 18.sp),
        )
    }
}


/**
 * Compact 120Hz Physics-Driven 3-State Ringer Switch (`Со звуком` · `Вибро` · `Без звука`)
 * sitting right beside the Home Clock:
 * - Drag or flick the liquid-glass droplet across 3 detents with elastic edge resistance,
 *   velocity stretch, and per-detent hardware haptics, or tap any stop to switch instantly.
 * - Subtly modulates the entire Living Aurora background (warm tactile amber pulse in Vibrate,
 *   deep velvet indigo stillness in Silent).
 */
@Composable
fun WaveRingerPhysicsSwitch(
    mode: VolnaRingerMode,
    accent: Color,
    onSelectMode: (VolnaRingerMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val primaryText = adaptivePrimaryTextColor()
    val scope = rememberCoroutineScope()

    val stops = remember { listOf(VolnaRingerMode.SOUND, VolnaRingerMode.VIBRATE, VolnaRingerMode.SILENT) }
    val activeIdx = stops.indexOf(mode).coerceIn(0, 2)

    val cellW = 24.dp
    val padH = 3.dp
    val switchW = cellW * 3 + padH * 2 // 78.dp
    val switchH = 32.dp
    val cellWPx = with(density) { cellW.toPx() }.coerceAtLeast(1f)
    val padHPx = with(density) { padH.toPx() }

    val thumbPos = remember { Animatable(activeIdx.toFloat()) }
    var isDragging by remember { mutableStateOf(false) }
    var dragVelocityStretch by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(activeIdx, isDragging) {
        if (!isDragging) {
            thumbPos.animateTo(
                targetValue = activeIdx.toFloat(),
                animationSpec = waveSpring(dampingRatio = 0.66f, stiffness = 560f),
            )
        }
    }

    val isDark = LocalIsDarkTheme.current
    val liveNearestIdx = thumbPos.value.roundToInt().coerceIn(0, 2)
    val thumbTint = when (liveNearestIdx) {
        0 -> accent
        1 -> if (isDark) Color(0xFFFFB74D) else Color(0xFFD97706)
        else -> if (isDark) Color(0xFF9FA8DA) else Color(0xFF4F46E5)
    }

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .size(width = switchW, height = switchH)
            .specularGlass(
                shape = RoundedCornerShape(50),
                accentTint = thumbTint,
                fillAlpha = 0.52f,
                cornerRadiusDp = 50.dp,
            )
            .pointerInput(activeIdx) {
                val slop = viewConfiguration.touchSlop * 0.45f
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val startX = down.position.x
                    val startPos = thumbPos.value
                    var lastX = startX
                    var dragged = false
                    var lastDetent = startPos.roundToInt().coerceIn(0, 2)
                    var lastDeltaX = 0f

                    while (true) {
                        val ev = awaitPointerEvent()
                        val ptr = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ptr.pressed) {
                            ptr.consume()
                            break
                        }
                        val dxTotal = ptr.position.x - startX
                        if (!dragged && abs(dxTotal) > slop) {
                            dragged = true
                            isDragging = true
                        }
                        if (dragged) {
                            ptr.consume()
                            lastDeltaX = ptr.position.x - lastX
                            lastX = ptr.position.x
                            dragVelocityStretch = (abs(lastDeltaX) / cellWPx).coerceIn(0f, 0.22f)

                            val rawTarget = startPos + (dxTotal / cellWPx)
                            val elasticTarget = when {
                                rawTarget < 0f -> rawTarget * 0.24f
                                rawTarget > 2f -> 2f + (rawTarget - 2f) * 0.24f
                                else -> rawTarget
                            }.coerceIn(-0.24f, 2.24f)

                            val detent = elasticTarget.roundToInt().coerceIn(0, 2)
                            if (detent != lastDetent) {
                                lastDetent = detent
                                HapticsEngine.alphabetTick(context, detent)
                            }
                            scope.launch { thumbPos.snapTo(elasticTarget) }
                        }
                    }

                    dragVelocityStretch = 0f
                    isDragging = false

                    val chosenIdx = if (dragged) {
                        val projected = thumbPos.value + (lastDeltaX / cellWPx) * 1.4f
                        projected.roundToInt().coerceIn(0, 2)
                    } else {
                        val tappedSlot = ((startX - padHPx) / cellWPx).toInt().coerceIn(0, 2)
                        if (tappedSlot == activeIdx) (activeIdx + 1) % 3 else tappedSlot
                    }

                    val targetMode = stops[chosenIdx]
                    scope.launch {
                        thumbPos.animateTo(
                            targetValue = chosenIdx.toFloat(),
                            animationSpec = waveSpring(dampingRatio = 0.64f, stiffness = 580f),
                        )
                    }
                    if (targetMode != mode) {
                        onSelectMode(targetMode)
                    } else {
                        HapticsEngine.stage1Snap(context)
                    }
                }
            }
            .padding(horizontal = padH)
            .testTag("ringer-physics-switch"),
    ) {
        // Liquid-Glass Sliding Droplet Indicator
        Box(
            modifier = Modifier
                .offset { IntOffset((thumbPos.value * cellWPx).roundToInt(), 0) }
                .size(width = cellW, height = 26.dp)
                .graphicsLayer {
                    scaleX = 1f + dragVelocityStretch * 0.65f
                    scaleY = 1f - dragVelocityStretch * 0.35f
                }
                .clip(CircleShape)
                .background(thumbTint.copy(alpha = 0.30f))
                .border(1.dp, thumbTint.copy(alpha = 0.72f), CircleShape),
        )

        // 3 Crisp Geometric Mode Glyphs
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            stops.forEachIndexed { idx, itemMode ->
                val dist = abs(thumbPos.value - idx.toFloat()).coerceIn(0f, 1.5f)
                val activeFrac = (1f - dist).coerceIn(0f, 1f)
                val iconColor = androidx.compose.ui.graphics.lerp(
                    MutedFrostText.copy(alpha = 0.66f),
                    if (idx == 0) primaryText else thumbTint,
                    activeFrac,
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(width = cellW, height = 26.dp)
                        .graphicsLayer {
                            val s = 0.90f + 0.14f * activeFrac
                            scaleX = s
                            scaleY = s
                        },
                ) {
                    RingerModeVectorGlyph(mode = itemMode, color = iconColor, size = 13.5.dp)
                }
            }
        }
    }
}

@Composable
private fun RingerModeVectorGlyph(
    mode: VolnaRingerMode,
    color: Color,
    size: androidx.compose.ui.unit.Dp = 14.dp,
) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = s * 0.115f
        when (mode) {
            VolnaRingerMode.SOUND -> {
                val horn = Path().apply {
                    moveTo(s * 0.14f, s * 0.38f)
                    lineTo(s * 0.32f, s * 0.38f)
                    lineTo(s * 0.54f, s * 0.20f)
                    lineTo(s * 0.54f, s * 0.80f)
                    lineTo(s * 0.32f, s * 0.62f)
                    lineTo(s * 0.14f, s * 0.62f)
                    close()
                }
                drawPath(horn, color, style = Stroke(sw, join = StrokeJoin.Round))
                drawArc(
                    color = color,
                    startAngle = -42f,
                    sweepAngle = 84f,
                    useCenter = false,
                    topLeft = Offset(s * 0.42f, s * 0.26f),
                    size = Size(s * 0.42f, s * 0.48f),
                    style = Stroke(sw, cap = StrokeCap.Round),
                )
            }

            VolnaRingerMode.VIBRATE -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(s * 0.31f, s * 0.18f),
                    size = Size(s * 0.38f, s * 0.64f),
                    cornerRadius = CornerRadius(s * 0.09f),
                    style = Stroke(sw),
                )
                val leftWave = Path().apply {
                    moveTo(s * 0.15f, s * 0.30f)
                    lineTo(s * 0.09f, s * 0.43f)
                    lineTo(s * 0.17f, s * 0.56f)
                    lineTo(s * 0.11f, s * 0.70f)
                }
                val rightWave = Path().apply {
                    moveTo(s * 0.85f, s * 0.30f)
                    lineTo(s * 0.91f, s * 0.43f)
                    lineTo(s * 0.83f, s * 0.56f)
                    lineTo(s * 0.89f, s * 0.70f)
                }
                drawPath(leftWave, color, style = Stroke(sw * 0.92f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(rightWave, color, style = Stroke(sw * 0.92f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }

            VolnaRingerMode.SILENT -> {
                val horn = Path().apply {
                    moveTo(s * 0.14f, s * 0.38f)
                    lineTo(s * 0.30f, s * 0.38f)
                    lineTo(s * 0.52f, s * 0.20f)
                    lineTo(s * 0.52f, s * 0.80f)
                    lineTo(s * 0.30f, s * 0.62f)
                    lineTo(s * 0.14f, s * 0.62f)
                    close()
                }
                drawPath(horn, color, style = Stroke(sw, join = StrokeJoin.Round))
                drawLine(color, Offset(s * 0.64f, s * 0.36f), Offset(s * 0.88f, s * 0.64f), sw, StrokeCap.Round)
                drawLine(color, Offset(s * 0.88f, s * 0.36f), Offset(s * 0.64f, s * 0.64f), sw, StrokeCap.Round)
            }
        }
    }
}
