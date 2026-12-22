package dev.kui.examples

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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.kui.components.icon.Check
import dev.kui.components.icon.Copy
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.icon.Search
import dev.kui.components.icon.X
import dev.kui.components.input.KuiInput
import dev.kui.components.input.KuiPasswordInput
import dev.kui.components.inputgroup.KuiInputGroup
import dev.kui.components.inputgroup.KuiInputGroupButton
import dev.kui.components.inputgroup.KuiInputGroupText
import dev.kui.components.text.KuiText

@Composable
fun InputGroupExample() {
    var product by remember { mutableStateOf("") }

    KuiInputGroup(Modifier.width(320.dp)) {
        KuiIcon(KuiIcons.Search, contentDescription = null)
        KuiInput(
            value = product,
            onValueChange = { product = it },
            modifier = Modifier.semantics { contentDescription = "Search products" },
            placeholder = "Search products",
        )
        if (product.isNotEmpty()) {
            KuiInputGroupButton(onClick = { product = "" }, contentDescription = "Clear") {
                KuiIcon(KuiIcons.X, contentDescription = null)
            }
        }
    }
}

@Composable
fun InputGroupTexts() {
    var domain by remember { mutableStateOf("kui.tszones.com") }
    var amount by remember { mutableStateOf("120") }

    Column(Modifier.width(320.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        KuiInputGroup {
            KuiInputGroupText("https://")
            KuiInput(
                value = domain,
                onValueChange = { domain = it },
                modifier = Modifier.semantics { contentDescription = "Domain" },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            )
        }
        KuiInputGroup {
            KuiInputGroupText("$")
            KuiInput(
                value = amount,
                onValueChange = { amount = it },
                modifier = Modifier.semantics { contentDescription = "Amount in US dollars" },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
            KuiInputGroupText("USD")
        }
    }
}

@Composable
fun InputGroupButtons() {
    var secret by remember { mutableStateOf("correct-horse") }
    var shown by remember { mutableStateOf(false) }
    var copied by remember { mutableStateOf(false) }

    Column(Modifier.width(320.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        KuiInputGroup {
            KuiPasswordInput(
                value = secret,
                onValueChange = { secret = it },
                modifier = Modifier.semantics { contentDescription = "Password" },
                textObfuscationMode = if (shown) TextObfuscationMode.Visible else TextObfuscationMode.Hidden,
            )
            KuiInputGroupButton(onClick = { shown = !shown }) { KuiText(if (shown) "Hide" else "Show") }
        }
        KuiInputGroup {
            KuiInput(
                value = "npx kui-kt add input-group",
                onValueChange = {},
                modifier = Modifier.semantics { contentDescription = "Command" },
                readOnly = true,
            )
            KuiInputGroupButton(onClick = { copied = true }, contentDescription = if (copied) "Copied" else "Copy") {
                KuiIcon(if (copied) KuiIcons.Check else KuiIcons.Copy, contentDescription = null)
            }
        }
    }
}

@Composable
fun InputGroupStates() {
    var username by remember { mutableStateOf("ada lovelace") }

    Column(Modifier.width(320.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        KuiInputGroup {
            KuiInputGroupText("@")
            KuiInput(
                value = username,
                onValueChange = { username = it },
                modifier = Modifier.semantics { contentDescription = "Username" },
                isError = ' ' in username,
                errorDescription = "A username has no spaces",
            )
        }
        KuiInputGroup {
            KuiInputGroupText("@")
            KuiInput(
                value = "grace",
                onValueChange = {},
                modifier = Modifier.semantics { contentDescription = "Reviewer" },
                enabled = false,
            )
        }
    }
}
