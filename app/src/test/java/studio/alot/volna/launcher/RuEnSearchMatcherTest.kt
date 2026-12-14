package studio.alot.volna.launcher

import studio.alot.volna.launcher.core.MatchLayer
import studio.alot.volna.launcher.core.RuEnSearchMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RuEnSearchMatcherTest {

    private data class FakeApp(val label: String, val pkg: String, val alias: String? = null)

    private val catalog = listOf(
        FakeApp("Telegram", "org.telegram.messenger"),
        FakeApp("GitHub", "com.github.android"),
        FakeApp("Firefox", "org.mozilla.firefox"),
        FakeApp("WhatsApp", "com.whatsapp"),
        FakeApp("MAX", "ru.oneme.app"),
        FakeApp("YouTube", "com.google.android.youtube"),
        FakeApp("DeepSeek", "com.deepseek.chat"),
        FakeApp("Gemini", "com.google.android.apps.bard"),
        FakeApp("Chrome", "com.android.chrome"),
        FakeApp("Настройки", "com.android.settings", alias = "Система"),
    )

    private fun topMatch(query: String): String? =
        RuEnSearchMatcher.rankItems(
            items = catalog,
            query = query,
            originalLabel = { it.label },
            customLabel = { it.alias },
            packageName = { it.pkg },
        ).firstOrNull()?.item?.label

    @Test
    fun matchesRussianPhoneticLoanwordsOutOfTheBox() {
        assertEquals("Telegram", topMatch("телеграм"))
        assertEquals("GitHub", topMatch("гитхаб"))
        assertEquals("GitHub", topMatch("гит"))
        assertEquals("Firefox", topMatch("фаерфокс"))
        assertEquals("Firefox", topMatch("файрфокс"))
        assertEquals("Firefox", topMatch("фаер"))
        assertEquals("WhatsApp", topMatch("ватсап"))
        assertEquals("WhatsApp", topMatch("вотсап"))
        assertEquals("MAX", topMatch("макс"))
        assertEquals("YouTube", topMatch("ютуб"))
        assertEquals("DeepSeek", topMatch("дипсик"))
    }

    @Test
    fun fixesWrongKeyboardLayoutBothDirections() {
        // "ntktuhfv" typed on QWERTY instead of "телеграм" or "telegram"
        assertEquals("Telegram", topMatch("ntktuhfv"))
        // "сркщьу" typed on ЙЦУКЕН instead of "chrome"
        assertEquals("Chrome", topMatch("сркщьу"))
        // "yfcnjqrb" / "yfcnhjqrb" typed on QWERTY instead of "настройки"
        assertEquals("Настройки", topMatch("yfcnhjqrb"))

        val match = RuEnSearchMatcher.scoreCandidate("сркщьу", "Chrome")
        assertNotNull(match)
        assertEquals(MatchLayer.LAYOUT_SWAP, match?.second)
    }

    @Test
    fun matchesBothCustomRenamedAliasAndOriginalName() {
        // Custom alias "Система" AND original name "Настройки" must both find com.android.settings
        assertEquals("Настройки", topMatch("система"))
        assertEquals("Настройки", topMatch("настройки"))
        // Custom alias gets priority bonus over generic match
        val customScore = RuEnSearchMatcher.scoreCandidate("система", "Настройки", customLabel = "Система")!!.first
        val plainScore = RuEnSearchMatcher.scoreCandidate("настройки", "Настройки", customLabel = "Система")!!.first
        assertTrue(customScore >= plainScore)
    }

    @Test
    fun evaluatesInlineMathWithoutConfusingPhonesOrStickyPins() {
        assertEquals("174", RuEnSearchMatcher.evaluateInlineMath("(1450 * 12) / 100"))
        assertEquals("42", RuEnSearchMatcher.evaluateInlineMath("6 * 7"))
        // Phone numbers and sticky pins must NEVER be evaluated as inline math
        assertNull(RuEnSearchMatcher.evaluateInlineMath("8 (999) 123-45-67"))
        assertNull(RuEnSearchMatcher.evaluateInlineMath("+79991234567"))
        assertNull(RuEnSearchMatcher.evaluateInlineMath("999-123-45-67"))
        assertNull(RuEnSearchMatcher.evaluateInlineMath("+ код домофона 4812#"))
        assertNull(RuEnSearchMatcher.evaluateInlineMath(". купить фильтр"))
    }

    @Test
    fun parsesStickyNoteCommandsCleanly() {
        val dotPin = RuEnSearchMatcher.parseStickyNoteCommand(". купить фильтр")
        assertNotNull(dotPin)
        assertEquals('.', dotPin?.prefix)
        assertEquals("купить фильтр", dotPin?.text)

        val plusPin = RuEnSearchMatcher.parseStickyNoteCommand("+ код домофона 4812#")
        assertNotNull(plusPin)
        assertEquals('+', plusPin?.prefix)
        assertEquals("код домофона 4812#", plusPin?.text)

        // Must not trigger on +7 phone numbers or bare prefixes
        assertNull(RuEnSearchMatcher.parseStickyNoteCommand("+79991234567"))
        assertNull(RuEnSearchMatcher.parseStickyNoteCommand(". "))
        assertNull(RuEnSearchMatcher.parseStickyNoteCommand("+"))
    }

    @Test
    fun normalizesRussianAndInternationalPhoneNumbers() {
        val ru8 = RuEnSearchMatcher.parsePhoneNumber("8 (999) 123-45-67")
        assertNotNull(ru8)
        assertEquals("+79991234567", ru8?.e164)
        assertEquals("79991234567", ru8?.digitsWithoutPlus)
        assertEquals("+7 (999) 123-45-67", ru8?.displayFormatted)

        val ruPlus7 = RuEnSearchMatcher.parsePhoneNumber("+79991234567")
        assertNotNull(ruPlus7)
        assertEquals("+79991234567", ruPlus7?.e164)
        assertEquals("79991234567", ruPlus7?.digitsWithoutPlus)

        val ru10 = RuEnSearchMatcher.parsePhoneNumber("999-123-45-67")
        assertNotNull(ru10)
        assertEquals("+79991234567", ru10?.e164)
        assertEquals("79991234567", ru10?.digitsWithoutPlus)

        val intl = RuEnSearchMatcher.parsePhoneNumber("+375 29 123-45-67")
        assertNotNull(intl)
        assertEquals("+375291234567", intl?.e164)
        assertEquals("375291234567", intl?.digitsWithoutPlus)

        // Clipboard embedded extraction
        val embedded = RuEnSearchMatcher.extractPhoneFromClipboard("Курьер приедет в 19:00, тел: 8 (999) 123-45-67")
        assertNotNull(embedded)
        assertEquals("+79991234567", embedded?.e164)

        // Non-phones rejected
        assertNull(RuEnSearchMatcher.parsePhoneNumber("(1450 * 12) / 100"))
        assertNull(RuEnSearchMatcher.parsePhoneNumber("100000 - 25000"))
        assertNull(RuEnSearchMatcher.extractPhoneFromClipboard("https://example.com/item/12345678901"))
    }
}
