package dev.kui.usage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.kui.components.timepicker.KuiTime
import dev.kui.components.timepicker.KuiTimePicker

@Composable
fun Alarm() {
    var time by remember { mutableStateOf<KuiTime?>(KuiTime(7, 0)) }

    KuiTimePicker(
        value = time,
        onValueChange = { time = it },
        step = 5,
    )
}
