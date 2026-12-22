package dev.kui.examples

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

// Every example may use these. The code block on the site shows the ones it needs, below the example.

@Composable
internal fun Icon(icon: ImageVector, color: Color) {
    Image(icon, contentDescription = null, modifier = Modifier.size(16.dp), colorFilter = ColorFilter.tint(color))
}

internal val PlusIcon = icon("M12 5V19M5 12H19")

internal val SearchIcon = icon("M4 10.5A6.5 6.5 0 1 0 17 10.5A6.5 6.5 0 1 0 4 10.5ZM15.5 15.5L20.5 20.5")

internal val MoreIcon = icon("M4 12A1 1 0 1 0 6 12A1 1 0 1 0 4 12ZM11 12A1 1 0 1 0 13 12A1 1 0 1 0 11 12ZM18 12A1 1 0 1 0 20 12A1 1 0 1 0 18 12Z")

internal val CopyIcon = icon("M9 9H20V20H9ZM5 15H4V4H15V5")

internal val EditIcon = icon("M4 20L5 15.5L16.5 4L20 7.5L8.5 19ZM14 6.5L17.5 10")

internal val BellIcon = icon("M6 10A6 6 0 0 1 18 10V15L20 18H4L6 15ZM10 21H14")

internal val TrashIcon = icon("M4 6.5H20M9 6.5V4H15V6.5M6 6.5L7 20H17L18 6.5M10 10.5V16M14 10.5V16")

internal val ArchiveIcon = icon("M3.5 4.5H20.5V9H3.5ZM5 9V20H19V9M10 13H14")

internal val InfoIcon = icon("M3.5 12A8.5 8.5 0 1 0 20.5 12A8.5 8.5 0 1 0 3.5 12ZM12 11.5V16M12 8V8.01")

internal val ErrorIcon = icon("M3.5 12A8.5 8.5 0 1 0 20.5 12A8.5 8.5 0 1 0 3.5 12ZM12 7.5V12.5M12 16V16.01")

/** An outline drawn with an SVG path on a 24 by 24 grid. */
private fun icon(path: String): ImageVector =
    ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .addPath(
            pathData = addPathNodes(path),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.75f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
        .build()
