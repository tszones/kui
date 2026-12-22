package dev.kui.usage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import dev.kui.components.slider.KuiSlider

@Composable
fun VolumeSlider() {
    var volume by remember { mutableStateOf(50f) }

    KuiSlider(
        value = volume,
        onValueChange = { volume = it },
        modifier = Modifier.semantics { contentDescription = "Volume" },
    )
}
