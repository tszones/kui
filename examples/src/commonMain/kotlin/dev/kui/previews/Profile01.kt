package dev.kui.previews

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import dev.kui.screens.profile01.Profile
import dev.kui.screens.profile01.ProfileActivity
import dev.kui.screens.profile01.ProfileEvent
import dev.kui.screens.profile01.ProfileScreen
import dev.kui.screens.profile01.ProfileState
import dev.kui.screens.profile01.after
import dev.kui.screens.profile01.saved
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

val ExampleProfile = Profile(
    name = "Maya Chen",
    title = "Potter and owner of Harbor Goods",
    about = "I make mugs and bowls in a small studio by the river, and sell them next to things from friends.",
    location = "Lisbon, Portugal",
    website = "harbor.example",
    joined = "March 2024",
    numbers = listOf("5" to "Products", "214" to "Orders", "4.9" to "Rating"),
    activity = listOf(
        ProfileActivity("1", "Sent order #2045", "Enamel mug, to Bristol", "9:20"),
        ProfileActivity("2", "Answered Priya Nair", "About two parcels for one order", "9:15"),
        ProfileActivity("3", "Changed the price of Linen apron", "From $58 to $54", "Yesterday"),
        ProfileActivity("4", "Added Wool beanie", "32 in stock, in 4 colors", "Mon"),
        ProfileActivity("5", "Refunded order #2044", "$72.50 to Lea Martin", "Sun"),
    ),
)

@Composable
fun Profile01() {
    var state by remember { mutableStateOf(ProfileState(ExampleProfile)) }
    val scope = rememberCoroutineScope()

    ProfileScreen(
        state = state,
        onEvent = { event ->
            state = state.after(event)
            if (event == ProfileEvent.Save && state.edit?.saving == true) scope.launch {
                delay(1.seconds)
                state = state.saved()
            }
        },
    )
}
