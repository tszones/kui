# v0.1 验证记录

日期：2026-12-21。分支：`tszones/kotlin-ui-website`。未推送，未部署。

## 已运行

- Bun 1.4.3。lockfile：`apps/docs/bun.lock`。
- `cd apps/docs && bun run typecheck`：通过。
- `cd apps/docs && bun run build`：通过（Vite 7.3.6，TanStack Start 1.168.33，`@cloudflare/vite-plugin` 1.65.0）。产物含 `dist/server/wrangler.json`（name `kui-site`，assets `../client`）和 `dist/client`。
- `cd apps/docs && CI=1 bun run deploy:dry-run`：通过。wrangler 4.152.0，`--dry-run --strict`，读了 client assets，没有上传。不需要额外的 Cloudflare 环境变量。没有执行 `deploy`。
- `bun run preview` 在 `http://127.0.0.1:4317`。`compatibility_date` 用 `2026-10-26`，因为这版 workerd 不接受 `2026-12-21`。
- Chrome headless（Playwright 1.57.0，系统 Google Chrome）检查了 `/`、`/docs`、`/docs/installation`、`/docs/theming`、`/docs/components/button`、`/docs/architecture`。
- 视口 1296 与 390，Light 与 Dark。无控制台错误，无页面横向溢出。
- 首页第一屏是标题、bash 代码块（`init` 与 `add button`，带行号和 Copy）和 Button 预览。1296 下两条命令各占一行。390 下按空格换行，`button` 单独落到下一行，没有被裁切。
- 首页、Installation、Theming、Button 的代码块在 390 和 1296、浅色和深色下，每一行的文字都落在代码块边框内，页面没有横向溢出。
- 点击首页 Copy，剪贴板是 `bun tooling/cli/src/index.ts init` 加换行再加 `bun tooling/cli/src/index.ts add button`。点击 Button 页第一个 Copy，剪贴板是 `bun tooling/cli/src/index.ts add button`。按钮文字变为 Copied。
- Button 文档的 Installation 代码块在 1296 视口内显示完整命令，浅色和深色都能读到。
- 桌面点击 Default 按钮，状态文字变为 “Default clicked.”。Installation 链接进入 `/docs/installation`。
- 390 宽度打开菜单，Design tokens 进入 `/docs/theming`。
- 未知路径显示 Page not found。
- 深色页空背景是纯色，没有整页装饰竖线。剩下的竖线是预览卡边框和文档侧栏分隔线。
- `bun tooling/cli/src/index.ts list` 与 `add button` 只打印计划，不复制文件。

截图在 `docs/artifacts/*.png`（未提交）。

## 未运行

- 没有执行 `wrangler deploy`，没有把站点发到 `kui.tszones.com`。
- 没有 Gradle wrapper，没有 Gradle sync，没有编译 `core/ui`。
- 没有编译 Android、iOS 或 desktop。
- CLI 没有把源码装进别的工程。没有发布 npm 或 Maven。
