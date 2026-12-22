package dev.kui.usage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import dev.kui.components.input.KuiInput
import dev.kui.components.inputgroup.KuiInputGroup
import dev.kui.components.inputgroup.KuiInputGroupText

@Composable
fun WebsiteInput() {
    var website by remember { mutableStateOf("") }

    KuiInputGroup {
        KuiInputGroupText("https://")
        KuiInput(
            value = website,
            onValueChange = { website = it },
            modifier = Modifier.semantics { contentDescription = "Site" },
        )
    }
}
