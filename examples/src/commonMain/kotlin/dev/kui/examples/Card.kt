package dev.kui.examples

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.kui.components.badge.KuiBadge
import dev.kui.components.badge.KuiBadgeVariant
import dev.kui.components.badge.LocalKuiBadgeContentColor
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonSize
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.card.KuiCard
import dev.kui.components.card.KuiCardContent
import dev.kui.components.card.KuiCardDescription
import dev.kui.components.card.KuiCardFooter
import dev.kui.components.card.KuiCardHeader
import dev.kui.components.card.KuiCardTitle
import dev.kui.components.separator.KuiSeparator
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant

@Composable
fun CardExample() {
    KuiCard(modifier = Modifier.width(360.dp)) {
        KuiCardHeader {
            KuiCardTitle("Create project")
            KuiCardDescription("Pick a name and a region. You can change both later.")
        }
        KuiCardContent {
            KuiText("New projects start on the Neutral theme.")
        }
        KuiSeparator()
        KuiCardFooter {
            KuiButton(onClick = {}, variant = KuiButtonVariant.Outline, size = KuiButtonSize.Small) {
                KuiButtonText("Cancel")
            }
            KuiButton(onClick = {}, size = KuiButtonSize.Small) {
                KuiButtonText("Create")
            }
        }
    }
}

@Composable
fun CardHeaderOnly() {
    KuiCard(modifier = Modifier.width(360.dp)) {
        KuiCardHeader {
            KuiCardTitle("Weekly digest")
            KuiCardDescription("Sent every Monday at 09:00.")
        }
    }
}

@Composable
fun CardWithBadge() {
    KuiCard(modifier = Modifier.width(360.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            KuiCardHeader(modifier = Modifier.weight(1f)) {
                KuiCardTitle("Release 2.4")
                KuiCardDescription("Ready to roll out to everyone.")
            }
            KuiBadge(variant = KuiBadgeVariant.Secondary) {
                KuiText("Staged", variant = KuiTextVariant.Caption, color = LocalKuiBadgeContentColor.current)
            }
        }
        KuiCardFooter {
            KuiButton(onClick = {}, size = KuiButtonSize.Small) {
                KuiButtonText("Promote")
            }
        }
    }
}
