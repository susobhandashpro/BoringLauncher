package com.susobhandash.boringlauncher.data.icons

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.content.res.Resources
import android.content.res.XmlResourceParser
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.core.graphics.ColorUtils
import org.xmlpull.v1.XmlPullParser
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

data class IconPackInfo(
    val packageName: String,
    val label: String
)

/**
 * Discovers installed 3rd-party Android icon packs (via both category and action intents,
 * including exported Icon Pack Studio APKs), parses their `appfilter.xml`, loads custom drawables,
 * and renders Material You themed icons in default mode.
 */
class IconPackManager(private val context: Context) {

    private val packageManager = context.packageManager
    private val filterCache = ConcurrentHashMap<String, IconPackMapping>()
    private val resourcesCache = ConcurrentHashMap<String, Resources>()

    fun discoverIconPacks(): List<IconPackInfo> {
        val seen = LinkedHashMap<String, IconPackInfo>()

        fun collect(intent: Intent) {
            val resolved: List<ResolveInfo> = runCatching {
                packageManager.queryIntentActivities(intent, PackageManager.GET_META_DATA)
            }.getOrDefault(emptyList())
            for (info in resolved) {
                val pkg = info.activityInfo?.packageName ?: continue
                if (pkg == context.packageName || seen.containsKey(pkg)) continue
                val label = info.loadLabel(packageManager).toString().trim().ifEmpty { pkg }
                seen[pkg] = IconPackInfo(packageName = pkg, label = label)
            }
        }

        // Standard icon packs declare ACTION_MAIN + theme category (ADW, Apex, Nova, IPS Exported APK)
        for (category in ICON_PACK_CATEGORIES) {
            collect(Intent(Intent.ACTION_MAIN).addCategory(category))
        }

        // Some packs declare theme actions directly
        for (action in ICON_PACK_ACTIONS) {
            collect(Intent(action))
        }

        return seen.values.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
    }

    fun getMapping(packPackage: String): IconPackMapping {
        filterCache[packPackage]?.let { return it }
        val parsed = loadMappingFromPack(packPackage)
        filterCache[packPackage] = parsed
        return parsed
    }

    fun resolveIconForApp(
        packPackage: String,
        packageName: String,
        activityName: String
    ): Drawable? {
        val mapping = getMapping(packPackage)
        val exactKey = AppFilterParser.componentKey(packageName, activityName)
        val drawableName = mapping.componentToDrawable[exactKey]
            ?: mapping.componentToDrawable.entries
                .firstOrNull { it.key.startsWith("ComponentInfo{$packageName/") }
                ?.value
            ?: return null
        return loadPackDrawable(packPackage, drawableName)
    }

    fun loadPackDrawable(packPackage: String, drawableName: String): Drawable? {
        val res = getPackResources(packPackage) ?: return null
        val normalized = AppFilterParser.normalizeDrawableName(drawableName)
        val resId = res.getIdentifier(normalized, "drawable", packPackage)
            .takeIf { it != 0 }
            ?: res.getIdentifier(drawableName, "drawable", packPackage)
        if (resId == 0) return null
        return runCatching { res.getDrawable(resId, null) }.getOrNull()
    }

    fun renderThemedIconBitmap(
        drawable: Drawable,
        backgroundColor: Int,
        foregroundTint: Int,
        sizePx: Int = 192
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = backgroundColor }
        canvas.drawRect(0f, 0f, sizePx.toFloat(), sizePx.toFloat(), bgPaint)

        if (drawable is AdaptiveIconDrawable) {
            val monochrome = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                drawable.monochrome
            } else {
                null
            }
            if (monochrome != null) {
                val tinted = monochrome.mutate()
                tinted.colorFilter = PorterDuffColorFilter(foregroundTint, PorterDuff.Mode.SRC_IN)
                val inset = (sizePx * 0.22f).roundToInt()
                tinted.setBounds(-inset, -inset, sizePx + inset, sizePx + inset)
                tinted.draw(canvas)
                return bitmap
            }

            val fg = drawable.foreground
            if (fg != null) {
                val monoBitmap = drawMonochromeFallback(fg, foregroundTint, sizePx)
                canvas.drawBitmap(monoBitmap, 0f, 0f, null)
                return bitmap
            }
        }

        val monoBitmap = drawMonochromeFallback(drawable, foregroundTint, sizePx)
        canvas.drawBitmap(monoBitmap, 0f, 0f, null)
        return bitmap
    }

    /**
     * Renders an unmasked full-bleed bitmap suitable for Compose shape clipping (`Circle`, `Squircle`,
     * `Rounded`, `Teardrop`, `Pebble`). Adaptive icons bypass Android's default system mask by drawing
     * `background` and `foreground` layers at their 108dp->72dp safe viewport scale.
     */
    fun renderShapeReadyIconBitmap(
        drawable: Drawable,
        targetSizePx: Int = 192,
        normalizeLegacy: Boolean = true
    ): Bitmap {
        if (drawable is AdaptiveIconDrawable) {
            val bitmap = Bitmap.createBitmap(targetSizePx, targetSizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val inset = (targetSizePx * 0.25f).roundToInt()
            val bg = drawable.background?.constantState?.newDrawable()?.mutate() ?: drawable.background
            if (bg != null) {
                bg.setBounds(-inset, -inset, targetSizePx + inset, targetSizePx + inset)
                bg.draw(canvas)
            } else {
                val fallbackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF5F6FA.toInt() }
                canvas.drawRect(0f, 0f, targetSizePx.toFloat(), targetSizePx.toFloat(), fallbackPaint)
            }
            val fg = drawable.foreground?.constantState?.newDrawable()?.mutate() ?: drawable.foreground
            if (fg != null) {
                fg.setBounds(-inset, -inset, targetSizePx + inset, targetSizePx + inset)
                fg.draw(canvas)
            }
            return bitmap
        }

        val raw = drawableToBitmap(drawable, targetSizePx)
        if (!normalizeLegacy) return raw

        val scaledRaw = if (raw.width != targetSizePx || raw.height != targetSizePx) {
            Bitmap.createScaledBitmap(raw, targetSizePx, targetSizePx, true)
        } else {
            raw
        }
        val probeMargin = (targetSizePx * 0.04f).roundToInt().coerceAtLeast(1)
        val cornerCoords = listOf(
            probeMargin to probeMargin,
            (targetSizePx - 1 - probeMargin) to probeMargin,
            probeMargin to (targetSizePx - 1 - probeMargin),
            (targetSizePx - 1 - probeMargin) to (targetSizePx - 1 - probeMargin)
        )
        val cornersOpaque = cornerCoords.all { (x, y) ->
            ((scaledRaw.getPixel(x, y) ushr 24) and 0xFF) >= 245
        }
        if (cornersOpaque) {
            return scaledRaw
        }

        // Legacy non-adaptive icon with transparent corners: normalize onto a subtle adaptive plate
        // so custom icon shapes reshape the outer boundary cleanly.
        val plateColor = estimateLegacyPlateColor(scaledRaw)
        val normalized = Bitmap.createBitmap(targetSizePx, targetSizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(normalized)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = plateColor }
        canvas.drawRect(0f, 0f, targetSizePx.toFloat(), targetSizePx.toFloat(), bgPaint)
        val inset = (targetSizePx * 0.14f).roundToInt()
        val dst = android.graphics.Rect(inset, inset, targetSizePx - inset, targetSizePx - inset)
        canvas.drawBitmap(scaledRaw, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        if (scaledRaw !== raw) {
            scaledRaw.recycle()
        }
        return normalized
    }

    private fun estimateLegacyPlateColor(bitmap: Bitmap): Int {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return 0xFFF5F6FA.toInt()
        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        var count = 0L
        val step = (w / 12).coerceAtLeast(1)
        for (y in 0 until h step step) {
            for (x in 0 until w step step) {
                val px = bitmap.getPixel(x, y)
                val alpha = (px ushr 24) and 0xFF
                if (alpha >= 200) {
                    rSum += (px ushr 16) and 0xFF
                    gSum += (px ushr 8) and 0xFF
                    bSum += px and 0xFF
                    count++
                }
            }
        }
        if (count == 0L) return 0xFFF5F6FA.toInt()
        val avgColor = android.graphics.Color.rgb(
            (rSum / count).toInt(),
            (gSum / count).toInt(),
            (bSum / count).toInt()
        )
        // Blend lightly with clean off-white so foreground glyphs stay distinct and crisp
        return ColorUtils.blendARGB(0xFFF6F7FB.toInt(), avgColor, 0.16f)
    }

    fun drawableToBitmap(drawable: Drawable, targetSizePx: Int = 192): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return drawable.bitmap
        }
        val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: targetSizePx
        val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: targetSizePx
        val outWidth = width.coerceAtMost(targetSizePx)
        val outHeight = height.coerceAtMost(targetSizePx)
        val bitmap = Bitmap.createBitmap(outWidth, outHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    private fun drawMonochromeFallback(
        source: Drawable,
        tintColor: Int,
        sizePx: Int
    ): Bitmap {
        val raw = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val rawCanvas = Canvas(raw)
        val padding = (sizePx * 0.14f).toInt()
        val copy = source.constantState?.newDrawable()?.mutate() ?: source.mutate()
        copy.setBounds(padding, padding, sizePx - padding, sizePx - padding)
        copy.draw(rawCanvas)

        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val outCanvas = Canvas(out)
        val colorMatrix = ColorMatrix().apply { setSaturation(0f) }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(colorMatrix)
        }
        outCanvas.drawBitmap(raw, 0f, 0f, paint)

        val tintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = PorterDuffColorFilter(tintColor, PorterDuff.Mode.SRC_ATOP)
            alpha = 180
        }
        outCanvas.drawBitmap(raw, 0f, 0f, tintPaint)
        return out
    }

    private fun getPackResources(packPackage: String): Resources? {
        resourcesCache[packPackage]?.let { return it }
        return runCatching {
            packageManager.getResourcesForApplication(packPackage).also {
                resourcesCache[packPackage] = it
            }
        }.getOrNull()
    }

    private fun loadMappingFromPack(packPackage: String): IconPackMapping {
        val res = getPackResources(packPackage) ?: return IconPackMapping(emptyMap(), emptyList())

        // 1. Try assets/appfilter.xml first (common across icon packs and IPS exports)
        runCatching {
            res.assets.open("appfilter.xml").use { stream ->
                return AppFilterParser.parse(stream)
            }
        }

        // 2. Fallback to res/xml/appfilter.xml compiled resource parser
        val xmlResId = res.getIdentifier("appfilter", "xml", packPackage)
        if (xmlResId != 0) {
            return parseXmlResource(res.getXml(xmlResId))
        }

        // 3. Fallback to res/raw/appfilter.xml
        val rawResId = res.getIdentifier("appfilter", "raw", packPackage)
        if (rawResId != 0) {
            runCatching {
                res.openRawResource(rawResId).use { stream ->
                    return AppFilterParser.parse(stream)
                }
            }
        }

        return IconPackMapping(emptyMap(), emptyList())
    }

    private fun parseXmlResource(parser: XmlResourceParser): IconPackMapping {
        val map = LinkedHashMap<String, String>()
        val drawables = LinkedHashSet<String>()
        runCatching {
            parser.use { xml ->
                var event = xml.eventType
                while (event != XmlPullParser.END_DOCUMENT) {
                    if (event == XmlPullParser.START_TAG && xml.name == "item") {
                        val component = xml.getAttributeValue(null, "component")?.trim().orEmpty()
                        val drawable = AppFilterParser.normalizeDrawableName(
                            xml.getAttributeValue(null, "drawable").orEmpty()
                        )
                        if (component.isNotEmpty() && drawable.isNotEmpty()) {
                            map[component] = drawable
                            drawables += drawable
                        }
                    }
                    event = xml.next()
                }
            }
        }
        return IconPackMapping(map, drawables.toList())
    }

    companion object {
        private val ICON_PACK_CATEGORIES = listOf(
            "org.adw.launcher.THEMES",
            "com.anddoes.launcher.THEME",
            "com.teslacoilsw.launcher.THEME",
            "com.fede.launcher.THEME_ICONPACK",
            "com.gau.go.launcherex.theme",
            "com.dlto.atom.launcher.THEME"
        )

        private val ICON_PACK_ACTIONS = listOf(
            "org.adw.launcher.THEMES",
            "org.adw.launcher.icons.ACTION_PICK_ICON",
            "com.novalauncher.THEME",
            "com.anddoes.launcher.THEME",
            "com.teslacoilsw.launcher.THEME",
            "com.gau.go.launcherex.theme",
            "com.dlto.atom.launcher.THEME",
            "com.fede.launcher.THEME_ICONPACK",
            "ginlemon.smartlauncher.THEMES",
            "ch.deletescape.lawnchair.ICONPACK"
        )
    }
}
