# 验证记录

## 2026-12-21：工程流程加固（统一验证入口、mise、pre-commit、AGENTS.md）

分支：`tszones/kotlin-ui-workflow-hardening`（基于 `main` @ `381e18e`）。未修改 `apps/docs` 源码、Kotlin 组件实现、`KuiTheme`、`KuiButton`；未新增 CI / workflow / `orca.yaml`；未 push、部署或发布。

### 已运行

- `mise --version`：2026.11.8 linux-x64。
- `mise exec -- bun --version`：输出 `1.4.3`，由根 `mise.toml` 固定并实际生效。
- `mise exec -- java -version`：输出 `openjdk version "17.0.21.1"`，来自系统 JDK 17（`/usr/lib/jvm/java-17-openjdk-amd64`）。`mise ls java` 仅安装 Java 25，因此 `mise.toml` 不固定 Java，只在注释与 README 说明需要 JDK 17，避免触发未验证的 JDK 下载。
- `bun run check`：通过。先执行 `bun run check:registry`（`bun tooling/sync-registry.ts --check`，输出 `Registry matches core/ui.`），再执行 `bun run check:kotlin`（`./gradlew :core:ui:jvmTest :apps:showcase:compileKotlin`，`BUILD SUCCESSFUL`，`jvmTest` 与 `compileKotlin` 通过）。
- `.githooks/pre-commit`：`chmod +x`，可执行。正常状态运行输出 `Registry matches core/ui.` 并返回 0。
- 临时向 `registry/theme/files/KuiRadius.kt` 追加注释制造不一致：运行 `.githooks/pre-commit` 报 `Out of sync: theme/files/KuiRadius.kt differs from ...` 与 `Registry check failed: 1 mismatch(es).`，退出码 1；随后恢复文件，再次运行通过，`git status` 无残留改动。
- 用 `PATH=/usr/bin:/bin .githooks/pre-commit` 模拟缺少 Bun：提示 `bun not found in PATH` 并退出码 1。
- 在 `/home/shizheng/workspace/github/kotlin-ui` 执行 `git config core.hooksPath .githooks`，`git config --get core.hooksPath` 输出 `.githooks`（该设置与 worktree 共享）。主 checkout 当前仍在 `main`（尚无 `.githooks` 文件），钩子文件随本分支合并后在主 checkout 生效；本 worktree 已实际验证钩子通过/失败行为。
- `git status`：改动提交前仅包含本任务文件；提交后干净。

### 未验证 / 说明

- 未在 Windows / shell 差异环境测试 `.githooks/pre-commit`。
- 未由 mise 管理或下载 JDK 17；仅验证系统 JDK 17 可被 `mise exec --` 透传调用。
- 未运行 `./gradlew :apps:showcase:run` 的 GUI 交互验证（本任务未改组件行为），也未运行 Android/iOS 实机或 `apps/docs` 构建/部署。
- 未 push（仓库无 remote），未合并 `main`。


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

## 2026-12-21：文档站代码块语法高亮

分支：`tszones/kotlin-ui-docs-highlight`（基于 `main` @ `57eac57`）。仅修改 `apps/docs`（`code-block.tsx`、`styles.css`、`package.json`、`bun.lock`）与本验证记录；未修改 Kotlin 组件、`core/ui`、`registry`、根 `package.json`、验证脚本或部署配置；未 push、部署或合并 `main`。

### 方案

- 选用 `highlight.js@11.11.1` core 加按需语言注册（`bash`、`kotlin`、`typescript`、`javascript`、`json`、`xml`、`css`），在 `apps/docs` 内用 Bun 安装并更新 `bun.lock`。理由：同步 API、SSR/构建兼容、随包打包运行时不发网络请求，体积比完整语言包小。
- `CodeBlock` 在渲染前高亮并把 HTML token 重新切分为逐行片段；跨行 token 通过 span 栈在换行处闭合并在下一行重新打开，保持行号与每行 grid 布局。`text`/未知语言或高亮失败时退回纯文本。
- Bash 在官方语法基础上补充 `bun` 为 built_in，使站点里的 Bun CLI 命令有可见着色。
- 在 `styles.css` 增加 Light/Dark 两套 `--code-*` 语义变量，在 `.kui-code` 下为 keyword、string、comment、number、function/title、type/property、meta 等 token 定义克制配色，comment 使用斜体。

### 已运行

- `cd apps/docs && bun run typecheck`：通过。
- `cd apps/docs && bun run build`：通过（Vite 7.3.6 / TanStack Start 1.168.33）。
- `cd apps/docs && bun run deploy:dry-run`：通过，wrangler 4.152.0 `--dry-run --strict`，读取 client assets，未上传。
- 本地 `bun run preview` + Playwright 1.57.0 无头 Google Chrome，遍历 `/`、`/docs`、`/docs/installation`、`/docs/theming`、`/docs/components/button`、`/docs/architecture`，覆盖 1296×900 与 390×844、Light 与 Dark 共 24 组：
  - 无控制台错误 / page error，无页面横向溢出。
  - 所有代码块行文本都在 `pre` 内，`scrollWidth <= clientWidth`，390 下长行正常换行，行号与行内容对齐。
  - `bash` 与 `kotlin` 代码块均产生高亮 token，每块至少 2 种可见颜色（含默认前景色），token 颜色与代码块背景对比度均 ≥ 4.0；`text` 代码块保持纯文本回退。
  - 左上角语言标签与 Copy 按钮保留；每个页面首个代码块点击后文字变为 Copied，剪贴板内容为原始源码（首页为两条完整 Bun 命令，Button 页为 `bun tooling/cli/src/index.ts add button`）。
  - 截图（本地证据，按 `.gitignore` 未提交）：`docs/artifacts/highlight-<route>-<1296|390>-<light|dark>.png`，共 24 张。

### 未验证 / 说明

- 站点现有样例没有跨行注释/字符串；逐行重开 span 的逻辑已实现，但未用真实多行 token 样例做浏览器断言。
- `typescript` / `javascript` / `json` / `xml` / `css` 仅注册，站点当前没有这些语言的代码块，未做渲染断言。
- 仅验证 Chrome 无头渲染，未验证 Firefox / Safari 或真实 CLI 复制以外的系统剪贴板差异。
- 未执行 `bun run deploy`（按边界不部署）。

## 2026-12-21：CLI 真实安装与文档站现状修正

分支：`tszones/kotlin-ui-cli-docs-sync`（基于 `tszones/kotlin-ui-docs-highlight` @ `04d9e0d`）。修改 `tooling/cli`、CLI 测试、`apps/docs` 文案/样例、根 `package.json` 检查脚本及相关 README/AGENTS/架构文档；未修改 `core/ui` 与 `registry` 的 Kotlin 源码，未部署、未发布 Maven/npm、未 push、未合并 `main`。

### 已运行

- `bun run check`：通过。依次执行：
  - `bun run check:registry` → `Registry matches core/ui.`
  - `bun run check:kotlin` → `./gradlew :core:ui:jvmTest :apps:showcase:compileKotlin`，`BUILD SUCCESSFUL`（jvmTest 与 compileKotlin 通过/缓存命中）。
  - `bun run check:cli` → `bun test tooling/cli`，11 pass / 0 fail（临时目录测试 `init`、不覆盖已有配置、缺少配置与未知组件报错、theme→button 顺序、自定义目录、幂等、冲突不覆盖并非零退出、`--dry-run` 无写入、`list`）。测试只写系统临时目录并清理，不污染仓库。
- 临时目录实际运行 CLI：
  - `bun <repo>/tooling/cli/src/index.ts init` 生成 `kui.json`（Neutral / multiplatform / `composeApp/src/commonMain/kotlin`、`ui/components`、`ui/theme`）。
  - `add button` 先写 5 个 theme 文件、再写 3 个 button 文件到 `composeApp/src/commonMain/kotlin/ui/theme/` 与 `ui/components/button/`。
  - 修改本地 `KuiButton.kt` 后再次 `add button`：7 个相同文件跳过，`KuiButton.kt` 列为 conflict 且保持本地修改，退出码 1。
  - 再次 `init`：提示 `kui.json already exists`，不覆盖，退出码 1。
- `cd apps/docs && bun run typecheck`：通过（tsc 5.9.3，无输出）。
- `cd apps/docs && bun run build`：通过（Vite 7.3.6 / TanStack Start 1.168.33）。
- `cd apps/docs && CI=1 bun run deploy:dry-run`：通过（wrangler 4.152.0，读取 client assets，无上传、无部署）。
- 本地 `bun run preview` + Playwright 1.62.1 系统 Google Chrome 无头，遍历 `/`（Home）、`/docs`（Introduction）、`/docs/installation`、`/docs/theming`、`/docs/components/button`、`/docs/architecture`，覆盖 1296×900 与 390×844、Light 与 Dark 共 24 组：
  - 无控制台错误与 page error；无页面横向溢出；代码块行与 `pre` 均不横向溢出。
  - `bash` / `kotlin` 代码块均有 highlight.js token，`architecture` 的 `text` 树保持纯文本；Introduction 当前没有代码块（无 Copy/高亮断言对象），其余 5 个有代码块的页面首个 Copy 点击后显示 Copied，剪贴板内容与对应样例一致。
  - Home 与 Button 页的 React 预览点击 Default 显示 “Default clicked.”，Button 页点击 Link 显示 “Link clicked.”，Loading 按钮 disabled 且含旋转 spinner。
  - Light/Dark 由 emulated color-scheme 驱动页面 `dark` class；另验证 header 主题按钮切换后 `localStorage["kui-theme"] = "dark"`。
  - 截图（本地证据，按 `.gitignore` 未提交）：`docs/artifacts/cli-docs-<home|introduction|installation|theming|button|architecture>-<1296|390>-<light|dark>.png`，共 24 张。
- `git status`：提交前仅包含本任务文件；提交后干净。

### 未验证 / 说明

- Android / iOS 仍只做了编译验证，没有设备或模拟器运行；本任务没有重跑 `./gradlew :apps:showcase:run` 的 GUI。
- 未验证 Firefox / Safari 或真实移动设备；浏览器检查为 Chrome 无头。
- 未执行 `wrangler deploy` / `bun run docs:deploy`，未发布 npm/Maven 包，未 push。

## 2026-12-21：阶段 5 Wave 1（Typography/KuiText、Surface、IconButton、Badge、Card、Separator）

分支：`tszones/kotlin-ui-components-wave-1`（基于 `main` @ `bee4f56`）。未合并 `main`、未 push、未部署、未发布 npm/Maven。文档站未执行 `wrangler deploy`，只运行了 `deploy:dry-run`。

### 实现范围

- `theme/`：新增 `KuiTypography`（display / heading / title / body / label / caption 的 TextStyle token）与 `LocalKuiTypography`；`KuiTheme` 增加带默认值 `KuiTypography.Default` 的 `typography` 参数。
- `components/text/`：`KuiText`、`KuiTextVariant`。
- `components/surface/`：`KuiSurface`。
- `components/iconbutton/`：`KuiIconButton`、`KuiIconButtonVariant`、`KuiIconButtonSize`。
- `components/badge/`：`KuiBadge`、`KuiBadgeVariant`。
- `components/card/`：`KuiCard`、`KuiCardHeader`、`KuiCardTitle`、`KuiCardDescription`、`KuiCardContent`、`KuiCardFooter`。
- `components/separator/`：`KuiSeparator`、`KuiSeparatorOrientation`。
- `registry/registry.json` 增加 `text`、`surface`、`icon-button`、`badge`、`card`（依赖 `theme`、`text`、`surface`）、`separator`，`theme` 增加 `KuiTypography.kt`；源码同步到 `registry/`。
- `apps/showcase` 展示全部新组件、Typography、Light/Dark 与交互状态。
- `apps/docs` 新增 IconButton、Badge、Card、Separator 组件页与侧栏导航、React 预览和样例；更新 Theming、Architecture、Introduction、Home、Installation、根 meta、目录树与文案。
- 更新 `README.md`、`docs/architecture.md`、`core/ui/README.md`、`registry/README.md`、`apps/showcase/README.md`、`tooling/cli/README.md`。

### 已运行

- `bun run registry:sync`：同步 `KuiTheme.kt`、`KuiTypography.kt` 与所有新组件文件到 `registry/`。
- `bun run check`：通过。
  - `bun run check:registry` → `Registry matches core/ui.`
  - `bun run check:kotlin` → `./gradlew :core:ui:jvmTest :apps:showcase:compileKotlin`，`BUILD SUCCESSFUL`。`KuiThemeTest` 覆盖 typography 默认值与覆盖；`KuiTextTest`、`KuiSurfaceTest`、`KuiIconButtonTest`、`KuiBadgeTest`、`KuiCardTest`、`KuiSeparatorTest` 覆盖渲染、全部 variant/size、点击、disabled/loading 不接受点击、无障碍描述、非交互 badge 与 Card 组合。
  - `bun run check:cli` → `bun test tooling/cli`，13 pass / 0 fail（新增 `card` 依赖顺序安装、`icon-button`/`badge`/`separator` 安装、`list` 全 item 断言；原有 theme 文件数断言更新）。
- 临时目录实际安装：`kui init` 后依次执行 `add card`、`add icon-button`、`add badge`、`add separator`，退出码 0；`card` 先写 theme（6 文件）→ text（2）→ surface（1）→ card（1），后续 item 跳过相同 theme 文件并写入各自组件文件，生成 17 个文件。
- `./gradlew :apps:showcase:run`：在 `DISPLAY=:99` Xvfb（1280x960）下启动窗口 “Kotlin UI Showcase”（1120x820）。Skiko 打印 `Cannot create Linux GL context` 并回退软件渲染。窗口实际显示 Typography、Button、IconButton、Badge、Surface/Card、Separators；用 `xdotool` 点击 “Switch to Dark” 切换为深色，滚动到底部，点击 Card 的 “Create” 后状态文字变为 “Card create clicked.”。截图（本地证据，按 `.gitignore` 未提交）：
  - `docs/artifacts/showcase-wave1-light.png`
  - `docs/artifacts/showcase-wave1-dark.png`
  - `docs/artifacts/showcase-wave1-dark-bottom.png`
  - `docs/artifacts/showcase-wave1-dark-clicked.png`
- `apps/docs`：先执行 `bun install`（当前 worktree 起初没有 `apps/docs/node_modules`）。
  - `cd apps/docs && bun run typecheck`：通过（tsc 5.9.3）。
  - `cd apps/docs && bun run build`：通过（Vite 7.3.6 / TanStack Start 1.168.33），并生成包含 4 个新路由的 `routeTree.gen.ts`。
  - `cd apps/docs && CI=1 bun run deploy:dry-run`：通过（wrangler 4.152.0，`--dry-run --strict`，读取 27 个 client assets，无上传）。
- 本地 `bun run preview`（`http://127.0.0.1:4317`）+ Playwright 1.62.0 无头 Chromium 检查 `/`、`/docs`、`/docs/theming`、`/docs/architecture`、`/docs/components/button`、`/docs/components/icon-button`、`/docs/components/badge`、`/docs/components/card`、`/docs/components/separator`，覆盖 1296×900 与 390×844、Light 与 Dark 共 36 组：
  - 无控制台错误与 page error；无页面横向溢出；所有 `pre.kui-code` 无横向溢出。
  - bash/kotlin 代码块均有 highlight.js token；每页首个 Copy 点击后变为 Copied（剪贴板权限已授予）；Architecture 的 text 树保持纯文本。
  - 预览交互：Home 与 Button 点击 Default 显示 “Default clicked.”；IconButton 点击 “Default action” 显示 “Default clicked.”；Card 点击 “Create” 显示 “Create clicked.”；Badge 为无点击行为的 span；Separator 预览含 `hr`。
  - Theming 页包含 `KuiTypography` / `LocalKuiTypography` 文档；Architecture 页包含阶段 5 Wave 1 状态。
  - 截图（本地证据，按 `.gitignore` 未提交）：`docs/artifacts/wave1-<route>-<1296|390>-<light|dark>.png`，共 36 张。
- `git status`：提交前仅包含本任务文件；提交后干净。

### 未验证 / 说明

- Android / iOS 仍只做了既有 JVM 测试与 Showcase 编译，没有设备或模拟器运行；本任务没有重跑 Android/iOS 编译。
- 未在 Firefox / Safari 或真实移动设备验证文档站，浏览器检查为 Chrome 无头。
- 没有视觉回归测试；Showcase 的 hover/focus 状态仍依靠实现与手动点击检查。
- 没有执行 `wrangler deploy`、`git push`、合并 `main` 或任何 Maven / npm 发布。


## 2026-12-22：Registry 静态产物、CLI 远程安装与 npm 包就绪（不发布）

分支：`tszones/kotlin-ui-registry-cli`（基于 `tszones/kotlin-ui-components-wave-1` @ `4a920df`，已确认包含该 commit）。只在本 worktree 修改与提交；未修改 `apps/docs`、`core/ui`、`apps/showcase`，对 `registry/` 仅补充 README；未 push、未部署、未发布 npm/Maven，`tooling/cli/package.json` 保留 `"private": true`。

### 改动

- 新增 `tooling/build-registry.ts`：`bun run registry:build` 读取 `registry/registry.json` 与文件，校验缺文件、未知依赖、循环依赖、重复名与不安全路径，输出确定排序、无时间戳的 `dist/registry/index.json` + `<name>.json`（内联逐字节一致的 `content`）；支持 `--out <dir>`、`--source <dir>`、`--check`；`dist/` 已加入 `.gitignore`。
- `tooling/cli/src/index.ts`：支持 registry 来源优先级 `--registry` > `KUI_REGISTRY` > `kui.json.registry` > 默认值（源码运行默认仓库 `registry/`，打包运行默认 `https://kui.tszones.com/r`）；每次运行打印所用 registry；`init` 支持可选 `--registry` 写入 `kui.json` 且仍不覆盖；`add <item...>` 支持多个 item、远程 `<base>/<name>.json` 递归依赖解析（去重、环检测、依赖顺序）、冲突保护、`--dry-run` 与 Gradle 依赖汇总；`list` 支持本地/远程 index；10 秒超时、离线、404、非法 JSON 清晰报错非零退出；拒绝 `..`/绝对路径目标并限制写入 `kui.json` 配置目录。
- `tooling/cli/package.json`：候选包名 `kotlin-ui-cli`、`private: true`、`bin.kui` 指向 `dist/index.js`、`engines.node >= 20`、`files: ["dist","README.md"]`、`build` 用 `bun build ./src/index.ts --target=node --outfile=./dist/index.js`；新增根脚本 `registry:build`、`registry:build:check`、`cli:build`，`check` 接入 `registry:build`。
- 新增 `tooling/cli/test/registry-distribution.test.ts`（10 项，自带 fixture registry，不依赖仓库完整 item 列表）；更新 `tooling/cli/README.md`、根 `README.md`、`docs/architecture.md`、`registry/README.md`，新增 `docs/registry.md`（产物 schema 与站点集成说明）。

### 已运行

- `bun run registry:build`：`Built registry (8 items) into dist/registry`；`bun run registry:build:check`：`Registry build artifacts match source (9 files).`。
- `bun run check`：通过。
  - `check:registry` → `Registry matches core/ui.`
  - `registry:build` → `Built registry (8 items) into dist/registry`
  - `check:kotlin` → `./gradlew :core:ui:jvmTest :apps:showcase:compileKotlin`，`BUILD SUCCESSFUL`（jvmTest 与 compileKotlin 通过/缓存命中）
  - `check:cli` → `bun test tooling/cli`，23 pass / 0 fail（原有 13 项全部保留通过 + 新增 10 项：产物确定性/结构与逐字节 content、缺文件/未知依赖/循环报错、远程 list、单个/多个 item 依赖顺序与去重、冲突与 dry-run、404/离线/非法 JSON、source 优先级、路径逃逸、Node 打包产物冒烟）。
- 只读包名查询（`npm view <name> name version --json`）：
  - `kui` → 已占用，`0.1.10`
  - `kui-cli` → 已占用，`0.1.5`
  - `kotlin-ui` → 404 未占用
  - `kotlin-ui-cli` → 404 未占用
  - `@kotlin-ui/cli` → 404 未占用
  - `@kotlinui/cli` → 404 未占用
- `bun run cli:build`：生成 `tooling/cli/dist/index.js`（17.7 KB，首行 `#!/usr/bin/env node`）。
- `cd tooling/cli && npm pack --pack-destination /tmp/kui-pack`：生成 `/tmp/kui-pack/kotlin-ui-cli-0.1.0.tgz`；tarball 内容仅 `package/dist/index.js`、`package/package.json`、`package/README.md`（3 files，6.2 kB）。
- 临时目录端到端（Node 24.18.0，非 Bun 运行 CLI；用本地 HTTP 服务托管 `dist/registry/`）：`npm install --no-audit --no-fund --ignore-scripts /tmp/kui-pack/kotlin-ui-cli-0.1.0.tgz` 后执行 `kui --help`（退出 0）、`kui init --registry ...`、`kui add card --registry ...` 写入 theme 6 + text 2 + surface 1 + card 1 共 10 文件（退出 0）、重复 add 为 `0 written, 10 identical, 0 conflict(s)`、修改 `KuiCard.kt` 后再次 add 退出码 1 且报 conflict 并保留本地修改、`kui list` 列出 8 项。证据目录：`/tmp/kui-e2e/`、tarball `/tmp/kui-pack/kotlin-ui-cli-0.1.0.tgz`。
- `git status`：提交前仅包含本任务文件；提交后干净。

### 未验证 / 说明

- 未在 Bun 下直接运行 tarball 安装后的二进制（测试覆盖了 `bun` 直接运行源文件与 `bun build --target=node` 产物由 `node` 冒烟；tarball 由 `node` 端到端验证）。
- 未验证 Windows / macOS 下 `npm pack` 安装与 CLI 行为；只在 Linux + Node 24.18.0 + Bun 1.4.3 验证。
- 未验证真实网络环境（HTTPS、代理、DNS 失败）：远程测试用本机 `Bun.serve` 随机端口；离线用连接已关闭端口模拟。
- 未验证文档站 `/r/` 实际托管（`apps/docs` 属并行任务，未修改）；集成步骤见 `docs/registry.md`。
- 未发布 npm（`private: true` 保留），未部署，未 push，未合并 `main`。包名暂用 `kotlin-ui-cli`，最终名称与是否发布需主人决定。

## 2026-12-21：CLI 发布前复核、加固与按项目包名改写

分支：`tszones/kotlin-ui-registry-cli`（基于 `74cc6ff`）。只改 `tooling/**` 与仓库文档；未改 `apps/docs`、`core/ui`、`apps/showcase`、`registry/`；未 push、部署、发布，保留 `"private": true`。

### 复核结论

标「已复现」的问题在改动前用旧代码实际跑出；其余来自读代码。行为说明见 `tooling/cli/README.md`。

| 项目 | 严重度 | 发现 | 处理位置 |
| --- | --- | --- | --- |
| 路径 | 高 | 已复现：目录符号链接、悬空文件链接、悬空 `kui.json` 链接都会写到项目外，退出码 0 | `paths.ts` `inspectDestination`；`config.ts` 以 `wx` 创建 |
| 路径 | 中 | 已复现：target 接受反斜杠、空段、`C:` 段 | `paths.ts` `parseTarget` 白名单 |
| 响应 | 高 | 已复现：可安装任意扩展名（如 `run.sh`）；返回的 item 名与请求不符也接受 | 仅 `.kt`；`registry.ts` `validateItem` |
| 响应 | 中 | 缺字段静默补空；响应、文件、总量无上限；元数据控制字符直接进终端 | `registry.ts` 校验与 `limits`；`index.ts` 清洗错误输出 |
| 网络 | 中 | 任意主机的 `http://` 无提示；跟随任意重定向；带凭据的 URL 会被打印 | `registry.ts` `resolveRegistryBase`、`fetchJson` |
| 写入 | 中 | 已复现：中途失败留下 6 个文件，且无完整清单；直接写目标文件 | `install.ts` 先暂存再改名，失败回滚 |
| 命令行 | 中 | 已复现：`init --dry-run` 会写盘；`--registry --dry-run` 吞掉参数；`add --help` 被当成 item；多余参数被忽略 | `index.ts` `parseOptions` |
| 依赖 | 低 | 环检测、去重、顺序正确；环报错不含路径；依赖项 404 会误报为未知 item | `registry.ts` `resolveInstallOrder` |
| 命令行 | 低 | `list` 遇到损坏的 `kui.json` 时静默改用默认 registry | `config.ts` |
| 打包 | 低 | `dist/` 被忽略且无 `prepack`，直接 `npm pack` 会缺少或带旧产物 | `package.json` `prepack` |
| 构建 | 中 | `registry:build --out <dir>` 会清空任意目录 | `build-registry.ts` 拒绝非产物目录 |

无问题：默认 registry 为 HTTPS；源码中只有一处 `fetch`，测试断言只请求 index 与所需 item；冲突不覆盖、退出码 1 的语义保持不变。

### 已运行

- `bun run check`：通过。`Registry matches core/ui.`；`Built registry (8 items)`；`BUILD SUCCESSFUL`（Gradle 任务命中缓存）；CLI 测试 87 pass / 0 fail（原 23 项保留）。重定向、超时、大小上限的用例在 Bun 与 Node 24 下各跑一遍。
- TypeScript 5.9 `strict` 检查 `tooling/cli/src`（在 `/tmp` 临时安装，未加入仓库）：无错误。
- `npm pack`：3 个文件（`dist/index.js`、`README.md`、`package.json`），11.8 kB。
- tarball 端到端，本地 HTTP registry，分别用 Node 20.20.2、Node 24.18.0、Bun 1.4.3（`bunx --bun`）：`init --package com.example.app` → `add card --dry-run`（未写盘）→ `add card`（10 written）→ `grep 'dev\.kui'` 无结果 → 重复执行（10 identical，退出 0）→ 改动 `KuiCard.kt` 后退出 1 且保留改动。三者安装结果 `diff -r` 无差异。另在 PATH 无 node 时用 Bun 运行安装后的二进制成功。
- 改写后源码的编译：独立 Gradle 工程（本仓库 wrapper 与 version catalog，JDK 17），从 tarball CLI 安装到 `com.example.app`，外加一个从 `com.example.app.ui.*` import 的调用方，`./gradlew :composeApp:compileKotlinJvm`：仅 `card` 依赖链（10 文件）与全部 8 个 item（20 文件）都 `BUILD SUCCESSFUL`，class 位于 `com/example/app/ui/...`。
- 打包产物访问默认 registry：真实 HTTPS 可达，但 `https://kui.tszones.com/r/index.json` 返回 500（`/r/` 尚未接入），CLI 报 `Registry request failed (500)` 并退出 1。
- 证据（本机临时目录）：`/tmp/kui-review/`（`e2e/*.log`、`compile/*.log`、`check/*.log`、`old/` 为旧代码复现）。

### 未验证 / 说明

- Windows 与 macOS 未运行；盘符、反斜杠、保留名规则只在 Linux 上做了单元测试。
- 改写后的源码只编译了 JVM 目标，未编译 Android / iOS，未运行界面。
- 从真实 HTTPS registry 完整安装未验证，需等 `/r/` 上线。
- 进程在写入中被强制结束时无法回滚，可能留下 `.kui-*.tmp`；重跑 `add` 可补齐。
- 符号链接检查与改名之间仍有极小的竞态窗口，本机其他进程可利用；不在网络 registry 的威胁范围内。
