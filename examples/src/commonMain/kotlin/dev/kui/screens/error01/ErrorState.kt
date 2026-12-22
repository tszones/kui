package dev.kui.screens.error01

import androidx.compose.runtime.Immutable

/** Everything [ErrorScreen] shows. */
@Immutable
data class ErrorState(
    val problem: ErrorProblem = ErrorProblem.Server,
    /** What the support can look up, such as "7F3A-91C2". */
    val code: String? = null,
    /** Whether the app is trying again. */
    val retrying: Boolean = false,
    /** How often it tried without success, so that people see that something happened. */
    val attempts: Int = 0,
)

enum class ErrorProblem(val title: String, val description: String, val canRetry: Boolean) {
    Offline("You are offline", "Check your connection. What you changed is on this device and is sent once you are back.", canRetry = true),
    Server("This did not work", "The problem is on our side. Try again in a moment.", canRetry = true),
    NotFound("This page is gone", "It was moved or deleted, or the link is wrong.", canRetry = false),
    NoAccess("You cannot open this", "Ask the owner of the shop to give you access.", canRetry = false),
}

/** Everything someone can do on [ErrorScreen]. */
enum class ErrorEvent { Retry, GoHome, CopyCode }

/** The state after [event]. While [ErrorState.retrying] is true, try again, and use [failed] if that did not help. */
fun ErrorState.after(event: ErrorEvent): ErrorState = if (event == ErrorEvent.Retry) copy(retrying = true) else this

/** The state after another try without success. */
fun ErrorState.failed(problem: ErrorProblem = this.problem, code: String? = this.code): ErrorState =
    ErrorState(problem, code, attempts = attempts + 1)
