package dev.kui.examples

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import dev.kui.components.checkbox.KuiCheckbox
import dev.kui.components.label.KuiLabel

@Composable
fun CheckboxExample() {
    var checked by remember { mutableStateOf(true) }
    val source = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier.toggleable(
            value = checked,
            interactionSource = source,
            indication = null,
            role = Role.Checkbox,
            onValueChange = { checked = it },
        ),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KuiCheckbox(checked = checked, onCheckedChange = null, interactionSource = source)
        KuiLabel("Remember me")
    }
}

@Composable
fun CheckboxStates() {
    var first by remember { mutableStateOf(true) }
    var second by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CheckboxRow("Checked", checked = first, onCheckedChange = { first = it })
        CheckboxRow("Unchecked", checked = second, onCheckedChange = { second = it })
        CheckboxRow("Disabled, checked", checked = true, onCheckedChange = {}, enabled = false)
        CheckboxRow("Disabled, unchecked", checked = false, onCheckedChange = {}, enabled = false)
    }
}

@Composable
fun CheckboxWithoutLabel() {
    var selected by remember { mutableStateOf(true) }

    KuiCheckbox(
        checked = selected,
        onCheckedChange = { selected = it },
        modifier = Modifier.semantics { contentDescription = "Select row" },
    )
}

@Composable
private fun CheckboxRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier.toggleable(
            value = checked,
            interactionSource = source,
            indication = null,
            enabled = enabled,
            role = Role.Checkbox,
            onValueChange = onCheckedChange,
        ),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KuiCheckbox(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            interactionSource = source,
        )
        KuiLabel(label, enabled = enabled)
    }
}
