package studio.alot.volna.launcher.home.glass

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.MediaStore
import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import studio.alot.volna.launcher.core.AppEntry
import studio.alot.volna.launcher.core.SmartAppCategorizer
import studio.alot.volna.launcher.core.SmartCategory
import studio.alot.volna.launcher.core.SystemAppCapabilitySets
import studio.alot.volna.launcher.home.wave.COMMON_MESSENGER_AND_DAILY_FAVORITES
import kotlin.math.hypot
import kotlin.math.min

@Immutable
@Serializable
data class GlassFolderItem(
    val id: String,
    val title: String,
    val appKeys: List<String>,
    val categoryId: String = "",
    /** When true, occupies a 2×2 desktop Bento block with 3 direct-launch hero icons + a 2×2 mini-grid portal. */
    val enlarged: Boolean = false,
)

@Immutable
@Serializable
data class GlassDesktopWidgetItem(
    val id: String,
    val slotId: String,
    /** Explicit 2D grid column span (`0` = legacy `halfWidth`/full fallback; `1..columns` once set). */
    val spanCols: Int = 0,
    /** Explicit 2D grid row span (`1..6`). */
    val spanRows: Int = 2,
    /** Dual-Posture column span when Fold is unfolded in panoramic `6×+` canvas (`0` = inherit [spanCols]). */
    val unfoldedSpanCols: Int = 0,
    /** Dual-Posture row span when Fold is unfolded in panoramic `6×+` canvas (`0` = inherit [spanRows]). */
    val unfoldedSpanRows: Int = 0,
    val heightDp: Int = 152,
    val halfWidth: Boolean = false,
    val isProtocolWidget: Boolean = false,
    val protocolGrantKey: String = "",
    val protocolCardId: String = "",
) {
    val stableId: String get() = "wid:$id"

    fun resolveSpans(columns: Int, isUnfoldedPanoramic: Boolean = false): Pair<Int, Int> {
        val safeCols = columns.coerceAtLeast(1)
        val baseC = when {
            spanCols > 0 -> spanCols.coerceIn(1, safeCols)
            halfWidth && safeCols >= 4 -> (safeCols / 2).coerceAtLeast(2)
            else -> safeCols
        }
        val baseR = spanRows.coerceIn(1, MAX_WIDGET_ROW_SPAN)
        return if (isUnfoldedPanoramic) {
            val uC = when {
                unfoldedSpanCols > 0 -> unfoldedSpanCols
                spanCols > 0 -> spanCols
                else -> baseC
            }.coerceIn(1, safeCols)
            val uR = (if (unfoldedSpanRows > 0) unfoldedSpanRows else baseR).coerceIn(1, MAX_WIDGET_ROW_SPAN)
            uC to uR
        } else {
            baseC to baseR
        }
    }

    fun withUpdatedSpans(
        newCols: Int,
        newRows: Int,
        columns: Int,
        isUnfoldedPanoramic: Boolean = false,
    ): GlassDesktopWidgetItem {
        val safeCols = columns.coerceAtLeast(1)
        val c = newCols.coerceIn(1, safeCols)
        val r = newRows.coerceIn(1, MAX_WIDGET_ROW_SPAN)
        val estHeight = (r * 96).coerceIn(96, 620)
        return if (isUnfoldedPanoramic) {
            copy(
                unfoldedSpanCols = c,
                unfoldedSpanRows = r,
                spanCols = if (spanCols > 0) spanCols else c.coerceAtMost(4),
                heightDp = estHeight,
            )
        } else {
            copy(
                spanCols = c,
                spanRows = r,
                halfWidth = (c <= safeCols / 2),
                heightDp = estHeight,
            )
        }
    }

    companion object {
        const val MAX_WIDGET_ROW_SPAN = 6
    }
}

@Immutable
@Serializable
data class GlassDesktopCell(
    val kind: String, // "app" | "folder"
    val appKey: String = "",
    val folder: GlassFolderItem? = null,
) {
    val stableId: String
        get() = if (kind == KIND_FOLDER && folder != null) "fld:${folder.id}" else "app:$appKey"

    companion object {
        const val KIND_APP = "app"
        const val KIND_FOLDER = "folder"

        fun app(key: String) = GlassDesktopCell(kind = KIND_APP, appKey = key)
        fun folder(item: GlassFolderItem) = GlassDesktopCell(kind = KIND_FOLDER, folder = item)
    }
}

@Immutable
data class GlassGridSpec(
    val stableId: String,
    val colSpan: Int,
    val rowSpan: Int,
)

@Immutable
data class GlassGridPlacement(
    val stableId: String,
    val orderIndex: Int,
    val col: Int,
    val row: Int,
    val colSpan: Int,
    val rowSpan: Int,
)

@Immutable
data class GlassPackedGrid(
    val placements: List<GlassGridPlacement>,
    val totalRows: Int,
)

/**
 * Pure 2D Multi-Span Grid Packing & Oscillation-Free Drag Target Engine for Glass Desktops:
 * - Packs `1×1` App Shortcuts, `1×1` Folders, and `colSpan × rowSpan` Desktop Widgets (`4×1`, `4×2`, `2×1`, `2×2`)
 *   into a unified spring-animated grid without overlapping cells.
 * - Computes smooth, hysteresis-stabilized insertion indices during live dragging across mixed item sizes.
 */
object GlassDesktopGridPacker {
    fun pack(specs: List<GlassGridSpec>, columns: Int): GlassPackedGrid {
        val safeCols = columns.coerceAtLeast(1)
        if (specs.isEmpty()) return GlassPackedGrid(emptyList(), 1)
        val occupied = ArrayList<BooleanArray>(8)
        fun ensureRows(rowsNeeded: Int) {
            while (occupied.size < rowsNeeded) {
                occupied.add(BooleanArray(safeCols))
            }
        }

        val placements = ArrayList<GlassGridPlacement>(specs.size)
        specs.forEachIndexed { idx, spec ->
            val cs = spec.colSpan.coerceIn(1, safeCols)
            val rs = spec.rowSpan.coerceIn(1, GlassDesktopWidgetItem.MAX_WIDGET_ROW_SPAN)
            var r = 0
            while (true) {
                ensureRows(r + rs)
                var placedCol = -1
                for (c in 0..(safeCols - cs)) {
                    var fits = true
                    for (dr in 0 until rs) {
                        val rowArr = occupied[r + dr]
                        for (dc in 0 until cs) {
                            if (rowArr[c + dc]) {
                                fits = false
                                break
                            }
                        }
                        if (!fits) break
                    }
                    if (fits) {
                        placedCol = c
                        break
                    }
                }
                if (placedCol >= 0) {
                    for (dr in 0 until rs) {
                        val rowArr = occupied[r + dr]
                        for (dc in 0 until cs) {
                            rowArr[placedCol + dc] = true
                        }
                    }
                    placements.add(
                        GlassGridPlacement(
                            stableId = spec.stableId,
                            orderIndex = idx,
                            col = placedCol,
                            row = r,
                            colSpan = cs,
                            rowSpan = rs,
                        ),
                    )
                    break
                }
                r++
            }
        }

        val lastOccupiedRow = occupied.indexOfLast { rowArr -> rowArr.any { it } }
        return GlassPackedGrid(
            placements = placements,
            totalRows = (lastOccupiedRow + 1).coerceAtLeast(1),
        )
    }

    fun findBestInsertionIndex(
        specs: List<GlassGridSpec>,
        draggedId: String,
        dragCenterXPx: Float,
        dragCenterYPx: Float,
        cellWidthPx: Float,
        cellHeightPx: Float,
        columns: Int,
    ): Int {
        val draggedSpec = specs.firstOrNull { it.stableId == draggedId } ?: return 0
        val currentIdx = specs.indexOfFirst { it.stableId == draggedId }.coerceAtLeast(0)
        val others = specs.filterNot { it.stableId == draggedId }
        if (others.isEmpty()) return 0

        val currentPacked = pack(specs, columns)
        val currentPlacement = currentPacked.placements.firstOrNull { it.stableId == draggedId }
        val hysteresisBonus = 0.14f * min(cellWidthPx, cellHeightPx)

        var bestInsertIdx = currentIdx.coerceIn(0, others.size)
        var bestScore = Float.MAX_VALUE
        var bestTotalRows = Int.MAX_VALUE
        var bestCol = -1
        var bestRow = -1

        val candidateList = ArrayList<GlassGridSpec>(specs.size)
        for (insertIdx in 0..others.size) {
            candidateList.clear()
            for (i in 0 until insertIdx) candidateList.add(others[i])
            candidateList.add(draggedSpec)
            for (i in insertIdx until others.size) candidateList.add(others[i])

            val packed = pack(candidateList, columns)
            val p = packed.placements[insertIdx]
            val cx = (p.col + p.colSpan * 0.5f) * cellWidthPx
            val cy = (p.row + p.rowSpan * 0.5f) * cellHeightPx
            var score = hypot(dragCenterXPx - cx, dragCenterYPx - cy)
            if (currentPlacement != null && p.col == currentPlacement.col && p.row == currentPlacement.row) {
                score -= hysteresisBonus
            }

            val sameLandedCell = (p.col == bestCol && p.row == bestRow)
            val isBetter = when {
                sameLandedCell -> packed.totalRows <= bestTotalRows
                score < bestScore - 0.5f -> true
                score <= bestScore + 0.5f && packed.totalRows < bestTotalRows -> true
                else -> false
            }
            if (isBetter) {
                bestScore = min(bestScore, score)
                bestInsertIdx = insertIdx
                bestTotalRows = packed.totalRows
                bestCol = p.col
                bestRow = p.row
            }
        }
        return bestInsertIdx
    }

    fun reorderIds(specs: List<GlassGridSpec>, draggedId: String, targetInsertIndex: Int): List<String> {
        val dragged = specs.firstOrNull { it.stableId == draggedId } ?: return specs.map { it.stableId }
        val others = specs.filterNot { it.stableId == draggedId }
        val safeIdx = targetInsertIndex.coerceIn(0, others.size)
        val result = ArrayList<String>(specs.size)
        for (i in 0 until safeIdx) result.add(others[i].stableId)
        result.add(dragged.stableId)
        for (i in safeIdx until others.size) result.add(others[i].stableId)
        return result
    }
}

@Immutable
@Serializable
data class GlassDesktopPageState(
    val id: String,
    val widgets: List<GlassDesktopWidgetItem> = emptyList(),
    val cells: List<GlassDesktopCell> = emptyList(),
    val itemOrder: List<String> = emptyList(),
) {
    fun normalizedOrderIds(): List<String> {
        val validIds = LinkedHashSet<String>(widgets.size + cells.size)
        widgets.forEach { validIds.add(it.stableId) }
        cells.forEach { validIds.add(it.stableId) }
        val ordered = ArrayList<String>(validIds.size)
        itemOrder.forEach { id ->
            if (id in validIds && id !in ordered) ordered.add(id)
        }
        widgets.forEach { w ->
            if (w.stableId !in ordered) ordered.add(w.stableId)
        }
        cells.forEach { c ->
            if (c.stableId !in ordered) ordered.add(c.stableId)
        }
        return ordered
    }

    fun buildGridSpecs(columns: Int, isUnfoldedPanoramic: Boolean = false): List<GlassGridSpec> {
        val safeCols = columns.coerceAtLeast(1)
        val widgetById = widgets.associateBy { it.stableId }
        val cellById = cells.associateBy { it.stableId }
        return normalizedOrderIds().mapNotNull { id ->
            when {
                id.startsWith("wid:") -> {
                    val w = widgetById[id] ?: return@mapNotNull null
                    val (cSpan, rSpan) = w.resolveSpans(safeCols, isUnfoldedPanoramic)
                    GlassGridSpec(
                        stableId = id,
                        colSpan = cSpan,
                        rowSpan = rSpan,
                    )
                }
                else -> {
                    val c = cellById[id] ?: return@mapNotNull null
                    val isEnlargedFolder = c.kind == GlassDesktopCell.KIND_FOLDER &&
                        c.folder?.enlarged == true &&
                        safeCols >= 2
                    val span = if (isEnlargedFolder) 2 else 1
                    GlassGridSpec(stableId = id, colSpan = span, rowSpan = span)
                }
            }
        }
    }

    fun applyUnifiedOrder(newOrderIds: List<String>): GlassDesktopPageState {
        val widgetById = widgets.associateBy { it.stableId }
        val cellById = cells.associateBy { it.stableId }
        val cleanOrder = ArrayList<String>(widgets.size + cells.size)
        newOrderIds.forEach { id ->
            if ((id in widgetById || id in cellById) && id !in cleanOrder) cleanOrder.add(id)
        }
        widgets.forEach { if (it.stableId !in cleanOrder) cleanOrder.add(it.stableId) }
        cells.forEach { if (it.stableId !in cleanOrder) cleanOrder.add(it.stableId) }

        val reorderedWidgets = cleanOrder.mapNotNull { widgetById[it] }
        val reorderedCells = cleanOrder.mapNotNull { cellById[it] }
        return copy(
            widgets = reorderedWidgets,
            cells = reorderedCells,
            itemOrder = cleanOrder,
        )
    }
}

@Immutable
@Serializable
data class GlassWorkspaceState(
    val initialized: Boolean = false,
    val hubShortcutKeys: List<String> = emptyList(),
    val hubCells: List<GlassDesktopCell> = emptyList(),
    val hubWidgets: List<GlassDesktopWidgetItem> = emptyList(),
    val hubItemOrder: List<String> = emptyList(),
    val desktopPages: List<GlassDesktopPageState> = emptyList(),
) {
    fun effectiveHubCells(): List<GlassDesktopCell> {
        return if (hubCells.isNotEmpty()) {
            hubCells
        } else {
            hubShortcutKeys.filter { it.isNotBlank() }.distinct().map { GlassDesktopCell.app(it) }
        }
    }

    fun buildHubPageState(overrideCells: List<GlassDesktopCell>? = null): GlassDesktopPageState {
        val activeCells = overrideCells ?: effectiveHubCells()
        return GlassDesktopPageState(
            id = "hub_0",
            widgets = hubWidgets,
            cells = activeCells,
            itemOrder = hubItemOrder,
        )
    }

    private fun withUpdatedHubCells(nextCells: List<GlassDesktopCell>, nextOrder: List<String>? = null): GlassWorkspaceState {
        val deduped = ArrayList<GlassDesktopCell>(nextCells.size)
        val seenIds = HashSet<String>()
        nextCells.forEach { c ->
            if (seenIds.add(c.stableId)) deduped.add(c)
        }
        val syncedShortcutKeys = deduped
            .filter { it.kind == GlassDesktopCell.KIND_APP && it.appKey.isNotBlank() }
            .map { it.appKey }
        val validIds = (hubWidgets.map { it.stableId } + deduped.map { it.stableId }).toSet()
        val baseOrder = nextOrder ?: hubItemOrder
        val syncedOrder = (baseOrder.filter { it in validIds } +
            hubWidgets.map { it.stableId }.filter { it !in baseOrder } +
            deduped.map { it.stableId }.filter { it !in baseOrder }).distinct()
        return copy(
            hubShortcutKeys = syncedShortcutKeys,
            hubCells = deduped,
            hubItemOrder = syncedOrder,
        )
    }

    fun ensureAtLeastOneDesktopPage(): GlassWorkspaceState =
        if (desktopPages.isNotEmpty()) this
        else copy(desktopPages = listOf(GlassDesktopPageState(id = "ws_default")))

    fun pruneUninstalled(installedKeys: Set<String>): GlassWorkspaceState {
        if (installedKeys.isEmpty()) return this
        fun pruneCellList(source: List<GlassDesktopCell>): List<GlassDesktopCell> =
            source.mapNotNull { cell ->
                when (cell.kind) {
                    GlassDesktopCell.KIND_APP -> cell.takeIf { it.appKey in installedKeys }
                    GlassDesktopCell.KIND_FOLDER -> {
                        val f = cell.folder ?: return@mapNotNull null
                        val kept = f.appKeys.filter { it in installedKeys }.distinct()
                        if (kept.isEmpty()) null else GlassDesktopCell.folder(f.copy(appKeys = kept))
                    }
                    else -> null
                }
            }

        val prunedHub = pruneCellList(effectiveHubCells())
        val nextPages = desktopPages.map { page ->
            val nextCells = pruneCellList(page.cells)
            val validIds = (page.widgets.map { it.stableId } + nextCells.map { it.stableId }).toSet()
            page.copy(
                cells = nextCells,
                itemOrder = page.itemOrder.filter { it in validIds },
            )
        }
        return withUpdatedHubCells(prunedHub)
            .copy(desktopPages = nextPages)
            .ensureAtLeastOneDesktopPage()
    }

    /** `pagerPage == 0` targets Screen 1 (Smart Hub); `pagerPage >= 1` targets `desktopPages[pagerPage - 1]`. */
    fun addShortcutsToPagerPage(pagerPage: Int, appKeys: List<String>): GlassWorkspaceState {
        val clean = appKeys.filter { it.isNotBlank() }.distinct()
        if (clean.isEmpty()) return this
        if (pagerPage <= 0) {
            val current = effectiveHubCells()
            val existingKeys = current.filter { it.kind == GlassDesktopCell.KIND_APP }.map { it.appKey }.toSet()
            val added = clean.filter { it !in existingKeys }.map { GlassDesktopCell.app(it) }
            return withUpdatedHubCells(current + added)
        }
        val ensured = ensureAtLeastOneDesktopPage()
        val idx = (pagerPage - 1).coerceIn(0, ensured.desktopPages.lastIndex)
        val updatedPages = ensured.desktopPages.mapIndexed { i, p ->
            if (i != idx) p else {
                val existingAppKeys = p.cells.filter { it.kind == GlassDesktopCell.KIND_APP }.map { it.appKey }.toSet()
                val added = clean.filter { it !in existingAppKeys }.map { GlassDesktopCell.app(it) }
                val nextOrder = p.normalizedOrderIds() + added.map { it.stableId }
                p.copy(cells = p.cells + added, itemOrder = nextOrder)
            }
        }
        return ensured.copy(desktopPages = updatedPages)
    }

    fun removeCellFromPagerPage(pagerPage: Int, stableId: String): GlassWorkspaceState {
        if (pagerPage <= 0) {
            val rawKey = stableId.removePrefix("app:")
            val filtered = effectiveHubCells().filterNot {
                it.stableId == stableId || (it.kind == GlassDesktopCell.KIND_APP && it.appKey == rawKey)
            }
            return withUpdatedHubCells(filtered)
        }
        val idx = pagerPage - 1
        if (idx !in desktopPages.indices) return this
        val updatedPages = desktopPages.mapIndexed { i, p ->
            if (i != idx) p else p.copy(
                cells = p.cells.filterNot { it.stableId == stableId },
                itemOrder = p.itemOrder.filterNot { it == stableId },
            )
        }
        return copy(desktopPages = updatedPages)
    }

    fun moveCellOnPagerPage(pagerPage: Int, stableId: String, toSlot: Int): GlassWorkspaceState {
        if (pagerPage <= 0) {
            val current = effectiveHubCells()
            val target = current.firstOrNull { it.stableId == stableId } ?: return this
            return withUpdatedHubCells(GlassLayout.move(current, target, toSlot))
        }
        val idx = pagerPage - 1
        if (idx !in desktopPages.indices) return this
        val page = desktopPages[idx]
        val order = page.normalizedOrderIds()
        if (stableId !in order) return this
        val reorderedOrder = GlassLayout.move(order, stableId, toSlot)
        val updatedPages = desktopPages.mapIndexed { i, p ->
            if (i == idx) p.applyUnifiedOrder(reorderedOrder) else p
        }
        return copy(desktopPages = updatedPages)
    }

    fun reorderPageItems(pagerPage: Int, newOrderIds: List<String>): GlassWorkspaceState {
        if (pagerPage <= 0) {
            val hubPage = buildHubPageState().applyUnifiedOrder(newOrderIds)
            return withUpdatedHubCells(hubPage.cells, hubPage.itemOrder).copy(hubWidgets = hubPage.widgets)
        }
        val idx = pagerPage - 1
        if (idx !in desktopPages.indices) return this
        val updatedPages = desktopPages.mapIndexed { i, p ->
            if (i == idx) p.applyUnifiedOrder(newOrderIds) else p
        }
        return copy(desktopPages = updatedPages)
    }

    fun moveCellAcrossDesktopPages(fromPagerPage: Int, stableId: String, direction: Int): Pair<GlassWorkspaceState, Int> {
        val ensured = ensureAtLeastOneDesktopPage()

        // Screen 1 -> Screen 2 (widgets, apps, and folders!)
        if (fromPagerPage <= 0 && direction > 0) {
            if (stableId.startsWith("wid:")) {
                val movingW = ensured.hubWidgets.firstOrNull { it.stableId == stableId } ?: return ensured to 0
                val firstWs = ensured.desktopPages.first()
                if (firstWs.widgets.size >= MAX_WIDGETS_PER_DESKTOP) return ensured to 0
                val nextHubWidgets = ensured.hubWidgets.filterNot { it.stableId == stableId }
                val nextHubOrder = ensured.hubItemOrder.filterNot { it == stableId }
                val nextFirst = firstWs.copy(
                    widgets = listOf(movingW) + firstWs.widgets.filterNot { it.stableId == stableId },
                    itemOrder = listOf(stableId) + firstWs.normalizedOrderIds().filterNot { it == stableId },
                )
                return ensured.copy(
                    hubWidgets = nextHubWidgets,
                    hubItemOrder = nextHubOrder,
                    desktopPages = listOf(nextFirst) + ensured.desktopPages.drop(1),
                ) to 1
            }
            val currentHub = ensured.effectiveHubCells()
            val movingCell = currentHub.firstOrNull { it.stableId == stableId } ?: return ensured to 0
            val nextHub = currentHub.filterNot { it.stableId == stableId }
            val firstWs = ensured.desktopPages.first()
            val cleanCells = firstWs.cells.filterNot { it.stableId == stableId }
            val nextFirst = firstWs.copy(
                cells = listOf(movingCell) + cleanCells,
                itemOrder = listOf(movingCell.stableId) + firstWs.normalizedOrderIds().filterNot { it == stableId },
            )
            return ensured
                .withUpdatedHubCells(nextHub)
                .copy(desktopPages = listOf(nextFirst) + ensured.desktopPages.drop(1)) to 1
        }

        val wsIdx = fromPagerPage - 1
        if (wsIdx !in ensured.desktopPages.indices) return ensured to fromPagerPage
        val sourcePage = ensured.desktopPages[wsIdx]

        // Moving a Desktop Widget across pages (including Screen 2 -> Screen 1 and Screen 2 <-> Screen 3..N!)
        if (stableId.startsWith("wid:")) {
            val movingWidget = sourcePage.widgets.firstOrNull { it.stableId == stableId }
                ?: return ensured to fromPagerPage
            if (wsIdx == 0 && direction < 0) {
                if (ensured.hubWidgets.size >= MAX_WIDGETS_PER_DESKTOP) return ensured to fromPagerPage
                val nextFirst = sourcePage.copy(
                    widgets = sourcePage.widgets.filterNot { it.stableId == stableId },
                    itemOrder = sourcePage.normalizedOrderIds().filterNot { it == stableId },
                )
                val nextHubWidgets = listOf(movingWidget) + ensured.hubWidgets.filterNot { it.stableId == stableId }
                val nextHubOrder = (listOf(stableId) + ensured.buildHubPageState().normalizedOrderIds().filterNot { it == stableId }).distinct()
                return ensured.copy(
                    hubWidgets = nextHubWidgets,
                    hubItemOrder = nextHubOrder,
                    desktopPages = listOf(nextFirst) + ensured.desktopPages.drop(1),
                ) to 0
            }
            var workingPages = ensured.desktopPages
            var targetWsIdx = wsIdx + direction
            if (targetWsIdx < 0) return ensured to fromPagerPage
            if (targetWsIdx > workingPages.lastIndex) {
                if (workingPages.size >= MAX_DESKTOP_WORKSPACES) return ensured to fromPagerPage
                workingPages = workingPages + GlassDesktopPageState(id = "ws_${System.currentTimeMillis()}")
                targetWsIdx = workingPages.lastIndex
            }
            if (workingPages[targetWsIdx].widgets.size >= MAX_WIDGETS_PER_DESKTOP) {
                return ensured to fromPagerPage
            }
            val nextPages = workingPages.mapIndexed { i, p ->
                when (i) {
                    wsIdx -> p.copy(
                        widgets = p.widgets.filterNot { it.stableId == stableId },
                        itemOrder = p.normalizedOrderIds().filterNot { it == stableId },
                    )
                    targetWsIdx -> {
                        val cleanWidgets = p.widgets.filterNot { it.stableId == stableId }
                        val cleanOrder = p.normalizedOrderIds().filterNot { it == stableId }
                        p.copy(
                            widgets = listOf(movingWidget) + cleanWidgets,
                            itemOrder = listOf(stableId) + cleanOrder,
                        )
                    }
                    else -> p
                }
            }
            return ensured.copy(desktopPages = nextPages) to (targetWsIdx + 1)
        }

        val cell = sourcePage.cells.firstOrNull { it.stableId == stableId } ?: return ensured to fromPagerPage

        // Screen 2 -> Screen 1 (apps and folders!)
        if (wsIdx == 0 && direction < 0) {
            val nextFirst = sourcePage.copy(
                cells = sourcePage.cells.filterNot { it.stableId == stableId },
                itemOrder = sourcePage.normalizedOrderIds().filterNot { it == stableId },
            )
            val nextHub = ensured.effectiveHubCells().filterNot { it.stableId == stableId } + cell
            return ensured
                .withUpdatedHubCells(nextHub)
                .copy(desktopPages = listOf(nextFirst) + ensured.desktopPages.drop(1)) to 0
        }

        var workingPages = ensured.desktopPages
        var targetWsIdx = wsIdx + direction
        if (targetWsIdx < 0) return ensured to fromPagerPage
        if (targetWsIdx > workingPages.lastIndex) {
            if (workingPages.size >= MAX_DESKTOP_WORKSPACES) return ensured to fromPagerPage
            workingPages = workingPages + GlassDesktopPageState(id = "ws_${System.currentTimeMillis()}")
            targetWsIdx = workingPages.lastIndex
        }
        if (targetWsIdx == wsIdx) return ensured to fromPagerPage

        val nextPages = workingPages.mapIndexed { i, p ->
            when (i) {
                wsIdx -> p.copy(
                    cells = p.cells.filterNot { it.stableId == stableId },
                    itemOrder = p.normalizedOrderIds().filterNot { it == stableId },
                )
                targetWsIdx -> {
                    val clean = p.cells.filterNot { it.stableId == stableId }
                    val cleanOrder = p.normalizedOrderIds().filterNot { it == stableId }
                    if (direction > 0) {
                        p.copy(cells = listOf(cell) + clean, itemOrder = listOf(cell.stableId) + cleanOrder)
                    } else {
                        p.copy(cells = clean + cell, itemOrder = cleanOrder + cell.stableId)
                    }
                }
                else -> p
            }
        }
        return ensured.copy(desktopPages = nextPages) to (targetWsIdx + 1)
    }

    fun allOrderedFolders(): List<Pair<Int, GlassFolderItem>> {
        val out = ArrayList<Pair<Int, GlassFolderItem>>(8)
        effectiveHubCells().forEach { c ->
            val f = c.folder
            if (c.kind == GlassDesktopCell.KIND_FOLDER && f != null) {
                out.add(0 to f)
            }
        }
        desktopPages.forEachIndexed { idx, page ->
            page.cells.forEach { c ->
                val f = c.folder
                if (c.kind == GlassDesktopCell.KIND_FOLDER && f != null) {
                    out.add((idx + 1) to f)
                }
            }
        }
        return out
    }

    fun findFolderById(folderId: String): Pair<Int, GlassFolderItem>? {
        effectiveHubCells().forEach { c ->
            val f = c.folder
            if (c.kind == GlassDesktopCell.KIND_FOLDER && f != null && f.id == folderId) {
                return 0 to f
            }
        }
        desktopPages.forEachIndexed { idx, page ->
            page.cells.forEach { c ->
                val f = c.folder
                if (c.kind == GlassDesktopCell.KIND_FOLDER && f != null && f.id == folderId) {
                    return (idx + 1) to f
                }
            }
        }
        return null
    }

    fun toggleFolderEnlarged(folderId: String): GlassWorkspaceState {
        val found = findFolderById(folderId) ?: return this
        val (pagerPage, existing) = found
        return upsertFolderOnPagerPage(pagerPage, existing.copy(enlarged = !existing.enlarged))
    }

    fun reorderFolderApps(folderId: String, newAppKeys: List<String>): GlassWorkspaceState {
        val found = findFolderById(folderId) ?: return this
        val (pagerPage, existing) = found
        val ordered = newAppKeys.filter { it.isNotBlank() }.distinct()
        return upsertFolderOnPagerPage(pagerPage, existing.copy(appKeys = ordered))
    }

    fun removeAppFromFolder(folderId: String, appKey: String): GlassWorkspaceState {
        val found = findFolderById(folderId) ?: return this
        val (pagerPage, existing) = found
        val remaining = existing.appKeys.filterNot { it == appKey }.distinct()
        if (remaining.isEmpty()) {
            return removeCellFromPagerPage(pagerPage, "fld:${existing.id}")
        }
        return upsertFolderOnPagerPage(pagerPage, existing.copy(appKeys = remaining))
    }

    fun upsertFolderOnPagerPage(pagerPage: Int, folder: GlassFolderItem): GlassWorkspaceState {
        val cleanFolder = folder.copy(
            title = folder.title.trim().ifEmpty { "Folder" },
            appKeys = folder.appKeys.distinct(),
        )
        val ensured = ensureAtLeastOneDesktopPage()

        // Check if folder already exists on Screen 1 (hubCells)
        val currentHub = ensured.effectiveHubCells()
        val existsInHub = currentHub.any { it.kind == GlassDesktopCell.KIND_FOLDER && it.folder?.id == cleanFolder.id }
        if (existsInHub) {
            val nextHub = currentHub.mapNotNull { c ->
                if (c.kind == GlassDesktopCell.KIND_FOLDER && c.folder?.id == cleanFolder.id) {
                    if (cleanFolder.appKeys.isEmpty()) null else GlassDesktopCell.folder(cleanFolder)
                } else {
                    c
                }
            }
            return ensured.withUpdatedHubCells(nextHub)
        }

        // Check if folder already exists on any secondary desktop page
        val existsOnDesktop = ensured.desktopPages.any { p ->
            p.cells.any { it.kind == GlassDesktopCell.KIND_FOLDER && it.folder?.id == cleanFolder.id }
        }
        if (existsOnDesktop) {
            val nextPages = ensured.desktopPages.map { p ->
                val nextCells = p.cells.mapNotNull { c ->
                    if (c.kind == GlassDesktopCell.KIND_FOLDER && c.folder?.id == cleanFolder.id) {
                        if (cleanFolder.appKeys.isEmpty()) null else GlassDesktopCell.folder(cleanFolder)
                    } else {
                        c
                    }
                }
                val nextOrder = if (cleanFolder.appKeys.isEmpty()) {
                    p.normalizedOrderIds().filterNot { it == "fld:${cleanFolder.id}" }
                } else {
                    p.normalizedOrderIds()
                }
                p.copy(cells = nextCells, itemOrder = nextOrder)
            }
            return ensured.copy(desktopPages = nextPages)
        }

        if (cleanFolder.appKeys.isEmpty()) return ensured

        if (pagerPage <= 0) {
            return ensured.withUpdatedHubCells(currentHub + GlassDesktopCell.folder(cleanFolder))
        }

        val targetWsIdx = (pagerPage - 1).coerceIn(0, ensured.desktopPages.lastIndex)
        val newCell = GlassDesktopCell.folder(cleanFolder)
        val nextPages = ensured.desktopPages.mapIndexed { i, p ->
            if (i != targetWsIdx) p else p.copy(
                cells = p.cells + newCell,
                itemOrder = p.normalizedOrderIds() + newCell.stableId,
            )
        }
        return ensured.copy(desktopPages = nextPages)
    }

    fun addWidgetToDesktopPage(pagerPage: Int, widget: GlassDesktopWidgetItem): Pair<GlassWorkspaceState, Int> {
        val ensured = ensureAtLeastOneDesktopPage()
        if (pagerPage <= 0) {
            val nextWidgets = (ensured.hubWidgets + widget).take(MAX_WIDGETS_PER_DESKTOP)
            val baseOrder = ensured.buildHubPageState().normalizedOrderIds()
            val nextOrder = if (widget.stableId in nextWidgets.map { it.stableId }) {
                listOf(widget.stableId) + baseOrder.filterNot { it == widget.stableId }
            } else {
                baseOrder
            }
            return ensured.copy(hubWidgets = nextWidgets, hubItemOrder = nextOrder) to 0
        }
        val targetWsIdx = (pagerPage - 1).coerceIn(0, ensured.desktopPages.lastIndex)
        val nextPages = ensured.desktopPages.mapIndexed { i, p ->
            if (i != targetWsIdx) p else {
                val nextWidgets = (p.widgets + widget).take(MAX_WIDGETS_PER_DESKTOP)
                val nextOrder = if (widget.stableId in nextWidgets.map { it.stableId }) {
                    listOf(widget.stableId) + p.normalizedOrderIds().filterNot { it == widget.stableId }
                } else {
                    p.normalizedOrderIds()
                }
                p.copy(widgets = nextWidgets, itemOrder = nextOrder)
            }
        }
        return ensured.copy(desktopPages = nextPages) to (targetWsIdx + 1)
    }

    /**
     * Resizes any 2D widget on Page 0 or Pages 1..N to arbitrary `(newCols × newRows)` with Dual-Posture memory.
     */
    fun resizeWidgetOnPagerPage(
        pagerPage: Int,
        widgetId: String,
        newCols: Int,
        newRows: Int,
        columns: Int,
        isUnfoldedPanoramic: Boolean = false,
    ): GlassWorkspaceState {
        if (pagerPage <= 0) {
            return copy(
                hubWidgets = hubWidgets.map { w ->
                    if (w.id != widgetId) w else w.withUpdatedSpans(newCols, newRows, columns, isUnfoldedPanoramic)
                },
            )
        }
        val wsIdx = pagerPage - 1
        if (wsIdx !in desktopPages.indices) return this
        val nextPages = desktopPages.mapIndexed { i, p ->
            if (i != wsIdx) p else p.copy(
                widgets = p.widgets.map { w ->
                    if (w.id != widgetId) w else w.withUpdatedSpans(newCols, newRows, columns, isUnfoldedPanoramic)
                },
            )
        }
        return copy(desktopPages = nextPages)
    }

    fun toggleWidgetHeightOnDesktopPage(
        pagerPage: Int,
        widgetId: String,
        columns: Int = 4,
        isUnfoldedPanoramic: Boolean = false,
    ): GlassWorkspaceState {
        val list = if (pagerPage <= 0) hubWidgets else desktopPages.getOrNull(pagerPage - 1)?.widgets.orEmpty()
        val cur = list.firstOrNull { it.id == widgetId } ?: return this
        val (c, r) = cur.resolveSpans(columns, isUnfoldedPanoramic)
        val nextR = if (r >= 2) 1 else 2
        return resizeWidgetOnPagerPage(pagerPage, widgetId, c, nextR, columns, isUnfoldedPanoramic)
    }

    fun toggleWidgetWidthOnDesktopPage(
        pagerPage: Int,
        widgetId: String,
        columns: Int = 4,
        isUnfoldedPanoramic: Boolean = false,
    ): GlassWorkspaceState {
        val safeCols = columns.coerceAtLeast(2)
        val list = if (pagerPage <= 0) hubWidgets else desktopPages.getOrNull(pagerPage - 1)?.widgets.orEmpty()
        val cur = list.firstOrNull { it.id == widgetId } ?: return this
        val (c, r) = cur.resolveSpans(safeCols, isUnfoldedPanoramic)
        val nextC = if (c >= safeCols) (safeCols / 2).coerceAtLeast(1) else (c + 1).coerceAtMost(safeCols)
        return resizeWidgetOnPagerPage(pagerPage, widgetId, nextC, r, safeCols, isUnfoldedPanoramic)
    }

    fun removeWidgetFromDesktopPage(pagerPage: Int, widgetId: String): Pair<GlassWorkspaceState, String?> {
        val targetStableId = "wid:$widgetId"
        if (pagerPage <= 0) {
            val target = hubWidgets.firstOrNull { it.id == widgetId } ?: return this to null
            val removedSlot = target.slotId.takeIf { !target.isProtocolWidget }
            return copy(
                hubWidgets = hubWidgets.filterNot { it.id == widgetId },
                hubItemOrder = hubItemOrder.filterNot { it == targetStableId },
            ) to removedSlot
        }
        val wsIdx = pagerPage - 1
        if (wsIdx !in desktopPages.indices) return this to null
        var removedSlot: String? = null
        val nextPages = desktopPages.mapIndexed { i, p ->
            if (i != wsIdx) p else {
                val target = p.widgets.firstOrNull { it.id == widgetId }
                if (target != null && !target.isProtocolWidget) removedSlot = target.slotId
                p.copy(
                    widgets = p.widgets.filterNot { it.id == widgetId },
                    itemOrder = p.normalizedOrderIds().filterNot { it == targetStableId },
                )
            }
        }
        return copy(desktopPages = nextPages) to removedSlot
    }

    fun addEmptyDesktopPage(): Pair<GlassWorkspaceState, Int> {
        val ensured = ensureAtLeastOneDesktopPage()
        if (ensured.desktopPages.size >= MAX_DESKTOP_WORKSPACES) {
            return ensured to ensured.desktopPages.size
        }
        val newPage = GlassDesktopPageState(id = "ws_${System.currentTimeMillis()}")
        val next = ensured.copy(desktopPages = ensured.desktopPages + newPage)
        return next to next.desktopPages.size
    }

    fun deleteDesktopPage(pagerPage: Int): Pair<GlassWorkspaceState, List<String>> {
        val wsIdx = pagerPage - 1
        if (wsIdx !in desktopPages.indices || desktopPages.size <= 1) return this to emptyList()
        val victim = desktopPages[wsIdx]
        val slotsToClear = victim.widgets.filter { !it.isProtocolWidget }.map { it.slotId }
        val nextPages = desktopPages.filterIndexed { i, _ -> i != wsIdx }
        return copy(desktopPages = nextPages).ensureAtLeastOneDesktopPage() to slotsToClear
    }

    companion object {
        const val MAX_WIDGETS_PER_DESKTOP = 8
        const val MAX_DESKTOP_WORKSPACES = 8
        private const val FOLDERS_PER_SEEDED_PAGE = 6

        /**
         * Builds the default Glass multi-desktop layout:
         * - Screen 1 (`hubShortcutKeys` / `hubCells`): concise row of top favorite shortcuts under Volna Smart Hub cards.
         * - Screens 2..N (`desktopPages`): all installed apps cleanly sorted into Smart Category Folders
         *   (`Общение`, `Финансы`, `Карты и путь`, `Музыка и видео`, `Покупки и сервисы`, `ИИ и работа`, `Фото и медиа`, `Игры`, `Инструменты`),
         *   leaving generous room on Screen 2 for adding custom shortcuts, folders, and draggable desktop widgets.
         */
        fun buildDefaultSmartWorkspace(
            apps: List<AppEntry>,
            customNames: Map<String, String>,
            configFavorites: List<String>,
            waveFavorites: List<String>,
            dockPackages: Set<String>,
            hubColumns: Int,
            categoryTitleResolver: (SmartCategory) -> String,
            capabilities: SystemAppCapabilitySets = SystemAppCapabilitySets.EMPTY,
        ): GlassWorkspaceState {
            // Screen 1 is pure Volna Smart Hub (Clock, 120Hz Ringer Switch, Widgets, Live Activities, Copyboard,
            // Active Notifications, and bottom KDE Connect bridge) sitting directly above the 5-app Dock,
            // so we do NOT auto-seed duplicate app icons above the Dock (users can freely add custom shortcuts/folders via +).
            val hubApps = emptyList<String>()

            val smartGroups = SmartAppCategorizer.groupIntoSmartFolders(
                apps = apps,
                customNames = customNames,
                capabilities = capabilities,
                excludedPackages = emptySet(),
            )

            val rawFolders = smartGroups.map { (cat, catApps) ->
                GlassFolderItem(
                    id = "smart_${cat.id}",
                    title = categoryTitleResolver(cat),
                    appKeys = catApps.map { it.key }.distinct(),
                    categoryId = cat.id,
                )
            }

            val pages = if (rawFolders.isEmpty()) {
                listOf(GlassDesktopPageState(id = "ws_1"))
            } else {
                rawFolders.chunked(FOLDERS_PER_SEEDED_PAGE).mapIndexed { index, chunk ->
                    val cellsForPage = chunk.mapIndexed { idxInPage, item ->
                        val autoEnlarge = idxInPage < 2 && item.appKeys.size >= 4
                        GlassDesktopCell.folder(item.copy(enlarged = autoEnlarge))
                    }
                    GlassDesktopPageState(
                        id = "ws_${index + 1}",
                        widgets = emptyList(),
                        cells = cellsForPage,
                        itemOrder = cellsForPage.map { it.stableId },
                    )
                }
            }

            return GlassWorkspaceState(
                initialized = true,
                hubShortcutKeys = hubApps,
                hubCells = hubApps.map { GlassDesktopCell.app(it) },
                desktopPages = pages,
            )
        }
    }
}

/** Saves what people arrange in Glass mode: workspace pages (shortcuts, folders, desktop widgets) and the dock. */
class GlassStore(context: Context, private val configFavorites: List<String>) {
    private val prefs = context.getSharedPreferences("glass_layout", Context.MODE_PRIVATE)
    private val packageManager = context.packageManager

    fun loadWorkspace(): GlassWorkspaceState {
        val raw = prefs.getString(KEY_WORKSPACE_V2, null) ?: return GlassWorkspaceState()
        return runCatching { workspaceJson.decodeFromString<GlassWorkspaceState>(raw) }
            .getOrDefault(GlassWorkspaceState())
    }

    fun saveWorkspace(state: GlassWorkspaceState) {
        val encoded = runCatching { workspaceJson.encodeToString(state) }.getOrNull() ?: return
        prefs.edit().putString(KEY_WORKSPACE_V2, encoded).apply()
    }

    /**
     * launcher.json's favorites (capped strictly to [MAX_DOCK_SLOTS] so 6–8 config favorites never
     * overflow or collide inside the single-row Dock), until the person changes the dock on the phone.
     */
    fun loadDock(installed: Set<String>): List<String> {
        val stamp = configFavorites.joinToString(SEPARATOR)
        if (prefs.getString(KEY_STAMP, null) == stamp && prefs.contains(KEY_DOCK)) {
            return list(KEY_DOCK).filter { it in installed }.distinct().take(MAX_DOCK_SLOTS)
        }
        val seeded = configFavorites.filter { it in installed }.distinct().take(DEFAULT_SEED_DOCK)
            .ifEmpty { defaultDock(installed).take(DEFAULT_SEED_DOCK) }
        prefs.edit().putString(KEY_STAMP, stamp).apply()
        saveDock(seeded)
        return seeded
    }

    fun saveDock(packages: List<String>) = save(KEY_DOCK, packages.distinct().take(MAX_DOCK_SLOTS))

    private fun defaultDock(installed: Set<String>): List<String> = listOf(
        Intent(Intent.ACTION_DIAL),
        Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MESSAGING),
        Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_BROWSER),
        Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
    ).mapNotNull { packageManager.resolveActivity(it, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName }
        .filter { it in installed }
        .distinct()

    private fun list(key: String) = prefs.getString(key, "").orEmpty().split(SEPARATOR).filter { it.isNotEmpty() }

    private fun save(key: String, items: List<String>) {
        prefs.edit().putString(key, items.joinToString(SEPARATOR)).apply()
    }

    private companion object {
        val workspaceJson = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
        const val KEY_WORKSPACE_V2 = "workspace_v2"
        const val KEY_DOCK = "dock"
        const val KEY_STAMP = "favorites_stamp"
        const val SEPARATOR = "|"
        const val DEFAULT_SEED_DOCK = 4
        const val MAX_DOCK_SLOTS = 5
    }
}


/**
 * Pure local-coordinate hit-tester for enlarged `2×2` Glass Live Folder tiles:
 * - Maps a tap inside the `2×2` Specular-Glass squircle to quadrant `0` (Top-Left), `1` (Top-Right),
 *   `2` (Bottom-Left), or `3` (Bottom-Right).
 * - Returns the direct-launch app index (`0..2` when `appCount > 4`, or `0..3` when `appCount <= 4`),
 *   or `null` when the tap hits the 4th `2×2` mini-grid portal, an empty slot, or the folder title label below.
 */
fun resolveEnlargedFolderQuadrant(
    localTapX: Float,
    localTapY: Float,
    slotWidthPx: Float,
    slotHeightPx: Float,
    showLabel: Boolean,
    densityScale: Float,
    isRtl: Boolean = false,
): Int? {
    if (slotWidthPx <= 1f || slotHeightPx <= 1f) return null
    val dp = densityScale.coerceAtLeast(0.5f)
    val labelReservePx = (if (showLabel) 24f else 6f) * dp
    val boxSidePx = minOf(slotWidthPx - 14f * dp, slotHeightPx - labelReservePx)
        .coerceIn(92f * dp, 194f * dp)
    val totalColHeightPx = boxSidePx + (if (showLabel) 20f * dp else 0f)
    val boxLeft = (slotWidthPx - boxSidePx) * 0.5f
    val boxTop = (slotHeightPx - totalColHeightPx) * 0.5f
    val boxRight = boxLeft + boxSidePx
    val boxBottom = boxTop + boxSidePx

    if (localTapX < boxLeft || localTapX > boxRight || localTapY < boxTop || localTapY > boxBottom) {
        return null
    }
    val relX = (localTapX - boxLeft) / boxSidePx.coerceAtLeast(1f)
    val relY = (localTapY - boxTop) / boxSidePx.coerceAtLeast(1f)
    val col = if (isRtl) {
        if (relX >= 0.5f) 0 else 1
    } else {
        if (relX < 0.5f) 0 else 1
    }
    val row = if (relY < 0.5f) 0 else 1
    return row * 2 + col
}

fun resolveEnlargedFolderTapSlot(
    localTapX: Float,
    localTapY: Float,
    slotWidthPx: Float,
    slotHeightPx: Float,
    showLabel: Boolean,
    densityScale: Float,
    isRtl: Boolean = false,
    appCount: Int,
): Int? {
    if (appCount <= 0) return null
    val q = resolveEnlargedFolderQuadrant(
        localTapX = localTapX,
        localTapY = localTapY,
        slotWidthPx = slotWidthPx,
        slotHeightPx = slotHeightPx,
        showLabel = showLabel,
        densityScale = densityScale,
        isRtl = isRtl,
    ) ?: return null
    val directLaunchLimit = if (appCount <= 4) 4 else 3
    return if (q < directLaunchLimit && q < appCount) q else null
}
