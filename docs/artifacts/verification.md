# v0.1 验证记录

日期：2026-12-21。分支：`tszones/kotlin-ui-website`。未推送，未部署。

## 已运行

- Bun 1.4.3。
- `apps/docs`：`bun install`，lockfile `apps/docs/bun.lock`。
- `cd apps/docs && bun run build`：通过（Vite 7.3.6，TanStack Start 1.168.33）。
- `cd apps/docs && bun run typecheck`：通过。
- `bun run preview` 在 `http://127.0.0.1:4317`。
- Chrome headless（Playwright 1.57.0，系统 Google Chrome）检查了 `/`、`/docs`、`/docs/installation`、`/docs/theming`、`/docs/components/button`、`/docs/architecture`。
- 视口 1296 与 390，Light 与 Dark。无控制台错误，无页面横向溢出。
- 桌面点击 Default 按钮，状态文字变为 “Default clicked.”。Installation 链接进入 `/docs/installation`。
- 390 宽度打开菜单，Design tokens 进入 `/docs/theming`。
- 未知路径显示 Page not found。
- `bun tooling/cli/src/index.ts list` 与 `add button` 打印 registry 计划，不复制文件。

截图在 `docs/artifacts/*.png`（未提交）。本文件是文字记录。

## 未运行

- 没有 Gradle wrapper，没有 Gradle sync，没有编译 `core/ui`。
- 没有编译 Android、iOS 或 desktop。`apps/showcase` 没有运行任务。
- 版本基线 Kotlin 2.5.0 / Compose Multiplatform 1.13.0 / Gradle 9.8.1 / AGP 9.4.1 只写在 catalog 里，未在本机解析。
- CLI 没有把源码装进别的工程。没有发布 npm 或 Maven。

根目录和 `tooling/cli` 没有第三方依赖。Bun 会删掉空 lockfile，所以 lockfile 只在 `apps/docs/bun.lock`。
