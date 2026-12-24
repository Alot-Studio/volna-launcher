package studio.alot.volna.launcher.theme

import android.os.SystemClock
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import studio.alot.volna.launcher.core.HapticsEngine

/**
 * Unified Volna Specular Glass Dialog Shell:
 * - Always disables `usePlatformDefaultWidth` so dialogs never squash buttons horizontally on portrait phones.
 * - Renders a theme-adaptive frosted veil backdrop + 26dp matte glass floating card with a quiet hairline rim.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun VolnaGlassDialog(
    onDismissRequest: () -> Unit,
    accent: Color = MaterialTheme.colorScheme.primary,
    maxWidth: Dp = 460.dp,
    maxHeight: Dp = Dp.Unspecified,
    cardModifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val backdropColor = if (isDark) {
        Color(0xFF050811).copy(alpha = 0.64f)
    } else {
        Color(0xFF1E293B).copy(alpha = 0.30f)
    }
    val cardShape = RoundedCornerShape(26.dp)
    val rimBrush = remember(isDark, accent) {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (isDark) 0.18f else 0.78f),
                accent.copy(alpha = if (isDark) 0.22f else 0.20f),
            ),
        )
    }

    val mountedAtMs = remember { SystemClock.uptimeMillis() }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = true,
        ),
    ) {
        BoxWithConstraints(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(mountedAtMs) {
                    awaitPointerEventScope {
                        while (true) {
                            val ev = awaitPointerEvent(PointerEventPass.Initial)
                            val now = SystemClock.uptimeMillis()
                            val hasFreshDown = now >= mountedAtMs + 55L &&
                                ev.changes.any { it.pressed && !it.previousPressed }
                            if (hasFreshDown) {
                                break
                            }
                            ev.changes.forEach { it.consume() }
                        }
                    }
                }
                .background(backdropColor)
                .pointerInput(onDismissRequest) {
                    detectTapGestures { onDismissRequest() }
                }
                .safeDrawingPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 18.dp)
                .semantics { testTagsAsResourceId = true },
        ) {
            val safeViewportCap = (this.maxHeight - 8.dp).coerceAtLeast(220.dp)
            val effectiveMaxHeight = if (maxHeight != Dp.Unspecified) minOf(maxHeight, safeViewportCap) else safeViewportCap
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .widthIn(max = maxWidth)
                    .fillMaxWidth()
                    .heightIn(max = effectiveMaxHeight)
                    .specularGlass(
                        shape = cardShape,
                        accentTint = accent,
                        fillAlpha = if (isDark) 0.95f else 0.97f,
                        cornerRadiusDp = 26.dp,
                    )
                    .border(width = 0.95.dp, brush = rimBrush, shape = cardShape)
                    .pointerInput(Unit) { detectTapGestures { } }
                    .padding(horizontal = 18.dp, vertical = 18.dp)
                    .then(cardModifier),
                content = content,
            )
        }
    }
}

/**
 * Unified Dialog Header: Title + optional accent badge pill + circular frosted `×` close button.
 */
@Composable
fun VolnaDialogHeader(
    title: String,
    accent: Color = MaterialTheme.colorScheme.primary,
    badgeText: String? = null,
    onClose: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = title,
            color = primaryText,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (!badgeText.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(accent.copy(alpha = 0.14f))
                    .border(0.75.dp, accent.copy(alpha = 0.30f), RoundedCornerShape(50))
                    .padding(horizontal = 9.dp, vertical = 3.5.dp),
            ) {
                Text(
                    text = badgeText,
                    color = accent,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
        if (onClose != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .requiredSize(30.dp)
                    .clip(CircleShape)
                    .background(primaryText.copy(alpha = 0.07f))
                    .clickable {
                        HapticsEngine.stage1Snap(context)
                        onClose()
                    },
            ) {
                VolnaCloseCrossGlyph(size = 10.dp, color = MutedFrostText)
            }
        }
    }
}

/**
 * Unified Frosted Glass Input Field replacing raw Material3 wireframe `OutlinedTextField` across all dialogs.
 */
@Composable
fun VolnaGlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    accent: Color = MaterialTheme.colorScheme.primary,
    isSearch: Boolean = false,
    imeAction: ImeAction = if (isSearch) ImeAction.Search else ImeAction.Done,
    onImeAction: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val primaryText = adaptivePrimaryTextColor()
    val fontFamily = LocalLauncherFontFamily.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val shape = RoundedCornerShape(14.dp)

    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier,
    ) {
        if (!label.isNullOrBlank()) {
            Text(
                text = label,
                color = if (isFocused) accent else MutedFrostText,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                modifier = Modifier.padding(start = 4.dp),
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .clip(shape)
                .background(primaryText.copy(alpha = if (isFocused) 0.085f else 0.055f))
                .border(
                    width = if (isFocused) 1.1.dp else 0.8.dp,
                    color = if (isFocused) accent.copy(alpha = 0.65f) else primaryText.copy(alpha = 0.12f),
                    shape = shape,
                )
                .padding(horizontal = 13.dp),
        ) {
            if (isSearch) {
                VolnaSearchMagnifierGlyph(size = 14.dp, color = if (isFocused) accent else MutedFrostText)
                Spacer(Modifier.width(9.dp))
            }
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier.weight(1f),
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = MutedFrostText,
                        fontSize = 13.5.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    interactionSource = interactionSource,
                    textStyle = TextStyle(
                        color = primaryText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = fontFamily,
                    ),
                    cursorBrush = SolidColor(accent),
                    keyboardOptions = KeyboardOptions(imeAction = imeAction),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            focusManager.clearFocus()
                            onImeAction?.invoke()
                        },
                        onDone = {
                            focusManager.clearFocus()
                            onImeAction?.invoke()
                        },
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (value.isNotEmpty()) {
                Spacer(Modifier.width(6.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .requiredSize(22.dp)
                        .clip(CircleShape)
                        .background(primaryText.copy(alpha = 0.10f))
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            onValueChange("")
                        },
                ) {
                    VolnaCloseCrossGlyph(size = 8.dp, color = primaryText)
                }
            }
        }
    }
}

/**
 * Sleek Squircle Selection Badge replacing raw Material square `Checkbox` in app/folder pickers.
 */
@Composable
fun VolnaSelectBadge(
    selected: Boolean,
    accent: Color = MaterialTheme.colorScheme.primary,
    orderNumber: Int? = null,
) {
    val primaryText = adaptivePrimaryTextColor()
    val onAccent = if (accent.luminance() > 0.55f) Color(0xFF0F172A) else Color.White
    val shape = RoundedCornerShape(8.dp)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .requiredSize(24.dp)
            .clip(shape)
            .then(
                if (selected) {
                    Modifier.background(accent)
                } else {
                    Modifier
                        .background(primaryText.copy(alpha = 0.05f))
                        .border(1.2.dp, primaryText.copy(alpha = 0.24f), shape)
                },
            ),
    ) {
        if (selected) {
            if (orderNumber != null) {
                Text(
                    text = orderNumber.toString(),
                    color = onAccent,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                )
            } else {
                Canvas(Modifier.size(12.dp)) {
                    val s = size.minDimension
                    val p = Path().apply {
                        moveTo(s * 0.18f, s * 0.54f)
                        lineTo(s * 0.42f, s * 0.78f)
                        lineTo(s * 0.84f, s * 0.24f)
                    }
                    drawPath(
                        path = p,
                        color = onAccent,
                        style = Stroke(width = s * 0.18f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }
            }
        }
    }
}

enum class VolnaButtonTone {
    Tinted,
    Neutral,
    Connected,
    Destructive,
}

/**
 * Clean Matte Frosted Surface ("матовое кварцевое стекло"):
 * - Flat, uniform translucent surface without 2000s glossy top-half white reflections or multi-stop candy gradients.
 * - Delicate 0.8dp single-tone hairline border.
 */
@Composable
fun Modifier.volnaTintedGlassSurface(
    shape: RoundedCornerShape,
    @Suppress("UNUSED_PARAMETER") cornerRadiusDp: Dp = 14.dp,
    tint: Color,
    prominent: Boolean = false,
    enabled: Boolean = true,
): Modifier {
    val isDark = LocalIsDarkTheme.current
    val primaryText = adaptivePrimaryTextColor()
    val alphaMul = if (enabled) 1f else 0.46f

    val fill = if (prominent) {
        tint.copy(alpha = (if (isDark) 0.18f else 0.13f) * alphaMul)
    } else {
        primaryText.copy(alpha = (if (isDark) 0.065f else 0.05f) * alphaMul)
    }
    val borderColor = if (prominent) {
        tint.copy(alpha = (if (isDark) 0.36f else 0.30f) * alphaMul)
    } else {
        primaryText.copy(alpha = (if (isDark) 0.12f else 0.10f) * alphaMul)
    }

    return this
        .clip(shape)
        .background(fill, shape)
        .border(
            width = 0.8.dp,
            color = borderColor,
            shape = shape,
        )
}

/**
 * Clean Modern Matte Primary CTA Button for Dialogs & Headers:
 * - Solid flat accent surface (zero glossy gradient or mid-button reflection horizon).
 * - Compact `38.dp` height with `12.dp` squircle corners and 120Hz spring press feedback.
 */
@Composable
fun VolnaDialogPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    enabled: Boolean = true,
) {
    val context = LocalContext.current
    val onAccent = if (accent.luminance() > 0.55f) Color(0xFF0B1120) else Color.White
    val shape = RoundedCornerShape(12.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.972f else 1f,
        animationSpec = spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMedium),
        label = "primaryBtnPress",
    )

    val fillColor = if (enabled) accent else accent.copy(alpha = 0.38f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .height(38.dp)
            .clip(shape)
            .background(fillColor, shape)
            .border(0.75.dp, onAccent.copy(alpha = if (enabled) 0.12f else 0.05f), shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
            ) {
                HapticsEngine.stage1Snap(context)
                onClick()
            }
            .padding(horizontal = 15.dp),
    ) {
        Text(
            text = text,
            color = if (enabled) onAccent else onAccent.copy(alpha = 0.62f),
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun VolnaDialogSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isDestructive: Boolean = false,
    accent: Color = MaterialTheme.colorScheme.primary,
) {
    VolnaGlassButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        accent = accent,
        tone = if (isDestructive) VolnaButtonTone.Destructive else VolnaButtonTone.Neutral,
    )
}

/**
 * Universal Matte Frosted Button across cards, sheets, and dialogs in Volna Launcher.
 */
@Composable
fun VolnaGlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    tone: VolnaButtonTone = VolnaButtonTone.Tinted,
    enabled: Boolean = true,
    compact: Boolean = false,
    leadingContent: (@Composable RowScope.() -> Unit)? = null,
) {
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()
    val isDark = LocalIsDarkTheme.current
    val dangerTint = if (isDark) Color(0xFFFF7B72) else Color(0xFFDC2626)
    val connectedTint = if (isDark) Color(0xFF34D399) else Color(0xFF059669)

    val effectiveTint = when (tone) {
        VolnaButtonTone.Tinted -> accent
        VolnaButtonTone.Connected -> connectedTint
        VolnaButtonTone.Destructive -> dangerTint
        VolnaButtonTone.Neutral -> if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    }
    val textColor = when (tone) {
        VolnaButtonTone.Destructive -> dangerTint
        VolnaButtonTone.Connected -> if (isDark) Color(0xFFA7F3D0) else Color(0xFF065F46)
        VolnaButtonTone.Tinted -> if (isDark) primaryText else resolveAdaptiveAccent(accent, isDarkSurface = false)
        VolnaButtonTone.Neutral -> primaryText.copy(alpha = 0.90f)
    }.let { if (enabled) it else it.copy(alpha = 0.45f) }

    val cornerDp = if (compact) 10.dp else 12.dp
    val shape = RoundedCornerShape(cornerDp)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.974f else 1f,
        animationSpec = spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMedium),
        label = "glassBtnPress",
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .heightIn(min = if (compact) 32.dp else 38.dp)
            .volnaTintedGlassSurface(
                shape = shape,
                cornerRadiusDp = cornerDp,
                tint = effectiveTint,
                prominent = tone == VolnaButtonTone.Tinted || tone == VolnaButtonTone.Connected || tone == VolnaButtonTone.Destructive,
                enabled = enabled,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
            ) {
                HapticsEngine.stage1Snap(context)
                onClick()
            }
            .padding(horizontal = if (compact) 10.dp else 14.dp, vertical = if (compact) 5.5.dp else 8.dp),
    ) {
        if (leadingContent != null) {
            leadingContent()
            Spacer(Modifier.width(6.dp))
        } else if (tone == VolnaButtonTone.Connected) {
            Box(
                modifier = Modifier
                    .size(6.5.dp)
                    .clip(CircleShape)
                    .background(connectedTint),
            )
            Spacer(Modifier.width(7.dp))
        }
        Text(
            text = text,
            color = textColor,
            fontSize = if (compact) 12.sp else 13.5.sp,
            lineHeight = if (compact) 15.sp else 17.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Compact Matte Capsule Action Pill for inline headers and reset actions.
 */
@Composable
fun VolnaGlassPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    tone: VolnaButtonTone = VolnaButtonTone.Tinted,
    prominent: Boolean = false,
) {
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()
    val isDark = LocalIsDarkTheme.current
    val dangerTint = if (isDark) Color(0xFFFF7B72) else Color(0xFFDC2626)
    val connectedTint = if (isDark) Color(0xFF34D399) else Color(0xFF059669)

    val effectiveTint = when (tone) {
        VolnaButtonTone.Tinted -> accent
        VolnaButtonTone.Connected -> connectedTint
        VolnaButtonTone.Destructive -> dangerTint
        VolnaButtonTone.Neutral -> if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    }
    val textColor = when {
        tone == VolnaButtonTone.Destructive -> dangerTint
        prominent || tone == VolnaButtonTone.Tinted -> resolveAdaptiveAccent(accent, isDarkSurface = isDark)
        else -> primaryText.copy(alpha = 0.88f)
    }
    val shape = RoundedCornerShape(50)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.965f else 1f,
        animationSpec = spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMedium),
        label = "pillBtnPress",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .heightIn(min = 30.dp)
            .volnaTintedGlassSurface(
                shape = shape,
                cornerRadiusDp = 16.dp,
                tint = effectiveTint,
                prominent = prominent,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
            ) {
                HapticsEngine.stage1Snap(context)
                onClick()
            }
            .padding(horizontal = 12.dp, vertical = 5.dp),
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Compact, Ergonomic Action Pill shared across Dynamic Clipboard Widgets (`WavePills`) and Universal Search (`WaveSearchSheet`):
 * - Slim `29.dp` visual profile (`horizontal = 8.5.dp, vertical = 4.5.dp`, `10.dp` squircle corners, `12.sp` crisp type)
 * - Clean matte translucent brand tint + `0.75.dp` hairline border (zero bulky padding or 2000s gloss).
 */
@Composable
fun VolnaCompactActionPill(
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    prominent: Boolean = true,
    leadingGlyph: (@Composable () -> Unit)? = null,
) {
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()
    val isDark = LocalIsDarkTheme.current
    val shape = RoundedCornerShape(10.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.962f else 1f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
        label = "compactPillPress",
    )

    val fill = if (prominent) {
        tint.copy(alpha = if (isDark) 0.16f else 0.12f)
    } else {
        primaryText.copy(alpha = if (isDark) 0.065f else 0.05f)
    }
    val border = if (prominent) {
        tint.copy(alpha = if (isDark) 0.34f else 0.28f)
    } else {
        primaryText.copy(alpha = if (isDark) 0.12f else 0.10f)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .heightIn(min = 29.dp)
            .clip(shape)
            .background(fill, shape)
            .border(0.75.dp, border, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
            ) {
                HapticsEngine.stage1Snap(context)
                onClick()
            }
            .padding(horizontal = 8.5.dp, vertical = 4.5.dp),
    ) {
        leadingGlyph?.invoke()
        Text(
            text = label,
            color = primaryText,
            fontSize = 12.sp,
            lineHeight = 14.sp,
            fontWeight = if (prominent) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Matte Choice Chip replacing Material 3 `FilterChip` across all screens & dialogs.
 */
@Composable
fun VolnaGlassChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    fontFamily: FontFamily? = null,
    compact: Boolean = false,
) {
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()
    val isDark = LocalIsDarkTheme.current
    val neutralTint = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val cornerDp = if (compact) 10.dp else 12.dp
    val shape = RoundedCornerShape(cornerDp)

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMedium),
        label = "glassChipPress",
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.5.dp),
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .heightIn(min = if (compact) 29.dp else 34.dp)
            .volnaTintedGlassSurface(
                shape = shape,
                cornerRadiusDp = cornerDp,
                tint = if (selected) accent else neutralTint,
                prominent = selected,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
            ) {
                HapticsEngine.stage1Snap(context)
                onClick()
            }
            .padding(
                horizontal = if (compact) 9.5.dp else 12.dp,
                vertical = if (compact) 4.5.dp else 6.dp,
            ),
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(if (compact) 5.dp else 5.5.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
        }
        Text(
            text = text,
            color = if (selected) primaryText else primaryText.copy(alpha = 0.80f),
            fontSize = if (compact) 11.5.sp else 12.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            fontFamily = fontFamily,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun VolnaCloseCrossGlyph(size: Dp, color: Color) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = s * 0.17f
        drawLine(color, Offset(s * 0.16f, s * 0.16f), Offset(s * 0.84f, s * 0.84f), sw, StrokeCap.Round)
        drawLine(color, Offset(s * 0.84f, s * 0.16f), Offset(s * 0.16f, s * 0.84f), sw, StrokeCap.Round)
    }
}

@Composable
private fun VolnaSearchMagnifierGlyph(size: Dp, color: Color) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = s * 0.125f
        drawCircle(
            color = color,
            radius = s * 0.31f,
            center = Offset(s * 0.43f, s * 0.43f),
            style = Stroke(width = sw),
        )
        drawLine(
            color = color,
            start = Offset(s * 0.66f, s * 0.66f),
            end = Offset(s * 0.88f, s * 0.88f),
            strokeWidth = sw,
            cap = StrokeCap.Round,
        )
    }
}
