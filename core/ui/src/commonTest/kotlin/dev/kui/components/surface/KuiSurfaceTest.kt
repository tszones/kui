package dev.kui.components.surface

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class KuiSurfaceTest {

    @Test
    fun rendersContentWithDefaultThemeTokens() = runComposeUiTest {
        setContent {
            dev.kui.theme.KuiTheme(appearance = dev.kui.theme.KuiAppearance.Light) {
                KuiSurface {
                    androidx.compose.foundation.text.BasicText("Surface content", modifier = Modifier.padding(8.dp))
                }
            }
        }
        runOnIdle {
            onNodeWithText("Surface content").assertExists()
        }
    }

    @Test
    fun acceptsCustomAppearance() = runComposeUiTest {
        setContent {
            dev.kui.theme.KuiTheme(appearance = dev.kui.theme.KuiAppearance.Dark) {
                KuiSurface(
                    modifier = Modifier.size(80.dp),
                    color = Color.Black,
                    border = BorderStroke(2.dp, Color.White),
                    shape = RoundedCornerShape(4.dp),
                ) {
                    androidx.compose.foundation.text.BasicText("Custom")
                }
            }
        }
        runOnIdle {
            onNodeWithText("Custom").assertExists()
        }
    }
}
