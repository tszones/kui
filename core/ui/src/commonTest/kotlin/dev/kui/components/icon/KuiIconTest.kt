package dev.kui.components.icon

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.kui.components.alert.KuiAlert
import dev.kui.components.alert.KuiAlertVariant
import dev.kui.components.badge.KuiBadge
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.card.KuiCard
import dev.kui.components.iconbutton.KuiIconButton
import dev.kui.components.iconbutton.KuiIconButtonVariant
import dev.kui.components.input.KuiInput
import dev.kui.drawnColors
import dev.kui.isCloseTo
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiControlSizes
import dev.kui.theme.KuiTheme
import dev.kui.theme.neutralDarkColors
import dev.kui.theme.neutralLightColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Fills everything, so that any pixel in the middle shows the color of the icon. */
private val Block = kuiIcon("Block") { rect(0f, 0f, 24f, 24f, fill = Color.Black) }

/** An L: black on the left and at the bottom. */
private val Corner = kuiIcon("Corner", autoMirror = true) { path("M4 0v20h20", strokeWidth = 8f) }

@OptIn(ExperimentalTestApi::class)
class KuiIconTest {

    private fun ComposeUiTest.setIcon(
        appearance: KuiAppearance = KuiAppearance.Light,
        content: @Composable () -> Unit,
    ) = setContent {
        KuiTheme(appearance = appearance) {
            Box(Modifier.testTag("surface").background(Color.White)) { content() }
        }
    }

    private fun ComposeUiTest.middleOf(tag: String): Color {
        val colors = onNodeWithTag(tag, useUnmergedTree = true).drawnColors()
        return colors[colors.size / 2][colors[0].size / 2]
    }

    private fun assertColor(expected: Color, actual: Color) =
        assertTrue(actual.isCloseTo(expected), "expected $expected, but it is $actual")

    @Test
    fun isAnImageWithTheDescription() = runComposeUiTest {
        setIcon { KuiIcon(Block, contentDescription = "Search") }
        onNodeWithContentDescription("Search").assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Image))
    }

    @Test
    fun withoutADescriptionScreenReadersSkipIt() = runComposeUiTest {
        setIcon { KuiIcon(Block, contentDescription = null, modifier = Modifier.testTag("icon")) }
        onNodeWithTag("icon")
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Role))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))
    }

    @Test
    fun theThemeSetsTheSize() = runComposeUiTest {
        var sizes by mutableStateOf(KuiControlSizes.Default)
        setContent {
            KuiTheme(controlSizes = sizes) {
                KuiIcon(Block, "Theme")
                KuiIcon(Block, "Size", size = 32.dp)
                KuiIcon(Block, "Modifier", Modifier.size(48.dp))
            }
        }
        onNodeWithContentDescription("Theme").assertWidthIsEqualTo(16.dp).assertHeightIsEqualTo(16.dp)
        onNodeWithContentDescription("Size").assertWidthIsEqualTo(32.dp).assertHeightIsEqualTo(32.dp)
        onNodeWithContentDescription("Modifier").assertWidthIsEqualTo(48.dp).assertHeightIsEqualTo(48.dp)
        sizes = KuiControlSizes.Touch
        onNodeWithContentDescription("Theme").assertWidthIsEqualTo(20.dp).assertHeightIsEqualTo(20.dp)
        onNodeWithContentDescription("Size").assertWidthIsEqualTo(32.dp)
    }

    @Test
    fun keepsItsSizeWhenTheSystemFontGrows() = runComposeUiTest {
        setContent {
            KuiTheme {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 2f)) {
                    KuiButton(onClick = {}) {
                        Row {
                            KuiIcon(Block, contentDescription = null, modifier = Modifier.testTag("icon"))
                            KuiButtonText("Search")
                        }
                    }
                }
            }
        }
        onNodeWithTag("icon", useUnmergedTree = true).assertWidthIsEqualTo(16.dp).assertHeightIsEqualTo(16.dp)
    }

    @Test
    fun hasTheForegroundColorOfTheTheme() = runComposeUiTest {
        setIcon(KuiAppearance.Dark) { KuiIcon(Block, contentDescription = null) }
        assertColor(neutralDarkColors().foreground, middleOf("surface"))
    }

    @Test
    fun takesTheColorOfTheComponentAroundIt() = runComposeUiTest {
        val colors = neutralLightColors()
        val places = mapOf<String, Pair<Color, @Composable (@Composable () -> Unit) -> Unit>>(
            "primary button" to (colors.primaryForeground to { KuiButton(onClick = {}, content = it) }),
            "ghost button" to (colors.foreground to { KuiButton(onClick = {}, variant = KuiButtonVariant.Ghost, content = it) }),
            "icon button" to (colors.primaryForeground to { KuiIconButton("Search", onClick = {}, content = it) }),
            "destructive icon button" to
                (colors.destructiveForeground to { KuiIconButton("Delete", {}, variant = KuiIconButtonVariant.Destructive, content = it) }),
            "badge" to (colors.primaryForeground to { KuiBadge(content = it) }),
            "alert" to (colors.destructive to { KuiAlert(variant = KuiAlertVariant.Destructive, icon = it) {} }),
            "card" to (colors.cardForeground to { KuiCard(content = it) }),
            "input" to (colors.mutedForeground to { KuiInput(value = "", onValueChange = {}, leadingIcon = it) }),
        )
        setIcon {
            Column {
                for ((name, place) in places) {
                    place.second { KuiIcon(Block, contentDescription = null, modifier = Modifier.testTag(name)) }
                }
            }
        }
        for ((name, place) in places) {
            val drawn = middleOf(name)
            assertTrue(drawn.isCloseTo(place.first), "in a $name the icon is $drawn, not ${place.first}")
        }
    }

    @Test
    fun drawsInTheGivenColorOrInItsOwn() = runComposeUiTest {
        val logo = kuiIcon("Logo") { rect(0f, 0f, 24f, 24f, fill = Color.Green, stroke = null) }
        setIcon {
            Row {
                KuiIcon(logo, contentDescription = null, modifier = Modifier.testTag("tinted"), color = Color.Red)
                KuiIcon(logo, contentDescription = null, modifier = Modifier.testTag("own"), color = Color.Unspecified)
            }
        }
        assertColor(Color.Red, middleOf("tinted"))
        assertColor(Color.Green, middleOf("own"))
    }

    @Test
    fun flipsInRightToLeftLayoutsOnlyWhenAsked() = runComposeUiTest {
        val fixed = kuiIcon("Fixed") { path("M4 0v20h20", strokeWidth = 8f) }
        setIcon {
            Column {
                KuiIcon(Corner, null, Modifier.testTag("left to right"), size = 24.dp, color = Color.Black)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    KuiIcon(Corner, null, Modifier.testTag("flipped"), size = 24.dp, color = Color.Black)
                    KuiIcon(fixed, null, Modifier.testTag("fixed"), size = 24.dp, color = Color.Black)
                }
            }
        }
        fun blackSides(tag: String): List<Boolean> {
            val row = onNodeWithTag(tag, useUnmergedTree = true).drawnColors()[8]
            return listOf(row[3], row[20]).map { it.isCloseTo(Color.Black) }
        }
        assertEquals(listOf(true, false), blackSides("left to right"))
        assertEquals(listOf(false, true), blackSides("flipped"))
        assertEquals(listOf(true, false), blackSides("fixed"))
    }

    @Test
    fun strokeWidthChangesEveryLine() = runComposeUiTest {
        val line = kuiIcon("Line") { line(0f, 12f, 24f, 12f) }
        setIcon {
            Row {
                KuiIcon(line, null, Modifier.testTag("2"), size = 24.dp, color = Color.Black)
                KuiIcon(line, null, Modifier.testTag("6"), size = 24.dp, color = Color.Black, strokeWidth = 6f)
            }
        }
        fun thickness(tag: String) = onNodeWithTag(tag, useUnmergedTree = true).drawnColors().count { it[12].isCloseTo(Color.Black) }
        assertEquals(2, thickness("2"))
        assertEquals(6, thickness("6"))
    }

    @Test
    fun drawsTheGridOfTheSvgFile() = runComposeUiTest {
        // The lower right quarter of a grid that does not start at zero, twice as wide as high.
        val icon = kuiIcon("Wide", viewBox = "10 -20 40 20") { rect(30f, -10f, 20f, 10f, fill = Color.Black, stroke = null) }
        assertEquals(48.dp, icon.defaultWidth)
        assertEquals(24.dp, icon.defaultHeight)
        setIcon { KuiIcon(icon, contentDescription = null, size = 40.dp, color = Color.Black) }
        val colors = onNodeWithTag("surface").drawnColors()
        // 40 by 20, centered in 40 by 40.
        assertColor(Color.Black, colors[25][30])
        assertColor(Color.White, colors[25][10])
        assertColor(Color.White, colors[15][30])
        assertColor(Color.White, colors[33][30])
    }

    @Test
    fun aButtonReadsOnlyItsOwnName() = runComposeUiTest {
        setIcon { KuiIconButton("Delete", onClick = {}) { KuiIcon(Block, contentDescription = null) } }
        onNodeWithContentDescription("Delete").assertContentDescriptionEquals("Delete")
    }
}
