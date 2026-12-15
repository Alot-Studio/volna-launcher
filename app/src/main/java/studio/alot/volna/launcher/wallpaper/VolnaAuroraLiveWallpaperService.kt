package studio.alot.volna.launcher.wallpaper

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.BatteryManager
import android.os.Build
import android.os.UserManager
import android.service.wallpaper.WallpaperService
import android.view.Choreographer
import android.view.SurfaceHolder
import android.widget.Toast
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import studio.alot.volna.launcher.R
import studio.alot.volna.launcher.core.HapticsEngine
import studio.alot.volna.launcher.core.LiveConfig
import studio.alot.volna.launcher.core.PhoneSettings
import studio.alot.volna.launcher.core.ThemeConfig
import studio.alot.volna.launcher.theme.GEMINI_LIVING_HORIZON_AGSL
import studio.alot.volna.launcher.theme.GeminiLivingHorizon
import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.sin

/**
 * System-level `WallpaperService` exporting Volna's Circadian "Gemini Living Horizon" Aurora
 * (or the user's chosen Fixed Designer Studio Color) directly to Android's **Lock Screen**
 * and **Multitasking (Recents)** compositor.
 */
class VolnaAuroraLiveWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = AuroraEngine()

    private inner class AuroraEngine : Engine(), Choreographer.FrameCallback {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val pearlPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val agslShader: RuntimeShader? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(GEMINI_LIVING_HORIZON_AGSL) }.getOrNull()
        } else {
            null
        }

        private var surfaceReady = false
        private var engineVisible = false
        private var frameScheduled = false
        private var surfaceWidth = 1
        private var surfaceHeight = 1
        private var xOffsetNorm = 0.5f

        private var phase = 0.8f
        private var lastFrameNs = 0L
        private var lastTelemetryCheckMs = 0L
        private var lastConfigCheckMs = 0L
        private var cachedBatteryPct = 85
        private var cachedIsCharging = false
        private var cachedThemeConfig = ThemeConfig(mode = "auto", background = "aurora")

        override fun onSurfaceCreated(holder: SurfaceHolder) {
            super.onSurfaceCreated(holder)
            surfaceReady = true
            if (!isPreview) {
                writeDevicePreferredFlag(applicationContext, true)
            }
            refreshThemeConfigIfNeeded(force = true)
            syncLoopState()
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            surfaceWidth = width.coerceAtLeast(1)
            surfaceHeight = height.coerceAtLeast(1)
            surfaceReady = true
            refreshThemeConfigIfNeeded(force = true)
            drawAuroraFrame(System.nanoTime())
            syncLoopState()
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            surfaceReady = false
            stopFrameLoop()
            super.onSurfaceDestroyed(holder)
        }

        override fun onVisibilityChanged(visible: Boolean) {
            engineVisible = visible
            if (visible) {
                if (!isPreview) {
                    writeDevicePreferredFlag(applicationContext, true)
                }
                lastFrameNs = 0L
                refreshBatteryTelemetryIfNeeded(force = true)
                refreshThemeConfigIfNeeded(force = true)
                drawAuroraFrame(System.nanoTime())
            }
            syncLoopState()
        }

        override fun onOffsetsChanged(
            xOffset: Float,
            yOffset: Float,
            xOffsetStep: Float,
            yOffsetStep: Float,
            xPixelOffset: Int,
            yPixelOffset: Int,
        ) {
            xOffsetNorm = xOffset.coerceIn(0f, 1f)
            if (isFixedColorMode() && engineVisible && surfaceReady) {
                drawAuroraFrame(System.nanoTime())
            }
        }

        override fun onDestroy() {
            stopFrameLoop()
            super.onDestroy()
        }

        private fun isFixedColorMode(): Boolean =
            cachedThemeConfig.background.startsWith("#") && cachedThemeConfig.background.length == 7

        private fun syncLoopState() {
            if (engineVisible && surfaceReady && !isFixedColorMode()) {
                if (!frameScheduled) {
                    frameScheduled = true
                    Choreographer.getInstance().postFrameCallback(this)
                }
            } else {
                stopFrameLoop()
            }
        }

        private fun stopFrameLoop() {
            if (frameScheduled) {
                frameScheduled = false
                Choreographer.getInstance().removeFrameCallback(this)
            }
            lastFrameNs = 0L
        }

        override fun doFrame(frameTimeNanos: Long) {
            frameScheduled = false
            if (!engineVisible || !surfaceReady) return
            drawAuroraFrame(frameTimeNanos)
            if (engineVisible && surfaceReady && !isFixedColorMode()) {
                frameScheduled = true
                Choreographer.getInstance().postFrameCallback(this)
            }
        }

        private fun refreshThemeConfigIfNeeded(force: Boolean = false) {
            val nowMs = System.currentTimeMillis()
            if (!force && nowMs - lastConfigCheckMs < 5_000L) return
            lastConfigCheckMs = nowMs
            runCatching {
                val unlocked = isCredentialStorageUnlocked(applicationContext)
                val raw = (if (unlocked) LiveConfig.read(applicationContext) else null)
                    ?: applicationContext.assets.open("launcher.json").bufferedReader().use { it.readText() }
                val packaged = Json.parseToJsonElement(raw).jsonObject
                val effective = if (unlocked) {
                    PhoneSettings.apply(packaged, PhoneSettings.current(packaged, PhoneSettings.load(applicationContext)))
                } else {
                    packaged
                }
                val themeObj = effective["theme"]?.jsonObject
                val mode = (themeObj?.get("mode") as? JsonPrimitive)?.content ?: "auto"
                val bg = (themeObj?.get("background") as? JsonPrimitive)?.content ?: "aurora"
                cachedThemeConfig = ThemeConfig(mode = mode, background = bg)
            }
        }

        private fun refreshBatteryTelemetryIfNeeded(force: Boolean = false) {
            val nowMs = System.currentTimeMillis()
            if (!force && nowMs - lastTelemetryCheckMs < 15_000L) return
            lastTelemetryCheckMs = nowMs
            runCatching {
                val sticky = applicationContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                if (sticky != null) {
                    val level = sticky.getIntExtra(BatteryManager.EXTRA_LEVEL, 85)
                    val scale = sticky.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                    cachedBatteryPct = ((level * 100f) / scale).toInt().coerceIn(0, 100)
                    val status = sticky.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                    val plugged = sticky.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
                    cachedIsCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                        status == BatteryManager.BATTERY_STATUS_FULL ||
                        plugged != 0
                }
            }
        }

        private fun drawAuroraFrame(nowNanos: Long) {
            val holder = surfaceHolder ?: return
            if (lastFrameNs != 0L) {
                val dtSec = ((nowNanos - lastFrameNs) / 1_000_000_000f).coerceIn(0f, 0.06f)
                phase = (phase + dtSec * 0.34f) % 628.3185f
            }
            lastFrameNs = nowNanos
            refreshBatteryTelemetryIfNeeded()
            refreshThemeConfigIfNeeded()

            var canvas: Canvas? = null
            var usedHardware = false
            try {
                canvas = runCatching {
                    val hw = holder.lockHardwareCanvas()
                    if (hw != null) usedHardware = true
                    hw
                }.getOrNull() ?: holder.lockCanvas()

                val c = canvas ?: return
                val w = c.width.toFloat().coerceAtLeast(1f)
                val h = c.height.toFloat().coerceAtLeast(1f)

                if (isFixedColorMode()) {
                    val baseCol = runCatching {
                        Color(0xFF000000 or cachedThemeConfig.background.removePrefix("#").toLong(16))
                    }.getOrDefault(Color(0xFF0B132B))
                    val stops = GeminiLivingHorizon.computeFixedDesignerStops(baseCol)
                    if (stops.isPureOled) {
                        paint.shader = null
                        paint.color = android.graphics.Color.BLACK
                        c.drawRect(0f, 0f, w, h, paint)
                    } else {
                        paint.shader = LinearGradient(
                            w * 0.15f,
                            0f,
                            w * 0.85f,
                            h,
                            intArrayOf(stops.zenith.toArgb(), stops.base.toArgb(), stops.deep.toArgb()),
                            floatArrayOf(0f, 0.52f, 1f),
                            Shader.TileMode.CLAMP,
                        )
                        c.drawRect(0f, 0f, w, h, paint)
                        val maxDim = maxOf(w, h)
                        drawRadialSilk(
                            c = c,
                            cx = w * 0.78f,
                            cy = h * 0.18f,
                            radius = maxDim * 0.72f,
                            colorArgb = stops.sheen.copy(alpha = 0.24f).toArgb(),
                        )
                    }
                    return
                }

                val time = LocalTime.now()
                val sysDark = GeminiLivingHorizon.resolveLiveSystemDark(applicationContext)
                val effectiveTheme = if (cachedThemeConfig.background == "wallpaper") {
                    cachedThemeConfig.copy(background = "aurora")
                } else {
                    cachedThemeConfig
                }
                val isDark = GeminiLivingHorizon.resolveEffectiveDarkMode(effectiveTheme, sysDark, time)
                val palette = GeminiLivingHorizon.samplePalette(time, isDark)
                val (sunX, sunY) = GeminiLivingHorizon.celestialFocus(time)
                val battFrac = (cachedBatteryPct.coerceIn(0, 100)) / 100f
                val lowEmber = GeminiLivingHorizon.computeLowBatteryEmberStrength(cachedBatteryPct, cachedIsCharging)
                val tiltX = (xOffsetNorm - 0.5f) * 1.6f
                val tiltY = 0.18f

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && agslShader != null && usedHardware) {
                    agslShader.setFloatUniform("uResolution", w, h)
                    agslShader.setFloatUniform("uPhase", phase)
                    agslShader.setFloatUniform("uSunPos", sunX, sunY)
                    agslShader.setFloatUniform("uTiltOffset", tiltX, tiltY)
                    agslShader.setFloatUniform("uBattery", battFrac)
                    agslShader.setFloatUniform("uCharging", if (cachedIsCharging) 1f else 0f)
                    agslShader.setFloatUniform("uRadioHarmony", 0.78f)
                    agslShader.setFloatUniform("uLowBattEmber", lowEmber)
                    agslShader.setFloatUniform("uIsDark", if (isDark) 1f else 0f)

                    agslShader.setFloatUniform("uBase", palette.base.red, palette.base.green, palette.base.blue, 1f)
                    agslShader.setFloatUniform("uDeep", palette.deep.red, palette.deep.green, palette.deep.blue, 1f)
                    agslShader.setFloatUniform("uPrimary", palette.primary.red, palette.primary.green, palette.primary.blue, 1f)
                    agslShader.setFloatUniform("uSecondary", palette.secondary.red, palette.secondary.green, palette.secondary.blue, 1f)
                    agslShader.setFloatUniform("uTertiary", palette.tertiary.red, palette.tertiary.green, palette.tertiary.blue, 1f)

                    paint.shader = agslShader
                    c.drawRect(0f, 0f, w, h, paint)
                } else {
                    paint.shader = LinearGradient(
                        0f,
                        0f,
                        0f,
                        h,
                        palette.base.toArgb(),
                        palette.deep.toArgb(),
                        Shader.TileMode.CLAMP,
                    )
                    c.drawRect(0f, 0f, w, h, paint)

                    val alphaScale = if (isDark) 0.32f else 0.30f
                    val maxDim = maxOf(w, h)
                    drawRadialSilk(
                        c = c,
                        cx = w * (sunX + sin(phase * 0.45f) * 0.12f + tiltX * 0.04f),
                        cy = h * (sunY + cosApprox(phase * 0.36f) * 0.08f),
                        radius = maxDim * 0.70f,
                        colorArgb = palette.primary.copy(alpha = alphaScale).toArgb(),
                    )
                    val lowerCol = if (lowEmber > 0.25f) Color(0xFFEA580C) else palette.secondary
                    drawRadialSilk(
                        c = c,
                        cx = w * (0.28f + cosApprox(phase * 0.32f) * 0.14f),
                        cy = h * (0.88f - 0.24f * battFrac + sin(phase * 0.40f) * 0.05f),
                        radius = maxDim * 0.65f,
                        colorArgb = lowerCol.copy(alpha = alphaScale * 0.94f).toArgb(),
                    )
                    drawRadialSilk(
                        c = c,
                        cx = w * (0.76f + sin(phase * 0.28f) * 0.10f),
                        cy = h * 0.50f,
                        radius = maxDim * 0.58f,
                        colorArgb = palette.tertiary.copy(alpha = alphaScale * 0.84f).toArgb(),
                    )
                }

                if (cachedIsCharging) {
                    val density = applicationContext.resources.displayMetrics.density
                    for (i in 0 until 7) {
                        val seed = i * 0.142f
                        val progress = ((phase * 0.17f + seed) % 1.0f)
                        val px = w * (0.12f + 0.76f * ((i * 0.37f + 0.19f) % 1.0f) + sin(phase * 0.7f + i) * 0.025f)
                        val py = h * (0.98f - progress * 0.38f)
                        val fade = sin(progress * PI.toFloat()).coerceIn(0f, 1f)
                        val col = if (i % 2 == 0) Color(0xFF34D399) else palette.primary
                        pearlPaint.color = col.copy(alpha = (if (isDark) 0.20f else 0.22f) * fade).toArgb()
                        c.drawCircle(px, py, (2.4f + (i % 3) * 1.2f) * density, pearlPaint)
                    }
                }
            } catch (_: Exception) {
                // Surface invalidated mid-frame; safe to ignore
            } finally {
                if (canvas != null) {
                    runCatching { holder.unlockCanvasAndPost(canvas) }
                }
            }
        }

        private fun cosApprox(x: Float): Float = kotlin.math.cos(x.toDouble()).toFloat()

        private fun drawRadialSilk(c: Canvas, cx: Float, cy: Float, radius: Float, colorArgb: Int) {
            paint.shader = RadialGradient(
                cx,
                cy,
                radius.coerceAtLeast(10f),
                colorArgb,
                0x00000000,
                Shader.TileMode.CLAMP,
            )
            c.drawRect(0f, 0f, c.width.toFloat(), c.height.toFloat(), paint)
        }
    }

    companion object {
        private const val DEVICE_PREFS_NAME = "volna_system_wallpaper_prefs"
        private const val KEY_PREFERRED = "volna_system_wallpaper_preferred"

        fun isCredentialStorageUnlocked(context: Context): Boolean = runCatching {
            context.getSystemService(UserManager::class.java)?.isUserUnlocked ?: true
        }.getOrDefault(true)

        private fun deviceSafeContext(context: Context): Context =
            runCatching { context.applicationContext.createDeviceProtectedStorageContext() }
                .getOrDefault(context.applicationContext)

        fun readDevicePreferredFlag(context: Context): Boolean = runCatching {
            deviceSafeContext(context)
                .getSharedPreferences(DEVICE_PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_PREFERRED, false)
        }.getOrDefault(false)

        fun writeDevicePreferredFlag(context: Context, preferred: Boolean) {
            runCatching {
                deviceSafeContext(context)
                    .getSharedPreferences(DEVICE_PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putBoolean(KEY_PREFERRED, preferred)
                    .apply()
            }
        }

        /**
         * Pure decision predicate for showing the 1-tap Home Screen restore banner after an APK update
         * (when OEM WallpaperManagerService resets third-party live wallpapers on PACKAGE_REPLACED).
         */
        fun shouldShowSystemWallpaperRestoreBanner(
            onboardingCompleted: Boolean,
            preferred: Boolean,
            isActiveSystemWallpaper: Boolean,
            themeBackground: String,
        ): Boolean {
            if (!onboardingCompleted) return false
            if (!preferred) return false
            if (isActiveSystemWallpaper) return false
            if (themeBackground.equals("wallpaper", ignoreCase = true)) return false
            return true
        }

        fun isActiveSystemWallpaper(context: Context): Boolean = runCatching {
            val info = WallpaperManager.getInstance(context).wallpaperInfo ?: return false
            info.packageName == context.packageName &&
                info.serviceName == VolnaAuroraLiveWallpaperService::class.java.name
        }.getOrDefault(false)

        fun launchApplySystemWallpaper(context: Context) {
            HapticsEngine.stage1Snap(context)
            val component = ComponentName(context, VolnaAuroraLiveWallpaperService::class.java)
            val direct = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
                .putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, component)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(direct) }.isSuccess) return

            val chooser = Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(chooser) }.isSuccess) return

            val fallback = Intent(Intent.ACTION_SET_WALLPAPER).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(Intent.createChooser(fallback, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                .onFailure { Toast.makeText(context, R.string.not_available, Toast.LENGTH_SHORT).show() }
        }
    }
}
