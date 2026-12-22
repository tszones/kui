package dev.kui.usage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import dev.kui.components.numberinput.KuiNumberInput

@Composable
fun GuestsInput() {
    var guests by remember { mutableStateOf<Int?>(2) }

    KuiNumberInput(
        value = guests,
        onValueChange = { guests = it },
        modifier = Modifier.semantics { contentDescription = "Guests" },
        range = 1..12,
    )
}
