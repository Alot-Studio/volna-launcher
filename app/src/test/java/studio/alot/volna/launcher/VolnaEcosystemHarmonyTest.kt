package studio.alot.volna.launcher

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import studio.alot.volna.launcher.core.ExternalRouters
import studio.alot.volna.launcher.core.ThemeConfig
import studio.alot.volna.launcher.plugins.VolnaHostThemeProvider
import studio.alot.volna.launcher.theme.GlyphContentBounds
import studio.alot.volna.launcher.theme.VolnaGlassIconSynthesizer
import studio.alot.volna.launcher.theme.wcagContrastRatio
import studio.alot.volna.launcher.wallpaper.VolnaAuroraLiveWallpaperService
import java.time.LocalTime
import kotlin.math.abs

class VolnaEcosystemHarmonyTest {

    @Test
    fun auroraWallpaperMonetSeedTracksExplicitUserAccentAndCircadianAutoModes() {
        val customDark = VolnaAuroraLiveWallpaperService.computeMonetSeedTriplet(
            theme = ThemeConfig(mode = "dark", background = "aurora", accent = "#F472B6"),
            time = LocalTime.of(22, 30),
            systemDark = true,
        )
        assertEquals(Color(0xFFF472B6).toArgb(), customDark.primaryArgb)
        assertTrue(customDark.isDark)
        assertFalse(customDark.supportsDarkText)

        val whiteOnLight = VolnaAuroraLiveWallpaperService.computeMonetSeedTriplet(
            theme = ThemeConfig(mode = "light", background = "aurora", accent = "#FFFFFF"),
            time = LocalTime.of(11, 0),
            systemDark = false,
        )
        assertNotEquals(Color.White.toArgb(), whiteOnLight.primaryArgb)
        assertFalse(whiteOnLight.isDark)
        assertTrue(whiteOnLight.supportsDarkText)

        val morningLight = VolnaAuroraLiveWallpaperService.computeMonetSeedTriplet(
            theme = ThemeConfig(mode = "light", background = "aurora", accent = "wallpaper"),
            time = LocalTime.of(9, 0),
            systemDark = false,
        )
        val midnightDark = VolnaAuroraLiveWallpaperService.computeMonetSeedTriplet(
            theme = ThemeConfig(mode = "dark", background = "aurora", accent = "wallpaper"),
            time = LocalTime.of(1, 30),
            systemDark = true,
        )
        assertNotEquals(morningLight.primaryArgb, midnightDark.primaryArgb)
        assertTrue(morningLight.supportsDarkText)
        assertFalse(midnightDark.supportsDarkText)

        val lavenderFixed = VolnaAuroraLiveWallpaperService.computeMonetSeedTriplet(
            theme = ThemeConfig(mode = "auto", background = "#F3ECF8", accent = "wallpaper"),
            time = LocalTime.of(14, 0),
            systemDark = false,
        )
        assertTrue(lavenderFixed.supportsDarkText)

        val oledFixed = VolnaAuroraLiveWallpaperService.computeMonetSeedTriplet(
            theme = ThemeConfig(mode = "dark", background = "#000000", accent = "#6EE7B7"),
            time = LocalTime.of(14, 0),
            systemDark = true,
        )
        assertFalse(oledFixed.supportsDarkText)
        assertEquals(Color(0xFF6EE7B7).toArgb(), oledFixed.primaryArgb)
    }

    @Test
    fun glassIconSynthesizerDetectsSilhouettesAndPreventsWhiteOnWhiteInLightMode() {
        val w = 24
        val h = 24
        val whiteLogoPixels = IntArray(w * h) { idx ->
            val x = idx % w
            val y = idx / w
            if (x in 7..16 && y in 7..16) 0xFFFFFFFF.toInt() else 0x00000000
        }
        assertTrue(VolnaGlassIconSynthesizer.hasTransparentSilhouette(whiteLogoPixels, w, h))

        val opaqueSquare = IntArray(w * h) { 0xFF2563EB.toInt() }
        assertFalse(VolnaGlassIconSynthesizer.hasTransparentSilhouette(opaqueSquare, w, h))

        val lightPalette = VolnaGlassIconSynthesizer.computeFrostedIconPalette(Color(0xFFA8C7FA), isDark = false)
        val harmonizedLight = VolnaGlassIconSynthesizer.harmonizeForegroundPixels(whiteLogoPixels, lightPalette)
        assertEquals(0, harmonizedLight[0] ushr 24)
        val centerGlyphColor = Color(harmonizedLight[12 * w + 12])
        val lightPlateColor = Color(lightPalette.topPlateArgb)
        assertTrue(
            "Expected crisp WCAG contrast on Light frosted icon plate, got ${wcagContrastRatio(centerGlyphColor, lightPlateColor)}",
            wcagContrastRatio(centerGlyphColor, lightPlateColor) >= 4.0f,
        )

        val multiTonePixels = IntArray(w * h) { idx ->
            val x = idx % w
            val y = idx / w
            when {
                x in 6..11 && y in 7..16 -> 0xFFE53935.toInt()
                x in 12..17 && y in 7..16 -> 0xFF111827.toInt()
                else -> 0x00000000
            }
        }
        val darkPalette = VolnaGlassIconSynthesizer.computeFrostedIconPalette(Color(0xFF5C9DFF), isDark = true)
        val harmonizedMulti = VolnaGlassIconSynthesizer.harmonizeForegroundPixels(multiTonePixels, darkPalette)
        assertNotEquals(harmonizedMulti[10 * w + 8], harmonizedMulti[10 * w + 14])
    }

    @Test
    fun customTabsColorResolverMirrorsLiveDarkAndLightHostThemeTokens() {
        val darkTokens = VolnaHostThemeProvider.buildTokens(
            isDark = true,
            configuredMode = "dark",
            backgroundMode = "aurora",
            launcherStyle = "wave",
            activeProfileId = "all",
            activeProfileName = "Все",
            accent = Color(0xFF5C9DFF),
            fontFamily = "default",
            textScale = 1.0f,
        )
        val darkTab = ExternalRouters.resolveVolnaCustomTabColors(darkTokens)
        assertEquals(2, darkTab.colorScheme)
        assertEquals(darkTokens.cardSolidSurfaceArgb, darkTab.toolbarArgb)
        assertEquals(darkTokens.borderRimArgb, darkTab.dividerArgb)

        val lightTokens = VolnaHostThemeProvider.buildTokens(
            isDark = false,
            configuredMode = "light",
            backgroundMode = "aurora",
            launcherStyle = "wave",
            activeProfileId = "all",
            activeProfileName = "Все",
            accent = Color(0xFF3B82F6),
            fontFamily = "default",
            textScale = 1.0f,
        )
        val lightTab = ExternalRouters.resolveVolnaCustomTabColors(lightTokens)
        assertEquals(1, lightTab.colorScheme)
        assertEquals(lightTokens.cardSolidSurfaceArgb, lightTab.toolbarArgb)
    }

    @Test
    fun glassIconSynthesizerV2HandlesBrokenMonochromeDropShadowsBoxedPlatesAndOpticalScale() {
        val size = 64

        // 1. Broken 100% opaque <monochrome> (Магнит / ЕМИАС.ИНФО bug) MUST be rejected!
        val brokenOpaqueMono = IntArray(size * size) { 0xFFFFFFFF.toInt() }
        assertFalse(VolnaGlassIconSynthesizer.isValidMonochromeMask(brokenOpaqueMono, size, size))

        val validMono = IntArray(size * size) { idx ->
            val x = idx % size
            val y = idx / size
            if (x in 22..42 && y in 20..44 && (x == 22 || x == 42 || y == 20)) 0xFFFFFFFF.toInt() else 0
        }
        assertTrue(VolnaGlassIconSynthesizer.isValidMonochromeMask(validMono, size, size))

        // 2. Microscopic centered glyph (Диск) scales up to 52%, oversized wordmark (drivee) settles at ~61%
        val tinyBounds = GlyphContentBounds(61, 61, 66, 66, 36)
        val tinyDst = VolnaGlassIconSynthesizer.computeNormalizedDstBox(tinyBounds, srcSize = 128, dstSize = 128)
        assertTrue("Tiny glyph should scale up to ~52%, got width=${tinyDst.width}", tinyDst.width >= 60f)

        val bleedingBounds = GlyphContentBounds(3, 40, 124, 88, 2400)
        val bleedingDst = VolnaGlassIconSynthesizer.computeNormalizedDstBox(bleedingBounds, srcSize = 128, dstSize = 128)
        assertTrue("Oversized glyph should inset away from rim, got width=${bleedingDst.width}", bleedingDst.width <= 82f)

        // 3. Both low-alpha drop-shadows AND high-alpha (alpha=200) semi-transparent black radial vignettes (`Уралсиб`)
        // behind a bright white emblem are stripped completely!
        val uralsibShadowed = IntArray(size * size) { idx ->
            val x = idx % size
            val y = idx / size
            when {
                x in 26..38 && y in 20..44 && (x <= 29 || x >= 35 || x == 32) -> 0xFFFFFFFF.toInt() // white Uralsib petals
                (x - 32) * (x - 32) + (y - 32) * (y - 32) <= 20 * 20 -> 0xC8000000.toInt() // alpha=200 black radial vignette!
                else -> 0
            }
        }
        val stripped = VolnaGlassIconSynthesizer.stripDropShadowHalo(uralsibShadowed, size, size)
        assertEquals(0, stripped[20 * size + 20] ushr 24) // alpha=200 black radial vignette wiped to 0!
        assertEquals(255, stripped[30 * size + 27] ushr 24) // white petal core stays 100% crisp!

        // 4a. Full-bleed flat brand plate (`Магнит` / `Мой АШАН`) extracts inner symbol cleanly
        val boxedBrand = IntArray(size * size) { idx ->
            val x = idx % size
            val y = idx / size
            when {
                x in 24..39 && y in 24..39 && (x <= 27 || x >= 36 || y == x) -> 0xFFFFFFFF.toInt()
                x in 6..57 && y in 6..57 -> 0xFFE11D48.toInt()
                else -> 0
            }
        }
        val extracted = VolnaGlassIconSynthesizer.extractGlyphFromUniformPlate(boxedBrand, size, size, allowColoredSubPlate = true)
        assertNotNull("Expected inner logo extraction from uniform brand plate", extracted)
        assertEquals(0, extracted!![12 * size + 12] ushr 24)
        assertTrue((extracted[30 * size + 25] ushr 24) >= 220)

        // 4b. White sub-plate with bottom promotional ribbon (`CapCut 2027`) dissolves even in Tier 2 (`allowColoredSubPlate = false`)!
        val capCutLikePlate = IntArray(size * size) { idx ->
            val x = idx % size
            val y = idx / size
            when {
                x !in 14..49 || y !in 14..49 -> 0
                y in 43..48 && x in 17..46 -> 0xFF2563EB.toInt()
                x in 25..38 && y in 22..35 -> 0xFF0F172A.toInt()
                else -> 0xFFFFFFFF.toInt()
            }
        }
        val extractedCapCut = VolnaGlassIconSynthesizer.extractGlyphFromUniformPlate(
            capCutLikePlate,
            size,
            size,
            allowColoredSubPlate = false,
        )
        assertNotNull("White wrapper sub-plate should dissolve in Tier 2", extractedCapCut)

        // 4c. Floating colored badge emblem (`VK Видео`: 56% red play squircle + white triangle) MUST NOT be eaten in Tier 2!
        val vkVideoFloatingBadge = IntArray(size * size) { idx ->
            val x = idx % size
            val y = idx / size
            when {
                x !in 14..49 || y !in 14..49 -> 0
                x in 27..37 && y in 26..37 -> 0xFFFFFFFF.toInt() // white play triangle
                else -> 0xFFE52D27.toInt() // red play squircle (< 74% of 64px canvas)
            }
        }
        assertNull(
            "Floating colored badge (VK Видео) must stay intact in Tier 2!",
            VolnaGlassIconSynthesizer.extractGlyphFromUniformPlate(vkVideoFloatingBadge, size, size, allowColoredSubPlate = false),
        )

        // 4d. 2D horizontal/diagonal brand gradient (`Rutor`: orange left -> gold right + bright yellow 'R' center) extracts 'R'!
        val rutorGradientPlate = IntArray(size * size) { idx ->
            val x = idx % size
            val y = idx / size
            if (x in 25..38 && y in 20..44 && (x <= 28 || y == 20 || y == 32)) {
                0xFFFFF028.toInt() // bright yellow 'R'
            } else {
                val u = x / 63f
                val g = (62 + (158 - 62) * u).toInt()
                (0xFF shl 24) or (222 shl 16) or (g shl 8) or 8
            }
        }
        val extractedRutor = VolnaGlassIconSynthesizer.extractGlyphFromUniformPlate(rutorGradientPlate, size, size, allowColoredSubPlate = true)
        assertNotNull("Expected 'R' extraction from smooth 2D orange-to-gold gradient plate", extractedRutor)
        assertEquals(0, extractedRutor!![10 * size + 10] ushr 24)
        assertTrue((extractedRutor[26 * size + 26] ushr 24) >= 200)

        // 5. White-dominant multi-tone glyphs (`Инструменты` white toolbox with red tools / `ВсеИнструменты` white 'Ви' + dark lights)
        // MUST flip polarity in Light Mode so the white hero renders in high-contrast Cobalt Blue (WCAG >= 4.2:1 against Light plate)!
        val lightPal = VolnaGlassIconSynthesizer.computeFrostedIconPalette(Color(0xFF4B6BFB), isDark = false)
        val lightPlate = Color(lightPal.topPlateArgb)
        val whiteDominantToolbox = IntArray(size * size) { idx ->
            val x = idx % size
            val y = idx / size
            when {
                x !in 16..47 || y !in 18..45 -> 0
                x in 28..35 && y in 28..35 -> 0xFFE13C52.toInt() // small red inner circle (14%)
                else -> 0xFFFFFFFF.toInt() // white toolbox hero body (86%)
            }
        }
        val harmToolbox = VolnaGlassIconSynthesizer.harmonizeForegroundPixels(whiteDominantToolbox, lightPal)
        val toolboxHeroColor = Color(harmToolbox[22 * size + 22])
        assertTrue(
            "White-dominant hero glyph (Инструменты / ВсеИнструменты) must have >= 4.2:1 WCAG contrast on Light frosted plate, got ${wcagContrastRatio(toolboxHeroColor, lightPlate)}",
            wcagContrastRatio(toolboxHeroColor, lightPlate) >= 4.2f,
        )

        // 6. Tier-3 Linear RGB Atmospheric Glass Wash never tears warm orange+yellow gradients into magenta + neon-green!
        val warmArt = intArrayOf(0xFFDE400A.toInt(), 0xFFE8A800.toInt())
        val washed = VolnaGlassIconSynthesizer.harmonizeFramedArtworkPixels(warmArt, Color(0xFF4B6BFB), isDark = false)
        val c0 = Color(washed[0])
        val c1 = Color(washed[1])
        assertTrue("Warm pixels must change smoothly without branch-cut jump", abs(c0.red - c1.red) < 0.25f && c1.red >= c1.green * 0.85f)
    }
}
