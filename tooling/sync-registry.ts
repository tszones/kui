#!/usr/bin/env bun

import { existsSync, mkdirSync, readFileSync, readdirSync, rmSync, writeFileSync } from "node:fs";
import { dirname, resolve } from "node:path";
import { fileURLToPath } from "node:url";
import { isScreen, readSourceRegistry } from "./cli/src/registry";
import { parseThemeName, palettes, readTheme, resolveTheme, themeName, type Themes } from "./cli/src/theme";
import { buildIcons } from "./icons/build";

type RegistryFile = {
  path: string;
  target: string;
};

type RegistryItem = {
  name: string;
  type: string;
  sourceSet?: string;
  files: RegistryFile[];
};

type Registry = {
  items: RegistryItem[];
};

const repoRoot = resolve(dirname(fileURLToPath(import.meta.url)), "..");
const registryRoot = resolve(repoRoot, "registry");
const examplesRoot = resolve(repoRoot, "examples/src/commonMain/kotlin/dev/kui");
const registry = readSourceRegistry(registryRoot) as Registry;

const checkOnly = process.argv.includes("--check");
let changed = 0;
let mismatched = 0;

for (const item of registry.items) {
  // A screen uses single icons, which only the examples have.
  const sourceRoot = isScreen(item)
    ? examplesRoot
    : resolve(repoRoot, `core/ui/src/${item.sourceSet === "desktop" ? "jvmMain" : "commonMain"}/kotlin/dev/kui`);
  for (const file of item.files) {
    if (!file.target.startsWith("ui/")) {
      console.error(`Unsupported target (expected ui/ prefix): ${file.target}`);
      mismatched += 1;
      continue;
    }
    const sourcePath = resolve(sourceRoot, file.target.slice("ui/".length));
    const registryPath = resolve(registryRoot, file.path);

    if (!existsSync(sourcePath)) {
      console.error(`Missing source: ${sourcePath}`);
      mismatched += 1;
      continue;
    }
    if (checkOnly && !existsSync(registryPath)) {
      console.error(`Missing registry file: ${registryPath}`);
      mismatched += 1;
      continue;
    }

    const source = readFileSync(sourcePath, "utf8");
    const copy = existsSync(registryPath) ? readFileSync(registryPath, "utf8") : undefined;
    if (source === copy) continue;

    if (checkOnly) {
      console.error(`Out of sync: ${file.path} differs from ${sourcePath}`);
      mismatched += 1;
    } else {
      mkdirSync(dirname(registryPath), { recursive: true });
      writeFileSync(registryPath, source);
      console.log(`Synced: ${file.path}`);
      changed += 1;
    }
  }
}

// The examples use icons as a project does: one file for each, as `kui add icon/<name>` writes it.
const iconRoot = resolve(examplesRoot, "components/icon");
const examples = ["examples", "usage", "screens"].flatMap((directory) =>
  readdirSync(resolve(examplesRoot, directory), { recursive: true, encoding: "utf8" })
    .filter((name) => name.endsWith(".kt"))
    .map((name) => readFileSync(resolve(examplesRoot, directory, name), "utf8")),
);
const iconFiles = new Map(buildIcons().icons.map(({ property, item }) => [property, item.files[0]!]));
const wanted = new Map<string, string>();
for (const property of new Set(examples.flatMap((code) => [...code.matchAll(/\bKuiIcons\.(\w+)/g)].map((match) => match[1]!)))) {
  const file = iconFiles.get(property);
  if (file) {
    wanted.set(file.target.split("/").at(-1)!, file.content);
  } else {
    console.error(`The examples use KuiIcons.${property}, which is not a Lucide icon`);
    mismatched += 1;
  }
}
for (const name of new Set([...wanted.keys(), ...(existsSync(iconRoot) ? readdirSync(iconRoot) : [])])) {
  const path = resolve(iconRoot, name);
  const content = wanted.get(name);
  if (content === (existsSync(path) ? readFileSync(path, "utf8") : undefined)) continue;
  if (checkOnly) {
    console.error(`${content ? "Out of sync" : "Not used by any example"}: ${path}`);
    mismatched += 1;
  } else {
    if (content) {
      mkdirSync(iconRoot, { recursive: true });
      writeFileSync(path, content);
    } else {
      rmSync(path);
    }
    console.log(`Synced: ${name} for the examples`);
    changed += 1;
  }
}

// Every theme that the registry offers, for the contrast tests in Kotlin: one line for each palette.
const themes = JSON.parse(readFileSync(resolve(registryRoot, "theme/themes.json"), "utf8")) as Themes;
const originalTheme = readTheme(readFileSync(resolve(repoRoot, "core/ui/src/commonMain/kotlin/dev/kui/theme/KuiThemeDefaults.kt"), "utf8"));
const themeList = Object.keys(themes.bases)
  .flatMap((base) => [undefined, ...Object.keys(themes.accents)].map((accent) => themeName({ base, accent })))
  .flatMap((name) => {
    const theme = resolveTheme(originalTheme, parseThemeName(name, themes), themes);
    return palettes.map((palette) => [name, palette, ...Object.entries(theme[palette]).map(([role, color]) => `${role}=${color}`)].join(" "));
  });
const themeListPath = resolve(repoRoot, "core/ui/src/jvmTest/resources/themes.txt");
const themeListText = `${themeList.join("\n")}\n`;
if (!existsSync(themeListPath) || readFileSync(themeListPath, "utf8").replaceAll("\r\n", "\n") !== themeListText) {
  if (checkOnly) {
    console.error(`Out of sync: ${themeListPath}`);
    mismatched += 1;
  } else {
    mkdirSync(dirname(themeListPath), { recursive: true });
    writeFileSync(themeListPath, themeListText);
    console.log("Synced: themes.txt for the tests");
    changed += 1;
  }
}

if (mismatched > 0) {
  console.error(`Registry check failed: ${mismatched} mismatch(es).`);
  process.exitCode = 1;
} else if (checkOnly) {
  console.log("Registry matches core/ui.");
} else {
  console.log(`Registry sync complete: ${changed} file(s) updated.`);
}
