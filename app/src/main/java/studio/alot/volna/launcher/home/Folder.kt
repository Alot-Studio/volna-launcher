package studio.alot.volna.launcher.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import studio.alot.volna.launcher.R
import studio.alot.volna.launcher.core.AppEntry
import studio.alot.volna.launcher.core.HapticsEngine
import studio.alot.volna.launcher.core.InlineFolderState
import studio.alot.volna.launcher.core.LauncherConfig
import studio.alot.volna.launcher.core.LocalNotificationDots
import studio.alot.volna.launcher.core.NotificationDot
import studio.alot.volna.launcher.core.WaveLauncherState
import studio.alot.volna.launcher.core.WaveStateRepository
import studio.alot.volna.launcher.core.openApp
import studio.alot.volna.launcher.core.rememberAppIcon
import studio.alot.volna.launcher.home.glass.GlassDesktopGridPacker
import studio.alot.volna.launcher.home.glass.GlassGridPlacement
import studio.alot.volna.launcher.home.glass.GlassGridSpec
import studio.alot.volna.launcher.home.wave.waveSpring
import studio.alot.volna.launcher.theme.MutedFrostText
import studio.alot.volna.launcher.theme.adaptiveIconJewelFrame
import studio.alot.volna.launcher.theme.adaptivePrimaryTextColor
import studio.alot.volna.launcher.theme.specularGlass
import kotlin.math.roundToInt

@Immutable
data class CompactFolderModel(
    val id: String,
    val name: String,
    val apps: List<AppEntry>,
    val enlarged: Boolean,
    val isInlineFolder: Boolean,
)

@Immutable
sealed interface CompactBentoEntry {
    val stableId: String
    val colSpan: Int
    val rowSpan: Int

    data class AppTile(val app: AppEntry) : CompactBentoEntry {
        override val stableId: String get() = "app:${app.key}"
        override val colSpan: Int get() = 1
        override val rowSpan: Int get() = 1
    }

    data class FolderTile(
        val model: CompactFolderModel,
        val isBento2x2: Boolean,
    ) : CompactBentoEntry {
        override val stableId: String get() = "fld:${model.id}"
        override val colSpan: Int get() = if (isBento2x2) 2 else 1
        override val rowSpan: Int get() = if (isBento2x2) 2 else 1
    }
}

@Immutable
data class PackedCompactBentoGrid(
    val entriesById: Map<String, CompactBentoEntry>,
    val placements: List<GlassGridPlacement>,
    val totalRows: Int,
)

/**
 * Merges UI-created `waveState.inlineFolders` with `config.home.folders` (deduplicated case-insensitively)
 * and packs `1×1` favorites alongside `2×2` Bento Live Folders (`>= 3` apps & `enlarged == true`) cleanly.
 */
fun buildMergedCompactFolders(
    visibleApps: List<AppEntry>,
    config: LauncherConfig,
    waveState: WaveLauncherState,
): List<CompactFolderModel> {
    val inlineResolved = waveState.inlineFolders.mapNotNull { inf ->
        val resolved = inf.apps.mapNotNull { pkg -> visibleApps.firstOrNull { it.packageName == pkg } }
        if (resolved.isEmpty()) null else CompactFolderModel(
            id = inf.id,
            name = inf.name,
            apps = resolved,
            enlarged = inf.compactEnlarged,
            isInlineFolder = true,
        )
    }
    val seenLower = inlineResolved.map { it.name.lowercase() }.toSet()
    val configResolved = folders(visibleApps, config)
        .filter { it.name.lowercase() !in seenLower }
        .map { cf ->
            CompactFolderModel(
                id = "cfg_${cf.name}",
                name = cf.name,
                apps = cf.apps,
                enlarged = cf.name.lowercase() !in waveState.compactCollapsedConfigFolders,
                isInlineFolder = false,
            )
        }
    return inlineResolved + configResolved
}

/**
 * Pure JVM-testable spec builder for Compact mode 2D Bento packing:
 * - Favorite shortcuts occupy `1×1`.
 * - Folders with `enlarged == true && appCount >= 3 && columns >= 2` occupy `2×2` Bento Live Folder blocks.
 */
fun buildCompactBentoSpecs(
    favoriteStableIds: List<String>,
    folderIdCountAndEnlarged: List<Triple<String, Int, Boolean>>,
    columns: Int,
): List<GlassGridSpec> {
    val safeCols = columns.coerceAtLeast(1)
    val out = LinkedHashMap<String, GlassGridSpec>(favoriteStableIds.size + folderIdCountAndEnlarged.size)
    favoriteStableIds.forEach { fid ->
        val key = if (fid.startsWith("app:")) fid else "app:$fid"
        if (key !in out) out[key] = GlassGridSpec(key, colSpan = 1, rowSpan = 1)
    }
    folderIdCountAndEnlarged.forEach { (folderId, appCount, enlarged) ->
        val key = if (folderId.startsWith("fld:")) folderId else "fld:$folderId"
        val span = if (enlarged && appCount >= 3 && safeCols >= 2) 2 else 1
        if (key !in out) out[key] = GlassGridSpec(key, colSpan = span, rowSpan = span)
    }
    return out.values.toList()
}

fun packCompactBentoGrid(
    favorites: List<AppEntry>,
    compactFolders: List<CompactFolderModel>,
    columns: Int,
): PackedCompactBentoGrid {
    val safeCols = columns.coerceAtLeast(1)
    val entries = ArrayList<CompactBentoEntry>(favorites.size + compactFolders.size)
    favorites.forEach { entries.add(CompactBentoEntry.AppTile(it)) }
    compactFolders.forEach { fm ->
        val bento = fm.enlarged && fm.apps.size >= 3 && safeCols >= 2
        entries.add(CompactBentoEntry.FolderTile(model = fm, isBento2x2 = bento))
    }
    val deduped = LinkedHashMap<String, CompactBentoEntry>(entries.size)
    entries.forEach { if (it.stableId !in deduped) deduped[it.stableId] = it }
    val specs = buildCompactBentoSpecs(
        favoriteStableIds = favorites.map { it.key },
        folderIdCountAndEnlarged = compactFolders.map { Triple(it.id, it.apps.size, it.enlarged) },
        columns = safeCols,
    )
    val packed = GlassDesktopGridPacker.pack(specs, safeCols)
    return PackedCompactBentoGrid(
        entriesById = deduped,
        placements = packed.placements,
        totalRows = packed.totalRows,
    )
}

@Composable
fun CompactBentoHomeGrid(
    favorites: List<AppEntry>,
    compactFolders: List<CompactFolderModel>,
    columns: Int,
    iconSizeDp: Int,
    config: LauncherConfig,
    accent: Color,
    onLongPressApp: (AppEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val safeCols = columns.coerceAtLeast(1)
    val packed = remember(favorites, compactFolders, safeCols) {
        packCompactBentoGrid(favorites, compactFolders, safeCols)
    }
    if (packed.placements.isEmpty()) return

    val density = LocalDensity.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val scaledLabelHeightDp = with(density) { 18.sp.toDp() }
    val spacingExtraDp = (config.home.spacing / 2).coerceIn(2, 10).dp
    val rowHeightDp = (
        iconSizeDp.dp + if (config.home.showLabels) {
            24.dp + scaledLabelHeightDp + spacingExtraDp
        } else {
            16.dp + spacingExtraDp
        }
    ).coerceAtLeast(74.dp)
    val totalHeightDp = rowHeightDp * packed.totalRows

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(totalHeightDp),
    ) {
        val cellWidthDp = maxWidth / safeCols
        val cellWidthPx = with(density) { cellWidthDp.toPx() }
        val rowHeightPx = with(density) { rowHeightDp.toPx() }

        packed.placements.forEach { p ->
            val entry = packed.entriesById[p.stableId] ?: return@forEach
            val visualCol = if (isRtl) (safeCols - p.col - p.colSpan).coerceAtLeast(0) else p.col
            val offsetPx = IntOffset(
                x = (visualCol * cellWidthPx).roundToInt(),
                y = (p.row * rowHeightPx).roundToInt(),
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(AbsoluteAlignment.TopLeft)
                    .absoluteOffset { offsetPx }
                    .size(cellWidthDp * p.colSpan, rowHeightDp * p.rowSpan),
            ) {
                when (entry) {
                    is CompactBentoEntry.AppTile -> {
                        AppIcon(
                            app = entry.app,
                            iconSize = iconSizeDp,
                            showLabel = config.home.showLabels,
                            allowUninstall = config.home.allowUninstall,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("favorite-${entry.app.packageName}"),
                            onLongPressApp = onLongPressApp,
                        )
                    }
                    is CompactBentoEntry.FolderTile -> {
                        if (entry.isBento2x2) {
                            CompactBentoFolderTile(
                                model = entry.model,
                                slotWidthDp = cellWidthDp * p.colSpan,
                                slotHeightDp = rowHeightDp * p.rowSpan,
                                config = config,
                                accent = accent,
                                onLongPressApp = onLongPressApp,
                                modifier = Modifier.testTag("folder-${entry.model.name}"),
                            )
                        } else {
                            CompactSmallFolderTile(
                                model = entry.model,
                                iconSize = iconSizeDp,
                                config = config,
                                accent = accent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("folder-${entry.model.name}"),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CompactBentoFolderTile(
    model: CompactFolderModel,
    slotWidthDp: androidx.compose.ui.unit.Dp,
    slotHeightDp: androidx.compose.ui.unit.Dp,
    config: LauncherConfig,
    accent: Color,
    onLongPressApp: (AppEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val dots = LocalNotificationDots.current
    var open by remember(model.id) { mutableStateOf(false) }

    val scaledFolderLabelDp = with(density) { 18.sp.toDp() }
    val labelAllowance = if (config.home.showLabels) (18.dp + scaledFolderLabelDp) else 10.dp
    val boxSide = minOf(slotWidthDp - 12.dp, slotHeightDp - labelAllowance).coerceIn(88.dp, 184.dp)
    val innerPad = (boxSide * 0.08f).coerceIn(7.dp, 12.dp)
    val gap = (boxSide * 0.065f).coerceIn(5.dp, 10.dp)
    val heroDp = ((boxSide - innerPad * 2 - gap) / 2f).coerceIn(30.dp, 66.dp)
    val heroPx = with(density) { heroDp.roundToPx() }
    val miniDp = ((heroDp - 7.dp) / 2f).coerceAtLeast(11.dp)
    val miniPx = with(density) { miniDp.roundToPx() }
    val directLaunchLimit = if (model.apps.size <= 4) 4 else 3

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.padding(4.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(boxSide)
                .specularGlass(
                    shape = RoundedCornerShape(24.dp),
                    accentTint = accent,
                    fillAlpha = 0.52f,
                    cornerRadiusDp = 24.dp,
                )
                .padding(innerPad),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                listOf(0, 1, 2, 3).chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                        pair.forEach { slotIdx ->
                            if (slotIdx < directLaunchLimit) {
                                val heroApp = model.apps.getOrNull(slotIdx)
                                val interaction = remember(heroApp?.key ?: "empty_$slotIdx") { MutableInteractionSource() }
                                val pressed by interaction.collectIsPressedAsState()
                                val pressScale by animateFloatAsState(
                                    targetValue = if (pressed) 0.86f else 1f,
                                    animationSpec = waveSpring(stiffness = 720f, dampingRatio = 0.68f),
                                    label = "compactHeroPress_$slotIdx",
                                )
                                val corner = (heroDp * 0.27f).coerceIn(10.dp, 15.dp)
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(heroDp)
                                        .graphicsLayer {
                                            scaleX = pressScale
                                            scaleY = pressScale
                                        }
                                        .then(
                                            if (heroApp != null) {
                                                Modifier
                                                    .adaptiveIconJewelFrame(RoundedCornerShape(corner), accent)
                                                    .combinedClickable(
                                                        interactionSource = interaction,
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
                                            } else {
                                                Modifier
                                                    .clip(RoundedCornerShape(corner))
                                                    .background(Color.White.copy(alpha = 0.05f))
                                                    .clickable {
                                                        HapticsEngine.stage1Snap(context)
                                                        open = true
                                                    }
                                            },
                                        ),
                                ) {
                                    if (heroApp != null) {
                                        rememberAppIcon(heroApp, heroPx)?.let {
                                            Image(it, contentDescription = heroApp.label, modifier = Modifier.matchParentSize())
                                        }
                                        if (heroApp.packageName in dots) {
                                            NotificationDot(
                                                modifier = Modifier.align(Alignment.TopEnd),
                                                size = (heroDp * 0.34f).coerceIn(14.dp, 19.dp),
                                                cornerRadius = corner,
                                                tint = accent,
                                            )
                                        }
                                    }
                                }
                            } else {
                                val tailApps = remember(model.apps) { model.apps.drop(3).take(4) }
                                val tailHasDot = remember(model.apps, dots) {
                                    model.apps.drop(3).any { it.packageName in dots }
                                }
                                val corner = (heroDp * 0.26f).coerceIn(10.dp, 15.dp)
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(heroDp)
                                        .clip(RoundedCornerShape(corner))
                                        .background(Color.White.copy(alpha = 0.09f))
                                        .border(0.75.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(corner))
                                        .clickable {
                                            HapticsEngine.stage1Snap(context)
                                            open = true
                                        }
                                        .padding(3.dp),
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        listOf(0, 1, 2, 3).chunked(2).forEach { miniPair ->
                                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                miniPair.forEach { mIdx ->
                                                    val mApp = tailApps.getOrNull(mIdx)
                                                    Box(Modifier.size(miniDp).clip(RoundedCornerShape(3.5.dp))) {
                                                        if (mApp != null) {
                                                            rememberAppIcon(mApp, miniPx, fullBleed = true)?.let {
                                                                Image(it, contentDescription = null, modifier = Modifier.fillMaxSize())
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    if (tailHasDot) {
                                        NotificationDot(
                                            modifier = Modifier.align(Alignment.TopEnd),
                                            size = (heroDp * 0.32f).coerceIn(13.dp, 17.dp),
                                            cornerRadius = corner,
                                            tint = accent,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (config.home.showLabels) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = model.name,
                style = MaterialTheme.typography.labelMedium.copy(lineHeight = 15.sp),
                lineHeight = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.clickable {
                    HapticsEngine.stage1Snap(context)
                    open = true
                },
            )
        }
    }

    if (open) {
        CompactFolderSheet(
            model = model,
            config = config,
            onDismiss = { open = false },
        )
    }
}

@Composable
private fun CompactSmallFolderTile(
    model: CompactFolderModel,
    iconSize: Int,
    config: LauncherConfig,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var open by remember(model.id) { mutableStateOf(false) }
    Column(
        modifier
            .clickable(onClickLabel = stringResource(R.string.open_folder, model.name)) {
                HapticsEngine.stage1Snap(context)
                open = true
            }
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        val gap = (iconSize / 14).coerceAtLeast(2)
        val mini = (iconSize - gap * 3) / 2
        Box(Modifier.size(iconSize.dp)) {
            Box(
                Modifier
                    .size(iconSize.dp)
                    .specularGlass(
                        shape = RoundedCornerShape((iconSize / 4).dp),
                        accentTint = accent,
                        fillAlpha = 0.52f,
                        cornerRadiusDp = (iconSize / 4).dp,
                    )
                    .padding(gap.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(gap.dp)) {
                    model.apps.take(4).chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(gap.dp)) {
                            pair.forEach { MiniIcon(it, mini) }
                        }
                    }
                }
            }
            val dots = LocalNotificationDots.current
            if (model.apps.any { it.packageName in dots }) {
                NotificationDot(
                    modifier = Modifier.align(Alignment.TopEnd),
                    size = (iconSize * 0.38f).coerceIn(19f, 23f).dp,
                    cornerRadius = (iconSize / 4).dp,
                    tint = accent,
                )
            }
        }
        if (config.home.showLabels) {
            Text(
                model.name,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
    if (open) {
        CompactFolderSheet(
            model = model,
            config = config,
            onDismiss = { open = false },
        )
    }
}

/** Legacy 1x1 FolderIcon retained for compatibility. */
@Composable
fun FolderIcon(folder: Folder, config: LauncherConfig, modifier: Modifier = Modifier) {
    val accent = MaterialTheme.colorScheme.primary
    CompactSmallFolderTile(
        model = CompactFolderModel(
            id = "legacy_${folder.name}",
            name = folder.name,
            apps = folder.apps,
            enlarged = false,
            isInlineFolder = false,
        ),
        iconSize = config.home.iconSize,
        config = config,
        accent = accent,
        modifier = modifier,
    )
}

@Composable
private fun MiniIcon(app: AppEntry, sizeDp: Int) {
    val px = with(LocalDensity.current) { sizeDp.dp.roundToPx() }
    Box(Modifier.size(sizeDp.dp).clip(RoundedCornerShape((sizeDp * 0.30f).dp))) {
        rememberAppIcon(app, px)?.let { Image(it, contentDescription = null, modifier = Modifier.size(sizeDp.dp)) }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun CompactFolderSheet(
    model: CompactFolderModel,
    config: LauncherConfig,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val accent = MaterialTheme.colorScheme.primary
    val primaryText = adaptivePrimaryTextColor()
    var reordering by remember(model.id) { mutableStateOf(false) }

    fun toggleBentoSize() {
        WaveStateRepository.update(context) { st ->
            if (model.isInlineFolder) {
                st.copy(
                    inlineFolders = st.inlineFolders.map { inf ->
                        if (inf.id == model.id || inf.name.equals(model.name, ignoreCase = true)) {
                            inf.copy(compactEnlarged = !model.enlarged)
                        } else {
                            inf
                        }
                    },
                )
            } else {
                val lower = model.name.lowercase()
                val nextCollapsed = if (model.enlarged) {
                    st.compactCollapsedConfigFolders + lower
                } else {
                    st.compactCollapsedConfigFolders - lower
                }
                st.copy(compactCollapsedConfigFolders = nextCollapsed)
            }
        }
    }

    fun moveApp(index: Int, delta: Int) {
        val target = index + delta
        if (target !in model.apps.indices) return
        val pkgs = model.apps.map { it.packageName }.toMutableList()
        val tmp = pkgs[target]
        pkgs[target] = pkgs[index]
        pkgs[index] = tmp
        WaveStateRepository.update(context) { st ->
            val idx = st.inlineFolders.indexOfFirst {
                it.id == model.id || it.name.equals(model.name, ignoreCase = true)
            }
            val nextInline = if (idx >= 0) {
                st.inlineFolders.mapIndexed { i, inf -> if (i == idx) inf.copy(apps = pkgs) else inf }
            } else {
                st.inlineFolders + InlineFolderState(
                    id = model.id,
                    name = model.name,
                    apps = pkgs,
                    compactEnlarged = model.enlarged,
                )
            }
            st.copy(inlineFolders = nextInline)
        }
    }

    studio.alot.volna.launcher.theme.VolnaGlassDialog(
        onDismissRequest = onDismiss,
        accent = accent,
        cardModifier = Modifier.testTag("open-folder"),
    ) {
        studio.alot.volna.launcher.theme.VolnaDialogHeader(
            title = model.name,
            accent = accent,
            badgeText = "${model.apps.size}",
            onClose = onDismiss,
        )

        if (model.apps.size >= 2) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (model.apps.size >= 3) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (model.enlarged) accent.copy(alpha = 0.20f) else primaryText.copy(alpha = 0.08f))
                            .border(
                                0.75.dp,
                                if (model.enlarged) accent.copy(alpha = 0.55f) else primaryText.copy(alpha = 0.16f),
                                RoundedCornerShape(50),
                            )
                            .clickable {
                                HapticsEngine.stage1Snap(context)
                                toggleBentoSize()
                            }
                            .padding(horizontal = 11.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = stringResource(
                                if (model.enlarged) R.string.folder_make_compact_1x1 else R.string.folder_make_enlarged_2x2,
                            ),
                            color = if (model.enlarged) accent else primaryText,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (reordering) accent.copy(alpha = 0.20f) else primaryText.copy(alpha = 0.08f))
                        .border(
                            0.75.dp,
                            if (reordering) accent.copy(alpha = 0.55f) else primaryText.copy(alpha = 0.16f),
                            RoundedCornerShape(50),
                        )
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            reordering = !reordering
                        }
                        .padding(horizontal = 11.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = if (reordering) stringResource(R.string.done) else "↑↓ " + stringResource(R.string.folder_reorder_top3_btn),
                        color = if (reordering) accent else primaryText,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        if (reordering) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                model.apps.forEachIndexed { idx, app ->
                    val px = with(LocalDensity.current) { 34.dp.roundToPx() }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(primaryText.copy(alpha = 0.05f))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(if (idx < 3) accent.copy(alpha = 0.22f) else primaryText.copy(alpha = 0.08f)),
                        ) {
                            Text(
                                text = "${idx + 1}",
                                color = if (idx < 3) accent else MutedFrostText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Box(Modifier.size(34.dp).adaptiveIconJewelFrame(RoundedCornerShape(10.dp), accent)) {
                            rememberAppIcon(app, px)?.let { Image(it, contentDescription = null, modifier = Modifier.fillMaxSize()) }
                        }
                        Text(
                            text = app.label,
                            color = primaryText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(primaryText.copy(alpha = if (idx > 0) 0.10f else 0.03f))
                                .clickable(enabled = idx > 0) {
                                    HapticsEngine.stage1Snap(context)
                                    moveApp(idx, -1)
                                },
                        ) {
                            Text("↑", color = if (idx > 0) primaryText else MutedFrostText.copy(alpha = 0.35f), fontWeight = FontWeight.Bold)
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(primaryText.copy(alpha = if (idx < model.apps.lastIndex) 0.10f else 0.03f))
                                .clickable(enabled = idx < model.apps.lastIndex) {
                                    HapticsEngine.stage1Snap(context)
                                    moveApp(idx, 1)
                                },
                        ) {
                            Text("↓", color = if (idx < model.apps.lastIndex) primaryText else MutedFrostText.copy(alpha = 0.35f), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            val columns = config.home.columns.coerceIn(3, 4)
            model.apps.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach {
                        AppIcon(
                            it,
                            config.home.iconSize.coerceAtMost(64),
                            true,
                            config.home.allowUninstall,
                            Modifier.weight(1f),
                            onOpened = onDismiss,
                        )
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
