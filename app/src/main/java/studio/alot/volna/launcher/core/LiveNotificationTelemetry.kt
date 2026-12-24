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

/**
 * Pure, zero-allocation-friendly & 100% JVM-unit-testable telemetry classifier and parser
 * extracting rich Turn-by-Turn Navigation (Yandex Maps, Yandex Navigator, 2GIS, Google Maps,
 * Waze, Organic Maps, OsmAnd, MAPS.ME) from both standard Notification extras and inflated
 * custom `RemoteViews` text hierarchies, alongside active File / App Downloads.
 */
object LiveNotificationTelemetry {

    const val SESSION_NAVIGATION = "nav"
    const val SESSION_RIDE_DELIVERY = "ride_delivery"
    const val SESSION_DOWNLOADS = "downloads"
    const val SESSION_MUSIC = "music"
    const val SESSION_CALENDAR = "calendar"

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
