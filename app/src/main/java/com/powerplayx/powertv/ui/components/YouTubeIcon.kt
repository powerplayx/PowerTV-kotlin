package com.powerplayx.powertv.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * YouTube-style rounded play badge used by the guide's icon-only filter.
 * The triangle is a cut-out (even-odd fill) so the button tint shows through.
 */
val YouTubeBadgeIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "YouTubeBadge",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            fill = SolidColor(Color.Black),
            pathFillType = PathFillType.EvenOdd,
        ) {
            moveTo(5f, 4.5f)
            lineTo(19f, 4.5f)
            curveTo(21f, 4.5f, 22f, 6f, 22f, 7.5f)
            lineTo(22f, 16.5f)
            curveTo(22f, 18f, 21f, 19.5f, 19f, 19.5f)
            lineTo(5f, 19.5f)
            curveTo(3f, 19.5f, 2f, 18f, 2f, 16.5f)
            lineTo(2f, 7.5f)
            curveTo(2f, 6f, 3f, 4.5f, 5f, 4.5f)
            close()
            moveTo(10f, 8f)
            lineTo(16f, 12f)
            lineTo(10f, 16f)
            close()
        }
    }.build()
}
