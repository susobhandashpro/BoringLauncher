package com.susobhandash.boringlauncher.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.susobhandash.boringlauncher.core.model.FolderShapePreset
import com.susobhandash.boringlauncher.core.model.IconShapePreset
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

/**
 * Superellipse (squircle) shape for smooth modern app icons.
 */
private val SquircleShape: Shape = GenericShape { size, _ ->
    val rx = size.width / 2f
    val ry = size.height / 2f
    val n = 3.2
    val steps = 48
    for (i in 0..steps) {
        val theta = (2.0 * PI * i) / steps
        val cosT = cos(theta)
        val sinT = sin(theta)
        val x = rx + rx * sign(cosT).toFloat() * abs(cosT).pow(2.0 / n).toFloat()
        val y = ry + ry * sign(sinT).toFloat() * abs(sinT).pow(2.0 / n).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private val TeardropShape: Shape = RoundedCornerShape(
    topStartPercent = 50,
    topEndPercent = 50,
    bottomStartPercent = 50,
    bottomEndPercent = 12
)

private val PebbleShape: Shape = RoundedCornerShape(
    topStartPercent = 40,
    topEndPercent = 55,
    bottomStartPercent = 52,
    bottomEndPercent = 36
)

private val ArchShape: Shape = RoundedCornerShape(
    topStartPercent = 50,
    topEndPercent = 50,
    bottomStartPercent = 18,
    bottomEndPercent = 18
)

private val CloverShape: Shape = GenericShape { size, _ ->
    val cx = size.width / 2f
    val cy = size.height / 2f
    val rx = size.width / 2f
    val ry = size.height / 2f
    val steps = 96
    for (i in 0..steps) {
        val theta = (2.0 * PI * i) / steps
        // Normalize to the peak of the sampled four-lobe curve on each axis.
        val modulation = (0.87 - 0.13 * cos(4.0 * theta)) / 0.8104558922
        val x = cx + (rx * modulation * cos(theta)).toFloat()
        val y = cy + (ry * modulation * sin(theta)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private val FlowerShape: Shape = GenericShape { size, _ ->
    val cx = size.width / 2f
    val cy = size.height / 2f
    val rx = size.width / 2f
    val ry = size.height / 2f
    val steps = 96
    for (i in 0..steps) {
        val theta = (2.0 * PI * i) / steps
        val modulation = 0.91 + 0.09 * cos(8.0 * theta)
        val x = cx + (rx * modulation * cos(theta)).toFloat()
        val y = cy + (ry * modulation * sin(theta)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private val HexagonShape: Shape = GenericShape { size, _ ->
    val cx = size.width / 2f
    val cy = size.height / 2f
    val rx = size.width / 2f
    val ry = size.height / 2f
    // Compensate for the inset at the midpoint of each rounded tip.
    val roundFrac = 0.18f
    val verts = Array(6) { idx ->
        val angle = (idx * 60.0 - 90.0) * (PI / 180.0)
        (cx + rx * cos(angle).toFloat() / cos(PI / 6).toFloat()) to (cy + ry * sin(angle).toFloat() / (1f - roundFrac / 4f))
    }
    for (i in 0 until 6) {
        val prev = verts[(i + 5) % 6]
        val curr = verts[i]
        val next = verts[(i + 1) % 6]
        val startX = curr.first + (prev.first - curr.first) * roundFrac
        val startY = curr.second + (prev.second - curr.second) * roundFrac
        val endX = curr.first + (next.first - curr.first) * roundFrac
        val endY = curr.second + (next.second - curr.second) * roundFrac
        if (i == 0) moveTo(startX, startY) else lineTo(startX, startY)
        quadraticTo(curr.first, curr.second, endX, endY)
    }
    close()
}

/**
 * Resolves the Compose [Shape] used to clip app icons across the launcher.
 */
fun IconShapePreset.toComposeShape(): Shape = when (this) {
    IconShapePreset.DEFAULT -> RectangleShape
    IconShapePreset.CIRCLE -> CircleShape
    IconShapePreset.SQUIRCLE -> SquircleShape
    IconShapePreset.ROUNDED_SQUARE -> RoundedCornerShape(24)
    IconShapePreset.TEARDROP -> TeardropShape
    IconShapePreset.PEBBLE -> PebbleShape
}

/**
 * Resolves the Compose [Shape] for a folder container on Home/Dock.
 */
fun FolderShapePreset.toComposeShape(isExpandedFootprint: Boolean): Shape = when (this) {
    FolderShapePreset.ROUNDED -> RoundedCornerShape(if (isExpandedFootprint) 24.dp else 18.dp)
    FolderShapePreset.SQUIRCLE -> SquircleShape
    FolderShapePreset.CIRCLE -> CircleShape
    FolderShapePreset.PILL -> RoundedCornerShape(percent = 50)
    FolderShapePreset.TEARDROP -> TeardropShape
    FolderShapePreset.PEBBLE -> PebbleShape
    FolderShapePreset.CLOVER -> CloverShape
    FolderShapePreset.ARCH -> ArchShape
    FolderShapePreset.FLOWER -> FlowerShape
    FolderShapePreset.HEXAGON -> HexagonShape
    FolderShapePreset.CUT_CORNER -> CutCornerShape(if (isExpandedFootprint) 18.dp else 12.dp)
    FolderShapePreset.SHARP -> RoundedCornerShape(6.dp)
}
