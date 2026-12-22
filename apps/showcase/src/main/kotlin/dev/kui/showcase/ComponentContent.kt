package dev.kui.showcase

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonSize
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.icon.Copy
import dev.kui.components.icon.ExternalLink
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.separator.KuiSeparator
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.components.toast.LocalKuiToaster
import dev.kui.examples.Example
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiRadius

/** The examples of a component, with the words of its page on the site. */
@Composable
internal fun ComponentContent(page: ComponentPage) {
    ScrollingPage(maxWidth = 800.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                KuiText(page.title, Modifier.semantics { heading() }, KuiTextVariant.Display)
                KuiText(page.group.description, color = LocalKuiColors.current.mutedForeground)
            }
            CommandAndLink("npx kui-kt@latest add ${page.slug}", "$Site/docs/components/${page.slug}")
        }
        page.examples.forEach { ExampleBox(it) }
    }
}

/** A screen gets all the room that there is, like in the app that it is for. */
@Composable
internal fun ScreenContent(page: ScreenPage) {
    Column {
        Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            CommandAndLink("npx kui-kt@latest add ${page.slug}", "$Site/screens/${page.slug}")
        }
        KuiSeparator()
        Box(Modifier.weight(1f).fillMaxWidth()) { page.screen.content() }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CommandAndLink(command: String, link: String) {
    val browser = LocalUriHandler.current
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CopyCommand(command)
        KuiButton(onClick = { browser.open(link) }, variant = KuiButtonVariant.Ghost, size = KuiButtonSize.Small) {
            TextAndIcon("Documentation", KuiIcons.ExternalLink)
        }
    }
}

/** A command that a click copies. */
@Composable
internal fun CopyCommand(command: String) {
    val toaster = LocalKuiToaster.current
    KuiButton(
        onClick = {
            copyToClipboard(command)
            toaster.success("Command copied")
        },
        variant = KuiButtonVariant.Outline,
        size = KuiButtonSize.Small,
    ) {
        TextAndIcon(command, KuiIcons.Copy, contentDescription = "Copy")
    }
}

/** For the inside of a button. */
@Composable
internal fun TextAndIcon(text: String, icon: ImageVector, contentDescription: String? = null) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        KuiButtonText(text, Modifier.weight(1f, fill = false))
        KuiIcon(icon, contentDescription)
    }
}

@Composable
private fun ExampleBox(example: Example) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (example.title.isNotEmpty()) {
            KuiText(example.title, Modifier.semantics { heading() }, KuiTextVariant.Title)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, LocalKuiColors.current.border, RoundedCornerShape(LocalKuiRadius.current.lg))
                .heightIn(min = 160.dp)
                .padding(horizontal = 24.dp, vertical = 40.dp),
            contentAlignment = Alignment.Center,
        ) {
            // The widest that the site has.
            Box(Modifier.widthIn(max = 640.dp)) { example.content() }
        }
    }
}
