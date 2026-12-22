package dev.kui.examples.preview

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.kui.examples.Example
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import dev.kui.theme.KuiTypography
import dev.kui.theme.neutralDarkColors
import dev.kui.theme.neutralLightColors
import kotlin.math.ceil

/** Room on every side of an example, for focus rings and shadows. */
val PreviewPadding = 16.dp

/**
 * The widths an example can get. The page takes the widest one that fits, for the picture and for the live version alike,
 * so that one can replace the other without anything moving.
 */
val PreviewWidths = listOf(288.dp, 416.dp, 640.dp)

/** What is behind an example, on the page and in its picture. */
val KuiAppearance.background: Color
    get() = (if (this == KuiAppearance.Dark) neutralDarkColors() else neutralLightColors()).background

/** An example as the site shows it, in the size of its content. */
@Composable
fun PreviewedExample(
    example: Example,
    appearance: KuiAppearance,
    maxWidth: Dp,
    typography: KuiTypography,
    modifier: Modifier = Modifier,
    motion: KuiMotion = KuiMotion.Default,
) {
    KuiTheme(appearance = appearance, typography = typography, motion = motion) {
        Box(modifier.padding(PreviewPadding).widthIn(max = maxWidth).wholeDp(), propagateMinConstraints = true) {
            example.content()
        }
    }
}

/** Rounds the size up to whole dp, which are whole pixels on the page. */
private fun Modifier.wholeDp() = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    fun round(px: Int) = ceil(px / density).dp.roundToPx()
    layout(round(placeable.width), round(placeable.height)) { placeable.place(0, 0) }
}

/** The type of the theme in the font of the site. [geist] is the content of `font/Geist.ttf`, which has every weight. */
fun previewTypography(geist: ByteArray): KuiTypography {
    val family = FontFamily(
        listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold).map { weight ->
            // Without the settings Skia would draw the regular weight and thicken it.
            Font("Geist ${weight.weight}", geist, weight, FontStyle.Normal, FontVariation.Settings(weight, FontStyle.Normal))
        },
    )
    fun TextStyle.inGeist() = copy(fontFamily = family)
    return with(KuiTypography.Default) {
        copy(display.inGeist(), heading.inGeist(), title.inGeist(), body.inGeist(), label.inGeist(), caption.inGeist())
    }
}
