package dev.kui.showcase.mobile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import dev.kui.components.toast.KuiToaster
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiTheme
import dev.kui.theme.KuiTypography
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class ShowcaseAppTest {
    private lateinit var state: ShowcaseState
    private val stored = mutableListOf<KuiAppearance>()

    private fun showcaseTest(block: suspend ComposeUiTest.() -> Unit) = runComposeUiTest {
        setContent {
            state = rememberShowcaseState(KuiAppearance.Light) { stored += it }
            ShowcaseApp(state)
        }
        block()
    }

    @Test
    fun slugsAreUnique() {
        assertEquals(Destinations.size, Destinations.map { it.slug }.toSet().size)
    }

    @Test
    fun searchFiltersTheList() = showcaseTest {
        onNodeWithContentDescription("Search").performTextInput("but")
        waitForIdle()
        onNodeWithText("Icon Button").assertExists()
        onNodeWithText("Badge").assertDoesNotExist()

        onNodeWithContentDescription("Clear search").performClick()
        waitForIdle()
        onNodeWithText("Badge").assertExists()
    }

    @Test
    fun everyPageOpensAndGoesBack() = showcaseTest {
        // The loading examples animate forever, so the clock is moved by hand.
        mainClock.autoAdvance = false
        Destinations.forEach { destination ->
            runOnUiThread { state.open(destination) }
            mainClock.advanceTimeBy(1_000)
            assertTrue(state.canGoBack)
            if (destination in RegistryScreens) {
                runOnUiThread { state.back() }
            } else {
                // The example of the top bar has a back button too. The one of the app is drawn above the page.
                val back = onAllNodesWithContentDescription("Back").onLast()
                back.assertExists("${destination.name} did not open")
                back.performClick()
            }
            mainClock.advanceTimeBy(1_000)
            assertFalse(state.canGoBack)
        }
    }

    @Test
    fun arrowsStopAtTheFirstAndLastExample() = showcaseTest {
        onNodeWithText("Separator").performScrollTo().performClick()
        waitForIdle()
        onNodeWithContentDescription("Previous example").assertIsNotEnabled()
        repeat(Components.first { it.name == "Separator" }.examples.size - 1) {
            onNodeWithContentDescription("Next example").performClick()
            waitForIdle()
        }
        onNodeWithContentDescription("Next example").assertIsNotEnabled()
    }

    @Test
    fun themeMenuChangesAndStoresTheTheme() = showcaseTest {
        onNodeWithContentDescription("Theme").performClick()
        onNodeWithText("Light").assertIsSelected()
        onNodeWithText("Dark").performClick()
        waitForIdle()
        assertEquals(KuiAppearance.Dark, state.appearance)
        assertEquals(listOf(KuiAppearance.Dark), stored)
        onNodeWithText("System").assertDoesNotExist()
    }

    @Test
    fun allTextFollowsTheFontOfTheTheme() = runComposeUiTest {
        mainClock.autoAdvance = false
        fun TextStyle.monospace() = copy(fontFamily = FontFamily.Monospace)
        val typography = with(KuiTypography.Default) {
            KuiTypography(
                display.monospace(), heading.monospace(), title.monospace(),
                body.monospace(), label.monospace(), caption.monospace(),
            )
        }
        var example by mutableStateOf<@Composable () -> Unit>({})
        setContent { KuiTheme(KuiAppearance.Light, typography = typography) { KuiToaster { key(example) { example() } } } }

        val texts = SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult)
        Components.forEach { page ->
            var checked = 0
            page.examples.forEach {
                runOnUiThread { example = it.content }
                mainClock.advanceTimeBy(500)
                onAllNodes(texts, useUnmergedTree = true).fetchSemanticsNodes().forEach { node ->
                    val layouts = mutableListOf<TextLayoutResult>()
                    runOnUiThread { node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts) }
                    layouts.forEach { layout ->
                        val input = layout.layoutInput
                        assertEquals(FontFamily.Monospace, input.style.fontFamily, "${page.name}: ${input.text}")
                        checked++
                    }
                }
            }
            println("${page.name}: $checked texts")
        }
    }
}
