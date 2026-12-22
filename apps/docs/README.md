# Docs

The kui.tszones.com site: [Fumadocs](https://fumadocs.dev) on TanStack Start, deployed as the Cloudflare Worker `kui-site`. It has its own `package.json` and `bun.lock` and is not part of a Bun workspace.

```bash
bun install
bun run dev             # http://127.0.0.1:4317
bun run typecheck
bun run build
bun run preview
bun run deploy:dry-run  # after a build; uploads nothing
```

From the repository root the same commands are `bun run docs:install`, `docs:dev`, `docs:build`, `docs:preview`, and `docs:deploy:dry-run`. `bun run deploy` is the real deploy.

`compatibility_date` in `wrangler.jsonc` is `2026-10-26` because the workerd in wrangler 4.152.0 rejects anything newer.

## Where things live

| Path | Contents |
| --- | --- |
| `content/docs` | Pages in MDX. `meta.json` files set the sidebar order. |
| `content/snippets/cli-setup.mdx` | The one place that explains how to get `kui`. Replace this file when that changes. |
| `src/components/docs/mdx.tsx` | Components MDX can use without importing them |
| `src/components/docs/previews.tsx` | Preview scenes, keyed by name, and the tiles on `/docs/components` |
| `src/components/kui` | React replicas of the Kotlin components, for previews |
| `src/components/home/panels.tsx` | Example panels on the home page, one array per column |
| `vite-plugins` | Build-time reading of `registry/` and the Gradle files |

Nothing is copied by hand from Kotlin. At build time the plugins parse color, type, radius, spacing, and motion values from `registry/theme`, read versions from `gradle/`, and highlight the source files shown on the Manual and Source sections. File lists and Gradle modules come from `registry/registry.json`. The build fails if a value it needs is gone.

Search is a static index. `vite build` prerenders `/search.json`, and the browser searches it locally.

## Add a component page

The item has to be in `registry/registry.json` first.

1. Add the React replica to `src/components/kui/index.tsx`. Take sizes, paddings, and states from the Kotlin source.
2. Add its scenes to `previews` in `src/components/docs/previews.tsx`: `<slug>`, `<slug>-variants`, and so on. Add a `thumbnails` entry if the main scene does not fit a small tile.
3. Copy `content/docs/components/button.mdx` to `<slug>.mdx` and edit it. Keep the order: preview, Installation, Usage, Examples, API Reference, Source. `<Installation name="…" />` and `<ComponentSource name="…" />` take the registry item name.
4. Run `bun run typecheck && bun run build`.

The sidebar, the overview grid, search, and previous/next links pick the page up from its file.
