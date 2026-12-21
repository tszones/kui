#!/usr/bin/env bun

import {
  existsSync,
  mkdirSync,
  readFileSync,
  writeFileSync,
} from "node:fs";
import { dirname, join, relative, resolve } from "node:path";
import { fileURLToPath } from "node:url";

type RegistryFile = {
  path: string;
  target: string;
};

type RegistryItem = {
  name: string;
  title: string;
  description: string;
  type: string;
  dependencies: string[];
  registryDependencies: string[];
  files: RegistryFile[];
};

type Registry = {
  name: string;
  version: string;
  items: RegistryItem[];
};

type KuiConfig = {
  style: string;
  platform: string;
  sourceDir: string;
  componentsDir: string;
  themeDir: string;
};

type InstallStatus = "write" | "skip" | "conflict";

type InstallEntry = {
  item: string;
  source: string;
  target: string;
  relativeTarget: string;
  status: InstallStatus;
};

const repoRoot = resolve(dirname(fileURLToPath(import.meta.url)), "../../..");
const registryRoot = resolve(repoRoot, "registry");
const registry = JSON.parse(
  readFileSync(resolve(registryRoot, "registry.json"), "utf8"),
) as Registry;

const configFileName = "kui.json";
const defaultConfig: KuiConfig = {
  style: "neutral",
  platform: "multiplatform",
  sourceDir: "composeApp/src/commonMain/kotlin",
  componentsDir: "ui/components",
  themeDir: "ui/theme",
};

const [command = "help", ...rest] = process.argv.slice(2);

switch (command) {
  case "init":
    runInit();
    break;
  case "add":
    runAdd(rest);
    break;
  case "list":
    runList();
    break;
  case "help":
  case "--help":
  case "-h":
    printHelp();
    break;
  default:
    console.error(`Unknown command: ${command}`);
    printHelp();
    process.exitCode = 1;
}

function printHelp(): void {
  console.log(`Kotlin UI CLI (v0.1)

Usage:
  kui init
  kui add <item> [--dry-run]
  kui list
  kui help

Commands:
  init              Write kui.json in the current directory. Never overwrites.
  add <item>        Copy an item and its registryDependencies into the project.
                    Existing files with different content are left untouched and
                    reported as conflicts (non-zero exit). --dry-run prints the
                    planned writes, skips, and conflicts without touching disk.
  list              List available registry items.

Reads registry/registry.json from this repository. Not published to npm.
`);
}

function runInit(): void {
  const cwd = process.cwd();
  const configPath = resolve(cwd, configFileName);

  if (existsSync(configPath)) {
    console.error(`${configFileName} already exists at ${configPath}`);
    console.error("Left unchanged. Delete it first if you want to regenerate it.");
    process.exitCode = 1;
    return;
  }

  writeFileSync(configPath, `${JSON.stringify(defaultConfig, null, 2)}\n`);
  console.log(`Created ${configFileName}:`);
  console.log(`  style: ${defaultConfig.style}`);
  console.log(`  platform: ${defaultConfig.platform}`);
  console.log(`  sourceDir: ${defaultConfig.sourceDir}`);
  console.log(`  componentsDir: ${defaultConfig.componentsDir}`);
  console.log(`  themeDir: ${defaultConfig.themeDir}`);
}

function runList(): void {
  console.log(`${registry.name} ${registry.version}`);
  for (const item of registry.items) {
    console.log(`${item.name}\t${item.type}\t${item.title}\t${item.description}`);
  }
}

function runAdd(args: string[]): void {
  const dryRun = args.includes("--dry-run");
  const name = args.find((arg) => !arg.startsWith("-"));

  if (!name) {
    console.error("Usage: kui add <item> [--dry-run]");
    console.error(`Known items: ${knownItems()}`);
    process.exitCode = 1;
    return;
  }

  const item = registry.items.find((entry) => entry.name === name);
  if (!item) {
    console.error(`No registry item named "${name}".`);
    console.error(`Known items: ${knownItems()}`);
    process.exitCode = 1;
    return;
  }

  const config = readConfig();
  if (!config) return;

  const order = resolveInstallOrder(item);
  if (!order) return;

  const entries: InstallEntry[] = [];
  for (const entryItem of order) {
    for (const file of entryItem.files) {
      entries.push(planFile(cwd(), config, entryItem.name, file));
    }
  }

  console.log(
    `${dryRun ? "Dry run: " : ""}Installing ${item.name} (${order.map((entry) => entry.name).join(" -> ")})`,
  );

  let written = 0;
  let skipped = 0;
  let conflicts = 0;

  for (const entry of entries) {
    if (entry.status === "write") {
      written += 1;
      if (dryRun) {
        console.log(`  would write  ${entry.relativeTarget}  [${entry.item}]`);
      } else {
        mkdirSync(dirname(entry.target), { recursive: true });
        writeFileSync(entry.target, readFileSync(entry.source));
        console.log(`  write        ${entry.relativeTarget}  [${entry.item}]`);
      }
    } else if (entry.status === "skip") {
      skipped += 1;
      console.log(`  skip         ${entry.relativeTarget}  [${entry.item}] (identical)`);
    } else {
      conflicts += 1;
      console.log(
        `  conflict     ${entry.relativeTarget}  [${entry.item}] (differs; left unchanged)`,
      );
    }
  }

  if (dryRun) {
    console.log(
      `Dry run complete: ${written} to write, ${skipped} identical, ${conflicts} conflict(s). No files changed.`,
    );
  } else {
    console.log(
      `Done: ${written} written, ${skipped} identical, ${conflicts} conflict(s).`,
    );
  }

  if (conflicts > 0) {
    console.error(
      `Conflict: ${conflicts} existing file(s) differ from the registry and were not overwritten.`,
    );
    process.exitCode = 1;
  }
}

function knownItems(): string {
  return registry.items.map((item) => item.name).join(", ");
}

function cwd(): string {
  return process.cwd();
}

function readConfig(): KuiConfig | null {
  const configPath = resolve(cwd(), configFileName);
  if (!existsSync(configPath)) {
    console.error(`No ${configFileName} found in ${cwd()}.`);
    console.error("Run `kui init` first to create it.");
    process.exitCode = 1;
    return null;
  }

  let parsed: unknown;
  try {
    parsed = JSON.parse(readFileSync(configPath, "utf8"));
  } catch (error) {
    console.error(`Could not parse ${configPath}: ${(error as Error).message}`);
    process.exitCode = 1;
    return null;
  }

  if (!parsed || typeof parsed !== "object") {
    console.error(`${configPath} must contain a JSON object.`);
    process.exitCode = 1;
    return null;
  }

  const record = parsed as Record<string, unknown>;
  const required: Array<keyof KuiConfig> = [
    "style",
    "platform",
    "sourceDir",
    "componentsDir",
    "themeDir",
  ];
  for (const key of required) {
    if (typeof record[key] !== "string" || record[key].trim() === "") {
      console.error(`${configPath} is missing a non-empty "${key}" string.`);
      process.exitCode = 1;
      return null;
    }
  }

  return record as KuiConfig;
}

function resolveInstallOrder(root: RegistryItem): RegistryItem[] | null {
  const order: RegistryItem[] = [];
  const visited = new Set<string>();
  const visiting = new Set<string>();

  function visit(item: RegistryItem): boolean {
    if (visited.has(item.name)) return true;
    if (visiting.has(item.name)) {
      console.error(`Registry dependency cycle detected at "${item.name}".`);
      process.exitCode = 1;
      return false;
    }

    visiting.add(item.name);
    for (const dependencyName of item.registryDependencies) {
      const dependency = registry.items.find((entry) => entry.name === dependencyName);
      if (!dependency) {
        console.error(
          `Registry item "${item.name}" depends on unknown item "${dependencyName}".`,
        );
        process.exitCode = 1;
        return false;
      }
      if (!visit(dependency)) return false;
    }
    visiting.delete(item.name);
    visited.add(item.name);
    order.push(item);
    return true;
  }

  return visit(root) ? order : null;
}

function planFile(
  projectRoot: string,
  config: KuiConfig,
  itemName: string,
  file: RegistryFile,
): InstallEntry {
  const source = resolve(registryRoot, file.path);
  const destinationRelative = mapTarget(config, file.target);
  const target = resolve(projectRoot, config.sourceDir, destinationRelative);

  let status: InstallStatus = "write";
  if (existsSync(target)) {
    const existing = readFileSync(target);
    const incoming = readFileSync(source);
    status = existing.equals(incoming) ? "skip" : "conflict";
  }

  return {
    item: itemName,
    source,
    target,
    relativeTarget: relative(projectRoot, target),
    status,
  };
}

function mapTarget(config: KuiConfig, target: string): string {
  const themePrefix = "ui/theme/";
  const componentsPrefix = "ui/components/";

  if (target.startsWith(themePrefix)) {
    return join(config.themeDir, target.slice(themePrefix.length));
  }
  if (target.startsWith(componentsPrefix)) {
    return join(config.componentsDir, target.slice(componentsPrefix.length));
  }

  throw new Error(`Unsupported registry file target: ${target}`);
}
