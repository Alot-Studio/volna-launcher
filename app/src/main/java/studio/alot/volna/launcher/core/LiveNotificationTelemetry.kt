package studio.alot.volna.launcher.core

import android.app.Notification
import android.app.PendingIntent
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import java.util.Locale

enum class ManeuverDirection {
    STRAIGHT,
    LEFT,
    SLIGHT_LEFT,
    SHARP_LEFT,
    RIGHT,
    SLIGHT_RIGHT,
    SHARP_RIGHT,
    UTURN,
    ROUNDABOUT,
    ARRIVED,
}

@Immutable
data class RouteTrafficSegment(
    val weight: Float,
    val colorArgb: Long,
)

@Immutable
data class LiveQuickAction(
    val title: String,
    val actionIntent: PendingIntent?,
    val isDestructive: Boolean = false,
)

@Immutable
data class ActiveNavigationState(
    val key: String,
    val packageName: String,
    val appName: String,
    val brandTint: Color,
    val distanceStep: String?,
    val primaryInstruction: String,
    val secondaryDetail: String?,
    val nextTurnOrLaneHint: String?,
    val roadAlertBadge: String?,
    val transitBadge: String?,
    val remainingDuration: String?,
    val remainingDistance: String?,
    val arrivalTime: String?,
    val etaSummary: String?,
    val maneuver: ManeuverDirection,
    val maneuverBitmap: ImageBitmap?,
    val laneBitmap: ImageBitmap?,
    val appIcon: ImageBitmap?,
    val routeProgress: Float?,
    val trafficSegments: List<RouteTrafficSegment> = emptyList(),
    val postTimeMs: Long,
    val contentIntent: PendingIntent?,
    val autoCancel: Boolean = false,
    val actions: List<LiveQuickAction> = emptyList(),
)

@Immutable
data class ActiveDownloadItem(
    val key: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val detailLine: String,
    val progressPercent: Int?,
    val progressFraction: Float?,
    val isIndeterminate: Boolean,
    val postTimeMs: Long,
    val appIcon: ImageBitmap?,
    val contentIntent: PendingIntent?,
    val autoCancel: Boolean = false,
    val actions: List<LiveQuickAction> = emptyList(),
)

data class ParsedNavigationFields(
    val brandTintArgb: Long,
    val defaultAppName: String,
    val distanceStep: String?,
    val primaryInstruction: String,
    val secondaryDetail: String?,
    val nextTurnOrLaneHint: String?,
    val roadAlertBadge: String?,
    val transitBadge: String?,
    val remainingDuration: String?,
    val remainingDistance: String?,
    val arrivalTime: String?,
    val etaSummary: String?,
    val maneuver: ManeuverDirection,
    val routeProgress: Float?,
)

data class ParsedDownloadFields(
    val title: String,
    val detailLine: String,
    val progressPercent: Int?,
    val progressFraction: Float?,
    val isIndeterminate: Boolean,
)

enum class RideDeliveryKind {
    RIDE,
    DELIVERY,
}

@Immutable
data class ActiveRideOrDeliveryState(
    val key: String,
    val packageName: String,
    val appName: String,
    val kind: RideDeliveryKind,
    val brandTint: Color,
    val primaryStatus: String,
    val secondaryDetail: String?,
    val etaBadge: String?,
    val vehicleOrPlateBadge: String?,
    val pickupCodeBadge: String?,
    val progressFraction: Float?,
    val postTimeMs: Long,
    val appIcon: ImageBitmap?,
    val largeBitmap: ImageBitmap?,
    val contentIntent: PendingIntent?,
    val autoCancel: Boolean = false,
    val actions: List<LiveQuickAction> = emptyList(),
)

data class ParsedRideOrDeliveryFields(
    val defaultAppName: String,
    val kind: RideDeliveryKind,
    val brandTintArgb: Long,
    val primaryStatus: String,
    val secondaryDetail: String?,
    val etaBadge: String?,
    val vehicleOrPlateBadge: String?,
    val pickupCodeBadge: String?,
    val progressFraction: Float?,
)

@Immutable
data class ConnectedDeviceBridgeState(
    val key: String,
    val packageName: String,
    val appName: String,
    val deviceName: String?,
    val statusLine: String,
    val contentIntent: PendingIntent?,
    val sendClipboardIntent: PendingIntent?,
    val sendFilesIntent: PendingIntent?,
    val postTimeMs: Long,
)

data class ParsedDeviceBridgeFields(
    val deviceName: String?,
    val statusLine: String,
    val sendClipboardActionIndex: Int,
    val sendFilesActionIndex: Int,
)

enum class MediaFeedbackKind {
    LIKE,
    DISLIKE,
}

data class ClassifiedMediaFeedback(
    val kind: MediaFeedbackKind,
    val isActive: Boolean,
)

@Immutable
data class MediaFeedbackControl(
    val label: String,
    val isActive: Boolean,
)

enum class CallPhase {
    INCOMING,
    DIALING,
    ACTIVE,
    ON_HOLD,
    SCREEN_SHARING,
}

enum class CallActionRole {
    ANSWER,
    HANG_UP,
    MUTE_MIC,
    SPEAKER_OR_AUDIO,
    TOGGLE_VIDEO,
    HOLD,
    OTHER,
}

@Immutable
data class CallControlAction(
    val title: String,
    val displayLabel: String,
    val role: CallActionRole,
    val isActiveToggle: Boolean,
    val actionIntent: PendingIntent?,
)

@Immutable
data class ActiveCallOrMeetingState(
    val key: String,
    val packageName: String,
    val appName: String,
    val brandTint: Color,
    val callerOrMeetingTitle: String,
    val statusSubtitle: String,
    val phase: CallPhase,
    val isVideoCall: Boolean,
    val isMutedHint: Boolean,
    val chronometerBaseWallMs: Long?,
    val inlineDurationBadge: String?,
    val postTimeMs: Long,
    val appIcon: ImageBitmap?,
    val callerAvatar: ImageBitmap?,
    val contentIntent: PendingIntent?,
    val actions: List<CallControlAction> = emptyList(),
)

data class ParsedCallOrMeetingFields(
    val defaultAppName: String,
    val brandTintArgb: Long,
    val callerOrMeetingTitle: String,
    val statusSubtitle: String,
    val phase: CallPhase,
    val isVideoCall: Boolean,
    val isMutedHint: Boolean,
    val inlineDurationBadge: String?,
)

enum class PostCallWidgetMode {
    /** Cool sky-blue card shown for 18 min after an answered or declined incoming call from an unsaved number. */
    UNKNOWN_INCOMING_ENDED,
    /** Distinct warm amber-coral Missed Call card (`↙`) shown for 45 min after a missed call (unknown or saved contact). */
    MISSED_CALL,
}

enum class MissedCallInlineActionRole {
    CALL_BACK,
    MESSAGE,
}

data class UnknownCallerParseResult(
    val phone: NormalizedPhone,
    val callerHint: String?,
)

data class MissedCallParseResult(
    val phone: NormalizedPhone?,
    val contactDisplayName: String?,
    val callerHint: String?,
    val missedCount: Int,
    val isSavedContact: Boolean,
)

@Immutable
data class RecentPostCallWidgetState(
    val sessionKey: String,
    val mode: PostCallWidgetMode,
    val phone: NormalizedPhone?,
    val contactName: String?,
    val contactAvatar: ImageBitmap? = null,
    val contactLookupUri: android.net.Uri? = null,
    val callerHint: String?,
    val missedCount: Int = 1,
    val isSavedContact: Boolean = false,
    val detectedAtWallMs: Long,
    val expiresAtWallMs: Long,
    val packageName: String,
    val appName: String,
    val appIcon: ImageBitmap? = null,
    val sourceNotificationKey: String? = null,
    val contentIntent: PendingIntent? = null,
    val callBackActionIntent: PendingIntent? = null,
    val messageActionIntent: PendingIntent? = null,
)

/**
 * Pure, zero-allocation-friendly & 100% JVM-unit-testable telemetry classifier and parser
 * extracting rich Turn-by-Turn Navigation (Yandex Maps, Yandex Navigator, 2GIS, Google Maps,
 * Waze, Organic Maps, OsmAnd, MAPS.ME) from both standard Notification extras and inflated
 * custom `RemoteViews` text hierarchies, alongside active File / App Downloads.
 */
object LiveNotificationTelemetry {

    const val SESSION_CALL = "call"
    const val SESSION_POST_CALL = "post_call"
    const val SESSION_NAVIGATION = "nav"
    const val SESSION_RIDE_DELIVERY = "ride_delivery"
    const val SESSION_DOWNLOADS = "downloads"
    const val SESSION_MUSIC = "music"
    const val SESSION_CALENDAR = "calendar"

    /** Auto-expiry window (18 minutes) for an answered/declined Unknown Incoming dynamic widget. */
    const val UNKNOWN_INCOMING_TTL_MS = 18 * 60_000L

    /** Extended auto-expiry window (45 minutes) for a Missed Call dynamic widget (`↙`). */
    const val MISSED_CALL_TTL_MS = 45 * 60_000L

    private data class NavBrandSpec(val defaultLabel: String, val argb: Long)

    private val KNOWN_NAVIGATORS: Map<String, NavBrandSpec> = mapOf(
        "ru.yandex.yandexmaps" to NavBrandSpec("Яндекс Карты", 0xFFFF4433L),
        "ru.yandex.yandexnavi" to NavBrandSpec("Яндекс Навигатор", 0xFFFFB300L),
        "ru.dublgis.dgismobile" to NavBrandSpec("2ГИС", 0xFF2DBE60L),
        "com.google.android.apps.maps" to NavBrandSpec("Google Maps", 0xFF34A853L),
        "com.waze" to NavBrandSpec("Waze", 0xFF33CCFFL),
        "app.organicmaps" to NavBrandSpec("Organic Maps", 0xFF10B981L),
        "app.organicmaps.beta" to NavBrandSpec("Organic Maps", 0xFF10B981L),
        "com.mapswithme.maps.pro" to NavBrandSpec("MAPS.ME", 0xFF10B981L),
        "com.mapswithme.maps" to NavBrandSpec("MAPS.ME", 0xFF10B981L),
        "net.osmand" to NavBrandSpec("OsmAnd", 0xFFFF9800L),
        "net.osmand.plus" to NavBrandSpec("OsmAnd+", 0xFFFF9800L),
        "com.here.app.maps" to NavBrandSpec("HERE WeGo", 0xFF00AFAA),
        "com.sygic.aura" to NavBrandSpec("Sygic", 0xFF3B82F6L),
        "com.generalmagic.magicearth" to NavBrandSpec("Magic Earth", 0xFF0EA5E9L),
        "cz.seznam.mapy" to NavBrandSpec("Mapy.cz", 0xFF22C55EL),
        "com.huawei.maps.app" to NavBrandSpec("Petal Maps", 0xFFEF4444L),
        "com.bodunov.galileo" to NavBrandSpec("Guru Maps", 0xFFF59E0BL),
        "com.bodunov.galileopro" to NavBrandSpec("Guru Maps", 0xFFF59E0BL),
        "menion.android.locus" to NavBrandSpec("Locus Map", 0xFF38BDF8L),
        "menion.android.locus.pro" to NavBrandSpec("Locus Map", 0xFF38BDF8L),
    )

    private val DEDICATED_DOWNLOADER_PACKAGES: Set<String> = setOf(
        "com.android.providers.downloads",
        "com.android.providers.downloads.ui",
        "com.android.vending",
        "ru.vk.store",
        "org.fdroid.fdroid",
        "com.looker.droidify",
        "com.machiav3lli.fdroid",
        "com.aurora.store",
        "com.huawei.appmarket",
        "com.android.chrome",
        "com.chrome.beta",
        "com.chrome.dev",
        "org.cromite.cromite",
        "com.brave.browser",
        "org.mozilla.firefox",
        "org.mozilla.fenix",
        "com.yandex.browser",
        "com.opera.browser",
        "com.vivaldi.browser",
        "com.microsoft.emmx",
        "com.sec.android.app.sbrowser",
        "com.kiwibrowser.browser",
        "idm.internet.download.manager",
        "idm.internet.download.manager.plus",
        "com.dv.adm",
        "com.dv.adm.pay",
    )

    private val TRANSFER_KEYWORDS = listOf(
        "скачив", "загруз", "обновлен", "установк", "распаков", "отправк", "передач", "получен",
        "сохранен", "экспорт", "импорт", "архив",
        "download", "updating", "update", "installing", "install", "uploading", "upload",
        "transfer", "receiving", "extracting", "unpacking", "syncing", "saving",
    )

    private val BYTE_AND_RATE_REGEX = Regex(
        """\b\d+(?:[.,]\d+)?\s*(?:кб|мб|гб|байт|kb|mb|gb|kib|mib|gib)(?:/[сc]|/s)?\b""",
        RegexOption.IGNORE_CASE,
    )

    private val FILE_EXT_REGEX = Regex(
        """\.(?:apk|aab|zip|rar|7z|tar|gz|bz2|xz|pdf|doc|docx|xls|xlsx|ppt|pptx|mp4|mkv|mov|avi|mp3|flac|wav|ogg|iso|dmg|img|epub|fb2|json|csv)\b""",
        RegexOption.IGNORE_CASE,
    )

    private val NON_DOWNLOAD_EXCLUSIONS = listOf(
        "шаг", "шагов", "steps", "калор", "kcal", "пульс", "будильник", "alarm", "таймер", "timer", "секундомер", "stopwatch",
    )

    private val LEADING_STEP_DISTANCE_REGEX = Regex(
        """^(?:через\s+|in\s+)?(\d+(?:[.,]\d+)?\s*(?:м|км|m|km|ft|mi))\b[\s·•—\-:,]*(.*)$""",
        RegexOption.IGNORE_CASE,
    )

    private val STANDALONE_DISTANCE_REGEX = Regex(
        """^(\d+(?:[.,]\d+)?\s*(?:м|км|m|km|ft|mi))$""",
        RegexOption.IGNORE_CASE,
    )

    private val ANY_DISTANCE_REGEX = Regex(
        """\b(\d+(?:[.,]\d+)?\s*(?:м|км|m|km))\b""",
        RegexOption.IGNORE_CASE,
    )

    private val DURATION_REGEX = Regex(
        """\b(\d+\s*(?:ч|час|ч\.|h|hr)\s*\d+\s*(?:мин|м\.|m|min)|\d+\s*(?:ч|час|мин|h|hr|min))\b""",
        RegexOption.IGNORE_CASE,
    )

    private val ARRIVAL_CLOCK_REGEX = Regex(
        """(?:(?:прибытие|прибудете|в\s+пути\s+до|eta|arrival|arrive)[\s:вat~]*(\d{1,2}:\d{2})|(?:^|[\s·•(,~])(\d{1,2}:\d{2})(?:$|[\s·•),]))""",
        RegexOption.IGNORE_CASE,
    )

    private val ETA_TOKEN_REGEX = Regex(
        """(?:прибытие|осталось|в пути|eta|arrival)[^|\n]{0,32}|\b\d+\s*(?:ч|час|мин|h|hr|min)(?:\s*\d+\s*(?:мин|min))?\b|\b\d{1,2}:\d{2}\b""",
        RegexOption.IGNORE_CASE,
    )

    private val ROAD_ALERT_REGEX = Regex(
        """(?:камера(?:\s+на\s+[а-яa-z]+|\s*\d+)?|ограничение\s*\d+(?:\s*км/ч)?|\b\d{2,3}\s*км/ч\b|дтп(?:\s+впереди)?|дорожные\s+работы|развод\s+мост[а-я]*|шлагбаум|платн[а-я]+\s+дорог[а-я]*|speed\s*camera|speed\s*limit\s*\d+|accident\s+ahead|road\s*work)""",
        RegexOption.IGNORE_CASE,
    )

    private val NEXT_CHAIN_OR_LANE_REGEX = Regex(
        """(?:(?:затем|потом|далее|после\s+этого|then)\s+[^·•|\n]{3,44}|(?:держитесь|займите|перестройтесь|полос[ауы]|ряд\b|keep\s+to\s+the|use\s+the)[^·•|\n]{2,44})""",
        RegexOption.IGNORE_CASE,
    )

    private val TRANSIT_CUE_REGEX = Regex(
        """(?:(?:автобус|трамвай|троллейбус|маршрутка|метро|мцд|мцк|электричка|поезд|выход\s*№?\s*\d+|пешком|bus|tram|metro|subway|train|exit\s*#?\d+)[^|\n]{0,36}|\b\d+\s*останов[а-я.]*)""",
        RegexOption.IGNORE_CASE,
    )

    private val DESTRUCTIVE_ACTION_KEYWORDS = listOf(
        "отмен", "стоп", "заверш", "выйти", "выход", "закрыт", "удалит",
        "cancel", "stop", "exit", "end", "quit", "abort", "close",
    )

    fun isDestructiveActionTitle(title: String): Boolean {
        val lower = title.lowercase(Locale.ROOT)
        return DESTRUCTIVE_ACTION_KEYWORDS.any { lower.contains(it) }
    }

    fun isPotentialNavigatorPackage(packageName: String, category: String?): Boolean =
        category == Notification.CATEGORY_NAVIGATION || resolveNavBrand(packageName) != null

    private fun resolveNavBrand(packageName: String): NavBrandSpec? {
        KNOWN_NAVIGATORS[packageName]?.let { return it }
        return when {
            packageName.startsWith("ru.dublgis.") -> NavBrandSpec("2ГИС", 0xFF2DBE60L)
            packageName.startsWith("ru.yandex.yandexnavi") -> NavBrandSpec("Яндекс Навигатор", 0xFFFFB300L)
            packageName.startsWith("ru.yandex.yandexmaps") -> NavBrandSpec("Яндекс Карты", 0xFFFF4433L)
            packageName.startsWith("net.osmand") -> NavBrandSpec("OsmAnd", 0xFFFF9800L)
            else -> null
        }
    }

    /**
     * Checks whether a notification represents an active file/app download or installation BEFORE
     * checking navigation (so offline map downloads inside Yandex Maps / 2GIS show up as Downloads!).
     */
    fun isDownloadNotification(
        packageName: String,
        category: String?,
        isOngoing: Boolean,
        title: String,
        text: String,
        subText: String,
        progress: Int,
        progressMax: Int,
        progressIndeterminate: Boolean,
    ): Boolean {
        val hasProgress = progressMax > 0 || progressIndeterminate
        if (!hasProgress) return false
        if (!isOngoing && category != Notification.CATEGORY_PROGRESS) return false
        if (progressMax > 0 && progress >= progressMax && !isOngoing) return false

        val combined = "$title $text $subText".lowercase(Locale.ROOT)
        if (NON_DOWNLOAD_EXCLUSIONS.any { combined.contains(it) }) return false

        val isKnownNavigator = resolveNavBrand(packageName) != null || category == Notification.CATEGORY_NAVIGATION
        val hasExplicitTransferCue = TRANSFER_KEYWORDS.any { combined.contains(it) } ||
            BYTE_AND_RATE_REGEX.containsMatchIn(combined) ||
            FILE_EXT_REGEX.containsMatchIn(title)

        if (isKnownNavigator) {
            return hasExplicitTransferCue
        }

        if (packageName in DEDICATED_DOWNLOADER_PACKAGES) {
            return true
        }

        return hasExplicitTransferCue
    }

    fun isNavigationNotification(
        packageName: String,
        category: String?,
        isOngoing: Boolean,
        title: String,
        text: String,
        subText: String,
        progress: Int = 0,
        progressMax: Int = 0,
        progressIndeterminate: Boolean = false,
        extraTexts: List<String> = emptyList(),
    ): Boolean {
        val allStrings = buildList {
            if (title.isNotBlank()) add(title)
            if (text.isNotBlank()) add(text)
            if (subText.isNotBlank()) add(subText)
            extraTexts.forEach { if (it.isNotBlank()) add(it) }
        }
        if (allStrings.isEmpty()) return false
        if (isDownloadNotification(packageName, category, isOngoing, title, text, subText, progress, progressMax, progressIndeterminate)) {
            return false
        }
        if (category == Notification.CATEGORY_NAVIGATION) return true
        if (!isOngoing) return false

        val brand = resolveNavBrand(packageName) ?: return false
        val combined = allStrings.joinToString(" ").lowercase(Locale.ROOT)
        val hasRouteCue = ANY_DISTANCE_REGEX.containsMatchIn(combined) ||
            ETA_TOKEN_REGEX.containsMatchIn(combined) ||
            TRANSIT_CUE_REGEX.containsMatchIn(combined) ||
            detectManeuver(combined) != ManeuverDirection.STRAIGHT ||
            listOf(
                "маршрут", "прямо", "съезд", "поверн", "держитесь", "движ", "останов", "выход",
                "route", "turn", "head", "continue", "toward", "exit",
            ).any { combined.contains(it) }
        return brand.defaultLabel.isNotEmpty() && hasRouteCue
    }


    private data class RideDeliveryBrandSpec(
        val defaultLabel: String,
        val kind: RideDeliveryKind,
        val argb: Long,
        val dedicatedLiveOrderApp: Boolean = true,
    )

    private val KNOWN_RIDE_AND_DELIVERY_APPS: Map<String, RideDeliveryBrandSpec> = mapOf(
        // Taxi & Carsharing
        "ru.yandex.taxi" to RideDeliveryBrandSpec("Яндекс Go", RideDeliveryKind.RIDE, 0xFFFFCC00L),
        "com.ubercab" to RideDeliveryBrandSpec("Uber", RideDeliveryKind.RIDE, 0xFF38BDF8L),
        "ru.yandex.uber" to RideDeliveryBrandSpec("Uber Russia", RideDeliveryKind.RIDE, 0xFF38BDF8L),
        "sinet.startup.inDriver" to RideDeliveryBrandSpec("inDrive", RideDeliveryKind.RIDE, 0xFF84CC16L),
        "com.drivee.app" to RideDeliveryBrandSpec("Drivee", RideDeliveryKind.RIDE, 0xFF84CC16L),
        "com.taxsee.taxsee" to RideDeliveryBrandSpec("Максим", RideDeliveryKind.RIDE, 0xFFFF9800L),
        "com.citymobil" to RideDeliveryBrandSpec("Ситимобил", RideDeliveryKind.RIDE, 0xFF8B5CF6L),
        "ee.mtakso.client" to RideDeliveryBrandSpec("Bolt", RideDeliveryKind.RIDE, 0xFF10B981L),
        "com.YouDrive.mobile" to RideDeliveryBrandSpec("Ситидрайв", RideDeliveryKind.RIDE, 0xFF8B5CF6L),
        "ru.belkacar.belkacar" to RideDeliveryBrandSpec("BelkaCar", RideDeliveryKind.RIDE, 0xFF0EA5E9L),
        "com.car5.android" to RideDeliveryBrandSpec("Делимобиль", RideDeliveryKind.RIDE, 0xFFF97316L),
        "com.delimobil.app" to RideDeliveryBrandSpec("Делимобиль", RideDeliveryKind.RIDE, 0xFFF97316L),
        "com.moscar.delimobil" to RideDeliveryBrandSpec("Делимобиль", RideDeliveryKind.RIDE, 0xFFF97316L),
        "com.yandex.rent" to RideDeliveryBrandSpec("Яндекс Драйв", RideDeliveryKind.RIDE, 0xFFFFCC00L),
        // Food, Grocery & Express Courier Delivery
        "ru.foodfox.client" to RideDeliveryBrandSpec("Яндекс Еда", RideDeliveryKind.DELIVERY, 0xFFFACC15L),
        "com.yandex.lavka" to RideDeliveryBrandSpec("Яндекс Лавка", RideDeliveryKind.DELIVERY, 0xFF38BDF8L),
        "com.deliveryclub" to RideDeliveryBrandSpec("Маркет Деливери", RideDeliveryKind.DELIVERY, 0xFF22C55EL),
        "ru.samokat.main" to RideDeliveryBrandSpec("Самокат", RideDeliveryKind.DELIVERY, 0xFFFF4D6DL),
        "ru.instamart" to RideDeliveryBrandSpec("Купер", RideDeliveryKind.DELIVERY, 0xFF22C55EL),
        "ru.vkusvill" to RideDeliveryBrandSpec("ВкусВилл", RideDeliveryKind.DELIVERY, 0xFF16A34AL),
        "ru.dodopizza.app" to RideDeliveryBrandSpec("Додо Пицца", RideDeliveryKind.DELIVERY, 0xFFF97316L),
        "ru.pyaterochka.app" to RideDeliveryBrandSpec("Пятёрочка Доставка", RideDeliveryKind.DELIVERY, 0xFFEF4444L),
        "ru.perekrestok.app" to RideDeliveryBrandSpec("Перекрёсток", RideDeliveryKind.DELIVERY, 0xFF22C55EL),
        "com.magnit.client" to RideDeliveryBrandSpec("Магнит", RideDeliveryKind.DELIVERY, 0xFFEF4444L),
        "ru.lenta.app" to RideDeliveryBrandSpec("Лента", RideDeliveryKind.DELIVERY, 0xFF3B82F6L),
        "ru.chibbis.app" to RideDeliveryBrandSpec("Чиббис", RideDeliveryKind.DELIVERY, 0xFFF97316L),
        "com.wolt.android" to RideDeliveryBrandSpec("Wolt", RideDeliveryKind.DELIVERY, 0xFF0EA5E9L),
        "com.glovo" to RideDeliveryBrandSpec("Glovo", RideDeliveryKind.DELIVERY, 0xFFFACC15L),
        "ru.dostavista.client" to RideDeliveryBrandSpec("Dostavista", RideDeliveryKind.DELIVERY, 0xFF8B5CF6L),
        // Marketplaces & Parcel Couriers (require explicit active courier/pickup cue)
        "ru.ozon.app.android" to RideDeliveryBrandSpec("Ozon", RideDeliveryKind.DELIVERY, 0xFF005BFFL, dedicatedLiveOrderApp = false),
        "com.wildberries.ru" to RideDeliveryBrandSpec("Wildberries", RideDeliveryKind.DELIVERY, 0xFFA855F7L, dedicatedLiveOrderApp = false),
        "ru.beru.android" to RideDeliveryBrandSpec("Яндекс Маркет", RideDeliveryKind.DELIVERY, 0xFFFACC15L, dedicatedLiveOrderApp = false),
        "com.logistic.sdek" to RideDeliveryBrandSpec("СДЭК", RideDeliveryKind.DELIVERY, 0xFF16A34AL, dedicatedLiveOrderApp = false),
        "ru.russianpost.client" to RideDeliveryBrandSpec("Почта России", RideDeliveryKind.DELIVERY, 0xFF2563EBL, dedicatedLiveOrderApp = false),
    )

    // Matches RU / CIS vehicle license plates such as "А 123 ВС 799", "К458МТ77", "Е 012 КХ 198"
    private val RU_LICENSE_PLATE_REGEX = Regex(
        """\b([АВЕКМНОРСТУХABEKMHOPCTYX]\s*\d{3}\s*[АВЕКМНОРСТУХABEKMHOPCTYX]{2}(?:\s*\d{2,3})?)\b""",
        RegexOption.IGNORE_CASE,
    )

    private val VEHICLE_MAKE_REGEX = Regex(
        """\b((?:Kia|Hyundai|Volkswagen|VW|Skoda|Toyota|Geely|Chery|Haval|Changan|Omoda|Exeed|Jac|Belgee|Moskvich|Москвич|Lada|Лада|Веста|Гранта|Renault|Nissan|Mazda|Ford|BMW|Mercedes|Audi|Tesla|BYD|Zeekr|LiXiang)(?:\s+[A-Za-zА-Яа-я0-9\-]+)?)\b""",
        RegexOption.IGNORE_CASE,
    )

    private val PICKUP_PIN_CODE_REGEX = Regex(
        """(?:код(?:\s+получения|\s+для\s+курьера|\s+заказа)?|пин(?:-код)?|pin|pickup\s*code|code)[\s:№#\-]*([0-9]{3,6})\b""",
        RegexOption.IGNORE_CASE,
    )

    private val RIDE_DELIVERY_ETA_REGEX = Regex(
        """(?:(?:через|~|≈|около|прибудет\s+через|приедет\s+через|будет\s+через|осталось|in)\s*\d{1,3}\s*(?:мин[а-я.]*|ч[а-я.]*|min|m|hr)|\b\d{1,2}:\d{2}(?:\s*[–\-]\s*\d{1,2}:\d{2})?\b|\b\d{1,2}\s*[–\-]\s*\d{1,2}\s*(?:мин|min)\b|\b\d{1,3}\s*(?:мин|min)\b)""",
        RegexOption.IGNORE_CASE,
    )

    private val RIDE_STATUS_KEYWORDS = listOf(
        "водитель", "такси", "машина", "подача", "вас ожидает", "ожидает вас", "подъезжает",
        "едет к вам", "в пути", "поездка", "поиск машин", "ищем машин", "назначен",
        "бесплатное ожидание", "платное ожидание", "аренда", "бронирование",
        "driver", "your ride", "cab ", "taxi", "arriving", "waiting for you", "dropoff", "pickup",
    )

    private val DELIVERY_STATUS_KEYWORDS = listOf(
        "курьер", "собираем", "сборка", "готовим", "готовится", "заказ собран", "передан курьеру",
        "у курьера", "доставим", "доставка", "у двери", "заказ приехал", "заказ доставлен",
        "заказ оформлен", "заказ принят", "печём", "упаковываем", "везут", "везёт", "пункт выдачи",
        "courier", "preparing your order", "out for delivery", "on the way", "order is ready", "delivering",
    )

    private fun resolveRideDeliveryBrand(packageName: String): RideDeliveryBrandSpec? {
        KNOWN_RIDE_AND_DELIVERY_APPS[packageName]?.let { return it }
        return when {
            packageName.startsWith("ru.yandex.taxi") -> RideDeliveryBrandSpec("Яндекс Go", RideDeliveryKind.RIDE, 0xFFFFCC00L)
            packageName.startsWith("com.ubercab") -> RideDeliveryBrandSpec("Uber", RideDeliveryKind.RIDE, 0xFF38BDF8L)
            packageName.startsWith("ru.samokat.") -> RideDeliveryBrandSpec("Самокат", RideDeliveryKind.DELIVERY, 0xFFFF4D6DL)
            packageName.startsWith("ru.foodfox.") -> RideDeliveryBrandSpec("Яндекс Еда", RideDeliveryKind.DELIVERY, 0xFFFACC15L)
            packageName.startsWith("com.yandex.lavka") -> RideDeliveryBrandSpec("Яндекс Лавка", RideDeliveryKind.DELIVERY, 0xFF38BDF8L)
            packageName.startsWith("com.deliveryclub") -> RideDeliveryBrandSpec("Маркет Деливери", RideDeliveryKind.DELIVERY, 0xFF22C55EL)
            packageName.startsWith("ru.instamart") -> RideDeliveryBrandSpec("Купер", RideDeliveryKind.DELIVERY, 0xFF22C55EL)
            packageName.startsWith("ru.dodopizza") -> RideDeliveryBrandSpec("Додо Пицца", RideDeliveryKind.DELIVERY, 0xFFF97316L)
            else -> null
        }
    }

    fun isPotentialRideOrDeliveryPackage(packageName: String): Boolean =
        resolveRideDeliveryBrand(packageName) != null

    /**
     * Classifies live Taxi, Carsharing, Food & Express Courier Delivery notifications while strictly
     * filtering out marketing/discount push spam.
     */
    fun isRideOrDeliveryNotification(
        packageName: String,
        category: String?,
        channelName: String = "",
        isOngoing: Boolean,
        title: String,
        text: String,
        subText: String,
        shortCriticalText: String = "",
        progress: Int = 0,
        progressMax: Int = 0,
        progressIndeterminate: Boolean = false,
        extraTexts: List<String> = emptyList(),
    ): Boolean {
        if (category == Notification.CATEGORY_PROMO || category == Notification.CATEGORY_RECOMMENDATION || category == Notification.CATEGORY_SOCIAL) return false
        if (isDownloadNotification(packageName, category, isOngoing, title, text, subText, progress, progressMax, progressIndeterminate)) {
            return false
        }
        if (isNavigationNotification(packageName, category, isOngoing, title, text, subText, progress, progressMax, progressIndeterminate, extraTexts)) {
            return false
        }

        val fragments = buildList {
            if (title.isNotBlank()) add(title)
            if (text.isNotBlank()) add(text)
            if (subText.isNotBlank()) add(subText)
            if (shortCriticalText.isNotBlank()) add(shortCriticalText)
            extraTexts.forEach { if (it.isNotBlank()) add(it) }
        }
        if (fragments.isEmpty()) return false

        val combined = fragments.joinToString(" ").lowercase(Locale.ROOT)
        // Reject promotional / discount notifications even from known taxi or food apps!
        val chLower = channelName.lowercase(Locale.ROOT)
        if (!isOngoing && listOf("акци", "скидк", "промо", "распродаж", "рекоменд", "маркетинг", "новост", "promo", "offer", "discount", "deal").any { chLower.contains(it) }) {
            return false
        }
        if (listOf("скидк", "промокод", "кешбэк", "кэшбэк", "распродаж", "выгод", "акци").any { combined.contains(it) } &&
            !RU_LICENSE_PLATE_REGEX.containsMatchIn(combined)
        ) {
            return false
        }

        val spec = resolveRideDeliveryBrand(packageName)
        val hasPlate = RU_LICENSE_PLATE_REGEX.containsMatchIn(combined)
        val hasRideCue = hasPlate || RIDE_STATUS_KEYWORDS.any { combined.contains(it) }
        val hasDeliveryCue = DELIVERY_STATUS_KEYWORDS.any { combined.contains(it) }
        val hasProgressOrCritical = progressMax > 0 || progressIndeterminate || shortCriticalText.isNotBlank()

        if (spec != null) {
            // Note: Yandex Go combines Taxi + Lavka/Eda/Delivery inside ru.yandex.taxi!
            if (spec.dedicatedLiveOrderApp) {
                return hasRideCue || hasDeliveryCue || (isOngoing && (hasProgressOrCritical || RIDE_DELIVERY_ETA_REGEX.containsMatchIn(combined)))
            }
            // Marketplace / parcel app (Ozon, WB, Yandex Market, CDEK): require active courier/delivery or pickup PIN cue
            return (isOngoing || hasProgressOrCritical || PICKUP_PIN_CODE_REGEX.containsMatchIn(combined)) &&
                (hasDeliveryCue || hasRideCue)
        }

        // Unknown regional taxi or courier app (e.g. local delivery / Android 16 live order update):
        // promote when ongoing (or Android 16 shortCriticalText / progress) AND unmistakably a ride or courier status!
        if (isOngoing || hasProgressOrCritical) {
            val strongUnknownCue = hasPlate ||
                combined.contains("курьер") ||
                combined.contains("водитель") ||
                combined.contains("доставим") ||
                combined.contains("заказ собран") ||
                combined.contains("передан курьеру") ||
                combined.contains("your driver") ||
                combined.contains("out for delivery")
            return strongUnknownCue
        }
        return false
    }

    fun parseRideOrDeliveryFields(
        packageName: String,
        fallbackAppName: String,
        title: String,
        text: String,
        subText: String,
        shortCriticalText: String = "",
        progress: Int = 0,
        progressMax: Int = 0,
        extraTexts: List<String> = emptyList(),
        actionTitles: List<String> = emptyList(),
    ): ParsedRideOrDeliveryFields {
        val spec = resolveRideDeliveryBrand(packageName)
        val actionLowerSet = actionTitles.map { normalizeSpace(it).lowercase(Locale.ROOT) }.toSet()
        val appName = fallbackAppName.ifBlank { spec?.defaultLabel ?: "Заказ" }
        val appLower = appName.lowercase(Locale.ROOT)

        val ordered = ArrayList<String>(8)
        fun push(raw: String) {
            val clean = normalizeSpace(raw)
            if (clean.isEmpty()) return
            val low = clean.lowercase(Locale.ROOT)
            if (low == appLower || low in actionLowerSet) return
            if (ordered.none { it.equals(clean, ignoreCase = true) }) {
                ordered.add(clean)
            }
        }
        push(title)
        push(text)
        extraTexts.forEach(::push)
        push(subText)

        val corpus = ordered.joinToString(" · ")
        val lowerCorpus = corpus.lowercase(Locale.ROOT)

        // Yandex Go can carry food/grocery delivery inside ru.yandex.taxi — infer RIDE vs DELIVERY dynamically!
        val hasPlate = RU_LICENSE_PLATE_REGEX.containsMatchIn(corpus)
        val inferredKind = when {
            hasPlate || listOf("водитель", "машина", "такси", "подача", "ожидание", "driver", "taxi").any { lowerCorpus.contains(it) } ->
                RideDeliveryKind.RIDE
            DELIVERY_STATUS_KEYWORDS.any { lowerCorpus.contains(it) } ->
                RideDeliveryKind.DELIVERY
            else -> spec?.kind ?: RideDeliveryKind.DELIVERY
        }

        val tintArgb = spec?.argb ?: if (inferredKind == RideDeliveryKind.RIDE) 0xFFFACC15L else 0xFF22C55EL

        val rawPlate = RU_LICENSE_PLATE_REGEX.find(corpus)?.groupValues?.get(1)
            ?.uppercase(Locale.ROOT)
            ?.replace(Regex("\\s+"), " ")
            ?.trim()
        val rawCarMake = VEHICLE_MAKE_REGEX.find(corpus)?.groupValues?.get(1)?.trim()
        val vehicleBadge = when {
            rawCarMake != null && rawPlate != null -> "$rawCarMake · $rawPlate"
            rawPlate != null -> rawPlate
            rawCarMake != null && inferredKind == RideDeliveryKind.RIDE -> rawCarMake
            else -> null
        }

        val pickupCode = PICKUP_PIN_CODE_REGEX.find(corpus)?.groupValues?.get(1)?.trim()

        val etaBadge = shortCriticalText.trim().takeIf { it.isNotEmpty() && it.length <= 18 }
            ?: RIDE_DELIVERY_ETA_REGEX.find(corpus)?.value?.trim()

        val primaryStatus = ordered.firstOrNull()?.takeIf { it.isNotEmpty() }
            ?: if (inferredKind == RideDeliveryKind.RIDE) "Поездка активна" else "Заказ в работе"

        val secondaryDetail = ordered.drop(1)
            .firstOrNull { cand ->
                !cand.equals(primaryStatus, ignoreCase = true) &&
                    !cand.equals(etaBadge, ignoreCase = true) &&
                    !cand.equals(rawPlate, ignoreCase = true)
            }

        val explicitProgress = if (progressMax > 0 && progress in 0..progressMax) {
            (progress.toFloat() / progressMax.toFloat()).coerceIn(0.05f, 1f)
        } else {
            null
        }
        val stageProgress = explicitProgress ?: when {
            listOf("ожидает", "на месте", "у двери", "приехал", "доставлен", "подъезжает", "arrived", "waiting").any { lowerCorpus.contains(it) } -> 0.92f
            listOf("курьер в пути", "у курьера", "передан курьеру", "везут", "везёт", "в пути", "едет к вам", "out for delivery", "on the way").any { lowerCorpus.contains(it) } -> 0.72f
            listOf("собираем", "сборка", "готовим", "готовится", "печём", "назначен", "preparing").any { lowerCorpus.contains(it) } -> 0.46f
            listOf("поиск", "ищем", "оформлен", "принят", "placed").any { lowerCorpus.contains(it) } -> 0.20f
            else -> null
        }

        return ParsedRideOrDeliveryFields(
            defaultAppName = appName,
            kind = inferredKind,
            brandTintArgb = tintArgb,
            primaryStatus = primaryStatus,
            secondaryDetail = secondaryDetail,
            etaBadge = etaBadge,
            vehicleOrPlateBadge = vehicleBadge,
            pickupCodeBadge = pickupCode,
            progressFraction = stageProgress,
        )
    }

    fun detectManeuver(rawText: String): ManeuverDirection {
        val lower = rawText.lowercase(Locale.ROOT)
        return when {
            lower.contains("прибыли") || lower.contains("конец маршрута") || lower.contains("вы на месте") ||
                lower.contains("arrived") || lower.contains("destination") ->
                ManeuverDirection.ARRIVED
            lower.contains("разворот") || lower.contains("развернитесь") || lower.contains("u-turn") || lower.contains("uturn") ->
                ManeuverDirection.UTURN
            lower.contains("кругов") || lower.contains("на кольце") || lower.contains("с кольца") ||
                lower.contains("на круге") || lower.contains("с круга") || lower.contains("roundabout") ->
                ManeuverDirection.ROUNDABOUT
            lower.contains("резко налево") || lower.contains("круто налево") || lower.contains("sharp left") ->
                ManeuverDirection.SHARP_LEFT
            lower.contains("резко направо") || lower.contains("круто направо") || lower.contains("sharp right") ->
                ManeuverDirection.SHARP_RIGHT
            lower.contains("левее") || lower.contains("плавно налево") || lower.contains("держитесь лев") ||
                lower.contains("slight left") || lower.contains("keep left") ->
                ManeuverDirection.SLIGHT_LEFT
            lower.contains("правее") || lower.contains("плавно направо") || lower.contains("держитесь прав") ||
                lower.contains("съезд направо") || lower.contains("slight right") || lower.contains("keep right") ->
                ManeuverDirection.SLIGHT_RIGHT
            lower.contains("налево") || lower.contains("влево") || lower.contains("turn left") || lower.contains("left onto") ->
                ManeuverDirection.LEFT
            lower.contains("направо") || lower.contains("вправо") || lower.contains("turn right") || lower.contains("right onto") ->
                ManeuverDirection.RIGHT
            else -> ManeuverDirection.STRAIGHT
        }
    }

    private fun normalizeSpace(s: String): String = s.replace(Regex("\\s+"), " ").trim()

    fun parseNavigationFields(
        packageName: String,
        fallbackAppName: String,
        title: String,
        text: String,
        subText: String,
        progress: Int,
        progressMax: Int,
        progressIndeterminate: Boolean,
        extraTexts: List<String> = emptyList(),
        actionTitles: List<String> = emptyList(),
    ): ParsedNavigationFields {
        val spec = resolveNavBrand(packageName)
        val appName = fallbackAppName.ifBlank { spec?.defaultLabel ?: "Навигатор" }
        val tintArgb = spec?.argb ?: 0xFF38BDF8L

        val actionLowerSet = actionTitles.map { normalizeSpace(it).lowercase(Locale.ROOT) }.toSet()
        val appLower = appName.lowercase(Locale.ROOT)

        // Merge & deduplicate standard extras + RemoteViews TextViews in visual hierarchy order!
        val orderedFragments = ArrayList<String>(8)
        fun pushFragment(raw: String) {
            val clean = normalizeSpace(raw)
            if (clean.isEmpty()) return
            val low = clean.lowercase(Locale.ROOT)
            if (low == appLower || low in actionLowerSet) return
            if (orderedFragments.none { it.equals(clean, ignoreCase = true) }) {
                orderedFragments.add(clean)
            }
        }
        pushFragment(title)
        pushFragment(text)
        extraTexts.forEach(::pushFragment)
        pushFragment(subText)

        var stepDist: String? = null
        var headline = normalizeSpace(title)
        var detail: String? = normalizeSpace(text).takeIf { it.isNotEmpty() && !it.equals(headline, ignoreCase = true) }

        // Handle custom RemoteViews notifications where title/text might be empty or standalone "350 м"
        if (headline.isEmpty() && orderedFragments.isNotEmpty()) {
            val first = orderedFragments[0]
            if (STANDALONE_DISTANCE_REGEX.matches(first) && orderedFragments.size >= 2) {
                stepDist = first
                headline = orderedFragments[1]
                detail = orderedFragments.getOrNull(2)
            } else {
                headline = first
                detail = orderedFragments.getOrNull(1)
            }
        }

        val leadMatch = LEADING_STEP_DISTANCE_REGEX.find(headline)
        if (leadMatch != null) {
            stepDist = leadMatch.groupValues[1].trim()
            val remainder = leadMatch.groupValues[2].trim()
            val currentDetail = detail
            if (remainder.isNotEmpty()) {
                headline = remainder
            } else if (!currentDetail.isNullOrBlank() && !STANDALONE_DISTANCE_REGEX.matches(currentDetail)) {
                headline = currentDetail
                detail = orderedFragments.firstOrNull {
                    !it.equals(title.trim(), ignoreCase = true) && !it.equals(headline, ignoreCase = true)
                }
            } else {
                // Title was purely a standalone step distance ("4 км") on a straight stretch -> avoid duplicating "4 км"
                val nonMetricStreet = orderedFragments.firstOrNull { frag ->
                    !frag.equals(stepDist, ignoreCase = true) &&
                        !STANDALONE_DISTANCE_REGEX.matches(frag) &&
                        !ETA_TOKEN_REGEX.containsMatchIn(frag)
                }
                headline = nonMetricStreet ?: ""
            }
        } else if (stepDist == null) {
            // Check if any early RemoteViews TextView is a standalone step distance like "450 м"
            val standaloneDist = orderedFragments.take(3).firstOrNull { STANDALONE_DISTANCE_REGEX.matches(it) }
            val currentDetail = detail
            if (standaloneDist != null) {
                stepDist = standaloneDist
            } else if (currentDetail != null) {
                val textLead = LEADING_STEP_DISTANCE_REGEX.find(currentDetail)
                if (textLead != null) {
                    stepDist = textLead.groupValues[1].trim()
                    val rem = textLead.groupValues[2].trim()
                    detail = rem.takeIf { it.isNotEmpty() && !it.equals(headline, ignoreCase = true) }
                }
            }
        }

        val fullCorpus = orderedFragments.joinToString(" · ")

        // 1. Road Alert / Camera / Speed Limit badge (Yandex Navigator, Yandex Maps, 2GIS)
        val roadAlert = ROAD_ALERT_REGEX.find(fullCorpus)?.value?.trim()
            ?.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }

        // 2. Chained Next Maneuver ("затем налево") or Text Lane Hint ("держитесь 2 правых полос")
        val nextOrLane = NEXT_CHAIN_OR_LANE_REGEX.find(fullCorpus)?.value?.trim()
            ?.takeIf { !it.equals(headline, ignoreCase = true) }

        // 3. Public Transit / Pedestrian route badge (Yandex Maps & 2GIS bus/metro/tram/stops/exit)
        val transit = TRANSIT_CUE_REGEX.find(fullCorpus)?.value?.trim()
            ?.takeIf { !it.equals(headline, ignoreCase = true) }

        // 4. Structured 3-Metric Trip Telemetry: Remaining Duration, Remaining Total Distance, Arrival Clock
        val etaPool = buildList {
            if (subText.isNotBlank()) add(normalizeSpace(subText))
            orderedFragments.forEach { frag ->
                if (ETA_TOKEN_REGEX.containsMatchIn(frag)) add(frag)
            }
        }.distinct()
        val etaTextJoined = etaPool.joinToString(" · ")

        val remainingDuration = DURATION_REGEX.find(etaTextJoined)?.groupValues?.get(1)?.trim()

        val arrivalClockMatch = ARRIVAL_CLOCK_REGEX.find(etaTextJoined)
        val arrivalTime = arrivalClockMatch?.let { m ->
            m.groupValues.drop(1).firstOrNull { it.isNotEmpty() }
        }

        // Total remaining trip distance (e.g. "4,9 км"), searching both ETA lines and standalone RemoteViews distance TextViews!
        val normalizedStep = stepDist?.lowercase(Locale.ROOT)?.replace(" ", "")
        val distanceSearchPool = if (etaTextJoined.isNotEmpty()) "$etaTextJoined · $fullCorpus" else fullCorpus
        val remainingDistance = ANY_DISTANCE_REGEX.findAll(distanceSearchPool)
            .map { it.groupValues[1].trim() }
            .firstOrNull { cand ->
                cand.lowercase(Locale.ROOT).replace(" ", "") != normalizedStep
            }
        val normalizedRemDist = remainingDistance?.lowercase(Locale.ROOT)?.replace(" ", "")

        // Clean secondary detail so it doesn't duplicate stepDist, remainingDistance, ETA metrics, alerts, or chained hints
        fun isPureMetricFragment(s: String): Boolean {
            val normNoSpace = s.trim().lowercase(Locale.ROOT).replace(" ", "")
            if (normNoSpace == normalizedStep || normNoSpace == normalizedRemDist) return true
            if (STANDALONE_DISTANCE_REGEX.matches(s.trim())) return true
            return ETA_TOKEN_REGEX.containsMatchIn(s) &&
                (s.contains("мин", ignoreCase = true) || s.contains("min", ignoreCase = true) ||
                    s.contains("ч", ignoreCase = true) || s.contains("прибыт", ignoreCase = true) ||
                    s.contains("остал", ignoreCase = true) || s.contains("в пути", ignoreCase = true) ||
                    (arrivalTime != null && s.contains(arrivalTime)))
        }

        val cleanedDetail = detail?.takeIf { d ->
            !isPureMetricFragment(d) &&
                !d.equals(headline, ignoreCase = true) &&
                !d.equals(roadAlert, ignoreCase = true) &&
                !d.equals(nextOrLane, ignoreCase = true)
        } ?: orderedFragments.firstOrNull { frag ->
            !frag.equals(headline, ignoreCase = true) &&
                !frag.equals(stepDist, ignoreCase = true) &&
                !frag.equals(subText.trim(), ignoreCase = true) &&
                !frag.equals(roadAlert, ignoreCase = true) &&
                !frag.equals(nextOrLane, ignoreCase = true) &&
                !isPureMetricFragment(frag)
        }

        val compactSummaryParts = buildList {
            remainingDuration?.let(::add)
            remainingDistance?.let(::add)
            arrivalTime?.let(::add)
        }
        val etaSummary = when {
            compactSummaryParts.isNotEmpty() -> compactSummaryParts.joinToString(" · ")
            subText.isNotBlank() && ETA_TOKEN_REGEX.containsMatchIn(subText) -> normalizeSpace(subText)
            else -> null
        }

        val routeProg = if (!progressIndeterminate && progressMax > 0 && progress in 0..progressMax) {
            (progress.toFloat() / progressMax.toFloat()).coerceIn(0f, 1f)
        } else {
            null
        }

        // Detect maneuver primarily from the immediate turn instruction (before "затем ..."!)
        val primaryTurnClause = "$stepDist $headline ${cleanedDetail.orEmpty()}"
            .split(Regex("\b(?:затем|потом|далее|then)\b", RegexOption.IGNORE_CASE), limit = 2)
            .first()
        val maneuver = detectManeuver(primaryTurnClause)

        return ParsedNavigationFields(
            brandTintArgb = tintArgb,
            defaultAppName = appName,
            distanceStep = stepDist,
            primaryInstruction = headline.ifEmpty { appName },
            secondaryDetail = cleanedDetail,
            nextTurnOrLaneHint = nextOrLane,
            roadAlertBadge = roadAlert,
            transitBadge = transit,
            remainingDuration = remainingDuration,
            remainingDistance = remainingDistance,
            arrivalTime = arrivalTime,
            etaSummary = etaSummary,
            maneuver = maneuver,
            routeProgress = routeProg,
        )
    }

    fun parseDownloadFields(
        fallbackAppName: String,
        title: String,
        text: String,
        subText: String,
        progress: Int,
        progressMax: Int,
        progressIndeterminate: Boolean,
    ): ParsedDownloadFields {
        val cleanTitle = title.trim().ifEmpty { text.trim().ifEmpty { fallbackAppName } }
        val fraction = if (!progressIndeterminate && progressMax > 0) {
            (progress.toFloat() / progressMax.toFloat()).coerceIn(0f, 1f)
        } else {
            null
        }
        val percent = fraction?.let { (it * 100f).toInt().coerceIn(0, 100) }

        val rawDetailParts = buildList {
            if (text.isNotBlank() && !text.trim().equals(cleanTitle, ignoreCase = true)) {
                add(text.trim())
            }
            if (subText.isNotBlank() &&
                !subText.trim().equals(cleanTitle, ignoreCase = true) &&
                subText.trim() != "${percent}%"
            ) {
                add(subText.trim())
            }
        }
        val detail = if (rawDetailParts.isNotEmpty()) {
            rawDetailParts.joinToString(" · ")
        } else {
            fallbackAppName
        }

        return ParsedDownloadFields(
            title = cleanTitle,
            detailLine = detail,
            progressPercent = percent,
            progressFraction = fraction,
            isIndeterminate = progressIndeterminate || progressMax <= 0,
        )
    }

    private val KDE_CONNECT_PACKAGES = setOf(
        "org.kde.kdeconnect_tp",
        "org.kde.kdeconnect_tp.debug",
        "com.zorinos.zorin_connect",
        "org.shell.gsconnect",
    )

    private val KDE_DISCONNECTED_MARKERS = listOf(
        "no devices connected",
        "not connected",
        "disconnected",
        "0 devices",
        "нет подключенных",
        "нет подключённых",
        "не подключен",
        "не подключён",
        "не подключено",
        "отключен",
        "отключено",
        "0 устройств",
        "aucun appareil",
        "déconnecté",
    )

    private val KDE_CONNECTED_PREFIXES = listOf(
        Regex("""(?iu)^подключено\s+к\s+(.+)$"""),
        Regex("""(?iu)^подключ[её]н\s+к\s+(.+)$"""),
        Regex("""(?iu)^подключено\s*:\s*(.+)$"""),
        Regex("""(?iu)^connected\s+to\s+(.+)$"""),
        Regex("""(?iu)^connecté\s+à\s+(.+)$"""),
    )

    fun isKdeConnectBridgePackage(packageName: String): Boolean {
        val low = packageName.lowercase(Locale.ROOT)
        return low in KDE_CONNECT_PACKAGES || "kdeconnect" in low || "zorin_connect" in low
    }

    fun isSendClipboardActionTitle(title: String): Boolean {
        val low = title.trim().lowercase(Locale.ROOT)
        return "буфер" in low || "clipboard" in low || "presse-papiers" in low || "حافظة" in low
    }

    fun isSendFilesActionTitle(title: String): Boolean {
        val low = title.trim().lowercase(Locale.ROOT)
        return "файл" in low || "file" in low || "fichier" in low || "ملف" in low
    }

    fun parseConnectedDeviceBridge(
        packageName: String,
        title: String,
        text: String,
        subText: String = "",
        actionTitles: List<String> = emptyList(),
    ): ParsedDeviceBridgeFields? {
        if (!isKdeConnectBridgePackage(packageName)) return null
        val cleanTitle = title.trim()
        val cleanText = text.trim()
        val cleanSub = subText.trim()
        val combinedLow = "$cleanTitle $cleanText $cleanSub".lowercase(Locale.ROOT)

        if (KDE_DISCONNECTED_MARKERS.any { it in combinedLow }) return null

        val clipIdx = actionTitles.indexOfFirst { isSendClipboardActionTitle(it) }
        val filesIdx = actionTitles.indexOfFirst { isSendFilesActionTitle(it) }
        val hasConnectedKeyword = "подключ" in combinedLow || "connected" in combinedLow || "connecté" in combinedLow

        if (clipIdx < 0 && filesIdx < 0 && !hasConnectedKeyword) return null

        var extractedDevice: String? = null
        for (candidate in listOf(cleanTitle, cleanText, cleanSub)) {
            if (candidate.isEmpty()) continue
            for (rx in KDE_CONNECTED_PREFIXES) {
                val m = rx.find(candidate)
                if (m != null) {
                    extractedDevice = m.groupValues[1].trim().trim('.', '!', ' ')
                        .takeIf { it.isNotEmpty() && !it.equals("KDE Connect", ignoreCase = true) }
                    if (extractedDevice != null) break
                }
            }
            if (extractedDevice != null) break
        }

        if (extractedDevice == null && cleanTitle.isNotEmpty() &&
            !cleanTitle.equals("KDE Connect", ignoreCase = true) &&
            !cleanTitle.equals("Zorin Connect", ignoreCase = true) &&
            !("подключ" in cleanTitle.lowercase(Locale.ROOT) || "connected" in cleanTitle.lowercase(Locale.ROOT))
        ) {
            extractedDevice = cleanTitle
        }

        val status = listOf(cleanTitle, cleanText).firstOrNull { it.isNotEmpty() } ?: "KDE Connect"
        return ParsedDeviceBridgeFields(
            deviceName = extractedDevice,
            statusLine = status,
            sendClipboardActionIndex = clipIdx,
            sendFilesActionIndex = filesIdx,
        )
    }

    // =========================================================================
    // Media Player Like / Dislike Classifier (Yandex Music, VK Music, YT Music,
    // Spotify, Zvuk, MTS Music, Apple Music, Poweramp, AIMP, Media3 sessions)
    // =========================================================================

    private val CAMEL_BOUNDARY_REGEX = Regex("([a-zа-яё0-9])([A-ZА-ЯЁ])")

    private val LIKE_TOKEN_REGEX = Regex(
        "(?:^|[^a-zа-яё0-9])(like|liked|loved)(?:$|[^a-zа-яё0-9])",
        RegexOption.IGNORE_CASE,
    )

    private val MEDIA_NON_FEEDBACK_EXCLUSIONS = listOf(
        "shuffle", "repeat", "queue", "lyrics", "subtitle", "caption",
        "chromecast", "airplay", "cast_button", "ic_cast", "action_cast",
        "share", "download", "save_offline", "sleep_timer", "playback_speed",
        "equalizer", "add_to_playlist", "open_playlist",
        "skip_next", "skip_prev", "skip_to_", "fast_forward", "rewind",
        "play_pause", "toggle_play", "action_play", "action_pause", "action_next",
        "action_prev", "action_stop", "action_close", "action_dismiss",
        "перемеш", "случайн", "повтор", "очеред", "текст песн", "субтитр",
        "трансляц", "поделит", "скачат", "таймер", "скорост", "эквалайз",
        "добавить в плейлист",
    )

    private val BARE_TRANSPORT_TITLES = setOf(
        "play", "pause", "next", "previous", "prev", "stop", "close", "dismiss", "cast", "timer",
        "воспроизвести", "играть", "пауза", "далее", "следующий", "назад", "предыдущий", "стоп", "закрыть",
    )

    private val DISLIKE_CUES = listOf(
        "dislike", "disliked", "undislike",
        "thumb_down", "thumbs_down", "thumbsdown", "thumbdown",
        "not_interested", "dont_like", "don't like", "don’t like",
        "dont_play", "don't play", "don’t play", "never_play",
        "hide_song", "hide_track", "ban_track", "ban_song", "block_track", "block_song",
        "heart_broken", "broken_heart", "heart_crossed", "crossed_heart", "heart_slash", "heart_off",
        "не нравится", "дизлайк", "не рекомендовать", "не включать",
        "пропускать трек", "скрыть трек", "больше не включать",
    )

    private val DISLIKE_ACTIVE_CUES = listOf(
        "undislike", "remove_dislike", "cancel_dislike", "clear_dislike", "undo_dislike",
        "убрать дизлайк", "отменить дизлайк", "отменить «не нравится»",
    )

    private val LIKE_CUES = listOf(
        "unlike", "unfavorite", "unfavourite",
        "heart", "favorite", "favourite",
        "thumb_up", "thumbs_up", "thumbsup", "thumbup",
        "add_to_collection", "remove_from_collection", "in_collection",
        "add_to_favorites", "remove_from_favorites", "in_favorites",
        "add_to_my_music", "remove_from_my_music",
        "liked_songs", "add_to_library", "remove_from_library",
        "нравится", "лайк",
        "в избранное", "в избранном", "из избранного",
        "моя коллекция", "в коллекцию", "в коллекции", "из коллекции",
        "любимые треки", "в любимые", "из любимых",
        "в мою музыку", "из моей музыки", "моей музыке",
    )

    private val LIKE_ALREADY_ACTIVE_CUES = listOf(
        "unlike", "unfavorite", "unfavourite",
        "remove_like", "delete_like", "clear_like", "undo_like",
        "remove_from_", "delete_from_",
        "in_collection", "in_favorites", "already_liked",
        "убрать лайк", "удалить лайк",
        "убрать из", "удалить из",
        "из избранного", "из коллекции", "из любимых", "из моей музыки",
        "в избранном", "в коллекции", "в моей музыке", "добавлено",
    )

    private val LIKE_INACTIVE_ADD_CUES = listOf(
        "add_to_", "добавить в", "в избранное", "в коллекцию", "в любимые", "в мою музыку",
    )

    private fun normalizeMediaActionToken(raw: String): String =
        CAMEL_BOUNDARY_REGEX.replace(raw.trim(), "$1_$2").lowercase(Locale.ROOT)

    private fun hasFilledDrawableIconCue(iconNorm: String): Boolean {
        if (iconNorm.isEmpty()) return false
        val explicitlyOutlineOrOff = listOf(
            "outline", "outlined", "border", "stroke", "unselected", "unchecked",
            "_off", "_empty", "inactive", "disabled", "unliked",
        ).any { iconNorm.contains(it) }
        if (explicitlyOutlineOrOff) return false
        return listOf(
            "_filled", "_full", "_solid", "_active", "_selected", "_checked",
            "_on", "_pressed", "ic_liked", "ic_disliked", "heart_red", "favorite_red",
        ).any { iconNorm.contains(it) } || iconNorm.endsWith("filled") || iconNorm.endsWith("active")
    }

    /**
     * Classifies a `PlaybackState.CustomAction` or media `Notification.Action` into [MediaFeedbackKind.LIKE]
     * or [MediaFeedbackKind.DISLIKE] along with its current toggled-on (`isActive`) state, returning `null`
     * for transport or utility controls (Shuffle, Repeat, Queue, Lyrics, Cast, Share, Download, Timer, etc.).
     */
    fun classifyMediaFeedbackAction(
        actionId: String,
        title: String,
        iconEntryName: String = "",
    ): ClassifiedMediaFeedback? {
        val idNorm = normalizeMediaActionToken(actionId)
        val titleNorm = normalizeMediaActionToken(title)
        val iconNorm = normalizeMediaActionToken(iconEntryName)
        if (idNorm.isEmpty() && titleNorm.isEmpty() && iconNorm.isEmpty()) return null
        if (titleNorm in BARE_TRANSPORT_TITLES && idNorm in BARE_TRANSPORT_TITLES) return null

        val combined = "$idNorm | $titleNorm | $iconNorm"
        if (MEDIA_NON_FEEDBACK_EXCLUSIONS.any { combined.contains(it) }) return null

        // 1. Check DISLIKE strictly before LIKE (`"dislike"` / `"не нравится"` contain `"like"` / `"нравится"`!)
        val isDislike = DISLIKE_CUES.any { combined.contains(it) }
        if (isDislike) {
            val hasDislikedStateToken = Regex("(?:^|[^a-z0-9])disliked(?:$|[^a-z0-9])").containsMatchIn("$idNorm | $titleNorm")
            val active = DISLIKE_ACTIVE_CUES.any { combined.contains(it) } ||
                hasDislikedStateToken ||
                hasFilledDrawableIconCue(iconNorm)
            return ClassifiedMediaFeedback(MediaFeedbackKind.DISLIKE, isActive = active)
        }

        if (titleNorm in BARE_TRANSPORT_TITLES) return null

        // 2. Check LIKE / Heart / Favorite / Thumbs-Up / 1-Tap Collection
        val isLike = LIKE_CUES.any { combined.contains(it) } || LIKE_TOKEN_REGEX.containsMatchIn(combined)
        if (isLike) {
            val explicitActive = LIKE_ALREADY_ACTIVE_CUES.any { combined.contains(it) }
            val explicitInactiveAdd = !explicitActive && LIKE_INACTIVE_ADD_CUES.any { "$idNorm | $titleNorm".contains(it) }
            val hasStandaloneLikedWord = !combined.contains("liked_songs") &&
                Regex("(?:^|[^a-z0-9])(liked|loved)(?:$|[^a-z0-9])").containsMatchIn("$idNorm | $titleNorm")
            val active = when {
                explicitActive -> true
                hasFilledDrawableIconCue(iconNorm) -> true
                explicitInactiveAdd -> false
                hasStandaloneLikedWord -> true
                else -> false
            }
            return ClassifiedMediaFeedback(MediaFeedbackKind.LIKE, isActive = active)
        }

        return null
    }

    // =========================================================================
    // Live Phone Call, VoIP & Video Meeting Telemetry
    // (Phone Dialers, Yandex Telemost, Google Meet, Zoom, Kontur.Talk, SaluteJazz,
    // VK Calls, MAX, MTS Link, Teams, Discord, TrueConf, Telegram, WhatsApp)
    // =========================================================================

    private data class CallBrandSpec(
        val defaultLabel: String,
        val argb: Long,
        val dedicatedDialerOrConference: Boolean,
        val defaultVideo: Boolean,
    )

    private val KNOWN_CALL_PACKAGES: Map<String, CallBrandSpec> = mapOf(
        // System & OEM Phone Dialers
        "com.google.android.dialer" to CallBrandSpec("Телефон", 0xFF10B981L, dedicatedDialerOrConference = true, defaultVideo = false),
        "com.android.incallui" to CallBrandSpec("Телефон", 0xFF10B981L, dedicatedDialerOrConference = true, defaultVideo = false),
        "com.android.dialer" to CallBrandSpec("Телефон", 0xFF10B981L, dedicatedDialerOrConference = true, defaultVideo = false),
        "com.android.phone" to CallBrandSpec("Телефон", 0xFF10B981L, dedicatedDialerOrConference = true, defaultVideo = false),
        "com.android.server.telecom" to CallBrandSpec("Телефон", 0xFF10B981L, dedicatedDialerOrConference = true, defaultVideo = false),
        "com.xiaomi.incallui" to CallBrandSpec("Телефон", 0xFF10B981L, dedicatedDialerOrConference = true, defaultVideo = false),
        "com.android.contacts" to CallBrandSpec("Телефон", 0xFF10B981L, dedicatedDialerOrConference = false, defaultVideo = false),
        "com.samsung.android.incallui" to CallBrandSpec("Телефон", 0xFF10B981L, dedicatedDialerOrConference = true, defaultVideo = false),
        "com.samsung.android.dialer" to CallBrandSpec("Телефон", 0xFF10B981L, dedicatedDialerOrConference = true, defaultVideo = false),
        "com.oplus.dialer" to CallBrandSpec("Телефон", 0xFF10B981L, dedicatedDialerOrConference = true, defaultVideo = false),
        "com.oneplus.dialer" to CallBrandSpec("Телефон", 0xFF10B981L, dedicatedDialerOrConference = true, defaultVideo = false),
        "com.asus.dialer" to CallBrandSpec("Телефон", 0xFF10B981L, dedicatedDialerOrConference = true, defaultVideo = false),
        "com.truecaller" to CallBrandSpec("Truecaller", 0xFF0087FFL, dedicatedDialerOrConference = false, defaultVideo = false),

        // Video Conferencing & Workplace Platforms
        "ru.yandex.telemost" to CallBrandSpec("Яндекс Телемост", 0xFF10B981L, dedicatedDialerOrConference = true, defaultVideo = true),
        "com.google.android.apps.meetings" to CallBrandSpec("Google Meet", 0xFF10B981L, dedicatedDialerOrConference = true, defaultVideo = true),
        "com.google.android.apps.tachyon" to CallBrandSpec("Google Meet", 0xFF10B981L, dedicatedDialerOrConference = true, defaultVideo = true),
        "us.zoom.videomeetings" to CallBrandSpec("Zoom", 0xFF2D8CFFL, dedicatedDialerOrConference = true, defaultVideo = true),
        "ru.skbkontur.talk" to CallBrandSpec("Контур.Толк", 0xFF0EA5E9L, dedicatedDialerOrConference = true, defaultVideo = true),
        "ru.sberbank.jazz" to CallBrandSpec("СалютДжаз", 0xFF10B981L, dedicatedDialerOrConference = true, defaultVideo = true),
        "ru.salutejazz.app" to CallBrandSpec("СалютДжаз", 0xFF10B981L, dedicatedDialerOrConference = true, defaultVideo = true),
        "com.vk.calls" to CallBrandSpec("ВК Звонки", 0xFF0077FFL, dedicatedDialerOrConference = true, defaultVideo = true),
        "ru.mts.link" to CallBrandSpec("МТС Линк", 0xFFE11D48L, dedicatedDialerOrConference = true, defaultVideo = true),
        "ru.webinar.mobile" to CallBrandSpec("МТС Линк", 0xFFE11D48L, dedicatedDialerOrConference = true, defaultVideo = true),
        "com.trueconf.videochat" to CallBrandSpec("TrueConf", 0xFF0D9488L, dedicatedDialerOrConference = true, defaultVideo = true),
        "org.jitsi.meet" to CallBrandSpec("Jitsi Meet", 0xFF2563EBL, dedicatedDialerOrConference = true, defaultVideo = true),
        "com.cisco.wx2.android" to CallBrandSpec("Webex", 0xFF0EA5E9L, dedicatedDialerOrConference = true, defaultVideo = true),

        // Messengers with VoIP & Group Calls (not dedicated: require explicit call category/style/actions!)
        "ru.oneme.app" to CallBrandSpec("MAX", 0xFF3B82F6L, dedicatedDialerOrConference = false, defaultVideo = false),
        "org.telegram.messenger" to CallBrandSpec("Telegram", 0xFF2AABEE, dedicatedDialerOrConference = false, defaultVideo = false),
        "org.telegram.messenger.web" to CallBrandSpec("Telegram", 0xFF2AABEE, dedicatedDialerOrConference = false, defaultVideo = false),
        "org.thunderdog.challegram" to CallBrandSpec("Telegram X", 0xFF2AABEE, dedicatedDialerOrConference = false, defaultVideo = false),
        "com.whatsapp" to CallBrandSpec("WhatsApp", 0xFF25D366L, dedicatedDialerOrConference = false, defaultVideo = false),
        "com.whatsapp.w4b" to CallBrandSpec("WhatsApp Business", 0xFF25D366L, dedicatedDialerOrConference = false, defaultVideo = false),
        "com.vkontakte.android" to CallBrandSpec("VK", 0xFF0077FFL, dedicatedDialerOrConference = false, defaultVideo = false),
        "com.vk.im" to CallBrandSpec("VK Мессенджер", 0xFF0077FFL, dedicatedDialerOrConference = false, defaultVideo = false),
        "com.yandex.messenger" to CallBrandSpec("Яндекс Мессенджер", 0xFF3B82F6L, dedicatedDialerOrConference = false, defaultVideo = false),
        "com.bitrix24.android" to CallBrandSpec("Битрикс24", 0xFF00AEEFL, dedicatedDialerOrConference = false, defaultVideo = false),
        "com.microsoft.teams" to CallBrandSpec("Teams", 0xFF6366F1L, dedicatedDialerOrConference = false, defaultVideo = true),
        "com.discord" to CallBrandSpec("Discord", 0xFF5865F2L, dedicatedDialerOrConference = false, defaultVideo = false),
        "com.viber.voip" to CallBrandSpec("Viber", 0xFF7360F2L, dedicatedDialerOrConference = false, defaultVideo = false),
        "org.thoughtcrime.securesms" to CallBrandSpec("Signal", 0xFF3A76F0L, dedicatedDialerOrConference = false, defaultVideo = false),
        "com.skype.raider" to CallBrandSpec("Skype", 0xFF00AFF0L, dedicatedDialerOrConference = false, defaultVideo = true),
    )

    private val MISSED_OR_ENDED_CALL_EXCLUSIONS = listOf(
        "пропущен", "неотвечен", "вызов завершен", "звонок завершен", "встреча завершена",
        "вызов отклонен", "не удалось дозвониться", "абонент не отвечает",
        "missed call", "missed video call", "call ended", "meeting ended", "call declined",
        "wasn't answered", "no answer", "voicemail", "голосовая почта",
    )

    private val LIVE_CALL_TEXT_CUES = listOf(
        "текущий вызов", "идет вызов", "идёт вызов", "идет звонок", "идёт звонок",
        "активный вызов", "активный звонок", "голосовой вызов", "видеовызов", "видеозвонок",
        "входящий вызов", "входящий звонок", "набор номера", "вызов…", "соединение…",
        "на удержании", "вы на встрече", "идет встреча", "идёт встреча", "видеовстреча",
        "телемост", "конференция", "в голосовом канале", "демонстрация экрана",
        "ongoing call", "active call", "current call", "incoming call", "video call",
        "voice call", "audio call", "in a call", "in a meeting", "ongoing meeting",
        "dialing", "calling…", "ringing…", "on hold", "screen sharing", "presenting",
    )

    private val INLINE_CALL_CLOCK_REGEX = Regex("\\b(\\d{1,2}:\\d{2}(?::\\d{2})?)\\b")

    private fun resolveCallBrand(packageName: String): CallBrandSpec? {
        KNOWN_CALL_PACKAGES[packageName]?.let { return it }
        return when {
            packageName.contains(".incallui") || packageName.endsWith(".dialer") ->
                CallBrandSpec("Телефон", 0xFF10B981L, dedicatedDialerOrConference = true, defaultVideo = false)
            packageName.startsWith("ru.yandex.telemost") ->
                CallBrandSpec("Яндекс Телемост", 0xFF10B981L, dedicatedDialerOrConference = true, defaultVideo = true)
            packageName.startsWith("us.zoom.") ->
                CallBrandSpec("Zoom", 0xFF2D8CFFL, dedicatedDialerOrConference = true, defaultVideo = true)
            packageName.startsWith("ru.skbkontur.talk") ->
                CallBrandSpec("Контур.Толк", 0xFF0EA5E9L, dedicatedDialerOrConference = true, defaultVideo = true)
            else -> null
        }
    }

    /**
     * Classifies a call notification button title into a semantic [CallActionRole], compact ergonomic label,
     * and active toggle state (e.g., `"Вкл. микрофон"` / `"Unmute"` means mic is currently muted!).
     */
    fun classifyCallAction(rawTitle: String): Triple<CallActionRole, String, Boolean> {
        val clean = rawTitle.trim()
        val lower = clean.lowercase(Locale.ROOT)

        // Ringback tone auxiliary button on Xiaomi/HyperOS Dialer ("Включить звуковой сигнал вызова")
        if (lower.contains("звуковой сигнал вызова") || lower.contains("сигнал вызова")) {
            val isOn = lower.startsWith("выкл")
            val shortLabel = if (isOn) "Сигнал вкл." else "Сигнал вызова"
            return Triple(CallActionRole.OTHER, shortLabel, isOn)
        }

        // 1. Hang up / Leave meeting / Decline
        if (listOf(
                "заверш", "сброс", "отклон", "повесить", "выйти", "покинуть", "окончить", "отбой",
                "hang up", "hangup", "end call", "end meeting", "leave", "decline", "reject", "disconnect",
            ).any { lower.contains(it) }
        ) {
            val shortLabel = when {
                lower.contains("выйти") || lower.contains("покинуть") -> "Выйти"
                lower.contains("отклон") -> "Отклонить"
                lower.contains("заверш") -> "Завершить"
                clean.length > 16 && lower.contains("leave") -> "Leave"
                clean.length > 16 && lower.contains("end") -> "End"
                else -> clean.take(16)
            }
            return Triple(CallActionRole.HANG_UP, shortLabel, false)
        }

        // 2. Answer / Accept / Join
        if (listOf(
                "ответить", "принять", "подключиться",
                "answer", "accept", "pick up",
            ).any { lower.contains(it) }
        ) {
            return Triple(CallActionRole.ANSWER, clean.take(16), false)
        }

        // 3. Microphone Mute / Unmute
        if (listOf(
                "микрофон", "выкл. звук", "выключить звук", "вкл. звук", "включить звук", "без звука",
                "mute", "unmute", "mic",
            ).any { lower.contains(it) }
        ) {
            val currentlyMuted = lower.contains("unmute") ||
                lower.startsWith("вкл") ||
                lower.contains("микрофон выкл") ||
                lower.contains("звук выкл") ||
                lower.contains("muted")
            val shortLabel = when {
                currentlyMuted && (lower.contains("микрофон") || lower.contains("звук")) -> "Микрофон выкл."
                lower.contains("микрофон") || lower.contains("звук") -> "Микрофон"
                currentlyMuted -> "Muted"
                else -> "Mute"
            }
            return Triple(CallActionRole.MUTE_MIC, shortLabel, currentlyMuted)
        }

        // 4. Speakerphone / Bluetooth / Audio route
        if (listOf(
                "динамик", "громк", "bluetooth", "наушник", "аудио",
                "speaker", "earpiece", "audio",
            ).any { lower.contains(it) }
        ) {
            val speakerActive = lower.startsWith("выкл") ||
                lower.contains("динамик вкл") ||
                lower.contains("громкая вкл") ||
                lower.contains("speaker on") ||
                lower.contains("speakerphone on") ||
                lower.contains("bluetooth")
            val shortLabel = when {
                lower.contains("bluetooth") -> "Bluetooth"
                lower.contains("громк") || lower.contains("динамик") -> "Динамик"
                lower.contains("speaker") -> "Speaker"
                else -> clean.take(16)
            }
            return Triple(CallActionRole.SPEAKER_OR_AUDIO, shortLabel, speakerActive)
        }

        // 5. Camera / Video toggle
        if (listOf("камер", "видео", "camera", "video").any { lower.contains(it) }) {
            val camOff = lower.startsWith("вкл") || lower.contains("turn on") || lower.contains("start video")
            val shortLabel = if (lower.contains("камер") || lower.contains("видео")) "Камера" else "Video"
            return Triple(CallActionRole.TOGGLE_VIDEO, shortLabel, !camOff)
        }

        // 6. Hold / Resume
        if (listOf("удерж", "возобнов", "продолж", "hold", "resume").any { lower.contains(it) }) {
            val onHold = lower.contains("возобнов") || lower.contains("продолж") || lower.contains("resume") || lower.contains("unhold")
            return Triple(CallActionRole.HOLD, clean.take(16), onHold)
        }

        val trimmed = if (clean.length > 20) clean.take(19).trimEnd() + "…" else clean
        return Triple(CallActionRole.OTHER, trimmed, false)
    }

    /**
     * Detects active cellular phone calls, VoIP calls (Telegram, WhatsApp, MAX, VK, Signal, Viber),
     * and live video meetings (Yandex Telemost, Google Meet, Zoom, Kontur.Talk, SaluteJazz, Teams, Discord)
     * while strictly rejecting missed/ended calls and regular chat messages!
     */
    fun isCallOrMeetingNotification(
        packageName: String,
        category: String?,
        isOngoing: Boolean,
        isCallStyle: Boolean,
        usesChronometer: Boolean,
        title: String,
        text: String,
        subText: String = "",
        actionTitles: List<String> = emptyList(),
    ): Boolean {
        val combined = "$title $text $subText".trim().lowercase(Locale.ROOT)
        if (combined.isEmpty() && !isCallStyle) return false

        if (!isCallStyle && MISSED_OR_ENDED_CALL_EXCLUSIONS.any { combined.contains(it) }) {
            return false
        }
        if (isCallStyle) {
            return true
        }

        val roles = actionTitles.map { classifyCallAction(it).first }
        val hasHangUpAction = roles.any { it == CallActionRole.HANG_UP }
        val hasAnswerAction = roles.any { it == CallActionRole.ANSWER }
        val hasHangUpOrAnswerAction = hasHangUpAction || hasAnswerAction
        val hasAudioOrMicAction = roles.any {
            it == CallActionRole.MUTE_MIC || it == CallActionRole.SPEAKER_OR_AUDIO || it == CallActionRole.TOGGLE_VIDEO
        }

        if (category == Notification.CATEGORY_CALL && (isOngoing || hasHangUpOrAnswerAction)) {
            return true
        }

        if (!isOngoing) return false

        // Outside CATEGORY_CALL / CallStyle, require HANG_UP (or ANSWER paired with HANG_UP/DECLINE) so Russian "Ответить" (Reply) never false-triggers!
        val hasCallTextCue = LIVE_CALL_TEXT_CUES.any { combined.contains(it) }
        if (hasHangUpAction && (hasAudioOrMicAction || hasCallTextCue || usesChronometer || hasAnswerAction)) {
            return true
        }

        val brand = resolveCallBrand(packageName)
        if (brand != null && brand.dedicatedDialerOrConference) {
            if (hasHangUpOrAnswerAction || hasAudioOrMicAction || hasCallTextCue || usesChronometer) {
                return true
            }
        }
        if (brand != null && hasCallTextCue && (usesChronometer || hasHangUpOrAnswerAction || hasAudioOrMicAction)) {
            return true
        }

        return false
    }

    fun parseCallOrMeetingFields(
        packageName: String,
        fallbackAppName: String,
        title: String,
        text: String,
        subText: String = "",
        callTypeExtra: Int = 0,
        isVideoExtra: Boolean = false,
        actionTitles: List<String> = emptyList(),
    ): ParsedCallOrMeetingFields {
        val brand = resolveCallBrand(packageName)
        val resolvedApp = brand?.defaultLabel?.takeIf { it.isNotEmpty() }
            ?: fallbackAppName.takeIf { it.isNotBlank() }
            ?: "Звонок"
        val tintArgb = brand?.argb ?: 0xFF10B981L

        val combinedLower = "$title $text $subText".lowercase(Locale.ROOT)
        val classifiedActions = actionTitles.map { classifyCallAction(it) }
        val hasAnswerBtn = classifiedActions.any { it.first == CallActionRole.ANSWER }

        val phase = when {
            callTypeExtra == 1 || hasAnswerBtn ||
                combinedLower.contains("входящ") || combinedLower.contains("incoming") || combinedLower.contains("ringing") ->
                CallPhase.INCOMING
            combinedLower.contains("удержан") || combinedLower.contains("on hold") ->
                CallPhase.ON_HOLD
            combinedLower.contains("демонстрац") || combinedLower.contains("показ экрана") ||
                combinedLower.contains("screen shar") || combinedLower.contains("presenting") ->
                CallPhase.SCREEN_SHARING
            combinedLower.contains("набор номера") || combinedLower.contains("соединени") ||
                combinedLower.contains("вызов…") || combinedLower.contains("dialing") || combinedLower.contains("calling…") ->
                CallPhase.DIALING
            else -> CallPhase.ACTIVE
        }

        val isVideo = isVideoExtra ||
            (brand?.defaultVideo == true && !combinedLower.contains("аудиозвонок") && !combinedLower.contains("голосовой")) ||
            listOf(
                "видео", "встреча", "телемост", "конференц", "вебинар",
                "video", "meeting", "meet", "zoom", "conference",
            ).any { combinedLower.contains(it) } ||
            classifiedActions.any { it.first == CallActionRole.TOGGLE_VIDEO }

        val mutedFromActions = classifiedActions.any { it.first == CallActionRole.MUTE_MIC && it.third }
        val mutedFromText = combinedLower.contains("микрофон выкл") ||
            combinedLower.contains("звук выкл") ||
            combinedLower.contains("без звука") ||
            combinedLower.contains("mic muted") ||
            combinedLower.contains("you are muted")

        val primaryCaller = listOf(title.trim(), subText.trim(), text.trim())
            .firstOrNull { it.isNotEmpty() && !it.equals(resolvedApp, ignoreCase = true) }
            ?: title.trim().ifEmpty { resolvedApp }

        val defaultPhaseStatus = when (phase) {
            CallPhase.INCOMING -> if (isVideo) "Входящий видеозвонок" else "Входящий вызов"
            CallPhase.DIALING -> "Соединение…"
            CallPhase.ON_HOLD -> "На удержании"
            CallPhase.SCREEN_SHARING -> "Демонстрация экрана"
            CallPhase.ACTIVE -> if (isVideo) "Видеовстреча" else "Текущий вызов"
        }

        val rawSubtitle = listOf(text.trim(), subText.trim())
            .firstOrNull { it.isNotEmpty() && !it.equals(primaryCaller, ignoreCase = true) }
            ?: defaultPhaseStatus

        val inlineClock = INLINE_CALL_CLOCK_REGEX.find("$text $subText")?.groupValues?.getOrNull(1)

        return ParsedCallOrMeetingFields(
            defaultAppName = resolvedApp,
            brandTintArgb = tintArgb,
            callerOrMeetingTitle = primaryCaller,
            statusSubtitle = rawSubtitle,
            phase = phase,
            isVideoCall = isVideo,
            isMutedHint = mutedFromActions || mutedFromText,
            inlineDurationBadge = inlineClock,
        )
    }

    private val CELLULAR_PHONE_DIALER_PACKAGES = setOf(
        "com.google.android.dialer",
        "com.android.incallui",
        "com.android.dialer",
        "com.android.phone",
        "com.android.server.telecom",
        "com.xiaomi.incallui",
        "com.android.contacts",
        "com.samsung.android.incallui",
        "com.samsung.android.dialer",
        "com.oplus.dialer",
        "com.oneplus.dialer",
        "com.asus.dialer",
        "com.huawei.contacts",
        "com.hihonor.contacts",
        "com.nothing.dialer",
        "com.truecaller",
    )

    private val CONFERENCE_ONLY_PACKAGES = setOf(
        "ru.yandex.telemost",
        "com.google.android.apps.meetings",
        "com.google.android.apps.tachyon",
        "us.zoom.videomeetings",
        "ru.skbkontur.talk",
        "ru.sberbank.jazz",
        "ru.salutejazz.app",
        "com.vk.calls",
        "ru.mts.link",
        "ru.webinar.mobile",
        "com.trueconf.videochat",
        "org.jitsi.meet",
        "com.cisco.wx2.android",
        "com.microsoft.teams",
        "com.discord",
    )

    private val MISSED_CALL_NOTIFICATION_CUES = listOf(
        "пропущенный вызов",
        "пропущенные вызовы",
        "пропущенных вызов",
        "пропущенный звонок",
        "пропущенные звонки",
        "пропущенных звонк",
        "неотвеченный вызов",
        "неотвеченный звонок",
        "missed call",
        "missed calls",
        "appel manqué",
        "appels manqués",
        "مكالمة فائتة",
        "مكالمات فائتة",
    )

    private val GENERIC_CALL_HEADER_PREFIXES = listOf(
        "входящий вызов",
        "входящий звонок",
        "входящий аудиовызов",
        "входящий видеовызов",
        "пропущенный вызов",
        "пропущенные вызовы",
        "пропущенных вызовов",
        "пропущенных вызова",
        "пропущенный звонок",
        "пропущенные звонки",
        "пропущенных звонков",
        "пропущенных звонка",
        "неотвеченный вызов",
        "неотвеченный звонок",
        "текущий вызов",
        "активный вызов",
        "вызов",
        "звонок",
        "телефон",
        "неизвестный",
        "незнакомый",
        "возможно, спам",
        "подозрение на спам",
        "похоже на спам",
        "нежелательный звонок",
        "возможно, доставка",
        "возможно, реклама",
        "incoming call",
        "incoming voice call",
        "missed call",
        "missed calls",
        "ongoing call",
        "active call",
        "phone",
        "unknown",
        "unknown caller",
        "suspected spam",
        "likely spam",
        "potential spam",
        "scam likely",
        "appel entrant",
        "appel manqué",
        "appels manqués",
        "مكالمة واردة",
        "مكالمة فائتة",
    )

    private val BOILERPLATE_CALL_SUBTITLES = setOf(
        "входящий вызов",
        "входящий звонок",
        "пропущенный вызов",
        "пропущенные вызовы",
        "неотвеченный вызов",
        "текущий вызов",
        "идет вызов",
        "идёт вызов",
        "активный вызов",
        "телефон",
        "звонок",
        "вызов",
        "sim 1",
        "sim 2",
        "sim1",
        "sim2",
        "incoming call",
        "missed call",
        "missed calls",
        "ongoing call",
        "active call",
        "phone",
        "appel entrant",
        "appel manqué",
        "مكالمة واردة",
        "مكالمة فائتة",
    )

    private val PAREN_TRAILING_COUNT_REGEX = Regex("\\((\\d{1,2})\\)$")
    private val LEADING_MISSED_COUNT_REGEX = Regex(
        "(?:^|\\s)(\\d{1,2})\\s+(?:пропущенн|неотвеченн|missed\\s+call|appels?\\s+manqu)",
        RegexOption.IGNORE_CASE,
    )
    private val INLINE_PHONE_CLEANUP_REGEX = Regex("\\+?\\d[\\d\\s().\\-]{6,22}\\d")

    fun isCellularPhoneDialerPackage(packageName: String): Boolean {
        val pkg = packageName.trim().lowercase(Locale.ROOT)
        if (pkg.isEmpty()) return false
        if (pkg in CELLULAR_PHONE_DIALER_PACKAGES) return true
        return pkg.contains(".incallui") || pkg.endsWith(".dialer")
    }

    fun isConferenceOnlyPackage(packageName: String): Boolean {
        val pkg = packageName.trim().lowercase(Locale.ROOT)
        if (pkg in CONFERENCE_ONLY_PACKAGES) return true
        return pkg.startsWith("ru.yandex.telemost") ||
            pkg.startsWith("us.zoom.") ||
            pkg.startsWith("ru.skbkontur.talk")
    }

    fun isMissedCallNotification(
        packageName: String,
        category: String?,
        isOngoing: Boolean,
        title: String,
        text: String,
        subText: String = "",
    ): Boolean {
        if (isOngoing) return false
        if (isConferenceOnlyPackage(packageName)) return false
        if (category == "missed_call") return true
        if (!isCellularPhoneDialerPackage(packageName)) return false
        val combined = "$title $text $subText".trim().lowercase(Locale.ROOT)
        if (combined.isEmpty()) return false
        return MISSED_CALL_NOTIFICATION_CUES.any { combined.contains(it) }
    }

    fun extractMissedCallCount(title: String, text: String, subText: String = ""): Int {
        for (part in listOf(title.trim(), text.trim(), subText.trim())) {
            val paren = PAREN_TRAILING_COUNT_REGEX.find(part)?.groupValues?.getOrNull(1)?.toIntOrNull()
            if (paren != null && paren in 2..99) return paren
            val lead = LEADING_MISSED_COUNT_REGEX.find(part)?.groupValues?.getOrNull(1)?.toIntOrNull()
            if (lead != null && lead in 2..99) return lead
        }
        return 1
    }

    fun classifyMissedCallInlineAction(rawActionTitle: String): MissedCallInlineActionRole? {
        val lower = rawActionTitle.trim().lowercase(Locale.ROOT)
        if (lower.isEmpty()) return null
        if (listOf(
                "перезвон",
                "позвон",
                "набрать",
                "обратный вызов",
                "call back",
                "callback",
                "call",
                "rappeler",
                "اتصال",
                "معاودة الاتصال",
            ).any { lower.contains(it) }
        ) {
            return MissedCallInlineActionRole.CALL_BACK
        }
        if (listOf(
                "сообщен",
                "смс",
                "написать",
                "message",
                "sms",
                "text",
                "رسالة",
            ).any { lower.contains(it) }
        ) {
            return MissedCallInlineActionRole.MESSAGE
        }
        return null
    }

    internal fun isGenericCallOrCallerIdHeader(rawHeader: String): Boolean {
        val clean = rawHeader.trim().lowercase(Locale.ROOT)
        if (clean.isEmpty()) return true
        if (RuEnSearchMatcher.parsePhoneNumber(clean) != null) return true
        val strippedCount = clean
            .replace(PAREN_TRAILING_COUNT_REGEX, "")
            .replace(Regex("^\\d{1,2}\\s+"), "")
            .trim()
        return GENERIC_CALL_HEADER_PREFIXES.any { prefix ->
            strippedCount == prefix ||
                strippedCount.startsWith("$prefix:") ||
                strippedCount.startsWith("$prefix ·") ||
                strippedCount.startsWith("$prefix (") ||
                strippedCount.startsWith("$prefix —") ||
                strippedCount.startsWith("$prefix -")
        }
    }

    /**
     * Extracts an unknown incoming caller from an active ringing call notification.
     * Strictly returns `null` for saved contacts (`"Алексей"`, `"Мама"` or [isKnownSavedContact] = `true`).
     */
    fun extractUnknownCallerFromNotification(
        title: String,
        callExtraTitle: String = "",
        text: String = "",
        subText: String = "",
        fallbackTelUri: String = "",
        contactsPermissionGranted: Boolean = false,
        isKnownSavedContact: Boolean = false,
    ): UnknownCallerParseResult? {
        if (isKnownSavedContact) return null

        val primaryTitle = callExtraTitle.trim().ifEmpty { title.trim() }
        val candidates = listOf(callExtraTitle.trim(), title.trim(), text.trim(), subText.trim())
            .filter { it.isNotEmpty() }

        var matchedPhone: NormalizedPhone? = null
        var phoneSourceField = ""
        for (field in candidates) {
            val parsed = RuEnSearchMatcher.extractPhoneFromClipboard(field)
            if (parsed != null) {
                matchedPhone = parsed
                phoneSourceField = field
                break
            }
        }

        if (matchedPhone == null && fallbackTelUri.startsWith("tel:", ignoreCase = true) && isGenericCallOrCallerIdHeader(primaryTitle)) {
            val rawUriNum = java.net.URLDecoder.decode(fallbackTelUri.substring(4), "UTF-8")
            matchedPhone = RuEnSearchMatcher.extractPhoneFromClipboard(rawUriNum)
        }

        val phone = matchedPhone ?: return null

        if (!contactsPermissionGranted) {
            val primaryIsDirectPhone = RuEnSearchMatcher.parsePhoneNumber(primaryTitle) != null
            val primaryContainsPhoneWithoutPersonName = if (!primaryIsDirectPhone && primaryTitle.isNotEmpty()) {
                val parsedInPrimary = RuEnSearchMatcher.extractPhoneFromClipboard(primaryTitle)
                if (parsedInPrimary != null) {
                    val residual = primaryTitle
                        .replace(INLINE_PHONE_CLEANUP_REGEX, "")
                        .replace(Regex("[:·•|\\-()]+"), " ")
                        .trim()
                    isGenericCallOrCallerIdHeader(residual)
                } else {
                    false
                }
            } else {
                primaryIsDirectPhone
            }
            if (!primaryContainsPhoneWithoutPersonName && !isGenericCallOrCallerIdHeader(primaryTitle)) {
                return null
            }
        }

        val cleanHint = extractNonBoilerplateCallerHint(
            primaryTitle = primaryTitle,
            phoneSourceField = phoneSourceField,
            text = text,
            subText = subText,
            phone = phone,
        )

        return UnknownCallerParseResult(
            phone = phone,
            callerHint = cleanHint,
        )
    }

    /**
     * Parses a Missed Call notification into a rich [MissedCallParseResult] supporting BOTH:
     * 1. **Unknown missed numbers** (`phone != null`, `isSavedContact = false`, `callerHint` preserved), and
     * 2. **Saved contact missed calls** (`contactDisplayName = "Алексей"`, optional `phone`, `isSavedContact = true`).
     */
    fun parseMissedCallNotification(
        title: String,
        callExtraTitle: String = "",
        text: String = "",
        subText: String = "",
        fallbackTelUri: String = "",
        resolvedContactNameForPhone: String? = null,
    ): MissedCallParseResult? {
        val missedCount = extractMissedCallCount(title, text, subText)
        val primaryTitle = callExtraTitle.trim().ifEmpty { title.trim() }
        val candidates = listOf(callExtraTitle.trim(), title.trim(), text.trim(), subText.trim())
            .filter { it.isNotEmpty() }

        var visiblePhone: NormalizedPhone? = null
        var phoneSourceField = ""
        for (field in candidates) {
            val parsed = RuEnSearchMatcher.extractPhoneFromClipboard(field)
            if (parsed != null) {
                visiblePhone = parsed
                phoneSourceField = field
                break
            }
        }

        val uriPhone = if (fallbackTelUri.startsWith("tel:", ignoreCase = true)) {
            val rawUriNum = java.net.URLDecoder.decode(fallbackTelUri.substring(4), "UTF-8")
            RuEnSearchMatcher.extractPhoneFromClipboard(rawUriNum)
        } else {
            null
        }
        val effectivePhone = visiblePhone ?: uriPhone

        // Detect an explicit human contact name in non-generic fields (e.g. title="Пропущенный вызов", text="Алексей"
        // OR title="Алексей", text="Пропущенный вызов")
        val explicitPersonField = candidates.firstOrNull { field ->
            !isGenericCallOrCallerIdHeader(field) &&
                RuEnSearchMatcher.parsePhoneNumber(field) == null &&
                run {
                    val withoutPhone = field.replace(INLINE_PHONE_CLEANUP_REGEX, "").trim(' ', '·', '•', '-', '—', ':', ',', '|', '(', ')')
                    withoutPhone.length in 2..48 &&
                        withoutPhone.any { it.isLetter() } &&
                        !isGenericCallOrCallerIdHeader(withoutPhone) &&
                        withoutPhone.lowercase(Locale.ROOT) !in BOILERPLATE_CALL_SUBTITLES
                }
        }?.let { rawField ->
            rawField.replace(INLINE_PHONE_CLEANUP_REGEX, "").trim(' ', '·', '•', '-', '—', ':', ',', '|', '(', ')').trim()
        }

        // Note: Region hints like "Московская обл." sit in subText/text when primaryTitle or text is a raw phone number!
        val primaryIsGenericOrPhone = isGenericCallOrCallerIdHeader(primaryTitle) ||
            RuEnSearchMatcher.extractPhoneFromClipboard(primaryTitle) != null

        val resolvedContactName = resolvedContactNameForPhone?.trim()?.takeIf { it.isNotEmpty() }
        if (resolvedContactName != null) {
            return MissedCallParseResult(
                phone = effectivePhone,
                contactDisplayName = resolvedContactName,
                callerHint = null,
                missedCount = missedCount,
                isSavedContact = true,
            )
        }

        // Case A: Visible phone number AND primary identity is a raw number / generic missed-call header (unknown missed caller!)
        if (visiblePhone != null && primaryIsGenericOrPhone) {
            val hint = extractNonBoilerplateCallerHint(
                primaryTitle = primaryTitle,
                phoneSourceField = phoneSourceField,
                text = text,
                subText = subText,
                phone = visiblePhone,
            )
            return MissedCallParseResult(
                phone = visiblePhone,
                contactDisplayName = null,
                callerHint = hint,
                missedCount = missedCount,
                isSavedContact = false,
            )
        }

        // Case B: Named saved contact in missed-call notification (e.g. title="Пропущенный вызов", text="Мама" or title="Алексей")
        if (!explicitPersonField.isNullOrBlank()) {
            return MissedCallParseResult(
                phone = effectivePhone,
                contactDisplayName = explicitPersonField,
                callerHint = null,
                missedCount = missedCount,
                isSavedContact = true,
            )
        }

        // Case C: Generic missed-call header + tel: URI fallback without contact name
        if (uriPhone != null) {
            return MissedCallParseResult(
                phone = uriPhone,
                contactDisplayName = null,
                callerHint = null,
                missedCount = missedCount,
                isSavedContact = false,
            )
        }

        return null
    }

    private fun extractNonBoilerplateCallerHint(
        primaryTitle: String,
        phoneSourceField: String,
        text: String,
        subText: String,
        phone: NormalizedPhone,
    ): String? {
        val hintCandidates = buildList {
            if (primaryTitle.isNotEmpty() && primaryTitle != phoneSourceField && RuEnSearchMatcher.parsePhoneNumber(primaryTitle) == null) {
                add(primaryTitle)
            }
            if (text.isNotBlank() && text.trim() != phoneSourceField) add(text.trim())
            if (subText.isNotBlank() && subText.trim() != phoneSourceField) add(subText.trim())
        }
        return hintCandidates
            .map { raw ->
                raw
                    .replace(phone.displayFormatted, "")
                    .replace(phone.e164, "")
                    .replace(INLINE_PHONE_CLEANUP_REGEX, "")
                    .replace(INLINE_CALL_CLOCK_REGEX, "")
                    .trim(' ', '·', '•', '-', '—', ':', ',', '|')
                    .trim()
            }
            .firstOrNull { candidate ->
                val norm = candidate.lowercase(Locale.ROOT)
                    .replace(PAREN_TRAILING_COUNT_REGEX, "")
                    .replace(Regex("^\\d{1,2}\\s+"), "")
                    .trim()
                candidate.length in 3..46 &&
                    candidate.any { it.isLetter() } &&
                    norm !in BOILERPLATE_CALL_SUBTITLES &&
                    !MISSED_CALL_NOTIFICATION_CUES.any { norm == it }
            }
    }

    fun isPostCallWidgetActive(
        state: RecentPostCallWidgetState?,
        nowWallMs: Long,
        blockedNumbers: Set<String>,
    ): Boolean {
        if (state == null) return false
        val e164 = state.phone?.e164
        if (e164 != null && e164 in blockedNumbers) return false
        return nowWallMs < state.expiresAtWallMs
    }
}

data class NoisyChannelOffender(
    val packageName: String,
    val channelId: String,
    val channelKey: String,
    val channelName: String,
    val sampleTitle: String,
    val count: Int,
    val isLikelyPromoOrBulk: Boolean,
    val isUserPriority: Boolean,
    val dismissableKeys: List<String>,
    val items: List<InlineNotificationItem> = emptyList(),
)

data class NotificationOverloadReport(
    val totalCount: Int,
    val appCount: Int,
    val isOverloaded: Boolean,
    val priorityConversationPackages: List<String>,
    val latestPriorityItem: InlineNotificationItem?,
    val priorityItems: List<InlineNotificationItem> = emptyList(),
    val backgroundCount: Int,
    val dismissableNoiseKeys: List<String>,
    val offenders: List<NoisyChannelOffender>,
)

/**
 * Non-intrusive On-Device Notification Overload & Spam-Channel Detox Analyzer:
 * - Separates real human conversations / urgent alerts (`RemoteInput`, `isConversation`, `CATEGORY_MESSAGE/CALL/ALARM/EVENT/REMINDER`)
 *   from marketing, promo, recommendation, and bulk channel floods.
 * - Triggers Calm Digest Mode when notifications pile up (`totalCount >= 8`, `appCount >= 5`, or `noiseCount >= 4`)
 *   so the Home Screen shrinks into a calm 1-line bar instead of turning into a second notification dump!
 * - Ranks exact `(packageName, channelId)` offenders so users can disable spam channels in 1 tap via Android Channel Settings.
 */
object NotificationOverloadAnalyzer {
    private val PROMO_TOKENS = listOf(
        "акци", "скидк", "промокод", "распродаж", "кешбэк", "кэшбэк", "выгод", "бонус",
        "рекоменд", "подборк", "рассылк", "дайджест", "купон", "подарк", "спецпредлож",
        "promo", "discount", "sale", "cashback", "special offer", "newsletter", "digest", "deal",
    )

    private val URGENT_CATEGORIES = setOf(
        Notification.CATEGORY_MESSAGE,
        Notification.CATEGORY_CALL,
        Notification.CATEGORY_ALARM,
        Notification.CATEGORY_EVENT,
        Notification.CATEGORY_REMINDER,
    )

    private val PROMO_CATEGORIES = setOf(
        Notification.CATEGORY_PROMO,
        Notification.CATEGORY_RECOMMENDATION,
    )

    fun containsPromoSignal(channelName: String, title: String, text: String): Boolean {
        val hay = "$channelName $title $text".lowercase(Locale.ROOT)
        return PROMO_TOKENS.any { hay.contains(it) }
    }

    fun buildChannelKey(packageName: String, channelId: String): String =
        "${packageName.trim()}|${channelId.trim()}"

    fun isChannelMuted(
        packageName: String,
        channelId: String,
        mutedPackages: Set<String>,
        mutedChannels: Set<String>,
    ): Boolean {
        if (packageName in mutedPackages) return true
        val key = buildChannelKey(packageName, channelId)
        return key in mutedChannels
    }

    fun isChannelPriority(
        packageName: String,
        channelId: String,
        priorityChannels: Set<String>,
    ): Boolean {
        if (priorityChannels.isEmpty()) return false
        val key = buildChannelKey(packageName, channelId)
        return key in priorityChannels || packageName in priorityChannels
    }

    fun isDirectPriorityItem(
        item: InlineNotificationItem,
        priorityChannels: Set<String> = emptySet(),
    ): Boolean {
        if (isChannelPriority(item.packageName, item.channelId, priorityChannels)) return true
        if (item.category in PROMO_CATEGORIES) return false
        if (containsPromoSignal(item.channelName, "", "") && !item.actions.any { it.supportsInlineReply }) {
            return false
        }
        return item.isConversation ||
            item.actions.any { it.supportsInlineReply } ||
            item.category in URGENT_CATEGORIES
    }

    fun analyze(
        activeByPkg: Map<String, List<InlineNotificationItem>>,
        calmDigestEnabled: Boolean = true,
        priorityChannels: Set<String> = emptySet(),
    ): NotificationOverloadReport {
        val allItems = activeByPkg.values.flatten()
        val totalCount = allItems.size
        val appCount = activeByPkg.count { it.value.isNotEmpty() }
        if (totalCount == 0) {
            return NotificationOverloadReport(
                totalCount = 0,
                appCount = 0,
                isOverloaded = false,
                priorityConversationPackages = emptyList(),
                latestPriorityItem = null,
                priorityItems = emptyList(),
                backgroundCount = 0,
                dismissableNoiseKeys = emptyList(),
                offenders = emptyList(),
            )
        }

        val byChannel = allItems.groupBy { it.packageName to it.channelId }
        val dismissableNoise = ArrayList<String>()
        val offenders = ArrayList<NoisyChannelOffender>(byChannel.size)

        for ((pkgAndChannel, group) in byChannel) {
            val (pkg, chId) = pkgAndChannel
            val chKey = buildChannelKey(pkg, chId)
            val sortedItems = group.sortedByDescending { it.postTimeMs }
            val newest = sortedItems.first()
            val chName = sortedItems.firstNotNullOfOrNull { it.channelName.takeIf { n -> n.isNotBlank() } }.orEmpty()
            val isUserStarred = isChannelPriority(pkg, chId, priorityChannels)
            val hasDirectReply = sortedItems.any { it.actions.any { a -> a.supportsInlineReply } }
            // Strictly mark as marketing/promo ONLY when Android category or explicit promo keywords match —
            // and never mark a user-starred Priority channel as promo!
            val isPromoGroup = !isUserStarred && (
                sortedItems.any { it.category in PROMO_CATEGORIES } ||
                    (!hasDirectReply && sortedItems.any { containsPromoSignal(it.channelName, it.title, it.text) })
                )

            val sweepableKeys = if (isUserStarred) {
                emptyList()
            } else {
                sortedItems
                    .filter { !it.isOngoing && (isPromoGroup || !isDirectPriorityItem(it, priorityChannels)) }
                    .map { it.key }
            }

            dismissableNoise.addAll(sweepableKeys)

            val previewSample = buildString {
                val t = newest.title.trim()
                val body = newest.text.trim()
                if (t.isNotEmpty()) {
                    append(t)
                    if (body.isNotEmpty() && !body.equals(t, ignoreCase = true)) {
                        append(": ")
                        append(body)
                    }
                } else {
                    append(body)
                }
            }.take(72)

            offenders.add(
                NoisyChannelOffender(
                    packageName = pkg,
                    channelId = chId,
                    channelKey = chKey,
                    channelName = chName,
                    sampleTitle = previewSample,
                    count = sortedItems.size,
                    isLikelyPromoOrBulk = isPromoGroup,
                    isUserPriority = isUserStarred,
                    dismissableKeys = sweepableKeys,
                    items = sortedItems,
                ),
            )
        }

        val sortedOffenders = offenders.sortedWith(
            compareByDescending<NoisyChannelOffender> { it.count }
                .thenByDescending { if (it.isLikelyPromoOrBulk) 1 else 0 }
                .thenBy { it.packageName },
        )

        val prioritySorted = allItems
            .filter { isDirectPriorityItem(it, priorityChannels) }
            .sortedWith(
                compareByDescending<InlineNotificationItem> {
                    if (isChannelPriority(it.packageName, it.channelId, priorityChannels)) 1 else 0
                }.thenByDescending { it.postTimeMs },
            )

        // Keep up to 3 distinct-channel priority cards visible above the Calm Digest bar!
        val heroPriorityList = ArrayList<InlineNotificationItem>(3)
        val seenHeroChannels = HashSet<String>()
        for (item in prioritySorted) {
            val ck = buildChannelKey(item.packageName, item.channelId)
            if (seenHeroChannels.add(ck)) {
                heroPriorityList.add(item)
                if (heroPriorityList.size >= 3) break
            }
        }
        // Only show multiple hero cards when explicitly marked ★ Priority; otherwise keep 1 calm conversation card
        val effectiveHeroItems = if (priorityChannels.isNotEmpty()) {
            heroPriorityList
        } else {
            heroPriorityList.take(1)
        }

        val latestPriority = effectiveHeroItems.firstOrNull()
        val priorityPkgs = prioritySorted.map { it.packageName }.distinct()
        val uniqueNoiseKeys = dismissableNoise.distinct()

        val overloaded = calmDigestEnabled && (
            totalCount >= 8 ||
                appCount >= 5 ||
                uniqueNoiseKeys.size >= 4
            )

        val shownCount = if (overloaded) effectiveHeroItems.size else 0
        val bgCount = (totalCount - shownCount).coerceAtLeast(0)

        return NotificationOverloadReport(
            totalCount = totalCount,
            appCount = appCount,
            isOverloaded = overloaded,
            priorityConversationPackages = priorityPkgs,
            latestPriorityItem = latestPriority,
            priorityItems = effectiveHeroItems,
            backgroundCount = bgCount,
            dismissableNoiseKeys = uniqueNoiseKeys,
            offenders = sortedOffenders,
        )
    }
}
