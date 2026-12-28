package dev.kui.components.empty

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.theme.LocalKuiColors

/**
 * A message in place of a list or other missing content. The parent owns scrolling and padding.
 * [media] can be an illustration or icon. Put the primary action first in [actions], followed by
 * an optional secondary action. They move onto separate lines when they do not fit side by side.
 */
@Composable
fun KuiEmpty(
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    media: (@Composable () -> Unit)? = null,
    actions: (@Composable () -> Unit)? = null,
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.widthIn(max = 400.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (media != null) Box(Modifier.padding(bottom = 8.dp)) { media() }
            KuiText(title, Modifier.semantics { heading() }, KuiTextVariant.Title, textAlign = TextAlign.Center)
            if (description != null) {
                KuiText(description, color = LocalKuiColors.current.mutedForeground, textAlign = TextAlign.Center)
            }
            if (actions != null) {
                FlowRow(
                    modifier = Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) { actions() }
            }
        }
    }
}
