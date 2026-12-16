package studio.alot.volna.launcher

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import studio.alot.volna.launcher.core.ExternalRouters
import studio.alot.volna.launcher.core.ThemeConfig
import studio.alot.volna.launcher.plugins.VolnaHostThemeProvider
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
}
