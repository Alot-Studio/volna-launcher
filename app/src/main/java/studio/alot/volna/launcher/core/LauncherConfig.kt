package studio.alot.volna.launcher.core

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject

/** The launcher's settings, from launcher.json. New settings need a default, so older files keep working. */
@Serializable
data class LauncherConfig(
    val name: String = "My Launcher",
    /** The launcher's own language: "auto" follows the phone, or a language like "ru", "ar", "fr" or "en". */
    val language: String = "auto",
    val theme: ThemeConfig = ThemeConfig(),
    val home: HomeConfig = HomeConfig(),
    val drawer: DrawerConfig = DrawerConfig(),
    val focus: FocusConfig = FocusConfig(),
    val search: SearchConfig = SearchConfig(),
    val gestures: GesturesConfig = GesturesConfig(),
    val profiles: List<ProfileConfig> = emptyList(),
    /** Apps the focus rules hide right now. Worked out on the phone, never read from launcher.json. */
    @Transient val hiddenNow: Set<String> = emptySet(),
)

@Serializable
data class GesturesConfig(
    val doubleTap: String = "none",
    val swipeDown: String = "none",
    val swipeLeft: String = "none",
    val swipeRight: String = "none",
) {
    val all: Map<String, String> get() = mapOf("doubleTap" to doubleTap, "swipeDown" to swipeDown, "swipeLeft" to swipeLeft, "swipeRight" to swipeRight)
}

@Serializable
data class SearchConfig(
    val calculator: Boolean = true,
    val settings: Boolean = true,
    val shortcuts: Boolean = true,
    val web: Boolean = true,
)

@Serializable
data class ThemeConfig(
    val mode: String = "dark",
    val background: String = "#000000",
    val accent: String = "#FFFFFF",
    val font: String = "default",
    val textScale: Float = 1f,
    val iconPack: String = "",
)

@Serializable
data class HomeConfig(
    /** "wave" (flagship single-handed specular glass), "simple", or "glass". */
    val style: String = "simple",
    val widgets: List<WidgetConfig> = emptyList(),
    val favorites: List<String> = emptyList(),
    val folders: List<FolderConfig> = emptyList(),
    val columns: Int = 4,
    val iconSize: Int = 56,
    val showLabels: Boolean = true,
    val showDefaultPrompt: Boolean = true,
    val spacing: Int = 0,
    val drawerButton: String = "text",
    val swipeUpOpensDrawer: Boolean = true,
    val allowUninstall: Boolean = true,
    val notificationDots: Boolean = false,
    val allowCustomize: Boolean = true,
    val speakAppNames: Boolean = false,
)

@Serializable
data class FolderConfig(
    val name: String,
    val apps: List<String>,
)

@Serializable
data class WidgetConfig(
    val type: String,
    val options: Map<String, JsonPrimitive> = emptyMap(),
) {
    fun int(key: String, default: Int): Int = options[key]?.intOrNull ?: default
    fun string(key: String, default: String): String = options[key]?.content ?: default
}

@Serializable
data class DrawerConfig(
    val hidden: List<String> = emptyList(),
    val only: List<String> = emptyList(),
    val search: Boolean = true,
    val columns: Int = 4,
    val iconSize: Int = 56,
    val showLabels: Boolean = true,
    @SerialName("private") val privateApps: List<String> = emptyList(),
)

data class ParsedConfig(val config: LauncherConfig, val problems: List<String>)

val GESTURE_ACTIONS = listOf("none", "drawer", "search", "customize", "notifications", "quick_settings", "lock")

private val json = Json { ignoreUnknownKeys = false }
private val LANGUAGE = Regex("[a-z]{2,3}(-[A-Z]{2})?")
private val HEX_COLOR = Regex("#[0-9a-fA-F]{6}")
private val PACKAGE_NAME = Regex("[a-zA-Z_][a-zA-Z0-9_]*(\\.[a-zA-Z_][a-zA-Z0-9_]*)+")

fun parseConfig(
    text: String,
    widgetTypes: Set<String>,
    validateWidget: (WidgetConfig) -> List<String> = { emptyList() },
): ParsedConfig {
    val config = try {
        json.decodeFromString<LauncherConfig>(text)
    } catch (e: IllegalArgumentException) {
        return ParsedConfig(LauncherConfig(), listOf(e.message?.lineSequence()?.take(3)?.joinToString(" ") ?: "invalid JSON"))
    }
    val problems = validate(config, widgetTypes, validateWidget).toMutableList()
    if (problems.isEmpty() && config.profiles.isNotEmpty()) {
        val raw = json.parseToJsonElement(text).jsonObject
        config.profiles.forEach { profile ->
            val withProfile = Profiles.apply(JsonObject(raw - "profiles"), profile)
            val result = runCatching { json.decodeFromJsonElement(LauncherConfig.serializer(), withProfile) }
            result.exceptionOrNull()?.let {
                problems += "profiles (${profile.name}): ${it.message?.lineSequence()?.first() ?: "invalid setting"}"
            }
            result.getOrNull()?.let { problems += validate(it, widgetTypes, validateWidget).map { p -> "profiles (${profile.name}): $p" } }
        }
    }
    return if (problems.isEmpty()) ParsedConfig(config, problems) else ParsedConfig(LauncherConfig(), problems)
}

private fun validate(
    c: LauncherConfig,
    widgetTypes: Set<String>,
    validateWidget: (WidgetConfig) -> List<String>,
): List<String> = buildList {
    if (c.name.isBlank()) add("name can't be empty")
    if (c.language != "auto" && !LANGUAGE.matches(c.language)) add("language must be auto or a language like ru, ar, fr or en, not \"${c.language}\"")
    if (c.theme.mode !in setOf("dark", "light", "auto")) add("theme.mode must be dark, light or auto, not \"${c.theme.mode}\"")
    if (c.theme.background !in setOf("wallpaper", "auto", "aurora") && !HEX_COLOR.matches(c.theme.background)) {
        add("theme.background must be #RRGGBB, aurora, wallpaper or auto, not \"${c.theme.background}\"")
    }
    if (c.theme.accent != "wallpaper" && !HEX_COLOR.matches(c.theme.accent)) {
        add("theme.accent must be #RRGGBB or wallpaper, not \"${c.theme.accent}\"")
    }
    if (c.theme.font !in setOf("default", "sans", "serif", "mono")) add("theme.font must be default, sans, serif or mono, not \"${c.theme.font}\"")
    if (c.theme.textScale !in 0.7f..2.5f) add("theme.textScale must be from 0.7 to 2.5, not ${c.theme.textScale}")
    if (c.home.columns !in 1..8) add("home.columns must be from 1 to 8, not ${c.home.columns}")
    if (c.home.iconSize !in 24..160) add("home.iconSize must be from 24 to 160, not ${c.home.iconSize}")
    if (c.home.style !in setOf("wave", "simple", "glass")) add("home.style must be wave, simple or glass, not \"${c.home.style}\"")
    if (c.home.spacing !in 0..64) add("home.spacing must be from 0 to 64, not ${c.home.spacing}")
    if (c.home.drawerButton !in setOf("text", "button")) add("home.drawerButton must be text or button, not \"${c.home.drawerButton}\"")
    if (c.drawer.columns !in 1..8) add("drawer.columns must be from 1 to 8, not ${c.drawer.columns}")
    if (c.drawer.iconSize !in 24..160) add("drawer.iconSize must be from 24 to 160, not ${c.drawer.iconSize}")
    c.home.widgets.forEach {
        if (it.type !in widgetTypes) {
            add("home.widgets: unknown type \"${it.type}\". Known types: ${widgetTypes.sorted().joinToString()}")
        } else {
            addAll(validateWidget(it).map { problem -> "home.widgets: ${it.type}: $problem" })
        }
    }
    c.home.folders.forEach { folder ->
        if (folder.name.isBlank()) add("home.folders: a folder needs a name")
        if (folder.apps.isEmpty()) add("home.folders: \"${folder.name}\" has no apps")
    }
    c.home.folders.groupBy { it.name.trim().lowercase() }.filter { it.value.size > 1 }.forEach {
        add("home.folders: two folders are called \"${it.value.first().name}\"")
    }
    c.gestures.all.forEach { (gesture, action) ->
        val app = action.removePrefix("app:")
        if (action !in GESTURE_ACTIONS && !(action.startsWith("app:") && PACKAGE_NAME.matches(app))) {
            add("gestures.$gesture must be ${GESTURE_ACTIONS.joinToString()} or app:PACKAGE, not \"$action\"")
        }
    }
    addAll(Profiles.validate(c.profiles))
    addAll(FocusRules.validate(c.focus) { PACKAGE_NAME.matches(it) })
    if (c.theme.iconPack.isNotEmpty() && !PACKAGE_NAME.matches(c.theme.iconPack)) {
        add("theme.iconPack must be a package name (tools/apps.sh --icon-packs lists them), not \"${c.theme.iconPack}\"")
    }
    (c.home.favorites + c.home.folders.flatMap { it.apps } + c.drawer.hidden + c.drawer.only + c.drawer.privateApps).filterNot { PACKAGE_NAME.matches(it) }.forEach {
        add("\"$it\" isn't a package name (like com.android.chrome)")
    }
}
