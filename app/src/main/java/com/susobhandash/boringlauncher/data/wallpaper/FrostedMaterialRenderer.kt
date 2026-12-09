package com.susobhandash.boringlauncher.data.wallpaper

import android.graphics.Bitmap
import com.susobhandash.boringlauncher.core.model.FrostedContrastSolver
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Prepares a diffused glass material from an already blurred source, on WallpaperEngine's IO path.
 * A local luminosity floor/ceiling protects ink while retaining broad spatial colour variation.
 * Unlike a uniform protective scrim, a bright patch does not darken every pixel in the panel.
 * No image analysis or allocation is performed in the Compose drawing pass.
 */
internal object FrostedMaterialRenderer {
    private val linear = FloatArray(256) { value ->
        val c = value / 255f
        if (c <= 0.04045f) c / 12.92f else ((c + 0.055f) / 1.055f).pow(2.4f)
    }
    private val encoded = IntArray(4097) { value ->
        val c = value / 4096f
        val srgb = if (c <= 0.0031308f) c * 12.92f else 1.055f * c.pow(1f / 2.4f) - 0.055f
        (srgb * 255).roundToInt().coerceIn(0, 255)
    }

    fun prepare(blurred: Bitmap, light: Boolean, scrimAlpha: Float): Bitmap {
        val pixels = IntArray(blurred.width * blurred.height)
        blurred.getPixels(pixels, 0, blurred.width, 0, 0, blurred.width, blurred.height)
        val displayScale = 1f - scrimAlpha.coerceIn(0f, .55f)
        fun channel(value: Int): Float = linear[(value * displayScale).roundToInt().coerceIn(0, 255)]
        fun encode(c: Float): Int = encoded[(c.coerceIn(0f, 1f) * 4096).roundToInt()]
        for (i in pixels.indices) {
            val pixel = pixels[i]
            var r = channel((pixel ushr 16) and 255)
            var g = channel((pixel ushr 8) and 255)
            var b = channel(pixel and 255)
            // A thin colourless film gives the material a surface, without an opaque base panel.
            val film = 0.008f // Same thin film in both families; light glass must not become milk.
            r += (1f - r) * film
            g += (1f - g) * film
            b += (1f - b) * film
            val luminance = .2126f * r + .7152f * g + .0722f * b
            if (light && luminance < FrostedContrastSolver.LIGHT_MIN_LUMINANCE) {
                val lift = (FrostedContrastSolver.LIGHT_MIN_LUMINANCE - luminance) / (1f - luminance)
                r += (1f - r) * lift
                g += (1f - g) * lift
                b += (1f - b) * lift
            } else if (!light && luminance > .10f) {
                val compression = .10f / luminance
                r *= compression
                g *= compression
                b *= compression
            }
            pixels[i] = (0xFF shl 24) or (encode(r) shl 16) or (encode(g) shl 8) or encode(b)
        }
        return Bitmap.createBitmap(pixels, blurred.width, blurred.height, Bitmap.Config.ARGB_8888)
    }
}
