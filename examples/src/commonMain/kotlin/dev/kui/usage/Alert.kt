package dev.kui.usage

import androidx.compose.runtime.Composable
import dev.kui.components.alert.KuiAlert
import dev.kui.components.alert.KuiAlertDescription
import dev.kui.components.alert.KuiAlertTitle

@Composable
fun MaintenanceAlert() {
    KuiAlert {
        KuiAlertTitle("Scheduled maintenance")
        KuiAlertDescription("Projects are read-only on Sunday from 02:00 to 03:00.")
    }
}
