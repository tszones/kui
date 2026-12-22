#!/usr/bin/env node

import { dirname, resolve, sep } from "node:path";
import { fileURLToPath } from "node:url";
import {
  configFileName,
  defaultConfig,
  type KuiConfig,
  readConfig,
  readConfiguredRegistry,
  writeNewConfig,
} from "./config";
import { commitInstall, planInstall } from "./install";
import { openRegistry, resolveInstallOrder, resolveRegistryBase } from "./registry";
import { createPackageMapping, validatePackageName } from "./rewrite";

const scriptPath = fileURLToPath(import.meta.url);
const isRepoSource = scriptPath.endsWith(`${sep}tooling${sep}cli${sep}src${sep}index.ts`);
const defaultRegistry = isRepoSource
  ? resolve(dirname(scriptPath), "../../../registry")
  : "https://kui.tszones.com/r";

type Options = {
  names: string[];
  registry?: string;
  package?: string;
  allowHttp: boolean;
  dryRun: boolean;
};

const commandOptions: Record<string, string[]> = {
  init: ["--package", "--registry", "--allow-http"],
  add: ["--registry", "--allow-http", "--dry-run"],
  list: ["--registry", "--allow-http"],
};

const help = `Kotlin UI CLI (v0.1)

Usage:
  kui init [--package <name>] [--registry <url-or-dir>] [--allow-http]
  kui add <item...> [--registry <url-or-dir>] [--allow-http] [--dry-run]
  kui list [--registry <url-or-dir>] [--allow-http]
  kui help

Commands:
  init              Write kui.json in the current directory. Never overwrites.
  add <item...>     Copy one or more items and their registryDependencies into
                    the project. Existing files with different content are left
                    untouched and reported as conflicts (non-zero exit).
  list              List available registry items.
  help              Show this help. Also: --help, -h.

Options:
  --package <name>  Your Kotlin package, for example com.example.app. Saved in
                    kui.json; add then rewrites dev.kui.* to your package.
                    Without it, installed files keep dev.kui.*.
  --registry <url-or-dir>
                    Registry to use. init saves it in kui.json.
  --allow-http      Allow a plain http:// registry that is not on this machine.
  --dry-run         Print planned writes, skips, and conflicts without touching
                    disk.

Registry source priority: --registry > KUI_REGISTRY > kui.json registry >
default (${defaultRegistry}).

Exit codes: 0 on success, 1 on any error or conflict.
No telemetry and no network requests other than registry fetches.
`;

function parseOptions(command: string, args: string[]): Options {
  const allowed = commandOptions[command];
  const options: Options = { names: [], allowHttp: false, dryRun: false };
  for (let i = 0; i < args.length; i += 1) {
    const arg = args[i];
    if (!arg.startsWith("-")) {
      if (command !== "add") throw new Error(`Unexpected argument for kui ${command}: ${arg}`);
      options.names.push(arg);
      continue;
    }
    const equals = arg.indexOf("=");
    const flag = equals < 0 ? arg : arg.slice(0, equals);
    if (!allowed.includes(flag)) throw new Error(`Unknown option for kui ${command}: ${flag}`);
    if (flag === "--registry" || flag === "--package") {
      const value = equals < 0 ? args[(i += 1)] : arg.slice(equals + 1);
      if (!value?.trim() || (equals < 0 && value.startsWith("-"))) {
        throw new Error(`${flag} requires a value`);
      }
      options[flag === "--registry" ? "registry" : "package"] = value.trim();
    } else {
      if (equals >= 0) throw new Error(`${flag} does not take a value`);
      options[flag === "--dry-run" ? "dryRun" : "allowHttp"] = true;
    }
  }
  return options;
}

function selectRegistry(options: Options, configured?: string): string {
  const value =
    options.registry || process.env.KUI_REGISTRY?.trim() || configured?.trim() || defaultRegistry;
  return resolveRegistryBase(value, process.cwd(), options.allowHttp);
}

function runInit(options: Options): void {
  if (options.package !== undefined) validatePackageName(options.package);
  const registry = selectRegistry(options);
  const { style, platform, ...directories } = defaultConfig;
  const config: KuiConfig = {
    style,
    platform,
    ...(options.package !== undefined ? { package: options.package } : {}),
    ...directories,
    ...(options.registry !== undefined ? { registry: options.registry } : {}),
  };
  if (!writeNewConfig(process.cwd(), config)) {
    throw new Error(
      `${configFileName} already exists in ${process.cwd()}.\n` +
        "Left unchanged. Edit it, or delete it first if you want to regenerate it.",
    );
  }
  console.log(`Created ${configFileName}:`);
  for (const [key, value] of Object.entries(config)) console.log(`  ${key}: ${value}`);
  console.log(`Registry: ${registry}`);
}

async function runList(options: Options): Promise<void> {
  const base = selectRegistry(options, readConfiguredRegistry(process.cwd()));
  console.log(`Registry: ${base}`);
  const { index } = await openRegistry(base, options.allowHttp);
  console.log(`${index.name} ${index.version}`);
  for (const item of index.items) {
    console.log(`${item.name}\t${item.type}\t${item.title}\t${item.description}`);
  }
}

async function runAdd(options: Options): Promise<void> {
  const { names, dryRun } = options;
  if (names.length === 0) {
    throw new Error("Usage: kui add <item...> [--registry <url-or-dir>] [--allow-http] [--dry-run]");
  }
  const projectRoot = process.cwd();
  const config = readConfig(projectRoot);
  const mapping =
    config.package === undefined
      ? null
      : createPackageMapping({ ...config, package: config.package });
  const base = selectRegistry(options, config.registry);

  console.log(`Registry: ${base}`);
  const source = await openRegistry(base, options.allowHttp);
  const items = await resolveInstallOrder(source, names);
  const entries = planInstall(projectRoot, config, mapping, items);

  console.log(
    `${dryRun ? "Dry run: " : ""}Installing ${names.join(", ")} (${items.map((item) => item.name).join(" -> ")})`,
  );
  if (mapping) {
    console.log(`Package: dev.kui.components -> ${mapping.components}`);
    console.log(`Package: dev.kui.theme -> ${mapping.theme}`);
  }
  if (!dryRun) commitInstall(entries);

  const counts = { write: 0, skip: 0, conflict: 0 };
  const labels = {
    write: dryRun ? "would write" : "write      ",
    skip: "skip       ",
    conflict: "conflict   ",
  };
  const notes = { write: "", skip: " (identical)", conflict: " (differs; left unchanged)" };
  for (const { status, displayPath, item } of entries) {
    counts[status] += 1;
    console.log(`  ${labels[status]}  ${displayPath}  [${item}]${notes[status]}`);
  }
  console.log(
    `${dryRun ? "Dry run complete" : "Done"}: ${counts.write} ${dryRun ? "to write" : "written"}, ` +
      `${counts.skip} identical, ${counts.conflict} conflict(s).${dryRun ? " No files changed." : ""}`,
  );

  const dependencies = [...new Set(items.flatMap((item) => item.dependencies))];
  console.log("Gradle dependencies:");
  for (const dependency of dependencies.length > 0 ? dependencies : ["(none)"]) {
    console.log(`  ${dependency}`);
  }

  if (counts.conflict > 0) {
    throw new Error(
      `Conflict: ${counts.conflict} existing file(s) differ from the registry and were not overwritten.`,
    );
  }
}

async function main([command = "help", ...args]: string[]): Promise<void> {
  const wantsHelp = args.includes("--help") || args.includes("-h");
  if (["help", "--help", "-h"].includes(command)) {
    console.log(help);
    return;
  }
  if (!Object.hasOwn(commandOptions, command)) {
    throw new Error(`Unknown command: ${command}\nRun \`kui help\` for usage.`);
  }
  if (wantsHelp) {
    console.log(help);
    return;
  }
  const options = parseOptions(command, args);
  if (command === "init") runInit(options);
  else if (command === "list") await runList(options);
  else await runAdd(options);
}

main(process.argv.slice(2)).catch((error: unknown) => {
  // Messages can quote registry responses; keep escape sequences out of the terminal.
  console.error((error as Error).message.replace(/[\u0000-\u0009\u000b-\u001f\u007f-\u009f]/g, "?"));
  process.exitCode = 1;
});
