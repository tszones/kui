package dev.kui.previews

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import dev.kui.screens.orders01.Order
import dev.kui.screens.orders01.OrderLine
import dev.kui.screens.orders01.OrderStatus
import dev.kui.screens.orders01.OrdersEvent
import dev.kui.screens.orders01.OrdersScreen
import dev.kui.screens.orders01.OrdersState
import dev.kui.screens.orders01.after
import dev.kui.screens.orders01.withStatus
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val tote = OrderLine("Canvas tote", 2, 3800)
private val mug = OrderLine("Enamel mug", 1, 1800)
private val beanie = OrderLine("Wool beanie", 1, 3200)
private val apron = OrderLine("Linen apron", 1, 5400)
private val opener = OrderLine("Brass bottle opener", 1, 1400)

val ExampleOrders = listOf(
    Order("#2048", "Jonas Olsen", "jonas@olsen.example", "Dec 22", OrderStatus.New, listOf(beanie, apron), 600, listOf("Markveien 12", "0554 Oslo", "Norway"), "Could the beanie be green? If not, gray is fine."),
    Order("#2047", "Ana Lima", "ana@lima.example", "Dec 22", OrderStatus.New, listOf(beanie), 600, listOf("Rua Augusta 940", "01304-001 São Paulo", "Brazil")),
    Order("#2046", "Priya Nair", "priya@nair.example", "Dec 22", OrderStatus.New, listOf(tote, mug), 450, listOf("Rua das Flores 18", "1200-194 Lisboa", "Portugal")),
    Order("#2045", "Tom Baker", "tom@baker.example", "Dec 21", OrderStatus.Shipped, listOf(mug), 450, listOf("4 Mill Lane", "Bristol BS1 6DG", "United Kingdom")),
    Order("#2044", "Lea Martin", "lea@martin.example", "Dec 21", OrderStatus.Refunded, listOf(apron, opener), 450, listOf("27 rue Paul Bert", "69003 Lyon", "France")),
    Order("#2043", "Omar Aziz", "omar@aziz.example", "Dec 21", OrderStatus.Shipped, listOf(apron), 600, listOf("Kanaalstraat 81", "3531 CD Utrecht", "Netherlands")),
    Order("#2042", "Mika Sato", "mika@sato.example", "Dec 20", OrderStatus.Shipped, listOf(tote.copy(count = 1), opener), 900, listOf("2-14-5 Kichijoji", "Tokyo 180-0004", "Japan")),
    Order("#2041", "Clara Weber", "clara@weber.example", "Dec 20", OrderStatus.Shipped, listOf(mug.copy(count = 6)), 0, listOf("Torstraße 140", "10119 Berlin", "Germany"), "A present for the team, so no invoice in the box please."),
    Order("#2040", "Jonas Olsen", "jonas@olsen.example", "Dec 19", OrderStatus.Shipped, listOf(tote), 600, listOf("Markveien 12", "0554 Oslo", "Norway")),
    Order("#2039", "Ines Duarte", "ines@duarte.example", "Dec 19", OrderStatus.Shipped, listOf(beanie, mug), 450, listOf("Rua do Almada 55", "4050-036 Porto", "Portugal")),
)

@Composable
fun Orders01() = BoxWithConstraints {
    // Next to the list there is room for an order from the start.
    var state by remember { mutableStateOf(OrdersState(ExampleOrders, openNumber = "#2048".takeIf { maxWidth >= 720.dp })) }
    val scope = rememberCoroutineScope()

    OrdersScreen(
        state = state,
        onEvent = { event ->
            state = state.after(event)
            val order = state.open
            if (order != null && state.loading == event) scope.launch {
                delay(1.seconds)
                state = state.withStatus(order.number, if (event == OrdersEvent.MarkShipped) OrderStatus.Shipped else OrderStatus.Refunded)
            }
        },
    )
}
