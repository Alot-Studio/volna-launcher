package studio.alot.volna.launcher.widgets

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.pm.ApplicationInfo
import android.os.Build
import android.util.Log
import android.view.ContextThemeWrapper
import android.widget.FrameLayout
import android.widget.RemoteViews
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.drawable.toBitmap
import studio.alot.volna.launcher.R
import studio.alot.volna.launcher.core.HapticsEngine
import studio.alot.volna.launcher.core.RuEnSearchMatcher
import studio.alot.volna.launcher.core.WaveStateRepository
import studio.alot.volna.launcher.core.WidgetConfig
import studio.alot.volna.launcher.home.glass.CloseGlyph
import studio.alot.volna.launcher.home.glass.SearchGlyph
import studio.alot.volna.launcher.home.wave.COMMON_MESSENGER_AND_DAILY_FAVORITES
import studio.alot.volna.launcher.home.wave.ChevronRightGlyph
import studio.alot.volna.launcher.home.wave.SparkleAiGlyph
import studio.alot.volna.launcher.home.wave.WidgetMiniGlyph
import studio.alot.volna.launcher.home.wave.resolveEnglishIndexLetter
import studio.alot.volna.launcher.home.wave.waveSpring
import studio.alot.volna.launcher.plugins.DiscoveredVolnaPlugin
import studio.alot.volna.launcher.plugins.HostedPluginCard
import studio.alot.volna.launcher.plugins.VolnaChameleonCardView
import studio.alot.volna.launcher.plugins.VolnaPluginCard
import studio.alot.volna.launcher.plugins.VolnaPluginHost
import studio.alot.volna.launcher.theme.LocalLauncherFontFamily
import studio.alot.volna.launcher.theme.MutedFrostText
import studio.alot.volna.launcher.theme.ObsidianSurface
import studio.alot.volna.launcher.theme.adaptivePrimaryTextColor
import studio.alot.volna.launcher.theme.specularGlass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

enum class WidgetFilterTab {
    ALL,
    FAVORITES,
    COMPACT,
    CLOCK_WEATHER,
    MEDIA_SOCIAL,
    TOOLS_NOTES,
}

@Immutable
data class WidgetCatalogItem<T>(
    val id: String,
    val payload: T,
    val packageName: String,
    val appLabel: String,
    val widgetLabel: String,
    val description: String,
    val sizeLabel: String,
    val naturalWidthDp: Int,
    val naturalHeightDp: Int,
    val cellsW: Int,
    val cellsH: Int,
    val isResizable: Boolean,
    val hasRichPreview: Boolean,
    val appCategory: Int,
    val isFavoriteOrRecentApp: Boolean,
)

@Immutable
data class WidgetAppGroup<T>(
    val packageName: String,
    val appLabel: String,
    val indexLetter: String,
    val isFavoriteOrRecentApp: Boolean,
    val widgets: List<WidgetCatalogItem<T>>,
    val bestScore: Int = 0,
)

/**
 * Pure, 100% JVM-unit-testable classifier, smart RU↔EN searcher, and app-grouper for Android Widgets.
 */
object WidgetCatalogClassifier {

    private val CLOCK_WEATHER_KEYWORDS = listOf(
        "час", "врем", "погод", "календар", "будильник", "таймер", "секундомер", "дата", "расписан", "прогноз",
        "clock", "time", "weather", "forecast", "calendar", "alarm", "timer", "stopwatch", "agenda", "date",
        "chronometer", "deskclock", "meteo", "gismeteo", "accuweather", "breezy",
    )

    private val MEDIA_SOCIAL_KEYWORDS = listOf(
        "музык", "плеер", "радио", "подкаст", "звук", "аудио", "видео", "чат", "сообщен", "почт", "звонк", "контакт",
        "мессендж", "телеграм",
        "music", "audio", "player", "radio", "podcast", "spotify", "aimp", "poweramp", "vlc", "youtube", "newpipe",
        "telegram", "whatsapp", "oneme", "viber", "signal", "discord", "vkontakte", "vk.com", "mail", "gmail",
        "messages", "mms", "dialer", "contacts",
    )

    fun classifyCategories(item: WidgetCatalogItem<*>): Set<WidgetFilterTab> {
        val out = LinkedHashSet<WidgetFilterTab>(4)
        out.add(WidgetFilterTab.ALL)

        if (item.isFavoriteOrRecentApp) {
            out.add(WidgetFilterTab.FAVORITES)
        }

        val isCompact = (item.cellsH in 1..2) || (item.cellsH == 0 && item.naturalHeightDp <= 165)
        if (isCompact) {
            out.add(WidgetFilterTab.COMPACT)
        }

        val haystack = "${item.appLabel} ${item.widgetLabel} ${item.description} ${item.packageName}"
            .lowercase(Locale.ROOT)

        val isClockOrWeather = CLOCK_WEATHER_KEYWORDS.any { haystack.contains(it) }
        if (isClockOrWeather) {
            out.add(WidgetFilterTab.CLOCK_WEATHER)
        }

        val isMediaOrSocial = item.appCategory == ApplicationInfo.CATEGORY_AUDIO ||
            item.appCategory == ApplicationInfo.CATEGORY_VIDEO ||
            item.appCategory == ApplicationInfo.CATEGORY_SOCIAL ||
            MEDIA_SOCIAL_KEYWORDS.any { haystack.contains(it) }
        if (isMediaOrSocial) {
            out.add(WidgetFilterTab.MEDIA_SOCIAL)
        }

        if (!isClockOrWeather && !isMediaOrSocial ||
            item.appCategory == ApplicationInfo.CATEGORY_PRODUCTIVITY ||
            item.appCategory == ApplicationInfo.CATEGORY_MAPS ||
            item.appCategory == ApplicationInfo.CATEGORY_NEWS
        ) {
            out.add(WidgetFilterTab.TOOLS_NOTES)
        }

        return out
    }

    fun <T> availableTabs(items: List<WidgetCatalogItem<T>>): List<Pair<WidgetFilterTab, Int>> {
        if (items.isEmpty()) return listOf(WidgetFilterTab.ALL to 0)
        val counts = LinkedHashMap<WidgetFilterTab, Int>()
        for (tab in WidgetFilterTab.entries) counts[tab] = 0
        for (item in items) {
            for (cat in classifyCategories(item)) {
                counts[cat] = (counts[cat] ?: 0) + 1
            }
        }
        return WidgetFilterTab.entries
            .map { it to (counts[it] ?: 0) }
            .filter { (tab, count) -> tab == WidgetFilterTab.ALL || count > 0 }
    }

    fun <T> filterAndGroup(
        items: List<WidgetCatalogItem<T>>,
        tab: WidgetFilterTab,
        query: String,
    ): List<WidgetAppGroup<T>> {
        val cleanQuery = query.replace(Regex("\\s+"), " ").trim()
        val tabFiltered = if (tab == WidgetFilterTab.ALL) {
            items
        } else {
            items.filter { tab in classifyCategories(it) }
        }

        val byPkg = tabFiltered.groupBy { it.packageName }
        val groups = ArrayList<WidgetAppGroup<T>>(byPkg.size)

        for ((pkg, pkgItems) in byPkg) {
            val first = pkgItems.first()
            val letter = resolveEnglishIndexLetter(first.appLabel)

            if (cleanQuery.isEmpty()) {
                val sortedWidgets = pkgItems.sortedWith(
                    compareBy({ it.naturalHeightDp }, { it.naturalWidthDp }, { it.widgetLabel.lowercase() }),
                )
                groups.add(
                    WidgetAppGroup(
                        packageName = pkg,
                        appLabel = first.appLabel,
                        indexLetter = letter,
                        isFavoriteOrRecentApp = pkgItems.any { it.isFavoriteOrRecentApp },
                        widgets = sortedWidgets,
                    ),
                )
            } else {
                val appScore = RuEnSearchMatcher.scoreCandidate(
                    query = cleanQuery,
                    originalLabel = first.appLabel,
                    packageName = pkg,
                )?.first ?: -1
                val scoredWidgets = pkgItems.mapNotNull { item ->
                    val wScore = RuEnSearchMatcher.scoreCandidate(
                        query = cleanQuery,
                        originalLabel = item.widgetLabel,
                        customLabel = item.description.takeIf { it.isNotBlank() },
                        packageName = pkg,
                    )?.first ?: -1
                    val effectiveScore = maxOf(appScore, wScore)
                    if (effectiveScore >= 0) item to effectiveScore else null
                }

                if (scoredWidgets.isNotEmpty()) {
                    val best = scoredWidgets.maxOf { it.second }
                    groups.add(
                        WidgetAppGroup(
                            packageName = pkg,
                            appLabel = first.appLabel,
                            indexLetter = letter,
                            isFavoriteOrRecentApp = pkgItems.any { it.isFavoriteOrRecentApp },
                            widgets = scoredWidgets.sortedByDescending { it.second }.map { it.first },
                            bestScore = best,
                        ),
                    )
                }
            }
        }

        return when {
            cleanQuery.isNotEmpty() -> groups.sortedWith(
                compareByDescending<WidgetAppGroup<T>> { it.bestScore }
                    .thenByDescending { it.isFavoriteOrRecentApp }
                    .thenBy { it.appLabel.lowercase() },
            )
            tab == WidgetFilterTab.FAVORITES -> groups.sortedWith(
                compareByDescending<WidgetAppGroup<T>> { it.isFavoriteOrRecentApp }
                    .thenBy { it.appLabel.lowercase() },
            )
            else -> groups.sortedWith(
                compareBy<WidgetAppGroup<T>> { it.indexLetter == "#" }
                    .thenBy { it.appLabel.lowercase() },
            )
        }
    }
}

object AndroidWidget : LauncherWidget {
    override val type = "android_widget"

    private val OPTIONS = setOf("provider", "height", "width")
    private val PACKAGE = "[a-zA-Z_][a-zA-Z0-9_]*(\\.[a-zA-Z_][a-zA-Z0-9_]*)+"
    private val PROVIDER = Regex("$PACKAGE(/\\.?[a-zA-Z_][a-zA-Z0-9_\$]*(\\.[a-zA-Z_][a-zA-Z0-9_\$]*)*)?")

    override fun validate(config: WidgetConfig): List<String> = buildList {
        (config.options.keys - OPTIONS).forEach { add("unknown option \"$it\". Options: ${OPTIONS.sorted().joinToString()}") }
        config.options["provider"]?.let {
            if (!it.isString || !PROVIDER.matches(it.content)) {
                add("provider must be a package name or package/class (tools/apps.sh --widgets lists them), not ${it}")
            }
        }
        config.options["height"]?.let { if (config.int("height", -1) !in 48..480) add("height must be from 48 to 480 (dp), not ${it.content}") }
        config.options["width"]?.let { if (it.content !in setOf("full", "half")) add("width must be full or half, not \"${it.content}\"") }
    }

    override fun isWide(config: WidgetConfig): Boolean = config.string("width", "full") == "full"

    @Composable
    override fun Content(config: WidgetConfig) {
        val slot = "slot${LocalWidgetSlot.current.androidIndex}"
        HostedAppWidgetSlot(
            slot = slot,
            spec = config.string("provider", ""),
            explicitHeightDp = config.int("height", -1),
            fillsArea = LocalWidgetSlot.current.fillsArea,
        )
    }
}

/**
 * Reusable Compose host for any Android `AppWidget` slot (`slot*`, `deck_*`, or `popup_*`),
 * supporting system `ACTION_APPWIDGET_BIND` consent, configuration activities, dynamic sizing,
 * 1-tap immediate picker launch (`autoOpenPicker`), and long-press actions.
 */
@Composable
fun HostedAppWidgetSlot(
    slot: String,
    spec: String = "",
    explicitHeightDp: Int = -1,
    fillsArea: Boolean = false,
    autoOpenPicker: Boolean = false,
    onAutoOpenConsumed: (() -> Unit)? = null,
    onPickedNaturalHeightDp: ((Int) -> Unit)? = null,
    onPickedProtocolWidget: ((grantKey: String, cardId: String) -> Unit)? = null,
    onPickerCancelledWhenUnbound: (() -> Unit)? = null,
    onExtraEditRequest: (() -> Unit)? = null,
    onRemovedSlot: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val density = LocalDensity.current
    val version by AppWidgets.changes.collectAsState()
    val bound = remember(version, slot, spec) { AppWidgets.bound(context, slot, spec) }
    var picking by remember { mutableStateOf<List<AppWidgetProviderInfo>?>(null) }
    var pendingBind by remember { mutableStateOf<Pair<Int, AppWidgetProviderInfo>?>(null) }

    fun finish(id: Int, info: AppWidgetProviderInfo) {
        val naturalH = AppWidgets.naturalSizeDp(info, density.density).second.coerceIn(88, 280)
        val snappedH = ((naturalH + 4) / 8) * 8
        onPickedNaturalHeightDp?.invoke(snappedH)
        if (activity == null || !AppWidgets.startConfigure(activity, slot, id, spec, info)) {
            AppWidgets.save(context, slot, id, spec)
        }
    }

    val askToBind = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val (id, info) = pendingBind ?: return@rememberLauncherForActivityResult
        pendingBind = null
        if (result.resultCode == Activity.RESULT_OK) {
            finish(id, info)
        } else {
            AppWidgets.host(context).deleteAppWidgetId(id)
            if (AppWidgets.bound(context, slot, spec) == null) {
                onPickerCancelledWhenUnbound?.invoke()
            }
        }
    }

    fun bind(info: AppWidgetProviderInfo) {
        val id = AppWidgets.host(context).allocateAppWidgetId()
        if (AppWidgets.manager(context).bindAppWidgetIdIfAllowed(id, info.profile, info.provider, null)) {
            finish(id, info)
        } else {
            pendingBind = id to info
            askToBind.launch(
                android.content.Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.profile),
            )
        }
    }

    fun choose() {
        val matching = if (spec.isEmpty()) emptyList() else AppWidgets.matching(context, spec)
        if (matching.size == 1) bind(matching[0]) else picking = matching.ifEmpty { AppWidgets.providers(context) }
    }

    LaunchedEffect(autoOpenPicker, slot) {
        if (autoOpenPicker && bound == null) {
            onAutoOpenConsumed?.invoke()
            choose()
        }
    }

    val height = explicitHeightDp.takeIf { it > 0 }
        ?: bound?.let { AppWidgets.naturalSizeDp(it.info, density.density).second.coerceIn(72, 960) }
        ?: 112
    val area = if (fillsArea) Modifier.fillMaxSize() else Modifier.fillMaxWidth().height(height.dp)

    if (bound == null) {
        Placeholder(spec, area, onClick = ::choose)
    } else {
        key(bound.id) {
            var menuOpen by remember { mutableStateOf(false) }
            var hostViewRef by remember { mutableStateOf<android.appwidget.AppWidgetHostView?>(null) }
            var lastReportedDp by remember { mutableStateOf(0 to 0) }
            Box(area) {
                AndroidView(
                    factory = { ctx ->
                        AppWidgets.host(ctx).createView(ctx, bound.id, bound.info).also { created ->
                            hostViewRef = created
                        }
                    },
                    update = { view ->
                        hostViewRef = view
                        (view as? LongPressWidgetView)?.onLongPress = {
                            if (onExtraEditRequest != null) onExtraEditRequest() else menuOpen = true
                        }
                    },
                    modifier = Modifier.fillMaxSize().onSizeChanged { size ->
                        val w = (size.width / density.density).toInt().coerceAtLeast(40)
                        val h = (size.height / density.density).toInt().coerceAtLeast(40)
                        if (kotlin.math.abs(w - lastReportedDp.first) >= 2 || kotlin.math.abs(h - lastReportedDp.second) >= 2) {
                            lastReportedDp = w to h
                            val options = android.os.Bundle()
                            AppWidgets.manager(context).getAppWidgetOptions(bound.id)?.let { options.putAll(it) }
                            options.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, w)
                            options.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, w)
                            options.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, h)
                            options.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, h)
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                val sizeList = arrayListOf(android.util.SizeF(w.toFloat(), h.toFloat()))
                                options.putParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES, sizeList)
                                runCatching { hostViewRef?.updateAppWidgetSize(options, sizeList) }
                            }
                            runCatching { AppWidgets.manager(context).updateAppWidgetOptions(bound.id, options) }
                        }
                    },
                )
                if (menuOpen) {
                    val accent = MaterialTheme.colorScheme.primary
                    studio.alot.volna.launcher.theme.VolnaGlassDialog(
                        onDismissRequest = { menuOpen = false },
                        accent = accent,
                        maxWidth = 380.dp,
                    ) {
                        studio.alot.volna.launcher.theme.VolnaDialogHeader(
                            title = stringResource(R.string.choose_widget),
                            accent = accent,
                            onClose = { menuOpen = false },
                        )
                        studio.alot.volna.launcher.theme.VolnaGlassButton(
                            text = stringResource(R.string.change_widget),
                            accent = accent,
                            tone = studio.alot.volna.launcher.theme.VolnaButtonTone.Tinted,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                menuOpen = false
                                choose()
                            },
                        )
                        studio.alot.volna.launcher.theme.VolnaGlassButton(
                            text = stringResource(R.string.remove_widget),
                            accent = accent,
                            tone = studio.alot.volna.launcher.theme.VolnaButtonTone.Destructive,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                menuOpen = false
                                AppWidgets.clear(context, slot)
                                onRemovedSlot?.invoke()
                            },
                        )
                    }
                }
            }
        }
    }

    picking?.let { options ->
        WidgetPicker(
            options = options,
            onDismiss = {
                picking = null
                if (bound == null) {
                    onPickerCancelledWhenUnbound?.invoke()
                }
            },
            onPick = {
                picking = null
                bind(it)
            },
            onPickProtocolWidget = onPickedProtocolWidget?.let { callback ->
                { grantKey, cardId ->
                    picking = null
                    callback(grantKey, cardId)
                }
            },
        )
    }
}

@Composable
private fun Placeholder(spec: String, modifier: Modifier, onClick: () -> Unit) {
    val context = LocalContext.current
    val label = remember(spec) {
        val matching = if (spec.isEmpty()) emptyList() else AppWidgets.matching(context, spec)
        when {
            spec.isEmpty() -> context.getString(R.string.add_a_widget)
            matching.isEmpty() -> context.getString(R.string.widget_none_here, AppWidgets.appLabel(context, spec.substringBefore('/')))
            matching.size == 1 -> context.getString(R.string.add_named, matching[0].loadLabel(context.packageManager))
            else -> context.getString(R.string.add_app_widget, AppWidgets.appLabel(context, spec))
        }
    }
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier
            .border(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.26f), shape)
            .clickable(onClickLabel = label, onClick = onClick)
            .testTag("add-widget")
            .padding(14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text("+  $label", color = MaterialTheme.colorScheme.onBackground, textAlign = TextAlign.Center)
    }
}

/**
 * Flagship Classified & Searchable Widget Catalog:
 * - Instant 3-layer RU↔EN smart search across App Names, Widget Titles, and Android 12+ Descriptions.
 * - Dynamic category & size filter pills (`Все`, `Избранные`, `Компактные`, `Часы и погода`, `Медиа и связь`, `Инструменты`).
 * - Collapsible Specular Glass Application Cards with real rounded app icons & widget count badges (collapsed by default so
 *   dozens of apps scan effortlessly, auto-expanded when searching or viewing <= 3 apps).
 * - Right-edge A–Z quick-jump thumb strip with hardware haptic ticks.
 * - Framed widget preview stages lazy-loaded strictly while an app card is expanded (locked 120 FPS).
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun WidgetPicker(
    options: List<AppWidgetProviderInfo>,
    onDismiss: () -> Unit,
    onPick: (AppWidgetProviderInfo) -> Unit,
    onPickProtocolWidget: ((grantKey: String, cardId: String) -> Unit)? = null,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val accent = MaterialTheme.colorScheme.primary
    val primaryText = adaptivePrimaryTextColor()
    val fontFamily = LocalLauncherFontFamily.current
    val waveState by WaveStateRepository.state.collectAsState()
    val scope = rememberCoroutineScope()

    val favoriteAndRecentPkgs = remember(waveState.favorites, waveState.lastOpenedApps, waveState.recentApps) {
        (waveState.favorites + waveState.lastOpenedApps.take(8) + waveState.recentApps.take(6) + COMMON_MESSENGER_AND_DAILY_FAVORITES).toSet()
    }

    val appIconPx = with(density) { 38.dp.roundToPx() }

    val catalogData by produceState<Pair<List<WidgetCatalogItem<AppWidgetProviderInfo>>, Map<String, ImageBitmap>>>(
        initialValue = emptyList<WidgetCatalogItem<AppWidgetProviderInfo>>() to emptyMap(),
        options,
        waveState.customNames,
        favoriteAndRecentPkgs,
    ) {
        value = withContext(Dispatchers.Default) {
            val pm = context.packageManager
            val dens = density.density
            val appNameCache = HashMap<String, String>()
            val appCatCache = HashMap<String, Int>()
            val iconMap = HashMap<String, ImageBitmap>()

            val items = options.map { info ->
                val pkg = info.provider.packageName
                val appLabel = appNameCache.getOrPut(pkg) {
                    waveState.customNames[pkg]?.takeIf { it.isNotBlank() }
                        ?: AppWidgets.resolveAppLabel(context, info)
                }
                val appCat = appCatCache.getOrPut(pkg) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        AppWidgets.resolveApplicationInfo(context, info)?.category ?: ApplicationInfo.CATEGORY_UNDEFINED
                    } else {
                        ApplicationInfo.CATEGORY_UNDEFINED
                    }
                }
                if (pkg !in iconMap) {
                    AppWidgets.resolveAppIconDrawable(context, info)?.let { dr ->
                        runCatching { dr.toBitmap(appIconPx, appIconPx).asImageBitmap() }
                            .getOrNull()
                            ?.let { bmp -> iconMap[pkg] = bmp }
                    }
                }

                val rawWidgetLabel = runCatching { info.loadLabel(pm)?.toString()?.trim().orEmpty() }.getOrDefault("")
                    .ifBlank { appLabel }
                val desc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    runCatching { info.loadDescription(context)?.toString()?.trim().orEmpty() }.getOrDefault("")
                } else {
                    ""
                }
                val (natW, natH) = AppWidgets.naturalSizeDp(info, dens)
                val (cellsW, cellsH) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    info.targetCellWidth to info.targetCellHeight
                } else {
                    0 to 0
                }
                val hasRichPreview = info.previewImage != 0 ||
                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && info.previewLayout != 0)

                WidgetCatalogItem(
                    id = info.provider.flattenToString(),
                    payload = info,
                    packageName = pkg,
                    appLabel = appLabel,
                    widgetLabel = rawWidgetLabel,
                    description = desc,
                    sizeLabel = AppWidgets.sizeLabel(info, dens),
                    naturalWidthDp = natW,
                    naturalHeightDp = natH,
                    cellsW = cellsW,
                    cellsH = cellsH,
                    isResizable = info.resizeMode != AppWidgetProviderInfo.RESIZE_NONE,
                    hasRichPreview = hasRichPreview,
                    appCategory = appCat,
                    isFavoriteOrRecentApp = pkg in favoriteAndRecentPkgs,
                )
            }
            items to iconMap
        }
    }

    val allItems = catalogData.first
    val appIcons = catalogData.second

    var searchQuery by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf(WidgetFilterTab.ALL) }
    var volnaNativeOnly by remember { mutableStateOf(false) }
    var manuallyExpandedPkgs by remember { mutableStateOf<Set<String>>(emptySet()) }
    var expandAllOverride by remember { mutableStateOf(false) }

    val discoveredPlugins by VolnaPluginHost.discoveredPlugins.collectAsState()
    val cardCapablePlugins = remember(discoveredPlugins, onPickProtocolWidget) {
        if (onPickProtocolWidget == null) emptyList() else discoveredPlugins.filter { it.spec.supportsCards }
    }
    LaunchedEffect(onPickProtocolWidget) {
        if (onPickProtocolWidget != null) {
            VolnaPluginHost.discoverInstalledPlugins(context)
        }
    }
    val protocolPreviewCards by produceState<Map<String, List<VolnaPluginCard>>>(
        initialValue = emptyMap(),
        cardCapablePlugins,
    ) {
        if (cardCapablePlugins.isEmpty()) {
            value = emptyMap()
            return@produceState
        }
        val fetched = LinkedHashMap<String, List<VolnaPluginCard>>()
        for (p in cardCapablePlugins) {
            fetched[p.grantKey] = VolnaPluginHost.previewPluginCardsForPicker(context, p)
        }
        value = fetched
    }
    val filteredProtocolPlugins = remember(cardCapablePlugins, protocolPreviewCards, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            cardCapablePlugins
        } else {
            cardCapablePlugins.filter { p ->
                val cards = protocolPreviewCards[p.grantKey].orEmpty()
                RuEnSearchMatcher.scoreCandidate(q, p.displayTitle, p.summary.takeIf { it.isNotBlank() }, p.packageName) != null ||
                    cards.any { c ->
                        RuEnSearchMatcher.scoreCandidate(q, c.title, c.subtitle, p.packageName) != null
                    }
            }
        }
    }

    val availableTabs = remember(allItems) {
        WidgetCatalogClassifier.availableTabs(allItems)
    }

    LaunchedEffect(availableTabs) {
        if (availableTabs.none { it.first == selectedTab }) {
            selectedTab = WidgetFilterTab.ALL
        }
    }

    val groupedApps = remember(allItems, selectedTab, searchQuery) {
        WidgetCatalogClassifier.filterAndGroup(allItems, selectedTab, searchQuery)
    }

    val totalFilteredWidgets = remember(groupedApps) {
        groupedApps.sumOf { it.widgets.size }
    }

    val autoExpandAllInView = searchQuery.isNotBlank() || groupedApps.size <= 3 || expandAllOverride

    val listState = rememberLazyListState()
    val indexLetters = remember(groupedApps, searchQuery, selectedTab) {
        if (searchQuery.isNotBlank() || selectedTab == WidgetFilterTab.FAVORITES || groupedApps.size < 7) {
            emptyList()
        } else {
            groupedApps.mapIndexed { idx, grp -> grp.indexLetter to idx }
                .distinctBy { it.first }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .semantics { testTagsAsResourceId = true },
            color = ObsidianSurface.copy(alpha = 0.97f),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .testTag("widget-picker"),
            ) {
                // 1. Header Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 12.dp, top = 12.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.choose_widget),
                            color = primaryText,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (allItems.isNotEmpty()) {
                            Text(
                                text = stringResource(R.string.widget_apps_summary_fmt, groupedApps.size, totalFilteredWidgets),
                                color = MutedFrostText,
                                fontSize = 12.sp,
                            )
                        }
                    }

                    if (groupedApps.size > 3 && searchQuery.isBlank()) {
                        Text(
                            text = stringResource(if (expandAllOverride) R.string.widget_collapse_all else R.string.widget_expand_all),
                            color = accent,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(accent.copy(alpha = 0.14f))
                                .clickable {
                                    HapticsEngine.stage1Snap(context)
                                    expandAllOverride = !expandAllOverride
                                    if (!expandAllOverride) manuallyExpandedPkgs = emptySet()
                                }
                                .padding(horizontal = 11.dp, vertical = 6.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                    }

                    studio.alot.volna.launcher.theme.VolnaGlassPillButton(
                        text = stringResource(R.string.cancel),
                        accent = accent,
                        tone = studio.alot.volna.launcher.theme.VolnaButtonTone.Neutral,
                        onClick = onDismiss,
                    )
                }

                // 2. Smart RU <-> EN Search Bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .height(46.dp)
                        .specularGlass(RoundedCornerShape(23.dp), accentTint = accent, fillAlpha = 0.72f, cornerRadiusDp = 23.dp)
                        .padding(horizontal = 14.dp),
                ) {
                    SearchGlyph(size = 15.dp, color = accent)
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = stringResource(R.string.widget_search_hint),
                                color = MutedFrostText,
                                fontSize = 14.5.sp,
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
                                fontSize = 14.5.sp,
                                fontFamily = fontFamily,
                            ),
                            cursorBrush = SolidColor(accent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("widget-picker-search"),
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.10f))
                                .clickable {
                                    HapticsEngine.stage1Snap(context)
                                    searchQuery = ""
                                },
                        ) {
                            CloseGlyph(size = 9.dp, color = primaryText)
                        }
                    }
                }

                // 3. Category & Size Quick-Filter Chips (with Accented Volna Native Protocol Pill!)
                if (availableTabs.size > 1 || onPickProtocolWidget != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (onPickProtocolWidget != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (volnaNativeOnly) {
                                            accent.copy(alpha = 0.30f)
                                        } else {
                                            accent.copy(alpha = 0.13f)
                                        },
                                    )
                                    .border(
                                        width = if (volnaNativeOnly) 1.3.dp else 1.dp,
                                        brush = Brush.horizontalGradient(
                                            colors = listOf(accent, accent.copy(alpha = 0.55f)),
                                        ),
                                        shape = RoundedCornerShape(50),
                                    )
                                    .clickable {
                                        HapticsEngine.stage1Snap(context)
                                        volnaNativeOnly = !volnaNativeOnly
                                        scope.launch { listState.scrollToItem(0) }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                                    .testTag("widget-tab-volna-native"),
                            ) {
                                SparkleAiGlyph(size = 12.5.dp, color = accent)
                                Text(
                                    text = stringResource(R.string.widget_tab_volna_native),
                                    color = primaryText,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                if (cardCapablePlugins.isNotEmpty()) {
                                    Text(
                                        text = cardCapablePlugins.size.toString(),
                                        color = accent,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }

                        availableTabs.forEach { (tab, count) ->
                            val selected = !volnaNativeOnly && selectedTab == tab
                            val tabTitle = when (tab) {
                                WidgetFilterTab.ALL -> stringResource(R.string.widget_tab_all)
                                WidgetFilterTab.FAVORITES -> stringResource(R.string.widget_tab_favorites)
                                WidgetFilterTab.COMPACT -> stringResource(R.string.widget_tab_compact)
                                WidgetFilterTab.CLOCK_WEATHER -> stringResource(R.string.widget_tab_clock_weather)
                                WidgetFilterTab.MEDIA_SOCIAL -> stringResource(R.string.widget_tab_media_social)
                                WidgetFilterTab.TOOLS_NOTES -> stringResource(R.string.widget_tab_tools)
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (selected) accent.copy(alpha = 0.26f) else Color.White.copy(alpha = 0.06f))
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) accent.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.10f),
                                        shape = RoundedCornerShape(50),
                                    )
                                    .clickable {
                                        HapticsEngine.stage1Snap(context)
                                        volnaNativeOnly = false
                                        selectedTab = tab
                                        scope.launch { listState.scrollToItem(0) }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                                    .testTag("widget-tab-${tab.name.lowercase()}"),
                            ) {
                                Text(
                                    text = tabTitle,
                                    color = if (selected) primaryText else MutedFrostText,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                )
                                Text(
                                    text = count.toString(),
                                    color = if (selected) accent else MutedFrostText.copy(alpha = 0.75f),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }

                // 4. Main Content: Accented Volna Protocol Widgets + Grouped Android App Cards
                val showProtocolSection = onPickProtocolWidget != null &&
                    (volnaNativeOnly || (selectedTab == WidgetFilterTab.ALL && filteredProtocolPlugins.isNotEmpty()))
                if (volnaNativeOnly) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item(key = "volna_protocol_showcase") {
                            VolnaNativeProtocolCatalogSection(
                                plugins = filteredProtocolPlugins,
                                previewCards = protocolPreviewCards,
                                activeDeckSlots = waveState.topWidgetDeck,
                                accent = accent,
                                primaryText = primaryText,
                                showEmptyExplanation = true,
                                onPickProtocol = { grantKey, cardId ->
                                    onPickProtocolWidget?.invoke(grantKey, cardId)
                                },
                            )
                        }
                    }
                } else if (options.isEmpty() && filteredProtocolPlugins.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.no_widgets), color = MutedFrostText, modifier = Modifier.padding(24.dp))
                    }
                } else if (groupedApps.isEmpty() && filteredProtocolPlugins.isEmpty() && allItems.isNotEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.widget_search_empty), color = MutedFrostText, modifier = Modifier.padding(24.dp))
                    }
                } else {
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        val endContentPad = if (indexLetters.isNotEmpty()) 34.dp else 16.dp
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = endContentPad, top = 4.dp, bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (showProtocolSection) {
                                item(key = "volna_protocol_featured") {
                                    VolnaNativeProtocolCatalogSection(
                                        plugins = filteredProtocolPlugins,
                                        previewCards = protocolPreviewCards,
                                        activeDeckSlots = waveState.topWidgetDeck,
                                        accent = accent,
                                        primaryText = primaryText,
                                        showEmptyExplanation = false,
                                        onPickProtocol = { grantKey, cardId ->
                                            onPickProtocolWidget?.invoke(grantKey, cardId)
                                        },
                                    )
                                }
                            }
                            items(groupedApps, key = { it.packageName }) { group ->
                                val isExpanded = autoExpandAllInView || group.packageName in manuallyExpandedPkgs
                                WidgetAppAccordionCard(
                                    group = group,
                                    appIcon = appIcons[group.packageName],
                                    expanded = isExpanded,
                                    accent = accent,
                                    primaryText = primaryText,
                                    onToggleExpand = {
                                        HapticsEngine.stage1Snap(context)
                                        focusManager.clearFocus()
                                        if (autoExpandAllInView && expandAllOverride) {
                                            expandAllOverride = false
                                            manuallyExpandedPkgs = groupedApps.map { it.packageName }.toSet() - group.packageName
                                        } else {
                                            manuallyExpandedPkgs = if (group.packageName in manuallyExpandedPkgs) {
                                                manuallyExpandedPkgs - group.packageName
                                            } else {
                                                manuallyExpandedPkgs + group.packageName
                                            }
                                        }
                                    },
                                    onPickWidget = { chosen ->
                                        HapticsEngine.stage1Snap(context)
                                        onPick(chosen.payload)
                                    },
                                )
                            }
                        }

                        // Right-Edge A–Z Thumb Quick-Jump Strip
                        if (indexLetters.isNotEmpty()) {
                            var railHeightPx by remember { mutableFloatStateOf(1f) }
                            var lastLetterIdx by remember { mutableStateOf(-1) }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceEvenly,
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .fillMaxHeight()
                                    .padding(vertical = 12.dp, horizontal = 3.dp)
                                    .width(24.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.04f))
                                    .onSizeChanged { railHeightPx = it.height.toFloat().coerceAtLeast(1f) }
                                    .pointerInput(indexLetters) {
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            fun jumpToY(y: Float) {
                                                val ratio = (y / railHeightPx).coerceIn(0f, 0.999f)
                                                val lIdx = (ratio * indexLetters.size).toInt().coerceIn(0, indexLetters.lastIndex)
                                                if (lIdx != lastLetterIdx) {
                                                    lastLetterIdx = lIdx
                                                    HapticsEngine.alphabetTick(context, lIdx)
                                                    val targetItemIndex = indexLetters[lIdx].second
                                                    scope.launch { listState.scrollToItem(targetItemIndex) }
                                                }
                                            }
                                            jumpToY(down.position.y)
                                            while (true) {
                                                val ev = awaitPointerEvent()
                                                val ptr = ev.changes.firstOrNull { it.id == down.id } ?: break
                                                if (!ptr.pressed) break
                                                ptr.consume()
                                                jumpToY(ptr.position.y)
                                            }
                                            lastLetterIdx = -1
                                        }
                                    },
                            ) {
                                indexLetters.forEach { (letter, _) ->
                                    Text(
                                        text = letter,
                                        color = MutedFrostText,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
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

@Composable
private fun WidgetAppAccordionCard(
    group: WidgetAppGroup<AppWidgetProviderInfo>,
    appIcon: ImageBitmap?,
    expanded: Boolean,
    accent: Color,
    primaryText: Color,
    onToggleExpand: () -> Unit,
    onPickWidget: (WidgetCatalogItem<AppWidgetProviderInfo>) -> Unit,
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 90f else 0f,
        animationSpec = waveSpring(),
        label = "widgetAppChevron",
    )
    val cardShape = RoundedCornerShape(20.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .specularGlass(
                shape = cardShape,
                accentTint = accent,
                fillAlpha = if (expanded) 0.74f else 0.56f,
                cornerRadiusDp = 20.dp,
            )
            .testTag("widget-group-${group.packageName}"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpand)
                .padding(horizontal = 14.dp, vertical = 11.dp),
        ) {
            if (appIcon != null) {
                Image(
                    bitmap = appIcon,
                    contentDescription = group.appLabel,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp)),
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.22f)),
                ) {
                    Text(
                        text = group.appLabel.take(1).uppercase(),
                        color = accent,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Column(Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = group.appLabel,
                        color = primaryText,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (group.isFavoriteOrRecentApp) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(accent),
                        )
                    }
                }
                if (!expanded) {
                    val previewSummary = remember(group.widgets) {
                        group.widgets.take(3).joinToString(" · ") { it.widgetLabel }
                    }
                    Text(
                        text = previewSummary,
                        color = MutedFrostText,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(accent.copy(alpha = if (expanded) 0.28f else 0.16f))
                    .padding(horizontal = 9.dp, vertical = 3.dp),
            ) {
                Text(
                    text = group.widgets.size.toString(),
                    color = if (expanded) primaryText else accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Box(
                modifier = Modifier.graphicsLayer { rotationZ = chevronRotation },
                contentAlignment = Alignment.Center,
            ) {
                ChevronRightGlyph(size = 13.dp, color = MutedFrostText)
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(waveSpring()) + expandVertically(waveSpring()),
            exit = fadeOut(waveSpring()) + shrinkVertically(waveSpring()),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                group.widgets.forEach { item ->
                    FramedWidgetChoiceCard(
                        item = item,
                        fallbackAppIcon = appIcon,
                        accent = accent,
                        primaryText = primaryText,
                        onClick = { onPickWidget(item) },
                    )
                }
            }
        }
    }
}

@Composable
private fun FramedWidgetChoiceCard(
    item: WidgetCatalogItem<AppWidgetProviderInfo>,
    fallbackAppIcon: ImageBitmap?,
    accent: Color,
    primaryText: Color,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val info = item.payload

    val layoutPreview = remember(info.provider) { inflatePreview(context, info) }
    var bitmapPreview by remember(info.provider) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(info.provider) {
        if (layoutPreview != null || info.previewImage == 0) return@LaunchedEffect
        bitmapPreview = withContext(Dispatchers.Default) {
            runCatching {
                val drawable = info.loadPreviewImage(context, 0) ?: return@runCatching null
                val maxPx = (240 * density).toInt()
                val w = drawable.intrinsicWidth.takeIf { it > 0 } ?: maxPx
                val h = drawable.intrinsicHeight.takeIf { it > 0 } ?: maxPx
                val scale = minOf(1f, maxPx.toFloat() / maxOf(w, h))
                drawable.toBitmap(
                    (w * scale).toInt().coerceAtLeast(1),
                    (h * scale).toInt().coerceAtLeast(1),
                ).asImageBitmap()
            }.getOrNull()
        }
    }

    val innerShape = RoundedCornerShape(16.dp)
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(innerShape)
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, Color.White.copy(alpha = 0.09f), innerShape)
            .clickable(onClickLabel = stringResource(R.string.add_named, item.widgetLabel), onClick = onClick)
            .padding(11.dp)
            .testTag("widget-choice-${item.id}"),
    ) {
        // Metadata + "+ Добавить" button
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = item.widgetLabel,
                    color = primaryText,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = item.sizeLabel,
                        color = accent,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    if (item.isResizable) {
                        Text(
                            text = "·  " + stringResource(R.string.widget_resizable_badge),
                            color = MutedFrostText,
                            fontSize = 11.5.sp,
                        )
                    }
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.22f))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Text(
                    text = "+ " + stringResource(R.string.widget_add_btn),
                    color = primaryText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        if (item.description.isNotBlank()) {
            Text(
                text = item.description,
                color = MutedFrostText,
                fontSize = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Framed Visual Preview Stage
        val stageShape = RoundedCornerShape(13.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(114.dp)
                .clip(stageShape)
                .background(Color.Black.copy(alpha = 0.30f))
                .border(1.dp, Color.White.copy(alpha = 0.06f), stageShape)
                .padding(8.dp)
                .clipToBounds(),
            contentAlignment = Alignment.Center,
        ) {
            when {
                layoutPreview != null -> {
                    LayoutPreview(info, layoutPreview, 98.dp)
                    Box(
                        Modifier
                            .matchParentSize()
                            .clickable(onClickLabel = stringResource(R.string.add_named, item.widgetLabel), onClick = onClick),
                    )
                }
                bitmapPreview != null -> {
                    Image(
                        bitmap = bitmapPreview!!,
                        contentDescription = item.widgetLabel,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit,
                    )
                }
                else -> {
                    // Clean schematic card fallback when an Android widget supplies no preview image/layout
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, accent.copy(alpha = 0.30f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        if (fallbackAppIcon != null) {
                            Image(
                                bitmap = fallbackAppIcon,
                                contentDescription = null,
                                modifier = Modifier.size(28.dp).clip(RoundedCornerShape(7.dp)),
                            )
                        } else {
                            WidgetMiniGlyph(size = 20.dp, color = accent)
                        }
                        Column {
                            Text(
                                text = item.widgetLabel,
                                color = primaryText,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = item.sizeLabel,
                                color = MutedFrostText,
                                fontSize = 11.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Accented Hero Section inside [WidgetPicker] highlighting installed `VolnaPluginContract v1`
 * native widgets (`Zapomin.ai`, etc.) that seamlessly match Volna Launcher's Specular Glass,
 * typography, dual-theme palette, and 120Hz frame budget.
 */
@Composable
private fun VolnaNativeProtocolCatalogSection(
    plugins: List<DiscoveredVolnaPlugin>,
    previewCards: Map<String, List<VolnaPluginCard>>,
    activeDeckSlots: List<studio.alot.volna.launcher.core.DeckWidgetSlot>,
    accent: Color,
    primaryText: Color,
    showEmptyExplanation: Boolean,
    onPickProtocol: (grantKey: String, cardId: String) -> Unit,
) {
    val outerShape = RoundedCornerShape(22.dp)
    val rimBrush = Brush.linearGradient(
        colors = listOf(accent, accent.copy(alpha = 0.35f), accent.copy(alpha = 0.80f)),
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .specularGlass(outerShape, accentTint = accent, fillAlpha = 0.72f, cornerRadiusDp = 22.dp)
            .border(width = 1.4.dp, brush = rimBrush, shape = outerShape)
            .padding(14.dp)
            .testTag("volna-native-widgets-section"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SparkleAiGlyph(size = 16.dp, color = accent)
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.volna_native_section_title),
                    color = primaryText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.volna_native_section_sub),
                    color = MutedFrostText,
                    fontSize = 12.sp,
                    lineHeight = 16.5.sp,
                )
            }
        }

        if (plugins.isEmpty() && showEmptyExplanation) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.10f))
                    .border(0.8.dp, accent.copy(alpha = 0.26f), RoundedCornerShape(14.dp))
                    .padding(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.volna_native_empty_info),
                    color = primaryText.copy(alpha = 0.90f),
                    fontSize = 12.8.sp,
                    lineHeight = 18.5.sp,
                )
            }
        }

        plugins.forEach { plugin ->
            val cards = previewCards[plugin.grantKey].orEmpty()
            val choices: List<Pair<String, VolnaPluginCard?>> = if (cards.isEmpty()) {
                listOf("" to null)
            } else if (cards.size == 1) {
                listOf(cards[0].id to cards[0])
            } else {
                listOf("" to cards.first()) + cards.map { it.id to it }
            }

            choices.forEach { (cardId, sampleCard) ->
                val alreadyOnScreen = activeDeckSlots.any {
                    it.pluginGrantKey == plugin.grantKey && (it.pluginCardId == cardId || it.pluginCardId.isEmpty() || cardId.isEmpty())
                }
                val choiceTitle = when {
                    cardId.isEmpty() && cards.size > 1 -> "${plugin.displayTitle} · ${stringResource(R.string.volna_native_auto_feed_title)}"
                    sampleCard != null -> "${plugin.displayTitle} · ${sampleCard.title}"
                    else -> plugin.displayTitle
                }
                val choiceSummary = sampleCard?.subtitle?.takeIf { it.isNotBlank() }
                    ?: plugin.summary.ifBlank { stringResource(R.string.volna_native_compat_badge) }

                Column(
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(accent.copy(alpha = 0.09f))
                        .border(1.dp, accent.copy(alpha = 0.34f), RoundedCornerShape(16.dp))
                        .clickable { onPickProtocol(plugin.grantKey, cardId) }
                        .padding(12.dp)
                        .testTag("volna-protocol-choice-${plugin.packageName}-$cardId"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (plugin.appIcon != null) {
                            Image(
                                bitmap = plugin.appIcon,
                                contentDescription = plugin.displayTitle,
                                modifier = Modifier.size(34.dp).clip(RoundedCornerShape(9.dp)),
                            )
                        } else {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(accent.copy(alpha = 0.20f)),
                            ) {
                                SparkleAiGlyph(size = 16.dp, color = accent)
                            }
                        }

                        Column(Modifier.weight(1f)) {
                            Text(
                                text = choiceTitle,
                                color = primaryText,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = stringResource(R.string.volna_native_compat_badge),
                                color = accent,
                                fontSize = 11.2.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (alreadyOnScreen) primaryText.copy(alpha = 0.10f) else accent.copy(alpha = 0.28f))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = if (alreadyOnScreen) {
                                    stringResource(R.string.volna_native_already_added)
                                } else {
                                    "+ " + stringResource(R.string.widget_add_btn)
                                },
                                color = if (alreadyOnScreen) accent else primaryText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    if (sampleCard != null) {
                        // Live miniature Specular Glass preview of the actual protocol card!
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.Black.copy(alpha = 0.18f))
                                .padding(6.dp),
                        ) {
                            VolnaChameleonCardView(
                                hosted = HostedPluginCard(
                                    grantKey = plugin.grantKey,
                                    pluginTitle = plugin.displayTitle,
                                    packageName = plugin.packageName,
                                    authority = plugin.authority,
                                    pluginIcon = plugin.appIcon,
                                    card = sampleCard,
                                ),
                                defaultAccent = accent,
                                maxBlocks = 2,
                                interactive = false,
                            )
                        }
                    } else if (choiceSummary.isNotBlank()) {
                        Text(
                            text = choiceSummary,
                            color = MutedFrostText,
                            fontSize = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

private fun inflatePreview(context: android.content.Context, info: AppWidgetProviderInfo): android.view.View? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || info.previewLayout == 0 || info.previewImage != 0) return null
    val themed = ContextThemeWrapper(context, android.R.style.Theme_DeviceDefault)
    return runCatching { RemoteViews(info.provider.packageName, info.previewLayout).apply(themed, FrameLayout(themed)) }
        .onFailure { Log.w("AndroidWidget", "No preview layout for ${info.provider}: ${it.message}") }
        .getOrNull()
}

@Composable
private fun LayoutPreview(info: AppWidgetProviderInfo, view: android.view.View, box: Dp) {
    val density = LocalDensity.current.density
    val (w, h) = AppWidgets.naturalSizeDp(info, density)
    val scale = minOf(1f, (box.value * 2.4f) / w.coerceAtLeast(1), box.value / h.coerceAtLeast(1))
    AndroidView(
        factory = { ctx -> FrameLayout(ctx).apply { (view.parent as? android.view.ViewGroup)?.removeView(view); addView(view) } },
        modifier = Modifier.requiredSize(w.dp, h.dp).graphicsLayer { scaleX = scale; scaleY = scale },
    )
}
