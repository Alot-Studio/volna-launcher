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
import android.view.inputmethod.InputMethodManager
import androidx.compose.ui.platform.LocalView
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
import studio.alot.volna.launcher.theme.ObsidianSurface
import studio.alot.volna.launcher.theme.adaptivePrimaryTextColor
import studio.alot.volna.launcher.theme.specularGlass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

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

    // Unified Single-Bar Pull -> Open Continuum:
    // One physical Search Bar composable lives continuously from the first millimeter of Pull-to-Search
    // through finger release, keyboard rise (`imePadding`), typing, and swipe-down dismissal!
    val isDarkSearch = LocalIsDarkTheme.current
    val hostView = LocalView.current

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

    var innerColumnHeightPx by remember { mutableFloatStateOf(0f) }
    val lastLivePullTyHolder = remember { floatArrayOf(0f) }
    val wasPullingHolder = remember { booleanArrayOf(false) }

    var prevIsOpen by remember { mutableStateOf(isOpen) }
    var carryOffsetY by remember { mutableFloatStateOf(0f) }
    var openedFromPull by remember { mutableStateOf(false) }
    var closingDismissOffsetPx by remember { mutableFloatStateOf(0f) }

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
            if (carryOffsetY != 0f) {
                val startCarry = carryOffsetY
                launch {
                    try {
                        animate(
                            initialValue = startCarry,
                            targetValue = 0f,
                            animationSpec = waveSpring(dampingRatio = 1.0f, stiffness = 460f),
                        ) { v, _ ->
                            carryOffsetY = v
                        }
                    } finally {
                        carryOffsetY = 0f
                    }
                }
            }
            // Start IME rise immediately on Frame 1 so keyboard & search capsule glide in exact 120Hz lockstep!
            withFrameNanos { }
            if (GigaTranscribeManager.voiceState.value is GigaVoiceState.Idle) {
                summonSearchKeyboardReliably()
            }
            delay(240L)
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

    val rankedShortcuts = remember(preIndexedShortcuts, flatQuery) {
        if (flatQuery.length < 2) {
            emptyList()
        } else {
            RuEnSearchMatcher.rankPreIndexed(preIndexedShortcuts, flatQuery).take(5).map { it.item }
        }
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

    // Synchronous Phase-1 composition handoff: 0.000px jump on BOTH `false -> true` AND `true -> false`!
    if (isOpen && !prevIsOpen) {
        closingDismissOffsetPx = 0f
        dismissOffsetPx = 0f
        if (wasPullingHolder[0]) {
            carryOffsetY = lastLivePullTyHolder[0]
            openedFromPull = true
        } else {
            carryOffsetY = 0f
            openedFromPull = false
        }
        wasPullingHolder[0] = false
    } else if (!isOpen && prevIsOpen) {
        closingDismissOffsetPx = dismissOffsetPx
        dismissOffsetPx = 0f
        carryOffsetY = 0f
        openedFromPull = false
    }
    prevIsOpen = isOpen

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

    val pullLiftTargetPx = with(density) { (pullRestBottomClearanceDp + 18.dp).toPx() }
    val pullStartLowPx = with(density) { 18.dp.toPx() }
    val pullOverStretchPx = (rawPullProg - 1f).coerceAtLeast(0f) * with(density) { 22.dp.toPx() }
    val computedPullBarTy = if (pullFromTop) {
        val safeColH = if (innerColumnHeightPx > 100f) innerColumnHeightPx else with(density) { 640.dp.toPx() }
        val topSlotTy = -(safeColH - with(density) { (statusBarTopDp + 70.dp).toPx() }).coerceAtLeast(with(density) { 180.dp.toPx() })
        (topSlotTy - with(density) { 84.dp.toPx() } * (1f - pullClamped01)) + pullOverStretchPx
    } else {
        pullStartLowPx + (-pullLiftTargetPx - pullStartLowPx) * pullClamped01 - pullOverStretchPx
    }

    if (!isOpen && rawPullProg > 0.015f) {
        lastLivePullTyHolder[0] = computedPullBarTy
        wasPullingHolder[0] = true
    } else if (!isOpen && rawPullProg <= 0.005f) {
        wasPullingHolder[0] = false
    }

    val isLivePullPreview = !isOpen && rawPullProg > 0.01f
    val isClosingFromOpen = !isOpen && !isLivePullPreview
    val activeBarTranslationY = when {
        isOpen -> carryOffsetY
        isLivePullPreview -> computedPullBarTy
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
    // Phase-separated content fade: Search results dissolve BEFORE the backdrop blur/scrim lifts so layers never collide!
    val resultsVisualAlpha = when {
        isOpen -> {
            val enterAlpha = ((openFraction - 0.08f) / 0.92f).coerceIn(0f, 1f)
            val dragFade = (1f - 0.86f * dismissProg01).coerceIn(0.10f, 1f)
            (enterAlpha * dragFade).coerceIn(0f, 1f)
        }
        isClosingFromOpen -> {
            val exitPhase = ((masterBackdropProgress - 0.24f) / 0.76f).coerceIn(0f, 1f)
            exitPhase * exitPhase
        }
        else -> 0f
    }
    val sheetDetachedCornerDp = (26f * dismissProg01).dp

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxSize()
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
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Column(
            modifier = Modifier
                .onSizeChanged { innerColumnHeightPx = it.height.toFloat() }
                .then(if (isOpen) Modifier.nestedScroll(searchDismissNestedScroll) else Modifier)
                .graphicsLayer {
                    translationY = when {
                        isOpen -> dismissOffsetPx + (if (!openedFromPull) (1f - openFraction) * 18.dp.toPx() else 0f)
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
                            .padding(start = 14.dp, end = 14.dp, bottom = 10.dp)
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
                    if (openedFromPull && openFraction < 0.995f) {
                        translationY = (1f - openFraction) * 16.dp.toPx()
                    }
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
                                HapticsEngine.stage1Snap(context)
                                openApp(context, app)
                                closeOverlay()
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
                                HapticsEngine.stage1Snap(context)
                                openApp(context, app)
                                closeOverlay()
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
                                closeOverlay()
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
                            closeOverlay()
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
                            closeOverlay()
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
                                    closeOverlay()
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
                                    closeOverlay()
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
                            closeOverlay()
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
                                    closeOverlay()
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
                            closeOverlay()
                        },
                    )
                }
            }

            val aiPromptText = rawQuery.trim()
            if (flatQuery.isNotEmpty() && stickyCmd == null && parsedUrl == null && parsedEmail == null && parsedSocialHandle == null) {
                item(key = "external_routers", contentType = "external") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .specularGlass(RoundedCornerShape(18.dp), accentTint = accent, fillAlpha = 0.64f, cornerRadiusDp = 18.dp)
                            .padding(10.dp)
                            .testTag("external-query-bar"),
                    ) {
                        DualAiActionRow(
                            promptText = aiPromptText,
                            onActionDone = {
                                WaveStateRepository.recordSearchQuery(context, flatQuery)
                                closeOverlay()
                            },
                        )
                        val waveStateForSearch by WaveStateRepository.state.collectAsState()
                        val activeAnonEngines = remember(waveStateForSearch.searchAnonEngines) {
                            ExternalRouters.resolveActiveAnonSearchEngines(waveStateForSearch.searchAnonEngines)
                        }
                        activeAnonEngines.chunked(2).forEach { enginePair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                enginePair.forEach { engine ->
                                    val localizedLabel = when (engine.id) {
                                        "google" -> stringResource(R.string.search_google_anon)
                                        "yandex" -> stringResource(R.string.search_yandex_anon)
                                        else -> engine.defaultLabel
                                    }
                                    AnonSearchChip(
                                        label = localizedLabel,
                                        tag = engine.testTag,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        WaveStateRepository.recordSearchQuery(context, flatQuery)
                                        ExternalRouters.openAnonSearchEngine(context, engine, flatQuery)
                                        closeOverlay()
                                    }
                                }
                                if (enginePair.size == 1 && activeAnonEngines.size > 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }

                        if (installedStores.isNotEmpty() && showAppStoreButtons) {
                            val singleStore = installedStores.size == 1
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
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
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        WaveStateRepository.recordSearchQuery(context, flatQuery)
                                        ExternalRouters.searchInAppStore(context, store, flatQuery)
                                        closeOverlay()
                                    }
                                }
                            }
                        }
                    }
                }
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
                    closeOverlay()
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
                                    HapticsEngine.stage1Snap(context)
                                    if (flatQuery.length >= 2) WaveStateRepository.recordSearchQuery(context, flatQuery)
                                    openApp(context, match.item)
                                    closeOverlay()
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
                            HapticsEngine.stage1Snap(context)
                            if (flatQuery.length >= 2) WaveStateRepository.recordSearchQuery(context, flatQuery)
                            openApp(context, match.item)
                            closeOverlay()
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

        // Pull-to-Search 5-Feature Illustrated Bento Showcase + Cancel Hint Pill floating right above
        // THE SAME Search Bar during pull, and gliding smoothly upward & dissolving on release!
        val basePullLevel = if (isOpen) lastPullRevealPeak.coerceAtLeast(1f) else pullClamped01
        val rawReveal = ((basePullLevel - 0.15f) / 0.36f).coerceIn(0f, 1f)
        val smoothPullReveal = rawReveal * rawReveal * (3f - 2f * rawReveal)
        val showcaseFade = (smoothPullReveal * (1f - openFraction * 1.95f).coerceIn(0f, 1f)).coerceIn(0f, 1f)
        val showPullShowcaseLayer = (isLivePullPreview || (isOpen && openedFromPull)) && showcaseFade > 0.008f
        if (showPullShowcaseLayer && stageMaxHeight >= 340.dp) {
            val effectivePullProg = if (isOpen) 1f else ((pullClamped01 - 0.15f) / 0.85f).coerceIn(0f, 1f)
            val showcaseScale = (0.94f + 0.06f * smoothPullReveal) * (1f - 0.045f * openFraction)
            val maxSafeUpwardShiftPx = with(density) { (stageMaxHeight - 398.dp).coerceAtLeast(0.dp).toPx() }
            val topAnchoredTy = -with(density) { (stageMaxHeight - statusBarTopDp - 430.dp).coerceAtLeast(0.dp).toPx() }
            val showcaseTy = if (pullSessionFromTop) {
                topAnchoredTy - openFraction * with(density) { 26.dp.toPx() }
            } else {
                activeBarTranslationY.coerceAtLeast(-maxSafeUpwardShiftPx) - openFraction * with(density) { 28.dp.toPx() }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(9.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationY = showcaseTy
                        alpha = showcaseFade
                        scaleX = showcaseScale
                        scaleY = showcaseScale
                    }
                    .padding(bottom = 4.dp),
            ) {
                if (pullSessionFromTop) {
                    if (pullClamped01 > 0.20f || isOpen) {
                        Box(
                            modifier = Modifier
                                .volnaTintedGlassSurface(
                                    shape = RoundedCornerShape(50),
                                    cornerRadiusDp = 20.dp,
                                    tint = accent,
                                    prominent = pullArmed,
                                )
                                .padding(horizontal = 14.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.search_pull_top_cancel_hint),
                                color = if (pullArmed) accent else primaryText.copy(alpha = 0.82f),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                        }
                    }
                    VolnaSearchPullCapabilitiesShowcase(
                        progress = effectivePullProg,
                        sheenPhase = if (isOpen) 1f else pullClamped01,
                        armed = pullArmed || isOpen,
                        fromTop = true,
                        accent = accent,
                        primaryText = primaryText,
                        isDark = isDarkSearch,
                        modifier = Modifier.fillMaxWidth(0.98f),
                    )
                } else {
                    VolnaSearchPullCapabilitiesShowcase(
                        progress = effectivePullProg,
                        sheenPhase = if (isOpen) 1f else pullClamped01,
                        armed = pullArmed || isOpen,
                        fromTop = false,
                        accent = accent,
                        primaryText = primaryText,
                        isDark = isDarkSearch,
                        modifier = Modifier.fillMaxWidth(0.98f),
                    )
                    if (pullClamped01 > 0.20f || isOpen) {
                        Box(
                            modifier = Modifier
                                .volnaTintedGlassSurface(
                                    shape = RoundedCornerShape(50),
                                    cornerRadiusDp = 20.dp,
                                    tint = accent,
                                    prominent = pullArmed || isOpen,
                                )
                                .padding(horizontal = 14.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.search_pull_cancel_hint),
                                color = if (pullArmed || isOpen) accent else primaryText.copy(alpha = 0.82f),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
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
                isOpen -> if (openedFromPull) (0.96f + 0.04f * openFraction).coerceIn(0.96f, 1f) else 1f
                isClosingFromOpen -> 1f
                else -> (0.78f + 0.18f * pullClamped01).coerceIn(0.78f, 0.96f)
            }
            val pullBarScale = when {
                isOpen -> if (openedFromPull) (1f + 0.018f * (1f - openFraction)) else 1f
                isClosingFromOpen -> 0.985f + 0.015f * openFraction
                pullArmed -> 1.018f + 0.020f * (rawPullProg - 1f).coerceAtLeast(0f)
                else -> 0.89f + 0.11f * pullClamped01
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
        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
            if (iconBmp != null) {
                Image(iconBmp, contentDescription = displayName, modifier = Modifier.size(40.dp))
            } else {
                WaveIconSkeletonBox(size = 38.dp, cornerRadius = 11.dp, accent = accent)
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
    val primaryText = adaptivePrimaryTextColor()
    val storeBmp = storeApp?.let { rememberAppIcon(it, iconPx) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.13f))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 8.dp)
            .testTag(tag),
    ) {
        if (storeBmp != null) {
            Image(
                bitmap = storeBmp,
                contentDescription = label,
                modifier = Modifier.size(16.dp).clip(RoundedCornerShape(4.dp)),
            )
        } else {
            StoreBagVectorGlyph(size = 13.5.dp, color = accent)
        }
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            color = primaryText,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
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
                    Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                        if (bmp != null) {
                            Image(bmp, contentDescription = label, modifier = Modifier.size(36.dp))
                        } else {
                            WaveIconSkeletonBox(size = 34.dp, cornerRadius = 10.dp, accent = accent)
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
    val primaryText = adaptivePrimaryTextColor()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag(tag),
    ) {
        ShieldPrivateGlyph(size = 13.dp, color = MutedFrostText)
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            color = primaryText,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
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
                    parentAppIcon != null -> Image(parentAppIcon, contentDescription = null, modifier = Modifier.size(26.dp))
                    else -> ChevronRightGlyph(size = 14.dp, color = MutedFrostText)
                }
            }
            if (parentAppIcon != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(18.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(ObsidianSurface)
                        .border(1.2.dp, ObsidianSurface, CircleShape),
                ) {
                    Image(
                        bitmap = parentAppIcon,
                        contentDescription = parentDisplayName,
                        modifier = Modifier.size(16.dp).clip(CircleShape),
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
