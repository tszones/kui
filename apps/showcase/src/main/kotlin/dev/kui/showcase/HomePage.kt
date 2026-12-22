package dev.kui.showcase

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonSize
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.icon.ExternalLink
import dev.kui.components.icon.KuiIcons
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.theme.LocalKuiColors

/** What the window opens with: the components at work, before the list of them. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HomePage(app: ShowcaseState) {
    val browser = LocalUriHandler.current
    ScrollingPage(maxWidth = 1160.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                KuiText("Components for Compose Multiplatform", Modifier.semantics { heading() }, KuiTextVariant.Display)
                KuiText("The CLI copies the Kotlin source into your repo.", color = LocalKuiColors.current.mutedForeground)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CopyCommand("npx kui-kt@latest add button")
                KuiButton({ browser.open(Site) }, variant = KuiButtonVariant.Ghost, size = KuiButtonSize.Small) {
                    TextAndIcon("Documentation", KuiIcons.ExternalLink)
                }
            }
        }
        val scale = app.theme.textSize / 100f
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            when {
                maxWidth >= 960.dp * scale -> Columns(
                    { TeamCard(); StorageCard() },
                    { PaymentCard(); NotificationsCard() },
                    { ImportContacts(); PlanCard() },
                )
                maxWidth >= 620.dp * scale -> Columns(
                    { TeamCard(); PaymentCard(); StorageCard() },
                    { ImportContacts(); NotificationsCard(); PlanCard() },
                )
                else -> Columns({ TeamCard(); PaymentCard(); ImportContacts(); NotificationsCard(); PlanCard(); StorageCard() })
            }
        }
    }
}

@Composable
private fun Columns(vararg columns: @Composable () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        columns.forEach { cards ->
            Column(Modifier.weight(1f), Arrangement.spacedBy(20.dp)) { cards() }
        }
    }
}
