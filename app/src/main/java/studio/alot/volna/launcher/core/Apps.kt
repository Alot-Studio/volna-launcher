package studio.alot.volna.launcher.core

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import studio.alot.volna.launcher.theme.LocalIsDarkTheme
import studio.alot.volna.launcher.theme.VOLNA_GLASS_ICON_PACK_ID
import studio.alot.volna.launcher.theme.VOLNA_SYSTEM_ICON_OVERRIDE_ID
import studio.alot.volna.launcher.theme.VolnaGlassIconSynthesizer
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

/** One icon in the launcher. Includes cached install timestamp so "Freshly Installed" is O(1) instant. */
@Immutable
data class AppEntry(
    val label: String,
    val packageName: String,
    val key: String,
    val info: LauncherActivityInfo,
    val firstInstallTimeMs: Long = 0L,
) {
    val user: UserHandle get() = info.user
    val isSystem: Boolean get() = info.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM != 0
    val isUpdatedSystem: Boolean get() = info.applicationInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP != 0
    val category: Int get() = info.applicationInfo.category
}

/** Process-wide warm cache of installed apps so cold recompositions / returns render in 0ms. */
object AppCatalogMemoryCache {
    @Volatile
    var latest: List<AppEntry> = emptyList()
        internal set
}

private fun loadApps(context: Context): List<AppEntry> {
    val launcherApps = context.getSystemService(LauncherApps::class.java)
    val installTimes = HashMap<String, Long>()
    val loaded = launcherApps.profiles
        .flatMap { user -> launcherApps.getActivityList(null, user) }
        .filter { it.applicationInfo.packageName != context.packageName }
        .map { info ->
            val pkg = info.applicationInfo.packageName
            // Fast filesystem mtime avoids 200 sequential PackageManager Binder IPCs on cold boot!
            val installedAt = installTimes.getOrPut(pkg) {
                runCatching { File(info.applicationInfo.sourceDir).lastModified() }.getOrDefault(0L)
            }
            AppEntry(
                label = info.label.toString(),
                packageName = pkg,
                key = "${info.componentName.flattenToString()}#${info.user.hashCode()}",
                info = info,
                firstInstallTimeMs = installedAt,
            )
        }
        .sortedBy { it.label.lowercase() }
    AppCatalogMemoryCache.latest = loaded
    return loaded
}

/** The apps now, and again whenever one is installed, removed or changed. */
fun observeApps(context: Context): Flow<List<AppEntry>> = callbackFlow {
    val launcherApps = context.getSystemService(LauncherApps::class.java)
    AppCatalogMemoryCache.latest.takeIf { it.isNotEmpty() }?.let { trySend(it) }

    fun reload() {
        IconCache.clear()
        IconPack.forget()
        IconPackManager.clearCache(context)
        launch { send(loadApps(context)) }
    }
    val callback = object : LauncherApps.Callback() {
        override fun onPackageAdded(packageName: String, user: UserHandle) = reload()
        override fun onPackageRemoved(packageName: String, user: UserHandle) = reload()
        override fun onPackageChanged(packageName: String, user: UserHandle) = reload()
        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = reload()
        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = reload()
    }
    send(loadApps(context))
    launcherApps.registerCallback(callback, Handler(Looper.getMainLooper()))
    awaitClose { launcherApps.unregisterCallback(callback) }
}.flowOn(Dispatchers.Default)

internal object IconCache {
    // 1024 entries holds Home + Search (40dp) + Discovery (36dp) + Shortcuts (24dp) without eviction thrash!
    private val icons = LruCache<String, ImageBitmap>(1536)
    operator fun get(key: String): ImageBitmap? = icons.get(key)
    operator fun set(key: String, icon: ImageBitmap) { icons.put(key, icon) }
    fun clear() = icons.evictAll()
}

private fun buildIconCacheKey(
    app: AppEntry,
    sizePx: Int,
    fullBleed: Boolean,
    effectivePack: String,
    overrideSpec: IconOverrideSpec?,
    dayOfMonth: Int,
    accentArgb: Int,
    isDark: Boolean,
): String {
    val overrideKey = overrideSpec?.let { "${it.packPackage}:${it.drawableName}" }.orEmpty()
    val usesVolnaGlass = overrideSpec?.packPackage == VOLNA_GLASS_ICON_PACK_ID ||
        (overrideSpec == null && effectivePack == VOLNA_GLASS_ICON_PACK_ID)
    val glassThemeSalt = if (usesVolnaGlass) {
        ":g_${accentArgb.toUInt().toString(16)}_${if (isDark) 1 else 0}"
    } else {
        ""
    }
    return "v6:${app.key}@$sizePx/$fullBleed/$effectivePack/$overrideKey/$dayOfMonth$glassThemeSalt"
}

/**
 * Resolves the raw unmasked `AdaptiveIconDrawable` directly from APK resources whenever OEM ROMs
 * (e.g. Xiaomi HyperOS / MIUI `IconCustomizer`) flatten `LauncherActivityInfo.getIcon` into a padded squircle bitmap.
 * Supports `<activity-alias>` launcher components (such as `ЯндексGo`) via `queryIntentActivities` without throwing
 * `NameNotFoundException`.
 */
private fun loadRawUnmaskedAppDrawable(context: Context, app: AppEntry, densityDpi: Int): Drawable {
    val launcherIcon = app.info.getIcon(densityDpi)
    if (launcherIcon is AdaptiveIconDrawable) return launcherIcon
    val rawAdaptive = runCatching {
        val pm = context.packageManager
        val resolvedAliasOrActResId = runCatching {
            pm.getActivityInfo(app.info.componentName, 0).icon
        }.getOrElse {
            val probeIntent = Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setComponent(app.info.componentName)
            pm.queryIntentActivities(probeIntent, 0).firstOrNull()?.iconResource ?: 0
        }
        val resId = if (resolvedAliasOrActResId != 0) resolvedAliasOrActResId else app.info.applicationInfo.icon
        if (resId != 0) {
            pm.getResourcesForApplication(app.info.applicationInfo)
                .getDrawableForDensity(resId, densityDpi, null)
        } else {
            null
        }
    }.getOrNull()
    return if (rawAdaptive is AdaptiveIconDrawable) rawAdaptive else launcherIcon
}

/**
 * Loads the canonical `<application android:icon>` drawable (the clean non-seasonal icon shown in Android Settings ->
 * "О приложении", e.g. `Яндекс Go` clean yellow "Go" when a seasonal winter `<activity-alias>` puts snow in `<foreground>`).
 */
private fun loadCanonicalApplicationDrawable(context: Context, app: AppEntry, densityDpi: Int): Drawable? = runCatching {
    val pm = context.packageManager
    val appIconRes = app.info.applicationInfo.icon
    if (appIconRes == 0) return@runCatching null
    val actIconRes = runCatching {
        pm.getActivityInfo(app.info.componentName, 0).icon
    }.getOrElse {
        val probeIntent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setComponent(app.info.componentName)
        pm.queryIntentActivities(probeIntent, 0).firstOrNull()?.iconResource ?: 0
    }
    if (actIconRes != 0 && actIconRes == appIconRes) return@runCatching null
    pm.getResourcesForApplication(app.info.applicationInfo)
        .getDrawableForDensity(appIconRes, densityDpi, null)
}.getOrNull()

private fun synthesizeBadgedVolnaGlassIcon(
    context: Context,
    app: AppEntry,
    sizePx: Int,
    accent: Color,
    isDark: Boolean,
): Bitmap {
    val densityDpi = context.resources.displayMetrics.densityDpi
    val glass = VolnaGlassIconSynthesizer.synthesizeIcon(
        drawable = loadRawUnmaskedAppDrawable(context, app, densityDpi),
        sizePx = sizePx,
        accent = accent,
        isDark = isDark,
        resources = context.resources,
        fallbackCanonicalDrawable = { loadCanonicalApplicationDrawable(context, app, densityDpi) },
    )
    return if (app.user == android.os.Process.myUserHandle()) {
        glass
    } else {
        context.packageManager
            .getUserBadgedIcon(BitmapDrawable(context.resources, glass), app.user)
            .toBitmap(sizePx, sizePx)
    }
}

private fun renderAndCacheAppIcon(
    context: Context,
    app: AppEntry,
    sizePx: Int,
    fullBleed: Boolean,
    effectivePack: String,
    overrideSpec: IconOverrideSpec?,
    dayOfMonth: Int,
    cacheKey: String,
    accent: Color,
    isDark: Boolean,
): ImageBitmap {
    IconCache[cacheKey]?.let { return it }
    val bitmap = when {
        overrideSpec?.packPackage == VOLNA_SYSTEM_ICON_OVERRIDE_ID -> {
            defaultSystemIconBitmap(context, app, sizePx, fullBleed)
        }
        overrideSpec?.packPackage == VOLNA_GLASS_ICON_PACK_ID -> {
            IconPackManager.readOrBuildDiskCached(context, cacheKey) {
                synthesizeBadgedVolnaGlassIcon(context, app, sizePx, accent, isDark)
            }
        }
        overrideSpec != null -> {
            IconPackManager.readOrBuildDiskCached(context, cacheKey) {
                val raw = IconPackManager.loadOverrideBitmap(context, overrideSpec, sizePx)
                if (raw != null) {
                    context.packageManager.getUserBadgedIcon(BitmapDrawable(context.resources, raw), app.user)
                        .toBitmap(sizePx, sizePx)
                } else {
                    defaultSystemIconBitmap(context, app, sizePx, fullBleed)
                }
            }
        }
        effectivePack == VOLNA_GLASS_ICON_PACK_ID -> {
            IconPackManager.readOrBuildDiskCached(context, cacheKey) {
                synthesizeBadgedVolnaGlassIcon(context, app, sizePx, accent, isDark)
            }
        }
        effectivePack.isNotBlank() -> {
            IconPackManager.readOrBuildDiskCached(context, cacheKey) {
                val themed = IconPackManager.loadPack(context, effectivePack)?.resolveIconBitmap(
                    app = app,
                    baseBitmapProvider = { app.info.getIcon(0).toBitmap(sizePx, sizePx) },
                    sizePx = sizePx,
                    dayOfMonth = dayOfMonth,
                )
                if (themed != null) {
                    context.packageManager.getUserBadgedIcon(BitmapDrawable(context.resources, themed), app.user)
                        .toBitmap(sizePx, sizePx)
                } else {
                    defaultSystemIconBitmap(context, app, sizePx, fullBleed)
                }
            }
        }
        else -> defaultSystemIconBitmap(context, app, sizePx, fullBleed)
    }
    return bitmap.asImageBitmap().also { IconCache[cacheKey] = it }
}

/**
 * Background pre-warmer called while Home sits idle: populates [IconCache] for Home, Search (`40.dp`),
 * and Discovery (`36.dp`) sizes off the main thread so swiping up to open Search renders on Frame 1 with zero stall!
 */
suspend fun prewarmAppIconsInBackground(
    context: Context,
    apps: List<AppEntry>,
    sizesPx: List<Int>,
    effectivePack: String,
    overrides: Map<String, IconOverrideSpec>,
    accent: Color = Color(0xFF5C9DFF),
    isDark: Boolean = true,
) = withContext(Dispatchers.Default) {
    val day = LocalDate.now().dayOfMonth
    val accentArgb = accent.toArgb()
    for (sizePx in sizesPx.distinct()) {
        if (sizePx <= 0) continue
        for (app in apps) {
            val ov = overrides[app.packageName]
            val key = buildIconCacheKey(app, sizePx, true, effectivePack, ov, day, accentArgb, isDark)
            if (IconCache[key] == null) {
                runCatching { renderAndCacheAppIcon(context, app, sizePx, true, effectivePack, ov, day, key, accent, isDark) }
            }
        }
    }
}

/**
 * Ultra-fast drum-wide icon resolver: subscribes to [WaveStateRepository] **once** for the entire `A–Z` drum
 * (eliminating 36+ per-cell `collectAsState()` allocations during 120Hz scrolling), resolves all pre-warmed
 * icons synchronously from [IconCache] in `O(1)`, and batches any cold misses into a single background pass.
 */
@Composable
fun rememberFastDrumIconMap(
    apps: List<AppEntry>,
    sizePx: Int,
): Map<String, ImageBitmap> {
    val context = LocalContext.current
    val waveState by WaveStateRepository.state.collectAsState()
    val configIconPack = LocalIconPack.current
    val effectivePack = waveState.iconPackPackage.ifBlank { configIconPack }
    val overrides = waveState.perAppIconOverrides
    val liveAccent = MaterialTheme.colorScheme.primary
    val liveIsDark = LocalIsDarkTheme.current
    val liveAccentArgb = liveAccent.toArgb()
    val dayOfMonth = remember { LocalDate.now().dayOfMonth }

    val syncSnapshot = remember(apps, sizePx, effectivePack, overrides, dayOfMonth, liveAccentArgb, liveIsDark) {
        val out = HashMap<String, ImageBitmap>(apps.size * 2)
        for (app in apps) {
            val ov = overrides[app.packageName]
            val key = buildIconCacheKey(app, sizePx, true, effectivePack, ov, dayOfMonth, liveAccentArgb, liveIsDark)
            val cached = IconCache[key]
            if (cached != null) {
                out[app.key] = cached
            }
        }
        out
    }

    var asyncExtras by remember(sizePx, effectivePack, overrides, dayOfMonth, liveAccentArgb, liveIsDark) {
        mutableStateOf<Map<String, ImageBitmap>>(emptyMap())
    }

    if (syncSnapshot.size < apps.size) {
        LaunchedEffect(apps, sizePx, effectivePack, overrides, dayOfMonth, liveAccentArgb, liveIsDark) {
            val built = withContext(Dispatchers.Default) {
                val map = HashMap<String, ImageBitmap>()
                for (app in apps) {
                    val ov = overrides[app.packageName]
                    val key = buildIconCacheKey(app, sizePx, true, effectivePack, ov, dayOfMonth, liveAccentArgb, liveIsDark)
                    val img = IconCache[key] ?: runCatching {
                        renderAndCacheAppIcon(context, app, sizePx, true, effectivePack, ov, dayOfMonth, key, liveAccent, liveIsDark)
                    }.getOrNull()
                    if (img != null) {
                        map[app.key] = img
                    }
                }
                map
            }
            asyncExtras = built
        }
    }

    return remember(syncSnapshot, asyncExtras) {
        if (asyncExtras.isEmpty()) syncSnapshot else (syncSnapshot + asyncExtras)
    }
}

@Composable
fun rememberAppIcon(app: AppEntry, sizePx: Int, fullBleed: Boolean = true): ImageBitmap? {
    val context = LocalContext.current
    val waveState by WaveStateRepository.state.collectAsState()
    val configIconPack = LocalIconPack.current
    val effectivePack = waveState.iconPackPackage.ifBlank { configIconPack }
    val overrideSpec = waveState.perAppIconOverrides[app.packageName]
    val liveAccent = MaterialTheme.colorScheme.primary
    val liveIsDark = LocalIsDarkTheme.current
    val liveAccentArgb = liveAccent.toArgb()
    val dayOfMonth = remember { LocalDate.now().dayOfMonth }
    val cacheKey = remember(app.key, sizePx, fullBleed, effectivePack, overrideSpec, dayOfMonth, liveAccentArgb, liveIsDark) {
        buildIconCacheKey(app, sizePx, fullBleed, effectivePack, overrideSpec, dayOfMonth, liveAccentArgb, liveIsDark)
    }

    var icon by remember(cacheKey) { mutableStateOf(IconCache[cacheKey]) }
    if (icon == null) {
        LaunchedEffect(cacheKey) {
            icon = withContext(Dispatchers.Default) {
                renderAndCacheAppIcon(context, app, sizePx, fullBleed, effectivePack, overrideSpec, dayOfMonth, cacheKey, liveAccent, liveIsDark)
            }
        }
    }
    return icon
}

private fun defaultSystemIconBitmap(context: Context, app: AppEntry, sizePx: Int, fullBleed: Boolean): Bitmap =
    if (fullBleed) fullBleedIcon(context, app, sizePx) else app.info.getBadgedIcon(0).toBitmap(sizePx, sizePx)

private fun fullBleedIcon(context: Context, app: AppEntry, sizePx: Int): Bitmap {
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val densityDpi = context.resources.displayMetrics.densityDpi
    val drawable = loadRawUnmaskedAppDrawable(context, app, densityDpi)
    if (drawable is AdaptiveIconDrawable) {
        val inset = (sizePx * 0.22f).toInt()
        listOfNotNull(drawable.background, drawable.foreground).forEach {
            val m = it.constantState?.newDrawable(context.resources)?.mutate() ?: it.mutate()
            m.setBounds(-inset, -inset, sizePx + inset, sizePx + inset)
            m.draw(canvas)
        }
    } else {
        val probeSize = maxOf(sizePx, 128)
        val probe = Bitmap.createBitmap(probeSize, probeSize, Bitmap.Config.ARGB_8888)
        val probeCanvas = Canvas(probe)
        val m = drawable.constantState?.newDrawable(context.resources)?.mutate() ?: drawable.mutate()
        m.setBounds(0, 0, probeSize, probeSize)
        m.draw(probeCanvas)
        val px = IntArray(probeSize * probeSize)
        probe.getPixels(px, 0, probeSize, 0, 0, probeSize, probeSize)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        // If OEM ROM (e.g. HyperOS / MIUI) returned a pre-masked squircle tile with outer transparent margin,
        // crop tightly + 3.8% corner-bleed so it fills Volna's rounded-square tile 100% flush with zero corner gaps!
        val squircleBounds = VolnaGlassIconSynthesizer.detectPreMaskedSquircleTileBounds(px, probeSize, probeSize)
        if (squircleBounds != null) {
            val srcCrop = VolnaGlassIconSynthesizer.computeFlushSquircleCropRect(squircleBounds, probeSize, probeSize)
            canvas.drawBitmap(probe, srcCrop, Rect(0, 0, sizePx, sizePx), paint)
        } else if (VolnaGlassIconSynthesizer.hasTransparentSilhouette(px, probeSize, probeSize)) {
            val pad = (sizePx * 0.08f).toInt()
            m.setBounds(pad, pad, sizePx - pad, sizePx - pad)
            m.draw(canvas)
        } else {
            canvas.drawBitmap(probe, null, Rect(0, 0, sizePx, sizePx), paint)
        }
    }
    return if (app.user == android.os.Process.myUserHandle()) {
        bitmap
    } else {
        context.packageManager
            .getUserBadgedIcon(BitmapDrawable(context.resources, bitmap), app.user)
            .toBitmap(sizePx, sizePx)
    }
}

fun writeAppListForTools(context: Context, apps: List<AppEntry>) {
    File(context.filesDir, "apps.tsv").writeText(
        apps.joinToString("") { "${it.label}\t${it.packageName}\t${categoryName(it.info.applicationInfo.category)}\n" },
    )
}

fun categoryName(category: Int) = when (category) {
    ApplicationInfo.CATEGORY_GAME -> "game"
    ApplicationInfo.CATEGORY_AUDIO -> "audio"
    ApplicationInfo.CATEGORY_VIDEO -> "video"
    ApplicationInfo.CATEGORY_IMAGE -> "image"
    ApplicationInfo.CATEGORY_SOCIAL -> "social"
    ApplicationInfo.CATEGORY_NEWS -> "news"
    ApplicationInfo.CATEGORY_MAPS -> "maps"
    ApplicationInfo.CATEGORY_PRODUCTIVITY -> "productivity"
    else -> "other"
}

object OpenGate {
    @Volatile var pauseFor: (AppEntry) -> Int = { 0 }
    @Volatile var onOpen: (AppEntry) -> Unit = {}
    val waiting = MutableStateFlow<AppEntry?>(null)
}

fun openApp(context: Context, app: AppEntry, now: Boolean = false) {
    if (!now && OpenGate.pauseFor(app) > 0) {
        OpenGate.waiting.value = app
        return
    }
    OpenGate.onOpen(app)
    context.getSystemService(LauncherApps::class.java).startMainActivity(app.info.componentName, app.user, null, null)
}

fun openAppInfo(context: Context, app: AppEntry) {
    context.getSystemService(LauncherApps::class.java).startAppDetailsActivity(app.info.componentName, app.user, null, null)
}

fun uninstallApp(context: Context, app: AppEntry) {
    context.startActivity(
        Intent(Intent.ACTION_DELETE, Uri.fromParts("package", app.packageName, null))
            .putExtra(Intent.EXTRA_USER, app.user),
    )
}
