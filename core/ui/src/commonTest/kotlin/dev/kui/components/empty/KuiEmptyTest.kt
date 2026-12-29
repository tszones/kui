package dev.kui.components.empty

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.kui.TestWindow
import dev.kui.theme.KuiTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiEmptyTest {
    @Test
    fun actionSlotsWrapAndRemainSeparateFromTheHeading() = runComposeUiTest {
        var action = ""
        setContent {
            TestWindow(2f, LayoutDirection.Rtl) {
                KuiTheme {
                    KuiEmpty(
                        "Nothing here",
                        Modifier.width(320.dp),
                        description = "Start a new project or open an existing file.",
                        media = { Box(Modifier.testTag("picture")) },
                    ) {
                        BasicText("Create project", Modifier.width(180.dp).clickable { action = "create" })
                        BasicText("Open a file", Modifier.width(180.dp).clickable { action = "open" })
                    }
                }
            }
        }
        onNodeWithTag("picture").assertExists()
        onNodeWithText("Nothing here").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        val create = onNodeWithText("Create project")
        val open = onNodeWithText("Open a file")
        assertTrue(create.getUnclippedBoundsInRoot().bottom < open.getUnclippedBoundsInRoot().top)
        create.performClick()
        assertEquals("create", action)
        open.performClick()
        assertEquals("open", action)
    }

    @Test
    fun titleAloneHasNoExtraGaps() = runComposeUiTest {
        setContent { TestWindow { KuiTheme { KuiEmpty("No results", Modifier.testTag("empty")) } } }
        assertEquals(onNodeWithText("No results").getUnclippedBoundsInRoot(), onNodeWithTag("empty").getUnclippedBoundsInRoot())
    }
}
