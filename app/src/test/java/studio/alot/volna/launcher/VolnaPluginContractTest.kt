package studio.alot.volna.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import studio.alot.volna.launcher.plugins.PluginHealthSnapshot
import studio.alot.volna.launcher.plugins.VolnaAmbientSignal
import studio.alot.volna.launcher.plugins.VolnaCardBlock
import studio.alot.volna.launcher.plugins.VolnaContractSandboxDemo
import androidx.compose.ui.graphics.Color
import studio.alot.volna.launcher.plugins.VolnaHostContext
import studio.alot.volna.launcher.plugins.VolnaHostThemeProvider
import studio.alot.volna.launcher.plugins.VolnaPluginCard
import studio.alot.volna.launcher.plugins.VolnaPluginGrant
import studio.alot.volna.launcher.plugins.VolnaPluginProtocol
import studio.alot.volna.launcher.plugins.VolnaPluginValidator
import studio.alot.volna.launcher.plugins.VolnaPluginXmlParser
import studio.alot.volna.launcher.plugins.VolnaVectorLayer

class VolnaPluginContractTest {

    @Test
    fun xmlParserExtractsAllFiveExtensionSurfacesAndClipboardContributors() {
        val xml = """
            <volna-plugin
                id="org.example.tasks.volna"
                version="1"
                title="Focus Tasks"
                summary="Transparent cards, voice intents &amp; chrono cues"
                cards="true"
                commands="true"
                clipboard="true"
                ambient="true"
                focusBus="true"
                acceptsNaturalLanguage="true"
                commandPrefixes="!,+"
                minQueryLength="3">
                <clipboard-action
                    id="clip_to_inbox"
                    label="Save to Inbox"
                    types="text, url"
                    iconPath="M12 2L14 10L22 12L14 14L12 22L10 14L2 12L10 10Z" />
            </volna-plugin>
        """.trimIndent()

        val spec = VolnaPluginXmlParser.parseXmlString(xml)
        assertEquals("org.example.tasks.volna", spec.pluginId)
        assertEquals(1, spec.contractVersion)
        assertEquals("Focus Tasks", spec.title)
        assertEquals(VolnaPluginProtocol.ALL_SURFACES, spec.declaredSurfaces())
        assertEquals(listOf("!", "+"), spec.commandPrefixes)
        assertEquals(3, spec.minQueryLength)

        assertFalse(spec.shouldForwardQuery("hi"))
        assertTrue(spec.shouldForwardQuery("завтра в 10 созвон"))

        assertEquals(1, spec.clipboardActions.size)
        val clip = spec.clipboardActions.first()
        assertEquals("clip_to_inbox", clip.actionId)
        assertTrue(clip.matchesSemanticType("text"))
        assertTrue(clip.matchesSemanticType("url"))
        assertFalse(clip.matchesSemanticType("phone"))
        assertNotNull(clip.iconPath)
    }

    @Test
    fun validatorEnforcesTransparentCanvasDualThemeContrastAnd32KbPayloadCap() {
        // 1. 32 KB payload guard rejects abusive blobs before JSON parsing
        assertTrue(VolnaPluginValidator.isPayloadWithinBudget("""{"cards":[]}"""))
        val abusiveBlob = "a".repeat(VolnaPluginProtocol.MAX_PAYLOAD_CHARS + 1)
        assertFalse(VolnaPluginValidator.isPayloadWithinBudget(abusiveBlob))

        // 2. Dual-theme color resolution picks on_dark vs on_light cleanly
        assertEquals(
            "#7DD3FC",
            VolnaPluginValidator.resolveDualThemeHex(
                isDark = true,
                onDarkHex = "#7dd3fc",
                onLightHex = "#1d4ed8",
                fallbackHex = "#FFFFFF",
            ),
        )
        assertEquals(
            "#1D4ED8",
            VolnaPluginValidator.resolveDualThemeHex(
                isDark = false,
                onDarkHex = "#7dd3fc",
                onLightHex = "#1d4ed8",
                fallbackHex = "#000000",
            ),
        )
        assertEquals(
            "#5EEAD4",
            VolnaPluginValidator.resolveDualThemeHex(
                isDark = true,
                onDarkHex = "not-a-color",
                onLightHex = null,
                fallbackHex = "#5EEAD4",
            ),
        )

        // 3. Opaque full-canvas background rect is stripped while genuine curve layer survives
        val dirtyCard = VolnaPluginCard(
            id = "chart_1",
            title = "Transparent Metric",
            style = "OPAQUE_ILLEGAL_STYLE",
            blocks = listOf(
                VolnaCardBlock(
                    type = "canvas_layers",
                    viewBoxWidth = 320f,
                    viewBoxHeight = 72f,
                    layers = listOf(
                        VolnaVectorLayer(
                            pathData = "M0,0 H320 V72 H0 Z",
                            colorOnDarkHex = "#000000",
                            colorOnLightHex = "#FFFFFF",
                        ),
                        VolnaVectorLayer(
                            pathData = "M0,56 C80,18 160,64 320,12",
                            colorOnDarkHex = "#7DD3FC",
                            colorOnLightHex = "#1D4ED8",
                            strokeWidthDp = 2f,
                        ),
                    ),
                ),
            ),
        )
        val clean = VolnaPluginValidator.sanitizeCard(dirtyCard)
        assertEquals("glass", clean.style)
        assertEquals(1, clean.blocks.first().layers.size)
        assertTrue(clean.blocks.first().layers.first().pathData.contains("C80,18"))
    }

    @Test
    fun circuitBreakerQuarantinesSlowPluginsAndScalesSearchDebounceOnWeakHardware() {
        var health = PluginHealthSnapshot()
        assertFalse(health.isQuarantined(1_000L))
        assertEquals(65L, health.recommendedSearchDebounceMs())

        // 2 failures do not quarantine yet, 3rd consecutive failure triggers 15s quarantine
        health = health.recordFailure(nowMs = 1_000L, isTimeout = true)
        health = health.recordFailure(nowMs = 1_200L, isTimeout = true)
        assertFalse(health.isQuarantined(1_300L))

        health = health.recordFailure(nowMs = 1_500L, isTimeout = true)
        assertTrue(health.isQuarantined(10_000L))
        assertFalse(health.isQuarantined(16_600L))
        // Sluggish EWMA automatically widens search debounce so typing stays 120Hz smooth
        assertTrue(health.recommendedSearchDebounceMs() >= 115L)

        // 4th consecutive failure escalates quarantine to 60s
        health = health.recordFailure(nowMs = 17_000L, isTimeout = true)
        assertTrue(health.isQuarantined(70_000L))

        // Healthy fast response clears quarantine immediately
        health = health.recordSuccess(latencyMs = 8L)
        assertFalse(health.isQuarantined(70_001L))
        assertEquals(0, health.consecutiveFailures)
    }

    @Test
    fun chronoHintAndFocusBusSandboxAdaptDeterministically() {
        val now = 1_700_000_000_000L
        val sig = VolnaAmbientSignal(
            shortHint = "Разбор",
            nextMilestoneEpochMs = now + 12 * 60_000L,
            urgency = 0.6f,
        )
        assertEquals("через 12 мин · Разбор", VolnaPluginValidator.formatChronoHint(sig, now, isRussian = true))
        assertEquals("in 12m · Разбор", VolnaPluginValidator.formatChronoHint(sig, now, isRussian = false))

        val workCard = VolnaContractSandboxDemo.buildDemoCard(
            hostContext = VolnaHostContext(activeProfileId = "work", activeProfileName = "Работа", dayPeriod = "afternoon"),
            checkedIds = setOf("demo_1"),
            frameless = true,
        )
        assertEquals("frameless", workCard.style)
        assertEquals("1/2", workCard.badge)

        val eveningCard = VolnaContractSandboxDemo.buildDemoCard(
            hostContext = VolnaHostContext(activeProfileId = "evening", activeProfileName = "Вечер", dayPeriod = "evening"),
            checkedIds = emptySet(),
            frameless = false,
        )
        assertEquals("Итоги вечера", eveningCard.title)

        val voicePreview = VolnaContractSandboxDemo.parseDemoCommand(
            rawQuery = "завтра в 19:00 проверить релиз",
            inputSource = "voice",
            isRussian = true,
        )
        assertNotNull(voicePreview)
        assertTrue(voicePreview!!.matched)
        assertTrue(voicePreview.chips.any { it.label.contains("19:00") })
        assertTrue(voicePreview.chips.any { it.label.contains("GigaAM") })

        val grant = VolnaPluginGrant(enabled = true, enabledSurfaces = setOf(VolnaPluginProtocol.SURFACE_CARDS))
        assertTrue(grant.allows(VolnaPluginProtocol.SURFACE_CARDS))
        assertFalse(grant.allows(VolnaPluginProtocol.SURFACE_COMMANDS))

        // Standalone countdown badge never truncates event title
        assertEquals("через 12 мин", VolnaPluginValidator.formatChronoCountdown(sig, now, isRussian = true))
        assertEquals("in 12m", VolnaPluginValidator.formatChronoCountdown(sig, now, isRussian = false))

        // Protocol DeckWidgetSlot & onboardingStep round-trip in backup
        val protoSlot = studio.alot.volna.launcher.core.DeckWidgetSlot(
            slotId = "volna_zapomin_1",
            pluginGrantKey = "ai.zapomin.app/ai.zapomin.app.volna",
            pluginCardId = "focus_today",
            pluginStyleOverride = "frameless",
            pluginAccentMode = "launcher",
            pluginMaxBlocks = 3,
            pluginProfileFilter = "work",
        )
        assertTrue(protoSlot.isProtocolWidget)
        val state = studio.alot.volna.launcher.core.WaveLauncherState(
            topWidgetDeck = listOf(protoSlot),
            onboardingStep = 4,
            onboardingCompleted = false,
        )
        val encoded = studio.alot.volna.launcher.core.LauncherBackupManager.encodePayload(state)
        val decoded = studio.alot.volna.launcher.core.LauncherBackupManager.decodePayload(encoded).getOrThrow().waveState
        assertEquals(4, decoded.onboardingStep)
        assertEquals(1, decoded.topWidgetDeck.size)
        assertTrue(decoded.topWidgetDeck[0].isProtocolWidget)
        assertEquals("frameless", decoded.topWidgetDeck[0].pluginStyleOverride)
        assertEquals("launcher", decoded.topWidgetDeck[0].pluginAccentMode)
        assertEquals(3, decoded.topWidgetDeck[0].pluginMaxBlocks)
        assertEquals("work", decoded.topWidgetDeck[0].pluginProfileFilter)
    }

    @Test
    fun hostThemeContractBuildsDistinctLightAndDarkPaletteTokensWithReadableContrast() {
        val darkTokens = VolnaHostThemeProvider.buildTokens(
            isDark = true,
            configuredMode = "auto",
            backgroundMode = "aurora",
            launcherStyle = "glass",
            activeProfileId = "work",
            activeProfileName = "Работа",
            accent = Color(0xFF5C9DFF),
            fontFamily = "sans",
            textScale = 1.0f,
        )
        assertEquals(1, darkTokens.contractVersion)
        assertTrue(darkTokens.isDarkTheme)
        assertEquals("dark", darkTokens.themeMode)
        assertEquals("#5C9DFF", darkTokens.accentHex)
        assertEquals("#0E121B", darkTokens.cardSolidSurfaceHex)
        assertEquals("#F8FAFC", darkTokens.primaryTextHex)
        assertEquals("#FFFFFF", darkTokens.onAccentTextHex)
        assertEquals(22, darkTokens.cardCornerRadiusDp)

        val lightTokens = VolnaHostThemeProvider.buildTokens(
            isDark = false,
            configuredMode = "light",
            backgroundMode = "wallpaper",
            launcherStyle = "wave",
            activeProfileId = "evening",
            activeProfileName = "Отдых",
            accent = Color(0xFFFDE047), // High-luminance yellow accent -> dark onAccent text
            fontFamily = "default",
            textScale = 1.1f,
        )
        assertFalse(lightTokens.isDarkTheme)
        assertEquals("light", lightTokens.themeMode)
        assertEquals("#FDE047", lightTokens.accentHex)
        assertEquals("#F4F7FB", lightTokens.cardSolidSurfaceHex)
        assertEquals("#0F172A", lightTokens.primaryTextHex)
        assertEquals("#0B101B", lightTokens.onAccentTextHex)
    }
}
