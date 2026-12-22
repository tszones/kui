package dev.kui.components.card

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

@OptIn(ExperimentalTestApi::class)
class KuiCardTest {

    @Test
    fun composesHeaderContentAndFooter() = runComposeUiTest {
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiCard {
                    KuiCardHeader {
                        KuiCardTitle("Project settings")
                        KuiCardDescription("Manage the project configuration.")
                    }
                    KuiCardContent {
                        androidx.compose.foundation.text.BasicText("Body content")
                    }
                    KuiCardFooter {
                        KuiButton(onClick = {}) {
                            KuiButtonText("Save")
                        }
                    }
                }
            }
        }
        runOnIdle {
            onNodeWithText("Project settings").assertExists()
            onNodeWithText("Manage the project configuration.").assertExists()
            onNodeWithText("Body content").assertExists()
            onNodeWithText("Save").assertExists()
        }
    }

    @Test
    fun footerActionsReceiveClicks() = runComposeUiTest {
        var clicks by mutableStateOf(0)
        setContent {
            KuiTheme(appearance = KuiAppearance.Dark) {
                KuiCard {
                    KuiCardContent {
                        KuiCardTitle("Title")
                    }
                    KuiCardFooter {
                        KuiButton(onClick = { clicks += 1 }) {
                            KuiButtonText("Continue")
                        }
                    }
                }
            }
        }
        onNodeWithText("Continue").performClick()
        runOnIdle {
            assertEquals(1, clicks)
        }
    }
}
