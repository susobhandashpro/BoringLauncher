package com.susobhandash.boringwidgets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.util.LruCache

/** Hand-fitted LED masks keep switches legible at the launcher's 13 × 13 pitch. */
internal object NothingPucks {
    private const val SIZE = 144
    private data class Key(val control: Control, val glyph: AudioGlyph?, val mode: ControlMode)
    private val cache = LruCache<Key, Bitmap>(16)
    fun draw(context: Context, item: ControlPresentation, style: WidgetStyle? = null): Bitmap? {
        if (item.control == Control.EMPTY) return null
        val key = Key(item.control, item.audioGlyph, item.mode)
        if (style != null && style.spec != Appearance()) return render(context, key, style)
        return cache.get(key) ?: render(context, key).also { cache.put(key, it) }
    }

    fun accent(control: Control) = when (control) {
        Control.TORCH -> R.color.bw_peach
        Control.MEDIA_MUTE, Control.DND -> R.color.bw_rose
        Control.AUTO_BRIGHTNESS, Control.RING -> R.color.bw_mint
        else -> R.color.bw_blue
    }

    private fun render(context: Context, key: Key, style: WidgetStyle? = null): Bitmap {
        val bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val active = key.mode == ControlMode.ACTIVE
        val disabled = key.mode == ControlMode.UNAVAILABLE
        val center = SIZE / 2f
        val step = 6.9f
        // Keep the illuminated shape distinct from the matte key without a heavy outer rim.
        val accent = style?.accent ?: context.getColor(accent(key.control))
        paint.color = when {
            style?.frosted == true -> style.badgeContainer
            style?.isLight == true -> 0xffdedee5.toInt()
            else -> context.getColor(R.color.bw_panel)
        }
        if (style?.material == true) {
            paint.color = accent
            paint.alpha = if (active) 65 else 22
            canvas.drawRoundRect(2f, 2f, 142f, 142f, 44f, 44f, paint)
        } else if (style?.minimal != true) {
            canvas.drawCircle(center, center, center - 1, paint)
            if (active) {
                paint.color = accent
                paint.alpha = if (style?.frosted == true) 52 else 25
                canvas.drawCircle(center, center, center - 1, paint)
            }
        }
        val recess = context.getColor(R.color.bw_track)
        val ink = when {
            key.mode == ControlMode.ACCESS -> style?.secondary ?: context.getColor(R.color.bw_secondary)
            disabled -> context.getColor(R.color.bw_silver)
            active -> accent
            else -> style?.ink ?: context.getColor(R.color.bw_ink)
        }
        for (row in 0..12) for (col in 0..12) {
            // Keep the corner cells clear of the circular rim.
            val x = col - 6
            val y = row - 6
            if (x * x + y * y > 68) continue
            val on = lit(key, row, col)
            if (style?.material == true || style?.minimal == true) {
                if (!on) continue
                paint.color = ink
                val weight = if (style.material) 7f else 4f
                paint.strokeWidth = weight
                paint.strokeCap = Paint.Cap.ROUND
                val px = center + x * step
                val py = center + y * step
                canvas.drawCircle(px, py, weight / 2, paint)
                for (dc in -1..1) {
                    if (row > 0 && col + dc in 0..12 && lit(key, row - 1, col + dc))
                        canvas.drawLine(px, py, px + dc * step, py - step, paint)
                }
                if (col > 0 && lit(key, row, col - 1)) canvas.drawLine(px, py, px - step, py, paint)
                continue
            }
            paint.color = if (on) ink else recess
            canvas.drawCircle(center + x * step, center + y * step, if (on) 3.0f else 1.05f, paint)
        }
        // Small second cue for the active state, independent of colour.
        if (active) {
            paint.color = ink
            canvas.drawRoundRect(59f, 125f, 85f, 130f, 2f, 2f, paint)
        }
        if (key.mode == ControlMode.ACCESS) {
            paint.color = context.getColor(R.color.bw_peach)
            canvas.drawCircle(122f, 118f, 21f, paint)
            paint.color = context.getColor(R.color.bw_base)
            canvas.drawRoundRect(112f, 116f, 132f, 130f, 3f, 3f, paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 4f
            canvas.drawArc(116f, 106f, 128f, 126f, 180f, 180f, false, paint)
        }
        return bitmap
    }

    private fun lit(key: Key, row: Int, col: Int): Boolean {
        fun mask(rows: List<String>) = rows[row][col] == '#'
        fun cross(cx: Int) = (row == 6 && col in cx-2..cx+2) ||
            (col == cx && row in 4..8 && key.control in up)
        return when (key.glyph) {
            AudioGlyph.VIBRATE -> mask(vibrate)
            AudioGlyph.MUTED -> if (col < 7) mask(speaker)
                else col >= 8 && (col - row == 4 || col + row == 16)
            AudioGlyph.SILENT -> (row == col && row in 1..11) ||
                (kotlin.math.abs(row - col) >= 2 && mask(ring))
            null -> when (key.control) {
                Control.TORCH -> mask(torch)
                Control.RINGER, Control.RING -> mask(ring)
                Control.VIBRATE -> mask(vibrate)
                Control.SILENT -> (row == col && row in 1..11) || (kotlin.math.abs(row - col) >= 2 && mask(ring))
                Control.DND -> mask(moon)
                Control.MEDIA_MUTE -> mask(speaker)
                Control.MEDIA_DOWN, Control.MEDIA_UP -> if (col < 7) mask(speaker) else cross(10)
                Control.BRIGHTNESS_DOWN, Control.BRIGHTNESS_UP -> mask(sun) || cross(6)
                Control.AUTO_BRIGHTNESS -> mask(auto)
                Control.EMPTY -> false
            }
        }
    }

    private val up = setOf(Control.MEDIA_UP, Control.BRIGHTNESS_UP)
    private val torch = listOf(
        "..#########..",
        "..#.......#..",
        "..#########..",
        "..#.......#..",
        "...#.....#...",
        "....#...#....",
        "....#...#....",
        "....#.#.#....",
        "....#.#.#....",
        "....#...#....",
        "....#...#....",
        "....#...#....",
        "....#####....",
    )
    private val speaker = listOf(
        ".............",
        "......#..#...",
        ".....##...#..",
        "....#.#.#..#.",
        ".###..#..#..#",
        ".#....#..#..#",
        ".#....#..#..#",
        ".#....#..#..#",
        ".###..#..#..#",
        "....#.#.#..#.",
        ".....##...#..",
        "......#..#...",
        ".............",
    )
    private val ring = listOf(
        "......#......",
        "....#####....",
        "...##...##...",
        "..##.....##..",
        "..#.......#..",
        "..#.......#..",
        "..#.......#..",
        "..#.......#..",
        ".#.........#.",
        ".###########.",
        ".............",
        "....#...#....",
        ".....###.....",
    )
    private val vibrate = listOf(
        ".............",
        "....#####....",
        "...#.....#...",
        ".#.#.....#.#.",
        "#..#.....#..#",
        ".#.#.....#.#.",
        "...#.....#...",
        ".#.#.....#.#.",
        "#..#.....#..#",
        ".#.#..#..#.#.",
        "...#.....#...",
        "....#####....",
        ".............",
    )
    private val auto = listOf(
        "......#......",
        "..#.......#..",
        "...#.....#...",
        "......#......",
        ".....#.#.....",
        ".....#.#.....",
        "##..#...#..##",
        "....#####....",
        "...#.....#...",
        "...#.....#...",
        "..#.......#..",
        "......#......",
        "......#......",
    )
    private val sun = listOf(
        "......#......",
        "..#.......#..",
        "......#......",
        "....##.##....",
        "...#.....#...",
        "...#.....#...",
        "#.#.......#.#",
        "...#.....#...",
        "...#.....#...",
        "....##.##....",
        "......#......",
        "..#.......#..",
        "......#......",
    )
    private val moon = listOf(
        ".....###.....",
        "...######....",
        "..#####......",
        ".#####.......",
        ".####........",
        "####.........",
        "####.........",
        "####.........",
        ".####........",
        ".#####.......",
        "..#####......",
        "...######....",
        ".....###.....",
    )
}
