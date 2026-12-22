package dev.kui.showcase.mobile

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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.kui.theme.LocalKuiColors

/** Decorative icon. Name the control around it instead. */
@Composable
internal fun Icon(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    color: Color = LocalKuiColors.current.foreground,
    size: Dp = 16.dp,
) {
    Image(icon, contentDescription = null, modifier = modifier.size(size), colorFilter = ColorFilter.tint(color))
}

/** Outline icons on a 24-unit grid. */
internal object Icons {
    val Back = outline("Back", "M20 12H4.5M11 5.5L4.5 12L11 18.5", directional = true)
    val ChevronLeft = outline("ChevronLeft", "M14.5 6L8.5 12L14.5 18", directional = true)
    val ChevronRight = outline("ChevronRight", "M9.5 6L15.5 12L9.5 18", directional = true)
    val Check = outline("Check", "M5 12.5L10 17.5L19.5 7")
    val Close = outline("Close", "M6.5 6.5L17.5 17.5M17.5 6.5L6.5 17.5")
    val Plus = outline("Plus", "M12 5V19M5 12H19")
    val Minus = outline("Minus", "M5 12H19")
    val Alert = outline("Alert", circle(12f, 12f, 8.5f), "M12 7.5V12.5M12 16V16.01")
    val Search = outline("Search", circle(10.5f, 10.5f, 6.5f), "M15.5 15.5L20.5 20.5")
    val Sun = outline(
        "Sun",
        circle(12f, 12f, 4f),
        "M12 2.5V4.5M12 19.5V21.5M2.5 12H4.5M19.5 12H21.5",
        "M5.3 5.3L6.7 6.7M17.3 17.3L18.7 18.7M5.3 18.7L6.7 17.3M17.3 6.7L18.7 5.3",
    )
    val Moon = outline("Moon", "M20 14.2A8.3 8.3 0 1 1 9.8 4A6.6 6.6 0 0 0 20 14.2Z")
    val Contrast = outline("Contrast", circle(12f, 12f, 8.5f), filled = "M12 3.5A8.5 8.5 0 0 1 12 20.5Z")
    val Mail = outline("Mail", "M5 5H19A2 2 0 0 1 21 7V17A2 2 0 0 1 19 19H5A2 2 0 0 1 3 17V7A2 2 0 0 1 5 5Z", "M3.5 7.5L12 13.5L20.5 7.5")
    val Eye = outline("Eye", "M2.5 12C4.5 7.8 8 5.5 12 5.5S19.5 7.8 21.5 12C19.5 16.2 16 18.5 12 18.5S4.5 16.2 2.5 12Z", circle(12f, 12f, 3f))
    val EyeOff = outline("EyeOff", "M2.5 12C4.5 7.8 8 5.5 12 5.5S19.5 7.8 21.5 12C19.5 16.2 16 18.5 12 18.5S4.5 16.2 2.5 12Z", circle(12f, 12f, 3f), "M4.5 19.5L19.5 4.5")
    val Heart = outline("Heart", "M12 20C7 16.2 3.5 13 3.5 9.2A4.4 4.4 0 0 1 12 7.4A4.4 4.4 0 0 1 20.5 9.2C20.5 13 17 16.2 12 20Z")
    val Trash = outline("Trash", "M4 6.5H20M9 6.5V4H15V6.5M6 6.5L7 20H17L18 6.5M10 10.5V16M14 10.5V16")
    val Download = outline("Download", "M12 4V15M7 10.5L12 15.5L17 10.5M4.5 20H19.5")
}

private fun circle(x: Float, y: Float, r: Float) =
    "M${x - r} ${y}A$r $r 0 1 0 ${x + r} ${y}A$r $r 0 1 0 ${x - r} ${y}Z"

/** @param directional whether the icon points backward or forward, and so turns around in right-to-left layouts. */
private fun outline(name: String, vararg paths: String, filled: String? = null, directional: Boolean = false): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f, autoMirror = directional).apply {
        if (filled != null) addPath(addPathNodes(filled), fill = SolidColor(Color.Black))
        paths.forEach { path ->
            addPath(
                pathData = addPathNodes(path),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
    }.build()
