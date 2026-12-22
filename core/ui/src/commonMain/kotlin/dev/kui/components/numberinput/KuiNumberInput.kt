package dev.kui.components.numberinput

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import dev.kui.components.input.KuiInput
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiControlSizes
import dev.kui.theme.LocalKuiRadius
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** How long a button is held before it repeats, and the time between two repeats. */
private const val RepeatDelayMillis = 400L
private const val RepeatMillis = 60L

/**
 * Text field for a whole number, with buttons to make it larger and smaller.
 *
 * ```
 * var guests by remember { mutableStateOf<Int?>(2) }
 * KuiNumberInput(
 *     value = guests,
 *     onValueChange = { guests = it },
 *     modifier = Modifier.semantics { contentDescription = "Guests" },
 *     range = 1..12,
 * )
 * ```
 *
 * Works like the field for numbers with decimals, which has the details.
 */
@Composable
fun KuiNumberInput(
    value: Int?,
    onValueChange: (Int?) -> Unit,
    modifier: Modifier = Modifier,
    range: IntRange = Int.MIN_VALUE..Int.MAX_VALUE,
    step: Int = 1,
    format: (Int) -> String = { it.toString() },
    parse: (String) -> Int? = { it.trim().toIntOrNull() },
    enabled: Boolean = true,
    readOnly: Boolean = false,
    isError: Boolean = false,
    errorDescription: String = "Invalid number",
    placeholder: String? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    increaseDescription: String = "Increase",
    decreaseDescription: String = "Decrease",
    keyboardOptions: KeyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    onKeyboardAction: KeyboardActionHandler? = null,
    interactionSource: MutableInteractionSource? = null,
) = KuiNumberInput(
    value = value?.toDouble(),
    onValueChange = { onValueChange(it?.roundToInt()) },
    modifier = modifier,
    range = range.first.toDouble()..range.last.toDouble(),
    step = step.toDouble(),
    format = { format(it.roundToInt()) },
    parse = { parse(it)?.toDouble() },
    enabled = enabled,
    readOnly = readOnly,
    isError = isError,
    errorDescription = errorDescription,
    placeholder = placeholder,
    leadingIcon = leadingIcon,
    increaseDescription = increaseDescription,
    decreaseDescription = decreaseDescription,
    keyboardOptions = keyboardOptions,
    onKeyboardAction = onKeyboardAction,
    interactionSource = interactionSource,
)

/**
 * Text field for a number, with buttons to make it larger and smaller.
 *
 * While someone types, the text may be anything on the way to a number, such as `-` or `1.`.
 * [onValueChange] is called as soon as it is a number in [range]. When the focus leaves the field,
 * and for Enter, the number is moved into [range] and written with [format]. A text that is no
 * number goes back to the last one.
 *
 * The up and down arrows change the number by one [step], Page Up and Page Down by ten. A button
 * that is held repeats.
 *
 * How numbers are written is up to the app, because Compose has no formatting for all platforms.
 * Without [format] and [parse], decimals have a point, and a comma is read as one.
 *
 * Name the field for accessibility services: `Modifier.semantics { contentDescription = "Weight" }`.
 * Parameters that are not listed here are those of [KuiInput].
 *
 * @param value the number, or `null` for an empty field.
 * @param onValueChange called with another number, or with `null` when the field was emptied.
 *   Update [value] directly in it. If it keeps the old one, the field shows that again.
 * @param modifier applied to the text field.
 * @param range the smallest and the largest number.
 * @param step how much the arrow keys and the buttons add. Typed numbers can be in between.
 * @param format how a number is written when nobody is typing, for example with thousands separators.
 * @param parse reads a text, or returns `null` if it is not a number. It has to read what [format] writes.
 * @param increaseDescription what the button with the plus is called by accessibility services.
 * @param decreaseDescription what the button with the minus is called.
 * @param keyboardOptions keyboard type and IME action.
 * @param onKeyboardAction runs for the IME action and for Enter, after the number was corrected.
 */
@Composable
fun KuiNumberInput(
    value: Double?,
    onValueChange: (Double?) -> Unit,
    modifier: Modifier = Modifier,
    range: ClosedFloatingPointRange<Double> = -Double.MAX_VALUE..Double.MAX_VALUE,
    step: Double = 1.0,
    format: (Double) -> String = ::plainText,
    parse: (String) -> Double? = { it.trim().replace(',', '.').toDoubleOrNull() },
    enabled: Boolean = true,
    readOnly: Boolean = false,
    isError: Boolean = false,
    errorDescription: String = "Invalid number",
    placeholder: String? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    increaseDescription: String = "Increase",
    decreaseDescription: String = "Decrease",
    keyboardOptions: KeyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    onKeyboardAction: KeyboardActionHandler? = null,
    interactionSource: MutableInteractionSource? = null,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val focus = remember { FocusRequester() }
    val number = remember { NumberText(value, format) }
    // Reading the counter runs the effect after each report, also when the caller kept its value.
    number.reports
    SideEffect {
        number.range = range
        number.step = step
        number.format = format
        number.parse = parse
        number.onValueChange = onValueChange
        number.accept(value)
    }
    LaunchedEffect(number) { snapshotFlow { number.state.text.toString() }.collect { number.typed(it) } }
    LaunchedEffect(number, focused) { if (!focused) number.finish() }

    val canChange = enabled && !readOnly
    val onlyCorrects = onKeyboardAction == null &&
        keyboardOptions.imeAction in listOf(ImeAction.Unspecified, ImeAction.Default, ImeAction.Done)
    KuiInput(
        state = number.state,
        modifier = modifier
            .focusRequester(focus)
            .onPreviewKeyEvent { canChange && (number.onKey(it) || onlyCorrects && number.onEnter(it)) },
        enabled = enabled,
        readOnly = readOnly,
        isError = isError,
        errorDescription = errorDescription,
        placeholder = placeholder,
        leadingIcon = leadingIcon,
        trailingIcon = if (readOnly) null else {
            {
                Row {
                    StepButton(-1, number, value, decreaseDescription, enabled, focus)
                    StepButton(1, number, value, increaseDescription, enabled, focus)
                }
            }
        },
        inputTransformation = NumberCharacters,
        keyboardOptions = keyboardOptions,
        onKeyboardAction = { performDefaultAction ->
            number.finish()
            onKeyboardAction?.onKeyboardAction(performDefaultAction) ?: performDefaultAction()
        },
        interactionSource = source,
    )
}

/** Without an exponent, and without a decimal point for whole numbers. */
private fun plainText(value: Double): String {
    val text = value.toString()
    if ('E' !in text && 'e' !in text) return text.removeSuffix(".0")
    val negative = text.startsWith("-")
    val (digits, exponent) = text.removePrefix("-").lowercase().split("e")
    val whole = digits.substringBefore('.')
    val fraction = digits.substringAfter('.', "").trimEnd('0')
    val point = whole.length + exponent.toInt()
    val all = whole + fraction
    val plain = when {
        point <= 0 -> "0." + "0".repeat(-point) + all
        point >= all.length -> all.padEnd(point, '0')
        else -> all.take(point) + "." + all.drop(point)
    }
    return if (negative) "-$plain" else plain
}

/** The text of the field, and the number that it and the caller agree on. */
private class NumberText(value: Double?, var format: (Double) -> String) {
    val state = TextFieldState(value?.let(format).orEmpty())
    var range: ClosedFloatingPointRange<Double> = -Double.MAX_VALUE..Double.MAX_VALUE
    var step = 1.0
    var parse: (String) -> Double? = { null }
    var onValueChange: (Double?) -> Unit = {}

    /** Bumped after each report so that the field recomposes even if the caller kept its old value. */
    var reports by mutableIntStateOf(0)
        private set

    private var shared: Double? = value

    /** What was written here and not by the user. Its number may be rounded, and is not reported. */
    private var written = state.text.toString()

    /** Shows the number of the caller, unless it is the one that was typed. */
    fun accept(value: Double?) {
        if (value == shared) return
        shared = value
        write()
    }

    fun typed(text: String) {
        if (text == written) return
        if (text.isBlank()) return report(null)
        val number = parse(text) ?: return
        if (number in range) report(number)
    }

    /** The user is done typing. */
    fun finish() {
        val text = state.text.toString()
        if (text == written) return
        report(if (text.isBlank()) null else parse(text)?.takeIf { it.isFinite() }?.coerceIn(range) ?: shared)
        write()
    }

    fun canMove(direction: Int, value: Double?): Boolean =
        value == null || if (direction > 0) value < range.endInclusive else value > range.start

    fun move(steps: Int) {
        val text = state.text.toString()
        // From what is typed, also if it is not in the range yet.
        val from = if (text == written) shared else if (text.isBlank()) null else parse(text) ?: shared
        val next = if (from == null) 0.0 else add(from, steps)
        report(next.coerceIn(range))
        write()
    }

    /** With as many decimals as the two numbers have, because ten steps of 0.1 would not be 1. */
    private fun add(from: Double, steps: Int): Double {
        val decimals = maxOf(decimalsOf(from), decimalsOf(step))
        val sum = from + steps * step
        if (decimals > 9) return sum
        val factor = 10.0.pow(decimals)
        return round(sum * factor) / factor
    }

    private fun decimalsOf(value: Double) = plainText(value).substringAfter('.', "").length

    fun onKey(event: KeyEvent): Boolean {
        if (event.isAltPressed || event.isCtrlPressed || event.isMetaPressed) return false
        val steps = when (event.key) {
            Key.DirectionUp -> if (event.isShiftPressed) 10 else 1
            Key.DirectionDown -> if (event.isShiftPressed) -10 else -1
            Key.PageUp -> 10
            Key.PageDown -> -10
            else -> return false
        }
        if (event.type == KeyEventType.KeyDown) move(steps)
        return true
    }

    /** Enter would otherwise also close the on-screen keyboard, and in a browser the field loses the focus with it. */
    fun onEnter(event: KeyEvent): Boolean {
        if (event.key != Key.Enter && event.key != Key.NumPadEnter) return false
        if (event.type == KeyEventType.KeyDown) finish()
        return true
    }

    private fun report(value: Double?) {
        if (value == shared) return
        shared = value
        onValueChange(value)
        reports++
    }

    private fun write() {
        written = shared?.let(format).orEmpty()
        if (state.text.toString() != written) state.setTextAndPlaceCursorAtEnd(written)
    }
}

/** Leaves out letters. Which text is a number is decided later. */
@OptIn(ExperimentalFoundationApi::class) // changes, in older versions of Compose.
private val NumberCharacters = InputTransformation {
    for (index in 0 until changes.changeCount) {
        val range = changes.getRange(index)
        val isNumber = (range.min until range.max).all { asCharSequence()[it].let { char -> char.isDigit() || char in "+-.,'\u2019 \u00A0\u202F" } }
        if (!isNumber) return@InputTransformation revertAllChanges()
    }
}

/**
 * Not a stop for Tab, because the arrow keys do the same. Accessibility services can click it.
 */
@Composable
private fun StepButton(
    direction: Int,
    number: NumberText,
    value: Double?,
    description: String,
    enabled: Boolean,
    focus: FocusRequester,
) {
    val colors = LocalKuiColors.current
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    var pressed by remember { mutableStateOf(false) }
    val canMove = enabled && number.canMove(direction, value)
    val currentCanMove by rememberUpdatedState(canMove)
    val scope = rememberCoroutineScope()
    val isMarked = canMove && (hovered || pressed)
    Box(
        modifier = Modifier
            .layout { measurable, constraints ->
                // The space around what is drawn can be pressed too, but the field does not get larger.
                val button = measurable.measure(constraints.copy(maxHeight = Constraints.Infinity))
                val out = Inset.roundToPx()
                layout(button.width - out, button.height - out * 2) { button.placeRelative(0, -out) }
            }
            .size(LocalKuiControlSizes.current.medium)
            // Merging makes it a node of its own, instead of a part of the text field.
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = description
                if (canMove) onClick { number.move(direction); true } else disabled()
            }
            .hoverable(source, enabled = canMove)
            // Not the text cursor of the field.
            .pointerHoverIcon(PointerIcon.Default)
            .pointerInput(direction, enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown()
                    // Not a click into the text, also at the end of the range.
                    down.consume()
                    if (!currentCanMove) return@awaitEachGesture
                    if (down.type == PointerType.Mouse) focus.requestFocus()
                    pressed = true
                    var repeated = false
                    val repeat = scope.launch {
                        delay(RepeatDelayMillis)
                        while (currentCanMove) {
                            repeated = true
                            number.move(direction)
                            delay(RepeatMillis)
                        }
                    }
                    try {
                        val up = waitForUpOrCancellation()
                        if (up != null) {
                            up.consume()
                            if (!repeated) number.move(direction)
                        }
                    } finally {
                        repeat.cancel()
                        pressed = false
                    }
                }
            }
            .padding(Inset)
            .alpha(if (canMove || !enabled) 1f else 0.5f)
            .background(if (isMarked) colors.accent else Color.Transparent, RoundedCornerShape(LocalKuiRadius.current.sm)),
        contentAlignment = Alignment.Center,
    ) {
        val color = if (isMarked) colors.accentForeground else colors.mutedForeground
        Canvas(Modifier.size(LocalKuiControlSizes.current.icon)) {
            val half = size.width / 4
            val width = 1.5.dp.toPx()
            drawLine(color, center - Offset(half, 0f), center + Offset(half, 0f), width, StrokeCap.Round)
            if (direction > 0) drawLine(color, center - Offset(0f, half), center + Offset(0f, half), width, StrokeCap.Round)
        }
    }
}

private val Inset = 4.dp
