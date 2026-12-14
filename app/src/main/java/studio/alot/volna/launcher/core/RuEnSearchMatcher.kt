package studio.alot.volna.launcher.core

import androidx.compose.runtime.Immutable
import studio.alot.volna.launcher.home.Calculator
import java.text.Normalizer

@Immutable
data class NormalizedPhone(
    val e164: String,
    val digitsWithoutPlus: String,
    val displayFormatted: String,
)

@Immutable
data class StickyNoteCommand(
    val prefix: Char,
    val text: String,
)

@Immutable
data class RankedAppMatch<T>(
    val item: T,
    val score: Int,
    val layer: MatchLayer,
)

enum class MatchLayer {
    DIRECT,
    LAYOUT_SWAP,
    PHONETIC,
}

/**
 * Pre-computed search index entry built once in the background when the app catalog changes.
 * Eliminates all `Normalizer`, `Regex.split`, and phonetic skeleton allocations when opening Search or typing!
 */
@Immutable
data class PreIndexedCandidate<T>(
    val item: T,
    val sortLabelLower: String,
    val normOriginal: String,
    val originalWords: List<String>,
    val normCustom: String?,
    val customWords: List<String>,
    val pkgTail: String?,
    val originalSkeletons: Set<String>,
    val customSkeletons: Set<String>,
)

object RuEnSearchMatcher {

    private const val RU_KEYS = "йцукенгшщзхъфывапролджэячсмитьбюё"
    private const val EN_KEYS = "qwertyuiop[]asdfghjkl;'zxcvbnm,.`"
    private val WORD_SPLIT_REGEX = Regex("[^a-zа-я0-9]+")

    private val ruToEnKeyMap: Map<Char, Char> = buildMap {
        RU_KEYS.forEachIndexed { idx, ru -> put(ru, EN_KEYS[idx]) }
    }

    private val enToRuKeyMap: Map<Char, Char> = buildMap {
        EN_KEYS.forEachIndexed { idx, en -> put(en, RU_KEYS[idx]) }
    }

    private val KNOWN_PHONETIC_FORMS: Map<String, List<String>> = mapOf(
        "firefox" to listOf("faerfoks", "fayrfoks", "fairfoks"),
        "whatsapp" to listOf("vatsap", "votsap", "uatsap"),
        "github" to listOf("githab", "gitkhab"),
        "youtube" to listOf("yutub", "yutyub", "utub"),
        "deepseek" to listOf("dipsik"),
        "telegram" to listOf("telegram", "telega"),
        "chrome" to listOf("hrom", "khrom", "krom"),
        "max" to listOf("maks"),
        "gemini" to listOf("dzhemini", "gemini", "zhemini"),
        "google" to listOf("gugl"),
        "yandex" to listOf("yandeks"),
        "settings" to listOf("nastroiki", "nastroyki", "settings"),
    )

    fun normalizePlain(input: String): String {
        if (input.isEmpty()) return ""
        val decomposed = Normalizer.normalize(input.trim().lowercase(), Normalizer.Form.NFD)
        val sb = StringBuilder(decomposed.length)
        for (ch in decomposed) {
            val type = Character.getType(ch)
            if (type == Character.NON_SPACING_MARK.toInt() || type == Character.COMBINING_SPACING_MARK.toInt()) {
                continue
            }
            sb.append(if (ch == 'ё') 'е' else ch)
        }
        return sb.toString()
    }

    fun swapKeyboardLayout(input: String): List<String> {
        val lower = input.trim().lowercase()
        if (lower.isEmpty()) return emptyList()
        val ruToEn = StringBuilder(lower.length)
        val enToRu = StringBuilder(lower.length)
        var changedRuToEn = false
        var changedEnToRu = false
        for (ch in lower) {
            val mappedEn = ruToEnKeyMap[ch]
            if (mappedEn != null) {
                ruToEn.append(mappedEn)
                changedRuToEn = true
            } else {
                ruToEn.append(ch)
            }

            val mappedRu = enToRuKeyMap[ch]
            if (mappedRu != null) {
                enToRu.append(mappedRu)
                changedEnToRu = true
            } else {
                enToRu.append(ch)
            }
        }
        return buildList {
            if (changedRuToEn) add(normalizePlain(ruToEn.toString()))
            if (changedEnToRu) add(normalizePlain(enToRu.toString()))
        }.distinct()
    }

    fun phoneticSkeletons(raw: String): Set<String> {
        val norm = normalizePlain(raw)
        if (norm.isEmpty()) return emptySet()

        val tokens = norm.split(WORD_SPLIT_REGEX).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return emptySet()

        val perTokenVariants: List<List<String>> = tokens.map { token ->
            tokenPhoneticVariants(token)
        }

        var combined = listOf("")
        for (variants in perTokenVariants) {
            val next = ArrayList<String>(combined.size * variants.size)
            for (prefix in combined) {
                for (v in variants) {
                    if (next.size < 8) next.add(prefix + v)
                }
            }
            combined = next
        }

        val results = LinkedHashSet<String>(combined.size * 2)
        for (item in combined) {
            val folded = foldPhoneticEquivalents(item)
            if (folded.isNotEmpty()) {
                results.add(folded)
                val consonantHeavy = stripWeakVowels(folded)
                if (consonantHeavy.length >= 2) results.add(consonantHeavy)
            }
        }
        return results
    }

    private fun tokenPhoneticVariants(token: String): List<String> {
        val results = LinkedHashSet<String>()
        KNOWN_PHONETIC_FORMS[token]?.forEach { results.add(foldPhoneticEquivalents(it)) }

        val hasCyrillic = token.any { it in 'а'..'я' }
        val hasLatin = token.any { it in 'a'..'z' }

        if (hasCyrillic) {
            results.add(foldPhoneticEquivalents(transliterateRuToPhonetic(token)))
        }
        if (hasLatin) {
            val primary = transliterateEnToPhonetic(token, shortUAsA = false)
            val loanwordU = transliterateEnToPhonetic(token, shortUAsA = true)
            results.add(foldPhoneticEquivalents(primary))
            results.add(foldPhoneticEquivalents(loanwordU))
        }
        if (!hasCyrillic && !hasLatin) {
            results.add(token)
        }
        return results.filter { it.isNotEmpty() }.ifEmpty { listOf(token) }
    }

    private fun transliterateRuToPhonetic(s: String): String {
        val sb = StringBuilder(s.length * 2)
        var i = 0
        while (i < s.length) {
            val rem = s.length - i
            if (rem >= 4 && (s.startsWith("фаер", i) || s.startsWith("файр", i))) {
                sb.append("fair")
                i += 4
                continue
            }
            if (rem >= 2) {
                when (s.substring(i, i + 2)) {
                    "дж" -> { sb.append("j"); i += 2; continue }
                    "кс" -> { sb.append("ks"); i += 2; continue }
                    "ай", "эй", "ой" -> { sb.append("ai"); i += 2; continue }
                    "ий", "ый" -> { sb.append("i"); i += 2; continue }
                }
            }
            when (val ch = s[i]) {
                'а', 'о' -> sb.append('a')
                'б' -> sb.append('b')
                'в' -> sb.append('v')
                'г' -> sb.append('g')
                'д' -> sb.append('d')
                'е', 'э' -> sb.append('e')
                'ж' -> sb.append("zh")
                'з' -> sb.append('z')
                'и', 'й', 'ы' -> sb.append('i')
                'к' -> sb.append('k')
                'л' -> sb.append('l')
                'м' -> sb.append('m')
                'н' -> sb.append('n')
                'п' -> sb.append('p')
                'р' -> sb.append('r')
                'с' -> sb.append('s')
                'т' -> sb.append('t')
                'у' -> sb.append('u')
                'ф' -> sb.append('f')
                'х' -> sb.append('h')
                'ц' -> sb.append("ts")
                'ч' -> sb.append("ch")
                'ш', 'щ' -> sb.append("sh")
                'ъ', 'ь' -> Unit
                'ю' -> sb.append("yu")
                'я' -> sb.append("ya")
                else -> if (ch.isLetterOrDigit()) sb.append(ch)
            }
            i++
        }
        return sb.toString()
    }

    private fun transliterateEnToPhonetic(wordRaw: String, shortUAsA: Boolean): String {
        val s = if (
            wordRaw.length >= 4 &&
            wordRaw.endsWith('e') &&
            wordRaw[wordRaw.length - 2] !in "aeiouy"
        ) {
            wordRaw.dropLast(1)
        } else {
            wordRaw
        }

        val sb = StringBuilder(s.length * 2)
        var i = 0
        while (i < s.length) {
            val rem = s.length - i
            if (rem >= 4 && s.startsWith("fire", i)) {
                sb.append("fair")
                i += 4
                continue
            }
            if (rem >= 3) {
                when (s.substring(i, i + 3)) {
                    "sch" -> { sb.append("sh"); i += 3; continue }
                    "tch" -> { sb.append("ch"); i += 3; continue }
                    "you" -> { sb.append("yu"); i += 3; continue }
                    "igh" -> { sb.append("ai"); i += 3; continue }
                }
            }
            if (rem >= 2) {
                when (s.substring(i, i + 2)) {
                    "sh" -> { sb.append("sh"); i += 2; continue }
                    "ch" -> { sb.append("ch"); i += 2; continue }
                    "zh" -> { sb.append("zh"); i += 2; continue }
                    "ph" -> { sb.append('f'); i += 2; continue }
                    "ck", "qu" -> { sb.append('k'); i += 2; continue }
                    "th" -> { sb.append('t'); i += 2; continue }
                    "kh", "gh" -> { sb.append('h'); i += 2; continue }
                    "wh" -> { sb.append('v'); i += 2; continue }
                    "ee", "ea", "ie" -> { sb.append('i'); i += 2; continue }
                    "oo", "ou" -> { sb.append('u'); i += 2; continue }
                    "ai", "ay", "ey" -> { sb.append("ai"); i += 2; continue }
                    "yu", "ju" -> { sb.append("yu"); i += 2; continue }
                    "ya", "ja" -> { sb.append("ya"); i += 2; continue }
                }
            }
            when (val ch = s[i]) {
                'a', 'o' -> sb.append('a')
                'b' -> sb.append('b')
                'c' -> {
                    val next = s.getOrNull(i + 1)
                    sb.append(if (next == 'e' || next == 'i' || next == 'y') 's' else 'k')
                }
                'd' -> sb.append('d')
                'e' -> sb.append('e')
                'f' -> sb.append('f')
                'g' -> sb.append('g')
                'h' -> sb.append('h')
                'i', 'y' -> sb.append('i')
                'j' -> sb.append('j')
                'k', 'q' -> sb.append('k')
                'l' -> sb.append('l')
                'm' -> sb.append('m')
                'n' -> sb.append('n')
                'p' -> sb.append('p')
                'r' -> sb.append('r')
                's' -> sb.append('s')
                't' -> sb.append('t')
                'u' -> {
                    val prevConsonant = i > 0 && s[i - 1] !in "aeiouy"
                    val nextConsonant = i + 1 < s.length && s[i + 1] !in "aeiouy"
                    sb.append(if (shortUAsA && prevConsonant && nextConsonant) 'a' else 'u')
                }
                'v', 'w' -> sb.append('v')
                'x' -> sb.append("ks")
                'z' -> sb.append('z')
                else -> if (ch.isLetterOrDigit()) sb.append(ch)
            }
            i++
        }
        return sb.toString()
    }

    private fun foldPhoneticEquivalents(s: String): String {
        if (s.isEmpty()) return ""
        val unified = s
            .replace("ay", "ai")
            .replace("ae", "ai")
            .replace('o', 'a')
        val sb = StringBuilder(unified.length)
        var prev = '\u0000'
        for (ch in unified) {
            if (!ch.isLetterOrDigit()) continue
            if (ch != prev) {
                sb.append(ch)
                prev = ch
            }
        }
        return sb.toString()
    }

    private fun stripWeakVowels(s: String): String {
        if (s.length <= 2) return s
        val sb = StringBuilder(s.length)
        s.forEachIndexed { idx, ch ->
            if (idx == 0 || ch !in "aeiou") sb.append(ch)
        }
        return sb.toString()
    }

    /** Builds a pre-sorted, pre-tokenized index once in the background for O(1) zero-lag Search opening. */
    fun <T> preIndex(
        items: Iterable<T>,
        originalLabel: (T) -> String,
        customLabel: (T) -> String? = { null },
        packageName: (T) -> String? = { null },
    ): List<PreIndexedCandidate<T>> {
        return items.map { item ->
            val orig = originalLabel(item)
            val cust = customLabel(item)?.takeIf { it.isNotBlank() }
            val normOrig = normalizePlain(orig)
            val normCust = cust?.let { normalizePlain(it) }
            val pkgTail = packageName(item)?.substringAfterLast('.')?.lowercase()?.takeIf { it.length >= 3 }
            PreIndexedCandidate(
                item = item,
                sortLabelLower = (cust ?: orig).lowercase(),
                normOriginal = normOrig,
                originalWords = normOrig.split(WORD_SPLIT_REGEX).filter { it.isNotEmpty() },
                normCustom = normCust,
                customWords = normCust?.split(WORD_SPLIT_REGEX)?.filter { it.isNotEmpty() }.orEmpty(),
                pkgTail = pkgTail,
                originalSkeletons = phoneticSkeletons(orig),
                customSkeletons = if (cust != null) phoneticSkeletons(cust) else emptySet(),
            )
        }.sortedBy { it.sortLabelLower }
    }

    /** Instant scorer over pre-indexed candidates — zero per-item string normalization or regex allocation! */
    fun <T> rankPreIndexed(
        indexed: List<PreIndexedCandidate<T>>,
        query: String,
    ): List<RankedAppMatch<T>> {
        val rawTrimmed = query.trim()
        if (rawTrimmed.isEmpty()) {
            return indexed.map { RankedAppMatch(it.item, 100, MatchLayer.DIRECT) }
        }
        val trimmed = rawTrimmed.trimEnd('.', ',', '!', '?', ';', ':').trim().ifEmpty { rawTrimmed }
        val qNorm = normalizePlain(trimmed)
        if (qNorm.isEmpty()) {
            return indexed.map { RankedAppMatch(it.item, 100, MatchLayer.DIRECT) }
        }
        val swappedQueries = swapKeyboardLayout(trimmed).filter { it != qNorm }
        val querySkeletons = (phoneticSkeletons(trimmed) + swappedQueries.flatMap { phoneticSkeletons(it) })
            .filter { it.length >= 2 }

        val matches = ArrayList<Pair<PreIndexedCandidate<T>, RankedAppMatch<T>>>(indexed.size)
        for (cand in indexed) {
            var bestScore = 0
            var bestLayer = MatchLayer.DIRECT

            fun consider(s: Int, layer: MatchLayer) {
                if (s > bestScore) {
                    bestScore = s
                    bestLayer = layer
                }
            }

            // Layer 1: Direct
            if (cand.normCustom != null) {
                val s = directTextScoreFast(qNorm, cand.normCustom, cand.customWords)
                if (s > 0) consider(s + 30, MatchLayer.DIRECT)
            }
            val sOrig = directTextScoreFast(qNorm, cand.normOriginal, cand.originalWords)
            if (sOrig > 0) consider(sOrig, MatchLayer.DIRECT)
            if (cand.pkgTail != null) {
                val sPkg = directTextScoreFast(qNorm, cand.pkgTail, emptyList())
                if (sPkg > 0) consider(sPkg - 40, MatchLayer.DIRECT)
            }

            // Layer 2: Keyboard Layout Swap
            for (swapped in swappedQueries) {
                if (cand.normCustom != null) {
                    val s = directTextScoreFast(swapped, cand.normCustom, cand.customWords)
                    if (s > 0) consider((s - 30).coerceAtLeast(100), MatchLayer.LAYOUT_SWAP)
                }
                val sSwapped = directTextScoreFast(swapped, cand.normOriginal, cand.originalWords)
                if (sSwapped > 0) consider((sSwapped - 60).coerceAtLeast(100), MatchLayer.LAYOUT_SWAP)
            }

            // Layer 3: Phonetic Skeletons
            if (querySkeletons.isNotEmpty()) {
                for (qSkel in querySkeletons) {
                    for (tSkel in cand.customSkeletons) {
                        val s = phoneticSkeletonScore(qSkel, tSkel)
                        if (s > 0) consider(s + 25, MatchLayer.PHONETIC)
                    }
                    for (tSkel in cand.originalSkeletons) {
                        val s = phoneticSkeletonScore(qSkel, tSkel)
                        if (s > 0) consider(s, MatchLayer.PHONETIC)
                    }
                }
            }

            if (bestScore > 0) {
                matches.add(cand to RankedAppMatch(cand.item, bestScore, bestLayer))
            }
        }

        matches.sortWith(
            compareByDescending<Pair<PreIndexedCandidate<T>, RankedAppMatch<T>>> { it.second.score }
                .thenBy { it.first.sortLabelLower },
        )
        return matches.map { it.second }
    }

    fun scoreCandidate(
        query: String,
        originalLabel: String,
        customLabel: String? = null,
        packageName: String? = null,
    ): Pair<Int, MatchLayer>? {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return 100 to MatchLayer.DIRECT
        val single = preIndex(
            items = listOf(Unit),
            originalLabel = { originalLabel },
            customLabel = { customLabel },
            packageName = { packageName },
        )
        val ranked = rankPreIndexed(single, trimmed).firstOrNull() ?: return null
        return ranked.score to ranked.layer
    }

    private fun directTextScoreFast(q: String, target: String, words: List<String>): Int {
        if (target.isEmpty() || q.isEmpty()) return 0
        if (target == q) return 1000
        if (target.startsWith(q)) return 940 - (target.length - q.length).coerceAtMost(40)

        if (words.any { it == q }) return 920
        if (words.any { it.startsWith(q) }) return 890

        val idx = target.indexOf(q)
        if (idx >= 0) return (820 - idx * 4).coerceAtLeast(700)

        if (q.length >= 3 && isOrderedSubsequence(q, target)) {
            val density = (q.length * 100) / target.length.coerceAtLeast(1)
            if (density >= 30) return 640 + density.coerceAtMost(50)
        }
        return 0
    }

    private fun phoneticSkeletonScore(qSkel: String, tSkel: String): Int {
        if (tSkel.isEmpty() || qSkel.isEmpty()) return 0
        if (tSkel == qSkel) return 870
        if (tSkel.startsWith(qSkel)) return 835 - (tSkel.length - qSkel.length).coerceAtMost(35)
        val idx = tSkel.indexOf(qSkel)
        if (idx >= 0 && qSkel.length >= 3) return (770 - idx * 5).coerceAtLeast(660)
        if (qSkel.length >= 4 && isOrderedSubsequence(qSkel, tSkel)) {
            val density = (qSkel.length * 100) / tSkel.length.coerceAtLeast(1)
            if (density >= 45) return 610 + (density / 3)
        }
        return 0
    }

    private fun isOrderedSubsequence(needle: String, haystack: String): Boolean {
        var ni = 0
        for (ch in haystack) {
            if (ch == needle[ni]) {
                ni++
                if (ni == needle.length) return true
            }
        }
        return false
    }

    fun <T> rankItems(
        items: Iterable<T>,
        query: String,
        originalLabel: (T) -> String,
        customLabel: (T) -> String? = { null },
        packageName: (T) -> String? = { null },
    ): List<RankedAppMatch<T>> {
        val indexed = preIndex(items, originalLabel, customLabel, packageName)
        return rankPreIndexed(indexed, query)
    }

    fun evaluateInlineMath(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        if (parseStickyNoteCommand(trimmed) != null) return null
        if (parsePhoneNumber(trimmed) != null) return null
        return Calculator.evaluate(trimmed)
    }

    fun parseStickyNoteCommand(input: String): StickyNoteCommand? {
        val trimmedStart = input.trimStart()
        if (trimmedStart.length < 3) return null
        val first = trimmedStart[0]
        if (first != '.' && first != '+') return null
        if (!trimmedStart[1].isWhitespace()) return null
        val body = trimmedStart.substring(2).trim()
        if (body.isEmpty()) return null
        return StickyNoteCommand(prefix = first, text = body)
    }

    private val PHONE_CANDIDATE_REGEX = Regex("""(?<!\d)(\+?\d[\d\s().\-]{6,22}\d)(?!\d)""")

    fun parsePhoneNumber(input: String): NormalizedPhone? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        if (trimmed.any { it.isLetter() || it in "*/%^=_" }) return null
        if ((trimmed.startsWith("+") || trimmed.startsWith(".")) && trimmed.getOrNull(1)?.isWhitespace() == true) {
            return null
        }
        val plusCount = trimmed.count { it == '+' }
        if (plusCount > 1 || (plusCount == 1 && !trimmed.startsWith('+'))) return null

        var openParens = 0
        for (ch in trimmed) {
            if (ch == '(') openParens++
            if (ch == ')') {
                openParens--
                if (openParens < 0) return null
            }
            if (openParens > 1) return null
        }
        if (openParens != 0) return null

        if (trimmed.any { !it.isDigit() && it !in "+ ()-." }) return null

        val hasLeadingPlus = trimmed.startsWith('+')
        val digits = trimmed.filter { it.isDigit() }
        if (digits.length !in 10..15) return null

        if (!hasLeadingPlus && " - " in trimmed && trimmed.count { it == '-' } == 1 && '(' !in trimmed) {
            return null
        }

        return normalizeDigitsToPhone(digits, hasLeadingPlus)
    }

    fun extractPhoneFromClipboard(clipText: String): NormalizedPhone? {
        val trimmed = clipText.trim()
        if (trimmed.isEmpty() || trimmed.length > 400) return null
        parsePhoneNumber(trimmed)?.let { return it }
        if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
            return null
        }
        for (match in PHONE_CANDIDATE_REGEX.findAll(trimmed)) {
            parsePhoneNumber(match.value)?.let { return it }
        }
        return null
    }

    private fun normalizeDigitsToPhone(digits: String, hasLeadingPlus: Boolean): NormalizedPhone? {
        val e164Digits: String = when {
            !hasLeadingPlus && digits.length == 11 && digits.startsWith('8') -> "7" + digits.substring(1)
            digits.length == 11 && digits.startsWith('7') -> digits
            !hasLeadingPlus && digits.length == 10 && digits[0] in "9438" -> "7$digits"
            hasLeadingPlus && digits.length in 10..15 && digits[0] != '0' -> digits
            !hasLeadingPlus && digits.length in 11..15 && digits[0] != '0' -> digits
            else -> return null
        }

        val formatted = if (e164Digits.length == 11 && e164Digits.startsWith('7')) {
            val area = e164Digits.substring(1, 4)
            val p1 = e164Digits.substring(4, 7)
            val p2 = e164Digits.substring(7, 9)
            val p3 = e164Digits.substring(9, 11)
            "+7 ($area) $p1-$p2-$p3"
        } else {
            "+$e164Digits"
        }

        return NormalizedPhone(
            e164 = "+$e164Digits",
            digitsWithoutPlus = e164Digits,
            displayFormatted = formatted,
        )
    }

    private val CONVERSATIONAL_PREFIXES = setOf(
        "как", "что", "где", "когда", "почему", "зачем", "сколько", "кто", "какой", "какая", "какие",
        "how", "what", "where", "when", "why", "who", "which",
    )

    /**
     * Smart heuristic deciding whether Google Play / F-Droid app-store search chips make sense
     * for [rawQuery] in Universal Search:
     * - Shows store buttons for 1..3 word plausible app names/keywords (`"telegram"`, `"яндекс музыка"`, `"vlc media player"`).
     * - Hides store buttons for >3 words, >34 characters, URLs/domains, emails, phone numbers,
     *   street addresses/coordinates, math expressions, sticky-note commands, or conversational questions.
     */
    fun shouldOfferAppStoreSearch(rawQuery: String): Boolean {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty() || trimmed.length > 34) return false
        if ('\n' in trimmed || '\r' in trimmed) return false
        if (trimmed.any { it in "?!,;" }) return false
        if (trimmed.startsWith("=")) return false
        if (parseStickyNoteCommand(trimmed) != null) return false
        if ('@' in trimmed || "://" in trimmed) return false

        val flat = trimmed.replace(Regex("\\s+"), " ")
        val words = flat.split(' ').filter { it.isNotEmpty() }
        if (words.isEmpty() || words.size > 3) return false

        if (words.size >= 3 && words.first().lowercase() in CONVERSATIONAL_PREFIXES) return false
        if (evaluateInlineMath(flat) != null) return false
        if (parsePhoneNumber(flat) != null) return false
        if (ClipboardAnalyzer.extractUrlFromText(flat) != null) return false
        if (ClipboardAnalyzer.extractLocationFromText(flat) != null) return false

        return words.any { w -> w.any { it.isLetterOrDigit() } }
    }
}
