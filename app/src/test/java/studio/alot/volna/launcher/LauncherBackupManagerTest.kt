package studio.alot.volna.launcher

import studio.alot.volna.launcher.core.BluetoothDeviceMusicBinding
import studio.alot.volna.launcher.core.BoundSecondaryAction
import studio.alot.volna.launcher.core.DeckWidgetSlot
import studio.alot.volna.launcher.core.ErgonomicsSettings
import studio.alot.volna.launcher.core.HapticIntensity
import studio.alot.volna.launcher.core.IconOverrideSpec
import studio.alot.volna.launcher.core.InlineFolderState
import studio.alot.volna.launcher.core.LauncherBackupManager
import studio.alot.volna.launcher.core.PopupWidgetBinding
import studio.alot.volna.launcher.core.StickyPinItem
import studio.alot.volna.launcher.core.WaveFocusProfile
import studio.alot.volna.launcher.core.WaveGestureSettings
import studio.alot.volna.launcher.core.WaveLauncherState
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class LauncherBackupManagerTest {

    @Test
    fun fullRoundTripPreservesEverySubsystemSetting() {
        val original = WaveLauncherState(
            favorites = listOf("org.telegram.messenger", "org.mozilla.firefox", "ru.oneme.app"),
            inlineFolders = listOf(
                InlineFolderState(
                    id = "folder_work",
                    name = "Работа",
                    apps = listOf("com.github.android", "com.deepseek.chat"),
                    secondaryAction = BoundSecondaryAction(
                        type = "private_tab",
                        label = "Приватная вкладка",
                        targetPackage = "org.mozilla.firefox",
                    ),
                ),
            ),
            profiles = listOf(
                WaveFocusProfile(id = "all", name = "Все"),
                WaveFocusProfile(
                    id = "work",
                    name = "Работа",
                    favoritesOverride = listOf("com.github.android"),
                    mindfulPackages = listOf("com.google.android.youtube"),
                    from = "09:00",
                    to = "18:00",
                    days = listOf("weekdays"),
                ),
            ),
            selectedProfileMode = "auto",
            bluetoothMusicEnabled = true,
            defaultBluetoothMusicPackage = "ru.yandex.music",
            bluetoothMusicBindings = mapOf(
                "bt:sony_wh1000xm5" to BluetoothDeviceMusicBinding(
                    deviceKey = "bt:sony_wh1000xm5",
                    deviceName = "WH-1000XM5",
                    musicPackage = "ru.yandex.music",
                    pinTopPlayer = true,
                    updatedAtMs = 1765000010000L,
                ),
            ),
            stickyPins = listOf(
                StickyPinItem(id = "pin_1", text = "купить фильтр", createdAtMs = 1765000000000L),
                StickyPinItem(id = "pin_2", text = "код домофона 4812#", createdAtMs = 1765000005000L),
            ),
            mindfulApps = setOf("com.google.android.youtube"),
            secondaryActions = mapOf(
                "org.telegram.messenger" to BoundSecondaryAction(
                    type = "shortcut",
                    label = "Избранное",
                    targetPackage = "org.telegram.messenger",
                    shortcutId = "saved_messages",
                ),
            ),
            popupWidgets = mapOf(
                "org.mozilla.firefox" to PopupWidgetBinding(
                    slotId = "popup_org.mozilla.firefox",
                    heightDp = 210,
                    providerHint = "org.mozilla.firefox/.SearchWidget",
                ),
            ),
            topWidgetDeck = listOf(
                DeckWidgetSlot(slotId = "deck_0", heightDp = 148, providerHint = "com.android.deskclock"),
                DeckWidgetSlot(slotId = "deck_1", heightDp = 180, providerHint = ""),
            ),
            widgetDeckLayout = "pager",
            widgetDeckCollapsed = false,
            customNames = mapOf("org.mozilla.firefox" to "Лиса", "ru.oneme.app" to "МАКС"),
            hiddenApps = setOf("com.android.calculator2"),
            iconPackPackage = "com.whicons.iconpack",
            perAppIconOverrides = mapOf(
                "org.telegram.messenger" to IconOverrideSpec("com.whicons.iconpack", "telegram_alt"),
            ),
            recentApps = listOf("com.deepseek.chat", "com.google.android.apps.bard"),
            ergonomics = ErgonomicsSettings(
                topOffsetDp = 52,
                rowDensity = 0.95f,
                rightEdgeInsetDp = 10,
                leftHanded = false,
                nightChargingDimmer = true,
                hapticIntensity = HapticIntensity.STRONG,
            ),
            gestures = WaveGestureSettings(
                swipeDown = "notifications",
                swipeUp = "search",
                doubleTap = "lock",
            ),
        )

        val phoneSettings = buildJsonObject {
            put("theme.accent", buildJsonObject { put("value", JsonPrimitive("#82B1FF")); put("base", JsonPrimitive("#FFFFFF")) })
        }

        val json = LauncherBackupManager.encodePayload(
            waveState = original,
            phoneSettings = phoneSettings,
            pickedProfile = "Work",
            glassLayout = mapOf("dock" to "org.telegram.messenger|org.mozilla.firefox"),
        )

        val decoded = LauncherBackupManager.decodePayload(json).getOrThrow()
        assertEquals(original, decoded.waveState)
        assertEquals(phoneSettings, decoded.phoneSettings)
        assertEquals("Work", decoded.pickedProfile)
        assertEquals("org.telegram.messenger|org.mozilla.firefox", decoded.glassLayout["dock"])

        // Verify automatic focus profile resolution on weekday 11:00
        val activeWeekday = decoded.waveState.resolveActiveProfile(LocalDateTime.parse("2026-12-14T11:00"))
        assertEquals("work", activeWeekday?.id)
    }

    @Test
    fun rejectsMalformedOrWrongFormatBackupsGracefully() {
        assertTrue(LauncherBackupManager.decodePayload("not json").isFailure)
        assertTrue(LauncherBackupManager.decodePayload("""{"format":"wrong","version":2}""").isFailure)
        // Legacy v1 backups remain backward-compatible
        val legacyV1 = """{"format":"ai-launcher-backup","version":1,"profile":"Evening"}"""
        val parsedLegacy = LauncherBackupManager.decodePayload(legacyV1).getOrThrow()
        assertEquals("Evening", parsedLegacy.pickedProfile)
    }
}
