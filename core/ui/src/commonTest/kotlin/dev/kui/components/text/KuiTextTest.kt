package dev.kui.components.text

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiTheme
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class KuiTextTest {

    @Test
    fun rendersEveryVariant() = runComposeUiTest {
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiTextVariant.entries.forEach { variant ->
                    KuiText(text = "${variant.name}-text", variant = variant)
                }
            }
        }
        runOnIdle {
            KuiTextVariant.entries.forEach { variant ->
                onNodeWithText("${variant.name}-text").assertExists()
            }
        }
    }

    @Test
    fun acceptsExplicitColorAndMaxLines() = runComposeUiTest {
        setContent {
            KuiTheme(appearance = KuiAppearance.Dark) {
                KuiText(
                    text = "Muted note",
                    variant = KuiTextVariant.Caption,
                    color = Color.Gray,
                    maxLines = 1,
                )
            }
        }
        runOnIdle {
            onNodeWithText("Muted note").assertExists()
        }
    }
}
