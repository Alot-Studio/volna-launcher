package studio.alot.volna.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import studio.alot.volna.launcher.home.buildCompactBentoSpecs
import studio.alot.volna.launcher.home.glass.GlassDesktopCell
import studio.alot.volna.launcher.home.glass.GlassDesktopGridPacker
import studio.alot.volna.launcher.home.glass.GlassDesktopPageState
import studio.alot.volna.launcher.home.glass.GlassFolderItem
import studio.alot.volna.launcher.home.glass.GlassWorkspaceState
import studio.alot.volna.launcher.home.glass.resolveEnlargedFolderTapSlot
import studio.alot.volna.launcher.home.wave.DrumTouchVelocityTracker
import studio.alot.volna.launcher.home.wave.applyDrumRubberBandDelta
import studio.alot.volna.launcher.home.wave.computeNonOverlappingDrumOffsets
import studio.alot.volna.launcher.home.wave.interpolateDrumCoordinate
import studio.alot.volna.launcher.home.wave.resolvePredictableDrumTargetIndex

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

        val specs = page.buildGridSpecs(columns = 4)
        val packed = GlassDesktopGridPacker.pack(specs, columns = 4)
        val byId = packed.placements.associateBy { it.stableId }

        val folderPlacement = byId.getValue("fld:f_shops")
        assertEquals(0, folderPlacement.col)
        assertEquals(0, folderPlacement.row)
        assertEquals(2, folderPlacement.colSpan)
        assertEquals(2, folderPlacement.rowSpan)
        assertEquals(2, packed.totalRows)

        val ws = GlassWorkspaceState(initialized = true, desktopPages = listOf(page))
        val toggledCompact = ws.toggleFolderEnlarged("f_shops")
        assertFalse(toggledCompact.findFolderById("f_shops")!!.second.enlarged)
        val toggledBack = toggledCompact.toggleFolderEnlarged("f_shops")
        assertTrue(toggledBack.findFolderById("f_shops")!!.second.enlarged)
    }

    @Test
    fun enlargedFolderDirectLaunchHitTesterLaunchesTop3AppsAndOpensFolderOn4thPortalOrLabel() {
        // 2x2 slot: 180x200dp at density=2f -> 360x400px
        val slotW = 360f
        val slotH = 400f
        val density = 2f

        // 7-app folder: Quadrants 0 (Top-Left), 1 (Top-Right), 2 (Bottom-Left) launch apps 0, 1, 2 directly!
        assertEquals(0, resolveEnlargedFolderTapSlot(110f, 110f, slotW, slotH, showLabel = true, densityScale = density, appCount = 7))
        assertEquals(1, resolveEnlargedFolderTapSlot(250f, 110f, slotW, slotH, showLabel = true, densityScale = density, appCount = 7))
        assertEquals(2, resolveEnlargedFolderTapSlot(110f, 245f, slotW, slotH, showLabel = true, densityScale = density, appCount = 7))

        // Quadrant 3 (Bottom-Right 2x2 mini-grid portal) returns null -> opens full folder!
        assertNull(resolveEnlargedFolderTapSlot(250f, 245f, slotW, slotH, showLabel = true, densityScale = density, appCount = 7))

        // Tapping folder title label below the squircle returns null -> opens full folder!
        assertNull(resolveEnlargedFolderTapSlot(180f, 385f, slotW, slotH, showLabel = true, densityScale = density, appCount = 7))

        // 4-app folder: Quadrant 3 ALSO launches app #3 directly (while label below still opens folder)!
        assertEquals(3, resolveEnlargedFolderTapSlot(250f, 245f, slotW, slotH, showLabel = true, densityScale = density, appCount = 4))
        assertNull(resolveEnlargedFolderTapSlot(180f, 385f, slotW, slotH, showLabel = true, densityScale = density, appCount = 4))
    }

    @Test
    fun compactModeBentoSpecsPack3PlusAppFoldersAs2x2AndSmallOrToggledFoldersAs1x1() {
        val specs = buildCompactBentoSpecs(
            favoriteStableIds = listOf("org.telegram.messenger/Main", "com.whatsapp/Main"),
            folderIdCountAndEnlarged = listOf(
                Triple("f_delivery", 5, true),
                Triple("f_pair", 2, true),
                Triple("f_collapsed", 6, false),
            ),
            columns = 4,
        )
        val byId = specs.associateBy { it.stableId }
        assertEquals(2 to 2, byId.getValue("fld:f_delivery").let { it.colSpan to it.rowSpan })
        assertEquals(1 to 1, byId.getValue("fld:f_pair").let { it.colSpan to it.rowSpan })
        assertEquals(1 to 1, byId.getValue("fld:f_collapsed").let { it.colSpan to it.rowSpan })
    }

    @Test
    fun predictableDrumPhysicsStepsOneByOneOnFlickStopsWherePausedAndNeverOverlapsCards() {
        // 1. Rubber-band inside & outside bounds
        assertEquals(3.5f, applyDrumRubberBandDelta(currentPos = 3.0f, rawDeltaSteps = 0.5f, count = 10), 0.001f)
        assertEquals(-0.22f, applyDrumRubberBandDelta(currentPos = 0.0f, rawDeltaSteps = -1.0f, count = 10), 0.001f)

        // 2. Pause-aware velocity tracker zeroes velocity if finger paused >= 55ms before release (no bounce back!)
        val tracker = DrumTouchVelocityTracker(jitterFloorPx = 3f, pauseResetMs = 55L)
        tracker.reset(1000L)
        tracker.recordDelta(-40f, 1016L)
        tracker.recordDelta(-45f, 1032L)
        assertTrue(tracker.computeReleaseVelocity(1045L) < -1500f)
        // Finger pauses 70ms on target letter before lifting -> velocity is 0 -> lands strictly on centered letter!
        assertEquals(0f, tracker.computeReleaseVelocity(1110L), 0.001f)
        assertEquals(
            6,
            resolvePredictableDrumTargetIndex(
                startIndex = 8,
                dragStartPos = 8f,
                currentDrumPos = 6.12f,
                axisVelocityPx = 0f,
                stepPx = 220f,
                count = 20,
            ),
        )

        // 3. Casual short flick NEVER flies 6 letters away: strictly advances +1 bucket (N -> O)!
        val oneStepFlick = resolvePredictableDrumTargetIndex(
            startIndex = 4,
            dragStartPos = 4f,
            currentDrumPos = 4.25f,
            axisVelocityPx = -3200f, // even very fast short flick!
            stepPx = 220f,
            count = 20,
        )
        assertEquals(5, oneStepFlick)

        // 4. Long deliberate swipe + fast release coasts smoothly by at most +2 extra buckets, never backwards!
        val controlledCoast = resolvePredictableDrumTargetIndex(
            startIndex = 4,
            dragStartPos = 4f,
            currentDrumPos = 6.1f,
            axisVelocityPx = -4200f,
            stepPx = 220f,
            count = 20,
        )
        assertEquals(8, controlledCoast) // 6 + 2 max coast = 8 (predictable!)

        // 5. Non-overlapping card spacing guarantees clean positive air gap even between 1-row L (260px) and 4-row S (700px)
        val heights = floatArrayOf(500f, 260f, 700f, 420f)
        val gap = 28f
        for (probePos in listOf(0.0f, 0.5f, 1.0f, 1.5f, 2.0f, 2.5f)) {
            val offsets = computeNonOverlappingDrumOffsets(drumPos = probePos, cardExtentsPx = heights, gapPx = gap)
            for (i in 0 until heights.size - 1) {
                val centerDist = offsets[i + 1] - offsets[i]
                val minRequired = (heights[i] * 0.5f + heights[i + 1] * 0.5f) * 0.92f + gap * 0.9f
                assertTrue("Cards $i and ${i + 1} overlapped at pos=$probePos ($centerDist < $minRequired)", centerDist >= minRequired)
            }
        }

        val railCenters = floatArrayOf(20f, 60f, 100f, 140f)
        assertEquals(74f, interpolateDrumCoordinate(1.35f, railCenters, count = 4, fallbackSpanPx = 160f), 0.01f)
    }
}
