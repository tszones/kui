package dev.kui.screens.login01

import androidx.compose.runtime.Immutable

/** Everything [LoginScreen] shows. */
@Immutable
data class LoginState(
    val step: LoginStep = LoginStep.Password,
    val email: String = "",
    val password: String = "",
    val code: String = "",
    val emailError: String? = null,
    val passwordError: String? = null,
    val codeError: String? = null,
    /** What went wrong and belongs to no field, such as a lost connection. */
    val message: String? = null,
    /** What the app is working on, such as [LoginEvent.SignIn]. Its button shows it, and the others wait. */
    val loading: LoginEvent? = null,
    /** Seconds until another code can be sent, or 0. */
    val resendIn: Int = 0,
) {
    /** Without the password, because states end up in logs. */
    override fun toString() = "LoginState(step=$step, loading=$loading, message=$message)"
}

enum class LoginStep { Password, Code }

enum class LoginProvider { Google, Apple, GitHub }

/** Everything someone can do on [LoginScreen]. */
sealed interface LoginEvent {
    data class EmailChange(val email: String) : LoginEvent
    class PasswordChange(val password: String) : LoginEvent
    class CodeChange(val code: String) : LoginEvent
    data object SignIn : LoginEvent
    data class SignInWith(val provider: LoginProvider) : LoginEvent
    data object Verify : LoginEvent
    data object ResendCode : LoginEvent
    data object Back : LoginEvent
    data object ForgotPassword : LoginEvent
    data object SignUp : LoginEvent
}

const val LoginCodeLength = 6

/**
 * The state after [event]: takes over what was typed, and checks it before it is sent. When [LoginState.loading] is
 * [event] afterwards, everything is valid and the request can start.
 *
 * ```
 * fun onEvent(event: LoginEvent) {
 *     state = state.after(event)
 *     if (state.loading == event) viewModelScope.launch { state = send(event) }
 * }
 * ```
 */
fun LoginState.after(event: LoginEvent): LoginState = when (event) {
    is LoginEvent.EmailChange -> copy(email = event.email, emailError = null, message = null)
    is LoginEvent.PasswordChange -> copy(password = event.password, passwordError = null, message = null)
    is LoginEvent.CodeChange -> copy(code = event.code, codeError = null, message = null)
    LoginEvent.SignIn -> {
        val emailError = when {
            email.isBlank() -> "Enter your email"
            !email.trim().matches(Regex("""\S+@\S+\.\S+""")) -> "This does not look like an email address"
            else -> null
        }
        val passwordError = if (password.isEmpty()) "Enter your password" else null
        val valid = emailError == null && passwordError == null
        copy(emailError = emailError, passwordError = passwordError, message = null, loading = event.takeIf { valid })
    }
    LoginEvent.Verify -> {
        val codeError = if (code.length < LoginCodeLength) "Enter all $LoginCodeLength digits" else null
        copy(codeError = codeError, message = null, loading = event.takeIf { codeError == null })
    }
    LoginEvent.ResendCode -> copy(code = "", codeError = null, message = null, loading = event)
    is LoginEvent.SignInWith -> copy(emailError = null, passwordError = null, message = null, loading = event)
    LoginEvent.Back -> copy(step = LoginStep.Password, code = "", codeError = null, message = null, loading = null)
    LoginEvent.ForgotPassword, LoginEvent.SignUp -> this
}
