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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.placeCursorAtEnd
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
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

    val text = rememberTextFieldState(value)
    val change by rememberUpdatedState(onValueChange)
    var reported by remember { mutableStateOf(value) }
    LaunchedEffect(value) {
        if (value != reported) {
            reported = value
            text.setTextAndPlaceCursorAtEnd(value)
        }
    }
    LaunchedEffect(text) {
        snapshotFlow { text.text.toString() to text.selection }.collect { (digits, selection) ->
            // The next digit always goes to the end, also after a click on another box.
            if (selection.collapsed && selection.end < digits.length) text.edit { placeCursorAtEnd() }
            if (digits != reported) {
                reported = digits
                change(digits)
            }
        }
    }

    // Digits are written from left to right in every language.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BasicTextField(
            state = text,
            modifier = modifier.fillMaxWidth().semantics { contentType = ContentType.SmsOtpCode },
            readOnly = readOnly,
            inputTransformation = OnlyDigits,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
            onKeyboardAction = { onDone() },
            lineLimits = TextFieldLineLimits.SingleLine,
            interactionSource = interactions,
            decorator = { field ->
                Box {
                    Box(Modifier.matchParentSize().alpha(0f)) { field() }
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

private val OnlyDigits = InputTransformation {
    val digits = asCharSequence().filter { it in '0'..'9' }.take(LoginCodeLength)
    if (digits.length != length) {
        replace(0, length, digits)
        placeCursorAtEnd()
    }
}
