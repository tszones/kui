package dev.kui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

enum class KuiAppearance {
    System,
    Light,
    Dark,
}

/**
 * Theme entry point.
 * v0.1 scaffold: the signature is the intended API. Composition locals are not wired,
 * and this file has not been compiled.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun KuiTheme(
    appearance: KuiAppearance = KuiAppearance.System,
    colors: KuiColors = neutralLightColors(),
    content: @Composable () -> Unit,
) {
    content()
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
    destructive = Color(0xFFB91C1C),
    destructiveForeground = Color(0xFFFAFAFA),
    border = Color(0xFF27272A),
    input = Color(0xFF3F3F46),
    ring = Color(0xFF71717A),
)
