package dev.kui.examples

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.kui.components.input.KuiInput
import dev.kui.components.label.KuiLabel
import dev.kui.components.switch.KuiSwitch

@Composable
fun LabelExample() {
    var name by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.width(320.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        KuiLabel("Project name")
        KuiInput(
            value = name,
            onValueChange = { name = it },
            modifier = Modifier.semantics { contentDescription = "Project name" },
            placeholder = "kui",
        )
    }
}

@Composable
fun LabelStates() {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        KuiLabel("Enabled")
        KuiLabel("Disabled", enabled = false)
    }
}

@Composable
fun LabelRow() {
    var notifications by remember { mutableStateOf(true) }
    val source = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier.toggleable(
            value = notifications,
            interactionSource = source,
            indication = null,
            role = Role.Switch,
            onValueChange = { notifications = it },
        ),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KuiSwitch(checked = notifications, onCheckedChange = null, interactionSource = source)
        KuiLabel("Email notifications")
    }
}
