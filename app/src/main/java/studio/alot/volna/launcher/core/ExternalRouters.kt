package studio.alot.volna.launcher.core

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.widget.Toast
import androidx.compose.runtime.Immutable
import studio.alot.volna.launcher.R
import studio.alot.volna.launcher.plugins.VolnaHostThemeProvider
import studio.alot.volna.launcher.plugins.VolnaHostThemeTokens
import java.net.URLEncoder
import java.util.Locale

enum class AppStoreKind {
    GOOGLE_PLAY,
    FDROID,
}

@Immutable
data class InstalledAppStore(
    val kind: AppStoreKind,
    val packageName: String,
    val testTag: String,
)

enum class AiPromptSupportLevel {
    /** Supports direct query delivery via deep-link, ACTION_SEND text/plain, or ACTION_WEB_SEARCH / ACTION_SEARCH. */
    DIRECT_QUERY,
    /** Installed app without exported text-query filter: copies prompt internally & opens the app seamlessly. */
    CLIPBOARD_LAUNCH,
    /** Web fallback when zero native AI apps are installed on a bare device. */
    WEB_FALLBACK,
}

@Immutable
data class AiAssistantTarget(
    val id: String,
    val label: String,
    val packageName: String?,
    val brandColorArgb: Long,
    val supportLevel: AiPromptSupportLevel,
    val fallbackWebUrl: String?,
    val testTag: String,
)

@Immutable
data class AnonSearchEngineSpec(
    val id: String,
    val defaultLabel: String,
    val urlTemplate: String,
    val testTag: String,
)

@Immutable
data class EmailClientTarget(
    val id: String,
    val label: String,
    val packageName: String?,
    val brandColorArgb: Long,
    val testTag: String,
)

@Immutable
data class DeepLinkAppTarget(
    val packageName: String,
    val label: String,
    val testTag: String,
)

@Immutable
data class SocialHandleTarget(
    val id: String,
    val label: String,
    val packageName: String?,
    val brandColorArgb: Long,
    val profileUrl: String,
    val nativeDeepLink: String?,
    val testTag: String,
)

@Immutable
data class PhoneMessengerTarget(
    val id: String,
    val label: String,
    val packageName: String?,
    val brandColorArgb: Long,
    val testTag: String,
)

enum class MapProviderKind {
    YANDEX_MAPS,
    YANDEX_NAVI,
    TWO_GIS,
    GOOGLE_MAPS,
    ORGANIC_MAPS,
    MAPS_ME,
    OSMAND,
    WAZE,
    MAPY_CZ,
    GURU_MAPS,
    MAGIC_EARTH,
    HERE_WEGO,
    PETAL_MAPS,
    LOCUS_MAP,
    SYGIC,
    OPENSTREETMAP_WEB,
    GENERIC_GEO,
}

enum class MapGlyphStyle {
    PIN,
    NAV_ARROW,
    LAYERS_OSM,
    COMPASS,
}

@Immutable
data class MapProviderTarget(
    val id: String,
    val kind: MapProviderKind,
    val label: String,
    val packageName: String?,
    val brandColorArgb: Long,
    val glyphStyle: MapGlyphStyle,
    val testTag: String,
)

/**
 * External intent router for:
 * - Full Phone Hub: Call (`ACTION_DIAL`), SMS (`smsto:`), MAX (`ru.oneme.app`), Telegram, WhatsApp, Contact
 * - Dynamic Popular Maps & OSM Hub: Auto-detects all installed map apps (Yandex Maps, Yandex Navigator, 2GIS,
 *   Google Maps, Organic Maps, MAPS.ME, OsmAnd, Waze, Mapy.cz, Guru Maps, Magic Earth, HERE WeGo, Petal Maps,
 *   Locus Map, Sygic, plus any other installed `geo:`-capable map app!) with distinct brand color palettes & deep links.
 * - Simultaneous Dual AI: Gemini (`com.google.android.apps.bard`) & DeepSeek (`com.deepseek.chat`)
 * - Anonymous Web & Search: Firefox private browsing (`private_browsing_mode = true`) + ephemeral Custom Tab fallback
 * - Verified Searchable App Stores: Google Play + search-capable F-Droid clients
 */
object ExternalRouters {

    const val PKG_MAX = "ru.oneme.app"
    const val PKG_GEMINI = "com.google.android.apps.bard"
    const val PKG_DEEPSEEK = "com.deepseek.chat"
    const val PKG_GOOGLE_PLAY = "com.android.vending"

    const val PKG_YANDEX_MAPS = "ru.yandex.yandexmaps"
    const val PKG_YANDEX_NAVI = "ru.yandex.yandexnavi"
    const val PKG_2GIS = "ru.dublgis.dgismobile"
    const val PKG_2GIS_ALT = "ru.dublgis.dgismobile4"
    const val PKG_GOOGLE_MAPS = "com.google.android.apps.maps"

    data class KnownMapFamily(
        val id: String,
        val kind: MapProviderKind,
        val defaultLabel: String,
        val packages: List<String>,
        val brandColorArgb: Long,
        val glyphStyle: MapGlyphStyle,
        val testTag: String,
    )

    val KNOWN_MAP_FAMILIES: List<KnownMapFamily> = listOf(
        KnownMapFamily(
            id = "yandex_maps",
            kind = MapProviderKind.YANDEX_MAPS,
            defaultLabel = "Яндекс Карты",
            packages = listOf("ru.yandex.yandexmaps"),
            brandColorArgb = 0xFFFF5C35L,
            glyphStyle = MapGlyphStyle.PIN,
            testTag = "location-hub-yandex",
        ),
        KnownMapFamily(
            id = "2gis",
            kind = MapProviderKind.TWO_GIS,
            defaultLabel = "2ГИС",
            packages = listOf("ru.dublgis.dgismobile", "ru.dublgis.dgismobile4"),
            brandColorArgb = 0xFF43A047L,
            glyphStyle = MapGlyphStyle.COMPASS,
            testTag = "location-hub-2gis",
        ),
        KnownMapFamily(
            id = "google_maps",
            kind = MapProviderKind.GOOGLE_MAPS,
            defaultLabel = "Google Карты",
            packages = listOf("com.google.android.apps.maps", "com.google.android.apps.mapslite"),
            brandColorArgb = 0xFF4285F4L,
            glyphStyle = MapGlyphStyle.PIN,
            testTag = "location-hub-google",
        ),
        KnownMapFamily(
            id = "yandex_navi",
            kind = MapProviderKind.YANDEX_NAVI,
            defaultLabel = "Навигатор",
            packages = listOf("ru.yandex.yandexnavi"),
            brandColorArgb = 0xFFFFB300L,
            glyphStyle = MapGlyphStyle.NAV_ARROW,
            testTag = "location-hub-yandex-navi",
        ),
        KnownMapFamily(
            id = "organic_maps",
            kind = MapProviderKind.ORGANIC_MAPS,
            defaultLabel = "Organic Maps",
            packages = listOf("app.organicmaps", "app.organicmaps.beta", "app.organicmaps.debug", "app.organicmaps.web"),
            brandColorArgb = 0xFF26A69AL,
            glyphStyle = MapGlyphStyle.LAYERS_OSM,
            testTag = "location-hub-organic-maps",
        ),
        KnownMapFamily(
            id = "maps_me",
            kind = MapProviderKind.MAPS_ME,
            defaultLabel = "MAPS.ME",
            packages = listOf("com.mapswithme.maps.pro", "com.mapswithme.maps"),
            brandColorArgb = 0xFF00C853L,
            glyphStyle = MapGlyphStyle.LAYERS_OSM,
            testTag = "location-hub-mapsme",
        ),
        KnownMapFamily(
            id = "osmand",
            kind = MapProviderKind.OSMAND,
            defaultLabel = "OsmAnd",
            packages = listOf("net.osmand.plus", "net.osmand", "net.osmand.dev"),
            brandColorArgb = 0xFFFF8F00L,
            glyphStyle = MapGlyphStyle.LAYERS_OSM,
            testTag = "location-hub-osmand",
        ),
        KnownMapFamily(
            id = "waze",
            kind = MapProviderKind.WAZE,
            defaultLabel = "Waze",
            packages = listOf("com.waze"),
            brandColorArgb = 0xFF29B6F6L,
            glyphStyle = MapGlyphStyle.NAV_ARROW,
            testTag = "location-hub-waze",
        ),
        KnownMapFamily(
            id = "mapy_cz",
            kind = MapProviderKind.MAPY_CZ,
            defaultLabel = "Mapy.cz",
            packages = listOf("cz.seznam.mapy"),
            brandColorArgb = 0xFF7CB342L,
            glyphStyle = MapGlyphStyle.LAYERS_OSM,
            testTag = "location-hub-mapycz",
        ),
        KnownMapFamily(
            id = "guru_maps",
            kind = MapProviderKind.GURU_MAPS,
            defaultLabel = "Guru Maps",
            packages = listOf("com.bodunov.GalileoPro", "com.bodunov.galileo"),
            brandColorArgb = 0xFF9575CDL,
            glyphStyle = MapGlyphStyle.COMPASS,
            testTag = "location-hub-guru",
        ),
        KnownMapFamily(
            id = "magic_earth",
            kind = MapProviderKind.MAGIC_EARTH,
            defaultLabel = "Magic Earth",
            packages = listOf("com.generalmagic.magicearth"),
            brandColorArgb = 0xFF5C6BC0L,
            glyphStyle = MapGlyphStyle.NAV_ARROW,
            testTag = "location-hub-magicearth",
        ),
        KnownMapFamily(
            id = "here_wego",
            kind = MapProviderKind.HERE_WEGO,
            defaultLabel = "HERE WeGo",
            packages = listOf("com.here.app.maps"),
            brandColorArgb = 0xFF00ACC1L,
            glyphStyle = MapGlyphStyle.NAV_ARROW,
            testTag = "location-hub-here",
        ),
        KnownMapFamily(
            id = "petal_maps",
            kind = MapProviderKind.PETAL_MAPS,
            defaultLabel = "Petal Maps",
            packages = listOf("com.huawei.maps.app"),
            brandColorArgb = 0xFFEC407AL,
            glyphStyle = MapGlyphStyle.PIN,
            testTag = "location-hub-petal",
        ),
        KnownMapFamily(
            id = "locus_map",
            kind = MapProviderKind.LOCUS_MAP,
            defaultLabel = "Locus Map",
            packages = listOf("menion.android.locus.pro", "menion.android.locus"),
            brandColorArgb = 0xFFD4E157L,
            glyphStyle = MapGlyphStyle.COMPASS,
            testTag = "location-hub-locus",
        ),
        KnownMapFamily(
            id = "sygic",
            kind = MapProviderKind.SYGIC,
            defaultLabel = "Sygic",
            packages = listOf("com.sygic.aura"),
            brandColorArgb = 0xFF5C85FFL,
            glyphStyle = MapGlyphStyle.NAV_ARROW,
            testTag = "location-hub-sygic",
        ),
    )

    private val EXTRA_GEO_PALETTE = longArrayOf(
        0xFF4DB6ACL,
        0xFFBA68C8L,
        0xFFFF8A65L,
        0xFF7986CBL,
        0xFFAED581L,
    )

    private val IGNORED_GEO_HANDLER_PACKAGES = setOf(
        "android",
        "com.android.systemui",
        "com.android.intentresolver",
        "com.android.chrome",
        "org.mozilla.firefox",
        "org.mozilla.fenix",
        "org.mozilla.firefox_beta",
        "org.mozilla.focus",
        "com.yandex.browser",
        "com.opera.browser",
        "com.brave.browser",
    )

    val FDROID_PACKAGES = listOf(
        "com.machiav3lli.fdroid",
        "com.looker.droidify",
        "org.fdroid.fdroid",
        "org.fdroid.basic",
    )

    private val TELEGRAM_PACKAGES = listOf(
        "org.telegram.messenger",
        "org.telegram.messenger.web",
        "org.thunderdog.challegram",
        "tw.nekomimi.nekogram",
    )

    private val WHATSAPP_PACKAGES = listOf(
        "com.whatsapp",
        "com.whatsapp.w4b",
    )

    private val FIREFOX_PACKAGES = listOf(
        "org.mozilla.firefox",
        "org.mozilla.fenix",
        "org.mozilla.firefox_beta",
        "org.mozilla.focus",
    )

    // ================= APP STORES =================

    fun resolveSearchableAppStores(supportsNativeSearchIntent: (String) -> Boolean): List<InstalledAppStore> {
        val result = ArrayList<InstalledAppStore>(2)
        if (supportsNativeSearchIntent(PKG_GOOGLE_PLAY)) {
            result.add(InstalledAppStore(AppStoreKind.GOOGLE_PLAY, PKG_GOOGLE_PLAY, "search-store-play"))
        }
        val fdroidPkg = FDROID_PACKAGES.firstOrNull(supportsNativeSearchIntent)
        if (fdroidPkg != null) {
            result.add(InstalledAppStore(AppStoreKind.FDROID, fdroidPkg, "search-store-fdroid"))
        }
        return result
    }

    private fun buildNativeStoreSearchCandidates(kind: AppStoreKind, packageName: String, query: String): List<Intent> {
        val q = query.trim()
        return when (kind) {
            AppStoreKind.GOOGLE_PLAY -> listOf(
                Intent(Intent.ACTION_VIEW, Uri.parse(buildGooglePlayMarketUri(q)))
                    .setPackage(packageName)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/search?q=${URLEncoder.encode(q, "UTF-8")}&c=apps"),
                )
                    .setPackage(packageName)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )

            AppStoreKind.FDROID -> listOf(
                Intent(Intent.ACTION_VIEW, Uri.parse(buildFDroidMarketUri(q)))
                    .setPackage(packageName)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                Intent(Intent.ACTION_VIEW, Uri.parse(buildFDroidSchemeSearchUri(q)))
                    .setPackage(packageName)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                Intent(Intent.ACTION_SEARCH)
                    .setPackage(packageName)
                    .putExtra(SearchManager.QUERY, q)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    private fun packageSupportsNativeStoreSearch(pm: PackageManager, kind: AppStoreKind, packageName: String): Boolean {
        val installed = runCatching { pm.getPackageInfo(packageName, 0) != null }.getOrDefault(false)
        if (!installed) return false
        return buildNativeStoreSearchCandidates(kind, packageName, "probe").any { probe ->
            runCatching { pm.queryIntentActivities(probe, 0).isNotEmpty() }.getOrDefault(false)
        }
    }

    fun detectInstalledAppStores(context: Context): List<InstalledAppStore> {
        val pm = context.packageManager
        return resolveSearchableAppStores { pkg ->
            val kind = if (pkg == PKG_GOOGLE_PLAY) AppStoreKind.GOOGLE_PLAY else AppStoreKind.FDROID
            packageSupportsNativeStoreSearch(pm, kind, pkg)
        }
    }

    fun buildGooglePlayMarketUri(query: String): String =
        "market://search?q=${URLEncoder.encode(query.trim(), "UTF-8")}&c=apps"

    fun buildFDroidMarketUri(query: String): String =
        "market://search?q=${URLEncoder.encode(query.trim(), "UTF-8")}"

    fun buildFDroidSchemeSearchUri(query: String): String {
        val sanitized = query.trim().replace(':', ' ')
        return "fdroid.search:${URLEncoder.encode(sanitized, "UTF-8").replace("+", "%20")}"
    }

    fun searchInAppStore(context: Context, store: InstalledAppStore, query: String) {
        HapticsEngine.stage1Snap(context)
        val q = query.trim()
        if (q.isEmpty()) return
        val pm = context.packageManager
        val candidates = buildNativeStoreSearchCandidates(store.kind, store.packageName, q)
        for (candidate in candidates) {
            if (pm.queryIntentActivities(candidate, 0).isNotEmpty()) {
                if (runCatching { context.startActivity(candidate) }.isSuccess) return
            }
        }
    }

    // ================= DYNAMIC POPULAR MAPS & OSM ROUTERS =================

    /**
     * Pure unit-testable resolver:
     * 1. Collects EVERY installed map app from [KNOWN_MAP_FAMILIES] (deduplicating Pro/Plus/Beta variants per family).
     * 2. Appends any additional installed `geo:`-capable map apps discovered on the device ([extraGeoPackages]),
     *    giving each a distinct color accent and its real OS app label.
     * 3. Only if ZERO native map apps are installed on the phone, falls back to 4 clean web-map buttons
     *    (Яндекс Карты, 2ГИС, OpenStreetMap, Google Карты) so the card is never dead on a bare ROM.
     */
    fun resolveInstalledMapTargets(
        isPackageInstalled: (String) -> Boolean,
        extraGeoPackages: List<Pair<String, String>> = emptyList(),
        localizedLabels: Map<MapProviderKind, String> = emptyMap(),
    ): List<MapProviderTarget> {
        val targets = ArrayList<MapProviderTarget>(6)
        val claimedPackages = HashSet<String>()

        for (family in KNOWN_MAP_FAMILIES) {
            val matchedPkg = family.packages.firstOrNull(isPackageInstalled) ?: continue
            claimedPackages.addAll(family.packages)
            targets.add(
                MapProviderTarget(
                    id = family.id,
                    kind = family.kind,
                    label = localizedLabels[family.kind] ?: family.defaultLabel,
                    packageName = matchedPkg,
                    brandColorArgb = family.brandColorArgb,
                    glyphStyle = family.glyphStyle,
                    testTag = family.testTag,
                ),
            )
        }

        var extraIdx = 0
        for ((pkg, appLabel) in extraGeoPackages) {
            if (pkg in claimedPackages || pkg in IGNORED_GEO_HANDLER_PACKAGES) continue
            claimedPackages.add(pkg)
            val color = EXTRA_GEO_PALETTE[extraIdx % EXTRA_GEO_PALETTE.size]
            extraIdx++
            targets.add(
                MapProviderTarget(
                    id = "geo_$pkg",
                    kind = MapProviderKind.GENERIC_GEO,
                    label = appLabel.ifBlank { pkg.substringAfterLast('.') },
                    packageName = pkg,
                    brandColorArgb = color,
                    glyphStyle = MapGlyphStyle.COMPASS,
                    testTag = "location-hub-extra-$pkg",
                ),
            )
        }

        if (targets.isNotEmpty()) return targets

        // Bare device with zero installed map apps -> provide clean web map buttons (Yandex, 2GIS, OpenStreetMap, Google)
        return listOf(
            MapProviderTarget(
                id = "web_yandex",
                kind = MapProviderKind.YANDEX_MAPS,
                label = localizedLabels[MapProviderKind.YANDEX_MAPS] ?: "Яндекс Карты",
                packageName = null,
                brandColorArgb = 0xFFFF5C35L,
                glyphStyle = MapGlyphStyle.PIN,
                testTag = "location-hub-yandex",
            ),
            MapProviderTarget(
                id = "web_2gis",
                kind = MapProviderKind.TWO_GIS,
                label = localizedLabels[MapProviderKind.TWO_GIS] ?: "2ГИС",
                packageName = null,
                brandColorArgb = 0xFF43A047L,
                glyphStyle = MapGlyphStyle.COMPASS,
                testTag = "location-hub-2gis",
            ),
            MapProviderTarget(
                id = "web_osm",
                kind = MapProviderKind.OPENSTREETMAP_WEB,
                label = localizedLabels[MapProviderKind.OPENSTREETMAP_WEB] ?: "OpenStreetMap",
                packageName = null,
                brandColorArgb = 0xFF26A69AL,
                glyphStyle = MapGlyphStyle.LAYERS_OSM,
                testTag = "location-hub-osm",
            ),
            MapProviderTarget(
                id = "web_google",
                kind = MapProviderKind.GOOGLE_MAPS,
                label = localizedLabels[MapProviderKind.GOOGLE_MAPS] ?: "Google Карты",
                packageName = null,
                brandColorArgb = 0xFF4285F4L,
                glyphStyle = MapGlyphStyle.PIN,
                testTag = "location-hub-google",
            ),
        )
    }

    fun detectAvailableMapTargets(context: Context): List<MapProviderTarget> {
        val pm = context.packageManager
        val selfPkg = context.packageName

        val geoProbe = Intent(Intent.ACTION_VIEW, Uri.parse("geo:55.7558,37.6173?q=probe"))
        val extraGeo = runCatching {
            pm.queryIntentActivities(geoProbe, 0)
                .mapNotNull { ri ->
                    val pkg = ri.activityInfo?.packageName ?: return@mapNotNull null
                    if (pkg == selfPkg || pkg in IGNORED_GEO_HANDLER_PACKAGES) return@mapNotNull null
                    val label = runCatching {
                        pm.getApplicationLabel(ri.activityInfo.applicationInfo).toString().trim()
                    }.getOrDefault(pkg)
                    pkg to label
                }
                .distinctBy { it.first }
        }.getOrDefault(emptyList())

        val labels = mapOf(
            MapProviderKind.YANDEX_MAPS to context.getString(R.string.open_map_yandex),
            MapProviderKind.TWO_GIS to context.getString(R.string.open_map_2gis),
            MapProviderKind.GOOGLE_MAPS to context.getString(R.string.open_map_google),
            MapProviderKind.OPENSTREETMAP_WEB to context.getString(R.string.open_map_osm),
        )

        return resolveInstalledMapTargets(
            isPackageInstalled = { pkg ->
                runCatching { pm.getPackageInfo(pkg, 0) != null }.getOrDefault(false)
            },
            extraGeoPackages = extraGeo,
            localizedLabels = labels,
        )
    }

    fun resolveActiveMapTargets(
        selectedPackages: List<String>,
        customized: Boolean,
        allInstalledMapTargets: List<MapProviderTarget>,
        isPackageInstalled: (String) -> Boolean,
        appLabelResolver: (String) -> String,
    ): List<MapProviderTarget> {
        if (!customized) return allInstalledMapTargets
        val byPkg = allInstalledMapTargets.filter { it.packageName != null }.associateBy { it.packageName!! }
        return selectedPackages.distinct().mapIndexedNotNull { idx, pkg ->
            if (!isPackageInstalled(pkg)) return@mapIndexedNotNull null
            byPkg[pkg]?.let { return@mapIndexedNotNull it }
            val fam = KNOWN_MAP_FAMILIES.firstOrNull { f -> f.packages.any { it.equals(pkg, ignoreCase = true) } }
            if (fam != null) {
                MapProviderTarget(
                    id = "${fam.id}_$pkg",
                    kind = fam.kind,
                    label = appLabelResolver(pkg).ifBlank { fam.defaultLabel },
                    packageName = pkg,
                    brandColorArgb = fam.brandColorArgb,
                    glyphStyle = fam.glyphStyle,
                    testTag = fam.testTag,
                )
            } else {
                MapProviderTarget(
                    id = "custom_map_$pkg",
                    kind = MapProviderKind.GENERIC_GEO,
                    label = appLabelResolver(pkg).ifBlank { pkg.substringAfterLast('.') },
                    packageName = pkg,
                    brandColorArgb = EXTRA_GEO_PALETTE[idx % EXTRA_GEO_PALETTE.size],
                    glyphStyle = MapGlyphStyle.COMPASS,
                    testTag = "location-hub-extra-$pkg",
                )
            }
        }
    }

    fun detectActiveMapTargets(
        context: Context,
        selectedPackages: List<String>,
        customized: Boolean,
        customNames: Map<String, String> = emptyMap(),
    ): List<MapProviderTarget> {
        val pm = context.packageManager
        val discovered = detectAvailableMapTargets(context)
        return resolveActiveMapTargets(
            selectedPackages = selectedPackages,
            customized = customized,
            allInstalledMapTargets = discovered,
            isPackageInstalled = { pkg -> runCatching { pm.getPackageInfo(pkg, 0) != null }.getOrDefault(false) },
            appLabelResolver = { pkg ->
                customNames[pkg]?.takeIf { it.isNotBlank() }
                    ?: runCatching { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg)
            },
        )
    }

    /** Note: Yandex Maps `pt` parameter takes `longitude,latitude`! */
    fun buildYandexMapsNativeUri(location: NormalizedLocation): String {
        return if (location.latitude != null && location.longitude != null) {
            val lon = String.format(Locale.US, "%.6f", location.longitude)
            val lat = String.format(Locale.US, "%.6f", location.latitude)
            "yandexmaps://maps.yandex.ru/?pt=$lon,$lat&z=16&l=map"
        } else {
            "yandexmaps://maps.yandex.ru/?text=${URLEncoder.encode(location.rawQuery, "UTF-8")}"
        }
    }

    fun buildYandexMapsWebUrl(location: NormalizedLocation): String {
        return if (location.latitude != null && location.longitude != null) {
            val lon = String.format(Locale.US, "%.6f", location.longitude)
            val lat = String.format(Locale.US, "%.6f", location.latitude)
            "https://yandex.ru/maps/?pt=$lon,$lat&z=16&l=map"
        } else {
            "https://yandex.ru/maps/?text=${URLEncoder.encode(location.rawQuery, "UTF-8")}"
        }
    }

    fun build2GisNativeUri(location: NormalizedLocation): String {
        val encodedPath = URLEncoder.encode(location.rawQuery, "UTF-8").replace("+", "%20")
        return "dgis://2gis.ru/search/$encodedPath"
    }

    fun build2GisWebUrl(location: NormalizedLocation): String {
        val encodedPath = URLEncoder.encode(location.rawQuery, "UTF-8").replace("+", "%20")
        return "https://2gis.ru/search/$encodedPath"
    }

    fun buildGoogleMapsGeoUri(location: NormalizedLocation): String {
        return if (location.latitude != null && location.longitude != null) {
            val lat = String.format(Locale.US, "%.6f", location.latitude)
            val lon = String.format(Locale.US, "%.6f", location.longitude)
            "geo:$lat,$lon?q=$lat,$lon"
        } else {
            "geo:0,0?q=${URLEncoder.encode(location.rawQuery, "UTF-8")}"
        }
    }

    fun buildGoogleMapsWebUrl(location: NormalizedLocation): String {
        val q = if (location.latitude != null && location.longitude != null) {
            String.format(Locale.US, "%.6f,%.6f", location.latitude, location.longitude)
        } else {
            location.rawQuery
        }
        return "https://www.google.com/maps/search/?api=1&query=${URLEncoder.encode(q, "UTF-8")}"
    }

    fun buildOpenStreetMapWebUrl(location: NormalizedLocation): String {
        return if (location.latitude != null && location.longitude != null) {
            val lat = String.format(Locale.US, "%.6f", location.latitude)
            val lon = String.format(Locale.US, "%.6f", location.longitude)
            "https://www.openstreetmap.org/?mlat=$lat&mlon=$lon#map=16/$lat/$lon"
        } else {
            "https://www.openstreetmap.org/search?query=${URLEncoder.encode(location.rawQuery, "UTF-8")}"
        }
    }

    /** Opens [location] inside any chosen [MapProviderTarget] (installed native app or web fallback). */
    fun openInMapTarget(context: Context, target: MapProviderTarget, location: NormalizedLocation) {
        when (target.kind) {
            MapProviderKind.YANDEX_MAPS -> openInYandexMaps(context, location, target.packageName)
            MapProviderKind.YANDEX_NAVI -> openInYandexNavigator(context, location, target.packageName ?: PKG_YANDEX_NAVI)
            MapProviderKind.TWO_GIS -> openIn2Gis(context, location, target.packageName)
            MapProviderKind.GOOGLE_MAPS -> openInGoogleMaps(context, location, target.packageName)
            MapProviderKind.ORGANIC_MAPS -> openInOrganicOrMapsMe(context, location, target.packageName, scheme = "om")
            MapProviderKind.MAPS_ME -> openInOrganicOrMapsMe(context, location, target.packageName, scheme = "mapsme")
            MapProviderKind.OSMAND -> openInOsmAnd(context, location, target.packageName)
            MapProviderKind.WAZE -> openInWaze(context, location, target.packageName ?: "com.waze")
            MapProviderKind.OPENSTREETMAP_WEB -> openUrlAnonymously(context, buildOpenStreetMapWebUrl(location))
            else -> openInGenericGeoApp(context, location, target.packageName)
        }
    }

    fun openInYandexMaps(context: Context, location: NormalizedLocation, explicitPkg: String? = PKG_YANDEX_MAPS) {
        HapticsEngine.stage1Snap(context)
        val pkg = explicitPkg
        if (pkg != null) {
            val geoUri = Uri.parse(buildGoogleMapsGeoUri(location))
            val candidates = listOf(
                Intent(Intent.ACTION_VIEW, Uri.parse(buildYandexMapsNativeUri(location)))
                    .setPackage(pkg)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                Intent(Intent.ACTION_VIEW, geoUri)
                    .setPackage(pkg)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            for (intent in candidates) {
                if (runCatching { context.startActivity(intent) }.isSuccess) return
            }
        }
        openUrlAnonymously(context, buildYandexMapsWebUrl(location))
    }

    private fun openInYandexNavigator(context: Context, location: NormalizedLocation, pkg: String) {
        HapticsEngine.stage1Snap(context)
        val naviUri = if (location.latitude != null && location.longitude != null) {
            val lat = String.format(Locale.US, "%.6f", location.latitude)
            val lon = String.format(Locale.US, "%.6f", location.longitude)
            Uri.parse("yandexnavi://show_point_on_map?lat=$lat&lon=$lon&zoom=16")
        } else {
            Uri.parse("yandexnavi://map_search?text=${URLEncoder.encode(location.rawQuery, "UTF-8")}")
        }
        val candidates = listOf(
            Intent(Intent.ACTION_VIEW, naviUri).setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            Intent(Intent.ACTION_VIEW, Uri.parse(buildGoogleMapsGeoUri(location))).setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        for (intent in candidates) {
            if (runCatching { context.startActivity(intent) }.isSuccess) return
        }
        openUrlAnonymously(context, buildYandexMapsWebUrl(location))
    }

    fun openIn2Gis(context: Context, location: NormalizedLocation, explicitPkg: String? = null) {
        HapticsEngine.stage1Snap(context)
        val pm = context.packageManager
        val dgisPkg = explicitPkg ?: findInstalledPackage(pm, listOf(PKG_2GIS, PKG_2GIS_ALT))
        if (dgisPkg != null) {
            val candidates = buildList {
                add(
                    Intent(Intent.ACTION_VIEW, Uri.parse(build2GisNativeUri(location)))
                        .setPackage(dgisPkg)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
                add(
                    Intent(Intent.ACTION_VIEW, Uri.parse(buildGoogleMapsGeoUri(location)))
                        .setPackage(dgisPkg)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
                if (location.latitude != null && location.longitude != null) {
                    val lon = String.format(Locale.US, "%.6f", location.longitude)
                    val lat = String.format(Locale.US, "%.6f", location.latitude)
                    add(
                        Intent(Intent.ACTION_VIEW, Uri.parse("dgis://2gis.ru/routeSearch/rsType/car/to/$lon,$lat"))
                            .setPackage(dgisPkg)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
            }
            for (intent in candidates) {
                if (pm.queryIntentActivities(intent, 0).isNotEmpty()) {
                    if (runCatching { context.startActivity(intent) }.isSuccess) return
                }
            }
            if (runCatching { context.startActivity(candidates.first()) }.isSuccess) return
        }
        openUrlAnonymously(context, build2GisWebUrl(location))
    }

    fun openInGoogleMaps(context: Context, location: NormalizedLocation, explicitPkg: String? = PKG_GOOGLE_MAPS) {
        HapticsEngine.stage1Snap(context)
        if (explicitPkg != null) {
            val gmIntent = Intent(Intent.ACTION_VIEW, Uri.parse(buildGoogleMapsGeoUri(location)))
                .setPackage(explicitPkg)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(gmIntent) }.isSuccess) return
        }
        openUrlAnonymously(context, buildGoogleMapsWebUrl(location))
    }

    private fun openInOrganicOrMapsMe(context: Context, location: NormalizedLocation, pkg: String?, scheme: String) {
        HapticsEngine.stage1Snap(context)
        if (pkg != null) {
            val candidates = buildList {
                if (location.latitude != null && location.longitude != null) {
                    val lat = String.format(Locale.US, "%.6f", location.latitude)
                    val lon = String.format(Locale.US, "%.6f", location.longitude)
                    val name = URLEncoder.encode(location.displayTitle, "UTF-8")
                    add(
                        Intent(Intent.ACTION_VIEW, Uri.parse("$scheme://map?v=1&ll=$lat,$lon&n=$name"))
                            .setPackage(pkg)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
                add(
                    Intent(Intent.ACTION_VIEW, Uri.parse(buildGoogleMapsGeoUri(location)))
                        .setPackage(pkg)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
            for (intent in candidates) {
                if (runCatching { context.startActivity(intent) }.isSuccess) return
            }
        }
        openUrlAnonymously(context, buildOpenStreetMapWebUrl(location))
    }

    private fun openInOsmAnd(context: Context, location: NormalizedLocation, pkg: String?) {
        HapticsEngine.stage1Snap(context)
        if (pkg != null) {
            val candidates = buildList {
                add(
                    Intent(Intent.ACTION_VIEW, Uri.parse(buildGoogleMapsGeoUri(location)))
                        .setPackage(pkg)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
                if (location.latitude != null && location.longitude != null) {
                    val lat = String.format(Locale.US, "%.6f", location.latitude)
                    val lon = String.format(Locale.US, "%.6f", location.longitude)
                    add(
                        Intent(Intent.ACTION_VIEW, Uri.parse("https://osmand.net/go?lat=$lat&lon=$lon&z=16"))
                            .setPackage(pkg)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
            }
            for (intent in candidates) {
                if (runCatching { context.startActivity(intent) }.isSuccess) return
            }
        }
        openUrlAnonymously(context, buildOpenStreetMapWebUrl(location))
    }

    private fun openInWaze(context: Context, location: NormalizedLocation, pkg: String) {
        HapticsEngine.stage1Snap(context)
        val wazeUri = if (location.latitude != null && location.longitude != null) {
            val lat = String.format(Locale.US, "%.6f", location.latitude)
            val lon = String.format(Locale.US, "%.6f", location.longitude)
            Uri.parse("waze://?ll=$lat,$lon&z=16")
        } else {
            Uri.parse("waze://?q=${URLEncoder.encode(location.rawQuery, "UTF-8")}")
        }
        val candidates = listOf(
            Intent(Intent.ACTION_VIEW, wazeUri).setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            Intent(Intent.ACTION_VIEW, Uri.parse(buildGoogleMapsGeoUri(location))).setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        for (intent in candidates) {
            if (runCatching { context.startActivity(intent) }.isSuccess) return
        }
        openUrlAnonymously(context, buildOpenStreetMapWebUrl(location))
    }

    private fun openInGenericGeoApp(context: Context, location: NormalizedLocation, pkg: String?) {
        HapticsEngine.stage1Snap(context)
        if (pkg != null) {
            val geoIntent = Intent(Intent.ACTION_VIEW, Uri.parse(buildGoogleMapsGeoUri(location)))
                .setPackage(pkg)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(geoIntent) }.isSuccess) return
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                setPackage(pkg)
                putExtra(Intent.EXTRA_TEXT, location.rawQuery)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { context.startActivity(shareIntent) }.isSuccess) return
        }
        openUrlAnonymously(context, buildOpenStreetMapWebUrl(location))
    }

    // ================= PHONE & MESSENGER ROUTERS =================

    fun dialPhone(context: Context, phone: NormalizedPhone) {
        HapticsEngine.stage1Snap(context)
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${phone.e164}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startSafely(context, intent)
    }

    fun sendSms(context: Context, phone: NormalizedPhone) {
        HapticsEngine.stage1Snap(context)
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${phone.e164}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startSafely(context, intent)
    }

    fun openInMax(context: Context, phone: NormalizedPhone) {
        HapticsEngine.stage1Snap(context)
        val pm = context.packageManager
        val maxPkg = findInstalledPackage(pm, listOf(PKG_MAX))

        ClipboardAnalyzer.copyInternal(context, "MAX Phone", phone.e164)

        if (maxPkg != null) {
            val candidateDeepLinks = listOf(
                Uri.parse("max://resolve?phone=${phone.digitsWithoutPlus}"),
                Uri.parse("max://chat?phone=${phone.digitsWithoutPlus}"),
                Uri.parse("https://max.ru/+${phone.digitsWithoutPlus}"),
            )
            for (uri in candidateDeepLinks) {
                val probe = Intent(Intent.ACTION_VIEW, uri)
                    .setPackage(maxPkg)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (pm.queryIntentActivities(probe, 0).isNotEmpty()) {
                    if (runCatching { context.startActivity(probe) }.isSuccess) return
                }
            }

            val launch = pm.getLaunchIntentForPackage(maxPkg)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (launch != null && runCatching { context.startActivity(launch) }.isSuccess) {
                Toast.makeText(
                    context,
                    context.getString(R.string.copied_for_max, phone.displayFormatted),
                    Toast.LENGTH_SHORT,
                ).show()
                return
            }
        }

        openUrlAnonymously(context, "https://max.ru/")
    }

    fun openInTelegram(context: Context, phone: NormalizedPhone) {
        HapticsEngine.stage1Snap(context)
        val pm = context.packageManager
        val tgPkg = findInstalledPackage(pm, TELEGRAM_PACKAGES)
        val tgUri = Uri.parse("tg://resolve?phone=${phone.digitsWithoutPlus}")
        val direct = Intent(Intent.ACTION_VIEW, tgUri).apply {
            if (tgPkg != null) setPackage(tgPkg)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(direct) }.isSuccess) return

        val webFallback = Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/+${phone.digitsWithoutPlus}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startSafely(context, webFallback)
    }

    fun openInWhatsApp(context: Context, phone: NormalizedPhone) {
        HapticsEngine.stage1Snap(context)
        val pm = context.packageManager
        val waPkg = findInstalledPackage(pm, WHATSAPP_PACKAGES)
        val waUri = Uri.parse("https://wa.me/${phone.digitsWithoutPlus}")
        if (waPkg != null) {
            val targeted = Intent(Intent.ACTION_VIEW, waUri)
                .setPackage(waPkg)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(targeted) }.isSuccess) return
        }
        val fallback = Intent(Intent.ACTION_VIEW, waUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startSafely(context, fallback)
    }

    fun openOrSaveContact(context: Context, phone: NormalizedPhone, resolved: ResolvedContact? = null) {
        HapticsEngine.stage1Snap(context)
        if (resolved?.lookupUri != null) {
            val viewContact = Intent(Intent.ACTION_VIEW, resolved.lookupUri)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(viewContact) }.isSuccess) return
        }
        val showOrCreate = Intent(ContactsContract.Intents.SHOW_OR_CREATE_CONTACT, Uri.parse("tel:${phone.e164}"))
            .putExtra(ContactsContract.Intents.EXTRA_FORCE_CREATE, false)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { context.startActivity(showOrCreate) }.isSuccess) return

        val insertFallback = Intent(ContactsContract.Intents.Insert.ACTION).apply {
            type = ContactsContract.RawContacts.CONTENT_TYPE
            putExtra(ContactsContract.Intents.Insert.PHONE, phone.e164)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startSafely(context, insertFallback)
    }

    data class KnownAiFamily(
        val id: String,
        val defaultLabel: String,
        val packages: List<String>,
        val brandColorArgb: Long,
        val fallbackWebUrl: String,
        val testTag: String,
        val deepLinkTemplate: String? = null,
    )

    val KNOWN_AI_FAMILIES: List<KnownAiFamily> = listOf(
        KnownAiFamily(
            id = "gemini",
            defaultLabel = "Gemini",
            packages = listOf("com.google.android.apps.bard"),
            brandColorArgb = 0xFF8AB4F8L,
            fallbackWebUrl = "https://gemini.google.com/app?hl=ru",
            testTag = "ai-chip-gemini",
        ),
        KnownAiFamily(
            id = "chatgpt",
            defaultLabel = "ChatGPT",
            packages = listOf("com.openai.chatgpt"),
            brandColorArgb = 0xFF10A37FL,
            fallbackWebUrl = "https://chatgpt.com/",
            testTag = "ai-chip-chatgpt",
            deepLinkTemplate = "https://chatgpt.com/?q=%s",
        ),
        KnownAiFamily(
            id = "alice",
            defaultLabel = "Алиса",
            packages = listOf("com.yandex.alice", "ru.yandex.searchplugin"),
            brandColorArgb = 0xFF9B6BFFL,
            fallbackWebUrl = "https://alice.yandex.ru/",
            testTag = "ai-chip-alice",
            deepLinkTemplate = "yandexsearch://?text=%s",
        ),
        KnownAiFamily(
            id = "sber",
            defaultLabel = "Сбер ИИ",
            packages = listOf(
                "ru.sber.gigachat",
                "com.sber.gigachat",
                "ai.gigachat.app",
                "ru.sberdevices.salute",
                "com.sberbank.salute",
                "ru.sberdevices.starlauncher",
            ),
            brandColorArgb = 0xFF21A038L,
            fallbackWebUrl = "https://giga.chat/",
            testTag = "ai-chip-sber",
        ),
        KnownAiFamily(
            id = "deepseek",
            defaultLabel = "DeepSeek",
            packages = listOf("com.deepseek.chat"),
            brandColorArgb = 0xFF4FC3F7L,
            fallbackWebUrl = "https://chat.deepseek.com/",
            testTag = "ai-chip-deepseek",
        ),
        KnownAiFamily(
            id = "claude",
            defaultLabel = "Claude",
            packages = listOf("com.anthropic.claude"),
            brandColorArgb = 0xFFD97757L,
            fallbackWebUrl = "https://claude.ai/new",
            testTag = "ai-chip-claude",
            deepLinkTemplate = "https://claude.ai/new?q=%s",
        ),
        KnownAiFamily(
            id = "perplexity",
            defaultLabel = "Perplexity",
            packages = listOf("ai.perplexity.app"),
            brandColorArgb = 0xFF20B8CDL,
            fallbackWebUrl = "https://www.perplexity.ai/",
            testTag = "ai-chip-perplexity",
            deepLinkTemplate = "https://www.perplexity.ai/search?q=%s",
        ),
        KnownAiFamily(
            id = "copilot",
            defaultLabel = "Copilot",
            packages = listOf("com.microsoft.copilot"),
            brandColorArgb = 0xFF62A8FFL,
            fallbackWebUrl = "https://copilot.microsoft.com/",
            testTag = "ai-chip-copilot",
        ),
        KnownAiFamily(
            id = "grok",
            defaultLabel = "Grok",
            packages = listOf("ai.x.grok"),
            brandColorArgb = 0xFFB0BEC5L,
            fallbackWebUrl = "https://grok.com/",
            testTag = "ai-chip-grok",
        ),
        KnownAiFamily(
            id = "qwen",
            defaultLabel = "Qwen",
            packages = listOf("ai.qwenlm.chat.android", "com.aliyun.tongyi"),
            brandColorArgb = 0xFF7C4DFFL,
            fallbackWebUrl = "https://chat.qwen.ai/",
            testTag = "ai-chip-qwen",
        ),
        KnownAiFamily(
            id = "mistral",
            defaultLabel = "Le Chat",
            packages = listOf("ai.mistral.chat"),
            brandColorArgb = 0xFFFF7043L,
            fallbackWebUrl = "https://chat.mistral.ai/",
            testTag = "ai-chip-mistral",
        ),
        KnownAiFamily(
            id = "kimi",
            defaultLabel = "Kimi",
            packages = listOf("com.moonshot.kimichat"),
            brandColorArgb = 0xFF64B5F6L,
            fallbackWebUrl = "https://kimi.com/",
            testTag = "ai-chip-kimi",
        ),
        KnownAiFamily(
            id = "poe",
            defaultLabel = "Poe",
            packages = listOf("com.quora.poe"),
            brandColorArgb = 0xFF9575CDL,
            fallbackWebUrl = "https://poe.com/",
            testTag = "ai-chip-poe",
        ),
        KnownAiFamily(
            id = "shedevrum",
            defaultLabel = "Шедеврум",
            packages = listOf("com.yandex.shedevrus"),
            brandColorArgb = 0xFFFF6E40L,
            fallbackWebUrl = "https://shedevrum.ai/",
            testTag = "ai-chip-shedevrum",
        ),
    )

    private val CUSTOM_AI_PALETTE = longArrayOf(
        0xFF8AB4F8L,
        0xFF4DD0E1L,
        0xFF9575CDL,
        0xFF66BB6AL,
        0xFFFFB74DL,
        0xFFF06292L,
    )

    fun isKnownPopularAiPackage(packageName: String): Boolean {
        val low = packageName.lowercase(Locale.ROOT)
        return KNOWN_AI_FAMILIES.any { fam -> fam.packages.any { it.equals(low, ignoreCase = true) } }
    }

    private fun buildDirectAiQueryCandidates(packageName: String, query: String): List<Intent> {
        val clean = query.trim()
        val encoded = URLEncoder.encode(clean, "UTF-8")
        val family = KNOWN_AI_FAMILIES.firstOrNull { fam -> fam.packages.any { it.equals(packageName, ignoreCase = true) } }
        return buildList {
            family?.deepLinkTemplate?.let { tpl ->
                val uri = Uri.parse(tpl.replace("%s", encoded))
                add(
                    Intent(Intent.ACTION_VIEW, uri)
                        .setPackage(packageName)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
            add(
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    setPackage(packageName)
                    putExtra(Intent.EXTRA_TEXT, clean)
                    putExtra(SearchManager.QUERY, clean)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                },
            )
            add(
                Intent(Intent.ACTION_WEB_SEARCH).apply {
                    setPackage(packageName)
                    putExtra(SearchManager.QUERY, clean)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                },
            )
            add(
                Intent(Intent.ACTION_SEARCH).apply {
                    setPackage(packageName)
                    putExtra(SearchManager.QUERY, clean)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                },
            )
        }
    }

    fun detectAiPromptSupportLevel(pm: PackageManager, packageName: String): AiPromptSupportLevel? {
        val installed = runCatching { pm.getPackageInfo(packageName, 0) != null }.getOrDefault(false)
        if (!installed) return null
        val supportsDirect = buildDirectAiQueryCandidates(packageName, "probe").any { probe ->
            runCatching { pm.queryIntentActivities(probe, 0).isNotEmpty() }.getOrDefault(false)
        }
        return if (supportsDirect) AiPromptSupportLevel.DIRECT_QUERY else AiPromptSupportLevel.CLIPBOARD_LAUNCH
    }

    /**
     * Pure unit-testable resolver for AI Assistant buttons in Universal Search & Smart Copyboard:
     * - If [customized] is true: returns the exact user-chosen [selectedPackages] (installed ones) in order.
     * - Otherwise: auto-discovers all installed popular AI apps from [KNOWN_AI_FAMILIES] (Gemini, ChatGPT,
     *   Алиса, Сбер / GigaChat, DeepSeek, Claude, Perplexity, Copilot, Grok, Qwen, Le Chat, Kimi, Poe),
     *   falling back to web Gemini + DeepSeek ONLY when zero native AI apps are installed on the device.
     */
    fun resolveSearchAiTargets(
        selectedPackages: List<String>,
        customized: Boolean,
        supportProbe: (String) -> AiPromptSupportLevel?,
        appLabelResolver: (String) -> String,
    ): List<AiAssistantTarget> {
        if (customized) {
            return selectedPackages.distinct().mapIndexedNotNull { index, pkg ->
                val support = supportProbe(pkg) ?: return@mapIndexedNotNull null
                val family = KNOWN_AI_FAMILIES.firstOrNull { fam -> fam.packages.any { it.equals(pkg, ignoreCase = true) } }
                val rawLabel = appLabelResolver(pkg).trim()
                val label = family?.defaultLabel ?: rawLabel.ifEmpty { pkg.substringAfterLast('.') }
                AiAssistantTarget(
                    id = family?.id ?: "custom_$pkg",
                    label = label,
                    packageName = pkg,
                    brandColorArgb = family?.brandColorArgb ?: CUSTOM_AI_PALETTE[index % CUSTOM_AI_PALETTE.size],
                    supportLevel = support,
                    fallbackWebUrl = family?.fallbackWebUrl,
                    testTag = family?.testTag ?: "ai-chip-$pkg",
                )
            }
        }

        val discovered = ArrayList<AiAssistantTarget>()
        for (family in KNOWN_AI_FAMILIES) {
            // Prefer variant with DIRECT_QUERY support if multiple packages in family exist
            var matchedPkg: String? = null
            var matchedSupport: AiPromptSupportLevel? = null
            for (candidatePkg in family.packages) {
                val sup = supportProbe(candidatePkg) ?: continue
                if (matchedPkg == null || (matchedSupport != AiPromptSupportLevel.DIRECT_QUERY && sup == AiPromptSupportLevel.DIRECT_QUERY)) {
                    matchedPkg = candidatePkg
                    matchedSupport = sup
                }
            }
            if (matchedPkg != null && matchedSupport != null) {
                discovered.add(
                    AiAssistantTarget(
                        id = family.id,
                        label = family.defaultLabel,
                        packageName = matchedPkg,
                        brandColorArgb = family.brandColorArgb,
                        supportLevel = matchedSupport,
                        fallbackWebUrl = family.fallbackWebUrl,
                        testTag = family.testTag,
                    ),
                )
            }
        }

        if (discovered.isNotEmpty()) {
            return discovered.sortedBy { if (it.supportLevel == AiPromptSupportLevel.DIRECT_QUERY) 0 else 1 }
        }

        // Bare device / CI emulator with zero installed AI apps -> web fallback chips
        return listOf(
            AiAssistantTarget(
                id = "gemini",
                label = "Gemini",
                packageName = null,
                brandColorArgb = 0xFF8AB4F8L,
                supportLevel = AiPromptSupportLevel.WEB_FALLBACK,
                fallbackWebUrl = "https://gemini.google.com/app?hl=ru",
                testTag = "ai-chip-gemini",
            ),
            AiAssistantTarget(
                id = "deepseek",
                label = "DeepSeek",
                packageName = null,
                brandColorArgb = 0xFF4FC3F7L,
                supportLevel = AiPromptSupportLevel.WEB_FALLBACK,
                fallbackWebUrl = "https://chat.deepseek.com/",
                testTag = "ai-chip-deepseek",
            ),
        )
    }

    fun detectActiveAiTargets(
        context: Context,
        selectedPackages: List<String>,
        customized: Boolean,
        customNames: Map<String, String> = emptyMap(),
    ): List<AiAssistantTarget> {
        val pm = context.packageManager
        return resolveSearchAiTargets(
            selectedPackages = selectedPackages,
            customized = customized,
            supportProbe = { pkg -> detectAiPromptSupportLevel(pm, pkg) },
            appLabelResolver = { pkg ->
                customNames[pkg]?.takeIf { it.isNotBlank() }
                    ?: runCatching { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg)
            },
        )
    }

    /** Discovers all installed known AI apps on the phone (for quick 1-tap checkboxes in Settings). */
    fun detectInstalledKnownAiApps(
        context: Context,
        customNames: Map<String, String> = emptyMap(),
    ): List<AiAssistantTarget> {
        val pm = context.packageManager
        val list = ArrayList<AiAssistantTarget>()
        for (family in KNOWN_AI_FAMILIES) {
            for (pkg in family.packages) {
                val sup = detectAiPromptSupportLevel(pm, pkg) ?: continue
                val appLabel = customNames[pkg]?.takeIf { it.isNotBlank() }
                    ?: runCatching { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(family.defaultLabel)
                val display = if (family.defaultLabel.equals(appLabel, ignoreCase = true)) {
                    family.defaultLabel
                } else {
                    "${family.defaultLabel} ($appLabel)"
                }
                list.add(
                    AiAssistantTarget(
                        id = "${family.id}_$pkg",
                        label = display,
                        packageName = pkg,
                        brandColorArgb = family.brandColorArgb,
                        supportLevel = sup,
                        fallbackWebUrl = family.fallbackWebUrl,
                        testTag = family.testTag,
                    ),
                )
            }
        }
        return list
    }

    fun askAiTarget(context: Context, target: AiAssistantTarget, prompt: String) {
        HapticsEngine.stage1Snap(context)
        val clean = prompt.trim()
        if (clean.isEmpty()) return
        val pkg = target.packageName
        if (pkg != null) {
            val pm = context.packageManager
            for (candidate in buildDirectAiQueryCandidates(pkg, clean)) {
                if (runCatching { pm.queryIntentActivities(candidate, 0).isNotEmpty() }.getOrDefault(false)) {
                    if (runCatching { context.startActivity(candidate) }.isSuccess) return
                }
            }
            ClipboardAnalyzer.copyInternal(context, "AI Prompt", clean)
            val launchIntent = pm.getLaunchIntentForPackage(pkg)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val toastMsg = when (pkg) {
                PKG_GEMINI -> context.getString(R.string.copied_for_gemini)
                PKG_DEEPSEEK -> context.getString(R.string.copied_for_deepseek)
                else -> context.getString(R.string.copied_for_ai_fmt, target.label)
            }
            if (launchIntent != null && runCatching { context.startActivity(launchIntent) }.isSuccess) {
                Toast.makeText(context, toastMsg, Toast.LENGTH_SHORT).show()
                return
            }
            if (target.fallbackWebUrl != null) {
                Toast.makeText(context, toastMsg, Toast.LENGTH_SHORT).show()
                openUrlAnonymously(context, target.fallbackWebUrl)
                return
            }
        } else if (target.fallbackWebUrl != null) {
            ClipboardAnalyzer.copyInternal(context, "AI Prompt", clean)
            val toastMsg = when (target.id) {
                "gemini" -> context.getString(R.string.copied_for_gemini)
                "deepseek" -> context.getString(R.string.copied_for_deepseek)
                else -> context.getString(R.string.copied_for_ai_fmt, target.label)
            }
            Toast.makeText(context, toastMsg, Toast.LENGTH_SHORT).show()
            openUrlAnonymously(context, target.fallbackWebUrl)
        }
    }

    fun askGemini(context: Context, prompt: String) {
        val target = detectActiveAiTargets(context, listOf(PKG_GEMINI), customized = true).firstOrNull()
            ?: AiAssistantTarget("gemini", "Gemini", null, 0xFF8AB4F8L, AiPromptSupportLevel.WEB_FALLBACK, "https://gemini.google.com/app?hl=ru", "ai-chip-gemini")
        askAiTarget(context, target, prompt)
    }

    fun askDeepSeek(context: Context, prompt: String) {
        val target = detectActiveAiTargets(context, listOf(PKG_DEEPSEEK), customized = true).firstOrNull()
            ?: AiAssistantTarget("deepseek", "DeepSeek", null, 0xFF4FC3F7L, AiPromptSupportLevel.WEB_FALLBACK, "https://chat.deepseek.com/", "ai-chip-deepseek")
        askAiTarget(context, target, prompt)
    }

    data class KnownPhoneMessengerSpec(
        val id: String,
        val defaultLabel: String,
        val packageName: String,
        val brandColorArgb: Long,
        val testTag: String,
        val autoDefaultPriority: Boolean,
    )

    val KNOWN_PHONE_MESSENGERS: List<KnownPhoneMessengerSpec> = listOf(
        KnownPhoneMessengerSpec("max", "MAX", "ru.oneme.app", 0xFFB39DDBL, "phone-hub-max", autoDefaultPriority = true),
        KnownPhoneMessengerSpec("telegram", "Telegram", "org.telegram.messenger", 0xFF4FC3F7L, "phone-hub-telegram", autoDefaultPriority = true),
        KnownPhoneMessengerSpec("telegram_web", "Telegram", "org.telegram.messenger.web", 0xFF4FC3F7L, "phone-hub-telegram", autoDefaultPriority = true),
        KnownPhoneMessengerSpec("telegram_x", "Telegram X", "org.thunderdog.challegram", 0xFF29B6F6L, "phone-hub-telegram-x", autoDefaultPriority = false),
        KnownPhoneMessengerSpec("nekogram", "Nekogram", "tw.nekomimi.nekogram", 0xFF4DD0E1L, "phone-hub-nekogram", autoDefaultPriority = false),
        KnownPhoneMessengerSpec("ayugram", "AyuGram", "com.radolyn.ayugram", 0xFF7986CBL, "phone-hub-ayugram", autoDefaultPriority = false),
        KnownPhoneMessengerSpec("whatsapp", "WhatsApp", "com.whatsapp", 0xFF66BB6AL, "phone-hub-whatsapp", autoDefaultPriority = true),
        // WhatsApp Business is NOT auto-forced by default unless explicitly chosen by user in Settings (or personal WhatsApp is absent)!
        KnownPhoneMessengerSpec("whatsapp_business", "WA Business", "com.whatsapp.w4b", 0xFF26A69AL, "phone-hub-wa-business", autoDefaultPriority = false),
        KnownPhoneMessengerSpec("viber", "Viber", "com.viber.voip", 0xFF9575CDL, "phone-hub-viber", autoDefaultPriority = false),
        KnownPhoneMessengerSpec("signal", "Signal", "org.thoughtcrime.securesms", 0xFF5C85FFL, "phone-hub-signal", autoDefaultPriority = false),
        KnownPhoneMessengerSpec("vk_im", "VK Мессенджер", "com.vk.im", 0xFF42A5F5L, "phone-hub-vkim", autoDefaultPriority = false),
    )

    fun isKnownPhoneMessengerPackage(packageName: String): Boolean =
        KNOWN_PHONE_MESSENGERS.any { it.packageName.equals(packageName, ignoreCase = true) }

    fun resolvePhoneMessengerTargets(
        selectedPackages: List<String>,
        customized: Boolean,
        isPackageInstalled: (String) -> Boolean,
        appLabelResolver: (String) -> String,
    ): List<PhoneMessengerTarget> {
        if (customized) {
            return selectedPackages.distinct().mapIndexedNotNull { idx, pkg ->
                if (!isPackageInstalled(pkg)) return@mapIndexedNotNull null
                val spec = KNOWN_PHONE_MESSENGERS.firstOrNull { it.packageName.equals(pkg, ignoreCase = true) }
                PhoneMessengerTarget(
                    id = spec?.id ?: "msg_$pkg",
                    label = spec?.defaultLabel ?: appLabelResolver(pkg).ifBlank { pkg.substringAfterLast('.') },
                    packageName = pkg,
                    brandColorArgb = spec?.brandColorArgb ?: CUSTOM_AI_PALETTE[idx % CUSTOM_AI_PALETTE.size],
                    testTag = spec?.testTag ?: "phone-hub-$pkg",
                )
            }
        }

        // Smart default: installed MAX + primary Telegram + personal WhatsApp (does NOT clutter WA Business unless personal WA is absent)
        val auto = ArrayList<PhoneMessengerTarget>(3)
        if (isPackageInstalled(PKG_MAX)) {
            auto.add(PhoneMessengerTarget("max", "MAX", PKG_MAX, 0xFFB39DDBL, "phone-hub-max"))
        }
        val tgPkg = TELEGRAM_PACKAGES.firstOrNull(isPackageInstalled)
        if (tgPkg != null) {
            auto.add(PhoneMessengerTarget("telegram", "Telegram", tgPkg, 0xFF4FC3F7L, "phone-hub-telegram"))
        }
        if (isPackageInstalled("com.whatsapp")) {
            auto.add(PhoneMessengerTarget("whatsapp", "WhatsApp", "com.whatsapp", 0xFF66BB6AL, "phone-hub-whatsapp"))
        }

        if (auto.isNotEmpty()) return auto

        // Bare ROM / CI emulator fallback preserving classic 3 buttons
        return listOf(
            PhoneMessengerTarget("max", "MAX", null, 0xFFB39DDBL, "phone-hub-max"),
            PhoneMessengerTarget("telegram", "Telegram", null, 0xFF4FC3F7L, "phone-hub-telegram"),
            PhoneMessengerTarget("whatsapp", "WhatsApp", null, 0xFF66BB6AL, "phone-hub-whatsapp"),
        )
    }

    fun detectActivePhoneMessengers(
        context: Context,
        selectedPackages: List<String>,
        customized: Boolean,
        customNames: Map<String, String> = emptyMap(),
    ): List<PhoneMessengerTarget> {
        val pm = context.packageManager
        return resolvePhoneMessengerTargets(
            selectedPackages = selectedPackages,
            customized = customized,
            isPackageInstalled = { pkg -> runCatching { pm.getPackageInfo(pkg, 0) != null }.getOrDefault(false) },
            appLabelResolver = { pkg ->
                customNames[pkg]?.takeIf { it.isNotBlank() }
                    ?: runCatching { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg)
            },
        )
    }

    fun detectInstalledKnownPhoneMessengers(
        context: Context,
        customNames: Map<String, String> = emptyMap(),
    ): List<PhoneMessengerTarget> {
        val pm = context.packageManager
        return KNOWN_PHONE_MESSENGERS.mapNotNull { spec ->
            val installed = runCatching { pm.getPackageInfo(spec.packageName, 0) != null }.getOrDefault(false)
            if (!installed) return@mapNotNull null
            val label = customNames[spec.packageName]?.takeIf { it.isNotBlank() } ?: spec.defaultLabel
            PhoneMessengerTarget(
                id = spec.id,
                label = label,
                packageName = spec.packageName,
                brandColorArgb = spec.brandColorArgb,
                testTag = spec.testTag,
            )
        }
    }

    fun openContactCardUri(context: Context, lookupUri: Uri?, fallbackPhone: NormalizedPhone?) {
        HapticsEngine.stage1Snap(context)
        if (lookupUri != null) {
            val viewIntent = Intent(Intent.ACTION_VIEW, lookupUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(viewIntent) }.isSuccess) return
        }
        if (fallbackPhone != null) {
            openOrSaveContact(context, fallbackPhone, null)
        }
    }

    fun openContactMessengerAccount(
        context: Context,
        account: ContactMessengerAccount,
        fallbackPhone: NormalizedPhone?,
    ) {
        HapticsEngine.stage1Snap(context)
        val uri = account.dataUri
        val targeted = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, account.mimeType)
            setPackage(account.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(targeted) }.isSuccess) return

        val untargeted = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, account.mimeType)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(untargeted) }.isSuccess) return

        if (fallbackPhone != null) {
            openPhoneInMessengerTarget(
                context = context,
                target = PhoneMessengerTarget(
                    id = account.packageName,
                    label = account.appLabel,
                    packageName = account.packageName,
                    brandColorArgb = account.brandColorArgb,
                    testTag = "contact-msg-${account.packageName}",
                ),
                phone = fallbackPhone,
            )
        }
    }

    /**
     * Resolves all phone-addressable messengers available on this device for Contact Search cards:
     * - If the user explicitly customized Phone Hub messengers, respects their exact list.
     * - Otherwise automatically surfaces ALL installed phone-deep-linkable messengers (`MAX`, primary `Telegram`,
     *   `WhatsApp` or `WA Business`, `Viber`, and `Signal`) so the user can reach a contact in any installed messenger!
     */
    fun resolveContactSearchMessengerTargets(
        selectedPackages: List<String>,
        customized: Boolean,
        isPackageInstalled: (String) -> Boolean,
        appLabelResolver: (String) -> String,
    ): List<PhoneMessengerTarget> {
        if (customized) {
            return resolvePhoneMessengerTargets(selectedPackages, true, isPackageInstalled, appLabelResolver)
        }
        val auto = ArrayList<PhoneMessengerTarget>(5)
        if (isPackageInstalled(PKG_MAX)) {
            auto.add(PhoneMessengerTarget("max", appLabelResolver(PKG_MAX).ifBlank { "MAX" }, PKG_MAX, 0xFFB39DDBL, "phone-hub-max"))
        }
        val tgPkg = TELEGRAM_PACKAGES.firstOrNull(isPackageInstalled)
        if (tgPkg != null) {
            auto.add(PhoneMessengerTarget("telegram", appLabelResolver(tgPkg).ifBlank { "Telegram" }, tgPkg, 0xFF4FC3F7L, "phone-hub-telegram"))
        }
        if (isPackageInstalled("com.whatsapp")) {
            auto.add(PhoneMessengerTarget("whatsapp", appLabelResolver("com.whatsapp").ifBlank { "WhatsApp" }, "com.whatsapp", 0xFF66BB6AL, "phone-hub-whatsapp"))
        } else if (isPackageInstalled("com.whatsapp.w4b")) {
            auto.add(PhoneMessengerTarget("whatsapp_business", appLabelResolver("com.whatsapp.w4b").ifBlank { "WA Business" }, "com.whatsapp.w4b", 0xFF26A69AL, "phone-hub-wa-business"))
        }
        if (isPackageInstalled("com.viber.voip")) {
            auto.add(PhoneMessengerTarget("viber", appLabelResolver("com.viber.voip").ifBlank { "Viber" }, "com.viber.voip", 0xFF9575CDL, "phone-hub-viber"))
        }
        if (isPackageInstalled("org.thoughtcrime.securesms")) {
            auto.add(PhoneMessengerTarget("signal", appLabelResolver("org.thoughtcrime.securesms").ifBlank { "Signal" }, "org.thoughtcrime.securesms", 0xFF5C85FFL, "phone-hub-signal"))
        }
        return auto
    }

    fun detectContactSearchMessengers(
        context: Context,
        selectedPackages: List<String>,
        customized: Boolean,
        customNames: Map<String, String> = emptyMap(),
    ): List<PhoneMessengerTarget> {
        val pm = context.packageManager
        return resolveContactSearchMessengerTargets(
            selectedPackages = selectedPackages,
            customized = customized,
            isPackageInstalled = { pkg -> runCatching { pm.getPackageInfo(pkg, 0) != null }.getOrDefault(false) },
            appLabelResolver = { pkg ->
                customNames[pkg]?.takeIf { it.isNotBlank() }
                    ?: runCatching { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() }.getOrDefault("")
            },
        )
    }

    fun openPhoneInMessengerTarget(context: Context, target: PhoneMessengerTarget, phone: NormalizedPhone) {
        val pkg = target.packageName
        when {
            target.id == "max" || pkg == PKG_MAX -> openInMax(context, phone)
            pkg == null && target.id == "telegram" -> openInTelegram(context, phone)
            pkg == null && target.id == "whatsapp" -> openInWhatsApp(context, phone)
            pkg != null && (pkg in WHATSAPP_PACKAGES || pkg.startsWith("com.whatsapp")) -> {
                HapticsEngine.stage1Snap(context)
                val waUri = Uri.parse("https://wa.me/${phone.digitsWithoutPlus}")
                val targeted = Intent(Intent.ACTION_VIEW, waUri).setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (runCatching { context.startActivity(targeted) }.isSuccess) return
                openInWhatsApp(context, phone)
            }
            pkg != null && (pkg in TELEGRAM_PACKAGES || "telegram" in pkg || "nekogram" in pkg || "ayugram" in pkg || "challegram" in pkg) -> {
                HapticsEngine.stage1Snap(context)
                val tgUri = Uri.parse("tg://resolve?phone=${phone.digitsWithoutPlus}")
                val targeted = Intent(Intent.ACTION_VIEW, tgUri).setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (runCatching { context.startActivity(targeted) }.isSuccess) return
                openInTelegram(context, phone)
            }
            pkg == "com.viber.voip" -> {
                HapticsEngine.stage1Snap(context)
                val viberUri = Uri.parse("viber://contact?number=%2B${phone.digitsWithoutPlus}")
                val targeted = Intent(Intent.ACTION_VIEW, viberUri).setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (runCatching { context.startActivity(targeted) }.isSuccess) return
                val smsFallback = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${phone.e164}")).setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startSafely(context, smsFallback)
            }
            pkg == "org.thoughtcrime.securesms" -> {
                HapticsEngine.stage1Snap(context)
                val sigUri = Uri.parse("sgnl://signal.me/#p/${phone.e164}")
                val sigIntent = Intent(Intent.ACTION_VIEW, sigUri).setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (runCatching { context.startActivity(sigIntent) }.isSuccess) return
                val smsFallback = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${phone.e164}")).setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (runCatching { context.startActivity(smsFallback) }.isSuccess) return
                startSafely(context, Intent(Intent.ACTION_DIAL, Uri.parse("tel:${phone.e164}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            pkg != null -> {
                HapticsEngine.stage1Snap(context)
                val candidates = listOf(
                    Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${phone.e164}")).setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    Intent(Intent.ACTION_DIAL, Uri.parse("tel:${phone.e164}")).setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    Intent(Intent.ACTION_SEND).setType("text/plain").setPackage(pkg).putExtra(Intent.EXTRA_TEXT, phone.e164).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
                for (c in candidates) {
                    if (runCatching { context.startActivity(c) }.isSuccess) return
                }
                ClipboardAnalyzer.copyInternal(context, "Phone", phone.e164)
                val launch = context.packageManager.getLaunchIntentForPackage(pkg)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (launch != null && runCatching { context.startActivity(launch) }.isSuccess) {
                    Toast.makeText(context, context.getString(R.string.copied_for_ai_fmt, target.label), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val KNOWN_ANON_SEARCH_ENGINES: List<AnonSearchEngineSpec> = listOf(
        AnonSearchEngineSpec("google", "Google Анон", "https://www.google.com/search?q=%s&hl=ru", "search-google-anon"),
        AnonSearchEngineSpec("yandex", "Яндекс Анон", "https://ya.ru/search/?text=%s", "search-yandex-anon"),
        AnonSearchEngineSpec("duckduckgo", "DuckDuckGo", "https://duckduckgo.com/?q=%s", "search-ddg-anon"),
        AnonSearchEngineSpec("brave", "Brave Search", "https://search.brave.com/search?q=%s", "search-brave-anon"),
        AnonSearchEngineSpec("startpage", "Startpage", "https://www.startpage.com/sp/search?query=%s", "search-startpage-anon"),
        AnonSearchEngineSpec("bing", "Bing Анон", "https://www.bing.com/search?q=%s", "search-bing-anon"),
        AnonSearchEngineSpec("wikipedia", "Википедия", "https://ru.wikipedia.org/w/index.php?search=%s", "search-wiki-anon"),
    )

    fun resolveActiveAnonSearchEngines(selectedIds: List<String>): List<AnonSearchEngineSpec> {
        val byId = KNOWN_ANON_SEARCH_ENGINES.associateBy { it.id }
        return selectedIds.distinct().mapNotNull { byId[it] }
    }

    fun searchNormallyInBrowser(context: Context, query: String) {
        HapticsEngine.stage1Snap(context)
        val q = query.trim()
        if (q.isEmpty()) return
        val webSearchIntent = Intent(Intent.ACTION_WEB_SEARCH).apply {
            putExtra(SearchManager.QUERY, q)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching {
                context.packageManager.queryIntentActivities(webSearchIntent, 0).isNotEmpty() &&
                    runCatching { context.startActivity(webSearchIntent) }.isSuccess
            }.getOrDefault(false)
        ) {
            return
        }
        val isRu = Locale.getDefault().language.startsWith("ru", ignoreCase = true)
        val fallbackUrl = if (isRu) buildYandexSearchUrl(q) else buildGoogleSearchUrl(q)
        openUrlInVolnaCustomTab(context, fallbackUrl)
    }

    fun openAnonSearchEngine(context: Context, engine: AnonSearchEngineSpec, query: String) {
        val q = query.trim()
        if (q.isEmpty()) return
        val encoded = URLEncoder.encode(q, "UTF-8")
        openUrlAnonymously(context, engine.urlTemplate.replace("%s", encoded))
    }

    fun searchGoogleAnon(context: Context, query: String) {
        val q = query.trim()
        if (q.isEmpty()) return
        openUrlAnonymously(context, buildGoogleSearchUrl(q))
    }

    fun searchYandexAnon(context: Context, query: String) {
        val q = query.trim()
        if (q.isEmpty()) return
        openUrlAnonymously(context, buildYandexSearchUrl(q))
    }

    private val ANY_URI_SCHEME_PREFIX_REGEX = Regex("""^[a-zA-Z][a-zA-Z0-9+.\-]{1,31}://.*$""")

    private val KNOWN_GENERIC_BROWSER_PACKAGES = setOf(
        "android",
        "com.android.systemui",
        "com.android.intentresolver",
        "com.google.android.intentresolver",
        "com.android.chrome",
        "com.chrome.beta",
        "com.chrome.dev",
        "com.chrome.canary",
        "org.chromium.chrome",
        "org.cromite.cromite",
        "org.mozilla.firefox",
        "org.mozilla.fenix",
        "org.mozilla.firefox_beta",
        "org.mozilla.focus",
        "com.yandex.browser",
        "com.yandex.browser.lite",
        "com.opera.browser",
        "com.opera.mini.native",
        "com.opera.gx",
        "com.brave.browser",
        "com.microsoft.emmx",
        "com.sec.android.app.sbrowser",
        "com.vivaldi.browser",
        "com.duckduckgo.mobile.android",
        "com.kiwibrowser.browser",
        "com.UCMobile.intl",
        "com.mi.globalbrowser",
        "com.android.browser",
        "com.huawei.browser",
        "com.heytap.browser",
        "com.vivo.browser",
    )

    fun normalizeHttpUrl(url: String): String {
        val clean = url.trim().removeSurrounding("<", ">").trimEnd(',', ';')
        return if (ANY_URI_SCHEME_PREFIX_REGEX.matches(clean)) {
            clean
        } else {
            "https://$clean"
        }
    }

    /**
     * Pure unit-testable filter separating specialized native deep-link handler apps (Telegram, YouTube, Ozon,
     * VK, GitHub, Google Drive, Avito, etc.) from generic web browsers and Android system intent resolvers.
     */
    fun resolveDeepLinkHandlerPackages(
        candidatePackages: List<String>,
        genericBrowserPackages: Set<String>,
        selfPackage: String,
    ): List<String> {
        val result = ArrayList<String>(4)
        val seen = HashSet<String>()
        for (rawPkg in candidatePackages) {
            val pkg = rawPkg.trim()
            if (pkg.isEmpty() || pkg == selfPackage) continue
            if (pkg in genericBrowserPackages || pkg in KNOWN_GENERIC_BROWSER_PACKAGES) continue
            if (seen.add(pkg)) {
                result.add(pkg)
                if (result.size >= 4) break
            }
        }
        return result
    }

    /**
     * Discovers installed native Android apps capable of opening [url] directly (both `https://...` App Links
     * and custom-scheme deep links like `tg://...`, `vk://...`, `spotify://...`, `market://...`).
     */
    fun detectDeepLinkHandlerApps(
        context: Context,
        url: String,
        customNames: Map<String, String> = emptyMap(),
    ): List<DeepLinkAppTarget> {
        val effectiveUrl = normalizeHttpUrl(url)
        val uri = runCatching { Uri.parse(effectiveUrl) }.getOrNull() ?: return emptyList()
        val schemeLow = uri.scheme?.lowercase(Locale.ROOT).orEmpty()
        if (schemeLow.isEmpty()) return emptyList()

        val pm = context.packageManager
        val selfPkg = context.packageName
        val isHttp = schemeLow == "http" || schemeLow == "https"

        val genericBrowsers = if (isHttp) {
            val browserProbe = Intent(Intent.ACTION_VIEW, Uri.parse("https://volna-generic-browser-probe.invalid/"))
                .addCategory(Intent.CATEGORY_BROWSABLE)
            val found = HashSet<String>()
            runCatching { pm.queryIntentActivities(browserProbe, PackageManager.MATCH_ALL) }
                .getOrDefault(emptyList())
                .mapNotNullTo(found) { it.activityInfo?.packageName }
            runCatching { pm.queryIntentActivities(browserProbe, 0) }
                .getOrDefault(emptyList())
                .mapNotNullTo(found) { it.activityInfo?.packageName }
            found
        } else {
            emptySet()
        }

        val candidates = ArrayList<String>(8)
        val probes = listOf(
            Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE),
            Intent(Intent.ACTION_VIEW, uri),
        )
        for (probe in probes) {
            runCatching { pm.queryIntentActivities(probe, PackageManager.MATCH_ALL) }
                .getOrDefault(emptyList())
                .forEach { ri -> ri.activityInfo?.packageName?.let(candidates::add) }
            runCatching { pm.queryIntentActivities(probe, 0) }
                .getOrDefault(emptyList())
                .forEach { ri -> ri.activityInfo?.packageName?.let(candidates::add) }
        }

        val matchedPkgs = resolveDeepLinkHandlerPackages(
            candidatePackages = candidates,
            genericBrowserPackages = genericBrowsers,
            selfPackage = selfPkg,
        )
        return matchedPkgs.map { pkg ->
            val label = customNames[pkg]?.takeIf { it.isNotBlank() }
                ?: runCatching { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString().trim() }.getOrDefault("")
                    .ifBlank { pkg.substringAfterLast('.') }
            DeepLinkAppTarget(
                packageName = pkg,
                label = label,
                testTag = "deeplink-open-$pkg",
            )
        }
    }

    fun openDeepLinkInApp(
        context: Context,
        target: DeepLinkAppTarget,
        url: String,
    ) {
        HapticsEngine.stage1Snap(context)
        val effectiveUrl = normalizeHttpUrl(url)
        val uri = runCatching { Uri.parse(effectiveUrl) }.getOrNull() ?: return
        val candidates = listOf(
            Intent(Intent.ACTION_VIEW, uri)
                .addCategory(Intent.CATEGORY_BROWSABLE)
                .setPackage(target.packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            Intent(Intent.ACTION_VIEW, uri)
                .setPackage(target.packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        for (intent in candidates) {
            if (runCatching { context.startActivity(intent); true }.getOrDefault(false)) {
                return
            }
        }
        openUrlNormally(context, effectiveUrl)
    }

    /**
     * Opens an HTTP(S) URL explicitly in the user's browser even when a verified App Link handler is installed,
     * so tapping `В браузере` next to `Открыть в <App>` gives the user a genuine browser choice!
     */
    fun openUrlExplicitlyInBrowser(context: Context, url: String) {
        HapticsEngine.stage1Snap(context)
        val normalizedUrl = normalizeHttpUrl(url)
        val uri = runCatching { Uri.parse(normalizedUrl) }.getOrNull() ?: return
        val pm = context.packageManager
        val probe = Intent(Intent.ACTION_VIEW, Uri.parse("https://volna-generic-browser-probe.invalid/"))
            .addCategory(Intent.CATEGORY_BROWSABLE)
        val defaultBrowserPkg = runCatching {
            pm.resolveActivity(probe, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
        }.getOrNull()?.takeIf {
            it.isNotBlank() && it != "android" && !it.contains("intentresolver", ignoreCase = true)
        } ?: runCatching {
            pm.queryIntentActivities(probe, PackageManager.MATCH_ALL)
                .firstNotNullOfOrNull { ri ->
                    ri.activityInfo?.packageName?.takeIf {
                        it != "android" && !it.contains("intentresolver", ignoreCase = true)
                    }
                }
        }.getOrNull()

        if (defaultBrowserPkg != null) {
            val browserIntent = Intent(Intent.ACTION_VIEW, uri)
                .addCategory(Intent.CATEGORY_BROWSABLE)
                .setPackage(defaultBrowserPkg)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(browserIntent); true }.getOrDefault(false)) {
                return
            }
        }
        openUrlNormally(context, normalizedUrl)
    }

    /**
     * Opens a URL directly in the user's normal default browser (preserving sessions/cookies)
     * or native deep-link handling app (YouTube, Telegram, GitHub, Maps, etc.).
     */
    fun openUrlNormally(context: Context, url: String) {
        HapticsEngine.stage1Snap(context)
        val normalizedUrl = normalizeHttpUrl(url)
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalizedUrl))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startSafely(context, intent)
    }

    data class VolnaCustomTabColors(
        val toolbarArgb: Int,
        val secondaryToolbarArgb: Int,
        val navigationBarArgb: Int,
        val dividerArgb: Int,
        val colorScheme: Int,
    )

    /** Maps Volna's active host theme tokens to Chromium / Firefox / Yandex Custom Tabs chrome colors. */
    fun resolveVolnaCustomTabColors(tokens: VolnaHostThemeTokens): VolnaCustomTabColors =
        VolnaCustomTabColors(
            toolbarArgb = tokens.cardSolidSurfaceArgb,
            secondaryToolbarArgb = tokens.cardSolidSurfaceArgb,
            navigationBarArgb = tokens.cardSolidSurfaceArgb,
            dividerArgb = tokens.borderRimArgb,
            // androidx.browser.customtabs.CustomTabsIntent: COLOR_SCHEME_LIGHT = 1, COLOR_SCHEME_DARK = 2
            colorScheme = if (tokens.isDarkTheme) 2 else 1,
        )

    fun applyVolnaCustomTabTheme(context: Context, intent: Intent): Intent {
        val colors = resolveVolnaCustomTabColors(VolnaHostThemeProvider.currentTokens(context))
        val colorBundle = Bundle().apply {
            putInt("android.support.customtabs.extra.TOOLBAR_COLOR", colors.toolbarArgb)
            putInt("android.support.customtabs.extra.SECONDARY_TOOLBAR_COLOR", colors.secondaryToolbarArgb)
            putInt("androidx.browser.customtabs.extra.NAVIGATION_BAR_COLOR", colors.navigationBarArgb)
            putInt("androidx.browser.customtabs.extra.NAVIGATION_BAR_DIVIDER_COLOR", colors.dividerArgb)
        }
        intent.putExtra("androidx.browser.customtabs.extra.COLOR_SCHEME", colors.colorScheme)
        intent.putExtra("android.support.customtabs.extra.TOOLBAR_COLOR", colors.toolbarArgb)
        intent.putExtra("android.support.customtabs.extra.SECONDARY_TOOLBAR_COLOR", colors.secondaryToolbarArgb)
        intent.putExtra("androidx.browser.customtabs.extra.NAVIGATION_BAR_COLOR", colors.navigationBarArgb)
        intent.putExtra("androidx.browser.customtabs.extra.NAVIGATION_BAR_DIVIDER_COLOR", colors.dividerArgb)
        intent.putExtra("androidx.browser.customtabs.extra.COLOR_SCHEME_PARAMS", Bundle().apply {
            putBundle("1", colorBundle)
            putBundle("2", colorBundle)
        })
        return intent
    }

    /** Opens an HTTP(S) web search / fallback page inside a Volna-tinted Custom Tab matching live Dark/Light glass chrome. */
    fun openUrlInVolnaCustomTab(context: Context, url: String) {
        HapticsEngine.stage1Snap(context)
        val normalizedUrl = normalizeHttpUrl(url)
        val uri = Uri.parse(normalizedUrl)
        val tabIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            putExtras(Bundle().apply { putBinder("android.support.customtabs.extra.SESSION", null) })
            putExtra("androidx.browser.customtabs.extra.SHARE_STATE", 1)
            putExtra("android.support.customtabs.extra.ENABLE_URLBAR_HIDING", true)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        applyVolnaCustomTabTheme(context, tabIntent)
        startSafely(context, tabIntent)
    }

    fun openUrlAnonymously(context: Context, url: String) {
        HapticsEngine.stage1Snap(context)
        val normalizedUrl = normalizeHttpUrl(url)
        val uri = Uri.parse(normalizedUrl)
        val pm = context.packageManager

        val firefoxPkg = findInstalledPackage(pm, FIREFOX_PACKAGES)
        if (firefoxPkg != null) {
            val fxIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                setPackage(firefoxPkg)
                putExtra("private_browsing_mode", true)
                putExtra("open_to_browser", true)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_HISTORY)
            }
            applyVolnaCustomTabTheme(context, fxIntent)
            if (runCatching { context.startActivity(fxIntent) }.isSuccess) return
        }

        val ephemeralTab = Intent(Intent.ACTION_VIEW, uri).apply {
            putExtras(
                Bundle().apply {
                    putBinder("android.support.customtabs.extra.SESSION", null)
                },
            )
            putExtra("androidx.browser.customtabs.extra.SHARE_STATE", 2)
            putExtra("android.support.customtabs.extra.ENABLE_URLBAR_HIDING", true)
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_NO_HISTORY or
                    Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS,
            )
        }
        applyVolnaCustomTabTheme(context, ephemeralTab)
        startSafely(context, ephemeralTab)
    }

    fun buildGoogleSearchUrl(query: String): String =
        "https://www.google.com/search?q=${URLEncoder.encode(query.trim(), "UTF-8")}&hl=ru"

    fun buildYandexSearchUrl(query: String): String =
        "https://ya.ru/search/?text=${URLEncoder.encode(query.trim(), "UTF-8")}"

    fun resolveUnknownPhoneLookupUrl(
        phone: NormalizedPhone,
        preferredEngineIds: List<String> = emptyList(),
        localeLanguage: String = Locale.getDefault().language,
    ): String {
        val useYandex = when {
            preferredEngineIds.isNotEmpty() && "yandex" !in preferredEngineIds -> false
            preferredEngineIds.firstOrNull() == "yandex" -> true
            phone.e164.startsWith("+7") || localeLanguage.startsWith("ru", ignoreCase = true) -> true
            else -> false
        }
        return if (useYandex) buildYandexSearchUrl(phone.e164) else buildGoogleSearchUrl(phone.e164)
    }

    /** Opens a 1-tap web Caller-ID / spam lookup for an unknown incoming phone number inside a Volna-tinted Custom Tab. */
    fun lookupUnknownPhoneOnWeb(
        context: Context,
        phone: NormalizedPhone,
        preferredEngineIds: List<String> = emptyList(),
    ) {
        val url = resolveUnknownPhoneLookupUrl(phone, preferredEngineIds)
        openUrlInVolnaCustomTab(context, url)
    }

    /**
     * Copies [phone] internally (suppressing duplicate Volna clipboard cards) and opens Android's official
     * `TelecomManager.createManageBlockedNumbersIntent()` Blocked Numbers screen (zero permissions required),
     * with OEM AntiSpam & Dialer fallbacks.
     */
    fun openSystemBlockNumberScreen(context: Context, phone: NormalizedPhone) {
        HapticsEngine.stage1Snap(context)
        ClipboardAnalyzer.copyInternal(context, "BlockedPhone", phone.e164)
        Toast.makeText(
            context,
            context.getString(R.string.unknown_call_block_copied_toast, phone.displayFormatted),
            Toast.LENGTH_LONG,
        ).show()

        val telecomIntent = runCatching {
            context.getSystemService(android.telecom.TelecomManager::class.java)
                ?.createManageBlockedNumbersIntent()
                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }.getOrNull()
        if (telecomIntent != null && runCatching { context.startActivity(telecomIntent) }.isSuccess) {
            return
        }

        val miuiFirewall = Intent("miui.intent.action.SET_FIREWALL")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { context.startActivity(miuiFirewall) }.isSuccess) {
            return
        }

        val dialFallback = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${phone.e164}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startSafely(context, dialFallback)
    }

    private fun findInstalledPackage(pm: PackageManager, candidates: List<String>): String? {
        for (pkg in candidates) {
            val exists = runCatching { pm.getPackageInfo(pkg, 0) != null }.getOrDefault(false)
            if (exists) return pkg
        }
        return null
    }

    private fun startSafely(context: Context, intent: Intent) {
        runCatching { context.startActivity(intent) }
            .onFailure { Toast.makeText(context, R.string.no_app_can, Toast.LENGTH_SHORT).show() }
    }

    data class KnownEmailFamily(
        val id: String,
        val defaultLabel: String,
        val packages: List<String>,
        val brandColorArgb: Long,
        val testTag: String,
    )

    val KNOWN_EMAIL_FAMILIES: List<KnownEmailFamily> = listOf(
        KnownEmailFamily(
            id = "gmail",
            defaultLabel = "Gmail",
            packages = listOf("com.google.android.gm", "com.google.android.gm.lite"),
            brandColorArgb = 0xFFEA4335L,
            testTag = "email-hub-gmail",
        ),
        KnownEmailFamily(
            id = "yandex_mail",
            defaultLabel = "Яндекс Почта",
            packages = listOf("ru.yandex.mail"),
            brandColorArgb = 0xFFFFCC00L,
            testTag = "email-hub-yandex",
        ),
        KnownEmailFamily(
            id = "mail_ru",
            defaultLabel = "Почта Mail.ru",
            packages = listOf("ru.mail.mailapp", "com.vk.mail"),
            brandColorArgb = 0xFF005FF9L,
            testTag = "email-hub-mailru",
        ),
        KnownEmailFamily(
            id = "outlook",
            defaultLabel = "Outlook",
            packages = listOf("com.microsoft.office.outlook"),
            brandColorArgb = 0xFF0078D4L,
            testTag = "email-hub-outlook",
        ),
        KnownEmailFamily(
            id = "thunderbird",
            defaultLabel = "Thunderbird",
            packages = listOf("net.thunderbird.android", "com.fsck.k9"),
            brandColorArgb = 0xFF0A84FFL,
            testTag = "email-hub-thunderbird",
        ),
        KnownEmailFamily(
            id = "proton_mail",
            defaultLabel = "Proton Mail",
            packages = listOf("ch.protonmail.android"),
            brandColorArgb = 0xFF6D4AFFL,
            testTag = "email-hub-proton",
        ),
        KnownEmailFamily(
            id = "spark",
            defaultLabel = "Spark",
            packages = listOf("com.readdle.spark"),
            brandColorArgb = 0xFF2979FFL,
            testTag = "email-hub-spark",
        ),
        KnownEmailFamily(
            id = "samsung_email",
            defaultLabel = "Samsung Email",
            packages = listOf("com.samsung.android.email.provider"),
            brandColorArgb = 0xFFEF5350L,
            testTag = "email-hub-samsung",
        ),
        KnownEmailFamily(
            id = "fairemail",
            defaultLabel = "FairEmail",
            packages = listOf("eu.faircode.email"),
            brandColorArgb = 0xFF26A69AL,
            testTag = "email-hub-fairemail",
        ),
        KnownEmailFamily(
            id = "bluemail",
            defaultLabel = "BlueMail",
            packages = listOf("me.bluemail.mail"),
            brandColorArgb = 0xFF1E88E5L,
            testTag = "email-hub-bluemail",
        ),
        KnownEmailFamily(
            id = "aquamail",
            defaultLabel = "Aqua Mail",
            packages = listOf("org.kman.AquaMail"),
            brandColorArgb = 0xFF00ACC1L,
            testTag = "email-hub-aquamail",
        ),
        KnownEmailFamily(
            id = "fastmail",
            defaultLabel = "Fastmail",
            packages = listOf("com.fastmail.app"),
            brandColorArgb = 0xFF3B82F6L,
            testTag = "email-hub-fastmail",
        ),
        KnownEmailFamily(
            id = "tuta_mail",
            defaultLabel = "Tuta Mail",
            packages = listOf("de.tutao.tutanota"),
            brandColorArgb = 0xFFD93025L,
            testTag = "email-hub-tuta",
        ),
    )

    private val NON_EMAIL_BROWSER_OR_RESOLVER_PKGS = setOf(
        "android",
        "com.android.systemui",
        "com.android.intentresolver",
        "com.google.android.intentresolver",
        "com.android.chrome",
        "org.mozilla.firefox",
        "org.mozilla.fenix",
        "org.mozilla.firefox_beta",
        "org.mozilla.focus",
        "com.yandex.browser",
        "com.opera.browser",
        "com.brave.browser",
        "com.microsoft.emmx",
        "com.sec.android.app.sbrowser",
        "com.vivaldi.browser",
    )

    private val EXTRA_EMAIL_PALETTE = longArrayOf(
        0xFF38BDF8L,
        0xFF818CF8L,
        0xFF34D399L,
        0xFFF59E0BL,
        0xFFF472B6L,
    )

    fun resolveInstalledEmailTargets(
        isPackageInstalled: (String) -> Boolean,
        mailtoPackages: List<String>,
        appLabelResolver: (String) -> String,
        fallbackActionLabel: String,
    ): List<EmailClientTarget> {
        val result = ArrayList<EmailClientTarget>(6)
        val seenPkgs = LinkedHashSet<String>()

        for (fam in KNOWN_EMAIL_FAMILIES) {
            val installedPkg = fam.packages.firstOrNull { isPackageInstalled(it) || it in mailtoPackages }
            if (installedPkg != null && seenPkgs.add(installedPkg)) {
                val resolvedName = appLabelResolver(installedPkg).trim().ifBlank { fam.defaultLabel }
                result.add(
                    EmailClientTarget(
                        id = fam.id,
                        label = resolvedName,
                        packageName = installedPkg,
                        brandColorArgb = fam.brandColorArgb,
                        testTag = fam.testTag,
                    ),
                )
            }
        }

        var extraIdx = 0
        for (rawPkg in mailtoPackages) {
            val pkg = rawPkg.trim()
            if (pkg.isEmpty() || pkg in seenPkgs || pkg in NON_EMAIL_BROWSER_OR_RESOLVER_PKGS) continue
            seenPkgs.add(pkg)
            val resolvedName = appLabelResolver(pkg).trim().ifBlank { pkg.substringAfterLast('.') }
            result.add(
                EmailClientTarget(
                    id = "mailto_$pkg",
                    label = resolvedName,
                    packageName = pkg,
                    brandColorArgb = EXTRA_EMAIL_PALETTE[extraIdx % EXTRA_EMAIL_PALETTE.size],
                    testTag = "email-hub-extra-$pkg",
                ),
            )
            extraIdx++
        }

        if (result.isEmpty()) {
            result.add(
                EmailClientTarget(
                    id = "mailto_system_default",
                    label = fallbackActionLabel,
                    packageName = null,
                    brandColorArgb = 0xFF38BDF8L,
                    testTag = "email-hub-default",
                ),
            )
        }
        return result
    }

    fun detectInstalledEmailClients(
        context: Context,
        customNames: Map<String, String> = emptyMap(),
    ): List<EmailClientTarget> {
        val pm = context.packageManager
        val probeUri = Uri.fromParts("mailto", "mail@example.com", null)
        val discoveredPkgs = LinkedHashSet<String>()
        listOf(
            Intent(Intent.ACTION_SENDTO, probeUri),
            Intent(Intent.ACTION_VIEW, probeUri),
        ).forEach { intent ->
            runCatching { pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY) }
                .getOrDefault(emptyList())
                .mapNotNullTo(discoveredPkgs) { it.activityInfo?.packageName }
            runCatching { pm.queryIntentActivities(intent, 0) }
                .getOrDefault(emptyList())
                .mapNotNullTo(discoveredPkgs) { it.activityInfo?.packageName }
        }
        discoveredPkgs.remove(context.packageName)

        return resolveInstalledEmailTargets(
            isPackageInstalled = { pkg ->
                runCatching { pm.getPackageInfo(pkg, 0) != null }.getOrDefault(false)
            },
            mailtoPackages = discoveredPkgs.toList(),
            appLabelResolver = { pkg ->
                customNames[pkg]?.takeIf { it.isNotBlank() }
                    ?: runCatching { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() }.getOrDefault("")
            },
            fallbackActionLabel = context.getString(R.string.email_compose_default),
        )
    }

    fun composeEmailInClient(
        context: Context,
        target: EmailClientTarget?,
        email: NormalizedEmail,
    ) {
        HapticsEngine.stage1Snap(context)
        val mailtoUri = Uri.fromParts("mailto", email.address, null)
        fun Intent.populateEmailExtras(): Intent {
            putExtra(Intent.EXTRA_EMAIL, arrayOf(email.address))
            if (email.subject.isNotBlank()) putExtra(Intent.EXTRA_SUBJECT, email.subject)
            if (email.body.isNotBlank()) putExtra(Intent.EXTRA_TEXT, email.body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return this
        }

        val pkg = target?.packageName
        if (!pkg.isNullOrBlank()) {
            val candidates = listOf(
                Intent(Intent.ACTION_SENDTO, mailtoUri).setPackage(pkg).populateEmailExtras(),
                Intent(Intent.ACTION_VIEW, mailtoUri).setPackage(pkg).populateEmailExtras(),
                Intent(Intent.ACTION_SEND).apply {
                    type = "message/rfc822"
                    setPackage(pkg)
                    populateEmailExtras()
                },
            )
            for (candidate in candidates) {
                if (runCatching { context.startActivity(candidate); true }.getOrDefault(false)) {
                    return
                }
            }
        }

        val systemSendTo = Intent(Intent.ACTION_SENDTO, mailtoUri).populateEmailExtras()
        if (runCatching { context.startActivity(systemSendTo); true }.getOrDefault(false)) {
            return
        }
        val systemView = Intent(Intent.ACTION_VIEW, mailtoUri).populateEmailExtras()
        if (runCatching { context.startActivity(systemView); true }.getOrDefault(false)) {
            return
        }
        Toast.makeText(context, R.string.not_available, Toast.LENGTH_SHORT).show()
    }

    fun openOrSaveEmailContact(
        context: Context,
        email: NormalizedEmail,
        contact: ResolvedContact?,
    ) {
        HapticsEngine.stage1Snap(context)
        if (contact?.lookupUri != null) {
            val viewIntent = Intent(Intent.ACTION_VIEW, contact.lookupUri)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(viewIntent); true }.getOrDefault(false)) {
                return
            }
        }
        val insertIntent = Intent(ContactsContract.Intents.Insert.ACTION).apply {
            type = ContactsContract.RawContacts.CONTENT_TYPE
            putExtra(ContactsContract.Intents.Insert.EMAIL, email.address)
            if (email.headerName.isNotBlank()) {
                putExtra(ContactsContract.Intents.Insert.NAME, email.headerName)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (!runCatching { context.startActivity(insertIntent); true }.getOrDefault(false)) {
            Toast.makeText(context, R.string.not_available, Toast.LENGTH_SHORT).show()
        }
    }

    // ================= @USERNAME SOCIAL & MESSENGER HANDLE ROUTERS =================

    data class KnownSocialHandleFamily(
        val id: String,
        val defaultLabel: String,
        val packages: List<String>,
        val brandColorArgb: Long,
        val webUrlTemplate: String,
        val nativeDeepLinkTemplate: String? = null,
        val webFallbackDefault: Boolean = false,
        val testTag: String,
    )

    val KNOWN_SOCIAL_HANDLE_FAMILIES: List<KnownSocialHandleFamily> = listOf(
        KnownSocialHandleFamily(
            id = "telegram",
            defaultLabel = "Telegram",
            packages = listOf(
                "org.telegram.messenger",
                "org.telegram.messenger.web",
                "org.thunderdog.challegram",
                "tw.nekomimi.nekogram",
                "com.radolyn.ayugram",
            ),
            brandColorArgb = 0xFF29B6F6L,
            webUrlTemplate = "https://t.me/%s",
            nativeDeepLinkTemplate = "tg://resolve?domain=%s",
            webFallbackDefault = true,
            testTag = "handle-hub-telegram",
        ),
        KnownSocialHandleFamily(
            id = "vk",
            defaultLabel = "ВКонтакте",
            packages = listOf("com.vkontakte.android"),
            brandColorArgb = 0xFF0077FFL,
            webUrlTemplate = "https://vk.com/%s",
            nativeDeepLinkTemplate = "vk://vk.com/%s",
            webFallbackDefault = true,
            testTag = "handle-hub-vk",
        ),
        KnownSocialHandleFamily(
            id = "vk_im",
            defaultLabel = "VK Мессенджер",
            packages = listOf("com.vk.im"),
            brandColorArgb = 0xFF3B82F6L,
            webUrlTemplate = "https://vk.me/%s",
            nativeDeepLinkTemplate = "vk://vk.me/%s",
            webFallbackDefault = false,
            testTag = "handle-hub-vkim",
        ),
        KnownSocialHandleFamily(
            id = "x_twitter",
            defaultLabel = "X (Twitter)",
            packages = listOf("com.twitter.android", "com.twitter.android.lite"),
            brandColorArgb = 0xFF94A3B8L,
            webUrlTemplate = "https://x.com/%s",
            nativeDeepLinkTemplate = "twitter://user?screen_name=%s",
            webFallbackDefault = true,
            testTag = "handle-hub-x",
        ),
        KnownSocialHandleFamily(
            id = "instagram",
            defaultLabel = "Instagram",
            packages = listOf("com.instagram.android", "com.instagram.lite"),
            brandColorArgb = 0xFFE1306CL,
            webUrlTemplate = "https://www.instagram.com/%s/",
            nativeDeepLinkTemplate = "http://instagram.com/_u/%s",
            webFallbackDefault = false,
            testTag = "handle-hub-instagram",
        ),
        KnownSocialHandleFamily(
            id = "facebook",
            defaultLabel = "Facebook",
            packages = listOf("com.facebook.katana", "com.facebook.lite"),
            brandColorArgb = 0xFF1877F2L,
            webUrlTemplate = "https://www.facebook.com/%s",
            nativeDeepLinkTemplate = null,
            webFallbackDefault = true,
            testTag = "handle-hub-facebook",
        ),
        KnownSocialHandleFamily(
            id = "fb_messenger",
            defaultLabel = "Messenger",
            packages = listOf("com.facebook.orca"),
            brandColorArgb = 0xFF00B2FFL,
            webUrlTemplate = "https://m.me/%s",
            nativeDeepLinkTemplate = null,
            webFallbackDefault = false,
            testTag = "handle-hub-fbmessenger",
        ),
        KnownSocialHandleFamily(
            id = "threads",
            defaultLabel = "Threads",
            packages = listOf("com.instagram.barcelona"),
            brandColorArgb = 0xFFA78BFAL,
            webUrlTemplate = "https://www.threads.net/@%s",
            nativeDeepLinkTemplate = null,
            webFallbackDefault = false,
            testTag = "handle-hub-threads",
        ),
        KnownSocialHandleFamily(
            id = "tiktok",
            defaultLabel = "TikTok",
            packages = listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill"),
            brandColorArgb = 0xFFFE2C55L,
            webUrlTemplate = "https://www.tiktok.com/@%s",
            nativeDeepLinkTemplate = null,
            webFallbackDefault = false,
            testTag = "handle-hub-tiktok",
        ),
        KnownSocialHandleFamily(
            id = "youtube",
            defaultLabel = "YouTube",
            packages = listOf("com.google.android.youtube"),
            brandColorArgb = 0xFFFF4444L,
            webUrlTemplate = "https://www.youtube.com/@%s",
            nativeDeepLinkTemplate = null,
            webFallbackDefault = false,
            testTag = "handle-hub-youtube",
        ),
        KnownSocialHandleFamily(
            id = "github",
            defaultLabel = "GitHub",
            packages = listOf("com.github.android"),
            brandColorArgb = 0xFF8B949EL,
            webUrlTemplate = "https://github.com/%s",
            nativeDeepLinkTemplate = null,
            webFallbackDefault = false,
            testTag = "handle-hub-github",
        ),
        KnownSocialHandleFamily(
            id = "twitch",
            defaultLabel = "Twitch",
            packages = listOf("tv.twitch.android.app"),
            brandColorArgb = 0xFF9146FFL,
            webUrlTemplate = "https://www.twitch.tv/%s",
            nativeDeepLinkTemplate = "twitch://stream/%s",
            webFallbackDefault = false,
            testTag = "handle-hub-twitch",
        ),
        KnownSocialHandleFamily(
            id = "reddit",
            defaultLabel = "Reddit",
            packages = listOf("com.reddit.frontpage"),
            brandColorArgb = 0xFFFF5722L,
            webUrlTemplate = "https://www.reddit.com/user/%s",
            nativeDeepLinkTemplate = null,
            webFallbackDefault = false,
            testTag = "handle-hub-reddit",
        ),
    )

    fun resolveSocialHandleTargets(
        handle: NormalizedSocialHandle,
        isPackageInstalled: (String) -> Boolean,
        appLabelResolver: (String) -> String,
    ): List<SocialHandleTarget> {
        val encoded = URLEncoder.encode(handle.username, "UTF-8")
        val installedTargets = ArrayList<SocialHandleTarget>(8)
        for (fam in KNOWN_SOCIAL_HANDLE_FAMILIES) {
            val pkg = fam.packages.firstOrNull(isPackageInstalled) ?: continue
            val label = appLabelResolver(pkg).trim().ifBlank { fam.defaultLabel }
            installedTargets.add(
                SocialHandleTarget(
                    id = fam.id,
                    label = label,
                    packageName = pkg,
                    brandColorArgb = fam.brandColorArgb,
                    profileUrl = fam.webUrlTemplate.replace("%s", encoded),
                    nativeDeepLink = fam.nativeDeepLinkTemplate?.replace("%s", encoded),
                    testTag = fam.testTag,
                ),
            )
        }
        if (installedTargets.isNotEmpty()) return installedTargets

        return KNOWN_SOCIAL_HANDLE_FAMILIES
            .filter { it.webFallbackDefault }
            .map { fam ->
                SocialHandleTarget(
                    id = "web_${fam.id}",
                    label = fam.defaultLabel,
                    packageName = null,
                    brandColorArgb = fam.brandColorArgb,
                    profileUrl = fam.webUrlTemplate.replace("%s", encoded),
                    nativeDeepLink = null,
                    testTag = fam.testTag,
                )
            }
    }

    fun detectSocialHandleTargets(
        context: Context,
        handle: NormalizedSocialHandle,
        customNames: Map<String, String> = emptyMap(),
    ): List<SocialHandleTarget> {
        val pm = context.packageManager
        return resolveSocialHandleTargets(
            handle = handle,
            isPackageInstalled = { pkg ->
                runCatching { pm.getPackageInfo(pkg, 0) != null }.getOrDefault(false)
            },
            appLabelResolver = { pkg ->
                customNames[pkg]?.takeIf { it.isNotBlank() }
                    ?: runCatching { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() }.getOrDefault("")
            },
        )
    }

    fun openSocialHandleTarget(
        context: Context,
        target: SocialHandleTarget,
        handle: NormalizedSocialHandle,
    ) {
        HapticsEngine.stage1Snap(context)
        val pkg = target.packageName
        if (!pkg.isNullOrBlank()) {
            val candidates = buildList {
                if (!target.nativeDeepLink.isNullOrBlank()) {
                    add(
                        Intent(Intent.ACTION_VIEW, Uri.parse(target.nativeDeepLink))
                            .setPackage(pkg)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
                add(
                    Intent(Intent.ACTION_VIEW, Uri.parse(target.profileUrl))
                        .setPackage(pkg)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
            for (intent in candidates) {
                if (runCatching { context.startActivity(intent); true }.getOrDefault(false)) {
                    return
                }
            }
        }
        if (!target.nativeDeepLink.isNullOrBlank()) {
            val genericDeep = Intent(Intent.ACTION_VIEW, Uri.parse(target.nativeDeepLink))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(genericDeep); true }.getOrDefault(false)) {
                return
            }
        }
        openUrlNormally(context, target.profileUrl)
    }
}
