package dev.kui.components.inputotp

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.kui.components.input.kuiTextFieldError
import dev.kui.components.input.kuiTextFieldIntoView
import dev.kui.components.input.kuiTextFieldTextStyle
import dev.kui.components.input.rememberKuiControlledText
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiControlSizes
import dev.kui.theme.LocalKuiMotion
import dev.kui.theme.LocalKuiRadius
import dev.kui.theme.LocalKuiSpacing
import dev.kui.theme.kuiKeepsLongPress
import kotlinx.coroutines.delay

/** Number keyboard without auto-correct. Default for [KuiInputOtp]. */
val KuiInputOtpKeyboardOptions: KeyboardOptions = KeyboardOptions(
    autoCorrectEnabled = false,
    keyboardType = KeyboardType.Number,
    imeAction = ImeAction.Done,
)

/**
 * Field for a code that was sent to the user, with a cell for each character.
 *
 * ```
 * var code by remember { mutableStateOf("") }
 * KuiInputOtp(
 *     value = code,
 *     onValueChange = { code = it },
 *     modifier = Modifier.semantics { contentDescription = "Code from the text message" },
 *     onComplete = { verify(it) },
 * )
 * ```
 *
 * It is one text field: accessibility services read it once, a code can be pasted, also out of a
 * longer text, and phones can fill in the code of a text message. Typing in the middle replaces the
 * character there. The cells go from left to right also in right-to-left layouts, as numbers do.
 *
 * @param value the characters so far. More than [length] are not shown.
 * @param onValueChange called with the new characters after each edit. As with
 *   [KuiInput][dev.kui.components.input.KuiInput], update [value] directly in it.
 * @param modifier applied to the text field.
 * @param length how many characters the code has.
 * @param groupSize how many cells are next to each other before a gap, for example `3` for a code
 *   that is written as "123 456".
 * @param enabled when false, the field is dimmed and cannot be focused or edited.
 * @param isError draws the cells in [dev.kui.theme.KuiColors.destructive] and marks the field as
 *   invalid for accessibility services.
 * @param errorDescription what accessibility services announce while [isError] is true. It is not
 *   drawn; pass the same localized message you show below the field.
 * @param accepts which characters a code can have. Others are left out, also when they are pasted.
 * @param keyboardOptions keyboard type and IME action. For codes with letters pass a text keyboard.
 * @param onComplete called after [onValueChange] when an edit has filled the last cell.
 * @param interactionSource pass your own to observe focus.
 */
@Composable
fun KuiInputOtp(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    length: Int = 6,
    groupSize: Int = length,
    enabled: Boolean = true,
    isError: Boolean = false,
    errorDescription: String = "Invalid code",
    accepts: (Char) -> Boolean = { it in '0'..'9' },
    keyboardOptions: KeyboardOptions = KuiInputOtpKeyboardOptions,
    onComplete: ((String) -> Unit)? = null,
    interactionSource: MutableInteractionSource? = null,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val currentAccepts by rememberUpdatedState(accepts)
    val controlled = rememberKuiControlledText(value.take(length)) {
        onValueChange(it)
        if (it.length == length) onComplete?.invoke(it)
    }
    val state = controlled.state
    val transformation = remember(length) { CodeTransformation(length) { currentAccepts(it) } }
    val cells = CellSizes(length, groupSize.coerceAtLeast(1), cell = cellSize(), gap = LocalKuiSpacing.current.sm)
    val currentCells by rememberUpdatedState(cells)

    // The field draws nothing itself. The cells show its text, cursor, and selection.
    val hidden = remember { TextSelectionColors(Color.Transparent, Color.Transparent) }
    CompositionLocalProvider(
        LocalTextSelectionColors provides hidden,
        LocalLayoutDirection provides LayoutDirection.Ltr,
    ) {
        BasicTextField(
            state = state,
            modifier = modifier
                .kuiTextFieldIntoView()
                .kuiKeepsLongPress(rightButton = true)
                .semantics { contentType = ContentType.SmsOtpCode }
                .kuiTextFieldError(isError, errorDescription)
                .pointerInput(state) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Final)
                        while (true) {
                            val change = awaitPointerEvent(PointerEventPass.Final).changes.firstOrNull { it.id == down.id } ?: break
                            val moved = (change.position - down.position).getDistance() > viewConfiguration.touchSlop
                            if (moved || change.uptimeMillis - down.uptimeMillis >= viewConfiguration.longPressTimeoutMillis) break
                            if (change.changedToUpIgnoreConsumed()) {
                                // After the field, which knows only where its own invisible text is.
                                val cell = with(currentCells) { cellAt(change.position.x) }
                                state.edit { selection = TextRange(minOf(cell, this.length)) }
                                break
                            }
                        }
                    }
                },
            enabled = enabled,
            inputTransformation = transformation,
            textStyle = kuiTextFieldTextStyle().copy(color = Color.Transparent),
            keyboardOptions = keyboardOptions,
            lineLimits = TextFieldLineLimits.SingleLine,
            interactionSource = source,
            cursorBrush = SolidColor(Color.Transparent),
            decorator = { innerTextField ->
                Box(Modifier.alpha(if (enabled) 1f else 0.5f)) {
                    Cells(
                        text = state.text,
                        selection = state.selection.takeIf { focused && enabled },
                        sizes = cells,
                        isError = isError,
                    )
                    Box(Modifier.matchParentSize()) { innerTextField() }
                }
            },
        )
    }
}

/**
 * Lets the text only be [max] characters long, of which each is accepted.
 *
 * What is typed takes the place of what is there, instead of moving it on.
 */
private class CodeTransformation(
    private val max: Int,
    private val accepts: (Char) -> Boolean,
) : InputTransformation {

    @OptIn(ExperimentalFoundationApi::class) // changes, in older versions of Compose.
    override fun TextFieldBuffer.transformInput() {
        if (changes.changeCount == 0) return
        val old = originalText.toString()
        val isOne = changes.changeCount == 1
        val changed = if (isOne) changes.getOriginalRange(0) else TextRange(0, old.length)
        val inserted = if (isOne) changes.getRange(0) else TextRange(0, this.length)
        val replacement = asCharSequence().substring(inserted.min, inserted.max)

        // Browsers and some keyboards replace the whole text for each character. What is the same
        // before and after the cursor was not typed.
        val same = old.substring(changed.min, changed.max)
        val start = same.commonPrefixWith(replacement).length
            .coerceAtMost((originalSelection.min - changed.min).coerceAtLeast(0))
        val end = same.drop(start).commonSuffixWith(replacement.drop(start)).length
            .coerceAtMost((changed.max - originalSelection.max).coerceAtLeast(0))
        val at = TextRange(changed.min + start, changed.max - end)
        val new = replacement.substring(start, replacement.length - end)
        if (new.isEmpty()) return

        val typed = new.filter(accepts)
        val before: String
        var after = ""
        val code: String
        if (typed.length >= max) {
            // A whole code, perhaps with text around it that has other numbers.
            before = ""
            code = new.split { !accepts(it) }.firstOrNull { it.length == max } ?: typed.take(max)
        } else {
            code = typed
            // At the end of a full code, the last characters are replaced.
            before = old.take(at.min).take(max - typed.length)
            after = old.drop(at.max).drop((typed.length - at.length).coerceAtLeast(0))
        }
        val result = if (typed.isEmpty()) old else (before + code + after).take(max)
        if (result != asCharSequence().toString()) replace(0, this.length, result)
        selection = TextRange(if (typed.isEmpty()) originalSelection.max else before.length + code.length)
    }
}

private inline fun String.split(isSeparator: (Char) -> Boolean): List<String> {
    val parts = mutableListOf(StringBuilder())
    for (char in this) if (isSeparator(char)) parts += StringBuilder() else parts.last().append(char)
    return parts.map { it.toString() }
}

/** Where the cells are, from left to right. */
private data class CellSizes(val length: Int, val groupSize: Int, val cell: Dp, val gap: Dp) {
    fun Density.cellAt(x: Float): Int = (length - 1 downTo 0).firstOrNull {
        x >= (cell * it + gap * (it / groupSize)).toPx()
    } ?: 0
}

/** As high as a text field, or higher when the system font is large. */
@Composable
private fun cellSize(): Dp {
    val text = with(LocalDensity.current) { kuiTextFieldTextStyle().lineHeight.toDp() }
    return maxOf(LocalKuiControlSizes.current.medium, text + LocalKuiSpacing.current.xs * 2)
}

@Composable
private fun Cells(
    text: CharSequence,
    selection: TextRange?,
    sizes: CellSizes,
    isError: Boolean,
) {
    // The field itself says its text.
    Row(Modifier.clearAndSetSemantics {}) {
        for (index in 0 until sizes.length) {
            val inGroup = index % sizes.groupSize
            if (inGroup == 0 && index > 0) Spacer(Modifier.width(sizes.gap))
            val active = when {
                selection == null -> false
                // The cursor is on a cell, not between two.
                selection.collapsed -> index == minOf(selection.start, sizes.length - 1)
                else -> index in selection.min until selection.max
            }
            Cell(
                char = text.getOrNull(index),
                size = sizes.cell,
                isFirst = inGroup == 0,
                isLast = inGroup == sizes.groupSize - 1 || index == sizes.length - 1,
                active = active,
                isError = isError,
            )
        }
    }
}

@Composable
private fun Cell(char: Char?, size: Dp, isFirst: Boolean, isLast: Boolean, active: Boolean, isError: Boolean) {
    val colors = LocalKuiColors.current
    val round = CornerSize(LocalKuiRadius.current.md)
    val square = CornerSize(0.dp)
    val shape = RoundedCornerShape(
        topStart = if (isFirst) round else square,
        topEnd = if (isLast) round else square,
        bottomEnd = if (isLast) round else square,
        bottomStart = if (isFirst) round else square,
    )
    val border = when {
        isError -> colors.destructive
        active -> colors.ring
        else -> colors.input
    }
    Box(
        modifier = Modifier
            .size(size)
            .background(colors.background, shape)
            .cellBorder(border, shape, isFirst, thick = active),
        contentAlignment = Alignment.Center,
    ) {
        if (char != null) BasicText(char.toString(), style = kuiTextFieldTextStyle()) else if (active) Cursor()
    }
}

/** Cells share the line between them, so that it is not twice as thick. */
private fun Modifier.cellBorder(color: Color, shape: Shape, isFirst: Boolean, thick: Boolean): Modifier = drawBehind {
    val line = 1.dp.toPx()
    val left = if (isFirst) 0f else -line
    val stroke = if (thick) line * 2 else line
    val outline = shape.createOutline(
        Size(size.width - left - stroke, size.height - stroke),
        layoutDirection,
        this,
    )
    translate(left + stroke / 2, stroke / 2) { drawOutline(outline, color, style = Stroke(stroke)) }
}

@Composable
private fun Cursor() {
    val blinks = LocalKuiMotion.current.baseMillis > 0
    var visible by remember { mutableStateOf(true) }
    LaunchedEffect(blinks) {
        visible = true
        while (blinks) {
            delay(500)
            visible = !visible
        }
    }
    val height = with(LocalDensity.current) { kuiTextFieldTextStyle().fontSize.toDp() }
    val color = LocalKuiColors.current.foreground
    Box(Modifier.size(width = 1.dp, height = height).drawBehind { if (visible) drawRect(color) })
}
