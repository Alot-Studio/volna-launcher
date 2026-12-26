package studio.alot.volna.launcher.home.wave

import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow

import android.Manifest
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.zIndex
import studio.alot.volna.launcher.core.AppCatalogMemoryCache
import studio.alot.volna.launcher.theme.VolnaCompactActionPill
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.drawable.toBitmap
import studio.alot.volna.launcher.R
import studio.alot.volna.launcher.core.AiAssistantTarget
import studio.alot.volna.launcher.core.AiPromptSupportLevel
import studio.alot.volna.launcher.core.AppEntry
import studio.alot.volna.launcher.core.MapProviderTarget
import studio.alot.volna.launcher.core.PhoneMessengerTarget
import studio.alot.volna.launcher.core.BoundSecondaryAction
import studio.alot.volna.launcher.core.ContactResolver
import studio.alot.volna.launcher.core.BankTransferShortcuts
import studio.alot.volna.launcher.core.ExternalRouters
import studio.alot.volna.launcher.core.GigaModelState
import studio.alot.volna.launcher.core.GigaTranscribeManager
import studio.alot.volna.launcher.core.HapticIntensity
import studio.alot.volna.launcher.core.HapticsEngine
import studio.alot.volna.launcher.core.IconCache
import studio.alot.volna.launcher.core.IconOverrideSpec
import studio.alot.volna.launcher.core.IconPack
import studio.alot.volna.launcher.core.IconPackManager
import studio.alot.volna.launcher.core.InlineFolderState
import studio.alot.volna.launcher.core.LauncherBackupManager
import studio.alot.volna.launcher.core.LauncherConfig
import studio.alot.volna.launcher.core.LocalVolnaPosture
import studio.alot.volna.launcher.core.VolnaPostureKind
import studio.alot.volna.launcher.core.VolnaSpatialContinuum
import studio.alot.volna.launcher.core.LauncherNotificationHub
import studio.alot.volna.launcher.core.PhoneSettings
import studio.alot.volna.launcher.core.PopupWidgetBinding
import studio.alot.volna.launcher.core.RestrictedAccessTarget
import studio.alot.volna.launcher.core.Shortcuts
import studio.alot.volna.launcher.core.SmartAppCategorizer
import studio.alot.volna.launcher.core.SystemAppCapabilitySets
import studio.alot.volna.launcher.core.SystemGestureExecutor
import studio.alot.volna.launcher.core.WaveLauncherState
import studio.alot.volna.launcher.core.WaveStateRepository
import studio.alot.volna.launcher.core.openAppInfo
import studio.alot.volna.launcher.core.rememberAppIcon
import studio.alot.volna.launcher.core.uninstallApp
import studio.alot.volna.launcher.home.PhoneControls
import studio.alot.volna.launcher.home.glass.CloseGlyph
import studio.alot.volna.launcher.home.glass.InfoGlyph
import studio.alot.volna.launcher.home.glass.MinusGlyph
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.luminance
import studio.alot.volna.launcher.theme.DESIGNER_FIXED_PRESETS
import studio.alot.volna.launcher.theme.DayPeriod
import studio.alot.volna.launcher.theme.DesignerColorPreset
import studio.alot.volna.launcher.theme.GeminiAtmospherePreviewCanvas
import studio.alot.volna.launcher.theme.GeminiLivingHorizon
import studio.alot.volna.launcher.theme.LocalIsDarkTheme
import studio.alot.volna.launcher.theme.MutedFrostText
import studio.alot.volna.launcher.theme.VOLNA_GLASS_ICON_PACK_ID
import studio.alot.volna.launcher.theme.VOLNA_SYSTEM_ICON_OVERRIDE_ID
import java.time.LocalTime
import studio.alot.volna.launcher.theme.adaptiveIconJewelFrame
import studio.alot.volna.launcher.theme.ObsidianSurface
import studio.alot.volna.launcher.theme.adaptivePrimaryTextColor
import studio.alot.volna.launcher.plugins.VolnaPluginsSettingsSection
import studio.alot.volna.launcher.theme.VolnaDialogHeader
import studio.alot.volna.launcher.theme.VolnaDialogPrimaryButton
import studio.alot.volna.launcher.theme.VolnaButtonTone
import studio.alot.volna.launcher.theme.VolnaDialogSecondaryButton
import studio.alot.volna.launcher.theme.VolnaGlassButton
import studio.alot.volna.launcher.theme.VolnaGlassChip
import studio.alot.volna.launcher.theme.resolveAdaptiveAccent
import androidx.compose.ui.graphics.luminance
import studio.alot.volna.launcher.theme.VolnaGlassPillButton
import studio.alot.volna.launcher.theme.volnaTintedGlassSurface
import studio.alot.volna.launcher.theme.VolnaGlassDialog
import studio.alot.volna.launcher.theme.VolnaGlassTextField
import studio.alot.volna.launcher.theme.VolnaSelectBadge
import studio.alot.volna.launcher.theme.specularGlass
import studio.alot.volna.launcher.widgets.AppWidgets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private val THEME_BACKGROUNDS = listOf("wallpaper", "#000000", "#101418", "#1B1B2F", "#2B2118", "#FFFFFF", "#F5F0E6")
private val THEME_ACCENTS = listOf("wallpaper", "#FFFFFF", "#A8C7FA", "#81C784", "#FFB74D", "#F48FB1", "#CE93D8", "#4DD0E1", "#FF5252")

private fun parseSwatchHex(value: String): Color =
    Color(0xFF000000 or value.removePrefix("#").toLong(16))

/**
 * Compact Specular Glass Quick Menu shown on long-press of empty home screen space:
 * makes adding & editing Home widgets and opening Launcher Settings 1-tap obvious!
 */
/**
 * Prunes uninstalled/stale package names while preserving exact user-defined sequence and deduplicating.
 * Fixes the non-sequential badge numbering bug (`1, 3, 6, 7` / inflated `Selected: N`) when seed or
 * previously uninstalled packages lingered in the saved selection list.
 */
internal fun sanitizeAndOrderSelectedPackages(
    selected: List<String>,
    availablePackages: Set<String>,
): List<String> {
    if (selected.isEmpty() || availablePackages.isEmpty()) return emptyList()
    val seen = HashSet<String>(selected.size)
    val out = ArrayList<String>(selected.size)
    for (pkg in selected) {
        if (pkg in availablePackages && seen.add(pkg)) {
            out.add(pkg)
        }
    }
    return out
}

/**
 * Pure immutable reorder helper shifting item at [fromIndex] to [toIndex].
 */
internal fun moveItemInOrderedList(
    items: List<String>,
    fromIndex: Int,
    toIndex: Int,
): List<String> {
    if (items.size <= 1) return items
    if (fromIndex !in items.indices || toIndex !in items.indices || fromIndex == toIndex) return items
    val mutable = items.toMutableList()
    val moved = mutable.removeAt(fromIndex)
    mutable.add(toIndex, moved)
    return mutable
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun VolnaFavoritesOrderDialog(
    allApps: List<AppEntry>,
    waveState: WaveLauncherState,
    configFavorites: List<String>,
    accent: Color,
    onSaveConfigFavorites: ((List<String>) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()
    val activeProf = remember(waveState) { waveState.resolveActiveProfile(java.time.LocalDateTime.now()) }
    val hasProfileOverride = activeProf != null && activeProf.id != "all" && activeProf.favoritesOverride.isNotEmpty()
    val initialFavs = remember(waveState.favorites, waveState.favoritesCustomized, configFavorites, activeProf) {
        resolveEffectiveWaveFavoritePackages(
            waveState = waveState,
            configFavorites = configFavorites,
            activeProfileFavoritesOverride = activeProf?.favoritesOverride,
        )
    }
    val pickerTitle = if (hasProfileOverride && activeProf != null) {
        "${activeProf.name} · ${stringResource(R.string.favorite_apps)}"
    } else {
        stringResource(R.string.quick_menu_manage_favorites)
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxSize().semantics { testTagsAsResourceId = true },
            color = ObsidianSurface,
        ) {
            UnifiedFavoritesPicker(
                apps = allApps,
                customNames = waveState.customNames,
                initial = initialFavs,
                title = pickerTitle,
                primaryText = primaryText,
                accent = accent,
                showOrderNumbers = true,
                onDone = { chosen ->
                    HapticsEngine.stage1Snap(context)
                    val clean = chosen.distinct()
                    if (hasProfileOverride && activeProf != null) {
                        WaveStateRepository.update(context) { st ->
                            st.copy(
                                profiles = st.profiles.map { prof ->
                                    if (prof.id == activeProf.id) prof.copy(favoritesOverride = clean) else prof
                                },
                            )
                        }
                    } else {
                        WaveStateRepository.update(context) { st ->
                            st.copy(favorites = clean, favoritesCustomized = true)
                        }
                        onSaveConfigFavorites?.invoke(clean)
                    }
                    onDismiss()
                },
            )
        }
    }
}

@Composable
internal fun VolnaInlineOrderStrip(
    titleText: String,
    orderedApps: List<AppEntry>,
    targetPackage: String,
    accent: Color,
    primaryText: Color,
    trailingHeaderActionLabel: String? = null,
    onTrailingHeaderAction: (() -> Unit)? = null,
    onReorder: (List<String>) -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val pkgs = remember(orderedApps) { orderedApps.map { it.packageName } }
    val currentIdx = pkgs.indexOf(targetPackage)
    if (currentIdx < 0 || orderedApps.size <= 1) return

    val currentPkgsState by rememberUpdatedState(pkgs)
    val currentOnReorder by rememberUpdatedState(onReorder)
    val slotStepPx = with(density) { 40.dp.toPx() }
    val iconPx = remember(density) { with(density) { 28.dp.roundToPx() } }
    var dragAccumPx by remember(targetPackage) { mutableFloatStateOf(0f) }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .volnaTintedGlassSurface(
                shape = RoundedCornerShape(15.dp),
                cornerRadiusDp = 15.dp,
                tint = accent,
                prominent = false,
            )
            .padding(horizontal = 11.dp, vertical = 9.dp)
            .testTag("inline-order-strip"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = titleText,
                color = primaryText.copy(alpha = 0.90f),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (trailingHeaderActionLabel != null && onTrailingHeaderAction != null) {
                VolnaCompactActionPill(
                    label = trailingHeaderActionLabel,
                    tint = accent,
                    prominent = false,
                    onClick = onTrailingHeaderAction,
                )
            }
            // Move Earlier (← / ↑)
            val canPrev = currentIdx > 0
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(primaryText.copy(alpha = if (canPrev) 0.09f else 0.03f))
                    .border(
                        width = 0.75.dp,
                        color = if (canPrev) accent.copy(alpha = 0.34f) else primaryText.copy(alpha = 0.06f),
                        shape = RoundedCornerShape(9.dp),
                    )
                    .clickable(enabled = canPrev) {
                        HapticsEngine.stage1Snap(context)
                        onReorder(moveItemInOrderedList(pkgs, currentIdx, currentIdx - 1))
                    }
                    .testTag("order-move-prev-btn"),
            ) {
                OrderArrowMicroGlyph(direction = -1, horizontal = true, color = if (canPrev) accent else MutedFrostText.copy(alpha = 0.45f))
            }
            // Move Later (→ / ↓)
            val canNext = currentIdx < pkgs.lastIndex
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(primaryText.copy(alpha = if (canNext) 0.09f else 0.03f))
                    .border(
                        width = 0.75.dp,
                        color = if (canNext) accent.copy(alpha = 0.34f) else primaryText.copy(alpha = 0.06f),
                        shape = RoundedCornerShape(9.dp),
                    )
                    .clickable(enabled = canNext) {
                        HapticsEngine.stage1Snap(context)
                        onReorder(moveItemInOrderedList(pkgs, currentIdx, currentIdx + 1))
                    }
                    .testTag("order-move-next-btn"),
            ) {
                OrderArrowMicroGlyph(direction = 1, horizontal = true, color = if (canNext) accent else MutedFrostText.copy(alpha = 0.45f))
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .pointerInput(targetPackage, slotStepPx) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragAccumPx = 0f },
                        onDragEnd = { dragAccumPx = 0f },
                        onDragCancel = { dragAccumPx = 0f },
                    ) { change, dragAmount ->
                        change.consume()
                        dragAccumPx += dragAmount
                        while (kotlin.math.abs(dragAccumPx) >= slotStepPx) {
                            val step = if (dragAccumPx > 0f) 1 else -1
                            val liveList = currentPkgsState
                            val idxNow = liveList.indexOf(targetPackage)
                            val targetIdx = (idxNow + step).coerceIn(0, liveList.lastIndex)
                            if (idxNow >= 0 && targetIdx != idxNow) {
                                HapticsEngine.alphabetTick(context, targetIdx)
                                currentOnReorder(moveItemInOrderedList(liveList, idxNow, targetIdx))
                                dragAccumPx -= step * slotStepPx
                            } else {
                                dragAccumPx = 0f
                                break
                            }
                        }
                    }
                },
        ) {
            orderedApps.forEachIndexed { idx, slotApp ->
                val isTarget = slotApp.packageName == targetPackage
                val slotBmp = studio.alot.volna.launcher.core.rememberAppIcon(slotApp, iconPx)
                val slotShape = RoundedCornerShape(10.dp)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(slotShape)
                        .background(if (isTarget) accent.copy(alpha = 0.20f) else primaryText.copy(alpha = 0.05f))
                        .border(
                            width = if (isTarget) 1.35.dp else 0.7.dp,
                            color = if (isTarget) accent else primaryText.copy(alpha = 0.11f),
                            shape = slotShape,
                        )
                        .clickable {
                            if (!isTarget) {
                                HapticsEngine.stage1Snap(context)
                                onReorder(moveItemInOrderedList(pkgs, currentIdx, idx))
                            }
                        }
                        .testTag("order-slot-${slotApp.packageName}"),
                ) {
                    if (slotBmp != null) {
                        Image(
                            bitmap = slotBmp,
                            contentDescription = slotApp.label,
                            modifier = Modifier
                                .size(if (isTarget) 24.dp else 22.dp)
                                .clip(RoundedCornerShape(6.dp)),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun OrderArrowMicroGlyph(
    direction: Int,
    horizontal: Boolean,
    size: androidx.compose.ui.unit.Dp = 12.dp,
    color: Color,
) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = s * 0.15f
        val path = Path().apply {
            if (horizontal) {
                if (direction < 0) {
                    moveTo(s * 0.64f, s * 0.22f)
                    lineTo(s * 0.34f, s * 0.50f)
                    lineTo(s * 0.64f, s * 0.78f)
                } else {
                    moveTo(s * 0.36f, s * 0.22f)
                    lineTo(s * 0.66f, s * 0.50f)
                    lineTo(s * 0.36f, s * 0.78f)
                }
            } else {
                if (direction < 0) {
                    moveTo(s * 0.22f, s * 0.64f)
                    lineTo(s * 0.50f, s * 0.34f)
                    lineTo(s * 0.78f, s * 0.64f)
                } else {
                    moveTo(s * 0.22f, s * 0.36f)
                    lineTo(s * 0.50f, s * 0.66f)
                    lineTo(s * 0.78f, s * 0.36f)
                }
            }
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
private fun DragHandleThreeBarsGlyph(
    size: androidx.compose.ui.unit.Dp = 15.dp,
    color: Color,
) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = (h * 0.115f).coerceAtLeast(1.5f)
        for (yFrac in listOf(0.26f, 0.50f, 0.74f)) {
            drawLine(
                color = color,
                start = Offset(w * 0.16f, h * yFrac),
                end = Offset(w * 0.84f, h * yFrac),
                strokeWidth = sw,
                cap = StrokeCap.Round,
            )
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun WaveHomeQuickMenuDialog(
    widgetCount: Int,
    accent: Color,
    onAddWidget: () -> Unit,
    onManageWidgets: (() -> Unit)? = null,
    onManageFavorites: (() -> Unit)? = null,
    onAddFolder: (() -> Unit)? = null,
    onAddShortcut: (() -> Unit)? = null,
    onEditWorkspace: (() -> Unit)? = null,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()

    @Composable
    fun QuickMenuGlassRow(
        label: String,
        prominent: Boolean,
        testTag: String? = null,
        icon: @Composable () -> Unit,
        onClick: () -> Unit,
    ) {
        val shape = RoundedCornerShape(16.dp)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .volnaTintedGlassSurface(
                    shape = shape,
                    cornerRadiusDp = 16.dp,
                    tint = accent,
                    prominent = prominent,
                )
                .clickable {
                    HapticsEngine.stage1Snap(context)
                    onDismiss()
                    onClick()
                }
                .padding(horizontal = 15.dp, vertical = 12.5.dp)
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        ) {
            icon()
            Text(
                text = label,
                color = primaryText,
                fontSize = 15.sp,
                fontWeight = if (prominent) FontWeight.SemiBold else FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
            ChevronRightGlyph(size = 11.dp, color = if (prominent) accent else MutedFrostText)
        }
    }

    VolnaGlassDialog(
        onDismissRequest = onDismiss,
        accent = accent,
        maxWidth = 420.dp,
        cardModifier = Modifier.testTag("home-quick-menu"),
    ) {
        VolnaDialogHeader(
            title = stringResource(R.string.quick_menu_header_title),
            accent = accent,
            onClose = onDismiss,
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(9.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (onAddFolder != null) {
                QuickMenuGlassRow(
                    label = stringResource(R.string.quick_menu_add_folder),
                    prominent = true,
                    testTag = "quick-add-folder-btn",
                    icon = { QuickFolderVectorGlyph(size = 16.dp, color = accent) },
                    onClick = onAddFolder,
                )
            }

            if (onAddShortcut != null) {
                QuickMenuGlassRow(
                    label = stringResource(R.string.quick_menu_add_shortcut),
                    prominent = false,
                    testTag = "quick-add-shortcut-btn",
                    icon = { QuickShortcutPlusGlyph(size = 16.dp, color = accent) },
                    onClick = onAddShortcut,
                )
            }

            if (widgetCount < 4) {
                QuickMenuGlassRow(
                    label = "+ " + stringResource(R.string.home_add_widget_action),
                    prominent = onAddFolder == null,
                    testTag = "quick-add-widget-btn",
                    icon = { WidgetMiniGlyph(size = 16.dp, color = accent) },
                    onClick = onAddWidget,
                )
            }

            if (onEditWorkspace != null) {
                QuickMenuGlassRow(
                    label = stringResource(R.string.quick_menu_edit_desktop),
                    prominent = false,
                    testTag = "quick-edit-desktop-btn",
                    icon = { WidgetMiniGlyph(size = 15.dp, color = accent) },
                    onClick = onEditWorkspace,
                )
            } else if (widgetCount > 0 && onManageWidgets != null) {
                QuickMenuGlassRow(
                    label = stringResource(R.string.home_manage_widgets_action, widgetCount),
                    prominent = false,
                    icon = { WidgetMiniGlyph(size = 15.dp, color = accent) },
                    onClick = onManageWidgets,
                )
            }

            if (onManageFavorites != null) {
                QuickMenuGlassRow(
                    label = stringResource(R.string.quick_menu_manage_favorites),
                    prominent = false,
                    testTag = "quick-manage-favorites-btn",
                    icon = { ContextStarGlyph(filled = true, color = accent) },
                    onClick = onManageFavorites,
                )
            }

            QuickMenuGlassRow(
                label = stringResource(R.string.home_open_settings_action),
                prominent = false,
                testTag = "quick-open-settings-btn",
                icon = { SlidersVectorGlyph(size = 16.dp, color = accent) },
                onClick = onOpenSettings,
            )
        }
    }
}

@Composable
private fun QuickFolderVectorGlyph(size: androidx.compose.ui.unit.Dp = 16.dp, color: Color) {
    androidx.compose.foundation.Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = s * 0.11f
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(s * 0.10f, s * 0.28f)
            lineTo(s * 0.40f, s * 0.28f)
            lineTo(s * 0.49f, s * 0.39f)
            lineTo(s * 0.90f, s * 0.39f)
            lineTo(s * 0.90f, s * 0.80f)
            lineTo(s * 0.10f, s * 0.80f)
            close()
        }
        drawPath(
            path = path,
            color = color,
            style = androidx.compose.ui.graphics.drawscope.Stroke(
                width = sw,
                join = androidx.compose.ui.graphics.StrokeJoin.Round,
            ),
        )
    }
}

@Composable
private fun QuickShortcutPlusGlyph(size: androidx.compose.ui.unit.Dp = 16.dp, color: Color) {
    androidx.compose.foundation.Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = s * 0.115f
        drawRoundRect(
            color = color,
            topLeft = androidx.compose.ui.geometry.Offset(s * 0.12f, s * 0.12f),
            size = androidx.compose.ui.geometry.Size(s * 0.76f, s * 0.76f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(s * 0.22f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = sw),
        )
        drawLine(
            color = color,
            start = androidx.compose.ui.geometry.Offset(s * 0.50f, s * 0.31f),
            end = androidx.compose.ui.geometry.Offset(s * 0.50f, s * 0.69f),
            strokeWidth = sw,
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = androidx.compose.ui.geometry.Offset(s * 0.31f, s * 0.50f),
            end = androidx.compose.ui.geometry.Offset(s * 0.69f, s * 0.50f),
            strokeWidth = sw,
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
        )
    }
}

/**
 * 2-Step Guided Unlock Dialog for Android 13+ / HyperOS "Настройки с ограниченным доступом" (Restricted Settings).
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun WaveRestrictedSettingsDialog(
    target: RestrictedAccessTarget,
    accent: Color,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()

    VolnaGlassDialog(
        onDismissRequest = onDismiss,
        accent = accent,
        maxWidth = 440.dp,
        cardModifier = Modifier.testTag("restricted-settings-dialog"),
    ) {
        VolnaDialogHeader(
            title = stringResource(R.string.restricted_title),
            accent = accent,
            onClose = onDismiss,
        )
        Text(
            text = stringResource(R.string.restricted_body),
            color = MutedFrostText,
            fontSize = 13.5.sp,
            lineHeight = 19.sp,
        )

        VolnaDialogPrimaryButton(
            text = stringResource(R.string.restricted_step1_btn),
            accent = accent,
            onClick = { SystemGestureExecutor.openAppDetailsForRestrictedUnlock(context) },
            modifier = Modifier.fillMaxWidth(),
        )

        VolnaDialogSecondaryButton(
            text = stringResource(
                if (target == RestrictedAccessTarget.NOTIFICATIONS) {
                    R.string.restricted_step2_notif_btn
                } else {
                    R.string.restricted_step2_acc_btn
                },
            ),
            onClick = {
                onDismiss()
                when (target) {
                    RestrictedAccessTarget.NOTIFICATIONS -> {
                        LauncherNotificationHub.ensureComponentEnabled(context)
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                            )
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class, ExperimentalLayoutApi::class)
@Composable
fun WaveAppContextSheet(
    app: AppEntry,
    waveState: WaveLauncherState,
    configFavorites: List<String> = emptyList(),
    allApps: List<AppEntry> = AppCatalogMemoryCache.latest,
    allowUninstall: Boolean,
    accent: Color,
    removeShortcutLabel: String? = null,
    onRemoveShortcut: (() -> Unit)? = null,
    onOpenFavoritesManager: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onOpenPopupAfterBind: (String, PopupWidgetBinding) -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val primaryText = adaptivePrimaryTextColor()
    val displayLabel = waveState.customNames[app.packageName]?.takeIf { it.isNotBlank() } ?: app.label
    val activeProf = remember(waveState) { waveState.resolveActiveProfile(java.time.LocalDateTime.now()) }
    val hasProfileFavOverride = activeProf != null && activeProf.id != "all" && activeProf.favoritesOverride.isNotEmpty()
    val effectiveFavPkgs = remember(waveState.favorites, waveState.favoritesCustomized, configFavorites, activeProf) {
        resolveEffectiveWaveFavoritePackages(
            waveState = waveState,
            configFavorites = configFavorites,
            activeProfileFavoritesOverride = activeProf?.favoritesOverride,
        )
    }
    val isFavorite = app.packageName in effectiveFavPkgs
    val isMindful = app.packageName in waveState.mindfulApps
    val inAnyFolder = remember(waveState.inlineFolders, app.packageName) {
        waveState.inlineFolders.any { app.packageName in it.apps }
    }

    var styleExpanded by remember { mutableStateOf(false) }
    var renameDraft by remember(displayLabel) { mutableStateOf(displayLabel) }
    var pickingFolder by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var pickingCustomIcon by remember { mutableStateOf(false) }

    val capabilities by produceState(SystemAppCapabilitySets.EMPTY, app.packageName) {
        value = withContext(Dispatchers.IO) { SmartAppCategorizer.querySystemIntentCapabilities(context) }
    }
    val smartCategory = remember(app, displayLabel, capabilities) {
        SmartAppCategorizer.categorize(app, waveState.customNames[app.packageName], capabilities)
    }
    val isBrowserApp = remember(app.packageName, capabilities) {
        SmartAppCategorizer.isBrowserApp(app.packageName, capabilities)
    }

    val shortcuts by produceState(emptyList<ShortcutInfo>(), app.key) {
        value = withContext(Dispatchers.IO) { Shortcuts.forApp(context, app, max = 5) }
    }

    if (pickingCustomIcon) {
        PerAppIconPickerDialog(
            app = app,
            waveState = waveState,
            onDismiss = { pickingCustomIcon = false },
            onPicked = {
                pickingCustomIcon = false
                onDismiss()
            },
        )
        return
    }

    val posture = LocalVolnaPosture.current
    val boundSecondary = waveState.secondaryActions[app.packageName]
    val hasBoundPopupWidget = app.packageName in waveState.popupWidgets
    val catTint = Color(smartCategory.accentArgb)

    VolnaGlassDialog(
        onDismissRequest = onDismiss,
        accent = accent,
        maxWidth = 460.dp,
        cardModifier = Modifier.testTag("app-context-sheet"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
        ) {
            // 1. JEWEL HEADER: App Icon Pedestal + Title + Smart Category Pill + Info & Close Buttons
            val iconPx = with(density) { 48.dp.roundToPx() }
            val iconBmp = rememberAppIcon(app, iconPx)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(50.dp)
                        .adaptiveIconJewelFrame(RoundedCornerShape(15.dp), accent),
                ) {
                    iconBmp?.let {
                        Image(
                            bitmap = it,
                            contentDescription = displayLabel,
                            modifier = Modifier.matchParentSize(),
                        )
                    }
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = displayLabel,
                        color = primaryText,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(catTint.copy(alpha = 0.18f))
                                .border(0.75.dp, catTint.copy(alpha = 0.44f), RoundedCornerShape(50))
                                .padding(horizontal = 9.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = stringResource(smartCategory.titleRes),
                                color = catTint,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(primaryText.copy(alpha = 0.08f))
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            onDismiss()
                            openAppInfo(context, app)
                        },
                ) {
                    InfoGlyph(size = 16.dp, color = primaryText.copy(alpha = 0.82f))
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(primaryText.copy(alpha = 0.08f))
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            onDismiss()
                        },
                ) {
                    CloseGlyph(size = 11.dp, color = MutedFrostText)
                }
            }

            // 2. TACTILE 3-TILE QUICK ACTION BAR: [Избранное | В папку | Вид и имя]
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                ContextQuickTile(
                    label = stringResource(if (isFavorite) R.string.ctx_tile_in_favorites else R.string.ctx_tile_favorite),
                    active = isFavorite,
                    accent = accent,
                    primaryText = primaryText,
                    glyph = { tint -> ContextStarGlyph(filled = isFavorite, color = tint) },
                    modifier = Modifier.weight(1f),
                ) {
                    HapticsEngine.stage1Snap(context)
                    WaveStateRepository.update(context) { st ->
                        if (hasProfileFavOverride) {
                            val updatedProfiles = st.profiles.map { prof ->
                                if (prof.id == activeProf.id) {
                                    val nextOverride = if (isFavorite) {
                                        prof.favoritesOverride - app.packageName
                                    } else {
                                        (prof.favoritesOverride + app.packageName).distinct()
                                    }
                                    prof.copy(favoritesOverride = nextOverride)
                                } else {
                                    prof
                                }
                            }
                            st.copy(profiles = updatedProfiles)
                        } else {
                            val baseFavs = resolveEffectiveWaveFavoritePackages(st, configFavorites, null)
                            val nextFavs = if (isFavorite) {
                                baseFavs - app.packageName
                            } else {
                                (baseFavs + app.packageName).distinct()
                            }
                            st.copy(favorites = nextFavs, favoritesCustomized = true)
                        }
                    }
                    onDismiss()
                }

                ContextQuickTile(
                    label = stringResource(R.string.ctx_tile_folder),
                    active = pickingFolder || inAnyFolder,
                    accent = accent,
                    primaryText = primaryText,
                    glyph = { tint -> ContextFolderGlyph(color = tint) },
                    modifier = Modifier.weight(1f),
                ) {
                    HapticsEngine.stage1Snap(context)
                    pickingFolder = !pickingFolder
                    if (pickingFolder) styleExpanded = false
                }

                ContextQuickTile(
                    label = stringResource(R.string.ctx_tile_style),
                    active = styleExpanded || app.packageName in waveState.customNames || app.packageName in waveState.perAppIconOverrides,
                    accent = accent,
                    primaryText = primaryText,
                    glyph = { tint -> SparkleAiGlyph(size = 17.dp, color = tint) },
                    modifier = Modifier.weight(1f),
                ) {
                    HapticsEngine.stage1Snap(context)
                    styleExpanded = !styleExpanded
                    if (styleExpanded) pickingFolder = false
                }
            }

            val orderedInstalledFavorites = remember(effectiveFavPkgs, allApps) {
                val byPkg = allApps.associateBy { it.packageName }
                effectiveFavPkgs.mapNotNull { byPkg[it] }.distinctBy { it.packageName }
            }
            if (isFavorite && orderedInstalledFavorites.size > 1) {
                val curPos = orderedInstalledFavorites.indexOfFirst { it.packageName == app.packageName }
                if (curPos >= 0) {
                    VolnaInlineOrderStrip(
                        titleText = stringResource(
                            R.string.fav_order_strip_title_fmt,
                            curPos + 1,
                            orderedInstalledFavorites.size,
                        ),
                        orderedApps = orderedInstalledFavorites,
                        targetPackage = app.packageName,
                        accent = accent,
                        primaryText = primaryText,
                        trailingHeaderActionLabel = if (onOpenFavoritesManager != null) {
                            stringResource(R.string.fav_order_open_all_btn)
                        } else {
                            null
                        },
                        onTrailingHeaderAction = if (onOpenFavoritesManager != null) {
                            {
                                onDismiss()
                                onOpenFavoritesManager()
                            }
                        } else {
                            null
                        },
                        onReorder = { nextOrderedInstalled ->
                            val installedSet = orderedInstalledFavorites.mapTo(HashSet()) { it.packageName }
                            val cleanNext = sanitizeAndOrderSelectedPackages(nextOrderedInstalled, installedSet)
                            WaveStateRepository.update(context) { st ->
                                if (hasProfileFavOverride && activeProf != null) {
                                    st.copy(
                                        profiles = st.profiles.map { prof ->
                                            if (prof.id == activeProf.id) prof.copy(favoritesOverride = cleanNext) else prof
                                        },
                                    )
                                } else {
                                    st.copy(favorites = cleanNext, favoritesCustomized = true)
                                }
                            }
                        },
                    )
                }
            }

            // Expandable Inline Folder Picker Card
            AnimatedVisibility(
                visible = pickingFolder,
                enter = fadeIn(waveSpring()) + expandVertically(waveSpring()),
                exit = fadeOut(waveSpring()) + shrinkVertically(waveSpring()),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(primaryText.copy(alpha = 0.06f))
                        .border(0.75.dp, accent.copy(alpha = 0.30f), RoundedCornerShape(16.dp))
                        .padding(12.dp),
                ) {
                    waveState.inlineFolders.forEach { folder ->
                        val inFolder = app.packageName in folder.apps
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (inFolder) accent.copy(alpha = 0.14f) else Color.Transparent)
                                .clickable {
                                    HapticsEngine.stage1Snap(context)
                                    WaveStateRepository.update(context) { st ->
                                        val updated = st.inlineFolders.mapNotNull { f ->
                                            if (f.id != folder.id) {
                                                f
                                            } else {
                                                val apps = if (inFolder) f.apps - app.packageName else (f.apps + app.packageName).distinct().take(5)
                                                if (apps.isEmpty()) null else f.copy(apps = apps)
                                            }
                                        }
                                        st.copy(inlineFolders = updated)
                                    }
                                    pickingFolder = false
                                    onDismiss()
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                        ) {
                            Text(folder.name, color = primaryText, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                            Text(if (inFolder) "✓" else "+", color = accent, fontWeight = FontWeight.Bold)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VolnaGlassTextField(
                            value = newFolderName,
                            onValueChange = { newFolderName = it },
                            placeholder = stringResource(R.string.folder_name_hint),
                            accent = accent,
                            modifier = Modifier.weight(1f),
                        )
                        VolnaDialogPrimaryButton(
                            text = "+",
                            accent = accent,
                            enabled = newFolderName.isNotBlank(),
                            onClick = {
                                val clean = newFolderName.trim()
                                if (clean.isNotEmpty()) {
                                    WaveStateRepository.update(context) { st ->
                                        val f = InlineFolderState(
                                            id = "fld_${System.currentTimeMillis()}",
                                            name = clean,
                                            apps = listOf(app.packageName),
                                        )
                                        st.copy(inlineFolders = st.inlineFolders + f)
                                    }
                                    pickingFolder = false
                                    onDismiss()
                                }
                            },
                        )
                    }
                }
            }

            // Expandable Style & Name Customization Card (Rename + Per-App Custom Icon)
            AnimatedVisibility(
                visible = styleExpanded,
                enter = fadeIn(waveSpring()) + expandVertically(waveSpring()),
                exit = fadeOut(waveSpring()) + shrinkVertically(waveSpring()),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(primaryText.copy(alpha = 0.06f))
                        .border(0.75.dp, accent.copy(alpha = 0.30f), RoundedCornerShape(16.dp))
                        .padding(12.dp),
                ) {
                    VolnaGlassTextField(
                        value = renameDraft,
                        onValueChange = { renameDraft = it },
                        label = stringResource(R.string.rename_app),
                        placeholder = app.label,
                        accent = accent,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        VolnaDialogPrimaryButton(
                            text = stringResource(R.string.save),
                            accent = accent,
                            onClick = {
                                val trimmed = renameDraft.trim()
                                WaveStateRepository.update(context) { st ->
                                    val nextMap = if (trimmed.isEmpty() || trimmed == app.label) {
                                        st.customNames - app.packageName
                                    } else {
                                        st.customNames + (app.packageName to trimmed)
                                    }
                                    st.copy(customNames = nextMap)
                                }
                                styleExpanded = false
                                onDismiss()
                            },
                        )

                        if (app.packageName in waveState.customNames) {
                            VolnaGlassPillButton(
                                text = stringResource(R.string.reset_name),
                                accent = accent,
                                tone = VolnaButtonTone.Neutral,
                                onClick = {
                                    WaveStateRepository.update(context) { st ->
                                        st.copy(customNames = st.customNames - app.packageName)
                                    }
                                    styleExpanded = false
                                    onDismiss()
                                },
                            )
                        }

                        Spacer(Modifier.weight(1f))

                        VolnaGlassButton(
                            text = stringResource(R.string.change_icon),
                            accent = accent,
                            compact = true,
                            onClick = { pickingCustomIcon = true },
                        )
                    }
                }
            }

            if (posture.supportsSplitScreen) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.16f))
                        .clickable {
                            onDismiss()
                            VolnaSpatialContinuum.openAppInSplitScreen(context, app)
                        }
                        .padding(horizontal = 13.dp, vertical = 10.dp)
                        .testTag("open-split-screen-btn"),
                ) {
                    SplitScreenVectorGlyph(size = 16.dp, color = accent)
                    Text(
                        text = stringResource(R.string.open_split_screen),
                        color = primaryText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            // 3. NATIVE APP SHORTCUTS CARD (with real shortcut icon & 1-tap [Свайп →] binding badge)
            if (shortcuts.isNotEmpty()) {
                val scIconPx = with(density) { 22.dp.roundToPx() }
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(primaryText.copy(alpha = 0.05f))
                        .padding(8.dp),
                ) {
                    shortcuts.forEach { sc ->
                        val scLabel = Shortcuts.label(sc)
                        val scBmp = remember(sc.id, app.key) { Shortcuts.icon(context, sc, scIconPx) }
                        val isBoundShortcut = boundSecondary?.type == "shortcut" && boundSecondary.shortcutId == sc.id
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(primaryText.copy(alpha = 0.04f))
                                .clickable {
                                    HapticsEngine.stage1Snap(context)
                                    onDismiss()
                                    Shortcuts.start(context, sc)
                                }
                                .padding(horizontal = 11.dp, vertical = 9.dp)
                                .testTag("shortcut"),
                        ) {
                            if (scBmp != null) {
                                Image(
                                    bitmap = scBmp,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp).clip(RoundedCornerShape(6.dp)),
                                )
                            } else {
                                OpenExternalLinkGlyph(size = 14.dp, color = accent)
                            }
                            Text(
                                text = scLabel,
                                color = primaryText,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = stringResource(if (isBoundShortcut) R.string.ctx_active_swipe_badge else R.string.ctx_swipe_badge),
                                color = if (isBoundShortcut) primaryText else accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isBoundShortcut) accent.copy(alpha = 0.36f) else accent.copy(alpha = 0.14f))
                                    .clickable {
                                        HapticsEngine.stage1Snap(context)
                                        WaveStateRepository.update(context) { st ->
                                            st.copy(
                                                secondaryActions = st.secondaryActions + (
                                                    app.packageName to BoundSecondaryAction(
                                                        type = "shortcut",
                                                        label = scLabel,
                                                        targetPackage = app.packageName,
                                                        shortcutId = sc.id,
                                                    )
                                                ),
                                            )
                                        }
                                        onDismiss()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            // 4. RIGHT-SWIPE ACTION GROUP CARD (Pop-up Widget + Browser-ONLY Private Tab + Clear Binding)
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(primaryText.copy(alpha = 0.05f))
                    .padding(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.ctx_section_right_swipe),
                    color = MutedFrostText,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (hasBoundPopupWidget) accent.copy(alpha = 0.18f) else primaryText.copy(alpha = 0.03f))
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            val slotId = "popup_${app.packageName}"
                            val binding = PopupWidgetBinding(slotId = slotId, heightDp = 188, providerHint = "")
                            WaveStateRepository.update(context) { st ->
                                st.copy(popupWidgets = st.popupWidgets + (app.packageName to binding))
                            }
                            onDismiss()
                            onOpenPopupAfterBind(displayLabel, binding)
                        }
                        .padding(horizontal = 11.dp, vertical = 10.dp),
                ) {
                    WidgetMiniGlyph(size = 15.dp, color = accent)
                    Text(
                        text = stringResource(R.string.bind_popup_widget),
                        color = primaryText,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                    )
                    if (hasBoundPopupWidget) {
                        Text(
                            text = stringResource(R.string.ctx_active_swipe_badge),
                            color = accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    } else {
                        ChevronRightGlyph(size = 12.dp, color = MutedFrostText)
                    }
                }

                // STRICT BROWSER GATE: only offer "Приватная вкладка" on actual web browsers (never WhatsApp/messengers!)
                if (isBrowserApp) {
                    val isBoundPrivateTab = boundSecondary?.type == "private_tab"
                    val privateLabel = stringResource(R.string.browser_private_tab)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isBoundPrivateTab) accent.copy(alpha = 0.18f) else primaryText.copy(alpha = 0.03f))
                            .clickable {
                                HapticsEngine.stage1Snap(context)
                                WaveStateRepository.update(context) { st ->
                                    st.copy(
                                        secondaryActions = st.secondaryActions + (
                                            app.packageName to BoundSecondaryAction(
                                                type = "private_tab",
                                                label = privateLabel,
                                                targetPackage = app.packageName,
                                            )
                                        ),
                                    )
                                }
                                onDismiss()
                            }
                            .padding(horizontal = 11.dp, vertical = 10.dp),
                    ) {
                        ShieldPrivateGlyph(size = 15.dp, color = accent)
                        Text(
                            text = privateLabel,
                            color = primaryText,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = stringResource(if (isBoundPrivateTab) R.string.ctx_active_swipe_badge else R.string.ctx_swipe_badge),
                            color = accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                if (hasBoundPopupWidget || boundSecondary != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(accent.copy(alpha = 0.12f))
                            .clickable {
                                HapticsEngine.stage1Snap(context)
                                AppWidgets.clear(context, "popup_${app.packageName}")
                                WaveStateRepository.update(context) { st ->
                                    st.copy(
                                        popupWidgets = st.popupWidgets - app.packageName,
                                        secondaryActions = st.secondaryActions - app.packageName,
                                    )
                                }
                                onDismiss()
                            }
                            .padding(vertical = 8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.clear_right_swipe),
                            color = accent,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            // 5. MINDFUL ZEN TOGGLE CARD
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(primaryText.copy(alpha = 0.05f))
                    .clickable {
                        HapticsEngine.stage1Snap(context)
                        WaveStateRepository.update(context) { st ->
                            val next = if (isMindful) st.mindfulApps - app.packageName else st.mindfulApps + app.packageName
                            st.copy(mindfulApps = next)
                        }
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                ClockSnoozeGlyph(size = 18.dp, color = if (isMindful) accent else MutedFrostText)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.mindful_launch_toggle),
                        color = primaryText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(R.string.ctx_mindful_sub),
                        color = MutedFrostText,
                        fontSize = 11.5.sp,
                    )
                }
                Switch(
                    checked = isMindful,
                    onCheckedChange = { enabled ->
                        HapticsEngine.stage1Snap(context)
                        WaveStateRepository.update(context) { st ->
                            val next = if (enabled) st.mindfulApps + app.packageName else st.mindfulApps - app.packageName
                            st.copy(mindfulApps = next)
                        }
                    },
                )
            }

            // 6. COMPACT SPECULAR GLASS FOOTER ACTIONS: [Убрать ярлык] + [Скрыть из списка] + [Удалить приложение]
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (onRemoveShortcut != null) {
                    VolnaGlassButton(
                        text = removeShortcutLabel ?: stringResource(R.string.glass_remove_shortcut_from_desktop),
                        accent = accent,
                        tone = VolnaButtonTone.Tinted,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            HapticsEngine.stage1Snap(context)
                            onRemoveShortcut()
                            onDismiss()
                        },
                    )
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.spam_mode_label),
                        color = MutedFrostText,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    VolnaAppSpamModeSelector(
                        packageName = app.packageName,
                        waveState = waveState,
                        accent = accent,
                    )
                }
                if (!isFavorite) {
                    val isMutedBottom = app.packageName in waveState.mutedBottomNotificationPackages
                    VolnaGlassButton(
                        text = stringResource(
                            if (isMutedBottom) R.string.unhide_bottom_notif_menu else R.string.hide_bottom_notif_menu,
                        ),
                        accent = accent,
                        tone = if (isMutedBottom) VolnaButtonTone.Tinted else VolnaButtonTone.Neutral,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            WaveStateRepository.update(context) { st ->
                                val nextSet = if (isMutedBottom) {
                                    st.mutedBottomNotificationPackages - app.packageName
                                } else {
                                    st.mutedBottomNotificationPackages + app.packageName
                                }
                                st.copy(mutedBottomNotificationPackages = nextSet)
                            }
                            onDismiss()
                        },
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    VolnaGlassButton(
                        text = stringResource(R.string.hide_from_list),
                        accent = accent,
                        tone = VolnaButtonTone.Neutral,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            WaveStateRepository.update(context) { st ->
                                val baseFavs = resolveEffectiveWaveFavoritePackages(st, configFavorites, null)
                                st.copy(
                                    hiddenApps = st.hiddenApps + app.packageName,
                                    favorites = baseFavs - app.packageName,
                                    favoritesCustomized = true,
                                    recentApps = st.recentApps - app.packageName,
                                )
                            }
                            onDismiss()
                        },
                    )

                    if (allowUninstall && !app.isSystem) {
                        VolnaGlassButton(
                            text = stringResource(R.string.uninstall_app_action),
                            accent = accent,
                            tone = VolnaButtonTone.Destructive,
                            onClick = {
                                onDismiss()
                                uninstallApp(context, app)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContextQuickTile(
    label: String,
    active: Boolean,
    accent: Color,
    primaryText: Color,
    glyph: @Composable (Color) -> Unit,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val fg = if (active) accent else primaryText.copy(alpha = 0.86f)
    val isDark = studio.alot.volna.launcher.theme.LocalIsDarkTheme.current
    val neutralTint = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .volnaTintedGlassSurface(
                shape = RoundedCornerShape(16.dp),
                cornerRadiusDp = 16.dp,
                tint = if (active) accent else neutralTint,
                prominent = active,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 11.dp),
    ) {
        glyph(fg)
        Text(
            text = label,
            color = fg,
            fontSize = 12.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ContextStarGlyph(filled: Boolean, color: Color, size: androidx.compose.ui.unit.Dp = 17.dp) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = s * 0.10f
        val cx = s * 0.50f
        val cy = s * 0.52f
        val outer = s * 0.43f
        val inner = s * 0.19f
        val path = Path().apply {
            for (i in 0 until 10) {
                val r = if (i % 2 == 0) outer else inner
                val rad = Math.toRadians((i * 36.0) - 90.0)
                val x = cx + (r * kotlin.math.cos(rad)).toFloat()
                val y = cy + (r * kotlin.math.sin(rad)).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        if (filled) {
            drawPath(path, color)
        } else {
            drawPath(path, color, style = Stroke(sw, join = StrokeJoin.Round))
        }
    }
}

@Composable
private fun ContextFolderGlyph(color: Color, size: androidx.compose.ui.unit.Dp = 17.dp) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = s * 0.10f
        val path = Path().apply {
            moveTo(s * 0.12f, s * 0.24f)
            lineTo(s * 0.40f, s * 0.24f)
            lineTo(s * 0.50f, s * 0.34f)
            lineTo(s * 0.88f, s * 0.34f)
            lineTo(s * 0.88f, s * 0.80f)
            lineTo(s * 0.12f, s * 0.80f)
            close()
        }
        drawPath(path, color, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun PerAppIconPickerDialog(
    app: AppEntry,
    waveState: WaveLauncherState,
    onDismiss: () -> Unit,
    onPicked: () -> Unit,
) {
    val context = LocalContext.current
    val packs = remember { IconPack.installed(context) }
    var chosenPack by remember {
        val initialExternal = waveState.iconPackPackage.takeIf { pkg -> pkg.isNotBlank() && packs.any { it.second == pkg } }
        mutableStateOf(initialExternal ?: packs.firstOrNull()?.second.orEmpty())
    }
    var filter by remember { mutableStateOf("") }

    val drawables by produceState(emptyList<String>(), chosenPack) {
        value = withContext(Dispatchers.IO) {
            IconPackManager.loadPack(context, chosenPack)?.allDrawableNames.orEmpty()
        }
    }
    val filtered = remember(drawables, filter) {
        if (filter.isBlank()) drawables.take(120) else drawables.filter { it.contains(filter.trim(), true) }.take(120)
    }

    val accent = MaterialTheme.colorScheme.primary
    val primaryText = adaptivePrimaryTextColor()

    VolnaGlassDialog(
        onDismissRequest = onDismiss,
        accent = accent,
        maxWidth = 460.dp,
        maxHeight = 620.dp,
    ) {
        VolnaDialogHeader(
            title = stringResource(R.string.change_icon),
            accent = accent,
            onClose = onDismiss,
        )

        if (app.packageName in waveState.perAppIconOverrides) {
            VolnaGlassButton(
                text = stringResource(R.string.reset_icon),
                accent = accent,
                tone = VolnaButtonTone.Destructive,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    WaveStateRepository.update(context) {
                        it.copy(perAppIconOverrides = it.perAppIconOverrides - app.packageName)
                    }
                    IconCache.clear()
                    IconPackManager.clearCache(context)
                    onPicked()
                },
            )
        }

        val currentOverridePkg = waveState.perAppIconOverrides[app.packageName]?.packPackage
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            VolnaGlassChip(
                text = "✦ " + stringResource(R.string.icon_pack_volna_glass),
                selected = currentOverridePkg == VOLNA_GLASS_ICON_PACK_ID,
                accent = accent,
                onClick = {
                    HapticsEngine.stage1Snap(context)
                    WaveStateRepository.update(context) {
                        it.copy(
                            perAppIconOverrides = it.perAppIconOverrides +
                                (app.packageName to IconOverrideSpec(VOLNA_GLASS_ICON_PACK_ID, "auto")),
                        )
                    }
                    IconCache.clear()
                    IconPackManager.clearCache(context)
                    onPicked()
                },
            )
            VolnaGlassChip(
                text = stringResource(R.string.icon_pack_system),
                selected = currentOverridePkg == VOLNA_SYSTEM_ICON_OVERRIDE_ID,
                accent = accent,
                onClick = {
                    HapticsEngine.stage1Snap(context)
                    WaveStateRepository.update(context) {
                        it.copy(
                            perAppIconOverrides = it.perAppIconOverrides +
                                (app.packageName to IconOverrideSpec(VOLNA_SYSTEM_ICON_OVERRIDE_ID, "raw")),
                        )
                    }
                    IconCache.clear()
                    IconPackManager.clearCache(context)
                    onPicked()
                },
            )
        }

        if (packs.isEmpty()) {
            Text(stringResource(R.string.icon_pack_volna_glass_hint), color = MutedFrostText, fontSize = 12.5.sp)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                packs.forEach { (label, pkg) ->
                    VolnaGlassChip(text = label, selected = chosenPack == pkg, onClick = { chosenPack = pkg })
                }
            }
            VolnaGlassTextField(
                value = filter,
                onValueChange = { filter = it },
                placeholder = stringResource(R.string.search),
                accent = accent,
                isSearch = true,
                modifier = Modifier.fillMaxWidth(),
            )
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                items(filtered, key = { it }) { drawableName ->
                    val preview by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, chosenPack, drawableName) {
                        value = withContext(Dispatchers.IO) {
                            IconPackManager.loadPack(context, chosenPack)
                                ?.loadDrawableByName(drawableName)
                                ?.toBitmap(96, 96)
                                ?.asImageBitmap()
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .volnaTintedGlassSurface(
                                shape = RoundedCornerShape(14.dp),
                                cornerRadiusDp = 14.dp,
                                tint = accent,
                                prominent = false,
                            )
                            .clickable {
                                HapticsEngine.stage1Snap(context)
                                WaveStateRepository.update(context) { st ->
                                    st.copy(
                                        perAppIconOverrides = st.perAppIconOverrides + (
                                            app.packageName to IconOverrideSpec(chosenPack, drawableName)
                                        ),
                                    )
                                }
                                IconCache.clear()
                                IconPackManager.clearCache(context)
                                onPicked()
                            }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                    ) {
                        Box(Modifier.size(38.dp)) {
                            preview?.let { Image(it, contentDescription = drawableName, modifier = Modifier.size(38.dp)) }
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = drawableName,
                            color = primaryText,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Unified 6-Category Flagship Settings Hub shared across ALL THREE launcher modes (`Волна Pro`, `Стекло`, `Компактный`):
 * 0 -> Вид и шрифт (Mode, Font, Text Scale, Icon Size, Labels, Columns, Colors, Accent, Icon Pack, OLED Dimmer, Language)
 * 1 -> Экран и виджеты (Home Widgets Deck + 1-tap Add Widget, Favorites Picker, One-Hand Ergonomics)
 * 2 -> Голос и поиск (GigaAM-v3/v4 Voice Dictation, GitHub Presets, Public URL, Speak App Names, Search History)
 * 3 -> Жесты и отклик (Hardware Haptic Intensity, Swipe Down, Swipe Up, Double Tap)
 * 4 -> Фокус и скрытые (Focus Profiles, 1.5s Mindful Zen Apps, Hidden Apps)
 * 5 -> Доступы и бэкап (Mic, Notifications & Media, Contacts, Accessibility, Default Home, Wallpaper, Backup & Reset)
 */
@OptIn(ExperimentalComposeUiApi::class, ExperimentalLayoutApi::class)
@Composable
fun WaveSettingsSheet(
    baseConfig: LauncherConfig,
    controls: PhoneControls,
    allApps: List<AppEntry>,
    waveState: WaveLauncherState,
    accent: Color,
    initialCategory: Int = 0,
    liveBatteryPercent: Int = 85,
    liveIsCharging: Boolean = false,
    onAddWidgetToHome: () -> Unit,
    onReplayOnboarding: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val posture = LocalVolnaPosture.current
    val isDualPane = posture.isDualPaneSettings
    val primaryText = adaptivePrimaryTextColor()
    val installedPacks = remember { IconPack.installed(context) }

    // Keep baseConfig editable live (preserving raw accentSetting such as "wallpaper")
    val initialEditable = remember(baseConfig, controls.accentSetting) {
        baseConfig.copy(theme = baseConfig.theme.copy(accent = controls.accentSetting))
    }
    var draft by remember(initialEditable) { mutableStateOf(initialEditable) }
    var pickedConfigProfile by remember(controls.pickedProfile) { mutableStateOf(controls.pickedProfile) }
    var selectedCategory by remember { mutableIntStateOf(initialCategory.coerceIn(0, 7)) }
    var pickingFavorites by remember { mutableStateOf(false) }
    var pickingMindfulApps by remember { mutableStateOf(false) }
    var pickingHiddenApps by remember { mutableStateOf(false) }
    var pickingSearchAiApps by remember { mutableStateOf(false) }
    var pickingPhoneApps by remember { mutableStateOf(false) }
    var pickingMapApps by remember { mutableStateOf(false) }
    var pickingProfileTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    fun applyDraftLive(nextDraft: LauncherConfig, nextProfile: String = pickedConfigProfile) {
        draft = nextDraft
        pickedConfigProfile = nextProfile
        val diff = PhoneSettings.changes(initialEditable, nextDraft)
        controls.onSaveSettings(diff, nextProfile)
    }

    var contactsGranted by remember { mutableStateOf(ContactResolver.hasContactsPermission(context)) }
    var micGranted by remember { mutableStateOf(GigaTranscribeManager.hasMicPermission(context)) }
    val gigaModelState by GigaTranscribeManager.modelState.collectAsState()
    var gigaUrlDraft by remember(waveState.gigaModelUrl) { mutableStateOf(waveState.gigaModelUrl) }

    LaunchedEffect(Unit) {
        GigaTranscribeManager.refreshModelState(context)
    }

    val notifConnected by LauncherNotificationHub.connected.collectAsState()
    val notifAllowed = remember(notifConnected) {
        notifConnected || LauncherNotificationHub.isListenerAllowed(context)
    }
    var localRestrictedGuide by remember { mutableStateOf<RestrictedAccessTarget?>(null) }

    val requestContacts = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        contactsGranted = granted
    }
    val requestMic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        micGranted = granted
    }
    val importGigaZip = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        GigaTranscribeManager.importArchiveFromUri(context, uri) { ok ->
            if (ok) HapticsEngine.stage1Snap(context)
        }
    }

    val exportDiagnosticsTxt = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        val ok = studio.alot.volna.launcher.core.VolnaDiagnosticsExporter.writeReportToUri(context, uri)
        Toast.makeText(
            context,
            if (ok) R.string.diag_saved_toast else R.string.diag_failed_toast,
            Toast.LENGTH_SHORT,
        ).show()
    }

    val exportBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use {
                it.write(LauncherBackupManager.exportFromContext(context).toByteArray())
            }
        }.onSuccess {
            Toast.makeText(context, R.string.backed_up, Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(context, R.string.backup_failed, Toast.LENGTH_SHORT).show()
        }
    }

    val importBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        val raw = runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() } }.getOrNull()
        val err = if (raw == null) {
            R.string.restore_unreadable
        } else {
            LauncherBackupManager.importToContext(context, raw, R.string.backup_not_backup)
        }
        if (err == null) {
            HapticsEngine.stage1Snap(context)
            Toast.makeText(context, R.string.done, Toast.LENGTH_SHORT).show()
            controls.onRestored()
        } else {
            Toast.makeText(context, err, Toast.LENGTH_LONG).show()
        }
    }

    localRestrictedGuide?.let { target ->
        WaveRestrictedSettingsDialog(
            target = target,
            accent = accent,
            onDismiss = { localRestrictedGuide = null },
        )
    }

    val categories = listOf(
        stringResource(R.string.cat_appearance),
        stringResource(R.string.cat_home_widgets),
        stringResource(R.string.cat_voice_search),
        stringResource(R.string.cat_gestures),
        stringResource(R.string.cat_focus_hidden),
        stringResource(R.string.cat_access_backup),
        stringResource(R.string.cat_plugins),
        stringResource(R.string.cat_about),
    )

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxSize().semantics { testTagsAsResourceId = true },
            color = ObsidianSurface,
        ) {
            if (pickingFavorites) {
                val currentFavs = resolveEffectiveWaveFavoritePackages(waveState, draft.home.favorites, null)
                UnifiedFavoritesPicker(
                    apps = allApps,
                    customNames = waveState.customNames,
                    initial = currentFavs,
                    primaryText = primaryText,
                    accent = accent,
                    showOrderNumbers = true,
                    onDone = { chosen ->
                        HapticsEngine.stage1Snap(context)
                        WaveStateRepository.update(context) { it.copy(favorites = chosen, favoritesCustomized = true) }
                        applyDraftLive(draft.copy(home = draft.home.copy(favorites = chosen)))
                        pickingFavorites = false
                    },
                )
            } else if (pickingMindfulApps) {
                UnifiedFavoritesPicker(
                    apps = allApps,
                    customNames = waveState.customNames,
                    initial = waveState.mindfulApps.toList(),
                    title = stringResource(R.string.mindful_apps_title),
                    primaryText = primaryText,
                    accent = accent,
                    showOrderNumbers = false,
                    onDone = { chosen ->
                        HapticsEngine.stage1Snap(context)
                        WaveStateRepository.update(context) { it.copy(mindfulApps = chosen.toSet()) }
                        pickingMindfulApps = false
                    },
                )
            } else if (pickingHiddenApps) {
                UnifiedFavoritesPicker(
                    apps = allApps,
                    customNames = waveState.customNames,
                    initial = waveState.hiddenApps.toList(),
                    title = stringResource(R.string.hidden_apps_title),
                    primaryText = primaryText,
                    accent = accent,
                    showOrderNumbers = false,
                    onDone = { chosen ->
                        HapticsEngine.stage1Snap(context)
                        WaveStateRepository.update(context) { it.copy(hiddenApps = chosen.toSet()) }
                        pickingHiddenApps = false
                    },
                )
            } else if (pickingSearchAiApps) {
                val sortedAiApps = remember(allApps) {
                    allApps.sortedWith(
                        compareByDescending<AppEntry> { ExternalRouters.isKnownPopularAiPackage(it.packageName) }
                            .thenBy { it.label.lowercase() },
                    )
                }
                val initialSelected = remember(waveState.searchAiPackages, waveState.searchAiCustomized) {
                    if (waveState.searchAiCustomized) {
                        waveState.searchAiPackages
                    } else {
                        ExternalRouters.detectActiveAiTargets(
                            context = context,
                            selectedPackages = emptyList(),
                            customized = false,
                            customNames = waveState.customNames,
                        ).mapNotNull { it.packageName }
                    }
                }
                UnifiedFavoritesPicker(
                    apps = sortedAiApps,
                    customNames = waveState.customNames,
                    initial = initialSelected,
                    title = stringResource(R.string.ai_search_section_title),
                    primaryText = primaryText,
                    accent = accent,
                    showOrderNumbers = true,
                    onDone = { chosen ->
                        HapticsEngine.stage1Snap(context)
                        WaveStateRepository.update(context) {
                            it.copy(
                                searchAiPackages = chosen.distinct(),
                                searchAiCustomized = true,
                            )
                        }
                        pickingSearchAiApps = false
                    },
                )
            } else if (pickingPhoneApps) {
                val sortedPhoneApps = remember(allApps) {
                    allApps.sortedWith(
                        compareByDescending<AppEntry> { ExternalRouters.isKnownPhoneMessengerPackage(it.packageName) }
                            .thenBy { it.label.lowercase() },
                    )
                }
                val initialPhonePkgs = remember(waveState.phoneMessengerPackages, waveState.phoneAppsCustomized) {
                    if (waveState.phoneAppsCustomized) {
                        waveState.phoneMessengerPackages
                    } else {
                        ExternalRouters.detectActivePhoneMessengers(
                            context = context,
                            selectedPackages = emptyList(),
                            customized = false,
                            customNames = waveState.customNames,
                        ).mapNotNull { it.packageName }
                    }
                }
                UnifiedFavoritesPicker(
                    apps = sortedPhoneApps,
                    customNames = waveState.customNames,
                    initial = initialPhonePkgs,
                    title = stringResource(R.string.phone_apps_section_title),
                    primaryText = primaryText,
                    accent = accent,
                    showOrderNumbers = true,
                    onDone = { chosen ->
                        HapticsEngine.stage1Snap(context)
                        WaveStateRepository.update(context) {
                            it.copy(
                                phoneMessengerPackages = chosen.distinct(),
                                phoneAppsCustomized = true,
                            )
                        }
                        pickingPhoneApps = false
                    },
                )
            } else if (pickingMapApps) {
                val knownMapPkgSet = remember {
                    ExternalRouters.KNOWN_MAP_FAMILIES.flatMap { it.packages }.toSet()
                }
                val sortedMapApps = remember(allApps) {
                    allApps.sortedWith(
                        compareByDescending<AppEntry> { it.packageName in knownMapPkgSet }
                            .thenBy { it.label.lowercase() },
                    )
                }
                val initialMapPkgs = remember(waveState.selectedMapPackages, waveState.mapAppsCustomized) {
                    if (waveState.mapAppsCustomized) {
                        waveState.selectedMapPackages
                    } else {
                        ExternalRouters.detectAvailableMapTargets(context).mapNotNull { it.packageName }
                    }
                }
                UnifiedFavoritesPicker(
                    apps = sortedMapApps,
                    customNames = waveState.customNames,
                    initial = initialMapPkgs,
                    title = stringResource(R.string.map_apps_section_title),
                    primaryText = primaryText,
                    accent = accent,
                    showOrderNumbers = true,
                    onDone = { chosen ->
                        HapticsEngine.stage1Snap(context)
                        WaveStateRepository.update(context) {
                            it.copy(
                                selectedMapPackages = chosen.distinct(),
                                mapAppsCustomized = true,
                            )
                        }
                        pickingMapApps = false
                    },
                )
            } else if (pickingProfileTarget != null) {
                val (profId, fieldKind) = pickingProfileTarget!!
                val targetProf = waveState.profiles.firstOrNull { it.id == profId }
                val initialList = when (fieldKind) {
                    "favorites" -> targetProf?.favoritesOverride.orEmpty()
                    "hidden" -> targetProf?.hiddenPackages.orEmpty()
                    else -> targetProf?.mindfulPackages.orEmpty()
                }
                val pickerTitle = "${targetProf?.name.orEmpty()} · " + when (fieldKind) {
                    "favorites" -> stringResource(R.string.favorite_apps)
                    "hidden" -> stringResource(R.string.hidden_apps_title)
                    else -> stringResource(R.string.mindful_apps_title)
                }
                UnifiedFavoritesPicker(
                    apps = allApps,
                    customNames = waveState.customNames,
                    initial = initialList,
                    title = pickerTitle,
                    primaryText = primaryText,
                    accent = accent,
                    showOrderNumbers = fieldKind == "favorites",
                    onDone = { chosen ->
                        HapticsEngine.stage1Snap(context)
                        WaveStateRepository.update(context) { st ->
                            val updatedProfiles = st.profiles.map { prof ->
                                if (prof.id != profId) prof else when (fieldKind) {
                                    "favorites" -> prof.copy(favoritesOverride = chosen.distinct())
                                    "hidden" -> prof.copy(hiddenPackages = chosen.distinct())
                                    else -> prof.copy(mindfulPackages = chosen.distinct())
                                }
                            }
                            st.copy(profiles = updatedProfiles)
                        }
                        pickingProfileTarget = null
                    },
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .testTag("customize"),
                ) {
                    // Header Bar
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .testTag("wave-settings"),
                    ) {
                        Text(
                            text = stringResource(R.string.customize),
                            color = primaryText,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                        VolnaGlassPillButton(
                            text = stringResource(R.string.done),
                            accent = accent,
                            prominent = true,
                            onClick = onDismiss,
                            modifier = Modifier.testTag("customize-save"),
                        )
                    }

                    if (!isDualPane) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                        ) {
                            categories.forEachIndexed { index, title ->
                                val isSelected = selectedCategory == index
                                Box(
                                    modifier = Modifier
                                        .volnaTintedGlassSurface(
                                            shape = RoundedCornerShape(18.dp),
                                            cornerRadiusDp = 18.dp,
                                            tint = if (isSelected) accent else Color(0xFF94A3B8),
                                            prominent = isSelected,
                                        )
                                        .clickable {
                                            HapticsEngine.stage1Snap(context)
                                            selectedCategory = index
                                        }
                                        .padding(horizontal = 13.dp, vertical = 8.dp)
                                        .testTag("settings-cat-$index"),
                                ) {
                                    Text(
                                        text = title,
                                        color = if (isSelected) accent else primaryText.copy(alpha = 0.80f),
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.09f), modifier = Modifier.padding(top = 4.dp))

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) {
                        if (isDualPane) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .width(236.dp)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState())
                                    .padding(14.dp),
                            ) {
                                categories.forEachIndexed { index, title ->
                                    val isSelected = selectedCategory == index
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .volnaTintedGlassSurface(
                                                shape = RoundedCornerShape(14.dp),
                                                cornerRadiusDp = 14.dp,
                                                tint = if (isSelected) accent else Color(0xFF94A3B8),
                                                prominent = isSelected,
                                            )
                                            .clickable {
                                                HapticsEngine.stage1Snap(context)
                                                selectedCategory = index
                                            }
                                            .padding(horizontal = 14.dp, vertical = 11.dp)
                                            .testTag("settings-cat-$index"),
                                    ) {
                                        Text(
                                            text = title,
                                            color = if (isSelected) accent else primaryText.copy(alpha = 0.85f),
                                            fontSize = 13.5.sp,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        )
                                    }
                                }
                            }
                        }

                        Box(
                            contentAlignment = Alignment.TopCenter,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .widthIn(max = if (isDualPane) 760.dp else 2400.dp)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(18.dp),
                            ) {
                        when (selectedCategory) {
                            // =========================================================================
                            // CATEGORY 0: ВИД И ШРИФТ (Mode, Font, Sizes, Colors, Icon Pack, Language)
                            // =========================================================================
                            0 -> {
                                SettingsGroupCard(accent = accent) {
                                    VolnaLauncherStyleShowcase(
                                        selectedStyle = draft.home.style,
                                        accent = accent,
                                        primaryText = primaryText,
                                        onSelectStyle = { styleId ->
                                            applyDraftLive(draft.copy(home = draft.home.copy(style = styleId)))
                                        },
                                    )
                                }

                                SettingsGroupCard(accent = accent) {
                                    SectionHeader(stringResource(R.string.font), primaryText)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(
                                            Triple("default", stringResource(R.string.font_default), FontFamily.Default),
                                            Triple("sans", stringResource(R.string.font_sans), FontFamily.SansSerif),
                                            Triple("serif", stringResource(R.string.font_serif), FontFamily.Serif),
                                            Triple("mono", stringResource(R.string.font_mono), FontFamily.Monospace),
                                        ).forEach { (fontId, label, previewFamily) ->
                                            VolnaGlassChip(text = label, selected = draft.theme.font == fontId, accent = accent, fontFamily = previewFamily, onClick = {
                                                    HapticsEngine.stage1Snap(context)
                                                    applyDraftLive(draft.copy(theme = draft.theme.copy(font = fontId)))
                                                })
                                        }
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = stringResource(R.string.text_size, "%.1f".format(draft.theme.textScale)),
                                            color = MutedFrostText,
                                            fontSize = 13.sp,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (draft.theme.textScale != 1.0f) {
                                            Text(
                                                text = stringResource(R.string.reset_text_scale_btn),
                                                color = accent,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable {
                                                        HapticsEngine.stage1Snap(context)
                                                        applyDraftLive(draft.copy(theme = draft.theme.copy(textScale = 1.0f)))
                                                    }
                                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                            )
                                        }
                                    }
                                    Slider(
                                        value = draft.theme.textScale,
                                        onValueChange = { v ->
                                            val snapped = (v * 10f).roundToInt() / 10f
                                            if (snapped != draft.theme.textScale) {
                                                applyDraftLive(draft.copy(theme = draft.theme.copy(textScale = snapped)))
                                            }
                                        },
                                        valueRange = 0.8f..2.0f,
                                        steps = 11,
                                    )

                                    Text(
                                        text = stringResource(R.string.icon_size, draft.home.iconSize),
                                        color = MutedFrostText,
                                        fontSize = 13.sp,
                                    )
                                    Slider(
                                        value = draft.home.iconSize.toFloat(),
                                        onValueChange = { v ->
                                            val snapped = ((v / 4f).roundToInt() * 4).coerceIn(36, 112)
                                            if (snapped != draft.home.iconSize) {
                                                applyDraftLive(
                                                    draft.copy(
                                                        home = draft.home.copy(iconSize = snapped),
                                                        drawer = draft.drawer.copy(iconSize = snapped),
                                                    ),
                                                )
                                            }
                                        },
                                        valueRange = 36f..112f,
                                    )

                                    SettingToggleRow(
                                        label = stringResource(R.string.show_labels),
                                        checked = draft.home.showLabels,
                                        primaryText = primaryText,
                                    ) { enabled ->
                                        HapticsEngine.stage1Snap(context)
                                        applyDraftLive(
                                            draft.copy(
                                                home = draft.home.copy(showLabels = enabled),
                                                drawer = draft.drawer.copy(showLabels = enabled),
                                            ),
                                        )
                                    }

                                    if (draft.home.style != "wave") {
                                        Text(stringResource(R.string.columns), color = MutedFrostText, fontSize = 13.sp)
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            (3..6).forEach { col ->
                                                VolnaGlassChip(
                                                    text = col.toString(),
                                                    selected = draft.home.columns == col,
                                                    accent = accent,
                                                    onClick = {
                                                        applyDraftLive(
                                                            draft.copy(
                                                                home = draft.home.copy(columns = col),
                                                                drawer = draft.drawer.copy(columns = col),
                                                            ),
                                                        )
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }

                                SettingsGroupCard(accent = accent) {
                                    SectionHeader(stringResource(R.string.bg_atmosphere_title), primaryText)

                                    val currentIsDark = LocalIsDarkTheme.current
                                    val previewTime = remember { LocalTime.now() }
                                    val isDynamicBg = draft.theme.background == "aurora"
                                    val isWallpaperBg = draft.theme.background == "wallpaper"
                                    val isFixedBg = !isDynamicBg && !isWallpaperBg

                                    val periodLabel = when (GeminiLivingHorizon.dayPeriodForHour(previewTime.hour)) {
                                        DayPeriod.MORNING -> stringResource(R.string.bg_period_morning)
                                        DayPeriod.AFTERNOON -> stringResource(R.string.bg_period_afternoon)
                                        DayPeriod.EVENING -> stringResource(R.string.bg_period_evening)
                                        DayPeriod.NIGHT -> stringResource(R.string.bg_period_night)
                                    }
                                    val matchedPreset = DESIGNER_FIXED_PRESETS.firstOrNull {
                                        it.hex.equals(draft.theme.background, ignoreCase = true)
                                    }
                                    val fixedTitleText = if (matchedPreset != null) {
                                        stringResource(matchedPreset.labelRes) + " · " + matchedPreset.hex.uppercase()
                                    } else {
                                        stringResource(R.string.bg_preset_custom) + " · " + draft.theme.background.uppercase()
                                    }

                                    // 1. Live Interactive Designer Preview Banner
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(84.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .border(1.dp, accent.copy(alpha = 0.38f), RoundedCornerShape(16.dp))
                                            .testTag("atmosphere-live-preview"),
                                    ) {
                                        GeminiAtmospherePreviewCanvas(
                                            backgroundSetting = draft.theme.background,
                                            time = previewTime,
                                            isDark = currentIsDark,
                                            batteryPercent = liveBatteryPercent,
                                            isCharging = liveIsCharging,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                        val previewDarkOverlay = when {
                                            isFixedBg && draft.theme.background.startsWith("#") && draft.theme.background.length == 7 ->
                                                parseSwatchHex(draft.theme.background).luminance() < 0.5f
                                            else -> currentIsDark
                                        }
                                        val badgeBg = if (previewDarkOverlay) {
                                            Color(0xFF070B14).copy(alpha = 0.64f)
                                        } else {
                                            Color.White.copy(alpha = 0.76f)
                                        }
                                        val badgeFg = if (previewDarkOverlay) Color(0xFFF5F7FA) else Color(0xFF0F172A)

                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(10.dp)
                                                .clip(RoundedCornerShape(11.dp))
                                                .background(badgeBg)
                                                .border(0.75.dp, badgeFg.copy(alpha = 0.14f), RoundedCornerShape(11.dp))
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                        ) {
                                            Text(
                                                text = when {
                                                    isDynamicBg -> "✦ " + stringResource(R.string.bg_mode_dynamic_chip)
                                                    isWallpaperBg -> stringResource(R.string.bg_mode_wallpaper_chip)
                                                    else -> "● " + fixedTitleText
                                                },
                                                color = badgeFg,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (!isWallpaperBg) {
                                                val timeStr = "%02d:%02d".format(previewTime.hour, previewTime.minute)
                                                val subStr = if (isDynamicBg) {
                                                    stringResource(
                                                        if (liveIsCharging) R.string.bg_preview_dynamic_charging_fmt else R.string.bg_preview_dynamic_fmt,
                                                        periodLabel,
                                                        timeStr,
                                                        liveBatteryPercent,
                                                    )
                                                } else {
                                                    stringResource(R.string.bg_preview_fixed_sub)
                                                }
                                                Text(
                                                    text = subStr,
                                                    color = badgeFg.copy(alpha = 0.78f),
                                                    fontSize = 11.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }

                                    // 2. Clean 3-Way Designer Background Mode Selector (Zero Truncation)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        VolnaGlassChip(
                                            text = stringResource(R.string.bg_mode_dynamic_chip),
                                            selected = isDynamicBg,
                                            accent = accent,
                                            modifier = Modifier.testTag("bg-mode-dynamic"),
                                            onClick = {
                                                HapticsEngine.stage1Snap(context)
                                                applyDraftLive(draft.copy(theme = draft.theme.copy(background = "aurora")))
                                            },
                                        )
                                        VolnaGlassChip(
                                            text = stringResource(R.string.bg_mode_fixed_chip),
                                            selected = isFixedBg,
                                            accent = accent,
                                            modifier = Modifier.testTag("bg-mode-fixed"),
                                            onClick = {
                                                HapticsEngine.stage1Snap(context)
                                                val rememberedHex = waveState.lastFixedBackgroundHex
                                                    .takeIf { it.startsWith("#") && it.length == 7 }
                                                    ?: if (currentIsDark) "#0B132B" else "#EEF3FA"
                                                val nextHex = if (isFixedBg && draft.theme.background.startsWith("#")) {
                                                    draft.theme.background
                                                } else {
                                                    rememberedHex
                                                }
                                                applyDraftLive(draft.copy(theme = draft.theme.copy(background = nextHex)))
                                            },
                                        )
                                        VolnaGlassChip(
                                            text = stringResource(R.string.bg_mode_wallpaper_chip),
                                            selected = isWallpaperBg,
                                            accent = accent,
                                            modifier = Modifier.testTag("bg-mode-wallpaper"),
                                            onClick = {
                                                HapticsEngine.stage1Snap(context)
                                                applyDraftLive(draft.copy(theme = draft.theme.copy(background = "wallpaper")))
                                            },
                                        )
                                    }

                                    Text(
                                        text = stringResource(
                                            when {
                                                isDynamicBg -> R.string.bg_mode_dynamic_desc
                                                isWallpaperBg -> R.string.bg_mode_wallpaper_desc
                                                else -> R.string.bg_mode_fixed_desc
                                            },
                                        ),
                                        color = MutedFrostText,
                                        fontSize = 12.sp,
                                        lineHeight = 16.5.sp,
                                    )

                                    // 3A. Dynamic / System Wallpaper -> Day/Night Theme Selector
                                    if (!isFixedBg) {
                                        Text(stringResource(R.string.mode), color = MutedFrostText, fontSize = 13.sp)
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            val themeChoices = if (isDynamicBg) {
                                                listOf(
                                                    "auto" to stringResource(R.string.bg_theme_auto_night),
                                                    "dark" to stringResource(R.string.bg_theme_always_dark),
                                                    "light" to stringResource(R.string.bg_theme_always_light),
                                                )
                                            } else {
                                                listOf(
                                                    "auto" to stringResource(R.string.mode_auto),
                                                    "dark" to stringResource(R.string.mode_dark),
                                                    "light" to stringResource(R.string.mode_light),
                                                )
                                            }
                                            themeChoices.forEach { (m, label) ->
                                                VolnaGlassChip(
                                                    text = label,
                                                    selected = draft.theme.mode == m,
                                                    accent = accent,
                                                    onClick = {
                                                        HapticsEngine.stage1Snap(context)
                                                        applyDraftLive(draft.copy(theme = draft.theme.copy(mode = m)))
                                                    },
                                                )
                                            }
                                        }
                                    } else {
                                        // 3B. Fixed Designer Color Studio Gallery (7 Deep Dark + 7 Soft Light + Custom JSON color)
                                        val darkPresets = remember { DESIGNER_FIXED_PRESETS.filter { it.isDark } }
                                        val lightPresets = remember { DESIGNER_FIXED_PRESETS.filter { !it.isDark } }

                                        Text(
                                            text = stringResource(R.string.bg_palette_dark_group),
                                            color = MutedFrostText,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Medium,
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            darkPresets.forEach { preset ->
                                                DesignerColorPresetPill(
                                                    hex = preset.hex,
                                                    label = stringResource(preset.labelRes),
                                                    selected = draft.theme.background.equals(preset.hex, ignoreCase = true),
                                                    accent = accent,
                                                    primaryText = primaryText,
                                                    onClick = {
                                                        HapticsEngine.stage1Snap(context)
                                                        WaveStateRepository.update(context) { st ->
                                                            st.copy(lastFixedBackgroundHex = preset.hex)
                                                        }
                                                        applyDraftLive(draft.copy(theme = draft.theme.copy(background = preset.hex)))
                                                    },
                                                )
                                            }
                                        }

                                        Text(
                                            text = stringResource(R.string.bg_palette_light_group),
                                            color = MutedFrostText,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Medium,
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            lightPresets.forEach { preset ->
                                                DesignerColorPresetPill(
                                                    hex = preset.hex,
                                                    label = stringResource(preset.labelRes),
                                                    selected = draft.theme.background.equals(preset.hex, ignoreCase = true),
                                                    accent = accent,
                                                    primaryText = primaryText,
                                                    onClick = {
                                                        HapticsEngine.stage1Snap(context)
                                                        WaveStateRepository.update(context) { st ->
                                                            st.copy(lastFixedBackgroundHex = preset.hex)
                                                        }
                                                        applyDraftLive(draft.copy(theme = draft.theme.copy(background = preset.hex)))
                                                    },
                                                )
                                            }
                                            if (matchedPreset == null && draft.theme.background.startsWith("#") && draft.theme.background.length == 7) {
                                                DesignerColorPresetPill(
                                                    hex = draft.theme.background,
                                                    label = stringResource(R.string.bg_preset_custom) + " " + draft.theme.background.uppercase(),
                                                    selected = true,
                                                    accent = accent,
                                                    primaryText = primaryText,
                                                    onClick = {},
                                                )
                                            }
                                        }
                                    }

                                    // 4. Sync Active Atmosphere (Dynamic or Fixed Color) to Lock Screen & Multitasking
                                    if (!isWallpaperBg) {
                                        val wallpaperLifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
                                        var isAuroraSystemLive by remember(draft.theme.background) {
                                            mutableStateOf(
                                                studio.alot.volna.launcher.wallpaper.VolnaAuroraLiveWallpaperService.isActiveSystemWallpaper(context),
                                            )
                                        }
                                        DisposableEffect(wallpaperLifecycleOwner) {
                                            val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                                                if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                                                    val activeNow = studio.alot.volna.launcher.wallpaper.VolnaAuroraLiveWallpaperService
                                                        .isActiveSystemWallpaper(context)
                                                    isAuroraSystemLive = activeNow
                                                    if (activeNow) {
                                                        studio.alot.volna.launcher.wallpaper.VolnaAuroraLiveWallpaperService
                                                            .writeDevicePreferredFlag(context, true)
                                                        WaveStateRepository.update(context) {
                                                            it.copy(volnaSystemWallpaperPreferred = true)
                                                        }
                                                    }
                                                }
                                            }
                                            wallpaperLifecycleOwner.lifecycle.addObserver(observer)
                                            onDispose { wallpaperLifecycleOwner.lifecycle.removeObserver(observer) }
                                        }
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(accent.copy(alpha = 0.13f))
                                                .border(1.dp, accent.copy(alpha = 0.34f), RoundedCornerShape(14.dp))
                                                .clickable {
                                                    studio.alot.volna.launcher.wallpaper.VolnaAuroraLiveWallpaperService
                                                        .launchApplySystemWallpaper(context)
                                                }
                                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                                .testTag("apply-aurora-system-wallpaper-btn"),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                SparkleAiGlyph(size = 14.dp, color = accent)
                                                Text(
                                                    text = stringResource(R.string.apply_aurora_lockscreen_btn),
                                                    color = primaryText,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                if (isAuroraSystemLive) {
                                                    Text(
                                                        text = stringResource(R.string.status_connected),
                                                        color = accent,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                    )
                                                }
                                            }
                                            Text(
                                                text = stringResource(R.string.apply_aurora_lockscreen_hint),
                                                color = MutedFrostText,
                                                fontSize = 11.5.sp,
                                            )
                                        }
                                    }

                                    // 5. Interface Accent (Clear "Под цвет фона" chip + curated color swatches)
                                    Text(stringResource(R.string.accent), color = MutedFrostText, fontSize = 13.sp)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        VolnaGlassChip(
                                            text = stringResource(R.string.bg_accent_auto_chip),
                                            selected = draft.theme.accent == "wallpaper",
                                            accent = accent,
                                            onClick = {
                                                HapticsEngine.stage1Snap(context)
                                                applyDraftLive(draft.copy(theme = draft.theme.copy(accent = "wallpaper")))
                                            },
                                        )
                                    }
                                    ColorSwatchRow(
                                        colors = (THEME_ACCENTS + draft.theme.accent)
                                            .distinct()
                                            .filter { it != "wallpaper" },
                                        selected = draft.theme.accent,
                                        accent = accent,
                                        primaryText = primaryText,
                                    ) { ac ->
                                        HapticsEngine.stage1Snap(context)
                                        applyDraftLive(draft.copy(theme = draft.theme.copy(accent = ac)))
                                    }

                                    SettingToggleRow(
                                        label = stringResource(R.string.night_oled_dimmer),
                                        checked = waveState.ergonomics.nightChargingDimmer,
                                        primaryText = primaryText,
                                    ) { enabled ->
                                        HapticsEngine.stage1Snap(context)
                                        WaveStateRepository.update(context) {
                                            it.copy(ergonomics = it.ergonomics.copy(nightChargingDimmer = enabled))
                                        }
                                    }
                                }

                                SettingsGroupCard(accent = accent) {
                                    SectionHeader(stringResource(R.string.icon_pack_title), primaryText)
                                    val activePack = waveState.iconPackPackage.ifBlank { draft.theme.iconPack }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        VolnaGlassChip(
                                            text = stringResource(R.string.icon_pack_system),
                                            selected = activePack.isEmpty(),
                                            accent = accent,
                                            onClick = {
                                                HapticsEngine.stage1Snap(context)
                                                WaveStateRepository.update(context) { it.copy(iconPackPackage = "") }
                                                IconCache.clear()
                                                applyDraftLive(draft.copy(theme = draft.theme.copy(iconPack = "")))
                                            },
                                        )
                                        VolnaGlassChip(
                                            text = "✦ " + stringResource(R.string.icon_pack_volna_glass),
                                            selected = activePack == VOLNA_GLASS_ICON_PACK_ID,
                                            accent = accent,
                                            onClick = {
                                                HapticsEngine.stage1Snap(context)
                                                WaveStateRepository.update(context) { it.copy(iconPackPackage = VOLNA_GLASS_ICON_PACK_ID) }
                                                IconCache.clear()
                                                applyDraftLive(draft.copy(theme = draft.theme.copy(iconPack = VOLNA_GLASS_ICON_PACK_ID)))
                                            },
                                        )
                                        installedPacks.forEach { (label, pkg) ->
                                            VolnaGlassChip(
                                                text = label,
                                                selected = activePack == pkg,
                                                accent = accent,
                                                onClick = {
                                                    WaveStateRepository.update(context) { it.copy(iconPackPackage = pkg) }
                                                    IconCache.clear()
                                                    applyDraftLive(draft.copy(theme = draft.theme.copy(iconPack = pkg)))
                                                },
                                            )
                                        }
                                    }
                                    if (activePack == VOLNA_GLASS_ICON_PACK_ID) {
                                        Text(
                                            text = stringResource(R.string.icon_pack_volna_glass_hint),
                                            color = MutedFrostText,
                                            fontSize = 11.5.sp,
                                        )
                                    }
                                }

                                SettingsGroupCard(accent = accent) {
                                    SectionHeader(stringResource(R.string.language), primaryText)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(
                                            "auto" to stringResource(R.string.language_auto),
                                            "ru" to "Русский",
                                            "en" to "English",
                                            "fr" to "Français",
                                            "ar" to "العربية",
                                        ).forEach { (langCode, label) ->
                                            VolnaGlassChip(text = label, selected = draft.language == langCode, accent = accent, onClick = {
                                                    HapticsEngine.stage1Snap(context)
                                                    applyDraftLive(draft.copy(language = langCode))
                                                })
                                        }
                                    }
                                }
                            }

                            // =========================================================================
                            // CATEGORY 1: ЭКРАН И ВИДЖЕТЫ (Home Widgets Deck, Favorites, Ergonomics)
                            // =========================================================================
                            1 -> {
                                DeckEditorCard(
                                    waveState = waveState,
                                    accent = accent,
                                    primaryText = primaryText,
                                    onAddNewWidget = {
                                        onDismiss()
                                        onAddWidgetToHome()
                                    },
                                    onClose = null,
                                )

                                SettingsGroupCard(accent = accent) {
                                    VolnaBluetoothMusicSettingsSection(
                                        waveState = waveState,
                                        allApps = allApps,
                                        accent = accent,
                                        primaryText = primaryText,
                                    )
                                }

                                SettingsGroupCard(accent = accent) {
                                    SectionHeader(
                                        stringResource(if (draft.home.style == "glass") R.string.dock_apps else R.string.favorite_apps),
                                        primaryText,
                                    )
                                    val favCount = resolveEffectiveWaveFavoritePackages(waveState, draft.home.favorites, null).size
                                    VolnaGlassButton(
                                        text = if (favCount == 0) {
                                                stringResource(R.string.choose_apps)
                                            } else {
                                                stringResource(R.string.chosen_change, favCount)
                                            },
                                        accent = accent,
                                        onClick = {
                                            HapticsEngine.stage1Snap(context)
                                            pickingFavorites = true
                                        },
                                        modifier = Modifier.fillMaxWidth().testTag("customize-favorites"),
                                    )
                                }

                                SettingsGroupCard(accent = accent) {
                                    SectionHeader(stringResource(R.string.fold_section_title), primaryText)
                                    val postureLabel = when (posture.kind) {
                                        VolnaPostureKind.COMPACT_PORTRAIT -> stringResource(R.string.fold_posture_compact)
                                        VolnaPostureKind.COMPACT_LANDSCAPE -> stringResource(R.string.fold_posture_landscape)
                                        VolnaPostureKind.BOOK_DUAL_WING -> stringResource(R.string.fold_posture_book)
                                        VolnaPostureKind.TABLETOP_FLEX -> stringResource(R.string.fold_posture_tabletop)
                                        VolnaPostureKind.TABLET_STUDIO -> stringResource(R.string.fold_posture_tablet)
                                    }
                                    Text(
                                        text = "$postureLabel (${posture.widthDp}×${posture.heightDp} dp)",
                                        color = accent,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                    )

                                    Text(stringResource(R.string.fold_layout_label), color = MutedFrostText, fontSize = 13.sp)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(
                                            "auto" to stringResource(R.string.fold_layout_auto),
                                            "centered" to stringResource(R.string.fold_layout_centered),
                                        ).forEach { (modeId, label) ->
                                            VolnaGlassChip(text = label, selected = waveState.foldable.largeScreenLayout == modeId, accent = accent, onClick = {
                                                    HapticsEngine.stage1Snap(context)
                                                    WaveStateRepository.update(context) {
                                                        it.copy(foldable = it.foldable.copy(largeScreenLayout = modeId))
                                                    }
                                                })
                                        }
                                    }

                                    Text(stringResource(R.string.fold_cols_label), color = MutedFrostText, fontSize = 13.sp)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(1, 2, 3).forEach { col ->
                                            VolnaGlassChip(text = "$col", selected = waveState.foldable.largeScreenFavColumns == col, accent = accent, onClick = {
                                                    HapticsEngine.stage1Snap(context)
                                                    WaveStateRepository.update(context) {
                                                        it.copy(foldable = it.foldable.copy(largeScreenFavColumns = col))
                                                    }
                                                })
                                        }
                                    }

                                    SettingToggleRow(
                                        label = stringResource(R.string.fold_taskbar_toggle),
                                        checked = waveState.foldable.showTabletTaskbarDock,
                                        primaryText = primaryText,
                                    ) { enabled ->
                                        HapticsEngine.stage1Snap(context)
                                        WaveStateRepository.update(context) {
                                            it.copy(foldable = it.foldable.copy(showTabletTaskbarDock = enabled))
                                        }
                                    }

                                    Text(stringResource(R.string.glass_fold_mode_label), color = MutedFrostText, fontSize = 13.sp)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(
                                            "spread" to stringResource(R.string.glass_fold_spread_chip),
                                            "unified" to stringResource(R.string.glass_fold_unified_chip),
                                        ).forEach { (modeId, label) ->
                                            VolnaGlassChip(
                                                text = label,
                                                selected = waveState.foldable.glassFoldSpreadMode == modeId,
                                                accent = accent,
                                                onClick = {
                                                    HapticsEngine.stage1Snap(context)
                                                    WaveStateRepository.update(context) {
                                                        it.copy(foldable = it.foldable.copy(glassFoldSpreadMode = modeId))
                                                    }
                                                },
                                            )
                                        }
                                    }

                                    SettingToggleRow(
                                        label = stringResource(R.string.fold_swap_wings_toggle),
                                        checked = waveState.foldable.swapWings,
                                        primaryText = primaryText,
                                    ) { enabled ->
                                        HapticsEngine.stage1Snap(context)
                                        WaveStateRepository.update(context) {
                                            it.copy(foldable = it.foldable.copy(swapWings = enabled))
                                        }
                                    }
                                }

                                SettingsGroupCard(accent = accent) {
                                    SectionHeader(stringResource(R.string.ergonomics_title), primaryText)
                                    SettingToggleRow(
                                        label = stringResource(R.string.left_handed_mode),
                                        checked = waveState.ergonomics.leftHanded,
                                        primaryText = primaryText,
                                    ) { enabled ->
                                        HapticsEngine.stage1Snap(context)
                                        WaveStateRepository.update(context) {
                                            it.copy(ergonomics = it.ergonomics.copy(leftHanded = enabled))
                                        }
                                    }

                                    SettingToggleRow(
                                        label = stringResource(R.string.show_bottom_search_toggle),
                                        checked = waveState.ergonomics.showBottomSearchBar,
                                        primaryText = primaryText,
                                    ) { enabled ->
                                        HapticsEngine.stage1Snap(context)
                                        WaveStateRepository.update(context) {
                                            it.copy(ergonomics = it.ergonomics.copy(showBottomSearchBar = enabled))
                                        }
                                    }

                                    SettingToggleRow(
                                        label = stringResource(R.string.live_activities_toggle),
                                        checked = waveState.ergonomics.showLiveActivities,
                                        primaryText = primaryText,
                                    ) { enabled ->
                                        HapticsEngine.stage1Snap(context)
                                        WaveStateRepository.update(context) {
                                            it.copy(ergonomics = it.ergonomics.copy(showLiveActivities = enabled))
                                        }
                                    }

                                    if (waveState.ergonomics.showLiveActivities) {
                                        SettingToggleRow(
                                            label = stringResource(R.string.post_call_unknown_widget_toggle),
                                            checked = waveState.ergonomics.showPostCallUnknownWidget,
                                            primaryText = primaryText,
                                        ) { enabled ->
                                            HapticsEngine.stage1Snap(context)
                                            WaveStateRepository.update(context) {
                                                it.copy(ergonomics = it.ergonomics.copy(showPostCallUnknownWidget = enabled))
                                            }
                                        }
                                    }

                                    var settingsCalGranted by remember {
                                        mutableStateOf(
                                            studio.alot.volna.launcher.core.VolnaCalendarAgendaBridge.hasCalendarPermission(context),
                                        )
                                    }
                                    val settingsCalPermLauncher = rememberLauncherForActivityResult(
                                        ActivityResultContracts.RequestPermission(),
                                    ) { granted ->
                                        settingsCalGranted = granted ||
                                            studio.alot.volna.launcher.core.VolnaCalendarAgendaBridge.hasCalendarPermission(context)
                                        studio.alot.volna.launcher.core.VolnaCalendarAgendaBridge.refresh(context)
                                    }
                                    SettingToggleRow(
                                        label = stringResource(R.string.settings_calendar_agenda_toggle),
                                        checked = waveState.showHomeCalendarAgenda,
                                        primaryText = primaryText,
                                    ) { enabled ->
                                        HapticsEngine.stage1Snap(context)
                                        WaveStateRepository.update(context) {
                                            it.copy(showHomeCalendarAgenda = enabled)
                                        }
                                        if (enabled && !settingsCalGranted) {
                                            settingsCalPermLauncher.launch(Manifest.permission.READ_CALENDAR)
                                        } else {
                                            studio.alot.volna.launcher.core.VolnaCalendarAgendaBridge.refresh(context)
                                        }
                                    }
                                    if (waveState.showHomeCalendarAgenda && !settingsCalGranted) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(accent.copy(alpha = 0.14f))
                                                .border(0.9.dp, accent.copy(alpha = 0.36f), RoundedCornerShape(12.dp))
                                                .clickable {
                                                    HapticsEngine.stage1Snap(context)
                                                    settingsCalPermLauncher.launch(Manifest.permission.READ_CALENDAR)
                                                }
                                                .padding(horizontal = 12.dp, vertical = 9.dp),
                                        ) {
                                            CalendarVectorGlyph(size = 14.dp, color = accent)
                                            Text(
                                                text = stringResource(R.string.onb_s5_cal_btn),
                                                color = accent,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                        }
                                    }

                                    SettingToggleRow(
                                        label = stringResource(R.string.show_ringer_switch_toggle),
                                        checked = waveState.ergonomics.showRingerSwitch,
                                        primaryText = primaryText,
                                    ) { enabled ->
                                        HapticsEngine.stage1Snap(context)
                                        WaveStateRepository.update(context) {
                                            it.copy(ergonomics = it.ergonomics.copy(showRingerSwitch = enabled))
                                        }
                                    }

                                    Text(
                                        stringResource(R.string.top_offset_slider, waveState.ergonomics.topOffsetDp),
                                        color = MutedFrostText,
                                        fontSize = 13.sp,
                                    )
                                    Slider(
                                        value = waveState.ergonomics.topOffsetDp.toFloat(),
                                        onValueChange = { v ->
                                            WaveStateRepository.update(context) {
                                                it.copy(ergonomics = it.ergonomics.copy(topOffsetDp = v.roundToInt()))
                                            }
                                        },
                                        valueRange = 0f..180f,
                                    )

                                    Text(
                                        stringResource(R.string.row_density_slider, "%.2f".format(waveState.ergonomics.rowDensity)),
                                        color = MutedFrostText,
                                        fontSize = 13.sp,
                                    )
                                    Slider(
                                        value = waveState.ergonomics.rowDensity,
                                        onValueChange = { v ->
                                            val snapped = (v * 20f).roundToInt() / 20f
                                            WaveStateRepository.update(context) {
                                                it.copy(ergonomics = it.ergonomics.copy(rowDensity = snapped))
                                            }
                                        },
                                        valueRange = 0.80f..1.25f,
                                    )

                                    Text(
                                        stringResource(R.string.right_inset_slider, waveState.ergonomics.rightEdgeInsetDp),
                                        color = MutedFrostText,
                                        fontSize = 13.sp,
                                    )
                                    Slider(
                                        value = waveState.ergonomics.rightEdgeInsetDp.toFloat(),
                                        onValueChange = { v ->
                                            WaveStateRepository.update(context) {
                                                it.copy(ergonomics = it.ergonomics.copy(rightEdgeInsetDp = v.roundToInt()))
                                            }
                                        },
                                        valueRange = 0f..32f,
                                    )
                                }
                            }

                            // =========================================================================
                            // CATEGORY 2: ГОЛОС, ПОИСК И БУФЕР ОБМЕНА
                            // =========================================================================
                            2 -> {
                                SettingsGroupCard(accent = accent) {
                                    SectionHeader(stringResource(R.string.clip_reactions_section_title), primaryText)
                                    Text(
                                        text = stringResource(R.string.clip_reactions_section_sub),
                                        color = MutedFrostText,
                                        fontSize = 12.5.sp,
                                    )
                                    val cr = waveState.clipboardReactions

                                    SettingToggleRow(
                                        label = stringResource(R.string.clip_react_master_toggle),
                                        checked = cr.enabled,
                                        primaryText = primaryText,
                                    ) { on ->
                                        HapticsEngine.stage1Snap(context)
                                        WaveStateRepository.update(context) {
                                            it.copy(clipboardReactions = it.clipboardReactions.copy(enabled = on))
                                        }
                                    }

                                    SettingToggleRow(
                                        label = stringResource(R.string.clip_react_phones_toggle),
                                        checked = cr.phoneActions,
                                        primaryText = primaryText,
                                    ) { on ->
                                        HapticsEngine.stage1Snap(context)
                                        WaveStateRepository.update(context) {
                                            it.copy(clipboardReactions = it.clipboardReactions.copy(phoneActions = on))
                                        }
                                    }

                                    SettingToggleRow(
                                        label = stringResource(R.string.clip_react_emails_toggle),
                                        checked = cr.emails,
                                        primaryText = primaryText,
                                    ) { on ->
                                        HapticsEngine.stage1Snap(context)
                                        WaveStateRepository.update(context) {
                                            it.copy(clipboardReactions = it.clipboardReactions.copy(emails = on))
                                        }
                                    }

                                    SettingToggleRow(
                                        label = stringResource(R.string.clip_react_handles_toggle),
                                        checked = cr.socialHandles,
                                        primaryText = primaryText,
                                    ) { on ->
                                        HapticsEngine.stage1Snap(context)
                                        WaveStateRepository.update(context) {
                                            it.copy(clipboardReactions = it.clipboardReactions.copy(socialHandles = on))
                                        }
                                    }

                                    SettingToggleRow(
                                        label = stringResource(R.string.clip_react_phone_banks_toggle),
                                        checked = cr.phoneBankTransfers,
                                        primaryText = primaryText,
                                    ) { on ->
                                        HapticsEngine.stage1Snap(context)
                                        WaveStateRepository.update(context) {
                                            it.copy(clipboardReactions = it.clipboardReactions.copy(phoneBankTransfers = on))
                                        }
                                    }

                                    SettingToggleRow(
                                        label = stringResource(R.string.clip_react_bank_cards_toggle),
                                        checked = cr.bankCardTransfers,
                                        primaryText = primaryText,
                                    ) { on ->
                                        HapticsEngine.stage1Snap(context)
                                        WaveStateRepository.update(context) {
                                            it.copy(clipboardReactions = it.clipboardReactions.copy(bankCardTransfers = on))
                                        }
                                    }

                                    val detectedBanks by produceState<List<Pair<String, String>>>(
                                        initialValue = emptyList(),
                                        allApps.size,
                                        waveState.customNames,
                                    ) {
                                        value = withContext(Dispatchers.IO) {
                                            BankTransferShortcuts.detectAllTransferCapableBanks(context, waveState.customNames)
                                        }
                                    }
                                    if (detectedBanks.isNotEmpty() && (cr.phoneBankTransfers || cr.bankCardTransfers)) {
                                        Text(
                                            text = stringResource(R.string.clip_react_banks_filter_label),
                                            color = MutedFrostText,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            detectedBanks.forEach { (bankPkg, bankName) ->
                                                val bankEnabled = bankPkg !in cr.disabledBankPackages
                                                VolnaGlassChip(text = bankName, selected = bankEnabled, accent = accent, onClick = {
                                                        HapticsEngine.stage1Snap(context)
                                                        WaveStateRepository.update(context) { st ->
                                                            val curDis = st.clipboardReactions.disabledBankPackages
                                                            val nextDis = if (bankEnabled) curDis + bankPkg else curDis - bankPkg
                                                            st.copy(clipboardReactions = st.clipboardReactions.copy(disabledBankPackages = nextDis))
                                                        }
                                                    })
                                            }
                                        }
                                    }

                                    SettingToggleRow(
                                        label = stringResource(R.string.clip_react_links_toggle),
                                        checked = cr.links,
                                        primaryText = primaryText,
                                    ) { on ->
                                        HapticsEngine.stage1Snap(context)
                                        WaveStateRepository.update(context) {
                                            it.copy(clipboardReactions = it.clipboardReactions.copy(links = on))
                                        }
                                    }

                                    SettingToggleRow(
                                        label = stringResource(R.string.clip_react_locations_toggle),
                                        checked = cr.locations,
                                        primaryText = primaryText,
                                    ) { on ->
                                        HapticsEngine.stage1Snap(context)
                                        WaveStateRepository.update(context) {
                                            it.copy(clipboardReactions = it.clipboardReactions.copy(locations = on))
                                        }
                                    }

                                    SettingToggleRow(
                                        label = stringResource(R.string.clip_react_text_ai_toggle),
                                        checked = cr.textAiAssistants,
                                        primaryText = primaryText,
                                    ) { on ->
                                        HapticsEngine.stage1Snap(context)
                                        WaveStateRepository.update(context) {
                                            it.copy(clipboardReactions = it.clipboardReactions.copy(textAiAssistants = on))
                                        }
                                    }

                                    SettingToggleRow(
                                        label = stringResource(R.string.clip_react_text_search_toggle),
                                        checked = cr.textWebSearch,
                                        primaryText = primaryText,
                                    ) { on ->
                                        HapticsEngine.stage1Snap(context)
                                        WaveStateRepository.update(context) {
                                            it.copy(clipboardReactions = it.clipboardReactions.copy(textWebSearch = on))
                                        }
                                    }

                                    SettingToggleRow(
                                        label = stringResource(R.string.clip_react_kde_toggle),
                                        checked = cr.kdeConnectPush,
                                        primaryText = primaryText,
                                    ) { on ->
                                        HapticsEngine.stage1Snap(context)
                                        WaveStateRepository.update(context) {
                                            it.copy(clipboardReactions = it.clipboardReactions.copy(kdeConnectPush = on))
                                        }
                                    }
                                }
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .specularGlass(RoundedCornerShape(18.dp), accentTint = accent, fillAlpha = 0.58f, cornerRadiusDp = 18.dp)
                                        .padding(14.dp)
                                        .testTag("giga-settings-card"),
                                ) {
                                    SectionHeader(stringResource(R.string.giga_section_title), primaryText)
                                    val statusText = when (val st = gigaModelState) {
                                        is GigaModelState.Ready -> stringResource(R.string.giga_ready_fmt, st.variantLabel, st.sizeMb)
                                        is GigaModelState.Downloading -> stringResource(
                                            R.string.giga_downloading_fmt,
                                            st.progressPercent,
                                            st.downloadedMb,
                                            st.totalMb,
                                        )
                                        is GigaModelState.Error -> st.message
                                        is GigaModelState.NotInstalled -> stringResource(R.string.giga_not_downloaded)
                                    }
                                    val statusColor = when (gigaModelState) {
                                        is GigaModelState.Ready -> accent
                                        is GigaModelState.Error -> Color(0xFFFF8A80)
                                        else -> MutedFrostText
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        MicVectorGlyph(size = 16.dp, color = accent)
                                        Text(
                                            text = statusText,
                                            color = statusColor,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        listOf(
                                            GigaTranscribeManager.PRESET_GITHUB_V3_RU_URL to stringResource(R.string.giga_preset_v3_ru),
                                            GigaTranscribeManager.PRESET_GITHUB_V4_RU_EN_URL to stringResource(R.string.giga_preset_v4_ruen),
                                            GigaTranscribeManager.PRESET_GITHUB_V3_CTC_URL to stringResource(R.string.giga_preset_v3_ctc),
                                        ).forEach { (presetUrl, presetLabel) ->
                                            VolnaGlassChip(text = presetLabel, selected = gigaUrlDraft.trim() == presetUrl, accent = accent, compact = true, onClick = {
                                                    HapticsEngine.stage1Snap(context)
                                                    gigaUrlDraft = presetUrl
                                                    WaveStateRepository.update(context) { it.copy(gigaModelUrl = presetUrl) }
                                                })
                                        }
                                    }

                                    VolnaGlassTextField(
                                        value = gigaUrlDraft,
                                        onValueChange = { nextUrl ->
                                            gigaUrlDraft = nextUrl
                                            WaveStateRepository.update(context) {
                                                it.copy(gigaModelUrl = nextUrl.trim().ifEmpty { GigaTranscribeManager.DEFAULT_GIGA_MODEL_URL })
                                            }
                                        },
                                        label = stringResource(R.string.giga_url_label),
                                        placeholder = GigaTranscribeManager.DEFAULT_GIGA_MODEL_URL,
                                        accent = accent,
                                        modifier = Modifier.fillMaxWidth().testTag("giga-url-input"),
                                    )

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        if (gigaModelState is GigaModelState.Downloading) {
                                            VolnaGlassButton(
                                                text = stringResource(R.string.giga_cancel_download_btn),
                                                accent = accent,
                                                tone = VolnaButtonTone.Destructive,
                                                compact = true,
                                                onClick = { GigaTranscribeManager.cancelDownload(context) },
                                            )
                                        } else {
                                            VolnaDialogPrimaryButton(
                                                text = stringResource(R.string.giga_download_btn),
                                                accent = accent,
                                                onClick = {
                                                    GigaTranscribeManager.startDownload(context, gigaUrlDraft, forceSystemDownloader = false)
                                                },
                                                modifier = Modifier.testTag("giga-settings-download-btn"),
                                            )
                                            VolnaGlassButton(
                                                text = stringResource(R.string.giga_sys_download_btn),
                                                accent = accent,
                                                compact = true,
                                                onClick = {
                                                    GigaTranscribeManager.startDownload(context, gigaUrlDraft, forceSystemDownloader = true)
                                                },
                                            )
                                            VolnaGlassButton(
                                                text = stringResource(R.string.giga_import_zip_btn),
                                                accent = accent,
                                                compact = true,
                                                onClick = {
                                                    importGigaZip.launch(
                                                        arrayOf(
                                                            "application/x-bzip2",
                                                            "application/gzip",
                                                            "application/zip",
                                                            "application/octet-stream",
                                                            "*/*",
                                                        ),
                                                    )
                                                },
                                            )
                                        }

                                        VolnaGlassButton(
                                            text = stringResource(R.string.giga_open_link_btn),
                                            accent = accent,
                                            tone = VolnaButtonTone.Neutral,
                                            compact = true,
                                            onClick = {
                                                ExternalRouters.openUrlAnonymously(
                                                    context,
                                                    gigaUrlDraft.trim().ifEmpty { GigaTranscribeManager.DEFAULT_GIGA_MODEL_URL },
                                                )
                                            },
                                        )

                                        if (gigaUrlDraft.trim() != GigaTranscribeManager.DEFAULT_GIGA_MODEL_URL) {
                                            VolnaGlassPillButton(
                                                text = stringResource(R.string.giga_reset_url_btn),
                                                accent = accent,
                                                tone = VolnaButtonTone.Neutral,
                                                onClick = {
                                                    gigaUrlDraft = GigaTranscribeManager.DEFAULT_GIGA_MODEL_URL
                                                    WaveStateRepository.update(context) {
                                                        it.copy(gigaModelUrl = GigaTranscribeManager.DEFAULT_GIGA_MODEL_URL)
                                                    }
                                                },
                                            )
                                        }

                                        if (gigaModelState is GigaModelState.Ready) {
                                            VolnaGlassPillButton(
                                                text = stringResource(R.string.giga_delete_model_btn),
                                                accent = accent,
                                                tone = VolnaButtonTone.Destructive,
                                                onClick = { GigaTranscribeManager.deleteModel(context) },
                                            )
                                        }
                                    }

                                    if (gigaModelState is GigaModelState.Downloading) {
                                        val dl = gigaModelState as GigaModelState.Downloading
                                        LinearProgressIndicator(
                                            progress = { (dl.progressPercent / 100f).coerceIn(0.02f, 1f) },
                                            color = accent,
                                            trackColor = Color.White.copy(alpha = 0.12f),
                                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                                        )
                                    }
                                }

                                SettingsGroupCard(accent = accent) {
                                    SectionHeader(stringResource(R.string.ai_search_section_title), primaryText)
                                    Text(
                                        text = stringResource(R.string.ai_search_section_sub),
                                        color = MutedFrostText,
                                        fontSize = 12.5.sp,
                                    )
                                    val activeAiTargets by produceState<List<AiAssistantTarget>>(
                                        initialValue = emptyList(),
                                        waveState.searchAiPackages,
                                        waveState.searchAiCustomized,
                                        waveState.customNames,
                                    ) {
                                        value = withContext(Dispatchers.IO) {
                                            ExternalRouters.detectActiveAiTargets(
                                                context = context,
                                                selectedPackages = waveState.searchAiPackages,
                                                customized = waveState.searchAiCustomized,
                                                customNames = waveState.customNames,
                                            )
                                        }
                                    }
                                    val knownInstalledAi by produceState<List<AiAssistantTarget>>(
                                        initialValue = emptyList(),
                                        allApps.size,
                                        waveState.customNames,
                                    ) {
                                        value = withContext(Dispatchers.IO) {
                                            ExternalRouters.detectInstalledKnownAiApps(context, waveState.customNames)
                                        }
                                    }

                                    val combinedCandidates = remember(knownInstalledAi, activeAiTargets) {
                                        (knownInstalledAi + activeAiTargets.filter { it.packageName != null })
                                            .distinctBy { it.packageName }
                                    }
                                    val activePkgSet = remember(activeAiTargets) {
                                        activeAiTargets.mapNotNull { it.packageName }.toSet()
                                    }

                                    if (combinedCandidates.isNotEmpty()) {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            combinedCandidates.forEach { ai ->
                                                val pkg = ai.packageName ?: return@forEach
                                                val checked = pkg in activePkgSet
                                                val badgeText = if (ai.supportLevel == AiPromptSupportLevel.DIRECT_QUERY) {
                                                    stringResource(R.string.ai_support_direct_badge)
                                                } else {
                                                    stringResource(R.string.ai_support_clipboard_badge)
                                                }
                                                val brandCol = Color(ai.brandColorArgb)
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(if (checked) brandCol.copy(alpha = 0.14f) else primaryText.copy(alpha = 0.04f))
                                                        .clickable {
                                                            HapticsEngine.stage1Snap(context)
                                                            val nextList = if (checked) {
                                                                (activePkgSet - pkg).toList()
                                                            } else {
                                                                (activePkgSet + pkg).toList()
                                                            }
                                                            WaveStateRepository.update(context) {
                                                                it.copy(
                                                                    searchAiPackages = nextList,
                                                                    searchAiCustomized = true,
                                                                )
                                                            }
                                                        }
                                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                                ) {
                                                    VolnaSelectBadge(selected = checked, accent = brandCol)
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(ai.label, color = primaryText, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                                        Text(badgeText, color = brandCol, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        VolnaGlassButton(
                                            text = stringResource(R.string.ai_search_choose_apps_btn),
                                            accent = accent,
                                            compact = true,
                                            onClick = { pickingSearchAiApps = true },
                                        )
                                        if (waveState.searchAiCustomized) {
                                            VolnaGlassPillButton(
                                                text = stringResource(R.string.ai_search_reset_auto_btn),
                                                accent = accent,
                                                tone = VolnaButtonTone.Neutral,
                                                onClick = {
                                                    WaveStateRepository.update(context) {
                                                        it.copy(searchAiPackages = emptyList(), searchAiCustomized = false)
                                                    }
                                                },
                                            )
                                        }
                                    }
                                }

                                SettingsGroupCard(accent = accent) {
                                    SectionHeader(stringResource(R.string.anon_engines_section_title), primaryText)
                                    Text(
                                        text = stringResource(R.string.anon_engines_section_sub),
                                        color = MutedFrostText,
                                        fontSize = 12.5.sp,
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        ExternalRouters.KNOWN_ANON_SEARCH_ENGINES.forEach { engine ->
                                            val active = engine.id in waveState.searchAnonEngines
                                            val label = when (engine.id) {
                                                "google" -> stringResource(R.string.search_google_anon)
                                                "yandex" -> stringResource(R.string.search_yandex_anon)
                                                else -> engine.defaultLabel
                                            }
                                            VolnaGlassChip(
                                                text = label,
                                                selected = active,
                                                accent = accent,
                                                onClick = {
                                                    WaveStateRepository.update(context) { st ->
                                                        val next = if (active) {
                                                            st.searchAnonEngines - engine.id
                                                        } else {
                                                            (st.searchAnonEngines + engine.id).distinct()
                                                        }
                                                        st.copy(searchAnonEngines = next)
                                                    }
                                                },
                                            )
                                        }
                                    }
                                }

                                SettingsGroupCard(accent = accent) {
                                    SectionHeader(stringResource(R.string.phone_apps_section_title), primaryText)
                                    Text(
                                        text = stringResource(R.string.phone_apps_section_sub),
                                        color = MutedFrostText,
                                        fontSize = 12.5.sp,
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        listOf(
                                            "call" to stringResource(R.string.phone_call),
                                            "sms" to stringResource(R.string.phone_sms),
                                            "contact" to stringResource(R.string.phone_contact),
                                        ).forEach { (sysId, sysLabel) ->
                                            val enabled = sysId in waveState.phoneSystemActions
                                            VolnaGlassChip(text = sysLabel, selected = enabled, accent = accent, onClick = {
                                                    HapticsEngine.stage1Snap(context)
                                                    WaveStateRepository.update(context) { st ->
                                                        val next = if (enabled) st.phoneSystemActions - sysId else (st.phoneSystemActions + sysId).distinct()
                                                        st.copy(phoneSystemActions = next)
                                                    }
                                                })
                                        }
                                    }

                                    val installedPhoneApps by produceState<List<PhoneMessengerTarget>>(
                                        initialValue = emptyList(),
                                        allApps.size,
                                        waveState.customNames,
                                    ) {
                                        value = withContext(Dispatchers.IO) {
                                            ExternalRouters.detectInstalledKnownPhoneMessengers(context, waveState.customNames)
                                        }
                                    }
                                    val activePhoneApps by produceState<List<PhoneMessengerTarget>>(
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
                                    val combinedPhoneCandidates = remember(installedPhoneApps, activePhoneApps) {
                                        (installedPhoneApps + activePhoneApps.filter { it.packageName != null }).distinctBy { it.packageName }
                                    }
                                    val activePhonePkgSet = remember(activePhoneApps) {
                                        activePhoneApps.mapNotNull { it.packageName }.toSet()
                                    }

                                    if (combinedPhoneCandidates.isNotEmpty()) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            combinedPhoneCandidates.forEach { msg ->
                                                val pkg = msg.packageName ?: return@forEach
                                                val checked = pkg in activePhonePkgSet
                                                VolnaGlassChip(text = msg.label, selected = checked, accent = accent, onClick = {
                                                        HapticsEngine.stage1Snap(context)
                                                        val nextList = if (checked) (activePhonePkgSet - pkg).toList() else (activePhonePkgSet + pkg).toList()
                                                        WaveStateRepository.update(context) {
                                                            it.copy(phoneMessengerPackages = nextList, phoneAppsCustomized = true)
                                                        }
                                                    })
                                            }
                                        }
                                    }

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        VolnaGlassButton(
                                            text = stringResource(R.string.phone_apps_choose_btn),
                                            accent = accent,
                                            compact = true,
                                            onClick = { pickingPhoneApps = true },
                                        )
                                        if (waveState.phoneAppsCustomized) {
                                            VolnaGlassPillButton(
                                                text = stringResource(R.string.phone_apps_reset_auto_btn),
                                                accent = accent,
                                                tone = VolnaButtonTone.Neutral,
                                                onClick = {
                                                    WaveStateRepository.update(context) {
                                                        it.copy(phoneMessengerPackages = emptyList(), phoneAppsCustomized = false)
                                                    }
                                                },
                                            )
                                        }
                                    }
                                }

                                SettingsGroupCard(accent = accent) {
                                    SectionHeader(stringResource(R.string.map_apps_section_title), primaryText)
                                    Text(
                                        text = stringResource(R.string.map_apps_section_sub),
                                        color = MutedFrostText,
                                        fontSize = 12.5.sp,
                                    )
                                    val discoveredMaps by produceState<List<MapProviderTarget>>(
                                        initialValue = emptyList(),
                                        allApps.size,
                                    ) {
                                        value = withContext(Dispatchers.IO) {
                                            ExternalRouters.detectAvailableMapTargets(context).filter { it.packageName != null }
                                        }
                                    }
                                    val activeMaps by produceState<List<MapProviderTarget>>(
                                        initialValue = emptyList(),
                                        waveState.selectedMapPackages,
                                        waveState.mapAppsCustomized,
                                        waveState.customNames,
                                    ) {
                                        value = withContext(Dispatchers.IO) {
                                            ExternalRouters.detectActiveMapTargets(
                                                context = context,
                                                selectedPackages = waveState.selectedMapPackages,
                                                customized = waveState.mapAppsCustomized,
                                                customNames = waveState.customNames,
                                            ).filter { it.packageName != null }
                                        }
                                    }
                                    val combinedMapCandidates = remember(discoveredMaps, activeMaps) {
                                        (discoveredMaps + activeMaps).distinctBy { it.packageName }
                                    }
                                    val activeMapPkgSet = remember(activeMaps) {
                                        activeMaps.mapNotNull { it.packageName }.toSet()
                                    }

                                    if (combinedMapCandidates.isNotEmpty()) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            combinedMapCandidates.forEach { mapTarget ->
                                                val pkg = mapTarget.packageName ?: return@forEach
                                                val checked = pkg in activeMapPkgSet
                                                VolnaGlassChip(text = mapTarget.label, selected = checked, accent = accent, onClick = {
                                                        HapticsEngine.stage1Snap(context)
                                                        val nextList = if (checked) (activeMapPkgSet - pkg).toList() else (activeMapPkgSet + pkg).toList()
                                                        WaveStateRepository.update(context) {
                                                            it.copy(selectedMapPackages = nextList, mapAppsCustomized = true)
                                                        }
                                                    })
                                            }
                                        }
                                    }

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        VolnaGlassButton(
                                            text = stringResource(R.string.map_apps_choose_btn),
                                            accent = accent,
                                            compact = true,
                                            onClick = { pickingMapApps = true },
                                        )
                                        if (waveState.mapAppsCustomized) {
                                            VolnaGlassPillButton(
                                                text = stringResource(R.string.map_apps_reset_auto_btn),
                                                accent = accent,
                                                tone = VolnaButtonTone.Neutral,
                                                onClick = {
                                                    WaveStateRepository.update(context) {
                                                        it.copy(selectedMapPackages = emptyList(), mapAppsCustomized = false)
                                                    }
                                                },
                                            )
                                        }
                                    }
                                }

                                SettingsGroupCard(accent = accent) {
                                    SectionHeader(stringResource(R.string.search), primaryText)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = stringResource(R.string.search_history_count_fmt, waveState.recentSearches.size),
                                            color = MutedFrostText,
                                            fontSize = 13.5.sp,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (waveState.recentSearches.isNotEmpty()) {
                                            VolnaGlassButton(
                                                text = stringResource(R.string.search_clear_history),
                                                accent = accent,
                                                tone = VolnaButtonTone.Destructive,
                                                compact = true,
                                                onClick = { WaveStateRepository.clearSearchHistory(context) },
                                            )
                                        }
                                    }
                                }
                            }

                            // =========================================================================
                            // CATEGORY 3: ЖЕСТЫ И ОТКЛИК (Haptics & Home Gestures)
                            // =========================================================================
                            3 -> {
                                SettingsGroupCard(accent = accent) {
                                    SectionHeader(stringResource(R.string.haptic_intensity_title), primaryText)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(
                                            HapticIntensity.SOFT to stringResource(R.string.haptic_soft),
                                            HapticIntensity.CRISP to stringResource(R.string.haptic_crisp),
                                            HapticIntensity.STRONG to stringResource(R.string.haptic_strong),
                                            HapticIntensity.OFF to stringResource(R.string.haptic_off),
                                        ).forEach { (level, label) ->
                                            VolnaGlassChip(text = label, selected = waveState.ergonomics.hapticIntensity == level, accent = accent, onClick = {
                                                    HapticsEngine.intensity = level
                                                    WaveStateRepository.update(context) {
                                                        it.copy(ergonomics = it.ergonomics.copy(hapticIntensity = level))
                                                    }
                                                    HapticsEngine.stage1Snap(context)
                                                })
                                        }
                                    }
                                }

                                SettingsGroupCard(accent = accent) {
                                    SectionHeader(stringResource(R.string.gestures_title), primaryText)

                                    Text(stringResource(R.string.gesture_swipe_down), color = MutedFrostText, fontSize = 13.sp)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        val curDown = waveState.gestures.swipeDown
                                        val isDualShadeSelected = curDown == "notifications" || curDown == "quick_settings"
                                        listOf(
                                            Triple("notifications", stringResource(R.string.gesture_opt_shade_and_qs), isDualShadeSelected),
                                            Triple("search", stringResource(R.string.gesture_opt_search), curDown == "search"),
                                            Triple("none", stringResource(R.string.gesture_opt_none), curDown == "none"),
                                        ).forEach { (opt, label, isSelected) ->
                                            VolnaGlassChip(text = label, selected = isSelected, accent = accent, onClick = {
                                                    HapticsEngine.stage1Snap(context)
                                                    WaveStateRepository.update(context) {
                                                        it.copy(gestures = it.gestures.copy(swipeDown = opt))
                                                    }
                                                    applyDraftLive(draft.copy(gestures = draft.gestures.copy(swipeDown = opt)))
                                                })
                                        }
                                    }

                                    Text(stringResource(R.string.gesture_swipe_up), color = MutedFrostText, fontSize = 13.sp)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(
                                            "search" to stringResource(R.string.gesture_opt_search),
                                            "none" to stringResource(R.string.gesture_opt_none),
                                        ).forEach { (opt, label) ->
                                            VolnaGlassChip(text = label, selected = waveState.gestures.swipeUp == opt, accent = accent, onClick = {
                                                    HapticsEngine.stage1Snap(context)
                                                    WaveStateRepository.update(context) {
                                                        it.copy(gestures = it.gestures.copy(swipeUp = opt))
                                                    }
                                                    applyDraftLive(draft.copy(home = draft.home.copy(swipeUpOpensDrawer = opt == "search")))
                                                })
                                        }
                                    }

                                    val currentDoubleTap = resolveEffectiveDoubleTapAction(
                                        waveState.gestures.doubleTap,
                                        draft.gestures.doubleTap,
                                    )
                                    Text(stringResource(R.string.gesture_double_tap), color = MutedFrostText, fontSize = 13.sp)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(
                                            "none" to stringResource(R.string.gesture_opt_none),
                                            "notifications" to stringResource(R.string.gesture_opt_shade),
                                            "quick_settings" to stringResource(R.string.gesture_opt_quick_settings),
                                            "search" to stringResource(R.string.gesture_opt_search),
                                        ).forEach { (opt, label) ->
                                            VolnaGlassChip(text = label, selected = currentDoubleTap == opt, accent = accent, onClick = {
                                                    HapticsEngine.stage1Snap(context)
                                                    WaveStateRepository.update(context) {
                                                        it.copy(gestures = it.gestures.copy(doubleTap = opt))
                                                    }
                                                    applyDraftLive(draft.copy(gestures = draft.gestures.copy(doubleTap = opt)))
                                                })
                                        }
                                    }
                                }
                            }

                            // =========================================================================
                            // CATEGORY 4: ФОКУС И СКРЫТЫЕ (Focus Profiles, Mindful Zen, Hidden Apps)
                            // =========================================================================
                            4 -> {
                                var editingScheduleForId by remember { mutableStateOf<String?>(null) }
                                val targetScheduleProfile = editingScheduleForId?.let { targetId ->
                                    waveState.profiles.firstOrNull { it.id == targetId }
                                }
                                if (targetScheduleProfile != null) {
                                    VolnaFocusScheduleDialog(
                                        profile = targetScheduleProfile,
                                        currentlyAutoMode = waveState.selectedProfileMode == "auto",
                                        accent = accent,
                                        onDismiss = { editingScheduleForId = null },
                                        onSave = { updated, enableAuto ->
                                            WaveStateRepository.update(context) { st ->
                                                st.copy(
                                                    selectedProfileMode = if (enableAuto) "auto" else st.selectedProfileMode,
                                                    profiles = st.profiles.map { if (it.id == updated.id) updated else it },
                                                )
                                            }
                                            editingScheduleForId = null
                                        },
                                    )
                                }

                                SettingsGroupCard(accent = accent) {
                                    SectionHeader(stringResource(R.string.focus_profiles_title), primaryText)
                                    val workTitle = resolveFocusProfileDisplayTitle(waveState.profiles.firstOrNull { it.id == "work" })
                                    val restTitle = resolveFocusProfileDisplayTitle(waveState.profiles.firstOrNull { it.id == "evening" })
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(
                                            "auto" to stringResource(R.string.automatic),
                                            "work" to workTitle,
                                            "evening" to restTitle,
                                            "all" to stringResource(R.string.profile_all),
                                        ).forEach { (id, label) ->
                                            VolnaGlassChip(text = label, selected = waveState.selectedProfileMode == id, accent = accent, onClick = {
                                                    HapticsEngine.stage1Snap(context)
                                                    WaveStateRepository.update(context) { it.copy(selectedProfileMode = id) }
                                                })
                                        }
                                    }

                                    Focus24hTimelineStrip(
                                        profiles = waveState.profiles,
                                        accent = accent,
                                        primaryText = primaryText,
                                    )

                                    Text(
                                        text = stringResource(R.string.profile_explainer_sub),
                                        color = MutedFrostText,
                                        fontSize = 12.5.sp,
                                    )

                                    waveState.profiles.filter { it.id != "all" }.forEach { prof ->
                                        val displayTitle = resolveFocusProfileDisplayTitle(prof)
                                        val scheduleSummary = formatFocusScheduleTag(prof)
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(9.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(primaryText.copy(alpha = 0.05f))
                                                .border(0.8.dp, primaryText.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
                                                .padding(12.dp),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Text(
                                                    text = displayTitle,
                                                    color = primaryText,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                if (prof.favoritesOverride.isNotEmpty()) {
                                                    Text(
                                                        text = stringResource(R.string.profile_reset_favorites_btn),
                                                        color = accent,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        modifier = Modifier.clickable {
                                                            HapticsEngine.stage1Snap(context)
                                                            WaveStateRepository.update(context) { st ->
                                                                st.copy(
                                                                    profiles = st.profiles.map {
                                                                        if (it.id == prof.id) it.copy(favoritesOverride = emptyList()) else it
                                                                    },
                                                                )
                                                            }
                                                        },
                                                    )
                                                }
                                            }

                                            // Interactive Time Interval & Days of Week Button
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(accent.copy(alpha = 0.12f))
                                                    .border(0.85.dp, accent.copy(alpha = 0.36f), RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        HapticsEngine.stage1Snap(context)
                                                        editingScheduleForId = prof.id
                                                    }
                                                    .padding(horizontal = 11.dp, vertical = 8.dp),
                                            ) {
                                                ClockSnoozeGlyph(size = 13.dp, color = accent)
                                                Text(
                                                    text = scheduleSummary,
                                                    color = primaryText,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                Text(
                                                    text = stringResource(R.string.focus_schedule_edit_btn),
                                                    color = accent,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                )
                                            }

                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                val favTxt = if (prof.favoritesOverride.isEmpty()) {
                                                    stringResource(R.string.profile_edit_favorites_inherit)
                                                } else {
                                                    stringResource(R.string.profile_edit_favorites_btn, prof.favoritesOverride.size)
                                                }
                                                VolnaGlassButton(
                                                    text = favTxt,
                                                    accent = accent,
                                                    compact = true,
                                                    onClick = { pickingProfileTarget = prof.id to "favorites" },
                                                )
                                                VolnaGlassButton(
                                                    text = stringResource(R.string.profile_edit_hidden_btn, prof.hiddenPackages.size),
                                                    accent = accent,
                                                    tone = VolnaButtonTone.Neutral,
                                                    compact = true,
                                                    onClick = { pickingProfileTarget = prof.id to "hidden" },
                                                )
                                                VolnaGlassButton(
                                                    text = stringResource(R.string.profile_edit_zen_btn, prof.mindfulPackages.size),
                                                    accent = accent,
                                                    tone = VolnaButtonTone.Neutral,
                                                    compact = true,
                                                    onClick = { pickingProfileTarget = prof.id to "mindful" },
                                                )
                                            }
                                        }
                                    }

                                    if (draft.profiles.isNotEmpty()) {
                                        Text(stringResource(R.string.profile), color = MutedFrostText, fontSize = 13.sp)
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            (listOf("" to stringResource(R.string.automatic)) + draft.profiles.map { it.name to it.name })
                                                .forEach { (pId, pLabel) ->
                                                    VolnaGlassChip(text = pLabel, selected = pickedConfigProfile == pId, accent = accent, onClick = {
                                                            HapticsEngine.stage1Snap(context)
                                                            applyDraftLive(draft, nextProfile = pId)
                                                        })
                                                }
                                        }
                                    }
                                }

                                SettingsGroupCard(accent = accent) {
                                    SectionHeader(stringResource(R.string.mindful_apps_title), primaryText)
                                    VolnaGlassButton(
                                        text = if (waveState.mindfulApps.isEmpty()) {
                                            stringResource(R.string.choose_apps)
                                        } else {
                                            stringResource(R.string.chosen_change, waveState.mindfulApps.size)
                                        },
                                        accent = accent,
                                        onClick = { pickingMindfulApps = true },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    if (waveState.mindfulApps.isEmpty()) {
                                        Text(stringResource(R.string.mindful_apps_empty), color = MutedFrostText, fontSize = 13.sp)
                                    } else {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            waveState.mindfulApps.forEach { pkg ->
                                                val label = waveState.customNames[pkg]
                                                    ?: allApps.firstOrNull { it.packageName == pkg }?.label
                                                    ?: pkg
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(Color.White.copy(alpha = 0.05f))
                                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                                ) {
                                                    Text(label, color = primaryText, modifier = Modifier.weight(1f))
                                                    Switch(
                                                        checked = true,
                                                        onCheckedChange = {
                                                            HapticsEngine.stage1Snap(context)
                                                            WaveStateRepository.update(context) {
                                                                it.copy(mindfulApps = it.mindfulApps - pkg)
                                                            }
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                SettingsGroupCard(accent = accent) {
                                    SectionHeader(stringResource(R.string.hidden_apps_title), primaryText)
                                    VolnaGlassButton(
                                        text = if (waveState.hiddenApps.isEmpty()) {
                                                stringResource(R.string.choose_apps)
                                            } else {
                                                stringResource(R.string.chosen_change, waveState.hiddenApps.size)
                                            },
                                        accent = accent,
                                        onClick = {
                                            HapticsEngine.stage1Snap(context)
                                            pickingHiddenApps = true
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    if (waveState.hiddenApps.isEmpty()) {
                                        Text(stringResource(R.string.hidden_apps_empty), color = MutedFrostText, fontSize = 13.sp)
                                    } else {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            waveState.hiddenApps.forEach { pkg ->
                                                val label = waveState.customNames[pkg]
                                                    ?: allApps.firstOrNull { it.packageName == pkg }?.label
                                                    ?: pkg
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(Color.White.copy(alpha = 0.05f))
                                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                                ) {
                                                    Text(label, color = primaryText, modifier = Modifier.weight(1f))
                                                    Text(
                                                        text = stringResource(R.string.unhide_app),
                                                        color = accent,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        modifier = Modifier.clickable {
                                                            HapticsEngine.stage1Snap(context)
                                                            WaveStateRepository.update(context) {
                                                                it.copy(hiddenApps = it.hiddenApps - pkg)
                                                            }
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                SettingsGroupCard(accent = accent) {
                                    SectionHeader(stringResource(R.string.notif_detox_dialog_title), primaryText)
                                    SettingToggleRow(
                                        label = stringResource(R.string.notif_detox_toggle_show_panel),
                                        checked = waveState.showHomeNotificationsPanel,
                                        primaryText = primaryText,
                                    ) { enabled ->
                                        WaveStateRepository.update(context) { it.copy(showHomeNotificationsPanel = enabled) }
                                    }
                                    SettingToggleRow(
                                        label = stringResource(R.string.spam_shield_master_toggle),
                                        checked = waveState.spamShieldEnabled,
                                        primaryText = primaryText,
                                    ) { enabled ->
                                        WaveStateRepository.update(context) { it.copy(spamShieldEnabled = enabled) }
                                    }
                                    if (waveState.showHomeNotificationsPanel) {
                                        SettingToggleRow(
                                            label = stringResource(R.string.notif_detox_toggle_calm_digest),
                                            checked = waveState.calmOverloadDigestEnabled,
                                            primaryText = primaryText,
                                        ) { enabled ->
                                            WaveStateRepository.update(context) { it.copy(calmOverloadDigestEnabled = enabled) }
                                        }
                                    }
                                    if (waveState.appSpamFilterModes.isNotEmpty() ||
                                        waveState.allowedSpamTypeRules.isNotEmpty() ||
                                        waveState.forcedSpamTypeRules.isNotEmpty()
                                    ) {
                                        Spacer(Modifier.height(6.dp))
                                        SectionHeader(stringResource(R.string.spam_rules_section_apps), primaryText)
                                        val ruleApps = remember(
                                            waveState.appSpamFilterModes,
                                            waveState.allowedSpamTypeRules,
                                            waveState.forcedSpamTypeRules,
                                        ) {
                                            buildSet {
                                                addAll(waveState.appSpamFilterModes.keys)
                                                waveState.allowedSpamTypeRules.forEach { add(it.substringBefore('|')) }
                                                waveState.forcedSpamTypeRules.forEach { add(it.substringBefore('|')) }
                                            }.filter { it.isNotBlank() }.sorted()
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            ruleApps.forEach { pkg ->
                                                val appName = waveState.customNames[pkg]
                                                    ?: allApps.firstOrNull { it.packageName == pkg }?.label
                                                    ?: pkg
                                                Column(
                                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(Color.White.copy(alpha = 0.05f))
                                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.fillMaxWidth(),
                                                    ) {
                                                        Text(
                                                            text = appName,
                                                            color = primaryText,
                                                            fontWeight = FontWeight.SemiBold,
                                                            modifier = Modifier.weight(1f),
                                                        )
                                                        Text(
                                                            text = stringResource(R.string.spam_rule_reset_chip),
                                                            color = accent,
                                                            fontSize = 12.5.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            modifier = Modifier.clickable {
                                                                HapticsEngine.stage1Snap(context)
                                                                WaveStateRepository.update(context) { st ->
                                                                    val pref = "$pkg|"
                                                                    st.copy(
                                                                        appSpamFilterModes = st.appSpamFilterModes - pkg,
                                                                        allowedSpamTypeRules = st.allowedSpamTypeRules.filterNot { it.startsWith(pref) }.toSet(),
                                                                        forcedSpamTypeRules = st.forcedSpamTypeRules.filterNot { it.startsWith(pref) }.toSet(),
                                                                    )
                                                                }
                                                            },
                                                        )
                                                    }
                                                    VolnaAppSpamModeSelector(
                                                        packageName = pkg,
                                                        waveState = waveState,
                                                        accent = accent,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    VolnaGlassButton(
                                        text = stringResource(R.string.spam_reset_learning_btn),
                                        accent = accent,
                                        tone = VolnaButtonTone.Neutral,
                                        onClick = {
                                            HapticsEngine.stage1Snap(context)
                                            WaveStateRepository.update(context) { st ->
                                                studio.alot.volna.launcher.core.VolnaSpamShieldEngine.applyResetLearnedWeights(st)
                                            }
                                            Toast.makeText(context, R.string.spam_reset_learning_toast, Toast.LENGTH_SHORT).show()
                                        },
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    SectionHeader(stringResource(R.string.muted_bottom_notifs_title), primaryText)
                                    if (waveState.mutedBottomNotificationPackages.isEmpty() && waveState.mutedNotificationChannels.isEmpty()) {
                                        Text(stringResource(R.string.muted_bottom_notifs_empty), color = MutedFrostText, fontSize = 13.sp)
                                    } else {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            waveState.mutedBottomNotificationPackages.forEach { pkg ->
                                                val label = waveState.customNames[pkg]
                                                    ?: allApps.firstOrNull { it.packageName == pkg }?.label
                                                    ?: pkg
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(Color.White.copy(alpha = 0.05f))
                                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                                ) {
                                                    Text(label, color = primaryText, modifier = Modifier.weight(1f))
                                                    Text(
                                                        text = stringResource(R.string.unhide_app),
                                                        color = accent,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        modifier = Modifier.clickable {
                                                            HapticsEngine.stage1Snap(context)
                                                            WaveStateRepository.update(context) {
                                                                it.copy(mutedBottomNotificationPackages = it.mutedBottomNotificationPackages - pkg)
                                                            }
                                                        },
                                                    )
                                                }
                                            }
                                            waveState.mutedNotificationChannels.forEach { chKey ->
                                                val pkg = chKey.substringBefore('|')
                                                val chId = chKey.substringAfter('|', "")
                                                val appName = waveState.customNames[pkg]
                                                    ?: allApps.firstOrNull { it.packageName == pkg }?.label
                                                    ?: pkg
                                                val display = if (chId.isNotBlank()) "$appName · $chId" else appName
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(Color.White.copy(alpha = 0.05f))
                                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                                ) {
                                                    Text(display, color = primaryText, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                                    Spacer(Modifier.width(8.dp))
                                                    Text(
                                                        text = stringResource(R.string.unhide_app),
                                                        color = accent,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        modifier = Modifier.clickable {
                                                            HapticsEngine.stage1Snap(context)
                                                            WaveStateRepository.update(context) {
                                                                it.copy(mutedNotificationChannels = it.mutedNotificationChannels - chKey)
                                                            }
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // =========================================================================
                            // CATEGORY 5: ДОСТУПЫ И БЭКАП (Permissions, Default Home, Backup & Reset)
                            // =========================================================================
                            5 -> {
                                SettingsGroupCard(accent = accent) {
                                    SectionHeader(stringResource(R.string.permissions_section), primaryText)
                                    VolnaGlassButton(
                                        text = stringResource(R.string.grant_mic_btn) +
                                            if (micGranted) " · ${stringResource(R.string.status_connected)}" else "",
                                        accent = accent,
                                        tone = if (micGranted) VolnaButtonTone.Connected else VolnaButtonTone.Tinted,
                                        onClick = {
                                            if (!micGranted) requestMic.launch(Manifest.permission.RECORD_AUDIO)
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    )

                                    VolnaGlassButton(
                                        text = stringResource(R.string.grant_notifications_btn) +
                                            if (notifAllowed) " · ${stringResource(R.string.status_connected)}" else "",
                                        accent = accent,
                                        tone = if (notifAllowed) VolnaButtonTone.Connected else VolnaButtonTone.Tinted,
                                        onClick = {
                                            LauncherNotificationHub.ensureComponentEnabled(context)
                                            if (!notifAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                localRestrictedGuide = RestrictedAccessTarget.NOTIFICATIONS
                                            } else {
                                                runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    )

                                    VolnaGlassButton(
                                        text = stringResource(R.string.grant_contacts_btn) +
                                            if (contactsGranted) " · ${stringResource(R.string.status_connected)}" else "",
                                        accent = accent,
                                        tone = if (contactsGranted) VolnaButtonTone.Connected else VolnaButtonTone.Tinted,
                                        onClick = {
                                            if (!contactsGranted) requestContacts.launch(Manifest.permission.READ_CONTACTS)
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    )

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        VolnaGlassButton(
                                            text = stringResource(R.string.change_home_app),
                                            accent = accent,
                                            tone = VolnaButtonTone.Neutral,
                                            onClick = {
                                                runCatching { context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) }
                                            },
                                            modifier = Modifier.weight(1f),
                                        )
                                        VolnaGlassButton(
                                            text = stringResource(R.string.wallpaper),
                                            accent = accent,
                                            tone = VolnaButtonTone.Neutral,
                                            onClick = {
                                                runCatching {
                                                    context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), null))
                                                }
                                            },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }

                                SettingsGroupCard(accent = accent) {
                                    SectionHeader(stringResource(R.string.backup), primaryText)
                                    VolnaGlassButton(
                                        text = stringResource(R.string.onb_replay_btn),
                                        accent = accent,
                                        onClick = onReplayOnboarding,
                                        modifier = Modifier.fillMaxWidth().testTag("replay-onboarding-btn"),
                                    )
                                    Text(stringResource(R.string.backup_note), color = MutedFrostText, fontSize = 12.sp)
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        VolnaGlassButton(
                                            text = stringResource(R.string.back_up),
                                            accent = accent,
                                            onClick = { exportBackup.launch("wave-launcher-backup.json") },
                                            modifier = Modifier.weight(1f).testTag("backup-save"),
                                        )
                                        VolnaGlassButton(
                                            text = stringResource(R.string.restore),
                                            accent = accent,
                                            tone = VolnaButtonTone.Neutral,
                                            onClick = { importBackup.launch(arrayOf("application/json", "text/plain", "*/*")) },
                                            modifier = Modifier.weight(1f).testTag("backup-restore"),
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    SectionHeader(stringResource(R.string.diag_section_title), primaryText)
                                    Text(stringResource(R.string.diag_section_note), color = MutedFrostText, fontSize = 12.sp)
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        VolnaGlassButton(
                                            text = stringResource(R.string.diag_save_txt_btn),
                                            accent = accent,
                                            tone = VolnaButtonTone.Tinted,
                                            onClick = {
                                                exportDiagnosticsTxt.launch(
                                                    studio.alot.volna.launcher.core.VolnaDiagnosticsExporter.suggestedFileName(),
                                                )
                                            },
                                            modifier = Modifier.weight(1f).testTag("diagnostics-save-txt"),
                                        )
                                        VolnaGlassButton(
                                            text = stringResource(R.string.diag_share_txt_btn),
                                            accent = accent,
                                            tone = VolnaButtonTone.Neutral,
                                            onClick = {
                                                studio.alot.volna.launcher.core.VolnaDiagnosticsExporter.shareDiagnosticsTxt(context)
                                            },
                                            modifier = Modifier.weight(1f).testTag("diagnostics-share-txt"),
                                        )
                                    }

                                    if (controls.hasPhoneChanges) {
                                        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                                        VolnaGlassButton(
                                            text = stringResource(R.string.undo_phone_changes),
                                            accent = accent,
                                            tone = VolnaButtonTone.Destructive,
                                            onClick = { controls.onResetSettings() },
                                            modifier = Modifier.fillMaxWidth().testTag("customize-reset"),
                                        )
                                    }
                                }
                            }

                            // =========================================================================
                            // CATEGORY 6: ПЛАГИНЫ (VolnaPluginContract v1 Ecosystem & SLA Monitor)
                            // =========================================================================
                            6 -> {
                                VolnaPluginsSettingsSection(
                                    waveState = waveState,
                                    accent = accent,
                                    primaryText = primaryText,
                                    onOpenWidgetPicker = {
                                        onDismiss()
                                        onAddWidgetToHome()
                                    },
                                )
                            }

                            // =========================================================================
                            // CATEGORY 7: О ПРОЕКТЕ (Alot Studio, GitHub, Zapomin.ai & Tour Replay)
                            // =========================================================================
                            7 -> {
                                AboutVolnaSettingsSection(
                                    accent = accent,
                                    primaryText = primaryText,
                                    onReplayOnboarding = onReplayOnboarding,
                                )
                            }
                        }

                        Spacer(Modifier.height(24.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsGroupCard(
    accent: Color,
    content: @Composable () -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .specularGlass(RoundedCornerShape(18.dp), accentTint = accent, fillAlpha = 0.56f, cornerRadiusDp = 18.dp)
            .padding(14.dp),
    ) {
        content()
    }
}

@Composable
private fun DesignerColorPresetPill(
    hex: String,
    label: String,
    selected: Boolean,
    accent: Color,
    primaryText: Color,
    onClick: () -> Unit,
) {
    val baseCol = remember(hex) { parseSwatchHex(hex) }
    val stops = remember(baseCol) { GeminiLivingHorizon.computeFixedDesignerStops(baseCol) }
    val shape = RoundedCornerShape(14.dp)
    val borderCol = if (selected) accent else primaryText.copy(alpha = 0.14f)
    val fillCol = if (selected) accent.copy(alpha = 0.16f) else primaryText.copy(alpha = 0.05f)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .clip(shape)
            .background(fillCol)
            .border(if (selected) 1.5.dp else 0.85.dp, borderCol, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 7.5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .then(
                    if (stops.isPureOled) {
                        Modifier.background(Color.Black)
                    } else {
                        Modifier.background(
                            Brush.linearGradient(listOf(stops.zenith, stops.base, stops.deep)),
                        )
                    },
                )
                .border(0.85.dp, primaryText.copy(alpha = 0.28f), CircleShape),
        )
        Text(
            text = label,
            color = primaryText,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorSwatchRow(
    colors: List<String>,
    selected: String,
    accent: Color,
    primaryText: Color,
    onSelect: (String) -> Unit,
) {
    val wallpaperName = stringResource(R.string.wallpaper)
    val isDark = LocalIsDarkTheme.current
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        colors.forEach { value ->
            val isSelected = value.equals(selected, ignoreCase = true)
            val displayColor = if (value == "wallpaper") {
                primaryText.copy(alpha = 0.12f)
            } else {
                resolveAdaptiveAccent(parseSwatchHex(value), isDarkSurface = isDark)
            }
            val outerRing = if (isSelected) accent else primaryText.copy(alpha = 0.18f)
            val checkColor = if (displayColor.luminance() > 0.45f) Color(0xFF0F172A) else Color.White
            Box(
                Modifier
                    .size(40.dp)
                    .border(if (isSelected) 2.5.dp else 1.dp, outerRing, CircleShape)
                    .padding(4.dp)
                    .background(displayColor, CircleShape)
                    .border(0.75.dp, primaryText.copy(alpha = 0.18f), CircleShape)
                    .clickable(onClickLabel = value) { onSelect(value) }
                    .semantics { contentDescription = if (value == "wallpaper") wallpaperName else value },
                contentAlignment = Alignment.Center,
            ) {
                if (value == "wallpaper") {
                    Text(stringResource(R.string.wallpaper_letter), color = primaryText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                } else if (isSelected) {
                    Text("✓", color = checkColor, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun UnifiedFavoritesPicker(
    apps: List<AppEntry>,
    customNames: Map<String, String>,
    initial: List<String>,
    primaryText: Color,
    accent: Color,
    title: String = stringResource(R.string.choose_apps),
    showOrderNumbers: Boolean = true,
    onDone: (List<String>) -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val fontFamily = studio.alot.volna.launcher.theme.LocalLauncherFontFamily.current
    val iconPx = remember(density) { with(density) { 28.dp.roundToPx() } }
    val rowSwapStepPx = remember(density) { with(density) { 48.dp.toPx() } }

    val availablePackages = remember(apps) {
        apps.mapTo(HashSet(apps.size)) { it.packageName }
    }
    var chosen by remember(availablePackages) {
        mutableStateOf(sanitizeAndOrderSelectedPackages(initial, availablePackages))
    }
    val latestChosenState by rememberUpdatedState(chosen)
    var draggingPkg by remember { mutableStateOf<String?>(null) }
    var dragResidualPx by remember { mutableFloatStateOf(0f) }
    var searchQuery by remember { mutableStateOf("") }
    BackHandler { onDone(sanitizeAndOrderSelectedPackages(chosen, availablePackages)) }

    val baseOrdered = remember(apps, customNames, initial, chosen, showOrderNumbers) {
        val byPackage = apps.distinctBy { it.packageName }
        val pinOrder = if (showOrderNumbers) chosen else sanitizeAndOrderSelectedPackages(initial, availablePackages)
        val pinIndex = HashMap<String, Int>(pinOrder.size)
        pinOrder.forEachIndexed { idx, pkg -> pinIndex[pkg] = idx }
        byPackage.filter { it.packageName in pinIndex }.sortedBy { pinIndex[it.packageName] ?: Int.MAX_VALUE } +
            byPackage.filter { it.packageName !in pinIndex }.sortedBy { (customNames[it.packageName] ?: it.label).lowercase() }
    }
    val preIndexed = remember(baseOrdered, customNames) {
        studio.alot.volna.launcher.core.RuEnSearchMatcher.preIndex(
            items = baseOrdered,
            originalLabel = { it.label },
            customLabel = { customNames[it.packageName] },
            packageName = { it.packageName },
        )
    }
    val filteredApps = remember(baseOrdered, preIndexed, searchQuery) {
        val clean = searchQuery.trim()
        if (clean.isEmpty()) {
            baseOrdered
        } else {
            studio.alot.volna.launcher.core.RuEnSearchMatcher.rankPreIndexed(preIndexed, clean).map { it.item }
        }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().testTag("favorites-picker")) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, color = primaryText, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                if (chosen.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.app_picker_selected_fmt, chosen.size),
                        color = accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    if (showOrderNumbers && chosen.size > 1 && searchQuery.isBlank()) {
                        Text(
                            text = stringResource(R.string.picker_reorder_hint),
                            color = MutedFrostText,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            VolnaDialogPrimaryButton(
                text = stringResource(R.string.done),
                accent = accent,
                onClick = { onDone(sanitizeAndOrderSelectedPackages(chosen, availablePackages)) },
            )
        }

        // Fast <0.2ms RU <-> EN Search Bar (supports wrong keyboard layout & transliteration!)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .height(44.dp)
                .specularGlass(RoundedCornerShape(22.dp), accentTint = accent, fillAlpha = 0.72f, cornerRadiusDp = 22.dp)
                .padding(horizontal = 14.dp),
        ) {
            studio.alot.volna.launcher.home.glass.SearchGlyph(size = 15.dp, color = accent)
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = stringResource(R.string.app_picker_search_hint),
                        color = MutedFrostText,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = primaryText,
                        fontSize = 14.5.sp,
                        fontFamily = fontFamily,
                    ),
                    cursorBrush = SolidColor(accent),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        imeAction = androidx.compose.ui.text.input.ImeAction.Search,
                    ),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                        onSearch = { focusManager.clearFocus() },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("app-picker-search"),
                )
            }
            if (searchQuery.isNotEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(primaryText.copy(alpha = 0.10f))
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            searchQuery = ""
                        },
                ) {
                    studio.alot.volna.launcher.home.glass.CloseGlyph(size = 9.dp, color = primaryText)
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        HorizontalDivider(color = primaryText.copy(alpha = 0.08f))

        if (filteredApps.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
            ) {
                Text(
                    text = stringResource(R.string.app_picker_no_results),
                    color = MutedFrostText,
                    fontSize = 14.sp,
                )
            }
        } else {
            LazyColumn(Modifier.weight(1f)) {
                items(filteredApps, key = { it.packageName }) { app ->
                    val position = chosen.indexOf(app.packageName)
                    val label = customNames[app.packageName]?.takeIf { it.isNotBlank() } ?: app.label
                    val bmp = studio.alot.volna.launcher.core.rememberAppIcon(app, iconPx)
                    val isSelected = position >= 0
                    val isDraggingThis = draggingPkg == app.packageName
                    val canReorderRow = showOrderNumbers && isSelected && chosen.size > 1 && searchQuery.isBlank()
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .zIndex(if (isDraggingThis) 4f else 0f)
                            .graphicsLayer {
                                if (isDraggingThis) {
                                    translationY = dragResidualPx.coerceIn(-rowSwapStepPx * 0.85f, rowSwapStepPx * 0.85f)
                                    scaleX = 1.018f
                                    scaleY = 1.018f
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                when {
                                    isDraggingThis -> accent.copy(alpha = 0.22f)
                                    isSelected -> accent.copy(alpha = 0.12f)
                                    else -> Color.Transparent
                                },
                            )
                            .then(
                                if (isSelected) {
                                    Modifier.border(
                                        width = if (isDraggingThis) 1.2.dp else 0.75.dp,
                                        color = if (isDraggingThis) accent else accent.copy(alpha = 0.30f),
                                        shape = RoundedCornerShape(14.dp),
                                    )
                                } else {
                                    Modifier
                                },
                            )
                            .clickable {
                                HapticsEngine.stage1Snap(context)
                                chosen = if (isSelected) chosen - app.packageName else (chosen + app.packageName).distinct()
                            }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        VolnaSelectBadge(
                            selected = isSelected,
                            accent = accent,
                            orderNumber = if (showOrderNumbers && isSelected) (position + 1) else null,
                        )
                        Spacer(Modifier.width(12.dp))
                        if (bmp != null) {
                            Image(
                                bitmap = bmp,
                                contentDescription = label,
                                modifier = Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)),
                            )
                            Spacer(Modifier.width(11.dp))
                        }
                        Text(
                            text = label,
                            color = primaryText,
                            fontSize = 14.5.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (canReorderRow) {
                            Spacer(Modifier.width(6.dp))
                            val canUp = position > 0
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(27.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(primaryText.copy(alpha = if (canUp) 0.08f else 0.03f))
                                    .clickable(enabled = canUp) {
                                        HapticsEngine.stage1Snap(context)
                                        chosen = moveItemInOrderedList(chosen, position, position - 1)
                                    }
                                    .testTag("picker-move-up-${app.packageName}"),
                            ) {
                                OrderArrowMicroGlyph(
                                    direction = -1,
                                    horizontal = false,
                                    size = 11.dp,
                                    color = if (canUp) accent else MutedFrostText.copy(alpha = 0.35f),
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                            val canDown = position < chosen.lastIndex
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(27.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(primaryText.copy(alpha = if (canDown) 0.08f else 0.03f))
                                    .clickable(enabled = canDown) {
                                        HapticsEngine.stage1Snap(context)
                                        chosen = moveItemInOrderedList(chosen, position, position + 1)
                                    }
                                    .testTag("picker-move-down-${app.packageName}"),
                            ) {
                                OrderArrowMicroGlyph(
                                    direction = 1,
                                    horizontal = false,
                                    size = 11.dp,
                                    color = if (canDown) accent else MutedFrostText.copy(alpha = 0.35f),
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(29.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .pointerInput(app.packageName, rowSwapStepPx) {
                                        detectVerticalDragGestures(
                                            onDragStart = {
                                                draggingPkg = app.packageName
                                                dragResidualPx = 0f
                                                HapticsEngine.swipeTensionTick(context)
                                            },
                                            onDragEnd = {
                                                draggingPkg = null
                                                dragResidualPx = 0f
                                            },
                                            onDragCancel = {
                                                draggingPkg = null
                                                dragResidualPx = 0f
                                            },
                                        ) { change, dragAmount ->
                                            change.consume()
                                            dragResidualPx += dragAmount
                                            while (kotlin.math.abs(dragResidualPx) >= rowSwapStepPx) {
                                                val step = if (dragResidualPx > 0f) 1 else -1
                                                val curList = latestChosenState
                                                val curIdx = curList.indexOf(app.packageName)
                                                val nextIdx = (curIdx + step).coerceIn(0, curList.lastIndex)
                                                if (curIdx >= 0 && nextIdx != curIdx) {
                                                    HapticsEngine.alphabetTick(context, nextIdx)
                                                    chosen = moveItemInOrderedList(curList, curIdx, nextIdx)
                                                    dragResidualPx -= step * rowSwapStepPx
                                                } else {
                                                    dragResidualPx = dragResidualPx.coerceIn(-rowSwapStepPx * 0.45f, rowSwapStepPx * 0.45f)
                                                    break
                                                }
                                            }
                                        }
                                    }
                                    .testTag("picker-drag-handle-${app.packageName}"),
                            ) {
                                DragHandleThreeBarsGlyph(size = 14.dp, color = accent.copy(alpha = 0.85f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, color: Color) {
    Text(title, color = color, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun SettingToggleRow(
    label: String,
    checked: Boolean,
    primaryText: Color,
    onChange: (Boolean) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, color = primaryText, fontSize = 14.sp, modifier = Modifier.weight(1f).padding(end = 12.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
