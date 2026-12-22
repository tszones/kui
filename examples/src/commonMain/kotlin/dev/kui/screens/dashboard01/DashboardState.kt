package dev.kui.screens.dashboard01

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector
import dev.kui.components.icon.House
import dev.kui.components.icon.KuiIcons
import dev.kui.components.icon.Package
import dev.kui.components.icon.Settings
import dev.kui.components.icon.ShoppingBag
import dev.kui.components.icon.Users

/** Everything [DashboardScreen] shows. */
@Immutable
data class DashboardState(
    val shop: String,
    val userName: String,
    val userEmail: String,
    val page: DashboardPage = DashboardPage.Overview,
    /** Shown next to [DashboardPage.Orders]. */
    val newOrders: Int = 0,
    val range: DashboardRange = DashboardRange.Month,
    /** The numbers of [range], or null while they load for the first time. */
    val report: DashboardReport? = null,
    /** Whether [report] is about to be replaced. It stays until then. */
    val refreshing: Boolean = false,
    /** Why there is no new report. */
    val error: String? = null,
)

enum class DashboardPage(val icon: ImageVector) {
    Overview(KuiIcons.House),
    Orders(KuiIcons.ShoppingBag),
    Products(KuiIcons.Package),
    Customers(KuiIcons.Users),
    Settings(KuiIcons.Settings),
}

enum class DashboardRange(val label: String) {
    Week("7 days"),
    Month("30 days"),
    Quarter("90 days"),
}

@Immutable
data class DashboardReport(
    val metrics: List<DashboardMetric>,
    val sales: List<DashboardSales>,
    /** Best first. */
    val products: List<DashboardProduct>,
    /** Newest first. */
    val orders: List<DashboardOrder>,
)

@Immutable
data class DashboardMetric(
    val label: String,
    val value: String,
    /** Compared with the range before, such as 0.124 for 12.4% more. Null when there is nothing to compare with. */
    val change: Double? = null,
)

/** What was sold on one day, or in one week. */
@Immutable
data class DashboardSales(val label: String, val dollars: Double)

@Immutable
data class DashboardProduct(val name: String, val sold: Int, val dollars: Double)

@Immutable
data class DashboardOrder(
    val number: String,
    val customer: String,
    val date: String,
    val dollars: Double,
    val status: DashboardOrderStatus,
)

enum class DashboardOrderStatus { New, Shipped, Refunded }

/** Everything someone can do on [DashboardScreen]. */
sealed interface DashboardEvent {
    data class OpenPage(val page: DashboardPage) : DashboardEvent
    data class RangeChange(val range: DashboardRange) : DashboardEvent
    data class OpenOrder(val number: String) : DashboardEvent
    data object ShareShop : DashboardEvent
    data object OpenAccount : DashboardEvent
    data object Retry : DashboardEvent
}

/**
 * The state after [event]. When [DashboardState.refreshing] is true afterwards, load the report of
 * [DashboardState.range].
 *
 * ```
 * fun onEvent(event: DashboardEvent) {
 *     state = state.after(event)
 *     if (state.refreshing) load(state.range)
 * }
 * ```
 */
fun DashboardState.after(event: DashboardEvent): DashboardState = when (event) {
    is DashboardEvent.OpenPage -> copy(page = event.page)
    is DashboardEvent.RangeChange -> copy(range = event.range, refreshing = true, error = null)
    DashboardEvent.Retry -> copy(refreshing = true, error = null)
    is DashboardEvent.OpenOrder, DashboardEvent.ShareShop, DashboardEvent.OpenAccount -> this
}
