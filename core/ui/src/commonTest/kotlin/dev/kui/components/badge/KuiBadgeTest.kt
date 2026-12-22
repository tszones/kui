package dev.kui.components.badge

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiTheme
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class KuiBadgeTest {

    @Test
    fun rendersAllVariantsAsNonInteractive() = runComposeUiTest {
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiBadgeVariant.entries.forEach { variant ->
                    KuiBadge(variant = variant) {
                        KuiText(
                            text = "${variant.name}-badge",
                            variant = KuiTextVariant.Caption,
                            color = LocalKuiBadgeContentColor.current,
                        )
                    }
                }
            }
        }
        runOnIdle {
            KuiBadgeVariant.entries.forEach { variant ->
                onNodeWithText("${variant.name}-badge").assertExists().assertHasNoClickAction()
            }
        }
    }

    @Test
    fun rendersInDarkAppearance() = runComposeUiTest {
        setContent {
            KuiTheme(appearance = KuiAppearance.Dark) {
                KuiBadge {
                    KuiText("New", variant = KuiTextVariant.Caption, color = LocalKuiBadgeContentColor.current)
                }
            }
        }
        runOnIdle {
            onNodeWithText("New").assertExists()
        }
    }

    @Test
    fun brokenOnPurpose() {
        kotlin.test.assertEquals(1, 2)
    }
}
