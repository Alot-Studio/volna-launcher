package studio.alot.volna.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import studio.alot.volna.launcher.core.ExternalRouters
import studio.alot.volna.launcher.core.LiveNotificationTelemetry
import studio.alot.volna.launcher.core.MissedCallInlineActionRole
import studio.alot.volna.launcher.core.PostCallWidgetMode
import studio.alot.volna.launcher.core.RecentPostCallWidgetState
import studio.alot.volna.launcher.core.RuEnSearchMatcher

class VolnaV104UnknownCallWidgetTest {

    @Test
    fun cellularDialerPackagesRecognizedWhileConferencesAndMessengersExcluded() {
        assertTrue(LiveNotificationTelemetry.isCellularPhoneDialerPackage("com.google.android.dialer"))
        assertTrue(LiveNotificationTelemetry.isCellularPhoneDialerPackage("com.samsung.android.incallui"))
        assertTrue(LiveNotificationTelemetry.isCellularPhoneDialerPackage("com.xiaomi.incallui"))
        assertTrue(LiveNotificationTelemetry.isCellularPhoneDialerPackage("com.oplus.dialer"))
        assertTrue(LiveNotificationTelemetry.isCellularPhoneDialerPackage("com.vendor.custom.dialer"))

        assertFalse(LiveNotificationTelemetry.isCellularPhoneDialerPackage("org.telegram.messenger"))
        assertFalse(LiveNotificationTelemetry.isCellularPhoneDialerPackage("com.whatsapp"))
        assertFalse(LiveNotificationTelemetry.isCellularPhoneDialerPackage("us.zoom.videomeetings"))
        assertTrue(LiveNotificationTelemetry.isConferenceOnlyPackage("ru.yandex.telemost"))
        assertTrue(LiveNotificationTelemetry.isConferenceOnlyPackage("com.google.android.apps.meetings"))
    }

    @Test
    fun missedCallClassifierAndRepeatCounterMatchDialersAndRejectOngoingOrChatMessages() {
        assertTrue(
            LiveNotificationTelemetry.isMissedCallNotification(
                packageName = "com.google.android.dialer",
                category = "missed_call",
                isOngoing = false,
                title = "+7 (999) 123-45-67",
                text = "",
            ),
        )
        assertTrue(
            LiveNotificationTelemetry.isMissedCallNotification(
                packageName = "com.xiaomi.incallui",
                category = "call",
                isOngoing = false,
                title = "Пропущенные вызовы (3)",
                text = "+7 916 555-44-33",
            ),
        )
        assertEquals(3, LiveNotificationTelemetry.extractMissedCallCount("Пропущенные вызовы (3)", "+7 916 555-44-33"))
        assertEquals(2, LiveNotificationTelemetry.extractMissedCallCount("2 пропущенных вызова", "Мама"))
        assertEquals(1, LiveNotificationTelemetry.extractMissedCallCount("Пропущенный вызов", "+7 916 555-44-33"))

        // Ongoing call must NEVER be classified as missed
        assertFalse(
            LiveNotificationTelemetry.isMissedCallNotification(
                packageName = "com.google.android.dialer",
                category = "call",
                isOngoing = true,
                title = "+7 916 555-44-33",
                text = "Входящий вызов",
            ),
        )
        // Regular Telegram text mentioning "пропущенный вызов" must NEVER trigger missed call widget
        assertFalse(
            LiveNotificationTelemetry.isMissedCallNotification(
                packageName = "org.telegram.messenger",
                category = "msg",
                isOngoing = false,
                title = "Алексей",
                text = "У меня пропущенный вызов с +7 999 123-45-67",
            ),
        )
    }

    @Test
    fun extractUnknownIncomingCallerPreservesRegionHintAndRejectsSavedContacts() {
        val incoming = LiveNotificationTelemetry.extractUnknownCallerFromNotification(
            title = "+7 (999) 123-45-67",
            text = "Входящий вызов",
            subText = "Московская обл.",
            contactsPermissionGranted = false,
            isKnownSavedContact = false,
        )
        assertNotNull(incoming)
        assertEquals("+79991234567", incoming!!.phone.e164)
        assertEquals("+7 (999) 123-45-67", incoming.phone.displayFormatted)
        assertEquals("Московская обл.", incoming.callerHint)

        // Saved contact name in dialer title with tel: URI underneath -> strictly rejected for Unknown Incoming card!
        val namedWithUri = LiveNotificationTelemetry.extractUnknownCallerFromNotification(
            title = "Мама",
            text = "Входящий вызов",
            fallbackTelUri = "tel:+79991234567",
            contactsPermissionGranted = false,
            isKnownSavedContact = false,
        )
        assertNull(namedWithUri)

        // Authoritative ContactResolver hit -> rejected for Unknown Incoming card
        val resolvedInContacts = LiveNotificationTelemetry.extractUnknownCallerFromNotification(
            title = "+7 999 123-45-67",
            text = "Входящий вызов",
            contactsPermissionGranted = true,
            isKnownSavedContact = true,
        )
        assertNull(resolvedInContacts)
    }

    @Test
    fun parseMissedCallDistinguishesUnknownNumbersFromSavedContacts() {
        // 1. Unknown missed number with antispam hint & repeat count
        val unknownMissed = LiveNotificationTelemetry.parseMissedCallNotification(
            title = "Пропущенные вызовы (2)",
            text = "8 916 555-44-33",
            subText = "Возможно, доставка",
        )
        assertNotNull(unknownMissed)
        assertFalse(unknownMissed!!.isSavedContact)
        assertEquals("+79165554433", unknownMissed.phone?.e164)
        assertNull(unknownMissed.contactDisplayName)
        assertEquals("Возможно, доставка", unknownMissed.callerHint)
        assertEquals(2, unknownMissed.missedCount)

        // 2. Saved contact missed call ("Алексей") -> personal missed call mode without anti-spam clutter!
        val savedContactMissed = LiveNotificationTelemetry.parseMissedCallNotification(
            title = "Пропущенный вызов",
            text = "Алексей",
            fallbackTelUri = "tel:+79261112233",
        )
        assertNotNull(savedContactMissed)
        assertTrue(savedContactMissed!!.isSavedContact)
        assertEquals("Алексей", savedContactMissed.contactDisplayName)
        assertEquals("+79261112233", savedContactMissed.phone?.e164)

        // 3. Inline notification actions classification
        assertEquals(
            MissedCallInlineActionRole.CALL_BACK,
            LiveNotificationTelemetry.classifyMissedCallInlineAction("Перезвонить"),
        )
        assertEquals(
            MissedCallInlineActionRole.MESSAGE,
            LiveNotificationTelemetry.classifyMissedCallInlineAction("Сообщение"),
        )
    }

    @Test
    fun ttlAutoExpiryAndBlacklistSuppressPostCallAndMissedWidgetsDeterministically() {
        val phone = RuEnSearchMatcher.parsePhoneNumber("+79991234567")!!
        val detectedAt = 1_000_000L
        val unknownState = RecentPostCallWidgetState(
            sessionKey = "unknown:${phone.e164}:$detectedAt",
            mode = PostCallWidgetMode.UNKNOWN_INCOMING_ENDED,
            phone = phone,
            contactName = null,
            callerHint = null,
            detectedAtWallMs = detectedAt,
            expiresAtWallMs = detectedAt + LiveNotificationTelemetry.UNKNOWN_INCOMING_TTL_MS,
            packageName = "com.google.android.dialer",
            appName = "Телефон",
        )

        assertTrue(
            LiveNotificationTelemetry.isPostCallWidgetActive(
                state = unknownState,
                nowWallMs = detectedAt + 10 * 60_000L,
                blockedNumbers = emptySet(),
            ),
        )
        assertFalse(
            LiveNotificationTelemetry.isPostCallWidgetActive(
                state = unknownState,
                nowWallMs = detectedAt + 10 * 60_000L,
                blockedNumbers = setOf("+79991234567"),
            ),
        )
        assertFalse(
            LiveNotificationTelemetry.isPostCallWidgetActive(
                state = unknownState,
                nowWallMs = detectedAt + LiveNotificationTelemetry.UNKNOWN_INCOMING_TTL_MS,
                blockedNumbers = emptySet(),
            ),
        )

        // Missed call gets longer 45-minute TTL
        val missedState = unknownState.copy(
            mode = PostCallWidgetMode.MISSED_CALL,
            expiresAtWallMs = detectedAt + LiveNotificationTelemetry.MISSED_CALL_TTL_MS,
        )
        assertTrue(
            LiveNotificationTelemetry.isPostCallWidgetActive(
                state = missedState,
                nowWallMs = detectedAt + 30 * 60_000L,
                blockedNumbers = emptySet(),
            ),
        )
        assertFalse(
            LiveNotificationTelemetry.isPostCallWidgetActive(
                state = missedState,
                nowWallMs = detectedAt + LiveNotificationTelemetry.MISSED_CALL_TTL_MS,
                blockedNumbers = emptySet(),
            ),
        )
    }

    @Test
    fun unknownPhoneWebLookupPrefersYandexForPlusSevenAndRespectsUserSearchEngines() {
        val ruPhone = RuEnSearchMatcher.parsePhoneNumber("+7 (999) 123-45-67")!!
        val yaUrl = ExternalRouters.resolveUnknownPhoneLookupUrl(
            phone = ruPhone,
            preferredEngineIds = listOf("google", "yandex"),
            localeLanguage = "ru",
        )
        assertTrue(yaUrl.startsWith("https://ya.ru/search/?text="))

        val googleOnlyUrl = ExternalRouters.resolveUnknownPhoneLookupUrl(
            phone = ruPhone,
            preferredEngineIds = listOf("google"),
            localeLanguage = "ru",
        )
        assertTrue(googleOnlyUrl.startsWith("https://www.google.com/search?q="))
    }
}
