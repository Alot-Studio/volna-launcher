package studio.alot.volna.launcher.home.glass

import android.content.pm.ShortcutInfo
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import studio.alot.volna.launcher.R
import studio.alot.volna.launcher.core.AppEntry
import studio.alot.volna.launcher.core.HapticsEngine
import studio.alot.volna.launcher.core.Shortcuts
import studio.alot.volna.launcher.core.SmartCategory
import studio.alot.volna.launcher.core.WaveStateRepository
import studio.alot.volna.launcher.core.openAppInfo
import studio.alot.volna.launcher.core.rememberAppIcon
import studio.alot.volna.launcher.core.uninstallApp
import studio.alot.volna.launcher.home.wave.ChevronRightGlyph
import studio.alot.volna.launcher.home.wave.OpenExternalLinkGlyph
import studio.alot.volna.launcher.home.wave.SlidersVectorGlyph
import studio.alot.volna.launcher.home.wave.VolnaInlineOrderStrip
import studio.alot.volna.launcher.theme.LocalIsDarkTheme
import studio.alot.volna.launcher.theme.MutedFrostText
import studio.alot.volna.launcher.theme.VolnaCloseCrossGlyph
import studio.alot.volna.launcher.theme.VolnaGlassDialog
import studio.alot.volna.launcher.theme.adaptivePrimaryTextColor
import studio.alot.volna.launcher.theme.specularGlass
import studio.alot.volna.launcher.theme.volnaTintedGlassSurface

private enum class GlassMenuRowTone {
    Primary,
    Regular,
    Warning,
    Danger,
}

private class MenuAction(
    val title: String,
    val tone: GlassMenuRowTone,
    val glyph: @Composable (Color) -> Unit,
    val run: () -> Unit,
)

@Composable
private fun UnifiedVolnaContextActionRow(
    action: MenuAction,
    accent: Color,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()
    val isDark = LocalIsDarkTheme.current

    val warnTint = if (isDark) Color(0xFFFFB74D) else Color(0xFFD97706)
    val dangerTint = if (isDark) Color(0xFFFF7B72) else Color(0xFFDC2626)

    val rowTint = when (action.tone) {
        GlassMenuRowTone.Primary, GlassMenuRowTone.Regular -> accent
        GlassMenuRowTone.Warning -> warnTint
        GlassMenuRowTone.Danger -> dangerTint
    }
    val prominent = action.tone == GlassMenuRowTone.Primary ||
        action.tone == GlassMenuRowTone.Warning ||
        action.tone == GlassMenuRowTone.Danger
    val labelColor = when (action.tone) {
        GlassMenuRowTone.Danger -> dangerTint
        GlassMenuRowTone.Warning -> warnTint
        else -> primaryText
    }
    val iconColor = when (action.tone) {
        GlassMenuRowTone.Danger -> dangerTint
        GlassMenuRowTone.Warning -> warnTint
        else -> accent
    }
    val chevronColor = when (action.tone) {
        GlassMenuRowTone.Danger -> dangerTint
        GlassMenuRowTone.Warning -> warnTint
        GlassMenuRowTone.Primary -> accent
        GlassMenuRowTone.Regular -> MutedFrostText
    }

    val shape = RoundedCornerShape(16.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .volnaTintedGlassSurface(
                shape = shape,
                cornerRadiusDp = 16.dp,
                tint = rowTint,
                prominent = prominent,
            )
            .clickable {
                HapticsEngine.stage1Snap(context)
                onDismiss()
                action.run()
            }
            .padding(horizontal = 15.dp, vertical = 12.dp),
    ) {
        action.glyph(iconColor)
        Text(
            text = action.title,
            color = labelColor,
            fontSize = 14.5.sp,
            fontWeight = if (prominent) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        ChevronRightGlyph(size = 11.dp, color = chevronColor)
    }
}

/**
 * Unified Volna Specular Glass App Context Dialog in Glass mode:
 * matches `WaveHomeQuickMenuDialog` & `VolnaGlassDialog` 1-to-1 across the entire launcher!
 */
@Composable
fun GlassMenu(
    app: AppEntry,
    @Suppress("UNUSED_PARAMETER") anchor: Rect,
    inDock: Boolean,
    dockApps: List<AppEntry> = emptyList(),
    onReorderDock: ((List<String>) -> Unit)? = null,
    allowUninstall: Boolean,
    @Suppress("UNUSED_PARAMETER") showAnchorPreview: Boolean = true,
    onDismiss: () -> Unit,
    onEditHomeScreen: () -> Unit,
    onToggleDock: (AppEntry) -> Unit,
    removeFromScreenLabel: String? = null,
    onRemoveFromScreen: (() -> Unit)? = null,
    onOpenWaveContext: ((AppEntry) -> Unit)? = null,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val primaryText = adaptivePrimaryTextColor()
    val accent = MaterialTheme.colorScheme.primary
    val waveState by WaveStateRepository.state.collectAsState()
    val displayTitle = waveState.customNames[app.packageName]?.takeIf { it.isNotBlank() } ?: app.label

    val shortcuts by produceState(emptyList<ShortcutInfo>(), app.key) {
        value = withContext(Dispatchers.IO) { Shortcuts.forApp(context, app, max = 4) }
    }
    val scIconPx = with(density) { 18.dp.roundToPx() }

    val actions = buildList {
        shortcuts.forEachIndexed { idx, shortcut ->
            add(
                MenuAction(
                    title = Shortcuts.label(shortcut),
                    tone = if (idx == 0) GlassMenuRowTone.Primary else GlassMenuRowTone.Regular,
                    glyph = { tint ->
                        val bmp = remember(shortcut.id, app.key) { Shortcuts.icon(context, shortcut, scIconPx) }
                        if (bmp != null) {
                            Image(bmp, contentDescription = null, modifier = Modifier.size(18.dp).clip(RoundedCornerShape(5.dp)))
                        } else {
                            OpenExternalLinkGlyph(size = 15.dp, color = tint)
                        }
                    },
                ) { Shortcuts.start(context, shortcut) },
            )
        }
        if (onOpenWaveContext != null) {
            add(
                MenuAction(
                    title = stringResource(R.string.more_app_options),
                    tone = if (shortcuts.isEmpty()) GlassMenuRowTone.Primary else GlassMenuRowTone.Regular,
                    glyph = { SlidersVectorGlyph(size = 16.dp, color = it) },
                ) {
                    onOpenWaveContext(app)
                },
            )
        }
        add(
            MenuAction(
                title = stringResource(R.string.edit_home_screen),
                tone = GlassMenuRowTone.Regular,
                glyph = { GridGlyph(size = 16.dp, color = it) },
            ) { onEditHomeScreen() },
        )
        add(
            MenuAction(
                title = stringResource(if (inDock) R.string.remove_from_dock else R.string.add_to_dock),
                tone = GlassMenuRowTone.Regular,
                glyph = { DockGlyph(size = 16.dp, color = it) },
            ) { onToggleDock(app) },
        )
        val appSpamMode = studio.alot.volna.launcher.core.VolnaSpamShieldEngine.resolveAppMode(app.packageName, waveState)
        val spamMenuLabelRes = when (appSpamMode) {
            studio.alot.volna.launcher.core.AppSpamFilterMode.SPAM_ALL -> R.string.glass_menu_spam_smart
            studio.alot.volna.launcher.core.AppSpamFilterMode.SMART -> R.string.glass_menu_spam_to_spam
            studio.alot.volna.launcher.core.AppSpamFilterMode.ALLOW_ALL -> R.string.glass_menu_spam_smart
        }
        val nextSpamMode = when (appSpamMode) {
            studio.alot.volna.launcher.core.AppSpamFilterMode.SPAM_ALL -> studio.alot.volna.launcher.core.AppSpamFilterMode.ALLOW_ALL
            studio.alot.volna.launcher.core.AppSpamFilterMode.SMART -> studio.alot.volna.launcher.core.AppSpamFilterMode.SPAM_ALL
            studio.alot.volna.launcher.core.AppSpamFilterMode.ALLOW_ALL -> studio.alot.volna.launcher.core.AppSpamFilterMode.SMART
        }
        add(
            MenuAction(
                title = stringResource(spamMenuLabelRes),
                tone = GlassMenuRowTone.Regular,
                glyph = { studio.alot.volna.launcher.home.wave.ShieldPrivateGlyph(size = 16.dp, color = it) },
            ) {
                studio.alot.volna.launcher.core.VolnaSpamShieldEngine.setAppMode(context, app.packageName, nextSpamMode)
            },
        )
        if (onRemoveFromScreen != null) {
            add(
                MenuAction(
                    title = removeFromScreenLabel ?: stringResource(R.string.glass_remove_shortcut_from_desktop),
                    tone = GlassMenuRowTone.Warning,
                    glyph = { CloseGlyph(size = 13.dp, color = it) },
                ) {
                    onRemoveFromScreen()
                },
            )
        }
        add(
            MenuAction(
                title = stringResource(R.string.app_info),
                tone = GlassMenuRowTone.Regular,
                glyph = { InfoGlyph(size = 16.dp, color = it) },
            ) { openAppInfo(context, app) },
        )
        if (allowUninstall && !app.isSystem) {
            add(
                MenuAction(
                    title = stringResource(R.string.uninstall_app_action),
                    tone = GlassMenuRowTone.Danger,
                    glyph = { MinusGlyph(size = 16.dp, color = it) },
                ) { uninstallApp(context, app) },
            )
        }
    }

    VolnaGlassDialog(
        onDismissRequest = onDismiss,
        accent = accent,
        maxWidth = 420.dp,
        maxHeight = 580.dp,
    ) {
        // Unified Jewel App Header + Circular Frosted Close Button
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            GlassIconImage(app = app, size = 44.dp)
            Text(
                text = displayTitle,
                color = primaryText,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(primaryText.copy(alpha = 0.08f))
                    .clickable {
                        HapticsEngine.stage1Snap(context)
                        onDismiss()
                    },
            ) {
                VolnaCloseCrossGlyph(size = 10.dp, color = MutedFrostText)
            }
        }

        if (inDock && dockApps.size > 1 && onReorderDock != null) {
            val dockIdx = dockApps.indexOfFirst { it.packageName == app.packageName }
            if (dockIdx >= 0) {
                VolnaInlineOrderStrip(
                    titleText = stringResource(R.string.dock_order_strip_title_fmt, dockIdx + 1, dockApps.size),
                    orderedApps = dockApps,
                    targetPackage = app.packageName,
                    accent = accent,
                    primaryText = primaryText,
                    onReorder = onReorderDock,
                )
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
        ) {
            actions.forEach { action ->
                UnifiedVolnaContextActionRow(
                    action = action,
                    accent = accent,
                    onDismiss = onDismiss,
                )
            }
        }
    }
}

/**
 * Unified Volna Specular Glass Folder Context Dialog in Glass mode:
 * zero double-dialog overlap, zero ghost-click on finger release, and 100% visual parity with VolnaGlassDialog!
 */
@Composable
fun GlassFolderMenu(
    folder: GlassFolderItem,
    @Suppress("UNUSED_PARAMETER") anchor: Rect,
    resolvedApps: List<AppEntry> = emptyList(),
    onDismiss: () -> Unit,
    onOpenFolder: () -> Unit,
    onToggleEnlarged: (() -> Unit)? = null,
    onEditFolder: () -> Unit,
    onEditHomeScreen: () -> Unit,
    onRemoveFolder: () -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val primaryText = adaptivePrimaryTextColor()
    val defaultAccent = MaterialTheme.colorScheme.primary
    val folderAccent = remember(folder.categoryId, defaultAccent) {
        SmartCategory.entries.firstOrNull { it.id == folder.categoryId }?.let { Color(it.accentArgb) } ?: defaultAccent
    }
    val miniPx = with(density) { 15.dp.roundToPx() }

    val toggleSizeTitle = stringResource(
        if (folder.enlarged) R.string.folder_make_compact_1x1 else R.string.folder_make_enlarged_2x2,
    )
    val actions = listOfNotNull(
        MenuAction(
            title = stringResource(R.string.glass_open_folder),
            tone = GlassMenuRowTone.Primary,
            glyph = { OpenExternalLinkGlyph(size = 15.dp, color = it) },
            run = onOpenFolder,
        ),
        onToggleEnlarged?.let { toggleFn ->
            MenuAction(
                title = toggleSizeTitle,
                tone = GlassMenuRowTone.Regular,
                glyph = { GridGlyph(size = 16.dp, color = it) },
                run = toggleFn,
            )
        },
        MenuAction(
            title = stringResource(R.string.glass_edit_folder),
            tone = GlassMenuRowTone.Regular,
            glyph = { SlidersVectorGlyph(size = 16.dp, color = it) },
            run = onEditFolder,
        ),
        MenuAction(
            title = stringResource(R.string.edit_home_screen),
            tone = GlassMenuRowTone.Regular,
            glyph = { GridGlyph(size = 16.dp, color = it) },
            run = onEditHomeScreen,
        ),
        MenuAction(
            title = stringResource(R.string.glass_remove_folder_from_screen),
            tone = GlassMenuRowTone.Danger,
            glyph = { CloseGlyph(size = 13.dp, color = it) },
            run = onRemoveFolder,
        ),
    )

    VolnaGlassDialog(
        onDismissRequest = onDismiss,
        accent = folderAccent,
        maxWidth = 420.dp,
    ) {
        // Unified Jewel 2x2 Folder Header + Count Pill + Circular Frosted Close Button
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .specularGlass(
                        shape = RoundedCornerShape(14.dp),
                        accentTint = folderAccent,
                        fillAlpha = 0.56f,
                        cornerRadiusDp = 14.dp,
                    )
                    .padding(4.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    listOf(0, 1, 2, 3).chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            pair.forEach { slotIdx ->
                                val app = resolvedApps.getOrNull(slotIdx)
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.size(15.dp),
                                ) {
                                    if (app != null) {
                                        val bmp = rememberAppIcon(app, miniPx, fullBleed = true)
                                        bmp?.let {
                                            Image(
                                                bitmap = it,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp).clip(RoundedCornerShape(4.dp)),
                                            )
                                        }
                                    } else {
                                        Box(
                                            Modifier
                                                .size(12.dp)
                                                .clip(RoundedCornerShape(3.5.dp))
                                                .background(primaryText.copy(alpha = 0.08f)),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Text(
                text = folder.title,
                color = primaryText,
                fontSize = 18.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(folderAccent.copy(alpha = 0.16f))
                    .padding(horizontal = 9.dp, vertical = 3.dp),
            ) {
                Text(
                    text = "${folder.appKeys.size}",
                    color = folderAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(primaryText.copy(alpha = 0.08f))
                    .clickable {
                        HapticsEngine.stage1Snap(context)
                        onDismiss()
                    },
            ) {
                VolnaCloseCrossGlyph(size = 10.dp, color = MutedFrostText)
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(9.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            actions.forEach { action ->
                UnifiedVolnaContextActionRow(
                    action = action,
                    accent = folderAccent,
                    onDismiss = onDismiss,
                )
            }
        }
    }
}
