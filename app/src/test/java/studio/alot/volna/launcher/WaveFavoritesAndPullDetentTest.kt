package studio.alot.volna.launcher

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import studio.alot.volna.launcher.core.WaveLauncherState
import studio.alot.volna.launcher.home.wave.VolnaSearchPullState
import studio.alot.volna.launcher.home.wave.resolveEffectiveWaveFavoritePackages

class WaveFavoritesAndPullDetentTest {

    private val defaultJsonFavorites = listOf(
        "org.telegram.messenger",
        "ru.oneme.app",
        "com.whatsapp",
        "org.mozilla.firefox",
        "com.google.android.apps.bard",
        "com.deepseek.chat",
        "com.android.settings",
    )

    @Test
    fun uncheckingDefaultFavoriteRemovesItImmediatelyWithoutZombieResurrection() {
        // 1. Existing user who unchecked DeepSeek and added Yandex Browser in WaveLauncherState
        val stateWithoutDeepSeek = WaveLauncherState(
            favorites = listOf(
                "org.telegram.messenger",
                "ru.oneme.app",
                "com.whatsapp",
                "org.mozilla.firefox",
                "com.google.android.apps.bard",
                "com.android.settings",
                "com.yandex.browser",
            ),
            favoritesCustomized = true,
        )
        val resolved = resolveEffectiveWaveFavoritePackages(
            waveState = stateWithoutDeepSeek,
            configFavorites = defaultJsonFavorites,
            activeProfileFavoritesOverride = null,
        )
        assertFalse("DeepSeek must NOT resurrect from launcher.json or COMMON_MESSENGER_AND_DAILY_FAVORITES", "com.deepseek.chat" in resolved)
        assertFalse("Telegram X must NOT inject itself from COMMON_MESSENGER_AND_DAILY_FAVORITES", "org.thunderdog.challegram" in resolved)
        assertTrue("User-added Yandex Browser must remain in Favorites", "com.yandex.browser" in resolved)

        // 2. Even on a pre-b132 state file (favoritesCustomized == false) where favorites list is non-empty,
        // waveState.favorites is honored verbatim without re-merging launcher.json defaults!
        val upgradedPreB132State = stateWithoutDeepSeek.copy(favoritesCustomized = false)
        val resolvedUpgraded = resolveEffectiveWaveFavoritePackages(
            waveState = upgradedPreB132State,
            configFavorites = defaultJsonFavorites,
            activeProfileFavoritesOverride = null,
        )
        assertFalse("com.deepseek.chat" in resolvedUpgraded)
        assertEquals(stateWithoutDeepSeek.favorites, resolvedUpgraded)

        // 3. Intentionally emptying all favorites stays empty when favoritesCustomized == true
        val intentionallyEmpty = WaveLauncherState(favorites = emptyList(), favoritesCustomized = true)
        assertTrue(
            resolveEffectiveWaveFavoritePackages(intentionallyEmpty, defaultJsonFavorites, null).isEmpty(),
        )

        // 4. Active Focus Profile override wins when non-empty
        val workOverride = listOf("com.google.android.apps.bard", "ai.zapomin.app")
        assertEquals(
            workOverride,
            resolveEffectiveWaveFavoritePackages(stateWithoutDeepSeek, defaultJsonFavorites, workOverride),
        )
    }

    @Test
    fun midScrollSpilloverIntoBottomStopNeverTriggersAccidentalSearch() {
        // Simulate 3x density screen: commitThreshold = 354px (118dp), restingClutch = 72px (24dp), spilloverClutch = 204px (68dp)
        val pull = VolnaSearchPullState(
            scope = CoroutineScope(Dispatchers.Unconfined),
            commitThresholdPx = 354f,
            restingBottomClutchPx = 72f,
            spilloverBottomClutchPx = 204f,
            restingTopClutchPx = 24f,
            spilloverTopClutchPx = 144f,
        )

        // Case A: User scrolls down through favorites to reach bottom notifications (-250px consumed by verticalScroll),
        // hits bottom stop with -160px leftover drag + fast upward fling (-2100 px/s).
        pull.onTouchDown()
        pull.notifyContentScrolled(-250f)
        pull.addDelta(
            deltaPx = -160f,
            intendedPolarity = -1,
            intendedActionId = "search",
            onHalfwayTick = {},
            onCommitArmedTick = {},
            onDisarmedTick = {},
        )
        assertEquals("Spillover inside 68dp boundary stop must keep Search progress at 0", 0f, pull.progress, 0.001f)
        var committed: String? = null
        pull.settleOnRelease(velocityY = -2100f) { committed = it }
        assertEquals(null, committed)

        // Case B: Even a huge scroll overshoot (-320px leftover after scrolling, exceeding 204px spillover clutch to ~29% progress)
        // followed by a fast -2400 px/s fling MUST NOT auto-trigger Search because touchSessionScrolledContent blocks velocity shortcut!
        pull.onTouchDown()
        pull.notifyContentScrolled(-180f)
        pull.addDelta(
            deltaPx = -320f,
            intendedPolarity = -1,
            intendedActionId = "search",
            onHalfwayTick = {},
            onCommitArmedTick = {},
            onDisarmedTick = {},
        )
        assertTrue(pull.progress in 0.1f..0.45f)
        pull.settleOnRelease(velocityY = -2400f) { committed = it }
        assertEquals("Mid-scroll fling must never catapult user into Search", null, committed)
    }

    @Test
    fun restingMagneticDetentAbsorbsSmallNotificationDriftsAndCommitsOnIntentionalPull() {
        val pull = VolnaSearchPullState(
            scope = CoroutineScope(Dispatchers.Unconfined),
            commitThresholdPx = 354f,
            restingBottomClutchPx = 72f,
            spilloverBottomClutchPx = 204f,
        )

        // 1. Small 55px (~18dp) upward finger drift while tapping/swiping bottom notification cards -> absorbed silently!
        pull.onTouchDown()
        pull.addDelta(
            deltaPx = -55f,
            intendedPolarity = -1,
            intendedActionId = "search",
            onHalfwayTick = {},
            onCommitArmedTick = {},
            onDisarmedTick = {},
        )
        assertEquals(0f, pull.progress, 0.001f)
        assertTrue(pull.bottomClutchTensionFraction > 0.7f)
        pull.clearClutchOnPointerUp()
        assertEquals(0f, pull.bottomClutchTensionFraction, 0.001f)

        // 2. Intentional upward pull from resting state (-72px magnetic latch + -460px pull) -> arms and opens Search cleanly!
        var clutchTicked = false
        var armedTicked = false
        pull.onTouchDown()
        pull.addDelta(
            deltaPx = -532f,
            intendedPolarity = -1,
            intendedActionId = "search",
            onClutchDetentReleaseTick = { clutchTicked = true },
            onHalfwayTick = {},
            onCommitArmedTick = { armedTicked = true },
            onDisarmedTick = {},
        )
        assertTrue(clutchTicked)
        assertTrue(armedTicked)
        assertTrue(pull.thresholdArmed)

        var committed: String? = null
        pull.settleOnRelease(velocityY = -300f) { committed = it }
        assertEquals("search", committed)
    }
}
