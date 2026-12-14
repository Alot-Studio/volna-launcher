package studio.alot.volna.launcher.widgets

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import studio.alot.volna.launcher.core.BluetoothAudioStateBridge
import studio.alot.volna.launcher.core.WidgetConfig
import studio.alot.volna.launcher.theme.adaptivePrimaryTextColor

/**
 * Phone battery percentage with a crisp vector Smartphone pictogram (plus charging bolt),
 * and automatic Bluetooth device battery display whenever a connected Bluetooth device reports battery.
 */
object BatteryWidget : LauncherWidget {
    override val type = "battery"

    @Composable
    override fun Content(config: WidgetConfig) {
        val context = LocalContext.current
        val primaryText = adaptivePrimaryTextColor()
        val accent = MaterialTheme.colorScheme.primary
        var percent by remember { mutableIntStateOf(-1) }
        var isCharging by remember { mutableStateOf(false) }

        val btDevice by BluetoothAudioStateBridge.connectedDevice.collectAsState()
        val btBattery by BluetoothAudioStateBridge.batteryDisplay.collectAsState()

        DisposableEffect(context) {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(c: Context, intent: Intent) {
                    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                    isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                        status == BatteryManager.BATTERY_STATUS_FULL
                    percent = if (level < 0) -1 else (level * 100 / scale).coerceIn(0, 100)
                }
            }
            ContextCompat.registerReceiver(
                context,
                receiver,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            onDispose { context.unregisterReceiver(receiver) }
        }

        if (percent >= 0) {
            val phoneTint = if (isCharging) accent else primaryText.copy(alpha = 0.82f)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    PhoneBatteryPictogram(
                        size = 15.dp,
                        color = phoneTint,
                        charging = isCharging,
                    )
                    Text(
                        text = if (isCharging) "$percent% ⚡" else "$percent%",
                        color = phoneTint,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                    )
                }

                if (btDevice != null && !btBattery.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        BluetoothHeadsetPictogram(
                            size = 14.dp,
                            color = accent,
                        )
                        Text(
                            text = btBattery!!,
                            color = primaryText.copy(alpha = 0.86f),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PhoneBatteryPictogram(
    size: Dp,
    color: Color,
    charging: Boolean,
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = 1.4.dp.toPx()
        val rectW = w * 0.62f
        val rectH = h * 0.90f
        val left = (w - rectW) * 0.5f
        val top = (h - rectH) * 0.5f
        drawRoundRect(
            color = color,
            topLeft = Offset(left, top),
            size = Size(rectW, rectH),
            cornerRadius = CornerRadius(2.4.dp.toPx()),
            style = Stroke(width = stroke),
        )
        // Top earpiece slit
        drawLine(
            color = color,
            start = Offset(w * 0.42f, top + stroke * 1.3f),
            end = Offset(w * 0.58f, top + stroke * 1.3f),
            strokeWidth = stroke * 0.8f,
            cap = StrokeCap.Round,
        )
        if (charging) {
            val bolt = Path().apply {
                moveTo(w * 0.53f, h * 0.30f)
                lineTo(w * 0.41f, h * 0.52f)
                lineTo(w * 0.52f, h * 0.52f)
                lineTo(w * 0.46f, h * 0.72f)
            }
            drawPath(bolt, color = color, style = Stroke(width = stroke * 0.85f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        } else {
            // Subtle home bar dot at bottom of phone
            drawCircle(
                color = color,
                radius = stroke * 0.55f,
                center = Offset(w * 0.5f, top + rectH - stroke * 1.4f),
            )
        }
    }
}

@Composable
private fun BluetoothHeadsetPictogram(
    size: Dp,
    color: Color,
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = 1.4.dp.toPx()
        drawArc(
            color = color,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.14f, h * 0.14f),
            size = Size(w * 0.72f, h * 0.64f),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.10f, h * 0.48f),
            size = Size(w * 0.20f, h * 0.36f),
            cornerRadius = CornerRadius(1.8.dp.toPx()),
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.70f, h * 0.48f),
            size = Size(w * 0.20f, h * 0.36f),
            cornerRadius = CornerRadius(1.8.dp.toPx()),
        )
    }
}
