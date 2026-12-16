package studio.alot.volna.launcher.core

import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowLayoutInfo
import kotlinx.serialization.Serializable

/**
 * Pure hardware hinge telemetry extracted from Jetpack WindowManager [WindowLayoutInfo].
 * Kept independent of Android Views so posture math is 100% deterministic and unit-testable.
 */
@Immutable
data class HardwareFoldSignal(
    val hasFold: Boolean = false,
    val isVerticalHinge: Boolean = true,
    val isHalfOpened: Boolean = false,
    val isSeparating: Boolean = false,
    val hingeLeftPx: Int = 0,
    val hingeTopPx: Int = 0,
    val hingeRightPx: Int = 0,
    val hingeBottomPx: Int = 0,
) {
    companion object {
        val NONE = HardwareFoldSignal()

        fun fromWindowLayoutInfo(info: WindowLayoutInfo): HardwareFoldSignal {
            val fold = info.displayFeatures.filterIsInstance<FoldingFeature>().firstOrNull()
                ?: return NONE
            val bounds = fold.bounds
            return HardwareFoldSignal(
                hasFold = true,
                isVerticalHinge = fold.orientation == FoldingFeature.Orientation.VERTICAL,
                isHalfOpened = fold.state == FoldingFeature.State.HALF_OPENED,
                isSeparating = fold.isSeparating,
                hingeLeftPx = bounds.left,
                hingeTopPx = bounds.top,
                hingeRightPx = bounds.right,
                hingeBottomPx = bounds.bottom,
            )
        }
    }
}

enum class VolnaPostureKind {
    /** Classic single-handed smartphone or Foldable outer Cover Screen. */
    COMPACT_PORTRAIT,

    /** Smartphone or Cover Screen rotated horizontally (`height < 480dp`, `width >= 520dp`). */
    COMPACT_LANDSCAPE,

    /** Half-folded horizontal crease (`HALF_OPENED` + `HORIZONTAL`): top glanceable canopy + bottom trackpad deck. */
    TABLETOP_FLEX,

    /** Unfolded book-style Foldable (`600..959dp` with `height >= 480dp` or vertical separating hinge): Hinge-safe Dual-Wing Cockpit. */
    BOOK_DUAL_WING,

    /** Large Tablet or Desktop DeX window (`width >= 960dp`, `height >= 480dp`): Centered Studio Dual-Wing + Taskbar Dock. */
    TABLET_STUDIO,
}

@Immutable
@Serializable
data class FoldAppPairSpec(
    val id: String,
    val leftPackage: String,
    val rightPackage: String,
)

@Immutable
@Serializable
data class FoldableContinuumSettings(
    /** `"auto"` = Hinge-safe Dual-Wing Cockpit on Fold/Tablet; `"centered"` = Centered single stream. */
    val largeScreenLayout: String = "auto",
    /** Columns of favorite app pills on the Action Wing when unfolded / on tablet (`1..3`). */
    val largeScreenFavColumns: Int = 2,
    /** Shows a persistent floating Specular Glass multitasking taskbar dock on large displays. */
    val showTabletTaskbarDock: Boolean = true,
    /** Swaps Context Wing (Clock & Widgets) and Action Wing (Apps) on Dual-Wing displays. */
    val swapWings: Boolean = false,
    /** `"spread"` = 2-Page Book Spread (`4× | hinge | 4×`) on Glass Fold; `"unified"` = Unified panoramic `6×` grid. */
    val glassFoldSpreadMode: String = "spread",
    /** User-saved 1-tap Split-Screen App Pairs shown in the Foldable Taskbar Dock & Tabletop Flex Deck. */
    val appPairs: List<FoldAppPairSpec> = emptyList(),
)

@Immutable
data class VolnaWindowPosture(
    val kind: VolnaPostureKind = VolnaPostureKind.COMPACT_PORTRAIT,
    val widthDp: Int = 360,
    val heightDp: Int = 800,
    /** Hinge start coordinate in `dp` (X for vertical book fold, Y for horizontal tabletop fold). */
    val hingeStartDp: Int? = null,
    /** Hinge end coordinate in `dp` (X for vertical book fold, Y for horizontal tabletop fold). */
    val hingeEndDp: Int? = null,
) {
    val isLargeScreen: Boolean
        get() = kind == VolnaPostureKind.BOOK_DUAL_WING ||
            kind == VolnaPostureKind.TABLET_STUDIO ||
            kind == VolnaPostureKind.TABLETOP_FLEX

    val isDualWingCandidate: Boolean
        get() = kind == VolnaPostureKind.BOOK_DUAL_WING ||
            kind == VolnaPostureKind.TABLET_STUDIO ||
            kind == VolnaPostureKind.COMPACT_LANDSCAPE

    val isDualPaneSettings: Boolean
        get() = widthDp >= 700 && heightDp >= 480

    val isFloatingCommandSearch: Boolean
        get() = widthDp >= 600 && heightDp >= 480

    val supportsSplitScreen: Boolean
        get() = minOf(widthDp, heightDp) >= 480 && widthDp >= 600

    val protocolId: String
        get() = when (kind) {
            VolnaPostureKind.COMPACT_PORTRAIT -> "compact"
            VolnaPostureKind.COMPACT_LANDSCAPE -> "landscape"
            VolnaPostureKind.BOOK_DUAL_WING -> "book_unfolded"
            VolnaPostureKind.TABLETOP_FLEX -> "tabletop_flex"
            VolnaPostureKind.TABLET_STUDIO -> "tablet_studio"
        }

    fun recommendedGridColumns(baseColumns: Int): Int = when (kind) {
        VolnaPostureKind.COMPACT_PORTRAIT -> baseColumns
        VolnaPostureKind.COMPACT_LANDSCAPE -> (baseColumns + 2).coerceIn(5, 7)
        VolnaPostureKind.TABLETOP_FLEX -> (baseColumns + 1).coerceIn(4, 6)
        VolnaPostureKind.BOOK_DUAL_WING -> (baseColumns + 2).coerceIn(5, 7)
        VolnaPostureKind.TABLET_STUDIO -> (baseColumns + 3).coerceIn(6, 8)
    }

    /**
     * Computes `(leftWingWeight, centerGutterDp, rightWingWeight)` so zero text or interactive cards
     * ever cross a physical vertical hinge crease!
     */
    fun computeDualWingSplit(contextOnLeft: Boolean): Triple<Float, Int, Float> {
        val totalW = widthDp.coerceAtLeast(320).toFloat()
        val hStart = hingeStartDp
        val hEnd = hingeEndDp
        if (hStart != null && hEnd != null && hStart in (widthDp / 4)..(widthDp * 3 / 4)) {
            val physicalHingeW = (hEnd - hStart).coerceAtLeast(0)
            val safeGutter = (physicalHingeW + 24).coerceIn(24, 64)
            val leftW = hStart.toFloat().coerceAtLeast(120f)
            val rightW = (totalW - hEnd).coerceAtLeast(120f)
            val sum = leftW + rightW
            return Triple(leftW / sum, safeGutter, rightW / sum)
        }
        val gutter = if (kind == VolnaPostureKind.TABLET_STUDIO) 28 else 22
        return if (contextOnLeft) {
            Triple(0.46f, gutter, 0.54f)
        } else {
            Triple(0.54f, gutter, 0.46f)
        }
    }

    val isBookSpreadEligible: Boolean
        get() = kind == VolnaPostureKind.BOOK_DUAL_WING || kind == VolnaPostureKind.TABLET_STUDIO

    /**
     * Symmetric `(leftWeight, centerGutterDp, rightWeight)` for Glass 2-Page Book Spread (`Page 2k | Hinge | Page 2k+1`).
     */
    fun computeSymmetricBookSpreadSplit(): Triple<Float, Int, Float> {
        val totalW = widthDp.coerceAtLeast(320).toFloat()
        val hStart = hingeStartDp
        val hEnd = hingeEndDp
        if (hStart != null && hEnd != null && hStart in (widthDp / 4)..(widthDp * 3 / 4)) {
            val physicalHingeW = (hEnd - hStart).coerceAtLeast(0)
            val safeGutter = (physicalHingeW + 20).coerceIn(20, 56)
            val leftW = hStart.toFloat().coerceAtLeast(120f)
            val rightW = (totalW - hEnd).coerceAtLeast(120f)
            val sum = leftW + rightW
            return Triple(leftW / sum, safeGutter, rightW / sum)
        }
        val gutter = if (kind == VolnaPostureKind.TABLET_STUDIO) 26 else 20
        return Triple(0.50f, gutter, 0.50f)
    }
}

val LocalVolnaPosture = compositionLocalOf { VolnaWindowPosture() }

object VolnaSpatialContinuum {

    /**
     * Pure 0-allocation classifier resolving [VolnaWindowPosture] from live window `dp` metrics,
     * density scale, and Jetpack WindowManager [HardwareFoldSignal].
     */
    fun resolvePosture(
        widthDp: Int,
        heightDp: Int,
        density: Float,
        foldSignal: HardwareFoldSignal = HardwareFoldSignal.NONE,
    ): VolnaWindowPosture {
        val safeW = widthDp.coerceAtLeast(240)
        val safeH = heightDp.coerceAtLeast(240)
        val safeDensity = density.takeIf { it > 0.1f } ?: 1f

        if (foldSignal.hasFold) {
            if (!foldSignal.isVerticalHinge && (foldSignal.isHalfOpened || foldSignal.isSeparating)) {
                val topDp = (foldSignal.hingeTopPx / safeDensity).toInt()
                val bottomDp = (foldSignal.hingeBottomPx / safeDensity).toInt()
                if (topDp in (safeH / 5)..(safeH * 4 / 5)) {
                    return VolnaWindowPosture(
                        kind = VolnaPostureKind.TABLETOP_FLEX,
                        widthDp = safeW,
                        heightDp = safeH,
                        hingeStartDp = topDp,
                        hingeEndDp = bottomDp.coerceAtLeast(topDp),
                    )
                }
            }

            if (foldSignal.isVerticalHinge && (foldSignal.isHalfOpened || foldSignal.isSeparating || safeW >= 580)) {
                val leftDp = (foldSignal.hingeLeftPx / safeDensity).toInt()
                val rightDp = (foldSignal.hingeRightPx / safeDensity).toInt()
                val validCrease = leftDp in (safeW / 4)..(safeW * 3 / 4)
                return VolnaWindowPosture(
                    kind = if (safeW >= 960 && !validCrease) VolnaPostureKind.TABLET_STUDIO else VolnaPostureKind.BOOK_DUAL_WING,
                    widthDp = safeW,
                    heightDp = safeH,
                    hingeStartDp = if (validCrease) leftDp else null,
                    hingeEndDp = if (validCrease) rightDp.coerceAtLeast(leftDp) else null,
                )
            }
        }

        // Check compact-height rotated smartphones BEFORE large-screen width buckets!
        return when {
            safeH < 480 && safeW >= 520 -> VolnaWindowPosture(
                kind = VolnaPostureKind.COMPACT_LANDSCAPE,
                widthDp = safeW,
                heightDp = safeH,
            )
            safeW >= 960 -> VolnaWindowPosture(
                kind = VolnaPostureKind.TABLET_STUDIO,
                widthDp = safeW,
                heightDp = safeH,
            )
            safeW >= 600 -> VolnaWindowPosture(
                kind = VolnaPostureKind.BOOK_DUAL_WING,
                widthDp = safeW,
                heightDp = safeH,
            )
            else -> VolnaWindowPosture(
                kind = VolnaPostureKind.COMPACT_PORTRAIT,
                widthDp = safeW,
                heightDp = safeH,
            )
        }
    }

    /**
     * Launches an app adjacent in Android multi-window Split-Screen on Foldables & Tablets.
     */
    fun openAppInSplitScreen(context: Context, app: AppEntry, preferRightHalf: Boolean? = null) {
        HapticsEngine.stage1Snap(context)
        val splitFlags = Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or
            Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_MULTIPLE_TASK
        val launched = runCatching {
            val base = context.packageManager.getLaunchIntentForPackage(app.packageName)
                ?: Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(app.info.componentName)
            base.addFlags(splitFlags)
            val opts = if (preferRightHalf != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                val dm = context.resources.displayMetrics
                val midX = dm.widthPixels / 2
                val bounds = if (preferRightHalf) {
                    Rect(midX, 0, dm.widthPixels, dm.heightPixels)
                } else {
                    Rect(0, 0, midX, dm.heightPixels)
                }
                ActivityOptions.makeBasic().setLaunchBounds(bounds).toBundle()
            } else {
                null
            }
            context.startActivity(base, opts)
            OpenGate.onOpen(app)
            true
        }.getOrDefault(false)
        if (!launched) {
            openApp(context, app, now = true)
        }
    }

    /**
     * Launches two apps side-by-side (`leftApp | rightApp`) on Foldables & Tablets.
     * Uses main-looper delayed handoff so Launcher lifecycle pause after `leftApp` never cancels `rightApp`.
     */
    fun openAppPairInSplitScreen(context: Context, leftApp: AppEntry, rightApp: AppEntry) {
        val appCtx = context.applicationContext
        HapticsEngine.stage1Snap(context)
        val launchedLeft = runCatching {
            val firstIntent = context.packageManager.getLaunchIntentForPackage(leftApp.packageName)
                ?: Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(leftApp.info.componentName)
            firstIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(firstIntent)
            OpenGate.onOpen(leftApp)
            true
        }.getOrDefault(false)
        if (!launchedLeft) {
            openApp(context, leftApp, now = true)
        }
        if (leftApp.packageName == rightApp.packageName) {
            Handler(Looper.getMainLooper()).postDelayed({
                openAppInSplitScreen(appCtx, rightApp, preferRightHalf = true)
            }, 190L)
        } else {
            Handler(Looper.getMainLooper()).postDelayed({
                openAppInSplitScreen(appCtx, rightApp, preferRightHalf = true)
            }, 175L)
        }
    }
}
