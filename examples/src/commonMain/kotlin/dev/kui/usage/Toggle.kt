package dev.kui.usage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.kui.components.toggle.KuiToggle

@Composable
fun MuteToggle() {
    var muted by remember { mutableStateOf(false) }

    KuiToggle(
        checked = muted,
        onCheckedChange = { muted = it },
        label = "Mute",
    )
}
