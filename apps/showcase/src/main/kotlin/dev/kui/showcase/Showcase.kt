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
import androidx.compose.foundation.layout.width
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
import dev.kui.components.badge.KuiBadge
import dev.kui.components.badge.KuiBadgeVariant
import dev.kui.components.badge.LocalKuiBadgeContentColor
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonSize
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.card.KuiCard
import dev.kui.components.card.KuiCardContent
import dev.kui.components.card.KuiCardDescription
import dev.kui.components.card.KuiCardFooter
import dev.kui.components.card.KuiCardHeader
import dev.kui.components.card.KuiCardTitle
import dev.kui.components.iconbutton.KuiIconButton
import dev.kui.components.iconbutton.KuiIconButtonSize
import dev.kui.components.iconbutton.KuiIconButtonVariant
import dev.kui.components.iconbutton.LocalKuiIconButtonContentColor
import dev.kui.components.checkbox.KuiCheckbox
import dev.kui.components.input.KuiInput
import dev.kui.components.label.KuiLabel
import dev.kui.components.radiogroup.KuiRadioButton
import dev.kui.components.radiogroup.KuiRadioGroup
import dev.kui.components.separator.KuiSeparator
import dev.kui.components.separator.KuiSeparatorOrientation
import dev.kui.components.switch.KuiSwitch
import dev.kui.components.textarea.KuiTextarea
import dev.kui.components.surface.KuiSurface
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiTheme
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiSpacing

private enum class ShowcaseAppearance(val label: String) {
    Light("Light"),
    Dark("Dark"),
}

/**
 * Desktop showcase for Kotlin UI.
 * Displays typography, buttons, icon buttons, badges, surfaces, cards, and separators in
 * Light and Dark appearance.
 */
@Composable
fun KuiShowcase() {
    var showcaseAppearance by remember { mutableStateOf(ShowcaseAppearance.Light) }
    var message by remember { mutableStateOf("Click a control to see the event.") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("secret") }
    var notes by remember { mutableStateOf("") }
    var rememberMe by remember { mutableStateOf(false) }
    var notifications by remember { mutableStateOf(true) }
    var plan by remember { mutableStateOf("Pro") }

    KuiTheme(
        appearance = when (showcaseAppearance) {
            ShowcaseAppearance.Light -> KuiAppearance.Light
            ShowcaseAppearance.Dark -> KuiAppearance.Dark
        },
    ) {
        val colors = LocalKuiColors.current
        val spacing = LocalKuiSpacing.current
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
                        KuiText(text = "Kotlin UI Showcase", variant = KuiTextVariant.Heading)
                        KuiText(
                            text = "Typography, Button, IconButton, Badge, Form controls, Surface, Card, Separator on Compose Multiplatform Desktop",
                            variant = KuiTextVariant.Body,
                            color = colors.mutedForeground,
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        KuiText(
                            text = "Appearance: ${showcaseAppearance.label}",
                            variant = KuiTextVariant.Caption,
                            color = colors.mutedForeground,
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

                ShowcaseSection(title = "Typography") {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                        KuiText("Display", variant = KuiTextVariant.Display)
                        KuiText("Heading", variant = KuiTextVariant.Heading)
                        KuiText("Title", variant = KuiTextVariant.Title)
                        KuiText("Body copy at the default size.", variant = KuiTextVariant.Body)
                        KuiText("Label text", variant = KuiTextVariant.Label)
                        KuiText(
                            "Caption text uses muted foreground.",
                            variant = KuiTextVariant.Caption,
                            color = colors.mutedForeground,
                        )
                    }
                }

                KuiSeparator()

                ShowcaseSection(title = "Button") {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
                            KuiButtonVariant.entries.forEach { variant ->
                                KuiButton(
                                    variant = variant,
                                    onClick = { message = "${variant.name} clicked." },
                                ) {
                                    KuiButtonText(variant.name)
                                }
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(spacing.md),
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
                        Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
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
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(spacing.md),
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
                }

                KuiSeparator()

                ShowcaseSection(title = "IconButton") {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(spacing.md),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            KuiIconButtonVariant.entries.forEach { variant ->
                                KuiIconButton(
                                    contentDescription = "${variant.name} icon action",
                                    variant = variant,
                                    onClick = { message = "IconButton ${variant.name} clicked." },
                                ) {
                                    BasicText(
                                        text = "+",
                                        style = TextStyle(
                                            color = LocalKuiIconButtonContentColor.current,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                    )
                                }
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(spacing.md),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            KuiIconButtonSize.entries.forEach { size ->
                                KuiIconButton(
                                    contentDescription = "${size.name} icon action",
                                    size = size,
                                    variant = KuiIconButtonVariant.Outline,
                                    onClick = { message = "IconButton ${size.name} clicked." },
                                ) {
                                    BasicText(
                                        text = "⋯",
                                        style = TextStyle(
                                            color = LocalKuiIconButtonContentColor.current,
                                            fontSize = 16.sp,
                                        ),
                                    )
                                }
                            }
                            KuiIconButton(
                                contentDescription = "Disabled icon action",
                                enabled = false,
                                onClick = {},
                            ) {
                                BasicText(
                                    text = "×",
                                    style = TextStyle(color = LocalKuiIconButtonContentColor.current, fontSize = 16.sp),
                                )
                            }
                            KuiIconButton(
                                contentDescription = "Loading icon action",
                                loading = true,
                                onClick = {},
                            ) {}
                        }
                    }
                }

                KuiSeparator()

                ShowcaseSection(title = "Badge") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        KuiBadgeVariant.entries.forEach { variant ->
                            KuiBadge(variant = variant) {
                                KuiText(
                                    text = variant.name,
                                    variant = KuiTextVariant.Caption,
                                    color = LocalKuiBadgeContentColor.current,
                                )
                            }
                        }
                    }
                }

                KuiSeparator()

                ShowcaseSection(title = "Forms") {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(spacing.lg),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(
                                modifier = Modifier.width(300.dp),
                                verticalArrangement = Arrangement.spacedBy(spacing.md),
                            ) {
                                KuiLabel("Default input")
                                KuiInput(value = "", onValueChange = {}, placeholder = "Email address")
                                KuiLabel("With leading icon")
                                KuiInput(
                                    value = "hello@kotlin.ui",
                                    onValueChange = {},
                                    leadingIcon = {
                                        BasicText(
                                            text = "@",
                                            style = TextStyle(color = colors.mutedForeground, fontSize = 14.sp),
                                        )
                                    },
                                )
                                KuiLabel("Error state")
                                KuiInput(
                                    value = "not-an-email",
                                    onValueChange = {},
                                    isError = true,
                                )
                            }
                            Column(
                                modifier = Modifier.width(300.dp),
                                verticalArrangement = Arrangement.spacedBy(spacing.md),
                            ) {
                                KuiLabel("Disabled input")
                                KuiInput(
                                    value = "Disabled value",
                                    onValueChange = {},
                                    enabled = false,
                                )
                                KuiLabel("Read-only input", enabled = false)
                                KuiInput(
                                    value = "Read only value",
                                    onValueChange = {},
                                    readOnly = true,
                                )
                                KuiLabel("Textarea")
                                KuiTextarea(
                                    value = notes,
                                    onValueChange = { notes = it },
                                    placeholder = "Write a note...",
                                    minLines = 3,
                                    maxLines = 5,
                                )
                            }
                            Column(
                                modifier = Modifier.width(300.dp),
                                verticalArrangement = Arrangement.spacedBy(spacing.md),
                            ) {
                                KuiLabel("Checkbox")
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    KuiCheckbox(checked = true, onCheckedChange = {})
                                    KuiText("Checked", variant = KuiTextVariant.Body)
                                    Spacer(Modifier.width(spacing.sm))
                                    KuiCheckbox(checked = false, onCheckedChange = {})
                                    KuiText("Off", variant = KuiTextVariant.Body)
                                    Spacer(Modifier.width(spacing.sm))
                                    KuiCheckbox(checked = false, onCheckedChange = {}, enabled = false)
                                    KuiText(
                                        "Disabled",
                                        variant = KuiTextVariant.Body,
                                        color = colors.mutedForeground,
                                    )
                                }
                                KuiLabel("Switch")
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    KuiSwitch(checked = true, onCheckedChange = {})
                                    KuiText("On", variant = KuiTextVariant.Body)
                                    Spacer(Modifier.width(spacing.sm))
                                    KuiSwitch(checked = false, onCheckedChange = {})
                                    KuiText("Off", variant = KuiTextVariant.Body)
                                    Spacer(Modifier.width(spacing.sm))
                                    KuiSwitch(checked = false, onCheckedChange = null)
                                    KuiText(
                                        "Disabled",
                                        variant = KuiTextVariant.Body,
                                        color = colors.mutedForeground,
                                    )
                                }
                                KuiLabel("RadioGroup")
                                KuiRadioGroup {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        KuiRadioButton(selected = plan == "Free", onClick = { plan = "Free" })
                                        KuiText("Free", variant = KuiTextVariant.Body)
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        KuiRadioButton(selected = plan == "Pro", onClick = { plan = "Pro" })
                                        KuiText("Pro", variant = KuiTextVariant.Body)
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        KuiRadioButton(
                                            selected = false,
                                            onClick = {},
                                            enabled = false,
                                        )
                                        KuiText(
                                            "Enterprise (disabled)",
                                            variant = KuiTextVariant.Body,
                                            color = colors.mutedForeground,
                                        )
                                    }
                                }
                            }
                        }

                        KuiCard(modifier = Modifier.width(520.dp)) {
                            KuiCardHeader {
                                KuiCardTitle("Sign in")
                                KuiCardDescription("A real form composed from Card, Label, Input, Checkbox, Switch, RadioGroup, and Button.")
                            }
                            KuiCardContent {
                                KuiLabel("Email")
                                KuiInput(
                                    value = email,
                                    onValueChange = { email = it },
                                    placeholder = "you@example.com",
                                )
                                KuiLabel("Password")
                                KuiInput(
                                    value = password,
                                    onValueChange = { password = it },
                                    isError = password.length < 6,
                                )
                                KuiLabel("Plan")
                                KuiRadioGroup {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        KuiRadioButton(selected = plan == "Free", onClick = { plan = "Free" })
                                        KuiText("Free", variant = KuiTextVariant.Body)
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        KuiRadioButton(selected = plan == "Pro", onClick = { plan = "Pro" })
                                        KuiText("Pro", variant = KuiTextVariant.Body)
                                    }
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    KuiCheckbox(
                                        checked = rememberMe,
                                        onCheckedChange = { rememberMe = it },
                                    )
                                    KuiText("Remember me", variant = KuiTextVariant.Body)
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    KuiSwitch(
                                        checked = notifications,
                                        onCheckedChange = { notifications = it },
                                    )
                                    KuiText("Enable notifications", variant = KuiTextVariant.Body)
                                }
                                KuiLabel("Notes")
                                KuiTextarea(
                                    value = notes,
                                    onValueChange = { notes = it },
                                    placeholder = "Optional notes",
                                    minLines = 2,
                                    maxLines = 4,
                                )
                            }
                            KuiCardFooter {
                                KuiButton(
                                    variant = KuiButtonVariant.Outline,
                                    size = KuiButtonSize.Small,
                                    onClick = { message = "Form reset clicked." },
                                ) {
                                    KuiButtonText("Cancel")
                                }
                                KuiButton(
                                    size = KuiButtonSize.Small,
                                    onClick = {
                                        message = "Signed in as ${email.ifEmpty { "(empty)" }} · plan=$plan · remember=$rememberMe · notifications=$notifications"
                                    },
                                ) {
                                    KuiButtonText("Sign in")
                                }
                            }
                        }
                    }
                }

                KuiSeparator()

                ShowcaseSection(title = "Surface and Card") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(spacing.lg),
                        verticalAlignment = Alignment.Top,
                    ) {
                        KuiSurface(modifier = Modifier.width(240.dp)) {
                            Column(
                                modifier = Modifier.padding(spacing.lg),
                                verticalArrangement = Arrangement.spacedBy(spacing.xs),
                            ) {
                                KuiText("KuiSurface", variant = KuiTextVariant.Title)
                                KuiText(
                                    "Card background, border, and large radius.",
                                    variant = KuiTextVariant.Body,
                                    color = colors.mutedForeground,
                                )
                            }
                        }
                        KuiCard(modifier = Modifier.width(360.dp)) {
                            KuiCardHeader {
                                KuiCardTitle("Create project")
                                KuiCardDescription("Start from the Neutral theme with source-owned components.")
                            }
                            KuiCardContent {
                                KuiText("Includes typography tokens, layout primitives, and interactive controls.")
                            }
                            KuiSeparator()
                            KuiCardFooter {
                                KuiButton(
                                    variant = KuiButtonVariant.Outline,
                                    size = KuiButtonSize.Small,
                                    onClick = { message = "Card cancel clicked." },
                                ) {
                                    KuiButtonText("Cancel")
                                }
                                KuiButton(
                                    size = KuiButtonSize.Small,
                                    onClick = { message = "Card create clicked." },
                                ) {
                                    KuiButtonText("Create")
                                }
                            }
                        }
                    }
                }

                KuiSeparator()

                ShowcaseSection(title = "Separators") {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                        KuiText("Horizontal separator above.", variant = KuiTextVariant.Body)
                        KuiSeparator()
                        KuiText("Horizontal separator below.", variant = KuiTextVariant.Body)
                        Row(
                            modifier = Modifier.height(48.dp),
                            horizontalArrangement = Arrangement.spacedBy(spacing.md),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            KuiText("Left", variant = KuiTextVariant.Body)
                            KuiSeparator(orientation = KuiSeparatorOrientation.Vertical)
                            KuiText("Right", variant = KuiTextVariant.Body)
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                KuiText(
                    text = message,
                    variant = KuiTextVariant.Caption,
                    color = colors.mutedForeground,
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
        KuiText(
            text = title,
            variant = KuiTextVariant.Title,
            color = colors.foreground,
        )
        content()
    }
}
