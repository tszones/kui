package dev.kui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.kui.previews.ExampleAccount
import dev.kui.screens.settings01.SettingsEvent
import dev.kui.screens.settings01.SettingsNotification
import dev.kui.screens.settings01.SettingsScreen
import dev.kui.screens.settings01.SettingsSection
import dev.kui.screens.settings01.SettingsState
import dev.kui.screens.settings01.after
import dev.kui.screens.settings01.loaded
import dev.kui.theme.KuiTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class Settings01Test {
    private var state by mutableStateOf(SettingsState().loaded(ExampleAccount))

    private fun ComposeUiTest.show(width: Dp) = setContent {
        KuiTheme {
            Box(Modifier.requiredSize(width, 760.dp)) {
                SettingsScreen(state, onEvent = { state = state.after(it) })
            }
        }
    }

    @Test
    fun aPhoneOpensOnePageAtATime() = runComposeUiTest {
        show(390.dp)
        onNodeWithText("Weekly summary").assertDoesNotExist()
        onNodeWithText("Notifications").performClick()
        onNodeWithText("Weekly summary").assertExists()
        onNodeWithText("Sign out").assertDoesNotExist()
        onNodeWithContentDescription("Back").performClick()
        assertNull(state.section)
        onNodeWithText("Sign out").assertExists()
    }

    @Test
    fun aWideWindowShowsTheListNextToThePage() = runComposeUiTest {
        show(1000.dp)
        onNodeWithText("Save changes").assertExists()
        onNodeWithText("Security").performClick()
        waitForIdle()
        onNodeWithText("Windows PC").assertExists()
        onNodeWithText("Appearance").assertExists()
    }

    @Test
    fun savesOnlyWhatIsValid() = runComposeUiTest {
        show(1000.dp)
        onNodeWithText("Save changes").assertIsNotEnabled()
        onNodeWithContentDescription("Name").performTextReplacement(" ")
        onNodeWithText("Save changes").assertIsEnabled().performClick()
        waitForIdle()
        onNodeWithText("Enter your name").assertExists()
        assertFalse(state.saving)
        onNodeWithContentDescription("Name").performTextReplacement("Maya Lin")
        onNodeWithText("Save changes").performClick()
        waitForIdle()
        assertTrue(state.saving)
        assertNull(state.nameError)
    }

    @Test
    fun asksBeforeItDeletes() = runComposeUiTest {
        state = state.copy(section = SettingsSection.Security)
        show(1000.dp)
        state = state.after(SettingsEvent.DeleteAccount)
        waitForIdle()
        onNodeWithText("Delete your account?").assertExists()
        onNodeWithText("Cancel").performClick()
        waitForIdle()
        assertFalse(state.confirmingDelete)
        assertFalse(state.deleting)
    }

    @Test
    fun switchesChangeAtOnce() {
        val off = state.after(SettingsEvent.NotificationChange(SettingsNotification.Orders, on = false))
        assertFalse(SettingsNotification.Orders in assertNotNull(off.account).notifications)
        assertEquals(ExampleAccount, off.after(SettingsEvent.NotificationChange(SettingsNotification.Orders, on = true)).account)
        assertEquals(listOf("1", "3"), state.after(SettingsEvent.SignOutDevice("2")).account?.devices?.map { it.id })
        // Before the account is there, nothing can change.
        assertEquals(SettingsState(), SettingsState().after(SettingsEvent.TwoFactorChange(true)))
    }
}
