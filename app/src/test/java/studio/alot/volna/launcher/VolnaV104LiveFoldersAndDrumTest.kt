package studio.alot.volna.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import studio.alot.volna.launcher.home.buildCompactBentoSpecs
import studio.alot.volna.launcher.home.glass.GlassDesktopCell
import studio.alot.volna.launcher.home.glass.GlassDesktopGridPacker
import studio.alot.volna.launcher.home.glass.GlassDesktopPageState
import studio.alot.volna.launcher.home.glass.GlassFolderItem
import studio.alot.volna.launcher.home.glass.GlassWorkspaceState
import studio.alot.volna.launcher.home.wave.applyDrumRubberBandDelta
import studio.alot.volna.launcher.home.wave.interpolateDrumCoordinate
import studio.alot.volna.launcher.home.wave.resolveDrumFlingTargetIndex

class VolnaV104LiveFoldersAndDrumTest {

    @Test
    fun enlargedGlassFolderOccupies2x2GridBlockAndTogglesBackTo1x1Cleanly() {
        val shopFolder = GlassFolderItem(
            id = "f_shops",
            title = "$$$",
            appKeys = listOf(
                "com.yandex.lavka/Main",
                "ru.ozon.app.android/Main",
                "ru.samokat.client/Main",
                "com.wildberries.ru/Main",
                "com.alibaba.aliexpresshd/Main",
                "com.avito.android/Main",
                "ru.beru.android/Main",
            ),
            enlarged = true,
        )
        val page = GlassDesktopPageState(
            id = "ws_1",
            cells = listOf(
                GlassDesktopCell.folder(shopFolder),
                GlassDesktopCell.app("com.discord/Main"),
                GlassDesktopCell.app("com.idamob.tinkoff.android/Main"),
                GlassDesktopCell.app("ru.mvideo.app/Main"),
                GlassDesktopCell.app("ru.fourpda.client/Main"),
            ),
            itemOrder = listOf(
                "fld:f_shops",
                "app:com.discord/Main",
                "app:com.idamob.tinkoff.android/Main",
                "app:ru.mvideo.app/Main",
                "app:ru.fourpda.client/Main",
            ),
        )

        // 1. Enlarged folder emits 2x2 span and packs two stacked rows of 1x1 shortcuts right beside it!
        val specs = page.buildGridSpecs(columns = 4)
        val packed = GlassDesktopGridPacker.pack(specs, columns = 4)
        val byId = packed.placements.associateBy { it.stableId }

        val folderPlacement = byId.getValue("fld:f_shops")
        assertEquals(0, folderPlacement.col)
        assertEquals(0, folderPlacement.row)
        assertEquals(2, folderPlacement.colSpan)
        assertEquals(2, folderPlacement.rowSpan)

        // Row 0 cols 2..3 and Row 1 cols 2..3 hold the 4 neighbor 1x1 shortcuts (2 total rows, zero wasted space!)
        assertEquals(2, packed.totalRows)
        assertEquals(2 to 0, byId.getValue("app:com.discord/Main").let { it.col to it.row })
        assertEquals(3 to 0, byId.getValue("app:com.idamob.tinkoff.android/Main").let { it.col to it.row })
        assertEquals(2 to 1, byId.getValue("app:ru.mvideo.app/Main").let { it.col to it.row })
        assertEquals(3 to 1, byId.getValue("app:ru.fourpda.client/Main").let { it.col to it.row })

        // 2. 1-tap toggleFolderEnlarged flips 2x2 -> 1x1 -> 2x2 while preserving exact app sort order!
        val ws = GlassWorkspaceState(initialized = true, desktopPages = listOf(page))
        val toggledCompact = ws.toggleFolderEnlarged("f_shops")
        val compactFolder = toggledCompact.findFolderById("f_shops")!!.second
        assertFalse(compactFolder.enlarged)
        assertEquals(shopFolder.appKeys, compactFolder.appKeys)
        val compactSpec = toggledCompact.desktopPages.single().buildGridSpecs(columns = 4).first { it.stableId == "fld:f_shops" }
        assertEquals(1 to 1, compactSpec.colSpan to compactSpec.rowSpan)

        val toggledBack = toggledCompact.toggleFolderEnlarged("f_shops")
        assertTrue(toggledBack.findFolderById("f_shops")!!.second.enlarged)
    }

    @Test
    fun compactModeBentoSpecsPack3PlusAppFoldersAs2x2AndSmallOrToggledFoldersAs1x1() {
        val specs = buildCompactBentoSpecs(
            favoriteStableIds = listOf("org.telegram.messenger/Main", "com.whatsapp/Main"),
            folderIdCountAndEnlarged = listOf(
                Triple("f_delivery", 5, true),   // >= 3 apps & enlarged -> 2x2 Bento Live Folder
                Triple("f_pair", 2, true),       // < 3 apps -> stays 1x1
                Triple("f_collapsed", 6, false), // explicitly toggled to 1x1 -> stays 1x1
            ),
            columns = 4,
        )
        val byId = specs.associateBy { it.stableId }
        assertEquals(2 to 2, byId.getValue("fld:f_delivery").let { it.colSpan to it.rowSpan })
        assertEquals(1 to 1, byId.getValue("fld:f_pair").let { it.colSpan to it.rowSpan })
        assertEquals(1 to 1, byId.getValue("fld:f_collapsed").let { it.colSpan to it.rowSpan })

        val packed = GlassDesktopGridPacker.pack(specs, columns = 4)
        // Verify zero cell overlaps across the entire 2D Bento layout
        val occupied = HashSet<Pair<Int, Int>>()
        for (p in packed.placements) {
            for (dr in 0 until p.rowSpan) {
                for (dc in 0 until p.colSpan) {
                    assertTrue("Collision at (${p.col + dc}, ${p.row + dr})", occupied.add((p.col + dc) to (p.row + dr)))
                }
            }
        }
    }

    @Test
    fun drumRubberBandAndMomentumFlingSpinAcrossSingleAndMultipleBucketsSmoothly() {
        // 1. Inside [0..9], drum rotates 1:1 with finger delta; beyond 0 or 9, rubber-bands at 0.24x
        assertEquals(3.5f, applyDrumRubberBandDelta(currentPos = 3.0f, rawDeltaSteps = 0.5f, count = 10), 0.001f)
        val pastTop = applyDrumRubberBandDelta(currentPos = 0.0f, rawDeltaSteps = -1.0f, count = 10)
        assertEquals(-0.24f, pastTop, 0.001f)
        val pastBottom = applyDrumRubberBandDelta(currentPos = 9.0f, rawDeltaSteps = 1.0f, count = 10)
        assertEquals(9.24f, pastBottom, 0.001f)

        // 2. Short crisp flick forward (negative axis velocity = swipe UP in Wave / LEFT in Glass) advances +1 bucket
        val flickNext = resolveDrumFlingTargetIndex(
            startIndex = 4,
            currentDrumPos = 4.14f,
            axisVelocityPx = -680f,
            stepPx = 220f,
            count = 15,
        )
        assertEquals(5, flickNext)

        // 3. Fast full-screen spin flings smoothly across multiple letters (+3..+4 buckets) and clamps cleanly
        val multiSpinForward = resolveDrumFlingTargetIndex(
            startIndex = 4,
            currentDrumPos = 4.8f,
            axisVelocityPx = -3300f, // 15 steps/sec * 0.20 = +3.0 steps -> ~7.8 -> rounds to 8
            stepPx = 220f,
            count = 15,
        )
        assertEquals(8, multiSpinForward)

        val multiSpinBackwardClamped = resolveDrumFlingTargetIndex(
            startIndex = 1,
            currentDrumPos = 0.5f,
            axisVelocityPx = 4200f,
            stepPx = 220f,
            count = 15,
        )
        assertEquals(0, multiSpinBackwardClamped)

        // 4. Fractional drum coordinate interpolates A-Z Gaussian wave rail smoothly mid-spin
        val centers = floatArrayOf(20f, 60f, 100f, 140f)
        assertEquals(74f, interpolateDrumCoordinate(1.35f, centers, count = 4, fallbackSpanPx = 160f), 0.01f)
    }
}
