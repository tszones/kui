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
 * It supplies tokens and draws nothing. Paint the background once, at the root of the app:
 * `Box(Modifier.fillMaxSize().background(LocalKuiColors.current.background))`.
 *
 * Color resolution:
 * - When [colors] is provided, it is used as-is regardless of [appearance].
 * - When [colors] is `null` (the default), [KuiAppearance.Light] uses
 *   [neutralLightColors], [KuiAppearance.Dark] uses [neutralDarkColors], and
 *   [KuiAppearance.System] follows [isSystemInDarkTheme].
 * - With [highContrast], the same choice is made between [neutralHighContrastLightColors] and
 *   [neutralHighContrastDarkColors]. Android and iOS have a system setting for it that common
 *   code cannot read, so the app passes it in.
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
    highContrast: Boolean = false,
    content: @Composable () -> Unit,
) {
    val dark = when (appearance) {
        KuiAppearance.Light -> false
        KuiAppearance.Dark -> true
        KuiAppearance.System -> isSystemInDarkTheme()
    }
    val resolvedColors = colors ?: when {
        highContrast -> if (dark) neutralHighContrastDarkColors() else neutralHighContrastLightColors()
        else -> if (dark) neutralDarkColors() else neutralLightColors()
    }

    CompositionLocalProvider(
        LocalKuiColors provides resolvedColors,
        LocalKuiRadius provides radius,
        LocalKuiSpacing provides spacing,
        LocalKuiMotion provides motion,
        LocalKuiTypography provides typography,
        LocalKuiControlSizes provides controlSizes,
        LocalKuiContentColor provides resolvedColors.foreground,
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
    mutedForeground = Color(0xFF6B6B74),
    accent = Color(0xFFF4F4F5),
    accentForeground = Color(0xFF18181B),
    destructive = Color(0xFFB91C1C),
    destructiveForeground = Color(0xFFFAFAFA),
    border = Color(0xFFE4E4E7),
    input = Color(0xFF85858E),
    ring = Color(0xFF71717A),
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
    input = Color(0xFF71717A),
    ring = Color(0xFF8B8B95),
)

/**
 * [neutralLightColors] for people who need more contrast: text has at least 7:1, and borders are
 * visible lines instead of hints.
 */
fun neutralHighContrastLightColors(): KuiColors = KuiColors(
    background = Color(0xFFFFFFFF),
    foreground = Color(0xFF000000),
    card = Color(0xFFFFFFFF),
    cardForeground = Color(0xFF000000),
    primary = Color(0xFF000000),
    primaryForeground = Color(0xFFFFFFFF),
    secondary = Color(0xFFE4E4E7),
    secondaryForeground = Color(0xFF000000),
    muted = Color(0xFFE4E4E7),
    mutedForeground = Color(0xFF3F3F46),
    accent = Color(0xFFE4E4E7),
    accentForeground = Color(0xFF000000),
    destructive = Color(0xFF991B1B),
    destructiveForeground = Color(0xFFFFFFFF),
    border = Color(0xFF71717A),
    input = Color(0xFF3F3F46),
    ring = Color(0xFF000000),
)

/** The dark counterpart of [neutralHighContrastLightColors]. */
fun neutralHighContrastDarkColors(): KuiColors = KuiColors(
    background = Color(0xFF000000),
    foreground = Color(0xFFFFFFFF),
    card = Color(0xFF18181B),
    cardForeground = Color(0xFFFFFFFF),
    primary = Color(0xFFFFFFFF),
    primaryForeground = Color(0xFF000000),
    secondary = Color(0xFF3F3F46),
    secondaryForeground = Color(0xFFFFFFFF),
    muted = Color(0xFF27272A),
    mutedForeground = Color(0xFFD4D4D8),
    accent = Color(0xFF27272A),
    accentForeground = Color(0xFFFFFFFF),
    destructive = Color(0xFFFF9C9C),
    destructiveForeground = Color(0xFF000000),
    border = Color(0xFF8B8B95),
    input = Color(0xFFD4D4D8),
    ring = Color(0xFFFFFFFF),
)
