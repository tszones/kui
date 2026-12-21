package dev.kui.components.button

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Button scaffold for Kotlin UI v0.1.
 *
 * Intended behavior: a Neutral action control with [variant], [size], disabled,
 * and loading. This body does not draw, handle clicks, or read the theme yet.
 * It has not been compiled. The docs site previews the target appearance in React.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun KuiButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: KuiButtonVariant = KuiButtonVariant.Default,
    size: KuiButtonSize = KuiButtonSize.Medium,
    enabled: Boolean = true,
    loading: Boolean = false,
    content: @Composable () -> Unit,
) {
    content()
}
