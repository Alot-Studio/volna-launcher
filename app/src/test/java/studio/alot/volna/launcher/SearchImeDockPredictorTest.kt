package studio.alot.volna.launcher

import android.content.res.Configuration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import studio.alot.volna.launcher.home.wave.VolnaSearchImeDockPredictor

class SearchImeDockPredictorTest {

    @Test
    fun `willSoftKeyboardOpen predicts touch vs physical keyboard and voice state`() {
        assertTrue(
            VolnaSearchImeDockPredictor.willSoftKeyboardOpen(
                isVoiceSessionActive = false,
                keyboardType = Configuration.KEYBOARD_NOKEYS,
                hardKeyboardHidden = Configuration.HARDKEYBOARDHIDDEN_YES,
                showImeWithHardKeyboard = false,
                hasEnabledIme = true,
            ),
        )
        assertFalse(
            VolnaSearchImeDockPredictor.willSoftKeyboardOpen(
                isVoiceSessionActive = true,
                keyboardType = Configuration.KEYBOARD_NOKEYS,
                hardKeyboardHidden = Configuration.HARDKEYBOARDHIDDEN_YES,
                showImeWithHardKeyboard = false,
                hasEnabledIme = true,
            ),
        )
        assertFalse(
            VolnaSearchImeDockPredictor.willSoftKeyboardOpen(
                isVoiceSessionActive = false,
                keyboardType = Configuration.KEYBOARD_QWERTY,
                hardKeyboardHidden = Configuration.HARDKEYBOARDHIDDEN_NO,
                showImeWithHardKeyboard = false,
                hasEnabledIme = true,
            ),
        )
        assertTrue(
            VolnaSearchImeDockPredictor.willSoftKeyboardOpen(
                isVoiceSessionActive = false,
                keyboardType = Configuration.KEYBOARD_QWERTY,
                hardKeyboardHidden = Configuration.HARDKEYBOARDHIDDEN_NO,
                showImeWithHardKeyboard = true,
                hasEnabledIme = true,
            ),
        )
        assertTrue(
            VolnaSearchImeDockPredictor.willSoftKeyboardOpen(
                isVoiceSessionActive = false,
                keyboardType = Configuration.KEYBOARD_QWERTY,
                hardKeyboardHidden = Configuration.HARDKEYBOARDHIDDEN_YES,
                showImeWithHardKeyboard = false,
                hasEnabledIme = true,
            ),
        )
        assertFalse(
            VolnaSearchImeDockPredictor.willSoftKeyboardOpen(
                isVoiceSessionActive = false,
                keyboardType = Configuration.KEYBOARD_NOKEYS,
                hardKeyboardHidden = Configuration.HARDKEYBOARDHIDDEN_YES,
                showImeWithHardKeyboard = false,
                hasEnabledIme = false,
            ),
        )
    }

    @Test
    fun `shouldShowOnboardingWellHints retires grid permanently after first search or existing history`() {
        assertTrue(
            VolnaSearchImeDockPredictor.shouldShowOnboardingWellHints(
                hasCompletedSearchPref = false,
                hasRecentSearchHistory = false,
            ),
        )
        assertFalse(
            VolnaSearchImeDockPredictor.shouldShowOnboardingWellHints(
                hasCompletedSearchPref = true,
                hasRecentSearchHistory = false,
            ),
        )
        assertFalse(
            VolnaSearchImeDockPredictor.shouldShowOnboardingWellHints(
                hasCompletedSearchPref = false,
                hasRecentSearchHistory = true,
            ),
        )
    }

    @Test
    fun `sanitizeMeasuredImeLiftPx filters nav-bar noise and extreme outliers`() {
        assertNull(VolnaSearchImeDockPredictor.sanitizeMeasuredImeLiftPx(40f, 2200f, 3f))
        assertNull(VolnaSearchImeDockPredictor.sanitizeMeasuredImeLiftPx(2000f, 2200f, 3f))
        val valid = VolnaSearchImeDockPredictor.sanitizeMeasuredImeLiftPx(912f, 2200f, 3f)
        assertNotNull(valid)
        assertEquals(912f, valid!!, 0.01f)
    }

    @Test
    fun `computeWellDockPlan maintains zero Frame-0 discontinuity across tap, pull, flick, and cold run`() {
        // 1. Tap-to-search with cached keyboard height -> docks immediately at 918px
        val tapPlan = VolnaSearchImeDockPredictor.computeWellDockPlan(
            willImeOpen = true,
            cachedImeLiftPx = 918f,
            fallbackImeLiftPx = 860f,
            openedFromPull = false,
            pullFromTop = false,
            releaseWellHeightPx = 0f,
            usableHeightPx = 2280f,
            densityScale = 3f,
        )
        assertEquals(918f, tapPlan.initialHoldPx, 0.001f)
        assertEquals(918f, tapPlan.targetDockPx, 0.001f)

        // 2. Full 100% pull release -> already at 918px, 0 movement needed
        val fullPullPlan = VolnaSearchImeDockPredictor.computeWellDockPlan(
            willImeOpen = true,
            cachedImeLiftPx = 918f,
            fallbackImeLiftPx = 860f,
            openedFromPull = true,
            pullFromTop = false,
            releaseWellHeightPx = 918f,
            usableHeightPx = 2280f,
            densityScale = 3f,
        )
        assertEquals(918f, fullPullPlan.initialHoldPx, 0.001f)
        assertEquals(918f, fullPullPlan.targetDockPx, 0.001f)

        // 3. Early upward flick at 510px -> starts at exact 510px (0 jump) and targets 918px
        val flickPlan = VolnaSearchImeDockPredictor.computeWellDockPlan(
            willImeOpen = true,
            cachedImeLiftPx = 918f,
            fallbackImeLiftPx = 860f,
            openedFromPull = true,
            pullFromTop = false,
            releaseWellHeightPx = 510f,
            usableHeightPx = 2280f,
            densityScale = 3f,
        )
        assertEquals(510f, flickPlan.initialHoldPx, 0.001f)
        assertEquals(918f, flickPlan.targetDockPx, 0.001f)

        // 4. Cold first-ever bottom pull to 740px -> stays motionless at 740px waiting for IME
        val coldPullPlan = VolnaSearchImeDockPredictor.computeWellDockPlan(
            willImeOpen = true,
            cachedImeLiftPx = null,
            fallbackImeLiftPx = 840f,
            openedFromPull = true,
            pullFromTop = false,
            releaseWellHeightPx = 740f,
            usableHeightPx = 2280f,
            densityScale = 3f,
        )
        assertEquals(740f, coldPullPlan.initialHoldPx, 0.001f)
        assertEquals(740f, coldPullPlan.targetDockPx, 0.001f)

        // 5. Physical keyboard suppressing IME -> starts at 400px (0 jump) and glides smoothly to 0px
        val hwKeyboardPlan = VolnaSearchImeDockPredictor.computeWellDockPlan(
            willImeOpen = false,
            cachedImeLiftPx = 918f,
            fallbackImeLiftPx = 860f,
            openedFromPull = true,
            pullFromTop = false,
            releaseWellHeightPx = 400f,
            usableHeightPx = 2280f,
            densityScale = 3f,
        )
        assertEquals(400f, hwKeyboardPlan.initialHoldPx, 0.001f)
        assertEquals(0f, hwKeyboardPlan.targetDockPx, 0.001f)
    }

    @Test
    fun `bucketKey separates portrait landscape and foldable width-height buckets`() {
        val coverPortrait = VolnaSearchImeDockPredictor.bucketKey(Configuration.ORIENTATION_PORTRAIT, 380, 840)
        val unfoldedInner = VolnaSearchImeDockPredictor.bucketKey(Configuration.ORIENTATION_PORTRAIT, 760, 840)
        val phoneLandscape = VolnaSearchImeDockPredictor.bucketKey(Configuration.ORIENTATION_LANDSCAPE, 840, 380)
        assertTrue(coverPortrait != unfoldedInner)
        assertTrue(coverPortrait != phoneLandscape)
    }
}
