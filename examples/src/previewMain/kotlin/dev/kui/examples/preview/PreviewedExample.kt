package dev.kui.examples.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.kui.components.toast.KuiToaster
import dev.kui.examples.Example
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import dev.kui.theme.KuiThemeDefaults
import dev.kui.theme.KuiTypography
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Room on every side of an example, for focus rings and shadows. */
val PreviewPadding = 16.dp

/**
 * The widths an example can get. The page takes the widest one that fits, for the picture and for the live version alike,
 * so that one can replace the other without anything moving.
 */
val PreviewWidths = listOf(288.dp, 416.dp, 640.dp)

/** What is behind an example, on the page and in its picture. */
val KuiAppearance.background: Color
    get() = (if (this == KuiAppearance.Dark) KuiThemeDefaults.darkColors else KuiThemeDefaults.lightColors).background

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

/**
 * A window with an example in it, as large as the preview on the page. The example is in the middle, or [top] below the upper
 * edge, which leaves room for what it opens.
 */
@Composable
fun PreviewWindow(
    example: Example,
    appearance: KuiAppearance,
    typography: KuiTypography,
    modifier: Modifier = Modifier,
    exampleModifier: Modifier = Modifier,
    top: Dp? = null,
    motion: KuiMotion = KuiMotion.Default,
) {
    BoxWithConstraints(modifier.fillMaxSize().background(appearance.background)) {
        // The page counts in whole CSS pixels, which are not whole pixels on every screen.
        val space = maxWidth.value.roundToInt().dp - PreviewPadding * 2
        // A window narrower than the narrowest picture still shows that picture, centered and cut off at the sides.
        val width = PreviewWidths.lastOrNull { it <= space } ?: PreviewWidths.first()
        val density = LocalDensity.current
        KuiTheme(appearance, typography = typography, motion = motion) {
            // Toasts are at the edge of the preview, as they would be in a window.
            KuiToaster(Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight),
                    contentAlignment = Alignment { size, available, _ ->
                        // Where the browser puts the picture.
                        fun Int.css() = with(density) { toDp().value.roundToInt() }
                        fun center(size: Int, available: Int) = with(density) { ((available.css() - size.css()) / 2).dp.roundToPx() }
                        IntOffset(center(size.width, available.width), top?.let { with(density) { it.roundToPx() } } ?: center(size.height, available.height))
                    },
                ) {
                    // Keep that width too, instead of squeezing the example into the window and moving its controls.
                    PreviewedExample(example, appearance, width, typography, exampleModifier.wrapContentWidth(unbounded = true), motion)
                }
            }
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
    return KuiTypography.Default.withFontFamily(family)
}
