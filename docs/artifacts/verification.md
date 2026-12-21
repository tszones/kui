# 验证记录

## 2026-12-21：Kotlin UI v0.1 Gradle / Theme / Button / Showcase

分支：`tszones/kotlin-ui-v01-gradle-theme-button`。仓库无 git remote，未推送；本任务未修改/部署文档站，未发布任何包。

### 已运行

- JDK 17.0.21.1，Gradle wrapper 9.8.1（`./gradlew --version`）。
- 版本基线 Kotlin 2.5.0 / Compose Multiplatform 1.13.0 / AGP 9.4.1 / Gradle 9.8.1 实际解析并 sync 成功，无需调整版本。
- `./gradlew :core:ui:compileKotlinJvm`：通过。
- `./gradlew :core:ui:jvmTest`：通过。测试覆盖 Light/Dark 语义色、显式 `colors` 覆盖、appearance 动态切换、radius/spacing/motion CompositionLocal，以及 Button 全 variant/size 组合、点击回调、disabled/loading 不接受点击。
- `./gradlew :core:ui:compileAndroidMain`：通过（AGP 9.4.1，`kotlin { android { ... } }`）。没有 Android 设备或模拟器运行。
- `./gradlew :core:ui:compileKotlinIosArm64`：在 Linux 主机上编译 klib 通过。`iosSimulatorArm64` 仅保留目标配置，未运行/链接；没有 iOS 模拟器运行。
- `./gradlew :apps:showcase:compileKotlin`：通过。
- `./gradlew :apps:showcase:run`：在 `DISPLAY=:99` Xvfb 下启动窗口 “Kotlin UI Showcase”（1120x820）。Skiko 打印 `Cannot create Linux GL context` 并回退软件渲染，窗口正常显示。
- 通过 `xdotool` 点击 “Switch to Dark”，界面切换为 Dark；点击 Destructive，状态文字变为 “Destructive clicked.”。
- 截图（本地证据，按 `.gitignore` 未提交）：
  - `docs/artifacts/showcase-light.png`
  - `docs/artifacts/showcase-dark.png`
  - `docs/artifacts/showcase-dark-clicked.png`
- `:core:ui` 与 `:apps:showcase` 的 runtime/test classpath 检查无 `org.jetbrains.compose.material` 或 Material 3 依赖。
- `bun tooling/sync-registry.ts --check`：通过，`core/ui` 与 `registry` 对应文件一致。
- `bun tooling/cli/src/index.ts list` 与 `add button`：只打印计划，不复制文件。

### 未验证

- Android / iOS 实机与模拟器运行、iOS framework 链接与打包。
- 真实桌面环境（Wayland/X11 有 GL）下的窗口行为；当前只在 Xvfb 软件渲染下验证。
- 自动化视觉截图回归；Focus 环、hover/pressed 状态未做图像断言。
- CLI 实际复制文件（按约束未实现）。
- 没有执行 `wrangler deploy`，没有修改 `apps/docs`。

## 2026-12-21：文档站（前序任务，保留记录）

分支：`tszones/kotlin-ui-website`。文档站已上线 `kui.tszones.com`；以下为当时本地验证记录。

### 已运行

- Bun 1.4.3。lockfile：`apps/docs/bun.lock`。
- `cd apps/docs && bun run typecheck`：通过。
- `cd apps/docs && bun run build`：通过（Vite 7.3.6，TanStack Start 1.168.33，`@cloudflare/vite-plugin` 1.65.0）。产物含 `dist/server/wrangler.json`（name `kui-site`，assets `../client`）和 `dist/client`。
- `cd apps/docs && CI=1 bun run deploy:dry-run`：通过。wrangler 4.152.0，`--dry-run --strict`，读了 client assets，没有上传。不需要额外的 Cloudflare 环境变量。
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
