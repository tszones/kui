import { readFileSync } from "node:fs";
import { resolve } from "node:path";
import { highlightHast } from "fumadocs-core/highlight";
import { toHtml } from "hast-util-to-html";
import type { Plugin } from "vite";
import { codeThemes } from "./code-theme";
import { parseKuiTokens } from "./kotlin-theme";

const TOKENS_ID = "virtual:kui-tokens";
const PROJECT_ID = "virtual:kui-project";

/** `fun Name(` with its annotations and KDoc, up to the closing brace at column 0. */
function extractFunction(source: string, name: string, file: string): string {
  const lines = source.split("\n");
  const at = lines.findIndex((line) => line.startsWith(`fun ${name}(`));
  if (at < 0) throw new Error(`No top-level fun ${name} in ${file}`);
  let start = at;
  while (start > 0 && lines[start - 1]!.startsWith("@")) start -= 1;
  let end = at;
  while (end < lines.length && lines[end] !== "}") end += 1;
  return lines.slice(start, end + 1).join("\n");
}

/**
 * - `import x from "…/File.kt?highlight"` gives `{ code, html }`, highlighted at build time.
 *   Add `&fun=Name` to take a single top-level function.
 * - `virtual:kui-project` gives the toolchain versions from the Gradle files.
 * - `virtual:kui-tokens` gives the token values parsed from `registry/theme`.
 */
export function kuiRegistry(registryDir: string): Plugin {
  const themeDir = resolve(registryDir, "theme/files");
  return {
    name: "kui-registry",
    enforce: "pre",
    resolveId(id) {
      if (id === TOKENS_ID || id === PROJECT_ID) return `\0${id}`;
    },
    async load(id) {
      if (id === `\0${TOKENS_ID}`) {
        const tokens = parseKuiTokens((file) => {
          const path = resolve(themeDir, file);
          this.addWatchFile(path);
          return readFileSync(path, "utf8");
        });
        return `export default ${JSON.stringify(tokens)};`;
      }

      if (id === `\0${PROJECT_ID}`) {
        const gradleDir = resolve(registryDir, "../gradle");
        const catalog = readFileSync(resolve(gradleDir, "libs.versions.toml"), "utf8");
        const wrapper = readFileSync(resolve(gradleDir, "wrapper/gradle-wrapper.properties"), "utf8");
        const find = (text: string, pattern: RegExp) => {
          const value = text.match(pattern)?.[1];
          if (!value) throw new Error(`No match for ${pattern} in the Gradle files`);
          return value;
        };
        const versions = {
          kotlin: find(catalog, /^kotlin = "(.+)"$/m),
          compose: find(catalog, /^compose = "(.+)"$/m),
          agp: find(catalog, /^agp = "(.+)"$/m),
          gradle: find(wrapper, /gradle-([\d.]+)-(?:bin|all)\.zip/),
        };
        return `export default ${JSON.stringify(versions)};`;
      }

      const [path, query] = id.split("?", 2);
      if (!path?.endsWith(".kt") || !query) return;
      const params = new URLSearchParams(query);
      if (!params.has("highlight")) return;

      this.addWatchFile(path);
      const source = readFileSync(path, "utf8").trimEnd();
      const fn = params.get("fun");
      const code = fn ? extractFunction(source, fn, path) : source;
      const tree = await highlightHast(code, { lang: "kotlin", themes: codeThemes, defaultColor: false });
      return `export default ${JSON.stringify({ code, html: toHtml(tree) })};`;
    },
  };
}
