package dev.kui.showcase

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import dev.kui.components.item.KuiItem
import dev.kui.components.item.KuiItemDescription
import dev.kui.components.item.KuiItemGroup
import dev.kui.components.item.KuiItemTitle
import dev.kui.components.label.KuiLabel
import dev.kui.components.progress.KuiProgress
import dev.kui.components.radiogroup.KuiRadioButton
import dev.kui.components.select.KuiSelect
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.components.toast.LocalKuiToaster
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiSpacing
import kotlinx.coroutines.delay

private val team = listOf(
    Triple("Maya Chen", "maya@example.com", "Owner"),
    Triple("Tomás Rivera", "tomas@example.com", "Editor"),
    Triple("Noor Haddad", "noor@example.com", "Viewer"),
)

@Composable
internal fun TeamCard() {
    // Larger text needs more room, up to a point.
    val width = 108.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.5f)
    val roles = remember { mutableStateMapOf(*team.map { it.first to it.third }.toTypedArray()) }
    ExampleCard("Team", "Everyone who can open this project.") {
        team.forEach { (name, email) ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar(name)
                Column(Modifier.weight(1f)) {
                    KuiText(name, variant = KuiTextVariant.Label)
                    KuiText(
                        text = email,
                        variant = KuiTextVariant.Caption,
                        color = LocalKuiColors.current.mutedForeground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                KuiSelect(
                    value = roles[name],
                    onValueChange = { roles[name] = it },
                    modifier = Modifier.width(width).semantics { contentDescription = "Role of $name" },
                ) {
                    for (role in listOf("Owner", "Editor", "Viewer")) item(role, role)
                }
            }
        }
    }
}

@Composable
internal fun PaymentCard() {
    val toaster = LocalKuiToaster.current
    var name by remember { mutableStateOf("Maya Chen") }
    var card by remember { mutableStateOf("") }
    var expires by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var paying by remember { mutableStateOf(false) }
    LaunchedEffect(paying) {
        if (paying) {
            delay(1200)
            paying = false
            toaster.success("Card added")
        }
    }
    ExampleCard(
        title = "Payment method",
        description = "Used for the Pro plan, from the next invoice on.",
        footer = {
            KuiButton({ paying = true }, Modifier.fillMaxWidth(), enabled = card.isNotBlank(), loading = paying) {
                KuiButtonText(if (paying) "Adding" else "Add card")
            }
        },
    ) {
        Field("Name on card", name, { name = it })
        Field("Card number", card, { card = it }, placeholder = "1234 1234 1234 1234")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Field("Expires", expires, { expires = it }, Modifier.weight(1f), "MM/YY")
            Field("Security code", code, { code = it }, Modifier.weight(1f), "123")
        }
    }
}

@Composable
internal fun NotificationsCard() {
    var comments by remember { mutableStateOf(true) }
    var mentions by remember { mutableStateOf(true) }
    var digest by remember { mutableStateOf(false) }
    ExampleCard("Notifications", "What reaches you by email.") {
        Column {
            SwitchRow("Comments on your files", comments) { comments = it }
            SwitchRow("Mentions", mentions) { mentions = it }
            SwitchRow("Weekly digest", digest) { digest = it }
        }
    }
}

@Composable
internal fun PlanCard() {
    var plan by remember { mutableStateOf("Pro") }
    ExampleCard("Plan", "You can change it at any time.") {
        KuiItemGroup(Modifier.selectableGroup()) {
            for ((name, price) in listOf("Free" to "3 projects", "Pro" to "$12 a month, unlimited projects")) {
                KuiItem(
                    selected = plan == name,
                    onClick = { plan = name },
                    role = Role.RadioButton,
                    trailing = { KuiRadioButton(selected = plan == name, onClick = null) },
                ) {
                    KuiItemTitle(name)
                    KuiItemDescription(price)
                }
            }
        }
    }
}

@Composable
internal fun StorageCard() {
    val toaster = LocalKuiToaster.current
    var used by remember { mutableStateOf(41.8f) }
    ExampleCard(
        title = "Storage",
        description = "%.1f of 50 GB used".format(java.util.Locale.ROOT, used),
        footer = {
            KuiButton(
                onClick = {
                    used = 35.4f
                    toaster.show("6.4 GB of old versions deleted")
                },
                variant = KuiButtonVariant.Outline,
                enabled = used > 40,
            ) { KuiButtonText("Delete old versions") }
        },
    ) {
        KuiProgress(used / 50, Modifier.semantics { contentDescription = "Storage used" })
    }
}

@Composable
private fun ExampleCard(title: String, description: String, footer: (@Composable () -> Unit)? = null, content: @Composable () -> Unit) {
    KuiCard(Modifier.fillMaxWidth()) {
        KuiCardHeader {
            KuiCardTitle(title)
            KuiCardDescription(description)
        }
        KuiCardContent {
            Column(verticalArrangement = Arrangement.spacedBy(LocalKuiSpacing.current.lg)) { content() }
        }
        if (footer != null) KuiCardFooter { footer() }
    }
}

@Composable
private fun Field(label: String, value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier, placeholder: String? = null) {
    Column(modifier, Arrangement.spacedBy(LocalKuiSpacing.current.sm)) {
        KuiLabel(label)
        KuiInput(value, onValueChange, Modifier.fillMaxWidth().semantics { contentDescription = label }, placeholder = placeholder)
    }
}

/** The name next to it is what screen readers say. */
@Composable
private fun Avatar(name: String) {
    val colors = LocalKuiColors.current
    Box(Modifier.size(36.dp).background(colors.muted, CircleShape).clearAndSetSemantics { }, Alignment.Center) {
        // The circle keeps its size with larger text, so the letters do too.
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density)) {
            KuiText(name.split(' ').joinToString("") { it.take(1) }, variant = KuiTextVariant.Caption, color = colors.mutedForeground)
        }
    }
}
