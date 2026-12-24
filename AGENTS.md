# AGENTS.md

Compose Multiplatform components that are copied into the user's project as source, not used as a library. Read [CONTRIBUTING.md](CONTRIBUTING.md) for setup, checks, and how to change a component, and [docs/architecture.md](docs/architecture.md) for the design.

| Path | Contents |
| --- | --- |
| `core/ui` | The only place components are developed (`dev.kui`) |
| `examples` | One file of examples per component, for the site, the Showcase, and the screenshot test, and the source of the screens |
| `registry` | Generated copies, and a hand-written `item.json` for the theme, each component, and each screen |
| `tooling` | Registry sync and build scripts, and the CLI |
| `templates/kmp-app` | A starting project for a Kui app on Android and the desktop, with a release workflow for native desktop installers and an Android APK. Its Kui files are copies of the registry, and `tooling/cli/test/template.test.ts` fails when they fall behind |
| `apps/showcase` | Compose for Desktop showcase, an extra |
| `apps/mobile` | Phone and tablet showcase UI, shared code |
| `apps/android` | Android app that hosts `apps/mobile` |
| `apps/docs` | Documentation site |
| `skills/kui` | Agent skill for coding assistants (`SKILL.md` and `reference.md`); installed with `npx skills add tszones/kui` |

- After changing `core/ui` or a screen, run `bun run registry:sync`. Before committing, run `bun run check`.
- Use Bun, not npm, pnpm, or yarn. Do not add Material dependencies.
- Do not deploy or publish packages unless asked.
- CI (`.github/workflows/ci.yml`) must pass before a change reaches `main`. Pin actions to a commit, keep permissions at `contents: read` and use no secrets. Only `release.yml` has more, for publishing and for the Android signing key.
- Never report a check as passed if you did not run it.
- Keep `README.md` and `docs/` in step with the code.
