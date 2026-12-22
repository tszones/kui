package dev.kui.screens.chat01

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import dev.kui.components.badge.KuiCountBadge
import dev.kui.components.icon.CloudOff
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.icon.MessageCircle
import dev.kui.components.icon.Search
import dev.kui.components.input.KuiInput
import dev.kui.components.item.KuiItem
import dev.kui.components.item.KuiItemDescription
import dev.kui.components.item.KuiItemTitle
import dev.kui.components.scaffold.KuiScaffold
import dev.kui.components.skeleton.KuiSkeleton
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.components.topbar.KuiTopBar
import dev.kui.components.topbar.KuiTopBarTitle
import dev.kui.theme.LocalKuiColors

/** @param showsOpen whether the conversation that is open is marked, because it is next to the list. */
@Composable
internal fun ChatList(state: ChatState, onEvent: (ChatEvent) -> Unit, showsOpen: Boolean) {
    val list = rememberLazyListState()
    KuiScaffold(topBar = { KuiTopBar { KuiTopBarTitle("Messages") } }) { padding ->
        when {
            state.loadError != null -> ChatNotice(KuiIcons.CloudOff, state.loadError, "Try again") { onEvent(ChatEvent.Reload) }
            state.conversations == null -> Column(Modifier.padding(padding).padding(horizontal = 20.dp, vertical = 12.dp).semantics { contentDescription = "Loading" }) {
                repeat(6) { SkeletonRow() }
            }
            state.conversations.isEmpty() -> ChatNotice(KuiIcons.MessageCircle, "No messages yet. When a customer writes to you, it shows up here.")
            else -> Column(Modifier.fillMaxSize()) {
                KuiInput(
                    value = state.search,
                    onValueChange = { onEvent(ChatEvent.SearchChange(it)) },
                    modifier = Modifier.padding(horizontal = 16.dp).padding(top = padding.calculateTopPadding() + 4.dp, bottom = 12.dp).fillMaxWidth()
                        .semantics { contentDescription = "Search messages" },
                    placeholder = "Search",
                    leadingIcon = { KuiIcon(KuiIcons.Search, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                )
                val found = state.found
                if (found.isEmpty()) {
                    ChatNotice(KuiIcons.Search, "Nothing found for “${state.search.trim()}”.")
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        state = list,
                        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = padding.calculateBottomPadding() + 16.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        items(found, key = { it.id }) { chat ->
                            ConversationRow(chat, selected = showsOpen && chat.id == state.openId, onClick = { onEvent(ChatEvent.Open(chat.id)) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConversationRow(chat: ChatConversation, selected: Boolean, onClick: () -> Unit) {
    val last = chat.messages.lastOrNull()
    KuiItem(
        selected = selected,
        onClick = onClick,
        leading = { ChatAvatar(chat.name, chat.isOnline) },
        trailing = {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val time = if (last == null || last.day == "Today") last?.time.orEmpty() else last.day
                KuiText(time, variant = KuiTextVariant.Caption, color = LocalKuiColors.current.mutedForeground)
                // The time stays next to the name when there is nothing to count.
                Box(Modifier.heightIn(min = 16.dp)) {
                    if (chat.unread > 0) KuiCountBadge(chat.unread.toString(), contentDescription = "${chat.unread} unread")
                }
            }
        },
    ) {
        KuiItemTitle(chat.name, maxLines = 1)
        val text = when {
            chat.isTyping -> "Typing…"
            chat.draft.isNotBlank() && !selected -> "Draft: ${chat.draft}"
            last?.isMine == true -> "You: ${last.text}"
            else -> last?.text.orEmpty()
        }
        KuiItemDescription(text.replace('\n', ' '), maxLines = 1)
    }
}

/** The initials of [name], with a dot for someone who is there. The name is next to it, so screen readers skip this. */
@Composable
internal fun ChatAvatar(name: String, isOnline: Boolean) {
    val colors = LocalKuiColors.current
    Box(Modifier.size(40.dp).clearAndSetSemantics { }) {
        Box(Modifier.fillMaxSize().background(colors.muted, CircleShape).border(1.dp, colors.border, CircleShape), contentAlignment = Alignment.Center) {
            // The circle keeps its size when someone picks a larger font, so the letters do too.
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density)) {
                KuiText(name.split(' ').take(2).joinToString("") { it.take(1) }, variant = KuiTextVariant.Label)
            }
        }
        if (isOnline) {
            Box(Modifier.align(Alignment.BottomEnd).size(12.dp).background(colors.background, CircleShape).padding(2.dp).background(colors.foreground, CircleShape))
        }
    }
}

@Composable
private fun SkeletonRow() {
    Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        KuiSkeleton(Modifier.size(40.dp), CircleShape)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            KuiSkeleton(Modifier.width(112.dp).height(14.dp))
            KuiSkeleton(Modifier.width(184.dp).height(12.dp))
        }
    }
}
