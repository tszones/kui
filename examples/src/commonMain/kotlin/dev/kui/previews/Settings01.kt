package dev.kui.previews

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import dev.kui.screens.settings01.SettingsAccount
import dev.kui.screens.settings01.SettingsDevice
import dev.kui.screens.settings01.SettingsEvent
import dev.kui.screens.settings01.SettingsNotification
import dev.kui.screens.settings01.SettingsScreen
import dev.kui.screens.settings01.SettingsState
import dev.kui.screens.settings01.after
import dev.kui.screens.settings01.loaded
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

val ExampleAccount = SettingsAccount(
    name = "Maya Chen",
    email = "maya@harbor.app",
    notifications = setOf(SettingsNotification.Orders, SettingsNotification.Messages, SettingsNotification.Summary),
    twoFactor = true,
    devices = listOf(
        SettingsDevice("1", "MacBook Pro", "Lisbon, now", isThisDevice = true),
        SettingsDevice("2", "Pixel 10", "Lisbon, 2 hours ago", isPhone = true),
        SettingsDevice("3", "Windows PC", "Porto, 14 December"),
    ),
)

@Composable
fun Settings01() {
    var state by remember { mutableStateOf(SettingsState().loaded(ExampleAccount)) }
    val scope = rememberCoroutineScope()

    SettingsScreen(
        state = state,
        onEvent = { event ->
            state = state.after(event)
            scope.launch {
                if (event == SettingsEvent.SaveProfile && state.saving) {
                    delay(1.seconds)
                    state = state.copy(account = state.account?.copy(name = state.name, email = state.email), saving = false, saved = true)
                }
                if (event == SettingsEvent.ConfirmDelete) {
                    delay(1.seconds)
                    state = SettingsState().loaded(ExampleAccount)
                }
            }
        },
    )
}
