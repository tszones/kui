# 架构

Kotlin UI v0.1 是 source-first 的 Compose Multiplatform 组件工程，不是已发布的运行时组件库。

## 边界

- `core/ui`：在本仓库里开发和测试组件的 Kotlin Multiplatform 模块，包名 `dev.kui`。业务工程不应该依赖它。
- `registry/`：准备复制给用户的源码模板和 `registry.json`。`dependencies` 是 Gradle 模块（Compose Runtime / Foundation / UI / Animation）。`registryDependencies` 是其他 registry 项。`theme` 无依赖；`button`、`text`、`surface`、`icon-button`、`badge`、`separator` 依赖 `theme`；`card` 依赖 `theme`、`text`、`surface`；`label`、`input`、`textarea` 依赖 `theme`、`text`；`checkbox`、`switch`、`radio-group` 依赖 `theme`。
- `tooling/cli`：Bun / TypeScript CLI。`init` 写 `kui.json`（不覆盖已有文件），`add` 按 `registryDependencies` 依赖顺序复制源码到 `kui.json` 配置的路径，跳过相同文件，对内容不同的已有文件报告冲突并非零退出，支持 `--dry-run`；`list` / `help` 可用。不保留 Kotlin/JVM CLI。
- `tooling/sync-registry.ts`：把 `core/ui/src/commonMain/kotlin/dev/kui/` 的源码覆盖到 `registry/` 对应文件，并支持 `--check` 校验。
- `apps/docs`：TanStack Start 文档站，独立 `package.json` 与 `bun.lock`，已部署到 `kui.tszones.com`。文案与样例随实现同步更新。
- `apps/showcase`：Compose Desktop 宿主，通过 `./gradlew :apps:showcase:run` 运行，展示 `KuiTheme`、Typography、`KuiText`、`KuiSurface`、`KuiButton`、`KuiIconButton`、`KuiBadge`、`KuiCard`、`KuiSeparator` 与 Wave 2 表单控件。

两份 Kotlin 源码（`core/ui` 与 `registry`）由 `bun run registry:sync` 保持同步，`bun run registry:check` 检查差异。

## 设计 token

Neutral。语义色而不是色阶：background、foreground、card、primary、secondary、muted、accent、destructive、border、input、ring。排版 token：display 30sp SemiBold / 36sp，heading 24sp SemiBold / 32sp，title 18sp SemiBold / 24sp，body 14sp Normal / 20sp，label 14sp Medium / 20sp，caption 12sp Normal / 16sp。圆角 6 / 8 / 10。间距 4、8、12、16、24、32。动效 120ms 与 180ms。Light / Dark 使用同一套组件 API。

`KuiTheme(appearance, colors, radius, spacing, motion, typography, content)`：

- 通过五个 CompositionLocal 提供 `KuiColors`、`KuiRadius`、`KuiSpacing`、`KuiMotion`、`KuiTypography`；`typography` 带默认值 `KuiTypography.Default`，保持对既有调用兼容。
- `colors == null` 时，`Light` 用 `neutralLightColors()`，`Dark` 用 `neutralDarkColors()`，`System` 跟随 `isSystemInDarkTheme()`。
- 传入 `colors` 时直接使用该调色板，不再按 `appearance` 替换。
- 保留原有 Neutral 浅色/深色语义色值。

组件只用 Compose Runtime / Foundation / UI / Animation，不引入 Material 或 Material 3：

- `KuiText`：读取 `LocalKuiTypography` 与 `LocalKuiColors`，支持 Display / Heading / Title / Body / Label / Caption、显式 color、maxLines、overflow、softWrap。
- `KuiSurface`：基于 `LocalKuiColors` / `LocalKuiRadius` 的背景、边框、圆角容器与 content slot。
- `KuiButton`：通过 Foundation `clickable`、`BasicText`、`Canvas` 与 `drawArc` 自绘背景、边框、圆角、Focus 环、disabled 透明度和 loading 旋转指示器。
- `KuiIconButton`：方形图标按钮，content slot，必填 `contentDescription`，5 种 variant、3 种 size、disabled / loading / focus。
- `KuiBadge`：非交互标签，4 种 variant，通过 `LocalKuiBadgeContentColor` 提供内容色。
- `KuiCard`：基于 `KuiSurface` 与 `KuiText`，提供 Header / Title / Description / Content / Footer。
- `KuiSeparator`：水平 / 垂直 1dp 分隔线，使用 border 色并清除装饰性语义。
- `KuiLabel`：使用 Label 排版 token，disabled 切换 mutedForeground。
- `KuiInput`：单行 Foundation `BasicTextField`，36dp 高度与 Button Medium 对齐，1dp input 边框，focus 2dp ring，isError 用 destructive，placeholder / leading / trailing 插槽，disabled 0.5 alpha，主题 cursor 与 `LocalTextSelectionColors`，支持 keyboardOptions / keyboardActions / visualTransformation。
- `KuiTextarea`：多行 `BasicTextField`，与 Input 相同的视觉与状态，另支持 `minLines` / `maxLines`。
- `KuiCheckbox`：16dp 方框，选中 primary 填充，Canvas 绘制 primaryForeground 对勾，`toggleable(role = Role.Checkbox)`，focus ring，disabled，`onCheckedChange = null` 时自身无点击语义。
- `KuiSwitch`：36×20dp 轨道、16dp 滑块，`KuiMotion` 时长动画，`toggleable(role = Role.Switch)`，focus ring，disabled。
- `KuiRadioButton` / `KuiRadioGroup`：16dp 圆与选中内点，`selectable(role = Role.RadioButton)`；Group 使用 `selectableGroup()` 与主题纵向间距。

文档站用 CSS 变量实现同一套语义色，并为 Button、IconButton、Badge、Card、Separator 提供 React 预览。预览不是 Kotlin 运行结果。

## 版本基线（已验证）

以下组合已由本仓库 Gradle sync 与实际编译任务验证：

| 工具 | 版本 |
| --- | --- |
| JDK | 17 |
| Kotlin | 2.5.0 |
| Compose Multiplatform | 1.13.0 |
| Gradle | 9.8.1（wrapper 已提交） |
| Android Gradle Plugin | 9.4.1 |

AGP 9.4.1 的 `com.android.kotlin.multiplatform.library` 插件使用 `kotlin { android { ... } }` 块（`androidLibrary { ... }` 已废弃）。

不使用 Material 3。JavaScript 部分只用 Bun，不用 npm、pnpm 或 yarn。根 `package.json` 没有 `workspaces`，避免把 Gradle 模块卷进 Bun workspace。

## 阶段

1. Monorepo、registry 索引、文档站。已完成，文档站已上线。
2. 真正生效的 `KuiTheme`。已完成并测试。
3. 三端可编译的 Button 与 Desktop Showcase。已完成；Android/iOS 只验证编译，未跑实机。
4. CLI 复制 button 及其 theme 依赖，且不覆盖用户改过的文件。已完成：`init` / `add` 真实写入文件，递归解析依赖，支持 `--dry-run` 与冲突报告；`bun test tooling/cli` 覆盖临时目录测试。
5. 其余基础组件。Wave 1 已完成：`KuiTypography` / `LocalKuiTypography`、`KuiText`、`KuiSurface`、`KuiIconButton`、`KuiBadge`、`KuiCard`、`KuiSeparator`，均有 commonTest 与 registry item；`card` 递归安装 `theme`、`text`、`surface`。Wave 2 已完成表单控件：`KuiLabel`、`KuiInput`、`KuiTextarea`、`KuiCheckbox`、`KuiSwitch`、`KuiRadioGroup` / `KuiRadioButton`，均有 commonTest、registry item 与 Showcase Forms 区块；后续 Wave 尚未开始，文档不把它们写成已有组件。
