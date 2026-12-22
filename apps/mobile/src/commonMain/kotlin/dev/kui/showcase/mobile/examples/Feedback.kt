package dev.kui.showcase.mobile.examples

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import dev.kui.components.progress.KuiProgress
import dev.kui.components.skeleton.KuiSkeleton
import dev.kui.components.spinner.KuiSpinner
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.showcase.mobile.Avatar
import dev.kui.showcase.mobile.Icon
import dev.kui.showcase.mobile.Icons
import dev.kui.showcase.mobile.RowGroup
import dev.kui.theme.LocalKuiColors
import kotlinx.coroutines.delay

@Composable
internal fun AlertDefault() {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        KuiAlert(icon = { Icon(Icons.Mail, color = LocalKuiAlertContentColor.current) }) {
            KuiAlertTitle("Confirm your email")
            KuiAlertDescription("We sent a link to maya@example.com. It works for 24 hours.")
        }
        KuiAlert {
            KuiAlertTitle("Your export is ready")
            KuiAlertDescription("invoices-2026.csv, 48 rows")
        }
    }
}

@Composable
internal fun AlertDestructive() {
    KuiAlert(
        variant = KuiAlertVariant.Destructive,
        icon = { Icon(Icons.Alert, color = LocalKuiAlertContentColor.current) },
    ) {
        KuiAlertTitle("Payment failed")
        KuiAlertDescription("Your card was declined. Update it before March 1 to keep the Pro plan.")
    }
}

@Composable
internal fun AlertRetry() {
    var attempts by remember { mutableIntStateOf(0) }
    var sending by remember { mutableStateOf(false) }
    LaunchedEffect(sending) {
        if (sending) {
            delay(1500)
            attempts++
            sending = false
        }
    }
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp)) {
        if (attempts == 0) {
            KuiAlert(
                variant = KuiAlertVariant.Destructive,
                icon = { Icon(Icons.Alert, color = LocalKuiAlertContentColor.current) },
            ) {
                KuiAlertTitle("Message not sent")
                KuiAlertDescription("Check your connection and try again.")
            }
            KuiButton(
                onClick = { sending = true },
                modifier = Modifier.fillMaxWidth(),
                variant = KuiButtonVariant.Outline,
                loading = sending,
            ) { KuiButtonText(if (sending) "Sending" else "Try again") }
        } else {
            KuiAlert(icon = { Icon(Icons.Check, color = LocalKuiAlertContentColor.current) }) {
                KuiAlertTitle("Message sent")
                KuiAlertDescription("Noor Haddad will get it in a moment.")
            }
        }
    }
}

@Composable
private fun NamedProgress(name: String, progress: Float, value: String) {
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KuiText(name, Modifier.weight(1f), KuiTextVariant.Label)
            KuiText(value, color = LocalKuiColors.current.mutedForeground)
        }
        KuiProgress(progress, Modifier.semantics { contentDescription = name })
    }
}

@Composable
internal fun ProgressUpload() {
    var percent by remember { mutableIntStateOf(64) }
    var running by remember { mutableStateOf(false) }
    LaunchedEffect(running) {
        while (running && percent < 100) {
            delay(80)
            percent++
        }
        running = false
    }
    KuiCard(Modifier.fillMaxWidth()) {
        NamedProgress("lofoten-photos.zip", percent / 100f, "$percent%")
        KuiButton(
            onClick = {
                if (percent == 100) percent = 0
                running = !running
            },
            modifier = Modifier.fillMaxWidth(),
            variant = KuiButtonVariant.Outline,
        ) {
            KuiButtonText(
                when {
                    running -> "Pause"
                    percent == 100 -> "Upload again"
                    else -> "Resume upload"
                },
            )
        }
    }
}

@Composable
internal fun ProgressStorage() {
    Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
        NamedProgress("Photos", 0.71f, "71 GB")
        NamedProgress("Documents", 0.12f, "12 GB")
        NamedProgress("Backups", 0.04f, "4 GB")
    }
}

private val People = listOf(
    "Ada Park" to "Product design",
    "Noah Lindqvist" to "Engineering",
    "Mira Costa" to "Customer support",
)

@Composable
internal fun SkeletonPeople() {
    var loading by remember { mutableStateOf(true) }
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp)) {
        RowGroup(People) { (name, team) ->
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (loading) {
                    KuiSkeleton(Modifier.size(40.dp), CircleShape)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        KuiSkeleton(Modifier.size(120.dp, 14.dp))
                        KuiSkeleton(Modifier.size(168.dp, 14.dp))
                    }
                } else {
                    Avatar(name)
                    Column {
                        KuiText(name, variant = KuiTextVariant.Label)
                        KuiText(team, color = LocalKuiColors.current.mutedForeground)
                    }
                }
            }
        }
        KuiButton({ loading = !loading }, Modifier.fillMaxWidth(), KuiButtonVariant.Outline) {
            KuiButtonText(if (loading) "Show people" else "Reload")
        }
    }
}

@Composable
internal fun SkeletonArticle() {
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
        KuiSkeleton(Modifier.fillMaxWidth().aspectRatio(16 / 9f))
        KuiSkeleton(Modifier.fillMaxWidth(0.7f).height(20.dp))
        KuiSkeleton(Modifier.fillMaxWidth().height(14.dp))
        KuiSkeleton(Modifier.fillMaxWidth(0.85f).height(14.dp))
    }
}

@Composable
internal fun SpinnerSizes() {
    Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
        KuiSpinner()
        KuiSpinner(size = 24.dp)
        KuiSpinner(size = 32.dp)
        KuiSpinner(size = 32.dp, color = LocalKuiColors.current.mutedForeground)
    }
}

@Composable
internal fun SpinnerStatus() {
    KuiCard(Modifier.width(280.dp)) {
        listOf("Checking your card", "Reserving seats").forEach {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                // The text next to it already says what is going on.
                KuiSpinner(contentDescription = null)
                KuiText(it)
            }
        }
    }
}
