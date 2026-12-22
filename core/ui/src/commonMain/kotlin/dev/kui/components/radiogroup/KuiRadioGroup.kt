package dev.kui.components.radiogroup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.kui.theme.LocalKuiSpacing

/**
 * Vertical group of [KuiRadioButton]s.
 *
 * Applies `Modifier.selectableGroup()` so accessibility services treat the children as a
 * single selection group, and spaces them with the theme small spacing token. Compose
 * radio rows with [KuiRadioButton] plus labels inside [content].
 *
 * No Material dependency.
 */
@Composable
fun KuiRadioGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val spacing = LocalKuiSpacing.current
    Column(
        modifier = modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
        content = content,
    )
}
