package dev.kui.examples

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.kui.components.label.KuiLabel
import dev.kui.components.textarea.KuiTextarea

@Composable
fun TextareaExample() {
    var notes by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.width(320.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        KuiLabel("Notes")
        KuiTextarea(
            value = notes,
            onValueChange = { notes = it },
            modifier = Modifier.semantics { contentDescription = "Notes" },
            placeholder = "Anything we should know?",
        )
    }
}

@Composable
fun TextareaStates() {
    var text by remember { mutableStateOf("Hm") }

    Column(
        modifier = Modifier.width(320.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        KuiTextarea(
            value = text,
            onValueChange = { text = it },
            isError = true,
            errorDescription = "Write at least one sentence",
            minLines = 2,
        )
        KuiTextarea(value = "Read-only value", onValueChange = {}, readOnly = true, minLines = 2)
        KuiTextarea(value = "Disabled value", onValueChange = {}, enabled = false, minLines = 2)
    }
}

@Composable
fun TextareaLines() {
    var message by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.width(320.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        KuiLabel("Message")
        KuiTextarea(
            value = message,
            onValueChange = { message = it },
            modifier = Modifier.semantics { contentDescription = "Message" },
            placeholder = "Grows from 2 to 4 lines",
            minLines = 2,
            maxLines = 4,
        )
    }
}
