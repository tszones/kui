package dev.kui.examples

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.kui.components.input.KuiInput
import dev.kui.components.input.KuiPasswordInput
import dev.kui.components.label.KuiLabel
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.theme.LocalKuiColors

@Composable
fun InputExample() {
    var email by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.width(320.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        KuiLabel("Email")
        KuiInput(
            value = email,
            onValueChange = { email = it },
            modifier = Modifier.semantics { contentDescription = "Email" },
            placeholder = "you@example.com",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        )
    }
}

@Composable
fun InputStates() {
    var text by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.width(320.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        KuiInput(value = text, onValueChange = { text = it }, placeholder = "Placeholder")
        KuiInput(value = "Read-only value", onValueChange = {}, readOnly = true)
        KuiInput(value = "Disabled value", onValueChange = {}, enabled = false)
    }
}

@Composable
fun InputError() {
    var email by remember { mutableStateOf("ada.example.com") }
    val invalid = '@' !in email

    Column(
        modifier = Modifier.width(320.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        KuiLabel("Email")
        KuiInput(
            value = email,
            onValueChange = { email = it },
            modifier = Modifier.semantics { contentDescription = "Email" },
            isError = invalid,
            errorDescription = "Enter a valid email address",
        )
        if (invalid) {
            KuiText(
                text = "Enter a valid email address",
                variant = KuiTextVariant.Caption,
                color = LocalKuiColors.current.destructive,
            )
        }
    }
}

@Composable
fun InputIcons() {
    var handle by remember { mutableStateOf("kui") }
    var price by remember { mutableStateOf("24") }
    val muted = LocalKuiColors.current.mutedForeground

    Column(
        modifier = Modifier.width(320.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        KuiInput(
            value = handle,
            onValueChange = { handle = it },
            modifier = Modifier.semantics { contentDescription = "Handle" },
            leadingIcon = { KuiText("@", color = muted) },
        )
        KuiInput(
            value = price,
            onValueChange = { price = it },
            modifier = Modifier.semantics { contentDescription = "Price" },
            trailingIcon = { KuiText("USD", color = muted) },
        )
    }
}

@Composable
fun InputPassword() {
    var password by remember { mutableStateOf("correct-horse") }
    var visible by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.width(320.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        KuiLabel("Password")
        KuiPasswordInput(
            value = password,
            onValueChange = { password = it },
            modifier = Modifier.semantics { contentDescription = "Password" },
            textObfuscationMode = if (visible) TextObfuscationMode.Visible else TextObfuscationMode.System,
            trailingIcon = {
                KuiText(
                    text = if (visible) "Hide" else "Show",
                    modifier = Modifier.clickable(role = Role.Button) { visible = !visible },
                    color = LocalKuiColors.current.mutedForeground,
                )
            },
        )
    }
}

@Composable
fun InputDigits() {
    var port by remember { mutableStateOf("1024") }

    Column(
        modifier = Modifier.width(320.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        KuiLabel("Port")
        KuiInput(
            value = port,
            onValueChange = { text -> port = text.filter(Char::isDigit) },
            modifier = Modifier.semantics { contentDescription = "Port" },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
    }
}
