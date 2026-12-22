package dev.kui.showcase

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonSize
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.separator.KuiSeparator
import dev.kui.components.separator.KuiSeparatorOrientation
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.components.window.KuiTitleBar
import dev.kui.components.window.KuiTitleBarText
import dev.kui.examples.Example
import dev.kui.examples.ExampleGroups
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiSpacing

private class Page(val title: String, val content: @Composable () -> Unit)

/** Several components together. The pages after them come from the example files in `examples/`. */
private val screens = listOf(
    Page("Forms") {
        Events { onEvent ->
            Row(horizontalArrangement = Arrangement.spacedBy(LocalKuiSpacing.current.xl)) {
                SignInForm(onSubmit = onEvent, modifier = Modifier.width(380.dp))
                PreferencesForm(onSave = onEvent, modifier = Modifier.width(380.dp))
            }
        }
    },
    Page("Import") {
        Events { onEvent -> ImportContacts(onEvent = onEvent, modifier = Modifier.width(480.dp)) }
    },
)

private val components = ExampleGroups.map { group -> Page(group.title) { Examples(group.examples) } }

/** Every component. The window has a title bar in two parts, so that the list reaches its top edge. */
@Composable
fun KuiShowcase(dark: Boolean, onDarkChange: (Boolean) -> Unit) {
    var page by remember { mutableStateOf(components.first()) }

    Row(Modifier.fillMaxSize().background(LocalKuiColors.current.background)) {
        Column(Modifier.width(208.dp).fillMaxHeight()) {
            KuiTitleBar(windowControls = false, showDivider = false) {
                KuiTitleBarText("Kui", Modifier.padding(start = 4.dp))
            }
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(LocalKuiSpacing.current.lg),
            ) {
                Pages("Screens", screens, page) { page = it }
                Pages("Components", components, page) { page = it }
            }
        }
        KuiSeparator(orientation = KuiSeparatorOrientation.Vertical)
        Column(Modifier.weight(1f)) {
            KuiTitleBar(
                trailing = {
                    KuiButton(onClick = { onDarkChange(!dark) }, variant = KuiButtonVariant.Ghost, size = KuiButtonSize.Small) {
                        KuiButtonText(if (dark) "Switch to light" else "Switch to dark")
                    }
                },
            )
            // A page starts from the top and in its first state.
            key(page) {
                Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 40.dp, vertical = 32.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(28.dp)) {
                        KuiText(page.title, variant = KuiTextVariant.Heading)
                        page.content()
                    }
                }
            }
        }
    }
}

@Composable
private fun Pages(title: String, pages: List<Page>, current: Page, onSelect: (Page) -> Unit) {
    Column(Modifier.selectableGroup(), Arrangement.spacedBy(2.dp)) {
        KuiText(
            text = title,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            variant = KuiTextVariant.Caption,
            color = LocalKuiColors.current.mutedForeground,
        )
        pages.forEach { page ->
            KuiButton(
                onClick = { onSelect(page) },
                modifier = Modifier.fillMaxWidth().semantics { selected = page == current },
                variant = if (page == current) KuiButtonVariant.Secondary else KuiButtonVariant.Ghost,
                size = KuiButtonSize.Small,
            ) {
                KuiButtonText(page.title, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun Examples(examples: List<Example>) {
    examples.forEach { example ->
        Column(Modifier.widthIn(max = 640.dp), Arrangement.spacedBy(LocalKuiSpacing.current.md)) {
            KuiText(example.name, variant = KuiTextVariant.Caption, color = LocalKuiColors.current.mutedForeground)
            // A dialog counts as a child of its own, which would add a gap here.
            Box { example.content() }
        }
    }
}

/** Shows what the last click did under [content]. */
@Composable
private fun Events(content: @Composable (onEvent: (String) -> Unit) -> Unit) {
    var message by remember { mutableStateOf("Click a control to see the event.") }
    content { message = it }
    KuiText(message, variant = KuiTextVariant.Caption, color = LocalKuiColors.current.mutedForeground)
}
