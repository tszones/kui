package dev.kui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * Semantic colors for the Neutral theme.
 *
 * The palette is intentionally semantic rather than a raw color scale so components can
 * work in both Light and Dark without branching on appearance.
 *
 * @property border decorative lines, for example around cards and outline buttons and between rows.
 *   Nothing depends on seeing them, so they may be faint.
 * @property input outline of controls that are only recognizable by it, such as text fields. It
 *   needs a contrast of 3:1 with the surfaces it is used on.
 * @property ring focus ring. It also needs 3:1; see [kuiFocusRing].
 */
@Immutable
data class KuiColors(
    val background: Color,
    val foreground: Color,
    val card: Color,
    val cardForeground: Color,
    val primary: Color,
    val primaryForeground: Color,
    val secondary: Color,
    val secondaryForeground: Color,
    val muted: Color,
    val mutedForeground: Color,
    val accent: Color,
    val accentForeground: Color,
    val destructive: Color,
    val destructiveForeground: Color,
    val border: Color,
    val input: Color,
    val ring: Color,
)

/**
 * Background for [KuiColors.destructiveForeground] on solid destructive controls.
 *
 * A red that is readable as text on a dark background is too light behind light text, so there
 * the fill is translucent and the background darkens it. Palettes that pair the red with a dark
 * [KuiColors.destructiveForeground] keep the solid color.
 */
internal val KuiColors.destructiveFill: Color
    get() = if (background.luminance() < 0.5f && destructiveForeground.luminance() > 0.5f) {
        destructive.copy(alpha = destructive.alpha * 0.6f)
    } else {
        destructive
    }
