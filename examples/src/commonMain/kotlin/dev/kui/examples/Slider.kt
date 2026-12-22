package dev.kui.examples

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.kui.components.label.KuiLabel
import dev.kui.components.slider.KuiRangeSlider
import dev.kui.components.slider.KuiSlider
import dev.kui.components.text.KuiText
import dev.kui.theme.LocalKuiColors
import kotlin.math.roundToInt

@Composable
fun SliderExample() {
    var brightness by remember { mutableStateOf(60f) }

    KuiSlider(
        value = brightness,
        onValueChange = { brightness = it },
        modifier = Modifier.width(280.dp).semantics { contentDescription = "Brightness" },
    )
}

@Composable
fun SliderRange() {
    var price by remember { mutableStateOf(40f..160f) }

    Column(Modifier.width(280.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            KuiLabel("Price")
            KuiText(
                text = "$${price.start.roundToInt()} to $${price.endInclusive.roundToInt()}",
                color = LocalKuiColors.current.mutedForeground,
            )
        }
        KuiRangeSlider(
            value = price,
            onValueChange = { price = it },
            valueRange = 0f..200f,
            step = 5f,
            startDescription = "Lowest price",
            endDescription = "Highest price",
            valueText = { "${it.roundToInt()} dollars" },
        )
    }
}

@Composable
fun SliderSteps() {
    var zoom by remember { mutableStateOf(1f) }

    Column(Modifier.width(280.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        KuiSlider(
            value = zoom,
            onValueChange = { zoom = it },
            modifier = Modifier.semantics { contentDescription = "Zoom" },
            valueRange = 0f..2f,
            step = 0.25f,
            showSteps = true,
            valueText = { "$it times" },
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            for (mark in listOf("0x", "1x", "2x")) KuiText(mark, color = LocalKuiColors.current.mutedForeground)
        }
    }
}

@Composable
fun SliderDisabled() {
    KuiSlider(
        value = 30f,
        onValueChange = {},
        modifier = Modifier.width(280.dp).semantics { contentDescription = "Contrast" },
        enabled = false,
    )
}
