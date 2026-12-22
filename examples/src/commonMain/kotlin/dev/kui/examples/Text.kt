package dev.kui.examples

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.theme.LocalKuiColors

@Composable
fun TextExample() {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        KuiText("Release notes", variant = KuiTextVariant.Heading)
        KuiText("Faster cold starts and a calmer settings screen.")
        KuiText(
            "Updated today",
            modifier = Modifier.padding(top = 8.dp),
            variant = KuiTextVariant.Caption,
            color = LocalKuiColors.current.mutedForeground,
        )
    }
}

@Composable
fun TextVariants() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        KuiText("Display", variant = KuiTextVariant.Display)
        KuiText("Heading", variant = KuiTextVariant.Heading)
        KuiText("Title", variant = KuiTextVariant.Title)
        KuiText("Body", variant = KuiTextVariant.Body)
        KuiText("Label", variant = KuiTextVariant.Label)
        KuiText("Caption", variant = KuiTextVariant.Caption)
    }
}

@Composable
fun TextTruncated() {
    KuiText(
        "A long title that stays on a single line",
        modifier = Modifier.width(200.dp),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
