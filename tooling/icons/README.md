# Icons

What `kui add icon/<name>` installs. The registry build turns every [Lucide](https://lucide.dev) icon into a Kotlin file; none of these files are stored here.

| File | Contents |
| --- | --- |
| `lucide.json` | The shapes, tags, and old names of all icons, one icon per line. Written by `update.ts`. |
| `LICENSE` | The license of Lucide. Written by `update.ts`. |
| `mirrored.ts` | Which icons flip in right-to-left layouts, and why |
| `build.ts` | Makes the registry items. `tooling/build-registry.ts` calls it. |
| `compare` | Draws every icon with Compose and with Chromium and compares the pixels |

The conversion itself is `tooling/cli/src/svg.ts`, because `kui add ./logo.svg` uses it too.

## Update Lucide

1. `bun tooling/icons/update.ts <version>`. It downloads `lucide-static` from npm and checks the checksum. Without a version it writes the current one again, which should change nothing.
2. `bun run registry:build`. It fails when a new icon has left or right in its name and is not in `mirrored.ts`, and when two names would be the same file on macOS or Windows.
3. Look at the new icons for other arrows and lists that should flip.
4. `bun tooling/icons/compare/compare.ts <path to chrome>`. It compiles all icons, prints how far they are from the browser, and fails when one is over the limit. `compare/build/result/worst.png` shows the worst ones side by side.

An icon whose shape changed is a conflict for people who have installed the old one: `kui add` keeps their file.
