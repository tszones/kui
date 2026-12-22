package dev.kui.examples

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
import dev.kui.components.icon.Italic
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.icon.LetterB
import dev.kui.components.icon.Strikethrough
import dev.kui.components.icon.TextAlignCenter
import dev.kui.components.icon.TextAlignEnd
import dev.kui.components.icon.TextAlignStart
import dev.kui.components.icon.Underline
import dev.kui.components.toggle.KuiToggle
import dev.kui.components.toggle.KuiToggleVariant
import dev.kui.components.togglegroup.KuiToggleGroup
import dev.kui.components.togglegroup.KuiToggleGroupItem

@Composable
fun ToggleGroupExample() {
    var range by remember { mutableStateOf("Week") }

    KuiToggleGroup(
        modifier = Modifier.semantics { contentDescription = "Range" },
        variant = KuiToggleVariant.Outline,
    ) {
        for (name in listOf("Day", "Week", "Month", "Year")) {
            KuiToggleGroupItem(selected = range == name, onClick = { range = name }, label = name)
        }
    }
}

@Composable
fun ToggleGroupSeveral() {
    var styles by remember { mutableStateOf(setOf("Bold")) }

    KuiToggleGroup(Modifier.semantics { contentDescription = "Text style" }) {
        for ((name, icon) in listOf(
            "Bold" to KuiIcons.LetterB,
            "Italic" to KuiIcons.Italic,
            "Underline" to KuiIcons.Underline,
            "Strikethrough" to KuiIcons.Strikethrough,
        )) {
            KuiToggle(
                checked = name in styles,
                onCheckedChange = { styles = if (it) styles + name else styles - name },
                label = name,
                showLabel = false,
            ) {
                KuiIcon(icon, contentDescription = null)
            }
        }
    }
}

@Composable
fun ToggleGroupIcons() {
    var align by remember { mutableStateOf<String?>("Start") }

    KuiToggleGroup(
        modifier = Modifier.semantics { contentDescription = "Alignment" },
        variant = KuiToggleVariant.Outline,
    ) {
        for ((name, icon) in listOf(
            "Start" to KuiIcons.TextAlignStart,
            "Center" to KuiIcons.TextAlignCenter,
            "End" to KuiIcons.TextAlignEnd,
        )) {
            KuiToggleGroupItem(
                selected = align == name,
                // Pressing the chosen one again leaves none.
                onClick = { align = if (align == name) null else name },
                label = name,
                showLabel = false,
            ) {
                KuiIcon(icon, contentDescription = null)
            }
        }
    }
}

@Composable
fun ToggleGroupFullWidth() {
    var delivery by remember { mutableStateOf("Pick up") }

    KuiToggleGroup(
        modifier = Modifier.width(360.dp).semantics { contentDescription = "Delivery" },
        variant = KuiToggleVariant.Outline,
    ) {
        for (name in listOf("Send home", "Pick up", "Locker")) {
            KuiToggleGroupItem(delivery == name, { delivery = name }, name, enabled = name != "Locker")
        }
    }
}
