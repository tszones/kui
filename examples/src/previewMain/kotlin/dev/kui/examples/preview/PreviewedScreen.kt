package dev.kui.examples.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.kui.examples.Example
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiControlSizes
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import dev.kui.theme.KuiTypography

/** A window that the site shows a screen in. */
enum class ScreenSize(val width: Dp, val height: Dp) {
    Phone(390.dp, 780.dp),
    Tablet(820.dp, 1000.dp),
    Desktop(1440.dp, 900.dp),
}

/** A screen that fills its window. Phones and tablets have the larger controls for fingers. */
@Composable
fun PreviewedScreen(
    screen: Example,
    size: ScreenSize,
    appearance: KuiAppearance,
    typography: KuiTypography,
    motion: KuiMotion = KuiMotion.Default,
) {
    val controlSizes = if (size == ScreenSize.Desktop) KuiControlSizes.Default else KuiControlSizes.Touch
    KuiTheme(appearance, typography = typography, motion = motion, controlSizes = controlSizes) {
        Box(Modifier.fillMaxSize().background(appearance.background), propagateMinConstraints = true) { screen.content() }
    }
}
