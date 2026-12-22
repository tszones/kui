package dev.kui.components.badge

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiTheme
import kotlin.test.Test
import kotlin.test.assertEquals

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
    fun anIconStandsNextToTheLabel() = runComposeUiTest {
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiBadge {
                    Box(Modifier.size(12.dp).testTag("icon"))
                    KuiText("New", Modifier.testTag("label"), variant = KuiTextVariant.Caption)
                }
            }
        }
        val icon = onNodeWithTag("icon").getUnclippedBoundsInRoot()
        val label = onNodeWithTag("label").getUnclippedBoundsInRoot()
        assertEquals(4f, (label.left - icon.right).value, 0.5f)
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
}
