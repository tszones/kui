package dev.kui.theme

// The old names of the palettes, only for branches of this repository that still use them. The registry does not have
// this file. Remove it when nothing here uses them.

@Deprecated("Renamed", ReplaceWith("KuiThemeDefaults.lightColors"))
fun neutralLightColors(): KuiColors = KuiThemeDefaults.lightColors

@Deprecated("Renamed", ReplaceWith("KuiThemeDefaults.darkColors"))
fun neutralDarkColors(): KuiColors = KuiThemeDefaults.darkColors

@Deprecated("Renamed", ReplaceWith("KuiThemeDefaults.highContrastLightColors"))
fun neutralHighContrastLightColors(): KuiColors = KuiThemeDefaults.highContrastLightColors

@Deprecated("Renamed", ReplaceWith("KuiThemeDefaults.highContrastDarkColors"))
fun neutralHighContrastDarkColors(): KuiColors = KuiThemeDefaults.highContrastDarkColors
