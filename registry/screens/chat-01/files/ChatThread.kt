package dev.kui.screens.chat01

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonSize
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.icon.ArrowDown
import dev.kui.components.icon.ArrowUp
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.iconbutton.KuiIconButton
import dev.kui.components.iconbutton.KuiIconButtonVariant
import dev.kui.components.scaffold.KuiScaffold
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.components.textarea.KuiTextarea
import dev.kui.components.topbar.KuiTopBar
import dev.kui.components.topbar.KuiTopBarBackButton
import dev.kui.components.topbar.KuiTopBarTitle
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiMotion
import kotlinx.coroutines.launch

/** The corners of a message. */
private val Round = 16.dp
private val Tight = 4.dp

@Composable
internal fun ChatThread(chat: ChatConversation, onEvent: (ChatEvent) -> Unit, onBack: (() -> Unit)? = null) {
    KuiScaffold(
        topBar = {
            KuiTopBar(scrolled = true, leading = onBack?.let { { KuiTopBarBackButton(it) } }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ChatAvatar(chat.name, chat.isOnline)
                    Column(Modifier.semantics(mergeDescendants = true) { }) {
                        KuiTopBarTitle(chat.name)
                        if (chat.isOnline) KuiText("Online", variant = KuiTextVariant.Caption, color = LocalKuiColors.current.mutedForeground)
                    }
                }
            }
        },
    ) { padding ->
        // The scaffold ends above the keyboard, and so does the text field.
        Column(Modifier.fillMaxSize().padding(padding)) {
            Messages(chat, onEvent, Modifier.weight(1f))
            Composer(chat, onEvent)
        }
    }
}

@Composable
private fun Messages(chat: ChatConversation, onEvent: (ChatEvent) -> Unit, modifier: Modifier) {
    // The list begins at the bottom, so it stays there when the keyboard opens or a message comes in.
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val messages = chat.messages.asReversed()
    val newest = messages.firstOrNull()
    LaunchedEffect(newest?.id, chat.isTyping) {
        // Someone who is reading older messages stays there, unless the message is their own.
        if (newest?.status == ChatMessageStatus.Sending || list.firstVisibleItemIndex <= 2) list.animateScrollToItem(0)
    }
    val away by remember { derivedStateOf { list.firstVisibleItemIndex > 4 } }

    Box(modifier.fillMaxWidth()) {
        LazyColumn(Modifier.fillMaxSize(), list, contentPadding = PaddingValues(16.dp), reverseLayout = true) {
            if (chat.isTyping) item("typing") { Typing(chat.name) }
            itemsIndexed(messages, key = { _, message -> message.id }) { index, message ->
                val older = messages.getOrNull(index + 1)
                val newer = messages.getOrNull(index - 1)
                Column {
                    if (older?.day != message.day) Day(message.day)
                    Message(
                        message = message,
                        name = chat.name,
                        isFirst = older?.isMine != message.isMine || older.day != message.day,
                        isLast = newer?.isMine != message.isMine || newer.day != message.day,
                        onResend = { onEvent(ChatEvent.Resend(message.id)) },
                    )
                }
            }
        }
        val motion = LocalKuiMotion.current
        AnimatedVisibility(
            visible = away,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            enter = fadeIn(tween(motion.fastMillis)),
            exit = fadeOut(tween(motion.fastMillis)),
        ) {
            KuiIconButton("Newest message", onClick = { scope.launch { list.animateScrollToItem(0) } }, variant = KuiIconButtonVariant.Outline) {
                KuiIcon(KuiIcons.ArrowDown, contentDescription = null)
            }
        }
    }
}

@Composable
private fun Day(day: String) {
    Box(Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 8.dp), contentAlignment = Alignment.Center) {
        KuiText(day, Modifier.semantics { heading() }, KuiTextVariant.Caption, LocalKuiColors.current.mutedForeground)
    }
}

/** @param isFirst whether the message before is from somebody else, or from another day. [isLast] says so for the one after. */
@Composable
private fun Message(message: ChatMessage, name: String, isFirst: Boolean, isLast: Boolean, onResend: () -> Unit) {
    val colors = LocalKuiColors.current
    val mine = message.isMine
    val failed = message.status == ChatMessageStatus.Failed
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = if (isFirst) 12.dp else 2.dp)
            .padding(start = if (mine) 48.dp else 0.dp, end = if (mine) 0.dp else 48.dp),
        horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
    ) {
        Box(
            Modifier
                .widthIn(max = 520.dp)
                .background(
                    color = if (mine) colors.primary else colors.muted,
                    // Messages in a row are tight on the side of whoever wrote them.
                    shape = RoundedCornerShape(
                        topStart = if (mine || isFirst) Round else Tight,
                        topEnd = if (!mine || isFirst) Round else Tight,
                        bottomEnd = if (mine) Tight else Round,
                        bottomStart = if (mine) Round else Tight,
                    ),
                )
                .semantics(mergeDescendants = true) { contentDescription = "${if (mine) "You" else name}: ${message.text}" }
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            SelectionContainer { KuiText(message.text, color = if (mine) colors.primaryForeground else colors.foreground) }
        }
        if (failed) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KuiText("Not sent", Modifier.semantics { liveRegion = LiveRegionMode.Polite }, KuiTextVariant.Caption, colors.destructive)
                KuiButton(onResend, variant = KuiButtonVariant.Link, size = KuiButtonSize.Small) { KuiButtonText("Try again") }
            }
        } else if (isLast) {
            val status = when (message.status) {
                ChatMessageStatus.Sending -> "Sending…"
                ChatMessageStatus.Read -> "Read ${message.time}"
                else -> message.time
            }
            KuiText(status, Modifier.padding(horizontal = 4.dp, vertical = 4.dp), KuiTextVariant.Caption, colors.mutedForeground)
        }
    }
}

@Composable
private fun Typing(name: String) {
    val colors = LocalKuiColors.current
    val moves = LocalKuiMotion.current.baseMillis > 0
    val transition = rememberInfiniteTransition(label = "typing")
    Row(
        modifier = Modifier
            .padding(top = 12.dp)
            .background(colors.muted, RoundedCornerShape(Round))
            .semantics {
                contentDescription = "$name is typing"
                liveRegion = LiveRegionMode.Polite
            }
            .padding(horizontal = 14.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        repeat(3) { index ->
            val alpha = transition.animateFloat(
                initialValue = 0.25f,
                targetValue = 0.9f,
                animationSpec = infiniteRepeatable(tween(500), RepeatMode.Reverse, StartOffset(index * 160)),
                label = "dot",
            )
            Box(Modifier.size(6.dp).graphicsLayer { this.alpha = if (moves) alpha.value else 0.6f }.background(colors.mutedForeground, CircleShape))
        }
    }
}

/** Enter sends and Shift+Enter starts a new line. On a touch keyboard, Enter starts a new line. */
@Composable
private fun Composer(chat: ChatConversation, onEvent: (ChatEvent) -> Unit) {
    fun send() {
        val text = chat.draft.trim()
        if (text.isNotEmpty()) onEvent(ChatEvent.Send(text))
    }
    Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        KuiTextarea(
            value = chat.draft,
            onValueChange = { onEvent(ChatEvent.DraftChange(it)) },
            modifier = Modifier
                .weight(1f)
                .semantics { contentDescription = "Message to ${chat.name}" }
                .onPreviewKeyEvent { event ->
                    val sends = event.key == Key.Enter && !event.isShiftPressed
                    if (sends && event.type == KeyEventType.KeyDown) send()
                    sends
                },
            placeholder = "Write a message",
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            minLines = 1,
            maxLines = 6,
        )
        KuiIconButton("Send", onClick = ::send, enabled = chat.draft.isNotBlank()) {
            KuiIcon(KuiIcons.ArrowUp, contentDescription = null)
        }
    }
}
