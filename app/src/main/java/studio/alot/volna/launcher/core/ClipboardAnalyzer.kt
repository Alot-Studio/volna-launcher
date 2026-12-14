package studio.alot.volna.launcher.core

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.view.textclassifier.TextClassificationManager
import android.view.textclassifier.TextClassifier
import android.view.textclassifier.TextLinks
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URI
import java.net.URLDecoder
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

@Immutable
data class NormalizedEmail(
    val address: String,
    val domain: String,
    val subject: String = "",
    val body: String = "",
    val headerName: String = "",
)

@Immutable
data class NormalizedSocialHandle(
    val handleWithAt: String,
    val username: String,
)

@Immutable
data class ParsedUrlTarget(
    val url: String,
    val domain: String,
    val pathPreview: String = "",
    val isCustomScheme: Boolean = false,
)

@Immutable
data class NormalizedLocation(
    val displayTitle: String,
    val rawQuery: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
) {
    val isCoordinates: Boolean get() = latitude != null && longitude != null
}

@Immutable
sealed interface ClipboardInsight {
    val clipKey: String
    val clipHash: Int

    @Immutable
    data class Phone(
        override val clipKey: String,
        override val clipHash: Int,
        val phone: NormalizedPhone,
        val contact: ResolvedContact? = null,
    ) : ClipboardInsight

    @Immutable
    data class BankCard(
        override val clipKey: String,
        override val clipHash: Int,
        val card: NormalizedBankCard,
    ) : ClipboardInsight

    @Immutable
    data class Location(
        override val clipKey: String,
        override val clipHash: Int,
        val location: NormalizedLocation,
    ) : ClipboardInsight

    @Immutable
    data class Email(
        override val clipKey: String,
        override val clipHash: Int,
        val email: NormalizedEmail,
        val contact: ResolvedContact? = null,
    ) : ClipboardInsight

    @Immutable
    data class SocialHandle(
        override val clipKey: String,
        override val clipHash: Int,
        val handle: NormalizedSocialHandle,
    ) : ClipboardInsight

    @Immutable
    data class Url(
        override val clipKey: String,
        override val clipHash: Int,
        val url: String,
        val domain: String,
    ) : ClipboardInsight

    @Immutable
    data class TextSnippet(
        override val clipKey: String,
        override val clipHash: Int,
        val fullText: String,
        val preview: String,
    ) : ClipboardInsight
}

/**
 * Smart Foreground Clipboard Analyzer.
 *
 * - Recognizes Phone Numbers, GPS Coordinates & Street Addresses (deterministic RU/EN + Android System `TextClassifier`
 *   `TYPE_ADDRESS`), URLs, and AI Text Snippets.
 * - Keeps temporary clipboard widget visible for **5 minutes** (`AUTO_HIDE_MS = 5 * 60_000L`) or until
 *   explicitly closed via the `×` button / swipe.
 * - Re-copying the exact same number, address, or coordinates generates a fresh `clipKey` so it always reappears.
 */
object ClipboardAnalyzer {
    const val AUTO_HIDE_MS = 5 * 60_000L // 5 minutes
    private const val MAX_CLIP_AGE_MS = 5 * 60_000L
    private const val MIN_AI_SNIPPET_LENGTH = 16

    private val EXPLICIT_HTTP_URL_REGEX = Regex(
        """^https?://(?:[a-zA-Z0-9а-яА-ЯёЁ-]+\.)+[a-zA-Zа-яА-ЯёЁ0-9-]{2,24}(?::\d{2,5})?(?:[/?#][^\s<>"]*)?$""",
        RegexOption.IGNORE_CASE,
    )

    private val CUSTOM_DEEPLINK_SCHEME_REGEX = Regex(
        """^([a-zA-Z][a-zA-Z0-9+.\-]{1,31})://([^\s<>"]+)$""",
    )

    private val NON_APP_DEEPLINK_SCHEMES = setOf(
        "http", "https", "mailto", "tel", "sms", "smsto", "mmsto",
        "geo", "file", "content", "javascript", "data", "about", "blob",
    )

    private val WWW_DOMAIN_URL_REGEX = Regex(
        """^www\.(?:[a-zA-Z0-9а-яА-ЯёЁ-]+\.)+[a-zA-Zа-яА-ЯёЁ]{2,24}(?::\d{2,5})?(?:[/?#][^\s<>"]*)?$""",
        RegexOption.IGNORE_CASE,
    )

    private val BARE_DOMAIN_URL_REGEX = Regex(
        """^((?:[a-zA-Z0-9а-яА-ЯёЁ-]+\.)+([a-zA-Z]{2,18}|рф|рус|бел|укр|қаз|онлайн|сайт|москва))(?::\d{2,5})?([/?#][^\s<>"]*)?$""",
        RegexOption.IGNORE_CASE,
    )

    private val KNOWN_BARE_TLDS = setOf(
        // CIS & Cyrillic
        "ru", "рф", "рус", "москва", "онлайн", "сайт", "su", "by", "бел", "kz", "қаз",
        "uz", "ua", "укр", "am", "ge", "az", "kg", "md", "tj", "tm",
        // Global, Tech, Studio & Product TLDs
        "com", "org", "net", "io", "ai", "dev", "app", "studio", "pro", "tech", "me", "co",
        "info", "biz", "xyz", "online", "site", "store", "shop", "cloud", "design", "art",
        "team", "work", "page", "link", "live", "media", "news", "club", "space", "world",
        "today", "digital", "systems", "solutions", "tools", "codes", "software", "games",
        "gg", "tv", "fm", "cc", "to", "ly", "gl", "be", "sh", "so", "is", "it", "vc", "la",
        "ws", "edu", "gov", "mil", "int",
        // Major Country TLDs
        "uk", "de", "fr", "es", "nl", "pl", "cz", "sk", "ch", "at", "se", "no", "fi", "dk",
        "pt", "gr", "tr", "il", "ae", "in", "cn", "jp", "kr", "sg", "hk", "tw", "au", "nz",
        "ca", "us", "br", "mx", "ar",
    )

    // 1. geo:55.7558,37.6173(?z=16&q=...)
    private val GEO_URI_REGEX = Regex(
        """^geo:\s*([+-]?\d{1,2}(?:\.\d+)?)\s*,\s*([+-]?\d{1,3}(?:\.\d+)?)(?:\?.*)?$""",
        RegexOption.IGNORE_CASE,
    )

    // 2. Decimal coordinates: "55.755826, 37.617300" / "55.755826 37.617300" / "55,755826; 37,617300" / "55.75° N, 37.61° E"
    private val DECIMAL_COORD_DOT_REGEX = Regex(
        """^\s*([NSСЮ]?)\s*([+-]?\d{1,2}\.\d{2,8})\s*°?\s*([NSСЮ]|с\.?\s*ш\.?|ю\.?\s*ш\.?)?\s*[,;/\s]\s*([EWВЗ]?)\s*([+-]?\d{1,3}\.\d{2,8})\s*°?\s*([EWВЗ]|в\.?\s*д\.?|з\.?\s*д\.?)?\s*$""",
        RegexOption.IGNORE_CASE,
    )

    private val DECIMAL_COORD_COMMA_REGEX = Regex(
        """^\s*([+-]?\d{1,2},\d{3,8})\s*[;/\s]\s*([+-]?\d{1,3},\d{3,8})\s*$""",
    )

    // 3. DMS coordinates: 55°45'21"N 37°37'02"E / 55°45′20.9″ с.ш., 37°37′02.3″ в.д.
    private val DMS_COORD_REGEX = Regex(
        """^\s*([NSСЮ]?)\s*(\d{1,2})\s*[°º]\s*(\d{1,2})\s*['′’]\s*(\d{1,2}(?:[.,]\d+)?)?\s*(?:["″”])?\s*([NSСЮ]|с\.?\s*ш\.?|ю\.?\s*ш\.?)[\s,;]+([EWВЗ]?)\s*(\d{1,3})\s*[°º]\s*(\d{1,2})\s*['′’]\s*(\d{1,2}(?:[.,]\d+)?)?\s*(?:["″”])?\s*([EWВЗ]|в\.?\s*д\.?|з\.?\s*д\.?)\s*$""",
        RegexOption.IGNORE_CASE,
    )

    // 4. Russian street / locality address markers + house number
    private val RU_STREET_MARKER_REGEX = Regex(
        """(?:^|[\s,.;])(?:ул\.|улица|пр-?кт\.?|пр-?т\.?|просп\.|проспект|пер\.|переулок|б-р\.?|бульвар|наб\.|набережная|ш\.|шоссе|пл\.|площадь|проезд|аллея|линия|мкр\.?|микрорайон|кв-л\.?|квартал|тупик|тракт)(?=[\s,.])""",
        RegexOption.IGNORE_CASE,
    )

    private val RU_CITY_AND_HOUSE_REGEX = Regex(
        """(?:^|[\s,])(?:г\.|город|пос\.|пгт\.?|с\.|село|дер\.|деревня)\s*[А-ЯЁа-яё-]{3,}.*(?:,|\s)(?:д\.|дом|корп\.|стр\.|вл\.)\s*\d""",
        RegexOption.IGNORE_CASE,
    )

    private val RU_POSTAL_CODE_REGEX = Regex("""(?:^|[\s,])\d{6}(?:[\s,])""")

    private val HOUSE_NUMBER_TOKEN_REGEX = Regex(
        """(?:(?:д\.|дом|стр\.|корп\.|к\.|вл\.)\s*\d{1,4}[А-Яа-яA-Za-z0-9/-]*|(?:,|\s)\d{1,4}(?:[А-Яа-яA-Za-z]|/\d{1,3}|-\d{1,3})?(?:$|[\s,.;]))""",
        RegexOption.IGNORE_CASE,
    )

    // 5. International street addresses (e.g. "221B Baker St, London", "1600 Amphitheatre Pkwy")
    private val EN_STREET_ADDRESS_REGEX = Regex(
        """^\d{1,5}[A-Za-z]?\s+[A-Za-z0-9.'\s-]{3,60}\b(?:Street|St\.?|Avenue|Ave\.?|Boulevard|Blvd\.?|Road|Rd\.?|Drive|Dr\.?|Lane|Ln\.?|Parkway|Pkwy\.?|Way|Court|Ct\.?|Place|Pl\.?|Square|Sq\.?)\b.*$""",
        RegexOption.IGNORE_CASE,
    )

    private val _activeInsight = MutableStateFlow<ClipboardInsight?>(null)
    val activeInsight: StateFlow<ClipboardInsight?> = _activeInsight

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var hideJob: Job? = null

    private val dismissedClipKeys = LinkedHashSet<String>()
    private val clipGeneration = AtomicLong(1L)

    @Volatile
    private var listenerRegistered = false

    @Volatile
    private var internalCopyText: String? = null

    @Volatile
    private var internalCopyAtMs: Long = 0L

    fun ensureClipListener(context: Context) {
        if (listenerRegistered) return
        val appCtx = context.applicationContext
        val cm = appCtx.getSystemService(ClipboardManager::class.java) ?: return
        synchronized(this) {
            if (listenerRegistered) return
            cm.addPrimaryClipChangedListener {
                clipGeneration.incrementAndGet()
            }
            listenerRegistered = true
        }
    }

    /** Copies text to clipboard from inside the launcher without re-triggering the clipboard pill. */
    fun copyInternal(context: Context, label: String, text: String) {
        val clean = text.trim()
        internalCopyText = clean
        internalCopyAtMs = System.currentTimeMillis()
        runCatching {
            context.getSystemService(ClipboardManager::class.java)
                ?.setPrimaryClip(ClipData.newPlainText(label, text))
        }
    }

    /**
     * Pure deterministic coordinate + Russian/international street address recognizer (100% unit-testable on JVM).
     */
    /**
     * Deterministic single-token URL & bare-domain recognizer shared by both the Home Clipboard Pill
     * and Universal Search (`https://alot.studio`, `alot.studio/docs`, `ya.ru`, `t.me/volna`, `.рф`, etc.).
     */
    private val EMAIL_CORE_REGEX = Regex(
        """^([a-zA-Z0-9а-яА-ЯёЁ._%+\-]{1,64})@((?:[a-zA-Z0-9а-яА-ЯёЁ\-]+\.)+(?:[a-zA-Z]{2,24}|рф|рус|бел|укр|қаз|онлайн|сайт|москва))$""",
        RegexOption.IGNORE_CASE,
    )

    private val HEADER_ANGLE_EMAIL_REGEX = Regex(
        """^([^<>\r\n]{0,72})<\s*([^<>\s]+@[^<>\s]+)\s*>$""",
    )

    private val SOCIAL_HANDLE_USERNAME_REGEX = Regex(
        """^[a-zA-Z0-9_][a-zA-Z0-9._\-]{1,35}$""",
    )

    /**
     * Pure deterministic `@username` recognizer shared by both Home Clipboard Pill and Universal Search:
     * matches `@durov`, `@alot_studio`, `@ivan.petrov` (never matching email addresses like `mail@mail.ru`).
     */
    fun extractSocialHandleFromText(rawText: String): NormalizedSocialHandle? {
        val trimmed = rawText.trim()
            .trimEnd(',', ';', '!', '?', '.')
            .removeSurrounding("\"", "\"")
            .removeSurrounding("«", "»")
            .trimEnd(',', ';', '!', '?', '.')
        if (trimmed.length < 3 || trimmed.length > 40) return null
        if (!trimmed.startsWith('@')) return null
        val candidate = trimmed.substring(1).trimEnd('.')
        if (candidate.length < 2 || candidate.any { it.isWhitespace() }) return null
        if ('@' in candidate || '/' in candidate || ".." in candidate) return null
        if (!SOCIAL_HANDLE_USERNAME_REGEX.matches(candidate)) return null
        return NormalizedSocialHandle(
            handleWithAt = "@$candidate",
            username = candidate,
        )
    }

    /**
     * Pure deterministic email & `mailto:` recognizer shared by both the Home Clipboard Pill and Universal Search:
     * supports `mail@mail.ru`, `mailto:mail@mail.ru?subject=...&body=...`, `<mail@mail.ru>`,
     * `"Иван Петров <ivan@company.ru>"`, and Cyrillic IDN addresses (`привет@почта.рф`).
     */
    fun extractEmailFromText(rawText: String): NormalizedEmail? {
        val trimmed = rawText.trim()
            .removeSurrounding("\"", "\"")
            .removeSurrounding("«", "»")
            .trimEnd(',', ';')
        if (trimmed.length < 5 || trimmed.length > 512) return null
        if ('\n' in trimmed || '\r' in trimmed) return null

        var candidate = trimmed
        var headerName = ""
        var subject = ""
        var body = ""

        val angleMatch = HEADER_ANGLE_EMAIL_REGEX.matchEntire(candidate)
        if (angleMatch != null) {
            headerName = angleMatch.groupValues[1].trim().trim('"', '\'', '«', '»')
            candidate = angleMatch.groupValues[2].trim()
        }

        if (candidate.startsWith("mailto:", ignoreCase = true)) {
            val afterScheme = candidate.substring(7).trim()
            val addrPart = afterScheme.substringBefore('?').trim()
            val queryPart = afterScheme.substringAfter('?', "")
            candidate = runCatching { URLDecoder.decode(addrPart, "UTF-8") }.getOrDefault(addrPart).trim()
            if (queryPart.isNotEmpty()) {
                queryPart.split('&').forEach { pair ->
                    val k = pair.substringBefore('=').lowercase(Locale.ROOT)
                    val rawV = pair.substringAfter('=', "")
                    val decoded = runCatching { URLDecoder.decode(rawV, "UTF-8") }.getOrDefault(rawV)
                    when (k) {
                        "subject" -> subject = decoded
                        "body" -> body = decoded
                    }
                }
            }
        }

        if (candidate.any { it.isWhitespace() }) return null
        val m = EMAIL_CORE_REGEX.matchEntire(candidate) ?: return null
        val local = m.groupValues[1]
        val domain = m.groupValues[2].lowercase(Locale.ROOT)
        if (local.startsWith('.') || local.endsWith('.') || ".." in local || ".." in domain) return null

        return NormalizedEmail(
            address = "$local@$domain",
            domain = domain,
            subject = subject,
            body = body,
            headerName = headerName,
        )
    }

    fun extractUrlFromText(rawText: String): ParsedUrlTarget? {
        val cleaned = rawText.trim()
            .removeSurrounding("<", ">")
            .removeSurrounding(""", """)
            .trimEnd(',', ';')
        if (cleaned.length < 4 || cleaned.length > 2048) return null
        if (cleaned.any { it.isWhitespace() }) return null

        val customSchemeMatch = CUSTOM_DEEPLINK_SCHEME_REGEX.matchEntire(cleaned)
        if (customSchemeMatch != null) {
            val schemeLow = customSchemeMatch.groupValues[1].lowercase(Locale.ROOT)
            if (schemeLow !in NON_APP_DEEPLINK_SCHEMES) {
                val rest = customSchemeMatch.groupValues[2]
                val authority = rest.substringBefore('/').substringBefore('?').substringBefore('#')
                val displayHost = if (authority.isNotBlank()) "$schemeLow://$authority" else "$schemeLow://"
                val rawTail = rest.removePrefix(authority)
                val preview = if (rawTail.length > 44) rawTail.take(43) + "…" else rawTail
                return ParsedUrlTarget(
                    url = cleaned,
                    domain = displayHost,
                    pathPreview = preview,
                    isCustomScheme = true,
                )
            }
        }

        val prePath = cleaned.substringBefore('/').substringBefore('?').substringBefore('#')
        if ('@' in prePath) return null // Email address, not a web URL

        val isExplicitHttp = EXPLICIT_HTTP_URL_REGEX.matches(cleaned)
        val isWww = !isExplicitHttp && WWW_DOMAIN_URL_REGEX.matches(cleaned)
        val bareMatch = if (!isExplicitHttp && !isWww) BARE_DOMAIN_URL_REGEX.matchEntire(cleaned) else null

        if (!isExplicitHttp && !isWww) {
            val m = bareMatch ?: return null
            val hostPart = m.groupValues[1]
            val tld = m.groupValues[2].lowercase(Locale.ROOT)
            val pathPart = m.groupValues[3]
            // Reject purely numeric dotted strings like "12.50" or IPv4 without http://
            if (hostPart.all { it.isDigit() || it == '.' }) return null
            // Accept if TLD is in our rich TLD set, OR if there's an explicit URL path/query like "mysite.custom/docs"
            if (tld !in KNOWN_BARE_TLDS && pathPart.isEmpty()) return null
        }

        val normalizedUrl = if (cleaned.startsWith("http://", true) || cleaned.startsWith("https://", true)) {
            cleaned
        } else {
            "https://$cleaned"
        }

        val parsedUri = runCatching { URI(normalizedUrl) }.getOrNull()
        val host = (parsedUri?.host ?: prePath.removePrefix("http://").removePrefix("https://").substringBefore(':'))
            .removePrefix("www.")
            .takeIf { it.isNotBlank() && '.' in it }
            ?: return null

        val rawTail = buildString {
            val p = parsedUri?.rawPath.orEmpty()
            if (p.isNotEmpty() && p != "/") append(p)
            val q = parsedUri?.rawQuery.orEmpty()
            if (q.isNotEmpty()) append('?').append(q)
        }
        val pathPreview = if (rawTail.length > 44) rawTail.take(43) + "…" else rawTail

        return ParsedUrlTarget(
            url = normalizedUrl,
            domain = host,
            pathPreview = pathPreview,
        )
    }

    fun extractLocationFromText(rawText: String): NormalizedLocation? {
        val trimmed = rawText.trim()
        if (trimmed.length < 6 || trimmed.length > 240) return null
        val lines = trimmed.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty() || lines.size > 3) return null
        val oneLine = lines.joinToString(", ")

        if (oneLine.startsWith("http://", true) || oneLine.startsWith("https://", true)) return null
        if (RuEnSearchMatcher.extractPhoneFromClipboard(oneLine) != null) return null

        // A. Coordinates (geo:, decimal degrees, DMS)
        extractCoordinates(oneLine)?.let { return it }

        // B. Street address (Russian & International)
        val hasLetters = oneLine.any { it.isLetter() }
        if (!hasLetters) return null

        val isRuStreet = RU_STREET_MARKER_REGEX.containsMatchIn(oneLine) && HOUSE_NUMBER_TOKEN_REGEX.containsMatchIn(oneLine)
        val isRuCityHouse = RU_CITY_AND_HOUSE_REGEX.containsMatchIn(oneLine)
        val isRuPostalAddress = RU_POSTAL_CODE_REGEX.containsMatchIn(oneLine) &&
            HOUSE_NUMBER_TOKEN_REGEX.containsMatchIn(oneLine) &&
            oneLine.count { it == ',' } >= 2
        val isEnStreet = EN_STREET_ADDRESS_REGEX.matches(oneLine)

        if (isRuStreet || isRuCityHouse || isRuPostalAddress || isEnStreet) {
            val preview = if (oneLine.length > 74) oneLine.take(73) + "…" else oneLine
            return NormalizedLocation(
                displayTitle = preview,
                rawQuery = oneLine,
            )
        }
        return null
    }

    fun extractCoordinates(input: String): NormalizedLocation? {
        val clean = input.trim()

        GEO_URI_REGEX.matchEntire(clean)?.let { m ->
            val lat = m.groupValues[1].toDoubleOrNull() ?: return@let
            val lon = m.groupValues[2].toDoubleOrNull() ?: return@let
            return buildValidatedCoordinates(lat, lon)
        }

        DECIMAL_COORD_DOT_REGEX.matchEntire(clean)?.let { m ->
            val dirLat = (m.groupValues[1] + m.groupValues[3]).trim()
            val rawLatStr = m.groupValues[2]
            val dirLon = (m.groupValues[4] + m.groupValues[6]).trim()
            val rawLonStr = m.groupValues[5]
            val hasExplicitMarker = dirLat.isNotEmpty() || dirLon.isNotEmpty() || clean.contains('°')
            val latDecimals = rawLatStr.substringAfter('.', "").length
            val lonDecimals = rawLonStr.substringAfter('.', "").length
            if (!hasExplicitMarker && (latDecimals < 3 || lonDecimals < 3)) return@let

            var lat = rawLatStr.toDoubleOrNull() ?: return@let
            var lon = rawLonStr.toDoubleOrNull() ?: return@let
            if (isSouthHemisphere(dirLat) && lat > 0) lat = -lat
            if (isWestHemisphere(dirLon) && lon > 0) lon = -lon
            return buildValidatedCoordinates(lat, lon)
        }

        DECIMAL_COORD_COMMA_REGEX.matchEntire(clean)?.let { m ->
            val lat = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return@let
            val lon = m.groupValues[2].replace(',', '.').toDoubleOrNull() ?: return@let
            return buildValidatedCoordinates(lat, lon)
        }

        DMS_COORD_REGEX.matchEntire(clean)?.let { m ->
            val dirLat = (m.groupValues[1] + m.groupValues[5]).trim()
            val latDeg = m.groupValues[2].toDoubleOrNull() ?: return@let
            val latMin = m.groupValues[3].toDoubleOrNull() ?: return@let
            val latSec = m.groupValues[4].replace(',', '.').toDoubleOrNull() ?: 0.0

            val dirLon = (m.groupValues[6] + m.groupValues[10]).trim()
            val lonDeg = m.groupValues[7].toDoubleOrNull() ?: return@let
            val lonMin = m.groupValues[8].toDoubleOrNull() ?: return@let
            val lonSec = m.groupValues[9].replace(',', '.').toDoubleOrNull() ?: 0.0

            if (latMin >= 60.0 || latSec >= 60.0 || lonMin >= 60.0 || lonSec >= 60.0) return@let
            var lat = latDeg + latMin / 60.0 + latSec / 3600.0
            var lon = lonDeg + lonMin / 60.0 + lonSec / 3600.0
            if (isSouthHemisphere(dirLat)) lat = -lat
            if (isWestHemisphere(dirLon)) lon = -lon
            return buildValidatedCoordinates(lat, lon)
        }

        return null
    }

    private fun isSouthHemisphere(marker: String): Boolean {
        val low = marker.lowercase(Locale.ROOT)
        return low.startsWith("s") || low.startsWith("ю")
    }

    private fun isWestHemisphere(marker: String): Boolean {
        val low = marker.lowercase(Locale.ROOT)
        return low.startsWith("w") || low.startsWith("з")
    }

    private fun buildValidatedCoordinates(lat: Double, lon: Double): NormalizedLocation? {
        if (!lat.isFinite() || !lon.isFinite()) return null
        if (lat < -90.0 || lat > 90.0 || lon < -180.0 || lon > 180.0) return null
        val formatted = String.format(Locale.US, "%.6f, %.6f", lat, lon)
            .replace(Regex("""(\.\d{4,}?)0+(?=,|$)"""), "$1")
        return NormalizedLocation(
            displayTitle = formatted,
            rawQuery = String.format(Locale.US, "%.6f, %.6f", lat, lon),
            latitude = lat,
            longitude = lon,
        )
    }

    /**
     * Queries Android's native OS `TextClassificationManager` (`TextClassifier.TYPE_ADDRESS`, API 28+)
     * on a background thread so system-recognized addresses without standard abbreviations also trigger Maps!
     */
    private fun detectSystemClassifiedAddress(context: Context, rawText: String): NormalizedLocation? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null
        val trimmed = rawText.trim()
        if (trimmed.length < 8 || trimmed.length > 220 || trimmed.lines().size > 3) return null
        return runCatching {
            val tcm = context.getSystemService(TextClassificationManager::class.java) ?: return null
            val classifier = tcm.textClassifier
            if (classifier == TextClassifier.NO_OP) return null

            val config = TextClassifier.EntityConfig.Builder()
                .setIncludedTypes(listOf(TextClassifier.TYPE_ADDRESS))
                .build()
            val request = TextLinks.Request.Builder(trimmed)
                .setEntityConfig(config)
                .build()
            val links = classifier.generateLinks(request)
            for (link in links.links) {
                val score = link.getConfidenceScore(TextClassifier.TYPE_ADDRESS)
                val spanLen = link.end - link.start
                if (score >= 0.62f && spanLen >= (trimmed.length * 0.50f).toInt().coerceAtLeast(8)) {
                    val matched = trimmed.substring(link.start, link.end)
                        .replace(Regex("\\s+"), " ")
                        .trim()
                    val preview = if (matched.length > 74) matched.take(73) + "…" else matched
                    return NormalizedLocation(displayTitle = preview, rawQuery = matched)
                }
            }
            null
        }.getOrNull()
    }

    private val BANK_CARD_CANDIDATE_REGEX = Regex(
        """(?<![+\d])(\d[\d \t\u00A0-]{13,25}\d)(?!\d)""",
    )

    fun passesLuhnChecksum(digits: String): Boolean {
        if (digits.length !in 15..19 || !digits.all { it.isDigit() }) return false
        if (digits.toSet().size <= 1) return false
        var sum = 0
        var doubleDigit = false
        for (i in digits.lastIndex downTo 0) {
            var n = digits[i] - '0'
            if (doubleDigit) {
                n *= 2
                if (n > 9) n -= 9
            }
            sum += n
            doubleDigit = !doubleDigit
        }
        return sum % 10 == 0
    }

    fun detectCardNetworkName(digits: String): String? {
        if (digits.length < 15) return null
        val p2 = digits.take(2).toIntOrNull() ?: return null
        val p4 = digits.take(4).toIntOrNull() ?: return null
        return when {
            p4 in 2200..2204 && digits.length in 16..19 -> "Мир"
            digits.startsWith("4") && digits.length in 16..19 -> "Visa"
            (p2 in 51..55 || p4 in 2221..2720) && digits.length == 16 -> "Mastercard"
            digits.startsWith("62") && digits.length in 16..19 -> "UnionPay"
            (p2 == 50 || p2 in 56..69) && digits.length in 16..19 -> "Maestro"
            (p2 == 34 || p2 == 37) && digits.length == 15 -> "Amex"
            p4 in 3528..3589 && digits.length in 16..19 -> "JCB"
            else -> null
        }
    }

    fun extractBankCardFromText(rawText: String): NormalizedBankCard? {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty() || trimmed.length > 160) return null
        if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) return null

        val match = BANK_CARD_CANDIDATE_REGEX.find(trimmed) ?: return null
        // Avoid classifying texts with multiple distinct long numbers or URLs
        val digits = buildString(20) {
            for (ch in match.value) {
                if (ch.isDigit()) append(ch)
            }
        }
        if (digits.length !in 15..19) return null
        val network = detectCardNetworkName(digits) ?: return null
        if (!passesLuhnChecksum(digits)) return null

        val formatted = digits.chunked(4).joinToString(" ")
        val masked = if (digits.length >= 16) {
            "${digits.take(4)} ${digits.substring(4, 6)}•• •••• ${digits.takeLast(4)}"
        } else {
            "${digits.take(4)} •••• ${digits.takeLast(4)}"
        }
        return NormalizedBankCard(
            digits = digits,
            formattedGroups = formatted,
            maskedPreview = masked,
            networkName = network,
        )
    }

    fun classifyText(rawText: String, clipInstanceToken: String = "0"): ClipboardInsight? {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty() || trimmed.length > 4000) return null
        val hash = stableHash(trimmed)
        val key = "$clipInstanceToken:$hash"

        extractBankCardFromText(trimmed)?.let { card ->
            return ClipboardInsight.BankCard(clipKey = key, clipHash = hash, card = card)
        }

        RuEnSearchMatcher.extractPhoneFromClipboard(trimmed)?.let { phone ->
            return ClipboardInsight.Phone(clipKey = key, clipHash = hash, phone = phone)
        }

        extractEmailFromText(trimmed)?.let { email ->
            return ClipboardInsight.Email(clipKey = key, clipHash = hash, email = email)
        }

        extractSocialHandleFromText(trimmed)?.let { handle ->
            return ClipboardInsight.SocialHandle(clipKey = key, clipHash = hash, handle = handle)
        }

        extractLocationFromText(trimmed)?.let { loc ->
            return ClipboardInsight.Location(clipKey = key, clipHash = hash, location = loc)
        }

        extractUrlFromText(trimmed)?.let { parsed ->
            return ClipboardInsight.Url(clipKey = key, clipHash = hash, url = parsed.url, domain = parsed.domain)
        }

        if (trimmed.length >= MIN_AI_SNIPPET_LENGTH) {
            val oneLine = trimmed.replace(Regex("\\s+"), " ")
            val preview = if (oneLine.length > 76) oneLine.take(75) + "…" else oneLine
            return ClipboardInsight.TextSnippet(clipKey = key, clipHash = hash, fullText = trimmed, preview = preview)
        }

        return null
    }

    internal fun shouldShowClipKey(clipKey: String, dismissed: Set<String>): Boolean =
        clipKey !in dismissed

    fun onForegroundWindowFocused(context: Context) {
        ensureClipListener(context)
        val cm = context.getSystemService(ClipboardManager::class.java) ?: return
        if (!cm.hasPrimaryClip()) return

        val clip = runCatching { cm.primaryClip }.getOrNull() ?: return
        if (clip.itemCount <= 0) return
        val raw = runCatching { clip.getItemAt(0)?.coerceToText(context)?.toString() }
            .getOrNull()?.trim().orEmpty()
        if (raw.isEmpty()) return

        val now = System.currentTimeMillis()
        if (raw == internalCopyText && now - internalCopyAtMs < 3_000L) return

        val sysTimestamp = runCatching { cm.primaryClipDescription?.timestamp ?: 0L }.getOrDefault(0L)
        if (sysTimestamp > 0L && now - sysTimestamp > MAX_CLIP_AGE_MS) {
            if (_activeInsight.value != null) _activeInsight.value = null
            return
        }

        val gen = clipGeneration.get()
        val instanceToken = if (sysTimestamp > 0L) "ts_${sysTimestamp}_g$gen" else "gen_$gen"
        val hash = stableHash(raw)
        val expectedClipKey = "$instanceToken:$hash"
        if (!shouldShowClipKey(expectedClipKey, dismissedClipKeys)) return
        if (_activeInsight.value?.clipKey == expectedClipKey) return

        val remainingMs = if (sysTimestamp > 0L) {
            (AUTO_HIDE_MS - (now - sysTimestamp).coerceAtLeast(0L)).coerceIn(5_000L, AUTO_HIDE_MS)
        } else {
            AUTO_HIDE_MS
        }

        scope.launch {
            val initial = classifyText(raw, instanceToken)
            val resolved = when (initial) {
                is ClipboardInsight.BankCard -> {
                    val reactCfg = WaveStateRepository.state.value.clipboardReactions
                    if (!reactCfg.bankCardTransfers) {
                        null
                    } else {
                        val hasCardShortcuts = withContext(Dispatchers.IO) {
                            BankTransferShortcuts.detectTransferTargets(
                                context = context,
                                kind = BankTransferKind.BY_CARD,
                                disabledPackages = reactCfg.disabledBankPackages,
                            ).isNotEmpty()
                        }
                        if (hasCardShortcuts) initial else null
                    }
                }

                is ClipboardInsight.Phone -> {
                    val contact = withContext(Dispatchers.IO) {
                        ContactResolver.resolveByPhone(context, initial.phone)
                    }
                    initial.copy(contact = contact)
                }

                is ClipboardInsight.Email -> {
                    val contact = withContext(Dispatchers.IO) {
                        ContactResolver.resolveByEmail(context, initial.email.address)
                    }
                    initial.copy(contact = contact)
                }

                is ClipboardInsight.Url -> {
                    val isHttp = initial.url.startsWith("http://", ignoreCase = true) ||
                        initial.url.startsWith("https://", ignoreCase = true)
                    if (isHttp) {
                        initial
                    } else {
                        val hasNativeApp = withContext(Dispatchers.IO) {
                            ExternalRouters.detectDeepLinkHandlerApps(context, initial.url).isNotEmpty()
                        }
                        if (hasNativeApp) initial else null
                    }
                }

                is ClipboardInsight.TextSnippet -> {
                    val sysLoc = withContext(Dispatchers.Default) {
                        detectSystemClassifiedAddress(context, initial.fullText)
                    }
                    if (sysLoc != null) {
                        ClipboardInsight.Location(clipKey = initial.clipKey, clipHash = initial.clipHash, location = sysLoc)
                    } else {
                        initial
                    }
                }

                null -> {
                    // Short 8..15 char addresses that didn't hit MIN_AI_SNIPPET_LENGTH can still be checked by system TextClassifier
                    val sysLoc = withContext(Dispatchers.Default) {
                        detectSystemClassifiedAddress(context, raw)
                    }
                    sysLoc?.let { ClipboardInsight.Location(clipKey = expectedClipKey, clipHash = hash, location = it) }
                }

                else -> initial
            } ?: return@launch

            _activeInsight.value = resolved
            scheduleAutoHide(resolved.clipKey, remainingMs)
        }
    }

    fun dismissCurrent() {
        _activeInsight.value?.let { current ->
            dismissedClipKeys.add(current.clipKey)
            while (dismissedClipKeys.size > 128) {
                val first = dismissedClipKeys.iterator().next()
                dismissedClipKeys.remove(first)
            }
        }
        hideJob?.cancel()
        _activeInsight.value = null
    }

    private fun scheduleAutoHide(expectedKey: String, durationMs: Long) {
        hideJob?.cancel()
        hideJob = scope.launch {
            delay(durationMs)
            if (_activeInsight.value?.clipKey == expectedKey) {
                dismissedClipKeys.add(expectedKey)
                _activeInsight.value = null
            }
        }
    }

    private fun stableHash(text: String): Int = text.trim().hashCode()
}
