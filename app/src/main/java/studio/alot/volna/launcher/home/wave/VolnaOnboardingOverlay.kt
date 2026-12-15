package studio.alot.volna.launcher.home.wave

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import studio.alot.volna.launcher.R
import studio.alot.volna.launcher.core.AppEntry
import studio.alot.volna.launcher.core.ContactResolver
import studio.alot.volna.launcher.core.ExternalRouters
import studio.alot.volna.launcher.core.GigaModelState
import studio.alot.volna.launcher.core.GigaTranscribeManager
import studio.alot.volna.launcher.core.HapticIntensity
import studio.alot.volna.launcher.core.HapticsEngine
import studio.alot.volna.launcher.core.LauncherAccessibilityService
import studio.alot.volna.launcher.core.LauncherBackupManager
import studio.alot.volna.launcher.core.LauncherConfig
import studio.alot.volna.launcher.core.LauncherNotificationHub
import studio.alot.volna.launcher.core.PhoneSettings
import studio.alot.volna.launcher.core.RestrictedAccessTarget
import studio.alot.volna.launcher.core.RuEnSearchMatcher
import studio.alot.volna.launcher.core.VolnaCalendarAgendaBridge
import studio.alot.volna.launcher.core.WaveLauncherState
import studio.alot.volna.launcher.core.WaveStateRepository
import studio.alot.volna.launcher.core.rememberAppIcon
import studio.alot.volna.launcher.home.PhoneControls
import studio.alot.volna.launcher.home.glass.CloseGlyph
import studio.alot.volna.launcher.home.glass.SearchGlyph
import studio.alot.volna.launcher.theme.DESIGNER_FIXED_PRESETS
import studio.alot.volna.launcher.theme.GeminiAtmospherePreviewCanvas
import studio.alot.volna.launcher.theme.GeminiLivingHorizon
import studio.alot.volna.launcher.theme.LocalIsDarkTheme
import studio.alot.volna.launcher.theme.LocalLauncherFontFamily
import studio.alot.volna.launcher.theme.MutedFrostText
import studio.alot.volna.launcher.theme.VolnaButtonTone
import studio.alot.volna.launcher.theme.VolnaDialogPrimaryButton
import studio.alot.volna.launcher.theme.VolnaGlassButton
import studio.alot.volna.launcher.theme.VolnaGlassChip
import studio.alot.volna.launcher.theme.VolnaGlassPillButton
import studio.alot.volna.launcher.theme.adaptivePrimaryTextColor
import studio.alot.volna.launcher.theme.specularGlass
import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

internal const val ONBOARDING_PAGE_COUNT = 5

private val ConnectedEmerald = Color(0xFF10B981)

@Immutable
data class OnboardingReadinessSnapshot(
    val isDefaultHome: Boolean,
    val notificationsReady: Boolean,
    val calendarReady: Boolean = false,
    val offlineVoiceReady: Boolean,
    val contactsReady: Boolean,
    val doubleTapLockReady: Boolean,
) {
    val totalCount: Int get() = 6
    val completedCount: Int
        get() = (if (isDefaultHome) 1 else 0) +
            (if (notificationsReady) 1 else 0) +
            (if (calendarReady) 1 else 0) +
            (if (offlineVoiceReady) 1 else 0) +
            (if (contactsReady) 1 else 0) +
            (if (doubleTapLockReady) 1 else 0)

    val progressFraction: Float
        get() = (completedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
}

private fun isCurrentPackageDefaultLauncher(context: Context): Boolean {
    return runCatching {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = context.packageManager.resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)
        resolved?.activityInfo?.packageName == context.packageName
    }.getOrDefault(false)
}

private fun parseOnboardingHexColor(hex: String): Color {
    val clean = hex.trim().removePrefix("#")
    val rgb = clean.toLongOrNull(16) ?: 0x0B132BL
    return Color(0xFF000000L or (rgb and 0xFFFFFFL))
}

/**
 * Inset frosted glass sub-card inside the unified `28.dp` Specular-Glass Onboarding Sheet.
 * Harmonizes internal cards without double dark backgrounds or edge collisions.
 */
@Composable
private fun Modifier.onboardingInnerGlassCard(
    accent: Color,
    primaryText: Color,
    isDark: Boolean,
    highlighted: Boolean = false,
    cornerDp: Int = 20,
): Modifier {
    val shape = RoundedCornerShape(cornerDp.dp)
    val fill = if (highlighted) {
        Brush.linearGradient(
            colors = listOf(
                accent.copy(alpha = if (isDark) 0.14f else 0.11f),
                primaryText.copy(alpha = if (isDark) 0.045f else 0.035f),
            ),
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                primaryText.copy(alpha = if (isDark) 0.065f else 0.05f),
                primaryText.copy(alpha = if (isDark) 0.035f else 0.025f),
            ),
        )
    }
    val rim = if (highlighted) {
        Brush.linearGradient(
            colors = listOf(
                accent.copy(alpha = if (isDark) 0.56f else 0.48f),
                Color.White.copy(alpha = if (isDark) 0.20f else 0.78f),
                accent.copy(alpha = 0.26f),
            ),
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isDark) 0.16f else 0.72f),
                primaryText.copy(alpha = if (isDark) 0.08f else 0.10f),
            ),
        )
    }
    return this
        .clip(shape)
        .background(fill, shape)
        .border(width = if (highlighted) 1.1.dp else 0.85.dp, brush = rim, shape = shape)
}

/**
 * Scrollable Specular-Glass Pane with:
 * 1. Optical `BlendMode.DstIn` feather dissolve at top & bottom scroll boundaries (never slices text in half!),
 * 2. Live frosted glass scrollbar track & glowing accent thumb on the right rim,
 * 3. Tappable frosted "Листайте ниже ⌄" micro-pill whenever more content awaits below.
 */
@Composable
private fun OnboardingGlassScrollPane(
    accent: Color,
    primaryText: Color,
    isDark: Boolean,
    content: @Composable ColumnScope.() -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    var viewportHeightPx by remember { mutableIntStateOf(0) }

    val canUp = scrollState.canScrollBackward
    val canDown = scrollState.canScrollForward
    val isScrollable = scrollState.maxValue > 8

    val topFade by animateFloatAsState(
        targetValue = if (canUp) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "onbTopFade",
    )
    val bottomFade by animateFloatAsState(
        targetValue = if (canDown) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "onbBottomFade",
    )

    val topFeatherPx = remember(density) { with(density) { 38.dp.toPx() } }
    val bottomFeatherPx = remember(density) { with(density) { 46.dp.toPx() } }
    val scrollStepPx = remember(density) { with(density) { 240.dp.toPx() } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { viewportHeightPx = it.height },
    ) {
        // 1. Offscreen composited scroll body with smooth optical DstIn edge dissolve
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    if (topFade > 0.01f && size.height > topFeatherPx * 2f) {
                        drawRect(
                            brush = Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 1f - topFade),
                                1f to Color.Black,
                                startY = 0f,
                                endY = topFeatherPx,
                            ),
                            topLeft = Offset.Zero,
                            size = Size(size.width, topFeatherPx),
                            blendMode = BlendMode.DstIn,
                        )
                    }
                    if (bottomFade > 0.01f && size.height > bottomFeatherPx * 2f) {
                        val yStart = size.height - bottomFeatherPx
                        drawRect(
                            brush = Brush.verticalGradient(
                                0f to Color.Black,
                                1f to Color.Black.copy(alpha = 1f - bottomFade),
                                startY = yStart,
                                endY = size.height,
                            ),
                            topLeft = Offset(0f, yStart),
                            size = Size(size.width, bottomFeatherPx),
                            blendMode = BlendMode.DstIn,
                        )
                    }
                },
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(
                        start = 15.dp,
                        end = if (isScrollable) 18.dp else 15.dp,
                        top = 15.dp,
                        bottom = 20.dp,
                    ),
                content = content,
            )
        }

        // 2. Live Frosted Glass Scrollbar Track & Glowing Accent Thumb
        if (isScrollable && viewportHeightPx > 0) {
            Canvas(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .padding(top = 16.dp, bottom = 16.dp, end = 5.dp)
                    .width(3.5.dp),
            ) {
                val trackH = size.height
                if (trackH > 24f) {
                    val corner = CornerRadius(size.width / 2f, size.width / 2f)
                    drawRoundRect(
                        color = primaryText.copy(alpha = if (isDark) 0.12f else 0.10f),
                        cornerRadius = corner,
                    )
                    val totalContent = (viewportHeightPx + scrollState.maxValue).coerceAtLeast(1)
                    val thumbRatio = (viewportHeightPx.toFloat() / totalContent.toFloat()).coerceIn(0.16f, 0.78f)
                    val thumbH = (trackH * thumbRatio).coerceAtLeast(20.dp.toPx())
                    val progress = (scrollState.value.toFloat() / scrollState.maxValue.coerceAtLeast(1).toFloat())
                        .coerceIn(0f, 1f)
                    val thumbTop = (trackH - thumbH) * progress
                    drawRoundRect(
                        color = accent.copy(alpha = 0.86f),
                        topLeft = Offset(0f, thumbTop),
                        size = Size(size.width, thumbH),
                        cornerRadius = corner,
                    )
                }
            }
        }

        // 3. Tappable Frosted "Листайте ниже ⌄" Scroll-More Hint Pill
        AnimatedVisibility(
            visible = canDown,
            enter = fadeIn(tween(180)) + slideInVertically { it / 2 },
            exit = fadeOut(tween(150)) + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 7.dp),
        ) {
            val pulse = rememberInfiniteTransition(label = "scrollHintBounce")
            val bobOffset by pulse.animateFloat(
                initialValue = -1.2f,
                targetValue = 1.8f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 820, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "chevronBob",
            )
            val pillBg = if (isDark) Color(0xFF0B111E).copy(alpha = 0.86f) else Color.White.copy(alpha = 0.92f)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(pillBg)
                    .border(0.9.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(50))
                    .clickable {
                        HapticsEngine.stage1Snap(context)
                        scope.launch {
                            scrollState.animateScrollBy(scrollStepPx, animationSpec = waveSpring())
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 5.dp),
            ) {
                Text(
                    text = stringResource(R.string.onb_scroll_more),
                    color = primaryText.copy(alpha = 0.90f),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Canvas(
                    modifier = Modifier
                        .size(11.dp)
                        .graphicsLayer { translationY = bobOffset },
                ) {
                    val s = size.minDimension
                    val p = Path().apply {
                        moveTo(s * 0.18f, s * 0.34f)
                        lineTo(s * 0.50f, s * 0.68f)
                        lineTo(s * 0.82f, s * 0.34f)
                    }
                    drawPath(
                        path = p,
                        color = accent,
                        style = Stroke(width = s * 0.16f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }
            }
        }
    }
}

/**
 * Full-screen translucent Specular Glass Onboarding & Interactive Setup Studio (`v1.0.0`, `b124`).
 *
 * Packs the entire onboarding stage and footer controls inside a unified `28.dp` Specular-Glass Sheet
 * floating over the live 120Hz `GeminiLivingHorizon` / `VolnaFixedDesignerBackdrop` sky.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun VolnaOnboardingOverlay(
    baseConfig: LauncherConfig,
    controls: PhoneControls,
    allApps: List<AppEntry>,
    waveState: WaveLauncherState,
    isDefaultLauncher: Boolean,
    accent: Color,
    onFinish: () -> Unit,
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val primaryText = adaptivePrimaryTextColor()
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(
        initialPage = waveState.onboardingStep.coerceIn(0, ONBOARDING_PAGE_COUNT - 1),
    ) { ONBOARDING_PAGE_COUNT }

    LaunchedEffect(pagerState.settledPage) {
        if (waveState.onboardingStep != pagerState.settledPage) {
            WaveStateRepository.update(context) { it.copy(onboardingStep = pagerState.settledPage) }
        }
    }

    val initialEditable = remember(baseConfig, controls.accentSetting) {
        baseConfig.copy(theme = baseConfig.theme.copy(accent = controls.accentSetting))
    }
    var draft by remember(initialEditable) { mutableStateOf(initialEditable) }

    fun applyConfigLive(nextDraft: LauncherConfig) {
        draft = nextDraft
        val diff = PhoneSettings.changes(initialEditable, nextDraft)
        controls.onSaveSettings(diff, controls.pickedProfile)
    }

    val importBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        val raw = runCatching {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() }
        }.getOrNull()
        val err = if (raw == null) {
            R.string.restore_unreadable
        } else {
            LauncherBackupManager.importToContext(context, raw, R.string.backup_not_backup)
        }
        if (err == null) {
            HapticsEngine.stage1Snap(context)
            Toast.makeText(context, R.string.done, Toast.LENGTH_SHORT).show()
            onFinish()
            controls.onRestored()
        } else {
            Toast.makeText(context, err, Toast.LENGTH_LONG).show()
        }
    }

    fun completeOnboarding() {
        HapticsEngine.stage1Snap(context)
        WaveStateRepository.update(context) {
            it.copy(onboardingCompleted = true, onboardingStep = 0)
        }
        onFinish()
    }

    BackHandler {
        if (pagerState.currentPage > 0) {
            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1, animationSpec = waveSpring()) }
        } else {
            completeOnboarding()
        }
    }

    // Airy atmospheric veil so the live 120Hz sky & studio tones shine visibly behind the glass sheet
    val backdropVeil = remember(isDark) {
        if (isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF050811).copy(alpha = 0.34f),
                    Color(0xFF050811).copy(alpha = 0.18f),
                    Color(0xFF050811).copy(alpha = 0.38f),
                ),
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFF6F9FF).copy(alpha = 0.24f),
                    Color(0xFFF6F9FF).copy(alpha = 0.12f),
                    Color(0xFFF6F9FF).copy(alpha = 0.28f),
                ),
            )
        }
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(backdropVeil)
            .pointerInput(Unit) { detectTapGestures { } }
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("volna-onboarding"),
    ) {
        // SINGLE UNIFIED 28.dp SPECULAR-GLASS SHEET (Integrated Frosted Header + Feathered Scroll Viewport + Frosted Footer)
        Column(
            modifier = Modifier
                .widthIn(max = 580.dp)
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .specularGlass(
                    shape = RoundedCornerShape(28.dp),
                    accentTint = accent,
                    fillAlpha = if (isDark) 0.64f else 0.78f,
                    cornerRadiusDp = 28.dp,
                    borderWidth = 1.15.dp,
                ),
        ) {
            // Integrated Frosted Glass Header Dock inside the 28.dp Sheet
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (isDark) Color.White.copy(alpha = 0.025f)
                        else Color.White.copy(alpha = 0.32f),
                    )
                    .padding(horizontal = 15.dp, vertical = 11.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(primaryText.copy(alpha = if (isDark) 0.06f else 0.05f))
                        .border(0.75.dp, primaryText.copy(alpha = 0.11f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    repeat(ONBOARDING_PAGE_COUNT) { idx ->
                        val active = idx == pagerState.currentPage
                        val passed = idx < pagerState.currentPage
                        val pillWidth by animateDpAsState(
                            targetValue = if (active) 24.dp else 7.dp,
                            animationSpec = waveSpring(dampingRatio = 0.78f, stiffness = 500f),
                            label = "onbStepWidth",
                        )
                        Box(
                            modifier = Modifier
                                .height(7.dp)
                                .width(pillWidth)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        active -> accent
                                        passed -> accent.copy(alpha = 0.52f)
                                        else -> primaryText.copy(alpha = 0.18f)
                                    },
                                )
                                .clickable {
                                    HapticsEngine.stage1Snap(context)
                                    scope.launch {
                                        pagerState.animateScrollToPage(idx, animationSpec = waveSpring())
                                    }
                                },
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.onb_step_fmt, pagerState.currentPage + 1, ONBOARDING_PAGE_COUNT),
                        color = MutedFrostText,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        softWrap = false,
                    )
                }

                Spacer(Modifier.weight(1f))

                if (pagerState.currentPage < ONBOARDING_PAGE_COUNT - 1) {
                    VolnaGlassPillButton(
                        text = stringResource(R.string.onb_skip),
                        accent = accent,
                        tone = VolnaButtonTone.Neutral,
                        onClick = ::completeOnboarding,
                        modifier = Modifier.testTag("onboarding-skip"),
                    )
                }
            }

            // Luminous Top Specular Hairline Divider separating Header from Feathered Scroll Viewport
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                accent.copy(alpha = if (isDark) 0.32f else 0.26f),
                                Color.White.copy(alpha = if (isDark) 0.18f else 0.72f),
                                accent.copy(alpha = if (isDark) 0.32f else 0.26f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                // Scrollable 120Hz Pager Stage inside the Glass Sheet
                HorizontalPager(
                    state = pagerState,
                    pageSpacing = 12.dp,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) { page ->
                    val rawOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                    val dist = abs(rawOffset).coerceIn(0f, 1f)

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val sc = 1f - dist * 0.036f
                                scaleX = sc
                                scaleY = sc
                                alpha = (1f - dist * 0.28f).coerceIn(0f, 1f)
                                translationX = rawOffset * 16.dp.toPx()
                            },
                    ) {
                        OnboardingGlassScrollPane(
                            accent = accent,
                            primaryText = primaryText,
                            isDark = isDark,
                        ) {
                            when (page) {
                                0 -> OnboardingSlideWelcome(
                                    waveState = waveState,
                                    accent = accent,
                                    primaryText = primaryText,
                                    isDark = isDark,
                                    onRestoreBackup = {
                                        HapticsEngine.stage1Snap(context)
                                        importBackup.launch(arrayOf("application/json", "text/plain", "*/*"))
                                    },
                                )

                                1 -> OnboardingSlideAppearanceAndHand(
                                    draft = draft,
                                    waveState = waveState,
                                    accent = accent,
                                    primaryText = primaryText,
                                    onUpdateDraft = ::applyConfigLive,
                                )

                                2 -> OnboardingSlideSmartEverydayPlayground(
                                    accent = accent,
                                    primaryText = primaryText,
                                    isDark = isDark,
                                )

                                3 -> OnboardingSlideCalmAndCompanions(
                                    accent = accent,
                                    primaryText = primaryText,
                                    isDark = isDark,
                                )

                                4 -> OnboardingSlideReadinessAndFavorites(
                                    allApps = allApps,
                                    draft = draft,
                                    waveState = waveState,
                                    isDefaultLauncher = isDefaultLauncher,
                                    accent = accent,
                                    primaryText = primaryText,
                                    onUpdateDraft = ::applyConfigLive,
                                )
                            }
                        }
                    }
                }

                // Luminous Refractive Specular Hairline Divider
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    accent.copy(alpha = if (isDark) 0.34f else 0.28f),
                                    Color.White.copy(alpha = if (isDark) 0.18f else 0.72f),
                                    accent.copy(alpha = if (isDark) 0.34f else 0.28f),
                                    Color.Transparent,
                                ),
                            ),
                        ),
                )

                // Integrated Frosted Footer Navigation Dock inside the same 28.dp Glass Sheet
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isDark) Color.White.copy(alpha = 0.025f)
                            else Color.White.copy(alpha = 0.32f),
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    if (pagerState.currentPage > 0) {
                        VolnaGlassButton(
                            text = stringResource(R.string.onb_back),
                            accent = accent,
                            tone = VolnaButtonTone.Neutral,
                            onClick = {
                                HapticsEngine.stage1Snap(context)
                                scope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage - 1, animationSpec = waveSpring())
                                }
                            },
                            modifier = Modifier.height(46.dp),
                        )
                    }

                    val isLast = pagerState.currentPage == ONBOARDING_PAGE_COUNT - 1
                    VolnaDialogPrimaryButton(
                        text = stringResource(if (isLast) R.string.onb_finish else R.string.onb_next),
                        accent = accent,
                        onClick = {
                            if (isLast) {
                                completeOnboarding()
                            } else {
                                HapticsEngine.stage1Snap(context)
                                scope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1, animationSpec = waveSpring())
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag(if (isLast) "onboarding-finish" else "onboarding-next"),
                    )
                }
            }
        }
    }
}

// ============================================================================================
// SLIDE 1: WELCOME + INTERACTIVE TACTILE WAVE PLAYGROUND
// ============================================================================================

@Immutable
private data class WaveTouchRipple(
    val xNorm: Float,
    val yNorm: Float,
    val bornAtMs: Long,
)

@Composable
private fun ColumnScope.OnboardingSlideWelcome(
    waveState: WaveLauncherState,
    accent: Color,
    primaryText: Color,
    isDark: Boolean,
    onRestoreBackup: () -> Unit,
) {
    val context = LocalContext.current

    fun openGitHubQuietly() {
        HapticsEngine.stage1Snap(context)
        val url = "https://github.com/Alot-Studio/volna-launcher"
        val opened = runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
        if (!opened) {
            ExternalRouters.openUrlAnonymously(context, url)
        }
    }

    // 1. Interactive 120Hz Tactile Wave Playground + Symmetrical 3-Column Vibration Bar
    VolnaInteractiveWavePlayground(
        hapticIntensity = waveState.ergonomics.hapticIntensity,
        accent = accent,
        primaryText = primaryText,
        isDark = isDark,
        onSelectHaptic = { level ->
            HapticsEngine.intensity = level
            WaveStateRepository.update(context) {
                it.copy(ergonomics = it.ergonomics.copy(hapticIntensity = level))
            }
            if (level != HapticIntensity.OFF) {
                HapticsEngine.stage1Snap(context)
            }
        },
    )

    // 2. Warm Human Hero Headline & Everyday Promises
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .onboardingInnerGlassCard(
                accent = accent,
                primaryText = primaryText,
                isDark = isDark,
                cornerDp = 22,
            )
            .padding(15.dp),
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(accent.copy(alpha = if (isDark) 0.16f else 0.13f))
                .border(0.8.dp, accent.copy(alpha = 0.34f), RoundedCornerShape(50))
                .padding(horizontal = 12.dp, vertical = 5.dp),
        ) {
            Text(
                text = stringResource(R.string.onb_badge_foss),
                color = accent,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }

        Text(
            text = stringResource(R.string.onb_s1_title),
            color = primaryText,
            fontSize = 22.5.sp,
            lineHeight = 27.5.sp,
            fontWeight = FontWeight.Bold,
        )

        Text(
            text = stringResource(R.string.onb_s1_body),
            color = primaryText.copy(alpha = 0.86f),
            fontSize = 13.8.sp,
            lineHeight = 20.sp,
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(9.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(primaryText.copy(alpha = if (isDark) 0.05f else 0.04f))
                .border(0.75.dp, primaryText.copy(alpha = 0.09f), RoundedCornerShape(16.dp))
                .padding(12.dp),
        ) {
            WelcomePillarRow(text = stringResource(R.string.onb_s1_p1), accent = accent, primaryText = primaryText)
            WelcomePillarRow(text = stringResource(R.string.onb_s1_p2), accent = accent, primaryText = primaryText)
            WelcomePillarRow(text = stringResource(R.string.onb_s1_p3), accent = accent, primaryText = primaryText)
        }
    }

    // 3. Subtle Restore Backup + Modest Secondary Open-Source Link
    VolnaGlassButton(
        text = stringResource(R.string.onb_restore_chip),
        accent = accent,
        tone = VolnaButtonTone.Neutral,
        onClick = onRestoreBackup,
        leadingContent = { DownloadArrowVectorGlyph(size = 14.dp, color = accent) },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("onboarding-restore-backup"),
    )

    Row(
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = ::openGitHubQuietly)
            .padding(vertical = 4.dp),
    ) {
        Text(
            text = stringResource(R.string.onb_github_quiet_link),
            color = MutedFrostText.copy(alpha = 0.84f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
        )
        Spacer(Modifier.width(5.dp))
        OpenExternalLinkGlyph(size = 11.dp, color = MutedFrostText.copy(alpha = 0.84f))
    }
}

@Composable
private fun VolnaInteractiveWavePlayground(
    hapticIntensity: HapticIntensity,
    accent: Color,
    primaryText: Color,
    isDark: Boolean,
    onSelectHaptic: (HapticIntensity) -> Unit,
) {
    val context = LocalContext.current
    val ripples = remember { mutableStateListOf<WaveTouchRipple>() }
    var touchActive by remember { mutableStateOf(false) }
    var rawTouchX by remember { mutableFloatStateOf(0.5f) }
    var rawTouchY by remember { mutableFloatStateOf(0.5f) }
    var touchCount by remember { mutableIntStateOf(0) }
    var frameClockMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(ripples.size, touchActive) {
        if (ripples.isEmpty() && !touchActive) return@LaunchedEffect
        while (isActive && (ripples.isNotEmpty() || touchActive)) {
            withInfiniteAnimationFrameMillis {
                val now = SystemClock.uptimeMillis()
                frameClockMs = now
                ripples.removeAll { now - it.bornAtMs > 1100L }
            }
        }
    }

    val smoothTouchX by animateFloatAsState(
        targetValue = if (touchActive) rawTouchX else 0.5f,
        animationSpec = waveSpring(dampingRatio = 0.72f, stiffness = 360f),
        label = "toyTouchX",
    )
    val smoothTouchY by animateFloatAsState(
        targetValue = if (touchActive) rawTouchY else 0.5f,
        animationSpec = waveSpring(dampingRatio = 0.72f, stiffness = 360f),
        label = "toyTouchY",
    )
    val touchBoost by animateFloatAsState(
        targetValue = if (touchActive) 1f else 0f,
        animationSpec = waveSpring(dampingRatio = 0.74f, stiffness = 420f),
        label = "toyTouchBoost",
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .onboardingInnerGlassCard(
                accent = accent,
                primaryText = primaryText,
                isDark = isDark,
                highlighted = true,
                cornerDp = 22,
            )
            .padding(14.dp),
    ) {
        // Touch-reactive 120Hz Living Wave Stage (cleanly separated from hint text below so zero overlap or ellipsis!)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = if (isDark) 0.16f + 0.12f * touchBoost else 0.12f + 0.08f * touchBoost),
                            primaryText.copy(alpha = if (isDark) 0.035f else 0.025f),
                        ),
                    ),
                )
                .border(
                    width = 0.9.dp,
                    color = accent.copy(alpha = 0.28f + 0.30f * touchBoost),
                    shape = RoundedCornerShape(16.dp),
                )
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        val w = size.width.coerceAtLeast(1).toFloat()
                        val h = size.height.coerceAtLeast(1).toFloat()
                        rawTouchX = (down.position.x / w).coerceIn(0f, 1f)
                        rawTouchY = (down.position.y / h).coerceIn(0f, 1f)
                        touchActive = true
                        touchCount += 1
                        val nowDown = SystemClock.uptimeMillis()
                        if (ripples.size >= 8) ripples.removeAt(0)
                        ripples.add(WaveTouchRipple(rawTouchX, rawTouchY, nowDown))
                        HapticsEngine.resetAlphabetScrub()
                        HapticsEngine.stage1Snap(context)

                        var lastBucket = (rawTouchX * 12f).toInt()
                        var lastRippleMs = nowDown
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            change.consume()
                            rawTouchX = (change.position.x / w).coerceIn(0f, 1f)
                            rawTouchY = (change.position.y / h).coerceIn(0f, 1f)
                            val bucket = (rawTouchX * 12f).toInt().coerceIn(0, 11)
                            if (bucket != lastBucket) {
                                lastBucket = bucket
                                HapticsEngine.alphabetTick(context, bucket)
                            }
                            val nowMove = SystemClock.uptimeMillis()
                            if (nowMove - lastRippleMs >= 115L) {
                                lastRippleMs = nowMove
                                if (ripples.size >= 8) ripples.removeAt(0)
                                ripples.add(WaveTouchRipple(rawTouchX, rawTouchY, nowMove))
                            }
                        }
                        touchActive = false
                    }
                }
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(98.dp),
            ) {
                VolnaLivingCrestEmblem(
                    accent = accent,
                    primaryText = primaryText,
                    touchOffsetX = (smoothTouchX - 0.5f) * 2f,
                    touchOffsetY = (smoothTouchY - 0.5f) * 2f,
                    touchBoost = touchBoost,
                )

                Canvas(Modifier.fillMaxSize()) {
                    val now = frameClockMs
                    val maxR = size.minDimension * 0.68f
                    ripples.forEach { r ->
                        val age = ((now - r.bornAtMs).coerceAtLeast(0L)) / 1100f
                        if (age < 1f) {
                            val ease = 1f - (1f - age) * (1f - age)
                            val rad = 8.dp.toPx() + maxR * ease
                            val alpha = (1f - age) * 0.50f
                            val center = Offset(r.xNorm * size.width, r.yNorm * size.height)
                            drawCircle(
                                color = accent.copy(alpha = alpha),
                                radius = rad,
                                center = center,
                                style = Stroke(width = (2.2f - 1.2f * age).dp.toPx()),
                            )
                        }
                    }
                }
            }

            // Full-visibility hint text cleanly below the V-Wave (ZERO overlap, ZERO "..." truncation!)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isDark) Color(0xFF070B14).copy(alpha = 0.56f)
                        else Color.White.copy(alpha = 0.76f),
                    )
                    .border(0.75.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    text = if (touchCount == 0) {
                        stringResource(R.string.onb_s1_toy_hint)
                    } else {
                        stringResource(R.string.onb_s1_toy_touched_fmt, touchCount)
                    },
                    color = if (touchCount == 0) primaryText.copy(alpha = 0.90f) else accent,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
            }
        }

        // Symmetrical 1-Row 3-Column Segmented Vibration Selector (Мягко | Чётко | Мощно — never wraps unevenly!)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(R.string.onb_s1_haptic_label),
                color = MutedFrostText,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                listOf(
                    HapticIntensity.SOFT to stringResource(R.string.haptic_soft),
                    HapticIntensity.CRISP to stringResource(R.string.haptic_crisp),
                    HapticIntensity.STRONG to stringResource(R.string.haptic_strong),
                ).forEach { (level, label) ->
                    val selected = hapticIntensity == level
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(13.dp))
                            .background(if (selected) accent.copy(alpha = 0.22f) else primaryText.copy(alpha = 0.055f))
                            .border(
                                width = if (selected) 1.25.dp else 0.75.dp,
                                color = if (selected) accent else primaryText.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(13.dp),
                            )
                            .clickable { onSelectHaptic(level) }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = label,
                            color = if (selected) accent else primaryText,
                            fontSize = 12.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomePillarRow(
    text: String,
    accent: Color,
    primaryText: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f)),
        ) {
            CheckVectorGlyph(size = 12.dp, color = accent)
        }
        Text(
            text = text,
            color = primaryText,
            fontSize = 13.2.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

/**
 * 120Hz animated Volna Brand Emblem rendering the G2 Sculptural V-Wave Monogram
 * cradling the 2x2 Launcher App-Icon Grid with touch-reactive levitation & magnetic tilt.
 */
@Composable
private fun VolnaLivingCrestEmblem(
    accent: Color,
    primaryText: Color,
    touchOffsetX: Float = 0f,
    touchOffsetY: Float = 0f,
    touchBoost: Float = 0f,
) {
    val transition = rememberInfiniteTransition(label = "volnaEmblem")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wavePhase",
    )

    Canvas(modifier = Modifier.fillMaxSize().padding(vertical = 4.dp)) {
        val box = minOf(size.width, size.height)
        val scale = box / 64f
        val ox = (size.width - box) / 2f - 22f * scale + touchOffsetX * 5.5f * scale * touchBoost
        val oy = (size.height - box) / 2f - 22f * scale + touchOffsetY * 3.5f * scale * touchBoost
        fun sx(x: Float) = ox + x * scale
        fun sy(y: Float) = oy + y * scale

        val floatY = sin(phase) * (1.4f + 1.1f * touchBoost)
        val underDrift = sin(phase - 0.9f) * (0.9f + 0.8f * touchBoost)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.24f + 0.18f * touchBoost), Color.Transparent),
                center = Offset(sx(54f), sy(56f)),
                radius = (30f + 5f * touchBoost) * scale,
            ),
            radius = (30f + 5f * touchBoost) * scale,
            center = Offset(sx(54f), sy(56f)),
        )

        val tileR = CornerRadius(2.2f * scale, 2.2f * scale)
        val tileSize = Size(7.4f * scale, 7.4f * scale)
        val spread = 1.6f * touchBoost
        drawRoundRect(
            color = primaryText.copy(alpha = 0.88f),
            topLeft = Offset(sx(42.8f - spread), sy(28.4f - spread)),
            size = tileSize,
            cornerRadius = tileR,
        )
        drawRoundRect(
            color = accent.copy(alpha = 0.58f),
            topLeft = Offset(sx(42.8f - spread * 0.6f), sy(38.2f + spread * 0.4f)),
            size = tileSize,
            cornerRadius = tileR,
        )
        drawRoundRect(
            color = primaryText.copy(alpha = 0.88f),
            topLeft = Offset(sx(52.6f + spread * 0.5f), sy(38.2f + spread * 0.4f)),
            size = tileSize,
            cornerRadius = tileR,
        )

        val heroCx = sx(57.6f + spread * 1.4f + touchOffsetX * 2.2f * touchBoost)
        val heroCy = sy(30.4f + floatY - spread * 1.3f + touchOffsetY * 1.8f * touchBoost)
        val heroW = (7.8f + 1.1f * touchBoost) * scale
        rotate(
            degrees = 14f + sin(phase) * 3.5f + touchOffsetX * 14f * touchBoost,
            pivot = Offset(heroCx, heroCy),
        ) {
            drawRoundRect(
                color = accent,
                topLeft = Offset(heroCx - heroW / 2f, heroCy - heroW / 2f),
                size = Size(heroW, heroW),
                cornerRadius = CornerRadius(2.3f * scale, 2.3f * scale),
            )
        }

        val underWave = Path().apply {
            moveTo(sx(46.4f), sy(78.6f + underDrift))
            cubicTo(sx(53.6f), sy(81.2f + underDrift), sx(60.6f), sy(76.8f + underDrift), sx(66.2f), sy(66.8f + underDrift))
            cubicTo(sx(70.8f), sy(58.6f + underDrift), sx(75.4f), sy(49.4f + underDrift), sx(81.2f), sy(45.2f + underDrift))
            cubicTo(sx(78.8f), sy(51.2f + underDrift), sx(74.2f), sy(60.4f + underDrift), sx(69.4f), sy(68.8f + underDrift))
            cubicTo(sx(62.8f), sy(80.2f + underDrift), sx(54.2f), sy(83.4f + underDrift), sx(46.4f), sy(78.6f + underDrift))
            close()
        }
        drawPath(path = underWave, color = accent.copy(alpha = 0.46f + 0.16f * touchBoost), style = Fill)

        val mainVWave = Path().apply {
            moveTo(sx(25.8f), sy(37.2f))
            cubicTo(sx(28.2f), sy(34.4f), sx(32.8f), sy(35.0f), sx(36.0f), sy(40.6f))
            cubicTo(sx(40.4f), sy(48.3f), sx(47.8f), sy(63.4f), sx(51.6f), sy(63.4f))
            cubicTo(sx(56.2f), sy(63.4f), sx(64.4f), sy(39.2f), sx(71.6f), sy(33.4f))
            cubicTo(sx(76.2f), sy(29.7f), sx(81.2f), sy(31.2f), sx(82.8f), sy(35.8f))
            cubicTo(sx(80.0f), sy(35.4f), sx(76.8f), sy(37.4f), sx(73.6f), sy(43.2f))
            cubicTo(sx(68.0f), sy(53.3f), sx(59.2f), sy(76.6f), sx(51.6f), sy(76.6f))
            cubicTo(sx(44.2f), sy(76.6f), sx(35.8f), sy(55.6f), sx(30.2f), sy(45.2f))
            cubicTo(sx(28.0f), sy(41.1f), sx(26.6f), sy(38.8f), sx(25.8f), sy(37.2f))
            close()
        }
        drawPath(
            path = mainVWave,
            brush = Brush.horizontalGradient(
                colors = listOf(primaryText, primaryText.copy(alpha = 0.94f), accent),
                startX = sx(26f),
                endX = sx(83f),
            ),
            style = Fill,
        )
    }
}

// ============================================================================================
// SLIDE 2: VISUAL LAUNCHER STUDIO, HANDEDNESS & LIVE ATMOSPHERE
// ============================================================================================

private val PLAYABLE_RAIL_LETTERS = listOf("А", "Б", "В", "Г", "Д", "К", "М", "П", "С", "Т", "Я")

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.OnboardingSlideAppearanceAndHand(
    draft: LauncherConfig,
    waveState: WaveLauncherState,
    accent: Color,
    primaryText: Color,
    onUpdateDraft: (LauncherConfig) -> Unit,
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val previewTime = remember { LocalTime.now() }

    val isDynamicBg = draft.theme.background == "aurora"
    val isWallpaperBg = draft.theme.background == "wallpaper"
    val isFixedBg = !isDynamicBg && !isWallpaperBg

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(R.string.onb_s2_title),
            color = primaryText,
            fontSize = 22.sp,
            lineHeight = 27.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = stringResource(R.string.onb_s2_sub),
            color = primaryText.copy(alpha = 0.84f),
            fontSize = 13.5.sp,
            lineHeight = 19.sp,
        )
    }

    // 1. Visual 3-Phone Showcase + Plain-Language "What You Get" Card
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .onboardingInnerGlassCard(
                accent = accent,
                primaryText = primaryText,
                isDark = isDark,
                cornerDp = 22,
            )
            .padding(14.dp),
    ) {
        VolnaLauncherStyleShowcase(
            selectedStyle = draft.home.style,
            accent = accent,
            primaryText = primaryText,
            onSelectStyle = { styleId ->
                onUpdateDraft(draft.copy(home = draft.home.copy(style = styleId)))
            },
        )

        AnimatedContent(
            targetState = draft.home.style,
            transitionSpec = {
                (fadeIn(waveSpring()) + slideInVertically { it / 4 }) togetherWith
                    (fadeOut(tween(130)) + slideOutVertically { -it / 4 }) using
                    SizeTransform(clip = false)
            },
            label = "onbStyleExplain",
        ) { activeStyle ->
            val explanationRes = when (activeStyle) {
                "glass" -> R.string.onb_s2_mode_glass
                "simple" -> R.string.onb_s2_mode_simple
                else -> R.string.onb_s2_mode_wave
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(accent.copy(alpha = if (isDark) 0.13f else 0.10f))
                    .border(0.85.dp, accent.copy(alpha = 0.34f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 13.dp, vertical = 11.dp),
            ) {
                Text(
                    text = stringResource(R.string.onb_s2_what_you_get),
                    color = accent,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(explanationRes),
                    color = primaryText.copy(alpha = 0.92f),
                    fontSize = 13.sp,
                    lineHeight = 18.5.sp,
                )
            }
        }
    }

    // 2. Thumb Handedness + Playable Mini A–Z Thumb Strip Toy
    OnboardingHandAndRailToyCard(
        leftHanded = waveState.ergonomics.leftHanded,
        accent = accent,
        primaryText = primaryText,
        isDark = isDark,
        onSetLeftHanded = { isLeft ->
            HapticsEngine.stage1Snap(context)
            WaveStateRepository.update(context) {
                it.copy(ergonomics = it.ergonomics.copy(leftHanded = isLeft))
            }
        },
    )

    // 3. Live Background & Atmosphere Studio (Updates the Real Sky Behind the Glass!)
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .onboardingInnerGlassCard(
                accent = accent,
                primaryText = primaryText,
                isDark = isDark,
                cornerDp = 22,
            )
            .padding(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.onb_s2_bg_label),
                color = primaryText,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .width(68.dp)
                    .height(30.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(0.9.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
            ) {
                GeminiAtmospherePreviewCanvas(
                    backgroundSetting = draft.theme.background,
                    time = previewTime,
                    isDark = isDark,
                    batteryPercent = 82,
                    isCharging = false,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            VolnaGlassChip(
                text = stringResource(R.string.onb_s2_bg_live),
                selected = isDynamicBg,
                accent = accent,
                onClick = {
                    HapticsEngine.stage1Snap(context)
                    onUpdateDraft(draft.copy(theme = draft.theme.copy(background = "aurora")))
                },
            )
            VolnaGlassChip(
                text = stringResource(R.string.onb_s2_bg_fixed),
                selected = isFixedBg,
                accent = accent,
                onClick = {
                    HapticsEngine.stage1Snap(context)
                    val remembered = waveState.lastFixedBackgroundHex
                        .takeIf { it.startsWith("#") && it.length == 7 }
                        ?: if (isDark) "#0B132B" else "#EEF3FA"
                    val nextHex = if (isFixedBg && draft.theme.background.startsWith("#")) {
                        draft.theme.background
                    } else {
                        remembered
                    }
                    onUpdateDraft(draft.copy(theme = draft.theme.copy(background = nextHex)))
                },
            )
            VolnaGlassChip(
                text = stringResource(R.string.onb_s2_bg_wallpaper),
                selected = isWallpaperBg,
                accent = accent,
                onClick = {
                    HapticsEngine.stage1Snap(context)
                    onUpdateDraft(draft.copy(theme = draft.theme.copy(background = "wallpaper")))
                },
            )
        }

        Text(
            text = stringResource(
                when {
                    isDynamicBg -> R.string.onb_s2_bg_live_desc
                    isWallpaperBg -> R.string.onb_s2_bg_wallpaper_desc
                    else -> R.string.onb_s2_bg_fixed_desc
                },
            ),
            color = MutedFrostText,
            fontSize = 12.5.sp,
            lineHeight = 17.5.sp,
        )

        if (isFixedBg) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                DESIGNER_FIXED_PRESETS.forEach { preset ->
                    OnboardingStudioColorSwatch(
                        hex = preset.hex,
                        label = stringResource(preset.labelRes),
                        selected = draft.theme.background.equals(preset.hex, ignoreCase = true),
                        accent = accent,
                        primaryText = primaryText,
                        onClick = {
                            HapticsEngine.stage1Snap(context)
                            WaveStateRepository.update(context) { st ->
                                st.copy(lastFixedBackgroundHex = preset.hex)
                            }
                            onUpdateDraft(draft.copy(theme = draft.theme.copy(background = preset.hex)))
                        },
                    )
                }
            }
        } else {
            Text(
                text = stringResource(R.string.onb_s2_theme_label),
                color = primaryText,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    "auto" to stringResource(R.string.onb_s2_theme_auto),
                    "dark" to stringResource(R.string.onb_s2_theme_dark),
                    "light" to stringResource(R.string.onb_s2_theme_light),
                ).forEach { (modeId, label) ->
                    VolnaGlassChip(
                        text = label,
                        selected = draft.theme.mode == modeId,
                        accent = accent,
                        onClick = {
                            HapticsEngine.stage1Snap(context)
                            onUpdateDraft(draft.copy(theme = draft.theme.copy(mode = modeId)))
                        },
                    )
                }
            }
        }

        Text(
            text = stringResource(R.string.onb_s2_scale_label),
            color = primaryText,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                0.92f to stringResource(R.string.onb_s2_scale_small),
                1.0f to stringResource(R.string.onb_s2_scale_normal),
                1.12f to stringResource(R.string.onb_s2_scale_large),
            ).forEach { (scale, label) ->
                VolnaGlassChip(
                    text = label,
                    selected = abs(draft.theme.textScale - scale) < 0.03f,
                    accent = accent,
                    onClick = {
                        HapticsEngine.stage1Snap(context)
                        onUpdateDraft(draft.copy(theme = draft.theme.copy(textScale = scale)))
                    },
                )
            }
        }
    }
}

@Composable
private fun OnboardingHandAndRailToyCard(
    leftHanded: Boolean,
    accent: Color,
    primaryText: Color,
    isDark: Boolean,
    onSetLeftHanded: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    var activeLetterIndex by remember { mutableIntStateOf(-1) }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .onboardingInnerGlassCard(
                accent = accent,
                primaryText = primaryText,
                isDark = isDark,
                cornerDp = 22,
            )
            .padding(14.dp),
    ) {
        Text(
            text = stringResource(R.string.onb_s2_hand_label),
            color = primaryText,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VolnaGlassChip(
                text = stringResource(R.string.onb_s2_hand_right),
                selected = !leftHanded,
                accent = accent,
                onClick = { onSetLeftHanded(false) },
            )
            VolnaGlassChip(
                text = stringResource(R.string.onb_s2_hand_left),
                selected = leftHanded,
                accent = accent,
                onClick = { onSetLeftHanded(true) },
            )
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(primaryText.copy(alpha = if (isDark) 0.055f else 0.045f))
                .border(0.8.dp, accent.copy(alpha = 0.26f), RoundedCornerShape(16.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            val w = size.width.coerceAtLeast(1).toFloat()
                            val count = PLAYABLE_RAIL_LETTERS.size
                            var idx = ((down.position.x / w) * count).toInt().coerceIn(0, count - 1)
                            activeLetterIndex = idx
                            HapticsEngine.resetAlphabetScrub()
                            HapticsEngine.alphabetTick(context, idx)

                            while (true) {
                                val ev = awaitPointerEvent()
                                val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                if (!ch.pressed) {
                                    ch.consume()
                                    break
                                }
                                ch.consume()
                                val nextIdx = ((ch.position.x / w) * count).toInt().coerceIn(0, count - 1)
                                if (nextIdx != idx) {
                                    idx = nextIdx
                                    activeLetterIndex = nextIdx
                                    HapticsEngine.alphabetTick(context, nextIdx)
                                }
                            }
                        }
                    },
            ) {
                PLAYABLE_RAIL_LETTERS.forEachIndexed { idx, letter ->
                    val active = idx == activeLetterIndex
                    val scale by animateFloatAsState(
                        targetValue = if (active) 1.24f else 1f,
                        animationSpec = waveSpring(dampingRatio = 0.68f, stiffness = 560f),
                        label = "railLetterScale",
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(25.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .clip(CircleShape)
                            .background(if (active) accent else primaryText.copy(alpha = 0.06f)),
                    ) {
                        Text(
                            text = letter,
                            color = if (active) Color.White else primaryText.copy(alpha = 0.85f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            // Full visible text without ellipsis!
            Text(
                text = if (activeLetterIndex in PLAYABLE_RAIL_LETTERS.indices) {
                    stringResource(R.string.onb_s2_rail_toy_letter_fmt, PLAYABLE_RAIL_LETTERS[activeLetterIndex])
                } else {
                    stringResource(R.string.onb_s2_rail_toy_hint)
                },
                color = if (activeLetterIndex >= 0) accent else MutedFrostText,
                fontSize = 11.8.sp,
                lineHeight = 16.sp,
                fontWeight = if (activeLetterIndex >= 0) FontWeight.SemiBold else FontWeight.Normal,
            )
        }
    }
}

@Composable
private fun OnboardingStudioColorSwatch(
    hex: String,
    label: String,
    selected: Boolean,
    accent: Color,
    primaryText: Color,
    onClick: () -> Unit,
) {
    val baseCol = remember(hex) { parseOnboardingHexColor(hex) }
    val stops = remember(baseCol) { GeminiLivingHorizon.computeFixedDesignerStops(baseCol) }
    val shape = RoundedCornerShape(14.dp)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        modifier = Modifier
            .clip(shape)
            .background(if (selected) accent.copy(alpha = 0.18f) else primaryText.copy(alpha = 0.055f))
            .border(
                width = if (selected) 1.4.dp else 0.8.dp,
                color = if (selected) accent else primaryText.copy(alpha = 0.14f),
                shape = shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
    ) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(CircleShape)
                .then(
                    if (stops.isPureOled) {
                        Modifier.background(Color.Black)
                    } else {
                        Modifier.background(Brush.linearGradient(listOf(stops.zenith, stops.base, stops.deep)))
                    },
                )
                .border(0.8.dp, primaryText.copy(alpha = 0.28f), CircleShape),
        )
        Text(
            text = label,
            color = primaryText,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        )
    }
}

// ============================================================================================
// SLIDE 3: EVERYDAY MAGIC + INTERACTIVE "TAP TO TRY" PLAYGROUND
// ============================================================================================

private enum class EverydayDemoKind {
    PHONE,
    ADDRESS,
    WEBINAR_CALENDAR,
    WRONG_LAYOUT,
    MATH_VOICE,
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.OnboardingSlideSmartEverydayPlayground(
    accent: Color,
    primaryText: Color,
    isDark: Boolean,
) {
    val context = LocalContext.current
    var selectedDemo by remember { mutableStateOf(EverydayDemoKind.PHONE) }
    var tappedActionLabel by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(R.string.onb_s3_title),
            color = primaryText,
            fontSize = 22.sp,
            lineHeight = 27.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = stringResource(R.string.onb_s3_sub),
            color = primaryText.copy(alpha = 0.84f),
            fontSize = 13.5.sp,
            lineHeight = 19.sp,
        )
    }

    // Interactive Sandbox Card
    Column(
        verticalArrangement = Arrangement.spacedBy(11.dp),
        modifier = Modifier
            .fillMaxWidth()
            .onboardingInnerGlassCard(
                accent = accent,
                primaryText = primaryText,
                isDark = isDark,
                highlighted = true,
                cornerDp = 22,
            )
            .padding(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SparkleAiGlyph(size = 15.dp, color = accent)
            Text(
                text = stringResource(R.string.onb_s3_try_badge),
                color = accent,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            listOf(
                EverydayDemoKind.PHONE to stringResource(R.string.onb_s3_demo_phone_chip),
                EverydayDemoKind.ADDRESS to stringResource(R.string.onb_s3_demo_map_chip),
                EverydayDemoKind.WEBINAR_CALENDAR to stringResource(R.string.onb_s3_demo_cal_chip),
                EverydayDemoKind.WRONG_LAYOUT to stringResource(R.string.onb_s3_demo_typo_chip),
                EverydayDemoKind.MATH_VOICE to stringResource(R.string.onb_s3_demo_calc_chip),
            ).forEach { (kind, label) ->
                VolnaGlassChip(
                    text = label,
                    selected = selectedDemo == kind,
                    accent = accent,
                    onClick = {
                        HapticsEngine.stage1Snap(context)
                        selectedDemo = kind
                        tappedActionLabel = null
                    },
                )
            }
        }

        AnimatedContent(
            targetState = selectedDemo,
            transitionSpec = {
                (fadeIn(waveSpring()) + slideInVertically { it / 4 }) togetherWith
                    (fadeOut(tween(120)) + slideOutVertically { -it / 4 }) using
                    SizeTransform(clip = false)
            },
            label = "everydayDemoMorph",
        ) { demo ->
            val sampleText: String
            val titleText: String
            val descText: String
            val actions: List<Pair<String, Color>>

            when (demo) {
                EverydayDemoKind.PHONE -> {
                    sampleText = stringResource(R.string.onb_s3_demo_phone_sample)
                    titleText = stringResource(R.string.onb_s3_demo_phone_title)
                    descText = stringResource(R.string.onb_s3_demo_phone_desc)
                    actions = listOf(
                        stringResource(R.string.onb_s3_demo_act_call) to ConnectedEmerald,
                        stringResource(R.string.onb_s3_demo_act_tg) to Color(0xFF2AABEE),
                        stringResource(R.string.onb_s3_demo_act_wa) to Color(0xFF25D366),
                        stringResource(R.string.onb_s3_demo_act_bank) to Color(0xFFF59E0B),
                    )
                }
                EverydayDemoKind.ADDRESS -> {
                    sampleText = stringResource(R.string.onb_s3_demo_map_sample)
                    titleText = stringResource(R.string.onb_s3_demo_map_title)
                    descText = stringResource(R.string.onb_s3_demo_map_desc)
                    actions = listOf(
                        stringResource(R.string.onb_s3_demo_map_ya) to Color(0xFFFF4433),
                        stringResource(R.string.onb_s3_demo_map_2gis) to Color(0xFF2DBE60),
                        stringResource(R.string.onb_s3_demo_map_gm) to Color(0xFF4285F4),
                    )
                }
                EverydayDemoKind.WRONG_LAYOUT -> {
                    sampleText = stringResource(R.string.onb_s3_demo_typo_sample)
                    titleText = stringResource(R.string.onb_s3_demo_typo_title)
                    descText = stringResource(R.string.onb_s3_demo_typo_desc)
                    actions = listOf(
                        "Telegram" to Color(0xFF2AABEE),
                        "ru ↔ en" to accent,
                    )
                }
                EverydayDemoKind.WEBINAR_CALENDAR -> {
                    sampleText = stringResource(R.string.onb_s3_demo_cal_sample)
                    titleText = stringResource(R.string.onb_s3_demo_cal_title)
                    descText = stringResource(R.string.onb_s3_demo_cal_desc)
                    actions = listOf(
                        stringResource(R.string.onb_s3_demo_cal_join) to ConnectedEmerald,
                        "Телемост / Zoom" to Color(0xFF38BDF8),
                        stringResource(R.string.cal_open_app_btn) to accent,
                    )
                }
                EverydayDemoKind.MATH_VOICE -> {
                    sampleText = stringResource(R.string.onb_s3_demo_calc_sample)
                    titleText = stringResource(R.string.onb_s3_demo_calc_title)
                    descText = stringResource(R.string.onb_s3_demo_calc_desc)
                    actions = listOf(
                        "= 21 960" to ConnectedEmerald,
                        "● 00:08" to accent,
                    )
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(primaryText.copy(alpha = if (isDark) 0.06f else 0.045f))
                    .border(0.85.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
                    .padding(13.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = if (isDark) 0.14f else 0.10f))
                        .padding(horizontal = 11.dp, vertical = 8.dp),
                ) {
                    when (demo) {
                        EverydayDemoKind.PHONE -> PhoneVectorGlyph(size = 15.dp, color = accent)
                        EverydayDemoKind.ADDRESS -> MapPinVectorGlyph(size = 15.dp, color = accent)
                        EverydayDemoKind.WEBINAR_CALENDAR -> CalendarVectorGlyph(size = 15.dp, color = accent)
                        EverydayDemoKind.WRONG_LAYOUT -> SearchGlyph(size = 14.dp, color = accent)
                        EverydayDemoKind.MATH_VOICE -> MicVectorGlyph(size = 15.dp, color = accent)
                    }
                    Text(
                        text = sampleText,
                        color = primaryText,
                        fontSize = 13.8.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    actions.forEach { (actLabel, brandColor) ->
                        val isTapped = tappedActionLabel == actLabel
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isTapped) brandColor.copy(alpha = 0.26f)
                                    else brandColor.copy(alpha = if (isDark) 0.16f else 0.13f),
                                )
                                .border(
                                    width = if (isTapped) 1.3.dp else 0.8.dp,
                                    color = brandColor.copy(alpha = if (isTapped) 0.85f else 0.45f),
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .clickable {
                                    HapticsEngine.stage1Snap(context)
                                    tappedActionLabel = actLabel
                                }
                                .padding(horizontal = 11.dp, vertical = 7.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(brandColor),
                            )
                            Text(
                                text = if (isTapped) "✓ $actLabel" else actLabel,
                                color = primaryText,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                Text(
                    text = titleText,
                    color = primaryText,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = descText,
                    color = MutedFrostText,
                    fontSize = 12.8.sp,
                    lineHeight = 18.sp,
                )
            }
        }
    }

    CraftFeatureCard(
        title = stringResource(R.string.onb_s3_c1_title),
        body = stringResource(R.string.onb_s3_c1_body),
        accent = accent,
        primaryText = primaryText,
        isDark = isDark,
        badgeContent = { OpenExternalLinkGlyph(size = 15.dp, color = accent) },
    )

    CraftFeatureCard(
        title = stringResource(R.string.onb_s3_c2_title),
        body = stringResource(R.string.onb_s3_c2_body),
        accent = accent,
        primaryText = primaryText,
        isDark = isDark,
        badgeContent = { MicVectorGlyph(size = 16.dp, color = accent) },
    )

    CraftFeatureCard(
        title = stringResource(R.string.onb_s3_c3_title),
        body = stringResource(R.string.onb_s3_c3_body),
        accent = accent,
        primaryText = primaryText,
        isDark = isDark,
        badgeContent = { SparkleAiGlyph(size = 15.dp, color = accent) },
    )
}

@Composable
private fun CraftFeatureCard(
    title: String,
    body: String,
    accent: Color,
    primaryText: Color,
    isDark: Boolean,
    badgeContent: @Composable () -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(7.dp),
        modifier = Modifier
            .fillMaxWidth()
            .onboardingInnerGlassCard(
                accent = accent,
                primaryText = primaryText,
                isDark = isDark,
                cornerDp = 20,
            )
            .padding(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = title,
                color = primaryText,
                fontSize = 14.8.sp,
                lineHeight = 19.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
            ) {
                badgeContent()
            }
        }
        Text(
            text = body,
            color = primaryText.copy(alpha = 0.84f),
            fontSize = 13.sp,
            lineHeight = 18.5.sp,
        )
    }
}

// ============================================================================================
// SLIDE 4: CALM FOCUS, BORDERLESS WIDGETS & SMART ASSISTANTS (ZERO GEEK JARGON)
// ============================================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.OnboardingSlideCalmAndCompanions(
    accent: Color,
    primaryText: Color,
    isDark: Boolean,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val holdProgress = remember { Animatable(0f) }
    var holdUnlocked by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(R.string.onb_s4_title),
            color = primaryText,
            fontSize = 22.sp,
            lineHeight = 27.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = stringResource(R.string.onb_s4_sub),
            color = primaryText.copy(alpha = 0.84f),
            fontSize = 13.5.sp,
            lineHeight = 19.sp,
        )
    }

    // 1. Mindful Focus Card with Interactive Hold-to-Pause Tactile Pill
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .onboardingInnerGlassCard(
                accent = accent,
                primaryText = primaryText,
                isDark = isDark,
                highlighted = true,
                cornerDp = 22,
            )
            .padding(15.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            ShieldPrivateGlyph(size = 17.dp, color = accent)
            Text(
                text = stringResource(R.string.onb_s4_focus_title),
                color = primaryText,
                fontSize = 15.2.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Text(
            text = stringResource(R.string.onb_s4_focus_body),
            color = primaryText.copy(alpha = 0.88f),
            fontSize = 13.2.sp,
            lineHeight = 18.8.sp,
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            listOf(
                stringResource(R.string.onb_s4_calm_pills_1),
                stringResource(R.string.onb_s4_calm_pills_2),
                stringResource(R.string.onb_s4_calm_pills_3),
            ).forEach { tag ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(primaryText.copy(alpha = if (isDark) 0.07f else 0.055f))
                        .border(0.75.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(50))
                        .padding(horizontal = 11.dp, vertical = 5.5.dp),
                ) {
                    Text(
                        text = tag,
                        color = primaryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(primaryText.copy(alpha = if (isDark) 0.07f else 0.05f))
                .border(
                    width = 0.9.dp,
                    color = if (holdUnlocked) ConnectedEmerald else accent.copy(alpha = 0.36f),
                    shape = RoundedCornerShape(13.dp),
                )
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        holdUnlocked = false
                        val animJob = scope.launch {
                            val start = SystemClock.uptimeMillis()
                            while (isActive) {
                                val frac = ((SystemClock.uptimeMillis() - start) / 950f).coerceIn(0f, 1f)
                                holdProgress.snapTo(frac)
                                HapticsEngine.mindfulHoldPulse(context, frac)
                                if (frac >= 1f) {
                                    holdUnlocked = true
                                    HapticsEngine.mindfulUnlockRise(context)
                                    break
                                }
                                delay(32L)
                            }
                        }
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                            if (!ch.pressed) {
                                ch.consume()
                                break
                            }
                            ch.consume()
                        }
                        animJob.cancel()
                        if (!holdUnlocked) {
                            scope.launch { holdProgress.animateTo(0f, waveSpring()) }
                        }
                    }
                },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(holdProgress.value.coerceIn(0f, 1f))
                    .background(
                        if (holdUnlocked) ConnectedEmerald.copy(alpha = 0.26f)
                        else accent.copy(alpha = 0.24f),
                    ),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
            ) {
                ClockSnoozeGlyph(
                    size = 14.dp,
                    color = if (holdUnlocked) ConnectedEmerald else accent,
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = if (holdUnlocked) {
                        "✓ " + stringResource(R.string.onb_s4_calm_pills_2)
                    } else {
                        stringResource(R.string.onb_s4_calm_pills_2) + " · 1s"
                    },
                    color = if (holdUnlocked) ConnectedEmerald else primaryText,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }

    // 2. Seamless Widgets & Companion Assistants (Zapomin.ai)
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .onboardingInnerGlassCard(
                accent = accent,
                primaryText = primaryText,
                isDark = isDark,
                cornerDp = 22,
            )
            .padding(15.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            WidgetMiniGlyph(size = 16.dp, color = accent)
            Text(
                text = stringResource(R.string.onb_s4_zapomin_title),
                color = primaryText,
                fontSize = 15.2.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Text(
            text = stringResource(R.string.onb_s4_zapomin_body),
            color = primaryText.copy(alpha = 0.88f),
            fontSize = 13.2.sp,
            lineHeight = 18.8.sp,
        )
    }

    // 3. Battery & Calm Sleep Guarantee
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp),
        modifier = Modifier
            .fillMaxWidth()
            .onboardingInnerGlassCard(
                accent = ConnectedEmerald,
                primaryText = primaryText,
                isDark = isDark,
                cornerDp = 20,
            )
            .padding(14.dp),
    ) {
        SparkleAiGlyph(size = 16.dp, color = ConnectedEmerald)
        Text(
            text = stringResource(R.string.onb_s4_sla_note),
            color = primaryText.copy(alpha = 0.86f),
            fontSize = 12.8.sp,
            lineHeight = 18.sp,
            modifier = Modifier.weight(1f),
        )
    }
}

// ============================================================================================
// SLIDE 5: FULL-FUNCTIONALITY READINESS CHECKLIST + STARTING FAVORITES
// ============================================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.OnboardingSlideReadinessAndFavorites(
    allApps: List<AppEntry>,
    draft: LauncherConfig,
    waveState: WaveLauncherState,
    isDefaultLauncher: Boolean,
    accent: Color,
    primaryText: Color,
    onUpdateDraft: (LauncherConfig) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val isDark = LocalIsDarkTheme.current
    val density = LocalDensity.current
    val iconPx = remember(density) { with(density) { 24.dp.roundToPx() } }

    var probedDefaultHome by remember(isDefaultLauncher) {
        mutableStateOf(isDefaultLauncher || isCurrentPackageDefaultLauncher(context))
    }
    val notifConnected by LauncherNotificationHub.connected.collectAsState()
    var notifListenerAllowed by remember(notifConnected) {
        mutableStateOf(notifConnected || LauncherNotificationHub.isListenerAllowed(context))
    }
    var calendarGranted by remember { mutableStateOf(VolnaCalendarAgendaBridge.hasCalendarPermission(context)) }
    var micGranted by remember { mutableStateOf(GigaTranscribeManager.hasMicPermission(context)) }
    val gigaModelState by GigaTranscribeManager.modelState.collectAsState()
    var contactsGranted by remember { mutableStateOf(ContactResolver.hasContactsPermission(context)) }
    var accConnected by remember { mutableStateOf(LauncherAccessibilityService.isConnected()) }
    var restrictedGuideTarget by remember { mutableStateOf<RestrictedAccessTarget?>(null) }

    fun refreshAllReadinessStates() {
        probedDefaultHome = isCurrentPackageDefaultLauncher(context)
        notifListenerAllowed = notifConnected || LauncherNotificationHub.isListenerAllowed(context)
        calendarGranted = VolnaCalendarAgendaBridge.hasCalendarPermission(context)
        VolnaCalendarAgendaBridge.refresh(context)
        micGranted = GigaTranscribeManager.hasMicPermission(context)
        contactsGranted = ContactResolver.hasContactsPermission(context)
        accConnected = LauncherAccessibilityService.isConnected()
        GigaTranscribeManager.refreshModelState(context)
    }

    LaunchedEffect(isDefaultLauncher, notifConnected) {
        probedDefaultHome = isDefaultLauncher || isCurrentPackageDefaultLauncher(context)
        notifListenerAllowed = notifConnected || LauncherNotificationHub.isListenerAllowed(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshAllReadinessStates()
                scope.launch {
                    delay(260L)
                    refreshAllReadinessStates()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val homeRoleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        refreshAllReadinessStates()
    }

    val requestMicLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        micGranted = granted || GigaTranscribeManager.hasMicPermission(context)
        if (micGranted && gigaModelState !is GigaModelState.Ready && gigaModelState !is GigaModelState.Downloading) {
            GigaTranscribeManager.startDownload(context, waveState.gigaModelUrl)
        }
    }

    val requestCalendarLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        calendarGranted = granted || VolnaCalendarAgendaBridge.hasCalendarPermission(context)
        if (calendarGranted) {
            WaveStateRepository.update(context) { it.copy(showHomeCalendarAgenda = true) }
            VolnaCalendarAgendaBridge.refresh(context)
        }
    }

    val requestContactsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        contactsGranted = granted || ContactResolver.hasContactsPermission(context)
    }

    fun requestDefaultHomeLauncher() {
        HapticsEngine.stage1Snap(context)
        WaveStateRepository.update(context) { it.copy(onboardingStep = ONBOARDING_PAGE_COUNT - 1) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val rm = context.getSystemService(RoleManager::class.java)
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
                val launched = runCatching {
                    homeRoleLauncher.launch(rm.createRequestRoleIntent(RoleManager.ROLE_HOME))
                    true
                }.getOrDefault(false)
                if (launched) return
            }
        }
        runCatching {
            context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    val voiceFullyReady = micGranted && gigaModelState is GigaModelState.Ready
    val readiness = remember(
        probedDefaultHome,
        notifListenerAllowed,
        calendarGranted,
        voiceFullyReady,
        contactsGranted,
        accConnected,
    ) {
        OnboardingReadinessSnapshot(
            isDefaultHome = probedDefaultHome,
            notificationsReady = notifListenerAllowed,
            calendarReady = calendarGranted,
            offlineVoiceReady = voiceFullyReady,
            contactsReady = contactsGranted,
            doubleTapLockReady = accConnected,
        )
    }

    val animatedProgress by animateFloatAsState(
        targetValue = readiness.progressFraction,
        animationSpec = waveSpring(dampingRatio = 0.82f, stiffness = 420f),
        label = "onbReadinessBar",
    )

    val currentFavs = remember(waveState.favorites, draft.home.favorites, allApps) {
        val raw = if (waveState.favorites.isNotEmpty()) waveState.favorites else draft.home.favorites
        if (raw.isNotEmpty()) {
            raw
        } else {
            allApps.map { it.packageName }.filter { it in COMMON_MESSENGER_AND_DAILY_FAVORITES }.take(6)
        }
    }
    val focusManager = LocalFocusManager.current
    val fontFamily = LocalLauncherFontFamily.current
    var searchQuery by remember { mutableStateOf("") }

    val distinctApps = remember(allApps) { allApps.distinctBy { it.packageName } }
    val preIndexedApps = remember(distinctApps, waveState.customNames) {
        RuEnSearchMatcher.preIndex(
            items = distinctApps,
            originalLabel = { it.label },
            customLabel = { waveState.customNames[it.packageName] },
            packageName = { it.packageName },
        )
    }
    val displayedApps = remember(distinctApps, preIndexedApps, currentFavs, searchQuery) {
        val clean = searchQuery.trim()
        if (clean.isEmpty()) {
            val selectedEntries = currentFavs.mapNotNull { pkg -> distinctApps.firstOrNull { it.packageName == pkg } }
            val common = distinctApps.filter { it.packageName in COMMON_MESSENGER_AND_DAILY_FAVORITES && it.packageName !in currentFavs }
            val others = distinctApps.filter {
                it.packageName !in COMMON_MESSENGER_AND_DAILY_FAVORITES &&
                    it.packageName !in currentFavs &&
                    (!it.isSystem || it.isUpdatedSystem)
            }
            (selectedEntries + common + others).take(16)
        } else {
            RuEnSearchMatcher.rankPreIndexed(preIndexedApps, clean).take(24).map { it.item }
        }
    }

    restrictedGuideTarget?.let { target ->
        WaveRestrictedSettingsDialog(
            target = target,
            accent = accent,
            onDismiss = {
                restrictedGuideTarget = null
                refreshAllReadinessStates()
            },
        )
    }

    // Header + Readiness Progress Meter
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.onb_s5_title),
                color = primaryText,
                fontSize = 22.sp,
                lineHeight = 27.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (readiness.isDefaultHome) ConnectedEmerald.copy(alpha = 0.20f)
                        else accent.copy(alpha = 0.18f),
                    )
                    .border(
                        width = 0.9.dp,
                        color = if (readiness.isDefaultHome) ConnectedEmerald else accent.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(50),
                    )
                    .padding(horizontal = 11.dp, vertical = 5.dp),
            ) {
                Text(
                    text = stringResource(R.string.onb_s5_progress_fmt, readiness.completedCount, readiness.totalCount),
                    color = if (readiness.isDefaultHome) ConnectedEmerald else accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    softWrap = false,
                )
            }
        }

        Text(
            text = stringResource(R.string.onb_s5_sub),
            color = primaryText.copy(alpha = 0.84f),
            fontSize = 13.5.sp,
            lineHeight = 19.sp,
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(primaryText.copy(alpha = 0.14f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(animatedProgress.coerceAtLeast(0.06f))
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(accent, if (readiness.isDefaultHome) ConnectedEmerald else accent),
                        ),
                    ),
            )
        }
    }

    // SECTION 1: REQUIRED STEP (Make Volna Default Home Screen)
    Text(
        text = stringResource(R.string.onb_s5_sec_required),
        color = primaryText,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
    )

    OnboardingChecklistItemCard(
        title = stringResource(R.string.onb_s5_chk_home_title),
        whyText = stringResource(R.string.onb_s5_chk_home_why),
        isDone = readiness.isDefaultHome,
        isRequired = true,
        buttonText = stringResource(
            if (readiness.isDefaultHome) R.string.onb_s5_default_ok else R.string.onb_s5_default_btn,
        ),
        accent = accent,
        primaryText = primaryText,
        isDark = isDark,
        icon = { col -> SlidersVectorGlyph(size = 16.dp, color = col) },
        onActionClick = ::requestDefaultHomeLauncher,
    )

    // SECTION 2: OPTIONAL EXTRAS & WHY EACH ONE FEELS GREAT
    Text(
        text = stringResource(R.string.onb_s5_sec_optional),
        color = primaryText,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
    )

    OnboardingChecklistItemCard(
        title = stringResource(R.string.onb_s5_chk_notif_title),
        whyText = stringResource(R.string.onb_s5_chk_notif_why),
        isDone = readiness.notificationsReady,
        isRequired = false,
        buttonText = stringResource(
            if (readiness.notificationsReady) R.string.onb_s5_notif_ok else R.string.onb_s5_notif_btn,
        ),
        accent = accent,
        primaryText = primaryText,
        isDark = isDark,
        icon = { col -> HeadphonesVectorGlyph(size = 16.dp, color = col) },
        onActionClick = {
            HapticsEngine.stage1Snap(context)
            WaveStateRepository.update(context) { it.copy(onboardingStep = ONBOARDING_PAGE_COUNT - 1) }
            LauncherNotificationHub.ensureComponentEnabled(context)
            if (!readiness.notificationsReady && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                restrictedGuideTarget = RestrictedAccessTarget.NOTIFICATIONS
            } else {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
            }
        },
    )

    OnboardingChecklistItemCard(
        title = stringResource(R.string.onb_s5_chk_cal_title),
        whyText = stringResource(R.string.onb_s5_chk_cal_why),
        isDone = readiness.calendarReady,
        isRequired = false,
        buttonText = stringResource(
            if (readiness.calendarReady) R.string.onb_s5_cal_ok else R.string.onb_s5_cal_btn,
        ),
        accent = accent,
        primaryText = primaryText,
        isDark = isDark,
        icon = { col -> CalendarVectorGlyph(size = 16.dp, color = col) },
        onActionClick = {
            HapticsEngine.stage1Snap(context)
            if (!readiness.calendarReady) {
                requestCalendarLauncher.launch(Manifest.permission.READ_CALENDAR)
            }
        },
    )

    val dlState = gigaModelState as? GigaModelState.Downloading
    val voiceButtonLabel = when {
        voiceFullyReady -> stringResource(R.string.onb_s5_voice_ok)
        !micGranted -> stringResource(R.string.onb_s5_voice_mic_btn)
        dlState != null -> stringResource(R.string.onb_s5_voice_cancel_btn)
        else -> stringResource(R.string.onb_s5_voice_dl_btn)
    }
    OnboardingChecklistItemCard(
        title = stringResource(R.string.onb_s5_chk_voice_title),
        whyText = stringResource(R.string.onb_s5_chk_voice_why),
        isDone = voiceFullyReady,
        isRequired = false,
        buttonText = voiceButtonLabel,
        accent = accent,
        primaryText = primaryText,
        isDark = isDark,
        downloadProgressText = dlState?.let {
            stringResource(
                R.string.onb_s5_voice_downloading_fmt,
                it.progressPercent,
                it.downloadedMb,
                it.totalMb.coerceAtLeast(it.downloadedMb.coerceAtLeast(1)),
            )
        },
        downloadProgressFraction = dlState?.let { (it.progressPercent.coerceIn(0, 100)) / 100f },
        icon = { col -> MicVectorGlyph(size = 16.dp, color = col) },
        onActionClick = {
            HapticsEngine.stage1Snap(context)
            when {
                !micGranted -> requestMicLauncher.launch(Manifest.permission.RECORD_AUDIO)
                dlState != null -> GigaTranscribeManager.cancelDownload(context)
                !voiceFullyReady -> GigaTranscribeManager.startDownload(context, waveState.gigaModelUrl)
            }
        },
    )

    OnboardingChecklistItemCard(
        title = stringResource(R.string.onb_s5_chk_contacts_title),
        whyText = stringResource(R.string.onb_s5_chk_contacts_why),
        isDone = readiness.contactsReady,
        isRequired = false,
        buttonText = stringResource(
            if (readiness.contactsReady) R.string.onb_s5_contacts_ok else R.string.onb_s5_contacts_btn,
        ),
        accent = accent,
        primaryText = primaryText,
        isDark = isDark,
        icon = { col -> UserContactGlyph(size = 16.dp, color = col) },
        onActionClick = {
            HapticsEngine.stage1Snap(context)
            if (!readiness.contactsReady) {
                requestContactsLauncher.launch(Manifest.permission.READ_CONTACTS)
            }
        },
    )

    OnboardingChecklistItemCard(
        title = stringResource(R.string.onb_s5_chk_lock_title),
        whyText = stringResource(R.string.onb_s5_chk_lock_why),
        isDone = readiness.doubleTapLockReady,
        isRequired = false,
        buttonText = stringResource(
            if (readiness.doubleTapLockReady) R.string.onb_s5_lock_ok else R.string.onb_s5_lock_btn,
        ),
        accent = accent,
        primaryText = primaryText,
        isDark = isDark,
        icon = { col -> ShieldPrivateGlyph(size = 16.dp, color = col) },
        onActionClick = {
            HapticsEngine.stage1Snap(context)
            WaveStateRepository.update(context) { it.copy(onboardingStep = ONBOARDING_PAGE_COUNT - 1) }
            LauncherAccessibilityService.ensureEnabledInManifest(context, true)
            if (!readiness.doubleTapLockReady && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                restrictedGuideTarget = RestrictedAccessTarget.ACCESSIBILITY
            } else {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
            }
        },
    )

    // SECTION 3: STARTING FAVORITE APPS PICKER
    if (distinctApps.isNotEmpty()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .onboardingInnerGlassCard(
                    accent = accent,
                    primaryText = primaryText,
                    isDark = isDark,
                    cornerDp = 22,
                )
                .padding(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.onb_s5_favs_label),
                    color = primaryText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                if (currentFavs.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.app_picker_selected_fmt, currentFavs.size),
                        color = accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Text(
                text = stringResource(R.string.onb_s5_favs_sub),
                color = MutedFrostText,
                fontSize = 12.5.sp,
                lineHeight = 17.5.sp,
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(21.dp))
                    .background(primaryText.copy(alpha = if (isDark) 0.08f else 0.06f))
                    .border(0.85.dp, accent.copy(alpha = 0.30f), RoundedCornerShape(21.dp))
                    .padding(horizontal = 13.dp),
            ) {
                SearchGlyph(size = 14.dp, color = accent)
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = stringResource(R.string.app_picker_search_hint),
                            color = MutedFrostText,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = primaryText,
                            fontSize = 13.5.sp,
                            fontFamily = fontFamily,
                        ),
                        cursorBrush = SolidColor(accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding-app-search"),
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(primaryText.copy(alpha = 0.10f))
                            .clickable {
                                HapticsEngine.stage1Snap(context)
                                searchQuery = ""
                            },
                    ) {
                        CloseGlyph(size = 8.5.dp, color = primaryText)
                    }
                }
            }

            if (displayedApps.isEmpty()) {
                Text(
                    text = stringResource(R.string.app_picker_no_results),
                    color = MutedFrostText,
                    fontSize = 12.5.sp,
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    displayedApps.forEach { app ->
                        val picked = app.packageName in currentFavs
                        val bmp = rememberAppIcon(app, iconPx)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (picked) accent.copy(alpha = 0.22f) else primaryText.copy(alpha = 0.06f))
                                .border(
                                    width = if (picked) 1.25.dp else 0.7.dp,
                                    color = if (picked) accent else primaryText.copy(alpha = 0.13f),
                                    shape = RoundedCornerShape(14.dp),
                                )
                                .clickable {
                                    HapticsEngine.stage1Snap(context)
                                    val next = if (picked) {
                                        currentFavs - app.packageName
                                    } else {
                                        (currentFavs + app.packageName).distinct()
                                    }
                                    WaveStateRepository.update(context) { it.copy(favorites = next) }
                                    onUpdateDraft(draft.copy(home = draft.home.copy(favorites = next)))
                                }
                                .padding(horizontal = 11.dp, vertical = 7.5.dp),
                        ) {
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = app.label,
                                    modifier = Modifier.size(19.dp).clip(RoundedCornerShape(5.dp)),
                                )
                            }
                            Text(
                                text = waveState.customNames[app.packageName]?.takeIf { it.isNotBlank() } ?: app.label,
                                color = primaryText,
                                fontSize = 12.5.sp,
                                fontWeight = if (picked) FontWeight.SemiBold else FontWeight.Normal,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingChecklistItemCard(
    title: String,
    whyText: String,
    isDone: Boolean,
    isRequired: Boolean,
    buttonText: String,
    accent: Color,
    primaryText: Color,
    isDark: Boolean,
    downloadProgressText: String? = null,
    downloadProgressFraction: Float? = null,
    icon: @Composable (Color) -> Unit,
    onActionClick: () -> Unit,
) {
    val badgeColor = when {
        isDone -> ConnectedEmerald
        isRequired -> accent
        else -> MutedFrostText
    }
    val badgeLabel = when {
        isDone -> "✓ " + stringResource(R.string.onb_s5_badge_done)
        isRequired -> stringResource(R.string.onb_s5_badge_required)
        else -> stringResource(R.string.onb_s5_badge_optional)
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(9.dp),
        modifier = Modifier
            .fillMaxWidth()
            .onboardingInnerGlassCard(
                accent = if (isDone) ConnectedEmerald else accent,
                primaryText = primaryText,
                isDark = isDark,
                highlighted = (isRequired && !isDone) || isDone,
                cornerDp = 20,
            )
            .padding(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(
                        if (isDone) ConnectedEmerald.copy(alpha = 0.18f)
                        else accent.copy(alpha = 0.15f),
                    ),
            ) {
                if (isDone) {
                    CheckVectorGlyph(size = 15.dp, color = ConnectedEmerald)
                } else {
                    icon(accent)
                }
            }

            Text(
                text = title,
                color = primaryText,
                fontSize = 14.8.sp,
                lineHeight = 19.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        when {
                            isDone -> ConnectedEmerald.copy(alpha = 0.18f)
                            isRequired -> accent.copy(alpha = 0.18f)
                            else -> primaryText.copy(alpha = 0.08f)
                        },
                    )
                    .border(
                        width = 0.8.dp,
                        color = when {
                            isDone -> ConnectedEmerald.copy(alpha = 0.55f)
                            isRequired -> accent.copy(alpha = 0.45f)
                            else -> primaryText.copy(alpha = 0.14f)
                        },
                        shape = RoundedCornerShape(50),
                    )
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = badgeLabel,
                    color = badgeColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    softWrap = false,
                )
            }
        }

        Text(
            text = whyText,
            color = primaryText.copy(alpha = 0.84f),
            fontSize = 13.sp,
            lineHeight = 18.5.sp,
        )

        if (downloadProgressText != null && downloadProgressFraction != null) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = downloadProgressText,
                    color = accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(primaryText.copy(alpha = 0.12f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(downloadProgressFraction.coerceIn(0.04f, 1f))
                            .clip(CircleShape)
                            .background(accent),
                    )
                }
            }
        }

        VolnaGlassButton(
            text = buttonText,
            accent = accent,
            tone = when {
                isDone -> VolnaButtonTone.Connected
                isRequired -> VolnaButtonTone.Tinted
                else -> VolnaButtonTone.Neutral
            },
            onClick = onActionClick,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

// ============================================================================================
// SETTINGS CATEGORY 7 — "О ПРОЕКТЕ" / "ABOUT VOLNA" (PRESERVED FOR WAVESETTINGSSHEET)
// ============================================================================================

@Composable
fun AboutVolnaSettingsSection(
    accent: Color,
    primaryText: Color,
    onReplayOnboarding: () -> Unit,
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val versionName = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0"
        }.getOrDefault("1.0.0")
    }

    fun openOfficialUrl(url: String) {
        HapticsEngine.stage1Snap(context)
        val opened = runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            true
        }.getOrDefault(false)
        if (!opened) {
            ExternalRouters.openUrlAnonymously(context, url)
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .specularGlass(
                RoundedCornerShape(22.dp),
                accentTint = accent,
                fillAlpha = if (isDark) 0.60f else 0.74f,
                cornerRadiusDp = 22.dp,
            )
            .padding(horizontal = 16.dp, vertical = 16.dp)
            .testTag("about-volna-header"),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(88.dp),
        ) {
            VolnaLivingCrestEmblem(accent = accent, primaryText = primaryText)
        }

        Text(
            text = stringResource(R.string.app_name),
            color = primaryText,
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
        )

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(primaryText.copy(alpha = 0.08f))
                .padding(horizontal = 12.dp, vertical = 4.dp),
        ) {
            Text(
                text = "v$versionName · ${context.packageName}",
                color = MutedFrostText,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
            )
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(accent.copy(alpha = if (isDark) 0.16f else 0.13f))
                .border(0.8.dp, accent.copy(alpha = 0.30f), RoundedCornerShape(50))
                .padding(horizontal = 12.dp, vertical = 5.dp),
        ) {
            Text(
                text = stringResource(R.string.onb_badge_foss),
                color = accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .specularGlass(
                RoundedCornerShape(20.dp),
                accentTint = accent,
                fillAlpha = if (isDark) 0.85f else 0.91f,
                cornerRadiusDp = 20.dp,
            )
            .padding(14.dp),
    ) {
        Text(
            text = stringResource(R.string.about_studio_title),
            color = primaryText,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = stringResource(R.string.about_studio_body),
            color = MutedFrostText,
            fontSize = 13.sp,
            lineHeight = 19.sp,
        )

        AboutExternalLinkRow(
            title = stringResource(R.string.about_github_title),
            subtitle = stringResource(R.string.about_github_sub),
            accent = accent,
            primaryText = primaryText,
            testTag = "about-link-github",
            onClick = { openOfficialUrl("https://github.com/Alot-Studio/volna-launcher") },
        )

        AboutExternalLinkRow(
            title = stringResource(R.string.about_website_title),
            subtitle = stringResource(R.string.about_website_sub),
            accent = accent,
            primaryText = primaryText,
            testTag = "about-link-alot-studio",
            onClick = { openOfficialUrl("https://alot.studio") },
        )

        AboutExternalLinkRow(
            title = stringResource(R.string.about_zapomin_title),
            subtitle = stringResource(R.string.about_zapomin_sub),
            accent = accent,
            primaryText = primaryText,
            testTag = "about-link-zapomin",
            onClick = { openOfficialUrl("https://zapomin.ai") },
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(accent.copy(alpha = if (isDark) 0.20f else 0.15f))
                .clickable {
                    HapticsEngine.stage1Snap(context)
                    onReplayOnboarding()
                }
                .padding(vertical = 11.dp, horizontal = 14.dp)
                .testTag("about-replay-onboarding-btn"),
        ) {
            SparkleAiGlyph(size = 14.dp, color = accent)
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.onb_replay_btn),
                color = primaryText,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .specularGlass(
                RoundedCornerShape(18.dp),
                accentTint = accent,
                fillAlpha = if (isDark) 0.52f else 0.66f,
                cornerRadiusDp = 18.dp,
            )
            .padding(14.dp),
    ) {
        Text(
            text = stringResource(R.string.about_credits_title),
            color = primaryText,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = stringResource(R.string.about_credits_body),
            color = MutedFrostText,
            fontSize = 12.2.sp,
            lineHeight = 18.sp,
        )
    }
}

@Composable
private fun AboutExternalLinkRow(
    title: String,
    subtitle: String,
    accent: Color,
    primaryText: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(primaryText.copy(alpha = 0.06f))
            .border(0.75.dp, accent.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 10.dp)
            .testTag(testTag),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = primaryText,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = subtitle,
                color = MutedFrostText,
                fontSize = 11.5.sp,
            )
        }
        ChevronRightGlyph(size = 14.dp, color = accent)
    }
}
