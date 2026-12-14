package studio.alot.volna.launcher.core

import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.widget.Toast
import androidx.compose.runtime.Immutable
import studio.alot.volna.launcher.R

enum class BankTransferKind {
    BY_PHONE,
    BY_CARD,
}

@Immutable
data class NormalizedBankCard(
    val digits: String,
    val formattedGroups: String,
    val maskedPreview: String,
    val networkName: String, // e.g., "Мир", "Visa", "Mastercard", "UnionPay", ""
)

@Immutable
data class BankShortcutCandidate(
    val id: String,
    val shortLabel: String,
    val longLabel: String,
    val rank: Int = 0,
)

@Immutable
data class BankTransferTarget(
    val id: String,
    val packageName: String,
    val bankLabel: String,
    val shortcutLabel: String,
    val brandColorArgb: Long,
    val score: Int,
    val shortcutInfo: ShortcutInfo? = null,
    val testTag: String,
)

/**
 * Discovers installed banking & payment apps that expose fast **Transfer by Phone / СБП** or
 * **Transfer by Bank Card Number** actions in their Android Quick Shortcuts (`LauncherApps.getShortcuts`).
 *
 * - Strictly requires zero extra permissions (uses standard default-launcher `ShortcutInfo` queries).
 * - Gates candidate packages to verified banking/wallet apps + `SmartCategory.FINANCE` apps so
 *   file-sharing apps with a `"Transfer"` shortcut are never misclassified as banks.
 * - Rejects non-transfer bank shortcuts (QR scanner, ATMs, chat/support, mobile carrier top-up, history, FX rates).
 */
object BankTransferShortcuts {

    data class KnownBankSpec(
        val id: String,
        val defaultLabel: String,
        val packages: List<String>,
        val brandColorArgb: Long,
    )

    val KNOWN_BANKS: List<KnownBankSpec> = listOf(
        KnownBankSpec("sber", "СберБанк", listOf("ru.sberbankmobile", "ru.sberbank.sberbankir", "ru.sberbank.sbbol"), 0xFF21A038L),
        KnownBankSpec("tbank", "Т-Банк", listOf("com.idamob.tinkoff.android", "ru.tbank.android", "com.tinkoff.investing"), 0xFFF5C400L),
        KnownBankSpec("alfa", "Альфа-Банк", listOf("ru.alfabank.mobile.android", "ru.alfabank.oavdo.amc"), 0xFFEF3124L),
        KnownBankSpec("vtb", "ВТБ", listOf("ru.vtb24.mobilebanking.android", "ru.vtb.mobilebanking"), 0xFF009FDFL),
        KnownBankSpec("ozon", "Озон Банк", listOf("ru.ozon.fintech.finance"), 0xFF005BFFL),
        KnownBankSpec("yandex_pay", "Яндекс Пэй", listOf("com.yandex.bank"), 0xFFFC3F1DL),
        KnownBankSpec("raiffeisen", "Райффайзен", listOf("ru.raiffeisennews"), 0xFFF4C300L),
        KnownBankSpec("gpb", "Газпромбанк", listOf("ru.gazprombank.android.mobilebank.app"), 0xFF476BF0L),
        KnownBankSpec("sovcom", "Халва · Совкомбанк", listOf("ru.sovcomcard.halva.v1", "cb.ibank"), 0xFFFF4B55L),
        KnownBankSpec("mts_bank", "МТС Банк", listOf("ru.mts.money", "ru.simpls.mbrd.ui"), 0xFFE30611L),
        KnownBankSpec("pochta", "Почта Банк", listOf("ru.letobank.Prometheus"), 0xFF0057B8L),
        KnownBankSpec("rshb", "Россельхозбанк", listOf("ru.rshb.dbo"), 0xFF428B2BL),
        KnownBankSpec("psb", "ПСБ", listOf("logo.com.mbanking"), 0xFFEB5A28L),
        KnownBankSpec("uralsib", "Уралсиб", listOf("ru.bankuralsib.mb.android"), 0xFF7E57C2L),
        KnownBankSpec("otp", "ОТП Банк", listOf("ru.otpbank.mobile"), 0xFF52AE30L),
        KnownBankSpec("akbars", "Ак Барс", listOf("ru.akbars.mobile"), 0xFF009A44L),
        KnownBankSpec("mkb", "МКБ", listOf("ru.mkb.mobile"), 0xFFD31145L),
        KnownBankSpec("bspb", "БСПБ", listOf("ru.bspb"), 0xFFE31E24L),
        KnownBankSpec("domrf", "Банк ДОМ.РФ", listOf("com.isimplelab.ionic.gorbank"), 0xFF8BC540L),
        KnownBankSpec("rsb", "Русский Стандарт", listOf("ru.rsb.mobile"), 0xFFD71920L),
        KnownBankSpec("sinara", "Синара", listOf("ru.skbbank.ib"), 0xFF00A88FL),
        KnownBankSpec("yoomoney", "ЮMoney", listOf("ru.yoo.money"), 0xFF8B3FFDL),
        KnownBankSpec("wbpay", "WB Кошелёк", listOf("com.wildberries.wbpay"), 0xFFCB11ABL),
        KnownBankSpec("kaspi", "Kaspi.kz", listOf("kz.kaspi.mobile"), 0xFFF14635L),
        KnownBankSpec("halyk", "Halyk", listOf("kz.kkb.homebank"), 0xFF008B5EL),
        KnownBankSpec("revolut", "Revolut", listOf("com.revolut.revolut"), 0xFF42A5F5L),
        KnownBankSpec("wise", "Wise", listOf("com.transferwise.android"), 0xFF9FE870L),
    )

    private val EXTRA_BANK_PALETTE = longArrayOf(
        0xFF26A69AL,
        0xFF5C6BC0L,
        0xFF42A5F5L,
        0xFF66BB6AL,
        0xFFFF7043L,
    )

    private val NON_TRANSFER_MARKERS = listOf(
        "qr", "кьюар", "сканер", "scan",
        "банкомат", "atm", "офис", "отделен",
        "чат", "chat", "поддержк", "support", "помощь",
        "истори", "history", "выписк",
        "курс", "валют", "кэшбэк", "cashback", "бонус",
        "инвестиц", "кредит", "вклад", "страхов",
        "шаблон", "автоплат",
        "жкх", "коммунал", "штраф", "налог", "госуслуг",
        "пополнить баланс", "мобильная связь", "оплата связи", "интернет",
        "между своими", "между счетами", "своими счетами",
    )

    private val EXPLICIT_PHONE_MARKERS = listOf(
        "сбп", "sbp",
        "по номеру телефона", "номеру телефона", "перевод по номеру", "по телефону",
        "by phone", "phone number", "to phone",
        "phone_transfer", "transfer_phone", "pay_by_phone", "sbp_transfer", "transfer_by_phone",
    )

    private val EXPLICIT_CARD_MARKERS = listOf(
        "на карту", "по карте", "по номеру карты", "номер карты", "номеру карты",
        "перевод на карту", "с карты на карту", "другую карту", "карту другого",
        "to card", "by card", "card number", "card transfer",
        "card2card", "c2c", "transfer_card", "card_transfer", "p2p_card", "transfer_by_card",
    )

    private val UNIFIED_P2P_MARKERS = listOf(
        "перевести", "перевод", "переводы",
        "отправить деньги", "перевести деньги", "платежи и переводы",
        "клиенту", "другому человеку",
        "send money", "money transfer",
    )

    private val UNIFIED_ID_TOKEN_REGEX = Regex("""(?:^|[._/-])(?:transfer|transfers|p2p|remittance|send_money)(?:$|[._/-])""")

    fun findKnownBankSpec(packageName: String): KnownBankSpec? =
        KNOWN_BANKS.firstOrNull { spec -> spec.packages.any { it.equals(packageName, ignoreCase = true) } }

    /**
     * Pure deterministic scorer returning:
     * - `100` for an explicit target-matched transfer shortcut (`По номеру / СБП` for [BankTransferKind.BY_PHONE],
     *   `На карту / По номеру карты` for [BankTransferKind.BY_CARD]);
     * - `68..72` for a bank's unified P2P `"Перевести"` / `"Transfer"` shortcut that accepts both phone & card;
     * - `0` when the shortcut is unrelated (QR, chat, ATM, carrier top-up) or belongs to the opposite transfer type.
     */
    fun scoreShortcutForTransfer(
        kind: BankTransferKind,
        candidate: BankShortcutCandidate,
    ): Int {
        val labelText = "${candidate.shortLabel} ${candidate.longLabel}".lowercase().replace('ё', 'е').trim()
        val idText = candidate.id.lowercase().trim()
        val combined = "$labelText $idText"
        if (combined.isBlank()) return 0

        if (NON_TRANSFER_MARKERS.any { it in combined }) return 0

        val hasCardWord = "карт" in combined || "card" in combined || "c2c" in combined
        val hasPhoneWord = "телефон" in combined || "сбп" in combined || "sbp" in combined || "phone" in combined
        val hasAccountOnlyWord = ("по счету" in combined || "по номеру счета" in combined || "реквизит" in combined) &&
            !hasCardWord && !hasPhoneWord
        if (hasAccountOnlyWord) return 0

        return when (kind) {
            BankTransferKind.BY_PHONE -> {
                if (EXPLICIT_CARD_MARKERS.any { it in combined } && !hasPhoneWord) return 0
                if (hasCardWord && !hasPhoneWord) return 0
                if (EXPLICIT_PHONE_MARKERS.any { it in combined }) return 100
                if ("по номеру" in labelText && !hasCardWord && "счет" !in labelText) return 100
                if (UNIFIED_P2P_MARKERS.any { it in labelText } || UNIFIED_ID_TOKEN_REGEX.containsMatchIn(idText)) {
                    72
                } else {
                    0
                }
            }

            BankTransferKind.BY_CARD -> {
                if (EXPLICIT_PHONE_MARKERS.any { it in combined } && !hasCardWord) return 0
                if (hasPhoneWord && !hasCardWord) return 0
                if ("по номеру" in labelText && !hasCardWord) return 0
                if (EXPLICIT_CARD_MARKERS.any { it in combined }) return 100
                if (UNIFIED_P2P_MARKERS.any { it in labelText } || UNIFIED_ID_TOKEN_REGEX.containsMatchIn(idText)) {
                    68
                } else {
                    0
                }
            }
        }
    }

    fun selectBestShortcutForBank(
        kind: BankTransferKind,
        candidates: List<BankShortcutCandidate>,
    ): Pair<BankShortcutCandidate, Int>? {
        var best: BankShortcutCandidate? = null
        var bestScore = 0
        for (c in candidates) {
            val sc = scoreShortcutForTransfer(kind, c)
            if (sc <= 0) continue
            if (sc > bestScore || (sc == bestScore && best != null && c.rank < best.rank)) {
                best = c
                bestScore = sc
            }
        }
        return if (best != null) best to bestScore else null
    }

    /**
     * Queries OS Quick Shortcuts (`Shortcuts.all(context)`) across all installed banking & finance apps
     * and returns 1 crisp action target per bank that supports [kind].
     */
    fun detectTransferTargets(
        context: Context,
        kind: BankTransferKind,
        customNames: Map<String, String> = emptyMap(),
        disabledPackages: Set<String> = emptySet(),
    ): List<BankTransferTarget> {
        val pm = context.packageManager
        val allShortcuts = Shortcuts.all(context)
        if (allShortcuts.isEmpty()) return emptyList()

        val byPkg = allShortcuts.groupBy { it.`package` }
        val results = ArrayList<BankTransferTarget>(4)
        var extraColorIdx = 0

        for ((pkg, pkgShortcuts) in byPkg) {
            if (pkg in disabledPackages) continue
            val knownSpec = findKnownBankSpec(pkg)
            val appInfo = runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull() ?: continue
            val rawAppLabel = customNames[pkg]?.takeIf { it.isNotBlank() }
                ?: runCatching { pm.getApplicationLabel(appInfo).toString().trim() }.getOrDefault("")
            val isFinance = knownSpec != null || SmartAppCategorizer.isFinancePackage(pkg, rawAppLabel)
            if (!isFinance) continue

            val mapped = pkgShortcuts.map { si ->
                BankShortcutCandidate(
                    id = si.id,
                    shortLabel = si.shortLabel?.toString()?.trim().orEmpty(),
                    longLabel = si.longLabel?.toString()?.trim().orEmpty(),
                    rank = si.rank,
                )
            }
            val (winner, score) = selectBestShortcutForBank(kind, mapped) ?: continue
            val matchedInfo = pkgShortcuts.firstOrNull { it.id == winner.id } ?: continue
            val bankLabel = customNames[pkg]?.takeIf { it.isNotBlank() }
                ?: knownSpec?.defaultLabel
                ?: rawAppLabel.ifBlank { pkg.substringAfterLast('.') }
            val actionLabel = winner.shortLabel.ifBlank { winner.longLabel }.ifBlank { bankLabel }
            val color = knownSpec?.brandColorArgb ?: EXTRA_BANK_PALETTE[extraColorIdx++ % EXTRA_BANK_PALETTE.size]

            results.add(
                BankTransferTarget(
                    id = "$pkg/${winner.id}",
                    packageName = pkg,
                    bankLabel = bankLabel,
                    shortcutLabel = actionLabel,
                    brandColorArgb = color,
                    score = score,
                    shortcutInfo = matchedInfo,
                    testTag = "bank-transfer-${kind.name.lowercase()}-$pkg",
                ),
            )
        }

        val knownOrder = KNOWN_BANKS.flatMapIndexed { index, spec -> spec.packages.map { it.lowercase() to index } }.toMap()
        return results.sortedWith(
            compareByDescending<BankTransferTarget> { it.score }
                .thenBy { knownOrder[it.packageName.lowercase()] ?: 999 }
                .thenBy { it.bankLabel },
        )
    }

    fun launchTransferTarget(
        context: Context,
        target: BankTransferTarget,
        numberToCopy: String,
        isCard: Boolean,
    ) {
        HapticsEngine.stage1Snap(context)
        val cleanPayload = numberToCopy.trim()
        if (cleanPayload.isNotEmpty()) {
            ClipboardAnalyzer.copyInternal(
                context = context,
                label = if (isCard) "Bank Card" else "Phone Number",
                text = cleanPayload,
            )
        }

        val toastText = context.getString(
            if (isCard) R.string.card_copied_for_bank_fmt else R.string.phone_copied_for_bank_fmt,
            target.bankLabel,
        )

        val si = target.shortcutInfo
        if (si != null) {
            val launcherApps = context.getSystemService(LauncherApps::class.java)
            val opts = LauncherNotificationHub.buildNotificationClickOptionsBundle()
            val started = runCatching {
                launcherApps.startShortcut(si, null, opts)
                true
            }.getOrDefault(false)
            if (started) {
                Toast.makeText(context, toastText, Toast.LENGTH_SHORT).show()
                return
            }
        }

        val launchIntent = context.packageManager.getLaunchIntentForPackage(target.packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (launchIntent != null && runCatching { context.startActivity(launchIntent) }.isSuccess) {
            Toast.makeText(context, toastText, Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, R.string.could_not_open, Toast.LENGTH_SHORT).show()
        }
    }

    /** Returns all installed banks that expose Phone or Card transfer shortcuts (used in Settings bank filter chips). */
    fun detectAllTransferCapableBanks(
        context: Context,
        customNames: Map<String, String> = emptyMap(),
    ): List<Pair<String, String>> {
        val phone = detectTransferTargets(context, BankTransferKind.BY_PHONE, customNames, emptySet())
        val card = detectTransferTargets(context, BankTransferKind.BY_CARD, customNames, emptySet())
        return (phone + card)
            .distinctBy { it.packageName }
            .map { it.packageName to it.bankLabel }
    }
}
