package dev.kui.usage

import androidx.compose.runtime.Composable
import dev.kui.components.empty.KuiEmpty

@Composable
fun NoResults() {
    KuiEmpty(
        title = "No results",
        description = "Try a different search.",
    )
}
