package dev.kui.screens.onboarding01

import androidx.compose.runtime.Immutable

/** Everything [OnboardingScreen] shows. */
@Immutable
data class OnboardingState(
    val step: OnboardingStep = OnboardingStep.Shop,
    val shopName: String = "",
    val shopNameError: String? = null,
    val sells: Set<String> = emptySet(),
    val sellsError: String? = null,
    val notifications: Boolean = true,
    /** Whether the answers are being sent, after the last step. */
    val saving: Boolean = false,
    val message: String? = null,
)

enum class OnboardingStep { Shop, Products, Notifications }

/** What a shop can sell. */
val OnboardingProducts = listOf("Clothes", "Jewelry", "Ceramics", "Prints and art", "Food", "Plants", "Books", "Something else")

/** Everything someone can do on [OnboardingScreen]. */
sealed interface OnboardingEvent {
    data class ShopNameChange(val name: String) : OnboardingEvent
    data class SellsChange(val product: String, val on: Boolean) : OnboardingEvent
    data class NotificationsChange(val on: Boolean) : OnboardingEvent
    data object Next : OnboardingEvent
    data object Back : OnboardingEvent
    data object Skip : OnboardingEvent
}

/**
 * The state after [event]. After the last step, [OnboardingState.saving] is true and the answers can be sent.
 *
 * ```
 * fun onEvent(event: OnboardingEvent) {
 *     state = state.after(event)
 *     if (event == OnboardingEvent.Next && state.saving) viewModelScope.launch { save(state) }
 * }
 * ```
 */
fun OnboardingState.after(event: OnboardingEvent): OnboardingState = when (event) {
    is OnboardingEvent.ShopNameChange -> copy(shopName = event.name, shopNameError = null)
    is OnboardingEvent.SellsChange -> copy(sells = if (event.on) sells + event.product else sells - event.product, sellsError = null)
    is OnboardingEvent.NotificationsChange -> copy(notifications = event.on)
    OnboardingEvent.Next -> when {
        step == OnboardingStep.Shop && shopName.isBlank() -> copy(shopNameError = "Give your shop a name. You can change it later.")
        step == OnboardingStep.Products && sells.isEmpty() -> copy(sellsError = "Choose at least one")
        step == OnboardingStep.entries.last() -> copy(saving = true, message = null)
        else -> copy(step = OnboardingStep.entries[step.ordinal + 1])
    }
    OnboardingEvent.Back -> copy(step = OnboardingStep.entries[(step.ordinal - 1).coerceAtLeast(0)], message = null)
    OnboardingEvent.Skip -> this
}
