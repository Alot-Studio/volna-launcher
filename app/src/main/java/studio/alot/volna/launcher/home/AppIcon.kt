package studio.alot.volna.launcher.home

import android.content.pm.ShortcutInfo
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import studio.alot.volna.launcher.R
import studio.alot.volna.launcher.core.AppEntry
import studio.alot.volna.launcher.core.HapticsEngine
import studio.alot.volna.launcher.core.LauncherNotificationHub
import studio.alot.volna.launcher.core.LocalNotificationDots
import studio.alot.volna.launcher.core.NotificationDot
import studio.alot.volna.launcher.core.Shortcuts
import studio.alot.volna.launcher.core.WaveStateRepository
import studio.alot.volna.launcher.core.openApp
import studio.alot.volna.launcher.core.openAppInfo
import studio.alot.volna.launcher.core.rememberAppIcon
import studio.alot.volna.launcher.core.uninstallApp
import studio.alot.volna.launcher.home.wave.waveSpring
import studio.alot.volna.launcher.theme.adaptiveIconJewelFrame
import studio.alot.volna.launcher.theme.adaptiveLabelShadow
import studio.alot.volna.launcher.theme.adaptivePrimaryTextColor

/**
 * Compact-mode app tile upgraded with 120Hz tactile spring press physics (`0.89f -> 1.0f`),
 * jewel frame pedestal, custom renamed labels, custom icon overrides, and crisp HapticsEngine snaps.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIcon(
    app: AppEntry,
    iconSize: Int,
    showLabel: Boolean,
    allowUninstall: Boolean,
    modifier: Modifier = Modifier,
    onLongPressApp: ((AppEntry) -> Unit)? = null,
    onOpened: () -> Unit = {},
) {
    val context = LocalContext.current
    val waveState by WaveStateRepository.state.collectAsState()
    val notifsByPkg by LauncherNotificationHub.byPackage.collectAsState()
    val displayLabel = waveState.customNames[app.packageName]?.takeIf { it.isNotBlank() } ?: app.label
    val primaryText = adaptivePrimaryTextColor()

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.89f else 1f,
        animationSpec = waveSpring(stiffness = 660f, dampingRatio = 0.70f),
        label = "compactIconPress",
    )

    var menuOpen by remember { mutableStateOf(false) }
    val sizePx = with(LocalDensity.current) { iconSize.dp.roundToPx() }
    val icon = rememberAppIcon(app, sizePx)
    val hasDot = app.packageName in LocalNotificationDots.current || !notifsByPkg[app.packageName].isNullOrEmpty()

    Box(modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .combinedClickable(
                    interactionSource = interaction,
                    indication = null,
                    onClickLabel = stringResource(R.string.open_app, displayLabel),
                    onLongClick = {
                        HapticsEngine.stage1Snap(context)
                        if (onLongPressApp != null) onLongPressApp(app) else menuOpen = true
                    },
                    onClick = {
                        HapticsEngine.stage1Snap(context)
                        openApp(context, app)
                        onOpened()
                    },
                )
                .padding(vertical = 6.dp, horizontal = 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            val tileSize = (iconSize + 2).dp
            val tileCorner = (tileSize * 0.30f).coerceIn(11.dp, 17.dp)
            Box(
                Modifier
                    .size(tileSize)
                    .adaptiveIconJewelFrame(RoundedCornerShape(tileCorner), MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                icon?.let {
                    Image(
                        it,
                        contentDescription = displayLabel,
                        modifier = Modifier.matchParentSize(),
                    )
                }
                if (hasDot) {
                    val ribbonDp = (tileSize * 0.38f).coerceIn(18.dp, 23.dp)
                    NotificationDot(
                        modifier = Modifier.align(Alignment.TopEnd).testTag("dot-${app.packageName}"),
                        size = ribbonDp,
                        cornerRadius = tileCorner,
                    )
                }
            }
            if (showLabel) {
                Text(
                    displayLabel,
                    color = primaryText,
                    fontSize = 11.5.sp,
                    lineHeight = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                    style = LocalTextStyle.current.copy(
                        lineHeight = 14.5.sp,
                        shadow = adaptiveLabelShadow(),
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
        val shortcuts by produceState(emptyList<ShortcutInfo>(), menuOpen) {
            if (menuOpen) value = withContext(Dispatchers.IO) { Shortcuts.forApp(context, app) }
        }
        if (menuOpen) {
            val accent = MaterialTheme.colorScheme.primary
            studio.alot.volna.launcher.theme.VolnaGlassDialog(
                onDismissRequest = { menuOpen = false },
                accent = accent,
                maxWidth = 400.dp,
            ) {
                studio.alot.volna.launcher.theme.VolnaDialogHeader(
                    title = displayLabel,
                    accent = accent,
                    onClose = { menuOpen = false },
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    shortcuts.forEachIndexed { idx, shortcut ->
                        studio.alot.volna.launcher.theme.VolnaGlassButton(
                            text = Shortcuts.label(shortcut),
                            accent = accent,
                            tone = if (idx == 0) studio.alot.volna.launcher.theme.VolnaButtonTone.Tinted else studio.alot.volna.launcher.theme.VolnaButtonTone.Neutral,
                            modifier = Modifier.fillMaxWidth().testTag("shortcut"),
                            onClick = {
                                menuOpen = false
                                Shortcuts.start(context, shortcut)
                            },
                        )
                    }
                    studio.alot.volna.launcher.theme.VolnaGlassButton(
                        text = stringResource(R.string.app_info),
                        accent = accent,
                        tone = studio.alot.volna.launcher.theme.VolnaButtonTone.Neutral,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            menuOpen = false
                            openAppInfo(context, app)
                        },
                    )
                    if (allowUninstall && !app.isSystem) {
                        studio.alot.volna.launcher.theme.VolnaGlassButton(
                            text = stringResource(R.string.uninstall_app_action),
                            accent = accent,
                            tone = studio.alot.volna.launcher.theme.VolnaButtonTone.Destructive,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                menuOpen = false
                                uninstallApp(context, app)
                            },
                        )
                    }
                }
            }
        }
    }
}
