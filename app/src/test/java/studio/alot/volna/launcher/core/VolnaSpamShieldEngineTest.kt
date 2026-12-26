package studio.alot.volna.launcher.core

import android.app.Notification
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VolnaSpamShieldEngineTest {

    private fun notif(
        key: String,
        pkg: String,
        title: String,
        text: String,
        channelId: String = "general_push",
        channelName: String = "Уведомления",
        category: String = "",
        isConversation: Boolean = false,
        isOngoing: Boolean = false,
        hasInlineReply: Boolean = false,
        postTimeMs: Long = 1_766_740_000_000L,
    ): InlineNotificationItem {
        val actions: List<InlineNotificationAction> = emptyList()
        return InlineNotificationItem(
            key = key,
            packageName = pkg,
            title = title,
            text = text,
            postTimeMs = postTimeMs,
            contentIntent = null,
            actions = actions,
            channelId = channelId,
            channelName = channelName,
            category = category,
            isConversation = isConversation,
            isOngoing = isOngoing,
        )
    }

    @Test
    fun `catches all 4 Wildberries dark-pattern marketing pushes from screenshot on Day 1`() {
        val wbPkg = "com.wildberries.ru"
        val pushes = listOf(
            notif(
                key = "wb1",
                pkg = wbPkg,
                title = "Специально для вас 🤗",
                text = "Из миллионов товаров выбрали те, которые могут вам особенно понравиться. Посмотреть →",
                postTimeMs = 4000L,
            ),
            notif(
                key = "wb2",
                pkg = wbPkg,
                title = "Корзина наполнится 🛒",
                text = "Столько нужного в одной подборке, что остановиться сложно →",
                postTimeMs = 3000L,
            ),
            notif(
                key = "wb3",
                pkg = wbPkg,
                title = "Их особенно хвалят 💬",
                text = "Собрали в одном разделе товары, которыми остались довольны миллионы покупателей →",
                postTimeMs = 2000L,
            ),
            notif(
                key = "wb4",
                pkg = wbPkg,
                title = "(1) пропущенный 📞",
                text = "Желанные товары по выгодным ценам ждут вас. Заглянуть на шопинг →",
                postTimeMs = 1000L,
            ),
        )

        val state = WaveLauncherState()
        val partitioned = VolnaSpamShieldEngine.partition(mapOf(wbPkg to pushes), state)

        assertEquals(0, partitioned.totalVisibleCount)
        assertEquals(4, partitioned.totalSpamCount)
        assertTrue(wbPkg in partitioned.pureSpamPackages)

        val fakeCallEval = partitioned.allSpamItems.first { it.item.key == "wb4" }.evaluation
        assertEquals(VolnaSpamKind.CLICKBAIT_SPOOF, fakeCallEval.kind)
        assertTrue(fakeCallEval.score >= 80)

        val softHookEval = partitioned.allSpamItems.first { it.item.key == "wb1" }.evaluation
        assertEquals(VolnaSpamKind.PROMO_DEALS, softHookEval.kind)
        assertTrue(softHookEval.isSpam)
    }

    @Test
    fun `iron transactional immunity protects pickup codes, orders, banking OTPs, and personal accounts on same channel`() {
        val wbPkg = "com.wildberries.ru"
        val items = mapOf(
            wbPkg to listOf(
                notif(
                    key = "wb_spam",
                    pkg = wbPkg,
                    title = "Специально для вас 🤗",
                    text = "Из миллионов товаров выбрали те, которые могут вам особенно понравиться. Посмотреть →",
                ),
                notif(
                    key = "wb_pvz",
                    pkg = wbPkg,
                    title = "Заказ доставлен в пункт выдачи",
                    text = "Готов к выдаче на ул. Ленина 14. Код получения 4821, срок хранения до 30 декабря",
                ),
            ),
            "ru.sberbankmobile" to listOf(
                notif(
                    key = "sber_tx",
                    pkg = "ru.sberbankmobile",
                    title = "Покупка 1 450 ₽",
                    text = "Оплата в Магнит. Баланс 24 810 ₽. Никому не сообщайте код 8392",
                ),
                notif(
                    key = "sber_promo",
                    pkg = "ru.sberbankmobile",
                    title = "Кэшбэк до 1500 ₽ 🔥",
                    text = "Специально для вас подобрали партнёров месяца. Посмотреть →",
                ),
            ),
            "ru.rt.lk" to listOf(
                notif(
                    key = "rt_acc",
                    pkg = "ru.rt.lk",
                    title = "Ростелеком",
                    text = "ЛС 6419555: На лицевой счет зачислен платеж 750 ₽",
                ),
            ),
        )

        val partitioned = VolnaSpamShieldEngine.partition(items, WaveLauncherState())

        // WB pickup order, Sber real payment, and Rostelecom personal account MUST stay visible on Home
        assertEquals(listOf("wb_pvz"), partitioned.visibleByPkg[wbPkg]?.map { it.key })
        assertEquals(listOf("sber_tx"), partitioned.visibleByPkg["ru.sberbankmobile"]?.map { it.key })
        assertEquals(listOf("rt_acc"), partitioned.visibleByPkg["ru.rt.lk"]?.map { it.key })

        // Meanwhile WB marketing push and Sber promo cashback bait fold into Spam Capsule
        assertEquals(setOf("wb_spam", "sber_promo"), partitioned.allSpamItems.map { it.item.key }.toSet())
        assertFalse(wbPkg in partitioned.pureSpamPackages)
    }

    @Test
    fun `closing read transactional cards with X never poisons online learner weights`() {
        val bankTx = notif(
            key = "tx1",
            pkg = "ru.tbank.android",
            title = "Перевод 3 500 ₽",
            text = "Пополнение счета. Доступно 18 200 ₽",
        )
        var state = WaveLauncherState()
        repeat(8) {
            state = VolnaSpamShieldEngine.applyDismissFeedback(state, bankTx)
        }
        assertTrue(state.spamLearner.channelStats.isEmpty())
        assertTrue(state.spamLearner.tokenWeights.isEmpty())
        assertFalse(VolnaSpamShieldEngine.evaluate(bankTx, state).isSpam)
    }

    @Test
    fun `online learner adapts from promo X dismissals, triggers 3x prompt, and rehabilitates 3x faster on open`() {
        val borderlinePromo = notif(
            key = "p1",
            pkg = "ru.ozon.app.android",
            title = "Новинки сезона ✨",
            text = "Загляните в свежий каталог электроники и дома",
            channelId = "catalog_news",
            channelName = "Рекомендации",
        )
        var state = WaveLauncherState()
        val initial = VolnaSpamShieldEngine.evaluate(borderlinePromo, state)
        assertFalse("Starts visible before user dismissals (score=${initial.score})", initial.isSpam)

        // User dismisses 3 times via × without opening
        repeat(3) {
            state = VolnaSpamShieldEngine.applyDismissFeedback(state, borderlinePromo)
        }
        val afterDismisses = VolnaSpamShieldEngine.evaluate(borderlinePromo, state)
        assertTrue("Folds into spam after 3 dismissals (score=${afterDismisses.score})", afterDismisses.isSpam)

        val partWithPrompt = VolnaSpamShieldEngine.partition(mapOf(borderlinePromo.packageName to listOf(borderlinePromo)), state)
        assertNotNull(partWithPrompt.autoPromptCandidate)
        assertEquals("ru.ozon.app.android", partWithPrompt.autoPromptCandidate?.packageName)

        // User opens 2 notifications from this channel -> immediate rehabilitation back onto Home!
        repeat(2) {
            state = VolnaSpamShieldEngine.applyPositiveOpenFeedback(state, borderlinePromo)
        }
        val rehabilitated = VolnaSpamShieldEngine.evaluate(borderlinePromo, state)
        assertFalse("Rehabilitated after user opens (score=${rehabilitated.score})", rehabilitated.isSpam)
        val partAfterOpen = VolnaSpamShieldEngine.partition(mapOf(borderlinePromo.packageName to listOf(borderlinePromo)), state)
        assertNull(partAfterOpen.autoPromptCandidate)
    }

    @Test
    fun `two-way type and app rules pull out and push back cleanly without losing order immunity`() {
        val wbPkg = "com.wildberries.ru"
        val promo = notif(
            key = "wb_promo",
            pkg = wbPkg,
            title = "Специально для вас 🤗",
            text = "Из миллионов товаров выбрали те, которые могут вам особенно понравиться. Посмотреть →",
        )
        val fakeCall = notif(
            key = "wb_spoof",
            pkg = wbPkg,
            title = "(1) пропущенный 📞",
            text = "Желанные товары по выгодным ценам ждут вас. Заглянуть на шопинг →",
        )
        val order = notif(
            key = "wb_order",
            pkg = wbPkg,
            title = "Заказ № 9841205 доставлен",
            text = "Ожидает в ПВЗ, код получения 7712",
        )
        val raw = mapOf(wbPkg to listOf(promo, fakeCall, order))

        // 1. Pull ONLY "Акции и подборки" (PROMO_DEALS) out onto Home: promo + order visible, fake-call spoof stays in spam!
        var state = VolnaSpamShieldEngine.applyAllowTypeOnScreen(WaveLauncherState(), wbPkg, VolnaSpamKind.PROMO_DEALS, promo)
        var p = VolnaSpamShieldEngine.partition(raw, state)
        assertEquals(setOf("wb_promo", "wb_order"), p.visibleByPkg[wbPkg]?.map { it.key }?.toSet())
        assertEquals(listOf("wb_spoof"), p.allSpamItems.map { it.item.key })

        // 2. Push "Акции и подборки" BACK into spam: promo returns to spam, order STILL protected on Home!
        state = VolnaSpamShieldEngine.applyPushTypeToSpam(state, wbPkg, VolnaSpamKind.PROMO_DEALS, promo)
        p = VolnaSpamShieldEngine.partition(raw, state)
        assertEquals(listOf("wb_order"), p.visibleByPkg[wbPkg]?.map { it.key })
        assertEquals(setOf("wb_promo", "wb_spoof"), p.allSpamItems.map { it.item.key }.toSet())

        // 3. Pull ENTIRE app out onto Home (ALLOW_ALL): all 3 visible!
        state = VolnaSpamShieldEngine.applyAppModeChange(state, wbPkg, AppSpamFilterMode.ALLOW_ALL)
        p = VolnaSpamShieldEngine.partition(raw, state)
        assertEquals(3, p.visibleByPkg[wbPkg]?.size)
        assertEquals(0, p.totalSpamCount)

        // 4. Push ENTIRE app into spam (SPAM_ALL): all non-call items fold into Spam Capsule!
        state = VolnaSpamShieldEngine.applyAppModeChange(state, wbPkg, AppSpamFilterMode.SPAM_ALL)
        p = VolnaSpamShieldEngine.partition(raw, state)
        assertEquals(0, p.totalVisibleCount)
        assertEquals(3, p.totalSpamCount)
        assertTrue(wbPkg in p.pureSpamPackages)

        // Active incoming call / alarm NEVER hides even under SPAM_ALL
        val alarm = notif(
            key = "wb_alarm",
            pkg = wbPkg,
            title = "Будильник",
            text = "07:30",
            category = Notification.CATEGORY_ALARM,
        )
        val pWithAlarm = VolnaSpamShieldEngine.partition(mapOf(wbPkg to listOf(promo, alarm)), state)
        assertEquals(listOf("wb_alarm"), pWithAlarm.visibleByPkg[wbPkg]?.map { it.key })
    }

    @Test
    fun `orphan Android group summary count remnant folds into spam when all child cards were spam`() {
        val wbPkg = "com.wildberries.ru"
        val items = listOf(
            notif(
                key = "wb_promo_1",
                pkg = wbPkg,
                title = "Корзина наполнится 🛒",
                text = "Столько нужного в одной подборке, что остановиться сложно →",
            ),
            notif(
                key = "wb_summary",
                pkg = wbPkg,
                title = "9 новых уведомлений",
                text = "",
            ),
        )
        val partitioned = VolnaSpamShieldEngine.partition(mapOf(wbPkg to items), WaveLauncherState())
        assertEquals(0, partitioned.totalVisibleCount)
        assertEquals(2, partitioned.totalSpamCount)
        assertTrue(wbPkg in partitioned.pureSpamPackages)
    }

    @Test
    fun `WaveLauncherState JSON serialization round-trip preserves all spam rules and online learner weights`() {
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val promo = notif(
            key = "wb1",
            pkg = "com.wildberries.ru",
            title = "Специально для вас 🤗",
            text = "Из миллионов товаров выбрали лучшие. Посмотреть →",
        )
        var st = WaveLauncherState()
        st = VolnaSpamShieldEngine.applyDismissFeedback(st, promo)
        st = VolnaSpamShieldEngine.applyAllowTypeOnScreen(st, "ru.kinopoisk", VolnaSpamKind.PROMO_DEALS)
        st = VolnaSpamShieldEngine.applyAppModeChange(st, "com.spam.game", AppSpamFilterMode.SPAM_ALL)

        val encoded = json.encodeToString(WaveLauncherState.serializer(), st)
        assertTrue(encoded.contains("SPAM_ALL"))
        assertTrue(encoded.contains("KIND:PROMO_DEALS"))

        val decoded = json.decodeFromString(WaveLauncherState.serializer(), encoded)
        assertEquals(AppSpamFilterMode.SPAM_ALL, decoded.appSpamFilterModes["com.spam.game"])
        assertTrue("ru.kinopoisk|KIND:PROMO_DEALS" in decoded.allowedSpamTypeRules)
        assertEquals(st.spamLearner.tokenWeights, decoded.spamLearner.tokenWeights)
    }

    @Test
    fun `all compiled regexes succeed and zero Android ICU incompatible inline U flags exist in main sources`() {
        val compiled = VolnaSpamShieldEngine.allCompiledRegexes()
        assertTrue(compiled.isNotEmpty())
        compiled.forEachIndexed { idx, rx ->
            assertNotNull("Compiled regex #$idx must not be null", rx)
        }

        // Guard every .kt source file under app/src/main/java against OpenJDK-only (?...U...) inline flags
        // that throw PatternSyntaxException on Android's ICU regex engine!
        val candidates = listOf(
            java.io.File("src/main/java"),
            java.io.File("app/src/main/java"),
        )
        val srcRoot = candidates.firstOrNull { it.isDirectory }
        assertNotNull("Expected to locate main Kotlin source directory", srcRoot)
        val forbiddenInlineFlag = Regex("""\(\?[a-zA-Z-]*U[a-zA-Z-]*\)""")
        srcRoot!!.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .forEach { ktFile ->
                val content = ktFile.readText()
                assertFalse(
                    "Android ICU-incompatible inline regex flag (?...U...) found in ${ktFile.path}",
                    forbiddenInlineFlag.containsMatchIn(content),
                )
            }
    }
}
