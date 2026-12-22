package dev.kui.showcase

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.kui.components.alert.KuiAlert
import dev.kui.components.alert.KuiAlertDescription
import dev.kui.components.alert.KuiAlertTitle
import dev.kui.components.alert.KuiAlertVariant
import dev.kui.components.alert.LocalKuiAlertContentColor
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.card.KuiCard
import dev.kui.components.card.KuiCardContent
import dev.kui.components.card.KuiCardDescription
import dev.kui.components.card.KuiCardFooter
import dev.kui.components.card.KuiCardHeader
import dev.kui.components.card.KuiCardTitle
import dev.kui.components.progress.KuiProgress
import dev.kui.components.skeleton.KuiSkeleton
import dev.kui.components.spinner.KuiSpinner
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiSpacing
import kotlinx.coroutines.delay

/** Spinner sizes and colors, progress values, skeleton shapes, and alert variants. */
@Composable
internal fun FeedbackStates() {
    val colors = LocalKuiColors.current
    val spacing = LocalKuiSpacing.current

    Row(horizontalArrangement = Arrangement.spacedBy(spacing.xl)) {
        Column(Modifier.width(300.dp), Arrangement.spacedBy(spacing.lg)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing.lg),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                KuiSpinner()
                KuiSpinner(size = 24.dp)
                KuiSpinner(size = 32.dp)
                KuiSpinner(size = 24.dp, color = colors.mutedForeground)
                KuiSpinner(size = 24.dp, color = colors.destructive)
            }
            listOf(0f, 0.02f, 0.25f, 0.64f, 1f).forEach { value ->
                KuiProgress(value, Modifier.semantics { contentDescription = "Example" })
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                KuiSkeleton(Modifier.size(40.dp), shape = CircleShape)
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    KuiSkeleton(Modifier.size(width = 200.dp, height = 16.dp))
                    KuiSkeleton(Modifier.size(width = 140.dp, height = 16.dp))
                }
            }
            KuiSkeleton(Modifier.fillMaxWidth().height(72.dp))
        }
        Column(Modifier.width(420.dp), Arrangement.spacedBy(spacing.lg)) {
            KuiAlert(icon = { AlertIcon() }) {
                KuiAlertTitle("Scheduled maintenance")
                KuiAlertDescription("Projects are read-only on Sunday from 02:00 to 03:00.")
            }
            KuiAlert(variant = KuiAlertVariant.Destructive, icon = { AlertIcon() }) {
                KuiAlertTitle("Payment failed")
                KuiAlertDescription("Your card was declined. Update it before March 1 to keep the Team plan.")
            }
            KuiAlert {
                KuiAlertTitle("Your export is ready")
                KuiAlertDescription("The link works for 24 hours.")
            }
            KuiAlert(variant = KuiAlertVariant.Destructive) {
                KuiAlertTitle("Connection lost")
            }
        }
    }
}

private val contacts = listOf(
    "Ada Park" to "ada@example.com",
    "Noah Lindqvist" to "noah@example.com",
    "Mira Costa" to "mira@example.com",
)

/** An import that is running when the showcase opens: skipped rows, progress, and placeholders. */
@Composable
internal fun ImportContacts(onEvent: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalKuiColors.current
    val spacing = LocalKuiSpacing.current
    var percent by remember { mutableIntStateOf(64) }
    var running by remember { mutableStateOf(true) }

    if (running) {
        LaunchedEffect(Unit) {
            while (percent < 100) {
                delay(300)
                percent += 1
            }
            running = false
            onEvent("Import finished.")
        }
    }

    KuiCard(modifier = modifier) {
        KuiCardHeader {
            KuiCardTitle("Import contacts")
            KuiCardDescription("contacts.csv, 1,280 rows")
        }
        KuiCardContent {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
                KuiAlert(variant = KuiAlertVariant.Destructive, icon = { AlertIcon() }) {
                    KuiAlertTitle("12 rows skipped")
                    KuiAlertDescription("They have no email address.")
                }
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (running) KuiSpinner(contentDescription = null)
                        KuiText(
                            text = when {
                                running -> "Importing"
                                percent == 100 -> "Imported"
                                else -> "Cancelled"
                            },
                            modifier = Modifier.weight(1f),
                            variant = KuiTextVariant.Label,
                        )
                        KuiText("$percent%", color = colors.mutedForeground)
                    }
                    KuiProgress(percent / 100f, Modifier.semantics { contentDescription = "Import" })
                }
                contacts.forEachIndexed { index, (name, email) ->
                    ContactRow(name, email, loaded = percent >= index * 45)
                }
            }
        }
        KuiCardFooter {
            KuiButton(
                onClick = {
                    running = false
                    onEvent("Import cancelled at $percent%.")
                },
                variant = KuiButtonVariant.Outline,
                enabled = running,
            ) {
                KuiButtonText("Cancel")
            }
            KuiButton(
                onClick = {
                    percent = 0
                    running = true
                },
                loading = running,
            ) {
                KuiButtonText(if (running) "Importing" else "Import again")
            }
        }
    }
}

/** Both states are 36dp tall, so nothing moves when the contact arrives. */
@Composable
private fun ContactRow(name: String, email: String, loaded: Boolean) {
    val spacing = LocalKuiSpacing.current
    Column(
        modifier = Modifier.height(36.dp),
        verticalArrangement = if (loaded) Arrangement.Top else Arrangement.spacedBy(spacing.sm, Alignment.CenterVertically),
    ) {
        if (loaded) {
            KuiText(name, variant = KuiTextVariant.Label)
            KuiText(email, variant = KuiTextVariant.Caption, color = LocalKuiColors.current.mutedForeground)
        } else {
            KuiSkeleton(Modifier.size(width = 120.dp, height = 12.dp))
            KuiSkeleton(Modifier.size(width = 180.dp, height = 12.dp))
        }
    }
}

/** 16dp circle with an exclamation mark, like Lucide's circle-alert. */
@Composable
private fun AlertIcon() {
    val color = LocalKuiAlertContentColor.current
    Canvas(Modifier.size(16.dp)) {
        val unit = size.width / 24
        val stroke = 2 * unit
        drawCircle(color, radius = 10 * unit, style = Stroke(stroke))
        drawLine(color, Offset(12 * unit, 8 * unit), Offset(12 * unit, 12 * unit), stroke, StrokeCap.Round)
        drawLine(color, Offset(12 * unit, 16 * unit), Offset(12.01f * unit, 16 * unit), stroke, StrokeCap.Round)
    }
}
