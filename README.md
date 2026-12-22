# Kotlin UI

面向 Compose Multiplatform 的 source-first 组件系统。组件源码复制进业务项目，而不是作为运行时黑盒依赖。当前是 v0.1：Gradle 工程、`KuiTheme`（含 Typography token）、`KuiText`、`KuiSurface`、`KuiButton`、`KuiIconButton`、`KuiBadge`、`KuiCard`、`KuiSeparator`、Desktop Showcase 与可真实复制源码的 Bun CLI。

## 当前状态

- Gradle wrapper 已生成（Gradle 9.8.1，JDK 17）。Kotlin 2.5.0 / Compose Multiplatform 1.13.0 / AGP 9.4.1 组合已在本机实际 sync 并编译。
- `core/ui` 的 `KuiTheme` 通过 CompositionLocal 提供 `KuiColors`、`KuiRadius`、`KuiSpacing`、`KuiMotion`、`KuiTypography`，支持 Light / Dark / System。
- 阶段 5 Wave 1 组件：`KuiTypography`（6 个排版 role，`LocalKuiTypography`）、`KuiText`（6 种 variant）、`KuiSurface`、`KuiIconButton`（5 种 variant / 3 种 size / disabled / loading / 无障碍描述）、`KuiBadge`（4 种 variant，非交互）、`KuiCard`（Card / Header / Title / Description / Content / Footer）、`KuiSeparator`（水平 / 垂直）。全部不依赖 Material。
- `KuiButton` 已实现 6 种 variant、4 种 size、disabled、loading、onClick、Focus 边框与基础 Semantics，不依赖 Material。
- `apps/showcase` 是 Compose Desktop 宿主，`./gradlew :apps:showcase:run` 可启动，展示 Typography、Button、IconButton、Badge、Surface/Card、Separator 与 Light/Dark 切换。
- `core/ui` JVM 编译与 `jvmTest` 通过；Android Kotlin 编译与 iOS Arm64 klib 编译也已通过（未跑 Android/iOS 实机）。
- `registry/` 与 `core/ui` 对应源码通过 `bun run registry:sync` 同步，`bun run registry:check` 校验一致。
- 文档站已部署到 `kui.tszones.com`（由前序任务完成）；本任务更新了站内文案与样例，没有执行 `wrangler deploy`。
- CLI 用 TypeScript 编写，可由 Bun 直接运行，也可打包成 Node >= 20 / Bun 通用的单文件（`#!/usr/bin/env node`）：`init` 在当前项目写 `kui.json`（不覆盖已有文件，可选 `package` 与 `registry` 字段）；设置 `package` 后，`add` 会把源码里的 `dev.kui.*` 包名与 import 改写成项目自己的包，未设置则保持 `dev.kui.*`，`add <item...>` 从 registry（本地目录或远程静态产物）递归解析 `registryDependencies`、去重、环检测、按依赖顺序复制源码并汇总 Gradle 依赖，跳过相同文件、对内容不同的已有文件报告冲突并以非零退出，支持一次多个 item 与 `--dry-run`；`list` / `help` 可用。registry 来源优先级为 `--registry` > `KUI_REGISTRY` > `kui.json` 的 `registry` > 默认值（源码运行为仓库 `registry/`，打包形态为 `https://kui.tszones.com/r`）。registry 现有 `theme`、`button`、`text`、`surface`、`icon-button`、`badge`、`card`、`separator` 八个 item，其中 `card` 递归依赖 `theme`、`text`、`surface`。`bun run registry:build` 把 registry 构建为可静态托管的 `index.json` 与 `<name>.json`（默认 `dist/registry/`，已 gitignore）。测试在 `tooling/cli/test`，不污染仓库。没有发布到 Maven 或 npm（`tooling/cli/package.json` 使用候选名 `kotlin-ui-cli` 并保留 `"private": true`）。

## 目录

| 路径 | 作用 |
| --- | --- |
| `apps/docs` | TanStack Start 文档站，部署在 `kui.tszones.com` |
| `apps/showcase` | Compose Desktop Showcase |
| `core/ui` | 组件开发模块，包名 `dev.kui`，不是用户依赖 |
| `registry` | 源码模板与 `registry.json` |
| `mise.toml` | 固定 Bun 1.4.3（JDK 17 由系统提供） |
| `.githooks/pre-commit` | 提交前校验 `registry/` 与 `core/ui` 一致 |
| `AGENTS.md` | 仓库协作规范、边界与提交要求 |
| `tooling/cli` | Bun CLI（`init` / `add` / `list`，真实复制源码并保护已有文件） |
| `tooling/cli/README.md` | CLI 用法、`kui.json` 字段与目标路径映射、冲突保护与测试说明 |
| `tooling/sync-registry.ts` | 把 `core/ui` 源码同步/校验到 `registry` |
| `tooling/build-registry.ts` | 把 `registry/` 构建为可托管的静态 JSON 产物（`bun run registry:build`） |
| `docs/registry.md` | 构建产物 schema 与文档站 `/r/` 集成说明 |
| `docs/architecture.md` | 架构、source-first 边界、token、阶段 |
| `docs/artifacts/verification.md` | 验证记录与未验证项 |

## 工具链与统一验证

本机需要 Bun 1.4.3（`mise.toml` 固定）和 JDK 17（由系统提供，例如 `/usr/lib/jvm/java-17-openjdk-amd64`；`mise.toml` 不固定 Java，因为本机 mise 只装了 Java 25，固定 17 会触发下载）。可用 `mise exec -- bun --version` 验证 Bun。Gradle wrapper 已提交，无需安装 Gradle。

提交前运行统一入口：

```bash
bun run check
```

它依次执行 `bun run check:registry`（`bun tooling/sync-registry.ts --check`，校验 `registry/` 与 `core/ui` 一致）、`bun run registry:build`（校验 registry 依赖并生成 `dist/registry/`，输出确定且已 gitignore）、`bun run check:kotlin`（`./gradlew :core:ui:jvmTest :apps:showcase:compileKotlin`）和 `bun run check:cli`（`bun test tooling/cli`，用临时目录与 fixture registry 测试 CLI，不污染仓库）。各项也可单独运行：

```bash
bun run check:registry
bun run registry:build
bun run registry:build:check
bun run check:kotlin
bun run check:cli
```

### Pre-commit 钩子

`.githooks/pre-commit` 是轻量门禁：只运行 `bun tooling/sync-registry.ts --check`，不联网、不安装依赖；PATH 中找不到 Bun 时会提示并失败。每个 clone/worktree 启用一次：

```bash
git config core.hooksPath .githooks
```

根 `AGENTS.md` 记录了仓库结构、边界、提交规范与文档同步要求。

## 运行文档站

需要 Bun。本机验证使用的是 Bun 1.4.3。

```bash
bun install
bun run docs:install
bun run docs:dev
```

构建与预览：

```bash
bun run docs:build
bun run docs:preview
```

开发与预览地址是 `http://127.0.0.1:4317`。部署配置在 `apps/docs/wrangler.jsonc`；`bun run docs:deploy:dry-run` 只检查产物，`bun run docs:deploy` 才会执行 `wrangler deploy`。本次没有运行部署。

## Gradle

需要 JDK 17。Gradle wrapper 已提交，不需要系统安装 Gradle。

```bash
./gradlew :core:ui:compileKotlinJvm
./gradlew :core:ui:jvmTest
./gradlew :apps:showcase:run
```

其它目标：

```bash
./gradlew :core:ui:compileAndroidMain
./gradlew :core:ui:compileKotlinIosArm64
```

Android 与 iOS 只验证了编译；没有 Android 设备/模拟器或 iOS 模拟器上的运行验证。iOS 在 Linux 主机上只编译了 `iosArm64` klib，没有链接 App。

## Registry 同步

`core/ui/src/commonMain/kotlin/dev/kui/` 是开发源，`registry/` 是分发模板。同步方式：

```bash
bun run registry:sync
bun run registry:check
```

脚本读取 `registry/registry.json` 的 `files[].target`，把 `ui/...` 映射回 `core/ui/src/commonMain/kotlin/dev/kui/...` 并覆盖写入。新增源码文件时同时更新 `registry.json` 的 `files` 与 `dependencies`，再运行 `bun run registry:sync`。

## CLI 与 Registry 分发

在目标 Compose 项目目录中运行仓库里的脚本（或 `cd` 到目标目录后用脚本绝对路径调用）：

```bash
bun /path/to/kotlin-ui/tooling/cli/src/index.ts init --package com.example.app
bun /path/to/kotlin-ui/tooling/cli/src/index.ts add button
bun /path/to/kotlin-ui/tooling/cli/src/index.ts add card
bun /path/to/kotlin-ui/tooling/cli/src/index.ts add card button --dry-run
bun /path/to/kotlin-ui/tooling/cli/src/index.ts add card --registry http://127.0.0.1:8080
bun /path/to/kotlin-ui/tooling/cli/src/index.ts list
```

在仓库根目录调试时也可用 `bun run cli <command>`；它会以当前 cwd 作为目标项目。默认 `kui.json` 把文件写到 `composeApp/src/commonMain/kotlin/ui/theme/` 和 `composeApp/src/commonMain/kotlin/ui/components/button/`。使用 `--package com.example.app` 初始化后，安装的组件从 `com.example.app.ui.components.<x>` 与 `com.example.app.ui.theme` 导入，文件位置不变。已有且内容不同的文件不会被覆盖，命令会列出冲突并非零退出；写入中途失败会整体回滚。只安装 `.kt` 文件，不跟随指向项目外的符号链接；非本机的 `http://` registry 需要显式 `--allow-http`。完整字段、registry 优先级与路径映射见 `tooling/cli/README.md`。

构建静态 registry 产物（默认 `dist/registry/`，可用 `--out <dir>`）：

```bash
bun run registry:build
bun run registry:build --out /tmp/kui-registry
```

产物结构、校验规则与文档站 `/r/` 集成说明（生成路径、用户命令、CORS 与缓存头）见 `docs/registry.md`。CLI 可打成 Node >= 20 与 Bun 通用的单文件：

```bash
bun run cli:build
```

`tooling/cli/package.json` 暂用候选包名 `kotlin-ui-cli` 并保留 `"private": true`，尚未发布 npm。

## 未验证 / 遗留

- Android 与 iOS 没有实机或模拟器运行测试，只做了编译验证。
- Desktop Showcase 在无 GL 的 Xvfb 环境里通过 Skiko 软件渲染回退启动；未在真实桌面/多显示器环境验证窗口行为。
- 没有视觉回归测试，Focus 边框与 hover/pressed 状态通过实现和手动点击检查。
- `apps/docs` 的组件预览仍独立用 React 实现，没有接入 Kotlin 渲染结果。
- 阶段 5 后续 Wave 的组件尚未实现，registry 未列出。
- 未发布 Maven / npm；`tooling/cli` 的 npm 包只完成了本地 `npm pack` / tarball 安装，以及 Linux 上 Node 20、Node 24 与 Bun 的运行验证（未在 Windows / macOS 上运行），`private` 仍为 `true`。
- 文档站 `/r/` 尚未接入（`apps/docs` 由并行任务处理，集成步骤见 `docs/registry.md`）。
