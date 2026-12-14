package studio.alot.volna.launcher.theme

import android.os.SystemClock
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.PointerEventPass

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.RowScope
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.TextStyle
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
 * - Renders a theme-adaptive frosted veil backdrop + 28dp Specular Glass floating lens with a 1.15dp gradient rim.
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
        Color(0xFF050811).copy(alpha = 0.62f)
    } else {
        Color(0xFF1E293B).copy(alpha = 0.30f)
    }
    val cardShape = RoundedCornerShape(28.dp)
    val rimBrush = remember(isDark, accent) {
        Brush.verticalGradient(
            listOf(
                accent.copy(alpha = 0.52f),
                Color.White.copy(alpha = if (isDark) 0.20f else 0.78f),
                accent.copy(alpha = 0.24f),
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
                    // One-shot suspension scope (NO awaitEachGesture outer loop!):
                    // blocks only lingering pre-mount release events, then terminates permanently on first fresh down!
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
                        cornerRadiusDp = 28.dp,
                    )
                    .border(width = 1.15.dp, brush = rimBrush, shape = cardShape)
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
            fontSize = 18.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (!badgeText.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(accent.copy(alpha = 0.16f))
                    .border(0.75.dp, accent.copy(alpha = 0.38f), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = badgeText,
                    color = accent,
                    fontSize = 12.sp,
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
                    .requiredSize(32.dp)
                    .clip(CircleShape)
                    .background(primaryText.copy(alpha = 0.08f))
                    .clickable {
                        HapticsEngine.stage1Snap(context)
                        onClose()
                    },
            ) {
                VolnaCloseCrossGlyph(size = 10.5.dp, color = MutedFrostText)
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
    val shape = RoundedCornerShape(16.dp)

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
                .height(44.dp)
                .clip(shape)
                .background(primaryText.copy(alpha = if (isFocused) 0.085f else 0.055f))
                .border(
                    width = if (isFocused) 1.2.dp else 0.8.dp,
                    color = if (isFocused) accent.copy(alpha = 0.72f) else primaryText.copy(alpha = 0.13f),
                    shape = shape,
                )
                .padding(horizontal = 13.dp),
        ) {
            if (isSearch) {
                VolnaSearchMagnifierGlyph(size = 14.5.dp, color = if (isFocused) accent else MutedFrostText)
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
                        fontSize = 14.sp,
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
                        fontSize = 14.5.sp,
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
                        .requiredSize(24.dp)
                        .clip(CircleShape)
                        .background(primaryText.copy(alpha = 0.10f))
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            onValueChange("")
                        },
                ) {
                    VolnaCloseCrossGlyph(size = 8.5.dp, color = primaryText)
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
                        .border(1.3.dp, primaryText.copy(alpha = 0.26f), shape)
                },
            ),
    ) {
        if (selected) {
            if (orderNumber != null) {
                Text(
                    text = orderNumber.toString(),
                    color = onAccent,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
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
 * Shared Specular Tinted Glass surface ("стеклянный цветофон"):
 * - Multi-layered frosted glass base + diagonal color wash (`tint`),
 * - Top 46% curved glass catch-light reflection,
 * - Refractive top-lit 3D gradient rim (bright specular crest at top, soft shadow at bottom — never a flat grey outline).
 */
@Composable
fun Modifier.volnaTintedGlassSurface(
    shape: RoundedCornerShape,
    cornerRadiusDp: Dp,
    tint: Color,
    prominent: Boolean = false,
    enabled: Boolean = true,
): Modifier {
    val isDark = LocalIsDarkTheme.current
    val alphaMul = if (enabled) 1f else 0.48f

    val baseFrost = if (isDark) {
        Color(0xFF131B2E).copy(alpha = (if (prominent) 0.78f else 0.62f) * alphaMul)
    } else {
        Color(0xFFFFFFFF).copy(alpha = (if (prominent) 0.92f else 0.80f) * alphaMul)
    }
    val washStartAlpha = (if (isDark) (if (prominent) 0.32f else 0.17f) else (if (prominent) 0.22f else 0.12f)) * alphaMul
    val washEndAlpha = (if (isDark) (if (prominent) 0.14f else 0.06f) else (if (prominent) 0.10f else 0.04f)) * alphaMul
    val topSheenAlpha = (if (isDark) (if (prominent) 0.14f else 0.085f) else (if (prominent) 0.68f else 0.52f)) * alphaMul

    val rimTopColor = if (isDark) {
        Color.White.copy(alpha = (if (prominent) 0.34f else 0.20f) * alphaMul)
    } else {
        Color.White.copy(alpha = 0.94f * alphaMul)
    }
    val rimMidColor = tint.copy(alpha = (if (prominent) 0.58f else 0.32f) * alphaMul)
    val rimBottomColor = tint.copy(alpha = (if (prominent) 0.24f else 0.11f) * alphaMul)

    return this
        .clip(shape)
        .background(baseFrost)
        .background(
            Brush.linearGradient(
                colors = listOf(
                    tint.copy(alpha = washStartAlpha),
                    tint.copy(alpha = washEndAlpha),
                ),
            ),
        )
        .drawWithContent {
            val cr = CornerRadius(cornerRadiusDp.toPx())
            // Curved top specular glass sheen
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = topSheenAlpha),
                        Color.Transparent,
                    ),
                    startY = 0f,
                    endY = size.height * 0.52f,
                ),
                size = Size(size.width, size.height * 0.55f),
                cornerRadius = cr,
            )
            drawContent()
        }
        .border(
            width = if (prominent) 1.15.dp else 0.95.dp,
            brush = Brush.verticalGradient(
                colors = listOf(rimTopColor, rimMidColor, rimBottomColor),
            ),
            shape = shape,
        )
}

/**
 * Luminous Liquid-Glass Primary Action CTA for Dialogs & Forms:
 * Prismatic accent gradient + curved top white glass reflection + refractive prism border + 120Hz spring press.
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
    val isDark = LocalIsDarkTheme.current
    val onAccent = if (accent.luminance() > 0.55f) Color(0xFF0B1120) else Color.White
    val shape = RoundedCornerShape(16.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.972f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "primaryBtnPress",
    )

    val fillAlpha = if (enabled) 1f else 0.42f
    val fillBrush = Brush.linearGradient(
        colors = listOf(
            accent.copy(alpha = fillAlpha),
            accent.copy(alpha = 0.84f * fillAlpha),
        ),
    )
    val rimBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = (if (isDark) 0.46f else 0.72f) * fillAlpha),
            accent.copy(alpha = 0.75f * fillAlpha),
            Color.Black.copy(alpha = 0.16f * fillAlpha),
        ),
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .height(44.dp)
            .clip(shape)
            .background(fillBrush)
            .drawWithContent {
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.22f * fillAlpha),
                            Color.Transparent,
                        ),
                        startY = 0f,
                        endY = size.height * 0.52f,
                    ),
                    cornerRadius = CornerRadius(16.dp.toPx()),
                )
                drawContent()
            }
            .border(1.05.dp, rimBrush, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
            ) {
                HapticsEngine.stage1Snap(context)
                onClick()
            }
            .padding(horizontal = 16.dp),
    ) {
        Text(
            text = text,
            color = if (enabled) onAccent else onAccent.copy(alpha = 0.65f),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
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
 * Universal Specular Tinted Glass Button ("стеклянный цветофон") replacing generic Material 3
 * `OutlinedButton` & `Button` across every screen, card, and dialog in Volna Launcher.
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
        VolnaButtonTone.Tinted -> primaryText
        VolnaButtonTone.Neutral -> primaryText.copy(alpha = 0.92f)
    }.let { if (enabled) it else it.copy(alpha = 0.45f) }

    val cornerDp = if (compact) 13.dp else 16.dp
    val shape = RoundedCornerShape(cornerDp)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.974f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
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
            .heightIn(min = if (compact) 36.dp else 43.dp)
            .volnaTintedGlassSurface(
                shape = shape,
                cornerRadiusDp = cornerDp,
                tint = effectiveTint,
                prominent = tone == VolnaButtonTone.Tinted || tone == VolnaButtonTone.Connected,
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
            .padding(horizontal = if (compact) 12.dp else 15.dp, vertical = if (compact) 7.dp else 10.dp),
    ) {
        if (leadingContent != null) {
            leadingContent()
            Spacer(Modifier.width(7.dp))
        } else if (tone == VolnaButtonTone.Connected) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(connectedTint),
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            color = textColor,
            fontSize = if (compact) 12.5.sp else 13.5.sp,
            lineHeight = if (compact) 16.sp else 18.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Compact Tinted Glass Capsule Action Pill replacing raw unstyled Material 3 `TextButton`s
 * in headers, prompts, and inline reset actions.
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
        prominent || tone == VolnaButtonTone.Tinted -> accent
        else -> primaryText.copy(alpha = 0.88f)
    }
    val shape = RoundedCornerShape(50)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.965f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "pillBtnPress",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .heightIn(min = 34.dp)
            .volnaTintedGlassSurface(
                shape = shape,
                cornerRadiusDp = 20.dp,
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
            .padding(horizontal = 14.dp, vertical = 6.dp),
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Specular Tinted Glass Choice Chip replacing boxy Material 3 `FilterChip` across all screens & dialogs:
 * - Selected: luminous accent-infused glass цветофон with glowing jewel dot & top specular reflection.
 * - Unselected: soft frosted glass pill with delicate top-lit glass catch-light (zero ugly grey wireframe).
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
    val cornerDp = if (compact) 12.dp else 14.dp
    val shape = RoundedCornerShape(cornerDp)

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "glassChipPress",
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .heightIn(min = if (compact) 31.dp else 36.dp)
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
                horizontal = if (compact) 10.dp else 13.dp,
                vertical = if (compact) 5.dp else 7.dp,
            ),
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(if (compact) 5.dp else 6.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
        }
        Text(
            text = text,
            color = if (selected) primaryText else primaryText.copy(alpha = 0.80f),
            fontSize = if (compact) 11.5.sp else 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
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
