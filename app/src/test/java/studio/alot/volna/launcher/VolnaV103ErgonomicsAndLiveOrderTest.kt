package studio.alot.volna.launcher

import android.app.Notification
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import studio.alot.volna.launcher.core.LiveNotificationTelemetry
import studio.alot.volna.launcher.core.RideDeliveryKind
import studio.alot.volna.launcher.home.glass.resolveAdjacentHorizontalBucket
import studio.alot.volna.launcher.home.wave.moveItemInOrderedList
import studio.alot.volna.launcher.home.wave.resolveAdjacentLetterFromOverscroll
import studio.alot.volna.launcher.home.wave.sanitizeAndOrderSelectedPackages

class VolnaV103ErgonomicsAndLiveOrderTest {

    @Test
    fun pickerSelectionSanitizerEliminatesUninstalledNumberingGapsAndPreservesOrder() {
        // Reproduces screenshot 1000025771.jpg where 7 packages were saved (positions 1..7)
        // while 3 of them (indices 1, 3, 4 -> numbers 2, 4, 5) were not installed on device!
        val savedInitial = listOf(
            "org.telegram.messenger",     // #1 installed
            "ru.oneme.app",               // #2 NOT installed
            "com.whatsapp",               // #3 installed
            "org.mozilla.firefox",        // #4 NOT installed
            "com.google.android.apps.bard", // #5 NOT installed
            "com.android.settings",       // #6 installed
            "com.beeper.android",         // #7 installed
            "com.whatsapp",               // duplicate guard
        )
        val installedSet = setOf(
            "org.telegram.messenger",
            "com.whatsapp",
            "com.android.settings",
            "com.beeper.android",
            "ru.dublgis.dgismobile",
        )

        val clean = sanitizeAndOrderSelectedPackages(savedInitial, installedSet)
        assertEquals(
            listOf(
                "org.telegram.messenger",
                "com.whatsapp",
                "com.android.settings",
                "com.beeper.android",
            ),
            clean,
        )
        // Every selected item now receives strictly sequential 1, 2, 3, 4 badge numbers!
        clean.forEachIndexed { index, pkg ->
            assertEquals(index + 1, clean.indexOf(pkg) + 1)
        }
    }

    @Test
    fun moveItemInOrderedListReordersFavoritesAndDockCleanly() {
        val base = listOf("tg", "wa", "settings", "beeper")
        // Drag Beeper (#4 -> #2)
        assertEquals(listOf("tg", "beeper", "wa", "settings"), moveItemInOrderedList(base, 3, 1))
        // Move Telegram (#1 -> #4)
        assertEquals(listOf("wa", "settings", "beeper", "tg"), moveItemInOrderedList(base, 0, 3))
        // Out-of-range or no-op returns unchanged list safely
        assertEquals(base, moveItemInOrderedList(base, 1, 1))
        assertEquals(base, moveItemInOrderedList(base, -1, 2))
    }

    @Test
    fun alphabetOverscrollAdvancesToNextAndPreviousLetterSmoothly() {
        // Bucket O is index 14, P is index 15 out of 26 buckets
        // 1. Swiping UP past bottom (negative overscroll <= -56f) switches O -> P
        assertEquals(
            15,
            resolveAdjacentLetterFromOverscroll(
                currentIndex = 14,
                bucketCount = 26,
                overscrollPx = -62f,
                velocityYPx = -120f,
                commitDistancePx = 56f,
                flickVelocityPx = 650f,
                minFlickPullPx = 22f,
            ),
        )
        // 2. Quick flick UP past bottom with short pull (-28f & velocity -820f) also switches O -> P
        assertEquals(
            15,
            resolveAdjacentLetterFromOverscroll(
                currentIndex = 14,
                bucketCount = 26,
                overscrollPx = -28f,
                velocityYPx = -820f,
                commitDistancePx = 56f,
                flickVelocityPx = 650f,
                minFlickPullPx = 22f,
            ),
        )
        // 3. Swiping DOWN past top (positive overscroll >= +56f) switches P -> O
        assertEquals(
            14,
            resolveAdjacentLetterFromOverscroll(
                currentIndex = 15,
                bucketCount = 26,
                overscrollPx = 64f,
                velocityYPx = 150f,
                commitDistancePx = 56f,
                flickVelocityPx = 650f,
                minFlickPullPx = 22f,
            ),
        )
        // 4. Boundary clamp at A (0) and Z (25)
        assertEquals(
            0,
            resolveAdjacentLetterFromOverscroll(0, 26, 90f, 900f, 56f, 650f, 22f),
        )
        assertEquals(
            25,
            resolveAdjacentLetterFromOverscroll(25, 26, -90f, -900f, 56f, 650f, 22f),
        )
    }

    @Test
    fun recognizesLiveYandexGoTaxiAndCourierDeliveriesWhileRejectingPromoSpam() {
        // 1. Live Yandex Go Taxi ride with car make, RU license plate & ETA
        assertTrue(
            LiveNotificationTelemetry.isRideOrDeliveryNotification(
                packageName = "ru.yandex.taxi",
                category = Notification.CATEGORY_TRANSPORT,
                isOngoing = true,
                title = "Водитель приедет через 4 мин",
                text = "Белый Geely Coolray · А 458 МТ 799",
                subText = "Эконом",
            ),
        )
        val parsedTaxi = LiveNotificationTelemetry.parseRideOrDeliveryFields(
            packageName = "ru.yandex.taxi",
            fallbackAppName = "",
            title = "Водитель приедет через 4 мин",
            text = "Белый Geely Coolray · А 458 МТ 799",
            subText = "Эконом",
        )
        assertEquals("Яндекс Go", parsedTaxi.defaultAppName)
        assertEquals(RideDeliveryKind.RIDE, parsedTaxi.kind)
        assertNotNull(parsedTaxi.vehicleOrPlateBadge)
        assertTrue(parsedTaxi.vehicleOrPlateBadge!!.contains("Geely Coolray"))
        assertTrue(parsedTaxi.vehicleOrPlateBadge!!.contains("А 458 МТ 799"))
        assertNotNull(parsedTaxi.etaBadge)
        assertTrue(parsedTaxi.etaBadge!!.contains("4 мин"))

        // 2. Live Samokat / Cooper express grocery delivery with courier status & pickup PIN code
        assertTrue(
            LiveNotificationTelemetry.isRideOrDeliveryNotification(
                packageName = "ru.samokat.main",
                category = Notification.CATEGORY_STATUS,
                isOngoing = true,
                title = "Курьер в пути — доставим через 9 мин",
                text = "Заказ собран. Код получения: 4821",
                subText = "",
            ),
        )
        val parsedDelivery = LiveNotificationTelemetry.parseRideOrDeliveryFields(
            packageName = "ru.samokat.main",
            fallbackAppName = "Самокат",
            title = "Курьер в пути — доставим через 9 мин",
            text = "Заказ собран. Код получения: 4821",
            subText = "",
        )
        assertEquals(RideDeliveryKind.DELIVERY, parsedDelivery.kind)
        assertEquals("4821", parsedDelivery.pickupCodeBadge)
        assertNotNull(parsedDelivery.progressFraction)
        assertEquals(0.72f, parsedDelivery.progressFraction!!, 0.01f)

        // 3. Marketing / discount push from Yandex Eda or Ozon MUST be rejected!
        assertFalse(
            LiveNotificationTelemetry.isRideOrDeliveryNotification(
                packageName = "ru.foodfox.client",
                category = Notification.CATEGORY_PROMO,
                channelName = "Акции и скидки",
                isOngoing = false,
                title = "Скидка 25% на любимые рестораны!",
                text = "Используйте промокод ВКУСНО сегодня до полуночи",
                subText = "",
            ),
        )
        assertFalse(
            LiveNotificationTelemetry.isRideOrDeliveryNotification(
                packageName = "ru.ozon.app.android",
                category = null,
                channelName = "Рекомендации",
                isOngoing = false,
                title = "Распродажа электроники до -50%",
                text = "Успейте купить со скидкой",
                subText = "",
            ),
        )
    }

    @Test
    fun glassHorizontalFolderSwipeSwitchesLettersAndDesktopFoldersSmoothly() {
        // LTR: Swiping LEFT (negative dragXPx <= -50f) advances O (14) -> P (15)
        assertEquals(
            15,
            resolveAdjacentHorizontalBucket(
                currentIndex = 14,
                bucketCount = 26,
                dragXPx = -56f,
                velocityXPx = -140f,
                commitDistancePx = 50f,
                flickVelocityPx = 580f,
                minFlickPullPx = 20f,
                isRtl = false,
            ),
        )
        // LTR: Fast flick LEFT (-24f + velocity -720f) also advances O (14) -> P (15)
        assertEquals(
            15,
            resolveAdjacentHorizontalBucket(
                currentIndex = 14,
                bucketCount = 26,
                dragXPx = -24f,
                velocityXPx = -720f,
                commitDistancePx = 50f,
                flickVelocityPx = 580f,
                minFlickPullPx = 20f,
                isRtl = false,
            ),
        )
        // LTR: Swiping RIGHT (+56f) returns P (15) -> O (14)
        assertEquals(
            14,
            resolveAdjacentHorizontalBucket(
                currentIndex = 15,
                bucketCount = 26,
                dragXPx = 56f,
                velocityXPx = 120f,
                commitDistancePx = 50f,
                flickVelocityPx = 580f,
                minFlickPullPx = 20f,
                isRtl = false,
            ),
        )
        // RTL (Arabic): Swiping RIGHT (+56f) advances to next bucket (14 -> 15)
        assertEquals(
            15,
            resolveAdjacentHorizontalBucket(
                currentIndex = 14,
                bucketCount = 26,
                dragXPx = 56f,
                velocityXPx = 120f,
                commitDistancePx = 50f,
                flickVelocityPx = 580f,
                minFlickPullPx = 20f,
                isRtl = true,
            ),
        )
        // Boundary clamps at 0 and lastIndex
        assertEquals(0, resolveAdjacentHorizontalBucket(0, 5, 80f, 900f, 50f, 580f, 20f, isRtl = false))
        assertEquals(4, resolveAdjacentHorizontalBucket(4, 5, -80f, -900f, 50f, 580f, 20f, isRtl = false))
    }
}
