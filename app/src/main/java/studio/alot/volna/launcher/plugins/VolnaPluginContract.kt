package studio.alot.volna.launcher.plugins

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.w3c.dom.Element
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Open, zero-coupling Manifest & ContentProvider extension contract (`VolnaPluginContract v1`).
 *
 * Engineered with strict defensive isolation so slow phones or poorly written third-party plugins
 * can NEVER degrade Volna's 120Hz frame pacing, exhaust Binder threads, or spike memory.
 */
object VolnaPluginProtocol {
    const val CONTRACT_VERSION = 1

    /** Hard ceiling (32 KB) on any incoming JSON payload — prevents OOM / GC pauses from abusive plugins. */
    const val MAX_PAYLOAD_CHARS = 32_768

    /** Hard ceiling (2 KB) on any SVG `d="..."` vector path string. */
    const val MAX_SVG_PATH_CHARS = 2_048

    /** Minimum interval between reactive `ContentObserver.onChange` refreshes per plugin (anti-storm throttle). */
    const val MIN_OBSERVER_REFRESH_INTERVAL_MS = 1_200L

    const val ACTION_PLUGIN_V1 = "studio.alot.volna.launcher.action.PLUGIN_V1"
    const val ACTION_PLUGIN_LEGACY_ALIAS = "io.wave.launcher.action.PLUGIN_V1"
    const val META_PLUGIN_SPEC = "studio.alot.volna.launcher.PLUGIN_SPEC"
    const val META_PLUGIN_SPEC_ALIAS = "io.wave.launcher.PLUGIN_SPEC"

    const val METHOD_GET_CARDS = "volna.v1.getCards"
    const val METHOD_ON_CARD_ACTION = "volna.v1.onCardAction"
    const val METHOD_PARSE_QUERY = "volna.v1.parseQuery"
    const val METHOD_COMMIT_COMMAND = "volna.v1.commitCommand"
    const val METHOD_INGEST_CLIP = "volna.v1.ingestClip"
    const val METHOD_GET_AMBIENT = "volna.v1.getAmbientSignal"
    const val METHOD_ON_CONTEXT_CHANGED = "volna.v1.onContextChanged"

    const val EXTRA_CONTRACT_VERSION = "contract_version"
    const val EXTRA_THEME_TOKENS_JSON = "theme_tokens_json"
    const val EXTRA_HOST_CONTEXT_JSON = "host_context_json"
    const val EXTRA_PAYLOAD_JSON = "payload_json"
    const val EXTRA_CARD_ID = "card_id"
    const val EXTRA_ITEM_ID = "item_id"
    const val EXTRA_ACTION_VALUE = "action_value"
    const val EXTRA_INPUT_SOURCE = "input_source"
    const val EXTRA_RAW_QUERY = "raw_query"
    const val EXTRA_COMMAND_PAYLOAD = "command_payload"
    const val EXTRA_CLIP_TEXT = "clip_text"
    const val EXTRA_CLIP_TYPE = "clip_semantic_type"
    const val EXTRA_CLIP_LAT = "clip_latitude"
    const val EXTRA_CLIP_LON = "clip_longitude"
    const val EXTRA_RESULT_OK = "result_ok"
    const val EXTRA_TOAST_TEXT = "toast_text"
    const val EXTRA_LAUNCH_URI = "launch_uri"

    const val SURFACE_CARDS = "cards"
    const val SURFACE_COMMANDS = "commands"
    const val SURFACE_CLIPBOARD = "clipboard"
    const val SURFACE_AMBIENT = "ambient"
    const val SURFACE_FOCUS_BUS = "focus_bus"

    val ALL_SURFACES: Set<String> = setOf(
        SURFACE_CARDS,
        SURFACE_COMMANDS,
        SURFACE_CLIPBOARD,
        SURFACE_AMBIENT,
        SURFACE_FOCUS_BUS,
    )

    val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    fun buildObserveUriString(authority: String): String = "content://${authority.trim()}/volna/v1"
}

/**
 * Pure, deterministic Circuit Breaker & Adaptive Debounce governor per plugin authority:
 * - Trips into exponential quarantine (`15s` -> `60s` -> `300s`) after 3 consecutive timeouts/failures.
 * - Dynamically scales Search `parseQuery` debounce (`65ms` for fast `<40ms` plugins up to `220ms`
 *   for sluggish plugins on low-end CPUs) so typing stays 120Hz crisp on any hardware.
 */
@Immutable
data class PluginHealthSnapshot(
    val consecutiveFailures: Int = 0,
    val totalTimeouts: Int = 0,
    val ewmaLatencyMs: Float = 18f,
    val quarantinedUntilMs: Long = 0L,
) {
    fun isQuarantined(nowMs: Long): Boolean = nowMs < quarantinedUntilMs

    fun recommendedSearchDebounceMs(): Long = when {
        ewmaLatencyMs <= 35f -> 65L
        ewmaLatencyMs <= 80f -> 115L
        else -> 210L
    }

    fun recordSuccess(latencyMs: Long): PluginHealthSnapshot {
        val clamped = latencyMs.coerceIn(1L, 2_000L).toFloat()
        val nextEwma = ewmaLatencyMs * 0.65f + clamped * 0.35f
        return copy(
            consecutiveFailures = 0,
            ewmaLatencyMs = nextEwma,
            quarantinedUntilMs = 0L,
        )
    }

    fun recordFailure(nowMs: Long, isTimeout: Boolean): PluginHealthSnapshot {
        val nextFailures = consecutiveFailures + 1
        val nextTimeouts = if (isTimeout) totalTimeouts + 1 else totalTimeouts
        val penaltyCooldownMs = when {
            nextFailures < 3 -> 0L
            nextFailures == 3 -> 15_000L
            nextFailures == 4 -> 60_000L
            else -> 300_000L
        }
        return copy(
            consecutiveFailures = nextFailures,
            totalTimeouts = nextTimeouts,
            ewmaLatencyMs = (ewmaLatencyMs * 0.7f + 220f * 0.3f).coerceAtMost(500f),
            quarantinedUntilMs = if (penaltyCooldownMs > 0L) nowMs + penaltyCooldownMs else quarantinedUntilMs,
        )
    }
}

@Immutable
@Serializable
data class VolnaPluginGrant(
    val enabled: Boolean = false,
    val enabledSurfaces: Set<String> = VolnaPluginProtocol.ALL_SURFACES,
) {
    fun allows(surface: String): Boolean = enabled && surface in enabledSurfaces
}

@Immutable
@Serializable
data class VolnaClipboardContributorSpec(
    val actionId: String,
    val label: String,
    val types: Set<String> = setOf("text"),
    val iconPath: String? = null,
) {
    fun matchesSemanticType(semanticType: String): Boolean {
        val norm = semanticType.lowercase().trim()
        return "any" in types || "*" in types || norm in types
    }
}

@Immutable
@Serializable
data class VolnaPluginManifestSpec(
    val pluginId: String,
    val contractVersion: Int = VolnaPluginProtocol.CONTRACT_VERSION,
    val title: String = "",
    val summary: String = "",
    val supportsCards: Boolean = false,
    val supportsCommands: Boolean = false,
    val supportsClipboard: Boolean = false,
    val supportsAmbient: Boolean = false,
    val supportsFocusBus: Boolean = false,
    val acceptsNaturalLanguage: Boolean = true,
    val commandPrefixes: List<String> = emptyList(),
    val minQueryLength: Int = 2,
    val clipboardActions: List<VolnaClipboardContributorSpec> = emptyList(),
) {
    fun declaredSurfaces(): Set<String> = buildSet {
        if (supportsCards) add(VolnaPluginProtocol.SURFACE_CARDS)
        if (supportsCommands) add(VolnaPluginProtocol.SURFACE_COMMANDS)
        if (supportsClipboard || clipboardActions.isNotEmpty()) add(VolnaPluginProtocol.SURFACE_CLIPBOARD)
        if (supportsAmbient) add(VolnaPluginProtocol.SURFACE_AMBIENT)
        if (supportsFocusBus) add(VolnaPluginProtocol.SURFACE_FOCUS_BUS)
    }

    fun shouldForwardQuery(rawQuery: String): Boolean {
        if (!supportsCommands) return false
        val trimmed = rawQuery.trim()
        if (trimmed.length < minQueryLength.coerceAtLeast(1)) return false
        if (acceptsNaturalLanguage || commandPrefixes.isEmpty()) return true
        return commandPrefixes.any { prefix -> prefix.isNotBlank() && trimmed.startsWith(prefix, ignoreCase = true) }
    }
}

@Immutable
@Serializable
data class VolnaThemeTokens(
    val contractVersion: Int = VolnaPluginProtocol.CONTRACT_VERSION,
    val isDark: Boolean,
    val contrastVariant: String = if (isDark) "on_dark" else "on_light",
    val requireTransparentBackground: Boolean = true,
    val accentHex: String,
    val primaryTextHex: String,
    val mutedTextHex: String,
    val glassFillAlpha: Float = if (isDark) 0.58f else 0.72f,
    val cornerRadiusDp: Int = 22,
    val textScale: Float = 1.0f,
)

@Immutable
@Serializable
data class VolnaHostContext(
    val activeProfileId: String = "all",
    val activeProfileName: String = "Все",
    val selectedProfileMode: String = "all",
    val launcherStyle: String = "wave",
    val isDark: Boolean = true,
    val dayPeriod: String = "afternoon",
    val localeTag: String = "ru",
    /** Live spatial posture: `"compact"`, `"landscape"`, `"book_unfolded"`, `"tabletop_flex"`, or `"tablet_studio"`. */
    val posture: String = "compact",
    val windowWidthDp: Int = 360,
)

@Immutable
@Serializable
data class VolnaPluginCardsResponse(
    val cards: List<VolnaPluginCard> = emptyList(),
)

@Immutable
@Serializable
data class VolnaPluginCard(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val badge: String? = null,
    val iconPath: String? = null,
    /** `"glass"` (native frosted SpecularGlass) or `"frameless"` (floating typography directly on Aurora). */
    val style: String = "glass",
    val accentOnDarkHex: String? = null,
    val accentOnLightHex: String? = null,
    val headerActionId: String? = null,
    val headerActionLabel: String? = null,
    val deeplinkUri: String? = null,
    val blocks: List<VolnaCardBlock> = emptyList(),
)

@Immutable
@Serializable
data class VolnaCardBlock(
    val type: String,
    val itemId: String = "",
    val text: String = "",
    val subtitle: String? = null,
    val value: String = "",
    val unit: String? = null,
    val delta: String? = null,
    val timeBadge: String? = null,
    val checked: Boolean = false,
    val active: Boolean = false,
    val emphasis: Boolean = false,
    val progress: Float? = null,
    val points: List<Float> = emptyList(),
    val actionId: String? = null,
    val deeplinkUri: String? = null,
    val actions: List<VolnaActionChip> = emptyList(),
    val viewBoxWidth: Float = 320f,
    val viewBoxHeight: Float = 72f,
    val layers: List<VolnaVectorLayer> = emptyList(),
)

@Immutable
@Serializable
data class VolnaActionChip(
    val actionId: String,
    val label: String,
    val iconPath: String? = null,
    val prominent: Boolean = false,
    val deeplinkUri: String? = null,
)

@Immutable
@Serializable
data class VolnaVectorLayer(
    val pathData: String,
    val colorOnDarkHex: String,
    val colorOnLightHex: String,
    val alpha: Float = 1f,
    val strokeWidthDp: Float? = null,
)

@Immutable
@Serializable
data class VolnaCommandPreview(
    val matched: Boolean = false,
    val confidence: Float = 0f,
    val title: String = "",
    val summary: String? = null,
    val iconPath: String? = null,
    val accentOnDarkHex: String? = null,
    val accentOnLightHex: String? = null,
    val chips: List<VolnaPreviewTag> = emptyList(),
    val commitToken: String = "",
    val commitLabel: String = "",
    val commandPayload: String = "",
    val openUri: String? = null,
)

@Immutable
@Serializable
data class VolnaPreviewTag(
    val label: String,
    val role: String = "tag",
)

@Immutable
@Serializable
data class VolnaAmbientSignal(
    val active: Boolean = true,
    val shortHint: String? = null,
    val nextMilestoneEpochMs: Long? = null,
    val urgency: Float = 0f,
    val calmCompleted: Boolean = false,
    val tintOnDarkHex: String? = null,
    val tintOnLightHex: String? = null,
    val iconPath: String? = null,
    val deeplinkUri: String? = null,
)

/** Lightweight disk-cached card entry so cold starts render plugin cards in 0.0ms without IPC delay. */
@Immutable
@Serializable
data class CachedHostedCardEntry(
    val grantKey: String,
    val pluginTitle: String,
    val packageName: String,
    val authority: String,
    val card: VolnaPluginCard,
)

object VolnaPluginValidator {
    private val HEX_6 = Regex("^#[0-9a-fA-F]{6}$")
    private val VALID_STYLES = setOf("glass", "frameless")
    private val VALID_BLOCK_TYPES = setOf(
        "metric",
        "checklist",
        "timeline",
        "progress",
        "sparkline",
        "text",
        "chips",
        "canvas_layers",
    )

    fun isPayloadWithinBudget(rawJson: String?): Boolean =
        !rawJson.isNullOrBlank() && rawJson.length <= VolnaPluginProtocol.MAX_PAYLOAD_CHARS

    fun sanitizeSvgPath(pathData: String?): String? =
        pathData?.trim()?.takeIf { it.isNotEmpty() && it.length <= VolnaPluginProtocol.MAX_SVG_PATH_CHARS }

    fun isValidHexColor(hex: String?): Boolean = hex != null && HEX_6.matches(hex.trim())

    fun resolveDualThemeHex(
        isDark: Boolean,
        onDarkHex: String?,
        onLightHex: String?,
        fallbackHex: String,
    ): String {
        val preferred = if (isDark) onDarkHex else onLightHex
        val alternate = if (isDark) onLightHex else onDarkHex
        return when {
            isValidHexColor(preferred) -> preferred!!.trim().uppercase()
            isValidHexColor(alternate) -> alternate!!.trim().uppercase()
            else -> fallbackHex
        }
    }

    fun sanitizeCard(raw: VolnaPluginCard): VolnaPluginCard {
        val cleanStyle = raw.style.lowercase().trim().let { if (it in VALID_STYLES) it else "glass" }
        val cleanBlocks = raw.blocks
            .filter { it.type.lowercase().trim() in VALID_BLOCK_TYPES }
            .take(8)
            .map { blk ->
                blk.copy(
                    type = blk.type.lowercase().trim(),
                    text = blk.text.trim().take(180),
                    subtitle = blk.subtitle?.trim()?.take(140)?.takeIf { it.isNotEmpty() },
                    value = blk.value.trim().take(40),
                    unit = blk.unit?.trim()?.take(16)?.takeIf { it.isNotEmpty() },
                    delta = blk.delta?.trim()?.take(24)?.takeIf { it.isNotEmpty() },
                    timeBadge = blk.timeBadge?.trim()?.take(20)?.takeIf { it.isNotEmpty() },
                    progress = blk.progress?.takeIf { it.isFinite() }?.coerceIn(0f, 1f),
                    points = blk.points.take(36).map { p -> if (p.isFinite()) p else 0f },
                    actions = blk.actions
                        .filter { it.label.isNotBlank() && it.actionId.isNotBlank() }
                        .take(5)
                        .map { chip ->
                            chip.copy(
                                label = chip.label.trim().take(28),
                                iconPath = sanitizeSvgPath(chip.iconPath),
                            )
                        },
                    viewBoxWidth = blk.viewBoxWidth.takeIf { it.isFinite() }?.coerceIn(16f, 1200f) ?: 320f,
                    viewBoxHeight = blk.viewBoxHeight.takeIf { it.isFinite() }?.coerceIn(16f, 400f) ?: 72f,
                    layers = blk.layers
                        .filter {
                            sanitizeSvgPath(it.pathData) != null &&
                                !isOpaqueFullCanvasRect(it.pathData, blk.viewBoxWidth, blk.viewBoxHeight)
                        }
                        .take(12)
                        .map { layer ->
                            layer.copy(
                                pathData = layer.pathData.trim(),
                                alpha = if (layer.alpha.isFinite()) layer.alpha.coerceIn(0.05f, 1f) else 1f,
                            )
                        },
                )
            }
        return raw.copy(
            id = raw.id.trim().take(64).ifEmpty { "card" },
            title = raw.title.trim().take(64),
            subtitle = raw.subtitle?.trim()?.take(96)?.takeIf { it.isNotEmpty() },
            badge = raw.badge?.trim()?.take(24)?.takeIf { it.isNotEmpty() },
            iconPath = sanitizeSvgPath(raw.iconPath),
            headerActionLabel = raw.headerActionLabel?.trim()?.take(24)?.takeIf { it.isNotEmpty() },
            style = cleanStyle,
            blocks = cleanBlocks,
        )
    }

    internal fun isOpaqueFullCanvasRect(pathData: String, viewW: Float, viewH: Float): Boolean {
        val compact = pathData.uppercase().replace(",", " ").replace(Regex("\\s+"), " ").trim()
        val wInt = viewW.toInt().toString()
        val hInt = viewH.toInt().toString()
        return (compact.startsWith("M 0 0") || compact.startsWith("M0 0")) &&
            wInt in compact &&
            hInt in compact &&
            compact.endsWith("Z") &&
            "C" !in compact &&
            "Q" !in compact
    }

    fun sanitizeCommandPreview(raw: VolnaCommandPreview): VolnaCommandPreview = raw.copy(
        confidence = if (raw.confidence.isFinite()) raw.confidence.coerceIn(0f, 1f) else 0f,
        title = raw.title.trim().take(140),
        summary = raw.summary?.trim()?.take(140)?.takeIf { it.isNotEmpty() },
        iconPath = sanitizeSvgPath(raw.iconPath),
        chips = raw.chips.filter { it.label.isNotBlank() }.take(5).map {
            it.copy(label = it.label.trim().take(32))
        },
        commitLabel = raw.commitLabel.trim().take(28),
        commandPayload = raw.commandPayload.take(4_096),
    )

    fun sanitizeAmbientSignal(raw: VolnaAmbientSignal): VolnaAmbientSignal = raw.copy(
        shortHint = raw.shortHint?.trim()?.take(34)?.takeIf { it.isNotEmpty() },
        urgency = if (raw.urgency.isFinite()) raw.urgency.coerceIn(0f, 1f) else 0f,
        iconPath = sanitizeSvgPath(raw.iconPath),
    )

    fun formatChronoCountdown(
        signal: VolnaAmbientSignal,
        nowEpochMs: Long,
        isRussian: Boolean = true,
    ): String? {
        val milestone = signal.nextMilestoneEpochMs ?: return null
        if (milestone <= nowEpochMs) return null
        val diffMin = ((milestone - nowEpochMs + 30_000L) / 60_000L).toInt()
        if (diffMin !in 0..180) return null
        return when {
            diffMin <= 0 -> if (isRussian) "сейчас" else "now"
            diffMin < 60 -> if (isRussian) "через $diffMin мин" else "in ${diffMin}m"
            else -> {
                val h = diffMin / 60
                val m = diffMin % 60
                if (isRussian) {
                    if (m == 0) "через $h ч" else "через $h ч $m мин"
                } else {
                    if (m == 0) "in ${h}h" else "in ${h}h ${m}m"
                }
            }
        }
    }

    fun formatChronoHint(
        signal: VolnaAmbientSignal,
        nowEpochMs: Long,
        isRussian: Boolean = true,
    ): String? {
        val milestone = signal.nextMilestoneEpochMs
        if (milestone != null && milestone > nowEpochMs) {
            val diffMin = ((milestone - nowEpochMs + 30_000L) / 60_000L).toInt()
            if (diffMin in 0..180) {
                val timePart = when {
                    diffMin <= 0 -> if (isRussian) "сейчас" else "now"
                    diffMin < 60 -> if (isRussian) "через $diffMin мин" else "in ${diffMin}m"
                    else -> {
                        val h = diffMin / 60
                        val m = diffMin % 60
                        if (isRussian) {
                            if (m == 0) "через $h ч" else "через $h ч $m мин"
                        } else {
                            if (m == 0) "in ${h}h" else "in ${h}h ${m}m"
                        }
                    }
                }
                val suffix = signal.shortHint?.takeIf { it.isNotBlank() }
                return if (suffix != null && !suffix.contains(timePart, ignoreCase = true)) {
                    "$timePart · $suffix"
                } else {
                    timePart
                }
            }
        }
        return signal.shortHint?.takeIf { it.isNotBlank() }
    }
}

object VolnaPluginXmlParser {
    private const val ANDROID_NS = "http://schemas.android.com/apk/res/android"

    fun parseFromPullParser(
        parser: XmlPullParser,
        fallbackPluginId: String,
        resolveStringRes: (String) -> String = { it },
    ): VolnaPluginManifestSpec {
        var pluginId = fallbackPluginId
        var version = VolnaPluginProtocol.CONTRACT_VERSION
        var title = ""
        var summary = ""
        var cards = false
        var commands = false
        var clipboard = false
        var ambient = false
        var focusBus = false
        var naturalLang = true
        var prefixes: List<String> = emptyList()
        var minLen = 2
        val clipActions = mutableListOf<VolnaClipboardContributorSpec>()

        fun attr(name: String): String? =
            parser.getAttributeValue(null, name)
                ?: parser.getAttributeValue(ANDROID_NS, name)

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG) {
                when (parser.name) {
                    "volna-plugin", "wave-plugin" -> {
                        attr("id")?.takeIf { it.isNotBlank() }?.let { pluginId = it.trim() }
                        attr("version")?.toIntOrNull()?.let { version = it }
                        attr("title")?.let { title = resolveStringRes(it).trim() }
                        attr("summary")?.let { summary = resolveStringRes(it).trim() }
                        attr("cards")?.toBooleanStrictOrNull()?.let { cards = it }
                        attr("commands")?.toBooleanStrictOrNull()?.let { commands = it }
                        attr("clipboard")?.toBooleanStrictOrNull()?.let { clipboard = it }
                        attr("ambient")?.toBooleanStrictOrNull()?.let { ambient = it }
                        attr("focusBus")?.toBooleanStrictOrNull()?.let { focusBus = it }
                        attr("acceptsNaturalLanguage")?.toBooleanStrictOrNull()?.let { naturalLang = it }
                        attr("commandPrefixes")?.let { raw ->
                            prefixes = raw.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                        }
                        attr("minQueryLength")?.toIntOrNull()?.let { minLen = it.coerceIn(1, 32) }
                    }

                    "clipboard-action" -> {
                        val actId = attr("id")?.trim().orEmpty()
                        val actLabel = attr("label")?.let(resolveStringRes)?.trim().orEmpty()
                        val actTypes = attr("types")
                            ?.split(',')
                            ?.map { it.trim().lowercase() }
                            ?.filter { it.isNotEmpty() }
                            ?.toSet()
                            ?.takeIf { it.isNotEmpty() }
                            ?: setOf("text")
                        val iconPath = VolnaPluginValidator.sanitizeSvgPath(attr("iconPath"))
                        if (actId.isNotEmpty() && actLabel.isNotEmpty() && clipActions.size < 6) {
                            clipActions += VolnaClipboardContributorSpec(
                                actionId = actId.take(48),
                                label = actLabel.take(28),
                                types = actTypes,
                                iconPath = iconPath,
                            )
                        }
                    }
                }
            }
            event = parser.next()
        }

        return VolnaPluginManifestSpec(
            pluginId = pluginId,
            contractVersion = version,
            title = title,
            summary = summary,
            supportsCards = cards,
            supportsCommands = commands,
            supportsClipboard = clipboard || clipActions.isNotEmpty(),
            supportsAmbient = ambient,
            supportsFocusBus = focusBus,
            acceptsNaturalLanguage = naturalLang,
            commandPrefixes = prefixes,
            minQueryLength = minLen,
            clipboardActions = clipActions,
        )
    }

    fun parseXmlString(xmlText: String, fallbackPluginId: String = "sample.plugin"): VolnaPluginManifestSpec {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = false
            runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
        }
        val doc = factory.newDocumentBuilder().parse(ByteArrayInputStream(xmlText.toByteArray(Charsets.UTF_8)))
        val root = doc.documentElement
        fun Element.optAttr(name: String): String? =
            getAttribute(name).takeIf { it.isNotEmpty() }
                ?: getAttribute("android:$name").takeIf { it.isNotEmpty() }

        val clipNodes = root.getElementsByTagName("clipboard-action")
        val clipActions = buildList {
            for (i in 0 until minOf(clipNodes.length, 6)) {
                val el = clipNodes.item(i) as? Element ?: continue
                val id = el.optAttr("id")?.trim().orEmpty()
                val label = el.optAttr("label")?.trim().orEmpty()
                if (id.isEmpty() || label.isEmpty()) continue
                val types = el.optAttr("types")
                    ?.split(',')
                    ?.map { it.trim().lowercase() }
                    ?.filter { it.isNotEmpty() }
                    ?.toSet()
                    ?.takeIf { it.isNotEmpty() }
                    ?: setOf("text")
                add(
                    VolnaClipboardContributorSpec(
                        actionId = id.take(48),
                        label = label.take(28),
                        types = types,
                        iconPath = VolnaPluginValidator.sanitizeSvgPath(el.optAttr("iconPath")),
                    ),
                )
            }
        }

        val prefixes = root.optAttr("commandPrefixes")
            ?.split(',')
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            .orEmpty()

        val clipFlag = root.optAttr("clipboard")?.toBooleanStrictOrNull() ?: false
        return VolnaPluginManifestSpec(
            pluginId = root.optAttr("id")?.trim()?.takeIf { it.isNotEmpty() } ?: fallbackPluginId,
            contractVersion = root.optAttr("version")?.toIntOrNull() ?: VolnaPluginProtocol.CONTRACT_VERSION,
            title = root.optAttr("title")?.trim().orEmpty(),
            summary = root.optAttr("summary")?.trim().orEmpty(),
            supportsCards = root.optAttr("cards")?.toBooleanStrictOrNull() ?: false,
            supportsCommands = root.optAttr("commands")?.toBooleanStrictOrNull() ?: false,
            supportsClipboard = clipFlag || clipActions.isNotEmpty(),
            supportsAmbient = root.optAttr("ambient")?.toBooleanStrictOrNull() ?: false,
            supportsFocusBus = root.optAttr("focusBus")?.toBooleanStrictOrNull() ?: false,
            acceptsNaturalLanguage = root.optAttr("acceptsNaturalLanguage")?.toBooleanStrictOrNull() ?: true,
            commandPrefixes = prefixes,
            minQueryLength = (root.optAttr("minQueryLength")?.toIntOrNull() ?: 2).coerceIn(1, 32),
            clipboardActions = clipActions,
        )
    }
}

object VolnaContractSandboxDemo {
    const val SANDBOX_KEY = "sandbox.volna.contract/demo"
    private const val CHECK_ICON_PATH = "M12 2L14.6 9.4L22 12L14.6 14.6L12 22L9.4 14.6L2 12L9.4 9.4Z"
    private const val BOLT_ICON_PATH = "M13 2L4 14H11L10 22L19 10H12L13 2Z"

    fun buildDemoCard(
        hostContext: VolnaHostContext,
        checkedIds: Set<String>,
        frameless: Boolean = false,
    ): VolnaPluginCard {
        val isEvening = hostContext.activeProfileId == "evening" || hostContext.dayPeriod == "evening" || hostContext.dayPeriod == "night"
        val isRu = hostContext.localeTag.startsWith("ru", ignoreCase = true)
        val item1Done = "demo_1" in checkedIds
        val item2Done = "demo_2" in checkedIds
        val doneCount = (if (item1Done) 1 else 0) + (if (item2Done) 1 else 0)

        return VolnaPluginValidator.sanitizeCard(
            VolnaPluginCard(
                id = "sandbox_focus_card",
                title = when {
                    isEvening && isRu -> "Итоги вечера"
                    isEvening -> "Evening Wrap-Up"
                    isRu -> "Фокус-поток"
                    else -> "Focus Flow"
                },
                subtitle = if (isRu) {
                    "Профиль: ${hostContext.activeProfileName} · прозрачный слот v1"
                } else {
                    "Profile: ${hostContext.activeProfileName} · transparent slot v1"
                },
                badge = "$doneCount/2",
                iconPath = CHECK_ICON_PATH,
                style = if (frameless) "frameless" else "glass",
                accentOnDarkHex = "#7DD3FC",
                accentOnLightHex = "#1D4ED8",
                blocks = listOf(
                    VolnaCardBlock(
                        type = "checklist",
                        itemId = "demo_1",
                        text = if (isEvening && isRu) "Подвести итоги дня без экранов"
                        else if (isRu) "Архитектурное ревью контракта плагинов"
                        else "Plugin contract architecture review",
                        timeBadge = if (isEvening) "20:30" else "15:00",
                        checked = item1Done,
                        actionId = "toggle:demo_1",
                    ),
                    VolnaCardBlock(
                        type = "checklist",
                        itemId = "demo_2",
                        text = if (isEvening && isRu) "Спланировать главный фокус на утро"
                        else if (isRu) "Проверить контраст на светлой и тёмной теме"
                        else "Verify dark & light theme contrast",
                        timeBadge = if (isEvening) "21:15" else "17:30",
                        checked = item2Done,
                        actionId = "toggle:demo_2",
                    ),
                    VolnaCardBlock(
                        type = "sparkline",
                        text = if (isRu) "Ритм недели" else "Weekly rhythm",
                        value = if (doneCount == 2) "100%" else "${50 + doneCount * 25}%",
                        points = listOf(0.32f, 0.48f, 0.44f, 0.68f, 0.62f, 0.84f, 0.75f + doneCount * 0.12f),
                    ),
                    VolnaCardBlock(
                        type = "chips",
                        actions = listOf(
                            VolnaActionChip(
                                actionId = "flip_style",
                                label = if (frameless) {
                                    if (isRu) "В стекло" else "Glass frame"
                                } else {
                                    if (isRu) "Без рамки" else "Frameless"
                                },
                                iconPath = BOLT_ICON_PATH,
                                prominent = true,
                            ),
                            VolnaActionChip(
                                actionId = "reset_checks",
                                label = if (isRu) "Сбросить" else "Reset",
                            ),
                        ),
                    ),
                ),
            ),
        )
    }

    private val TIME_HINT_REGEX = Regex(
        """(?iu)(\b(?:завтра|сегодня|послезавтра|утром|вечером|через\s+\d+|tomorrow|today|in\s+\d+)\b|\b\d{1,2}[:.]\d{2}\b)""",
    )

    fun parseDemoCommand(rawQuery: String, inputSource: String, isRussian: Boolean = true): VolnaCommandPreview? {
        val trimmed = rawQuery.trim()
        if (trimmed.length < 3) return null
        val explicitPrefix = trimmed.startsWith("!") || trimmed.startsWith("+")
        val timeMatches = TIME_HINT_REGEX.findAll(trimmed).map { it.value }.distinct().take(3).toList()
        if (!explicitPrefix && timeMatches.isEmpty()) return null

        val cleanTitle = trimmed.removePrefix("!").removePrefix("+").trim().ifEmpty { return null }
        val chips = buildList {
            timeMatches.forEach { token ->
                add(VolnaPreviewTag(label = token, role = "time"))
            }
            add(
                VolnaPreviewTag(
                    label = if (inputSource == "voice") {
                        if (isRussian) "Голос GigaAM" else "GigaAM Voice"
                    } else {
                        if (isRussian) "Быстрый интент" else "Quick Intent"
                    },
                    role = "highlight",
                ),
            )
        }
        return VolnaCommandPreview(
            matched = true,
            confidence = if (explicitPrefix) 0.96f else 0.84f,
            title = cleanTitle,
            summary = if (isRussian) "Песочница контракта v1 · мгновенный перехват без запуска Activity"
            else "Contract v1 sandbox · zero-Activity instant capture",
            iconPath = CHECK_ICON_PATH,
            accentOnDarkHex = "#5EEAD4",
            accentOnLightHex = "#0F766E",
            chips = chips,
            commitToken = "sandbox_pin_note",
            commitLabel = if (isRussian) "В заметку на экран" else "Pin to Home",
            commandPayload = cleanTitle,
        )
    }

    fun buildDemoAmbientSignal(
        nowEpochMs: Long,
        allDone: Boolean,
        isRussian: Boolean = true,
    ): VolnaAmbientSignal = if (allDone) {
        VolnaAmbientSignal(
            active = true,
            shortHint = if (isRussian) "План выполнен" else "All clear",
            urgency = 0f,
            calmCompleted = true,
            tintOnDarkHex = "#5EEAD4",
            tintOnLightHex = "#0D9488",
            iconPath = CHECK_ICON_PATH,
        )
    } else {
        VolnaAmbientSignal(
            active = true,
            shortHint = if (isRussian) "Ревью" else "Review",
            nextMilestoneEpochMs = nowEpochMs + 14 * 60_000L,
            urgency = 0.48f,
            calmCompleted = false,
            tintOnDarkHex = "#7DD3FC",
            tintOnLightHex = "#1D4ED8",
            iconPath = BOLT_ICON_PATH,
        )
    }
}
