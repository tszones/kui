package dev.kui.screens.orders01

import androidx.compose.runtime.Immutable

/** Everything [OrdersScreen] shows. */
@Immutable
data class OrdersState(
    /** Newest first, or null while they load. */
    val orders: List<Order>? = null,
    /** Why the orders could not be loaded. */
    val loadError: String? = null,
    /** The number of the order that is open. On a phone, null is the list. */
    val openNumber: String? = null,
    val search: String = "",
    /** Only the orders with this status, or all of them. */
    val filter: OrderStatus? = null,
    /** What the app is working on, such as [OrdersEvent.MarkShipped]. Its button shows it, and the others wait. */
    val loading: OrdersEvent? = null,
    /** What went wrong with the order that is open. */
    val message: String? = null,
    /** Whether to ask before the money goes back. */
    val confirmingRefund: Boolean = false,
) {
    val open: Order? get() = orders?.find { it.number == openNumber }

    /** The orders that [filter] and [search] leave. */
    val found: List<Order>
        get() = search.trim().let { wanted ->
            orders.orEmpty().filter { order ->
                (filter == null || order.status == filter) &&
                    (order.customer.contains(wanted, ignoreCase = true) || order.number.contains(wanted, ignoreCase = true))
            }
        }
}

@Immutable
data class Order(
    val number: String,
    val customer: String,
    val email: String,
    val date: String,
    val status: OrderStatus,
    val lines: List<OrderLine>,
    val shippingCents: Int,
    val address: List<String>,
    /** What the customer wrote with the order. */
    val note: String? = null,
) {
    val itemsCents: Int get() = lines.sumOf { it.count * it.cents }
    val totalCents: Int get() = itemsCents + shippingCents
}

/** @param cents the price of one. */
@Immutable
data class OrderLine(val product: String, val count: Int, val cents: Int)

enum class OrderStatus { New, Shipped, Refunded }

/** Everything someone can do on [OrdersScreen]. */
sealed interface OrdersEvent {
    data class Open(val number: String) : OrdersEvent
    data object Back : OrdersEvent
    data object Reload : OrdersEvent
    data class SearchChange(val search: String) : OrdersEvent
    data class FilterChange(val filter: OrderStatus?) : OrdersEvent
    data object MarkShipped : OrdersEvent
    data object Refund : OrdersEvent
    data object CancelRefund : OrdersEvent
    data object ConfirmRefund : OrdersEvent

    /** Writes an email to the customer. */
    data object WriteEmail : OrdersEvent
}

/**
 * The state after [event]. When [OrdersState.loading] is [event] afterwards, start the request for the order that is
 * [OrdersState.open], and then use [withStatus] or set [OrdersState.message].
 *
 * ```
 * fun onEvent(event: OrdersEvent) {
 *     state = state.after(event)
 *     val order = state.open
 *     if (order != null && state.loading == event) viewModelScope.launch { state = change(order, event) }
 * }
 * ```
 */
fun OrdersState.after(event: OrdersEvent): OrdersState = when (event) {
    is OrdersEvent.Open -> if (event.number == openNumber) this else copy(openNumber = event.number, loading = null, message = null, confirmingRefund = false)
    OrdersEvent.Back -> copy(openNumber = null, loading = null, message = null, confirmingRefund = false)
    OrdersEvent.Reload -> copy(loadError = null)
    is OrdersEvent.SearchChange -> copy(search = event.search)
    is OrdersEvent.FilterChange -> copy(filter = event.filter)
    OrdersEvent.MarkShipped -> copy(loading = event, message = null)
    OrdersEvent.Refund -> copy(confirmingRefund = true, message = null)
    OrdersEvent.CancelRefund -> copy(confirmingRefund = false)
    OrdersEvent.ConfirmRefund -> copy(loading = event, message = null)
    OrdersEvent.WriteEmail -> this
}

/** The state once the order [number] has a new [status]. By then, another one can be open. */
fun OrdersState.withStatus(number: String, status: OrderStatus): OrdersState = copy(
    orders = orders?.map { if (it.number == number) it.copy(status = status) else it },
    loading = if (number == openNumber) null else loading,
    confirmingRefund = confirmingRefund && number != openNumber,
)
