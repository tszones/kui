package dev.kui.components.label

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiTheme
import dev.kui.theme.KuiThemeDefaults
import dev.kui.theme.KuiTypography
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class KuiLabelTest {

    private fun ComposeUiTest.layoutOf(tag: String): TextLayoutResult {
        val layouts = mutableListOf<TextLayoutResult>()
        onNodeWithTag(tag).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { getLayout ->
            check(getLayout(layouts))
        }
        return layouts.single()
    }

    @Test
    fun usesLabelTypographyAndDimsWhenDisabled() = runComposeUiTest {
        setContent {
            KuiTheme(appearance = KuiAppearance.Dark) {
                Column {
                    KuiLabel("Email", Modifier.testTag("enabled"))
                    KuiLabel("Email", Modifier.testTag("disabled"), enabled = false)
                }
            }
        }
        val colors = KuiThemeDefaults.darkColors
        val enabled = layoutOf("enabled").layoutInput
        assertEquals("Email", enabled.text.text)
        assertEquals(KuiTypography.Default.label.fontWeight, enabled.style.fontWeight)
        assertEquals(KuiTypography.Default.label.fontSize, enabled.style.fontSize)
        assertEquals(colors.foreground, enabled.style.color)
        assertEquals(colors.mutedForeground, layoutOf("disabled").layoutInput.style.color)
    }
}
