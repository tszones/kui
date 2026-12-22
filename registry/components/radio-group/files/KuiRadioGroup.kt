package dev.kui.components.radiogroup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.kui.theme.LocalKuiSpacing

/**
 * Vertical group of [KuiRadioButton] options.
 *
 * Marks its children as one selection group for accessibility services and spaces them with
 * [dev.kui.theme.KuiSpacing.sm]. The caller keeps the selected option; see [KuiRadioButton] for
 * the recommended row with a label.
 *
 * @param modifier applied to the group.
 * @param content the options, usually one row per option.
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
