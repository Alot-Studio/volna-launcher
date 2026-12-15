package studio.alot.volna.launcher

import androidx.compose.ui.text.font.FontFamily
import studio.alot.volna.launcher.core.AppStoreKind
import studio.alot.volna.launcher.core.MapProviderKind
import studio.alot.volna.launcher.core.ClipboardAnalyzer
import studio.alot.volna.launcher.core.NotificationOverloadAnalyzer
import studio.alot.volna.launcher.core.BankShortcutCandidate
import studio.alot.volna.launcher.core.BankTransferKind
import studio.alot.volna.launcher.core.BankTransferShortcuts
import studio.alot.volna.launcher.core.InlineNotificationAction
import studio.alot.volna.launcher.core.InlineNotificationItem
import studio.alot.volna.launcher.home.glass.GlassDesktopGridPacker
import studio.alot.volna.launcher.home.glass.GlassGridSpec
import studio.alot.volna.launcher.core.ClipboardInsight
import studio.alot.volna.launcher.core.ExternalRouters
import studio.alot.volna.launcher.core.GigaDownloadPlan
import studio.alot.volna.launcher.core.GigaTranscribeManager
import studio.alot.volna.launcher.core.HapticIntensity
import studio.alot.volna.launcher.core.HapticsEngine
import studio.alot.volna.launcher.core.LauncherNotificationHub
import studio.alot.volna.launcher.core.RawIpDnsAndHttp
import studio.alot.volna.launcher.core.RuEnSearchMatcher
import studio.alot.volna.launcher.core.SpecularSensorController
import studio.alot.volna.launcher.core.WaveStateRepository
import studio.alot.volna.launcher.home.wave.resolveEnglishIndexLetter
import studio.alot.volna.launcher.home.wave.resolveNearestLetterIndex
import studio.alot.volna.launcher.home.wave.transliterateToLatinForIndex
import android.content.pm.ApplicationInfo
import androidx.compose.ui.graphics.luminance
import studio.alot.volna.launcher.core.ThemeConfig
import studio.alot.volna.launcher.theme.AmbientHorizonTelemetry
import studio.alot.volna.launcher.theme.DayPeriod
import studio.alot.volna.launcher.theme.GeminiLivingHorizon
import studio.alot.volna.launcher.theme.resolveFontFamily
import studio.alot.volna.launcher.home.wave.computeSearchInitialWindowSize
import studio.alot.volna.launcher.home.wave.resolveEffectiveDoubleTapAction
import studio.alot.volna.launcher.theme.usesDarkText
import studio.alot.volna.launcher.widgets.WidgetCatalogClassifier
import studio.alot.volna.launcher.widgets.WidgetCatalogItem
import studio.alot.volna.launcher.widgets.WidgetFilterTab
import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorOutputStream
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import studio.alot.volna.launcher.core.AiPromptSupportLevel
import studio.alot.volna.launcher.core.SmartAppCategorizer
import studio.alot.volna.launcher.home.glass.GlassDesktopWidgetItem
import studio.alot.volna.launcher.home.glass.GlassFolderItem
import studio.alot.volna.launcher.home.glass.GlassWorkspaceState
import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.nio.file.Files
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.math.sin

class HardwareAndRoutersTest {

    @Test
    fun hapticIntensityScalesMonotonicallyAndZerosWhenOff() {
        assertEquals(0f, HapticsEngine.amplitudeScale(HapticIntensity.OFF), 0.0001f)
        assertTrue(HapticsEngine.amplitudeScale(HapticIntensity.SOFT) < HapticsEngine.amplitudeScale(HapticIntensity.CRISP))
        assertTrue(HapticsEngine.amplitudeScale(HapticIntensity.CRISP) < HapticsEngine.amplitudeScale(HapticIntensity.STRONG))
        assertEquals(1.0f, HapticsEngine.amplitudeScale(HapticIntensity.STRONG), 0.0001f)
    }

    @Test
    fun resolveFontFamilyMapsAllLauncherFontOptionsCleanly() {
        assertEquals(FontFamily.Default, resolveFontFamily("default"))
        assertEquals(FontFamily.SansSerif, resolveFontFamily("sans"))
        assertEquals(FontFamily.Serif, resolveFontFamily("serif"))
        assertEquals(FontFamily.Monospace, resolveFontFamily("mono"))
    }

    @Test
    fun nightChargingOledDimmerTriggersStrictlyBetween23And07WhileCharging() {
        assertFalse(SpecularSensorController.isNightChargingDimmerActive(true, true, LocalTime.of(22, 59)))
        assertTrue(SpecularSensorController.isNightChargingDimmerActive(true, true, LocalTime.of(23, 0)))
        assertTrue(SpecularSensorController.isNightChargingDimmerActive(true, true, LocalTime.of(2, 15)))
        assertTrue(SpecularSensorController.isNightChargingDimmerActive(true, true, LocalTime.of(6, 59)))
        assertFalse(SpecularSensorController.isNightChargingDimmerActive(true, true, LocalTime.of(7, 0)))

        assertFalse(SpecularSensorController.isNightChargingDimmerActive(true, false, LocalTime.of(1, 30)))
        assertFalse(SpecularSensorController.isNightChargingDimmerActive(false, true, LocalTime.of(1, 30)))
    }

    @Test
    fun eveningSnoozeDurationTargets2000TodayOrTomorrow() {
        val afternoon = LocalDateTime.parse("2026-12-13T15:00:00")
        assertEquals(5 * 3600_000L, LauncherNotificationHub.durationUntilEveningMs(afternoon))

        val lateEvening = LocalDateTime.parse("2026-12-13T21:00:00")
        assertEquals(23 * 3600_000L, LauncherNotificationHub.durationUntilEveningMs(lateEvening))
    }

    @Test
    fun clipboardAnalyzerStaysForFiveMinutesAndReappearsOnSecondCopyOfSameNumber() {
        assertEquals(5 * 60_000L, ClipboardAnalyzer.AUTO_HIDE_MS)

        val firstCopy = ClipboardAnalyzer.classifyText("8 (999) 123-45-67", clipInstanceToken = "ts_1000_g1")
        assertTrue(firstCopy is ClipboardInsight.Phone)
        assertEquals("+79991234567", (firstCopy as ClipboardInsight.Phone).phone.e164)

        val dismissed = setOf(firstCopy.clipKey)
        assertFalse(ClipboardAnalyzer.shouldShowClipKey(firstCopy.clipKey, dismissed))

        val secondCopy = ClipboardAnalyzer.classifyText("8 (999) 123-45-67", clipInstanceToken = "ts_2000_g2")!!
        assertNotEquals(firstCopy.clipKey, secondCopy.clipKey)
        assertTrue(ClipboardAnalyzer.shouldShowClipKey(secondCopy.clipKey, dismissed))

        val urlClip = ClipboardAnalyzer.classifyText("https://habr.com/ru/articles/123456/")
        assertTrue(urlClip is ClipboardInsight.Url)
        assertEquals("habr.com", (urlClip as ClipboardInsight.Url).domain)

        val textClip = ClipboardAnalyzer.classifyText("Объясни разницу между RuntimeShader в Android 13 и RenderEffect")
        assertTrue(textClip is ClipboardInsight.TextSnippet)

        assertNull(ClipboardAnalyzer.classifyText("коротко"))
    }

    @Test
    fun alphabetRailResolvesExactTouchedLetterWithoutContinuingFromPrevious() {
        val centers = floatArrayOf(25f, 75f, 125f, 175f, 225f)
        assertEquals(0, resolveNearestLetterIndex(10f, centers, 5, 250f))
        assertEquals(4, resolveNearestLetterIndex(240f, centers, 5, 250f))
        assertEquals(1, resolveNearestLetterIndex(72f, centers, 5, 250f))
        assertEquals(3, resolveNearestLetterIndex(178f, centers, 5, 250f))
    }

    @Test
    fun unifiedEnglishAlphabetTransliteratesRussianAppNamesCleanly() {
        assertEquals("A", resolveEnglishIndexLetter("Авито"))
        assertEquals("B", resolveEnglishIndexLetter("Браузер"))
        assertEquals("V", resolveEnglishIndexLetter("ВКонтакте"))
        assertEquals("G", resolveEnglishIndexLetter("Госуслуги"))
        assertEquals("D", resolveEnglishIndexLetter("Документы"))
        assertEquals("E", resolveEnglishIndexLetter("Еда"))
        assertEquals("E", resolveEnglishIndexLetter("Ёлки"))
        assertEquals("E", resolveEnglishIndexLetter("Экран"))
        assertEquals("Z", resolveEnglishIndexLetter("Журнал"))
        assertEquals("Z", resolveEnglishIndexLetter("Заметки"))
        assertEquals("I", resolveEnglishIndexLetter("Инвестиции"))
        assertEquals("Y", resolveEnglishIndexLetter("Йота"))
        assertEquals("K", resolveEnglishIndexLetter("Камера"))
        assertEquals("L", resolveEnglishIndexLetter("Литрес"))
        assertEquals("M", resolveEnglishIndexLetter("МАКС"))
        assertEquals("N", resolveEnglishIndexLetter("Настройки"))
        assertEquals("O", resolveEnglishIndexLetter("Озон"))
        assertEquals("P", resolveEnglishIndexLetter("Почта"))
        assertEquals("R", resolveEnglishIndexLetter("РуСтор"))
        assertEquals("S", resolveEnglishIndexLetter("Сообщения"))
        assertEquals("S", resolveEnglishIndexLetter("Шазам"))
        assertEquals("S", resolveEnglishIndexLetter("Щит"))
        assertEquals("S", resolveEnglishIndexLetter("«СберБанк»"))
        assertEquals("T", resolveEnglishIndexLetter("Телефон"))
        assertEquals("U", resolveEnglishIndexLetter("Услуги"))
        assertEquals("F", resolveEnglishIndexLetter("Файлы"))
        assertEquals("H", resolveEnglishIndexLetter("Халва"))
        assertEquals("C", resolveEnglishIndexLetter("Циан"))
        assertEquals("C", resolveEnglishIndexLetter("Часы"))
        assertEquals("Y", resolveEnglishIndexLetter("ЮMoney"))
        assertEquals("Y", resolveEnglishIndexLetter("Яндекс Музыка"))
        assertEquals("#", resolveEnglishIndexLetter("2ГИС"))

        assertTrue(transliterateToLatinForIndex("Йота").startsWith("yo"))
        assertTrue(transliterateToLatinForIndex("Яндекс").startsWith("ya"))
        assertTrue(transliterateToLatinForIndex("Часы").startsWith("ch"))
    }

    @Test
    fun searchHistoryDeduplicatesCapsAtEightAndIgnoresStickyCommands() {
        var history = emptyList<String>()
        history = WaveStateRepository.pushSearchHistory(history, "t")
        assertTrue(history.isEmpty())

        history = WaveStateRepository.pushSearchHistory(history, ". купить молоко")
        assertTrue(history.isEmpty())

        history = WaveStateRepository.pushSearchHistory(history, "Telegram")
        history = WaveStateRepository.pushSearchHistory(history, "фаерфокс")
        history = WaveStateRepository.pushSearchHistory(history, "telegram")
        assertEquals(listOf("telegram", "фаерфокс"), history)

        for (i in 1..10) {
            history = WaveStateRepository.pushSearchHistory(history, "запрос $i")
        }
        assertEquals(8, history.size)
        assertEquals("запрос 10", history.first())
    }

    @Test
    fun preIndexedSearchMatchesDirectLayoutSwapAndPhoneticIdentically() {
        data class FakeApp(val pkg: String, val name: String, val alias: String? = null)
        val catalog = listOf(
            FakeApp("org.mozilla.firefox", "Firefox"),
            FakeApp("org.telegram.messenger", "Telegram", "Рабочая телега"),
            FakeApp("com.deepseek.chat", "DeepSeek"),
            FakeApp("ru.oneme.app", "MAX"),
        )
        val preIndexed = RuEnSearchMatcher.preIndex(
            items = catalog,
            originalLabel = { it.name },
            customLabel = { it.alias },
            packageName = { it.pkg },
        )

        assertEquals("org.mozilla.firefox", RuEnSearchMatcher.rankPreIndexed(preIndexed, "фаерфокс").first().item.pkg)
        assertEquals("org.telegram.messenger", RuEnSearchMatcher.rankPreIndexed(preIndexed, "ntktuhfv").first().item.pkg)
        assertEquals("org.telegram.messenger", RuEnSearchMatcher.rankPreIndexed(preIndexed, "телега").first().item.pkg)
        assertEquals("com.deepseek.chat", RuEnSearchMatcher.rankPreIndexed(preIndexed, "дипсик").first().item.pkg)
        assertEquals("ru.oneme.app", RuEnSearchMatcher.rankPreIndexed(preIndexed, "макс").first().item.pkg)
    }

    @Test
    fun appStoreResolverIncludesOnlyStoresWithVerifiedSearchIntentsAndHidesUnsupported() {
        // Play + RuStore + F-Droid 2.x (where neither RuStore nor F-Droid 2.x supports search intents):
        // ONLY Google Play is shown!
        val playPlusUnsupportedFDroid2 = ExternalRouters.resolveSearchableAppStores { pkg ->
            pkg == "com.android.vending"
        }
        assertEquals(listOf(AppStoreKind.GOOGLE_PLAY), playPlusUnsupportedFDroid2.map { it.kind })

        // Only RuStore / F-Droid 2.x installed (no native search intent) -> empty list (no broken buttons!)
        val noSearchCapableStores = ExternalRouters.resolveSearchableAppStores { false }
        assertTrue(noSearchCapableStores.isEmpty())

        // Google Play + Droid-ify / Neo Store (which DO register market://search) -> BOTH shown!
        val playAndDroidify = ExternalRouters.resolveSearchableAppStores { pkg ->
            pkg in setOf("com.android.vending", "com.looker.droidify")
        }
        assertEquals(listOf(AppStoreKind.GOOGLE_PLAY, AppStoreKind.FDROID), playAndDroidify.map { it.kind })
        assertEquals("com.looker.droidify", playAndDroidify.last().packageName)

        assertTrue(ExternalRouters.buildGooglePlayMarketUri("госуслуги").startsWith("market://search?q="))
        assertTrue(ExternalRouters.buildFDroidMarketUri("termux").startsWith("market://search?q=termux"))
        assertTrue(ExternalRouters.buildFDroidSchemeSearchUri("termux").startsWith("fdroid.search:termux"))
    }

    @Test
    fun gigaTranscribeManagerMigratesLegacyHfUrlExtractsTarBz2AndSplits40sAudio() {
        assertEquals(
            GigaTranscribeManager.PRESET_GITHUB_V3_RU_URL,
            GigaTranscribeManager.migrateUrlIfLegacyHf("https://huggingface.co/Alexxerm/gigaam-v3-e2e-rnnt-sherpa-onnx"),
        )
        assertEquals(
            "https://my-mirror.ru/giga.tar.bz2",
            GigaTranscribeManager.migrateUrlIfLegacyHf("https://my-mirror.ru/giga.tar.bz2"),
        )

        val tarBz2Plan = GigaTranscribeManager.resolveDownloadPlan(GigaTranscribeManager.DEFAULT_GIGA_MODEL_URL)
        assertTrue(tarBz2Plan is GigaDownloadPlan.Archive)

        val zipPlan = GigaTranscribeManager.resolveDownloadPlan("https://cdn.example.com/models/gigaam-v3-int8.zip?token=123")
        assertTrue(zipPlan is GigaDownloadPlan.Archive)

        val hfPlan = GigaTranscribeManager.resolveDownloadPlan("https://huggingface.co/Alexxerm/gigaam-v3-e2e-rnnt-sherpa-onnx/tree/main")
        assertTrue(hfPlan is GigaDownloadPlan.MultiFile)

        val tarBz2Bytes = ByteArrayOutputStream().also { baos ->
            BZip2CompressorOutputStream(baos).use { bzos ->
                TarArchiveOutputStream(bzos).use { tarOut ->
                    fun putEntry(name: String, content: ByteArray) {
                        val entry = TarArchiveEntry(name).apply { size = content.size.toLong() }
                        tarOut.putArchiveEntry(entry)
                        tarOut.write(content)
                        tarOut.closeArchiveEntry()
                    }
                    putEntry("sherpa-onnx-gigaam-v3/README.md", "ignore me".toByteArray())
                    putEntry("sherpa-onnx-gigaam-v3/encoder.int8.onnx", byteArrayOf(1, 2, 3, 4, 5))
                    putEntry("sherpa-onnx-gigaam-v3/tokens.txt", "<blk> 0\nа 1\n".toByteArray())
                }
            }
        }.toByteArray()

        val tmpDir = Files.createTempDirectory("giga_tarbz2_test").toFile()
        try {
            val extracted = GigaTranscribeManager.extractArchiveAutoDetect(
                BufferedInputStream(ByteArrayInputStream(tarBz2Bytes)),
                tmpDir,
            )
            assertEquals(setOf("encoder.int8.onnx", "tokens.txt"), extracted)
            assertFalse(java.io.File(tmpDir, "README.md").exists())
            assertArrayEquals(byteArrayOf(1, 2, 3, 4, 5), java.io.File(tmpDir, "encoder.int8.onnx").readBytes())
        } finally {
            tmpDir.deleteRecursively()
        }

        assertEquals("0:00", GigaTranscribeManager.formatElapsedMmSs(0L))
        assertEquals("0:14", GigaTranscribeManager.formatElapsedMmSs(14_400L))
        assertEquals("0:40", GigaTranscribeManager.formatElapsedMmSs(40_000L))

        val sr = 16_000
        val total = 40 * sr
        val pauseStart = 19 * sr
        val pauseEnd = (19.4 * sr).toInt()
        val audio40s = FloatArray(total) { idx ->
            if (idx in pauseStart until pauseEnd) 0f else 0.22f * sin(idx * 0.15f)
        }
        val chunks = GigaTranscribeManager.splitSamplesForGigaAm(audio40s, sampleRate = sr)
        assertEquals(2, chunks.size)
        assertTrue(chunks[0].size in (18 * sr)..(20 * sr))
        assertEquals(total, chunks[0].size + chunks[1].size)
    }

    @Test
    fun rawIpDnsPacketBuilderAndCnameCompressionParserWorkCleanly() {
        val txId = 0x4A2B
        val query = RawIpDnsAndHttp.buildDnsQueryPacket("github.com", txId)
        assertTrue(query.size > 16)

        val resp = ByteArrayOutputStream().also { baos ->
            val dos = DataOutputStream(baos)
            dos.writeShort(txId)
            dos.writeShort(0x8180)
            dos.writeShort(1)
            dos.writeShort(2)
            dos.writeShort(0)
            dos.writeShort(0)
            dos.writeByte(6); dos.write("github".toByteArray())
            dos.writeByte(3); dos.write("com".toByteArray())
            dos.writeByte(0)
            dos.writeShort(1); dos.writeShort(1)
            dos.writeShort(0xC00C)
            dos.writeShort(5); dos.writeShort(1)
            dos.writeInt(60)
            dos.writeShort(2); dos.writeShort(0xC00C)
            dos.writeShort(0xC00C)
            dos.writeShort(1); dos.writeShort(1)
            dos.writeInt(60)
            dos.writeShort(4)
            dos.write(byteArrayOf(140.toByte(), 82, 121, 4))
        }.toByteArray()

        val parsedIp = RawIpDnsAndHttp.parseDnsARecordResponse(resp, resp.size, txId)
        assertNotNull(parsedIp)
        assertArrayEquals(byteArrayOf(140.toByte(), 82, 121, 4), parsedIp)
    }

    @Test
    fun anonymousSearchUrlsEncodeCyrillicQueriesCleanly() {
        val google = ExternalRouters.buildGoogleSearchUrl("погода москва")
        assertTrue(google.startsWith("https://www.google.com/search?q="))
        assertTrue(google.endsWith("&hl=ru"))

        val yandex = ExternalRouters.buildYandexSearchUrl("курс валют")
        assertTrue(yandex.startsWith("https://ya.ru/search/?text="))
    }

    @Test
    fun clipboardRecognizesCoordinatesAndAddressesAndBuildsYandex2GisGoogleMapUris() {
        // 1. Standard decimal coordinates
        val moscowClip = ClipboardAnalyzer.classifyText("55.755826, 37.617300", "tok_1")
        assertTrue(moscowClip is ClipboardInsight.Location)
        val moscowLoc = (moscowClip as ClipboardInsight.Location).location
        assertTrue(moscowLoc.isCoordinates)
        assertEquals(55.755826, moscowLoc.latitude!!, 0.0001)
        assertEquals(37.617300, moscowLoc.longitude!!, 0.0001)

        // Yandex Maps pt uses longitude,latitude!
        val ymCoordUri = ExternalRouters.buildYandexMapsNativeUri(moscowLoc)
        assertEquals("yandexmaps://maps.yandex.ru/?pt=37.617300,55.755826&z=16&l=map", ymCoordUri)
        assertTrue(ExternalRouters.build2GisNativeUri(moscowLoc).startsWith("dgis://2gis.ru/search/"))
        assertEquals("geo:55.755826,37.617300?q=55.755826,37.617300", ExternalRouters.buildGoogleMapsGeoUri(moscowLoc))

        // 2. Comma-decimal + semicolon, DMS (EN & RU), and geo: scheme
        val commaCoords = ClipboardAnalyzer.extractLocationFromText("59,934280; 30,335099")
        assertNotNull(commaCoords)
        assertTrue(commaCoords!!.isCoordinates)
        assertEquals(59.93428, commaCoords.latitude!!, 0.0001)

        val dmsRu = ClipboardAnalyzer.extractLocationFromText("55°45′21″ с.ш., 37°37′02″ в.д.")
        assertNotNull(dmsRu)
        assertTrue(dmsRu!!.isCoordinates)
        assertEquals(55.7558, dmsRu.latitude!!, 0.002)
        assertEquals(37.6172, dmsRu.longitude!!, 0.002)

        val geoScheme = ClipboardAnalyzer.extractLocationFromText("geo:55.7522,37.6156?z=15")
        assertNotNull(geoScheme)
        assertTrue(geoScheme!!.isCoordinates)

        // 3. Russian & English street addresses
        val ruAddr1 = ClipboardAnalyzer.classifyText("г. Москва, ул. Тверская, д. 7", "tok_2")
        assertTrue(ruAddr1 is ClipboardInsight.Location)
        val addrLoc = (ruAddr1 as ClipboardInsight.Location).location
        assertFalse(addrLoc.isCoordinates)
        assertTrue(ExternalRouters.buildYandexMapsNativeUri(addrLoc).startsWith("yandexmaps://maps.yandex.ru/?text="))
        assertTrue(ExternalRouters.build2GisNativeUri(addrLoc).startsWith("dgis://2gis.ru/search/"))
        assertTrue(ExternalRouters.buildGoogleMapsGeoUri(addrLoc).startsWith("geo:0,0?q="))

        assertNotNull(ClipboardAnalyzer.extractLocationFromText("Санкт-Петербург, Невский проспект 28"))
        assertNotNull(ClipboardAnalyzer.extractLocationFromText("ул. Ленина, 15А, кв. 42"))
        assertNotNull(ClipboardAnalyzer.extractLocationFromText("221B Baker St, London"))

        // 4. Reject false positives (prices, out-of-range numbers, regular prose)
        assertNull(ClipboardAnalyzer.extractLocationFromText("19.99, 25.00"))
        assertNull(ClipboardAnalyzer.extractLocationFromText("95.1234, 200.5678"))
        assertTrue(
            ClipboardAnalyzer.classifyText(
                "Объясни разницу между RuntimeShader в Android 13 и RenderEffect",
            ) is ClipboardInsight.TextSnippet,
        )
    }

    @Test
    fun dynamicMapResolverShowsOnlyInstalledPopularAndOsmMapsWithDistinctColorsAndWebFallback() {
        // 1. User has Yandex Maps, 2GIS, Organic Maps, OsmAnd+ (plus free OsmAnd), MAPS.ME Pro, and a custom geo: hiking app
        val installed = setOf(
            "ru.yandex.yandexmaps",
            "ru.dublgis.dgismobile",
            "app.organicmaps",
            "com.mapswithme.maps.pro",
            "net.osmand.plus",
            "net.osmand", // should deduplicate to 1 OsmAnd button!
        )
        val targets = ExternalRouters.resolveInstalledMapTargets(
            isPackageInstalled = { it in installed },
            extraGeoPackages = listOf(
                "com.alpinequest.offline" to "AlpineQuest",
                "org.mozilla.firefox" to "Firefox", // browser must be ignored!
            ),
        )

        assertEquals(
            listOf(
                MapProviderKind.YANDEX_MAPS,
                MapProviderKind.TWO_GIS,
                MapProviderKind.ORGANIC_MAPS,
                MapProviderKind.MAPS_ME,
                MapProviderKind.OSMAND,
                MapProviderKind.GENERIC_GEO,
            ),
            targets.map { it.kind },
        )
        assertEquals("net.osmand.plus", targets.first { it.kind == MapProviderKind.OSMAND }.packageName)
        assertEquals("AlpineQuest", targets.last().label)
        // Every button has a distinct signature brand color!
        assertEquals(targets.size, targets.map { it.brandColorArgb }.distinct().size)

        // 2. Bare device with zero map apps -> falls back to Yandex, 2GIS, OpenStreetMap, Google web maps
        val fallback = ExternalRouters.resolveInstalledMapTargets(isPackageInstalled = { false })
        assertEquals(
            listOf(
                MapProviderKind.YANDEX_MAPS,
                MapProviderKind.TWO_GIS,
                MapProviderKind.OPENSTREETMAP_WEB,
                MapProviderKind.GOOGLE_MAPS,
            ),
            fallback.map { it.kind },
        )
    }

    @Test
    fun widgetCatalogClassifierGroupsByAppClassifiesCategoriesAndSearchesRuEnLayoutSwap() {
        val sample = listOf(
            WidgetCatalogItem(
                id = "tg_chat",
                payload = "tg_chat",
                packageName = "org.telegram.messenger",
                appLabel = "Telegram",
                widgetLabel = "Избранные чаты",
                description = "Быстрый доступ к диалогам",
                sizeLabel = "4 × 2",
                naturalWidthDp = 280,
                naturalHeightDp = 120,
                cellsW = 4,
                cellsH = 2,
                isResizable = true,
                hasRichPreview = true,
                appCategory = ApplicationInfo.CATEGORY_SOCIAL,
                isFavoriteOrRecentApp = true,
            ),
            WidgetCatalogItem(
                id = "tg_shortcut",
                payload = "tg_shortcut",
                packageName = "org.telegram.messenger",
                appLabel = "Telegram",
                widgetLabel = "Ярлык контакта",
                description = "",
                sizeLabel = "1 × 1",
                naturalWidthDp = 80,
                naturalHeightDp = 80,
                cellsW = 1,
                cellsH = 1,
                isResizable = false,
                hasRichPreview = false,
                appCategory = ApplicationInfo.CATEGORY_SOCIAL,
                isFavoriteOrRecentApp = true,
            ),
            WidgetCatalogItem(
                id = "ya_weather",
                payload = "ya_weather",
                packageName = "ru.yandex.weatherplugin",
                appLabel = "Яндекс Погода",
                widgetLabel = "Прогноз на неделю",
                description = "Температура и осадки по часам",
                sizeLabel = "4 × 3",
                naturalWidthDp = 300,
                naturalHeightDp = 220,
                cellsW = 4,
                cellsH = 3,
                isResizable = true,
                hasRichPreview = true,
                appCategory = ApplicationInfo.CATEGORY_UNDEFINED,
                isFavoriteOrRecentApp = false,
            ),
            WidgetCatalogItem(
                id = "keep_note",
                payload = "keep_note",
                packageName = "com.notes.app",
                appLabel = "Заметки",
                widgetLabel = "Список покупок",
                description = "Закрепленная заметка",
                sizeLabel = "3 × 2",
                naturalWidthDp = 220,
                naturalHeightDp = 130,
                cellsW = 3,
                cellsH = 2,
                isResizable = true,
                hasRichPreview = true,
                appCategory = ApplicationInfo.CATEGORY_PRODUCTIVITY,
                isFavoriteOrRecentApp = false,
            ),
        )

        // 1. Grouped by app cleanly (4 widgets -> 3 app groups)
        val allGroups = WidgetCatalogClassifier.filterAndGroup(sample, WidgetFilterTab.ALL, "")
        assertEquals(3, allGroups.size)
        assertEquals(2, allGroups.first { it.packageName == "org.telegram.messenger" }.widgets.size)

        // 2. Category filtering: Clock & Weather, Media & Chat, Compact, Favorites, Tools
        val weatherGroups = WidgetCatalogClassifier.filterAndGroup(sample, WidgetFilterTab.CLOCK_WEATHER, "")
        assertEquals(listOf("ru.yandex.weatherplugin"), weatherGroups.map { it.packageName })

        val mediaGroups = WidgetCatalogClassifier.filterAndGroup(sample, WidgetFilterTab.MEDIA_SOCIAL, "")
        assertEquals(listOf("org.telegram.messenger"), mediaGroups.map { it.packageName })

        val favGroups = WidgetCatalogClassifier.filterAndGroup(sample, WidgetFilterTab.FAVORITES, "")
        assertEquals(listOf("org.telegram.messenger"), favGroups.map { it.packageName })

        val compactGroups = WidgetCatalogClassifier.filterAndGroup(sample, WidgetFilterTab.COMPACT, "")
        assertFalse(compactGroups.any { it.packageName == "ru.yandex.weatherplugin" }) // 4x3 excluded from Compact!
        assertEquals(2, compactGroups.size)

        // 3. Smart RU <-> EN phonetic + wrong-keyboard-layout search across app name, widget title, and description
        val phoneticTg = WidgetCatalogClassifier.filterAndGroup(sample, WidgetFilterTab.ALL, "телеграм")
        assertEquals("org.telegram.messenger", phoneticTg.first().packageName)
        assertEquals(2, phoneticTg.first().widgets.size)

        val layoutSwapWeather = WidgetCatalogClassifier.filterAndGroup(sample, WidgetFilterTab.ALL, "gjujlf") // "погода"
        assertEquals("ru.yandex.weatherplugin", layoutSwapWeather.first().packageName)

        val byWidgetDesc = WidgetCatalogClassifier.filterAndGroup(sample, WidgetFilterTab.ALL, "осадки")
        assertEquals("ru.yandex.weatherplugin", byWidgetDesc.first().packageName)
    }

    @Test
    fun geminiLivingHorizonAdaptsToTimeOfDayDarkLightThemeAndSubliminalTelemetry() {
        assertEquals(DayPeriod.MORNING, GeminiLivingHorizon.dayPeriodForHour(8))
        assertEquals(DayPeriod.AFTERNOON, GeminiLivingHorizon.dayPeriodForHour(14))
        assertEquals(DayPeriod.EVENING, GeminiLivingHorizon.dayPeriodForHour(19))
        assertEquals(DayPeriod.NIGHT, GeminiLivingHorizon.dayPeriodForHour(1))

        // Dark vs Light circadian base canvas guarantees strong contrast separation
        val morningDark = GeminiLivingHorizon.samplePalette(LocalTime.of(8, 30), isDark = true)
        val morningLight = GeminiLivingHorizon.samplePalette(LocalTime.of(8, 30), isDark = false)
        assertTrue(morningDark.base.luminance() < 0.08f)
        assertTrue(morningLight.base.luminance() > 0.85f)

        // Evening palette differs distinctly from High-Noon palette
        val noonDark = GeminiLivingHorizon.samplePalette(LocalTime.of(14, 0), isDark = true)
        val eveningDark = GeminiLivingHorizon.samplePalette(LocalTime.of(19, 30), isDark = true)
        assertNotEquals(noonDark.primary, eveningDark.primary)

        // usesDarkText switches automatically with system Dark/Light mode when background == "aurora"
        val auroraTheme = ThemeConfig(mode = "auto", background = "aurora")
        assertFalse(usesDarkText(auroraTheme, dark = true))
        assertTrue(usesDarkText(auroraTheme, dark = false))

        // Subliminal battery tide & low-battery bottom ember
        assertTrue(GeminiLivingHorizon.computeSilkTideBuoyancy(95) > GeminiLivingHorizon.computeSilkTideBuoyancy(25))
        assertEquals(0f, GeminiLivingHorizon.computeLowBatteryEmberStrength(45, isCharging = false), 0.001f)
        assertEquals(0f, GeminiLivingHorizon.computeLowBatteryEmberStrength(10, isCharging = true), 0.001f)
        assertTrue(GeminiLivingHorizon.computeLowBatteryEmberStrength(10, isCharging = false) > 0.5f)

        // Stratosphere / DND calm vs active audio harmonic motion
        val normalSpeed = GeminiLivingHorizon.computeMotionSpeedFactor(AmbientHorizonTelemetry())
        val airplaneSpeed = GeminiLivingHorizon.computeMotionSpeedFactor(AmbientHorizonTelemetry(isOfflineRadio = true))
        val musicSpeed = GeminiLivingHorizon.computeMotionSpeedFactor(AmbientHorizonTelemetry(isAudioPlaying = true))
        assertTrue(airplaneSpeed < normalSpeed * 0.5f)
        assertTrue(musicSpeed > normalSpeed)
    }

    @Test
    fun doubleTapResolverAndColdSearchWindowingBehaveDeterministically() {
        // Wave doubleTap takes precedence when set, falls back to LauncherConfig.gestures.doubleTap otherwise
        assertEquals("lock", resolveEffectiveDoubleTapAction(waveDoubleTap = "lock", configDoubleTap = "none"))
        assertEquals("quick_settings", resolveEffectiveDoubleTapAction(waveDoubleTap = "none", configDoubleTap = "quick_settings"))
        assertEquals("notifications", resolveEffectiveDoubleTapAction(waveDoubleTap = "notifications", configDoubleTap = "lock"))
        assertEquals("none", resolveEffectiveDoubleTapAction(waveDoubleTap = "none", configDoubleTap = "none"))
        assertEquals("search", resolveEffectiveDoubleTapAction(waveDoubleTap = "", configDoubleTap = "search"))

        // Phase-1 cold search windowing caps initial frame to 14 visible items, then unlocks full catalog or active query
        assertEquals(0, computeSearchInitialWindowSize(totalRanked = 0, fullCatalogUnlocked = false, hasQuery = false))
        assertEquals(14, computeSearchInitialWindowSize(totalRanked = 180, fullCatalogUnlocked = false, hasQuery = false))
        assertEquals(9, computeSearchInitialWindowSize(totalRanked = 9, fullCatalogUnlocked = false, hasQuery = false))
        assertEquals(180, computeSearchInitialWindowSize(totalRanked = 180, fullCatalogUnlocked = true, hasQuery = false))
        assertEquals(180, computeSearchInitialWindowSize(totalRanked = 180, fullCatalogUnlocked = false, hasQuery = true))
    }

    @Test
    fun urlExtractorAndAppStoreSearchVisibilityBehaveAccurately() {
        val studio = ClipboardAnalyzer.extractUrlFromText("alot.studio/volna")!!
        assertEquals("https://alot.studio/volna", studio.url)
        assertEquals("alot.studio", studio.domain)
        assertEquals("/volna", studio.pathPreview)

        val gh = ClipboardAnalyzer.extractUrlFromText("https://www.github.com/Alot-Studio/volna-launcher")!!
        assertEquals("github.com", gh.domain)
        assertEquals("/Alot-Studio/volna-launcher", gh.pathPreview)

        val cyr = ClipboardAnalyzer.extractUrlFromText("госуслуги.рф")!!
        assertEquals("https://госуслуги.рф", cyr.url)
        assertEquals("госуслуги.рф", cyr.domain)

        assertNull(ClipboardAnalyzer.extractUrlFromText("hello@alot.studio"))
        assertNull(ClipboardAnalyzer.extractUrlFromText("12.50"))
        assertNull(ClipboardAnalyzer.extractUrlFromText("просто обычный запрос из нескольких слов"))

        // App Store search button visibility rules
        assertTrue(RuEnSearchMatcher.shouldOfferAppStoreSearch("telegram"))
        assertTrue(RuEnSearchMatcher.shouldOfferAppStoreSearch("яндекс музыка"))
        assertTrue(RuEnSearchMatcher.shouldOfferAppStoreSearch("vlc media player"))
        assertTrue(RuEnSearchMatcher.shouldOfferAppStoreSearch("2гис"))

        assertFalse(RuEnSearchMatcher.shouldOfferAppStoreSearch("купить молоко хлеб и сыр вечером"))
        assertFalse(RuEnSearchMatcher.shouldOfferAppStoreSearch("https://alot.studio"))
        assertFalse(RuEnSearchMatcher.shouldOfferAppStoreSearch("alot.studio"))
        assertFalse(RuEnSearchMatcher.shouldOfferAppStoreSearch("+7 999 123-45-67"))
        assertFalse(RuEnSearchMatcher.shouldOfferAppStoreSearch("= 148 * 3"))
        assertFalse(RuEnSearchMatcher.shouldOfferAppStoreSearch("что такое шейдер"))
        assertFalse(RuEnSearchMatcher.shouldOfferAppStoreSearch("погода завтра?"))
    }

    @Test
    fun browserGateRejectsWhatsAppAndAcceptsRealBrowsers() {
        assertFalse(SmartAppCategorizer.isBrowserApp("com.whatsapp"))
        assertFalse(SmartAppCategorizer.isBrowserApp("com.whatsapp.w4b"))
        assertFalse(SmartAppCategorizer.isBrowserApp("org.telegram.messenger"))
        assertTrue(SmartAppCategorizer.isBrowserApp("org.mozilla.firefox"))
        assertTrue(SmartAppCategorizer.isBrowserApp("com.android.chrome"))
        assertTrue(SmartAppCategorizer.isBrowserApp("com.yandex.browser"))
    }

    @Test
    fun multiAiDiscoveryAndManualCustomizationWork() {
        val installed = mapOf(
            "com.google.android.apps.bard" to AiPromptSupportLevel.DIRECT_QUERY,
            "com.openai.chatgpt" to AiPromptSupportLevel.DIRECT_QUERY,
            "com.yandex.alice" to AiPromptSupportLevel.DIRECT_QUERY,
            "ru.sber.gigachat" to AiPromptSupportLevel.CLIPBOARD_LAUNCH,
        )
        val autoTargets = ExternalRouters.resolveSearchAiTargets(
            selectedPackages = emptyList(),
            customized = false,
            supportProbe = { installed[it] },
            appLabelResolver = { it },
        )
        assertEquals(listOf("gemini", "chatgpt", "alice", "sber"), autoTargets.map { it.id })

        val customTargets = ExternalRouters.resolveSearchAiTargets(
            selectedPackages = listOf("com.yandex.alice", "md.obsidian"),
            customized = true,
            supportProbe = { pkg -> if (pkg == "md.obsidian") AiPromptSupportLevel.DIRECT_QUERY else installed[pkg] },
            appLabelResolver = { if (it == "md.obsidian") "Obsidian" else it },
        )
        assertEquals(listOf("Алиса", "Obsidian"), customTargets.map { it.label })
    }

    @Test
    fun phoneMessengersDefaultToPersonalWhatsAppAndAllowManualWhatsAppBusiness() {
        val installedPkgs = setOf("com.whatsapp", "com.whatsapp.w4b", "org.telegram.messenger")
        val autoList = ExternalRouters.resolvePhoneMessengerTargets(
            selectedPackages = emptyList(),
            customized = false,
            isPackageInstalled = { it in installedPkgs },
            appLabelResolver = { it },
        )
        assertEquals(listOf("telegram", "whatsapp"), autoList.map { it.id })

        val manualWithW4b = ExternalRouters.resolvePhoneMessengerTargets(
            selectedPackages = listOf("com.whatsapp.w4b", "org.telegram.messenger"),
            customized = true,
            isPackageInstalled = { it in installedPkgs },
            appLabelResolver = { it },
        )
        assertEquals(listOf("whatsapp_business", "telegram"), manualWithW4b.map { it.id })
    }

    @Test
    fun anonSearchEnginesAndGlassWorkspacesSupportFreeEditing() {
        val engines = ExternalRouters.resolveActiveAnonSearchEngines(listOf("duckduckgo", "yandex", "brave"))
        assertEquals(listOf("duckduckgo", "yandex", "brave"), engines.map { it.id })

        var ws = GlassWorkspaceState(initialized = true).ensureAtLeastOneDesktopPage()
        ws = ws.addShortcutsToPagerPage(1, listOf("com.whatsapp/Main", "org.telegram.messenger/Main"))
        assertEquals(2, ws.desktopPages[0].cells.size)

        ws = ws.upsertFolderOnPagerPage(1, GlassFolderItem("f1", "Работа", listOf("md.obsidian/Main")))
        assertEquals(3, ws.desktopPages[0].cells.size)

        val (wsWithWidget, _) = ws.addWidgetToDesktopPage(1, GlassDesktopWidgetItem("w1", "glass_ws_1", spanRows = 2))
        assertEquals(1, wsWithWidget.desktopPages[0].widgets.size)

        val toggled = wsWithWidget.toggleWidgetHeightOnDesktopPage(1, "w1")
        assertEquals(1, toggled.desktopPages[0].widgets.first().spanRows)

        val (wsAfterRemoveWidget, clearedSlot) = toggled.removeWidgetFromDesktopPage(1, "w1")
        assertEquals("glass_ws_1", clearedSlot)
        assertTrue(wsAfterRemoveWidget.desktopPages[0].widgets.isEmpty())
    }

    @Test
    fun bankCardLuhnDetectionAndBankTransferShortcutMatching() {
        // Valid Mir card (2202 2063 1234 5678 -> check Luhn digit!)
        // Compute valid Luhn 16th digit for 220220631234567X:
        val base15 = "220220631234567"
        val validMir = (0..9).map { base15 + it }.first { ClipboardAnalyzer.passesLuhnChecksum(it) }
        val formattedMir = validMir.chunked(4).joinToString(" ")

        val parsedMir = ClipboardAnalyzer.extractBankCardFromText("Карта: $formattedMir")
        assertNotNull(parsedMir)
        assertEquals("Мир", parsedMir!!.networkName)
        assertEquals(validMir, parsedMir.digits)

        // Flip last digit -> fails Luhn -> rejected!
        val badDigit = ((validMir.last() - '0') + 1) % 10
        val invalidMir = validMir.dropLast(1) + badDigit
        assertEquals(null, ClipboardAnalyzer.extractBankCardFromText(invalidMir))

        // Phone number is classified as Phone, never BankCard
        val phoneInsight = ClipboardAnalyzer.classifyText("+7 (999) 123-45-67")
        assertTrue(phoneInsight is studio.alot.volna.launcher.core.ClipboardInsight.Phone)
        val cardInsight = ClipboardAnalyzer.classifyText(formattedMir)
        assertTrue(cardInsight is studio.alot.volna.launcher.core.ClipboardInsight.BankCard)

        // Bank quick shortcuts matching: QR / Mobile top-up rejected; Phone picks SBP/Phone; Card picks Card!
        val tbankShortcuts = listOf(
            BankShortcutCandidate("scan_qr", "Оплатить QR", "Сканировать QR-код", rank = 0),
            BankShortcutCandidate("mobile_topup", "Мобильная связь", "Пополнить баланс", rank = 1),
            BankShortcutCandidate("transfer_phone", "По номеру", "Перевод по номеру телефона", rank = 2),
            BankShortcutCandidate("transfer_card", "На карту", "Перевод по номеру карты", rank = 3),
        )
        val phonePick = BankTransferShortcuts.selectBestShortcutForBank(BankTransferKind.BY_PHONE, tbankShortcuts)
        assertNotNull(phonePick)
        assertEquals("transfer_phone", phonePick!!.first.id)
        assertEquals(100, phonePick.second)

        val cardPick = BankTransferShortcuts.selectBestShortcutForBank(BankTransferKind.BY_CARD, tbankShortcuts)
        assertNotNull(cardPick)
        assertEquals("transfer_card", cardPick!!.first.id)
        assertEquals(100, cardPick.second)

        // Bank with only unified "Перевести" shortcut matches both phone and card, while QR-only bank matches neither
        val unifiedOnly = listOf(
            BankShortcutCandidate("qr_pay", "Оплата по QR", "", rank = 0),
            BankShortcutCandidate("p2p_transfer", "Перевести", "Быстрый перевод", rank = 1),
        )
        assertEquals("p2p_transfer", BankTransferShortcuts.selectBestShortcutForBank(BankTransferKind.BY_PHONE, unifiedOnly)?.first?.id)
        assertEquals("p2p_transfer", BankTransferShortcuts.selectBestShortcutForBank(BankTransferKind.BY_CARD, unifiedOnly)?.first?.id)

        val qrAndChatOnly = listOf(
            BankShortcutCandidate("qr_pay", "Оплата по QR", "", rank = 0),
            BankShortcutCandidate("support_chat", "Чат с банком", "", rank = 1),
        )
        assertEquals(null, BankTransferShortcuts.selectBestShortcutForBank(BankTransferKind.BY_PHONE, qrAndChatOnly))
        assertEquals(null, BankTransferShortcuts.selectBestShortcutForBank(BankTransferKind.BY_CARD, qrAndChatOnly))
    }

    @Test
    fun glass2dGridPackerAndNotificationSemanticStability() {
        val specs = listOf(
            GlassGridSpec("wid:w1", colSpan = 4, rowSpan = 2),
            GlassGridSpec("fld:f1", colSpan = 1, rowSpan = 1),
            GlassGridSpec("fld:f2", colSpan = 1, rowSpan = 1),
            GlassGridSpec("fld:f3", colSpan = 1, rowSpan = 1),
            GlassGridSpec("fld:f4", colSpan = 1, rowSpan = 1),
        )
        val initialPacked = GlassDesktopGridPacker.pack(specs, columns = 4)
        assertEquals(3, initialPacked.totalRows)
        assertEquals(0, initialPacked.placements.first { it.stableId == "wid:w1" }.row)
        assertEquals(2, initialPacked.placements.first { it.stableId == "fld:f1" }.row)

        // Dragging the 4x2 widget down past Row 0 shifts all 4 folders cleanly into Row 0 above the widget!
        val insertIdx = GlassDesktopGridPacker.findBestInsertionIndex(
            specs = specs,
            draggedId = "wid:w1",
            dragCenterXPx = 200f,
            dragCenterYPx = 220f, // center near Row 1..2 (cellHeight = 100f -> center 200f)
            cellWidthPx = 100f,
            cellHeightPx = 100f,
            columns = 4,
        )
        val reorderedIds = GlassDesktopGridPacker.reorderIds(specs, "wid:w1", insertIdx)
        assertEquals(listOf("fld:f1", "fld:f2", "fld:f3", "fld:f4", "wid:w1"), reorderedIds)

        // Screen 1 folder creation + cross-page widget dragging
        var ws = GlassWorkspaceState(initialized = true).ensureAtLeastOneDesktopPage()
        ws = ws.upsertFolderOnPagerPage(0, GlassFolderItem("hub_f1", "Главное", listOf("org.telegram.messenger/Main")))
        assertEquals(1, ws.effectiveHubCells().size)
        val (wsWithW, _) = ws.addWidgetToDesktopPage(1, GlassDesktopWidgetItem("w1", "slot1", spanRows = 2))
        val (wsMovedW, destPage) = wsWithW.moveCellAcrossDesktopPages(1, "wid:w1", direction = 1)
        assertEquals(2, destPage)
        assertEquals(0, wsMovedW.desktopPages[0].widgets.size)
        assertEquals(1, wsMovedW.desktopPages[1].widgets.size)

        // InlineNotificationItem semantic equality ignores sub-minute timestamp jitter
        val baseTime = 1_700_000_040_000L // +40s into minute bucket
        val itemA = InlineNotificationItem(
            key = "0|org.telegram.messenger|1",
            packageName = "org.telegram.messenger",
            title = "Bot",
            text = "Step 1",
            postTimeMs = baseTime,
            contentIntent = null,
            actions = listOf(InlineNotificationAction("Ответить", null)),
        )
        val itemASameMinute = itemA.copy(postTimeMs = baseTime + 500L)
        assertEquals(itemA, itemASameMinute)
    }

    @Test
    fun emailParsingAndInstalledClientResolutionWorkAcrossClipboardAndSearch() {
        val plain = ClipboardAnalyzer.extractEmailFromText("mail@mail.ru")
        assertNotNull(plain)
        assertEquals("mail@mail.ru", plain!!.address)
        assertEquals("mail.ru", plain.domain)

        val headerFmt = ClipboardAnalyzer.extractEmailFromText("Алексей Волков <Alex.Volkov+dev@Alot.Studio>")
        assertNotNull(headerFmt)
        assertEquals("Alex.Volkov+dev@alot.studio", headerFmt!!.address)
        assertEquals("Алексей Волков", headerFmt.headerName)

        val mailtoUri = ClipboardAnalyzer.extractEmailFromText("mailto:team@zapomin.ai?subject=Hello&body=Test")
        assertNotNull(mailtoUri)
        assertEquals("team@zapomin.ai", mailtoUri!!.address)
        assertEquals("Hello", mailtoUri.subject)
        assertEquals("Test", mailtoUri.body)

        val cyrillic = ClipboardAnalyzer.extractEmailFromText("поддержка@команда.рф")
        assertNotNull(cyrillic)
        assertEquals("поддержка@команда.рф", cyrillic!!.address)

        // Bare domain without `@` must stay a URL, while `mail@mail.ru` must classify as Email!
        assertNull(ClipboardAnalyzer.extractEmailFromText("alot.studio"))
        val classifiedEmail = ClipboardAnalyzer.classifyText("mail@mail.ru", "tok1")
        assertTrue(classifiedEmail is ClipboardInsight.Email)
        assertEquals("mail@mail.ru", (classifiedEmail as ClipboardInsight.Email).email.address)

        // Installed email clients resolution prioritizes installed mail apps and filters out browsers
        val installedSet = setOf("com.google.android.gm", "ru.yandex.mail", "ru.mail.mailapp")
        val clients = ExternalRouters.resolveInstalledEmailTargets(
            isPackageInstalled = { it in installedSet },
            mailtoPackages = listOf("com.google.android.gm", "ru.yandex.mail", "com.android.chrome", "org.custom.mailer"),
            appLabelResolver = { pkg ->
                when (pkg) {
                    "org.custom.mailer" -> "Custom Mail"
                    else -> ""
                }
            },
            fallbackActionLabel = "Написать письмо",
        )
        assertEquals(
            listOf("com.google.android.gm", "ru.yandex.mail", "ru.mail.mailapp", "org.custom.mailer"),
            clients.mapNotNull { it.packageName },
        )
    }

    @Test
    fun socialHandleParsingLiveTranscriptPolishAndNotificationPrioritiesWork() {
        // 1. @username handle parsing & messenger/social deep-link resolution
        val h1 = ClipboardAnalyzer.extractSocialHandleFromText("@durov")
        assertNotNull(h1)
        assertEquals("@durov", h1!!.handleWithAt)
        assertEquals("durov", h1.username)

        val h2 = ClipboardAnalyzer.extractSocialHandleFromText("«@alot_studio».")
        assertNotNull(h2)
        assertEquals("alot_studio", h2!!.username)

        assertNull(ClipboardAnalyzer.extractSocialHandleFromText("mail@mail.ru"))
        assertNull(ClipboardAnalyzer.extractSocialHandleFromText("@a"))
        assertNull(ClipboardAnalyzer.extractSocialHandleFromText("@bad/path"))

        val classifiedHandle = ClipboardAnalyzer.classifyText("@durov", "tok_h")
        assertTrue(classifiedHandle is ClipboardInsight.SocialHandle)

        val installedSocial = setOf("org.telegram.messenger", "com.vkontakte.android", "com.twitter.android", "com.facebook.katana")
        val resolvedSocial = ExternalRouters.resolveSocialHandleTargets(
            handle = h1,
            isPackageInstalled = { it in installedSocial },
            appLabelResolver = { "" },
        )
        assertEquals(listOf("telegram", "vk", "x_twitter", "facebook"), resolvedSocial.map { it.id })
        assertEquals("tg://resolve?domain=durov", resolvedSocial[0].nativeDeepLink)
        assertEquals("https://vk.com/durov", resolvedSocial[1].profileUrl)
        assertEquals("https://x.com/durov", resolvedSocial[2].profileUrl)
        assertEquals("https://www.facebook.com/durov", resolvedSocial[3].profileUrl)

        // Bare device fallback returns core web targets
        val bareFallback = ExternalRouters.resolveSocialHandleTargets(
            handle = h1,
            isPackageInstalled = { false },
            appLabelResolver = { "" },
        )
        assertEquals(4, bareFallback.size)

        // 2. Live GigaAM transcript polisher + trailing punctuation search matching
        assertEquals("Телеграм", GigaTranscribeManager.polishVoiceTranscript("  телеграм. "))
        assertEquals("Привет, Алексей. Как дела?", GigaTranscribeManager.polishVoiceTranscript("привет ,Алексей . как дела ?"))
        assertEquals("Привет, мир. Как дела?", GigaTranscribeManager.polishVoiceTranscript("привет ,мир . как дела ?"))
        assertEquals("@durov", GigaTranscribeManager.polishVoiceTranscript("@durov."))
        assertEquals("mail@mail.ru", GigaTranscribeManager.polishVoiceTranscript("mail@mail.ru."))

        val idx = RuEnSearchMatcher.preIndex(listOf("Telegram", "Настройки"), { it })
        val matchWithPeriod = RuEnSearchMatcher.rankPreIndexed(idx, "Телеграм.")
        assertTrue(matchWithPeriod.isNotEmpty())
        assertEquals("Telegram", matchWithPeriod.first().item)

        // 3. Notification channel inspector & ★ Priority / Hide tiers
        val alotChKey = NotificationOverloadAnalyzer.buildChannelKey("studio.alot.pro", "general")
        val meshChKey = NotificationOverloadAnalyzer.buildChannelKey("ru.mes.dnevnik", "other")
        val activeMap = mapOf(
            "studio.alot.pro" to (1..4).map { i ->
                InlineNotificationItem(
                    key = "alot_$i",
                    packageName = "studio.alot.pro",
                    title = "Alot Pro",
                    text = "Сообщение #$i",
                    postTimeMs = 1_000L * i,
                    contentIntent = null,
                    channelId = "general",
                    channelName = "Общие уведомления",
                )
            },
            "ru.mes.dnevnik" to (1..5).map { i ->
                InlineNotificationItem(
                    key = "mesh_$i",
                    packageName = "ru.mes.dnevnik",
                    title = "МЭШ",
                    text = "Уведомление #$i",
                    postTimeMs = 500L * i,
                    contentIntent = null,
                    channelId = "other",
                    channelName = "Другое",
                )
            },
        )
        val report = NotificationOverloadAnalyzer.analyze(
            activeByPkg = activeMap,
            calmDigestEnabled = true,
            priorityChannels = setOf(alotChKey),
        )
        val alotOffender = report.offenders.first { it.packageName == "studio.alot.pro" }
        assertEquals(4, alotOffender.items.size)
        assertTrue(alotOffender.isUserPriority)
        assertTrue(alotOffender.dismissableKeys.isEmpty())
        assertTrue(report.dismissableNoiseKeys.none { it.startsWith("alot_") })
        assertTrue(report.priorityItems.any { it.packageName == "studio.alot.pro" })
        assertTrue(
            NotificationOverloadAnalyzer.isChannelMuted(
                packageName = "ru.mes.dnevnik",
                channelId = "other",
                mutedPackages = emptySet(),
                mutedChannels = setOf(meshChKey),
            ),
        )

        // 4. Deep-Link URI extraction & native handler filtering (excluding generic browsers & resolvers)
        val tgDeep = ClipboardAnalyzer.extractUrlFromText("tg://resolve?domain=alot_studio")
        assertNotNull(tgDeep)
        assertTrue(tgDeep!!.isCustomScheme)
        assertEquals("tg://resolve", tgDeep.domain)
        assertEquals("?domain=alot_studio", tgDeep.pathPreview)
        assertEquals("tg://resolve?domain=alot_studio", ExternalRouters.normalizeHttpUrl(tgDeep.url))

        // mailto: and geo: must NOT be claimed as generic URLs (they have dedicated Email & Location hubs)
        assertNull(ClipboardAnalyzer.extractUrlFromText("mailto:mail@mail.ru"))
        assertNull(ClipboardAnalyzer.extractUrlFromText("geo:55.7558,37.6173"))

        val nativeHandlers = ExternalRouters.resolveDeepLinkHandlerPackages(
            candidatePackages = listOf(
                "com.android.chrome",
                "org.telegram.messenger",
                "com.yandex.browser",
                "com.google.android.intentresolver",
                "tw.nekomimi.nekogram",
                "studio.alot.volna.launcher",
            ),
            genericBrowserPackages = setOf("com.android.chrome", "com.yandex.browser", "org.custom.browser"),
            selfPackage = "studio.alot.volna.launcher",
        )
        assertEquals(listOf("org.telegram.messenger", "tw.nekomimi.nekogram"), nativeHandlers)

        // 5. Cursor-aware voice dictation splicing (beginning, middle, end) & live word diff (ADDED vs REPLACED)
        val atStart = GigaTranscribeManager.spliceVoiceAtCursor(
            before = "",
            spoken = "Привет,",
            after = "отправь отчёт вечером",
        )
        assertEquals("Привет, отправь отчёт вечером", atStart.fullText)
        assertEquals("Привет,".length, atStart.cursorOffset)

        val inMiddle = GigaTranscribeManager.spliceVoiceAtCursor(
            before = "Купить",
            spoken = "Свежее",
            after = " молоко и хлеб",
        )
        assertEquals("Купить свежее молоко и хлеб", inMiddle.fullText)
        assertEquals("Купить свежее".length, inMiddle.cursorOffset)

        val midWithBrand = GigaTranscribeManager.spliceVoiceAtCursor(
            before = "Открой ",
            spoken = "Telegram",
            after = " сейчас",
        )
        assertEquals("Открой Telegram сейчас", midWithBrand.fullText)
        assertEquals("Открой Telegram".length, midWithBrand.cursorOffset)

        val atEndAfterPeriod = GigaTranscribeManager.spliceVoiceAtCursor(
            before = "Готово.",
            spoken = "Как дела?",
            after = "",
        )
        assertEquals("Готово. Как дела?", atEndAfterPeriod.fullText)
        assertEquals(atEndAfterPeriod.fullText.length, atEndAfterPeriod.cursorOffset)

        val diffEvents = GigaTranscribeManager.diffLiveSpokenWords(
            previousSpoken = "Открой теле",
            currentSpoken = "Открой Телеграм и напиши",
            nowMs = 1000L,
        )
        // "Открой" unchanged; "теле" -> "Телеграм" REPLACED; "и", "напиши" ADDED with stagger
        assertEquals(3, diffEvents.size)
        assertEquals(studio.alot.volna.launcher.core.VoiceWordChangeKind.REPLACED, diffEvents[0].kind)
        assertEquals(studio.alot.volna.launcher.core.VoiceWordChangeKind.ADDED, diffEvents[1].kind)
        assertEquals(studio.alot.volna.launcher.core.VoiceWordChangeKind.ADDED, diffEvents[2].kind)
        assertTrue(diffEvents[2].triggerAtMs > diffEvents[1].triggerAtMs)
    }

    @Test
    fun circadianNightAutoModeAndDesignerFixedColorStudioWorkCorrectly() {
        val autoAurora = ThemeConfig(mode = "auto", background = "aurora")
        val forcedLightAurora = ThemeConfig(mode = "light", background = "aurora")
        val forcedDarkAurora = ThemeConfig(mode = "dark", background = "aurora")

        // 22:40 (nocturnal hours 21:00..05:59) in auto+aurora enters rich night mode BOTH when systemDark is true and false
        assertTrue(GeminiLivingHorizon.resolveEffectiveDarkMode(autoAurora, systemDark = true, time = LocalTime.of(22, 40)))
        assertTrue(GeminiLivingHorizon.resolveEffectiveDarkMode(autoAurora, systemDark = false, time = LocalTime.of(22, 40)))
        assertTrue(GeminiLivingHorizon.resolveEffectiveDarkMode(autoAurora, systemDark = false, time = LocalTime.of(4, 30)))

        // 14:00 daytime in auto+aurora stays light unless system Night Mode is turned on
        assertFalse(GeminiLivingHorizon.resolveEffectiveDarkMode(autoAurora, systemDark = false, time = LocalTime.of(14, 0)))
        assertTrue(GeminiLivingHorizon.resolveEffectiveDarkMode(autoAurora, systemDark = true, time = LocalTime.of(14, 0)))

        // Explicit user "light" / "dark" overrides always win regardless of hour or system theme
        assertFalse(GeminiLivingHorizon.resolveEffectiveDarkMode(forcedLightAurora, systemDark = true, time = LocalTime.of(22, 40)))
        assertTrue(GeminiLivingHorizon.resolveEffectiveDarkMode(forcedDarkAurora, systemDark = false, time = LocalTime.of(14, 0)))

        // All 8 circadian chapters preserve readable dark (< 0.08) and light (> 0.80) base luminance
        val hours = listOf(
            LocalTime.of(1, 0),
            LocalTime.of(4, 30),
            LocalTime.of(7, 30),
            LocalTime.of(9, 0),
            LocalTime.of(13, 30),
            LocalTime.of(17, 15),
            LocalTime.of(19, 45),
            LocalTime.of(22, 15),
        )
        hours.forEach { t ->
            val d = GeminiLivingHorizon.samplePalette(t, isDark = true)
            val l = GeminiLivingHorizon.samplePalette(t, isDark = false)
            assertTrue("Dark base too bright at $t", d.base.luminance() < 0.08f)
            assertTrue("Light base too dark at $t", l.base.luminance() > 0.80f)
        }

        // Battery vitality & low-battery ember cues
        assertTrue(GeminiLivingHorizon.computeBatteryVitalityStrength(90, isCharging = false) > 0.7f)
        assertTrue(GeminiLivingHorizon.computeBatteryVitalityStrength(20, isCharging = true) >= 0.85f)
        assertTrue(GeminiLivingHorizon.computeLowBatteryEmberStrength(18, isCharging = false) > 0.25f)

        // Curated Designer Fixed Color Studio presets & stops
        val presets = studio.alot.volna.launcher.theme.DESIGNER_FIXED_PRESETS
        assertEquals(14, presets.size)
        assertEquals(7, presets.count { it.isDark })
        assertEquals(7, presets.count { !it.isDark })
        assertEquals(14, presets.map { it.hex.uppercase() }.distinct().size)

        val oledStops = GeminiLivingHorizon.computeFixedDesignerStops(androidx.compose.ui.graphics.Color.Black)
        assertTrue(oledStops.isPureOled)

        val sapphireStops = GeminiLivingHorizon.computeFixedDesignerStops(androidx.compose.ui.graphics.Color(0xFF0B132B))
        assertFalse(sapphireStops.isPureOled)
        assertTrue(sapphireStops.zenith.luminance() > sapphireStops.base.luminance())
        assertTrue(sapphireStops.base.luminance() > sapphireStops.deep.luminance())

        val silkStops = GeminiLivingHorizon.computeFixedDesignerStops(androidx.compose.ui.graphics.Color(0xFFF5F0E6))
        assertTrue(silkStops.zenith.luminance() > silkStops.base.luminance())
        assertTrue(silkStops.base.luminance() > silkStops.deep.luminance())
        assertTrue(usesDarkText(ThemeConfig(background = "#F5F0E6"), dark = true))
        assertFalse(usesDarkText(ThemeConfig(background = "#0B132B"), dark = false))

        val emeraldAccent = GeminiLivingHorizon.recommendedAccentForFixedHex("#08201D")
        assertTrue(emeraldAccent.matches(Regex("#[0-9A-F]{6}")))
    }

    @Test
    fun onboardingReadinessChecklistSnapshotCalculatesProgressAccurately() {
        val empty = studio.alot.volna.launcher.home.wave.OnboardingReadinessSnapshot(
            isDefaultHome = false,
            notificationsReady = false,
            calendarReady = false,
            offlineVoiceReady = false,
            contactsReady = false,
        )
        assertEquals(5, empty.totalCount)
        assertEquals(0, empty.completedCount)
        assertEquals(0f, empty.progressFraction, 0.001f)

        val partial = empty.copy(isDefaultHome = true, notificationsReady = true, calendarReady = true)
        assertEquals(3, partial.completedCount)
        assertEquals(0.6f, partial.progressFraction, 0.001f)

        val full = studio.alot.volna.launcher.home.wave.OnboardingReadinessSnapshot(
            isDefaultHome = true,
            notificationsReady = true,
            calendarReady = true,
            offlineVoiceReady = true,
            contactsReady = true,
        )
        assertEquals(5, full.completedCount)
        assertEquals(1.0f, full.progressFraction, 0.001f)
    }

    @Test
    fun waveFavoriteRowRightSwipePrioritizesBoundWidgetAndActionOverNotifications() {
        assertEquals(
            studio.alot.volna.launcher.home.wave.WaveRowRightSwipeOutcome.POPUP_WIDGET,
            studio.alot.volna.launcher.home.wave.resolveWaveRowRightSwipeOutcome(
                hasPopupWidget = true,
                hasSecondaryAction = true,
                hasNotifications = true,
            ),
        )
        assertEquals(
            studio.alot.volna.launcher.home.wave.WaveRowRightSwipeOutcome.SECONDARY_ACTION,
            studio.alot.volna.launcher.home.wave.resolveWaveRowRightSwipeOutcome(
                hasPopupWidget = false,
                hasSecondaryAction = true,
                hasNotifications = true,
            ),
        )
        assertEquals(
            studio.alot.volna.launcher.home.wave.WaveRowRightSwipeOutcome.TOGGLE_NOTIFICATIONS,
            studio.alot.volna.launcher.home.wave.resolveWaveRowRightSwipeOutcome(
                hasPopupWidget = false,
                hasSecondaryAction = false,
                hasNotifications = true,
            ),
        )
        assertEquals(
            studio.alot.volna.launcher.home.wave.WaveRowRightSwipeOutcome.NONE,
            studio.alot.volna.launcher.home.wave.resolveWaveRowRightSwipeOutcome(
                hasPopupWidget = false,
                hasSecondaryAction = false,
                hasNotifications = false,
            ),
        )
    }

    @Test
    fun systemWallpaperRestoreBannerShowsOnlyAfterPriorActivationAndReset() {
        val check = studio.alot.volna.launcher.wallpaper.VolnaAuroraLiveWallpaperService.Companion::shouldShowSystemWallpaperRestoreBanner
        // Fresh install: user never enabled Volna system live wallpaper
        org.junit.Assert.assertFalse(
            check(true, false, false, "aurora"),
        )
        // Active right now: no restore banner needed
        org.junit.Assert.assertFalse(
            check(true, true, true, "aurora"),
        )
        // Onboarding still open: wait until onboarding finishes
        org.junit.Assert.assertFalse(
            check(false, true, false, "aurora"),
        )
        // User explicitly switched Volna theme background to system photo wallpaper
        org.junit.Assert.assertFalse(
            check(true, true, false, "wallpaper"),
        )
        // User previously activated Volna system wallpaper, and an update reset it (Aurora or Fixed color)
        org.junit.Assert.assertTrue(
            check(true, true, false, "aurora"),
        )
        org.junit.Assert.assertTrue(
            check(true, true, false, "#0B132B"),
        )
    }

    @Test
    fun calendarAgendaBridgeExtractsWebinarAndVideoMeetingLinksCleanly() {
        val telemost = studio.alot.volna.launcher.core.VolnaCalendarAgendaBridge.extractMeetingJoinLink(
            location = "Переговорка 402, https://telemost.yandex.ru/j/9876543210",
            description = null,
        )
        org.junit.Assert.assertNotNull(telemost)
        assertEquals("Телемост", telemost?.label)
        assertEquals("https://telemost.yandex.ru/j/9876543210", telemost?.url)
        assertEquals(
            "Переговорка 402",
            studio.alot.volna.launcher.core.VolnaCalendarAgendaBridge.cleanPhysicalLocation(
                "Переговорка 402, https://telemost.yandex.ru/j/9876543210",
                telemost,
            ),
        )

        val htmlZoom = studio.alot.volna.launcher.core.VolnaCalendarAgendaBridge.extractMeetingJoinLink(
            location = null,
            description = "<p>Подключайтесь: <a href=\"https://us06web.zoom.us/j/8123456789?pwd=abc&amp;uname=guest\">Zoom</a></p>",
        )
        org.junit.Assert.assertNotNull(htmlZoom)
        assertEquals("Zoom", htmlZoom?.label)
        assertEquals("https://us06web.zoom.us/j/8123456789?pwd=abc&uname=guest", htmlZoom?.url)

        val bizonWebinar = studio.alot.volna.launcher.core.VolnaCalendarAgendaBridge.extractMeetingJoinLink(
            location = null,
            description = "Ссылка на вход в вебинар: https://start.bizon365.ru/room/alot/design.",
            title = "Открытый вебинар по продукту",
        )
        org.junit.Assert.assertNotNull(bizonWebinar)
        assertEquals("Вебинар", bizonWebinar?.label)
        assertEquals("https://start.bizon365.ru/room/alot/design", bizonWebinar?.url)

        val mapOnly = studio.alot.volna.launcher.core.VolnaCalendarAgendaBridge.extractMeetingJoinLink(
            location = "https://yandex.ru/maps/-/CDu1234",
            description = "Встреча в офисе на Тверской",
        )
        org.junit.Assert.assertNull(mapOnly)
    }

    @Test
    fun adaptiveAccentGuaranteesWcagReadabilityOnBothLightAndDarkSurfaces() {
        val swatches = listOf("#FFFFFF", "#A8C7FA", "#81C784", "#FFB74D", "#F48FB1", "#CE93D8", "#4DD0E1", "#FF5252")
        val lightSurface = androidx.compose.ui.graphics.Color(0xFFFFFFFF)
        val darkSurface = androidx.compose.ui.graphics.Color(0xFF141821)
        swatches.forEach { hex ->
            val raw = androidx.compose.ui.graphics.Color(0xFF000000 or hex.removePrefix("#").toLong(16))
            val onLight = studio.alot.volna.launcher.theme.resolveAdaptiveAccent(raw, isDarkSurface = false)
            val lightContrast = studio.alot.volna.launcher.theme.wcagContrastRatio(onLight, lightSurface)
            assertTrue("Expected >= 4.5 contrast for $hex on light, got $lightContrast", lightContrast >= 4.5f)

            val onDark = studio.alot.volna.launcher.theme.resolveAdaptiveAccent(raw, isDarkSurface = true)
            val darkContrast = studio.alot.volna.launcher.theme.wcagContrastRatio(onDark, darkSurface)
            assertTrue("Expected >= 4.5 contrast for $hex on dark, got $darkContrast", darkContrast >= 4.5f)
        }
    }
}
