package dev.kui.examples

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.kui.components.label.KuiLabel
import dev.kui.components.radiogroup.KuiRadioButton
import dev.kui.components.radiogroup.KuiRadioGroup

@Composable
fun RadioGroupExample() {
    var plan by remember { mutableStateOf("Pro") }

    KuiRadioGroup(modifier = Modifier.semantics { contentDescription = "Plan" }) {
        listOf("Free", "Pro", "Team").forEach { option ->
            RadioRow(option, selected = plan == option, onClick = { plan = option })
        }
    }
}

@Composable
fun RadioGroupStates() {
    var option by remember { mutableIntStateOf(0) }

    KuiRadioGroup {
        RadioRow("Selected", selected = option == 0, onClick = { option = 0 })
        RadioRow("Unselected", selected = option == 1, onClick = { option = 1 })
        RadioRow("Disabled", selected = false, onClick = {}, enabled = false)
    }
}

@Composable
private fun RadioRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier.selectable(
            selected = selected,
            interactionSource = source,
            indication = null,
            enabled = enabled,
            role = Role.RadioButton,
            onClick = onClick,
        ),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KuiRadioButton(
            selected = selected,
            onClick = null,
            enabled = enabled,
            interactionSource = source,
        )
        KuiLabel(label, enabled = enabled)
    }
}
