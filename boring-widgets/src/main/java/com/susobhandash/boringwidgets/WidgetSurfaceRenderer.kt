package com.susobhandash.boringwidgets

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.RectF
import android.graphics.Shader
import android.util.LruCache
import kotlin.math.roundToInt

/**
 * Renders self-contained widget card surfaces for all 6 BoringWidgets themes.
 * Uses exact widget aspect dimensions so rounded corners, diagonal specular glass rims,
 * frosted micro-grain, Nothing dot-matrix + status dot, and Neon edge blooms stay crisp
 * in any Android AppWidget host without referencing external launcher assets.
 */
internal object WidgetSurfaceRenderer {
    private data class SurfaceCacheKey(
        val theme: Look,
        val isLight: Boolean,
        val opacity: Int,
        val surfaceColor: Int,
        val accentColor: Int,
        val ambientPrimary: Int,
        val ambientSecondary: Int,
        val widthBucket: Int,
        val heightBucket: Int
    )

    private val surfaceCache = object : LruCache<SurfaceCacheKey, Bitmap>(28) {
        override fun sizeOf(key: SurfaceCacheKey, value: Bitmap): Int = 1
    }

    internal const val DEFAULT_FROSTED_OPACITY = 18
    internal const val LEGACY_V10_FROSTED_OPACITY = 34
    internal const val LEGACY_AUTO_FROSTED_OPACITY = 78

    /**
     * Converts Frosted user opacity (0..100) into a single unified smoky glass veil alpha (0..224).
     * At the 18% default, Frosted renders a ~18% translucent smoked veil paired with high-contrast white ink.
     */
    @Suppress("UNUSED_PARAMETER")
    fun frostedVeilAlpha(opacity: Int, isLight: Boolean = false): Int {
        val clamped = opacity.coerceIn(0, 100)
        if (clamped == 0) return 0
        return (8f + ((clamped / 100f) * 216f)).roundToInt().coerceIn(0, 224)
    }

    private fun diffuseAmbientTone(argb: Int): Int {
        val hsv = FloatArray(3)
        Color.colorToHSV(argb, hsv)
        hsv[1] = (hsv[1] * 0.62f).coerceIn(0f, 0.58f)
        hsv[2] = hsv[2].coerceIn(0.18f, 0.72f)
        return Color.HSVToColor(hsv)
    }

    private fun readAmbientColors(context: Context): Pair<Int, Int> {
        if (context is PreviewContext) {
            return 0xFF56687E.toInt() to 0xFF7B574B.toInt()
        }
        val colors: WallpaperColors? = runCatching {
            WallpaperManager.getInstance(context).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
        }.getOrNull()
        val p = colors?.primaryColor?.toArgb()?.let(::diffuseAmbientTone) ?: 0xFF283242.toInt()
        val s = colors?.secondaryColor?.toArgb()?.let(::diffuseAmbientTone) ?: p
        return p to s
    }

    fun renderCardSurface(
        context: Context,
        style: WidgetStyle,
        surfaceColor: Int,
        widthDp: Float,
        heightDp: Float
    ): Bitmap {
        val wDp = widthDp.coerceIn(56f, 440f)
        val hDp = heightDp.coerceIn(44f, 440f)
        val (ambPrimary, ambSecondary) = if (style.frosted) readAmbientColors(context) else (0 to 0)
        val key = SurfaceCacheKey(
            theme = style.theme,
            isLight = style.isLight,
            opacity = style.spec.opacity,
            surfaceColor = surfaceColor,
            accentColor = style.accent,
            ambientPrimary = ambPrimary,
            ambientSecondary = ambSecondary,
            widthBucket = (wDp / 4f).roundToInt(),
            heightBucket = (hDp / 4f).roundToInt()
        )
        surfaceCache.get(key)?.takeUnless { it.isRecycled }?.let { return it }

        val maxSideDp = maxOf(wDp, hDp)
        val scale = minOf(1.6f, 360f / maxSideDp).coerceAtLeast(1.0f)
        val wPx = (wDp * scale).roundToInt().coerceAtLeast(32)
        val hPx = (hDp * scale).roundToInt().coerceAtLeast(32)

        val bmp = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
        bmp.density = (160f * scale).roundToInt()
        val canvas = Canvas(bmp)
        val cornerDp = if (style.fluid) 28f else 24f
        val cornerPx = cornerDp * scale
        val inset = if (style.neon) 2.2f * scale else 0.7f * scale
        val cardRect = RectF(inset, inset, wPx - inset, hPx - inset)

        val opacityFrac = (style.spec.opacity.coerceIn(0, 100) / 100f)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val clipSave = canvas.save()
        val clipPath = android.graphics.Path().apply {
            addRoundRect(cardRect, cornerPx, cornerPx, android.graphics.Path.Direction.CW)
        }
        canvas.clipPath(clipPath)

        when (style.theme) {
            Look.Frosted -> {
                val veilAlpha = frostedVeilAlpha(style.spec.opacity, style.isLight)
                if (veilAlpha > 0) {
                    val baseR = Color.red(surfaceColor)
                    val baseG = Color.green(surfaceColor)
                    val baseB = Color.blue(surfaceColor)
                    val mixTop = blendColors(Color.rgb(baseR, baseG, baseB), ambPrimary, 0.14f)
                    val mixBot = blendColors(Color.rgb(baseR, baseG, baseB), ambSecondary, 0.12f)
                    fillPaint.shader = LinearGradient(
                        0f, 0f, wPx.toFloat(), hPx.toFloat(),
                        intArrayOf(
                            withAlpha(mixTop, (veilAlpha * 0.90f).roundToInt().coerceIn(0, 255)),
                            withAlpha(surfaceColor, veilAlpha),
                            withAlpha(mixBot, (veilAlpha * 1.04f).roundToInt().coerceIn(0, 255))
                        ),
                        floatArrayOf(0f, 0.5f, 1f),
                        Shader.TileMode.CLAMP
                    )
                    canvas.drawRect(cardRect, fillPaint)
                    fillPaint.shader = null
                }

                if (style.spec.opacity > 0) {
                    // Silky grain-free top-left crystal highlight sheen matching unified frosted glass
                    val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(
                            0f, 0f, wPx.toFloat(), hPx.toFloat(),
                            intArrayOf(0x1CFFFFFF, 0x05FFFFFF, 0x0A080C12),
                            floatArrayOf(0f, 0.45f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(cardRect, sheenPaint)
                }
            }

            Look.Nothing -> {
                val baseAlpha = (246f * opacityFrac).roundToInt().coerceIn(0, 255)
                fillPaint.color = withAlpha(surfaceColor, baseAlpha)
                canvas.drawRect(cardRect, fillPaint)
                if (style.spec.opacity > 12) {
                    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = if (style.isLight) 0x1C0E0E10 else 0x24FFFFFF
                    }
                    val step = 10.5f * scale
                    val rad = 0.95f * scale
                    var y = step / 2f
                    while (y < hPx) {
                        var x = step / 2f
                        while (x < wPx) {
                            canvas.drawCircle(x, y, rad, dotPaint)
                            x += step
                        }
                        y += step
                    }
                    val redDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = 0xFFD71921.toInt()
                    }
                    canvas.drawCircle(wPx - 11f * scale, 11f * scale, 2.5f * scale, redDotPaint)
                }
            }

            Look.Neon -> {
                val alpha = ((if (style.spec.opacity == 100) 226f else 235f * opacityFrac)).roundToInt().coerceIn(0, 255)
                val topMix = blendColors(surfaceColor, style.accent, 0.10f)
                fillPaint.shader = LinearGradient(
                    0f, 0f, 0f, hPx.toFloat(),
                    withAlpha(topMix, alpha),
                    withAlpha(surfaceColor, alpha),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(cardRect, fillPaint)
                fillPaint.shader = null
            }

            Look.Fluid -> {
                val alpha = (240f * opacityFrac).roundToInt().coerceIn(0, 255)
                val topTint = blendColors(surfaceColor, style.accent, if (style.isLight) 0.12f else 0.16f)
                fillPaint.shader = LinearGradient(
                    0f, 0f, wPx.toFloat(), hPx.toFloat(),
                    withAlpha(topTint, alpha),
                    withAlpha(surfaceColor, alpha),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(cardRect, fillPaint)
                fillPaint.shader = null
            }

            Look.Minimalist -> {
                val alpha = (232f * opacityFrac).roundToInt().coerceIn(0, 255)
                val topTone = blendColors(surfaceColor, if (style.isLight) Color.WHITE else 0xFF28282E.toInt(), 0.22f)
                fillPaint.shader = LinearGradient(
                    0f, 0f, 0f, hPx.toFloat(),
                    withAlpha(topTone, alpha),
                    withAlpha(surfaceColor, alpha),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(cardRect, fillPaint)
                fillPaint.shader = null
            }

            Look.Material -> {
                val alpha = (242f * opacityFrac).roundToInt().coerceIn(0, 255)
                fillPaint.color = withAlpha(surfaceColor, alpha)
                canvas.drawRect(cardRect, fillPaint)
            }
        }
        canvas.restoreToCount(clipSave)

        // Outer border / luminous rim drawn cleanly around cardRect
        if (style.spec.opacity > 0 || style.neon) {
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                strokeWidth = 0.9f * scale
            }
            when (style.theme) {
                Look.Frosted -> {
                    borderPaint.shader = LinearGradient(
                        0f, 0f, wPx.toFloat(), hPx.toFloat(),
                        intArrayOf(0x6EFFFFFF, 0x22FFFFFF, 0x1AFFFFFF, 0x44FFFFFF),
                        floatArrayOf(0f, 0.36f, 0.68f, 1f),
                        Shader.TileMode.CLAMP
                    )
                    canvas.drawRoundRect(cardRect, cornerPx, cornerPx, borderPaint)
                }

                Look.Neon -> {
                    val outerGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        this.style = Paint.Style.STROKE
                        strokeWidth = 2.6f * scale
                        color = withAlpha(style.accent, 84)
                        maskFilter = BlurMaskFilter(3.5f * scale, BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.drawRoundRect(cardRect, cornerPx, cornerPx, outerGlow)
                    val hotCore = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        this.style = Paint.Style.STROKE
                        strokeWidth = 1.15f * scale
                        color = withAlpha(blendColors(style.accent, Color.WHITE, 0.32f), 196)
                    }
                    canvas.drawRoundRect(cardRect, cornerPx, cornerPx, hotCore)
                }

                Look.Nothing -> {
                    borderPaint.color = if (style.isLight) 0x36000000 else 0x42FFFFFF
                    canvas.drawRoundRect(cardRect, cornerPx, cornerPx, borderPaint)
                }

                Look.Minimalist -> {
                    borderPaint.shader = LinearGradient(
                        0f, 0f, 0f, hPx.toFloat(),
                        if (style.isLight) 0x28000000 else 0x30FFFFFF,
                        if (style.isLight) 0x10000000 else 0x12FFFFFF,
                        Shader.TileMode.CLAMP
                    )
                    canvas.drawRoundRect(cardRect, cornerPx, cornerPx, borderPaint)
                }

                Look.Material -> {
                    borderPaint.color = if (style.isLight) 0x24000000 else 0x2AFFFFFF
                    canvas.drawRoundRect(cardRect, cornerPx, cornerPx, borderPaint)
                }

                Look.Fluid -> {
                    borderPaint.shader = LinearGradient(
                        0f, 0f, wPx.toFloat(), hPx.toFloat(),
                        withAlpha(style.accent, 150),
                        withAlpha(style.accent, 65),
                        Shader.TileMode.CLAMP
                    )
                    canvas.drawRoundRect(cardRect, cornerPx, cornerPx, borderPaint)
                }
            }
        }

        // Preserve pure-transparent shortcut if 0% opacity non-neon
        if (style.spec.opacity == 0 && !style.neon) {
            bmp.eraseColor(Color.TRANSPARENT)
            Canvas(bmp).drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
        }

        surfaceCache.put(key, bmp)
        return bmp
    }

    private fun withAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

    private fun blendColors(c1: Int, c2: Int, ratio: Float): Int {
        val r = ratio.coerceIn(0f, 1f)
        val inv = 1f - r
        return Color.rgb(
            (Color.red(c1) * inv + Color.red(c2) * r).roundToInt().coerceIn(0, 255),
            (Color.green(c1) * inv + Color.green(c2) * r).roundToInt().coerceIn(0, 255),
            (Color.blue(c1) * inv + Color.blue(c2) * r).roundToInt().coerceIn(0, 255)
        )
    }
}
