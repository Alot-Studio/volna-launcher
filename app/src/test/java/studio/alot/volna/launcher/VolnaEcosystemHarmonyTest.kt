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

class VolnaEcosystemHarmonyTest {

    @Test
    fun auroraWallpaperMonetSeedTracksExplicitUserAccentAndCircadianAutoModes() {
        // 1. Explicit custom pink accent (#F472B6) on Dark Aurora drives primaryArgb directly
        val customDark = VolnaAuroraLiveWallpaperService.computeMonetSeedTriplet(
            theme = ThemeConfig(mode = "dark", background = "aurora", accent = "#F472B6"),
            time = LocalTime.of(22, 30),
            systemDark = true,
        )
        assertEquals(Color(0xFFF472B6).toArgb(), customDark.primaryArgb)
        assertTrue(customDark.isDark)
        assertFalse(customDark.supportsDarkText)

        // 2. Explicit white accent (#FFFFFF) on Light Aurora resolves to readable graphite seed rather than 0-chroma white
        val whiteOnLight = VolnaAuroraLiveWallpaperService.computeMonetSeedTriplet(
            theme = ThemeConfig(mode = "light", background = "aurora", accent = "#FFFFFF"),
            time = LocalTime.of(11, 0),
            systemDark = false,
        )
        assertNotEquals(Color.White.toArgb(), whiteOnLight.primaryArgb)
        assertFalse(whiteOnLight.isDark)
        assertTrue(whiteOnLight.supportsDarkText)

        // 3. Auto wallpaper accent ("wallpaper") shifts between circadian chapters & fixed designer tones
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

        // 4. Fixed Designer pastel lavender (#F3ECF8) reports supportsDarkText = true, pure OLED (#000000) reports false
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
        // Build a synthetic 24x24 foreground with transparent perimeter and a pure-white 10x10 center glyph (like VK / Telegram)
        val whiteLogoPixels = IntArray(w * h) { idx ->
            val x = idx % w
            val y = idx / w
            if (x in 7..16 && y in 7..16) 0xFFFFFFFF.toInt() else 0x00000000
        }
        assertTrue(VolnaGlassIconSynthesizer.hasTransparentSilhouette(whiteLogoPixels, w, h))

        // Full-bleed opaque square must NOT be misclassified as an isolated silhouette
        val opaqueSquare = IntArray(w * h) { 0xFF2563EB.toInt() }
        assertFalse(VolnaGlassIconSynthesizer.hasTransparentSilhouette(opaqueSquare, w, h))

        // Harmonize flat white logo onto Light theme with pastel sky accent (#A8C7FA) -> must deepen to WCAG >= 4.2 contrast!
        val lightPalette = VolnaGlassIconSynthesizer.computeFrostedIconPalette(Color(0xFFA8C7FA), isDark = false)
        val harmonizedLight = VolnaGlassIconSynthesizer.harmonizeForegroundPixels(whiteLogoPixels, lightPalette)
        assertEquals(0, harmonizedLight[0] ushr 24) // transparent corner stays transparent
        val centerGlyphColor = Color(harmonizedLight[12 * w + 12])
        val lightPlateColor = Color(lightPalette.topPlateArgb)
        assertTrue(
            "Expected crisp WCAG contrast on Light frosted icon plate, got ${wcagContrastRatio(centerGlyphColor, lightPlateColor)}",
            wcagContrastRatio(centerGlyphColor, lightPlateColor) >= 4.0f,
        )

        // Multi-tone glyph preserves distinct dark vs light internal structure
        val multiTonePixels = IntArray(w * h) { idx ->
            val x = idx % w
            val y = idx / w
            when {
                x in 6..11 && y in 7..16 -> 0xFFE53935.toInt() // medium-bright red half
                x in 12..17 && y in 7..16 -> 0xFF111827.toInt() // near-black ink half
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

        // Valid centered monochrome vector mask passes validation
        val validMono = IntArray(size * size) { idx ->
            val x = idx % size
            val y = idx / size
            if (x in 22..42 && y in 20..44 && (x == 22 || x == 42 || y == 20)) 0xFFFFFFFF.toInt() else 0
        }
        assertTrue(VolnaGlassIconSynthesizer.isValidMonochromeMask(validMono, size, size))

        // 2. Microscopic centered glyph (Диск 6x6 dot in 128x128) scales up to 52% (~66.5px),
        // and oversized edge-bleeding wordmark (drivee 122x48 in 128x128) scales down into ~61% safe zone!
        val tinyBounds = GlyphContentBounds(61, 61, 66, 66, 36)
        val tinyDst = VolnaGlassIconSynthesizer.computeNormalizedDstBox(tinyBounds, srcSize = 128, dstSize = 128)
        assertTrue("Tiny glyph should scale up to ~52%, got width=${tinyDst.width}", tinyDst.width >= 60f)

        val bleedingBounds = GlyphContentBounds(3, 40, 124, 88, 2400)
        val bleedingDst = VolnaGlassIconSynthesizer.computeNormalizedDstBox(bleedingBounds, srcSize = 128, dstSize = 128)
        assertTrue("Oversized glyph should inset away from rim, got width=${bleedingDst.width}", bleedingDst.width <= 82f)

        // 3. Soft semi-transparent drop-shadow halo (Уралсиб alpha=85 cloud around alpha=255 emblem) is stripped!
        val shadowed = IntArray(size * size) { idx ->
            val x = idx % size
            val y = idx / size
            when {
                x in 24..40 && y in 24..40 -> 0xFF1E3A8A.toInt() // solid core
                x in 14..50 && y in 14..50 -> 0x55000000 // soft shadow halo (alpha = 85)
                else -> 0
            }
        }
        val stripped = VolnaGlassIconSynthesizer.stripDropShadowHalo(shadowed, size, size)
        assertEquals(0, stripped[16 * size + 16] ushr 24) // shadow halo pixel wiped to 0 alpha
        assertEquals(255, stripped[32 * size + 32] ushr 24) // core emblem stays 100% crisp

        // 4a. Flat / boxed brand plate (e.g. Магнит / Мой АШАН red square with white inner logo, or Clot Wallet / МегаФон)
        // extracts ONLY the inner symbol as a transparent silhouette without any surrounding square box!
        val boxedBrand = IntArray(size * size) { idx ->
            val x = idx % size
            val y = idx / size
            when {
                x in 24..39 && y in 24..39 && (x <= 27 || x >= 36 || y == x) -> 0xFFFFFFFF.toInt()
                x in 8..55 && y in 8..55 -> 0xFFE11D48.toInt()
                else -> 0
            }
        }
        val extracted = VolnaGlassIconSynthesizer.extractGlyphFromUniformPlate(boxedBrand, size, size)
        assertNotNull("Expected inner logo extraction from uniform brand plate", extracted)
        assertEquals(0, extracted!![14 * size + 14] ushr 24)
        assertTrue((extracted[30 * size + 26] ushr 24) >= 220)

        // 4b. White sub-plate with bottom promotional ribbon (`CapCut 2027` white plate + blue bottom ribbon + black center glyph)
        val capCutLikePlate = IntArray(size * size) { idx ->
            val x = idx % size
            val y = idx / size
            when {
                x !in 8..55 || y !in 8..55 -> 0
                y in 47..54 && x in 12..51 -> 0xFF2563EB.toInt() // bottom blue `2027` promo ribbon
                x in 22..41 && y in 20..36 -> 0xFF0F172A.toInt() // black scissor emblem
                else -> 0xFFFFFFFF.toInt() // white sub-plate (top, left, right agree!)
            }
        }
        val extractedCapCut = VolnaGlassIconSynthesizer.extractGlyphFromUniformPlate(capCutLikePlate, size, size)
        assertNotNull("Expected consensus flat plate extraction even with bottom promo ribbon", extractedCapCut)
        assertEquals(0, extractedCapCut!![14 * size + 14] ushr 24) // white sub-plate dissolved
        assertTrue((extractedCapCut[28 * size + 30] ushr 24) >= 220) // center scissor emblem preserved

        // 4c. Multi-zone split geometric artwork (`Драйв`: left black, middle blue, right white) is NOT mangled as a flat plate!
        val splitArt = IntArray(size * size) { idx ->
            val x = idx % size
            when {
                x < 22 -> 0xFF090D16.toInt()
                x < 42 -> 0xFF2563EB.toInt()
                else -> 0xFFF8FAFC.toInt()
            }
        }
        assertNull(VolnaGlassIconSynthesizer.extractGlyphFromUniformPlate(splitArt, size, size))

        // 5. Dense circular dial badge (Часы dark dial + bright hands) gets strong tonal separation
        val clockBadge = IntArray(size * size) { idx ->
            val x = idx % size
            val y = idx / size
            val dx = x - 32
            val dy = y - 32
            when {
                dx * dx + dy * dy > 22 * 22 -> 0
                (x == 32 && y in 16..32) || (y == 32 && x in 32..44) -> 0xFFFFFFFF.toInt() // clock hands
                else -> 0xFF1E293B.toInt() // dark dial
            }
        }
        val lightPal = VolnaGlassIconSynthesizer.computeFrostedIconPalette(Color(0xFF4B6BFB), isDark = false)
        val harmClock = VolnaGlassIconSynthesizer.harmonizeForegroundPixels(clockBadge, lightPal)
        val dialColor = Color(harmClock[24 * size + 24])
        val handColor = Color(harmClock[22 * size + 32])
        assertTrue(
            "Clock hands must remain clearly distinct from dial, got contrast=${wcagContrastRatio(handColor, dialColor)}",
            wcagContrastRatio(handColor, dialColor) >= 3.2f,
        )
    }
}
