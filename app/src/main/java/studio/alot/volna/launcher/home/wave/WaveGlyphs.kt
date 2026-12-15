package studio.alot.volna.launcher.home.wave

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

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
