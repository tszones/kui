# Docs

TanStack Start site for Kotlin UI. Own `package.json` and `bun.lock`. Not part of a Bun workspace.

```bash
bun install
bun run dev
bun run build
bun run preview
```

From the repository root, the same commands are `bun run docs:install`, `bun run docs:dev`, `bun run docs:build`, and `bun run docs:preview`.

Dev and preview listen on `127.0.0.1:4317`.

Cloudflare Worker config is `wrangler.jsonc` (`kui-site`, custom domain `kui.tszones.com`). `compatibility_date` is `2026-10-26` because wrangler 4.152.0's workerd rejects anything newer. After `bun run build`:

```bash
bun run deploy:dry-run
```

That runs `wrangler deploy --config dist/server/wrangler.json --dry-run --strict` and does not upload. `bun run deploy` is the real deploy and has not been run.
