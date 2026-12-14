package studio.alot.volna.launcher.core

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.drawable.Drawable
import android.util.Log
import android.util.LruCache
import android.util.Xml
import androidx.core.graphics.drawable.toBitmap
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import kotlin.math.abs

/**
 * Third-Party Icon Pack Engine (`appfilter.xml` from `res/xml` & `assets/`, dynamic `<calendar>`
 * day-of-month drawables, `<iconback>` / `<iconmask>` / `<iconupon>` / `<scale>` off-main-thread
 * bitmap masking, per-app drawable overrides, and LruCache + PNG disk cache for locked 120Hz scrolling).
 */
class ParsedIconPack internal constructor(
    val packageName: String,
    val res: Resources,
    val componentDrawables: Map<String, String>,
    val calendarPrefixes: Map<String, String>,
    val iconBacks: List<String>,
    val iconMask: String?,
    val iconUpon: String?,
    val scaleFactor: Float,
) {
    val allDrawableNames: List<String> by lazy {
        (componentDrawables.values + iconBacks).distinct().sorted()
    }

    @SuppressLint("DiscouragedApi")
    fun loadDrawableByName(name: String): Drawable? {
        if (name.isEmpty()) return null
        val id = res.getIdentifier(name, "drawable", packageName).takeIf { it != 0 }
            ?: res.getIdentifier(name, "mipmap", packageName).takeIf { it != 0 }
            ?: return null
        return runCatching { res.getDrawable(id, null) }.getOrNull()
    }

    fun resolveIconBitmap(
        app: AppEntry,
        baseBitmapProvider: () -> Bitmap,
        sizePx: Int,
        dayOfMonth: Int = LocalDate.now().dayOfMonth,
    ): Bitmap? {
        val comp = app.info.componentName.flattenToString()

        // 1. Dynamic calendar prefix (`<calendar component="..." prefix="calendar_" />`)
        calendarPrefixes[comp]?.let { prefix ->
            loadDrawableByName("$prefix$dayOfMonth")?.let { calDrawable ->
                return calDrawable.toBitmap(sizePx, sizePx)
            }
        }

        // 2. Direct component mapping (`<item component="..." drawable="..." />`)
        componentDrawables[comp]?.let { drawableName ->
            loadDrawableByName(drawableName)?.let { directDrawable ->
                return directDrawable.toBitmap(sizePx, sizePx)
            }
        }

        // 3. Fallback iconback / iconmask / iconupon masking for unthemed apps
        if (iconBacks.isEmpty() && iconMask == null && iconUpon == null) return null
        val backName = if (iconBacks.isNotEmpty()) {
            iconBacks[abs(app.packageName.hashCode()) % iconBacks.size]
        } else {
            null
        }
        val backBmp = backName?.let { loadDrawableByName(it)?.toBitmap(sizePx, sizePx) }
        val maskBmp = iconMask?.let { loadDrawableByName(it)?.toBitmap(sizePx, sizePx) }
        val uponBmp = iconUpon?.let { loadDrawableByName(it)?.toBitmap(sizePx, sizePx) }

        return composeMaskedIcon(
            rawAppIcon = baseBitmapProvider(),
            sizePx = sizePx,
            scale = scaleFactor.coerceIn(0.5f, 1.15f),
            iconBack = backBmp,
            iconMask = maskBmp,
            iconUpon = uponBmp,
        )
    }
}

object IconPackManager {
    private val packCache = LruCache<String, ParsedIconPack>(4)

    fun clearCache(context: Context? = null) {
        packCache.evictAll()
        context?.let { ctx ->
            runCatching { File(ctx.cacheDir, DISK_CACHE_DIR).deleteRecursively() }
        }
    }

    @Synchronized
    fun loadPack(context: Context, packageName: String): ParsedIconPack? {
        if (packageName.isBlank()) return null
        packCache.get(packageName)?.let { return it }
        return try {
            val res = context.packageManager.getResourcesForApplication(packageName)
            val parsed = parseAppFilterResources(res, packageName)
            packCache.put(packageName, parsed)
            parsed
        } catch (_: PackageManager.NameNotFoundException) {
            null
        } catch (e: Exception) {
            Log.w("IconPackManager", "Failed to read icon pack $packageName", e)
            null
        }
    }

    /** Loads a user-picked per-app icon override (`packPackage` + `drawableName`). */
    fun loadOverrideBitmap(context: Context, spec: IconOverrideSpec, sizePx: Int): Bitmap? {
        val pack = loadPack(context, spec.packPackage) ?: return null
        return pack.loadDrawableByName(spec.drawableName)?.toBitmap(sizePx, sizePx)
    }

    /** Disk cache lookup + write for masked/themed icons so cold starts scroll at 120fps. */
    fun readOrBuildDiskCached(context: Context, cacheKey: String, build: () -> Bitmap): Bitmap {
        val dir = File(context.cacheDir, DISK_CACHE_DIR).apply { mkdirs() }
        val safeFile = File(dir, "${cacheKey.hashCode().toUInt().toString(16)}_${cacheKey.length}.png")
        if (safeFile.exists() && safeFile.length() > 0L) {
            BitmapFactory.decodeFile(safeFile.absolutePath)?.let { return it }
        }
        val built = build()
        runCatching {
            FileOutputStream(safeFile).use { out ->
                built.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        }
        return built
    }

    @SuppressLint("DiscouragedApi")
    private fun parseAppFilterResources(res: Resources, packageName: String): ParsedIconPack {
        val xmlId = res.getIdentifier("appfilter", "xml", packageName)
        val parser: XmlPullParser = if (xmlId != 0) {
            res.getXml(xmlId)
        } else {
            Xml.newPullParser().apply { setInput(res.assets.open("appfilter.xml"), null) }
        }
        return parseAppFilterXml(parser, res, packageName)
    }

    internal fun parseAppFilterXml(
        parser: XmlPullParser,
        res: Resources,
        packageName: String,
    ): ParsedIconPack {
        val items = LinkedHashMap<String, String>()
        val calendars = LinkedHashMap<String, String>()
        val backs = ArrayList<String>()
        var mask: String? = null
        var upon: String? = null
        var scale = 0.82f

        while (parser.next() != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType != XmlPullParser.START_TAG) continue
            when (parser.name) {
                "item" -> {
                    val comp = IconPack.componentKey(parser.getAttributeValue(null, "component") ?: continue) ?: continue
                    val drawable = parser.getAttributeValue(null, "drawable")?.trim()?.takeIf { it.isNotEmpty() } ?: continue
                    items.putIfAbsent(comp, drawable)
                }
                "calendar" -> {
                    val comp = IconPack.componentKey(parser.getAttributeValue(null, "component") ?: continue) ?: continue
                    val prefix = parser.getAttributeValue(null, "prefix")?.trim()?.takeIf { it.isNotEmpty() } ?: continue
                    calendars.putIfAbsent(comp, prefix)
                }
                "iconback" -> {
                    for (i in 0 until parser.attributeCount) {
                        val v = parser.getAttributeValue(i)?.trim()
                        if (!v.isNullOrEmpty()) backs.add(v)
                    }
                }
                "iconmask" -> {
                    if (mask == null && parser.attributeCount > 0) {
                        mask = parser.getAttributeValue(0)?.trim()?.takeIf { it.isNotEmpty() }
                    }
                }
                "iconupon" -> {
                    if (upon == null && parser.attributeCount > 0) {
                        upon = parser.getAttributeValue(0)?.trim()?.takeIf { it.isNotEmpty() }
                    }
                }
                "scale" -> {
                    parser.getAttributeValue(null, "factor")?.toFloatOrNull()?.let { scale = it }
                }
            }
        }
        return ParsedIconPack(
            packageName = packageName,
            res = res,
            componentDrawables = items,
            calendarPrefixes = calendars,
            iconBacks = backs,
            iconMask = mask,
            iconUpon = upon,
            scaleFactor = scale,
        )
    }

    private const val DISK_CACHE_DIR = "wave_icons_v1"
}

internal fun composeMaskedIcon(
    rawAppIcon: Bitmap,
    sizePx: Int,
    scale: Float,
    iconBack: Bitmap?,
    iconMask: Bitmap?,
    iconUpon: Bitmap?,
): Bitmap {
    val result = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(result)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    iconBack?.let { canvas.drawBitmap(it, 0f, 0f, paint) }

    val layer = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val layerCanvas = Canvas(layer)
    val scaledSize = (sizePx * scale).toInt().coerceIn(1, sizePx)
    val pad = (sizePx - scaledSize) / 2f
    val scaledIcon = Bitmap.createScaledBitmap(rawAppIcon, scaledSize, scaledSize, true)
    layerCanvas.drawBitmap(scaledIcon, pad, pad, paint)

    if (iconMask != null) {
        val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
        }
        layerCanvas.drawBitmap(iconMask, 0f, 0f, maskPaint)
    }

    canvas.drawBitmap(layer, 0f, 0f, paint)
    iconUpon?.let { canvas.drawBitmap(it, 0f, 0f, paint) }
    return result
}
