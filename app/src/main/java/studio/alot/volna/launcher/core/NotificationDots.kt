package studio.alot.volna.launcher.core

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Notification dots: which apps have notifications, so their icons can show a corner ribbon badge.
 *
 * Android only tells a launcher about notifications if the person allows it in Settings > Notification access, which
 * also lets it read what they say. This keeps nothing but the package names, in memory. The service is off in the
 * manifest and only turned on when launcher.json asks for dots, so without them the launcher isn't even listed there.
 */
object NotificationDots {
    private val _packages = MutableStateFlow<Set<String>>(emptySet())
    private val _connected = MutableStateFlow(false)

    /** Packages with at least one notification that may show a badge. */
    val packages: StateFlow<Set<String>> = _packages

    /** Whether Android is telling the launcher about notifications now, which means the person allowed it. */
    val connected: StateFlow<Boolean> = _connected

    internal fun update(packages: Set<String>) { _packages.value = packages }
    internal fun setConnected(value: Boolean) {
        _connected.value = value
        if (!value) _packages.value = emptySet()
    }

    /** Turns the listening service on or off to match launcher.json. Turning it off also stops Android sending to it. */
    fun setEnabled(context: Context, enabled: Boolean) {
        val component = ComponentName(context, NotificationDotsService::class.java)
        val state = if (enabled) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        val pm = context.packageManager
        if (pm.getComponentEnabledSetting(component) != state) {
            pm.setComponentEnabledSetting(component, state, PackageManager.DONT_KILL_APP)
        }
        if (!enabled) setConnected(false)
    }

    /** Whether the person has allowed notification access in Settings. */
    fun allowed(context: Context): Boolean = context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context)
}

/** Which packages show a dot on this screen: empty unless launcher.json turns dots on. */
val LocalNotificationDots = staticCompositionLocalOf<Set<String>> { emptySet() }

/**
 * Unclipped Specular Glass Diagonal Corner Ribbon Badge (`VolnaCornerNotifRibbon`):
 * Concentrically hugs the icon's top-right rounded-square / squircle contour (`cornerRadius`)
 * with zero outer overhang and zero circle clipping, casting a subtle inner diagonal shadow
 * and a 45-degree specular glass highlight glint.
 */
@Composable
fun NotificationDot(
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    cornerRadius: Dp = 14.dp,
    tint: Color = MaterialTheme.colorScheme.primary,
    dimmed: Boolean = false,
) {
    val effectiveSpanDp = maxOf(size, cornerRadius + 6.dp)
    Canvas(modifier = modifier.size(effectiveSpanDp)) {
        val s = this.size.minDimension
        val r = cornerRadius.toPx().coerceIn(4.dp.toPx(), (s - 4.5.dp.toPx()).coerceAtLeast(4.dp.toPx()))
        val pad = 0.75.dp.toPx()
        val arcR = (r - pad).coerceAtLeast(2f)
        val cx = s - r
        val cy = r
        val lead = 1.4.dp.toPx().coerceAtMost((cx - 1.2.dp.toPx()).coerceAtLeast(0.5.dp.toPx()))
        val alphaMul = if (dimmed) 0.48f else 1f

        fun buildRibbonPath(dx: Float, dy: Float): Path = Path().apply {
            val topY = pad + dy
            val rightX = s - pad + dx
            val startX = lead + dx
            val endY = (s - lead) + dy
            moveTo(startX, topY)
            if (cx + dx > startX + 0.5f) {
                lineTo(cx + dx, topY)
            }
            arcTo(
                rect = Rect(
                    left = (cx + dx) - arcR,
                    top = topY,
                    right = rightX,
                    bottom = topY + 2f * arcR,
                ),
                startAngleDegrees = -90f,
                sweepAngleDegrees = 90f,
                forceMoveTo = false,
            )
            if (endY > cy + dy + 0.5f) {
                lineTo(rightX, endY)
            }
            close()
        }

        // 1. Subtle inward diagonal drop shadow onto the app icon surface for crisp separation on white icons
        val shadowOff = 0.95.dp.toPx()
        drawPath(
            path = buildRibbonPath(dx = -shadowOff, dy = shadowOff),
            color = Color.Black.copy(alpha = 0.36f * alphaMul),
        )

        // 2. Prismatic Specular Glass Diagonal Ribbon Fill
        val ribbonPath = buildRibbonPath(dx = 0f, dy = 0f)
        val topTint = lerp(tint, Color.White, 0.30f).copy(alpha = 0.97f * alphaMul)
        val midTint = tint.copy(alpha = 0.96f * alphaMul)
        val deepTint = lerp(tint, Color(0xFF0F172A), 0.16f).copy(alpha = 0.97f * alphaMul)
        drawPath(
            path = ribbonPath,
            brush = Brush.linearGradient(
                colors = listOf(topTint, midTint, deepTint),
                start = Offset(lead, pad),
                end = Offset(s - pad, s - lead),
            ),
        )

        // 3. Luminous Specular Glass Bevel Rim
        drawPath(
            path = ribbonPath,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.90f * alphaMul),
                    Color.White.copy(alpha = 0.55f * alphaMul),
                    Color.White.copy(alpha = 0.78f * alphaMul),
                ),
                start = Offset(s * 0.5f, 0f),
                end = Offset(s * 0.25f, s * 0.75f),
            ),
            style = Stroke(
                width = 0.95.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )

        // 4. 45-degree Inner Specular Light Glint Capsule along the corner spine
        val outerMidX = cx + arcR * 0.7071f
        val outerMidY = cy - arcR * 0.7071f
        val innerMidX = (lead + (s - pad)) * 0.5f
        val innerMidY = (pad + (s - lead)) * 0.5f
        val spineX = (outerMidX * 0.54f + innerMidX * 0.46f)
        val spineY = (outerMidY * 0.54f + innerMidY * 0.46f)
        val halfGlint = (s * 0.13f).coerceAtLeast(1.8.dp.toPx())
        drawLine(
            color = Color.White.copy(alpha = 0.86f * alphaMul),
            start = Offset(spineX - halfGlint, spineY - halfGlint),
            end = Offset(spineX + halfGlint, spineY + halfGlint),
            strokeWidth = 1.35.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

class NotificationDotsService : NotificationListenerService() {
    override fun onListenerConnected() {
        NotificationDots.setConnected(true)
        refresh()
    }

    override fun onListenerDisconnected() = NotificationDots.setConnected(false)

    override fun onNotificationPosted(sbn: StatusBarNotification?) = refresh()
    override fun onNotificationRemoved(sbn: StatusBarNotification?) = refresh()
    override fun onNotificationRankingUpdate(rankingMap: RankingMap?) = refresh()

    private fun refresh() {
        val active = runCatching { activeNotifications }.getOrNull() ?: return
        val ranking = currentRanking
        val packages = active.filter { sbn ->
            val r = Ranking()
            // Apps and people can turn dots off per channel; ongoing ones, like music playing, aren't news.
            (ranking == null || !ranking.getRanking(sbn.key, r) || r.canShowBadge()) && !sbn.isOngoing
        }.map { it.packageName }.toSet()
        NotificationDots.update(packages)
    }
}
