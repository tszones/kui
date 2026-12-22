package dev.kui.screens.orders01

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.kui.components.badge.KuiBadge
import dev.kui.components.badge.KuiBadgeVariant
import dev.kui.components.badge.LocalKuiBadgeContentColor
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.icon.CloudOff
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.icon.Search
import dev.kui.components.icon.ShoppingBag
import dev.kui.components.input.KuiInput
import dev.kui.components.item.KuiItem
import dev.kui.components.item.KuiItemDescription
import dev.kui.components.item.KuiItemTitle
import dev.kui.components.scaffold.KuiScaffold
import dev.kui.components.separator.KuiSeparator
import dev.kui.components.separator.KuiSeparatorOrientation
import dev.kui.components.skeleton.KuiSkeleton
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.components.toggle.KuiToggleVariant
import dev.kui.components.togglegroup.KuiToggleGroup
import dev.kui.components.togglegroup.KuiToggleGroupItem
import dev.kui.components.topbar.KuiTopBar
import dev.kui.components.topbar.KuiTopBarTitle
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiMotion

/**
 * A list, and what is in the row that is open. On a phone, one after the other. From 720 dp, next to each other.
 *
 * The screen keeps nothing itself. Give it the [state] after every [onEvent], see [after]. On Android, handle the back
 * gesture while [OrdersState.openNumber] is not null: `BackHandler(state.openNumber != null) { onEvent(OrdersEvent.Back) }`.
 */
@Composable
fun OrdersScreen(
    state: OrdersState,
    onEvent: (OrdersEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = LocalKuiMotion.current
    // Outside of the pages, so that the list is where it was after going back.
    val list = rememberLazyListState()
    BoxWithConstraints(modifier.fillMaxSize()) {
        if (maxWidth >= 720.dp) {
            Row {
                // Each side takes the insets of its own edge of the window.
                Box(Modifier.width(344.dp).consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.End))) {
                    OrderList(state, onEvent, list, showsOpen = true)
                }
                KuiSeparator(Modifier.fillMaxHeight(), KuiSeparatorOrientation.Vertical)
                Box(Modifier.weight(1f).consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.Start))) {
                    val open = state.open
                    if (open == null) {
                        KuiScaffold { if (state.orders != null) Notice(KuiIcons.ShoppingBag, "Choose an order to see what is in it.") }
                    } else {
                        key(open.number) { OrderDetails(open, state, onEvent) }
                    }
                }
            }
        } else {
            AnimatedContent(
                targetState = state.open?.number,
                transitionSpec = { fadeIn(tween(motion.baseMillis)) togetherWith fadeOut(tween(motion.fastMillis)) },
                label = "orders",
            ) { number ->
                val open = state.orders?.find { it.number == number }
                if (open == null) {
                    OrderList(state, onEvent, list, showsOpen = false)
                } else {
                    OrderDetails(open, state, onEvent, onBack = { onEvent(OrdersEvent.Back) })
                }
            }
        }
    }
}

/** @param showsOpen whether the order that is open is marked, because it is next to the list. */
@Composable
private fun OrderList(
    state: OrdersState,
    onEvent: (OrdersEvent) -> Unit,
    list: LazyListState,
    showsOpen: Boolean,
) {
    KuiScaffold(topBar = { KuiTopBar { KuiTopBarTitle("Orders") } }) { padding ->
        when {
            state.loadError != null -> Notice(KuiIcons.CloudOff, state.loadError, "Try again") { onEvent(OrdersEvent.Reload) }
            state.orders == null -> ListSkeleton(Modifier.padding(padding))
            state.orders.isEmpty() -> Notice(KuiIcons.ShoppingBag, "No orders yet. The first one shows up here as soon as it is paid.")
            else -> Column(Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())) {
                KuiInput(
                    value = state.search,
                    onValueChange = { onEvent(OrdersEvent.SearchChange(it)) },
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp).fillMaxWidth().semantics { contentDescription = "Search orders" },
                    placeholder = "Name or number",
                    leadingIcon = { KuiIcon(KuiIcons.Search, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Search),
                )
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp)) {
                    KuiToggleGroup(Modifier.semantics { contentDescription = "Status" }, variant = KuiToggleVariant.Outline) {
                        for (filter in listOf(null) + OrderStatus.entries) {
                            KuiToggleGroupItem(
                                selected = filter == state.filter,
                                onClick = { onEvent(OrdersEvent.FilterChange(filter)) },
                                label = filter?.name ?: "All",
                            )
                        }
                    }
                }
                val found = state.found
                if (found.isEmpty()) {
                    Notice(KuiIcons.Search, "No order fits. Look for something else, or in all orders.", "Show all orders") {
                        onEvent(OrdersEvent.SearchChange(""))
                        onEvent(OrdersEvent.FilterChange(null))
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        state = list,
                        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = padding.calculateBottomPadding() + 16.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        items(found, key = { it.number }) { order ->
                            OrderRow(order, selected = showsOpen && order.number == state.openNumber, onClick = { onEvent(OrdersEvent.Open(order.number)) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderRow(order: Order, selected: Boolean, onClick: () -> Unit) {
    KuiItem(
        selected = selected,
        onClick = onClick,
        trailing = {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                KuiText(dollars(order.totalCents), variant = KuiTextVariant.Label)
                OrderStatusBadge(order.status)
            }
        },
    ) {
        KuiItemTitle(order.customer, maxLines = 1)
        KuiItemDescription("${order.number} · ${order.date}", maxLines = 1)
    }
}

@Composable
internal fun OrderStatusBadge(status: OrderStatus) {
    val variant = when (status) {
        OrderStatus.New -> KuiBadgeVariant.Default
        OrderStatus.Shipped -> KuiBadgeVariant.Secondary
        OrderStatus.Refunded -> KuiBadgeVariant.Outline
    }
    KuiBadge(variant = variant) { KuiText(status.name, variant = KuiTextVariant.Caption, color = LocalKuiBadgeContentColor.current) }
}

/** Says why there is nothing to see, and what to do about it. */
@Composable
private fun Notice(icon: ImageVector, text: String, action: String? = null, onAction: () -> Unit = {}) {
    val muted = LocalKuiColors.current.mutedForeground
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            KuiIcon(icon, contentDescription = null, size = 24.dp, color = muted)
            KuiText(text, Modifier.widthIn(max = 280.dp), color = muted, textAlign = TextAlign.Center)
            if (action != null) {
                KuiButton(onAction, variant = KuiButtonVariant.Outline) { KuiButtonText(action) }
            }
        }
    }
}

@Composable
private fun ListSkeleton(modifier: Modifier) {
    Column(modifier.padding(horizontal = 20.dp, vertical = 12.dp).semantics { contentDescription = "Loading" }) {
        repeat(8) {
            Row(Modifier.padding(vertical = 12.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    KuiSkeleton(Modifier.width(112.dp).height(14.dp))
                    KuiSkeleton(Modifier.width(88.dp).height(12.dp))
                }
                KuiSkeleton(Modifier.width(48.dp).height(14.dp))
            }
        }
    }
}
