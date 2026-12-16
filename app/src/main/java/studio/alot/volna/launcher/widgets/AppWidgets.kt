package studio.alot.volna.launcher.widgets

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.pm.ApplicationInfo
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.SystemClock
import android.util.Log
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ViewConfiguration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import studio.alot.volna.launcher.core.LauncherNotificationHub
import studio.alot.volna.launcher.home.wave.VolnaPullGestureGuard
import java.io.File
import kotlin.math.abs

/**
 * Holds singleton-backed state for an in-flight Home Widget Deck addition (`ACTION_APPWIDGET_BIND`
 * and/or `ACTION_APPWIDGET_CONFIGURE`) so recompositions or pager layout changes never drop the
 * newly selected widget or leave an empty placeholder slot behind.
 */
data class PendingDeckBindRequest(
    val slotId: String,
    val appWidgetId: Int,
    val info: AppWidgetProviderInfo,
    val snappedHeightDp: Int,
    val onCommitted: (slotId: String, heightDp: Int) -> Unit,
)

/**
 * Hosts Android's own home screen widgets for:
 * 1. `launcher.json` `android_widget` slots (`slot0`, `slot1`, ...)
 * 2. Top Multi-Widget Deck slots (`deck_*`, up to 6 swipeable/stacked widgets)
 * 3. Per-App & Per-Folder Floating Pop-up Widgets (`popup_*`)
 */
object AppWidgets {
    private const val HOST_ID = 0x4C41
    private const val PREFS = "app_widgets"
    const val REQUEST_CONFIGURE = 0x4C42

    private var host: LauncherWidgetHost? = null
    private val _changes = MutableStateFlow(0)

    /** Changes whenever a slot gets, loses or changes its widget, so the home screen reads them again. */
    val changes: StateFlow<Int> = _changes

    private data class PendingConfigureEntry(
        val slot: String,
        val id: Int,
        val spec: String,
        val onConfigured: ((slotId: String, appWidgetId: Int) -> Unit)?,
    )

    private var pendingConfigure: PendingConfigureEntry? = null

    @Volatile
    var pendingDeckBind: PendingDeckBindRequest? = null

    fun pendingSlotId(): String? = pendingConfigure?.slot ?: pendingDeckBind?.slotId

    fun host(context: Context): AppWidgetHost =
        host ?: LauncherWidgetHost(context.applicationContext, HOST_ID).also { host = it }

    fun manager(context: Context): AppWidgetManager = AppWidgetManager.getInstance(context)

    /** A widget in a slot: its id with Android, and what it is. */
    data class Bound(val id: Int, val info: AppWidgetProviderInfo)

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun bound(context: Context, slot: String, spec: String = ""): Bound? {
        val saved = prefs(context).getString(slot, null) ?: return null
        val id = saved.substringBefore('|').toIntOrNull()
        val savedSpec = saved.substringAfter('|', "")
        val info = id?.let { manager(context).getAppWidgetInfo(it) }
        if (id == null || info == null || (spec.isNotEmpty() && savedSpec != spec)) {
            clear(context, slot, notify = false)
            return null
        }
        return Bound(id, info)
    }

    fun hasBoundWidget(context: Context, slot: String): Boolean = bound(context, slot) != null

    fun save(context: Context, slot: String, id: Int, spec: String = "") {
        val previous = prefs(context).getString(slot, null)?.substringBefore('|')?.toIntOrNull()
        if (previous != null && previous != id) host(context).deleteAppWidgetId(previous)
        prefs(context).edit().putString(slot, "$id|$spec").apply()
        _changes.value++
    }

    fun clear(context: Context, slot: String, notify: Boolean = true) {
        val saved = prefs(context).getString(slot, null) ?: return
        saved.substringBefore('|').toIntOrNull()?.let { host(context).deleteAppWidgetId(it) }
        prefs(context).edit().remove(slot).apply()
        if (notify) _changes.value++
    }

    /**
     * Frees excess `slot<N>` widgets of `launcher.json`, while preserving active `deck_*` and `popup_*`
     * bindings managed by [studio.alot.volna.launcher.core.WaveLauncherState].
     */
    fun cleanUp(context: Context, slotCount: Int, activeWaveSlots: Set<String> = emptySet()) {
        val prefs = prefs(context)
        prefs.all.keys.toList().forEach { key ->
            when {
                key.startsWith("slot") -> {
                    val idx = key.removePrefix("slot").toIntOrNull() ?: Int.MAX_VALUE
                    if (idx >= slotCount) clear(context, key)
                }
                (key.startsWith("deck_") || key.startsWith("popup_")) && activeWaveSlots.isNotEmpty() -> {
                    if (key !in activeWaveSlots) clear(context, key)
                }
            }
        }
        val inUse = prefs.all.values.mapNotNull { (it as? String)?.substringBefore('|')?.toIntOrNull() }.toSet()
        val host = host(context)
        runCatching {
            host.appWidgetIds.filterNot { it in inUse }.forEach { host.deleteAppWidgetId(it) }
        }
    }

    fun resolveApplicationInfo(context: Context, info: AppWidgetProviderInfo): ApplicationInfo? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            info.activityInfo?.applicationInfo?.let { return it }
        }
        return runCatching { context.packageManager.getApplicationInfo(info.provider.packageName, 0) }.getOrNull()
    }

    fun resolveAppLabel(context: Context, info: AppWidgetProviderInfo): String {
        val pm = context.packageManager
        val appInfo = resolveApplicationInfo(context, info)
        if (appInfo != null) {
            runCatching { pm.getApplicationLabel(appInfo).toString().trim() }
                .getOrNull()
                ?.takeIf { it.isNotEmpty() }
                ?.let { return it }
        }
        return appLabel(context, info.provider.packageName)
    }

    fun resolveAppIconDrawable(context: Context, info: AppWidgetProviderInfo): Drawable? {
        val pm = context.packageManager
        val appInfo = resolveApplicationInfo(context, info)
        if (appInfo != null) {
            runCatching { appInfo.loadIcon(pm) }.getOrNull()?.let { return it }
        }
        return runCatching { pm.getApplicationIcon(info.provider.packageName) }.getOrNull()
            ?: runCatching { info.loadIcon(context, 0) }.getOrNull()
    }

    fun providers(context: Context): List<AppWidgetProviderInfo> {
        val pm = context.packageManager
        val raw = manager(context).installedProviders
        val appLabelCache = HashMap<String, String>(raw.size)
        val widgetLabelCache = HashMap<ComponentName, String>(raw.size)
        for (p in raw) {
            val pkg = p.provider.packageName
            if (pkg !in appLabelCache) {
                appLabelCache[pkg] = resolveAppLabel(context, p).lowercase()
            }
            widgetLabelCache[p.provider] = runCatching { p.loadLabel(pm)?.toString().orEmpty().lowercase() }.getOrDefault("")
        }
        return raw.sortedWith(
            compareBy(
                { appLabelCache[it.provider.packageName].orEmpty() },
                { widgetLabelCache[it.provider].orEmpty() },
            ),
        )
    }

    fun appLabel(context: Context, packageName: String): String = runCatching {
        context.packageManager.run { getApplicationLabel(getApplicationInfo(packageName, 0)).toString() }
    }.getOrDefault(packageName)

    fun matching(context: Context, spec: String): List<AppWidgetProviderInfo> {
        val all = manager(context).installedProviders
        if ('/' in spec) {
            val component = ComponentName.unflattenFromString(spec) ?: return emptyList()
            return all.filter { it.provider == component }
        }
        return all.filter { it.provider.packageName == spec }
    }

    fun startConfigure(
        activity: Activity,
        slot: String,
        id: Int,
        spec: String,
        info: AppWidgetProviderInfo,
        onConfigured: ((slotId: String, appWidgetId: Int) -> Unit)? = null,
    ): Boolean {
        if (info.configure == null) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL != 0
        ) {
            return false
        }
        pendingConfigure = PendingConfigureEntry(slot, id, spec, onConfigured)
        // Crucial on Android 14–16 (`targetSdk = 36`): pass BAL `ActivityOptions` so Android allows
        // starting the third-party widget provider's configuration `IntentSender`!
        val balOptions = LauncherNotificationHub.buildNotificationClickOptionsBundle()
        return try {
            host(activity).startAppWidgetConfigureActivityForResult(activity, id, 0, REQUEST_CONFIGURE, balOptions)
            true
        } catch (e: ActivityNotFoundException) {
            Log.w("AppWidgets", "Can't open the setup of ${info.provider}", e)
            pendingConfigure = null
            false
        } catch (e: SecurityException) {
            Log.w("AppWidgets", "Can't open the setup of ${info.provider}", e)
            pendingConfigure = null
            false
        } catch (e: Exception) {
            Log.w("AppWidgets", "Configure launch failed for ${info.provider}, binding directly", e)
            pendingConfigure = null
            false
        }
    }

    fun onActivityResult(context: Context, requestCode: Int, resultCode: Int) {
        if (requestCode != REQUEST_CONFIGURE) return
        val entry = pendingConfigure ?: return
        pendingConfigure = null
        if (resultCode == Activity.RESULT_OK) {
            save(context, entry.slot, entry.id, entry.spec)
            entry.onConfigured?.invoke(entry.slot, entry.id)
        } else {
            host(context).deleteAppWidgetId(entry.id)
        }
    }

    private var isListening = false

    fun startListening(context: Context) {
        val started = runCatching { host(context).startListening(); true }
            .onFailure { Log.w("AppWidgets", "Can't start widgets", it) }
            .getOrDefault(false)
        if (!isListening && started) {
            isListening = true
            if (_changes.value == 0) _changes.value = 1
        }
    }

    fun stopListening(context: Context) {
        isListening = false
        runCatching { host(context).stopListening() }
    }

    fun naturalSizeDp(info: AppWidgetProviderInfo, density: Float): Pair<Int, Int> {
        val cells = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) info.targetCellWidth to info.targetCellHeight else 0 to 0
        val minW = (info.minWidth / density).toInt()
        val minH = (info.minHeight / density).toInt()
        val w = when { minW > 0 -> minW; cells.first > 0 -> cells.first * 80; else -> 160 }
        val h = when { minH > 0 -> minH; cells.second > 0 -> cells.second * 90; else -> 120 }
        return w to h
    }

    fun snappedDeckHeightDp(info: AppWidgetProviderInfo, density: Float): Int {
        val naturalH = naturalSizeDp(info, density).second.coerceIn(88, 420)
        return ((naturalH + 4) / 8) * 8
    }

    /**
     * Resolves natural `(colSpan, rowSpan)` for a newly placed Android `AppWidget` on a 2D grid
     * (`1..gridColumns` × `1..maxRows`), honoring Android 12+ `targetCellWidth`/`targetCellHeight`
     * with clean `minWidth`/`minHeight` fallback.
     */
    fun naturalGridSpans(
        info: AppWidgetProviderInfo,
        density: Float,
        gridColumns: Int,
        maxRows: Int = 5,
    ): Pair<Int, Int> {
        val safeCols = gridColumns.coerceAtLeast(1)
        val safeRows = maxRows.coerceAtLeast(1)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && info.targetCellWidth > 0 && info.targetCellHeight > 0) {
            return info.targetCellWidth.coerceIn(1, safeCols) to info.targetCellHeight.coerceIn(1, safeRows)
        }
        val (natW, natH) = naturalSizeDp(info, density)
        val estCols = ((natW + 38) / 82).coerceIn(1, safeCols)
        val estRows = ((natH + 40) / 88).coerceIn(1, safeRows)
        return estCols to estRows
    }

    fun sizeLabel(info: AppWidgetProviderInfo, density: Float): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && info.targetCellWidth > 0 && info.targetCellHeight > 0) {
            return "${info.targetCellWidth} × ${info.targetCellHeight}"
        }
        val (w, h) = naturalSizeDp(info, density)
        return "$w × $h dp"
    }

    fun writeListForTools(context: Context) {
        val pm = context.packageManager
        File(context.filesDir, "widgets.tsv").writeText(
            providers(context).joinToString("") {
                val size = sizeLabel(it, context.resources.displayMetrics.density)
                "${resolveAppLabel(context, it)}\t${it.loadLabel(pm)}\t${it.provider.flattenToShortString()}\t$size\n"
            },
        )
    }
}

private class LauncherWidgetHost(context: Context, id: Int) : AppWidgetHost(context, id) {
    override fun onCreateView(context: Context, appWidgetId: Int, appWidget: AppWidgetProviderInfo?): AppWidgetHostView =
        LongPressWidgetView(context)
}

class LongPressWidgetView(context: Context) : AppWidgetHostView(context) {
    var onLongPress: (() -> Unit)? = null
    private val cornerRadiusPx = 22f * context.resources.displayMetrics.density

    init {
        setPadding(0, 0, 0, 0)
        outlineProvider = object : android.view.ViewOutlineProvider() {
            override fun getOutline(view: android.view.View, outline: android.graphics.Outline) {
                outline.setRoundRect(0, 0, view.width.coerceAtLeast(1), view.height.coerceAtLeast(1), cornerRadiusPx)
            }
        }
        clipToOutline = true
    }

    override fun setAppWidget(appWidgetId: Int, info: AppWidgetProviderInfo?) {
        super.setAppWidget(appWidgetId, info)
        setPadding(0, 0, 0, 0)
    }

    override fun updateAppWidget(remoteViews: android.widget.RemoteViews?) {
        super.updateAppWidget(remoteViews)
        setPadding(0, 0, 0, 0)
    }
    private val slop = ViewConfiguration.get(context).scaledTouchSlop * 0.65f
    private var downX = 0f
    private var downY = 0f
    private var downRawX = 0f
    private var downRawY = 0f
    private var posted = false
    private var fired = false
    private val hold = Runnable {
        posted = false
        if (VolnaPullGestureGuard.isSuppressed()) return@Runnable
        fired = true
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        onLongPress?.invoke()
    }

    private fun movedPastSlop(ev: MotionEvent): Boolean =
        abs(ev.x - downX) > slop ||
            abs(ev.y - downY) > slop ||
            abs(ev.rawX - downRawX) > slop ||
            abs(ev.rawY - downRawY) > slop ||
            VolnaPullGestureGuard.isSuppressed()

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                cancel()
                downX = ev.x
                downY = ev.y
                downRawX = ev.rawX
                downRawY = ev.rawY
                fired = false
                if (onLongPress != null && !VolnaPullGestureGuard.isSuppressed()) {
                    posted = true
                    postDelayed(hold, ViewConfiguration.getLongPressTimeout().toLong())
                }
            }
            MotionEvent.ACTION_MOVE -> if (posted && movedPastSlop(ev)) cancel()
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_POINTER_DOWN -> cancel()
        }
        return fired || super.onInterceptTouchEvent(ev)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_MOVE -> if (posted && movedPastSlop(event)) cancel()
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_POINTER_DOWN -> cancel()
        }
        val superHandled = super.onTouchEvent(event)
        // Crucial: return true on ACTION_DOWN when listening for long-press so Android/Compose
        // ALWAYS delivers subsequent ACTION_MOVE / ACTION_UP / ACTION_CANCEL instead of orphaning `hold`!
        return fired || superHandled || (event.actionMasked == MotionEvent.ACTION_DOWN && onLongPress != null)
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        if (!hasWindowFocus) cancel()
    }

    override fun onDetachedFromWindow() {
        cancel()
        super.onDetachedFromWindow()
    }

    private fun cancel() {
        if (posted) {
            removeCallbacks(hold)
            posted = false
        }
    }
}
