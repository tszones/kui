package dev.kui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

@OptIn(ExperimentalTestApi::class)
class KuiThemeTest {

    @Test
    fun lightAppearanceProvidesNeutralLightColors() = runComposeUiTest {
        var captured: KuiColors? = null
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                captured = LocalKuiColors.current
            }
        }
        runOnIdle {
            assertEquals(KuiThemeDefaults.lightColors, captured)
            assertEquals(KuiThemeDefaults.lightColors.background, captured?.background)
            assertEquals(KuiThemeDefaults.lightColors.foreground, captured?.foreground)
        }
    }

    @Test
    fun darkAppearanceProvidesNeutralDarkColors() = runComposeUiTest {
        var captured: KuiColors? = null
        setContent {
            KuiTheme(appearance = KuiAppearance.Dark) {
                captured = LocalKuiColors.current
            }
        }
        runOnIdle {
            assertEquals(KuiThemeDefaults.darkColors, captured)
            assertEquals(KuiThemeDefaults.darkColors.background, captured?.background)
            assertEquals(KuiThemeDefaults.darkColors.foreground, captured?.foreground)
            assertEquals(KuiThemeDefaults.darkColors.primary, captured?.primary)
            assertNotEquals(KuiThemeDefaults.lightColors.background, captured?.background)
        }
    }

    @Test
    fun highContrastPicksItsOwnPaletteForEachAppearance() = runComposeUiTest {
        val custom = KuiThemeDefaults.lightColors.copy(primary = KuiThemeDefaults.darkColors.primary)
        val captured = mutableMapOf<String, KuiColors>()
        setContent {
            KuiTheme(appearance = KuiAppearance.Light, highContrast = true) { captured["light"] = LocalKuiColors.current }
            KuiTheme(appearance = KuiAppearance.Dark, highContrast = true) { captured["dark"] = LocalKuiColors.current }
            KuiTheme(colors = custom, highContrast = true) { captured["custom"] = LocalKuiColors.current }
        }
        runOnIdle {
            assertEquals(KuiThemeDefaults.highContrastLightColors, captured["light"])
            assertEquals(KuiThemeDefaults.highContrastDarkColors, captured["dark"])
            assertEquals(custom, captured["custom"])
        }
    }

    @Test
    fun explicitColorsOverrideAppearance() = runComposeUiTest {
        val custom = KuiThemeDefaults.lightColors.copy(primary = KuiThemeDefaults.darkColors.primary)
        var captured: KuiColors? = null
        setContent {
            KuiTheme(appearance = KuiAppearance.Dark, colors = custom) {
                captured = LocalKuiColors.current
            }
        }
        runOnIdle {
            assertEquals(custom, captured)
        }
    }

    @Test
    fun appearanceChangeUpdatesProvidedColors() = runComposeUiTest {
        var appearance by mutableStateOf(KuiAppearance.Light)
        var captured: KuiColors? = null
        setContent {
            KuiTheme(appearance = appearance) {
                captured = LocalKuiColors.current
            }
        }
        runOnIdle {
            assertEquals(KuiThemeDefaults.lightColors, captured)
            appearance = KuiAppearance.Dark
        }
        waitForIdle()
        runOnIdle {
            assertEquals(KuiThemeDefaults.darkColors, captured)
        }
    }

    @Test
    fun themeProvidesRadiusSpacingAndMotionTokens() = runComposeUiTest {
        val radius = KuiRadius(sm = Dp(2f), md = Dp(4f), lg = Dp(6f))
        val spacing = KuiSpacing(xs = Dp(1f), sm = Dp(2f), md = Dp(3f), lg = Dp(4f), xl = Dp(5f), xxl = Dp(6f))
        val motion = KuiMotion(fastMillis = 50, baseMillis = 90)
        var capturedRadius: KuiRadius? = null
        var capturedSpacing: KuiSpacing? = null
        var capturedMotion: KuiMotion? = null
        setContent {
            KuiTheme(radius = radius, spacing = spacing, motion = motion) {
                capturedRadius = LocalKuiRadius.current
                capturedSpacing = LocalKuiSpacing.current
                capturedMotion = LocalKuiMotion.current
            }
        }
        runOnIdle {
            assertEquals(radius, capturedRadius)
            assertEquals(spacing, capturedSpacing)
            assertEquals(motion, capturedMotion)
        }
    }

    @Test
    fun themeProvidesTypographyTokensAndAllowsOverride() = runComposeUiTest {
        var capturedDefault: KuiTypography? = null
        var capturedCustom: KuiTypography? = null
        val custom = KuiTypography(body = KuiTypography.Default.body.copy(fontSize = 16.sp, fontWeight = FontWeight.Medium))
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                capturedDefault = LocalKuiTypography.current
                KuiTheme(typography = custom) {
                    capturedCustom = LocalKuiTypography.current
                }
            }
        }
        runOnIdle {
            assertEquals(KuiTypography.Default, capturedDefault)
            assertEquals(custom, capturedCustom)
            assertEquals(16.sp, capturedCustom?.body?.fontSize)
        }
    }
}
