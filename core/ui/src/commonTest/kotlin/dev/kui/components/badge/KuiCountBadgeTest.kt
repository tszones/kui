package dev.kui.components.badge

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import dev.kui.drawnColors
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiCountBadgeTest {

    @Test
    fun readsTheDescriptionInsteadOfTheText() = runComposeUiTest {
        setContent {
            KuiTheme {
                Column {
                    KuiCountBadge("3", Modifier.testTag("count"))
                    KuiCountBadge("99+", Modifier.testTag("described"), contentDescription = "120 unread")
                    KuiCountBadge(null, Modifier.testTag("dot"))
                }
            }
        }
        onNodeWithTag("count").assertContentDescriptionEquals("3")
        onNodeWithTag("described").assertContentDescriptionEquals("120 unread")
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Text))
        onNodeWithTag("dot").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))
    }

    @Test
    fun isRoundForOneDigitAndGrowsWithTheTextAndTheFont() = runComposeUiTest {
        setContent {
            KuiTheme {
                Column {
                    KuiCountBadge("3", Modifier.testTag("one"))
                    KuiCountBadge("99+", Modifier.testTag("three"))
                    KuiCountBadge("", Modifier.testTag("dot"))
                    CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 2f)) {
                        KuiCountBadge("99+", Modifier.testTag("large"))
                    }
                }
            }
        }
        fun bounds(tag: String) = onNodeWithTag(tag).getUnclippedBoundsInRoot()
        assertEquals(bounds("one").height, bounds("one").width)
        assertTrue(bounds("three").width > bounds("three").height)
        assertTrue(bounds("large").height > bounds("three").height)
        assertTrue(bounds("large").height <= 21.dp, "more than 130%: ${bounds("large").height}")
        assertEquals(8.dp, bounds("dot").width)
    }

    @Test
    fun hidesTheIconBelowIt() {
        for (appearance in listOf(KuiAppearance.Light, KuiAppearance.Dark)) runComposeUiTest {
            setContent {
                KuiTheme(appearance) {
                    Row {
                        for (variant in KuiBadgeVariant.entries) for (below in listOf(Color.White, Color.Black)) {
                            Box(Modifier.testTag("$variant $below").background(below)) { KuiCountBadge("88", variant = variant) }
                        }
                    }
                }
            }
            for (variant in KuiBadgeVariant.entries) {
                // Next to the text, inside the round part.
                val (light, dark) = listOf(Color.White, Color.Black).map { onNodeWithTag("$variant $it").drawnColors()[8][2] }
                assertEquals(light, dark, "$variant in $appearance")
            }
        }
    }
}
