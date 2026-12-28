package dev.kui.components.kbd

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiRadius
import dev.kui.theme.LocalKuiTypography

/**
 * A key or chord such as `KuiKbd("Ctrl", "K")`. The app handles the shortcut.
 * Give symbols a localized spoken [contentDescription], or pass null for a redundant hint.
 */
@Composable
fun KuiKbd(
    vararg keys: String,
    modifier: Modifier = Modifier,
    contentDescription: String? = keys.joinToString(" + "),
) {
    val colors = LocalKuiColors.current
    val shape = RoundedCornerShape(LocalKuiRadius.current.sm)
    FlowRow(
        modifier = modifier.clearAndSetSemantics {
            if (contentDescription != null) this.contentDescription = contentDescription
        },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for (key in keys) {
            BasicText(
                key,
                modifier = Modifier.widthIn(min = 22.dp)
                    .background(colors.muted, shape)
                    .border(1.dp, colors.border, shape)
                    .padding(horizontal = 5.dp, vertical = 3.dp),
                style = LocalKuiTypography.current.caption.copy(color = colors.foreground, textAlign = TextAlign.Center),
            )
        }
    }
}
