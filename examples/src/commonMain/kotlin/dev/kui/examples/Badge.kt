package dev.kui.examples

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import dev.kui.components.badge.KuiBadge
import dev.kui.components.badge.KuiBadgeVariant
import dev.kui.components.badge.KuiCountBadge
import dev.kui.components.badge.LocalKuiBadgeContentColor
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant

@Composable
fun BadgeExample() {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        KuiBadge { BadgeLabel("New") }
        KuiBadge(variant = KuiBadgeVariant.Secondary) { BadgeLabel("Draft") }
        KuiBadge(variant = KuiBadgeVariant.Outline) { BadgeLabel("v2.4") }
        KuiBadge(variant = KuiBadgeVariant.Destructive) { BadgeLabel("Failed") }
    }
}

@Composable
fun BadgeVariants() {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        KuiBadge { BadgeLabel("Default") }
        KuiBadge(variant = KuiBadgeVariant.Secondary) { BadgeLabel("Secondary") }
        KuiBadge(variant = KuiBadgeVariant.Outline) { BadgeLabel("Outline") }
        KuiBadge(variant = KuiBadgeVariant.Destructive) { BadgeLabel("Destructive") }
    }
}

@Composable
fun BadgeWithText() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KuiText("Production", variant = KuiTextVariant.Label)
        KuiBadge(variant = KuiBadgeVariant.Secondary) { BadgeLabel("Healthy") }
    }
}

@Composable
fun BadgeCount() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KuiCountBadge("3", contentDescription = "3 unread")
        KuiCountBadge("99+", variant = KuiBadgeVariant.Destructive, contentDescription = "more than 99 unread")
        KuiCountBadge("12", variant = KuiBadgeVariant.Secondary, contentDescription = "12 drafts")
        KuiCountBadge(null, contentDescription = "new activity")
    }
}

@Composable
private fun BadgeLabel(text: String) {
    KuiText(text, variant = KuiTextVariant.Caption, color = LocalKuiBadgeContentColor.current)
}
