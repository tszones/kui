# AGENTS.md

Kotlin UI 是 source-first 的 Compose Multiplatform 组件系统：组件源码复制进业务项目，不是运行时依赖库。

## 仓库结构

| 路径 | 作用 |
| --- | --- |
| `core/ui` | 组件开发模块（包名 `dev.kui`），业务项目不应依赖它 |
| `registry/` | 分发给用户的源码模板与 `registry.json` |
| `tooling/sync-registry.ts` | 把 `core/ui` 源码同步/校验到 `registry/` |
| `tooling/cli` | Bun CLI（`init` 写配置，`add` 复制源码并保护已有文件，`list`/`help`） |
| `apps/showcase` | Compose Desktop Showcase |
| `apps/docs` | Fumadocs（TanStack Start）文档站，内容为 MDX，独立 `package.json` 与 `bun.lock` |
| `docs/` | 架构、验证记录 |

## 构建与验证

需要 Bun 1.4.3 与 JDK 17（`mise.toml` 只固定 Bun；JDK 17 由系统提供）。
提交前运行统一入口：

```bash
bun run check            # registry 一致性检查 + :core:ui:jvmTest + :apps:showcase:compileKotlin + CLI 测试
bun run check:registry   # 仅 registry 一致性
bun run check:kotlin     # 仅 Kotlin 测试与 Showcase 编译
bun run check:cli        # 仅 CLI 测试（bun test tooling/cli）
```

其它常用命令：

```bash
bun run registry:sync
./gradlew :apps:showcase:run
bun run docs:build
```

Pre-commit 钩子：`git config core.hooksPath .githooks`（在 clone/worktree 中各执行一次），至少运行 `registry:check`，缺 Bun 时失败。

## Source of Truth

- `core/ui/src/commonMain/kotlin/dev/kui/` 是组件唯一开发源。
- `registry/` 是分发模板，必须与 `core/ui` 保持一致；改动组件后运行 `bun run registry:sync`，再通过 `bun run registry:check`。新增文件需同步更新 `registry/registry.json`。
- `apps/docs` 独立依赖与 lockfile，不并入根 workspace；修改文档站需在 `apps/docs` 内操作。
- 文档站组件预览（`apps/docs/src/components/kui`）是独立 React 复刻，不代表 Kotlin 渲染结果；尺寸与状态以 Kotlin 源码为准。色值、安装文件清单与源码在构建期读取 `registry/`，不要手抄。

## 边界

- JavaScript/TypeScript 只用 Bun，不用 npm / pnpm / yarn。
- 不引入 Material 3 或 `org.jetbrains.compose.material` 依赖；`KuiButton` 仅用 Compose Runtime / Foundation / UI / Animation。
- 不擅自部署（`wrangler deploy`）或发布包（Maven / npm）。
- 未实际运行的验证不得写成通过；只做编译验证的项要标明未做实机/运行验证。
- 不擅自新增 CI workflow、发布流程或 `orca.yaml`。

## 提交规范

- 标题：`type(scope): 摘要`（如 `feat(showcase): ...`、`chore(workflow): ...`）。
- 正文写清为什么改、改了什么、实际运行的验证命令与结果，以及未验证项。
- 一个任务一个 commit；完成前保证 `git status` 干净。

## 文档影响

改动组件、构建、工具链或验证范围时，同步更新 `README.md`、`docs/architecture.md` 与 `docs/artifacts/verification.md`，保持文档与代码一致。
