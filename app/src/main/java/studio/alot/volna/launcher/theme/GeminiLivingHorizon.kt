package studio.alot.volna.launcher.theme

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.RuntimeShader
import androidx.annotation.DoNotInline
import androidx.annotation.RequiresApi
import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import studio.alot.volna.launcher.R
import studio.alot.volna.launcher.core.LocalSpecularTiltAngle
import studio.alot.volna.launcher.core.ThemeConfig
import studio.alot.volna.launcher.core.VolnaRingerMode
import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

enum class DayPeriod {
    MORNING,   // 05:00..11:59 — Рассвет и утро
    AFTERNOON, // 12:00..16:59 — Ясный день
    EVENING,   // 17:00..21:59 — Закатный шёлк
    NIGHT,     // 22:00..04:59 — Полночный бархат
}

@Immutable
data class CircadianAuroraPalette(
    val base: Color,
    val deep: Color,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val accentHex: String,
)

@Immutable
data class DesignerColorPreset(
    val hex: String,
    @StringRes val labelRes: Int,
    val isDark: Boolean,
)

@Immutable
data class FixedDesignerStops(
    val zenith: Color,
    val base: Color,
    val deep: Color,
    val sheen: Color,
    val isPureOled: Boolean,
)

@Immutable
data class AmbientHorizonTelemetry(
    val batteryPercent: Int = 85,
    val isCharging: Boolean = false,
    val isOfflineRadio: Boolean = false,
    val isWifiEnabled: Boolean = true,
    val isDoNotDisturb: Boolean = false,
    val isAudioPlaying: Boolean = false,
    val isTransferring: Boolean = false,
    /** Subliminal 0..1 milestone urgency from enabled VolnaPluginContract v1 ambient plugins. */
    val pluginUrgency: Float = 0f,
    /** Serene completion state from enabled VolnaPluginContract v1 ambient plugins. */
    val pluginCalmCompleted: Boolean = false,
    /** Hardware ringer mode subtly modulating the living Aurora mood (Sound / Vibrate / Silent). */
    val ringerMode: VolnaRingerMode = VolnaRingerMode.SOUND,
) {
    val batteryFraction: Float get() = (batteryPercent.coerceIn(0, 100)) / 100f
}

val DESIGNER_FIXED_PRESETS: List<DesignerColorPreset> = listOf(
    // Deep Dark Designer Tones
    DesignerColorPreset(hex = "#000000", labelRes = R.string.bg_preset_oled, isDark = true),
    DesignerColorPreset(hex = "#0B132B", labelRes = R.string.bg_preset_sapphire, isDark = true),
    DesignerColorPreset(hex = "#12151E", labelRes = R.string.bg_preset_graphite, isDark = true),
    DesignerColorPreset(hex = "#17112B", labelRes = R.string.bg_preset_amethyst, isDark = true),
    DesignerColorPreset(hex = "#08201D", labelRes = R.string.bg_preset_emerald, isDark = true),
    DesignerColorPreset(hex = "#241219", labelRes = R.string.bg_preset_burgundy, isDark = true),
    DesignerColorPreset(hex = "#231A14", labelRes = R.string.bg_preset_espresso, isDark = true),
    // Soft Light Designer Tones
    DesignerColorPreset(hex = "#EEF3FA", labelRes = R.string.bg_preset_pearl, isDark = false),
    DesignerColorPreset(hex = "#F5F0E6", labelRes = R.string.bg_preset_warm_silk, isDark = false),
    DesignerColorPreset(hex = "#EAEFF9", labelRes = R.string.bg_preset_morning_mist, isDark = false),
    DesignerColorPreset(hex = "#F3ECF8", labelRes = R.string.bg_preset_lavender, isDark = false),
    DesignerColorPreset(hex = "#E9F3EE", labelRes = R.string.bg_preset_sage, isDark = false),
    DesignerColorPreset(hex = "#FAF0EC", labelRes = R.string.bg_preset_rose_porcelain, isDark = false),
    DesignerColorPreset(hex = "#FFFFFF", labelRes = R.string.bg_preset_pure_white, isDark = false),
)

/**
 * Pure Circadian, Battery-Reactive & Designer Studio Color Math for "Живая Аврора (Gemini Living Horizon)".
 */
object GeminiLivingHorizon {

    private data class Keyframe(
        val minuteOfDay: Int,
        val dark: CircadianAuroraPalette,
        val light: CircadianAuroraPalette,
    )

    // 8 expressive circadian chapters across all 24 hours
    private val KEYFRAMES = listOf(
        // 1. 01:00 — Deep Midnight Borealis (OLED Obsidian, Northern Emerald & Cosmic Indigo)
        Keyframe(
            minuteOfDay = 60,
            dark = CircadianAuroraPalette(
                base = Color(0xFF03060E),
                deep = Color(0xFF081226),
                primary = Color(0xFF10B981),
                secondary = Color(0xFF4F46E5),
                tertiary = Color(0xFF0EA5E9),
                accentHex = "#5EEAD4",
            ),
            light = CircadianAuroraPalette(
                base = Color(0xFFE8EEF9),
                deep = Color(0xFFD5E0F5),
                primary = Color(0xFF4F6BFF),
                secondary = Color(0xFF22C3B8),
                tertiary = Color(0xFF8B78FA),
                accentHex = "#3730A3",
            ),
        ),
        // 2. 04:30 — Pre-Dawn Ultramarine & First Horizon Blush
        Keyframe(
            minuteOfDay = 270,
            dark = CircadianAuroraPalette(
                base = Color(0xFF050918),
                deep = Color(0xFF101938),
                primary = Color(0xFF3B82F6),
                secondary = Color(0xFFA855F7),
                tertiary = Color(0xFFEC4899),
                accentHex = "#93C5FD",
            ),
            light = CircadianAuroraPalette(
                base = Color(0xFFEDF1FC),
                deep = Color(0xFFDCE5FA),
                primary = Color(0xFF5A84FF),
                secondary = Color(0xFFC07CFA),
                tertiary = Color(0xFFF48FB1),
                accentHex = "#2563EB",
            ),
        ),
        // 3. 07:30 — Rose-Gold Sunrise & Warm Apricot Silk
        Keyframe(
            minuteOfDay = 450,
            dark = CircadianAuroraPalette(
                base = Color(0xFF080C1A),
                deep = Color(0xFF181732),
                primary = Color(0xFFF472B6),
                secondary = Color(0xFFF59E0B),
                tertiary = Color(0xFF3B82F6),
                accentHex = "#F9A8D4",
            ),
            light = CircadianAuroraPalette(
                base = Color(0xFFFAF3F0),
                deep = Color(0xFFF2E0D8),
                primary = Color(0xFFFF7A66),
                secondary = Color(0xFFFFB057),
                tertiary = Color(0xFF639BFF),
                accentHex = "#C2410C",
            ),
        ),
        // 4. 09:00 — Luminous Morning Sapphire & Blossom Coral
        Keyframe(
            minuteOfDay = 540,
            dark = CircadianAuroraPalette(
                base = Color(0xFF060B17),
                deep = Color(0xFF0E1B34),
                primary = Color(0xFF3B82F6),
                secondary = Color(0xFFFB7185),
                tertiary = Color(0xFF8B5CF6),
                accentHex = "#8AB4F8",
            ),
            light = CircadianAuroraPalette(
                base = Color(0xFFF3F7FE),
                deep = Color(0xFFE0ECFD),
                primary = Color(0xFF4788FF),
                secondary = Color(0xFFFF8B75),
                tertiary = Color(0xFF9780FF),
                accentHex = "#1D4ED8",
            ),
        ),
        // 5. 13:30 — High-Noon Royal Cobalt & Glacial Turquoise
        Keyframe(
            minuteOfDay = 810,
            dark = CircadianAuroraPalette(
                base = Color(0xFF050A15),
                deep = Color(0xFF0B1830),
                primary = Color(0xFF2563EB),
                secondary = Color(0xFF06B6D4),
                tertiary = Color(0xFF7C3AED),
                accentHex = "#7DD3FC",
            ),
            light = CircadianAuroraPalette(
                base = Color(0xFFEEF5FE),
                deep = Color(0xFFD8E8FC),
                primary = Color(0xFF3478FF),
                secondary = Color(0xFF1FC2EC),
                tertiary = Color(0xFF8772FF),
                accentHex = "#1E40AF",
            ),
        ),
        // 6. 17:15 — Golden Hour Honey-Amber & Sunset Coral
        Keyframe(
            minuteOfDay = 1035,
            dark = CircadianAuroraPalette(
                base = Color(0xFF0D0916),
                deep = Color(0xFF1E132C),
                primary = Color(0xFFF59E0B),
                secondary = Color(0xFFF43F5E),
                tertiary = Color(0xFF6366F1),
                accentHex = "#FCD34D",
            ),
            light = CircadianAuroraPalette(
                base = Color(0xFFFCF3EC),
                deep = Color(0xFFF5DFCF),
                primary = Color(0xFFFF8243),
                secondary = Color(0xFFF26898),
                tertiary = Color(0xFF758CFA),
                accentHex = "#B45309",
            ),
        ),
        // 7. 19:45 — Velvet Dusk Amethyst, Horizon Ember & Indigo
        Keyframe(
            minuteOfDay = 1185,
            dark = CircadianAuroraPalette(
                base = Color(0xFF090615),
                deep = Color(0xFF180E2C),
                primary = Color(0xFF9333EA),
                secondary = Color(0xFFEA580C),
                tertiary = Color(0xFF4338CA),
                accentHex = "#D8B4FE",
            ),
            light = CircadianAuroraPalette(
                base = Color(0xFFF5EEF9),
                deep = Color(0xFFE5D9F4),
                primary = Color(0xFFBD63F0),
                secondary = Color(0xFFFB7B64),
                tertiary = Color(0xFF6F82FA),
                accentHex = "#7E22CE",
            ),
        ),
        // 8. 22:15 — Nocturnal Sapphire, Bioluminescent Teal & Velvet Violet
        Keyframe(
            minuteOfDay = 1335,
            dark = CircadianAuroraPalette(
                base = Color(0xFF040712),
                deep = Color(0xFF0A1329),
                primary = Color(0xFF4F46E5),
                secondary = Color(0xFF14B8A6),
                tertiary = Color(0xFF7E22CE),
                accentHex = "#818CF8",
            ),
            light = CircadianAuroraPalette(
                base = Color(0xFFEAEFF9),
                deep = Color(0xFFD6E0F5),
                primary = Color(0xFF5A72FF),
                secondary = Color(0xFF34C3B3),
                tertiary = Color(0xFF9882FA),
                accentHex = "#3730A3",
            ),
        ),
    )

    fun dayPeriodForHour(hour: Int): DayPeriod = when (hour.mod(24)) {
        in 5..11 -> DayPeriod.MORNING
        in 12..16 -> DayPeriod.AFTERNOON
        in 17..21 -> DayPeriod.EVENING
        else -> DayPeriod.NIGHT
    }

    /** Nocturnal sky hours (21:00..05:59) when circadian auto-theme transitions into velvet night. */
    fun isCircadianNightHour(hour: Int): Boolean {
        val h = hour.mod(24)
        return h >= 21 || h < 6
    }

    /**
     * Live system Night Mode detector immune to `Context.createConfigurationContext` locale-wrapper freezing.
     */
    fun resolveLiveSystemDark(context: Context, overrideNightMask: Int? = null): Boolean {
        if (overrideNightMask != null && overrideNightMask != Configuration.UI_MODE_NIGHT_UNDEFINED) {
            return overrideNightMask == Configuration.UI_MODE_NIGHT_YES
        }
        val appMask = runCatching {
            context.applicationContext.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        }.getOrDefault(Configuration.UI_MODE_NIGHT_UNDEFINED)
        if (appMask == Configuration.UI_MODE_NIGHT_YES) return true

        val sysMask = runCatching {
            Resources.getSystem().configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        }.getOrDefault(Configuration.UI_MODE_NIGHT_UNDEFINED)
        if (sysMask == Configuration.UI_MODE_NIGHT_YES) return true

        val uiModeNight = runCatching {
            context.getSystemService(UiModeManager::class.java)?.nightMode
        }.getOrNull()
        if (uiModeNight == UiModeManager.MODE_NIGHT_YES) return true

        if (appMask == Configuration.UI_MODE_NIGHT_NO || sysMask == Configuration.UI_MODE_NIGHT_NO) {
            return false
        }
        val localMask = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return localMask == Configuration.UI_MODE_NIGHT_YES
    }

    /**
     * Resolves effective dark/light theme mode:
     * - `"dark"` -> always dark
     * - `"light"` -> always light
     * - `"auto"` -> dark whenever Android System Night Mode is active OR when Dynamic Clock+Battery
     *   (`background == "aurora"`) is active during nocturnal hours (`21:00..05:59`).
     */
    fun resolveEffectiveDarkMode(
        theme: ThemeConfig,
        systemDark: Boolean,
        time: LocalTime,
    ): Boolean = when (theme.mode) {
        "light" -> false
        "dark" -> true
        else -> systemDark || (theme.background == "aurora" && isCircadianNightHour(time.hour))
    }

    fun recommendedAccentHex(time: LocalTime, isDark: Boolean): String =
        samplePalette(time, isDark).accentHex

    /**
     * Derives a harmonious, high-contrast UI accent hex (`#RRGGBB`) directly from a fixed `#RRGGBB`
     * designer background color when `theme.accent == "wallpaper"` ("Под цвет фона").
     */
    fun recommendedAccentForFixedHex(backgroundHex: String): String {
        val clean = backgroundHex.removePrefix("#")
        val rgb = clean.toIntOrNull(16) ?: return "#8AB4F8"
        val r = (rgb ushr 16) and 0xFF
        val g = (rgb ushr 8) and 0xFF
        val b = rgb and 0xFF
        val darkBg = WallpaperAccent.luminance(rgb) < 0.5
        val maxC = max(r, max(g, b))
        val minC = min(r, min(g, b))
        // For achromatic / pure OLED / pure white backgrounds, pick crisp signature sapphire-ice or royal cobalt
        if (maxC - minC < 12) {
            return if (darkBg) "#8AB4F8" else "#1D4ED8"
        }
        // Boost saturation slightly so glass rims and active chips glow cleanly over the studio backdrop
        val mid = (maxC + minC) / 2
        val boostR = (mid + ((r - mid) * 2.4f).toInt()).coerceIn(0, 255)
        val boostG = (mid + ((g - mid) * 2.4f).toInt()).coerceIn(0, 255)
        val boostB = (mid + ((b - mid) * 2.4f).toInt()).coerceIn(0, 255)
        val boostedRgb = (boostR shl 16) or (boostG shl 8) or boostB
        val readable = WallpaperAccent.readable(boostedRgb, darkBg)
        return "#%06X".format(readable and 0xFFFFFF)
    }

    /**
     * Computes deterministic multi-stop architectural silk lighting for any fixed `#RRGGBB` background.
     * Pure `#000000` stays 100% 0-nit OLED pitch black; all other tones gain soft studio depth.
     */
    fun computeFixedDesignerStops(baseColor: Color): FixedDesignerStops {
        if (baseColor.red < 0.004f && baseColor.green < 0.004f && baseColor.blue < 0.004f) {
            return FixedDesignerStops(
                zenith = Color.Black,
                base = Color.Black,
                deep = Color.Black,
                sheen = Color.Black,
                isPureOled = true,
            )
        }
        val lum = baseColor.luminance()
        return if (lum < 0.5f) {
            val zenith = Color(
                red = (baseColor.red * 1.24f + 0.032f).coerceIn(0f, 1f),
                green = (baseColor.green * 1.24f + 0.036f).coerceIn(0f, 1f),
                blue = (baseColor.blue * 1.28f + 0.052f).coerceIn(0f, 1f),
                alpha = 1f,
            )
            val deep = Color(
                red = (baseColor.red * 0.54f).coerceIn(0f, 1f),
                green = (baseColor.green * 0.54f).coerceIn(0f, 1f),
                blue = (baseColor.blue * 0.58f).coerceIn(0f, 1f),
                alpha = 1f,
            )
            val maxCh = max(baseColor.red, max(baseColor.green, baseColor.blue)).coerceAtLeast(0.04f)
            val sheen = Color(
                red = (baseColor.red / maxCh * 0.42f + 0.14f).coerceIn(0f, 1f),
                green = (baseColor.green / maxCh * 0.44f + 0.16f).coerceIn(0f, 1f),
                blue = (baseColor.blue / maxCh * 0.52f + 0.22f).coerceIn(0f, 1f),
                alpha = 1f,
            )
            FixedDesignerStops(
                zenith = zenith,
                base = baseColor,
                deep = deep,
                sheen = sheen,
                isPureOled = false,
            )
        } else {
            val zenith = lerpColor(baseColor, Color.White, 0.42f)
            val deep = Color(
                red = (baseColor.red * 0.90f - 0.015f).coerceIn(0f, 1f),
                green = (baseColor.green * 0.90f - 0.012f).coerceIn(0f, 1f),
                blue = (baseColor.blue * 0.92f - 0.006f).coerceIn(0f, 1f),
                alpha = 1f,
            )
            val sheen = Color(
                red = (baseColor.red * 0.84f + 0.04f).coerceIn(0f, 1f),
                green = (baseColor.green * 0.85f + 0.05f).coerceIn(0f, 1f),
                blue = (baseColor.blue * 0.92f + 0.07f).coerceIn(0f, 1f),
                alpha = 1f,
            )
            FixedDesignerStops(
                zenith = zenith,
                base = baseColor,
                deep = deep,
                sheen = sheen,
                isPureOled = false,
            )
        }
    }

    /** Smoothly interpolates across all 1440 minutes of the 24-hour circadian cycle. */
    fun samplePalette(time: LocalTime, isDark: Boolean): CircadianAuroraPalette {
        val minute = (time.hour * 60 + time.minute).coerceIn(0, 1439)
        var prevIdx = KEYFRAMES.lastIndex
        var nextIdx = 0
        for (i in KEYFRAMES.indices) {
            if (minute >= KEYFRAMES[i].minuteOfDay) {
                prevIdx = i
                nextIdx = (i + 1) % KEYFRAMES.size
            }
        }
        val prev = KEYFRAMES[prevIdx]
        val next = KEYFRAMES[nextIdx]
        val span = ((next.minuteOfDay - prev.minuteOfDay + 1440) % 1440).coerceAtLeast(1)
        val dist = (minute - prev.minuteOfDay + 1440) % 1440
        val rawT = (dist.toFloat() / span.toFloat()).coerceIn(0f, 1f)
        // Cubic Hermite smoothstep for seamless velvet transitions
        val t = rawT * rawT * (3f - 2f * rawT)

        val a = if (isDark) prev.dark else prev.light
        val b = if (isDark) next.dark else next.light
        return CircadianAuroraPalette(
            base = lerpColor(a.base, b.base, t),
            deep = lerpColor(a.deep, b.deep, t),
            primary = lerpColor(a.primary, b.primary, t),
            secondary = lerpColor(a.secondary, b.secondary, t),
            tertiary = lerpColor(a.tertiary, b.tertiary, t),
            accentHex = if (t < 0.5f) a.accentHex else b.accentHex,
        )
    }

    /** Celestial sun/moon normalized focal position (x in 0.16..0.84, y in 0.14..0.52) across the 24h day. */
    fun celestialFocus(time: LocalTime): Pair<Float, Float> {
        val dayFrac = ((time.hour * 60 + time.minute) / 1440f).coerceIn(0f, 1f)
        val angle = (dayFrac * 2.0 * PI).toFloat()
        val x = (0.50f - 0.30f * sin(angle)).coerceIn(0.16f, 0.84f)
        val y = (0.32f + 0.16f * cos(angle)).coerceIn(0.14f, 0.52f)
        return x to y
    }

    /** Vertical tide height of the lower silk wave (`0.0` low battery horizon -> `1.0` full charge buoyancy). */
    fun computeSilkTideBuoyancy(batteryPercent: Int): Float =
        (batteryPercent.coerceIn(0, 100) / 100f)

    /** Warm horizon sunset-ember glow when battery <= 25% and not charging. */
    fun computeLowBatteryEmberStrength(batteryPercent: Int, isCharging: Boolean): Float {
        if (isCharging || batteryPercent > 25) return 0f
        return ((25 - batteryPercent.coerceAtLeast(4)) / 21f).coerceIn(0f, 1f)
    }

    /** Vitality shimmer along the lower wave crest when battery charge is abundant (> 55%) or actively charging. */
    fun computeBatteryVitalityStrength(batteryPercent: Int, isCharging: Boolean): Float {
        val base = ((batteryPercent.coerceIn(0, 100) - 50) / 50f).coerceIn(0f, 1f)
        return if (isCharging) max(0.85f, base) else base
    }

    /** Motion speed multiplier: serene stillness in Airplane/DND, gentle harmonic lift during audio/download. */
    fun computeMotionSpeedFactor(telemetry: AmbientHorizonTelemetry): Float {
        var speed = 1.0f
        if (telemetry.isOfflineRadio) speed *= 0.38f
        else if (telemetry.isDoNotDisturb || telemetry.ringerMode == VolnaRingerMode.SILENT) speed *= 0.52f
        else if (telemetry.ringerMode == VolnaRingerMode.VIBRATE) speed *= 1.10f
        else if (telemetry.pluginCalmCompleted) speed *= 0.78f
        if (telemetry.isAudioPlaying || telemetry.isTransferring) speed *= 1.24f
        if (telemetry.pluginUrgency > 0.35f) speed *= (1f + telemetry.pluginUrgency.coerceIn(0f, 1f) * 0.14f)
        return speed.coerceIn(0.30f, 1.45f)
    }

    internal fun lerpColor(a: Color, b: Color, t: Float): Color = Color(
        red = a.red + (b.red - a.red) * t,
        green = a.green + (b.green - a.green) * t,
        blue = a.blue + (b.blue - a.blue) * t,
        alpha = 1f,
    )
}

/**
 * Enriched AGSL RuntimeShader (Android 13+ / API 33+) rendering multi-layered circadian silk curtains:
 * - Upper crown Gemini aurora fold + diagonal cross-current silk veil + battery-buoyant living horizon wave.
 * - High-charge emerald/aqua vitality crest (`uVitality`), charging upward current, and low-battery warm ember.
 * - Central reading-corridor contrast guard + sub-LSB film dithering for zero 8-bit OLED banding.
 */
internal const val GEMINI_LIVING_HORIZON_AGSL = """
    uniform float2 uResolution;
    uniform float uPhase;
    uniform float2 uSunPos;
    uniform float2 uTiltOffset;
    uniform float uBattery;
    uniform float uCharging;
    uniform float uRadioHarmony;
    uniform float uLowBattEmber;
    uniform float uIsDark;

    uniform half4 uBase;
    uniform half4 uDeep;
    uniform half4 uPrimary;
    uniform half4 uSecondary;
    uniform half4 uTertiary;

    half4 main(float2 fragCoord) {
        float2 res = max(uResolution, float2(1.0, 1.0));
        float2 uv = fragCoord / res;
        float aspect = res.x / res.y;
        float2 p = float2((uv.x - 0.5) * aspect, uv.y - 0.5);

        // 1. Base vertical silk canvas + circadian zenith bloom
        half3 col = mix(uBase.rgb, uDeep.rgb, half(smoothstep(0.0, 1.0, uv.y)));

        float2 sunUv = uSunPos + uTiltOffset * 0.05;
        float2 dSun = float2((uv.x - sunUv.x) * aspect, uv.y - sunUv.y);
        float sunBloom = exp(-dot(dSun, dSun) * 2.75);

        // 2. Three intertwined organic domain-warped silk folds
        float upwardFlow = uCharging * uPhase * 0.46;
        float warp1 = sin(p.x * 2.45 + uPhase * 0.56) * 0.135 + cos(p.y * 2.15 - uPhase * 0.39 - upwardFlow) * 0.095;
        float warp2 = cos(p.x * 1.95 - uPhase * 0.44) * 0.125 + sin((p.x + p.y) * 2.65 + uPhase * 0.49 - upwardFlow * 0.7) * 0.075;
        float warp3 = sin((p.x - p.y) * 2.2 + uPhase * 0.37) * 0.11;

        // Upper-right Gemini signature silk curtain
        float crownCurve = (uv.y - (0.20 + uTiltOffset.y * 0.032)) + (uv.x - 0.58) * 0.34 + warp1;
        float ribbonA = exp(-crownCurve * crownCurve * 13.5);
        float crestA = exp(-crownCurve * crownCurve * 54.0);

        // Lower living-tide ribbon whose height & vitality reflect battery level (0..1)
        float tideAnchorY = mix(0.89, 0.61, uBattery) - uTiltOffset.y * 0.026;
        float tideCurve = (uv.y - tideAnchorY) - (uv.x - 0.36) * 0.27 + warp2;
        float ribbonB = exp(-tideCurve * tideCurve * 11.5);
        float crestB = exp(-tideCurve * tideCurve * 48.0);

        // Third diagonal cross-current silk ribbon adding mid-screen architectural depth
        float midCurve = (uv.y - 0.47) - (uv.x - 0.66) * -0.32 + warp3;
        float ribbonC = exp(-midCurve * midCurve * 16.0);

        // Dual-harmonic fine silk thread when online + battery vitality shimmer
        float fineRipple = sin(tideCurve * 26.0 - uPhase * 1.18) * 0.5 + 0.5;
        float wifiSilk = exp(-tideCurve * tideCurve * 32.0) * fineRipple * uRadioHarmony * 0.30;
        float vitality = clamp((uBattery - 0.45) / 0.55, 0.0, 1.0);
        vitality = max(vitality, uCharging * 0.90);

        // Floating celestial aura veil
        float2 veilCenter = float2(0.75 + sin(uPhase * 0.31) * 0.09, 0.44 + cos(uPhase * 0.27) * 0.08);
        float2 dVeil = float2((uv.x - veilCenter.x) * aspect, uv.y - veilCenter.y);
        float veilBloom = exp(-dot(dVeil, dVeil) * 4.1);

        // 3. Widget & reading-corridor serenity guard so foreground widgets, glass cards & labels pop in 3D
        float centerMaskX = smoothstep(0.04, 0.24, uv.x) * (1.0 - smoothstep(0.76, 0.96, uv.x));
        float centerMaskY = smoothstep(0.12, 0.30, uv.y) * (1.0 - smoothstep(0.74, 0.92, uv.y));
        float serenityAtten = 1.0 - 0.40 * (centerMaskX * centerMaskY);

        if (uIsDark > 0.5) {
            half3 silkGlow = half3(0.0);
            silkGlow += uPrimary.rgb * half((ribbonA * 0.32 + sunBloom * 0.18) * serenityAtten);
            silkGlow += uSecondary.rgb * half((ribbonB * 0.29 + crestA * 0.11) * serenityAtten);
            silkGlow += uTertiary.rgb * half((veilBloom * 0.22 + ribbonC * 0.15 + wifiSilk * 0.75) * serenityAtten);

            // Delicate pearlescent crest sheen + battery vitality aura
            half3 sheen = mix(uPrimary.rgb, half3(0.92, 0.96, 1.0), half(0.36));
            silkGlow += sheen * half(crestA * 0.10 * serenityAtten);
            half3 vitalityTint = mix(uSecondary.rgb, half3(0.16, 0.84, 0.72), half(0.38 + uCharging * 0.28));
            silkGlow += vitalityTint * half(crestB * (0.07 + 0.11 * vitality) * serenityAtten);

            // Soft Reinhard silk compression preserves rich jewel saturation without chalky mid-blue hotspots
            silkGlow = silkGlow / (half3(1.0) + silkGlow * half(0.68));
            col += silkGlow;

            // Warm sunset-ember horizon glow when battery <= 25% and discharging
            float bottomMist = smoothstep(0.76, 1.0, uv.y);
            col = mix(col, half3(0.88, 0.36, 0.17), half(bottomMist * uLowBattEmber * 0.38));
            col = clamp(col, half3(0.0), half3(0.82));
        } else {
            // Light theme: refined watercolor silk folds keeping frosted pearl cards crisp
            col = mix(col, uPrimary.rgb, half(clamp((ribbonA * 0.34 + sunBloom * 0.18) * serenityAtten, 0.0, 0.44)));
            col = mix(col, uSecondary.rgb, half(clamp((ribbonB * 0.30 + crestA * 0.10) * serenityAtten, 0.0, 0.38)));
            col = mix(col, uTertiary.rgb, half(clamp((veilBloom * 0.22 + ribbonC * 0.16 + wifiSilk * 0.75) * serenityAtten, 0.0, 0.32)));

            half3 vitalityLight = mix(uSecondary.rgb, half3(0.08, 0.74, 0.66), half(0.32 + uCharging * 0.24));
            col = mix(col, vitalityLight, half(clamp(crestB * 0.16 * vitality, 0.0, 0.20)));
            col += half3(1.0, 1.0, 1.0) * half(crestA * 0.05);

            float bottomMist = smoothstep(0.78, 1.0, uv.y);
            col = mix(col, half3(0.96, 0.54, 0.34), half(bottomMist * uLowBattEmber * 0.34));
            col = clamp(col, half3(0.08), half3(1.0));
        }

        // 4. Anti-banding sub-LSB film dither
        float noise = fract(sin(dot(fragCoord, float2(12.9898, 78.233))) * 43758.5453) - 0.5;
        col += half(noise / 255.0);

        return half4(col, 1.0);
    }
"""

private val STAR_COORDS = arrayOf(
    0.09f to 0.06f, 0.21f to 0.12f, 0.33f to 0.05f, 0.46f to 0.10f,
    0.58f to 0.07f, 0.69f to 0.14f, 0.81f to 0.06f, 0.91f to 0.12f,
    0.15f to 0.19f, 0.39f to 0.17f, 0.63f to 0.21f, 0.85f to 0.20f,
    0.27f to 0.08f, 0.52f to 0.15f, 0.75f to 0.10f, 0.94f to 0.18f,
)

/**
 * Static, zero-CPU cached Designer Studio Silk Backdrop for Fixed Color mode (`#RRGGBB`).
 * Pure `#000000` stays true 0-nit OLED pitch black; all other designer colors gain soft architectural depth.
 */
@Composable
fun VolnaFixedDesignerBackdrop(
    baseColor: Color,
    modifier: Modifier = Modifier,
) {
    val stops = remember(baseColor) { GeminiLivingHorizon.computeFixedDesignerStops(baseColor) }
    if (stops.isPureOled) return

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("volna-fixed-designer-backdrop")
            .drawWithCache {
                val w = size.width.coerceAtLeast(1f)
                val h = size.height.coerceAtLeast(1f)
                val maxDim = maxOf(w, h)
                val baseGradient = Brush.linearGradient(
                    colors = listOf(stops.zenith, stops.base, stops.deep),
                    start = Offset(w * 0.15f, 0f),
                    end = Offset(w * 0.85f, h),
                )
                val keyLightAlpha = if (baseColor.luminance() < 0.5f) 0.22f else 0.32f
                val upperKeyLight = Brush.radialGradient(
                    colors = listOf(stops.sheen.copy(alpha = keyLightAlpha), Color.Transparent),
                    center = Offset(w * 0.78f, h * 0.18f),
                    radius = maxDim * 0.72f,
                )
                val lowerCounterGlow = Brush.radialGradient(
                    colors = listOf(stops.zenith.copy(alpha = keyLightAlpha * 0.68f), Color.Transparent),
                    center = Offset(w * 0.20f, h * 0.82f),
                    radius = maxDim * 0.64f,
                )
                onDrawBehind {
                    drawRect(brush = baseGradient)
                    drawRect(brush = upperKeyLight)
                    drawRect(brush = lowerCounterGlow)
                }
            },
    ) {}
}

/**
 * Compact live preview banner used inside Settings ("Атмосфера и фон") so the user sees
 * an instant visual preview of Dynamic (Clock + Battery) vs Fixed Designer Color vs System Wallpaper.
 */
@Composable
fun GeminiAtmospherePreviewCanvas(
    backgroundSetting: String,
    time: LocalTime,
    isDark: Boolean,
    batteryPercent: Int,
    isCharging: Boolean,
    modifier: Modifier = Modifier,
) {
    val fixedColor = remember(backgroundSetting) {
        if (backgroundSetting.startsWith("#") && backgroundSetting.length == 7) {
            runCatching { Color(0xFF000000 or backgroundSetting.removePrefix("#").toLong(16)) }.getOrNull()
        } else {
            null
        }
    }
    val palette = remember(time.hour, time.minute / 5, isDark) {
        GeminiLivingHorizon.samplePalette(time, isDark)
    }
    val battFrac = (batteryPercent.coerceIn(0, 100)) / 100f
    val lowEmber = GeminiLivingHorizon.computeLowBatteryEmberStrength(batteryPercent, isCharging)

    Canvas(modifier = modifier) {
        val w = size.width.coerceAtLeast(1f)
        val h = size.height.coerceAtLeast(1f)
        if (fixedColor != null) {
            val stops = GeminiLivingHorizon.computeFixedDesignerStops(fixedColor)
            if (stops.isPureOled) {
                drawRect(Color.Black)
            } else {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(stops.zenith, stops.base, stops.deep),
                        start = Offset.Zero,
                        end = Offset(w, h),
                    ),
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(stops.sheen.copy(alpha = 0.28f), Color.Transparent),
                        center = Offset(w * 0.80f, h * 0.22f),
                        radius = maxOf(w, h) * 0.75f,
                    ),
                )
            }
        } else if (backgroundSetting == "wallpaper") {
            val c1 = if (isDark) Color(0xFF141B2D) else Color(0xFFE3ECFA)
            val c2 = if (isDark) Color(0xFF0B101D) else Color(0xFFD2E0F7)
            drawRect(brush = Brush.linearGradient(listOf(c1, c2)))
        } else {
            // Dynamic Clock + Battery preview
            drawRect(brush = Brush.verticalGradient(listOf(palette.base, palette.deep)))
            val ribbonAlpha = if (isDark) 0.52f else 0.48f
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(palette.primary.copy(alpha = ribbonAlpha), Color.Transparent),
                    center = Offset(w * 0.74f, h * 0.24f),
                    radius = w * 0.65f,
                ),
            )
            val tideY = h * (0.86f - 0.34f * battFrac)
            val tideColor = if (lowEmber > 0.2f) Color(0xFFF97316) else palette.secondary
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(tideColor.copy(alpha = ribbonAlpha * 0.95f), Color.Transparent),
                    center = Offset(w * 0.26f, tideY),
                    radius = w * 0.62f,
                ),
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(palette.tertiary.copy(alpha = ribbonAlpha * 0.80f), Color.Transparent),
                    center = Offset(w * 0.56f, h * 0.55f),
                    radius = w * 0.50f,
                ),
            )
            // Subtle battery energy gauge bar along bottom edge of preview
            val pad = 12.dp.toPx()
            val barW = (w - pad * 2f).coerceAtLeast(8f)
            val yBar = h - 5.dp.toPx()
            drawLine(
                color = (if (isDark) Color.White else Color(0xFF0F172A)).copy(alpha = 0.14f),
                start = Offset(pad, yBar),
                end = Offset(pad + barW, yBar),
                strokeWidth = 2.2.dp.toPx(),
                cap = StrokeCap.Round,
            )
            if (battFrac > 0.01f) {
                val tipCol = when {
                    isCharging -> Color(0xFF34D399)
                    lowEmber > 0.25f -> Color(0xFFF97316)
                    else -> palette.primary
                }
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(palette.secondary.copy(alpha = 0.72f), tipCol.copy(alpha = 0.92f)),
                        startX = pad,
                        endX = (pad + barW * battFrac).coerceAtLeast(pad + 4f),
                    ),
                    start = Offset(pad, yBar),
                    end = Offset(pad + barW * battFrac, yBar),
                    strokeWidth = 2.2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}

/**
 * Full-bleed Gemini-inspired Circadian & Ambient-Telemetry Animated Background.
 * Pauses 100% of frame ticks automatically whenever the launcher leaves `RESUMED` state.
 */
@Composable
fun GeminiLivingHorizonBackground(
    time: LocalTime,
    isDark: Boolean,
    telemetry: AmbientHorizonTelemetry,
    bottomSafeInset: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val tiltAngle = LocalSpecularTiltAngle.current

    val basePalette = remember(time.hour, time.minute / 5, isDark) {
        GeminiLivingHorizon.samplePalette(time, isDark)
    }
    val rawPalette = remember(basePalette, telemetry.pluginUrgency, telemetry.pluginCalmCompleted, isDark) {
        val urg = telemetry.pluginUrgency.coerceIn(0f, 1f)
        when {
            urg > 0.35f -> {
                val warmHint = if (isDark) Color(0xFFF59E0B) else Color(0xFFFB923C)
                val blend = ((urg - 0.35f) / 0.65f).coerceIn(0f, 1f) * 0.22f
                basePalette.copy(
                    secondary = Color(
                        red = basePalette.secondary.red + (warmHint.red - basePalette.secondary.red) * blend,
                        green = basePalette.secondary.green + (warmHint.green - basePalette.secondary.green) * blend,
                        blue = basePalette.secondary.blue + (warmHint.blue - basePalette.secondary.blue) * blend,
                        alpha = 1f,
                    ),
                )
            }
            telemetry.pluginCalmCompleted -> {
                val calmMint = if (isDark) Color(0xFF2DD4BF) else Color(0xFF5EEAD4)
                val blend = 0.16f
                basePalette.copy(
                    tertiary = Color(
                        red = basePalette.tertiary.red + (calmMint.red - basePalette.tertiary.red) * blend,
                        green = basePalette.tertiary.green + (calmMint.green - basePalette.tertiary.green) * blend,
                        blue = basePalette.tertiary.blue + (calmMint.blue - basePalette.tertiary.blue) * blend,
                        alpha = 1f,
                    ),
                )
            }
            else -> basePalette
        }
    }

    val vibrateBlend by animateFloatAsState(
        targetValue = if (telemetry.ringerMode == VolnaRingerMode.VIBRATE) 1f else 0f,
        animationSpec = tween(durationMillis = 620),
        label = "auroraVibrateBlend",
    )
    val silentBlend by animateFloatAsState(
        targetValue = if (telemetry.ringerMode == VolnaRingerMode.SILENT) 1f else 0f,
        animationSpec = tween(durationMillis = 720),
        label = "auroraSilentBlend",
    )

    val palette = remember(rawPalette, vibrateBlend, silentBlend, isDark) {
        fun mix(c: Color, target: Color, k: Float): Color = Color(
            red = (c.red + (target.red - c.red) * k).coerceIn(0f, 1f),
            green = (c.green + (target.green - c.green) * k).coerceIn(0f, 1f),
            blue = (c.blue + (target.blue - c.blue) * k).coerceIn(0f, 1f),
            alpha = 1f,
        )
        var p = rawPalette
        if (vibrateBlend > 0.005f) {
            val warmPulse = if (isDark) Color(0xFFF59E0B) else Color(0xFFFFB26B)
            p = p.copy(
                primary = mix(p.primary, warmPulse, 0.10f * vibrateBlend),
                secondary = mix(p.secondary, warmPulse, 0.22f * vibrateBlend),
            )
        }
        if (silentBlend > 0.005f) {
            val hushBase = if (isDark) Color(0xFF04050B) else Color(0xFFE9EEF7)
            val hushIndigo = if (isDark) Color(0xFF3730A3) else Color(0xFF818CF8)
            p = p.copy(
                base = mix(p.base, hushBase, 0.24f * silentBlend),
                deep = mix(p.deep, hushBase, 0.20f * silentBlend),
                primary = mix(p.primary, hushIndigo, 0.22f * silentBlend),
                secondary = mix(p.secondary, hushIndigo, 0.26f * silentBlend),
            )
        }
        p
    }
    val (sunX, sunY) = remember(time.hour, time.minute / 10) {
        GeminiLivingHorizon.celestialFocus(time)
    }

    val isNightHours = remember(time.hour) { GeminiLivingHorizon.isCircadianNightHour(time.hour) }
    val batteryFrac = telemetry.batteryFraction
    val lowBatteryEmber = GeminiLivingHorizon.computeLowBatteryEmberStrength(
        batteryPercent = telemetry.batteryPercent,
        isCharging = telemetry.isCharging,
    )
    val speedFactor = GeminiLivingHorizon.computeMotionSpeedFactor(telemetry)
    val radioHarmony = when {
        telemetry.isOfflineRadio -> 0.0f
        telemetry.ringerMode == VolnaRingerMode.SILENT -> 0.16f
        telemetry.ringerMode == VolnaRingerMode.VIBRATE -> 1.22f
        telemetry.isWifiEnabled -> 1.0f
        else -> 0.35f
    }

    var phase by remember { mutableFloatStateOf(0.8f) }

    LaunchedEffect(lifecycleOwner, speedFactor) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var lastNanos = 0L
            while (true) {
                withFrameNanos { nowNanos ->
                    if (lastNanos != 0L) {
                        val dtSec = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                        phase = (phase + dtSec * 0.34f * speedFactor) % 628.3185f
                    }
                    lastNanos = nowNanos
                }
            }
        }
    }

    // IMPORTANT: Keep holder typed as `Any?` (Ljava/lang/Object;) so neither HomeActivity nor the
    // Canvas DrawScope lambda captures an `Landroid/graphics/RuntimeShader;` field descriptor on Android 8–12!
    val agslShaderHolder: Any? = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Api33HorizonAgslHelper.createShader()
        } else {
            null
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("gemini-living-horizon"),
    ) {
        val w = size.width.coerceAtLeast(1f)
        val h = size.height.coerceAtLeast(1f)
        val tiltX = cos(tiltAngle)
        val tiltY = sin(tiltAngle)

        val agslBrush: Brush? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && agslShaderHolder != null) {
            Api33HorizonAgslHelper.configureBrush(
                shaderRef = agslShaderHolder,
                w = w,
                h = h,
                phase = phase,
                sunX = sunX,
                sunY = sunY,
                tiltX = tiltX,
                tiltY = tiltY,
                batteryFrac = batteryFrac,
                charging = if (telemetry.isCharging) 1f else 0f,
                radioHarmony = radioHarmony,
                lowBatteryEmber = lowBatteryEmber,
                isDark = if (isDark) 1f else 0f,
                palette = palette,
            )
        } else {
            null
        }

        if (agslBrush != null) {
            drawRect(brush = agslBrush)
        } else {
            // Smooth multi-radial silk fallback for Android 8–12
            drawRect(
                brush = Brush.verticalGradient(listOf(palette.base, palette.deep)),
            )
            val c1 = Offset(
                x = w * (sunX + sin(phase * 0.45f) * 0.12f + tiltX * 0.03f),
                y = h * (sunY + cos(phase * 0.36f) * 0.08f),
            )
            val tideY = h * (0.88f - 0.25f * batteryFrac + sin(phase * 0.40f) * 0.05f)
            val c2 = Offset(x = w * (0.28f + cos(phase * 0.32f) * 0.14f), y = tideY)
            val c3 = Offset(x = w * (0.76f + sin(phase * 0.28f) * 0.10f), y = h * 0.50f)

            val alphaScale = if (isDark) 0.32f else 0.30f
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(palette.primary.copy(alpha = alphaScale), Color.Transparent),
                    center = c1,
                    radius = maxOf(w, h) * 0.70f,
                ),
            )
            val lowerTint = if (lowBatteryEmber > 0.25f) Color(0xFFEA580C) else palette.secondary
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(lowerTint.copy(alpha = alphaScale * 0.94f), Color.Transparent),
                    center = c2,
                    radius = maxOf(w, h) * 0.65f,
                ),
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(palette.tertiary.copy(alpha = alphaScale * 0.84f), Color.Transparent),
                    center = c3,
                    radius = maxOf(w, h) * 0.58f,
                ),
            )
        }

        // Micro-Cue 1: Nocturnal Zenith Starlight at Night in Dark Mode (and Stratospheric Dust in Airplane Mode)
        if (telemetry.isOfflineRadio || (isDark && isNightHours)) {
            val starBaseColor = if (isDark) Color(0xFFE2E8F0) else palette.primary
            val maxAlpha = when {
                telemetry.isOfflineRadio && isDark -> 0.38f
                telemetry.isOfflineRadio -> 0.26f
                else -> 0.22f
            }
            STAR_COORDS.forEachIndexed { idx, (sx, sy) ->
                val twinkle = 0.32f + 0.68f * (0.5f + 0.5f * sin(phase * 1.35f + idx * 1.7f))
                drawCircle(
                    color = starBaseColor.copy(alpha = maxAlpha * twinkle),
                    radius = (1.05f + (idx % 3) * 0.42f).dp.toPx(),
                    center = Offset(w * sx, h * sy),
                )
            }
        }

        // Micro-Cue 2: Ascending Caustic Bokeh Pearls while Charging
        if (telemetry.isCharging) {
            for (i in 0 until 8) {
                val seed = i * 0.125f
                val progress = ((phase * 0.17f + seed) % 1.0f)
                val px = w * (0.12f + 0.76f * ((i * 0.37f + 0.19f) % 1.0f) + sin(phase * 0.7f + i) * 0.025f)
                val py = h * (0.98f - progress * 0.40f)
                val fade = sin(progress * PI.toFloat()).coerceIn(0f, 1f)
                val pearlColor = if (i % 2 == 0) Color(0xFF34D399) else palette.primary
                drawCircle(
                    color = pearlColor.copy(alpha = (if (isDark) 0.20f else 0.22f) * fade),
                    radius = (2.2f + (i % 3) * 1.35f).dp.toPx(),
                    center = Offset(px, py),
                )
            }
        }

        // Micro-Cue 3: Inset-Safe Horizon Battery Energy Filament (0..100% Battery)
        val marginPx = 24.dp.toPx()
        val trackWidth = (w - marginPx * 2f).coerceAtLeast(10f)
        val safeBottomPx = bottomSafeInset.toPx()
        val yLine = (h - safeBottomPx - 3.dp.toPx()).coerceAtLeast(h * 0.85f)
        val strokePx = 2.0.dp.toPx()
        val trackAlpha = if (isDark) 0.09f else 0.11f

        drawLine(
            color = (if (isDark) Color.White else Color(0xFF0F172A)).copy(alpha = trackAlpha),
            start = Offset(marginPx, yLine),
            end = Offset(marginPx + trackWidth, yLine),
            strokeWidth = strokePx,
            cap = StrokeCap.Round,
        )

        if (batteryFrac > 0.01f) {
            val endX = marginPx + trackWidth * batteryFrac
            val filamentAlpha = if (isDark) 0.46f else 0.52f
            val tipColor = when {
                telemetry.isCharging -> Color(0xFF34D399)
                lowBatteryEmber > 0.25f -> Color(0xFFF97316)
                else -> palette.primary
            }
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        palette.secondary.copy(alpha = filamentAlpha * 0.70f),
                        tipColor.copy(alpha = filamentAlpha),
                    ),
                    startX = marginPx,
                    endX = endX.coerceAtLeast(marginPx + 4f),
                ),
                start = Offset(marginPx, yLine),
                end = Offset(endX, yLine),
                strokeWidth = strokePx,
                cap = StrokeCap.Round,
            )
            val pulse = if (telemetry.isCharging) (0.72f + 0.28f * sin(phase * 2.8f)) else 1f
            drawCircle(
                color = tipColor.copy(alpha = (filamentAlpha + 0.18f) * pulse),
                radius = 2.8.dp.toPx(),
                center = Offset(endX, yLine),
            )
        }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal object Api33HorizonAgslHelper {
    @DoNotInline
    fun createShader(): Any? = runCatching { RuntimeShader(GEMINI_LIVING_HORIZON_AGSL) }.getOrNull()

    @DoNotInline
    fun configureBrush(
        shaderRef: Any,
        w: Float,
        h: Float,
        phase: Float,
        sunX: Float,
        sunY: Float,
        tiltX: Float,
        tiltY: Float,
        batteryFrac: Float,
        charging: Float,
        radioHarmony: Float,
        lowBatteryEmber: Float,
        isDark: Float,
        palette: CircadianAuroraPalette,
    ): Brush? = runCatching {
        val agslShader = shaderRef as? RuntimeShader ?: return null
        agslShader.setFloatUniform("uResolution", w, h)
        agslShader.setFloatUniform("uPhase", phase)
        agslShader.setFloatUniform("uSunPos", sunX, sunY)
        agslShader.setFloatUniform("uTiltOffset", tiltX, tiltY)
        agslShader.setFloatUniform("uBattery", batteryFrac)
        agslShader.setFloatUniform("uCharging", charging)
        agslShader.setFloatUniform("uRadioHarmony", radioHarmony)
        agslShader.setFloatUniform("uLowBattEmber", lowBatteryEmber)
        agslShader.setFloatUniform("uIsDark", isDark)

        agslShader.setFloatUniform("uBase", palette.base.red, palette.base.green, palette.base.blue, 1f)
        agslShader.setFloatUniform("uDeep", palette.deep.red, palette.deep.green, palette.deep.blue, 1f)
        agslShader.setFloatUniform("uPrimary", palette.primary.red, palette.primary.green, palette.primary.blue, 1f)
        agslShader.setFloatUniform("uSecondary", palette.secondary.red, palette.secondary.green, palette.secondary.blue, 1f)
        agslShader.setFloatUniform("uTertiary", palette.tertiary.red, palette.tertiary.green, palette.tertiary.blue, 1f)

        ShaderBrush(agslShader)
    }.getOrNull()
}
