package dev.kui.components.avatar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.kui.TestWindow
import dev.kui.drawnColors
import dev.kui.isCloseTo
import dev.kui.theme.KuiTheme
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiAvatarTest {
    @Test
    fun pictureAndFallbackShareOneNameAndCircle() = runComposeUiTest {
        var ready by mutableStateOf(false)
        setContent {
            TestWindow(fontScale = 2f) {
                KuiTheme {
                    Box(Modifier.testTag("picture").background(Color.White)) {
                        KuiAvatar("MC", "Maya Chen", painter = if (ready) ColorPainter(Color.Black) else null, size = 48.dp)
                    }
                }
            }
        }
        val name = onNodeWithContentDescription("Maya Chen")
        name.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Image))
        onNodeWithText("MC").assertDoesNotExist()
        val initials = onNodeWithText("MC", useUnmergedTree = true)
        initials.assertExists()
        ready = true
        initials.assertDoesNotExist()
        name.assertWidthIsEqualTo(48.dp).assertHeightIsEqualTo(48.dp)
        val pixels = onNodeWithTag("picture").drawnColors()
        assertTrue(pixels[0][0].isCloseTo(Color.White))
        assertTrue(pixels[24][24].isCloseTo(Color.Black))
        ready = false
        initials.assertExists()
        name.assertExists()
    }

    @Test
    fun decorativeFallbackIsSilent() = runComposeUiTest {
        setContent { TestWindow { KuiTheme { KuiAvatar(null, Modifier.testTag("avatar")) { BasicText("Guest") } } } }
        onNodeWithTag("avatar").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))
        onNodeWithText("Guest").assertDoesNotExist()
    }
}
