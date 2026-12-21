# Kotlin UI

面向 Compose Multiplatform 的 source-first 组件系统。组件源码复制进业务项目，而不是作为运行时黑盒依赖。当前是 v0.1 工程骨架。

## 当前状态

- 文档站可以在本地构建。Button 预览是 React，用来对齐 Neutral 视觉。
- Kotlin 侧只有 theme 与 button 的目录和签名，没有编译。
- CLI 用 Bun 编写，`init` / `add` / `list` 只打印计划。
- 没有发布到 Maven 或 npm。没有生成 Gradle wrapper。文档站配了 Cloudflare Worker，目标域名 `kui.tszones.com`，还没有部署。

## 目录

| 路径 | 作用 |
| --- | --- |
| `apps/docs` | TanStack Start 文档站 |
| `apps/showcase` | Compose showcase 占位，未配置目标 |
| `core/ui` | 组件开发模块，包名 `dev.kui`，不是用户依赖 |
| `registry` | 源码模板与 `registry.json` |
| `tooling/cli` | Bun CLI |
| `docs/architecture.md` | 架构、source-first 边界、token、阶段 |

## 运行文档站

需要 Bun。本机验证使用的是 Bun 1.4.3。

```bash
bun install
bun run docs:install
bun run docs:dev
```

构建：

```bash
bun run docs:build
bun run docs:preview
```

开发与预览地址是 `http://127.0.0.1:4317`。

部署配置在 `apps/docs/wrangler.jsonc`。`bun run docs:build` 之后可以用 dry-run 检查产物，不会上传：

```bash
bun run docs:deploy:dry-run
```

`bun run docs:deploy` 才会执行 `wrangler deploy`。这次没有运行它。

## CLI

```bash
bun run cli help
bun run cli list
bun run cli init
bun run cli add button
```

## 未运行

- `./gradlew` 不存在，没有 Gradle sync。
- 没有编译 Android、iOS 或 desktop。
- `core/ui/build.gradle.kts` 里的 Android KMP DSL 未经验证，首次 sync 时可能要把 `android { }` 改成插件实际要求的块。
