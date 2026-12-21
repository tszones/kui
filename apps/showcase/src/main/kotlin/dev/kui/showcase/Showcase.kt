package dev.kui.showcase

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonSize
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiTheme
import dev.kui.theme.LocalKuiColors

private enum class ShowcaseAppearance(val label: String) {
    Light("Light"),
    Dark("Dark"),
}

/**
 * Desktop showcase for Kotlin UI v0.1.
 * Displays all button variants, sizes, disabled and loading states, and a Light/Dark switch.
 */
@Composable
fun KuiShowcase() {
    var showcaseAppearance by remember { mutableStateOf(ShowcaseAppearance.Light) }
    var message by remember { mutableStateOf("Click a button to see the event.") }

    KuiTheme(
        appearance = when (showcaseAppearance) {
            ShowcaseAppearance.Light -> KuiAppearance.Light
            ShowcaseAppearance.Dark -> KuiAppearance.Dark
        },
    ) {
        val colors = LocalKuiColors.current
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 40.dp, vertical = 32.dp),
                verticalArrangement = Arrangement.spacedBy(28.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 1040.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        BasicText(
                            text = "Kotlin UI Showcase",
                            style = TextStyle(
                                color = colors.foreground,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                        BasicText(
                            text = "KuiButton on Compose Multiplatform Desktop",
                            style = TextStyle(color = colors.mutedForeground, fontSize = 14.sp),
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BasicText(
                            text = "Appearance: ${showcaseAppearance.label}",
                            style = TextStyle(color = colors.mutedForeground, fontSize = 13.sp),
                        )
                        KuiButton(
                            variant = KuiButtonVariant.Outline,
                            size = KuiButtonSize.Small,
                            onClick = {
                                showcaseAppearance = when (showcaseAppearance) {
                                    ShowcaseAppearance.Light -> ShowcaseAppearance.Dark
                                    ShowcaseAppearance.Dark -> ShowcaseAppearance.Light
                                }
                            },
                        ) {
                            KuiButtonText(
                                when (showcaseAppearance) {
                                    ShowcaseAppearance.Light -> "Switch to Dark"
                                    ShowcaseAppearance.Dark -> "Switch to Light"
                                },
                            )
                        }
                    }
                }

                ShowcaseSection(title = "Variants") {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        KuiButtonVariant.entries.forEach { variant ->
                            KuiButton(
                                variant = variant,
                                onClick = { message = "${variant.name} clicked." },
                            ) {
                                KuiButtonText(variant.name)
                            }
                        }
                    }
                }

                ShowcaseSection(title = "Sizes") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        KuiButtonSize.entries.forEach { size ->
                            KuiButton(
                                size = size,
                                onClick = { message = "${size.name} size clicked." },
                            ) {
                                KuiButtonText(if (size == KuiButtonSize.Icon) "+" else size.name)
                            }
                        }
                    }
                }

                ShowcaseSection(title = "Disabled") {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        KuiButtonVariant.entries.forEach { variant ->
                            KuiButton(
                                variant = variant,
                                enabled = false,
                                onClick = { message = "Disabled ${variant.name} clicked." },
                            ) {
                                KuiButtonText(variant.name)
                            }
                        }
                    }
                }

                ShowcaseSection(title = "Loading") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        KuiButton(loading = true, onClick = {}) {
                            KuiButtonText("Saving")
                        }
                        KuiButton(
                            variant = KuiButtonVariant.Secondary,
                            loading = true,
                            onClick = {},
                        ) {
                            KuiButtonText("Loading")
                        }
                        KuiButton(
                            variant = KuiButtonVariant.Default,
                            size = KuiButtonSize.Icon,
                            loading = true,
                            onClick = {},
                        ) {}
                    }
                }

                Spacer(Modifier.height(4.dp))
                BasicText(
                    text = message,
                    style = TextStyle(color = colors.mutedForeground, fontSize = 13.sp),
                )
            }
        }
    }
}

@Composable
private fun ShowcaseSection(
    title: String,
    content: @Composable () -> Unit,
) {
    val colors = LocalKuiColors.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BasicText(
            text = title,
            style = TextStyle(
                color = colors.foreground,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
            ),
        )
        content()
    }
}
