package studio.alot.volna.launcher.home.wave

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import studio.alot.volna.launcher.R
import studio.alot.volna.launcher.core.CallActionRole
import studio.alot.volna.launcher.core.MediaFeedbackControl
import studio.alot.volna.launcher.theme.LocalIsDarkTheme
import studio.alot.volna.launcher.theme.MutedFrostText
import studio.alot.volna.launcher.theme.adaptivePrimaryTextColor

/** Universal 120Hz spring physics presets (`dampingRatio ~ 0.78f..0.84f`, `stiffness ~ 450f..600f`). */
fun <T> waveSpring(
    dampingRatio: Float = 0.80f,
    stiffness: Float = 520f,
): SpringSpec<T> = spring(dampingRatio = dampingRatio, stiffness = stiffness)

// Crisp custom geometric vector glyphs — zero emojis, zero icon-font bloat.

@Composable
fun PhoneVectorGlyph(size: Dp = 16.dp, color: Color = Color.White) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = this.size.minDimension * 0.11f
        val path = Path().apply {
            moveTo(w * 0.24f, h * 0.18f)
            lineTo(w * 0.38f, h * 0.18f)
            lineTo(w * 0.44f, h * 0.36f)
            lineTo(w * 0.34f, h * 0.46f)
            quadraticTo(w * 0.44f, h * 0.62f, w * 0.56f, h * 0.68f)
            lineTo(w * 0.66f, h * 0.58f)
            lineTo(w * 0.84f, h * 0.64f)
            lineTo(w * 0.84f, h * 0.78f)
            quadraticTo(w * 0.50f, h * 0.88f, w * 0.22f, h * 0.56f)
            quadraticTo(w * 0.14f, h * 0.36f, w * 0.24f, h * 0.18f)
        }
        drawPath(path, color, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun SmsVectorGlyph(size: Dp = 16.dp, color: Color = Color.White) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = s * 0.10f
        drawRoundRect(
            color = color,
            topLeft = Offset(s * 0.12f, s * 0.16f),
            size = Size(s * 0.76f, s * 0.56f),
            cornerRadius = CornerRadius(s * 0.14f),
            style = Stroke(sw),
        )
        drawLine(color, Offset(s * 0.28f, s * 0.38f), Offset(s * 0.72f, s * 0.38f), sw, StrokeCap.Round)
        drawLine(color, Offset(s * 0.28f, s * 0.54f), Offset(s * 0.56f, s * 0.54f), sw, StrokeCap.Round)
    }
}

@Composable
fun SendPlaneVectorGlyph(size: Dp = 15.dp, color: Color = Color.White) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = s * 0.10f
        val path = Path().apply {
            moveTo(s * 0.12f, s * 0.48f)
            lineTo(s * 0.86f, s * 0.16f)
            lineTo(s * 0.62f, s * 0.86f)
            lineTo(s * 0.46f, s * 0.56f)
            close()
        }
        drawPath(path, color, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun SparkleAiGlyph(size: Dp = 16.dp, color: Color = Color.White) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val c = s * 0.5f
        val path = Path().apply {
            moveTo(c, s * 0.08f)
            quadraticTo(c, c, s * 0.92f, c)
            quadraticTo(c, c, c, s * 0.92f)
            quadraticTo(c, c, s * 0.08f, c)
            quadraticTo(c, c, c, s * 0.08f)
            close()
        }
        drawPath(path, color, style = Stroke(s * 0.09f, join = StrokeJoin.Round))
    }
}

@Composable
fun ShieldPrivateGlyph(size: Dp = 15.dp, color: Color = Color.White) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = s * 0.10f
        val path = Path().apply {
            moveTo(s * 0.5f, s * 0.10f)
            lineTo(s * 0.84f, s * 0.24f)
            lineTo(s * 0.80f, s * 0.56f)
            quadraticTo(s * 0.68f, s * 0.80f, s * 0.5f, s * 0.90f)
            quadraticTo(s * 0.32f, s * 0.80f, s * 0.20f, s * 0.56f)
            lineTo(s * 0.16f, s * 0.24f)
            close()
        }
        drawPath(path, color, style = Stroke(sw, join = StrokeJoin.Round))
    }
}

@Composable
fun UserContactGlyph(size: Dp = 16.dp, color: Color = Color.White) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = s * 0.10f
        drawCircle(color, radius = s * 0.18f, center = Offset(s * 0.5f, s * 0.32f), style = Stroke(sw))
        drawArc(
            color = color,
            startAngle = 195f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(s * 0.18f, s * 0.54f),
            size = Size(s * 0.64f, s * 0.44f),
            style = Stroke(sw, cap = StrokeCap.Round),
        )
    }
}

@Composable
fun CheckVectorGlyph(size: Dp = 17.dp, color: Color = Color.White) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = s * 0.12f
        val path = Path().apply {
            moveTo(s * 0.18f, s * 0.52f)
            lineTo(s * 0.42f, s * 0.76f)
            lineTo(s * 0.84f, s * 0.26f)
        }
        drawPath(path, color, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun ClockSnoozeGlyph(size: Dp = 17.dp, color: Color = Color.White) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = s * 0.10f
        val c = Offset(s * 0.5f, s * 0.5f)
        drawCircle(color, radius = s * 0.38f, center = c, style = Stroke(sw))
        drawLine(color, c, Offset(s * 0.5f, s * 0.28f), sw, StrokeCap.Round)
        drawLine(color, c, Offset(s * 0.68f, s * 0.56f), sw, StrokeCap.Round)
    }
}

@Composable
fun PlayPauseVectorGlyph(isPlaying: Boolean, size: Dp = 18.dp, color: Color = Color.White) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        if (isPlaying) {
            val barW = s * 0.16f
            drawRoundRect(color, Offset(s * 0.24f, s * 0.20f), Size(barW, s * 0.60f), CornerRadius(barW / 2))
            drawRoundRect(color, Offset(s * 0.60f, s * 0.20f), Size(barW, s * 0.60f), CornerRadius(barW / 2))
        } else {
            val path = Path().apply {
                moveTo(s * 0.26f, s * 0.18f)
                lineTo(s * 0.82f, s * 0.50f)
                lineTo(s * 0.26f, s * 0.82f)
                close()
            }
            drawPath(path, color)
        }
    }
}

@Composable
fun SkipNextVectorGlyph(size: Dp = 17.dp, color: Color = Color.White) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val path = Path().apply {
            moveTo(s * 0.18f, s * 0.22f)
            lineTo(s * 0.64f, s * 0.50f)
            lineTo(s * 0.18f, s * 0.78f)
            close()
        }
        drawPath(path, color)
        drawRoundRect(color, Offset(s * 0.70f, s * 0.22f), Size(s * 0.12f, s * 0.56f), CornerRadius(s * 0.05f))
    }
}

@Composable
fun HeadphonesVectorGlyph(size: Dp = 17.dp, color: Color = Color.White) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = s * 0.11f
        drawArc(
            color = color,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(s * 0.16f, s * 0.16f),
            size = Size(s * 0.68f, s * 0.64f),
            style = Stroke(sw, cap = StrokeCap.Round),
        )
        drawRoundRect(color, Offset(s * 0.12f, s * 0.48f), Size(s * 0.18f, s * 0.34f), CornerRadius(s * 0.08f))
        drawRoundRect(color, Offset(s * 0.70f, s * 0.48f), Size(s * 0.18f, s * 0.34f), CornerRadius(s * 0.08f))
    }
}

@Composable
fun PinNoteVectorGlyph(size: Dp = 14.dp, color: Color = Color.White) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = s * 0.11f
        drawCircle(color, radius = s * 0.22f, center = Offset(s * 0.5f, s * 0.34f), style = Stroke(sw))
        drawLine(color, Offset(s * 0.5f, s * 0.56f), Offset(s * 0.5f, s * 0.90f), sw, StrokeCap.Round)
    }
}

@Composable
fun ChevronRightGlyph(size: Dp = 13.dp, color: Color = Color.White) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = s * 0.13f
        val path = Path().apply {
            moveTo(s * 0.34f, s * 0.20f)
            lineTo(s * 0.68f, s * 0.50f)
            lineTo(s * 0.34f, s * 0.80f)
        }
        drawPath(path, color, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun WidgetMiniGlyph(size: Dp = 13.dp, color: Color = Color.White) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = s * 0.10f
        drawRoundRect(color, Offset(s * 0.12f, s * 0.14f), Size(s * 0.32f, s * 0.32f), CornerRadius(s * 0.07f), style = Stroke(sw))
        drawRoundRect(color, Offset(s * 0.56f, s * 0.14f), Size(s * 0.32f, s * 0.32f), CornerRadius(s * 0.07f), style = Stroke(sw))
        drawRoundRect(color, Offset(s * 0.12f, s * 0.56f), Size(s * 0.76f, s * 0.30f), CornerRadius(s * 0.07f), style = Stroke(sw))
    }
}

@Composable
fun SlidersVectorGlyph(size: Dp = 17.dp, color: Color = Color.White) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = s * 0.10f
        drawLine(color, Offset(s * 0.14f, s * 0.28f), Offset(s * 0.86f, s * 0.28f), sw, StrokeCap.Round)
        drawCircle(color, radius = s * 0.11f, center = Offset(s * 0.36f, s * 0.28f))
        drawLine(color, Offset(s * 0.14f, s * 0.68f), Offset(s * 0.86f, s * 0.68f), sw, StrokeCap.Round)
        drawCircle(color, radius = s * 0.11f, center = Offset(s * 0.66f, s * 0.68f))
    }
}

@Composable
fun MicVectorGlyph(size: Dp = 17.dp, color: Color = Color.White) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = s * 0.105f
        drawRoundRect(
            color = color,
            topLeft = Offset(s * 0.35f, s * 0.12f),
            size = Size(s * 0.30f, s * 0.44f),
            cornerRadius = CornerRadius(s * 0.15f),
            style = Stroke(sw),
        )
        drawArc(
            color = color,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(s * 0.22f, s * 0.28f),
            size = Size(s * 0.56f, s * 0.44f),
            style = Stroke(sw, cap = StrokeCap.Round),
        )
        drawLine(color, Offset(s * 0.50f, s * 0.72f), Offset(s * 0.50f, s * 0.88f), sw, StrokeCap.Round)
        drawLine(color, Offset(s * 0.34f, s * 0.88f), Offset(s * 0.66f, s * 0.88f), sw, StrokeCap.Round)
    }
}

@Composable
fun StopSquareVectorGlyph(size: Dp = 15.dp, color: Color = Color.White) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        drawRoundRect(
            color = color,
            topLeft = Offset(s * 0.20f, s * 0.20f),
            size = Size(s * 0.60f, s * 0.60f),
            cornerRadius = CornerRadius(s * 0.14f),
        )
    }
}

@Composable
fun StoreBagVectorGlyph(size: Dp = 14.dp, color: Color = Color.White) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = s * 0.105f
        drawRoundRect(
            color = color,
            topLeft = Offset(s * 0.16f, s * 0.32f),
            size = Size(s * 0.68f, s * 0.56f),
            cornerRadius = CornerRadius(s * 0.12f),
            style = Stroke(sw),
        )
        drawArc(
            color = color,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(s * 0.32f, s * 0.14f),
            size = Size(s * 0.36f, s * 0.36f),
            style = Stroke(sw, cap = StrokeCap.Round),
        )
    }
}

@Composable
fun DownloadArrowVectorGlyph(size: Dp = 15.dp, color: Color = Color.White) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = s * 0.11f
        drawLine(color, Offset(s * 0.50f, s * 0.14f), Offset(s * 0.50f, s * 0.66f), sw, StrokeCap.Round)
        val arrow = Path().apply {
            moveTo(s * 0.28f, s * 0.46f)
            lineTo(s * 0.50f, s * 0.68f)
            lineTo(s * 0.72f, s * 0.46f)
        }
        drawPath(arrow, color, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawLine(color, Offset(s * 0.20f, s * 0.84f), Offset(s * 0.80f, s * 0.84f), sw, StrokeCap.Round)
    }
}

@Composable
fun MapPinVectorGlyph(size: Dp = 15.dp, color: Color = Color.White) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = s * 0.105f
        val pin = Path().apply {
            moveTo(s * 0.50f, s * 0.90f)
            quadraticTo(s * 0.18f, s * 0.56f, s * 0.18f, s * 0.38f)
            quadraticTo(s * 0.18f, s * 0.12f, s * 0.50f, s * 0.12f)
            quadraticTo(s * 0.82f, s * 0.12f, s * 0.82f, s * 0.38f)
            quadraticTo(s * 0.82f, s * 0.56f, s * 0.50f, s * 0.90f)
            close()
        }
        drawPath(pin, color, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(color, radius = s * 0.11f, center = Offset(s * 0.50f, s * 0.38f), style = Stroke(sw * 0.9f))
    }
}

@Composable
fun MapNavArrowVectorGlyph(size: Dp = 15.dp, color: Color = Color.White) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = s * 0.105f
        val arrow = Path().apply {
            moveTo(s * 0.50f, s * 0.12f)
            lineTo(s * 0.84f, s * 0.84f)
            lineTo(s * 0.50f, s * 0.68f)
            lineTo(s * 0.16f, s * 0.84f)
            close()
        }
        drawPath(arrow, color, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun MapCompassVectorGlyph(size: Dp = 15.dp, color: Color = Color.White) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = s * 0.10f
        drawCircle(color, radius = s * 0.38f, center = Offset(s * 0.50f, s * 0.50f), style = Stroke(sw))
        val needle = Path().apply {
            moveTo(s * 0.64f, s * 0.36f)
            lineTo(s * 0.55f, s * 0.55f)
            lineTo(s * 0.36f, s * 0.64f)
            lineTo(s * 0.45f, s * 0.45f)
            close()
        }
        drawPath(needle, color, style = Stroke(sw * 0.9f, join = StrokeJoin.Round))
    }
}

@Composable
fun MapLayersOsmVectorGlyph(size: Dp = 15.dp, color: Color = Color.White) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = s * 0.10f
        val top = Path().apply {
            moveTo(s * 0.50f, s * 0.16f)
            lineTo(s * 0.86f, s * 0.36f)
            lineTo(s * 0.50f, s * 0.56f)
            lineTo(s * 0.14f, s * 0.36f)
            close()
        }
        drawPath(top, color, style = Stroke(sw, join = StrokeJoin.Round))
        val bot = Path().apply {
            moveTo(s * 0.16f, s * 0.58f)
            lineTo(s * 0.50f, s * 0.78f)
            lineTo(s * 0.84f, s * 0.58f)
        }
        drawPath(bot, color, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun OpenExternalLinkGlyph(size: Dp = 15.dp, color: Color = Color.White) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = s * 0.11f
        val boxPath = Path().apply {
            moveTo(s * 0.46f, s * 0.22f)
            lineTo(s * 0.22f, s * 0.22f)
            quadraticTo(s * 0.14f, s * 0.22f, s * 0.14f, s * 0.30f)
            lineTo(s * 0.14f, s * 0.78f)
            quadraticTo(s * 0.14f, s * 0.86f, s * 0.22f, s * 0.86f)
            lineTo(s * 0.70f, s * 0.86f)
            quadraticTo(s * 0.78f, s * 0.86f, s * 0.78f, s * 0.78f)
            lineTo(s * 0.78f, s * 0.54f)
        }
        drawPath(boxPath, color, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawLine(
            color = color,
            start = Offset(s * 0.44f, s * 0.56f),
            end = Offset(s * 0.86f, s * 0.14f),
            strokeWidth = sw,
            cap = StrokeCap.Round,
        )
        val arrowHead = Path().apply {
            moveTo(s * 0.60f, s * 0.14f)
            lineTo(s * 0.86f, s * 0.14f)
            lineTo(s * 0.86f, s * 0.40f)
        }
        drawPath(arrowHead, color, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}


@Composable
fun CalendarVectorGlyph(size: Dp = 16.dp, color: Color = Color.White) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = s * 0.105f
        drawRoundRect(
            color = color,
            topLeft = Offset(s * 0.14f, s * 0.22f),
            size = Size(s * 0.72f, s * 0.64f),
            cornerRadius = CornerRadius(s * 0.16f, s * 0.16f),
            style = Stroke(width = sw),
        )
        drawLine(
            color = color,
            start = Offset(s * 0.16f, s * 0.42f),
            end = Offset(s * 0.84f, s * 0.42f),
            strokeWidth = sw * 0.9f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(s * 0.34f, s * 0.12f),
            end = Offset(s * 0.34f, s * 0.28f),
            strokeWidth = sw,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(s * 0.66f, s * 0.12f),
            end = Offset(s * 0.66f, s * 0.28f),
            strokeWidth = sw,
            cap = StrokeCap.Round,
        )
        drawCircle(
            color = color,
            radius = s * 0.075f,
            center = Offset(s * 0.36f, s * 0.62f),
        )
        drawLine(
            color = color,
            start = Offset(s * 0.50f, s * 0.62f),
            end = Offset(s * 0.70f, s * 0.62f),
            strokeWidth = sw * 0.95f,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun VideoCallVectorGlyph(size: Dp = 14.dp, color: Color = Color.White) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = s * 0.11f
        drawRoundRect(
            color = color,
            topLeft = Offset(s * 0.10f, s * 0.26f),
            size = Size(s * 0.52f, s * 0.48f),
            cornerRadius = CornerRadius(s * 0.13f, s * 0.13f),
            style = Stroke(width = sw),
        )
        val lens = Path().apply {
            moveTo(s * 0.64f, s * 0.42f)
            lineTo(s * 0.88f, s * 0.28f)
            lineTo(s * 0.88f, s * 0.72f)
            lineTo(s * 0.64f, s * 0.58f)
            close()
        }
        drawPath(lens, color = color, style = Stroke(width = sw, join = StrokeJoin.Round))
    }
}

private fun buildSymmetricHeartPath(s: Float): Path = Path().apply {
    moveTo(s * 0.50f, s * 0.85f)
    cubicTo(s * 0.14f, s * 0.62f, s * 0.08f, s * 0.34f, s * 0.27f, s * 0.20f)
    cubicTo(s * 0.38f, s * 0.12f, s * 0.47f, s * 0.20f, s * 0.50f, s * 0.29f)
    cubicTo(s * 0.53f, s * 0.20f, s * 0.62f, s * 0.12f, s * 0.73f, s * 0.20f)
    cubicTo(s * 0.92f, s * 0.34f, s * 0.86f, s * 0.62f, s * 0.50f, s * 0.85f)
    close()
}

@Composable
fun MusicHeartVectorGlyph(
    filled: Boolean,
    size: Dp = 14.5.dp,
    color: Color = Color.White,
) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = (s * 0.112f).coerceAtLeast(1.35f)
        val heart = buildSymmetricHeartPath(s)
        if (filled) {
            drawPath(path = heart, color = color, style = Fill)
        } else {
            drawPath(
                path = heart,
                color = color,
                style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

@Composable
fun MusicDislikeVectorGlyph(
    active: Boolean,
    size: Dp = 14.5.dp,
    color: Color = Color.White,
) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = (s * 0.108f).coerceAtLeast(1.3f)
        val heart = buildSymmetricHeartPath(s)
        val gapCorridor = Path().apply {
            val d = sw * 1.05f
            moveTo(s * 0.16f + d, s * 0.16f - d)
            lineTo(s * 0.86f + d, s * 0.86f - d)
            lineTo(s * 0.86f - d, s * 0.86f + d)
            lineTo(s * 0.16f - d, s * 0.16f + d)
            close()
        }
        clipPath(gapCorridor, clipOp = ClipOp.Difference) {
            if (active) {
                drawPath(path = heart, color = color.copy(alpha = 0.28f), style = Fill)
            }
            drawPath(
                path = heart,
                color = color,
                style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
        drawLine(
            color = color,
            start = Offset(s * 0.18f, s * 0.18f),
            end = Offset(s * 0.84f, s * 0.84f),
            strokeWidth = sw * 1.05f,
            cap = StrokeCap.Round,
        )
    }
}

/**
 * Compact, matte frosted feedback control cluster for Music Player Widgets:
 * - Renders nothing when the active player exposes neither Like nor Dislike.
 * - Renders a single tactile matte circle when only 1 control is exposed (e.g. Heart-only players).
 * - Renders a sleek paired split-capsule `[ ⊘ | ♥ ]` when both Dislike & Like are exposed
 *   (Yandex Music, YouTube Music, Spotify), preserving generous track-title readability.
 */
@Composable
fun MediaFeedbackControlsCluster(
    likeControl: MediaFeedbackControl?,
    dislikeControl: MediaFeedbackControl?,
    onLikeClick: () -> Unit,
    onDislikeClick: () -> Unit,
    buttonHeight: Dp = 32.dp,
    modifier: Modifier = Modifier,
) {
    if (likeControl == null && dislikeControl == null) return

    val isDark = LocalIsDarkTheme.current
    val primaryText = adaptivePrimaryTextColor()
    val scope = rememberCoroutineScope()

    val likeHeartColor = Color(0xFFFF4D6D)
    val dislikeActiveColor = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
    val inactiveGlyphColor = MutedFrostText

    val likePop = remember { Animatable(1f) }
    val dislikePop = remember { Animatable(1f) }
    var prevLiked by remember { mutableStateOf(likeControl?.isActive == true) }
    var prevDisliked by remember { mutableStateOf(dislikeControl?.isActive == true) }

    LaunchedEffect(likeControl?.isActive) {
        val nowLiked = likeControl?.isActive == true
        if (nowLiked != prevLiked) {
            prevLiked = nowLiked
            if (nowLiked) {
                likePop.snapTo(1.26f)
                likePop.animateTo(1f, waveSpring(dampingRatio = 0.54f, stiffness = 540f))
            }
        }
    }
    LaunchedEffect(dislikeControl?.isActive) {
        val nowDisliked = dislikeControl?.isActive == true
        if (nowDisliked != prevDisliked) {
            prevDisliked = nowDisliked
            if (nowDisliked) {
                dislikePop.snapTo(1.22f)
                dislikePop.animateTo(1f, waveSpring(dampingRatio = 0.58f, stiffness = 540f))
            }
        }
    }

    val glyphSize = (buttonHeight * 0.46f).coerceIn(12.dp, 15.5.dp)

    if (likeControl != null && dislikeControl != null) {
        val halfWidth = (buttonHeight * 0.94f).coerceAtLeast(25.dp)
        val capsuleShape = RoundedCornerShape(50)
        val borderTint = when {
            likeControl.isActive -> likeHeartColor.copy(alpha = 0.36f)
            dislikeControl.isActive -> dislikeActiveColor.copy(alpha = 0.36f)
            else -> primaryText.copy(alpha = if (isDark) 0.13f else 0.11f)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = modifier
                .height(buttonHeight)
                .clip(capsuleShape)
                .background(primaryText.copy(alpha = if (isDark) 0.065f else 0.05f), capsuleShape)
                .border(0.75.dp, borderTint, capsuleShape)
                .testTag("media-feedback-split-pill"),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .width(halfWidth)
                    .fillMaxHeight()
                    .background(
                        if (dislikeControl.isActive) {
                            dislikeActiveColor.copy(alpha = if (isDark) 0.20f else 0.14f)
                        } else {
                            Color.Transparent
                        },
                    )
                    .clickable(
                        onClickLabel = dislikeControl.label.ifBlank { stringResource(R.string.media_feedback_dislike_cd) },
                    ) {
                        scope.launch {
                            dislikePop.snapTo(0.86f)
                            dislikePop.animateTo(1f, waveSpring(dampingRatio = 0.58f, stiffness = 560f))
                        }
                        onDislikeClick()
                    }
                    .testTag("media-dislike-btn"),
            ) {
                Box(
                    Modifier.graphicsLayer {
                        scaleX = dislikePop.value
                        scaleY = dislikePop.value
                    },
                ) {
                    MusicDislikeVectorGlyph(
                        active = dislikeControl.isActive,
                        size = glyphSize,
                        color = if (dislikeControl.isActive) dislikeActiveColor else inactiveGlyphColor,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .width(0.75.dp)
                    .height(buttonHeight * 0.48f)
                    .background(primaryText.copy(alpha = if (isDark) 0.13f else 0.10f)),
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .width(halfWidth)
                    .fillMaxHeight()
                    .background(
                        if (likeControl.isActive) {
                            likeHeartColor.copy(alpha = if (isDark) 0.20f else 0.15f)
                        } else {
                            Color.Transparent
                        },
                    )
                    .clickable(
                        onClickLabel = likeControl.label.ifBlank { stringResource(R.string.media_feedback_like_cd) },
                    ) {
                        scope.launch {
                            likePop.snapTo(1.26f)
                            likePop.animateTo(1f, waveSpring(dampingRatio = 0.54f, stiffness = 540f))
                        }
                        onLikeClick()
                    }
                    .testTag("media-like-btn"),
            ) {
                Box(
                    Modifier.graphicsLayer {
                        scaleX = likePop.value
                        scaleY = likePop.value
                    },
                ) {
                    MusicHeartVectorGlyph(
                        filled = likeControl.isActive,
                        size = glyphSize,
                        color = if (likeControl.isActive) likeHeartColor else inactiveGlyphColor,
                    )
                }
            }
        }
    } else if (likeControl != null) {
        val active = likeControl.isActive
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .size(buttonHeight)
                .clip(CircleShape)
                .background(
                    if (active) {
                        likeHeartColor.copy(alpha = if (isDark) 0.20f else 0.14f)
                    } else {
                        primaryText.copy(alpha = if (isDark) 0.065f else 0.05f)
                    },
                )
                .border(
                    width = 0.75.dp,
                    color = if (active) likeHeartColor.copy(alpha = 0.42f) else primaryText.copy(alpha = 0.12f),
                    shape = CircleShape,
                )
                .clickable(
                    onClickLabel = likeControl.label.ifBlank { stringResource(R.string.media_feedback_like_cd) },
                ) {
                    scope.launch {
                        likePop.snapTo(1.26f)
                        likePop.animateTo(1f, waveSpring(dampingRatio = 0.54f, stiffness = 540f))
                    }
                    onLikeClick()
                }
                .testTag("media-like-btn"),
        ) {
            Box(
                Modifier.graphicsLayer {
                    scaleX = likePop.value
                    scaleY = likePop.value
                },
            ) {
                MusicHeartVectorGlyph(
                    filled = active,
                    size = glyphSize,
                    color = if (active) likeHeartColor else inactiveGlyphColor,
                )
            }
        }
    } else if (dislikeControl != null) {
        val active = dislikeControl.isActive
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .size(buttonHeight)
                .clip(CircleShape)
                .background(
                    if (active) {
                        dislikeActiveColor.copy(alpha = if (isDark) 0.20f else 0.14f)
                    } else {
                        primaryText.copy(alpha = if (isDark) 0.065f else 0.05f)
                    },
                )
                .border(
                    width = 0.75.dp,
                    color = if (active) dislikeActiveColor.copy(alpha = 0.42f) else primaryText.copy(alpha = 0.12f),
                    shape = CircleShape,
                )
                .clickable(
                    onClickLabel = dislikeControl.label.ifBlank { stringResource(R.string.media_feedback_dislike_cd) },
                ) {
                    scope.launch {
                        dislikePop.snapTo(0.86f)
                        dislikePop.animateTo(1f, waveSpring(dampingRatio = 0.58f, stiffness = 560f))
                    }
                    onDislikeClick()
                }
                .testTag("media-dislike-btn"),
        ) {
            Box(
                Modifier.graphicsLayer {
                    scaleX = dislikePop.value
                    scaleY = dislikePop.value
                },
            ) {
                MusicDislikeVectorGlyph(
                    active = active,
                    size = glyphSize,
                    color = if (active) dislikeActiveColor else inactiveGlyphColor,
                )
            }
        }
    }
}

@Composable
fun CallActionVectorGlyph(
    role: CallActionRole,
    isActiveToggle: Boolean = false,
    isVideoCall: Boolean = false,
    size: Dp = 13.dp,
    color: Color = Color.White,
) {
    when (role) {
        CallActionRole.ANSWER -> {
            if (isVideoCall) {
                VideoCallVectorGlyph(size = size, color = color)
            } else {
                PhoneVectorGlyph(size = size, color = color)
            }
        }
        CallActionRole.HANG_UP -> {
            Canvas(Modifier.size(size)) {
                val s = this.size.minDimension
                val sw = (s * 0.115f).coerceAtLeast(1.35f)
                // Horizontal downward-facing end-call handset
                rotate(degrees = 135f, pivot = Offset(s * 0.50f, s * 0.52f)) {
                    val path = Path().apply {
                        moveTo(s * 0.24f, s * 0.18f)
                        lineTo(s * 0.38f, s * 0.18f)
                        lineTo(s * 0.44f, s * 0.36f)
                        lineTo(s * 0.34f, s * 0.46f)
                        quadraticTo(s * 0.44f, s * 0.62f, s * 0.56f, s * 0.68f)
                        lineTo(s * 0.66f, s * 0.58f)
                        lineTo(s * 0.84f, s * 0.64f)
                        lineTo(s * 0.84f, s * 0.78f)
                        quadraticTo(s * 0.50f, s * 0.88f, s * 0.22f, s * 0.56f)
                        quadraticTo(s * 0.14f, s * 0.36f, s * 0.24f, s * 0.18f)
                    }
                    drawPath(path, color = color, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
        }
        CallActionRole.MUTE_MIC -> {
            Canvas(Modifier.size(size)) {
                val s = this.size.minDimension
                val sw = (s * 0.11f).coerceAtLeast(1.3f)
                val drawMicBody: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit = {
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(s * 0.35f, s * 0.14f),
                        size = Size(s * 0.30f, s * 0.44f),
                        cornerRadius = CornerRadius(s * 0.15f),
                        style = Stroke(width = sw),
                    )
                    drawArc(
                        color = color,
                        startAngle = 0f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(s * 0.22f, s * 0.30f),
                        size = Size(s * 0.56f, s * 0.42f),
                        style = Stroke(width = sw, cap = StrokeCap.Round),
                    )
                    drawLine(color, Offset(s * 0.50f, s * 0.72f), Offset(s * 0.50f, s * 0.88f), sw, StrokeCap.Round)
                }
                if (isActiveToggle) {
                    val gap = Path().apply {
                        val d = sw * 1.0f
                        moveTo(s * 0.18f + d, s * 0.18f - d)
                        lineTo(s * 0.84f + d, s * 0.84f - d)
                        lineTo(s * 0.84f - d, s * 0.84f + d)
                        lineTo(s * 0.18f - d, s * 0.18f + d)
                        close()
                    }
                    clipPath(gap, ClipOp.Difference) { drawMicBody() }
                    drawLine(color, Offset(s * 0.18f, s * 0.18f), Offset(s * 0.84f, s * 0.84f), sw * 1.05f, StrokeCap.Round)
                } else {
                    drawMicBody()
                }
            }
        }
        CallActionRole.SPEAKER_OR_AUDIO -> {
            Canvas(Modifier.size(size)) {
                val s = this.size.minDimension
                val sw = (s * 0.108f).coerceAtLeast(1.3f)
                val cone = Path().apply {
                    moveTo(s * 0.14f, s * 0.40f)
                    lineTo(s * 0.30f, s * 0.40f)
                    lineTo(s * 0.50f, s * 0.22f)
                    lineTo(s * 0.50f, s * 0.78f)
                    lineTo(s * 0.30f, s * 0.60f)
                    lineTo(s * 0.14f, s * 0.60f)
                    close()
                }
                drawPath(cone, color = color, style = Stroke(sw, join = StrokeJoin.Round))
                drawArc(
                    color = color,
                    startAngle = -45f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(s * 0.44f, s * 0.30f),
                    size = Size(s * 0.26f, s * 0.40f),
                    style = Stroke(width = sw, cap = StrokeCap.Round),
                )
                if (isActiveToggle) {
                    drawArc(
                        color = color,
                        startAngle = -52f,
                        sweepAngle = 104f,
                        useCenter = false,
                        topLeft = Offset(s * 0.50f, s * 0.18f),
                        size = Size(s * 0.38f, s * 0.64f),
                        style = Stroke(width = sw, cap = StrokeCap.Round),
                    )
                }
            }
        }
        CallActionRole.TOGGLE_VIDEO -> {
            VideoCallVectorGlyph(size = size, color = color)
        }
        CallActionRole.HOLD -> {
            PlayPauseVectorGlyph(isPlaying = !isActiveToggle, size = size, color = color)
        }
        CallActionRole.OTHER -> {
            Canvas(Modifier.size(size)) {
                val s = this.size.minDimension
                val sw = (s * 0.11f).coerceAtLeast(1.3f)
                drawCircle(color = color, radius = s * 0.34f, center = Offset(s * 0.50f, s * 0.50f), style = Stroke(sw))
                drawCircle(color = color, radius = s * 0.13f, center = Offset(s * 0.50f, s * 0.50f))
            }
        }
    }
}

@Composable
fun MissedCallBounceVectorGlyph(size: Dp = 15.dp, color: Color = Color.White) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = (s * 0.135f).coerceAtLeast(1.45f)
        // Incoming bounce trajectory: top-right -> bottom-center -> bounce up-left with arrowhead
        val p = Path().apply {
            moveTo(s * 0.86f, s * 0.24f)
            lineTo(s * 0.50f, s * 0.62f)
            lineTo(s * 0.16f, s * 0.28f)
        }
        drawPath(
            path = p,
            color = color,
            style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        val head = Path().apply {
            moveTo(s * 0.40f, s * 0.28f)
            lineTo(s * 0.16f, s * 0.28f)
            lineTo(s * 0.16f, s * 0.52f)
        }
        drawPath(
            path = head,
            color = color,
            style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        // Subtle base bar representing missed receiver cradle
        drawLine(
            color = color.copy(alpha = 0.58f),
            start = Offset(s * 0.22f, s * 0.82f),
            end = Offset(s * 0.78f, s * 0.82f),
            strokeWidth = sw * 0.85f,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun CopyClipboardVectorGlyph(size: Dp = 14.dp, color: Color = Color.White) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = (s * 0.115f).coerceAtLeast(1.3f)
        drawRoundRect(
            color = color.copy(alpha = 0.72f),
            topLeft = Offset(s * 0.14f, s * 0.12f),
            size = Size(s * 0.54f, s * 0.58f),
            cornerRadius = CornerRadius(s * 0.12f, s * 0.12f),
            style = Stroke(width = sw),
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(s * 0.32f, s * 0.28f),
            size = Size(s * 0.54f, s * 0.58f),
            cornerRadius = CornerRadius(s * 0.12f, s * 0.12f),
            style = Stroke(width = sw),
        )
    }
}

@Composable
fun WhoCalledSearchGlyph(size: Dp = 14.dp, color: Color = Color.White) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = (s * 0.12f).coerceAtLeast(1.35f)
        drawCircle(
            color = color,
            radius = s * 0.29f,
            center = Offset(s * 0.43f, s * 0.43f),
            style = Stroke(width = sw),
        )
        drawLine(
            color = color,
            start = Offset(s * 0.64f, s * 0.64f),
            end = Offset(s * 0.87f, s * 0.87f),
            strokeWidth = sw,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun BlockBlacklistVectorGlyph(size: Dp = 14.dp, color: Color = Color.White) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = (s * 0.12f).coerceAtLeast(1.35f)
        val r = s * 0.36f
        val c = Offset(s * 0.50f, s * 0.50f)
        drawCircle(
            color = color,
            radius = r,
            center = c,
            style = Stroke(width = sw),
        )
        val diag = r * 0.68f
        drawLine(
            color = color,
            start = Offset(c.x - diag, c.y - diag),
            end = Offset(c.x + diag, c.y + diag),
            strokeWidth = sw,
            cap = StrokeCap.Round,
        )
    }
}
