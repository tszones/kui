# Third-party notices

The [MIT license](LICENSE) covers the original work in this repository. The material below keeps its own license.

## In this repository

| Material | Where | License |
| --- | --- | --- |
| Gradle Wrapper | `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar` | Apache License 2.0. The text is in the jar at `META-INF/LICENSE`. |
| Lucide icons, Copyright (c) 2026 Lucide Icons and Contributors | `tooling/icons/lucide.json`, and the icons made from it: `/r/icon/` on the site, what `kui add icon/<name>` writes, and `examples/src/commonMain/kotlin/dev/kui/components/icon` | ISC, with portions from Feather under MIT, in [tooling/icons/LICENSE](tooling/icons/LICENSE) |
| Geist (Latin subset), Copyright 2024 The Geist Project Authors | `examples/font/Geist.ttf` | SIL Open Font License 1.1, in [OFL.txt](examples/font/OFL.txt) |

The names of variants and semantic colors follow the conventions of [shadcn/ui](https://github.com/shadcn-ui/ui) (MIT, Copyright (c) 2023 shadcn). The neutral colors use values from the [Tailwind CSS](https://github.com/tailwindlabs/tailwindcss) palette (MIT, Copyright (c) Tailwind Labs, Inc.).

## Served by the documentation site

These are installed as packages when the site is built and are not stored here.

| Material | License |
| --- | --- |
| Geist and Geist Mono, Copyright 2024 The Geist Project Authors | SIL Open Font License 1.1, in [geist-OFL.txt](apps/docs/public/licenses/geist-OFL.txt) |
| Lucide icons | ISC, with portions from Feather under MIT |
| Compose Multiplatform and the Kotlin standard library, compiled to WebAssembly | Apache License 2.0 |
| Skiko, compiled to WebAssembly | Apache License 2.0 |
| Skia, compiled to WebAssembly, Copyright (c) 2011 Google Inc. | BSD 3-Clause, in [skia-LICENSE.txt](apps/docs/public/licenses/skia-LICENSE.txt) |
| Fumadocs, React, TanStack Router and Start, Base UI, Tailwind CSS, tailwind-merge, Zod | MIT |

Every package and version is listed in `apps/docs/bun.lock`.
