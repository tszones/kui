package dev.kui.previews

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import dev.kui.screens.error01.ErrorScreen
import dev.kui.screens.error01.ErrorState
import dev.kui.screens.error01.after
import dev.kui.screens.error01.failed
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun Error01() {
    var state by remember { mutableStateOf(ErrorState(code = "7F3A-91C2")) }
    val scope = rememberCoroutineScope()

    ErrorScreen(
        state = state,
        onEvent = { event ->
            state = state.after(event)
            if (state.retrying) scope.launch {
                delay(1.2.seconds)
                state = state.failed()
            }
        },
    )
}
