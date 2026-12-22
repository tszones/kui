package dev.kui.showcase.mobile

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.kui.components.dropdownmenu.KuiDropdownMenu
import dev.kui.components.dropdownmenu.KuiDropdownMenuContent
import dev.kui.components.icon.Contrast
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.icon.Moon
import dev.kui.components.icon.Sun
import dev.kui.components.iconbutton.KuiIconButton
import dev.kui.components.iconbutton.KuiIconButtonVariant
import dev.kui.components.menu.KuiMenuRadioItem
import dev.kui.components.overlay.KuiAlign
import dev.kui.components.overlay.kuiOpens
import dev.kui.components.scaffold.KuiScaffold
import dev.kui.components.topbar.KuiTopBar
import dev.kui.components.topbar.KuiTopBarBackButton
import dev.kui.components.topbar.KuiTopBarTitle
import dev.kui.theme.KuiAppearance
import dev.kui.theme.LocalKuiSpacing

/** Phones in landscape and tablets keep a readable line length. */
internal val MaxContentWidth = 480.dp

/** A page of the app: a top bar with the theme menu, and [content] below it. */
@Composable
internal fun Page(
    title: String,
    state: ShowcaseState,
    onBack: (() -> Unit)?,
    scrolled: Boolean = false,
    content: @Composable (PaddingValues) -> Unit,
) = KuiScaffold(
    topBar = {
        KuiTopBar(
            scrolled = scrolled,
            leading = if (onBack == null) null else { { KuiTopBarBackButton(onBack) } },
            trailing = { ThemeMenu(state) },
        ) {
            KuiTopBarTitle(title)
        }
    },
    content = content,
)

/** A [Page] whose content is one scrolling column. */
@Composable
internal fun ScrollingPage(
    title: String,
    state: ShowcaseState,
    onBack: (() -> Unit)?,
    scroll: ScrollState = rememberScrollState(),
    content: @Composable ColumnScope.() -> Unit,
) = Page(title, state, onBack, scrolled = scroll.canScrollBackward) { padding ->
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(scroll).padding(padding),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = MaxContentWidth)
                .fillMaxWidth()
                .padding(horizontal = LocalKuiSpacing.current.lg, vertical = LocalKuiSpacing.current.sm),
            content = content,
        )
    }
}

internal val KuiAppearance.icon
    get() = when (this) {
        KuiAppearance.System -> KuiIcons.Contrast
        KuiAppearance.Light -> KuiIcons.Sun
        KuiAppearance.Dark -> KuiIcons.Moon
    }

@Composable
private fun ThemeMenu(state: ShowcaseState) {
    var open by remember { mutableStateOf(false) }
    KuiDropdownMenu(open, onOpenChange = { open = it }) {
        KuiIconButton(
            contentDescription = "Theme",
            onClick = { open = true },
            modifier = Modifier.kuiOpens(open) { open = it },
            variant = KuiIconButtonVariant.Ghost,
        ) { KuiIcon(state.appearance.icon, contentDescription = null) }
        KuiDropdownMenuContent(align = KuiAlign.End) {
            KuiAppearance.entries.forEach { option ->
                KuiMenuRadioItem(
                    text = option.name,
                    selected = option == state.appearance,
                    onClick = { state.changeAppearance(option) },
                    leadingIcon = { KuiIcon(option.icon, contentDescription = null) },
                )
            }
        }
    }
}
