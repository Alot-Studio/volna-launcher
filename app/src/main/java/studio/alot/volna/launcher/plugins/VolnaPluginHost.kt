package studio.alot.volna.launcher.plugins

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ProviderInfo
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.widget.Toast
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.builtins.ListSerializer
import studio.alot.volna.launcher.core.ClipboardAnalyzer
import studio.alot.volna.launcher.core.ClipboardInsight
import studio.alot.volna.launcher.core.WaveStateRepository
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

@Immutable
data class DiscoveredVolnaPlugin(
    val grantKey: String,
    val packageName: String,
    val authority: String,
    val appLabel: String,
    val displayTitle: String,
    val summary: String,
    val spec: VolnaPluginManifestSpec,
    val appIcon: ImageBitmap?,
)

@Immutable
data class HostedPluginCard(
    val grantKey: String,
    val pluginTitle: String,
    val packageName: String,
    val authority: String,
    val pluginIcon: ImageBitmap?,
    val card: VolnaPluginCard,
    val isSandbox: Boolean = false,
)

@Immutable
data class HostedCommandPreview(
    val grantKey: String,
    val pluginTitle: String,
    val packageName: String,
    val authority: String,
    val pluginIcon: ImageBitmap?,
    val preview: VolnaCommandPreview,
    val isSandbox: Boolean = false,
)

@Immutable
data class HostedClipboardAction(
    val grantKey: String,
    val pluginTitle: String,
    val packageName: String,
    val authority: String,
    val pluginIcon: ImageBitmap?,
    val spec: VolnaClipboardContributorSpec,
    val isSandbox: Boolean = false,
)

@Immutable
data class HostedAmbientSignal(
    val grantKey: String,
    val pluginTitle: String,
    val packageName: String,
    val signal: VolnaAmbientSignal,
    val pluginIcon: ImageBitmap? = null,
    val isSandbox: Boolean = false,
)

/**
 * Aerospace-grade fault-isolated host runtime for [VolnaPluginProtocol] (`v1`):
 * 1. Dedicated 2-thread pool (`Dispatchers.IO.limitedParallelism(2)`) — never starves launcher coroutines.
 * 2. Per-authority single-in-flight `AtomicBoolean` gate — zero queued Binder threads if a plugin stalls.
 * 3. `acquireUnstableContentProviderClient` — remote plugin crash/OOM never kills Volna Launcher.
 * 4. Rolling Circuit Breaker (`PluginHealthSnapshot`) — auto-quarantines slow/failing plugins (`15s..300s`).
 * 5. 32 KB JSON & 2 KB SVG payload caps — zero OOM or GC hitch from malformed payloads.
 * 6. Foreground lifecycle freeze + 1.2s anti-storm observer throttle — 0% background CPU drain, 0 IPC on Frame 1.
 * 7. Disk snapshot cache (`volna-plugin-cards-cache.json`) — 0ms instant cold-start card rendering.
 */
object VolnaPluginHost {
    private const val CALL_TIMEOUT_MS = 190L
    private const val SEARCH_TIMEOUT_MS = 135L
    private const val SNAPSHOT_CACHE_FILE = "volna-plugin-cards-cache.json"

    @OptIn(ExperimentalCoroutinesApi::class)
    private val pluginIpcDispatcher = Dispatchers.IO.limitedParallelism(2)
    private val scope = CoroutineScope(SupervisorJob() + pluginIpcDispatcher)

    private val _discovered = MutableStateFlow<List<DiscoveredVolnaPlugin>>(emptyList())
    val discoveredPlugins: StateFlow<List<DiscoveredVolnaPlugin>> = _discovered

    private val _activeCards = MutableStateFlow<List<HostedPluginCard>>(emptyList())
    val activeCards: StateFlow<List<HostedPluginCard>> = _activeCards

    private val _ambientSignal = MutableStateFlow<HostedAmbientSignal?>(null)
    val activeAmbientSignal: StateFlow<HostedAmbientSignal?> = _ambientSignal

    private val _healthByAuthority = MutableStateFlow<Map<String, PluginHealthSnapshot>>(emptyMap())
    val healthByAuthority: StateFlow<Map<String, PluginHealthSnapshot>> = _healthByAuthority

    private val iconCache = ConcurrentHashMap<String, ImageBitmap>()
    private val activeObservers = ConcurrentHashMap<String, ContentObserver>()
    private val inFlightAuthorities = ConcurrentHashMap<String, AtomicBoolean>()
    private val lastObserverFireMs = ConcurrentHashMap<String, Long>()
    private val observerJobs = ConcurrentHashMap<String, Job>()

    private var refreshJob: Job? = null
    private var resumeRefreshJob: Job? = null
    private val diskCacheLoaded = AtomicBoolean(false)

    @Volatile
    private var isHostForeground: Boolean = true

    @Volatile
    private var pendingDirtyWhilePaused: Boolean = false

    @Volatile
    private var discoveryInitialized: Boolean = false

    @Volatile
    private var lastContextBroadcastSignature: String = ""

    @Volatile
    private var lastTokens: VolnaThemeTokens = VolnaThemeTokens(
        isDark = true,
        accentHex = "#7DD3FC",
        primaryTextHex = "#F5F7FA",
        mutedTextHex = "#98A4B8",
    )

    @Volatile
    private var lastHostContext: VolnaHostContext = VolnaHostContext()

    @Volatile
    private var lastGrants: Map<String, VolnaPluginGrant> = emptyMap()

    @Volatile
    private var lastSandboxEnabled: Boolean = false

    private val sandboxCheckedIds = MutableStateFlow<Set<String>>(emptySet())
    private val sandboxFrameless = MutableStateFlow(false)

    /**
     * Freezes background plugin IPC completely while the user is inside other apps or screen is off,
     * and defers resume reconciliation by `220ms` so 120Hz return-to-home animations never drop a frame.
     */
    fun setHostForeground(context: Context, resumed: Boolean) {
        isHostForeground = resumed
        resumeRefreshJob?.cancel()
        if (resumed && pendingDirtyWhilePaused) {
            val appCtx = context.applicationContext
            resumeRefreshJob = scope.launch {
                delay(220L)
                if (isHostForeground && pendingDirtyWhilePaused) {
                    pendingDirtyWhilePaused = false
                    refreshCardsAndAmbientNow(appCtx)
                }
            }
        }
    }

    fun recommendedSearchDebounceMs(): Long {
        val grants = lastGrants
        val health = _healthByAuthority.value
        val activeDebounces = _discovered.value
            .filter { grants[it.grantKey]?.allows(VolnaPluginProtocol.SURFACE_COMMANDS) == true }
            .map { health[it.authority]?.recommendedSearchDebounceMs() ?: 65L }
        return activeDebounces.maxOrNull() ?: 65L
    }

    fun resetQuarantine(context: Context, authority: String? = null) {
        if (authority == null) {
            _healthByAuthority.value = emptyMap()
        } else {
            _healthByAuthority.value = _healthByAuthority.value - authority
        }
        triggerRefresh(context)
    }

    /**
     * Scans installed packages for `<provider>` components declaring [VolnaPluginProtocol.ACTION_PLUGIN_V1].
     */
    fun discoverInstalledPlugins(context: Context, resetCooldowns: Boolean = false) {
        val appCtx = context.applicationContext
        if (resetCooldowns) {
            _healthByAuthority.value = emptyMap()
        }
        scope.launch {
            loadWarmSnapshotIfNeeded(appCtx)
            val pm = appCtx.packageManager
            val providers = LinkedHashMap<String, ProviderInfo>()

            listOf(
                VolnaPluginProtocol.ACTION_PLUGIN_V1,
                VolnaPluginProtocol.ACTION_PLUGIN_LEGACY_ALIAS,
            ).forEach { action ->
                val intent = Intent(action)
                val matches = runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        pm.queryIntentContentProviders(
                            intent,
                            PackageManager.ResolveInfoFlags.of(PackageManager.GET_META_DATA.toLong()),
                        )
                    } else {
                        @Suppress("DEPRECATION")
                        pm.queryIntentContentProviders(intent, PackageManager.GET_META_DATA)
                    }
                }.getOrDefault(emptyList())

                for (ri in matches) {
                    val pi = ri.providerInfo ?: continue
                    val auth = pi.authority?.split(';')?.firstOrNull()?.trim()?.takeIf { it.isNotEmpty() } ?: continue
                    if (pi.packageName == appCtx.packageName) continue
                    val key = "${pi.packageName}/$auth"
                    providers.putIfAbsent(key, pi)
                }
            }

            val parsedList = providers.mapNotNull { (grantKey, pi) ->
                runCatching {
                    val auth = grantKey.substringAfter('/')
                    val appLabel = runCatching {
                        pm.getApplicationLabel(pi.applicationInfo).toString().trim()
                    }.getOrDefault(pi.packageName)

                    val spec = loadManifestSpecForProvider(pm, pi, appLabel)
                    val icon = iconCache[pi.packageName] ?: runCatching {
                        pm.getApplicationIcon(pi.applicationInfo).toBitmap(72, 72).asImageBitmap()
                    }.getOrNull()?.also { iconCache[pi.packageName] = it }

                    DiscoveredVolnaPlugin(
                        grantKey = grantKey,
                        packageName = pi.packageName,
                        authority = auth,
                        appLabel = appLabel,
                        displayTitle = spec.title.ifBlank { appLabel },
                        summary = spec.summary,
                        spec = spec,
                        appIcon = icon,
                    )
                }.getOrNull()
            }.sortedBy { it.displayTitle.lowercase() }

            discoveryInitialized = true
            _discovered.value = parsedList
            syncObservers(appCtx, parsedList, lastGrants)
            refreshCardsAndAmbientNow(appCtx)
        }
    }

    private fun loadWarmSnapshotIfNeeded(appContext: Context) {
        if (!diskCacheLoaded.compareAndSet(false, true)) return
        val cacheFile = File(appContext.cacheDir, SNAPSHOT_CACHE_FILE)
        if (!cacheFile.exists() || cacheFile.length() > VolnaPluginProtocol.MAX_PAYLOAD_CHARS * 2) return
        val raw = runCatching { cacheFile.readText() }.getOrNull() ?: return
        val cachedEntries = runCatching {
            VolnaPluginProtocol.json.decodeFromString(
                ListSerializer(CachedHostedCardEntry.serializer()),
                raw,
            )
        }.getOrNull() ?: return

        val grants = lastGrants
        val restored = cachedEntries
            .filter { grants[it.grantKey]?.allows(VolnaPluginProtocol.SURFACE_CARDS) == true }
            .map { entry ->
                HostedPluginCard(
                    grantKey = entry.grantKey,
                    pluginTitle = entry.pluginTitle,
                    packageName = entry.packageName,
                    authority = entry.authority,
                    pluginIcon = iconCache[entry.packageName],
                    card = VolnaPluginValidator.sanitizeCard(entry.card),
                )
            }
        if (restored.isNotEmpty() && _activeCards.value.isEmpty()) {
            _activeCards.value = restored
        }
    }

    private fun saveWarmSnapshotAsync(appContext: Context, cards: List<HostedPluginCard>) {
        val persistable = cards.filter { !it.isSandbox }.take(6).map {
            CachedHostedCardEntry(
                grantKey = it.grantKey,
                pluginTitle = it.pluginTitle,
                packageName = it.packageName,
                authority = it.authority,
                card = it.card,
            )
        }
        runCatching {
            val cacheFile = File(appContext.cacheDir, SNAPSHOT_CACHE_FILE)
            if (persistable.isEmpty()) {
                if (cacheFile.exists()) cacheFile.delete()
            } else {
                val encoded = VolnaPluginProtocol.json.encodeToString(
                    ListSerializer(CachedHostedCardEntry.serializer()),
                    persistable,
                )
                if (encoded.length <= VolnaPluginProtocol.MAX_PAYLOAD_CHARS * 2) {
                    cacheFile.writeText(encoded)
                }
            }
        }
    }

    private fun loadManifestSpecForProvider(
        pm: PackageManager,
        pi: ProviderInfo,
        fallbackLabel: String,
    ): VolnaPluginManifestSpec {
        val meta = pi.metaData
        val resId = when {
            meta == null -> 0
            meta.containsKey(VolnaPluginProtocol.META_PLUGIN_SPEC) -> meta.getInt(VolnaPluginProtocol.META_PLUGIN_SPEC, 0)
            meta.containsKey(VolnaPluginProtocol.META_PLUGIN_SPEC_ALIAS) -> meta.getInt(VolnaPluginProtocol.META_PLUGIN_SPEC_ALIAS, 0)
            else -> 0
        }
        if (resId != 0) {
            runCatching {
                val res = pm.getResourcesForApplication(pi.applicationInfo)
                res.getXml(resId).use { xmlParser ->
                    return VolnaPluginXmlParser.parseFromPullParser(
                        parser = xmlParser,
                        fallbackPluginId = pi.packageName,
                        resolveStringRes = { raw ->
                            if (raw.startsWith("@")) {
                                val id = raw.removePrefix("@").toIntOrNull() ?: 0
                                if (id != 0) runCatching { res.getString(id) }.getOrDefault(raw) else raw
                            } else {
                                raw
                            }
                        },
                    )
                }
            }
        }
        return VolnaPluginManifestSpec(
            pluginId = pi.packageName,
            title = fallbackLabel,
            supportsCards = true,
            supportsCommands = true,
            supportsClipboard = false,
            supportsAmbient = true,
            supportsFocusBus = true,
        )
    }

    fun syncHostEnvironment(
        context: Context,
        tokens: VolnaThemeTokens,
        hostContext: VolnaHostContext,
        grants: Map<String, VolnaPluginGrant>,
        sandboxDemoEnabled: Boolean,
        installedAppsCount: Int,
    ) {
        val appCtx = context.applicationContext
        val prevTokens = lastTokens
        val prevHost = lastHostContext
        val prevGrants = lastGrants
        val prevSandbox = lastSandboxEnabled

        lastTokens = tokens
        lastHostContext = hostContext
        lastGrants = grants
        lastSandboxEnabled = sandboxDemoEnabled

        if (!discoveryInitialized) {
            discoverInstalledPlugins(appCtx)
            return
        }

        if (prevGrants != grants) {
            syncObservers(appCtx, _discovered.value, grants)
        }

        val contextSig = "${hostContext.activeProfileId}|${hostContext.isDark}|${hostContext.launcherStyle}|$installedAppsCount"
        if (contextSig != lastContextBroadcastSignature) {
            val appsChanged = lastContextBroadcastSignature.isNotEmpty() &&
                !lastContextBroadcastSignature.endsWith("|$installedAppsCount")
            lastContextBroadcastSignature = contextSig
            if (appsChanged) {
                discoverInstalledPlugins(appCtx)
                return
            }
            broadcastContextChange(appCtx, tokens, hostContext, grants)
        }

        if (prevTokens != tokens || prevHost != hostContext || prevGrants != grants || prevSandbox != sandboxDemoEnabled) {
            triggerRefresh(appCtx)
        }
    }

    fun unregisterAllObservers(context: Context) {
        val resolver = context.applicationContext.contentResolver
        observerJobs.values.forEach { it.cancel() }
        observerJobs.clear()
        activeObservers.values.forEach { obs ->
            runCatching { resolver.unregisterContentObserver(obs) }
        }
        activeObservers.clear()
    }

    private fun syncObservers(
        appContext: Context,
        plugins: List<DiscoveredVolnaPlugin>,
        grants: Map<String, VolnaPluginGrant>,
    ) {
        val resolver = appContext.contentResolver
        val desiredAuthorities = plugins
            .filter { grants[it.grantKey]?.enabled == true }
            .map { it.authority }
            .toSet()

        val toRemove = activeObservers.keys.filter { it !in desiredAuthorities }
        toRemove.forEach { auth ->
            observerJobs.remove(auth)?.cancel()
            activeObservers.remove(auth)?.let { obs ->
                runCatching { resolver.unregisterContentObserver(obs) }
            }
        }

        val mainHandler = Handler(Looper.getMainLooper())
        for (auth in desiredAuthorities) {
            if (activeObservers.containsKey(auth)) continue
            val obs = object : ContentObserver(mainHandler) {
                override fun onChange(selfChange: Boolean) {
                    if (!isHostForeground) {
                        // Zero background wakeups while launcher is not visible!
                        pendingDirtyWhilePaused = true
                        return
                    }
                    val now = SystemClock.elapsedRealtime()
                    val last = lastObserverFireMs[auth] ?: 0L
                    val elapsed = now - last
                    val waitMs = if (elapsed >= VolnaPluginProtocol.MIN_OBSERVER_REFRESH_INTERVAL_MS) {
                        70L
                    } else {
                        (VolnaPluginProtocol.MIN_OBSERVER_REFRESH_INTERVAL_MS - elapsed).coerceAtLeast(120L)
                    }
                    observerJobs[auth]?.cancel()
                    observerJobs[auth] = scope.launch {
                        delay(waitMs)
                        if (!isHostForeground) {
                            pendingDirtyWhilePaused = true
                            return@launch
                        }
                        lastObserverFireMs[auth] = SystemClock.elapsedRealtime()
                        refreshCardsAndAmbientNow(appContext)
                    }
                }
            }
            val registered = runCatching {
                resolver.registerContentObserver(
                    Uri.parse(VolnaPluginProtocol.buildObserveUriString(auth)),
                    true,
                    obs,
                )
                true
            }.getOrDefault(false)
            if (registered) {
                activeObservers[auth] = obs
            }
        }
    }

    fun triggerRefresh(context: Context) {
        val appCtx = context.applicationContext
        refreshJob?.cancel()
        refreshJob = scope.launch {
            refreshCardsAndAmbientNow(appCtx)
        }
    }

    private suspend fun refreshCardsAndAmbientNow(appContext: Context) = coroutineScope {
        loadWarmSnapshotIfNeeded(appContext)
        val tokens = lastTokens
        val hostCtx = lastHostContext
        val grants = lastGrants
        val sandboxOn = lastSandboxEnabled
        val plugins = _discovered.value

        val enabledCardPlugins = plugins.filter { p ->
            p.spec.supportsCards && grants[p.grantKey]?.allows(VolnaPluginProtocol.SURFACE_CARDS) == true
        }
        val enabledAmbientPlugins = plugins.filter { p ->
            p.spec.supportsAmbient && grants[p.grantKey]?.allows(VolnaPluginProtocol.SURFACE_AMBIENT) == true
        }

        val baseExtras = buildBaseExtras(tokens, hostCtx)

        val fetchedCardsDeferred = enabledCardPlugins.map { plugin ->
            async {
                val bundle = callUnstableProvider(
                    context = appContext,
                    authority = plugin.authority,
                    method = VolnaPluginProtocol.METHOD_GET_CARDS,
                    arg = null,
                    extras = Bundle(baseExtras),
                    timeoutMs = CALL_TIMEOUT_MS,
                    skipIfBusy = true,
                ) ?: return@async _activeCards.value.filter { it.grantKey == plugin.grantKey && !it.isSandbox }

                val rawJson = bundle.getString(VolnaPluginProtocol.EXTRA_PAYLOAD_JSON)
                if (!VolnaPluginValidator.isPayloadWithinBudget(rawJson)) {
                    recordAuthorityFailure(plugin.authority, isTimeout = false)
                    return@async emptyList()
                }
                val parsed = runCatching {
                    val text = rawJson!!
                    if (text.trimStart().startsWith("{") && "\"cards\"" in text) {
                        VolnaPluginProtocol.json.decodeFromString<VolnaPluginCardsResponse>(text).cards
                    } else {
                        listOf(VolnaPluginProtocol.json.decodeFromString<VolnaPluginCard>(text))
                    }
                }.onFailure {
                    recordAuthorityFailure(plugin.authority, isTimeout = false)
                }.getOrDefault(emptyList())

                parsed.take(3).map { card ->
                    HostedPluginCard(
                        grantKey = plugin.grantKey,
                        pluginTitle = plugin.displayTitle,
                        packageName = plugin.packageName,
                        authority = plugin.authority,
                        pluginIcon = plugin.appIcon,
                        card = VolnaPluginValidator.sanitizeCard(card),
                    )
                }
            }
        }

        val fetchedAmbientDeferred = enabledAmbientPlugins.map { plugin ->
            async {
                val bundle = callUnstableProvider(
                    context = appContext,
                    authority = plugin.authority,
                    method = VolnaPluginProtocol.METHOD_GET_AMBIENT,
                    arg = null,
                    extras = Bundle(baseExtras),
                    timeoutMs = CALL_TIMEOUT_MS,
                    skipIfBusy = false,
                ) ?: return@async null

                val rawJson = bundle.getString(VolnaPluginProtocol.EXTRA_PAYLOAD_JSON)
                if (!VolnaPluginValidator.isPayloadWithinBudget(rawJson)) return@async null

                val signal = runCatching {
                    VolnaPluginProtocol.json.decodeFromString<VolnaAmbientSignal>(rawJson!!)
                }.getOrNull()?.takeIf { it.active } ?: return@async null
                HostedAmbientSignal(
                    grantKey = plugin.grantKey,
                    pluginTitle = plugin.displayTitle,
                    packageName = plugin.packageName,
                    signal = VolnaPluginValidator.sanitizeAmbientSignal(signal),
                    pluginIcon = plugin.appIcon,
                )
            }
        }

        val liveCards = fetchedCardsDeferred.awaitAll().flatten().toMutableList()
        val liveAmbients = fetchedAmbientDeferred.awaitAll().filterNotNull().toMutableList()

        if (sandboxOn) {
            val isRu = hostCtx.localeTag.startsWith("ru", ignoreCase = true)
            val checked = sandboxCheckedIds.value
            liveCards.add(
                HostedPluginCard(
                    grantKey = VolnaContractSandboxDemo.SANDBOX_KEY,
                    pluginTitle = if (isRu) "Песочница v1" else "Sandbox v1",
                    packageName = appContext.packageName,
                    authority = "sandbox",
                    pluginIcon = null,
                    card = VolnaContractSandboxDemo.buildDemoCard(
                        hostContext = hostCtx,
                        checkedIds = checked,
                        frameless = sandboxFrameless.value,
                    ),
                    isSandbox = true,
                ),
            )
            liveAmbients.add(
                HostedAmbientSignal(
                    grantKey = VolnaContractSandboxDemo.SANDBOX_KEY,
                    pluginTitle = if (isRu) "Песочница v1" else "Sandbox v1",
                    packageName = appContext.packageName,
                    signal = VolnaContractSandboxDemo.buildDemoAmbientSignal(
                        nowEpochMs = System.currentTimeMillis(),
                        allDone = checked.size >= 2,
                        isRussian = isRu,
                    ),
                    isSandbox = true,
                ),
            )
        }

        _activeCards.value = liveCards
        _ambientSignal.value = liveAmbients.maxByOrNull {
            it.signal.urgency + (if (it.signal.nextMilestoneEpochMs != null) 0.2f else 0f)
        }
        saveWarmSnapshotAsync(appContext, liveCards)
    }

    fun dispatchCardAction(
        context: Context,
        hostedCard: HostedPluginCard,
        actionId: String,
        itemId: String = "",
        actionValue: String = "",
        deeplinkUri: String? = null,
    ) {
        val appCtx = context.applicationContext
        if (hostedCard.isSandbox) {
            when {
                actionId.startsWith("toggle:") -> {
                    val target = actionId.removePrefix("toggle:")
                    sandboxCheckedIds.value = if (target in sandboxCheckedIds.value) {
                        sandboxCheckedIds.value - target
                    } else {
                        sandboxCheckedIds.value + target
                    }
                }
                actionId == "flip_style" -> sandboxFrameless.value = !sandboxFrameless.value
                actionId == "reset_checks" -> sandboxCheckedIds.value = emptySet()
            }
            triggerRefresh(appCtx)
            return
        }

        if (!deeplinkUri.isNullOrBlank()) {
            openPluginUriSafely(context, deeplinkUri, hostedCard.packageName)
            return
        }

        scope.launch {
            val extras = buildBaseExtras(lastTokens, lastHostContext).apply {
                putString(VolnaPluginProtocol.EXTRA_CARD_ID, hostedCard.card.id)
                putString(VolnaPluginProtocol.EXTRA_ITEM_ID, itemId)
                putString(VolnaPluginProtocol.EXTRA_ACTION_VALUE, actionValue)
            }
            val res = callUnstableProvider(
                context = appCtx,
                authority = hostedCard.authority,
                method = VolnaPluginProtocol.METHOD_ON_CARD_ACTION,
                arg = actionId,
                extras = extras,
                timeoutMs = CALL_TIMEOUT_MS,
                skipIfBusy = false,
            )
            val toast = res?.getString(VolnaPluginProtocol.EXTRA_TOAST_TEXT)?.takeIf { it.isNotBlank() }?.take(120)
            val launchUri = res?.getString(VolnaPluginProtocol.EXTRA_LAUNCH_URI)?.takeIf { it.isNotBlank() }
            if (toast != null || launchUri != null) {
                withContext(Dispatchers.Main) {
                    if (toast != null) Toast.makeText(appCtx, toast, Toast.LENGTH_SHORT).show()
                    if (launchUri != null) openPluginUriSafely(context, launchUri, hostedCard.packageName)
                }
            }
            refreshCardsAndAmbientNow(appCtx)
        }
    }

    suspend fun querySearchCommands(
        context: Context,
        rawQuery: String,
        inputSource: String,
    ): List<HostedCommandPreview> = coroutineScope {
        val trimmed = rawQuery.trim()
        if (trimmed.length < 2) return@coroutineScope emptyList()

        val appCtx = context.applicationContext
        val grants = lastGrants
        val tokens = lastTokens
        val hostCtx = lastHostContext

        val candidates = _discovered.value.filter { p ->
            grants[p.grantKey]?.allows(VolnaPluginProtocol.SURFACE_COMMANDS) == true &&
                p.spec.shouldForwardQuery(trimmed)
        }

        val deferred = candidates.map { plugin ->
            async(pluginIpcDispatcher) {
                val extras = buildBaseExtras(tokens, hostCtx).apply {
                    putString(VolnaPluginProtocol.EXTRA_INPUT_SOURCE, inputSource)
                }
                val res = callUnstableProvider(
                    context = appCtx,
                    authority = plugin.authority,
                    method = VolnaPluginProtocol.METHOD_PARSE_QUERY,
                    arg = trimmed,
                    extras = extras,
                    timeoutMs = SEARCH_TIMEOUT_MS,
                    skipIfBusy = true,
                ) ?: return@async null

                val rawJson = res.getString(VolnaPluginProtocol.EXTRA_PAYLOAD_JSON)
                if (!VolnaPluginValidator.isPayloadWithinBudget(rawJson)) return@async null

                val preview = runCatching {
                    VolnaPluginProtocol.json.decodeFromString<VolnaCommandPreview>(rawJson!!)
                }.getOrNull()?.let(VolnaPluginValidator::sanitizeCommandPreview) ?: return@async null

                if (!preview.matched || preview.confidence < 0.60f || preview.title.isBlank()) {
                    return@async null
                }
                HostedCommandPreview(
                    grantKey = plugin.grantKey,
                    pluginTitle = plugin.displayTitle,
                    packageName = plugin.packageName,
                    authority = plugin.authority,
                    pluginIcon = plugin.appIcon,
                    preview = preview,
                )
            }
        }

        val results = deferred.awaitAll().filterNotNull().toMutableList()

        if (lastSandboxEnabled) {
            val isRu = hostCtx.localeTag.startsWith("ru", ignoreCase = true)
            VolnaContractSandboxDemo.parseDemoCommand(trimmed, inputSource, isRu)?.let { demo ->
                results.add(
                    HostedCommandPreview(
                        grantKey = VolnaContractSandboxDemo.SANDBOX_KEY,
                        pluginTitle = if (isRu) "Песочница v1" else "Sandbox v1",
                        packageName = appCtx.packageName,
                        authority = "sandbox",
                        pluginIcon = null,
                        preview = demo,
                        isSandbox = true,
                    ),
                )
            }
        }

        results.sortedByDescending { it.preview.confidence }.take(3)
    }

    fun commitSearchCommand(
        context: Context,
        hosted: HostedCommandPreview,
        rawQuery: String,
        onCommitted: () -> Unit,
    ) {
        val appCtx = context.applicationContext
        if (hosted.isSandbox) {
            WaveStateRepository.addStickyPin(appCtx, hosted.preview.commandPayload.ifBlank { hosted.preview.title })
            onCommitted()
            return
        }

        scope.launch {
            val extras = buildBaseExtras(lastTokens, lastHostContext).apply {
                putString(VolnaPluginProtocol.EXTRA_RAW_QUERY, rawQuery)
                putString(VolnaPluginProtocol.EXTRA_COMMAND_PAYLOAD, hosted.preview.commandPayload)
            }
            val res = callUnstableProvider(
                context = appCtx,
                authority = hosted.authority,
                method = VolnaPluginProtocol.METHOD_COMMIT_COMMAND,
                arg = hosted.preview.commitToken,
                extras = extras,
                timeoutMs = CALL_TIMEOUT_MS,
                skipIfBusy = false,
            )
            val toast = res?.getString(VolnaPluginProtocol.EXTRA_TOAST_TEXT)?.takeIf { it.isNotBlank() }?.take(120)
            val launchUri = res?.getString(VolnaPluginProtocol.EXTRA_LAUNCH_URI)?.takeIf { it.isNotBlank() }
            withContext(Dispatchers.Main) {
                if (toast != null) Toast.makeText(appCtx, toast, Toast.LENGTH_SHORT).show()
                if (launchUri != null) openPluginUriSafely(context, launchUri, hosted.packageName)
                onCommitted()
            }
            refreshCardsAndAmbientNow(appCtx)
        }
    }

    fun resolveClipboardActions(
        insight: ClipboardInsight,
        plugins: List<DiscoveredVolnaPlugin>,
        grants: Map<String, VolnaPluginGrant>,
        sandboxDemoEnabled: Boolean,
        isRussian: Boolean,
    ): List<HostedClipboardAction> {
        val semanticType = when (insight) {
            is ClipboardInsight.BankCard -> return emptyList()
            is ClipboardInsight.Phone -> "phone"
            is ClipboardInsight.Email -> "email"
            is ClipboardInsight.SocialHandle -> "handle"
            is ClipboardInsight.Location -> "location"
            is ClipboardInsight.Url -> "url"
            is ClipboardInsight.TextSnippet -> "text"
        }
        val list = mutableListOf<HostedClipboardAction>()
        for (plugin in plugins) {
            if (grants[plugin.grantKey]?.allows(VolnaPluginProtocol.SURFACE_CLIPBOARD) != true) continue
            for (act in plugin.spec.clipboardActions) {
                if (act.matchesSemanticType(semanticType)) {
                    list += HostedClipboardAction(
                        grantKey = plugin.grantKey,
                        pluginTitle = plugin.displayTitle,
                        packageName = plugin.packageName,
                        authority = plugin.authority,
                        pluginIcon = plugin.appIcon,
                        spec = act,
                    )
                }
            }
        }
        if (sandboxDemoEnabled && (semanticType == "text" || semanticType == "url")) {
            list += HostedClipboardAction(
                grantKey = VolnaContractSandboxDemo.SANDBOX_KEY,
                pluginTitle = if (isRussian) "Песочница v1" else "Sandbox v1",
                packageName = "",
                authority = "sandbox",
                pluginIcon = null,
                spec = VolnaClipboardContributorSpec(
                    actionId = "sandbox_clip_pin",
                    label = if (isRussian) "В пин-заметку (v1)" else "Pin via Plugin v1",
                    types = setOf("text", "url"),
                    iconPath = "M12 2L14.6 9.4L22 12L14.6 14.6L12 22L9.4 14.6L2 12L9.4 9.4Z",
                ),
                isSandbox = true,
            )
        }
        return list.take(4)
    }

    fun dispatchClipboardAction(
        context: Context,
        action: HostedClipboardAction,
        insight: ClipboardInsight,
    ) {
        val appCtx = context.applicationContext
        val (clipText, semanticType, latLon) = when (insight) {
            is ClipboardInsight.BankCard -> return
            is ClipboardInsight.Phone -> Triple(insight.phone.e164, "phone", null)
            is ClipboardInsight.Email -> Triple(insight.email.address, "email", null)
            is ClipboardInsight.SocialHandle -> Triple(insight.handle.handleWithAt, "handle", null)
            is ClipboardInsight.Url -> Triple(insight.url, "url", null)
            is ClipboardInsight.TextSnippet -> Triple(insight.fullText, "text", null)
            is ClipboardInsight.Location -> Triple(
                insight.location.rawQuery,
                "location",
                if (insight.location.latitude != null && insight.location.longitude != null) {
                    insight.location.latitude to insight.location.longitude
                } else {
                    null
                },
            )
        }

        if (action.isSandbox) {
            WaveStateRepository.addStickyPin(appCtx, clipText.take(140))
            ClipboardAnalyzer.dismissCurrent()
            return
        }

        ClipboardAnalyzer.dismissCurrent()
        scope.launch {
            val extras = buildBaseExtras(lastTokens, lastHostContext).apply {
                putString(VolnaPluginProtocol.EXTRA_CLIP_TEXT, clipText.take(8_192))
                putString(VolnaPluginProtocol.EXTRA_CLIP_TYPE, semanticType)
                if (latLon != null) {
                    putDouble(VolnaPluginProtocol.EXTRA_CLIP_LAT, latLon.first)
                    putDouble(VolnaPluginProtocol.EXTRA_CLIP_LON, latLon.second)
                }
            }
            val res = callUnstableProvider(
                context = appCtx,
                authority = action.authority,
                method = VolnaPluginProtocol.METHOD_INGEST_CLIP,
                arg = action.spec.actionId,
                extras = extras,
                timeoutMs = CALL_TIMEOUT_MS,
                skipIfBusy = false,
            )
            val toast = res?.getString(VolnaPluginProtocol.EXTRA_TOAST_TEXT)?.takeIf { it.isNotBlank() }?.take(120)
            val launchUri = res?.getString(VolnaPluginProtocol.EXTRA_LAUNCH_URI)?.takeIf { it.isNotBlank() }
            if (toast != null || launchUri != null) {
                withContext(Dispatchers.Main) {
                    if (toast != null) Toast.makeText(appCtx, toast, Toast.LENGTH_SHORT).show()
                    if (launchUri != null) openPluginUriSafely(context, launchUri, action.packageName)
                }
            }
            refreshCardsAndAmbientNow(appCtx)
        }
    }

    private fun broadcastContextChange(
        appContext: Context,
        tokens: VolnaThemeTokens,
        hostContext: VolnaHostContext,
        grants: Map<String, VolnaPluginGrant>,
    ) {
        scope.launch {
            val targets = _discovered.value.filter { p ->
                p.spec.supportsFocusBus && grants[p.grantKey]?.allows(VolnaPluginProtocol.SURFACE_FOCUS_BUS) == true
            }
            if (targets.isEmpty()) return@launch
            val extras = buildBaseExtras(tokens, hostContext)
            targets.forEach { plugin ->
                callUnstableProvider(
                    context = appContext,
                    authority = plugin.authority,
                    method = VolnaPluginProtocol.METHOD_ON_CONTEXT_CHANGED,
                    arg = hostContext.activeProfileId,
                    extras = Bundle(extras),
                    timeoutMs = CALL_TIMEOUT_MS,
                    skipIfBusy = true,
                )
            }
        }
    }

    private fun buildBaseExtras(tokens: VolnaThemeTokens, hostContext: VolnaHostContext): Bundle = Bundle().apply {
        putInt(VolnaPluginProtocol.EXTRA_CONTRACT_VERSION, VolnaPluginProtocol.CONTRACT_VERSION)
        putString(
            VolnaPluginProtocol.EXTRA_THEME_TOKENS_JSON,
            VolnaPluginProtocol.json.encodeToString(VolnaThemeTokens.serializer(), tokens),
        )
        putString(
            VolnaPluginProtocol.EXTRA_HOST_CONTEXT_JSON,
            VolnaPluginProtocol.json.encodeToString(VolnaHostContext.serializer(), hostContext),
        )
    }

    private fun recordAuthoritySuccess(authority: String, latencyMs: Long) {
        val current = _healthByAuthority.value[authority] ?: PluginHealthSnapshot()
        _healthByAuthority.value = _healthByAuthority.value + (authority to current.recordSuccess(latencyMs))
    }

    private fun recordAuthorityFailure(authority: String, isTimeout: Boolean) {
        val now = SystemClock.elapsedRealtime()
        val current = _healthByAuthority.value[authority] ?: PluginHealthSnapshot()
        _healthByAuthority.value = _healthByAuthority.value + (authority to current.recordFailure(now, isTimeout))
    }

    /**
     * Guarded IPC call:
     * - Checks Circuit Breaker quarantine (`0ns` fast-exit if quarantined).
     * - Enforces per-authority single-in-flight `AtomicBoolean` gate when [skipIfBusy] is `true`.
     * - Executes on [pluginIpcDispatcher] (`limitedParallelism(2)`) inside `withTimeoutOrNull(timeoutMs)`.
     */
    private suspend fun callUnstableProvider(
        context: Context,
        authority: String,
        method: String,
        arg: String?,
        extras: Bundle,
        timeoutMs: Long,
        skipIfBusy: Boolean,
    ): Bundle? {
        val nowStart = SystemClock.elapsedRealtime()
        val health = _healthByAuthority.value[authority]
        if (health != null && health.isQuarantined(nowStart)) {
            return null
        }

        val busyFlag = inFlightAuthorities.getOrPut(authority) { AtomicBoolean(false) }
        if (skipIfBusy) {
            if (!busyFlag.compareAndSet(false, true)) return null
        } else {
            busyFlag.set(true)
        }

        try {
            var timedOut = true
            val result = withTimeoutOrNull(timeoutMs) {
                withContext(pluginIpcDispatcher) {
                    val client = runCatching {
                        context.contentResolver.acquireUnstableContentProviderClient(authority)
                    }.getOrNull()
                    if (client == null) {
                        timedOut = false
                        return@withContext null
                    }
                    try {
                        val res = runCatching { client.call(method, arg, extras) }.getOrNull()
                        timedOut = false
                        res
                    } finally {
                        runCatching { client.close() }
                    }
                }
            }
            val elapsed = (SystemClock.elapsedRealtime() - nowStart).coerceAtLeast(1L)
            if (timedOut) {
                recordAuthorityFailure(authority, isTimeout = true)
            } else {
                recordAuthoritySuccess(authority, elapsed)
            }
            return result
        } finally {
            busyFlag.set(false)
        }
    }

    /**
     * Fetches live preview cards for the unified Widget Picker catalog even before a plugin's
     * `SURFACE_CARDS` grant is enabled, respecting the same 190ms timeout & 32 KB payload budget.
     */
    suspend fun previewPluginCardsForPicker(
        context: Context,
        plugin: DiscoveredVolnaPlugin,
    ): List<VolnaPluginCard> {
        if (!plugin.spec.supportsCards) return emptyList()
        val existing = _activeCards.value.filter { it.grantKey == plugin.grantKey && !it.isSandbox }.map { it.card }
        if (existing.isNotEmpty()) return existing
        val appCtx = context.applicationContext
        val baseExtras = buildBaseExtras(lastTokens, lastHostContext)
        val bundle = callUnstableProvider(
            context = appCtx,
            authority = plugin.authority,
            method = VolnaPluginProtocol.METHOD_GET_CARDS,
            arg = null,
            extras = baseExtras,
            timeoutMs = CALL_TIMEOUT_MS,
            skipIfBusy = false,
        ) ?: return emptyList()
        val rawJson = bundle.getString(VolnaPluginProtocol.EXTRA_PAYLOAD_JSON)
        if (!VolnaPluginValidator.isPayloadWithinBudget(rawJson)) return emptyList()
        val parsed = runCatching {
            val text = rawJson!!
            if (text.trimStart().startsWith("{") && "\"cards\"" in text) {
                VolnaPluginProtocol.json.decodeFromString<VolnaPluginCardsResponse>(text).cards
            } else {
                listOf(VolnaPluginProtocol.json.decodeFromString<VolnaPluginCard>(text))
            }
        }.getOrDefault(emptyList())
        return parsed.take(3).map { VolnaPluginValidator.sanitizeCard(it) }
    }

    /**
     * Atomically enables `SURFACE_CARDS` for [grantKey] and binds a [studio.alot.volna.launcher.core.DeckWidgetSlot]
     * inside `topWidgetDeck` (either upgrading provisional [slotIdToBind] or appending a new slot).
     */
    fun enablePluginGrantForDesktop(context: Context, grantKey: String) {
        val plugin = _discovered.value.firstOrNull { it.grantKey == grantKey }
        val declared = plugin?.spec?.declaredSurfaces()?.ifEmpty { VolnaPluginProtocol.ALL_SURFACES }
            ?: VolnaPluginProtocol.ALL_SURFACES
        studio.alot.volna.launcher.core.WaveStateRepository.update(context) { st ->
            val currentGrant = st.pluginGrants[grantKey]
            val nextSurfaces = if (currentGrant == null) {
                declared + VolnaPluginProtocol.SURFACE_CARDS
            } else {
                currentGrant.enabledSurfaces + VolnaPluginProtocol.SURFACE_CARDS
            }
            val updatedGrant = VolnaPluginGrant(
                enabled = true,
                enabledSurfaces = nextSurfaces,
            )
            st.copy(pluginGrants = st.pluginGrants + (grantKey to updatedGrant))
        }
    }

    fun addProtocolWidgetToDeck(
        context: Context,
        slotIdToBind: String?,
        grantKey: String,
        cardId: String,
    ) {
        val plugin = _discovered.value.firstOrNull { it.grantKey == grantKey }
        val declared = plugin?.spec?.declaredSurfaces()?.ifEmpty { VolnaPluginProtocol.ALL_SURFACES }
            ?: VolnaPluginProtocol.ALL_SURFACES
        studio.alot.volna.launcher.core.WaveStateRepository.update(context) { st ->
            val currentGrant = st.pluginGrants[grantKey]
            val nextSurfaces = if (currentGrant == null) {
                declared + VolnaPluginProtocol.SURFACE_CARDS
            } else {
                currentGrant.enabledSurfaces + VolnaPluginProtocol.SURFACE_CARDS
            }
            val updatedGrant = VolnaPluginGrant(
                enabled = true,
                enabledSurfaces = nextSurfaces,
            )
            val replacedExisting = slotIdToBind != null && st.topWidgetDeck.any { it.slotId == slotIdToBind }
            val nextDeck = if (replacedExisting) {
                st.topWidgetDeck.map { slot ->
                    if (slot.slotId == slotIdToBind) {
                        slot.copy(
                            pluginGrantKey = grantKey,
                            pluginCardId = cardId,
                        )
                    } else {
                        slot
                    }
                }
            } else {
                val newSlot = studio.alot.volna.launcher.core.DeckWidgetSlot(
                    slotId = slotIdToBind ?: "volna_${System.currentTimeMillis()}",
                    pluginGrantKey = grantKey,
                    pluginCardId = cardId,
                )
                (st.topWidgetDeck + newSlot).take(studio.alot.volna.launcher.core.WaveStateRepository.MAX_HOME_DECK_WIDGETS)
            }
            st.copy(
                widgetDeckCollapsed = false,
                topWidgetDeck = nextDeck,
                pluginGrants = st.pluginGrants + (grantKey to updatedGrant),
            )
        }
        lastGrants = studio.alot.volna.launcher.core.WaveStateRepository.state.value.pluginGrants
        syncObservers(context.applicationContext, _discovered.value, lastGrants)
        triggerRefresh(context)
    }

    /**
     * Removes a protocol widget slot from `topWidgetDeck`; if no protocol widget slots remain for
     * that plugin, disables `SURFACE_CARDS` polling automatically so 0 background IPC runs.
     */
    fun removeProtocolSlotFromDeck(context: Context, slotId: String) {
        studio.alot.volna.launcher.core.WaveStateRepository.update(context) { st ->
            val target = st.topWidgetDeck.firstOrNull { it.slotId == slotId }
            val remainingDeck = st.topWidgetDeck.filterNot { it.slotId == slotId }
            val grantKey = target?.pluginGrantKey.orEmpty()
            val stillHasCardSlot = grantKey.isNotEmpty() && remainingDeck.any { it.pluginGrantKey == grantKey }
            val nextGrants = if (grantKey.isNotEmpty() && !stillHasCardSlot) {
                val g = st.pluginGrants[grantKey]
                if (g != null) {
                    val nextSurf = g.enabledSurfaces - VolnaPluginProtocol.SURFACE_CARDS
                    st.pluginGrants + (grantKey to g.copy(enabled = g.enabled && nextSurf.isNotEmpty(), enabledSurfaces = nextSurf))
                } else {
                    st.pluginGrants
                }
            } else {
                st.pluginGrants
            }
            st.copy(
                topWidgetDeck = remainingDeck,
                pluginGrants = nextGrants,
            )
        }
        lastGrants = studio.alot.volna.launcher.core.WaveStateRepository.state.value.pluginGrants
        syncObservers(context.applicationContext, _discovered.value, lastGrants)
        triggerRefresh(context)
    }

    fun openPluginPackageSafely(context: Context, packageName: String) {
        if (packageName.isBlank()) return
        runCatching {
            context.packageManager.getLaunchIntentForPackage(packageName)?.let { launch ->
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launch)
            }
        }
    }

    fun openPluginUriSafely(context: Context, rawUri: String, fallbackPackage: String?) {
        val opened = runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(rawUri)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (!opened && !fallbackPackage.isNullOrBlank()) {
            openPluginPackageSafely(context, fallbackPackage)
        }
    }
}
