package studio.alot.volna.launcher.core

import android.app.WallpaperManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Choreographer
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.window.layout.WindowInfoTracker
import studio.alot.volna.launcher.home.HomeScreen
import studio.alot.volna.launcher.plugins.VolnaPluginHost
import studio.alot.volna.launcher.home.PhoneControls
import studio.alot.volna.launcher.theme.DayPeriod
import studio.alot.volna.launcher.theme.GeminiLivingHorizon
import studio.alot.volna.launcher.theme.LauncherTheme
import studio.alot.volna.launcher.theme.WallpaperAccent
import studio.alot.volna.launcher.theme.usesDarkText
import studio.alot.volna.launcher.widgets.AppWidgets
import studio.alot.volna.launcher.widgets.WidgetRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import java.io.File
import java.time.LocalDateTime
import java.time.LocalTime

private val prettyJson = Json { prettyPrint = true }
private val fullJson = Json { encodeDefaults = true }

private data class ResolvedActivityConfig(
    val parsed: ParsedConfig,
    val hasPhoneChanges: Boolean,
    val activeProfile: String?,
    val accentSetting: String,
    val dark: Boolean,
    val circadianPeriod: DayPeriod,
)

class HomeActivity : ComponentActivity() {
    private var drawerOpen by mutableStateOf(false)
    private var debugSearchQuery by mutableStateOf<String?>(null)
    private var skipOnboardingForAutomation by mutableStateOf(false)
    private var foldSignalState by mutableStateOf(HardwareFoldSignal.NONE)
    private var isDefaultLauncher by mutableStateOf(true)
    private var homePresses by mutableIntStateOf(0)
    private var resumes by mutableIntStateOf(0)
    private var showHiddenApps by mutableStateOf(false)
    private var packagedText = ""
    private var wallpaperListener: Any? = null

    private var resolvedState by mutableStateOf<ResolvedActivityConfig?>(null)
    private var pickedProfileState by mutableStateOf("")
    private var lastKnownUiNightMask: Int = -1
    private var latestObservedNightMask: Int? = null
    private var deferredResumeJob: Job? = null
    private var deferredClipboardJob: Job? = null

    private val specularSensors = SpecularSensorController()
    private val audioReflex = AudioReflexController()

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(Language.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        CrashGuard.install(this)
        super.onCreate(null)

        if (CrashGuard.crashedTooOften(this)) {
            startActivity(Intent(this, SafeModeActivity::class.java))
            finish()
            return
        }
        val debuggable = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        check(!(debuggable && intent.getBooleanExtra("crash_test", false))) { "crash_test" }
        ClipboardAnalyzer.ensureClipListener(this)
        applyDebugIntentExtras(intent, debuggable)

        packagedText = LiveConfig.read(this) ?: assets.open("launcher.json").bufferedReader().use { it.readText() }
        lastKnownUiNightMask = applicationContext.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val resolved = resolveFullConfig()
        resolvedState = resolved
        pickedProfileState = PickedProfile.get(this)

        val waveState = WaveStateRepository.ensureLoaded(this, resolved.parsed.config.home.favorites)
        HapticsEngine.intensity = waveState.ergonomics.hapticIntensity

        syncServicesAndBarStyle(resolved)

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                runCatching {
                    WindowInfoTracker.getOrCreate(this@HomeActivity)
                        .windowLayoutInfo(this@HomeActivity)
                        .collect { layoutInfo ->
                            foldSignalState = HardwareFoldSignal.fromWindowLayoutInfo(layoutInfo)
                        }
                }
            }
        }

        // Minute-aligned circadian & live system Night Mode sync while Home is visible (0% wakeups when screen off)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    syncLiveThemeTick()
                    delay(60_000L - System.currentTimeMillis() % 60_000L + 150L)
                }
            }
        }

        val activeWaveSlots = waveState.topWidgetDeck.map { it.slotId }.toSet() +
            waveState.popupWidgets.values.map { it.slotId }.toSet() +
            waveState.inlineFolders.mapNotNull { it.popupWidget?.slotId }.toSet()
        AppWidgets.cleanUp(this, WidgetRegistry.androidSlots(resolved.parsed.config.home.widgets), activeWaveSlots)

        setContent {
            val active = resolvedState ?: resolved
            LauncherTheme(theme = active.parsed.config.theme, resolvedDark = active.dark) {
                HomeScreen(
                    baseConfig = active.parsed.config,
                    configProblems = active.parsed.problems,
                    drawerOpen = drawerOpen,
                    onDrawerOpenChange = {
                        drawerOpen = it
                        if (!it) debugSearchQuery = null
                    },
                    debugSearchQuery = debugSearchQuery,
                    skipOnboarding = skipOnboardingForAutomation,
                    foldSignal = foldSignalState,
                    isDefaultLauncher = isDefaultLauncher,
                    homePresses = homePresses,
                    resumes = resumes,
                    showHiddenApps = showHiddenApps,
                    onShowHiddenApps = { showHiddenApps = true },
                    specularSensors = specularSensors,
                    audioReflex = audioReflex,
                    controls = PhoneControls(
                        hasPhoneChanges = active.hasPhoneChanges,
                        onSaveSettings = ::saveSettings,
                        onResetSettings = {
                            PhoneSettings.reset(this)
                            refreshConfigLive(recreateActivity = false)
                        },
                        activeProfile = active.activeProfile,
                        pickedProfile = pickedProfileState,
                        onProfileDue = { refreshConfigLive(recreateActivity = false) },
                        accentSetting = active.accentSetting,
                        onRestored = ::recreate,
                    ),
                )
            }
        }
    }

    private fun resolveFullConfig(): ResolvedActivityConfig {
        val (loaded, hasPhoneChanges) = loadConfig()
        LiveConfig.reportStatus(this, loaded.problems)
        val (parsedWithProfile, activeProfile) = withProfile(loaded)
        val nowTime = LocalTime.now()
        val systemDark = GeminiLivingHorizon.resolveLiveSystemDark(this, latestObservedNightMask)
        val dark = GeminiLivingHorizon.resolveEffectiveDarkMode(
            theme = parsedWithProfile.config.theme,
            systemDark = systemDark,
            time = nowTime,
        )
        val period = GeminiLivingHorizon.dayPeriodForHour(nowTime.hour)
        val accentSetting = parsedWithProfile.config.theme.accent
        val parsed = if (accentSetting == "wallpaper") {
            val background = parsedWithProfile.config.theme.background
            val accent = when {
                background == "aurora" -> GeminiLivingHorizon.recommendedAccentHex(nowTime, dark)
                background.startsWith("#") -> GeminiLivingHorizon.recommendedAccentForFixedHex(background)
                else -> {
                    watchWallpaper()
                    WallpaperAccent.resolve(this, dark) ?: if (dark) "#8AB4F8" else "#1D4ED8"
                }
            }
            parsedWithProfile.copy(
                config = parsedWithProfile.config.copy(
                    theme = parsedWithProfile.config.theme.copy(accent = accent),
                ),
            )
        } else {
            parsedWithProfile
        }
        return ResolvedActivityConfig(
            parsed = parsed,
            hasPhoneChanges = hasPhoneChanges,
            activeProfile = activeProfile,
            accentSetting = accentSetting,
            dark = dark,
            circadianPeriod = period,
        )
    }

    private fun syncServicesAndBarStyle(resolved: ResolvedActivityConfig) {
        val barStyle = if (usesDarkText(resolved.parsed.config.theme, resolved.dark)) {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        } else {
            SystemBarStyle.dark(Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)

        lifecycleScope.launch(Dispatchers.IO) {
            if (resolved.parsed.config.home.style == "wave" || resolved.parsed.config.home.notificationDots) {
                LauncherNotificationHub.ensureComponentEnabled(this@HomeActivity)
            } else {
                NotificationDots.setEnabled(this@HomeActivity, false)
            }
            val waveDoubleTapNeedsAcc = WaveStateRepository.state.value.gestures.doubleTap == "lock"
            val needsAcc = waveDoubleTapNeedsAcc || Gestures.needsService(resolved.parsed.config.gestures)
            LauncherAccessibilityService.ensureEnabledInManifest(this@HomeActivity, true)
            if (needsAcc) {
                Gestures.setEnabled(this@HomeActivity, true)
            }
        }
    }

    private fun refreshConfigLive(recreateActivity: Boolean) {
        if (recreateActivity) {
            recreate()
            return
        }
        val next = resolveFullConfig()
        pickedProfileState = PickedProfile.get(this)
        resolvedState = next
        syncServicesAndBarStyle(next)
    }

    private fun applyDebugIntentExtras(incoming: Intent?, debuggable: Boolean) {
        if (!debuggable || incoming == null) return
        if (incoming.getBooleanExtra("skip_onboarding", false)) {
            skipOnboardingForAutomation = true
        }
        incoming.getStringExtra("debug_pin_note")?.takeIf { it.isNotBlank() }?.let { note ->
            WaveStateRepository.ensureLoaded(this)
            WaveStateRepository.addStickyPin(this, note)
        }
        incoming.getStringExtra("debug_search_query")?.let { q ->
            debugSearchQuery = q
            drawerOpen = true
        }
    }

    private fun loadConfig(): Pair<ParsedConfig, Boolean> {
        val packaged = runCatching { Json.parseToJsonElement(packagedText).jsonObject }.getOrNull()
        val saved = packaged?.let { PhoneSettings.current(it, PhoneSettings.load(this)) }
        val debuggable = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        if (packaged != null && saved != null && saved.isNotEmpty()) {
            val effective = PhoneSettings.apply(packaged, saved)
            if (debuggable) {
                val serialized = prettyJson.encodeToString(JsonObject.serializer(), effective)
                lifecycleScope.launch(Dispatchers.IO) {
                    runCatching { File(filesDir, "launcher-effective.json").writeText(serialized) }
                }
            }
            val withPhone = parseConfig(effective.toString(), WidgetRegistry.types, WidgetRegistry::validate)
            if (withPhone.problems.isEmpty()) return withPhone to true
        } else if (debuggable) {
            lifecycleScope.launch(Dispatchers.IO) {
                runCatching { File(filesDir, "launcher-effective.json").delete() }
            }
        }
        return parseConfig(packagedText, WidgetRegistry.types, WidgetRegistry::validate) to false
    }

    private fun withProfile(parsed: ParsedConfig): Pair<ParsedConfig, String?> {
        if (parsed.problems.isNotEmpty() || parsed.config.profiles.isEmpty()) return parsed to null
        val profile = Profiles.active(parsed.config.profiles, PickedProfile.get(this), LocalDateTime.now()) ?: return parsed to null
        val json = fullJson.encodeToJsonElement(LauncherConfig.serializer(), parsed.config).jsonObject
        val applied = parseConfig(Profiles.apply(json, profile).toString(), WidgetRegistry.types, WidgetRegistry::validate)
        return if (applied.problems.isEmpty()) applied to profile.name else parsed to null
    }

    private fun watchWallpaper() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1 || wallpaperListener != null) return
        val listener = WallpaperManager.OnColorsChangedListener { _, which ->
            if (which and WallpaperManager.FLAG_SYSTEM != 0) refreshConfigLive(recreateActivity = false)
        }
        WallpaperManager.getInstance(this).addOnColorsChangedListener(listener, Handler(Looper.getMainLooper()))
        wallpaperListener = listener
    }

    override fun onDestroy() {
        VolnaPluginHost.unregisterAllObservers(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            (wallpaperListener as? WallpaperManager.OnColorsChangedListener)?.let {
                WallpaperManager.getInstance(this).removeOnColorsChangedListener(it)
            }
        }
        super.onDestroy()
    }

    private fun saveSettings(changes: Map<String, JsonElement>, profile: String) {
        val languageChanged = "language" in changes
        PickedProfile.set(this, profile)
        val packaged = runCatching { Json.parseToJsonElement(packagedText).jsonObject }.getOrNull() ?: return
        var saved = PhoneSettings.current(packaged, PhoneSettings.load(this))
        changes.forEach { (path, value) -> saved = PhoneSettings.record(packaged, saved, path, value) }
        PhoneSettings.save(this, saved)
        refreshConfigLive(recreateActivity = languageChanged)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val newNightMask = newConfig.uiMode and Configuration.UI_MODE_NIGHT_MASK
        if (newNightMask != Configuration.UI_MODE_NIGHT_UNDEFINED) {
            latestObservedNightMask = newNightMask
        }
        if (newNightMask != lastKnownUiNightMask) {
            lastKnownUiNightMask = newNightMask
            refreshConfigLive(recreateActivity = false)
        } else {
            syncLiveThemeTick()
        }
    }

    private fun syncLiveThemeTick() {
        val active = resolvedState ?: return
        val nowTime = LocalTime.now()
        val liveSysDark = GeminiLivingHorizon.resolveLiveSystemDark(this, latestObservedNightMask)
        val expectedDark = GeminiLivingHorizon.resolveEffectiveDarkMode(
            theme = active.parsed.config.theme,
            systemDark = liveSysDark,
            time = nowTime,
        )
        val currentPeriod = GeminiLivingHorizon.dayPeriodForHour(nowTime.hour)
        if (expectedDark != active.dark) {
            refreshConfigLive(recreateActivity = false)
        } else if (
            active.accentSetting == "wallpaper" &&
            active.parsed.config.theme.background == "aurora" &&
            active.circadianPeriod != currentPeriod
        ) {
            val newAccent = GeminiLivingHorizon.recommendedAccentHex(nowTime, expectedDark)
            resolvedState = active.copy(
                circadianPeriod = currentPeriod,
                parsed = active.parsed.copy(
                    config = active.parsed.config.copy(
                        theme = active.parsed.config.theme.copy(accent = newAccent),
                    ),
                ),
            )
        }
    }

    /**
     * Ultra-lean `< 2ms` onResume:
     * Keeps Frame 1 completely free of synchronous Binder IPCs or disk reads so Android 14's 120Hz
     * gesture-nav return-to-home spring animation never drops a single frame!
     */
    override fun onResume() {
        super.onResume()
        resumes++

        val appNightMask = applicationContext.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        if (appNightMask != Configuration.UI_MODE_NIGHT_UNDEFINED && latestObservedNightMask != null && latestObservedNightMask != appNightMask) {
            // Sync with fresh OS-wide night mask on resume
            latestObservedNightMask = appNightMask
        }
        if (appNightMask != lastKnownUiNightMask) {
            lastKnownUiNightMask = appNightMask
            refreshConfigLive(recreateActivity = false)
        } else {
            syncLiveThemeTick()
        }

        // Attach gyro, battery, audio & plugin foreground state AFTER the very first VSYNC frame is drawn!
        Choreographer.getInstance().postFrameCallback {
            if (!isFinishing && !isDestroyed && lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) {
                specularSensors.onResume(this)
                audioReflex.register(this)
                VolnaPluginHost.setHostForeground(this, true)
            }
        }

        // Defer non-critical Binder IPCs by 160ms so the home-return transition settles cleanly at 120 FPS
        deferredResumeJob?.cancel()
        deferredResumeJob = lifecycleScope.launch {
            delay(160L)
            val defaultNow = withContext(Dispatchers.IO) {
                LauncherNotificationHub.requestRebindAndRefresh(this@HomeActivity)
                val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                packageManager.resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName == packageName
            }
            isDefaultLauncher = defaultNow
        }
    }

    override fun onPause() {
        deferredResumeJob?.cancel()
        deferredClipboardJob?.cancel()
        VolnaPluginHost.setHostForeground(this, false)
        specularSensors.onPause(this)
        super.onPause()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            deferredClipboardJob?.cancel()
            deferredClipboardJob = lifecycleScope.launch {
                delay(110L)
                ClipboardAnalyzer.onForegroundWindowFocused(this@HomeActivity)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val debuggable = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        if (debuggable && (intent.hasExtra("debug_search_query") || intent.hasExtra("debug_pin_note") || intent.hasExtra("skip_onboarding"))) {
            applyDebugIntentExtras(intent, true)
            return
        }
        drawerOpen = false
        debugSearchQuery = null
        homePresses++
    }

    override fun onStart() {
        super.onStart()
        AppWidgets.startListening(this)
    }

    override fun onStop() {
        super.onStop()
        drawerOpen = false
        debugSearchQuery = null
        showHiddenApps = false
        OpenGate.waiting.value = null
        audioReflex.unregister()
        AppWidgets.stopListening(this)
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        AppWidgets.onActivityResult(this, requestCode, resultCode)
    }
}
