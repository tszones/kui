package dev.kui.examples

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.carousel.KuiCarousel
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiRadius
import dev.kui.theme.LocalKuiTypography
import kotlinx.coroutines.launch

@Composable
fun CarouselExample() {
    val days = listOf("Friday", "Saturday", "Sunday")
    val stops = listOf("Harbor walk", "City market", "Botanic garden")
    val pager = rememberPagerState { days.size }
    val colors = LocalKuiColors.current
    val type = LocalKuiTypography.current
    val shape = RoundedCornerShape(LocalKuiRadius.current.lg)
    KuiCarousel(pager, Modifier.width(320.dp)) { page ->
        Column(
            Modifier.fillMaxWidth()
                .background(colors.muted, shape)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BasicText(
                days[page],
                style = type.label.copy(color = colors.mutedForeground),
            )
            BasicText(
                stops[page],
                style = type.heading.copy(color = colors.foreground),
            )
        }
    }
}

@Composable
fun CarouselControlled() {
    val pager = rememberPagerState(initialPage = 1) { 5 }
    val scope = rememberCoroutineScope()
    val colors = LocalKuiColors.current
    val type = LocalKuiTypography.current
    Column(
        Modifier.width(280.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        KuiCarousel(
            pager,
            summary = { page, count -> "Frame $page / $count" },
        ) { index ->
            Box(
                Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                    .background(colors.muted),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    "${index + 1}",
                    style = type.display.copy(color = colors.foreground),
                )
            }
        }
        KuiButton(
            onClick = { scope.launch { pager.scrollToPage(0) } },
            enabled = pager.settledPage != 0,
            variant = KuiButtonVariant.Outline,
        ) { KuiButtonText("Back to start") }
    }
}
