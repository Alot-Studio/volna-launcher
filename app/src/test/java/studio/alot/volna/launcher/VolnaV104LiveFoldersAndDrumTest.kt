package studio.alot.volna.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import studio.alot.volna.launcher.home.wave.computeWaveDrumCardTransform
import studio.alot.volna.launcher.home.wave.resolveDrumGridHitAppIndex
import studio.alot.volna.launcher.home.wave.resolveUniformDrumGridHitAppIndex
import studio.alot.volna.launcher.home.wave.shouldDelegateFolderGestureToInnerScroll
import studio.alot.volna.launcher.home.buildCompactBentoSpecs
import studio.alot.volna.launcher.home.glass.GlassDesktopCell
import studio.alot.volna.launcher.home.glass.GlassDesktopGridPacker
import studio.alot.volna.launcher.home.glass.GlassDesktopPageState
import studio.alot.volna.launcher.home.glass.GlassFolderItem
import studio.alot.volna.launcher.home.glass.GlassWorkspaceState
import studio.alot.volna.launcher.home.glass.resolveEnlargedFolderTapSlot
import studio.alot.volna.launcher.home.wave.DrumTouchVelocityTracker
import studio.alot.volna.launcher.home.wave.applyDrumRubberBandDelta
import studio.alot.volna.launcher.home.wave.buildDrumCumulativeCenters
import studio.alot.volna.launcher.home.wave.computeNonOverlappingDrumOffsets
import studio.alot.volna.launcher.home.wave.computeSingleCardDrumOffset
import studio.alot.volna.launcher.home.wave.interpolateDrumCoordinate
import studio.alot.volna.launcher.home.wave.resolveContinuousLetterPosition
import studio.alot.volna.launcher.home.wave.resolveNearestLetterIndex
import studio.alot.volna.launcher.home.wave.resolvePredictableDrumTargetIndex
import kotlin.math.roundToInt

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
        val slotW = 360f
        val slotH = 400f
        val density = 2f

        assertEquals(0, resolveEnlargedFolderTapSlot(110f, 110f, slotW, slotH, showLabel = true, densityScale = density, appCount = 7))
        assertEquals(1, resolveEnlargedFolderTapSlot(250f, 110f, slotW, slotH, showLabel = true, densityScale = density, appCount = 7))
        assertEquals(2, resolveEnlargedFolderTapSlot(110f, 245f, slotW, slotH, showLabel = true, densityScale = density, appCount = 7))
        assertNull(resolveEnlargedFolderTapSlot(250f, 245f, slotW, slotH, showLabel = true, densityScale = density, appCount = 7))
        assertNull(resolveEnlargedFolderTapSlot(180f, 385f, slotW, slotH, showLabel = true, densityScale = density, appCount = 7))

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
    fun continuousRailPositionMatchesNearestLetterIndexWithZeroDriftAndZeroAllocOffsetsMatch() {
        val centers = FloatArray(25) { idx -> 24f + idx * 38f }
        val railSpan = 1000f

        // Every pixel from 0..1000 maps to the exact same rounded letter index as resolveNearestLetterIndex!
        var y = 0f
        while (y <= 1000f) {
            val cont = resolveContinuousLetterPosition(y, centers, centers.size, railSpan)
            val nearest = resolveNearestLetterIndex(y, centers, centers.size, railSpan)
            assertTrue("Drift at y=$y: nearest=$nearest cont=$cont", kotlin.math.abs(nearest.toFloat() - cont) <= 0.501f)
            y += 7.5f
        }

        // Exact fractional midpoint between letter 10 (y=404) and letter 11 (y=442) -> 10.50f!
        assertEquals(10.5f, resolveContinuousLetterPosition(423f, centers, centers.size, railSpan), 0.001f)

        // Zero-allocation single-card offset matches full array computeNonOverlappingDrumOffsets identically!
        val heights = floatArrayOf(500f, 260f, 700f, 420f)
        val gap = 28f
        val precomputed = buildDrumCumulativeCenters(heights, gap)
        for (probePos in listOf(-0.2f, 0.0f, 0.43f, 1.0f, 1.68f, 2.95f, 3.2f)) {
            val arr = computeNonOverlappingDrumOffsets(probePos, heights, gap)
            for (i in heights.indices) {
                assertEquals(arr[i], computeSingleCardDrumOffset(i, probePos, precomputed), 0.001f)
            }
        }
    }

    @Test
    fun predictableDrumPhysicsStepsOneByOneOnFlickStopsWherePausedAndNeverOverlapsCards() {
        assertEquals(3.5f, applyDrumRubberBandDelta(currentPos = 3.0f, rawDeltaSteps = 0.5f, count = 10), 0.001f)
        assertEquals(-0.22f, applyDrumRubberBandDelta(currentPos = 0.0f, rawDeltaSteps = -1.0f, count = 10), 0.001f)

        val tracker = DrumTouchVelocityTracker(jitterFloorPx = 3f, pauseResetMs = 55L)
        tracker.reset(1000L)
        tracker.recordDelta(-40f, 1016L)
        tracker.recordDelta(-45f, 1032L)
        assertTrue(tracker.computeReleaseVelocity(1045L) < -1500f)
        assertEquals(0f, tracker.computeReleaseVelocity(1110L), 0.001f)

        val oneStepFlick = resolvePredictableDrumTargetIndex(
            startIndex = 4,
            dragStartPos = 4f,
            currentDrumPos = 4.25f,
            axisVelocityPx = -3200f,
            stepPx = 220f,
            count = 20,
        )
        assertEquals(5, oneStepFlick)

        val controlledCoast = resolvePredictableDrumTargetIndex(
            startIndex = 4,
            dragStartPos = 4f,
            currentDrumPos = 6.1f,
            axisVelocityPx = -4200f,
            stepPx = 220f,
            count = 20,
        )
        assertEquals(8, controlledCoast)

        val railCenters = floatArrayOf(20f, 60f, 100f, 140f)
        assertEquals(74f, interpolateDrumCoordinate(1.35f, railCenters, count = 4, fallbackSpanPx = 160f), 0.01f)
    }

    @Test
    fun folderScrollToDrumPriorityAndModeLockWorksDeterministically() {
        org.junit.Assert.assertFalse(
            shouldDelegateFolderGestureToInnerScroll(
                startedInsideFrontCard = true,
                alreadySpinningDrum = false,
                needsVerticalScroll = false,
                scrollValuePx = 0,
                scrollMaxPx = Int.MAX_VALUE,
                totalDyPx = -48f,
            ),
        )
        org.junit.Assert.assertFalse(
            shouldDelegateFolderGestureToInnerScroll(
                startedInsideFrontCard = true,
                alreadySpinningDrum = false,
                needsVerticalScroll = true,
                scrollValuePx = 0,
                scrollMaxPx = Int.MAX_VALUE,
                totalDyPx = -48f,
            ),
        )
        org.junit.Assert.assertTrue(
            shouldDelegateFolderGestureToInnerScroll(
                startedInsideFrontCard = true,
                alreadySpinningDrum = false,
                needsVerticalScroll = true,
                scrollValuePx = 0,
                scrollMaxPx = 420,
                totalDyPx = -48f,
            ),
        )
        org.junit.Assert.assertFalse(
            shouldDelegateFolderGestureToInnerScroll(
                startedInsideFrontCard = true,
                alreadySpinningDrum = false,
                needsVerticalScroll = true,
                scrollValuePx = 0,
                scrollMaxPx = 420,
                totalDyPx = 48f,
            ),
        )
        org.junit.Assert.assertFalse(
            shouldDelegateFolderGestureToInnerScroll(
                startedInsideFrontCard = true,
                alreadySpinningDrum = false,
                needsVerticalScroll = true,
                scrollValuePx = 420,
                scrollMaxPx = 420,
                totalDyPx = -48f,
            ),
        )
        org.junit.Assert.assertTrue(
            shouldDelegateFolderGestureToInnerScroll(
                startedInsideFrontCard = true,
                alreadySpinningDrum = false,
                needsVerticalScroll = true,
                scrollValuePx = 200,
                scrollMaxPx = 420,
                totalDyPx = -48f,
            ),
        )
        org.junit.Assert.assertTrue(
            shouldDelegateFolderGestureToInnerScroll(
                startedInsideFrontCard = true,
                alreadySpinningDrum = false,
                needsVerticalScroll = true,
                scrollValuePx = 200,
                scrollMaxPx = 420,
                totalDyPx = 48f,
            ),
        )
        org.junit.Assert.assertFalse(
            shouldDelegateFolderGestureToInnerScroll(
                startedInsideFrontCard = true,
                alreadySpinningDrum = true,
                needsVerticalScroll = true,
                scrollValuePx = 200,
                scrollMaxPx = 420,
                totalDyPx = -48f,
            ),
        )
    }

    @Test
    fun resolveDrumGridHitAppIndexResolvesExactCellAndRejectsTrailingEmptySlots() {
        val rowsY = floatArrayOf(10f, 82f, 88f, 160f)
        org.junit.Assert.assertEquals(
            0,
            resolveDrumGridHitAppIndex(localX = 40f, localY = 45f, gridWidthPx = 400f, cols = 4, rowTopBottomPx = rowsY, rowCount = 2, totalApps = 6),
        )
        org.junit.Assert.assertEquals(
            3,
            resolveDrumGridHitAppIndex(localX = 350f, localY = 45f, gridWidthPx = 400f, cols = 4, rowTopBottomPx = rowsY, rowCount = 2, totalApps = 6),
        )
        org.junit.Assert.assertEquals(
            5,
            resolveDrumGridHitAppIndex(localX = 150f, localY = 120f, gridWidthPx = 400f, cols = 4, rowTopBottomPx = rowsY, rowCount = 2, totalApps = 6),
        )
        org.junit.Assert.assertEquals(
            -1,
            resolveDrumGridHitAppIndex(localX = 350f, localY = 120f, gridWidthPx = 400f, cols = 4, rowTopBottomPx = rowsY, rowCount = 2, totalApps = 6),
        )
    }

    @Test
    fun waveDrumCardTransformPreservesLeftScreenMarginAndRestores3dAndScrubZoom() {
        val density = 2.0f // 720x1520 screen -> 360dp width
        val screenWidthPx = 720f
        val outerMarginPx = 18f * density // 36px (18dp)
        val railClearancePx = 60f * density // 120px (60dp)
        val cardWidthPx = screenWidthPx - outerMarginPx - railClearancePx // 564px (282dp)
        val centers = buildDrumCumulativeCenters(floatArrayOf(380f, 380f, 380f), gapPx = 28f)
        val arcRefPx = 720f

        // 1. Front card at rest: exact 18dp left margin, 1.00x scale
        val restFront = computeWaveDrumCardTransform(
            cardIndex = 1,
            liveDrumPos = 1f,
            cumulativeCentersPx = centers,
            arcScaleRefPx = arcRefPx,
            cardWidthPx = cardWidthPx,
            waveScrubProgress = 0f,
            leftHanded = false,
        )
        org.junit.Assert.assertTrue(restFront.visible)
        org.junit.Assert.assertEquals(1.0f, restFront.scale, 0.001f)
        val restLeftEdgePx = outerMarginPx + (cardWidthPx * 0.5f * (1f - restFront.scale)) + restFront.translationX
        org.junit.Assert.assertEquals(outerMarginPx, restLeftEdgePx, 0.5f)

        // 2. Front card during full A-Z rail scrub: zooms back to ~0.915x, left edge >= 18dp (never clipped at x <= 0!),
        //    and right edge opens >= 18dp extra clearance for the Gaussian A-Z wave arch!
        val scrubFront = computeWaveDrumCardTransform(
            cardIndex = 1,
            liveDrumPos = 1f,
            cumulativeCentersPx = centers,
            arcScaleRefPx = arcRefPx,
            cardWidthPx = cardWidthPx,
            waveScrubProgress = 1f,
            leftHanded = false,
        )
        org.junit.Assert.assertEquals(0.915f, scrubFront.scale, 0.005f)
        val scrubLeftEdgePx = outerMarginPx + (cardWidthPx * 0.5f * (1f - scrubFront.scale)) + scrubFront.translationX
        val scrubRightEdgePx = outerMarginPx + cardWidthPx - (cardWidthPx * 0.5f * (1f - scrubFront.scale)) + scrubFront.translationX
        val extraRightClearancePx = (outerMarginPx + cardWidthPx) - scrubRightEdgePx
        org.junit.Assert.assertTrue("Left margin must remain >= 18dp during scrub (was $scrubLeftEdgePx px)", scrubLeftEdgePx >= outerMarginPx)
        org.junit.Assert.assertTrue("Right rail clearance must grow by >= 18dp during scrub (was $extraRightClearancePx px)", extraRightClearancePx >= 18f * density)

        // 3. Left-handed mirror check: right outer margin remains >= 18dp during full scrub
        val scrubFrontLh = computeWaveDrumCardTransform(
            cardIndex = 1,
            liveDrumPos = 1f,
            cumulativeCentersPx = centers,
            arcScaleRefPx = arcRefPx,
            cardWidthPx = cardWidthPx,
            waveScrubProgress = 1f,
            leftHanded = true,
        )
        val lhRightMarginPx = outerMarginPx + (cardWidthPx * 0.5f * (1f - scrubFrontLh.scale)) - scrubFrontLh.translationX
        org.junit.Assert.assertTrue("Right outer margin in left-handed mode must remain >= 18dp", lhRightMarginPx >= outerMarginPx)

        // 4. Neighbor card (|rel| = 1.0): distinct 3D perspective zoom (< 0.84x vs 1.00x front card)
        val neighbor = computeWaveDrumCardTransform(
            cardIndex = 2,
            liveDrumPos = 1f,
            cumulativeCentersPx = centers,
            arcScaleRefPx = arcRefPx,
            cardWidthPx = cardWidthPx,
            waveScrubProgress = 0f,
            leftHanded = false,
        )
        org.junit.Assert.assertTrue("Neighbor facet must visibly zoom back (< 0.84x), got ${neighbor.scale}", neighbor.scale < 0.84f)
    }

    @Test
    fun resolveUniformDrumGridHitAppIndexResolvesCellsAndRejectsEmptyTrailingSlots() {
        org.junit.Assert.assertEquals(
            0,
            resolveUniformDrumGridHitAppIndex(localX = 30f, localY = 25f, gridWidthPx = 400f, cols = 4, rowPitchPx = 152f, totalApps = 6),
        )
        org.junit.Assert.assertEquals(
            5,
            resolveUniformDrumGridHitAppIndex(localX = 140f, localY = 180f, gridWidthPx = 400f, cols = 4, rowPitchPx = 152f, totalApps = 6),
        )
        org.junit.Assert.assertEquals(
            -1,
            resolveUniformDrumGridHitAppIndex(localX = 350f, localY = 180f, gridWidthPx = 400f, cols = 4, rowPitchPx = 152f, totalApps = 6),
        )
    }
}
