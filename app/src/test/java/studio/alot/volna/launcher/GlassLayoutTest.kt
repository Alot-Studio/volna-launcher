package studio.alot.volna.launcher

import studio.alot.volna.launcher.home.glass.GlassDesktopCell
import studio.alot.volna.launcher.home.glass.GlassDesktopPageState
import studio.alot.volna.launcher.home.glass.GlassFolderItem
import studio.alot.volna.launcher.home.glass.GlassLayout
import studio.alot.volna.launcher.home.glass.GlassWorkspaceState
import org.junit.Assert.assertEquals
import org.junit.Test

class GlassLayoutTest {
    @Test fun arrangeFollowsTheSavedOrderAndAddsNewItemsLast() {
        assertEquals(listOf("c", "a", "b", "d"), GlassLayout.arrange(listOf("a", "b", "c", "d"), listOf("c", "a")))
    }

    @Test fun arrangeForgetsRemovedItemsAndDuplicates() {
        assertEquals(listOf("b", "a"), GlassLayout.arrange(listOf("a", "b"), listOf("gone", "b", "b")))
    }

    @Test fun moveGoesForwardAndBack() {
        val items = listOf("a", "b", "c", "d")
        assertEquals(listOf("b", "c", "a", "d"), GlassLayout.move(items, "a", 2))
        assertEquals(listOf("d", "a", "b", "c"), GlassLayout.move(items, "d", 0))
    }

    @Test fun moveClampsAndIgnoresUnknownItems() {
        val items = listOf("a", "b")
        assertEquals(listOf("b", "a"), GlassLayout.move(items, "a", 99))
        assertEquals(listOf("a", "b"), GlassLayout.move(items, "a", -5))
        assertEquals(items, GlassLayout.move(items, "z", 0))
    }

    @Test fun firstPageLeavesRoomForWidgets() {
        val items = (1..10).toList()
        assertEquals(listOf(listOf(1, 2), listOf(3, 4, 5, 6), listOf(7, 8, 9, 10)), GlassLayout.pages(items, 2, 4))
    }

    @Test fun thereIsAlwaysAFirstPage() {
        assertEquals(listOf(emptyList<Int>()), GlassLayout.pages(emptyList<Int>(), 4, 4))
        assertEquals(listOf(emptyList(), listOf(1, 2)), GlassLayout.pages(listOf(1, 2), 0, 4))
    }

    @Test fun slotAtFindsTheCellAndStaysInRange() {
        assertEquals(0, GlassLayout.slotAt(10f, 10f, 100f, 100f, 4, 8))
        assertEquals(5, GlassLayout.slotAt(150f, 150f, 100f, 100f, 4, 8))
        assertEquals(7, GlassLayout.slotAt(999f, 999f, 100f, 100f, 4, 8))
        assertEquals(0, GlassLayout.slotAt(-50f, -50f, 100f, 100f, 4, 8))
        assertEquals(0, GlassLayout.slotAt(50f, 50f, 100f, 100f, 4, 0))
    }

    @Test fun movingToTheNextPageLandsOnItsFirstSlot() {
        val moved = GlassLayout.moveToAdjacentPage(listOf(1, 2, 3, 4, 5, 6), 2, 0, 3, 1)
        assertEquals(listOf(listOf(1, 3, 4), listOf(2, 5, 6)), GlassLayout.pages(moved, 3, 3))
    }

    @Test fun movingToThePreviousPageLandsOnItsLastSlot() {
        val moved = GlassLayout.moveToAdjacentPage(listOf(1, 2, 3, 4, 5, 6), 5, 3, 3, -1)
        assertEquals(listOf(listOf(1, 2, 5), listOf(3, 4, 6)), GlassLayout.pages(moved, 3, 3))
    }

    @Test fun halfWidgetsShareRowsAndWideOnesTakeTheirOwn() {
        val wide = setOf("W")
        assertEquals(
            listOf(listOf("a", "b"), listOf("W"), listOf("c")),
            GlassLayout.widgetRows(listOf("a", "b", "W", "c")) { it in wide },
        )
    }

    @Test fun aWideWidgetKeepsTheOrder() {
        // "c" doesn't jump up next to "a", above the wide widget that comes before it.
        assertEquals(
            listOf(listOf("a"), listOf("W"), listOf("c", "d")),
            GlassLayout.widgetRows(listOf("a", "W", "c", "d")) { it == "W" },
        )
    }

    @Test fun continuousCrossDesktopDragHopsShortcutsAndFoldersAcrossMultiplePages() {
        val folder = GlassFolderItem(id = "f_music", title = "Музыка", appKeys = listOf("ru.yandex.music/Main"))
        val initial = GlassWorkspaceState(
            initialized = true,
            hubCells = listOf(GlassDesktopCell.app("org.telegram.messenger/Main")),
            desktopPages = listOf(
                GlassDesktopPageState(
                    id = "ws_1",
                    cells = listOf(GlassDesktopCell.folder(folder)),
                    itemOrder = listOf("fld:f_music"),
                ),
            ),
        )

        // Hop 1: Screen 1 (page 0) -> Screen 2 (page 1)
        val (ws1, p1) = initial.moveCellAcrossDesktopPages(0, "app:org.telegram.messenger/Main", 1)
        assertEquals(1, p1)
        assertEquals(0, ws1.effectiveHubCells().size)

        // Hop 2: Screen 2 (page 1) -> auto-created Screen 3 (page 2) without lifting finger
        val (ws2, p2) = ws1.moveCellAcrossDesktopPages(1, "app:org.telegram.messenger/Main", 1)
        assertEquals(2, p2)
        assertEquals(2, ws2.desktopPages.size)
        assertEquals(listOf("app:org.telegram.messenger/Main"), ws2.desktopPages[1].normalizedOrderIds())

        // Hop folder left from Screen 2 (page 1) -> Screen 1 Smart Hub (page 0)
        val (ws3, p0) = ws2.moveCellAcrossDesktopPages(1, "fld:f_music", -1)
        assertEquals(0, p0)
        assertEquals("fld:f_music", ws3.effectiveHubCells().single().stableId)
    }

    @Test fun openFolderSupportsLiveIconReorderingAndShortcutRemovalWithoutLosingAlphabetCatalog() {
        val folder = GlassFolderItem(
            id = "f_social",
            title = "Общение",
            appKeys = listOf("org.telegram.messenger/Main", "com.whatsapp/Main", "com.vkontakte.android/Main"),
        )
        val initial = GlassWorkspaceState(
            initialized = true,
            hubCells = listOf(GlassDesktopCell.app("com.google.android.youtube/Main")),
            desktopPages = listOf(
                GlassDesktopPageState(
                    id = "ws_1",
                    cells = listOf(
                        GlassDesktopCell.app("org.mozilla.firefox/Main"),
                        GlassDesktopCell.folder(folder),
                    ),
                    itemOrder = listOf("app:org.mozilla.firefox/Main", "fld:f_social"),
                ),
            ),
        )

        // 1. Reorder icons inside the open folder (move VK to slot 0)
        val reorderedWs = initial.reorderFolderApps(
            "f_social",
            listOf("com.vkontakte.android/Main", "org.telegram.messenger/Main", "com.whatsapp/Main"),
        )
        assertEquals(
            listOf("com.vkontakte.android/Main", "org.telegram.messenger/Main", "com.whatsapp/Main"),
            reorderedWs.findFolderById("f_social")?.second?.appKeys,
        )

        // 2. Remove shortcut from Desktop 2 & Desktop 1 Smart Hub
        val afterDesktopRemoval = reorderedWs
            .removeCellFromPagerPage(1, "app:org.mozilla.firefox/Main")
            .removeCellFromPagerPage(0, "app:com.google.android.youtube/Main")
        assertEquals(0, afterDesktopRemoval.effectiveHubCells().size)
        assertEquals(listOf("fld:f_social"), afterDesktopRemoval.desktopPages[0].normalizedOrderIds())

        // 3. Remove individual shortcut from folder; removing all shortcuts prunes empty folder cleanly
        val afterOneRemoved = afterDesktopRemoval.removeAppFromFolder("f_social", "com.whatsapp/Main")
        assertEquals(
            listOf("com.vkontakte.android/Main", "org.telegram.messenger/Main"),
            afterOneRemoved.findFolderById("f_social")?.second?.appKeys,
        )
        val afterAllRemoved = afterOneRemoved
            .removeAppFromFolder("f_social", "com.vkontakte.android/Main")
            .removeAppFromFolder("f_social", "org.telegram.messenger/Main")
        assertEquals(null, afterAllRemoved.findFolderById("f_social"))
        assertEquals(emptyList<String>(), afterAllRemoved.desktopPages[0].normalizedOrderIds())
    }

    @Test fun glass2DWidgetsSupportArbitraryColRowResizeDualPostureMemoryAndPage0Hops() {
        val calWidget = studio.alot.volna.launcher.home.glass.GlassDesktopWidgetItem(
            id = "w_cal",
            slotId = "glass_ws_cal",
            spanCols = 2,
            spanRows = 2,
            heightDp = 184,
        )
        val initial = GlassWorkspaceState(
            initialized = true,
            hubCells = listOf(
                GlassDesktopCell.app("org.telegram.messenger/Main"),
                GlassDesktopCell.app("ru.yandex.weatherplugin/Main"),
            ),
            desktopPages = listOf(GlassDesktopPageState(id = "ws_1")),
        )

        // 1. Place Android widget directly on Page 0 (Table 1 of Glass Home!)
        val (withHubWidget, landedPage) = initial.addWidgetToDesktopPage(0, calWidget)
        assertEquals(0, landedPage)
        assertEquals(1, withHubWidget.hubWidgets.size)

        // 2. Resize to 4x4 on Cover / Spread 4-column grid (lifting old 2-row ceiling!)
        val resizedCover = withHubWidget.resizeWidgetOnPagerPage(
            pagerPage = 0,
            widgetId = "w_cal",
            newCols = 4,
            newRows = 4,
            columns = 4,
            isUnfoldedPanoramic = false,
        )
        val specsCover = resizedCover.buildHubPageState().buildGridSpecs(columns = 4, isUnfoldedPanoramic = false)
        val packedCover = studio.alot.volna.launcher.home.glass.GlassDesktopGridPacker.pack(specsCover, columns = 4)
        val calPlacement = packedCover.placements.first { it.stableId == "wid:w_cal" }
        assertEquals(4, calPlacement.colSpan)
        assertEquals(4, calPlacement.rowSpan)
        // App icons cleanly flow below row 4!
        val tgPlacement = packedCover.placements.first { it.stableId == "app:org.telegram.messenger/Main" }
        assertEquals(4, tgPlacement.row)

        // 3. Resize to panoramic 6x3 on Unfolded Fold without clobbering 4x4 Cover span!
        val resizedUnfolded = resizedCover.resizeWidgetOnPagerPage(
            pagerPage = 0,
            widgetId = "w_cal",
            newCols = 6,
            newRows = 3,
            columns = 6,
            isUnfoldedPanoramic = true,
        )
        val updatedW = resizedUnfolded.hubWidgets.single()
        assertEquals(6 to 3, updatedW.resolveSpans(columns = 6, isUnfoldedPanoramic = true))
        assertEquals(4 to 4, updatedW.resolveSpans(columns = 4, isUnfoldedPanoramic = false))

        // 4. Hop widget across hinge from Page 0 (Table 1) -> Page 1 (Table 2) and back!
        val (onPage1, p1) = resizedUnfolded.moveCellAcrossDesktopPages(0, "wid:w_cal", 1)
        assertEquals(1, p1)
        assertEquals(0, onPage1.hubWidgets.size)
        assertEquals(1, onPage1.desktopPages[0].widgets.size)

        val (backOnPage0, p0) = onPage1.moveCellAcrossDesktopPages(1, "wid:w_cal", -1)
        assertEquals(0, p0)
        assertEquals(1, backOnPage0.hubWidgets.size)
    }
}
