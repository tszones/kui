package dev.kui.usage

import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import dev.kui.components.carousel.KuiCarousel
import dev.kui.theme.LocalKuiColors

@Composable
fun DailySchedule() {
    val periods = listOf("Morning", "Afternoon", "Evening")
    val pager = rememberPagerState { periods.size }
    val color = LocalKuiColors.current.foreground
    KuiCarousel(pager) { page ->
        BasicText(periods[page], color = { color })
    }
}
