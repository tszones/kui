package dev.kui.examples

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.unit.dp
import dev.kui.components.label.KuiLabel
import dev.kui.components.separator.KuiSeparator
import dev.kui.components.switch.KuiSwitch

@Composable
fun SwitchExample() {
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

@Composable
fun SwitchStates() {
    var first by remember { mutableStateOf(true) }
    var second by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SwitchRow("On", checked = first, onCheckedChange = { first = it })
        SwitchRow("Off", checked = second, onCheckedChange = { second = it })
        SwitchRow("Disabled, on", checked = true, onCheckedChange = {}, enabled = false)
        SwitchRow("Disabled, off", checked = false, onCheckedChange = {}, enabled = false)
    }
}

@Composable
fun SwitchSettings() {
    var summary by remember { mutableStateOf(true) }
    var news by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.width(320.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SettingRow("Weekly summary", checked = summary, onCheckedChange = { summary = it })
        KuiSeparator()
        SettingRow("Product news", checked = news, onCheckedChange = { news = it })
    }
}

@Composable
private fun SwitchRow(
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
            role = Role.Switch,
            onValueChange = onCheckedChange,
        ),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KuiSwitch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            interactionSource = source,
        )
        KuiLabel(label, enabled = enabled)
    }
}

@Composable
private fun SettingRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                interactionSource = source,
                indication = null,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KuiLabel(label, modifier = Modifier.weight(1f))
        KuiSwitch(checked = checked, onCheckedChange = null, interactionSource = source)
    }
}
