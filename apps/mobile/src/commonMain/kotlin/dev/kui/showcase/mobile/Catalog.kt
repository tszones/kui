package dev.kui.showcase.mobile

import androidx.compose.runtime.Composable
import dev.kui.showcase.mobile.examples.*
import dev.kui.showcase.mobile.screens.ComponentScreen
import dev.kui.showcase.mobile.screens.MembersScreen
import dev.kui.showcase.mobile.screens.SettingsScreen
import dev.kui.showcase.mobile.screens.SignInScreen

/** A page that the home screen links to. */
internal sealed class Destination(val name: String) {
    val slug: String = name.lowercase().replace(' ', '-')

    @Composable
    abstract fun Content(state: ShowcaseState)
}

/** A component and its examples, which the page shows one at a time. */
internal class ComponentPage(
    name: String,
    val examples: List<@Composable () -> Unit>,
) : Destination(name) {
    @Composable
    override fun Content(state: ShowcaseState) = ComponentScreen(this, state)
}

/** A complete screen built from several components. */
internal class ScreenPage(
    name: String,
    val screen: @Composable (Destination, ShowcaseState) -> Unit,
) : Destination(name) {
    @Composable
    override fun Content(state: ShowcaseState) = screen(this, state)
}

private fun component(name: String, vararg examples: @Composable () -> Unit) =
    ComponentPage(name, examples.toList())

/** To add a component, add a line here. The home screen, search, and page follow from it. */
internal val Components: List<ComponentPage> = listOf(
    component("Alert", { AlertDefault() }, { AlertDestructive() }, { AlertRetry() }),
    component("Badge", { BadgeVariants() }, { BadgeOrders() }),
    component("Button", { ButtonVariants() }, { ButtonSizes() }, { ButtonIcons() }, { ButtonLoading() }, { ButtonDisabled() }),
    component("Card", { CardProject() }, { CardPlan() }, { CardInvitation() }),
    component("Checkbox", { CheckboxTerms() }, { CheckboxTasks() }, { CheckboxStates() }),
    component("Icon Button", { IconButtonVariants() }, { IconButtonSizes() }, { IconButtonStepper() }, { IconButtonStates() }),
    component("Input", { InputDefault() }, { InputIcons() }, { InputError() }, { InputAddress() }, { InputStates() }),
    component("Label", { LabelField() }, { LabelChoice() }),
    component("Password Input", { PasswordReveal() }, { PasswordChange() }),
    component("Progress", { ProgressUpload() }, { ProgressStorage() }),
    component("Radio Group", { RadioShipping() }, { RadioPlans() }, { RadioStates() }),
    component("Separator", { SeparatorHorizontal() }, { SeparatorVertical() }),
    component("Skeleton", { SkeletonPeople() }, { SkeletonArticle() }),
    component("Spinner", { SpinnerSizes() }, { SpinnerStatus() }),
    component("Surface", { SurfaceDefault() }, { SurfaceColors() }),
    component("Switch", { SwitchSingle() }, { SwitchList() }, { SwitchStates() }),
    component("Text", { TextVariants() }, { TextArticle() }),
    component("Textarea", { TextareaFeedback() }, { TextareaLimit() }, { TextareaStates() }),
)

internal val Screens: List<ScreenPage> = listOf(
    ScreenPage("Sign in") { page, state -> SignInScreen(page, state) },
    ScreenPage("Settings") { page, state -> SettingsScreen(page, state) },
    ScreenPage("Members") { page, state -> MembersScreen(page, state) },
)

internal val Destinations: List<Destination> = Components + Screens
