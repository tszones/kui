package dev.kui.previews

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import dev.kui.screens.empty01.EmptyScreen
import dev.kui.screens.empty01.EmptyState
import dev.kui.screens.empty01.after
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun Empty01() {
    var state by remember { mutableStateOf(EmptyState()) }
    val scope = rememberCoroutineScope()

    EmptyScreen(
        state = state,
        onEvent = { event ->
            state = state.after(event)
            scope.launch {
                delay(1.seconds)
                state = state.copy(loading = null)
            }
        },
    )
}
