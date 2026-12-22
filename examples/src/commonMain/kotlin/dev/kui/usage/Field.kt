package dev.kui.usage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.kui.components.field.KuiField
import dev.kui.components.input.KuiInput

@Composable
fun NameField() {
    var name by remember { mutableStateOf("") }

    KuiField("Name", description = "Shown on your profile.") { field ->
        KuiInput(
            value = name,
            onValueChange = { name = it },
            modifier = field,
        )
    }
}
