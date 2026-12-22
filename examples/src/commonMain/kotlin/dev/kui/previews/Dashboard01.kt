package dev.kui.previews

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import dev.kui.screens.dashboard01.DashboardMetric
import dev.kui.screens.dashboard01.DashboardOrder
import dev.kui.screens.dashboard01.DashboardOrderStatus
import dev.kui.screens.dashboard01.DashboardPage
import dev.kui.screens.dashboard01.DashboardProduct
import dev.kui.screens.dashboard01.DashboardRange
import dev.kui.screens.dashboard01.DashboardReport
import dev.kui.screens.dashboard01.DashboardSales
import dev.kui.screens.dashboard01.DashboardScreen
import dev.kui.screens.dashboard01.DashboardState
import dev.kui.screens.dashboard01.after
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The shop of the previews, with sales that go up toward December. */
val ExampleShop = DashboardState(
    shop = "Harbor Goods",
    userName = "Maya Chen",
    userEmail = "maya@harbor.app",
    newOrders = 3,
    report = exampleReport(DashboardRange.Month),
)

fun exampleReport(range: DashboardRange): DashboardReport {
    // Dollars a day, from Monday to Sunday, and a trend on top of it.
    val week = listOf(412, 388, 455, 521, 640, 873, 702)
    val day = { index: Int -> week[(index + 2) % 7] * (0.72 + 0.0062 * index) + (index * 37 % 11 - 5) * 14.0 }
    val sales = when (range) {
        DashboardRange.Week -> List(7) { DashboardSales("Dec ${it + 16}", day(it + 83)) }
        DashboardRange.Month -> List(30) { DashboardSales(if (it < 8) "Nov ${it + 23}" else "Dec ${it - 7}", day(it + 60)) }
        DashboardRange.Quarter -> List(13) { week ->
            val names = listOf("Sep 28", "Oct 5", "Oct 12", "Oct 19", "Oct 26", "Nov 2", "Nov 9", "Nov 16", "Nov 23", "Nov 30", "Dec 7", "Dec 14", "Dec 21")
            DashboardSales(names[week], (0..6).sumOf { day(week * 7 + it) })
        }
    }
    val total = sales.sumOf { it.dollars }
    val orders = (total / 48.6).toInt()
    fun grouped(number: Int) = if (number < 1000) "$number" else "${number / 1000},${(number % 1000).toString().padStart(3, '0')}"
    val shares = listOf("Canvas tote" to 0.24, "Enamel mug" to 0.19, "Wool beanie" to 0.16, "Linen apron" to 0.11, "Brass bottle opener" to 0.07)
    val prices = listOf(38, 18, 32, 54, 14)
    return DashboardReport(
        metrics = listOf(
            DashboardMetric("Sales", "$${grouped(total.toInt())}", 0.124),
            DashboardMetric("Orders", grouped(orders), 0.081),
            DashboardMetric("Average order", "$48.60", 0.04),
            DashboardMetric("Visitors", grouped(orders * 31), -0.023),
        ),
        sales = sales,
        products = shares.mapIndexed { index, (name, share) -> DashboardProduct(name, (total * share / prices[index]).toInt(), total * share) },
        orders = listOf(
            DashboardOrder("#2048", "Jonas Olsen", "Dec 22", 92.0, DashboardOrderStatus.New),
            DashboardOrder("#2047", "Ana Lima", "Dec 22", 38.0, DashboardOrderStatus.New),
            DashboardOrder("#2046", "Priya Nair", "Dec 22", 124.5, DashboardOrderStatus.New),
            DashboardOrder("#2045", "Tom Baker", "Dec 21", 18.0, DashboardOrderStatus.Shipped),
            DashboardOrder("#2044", "Lea Martin", "Dec 21", 70.0, DashboardOrderStatus.Refunded),
            DashboardOrder("#2043", "Omar Aziz", "Dec 21", 54.0, DashboardOrderStatus.Shipped),
        ),
    )
}

@Composable
fun Dashboard01() {
    var state by remember { mutableStateOf(ExampleShop) }
    val scope = rememberCoroutineScope()

    DashboardScreen(
        state = state,
        onEvent = { event ->
            state = state.after(event)
            val range = state.range
            if (state.refreshing) scope.launch {
                delay(0.6.seconds)
                if (state.range == range) state = state.copy(report = exampleReport(range), refreshing = false)
            }
        },
    ) { page ->
        if (page == DashboardPage.Settings) Settings01()
    }
}
