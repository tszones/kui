package dev.kui.examples

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.kui.components.surface.KuiSurface
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiRadius

@Composable
fun SurfaceExample() {
    KuiSurface(modifier = Modifier.width(320.dp)) {
        Column(Modifier.padding(16.dp)) {
            KuiText("Storage", variant = KuiTextVariant.Label)
            KuiText(
                "Backups run nightly and are kept for 30 days.",
                color = LocalKuiColors.current.mutedForeground,
            )
        }
    }
}

@Composable
fun SurfaceStyles() {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        KuiSurface {
            KuiText("Default", modifier = Modifier.padding(16.dp), variant = KuiTextVariant.Caption)
        }
        KuiSurface(color = LocalKuiColors.current.muted, border = null) {
            KuiText("Muted", modifier = Modifier.padding(16.dp), variant = KuiTextVariant.Caption)
        }
        KuiSurface(color = Color.Transparent, shape = RoundedCornerShape(LocalKuiRadius.current.sm)) {
            KuiText("Outlined", modifier = Modifier.padding(16.dp), variant = KuiTextVariant.Caption)
        }
    }
}
