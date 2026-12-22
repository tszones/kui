// Part of `bun run build`. Writes the version of package.json into the pinned commands in README.md, which npm shows.

import { readFileSync, writeFileSync } from "node:fs";
import { join } from "node:path";
import { version } from "./package.json";

export const fillReadme = (text: string) => text.replace(/kui-kt@\d+\.\d+\.\d+[\w.-]*(?=[ `])/g, `kui-kt@${version}`);

if (import.meta.main) {
  const path = join(import.meta.dir, "README.md");
  const before = readFileSync(path, "utf8");
  const after = fillReadme(before);
  if (after !== before) writeFileSync(path, after);
}
