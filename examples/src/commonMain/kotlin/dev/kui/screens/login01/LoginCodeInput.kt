package dev.kui.screens.login01

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiRadius

/**
 * One text field that looks like a box for every digit, so typing, deleting, and pasting a whole code work as usual.
 * Everything that is not a digit is left out.
 */
@Composable
internal fun LoginCodeInput(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    readOnly: Boolean = false,
    isError: Boolean = false,
    onDone: () -> Unit = {},
) {
    val colors = LocalKuiColors.current
    val shape = RoundedCornerShape(LocalKuiRadius.current.md)
    val interactions = remember { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()

    // Digits are written from left to right in every language.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BasicTextField(
            // The next digit always goes to the end.
            value = TextFieldValue(value, TextRange(value.length)),
            onValueChange = { new ->
                val digits = new.text.filter { it in '0'..'9' }.take(LoginCodeLength)
                if (digits != value) onValueChange(digits)
            },
            modifier = modifier.fillMaxWidth(),
            readOnly = readOnly,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            interactionSource = interactions,
            decorationBox = { text ->
                Box {
                    Box(Modifier.matchParentSize().alpha(0f)) { text() }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (index in 0 until LoginCodeLength) {
                            val current = focused && index == value.length.coerceAtMost(LoginCodeLength - 1)
                            val color = when {
                                isError -> colors.destructive
                                current -> colors.foreground
                                else -> colors.input
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .background(colors.background, shape)
                                    .border(if (current) 2.dp else 1.dp, color, shape),
                                contentAlignment = Alignment.Center,
                            ) {
                                KuiText(value.getOrNull(index)?.toString().orEmpty(), variant = KuiTextVariant.Title)
                            }
                        }
                    }
                }
            },
        )
    }
}
