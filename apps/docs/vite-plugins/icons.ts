import type { Plugin } from "vite";
import { buildIcons } from "../../../tooling/icons/build";

const ALL_ID = "virtual:kui-icons";
const FIRST_ID = "virtual:kui-first-icons";
/** Enough to fill the first screen before the rest arrives. */
const FIRST = 120;

/**
 * - `virtual:kui-icons` gives every icon with its shapes and tags. It is large, so import it with `import()`.
 * - `virtual:kui-first-icons` gives the first icons, how many there are, and the version of Lucide.
 */
export function kuiIcons(): Plugin {
  let built: ReturnType<typeof buildIcons> | undefined;
  return {
    name: "kui-icons",
    resolveId(id) {
      if (id === ALL_ID || id === FIRST_ID) return `\0${id}`;
    },
    load(id) {
      if (id !== `\0${ALL_ID}` && id !== `\0${FIRST_ID}`) return;
      built ??= buildIcons();
      const icons = built.icons.map(({ name, svg, tags, mirrored }) => ({
        name,
        shapes: svg.replace(/^<svg[^>]*>|<\/svg>$/g, ""),
        tags,
        ...(mirrored ? { mirrored } : {}),
      }));
      const value =
        id === `\0${ALL_ID}`
          ? { icons, aliases: built.aliases }
          : { icons: icons.slice(0, FIRST), count: icons.length, version: built.version };
      // The browser reads JSON faster than the same data written as JavaScript.
      return `export default JSON.parse(${JSON.stringify(JSON.stringify(value))});`;
    },
  };
}
