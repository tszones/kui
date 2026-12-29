#!/usr/bin/env node

import { lstatSync, unlinkSync } from "node:fs";
import { dirname, resolve, sep } from "node:path";
import { fileURLToPath } from "node:url";
import { version } from "../package.json";
import {
  configFileName,
  type KuiConfig,
  readConfig,
  readConfiguredRegistry,
  themeChange,
  writeNewConfig,
} from "./config";
import { desktopSourceDir } from "./desktop";
import { kindNames, moduleForSourceDir } from "./detect";
import { type GradleModule, type GradleProject, readGradleProject } from "./gradle";
import { adviseGradle, usageExample } from "./guide";
import { commitInstall, type InstallEntry, planInstall } from "./install";
import { parseConfigDir } from "./paths";
import { isInteractive } from "./prompt";
import { type ItemRecord, readRecords, recordChanges, recordDirectory, type Records, themeOriginalChange } from "./record";
import { isLocalSvg, readLocalSvg } from "./local-svg";
import { chooseTheme, isScreen, openRegistry, type RegistrySource, resolveInstallOrder, resolveNames, resolveRegistryBase } from "./registry";
import { createPackageMapping, originalOf, type PackageMapping } from "./rewrite";
import { detectRunner, quote } from "./runner";
import { resolveSetup, type Setup } from "./setup";
import { readSource } from "./text";
import { checkContrast, defaultBase, readableAccent, readTheme, themeTarget } from "./theme";
import { runDiff, runUpdate, type UpdateContext } from "./update";

const scriptPath = fileURLToPath(import.meta.url);
const isRepoSource = scriptPath.endsWith(`${sep}tooling${sep}cli${sep}src${sep}index.ts`);
const defaultRegistry = isRepoSource
  ? resolve(dirname(scriptPath), "../../../registry")
  : "https://kui.tszones.com/r";
const componentDocs = "https://kui.tszones.com/docs/components";
/** With more components than this, `add` prints the example of the first one only. */
const maxExamples = 3;
const themesPage = "https://kui.tszones.com/themes";
const materialDocs = "https://kui.tszones.com/docs/material";
const screenDocs = "https://kui.tszones.com/screens";
const runner = detectRunner(
  isRepoSource ? scriptPath : (process.argv[1] ?? ""),
  process.env,
  process.cwd(),
  isRepoSource,
);

type Options = {
  names: string[];
  registry?: string;
  package?: string;
  sourceDir?: string;
  theme?: string;
  allowHttp: boolean;
  dryRun: boolean;
  json: boolean;
  yes: boolean;
};

const valueOptions = {
  "--registry": "registry",
  "--package": "package",
  "--source-dir": "sourceDir",
  "--theme": "theme",
} as const;

const commandOptions: Record<string, string[]> = {
  init: ["--source-dir", "--package", "--theme", "--registry", "--allow-http"],
  add: ["--source-dir", "--package", "--theme", "--registry", "--allow-http", "--dry-run"],
  diff: ["--registry", "--allow-http", "--json"],
  update: ["--theme", "--registry", "--allow-http", "--dry-run", "--yes"],
  list: ["--registry", "--allow-http"],
};
const flags = { "--allow-http": "allowHttp", "--dry-run": "dryRun", "--json": "json", "--yes": "yes" } as const;

const help = `Kui CLI ${version}

Usage:
  ${runner} add <item...> [--source-dir <dir>] [--package <name>] [--theme <name>]
      [--dry-run]
  ${runner} diff [item...] [--json]
  ${runner} update [item...] [--theme <name>] [--dry-run] [--yes]
  ${runner} init [--source-dir <dir>] [--package <name>] [--theme <name>]
  ${runner} list

Commands:
  add <item...>     Copy one or more items and everything they need into the
                    project. The first run also does what init does. Existing
                    files with different content are left untouched and reported
                    as conflicts (non-zero exit).
                    icon/<name> adds a single icon, for example icon/search.
                    A screen, such as login-01, is a whole page of an app.
                    ./logo.svg turns an SVG file of yours into an icon.
  diff [item...]    Show which installed items have updates and which you have
                    changed. With names, show the changes line by line.
  update [item...]  Install new versions, all or by name, with what they need.
                    Your changes are kept: they are merged with the new version,
                    and lines that you both changed are marked for you to choose
                    (non-zero exit). A screen is yours to change, so it is
                    only updated when you name it. Asks before it writes. Without a terminal
                    to ask in, it writes, but it stops before it merges into
                    files that are not committed to git, unless you add --yes.
  init              Write kui.json in the current directory. Never overwrites.
                    Finds the module and package in the Gradle files. With
                    several modules to choose from it asks, or fails with the
                    commands to run when there is no terminal.
  list              List available registry items.
  help              Show this help. Also: --help, -h.

Options:
  --source-dir <dir>
                    Where Kotlin sources go, relative to the current directory,
                    for example app/src/main/java. Saved in kui.json.
  --package <name>  Your Kotlin package, for example com.example.app. Saved in
                    kui.json; add rewrites dev.kui.* to your package.
  --theme <name>    Colors, corners, and sizes, for example cool-blue-round or
                    7c3aed. Saved in kui.json. To choose one:
                    ${themesPage}
                    add replaces the theme you have if you have not changed it.
                    update merges the new one with your changes.
  --registry <url-or-dir>
                    Registry to use. init saves it in kui.json.
  --allow-http      Allow a plain http:// registry that is not on this machine.
  --dry-run         Print what add or update would do without touching disk.
  --json            Print the result of diff as JSON.
  --yes             Let update write without asking.

Registry source priority: --registry > KUI_REGISTRY > kui.json registry >
default (${defaultRegistry}).

Exit codes: 0 on success, 1 on any error or conflict.
No telemetry and no network requests other than registry fetches.
`;

function parseOptions(command: string, args: string[]): Options {
  const allowed = commandOptions[command];
  const options: Options = { names: [], allowHttp: false, dryRun: false, json: false, yes: false };
  for (let i = 0; i < args.length; i += 1) {
    const arg = args[i];
    if (!arg.startsWith("-")) {
      if (!["add", "diff", "update"].includes(command)) throw new Error(`Unexpected argument for kui ${command}: ${arg}`);
      options.names.push(arg);
      continue;
    }
    const equals = arg.indexOf("=");
    const flag = equals < 0 ? arg : arg.slice(0, equals);
    if (!allowed.includes(flag)) throw new Error(`Unknown option for kui ${command}: ${flag}`);
    if (Object.hasOwn(valueOptions, flag)) {
      const value = equals < 0 ? args[(i += 1)] : arg.slice(equals + 1);
      if (!value?.trim() || (equals < 0 && value.startsWith("-"))) {
        throw new Error(`${flag} requires a value`);
      }
      options[valueOptions[flag as keyof typeof valueOptions]] = value.trim();
    } else {
      if (equals >= 0) throw new Error(`${flag} does not take a value`);
      options[flags[flag as keyof typeof flags]] = true;
    }
  }
  return options;
}

function selectRegistry(options: Options, configured?: string): string {
  const value =
    options.registry || process.env.KUI_REGISTRY?.trim() || configured?.trim() || defaultRegistry;
  return resolveRegistryBase(value, process.cwd(), options.allowHttp);
}

/** This command again, in words the user can paste, with `setup` on top of the options that were given. */
function rerun(command: "init" | "add", options: Options, setup: { sourceDir?: string; package?: string } = {}) {
  const sourceDir = setup.sourceDir ?? options.sourceDir;
  const packageName = setup.package ?? options.package;
  return [
    runner,
    command,
    ...options.names,
    ...(sourceDir !== undefined ? ["--source-dir", quote(sourceDir)] : []),
    ...(packageName !== undefined ? ["--package", quote(packageName)] : []),
    ...(options.theme !== undefined ? ["--theme", quote(options.theme)] : []),
    ...(options.registry !== undefined ? ["--registry", quote(options.registry)] : []),
    ...(options.allowHttp ? ["--allow-http"] : []),
    ...(options.dryRun ? ["--dry-run"] : []),
  ].join(" ");
}

function setUp(command: "init" | "add", options: Options, project: GradleProject | null): Promise<Setup> {
  return resolveSetup({
    command,
    projectRoot: process.cwd(),
    project,
    sourceDir: options.sourceDir,
    package: options.package,
    registry: options.registry,
    interactive: isInteractive(),
    rerun: (setup) => rerun(command, options, setup),
  });
}

function describeModule(module: GradleModule | null): string {
  if (!module?.kind) return "";
  return `, ${module.path === ":" ? "the root project" : module.path} (${kindNames[module.kind]})`;
}

function printConfig(title: string, config: KuiConfig, module: GradleModule | null): void {
  console.log(`${title}${describeModule(module)}`);
  console.log(`  sourceDir  ${config.sourceDir}`);
  if (config.package !== undefined) console.log(`  package    ${config.package}`);
  if (config.theme !== undefined) console.log(`  theme      ${config.theme}`);
}

/** The problem with a source directory that Gradle does not compile, or null. */
function sourceDirWarning(project: GradleProject | null, config: KuiConfig): string | null {
  const root = process.cwd();
  if (!project) {
    return `Warning: there is no Gradle project in ${root}, so nothing compiles ${config.sourceDir} yet.`;
  }
  if (moduleForSourceDir(project, root, parseConfigDir(config.sourceDir, "sourceDir"))) return null;
  const modules = project.modules.filter(({ kind }) => kind !== null).map(({ path }) => path);
  return (
    `Warning: ${config.sourceDir} is not in any module of this Gradle project, so Gradle will not compile these files.\n` +
    (modules.length > 0 ? `  Modules with Kotlin sources: ${modules.join(", ")}\n` : "") +
    `  Set "sourceDir" in ${configFileName} to a directory in one of your modules.`
  );
}

/** What cannot be read well in the theme of `source`. Only a color that somebody chose can cause that. */
function contrastWarning({ theme }: RegistrySource, content: string | undefined): string | null {
  if (!theme || content === undefined) return null;
  const values = readTheme(content);
  const failed = checkContrast(values).filter(({ passes }) => !passes);
  if (failed.length === 0) return null;
  const names = { light: "light", dark: "dark", highContrastLight: "high contrast light", highContrastDark: "high contrast dark" };
  const better = theme.choice.accent && readableAccent(theme.choice.accent, values).toLowerCase();
  return (
    "Hard to read in this theme:\n" +
    failed.map(({ palette, color, on, ratio, minimum }) => `  ${names[palette]}: ${color} on ${on} has a contrast of ${(Math.floor(ratio * 10) / 10).toFixed(1)}, needs ${minimum}`).join("\n") +
    (better && better !== theme.choice.accent ? `\nThe nearest color that can be read is ${better}.` : "")
  );
}

async function runInit(options: Options): Promise<void> {
  const root = process.cwd();
  const exists = () =>
    new Error(
      `${configFileName} already exists in ${root}.\n` +
        "Left unchanged. Edit it, or delete it first if you want to regenerate it." +
        (options.theme === undefined ? "" : `\nTo change the theme:\n  ${runner} add theme --theme ${quote(options.theme)}`),
    );
  if (lstatSync(resolve(root, configFileName), { throwIfNoEntry: false })) throw exists();
  // Reject a bad --registry before it is saved.
  const base = selectRegistry(options);
  const theme = options.theme === undefined ? undefined : await nameOfTheme(await openRegistry(base, options.allowHttp), options.theme);
  const project = readGradleProject(root);
  const { config: found, module, detected } = await setUp("init", options, project);
  const config = theme === undefined ? found : { ...found, theme };
  if (!writeNewConfig(root, config)) throw exists();

  printConfig(`Created ${configFileName}`, config, module);
  if (config.registry !== undefined) console.log(`  registry   ${config.registry}`);
  if (!detected) {
    console.log("\nThere is no Gradle project here, so sourceDir is only the usual default.");
  }
  console.log(`\nTo use another place, edit ${configFileName}.`);
  const warning = detected ? sourceDirWarning(project, config) : null;
  if (warning) console.log(`\n${warning}`);
  console.log(`\nNext:\n  ${runner} add button`);
}

/** The usual form of a name that somebody typed, once it is known that the registry has such a theme. */
const nameOfTheme = async (source: RegistrySource, name: string) => (await chooseTheme(source, name)).theme?.name ?? defaultBase;

async function runList(options: Options): Promise<void> {
  const base = selectRegistry(options, readConfiguredRegistry(process.cwd()));
  console.log(`Registry: ${base}`);
  const { index } = await openRegistry(base, options.allowHttp);
  console.log(`${index.name} ${index.version}`);
  for (const item of index.items) {
    console.log(`${item.name}\t${item.type}\t${item.title}\t${item.description}`);
  }
  if (index.icons) {
    const { name, count, homepage } = index.icons;
    console.log(`icon/<name>\tregistry:icon\t${count} ${name} icons${homepage ? `\t${homepage}` : ""}`);
  }
}

/** Checks setup options against an existing kui.json, which stays the only source of truth. */
function rejectOtherSetup(options: Options, config: KuiConfig): void {
  const given = {
    sourceDir: options.sourceDir && parseConfigDir(options.sourceDir, "sourceDir").join("/"),
    package: options.package,
  };
  const saved = {
    sourceDir: parseConfigDir(config.sourceDir, "sourceDir").join("/"),
    package: config.package,
  };
  for (const key of ["sourceDir", "package"] as const) {
    if (given[key] !== undefined && given[key] !== saved[key]) {
      throw new Error(
        `${configFileName} already has "${key}": ${JSON.stringify(saved[key] ?? null)}. ` +
          `Edit it there to use ${JSON.stringify(given[key])}. Nothing was written.`,
      );
    }
  }
}

async function runAdd(options: Options): Promise<void> {
  const { dryRun } = options;
  if (options.names.length === 0) {
    throw new Error(
      `Usage: kui add <item...>, for example:\n  ${runner} add button\n\nTo see every item:\n  ${runner} list`,
    );
  }
  const projectRoot = process.cwd();
  const ownIcons = options.names.filter(isLocalSvg).map((path) => readLocalSvg(path, projectRoot));
  const saved = readConfig(projectRoot);
  if (saved) rejectOtherSetup(options, saved);
  const base = selectRegistry(options, saved?.registry);
  const project = readGradleProject(projectRoot);
  const setup = saved ? null : await setUp("add", options, project);
  const found = saved ?? setup!.config;
  const mapping =
    found.package === undefined
      ? null
      : createPackageMapping({ ...found, package: found.package });

  if (base !== defaultRegistry) console.log(`Registry: ${base}`);
  const source = await chooseTheme(await openRegistry(base, options.allowHttp), options.theme ?? found.theme);
  const config = options.theme === undefined ? found : { ...found, theme: source.theme?.name ?? defaultBase };
  const { names: listed, renamed } = await resolveNames(
    source,
    options.names.filter((name) => !isLocalSvg(name)),
    `${runner} list`,
  );
  const needed = [...listed, ...ownIcons.flatMap((item) => item.registryDependencies), ...(options.theme === undefined ? [] : ["theme"])];
  const items = [...(await resolveInstallOrder(source, needed, `${runner} list`)), ...ownIcons];
  const names = [...listed, ...ownIcons.map(({ name }) => name)];
  const module =
    setup?.module ??
    (project && moduleForSourceDir(project, projectRoot, parseConfigDir(config.sourceDir, "sourceDir")));
  const desktopItems = items.filter((item) => item.sourceSet === "desktop");
  const desktopDir = desktopItems.length > 0 ? desktopSourceDir(config, module, desktopItems) : undefined;
  const records = readRecords(projectRoot, items);
  const entries = planInstall(projectRoot, config, mapping, items, desktopDir, (item, target) => records.items.get(item)?.files.get(target), names);
  if (options.theme !== undefined) replaceTheme(options, entries, records, mapping);
  // An SVG file of the user has no newer version to look for.
  const recorded = entries.filter(({ item }) => !ownIcons.some(({ name }) => name === item));
  const after = recordsAfterAdd(records, recorded, source.index.version);
  const theme = items.find(({ name }) => name === "theme");
  const newRecords = [
    ...recordChanges(projectRoot, after, records.originals),
    ...themeOriginalChange(projectRoot, after.get("theme"), theme, source.theme !== undefined),
  ];
  const newConfig = saved && options.theme !== undefined ? themeChange(projectRoot, config.theme!) : null;

  if (!dryRun) {
    // kui.json goes first, so a repeated run finds the same place. It is part of the install: undo both or none.
    if (setup && !writeNewConfig(projectRoot, config)) {
      throw new Error(`${configFileName} appeared during the install. Nothing was written. Run the command again.`);
    }
    try {
      commitInstall(entries, [...newRecords, ...(newConfig ? [newConfig] : [])]);
    } catch (error) {
      if (setup) unlinkSync(resolve(projectRoot, configFileName));
      throw error;
    }
  }

  if (setup) {
    printConfig(`${dryRun ? "Would create" : "Created"} ${configFileName}`, config, setup.module);
    console.log(
      dryRun
        ? "  To use another place, add --source-dir and --package.\n"
        : `  Not the right place? Edit ${configFileName}, delete the new files, and run add again.\n`,
    );
  }
  for (const [from, to] of renamed) console.log(`${from} is called ${to} now.`);
  console.log(
    `${dryRun ? "Dry run: " : ""}Installing ${names.join(", ")} (${items.map((item) => item.name).join(" -> ")})`,
  );
  const counts = { write: 0, replace: 0, skip: 0, kept: 0, older: 0, conflict: 0 };
  for (const { status } of entries) counts[status] += 1;
  if (dryRun) {
    if (mapping) {
      console.log(`Package: dev.kui.components -> ${mapping.components}`);
      console.log(`Package: dev.kui.theme -> ${mapping.theme}`);
      if (items.some(isScreen)) console.log(`Package: dev.kui.screens -> ${mapping.screens}`);
    }
    const labels = { write: "would write", replace: "would replace", skip: "skip       ", kept: "keep       ", older: "older      ", conflict: "conflict   " };
    const notes = { write: "", replace: ` (${config.theme})`, skip: " (identical)", kept: " (changed by you, no newer version)", older: " (there is a newer version; left unchanged)", conflict: " (differs; left unchanged)" };
    for (const { status, displayPath, item } of entries) {
      console.log(`  ${labels[status]}  ${displayPath}  [${item}]${notes[status]}`);
    }
  } else if (counts.skip < entries.length) {
    // Identical files only show up in the count.
    const lines = {
      write: (path: string) => `  write     ${path}`,
      replace: (path: string) => `  replace   ${path} (${config.theme})`,
      kept: (path: string) => `  keep      ${path} (changed by you, no newer version)`,
      older: (path: string) => `  older     ${path} (there is a newer version; left unchanged)`,
      conflict: (path: string) => `  conflict  ${path} (differs; left unchanged)`,
    };
    const prefixes = new Set([parseConfigDir(config.sourceDir, "sourceDir").join("/"), ...(desktopDir ? [desktopDir] : [])]);
    for (const prefix of prefixes) {
      const changed = entries.filter(({ status, displayPath }) => status !== "skip" && (prefix === "" || displayPath.startsWith(`${prefix}/`)));
      if (changed.length > 0) console.log(`Into ${prefix}:`);
      for (const { status, displayPath } of changed) {
        const path = prefix === "" ? displayPath : displayPath.slice(prefix.length + 1);
        if (status !== "skip") console.log(lines[status](path));
      }
    }
  }
  console.log(
    `${dryRun ? "Dry run complete" : "Done"}: ${counts.write + counts.replace} ${dryRun ? "to write" : "written"}, ` +
      `${counts.skip} identical, ${counts.kept > 0 ? `${counts.kept} kept, ` : ""}${counts.older > 0 ? `${counts.older} older, ` : ""}${counts.conflict} conflict(s).${dryRun ? " No files changed." : ""}`,
  );

  const unreadable = options.theme === undefined ? null : contrastWarning(source, theme?.files.find(({ target }) => target === themeTarget)?.content);
  if (unreadable) console.log(`\n${unreadable}`);
  const warning = sourceDirWarning(project, config);
  if (warning) console.log(`\n${warning}`);

  const dependencies = [...new Set(items.flatMap((item) => item.dependencies))];
  const advice = adviseGradle(projectRoot, project, module, dependencies, { ...source.index, items }, desktopItems.length > 0, listed);
  if (advice.requirements.length > 0) {
    console.log("\nChange these first:");
    for (const line of advice.requirements) console.log(`  - ${line}`);
  }
  if (advice.snippet.length > 0) {
    console.log(`\nAdd at the end of ${advice.buildFile}:\n`);
    for (const line of advice.snippet) console.log(`  ${line}`);
  }
  const itemsWith = (...wanted: string[]) => [...new Set(entries.filter(({ status }) => wanted.includes(status)).map(({ item }) => item))];
  const update = (updated: string[]) => [runner, "update", ...updated, ...sharedOptions(options).map(quote)].join(" ");
  if (counts.conflict > 0) {
    throw new Error(
      `\nConflict: ${counts.conflict} existing file(s) differ from what would be installed and were not overwritten.\n` +
        `To get new versions and keep your changes:\n  ${update(itemsWith("older", "conflict"))}\n` +
        `To take the version of the registry instead, delete your file and run this again:\n  ${rerun("add", options)}`,
    );
  }
  if (counts.older > 0) {
    throw new Error(
      `\n${counts.older === 1 ? "A file you already have has" : `${counts.older} files you already have have`} a newer version, which ${names.join(", ")} may need. ` +
        `To get it:\n  ${update(itemsWith("older"))}`,
    );
  }
  if (dryRun) return;
  if (newRecords.length > 0 && !records.exists) {
    console.log(`\nThe installed versions are in ${recordDirectory}/. Commit it with your code, so that \`update\` can keep your changes.`);
  }
  const requested = items.filter((item) => names.includes(item.name));
  const newTheme = entries.some(({ item, status }) => item === "theme" && status === "write");
  // The code for many components at once is longer than a screen, and nobody uses it in one piece.
  const shown = requested.length > maxExamples ? requested.filter(({ example }) => example).slice(0, 1) : requested;
  const usage = usageExample(shown, entries.map(({ content }) => content.toString("utf8")), newTheme);
  if (usage.length > 0) {
    console.log(`\nUse ${shown.length < requested.length ? shown[0].name : "it"}:\n`);
    for (const line of usage) console.log(line ? `  ${line}` : "");
  }
  if (newTheme && advice.usesMaterial3) {
    console.log(
      `\nThis module uses Material 3. Keep MaterialTheme and put KuiTheme inside it, with your Material colors:\n  ${materialDocs}`,
    );
  }
  const documented = requested.filter((item) => item.type === "registry:ui" || isScreen(item));
  if (base === defaultRegistry && documented.length > 0) {
    const docs = documented.every(isScreen) ? screenDocs : componentDocs;
    console.log(`\nDocs${shown.length < requested.length ? ", with examples of the others" : ""}: ${requested.length === 1 ? `${docs}/${requested[0].name}` : docs}`);
  }
}

/**
 * Lets the file with the theme be replaced if it is as it was installed. If somebody changed it, nothing is written at
 * all: the other files would say one theme and this one another.
 */
function replaceTheme(options: Options, entries: InstallEntry[], records: Records, mapping: PackageMapping | null): void {
  const entry = entries.find(({ target }) => target === themeTarget);
  if (!entry) throw new Error("The theme of this registry has no file that --theme could change. Nothing was written.");
  if (entry.status === "older") entry.status = "replace";
  if (entry.status !== "conflict") return;
  const text = entry.existing && readSource(entry.existing)?.text;
  // Installed without a record, which only the CLI before 0.5 did, and never changed.
  const known = new Set([records.items.get("theme")?.files.get(themeTarget), entry.themeless]);
  if (text && known.has(originalOf(text, mapping, themeTarget))) {
    entry.status = "replace";
    return;
  }
  throw new Error(
    `${entry.displayPath} has changes of yours, so it was not replaced. Nothing was written.\n` +
      `To get the theme and keep your changes:\n  ${[runner, "update theme --theme", quote(options.theme!), ...sharedOptions(options).map(quote)].join(" ")}\n` +
      `To start over with it, delete the file and run this again:\n  ${rerun("add", options)}`,
  );
}

/** What the records say once `entries` are there. A file that is left alone keeps the version it had, if there is one. */
function recordsAfterAdd(records: Records, entries: InstallEntry[], version: string): Map<string, ItemRecord> {
  const after = new Map<string, ItemRecord>();
  for (const { item, target, status, sha256 } of entries) {
    const before = records.items.get(item);
    if (!after.has(item)) after.set(item, { version: before?.version || version, files: new Map(before?.files) });
    if (status !== "write" && status !== "replace" && status !== "skip") continue;
    const { files } = after.get(item)!;
    if (files.get(target) !== sha256) after.set(item, { version, files: files.set(target, sha256) });
  }
  return after;
}

/** Options that every command about the same registry needs. */
function sharedOptions(options: Options): string[] {
  return [...(options.registry !== undefined ? ["--registry", options.registry] : []), ...(options.allowHttp ? ["--allow-http"] : [])];
}

async function openInstalled(options: Options): Promise<{ context: UpdateContext; names: string[] }> {
  const projectRoot = process.cwd();
  const config = readConfig(projectRoot);
  if (!config) {
    throw new Error(
      `There is no ${configFileName} in ${projectRoot}, so nothing says where the components are.\n` +
        `Run this in the directory where you ran \`kui add\`. To start here:\n  ${runner} add button`,
    );
  }
  const base = selectRegistry(options, config.registry);
  if (base !== defaultRegistry && !options.json) console.log(`Registry: ${base}\n`);
  const source = await chooseTheme(await openRegistry(base, options.allowHttp), options.theme ?? config.theme);
  const records = readRecords(projectRoot);
  // Something that the registry no longer has can still be installed.
  const known = options.names.filter((name) => records.items.has(name) || records.damaged.has(name));
  const { names } = await resolveNames(source, options.names.filter((name) => !known.includes(name)), `${runner} list`);
  if (options.theme !== undefined && options.names.length > 0) names.push("theme");
  const project = readGradleProject(projectRoot);
  return {
    names: [...new Set([...known, ...names])],
    context: {
      projectRoot,
      config: options.theme === undefined ? config : { ...config, theme: source.theme?.name ?? defaultBase },
      mapping: config.package === undefined ? null : createPackageMapping({ ...config, package: config.package }),
      source,
      records,
      runner,
      sharedOptions: sharedOptions(options),
      project,
      module: project && moduleForSourceDir(project, projectRoot, parseConfigDir(config.sourceDir, "sourceDir")),
    },
  };
}

async function main([command = "help", ...args]: string[]): Promise<void> {
  const wantsHelp = args.includes("--help") || args.includes("-h");
  if (["help", "--help", "-h"].includes(command)) {
    console.log(help);
    return;
  }
  if (!Object.hasOwn(commandOptions, command)) {
    throw new Error(`Unknown command: ${command}\nRun \`${runner} help\` for usage.`);
  }
  if (wantsHelp) {
    console.log(help);
    return;
  }
  const options = parseOptions(command, args);
  if (command === "init") await runInit(options);
  else if (command === "list") await runList(options);
  else if (command === "diff" || command === "update") {
    const { context, names } = await openInstalled(options);
    if (command === "diff") await runDiff(context, names, options.json);
    else await runUpdate(context, names, { ...options, interactive: isInteractive() });
  }
  else await runAdd(options);
}

main(process.argv.slice(2)).catch((error: unknown) => {
  // Messages can quote registry responses; keep escape sequences out of the terminal.
  console.error((error as Error).message.replace(/[\u0000-\u0009\u000b-\u001f\u007f-\u009f]/g, "?"));
  process.exitCode = 1;
});
