package dev.kui.screens.chat01

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.icon.MessageCircle
import dev.kui.components.scaffold.KuiScaffold
import dev.kui.components.separator.KuiSeparator
import dev.kui.components.separator.KuiSeparatorOrientation
import dev.kui.components.text.KuiText
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiMotion

/**
 * Conversations, and the one that is open. On a phone, one after the other. From 720 dp, next to each other.
 *
 * The screen keeps nothing itself. Give it the [state] after every [onEvent], see [after]. On Android, handle the back
 * gesture while [ChatState.openId] is not null: `BackHandler(state.openId != null) { onEvent(ChatEvent.Back) }`.
 */
@Composable
fun ChatScreen(
    state: ChatState,
    onEvent: (ChatEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = LocalKuiMotion.current
    BoxWithConstraints(modifier.fillMaxSize()) {
        if (maxWidth >= 720.dp) {
            Row {
                // Each side takes the insets of its own edge of the window.
                Box(Modifier.width(320.dp).consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.End))) {
                    ChatList(state, onEvent, showsOpen = true)
                }
                KuiSeparator(Modifier.fillMaxHeight(), KuiSeparatorOrientation.Vertical)
                Box(Modifier.weight(1f).consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.Start))) {
                    val open = state.open
                    if (open == null) {
                        KuiScaffold { ChatNotice(KuiIcons.MessageCircle, "Choose a conversation to read it.") }
                    } else {
                        key(open.id) { ChatThread(open, onEvent) }
                    }
                }
            }
        } else {
            AnimatedContent(
                targetState = state.open?.id,
                transitionSpec = { fadeIn(tween(motion.baseMillis)) togetherWith fadeOut(tween(motion.fastMillis)) },
                label = "chat",
            ) { id ->
                val open = state.conversations?.find { it.id == id }
                if (open == null) {
                    ChatList(state, onEvent, showsOpen = false)
                } else {
                    ChatThread(open, onEvent, onBack = { onEvent(ChatEvent.Back) })
                }
            }
        }
    }
}

/** Says why there is nothing to see, and what to do about it. */
@Composable
internal fun ChatNotice(icon: ImageVector, text: String, action: String? = null, onAction: () -> Unit = {}) {
    val muted = LocalKuiColors.current.mutedForeground
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            KuiIcon(icon, contentDescription = null, size = 24.dp, color = muted)
            KuiText(text, Modifier.widthIn(max = 280.dp), color = muted, textAlign = TextAlign.Center)
            if (action != null) {
                KuiButton(onAction, variant = KuiButtonVariant.Outline) { KuiButtonText(action) }
            }
        }
    }
}
