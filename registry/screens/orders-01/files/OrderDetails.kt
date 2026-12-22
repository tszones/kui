package dev.kui.screens.orders01

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.kui.components.alert.KuiAlert
import dev.kui.components.alert.KuiAlertTitle
import dev.kui.components.alert.KuiAlertVariant
import dev.kui.components.alertdialog.KuiAlertDialog
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.icon.CircleExclamationPoint
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.scaffold.KuiScaffold
import dev.kui.components.separator.KuiSeparator
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.components.topbar.KuiTopBar
import dev.kui.components.topbar.KuiTopBarBackButton
import dev.kui.components.topbar.KuiTopBarTitle
import dev.kui.theme.LocalKuiColors

@Composable
internal fun OrderDetails(order: Order, state: OrdersState, onEvent: (OrdersEvent) -> Unit, onBack: (() -> Unit)? = null) {
    val scroll = rememberScrollState()
    KuiScaffold(
        topBar = {
            KuiTopBar(scrolled = scroll.canScrollBackward, leading = onBack?.let { { KuiTopBarBackButton(it) } }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KuiTopBarTitle("Order ${order.number}")
                    OrderStatusBadge(order.status)
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().verticalScroll(scroll).padding(padding), contentAlignment = Alignment.TopStart) {
            Column(
                modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(28.dp),
            ) {
                if (state.message != null) Message(state.message)
                Actions(order, state, onEvent)
                if (order.note != null) Section("Note from ${order.customer}") { KuiText(order.note) }
                Section("Items") { Lines(order) }
                Section("Send to") { SelectionContainer { KuiText((listOf(order.customer) + order.address).joinToString("\n")) } }
                Section("Customer") {
                    SelectionContainer { KuiText(order.email) }
                    KuiText("Ordered on ${order.date}", color = LocalKuiColors.current.mutedForeground)
                }
            }
        }
    }
    KuiAlertDialog(
        open = state.confirmingRefund,
        title = "Refund ${dollars(order.totalCents)}?",
        description = "${order.customer} gets the money back in 3 to 5 days, and an email about it. Nobody can undo this.",
        confirmLabel = "Refund",
        onConfirm = { onEvent(OrdersEvent.ConfirmRefund) },
        onCancel = { onEvent(OrdersEvent.CancelRefund) },
        destructive = true,
        loading = state.loading == OrdersEvent.ConfirmRefund,
    )
}

@Composable
private fun Actions(order: Order, state: OrdersState, onEvent: (OrdersEvent) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (order.status == OrderStatus.New) {
            KuiButton(
                onClick = { onEvent(OrdersEvent.MarkShipped) },
                enabled = state.loading == null || state.loading == OrdersEvent.MarkShipped,
                loading = state.loading == OrdersEvent.MarkShipped,
            ) {
                KuiButtonText("Mark as shipped")
            }
        }
        KuiButton({ onEvent(OrdersEvent.WriteEmail) }, variant = KuiButtonVariant.Outline) { KuiButtonText("Email") }
        if (order.status != OrderStatus.Refunded) {
            KuiButton({ onEvent(OrdersEvent.Refund) }, variant = KuiButtonVariant.Outline, enabled = state.loading == null) { KuiButtonText("Refund") }
        }
    }
}

@Composable
private fun Lines(order: Order) {
    val muted = LocalKuiColors.current.mutedForeground
    for (line in order.lines) {
        Row(Modifier.semantics(mergeDescendants = true) { }, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(Modifier.weight(1f)) {
                KuiText(line.product, variant = KuiTextVariant.Label)
                KuiText("${line.count} × ${dollars(line.cents)}", color = muted)
            }
            KuiText(dollars(line.count * line.cents))
        }
    }
    KuiSeparator()
    Total("Items", order.itemsCents)
    Total("Shipping", order.shippingCents)
    Total("Total", order.totalCents, KuiTextVariant.Label)
}

@Composable
private fun Total(label: String, cents: Int, variant: KuiTextVariant = KuiTextVariant.Body) {
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { }, horizontalArrangement = Arrangement.SpaceBetween) {
        KuiText(label, variant = variant)
        KuiText(dollars(cents), variant = variant)
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        KuiText(title, Modifier.semantics { heading() }, KuiTextVariant.Label, LocalKuiColors.current.mutedForeground)
        content()
    }
}

@Composable
private fun Message(text: String) {
    KuiAlert(
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        variant = KuiAlertVariant.Destructive,
        icon = { KuiIcon(KuiIcons.CircleExclamationPoint, contentDescription = null, color = LocalKuiColors.current.destructive) },
    ) {
        KuiAlertTitle(text)
    }
}

/** "$1,240.50". Prices are whole cents, because fractions of a dollar do not add up exactly. */
internal fun dollars(cents: Int): String {
    val whole = "${cents / 100}".reversed().chunked(3).joinToString(",").reversed()
    return "$$whole.${(cents % 100).toString().padStart(2, '0')}"
}
