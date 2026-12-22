package dev.kui.showcase.mobile

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.kui.theme.KuiAppearance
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
            onNodeWithContentDescription("Back").assertExists("${destination.name} did not open")
            assertTrue(state.canGoBack)
            onNodeWithContentDescription("Back").performClick()
            mainClock.advanceTimeBy(1_000)
            assertFalse(state.canGoBack)
        }
    }

    @Test
    fun arrowsStopAtTheFirstAndLastExample() = showcaseTest {
        onNodeWithText("Separator").performScrollTo().performClick()
        waitForIdle()
        onNodeWithContentDescription("Previous example").assertIsNotEnabled()
        onNodeWithContentDescription("Next example").performClick()
        waitForIdle()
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
}
