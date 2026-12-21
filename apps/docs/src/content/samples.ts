export const themeExample = `@Composable
fun App() {
    KuiTheme(appearance = KuiAppearance.System) {
        // Neutral light or dark, from the system setting.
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
        // Composable content slot. A text primitive is not in v0.1.
    }
}
`;

export const buttonSource = `package dev.kui.components.button

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Suppress("UNUSED_PARAMETER")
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
    content()
}
`;

export const installCommands = `bun tooling/cli/src/index.ts init
bun tooling/cli/src/index.ts add button
bun tooling/cli/src/index.ts list
`;

export const gradleDeps = `// Planned baseline. Not synced in this repository.
kotlin = "2.5.0"
compose = "1.13.0"
agp = "9.4.1"
gradle = "9.8.1"

implementation("org.jetbrains.compose.runtime:runtime:1.13.0")
implementation("org.jetbrains.compose.foundation:foundation:1.13.0")
implementation("org.jetbrains.compose.ui:ui:1.13.0")
`;

export const directoryTree = `kotlin-ui/
├── apps/
│   ├── docs/          TanStack Start documentation site
│   └── showcase/      Compose showcase placeholder
├── core/
│   └── ui/            KMP development module (dev.kui)
├── registry/
│   ├── registry.json
│   ├── theme/
│   └── components/button/
├── tooling/
│   └── cli/           Bun CLI skeleton
├── docs/
│   └── architecture.md
├── gradle/libs.versions.toml
├── settings.gradle.kts
└── package.json       Bun scripts, not a workspace
`;
