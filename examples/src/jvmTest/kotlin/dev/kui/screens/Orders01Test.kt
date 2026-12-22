package dev.kui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.kui.previews.ExampleOrders
import dev.kui.screens.orders01.OrderStatus
import dev.kui.screens.orders01.OrdersEvent
import dev.kui.screens.orders01.OrdersScreen
import dev.kui.screens.orders01.OrdersState
import dev.kui.screens.orders01.after
import dev.kui.screens.orders01.withStatus
import dev.kui.theme.KuiTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class Orders01Test {
    private var state by mutableStateOf(OrdersState(ExampleOrders))

    private fun ComposeUiTest.show(width: Dp, height: Dp = 720.dp) = setContent {
        KuiTheme {
            Box(Modifier.requiredSize(width, height)) { OrdersScreen(state, onEvent = { state = state.after(it) }) }
        }
    }

    @Test
    fun theListIsWhereItWasAfterGoingBack() = runComposeUiTest {
        show(390.dp, height = 400.dp)
        onNode(hasScrollToIndexAction()).performScrollToIndex(8)
        onNodeWithText("Ines Duarte").performClick()
        waitForIdle()
        onNodeWithText("Order #2039").assertIsDisplayed()
        onNodeWithContentDescription("Back").performClick()
        waitForIdle()
        onNodeWithText("Ines Duarte").assertIsDisplayed()
    }

    @Test
    fun searchAndFilterWorkTogether() = runComposeUiTest {
        show(390.dp)
        onNodeWithContentDescription("Search orders").performTextInput("jonas")
        waitForIdle()
        assertEquals(listOf("#2048", "#2040"), state.found.map { it.number })
        state = state.after(OrdersEvent.FilterChange(OrderStatus.Refunded))
        waitForIdle()
        onNodeWithText("Show all orders").performClick()
        waitForIdle()
        assertEquals(ExampleOrders, state.found)
    }

    @Test
    fun aRefundIsAskedForAndThenDone() = runComposeUiTest {
        state = state.after(OrdersEvent.Open("#2046"))
        show(1000.dp)
        onNodeWithText("Refund").performClick()
        waitForIdle()
        onNodeWithText("Refund $98.50?").assertIsDisplayed()
        state = state.after(OrdersEvent.ConfirmRefund)
        assertEquals(OrdersEvent.ConfirmRefund, state.loading)
        state = state.withStatus("#2046", OrderStatus.Refunded)
        waitForIdle()
        onNodeWithText("Refund $98.50?").assertDoesNotExist()
        onNodeWithText("Refund").assertDoesNotExist()
    }

    @Test
    fun anAnswerForAnotherOrderDoesNotTouchTheOpenOne() {
        val shipping = state.after(OrdersEvent.Open("#2048")).after(OrdersEvent.MarkShipped)
        val moved = shipping.after(OrdersEvent.Open("#2047"))
        assertNull(moved.loading)
        val asking = moved.after(OrdersEvent.Refund)
        val answered = asking.withStatus("#2048", OrderStatus.Shipped)
        assertTrue(answered.confirmingRefund)
        assertEquals(OrderStatus.Shipped, answered.orders?.first()?.status)
        assertFalse(answered.withStatus("#2047", OrderStatus.Refunded).confirmingRefund)
    }
}
