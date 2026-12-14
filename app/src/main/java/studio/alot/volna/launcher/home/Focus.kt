package studio.alot.volna.launcher.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import studio.alot.volna.launcher.R
import studio.alot.volna.launcher.core.AppEntry
import studio.alot.volna.launcher.core.rememberAppIcon
import studio.alot.volna.launcher.theme.LocalIsDarkTheme
import studio.alot.volna.launcher.theme.MutedFrostText
import studio.alot.volna.launcher.theme.VolnaButtonTone
import studio.alot.volna.launcher.theme.VolnaDialogPrimaryButton
import studio.alot.volna.launcher.theme.VolnaGlassButton
import studio.alot.volna.launcher.theme.VolnaGlassPillButton
import studio.alot.volna.launcher.theme.adaptiveIconJewelFrame
import studio.alot.volna.launcher.theme.adaptivePrimaryTextColor
import studio.alot.volna.launcher.theme.specularGlass

/** What the drawer says about apps the focus rules hide now, and how to show them anyway (null if it can't). */
data class FocusNote(val hiddenCount: Int, val until: String?, val onShowAnyway: (() -> Unit)?)

val LocalFocusNote = staticCompositionLocalOf<FocusNote?> { null }

/** "3 apps hidden until 18:00 · Show": hiding apps silently would make the phone seem broken. */
@Composable
fun HiddenAppsNote(color: Color, modifier: Modifier = Modifier) {
    val note = LocalFocusNote.current ?: return
    if (note.hiddenCount == 0) return
    Row(
        modifier = modifier.fillMaxWidth().testTag("focus-hidden-note"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            note.until?.let { pluralStringResource(R.plurals.focus_hidden_until, note.hiddenCount, note.hiddenCount, it) }
                ?: pluralStringResource(R.plurals.focus_hidden, note.hiddenCount, note.hiddenCount),
            color = color,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        note.onShowAnyway?.let { show ->
            VolnaGlassPillButton(
                text = stringResource(R.string.show),
                onClick = show,
                modifier = Modifier.testTag("focus-show-anyway"),
            )
        }
    }
}

/**
 * Mindful Specular Glass Pause Screen before a distracting app opens.
 */
@Composable
fun FocusPause(app: AppEntry, seconds: Int, onOpen: () -> Unit, onCancel: () -> Unit) {
    var left by remember(app) { mutableIntStateOf(seconds) }
    LaunchedEffect(app) {
        while (left > 0) {
            delay(1000)
            left--
        }
    }
    BackHandler(onBack = onCancel)
    val accent = MaterialTheme.colorScheme.primary
    val isDark = LocalIsDarkTheme.current
    val primaryText = adaptivePrimaryTextColor()
    val iconPx = with(LocalDensity.current) { 72.dp.roundToPx() }
    val icon = rememberAppIcon(app, iconPx)
    val cardShape = RoundedCornerShape(28.dp)

    Box(
        Modifier
            .fillMaxSize()
            .background(if (isDark) Color(0xD9050811) else Color(0xB81E293B))
            .pointerInput(Unit) { detectTapGestures { } }
            .padding(24.dp)
            .testTag("focus-pause"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .specularGlass(
                    shape = cardShape,
                    accentTint = accent,
                    fillAlpha = if (isDark) 0.94f else 0.97f,
                    cornerRadiusDp = 28.dp,
                )
                .border(
                    width = 1.15.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            accent.copy(alpha = 0.52f),
                            Color.White.copy(alpha = if (isDark) 0.22f else 0.80f),
                            accent.copy(alpha = 0.22f),
                        ),
                    ),
                    shape = cardShape,
                )
                .padding(horizontal = 24.dp, vertical = 28.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(80.dp)
                    .adaptiveIconJewelFrame(RoundedCornerShape(22.dp), accent),
            ) {
                icon?.let {
                    Image(
                        bitmap = it,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)),
                    )
                }
            }
            Text(
                text = stringResource(R.string.take_a_breath),
                color = primaryText,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Text(
                text = if (left > 0) stringResource(R.string.pause_countdown, app.label, left) else stringResource(R.string.pause_ready, app.label),
                color = MutedFrostText,
                textAlign = TextAlign.Center,
                fontSize = 15.sp,
                lineHeight = 21.sp,
            )
            Spacer(Modifier.height(4.dp))
            VolnaDialogPrimaryButton(
                text = stringResource(R.string.not_now),
                accent = accent,
                onClick = onCancel,
                modifier = Modifier.fillMaxWidth().testTag("focus-not-now"),
            )
            VolnaGlassButton(
                text = stringResource(R.string.open_app, app.label),
                accent = accent,
                tone = VolnaButtonTone.Neutral,
                enabled = left == 0,
                onClick = onOpen,
                modifier = Modifier.fillMaxWidth().testTag("focus-open-anyway"),
            )
        }
    }
}
