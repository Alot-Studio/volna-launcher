package studio.alot.volna.launcher

import android.app.Notification
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import studio.alot.volna.launcher.core.InlineNotificationAction
import studio.alot.volna.launcher.core.InlineNotificationItem
import studio.alot.volna.launcher.core.LiveNotificationTelemetry
import androidx.compose.ui.graphics.Color
import studio.alot.volna.launcher.core.NotificationOverloadAnalyzer
import studio.alot.volna.launcher.core.ManeuverDirection
import studio.alot.volna.launcher.theme.NavigatorBitmapContrastNormalizer
import studio.alot.volna.launcher.theme.wcagContrastRatio

class LiveNotificationTelemetryTest {

    @Test
    fun recognizesYandexGoogleAnd2GisNavigationWithRichRemoteViewsMetricsAndAlerts() {
        // 1. Yandex Navigator active route with RemoteViews camera warning, chained next maneuver & 3 trip metrics!
        assertTrue(
            LiveNotificationTelemetry.isNavigationNotification(
                packageName = "ru.yandex.yandexnavi",
                category = Notification.CATEGORY_NAVIGATION,
                isOngoing = true,
                title = "350 м · Поверните направо",
                text = "Садовое кольцо",
                subText = "14 мин · 6,2 км · Прибытие 19:25",
            ),
        )
        val parsedYandex = LiveNotificationTelemetry.parseNavigationFields(
            packageName = "ru.yandex.yandexnavi",
            fallbackAppName = "",
            title = "350 м · Поверните направо",
            text = "Садовое кольцо",
            subText = "14 мин · 6,2 км · Прибытие 19:25",
            progress = 42,
            progressMax = 100,
            progressIndeterminate = false,
            extraTexts = listOf("Камера 60", "затем налево через 120 м"),
        )
        assertEquals("Яндекс Навигатор", parsedYandex.defaultAppName)
        assertEquals("350 м", parsedYandex.distanceStep)
        assertEquals("Поверните направо", parsedYandex.primaryInstruction)
        assertEquals("Садовое кольцо", parsedYandex.secondaryDetail)
        assertEquals("Камера 60", parsedYandex.roadAlertBadge)
        assertEquals("затем налево через 120 м", parsedYandex.nextTurnOrLaneHint)
        assertEquals("14 мин", parsedYandex.remainingDuration)
        assertEquals("6,2 км", parsedYandex.remainingDistance)
        assertEquals("19:25", parsedYandex.arrivalTime)
        assertEquals(ManeuverDirection.RIGHT, parsedYandex.maneuver)
        assertNotNull(parsedYandex.routeProgress)
        assertEquals(0.42f, parsedYandex.routeProgress!!, 0.001f)

        // 2. Yandex Maps Public Transit route (bus + stops + arrival clock via RemoteViews!)
        assertTrue(
            LiveNotificationTelemetry.isNavigationNotification(
                packageName = "ru.yandex.yandexmaps",
                category = null,
                isOngoing = true,
                title = "",
                text = "",
                subText = "",
                extraTexts = listOf("Автобус 904 · 4 остановки", "До ост. Белорусский вокзал", "18 мин · ~19:40"),
            ),
        )
        val parsedTransit = LiveNotificationTelemetry.parseNavigationFields(
            packageName = "ru.yandex.yandexmaps",
            fallbackAppName = "Яндекс Карты",
            title = "",
            text = "",
            subText = "",
            progress = 0,
            progressMax = 0,
            progressIndeterminate = false,
            extraTexts = listOf("Автобус 904 · 4 остановки", "До ост. Белорусский вокзал", "18 мин · ~19:40"),
        )
        assertNotNull(parsedTransit.transitBadge)
        assertTrue(parsedTransit.transitBadge!!.contains("904"))
        assertEquals("18 мин", parsedTransit.remainingDuration)
        assertEquals("19:40", parsedTransit.arrivalTime)

        // 3. 2GIS active route with lane hint
        val parsed2Gis = LiveNotificationTelemetry.parseNavigationFields(
            packageName = "ru.dublgis.dgismobile",
            fallbackAppName = "2ГИС",
            title = "Через 200 м держитесь левее",
            text = "Осталось 11 мин (4,3 км)",
            subText = "",
            progress = 0,
            progressMax = 0,
            progressIndeterminate = false,
            extraTexts = listOf("держитесь 2 левых полос"),
        )
        assertEquals("200 м", parsed2Gis.distanceStep)
        assertEquals(ManeuverDirection.SLIGHT_LEFT, parsed2Gis.maneuver)
        assertEquals("11 мин", parsed2Gis.remainingDuration)
        assertEquals("4,3 км", parsed2Gis.remainingDistance)

        // 4. Yandex Maps downloading an offline city map -> classified as Download, NOT Navigation!
        assertTrue(
            LiveNotificationTelemetry.isDownloadNotification(
                packageName = "ru.yandex.yandexmaps",
                category = Notification.CATEGORY_PROGRESS,
                isOngoing = true,
                title = "Загрузка карты: Москва и область",
                text = "142 МБ из 310 МБ",
                subText = "",
                progress = 142,
                progressMax = 310,
                progressIndeterminate = false,
            ),
        )
        assertFalse(
            LiveNotificationTelemetry.isNavigationNotification(
                packageName = "ru.yandex.yandexmaps",
                category = Notification.CATEGORY_PROGRESS,
                isOngoing = true,
                title = "Загрузка карты: Москва и область",
                text = "142 МБ из 310 МБ",
                subText = "",
                progress = 142,
                progressMax = 310,
                progressIndeterminate = false,
            ),
        )
    }

    @Test
    fun extractsChromeRuStoreAndTelegramDownloadsWhileRejectingStepCounters() {
        assertTrue(
            LiveNotificationTelemetry.isDownloadNotification(
                packageName = "com.android.chrome",
                category = Notification.CATEGORY_PROGRESS,
                isOngoing = true,
                title = "volna-plugin-spec.pdf",
                text = "",
                subText = "64%",
                progress = 64,
                progressMax = 100,
                progressIndeterminate = false,
            ),
        )
        val chromeDl = LiveNotificationTelemetry.parseDownloadFields(
            fallbackAppName = "Chrome",
            title = "volna-plugin-spec.pdf",
            text = "12,8 МБ / 20,0 МБ · осталось 4 сек",
            subText = "64%",
            progress = 64,
            progressMax = 100,
            progressIndeterminate = false,
        )
        assertEquals("volna-plugin-spec.pdf", chromeDl.title)
        assertEquals(64, chromeDl.progressPercent)
        assertFalse(chromeDl.isIndeterminate)

        assertFalse(
            LiveNotificationTelemetry.isDownloadNotification(
                packageName = "com.health.pedometer",
                category = Notification.CATEGORY_PROGRESS,
                isOngoing = true,
                title = "6 420 из 10 000 шагов",
                text = "240 ккал",
                subText = "",
                progress = 6420,
                progressMax = 10000,
                progressIndeterminate = false,
            ),
        )
    }

    @Test
    fun kdeConnectConnectedDeviceBridgeExtractsPcNameAndActionsAndRejectsDisconnected() {
        val connectedRu = LiveNotificationTelemetry.parseConnectedDeviceBridge(
            packageName = "org.kde.kdeconnect_tp",
            title = "Подключено к ArchStudio",
            text = "Устройство готово",
            actionTitles = listOf("Отправить файлы", "Отправить буфер обмена"),
        )
        assertNotNull(connectedRu)
        assertEquals("ArchStudio", connectedRu!!.deviceName)
        assertEquals(0, connectedRu.sendFilesActionIndex)
        assertEquals(1, connectedRu.sendClipboardActionIndex)

        val connectedEn = LiveNotificationTelemetry.parseConnectedDeviceBridge(
            packageName = "org.kde.kdeconnect_tp",
            title = "MacBook Pro",
            text = "Connected",
            actionTitles = listOf("Send clipboard", "Send files"),
        )
        assertNotNull(connectedEn)
        assertEquals("MacBook Pro", connectedEn!!.deviceName)
        assertEquals(0, connectedEn.sendClipboardActionIndex)
        assertEquals(1, connectedEn.sendFilesActionIndex)

        val disconnected = LiveNotificationTelemetry.parseConnectedDeviceBridge(
            packageName = "org.kde.kdeconnect_tp",
            title = "KDE Connect",
            text = "Нет подключённых устройств",
            actionTitles = emptyList(),
        )
        assertNull(disconnected)
    }

    @Test
    fun notificationOverloadAnalyzerSeparatesPersonalChatsFromPromoSpamAndRanksChannels() {
        val personalDm = InlineNotificationItem(
            key = "tg_dm_1",
            packageName = "org.telegram.messenger",
            title = "Алексей",
            text = "Созвон через 10 минут?",
            postTimeMs = 9_000L,
            contentIntent = null,
            channelId = "private_chats",
            channelName = "Личные чаты",
            category = Notification.CATEGORY_MESSAGE,
            isConversation = true,
            actions = listOf(InlineNotificationAction("Ответить", null)),
        )
        val promoFlood = (1..5).map { idx ->
            InlineNotificationItem(
                key = "shop_promo_$idx",
                packageName = "ru.ozon.app.android",
                title = "Горячая распродажа -$idx" + "0%",
                text = "Персональные скидки и промокод",
                postTimeMs = 1_000L + idx,
                contentIntent = null,
                channelId = "marketing_promos",
                channelName = "Акции и скидки",
                category = Notification.CATEGORY_PROMO,
            )
        }
        val digestBulk = (1..3).map { idx ->
            InlineNotificationItem(
                key = "video_rec_$idx",
                packageName = "com.google.android.youtube",
                title = "Рекомендации для вас #$idx",
                text = "Новое видео на канале",
                postTimeMs = 2_000L + idx,
                contentIntent = null,
                channelId = "recommendations",
                channelName = "Рекомендации",
                category = Notification.CATEGORY_RECOMMENDATION,
            )
        }

        val report = NotificationOverloadAnalyzer.analyze(
            activeByPkg = mapOf(
                "org.telegram.messenger" to listOf(personalDm),
                "ru.ozon.app.android" to promoFlood,
                "com.google.android.youtube" to digestBulk,
            ),
            calmDigestEnabled = true,
        )

        assertTrue(report.isOverloaded)
        assertEquals(9, report.totalCount)
        assertEquals("tg_dm_1", report.latestPriorityItem?.key)
        assertEquals(listOf("org.telegram.messenger"), report.priorityConversationPackages)
        assertEquals("ru.ozon.app.android", report.offenders.first().packageName)
        assertEquals("marketing_promos", report.offenders.first().channelId)
        assertTrue(report.offenders.first().isLikelyPromoOrBulk)
        // Personal DM must NEVER be swept in background noise cleanup!
        assertFalse("tg_dm_1" in report.dismissableNoiseKeys)
        assertEquals(8, report.dismissableNoiseKeys.size)

        // Work/task app with 5 notifications and non-marketing text must NEVER be mislabeled as promo/spam!
        val workTasks = (1..5).map { idx ->
            InlineNotificationItem(
                key = "alot_task_$idx",
                packageName = "pro.alot.app",
                title = "Задача #$idx обновлена",
                text = "Комментарий в рабочем проекте",
                postTimeMs = 5_000L + idx,
                contentIntent = null,
                channelId = "project_updates",
                channelName = "Обновления проектов",
            )
        }
        val workReport = NotificationOverloadAnalyzer.analyze(
            activeByPkg = mapOf("pro.alot.app" to workTasks),
            calmDigestEnabled = true,
        )
        assertFalse(workReport.offenders.single().isLikelyPromoOrBulk)
    }

    @Test
    fun yandexMapsStraightStretchDeduplicatesStepDistanceAndPromotesTotalRemainingDistance() {
        // Exact real-world Yandex Maps RemoteViews layout: title="4 км", separate TextViews for "4,9 км", "17 мин", "15:22"
        val parsed = LiveNotificationTelemetry.parseNavigationFields(
            packageName = "ru.yandex.yandexmaps",
            fallbackAppName = "Яндекс Карты",
            title = "4 км",
            text = "",
            subText = "",
            progress = 0,
            progressMax = 0,
            progressIndeterminate = false,
            extraTexts = listOf("4 км", "4,9 км", "В пути 17 мин", "Прибытие 15:22"),
        )
        assertEquals("4 км", parsed.distanceStep)
        assertEquals("4,9 км", parsed.remainingDistance)
        assertEquals("17 мин", parsed.remainingDuration)
        assertEquals("15:22", parsed.arrivalTime)
        assertFalse("primaryInstruction must not duplicate '4 км'", parsed.primaryInstruction.equals("4 км", ignoreCase = true))
        assertNull("secondaryDetail must not dump raw '4,9 км'", parsed.secondaryDetail)
    }

    @Test
    fun navigatorBitmapNormalizerEnforcesUniversalContrastWhilePreservingForksAndTrafficBars() {
        val w = 24
        val h = 24

        // 1. White maneuver arrow (#FFFFFF) on Light coral-tinted pedestal (#FCE8E6) -> normalized to WCAG >= 6.8:1!
        val lightPedestal = Color(0xFFFCE8E6)
        val yandexRed = Color(0xFFFF4433)
        val lightInk = NavigatorBitmapContrastNormalizer.computeHighContrastPedestalInk(
            brandColor = yandexRed,
            pedestalBg = lightPedestal,
            isDark = false,
        )
        assertTrue(
            "Expected AAA-grade ink contrast >= 6.8 on Light pedestal, got ${wcagContrastRatio(lightInk, lightPedestal)}",
            wcagContrastRatio(lightInk, lightPedestal) >= 6.8f,
        )

        val whiteArrow = IntArray(w * h) { idx ->
            val x = idx % w
            val y = idx / w
            if (x in 10..13 && y in 5..19) 0xFFFFFFFF.toInt() else 0x00000000
        }
        val normLight = NavigatorBitmapContrastNormalizer.normalizeNavigatorGraphicPixels(
            pixels = whiteArrow,
            width = w,
            height = h,
            pedestalBg = lightPedestal,
            targetInk = lightInk,
        )
        assertNotNull(normLight)
        val centerLightCol = Color(normLight!![12 * w + 11])
        assertTrue(wcagContrastRatio(centerLightCol, lightPedestal) >= 6.8f)

        // 2. Dark/black maneuver arrow (#111827) on Dark obsidian pedestal (#121620) -> normalized to crisp White!
        val darkPedestal = Color(0xFF121620)
        val darkInk = NavigatorBitmapContrastNormalizer.computeHighContrastPedestalInk(
            brandColor = yandexRed,
            pedestalBg = darkPedestal,
            isDark = true,
        )
        val darkArrow = IntArray(w * h) { idx ->
            val x = idx % w
            val y = idx / w
            if (x in 10..13 && y in 5..19) 0xFF111827.toInt() else 0x00000000
        }
        val normDark = NavigatorBitmapContrastNormalizer.normalizeNavigatorGraphicPixels(
            pixels = darkArrow,
            width = w,
            height = h,
            pedestalBg = darkPedestal,
            targetInk = darkInk,
        )
        assertNotNull(normDark)
        assertTrue(wcagContrastRatio(Color(normDark!![12 * w + 11]), darkPedestal) >= 10.0f)

        // 3. Two-tone highway fork (opaque white #FFFFFF active turn + opaque grey #787878 inactive branch)
        // preserves distinct alpha hierarchy (~255 vs ~92)!
        val forkPixels = IntArray(w * h) { idx ->
            val x = idx % w
            val y = idx / w
            when {
                x in 7..10 && y in 6..18 -> 0xFFFFFFFF.toInt() // active left fork
                x in 13..16 && y in 6..18 -> 0xFF787878.toInt() // inactive right fork
                else -> 0x00000000
            }
        }
        val normFork = NavigatorBitmapContrastNormalizer.normalizeNavigatorGraphicPixels(
            pixels = forkPixels,
            width = w,
            height = h,
            pedestalBg = lightPedestal,
            targetInk = lightInk,
        )
        assertNotNull(normFork)
        val activeAlpha = (normFork!![10 * w + 8] ushr 24) and 0xFF
        val inactiveAlpha = (normFork[10 * w + 14] ushr 24) and 0xFF
        assertEquals(255, activeAlpha)
        assertTrue("Inactive fork branch must remain distinctly muted (got $inactiveAlpha)", inactiveAlpha in 80..120)

        // 4. Multicolor Yandex route traffic progress bar (grey track + yellow cursor + dark outline + green traffic)
        // MUST return null so native traffic colors stay untouched!
        val trafficStrip = IntArray(w * h) { idx ->
            val x = idx % w
            val y = idx / w
            if (y !in 10..13) {
                0x00000000
            } else {
                when {
                    x in 3..11 -> 0xFFCBD5E1.toInt() // driven grey
                    x == 12 -> 0xFF111827.toInt() // dark cursor outline
                    x in 13..14 -> 0xFFFACC15.toInt() // yellow cursor
                    x in 15..20 -> 0xFF22C55E.toInt() // green traffic ahead
                    else -> 0x00000000
                }
            }
        }
        val normTraffic = NavigatorBitmapContrastNormalizer.normalizeNavigatorGraphicPixels(
            pixels = trafficStrip,
            width = w,
            height = h,
            pedestalBg = Color(0xFFE5E9F2),
            targetInk = Color(0xFF0F172A),
        )
        assertNull("Colorful traffic bar must be preserved untouched", normTraffic)
    }
}
