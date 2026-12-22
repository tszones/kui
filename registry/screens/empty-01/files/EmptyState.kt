package dev.kui.screens.empty01

import androidx.compose.runtime.Immutable

/** Everything [EmptyScreen] shows. */
@Immutable
data class EmptyState(
    val title: String = "Add your first product",
    val description: String = "A photo, a name, and a price are enough to start.",
    val action: String = "Add a product",
    /** Another way to begin, or null. */
    val otherAction: String? = "Import from a file",
    /** What the app is working on. Its button shows it, and the other one waits. */
    val loading: EmptyEvent? = null,
    /** What went wrong. */
    val message: String? = null,
)

/** Everything someone can do on [EmptyScreen]. */
enum class EmptyEvent { Add, Import }

/** The state after [event], which is what the app is working on from then on. Set [EmptyState.loading] to null when it is done. */
fun EmptyState.after(event: EmptyEvent): EmptyState = copy(loading = event, message = null)
