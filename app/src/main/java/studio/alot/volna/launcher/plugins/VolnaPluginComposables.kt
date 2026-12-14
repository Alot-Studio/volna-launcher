package studio.alot.volna.launcher.plugins

import android.content.ClipData
import android.content.ClipboardManager
import android.os.SystemClock
import android.util.LruCache
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import studio.alot.volna.launcher.R
import studio.alot.volna.launcher.core.ClipboardInsight
import studio.alot.volna.launcher.core.DeckWidgetSlot
import studio.alot.volna.launcher.core.HapticsEngine
import studio.alot.volna.launcher.core.WaveLauncherState
import studio.alot.volna.launcher.core.WaveStateRepository
import studio.alot.volna.launcher.home.wave.SparkleAiGlyph
import studio.alot.volna.launcher.home.wave.waveSpring
import studio.alot.volna.launcher.theme.LocalIsDarkTheme
import studio.alot.volna.launcher.theme.MutedFrostText
import studio.alot.volna.launcher.theme.ObsidianSurface
import studio.alot.volna.launcher.theme.adaptiveLabelShadow
import studio.alot.volna.launcher.theme.adaptivePrimaryTextColor
import studio.alot.volna.launcher.theme.VolnaGlassButton
import studio.alot.volna.launcher.theme.VolnaGlassChip
import studio.alot.volna.launcher.theme.volnaTintedGlassSurface
import studio.alot.volna.launcher.theme.specularGlass
import java.util.Locale

/**
 * Bounded process-wide SVG Path cache: parses any plugin vector `d="..."` at most ONCE across the session,
 * keeping 120Hz scrolling and animations 100% allocation-free.
 */
private object SvgPathCache {
    private val cache = LruCache<String, Path>(128)

    fun getOrParse(rawPathData: String?): Path? {
        val clean = VolnaPluginValidator.sanitizeSvgPath(rawPathData) ?: return null
        cache.get(clean)?.let { return it }
        val parsed = runCatching { PathParser().parsePathString(clean).toPath() }.getOrNull() ?: return null
        cache.put(clean, parsed)
        return parsed
    }
}

internal fun parseHexToColorOrFallback(hex: String?, fallback: Color): Color {
    if (!VolnaPluginValidator.isValidHexColor(hex)) return fallback
    return runCatching {
        Color(android.graphics.Color.parseColor(hex!!.trim()))
    }.getOrDefault(fallback)
}

internal fun colorToHex6(color: Color): String {
    val r = (color.red * 255f).toInt().coerceIn(0, 255)
    val g = (color.green * 255f).toInt().coerceIn(0, 255)
    val b = (color.blue * 255f).toInt().coerceIn(0, 255)
    return "#%02X%02X%02X".format(r, g, b)
}

/**
 * Draw-cached monochrome vector glyph from a 24×24 SVG path string.
 */
@Composable
fun PluginVectorGlyph(
    pathData: String?,
    size: Dp,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val basePath = remember(pathData) { SvgPathCache.getOrParse(pathData) }
    if (basePath == null) {
        SparkleAiGlyph(size = size, color = tint)
        return
    }
    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val sx = this.size.width / 24f
                val sy = this.size.height / 24f
                val scaled = Path().apply {
                    addPath(basePath)
                    transform(Matrix().apply { scale(sx, sy, 1f) })
                }
                onDrawBehind {
                    drawPath(path = scaled, color = tint, style = Fill)
                }
            },
    )
}

/**
 * Full-width, clearly attributed Chrono-Pulse reminder capsule rendered below the top clock bar
 * when an enabled plugin (e.g. Zapomin.ai) publishes an upcoming milestone or completion signal.
 *
 * Displays `[Plugin Icon] · [Plugin Name: Event Title]` + `[Countdown Badge ("через 13 мин")]`
 * across full available width so event titles are immediately understandable and never truncated
 * into single-letter fragments.
 */
@Composable
fun VolnaChronoPulseCapsule(
    hostedSignal: HostedAmbientSignal?,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val primaryText = adaptivePrimaryTextColor()

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(hostedSignal?.signal?.nextMilestoneEpochMs) {
        if (hostedSignal?.signal?.nextMilestoneEpochMs == null) return@LaunchedEffect
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(30_000L)
        }
    }

    val isRu = remember { Locale.getDefault().language.startsWith("ru", ignoreCase = true) }
    val countdownText = remember(hostedSignal, nowMs, isRu) {
        hostedSignal?.let { VolnaPluginValidator.formatChronoCountdown(it.signal, nowMs, isRu) }
    }
    val hasDisplayableContent = remember(hostedSignal, countdownText) {
        hostedSignal != null && (!countdownText.isNullOrBlank() || !hostedSignal.signal.shortHint.isNullOrBlank())
    }

    AnimatedVisibility(
        visible = hasDisplayableContent,
        enter = fadeIn(waveSpring()) + expandVertically(waveSpring()),
        exit = fadeOut(waveSpring()) + shrinkVertically(waveSpring()),
        modifier = modifier.fillMaxWidth(),
    ) {
        val active = hostedSignal ?: return@AnimatedVisibility
        val fallbackTitle = stringResource(R.string.chrono_upcoming_event)
        val rawHint = active.signal.shortHint?.trim()?.takeIf { it.isNotEmpty() }
        val attributedTitle = remember(active.pluginTitle, rawHint, fallbackTitle) {
            val cleanPlugin = active.pluginTitle.trim()
            when {
                rawHint == null -> if (cleanPlugin.isNotEmpty()) "$cleanPlugin · $fallbackTitle" else fallbackTitle
                cleanPlugin.isNotEmpty() && !rawHint.startsWith(cleanPlugin, ignoreCase = true) -> "$cleanPlugin · $rawHint"
                else -> rawHint
            }
        }

        val fallbackHex = remember(accent) { colorToHex6(accent) }
        val resolvedHex = remember(isDark, active.signal.tintOnDarkHex, active.signal.tintOnLightHex, fallbackHex) {
            VolnaPluginValidator.resolveDualThemeHex(
                isDark = isDark,
                onDarkHex = active.signal.tintOnDarkHex,
                onLightHex = active.signal.tintOnLightHex,
                fallbackHex = fallbackHex,
            )
        }
        val signalColor = remember(resolvedHex, accent) { parseHexToColorOrFallback(resolvedHex, accent) }

        val pulseTransition = rememberInfiniteTransition(label = "chronoPulse")
        val dotAlpha by pulseTransition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (active.signal.calmCompleted) 2600 else 1500),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "chronoDotAlpha",
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(signalColor.copy(alpha = if (isDark) 0.15f else 0.13f))
                .border(0.85.dp, signalColor.copy(alpha = 0.34f), RoundedCornerShape(16.dp))
                .clickable {
                    HapticsEngine.stage1Snap(context)
                    if (!active.signal.deeplinkUri.isNullOrBlank()) {
                        VolnaPluginHost.openPluginUriSafely(context, active.signal.deeplinkUri, active.packageName)
                    } else {
                        VolnaPluginHost.openPluginPackageSafely(context, active.packageName)
                    }
                }
                .padding(horizontal = 11.dp, vertical = 6.dp)
                .testTag("volna-chrono-pulse"),
        ) {
            if (active.signal.iconPath != null) {
                PluginVectorGlyph(pathData = active.signal.iconPath, size = 14.dp, tint = signalColor)
            } else if (active.pluginIcon != null) {
                Image(
                    bitmap = active.pluginIcon,
                    contentDescription = active.pluginTitle,
                    modifier = Modifier.size(16.dp).clip(RoundedCornerShape(4.dp)),
                )
            } else {
                Canvas(Modifier.size(7.dp)) {
                    drawCircle(color = signalColor.copy(alpha = dotAlpha))
                }
            }

            Text(
                text = attributedTitle,
                color = primaryText.copy(alpha = 0.94f),
                fontSize = 12.5.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )

            if (!countdownText.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(signalColor.copy(alpha = if (isDark) 0.24f else 0.18f))
                        .padding(horizontal = 8.dp, vertical = 2.5.dp),
                ) {
                    Canvas(Modifier.size(5.5.dp)) {
                        drawCircle(color = signalColor.copy(alpha = dotAlpha))
                    }
                    Text(
                        text = countdownText,
                        color = primaryText,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

/**
 * Renders active declarative Chameleon Cards (`glass` or `frameless` floating typography)
 * natively inside Volna's top deck across all 3 launcher modes.
 */
/**
 * Renders a protocol widget [DeckWidgetSlot] inside the unified Home Widget Deck (`Pager` or `Stack`),
 * honoring per-slot visual overrides (`glass` vs `frameless`, launcher vs plugin accent, block density)
 * and long-press deck editing.
 */
@Composable
fun VolnaProtocolDeckSlotView(
    slot: DeckWidgetSlot,
    cards: List<HostedPluginCard>,
    defaultAccent: Color,
    onLongPressDeck: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val matching = remember(cards, slot.pluginGrantKey, slot.pluginCardId) {
        val byPlugin = cards.filter { it.grantKey == slot.pluginGrantKey && !it.isSandbox }
        if (slot.pluginCardId.isNotEmpty()) {
            byPlugin.filter { it.card.id == slot.pluginCardId }.ifEmpty { byPlugin.take(1) }
        } else {
            byPlugin.take(1)
        }
    }
    if (matching.isEmpty()) return
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        matching.forEach { hosted ->
            key("${slot.slotId}:${hosted.grantKey}:${hosted.card.id}") {
                VolnaChameleonCardView(
                    hosted = hosted,
                    defaultAccent = defaultAccent,
                    styleOverride = slot.pluginStyleOverride,
                    accentMode = slot.pluginAccentMode,
                    maxBlocks = slot.pluginMaxBlocks,
                    onLongPress = onLongPressDeck,
                )
            }
        }
    }
}

@Composable
fun VolnaChameleonCardsSection(
    cards: List<HostedPluginCard>,
    defaultAccent: Color,
    modifier: Modifier = Modifier,
) {
    if (cards.isEmpty()) return
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        cards.forEach { hosted ->
            key("${hosted.grantKey}:${hosted.card.id}") {
                VolnaChameleonCardView(hosted = hosted, defaultAccent = defaultAccent)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun VolnaChameleonCardView(
    hosted: HostedPluginCard,
    defaultAccent: Color,
    styleOverride: String = "auto",
    accentMode: String = "plugin",
    maxBlocks: Int = 0,
    onLongPress: (() -> Unit)? = null,
    interactive: Boolean = true,
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val primaryText = adaptivePrimaryTextColor()
    val card = hosted.card
    val effectiveStyle = when (styleOverride) {
        "glass" -> "glass"
        "frameless" -> "frameless"
        else -> card.style
    }
    val isFrameless = effectiveStyle == "frameless"
    val labelShadow = if (isFrameless) adaptiveLabelShadow() else null

    val fallbackHex = remember(defaultAccent) { colorToHex6(defaultAccent) }
    val resolvedAccentHex = remember(isDark, card.accentOnDarkHex, card.accentOnLightHex, fallbackHex) {
        VolnaPluginValidator.resolveDualThemeHex(
            isDark = isDark,
            onDarkHex = card.accentOnDarkHex,
            onLightHex = card.accentOnLightHex,
            fallbackHex = fallbackHex,
        )
    }
    val cardAccent = remember(resolvedAccentHex, defaultAccent, accentMode) {
        if (accentMode == "launcher") {
            defaultAccent
        } else {
            parseHexToColorOrFallback(resolvedAccentHex, defaultAccent)
        }
    }

    val longPressMod = if (onLongPress != null && interactive) {
        Modifier.combinedClickable(
            onClick = {
                if (!card.deeplinkUri.isNullOrBlank()) {
                    HapticsEngine.stage1Snap(context)
                    VolnaPluginHost.openPluginUriSafely(context, card.deeplinkUri, hosted.packageName)
                }
            },
            onLongClick = {
                HapticsEngine.stage1Snap(context)
                onLongPress()
            },
        )
    } else {
        Modifier
    }

    val containerModifier = if (isFrameless) {
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .then(longPressMod)
            .padding(horizontal = 4.dp, vertical = 4.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .specularGlass(
                shape = RoundedCornerShape(22.dp),
                accentTint = cardAccent,
                fillAlpha = if (isDark) 0.58f else 0.72f,
                cornerRadiusDp = 22.dp,
            )
            .then(longPressMod)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    }

    val visibleBlocks = remember(card.blocks, maxBlocks) {
        if (maxBlocks in 1..5) card.blocks.take(maxBlocks) else card.blocks
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(9.dp),
        modifier = containerModifier.testTag("plugin-card-${card.id}"),
    ) {
        // Card Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (interactive && (!card.deeplinkUri.isNullOrBlank() || onLongPress != null)) {
                        Modifier.combinedClickable(
                            onClick = {
                                if (!card.deeplinkUri.isNullOrBlank()) {
                                    HapticsEngine.stage1Snap(context)
                                    VolnaPluginHost.openPluginUriSafely(context, card.deeplinkUri, hosted.packageName)
                                }
                            },
                            onLongClick = onLongPress?.let {
                                {
                                    HapticsEngine.stage1Snap(context)
                                    it()
                                }
                            },
                        )
                    } else {
                        Modifier
                    },
                ),
        ) {
            if (card.iconPath != null) {
                PluginVectorGlyph(pathData = card.iconPath, size = 16.dp, tint = cardAccent)
            } else if (hosted.pluginIcon != null) {
                Image(
                    bitmap = hosted.pluginIcon,
                    contentDescription = hosted.pluginTitle,
                    modifier = Modifier.size(18.dp).clip(RoundedCornerShape(5.dp)),
                )
            } else {
                SparkleAiGlyph(size = 15.dp, color = cardAccent)
            }

            Column(Modifier.weight(1f)) {
                Text(
                    text = card.title,
                    color = primaryText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = LocalTextStyle.current.copy(shadow = labelShadow),
                )
                if (!card.subtitle.isNullOrBlank()) {
                    Text(
                        text = card.subtitle,
                        color = MutedFrostText,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = LocalTextStyle.current.copy(shadow = labelShadow),
                    )
                }
            }

            if (!card.badge.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(cardAccent.copy(alpha = if (isDark) 0.20f else 0.15f))
                        .padding(horizontal = 8.dp, vertical = 2.5.dp),
                ) {
                    Text(
                        text = card.badge,
                        color = cardAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            if (!card.headerActionId.isNullOrBlank() && !card.headerActionLabel.isNullOrBlank()) {
                Text(
                    text = card.headerActionLabel,
                    color = cardAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            VolnaPluginHost.dispatchCardAction(
                                context = context,
                                hostedCard = hosted,
                                actionId = card.headerActionId,
                            )
                        }
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                )
            }
        }

        // Typed Declarative Blocks
        visibleBlocks.forEachIndexed { idx, block ->
            key("${card.id}_blk_${block.type}_${block.itemId}_$idx") {
                when (block.type) {
                    "metric" -> {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = block.value,
                                color = primaryText,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Light,
                                letterSpacing = (-0.5).sp,
                                style = LocalTextStyle.current.copy(shadow = labelShadow),
                            )
                            if (!block.unit.isNullOrBlank()) {
                                Text(
                                    text = block.unit,
                                    color = MutedFrostText,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(bottom = 4.dp),
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            Column(horizontalAlignment = Alignment.End) {
                                if (block.text.isNotEmpty()) {
                                    Text(
                                        text = block.text,
                                        color = MutedFrostText,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                    )
                                }
                                if (!block.delta.isNullOrBlank()) {
                                    Text(
                                        text = block.delta,
                                        color = cardAccent,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }

                    "checklist" -> {
                        var optimisticChecked by remember(block.checked) { mutableStateOf(block.checked) }
                        val checkAnim by animateFloatAsState(
                            targetValue = if (optimisticChecked) 1f else 0f,
                            animationSpec = waveSpring(stiffness = 620f),
                            label = "pluginCheck",
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .then(
                                    if (!block.actionId.isNullOrBlank() || !block.deeplinkUri.isNullOrBlank()) {
                                        Modifier.clickable {
                                            HapticsEngine.stage1Snap(context)
                                            val next = !optimisticChecked
                                            optimisticChecked = next
                                            VolnaPluginHost.dispatchCardAction(
                                                context = context,
                                                hostedCard = hosted,
                                                actionId = block.actionId.orEmpty(),
                                                itemId = block.itemId,
                                                actionValue = next.toString(),
                                                deeplinkUri = block.deeplinkUri,
                                            )
                                        }
                                    } else {
                                        Modifier
                                    },
                                )
                                .padding(vertical = 4.dp, horizontal = 2.dp),
                        ) {
                            Canvas(Modifier.size(19.dp)) {
                                val r = size.minDimension / 2f
                                drawCircle(
                                    color = cardAccent.copy(alpha = 0.35f + 0.65f * checkAnim),
                                    radius = r - 1.dp.toPx(),
                                    style = Stroke(width = 1.6.dp.toPx()),
                                )
                                if (checkAnim > 0.02f) {
                                    drawCircle(
                                        color = cardAccent.copy(alpha = 0.22f * checkAnim),
                                        radius = (r - 2.dp.toPx()) * checkAnim,
                                    )
                                    val p = Path().apply {
                                        moveTo(size.width * 0.28f, size.height * 0.52f)
                                        lineTo(size.width * 0.44f, size.height * 0.68f)
                                        lineTo(size.width * 0.74f, size.height * 0.35f)
                                    }
                                    drawPath(
                                        path = p,
                                        color = cardAccent.copy(alpha = checkAnim),
                                        style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                                    )
                                }
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = block.text,
                                    color = if (optimisticChecked) primaryText.copy(alpha = 0.52f) else primaryText,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    textDecoration = if (optimisticChecked) TextDecoration.LineThrough else TextDecoration.None,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    style = LocalTextStyle.current.copy(shadow = labelShadow),
                                )
                                if (!block.subtitle.isNullOrBlank()) {
                                    Text(
                                        text = block.subtitle,
                                        color = MutedFrostText,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (!block.timeBadge.isNullOrBlank()) {
                                Text(
                                    text = block.timeBadge,
                                    color = if (optimisticChecked) MutedFrostText.copy(alpha = 0.5f) else cardAccent,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }

                    "timeline" -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .then(
                                    if (!block.actionId.isNullOrBlank() || !block.deeplinkUri.isNullOrBlank()) {
                                        Modifier.clickable {
                                            HapticsEngine.stage1Snap(context)
                                            VolnaPluginHost.dispatchCardAction(
                                                context = context,
                                                hostedCard = hosted,
                                                actionId = block.actionId.orEmpty(),
                                                itemId = block.itemId,
                                                deeplinkUri = block.deeplinkUri,
                                            )
                                        }
                                    } else {
                                        Modifier
                                    },
                                )
                                .padding(vertical = 3.dp),
                        ) {
                            Text(
                                text = block.timeBadge ?: block.value,
                                color = if (block.active) cardAccent else MutedFrostText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Box(
                                modifier = Modifier
                                    .width(2.5.dp)
                                    .height(22.dp)
                                    .clip(CircleShape)
                                    .background(if (block.active) cardAccent else primaryText.copy(alpha = 0.16f)),
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = block.text,
                                    color = primaryText,
                                    fontSize = 13.5.sp,
                                    fontWeight = if (block.active) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (!block.subtitle.isNullOrBlank()) {
                                    Text(
                                        text = block.subtitle,
                                        color = MutedFrostText,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    "progress" -> {
                        val frac = (block.progress ?: 0f).coerceIn(0f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = block.text,
                                    color = MutedFrostText,
                                    fontSize = 12.sp,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = block.value.ifBlank { "${(frac * 100).toInt()}%" },
                                    color = primaryText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(primaryText.copy(alpha = 0.10f)),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(frac.coerceAtLeast(0.03f))
                                        .clip(CircleShape)
                                        .background(cardAccent),
                                )
                            }
                        }
                    }

                    "sparkline" -> {
                        if (block.points.size >= 2) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (block.text.isNotEmpty() || block.value.isNotEmpty()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = block.text,
                                            color = MutedFrostText,
                                            fontSize = 11.5.sp,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (block.value.isNotEmpty()) {
                                            Text(
                                                text = block.value,
                                                color = cardAccent,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                        }
                                    }
                                }
                                DrawCachedSparkline(points = block.points, color = cardAccent)
                            }
                        }
                    }

                    "text" -> {
                        if (block.text.isNotEmpty()) {
                            Text(
                                text = block.text,
                                color = if (block.emphasis) primaryText else MutedFrostText,
                                fontSize = if (block.emphasis) 13.5.sp else 12.5.sp,
                                fontWeight = if (block.emphasis) FontWeight.Medium else FontWeight.Normal,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                style = LocalTextStyle.current.copy(shadow = labelShadow),
                            )
                        }
                    }

                    "chips" -> {
                        if (block.actions.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                block.actions.forEach { chip ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(
                                                if (chip.prominent) {
                                                    cardAccent.copy(alpha = if (isDark) 0.22f else 0.16f)
                                                } else {
                                                    primaryText.copy(alpha = 0.08f)
                                                },
                                            )
                                            .clickable {
                                                HapticsEngine.stage1Snap(context)
                                                VolnaPluginHost.dispatchCardAction(
                                                    context = context,
                                                    hostedCard = hosted,
                                                    actionId = chip.actionId,
                                                    deeplinkUri = chip.deeplinkUri,
                                                )
                                            }
                                            .padding(horizontal = 10.dp, vertical = 5.5.dp),
                                    ) {
                                        if (chip.iconPath != null) {
                                            PluginVectorGlyph(
                                                pathData = chip.iconPath,
                                                size = 12.dp,
                                                tint = if (chip.prominent) cardAccent else primaryText.copy(alpha = 0.8f),
                                            )
                                        }
                                        Text(
                                            text = chip.label,
                                            color = if (chip.prominent) cardAccent else primaryText,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    "canvas_layers" -> {
                        if (block.layers.isNotEmpty()) {
                            DrawCachedTransparentVectorLayers(
                                viewBoxW = block.viewBoxWidth,
                                viewBoxH = block.viewBoxHeight,
                                layers = block.layers,
                                isDark = isDark,
                                fallbackColor = cardAccent,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawCachedSparkline(
    points: List<Float>,
    color: Color,
) {
    Spacer(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .drawWithCache {
                val minV = points.minOrNull() ?: 0f
                val maxV = points.maxOrNull() ?: 1f
                val span = (maxV - minV).takeIf { it > 1e-4f } ?: 1f
                val padY = 3.dp.toPx()
                val usableH = (size.height - padY * 2f).coerceAtLeast(4f)
                val stepX = size.width / (points.size - 1).coerceAtLeast(1)

                val strokePath = Path()
                val fillPath = Path()
                points.forEachIndexed { idx, v ->
                    val x = idx * stepX
                    val y = padY + usableH * (1f - ((v - minV) / span).coerceIn(0f, 1f))
                    if (idx == 0) {
                        strokePath.moveTo(x, y)
                        fillPath.moveTo(x, size.height)
                        fillPath.lineTo(x, y)
                    } else {
                        val prevX = (idx - 1) * stepX
                        val prevV = points[idx - 1]
                        val prevY = padY + usableH * (1f - ((prevV - minV) / span).coerceIn(0f, 1f))
                        val midX = (prevX + x) * 0.5f
                        strokePath.cubicTo(midX, prevY, midX, y, x, y)
                        fillPath.cubicTo(midX, prevY, midX, y, x, y)
                    }
                }
                fillPath.lineTo(size.width, size.height)
                fillPath.close()

                val brush = Brush.verticalGradient(
                    colors = listOf(color.copy(alpha = 0.24f), Color.Transparent),
                )
                val stroke = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round)

                onDrawBehind {
                    drawPath(path = fillPath, brush = brush)
                    drawPath(path = strokePath, color = color, style = stroke)
                }
            },
    )
}

@Composable
private fun DrawCachedTransparentVectorLayers(
    viewBoxW: Float,
    viewBoxH: Float,
    layers: List<VolnaVectorLayer>,
    isDark: Boolean,
    fallbackColor: Color,
) {
    val parsedBasePaths = remember(layers) {
        layers.mapNotNull { layer ->
            val base = SvgPathCache.getOrParse(layer.pathData) ?: return@mapNotNull null
            layer to base
        }
    }
    if (parsedBasePaths.isEmpty()) return

    val fallbackHex = remember(fallbackColor) { colorToHex6(fallbackColor) }
    val heightDp = (viewBoxH.coerceIn(24f, 160f)).dp

    Spacer(
        modifier = Modifier
            .fillMaxWidth()
            .height(heightDp)
            .drawWithCache {
                val sx = size.width / viewBoxW.coerceAtLeast(1f)
                val sy = size.height / viewBoxH.coerceAtLeast(1f)
                val prepared = parsedBasePaths.map { (layer, basePath) ->
                    val scaled = Path().apply {
                        addPath(basePath)
                        transform(Matrix().apply { scale(sx, sy, 1f) })
                    }
                    val hex = VolnaPluginValidator.resolveDualThemeHex(
                        isDark = isDark,
                        onDarkHex = layer.colorOnDarkHex,
                        onLightHex = layer.colorOnLightHex,
                        fallbackHex = fallbackHex,
                    )
                    val col = parseHexToColorOrFallback(hex, fallbackColor).copy(alpha = layer.alpha)
                    val style = if (layer.strokeWidthDp != null && layer.strokeWidthDp > 0f) {
                        Stroke(width = layer.strokeWidthDp.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    } else {
                        Fill
                    }
                    Triple(scaled, col, style)
                }
                onDrawBehind {
                    prepared.forEach { (p, col, st) ->
                        drawPath(path = p, color = col, style = st)
                    }
                }
            },
    )
}

/**
 * Live NLU / Command Previews inside Universal Search & 40s GigaAM Voice Dictation.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VolnaSearchCommandPreviewSection(
    previews: List<HostedCommandPreview>,
    rawQuery: String,
    defaultAccent: Color,
    onCommitted: () -> Unit,
) {
    if (previews.isEmpty()) return
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val primaryText = adaptivePrimaryTextColor()
    val fallbackHex = remember(defaultAccent) { colorToHex6(defaultAccent) }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        previews.forEach { hosted ->
            key("${hosted.grantKey}:${hosted.preview.commitToken}:${hosted.preview.title}") {
                val p = hosted.preview
                val resolvedHex = remember(isDark, p.accentOnDarkHex, p.accentOnLightHex, fallbackHex) {
                    VolnaPluginValidator.resolveDualThemeHex(
                        isDark = isDark,
                        onDarkHex = p.accentOnDarkHex,
                        onLightHex = p.accentOnLightHex,
                        fallbackHex = fallbackHex,
                    )
                }
                val accent = remember(resolvedHex, defaultAccent) {
                    parseHexToColorOrFallback(resolvedHex, defaultAccent)
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .specularGlass(
                            shape = RoundedCornerShape(18.dp),
                            accentTint = accent,
                            fillAlpha = if (isDark) 0.78f else 0.86f,
                            cornerRadiusDp = 18.dp,
                        )
                        .padding(horizontal = 13.dp, vertical = 11.dp)
                        .testTag("plugin-command-preview"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        if (p.iconPath != null) {
                            PluginVectorGlyph(pathData = p.iconPath, size = 16.dp, tint = accent)
                        } else if (hosted.pluginIcon != null) {
                            Image(
                                bitmap = hosted.pluginIcon,
                                contentDescription = hosted.pluginTitle,
                                modifier = Modifier.size(18.dp).clip(RoundedCornerShape(5.dp)),
                            )
                        } else {
                            SparkleAiGlyph(size = 15.dp, color = accent)
                        }

                        Text(
                            text = hosted.pluginTitle,
                            color = accent,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(11.dp))
                                .background(accent)
                                .clickable {
                                    HapticsEngine.stage1Snap(context)
                                    VolnaPluginHost.commitSearchCommand(
                                        context = context,
                                        hosted = hosted,
                                        rawQuery = rawQuery,
                                        onCommitted = onCommitted,
                                    )
                                }
                                .padding(horizontal = 11.dp, vertical = 6.dp)
                                .testTag("plugin-command-commit-btn"),
                        ) {
                            Text(
                                text = p.commitLabel.ifBlank { stringResource(R.string.done) },
                                color = ObsidianSurface,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    Text(
                        text = p.title,
                        color = primaryText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    if (!p.summary.isNullOrBlank()) {
                        Text(
                            text = p.summary,
                            color = MutedFrostText,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (p.chips.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            p.chips.forEach { tag ->
                                val isHighlight = tag.role == "time" || tag.role == "highlight"
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (isHighlight) accent.copy(alpha = 0.18f) else primaryText.copy(alpha = 0.08f),
                                        )
                                        .padding(horizontal = 8.dp, vertical = 3.5.dp),
                                ) {
                                    Text(
                                        text = tag.label,
                                        color = if (isHighlight) accent else primaryText,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Zero-IPC Clipboard Action Contributor row rendered inside `WaveClipboardPill`.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VolnaClipboardPluginActionsRow(
    insight: ClipboardInsight,
    accent: Color,
) {
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()
    val waveState by WaveStateRepository.state.collectAsState()
    val discovered by VolnaPluginHost.discoveredPlugins.collectAsState()
    val isRu = remember { Locale.getDefault().language.startsWith("ru", ignoreCase = true) }

    val actions = remember(insight, discovered, waveState.pluginGrants, isRu) {
        VolnaPluginHost.resolveClipboardActions(
            insight = insight,
            plugins = discovered,
            grants = waveState.pluginGrants,
            sandboxDemoEnabled = false,
            isRussian = isRu,
        )
    }

    if (actions.isEmpty()) return

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
    ) {
        actions.forEach { act ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.18f))
                    .clickable {
                        HapticsEngine.stage1Snap(context)
                        VolnaPluginHost.dispatchClipboardAction(context, act, insight)
                    }
                    .padding(horizontal = 10.dp, vertical = 7.dp)
                    .testTag("plugin-clipboard-chip-${act.spec.actionId}"),
            ) {
                if (act.spec.iconPath != null) {
                    PluginVectorGlyph(pathData = act.spec.iconPath, size = 13.dp, tint = accent)
                } else if (act.pluginIcon != null) {
                    Image(
                        bitmap = act.pluginIcon,
                        contentDescription = act.pluginTitle,
                        modifier = Modifier.size(15.dp).clip(RoundedCornerShape(4.dp)),
                    )
                } else {
                    SparkleAiGlyph(size = 13.dp, color = accent)
                }
                Text(
                    text = act.spec.label,
                    color = primaryText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Settings Category ("Плагины") for managing discovered `VolnaPluginContract v1` extensions,
 * inspecting per-plugin SLA latency & Circuit Breaker quarantine status, toggling capabilities,
 * and previewing the local Contract v1 Sandbox.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VolnaPluginsSettingsSection(
    waveState: WaveLauncherState,
    accent: Color,
    primaryText: Color,
    onOpenWidgetPicker: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val discovered by VolnaPluginHost.discoveredPlugins.collectAsState()
    val healthMap by VolnaPluginHost.healthByAuthority.collectAsState()
    val nowElapsed = SystemClock.elapsedRealtime()

    // 1. Header & Rescan Card + Direct Jump to Unified Widget Picker
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .specularGlass(RoundedCornerShape(20.dp), accentTint = accent, fillAlpha = 0.64f, cornerRadiusDp = 20.dp)
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.plugins_hub_title),
                    color = primaryText,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(R.string.plugins_hub_sub),
                    color = MutedFrostText,
                    fontSize = 12.sp,
                )
            }
            Spacer(Modifier.width(8.dp))
            VolnaGlassButton(
                text = stringResource(R.string.plugins_rescan_btn),
                accent = accent,
                compact = true,
                onClick = { VolnaPluginHost.discoverInstalledPlugins(context, resetCooldowns = true) },
            )
        }

        if (onOpenWidgetPicker != null) {
            VolnaGlassButton(
                text = stringResource(R.string.plugins_open_widget_picker_btn),
                accent = accent,
                onClick = onOpenWidgetPicker,
                leadingContent = { SparkleAiGlyph(size = 14.dp, color = accent) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("plugins-open-widget-picker"),
            )
        }
    }

    // 2. Discovered External Plugins List
    if (discovered.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .specularGlass(RoundedCornerShape(18.dp), accentTint = accent, fillAlpha = 0.52f, cornerRadiusDp = 18.dp)
                .padding(14.dp),
        ) {
            Text(
                text = stringResource(R.string.plugins_empty_hint),
                color = MutedFrostText,
                fontSize = 12.5.sp,
            )
        }
    } else {
        val surfaceLabels = listOf(
            VolnaPluginProtocol.SURFACE_CARDS to stringResource(R.string.plugin_surface_cards),
            VolnaPluginProtocol.SURFACE_COMMANDS to stringResource(R.string.plugin_surface_commands),
            VolnaPluginProtocol.SURFACE_CLIPBOARD to stringResource(R.string.plugin_surface_clipboard),
            VolnaPluginProtocol.SURFACE_AMBIENT to stringResource(R.string.plugin_surface_ambient),
            VolnaPluginProtocol.SURFACE_FOCUS_BUS to stringResource(R.string.plugin_surface_focus),
        )

        discovered.forEach { plugin ->
            val grant = waveState.pluginGrants[plugin.grantKey] ?: VolnaPluginGrant(
                enabled = false,
                enabledSurfaces = plugin.spec.declaredSurfaces().ifEmpty { VolnaPluginProtocol.ALL_SURFACES },
            )
            val health = healthMap[plugin.authority]
            val quarantined = health?.isQuarantined(nowElapsed) == true
            val declared = plugin.spec.declaredSurfaces()

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .specularGlass(RoundedCornerShape(18.dp), accentTint = accent, fillAlpha = 0.62f, cornerRadiusDp = 18.dp)
                    .padding(14.dp)
                    .testTag("discovered-plugin-${plugin.packageName}"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (plugin.appIcon != null) {
                        Image(
                            bitmap = plugin.appIcon,
                            contentDescription = plugin.displayTitle,
                            modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)),
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = plugin.displayTitle,
                                color = primaryText,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (health != null && !quarantined && grant.enabled) {
                                Text(
                                    text = stringResource(R.string.plugin_latency_fmt, health.ewmaLatencyMs.toInt().coerceAtLeast(1)),
                                    color = accent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                        Text(
                            text = if (plugin.summary.isNotBlank()) plugin.summary else plugin.authority,
                            color = MutedFrostText,
                            fontSize = 11.5.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Switch(
                        checked = grant.enabled,
                        onCheckedChange = { on ->
                            HapticsEngine.stage1Snap(context)
                            val updated = grant.copy(
                                enabled = on,
                                enabledSurfaces = grant.enabledSurfaces.ifEmpty {
                                    declared.ifEmpty { VolnaPluginProtocol.ALL_SURFACES }
                                },
                            )
                            WaveStateRepository.update(context) { st ->
                                st.copy(pluginGrants = st.pluginGrants + (plugin.grantKey to updated))
                            }
                        },
                    )
                }

                if (quarantined) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFFF8A80).copy(alpha = 0.16f))
                            .clickable {
                                HapticsEngine.stage1Snap(context)
                                VolnaPluginHost.resetQuarantine(context, plugin.authority)
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.plugin_quarantined_btn),
                            color = Color(0xFFFF8A80),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                if (grant.enabled) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        surfaceLabels
                            .filter { (surfKey, _) -> declared.isEmpty() || surfKey in declared }
                            .forEach { (surfKey, label) ->
                                val active = surfKey in grant.enabledSurfaces
                                VolnaGlassChip(text = label, selected = active, accent = accent, compact = true, onClick = {
                                        HapticsEngine.stage1Snap(context)
                                        val nextSet = if (active) {
                                            grant.enabledSurfaces - surfKey
                                        } else {
                                            grant.enabledSurfaces + surfKey
                                        }
                                        WaveStateRepository.update(context) { st ->
                                            st.copy(
                                                pluginGrants = st.pluginGrants + (
                                                    plugin.grantKey to grant.copy(enabledSurfaces = nextSet)
                                                ),
                                            )
                                        }
                                    })
                            }
                    }
                }
            }
        }
    }

    // 3. Live VolnaHostThemeContract v1 Exported Color Recommendation Inspector
    val liveThemeTokens = remember(accent, primaryText) {
        VolnaHostThemeProvider.currentTokens(context)
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .specularGlass(RoundedCornerShape(18.dp), accentTint = accent, fillAlpha = 0.58f, cornerRadiusDp = 18.dp)
            .clickable {
                HapticsEngine.stage1Snap(context)
                runCatching {
                    val cm = context.getSystemService(ClipboardManager::class.java)
                    cm?.setPrimaryClip(ClipData.newPlainText("VolnaHostThemeContract", "content://${VolnaHostThemeProvider.AUTHORITY}"))
                }
            }
            .padding(14.dp)
            .testTag("volna-host-theme-contract-card"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "VolnaHostThemeContract v1",
                color = primaryText,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = liveThemeTokens.themeMode.uppercase(),
                color = accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Text(
            text = "content://${VolnaHostThemeProvider.AUTHORITY}",
            color = MutedFrostText,
            fontSize = 11.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(
                liveThemeTokens.accentHex to Color(liveThemeTokens.accentArgb),
                liveThemeTokens.cardSolidSurfaceHex to Color(liveThemeTokens.cardSolidSurfaceArgb),
                liveThemeTokens.primaryTextHex to Color(liveThemeTokens.primaryTextArgb),
            ).forEach { (hex, swatchColor) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(primaryText.copy(alpha = 0.06f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(11.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .border(0.7.dp, primaryText.copy(alpha = 0.28f), CircleShape),
                    )
                    Text(
                        text = hex,
                        color = primaryText,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}
