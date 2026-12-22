package dev.kui.screens.settings01

import androidx.compose.runtime.Immutable

/** Everything [SettingsScreen] shows. */
@Immutable
data class SettingsState(
    /** The page that is open. On a phone, null is the list of pages. Where there is room for both, null opens the first one. */
    val section: SettingsSection? = null,
    /** What is saved, or null while it loads. See [loaded]. */
    val account: SettingsAccount? = null,
    /** Why the account could not be loaded. */
    val loadError: String? = null,
    /** What is in the fields, which may not be saved yet. */
    val name: String = "",
    val email: String = "",
    val nameError: String? = null,
    val emailError: String? = null,
    val saveError: String? = null,
    val saving: Boolean = false,
    /** Whether the last change is saved, until the next one. */
    val saved: Boolean = false,
    /** Whether to ask before the account is deleted. */
    val confirmingDelete: Boolean = false,
    val deleting: Boolean = false,
) {
    val hasChanges: Boolean get() = account != null && (name != account.name || email != account.email)
}

@Immutable
data class SettingsAccount(
    val name: String,
    val email: String,
    val notifications: Set<SettingsNotification> = emptySet(),
    val theme: SettingsTheme = SettingsTheme.System,
    val language: String = SettingsLanguages.first(),
    val twoFactor: Boolean = false,
    val devices: List<SettingsDevice> = emptyList(),
)

@Immutable
data class SettingsDevice(
    val id: String,
    val name: String,
    /** Where and when it was used last, such as "Lisbon, yesterday". */
    val lastUsed: String,
    val isPhone: Boolean = false,
    val isThisDevice: Boolean = false,
)

enum class SettingsSection { Profile, Notifications, Appearance, Security }

enum class SettingsTheme { System, Light, Dark }

enum class SettingsNotification(val title: String, val description: String, val byEmail: Boolean) {
    Orders("New orders", "As soon as somebody has paid", byEmail = false),
    Messages("Messages", "When a customer writes to you", byEmail = false),
    Stock("Low stock", "When fewer than 5 of a product are left", byEmail = false),
    Summary("Weekly summary", "Sales and visitors, every Monday", byEmail = true),
    News("Product news", "New features, about once a month", byEmail = true),
}

val SettingsLanguages = listOf("English", "Deutsch", "Español", "Français", "Italiano", "Português")

/** Everything someone can do on [SettingsScreen]. */
sealed interface SettingsEvent {
    data class Open(val section: SettingsSection) : SettingsEvent
    data object Back : SettingsEvent
    data object Retry : SettingsEvent
    data class NameChange(val name: String) : SettingsEvent
    data class EmailChange(val email: String) : SettingsEvent
    data object SaveProfile : SettingsEvent
    data class NotificationChange(val notification: SettingsNotification, val on: Boolean) : SettingsEvent
    data class ThemeChange(val theme: SettingsTheme) : SettingsEvent
    data class LanguageChange(val language: String) : SettingsEvent
    data class TwoFactorChange(val on: Boolean) : SettingsEvent
    data class SignOutDevice(val id: String) : SettingsEvent
    data object SignOut : SettingsEvent
    data object DeleteAccount : SettingsEvent
    data object CancelDelete : SettingsEvent
    data object ConfirmDelete : SettingsEvent
}

/** The state once [account] is there, with its name and email in the fields. */
fun SettingsState.loaded(account: SettingsAccount): SettingsState =
    copy(account = account, loadError = null, name = account.name, email = account.email)

/**
 * The state after [event]. Switches and choices change at once. After [SettingsEvent.SaveProfile], [SettingsState.saving]
 * says whether the fields are valid and can be sent.
 *
 * ```
 * fun onEvent(event: SettingsEvent) {
 *     state = state.after(event)
 *     if (event == SettingsEvent.SaveProfile && state.saving) viewModelScope.launch { state = save(state) }
 * }
 * ```
 */
fun SettingsState.after(event: SettingsEvent): SettingsState = when (event) {
    is SettingsEvent.Open -> copy(section = event.section)
    SettingsEvent.Back -> copy(section = null)
    SettingsEvent.Retry -> copy(loadError = null)
    is SettingsEvent.NameChange -> copy(name = event.name, nameError = null, saveError = null, saved = false)
    is SettingsEvent.EmailChange -> copy(email = event.email, emailError = null, saveError = null, saved = false)
    SettingsEvent.SaveProfile -> {
        val nameError = if (name.isBlank()) "Enter your name" else null
        val emailError = if (email.trim().matches(Regex("""\S+@\S+\.\S+"""))) null else "This does not look like an email address"
        copy(nameError = nameError, emailError = emailError, saveError = null, saving = nameError == null && emailError == null)
    }
    is SettingsEvent.NotificationChange -> changeAccount {
        copy(notifications = if (event.on) notifications + event.notification else notifications - event.notification)
    }
    is SettingsEvent.ThemeChange -> changeAccount { copy(theme = event.theme) }
    is SettingsEvent.LanguageChange -> changeAccount { copy(language = event.language) }
    is SettingsEvent.TwoFactorChange -> changeAccount { copy(twoFactor = event.on) }
    is SettingsEvent.SignOutDevice -> changeAccount { copy(devices = devices.filter { it.id != event.id }) }
    SettingsEvent.DeleteAccount -> copy(confirmingDelete = true)
    SettingsEvent.CancelDelete -> copy(confirmingDelete = false)
    SettingsEvent.ConfirmDelete -> copy(deleting = true)
    SettingsEvent.SignOut -> this
}

private fun SettingsState.changeAccount(change: SettingsAccount.() -> SettingsAccount) = copy(account = account?.change())
