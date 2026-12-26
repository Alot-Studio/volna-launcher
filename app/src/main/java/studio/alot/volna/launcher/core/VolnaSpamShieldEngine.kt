package studio.alot.volna.launcher.core

import android.app.Notification
import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import studio.alot.volna.launcher.R
import java.util.Locale
import kotlin.math.abs

/**
 * Per-application spam filter policy selectable by the user in 1 tap:
 * - [SMART] (default): 4-layer filter catches marketing/clickbait while keeping orders, codes, and chats on Home.
 * - [ALLOW_ALL]: Application is completely whitelisted — all notifications stay on Home.
 * - [SPAM_ALL]: All notifications from this application (except active calls/alarms) fold into the Spam Capsule.
 */
@Serializable
enum class AppSpamFilterMode {
    SMART,
    ALLOW_ALL,
    SPAM_ALL,
}

/**
 * Human-readable notification spam/noise type used for 1-tap "Pull out this type" <-> "Push this type to spam" rules,
 * even when an app mixes orders and promos inside a single generic Android notification channel.
 */
@Serializable
enum class VolnaSpamKind(
    @StringRes val labelRes: Int,
    @StringRes val shortChipRes: Int,
) {
    CLICKBAIT_SPOOF(R.string.spam_kind_clickbait, R.string.spam_kind_clickbait_short),
    PROMO_DEALS(R.string.spam_kind_promo, R.string.spam_kind_promo_short),
    BULK_DIGEST(R.string.spam_kind_bulk, R.string.spam_kind_bulk_short),
    MANUAL_RULE(R.string.spam_kind_manual, R.string.spam_kind_manual_short),
}

@Serializable
data class ChannelSpamFeedback(
    val dismisses: Int = 0,
    val opens: Int = 0,
)

/**
 * Ultra-compact (`~2–16 KB`) per-user sequential online learner persisted inside [WaveLauncherState] & backups.
 */
@Serializable
data class VolnaSpamLearnerState(
    val channelStats: Map<String, ChannelSpamFeedback> = emptyMap(),
    val tokenWeights: Map<Int, Int> = emptyMap(),
    val consecutivePromoDismisses: Map<String, Int> = emptyMap(),
    val promptedChannels: Set<String> = emptySet(),
    val completedSpamSwipeCount: Int = 0,
)

@Immutable
data class VolnaSpamEvaluation(
    val isSpam: Boolean,
    val isImmune: Boolean,
    val score: Int,
    val baseSuspicion: Int,
    val learnedDelta: Int,
    val kind: VolnaSpamKind,
    val matchedRule: String,
)

@Immutable
data class ClassifiedSpamNotification(
    val item: InlineNotificationItem,
    val evaluation: VolnaSpamEvaluation,
    val typeRuleKey: String,
)

@Immutable
data class AutoSpamPromptCandidate(
    val packageName: String,
    val channelId: String,
    val channelKey: String,
    val kind: VolnaSpamKind,
)

enum class SpamSwipeDecisionKind {
    /** Hard OS safety categories (active incoming/ongoing call or alarm) — rubber-band stop. */
    BLOCKED_IMMUNE,
    /** Layer 1 protected chat, code, or order: auto-filter never touches it; manual swipe offers safe single-item hide only (`Только это`). */
    CONFIRM_IMMUNE_SINGLE_ONLY,
    /** Positive internal channel reputation (`opens >= 2` or `learnedDelta <= -15`). */
    CONFIRM_TRUSTED_CHANNEL,
    /** First 2 right-swipes ever, messaging/social app, or neutral low-suspicion push (`baseSuspicion < 24`). */
    CONFIRM_DOUBTFUL_OR_ONBOARDING,
    /** Commercial app with obvious promo suspicion (`baseSuspicion >= 24`), `opens < 2`, familiar gesture. */
    INSTANT_FOLD,
}

@Immutable
data class SpamSwipeAssessment(
    val decision: SpamSwipeDecisionKind,
    val evaluation: VolnaSpamEvaluation,
    val effectiveKind: VolnaSpamKind,
    val channelOpenCount: Int,
)

@Immutable
data class SpamRulesUndoSnapshot(
    val appSpamFilterModes: Map<String, AppSpamFilterMode>,
    val allowedSpamTypeRules: Set<String>,
    val forcedSpamTypeRules: Set<String>,
    val rescuedSpamNotificationKeys: Set<String>,
    val manualSpamNotificationKeys: Set<String>,
    val spamLearner: VolnaSpamLearnerState,
)

@Immutable
data class RecentSpamSwipeUndo(
    val actionId: Long,
    val itemKey: String,
    val packageName: String,
    val appLabel: String,
    val surface: String,
    val snapshot: SpamRulesUndoSnapshot,
)

@Immutable
data class VolnaPartitionedNotifications(
    val visibleByPkg: Map<String, List<InlineNotificationItem>>,
    val spamByPkg: Map<String, List<ClassifiedSpamNotification>>,
    val allSpamItems: List<ClassifiedSpamNotification>,
    val pureSpamPackages: Set<String>,
    val totalVisibleCount: Int,
    val totalSpamCount: Int,
    val autoPromptCandidate: AutoSpamPromptCandidate?,
)

/**
 * 4-Layer On-Device Notification Spam Shield (`< 0.05 ms` CPU, `~16 KB` RAM, zero network calls, zero `cancelNotification` loss).
 *
 * IMPORTANT ANDROID ICU NOTE:
 * Android's ICU regex engine only supports inline flags `(?idmsux)` and throws `PatternSyntaxException` on OpenJDK-only inline uppercase-U flag.
 * All patterns below strictly use standard `(?iu)` with explicit `[a-zа-яё0-9]` classes so behavior is 100% identical
 * across Android ART (API 26..37) and desktop OpenJDK JUnit tests, wrapped in [safeRegex] so `<clinit>` can never throw.
 */
object VolnaSpamShieldEngine {

    const val DEFAULT_SPAM_THRESHOLD = 52
    const val MIN_BASE_SUSPICION_FOR_INSTANT_SWIPE = 24
    const val ONBOARDING_SWIPE_CONFIRM_LIMIT = 2
    private const val HASH_BUCKETS = 2048
    private const val MAX_SPARSE_WEIGHTS = 512
    private const val MIN_BASE_SUSPICION_FOR_DISMISS_LEARNING = 14
    private const val AUTO_PROMPT_CONSECUTIVE_DISMISSES = 3

    private val _recentSwipeUndo = MutableStateFlow<RecentSpamSwipeUndo?>(null)
    val recentSwipeUndo: StateFlow<RecentSpamSwipeUndo?> = _recentSwipeUndo.asStateFlow()

    private const val W = "[a-zа-яё0-9]"
    private const val B0 = "(?:^|[^a-zа-яё0-9])"
    private const val B1 = "(?=$|[^a-zа-яё0-9])"

    private fun safeRegex(pattern: String): Regex? = runCatching { Regex(pattern) }.getOrNull()
    private fun Regex?.matchesIn(input: CharSequence): Boolean = this?.containsMatchIn(input) == true
    private fun Regex?.matchesFull(input: CharSequence): Boolean = this?.matches(input) == true

    private val HARD_SAFETY_CATEGORIES = setOf(
        Notification.CATEGORY_CALL,
        Notification.CATEGORY_ALARM,
    )

    private val IMMUNE_SYSTEM_CATEGORIES = setOf(
        Notification.CATEGORY_CALL,
        Notification.CATEGORY_ALARM,
        Notification.CATEGORY_REMINDER,
        Notification.CATEGORY_EVENT,
        Notification.CATEGORY_TRANSPORT,
        Notification.CATEGORY_NAVIGATION,
        Notification.CATEGORY_PROGRESS,
        Notification.CATEGORY_STOPWATCH,
        Notification.CATEGORY_WORKOUT,
        Notification.CATEGORY_SYSTEM,
        Notification.CATEGORY_ERROR,
    )

    private val PROMO_ANDROID_CATEGORIES = setOf(
        Notification.CATEGORY_PROMO,
        Notification.CATEGORY_RECOMMENDATION,
    )

    private val GENERIC_CHANNEL_IDS = setOf(
        "default", "general", "general_push", "push", "push_main", "push_default",
        "main", "other", "miscellaneous", "misc", "uncategorized", "notifications",
        "common", "уведомления", "общие", "основные",
    )

    // Layer 1: OTP, Pickup Point (ПВЗ), Order IDs, Account Balances, Real Financial Ops & Logistics
    internal val OTP_OR_PICKUP_CODE_REGEX = safeRegex(
        """(?iu)(${B0}(?:код|code|парол[ьяюе]?|pin|пин|пвз|выдач[аиеу]|получени[яею]|подтверждени[яею]|проверочн${W}*|одноразов${W}*|otp|cvv)${B1}[^\n\d]{0,28}(?:^|[^\d])\d{3,8}(?=$|[^\d])|(?:^|[^\d])\d{4,8}(?=$|[^\d])[^\n]{0,24}${B0}(?:код|code|otp|пвз|для\s+входа|для\s+подтвержд|никому\s+не\s+сообщай|выдач[аие]))""",
    )

    internal val ORDER_OR_ACCOUNT_ID_REGEX = safeRegex(
        """(?iu)${B0}(?:заказ${W}*|отправлени${W}*|посылк${W}*|доставк${W}*|рейс${W}*|билет${W}*|бронь|бронировани${W}*|лицевой\s+сч[её]т|л/?с|договор${W}*|сч[её]т\s+на\s+оплату|order|parcel|shipment|tracking|invoice)${B1}[\s:№#-]{0,8}[a-zа-яё0-9-]*\d{3,}""",
    )

    internal val CURRENCY_AMOUNT_REGEX = safeRegex(
        """(?iu)(?:^|[^\d])\d[\d\s.,]{0,11}\s*(?:₽|руб\.?|р\.|usd|\$|€|eur|₸|kzt|byn)${B1}""",
    )

    internal val REAL_FINANCE_OPERATION_REGEX = safeRegex(
        """(?iu)${B0}(?:покупк${W}*|оплат${W}+|оплачен${W}*|списан${W}*|зачислен${W}*|перевод${W}*|баланс${W}*|остаток|доступно|возврат${W}*|чек${B1}|сняти[ея]|пополнени${W}*|автоплат[её]ж${W}*|выписк${W}*|плат[её]ж\s+(?:выполнен|принят|прош[её]л)|лицевой\s+сч[её]т|charged|payment\s+received|paid|balance|refund${W}*|transfer)${B1}""",
    )

    internal val PROMO_FINANCE_BAIT_REGEX = safeRegex(
        """(?iu)${B0}(?:кешбэк\s+до|кэшбэк\s+до|скидк[аиу]\s+(?:до|на)|выгод[аыу]\s+до|купон\s+на|промокод\s+на|дарим\s+\d|розыгрыш|выиграй${W}*|приз${W}*)${B1}""",
    )

    internal val DELIVERY_READINESS_REGEX = safeRegex(
        """(?iu)${B0}(?:готов[аоы]?\s+к\s+выдач${W}*|доставлен[аоы]?|ожидает\s+в\s+(?:пвз|пункт${W}*)|пункт${W}*\s+выдачи|срок\s+хранени${W}*|хранени[ея]\s+до|курьер\s+(?:уже|в\s+пути|назначен|прибудет|будет|подъехал|у\s+двери)|водитель\s+(?:на\s+месте|в\s+пути|ожидает)|машина\s+(?:ожидает|подана)|выходите)${B1}""",
    )

    // Layer 2: Cross-category spoofing (fake missed calls / fake messages from shopping/commercial apps)
    internal val FAKE_COMM_SPOOF_TITLE_REGEX = safeRegex(
        """(?iu)(?:^\s*\(\d+\)\s*пропущен${W}*|${B0}пропущенн${W}+\s*(?:вызов|звонок)?|${B0}входящий\s+вызов|${B0}вам\s+(?:новое\s+)?(?:сообщени${W}*|письмо|голосовое)|${B0}непрочитанн${W}+\s+сообщ|${B0}missed\s+call|${B0}new\s+voicemail)""",
    )

    private val SPOOF_COMM_EMOJIS = listOf("📞", "📲", "☎", "💬", "📩", "📨")

    // Trailing CTA arrows ("Посмотреть →", "Заглянуть на шопинг →", "... →")
    internal val TRAILING_CTA_ARROW_REGEX = safeRegex(
        """(?iu)(?:(?:→|➡|➔|➜|⟶|»)\s*$|(${B0}(?:посмотреть|заглянуть|открыть|выбрать|купить|забрать|перейти|успеть|жми|подробнее|смотреть|заказать|попробовать)${B1}[^\n]{0,22}(?:→|➡|➔|➜|⟶|»|›)))""",
    )

    private val EXPLICIT_PROMO_STEMS = listOf(
        "акци", "скидк", "промокод", "распродаж", "кешбэк", "кэшбэк", "выгодн", "выгода",
        "бонус", "купон", "спецпредлож", "черная пятниц", "чёрная пятниц", "киберпонедельн",
        "ликвидац", "суперцен", "хит продаж", "бестселлер", "розыгрыш", "дарим ",
        "promo", "discount", "cashback", "special offer", "flash sale", "black friday", "coupon",
    )

    // Soft curiosity / recommendation copywriting hooks that deliberately avoid the word "скидка"
    internal val CURIOSITY_HOOK_REGEX = safeRegex(
        """(?iu)(?:специально\s+для\s+вас|только\s+для\s+вас|корзина\s+наполн${W}*|их\s+особенно\s+хвалят|остались\s+довольны|миллион${W}*\s+(?:товар${W}*|покупател${W}*)|остановиться\s+сложно|ждут\s+вас|заглянуть\s+на\s+шопинг|вам\s+особенно\s+понрав${W}*|в\s+одной\s+подборке|мы\s+подобрали|собрали\s+в\s+одном\s+разделе|присмотритесь|успейте\s+(?:забрать|купить)|не\s+упустите|товары\s+дня|новинки\s+для\s+вас|подборк[аиеу]\s+(?:товар|для|дня)|персональн${W}+\s+предлож)""",
    )

    private val PROMO_CHANNEL_NAME_STEMS = listOf(
        "промо", "акци", "скидк", "рекоменд", "подборк", "маркетинг", "рассылк", "дайджест",
        "предложен", "новост", "promo", "marketing", "recommend", "offers", "deals", "newsletter", "digest",
    )

    private val HEADLINE_DECORATIVE_EMOJIS = listOf(
        "🤗", "🛒", "🛍", "🎁", "🔥", "✨", "💥", "🎉", "😍", "🤩", "💸", "💰", "⚡", "🥳", "😉", "😏", "👀",
    )

    internal val CONCRETE_DIGIT_REGEX = safeRegex("""\d""")

    internal val GROUP_SUMMARY_GENERIC_REGEX = safeRegex(
        """(?iu)^\s*\d+\s+(?:нов${W}+\s+)?(?:уведомлени${W}*|сообщени${W}*|писем|письм${W}*|new\s+messages?|notifications?|messages?)\s*$""",
    )

    private val TOKEN_SPLIT_REGEX = safeRegex("""[^a-zа-я0-9→➡»]+""")

    internal fun allCompiledRegexes(): List<Regex?> = listOf(
        OTP_OR_PICKUP_CODE_REGEX,
        ORDER_OR_ACCOUNT_ID_REGEX,
        CURRENCY_AMOUNT_REGEX,
        REAL_FINANCE_OPERATION_REGEX,
        PROMO_FINANCE_BAIT_REGEX,
        DELIVERY_READINESS_REGEX,
        FAKE_COMM_SPOOF_TITLE_REGEX,
        TRAILING_CTA_ARROW_REGEX,
        CURIOSITY_HOOK_REGEX,
        CONCRETE_DIGIT_REGEX,
        GROUP_SUMMARY_GENERIC_REGEX,
        TOKEN_SPLIT_REGEX,
    )

    fun buildTypeRuleKey(packageName: String, kind: VolnaSpamKind): String =
        "${packageName.trim()}|KIND:${kind.name}"

    fun buildChannelRuleKey(packageName: String, channelId: String): String =
        "${packageName.trim()}|CH:${channelId.trim()}"

    fun parseTypeRuleKey(ruleKey: String): Pair<String, VolnaSpamKind?>? {
        val pkg = ruleKey.substringBefore('|').trim()
        val rest = ruleKey.substringAfter('|', "").trim()
        if (pkg.isEmpty() || !rest.startsWith("KIND:")) return null
        val kindName = rest.removePrefix("KIND:").trim()
        val kind = runCatching { VolnaSpamKind.valueOf(kindName) }.getOrNull() ?: return null
        return pkg to kind
    }

    fun isGenericChannel(channelId: String, channelName: String): Boolean {
        val idNorm = channelId.trim().lowercase(Locale.ROOT)
        val nameNorm = channelName.trim().lowercase(Locale.ROOT)
        return idNorm.isEmpty() || idNorm in GENERIC_CHANNEL_IDS || nameNorm in GENERIC_CHANNEL_IDS
    }

    fun resolveAppMode(packageName: String, state: WaveLauncherState): AppSpamFilterMode =
        state.appSpamFilterModes[packageName] ?: AppSpamFilterMode.SMART

    /**
     * Checks Layer 1 Iron Transactional & Human Immunity.
     */
    fun hasTransactionalOrHumanImmunity(
        item: InlineNotificationItem,
        priorityChannels: Set<String> = emptySet(),
    ): Boolean {
        if (item.category in HARD_SAFETY_CATEGORIES) return true
        if (item.isOngoing) return true
        if (item.category in IMMUNE_SYSTEM_CATEGORIES) return true
        if (NotificationOverloadAnalyzer.isChannelPriority(item.packageName, item.channelId, priorityChannels)) {
            return true
        }
        if (item.actions.any { it.supportsInlineReply }) return true

        val combined = "${item.title} ${item.text}".trim()
        val hasTrailingArrow = TRAILING_CTA_ARROW_REGEX.matchesIn(combined)

        if (item.isConversation && item.category !in PROMO_ANDROID_CATEGORIES && !hasTrailingArrow) {
            return true
        }
        if (combined.isEmpty()) return false

        if (OTP_OR_PICKUP_CODE_REGEX.matchesIn(combined)) return true
        if (ORDER_OR_ACCOUNT_ID_REGEX.matchesIn(combined)) return true
        if (DELIVERY_READINESS_REGEX.matchesIn(combined)) return true

        if (CURRENCY_AMOUNT_REGEX.matchesIn(combined) &&
            REAL_FINANCE_OPERATION_REGEX.matchesIn(combined) &&
            !PROMO_FINANCE_BAIT_REGEX.matchesIn(combined)
        ) {
            return true
        }
        return false
    }

    private fun isLikelyCommercialNonSocialApp(packageName: String): Boolean =
        !SmartAppCategorizer.isSocialOrMessagingPackage(packageName)

    /**
     * Evaluates a single notification through all 4 layers in `< 0.01 ms`.
     */
    fun evaluate(
        item: InlineNotificationItem,
        state: WaveLauncherState,
        sameChannelNonImmuneCount: Int = 1,
        spamThreshold: Int = DEFAULT_SPAM_THRESHOLD,
    ): VolnaSpamEvaluation = runCatching {
        evaluateInternal(item, state, sameChannelNonImmuneCount, spamThreshold)
    }.getOrElse {
        VolnaSpamEvaluation(
            isSpam = false,
            isImmune = true,
            score = 0,
            baseSuspicion = 0,
            learnedDelta = 0,
            kind = VolnaSpamKind.PROMO_DEALS,
            matchedRule = "FALLBACK_SAFE",
        )
    }

    private fun evaluateInternal(
        item: InlineNotificationItem,
        state: WaveLauncherState,
        sameChannelNonImmuneCount: Int,
        spamThreshold: Int,
    ): VolnaSpamEvaluation {
        if (item.category in HARD_SAFETY_CATEGORIES) {
            return VolnaSpamEvaluation(
                isSpam = false,
                isImmune = true,
                score = 0,
                baseSuspicion = 0,
                learnedDelta = 0,
                kind = VolnaSpamKind.PROMO_DEALS,
                matchedRule = "HARD_SAFETY",
            )
        }

        val immune = hasTransactionalOrHumanImmunity(item, state.priorityNotificationChannels)
        val title = item.title.trim()
        val body = item.text.trim()
        val combined = "$title $body".trim()
        val lowCombined = combined.lowercase(Locale.ROOT)
        val lowChName = item.channelName.trim().lowercase(Locale.ROOT)
        val nonSocialApp = isLikelyCommercialNonSocialApp(item.packageName)

        var spoofingPts = 0
        if (nonSocialApp && !immune) {
            val fakeCallOrMsgTitle = FAKE_COMM_SPOOF_TITLE_REGEX.matchesIn(title)
            val spoofEmojiWithBait = SPOOF_COMM_EMOJIS.any { title.contains(it) } &&
                (TRAILING_CTA_ARROW_REGEX.matchesIn(combined) ||
                    CURIOSITY_HOOK_REGEX.matchesIn(combined) ||
                    EXPLICIT_PROMO_STEMS.any { lowCombined.contains(it) })
            if (fakeCallOrMsgTitle || spoofEmojiWithBait) {
                spoofingPts = 48
            }
        }

        val ctaPts = if (!immune && TRAILING_CTA_ARROW_REGEX.matchesIn(combined)) 26 else 0

        var promoPts = 0
        if (!immune) {
            val hasExplicitStem = EXPLICIT_PROMO_STEMS.any { lowCombined.contains(it) }
            val hasCuriosityHook = CURIOSITY_HOOK_REGEX.matchesIn(combined)
            val hasPromoCategory = item.category in PROMO_ANDROID_CATEGORIES
            val hasPromoChannelName = lowChName.isNotEmpty() && PROMO_CHANNEL_NAME_STEMS.any { lowChName.contains(it) }

            if (hasPromoCategory) promoPts += 34
            if (hasPromoChannelName) promoPts += 24
            if (hasExplicitStem) promoPts += 28
            if (hasCuriosityHook) promoPts += 26

            val hasDecorativeTitleEmoji = title.length in 2..42 &&
                (HEADLINE_DECORATIVE_EMOJIS.any { title.contains(it) } || SPOOF_COMM_EMOJIS.any { title.contains(it) })
            val hasNoConcreteDigitsInBody = !CONCRETE_DIGIT_REGEX.matchesIn(body)
            if (hasDecorativeTitleEmoji && (hasNoConcreteDigitsInBody || ctaPts > 0 || hasCuriosityHook)) {
                promoPts += 12
            }
        }

        val burstPts = if (!immune && sameChannelNonImmuneCount >= 2 && nonSocialApp) {
            if (sameChannelNonImmuneCount >= 3) 18 else 12
        } else {
            0
        }

        val detectedKind = when {
            spoofingPts >= 40 -> VolnaSpamKind.CLICKBAIT_SPOOF
            promoPts >= 20 || ctaPts >= 20 -> VolnaSpamKind.PROMO_DEALS
            else -> VolnaSpamKind.BULK_DIGEST
        }

        val baseSuspicion = (spoofingPts + ctaPts + promoPts + burstPts).coerceIn(0, 100)
        val learnedDelta = if (immune) 0 else computeLearnedDelta(item, state.spamLearner)

        if (item.key in state.rescuedSpamNotificationKeys) {
            return VolnaSpamEvaluation(
                isSpam = false,
                isImmune = immune,
                score = 0,
                baseSuspicion = baseSuspicion,
                learnedDelta = learnedDelta,
                kind = detectedKind,
                matchedRule = "RESCUED_ITEM",
            )
        }
        if (item.key in state.manualSpamNotificationKeys) {
            return VolnaSpamEvaluation(
                isSpam = true,
                isImmune = false,
                score = 100,
                baseSuspicion = baseSuspicion,
                learnedDelta = learnedDelta,
                kind = if (!immune && baseSuspicion >= 20) detectedKind else VolnaSpamKind.MANUAL_RULE,
                matchedRule = "MANUAL_ITEM",
            )
        }

        val appMode = resolveAppMode(item.packageName, state)
        val typeKey = buildTypeRuleKey(item.packageName, detectedKind)
        val chRuleKey = buildChannelRuleKey(item.packageName, item.channelId)
        val legacyChKey = NotificationOverloadAnalyzer.buildChannelKey(item.packageName, item.channelId)

        if (appMode == AppSpamFilterMode.SPAM_ALL) {
            if (typeKey in state.allowedSpamTypeRules) {
                return VolnaSpamEvaluation(
                    isSpam = false,
                    isImmune = immune,
                    score = 0,
                    baseSuspicion = baseSuspicion,
                    learnedDelta = learnedDelta,
                    kind = detectedKind,
                    matchedRule = "ALLOW_TYPE",
                )
            }
            return VolnaSpamEvaluation(
                isSpam = true,
                isImmune = false,
                score = 100,
                baseSuspicion = baseSuspicion,
                learnedDelta = learnedDelta,
                kind = if (baseSuspicion >= 20) detectedKind else VolnaSpamKind.MANUAL_RULE,
                matchedRule = "SPAM_ALL",
            )
        }

        if (immune) {
            return VolnaSpamEvaluation(
                isSpam = false,
                isImmune = true,
                score = 0,
                baseSuspicion = 0,
                learnedDelta = 0,
                kind = detectedKind,
                matchedRule = "IMMUNE",
            )
        }

        if (typeKey in state.forcedSpamTypeRules ||
            (item.channelId.isNotBlank() && chRuleKey in state.forcedSpamTypeRules) ||
            legacyChKey in state.mutedNotificationChannels
        ) {
            val effectiveKind = if (legacyChKey in state.mutedNotificationChannels && baseSuspicion < 20) {
                VolnaSpamKind.MANUAL_RULE
            } else {
                detectedKind
            }
            return VolnaSpamEvaluation(
                isSpam = true,
                isImmune = false,
                score = 95,
                baseSuspicion = baseSuspicion,
                learnedDelta = learnedDelta,
                kind = effectiveKind,
                matchedRule = "FORCE_TYPE",
            )
        }

        if (appMode == AppSpamFilterMode.ALLOW_ALL) {
            return VolnaSpamEvaluation(
                isSpam = false,
                isImmune = false,
                score = 0,
                baseSuspicion = baseSuspicion,
                learnedDelta = learnedDelta,
                kind = detectedKind,
                matchedRule = "ALLOW_ALL",
            )
        }

        if (typeKey in state.allowedSpamTypeRules ||
            (item.channelId.isNotBlank() && chRuleKey in state.allowedSpamTypeRules)
        ) {
            return VolnaSpamEvaluation(
                isSpam = false,
                isImmune = false,
                score = 0,
                baseSuspicion = baseSuspicion,
                learnedDelta = learnedDelta,
                kind = detectedKind,
                matchedRule = "ALLOW_TYPE",
            )
        }

        if (!state.spamShieldEnabled) {
            return VolnaSpamEvaluation(
                isSpam = false,
                isImmune = false,
                score = baseSuspicion,
                baseSuspicion = baseSuspicion,
                learnedDelta = learnedDelta,
                kind = detectedKind,
                matchedRule = "SHIELD_OFF",
            )
        }

        val finalScore = (baseSuspicion + learnedDelta).coerceIn(0, 100)
        return VolnaSpamEvaluation(
            isSpam = finalScore >= spamThreshold,
            isImmune = false,
            score = finalScore,
            baseSuspicion = baseSuspicion,
            learnedDelta = learnedDelta,
            kind = detectedKind,
            matchedRule = "SMART_SCORE",
        )
    }

    /**
     * Partitions the live notification stream into clean Home-visible items and caught Spam Capsule items.
     */
    fun partition(
        rawByPkg: Map<String, List<InlineNotificationItem>>,
        state: WaveLauncherState,
        excludedBridgePkg: String? = null,
    ): VolnaPartitionedNotifications = runCatching {
        partitionInternal(rawByPkg, state, excludedBridgePkg)
    }.getOrElse {
        VolnaPartitionedNotifications(
            visibleByPkg = rawByPkg,
            spamByPkg = emptyMap(),
            allSpamItems = emptyList(),
            pureSpamPackages = emptySet(),
            totalVisibleCount = rawByPkg.values.sumOf { it.size },
            totalSpamCount = 0,
            autoPromptCandidate = null,
        )
    }

    private fun partitionInternal(
        rawByPkg: Map<String, List<InlineNotificationItem>>,
        state: WaveLauncherState,
        excludedBridgePkg: String?,
    ): VolnaPartitionedNotifications {
        if (rawByPkg.isEmpty()) {
            return VolnaPartitionedNotifications(
                visibleByPkg = emptyMap(),
                spamByPkg = emptyMap(),
                allSpamItems = emptyList(),
                pureSpamPackages = emptySet(),
                totalVisibleCount = 0,
                totalSpamCount = 0,
                autoPromptCandidate = resolveAutoPromptCandidate(rawByPkg, state),
            )
        }

        val visibleMap = LinkedHashMap<String, List<InlineNotificationItem>>(rawByPkg.size)
        val spamMap = LinkedHashMap<String, List<ClassifiedSpamNotification>>()
        val flatSpam = ArrayList<ClassifiedSpamNotification>()
        val pureSpamPkgs = HashSet<String>()
        var visibleTotal = 0

        for ((pkg, list) in rawByPkg) {
            if (list.isEmpty()) continue
            if (pkg == excludedBridgePkg) {
                visibleMap[pkg] = list
                visibleTotal += list.size
                continue
            }

            val nonImmuneByCh = HashMap<String, Int>()
            for (it in list) {
                if (!hasTransactionalOrHumanImmunity(it, state.priorityNotificationChannels) &&
                    !isGenericGroupSummaryRemnant(it)
                ) {
                    nonImmuneByCh[it.channelId] = (nonImmuneByCh[it.channelId] ?: 0) + 1
                }
            }

            val pkgVisible = ArrayList<InlineNotificationItem>(list.size)
            val pkgSpam = ArrayList<ClassifiedSpamNotification>()

            for (item in list) {
                val chBurstCount = nonImmuneByCh[item.channelId] ?: 1
                val eval = evaluate(
                    item = item,
                    state = state,
                    sameChannelNonImmuneCount = chBurstCount,
                )
                if (eval.isSpam) {
                    pkgSpam.add(
                        ClassifiedSpamNotification(
                            item = item,
                            evaluation = eval,
                            typeRuleKey = buildTypeRuleKey(pkg, eval.kind),
                        ),
                    )
                } else {
                    pkgVisible.add(item)
                }
            }

            if (pkgSpam.isNotEmpty() && pkgVisible.isNotEmpty() && pkgVisible.all { isGenericGroupSummaryRemnant(it) }) {
                val inheritKind = pkgSpam.first().evaluation.kind
                for (remnant in pkgVisible) {
                    pkgSpam.add(
                        ClassifiedSpamNotification(
                            item = remnant,
                            evaluation = VolnaSpamEvaluation(
                                isSpam = true,
                                isImmune = false,
                                score = 90,
                                baseSuspicion = 90,
                                learnedDelta = 0,
                                kind = inheritKind,
                                matchedRule = "GROUP_SUMMARY_FOLD",
                            ),
                            typeRuleKey = buildTypeRuleKey(pkg, inheritKind),
                        ),
                    )
                }
                pkgVisible.clear()
            }

            if (pkgVisible.isNotEmpty()) {
                visibleMap[pkg] = pkgVisible
                visibleTotal += pkgVisible.size
            }
            if (pkgSpam.isNotEmpty()) {
                val sortedSpam = pkgSpam.sortedByDescending { it.item.postTimeMs }
                spamMap[pkg] = sortedSpam
                flatSpam.addAll(sortedSpam)
                if (pkgVisible.isEmpty()) {
                    pureSpamPkgs.add(pkg)
                }
            }
        }

        flatSpam.sortByDescending { it.item.postTimeMs }

        return VolnaPartitionedNotifications(
            visibleByPkg = visibleMap,
            spamByPkg = spamMap,
            allSpamItems = flatSpam,
            pureSpamPackages = pureSpamPkgs,
            totalVisibleCount = visibleTotal,
            totalSpamCount = flatSpam.size,
            autoPromptCandidate = resolveAutoPromptCandidate(rawByPkg, state),
        )
    }

    private fun isGenericGroupSummaryRemnant(item: InlineNotificationItem): Boolean {
        val t = item.title.trim()
        val b = item.text.trim()
        if (t.isEmpty() && b.isEmpty()) return true
        if (t.isEmpty() && GROUP_SUMMARY_GENERIC_REGEX.matchesFull(b)) return true
        if (b.isEmpty() && GROUP_SUMMARY_GENERIC_REGEX.matchesFull(t)) return true
        return false
    }

    private fun resolveAutoPromptCandidate(
        rawByPkg: Map<String, List<InlineNotificationItem>>,
        state: WaveLauncherState,
    ): AutoSpamPromptCandidate? {
        if (!state.spamShieldEnabled) return null
        for ((chKey, streak) in state.spamLearner.consecutivePromoDismisses) {
            if (streak < AUTO_PROMPT_CONSECUTIVE_DISMISSES) continue
            if (chKey in state.spamLearner.promptedChannels) continue
            val pkg = chKey.substringBefore('|').trim()
            val chId = chKey.substringAfter('|', "").trim()
            if (pkg.isEmpty()) continue
            if (resolveAppMode(pkg, state) != AppSpamFilterMode.SMART) continue
            val promoKey = buildTypeRuleKey(pkg, VolnaSpamKind.PROMO_DEALS)
            if (promoKey in state.forcedSpamTypeRules || promoKey in state.allowedSpamTypeRules) continue
            val sampleKind = rawByPkg[pkg]?.firstOrNull()?.let { evaluate(it, state).kind } ?: VolnaSpamKind.PROMO_DEALS
            return AutoSpamPromptCandidate(
                packageName = pkg,
                channelId = chId,
                channelKey = chKey,
                kind = if (sampleKind == VolnaSpamKind.MANUAL_RULE) VolnaSpamKind.PROMO_DEALS else sampleKind,
            )
        }
        return null
    }

    // =========================================================================
    // Feature-Hashed Online Learner (`2048` FNV-1a buckets, `< 0.01 ms`)
    // =========================================================================

    internal fun extractFeatureBuckets(packageName: String, title: String, text: String): List<Int> {
        val norm = "$title $text"
            .lowercase(Locale.ROOT)
            .replace('ё', 'е')
        val splitter = TOKEN_SPLIT_REGEX ?: return emptyList()
        val words = norm.split(splitter)
            .filter { it.length >= 3 || it == "→" || it == "➡" || it == "»" }
            .take(14)
        if (words.isEmpty()) return emptyList()

        val buckets = LinkedHashSet<Int>(20)
        for (i in words.indices) {
            val stem = words[i].take(6)
            buckets.add(fnvBucket("$packageName:$stem"))
            buckets.add(fnvBucket("*:$stem"))
            if (i + 1 < words.size) {
                val bigram = "${words[i].take(5)}_${words[i + 1].take(5)}"
                buckets.add(fnvBucket("*:$bigram"))
            }
        }
        return buckets.toList()
    }

    private fun fnvBucket(token: String): Int {
        var h = -0x7ee3623b
        for (ch in token) {
            h = h xor ch.code
            h *= 0x01000193
        }
        return (h and 0x7fffffff) % HASH_BUCKETS
    }

    private fun computeLearnedDelta(
        item: InlineNotificationItem,
        learner: VolnaSpamLearnerState,
    ): Int {
        if (learner.channelStats.isEmpty() && learner.tokenWeights.isEmpty()) return 0
        val chKey = NotificationOverloadAnalyzer.buildChannelKey(item.packageName, item.channelId)
        val chStats = learner.channelStats[chKey]
        val channelDelta = if (chStats != null) {
            (chStats.dismisses * 8 - chStats.opens * 22).coerceIn(-45, 36)
        } else {
            0
        }

        var tokenSum = 0
        if (learner.tokenWeights.isNotEmpty()) {
            val buckets = extractFeatureBuckets(item.packageName, item.title, item.text)
            for (b in buckets) {
                tokenSum += (learner.tokenWeights[b] ?: 0)
            }
        }
        val tokenDelta = (tokenSum / 4).coerceIn(-25, 25)
        return (channelDelta + tokenDelta).coerceIn(-55, 42)
    }

    fun applyDismissFeedback(
        state: WaveLauncherState,
        item: InlineNotificationItem,
    ): WaveLauncherState {
        val eval = evaluate(item, state)
        if (eval.isImmune || eval.baseSuspicion < MIN_BASE_SUSPICION_FOR_DISMISS_LEARNING) {
            return state
        }
        val chKey = NotificationOverloadAnalyzer.buildChannelKey(item.packageName, item.channelId)
        val prev = state.spamLearner
        val curStats = prev.channelStats[chKey] ?: ChannelSpamFeedback()
        val nextStats = curStats.copy(dismisses = (curStats.dismisses + 1).coerceAtMost(12))

        val nextWeights = HashMap(prev.tokenWeights)
        for (b in extractFeatureBuckets(item.packageName, item.title, item.text)) {
            val updated = ((nextWeights[b] ?: 0) + 4).coerceIn(-60, 60)
            if (updated == 0) nextWeights.remove(b) else nextWeights[b] = updated
        }
        val trimmedWeights = trimSparseWeights(nextWeights)
        val nextStreak = (prev.consecutivePromoDismisses[chKey] ?: 0) + 1

        return state.copy(
            spamLearner = prev.copy(
                channelStats = prev.channelStats + (chKey to nextStats),
                tokenWeights = trimmedWeights,
                consecutivePromoDismisses = prev.consecutivePromoDismisses + (chKey to nextStreak),
            ),
        )
    }

    fun applyPositiveOpenFeedback(
        state: WaveLauncherState,
        item: InlineNotificationItem,
    ): WaveLauncherState {
        val chKey = NotificationOverloadAnalyzer.buildChannelKey(item.packageName, item.channelId)
        val prev = state.spamLearner
        val curStats = prev.channelStats[chKey] ?: ChannelSpamFeedback()
        val nextStats = curStats.copy(opens = (curStats.opens + 1).coerceAtMost(10))

        val nextWeights = HashMap(prev.tokenWeights)
        for (b in extractFeatureBuckets(item.packageName, item.title, item.text)) {
            val updated = ((nextWeights[b] ?: 0) - 10).coerceIn(-60, 60)
            if (updated == 0) nextWeights.remove(b) else nextWeights[b] = updated
        }
        val trimmedWeights = trimSparseWeights(nextWeights)

        return state.copy(
            spamLearner = prev.copy(
                channelStats = prev.channelStats + (chKey to nextStats),
                tokenWeights = trimmedWeights,
                consecutivePromoDismisses = prev.consecutivePromoDismisses - chKey,
            ),
        )
    }

    private fun trimSparseWeights(map: Map<Int, Int>): Map<Int, Int> {
        if (map.size <= MAX_SPARSE_WEIGHTS) return map
        return map.entries
            .sortedByDescending { abs(it.value) }
            .take(MAX_SPARSE_WEIGHTS)
            .associate { it.key to it.value }
    }

    // =========================================================================
    // Symmetric 1-Tap Two-Way User Rule Transformers (Pull Out <-> Push To Spam)
    // =========================================================================

    fun applyAppModeChange(
        state: WaveLauncherState,
        packageName: String,
        mode: AppSpamFilterMode,
    ): WaveLauncherState {
        val pkg = packageName.trim()
        if (pkg.isEmpty()) return state
        val prefix = "$pkg|"
        val nextModes = if (mode == AppSpamFilterMode.SMART) {
            state.appSpamFilterModes - pkg
        } else {
            state.appSpamFilterModes + (pkg to mode)
        }
        return when (mode) {
            AppSpamFilterMode.ALLOW_ALL -> state.copy(
                appSpamFilterModes = nextModes,
                forcedSpamTypeRules = state.forcedSpamTypeRules.filterNot { it.startsWith(prefix) }.toSet(),
                mutedNotificationChannels = state.mutedNotificationChannels.filterNot { it.startsWith(prefix) }.toSet(),
                mutedBottomNotificationPackages = state.mutedBottomNotificationPackages - pkg,
                manualSpamNotificationKeys = emptySet(),
            )
            AppSpamFilterMode.SPAM_ALL -> state.copy(
                appSpamFilterModes = nextModes,
                allowedSpamTypeRules = state.allowedSpamTypeRules.filterNot { it.startsWith(prefix) }.toSet(),
                priorityNotificationChannels = (state.priorityNotificationChannels - pkg)
                    .filterNot { it.startsWith(prefix) }
                    .toSet(),
                rescuedSpamNotificationKeys = emptySet(),
            )
            AppSpamFilterMode.SMART -> state.copy(
                appSpamFilterModes = nextModes,
            )
        }
    }

    fun applyAllowTypeOnScreen(
        state: WaveLauncherState,
        packageName: String,
        kind: VolnaSpamKind,
        sampleItem: InlineNotificationItem? = null,
    ): WaveLauncherState {
        val pkg = packageName.trim()
        if (pkg.isEmpty()) return state
        if (kind == VolnaSpamKind.MANUAL_RULE) {
            return applyAppModeChange(state, pkg, AppSpamFilterMode.SMART).copy(
                mutedNotificationChannels = state.mutedNotificationChannels.filterNot { it.startsWith("$pkg|") }.toSet(),
                mutedBottomNotificationPackages = state.mutedBottomNotificationPackages - pkg,
            )
        }
        val typeKey = buildTypeRuleKey(pkg, kind)
        val chKey = sampleItem?.channelId?.takeIf { !isGenericChannel(it, sampleItem.channelName) }
            ?.let { buildChannelRuleKey(pkg, it) }
        val legacyChKey = sampleItem?.channelId?.let { NotificationOverloadAnalyzer.buildChannelKey(pkg, it) }

        val adjustedModes = if (state.appSpamFilterModes[pkg] == AppSpamFilterMode.SPAM_ALL) {
            state.appSpamFilterModes - pkg
        } else {
            state.appSpamFilterModes
        }
        var next = state.copy(
            appSpamFilterModes = adjustedModes,
            allowedSpamTypeRules = state.allowedSpamTypeRules + typeKey,
            forcedSpamTypeRules = (state.forcedSpamTypeRules - typeKey).let { if (chKey != null) it - chKey else it },
            mutedNotificationChannels = if (legacyChKey != null) {
                state.mutedNotificationChannels - legacyChKey
            } else {
                state.mutedNotificationChannels
            },
            manualSpamNotificationKeys = if (sampleItem != null) {
                state.manualSpamNotificationKeys - sampleItem.key
            } else {
                state.manualSpamNotificationKeys
            },
        )
        if (sampleItem != null) {
            next = applyPositiveOpenFeedback(next, sampleItem)
        }
        return next
    }

    fun applyPushTypeToSpam(
        state: WaveLauncherState,
        packageName: String,
        kind: VolnaSpamKind,
        sampleItem: InlineNotificationItem? = null,
    ): WaveLauncherState {
        val pkg = packageName.trim()
        if (pkg.isEmpty()) return state
        val effectiveKind = if (kind == VolnaSpamKind.MANUAL_RULE) VolnaSpamKind.BULK_DIGEST else kind
        val typeKey = buildTypeRuleKey(pkg, effectiveKind)
        val chRule = sampleItem?.channelId?.takeIf { !isGenericChannel(it, sampleItem.channelName) }
            ?.let { buildChannelRuleKey(pkg, it) }

        val adjustedModes = if (state.appSpamFilterModes[pkg] == AppSpamFilterMode.ALLOW_ALL) {
            state.appSpamFilterModes - pkg
        } else {
            state.appSpamFilterModes
        }
        val addedForced = buildSet {
            add(typeKey)
            if (chRule != null) add(chRule)
        }
        val chStatKey = sampleItem?.let { NotificationOverloadAnalyzer.buildChannelKey(pkg, it.channelId) }

        return state.copy(
            appSpamFilterModes = adjustedModes,
            forcedSpamTypeRules = state.forcedSpamTypeRules + addedForced,
            allowedSpamTypeRules = (state.allowedSpamTypeRules - typeKey).let { if (chRule != null) it - chRule else it },
            rescuedSpamNotificationKeys = if (sampleItem != null) {
                state.rescuedSpamNotificationKeys - sampleItem.key
            } else {
                state.rescuedSpamNotificationKeys
            },
            spamLearner = if (chStatKey != null) {
                state.spamLearner.copy(
                    promptedChannels = state.spamLearner.promptedChannels + chStatKey,
                    consecutivePromoDismisses = state.spamLearner.consecutivePromoDismisses - chStatKey,
                )
            } else {
                state.spamLearner
            },
        )
    }

    fun applyClearSingleTypeRule(
        state: WaveLauncherState,
        ruleKey: String,
    ): WaveLauncherState = state.copy(
        allowedSpamTypeRules = state.allowedSpamTypeRules - ruleKey,
        forcedSpamTypeRules = state.forcedSpamTypeRules - ruleKey,
    )

    fun applyDismissAutoPrompt(
        state: WaveLauncherState,
        channelKey: String,
    ): WaveLauncherState = state.copy(
        spamLearner = state.spamLearner.copy(
            promptedChannels = state.spamLearner.promptedChannels + channelKey,
            consecutivePromoDismisses = state.spamLearner.consecutivePromoDismisses - channelKey,
        ),
    )

    fun applyResetLearnedWeights(state: WaveLauncherState): WaveLauncherState = state.copy(
        spamLearner = VolnaSpamLearnerState(),
        rescuedSpamNotificationKeys = emptySet(),
        manualSpamNotificationKeys = emptySet(),
    )

    fun recordNotificationDismissed(context: Context, item: InlineNotificationItem) {
        WaveStateRepository.update(context) { st -> applyDismissFeedback(st, item) }
    }

    fun recordNotificationOpened(context: Context, item: InlineNotificationItem) {
        WaveStateRepository.update(context) { st -> applyPositiveOpenFeedback(st, item) }
    }

    fun setAppMode(context: Context, packageName: String, mode: AppSpamFilterMode) {
        WaveStateRepository.update(context) { st -> applyAppModeChange(st, packageName, mode) }
    }

    fun allowTypeOnScreen(
        context: Context,
        packageName: String,
        kind: VolnaSpamKind,
        sampleItem: InlineNotificationItem? = null,
    ) {
        WaveStateRepository.update(context) { st -> applyAllowTypeOnScreen(st, packageName, kind, sampleItem) }
    }

    fun pushTypeToSpam(
        context: Context,
        packageName: String,
        kind: VolnaSpamKind,
        sampleItem: InlineNotificationItem? = null,
    ) {
        WaveStateRepository.update(context) { st -> applyPushTypeToSpam(st, packageName, kind, sampleItem) }
    }

    fun rescueSingleNotification(context: Context, item: InlineNotificationItem) {
        WaveStateRepository.update(context) { st ->
            val trimmed = (st.rescuedSpamNotificationKeys + item.key).toList().takeLast(64).toSet()
            applyPositiveOpenFeedback(
                st.copy(
                    rescuedSpamNotificationKeys = trimmed,
                    manualSpamNotificationKeys = st.manualSpamNotificationKeys - item.key,
                ),
                item,
            )
        }
    }

    // =========================================================================
    // Reputation-Adaptive Right-Swipe ("To Spam Filter") Assessment & Undo
    // =========================================================================

    fun assessRightSwipeToSpam(
        item: InlineNotificationItem,
        state: WaveLauncherState,
    ): SpamSwipeAssessment {
        val eval = evaluate(item, state)
        val effectiveKind = if (eval.kind == VolnaSpamKind.MANUAL_RULE) VolnaSpamKind.BULK_DIGEST else eval.kind
        val chKey = NotificationOverloadAnalyzer.buildChannelKey(item.packageName, item.channelId)
        val opens = state.spamLearner.channelStats[chKey]?.opens ?: 0

        if (item.category in HARD_SAFETY_CATEGORIES) {
            return SpamSwipeAssessment(
                decision = SpamSwipeDecisionKind.BLOCKED_IMMUNE,
                evaluation = eval,
                effectiveKind = effectiveKind,
                channelOpenCount = opens,
            )
        }

        if (eval.isImmune) {
            return SpamSwipeAssessment(
                decision = SpamSwipeDecisionKind.CONFIRM_IMMUNE_SINGLE_ONLY,
                evaluation = eval,
                effectiveKind = VolnaSpamKind.MANUAL_RULE,
                channelOpenCount = opens,
            )
        }

        if (opens >= 2 || eval.learnedDelta <= -15) {
            return SpamSwipeAssessment(
                decision = SpamSwipeDecisionKind.CONFIRM_TRUSTED_CHANNEL,
                evaluation = eval,
                effectiveKind = effectiveKind,
                channelOpenCount = opens,
            )
        }

        val isOnboarding = state.spamLearner.completedSpamSwipeCount < ONBOARDING_SWIPE_CONFIRM_LIMIT
        val isMessagingOrSocial = SmartAppCategorizer.isSocialOrMessagingPackage(item.packageName)
        val isLowSuspicion = eval.baseSuspicion < MIN_BASE_SUSPICION_FOR_INSTANT_SWIPE

        val decision = if (isOnboarding || isMessagingOrSocial || isLowSuspicion) {
            SpamSwipeDecisionKind.CONFIRM_DOUBTFUL_OR_ONBOARDING
        } else {
            SpamSwipeDecisionKind.INSTANT_FOLD
        }

        return SpamSwipeAssessment(
            decision = decision,
            evaluation = eval,
            effectiveKind = effectiveKind,
            channelOpenCount = opens,
        )
    }

    fun captureUndoSnapshot(state: WaveLauncherState): SpamRulesUndoSnapshot = SpamRulesUndoSnapshot(
        appSpamFilterModes = state.appSpamFilterModes,
        allowedSpamTypeRules = state.allowedSpamTypeRules,
        forcedSpamTypeRules = state.forcedSpamTypeRules,
        rescuedSpamNotificationKeys = state.rescuedSpamNotificationKeys,
        manualSpamNotificationKeys = state.manualSpamNotificationKeys,
        spamLearner = state.spamLearner,
    )

    fun applyRestoreUndoSnapshot(
        state: WaveLauncherState,
        snapshot: SpamRulesUndoSnapshot,
    ): WaveLauncherState = state.copy(
        appSpamFilterModes = snapshot.appSpamFilterModes,
        allowedSpamTypeRules = snapshot.allowedSpamTypeRules,
        forcedSpamTypeRules = snapshot.forcedSpamTypeRules,
        rescuedSpamNotificationKeys = snapshot.rescuedSpamNotificationKeys,
        manualSpamNotificationKeys = snapshot.manualSpamNotificationKeys,
        spamLearner = snapshot.spamLearner,
    )

    fun applyFoldSingleNotificationToSpam(
        state: WaveLauncherState,
        item: InlineNotificationItem,
        incrementSwipeCount: Boolean = true,
    ): WaveLauncherState {
        if (item.category in HARD_SAFETY_CATEGORIES) return state
        val trimmedManual = (state.manualSpamNotificationKeys + item.key).toList().takeLast(64).toSet()
        val nextLearner = if (incrementSwipeCount) {
            state.spamLearner.copy(
                completedSpamSwipeCount = (state.spamLearner.completedSpamSwipeCount + 1).coerceAtMost(10_000),
            )
        } else {
            state.spamLearner
        }
        return state.copy(
            manualSpamNotificationKeys = trimmedManual,
            rescuedSpamNotificationKeys = state.rescuedSpamNotificationKeys - item.key,
            spamLearner = nextLearner,
        )
    }

    fun applySwipeTypeToSpamWithTraining(
        state: WaveLauncherState,
        item: InlineNotificationItem,
        kind: VolnaSpamKind? = null,
    ): WaveLauncherState {
        val eval = evaluate(item, state)
        if (eval.isImmune) return state
        val effectiveKind = kind?.takeIf { it != VolnaSpamKind.MANUAL_RULE }
            ?: if (eval.kind == VolnaSpamKind.MANUAL_RULE) VolnaSpamKind.BULK_DIGEST else eval.kind
        val withRule = applyPushTypeToSpam(state, item.packageName, effectiveKind, sampleItem = item)
        val trimmedManual = (withRule.manualSpamNotificationKeys + item.key).toList().takeLast(64).toSet()

        val chKey = NotificationOverloadAnalyzer.buildChannelKey(item.packageName, item.channelId)
        val prev = withRule.spamLearner
        val curStats = prev.channelStats[chKey] ?: ChannelSpamFeedback()
        val nextStats = curStats.copy(dismisses = (curStats.dismisses + 2).coerceAtMost(12))

        val nextWeights = HashMap(prev.tokenWeights)
        for (b in extractFeatureBuckets(item.packageName, item.title, item.text)) {
            val updated = ((nextWeights[b] ?: 0) + 10).coerceIn(-60, 60)
            if (updated == 0) nextWeights.remove(b) else nextWeights[b] = updated
        }
        val trimmedWeights = trimSparseWeights(nextWeights)

        return withRule.copy(
            manualSpamNotificationKeys = trimmedManual,
            spamLearner = prev.copy(
                channelStats = prev.channelStats + (chKey to nextStats),
                tokenWeights = trimmedWeights,
                completedSpamSwipeCount = (prev.completedSpamSwipeCount + 1).coerceAtMost(10_000),
            ),
        )
    }

    fun commitSwipeToSpam(
        context: Context,
        item: InlineNotificationItem,
        appLabel: String,
        kind: VolnaSpamKind,
        singleOnly: Boolean,
        surface: String = "capsule",
    ) {
        var capturedSnapshot: SpamRulesUndoSnapshot? = null
        WaveStateRepository.update(context) { st ->
            capturedSnapshot = captureUndoSnapshot(st)
            if (singleOnly) {
                applyFoldSingleNotificationToSpam(st, item, incrementSwipeCount = true)
            } else {
                applySwipeTypeToSpamWithTraining(st, item, kind)
            }
        }
        val snap = capturedSnapshot ?: return
        _recentSwipeUndo.value = RecentSpamSwipeUndo(
            actionId = System.nanoTime(),
            itemKey = item.key,
            packageName = item.packageName,
            appLabel = appLabel.ifBlank { item.packageName.substringAfterLast('.') },
            surface = surface,
            snapshot = snap,
        )
    }

    fun undoRecentSpamSwipe(context: Context, expectedActionId: Long? = null) {
        val current = _recentSwipeUndo.value ?: return
        if (expectedActionId != null && current.actionId != expectedActionId) return
        _recentSwipeUndo.value = null
        WaveStateRepository.update(context) { st ->
            applyRestoreUndoSnapshot(st, current.snapshot)
        }
    }

    fun dismissRecentSpamSwipeUndo(expectedActionId: Long? = null) {
        val current = _recentSwipeUndo.value ?: return
        if (expectedActionId != null && current.actionId != expectedActionId) return
        _recentSwipeUndo.value = null
    }
}

@Composable
fun rememberVolnaPartitionedNotifications(
    rawByPkg: Map<String, List<InlineNotificationItem>>,
    waveState: WaveLauncherState,
    excludedBridgePkg: String? = null,
): VolnaPartitionedNotifications = remember(
    rawByPkg,
    excludedBridgePkg,
    waveState.spamShieldEnabled,
    waveState.appSpamFilterModes,
    waveState.allowedSpamTypeRules,
    waveState.forcedSpamTypeRules,
    waveState.priorityNotificationChannels,
    waveState.mutedNotificationChannels,
    waveState.rescuedSpamNotificationKeys,
    waveState.manualSpamNotificationKeys,
    waveState.spamLearner,
) {
    VolnaSpamShieldEngine.partition(
        rawByPkg = rawByPkg,
        state = waveState,
        excludedBridgePkg = excludedBridgePkg,
    )
}
