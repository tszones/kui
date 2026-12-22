package dev.kui.usage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.kui.components.calendar.KuiCalendar
import dev.kui.components.calendar.KuiDate

@Composable
fun Birthday(today: KuiDate) {
    var date by remember { mutableStateOf<KuiDate?>(null) }

    KuiCalendar(
        selected = date,
        onSelectedChange = { date = it },
        today = today,
        max = today,
    )
}
