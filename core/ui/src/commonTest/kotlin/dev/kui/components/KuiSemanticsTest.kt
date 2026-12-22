package dev.kui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.input.key.Key
import dev.kui.components.badge.KuiBadge
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.card.KuiCard
import dev.kui.components.card.KuiCardDescription
import dev.kui.components.card.KuiCardHeader
import dev.kui.components.card.KuiCardTitle
import dev.kui.components.iconbutton.KuiIconButton
import dev.kui.components.input.KuiInput
import dev.kui.components.input.KuiPasswordInput
import dev.kui.components.label.KuiLabel
import dev.kui.components.progress.KuiProgress
import dev.kui.components.separator.KuiSeparator
import dev.kui.components.skeleton.KuiSkeleton
import dev.kui.components.spinner.KuiSpinner
import dev.kui.components.text.KuiText
import dev.kui.focusFromKeyboard
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** What a screen reader gets from each component: every stop, in order, as "name, role, states". */
@OptIn(ExperimentalTestApi::class)
class KuiSemanticsTest {

    private fun reads(vararg expected: String, content: @Composable () -> Unit) = runComposeUiTest {
        setKui(content)
        assertEquals(expected.toList(), onNode(isRoot()).fetchSemanticsNode().children.flatMap(::describe))
    }

    private fun ComposeUiTest.setKui(content: @Composable () -> Unit) = setContent {
        KuiTheme(motion = KuiMotion(fastMillis = 0, baseMillis = 0)) { Column { content() } }
    }

    private fun describe(node: SemanticsNode): List<String> {
        val config = node.config
        val parts = listOfNotNull(
            config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(" "),
            config.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text },
            config.getOrNull(SemanticsProperties.Role)?.toString(),
            "password".takeIf { SemanticsProperties.Password in config },
            "text field".takeIf { SemanticsActions.SetText in config },
            when (config.getOrNull(SemanticsProperties.ToggleableState)) {
                ToggleableState.On -> "on"
                ToggleableState.Off -> "off"
                else -> null
            },
            config.getOrNull(SemanticsProperties.ProgressBarRangeInfo)?.let {
                if (it.range.endInclusive == 0f) "busy" else "${(it.current * 100).toInt()}%"
            },
            config.getOrNull(SemanticsProperties.StateDescription),
            config.getOrNull(SemanticsProperties.Error)?.let { "error: $it" },
            "disabled".takeIf { SemanticsProperties.Disabled in config },
        )
        return listOfNotNull(parts.joinToString(", ").ifEmpty { null }) + node.children.flatMap(::describe)
    }

    @Test
    fun buttons() = reads(
        "Save, Button",
        "Save, Button, disabled",
        "Save, Button, Saving changes, disabled",
        "Close, Button",
        "Close, Button, disabled",
        "Close, Button, Closing, disabled",
    ) {
        KuiButton({}) { KuiButtonText("Save") }
        KuiButton({}, enabled = false) { KuiButtonText("Save") }
        KuiButton({}, loading = true, loadingDescription = "Saving changes") { KuiButtonText("Save") }
        KuiIconButton("Close", {}) {}
        KuiIconButton("Close", {}, enabled = false) {}
        KuiIconButton("Close", {}, loading = true, loadingDescription = "Closing") {}
    }

    @Test
    fun textFields() = reads(
        "Email, text field",
        "Email, text field, error: Enter a valid email address",
        "Password, password, text field",
    ) {
        KuiInput("ada", {}, Modifier.semantics { contentDescription = "Email" })
        KuiInput(
            value = "ada",
            onValueChange = {},
            modifier = Modifier.semantics { contentDescription = "Email" },
            isError = true,
            errorDescription = "Enter a valid email address",
        )
        KuiPasswordInput("secret", {}, Modifier.semantics { contentDescription = "Password" })
    }

    @Test
    fun displayComponentsAreReadOnceAndDecorationIsSkipped() = reads(
        "Plan",
        "Pro",
        "New",
        "Billed yearly",
        "For teams",
        "Upload, 40%",
        "Loading messages, busy",
    ) {
        KuiLabel("Plan")
        KuiText("Pro")
        KuiBadge { KuiText("New") }
        KuiCard {
            KuiCardHeader {
                KuiCardTitle("Billed yearly")
                KuiCardDescription("For teams")
            }
        }
        KuiSeparator()
        KuiSkeleton(Modifier)
        KuiProgress(0.4f, Modifier.semantics { contentDescription = "Upload" })
        KuiSpinner(contentDescription = "Loading messages")
        KuiSpinner(contentDescription = null)
    }

    /** Someone who submits with Enter must not be thrown back to the start of the window. */
    @Test
    fun loadingButtonsKeepKeyboardFocusAndIgnoreKeys() = runComposeUiTest {
        var loading by mutableStateOf(false)
        var clicks = 0
        setKui {
            KuiButton({ clicks++; loading = true }, Modifier.testTag("button"), loading = loading) { KuiButtonText("Save") }
            KuiIconButton("Sync", { clicks++; loading = true }, Modifier.testTag("icon"), loading = loading) {}
        }
        for (tag in listOf("button", "icon")) {
            clicks = 0
            loading = false
            waitForIdle()
            val node = onNodeWithTag(tag)
            node.focusFromKeyboard()
            node.performKeyInput { pressKey(Key.Enter) }
            waitForIdle()
            node.assertIsNotEnabled().assertIsFocused()
            node.performKeyInput { pressKey(Key.Enter) }
            waitForIdle()
            assertEquals(1, clicks, tag)
        }
    }
}
