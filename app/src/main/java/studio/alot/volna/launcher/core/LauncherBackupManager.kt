package studio.alot.volna.launcher.core

import android.content.Context
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import studio.alot.volna.launcher.plugins.VolnaPluginGrant
import studio.alot.volna.launcher.plugins.VolnaPluginProtocol
import java.io.File
import java.time.LocalDateTime

@Serializable
enum class HapticIntensity {
    SOFT,
    CRISP,
    STRONG,
    OFF,
}

@Immutable
@Serializable
data class StickyPinItem(
    val id: String,
    val text: String,
    val createdAtMs: Long,
)

@Immutable
@Serializable
data class BoundSecondaryAction(
    val type: String,
    val label: String,
    val targetPackage: String = "",
    val shortcutId: String = "",
    val payload: String = "",
)

@Immutable
@Serializable
data class PopupWidgetBinding(
    val slotId: String,
    val heightDp: Int = 180,
    val providerHint: String = "",
)

@Immutable
@Serializable
data class DeckWidgetSlot(
    val slotId: String,
    val heightDp: Int = 136,
    val providerHint: String = "",
    /** 2D Bento column span (`1..4` out of 4 subcolumns) on Cover / Compact screen. */
    val spanCols: Int = 4,
    /** 2D Bento row span (`0` = derived from [heightDp], or `1..4` explicit grid rows). */
    val spanRows: Int = 0,
    /** Independent Dual-Posture 2D column span (`0` = inherit [spanCols], or `1..4`) when Fold is unfolded. */
    val unfoldedSpanCols: Int = 0,
    /** Independent Dual-Posture 2D row span (`0` = inherit [spanRows], or `1..4`) when Fold is unfolded. */
    val unfoldedSpanRows: Int = 0,
    /** Non-empty (`"package/authority"`) when this slot hosts a native VolnaPluginContract v1 widget. */
    val pluginGrantKey: String = "",
    /** Optional specific card ID exported by the plugin (`""` = automatic / primary card feed). */
    val pluginCardId: String = "",
    /** Visual integration override: `"auto"` (plugin default), `"glass"` (Specular Glass card), `"frameless"` (floating typography). */
    val pluginStyleOverride: String = "auto",
    /** Accent color source: `"launcher"` (harmonized with launcher accent) or `"plugin"` (plugin's dual-theme brand tint). */
    val pluginAccentMode: String = "launcher",
    /** Maximum declarative blocks shown (`0` = full up to 5 blocks, or `2..5` for compact density). */
    val pluginMaxBlocks: Int = 0,
    /** Profile visibility filter: `"all"` (always), `"work"` (only Work profile), `"evening"` (only Evening profile). */
    val pluginProfileFilter: String = "all",
) {
    val isProtocolWidget: Boolean
        get() = pluginGrantKey.isNotEmpty()

    fun effectiveBentoSpans(isUnfolded: Boolean): Pair<Int, Int> {
        val derivedRows = ((heightDp + 44) / 88).coerceIn(1, 4)
        val baseCols = spanCols.coerceIn(1, 4)
        val baseRows = if (spanRows > 0) spanRows.coerceIn(1, 4) else derivedRows
        return if (isUnfolded) {
            val uCols = if (unfoldedSpanCols > 0) unfoldedSpanCols.coerceIn(1, 4) else baseCols
            val uRows = if (unfoldedSpanRows > 0) unfoldedSpanRows.coerceIn(1, 4) else baseRows
            uCols to uRows
        } else {
            baseCols to baseRows
        }
    }
}

@Immutable
@Serializable
data class InlineFolderState(
    val id: String,
    val name: String,
    val apps: List<String>,
    val secondaryAction: BoundSecondaryAction? = null,
    val popupWidget: PopupWidgetBinding? = null,
    /** When true (default), renders as a 2×2 Bento Live Folder in Compact mode when the folder has >= 3 apps. */
    val compactEnlarged: Boolean = true,
)

@Immutable
@Serializable
data class WaveFocusProfile(
    val id: String,
    val name: String,
    val favoritesOverride: List<String> = emptyList(),
    val hiddenPackages: List<String> = emptyList(),
    val mindfulPackages: List<String> = emptyList(),
    val from: String? = null,
    val to: String? = null,
    val days: List<String> = emptyList(),
)

@Immutable
@Serializable
data class IconOverrideSpec(
    val packPackage: String,
    val drawableName: String,
)

@Immutable
@Serializable
data class ErgonomicsSettings(
    val topOffsetDp: Int = 36,
    val rowDensity: Float = 1.0f,
    val rightEdgeInsetDp: Int = 6,
    val leftHanded: Boolean = false,
    val nightChargingDimmer: Boolean = true,
    val hapticIntensity: HapticIntensity = HapticIntensity.CRISP,
    val showBottomSearchBar: Boolean = false,
    val showLiveActivities: Boolean = true,
    val showPostCallUnknownWidget: Boolean = true,
    val showRingerSwitch: Boolean = true,
)

@Immutable
@Serializable
data class WaveGestureSettings(
    val swipeDown: String = "notifications",
    val swipeUp: String = "search",
    val doubleTap: String = "none",
)

@Immutable
@Serializable
data class BluetoothDeviceMusicBinding(
    val deviceKey: String,
    val deviceName: String,
    val musicPackage: String = "",
    val ignored: Boolean = false,
    val pinTopPlayer: Boolean = true,
    val updatedAtMs: Long = 0L,
)

@Immutable
@Serializable
data class ClipboardReactionsSettings(
    val enabled: Boolean = true,
    val phoneActions: Boolean = true,
    val phoneBankTransfers: Boolean = true,
    val bankCardTransfers: Boolean = true,
    val emails: Boolean = true,
    val socialHandles: Boolean = true,
    val links: Boolean = true,
    val locations: Boolean = true,
    val textAiAssistants: Boolean = true,
    val textWebSearch: Boolean = true,
    val kdeConnectPush: Boolean = true,
    val disabledBankPackages: Set<String> = emptySet(),
)

@Immutable
@Serializable
data class WaveLauncherState(
    val favorites: List<String> = emptyList(),
    /** True once the user explicitly edits favorites (add/remove/picker) so default lists never resurrect removed apps. */
    val favoritesCustomized: Boolean = false,
    val inlineFolders: List<InlineFolderState> = emptyList(),
    /** Lowercase names of static launcher.json folders explicitly switched to 1×1 compact size in Compact mode. */
    val compactCollapsedConfigFolders: Set<String> = emptySet(),
    val profiles: List<WaveFocusProfile> = defaultWaveProfiles(),
    val selectedProfileMode: String = "all",
    val stickyPins: List<StickyPinItem> = emptyList(),
    val mindfulApps: Set<String> = emptySet(),
    val secondaryActions: Map<String, BoundSecondaryAction> = emptyMap(),
    val popupWidgets: Map<String, PopupWidgetBinding> = emptyMap(),
    val topWidgetDeck: List<DeckWidgetSlot> = emptyList(),
    val widgetDeckLayout: String = "pager",
    val widgetDeckCollapsed: Boolean = false,
    val customNames: Map<String, String> = emptyMap(),
    val hiddenApps: Set<String> = emptySet(),
    val iconPackPackage: String = "",
    val perAppIconOverrides: Map<String, IconOverrideSpec> = emptyMap(),
    /** Non-favorite recent apps for the Home bottom strip. */
    val recentApps: List<String> = emptyList(),
    /** Last 6 opened non-hidden apps (including favorites) for the Search zero-query dashboard. */
    val lastOpenedApps: List<String> = emptyList(),
    /** Last 8 executed search queries for compact Search history chips. */
    val recentSearches: List<String> = emptyList(),
    val ergonomics: ErgonomicsSettings = ErgonomicsSettings(),
    val gestures: WaveGestureSettings = WaveGestureSettings(),
    val dismissedNotifBanner: Boolean = false,
    /** Public URL for downloading GigaAM-v3-e2e INT8 speech model (HuggingFace or custom ZIP/dir). */
    val gigaModelUrl: String = GigaTranscribeManager.DEFAULT_GIGA_MODEL_URL,
    val dismissedGigaBanner: Boolean = false,
    /** Explicit user opt-in capability grants per discovered VolnaPluginContract v1 provider. */
    val pluginGrants: Map<String, VolnaPluginGrant> = emptyMap(),
    /** Deprecated legacy sandbox flag (always migrated to false). */
    val sandboxPluginDemoEnabled: Boolean = false,
    /** Marks completion of the first-launch interactive Volna Onboarding & Product Tour. */
    val onboardingCompleted: Boolean = false,
    /** Persisted current step (`0..4`) of Onboarding so returning from Android Default Home Settings stays on Slide 5. */
    val onboardingStep: Int = 0,
    /** One-time migration flag moving previously enabled plugin card grants into unified [topWidgetDeck] slots. */
    val migratedProtocolDeckV1: Boolean = false,
    /** Spatial Continuum preferences for Foldables, Tabletop Flex, and Tablets. */
    val foldable: FoldableContinuumSettings = FoldableContinuumSettings(),
    /** Optional user-curated list of AI assistant packages shown in Universal Search & Copyboard. */
    val searchAiPackages: List<String> = emptyList(),
    val searchAiCustomized: Boolean = false,
    /** Packages hidden specifically from the Home bottom 'Active notifications' section (while keeping badges & live bridges active). */
    val mutedBottomNotificationPackages: Set<String> = emptySet(),
    /** Notification channel keys (`"packageName|channelId"`) hidden specifically from the Home notifications panel. */
    val mutedNotificationChannels: Set<String> = emptySet(),
    /** Notification channel keys (`"packageName|channelId"`) marked `★ Priority` so they always stay visible on Home. */
    val priorityNotificationChannels: Set<String> = emptySet(),
    /** Master toggle for showing the active notifications widget/section directly on the launcher home screen. */
    val showHomeNotificationsPanel: Boolean = true,
    /** Automatically collapses notification floods (8+ items / promo bursts) into a 1-line Calm Digest with 1-tap channel detox. */
    val calmOverloadDigestEnabled: Boolean = true,
    /** Enabled anonymous web search engine IDs in Universal Search (defaults to Google + Yandex). */
    val searchAnonEngines: List<String> = listOf("google", "yandex"),
    /** Enabled built-in system phone actions ("call", "sms", "contact"). */
    val phoneSystemActions: List<String> = listOf("call", "sms", "contact"),
    /** User-selected messenger/contact packages for Phone Hub (when phoneAppsCustomized == true). */
    val phoneMessengerPackages: List<String> = emptyList(),
    val phoneAppsCustomized: Boolean = false,
    /** User-selected map/navigation packages for Location Hub (when mapAppsCustomized == true). */
    val selectedMapPackages: List<String> = emptyList(),
    val mapAppsCustomized: Boolean = false,
    /** Granular user toggles for every clipboard reaction & bank transfer suggestion. */
    val clipboardReactions: ClipboardReactionsSettings = ClipboardReactionsSettings(),
    /** E.164 phone numbers blacklisted from Post-Call & Missed-Call dynamic widgets. */
    val blockedCallerNumbers: Set<String> = emptySet(),
    /** Enables Bluetooth audio device detection & pinned top music player widget. */
    val bluetoothMusicEnabled: Boolean = true,
    /** Default music app package automatically applied to newly connected Bluetooth devices when non-blank. */
    val defaultBluetoothMusicPackage: String = "",
    /** Per-Bluetooth-device music player bindings keyed by stable deviceKey. */
    val bluetoothMusicBindings: Map<String, BluetoothDeviceMusicBinding> = emptyMap(),
    /** Remembers the user's last selected Fixed Designer Color (`#RRGGBB`) when switching between Dynamic & Fixed modes. */
    val lastFixedBackgroundHex: String = "#0B132B",
    /** True when the user activated Volna's system live wallpaper; triggers 1-tap restore prompt on Home if an APK update resets it. */
    val volnaSystemWallpaperPreferred: Boolean = false,
    /** Displays the Specular-Glass Android Calendar & 1-Tap Webinar Agenda card on Home when READ_CALENDAR is granted. */
    val showHomeCalendarAgenda: Boolean = true,
    /** Master toggle for the 4-Layer On-Device Notification Spam Shield. */
    val spamShieldEnabled: Boolean = true,
    /** Per-package spam filter mode overrides (`ALLOW_ALL` / `SPAM_ALL`; omitted packages use `SMART`). */
    val appSpamFilterModes: Map<String, AppSpamFilterMode> = emptyMap(),
    /** Notification semantic types/channels explicitly pulled OUT of spam onto Home (`"pkg|KIND:PROMO_DEALS"`). */
    val allowedSpamTypeRules: Set<String> = emptySet(),
    /** Notification semantic types/channels explicitly pushed INTO spam (`"pkg|KIND:PROMO_DEALS"`). */
    val forcedSpamTypeRules: Set<String> = emptySet(),
    /** Individual live notification keys rescued onto Home in 1 tap. */
    val rescuedSpamNotificationKeys: Set<String> = emptySet(),
    /** Individual live notification keys pushed into Spam Capsule in 1 tap. */
    val manualSpamNotificationKeys: Set<String> = emptySet(),
    /** Compact per-user online learner weights updated from × dismissals vs notification opens. */
    val spamLearner: VolnaSpamLearnerState = VolnaSpamLearnerState(),
) {
    fun resolveActiveProfile(at: LocalDateTime): WaveFocusProfile? {
        if (selectedProfileMode == "all") return profiles.firstOrNull { it.id == "all" }
        if (selectedProfileMode != "auto") {
            return profiles.firstOrNull { it.id == selectedProfileMode }
        }
        return profiles.firstOrNull { p ->
            p.id != "all" && p.from != null && p.to != null && Schedule.isActive(p.from, p.to, p.days, at)
        } ?: profiles.firstOrNull { it.id == "all" }
    }
}

fun defaultWaveProfiles(): List<WaveFocusProfile> = listOf(
    WaveFocusProfile(id = "all", name = "Все"),
    WaveFocusProfile(
        id = "work",
        name = "Работа",
        from = "09:00",
        to = "18:00",
        days = listOf("weekdays"),
    ),
    WaveFocusProfile(
        id = "evening",
        name = "Отдых",
        from = "20:00",
        to = "07:00",
    ),
)

object WaveStateRepository {
    const val MAX_HOME_DECK_WIDGETS = 6
    private const val FILE_NAME = "wave-launcher-state.json"
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    private val _state = MutableStateFlow(WaveLauncherState())
    val state: StateFlow<WaveLauncherState> = _state

    @Volatile
    private var loadedOnce = false

    fun ensureLoaded(context: Context, defaultFavorites: List<String> = emptyList()): WaveLauncherState {
        if (!loadedOnce) {
            synchronized(this) {
                if (!loadedOnce) {
                    val file = File(context.filesDir, FILE_NAME)
                    val loaded = if (file.exists()) {
                        runCatching { json.decodeFromString(WaveLauncherState.serializer(), file.readText()) }.getOrNull()
                    } else {
                        null
                    }
                    val rawInitial = loaded ?: WaveLauncherState(favorites = defaultFavorites)
                    val migratedUrl = GigaTranscribeManager.migrateUrlIfLegacyHf(rawInitial.gigaModelUrl)
                    var mutated = false
                    var working = rawInitial

                    if (migratedUrl != working.gigaModelUrl) {
                        working = working.copy(gigaModelUrl = migratedUrl)
                        mutated = true
                    }
                    if (working.sandboxPluginDemoEnabled) {
                        working = working.copy(sandboxPluginDemoEnabled = false)
                        mutated = true
                    }
                    if (!working.migratedProtocolDeckV1) {
                        val existingProtocolKeys = working.topWidgetDeck
                            .filter { it.isProtocolWidget }
                            .map { it.pluginGrantKey }
                            .toSet()
                        val autoSlots = working.pluginGrants.entries
                            .filter { (key, grant) ->
                                grant.allows(VolnaPluginProtocol.SURFACE_CARDS) && key !in existingProtocolKeys
                            }
                            .mapIndexed { idx, (key, _) ->
                                DeckWidgetSlot(
                                    slotId = "volna_mig_${idx}_${key.hashCode()}",
                                    pluginGrantKey = key,
                                )
                            }
                        working = working.copy(
                            topWidgetDeck = (autoSlots + working.topWidgetDeck).take(MAX_HOME_DECK_WIDGETS),
                            migratedProtocolDeckV1 = true,
                        )
                        mutated = true
                    }
                    val resolved = if (!working.favoritesCustomized && working.favorites.isEmpty() && defaultFavorites.isNotEmpty()) {
                        working.copy(favorites = defaultFavorites)
                    } else {
                        working
                    }
                    _state.value = resolved
                    if (mutated && loaded != null) {
                        persist(context, resolved)
                    }
                    loadedOnce = true
                }
            }
        }
        return _state.value
    }

    fun update(context: Context, transform: (WaveLauncherState) -> WaveLauncherState) {
        val updated = transform(_state.value)
        _state.value = updated
        persist(context, updated)
    }

    fun replace(context: Context, newState: WaveLauncherState) {
        _state.value = newState
        loadedOnce = true
        persist(context, newState)
    }

    fun recordAppLaunch(context: Context, packageName: String, configHidden: Set<String>) {
        update(context) { current ->
            val inFavorites = packageName in current.favorites ||
                current.inlineFolders.any { packageName in it.apps }
            val isHidden = packageName in current.hiddenApps || packageName in configHidden
            val updatedLastOpened = if (isHidden) {
                current.lastOpenedApps - packageName
            } else {
                (listOf(packageName) + (current.lastOpenedApps - packageName)).take(6)
            }
            val updatedStripRecents = if (inFavorites || isHidden) {
                current.recentApps - packageName
            } else {
                (listOf(packageName) + (current.recentApps - packageName)).take(5)
            }
            current.copy(
                recentApps = updatedStripRecents,
                lastOpenedApps = updatedLastOpened,
            )
        }
    }

    /** Pure helper exposed for unit testing search history deduplication & bounding. */
    fun pushSearchHistory(existing: List<String>, rawQuery: String, maxItems: Int = 8): List<String> {
        val clean = rawQuery.trim()
        if (clean.length < 2) return existing
        if (RuEnSearchMatcher.parseStickyNoteCommand(clean) != null) return existing
        return (listOf(clean) + existing.filterNot { it.equals(clean, ignoreCase = true) }).take(maxItems)
    }

    fun recordSearchQuery(context: Context, rawQuery: String) {
        val clean = rawQuery.trim()
        if (clean.length < 2) return
        update(context) { current ->
            current.copy(recentSearches = pushSearchHistory(current.recentSearches, clean))
        }
    }

    fun removeSearchQuery(context: Context, queryToRemove: String) {
        update(context) { current ->
            current.copy(recentSearches = current.recentSearches.filterNot { it == queryToRemove })
        }
    }

    fun clearSearchHistory(context: Context) {
        update(context) { current -> current.copy(recentSearches = emptyList()) }
    }

    fun addStickyPin(context: Context, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        update(context) { current ->
            val pin = StickyPinItem(
                id = "pin_${System.currentTimeMillis()}_${clean.hashCode()}",
                text = clean,
                createdAtMs = System.currentTimeMillis(),
            )
            current.copy(stickyPins = listOf(pin) + current.stickyPins)
        }
    }

    fun removeStickyPin(context: Context, pinId: String) {
        update(context) { current ->
            current.copy(stickyPins = current.stickyPins.filterNot { it.id == pinId })
        }
    }

    private fun persist(context: Context, state: WaveLauncherState) {
        runCatching {
            val tmp = File(context.filesDir, "$FILE_NAME.tmp")
            val dest = File(context.filesDir, FILE_NAME)
            tmp.writeText(json.encodeToString(WaveLauncherState.serializer(), state))
            if (!tmp.renameTo(dest)) {
                dest.writeText(tmp.readText())
                tmp.delete()
            }
        }
    }
}

object LauncherBackupManager {
    const val FORMAT = "ai-launcher-backup"
    const val CURRENT_VERSION = 2

    private val prettyJson = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    @Serializable
    data class ParsedBackupPayload(
        val waveState: WaveLauncherState,
        val phoneSettings: JsonObject = JsonObject(emptyMap()),
        val pickedProfile: String = "",
        val glassLayout: Map<String, String> = emptyMap(),
    )

    fun encodePayload(
        waveState: WaveLauncherState,
        phoneSettings: JsonObject = JsonObject(emptyMap()),
        pickedProfile: String = "",
        glassLayout: Map<String, String> = emptyMap(),
    ): String {
        val root = buildJsonObject {
            put("format", JsonPrimitive(FORMAT))
            put("version", JsonPrimitive(CURRENT_VERSION))
            put("waveState", prettyJson.encodeToJsonElement(WaveLauncherState.serializer(), waveState))
            put("phoneSettings", phoneSettings)
            put("profile", JsonPrimitive(pickedProfile))
            put(
                "glass",
                JsonObject(glassLayout.mapValues { (_, v) -> JsonPrimitive(v) }),
            )
        }
        return prettyJson.encodeToString(JsonObject.serializer(), root)
    }

    fun decodePayload(rawJson: String): Result<ParsedBackupPayload> = runCatching {
        val obj = prettyJson.parseToJsonElement(rawJson).jsonObject
        val format = obj["format"]?.jsonPrimitive?.content
        require(format == FORMAT) { "Unsupported backup format: $format" }
        val version = obj["version"]?.jsonPrimitive?.intOrNull ?: 1
        require(version in 1..CURRENT_VERSION) { "Unsupported backup version: $version" }

        val waveState = obj["waveState"]?.let {
            prettyJson.decodeFromJsonElement(WaveLauncherState.serializer(), it)
        } ?: WaveLauncherState()

        val phoneSettings = (obj["phoneSettings"] as? JsonObject) ?: JsonObject(emptyMap())
        val profile = obj["profile"]?.jsonPrimitive?.content.orEmpty()
        val glassMap = (obj["glass"] as? JsonObject)?.mapNotNull { (k, v) ->
            (v as? JsonPrimitive)?.takeIf { it.isString }?.let { k to it.content }
        }?.toMap().orEmpty()

        ParsedBackupPayload(
            waveState = waveState,
            phoneSettings = phoneSettings,
            pickedProfile = profile,
            glassLayout = glassMap,
        )
    }

    fun exportFromContext(context: Context): String {
        val glassPrefs = context.getSharedPreferences("glass_layout", Context.MODE_PRIVATE)
        val glassMap = glassPrefs.all.mapNotNull { (k, v) -> (v as? String)?.let { k to it } }.toMap()
        return encodePayload(
            waveState = WaveStateRepository.ensureLoaded(context),
            phoneSettings = PhoneSettings.load(context),
            pickedProfile = PickedProfile.get(context),
            glassLayout = glassMap,
        )
    }

    fun importToContext(context: Context, text: String, invalidStringRes: Int): Int? {
        val payload = decodePayload(text).getOrNull() ?: return invalidStringRes
        WaveStateRepository.replace(
            context,
            payload.waveState.copy(
                onboardingCompleted = true,
                onboardingStep = 0,
                sandboxPluginDemoEnabled = false,
            ),
        )
        PhoneSettings.save(context, payload.phoneSettings)
        PickedProfile.set(context, payload.pickedProfile)
        val edit = context.getSharedPreferences("glass_layout", Context.MODE_PRIVATE).edit().clear()
        payload.glassLayout.forEach { (k, v) -> edit.putString(k, v) }
        edit.apply()
        return null
    }
}
