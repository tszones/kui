package dev.kui.examples

import dev.kui.previews.ExampleAccount
import dev.kui.previews.ExampleConversations
import dev.kui.previews.ExampleOrders
import dev.kui.previews.ExamplePlans
import dev.kui.previews.ExampleProfile
import dev.kui.previews.ExampleShop
import dev.kui.previews.exampleReport
import dev.kui.screens.chat01.ChatEvent
import dev.kui.screens.chat01.ChatMessageStatus
import dev.kui.screens.chat01.ChatScreen
import dev.kui.screens.chat01.ChatState
import dev.kui.screens.chat01.after
import dev.kui.screens.chat01.withConversation
import dev.kui.screens.chat01.withMessage
import dev.kui.screens.dashboard01.DashboardRange
import dev.kui.screens.dashboard01.DashboardReport
import dev.kui.screens.dashboard01.DashboardScreen
import dev.kui.screens.empty01.EmptyEvent
import dev.kui.screens.empty01.EmptyScreen
import dev.kui.screens.empty01.EmptyState
import dev.kui.screens.empty01.after
import dev.kui.screens.error01.ErrorProblem
import dev.kui.screens.error01.ErrorScreen
import dev.kui.screens.error01.ErrorState
import dev.kui.screens.login01.LoginEvent
import dev.kui.screens.login01.LoginProvider
import dev.kui.screens.login01.LoginScreen
import dev.kui.screens.login01.LoginState
import dev.kui.screens.login01.LoginStep
import dev.kui.screens.login01.after
import dev.kui.screens.onboarding01.OnboardingEvent
import dev.kui.screens.onboarding01.OnboardingScreen
import dev.kui.screens.onboarding01.OnboardingState
import dev.kui.screens.onboarding01.OnboardingStep
import dev.kui.screens.onboarding01.after
import dev.kui.screens.orders01.OrderStatus
import dev.kui.screens.orders01.OrdersEvent
import dev.kui.screens.orders01.OrdersScreen
import dev.kui.screens.orders01.OrdersState
import dev.kui.screens.orders01.after
import dev.kui.screens.paywall01.PaywallEvent
import dev.kui.screens.paywall01.PaywallScreen
import dev.kui.screens.paywall01.PaywallState
import dev.kui.screens.paywall01.after
import dev.kui.screens.profile01.Profile
import dev.kui.screens.profile01.ProfileEvent
import dev.kui.screens.profile01.ProfileScreen
import dev.kui.screens.profile01.ProfileState
import dev.kui.screens.profile01.after
import dev.kui.screens.settings01.SettingsEvent
import dev.kui.screens.settings01.SettingsScreen
import dev.kui.screens.settings01.SettingsSection
import dev.kui.screens.settings01.SettingsState
import dev.kui.screens.settings01.after
import dev.kui.screens.settings01.loaded
import dev.kui.screens.signup01.SignUpEvent
import dev.kui.screens.signup01.SignUpScreen
import dev.kui.screens.signup01.SignUpState
import dev.kui.screens.signup01.SignUpStep
import dev.kui.screens.signup01.after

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

    Example("signup-01-invalid") { SignUpScreen(SignUpState(name = "Maya Chen", email = "maya", password = "horse").after(SignUpEvent.Create), {}) },
    Example("signup-01-loading") { SignUpScreen(SignUpState(name = "Maya Chen", email = "maya@harbor.app", password = "correct horse").after(SignUpEvent.Create), {}) },
    Example("signup-01-offline") { SignUpScreen(SignUpState(name = "Maya Chen", message = "There is no connection. Check your network and try again."), {}) },
    Example("signup-01-sent") { SignUpScreen(SignUpState(SignUpStep.Sent, email = "maya@harbor.app", resendIn = 24), {}) },

    *SettingsSection.entries.map { Example("settings-01-${it.name.lowercase()}") { SettingsScreen(settings.copy(section = it), {}) } }.toTypedArray(),
    Example("settings-01-invalid") { SettingsScreen(settings.copy(section = SettingsSection.Profile, name = "", email = "maya@").after(SettingsEvent.SaveProfile), {}) },
    Example("settings-01-saved") { SettingsScreen(settings.copy(section = SettingsSection.Profile, saved = true), {}) },
    Example("settings-01-delete") { SettingsScreen(settings.copy(section = SettingsSection.Security, confirmingDelete = true), {}) },
    Example("settings-01-loading") { SettingsScreen(SettingsState(), {}) },
    Example("settings-01-offline") {
        SettingsScreen(SettingsState(section = SettingsSection.Profile, loadError = "Your settings could not be loaded. Check your connection."), {})
    },

    Example("chat-01-list") { ChatScreen(ChatState(ExampleConversations), {}) },
    Example("chat-01-sending") { ChatScreen(chat.after(ChatEvent.Send("You are welcome. Tell Leela hello from us!")), {}) },
    Example("chat-01-failed") {
        ChatScreen(chat.after(ChatEvent.Send("You are welcome!")).run { withMessage("priya", open!!.messages.last().id) { copy(status = ChatMessageStatus.Failed) } }, {})
    },
    Example("chat-01-typing") { ChatScreen(chat.withConversation("priya") { copy(isTyping = true, draft = "One more thing:\nThe mug comes in a box of its own.") }, {}) },
    Example("chat-01-search") { ChatScreen(ChatState(ExampleConversations, search = "mug"), {}) },
    Example("chat-01-nothing-found") { ChatScreen(ChatState(ExampleConversations, search = "teapot"), {}) },
    Example("chat-01-loading") { ChatScreen(ChatState(), {}) },
    Example("chat-01-empty") { ChatScreen(ChatState(emptyList()), {}) },
    Example("chat-01-offline") { ChatScreen(ChatState(loadError = "Your messages could not be loaded. Check your connection."), {}) },

    Example("dashboard-01-week") { DashboardScreen(ExampleShop.copy(range = DashboardRange.Week, report = exampleReport(DashboardRange.Week)), {}) },
    Example("dashboard-01-loading") { DashboardScreen(ExampleShop.copy(report = null), {}) },
    Example("dashboard-01-empty") { DashboardScreen(ExampleShop.copy(newOrders = 0, report = DashboardReport(emptyList(), emptyList(), emptyList(), emptyList())), {}) },
    Example("dashboard-01-offline") { DashboardScreen(ExampleShop.copy(error = "The numbers could not be loaded. Check your connection."), {}) },

    Example("orders-01-open") { OrdersScreen(orders, {}) },
    Example("orders-01-refund") { OrdersScreen(orders.after(OrdersEvent.Refund), {}) },
    Example("orders-01-failed") { OrdersScreen(orders.copy(message = "Order #2048 could not be changed. Check your connection."), {}) },
    Example("orders-01-shipping") { OrdersScreen(orders.after(OrdersEvent.MarkShipped), {}) },
    Example("orders-01-nothing-found") { OrdersScreen(OrdersState(ExampleOrders, search = "ana", filter = OrderStatus.Refunded), {}) },
    Example("orders-01-loading") { OrdersScreen(OrdersState(), {}) },
    Example("orders-01-empty") { OrdersScreen(OrdersState(emptyList()), {}) },
    Example("orders-01-offline") { OrdersScreen(OrdersState(loadError = "Your orders could not be loaded. Check your connection."), {}) },

    Example("profile-01-edit") { ProfileScreen(profile.after(ProfileEvent.Edit), {}) },
    Example("profile-01-invalid") {
        ProfileScreen(profile.after(ProfileEvent.Edit).after(ProfileEvent.NameChange("")).after(ProfileEvent.WebsiteChange("harbor")).after(ProfileEvent.Save), {})
    },
    Example("profile-01-new") { ProfileScreen(ProfileState(Profile("Ana Lima", "", "", "", "", "December 2026")), {}) },
    Example("profile-01-loading") { ProfileScreen(ProfileState(), {}) },
    Example("profile-01-offline") { ProfileScreen(ProfileState(loadError = "Your profile could not be loaded. Check your connection."), {}) },

    Example("onboarding-01-invalid") { OnboardingScreen(OnboardingState().after(OnboardingEvent.Next), {}) },
    Example("onboarding-01-products") { OnboardingScreen(OnboardingState(OnboardingStep.Products, sells = setOf("Ceramics", "Clothes")), {}) },
    Example("onboarding-01-notifications") { OnboardingScreen(OnboardingState(OnboardingStep.Notifications), {}) },
    Example("onboarding-01-offline") { OnboardingScreen(OnboardingState(OnboardingStep.Notifications, message = "There is no connection. Try again."), {}) },

    Example("paywall-01-failed") { PaywallScreen(PaywallState(ExamplePlans, selectedId = "month", message = "The payment did not go through. You have not been charged."), {}) },
    Example("paywall-01-paying") { PaywallScreen(PaywallState(ExamplePlans).after(PaywallEvent.Subscribe), {}) },
    Example("paywall-01-loading") { PaywallScreen(PaywallState(), {}) },
    Example("paywall-01-offline") { PaywallScreen(PaywallState(loadError = "The prices could not be loaded. Check your connection."), {}) },

    Example("empty-01-loading") { EmptyScreen(EmptyState().after(EmptyEvent.Import), {}) },
    Example("empty-01-failed") { EmptyScreen(EmptyState(message = "This file has no products in it."), {}) },

    *ErrorProblem.entries.map { Example("error-01-${it.name.lowercase()}") { ErrorScreen(ErrorState(it), {}) } }.toTypedArray(),
    Example("error-01-again") { ErrorScreen(ErrorState(code = "7F3A-91C2", attempts = 2), {}) },
)

private val chat = ChatState(ExampleConversations, openId = "priya")

private val orders = OrdersState(ExampleOrders, openNumber = "#2048")

private val profile = ProfileState(ExampleProfile)

private val settings = SettingsState().loaded(ExampleAccount)
