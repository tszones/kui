package dev.kui.components.label

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiTheme
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class KuiLabelTest {

    @Test
    fun rendersLabelText() = runComposeUiTest {
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiLabel(text = "Email address")
            }
        }
        onNodeWithText("Email address").assertExists()
    }
}
