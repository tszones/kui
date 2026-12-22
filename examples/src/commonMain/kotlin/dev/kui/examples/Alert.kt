package dev.kui.examples

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.kui.components.alert.KuiAlert
import dev.kui.components.alert.KuiAlertDescription
import dev.kui.components.alert.KuiAlertTitle
import dev.kui.components.alert.KuiAlertVariant
import dev.kui.components.alert.LocalKuiAlertContentColor
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonSize
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant

@Composable
fun AlertExample() {
    KuiAlert(
        modifier = Modifier.width(420.dp),
        icon = { Icon(InfoIcon, LocalKuiAlertContentColor.current) },
    ) {
        KuiAlertTitle("Scheduled maintenance")
        KuiAlertDescription("Projects are read-only on Sunday from 02:00 to 03:00.")
    }
}

@Composable
fun AlertVariants() {
    Column(
        modifier = Modifier.width(420.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        KuiAlert(icon = { Icon(InfoIcon, LocalKuiAlertContentColor.current) }) {
            KuiAlertTitle("Your export is ready")
            KuiAlertDescription("The link works for 24 hours.")
        }
        KuiAlert(
            variant = KuiAlertVariant.Destructive,
            icon = { Icon(ErrorIcon, LocalKuiAlertContentColor.current) },
        ) {
            KuiAlertTitle("Payment failed")
            KuiAlertDescription("Your card was declined. Update it before March 1 to keep the Team plan.")
        }
    }
}

@Composable
fun AlertTitleOnly() {
    KuiAlert(modifier = Modifier.width(420.dp), variant = KuiAlertVariant.Destructive) {
        KuiAlertTitle("Connection lost")
    }
}

@Composable
fun AlertAction() {
    KuiAlert(
        modifier = Modifier.width(420.dp),
        icon = { Icon(InfoIcon, LocalKuiAlertContentColor.current) },
    ) {
        KuiAlertTitle("Version 2.4 is available")
        KuiAlertDescription("Restart the app to update.")
        KuiButton(
            onClick = {},
            modifier = Modifier.padding(top = 8.dp),
            variant = KuiButtonVariant.Outline,
            size = KuiButtonSize.Small,
        ) {
            KuiButtonText("Restart")
        }
    }
}
