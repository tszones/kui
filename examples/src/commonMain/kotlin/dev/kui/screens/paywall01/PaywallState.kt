package dev.kui.screens.paywall01

import androidx.compose.runtime.Immutable

/** Everything [PaywallScreen] shows. */
@Immutable
data class PaywallState(
    /** Null while the prices load. They have to come from the store, which knows the currency and the taxes. */
    val plans: List<PaywallPlan>? = null,
    /** Why the prices could not be loaded. */
    val loadError: String? = null,
    /** Null is the first plan. */
    val selectedId: String? = null,
    /** What the app is working on: [PaywallEvent.Subscribe] or [PaywallEvent.Restore]. */
    val loading: PaywallEvent? = null,
    /** What went wrong with the payment. */
    val message: String? = null,
) {
    val selected: PaywallPlan? get() = plans?.find { it.id == selectedId } ?: plans?.firstOrNull()
}

@Immutable
data class PaywallPlan(
    val id: String,
    val name: String,
    /** With the currency and how often, such as "$96 a year". */
    val price: String,
    /** Such as "$8 a month". */
    val detail: String? = null,
    /** Such as "Save 33%". */
    val badge: String? = null,
    /** Such as 14 days, or 0. */
    val freeDays: Int = 0,
)

/** Everything someone can do on [PaywallScreen]. */
sealed interface PaywallEvent {
    data class Select(val id: String) : PaywallEvent
    data object Subscribe : PaywallEvent
    data object Restore : PaywallEvent
    data object Close : PaywallEvent
    data object Reload : PaywallEvent
    data object OpenTerms : PaywallEvent
    data object OpenPrivacy : PaywallEvent
}

/**
 * The state after [event]. When [PaywallState.loading] is [event] afterwards, start the payment of
 * [PaywallState.selected], or look for an earlier one.
 *
 * ```
 * fun onEvent(event: PaywallEvent) {
 *     state = state.after(event)
 *     if (state.loading == event) viewModelScope.launch { state = pay(event) }
 * }
 * ```
 */
fun PaywallState.after(event: PaywallEvent): PaywallState = when (event) {
    is PaywallEvent.Select -> copy(selectedId = event.id, message = null)
    PaywallEvent.Subscribe -> if (selected == null) this else copy(loading = event, message = null)
    PaywallEvent.Restore -> copy(loading = event, message = null)
    PaywallEvent.Reload -> copy(loadError = null)
    PaywallEvent.Close, PaywallEvent.OpenTerms, PaywallEvent.OpenPrivacy -> this
}
