package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Single uniform icon system locked to 1.75dp stroke width, rounded caps/joins, 24x24 viewport.
 * Ensures strict visual consistency across every screen with zero mixed icon libraries.
 */
object WardIcons {
    private const val STROKE = 1.75f

    private fun buildIcon(name: String, block: PathBuilder.() -> Unit): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = STROKE,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block
        ).build()
    }

    val Search: ImageVector by lazy {
        buildIcon("ward_search") {
            // Circle centered at (11, 11) r=6.5
            moveTo(17.5f, 11f)
            arcToRelative(6.5f, 6.5f, 0f, true, true, -13f, 0f)
            arcToRelative(6.5f, 6.5f, 0f, true, true, 13f, 0f)
            // Handle
            moveTo(15.8f, 15.8f)
            lineTo(20f, 20f)
        }
    }

    val Close: ImageVector by lazy {
        buildIcon("ward_close") {
            moveTo(7f, 7f)
            lineTo(17f, 17f)
            moveTo(17f, 7f)
            lineTo(7f, 17f)
        }
    }

    val Backspace: ImageVector by lazy {
        buildIcon("ward_backspace") {
            moveTo(9f, 6f)
            lineTo(19f, 6f)
            arcToRelative(2f, 2f, 0f, false, true, 2f, 2f)
            lineTo(21f, 16f)
            arcToRelative(2f, 2f, 0f, false, true, -2f, 2f)
            lineTo(9f, 18f)
            lineTo(3.5f, 12f)
            close()
            moveTo(12.5f, 9.5f)
            lineTo(16.5f, 13.5f)
            moveTo(16.5f, 9.5f)
            lineTo(12.5f, 13.5f)
        }
    }

    val Globe: ImageVector by lazy {
        buildIcon("ward_globe") {
            moveTo(21f, 12f)
            arcToRelative(9f, 9f, 0f, true, true, -18f, 0f)
            arcToRelative(9f, 9f, 0f, true, true, 18f, 0f)
            moveTo(3.2f, 12f)
            lineTo(20.8f, 12f)
            moveTo(12f, 3f)
            curveTo(15f, 6.2f, 15f, 17.8f, 12f, 21f)
            curveTo(9f, 17.8f, 9f, 6.2f, 12f, 3f)
        }
    }

    val GlobeOff: ImageVector by lazy {
        buildIcon("ward_globe_off") {
            moveTo(21f, 12f)
            arcToRelative(9f, 9f, 0f, true, true, -18f, 0f)
            arcToRelative(9f, 9f, 0f, true, true, 18f, 0f)
            moveTo(3.2f, 12f)
            lineTo(20.8f, 12f)
            moveTo(4f, 4f)
            lineTo(20f, 20f)
        }
    }

    val Shield: ImageVector by lazy {
        buildIcon("ward_shield") {
            moveTo(12f, 3f)
            lineTo(19f, 6f)
            lineTo(19f, 11.5f)
            curveTo(19f, 16.2f, 15.9f, 19.6f, 12f, 21f)
            curveTo(8.1f, 19.6f, 5f, 16.2f, 5f, 11.5f)
            lineTo(5f, 6f)
            close()
        }
    }

    val Grid: ImageVector by lazy {
        buildIcon("ward_grid") {
            // Top-left
            moveTo(5.5f, 4f)
            lineTo(9.5f, 4f)
            arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, 1.5f)
            lineTo(11f, 9.5f)
            arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, 1.5f)
            lineTo(5.5f, 11f)
            arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, -1.5f)
            lineTo(4f, 5.5f)
            arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, -1.5f)
            // Top-right
            moveTo(14.5f, 4f)
            lineTo(18.5f, 4f)
            arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, 1.5f)
            lineTo(20f, 9.5f)
            arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, 1.5f)
            lineTo(14.5f, 11f)
            arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, -1.5f)
            lineTo(13f, 5.5f)
            arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, -1.5f)
            // Bottom-left
            moveTo(5.5f, 13f)
            lineTo(9.5f, 13f)
            arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, 1.5f)
            lineTo(11f, 18.5f)
            arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, 1.5f)
            lineTo(5.5f, 20f)
            arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, -1.5f)
            lineTo(4f, 14.5f)
            arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, -1.5f)
            // Bottom-right
            moveTo(14.5f, 13f)
            lineTo(18.5f, 13f)
            arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, 1.5f)
            lineTo(20f, 18.5f)
            arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, 1.5f)
            lineTo(14.5f, 20f)
            arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, -1.5f)
            lineTo(13f, 14.5f)
            arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, -1.5f)
        }
    }

    val Lock: ImageVector by lazy {
        buildIcon("ward_lock") {
            moveTo(7f, 10.5f)
            lineTo(17f, 10.5f)
            arcToRelative(2f, 2f, 0f, false, true, 2f, 2f)
            lineTo(19f, 18f)
            arcToRelative(2f, 2f, 0f, false, true, -2f, 2f)
            lineTo(7f, 20f)
            arcToRelative(2f, 2f, 0f, false, true, -2f, -2f)
            lineTo(5f, 12.5f)
            arcToRelative(2f, 2f, 0f, false, true, 2f, -2f)
            moveTo(8.5f, 10.5f)
            lineTo(8.5f, 7.5f)
            arcToRelative(3.5f, 3.5f, 0f, false, true, 7f, 0f)
            lineTo(15.5f, 10.5f)
        }
    }

    val Battery: ImageVector by lazy {
        buildIcon("ward_battery") {
            moveTo(4f, 7.5f)
            lineTo(17.5f, 7.5f)
            arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, 1.5f)
            lineTo(19f, 15f)
            arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, 1.5f)
            lineTo(4f, 16.5f)
            arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, -1.5f)
            lineTo(2.5f, 9f)
            arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, -1.5f)
            moveTo(21.5f, 10.5f)
            lineTo(21.5f, 13.5f)
            moveTo(7f, 12f)
            lineTo(14.5f, 12f)
        }
    }

    val Key: ImageVector by lazy {
        buildIcon("ward_key") {
            moveTo(11.5f, 12f)
            arcToRelative(3.75f, 3.75f, 0f, true, true, -7.5f, 0f)
            arcToRelative(3.75f, 3.75f, 0f, true, true, 7.5f, 0f)
            moveTo(11.5f, 12f)
            lineTo(20f, 12f)
            moveTo(17f, 12f)
            lineTo(17f, 15f)
            moveTo(20f, 12f)
            lineTo(20f, 15f)
        }
    }

    val ChevronRight: ImageVector by lazy {
        buildIcon("ward_chevron_right") {
            moveTo(9.5f, 6f)
            lineTo(15.5f, 12f)
            lineTo(9.5f, 18f)
        }
    }

    val Copy: ImageVector by lazy {
        buildIcon("ward_copy") {
            moveTo(9f, 9f)
            lineTo(18f, 9f)
            arcToRelative(2f, 2f, 0f, false, true, 2f, 2f)
            lineTo(20f, 18f)
            arcToRelative(2f, 2f, 0f, false, true, -2f, 2f)
            lineTo(9f, 20f)
            arcToRelative(2f, 2f, 0f, false, true, -2f, -2f)
            lineTo(7f, 11f)
            arcToRelative(2f, 2f, 0f, false, true, 2f, -2f)
            moveTo(5f, 15f)
            arcToRelative(1f, 1f, 0f, false, true, -1f, -1f)
            lineTo(4f, 6f)
            arcToRelative(2f, 2f, 0f, false, true, 2f, -2f)
            lineTo(14f, 4f)
            arcToRelative(1f, 1f, 0f, false, true, 1f, 1f)
        }
    }

    val Check: ImageVector by lazy {
        buildIcon("ward_check") {
            moveTo(5.5f, 12.5f)
            lineTo(10f, 17f)
            lineTo(18.5f, 7.5f)
        }
    }

    val AppPlaceholder: ImageVector by lazy {
        buildIcon("ward_app_placeholder") {
            moveTo(7f, 4f)
            lineTo(17f, 4f)
            arcToRelative(3f, 3f, 0f, false, true, 3f, 3f)
            lineTo(20f, 17f)
            arcToRelative(3f, 3f, 0f, false, true, -3f, 3f)
            lineTo(7f, 20f)
            arcToRelative(3f, 3f, 0f, false, true, -3f, -3f)
            lineTo(4f, 7f)
            arcToRelative(3f, 3f, 0f, false, true, 3f, -3f)
        }
    }

    val Eye: ImageVector by lazy {
        buildIcon("ward_eye") {
            moveTo(2.5f, 12f)
            curveTo(5f, 7f, 8.5f, 5.5f, 12f, 5.5f)
            curveTo(15.5f, 5.5f, 19f, 7f, 21.5f, 12f)
            curveTo(19f, 17f, 15.5f, 18.5f, 12f, 18.5f)
            curveTo(8.5f, 18.5f, 5f, 17f, 2.5f, 12f)
            moveTo(14.5f, 12f)
            arcToRelative(2.5f, 2.5f, 0f, true, true, -5f, 0f)
            arcToRelative(2.5f, 2.5f, 0f, true, true, 5f, 0f)
        }
    }

    val Vpn: ImageVector by lazy {
        buildIcon("ward_vpn") {
            moveTo(6f, 15f)
            lineTo(18f, 15f)
            arcToRelative(3f, 3f, 0f, false, false, 0f, -6f)
            arcToRelative(4.5f, 4.5f, 0f, false, false, -8.5f, -1.5f)
            arcToRelative(3.5f, 3.5f, 0f, false, false, -3.5f, 7.5f)
            moveTo(12f, 12f)
            lineTo(12f, 19f)
            moveTo(9f, 19f)
            lineTo(15f, 19f)
        }
    }
}
