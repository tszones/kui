package dev.kui.components.separator

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.kui.components.text.KuiText
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiTheme
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class KuiSeparatorTest {

    @Test
    fun rendersHorizontalAndVerticalOrientations() = runComposeUiTest {
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                Box(modifier = Modifier.width(200.dp).height(120.dp)) {
                    KuiSeparator(modifier = Modifier.height(40.dp))
                    KuiSeparator(
                        modifier = Modifier.height(60.dp),
                        orientation = KuiSeparatorOrientation.Vertical,
                        color = Color.Gray,
                    )
                    KuiText("Content near separators")
                }
            }
        }
        runOnIdle {
            onNodeWithText("Content near separators").assertExists()
        }
    }
}
