package dev.kui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.kui.previews.ExampleConversations
import dev.kui.screens.chat01.ChatEvent
import dev.kui.screens.chat01.ChatMessage
import dev.kui.screens.chat01.ChatMessageStatus
import dev.kui.screens.chat01.ChatScreen
import dev.kui.screens.chat01.ChatState
import dev.kui.screens.chat01.after
import dev.kui.screens.chat01.received
import dev.kui.screens.chat01.withMessage
import dev.kui.theme.KuiTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalTestApi::class)
class Chat01Test {
    private var state by mutableStateOf(ChatState(ExampleConversations))
    private val events = mutableListOf<ChatEvent>()

    private fun ComposeUiTest.show(width: Dp = 390.dp) = setContent {
        KuiTheme {
            Box(Modifier.requiredSize(width, 640.dp)) {
                ChatScreen(state, onEvent = {
                    events += it
                    state = state.after(it)
                })
            }
        }
    }

    private fun ComposeUiTest.field() = onNodeWithContentDescription("Message to Priya Nair")

    @Test
    fun aPhoneOpensAConversationAndGoesBack() = runComposeUiTest {
        show()
        onNodeWithText("Jonas Olsen").performClick()
        waitForIdle()
        onNodeWithContentDescription("Message to Jonas Olsen").assertIsDisplayed()
        onNodeWithText("Ana Lima").assertDoesNotExist()
        assertEquals(0, state.open?.unread)
        onNodeWithContentDescription("Back").performClick()
        waitForIdle()
        onNodeWithText("Ana Lima").assertIsDisplayed()
    }

    @Test
    fun aWideWindowShowsBoth() = runComposeUiTest {
        show(1000.dp)
        onNodeWithText("Choose a conversation to read it.").assertIsDisplayed()
        onNodeWithText("Ana Lima").performClick()
        waitForIdle()
        onNodeWithContentDescription("Message to Ana Lima").assertIsDisplayed()
        onNodeWithText("Jonas Olsen").assertIsDisplayed()
    }

    @Test
    fun enterSendsAndShiftEnterDoesNot() = runComposeUiTest {
        state = state.after(ChatEvent.Open("priya"))
        show()
        field().performTextInput("One")
        field().performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Enter) } }
        waitForIdle()
        assertEquals("One\n", state.open?.draft)
        field().performTextInput("two ")
        field().performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        val sent = state.open!!.messages.last()
        assertEquals("One\ntwo", sent.text)
        assertEquals(ChatMessageStatus.Sending, sent.status)
        assertEquals("", state.open?.draft)
        onNodeWithContentDescription("You: One\ntwo").assertIsDisplayed()
        // Nothing to send.
        field().performKeyInput { pressKey(Key.Enter) }
        assertEquals(1, events.count { it is ChatEvent.Send })
        onNodeWithContentDescription("Send").assertIsNotEnabled()
    }

    @Test
    fun aMessageThatFailedIsSentAgain() = runComposeUiTest {
        state = state.after(ChatEvent.Open("priya")).after(ChatEvent.Send("Hello"))
        val id = state.open!!.messages.last().id
        state = state.withMessage("priya", id) { copy(status = ChatMessageStatus.Failed) }
        show()
        onNodeWithText("Try again").performClick()
        assertEquals<ChatEvent>(ChatEvent.Resend(id), events.last())
        waitForIdle()
        onNodeWithText("Not sent").assertDoesNotExist()
    }

    @Test
    fun aNewMessageDoesNotInterruptReading() = runComposeUiTest {
        // More messages than fit.
        val many = List(60) { ChatMessage("$it", "Message $it", "9:00", "Today") }
        state = ChatState(listOf(ExampleConversations.first().copy(messages = many)), openId = "priya")
        show()
        onNodeWithContentDescription("Priya Nair: Message 59").assertIsDisplayed()
        state = state.received("priya", ChatMessage("60", "Message 60", "9:01", "Today"))
        waitForIdle()
        onNodeWithContentDescription("Priya Nair: Message 60").assertIsDisplayed()

        onNode(hasScrollToIndexAction()).performScrollToIndex(40)
        state = state.received("priya", ChatMessage("61", "Message 61", "9:02", "Today"))
        waitForIdle()
        onNodeWithContentDescription("Priya Nair: Message 61").assertDoesNotExist()
        onNodeWithContentDescription("Newest message").performClick()
        waitForIdle()
        onNodeWithContentDescription("Priya Nair: Message 61").assertIsDisplayed()
    }

    @Test
    fun searchLooksAtNamesAndMessages() {
        fun found(search: String) = state.after(ChatEvent.SearchChange(search)).found.map { it.id }
        assertEquals(listOf("ana"), found(" ana lima "))
        assertEquals(listOf("omar"), found("opener"))
        assertEquals(emptyList(), found("teapot"))
        assertEquals(state.conversations, state.found)
    }

    @Test
    fun aMessageForAnotherConversationIsUnreadAndGoesToTheTop() {
        val before = state.after(ChatEvent.Open("priya"))
        val after = before.received("lea", ChatMessage("l3", "It is on its way", "9:50", "Today"))
        assertEquals("lea", after.conversations?.first()?.id)
        assertEquals(1, after.conversations?.first()?.unread)
        assertEquals("priya", after.open?.id)
        assertNull(ChatState().after(ChatEvent.Send("Hello")).conversations)
    }
}
