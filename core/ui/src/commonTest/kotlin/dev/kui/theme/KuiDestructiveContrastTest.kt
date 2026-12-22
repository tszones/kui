package dev.kui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.MouseInjectionScope
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.kui.components.badge.KuiBadge
import dev.kui.components.badge.KuiBadgeVariant
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.iconbutton.KuiIconButton
import dev.kui.components.iconbutton.KuiIconButtonVariant
import dev.kui.contrast
import dev.kui.drawnColors
import dev.kui.isCloseTo
import dev.kui.toMeasure
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** WCAG AA for everything drawn in the destructive color: 4.5:1 for text, 3:1 for borders. */
@OptIn(ExperimentalTestApi::class)
class KuiDestructiveContrastTest {

    private val palettes = mapOf("Light" to KuiThemeDefaults.lightColors, "Dark" to KuiThemeDefaults.darkColors)

    private fun KuiColors.surfaces() = mapOf("background" to background, "card" to card)

    private fun check(name: String, minimum: Float, ratio: Float) {
        println("contrast destructive $name = ${(ratio * 100).roundToInt() / 100f}:1")
        assertTrue(ratio >= minimum, "$name has contrast $ratio, needs $minimum")
    }

    @Test
    fun readsAsTextAndAsBorder() = palettes.forEach { (theme, colors) ->
        colors.surfaces().forEach { (surface, color) ->
            // Text needs more than a border does, so this covers both.
            check("text and border $theme/$surface", 4.5f, contrast(colors.destructive, color))
        }
    }

    @Test
    fun solidFillIsVisibleOnTheSurface() = palettes.forEach { (theme, colors) ->
        colors.surfaces().forEach { (surface, color) ->
            check("fill $theme/$surface", 2.9f, contrast(colors.destructiveFill.compositeOver(color), color))
        }
    }

    @Test
    fun darkForegroundKeepsTheSolidFill() {
        val palette = KuiThemeDefaults.darkColors.copy(destructiveForeground = Color.Black)
        assertEquals(palette.destructive, palette.destructiveFill)
        assertEquals(KuiThemeDefaults.lightColors.destructive, KuiThemeDefaults.lightColors.destructiveFill)
    }

    /** The drawn background after [input], next to the left edge where there is no content. */
    private fun drawnFill(
        colors: KuiColors,
        surface: Color,
        input: (MouseInjectionScope.() -> Unit)?,
        control: @Composable (Modifier) -> Unit,
    ): Color {
        var fill = Color.Unspecified
        runComposeUiTest {
            setContent {
                KuiTheme(colors = colors) {
                    Box(Modifier.testTag("surface").background(surface)) { control(Modifier.testTag("control")) }
                }
            }
            if (input != null) onNodeWithTag("control").performMouseInput(input)
            waitForIdle()
            val rows = onNodeWithTag("surface").drawnColors()
            fill = rows[rows.size / 2][3]
        }
        return fill
    }

    @Test
    fun labelsReadOnButtonsAndBadgesInEveryState() {
        val button: @Composable (Modifier) -> Unit = {
            KuiButton({}, it, variant = KuiButtonVariant.Destructive) { Box(Modifier.size(20.dp)) }
        }
        val iconButton: @Composable (Modifier) -> Unit = {
            KuiIconButton("Delete", {}, it, variant = KuiIconButtonVariant.Destructive) {}
        }
        val badge: @Composable (Modifier) -> Unit = {
            KuiBadge(it, variant = KuiBadgeVariant.Destructive) { Box(Modifier.size(20.dp)) }
        }
        val hover: MouseInjectionScope.() -> Unit = { moveTo(center) }
        val press: MouseInjectionScope.() -> Unit = { moveTo(center); press() }

        palettes.entries.toMeasure().forEach { (theme, colors) ->
            colors.surfaces().entries.toMeasure().forEach { (surface, color) ->
                for ((name, control) in mapOf("Button" to button, "IconButton" to iconButton)) {
                    val fills = mapOf("default" to null, "hovered" to hover, "pressed" to press)
                        .mapValues { (_, input) -> drawnFill(colors, color, input, control) }
                    fills.forEach { (state, fill) ->
                        check("$name $state $theme/$surface", 4.5f, contrast(colors.destructiveForeground, fill))
                    }
                    assertEquals(3, fills.values.toSet().size, "$name $theme/$surface looks the same in two states")
                }
                val fill = drawnFill(colors, color, null, badge)
                assertTrue(fill.isCloseTo(colors.destructiveFill.compositeOver(color)))
                check("Badge $theme/$surface", 4.5f, contrast(colors.destructiveForeground, fill))
            }
        }
    }
}
