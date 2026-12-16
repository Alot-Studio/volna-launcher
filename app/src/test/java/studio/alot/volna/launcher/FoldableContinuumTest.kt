package studio.alot.volna.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import studio.alot.volna.launcher.core.HardwareFoldSignal
import studio.alot.volna.launcher.core.VolnaPostureKind
import studio.alot.volna.launcher.core.VolnaSpatialContinuum

class FoldableContinuumTest {

    @Test
    fun spatialContinuumClassifiesCompactLandscapeFoldFlexAndTabletDeterministically() {
        // 1. Compact phone / Fold outer cover screen
        val compact = VolnaSpatialContinuum.resolvePosture(
            widthDp = 360,
            heightDp = 800,
            density = 3.0f,
            foldSignal = HardwareFoldSignal.NONE,
        )
        assertEquals(VolnaPostureKind.COMPACT_PORTRAIT, compact.kind)
        assertEquals("compact", compact.protocolId)
        assertFalse(compact.isLargeScreen)
        assertFalse(compact.isDualPaneSettings)
        assertEquals(4, compact.recommendedGridColumns(4))

        // 2. Rotated landscape smartphone
        val landscape = VolnaSpatialContinuum.resolvePosture(
            widthDp = 800,
            heightDp = 380,
            density = 3.0f,
            foldSignal = HardwareFoldSignal.NONE,
        )
        assertEquals(VolnaPostureKind.COMPACT_LANDSCAPE, landscape.kind)
        assertTrue(landscape.isDualWingCandidate)

        // 3. Unfolded Book Foldable with physical vertical hinge crease
        val bookFold = VolnaSpatialContinuum.resolvePosture(
            widthDp = 740,
            heightDp = 840,
            density = 3.0f,
            foldSignal = HardwareFoldSignal(
                hasFold = true,
                isVerticalHinge = true,
                isHalfOpened = true,
                isSeparating = true,
                hingeLeftPx = 1104,
                hingeRightPx = 1122,
                hingeTopPx = 0,
                hingeBottomPx = 2520,
            ),
        )
        assertEquals(VolnaPostureKind.BOOK_DUAL_WING, bookFold.kind)
        assertEquals("book_unfolded", bookFold.protocolId)
        assertTrue(bookFold.isLargeScreen)
        assertTrue(bookFold.isDualPaneSettings)
        assertTrue(bookFold.isFloatingCommandSearch)
        assertTrue(bookFold.supportsSplitScreen)
        assertNotNull(bookFold.hingeStartDp)

        val (leftW, gutterDp, rightW) = bookFold.computeDualWingSplit(contextOnLeft = true)
        assertTrue(gutterDp >= 24)
        assertEquals(1.0f, leftW + rightW, 0.001f)

        // 4. Tabletop Flex Mode (Half-opened horizontal fold sitting on a desk)
        val tabletop = VolnaSpatialContinuum.resolvePosture(
            widthDp = 680,
            heightDp = 780,
            density = 3.0f,
            foldSignal = HardwareFoldSignal(
                hasFold = true,
                isVerticalHinge = false,
                isHalfOpened = true,
                isSeparating = true,
                hingeLeftPx = 0,
                hingeRightPx = 2040,
                hingeTopPx = 1164,
                hingeBottomPx = 1188,
            ),
        )
        assertEquals(VolnaPostureKind.TABLETOP_FLEX, tabletop.kind)
        assertEquals("tabletop_flex", tabletop.protocolId)
        assertEquals(388, tabletop.hingeStartDp)

        // 5. Large Landscape Tablet / DeX Studio
        val tablet = VolnaSpatialContinuum.resolvePosture(
            widthDp = 1280,
            heightDp = 800,
            density = 2.0f,
            foldSignal = HardwareFoldSignal.NONE,
        )
        assertEquals(VolnaPostureKind.TABLET_STUDIO, tablet.kind)
        assertEquals("tablet_studio", tablet.protocolId)
        assertTrue(tablet.isDualPaneSettings)
        assertEquals(7, tablet.recommendedGridColumns(4))
    }

    @Test
    fun bookSpreadSplitAndBentoDualPostureMemoryKeepCoverAndUnfoldedIndependent() {
        val bookFold = VolnaSpatialContinuum.resolvePosture(
            widthDp = 760,
            heightDp = 840,
            density = 3.0f,
            foldSignal = HardwareFoldSignal(
                hasFold = true,
                isVerticalHinge = true,
                isHalfOpened = false,
                isSeparating = true,
                hingeLeftPx = 1130,
                hingeRightPx = 1150,
                hingeTopPx = 0,
                hingeBottomPx = 2520,
            ),
        )
        assertTrue(bookFold.isBookSpreadEligible)
        val (lw, gutter, rw) = bookFold.computeSymmetricBookSpreadSplit()
        assertTrue(gutter >= 20)
        assertEquals(1.0f, lw + rw, 0.001f)

        val slot = studio.alot.volna.launcher.core.DeckWidgetSlot(
            slotId = "deck_cal",
            heightDp = 180,
            spanCols = 4,
            spanRows = 2,
            unfoldedSpanCols = 2,
            unfoldedSpanRows = 3,
        )
        assertEquals(4 to 2, slot.effectiveBentoSpans(isUnfolded = false))
        assertEquals(2 to 3, slot.effectiveBentoSpans(isUnfolded = true))
    }
}
