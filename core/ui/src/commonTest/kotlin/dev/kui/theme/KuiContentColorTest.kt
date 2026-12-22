package dev.kui.theme

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.kui.components.alert.KuiAlert
import dev.kui.components.alert.KuiAlertVariant
import dev.kui.components.badge.KuiBadge
import dev.kui.components.button.KuiButton
import dev.kui.components.iconbutton.KuiIconButton
import dev.kui.components.iconbutton.KuiIconButtonVariant
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class KuiContentColorTest {

    @Test
    fun followsTheThemeAndTheComponentAround() = runComposeUiTest {
        val seen = mutableMapOf<String, Color>()

        @Composable
        fun record(name: String) {
            seen[name] = LocalKuiContentColor.current
        }

        setContent {
            KuiTheme(KuiAppearance.Dark) {
                Column {
                    record("theme")
                    KuiButton(onClick = {}) { record("button") }
                    KuiIconButton("Add", onClick = {}, variant = KuiIconButtonVariant.Secondary) { record("icon button") }
                    KuiBadge { record("badge") }
                    KuiAlert(variant = KuiAlertVariant.Destructive, icon = { record("alert") }) {}
                }
            }
        }

        val colors = KuiThemeDefaults.darkColors
        assertEquals(
            mapOf(
                "theme" to colors.foreground,
                "button" to colors.primaryForeground,
                "icon button" to colors.secondaryForeground,
                "badge" to colors.primaryForeground,
                "alert" to colors.destructive,
            ),
            seen.toMap(),
        )
    }
}
