package studio.alot.volna.launcher.core

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

/**
 * Dedicated Low-Latency Hardware Haptic Engine.
 *
 * Drives [VibratorManager] / [Vibrator] directly on a non-blocking conflated coroutine channel
 * instead of Compose `LocalHapticFeedback` (which feels mushy or silently drops ticks when system
 * touch feedback is muted). Enforces strict per-event nanosecond debouncing.
 */
object HapticsEngine {

    private sealed interface HapticCommand {
        val kindKey: Int
        val minIntervalNs: Long

        data class AlphabetStep(val letterIndex: Int) : HapticCommand {
            override val kindKey: Int = 1
            override val minIntervalNs: Long = 14_000_000L
        }

        data object SwipeTension : HapticCommand {
            override val kindKey: Int = 2
            override val minIntervalNs: Long = 60_000_000L
        }

        data object Stage1Snap : HapticCommand {
            override val kindKey: Int = 3
            override val minIntervalNs: Long = 45_000_000L
        }

        data object Stage2DeepSnooze : HapticCommand {
            override val kindKey: Int = 4
            override val minIntervalNs: Long = 90_000_000L
        }

        data class MindfulRampTick(val progress: Float) : HapticCommand {
            override val kindKey: Int = 5
            override val minIntervalNs: Long = 75_000_000L
        }

        data object MindfulUnlock : HapticCommand {
            override val kindKey: Int = 6
            override val minIntervalNs: Long = 120_000_000L
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default.limitedParallelism(1))
    private val channel = Channel<Pair<Context, HapticCommand>>(Channel.CONFLATED)

    @Volatile
    var intensity: HapticIntensity = HapticIntensity.CRISP

    @Volatile
    private var lastAlphabetIndex: Int = -1

    private val lastFiredNs = LongArray(8)

    init {
        scope.launch {
            for ((ctx, cmd) in channel) {
                val currentIntensity = intensity
                if (currentIntensity == HapticIntensity.OFF) continue
                val nowNs = SystemClock.elapsedRealtimeNanos()
                if (nowNs - lastFiredNs[cmd.kindKey] < cmd.minIntervalNs) continue
                lastFiredNs[cmd.kindKey] = nowNs
                runCatching { executeHardwareVibration(ctx, cmd, currentIntensity) }
            }
        }
    }

    fun resetAlphabetScrub() {
        lastAlphabetIndex = -1
    }

    fun alphabetTick(context: Context, letterIndex: Int) {
        if (letterIndex == lastAlphabetIndex || letterIndex < 0) return
        lastAlphabetIndex = letterIndex
        channel.trySend(context.applicationContext to HapticCommand.AlphabetStep(letterIndex))
    }

    fun swipeTensionTick(context: Context) {
        channel.trySend(context.applicationContext to HapticCommand.SwipeTension)
    }

    fun stage1Snap(context: Context) {
        channel.trySend(context.applicationContext to HapticCommand.Stage1Snap)
    }

    fun stage2DeepSnoozeSnap(context: Context) {
        channel.trySend(context.applicationContext to HapticCommand.Stage2DeepSnooze)
    }

    fun mindfulHoldPulse(context: Context, progress: Float) {
        channel.trySend(context.applicationContext to HapticCommand.MindfulRampTick(progress.coerceIn(0f, 1f)))
    }

    fun mindfulUnlockRise(context: Context) {
        channel.trySend(context.applicationContext to HapticCommand.MindfulUnlock)
    }

    fun amplitudeScale(mode: HapticIntensity): Float = when (mode) {
        HapticIntensity.SOFT -> 0.45f
        HapticIntensity.CRISP -> 0.78f
        HapticIntensity.STRONG -> 1.0f
        HapticIntensity.OFF -> 0f
    }

    private fun resolveVibrator(context: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }?.takeIf { it.hasVibrator() }
    }

    private fun executeHardwareVibration(context: Context, cmd: HapticCommand, mode: HapticIntensity) {
        val vibrator = resolveVibrator(context) ?: return
        val scale = amplitudeScale(mode)
        if (scale <= 0f) return

        val effect: VibrationEffect = when (cmd) {
            is HapticCommand.AlphabetStep -> buildAlphabetEffect(vibrator, scale)
            HapticCommand.SwipeTension -> buildTensionEffect(vibrator, scale)
            HapticCommand.Stage1Snap -> buildStage1Effect(vibrator, scale)
            HapticCommand.Stage2DeepSnooze -> buildStage2SnoozeEffect(vibrator, scale)
            is HapticCommand.MindfulRampTick -> buildMindfulRampEffect(vibrator, cmd.progress, scale)
            HapticCommand.MindfulUnlock -> buildMindfulUnlockEffect(vibrator, scale)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val attrs = VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH)
            vibrator.vibrate(effect, attrs)
        } else {
            vibrator.vibrate(effect)
        }
    }

    private fun buildAlphabetEffect(vibrator: Vibrator, scale: Float): VibrationEffect {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_LOW_TICK)
        ) {
            return VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, (0.65f * scale).coerceIn(0.1f, 1f))
                .compose()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK)
        ) {
            return VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.55f * scale).coerceIn(0.1f, 1f))
                .compose()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
        }
        return VibrationEffect.createOneShot(6L, (110 * scale).toInt().coerceIn(1, 255))
    }

    private fun buildTensionEffect(vibrator: Vibrator, scale: Float): VibrationEffect {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_LOW_TICK)
        ) {
            return VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, (0.45f * scale).coerceIn(0.1f, 1f))
                .compose()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK)
        ) {
            return VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.40f * scale).coerceIn(0.1f, 1f))
                .compose()
        }
        return VibrationEffect.createOneShot(5L, (80 * scale).toInt().coerceIn(1, 255))
    }

    private fun buildStage1Effect(vibrator: Vibrator, scale: Float): VibrationEffect {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_CLICK)
        ) {
            return VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.85f * scale).coerceIn(0.15f, 1f))
                .compose()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
        }
        return VibrationEffect.createOneShot(10L, (180 * scale).toInt().coerceIn(1, 255))
    }

    private fun buildStage2SnoozeEffect(vibrator: Vibrator, scale: Float): VibrationEffect {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val hasThud = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                vibrator.areAllPrimitivesSupported(
                    VibrationEffect.Composition.PRIMITIVE_TICK,
                    VibrationEffect.Composition.PRIMITIVE_THUD,
                )
            if (hasThud) {
                return VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.7f * scale).coerceIn(0.15f, 1f))
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, (1.0f * scale).coerceIn(0.2f, 1f), 34)
                    .compose()
            }
            if (vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_CLICK)) {
                return VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.65f * scale).coerceIn(0.15f, 1f))
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (1.0f * scale).coerceIn(0.2f, 1f), 36)
                    .compose()
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
        }
        val a1 = (140 * scale).toInt().coerceIn(1, 255)
        val a2 = (240 * scale).toInt().coerceIn(1, 255)
        return VibrationEffect.createWaveform(longArrayOf(0L, 8L, 34L, 14L), intArrayOf(0, a1, 0, a2), -1)
    }

    private fun buildMindfulRampEffect(vibrator: Vibrator, progress: Float, scale: Float): VibrationEffect {
        val rampAmp = ((0.22f + 0.75f * progress) * scale).coerceIn(0.1f, 1f)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK)
        ) {
            return VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, rampAmp)
                .compose()
        }
        return VibrationEffect.createOneShot(7L, (220 * rampAmp).toInt().coerceIn(1, 255))
    }

    private fun buildMindfulUnlockEffect(vibrator: Vibrator, scale: Float): VibrationEffect {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE)
        ) {
            return VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, (0.95f * scale).coerceIn(0.2f, 1f))
                .compose()
        }
        val a1 = (110 * scale).toInt().coerceIn(1, 255)
        val a2 = (235 * scale).toInt().coerceIn(1, 255)
        return VibrationEffect.createWaveform(longArrayOf(0L, 9L, 20L, 16L), intArrayOf(0, a1, 0, a2), -1)
    }
}
