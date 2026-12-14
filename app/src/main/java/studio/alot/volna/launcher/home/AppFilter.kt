package studio.alot.volna.launcher.home

import studio.alot.volna.launcher.core.AppEntry
import studio.alot.volna.launcher.core.LauncherConfig
import studio.alot.volna.launcher.core.RuEnSearchMatcher

/** Which apps the drawer shows, ranked via 3-layer RU <-> EN [RuEnSearchMatcher]. */
fun visibleInDrawer(apps: List<AppEntry>, config: LauncherConfig, query: String): List<AppEntry> {
    if (query.isBlank()) {
        return apps.filter { app ->
            app.packageName !in config.drawer.hidden &&
                app.packageName !in config.hiddenNow &&
                (config.drawer.only.isEmpty() || app.packageName in config.drawer.only)
        }
    }
    val privateSet = config.drawer.privateApps.toSet()
    val searchable = apps.filter { app ->
        app.packageName !in privateSet &&
            (config.drawer.only.isEmpty() || app.packageName in config.drawer.only)
    }
    return RuEnSearchMatcher.rankItems(
        items = searchable,
        query = query,
        originalLabel = { it.label },
        packageName = { it.packageName },
    ).map { it.item }
}

/** Whether a label matches what was typed (direct, layout-swapped, or RU<->EN phonetic). */
fun matchesSearch(label: String, query: String): Boolean =
    RuEnSearchMatcher.scoreCandidate(query = query, originalLabel = label) != null

/** The home screen's favorites, in launcher.json's order. A package with several icons shows its first. */
fun favorites(apps: List<AppEntry>, config: LauncherConfig): List<AppEntry> =
    config.home.favorites.filter { it !in config.hiddenNow }.mapNotNull { pkg -> apps.firstOrNull { it.packageName == pkg } }

/** A folder from launcher.json, with the apps of it that are installed. */
data class Folder(val name: String, val apps: List<AppEntry>)

/** The folders that have at least one installed app, in launcher.json's order. */
fun folders(apps: List<AppEntry>, config: LauncherConfig): List<Folder> =
    config.home.folders
        .map { folder -> Folder(folder.name.trim(), folder.apps.distinct().filter { it !in config.hiddenNow }.mapNotNull { pkg -> apps.firstOrNull { it.packageName == pkg } }) }
        .filter { it.apps.isNotEmpty() }
