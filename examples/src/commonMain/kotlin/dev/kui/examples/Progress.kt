package dev.kui.examples

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonSize
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.progress.KuiProgress
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.theme.LocalKuiColors

@Composable
fun ProgressExample() {
    Column(
        modifier = Modifier.width(320.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row {
            KuiText(
                text = "Uploading photos",
                modifier = Modifier.weight(1f),
                variant = KuiTextVariant.Label,
            )
            KuiText("64%", color = LocalKuiColors.current.mutedForeground)
        }
        KuiProgress(
            progress = 0.64f,
            modifier = Modifier.semantics { contentDescription = "Uploading photos" },
        )
    }
}

@Composable
fun ProgressValues() {
    Column(
        modifier = Modifier.width(320.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        KuiProgress(progress = 0f)
        KuiProgress(progress = 0.25f)
        KuiProgress(progress = 0.64f)
        KuiProgress(progress = 1f)
    }
}

@Composable
fun ProgressChanging() {
    var percent by remember { mutableIntStateOf(40) }

    Column(
        modifier = Modifier.width(320.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        KuiProgress(
            progress = percent / 100f,
            modifier = Modifier.semantics { contentDescription = "Upload" },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            KuiButton(
                onClick = { percent -= 20 },
                variant = KuiButtonVariant.Outline,
                size = KuiButtonSize.Small,
                enabled = percent > 0,
            ) {
                KuiButtonText("Back")
            }
            KuiButton(
                onClick = { percent += 20 },
                variant = KuiButtonVariant.Outline,
                size = KuiButtonSize.Small,
                enabled = percent < 100,
            ) {
                KuiButtonText("Next")
            }
        }
    }
}
