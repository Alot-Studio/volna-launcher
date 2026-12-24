package studio.alot.volna.launcher.home.glass

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import studio.alot.volna.launcher.R
import studio.alot.volna.launcher.core.AppEntry
import studio.alot.volna.launcher.core.HapticsEngine
import studio.alot.volna.launcher.core.LauncherNotificationHub
import studio.alot.volna.launcher.core.LocalNotificationDots
import studio.alot.volna.launcher.core.NotificationDot
import studio.alot.volna.launcher.core.SmartCategory
import studio.alot.volna.launcher.core.WaveStateRepository
import studio.alot.volna.launcher.core.openApp
import studio.alot.volna.launcher.core.rememberAppIcon
import studio.alot.volna.launcher.home.wave.waveSpring
import studio.alot.volna.launcher.theme.LocalLauncherFontFamily
import studio.alot.volna.launcher.theme.SoftSquareShape
import studio.alot.volna.launcher.theme.adaptiveIconJewelFrame
import studio.alot.volna.launcher.theme.adaptiveLabelShadow
import studio.alot.volna.launcher.theme.specularGlass

/** What every icon needs to know and report. */
class IconCallbacks(
    val wiggling: Boolean,
    val allowUninstall: Boolean,
    val onLongPress: (AppEntry, Rect) -> Unit,
    val onRemove: (AppEntry) -> Unit,
    val removeRemovesFromScreen: Boolean = false,
)

/** Just the icon image. Respects global icon packs & per-app Wave icon overrides! */
@Composable
fun GlassIconImage(app: AppEntry, size: Dp, modifier: Modifier = Modifier) {
    val sizePx = with(LocalDensity.current) { size.roundToPx() }
    val corner = (size * 0.30f).coerceIn(10.dp, 17.dp)
    val shape = RoundedCornerShape(corner)
    val icon = rememberAppIcon(app, sizePx, fullBleed = true)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .adaptiveIconJewelFrame(shape, MaterialTheme.colorScheme.primary),
    ) {
        icon?.let {
            Image(
                bitmap = it,
                contentDescription = app.label,
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

@Composable
private fun wiggleAngleBySeed(seed: String): Float {
    val period = 230 + seed.hashCode().mod(5) * 20
    val angle by rememberInfiniteTransition(label = "wiggle").animateFloat(
        initialValue = -2f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(period, easing = LinearEasing), RepeatMode.Reverse),
        label = "angle",
    )
    return angle
}

/**
 * A Glass home screen icon with 120Hz tactile spring press physics (`0.89f -> 1.0f`),
 * jewel frame pedestal, proportional badge sizing, and cell-safe non-colliding label bounds.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GlassIcon(
    app: AppEntry,
    callbacks: IconCallbacks,
    modifier: Modifier = Modifier,
    iconSize: Dp = 48.dp,
    maxLabelWidth: Dp = iconSize + 18.dp,
    showLabel: Boolean = true,
    labelColor: Color = LocalContentColor.current,
    gridManagedGestures: Boolean = false,
    onBoundsMeasured: ((Rect) -> Unit)? = null,
    onRemoveBadgeBoundsMeasured: ((Rect) -> Unit)? = null,
    onOpened: () -> Unit = {},
) {
    val context = LocalContext.current
    val waveState by WaveStateRepository.state.collectAsState()
    val notifsByPkg by LauncherNotificationHub.byPackage.collectAsState()
    val displayLabel = waveState.customNames[app.packageName]?.takeIf { it.isNotBlank() } ?: app.label
    val fontFamily = LocalLauncherFontFamily.current

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && !callbacks.wiggling) 0.89f else 1f,
        animationSpec = waveSpring(stiffness = 660f, dampingRatio = 0.70f),
        label = "glassIconPress",
    )
    var bounds by remember { mutableStateOf(Rect.Zero) }
    val angle = if (callbacks.wiggling) wiggleAngleBySeed(app.packageName) else 0f
    val hasDot = app.packageName in LocalNotificationDots.current || !notifsByPkg[app.packageName].isNullOrEmpty()
    val canShowRemoveBadge = callbacks.wiggling &&
        (callbacks.removeRemovesFromScreen || (callbacks.allowUninstall && !app.isSystem))

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .graphicsLayer {
                rotationZ = angle
                scaleX = pressScale
                scaleY = pressScale
            }
            .then(
                if (gridManagedGestures) {
                    Modifier
                } else {
                    Modifier.combinedClickable(
                        interactionSource = interaction,
                        indication = null,
                        onClickLabel = stringResource(R.string.open_app, displayLabel),
                        onClick = {
                            if (!callbacks.wiggling) {
                                HapticsEngine.stage1Snap(context)
                                openApp(context, app)
                                onOpened()
                            }
                        },
                        onLongClick = {
                            if (!callbacks.wiggling) {
                                HapticsEngine.stage1Snap(context)
                                callbacks.onLongPress(app, bounds)
                            }
                        },
                    )
                },
            ),
    ) {
        Box {
            GlassIconImage(
                app,
                iconSize,
                Modifier.onGloballyPositioned {
                    bounds = it.boundsInRoot()
                    onBoundsMeasured?.invoke(bounds)
                },
            )
            if (hasDot && !callbacks.wiggling) {
                val ribbonDp = (iconSize * 0.38f).coerceIn(19.dp, 23.dp)
                NotificationDot(
                    modifier = Modifier.align(Alignment.TopEnd).testTag("dot-${app.packageName}"),
                    size = ribbonDp,
                    cornerRadius = (iconSize * 0.25f).coerceIn(11.dp, 16.dp),
                )
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = canShowRemoveBadge,
                enter = scaleIn(waveSpring()),
                exit = scaleOut(waveSpring()),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset((-6).dp, (-6).dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(30.dp)
                        .onGloballyPositioned { onRemoveBadgeBoundsMeasured?.invoke(it.boundsInRoot()) }
                        .clip(CircleShape)
                        .clickable(
                            onClickLabel = if (callbacks.removeRemovesFromScreen) {
                                stringResource(R.string.glass_remove_shortcut_from_desktop)
                            } else {
                                stringResource(R.string.uninstall_app, displayLabel)
                            },
                        ) {
                            HapticsEngine.stage1Snap(context)
                            callbacks.onRemove(app)
                        },
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color(0xEE3A3D46))
                            .border(0.9.dp, Color.White.copy(alpha = 0.44f), CircleShape),
                    ) {
                        if (callbacks.removeRemovesFromScreen) {
                            CloseGlyph(size = 8.5.dp, color = Color.White)
                        } else {
                            Box(Modifier.size(width = 9.dp, height = 2.dp).background(Color.White))
                        }
                    }
                }
            }
        }
        if (showLabel) {
            Spacer(Modifier.height(4.dp))
            Text(
                displayLabel,
                modifier = Modifier.widthIn(max = maxLabelWidth),
                style = TextStyle(
                    color = labelColor,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = fontFamily,
                    textAlign = TextAlign.Center,
                    shadow = adaptiveLabelShadow(),
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Tactile Specular Glass Smart Folder / App Group Tile rendered right inside a desktop workspace grid slot:
 * - Displays a crisp 2×2 mini-icon jewel cluster tinted subtly by category accent.
 * - Shows aggregated notification dot when any app inside the folder has notifications.
 * - Supports 120Hz `waveSpring()` press physics, wiggle mode, and 1-tap removal from screen.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GlassDesktopFolderTile(
    folder: GlassFolderItem,
    resolvedApps: List<AppEntry>,
    wiggling: Boolean,
    iconSize: Dp,
    maxLabelWidth: Dp,
    showLabel: Boolean,
    accent: Color,
    slotWidthDp: Dp = iconSize,
    slotHeightDp: Dp = iconSize,
    pressedRootOffset: Offset? = null,
    pressedQuadrant: Int? = null,
    labelColor: Color = LocalContentColor.current,
    gridManagedGestures: Boolean = false,
    onOpenFolder: () -> Unit,
    onLongPressFolder: () -> Unit,
    onRemoveFolderFromScreen: () -> Unit,
    onBoundsMeasured: ((Rect) -> Unit)? = null,
    onHeroSlotBoundsMeasured: ((Int, Rect) -> Unit)? = null,
    onRemoveBadgeBoundsMeasured: ((Rect) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val fontFamily = LocalLauncherFontFamily.current
    val notifsByPkg by LauncherNotificationHub.byPackage.collectAsState()
    val dots = LocalNotificationDots.current

    val catTint = remember(folder.categoryId, accent) {
        SmartCategory.entries.firstOrNull { it.id == folder.categoryId }?.let { Color(it.accentArgb) } ?: accent
    }

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val isEnlargedRender = folder.enlarged && slotWidthDp > iconSize * 1.45f && slotHeightDp > iconSize * 1.35f

    val wholeTilePressScale by animateFloatAsState(
        targetValue = if ((pressed || (pressedRootOffset != null && !isEnlargedRender)) && !wiggling) 0.89f else 1f,
        animationSpec = waveSpring(stiffness = 660f, dampingRatio = 0.70f),
        label = "glassFolderPress",
    )
    val angle = if (wiggling) wiggleAngleBySeed(folder.id) * (if (isEnlargedRender) 0.55f else 1f) else 0f
    val hasNotif = remember(resolvedApps, notifsByPkg, dots) {
        resolvedApps.any { it.packageName in dots || !notifsByPkg[it.packageName].isNullOrEmpty() }
    }

    if (isEnlargedRender) {
        val labelReserve = if (showLabel) (14.dp + with(density) { 16.sp.toDp() }) else 6.dp
        val boxSide = minOf(slotWidthDp - 14.dp, slotHeightDp - labelReserve).coerceIn(92.dp, 194.dp)
        val innerPad = (boxSide * 0.082f).coerceIn(8.dp, 13.dp)
        val quadGap = (boxSide * 0.068f).coerceIn(6.dp, 11.dp)
        val heroSlotDp = ((boxSide - innerPad * 2 - quadGap) / 2f).coerceIn(32.dp, 72.dp)
        val heroPx = with(density) { heroSlotDp.roundToPx() }
        val portalMiniDp = ((heroSlotDp - 8.dp) / 2f).coerceAtLeast(12.dp)
        val portalMiniPx = with(density) { portalMiniDp.roundToPx() }
        val directLaunchLimit = if (resolvedApps.size <= 4) 4 else 3
        val localSlotBounds = remember(folder.id) { arrayOfNulls<Rect>(4) }
        val inflateHitPx = with(density) { 4.dp.toPx() }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = modifier
                .graphicsLayer {
                    rotationZ = angle
                    scaleX = wholeTilePressScale
                    scaleY = wholeTilePressScale
                }
                .testTag("glass-folder-${folder.id}"),
        ) {
            Box {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(boxSide)
                        .onGloballyPositioned { onBoundsMeasured?.invoke(it.boundsInRoot()) }
                        .specularGlass(
                            shape = RoundedCornerShape(26.dp),
                            accentTint = catTint,
                            fillAlpha = 0.56f,
                            cornerRadiusDp = 26.dp,
                        )
                        .padding(innerPad),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(quadGap)) {
                        listOf(0, 1, 2, 3).chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(quadGap)) {
                                pair.forEach { slotIdx ->
                                    val isSlotPressed = !wiggling && (
                                        pressedQuadrant == slotIdx ||
                                            (pressedQuadrant == null && pressedRootOffset != null &&
                                                localSlotBounds[slotIdx]?.inflate(inflateHitPx)?.contains(pressedRootOffset) == true)
                                        )
                                    val slotScale by animateFloatAsState(
                                        targetValue = if (isSlotPressed) 0.86f else 1f,
                                        animationSpec = waveSpring(stiffness = 720f, dampingRatio = 0.68f),
                                        label = "enlargedSlotPress_$slotIdx",
                                    )

                                    if (slotIdx < directLaunchLimit) {
                                        val heroApp = resolvedApps.getOrNull(slotIdx)
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(heroSlotDp)
                                                .onGloballyPositioned { coords ->
                                                    val r = coords.boundsInRoot()
                                                    localSlotBounds[slotIdx] = r
                                                    onHeroSlotBoundsMeasured?.invoke(slotIdx, r)
                                                }
                                                .graphicsLayer {
                                                    scaleX = slotScale
                                                    scaleY = slotScale
                                                }
                                                .then(
                                                    if (!gridManagedGestures && heroApp != null) {
                                                        Modifier.clickable {
                                                            HapticsEngine.stage1Snap(context)
                                                            openApp(context, heroApp)
                                                        }
                                                    } else {
                                                        Modifier
                                                    },
                                                ),
                                        ) {
                                            if (heroApp != null) {
                                                val bmp = rememberAppIcon(heroApp, heroPx)
                                                val heroCorner = (heroSlotDp * 0.27f).coerceIn(11.dp, 16.dp)
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .size(heroSlotDp)
                                                        .adaptiveIconJewelFrame(RoundedCornerShape(heroCorner), catTint),
                                                ) {
                                                    bmp?.let {
                                                        Image(
                                                            bitmap = it,
                                                            contentDescription = heroApp.label,
                                                            modifier = Modifier.matchParentSize(),
                                                        )
                                                    }
                                                }
                                                val appHasNotif = heroApp.packageName in dots ||
                                                    !notifsByPkg[heroApp.packageName].isNullOrEmpty()
                                                if (appHasNotif && !wiggling) {
                                                    NotificationDot(
                                                        modifier = Modifier.align(Alignment.TopEnd),
                                                        size = (heroSlotDp * 0.34f).coerceIn(15.dp, 20.dp),
                                                        cornerRadius = heroCorner,
                                                        tint = catTint,
                                                    )
                                                }
                                            } else {
                                                Box(
                                                    modifier = Modifier
                                                        .size(heroSlotDp * 0.86f)
                                                        .clip(RoundedCornerShape(13.dp))
                                                        .background(Color.White.copy(alpha = 0.05f)),
                                                )
                                            }
                                        }
                                    } else {
                                        // Slot 4: 2x2 Mini-Grid Portal opening the full folder overlay
                                        val tailApps = remember(resolvedApps) { resolvedApps.drop(3).take(4) }
                                        val tailHasNotif = remember(resolvedApps, notifsByPkg, dots) {
                                            resolvedApps.drop(3).any {
                                                it.packageName in dots || !notifsByPkg[it.packageName].isNullOrEmpty()
                                            }
                                        }
                                        val portalCorner = (heroSlotDp * 0.26f).coerceIn(11.dp, 15.dp)
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(heroSlotDp)
                                                .onGloballyPositioned { coords ->
                                                    val r = coords.boundsInRoot()
                                                    localSlotBounds[slotIdx] = r
                                                    onHeroSlotBoundsMeasured?.invoke(slotIdx, r)
                                                }
                                                .graphicsLayer {
                                                    scaleX = slotScale
                                                    scaleY = slotScale
                                                }
                                                .clip(RoundedCornerShape(portalCorner))
                                                .background(Color.White.copy(alpha = 0.09f))
                                                .border(0.75.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(portalCorner))
                                                .then(
                                                    if (!gridManagedGestures) {
                                                        Modifier.clickable {
                                                            HapticsEngine.stage1Snap(context)
                                                            onOpenFolder()
                                                        }
                                                    } else {
                                                        Modifier
                                                    },
                                                )
                                                .padding(3.dp),
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                listOf(0, 1, 2, 3).chunked(2).forEach { miniPair ->
                                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        miniPair.forEach { mIdx ->
                                                            val mApp = tailApps.getOrNull(mIdx)
                                                            Box(
                                                                contentAlignment = Alignment.Center,
                                                                modifier = Modifier.size(portalMiniDp),
                                                            ) {
                                                                if (mApp != null) {
                                                                    val mBmp = rememberAppIcon(mApp, portalMiniPx, fullBleed = true)
                                                                    mBmp?.let {
                                                                        Image(
                                                                            bitmap = it,
                                                                            contentDescription = null,
                                                                            modifier = Modifier
                                                                                .size(portalMiniDp)
                                                                                .clip(RoundedCornerShape(4.dp)),
                                                                        )
                                                                    }
                                                                } else {
                                                                    Box(
                                                                        modifier = Modifier
                                                                            .size(portalMiniDp * 0.72f)
                                                                            .clip(RoundedCornerShape(3.5.dp))
                                                                            .background(Color.White.copy(alpha = 0.06f)),
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            if (tailHasNotif && !wiggling) {
                                                NotificationDot(
                                                    modifier = Modifier.align(Alignment.TopEnd),
                                                    size = (heroSlotDp * 0.32f).coerceIn(14.dp, 18.dp),
                                                    cornerRadius = portalCorner,
                                                    tint = catTint,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = wiggling,
                    enter = scaleIn(waveSpring()),
                    exit = scaleOut(waveSpring()),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset((-6).dp, (-6).dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(32.dp)
                            .onGloballyPositioned { onRemoveBadgeBoundsMeasured?.invoke(it.boundsInRoot()) }
                            .clip(CircleShape)
                            .clickable {
                                HapticsEngine.stage1Snap(context)
                                onRemoveFolderFromScreen()
                            },
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(23.dp)
                                .clip(CircleShape)
                                .background(Color(0xEE3A3D46))
                                .border(0.9.dp, Color.White.copy(alpha = 0.44f), CircleShape),
                        ) {
                            CloseGlyph(size = 8.5.dp, color = Color.White)
                        }
                    }
                }
            }

            if (showLabel) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = folder.title,
                    modifier = Modifier.widthIn(max = (slotWidthDp - 12.dp).coerceAtLeast(maxLabelWidth)),
                    style = TextStyle(
                        color = labelColor,
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = fontFamily,
                        textAlign = TextAlign.Center,
                        shadow = adaptiveLabelShadow(),
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        return
    }

    val miniDp = ((iconSize - 12.dp) / 2).coerceAtLeast(13.dp)
    val miniPx = with(density) { miniDp.roundToPx() }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .graphicsLayer {
                rotationZ = angle
                scaleX = wholeTilePressScale
                scaleY = wholeTilePressScale
            }
            .then(
                if (gridManagedGestures) {
                    Modifier
                } else {
                    Modifier.combinedClickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = {
                            HapticsEngine.stage1Snap(context)
                            onOpenFolder()
                        },
                        onLongClick = {
                            if (!wiggling) {
                                HapticsEngine.stage1Snap(context)
                                onLongPressFolder()
                            }
                        },
                    )
                },
            )
            .testTag("glass-folder-${folder.id}"),
    ) {
        Box {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(iconSize)
                    .onGloballyPositioned { onBoundsMeasured?.invoke(it.boundsInRoot()) }
                    .specularGlass(
                        shape = RoundedCornerShape(15.dp),
                        accentTint = catTint,
                        fillAlpha = 0.56f,
                        cornerRadiusDp = 15.dp,
                    )
                    .padding(4.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.5.dp)) {
                    listOf(0, 1, 2, 3).chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(2.5.dp)) {
                            pair.forEach { slotIdx ->
                                val app = resolvedApps.getOrNull(slotIdx)
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.size(miniDp),
                                ) {
                                    if (app != null) {
                                        val bmp = rememberAppIcon(app, miniPx, fullBleed = true)
                                        bmp?.let {
                                            Image(
                                                bitmap = it,
                                                contentDescription = null,
                                                modifier = Modifier.size(miniDp).clip(RoundedCornerShape(4.5.dp)),
                                            )
                                        }
                                    } else {
                                        Box(
                                            Modifier
                                                .size(miniDp * 0.78f)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(Color.White.copy(alpha = 0.06f)),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (hasNotif && !wiggling) {
                val ribbonDp = (iconSize * 0.38f).coerceIn(19.dp, 23.dp)
                NotificationDot(
                    modifier = Modifier.align(Alignment.TopEnd),
                    size = ribbonDp,
                    cornerRadius = 15.dp,
                    tint = catTint,
                )
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = wiggling,
                enter = scaleIn(waveSpring()),
                exit = scaleOut(waveSpring()),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset((-6).dp, (-6).dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(30.dp)
                        .onGloballyPositioned { onRemoveBadgeBoundsMeasured?.invoke(it.boundsInRoot()) }
                        .clip(CircleShape)
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            onRemoveFolderFromScreen()
                        },
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color(0xEE3A3D46))
                            .border(0.9.dp, Color.White.copy(alpha = 0.44f), CircleShape),
                    ) {
                        CloseGlyph(size = 8.5.dp, color = Color.White)
                    }
                }
            }
        }

        if (showLabel) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = folder.title,
                modifier = Modifier.widthIn(max = maxLabelWidth),
                style = TextStyle(
                    color = labelColor,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = fontFamily,
                    textAlign = TextAlign.Center,
                    shadow = adaptiveLabelShadow(),
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
