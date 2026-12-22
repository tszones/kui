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
import dev.kui.theme.KuiColors
import dev.kui.theme.KuiControlSizes
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiRadius
import dev.kui.theme.KuiSpacing
import dev.kui.theme.KuiTheme
import dev.kui.theme.KuiThemeDefaults
import dev.kui.theme.KuiTypography
import dev.kui.theme.LocalKuiColors

/** A window that the site shows a screen in. */
enum class ScreenSize(val width: Dp, val height: Dp) {
    Phone(360.dp, 780.dp),
    Tablet(820.dp, 1000.dp),
    Desktop(1440.dp, 900.dp),
}

/** What the page that chooses a theme changes: the values of `KuiThemeDefaults.kt` that can be seen in a screen. */
class PreviewedTheme(
    val light: KuiColors,
    val dark: KuiColors,
    val radius: KuiRadius,
    val spacing: KuiSpacing,
    val controlSizes: KuiControlSizes,
)

/** A screen that fills its window. Phones and tablets have the larger controls for fingers, unless [theme] says which. */
@Composable
fun PreviewedScreen(
    screen: Example,
    size: ScreenSize,
    appearance: KuiAppearance,
    typography: KuiTypography,
    motion: KuiMotion = KuiMotion.Default,
    theme: PreviewedTheme? = null,
) {
    val controlSizes = if (size == ScreenSize.Desktop) KuiControlSizes.Default else KuiControlSizes.Touch
    KuiTheme(
        appearance = appearance,
        colors = theme?.run { if (appearance == KuiAppearance.Dark) dark else light },
        radius = theme?.radius ?: KuiThemeDefaults.radius,
        spacing = theme?.spacing ?: KuiThemeDefaults.spacing,
        controlSizes = theme?.controlSizes ?: controlSizes,
        typography = typography,
        motion = motion,
    ) {
        Box(Modifier.fillMaxSize().background(LocalKuiColors.current.background), propagateMinConstraints = true) { screen.content() }
    }
}
