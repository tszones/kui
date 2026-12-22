package dev.kui.previews

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import dev.kui.screens.chat01.ChatConversation
import dev.kui.screens.chat01.ChatEvent
import dev.kui.screens.chat01.ChatMessage
import dev.kui.screens.chat01.ChatMessageStatus
import dev.kui.screens.chat01.ChatScreen
import dev.kui.screens.chat01.ChatState
import dev.kui.screens.chat01.after
import dev.kui.screens.chat01.received
import dev.kui.screens.chat01.withConversation
import dev.kui.screens.chat01.withMessage
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private fun them(id: String, time: String, text: String, day: String = "Today") = ChatMessage(id, text, time, day)

private fun me(id: String, time: String, text: String, day: String = "Today") = ChatMessage(id, text, time, day, isMine = true, ChatMessageStatus.Read)

val ExampleConversations = listOf(
    ChatConversation(
        id = "priya",
        name = "Priya Nair",
        isOnline = true,
        messages = listOf(
            them("p1", "17:20", "Hello! Is the canvas tote big enough for a 15 inch laptop?", "Yesterday"),
            me("p2", "17:34", "Hi Priya, yes. It is 42 cm wide, so there is room for the charger too.", "Yesterday"),
            them("p3", "17:35", "Perfect, thank you", "Yesterday"),
            them("p4", "9:02", "I just ordered two, and a mug"),
            them("p5", "9:02", "Could you send one of the totes to another address? It is a present for my sister."),
            me("p6", "9:10", "Of course. Reply with her address and I will split the order. It costs nothing extra."),
            them("p7", "9:12", "Great! Leela Nair, Rua das Flores 18, 1200-194 Lisboa"),
            me("p8", "9:15", "Done. Both parcels leave this afternoon, and you get a tracking number for each."),
            them("p9", "9:16", "That was quick. Thank you so much!"),
        ),
    ),
    ChatConversation(
        id = "jonas",
        name = "Jonas Olsen",
        unread = 2,
        messages = listOf(
            them("j1", "8:47", "Morning, my order #2048 says it is paid but I have no email about it."),
            them("j2", "8:49", "Never mind the email, it was in spam. Can I still change the color of the beanie to green?"),
        ),
    ),
    ChatConversation(
        id = "ana",
        name = "Ana Lima",
        isOnline = true,
        messages = listOf(
            them("a1", "11:05", "Do you ship to Brazil?", "Mon"),
            me("a2", "11:20", "We do. It takes 8 to 12 days, and customs are included in the price.", "Mon"),
        ),
    ),
    ChatConversation("tom", "Tom Baker", listOf(them("t1", "15:41", "The mug arrived in one piece. Nice packaging!", "Sun"))),
    ChatConversation(
        id = "lea",
        name = "Lea Martin",
        messages = listOf(
            them("l1", "10:12", "The apron is lovely, but too long for me. Can I send it back?", "18 Dec"),
            me("l2", "10:30", "Sure. The label is in your email, and you get the money back once it is here.", "18 Dec"),
        ),
    ),
    ChatConversation("omar", "Omar Aziz", listOf(them("o1", "19:26", "When will the brass opener be back in stock?", "16 Dec"))),
)

private val answers = listOf("Thank you!", "Sounds good.", "Great, that helps a lot.")

/** Whoever is online answers. A message with "fail" in it does not arrive the first time. */
@Composable
fun Chat01() {
    var state by remember { mutableStateOf(ChatState(ExampleConversations, openId = "priya")) }
    var count by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()

    suspend fun send(chat: String, message: ChatMessage, again: Boolean) {
        delay(0.7.seconds)
        if (!again && "fail" in message.text) {
            state = state.withMessage(chat, message.id) { copy(status = ChatMessageStatus.Failed) }
            return
        }
        val number = count++
        state = state.withMessage(chat, message.id) { copy(id = "mine-$number", time = "9:41", status = ChatMessageStatus.Sent) }
        if (state.conversations?.find { it.id == chat }?.isOnline != true) return
        delay(1.seconds)
        state = state.withMessage(chat, "mine-$number") { copy(status = ChatMessageStatus.Read) }.withConversation(chat) { copy(isTyping = true) }
        delay(1.6.seconds)
        state = state.received(chat, them("answer-$number", "9:41", answers[number % answers.size]))
    }

    ChatScreen(
        state = state,
        onEvent = { event ->
            state = state.after(event)
            val chat = state.open
            if (chat != null) when (event) {
                is ChatEvent.Send -> scope.launch { send(chat.id, chat.messages.last(), again = false) }
                is ChatEvent.Resend -> scope.launch { send(chat.id, chat.messages.first { it.id == event.id }, again = true) }
                else -> {}
            }
        },
    )
}
