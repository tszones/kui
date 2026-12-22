package dev.kui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class KuiAppearance {
    /** Follow the platform's dark-mode setting. */
    System,
    Light,
    Dark,
}

val LocalKuiColors = staticCompositionLocalOf { neutralLightColors() }
val LocalKuiRadius = staticCompositionLocalOf { KuiRadius.Default }
val LocalKuiSpacing = staticCompositionLocalOf { KuiSpacing.Default }
val LocalKuiMotion = staticCompositionLocalOf { KuiMotion.Default }
val LocalKuiTypography = staticCompositionLocalOf { KuiTypography.Default }
val LocalKuiControlSizes = staticCompositionLocalOf { KuiControlSizes.Default }

/**
 * Theme entry point for Kui.
 *
 * Color resolution:
 * - When [colors] is provided, it is used as-is regardless of [appearance].
 * - When [colors] is `null` (the default), [KuiAppearance.Light] uses
 *   [neutralLightColors], [KuiAppearance.Dark] uses [neutralDarkColors], and
 *   [KuiAppearance.System] follows [isSystemInDarkTheme].
 *
 * Radius, spacing, motion, and typography default to the Neutral tokens and can be
 * overridden per subtree through their CompositionLocals. Phone apps can pass
 * [KuiControlSizes.Touch] as [controlSizes] for larger buttons and text fields.
 */
@Composable
fun KuiTheme(
    appearance: KuiAppearance = KuiAppearance.System,
    colors: KuiColors? = null,
    radius: KuiRadius = KuiRadius.Default,
    spacing: KuiSpacing = KuiSpacing.Default,
    motion: KuiMotion = KuiMotion.Default,
    typography: KuiTypography = KuiTypography.Default,
    controlSizes: KuiControlSizes = KuiControlSizes.Default,
    content: @Composable () -> Unit,
) {
    val resolvedColors = colors ?: when (appearance) {
        KuiAppearance.Light -> neutralLightColors()
        KuiAppearance.Dark -> neutralDarkColors()
        KuiAppearance.System -> if (isSystemInDarkTheme()) neutralDarkColors() else neutralLightColors()
    }

    CompositionLocalProvider(
        LocalKuiColors provides resolvedColors,
        LocalKuiRadius provides radius,
        LocalKuiSpacing provides spacing,
        LocalKuiMotion provides motion,
        LocalKuiTypography provides typography,
        LocalKuiControlSizes provides controlSizes,
        content = content,
    )
}

fun neutralLightColors(): KuiColors = KuiColors(
    background = Color(0xFFFFFFFF),
    foreground = Color(0xFF09090B),
    card = Color(0xFFFFFFFF),
    cardForeground = Color(0xFF09090B),
    primary = Color(0xFF18181B),
    primaryForeground = Color(0xFFFAFAFA),
    secondary = Color(0xFFF4F4F5),
    secondaryForeground = Color(0xFF18181B),
    muted = Color(0xFFF4F4F5),
    mutedForeground = Color(0xFF71717A),
    accent = Color(0xFFF4F4F5),
    accentForeground = Color(0xFF18181B),
    destructive = Color(0xFFB91C1C),
    destructiveForeground = Color(0xFFFAFAFA),
    border = Color(0xFFE4E4E7),
    input = Color(0xFFE4E4E7),
    ring = Color(0xFFA1A1AA),
)

fun neutralDarkColors(): KuiColors = KuiColors(
    background = Color(0xFF09090B),
    foreground = Color(0xFFFAFAFA),
    card = Color(0xFF18181B),
    cardForeground = Color(0xFFFAFAFA),
    primary = Color(0xFFFAFAFA),
    primaryForeground = Color(0xFF18181B),
    secondary = Color(0xFF27272A),
    secondaryForeground = Color(0xFFFAFAFA),
    muted = Color(0xFF27272A),
    mutedForeground = Color(0xFFA1A1AA),
    accent = Color(0xFF27272A),
    accentForeground = Color(0xFFFAFAFA),
    destructive = Color(0xFFFF6467),
    destructiveForeground = Color(0xFFFAFAFA),
    border = Color(0xFF27272A),
    input = Color(0xFF3F3F46),
    ring = Color(0xFF71717A),
)
