package dev.kui.screens.error01

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonSize
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.icon.Lock
import dev.kui.components.icon.SearchX
import dev.kui.components.icon.ServerCrash
import dev.kui.components.icon.WifiOff
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.theme.LocalKuiColors

/**
 * A page that could not be shown: why, and what to do now.
 *
 * The screen keeps nothing itself. Give it the [state] after every [onEvent], see [after].
 */
@Composable
fun ErrorScreen(
    state: ErrorState,
    onEvent: (ErrorEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalKuiColors.current
    val problem = state.problem
    BoxWithConstraints(modifier.fillMaxSize().background(colors.background).windowInsetsPadding(WindowInsets.safeDrawing)) {
        Box(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight).padding(24.dp), contentAlignment = Alignment.Center) {
            Column(Modifier.widthIn(max = 400.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.padding(bottom = 16.dp).size(56.dp).background(colors.muted, CircleShape), contentAlignment = Alignment.Center) {
                    KuiIcon(problem.icon, contentDescription = null, size = 24.dp)
                }
                KuiText(problem.title, Modifier.semantics { heading() }, KuiTextVariant.Heading, textAlign = TextAlign.Center)
                KuiText(problem.description, color = colors.mutedForeground, textAlign = TextAlign.Center)
                FlowRow(
                    modifier = Modifier.padding(top = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (problem.canRetry) {
                        KuiButton({ onEvent(ErrorEvent.Retry) }, loading = state.retrying) { KuiButtonText("Try again") }
                    }
                    KuiButton({ onEvent(ErrorEvent.GoHome) }, variant = if (problem.canRetry) KuiButtonVariant.Outline else KuiButtonVariant.Default) {
                        KuiButtonText("Go to the start")
                    }
                }
                Box(Modifier.padding(top = 8.dp).semantics { liveRegion = LiveRegionMode.Polite }) {
                    if (state.attempts > 0 && !state.retrying) {
                        KuiText(if (state.attempts == 1) "Tried again, and it still does not work." else "Tried ${state.attempts} times. It still does not work.", color = colors.mutedForeground, textAlign = TextAlign.Center)
                    }
                }
                if (state.code != null) {
                    KuiButton({ onEvent(ErrorEvent.CopyCode) }, variant = KuiButtonVariant.Ghost, size = KuiButtonSize.Small) {
                        KuiButtonText("Copy code ${state.code}")
                    }
                }
            }
        }
    }
}

private val ErrorProblem.icon: ImageVector
    get() = when (this) {
        ErrorProblem.Offline -> KuiIcons.WifiOff
        ErrorProblem.Server -> KuiIcons.ServerCrash
        ErrorProblem.NotFound -> KuiIcons.SearchX
        ErrorProblem.NoAccess -> KuiIcons.Lock
    }
