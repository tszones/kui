package dev.kui.components.scaffold

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable

/**
 * One page in the navigation of a [KuiScaffold].
 *
 * @property label name of the page, one or two short words.
 * @property selected whether this page is open.
 * @property onClick called on click, also when the page is already open.
 * @property enabled when false, the entry is dimmed and ignores input.
 * @property badge usually a [KuiCountBadge][dev.kui.components.badge.KuiCountBadge].
 * @property icon 20dp icon. It follows [LocalKuiContentColor][dev.kui.theme.LocalKuiContentColor].
 */
@Immutable
class KuiNavigationItem(
    val label: String,
    val selected: Boolean,
    val onClick: () -> Unit,
    val enabled: Boolean = true,
    val badge: (@Composable () -> Unit)? = null,
    val icon: @Composable () -> Unit,
)
