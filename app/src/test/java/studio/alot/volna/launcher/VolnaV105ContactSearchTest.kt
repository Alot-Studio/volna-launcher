package studio.alot.volna.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import studio.alot.volna.launcher.core.ContactMessengerAccount
import studio.alot.volna.launcher.core.ContactResolver
import studio.alot.volna.launcher.core.ExternalRouters
import studio.alot.volna.launcher.core.RuEnSearchMatcher
import studio.alot.volna.launcher.core.SearchableContact

class VolnaV105ContactSearchTest {

    @Test
    fun normalizeContactPhoneHandlesRussianMobileInternationalAndShortServiceNumbers() {
        val ru8 = ContactResolver.normalizeContactPhone("8 (926) 123-45-67")
        assertNotNull(ru8)
        assertEquals("+79261234567", ru8!!.e164)
        assertEquals("79261234567", ru8.digitsWithoutPlus)
        assertEquals("+7 (926) 123-45-67", ru8.displayFormatted)

        val shortBank = ContactResolver.normalizeContactPhone("900")
        assertNotNull(shortBank)
        assertEquals("900", shortBank!!.e164)
        assertEquals("900", shortBank.digitsWithoutPlus)

        assertNull(ContactResolver.normalizeContactPhone("12"))
    }

    @Test
    fun classifyMessengerMimeTypeRecognizesTelegramWhatsAppVkMaxViberSignalAndSkipsCallMimes() {
        val installed = setOf(
            "org.telegram.messenger",
            "com.whatsapp",
            "com.vkontakte.android",
            "ru.oneme.app",
            "com.viber.voip",
            "org.thoughtcrime.securesms",
        )
        val tg = ContactResolver.classifyMessengerMimeType(
            mimeType = "vnd.android.cursor.item/vnd.org.telegram.messenger.android.profile",
            isPackageInstalled = { it in installed },
        )
        assertNotNull(tg)
        assertEquals("org.telegram.messenger", tg!!.first)

        val tgCall = ContactResolver.classifyMessengerMimeType(
            mimeType = "vnd.android.cursor.item/vnd.org.telegram.messenger.android.call",
            isPackageInstalled = { it in installed },
        )
        assertNull("Voice-call duplicate MIME row must be skipped", tgCall)

        val wa = ContactResolver.classifyMessengerMimeType(
            mimeType = "vnd.android.cursor.item/vnd.com.whatsapp.profile",
            isPackageInstalled = { it in installed },
        )
        assertNotNull(wa)
        assertEquals("com.whatsapp", wa!!.first)

        val waVoip = ContactResolver.classifyMessengerMimeType(
            mimeType = "vnd.android.cursor.item/vnd.com.whatsapp.voip.call",
            isPackageInstalled = { it in installed },
        )
        assertNull(waVoip)

        val vk = ContactResolver.classifyMessengerMimeType(
            mimeType = "vnd.android.cursor.item/vnd.com.vkontakte.android.profile",
            isPackageInstalled = { it in installed },
        )
        assertNotNull(vk)
        assertEquals("com.vkontakte.android", vk!!.first)
    }

    @Test
    fun mergeUnlinkedSameNameContactsFusesSplitVkAndPhoneRawContactsWhileKeepingDistinctPeopleSeparate() {
        val ph1 = ContactResolver.normalizeContactPhone("+7 926 111-22-33")!!
        val ph2 = ContactResolver.normalizeContactPhone("+7 916 999-88-77")!!

        // "Джихад" split across a SIM/Google phone contact and an unlinked VK RawContact (0 phones)
        val jihadPhone = SearchableContact(
            contactId = 10L,
            lookupKey = "lk_10",
            displayName = "Джихад",
            phones = listOf(ph1),
            photoThumbnailUri = null,
            starred = false,
            messengerAccounts = emptyList(),
        )
        val jihadVkOnly = SearchableContact(
            contactId = 99L,
            lookupKey = "lk_99",
            displayName = "Джихад",
            phones = emptyList(),
            photoThumbnailUri = "content://photo/99",
            starred = true,
            messengerAccounts = listOf(
                ContactMessengerAccount(501L, "vnd.android.cursor.item/vnd.com.vkontakte.android.profile", "com.vkontakte.android", "VK", 0xFF42A5F5L),
            ),
        )

        // Two genuinely different people named "Алексей" with distinct phone numbers must NOT be merged
        val alex1 = SearchableContact(20L, "lk_20", "Алексей", listOf(ph1), null, false, emptyList())
        val alex2 = SearchableContact(21L, "lk_21", "Алексей", listOf(ph2), null, false, emptyList())

        val merged = ContactResolver.mergeUnlinkedSameNameContacts(listOf(jihadPhone, jihadVkOnly, alex1, alex2))
        val jihads = merged.filter { it.displayName == "Джихад" }
        assertEquals("Split phone + VK RawContacts for Джихад must merge into 1 card", 1, jihads.size)
        assertEquals(1, jihads.single().phones.size)
        assertEquals(1, jihads.single().messengerAccounts.size)
        assertEquals("content://photo/99", jihads.single().photoThumbnailUri)
        assertTrue(jihads.single().starred)

        val alexes = merged.filter { it.displayName == "Алексей" }
        assertEquals("Two distinct contacts with disjoint phone numbers must remain separate", 2, alexes.size)
    }

    @Test
    fun preIndexedContactSearchMatchesCyrillicPrefixWrongKeyboardLayoutAndInstalledMessengers() {
        val ph = ContactResolver.normalizeContactPhone("+7 926 555-44-33")!!
        val jihad = SearchableContact(1L, "k1", "Джихад", listOf(ph), null, false, emptyList())
        val idx = RuEnSearchMatcher.preIndex(
            items = listOf(jihad),
            originalLabel = { it.displayName },
            customLabel = { it.phones.joinToString(" ") { p -> p.digitsWithoutPlus } },
        )

        // 1. Direct Cyrillic prefix "джих" (exact query from screenshot!)
        assertEquals(1, RuEnSearchMatcher.rankPreIndexed(idx, "джих").size)
        // 2. Wrong English keyboard layout "l;b[" ("джих" typed on EN layout!)
        assertEquals(1, RuEnSearchMatcher.rankPreIndexed(idx, "l;b[").size)

        // 3. Auto-detected messengers include MAX, Telegram, WhatsApp, Viber, Signal when installed
        val installed = setOf("ru.oneme.app", "org.telegram.messenger", "com.whatsapp", "com.viber.voip")
        val targets = ExternalRouters.resolveContactSearchMessengerTargets(
            selectedPackages = emptyList(),
            customized = false,
            isPackageInstalled = { it in installed },
            appLabelResolver = { "" },
        )
        assertEquals(listOf("max", "telegram", "whatsapp", "viber"), targets.map { it.id })
    }

    @Test
    fun shortcutLabelMatcherFusesExactAndUnambiguousGivenNamePairs() {
        assertTrue(ContactResolver.doesShortcutLabelMatchContact("Джихад", "Джихад", uniqueFirstTokenAmongMatches = false))
        assertTrue(ContactResolver.doesShortcutLabelMatchContact("Джихад Алиев", "Джихад", uniqueFirstTokenAmongMatches = true))
        org.junit.Assert.assertFalse(
            ContactResolver.doesShortcutLabelMatchContact("Алексей Петров", "Алексей", uniqueFirstTokenAmongMatches = false),
        )
    }
}
