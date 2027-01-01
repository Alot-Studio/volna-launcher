package studio.alot.volna.launcher.home.wave

import android.Manifest
import android.content.pm.ShortcutInfo
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.positionInRoot
import android.content.Context
import android.content.res.Configuration
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import kotlin.math.roundToInt
import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import studio.alot.volna.launcher.core.VoiceWordAnimEvent
import studio.alot.volna.launcher.core.VoiceWordChangeKind
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.ui.layout.onSizeChanged
import studio.alot.volna.launcher.theme.ephemeralLiveGlass
import studio.alot.volna.launcher.theme.volnaTintedGlassSurface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import studio.alot.volna.launcher.R
import studio.alot.volna.launcher.core.AppEntry
import studio.alot.volna.launcher.core.AppStoreKind
import studio.alot.volna.launcher.core.ClipboardAnalyzer
import studio.alot.volna.launcher.core.ClipboardInsight
import studio.alot.volna.launcher.core.LauncherNotificationHub
import studio.alot.volna.launcher.plugins.VolnaClipboardPluginActionsRow
import studio.alot.volna.launcher.core.ContactResolver
import studio.alot.volna.launcher.core.ExternalRouters
import studio.alot.volna.launcher.core.GigaModelState
import studio.alot.volna.launcher.core.GigaTranscribeManager
import studio.alot.volna.launcher.core.GigaVoiceState
import studio.alot.volna.launcher.core.HapticsEngine
import studio.alot.volna.launcher.core.InstalledAppStore
import studio.alot.volna.launcher.core.LauncherConfig
import studio.alot.volna.launcher.core.LocalVolnaPosture
import studio.alot.volna.launcher.core.PreIndexedCandidate
import studio.alot.volna.launcher.core.ResolvedContact
import android.provider.Telephony
import androidx.compose.ui.layout.ContentScale
import studio.alot.volna.launcher.core.ContactMessengerAccount
import studio.alot.volna.launcher.core.NormalizedPhone
import studio.alot.volna.launcher.core.PhoneMessengerTarget
import studio.alot.volna.launcher.core.SearchableContact
import studio.alot.volna.launcher.core.RuEnSearchMatcher
import studio.alot.volna.launcher.core.Shortcuts
import studio.alot.volna.launcher.core.WaveStateRepository
import studio.alot.volna.launcher.core.openApp
import studio.alot.volna.launcher.core.rememberAppIcon
import studio.alot.volna.launcher.theme.VolnaStatusBarFrostCanopy
import studio.alot.volna.launcher.theme.topSafeBlurStrength
import studio.alot.volna.launcher.theme.volnaProgressiveSafeAreaBlur
import studio.alot.volna.launcher.home.HiddenAppsNote
import studio.alot.volna.launcher.plugins.HostedCommandPreview
import studio.alot.volna.launcher.plugins.VolnaPluginHost
import studio.alot.volna.launcher.plugins.VolnaSearchCommandPreviewSection
import studio.alot.volna.launcher.home.PrivateAppsButton
import studio.alot.volna.launcher.home.glass.CloseGlyph
import studio.alot.volna.launcher.home.glass.SearchGlyph
import studio.alot.volna.launcher.theme.LocalIsDarkTheme
import studio.alot.volna.launcher.theme.LocalLauncherFontFamily
import studio.alot.volna.launcher.theme.MutedFrostText
import studio.alot.volna.launcher.theme.VolnaCompactActionPill
import studio.alot.volna.launcher.theme.ObsidianSurface
import studio.alot.volna.launcher.theme.adaptivePrimaryTextColor
import studio.alot.volna.launcher.theme.adaptiveIconJewelFrame
import studio.alot.volna.launcher.theme.specularGlass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Predicts software keyboard availability, exact docking elevation, and first-search onboarding state
 * for Pull-to-Search and Tap-to-Search so the unified search capsule never drops back to the bottom
 * while waiting for `WindowInsets.ime`, and progressively retires onboarding hints after first use.
 */
internal object VolnaSearchImeDockPredictor {
    private const val PREFS_NAME = "volna_search_ime_metrics"
    private const val KEY_HAS_COMPLETED_SEARCH = "has_completed_first_search"

    internal data class WellDockPlan(
        val initialHoldPx: Float,
        val targetDockPx: Float,
    )

    fun willSoftKeyboardOpen(
        isVoiceSessionActive: Boolean,
        keyboardType: Int,
        hardKeyboardHidden: Int,
        showImeWithHardKeyboard: Boolean,
        hasEnabledIme: Boolean,
    ): Boolean {
        if (isVoiceSessionActive || !hasEnabledIme) return false
        val physicalKeyboardSuppressesIme = keyboardType != Configuration.KEYBOARD_NOKEYS &&
            hardKeyboardHidden == Configuration.HARDKEYBOARDHIDDEN_NO &&
            !showImeWithHardKeyboard
        return !physicalKeyboardSuppressesIme
    }

    fun willSoftKeyboardOpen(
        context: Context,
        configuration: Configuration,
        isVoiceSessionActive: Boolean,
    ): Boolean {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        val hasEnabledIme = runCatching {
            imm?.enabledInputMethodList?.isNotEmpty() ?: true
        }.getOrDefault(true)
        val showImeWithHard = runCatching {
            Settings.Secure.getInt(context.contentResolver, "show_ime_with_hard_keyboard", 0) != 0
        }.getOrDefault(false)
        return willSoftKeyboardOpen(
            isVoiceSessionActive = isVoiceSessionActive,
            keyboardType = configuration.keyboard,
            hardKeyboardHidden = configuration.hardKeyboardHidden,
            showImeWithHardKeyboard = showImeWithHard,
            hasEnabledIme = hasEnabledIme,
        )
    }

    fun shouldShowOnboardingWellHints(
        hasCompletedSearchPref: Boolean,
        hasRecentSearchHistory: Boolean,
    ): Boolean = !hasCompletedSearchPref && !hasRecentSearchHistory

    fun hasCompletedFirstSearch(context: Context): Boolean = runCatching {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_HAS_COMPLETED_SEARCH, false)
    }.getOrDefault(false)

    fun markFirstSearchCompleted(context: Context) {
        runCatching {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_HAS_COMPLETED_SEARCH, true)
                .apply()
        }
    }

    fun bucketKey(orientation: Int, screenWidthDp: Int, screenHeightDp: Int): String {
        val wBucket = screenWidthDp.coerceAtLeast(1) / 80
        val hBucket = screenHeightDp.coerceAtLeast(1) / 80
        return "ime_lift_px_${orientation}_${wBucket}_${hBucket}"
    }

    fun orientationFallbackKey(orientation: Int): String = "ime_lift_px_orient_$orientation"

    fun sanitizeMeasuredImeLiftPx(
        measuredLiftPx: Float,
        usableHeightPx: Float,
        densityScale: Float,
    ): Float? {
        if (!measuredLiftPx.isFinite()) return null
        val scale = densityScale.coerceAtLeast(0.75f)
        val minValidPx = 120f * scale
        val maxValidPx = (usableHeightPx * 0.74f).coerceAtLeast(220f * scale)
        return if (measuredLiftPx in minValidPx..maxValidPx) measuredLiftPx else null
    }

    fun estimateFallbackImeLiftPx(
        usableHeightPx: Float,
        densityScale: Float,
        isLandscape: Boolean,
    ): Float {
        val scale = densityScale.coerceAtLeast(0.75f)
        val safeUsable = usableHeightPx.coerceAtLeast(360f * scale)
        return if (isLandscape) {
            (safeUsable * 0.43f).coerceIn(176f * scale, 268f * scale)
        } else {
            (safeUsable * 0.37f).coerceIn(248f * scale, 344f * scale)
        }
    }

    fun readCachedImeLiftPx(
        context: Context,
        orientation: Int,
        screenWidthDp: Int,
        screenHeightDp: Int,
        usableHeightPx: Float,
        densityScale: Float,
    ): Float? = runCatching {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val exactKey = bucketKey(orientation, screenWidthDp, screenHeightDp)
        val raw = if (prefs.contains(exactKey)) {
            prefs.getFloat(exactKey, -1f)
        } else {
            val orientKey = orientationFallbackKey(orientation)
            if (prefs.contains(orientKey)) prefs.getFloat(orientKey, -1f) else -1f
        }
        if (raw > 0f) sanitizeMeasuredImeLiftPx(raw, usableHeightPx, densityScale) else null
    }.getOrNull()

    fun writeCachedImeLiftPx(
        context: Context,
        orientation: Int,
        screenWidthDp: Int,
        screenHeightDp: Int,
        measuredLiftPx: Float,
        usableHeightPx: Float,
        densityScale: Float,
    ): Boolean {
        val valid = sanitizeMeasuredImeLiftPx(measuredLiftPx, usableHeightPx, densityScale) ?: return false
        return runCatching {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val exactKey = bucketKey(orientation, screenWidthDp, screenHeightDp)
            val existing = prefs.getFloat(exactKey, -1f)
            if (existing <= 0f || kotlin.math.abs(existing - valid) >= 1.5f) {
                prefs.edit()
                    .putFloat(exactKey, valid)
                    .putFloat(orientationFallbackKey(orientation), valid)
                    .apply()
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }

    fun computePullTargetLiftPx(
        willImeOpen: Boolean,
        cachedImeLiftPx: Float?,
        fallbackImeLiftPx: Float,
        baseRestLiftPx: Float,
        usableHeightPx: Float,
    ): Float {
        if (!willImeOpen) return baseRestLiftPx
        val desired = cachedImeLiftPx ?: fallbackImeLiftPx
        val maxSafe = (usableHeightPx * 0.48f).coerceAtLeast(baseRestLiftPx)
        return desired.coerceIn(baseRestLiftPx, maxSafe)
    }

    fun computeWellDockPlan(
        willImeOpen: Boolean,
        cachedImeLiftPx: Float?,
        fallbackImeLiftPx: Float,
        openedFromPull: Boolean,
        pullFromTop: Boolean,
        releaseWellHeightPx: Float,
        usableHeightPx: Float,
        densityScale: Float,
    ): WellDockPlan {
        val cleanRelease = releaseWellHeightPx.coerceAtLeast(0f)
        if (!willImeOpen) {
            return WellDockPlan(
                initialHoldPx = if (openedFromPull) cleanRelease else 0f,
                targetDockPx = 0f,
            )
        }
        val scale = densityScale.coerceAtLeast(0.75f)
        val targetDockPx = if (cachedImeLiftPx != null) {
            cachedImeLiftPx
        } else if (openedFromPull && !pullFromTop) {
            val minColdHoldPx = 156f * scale
            val maxColdHoldPx = (usableHeightPx * 0.52f).coerceAtLeast(fallbackImeLiftPx)
            if (cleanRelease >= minColdHoldPx) {
                cleanRelease.coerceAtMost(maxColdHoldPx)
            } else {
                fallbackImeLiftPx
            }
        } else {
            fallbackImeLiftPx
        }
        return WellDockPlan(
            initialHoldPx = if (openedFromPull) cleanRelease else targetDockPx,
            targetDockPx = targetDockPx,
        )
    }
}

/**
 * Quiet Monochrome Specular-Quartz hints anchored in the Lower Keyboard Well (strictly BELOW the Search Bar):
 * - Visible while the user pulls & explores Pull-to-Search before releasing, and physically occluded from
 *   bottom to top as Android's software keyboard slides over the well!
 * - Shows a calm 2x2 quartz capability grid ONLY until the user completes their very first search;
 *   thereafter retires permanently into a single whisper-quiet frosted gesture pill.
 */
@Composable
private fun VolnaSearchKeyboardWellHints(
    showOnboardingGrid: Boolean,
    pullFromTop: Boolean,
    armed: Boolean,
    revealProgress: Float,
    imeOcclusionFraction: Float,
    accent: Color,
    primaryText: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val cleanAlpha = (revealProgress * (1f - imeOcclusionFraction * 1.18f).coerceIn(0f, 1f)).coerceIn(0f, 1f)
    if (cleanAlpha <= 0.008f) return

    val cancelHintText = stringResource(
        if (pullFromTop) R.string.search_pull_top_cancel_hint else R.string.search_pull_cancel_hint,
    )

    if (!showOnboardingGrid) {
        // Everyday Zen Mode: whisper-quiet frosted glass gesture pill in the keyboard well
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .graphicsLayer {
                    alpha = cleanAlpha * 0.90f
                    val sc = 0.96f + 0.04f * revealProgress
                    scaleX = sc
                    scaleY = sc
                },
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier
                    .specularGlass(
                        shape = RoundedCornerShape(50),
                        accentTint = accent,
                        fillAlpha = if (isDark) 0.44f else 0.64f,
                        cornerRadiusDp = 20.dp,
                    )
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(if (armed) accent else MutedFrostText.copy(alpha = 0.65f)),
                )
                Text(
                    text = cancelHintText,
                    color = if (armed) accent else MutedFrostText,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        return
    }

    // First-Run Discovery Mode: unified monochrome Specular-Quartz 2x2 capability card matching the app list above!
    val cellBg = if (isDark) Color.White.copy(alpha = 0.055f) else Color(0xFF0F172A).copy(alpha = 0.045f)
    val cellBorder = primaryText.copy(alpha = if (isDark) 0.08f else 0.09f)

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .graphicsLayer {
                alpha = cleanAlpha
                val sc = 0.965f + 0.035f * revealProgress
                scaleX = sc
                scaleY = sc
            }
            .specularGlass(
                shape = RoundedCornerShape(18.dp),
                accentTint = accent,
                fillAlpha = if (isDark) 0.54f else 0.72f,
                cornerRadiusDp = 18.dp,
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
        ) {
            Canvas(modifier = Modifier.size(10.dp)) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val rOut = size.minDimension * 0.48f
                val rIn = rOut * 0.28f
                val star = Path().apply {
                    moveTo(cx, cy - rOut)
                    quadraticTo(cx + rIn * 0.35f, cy - rIn * 0.35f, cx + rOut, cy)
                    quadraticTo(cx + rIn * 0.35f, cy + rIn * 0.35f, cx, cy + rOut)
                    quadraticTo(cx - rIn * 0.35f, cy + rIn * 0.35f, cx - rOut, cy)
                    quadraticTo(cx - rIn * 0.35f, cy - rIn * 0.35f, cx, cy - rOut)
                    close()
                }
                drawPath(path = star, color = accent)
            }
            Text(
                text = stringResource(R.string.search_feat_eyebrow),
                color = primaryText.copy(alpha = 0.86f),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = cancelHintText,
                color = if (armed) accent else MutedFrostText,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            WellCapabilityQuartzCell(
                title = stringResource(R.string.search_feat_apps_title),
                subtitle = stringResource(R.string.search_feat_apps_sub),
                glyphKind = 0,
                accent = accent,
                primaryText = primaryText,
                cellBg = cellBg,
                cellBorder = cellBorder,
                modifier = Modifier.weight(1f),
            )
            WellCapabilityQuartzCell(
                title = stringResource(R.string.search_feat_voice_title),
                subtitle = stringResource(R.string.search_feat_voice_sub),
                glyphKind = 1,
                accent = accent,
                primaryText = primaryText,
                cellBg = cellBg,
                cellBorder = cellBorder,
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            WellCapabilityQuartzCell(
                title = stringResource(R.string.search_feat_contacts_title),
                subtitle = stringResource(R.string.search_feat_contacts_sub),
                glyphKind = 2,
                accent = accent,
                primaryText = primaryText,
                cellBg = cellBg,
                cellBorder = cellBorder,
                modifier = Modifier.weight(1f),
            )
            WellCapabilityQuartzCell(
                title = stringResource(R.string.search_feat_ai_title),
                subtitle = stringResource(R.string.search_feat_ai_sub),
                glyphKind = 3,
                accent = accent,
                primaryText = primaryText,
                cellBg = cellBg,
                cellBorder = cellBorder,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun WellCapabilityQuartzCell(
    title: String,
    subtitle: String,
    glyphKind: Int,
    accent: Color,
    primaryText: Color,
    cellBg: Color,
    cellBorder: Color,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(13.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .clip(shape)
            .background(cellBg)
            .border(width = 0.75.dp, color = cellBorder, shape = shape)
            .padding(horizontal = 9.dp, vertical = 7.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.14f)),
        ) {
            Canvas(modifier = Modifier.size(13.dp)) {
                val sw = 1.45.dp.toPx()
                val w = size.width
                val h = size.height
                when (glyphKind) {
                    0 -> {
                        // Clean 2x2 app grid glyph
                        val cell = w * 0.36f
                        val gap = w * 0.22f
                        val r = CornerRadius(1.6.dp.toPx(), 1.6.dp.toPx())
                        drawRoundRect(accent, Offset(0f, 0f), Size(cell, cell), r, style = Stroke(sw))
                        drawRoundRect(accent, Offset(cell + gap, 0f), Size(cell, cell), r, style = Stroke(sw))
                        drawRoundRect(accent, Offset(0f, cell + gap), Size(cell, cell), r, style = Stroke(sw))
                        drawRoundRect(accent, Offset(cell + gap, cell + gap), Size(cell, cell), r, style = Stroke(sw))
                    }
                    1 -> {
                        // Minimal acoustic wave bars
                        val xs = floatArrayOf(0.16f, 0.39f, 0.62f, 0.85f)
                        val hs = floatArrayOf(0.38f, 0.84f, 0.62f, 0.42f)
                        for (i in xs.indices) {
                            val bh = h * hs[i]
                            val x = w * xs[i]
                            drawLine(
                                color = accent,
                                start = Offset(x, (h - bh) * 0.5f),
                                end = Offset(x, (h + bh) * 0.5f),
                                strokeWidth = sw * 1.1f,
                                cap = StrokeCap.Round,
                            )
                        }
                    }
                    2 -> {
                        // Clean contact + quick action badge
                        drawCircle(accent, radius = w * 0.21f, center = Offset(w * 0.5f, h * 0.31f), style = Stroke(sw))
                        drawArc(
                            color = accent,
                            startAngle = 200f,
                            sweepAngle = 140f,
                            useCenter = false,
                            topLeft = Offset(w * 0.14f, h * 0.54f),
                            size = Size(w * 0.72f, h * 0.52f),
                            style = Stroke(width = sw, cap = StrokeCap.Round),
                        )
                    }
                    else -> {
                        // Minimal sparkle / command glyph
                        val cx = w * 0.5f
                        val cy = h * 0.5f
                        val ro = w * 0.46f
                        val ri = ro * 0.26f
                        val p = Path().apply {
                            moveTo(cx, cy - ro)
                            quadraticTo(cx + ri * 0.4f, cy - ri * 0.4f, cx + ro, cy)
                            quadraticTo(cx + ri * 0.4f, cy + ri * 0.4f, cx, cy + ro)
                            quadraticTo(cx - ri * 0.4f, cy + ri * 0.4f, cx - ro, cy)
                            quadraticTo(cx - ri * 0.4f, cy - ri * 0.4f, cx, cy - ro)
                            close()
                        }
                        drawPath(p, color = accent, style = Stroke(width = sw * 0.95f, join = StrokeJoin.Round))
                    }
                }
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = primaryText,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                color = MutedFrostText,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun WaveBottomSearchPill(
    accent: Color,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .specularGlass(RoundedCornerShape(25.dp), accentTint = accent, fillAlpha = 0.68f, cornerRadiusDp = 25.dp)
            .clickable {
                HapticsEngine.stage1Snap(context)
                onOpenSearch()
            }
            .padding(horizontal = 16.dp)
            .testTag("open-drawer"),
    ) {
        SearchGlyph(size = 16.dp, color = accent)
        Spacer(Modifier.width(12.dp))
        Text(
            text = stringResource(R.string.search_hint_universal),
            color = MutedFrostText,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .clickable {
                    HapticsEngine.stage1Snap(context)
                    onOpenSettings()
                },
        ) {
            SlidersVectorGlyph(size = 14.dp, color = primaryText.copy(alpha = 0.78f))
        }
    }
}

/**
 * Ultra-Fast Pre-Indexed Universal Search & All-Apps Overlay:
 * - Auto-expanding multiline input field (`minLines = 1`, `maxLines = 5`) so long 40-second GigaAM
 *   voice dictations wrap cleanly across multiple visible lines for easy inspection & editing!
 * - Built-in GigaAM-v3/v4 Voice Dictation Button (up to 40s) with live audio level & countdown timer.
 * - Dynamic App Store Search Buttons for Google Play, RuStore, and F-Droid.
 */
/**
 * Pure helper computing how many app rows to mount during Phase 1 (`0..115ms`) of opening Search cold
 * so the 120Hz `slideInVertically` entrance never competes with a 200-item `LazyColumn` layout pass.
 */
fun computeSearchInitialWindowSize(
    totalRanked: Int,
    fullCatalogUnlocked: Boolean,
    hasQuery: Boolean,
    isTwoColumn: Boolean = false,
): Int = when {
    totalRanked <= 0 -> 0
    fullCatalogUnlocked || hasQuery -> totalRanked
    else -> minOf(totalRanked, if (isTwoColumn) 24 else 14)
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun WaveUniversalSearchOverlay(
    preIndexedApps: List<PreIndexedCandidate<AppEntry>>,
    preIndexedShortcuts: List<PreIndexedCandidate<ShortcutInfo>>,
    preIndexedContacts: List<PreIndexedCandidate<SearchableContact>> = emptyList(),
    contactsPermissionGranted: Boolean = false,
    onContactsPermissionChanged: (Boolean) -> Unit = {},
    appsByPackage: Map<String, AppEntry>,
    recentlyOpenedApps: List<AppEntry>,
    newlyInstalledApps: List<AppEntry>,
    recentSearches: List<String>,
    allApps: List<AppEntry>,
    customNames: Map<String, String>,
    config: LauncherConfig,
    accent: Color,
    isOpen: Boolean = true,
    masterBackdropProgress: Float = if (isOpen) 1f else 0f,
    pullState: VolnaSearchPullState? = null,
    pullRestBottomClearanceDp: Dp = 112.dp,
    installedStores: List<InstalledAppStore> = emptyList(),
    isIndexingApps: Boolean = false,
    gigaModelUrl: String = GigaTranscribeManager.DEFAULT_GIGA_MODEL_URL,
    initialQuery: String = "",
    onLongPressApp: (AppEntry) -> Unit,
    onOpenSettings: () -> Unit = {},
    onDismissPullProgress: (Float) -> Unit = {},
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val posture = LocalVolnaPosture.current
    val isFloatingPalette = posture.isFloatingCommandSearch
    val primaryText = adaptivePrimaryTextColor()
    val density = LocalDensity.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    var queryField by remember(initialQuery) {
        mutableStateOf(TextFieldValue(initialQuery, selection = TextRange(initialQuery.length)))
    }
    var lastInputSource by remember { mutableStateOf("text") }
    var voiceBeforeCursor by remember { mutableStateOf("") }
    var voiceAfterCursor by remember { mutableStateOf("") }
    var voiceInsertedStart by remember { mutableIntStateOf(0) }
    var voiceInsertedEnd by remember { mutableIntStateOf(0) }
    var lastAnimatedSpoken by remember { mutableStateOf("") }
    var voiceWordEvents by remember { mutableStateOf<List<VoiceWordAnimEvent>>(emptyList()) }
    var voiceAnimClockMs by remember { mutableLongStateOf(0L) }
    var liveTextLayout by remember { mutableStateOf<TextLayoutResult?>(null) }

    val rawQuery = queryField.text
    // Single-spaced normalized query for app/shortcut/web/store matching while preserving full multiline display & AI prompts
    val flatQuery = remember(rawQuery) { rawQuery.replace(Regex("\\s+"), " ").trim() }

    val gigaModelState by GigaTranscribeManager.modelState.collectAsState()
    val gigaVoiceState by GigaTranscribeManager.voiceState.collectAsState()
    var showInlineGigaSetup by remember { mutableStateOf(false) }

    var fullCatalogUnlocked by remember { mutableStateOf(initialQuery.isNotEmpty()) }

    val isVoiceSessionRunning = gigaVoiceState is GigaVoiceState.Recording || gigaVoiceState is GigaVoiceState.Transcribing

    // 120Hz frame clock powering smooth per-character wave materialization, word-replacement aurora glow,
    // and the acoustic cursor comet; automatically sleeps at 0% CPU once word animations finish!
    LaunchedEffect(isVoiceSessionRunning, voiceWordEvents.isNotEmpty()) {
        if (!isVoiceSessionRunning && voiceWordEvents.isEmpty()) return@LaunchedEffect
        while (isVoiceSessionRunning || voiceWordEvents.isNotEmpty()) {
            withFrameNanos {
                val nowUptime = SystemClock.uptimeMillis()
                voiceAnimClockMs = nowUptime
                if (voiceWordEvents.isNotEmpty() && voiceWordEvents.all { nowUptime - it.triggerAtMs > 620L }) {
                    voiceWordEvents = emptyList()
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (GigaTranscribeManager.voiceState.value is GigaVoiceState.Recording) {
                GigaTranscribeManager.cancelVoiceRecording(context)
            }
        }
    }

    fun applySpokenAtAnchoredCursor(spokenRaw: String) {
        val clean = spokenRaw.trim()
        if (clean.isEmpty()) return
        val nowMs = SystemClock.uptimeMillis()
        val spliced = GigaTranscribeManager.spliceVoiceAtCursor(
            before = voiceBeforeCursor,
            spoken = clean,
            after = voiceAfterCursor,
        )
        val spokenInsideSlice = spliced.fullText.substring(spliced.insertedStart, spliced.insertedEnd)
        if (spokenInsideSlice != lastAnimatedSpoken) {
            voiceWordEvents = GigaTranscribeManager.diffLiveSpokenWords(
                previousSpoken = lastAnimatedSpoken,
                currentSpoken = spokenInsideSlice,
                nowMs = nowMs,
                existingEvents = voiceWordEvents,
            )
            lastAnimatedSpoken = spokenInsideSlice
            voiceAnimClockMs = nowMs
        }
        voiceInsertedStart = spliced.insertedStart
        voiceInsertedEnd = spliced.insertedEnd
        if (spliced.fullText != queryField.text || queryField.selection.end != spliced.cursorOffset) {
            lastInputSource = "voice"
            queryField = TextFieldValue(
                text = spliced.fullText,
                selection = TextRange(spliced.cursorOffset),
            )
        }
    }

    fun applyLivePartialSpeech(partial: String) {
        applySpokenAtAnchoredCursor(partial)
    }

    fun applyTranscribedSpeech(recognized: String?) {
        val clean = recognized?.trim().orEmpty()
        if (clean.isEmpty()) {
            if (lastAnimatedSpoken.isEmpty()) {
                Toast.makeText(context, R.string.giga_voice_empty, Toast.LENGTH_SHORT).show()
            }
            return
        }
        HapticsEngine.stage1Snap(context)
        applySpokenAtAnchoredCursor(clean)
        runCatching { focusRequester.requestFocus() }
    }

    fun launchLiveVoiceSession() {
        val curText = queryField.text
        val selMin = queryField.selection.min.coerceIn(0, curText.length)
        val selMax = queryField.selection.max.coerceIn(selMin, curText.length)
        voiceBeforeCursor = curText.substring(0, selMin)
        voiceAfterCursor = curText.substring(selMax)
        voiceInsertedStart = selMin
        voiceInsertedEnd = selMin
        lastAnimatedSpoken = ""
        voiceWordEvents = emptyList()
        if (selMax > selMin) {
            val collapsed = voiceBeforeCursor + voiceAfterCursor
            queryField = TextFieldValue(text = collapsed, selection = TextRange(selMin))
        }
        keyboard?.hide()
        GigaTranscribeManager.startVoiceRecording(
            context = context,
            onPartialTranscribed = { partial -> applyLivePartialSpeech(partial) },
            onTranscribed = { finalText -> applyTranscribedSpeech(finalText) },
        )
    }

    val requestMicLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            if (GigaTranscribeManager.isModelReady(context)) {
                HapticsEngine.stage1Snap(context)
                launchLiveVoiceSession()
            } else {
                showInlineGigaSetup = true
            }
        } else {
            Toast.makeText(context, R.string.giga_mic_perm_needed, Toast.LENGTH_SHORT).show()
        }
    }

    fun onVoiceMicPressed() {
        HapticsEngine.stage1Snap(context)
        if (!GigaTranscribeManager.isModelReady(context)) {
            showInlineGigaSetup = true
            return
        }
        if (!GigaTranscribeManager.hasMicPermission(context)) {
            requestMicLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        showInlineGigaSetup = false
        launchLiveVoiceSession()
    }

    // Unified 5-Row Specular Continuum:
    // [1. Handle] -> [2. Real Search Menu unveiling live during pull] -> [3. 8dp gap] -> [4. Unified Search Capsule]
    // -> [5. Lower Keyboard Well holding quiet quartz hints that Android's rising keyboard physically slides over!]
    val isDarkSearch = LocalIsDarkTheme.current
    val hostView = LocalView.current
    val configuration = LocalConfiguration.current

    val navBottomPx = WindowInsets.navigationBars.getBottom(density)
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    val liveImeLiftPx = (imeBottomPx - navBottomPx).coerceAtLeast(0).toFloat()

    var outerOverlayHeightPx by remember { mutableFloatStateOf(0f) }
    var innerColumnHeightPx by remember { mutableFloatStateOf(0f) }
    val densityScale = density.density
    val fallbackScreenHeightPx = with(density) { configuration.screenHeightDp.coerceAtLeast(480).dp.toPx() }
    val usableScreenHeightPx = if (outerOverlayHeightPx > 120f) {
        (outerOverlayHeightPx - navBottomPx).coerceAtLeast(with(density) { 360.dp.toPx() })
    } else {
        fallbackScreenHeightPx
    }
    val isLandscapeConfig = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val willSoftKeyboardOpen = remember(
        configuration.orientation,
        configuration.keyboard,
        configuration.hardKeyboardHidden,
        isVoiceSessionRunning,
    ) {
        VolnaSearchImeDockPredictor.willSoftKeyboardOpen(
            context = context,
            configuration = configuration,
            isVoiceSessionActive = isVoiceSessionRunning,
        )
    }

    var hasCompletedFirstSearchPref by remember {
        mutableStateOf(VolnaSearchImeDockPredictor.hasCompletedFirstSearch(context))
    }
    val showOnboardingWellHints = VolnaSearchImeDockPredictor.shouldShowOnboardingWellHints(
        hasCompletedSearchPref = hasCompletedFirstSearchPref,
        hasRecentSearchHistory = recentSearches.isNotEmpty(),
    )

    var cachedImeLiftPx by remember(
        configuration.orientation,
        configuration.screenWidthDp,
        configuration.screenHeightDp,
    ) {
        mutableStateOf(
            VolnaSearchImeDockPredictor.readCachedImeLiftPx(
                context = context,
                orientation = configuration.orientation,
                screenWidthDp = configuration.screenWidthDp,
                screenHeightDp = configuration.screenHeightDp,
                usableHeightPx = usableScreenHeightPx,
                densityScale = densityScale,
            ),
        )
    }
    val fallbackImeLiftPx = VolnaSearchImeDockPredictor.estimateFallbackImeLiftPx(
        usableHeightPx = usableScreenHeightPx,
        densityScale = densityScale,
        isLandscape = isLandscapeConfig,
    )

    val rawPullProg = if (pullState != null && !pullState.isQuickActionSession) pullState.progress else 0f
    val pullClamped01 = rawPullProg.coerceIn(0f, 1f)
    val pullArmed = pullState?.thresholdArmed == true || rawPullProg >= 1.0f
    val pullFromTop = pullState?.isPullFromTop == true

    var pullSessionFromTop by remember { mutableStateOf(false) }
    var lastPullRevealPeak by remember { mutableFloatStateOf(0f) }
    if (!isOpen && rawPullProg > 0.01f) {
        pullSessionFromTop = pullFromTop
        lastPullRevealPeak = pullClamped01
    } else if (!isOpen && masterBackdropProgress <= 0.01f) {
        lastPullRevealPeak = 0f
    }

    val openFraction by animateFloatAsState(
        targetValue = if (isOpen) 1f else 0f,
        animationSpec = waveSpring(dampingRatio = 1.0f, stiffness = 480f),
        label = "unifiedSearchOpenFrac",
    )

    val lastLivePullWellHolder = remember { floatArrayOf(0f) }
    val lastLivePullBarSlideHolder = remember { floatArrayOf(0f) }
    val lastLivePullWidthHolder = remember { floatArrayOf(0.96f) }
    val lastLivePullScaleHolder = remember { floatArrayOf(1f) }
    val lastLivePullResAlphaHolder = remember { floatArrayOf(0f) }
    val lastLivePullResSlideHolder = remember { floatArrayOf(0f) }
    val lastLivePullResScaleHolder = remember { floatArrayOf(1f) }
    val wasPullingHolder = remember { booleanArrayOf(false) }

    var prevIsOpen by remember { mutableStateOf(isOpen) }
    var carryOffsetY by remember { mutableFloatStateOf(0f) }
    var openedFromPull by remember { mutableStateOf(false) }
    var openedWithImeExpectation by remember { mutableStateOf(false) }
    var releasePullWidthFrac by remember { mutableFloatStateOf(0.96f) }
    var releasePullScale by remember { mutableFloatStateOf(1f) }
    var releaseResultsAlpha by remember { mutableFloatStateOf(0f) }
    var releaseResultsSlidePx by remember { mutableFloatStateOf(0f) }
    var releaseResultsScale by remember { mutableFloatStateOf(1f) }
    var closingDismissOffsetPx by remember { mutableFloatStateOf(0f) }
    var closingCarryOffsetY by remember { mutableFloatStateOf(0f) }

    var imeDockHoldPx by remember { mutableFloatStateOf(0f) }
    var imeDockTargetPx by remember { mutableFloatStateOf(0f) }
    var imeHoldActive by remember { mutableStateOf(false) }
    var imePeakSeenPx by remember { mutableFloatStateOf(0f) }
    var closingImeHoldPx by remember { mutableFloatStateOf(0f) }
    var imeHoldAdjustJob by remember { mutableStateOf<Job?>(null) }

    fun summonSearchKeyboardReliably() {
        runCatching {
            focusRequester.requestFocus()
            keyboard?.show()
            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.showSoftInput(hostView, 0)
        }
    }

    LaunchedEffect(isOpen, initialQuery) {
        if (isOpen) {
            queryField = TextFieldValue(initialQuery, selection = TextRange(initialQuery.length))
            lastInputSource = "text"
            if (kotlin.math.abs(carryOffsetY) > 0.5f) {
                val startCarry = carryOffsetY
                launch {
                    try {
                        animate(
                            initialValue = startCarry,
                            targetValue = 0f,
                            animationSpec = waveSpring(dampingRatio = 1.0f, stiffness = 480f),
                        ) { v, _ ->
                            carryOffsetY = v
                        }
                    } finally {
                        carryOffsetY = 0f
                    }
                }
            } else {
                carryOffsetY = 0f
            }
            if (imeHoldActive && kotlin.math.abs(imeDockHoldPx - imeDockTargetPx) > 0.5f) {
                val startWell = imeDockHoldPx
                val targetWell = imeDockTargetPx
                imeHoldAdjustJob?.cancel()
                imeHoldAdjustJob = launch {
                    try {
                        animate(
                            initialValue = startWell,
                            targetValue = targetWell,
                            animationSpec = waveSpring(dampingRatio = 1.0f, stiffness = 460f),
                        ) { v, _ ->
                            imeDockHoldPx = v
                        }
                        imeDockHoldPx = targetWell
                        if (targetWell <= 0.5f) {
                            imeHoldActive = false
                        }
                    } finally {
                        if (targetWell <= 0.5f) {
                            imeDockHoldPx = 0f
                            imeHoldActive = false
                        }
                    }
                }
            }
            // Start IME rise immediately on Frame 1 while the Search Bar waits calmly at the docked elevation!
            withFrameNanos { }
            if (GigaTranscribeManager.voiceState.value is GigaVoiceState.Idle) {
                summonSearchKeyboardReliably()
                if (willSoftKeyboardOpen) {
                    delay(32L)
                    if (isOpen && GigaTranscribeManager.voiceState.value is GigaVoiceState.Idle) {
                        keyboard?.show()
                    }
                }
            }
            delay(200L)
            fullCatalogUnlocked = true
        } else {
            fullCatalogUnlocked = initialQuery.isNotEmpty()
            showInlineGigaSetup = false
        }
    }

    val closeOverlay = {
        if (GigaTranscribeManager.voiceState.value is GigaVoiceState.Recording) {
            GigaTranscribeManager.cancelVoiceRecording(context)
        }
        keyboard?.hide()
        onDismiss()
    }

    val completeSearchActionAndClose = {
        if (!hasCompletedFirstSearchPref) {
            hasCompletedFirstSearchPref = true
            VolnaSearchImeDockPredictor.markFirstSearchCompleted(context)
        }
        closeOverlay()
    }

    val activeClipboardInsight by ClipboardAnalyzer.activeInsight.collectAsState()
    val connectedDeviceBridge by LauncherNotificationHub.connectedDeviceBridge.collectAsState()
    val stickyCmd = remember(rawQuery) { RuEnSearchMatcher.parseStickyNoteCommand(rawQuery) }
    val parsedBankCard = remember(flatQuery) { ClipboardAnalyzer.extractBankCardFromText(flatQuery) }
    val parsedPhone = remember(flatQuery, parsedBankCard) {
        if (parsedBankCard == null) RuEnSearchMatcher.parsePhoneNumber(flatQuery) else null
    }
    val parsedEmail = remember(flatQuery, parsedBankCard, parsedPhone) {
        if (parsedBankCard == null && parsedPhone == null) ClipboardAnalyzer.extractEmailFromText(flatQuery) else null
    }
    val parsedSocialHandle = remember(flatQuery, parsedBankCard, parsedPhone, parsedEmail) {
        if (parsedBankCard == null && parsedPhone == null && parsedEmail == null) {
            ClipboardAnalyzer.extractSocialHandleFromText(flatQuery)
        } else {
            null
        }
    }
    val parsedLocation = remember(rawQuery, parsedBankCard, parsedPhone, parsedEmail, parsedSocialHandle) {
        if (parsedBankCard == null && parsedPhone == null && parsedEmail == null && parsedSocialHandle == null) {
            ClipboardAnalyzer.extractLocationFromText(rawQuery)
        } else {
            null
        }
    }
    val parsedUrl = remember(flatQuery, parsedBankCard, parsedPhone, parsedEmail, parsedSocialHandle, parsedLocation) {
        if (parsedBankCard == null && parsedPhone == null && parsedEmail == null && parsedSocialHandle == null && parsedLocation == null) {
            ClipboardAnalyzer.extractUrlFromText(flatQuery)
        } else {
            null
        }
    }
    val mathAnswer = remember(flatQuery, parsedBankCard) {
        if (parsedBankCard == null) RuEnSearchMatcher.evaluateInlineMath(flatQuery) else null
    }
    val showAppStoreButtons = remember(rawQuery, parsedBankCard, parsedEmail, parsedSocialHandle, parsedUrl, parsedPhone, parsedLocation, mathAnswer) {
        parsedBankCard == null &&
            parsedEmail == null &&
            parsedSocialHandle == null &&
            parsedUrl == null &&
            parsedPhone == null &&
            parsedLocation == null &&
            mathAnswer == null &&
            RuEnSearchMatcher.shouldOfferAppStoreSearch(rawQuery)
    }

    // Adaptive non-blocking plugin command query: local app search stays 0.2ms instant on RAM,
    // while enabled plugins run on their isolated 2-thread pool after adaptive debounce!
    val pluginCommandPreviews by produceState<List<HostedCommandPreview>>(
        initialValue = emptyList(),
        rawQuery,
        lastInputSource,
    ) {
        val trimmed = rawQuery.trim()
        if (trimmed.length < 2) {
            value = emptyList()
        } else {
            val debounceMs = if (lastInputSource == "voice") 15L else VolnaPluginHost.recommendedSearchDebounceMs()
            delay(debounceMs)
            value = VolnaPluginHost.querySearchCommands(context, trimmed, lastInputSource)
        }
    }

    val resolvedPhoneContact by produceState<ResolvedContact?>(initialValue = null, parsedPhone) {
        value = if (parsedPhone != null) {
            withContext(Dispatchers.IO) { ContactResolver.resolveByPhone(context, parsedPhone) }
        } else {
            null
        }
    }

    val resolvedEmailContact by produceState<ResolvedContact?>(initialValue = null, parsedEmail) {
        value = if (parsedEmail != null) {
            withContext(Dispatchers.IO) { ContactResolver.resolveByEmail(context, parsedEmail.address) }
        } else {
            null
        }
    }

    val zeroQueryHiddenPkgs = remember(config.drawer.hidden, config.hiddenNow) {
        config.drawer.hidden.toSet() + config.hiddenNow
    }
    val rankedApps = remember(preIndexedApps, flatQuery, zeroQueryHiddenPkgs) {
        if (flatQuery.isEmpty()) {
            // Passive zero-query catalog hides hidden/focus apps quietly, while any typed/voice query searches ALL apps!
            val passiveCandidates = if (zeroQueryHiddenPkgs.isEmpty()) {
                preIndexedApps
            } else {
                preIndexedApps.filter { it.item.packageName !in zeroQueryHiddenPkgs }
            }
            RuEnSearchMatcher.rankPreIndexed(passiveCandidates, "")
        } else {
            RuEnSearchMatcher.rankPreIndexed(preIndexedApps, flatQuery)
        }
    }

    val visibleRankedApps = remember(rankedApps, fullCatalogUnlocked, flatQuery, isFloatingPalette) {
        val count = computeSearchInitialWindowSize(
            totalRanked = rankedApps.size,
            fullCatalogUnlocked = fullCatalogUnlocked,
            hasQuery = flatQuery.isNotEmpty(),
            isTwoColumn = isFloatingPalette,
        )
        if (count == rankedApps.size) rankedApps else rankedApps.subList(0, count)
    }

    val requestContactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        onContactsPermissionChanged(granted)
    }
    var contactsBannerDismissedInSession by remember { mutableStateOf(false) }

    val defaultSmsPkg = remember(context) {
        runCatching { Telephony.Sms.getDefaultSmsPackage(context) }.getOrNull()
    }
    val smsPackagesSet = remember(defaultSmsPkg) {
        buildSet {
            defaultSmsPkg?.takeIf { it.isNotBlank() }?.let { add(it) }
            add("com.google.android.apps.messaging")
            add("com.android.mms")
            add("com.samsung.android.messaging")
        }
    }

    val rawMatchedShortcuts = remember(preIndexedShortcuts, flatQuery) {
        if (flatQuery.length < 2) {
            emptyList()
        } else {
            RuEnSearchMatcher.rankPreIndexed(preIndexedShortcuts, flatQuery).take(12).map { it.item }
        }
    }

    val rankedContacts = remember(preIndexedContacts, flatQuery, parsedPhone, stickyCmd, mathAnswer, parsedUrl, parsedEmail, parsedBankCard) {
        if (
            flatQuery.length < 2 ||
            parsedPhone != null ||
            stickyCmd != null ||
            mathAnswer != null ||
            parsedUrl != null ||
            parsedEmail != null ||
            parsedBankCard != null
        ) {
            emptyList()
        } else {
            val byName = RuEnSearchMatcher.rankPreIndexed(preIndexedContacts, flatQuery)
                .sortedWith(
                    compareByDescending<studio.alot.volna.launcher.core.RankedAppMatch<SearchableContact>> { it.score }
                        .thenByDescending { it.item.starred },
                )
                .map { it.item }

            val queryDigits = flatQuery.filter { it.isDigit() }
            val byPartialDigits = if (queryDigits.length in 3..9) {
                preIndexedContacts.asSequence()
                    .map { it.item }
                    .filter { c -> c.phones.any { p -> p.digitsWithoutPlus.contains(queryDigits) } }
                    .toList()
            } else {
                emptyList()
            }
            (byName + byPartialDigits).distinctBy { it.contactId }.take(4)
        }
    }

    val shortcutsByContactId = remember(rankedContacts, rawMatchedShortcuts) {
        if (rankedContacts.isEmpty() || rawMatchedShortcuts.isEmpty()) {
            emptyMap()
        } else {
            val firstWordCounts = HashMap<String, Int>()
            for (c in rankedContacts) {
                val fw = RuEnSearchMatcher.normalizePlain(c.displayName)
                    .split(Regex("[^a-zа-я0-9]+"))
                    .firstOrNull { it.isNotEmpty() }
                if (!fw.isNullOrEmpty()) {
                    firstWordCounts[fw] = (firstWordCounts[fw] ?: 0) + 1
                }
            }
            buildMap<Long, List<ShortcutInfo>> {
                for (contact in rankedContacts) {
                    val fw = RuEnSearchMatcher.normalizePlain(contact.displayName)
                        .split(Regex("[^a-zа-я0-9]+"))
                        .firstOrNull { it.isNotEmpty() }
                    val uniqueFirst = fw != null && (firstWordCounts[fw] ?: 0) == 1
                    val matching = rawMatchedShortcuts.filter { sc ->
                        ContactResolver.doesShortcutLabelMatchContact(
                            shortcutLabel = Shortcuts.label(sc),
                            contactName = contact.displayName,
                            uniqueFirstTokenAmongMatches = uniqueFirst,
                        )
                    }
                    if (matching.isNotEmpty()) {
                        put(contact.contactId, matching)
                    }
                }
            }
        }
    }

    val absorbedShortcutKeys = remember(shortcutsByContactId) {
        shortcutsByContactId.values.flatten().map { "${it.`package`}/${it.id}" }.toSet()
    }

    val rankedShortcuts = remember(rawMatchedShortcuts, absorbedShortcutKeys) {
        rawMatchedShortcuts
            .filter { "${it.`package`}/${it.id}" !in absorbedShortcutKeys }
            .take(5)
    }

    val iconPx40 = remember(density) { with(density) { 40.dp.roundToPx() } }
    val iconPx36 = remember(density) { with(density) { 36.dp.roundToPx() } }
    val iconPx24 = remember(density) { with(density) { 24.dp.roundToPx() } }
    val searchListState = rememberLazyListState()
    val statusBarTopDp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val topBlurZoneDp = if (isFloatingPalette) 22.dp else ((if (statusBarTopDp > 4.dp) statusBarTopDp else 28.dp) + 24.dp)
    val topRampPx = with(density) { 38.dp.toPx() }

    // 120Hz Bidirectional Elastic Swipe-Down-to-Dismiss returning seamlessly to the calling Home Screen / Desktop!
    val dismissScope = rememberCoroutineScope()
    val dismissThresholdPx = with(density) { 86.dp.toPx() }
    var dismissOffsetPx by remember { mutableFloatStateOf(0f) }
    var dismissArmed by remember { mutableStateOf(false) }
    var dismissHalfTicked by remember { mutableStateOf(false) }
    var dismissKeyboardHidden by remember { mutableStateOf(false) }
    var dismissSettleJob by remember { mutableStateOf<Job?>(null) }

    val statusBarTopPx = with(density) { statusBarTopDp.toPx() }
    val basePullLiftPx = with(density) { (pullRestBottomClearanceDp + 18.dp).toPx() }
    val pullLiftTargetPx = VolnaSearchImeDockPredictor.computePullTargetLiftPx(
        willImeOpen = willSoftKeyboardOpen,
        cachedImeLiftPx = cachedImeLiftPx,
        fallbackImeLiftPx = fallbackImeLiftPx,
        baseRestLiftPx = basePullLiftPx,
        usableHeightPx = usableScreenHeightPx,
    )
    val pullOverStretchPx = (rawPullProg - 1f).coerceAtLeast(0f) * with(density) { 16.dp.toPx() }
    val livePullWellPx = if (pullFromTop) {
        val topEntryWellPx = (usableScreenHeightPx - statusBarTopPx - with(density) { 108.dp.toPx() })
            .coerceAtLeast(pullLiftTargetPx + with(density) { 88.dp.toPx() })
        val topArmedWellPx = (topEntryWellPx - with(density) { 88.dp.toPx() })
            .coerceAtLeast(pullLiftTargetPx)
        (topEntryWellPx - (topEntryWellPx - topArmedWellPx) * pullClamped01 - pullOverStretchPx).coerceAtLeast(0f)
    } else {
        (pullLiftTargetPx * pullClamped01 + pullOverStretchPx).coerceAtLeast(0f)
    }
    val livePullBarSlidePx = if (pullFromTop) {
        0f
    } else {
        (1f - pullClamped01) * with(density) { 14.dp.toPx() }
    }

    val livePreviewWidthFrac = (0.82f + 0.14f * pullClamped01).coerceIn(0.82f, 0.96f)
    val livePreviewScale = if (pullArmed) {
        1.014f + 0.014f * (rawPullProg - 1f).coerceAtLeast(0f)
    } else {
        0.91f + 0.09f * pullClamped01
    }

    val pullMenuU = ((pullClamped01 - 0.10f) / 0.90f).coerceIn(0f, 1f)
    val pullMenuEase = pullMenuU * pullMenuU * (3f - 2f * pullMenuU)
    val livePullResultsAlpha = (0.93f * pullMenuEase).coerceIn(0f, 0.93f)
    val livePullResultsSlidePx = (if (pullFromTop) -1f else 1f) * (1f - pullMenuEase) * with(density) { 16.dp.toPx() }
    val livePullResultsScale = 0.974f + 0.024f * pullMenuEase

    if (!isOpen && rawPullProg > 0.015f) {
        lastLivePullWellHolder[0] = livePullWellPx
        lastLivePullBarSlideHolder[0] = livePullBarSlidePx
        lastLivePullWidthHolder[0] = livePreviewWidthFrac
        lastLivePullScaleHolder[0] = livePreviewScale
        lastLivePullResAlphaHolder[0] = livePullResultsAlpha
        lastLivePullResSlideHolder[0] = livePullResultsSlidePx
        lastLivePullResScaleHolder[0] = livePullResultsScale
        wasPullingHolder[0] = true
    } else if (!isOpen && rawPullProg <= 0.005f) {
        wasPullingHolder[0] = false
    }

    // Synchronous Phase-1 composition handoff: 0.000px jump on BOTH `false -> true` AND `true -> false`!
    if (isOpen && !prevIsOpen) {
        imeHoldAdjustJob?.cancel()
        imeHoldAdjustJob = null
        closingDismissOffsetPx = 0f
        closingCarryOffsetY = 0f
        closingImeHoldPx = 0f
        dismissOffsetPx = 0f
        val fromPull = wasPullingHolder[0]
        val expectImeNow = willSoftKeyboardOpen && (GigaTranscribeManager.voiceState.value is GigaVoiceState.Idle)
        val plan = VolnaSearchImeDockPredictor.computeWellDockPlan(
            willImeOpen = expectImeNow,
            cachedImeLiftPx = cachedImeLiftPx,
            fallbackImeLiftPx = fallbackImeLiftPx,
            openedFromPull = fromPull,
            pullFromTop = pullSessionFromTop,
            releaseWellHeightPx = lastLivePullWellHolder[0],
            usableHeightPx = usableScreenHeightPx,
            densityScale = densityScale,
        )
        openedFromPull = fromPull
        openedWithImeExpectation = expectImeNow
        releasePullWidthFrac = if (fromPull) lastLivePullWidthHolder[0] else 1f
        releasePullScale = if (fromPull) lastLivePullScaleHolder[0] else 1f
        releaseResultsAlpha = if (fromPull) lastLivePullResAlphaHolder[0] else 0f
        releaseResultsSlidePx = if (fromPull) lastLivePullResSlideHolder[0] else with(density) { 10.dp.toPx() }
        releaseResultsScale = if (fromPull) lastLivePullResScaleHolder[0] else 0.986f
        imeDockHoldPx = plan.initialHoldPx
        imeDockTargetPx = plan.targetDockPx
        imeHoldActive = plan.initialHoldPx > 0.5f || plan.targetDockPx > 0.5f
        imePeakSeenPx = liveImeLiftPx
        carryOffsetY = if (fromPull) lastLivePullBarSlideHolder[0] else 0f
        wasPullingHolder[0] = false
    } else if (!isOpen && prevIsOpen) {
        imeHoldAdjustJob?.cancel()
        imeHoldAdjustJob = null
        closingDismissOffsetPx = dismissOffsetPx
        closingCarryOffsetY = carryOffsetY
        closingImeHoldPx = if (imeHoldActive) imeDockHoldPx else 0f
        imeDockHoldPx = 0f
        imeDockTargetPx = 0f
        imeHoldActive = false
        imePeakSeenPx = 0f
        dismissOffsetPx = 0f
        carryOffsetY = 0f
        openedFromPull = false
        openedWithImeExpectation = false
    }
    prevIsOpen = isOpen

    // Zero-latency synchronous catch-up as soon as the real Android keyboard reaches our docked target!
    if (isOpen && imeHoldActive) {
        if (liveImeLiftPx > imePeakSeenPx) {
            imePeakSeenPx = liveImeLiftPx
        }
        val requiredFloor = maxOf(imeDockHoldPx, imeDockTargetPx)
        if (requiredFloor > 0.5f && liveImeLiftPx >= requiredFloor - 0.5f) {
            imeHoldAdjustJob?.cancel()
            imeHoldAdjustJob = null
            imeDockHoldPx = 0f
            imeDockTargetPx = 0f
            imeHoldActive = false
        }
    }

    val minImeRiseDetectPx = with(density) { 48.dp.toPx() }
    val imeRetractDetectPx = with(density) { 12.dp.toPx() }
    val shouldReleaseImeHoldImmediately = isOpen && imeHoldActive && (
        isVoiceSessionRunning ||
            dismissKeyboardHidden ||
            (imePeakSeenPx >= minImeRiseDetectPx && liveImeLiftPx < imePeakSeenPx - imeRetractDetectPx)
        )

    LaunchedEffect(shouldReleaseImeHoldImmediately) {
        if (shouldReleaseImeHoldImmediately && imeHoldActive) {
            imeHoldAdjustJob?.cancel()
            val startHold = imeDockHoldPx
            imeDockTargetPx = 0f
            imeHoldAdjustJob = dismissScope.launch {
                try {
                    animate(
                        initialValue = startHold,
                        targetValue = 0f,
                        animationSpec = waveSpring(dampingRatio = 1.0f, stiffness = 540f),
                    ) { v, _ ->
                        imeDockHoldPx = v
                    }
                } finally {
                    imeDockHoldPx = 0f
                    imeHoldActive = false
                }
            }
        }
    }

    // Settle detector + persistent keyboard-height cache updater + fail-safe release if no keyboard opens:
    LaunchedEffect(
        isOpen,
        liveImeLiftPx,
        configuration.orientation,
        configuration.screenWidthDp,
        configuration.screenHeightDp,
    ) {
        if (!isOpen) return@LaunchedEffect
        if (liveImeLiftPx >= minImeRiseDetectPx) {
            delay(65L)
            val validSteady = VolnaSearchImeDockPredictor.sanitizeMeasuredImeLiftPx(
                measuredLiftPx = liveImeLiftPx,
                usableHeightPx = usableScreenHeightPx,
                densityScale = densityScale,
            )
            if (validSteady != null) {
                cachedImeLiftPx = validSteady
                VolnaSearchImeDockPredictor.writeCachedImeLiftPx(
                    context = context,
                    orientation = configuration.orientation,
                    screenWidthDp = configuration.screenWidthDp,
                    screenHeightDp = configuration.screenHeightDp,
                    measuredLiftPx = validSteady,
                    usableHeightPx = usableScreenHeightPx,
                    densityScale = densityScale,
                )
                if (imeHoldActive && imeDockHoldPx > validSteady + 0.5f) {
                    imeHoldAdjustJob?.cancel()
                    val startHold = imeDockHoldPx
                    imeDockTargetPx = validSteady
                    imeHoldAdjustJob = dismissScope.launch {
                        try {
                            animate(
                                initialValue = startHold,
                                targetValue = validSteady,
                                animationSpec = waveSpring(dampingRatio = 1.0f, stiffness = 500f),
                            ) { v, _ ->
                                imeDockHoldPx = v
                            }
                        } finally {
                            imeDockHoldPx = 0f
                            imeDockTargetPx = 0f
                            imeHoldActive = false
                        }
                    }
                }
            }
        } else if (imeHoldActive) {
            delay(620L)
            if (isOpen && imeHoldActive && liveImeLiftPx < minImeRiseDetectPx) {
                imeHoldAdjustJob?.cancel()
                val startHold = imeDockHoldPx
                imeDockTargetPx = 0f
                imeHoldAdjustJob = dismissScope.launch {
                    try {
                        animate(
                            initialValue = startHold,
                            targetValue = 0f,
                            animationSpec = waveSpring(dampingRatio = 1.0f, stiffness = 420f),
                        ) { v, _ ->
                            imeDockHoldPx = v
                        }
                    } finally {
                        imeDockHoldPx = 0f
                        imeHoldActive = false
                    }
                }
            }
        }
    }

    val dismissProg01 = if (isOpen) {
        (dismissOffsetPx / dismissThresholdPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
    } else {
        0f
    }

    SideEffect {
        if (isOpen) {
            onDismissPullProgress(dismissProg01)
        }
    }
    DisposableEffect(Unit) {
        onDispose { onDismissPullProgress(0f) }
    }

    fun applyDismissPullDelta(deltaY: Float) {
        if (deltaY == 0f) return
        dismissSettleJob?.cancel()
        dismissSettleJob = null
        val cur = dismissOffsetPx
        val resist = when {
            deltaY < 0f -> 0.96f
            cur > dismissThresholdPx -> 0.36f
            cur > dismissThresholdPx * 0.55f -> 0.68f
            else -> 0.88f
        }
        val next = (cur + deltaY * resist).coerceIn(0f, dismissThresholdPx * 1.55f)
        val nextProg = next / dismissThresholdPx.coerceAtLeast(1f)
        if (!dismissKeyboardHidden && nextProg >= 0.16f) {
            dismissKeyboardHidden = true
            keyboard?.hide()
        } else if (next <= 1f) {
            dismissKeyboardHidden = false
        }
        if (!dismissHalfTicked && nextProg >= 0.45f) {
            dismissHalfTicked = true
            HapticsEngine.swipeTensionTick(context)
        } else if (dismissHalfTicked && nextProg < 0.20f) {
            dismissHalfTicked = false
        }
        if (!dismissArmed && nextProg >= 1.0f) {
            dismissArmed = true
            HapticsEngine.stage1Snap(context)
        } else if (dismissArmed && nextProg < 0.86f) {
            dismissArmed = false
            HapticsEngine.swipeTensionTick(context)
        }
        dismissOffsetPx = next
    }

    fun settleDismissPull(velocityY: Float) {
        val cur = dismissOffsetPx
        val prog = cur / dismissThresholdPx.coerceAtLeast(1f)
        val shouldDismiss = (dismissArmed || prog >= 1.0f || (velocityY > 880f && prog >= 0.30f)) && prog >= 0.24f
        dismissArmed = false
        dismissHalfTicked = false
        dismissKeyboardHidden = false
        dismissSettleJob?.cancel()
        if (shouldDismiss) {
            HapticsEngine.stage1Snap(context)
            closeOverlay()
        } else if (cur > 0.5f) {
            val startVal = cur
            dismissSettleJob = dismissScope.launch {
                animate(
                    initialValue = startVal,
                    targetValue = 0f,
                    animationSpec = waveSpring(dampingRatio = 1.0f, stiffness = 500f),
                ) { v, _ ->
                    dismissOffsetPx = v
                }
                dismissOffsetPx = 0f
            }
        } else {
            dismissOffsetPx = 0f
        }
    }

    val searchDismissNestedScroll = remember(dismissThresholdPx) {
        var scrolledListDuringTouch = false
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                if (dismissOffsetPx > 0.5f && available.y < 0f) {
                    val maxNeeded = -dismissOffsetPx / 0.96f
                    val consumedY = available.y.coerceAtLeast(maxNeeded)
                    applyDismissPullDelta(available.y)
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                if (dismissOffsetPx <= 0.5f && kotlin.math.abs(consumed.y) > 0.5f) {
                    scrolledListDuringTouch = true
                }
                if (available.y > 0.5f && (!scrolledListDuringTouch || dismissOffsetPx > 0.5f)) {
                    applyDismissPullDelta(available.y)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                val hadScrolled = scrolledListDuringTouch
                scrolledListDuringTouch = false
                if (dismissOffsetPx > 0.5f) {
                    settleDismissPull(available.y)
                    return available
                }
                if (!hadScrolled && !searchListState.canScrollBackward && available.y > 1550f) {
                    HapticsEngine.stage1Snap(context)
                    closeOverlay()
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    val isLivePullPreview = !isOpen && rawPullProg > 0.01f
    val isClosingFromOpen = !isOpen && !isLivePullPreview
    val bottomWellHeightPx = when {
        isOpen -> maxOf(liveImeLiftPx, if (imeHoldActive) imeDockHoldPx else 0f)
        isLivePullPreview -> livePullWellPx
        isClosingFromOpen -> maxOf(liveImeLiftPx, closingImeHoldPx)
        else -> 0f
    }
    val activeBarTranslationY = when {
        isOpen -> carryOffsetY
        isLivePullPreview -> livePullBarSlidePx
        isClosingFromOpen -> closingCarryOffsetY * openFraction
        else -> 0f
    }

    val baseOpenScrimAlpha = if (isFloatingPalette) 0.76f else (if (isDarkSearch) 0.86f else 0.82f)
    // Continuous monotonic backdrop scrim: 0% -> 86% across pull, holds steady across release, and fades monotonically on close!
    val unifiedScrimAlpha = (baseOpenScrimAlpha * masterBackdropProgress).coerceIn(0f, baseOpenScrimAlpha)
    val pullTintStrength = ((1f - openFraction) * pullClamped01).coerceIn(0f, 1f)
    val pullVeilColors = if (pullSessionFromTop) {
        listOf(
            accent.copy(alpha = (if (isDarkSearch) 0.16f else 0.11f) * pullTintStrength),
            Color.Transparent,
        )
    } else {
        listOf(
            Color.Transparent,
            accent.copy(alpha = (if (isDarkSearch) 0.15f else 0.10f) * pullTintStrength),
        )
    }
    // Live Specular Continuum Menu Unveil: the REAL Search Menu materializes smoothly during Pull-to-Search
    // with 0.000 discontinuity on release (zero style swap!) and dissolves cleanly on exit!
    val resultsVisualAlpha = when {
        isOpen -> {
            val enterAlpha = if (openedFromPull) {
                (releaseResultsAlpha + (1f - releaseResultsAlpha) * openFraction).coerceIn(0f, 1f)
            } else {
                ((openFraction - 0.06f) / 0.94f).coerceIn(0f, 1f)
            }
            val dragFade = (1f - 0.86f * dismissProg01).coerceIn(0.10f, 1f)
            (enterAlpha * dragFade).coerceIn(0f, 1f)
        }
        isLivePullPreview -> livePullResultsAlpha
        isClosingFromOpen -> {
            val exitPhase = ((masterBackdropProgress - 0.24f) / 0.76f).coerceIn(0f, 1f)
            exitPhase * exitPhase
        }
        else -> 0f
    }
    val resultsStageSlidePx = when {
        isOpen -> releaseResultsSlidePx * (1f - openFraction)
        isLivePullPreview -> livePullResultsSlidePx
        else -> 0f
    }
    val resultsStageScale = when {
        isOpen -> releaseResultsScale + (1f - releaseResultsScale) * openFraction
        isLivePullPreview -> livePullResultsScale
        else -> 1f
    }
    val sheetDetachedCornerDp = (26f * dismissProg01).dp
    val floatingBottomInsetPx = if (isFloatingPalette) {
        navBottomPx + bottomWellHeightPx.roundToInt()
    } else {
        navBottomPx
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { outerOverlayHeightPx = it.height.toFloat() }
            .background(ObsidianSurface.copy(alpha = unifiedScrimAlpha))
            .then(
                if (pullTintStrength > 0.005f) {
                    Modifier.background(Brush.verticalGradient(colors = pullVeilColors))
                } else {
                    Modifier
                },
            )
            .then(
                if (isOpen) {
                    Modifier.pointerInput(Unit) { detectTapGestures { closeOverlay() } }
                } else {
                    Modifier
                },
            )
            .then(if (isFloatingPalette) Modifier.statusBarsPadding() else Modifier)
            .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal))
            .windowInsetsPadding(WindowInsets(bottom = floatingBottomInsetPx)),
    ) {
        Column(
            modifier = Modifier
                .onSizeChanged { innerColumnHeightPx = it.height.toFloat() }
                .then(if (isOpen) Modifier.nestedScroll(searchDismissNestedScroll) else Modifier)
                .graphicsLayer {
                    translationY = when {
                        isOpen -> {
                            val tapRise = if (!openedFromPull && !openedWithImeExpectation) {
                                (1f - openFraction) * 14.dp.toPx()
                            } else {
                                0f
                            }
                            dismissOffsetPx + tapRise
                        }
                        isClosingFromOpen -> closingDismissOffsetPx + (1f - openFraction) * 26.dp.toPx()
                        else -> 0f
                    }
                    val sc = if (isClosingFromOpen) {
                        0.97f + 0.03f * openFraction
                    } else {
                        1f - 0.036f * dismissProg01
                    }
                    scaleX = sc
                    scaleY = sc
                }
                .then(
                    if (isFloatingPalette) {
                        Modifier
                            .padding(horizontal = 24.dp, vertical = 16.dp)
                            .widthIn(max = 720.dp)
                            .fillMaxSize()
                            .then(
                                if (openFraction > 0.04f) {
                                    Modifier.specularGlass(
                                        shape = RoundedCornerShape(28.dp),
                                        accentTint = accent,
                                        fillAlpha = 0.88f * openFraction,
                                        cornerRadiusDp = 28.dp,
                                    )
                                } else {
                                    Modifier
                                },
                            )
                            .padding(horizontal = 18.dp, vertical = 14.dp)
                    } else {
                        Modifier
                            .fillMaxSize()
                            .then(
                                if (isOpen && dismissProg01 > 0.03f) {
                                    Modifier
                                        .clip(RoundedCornerShape(topStart = sheetDetachedCornerDp, topEnd = sheetDetachedCornerDp))
                                        .border(
                                            width = 0.95.dp,
                                            color = accent.copy(alpha = 0.34f * dismissProg01),
                                            shape = RoundedCornerShape(topStart = sheetDetachedCornerDp, topEnd = sheetDetachedCornerDp),
                                        )
                                } else {
                                    Modifier
                                },
                            )
                            .padding(start = 14.dp, end = 14.dp)
                    },
                )
                .then(if (isOpen) Modifier.testTag("app-drawer") else Modifier),
        ) {
        // Frosted Specular Pull-Down Handle Pill at the top when open
        if (isOpen || resultsVisualAlpha > 0.02f) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = resultsVisualAlpha }
                    .padding(top = if (isFloatingPalette) 0.dp else (statusBarTopDp + 4.dp), bottom = 2.dp)
                    .height(18.dp)
                    .then(
                        if (isOpen) {
                            Modifier.pointerInput(dismissThresholdPx) {
                                var lastDragDy = 0f
                                detectVerticalDragGestures(
                                    onDragStart = { lastDragDy = 0f },
                                    onDragEnd = { settleDismissPull(lastDragDy * 42f) },
                                    onDragCancel = { settleDismissPull(0f) },
                                ) { change, dragAmount ->
                                    change.consume()
                                    lastDragDy = dragAmount
                                    applyDismissPullDelta(dragAmount)
                                }
                            }
                        } else {
                            Modifier
                        },
                    ),
            ) {
                Box(
                    modifier = Modifier
                        .width(if (dismissArmed) 46.dp else 36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(
                            if (dismissArmed) accent
                            else primaryText.copy(alpha = 0.24f + 0.32f * dismissProg01),
                        ),
                )
            }
        }

        // Upper Content Stage above THE Unified Search Bar:
        // Cross-dissolves seamlessly between the 5-Feature Illustrated Bento Showcase (during pull)
        // and the live Pre-Indexed Universal Search Results LazyColumn (when open)!
        BoxWithConstraints(
            contentAlignment = Alignment.BottomCenter,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
        val stageMaxHeight = maxHeight
        if (isOpen || resultsVisualAlpha > 0.01f) {
        LazyColumn(
            state = searchListState,
            userScrollEnabled = isOpen,
            contentPadding = if (isFloatingPalette) {
                PaddingValues(vertical = 2.dp)
            } else {
                PaddingValues(top = 4.dp, bottom = 4.dp)
            },
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = resultsVisualAlpha
                    translationY = resultsStageSlidePx
                    scaleX = resultsStageScale
                    scaleY = resultsStageScale
                }
                .volnaProgressiveSafeAreaBlur(
                    topBlurZoneDp = topBlurZoneDp,
                    topStrength = { searchListState.topSafeBlurStrength(topRampPx) },
                    bottomBlurZoneDp = 18.dp,
                    bottomStrength = { if (searchListState.canScrollForward) 0.85f else 0f },
                )
                .then(
                    if (isOpen) {
                        Modifier.pointerInput(Unit) { detectTapGestures { } }
                    } else {
                        Modifier
                    },
                ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (config.drawer.privateApps.isNotEmpty()) {
                item(key = "header_notes", contentType = "header") {
                    PrivateAppsButton(allApps, config, MutedFrostText)
                }
            }

            if (flatQuery.isEmpty()) {
                if (activeClipboardInsight != null) {
                    item(key = "discovery_clipboard", contentType = "clipboard") {
                        WaveClipboardPill(insight = activeClipboardInsight, accent = accent)
                    }
                }
                if (recentSearches.isNotEmpty()) {
                    item(key = "discovery_history", contentType = "discovery_history") {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .specularGlass(RoundedCornerShape(16.dp), accentTint = accent, fillAlpha = 0.56f, cornerRadiusDp = 16.dp)
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                                .testTag("search-history-card"),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = stringResource(R.string.search_recent_queries),
                                    color = MutedFrostText,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = stringResource(R.string.search_clear_history),
                                    color = accent,
                                    fontSize = 11.sp,
                                    modifier = Modifier.clickable {
                                        HapticsEngine.stage1Snap(context)
                                        WaveStateRepository.clearSearchHistory(context)
                                    },
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                recentSearches.forEach { pastQuery ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color.White.copy(alpha = 0.08f))
                                            .clickable {
                                                HapticsEngine.stage1Snap(context)
                                                queryField = TextFieldValue(pastQuery, TextRange(pastQuery.length))
                                            }
                                            .padding(start = 9.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                                    ) {
                                        SearchGlyph(size = 10.dp, color = MutedFrostText)
                                        Text(
                                            text = pastQuery,
                                            color = primaryText,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .clickable {
                                                    WaveStateRepository.removeSearchQuery(context, pastQuery)
                                                },
                                        ) {
                                            CloseGlyph(size = 7.dp, color = MutedFrostText)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (recentlyOpenedApps.isNotEmpty()) {
                    item(key = "discovery_recent_apps", contentType = "discovery_apps") {
                        CompactDiscoveryAppRow(
                            title = stringResource(R.string.search_recent_opened),
                            apps = recentlyOpenedApps,
                            customNames = customNames,
                            iconPx = iconPx36,
                            accent = accent,
                            primaryText = primaryText,
                            onOpenApp = { app ->
                                if (!isOpen) return@CompactDiscoveryAppRow
                                HapticsEngine.stage1Snap(context)
                                openApp(context, app)
                                completeSearchActionAndClose()
                            },
                            onLongPressApp = onLongPressApp,
                        )
                    }
                }

                if (newlyInstalledApps.isNotEmpty()) {
                    item(key = "discovery_new_apps", contentType = "discovery_apps") {
                        CompactDiscoveryAppRow(
                            title = stringResource(R.string.search_newly_installed),
                            apps = newlyInstalledApps,
                            customNames = customNames,
                            iconPx = iconPx36,
                            accent = accent,
                            primaryText = primaryText,
                            onOpenApp = { app ->
                                if (!isOpen) return@CompactDiscoveryAppRow
                                HapticsEngine.stage1Snap(context)
                                openApp(context, app)
                                completeSearchActionAndClose()
                            },
                            onLongPressApp = onLongPressApp,
                        )
                    }
                }
            }

            if (stickyCmd != null) {
                item(key = "sticky_cmd", contentType = "sticky") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .specularGlass(RoundedCornerShape(18.dp), accentTint = accent, fillAlpha = 0.76f, cornerRadiusDp = 18.dp)
                            .clickable {
                                HapticsEngine.stage1Snap(context)
                                WaveStateRepository.addStickyPin(context, stickyCmd.text)
                                completeSearchActionAndClose()
                            }
                            .padding(14.dp)
                            .testTag("sticky-pin-create-card"),
                    ) {
                        PinNoteVectorGlyph(size = 16.dp, color = accent)
                        Text(
                            text = stringResource(R.string.pin_note_action, stickyCmd.text),
                            color = primaryText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            if (mathAnswer != null) {
                item(key = "math_answer", contentType = "math") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .specularGlass(RoundedCornerShape(18.dp), accentTint = accent, fillAlpha = 0.76f, cornerRadiusDp = 18.dp)
                            .clickable {
                                HapticsEngine.stage1Snap(context)
                                ClipboardAnalyzer.copyInternal(context, "Math Result", mathAnswer)
                                Toast.makeText(context, context.getString(R.string.copied, mathAnswer), Toast.LENGTH_SHORT).show()
                            }
                            .padding(horizontal = 16.dp, vertical = 13.dp)
                            .testTag("search-answer"),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "= $mathAnswer",
                                color = primaryText,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = stringResource(R.string.tap_to_copy),
                                color = MutedFrostText,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            }

            if (parsedBankCard != null) {
                item(key = "bank_card_hub", contentType = "bank_card_hub") {
                    WaveBankCardHubCard(
                        card = parsedBankCard,
                        accent = accent,
                        onActionTriggered = {
                            completeSearchActionAndClose()
                        },
                    )
                }
            }

            if (parsedPhone != null) {
                item(key = "phone_hub", contentType = "phone_hub") {
                    WavePhoneHubCard(
                        phone = parsedPhone,
                        contact = resolvedPhoneContact,
                        accent = accent,
                        onActionTriggered = {
                            WaveStateRepository.recordSearchQuery(context, flatQuery)
                            completeSearchActionAndClose()
                        },
                    )
                }
            }

            if (parsedEmail != null) {
                item(key = "email_hub", contentType = "email_hub") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        WaveEmailHubCard(
                            email = parsedEmail,
                            contact = resolvedEmailContact,
                            accent = accent,
                            onActionTriggered = {
                                WaveStateRepository.recordSearchQuery(context, flatQuery)
                                closeOverlay()
                            },
                        )
                        if (connectedDeviceBridge != null) {
                            WaveKdeConnectClipboardBridgePill(
                                bridge = connectedDeviceBridge!!,
                                rawText = parsedEmail.address,
                                onSent = {
                                    ClipboardAnalyzer.copyInternal(context, "Search Email", parsedEmail.address)
                                    WaveStateRepository.recordSearchQuery(context, flatQuery)
                                    completeSearchActionAndClose()
                                },
                            )
                        }
                        VolnaClipboardPluginActionsRow(
                            insight = ClipboardInsight.Email(
                                clipKey = "search:${parsedEmail.address.hashCode()}",
                                clipHash = parsedEmail.address.hashCode(),
                                email = parsedEmail,
                                contact = resolvedEmailContact,
                            ),
                            accent = accent,
                        )
                    }
                }
            }

            if (parsedSocialHandle != null) {
                item(key = "social_handle_hub", contentType = "social_handle_hub") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        WaveSocialHandleHubCard(
                            handle = parsedSocialHandle,
                            accent = accent,
                            onActionTriggered = {
                                WaveStateRepository.recordSearchQuery(context, flatQuery)
                                closeOverlay()
                            },
                        )
                        if (connectedDeviceBridge != null) {
                            WaveKdeConnectClipboardBridgePill(
                                bridge = connectedDeviceBridge!!,
                                rawText = parsedSocialHandle.handleWithAt,
                                onSent = {
                                    ClipboardAnalyzer.copyInternal(context, "Search Handle", parsedSocialHandle.handleWithAt)
                                    WaveStateRepository.recordSearchQuery(context, flatQuery)
                                    completeSearchActionAndClose()
                                },
                            )
                        }
                        VolnaClipboardPluginActionsRow(
                            insight = ClipboardInsight.SocialHandle(
                                clipKey = "search:${parsedSocialHandle.handleWithAt.hashCode()}",
                                clipHash = parsedSocialHandle.handleWithAt.hashCode(),
                                handle = parsedSocialHandle,
                            ),
                            accent = accent,
                        )
                    }
                }
            }

            if (parsedLocation != null) {
                item(key = "location_hub", contentType = "location_hub") {
                    WaveLocationHubCard(
                        location = parsedLocation,
                        accent = accent,
                        onActionTriggered = {
                            WaveStateRepository.recordSearchQuery(context, flatQuery)
                            completeSearchActionAndClose()
                        },
                    )
                }
            }

            if (parsedUrl != null) {
                item(key = "url_hub", contentType = "url_hub") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        WaveLinkHubCard(
                            url = parsedUrl.url,
                            domain = parsedUrl.domain,
                            pathPreview = parsedUrl.pathPreview,
                            accent = accent,
                            onActionTriggered = {
                                WaveStateRepository.recordSearchQuery(context, flatQuery)
                                closeOverlay()
                            },
                        )
                        if (connectedDeviceBridge != null) {
                            WaveKdeConnectClipboardBridgePill(
                                bridge = connectedDeviceBridge!!,
                                rawText = parsedUrl.url,
                                onSent = {
                                    ClipboardAnalyzer.copyInternal(context, "Search URL", parsedUrl.url)
                                    WaveStateRepository.recordSearchQuery(context, flatQuery)
                                    completeSearchActionAndClose()
                                },
                            )
                        }
                        VolnaClipboardPluginActionsRow(
                            insight = ClipboardInsight.Url(
                                clipKey = "search:${parsedUrl.url.hashCode()}",
                                clipHash = parsedUrl.url.hashCode(),
                                url = parsedUrl.url,
                                domain = parsedUrl.domain,
                            ),
                            accent = accent,
                        )
                    }
                }
            }

            if (pluginCommandPreviews.isNotEmpty() && stickyCmd == null) {
                item(key = "plugin_command_previews", contentType = "plugin_command") {
                    VolnaSearchCommandPreviewSection(
                        previews = pluginCommandPreviews,
                        rawQuery = rawQuery,
                        defaultAccent = accent,
                        onCommitted = {
                            if (flatQuery.length >= 2) WaveStateRepository.recordSearchQuery(context, flatQuery)
                            completeSearchActionAndClose()
                        },
                    )
                }
            }

            val aiPromptText = rawQuery.trim()
            if (flatQuery.isNotEmpty() && stickyCmd == null && parsedUrl == null && parsedEmail == null && parsedSocialHandle == null) {
                item(key = "external_routers", contentType = "external") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(5.5.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .specularGlass(RoundedCornerShape(16.dp), accentTint = accent, fillAlpha = 0.62f, cornerRadiusDp = 16.dp)
                            .padding(horizontal = 9.dp, vertical = 7.5.dp)
                            .testTag("external-query-bar"),
                    ) {
                        DualAiActionRow(
                            promptText = aiPromptText,
                            onActionDone = {
                                WaveStateRepository.recordSearchQuery(context, flatQuery)
                                completeSearchActionAndClose()
                            },
                        )
                        val waveStateForSearch by WaveStateRepository.state.collectAsState()
                        val activeAnonEngines = remember(waveStateForSearch.searchAnonEngines) {
                            ExternalRouters.resolveActiveAnonSearchEngines(waveStateForSearch.searchAnonEngines)
                        }
                        if (activeAnonEngines.isNotEmpty() || (installedStores.isNotEmpty() && showAppStoreButtons)) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.5.dp),
                                verticalArrangement = Arrangement.spacedBy(5.5.dp),
                            ) {
                                activeAnonEngines.forEach { engine ->
                                    val localizedLabel = when (engine.id) {
                                        "google" -> stringResource(R.string.search_google_anon)
                                        "yandex" -> stringResource(R.string.search_yandex_anon)
                                        else -> engine.defaultLabel
                                    }
                                    AnonSearchChip(
                                        label = localizedLabel,
                                        tag = engine.testTag,
                                    ) {
                                        WaveStateRepository.recordSearchQuery(context, flatQuery)
                                        ExternalRouters.openAnonSearchEngine(context, engine, flatQuery)
                                        completeSearchActionAndClose()
                                    }
                                }
                                if (installedStores.isNotEmpty() && showAppStoreButtons) {
                                    val singleStore = installedStores.size == 1
                                    installedStores.forEach { store ->
                                        val label = when (store.kind) {
                                            AppStoreKind.GOOGLE_PLAY -> stringResource(
                                                if (singleStore) R.string.search_store_play_full else R.string.search_store_play_short,
                                            )
                                            AppStoreKind.FDROID -> stringResource(
                                                if (singleStore) R.string.search_store_fdroid_full else R.string.search_store_fdroid_short,
                                            )
                                        }
                                        val storeEntry = appsByPackage[store.packageName]
                                            ?: allApps.firstOrNull { it.packageName == store.packageName }
                                        AppStoreSearchChip(
                                            label = label,
                                            storeApp = storeEntry,
                                            iconPx = iconPx24,
                                            accent = accent,
                                            tag = store.testTag,
                                        ) {
                                            WaveStateRepository.recordSearchQuery(context, flatQuery)
                                            ExternalRouters.searchInAppStore(context, store, flatQuery)
                                            completeSearchActionAndClose()
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (
                !contactsPermissionGranted &&
                flatQuery.length >= 2 &&
                parsedPhone == null &&
                stickyCmd == null &&
                mathAnswer == null &&
                parsedUrl == null &&
                parsedEmail == null &&
                parsedSocialHandle == null &&
                parsedBankCard == null &&
                (!contactsBannerDismissedInSession || rankedShortcuts.isNotEmpty())
            ) {
                item(key = "enable_contact_search_banner", contentType = "contact_perm") {
                    WaveEnableContactSearchCard(
                        accent = accent,
                        primaryText = primaryText,
                        showDismiss = rankedShortcuts.isEmpty(),
                        onConnect = {
                            HapticsEngine.stage1Snap(context)
                            requestContactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                        },
                        onDismiss = {
                            contactsBannerDismissedInSession = true
                        },
                    )
                }
            }

            items(
                items = rankedContacts,
                key = { "contact_${it.contactId}" },
                contentType = { "contact_card" },
            ) { matchedContact ->
                WaveContactSearchCard(
                    contact = matchedContact,
                    matchedPersonShortcuts = shortcutsByContactId[matchedContact.contactId].orEmpty(),
                    smsPackages = smsPackagesSet,
                    appsByPackage = appsByPackage,
                    customNames = customNames,
                    iconPx24 = iconPx24,
                    accent = accent,
                    primaryText = primaryText,
                    onActionCommitted = {
                        if (flatQuery.length >= 2) WaveStateRepository.recordSearchQuery(context, flatQuery)
                        completeSearchActionAndClose()
                    },
                )
            }

            items(
                items = rankedShortcuts,
                key = { "sc_${it.`package`}_${it.id}" },
                contentType = { "shortcut" },
            ) { sc ->
                val parentApp = appsByPackage[sc.`package`]
                val parentDisplayName = parentApp?.let { customNames[it.packageName] ?: it.label } ?: sc.`package`
                ShortcutSearchResultRow(
                    shortcut = sc,
                    parentApp = parentApp,
                    parentDisplayName = parentDisplayName,
                    iconPx36 = iconPx36,
                    primaryText = primaryText,
                ) {
                    HapticsEngine.stage1Snap(context)
                    if (flatQuery.length >= 2) WaveStateRepository.recordSearchQuery(context, flatQuery)
                    Shortcuts.start(context, sc)
                    completeSearchActionAndClose()
                }
            }

            if (isIndexingApps && visibleRankedApps.isEmpty()) {
                item(key = "cold_search_skeletons", contentType = "skeleton") {
                    WaveSearchSkeletonList(accent = accent)
                }
            }

            if (isFloatingPalette) {
                val pairedRows = visibleRankedApps.chunked(2)
                items(
                    items = pairedRows,
                    key = { pair -> pair.joinToString("|") { it.item.key } },
                    contentType = { "app_pair" },
                ) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        pair.forEach { match ->
                            SearchAppResultRow(
                                app = match.item,
                                customNames = customNames,
                                iconPx40 = iconPx40,
                                primaryText = primaryText,
                                accent = accent,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    if (isOpen) {
                                        HapticsEngine.stage1Snap(context)
                                    if (flatQuery.length >= 2) WaveStateRepository.recordSearchQuery(context, flatQuery)
                                    openApp(context, match.item)
                                    completeSearchActionAndClose()
                                    }
                                },
                                onLongClick = {
                                    HapticsEngine.stage1Snap(context)
                                    onLongPressApp(match.item)
                                },
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            } else {
                items(
                    items = visibleRankedApps,
                    key = { it.item.key },
                    contentType = { "app" },
                ) { match ->
                    SearchAppResultRow(
                        app = match.item,
                        customNames = customNames,
                        iconPx40 = iconPx40,
                        primaryText = primaryText,
                        accent = accent,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            if (isOpen) {
                                HapticsEngine.stage1Snap(context)
                            if (flatQuery.length >= 2) WaveStateRepository.recordSearchQuery(context, flatQuery)
                            openApp(context, match.item)
                            completeSearchActionAndClose()
                            }
                        },
                        onLongClick = {
                            HapticsEngine.stage1Snap(context)
                            onLongPressApp(match.item)
                        },
                    )
                }
            }
        }

        if ((showInlineGigaSetup && gigaModelState !is GigaModelState.Ready) || gigaModelState is GigaModelState.Downloading) {
            Spacer(Modifier.height(6.dp))
            Column(
                verticalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) { detectTapGestures { } }
                    .specularGlass(RoundedCornerShape(16.dp), accentTint = accent, fillAlpha = 0.82f, cornerRadiusDp = 16.dp)
                    .padding(horizontal = 12.dp, vertical = 9.dp)
                    .testTag("giga-search-setup-card"),
            ) {
                when (val st = gigaModelState) {
                    is GigaModelState.Downloading -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(R.string.giga_downloading_fmt, st.progressPercent, st.downloadedMb, st.totalMb),
                                color = primaryText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = stringResource(R.string.giga_cancel_download_btn),
                                color = Color(0xFFFF8A80),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable {
                                    HapticsEngine.stage1Snap(context)
                                    GigaTranscribeManager.cancelDownload(context)
                                },
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (st.progressPercent / 100f).coerceIn(0.02f, 1f) },
                            color = accent,
                            trackColor = Color.White.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                        )
                    }
                    else -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = (st as? GigaModelState.Error)?.message
                                    ?: stringResource(R.string.giga_search_setup_prompt),
                                color = if (st is GigaModelState.Error) Color(0xFFFF8A80) else MutedFrostText,
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f),
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .clickable { showInlineGigaSetup = false },
                            ) {
                                CloseGlyph(size = 8.dp, color = MutedFrostText)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(accent.copy(alpha = 0.22f))
                                    .clickable {
                                        HapticsEngine.stage1Snap(context)
                                        GigaTranscribeManager.startDownload(context, gigaModelUrl)
                                    }
                                    .padding(horizontal = 11.dp, vertical = 6.dp),
                            ) {
                                DownloadArrowVectorGlyph(size = 13.dp, color = accent)
                                Text(
                                    text = stringResource(R.string.giga_download_btn),
                                    color = accent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Text(
                                text = stringResource(R.string.giga_open_link_btn),
                                color = primaryText,
                                fontSize = 12.sp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .clickable {
                                        ExternalRouters.openUrlAnonymously(context, gigaModelUrl)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                            Text(
                                text = stringResource(R.string.customize),
                                color = MutedFrostText,
                                fontSize = 12.sp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        closeOverlay()
                                        onOpenSettings()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        }

        }


        }

        Spacer(Modifier.height(8.dp))

        // THE ONE SINGLE UNIFIED SEARCH BAR:
        // Literally the exact same Specular Live-Glass Capsule across Pull Preview -> Typing -> Live GigaAM Dictation!
        run {
            val vState = gigaVoiceState
            val isRecordingVoice = vState is GigaVoiceState.Recording
            val isTranscribingVoice = vState is GigaVoiceState.Transcribing
            val isVoiceActive = isRecordingVoice || isTranscribingVoice

            val smoothMicLevel by animateFloatAsState(
                targetValue = (vState as? GigaVoiceState.Recording)?.level ?: if (isTranscribingVoice) 0.35f else 0f,
                animationSpec = waveSpring(stiffness = 520f),
                label = "unifiedMicLevel",
            )
            val voiceWaveTransition = rememberInfiniteTransition(label = "voiceWavePhase")
            val voiceWavePhase by voiceWaveTransition.animateFloat(
                initialValue = 0f,
                targetValue = (Math.PI * 2.0).toFloat(),
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 920, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
                label = "voiceWavePhaseRad",
            )
            val recordingElapsedMs = (vState as? GigaVoiceState.Recording)?.elapsedMs ?: 0L
            val recordingTimeFraction = if (isRecordingVoice) {
                (recordingElapsedMs.toFloat() / GigaTranscribeManager.MAX_RECORDING_MS).coerceIn(0f, 1f)
            } else {
                0f
            }

            val isExpandedMultiline = isOpen && (rawQuery.length > 34 || '\n' in rawQuery)
            val barCornerDp = if (isExpandedMultiline) 22.dp else 28.dp
            val capsuleShape = RoundedCornerShape(barCornerDp)
            val barWidthFrac = when {
                isOpen -> if (openedFromPull) {
                    (releasePullWidthFrac + (1f - releasePullWidthFrac) * openFraction).coerceIn(0.78f, 1f)
                } else {
                    1f
                }
                isClosingFromOpen -> 1f
                else -> livePreviewWidthFrac
            }
            val pullBarScale = when {
                isOpen -> if (openedFromPull) {
                    releasePullScale + (1f - releasePullScale) * openFraction
                } else {
                    1f
                }
                isClosingFromOpen -> 0.985f + 0.015f * openFraction
                else -> livePreviewScale
            }
            val pullCapsuleFade = run {
                val p = ((pullClamped01 - 0.01f) / 0.34f).coerceIn(0f, 1f)
                p * p * (3f - 2f * p)
            }
            val barOverallAlpha = when {
                isOpen -> {
                    val baseA = if (openedFromPull) 1f else openFraction.coerceIn(0f, 1f)
                    (baseA * (1f - 0.52f * dismissProg01)).coerceIn(0.25f, 1f)
                }
                isClosingFromOpen -> ((masterBackdropProgress - 0.08f) / 0.92f).coerceIn(0f, 1f)
                else -> pullCapsuleFade
            }
            val modelReady = gigaModelState is GigaModelState.Ready
            val morphCyan = Color(0xFF38BDF8)

            // 120Hz Word-Level Addition Cascade & Auto-Correction Shimmer VisualTransformation (1:1 OffsetMapping.Identity)
            val liveVoiceVisualTransformation = remember(
                voiceWordEvents,
                voiceAnimClockMs,
                voiceInsertedStart,
                voiceInsertedEnd,
                primaryText,
                accent,
            ) {
                if (voiceWordEvents.isEmpty()) {
                    VisualTransformation.None
                } else {
                    VisualTransformation { original ->
                        val src = original.text
                        val len = src.length
                        if (len == 0) {
                            TransformedText(original, OffsetMapping.Identity)
                        } else {
                            val annotated = AnnotatedString.Builder(src).apply {
                                for (ev in voiceWordEvents) {
                                    val absStart = (voiceInsertedStart + ev.relStart).coerceIn(0, len)
                                    val absEnd = (voiceInsertedStart + ev.relEnd).coerceIn(absStart, len)
                                    if (absEnd <= absStart) continue
                                    val dur = if (ev.kind == VoiceWordChangeKind.REPLACED) 540f else 380f
                                    val rawP = ((voiceAnimClockMs - ev.triggerAtMs).toFloat() / dur)
                                    if (rawP >= 1f) continue
                                    if (rawP <= 0f) {
                                        if (ev.kind == VoiceWordChangeKind.ADDED) {
                                            addStyle(
                                                SpanStyle(color = accent.copy(alpha = 0.14f)),
                                                absStart,
                                                absEnd,
                                            )
                                        } else {
                                            addStyle(
                                                SpanStyle(color = morphCyan),
                                                absStart,
                                                absEnd,
                                            )
                                        }
                                        continue
                                    }
                                    when (ev.kind) {
                                        VoiceWordChangeKind.ADDED -> {
                                            val spanCount = (absEnd - absStart).coerceAtLeast(1)
                                            for (chIdx in 0 until spanCount) {
                                                val charFrac = chIdx.toFloat() / spanCount.toFloat()
                                                val localP = ((rawP * 1.38f) - 0.38f * charFrac).coerceIn(0f, 1f)
                                                val inv = 1f - localP
                                                val ease = 1f - inv * inv * inv
                                                val col = lerp(accent, primaryText, (ease * 1.08f).coerceIn(0f, 1f))
                                                    .copy(alpha = (0.14f + 0.86f * ease).coerceIn(0f, 1f))
                                                addStyle(SpanStyle(color = col), absStart + chIdx, absStart + chIdx + 1)
                                            }
                                        }
                                        VoiceWordChangeKind.REPLACED -> {
                                            val inv = 1f - rawP.coerceIn(0f, 1f)
                                            val ease = 1f - inv * inv * inv
                                            val midBlend = if (ease < 0.45f) {
                                                lerp(morphCyan, accent, (ease / 0.45f).coerceIn(0f, 1f))
                                            } else {
                                                lerp(accent, primaryText, ((ease - 0.45f) / 0.55f).coerceIn(0f, 1f))
                                            }
                                            addStyle(SpanStyle(color = midBlend), absStart, absEnd)
                                        }
                                    }
                                }
                            }.toAnnotatedString()
                            TransformedText(annotated, OffsetMapping.Identity)
                        }
                    }
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationY = activeBarTranslationY
                        scaleX = pullBarScale
                        scaleY = pullBarScale
                        alpha = barOverallAlpha
                    }
                    .then(
                        if (isOpen) {
                            Modifier.pointerInput(Unit) { detectTapGestures { } }
                        } else {
                            Modifier
                        },
                    ),
            ) {
                // THE ONE FULL-WIDTH PERSISTENT SPECULAR LIVE-GLASS CAPSULE (up to 10 lines, zero clutter buttons!)
                Box(
                    modifier = Modifier
                        .fillMaxWidth(barWidthFrac)
                        .heightIn(min = 56.dp, max = 272.dp)
                        .ephemeralLiveGlass(
                            shape = capsuleShape,
                            accentTint = accent,
                            fillAlpha = if (isOpen) 0.89f else (if (pullArmed) 0.90f else 0.82f),
                            cornerRadiusDp = barCornerDp,
                        )
                        .animateContentSize(
                            animationSpec = spring(
                                dampingRatio = 0.86f,
                                stiffness = Spring.StiffnessMedium,
                            ),
                        )
                        .then(
                            when {
                                isRecordingVoice -> Modifier.testTag("voice-recording-bar")
                                isTranscribingVoice -> Modifier.testTag("voice-transcribing-bar")
                                else -> Modifier
                            },
                        ),
                ) {
                    // Living acoustic aura inside the glass capsule during voice capture
                    if (isVoiceActive) {
                        Canvas(
                            modifier = Modifier
                                .matchParentSize()
                                .clip(capsuleShape),
                        ) {
                            val breathAlpha = (0.04f + 0.14f * smoothMicLevel).coerceIn(0.04f, 0.20f)
                            val shimmerX = size.width * (0.5f + 0.42f * kotlin.math.sin(voiceWavePhase))
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        accent.copy(alpha = breathAlpha),
                                        morphCyan.copy(alpha = breathAlpha * 0.45f),
                                        Color.Transparent,
                                    ),
                                    center = Offset(shimmerX, size.height * 0.5f),
                                    radius = size.width * 0.65f,
                                ),
                            )
                        }
                    }

                    // Live sweeping specular light sheen during pull & release settle!
                    val sheenVisibility = when {
                        isLivePullPreview -> pullClamped01
                        isOpen && openedFromPull -> (1f - openFraction * 1.15f).coerceIn(0f, 1f)
                        else -> 0f
                    }
                    if (sheenVisibility > 0.02f) {
                        Canvas(
                            modifier = Modifier
                                .matchParentSize()
                                .clip(capsuleShape),
                        ) {
                            val phase = if (isOpen) 1f else pullClamped01
                            val sheenCenter = size.width * (-0.15f + 1.30f * phase)
                            val bandW = size.width * 0.36f
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = (if (isDarkSearch) 0.16f else 0.36f) * sheenVisibility),
                                        accent.copy(alpha = 0.18f * sheenVisibility),
                                        Color.Transparent,
                                    ),
                                    start = Offset(sheenCenter - bandW, 0f),
                                    end = Offset(sheenCenter + bandW, size.height),
                                ),
                            )
                        }
                    }

                    Row(
                        verticalAlignment = if (isExpandedMultiline) Alignment.Bottom else Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 10.dp, top = 11.dp, bottom = 11.dp),
                    ) {
                        // 1. Left Slot: Search Magnifier morphs smoothly into 4-Bar Fluid Soundwave when speaking!
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .padding(bottom = if (isExpandedMultiline) 3.dp else 0.dp)
                                .size(30.dp),
                        ) {
                            if (isVoiceActive) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val barCount = 4
                                    val barW = 2.6.dp.toPx()
                                    val gap = 2.6.dp.toPx()
                                    val totalW = barCount * barW + (barCount - 1) * gap
                                    val startX = (size.width - totalW) * 0.5f
                                    val maxH = size.height * 0.72f
                                    val minH = size.height * 0.20f
                                    for (idx in 0 until barCount) {
                                        val wave = (kotlin.math.sin(voiceWavePhase + idx * 1.15f) * 0.5f + 0.5f)
                                        val drive = (0.22f + 0.78f * smoothMicLevel) * (0.45f + 0.55f * wave)
                                        val h = (minH + (maxH - minH) * drive).coerceIn(minH, maxH)
                                        val x = startX + idx * (barW + gap)
                                        val y = (size.height - h) * 0.5f
                                        drawRoundRect(
                                            color = lerp(accent, morphCyan, wave * 0.35f),
                                            topLeft = Offset(x, y),
                                            size = Size(barW, h),
                                            cornerRadius = CornerRadius(barW * 0.5f, barW * 0.5f),
                                        )
                                    }
                                }
                            } else {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val ringAlpha = when {
                                        isLivePullPreview -> 1f
                                        isOpen && openedFromPull -> (1f - openFraction * 1.35f).coerceIn(0f, 1f)
                                        else -> 0f
                                    }
                                    if (ringAlpha > 0.01f) {
                                        val sw = 2.dp.toPx()
                                        drawCircle(
                                            color = primaryText.copy(alpha = 0.12f * ringAlpha),
                                            style = Stroke(width = sw),
                                        )
                                        drawArc(
                                            color = accent.copy(alpha = ringAlpha),
                                            startAngle = -90f,
                                            sweepAngle = 360f * (if (isOpen) 1f else pullClamped01),
                                            useCenter = false,
                                            style = Stroke(width = sw * 1.18f, cap = StrokeCap.Round),
                                        )
                                    }
                                    val lensCol = if (isOpen || pullArmed) accent else primaryText
                                    val r = size.minDimension * 0.19f
                                    val cx = center.x - r * 0.18f
                                    val cy = center.y - r * 0.18f
                                    drawCircle(
                                        color = lensCol,
                                        radius = r,
                                        center = Offset(cx, cy),
                                        style = Stroke(width = 1.8.dp.toPx()),
                                    )
                                    drawLine(
                                        color = lensCol,
                                        start = Offset(cx + r * 0.72f, cy + r * 0.72f),
                                        end = Offset(cx + r * 1.55f, cy + r * 1.55f),
                                        strokeWidth = 1.85.dp.toPx(),
                                        cap = StrokeCap.Round,
                                    )
                                }
                            }
                        }

                        // 2. Wide Multiline Center Slot (up to 10 lines!) with Live Word-Glow & Acoustic Cursor Overlay
                        Box(
                            contentAlignment = Alignment.CenterStart,
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 2.dp),
                        ) {
                            val pullPromptAlpha = when {
                                isLivePullPreview -> 1f
                                isOpen && openedFromPull -> (1f - openFraction * 2.5f).coerceIn(0f, 1f)
                                else -> 0f
                            }
                            if (pullPromptAlpha > 0.01f) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    modifier = Modifier.graphicsLayer { alpha = pullPromptAlpha },
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(2.dp)
                                            .height(18.dp)
                                            .clip(CircleShape)
                                            .background(
                                                accent.copy(
                                                    alpha = (0.38f + 0.62f * (if (isOpen) 1f else pullClamped01)).coerceIn(0f, 1f),
                                                ),
                                            ),
                                    )
                                    Text(
                                        text = stringResource(
                                            if (pullArmed || isOpen) R.string.search_pull_release_to_open
                                            else R.string.search_pull_keep_pulling,
                                        ),
                                        color = if (pullArmed || isOpen) primaryText else MutedFrostText,
                                        fontSize = 14.sp,
                                        fontWeight = if (pullArmed || isOpen) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            if (isOpen || (isClosingFromOpen && openFraction > 0.04f)) {
                                val inputAlpha = if (isOpen && openedFromPull) {
                                    ((openFraction - 0.12f) / 0.88f).coerceIn(0f, 1f)
                                } else {
                                    openFraction.coerceIn(0f, 1f)
                                }
                                BasicTextField(
                                    value = queryField,
                                    onValueChange = {
                                        if (!isVoiceActive) {
                                            lastInputSource = "text"
                                            queryField = it
                                        }
                                    },
                                    onTextLayout = { liveTextLayout = it },
                                    visualTransformation = liveVoiceVisualTransformation,
                                    readOnly = isVoiceActive,
                                    singleLine = false,
                                    minLines = 1,
                                    maxLines = 10,
                                    textStyle = TextStyle(
                                        color = primaryText,
                                        fontSize = 16.sp,
                                        lineHeight = 22.sp,
                                        fontFamily = LocalLauncherFontFamily.current,
                                    ),
                                    cursorBrush = SolidColor(if (isVoiceActive) Color.Transparent else accent),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(
                                        onSearch = {
                                            when {
                                                stickyCmd != null -> {
                                                    HapticsEngine.stage1Snap(context)
                                                    WaveStateRepository.addStickyPin(context, stickyCmd.text)
                                                    closeOverlay()
                                                }
                                                parsedPhone != null -> {
                                                    WaveStateRepository.recordSearchQuery(context, flatQuery)
                                                    ExternalRouters.dialPhone(context, parsedPhone)
                                                    closeOverlay()
                                                }
                                                parsedEmail != null && rankedApps.isEmpty() -> {
                                                    WaveStateRepository.recordSearchQuery(context, flatQuery)
                                                    val primaryClient = ExternalRouters.detectInstalledEmailClients(context, customNames).firstOrNull()
                                                    ExternalRouters.composeEmailInClient(context, primaryClient, parsedEmail)
                                                    closeOverlay()
                                                }
                                                parsedSocialHandle != null && rankedApps.isEmpty() -> {
                                                    WaveStateRepository.recordSearchQuery(context, flatQuery)
                                                    val primarySocial = ExternalRouters.detectSocialHandleTargets(context, parsedSocialHandle, customNames).firstOrNull()
                                                    if (primarySocial != null) {
                                                        ExternalRouters.openSocialHandleTarget(context, primarySocial, parsedSocialHandle)
                                                    }
                                                    closeOverlay()
                                                }
                                                parsedUrl != null && rankedApps.isEmpty() -> {
                                                    WaveStateRepository.recordSearchQuery(context, flatQuery)
                                                    val deepApp = ExternalRouters.detectDeepLinkHandlerApps(context, parsedUrl.url, customNames).firstOrNull()
                                                    if (deepApp != null) {
                                                        ExternalRouters.openDeepLinkInApp(context, deepApp, parsedUrl.url)
                                                    } else {
                                                        ExternalRouters.openUrlNormally(context, parsedUrl.url)
                                                    }
                                                    closeOverlay()
                                                }
                                                rankedApps.isEmpty() && rankedContacts.isNotEmpty() -> {
                                                    val topContact = rankedContacts.first()
                                                    if (flatQuery.length >= 2) WaveStateRepository.recordSearchQuery(context, flatQuery)
                                                    val phoneToDial = topContact.primaryPhone
                                                    if (phoneToDial != null) {
                                                        ExternalRouters.dialPhone(context, phoneToDial)
                                                    } else {
                                                        ExternalRouters.openContactCardUri(context, topContact.lookupUri, null)
                                                    }
                                                    closeOverlay()
                                                }
                                                rankedApps.isNotEmpty() -> {
                                                    HapticsEngine.stage1Snap(context)
                                                    if (flatQuery.length >= 2) WaveStateRepository.recordSearchQuery(context, flatQuery)
                                                    openApp(context, rankedApps.first().item)
                                                    closeOverlay()
                                                }
                                                flatQuery.isNotBlank() -> {
                                                    WaveStateRepository.recordSearchQuery(context, flatQuery)
                                                    ExternalRouters.searchGoogleAnon(context, flatQuery)
                                                    closeOverlay()
                                                }
                                            }
                                        },
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .graphicsLayer { alpha = inputAlpha }
                                        .drawWithContent {
                                            val layout = liveTextLayout
                                            val synced = layout != null && layout.layoutInput.text.text == rawQuery
                                            val textLen = rawQuery.length

                                            // 1. Background Specular Halos under newly materialized & auto-corrected words!
                                            if (synced && layout != null && textLen > 0 && voiceWordEvents.isNotEmpty()) {
                                                val padX = 3.dp.toPx()
                                                val padY = 1.5.dp.toPx()
                                                val pillCr = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                                for (ev in voiceWordEvents) {
                                                    val absStart = (voiceInsertedStart + ev.relStart).coerceIn(0, textLen - 1)
                                                    val absEnd = ((voiceInsertedStart + ev.relEnd) - 1).coerceIn(absStart, textLen - 1)
                                                    val dur = if (ev.kind == VoiceWordChangeKind.REPLACED) 540f else 380f
                                                    val p = ((voiceAnimClockMs - ev.triggerAtMs).toFloat() / dur)
                                                    if (p <= 0f || p >= 1f) continue
                                                    val startLine = runCatching { layout.getLineForOffset(absStart) }.getOrDefault(-1)
                                                    val endLine = runCatching { layout.getLineForOffset(absEnd) }.getOrDefault(-1)
                                                    if (startLine >= 0 && startLine == endLine) {
                                                        val b1 = runCatching { layout.getBoundingBox(absStart) }.getOrNull()
                                                        val b2 = runCatching { layout.getBoundingBox(absEnd) }.getOrNull()
                                                        if (b1 != null && b2 != null) {
                                                            val left = (minOf(b1.left, b2.left) - padX).coerceAtLeast(0f)
                                                            val right = (maxOf(b1.right, b2.right) + padX).coerceAtMost(size.width)
                                                            val top = (minOf(b1.top, b2.top) - padY).coerceAtLeast(0f)
                                                            val bottom = (maxOf(b1.bottom, b2.bottom) + padY).coerceAtMost(size.height)
                                                            if (right > left && bottom > top) {
                                                                val bell = kotlin.math.sin(p * Math.PI.toFloat()).coerceIn(0f, 1f)
                                                                if (ev.kind == VoiceWordChangeKind.REPLACED) {
                                                                    drawRoundRect(
                                                                        brush = Brush.horizontalGradient(
                                                                            colors = listOf(
                                                                                morphCyan.copy(alpha = 0.24f * bell),
                                                                                accent.copy(alpha = 0.28f * bell),
                                                                            ),
                                                                            startX = left,
                                                                            endX = right,
                                                                        ),
                                                                        topLeft = Offset(left, top),
                                                                        size = Size(right - left, bottom - top),
                                                                        cornerRadius = pillCr,
                                                                    )
                                                                    drawRoundRect(
                                                                        color = morphCyan.copy(alpha = 0.42f * bell),
                                                                        topLeft = Offset(left, top),
                                                                        size = Size(right - left, bottom - top),
                                                                        cornerRadius = pillCr,
                                                                        style = Stroke(width = 0.85.dp.toPx()),
                                                                    )
                                                                } else {
                                                                    val sweepRight = left + (right - left) * (0.35f + 0.65f * p)
                                                                    drawRoundRect(
                                                                        brush = Brush.horizontalGradient(
                                                                            colors = listOf(
                                                                                accent.copy(alpha = 0.06f * bell),
                                                                                accent.copy(alpha = 0.22f * bell),
                                                                            ),
                                                                            startX = left,
                                                                            endX = sweepRight.coerceAtLeast(left + 1f),
                                                                        ),
                                                                        topLeft = Offset(left, top),
                                                                        size = Size((sweepRight - left).coerceAtLeast(1f), bottom - top),
                                                                        cornerRadius = pillCr,
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }

                                            drawContent()

                                            // 2. Living Acoustic Cursor Comet right at the active insertion offset (beginning, middle, or end!)
                                            if (isVoiceActive && synced && layout != null) {
                                                val safeOffset = queryField.selection.end.coerceIn(0, textLen)
                                                val cRect = runCatching { layout.getCursorRect(safeOffset) }.getOrNull()
                                                if (cRect != null) {
                                                    val cx = cRect.left.coerceIn(1.dp.toPx(), (size.width - 2.dp.toPx()).coerceAtLeast(1.dp.toPx()))
                                                    val midY = (cRect.top + cRect.bottom) * 0.5f
                                                    val baseH = (cRect.bottom - cRect.top).coerceAtLeast(16.dp.toPx())
                                                    val liveH = baseH * (0.72f + 0.28f * smoothMicLevel)
                                                    val barW = 2.4.dp.toPx()
                                                    drawCircle(
                                                        brush = Brush.radialGradient(
                                                            colors = listOf(
                                                                accent.copy(alpha = 0.34f + 0.26f * smoothMicLevel),
                                                                Color.Transparent,
                                                            ),
                                                            center = Offset(cx, midY),
                                                            radius = (10.dp.toPx() + 8.dp.toPx() * smoothMicLevel),
                                                        ),
                                                        radius = (10.dp.toPx() + 8.dp.toPx() * smoothMicLevel),
                                                        center = Offset(cx, midY),
                                                    )
                                                    drawRoundRect(
                                                        color = lerp(accent, morphCyan, 0.35f * smoothMicLevel),
                                                        topLeft = Offset(cx - barW * 0.5f, midY - liveH * 0.5f),
                                                        size = Size(barW, liveH),
                                                        cornerRadius = CornerRadius(barW * 0.5f, barW * 0.5f),
                                                    )
                                                }
                                            }
                                        }
                                        .focusRequester(focusRequester)
                                        .testTag("drawer-search"),
                                    decorationBox = { inner ->
                                        Box(contentAlignment = Alignment.CenterStart) {
                                            if (rawQuery.isEmpty()) {
                                                val placeholderStr = when {
                                                    isRecordingVoice -> stringResource(R.string.giga_voice_listening_placeholder)
                                                    isTranscribingVoice -> stringResource(R.string.giga_voice_transcribing)
                                                    else -> stringResource(R.string.search_hint_universal)
                                                }
                                                Text(
                                                    text = placeholderStr,
                                                    color = if (isVoiceActive) accent.copy(alpha = 0.88f) else MutedFrostText,
                                                    fontSize = 14.5.sp,
                                                    fontWeight = if (isVoiceActive) FontWeight.Medium else FontWeight.Normal,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            inner()
                                        }
                                    },
                                )
                            }
                        }

                        // 3. Single Iconic Right Action Medallion: Mic (idle) <-> Stop ■ with Radial Progress (recording)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .padding(bottom = if (isExpandedMultiline) 1.dp else 0.dp)
                                .size(36.dp),
                        ) {
                            when {
                                isRecordingVoice -> {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                            .clickable { GigaTranscribeManager.stopVoiceRecordingAndTranscribe(context) }
                                            .testTag("voice-stop-btn"),
                                    ) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            val haloR = size.minDimension * (0.44f + 0.06f * smoothMicLevel)
                                            drawCircle(
                                                color = accent.copy(alpha = 0.20f + 0.16f * smoothMicLevel),
                                                radius = haloR,
                                            )
                                            val ringStroke = 2.dp.toPx()
                                            val inset = ringStroke * 0.65f
                                            drawCircle(
                                                color = accent.copy(alpha = 0.24f),
                                                radius = (size.minDimension * 0.5f) - inset,
                                                style = Stroke(width = ringStroke),
                                            )
                                            if (recordingTimeFraction > 0.005f) {
                                                drawArc(
                                                    color = accent,
                                                    startAngle = -90f,
                                                    sweepAngle = 360f * recordingTimeFraction,
                                                    useCenter = false,
                                                    topLeft = Offset(inset, inset),
                                                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                                                    style = Stroke(width = ringStroke, cap = StrokeCap.Round),
                                                )
                                            }
                                        }
                                        StopSquareVectorGlyph(size = 12.dp, color = accent)
                                    }
                                }

                                isTranscribingVoice -> {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(accent.copy(alpha = 0.22f))
                                            .border(0.9.dp, accent.copy(alpha = 0.58f), CircleShape),
                                    ) {
                                        SparkleAiGlyph(size = 14.dp, color = accent)
                                    }
                                }

                                else -> {
                                    val micHighlighted = (isOpen && modelReady) || (!isOpen && pullArmed)
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(accent.copy(alpha = if (micHighlighted) 0.26f else 0.15f))
                                            .border(
                                                width = 0.9.dp,
                                                color = accent.copy(alpha = if (micHighlighted) 0.62f else 0.30f),
                                                shape = CircleShape,
                                            )
                                            .then(
                                                if (isOpen) {
                                                    Modifier
                                                        .clickable { onVoiceMicPressed() }
                                                        .testTag("voice-search-btn")
                                                } else {
                                                    Modifier
                                                },
                                            ),
                                    ) {
                                        MicVectorGlyph(
                                            size = 15.5.dp,
                                            color = accent,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!isFloatingPalette) {
            Spacer(Modifier.height(10.dp))
            val wellHeightDp = with(density) { bottomWellHeightPx.roundToInt().coerceAtLeast(0).toDp() }
            val wellRevealU = ((wellHeightDp - 36.dp) / 118.dp).coerceIn(0f, 1f)
            val wellRevealEase = wellRevealU * wellRevealU * (3f - 2f * wellRevealU)
            val imeOcclusionFrac = if (bottomWellHeightPx > 1f) {
                (liveImeLiftPx / bottomWellHeightPx).coerceIn(0f, 1f)
            } else {
                0f
            }
            val showLowerWellContent = (isLivePullPreview || (isOpen && openedFromPull && imeHoldActive)) &&
                wellRevealEase > 0.01f &&
                imeOcclusionFrac < 0.92f
            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(wellHeightDp)
                    .clipToBounds(),
            ) {
                if (showLowerWellContent) {
                    VolnaSearchKeyboardWellHints(
                        showOnboardingGrid = showOnboardingWellHints,
                        pullFromTop = if (isOpen) pullSessionFromTop else pullFromTop,
                        armed = pullArmed || isOpen,
                        revealProgress = wellRevealEase,
                        imeOcclusionFraction = imeOcclusionFrac,
                        accent = accent,
                        primaryText = primaryText,
                        isDark = isDarkSearch,
                    )
                }
            }
        }
        }
        if (!isFloatingPalette && isOpen) {
            VolnaStatusBarFrostCanopy(
                statusBarHeight = statusBarTopDp,
                accent = accent,
                strengthProvider = { searchListState.topSafeBlurStrength(topRampPx) },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SearchAppResultRow(
    app: AppEntry,
    customNames: Map<String, String>,
    iconPx40: Int,
    primaryText: Color,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val displayName = customNames[app.packageName]?.takeIf { it.isNotBlank() } ?: app.label
    val iconBmp = rememberAppIcon(app, iconPx40)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("drawer-app-${app.packageName}"),
    ) {
        Box(
            Modifier
                .size(40.dp)
                .adaptiveIconJewelFrame(RoundedCornerShape(12.dp), accent),
            contentAlignment = Alignment.Center,
        ) {
            if (iconBmp != null) {
                Image(iconBmp, contentDescription = displayName, modifier = Modifier.matchParentSize())
            } else {
                WaveIconSkeletonBox(size = 40.dp, cornerRadius = 12.dp, accent = accent)
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = displayName,
                color = primaryText,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (displayName != app.label) {
                Text(
                    text = app.label,
                    color = MutedFrostText,
                    fontSize = 11.sp,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun AppStoreSearchChip(
    label: String,
    storeApp: AppEntry?,
    iconPx: Int,
    accent: Color,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val storeBmp = storeApp?.let { rememberAppIcon(it, iconPx) }
    VolnaCompactActionPill(
        label = label,
        tint = accent,
        prominent = true,
        onClick = onClick,
        modifier = modifier.testTag(tag),
        leadingGlyph = {
            if (storeBmp != null) {
                Image(
                    bitmap = storeBmp,
                    contentDescription = label,
                    modifier = Modifier.size(14.dp).clip(RoundedCornerShape(4.dp)),
                )
            } else {
                StoreBagVectorGlyph(size = 12.dp, color = accent)
            }
        },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CompactDiscoveryAppRow(
    title: String,
    apps: List<AppEntry>,
    customNames: Map<String, String>,
    iconPx: Int,
    accent: Color,
    primaryText: Color,
    onOpenApp: (AppEntry) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
) {
    val shown = apps.take(5)
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .specularGlass(RoundedCornerShape(16.dp), accentTint = accent, fillAlpha = 0.56f, cornerRadiusDp = 16.dp)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(
            text = title,
            color = MutedFrostText,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            shown.forEach { app ->
                val label = customNames[app.packageName]?.takeIf { it.isNotBlank() } ?: app.label
                val bmp = rememberAppIcon(app, iconPx)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .combinedClickable(
                            onClick = { onOpenApp(app) },
                            onLongClick = { onLongPressApp(app) },
                        )
                        .padding(vertical = 4.dp, horizontal = 2.dp),
                ) {
                    Box(
                        Modifier
                            .size(36.dp)
                            .adaptiveIconJewelFrame(RoundedCornerShape(11.dp), accent),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (bmp != null) {
                            Image(bmp, contentDescription = label, modifier = Modifier.matchParentSize())
                        } else {
                            WaveIconSkeletonBox(size = 36.dp, cornerRadius = 11.dp, accent = accent)
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = label,
                        color = primaryText,
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            repeat((5 - shown.size).coerceAtLeast(0)) {
                Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun AnonSearchChip(
    label: String,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    VolnaCompactActionPill(
        label = label,
        tint = Color(0xFF94A3B8),
        prominent = false,
        onClick = onClick,
        modifier = modifier.testTag(tag),
        leadingGlyph = { ShieldPrivateGlyph(size = 12.dp, color = MutedFrostText) },
    )
}

@Composable
private fun ShortcutSearchResultRow(
    shortcut: ShortcutInfo,
    parentApp: AppEntry?,
    parentDisplayName: String,
    iconPx36: Int,
    primaryText: Color,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    var shortcutIcon by remember(shortcut.id, shortcut.`package`) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(shortcut.id, shortcut.`package`) {
        shortcutIcon = withContext(Dispatchers.IO) { Shortcuts.icon(context, shortcut, 76) }
    }
    val parentAppIcon = parentApp?.let { rememberAppIcon(it, iconPx36) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("search-shortcut"),
    ) {
        Box(Modifier.size(38.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .align(Alignment.TopStart)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color.White.copy(alpha = 0.08f)),
            ) {
                when {
                    shortcutIcon != null -> Image(shortcutIcon!!, contentDescription = null, modifier = Modifier.size(28.dp))
                    parentAppIcon != null -> Image(parentAppIcon, contentDescription = null, modifier = Modifier.matchParentSize())
                    else -> ChevronRightGlyph(size = 14.dp, color = MutedFrostText)
                }
            }
            if (parentAppIcon != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(18.dp)
                        .align(Alignment.BottomEnd)
                        .clip(RoundedCornerShape(5.5.dp))
                        .background(ObsidianSurface)
                        .border(1.2.dp, ObsidianSurface, RoundedCornerShape(5.5.dp)),
                ) {
                    Image(
                        bitmap = parentAppIcon,
                        contentDescription = parentDisplayName,
                        modifier = Modifier.size(16.dp).clip(RoundedCornerShape(5.dp)),
                    )
                }
            }
        }

        Spacer(Modifier.width(12.dp))

        Column(Modifier.weight(1f)) {
            Text(
                text = Shortcuts.label(shortcut),
                color = primaryText,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = parentDisplayName,
                color = MutedFrostText,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private val SKELETON_TITLE_FRACTIONS = floatArrayOf(0.46f, 0.34f, 0.56f, 0.40f, 0.50f, 0.37f, 0.44f)

/**
 * Draw-only Specular Glass Shimmer Skeleton rows shown on cold Search open while the app catalog
 * or RU/EN search index is loading in the background. Runs purely in the GPU Draw phase (0 recompositions/frame).
 */
@Composable
private fun WaveSearchSkeletonList(accent: Color) {
    val isDark = LocalIsDarkTheme.current
    val transition = rememberInfiniteTransition(label = "searchSkeletonShimmer")
    val phase by transition.animateFloat(
        initialValue = -0.45f,
        targetValue = 1.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1150, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmerPhase",
    )

    val baseTone = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF0F172A).copy(alpha = 0.07f)
    val cardTone = if (isDark) Color.White.copy(alpha = 0.035f) else Color.White.copy(alpha = 0.45f)
    val glintColor = if (isDark) accent.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.72f)

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .drawWithContent {
                drawContent()
                val bandWidth = size.width * 0.48f
                val startX = size.width * phase
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, glintColor, Color.Transparent),
                        start = Offset(startX - bandWidth, 0f),
                        end = Offset(startX + bandWidth, size.height * 0.32f),
                    ),
                )
            }
            .testTag("search-skeleton-list"),
    ) {
        SKELETON_TITLE_FRACTIONS.forEachIndexed { idx, widthFraction ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(cardTone)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(baseTone)
                        .border(0.8.dp, accent.copy(alpha = 0.16f), RoundedCornerShape(12.dp)),
                )
                Spacer(Modifier.width(14.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(widthFraction)
                            .height(14.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(baseTone),
                    )
                    if (idx % 2 == 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((widthFraction * 0.62f).coerceAtLeast(0.22f))
                                .height(9.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(baseTone.copy(alpha = baseTone.alpha * 0.65f)),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Lightweight frosted squircle placeholder rendered inside an icon slot while `rememberAppIcon`
 * decodes an uncached icon off the main thread.
 */
@Composable
private fun WaveIconSkeletonBox(
    size: Dp,
    cornerRadius: Dp,
    accent: Color,
) {
    val isDark = LocalIsDarkTheme.current
    val fill = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF0F172A).copy(alpha = 0.07f)
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(fill)
            .border(0.75.dp, accent.copy(alpha = 0.16f), shape),
    )
}

private sealed interface UnifiedContactMessengerAction {
    val key: String
    val label: String
    val packageName: String?
    val tintColor: Color
    val verifiedAccount: Boolean

    data class DirectShortcut(
        override val key: String,
        override val label: String,
        override val packageName: String,
        override val tintColor: Color,
        val shortcut: ShortcutInfo,
    ) : UnifiedContactMessengerAction {
        override val verifiedAccount: Boolean = true
    }

    data class SyncedAccount(
        override val key: String,
        override val label: String,
        val account: ContactMessengerAccount,
    ) : UnifiedContactMessengerAction {
        override val packageName: String = account.packageName
        override val tintColor: Color = Color(account.brandColorArgb)
        override val verifiedAccount: Boolean = true
    }

    data class PhoneDeepLink(
        override val key: String,
        val target: PhoneMessengerTarget,
    ) : UnifiedContactMessengerAction {
        override val label: String = target.label
        override val packageName: String? = target.packageName
        override val tintColor: Color = Color(target.brandColorArgb)
        override val verifiedAccount: Boolean = false
    }
}

@Composable
private fun WaveEnableContactSearchCard(
    accent: Color,
    primaryText: Color,
    showDismiss: Boolean,
    onConnect: () -> Unit,
    onDismiss: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .specularGlass(shape, accentTint = accent, fillAlpha = 0.68f, cornerRadiusDp = 16.dp)
            .clickable(onClick = onConnect)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("enable-contact-search-card"),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Color(0xFF22C55E).copy(alpha = 0.18f))
                .border(0.85.dp, Color(0xFF22C55E).copy(alpha = 0.44f), CircleShape),
        ) {
            PhoneVectorGlyph(size = 16.dp, color = Color(0xFF4ADE80))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.contact_search_enable_title),
                color = primaryText,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.contact_search_enable_sub),
                color = MutedFrostText,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        VolnaCompactActionPill(
            label = stringResource(R.string.contact_search_enable_btn),
            tint = accent,
            prominent = true,
            onClick = onConnect,
            modifier = Modifier.testTag("enable-contact-search-btn"),
        )
        if (showDismiss) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDismiss),
            ) {
                CloseGlyph(size = 8.5.dp, color = MutedFrostText)
            }
        }
    }
}

/**
 * Unified Specular-Glass Contact Hub Card in Universal Search:
 * - Combines 1-tap Call (`Позвонить`), SMS / matched `Сообщения` thread, synced `ContactsContract.Data` messenger
 *   profiles (`Telegram`, `WhatsApp`, `VK`, `MAX`, `Viber`, `Signal`), matched dynamic conversation shortcuts
 *   (e.g. `VK` chat shortcut + borrowed avatar photo), and installed phone-number messenger deep links!
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WaveContactSearchCard(
    contact: SearchableContact,
    matchedPersonShortcuts: List<ShortcutInfo>,
    smsPackages: Set<String>,
    appsByPackage: Map<String, AppEntry>,
    customNames: Map<String, String>,
    iconPx24: Int,
    accent: Color,
    primaryText: Color,
    onActionCommitted: () -> Unit,
) {
    val context = LocalContext.current
    val waveState by WaveStateRepository.state.collectAsState()
    var selectedPhoneIdx by remember(contact.contactId) { mutableIntStateOf(0) }
    val activePhone = contact.phones.getOrNull(selectedPhoneIdx) ?: contact.primaryPhone
    val canCall = activePhone != null && "call" in waveState.phoneSystemActions

    val directSmsShortcut = remember(matchedPersonShortcuts, smsPackages) {
        matchedPersonShortcuts.firstOrNull { it.`package` in smsPackages }
    }
    val nonSmsShortcuts = remember(matchedPersonShortcuts, smsPackages) {
        matchedPersonShortcuts.filter { it.`package` !in smsPackages }
    }

    var avatarBmp by remember(contact.contactId, contact.photoThumbnailUri, nonSmsShortcuts) {
        mutableStateOf<ImageBitmap?>(null)
    }
    LaunchedEffect(contact.contactId, contact.photoThumbnailUri, nonSmsShortcuts) {
        avatarBmp = withContext(Dispatchers.IO) {
            ContactResolver.loadAvatarThumbnail(context, contact.photoThumbnailUri)
                ?: nonSmsShortcuts.firstNotNullOfOrNull { sc -> Shortcuts.icon(context, sc, 96) }
        }
    }

    val installedPhoneMessengers by produceState<List<PhoneMessengerTarget>>(
        initialValue = emptyList(),
        waveState.phoneMessengerPackages,
        waveState.phoneAppsCustomized,
        customNames,
    ) {
        value = withContext(Dispatchers.IO) {
            ExternalRouters.detectContactSearchMessengers(
                context = context,
                selectedPackages = waveState.phoneMessengerPackages,
                customized = waveState.phoneAppsCustomized,
                customNames = customNames,
            )
        }
    }

    val unifiedMessengers = remember(
        nonSmsShortcuts,
        contact.messengerAccounts,
        installedPhoneMessengers,
        activePhone,
        appsByPackage,
        customNames,
    ) {
        val seenPkgs = HashSet<String>()
        val actions = ArrayList<UnifiedContactMessengerAction>()

        // 1. Direct matched OS conversation shortcuts (e.g. "Джихад · VK")
        for (sc in nonSmsShortcuts) {
            val pkg = sc.`package`
            if (!seenPkgs.add(pkg.lowercase())) continue
            val parentApp = appsByPackage[pkg]
            val appLbl = parentApp?.let { customNames[it.packageName]?.takeIf { n -> n.isNotBlank() } ?: it.label }
                ?: pkg.substringAfterLast('.')
            val brandColor = when {
                pkg == "com.vkontakte.android" || pkg == "com.vk.im" -> Color(0xFF42A5F5)
                pkg == "ru.oneme.app" -> Color(0xFFB39DDB)
                "whatsapp" in pkg -> Color(0xFF66BB6A)
                "telegram" in pkg || "challegram" in pkg || "nekogram" in pkg || "ayugram" in pkg -> Color(0xFF4FC3F7)
                pkg == "com.viber.voip" -> Color(0xFF9575CD)
                pkg == "org.thoughtcrime.securesms" -> Color(0xFF5C85FF)
                else -> accent
            }
            actions.add(
                UnifiedContactMessengerAction.DirectShortcut(
                    key = "sc_$pkg",
                    label = appLbl,
                    packageName = pkg,
                    tintColor = brandColor,
                    shortcut = sc,
                ),
            )
        }

        // 2. Synced ContactsContract.Data messenger profiles (Telegram user_id, WhatsApp JID, VK profile, Viber, Signal)
        for (acc in contact.messengerAccounts) {
            val pkg = acc.packageName
            if (!seenPkgs.add(pkg.lowercase())) continue
            val lbl = customNames[pkg]?.takeIf { it.isNotBlank() } ?: acc.appLabel
            actions.add(
                UnifiedContactMessengerAction.SyncedAccount(
                    key = "acc_${acc.dataId}",
                    label = lbl,
                    account = acc,
                ),
            )
        }

        // 3. Installed phone-number deep-linkable messengers (MAX, Telegram, WhatsApp, Viber, Signal)
        val hasFullPhone = activePhone != null && activePhone.digitsWithoutPlus.length >= 10
        if (hasFullPhone) {
            for (target in installedPhoneMessengers) {
                val pkgKey = (target.packageName ?: target.id).lowercase()
                if (!seenPkgs.add(pkgKey)) continue
                actions.add(
                    UnifiedContactMessengerAction.PhoneDeepLink(
                        key = "dl_$pkgKey",
                        target = target,
                    ),
                )
            }
        }
        actions
    }

    val shape = RoundedCornerShape(18.dp)
    val callEmerald = Color(0xFF22C55E)
    val callIconGreen = Color(0xFF86EFAC)

    Column(
        verticalArrangement = Arrangement.spacedBy(9.dp),
        modifier = Modifier
            .fillMaxWidth()
            .specularGlass(shape, accentTint = accent, fillAlpha = 0.72f, cornerRadiusDp = 18.dp)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("search-contact-card-${contact.contactId}"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        ExternalRouters.openContactCardUri(context, contact.lookupUri, activePhone)
                        onActionCommitted()
                    },
            ) {
                if (avatarBmp != null) {
                    Image(
                        bitmap = avatarBmp!!,
                        contentDescription = contact.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .border(0.85.dp, accent.copy(alpha = 0.36f), CircleShape),
                    )
                } else {
                    val monogram = contact.displayName.firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString() ?: "•"
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.18f))
                            .border(0.85.dp, accent.copy(alpha = 0.34f), CircleShape),
                    ) {
                        Text(
                            text = monogram,
                            color = accent,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = contact.displayName,
                        color = primaryText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (activePhone != null) {
                        Text(
                            text = activePhone.displayFormatted,
                            color = MutedFrostText,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (canCall && activePhone != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(callEmerald.copy(alpha = 0.20f))
                        .border(1.dp, callEmerald.copy(alpha = 0.54f), CircleShape)
                        .clickable {
                            ExternalRouters.dialPhone(context, activePhone)
                            onActionCommitted()
                        }
                        .testTag("contact-quick-call-btn"),
                ) {
                    PhoneVectorGlyph(size = 16.dp, color = callIconGreen)
                }
            }
        }

        if (contact.phones.size > 1) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                contact.phones.forEachIndexed { idx, ph ->
                    val isSel = idx == selectedPhoneIdx
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSel) accent.copy(alpha = 0.20f) else primaryText.copy(alpha = 0.06f))
                            .border(
                                width = 0.75.dp,
                                color = if (isSel) accent.copy(alpha = 0.52f) else primaryText.copy(alpha = 0.10f),
                                shape = RoundedCornerShape(8.dp),
                            )
                            .clickable {
                                HapticsEngine.stage1Snap(context)
                                selectedPhoneIdx = idx
                            }
                            .padding(horizontal = 8.dp, vertical = 3.5.dp),
                    ) {
                        Text(
                            text = ph.displayFormatted,
                            color = if (isSel) primaryText else MutedFrostText,
                            fontSize = 11.sp,
                            fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    }
                }
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.5.dp),
            verticalArrangement = Arrangement.spacedBy(5.5.dp),
        ) {
            if (canCall && activePhone != null) {
                VolnaCompactActionPill(
                    label = stringResource(R.string.phone_call),
                    tint = Color(0xFF4ADE80),
                    prominent = true,
                    onClick = {
                        ExternalRouters.dialPhone(context, activePhone)
                        onActionCommitted()
                    },
                    modifier = Modifier.testTag("contact-card-call"),
                    leadingGlyph = { PhoneVectorGlyph(size = 13.5.dp, color = callIconGreen) },
                )
            }

            if ("sms" in waveState.phoneSystemActions && (activePhone != null || directSmsShortcut != null)) {
                val smsApp = directSmsShortcut?.let { appsByPackage[it.`package`] }
                val smsAppBmp = smsApp?.let { rememberAppIcon(it, iconPx24) }
                val smsLabel = if (directSmsShortcut != null && smsApp != null) {
                    customNames[smsApp.packageName]?.takeIf { it.isNotBlank() } ?: smsApp.label
                } else {
                    stringResource(R.string.phone_sms)
                }
                VolnaCompactActionPill(
                    label = smsLabel,
                    tint = Color(0xFF60A5FA),
                    prominent = directSmsShortcut != null,
                    onClick = {
                        if (directSmsShortcut != null) {
                            HapticsEngine.stage1Snap(context)
                            Shortcuts.start(context, directSmsShortcut)
                        } else if (activePhone != null) {
                            ExternalRouters.sendSms(context, activePhone)
                        }
                        onActionCommitted()
                    },
                    modifier = Modifier.testTag("contact-card-sms"),
                    leadingGlyph = {
                        if (smsAppBmp != null) {
                            Image(
                                bitmap = smsAppBmp,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp).clip(RoundedCornerShape(4.dp)),
                            )
                        } else {
                            SmsVectorGlyph(size = 13.5.dp, color = Color(0xFF93C5FD))
                        }
                    },
                )
            }

            unifiedMessengers.forEach { action ->
                val appEntry = action.packageName?.let { appsByPackage[it] }
                val iconBmp = appEntry?.let { rememberAppIcon(it, iconPx24) }
                VolnaCompactActionPill(
                    label = action.label,
                    tint = action.tintColor,
                    prominent = action.verifiedAccount,
                    onClick = {
                        when (action) {
                            is UnifiedContactMessengerAction.DirectShortcut -> {
                                HapticsEngine.stage1Snap(context)
                                Shortcuts.start(context, action.shortcut)
                            }
                            is UnifiedContactMessengerAction.SyncedAccount -> {
                                ExternalRouters.openContactMessengerAccount(context, action.account, activePhone)
                            }
                            is UnifiedContactMessengerAction.PhoneDeepLink -> {
                                if (activePhone != null) {
                                    ExternalRouters.openPhoneInMessengerTarget(context, action.target, activePhone)
                                }
                            }
                        }
                        onActionCommitted()
                    },
                    modifier = Modifier.testTag("contact-card-msg-${action.key}"),
                    leadingGlyph = {
                        if (iconBmp != null) {
                            Image(
                                bitmap = iconBmp,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp).clip(RoundedCornerShape(4.dp)),
                            )
                        } else {
                            SendPlaneVectorGlyph(size = 13.dp, color = action.tintColor)
                        }
                    },
                )
            }
        }
    }
}
