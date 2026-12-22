#!/usr/bin/env node

import {
  existsSync,
  mkdirSync,
  readFileSync,
  writeFileSync,
} from "node:fs";
import { dirname, isAbsolute, join, relative, resolve, sep } from "node:path";
import { fileURLToPath } from "node:url";

type RegistryFile = {
  path: string;
  target: string;
  type?: string;
  content?: string;
};

type RegistryItem = {
  name: string;
  title: string;
  description: string;
  type: string;
  category?: string;
  dependencies: string[];
  registryDependencies: string[];
  files: RegistryFile[];
};

type RegistryIndex = {
  schemaVersion?: number;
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
  registry?: string;
};

type InstallStatus = "write" | "skip" | "conflict";

type InstallEntry = {
  item: string;
  content: string;
  target: string;
  relativeTarget: string;
  status: InstallStatus;
};

const scriptPath = fileURLToPath(import.meta.url);
const repoRoot = resolve(dirname(scriptPath), "../../..");
const repoRegistryRoot = resolve(repoRoot, "registry");
const isRepoSource = scriptPath.endsWith(`${sep}tooling${sep}cli${sep}src${sep}index.ts`);
const defaultRegistry = isRepoSource ? repoRegistryRoot : "https://kui.tszones.com/r";
const configFileName = "kui.json";
const fetchTimeoutMs = 10_000;
const defaultConfig: KuiConfig = {
  style: "neutral",
  platform: "multiplatform",
  sourceDir: "composeApp/src/commonMain/kotlin",
  componentsDir: "ui/components",
  themeDir: "ui/theme",
};

type RegistrySource = {
  label: string;
  kind: "remote" | "local-artifacts" | "local-source";
  root: string;
  index: RegistryIndex;
};

type CliOptions = {
  command: string;
  positional: string[];
  dryRun: boolean;
  registry?: string;
};

function parseArgs(argv: string[]): CliOptions {
  const positional: string[] = [];
  let registry: string | undefined;
  let dryRun = false;
  for (let i = 0; i < argv.length; i += 1) {
    const arg = argv[i];
    if (arg === "--dry-run") {
      dryRun = true;
    } else if (arg === "--registry") {
      const value = argv[i + 1];
      if (!value) throw new Error("--registry requires a URL or directory");
      registry = value;
      i += 1;
    } else if (arg.startsWith("--registry=")) {
      registry = arg.slice("--registry=".length);
      if (!registry) throw new Error("--registry requires a URL or directory");
    } else if (arg === "--help" || arg === "-h") {
      positional.push(arg);
    } else if (arg.startsWith("-")) {
      throw new Error(`Unknown option: ${arg}`);
    } else {
      positional.push(arg);
    }
  }
  return {
    command: positional.shift() ?? "help",
    positional,
    dryRun,
    registry,
  };
}

async function main(): Promise<void> {
  let options: CliOptions;
  try {
    options = parseArgs(process.argv.slice(2));
  } catch (error) {
    console.error((error as Error).message);
    process.exitCode = 1;
    return;
  }

  switch (options.command) {
    case "init":
      runInit(options);
      break;
    case "add":
      await runAdd(options.positional, options.dryRun, options.registry);
      break;
    case "list":
      await runList(options.registry);
      break;
    case "help":
    case "--help":
    case "-h":
      printHelp();
      break;
    default:
      console.error(`Unknown command: ${options.command}`);
      printHelp();
      process.exitCode = 1;
  }
}

function printHelp(): void {
  console.log(`Kotlin UI CLI (v0.1)

Usage:
  kui init [--registry <url-or-dir>]
  kui add <item...> [--registry <url-or-dir>] [--dry-run]
  kui list [--registry <url-or-dir>]
  kui help

Commands:
  init              Write kui.json in the current directory. Never overwrites.
  add <item...>     Copy one or more items and their registryDependencies into
                    the project. Existing files with different content are left
                    untouched and reported as conflicts (non-zero exit).
                    --dry-run prints the planned writes, skips, and conflicts
                    without touching disk.
  list              List available registry items.

Registry source priority: --registry > KUI_REGISTRY > kui.json registry >
default (${defaultRegistry}).

Registry items are fetched from <registry>/<name>.json; index.json provides the
item list. No telemetry and no network requests other than registry fetches.
`);
}

function resolveRegistryBase(explicit: string | undefined, config?: KuiConfig | null): string {
  if (explicit) {
    if (isRemote(explicit)) return normalizeRemote(explicit);
    return resolve(explicit);
  }
  const env = process.env.KUI_REGISTRY?.trim();
  if (env) {
    if (isRemote(env)) return normalizeRemote(env);
    return resolve(env);
  }
  if (config?.registry?.trim()) {
    const configured = config.registry.trim();
    if (isRemote(configured)) return normalizeRemote(configured);
    return resolve(process.cwd(), configured);
  }
  return defaultRegistry;
}

function isRemote(value: string): boolean {
  return value.startsWith("http://") || value.startsWith("https://");
}

function normalizeRemote(value: string): string {
  return value.replace(/\/+$/, "");
}

function runInit(options: CliOptions): void {
  const cwd = process.cwd();
  const configPath = resolve(cwd, configFileName);

  if (existsSync(configPath)) {
    console.error(`${configFileName} already exists at ${configPath}`);
    console.error("Left unchanged. Delete it first if you want to regenerate it.");
    process.exitCode = 1;
    return;
  }

  const config: KuiConfig = {
    ...defaultConfig,
    ...(options.registry ? { registry: options.registry } : {}),
  };
  writeFileSync(configPath, `${JSON.stringify(config, null, 2)}\n`);
  console.log(`Created ${configFileName}:`);
  console.log(`  style: ${config.style}`);
  console.log(`  platform: ${config.platform}`);
  console.log(`  sourceDir: ${config.sourceDir}`);
  console.log(`  componentsDir: ${config.componentsDir}`);
  console.log(`  themeDir: ${config.themeDir}`);
  if (config.registry) console.log(`  registry: ${config.registry}`);
  const shownRegistry = options.registry ?? process.env.KUI_REGISTRY ?? defaultRegistry;
  console.log(`Registry: ${shownRegistry}`);
}

async function loadRegistrySource(
  base: string,
  options: { requireIndex?: boolean } = {},
): Promise<RegistrySource> {
  if (isRemote(base)) {
    const url = `${base}/index.json`;
    const index = await fetchJson<RegistryIndex>(url, "index");
    validateIndex(index, url);
    return { label: base, kind: "remote", root: base, index };
  }

  const artifactsIndex = resolve(base, "index.json");
  if (existsSync(artifactsIndex)) {
    let index: RegistryIndex;
    try {
      index = JSON.parse(readFileSync(artifactsIndex, "utf8")) as RegistryIndex;
    } catch (error) {
      throw new Error(`Invalid JSON in ${artifactsIndex}: ${(error as Error).message}`);
    }
    validateIndex(index, artifactsIndex);
    return { label: base, kind: "local-artifacts", root: base, index };
  }

  const sourceIndex = resolve(base, "registry.json");
  if (existsSync(sourceIndex)) {
    let parsed: RegistryIndex;
    try {
      parsed = JSON.parse(readFileSync(sourceIndex, "utf8")) as RegistryIndex;
    } catch (error) {
      throw new Error(`Invalid JSON in ${sourceIndex}: ${(error as Error).message}`);
    }
    validateIndex(parsed, sourceIndex);
    return { label: base, kind: "local-source", root: base, index: parsed };
  }

  if (options.requireIndex) {
    throw new Error(`No index.json or registry.json found in registry directory ${base}`);
  }
  throw new Error(`No index.json or registry.json found in registry directory ${base}`);
}

function validateIndex(index: RegistryIndex, source: string): void {
  if (!index || typeof index !== "object" || !Array.isArray(index.items)) {
    throw new Error(`${source} is not a valid registry index (missing items array)`);
  }
  if (typeof index.name !== "string" || typeof index.version !== "string") {
    throw new Error(`${source} is not a valid registry index (missing name or version)`);
  }
  for (const item of index.items) {
    if (!item || typeof item.name !== "string" || !Array.isArray(item.files)) {
      throw new Error(`${source} contains a malformed registry item`);
    }
    if (!Array.isArray(item.dependencies)) item.dependencies = [];
    if (!Array.isArray(item.registryDependencies)) item.registryDependencies = [];
  }
}

async function fetchJson<T>(url: string, label: string): Promise<T> {
  let response: Response;
  try {
    response = await fetch(url, {
      signal: AbortSignal.timeout(fetchTimeoutMs),
      headers: { accept: "application/json" },
    });
  } catch (error) {
    const err = error as Error;
    if (err.name === "TimeoutError" || err.name === "AbortError") {
      throw new Error(`Timed out after ${fetchTimeoutMs}ms fetching ${label} from ${url}`);
    }
    throw new Error(
      `Could not reach registry at ${url} (offline or connection failed): ${err.message}`,
    );
  }
  if (response.status === 404) {
    throw new Error(`Registry item or index not found (404): ${url}`);
  }
  if (!response.ok) {
    throw new Error(`Registry request failed (${response.status}) for ${url}`);
  }
  const text = await response.text();
  try {
    return JSON.parse(text) as T;
  } catch (error) {
    throw new Error(`Invalid JSON from ${url}: ${(error as Error).message}`);
  }
}

async function loadItem(source: RegistrySource, name: string): Promise<RegistryItem> {
  if (source.kind === "local-source") {
    const item = source.index.items.find((entry) => entry.name === name);
    if (!item) throw new Error(`No registry item named "${name}".`);
    const files: RegistryFile[] = item.files.map((file) => {
      const path = resolve(source.root, file.path);
      if (!existsSync(path)) {
        throw new Error(`Registry file missing for "${name}": ${file.path}`);
      }
      return { ...file, content: readFileSync(path, "utf8") };
    });
    return { ...item, files };
  }

  if (source.kind === "local-artifacts") {
    const path = resolve(source.root, `${name}.json`);
    if (!existsSync(path)) {
      throw new Error(`No registry item named "${name}" in ${source.label}.`);
    }
    let item: RegistryItem;
    try {
      item = JSON.parse(readFileSync(path, "utf8")) as RegistryItem;
    } catch (error) {
      throw new Error(`Invalid JSON in ${path}: ${(error as Error).message}`);
    }
    validateItem(item, path);
    return item;
  }

  const url = `${source.root}/${encodeURIComponent(name)}.json`;
  const item = await fetchJson<RegistryItem>(url, `item "${name}"`);
  validateItem(item, url);
  return item;
}

function validateItem(item: RegistryItem, source: string): void {
  if (!item || typeof item.name !== "string" || !Array.isArray(item.files)) {
    throw new Error(`${source} is not a valid registry item`);
  }
  if (!Array.isArray(item.dependencies)) item.dependencies = [];
  if (!Array.isArray(item.registryDependencies)) item.registryDependencies = [];
  for (const file of item.files) {
    if (
      !file ||
      typeof file.target !== "string" ||
      typeof file.content !== "string"
    ) {
      throw new Error(`${source} has a file without target/content strings`);
    }
  }
}

async function runList(explicitRegistry: string | undefined): Promise<void> {
  try {
    const config = readOptionalConfig();
    const base = resolveRegistryBase(explicitRegistry, config);
    console.log(`Registry: ${base}`);
    const source = await loadRegistrySource(base);
    console.log(`${source.index.name} ${source.index.version}`);
    for (const item of source.index.items) {
      console.log(`${item.name}\t${item.type}\t${item.title}\t${item.description}`);
    }
  } catch (error) {
    console.error((error as Error).message);
    process.exitCode = 1;
  }
}

async function runAdd(
  names: string[],
  dryRun: boolean,
  explicitRegistry: string | undefined,
): Promise<void> {
  if (names.length === 0) {
    console.error("Usage: kui add <item...> [--registry <url-or-dir>] [--dry-run]");
    process.exitCode = 1;
    return;
  }

  const config = readConfig();
  if (!config) return;

  try {
    const base = resolveRegistryBase(explicitRegistry, config);
    console.log(`Registry: ${base}`);
    const source = await loadRegistrySource(base);
    const plan = await resolveInstallOrder(source, names);
    if (!plan) return;

    const entries: InstallEntry[] = [];
    for (const entryItem of plan) {
      for (const file of entryItem.files) {
        entries.push(planFile(process.cwd(), config, entryItem.name, file));
      }
    }

    console.log(
      `${dryRun ? "Dry run: " : ""}Installing ${names.join(", ")} (${plan.map((entry) => entry.name).join(" -> ")})`,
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
          writeFileSync(entry.target, entry.content);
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

    const gradleDependencies = [
      ...new Set(plan.flatMap((entry) => entry.dependencies ?? [])),
    ];
    console.log("Gradle dependencies:");
    if (gradleDependencies.length === 0) {
      console.log("  (none)");
    } else {
      for (const dependency of gradleDependencies) console.log(`  ${dependency}`);
    }

    if (conflicts > 0) {
      console.error(
        `Conflict: ${conflicts} existing file(s) differ from the registry and were not overwritten.`,
      );
      process.exitCode = 1;
    }
  } catch (error) {
    console.error((error as Error).message);
    process.exitCode = 1;
  }
}

function readConfig(): KuiConfig | null {
  const configPath = resolve(process.cwd(), configFileName);
  if (!existsSync(configPath)) {
    console.error(`No ${configFileName} found in ${process.cwd()}.`);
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
  const required = ["style", "platform", "sourceDir", "componentsDir", "themeDir"] as const;
  for (const key of required) {
    if (typeof record[key] !== "string" || (record[key] as string).trim() === "") {
      console.error(`${configPath} is missing a non-empty "${key}" string.`);
      process.exitCode = 1;
      return null;
    }
  }
  if (record.registry !== undefined && typeof record.registry !== "string") {
    console.error(`${configPath} has a non-string "registry" field.`);
    process.exitCode = 1;
    return null;
  }

  return record as unknown as KuiConfig;
}

function readOptionalConfig(): KuiConfig | undefined {
  const configPath = resolve(process.cwd(), configFileName);
  if (!existsSync(configPath)) return undefined;
  try {
    const parsed = JSON.parse(readFileSync(configPath, "utf8")) as Record<string, unknown>;
    if (parsed && typeof parsed.registry === "string") {
      return parsed as unknown as KuiConfig;
    }
    return undefined;
  } catch {
    return undefined;
  }
}

async function resolveInstallOrder(
  source: RegistrySource,
  rootNames: string[],
): Promise<RegistryItem[] | null> {
  const order: RegistryItem[] = [];
  const cache = new Map<string, RegistryItem>();
  const visited = new Set<string>();
  const visiting = new Set<string>();
  const known = new Set(source.index.items.map((item) => item.name));

  async function getItem(name: string): Promise<RegistryItem> {
    const cached = cache.get(name);
    if (cached) return cached;
    if (source.kind !== "local-source" && !known.has(name)) {
      throw new Error(`No registry item named "${name}".`);
    }
    const item = await loadItem(source, name);
    cache.set(name, item);
    return item;
  }

  async function visit(name: string, trail: string[]): Promise<void> {
    if (visited.has(name)) return;
    if (visiting.has(name)) {
      throw new Error(`Registry dependency cycle detected at "${name}".`);
    }
    visiting.add(name);
    let item: RegistryItem;
    try {
      item = await getItem(name);
    } catch (error) {
      if (trail.length > 0 && /named|not found/i.test((error as Error).message)) {
        throw new Error(
          `Registry item "${trail[trail.length - 1]}" depends on unknown item "${name}".`,
        );
      }
      throw error;
    }
    for (const dependency of item.registryDependencies) {
      await visit(dependency, [...trail, name]);
    }
    visiting.delete(name);
    visited.add(name);
    order.push(item);
  }

  for (const rootName of rootNames) {
    await visit(rootName, []);
  }
  return order;
}

function planFile(
  projectRoot: string,
  config: KuiConfig,
  itemName: string,
  file: RegistryFile,
): InstallEntry {
  const content = file.content ?? "";
  const destinationRelative = mapTarget(config, file.target);
  const baseRoot = resolve(projectRoot, config.sourceDir);
  const target = resolve(baseRoot, destinationRelative);
  assertInside(projectRoot, target, file.target);
  const allowedDir = resolve(
    baseRoot,
    file.target.startsWith("ui/theme/") ? config.themeDir : config.componentsDir,
  );
  assertInside(allowedDir, target, file.target);

  let status: InstallStatus = "write";
  if (existsSync(target)) {
    const existing = readFileSync(target);
    const incoming = Buffer.from(content, "utf8");
    status = existing.equals(incoming) ? "skip" : "conflict";
  }

  return {
    item: itemName,
    content,
    target,
    relativeTarget: relative(projectRoot, target),
    status,
  };
}

function assertInside(parent: string, child: string, original: string): void {
  const rel = relative(parent, child);
  if (
    isAbsolute(original) ||
    rel === "" ||
    rel.startsWith("..") ||
    rel === ".." ||
    isAbsolute(rel)
  ) {
    throw new Error(`Refusing unsafe registry target "${original}" (escapes project directory).`);
  }
}

function mapTarget(config: KuiConfig, target: string): string {
  const themePrefix = "ui/theme/";
  const componentsPrefix = "ui/components/";

  if (isAbsolute(target) || target.split(/[\\/]/).includes("..")) {
    throw new Error(`Refusing unsafe registry file target: ${target}`);
  }

  if (target.startsWith(themePrefix)) {
    const mapped = join(config.themeDir, target.slice(themePrefix.length));
    assertRelativeNoEscape(mapped, target);
    return mapped;
  }
  if (target.startsWith(componentsPrefix)) {
    const mapped = join(config.componentsDir, target.slice(componentsPrefix.length));
    assertRelativeNoEscape(mapped, target);
    return mapped;
  }

  throw new Error(`Unsupported registry file target: ${target}`);
}

function assertRelativeNoEscape(mapped: string, original: string): void {
  if (isAbsolute(mapped) || mapped.split(/[\\/]/).includes("..")) {
    throw new Error(`Refusing unsafe registry file target: ${original}`);
  }
}

void main();
