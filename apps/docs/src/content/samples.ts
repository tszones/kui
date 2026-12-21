export const themeExample = `@Composable
fun App() {
    KuiTheme(
        appearance = KuiAppearance.System,
        typography = KuiTypography.Default,
    ) {
        // Neutral light or dark, resolved from the system setting.
    }
}
`;

export const typographyExample = `@Composable
fun ArticleHeader() {
    KuiText("Release notes", variant = KuiTextVariant.Heading)
    KuiText(
        "Updated today",
        variant = KuiTextVariant.Caption,
        color = LocalKuiColors.current.mutedForeground,
    )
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

export const iconButtonUsage = `@Composable
fun AddAction() {
    KuiIconButton(
        contentDescription = "Add item",
        onClick = { addItem() },
        variant = KuiIconButtonVariant.Outline,
        size = KuiIconButtonSize.Medium,
        enabled = true,
        loading = false,
    ) {
        // Any composable icon. Read LocalKuiIconButtonContentColor for the variant color.
        IconGlyph()
    }
}
`;

export const iconButtonSource = `// Abridged excerpt from registry/components/icon-button/files/KuiIconButton.kt.
@Composable
fun KuiIconButton(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: KuiIconButtonVariant = KuiIconButtonVariant.Default,
    size: KuiIconButtonSize = KuiIconButtonSize.Medium,
    enabled: Boolean = true,
    loading: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colors = LocalKuiColors.current
    val radius = LocalKuiRadius.current
    val interactionSource = remember { MutableInteractionSource() }
    val interactive = enabled && !loading
    val dimension = when (size) {
        KuiIconButtonSize.Small -> 32.dp
        KuiIconButtonSize.Medium -> 36.dp
        KuiIconButtonSize.Large -> 40.dp
    }

    Box(
        modifier = modifier
            .alpha(if (interactive) 1f else 0.5f)
            .size(dimension)
            .clip(RoundedCornerShape(radius.md))
            .background(backgroundColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = interactive,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics {
                this.contentDescription = contentDescription
                if (loading) stateDescription = "Loading"
            },
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalKuiIconButtonContentColor provides contentColor) {
            if (loading) LoadingSpinner(color = contentColor, size = 16.dp) else content()
        }
    }
}
`;

export const badgeUsage = `@Composable
fun StatusLabel() {
    KuiBadge(variant = KuiBadgeVariant.Outline) {
        KuiText(
            text = "Draft",
            variant = KuiTextVariant.Caption,
            color = LocalKuiBadgeContentColor.current,
        )
    }
}
`;

export const badgeSource = `// Abridged excerpt from registry/components/badge/files/KuiBadge.kt.
@Composable
fun KuiBadge(
    modifier: Modifier = Modifier,
    variant: KuiBadgeVariant = KuiBadgeVariant.Default,
    content: @Composable () -> Unit,
) {
    val colors = LocalKuiColors.current
    val radius = LocalKuiRadius.current
    val spacing = LocalKuiSpacing.current
    val shape = RoundedCornerShape(radius.sm)

    val background: Color
    val contentColor: Color
    when (variant) {
        KuiBadgeVariant.Default -> {
            background = colors.primary
            contentColor = colors.primaryForeground
        }
        KuiBadgeVariant.Secondary -> {
            background = colors.secondary
            contentColor = colors.secondaryForeground
        }
        KuiBadgeVariant.Outline -> {
            background = Color.Transparent
            contentColor = colors.foreground
        }
        KuiBadgeVariant.Destructive -> {
            background = colors.destructive
            contentColor = colors.destructiveForeground
        }
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(background)
            .then(
                if (variant == KuiBadgeVariant.Outline) {
                    Modifier.border(1.dp, colors.border, shape)
                } else {
                    Modifier
                },
            )
            .padding(horizontal = spacing.sm, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalKuiBadgeContentColor provides contentColor) {
            content()
        }
    }
}
`;

export const cardUsage = `@Composable
fun ProjectCard() {
    KuiCard(modifier = Modifier.width(360.dp)) {
        KuiCardHeader {
            KuiCardTitle("Create project")
            KuiCardDescription("Start from the Neutral theme.")
        }
        KuiCardContent {
            KuiText("Includes typography tokens and layout primitives.")
        }
        KuiSeparator()
        KuiCardFooter {
            KuiButton(onClick = { cancel() }, variant = KuiButtonVariant.Outline) {
                KuiButtonText("Cancel")
            }
            KuiButton(onClick = { create() }) {
                KuiButtonText("Create")
            }
        }
    }
}
`;

export const cardSource = `// Abridged excerpt from registry/components/card/files/KuiCard.kt.
@Composable
fun KuiCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val colors = LocalKuiColors.current
    val radius = LocalKuiRadius.current
    val spacing = LocalKuiSpacing.current

    KuiSurface(
        modifier = modifier,
        color = colors.card,
        border = BorderStroke(1.dp, colors.border),
        shape = RoundedCornerShape(radius.lg),
    ) {
        Column(
            modifier = Modifier.padding(spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            content()
        }
    }
}

@Composable
fun KuiCardTitle(text: String, modifier: Modifier = Modifier) {
    KuiText(
        text = text,
        modifier = modifier,
        variant = KuiTextVariant.Title,
        color = LocalKuiColors.current.cardForeground,
    )
}

@Composable
fun KuiCardDescription(text: String, modifier: Modifier = Modifier) {
    KuiText(
        text = text,
        modifier = modifier,
        variant = KuiTextVariant.Body,
        color = LocalKuiColors.current.mutedForeground,
    )
}
`;

export const separatorUsage = `@Composable
fun SettingsSection() {
    KuiText("General", variant = KuiTextVariant.Title)
    KuiSeparator()
    KuiText("Notifications", variant = KuiTextVariant.Title)
}
`;

export const separatorSource = `// registry/components/separator/files/KuiSeparator.kt.
@Composable
fun KuiSeparator(
    modifier: Modifier = Modifier,
    orientation: KuiSeparatorOrientation = KuiSeparatorOrientation.Horizontal,
    color: Color = LocalKuiColors.current.border,
) {
    val sizeModifier = when (orientation) {
        KuiSeparatorOrientation.Horizontal -> Modifier.fillMaxWidth().height(1.dp)
        KuiSeparatorOrientation.Vertical -> Modifier.fillMaxHeight().width(1.dp)
    }
    Box(
        modifier = modifier
            .then(sizeModifier)
            .background(color)
            .clearAndSetSemantics { },
    )
}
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
│   └── components/    button, text, surface, icon-button,
│                      badge, card, separator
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
