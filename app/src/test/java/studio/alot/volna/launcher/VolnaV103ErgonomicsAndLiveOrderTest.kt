package studio.alot.volna.launcher

import android.app.Notification
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import studio.alot.volna.launcher.core.CallActionRole
import studio.alot.volna.launcher.core.CallPhase
import studio.alot.volna.launcher.core.LiveNotificationTelemetry
import studio.alot.volna.launcher.core.MediaFeedbackKind
import studio.alot.volna.launcher.core.RideDeliveryKind
import studio.alot.volna.launcher.home.wave.formatCallElapsedDuration
import studio.alot.volna.launcher.theme.VolnaGlassIconSynthesizer
import studio.alot.volna.launcher.home.glass.resolveAdjacentHorizontalBucket
import studio.alot.volna.launcher.home.wave.moveItemInOrderedList
import studio.alot.volna.launcher.home.wave.resolveAdjacentLetterFromOverscroll
import studio.alot.volna.launcher.home.wave.sanitizeAndOrderSelectedPackages

class VolnaV103ErgonomicsAndLiveOrderTest {

    @Test
    fun pickerSelectionSanitizerEliminatesUninstalledNumberingGapsAndPreservesOrder() {
        // Reproduces screenshot 1000025771.jpg where 7 packages were saved (positions 1..7)
        // while 3 of them (indices 1, 3, 4 -> numbers 2, 4, 5) were not installed on device!
        val savedInitial = listOf(
            "org.telegram.messenger",     // #1 installed
            "ru.oneme.app",               // #2 NOT installed
            "com.whatsapp",               // #3 installed
            "org.mozilla.firefox",        // #4 NOT installed
            "com.google.android.apps.bard", // #5 NOT installed
            "com.android.settings",       // #6 installed
            "com.beeper.android",         // #7 installed
            "com.whatsapp",               // duplicate guard
        )
        val installedSet = setOf(
            "org.telegram.messenger",
            "com.whatsapp",
            "com.android.settings",
            "com.beeper.android",
            "ru.dublgis.dgismobile",
        )

        val clean = sanitizeAndOrderSelectedPackages(savedInitial, installedSet)
        assertEquals(
            listOf(
                "org.telegram.messenger",
                "com.whatsapp",
                "com.android.settings",
                "com.beeper.android",
            ),
            clean,
        )
        // Every selected item now receives strictly sequential 1, 2, 3, 4 badge numbers!
        clean.forEachIndexed { index, pkg ->
            assertEquals(index + 1, clean.indexOf(pkg) + 1)
        }
    }

    @Test
    fun moveItemInOrderedListReordersFavoritesAndDockCleanly() {
        val base = listOf("tg", "wa", "settings", "beeper")
        // Drag Beeper (#4 -> #2)
        assertEquals(listOf("tg", "beeper", "wa", "settings"), moveItemInOrderedList(base, 3, 1))
        // Move Telegram (#1 -> #4)
        assertEquals(listOf("wa", "settings", "beeper", "tg"), moveItemInOrderedList(base, 0, 3))
        // Out-of-range or no-op returns unchanged list safely
        assertEquals(base, moveItemInOrderedList(base, 1, 1))
        assertEquals(base, moveItemInOrderedList(base, -1, 2))
    }

    @Test
    fun alphabetOverscrollAdvancesToNextAndPreviousLetterSmoothly() {
        // Bucket O is index 14, P is index 15 out of 26 buckets
        // 1. Swiping UP past bottom (negative overscroll <= -56f) switches O -> P
        assertEquals(
            15,
            resolveAdjacentLetterFromOverscroll(
                currentIndex = 14,
                bucketCount = 26,
                overscrollPx = -62f,
                velocityYPx = -120f,
                commitDistancePx = 56f,
                flickVelocityPx = 650f,
                minFlickPullPx = 22f,
            ),
        )
        // 2. Quick flick UP past bottom with short pull (-28f & velocity -820f) also switches O -> P
        assertEquals(
            15,
            resolveAdjacentLetterFromOverscroll(
                currentIndex = 14,
                bucketCount = 26,
                overscrollPx = -28f,
                velocityYPx = -820f,
                commitDistancePx = 56f,
                flickVelocityPx = 650f,
                minFlickPullPx = 22f,
            ),
        )
        // 3. Swiping DOWN past top (positive overscroll >= +56f) switches P -> O
        assertEquals(
            14,
            resolveAdjacentLetterFromOverscroll(
                currentIndex = 15,
                bucketCount = 26,
                overscrollPx = 64f,
                velocityYPx = 150f,
                commitDistancePx = 56f,
                flickVelocityPx = 650f,
                minFlickPullPx = 22f,
            ),
        )
        // 4. Boundary clamp at A (0) and Z (25)
        assertEquals(
            0,
            resolveAdjacentLetterFromOverscroll(0, 26, 90f, 900f, 56f, 650f, 22f),
        )
        assertEquals(
            25,
            resolveAdjacentLetterFromOverscroll(25, 26, -90f, -900f, 56f, 650f, 22f),
        )
    }

    @Test
    fun recognizesLiveYandexGoTaxiAndCourierDeliveriesWhileRejectingPromoSpam() {
        // 1. Live Yandex Go Taxi ride with car make, RU license plate & ETA
        assertTrue(
            LiveNotificationTelemetry.isRideOrDeliveryNotification(
                packageName = "ru.yandex.taxi",
                category = Notification.CATEGORY_TRANSPORT,
                isOngoing = true,
                title = "Водитель приедет через 4 мин",
                text = "Белый Geely Coolray · А 458 МТ 799",
                subText = "Эконом",
            ),
        )
        val parsedTaxi = LiveNotificationTelemetry.parseRideOrDeliveryFields(
            packageName = "ru.yandex.taxi",
            fallbackAppName = "",
            title = "Водитель приедет через 4 мин",
            text = "Белый Geely Coolray · А 458 МТ 799",
            subText = "Эконом",
        )
        assertEquals("Яндекс Go", parsedTaxi.defaultAppName)
        assertEquals(RideDeliveryKind.RIDE, parsedTaxi.kind)
        assertNotNull(parsedTaxi.vehicleOrPlateBadge)
        assertTrue(parsedTaxi.vehicleOrPlateBadge!!.contains("Geely Coolray"))
        assertTrue(parsedTaxi.vehicleOrPlateBadge!!.contains("А 458 МТ 799"))
        assertNotNull(parsedTaxi.etaBadge)
        assertTrue(parsedTaxi.etaBadge!!.contains("4 мин"))

        // 2. Live Samokat / Cooper express grocery delivery with courier status & pickup PIN code
        assertTrue(
            LiveNotificationTelemetry.isRideOrDeliveryNotification(
                packageName = "ru.samokat.main",
                category = Notification.CATEGORY_STATUS,
                isOngoing = true,
                title = "Курьер в пути — доставим через 9 мин",
                text = "Заказ собран. Код получения: 4821",
                subText = "",
            ),
        )
        val parsedDelivery = LiveNotificationTelemetry.parseRideOrDeliveryFields(
            packageName = "ru.samokat.main",
            fallbackAppName = "Самокат",
            title = "Курьер в пути — доставим через 9 мин",
            text = "Заказ собран. Код получения: 4821",
            subText = "",
        )
        assertEquals(RideDeliveryKind.DELIVERY, parsedDelivery.kind)
        assertEquals("4821", parsedDelivery.pickupCodeBadge)
        assertNotNull(parsedDelivery.progressFraction)
        assertEquals(0.72f, parsedDelivery.progressFraction!!, 0.01f)

        // 3. Marketing / discount push from Yandex Eda or Ozon MUST be rejected!
        assertFalse(
            LiveNotificationTelemetry.isRideOrDeliveryNotification(
                packageName = "ru.foodfox.client",
                category = Notification.CATEGORY_PROMO,
                channelName = "Акции и скидки",
                isOngoing = false,
                title = "Скидка 25% на любимые рестораны!",
                text = "Используйте промокод ВКУСНО сегодня до полуночи",
                subText = "",
            ),
        )
        assertFalse(
            LiveNotificationTelemetry.isRideOrDeliveryNotification(
                packageName = "ru.ozon.app.android",
                category = null,
                channelName = "Рекомендации",
                isOngoing = false,
                title = "Распродажа электроники до -50%",
                text = "Успейте купить со скидкой",
                subText = "",
            ),
        )
    }

    @Test
    fun glassHorizontalFolderSwipeSwitchesLettersAndDesktopFoldersSmoothly() {
        // LTR: Swiping LEFT (negative dragXPx <= -50f) advances O (14) -> P (15)
        assertEquals(
            15,
            resolveAdjacentHorizontalBucket(
                currentIndex = 14,
                bucketCount = 26,
                dragXPx = -56f,
                velocityXPx = -140f,
                commitDistancePx = 50f,
                flickVelocityPx = 580f,
                minFlickPullPx = 20f,
                isRtl = false,
            ),
        )
        // LTR: Fast flick LEFT (-24f + velocity -720f) also advances O (14) -> P (15)
        assertEquals(
            15,
            resolveAdjacentHorizontalBucket(
                currentIndex = 14,
                bucketCount = 26,
                dragXPx = -24f,
                velocityXPx = -720f,
                commitDistancePx = 50f,
                flickVelocityPx = 580f,
                minFlickPullPx = 20f,
                isRtl = false,
            ),
        )
        // LTR: Swiping RIGHT (+56f) returns P (15) -> O (14)
        assertEquals(
            14,
            resolveAdjacentHorizontalBucket(
                currentIndex = 15,
                bucketCount = 26,
                dragXPx = 56f,
                velocityXPx = 120f,
                commitDistancePx = 50f,
                flickVelocityPx = 580f,
                minFlickPullPx = 20f,
                isRtl = false,
            ),
        )
        // RTL (Arabic): Swiping RIGHT (+56f) advances to next bucket (14 -> 15)
        assertEquals(
            15,
            resolveAdjacentHorizontalBucket(
                currentIndex = 14,
                bucketCount = 26,
                dragXPx = 56f,
                velocityXPx = 120f,
                commitDistancePx = 50f,
                flickVelocityPx = 580f,
                minFlickPullPx = 20f,
                isRtl = true,
            ),
        )
        // Boundary clamps at 0 and lastIndex
        assertEquals(0, resolveAdjacentHorizontalBucket(0, 5, 80f, 900f, 50f, 580f, 20f, isRtl = false))
        assertEquals(4, resolveAdjacentHorizontalBucket(4, 5, -80f, -900f, 50f, 580f, 20f, isRtl = false))
    }

    @Test
    fun mediaFeedbackClassifierDetectsLikeAndDislikeAcrossPlayersAndRejectsTransport() {
        // 1. Yandex Music ("Моя волна": Dislike + Like, outline vs filled)
        val ymDislikeOff = LiveNotificationTelemetry.classifyMediaFeedbackAction(
            actionId = "ru.yandex.music.action.DISLIKE",
            title = "Не нравится",
            iconEntryName = "ic_player_dislike_outline",
        )
        assertNotNull(ymDislikeOff)
        assertEquals(MediaFeedbackKind.DISLIKE, ymDislikeOff!!.kind)
        assertFalse(ymDislikeOff.isActive)

        val ymLikeOff = LiveNotificationTelemetry.classifyMediaFeedbackAction(
            actionId = "ru.yandex.music.action.LIKE",
            title = "Нравится",
            iconEntryName = "ic_player_heart_outline",
        )
        assertNotNull(ymLikeOff)
        assertEquals(MediaFeedbackKind.LIKE, ymLikeOff!!.kind)
        assertFalse(ymLikeOff.isActive)

        val ymLikeOn = LiveNotificationTelemetry.classifyMediaFeedbackAction(
            actionId = "ru.yandex.music.action.LIKE",
            title = "Нравится",
            iconEntryName = "ic_player_heart_filled",
        )
        assertNotNull(ymLikeOn)
        assertEquals(MediaFeedbackKind.LIKE, ymLikeOn!!.kind)
        assertTrue(ymLikeOn.isActive)

        // 2. VK Music ("Добавить в Мою музыку" -> inactive Like; "Удалить из Моей музыки" -> active Like)
        val vkAdd = LiveNotificationTelemetry.classifyMediaFeedbackAction(
            actionId = "action_add_to_my_music",
            title = "Добавить в Мою музыку",
            iconEntryName = "ic_add_outline_24",
        )
        assertNotNull(vkAdd)
        assertEquals(MediaFeedbackKind.LIKE, vkAdd!!.kind)
        assertFalse(vkAdd.isActive)

        val vkRemove = LiveNotificationTelemetry.classifyMediaFeedbackAction(
            actionId = "action_remove_from_my_music",
            title = "Удалить из Моей музыки",
            iconEntryName = "ic_done_24",
        )
        assertNotNull(vkRemove)
        assertEquals(MediaFeedbackKind.LIKE, vkRemove!!.kind)
        assertTrue(vkRemove.isActive)

        // 3. YouTube Music & Spotify (Thumb Up/Down, Liked Songs, Don't play this)
        val ytThumbUp = LiveNotificationTelemetry.classifyMediaFeedbackAction(
            actionId = "com.google.android.apps.youtube.music.THUMB_UP",
            title = "Like",
            iconEntryName = "quantum_ic_thumb_up_filled_24",
        )
        assertNotNull(ytThumbUp)
        assertEquals(MediaFeedbackKind.LIKE, ytThumbUp!!.kind)
        assertTrue(ytThumbUp.isActive)

        val spotifyBan = LiveNotificationTelemetry.classifyMediaFeedbackAction(
            actionId = "com.spotify.mobile.android.service.action.player.BAN",
            title = "Don't play this",
            iconEntryName = "ic_minus_circle",
        )
        assertNotNull(spotifyBan)
        assertEquals(MediaFeedbackKind.DISLIKE, spotifyBan!!.kind)
        assertFalse(spotifyBan.isActive)

        // 4. Non-feedback controls MUST return null so no phantom Like/Dislike appears!
        assertNull(LiveNotificationTelemetry.classifyMediaFeedbackAction("ACTION_SHUFFLE", "Перемешать", "ic_shuffle_on"))
        assertNull(LiveNotificationTelemetry.classifyMediaFeedbackAction("ACTION_REPEAT", "Повтор", "ic_repeat_all"))
        assertNull(LiveNotificationTelemetry.classifyMediaFeedbackAction("ACTION_QUEUE", "Очередь", "ic_queue_music"))
        assertNull(LiveNotificationTelemetry.classifyMediaFeedbackAction("ACTION_LYRICS", "Текст песни", "ic_lyrics"))
        assertNull(LiveNotificationTelemetry.classifyMediaFeedbackAction("ACTION_PLAYLIST", "Добавить в плейлист", "ic_playlist_add"))
    }

    @Test
    fun yandexGoWinterSnowglobeOverlayIsRejectedWhileRealCenteredGlyphsPass() {
        val w = 128
        val h = 128
        val opaque = 0xFFFFFFFF.toInt()

        // 1. Reconstruct YandexGo's seasonal winter foreground: bottom snowbank (y=84..97, x=32..96) + 22 tiny snowflakes (y=32..78)
        val snowOverlay = IntArray(w * h)
        for (y in 84..97) {
            for (x in 32..96) {
                snowOverlay[y * w + x] = opaque
            }
        }
        val flakes = listOf(
            36 to 34, 48 to 36, 64 to 33, 80 to 35, 90 to 38,
            34 to 46, 54 to 44, 72 to 47, 86 to 45,
            40 to 56, 60 to 53, 76 to 58, 92 to 55,
            35 to 66, 50 to 64, 68 to 67, 84 to 65,
            44 to 74, 58 to 76, 74 to 73, 88 to 75, 63 to 78,
        )
        for ((fx, fy) in flakes) {
            for (dy in 0..2) {
                for (dx in 0..2) {
                    snowOverlay[(fy + dy) * w + (fx + dx)] = opaque
                }
            }
        }
        assertFalse(
            "Winter snowbank + snowflakes overlay must NOT be accepted as a coherent central brand symbol",
            VolnaGlassIconSynthesizer.hasCoherentCentralSymbol(snowOverlay, w, h),
        )

        // 2. Real centered calligraphy/badge glyph (e.g. "Go" strokes spanning y=40..86, x=34..92) MUST pass!
        val realGoGlyph = IntArray(w * h)
        for (y in 40..86) {
            for (x in 38..58) {
                realGoGlyph[y * w + x] = opaque
            }
        }
        for (y in 52..84) {
            for (x in 66..88) {
                realGoGlyph[y * w + x] = opaque
            }
        }
        assertTrue(
            "Real centered Go glyph silhouette must be accepted",
            VolnaGlassIconSynthesizer.hasCoherentCentralSymbol(realGoGlyph, w, h),
        )
    }

    @Test
    fun recognizesActiveCallsTelemostAndGoogleMeetWhileRejectingMissedCallsAndChatReplies() {
        // 1. Reproduces screenshot 1000025805.png: HyperOS Phone active call (+7 981 775-36-80, "Текущий вызов")
        val dialerActions = listOf("Завершить", "Динамик", "Включить звуковой сигнал вызова")
        assertTrue(
            LiveNotificationTelemetry.isCallOrMeetingNotification(
                packageName = "com.android.incallui",
                category = Notification.CATEGORY_CALL,
                isOngoing = true,
                isCallStyle = false,
                usesChronometer = true,
                title = "+7 981 775-36-80",
                text = "Текущий вызов",
                actionTitles = dialerActions,
            ),
        )
        val parsedPhone = LiveNotificationTelemetry.parseCallOrMeetingFields(
            packageName = "com.android.incallui",
            fallbackAppName = "Телефон",
            title = "+7 981 775-36-80",
            text = "Текущий вызов",
            actionTitles = dialerActions,
        )
        assertEquals("+7 981 775-36-80", parsedPhone.callerOrMeetingTitle)
        assertEquals(CallPhase.ACTIVE, parsedPhone.phase)
        assertFalse(parsedPhone.isVideoCall)
        assertEquals(CallActionRole.HANG_UP, LiveNotificationTelemetry.classifyCallAction("Завершить").first)
        assertEquals(CallActionRole.SPEAKER_OR_AUDIO, LiveNotificationTelemetry.classifyCallAction("Динамик").first)
        assertEquals("Сигнал вызова", LiveNotificationTelemetry.classifyCallAction("Включить звуковой сигнал вызова").second)

        // 2. Yandex Telemost active video meeting with muted microphone ("Включить микрофон")
        val telemostActions = listOf("Включить микрофон", "Камера", "Выйти из встречи")
        assertTrue(
            LiveNotificationTelemetry.isCallOrMeetingNotification(
                packageName = "ru.yandex.telemost",
                category = Notification.CATEGORY_SERVICE,
                isOngoing = true,
                isCallStyle = false,
                usesChronometer = true,
                title = "Планёрка Alot Studio",
                text = "Вы на встрече",
                actionTitles = telemostActions,
            ),
        )
        val parsedTelemost = LiveNotificationTelemetry.parseCallOrMeetingFields(
            packageName = "ru.yandex.telemost",
            fallbackAppName = "Телемост",
            title = "Планёрка Alot Studio",
            text = "Вы на встрече",
            actionTitles = telemostActions,
        )
        assertEquals("Яндекс Телемост", parsedTelemost.defaultAppName)
        assertTrue(parsedTelemost.isVideoCall)
        assertTrue(parsedTelemost.isMutedHint)
        assertEquals("Выйти", LiveNotificationTelemetry.classifyCallAction("Выйти из встречи").second)

        // 3. Google Meet video conference
        assertTrue(
            LiveNotificationTelemetry.isCallOrMeetingNotification(
                packageName = "com.google.android.apps.meetings",
                category = Notification.CATEGORY_CALL,
                isOngoing = true,
                isCallStyle = true,
                usesChronometer = true,
                title = "Product Design Sync",
                text = "Ongoing meeting",
                actionTitles = listOf("Mute", "Leave"),
            ),
        )

        // 4. Missed call history notification & regular Telegram message with Russian "Ответить" (Reply) MUST be rejected!
        assertFalse(
            LiveNotificationTelemetry.isCallOrMeetingNotification(
                packageName = "com.google.android.dialer",
                category = Notification.CATEGORY_MISSED_CALL,
                isOngoing = false,
                isCallStyle = false,
                usesChronometer = false,
                title = "Пропущенный вызов",
                text = "+7 981 775-36-80",
                actionTitles = listOf("Перезвонить", "Сообщение"),
            ),
        )
        assertFalse(
            LiveNotificationTelemetry.isCallOrMeetingNotification(
                packageName = "org.telegram.messenger",
                category = Notification.CATEGORY_MESSAGE,
                isOngoing = false,
                isCallStyle = false,
                usesChronometer = false,
                title = "Алексей",
                text = "Давай созвонимся в Телемосте через 10 минут",
                actionTitles = listOf("Ответить", "Прочитано"),
            ),
        )

        // 5. Chronometer elapsed duration formatting
        assertEquals("00:33", formatCallElapsedDuration(33L))
        assertEquals("12:05", formatCallElapsedDuration(725L))
        assertEquals("1:02:09", formatCallElapsedDuration(3_729L))
    }
}
