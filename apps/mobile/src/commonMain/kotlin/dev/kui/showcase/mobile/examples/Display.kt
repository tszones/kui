package dev.kui.showcase.mobile.examples

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.kui.components.badge.KuiBadge
import dev.kui.components.badge.KuiBadgeVariant
import dev.kui.components.badge.LocalKuiBadgeContentColor
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.card.KuiCard
import dev.kui.components.card.KuiCardContent
import dev.kui.components.card.KuiCardDescription
import dev.kui.components.card.KuiCardFooter
import dev.kui.components.card.KuiCardHeader
import dev.kui.components.card.KuiCardTitle
import dev.kui.components.input.KuiInput
import dev.kui.components.separator.KuiSeparator
import dev.kui.components.separator.KuiSeparatorOrientation
import dev.kui.components.surface.KuiSurface
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.showcase.mobile.Avatar
import dev.kui.showcase.mobile.CheckboxRow
import dev.kui.showcase.mobile.Field
import dev.kui.showcase.mobile.Icon
import dev.kui.showcase.mobile.Icons
import dev.kui.showcase.mobile.RowGroup
import dev.kui.showcase.mobile.named
import dev.kui.theme.LocalKuiColors

@Composable
internal fun BadgeText(text: String) {
    KuiText(text, variant = KuiTextVariant.Caption, color = LocalKuiBadgeContentColor.current)
}

@Composable
internal fun BadgeVariants() {
    // Wraps when a large font leaves no room for all of them.
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        KuiBadge { BadgeText("New") }
        KuiBadge(variant = KuiBadgeVariant.Secondary) { BadgeText("Draft") }
        KuiBadge(variant = KuiBadgeVariant.Outline) { BadgeText("v0.1.0") }
        KuiBadge(variant = KuiBadgeVariant.Destructive) { BadgeText("Overdue") }
    }
}

private class Order(val number: String, val total: String, val status: String, val variant: KuiBadgeVariant)

private val Orders = listOf(
    Order("#1042", "$128.00", "Paid", KuiBadgeVariant.Default),
    Order("#1041", "$64.50", "Pending", KuiBadgeVariant.Secondary),
    Order("#1040", "$210.00", "Refunded", KuiBadgeVariant.Outline),
    Order("#1039", "$18.90", "Failed", KuiBadgeVariant.Destructive),
)

@Composable
internal fun BadgeOrders() {
    RowGroup(Orders) { order ->
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            KuiText(order.number, variant = KuiTextVariant.Label)
            KuiBadge(variant = order.variant) { BadgeText(order.status) }
            KuiText(order.total, Modifier.weight(1f), textAlign = TextAlign.End)
        }
    }
}

@Composable
internal fun CardProject() {
    var name by rememberSaveable { mutableStateOf("") }
    KuiCard(Modifier.fillMaxWidth()) {
        KuiCardHeader {
            KuiCardTitle("Create project")
            KuiCardDescription("Projects keep your deployments and settings together.")
        }
        KuiCardContent {
            Field("Name") {
                KuiInput(name, { name = it }, Modifier.named("Name"), placeholder = "Marketing site")
            }
        }
        KuiCardFooter {
            KuiButton(onClick = { name = "" }, variant = KuiButtonVariant.Outline) { KuiButtonText("Cancel") }
            KuiButton(onClick = {}, enabled = name.isNotBlank()) { KuiButtonText("Create") }
        }
    }
}

@Composable
internal fun CardPlan() {
    KuiCard(Modifier.fillMaxWidth()) {
        KuiCardHeader {
            Row(verticalAlignment = Alignment.CenterVertically) {
                KuiCardTitle("Pro plan", Modifier.weight(1f))
                KuiBadge(variant = KuiBadgeVariant.Secondary) { BadgeText("Current") }
            }
            KuiCardDescription("Renews on January 14")
        }
        KuiSeparator()
        KuiCardContent {
            listOf("Seats" to "8 of 10", "Storage" to "42 of 100 GB", "Next invoice" to "$96.00").forEach { (name, value) ->
                Row {
                    KuiText(name, Modifier.weight(1f), color = LocalKuiColors.current.mutedForeground)
                    KuiText(value)
                }
            }
        }
        KuiCardFooter {
            KuiButton(onClick = {}, Modifier.fillMaxWidth(), KuiButtonVariant.Outline) { KuiButtonText("Change plan") }
        }
    }
}

@Composable
internal fun CardInvitation() {
    var answer by remember { mutableStateOf<String?>(null) }
    KuiCard(Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar("Noor Haddad")
            Column {
                KuiText("Noor Haddad", variant = KuiTextVariant.Label)
                KuiText(
                    text = answer ?: "Invited you to Design Review",
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    color = LocalKuiColors.current.mutedForeground,
                )
            }
        }
        if (answer == null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KuiButton({ answer = "Declined" }, Modifier.weight(1f), KuiButtonVariant.Outline) { KuiButtonText("Decline") }
                KuiButton({ answer = "Accepted" }, Modifier.weight(1f)) { KuiButtonText("Accept") }
            }
        }
    }
}

@Composable
internal fun SeparatorHorizontal() {
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            KuiText("Release 2.4", variant = KuiTextVariant.Title)
            KuiText("Published on December 9", color = LocalKuiColors.current.mutedForeground)
        }
        KuiSeparator()
        KuiText("Faster sync, a new export format, and 14 fixes.")
        KuiSeparator()
        KuiText("Requires Android 7 or later.", color = LocalKuiColors.current.mutedForeground)
    }
}

@Composable
internal fun SeparatorVertical() {
    Row(
        modifier = Modifier.height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KuiText("Blog")
        KuiSeparator(orientation = KuiSeparatorOrientation.Vertical)
        KuiText("Docs")
        KuiSeparator(orientation = KuiSeparatorOrientation.Vertical)
        KuiText("Source")
    }
}

@Composable
internal fun SurfaceDefault() {
    KuiSurface(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Icon(Icons.Mail, size = 20.dp)
            Column {
                KuiText("Check your inbox", variant = KuiTextVariant.Label)
                KuiText("We sent a link to maya@example.com", color = LocalKuiColors.current.mutedForeground)
            }
        }
    }
}

@Composable
internal fun SurfaceColors() {
    val colors = LocalKuiColors.current
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
        KuiSurface(Modifier.fillMaxWidth()) {
            KuiText("Card", Modifier.padding(20.dp), KuiTextVariant.Label)
        }
        KuiSurface(Modifier.fillMaxWidth(), color = colors.muted, border = null) {
            KuiText("Muted", Modifier.padding(20.dp), KuiTextVariant.Label)
        }
        KuiSurface(Modifier.fillMaxWidth(), color = colors.primary, border = null) {
            KuiText("Primary", Modifier.padding(20.dp), KuiTextVariant.Label, colors.primaryForeground)
        }
    }
}

@Composable
internal fun TextVariants() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        KuiTextVariant.entries.forEach { KuiText(it.name, variant = it) }
    }
}

@Composable
internal fun TextArticle() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        KuiText("The long way to Lofoten", Modifier.semantics { heading() }, KuiTextVariant.Heading)
        KuiText("Ingrid Solberg, 6 min read", variant = KuiTextVariant.Caption, color = LocalKuiColors.current.mutedForeground)
        KuiText(
            "The ferry leaves Bodø a little after three. By the time the mountains rise out of the " +
                "water, most of the passengers are asleep, and the deck belongs to the gulls.",
        )
        KuiText("We had planned four days. We stayed for eleven.")
    }
}

@Composable
internal fun LabelField() {
    var name by rememberSaveable { mutableStateOf("") }
    Field("Display name") {
        KuiInput(name, { name = it }, Modifier.named("Display name"), placeholder = "Maya Chen")
    }
}

@Composable
internal fun LabelChoice() {
    var checked by rememberSaveable { mutableStateOf(true) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CheckboxRow("Send me product news", checked, { checked = it })
        CheckboxRow("Send me security alerts", true, {}, enabled = false)
    }
}
