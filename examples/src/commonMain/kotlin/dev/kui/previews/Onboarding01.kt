package dev.kui.previews

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import dev.kui.screens.onboarding01.OnboardingEvent
import dev.kui.screens.onboarding01.OnboardingScreen
import dev.kui.screens.onboarding01.OnboardingState
import dev.kui.screens.onboarding01.after
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun Onboarding01() {
    var state by remember { mutableStateOf(OnboardingState()) }
    val scope = rememberCoroutineScope()

    OnboardingScreen(
        state = state,
        onEvent = { event ->
            state = state.after(event)
            if (event == OnboardingEvent.Skip) state = OnboardingState()
            if (event == OnboardingEvent.Next && state.saving) scope.launch {
                delay(1.2.seconds)
                state = OnboardingState()
            }
        },
    )
}
