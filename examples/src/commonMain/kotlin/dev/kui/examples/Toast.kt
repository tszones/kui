package dev.kui.examples

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.toast.KuiToastAction
import dev.kui.components.toast.KuiToaster
import dev.kui.components.toast.LocalKuiToaster
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ToastExample() {
    // Around the whole app, once.
    KuiToaster {
        val toaster = LocalKuiToaster.current
        KuiButton(onClick = { toaster.success("Link copied") }, variant = KuiButtonVariant.Outline) {
            KuiButtonText("Copy link")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ToastVariants() {
    KuiToaster {
        val toaster = LocalKuiToaster.current
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            KuiButton({ toaster.show("Ada joined the project") }, variant = KuiButtonVariant.Outline) {
                KuiButtonText("Default")
            }
            KuiButton({ toaster.success("Changes saved") }, variant = KuiButtonVariant.Outline) {
                KuiButtonText("Success")
            }
            KuiButton(
                { toaster.error("Could not save", "You are offline. Your changes are kept on this device.") },
                variant = KuiButtonVariant.Outline,
            ) {
                KuiButtonText("Error")
            }
        }
    }
}

@Composable
fun ToastUndo() {
    KuiToaster {
        val toaster = LocalKuiToaster.current
        KuiButton(
            onClick = {
                toaster.show("Message archived", action = KuiToastAction("Undo") { toaster.show("Message restored") })
            },
            variant = KuiButtonVariant.Outline,
        ) {
            KuiButtonText("Archive")
        }
    }
}

@Composable
fun ToastLoading() {
    KuiToaster {
        val toaster = LocalKuiToaster.current
        val scope = rememberCoroutineScope()
        KuiButton(
            onClick = {
                scope.launch {
                    toaster.track(
                        loading = "Uploading 3 files",
                        success = { "3 files uploaded" },
                        error = { "Could not upload the files" },
                    ) {
                        delay(2_000)
                    }
                }
            },
            variant = KuiButtonVariant.Outline,
        ) {
            KuiButtonText("Upload")
        }
    }
}
