package studio.alot.volna.launcher.core

import android.content.ComponentName
import android.content.Context
import android.content.BroadcastReceiver
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import android.content.pm.ApplicationInfo
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import studio.alot.volna.launcher.R
import java.util.Locale

@Immutable
data class AudioReflexState(
    val deviceLabel: String,
    val connectedAtMs: Long,
    val expiresAtMs: Long,
)

@Immutable
data class ConnectedBluetoothAudioDevice(
    val deviceKey: String,
    val deviceName: String,
    val audioType: Int,
    val connectedAtMs: Long,
)

/**
 * Hardware Headset / Bluetooth Audio Reflex & Persistent Bluetooth Music Deck Coordinator
 * (`AudioManager.getDevices` + `AudioManager.registerAudioDeviceCallback`).
 *
 * Requires **zero Bluetooth permissions** (`permissions.allow` stays untouched)!
 * - Tracks live connected Bluetooth audio sinks (`TYPE_BLUETOOTH_A2DP`, `TYPE_BLE_HEADSET`,
 *   `TYPE_BLE_SPEAKER`, `TYPE_BLE_BROADCAST`, `TYPE_BLUETOOTH_SCO`) with human-readable
 *   product names (`AirPods Pro`, `Sony WH-1000XM5`, `JBL Flip 6`, `Xiaomi Buds`, car audio).
 * - Preserves 15-second transient reflex pill for wired 3.5mm / USB-C headphones.
 */

/**
 * Process-wide live state bridge for connected Bluetooth audio devices & battery telemetry
 * (consumed by both Home Bluetooth Music Deck and BatteryWidget with zero extra permissions).
 */
object BluetoothAudioStateBridge {
    private val _connectedDevice = MutableStateFlow<ConnectedBluetoothAudioDevice?>(null)
    val connectedDevice: StateFlow<ConnectedBluetoothAudioDevice?> = _connectedDevice

    private val _broadcastBatteryPercent = MutableStateFlow<Int?>(null)
    private val _notificationBatteryHint = MutableStateFlow<String?>(null)

    private val _batteryDisplay = MutableStateFlow<String?>(null)
    val batteryDisplay: StateFlow<String?> = _batteryDisplay

    private fun recomputeDisplay() {
        if (_connectedDevice.value == null) {
            _batteryDisplay.value = null
            return
        }
        val hint = _notificationBatteryHint.value?.takeIf { it.isNotBlank() }
        val pct = _broadcastBatteryPercent.value?.takeIf { it in 0..100 }
        _batteryDisplay.value = when {
            pct != null -> "$pct%"
            hint != null -> hint
            else -> null
        }
    }

    internal fun updateDevice(device: ConnectedBluetoothAudioDevice?) {
        val prevKey = _connectedDevice.value?.deviceKey
        _connectedDevice.value = device
        if (device == null || (prevKey != null && prevKey != device.deviceKey)) {
            _broadcastBatteryPercent.value = null
        }
        recomputeDisplay()
    }

    internal fun updateBroadcastBattery(levelPercent: Int?) {
        _broadcastBatteryPercent.value = levelPercent?.takeIf { it in 0..100 }
        recomputeDisplay()
    }

    internal fun updateNotificationBatteryHint(hint: String?) {
        _notificationBatteryHint.value = hint?.trim()?.takeIf { it.isNotEmpty() }
        recomputeDisplay()
    }
}

class AudioReflexController {
    private var btBatteryReceiver: BroadcastReceiver? = null
    private val _activeReflex = MutableStateFlow<AudioReflexState?>(null)
    val activeReflex: StateFlow<AudioReflexState?> = _activeReflex

    private val _connectedBluetoothDevice = MutableStateFlow<ConnectedBluetoothAudioDevice?>(null)
    val connectedBluetoothDevice: StateFlow<ConnectedBluetoothAudioDevice?> = _connectedBluetoothDevice

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var autoHideJob: Job? = null
    private var audioManager: AudioManager? = null
    private var appContext: Context? = null
    private var initialEnumerationSkipped = false
    private var callback: AudioDeviceCallback? = null

    fun register(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        val am = ctx.getSystemService(AudioManager::class.java) ?: return
        audioManager = am

        // Passive receiver for Bluetooth HFP/GATT battery broadcasts when delivered by the OS (zero permissions)
        if (btBatteryReceiver == null) {
            val rcv = object : BroadcastReceiver() {
                override fun onReceive(c: Context, intent: Intent) {
                    val lvl = intent.getIntExtra("android.bluetooth.device.extra.BATTERY_LEVEL", -1)
                    if (lvl in 0..100) {
                        BluetoothAudioStateBridge.updateBroadcastBattery(lvl)
                    } else if (lvl == -1 && intent.action == "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED") {
                        BluetoothAudioStateBridge.updateBroadcastBattery(null)
                    }
                }
            }
            val filter = IntentFilter("android.bluetooth.device.action.BATTERY_LEVEL_CHANGED")
            runCatching {
                ContextCompat.registerReceiver(ctx, rcv, filter, ContextCompat.RECEIVER_EXPORTED)
                btBatteryReceiver = rcv
            }
        }
        // Immediately sync any already-attached Bluetooth headphones/speakers!
        refreshConnectedDevices()

        if (callback != null) return
        initialEnumerationSkipped = false
        val cb = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
                refreshConnectedDevices()
                if (!initialEnumerationSkipped) {
                    initialEnumerationSkipped = true
                    return
                }
                // Only show the old 15s wired reflex pill for wired/USB headphones;
                // Bluetooth devices get the dedicated persistent Top Bluetooth Music Widget!
                val wiredSink = addedDevices.firstOrNull { it.isSink && isWiredHeadsetType(it.type) } ?: return
                val productName = cleanProductName(ctx, wiredSink)
                val now = System.currentTimeMillis()
                _activeReflex.value = AudioReflexState(
                    deviceLabel = productName,
                    connectedAtMs = now,
                    expiresAtMs = now + REFLEX_DURATION_MS,
                )
                autoHideJob?.cancel()
                autoHideJob = scope.launch {
                    delay(REFLEX_DURATION_MS)
                    _activeReflex.value = null
                }
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
                refreshConnectedDevices()
                if (removedDevices.any { isWiredHeadsetType(it.type) }) {
                    dismiss()
                }
            }
        }
        callback = cb
        am.registerAudioDeviceCallback(cb, Handler(Looper.getMainLooper()))
    }

    fun refreshConnectedDevices() {
        val am = audioManager ?: return
        val ctx = appContext
        val outputs = runCatching { am.getDevices(AudioManager.GET_DEVICES_OUTPUTS) }.getOrNull().orEmpty()
        val btSinks = outputs.filter { it.isSink && isBluetoothAudioType(it.type) }
        // Prefer stereo A2DP / BLE Audio sinks over SCO call channel when both report simultaneously
        val bestBt = btSinks.minByOrNull { sinkPriority(it.type) }
        if (bestBt == null) {
            _connectedBluetoothDevice.value = null
            BluetoothAudioStateBridge.updateDevice(null)
            return
        }
        val cleanName = cleanProductName(ctx, bestBt)
        val key = buildStableBluetoothKey(bestBt, cleanName)
        val prev = _connectedBluetoothDevice.value
        if (prev != null && prev.deviceKey == key && prev.deviceName == cleanName) {
            return
        }
        val updatedDev = ConnectedBluetoothAudioDevice(
            deviceKey = key,
            deviceName = cleanName,
            audioType = bestBt.type,
            connectedAtMs = prev?.takeIf { it.deviceKey == key }?.connectedAtMs ?: System.currentTimeMillis(),
        )
        _connectedBluetoothDevice.value = updatedDev
        BluetoothAudioStateBridge.updateDevice(updatedDev)
    }

    fun unregister() {
        btBatteryReceiver?.let { rcv ->
            runCatching { appContext?.unregisterReceiver(rcv) }
        }
        btBatteryReceiver = null
        callback?.let { cb ->
            runCatching { audioManager?.unregisterAudioDeviceCallback(cb) }
        }
        callback = null
        autoHideJob?.cancel()
    }

    fun dismiss() {
        autoHideJob?.cancel()
        _activeReflex.value = null
    }

    companion object {
        const val REFLEX_DURATION_MS = 15_000L

        /** Priority-ordered catalog of popular Russian & Global Music, Streaming, Radio & Audio apps. */
        private val KNOWN_MUSIC_PACKAGES = listOf(
            "ru.yandex.music",
            "com.uma.musicvk",
            "com.zvooq.openplay",
            "ru.mts.music.android",
            "com.spotify.music",
            "com.spotify.lite",
            "com.google.android.apps.youtube.music",
            "app.revanced.android.apps.youtube.music",
            "com.apple.android.music",
            "com.soundcloud.android",
            "deezer.android.app",
            "com.aspiro.tidal",
            "com.qobuz.music",
            "com.maxmpz.audioplayer",
            "com.aimp.player",
            "in.krosbits.musicolet",
            "com.piyush.music",
            "code.name.monkey.retromusic",
            "org.akanework.gramophone",
            "org.oxycblt.auxio",
            "it.fast4x.rimusic",
            "vfsfitvnm.vimusic",
            "com.zionhuang.music",
            "com.maxrave.simpmusic",
            "com.foobar2000.foobar2000",
            "com.neutroncode.mp",
            "com.extreamsd.usbaudioplayerpro",
            "com.hiby.music",
            "com.kodarkooperativet.blackplayerex",
            "com.rhmsoft.pulsar",
            "io.stellio.music",
            "com.teammt.gmanrainy.jetaudio",
            "com.miui.player",
            "com.sec.android.app.music",
            "ru.yandex.books",
            "com.bookmate",
            "ru.litres.android.audio",
            "de.danoeh.antennapod",
            "au.com.shiftyjelly.pocketcasts",
            "fm.castbox.audiobook.radio.podcast",
            "com.maxxt.pcradio",
            "org.videolan.vlc",
            "com.vkontakte.android",
        )

        private val EXCLUDED_AUDIO_UTILITY_TOKENS = listOf(
            "recorder",
            "soundrecorder",
            "voicerecorder",
            "диктофон",
            "запись голоса",
            "ringtone",
            "рингтон",
            "equalizer",
            "эквалайзер",
            "shazam",
            "metronome",
            "tuner",
            "karaoke",
        )

        private val MUSIC_LABEL_OR_PKG_TOKENS = listOf(
            "music",
            "музык",
            "zvuk",
            "звук",
            "spotify",
            "deezer",
            "soundcloud",
            "tidal",
            "poweramp",
            "aimp",
            "musicolet",
            "player",
            "плеер",
            "podcast",
            "подкаст",
            "radio",
            "радио",
            "audiobook",
            "аудиокниг",
        )

        internal fun isBluetoothAudioType(type: Int): Boolean {
            if (type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO) {
                return true
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                (type == AudioDeviceInfo.TYPE_BLE_HEADSET || type == AudioDeviceInfo.TYPE_BLE_SPEAKER)
            ) {
                return true
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                type == AudioDeviceInfo.TYPE_BLE_BROADCAST
            ) {
                return true
            }
            return false
        }

        private fun sinkPriority(type: Int): Int = when {
            type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> 0
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && type == AudioDeviceInfo.TYPE_BLE_HEADSET -> 1
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && type == AudioDeviceInfo.TYPE_BLE_SPEAKER -> 2
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && type == AudioDeviceInfo.TYPE_BLE_BROADCAST -> 3
            type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> 4
            else -> 9
        }

        private fun isWiredHeadsetType(type: Int): Boolean =
            type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                type == AudioDeviceInfo.TYPE_USB_DEVICE

        private fun cleanProductName(context: Context?, sink: AudioDeviceInfo): String {
            val raw = sink.productName?.toString()?.trim().orEmpty()
            val phoneModel = Build.MODEL?.trim().orEmpty()
            val phoneDevice = Build.DEVICE?.trim().orEmpty()
            val isGenericPhoneName = raw.isEmpty() ||
                raw.equals(phoneModel, ignoreCase = true) ||
                raw.equals(phoneDevice, ignoreCase = true)
            if (!isGenericPhoneName) return raw
            return if (isWiredHeadsetType(sink.type)) {
                "Наушники"
            } else {
                context?.getString(R.string.bt_audio_default_device) ?: "Bluetooth-аудио"
            }
        }

        private fun buildStableBluetoothKey(sink: AudioDeviceInfo, cleanName: String): String {
            val addr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                runCatching { sink.address?.trim().orEmpty() }.getOrDefault("")
            } else {
                ""
            }
            return when {
                addr.isNotEmpty() && addr != "00:00:00:00:00:00" -> "bt_addr:${addr.uppercase(Locale.ROOT)}"
                cleanName.isNotBlank() -> "bt_name:${cleanName.lowercase(Locale.ROOT)}"
                else -> "bt_type:${sink.type}"
            }
        }

        /** Discovers all installed music, streaming, radio, audiobook, and local player apps on the device. */
        fun discoverInstalledMusicApps(apps: List<AppEntry>, recentPackages: List<String> = emptyList()): List<AppEntry> {
            val distinct = apps.distinctBy { it.packageName }
            val candidates = distinct.filter { app ->
                val pkgLow = app.packageName.lowercase(Locale.ROOT)
                val lblLow = app.label.lowercase(Locale.ROOT)
                if (pkgLow in KNOWN_MUSIC_PACKAGES) {
                    true
                } else if (EXCLUDED_AUDIO_UTILITY_TOKENS.any { pkgLow.contains(it) || lblLow.contains(it) }) {
                    false
                } else {
                    app.category == ApplicationInfo.CATEGORY_AUDIO ||
                        MUSIC_LABEL_OR_PKG_TOKENS.any { pkgLow.contains(it) || lblLow.contains(it) }
                }
            }
            return candidates.sortedWith(
                compareBy<AppEntry> { app ->
                    val knownIdx = KNOWN_MUSIC_PACKAGES.indexOf(app.packageName)
                    val recentIdx = recentPackages.indexOf(app.packageName)
                    when {
                        recentIdx in 0..9 && (knownIdx >= 0 || app.category == ApplicationInfo.CATEGORY_AUDIO) -> recentIdx
                        knownIdx >= 0 -> 10 + knownIdx
                        app.category == ApplicationInfo.CATEGORY_AUDIO -> 120
                        else -> 200
                    }
                }.thenBy { it.label.lowercase(Locale.ROOT) },
            )
        }

        /** Picks up to 3 top installed audio/music/podcast apps for wired headset reflex pill. */
        fun topInstalledAudioApps(apps: List<AppEntry>, recentPackages: List<String>): List<AppEntry> =
            discoverInstalledMusicApps(apps, recentPackages).take(3)

        /** Brand-signature accent color for popular music players. */
        fun brandTintForMusicPackage(packageName: String, fallback: Color): Color = when {
            packageName.startsWith("ru.yandex.music") -> Color(0xFFF59E0B)
            packageName == "com.uma.musicvk" || packageName == "com.vkontakte.android" -> Color(0xFF3B82F6)
            packageName == "com.zvooq.openplay" -> Color(0xFF8B5CF6)
            packageName.startsWith("ru.mts.music") -> Color(0xFFEF4444)
            packageName.startsWith("com.spotify") -> Color(0xFF10B981)
            packageName.contains("youtube.music") -> Color(0xFFF43F5E)
            packageName.startsWith("com.apple.android.music") -> Color(0xFFFB7185)
            packageName.startsWith("com.soundcloud") -> Color(0xFFF97316)
            packageName.startsWith("deezer") -> Color(0xFFA855F7)
            packageName.startsWith("com.maxmpz.audioplayer") -> Color(0xFF06B6D4)
            packageName.startsWith("com.aimp.player") -> Color(0xFFF59E0B)
            else -> fallback
        }

        /**
         * Smart Play / Pause for the Bluetooth-bound music app:
         * 1. If a live MediaSession exists for [app], toggles play/pause in-place without leaving Home!
         * 2. Otherwise wakes the app's MediaButtonReceiver (`KEYCODE_MEDIA_PLAY`) and launches [app] ready to play.
         */
        fun playOrLaunchMusicApp(context: Context, app: AppEntry) {
            if (LauncherNotificationHub.playOrToggleForPackage(app.packageName)) return
            val sentBroadcast = sendTargetedMediaKeyBroadcast(context, app.packageName, KeyEvent.KEYCODE_MEDIA_PLAY)
            openApp(context, app)
            if (!sentBroadcast) {
                CoroutineScope(Dispatchers.Main).launch {
                    delay(520L)
                    if (!LauncherNotificationHub.playOrToggleForPackage(app.packageName)) {
                        dispatchSystemMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY)
                    }
                }
            }
        }

        fun skipPreviousForApp(context: Context, packageName: String) {
            if (LauncherNotificationHub.skipToPreviousTrack()) return
            if (!sendTargetedMediaKeyBroadcast(context, packageName, KeyEvent.KEYCODE_MEDIA_PREVIOUS)) {
                dispatchSystemMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
            }
        }

        fun skipNextForApp(context: Context, packageName: String) {
            if (LauncherNotificationHub.skipToNextTrack()) return
            if (!sendTargetedMediaKeyBroadcast(context, packageName, KeyEvent.KEYCODE_MEDIA_NEXT)) {
                dispatchSystemMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT)
            }
        }

        private fun sendTargetedMediaKeyBroadcast(context: Context, packageName: String, keyCode: Int): Boolean {
            return runCatching {
                val pm = context.packageManager
                val probe = Intent(Intent.ACTION_MEDIA_BUTTON).setPackage(packageName)
                val receivers = pm.queryBroadcastReceivers(probe, 0)
                val target = receivers.firstOrNull()?.activityInfo ?: return false
                val component = ComponentName(target.packageName, target.name)
                val now = SystemClock.uptimeMillis()
                listOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP).forEach { action ->
                    val intent = Intent(Intent.ACTION_MEDIA_BUTTON).apply {
                        setComponent(component)
                        putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent(now, now, action, keyCode, 0))
                    }
                    context.sendBroadcast(intent)
                }
                true
            }.getOrDefault(false)
        }

        private fun dispatchSystemMediaKey(context: Context, keyCode: Int) {
            val am = context.getSystemService(AudioManager::class.java) ?: return
            val now = SystemClock.uptimeMillis()
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
        }

        /** Resumes active media via MediaSession if connected, else dispatches hardware KEYCODE_MEDIA_PLAY. */
        fun triggerOneTapResume(context: Context) {
            if (LauncherNotificationHub.playOrToggleMedia()) return
            dispatchSystemMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY)
        }
    }
}
