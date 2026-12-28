package dev.kui.examples

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiRadius
import dev.kui.theme.LocalKuiTypography

@Composable
fun AspectRatioExample() {
    val formats = listOf("16:9" to 16f / 9f, "1:1" to 1f, "3:4" to 3f / 4f)
    var index by remember { mutableIntStateOf(0) }
    val (label, ratio) = formats[index]
    val colors = LocalKuiColors.current
    val type = LocalKuiTypography.current
    val shape = RoundedCornerShape(LocalKuiRadius.current.md)
    Column(
        Modifier.width(288.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.fillMaxWidth().height(162.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier.aspectRatio(ratio).background(colors.muted, shape),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    label,
                    style = type.heading.copy(color = colors.foreground),
                )
            }
        }
        BasicText(
            "Change ratio",
            modifier = Modifier.padding(top = 12.dp)
                .border(1.dp, colors.border, shape)
                .clickable(role = Role.Button) {
                    index = (index + 1) % formats.size
                }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            style = type.label.copy(color = colors.foreground),
        )
    }
}
