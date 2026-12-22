package dev.kui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.kui.previews.ExamplePlans
import dev.kui.previews.ExampleProfile
import dev.kui.screens.error01.ErrorEvent
import dev.kui.screens.error01.ErrorProblem
import dev.kui.screens.error01.ErrorScreen
import dev.kui.screens.error01.ErrorState
import dev.kui.screens.error01.after
import dev.kui.screens.error01.failed
import dev.kui.screens.onboarding01.OnboardingEvent
import dev.kui.screens.onboarding01.OnboardingScreen
import dev.kui.screens.onboarding01.OnboardingState
import dev.kui.screens.onboarding01.OnboardingStep
import dev.kui.screens.onboarding01.after
import dev.kui.screens.paywall01.PaywallEvent
import dev.kui.screens.paywall01.PaywallScreen
import dev.kui.screens.paywall01.PaywallState
import dev.kui.screens.paywall01.after
import dev.kui.screens.profile01.ProfileAboutLength
import dev.kui.screens.profile01.ProfileEvent
import dev.kui.screens.profile01.ProfileScreen
import dev.kui.screens.profile01.ProfileState
import dev.kui.screens.profile01.after
import dev.kui.screens.profile01.saved
import dev.kui.theme.KuiTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class MoreScreensTest {
    private fun ComposeUiTest.onAPhone(content: @Composable () -> Unit) = setContent {
        KuiTheme { Box(Modifier.requiredSize(390.dp, 720.dp)) { content() } }
    }

    @Test
    fun aProfileIsEditedAndSaved() = runComposeUiTest {
        var state by mutableStateOf(ProfileState(ExampleProfile))
        onAPhone { ProfileScreen(state, onEvent = { state = state.after(it) }) }
        onNodeWithText("Edit profile").performClick()
        waitForIdle()
        onNodeWithContentDescription("Name").performTextReplacement("")
        onNodeWithText("Save").performClick()
        waitForIdle()
        assertFalse(assertNotNull(state.edit).saving)
        onNodeWithContentDescription("Name").assertIsFocused().performTextReplacement(" Maya Lin ")
        onNodeWithText("Save").performClick()
        waitForIdle()
        assertTrue(assertNotNull(state.edit).saving)
        state = state.saved()
        waitForIdle()
        assertNull(state.edit)
        onNodeWithText("Maya Lin").assertExists()
        assertEquals(ExampleProfile.copy(name = "Maya Lin"), state.profile)
    }

    @Test
    fun aProfileKeepsWhatIsSavedUntilThen() {
        val editing = ProfileState(ExampleProfile).after(ProfileEvent.Edit).after(ProfileEvent.AboutChange("x".repeat(500)))
        assertEquals(ProfileAboutLength, editing.edit?.about?.length)
        assertNotNull(editing.after(ProfileEvent.WebsiteChange("harbor")).after(ProfileEvent.Save).edit?.websiteError)
        for (website in listOf("", "harbor.example", "https://harbor.example/shop")) {
            assertNull(editing.after(ProfileEvent.WebsiteChange(website)).after(ProfileEvent.Save).edit?.websiteError, website)
        }
        assertEquals(ProfileState(ExampleProfile), editing.after(ProfileEvent.CancelEdit))
    }

    @Test
    fun onboardingAsksOneThingAtATime() = runComposeUiTest {
        var state by mutableStateOf(OnboardingState())
        onAPhone { OnboardingScreen(state, onEvent = { state = state.after(it) }) }
        onNodeWithText("Continue").performClick()
        waitForIdle()
        onNodeWithContentDescription("Shop name").assertIsFocused().performTextInput("Harbor")
        onNodeWithContentDescription("Shop name").performImeAction()
        waitForIdle()
        onNodeWithText("Step 2 of 3").assertIsDisplayed()
        onNodeWithText("Continue").performClick()
        waitForIdle()
        onNodeWithText("Choose at least one").assertExists()
        onNodeWithText("Ceramics").performClick()
        onNodeWithText("Continue").performClick()
        waitForIdle()
        onNodeWithText("Back").performClick()
        waitForIdle()
        assertEquals(OnboardingStep.Products, state.step)
        assertEquals(setOf("Ceramics"), state.sells)
        state = state.after(OnboardingEvent.Next).after(OnboardingEvent.Next)
        assertTrue(state.saving)
    }

    @Test
    fun thePaywallSaysWhatItCosts() = runComposeUiTest {
        var state by mutableStateOf(PaywallState())
        onAPhone { PaywallScreen(state, onEvent = { state = state.after(it) }) }
        assertNull(state.after(PaywallEvent.Subscribe).loading)
        // The first plan is chosen as soon as the prices are there.
        state = state.copy(plans = ExamplePlans)
        waitForIdle()
        onNodeWithText("Then $96 a year. Cancel at any time.").assertIsDisplayed()
        onNodeWithText("Every month").performScrollTo().performClick()
        waitForIdle()
        onNodeWithText("Every month").assertIsSelected()
        onNodeWithText("$12 a month. Cancel at any time.").assertIsDisplayed()
        onNodeWithText("Subscribe").performClick()
        assertEquals(PaywallEvent.Subscribe, state.loading)
        assertEquals("month", state.selected?.id)
    }

    @Test
    fun anErrorSaysThatItTriedAgain() = runComposeUiTest {
        var state by mutableStateOf(ErrorState(ErrorProblem.Offline))
        onAPhone { ErrorScreen(state, onEvent = { state = state.after(it) }) }
        onNodeWithText("Try again").performClick()
        assertTrue(state.retrying)
        state = state.failed().after(ErrorEvent.Retry).failed()
        waitForIdle()
        onNodeWithText("Tried 2 times. It still does not work.").assertExists()
        state = ErrorState(ErrorProblem.NotFound)
        waitForIdle()
        onNodeWithText("Try again").assertDoesNotExist()
    }
}
