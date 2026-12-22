package dev.kui.screens.signup01

import androidx.compose.runtime.Immutable

/** Everything [SignUpScreen] shows. */
@Immutable
data class SignUpState(
    val step: SignUpStep = SignUpStep.Form,
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val nameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    /** What went wrong and belongs to no field, such as a lost connection. */
    val message: String? = null,
    /** What the app is working on, such as [SignUpEvent.Create]. Its button shows it, and the others wait. */
    val loading: SignUpEvent? = null,
    /** Seconds until another email can be sent, or 0. */
    val resendIn: Int = 0,
) {
    /** Without the password, because states end up in logs. */
    override fun toString() = "SignUpState(step=$step, loading=$loading, message=$message)"
}

/** [Sent] says to open the link in an email. */
enum class SignUpStep { Form, Sent }

/** Everything someone can do on [SignUpScreen]. */
sealed interface SignUpEvent {
    data class NameChange(val name: String) : SignUpEvent
    data class EmailChange(val email: String) : SignUpEvent
    class PasswordChange(val password: String) : SignUpEvent
    data object Create : SignUpEvent
    data object ResendEmail : SignUpEvent
    data object Back : SignUpEvent
    data object SignIn : SignUpEvent
    data object OpenTerms : SignUpEvent
    data object OpenPrivacy : SignUpEvent
}

const val SignUpPasswordLength = 8

/**
 * The state after [event]: takes over what was typed, and checks it before it is sent. When [SignUpState.loading] is
 * [event] afterwards, everything is valid and the request can start.
 *
 * ```
 * fun onEvent(event: SignUpEvent) {
 *     state = state.after(event)
 *     if (state.loading == event) viewModelScope.launch { state = send(event) }
 * }
 * ```
 */
fun SignUpState.after(event: SignUpEvent): SignUpState = when (event) {
    is SignUpEvent.NameChange -> copy(name = event.name, nameError = null, message = null)
    is SignUpEvent.EmailChange -> copy(email = event.email, emailError = null, message = null)
    is SignUpEvent.PasswordChange -> copy(password = event.password, passwordError = null, message = null)
    SignUpEvent.Create -> {
        val nameError = if (name.isBlank()) "Enter your name" else null
        val emailError = when {
            email.isBlank() -> "Enter your email"
            !email.trim().matches(Regex("""\S+@\S+\.\S+""")) -> "This does not look like an email address"
            else -> null
        }
        val passwordError = if (password.length < SignUpPasswordLength) "Use at least $SignUpPasswordLength characters" else null
        val valid = nameError == null && emailError == null && passwordError == null
        copy(nameError = nameError, emailError = emailError, passwordError = passwordError, message = null, loading = event.takeIf { valid })
    }
    SignUpEvent.ResendEmail -> copy(message = null, loading = event)
    SignUpEvent.Back -> copy(step = SignUpStep.Form, message = null, loading = null)
    SignUpEvent.SignIn, SignUpEvent.OpenTerms, SignUpEvent.OpenPrivacy -> this
}
