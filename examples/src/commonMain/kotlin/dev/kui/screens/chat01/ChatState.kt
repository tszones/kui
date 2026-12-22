package dev.kui.screens.chat01

import androidx.compose.runtime.Immutable

/** Everything [ChatScreen] shows. */
@Immutable
data class ChatState(
    /** The one with the newest message first, or null while they load. */
    val conversations: List<ChatConversation>? = null,
    /** Why the conversations could not be loaded. */
    val loadError: String? = null,
    /** The conversation that is open. On a phone, null is the list. */
    val openId: String? = null,
    val search: String = "",
) {
    val open: ChatConversation? get() = conversations?.find { it.id == openId }

    /** The conversations that [search] finds, by name or by what was written. */
    val found: List<ChatConversation>
        get() = search.trim().let { wanted ->
            conversations.orEmpty().filter { chat ->
                wanted.isEmpty() || chat.name.contains(wanted, ignoreCase = true) ||
                    chat.messages.any { it.text.contains(wanted, ignoreCase = true) }
            }
        }
}

@Immutable
data class ChatConversation(
    val id: String,
    val name: String,
    /** Oldest first. */
    val messages: List<ChatMessage>,
    val unread: Int = 0,
    val isOnline: Boolean = false,
    val isTyping: Boolean = false,
    /** What is in the text field and not sent yet. */
    val draft: String = "",
)

@Immutable
data class ChatMessage(
    val id: String,
    val text: String,
    /** Such as "14:02". */
    val time: String,
    /** Such as "Today". The first message of a day has it above. */
    val day: String,
    val isMine: Boolean = false,
    val status: ChatMessageStatus = ChatMessageStatus.Sent,
)

/** How far a message of your own has come. */
enum class ChatMessageStatus { Sending, Sent, Read, Failed }

/** Everything someone can do on [ChatScreen]. */
sealed interface ChatEvent {
    data class Open(val id: String) : ChatEvent
    data object Back : ChatEvent
    data object Reload : ChatEvent
    data class SearchChange(val search: String) : ChatEvent
    data class DraftChange(val draft: String) : ChatEvent
    /** Sends [text], which is never blank. */
    data class Send(val text: String) : ChatEvent

    /** Sends the message [id] again after it failed. */
    data class Resend(val id: String) : ChatEvent
}

/**
 * The state after [event]. After [ChatEvent.Send], the text is the last message of [ChatState.open], and its status is
 * [ChatMessageStatus.Sending]. Send it, and put what came of it in its place with [withMessage].
 *
 * ```
 * fun onEvent(event: ChatEvent) {
 *     state = state.after(event)
 *     val chat = state.open ?: return
 *     when (event) {
 *         is ChatEvent.Send -> viewModelScope.launch { send(chat.id, chat.messages.last()) }
 *         is ChatEvent.Resend -> viewModelScope.launch { send(chat.id, chat.messages.first { it.id == event.id }) }
 *         else -> {}
 *     }
 * }
 * ```
 */
fun ChatState.after(event: ChatEvent): ChatState = when (event) {
    is ChatEvent.Open -> copy(openId = event.id).withConversation(event.id) { copy(unread = 0) }
    ChatEvent.Back -> copy(openId = null)
    ChatEvent.Reload -> copy(loadError = null)
    is ChatEvent.SearchChange -> copy(search = event.search)
    is ChatEvent.DraftChange -> withConversation(openId) { copy(draft = event.draft) }
    is ChatEvent.Send -> withConversation(openId) {
        val message = ChatMessage("sending-${messages.size}", event.text, time = "", day = "Today", isMine = true, ChatMessageStatus.Sending)
        copy(messages = messages + message, draft = "")
    }.withNewestFirst(openId)
    is ChatEvent.Resend -> withMessage(openId, event.id) { copy(status = ChatMessageStatus.Sending) }
}

/**
 * The state with a [message] that came in. It counts as unread unless its conversation is open. A conversation that is not
 * in the list yet has to be added to [ChatState.conversations] first.
 */
fun ChatState.received(conversationId: String, message: ChatMessage): ChatState =
    withConversation(conversationId) {
        copy(messages = messages + message, unread = if (id == openId) 0 else unread + 1, isTyping = false)
    }.withNewestFirst(conversationId)

/** The state with another version of the message [id]. The new one can have the id and the time of the server. */
fun ChatState.withMessage(conversationId: String?, id: String, change: ChatMessage.() -> ChatMessage): ChatState =
    withConversation(conversationId) { copy(messages = messages.map { if (it.id == id) it.change() else it }) }

fun ChatState.withConversation(id: String?, change: ChatConversation.() -> ChatConversation): ChatState =
    copy(conversations = conversations?.map { if (it.id == id) it.change() else it })

private fun ChatState.withNewestFirst(id: String?): ChatState = copy(conversations = conversations?.sortedByDescending { it.id == id })
