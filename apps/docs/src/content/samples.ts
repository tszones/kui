export const themeExample = `@Composable
fun App() {
    KuiTheme(appearance = KuiAppearance.System) {
        // Neutral light or dark, resolved from the system setting.
    }
}
`;

export const buttonUsage = `@Composable
fun SaveAction() {
    KuiButton(
        onClick = { save() },
        variant = KuiButtonVariant.Default,
        size = KuiButtonSize.Medium,
        enabled = true,
        loading = false,
    ) {
        KuiButtonText("Save")
    }
}
`;

export const buttonSource = `// Abridged excerpt from registry/components/button/files/KuiButton.kt.
// The distributed file also contains the variant/size styling and spinner.
@Composable
fun KuiButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: KuiButtonVariant = KuiButtonVariant.Default,
    size: KuiButtonSize = KuiButtonSize.Medium,
    enabled: Boolean = true,
    loading: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colors = LocalKuiColors.current
    val radius = LocalKuiRadius.current
    val interactionSource = remember { MutableInteractionSource() }
    val interactive = enabled && !loading

    Box(
        modifier = modifier
            .alpha(if (interactive) 1f else 0.5f)
            .clip(RoundedCornerShape(radius.md))
            .background(backgroundColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = interactive,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { if (loading) stateDescription = "Loading" },
    ) {
        CompositionLocalProvider(
            LocalKuiButtonContentColor provides contentColor,
            LocalKuiButtonTextStyle provides textStyle,
        ) {
            if (loading) {
                LoadingSpinner(color = contentColor, size = 14.dp)
                content()
            } else {
                content()
            }
        }
    }
}

@Composable
fun KuiButtonText(
    text: String,
    modifier: Modifier = Modifier,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = LocalKuiButtonTextStyle.current.copy(
            color = LocalKuiButtonContentColor.current,
        ),
    )
}
`;

export const installCommands = `bun /path/to/kotlin-ui/tooling/cli/src/index.ts init
bun /path/to/kotlin-ui/tooling/cli/src/index.ts add button
`;

export const gradleDeps = `// Toolchain verified by this repository's Gradle sync and compilation.
kotlin = "2.5.0"
compose = "1.13.0"
agp = "9.4.1"
gradle = "9.8.1"

implementation("org.jetbrains.compose.runtime:runtime:1.13.0")
implementation("org.jetbrains.compose.foundation:foundation:1.13.0")
implementation("org.jetbrains.compose.ui:ui:1.13.0")
implementation("org.jetbrains.compose.animation:animation:1.13.0")
`;

export const directoryTree = `kotlin-ui/
├── .githooks/
│   └── pre-commit
├── apps/
│   ├── docs/          TanStack Start documentation site
│   └── showcase/      Compose Desktop showcase
├── core/
│   └── ui/            KMP development module (dev.kui)
├── docs/
│   ├── architecture.md
│   └── artifacts/
├── gradle/
│   ├── libs.versions.toml
│   └── wrapper/
├── registry/
│   ├── registry.json
│   ├── theme/
│   └── components/button/
├── tooling/
│   ├── cli/           Bun CLI (init, add, list)
│   └── sync-registry.ts
├── AGENTS.md
├── README.md
├── build.gradle.kts
├── gradle.properties
├── gradlew
├── gradlew.bat
├── mise.toml
├── package.json
└── settings.gradle.kts
`;
