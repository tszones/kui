# Kotlin UI

面向 Compose Multiplatform 的 source-first 组件系统。组件源码复制进业务项目，而不是作为运行时黑盒依赖。当前是 v0.1：Gradle 工程、`KuiTheme`、`KuiButton` 与 Desktop Showcase 已可编译运行。

## 当前状态

- Gradle wrapper 已生成（Gradle 9.8.1，JDK 17）。Kotlin 2.5.0 / Compose Multiplatform 1.13.0 / AGP 9.4.1 组合已在本机实际 sync 并编译。
- `core/ui` 的 `KuiTheme` 通过 CompositionLocal 提供 `KuiColors`、`KuiRadius`、`KuiSpacing`、`KuiMotion`，支持 Light / Dark / System。
- `KuiButton` 已实现 6 种 variant、4 种 size、disabled、loading、onClick、Focus 边框与基础 Semantics，不依赖 Material。
- `apps/showcase` 是 Compose Desktop 宿主，`./gradlew :apps:showcase:run` 可启动，展示全部 variant / size / disabled / loading 并切换 Light/Dark。
- `core/ui` JVM 编译与 `jvmTest` 通过；Android Kotlin 编译与 iOS Arm64 klib 编译也已通过（未跑 Android/iOS 实机）。
- `registry/` 与 `core/ui` 对应源码通过 `bun run registry:sync` 同步，`bun run registry:check` 校验一致。
- 文档站已部署到 `kui.tszones.com`（由前序任务完成）。本任务没有修改 `apps/docs`，也没有执行 `wrangler deploy`。
- CLI 用 Bun 编写，`init` / `add` / `list` 仍只打印计划，不复制文件。没有发布到 Maven 或 npm。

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
| `tooling/cli` | Bun CLI（只打印计划） |
| `tooling/sync-registry.ts` | 把 `core/ui` 源码同步/校验到 `registry` |
| `docs/architecture.md` | 架构、source-first 边界、token、阶段 |
| `docs/artifacts/verification.md` | 验证记录与未验证项 |

## 工具链与统一验证

本机需要 Bun 1.4.3（`mise.toml` 固定）和 JDK 17（由系统提供，例如 `/usr/lib/jvm/java-17-openjdk-amd64`；`mise.toml` 不固定 Java，因为本机 mise 只装了 Java 25，固定 17 会触发下载）。可用 `mise exec -- bun --version` 验证 Bun。Gradle wrapper 已提交，无需安装 Gradle。

提交前运行统一入口：

```bash
bun run check
```

它先执行 `bun run check:registry`（`bun tooling/sync-registry.ts --check`，校验 `registry/` 与 `core/ui` 一致），再执行 `bun run check:kotlin`（`./gradlew :core:ui:jvmTest :apps:showcase:compileKotlin`）。两项也可单独运行：

```bash
bun run check:registry
bun run check:kotlin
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

## CLI

```bash
bun run cli help
bun run cli list
bun run cli init
bun run cli add button
```

## 未验证 / 遗留

- Android 与 iOS 没有实机或模拟器运行测试，只做了编译验证。
- Desktop Showcase 在无 GL 的 Xvfb 环境里通过 Skiko 软件渲染回退启动；未在真实桌面/多显示器环境验证窗口行为。
- 没有视觉回归测试，Focus 边框与 hover/pressed 状态通过实现和手动点击检查。
- `apps/docs` 的 Button 预览仍独立用 React 实现，没有接入 Kotlin 渲染结果。
- 未发布 Maven / npm。
