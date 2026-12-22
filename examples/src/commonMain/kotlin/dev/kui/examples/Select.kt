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
import dev.kui.components.select.KuiSelect
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.theme.LocalKuiColors

@Composable
fun SelectExample() {
    var fruit by remember { mutableStateOf<String?>(null) }

    KuiSelect(
        value = fruit,
        onValueChange = { fruit = it },
        modifier = Modifier.width(240.dp).semantics { contentDescription = "Fruit" },
        placeholder = "Choose a fruit",
    ) {
        for (name in listOf("Apple", "Banana", "Blueberry", "Grape", "Pineapple")) item(name, name)
    }
}

@Composable
fun SelectGroups() {
    var zone by remember { mutableStateOf("Europe/Lisbon") }

    KuiSelect(
        value = zone,
        onValueChange = { zone = it },
        modifier = Modifier.width(280.dp).semantics { contentDescription = "Time zone" },
    ) {
        label("Europe")
        item("Europe/Lisbon", "Lisbon (GMT)")
        item("Europe/Berlin", "Berlin (GMT+1)")
        item("Europe/Athens", "Athens (GMT+2)")
        separator()
        label("Asia")
        item("Asia/Dubai", "Dubai (GMT+4)")
        item("Asia/Tokyo", "Tokyo (GMT+9)")
        item("Asia/Seoul", "Seoul (GMT+9)", enabled = false)
    }
}

@Composable
fun SelectForm() {
    var role by remember { mutableStateOf<String?>(null) }
    val message = "Choose what this person can do."

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        KuiLabel("Role")
        KuiSelect(
            value = role,
            onValueChange = { role = it },
            modifier = Modifier.semantics { contentDescription = "Role" },
            isError = role == null,
            errorDescription = message,
            placeholder = "Choose a role",
        ) {
            item("viewer", "Viewer")
            item("editor", "Editor")
            item("owner", "Owner")
        }
        if (role == null) {
            KuiText(message, variant = KuiTextVariant.Caption, color = LocalKuiColors.current.destructive)
        }
    }
}

@Composable
fun SelectLong() {
    var year by remember { mutableStateOf(1990) }

    KuiSelect(
        value = year,
        onValueChange = { year = it },
        modifier = Modifier.width(140.dp).semantics { contentDescription = "Year of birth" },
    ) {
        for (it in 2026 downTo 1900) item(it, "$it")
    }
}

@Composable
fun SelectDisabled() {
    KuiSelect(
        value = "Monthly",
        onValueChange = {},
        modifier = Modifier.width(200.dp).semantics { contentDescription = "Billing" },
        enabled = false,
    ) {
        item("Monthly", "Monthly")
    }
}
