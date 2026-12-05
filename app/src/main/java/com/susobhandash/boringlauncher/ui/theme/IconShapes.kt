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

/**
 * Resolves the Compose [Shape] used to clip app icons across the launcher.
 */
fun IconShapePreset.toComposeShape(): Shape = when (this) {
    IconShapePreset.DEFAULT -> RectangleShape
    IconShapePreset.CIRCLE -> CircleShape
    IconShapePreset.SQUIRCLE -> SquircleShape
    IconShapePreset.ROUNDED_SQUARE -> RoundedCornerShape(24)
    IconShapePreset.TEARDROP -> RoundedCornerShape(
        topStartPercent = 50,
        topEndPercent = 50,
        bottomStartPercent = 50,
        bottomEndPercent = 12
    )
    IconShapePreset.PEBBLE -> RoundedCornerShape(
        topStartPercent = 40,
        topEndPercent = 55,
        bottomStartPercent = 52,
        bottomEndPercent = 36
    )
}

/**
 * Resolves the Compose [Shape] for a folder container on Home/Dock.
 */
fun FolderShapePreset.toComposeShape(isExpandedFootprint: Boolean): Shape = when (this) {
    FolderShapePreset.ROUNDED -> RoundedCornerShape(if (isExpandedFootprint) 24.dp else 18.dp)
    FolderShapePreset.SQUIRCLE -> SquircleShape
    FolderShapePreset.CIRCLE -> if (isExpandedFootprint) RoundedCornerShape(44.dp) else CircleShape
    FolderShapePreset.PILL -> RoundedCornerShape(30.dp)
    FolderShapePreset.CUT_CORNER -> CutCornerShape(if (isExpandedFootprint) 18.dp else 12.dp)
    FolderShapePreset.SHARP -> RoundedCornerShape(6.dp)
}
