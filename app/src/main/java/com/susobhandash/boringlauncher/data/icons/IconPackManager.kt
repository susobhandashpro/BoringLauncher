package com.susobhandash.boringlauncher.data.icons

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.content.res.Resources
import android.content.res.XmlResourceParser
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.core.graphics.ColorUtils
import org.xmlpull.v1.XmlPullParser
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

enum class BuiltinThemeIconStyle {
    STANDARD,
    MATERIAL_TONAL,
    EXPRESSIVE_DUOTONE,
    DOT_MATRIX,
    MONOCHROME,
    NEON_OUTLINE,
    GLASS
}

/**
 * Pure-Kotlin analyzer determining whether a drawable yields a usable transparent glyph silhouette
 * or is an opaque box / solid full-bleed plate.
 */
object MonochromeMaskAnalyzer {
    fun hasUsableSilhouette(
        pixels: IntArray,
        width: Int,
        height: Int,
        hasExplicitMonochrome: Boolean
    ): Boolean {
        if (width <= 0 || height <= 0 || pixels.size < width * height) return false
        val step = (minOf(width, height) / 24).coerceAtLeast(1)
        var total = 0
        var opaque = 0
        var centerTotal = 0
        var centerOpaque = 0
        val cMinX = (width * 0.18f).roundToInt()
        val cMaxX = (width * 0.82f).roundToInt()
        val cMinY = (height * 0.18f).roundToInt()
        val cMaxY = (height * 0.82f).roundToInt()

        for (y in 0 until height step step) {
            val rowOff = y * width
            val inCenterY = y in cMinY..cMaxY
            for (x in 0 until width step step) {
                val alpha = (pixels[rowOff + x] ushr 24) and 0xFF
                val isOpaque = alpha >= 64
                total++
                if (isOpaque) opaque++
                if (inCenterY && x in cMinX..cMaxX) {
                    centerTotal++
                    if (isOpaque) centerOpaque++
                }
            }
        }
        if (total == 0) return false
        val opaqueRatio = opaque.toFloat() / total.toFloat()
        if (opaqueRatio < 0.02f) return false
        if (hasExplicitMonochrome) return true

        val cornerInsetX = (width * 0.12f).roundToInt().coerceIn(0, width - 1)
        val cornerInsetY = (height * 0.12f).roundToInt().coerceIn(0, height - 1)
        val corners = listOf(
            cornerInsetY * width + cornerInsetX,
            cornerInsetY * width + (width - 1 - cornerInsetX),
            (height - 1 - cornerInsetY) * width + cornerInsetX,
            (height - 1 - cornerInsetY) * width + (width - 1 - cornerInsetX)
        )
        val opaqueCorners = corners.count { ((pixels[it] ushr 24) and 0xFF) >= 200 }
        if (opaqueCorners >= 3) return false

        val centerRatio = if (centerTotal > 0) centerOpaque.toFloat() / centerTotal.toFloat() else opaqueRatio
        return opaqueRatio < 0.68f && centerRatio < 0.78f
    }
}

/**
 * Pure-Kotlin perceptual contrast extractor for opaque adaptive/legacy app icons lacking an
 * explicit Android 13 monochrome layer. Estimates the dominant perimeter plate color and isolates
 * high-contrast foreground glyphs cleanly while rejecting flat solid boxes or noisy photos.
 */
object IconGlyphExtractor {
    fun extractContrastMask(
        pixels: IntArray,
        width: Int,
        height: Int
    ): FloatArray? {
        if (width < 8 || height < 8 || pixels.size < width * height) return null

        // 1. Sample perimeter ring to find the dominant plate background color via 4-bit quantization.
        val bucketCounts = HashMap<Int, Int>()
        val bucketR = HashMap<Int, Long>()
        val bucketG = HashMap<Int, Long>()
        val bucketB = HashMap<Int, Long>()
        var perimeterOpaque = 0
        val marginX = (width * 0.10f).roundToInt().coerceIn(1, width / 4)
        val marginY = (height * 0.10f).roundToInt().coerceIn(1, height / 4)
        val ringStep = (minOf(width, height) / 24).coerceAtLeast(1)

        fun sampleBorder(x: Int, y: Int) {
            val px = pixels[y * width + x]
            val a = (px ushr 24) and 0xFF
            if (a < 180) return
            perimeterOpaque++
            val r = (px ushr 16) and 0xFF
            val g = (px ushr 8) and 0xFF
            val b = px and 0xFF
            val key = ((r ushr 4) shl 8) or ((g ushr 4) shl 4) or (b ushr 4)
            bucketCounts[key] = (bucketCounts[key] ?: 0) + 1
            bucketR[key] = (bucketR[key] ?: 0L) + r
            bucketG[key] = (bucketG[key] ?: 0L) + g
            bucketB[key] = (bucketB[key] ?: 0L) + b
        }

        for (x in 0 until width step ringStep) {
            sampleBorder(x, marginY)
            sampleBorder(x, (height - 1 - marginY).coerceAtLeast(0))
        }
        for (y in 0 until height step ringStep) {
            sampleBorder(marginX, y)
            sampleBorder((width - 1 - marginX).coerceAtLeast(0), y)
        }
        if (perimeterOpaque < 8 || bucketCounts.isEmpty()) return null

        val modeEntry = bucketCounts.maxByOrNull { it.value } ?: return null
        val modeShare = modeEntry.value.toFloat() / perimeterOpaque.toFloat()
        // If perimeter has no coherent plate color (e.g., busy photo / rainbow edge), reject.
        if (modeShare < 0.42f) return null

        val bgKey = modeEntry.key
        val bgCount = modeEntry.value.toFloat()
        val bgR = (bucketR[bgKey] ?: 0L) / bgCount
        val bgG = (bucketG[bgKey] ?: 0L) / bgCount
        val bgB = (bucketB[bgKey] ?: 0L) / bgCount
        val bgLum = 0.299f * bgR + 0.587f * bgG + 0.114f * bgB

        // 2. Measure weighted perceptual color + luminance distance from the plate background.
        val out = FloatArray(width * height)
        var maxDist = 0f
        var activeWeight = 0f
        var strongCount = 0
        var borderStrong = 0
        var borderTotal = 0

        for (y in 0 until height) {
            val rowOff = y * width
            val onBorder = y < marginY || y >= height - marginY
            for (x in 0 until width) {
                val px = pixels[rowOff + x]
                val a = ((px ushr 24) and 0xFF) / 255f
                if (a < 0.25f) continue
                val r = (px ushr 16) and 0xFF
                val g = (px ushr 8) and 0xFF
                val b = px and 0xFF
                val dr = (r - bgR) / 255f
                val dg = (g - bgG) / 255f
                val db = (b - bgB) / 255f
                val colorDist = sqrt(0.30f * dr * dr + 0.59f * dg * dg + 0.11f * db * db)
                val lum = 0.299f * r + 0.587f * g + 0.114f * b
                val lumDist = abs(lum - bgLum) / 255f
                val combined = maxOf(colorDist, lumDist * 0.92f)
                if (combined > maxDist) maxDist = combined
                val smooth = smoothStep(0.095f, 0.31f, combined) * a
                out[rowOff + x] = smooth
                activeWeight += smooth
                if (smooth >= 0.45f) strongCount++
                if (onBorder || x < marginX || x >= width - marginX) {
                    borderTotal++
                    if (smooth >= 0.45f) borderStrong++
                }
            }
        }

        val total = (width * height).toFloat()
        if (maxDist < 0.18f) return null // Flat uniform box
        val coverage = activeWeight / total
        val strongRatio = strongCount / total
        val borderRatio = if (borderTotal > 0) borderStrong.toFloat() / borderTotal else 0f
        if (coverage < 0.035f || coverage > 0.68f) return null
        if (strongRatio > 0.72f || borderRatio > 0.38f) return null
        return out
    }

    /**
     * For adaptive foregrounds that draw a solid colored badge (circle/pill) on a transparent
     * canvas with a contrasting inner logo (e.g., Spotify, WhatsApp, Messenger), isolates the
     * inner logo from the badge's dominant edge color. Preserves solid two-tone silhouettes like
     * Netflix's red "N" by requiring a dense inner plate and strong color separation (>= 0.22).
     */
    fun extractInnerLogoMask(
        pixels: IntArray,
        width: Int,
        height: Int
    ): FloatArray? {
        if (width < 12 || height < 12 || pixels.size < width * height) return null
        val step = (minOf(width, height) / 24).coerceAtLeast(1)
        var opaque = 0
        var total = 0
        var centerOpaque = 0
        var centerTotal = 0
        val cMinX = (width * 0.26f).roundToInt()
        val cMaxX = (width * 0.74f).roundToInt()
        val cMinY = (height * 0.26f).roundToInt()
        val cMaxY = (height * 0.74f).roundToInt()
        for (y in 0 until height step step) {
            val rowOff = y * width
            val inY = y in cMinY..cMaxY
            for (x in 0 until width step step) {
                val a = (pixels[rowOff + x] ushr 24) and 0xFF
                total++
                if (a >= 180) opaque++
                if (inY && x in cMinX..cMaxX) {
                    centerTotal++
                    if (a >= 180) centerOpaque++
                }
            }
        }
        val opaqueRatio = if (total > 0) opaque.toFloat() / total else 0f
        val centerRatio = if (centerTotal > 0) centerOpaque.toFloat() / centerTotal else 0f
        // Sparse logos (like Netflix's N, X, Slack, etc.) have empty holes inside center: keep intact.
        if (opaqueRatio < 0.36f || centerRatio < 0.80f) return null

        // Sample the outermost opaque pixels of each row/col to estimate the badge color cleanly.
        val bucketCounts = HashMap<Int, Int>()
        val bucketR = HashMap<Int, Long>()
        val bucketG = HashMap<Int, Long>()
        val bucketB = HashMap<Int, Long>()
        var samples = 0
        fun record(px: Int) {
            val r = (px ushr 16) and 0xFF
            val g = (px ushr 8) and 0xFF
            val b = px and 0xFF
            val key = ((r ushr 4) shl 8) or ((g ushr 4) shl 4) or (b ushr 4)
            bucketCounts[key] = (bucketCounts[key] ?: 0) + 1
            bucketR[key] = (bucketR[key] ?: 0L) + r
            bucketG[key] = (bucketG[key] ?: 0L) + g
            bucketB[key] = (bucketB[key] ?: 0L) + b
            samples++
        }
        for (y in 0 until height step step) {
            val rowOff = y * width
            var leftIdx = -1
            var rightIdx = -1
            for (x in 0 until width) {
                if (((pixels[rowOff + x] ushr 24) and 0xFF) >= 200) {
                    leftIdx = x
                    break
                }
            }
            if (leftIdx >= 0) {
                for (x in width - 1 downTo leftIdx) {
                    if (((pixels[rowOff + x] ushr 24) and 0xFF) >= 200) {
                        rightIdx = x
                        break
                    }
                }
                val edgePad = ((rightIdx - leftIdx) * 0.08f).roundToInt()
                record(pixels[rowOff + (leftIdx + edgePad).coerceAtMost(rightIdx)])
                record(pixels[rowOff + (rightIdx - edgePad).coerceAtLeast(leftIdx)])
            }
        }
        if (samples < 10 || bucketCounts.isEmpty()) return null
        val mode = bucketCounts.maxByOrNull { it.value } ?: return null
        if (mode.value.toFloat() / samples < 0.45f) return null

        val bgCount = mode.value.toFloat()
        val bgR = (bucketR[mode.key] ?: 0L) / bgCount
        val bgG = (bucketG[mode.key] ?: 0L) / bgCount
        val bgB = (bucketB[mode.key] ?: 0L) / bgCount
        val bgLum = 0.299f * bgR + 0.587f * bgG + 0.114f * bgB

        val out = FloatArray(width * height)
        var maxDist = 0f
        var activeWeight = 0f
        for (i in 0 until width * height) {
            val px = pixels[i]
            val a = ((px ushr 24) and 0xFF) / 255f
            if (a < 0.35f) continue
            val r = (px ushr 16) and 0xFF
            val g = (px ushr 8) and 0xFF
            val b = px and 0xFF
            val dr = (r - bgR) / 255f
            val dg = (g - bgG) / 255f
            val db = (b - bgB) / 255f
            val colorDist = sqrt(0.30f * dr * dr + 0.59f * dg * dg + 0.11f * db * db)
            val lumDist = abs((0.299f * r + 0.587f * g + 0.114f * b) - bgLum) / 255f
            val combined = maxOf(colorDist, lumDist * 0.90f)
            if (combined > maxDist) maxDist = combined
            val v = smoothStep(0.14f, 0.36f, combined) * a
            out[i] = v
            activeWeight += v
        }
        val ratio = activeWeight / opaque.coerceAtLeast(1)
        // Require strong contrast separation so two-tone logos remain solid intact silhouettes.
        if (maxDist < 0.24f || ratio < 0.05f || activeWeight / (width * height).toFloat() > 0.52f) {
            return null
        }
        return out
    }

    /**
     * Computes clean per-cell dot-matrix strengths on a [gridCount]x[gridCount] grid from a glyph
     * alpha mask. Always uses the mask's **alpha** (not RGB luminance) so dark-colored or
     * two-tone logos like Netflix's darker vertical bars next to its brighter diagonal ribbon
     * never vanish into a single slanted line.
     */
    fun computeDotStrengths(
        maskPixels: IntArray,
        width: Int,
        height: Int,
        gridCount: Int
    ): FloatArray {
        val count = gridCount.coerceAtLeast(8)
        val out = FloatArray(count * count)
        if (width <= 0 || height <= 0 || maskPixels.size < width * height) return out
        val blockX = width.toFloat() / count
        val blockY = height.toFloat() / count
        for (row in 0 until count) {
            val y0 = (row * blockY).roundToInt().coerceIn(0, height - 1)
            val y1 = (((row + 1) * blockY).roundToInt()).coerceIn(y0 + 1, height)
            for (col in 0 until count) {
                val x0 = (col * blockX).roundToInt().coerceIn(0, width - 1)
                val x1 = (((col + 1) * blockX).roundToInt()).coerceIn(x0 + 1, width)
                var sum = 0f
                var samples = 0
                for (sy in y0 until y1) {
                    val rowOff = sy * width
                    for (sx in x0 until x1) {
                        val a = ((maskPixels[rowOff + sx] ushr 24) and 0xFF) / 255f
                        sum += a
                        samples++
                    }
                }
                out[row * count + col] = if (samples > 0) sum / samples else 0f
            }
        }
        return out
    }

    private fun smoothStep(edge0: Float, edge1: Float, x: Float): Float {
        val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }
}

data class IconPackInfo(
    val packageName: String,
    val label: String
)

/**
 * Discovers installed 3rd-party Android icon packs (via both category and action intents,
 * including exported Icon Pack Studio APKs), parses their `appfilter.xml`, loads custom drawables,
 * and renders distinct theme-matched icons in default mode.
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

        for (category in ICON_PACK_CATEGORIES) {
            collect(Intent(Intent.ACTION_MAIN).addCategory(category))
        }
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
        sizePx: Int = 192,
        useCustomShape: Boolean = true
    ): Bitmap = renderMaterialTonalIconBitmap(
        drawable = drawable,
        backgroundColor = backgroundColor,
        foregroundTint = foregroundTint,
        sizePx = sizePx,
        useCustomShape = useCustomShape
    )

    /**
     * Renders a distinctly crafted built-in icon style matching the active launcher theme when no
     * 3rd-party pack is set. Uses explicit monochrome layers first, then transparent alpha
     * silhouettes, then perceptual plate-contrast glyph extraction, and finally a cohesive
     * theme-harmonized lens fallback for complex photos/illustrations.
     */
    fun renderThemeStyledIconBitmap(
        style: BuiltinThemeIconStyle,
        drawable: Drawable,
        backgroundColor: Int,
        foregroundTint: Int,
        accentColor: Int = 0,
        sizePx: Int = 192,
        useCustomShape: Boolean = true
    ): Bitmap = when (style) {
        BuiltinThemeIconStyle.DOT_MATRIX -> renderDotMatrixIconBitmap(
            drawable = drawable,
            backgroundColor = backgroundColor,
            dotColor = foregroundTint,
            accentDotColor = accentColor,
            sizePx = sizePx,
            useCustomShape = useCustomShape
        )
        BuiltinThemeIconStyle.NEON_OUTLINE -> renderNeonIconBitmap(
            drawable = drawable,
            backgroundColor = backgroundColor,
            glyphColor = foregroundTint,
            accentColor = accentColor,
            sizePx = sizePx,
            useCustomShape = useCustomShape
        )
        BuiltinThemeIconStyle.GLASS -> renderGlassIconBitmap(
            drawable = drawable,
            backgroundColor = backgroundColor,
            glyphColor = foregroundTint,
            sizePx = sizePx,
            useCustomShape = useCustomShape
        )
        BuiltinThemeIconStyle.MONOCHROME -> renderMinimalistIconBitmap(
            drawable = drawable,
            backgroundColor = backgroundColor,
            glyphColor = foregroundTint,
            sizePx = sizePx,
            useCustomShape = useCustomShape
        )
        BuiltinThemeIconStyle.EXPRESSIVE_DUOTONE -> renderExpressiveDuotoneIconBitmap(
            drawable = drawable,
            backgroundColor = backgroundColor,
            foregroundTint = foregroundTint,
            accentColor = accentColor,
            sizePx = sizePx,
            useCustomShape = useCustomShape
        )
        BuiltinThemeIconStyle.MATERIAL_TONAL,
        BuiltinThemeIconStyle.STANDARD -> renderMaterialTonalIconBitmap(
            drawable = drawable,
            backgroundColor = backgroundColor,
            foregroundTint = foregroundTint,
            sizePx = sizePx,
            useCustomShape = useCustomShape
        )
    }

    private fun renderOriginalIconAsIs(
        drawable: Drawable,
        sizePx: Int,
        useCustomShape: Boolean
    ): Bitmap = if (useCustomShape) {
        renderShapeReadyIconBitmap(drawable, targetSizePx = sizePx, normalizeLegacy = true)
    } else {
        drawableToBitmap(drawable, targetSizePx = sizePx)
    }

    private data class UnifiedGlyphMask(
        val mask: Bitmap,
        val fromExplicitMonochrome: Boolean,
        val fromContrastExtraction: Boolean
    )

    private data class ExtractedCandidateMask(
        val mask: Bitmap,
        val pixels: IntArray,
        val hasExplicitMonochrome: Boolean
    )

    private fun extractCandidateMask(drawable: Drawable, sizePx: Int): ExtractedCandidateMask {
        val mask = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(mask)
        var hasExplicitMono = false
        if (drawable is AdaptiveIconDrawable) {
            val monochrome = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                drawable.monochrome
            } else null
            if (monochrome != null) {
                hasExplicitMono = true
                val tinted = monochrome.constantState?.newDrawable()?.mutate() ?: monochrome.mutate()
                tinted.colorFilter = PorterDuffColorFilter(android.graphics.Color.WHITE, PorterDuff.Mode.SRC_IN)
                val inset = (sizePx * 0.22f).roundToInt()
                tinted.setBounds(-inset, -inset, sizePx + inset, sizePx + inset)
                tinted.draw(canvas)
            } else {
                val fg = drawable.foreground
                if (fg != null) {
                    val copy = fg.constantState?.newDrawable()?.mutate() ?: fg.mutate()
                    val inset = (sizePx * 0.16f).roundToInt()
                    copy.setBounds(-inset, -inset, sizePx + inset, sizePx + inset)
                    copy.draw(canvas)
                } else {
                    val copy = drawable.constantState?.newDrawable()?.mutate() ?: drawable.mutate()
                    val pad = (sizePx * 0.10f).roundToInt()
                    copy.setBounds(pad, pad, sizePx - pad, sizePx - pad)
                    copy.draw(canvas)
                }
            }
        } else {
            val copy = drawable.constantState?.newDrawable()?.mutate() ?: drawable.mutate()
            val pad = (sizePx * 0.10f).roundToInt()
            copy.setBounds(pad, pad, sizePx - pad, sizePx - pad)
            copy.draw(canvas)
        }
        val pixels = IntArray(sizePx * sizePx)
        mask.getPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        return ExtractedCandidateMask(mask, pixels, hasExplicitMono)
    }

    /**
     * Resolves the cleanest possible glyph silhouette:
     * 1) Explicit Android 13 monochrome layer
     * 2) Transparent foreground alpha silhouette
     * 3) Perceptual contrast extraction against the dominant icon plate color
     */
    private fun extractUnifiedGlyphMask(drawable: Drawable, sizePx: Int): UnifiedGlyphMask? {
        val candidate = extractCandidateMask(drawable, sizePx)
        if (MonochromeMaskAnalyzer.hasUsableSilhouette(
                pixels = candidate.pixels,
                width = sizePx,
                height = sizePx,
                hasExplicitMonochrome = candidate.hasExplicitMonochrome
            )
        ) {
            // If a non-explicit foreground is a dense colored circle/badge (e.g. Spotify/WhatsApp),
            // isolate the inner logo cleanly while keeping sparse two-tone silhouettes like Netflix intact.
            if (!candidate.hasExplicitMonochrome) {
                val inner = IconGlyphExtractor.extractInnerLogoMask(candidate.pixels, sizePx, sizePx)
                if (inner != null) {
                    candidate.mask.recycle()
                    val maskPixels = IntArray(sizePx * sizePx)
                    for (i in inner.indices) {
                        val a = (inner[i] * 255f).roundToInt().coerceIn(0, 255)
                        maskPixels[i] = (a shl 24) or 0x00FFFFFF
                    }
                    return UnifiedGlyphMask(
                        mask = Bitmap.createBitmap(maskPixels, sizePx, sizePx, Bitmap.Config.ARGB_8888),
                        fromExplicitMonochrome = false,
                        fromContrastExtraction = true
                    )
                }
            }
            return UnifiedGlyphMask(
                mask = candidate.mask,
                fromExplicitMonochrome = candidate.hasExplicitMonochrome,
                fromContrastExtraction = false
            )
        }
        candidate.mask.recycle()

        // Fallback: render full composite icon onto an exact software ARGB_8888 sampleSize×sampleSize
        // canvas so non-square, tiny, oversized, or HARDWARE BitmapDrawables never fail getPixels().
        val sampleSize = 96
        val rawComposite = renderShapeReadyIconBitmap(drawable, targetSizePx = sampleSize, normalizeLegacy = false)
        val analysisBmp = Bitmap.createBitmap(sampleSize, sampleSize, Bitmap.Config.ARGB_8888)
        Canvas(analysisBmp).drawBitmap(
            rawComposite,
            null,
            RectF(0f, 0f, sampleSize.toFloat(), sampleSize.toFloat()),
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        )
        val pixels = IntArray(sampleSize * sampleSize)
        analysisBmp.getPixels(pixels, 0, sampleSize, 0, 0, sampleSize, sampleSize)
        analysisBmp.recycle()
        val extracted = IconGlyphExtractor.extractContrastMask(pixels, sampleSize, sampleSize)
        if (extracted == null) return null

        val maskPixels = IntArray(sampleSize * sampleSize)
        for (i in extracted.indices) {
            val a = (extracted[i] * 255f).roundToInt().coerceIn(0, 255)
            maskPixels[i] = (a shl 24) or 0x00FFFFFF
        }
        val smallMask = Bitmap.createBitmap(maskPixels, sampleSize, sampleSize, Bitmap.Config.ARGB_8888)
        val scaledMask = if (sizePx == sampleSize) {
            smallMask
        } else {
            Bitmap.createScaledBitmap(smallMask, sizePx, sizePx, true).also { smallMask.recycle() }
        }
        return UnifiedGlyphMask(
            mask = scaledMask,
            fromExplicitMonochrome = false,
            fromContrastExtraction = true
        )
    }

    /** Flat, calm, authentic Material You themed icon. */
    private fun renderMaterialTonalIconBitmap(
        drawable: Drawable,
        backgroundColor: Int,
        foregroundTint: Int,
        sizePx: Int,
        useCustomShape: Boolean
    ): Bitmap {
        val glyph = extractUnifiedGlyphMask(drawable, sizePx)
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = backgroundColor }
        canvas.drawRect(0f, 0f, sizePx.toFloat(), sizePx.toFloat(), bgPaint)

        if (glyph != null) {
            val inset = if (glyph.fromExplicitMonochrome) sizePx * 0.10f else sizePx * 0.15f
            val dst = RectF(inset, inset, sizePx - inset, sizePx - inset)
            drawCleanMaskGlyph(canvas, glyph, foregroundTint, dst)
            glyph.mask.recycle()
            return out
        }

        // Cohesive tonal wash fallback for photo/illustration icons without a clean logo silhouette.
        val raw = renderOriginalIconAsIs(drawable, sizePx, useCustomShape)
        val grayPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0.12f) })
            alpha = 215
        }
        canvas.drawBitmap(raw, null, RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat()), grayPaint)
        val washPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.setAlphaComponent(backgroundColor, 118)
        }
        canvas.drawRect(0f, 0f, sizePx.toFloat(), sizePx.toFloat(), washPaint)
        return out
    }

    /** Playful M3 Expressive duotone icon: two-tone gradient plate, larger bouncy dual-hue glyph & offset shadow. */
    private fun renderExpressiveDuotoneIconBitmap(
        drawable: Drawable,
        backgroundColor: Int,
        foregroundTint: Int,
        accentColor: Int,
        sizePx: Int,
        useCustomShape: Boolean
    ): Bitmap {
        val resolvedAccent = if (accentColor != 0 && (accentColor ushr 24) > 0) {
            accentColor
        } else {
            ColorUtils.blendARGB(backgroundColor, foregroundTint, 0.35f)
        }
        val glyph = extractUnifiedGlyphMask(drawable, sizePx)
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        // Rich diagonal two-tone container gradient with soft corner glow.
        val plateGrad = LinearGradient(
            0f, 0f, sizePx.toFloat(), sizePx.toFloat(),
            ColorUtils.blendARGB(backgroundColor, android.graphics.Color.WHITE, 0.14f),
            ColorUtils.blendARGB(backgroundColor, resolvedAccent, 0.48f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, sizePx.toFloat(), sizePx.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = plateGrad
        })
        val bloomGrad = RadialGradient(
            sizePx * 0.24f, sizePx * 0.22f, sizePx * 0.72f,
            ColorUtils.setAlphaComponent(android.graphics.Color.WHITE, 52),
            android.graphics.Color.TRANSPARENT,
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, sizePx.toFloat(), sizePx.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = bloomGrad
        })

        if (glyph != null) {
            // Noticeably larger glyph than Material (bouncy expressive presence).
            val inset = if (glyph.fromExplicitMonochrome) sizePx * 0.05f else sizePx * 0.09f
            val shift = sizePx * 0.032f
            val shadowDst = RectF(inset + shift, inset + shift * 1.2f, sizePx - inset + shift, sizePx - inset + shift * 1.2f)
            val shadowColor = ColorUtils.setAlphaComponent(resolvedAccent, 108)
            canvas.drawBitmap(
                glyph.mask,
                null,
                shadowDst,
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    colorFilter = PorterDuffColorFilter(shadowColor, PorterDuff.Mode.SRC_IN)
                }
            )

            // Main crisp duotone-tinted glyph (blended slight highlight top-left to deep foreground bottom-right).
            val mainDst = RectF(inset, inset, sizePx - inset, sizePx - inset)
            val glyphLayer = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val glCanvas = Canvas(glyphLayer)
            drawCleanMaskGlyph(glCanvas, glyph, foregroundTint, mainDst)
            val tintGrad = LinearGradient(
                0f, inset, sizePx.toFloat(), sizePx - inset,
                ColorUtils.blendARGB(foregroundTint, android.graphics.Color.WHITE, 0.18f),
                ColorUtils.blendARGB(foregroundTint, resolvedAccent, 0.28f),
                Shader.TileMode.CLAMP
            )
            glCanvas.drawRect(
                0f, 0f, sizePx.toFloat(), sizePx.toFloat(),
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = tintGrad
                    xfermode = android.graphics.PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
                }
            )
            canvas.drawBitmap(glyphLayer, 0f, 0f, null)
            glyphLayer.recycle()
            glyph.mask.recycle()
            return out
        }

        // Expressive fallback: vibrant desaturated + duotone wash.
        val raw = renderOriginalIconAsIs(drawable, sizePx, useCustomShape)
        canvas.drawBitmap(
            raw, null, RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat()),
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0.55f) })
                alpha = 210
            }
        )
        canvas.drawRect(
            0f, 0f, sizePx.toFloat(), sizePx.toFloat(),
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, sizePx.toFloat(), sizePx.toFloat(),
                    ColorUtils.setAlphaComponent(backgroundColor, 90),
                    ColorUtils.setAlphaComponent(resolvedAccent, 110),
                    Shader.TileMode.CLAMP
                )
            }
        )
        return out
    }

    /** Architectural matte Minimalist icon: pure neutral void/paper, generous padding, bare monochrome glyph. */
    private fun renderMinimalistIconBitmap(
        drawable: Drawable,
        backgroundColor: Int,
        glyphColor: Int,
        sizePx: Int,
        useCustomShape: Boolean
    ): Bitmap {
        val glyph = extractUnifiedGlyphMask(drawable, sizePx)
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawRect(
            0f, 0f, sizePx.toFloat(), sizePx.toFloat(),
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = backgroundColor }
        )

        if (glyph != null) {
            // Generous calm negative space distinguishes Minimalist sharply from Material & Expressive.
            val inset = if (glyph.fromExplicitMonochrome) sizePx * 0.19f else sizePx * 0.24f
            val dst = RectF(inset, inset, sizePx - inset, sizePx - inset)
            drawCleanMaskGlyph(canvas, glyph, glyphColor, dst)
            glyph.mask.recycle()
            return out
        }

        // Strict high-contrast monochrome fallback — zero stray colors next to Minimalist icons.
        val raw = renderOriginalIconAsIs(drawable, sizePx, useCustomShape)
        val inset = sizePx * 0.14f
        val dst = RectF(inset, inset, sizePx - inset, sizePx - inset)
        val monoMatrix = ColorMatrix().apply {
            setSaturation(0f)
            postConcat(
                ColorMatrix(
                    floatArrayOf(
                        1.18f, 0f, 0f, 0f, -18f,
                        0f, 1.18f, 0f, 0f, -18f,
                        0f, 0f, 1.18f, 0f, -18f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        canvas.drawBitmap(
            raw, null, dst,
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(monoMatrix)
            }
        )
        return out
    }

    /**
     * Authentic Nothing OS LED dot-matrix icon:
     * deep matte dark hardware puck + visible cool-grey recessed matrix grid (`13×13` bold
     * circular dots with distinct gaps) + two-tone bright white & silver-grey glyph dots +
     * grid-snapped Nothing Red indicator dot.
     */
    fun renderDotMatrixIconBitmap(
        drawable: Drawable,
        backgroundColor: Int,
        dotColor: Int,
        accentDotColor: Int = 0,
        sizePx: Int = 192,
        gridCount: Int = 13,
        useCustomShape: Boolean = true
    ): Bitmap {
        val sampleSize = 96
        val glyph = extractUnifiedGlyphMask(drawable, sampleSize)

        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        // Always anchor Nothing icons on a rich matte obsidian/graphite puck so white/grey LED
        // dots pop with unmistakable hardware contrast even in light mode.
        val puckBg = if (ColorUtils.calculateLuminance(backgroundColor) > 0.35) {
            0xFF17171B.toInt()
        } else {
            backgroundColor
        }
        val brightDot = 0xFFFFFFFF.toInt()
        val greyDot = 0xFF8C8E96.toInt()
        val recessedBgDot = 0xFF2B2B33.toInt()

        canvas.drawRect(0f, 0f, sizePx.toFloat(), sizePx.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = puckBg
        })

        // Opaque cool-grey recessed matrix dots so the hardware grid is unmistakably visible.
        val bgDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = recessedBgDot }
        val pad = sizePx * 0.13f
        val span = sizePx - pad * 2f
        val count = gridCount.coerceAtLeast(11)
        val step = span / count
        val bgRadius = (step * 0.24f).coerceAtLeast(1.4f)
        for (row in 0 until count) {
            val cy = pad + (row + 0.5f) * step
            for (col in 0 until count) {
                val cx = pad + (col + 0.5f) * step
                canvas.drawCircle(cx, cy, bgRadius, bgDotPaint)
            }
        }

        val fgDotPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        if (glyph != null) {
            val samplePixels = IntArray(sampleSize * sampleSize)
            glyph.mask.getPixels(samplePixels, 0, sampleSize, 0, 0, sampleSize, sampleSize)
            // Always drive dot strengths from mask alpha so two-tone/dark logos (e.g. Netflix's
            // darker vertical bars alongside its bright diagonal ribbon) stay completely intact.
            val strengths = IconGlyphExtractor.computeDotStrengths(
                maskPixels = samplePixels,
                width = sampleSize,
                height = sampleSize,
                gridCount = count
            )
            var drawnDots = 0
            for (row in 0 until count) {
                val cy = pad + (row + 0.5f) * step
                for (col in 0 until count) {
                    val strength = strengths[row * count + col]
                    if (strength >= 0.22f) {
                        val cx = pad + (col + 0.5f) * step
                        // Two-tone white core + silver-grey anti-aliased edge dots for crisp LED depth.
                        fgDotPaint.color = if (strength >= 0.60f) brightDot else greyDot
                        val r = if (strength >= 0.60f) {
                            step * 0.38f
                        } else {
                            step * (0.29f + 0.08f * strength)
                        }.coerceAtMost(step * 0.40f)
                        canvas.drawCircle(cx, cy, r, fgDotPaint)
                        drawnDots++
                    }
                }
            }
            glyph.mask.recycle()

            if (drawnDots >= 4) {
                drawNothingAccentDot(canvas, pad, step, count, accentDotColor)
                return out
            }
        }

        // Photo/complex illustration fallback: crisp high-contrast monochrome LED halftone dots
        // on the same dark matte puck — keeps every unsupported icon authentically Nothing.
        val raw = renderOriginalIconAsIs(drawable, sizePx, useCustomShape)
        val soft = Bitmap.createBitmap(count, count, Bitmap.Config.ARGB_8888)
        Canvas(soft).drawBitmap(
            raw,
            null,
            RectF(0f, 0f, count.toFloat(), count.toFloat()),
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        )
        val cells = IntArray(count * count)
        soft.getPixels(cells, 0, count, 0, 0, count, count)
        soft.recycle()
        for (row in 0 until count) {
            val cy = pad + (row + 0.5f) * step
            for (col in 0 until count) {
                val px = cells[row * count + col]
                val a = ((px ushr 24) and 0xFF) / 255f
                if (a < 0.20f) continue
                val lum = (0.299f * ((px ushr 16) and 0xFF) +
                    0.587f * ((px ushr 8) and 0xFF) +
                    0.114f * (px and 0xFF)) / 255f
                val intensity = (lum * a).coerceIn(0f, 1f)
                if (intensity >= 0.22f) {
                    val cx = pad + (col + 0.5f) * step
                    fgDotPaint.color = if (intensity >= 0.58f) brightDot else greyDot
                    val r = (step * (0.25f + 0.14f * intensity)).coerceAtMost(step * 0.39f)
                    canvas.drawCircle(cx, cy, r, fgDotPaint)
                }
            }
        }
        drawNothingAccentDot(canvas, pad, step, count, accentDotColor)
        return out
    }

    private fun drawNothingAccentDot(
        canvas: Canvas,
        pad: Float,
        step: Float,
        gridCount: Int,
        accentDotColor: Int
    ) {
        if (accentDotColor != 0 && (accentDotColor ushr 24) > 0) {
            // Snap cleanly onto the actual matrix grid safely inside even circular icon masks.
            val cell = (gridCount - 3).coerceAtLeast(0)
            val cx = pad + (cell + 0.5f) * step
            val cy = pad + (cell + 0.5f) * step
            val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentDotColor }
            canvas.drawCircle(cx, cy, (step * 0.36f).coerceAtLeast(3.2f), accentPaint)
        }
    }

    /** Luminous Neon OLED icon: obsidian plate, radial inner bloom, glowing neon halo + hot white-core glyph. */
    private fun renderNeonIconBitmap(
        drawable: Drawable,
        backgroundColor: Int,
        glyphColor: Int,
        accentColor: Int = 0,
        sizePx: Int,
        useCustomShape: Boolean = true
    ): Bitmap {
        val glyph = extractUnifiedGlyphMask(drawable, sizePx)
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val resolvedAccent = if (accentColor != 0 && (accentColor ushr 24) > 0) accentColor else glyphColor

        canvas.drawRect(0f, 0f, sizePx.toFloat(), sizePx.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = backgroundColor
        })
        val innerBloom = RadialGradient(
            sizePx * 0.5f, sizePx * 0.5f, sizePx * 0.56f,
            ColorUtils.setAlphaComponent(glyphColor, 58),
            android.graphics.Color.TRANSPARENT,
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, sizePx.toFloat(), sizePx.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = innerBloom
        })

        if (glyph != null) {
            val inset = if (glyph.fromExplicitMonochrome) sizePx * 0.14f else sizePx * 0.19f
            val dst = RectF(inset, inset, sizePx - inset, sizePx - inset)
            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = PorterDuffColorFilter(glyphColor, PorterDuff.Mode.SRC_IN)
                maskFilter = BlurMaskFilter((sizePx * 0.06f).coerceAtLeast(2f), BlurMaskFilter.Blur.NORMAL)
                alpha = 205
            }
            val secondaryGlow = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = PorterDuffColorFilter(resolvedAccent, PorterDuff.Mode.SRC_IN)
                maskFilter = BlurMaskFilter((sizePx * 0.026f).coerceAtLeast(1.5f), BlurMaskFilter.Blur.NORMAL)
                alpha = 180
            }
            val hotCore = ColorUtils.blendARGB(glyphColor, android.graphics.Color.WHITE, 0.36f)
            canvas.drawBitmap(glyph.mask, null, dst, glowPaint)
            canvas.drawBitmap(glyph.mask, null, dst, secondaryGlow)
            drawCleanMaskGlyph(canvas, glyph, hotCore, dst)
            glyph.mask.recycle()
            return out
        }

        // Neon obsidian fallback: dark monochrome tinted toward neon hue.
        val raw = renderOriginalIconAsIs(drawable, sizePx, useCustomShape)
        val inset = sizePx * 0.14f
        canvas.drawBitmap(
            raw, null, RectF(inset, inset, sizePx - inset, sizePx - inset),
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0.28f) })
                alpha = 205
            }
        )
        canvas.drawRect(
            0f, 0f, sizePx.toFloat(), sizePx.toFloat(),
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ColorUtils.setAlphaComponent(glyphColor, 34)
                xfermode = android.graphics.PorterDuffXfermode(PorterDuff.Mode.SCREEN)
            }
        )
        return out
    }

    /**
     * Genuine layered sandblasted Frosted glass icon:
     * semi-translucent milky frost base + micro-grain texture + diagonal specular glass sheen +
     * recessed etched glyph floating inside the glass plate.
     */
    private fun renderGlassIconBitmap(
        drawable: Drawable,
        backgroundColor: Int,
        glyphColor: Int,
        sizePx: Int,
        useCustomShape: Boolean = true
    ): Bitmap {
        val isLightGlass = ColorUtils.calculateLuminance(backgroundColor) > 0.45
        val glyph = extractUnifiedGlyphMask(drawable, sizePx)
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        // Semi-translucent frost base lets live wallpaper hue breathe softly through the icon tile.
        val baseTop = if (isLightGlass) {
            ColorUtils.setAlphaComponent(ColorUtils.blendARGB(backgroundColor, android.graphics.Color.WHITE, 0.45f), 178)
        } else {
            ColorUtils.setAlphaComponent(ColorUtils.blendARGB(backgroundColor, android.graphics.Color.WHITE, 0.28f), 146)
        }
        val baseMid = if (isLightGlass) {
            ColorUtils.setAlphaComponent(backgroundColor, 140)
        } else {
            ColorUtils.setAlphaComponent(backgroundColor, 112)
        }
        val baseBottom = if (isLightGlass) {
            ColorUtils.setAlphaComponent(ColorUtils.blendARGB(backgroundColor, 0xFFB8C7DC.toInt(), 0.28f), 158)
        } else {
            ColorUtils.setAlphaComponent(ColorUtils.blendARGB(backgroundColor, 0xFF0A0F18.toInt(), 0.35f), 136)
        }
        val frostGrad = LinearGradient(
            0f, 0f, sizePx.toFloat(), sizePx.toFloat(),
            intArrayOf(baseTop, baseMid, baseBottom),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, sizePx.toFloat(), sizePx.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = frostGrad
        })

        // Diagonal glossy glass reflection band across upper-left facet.
        val sheenGrad = LinearGradient(
            0f, 0f, sizePx * 0.85f, sizePx * 0.85f,
            intArrayOf(
                ColorUtils.setAlphaComponent(android.graphics.Color.WHITE, if (isLightGlass) 115 else 72),
                ColorUtils.setAlphaComponent(android.graphics.Color.WHITE, if (isLightGlass) 28 else 16),
                android.graphics.Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.36f, 0.72f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, sizePx.toFloat(), sizePx.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = sheenGrad
        })

        // Subtle deterministic sandblasted micro-grain texture so the tile reads unmistakably as frosted glass.
        canvas.drawBitmap(getFrostGrainBitmap(sizePx), 0f, 0f, Paint().apply {
            alpha = if (isLightGlass) 20 else 24
        })

        if (glyph != null) {
            val inset = if (glyph.fromExplicitMonochrome) sizePx * 0.16f else sizePx * 0.21f
            val dst = RectF(inset, inset, sizePx - inset, sizePx - inset)

            // Soft recessed glass depth shadow behind etched glyph.
            val depthOffset = (sizePx * 0.016f).coerceAtLeast(1.5f)
            val depthDst = RectF(dst.left, dst.top + depthOffset, dst.right, dst.bottom + depthOffset)
            val depthColor = if (isLightGlass) {
                ColorUtils.setAlphaComponent(android.graphics.Color.WHITE, 128)
            } else {
                ColorUtils.setAlphaComponent(android.graphics.Color.BLACK, 110)
            }
            canvas.drawBitmap(
                glyph.mask, null, depthDst,
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    colorFilter = PorterDuffColorFilter(depthColor, PorterDuff.Mode.SRC_IN)
                    maskFilter = BlurMaskFilter((sizePx * 0.022f).coerceAtLeast(1.5f), BlurMaskFilter.Blur.NORMAL)
                }
            )

            // Etched translucent glyph floating inside the frosted tile.
            val etchedInk = ColorUtils.setAlphaComponent(glyphColor, if (isLightGlass) 220 else 232)
            drawCleanMaskGlyph(canvas, glyph, etchedInk, dst)
            glyph.mask.recycle()
            return out
        }

        // Frosted glass lens fallback for complex icons: desaturated artwork diffused behind a milky glaze.
        val raw = renderOriginalIconAsIs(drawable, sizePx, useCustomShape)
        val inset = sizePx * 0.14f
        canvas.drawBitmap(
            raw, null, RectF(inset, inset, sizePx - inset, sizePx - inset),
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0.32f) })
                alpha = 185
            }
        )
        canvas.drawRect(0f, 0f, sizePx.toFloat(), sizePx.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = sheenGrad
        })
        return out
    }

    private fun drawCleanMaskGlyph(
        canvas: Canvas,
        glyph: UnifiedGlyphMask,
        color: Int,
        dst: RectF
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN)
        }
        canvas.drawBitmap(glyph.mask, null, dst, paint)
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

        val scaledRaw = if (raw.width != targetSizePx || raw.height != targetSizePx || raw.config == Bitmap.Config.HARDWARE) {
            val soft = Bitmap.createBitmap(targetSizePx, targetSizePx, Bitmap.Config.ARGB_8888)
            Canvas(soft).drawBitmap(
                raw,
                null,
                RectF(0f, 0f, targetSizePx.toFloat(), targetSizePx.toFloat()),
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            )
            soft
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

        runCatching {
            res.assets.open("appfilter.xml").use { stream ->
                return AppFilterParser.parse(stream)
            }
        }

        val xmlResId = res.getIdentifier("appfilter", "xml", packPackage)
        if (xmlResId != 0) {
            return parseXmlResource(res.getXml(xmlResId))
        }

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
        private val frostGrainCache = ConcurrentHashMap<Int, Bitmap>()

        private fun getFrostGrainBitmap(sizePx: Int): Bitmap {
            frostGrainCache[sizePx]?.let { return it }
            val pixels = IntArray(sizePx * sizePx)
            var seed = 0x5F3759DF
            for (i in pixels.indices) {
                seed = seed * 1664525 + 1013904223
                val lum = (seed ushr 24) and 0xFF
                pixels[i] = (0xFF shl 24) or (lum shl 16) or (lum shl 8) or lum
            }
            return Bitmap.createBitmap(pixels, sizePx, sizePx, Bitmap.Config.ARGB_8888).also {
                frostGrainCache[sizePx] = it
            }
        }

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
