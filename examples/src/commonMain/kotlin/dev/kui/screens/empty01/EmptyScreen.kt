package dev.kui.screens.empty01

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.icon.Package
import dev.kui.components.surface.KuiSurface
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiRadius

/**
 * A page that has nothing on it yet: what will be here, and how to begin.
 *
 * The screen keeps nothing itself. Give it the [state] after every [onEvent], see [after].
 */
@Composable
fun EmptyScreen(
    state: EmptyState,
    onEvent: (EmptyEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalKuiColors.current
    BoxWithConstraints(modifier.fillMaxSize().background(colors.background).windowInsetsPadding(WindowInsets.safeDrawing)) {
        Box(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight).padding(24.dp), contentAlignment = Alignment.Center) {
            Column(Modifier.widthIn(max = 400.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Rows(Modifier.padding(bottom = 24.dp))
                KuiText(state.title, Modifier.semantics { heading() }, KuiTextVariant.Heading, textAlign = TextAlign.Center)
                KuiText(state.description, color = colors.mutedForeground, textAlign = TextAlign.Center)
                FlowRow(
                    modifier = Modifier.padding(top = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    KuiButton(
                        onClick = { onEvent(EmptyEvent.Add) },
                        enabled = state.loading != EmptyEvent.Import,
                        loading = state.loading == EmptyEvent.Add,
                    ) {
                        KuiButtonText(state.action)
                    }
                    if (state.otherAction != null) {
                        KuiButton(
                            onClick = { onEvent(EmptyEvent.Import) },
                            variant = KuiButtonVariant.Outline,
                            enabled = state.loading != EmptyEvent.Add,
                            loading = state.loading == EmptyEvent.Import,
                        ) {
                            KuiButtonText(state.otherAction)
                        }
                    }
                }
                if (state.message != null) {
                    KuiText(state.message, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = colors.destructive, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

/** Three rows like those that will be here, fading out. It is only a picture. */
@Composable
private fun Rows(modifier: Modifier) {
    val colors = LocalKuiColors.current
    val shape = RoundedCornerShape(LocalKuiRadius.current.sm)
    Column(modifier.widthIn(max = 280.dp).clearAndSetSemantics { }, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((index, width) in listOf(120.dp, 88.dp, 104.dp).withIndex()) {
            KuiSurface(Modifier.fillMaxWidth().alpha(1f - index * 0.32f)) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(32.dp).background(colors.muted, shape), contentAlignment = Alignment.Center) {
                        KuiIcon(KuiIcons.Package, contentDescription = null, size = 16.dp, color = colors.mutedForeground)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.width(width).height(8.dp).background(colors.border, shape))
                        Box(Modifier.width(width * 0.6f).height(8.dp).background(colors.muted, shape))
                    }
                    Box(Modifier.width(32.dp).height(8.dp).background(colors.muted, shape))
                }
            }
        }
    }
}
