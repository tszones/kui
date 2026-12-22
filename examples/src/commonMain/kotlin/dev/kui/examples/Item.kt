package dev.kui.examples

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonSize
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.icon.Bell
import dev.kui.components.icon.Cloud
import dev.kui.components.icon.Globe
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.item.KuiItem
import dev.kui.components.item.KuiItemChevron
import dev.kui.components.item.KuiItemDescription
import dev.kui.components.item.KuiItemGroup
import dev.kui.components.item.KuiItemTitle
import dev.kui.components.item.KuiItemValue
import dev.kui.components.item.KuiItemVariant
import dev.kui.components.radiogroup.KuiRadioButton
import dev.kui.components.switch.KuiSwitch
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.theme.LocalKuiColors

@Composable
fun ItemExample() {
    var sync by remember { mutableStateOf(true) }

    KuiItemGroup(Modifier.width(360.dp)) {
        KuiItem(
            checked = sync,
            onCheckedChange = { sync = it },
            leading = { KuiIcon(KuiIcons.Cloud, contentDescription = null) },
            trailing = { KuiSwitch(checked = sync, onCheckedChange = null) },
        ) {
            KuiItemTitle("Sync")
            KuiItemDescription(if (sync) "Last synced just now" else "Off")
        }
        KuiItem(
            onClick = {},
            leading = { KuiIcon(KuiIcons.Globe, contentDescription = null) },
            trailing = {
                KuiItemValue("English")
                KuiItemChevron()
            },
        ) {
            KuiItemTitle("Language")
        }
        KuiItem(
            onClick = {},
            leading = { KuiIcon(KuiIcons.Bell, contentDescription = null) },
            trailing = { KuiItemChevron() },
        ) {
            KuiItemTitle("Notifications")
        }
    }
}

@Composable
fun ItemVariants() {
    Column(
        modifier = Modifier.width(360.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        for (variant in KuiItemVariant.entries) {
            KuiItem(onClick = {}, variant = variant) {
                KuiItemTitle(variant.name)
                KuiItemDescription("Click to see the pressed state")
            }
        }
    }
}

@Composable
fun ItemChoice() {
    val plans = listOf("Free" to "3 projects", "Pro" to "Unlimited projects", "Team" to "Shared projects and roles")
    var plan by remember { mutableStateOf("Pro") }

    KuiItemGroup(Modifier.width(360.dp).selectableGroup()) {
        for ((name, description) in plans) {
            KuiItem(
                selected = plan == name,
                onClick = { plan = name },
                role = Role.RadioButton,
                trailing = { KuiRadioButton(selected = plan == name, onClick = null) },
            ) {
                KuiItemTitle(name)
                KuiItemDescription(description)
            }
        }
    }
}

@Composable
fun ItemSelected() {
    val messages = listOf(
        Triple("Maya Chen", "The new build is on the server. Can you take a look before lunch?", "9:41"),
        Triple("Jonas Olsen", "Thanks!", "Mon"),
        Triple("Ana Lima", "I moved the review to Thursday, so that everyone can join.", "Sun"),
    )
    var open by remember { mutableStateOf("Maya Chen") }

    Column(Modifier.width(360.dp)) {
        for ((name, text, time) in messages) {
            KuiItem(
                selected = open == name,
                onClick = { open = name },
                leading = { Avatar(name) },
                trailing = { KuiItemValue(time) },
            ) {
                KuiItemTitle(name, maxLines = 1)
                KuiItemDescription(text, maxLines = 1)
            }
        }
    }
}

@Composable
fun ItemActions() {
    KuiItem(
        modifier = Modifier.width(420.dp),
        variant = KuiItemVariant.Outline,
        leading = { Avatar("Ana Lima") },
        trailing = {
            KuiButton(onClick = {}, variant = KuiButtonVariant.Outline, size = KuiButtonSize.Small) {
                KuiButtonText("Decline")
            }
            KuiButton(onClick = {}, size = KuiButtonSize.Small) {
                KuiButtonText("Accept")
            }
        },
    ) {
        KuiItemTitle("Ana Lima")
        KuiItemDescription("Wants to join Design")
    }
}

@Composable
fun ItemDisabled() {
    KuiItemGroup(Modifier.width(360.dp)) {
        KuiItem(onClick = {}, enabled = false, trailing = { KuiItemChevron() }) {
            KuiItemTitle("Billing")
            KuiItemDescription("Only owners can change this")
        }
        KuiItem(
            checked = true,
            onCheckedChange = {},
            enabled = false,
            trailing = { KuiSwitch(checked = true, onCheckedChange = null) },
        ) {
            KuiItemTitle("Two-factor authentication")
        }
    }
}

/** The initials of [name]. The full name is next to it, so screen readers skip this. */
@Composable
private fun Avatar(name: String) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .background(LocalKuiColors.current.background, CircleShape)
            .border(1.dp, LocalKuiColors.current.border, CircleShape)
            .clearAndSetSemantics { },
        contentAlignment = Alignment.Center,
    ) {
        // The circle keeps its size when someone picks a larger font, so the letters do too.
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density)) {
            KuiText(name.split(' ').joinToString("") { it.take(1) }, variant = KuiTextVariant.Caption)
        }
    }
}
