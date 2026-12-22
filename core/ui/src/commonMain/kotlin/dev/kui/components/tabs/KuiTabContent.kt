package dev.kui.components.tabs

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier

/**
 * Shows what belongs to the selected tab of a [KuiTabs].
 *
 * ```
 * KuiTabContent(tab) { shown ->
 *     when (shown) {
 *         Tab.Account -> AccountForm()
 *         Tab.Password -> PasswordForm()
 *     }
 * }
 * ```
 *
 * Only the selected content is composed. With [keepState], what the content keeps with
 * `rememberSaveable` is there again when its tab is selected again: scroll positions, the text of a
 * `rememberTextFieldState`, and open sections. What it keeps with `remember` is not, and effects
 * start again. To keep more than that, hold the state above the tabs.
 *
 * @param selected the selected tab. With [keepState] on Android it has to be something that fits in
 *   a `Bundle`, such as an enum, a string, or a number.
 * @param modifier applied to the box around the content.
 * @param keepState whether the content of a tab comes back as it was left.
 * @param content shows the tab that it is given.
 */
@Composable
fun <T : Any> KuiTabContent(
    selected: T,
    modifier: Modifier = Modifier,
    keepState: Boolean = false,
    content: @Composable (T) -> Unit,
) {
    val holder = rememberSaveableStateHolder()
    Box(modifier) {
        if (keepState) {
            holder.SaveableStateProvider(selected) { content(selected) }
        } else {
            // Without the key, two tabs that both start with a list would share its scroll position.
            key(selected) { content(selected) }
        }
    }
}
