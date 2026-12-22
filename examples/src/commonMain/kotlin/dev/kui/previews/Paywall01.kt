package dev.kui.previews

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import dev.kui.screens.paywall01.PaywallEvent
import dev.kui.screens.paywall01.PaywallPlan
import dev.kui.screens.paywall01.PaywallScreen
import dev.kui.screens.paywall01.PaywallState
import dev.kui.screens.paywall01.after
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

val ExamplePlans = listOf(
    PaywallPlan("year", "Every year", "$96 a year", detail = "$8 a month", badge = "Save 33%", freeDays = 14),
    PaywallPlan("month", "Every month", "$12 a month"),
)

@Composable
fun Paywall01() {
    var state by remember { mutableStateOf(PaywallState(ExamplePlans)) }
    val scope = rememberCoroutineScope()

    PaywallScreen(
        state = state,
        onEvent = { event ->
            state = state.after(event)
            if (state.loading == event) scope.launch {
                delay(1.2.seconds)
                state = state.copy(loading = null, message = if (event == PaywallEvent.Restore) "There is no purchase on this account." else null)
            }
        },
    )
}
