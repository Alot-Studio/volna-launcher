package studio.alot.volna.launcher.core

import android.app.NotificationManager
import android.media.AudioManager
import android.service.notification.NotificationListenerService
import android.widget.Toast
import studio.alot.volna.launcher.R
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.BatteryManager
import android.provider.Settings
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalTime
import kotlin.math.abs
import kotlin.math.atan2

/**
 * Lifecycle-bound Gyro-Reactive Specular Tilt, Night Charging OLED Dimmer & Zero-Permission
 * Ambient Telemetry controller (Battery %, Charging, Airplane/Offline Radio, Wi-Fi toggle, DND).
 *
 * Registers sensors & receivers strictly inside `HomeActivity.onResume` and unregisters
 * immediately in `HomeActivity.onPause` for **0% background battery drain**.
 */
class SpecularSensorController {
    private val _tiltAngleRad = MutableStateFlow(0.68f) // pleasant top-left default light angle (~39 deg)
    val tiltAngleRad: StateFlow<Float> = _tiltAngleRad

    private val _isCharging = MutableStateFlow(false)
    val isCharging: StateFlow<Boolean> = _isCharging

    private val _batteryLevelPercent = MutableStateFlow(85)
    val batteryLevelPercent: StateFlow<Int> = _batteryLevelPercent

    private val _isOfflineRadio = MutableStateFlow(false)
    val isOfflineRadio: StateFlow<Boolean> = _isOfflineRadio

    private val _isWifiEnabled = MutableStateFlow(true)
    val isWifiEnabled: StateFlow<Boolean> = _isWifiEnabled

    private val _isDoNotDisturb = MutableStateFlow(false)
    val isDoNotDisturb: StateFlow<Boolean> = _isDoNotDisturb

    private val _ringerMode = MutableStateFlow(VolnaRingerMode.SOUND)
    val ringerMode: StateFlow<VolnaRingerMode> = _ringerMode

    private var sensorManager: SensorManager? = null
    private var registeredSensor = false
    private var ambientReceiver: BroadcastReceiver? = null
    private val rotationMatrix = FloatArray(9)
    private val orientation = FloatArray(3)
    private var smoothedX = 0.72f
    private var smoothedY = -0.58f

    private val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            if (event.sensor.type != Sensor.TYPE_GAME_ROTATION_VECTOR &&
                event.sensor.type != Sensor.TYPE_ROTATION_VECTOR
            ) return
            runCatching {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                SensorManager.getOrientation(rotationMatrix, orientation)
                val pitch = orientation[1].coerceIn(-1.2f, 1.2f)
                val roll = orientation[2].coerceIn(-1.2f, 1.2f)
                val targetX = (0.45f + sinApprox(roll) * 1.15f)
                val targetY = (-0.50f + sinApprox(pitch) * 1.15f)
                smoothedX += 0.14f * (targetX - smoothedX)
                smoothedY += 0.14f * (targetY - smoothedY)
                val angle = atan2(smoothedY, smoothedX)
                if (abs(angle - _tiltAngleRad.value) >= 0.018f) {
                    _tiltAngleRad.value = angle
                }
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    fun onResume(context: Context) {
        if (!registeredSensor) {
            val sm = context.getSystemService(SensorManager::class.java)
            val sensor = sm?.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
                ?: sm?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            if (sm != null && sensor != null) {
                registeredSensor = sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
                sensorManager = sm
            }
        }
        refreshRadioAndDndStates(context)
        if (ambientReceiver == null) {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(c: Context, intent: Intent) {
                    when (intent.action) {
                        Intent.ACTION_BATTERY_CHANGED -> updateBatteryFromIntent(intent)
                        Intent.ACTION_AIRPLANE_MODE_CHANGED,
                        AudioManager.RINGER_MODE_CHANGED_ACTION,
                        NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED -> refreshRadioAndDndStates(c)
                    }
                }
            }
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_BATTERY_CHANGED)
                addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
                addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
                addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
            }
            val sticky = ContextCompat.registerReceiver(
                context,
                receiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            updateBatteryFromIntent(sticky)
            ambientReceiver = receiver
        }
    }

    fun onPause(context: Context) {
        if (registeredSensor) {
            runCatching { sensorManager?.unregisterListener(listener) }
            registeredSensor = false
        }
        ambientReceiver?.let { receiver ->
            runCatching { context.unregisterReceiver(receiver) }
        }
        ambientReceiver = null
    }

    private fun updateBatteryFromIntent(intent: Intent?) {
        if (intent == null) return
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        _isCharging.value = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL ||
            plugged != 0

        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        if (level >= 0) {
            _batteryLevelPercent.value = ((level * 100f) / scale).toInt().coerceIn(0, 100)
        }
    }

    private fun refreshRadioAndDndStates(context: Context) {
        val cr = context.contentResolver
        val airplane = runCatching {
            Settings.Global.getInt(cr, Settings.Global.AIRPLANE_MODE_ON, 0) != 0
        }.getOrDefault(false)
        _isOfflineRadio.value = airplane

        val wifiOn = !airplane && runCatching {
            Settings.Global.getInt(cr, Settings.Global.WIFI_ON, 1) != 0
        }.getOrDefault(true)
        _isWifiEnabled.value = wifiOn

        val dnd = runCatching {
            val nm = context.getSystemService(NotificationManager::class.java)
            val filter = nm?.currentInterruptionFilter ?: NotificationManager.INTERRUPTION_FILTER_ALL
            filter != NotificationManager.INTERRUPTION_FILTER_ALL
        }.getOrDefault(false)
        _isDoNotDisturb.value = dnd

        val am = context.getSystemService(AudioManager::class.java)
        val sysRinger = am?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL
        _ringerMode.value = when (sysRinger) {
            AudioManager.RINGER_MODE_SILENT -> VolnaRingerMode.SILENT
            AudioManager.RINGER_MODE_VIBRATE -> VolnaRingerMode.VIBRATE
            else -> VolnaRingerMode.SOUND
        }
    }

    fun applyRingerMode(context: Context, target: VolnaRingerMode): Boolean {
        val am = context.getSystemService(AudioManager::class.java) ?: return false
        val nm = context.getSystemService(NotificationManager::class.java)
        val nls = LauncherNotificationHub.serviceInstance
        val hasPolicy = runCatching { nm?.isNotificationPolicyAccessGranted == true }.getOrDefault(false) || nls != null

        if (target == VolnaRingerMode.SILENT && !hasPolicy) {
            Toast.makeText(context, R.string.ringer_silent_perm_hint, Toast.LENGTH_SHORT).show()
            val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(intent) }.isFailure) {
                runCatching {
                    context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }
            return false
        }

        val applied = runCatching {
            when (target) {
                VolnaRingerMode.SOUND -> {
                    if (_isDoNotDisturb.value) {
                        runCatching { nls?.requestInterruptionFilter(NotificationListenerService.INTERRUPTION_FILTER_ALL) }
                    }
                    am.ringerMode = AudioManager.RINGER_MODE_NORMAL
                }
                VolnaRingerMode.VIBRATE -> {
                    if (_isDoNotDisturb.value) {
                        runCatching { nls?.requestInterruptionFilter(NotificationListenerService.INTERRUPTION_FILTER_ALL) }
                    }
                    am.ringerMode = AudioManager.RINGER_MODE_VIBRATE
                }
                VolnaRingerMode.SILENT -> {
                    val directOk = runCatching { am.ringerMode = AudioManager.RINGER_MODE_SILENT; true }.getOrDefault(false)
                    if (!directOk && nls != null) {
                        nls.requestInterruptionFilter(NotificationListenerService.INTERRUPTION_FILTER_ALARMS)
                    } else if (!directOk) {
                        throw SecurityException("DND policy required")
                    }
                }
            }
            true
        }.getOrElse {
            Toast.makeText(context, R.string.ringer_silent_perm_hint, Toast.LENGTH_SHORT).show()
            runCatching {
                context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            false
        }

        if (applied) {
            _ringerMode.value = target
            when (target) {
                VolnaRingerMode.SOUND -> HapticsEngine.stage1Snap(context)
                VolnaRingerMode.VIBRATE -> HapticsEngine.stage2DeepSnoozeSnap(context)
                VolnaRingerMode.SILENT -> HapticsEngine.swipeTensionTick(context)
            }
            refreshRadioAndDndStates(context)
        }
        return applied
    }

    private fun sinApprox(x: Float): Float = kotlin.math.sin(x.toDouble()).toFloat()

    companion object {
        fun isNightChargingDimmerActive(
            enabled: Boolean,
            isCharging: Boolean,
            time: LocalTime,
        ): Boolean {
            if (!enabled || !isCharging) return false
            val h = time.hour
            return h >= 23 || h < 7
        }
    }
}

enum class VolnaRingerMode {
    SOUND,
    VIBRATE,
    SILENT,
}

data class VolnaRingerBinding(
    val mode: VolnaRingerMode = VolnaRingerMode.SOUND,
    val onSelect: (VolnaRingerMode) -> Unit = {},
)

val LocalSpecularTiltAngle = staticCompositionLocalOf { 0.68f }
val LocalNightDimmerActive = staticCompositionLocalOf { false }
val LocalVolnaRingerBinding = staticCompositionLocalOf { VolnaRingerBinding() }
