package dev.kui.screens.onboarding01

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.field.KuiField
import dev.kui.components.input.KuiInput
import dev.kui.components.item.KuiItem
import dev.kui.components.item.KuiItemDescription
import dev.kui.components.item.KuiItemGroup
import dev.kui.components.item.KuiItemTitle
import dev.kui.components.progress.KuiProgress
import dev.kui.components.switch.KuiSwitch
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.components.toggle.KuiToggle
import dev.kui.components.toggle.KuiToggleVariant
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiMotion

/**
 * A few questions before the app opens for the first time, one at a time. The buttons stay at the bottom of a phone,
 * above the keyboard, and are below the question in a wider window.
 *
 * The screen keeps nothing itself. Give it the [state] after every [onEvent], see [after]. On Android, handle the back
 * gesture after the first step: `BackHandler(state.step.ordinal > 0) { onEvent(OnboardingEvent.Back) }`.
 */
@Composable
fun OnboardingScreen(
    state: OnboardingState,
    onEvent: (OnboardingEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalKuiColors.current
    val motion = LocalKuiMotion.current
    val forward = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1
    val steps = OnboardingStep.entries.size
    BoxWithConstraints(modifier.fillMaxSize().background(colors.background).windowInsetsPadding(WindowInsets.safeDrawing)) {
        val wide = maxWidth >= 600.dp
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp).padding(top = if (wide && maxHeight >= 640.dp) 96.dp else 0.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                KuiText("Step ${state.step.ordinal + 1} of $steps", Modifier.weight(1f), color = colors.mutedForeground)
                KuiButton({ onEvent(OnboardingEvent.Skip) }, variant = KuiButtonVariant.Link, enabled = !state.saving) { KuiButtonText("Skip") }
            }
            KuiProgress((state.step.ordinal + 1f) / steps, Modifier.widthIn(max = 480.dp).semantics { contentDescription = "Progress" })
            AnimatedContent(
                targetState = state.step,
                modifier = Modifier.weight(1f, fill = !wide).widthIn(max = 480.dp).fillMaxWidth(),
                transitionSpec = {
                    val direction = if (targetState > initialState) forward else -forward
                    fadeIn(tween(motion.baseMillis)) + slideInHorizontally(tween(motion.baseMillis)) { direction * it / 12 } togetherWith
                        fadeOut(tween(motion.fastMillis))
                },
                label = "onboarding",
            ) { step ->
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    when (step) {
                        OnboardingStep.Shop -> ShopStep(state, onEvent)
                        OnboardingStep.Products -> ProductsStep(state, onEvent)
                        OnboardingStep.Notifications -> NotificationsStep(state, onEvent)
                    }
                }
            }
            if (state.message != null) {
                KuiText(state.message, Modifier.widthIn(max = 480.dp).fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, color = colors.destructive)
            }
            Row(Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (state.step.ordinal > 0) {
                    KuiButton({ onEvent(OnboardingEvent.Back) }, variant = KuiButtonVariant.Outline, enabled = !state.saving) { KuiButtonText("Back") }
                }
                KuiButton({ onEvent(OnboardingEvent.Next) }, Modifier.weight(1f), loading = state.saving) {
                    KuiButtonText(if (state.step.ordinal == steps - 1) "Open my shop" else "Continue")
                }
            }
        }
    }
}

@Composable
private fun ShopStep(state: OnboardingState, onEvent: (OnboardingEvent) -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(state.shopNameError) { if (state.shopNameError != null) focus.requestFocus() }
    Question("What is your shop called?", "Customers see this name on receipts and at the top of your page.")
    KuiField("Shop name", error = state.shopNameError) { field ->
        KuiInput(
            value = state.shopName,
            onValueChange = { onEvent(OnboardingEvent.ShopNameChange(it)) },
            modifier = field.focusRequester(focus),
            isError = state.shopNameError != null,
            placeholder = "Harbor Goods",
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
            onKeyboardAction = { onEvent(OnboardingEvent.Next) },
        )
    }
}

@Composable
private fun ProductsStep(state: OnboardingState, onEvent: (OnboardingEvent) -> Unit) {
    Question("What do you sell?", "We set up categories and shipping to match. Choose as many as you like.")
    FlowRow(
        modifier = Modifier.semantics { contentDescription = "What you sell" },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (product in OnboardingProducts) {
            KuiToggle(
                checked = product in state.sells,
                onCheckedChange = { onEvent(OnboardingEvent.SellsChange(product, it)) },
                label = product,
                variant = KuiToggleVariant.Outline,
            )
        }
    }
    Box(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        if (state.sellsError != null) KuiText(state.sellsError, color = LocalKuiColors.current.destructive)
    }
}

@Composable
private fun NotificationsStep(state: OnboardingState, onEvent: (OnboardingEvent) -> Unit) {
    Question("Hear about every order", "A short message as soon as somebody has paid, and nothing else.")
    KuiItemGroup {
        KuiItem(
            checked = state.notifications,
            onCheckedChange = { onEvent(OnboardingEvent.NotificationsChange(it)) },
            trailing = { KuiSwitch(state.notifications, onCheckedChange = null) },
        ) {
            KuiItemTitle("New orders")
            KuiItemDescription("You can turn this off in the settings")
        }
    }
}

@Composable
private fun Question(title: String, description: String) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        KuiText(title, Modifier.semantics { heading() }, KuiTextVariant.Display)
        KuiText(description, color = LocalKuiColors.current.mutedForeground)
    }
}
