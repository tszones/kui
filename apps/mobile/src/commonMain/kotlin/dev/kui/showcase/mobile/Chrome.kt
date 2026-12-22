package dev.kui.showcase.mobile

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import dev.kui.components.icon.ArrowLeft
import dev.kui.components.icon.Check
import dev.kui.components.icon.Contrast
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.icon.Moon
import dev.kui.components.icon.Sun
import dev.kui.components.iconbutton.KuiIconButton
import dev.kui.components.iconbutton.KuiIconButtonSize
import dev.kui.components.iconbutton.KuiIconButtonVariant
import dev.kui.components.label.KuiLabel
import dev.kui.components.separator.KuiSeparator
import dev.kui.components.surface.KuiSurface
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.theme.KuiAppearance
import dev.kui.theme.LocalKuiRadius
import dev.kui.theme.LocalKuiSpacing

/** Phones in landscape and tablets keep a readable line length. */
internal val MaxContentWidth = 480.dp

/** Top bar plus [content]. The content takes care of the bottom inset itself. */
@Composable
internal fun Page(
    title: String,
    state: ShowcaseState,
    onBack: (() -> Unit)?,
    divider: Boolean,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier.fillMaxSize().windowInsetsPadding(
            WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                KuiIconButton(
                    contentDescription = "Back",
                    onClick = onBack,
                    variant = KuiIconButtonVariant.Ghost,
                    size = KuiIconButtonSize.Large,
                ) { KuiIcon(KuiIcons.ArrowLeft, contentDescription = null) }
                Spacer(Modifier.width(8.dp))
            } else {
                Spacer(Modifier.width(8.dp))
            }
            KuiText(
                text = title,
                modifier = Modifier.weight(1f).semantics { heading() },
                variant = if (onBack == null) KuiTextVariant.Heading else KuiTextVariant.Title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            ThemeMenu(state)
        }
        // Always laid out, so that the content does not move when it appears.
        Box(Modifier.fillMaxWidth().heightIn(min = 1.dp)) { if (divider) KuiSeparator() }
        content()
    }
}

/** Scrolls behind the navigation bar, but ends above it, and above the keyboard when that is open. */
@Composable
private fun ScrollingContent(scroll: ScrollState, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().imePadding().verticalScroll(scroll).navigationBarsPadding(),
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

/** A [Page] whose content is one scrolling column. */
@Composable
internal fun ScrollingPage(
    title: String,
    state: ShowcaseState,
    onBack: (() -> Unit)?,
    scroll: ScrollState = rememberScrollState(),
    content: @Composable ColumnScope.() -> Unit,
) {
    Page(title, state, onBack, divider = scroll.value > 0) {
        ScrollingContent(scroll, content)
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
    Box {
        KuiIconButton(
            contentDescription = "Theme",
            onClick = { open = true },
            variant = KuiIconButtonVariant.Ghost,
            size = KuiIconButtonSize.Large,
        ) { KuiIcon(state.appearance.icon, contentDescription = null) }
        if (open) {
            Popup(
                alignment = Alignment.TopEnd,
                offset = with(LocalDensity.current) { IntOffset(-8.dp.roundToPx(), 48.dp.roundToPx()) },
                onDismissRequest = { open = false },
                properties = PopupProperties(focusable = true),
            ) {
                KuiSurface(Modifier.shadow(8.dp, RoundedCornerShape(LocalKuiRadius.current.lg)).width(176.dp)) {
                    Column(Modifier.padding(4.dp).selectableGroup()) {
                        KuiAppearance.entries.forEach { option ->
                            ThemeOption(option, selected = option == state.appearance) {
                                state.changeAppearance(option)
                                open = false
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeOption(option: KuiAppearance, selected: Boolean, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressedBackground(source, RoundedCornerShape(LocalKuiRadius.current.sm))
            .selectable(
                selected = selected,
                interactionSource = source,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .heightIn(min = 48.dp)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KuiIcon(option.icon, contentDescription = null)
        KuiLabel(option.name, Modifier.weight(1f))
        if (selected) KuiIcon(KuiIcons.Check, contentDescription = null)
    }
}
