# 架构

Kotlin UI v0.1 是一个 monorepo 骨架，不是已发布的组件库。

## 边界

- `core/ui`：在本仓库里开发和测试组件的 Kotlin Multiplatform 模块，包名 `dev.kui`。业务工程不应该依赖它。
- `registry/`：准备复制给用户的源码模板和 `registry.json`。`dependencies` 是 Gradle 模块（Compose Runtime / Foundation / UI）。`registryDependencies` 是其他 registry 项。`button` 依赖 `theme`。
- `tooling/cli`：Bun / TypeScript CLI。`init`、`add`、`list` 只打印计划，不复制文件。不保留 Kotlin/JVM CLI。
- `apps/docs`：TanStack Start 文档站，独立 `package.json` 与 `bun.lock`。
- `apps/showcase`：已列入 Gradle settings，但构建脚本是空的，没有 Compose 宿主。

两份 Kotlin 源码（`core/ui` 与 `registry`）目前手工保持一致。没有同步工具。

## 设计 token

Neutral。语义色而不是色阶：background、foreground、card、primary、secondary、muted、accent、destructive、border、input、ring。圆角 6 / 8 / 10。间距 4、8、12、16、24、32。动效 120ms 与 180ms。Light / Dark 使用同一套组件 API。`KuiTheme` 目前只调用 `content()`，还没有 CompositionLocal。

文档站用 CSS 变量实现同一套语义色，并提供 Button 的 React 预览。预览不是 Kotlin 运行结果。

## 版本基线

来自设计说明，本仓库没有跑过 Gradle sync，不能当成已验证组合：

| 工具 | 版本 |
| --- | --- |
| JDK | 17 |
| Kotlin | 2.5.0 |
| Compose Multiplatform | 1.13.0 |
| Gradle | 9.8.1（未生成 wrapper） |
| Android Gradle Plugin | 9.4.1 |

不使用 Material 3。JavaScript 部分只用 Bun，不用 npm、pnpm 或 yarn。根 `package.json` 没有 `workspaces`，避免把 Gradle 模块卷进 Bun workspace。

## 阶段

1. Monorepo、registry 索引、文档站。当前。
2. 真正生效的 `KuiTheme`。未编译。
3. 三端可运行的 Button。未开始，只有函数签名。
4. CLI 复制 button 及其 theme 依赖，且不覆盖用户改过的文件。未开始。
5. 其余基础组件。未开始。文档不把它们写成已有组件。
