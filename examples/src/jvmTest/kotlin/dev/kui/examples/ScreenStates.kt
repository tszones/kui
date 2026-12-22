package dev.kui.examples

import dev.kui.previews.ExampleAccount
import dev.kui.previews.ExampleShop
import dev.kui.previews.exampleReport
import dev.kui.screens.dashboard01.DashboardRange
import dev.kui.screens.dashboard01.DashboardReport
import dev.kui.screens.dashboard01.DashboardScreen
import dev.kui.screens.login01.LoginEvent
import dev.kui.screens.login01.LoginProvider
import dev.kui.screens.login01.LoginScreen
import dev.kui.screens.login01.LoginState
import dev.kui.screens.login01.LoginStep
import dev.kui.screens.login01.after
import dev.kui.screens.settings01.SettingsEvent
import dev.kui.screens.settings01.SettingsScreen
import dev.kui.screens.settings01.SettingsSection
import dev.kui.screens.settings01.SettingsState
import dev.kui.screens.settings01.after
import dev.kui.screens.settings01.loaded

/** What a screen looks like when something is missing, wrong, or not there yet. The rest is in [ScreenPreviews]. */
val ScreenStates: List<Example> = listOf(
    Example("login-01-invalid") { LoginScreen(LoginState(email = "maya@harbor").after(LoginEvent.SignIn), {}) },
    Example("login-01-loading") { LoginScreen(LoginState(email = "maya@harbor.app", password = "correct horse", loading = LoginEvent.SignIn), {}) },
    Example("login-01-provider") { LoginScreen(LoginState(loading = LoginEvent.SignInWith(LoginProvider.Google)), {}) },
    Example("login-01-offline") {
        LoginScreen(LoginState(email = "maya@harbor.app", password = "correct horse", message = "There is no connection. Check your network and try again."), {})
    },
    Example("login-01-code") { LoginScreen(LoginState(LoginStep.Code, email = "maya@harbor.app", code = "482", resendIn = 24), {}) },
    Example("login-01-wrong-code") { LoginScreen(LoginState(LoginStep.Code, email = "maya@harbor.app", codeError = "This code is wrong or too old"), {}) },

    *SettingsSection.entries.map { Example("settings-01-${it.name.lowercase()}") { SettingsScreen(settings.copy(section = it), {}) } }.toTypedArray(),
    Example("settings-01-invalid") { SettingsScreen(settings.copy(section = SettingsSection.Profile, name = "", email = "maya@").after(SettingsEvent.SaveProfile), {}) },
    Example("settings-01-saved") { SettingsScreen(settings.copy(section = SettingsSection.Profile, saved = true), {}) },
    Example("settings-01-delete") { SettingsScreen(settings.copy(section = SettingsSection.Security, confirmingDelete = true), {}) },
    Example("settings-01-loading") { SettingsScreen(SettingsState(), {}) },
    Example("settings-01-offline") {
        SettingsScreen(SettingsState(section = SettingsSection.Profile, loadError = "Your settings could not be loaded. Check your connection."), {})
    },
    Example("dashboard-01-week") { DashboardScreen(ExampleShop.copy(range = DashboardRange.Week, report = exampleReport(DashboardRange.Week)), {}) },
    Example("dashboard-01-loading") { DashboardScreen(ExampleShop.copy(report = null), {}) },
    Example("dashboard-01-empty") { DashboardScreen(ExampleShop.copy(newOrders = 0, report = DashboardReport(emptyList(), emptyList(), emptyList(), emptyList())), {}) },
    Example("dashboard-01-offline") { DashboardScreen(ExampleShop.copy(error = "The numbers could not be loaded. Check your connection."), {}) },
)

private val settings = SettingsState().loaded(ExampleAccount)
