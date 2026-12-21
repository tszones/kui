# Button template

`KuiButton`, `KuiButtonText`, `KuiButtonVariant`, and `KuiButtonSize`. These files are the distribution copy of `core/ui/src/commonMain/kotlin/dev/kui/components/button/`.

`KuiButton` draws its own background, border, radius, hover/pressed colors, focus ring, disabled opacity, and loading spinner using Compose Foundation only. Content supplied to the `content` slot can use `KuiButtonText` or read `LocalKuiButtonContentColor` / `LocalKuiButtonTextStyle`.

Installing it with `kui add button` also installs the `theme` registry item (`registryDependencies`) first. Keep this directory in sync with `bun run registry:sync`.
