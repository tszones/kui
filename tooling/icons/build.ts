import { readFileSync } from "node:fs";
import { resolve } from "node:path";
import type { RegistryItem } from "../cli/src/registry";
import { convertSvg, iconPropertyName, iconSource } from "../cli/src/svg";
import { mirroredIcons } from "./mirrored";

type Lucide = {
  version: string;
  icons: Record<string, { shapes: string; tags: string[] }>;
  aliases: Record<string, string>;
};

export type Icon = {
  name: string;
  /** The Kotlin name: `KuiIcons.<property>`. */
  property: string;
  svg: string;
  tags: string[];
  mirrored: boolean;
  item: RegistryItem;
};

/** Names that differ only in case would be one file on macOS and Windows. */
const fileNames: Record<string, string> = { letters: "LettersIcon" };

/** Every Lucide icon as a registry item. */
export function buildIcons(): { version: string; icons: Icon[]; aliases: Record<string, string> } {
  const lucide: Lucide = JSON.parse(readFileSync(resolve(import.meta.dirname, "lucide.json"), "utf8"));
  const mirrored = mirroredIcons(Object.keys(lucide.icons));
  const files = new Map<string, string>();
  const icons = Object.entries(lucide.icons).map(([name, { shapes, tags }]) => {
    const property = iconPropertyName(name);
    if (!property) throw new Error(`No Kotlin name for the icon ${name}`);
    const file = `${fileNames[name] ?? property}.kt`;
    const other = files.get(file.toLowerCase());
    if (other) throw new Error(`The icons ${other} and ${name} would both be ${file}. Add one to fileNames.`);
    files.set(file.toLowerCase(), name);

    const svg =
      '<svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24" fill="none" ' +
      `stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">${shapes}</svg>`;
    const content = iconSource(property, convertSvg(svg), {
      comment: `Lucide icon "${name}", ISC License: https://lucide.dev/license`,
      autoMirror: mirrored.has(name),
    });
    const title = name.replaceAll("-", " ").replace(/^./, (letter) => letter.toUpperCase());
    const item: RegistryItem = {
      name: `icon/${name}`,
      title,
      description: `The ${name} icon of Lucide.`,
      type: "registry:icon",
      dependencies: [],
      registryDependencies: ["icon"],
      files: [{ path: `icon/${file}`, target: `ui/components/icon/${file}`, type: "registry:file", content }],
      example: [`KuiIcon(KuiIcons.${property}, contentDescription = "${title}")`],
    };
    return { name, property, svg, tags, mirrored: mirrored.has(name), item };
  });
  return { version: lucide.version, icons, aliases: lucide.aliases };
}
