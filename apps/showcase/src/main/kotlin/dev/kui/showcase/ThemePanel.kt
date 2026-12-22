package dev.kui.showcase

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonSize
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.icon.Minus
import dev.kui.components.icon.Plus
import dev.kui.components.icon.RotateCcw
import dev.kui.components.icon.X
import dev.kui.components.iconbutton.KuiIconButton
import dev.kui.components.iconbutton.KuiIconButtonSize
import dev.kui.components.iconbutton.KuiIconButtonVariant
import dev.kui.components.label.KuiLabel
import dev.kui.components.scrollarea.KuiScrollArea
import dev.kui.components.select.KuiSelect
import dev.kui.components.switch.KuiSwitch
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.components.toggle.KuiToggleSize
import dev.kui.components.toggle.KuiToggleVariant
import dev.kui.components.togglegroup.KuiToggleGroup
import dev.kui.components.togglegroup.KuiToggleGroupItem
import dev.kui.theme.KuiAppearance

/** Changes the theme of the whole window, so that every component shows the result at once. A sheet has its own padding. */
@Composable
internal fun ThemePanel(app: ShowcaseState, modifier: Modifier, inSheet: Boolean) {
    val scroll = rememberScrollState()
    val scrolls = scroll.maxValue in 1 until Int.MAX_VALUE
    val theme = app.theme
    // Four words side by side have no room when they are large.
    val asList = theme.textSize > 130
    KuiScrollArea(modifier, scroll) {
        // The scrollbar is over the last 12dp.
        Column(if (inSheet) Modifier.padding(end = if (scrolls) 12.dp else 0.dp) else Modifier.padding(20.dp), Arrangement.spacedBy(24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                KuiText("Theme", Modifier.weight(1f).semantics { heading() }, KuiTextVariant.Title)
                KuiIconButton("Close", { app.themeOpen = false }, variant = KuiIconButtonVariant.Ghost, size = KuiIconButtonSize.Small) {
                    KuiIcon(KuiIcons.X, contentDescription = null)
                }
            }
            Choices("Appearance", KuiAppearance.entries, theme.appearance, asList) { app.changeTheme(theme.copy(appearance = it)) }
            Choices("Corners", Corners.entries, theme.corners, asList) { app.changeTheme(theme.copy(corners = it)) }
            Setting("Text size") {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    fun change(up: Boolean) = app.changeTheme(theme.copy(textSize = theme.textSize.nextTextSize(up)))
                    KuiIconButton(
                        contentDescription = "Smaller text",
                        onClick = { change(up = false) },
                        variant = KuiIconButtonVariant.Outline,
                        enabled = theme.textSize > TextSizes.first(),
                    ) { KuiIcon(KuiIcons.Minus, contentDescription = null) }
                    KuiText(
                        text = "${theme.textSize}%",
                        modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
                        textAlign = TextAlign.Center,
                    )
                    KuiIconButton(
                        contentDescription = "Larger text",
                        onClick = { change(up = true) },
                        variant = KuiIconButtonVariant.Outline,
                        enabled = theme.textSize < TextSizes.last(),
                    ) { KuiIcon(KuiIcons.Plus, contentDescription = null) }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SwitchRow("High contrast", theme.highContrast) { app.changeTheme(theme.copy(highContrast = it)) }
                SwitchRow("Right to left", theme.rightToLeft) { app.changeTheme(theme.copy(rightToLeft = it)) }
            }
            KuiButton(
                onClick = { app.changeTheme(ThemeChoice()) },
                modifier = Modifier.fillMaxWidth(),
                variant = KuiButtonVariant.Outline,
                size = KuiButtonSize.Small,
                enabled = theme != ThemeChoice(),
            ) {
                TextAndIcon("Reset", KuiIcons.RotateCcw)
            }
        }
    }
}

@Composable
private fun Setting(name: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        KuiLabel(name)
        content()
    }
}

/** One of a few short options, side by side or in a menu. */
@Composable
private fun <T : Enum<T>> Choices(name: String, options: List<T>, current: T, asList: Boolean, onChange: (T) -> Unit) {
    Setting(name) {
        if (asList) {
            KuiSelect(current, onChange, Modifier.fillMaxWidth().semantics { contentDescription = name }) {
                options.forEach { item(it, it.name) }
            }
        } else {
            KuiToggleGroup(
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = name },
                variant = KuiToggleVariant.Outline,
                size = KuiToggleSize.Small,
            ) {
                options.forEach { KuiToggleGroupItem(it == current, { onChange(it) }, it.name) }
            }
        }
    }
}

/** The whole row is the switch. */
@Composable
internal fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(checked, source, null, role = Role.Switch, onValueChange = onCheckedChange)
            .heightIn(min = 36.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        KuiLabel(label, Modifier.weight(1f))
        KuiSwitch(checked, onCheckedChange = null, interactionSource = source)
    }
}
