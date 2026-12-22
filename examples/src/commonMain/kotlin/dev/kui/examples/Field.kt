package dev.kui.examples

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.kui.components.field.KuiField
import dev.kui.components.input.KuiInput
import dev.kui.components.select.KuiSelect
import dev.kui.components.textarea.KuiTextarea

@Composable
fun FieldExample() {
    var email by remember { mutableStateOf("") }

    KuiField(
        label = "Email",
        modifier = Modifier.width(320.dp),
        description = "Receipts are sent to this address.",
    ) { field ->
        KuiInput(
            value = email,
            onValueChange = { email = it },
            modifier = field,
            placeholder = "you@example.com",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        )
    }
}

@Composable
fun FieldError() {
    var port by remember { mutableStateOf("99999") }
    val valid = port.toIntOrNull() in 1..65535

    KuiField(
        label = "Port",
        modifier = Modifier.width(320.dp),
        error = if (valid) null else "Enter a number from 1 to 65535.",
    ) { field ->
        KuiInput(
            value = port,
            onValueChange = { port = it },
            modifier = field,
            isError = !valid,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
    }
}

@Composable
fun FieldForm() {
    var topic by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.width(320.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        KuiField("Topic", required = true) { field ->
            KuiSelect(value = topic, onValueChange = { topic = it }, modifier = field, placeholder = "Choose a topic") {
                item("order", "An order")
                item("account", "My account")
                item("other", "Something else")
            }
        }
        KuiField("Message", description = "We answer within a day.") { field ->
            KuiTextarea(value = message, onValueChange = { message = it }, modifier = field)
        }
        KuiField("Reference", enabled = false) { field ->
            KuiInput(value = "2026-1187", onValueChange = {}, modifier = field, enabled = false)
        }
    }
}
