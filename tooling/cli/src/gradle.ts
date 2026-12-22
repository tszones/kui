import { readdirSync, readFileSync, statSync } from "node:fs";
import { basename, dirname, join, relative, resolve, sep } from "node:path";
import { isInside } from "./paths";

/**
 * Reads a Gradle build as text. Nothing is executed, so this only sees what is
 * written down literally; callers must cope with a module or value it misses.
 */

export type SourceKind = "multiplatform" | "android" | "jvm";

export type GradleModule = {
  /** Gradle path: `:app`, or `:` for the root project. */
  path: string;
  dir: string;
  buildFile: string;
  /** Build script without comments. */
  build: string;
  /** Applied plugin ids with their version, when it is known. */
  plugins: Map<string, string | undefined>;
  /** Null when the module has no place for Kotlin sources that Kui could use. */
  kind: SourceKind | null;
  /** Directory of the source set that would hold components, such as `<dir>/src/main/java`. */
  sourceRoot: string;
  usesCompose: boolean;
};

export type Catalog = {
  versions: Map<string, string>;
  libraries: Map<string, { module: string; version?: string }>;
  plugins: Map<string, { id: string; version?: string }>;
  bundles: Map<string, string[]>;
};

export type GradleProject = {
  root: string;
  modules: GradleModule[];
  catalog: Catalog;
  /** Plugin versions from any build script or the catalog. */
  pluginVersions: Map<string, string>;
};

const settingsFiles = ["settings.gradle.kts", "settings.gradle"];
const buildFiles = ["build.gradle.kts", "build.gradle"];
const skippedDirs = new Set(["build", "node_modules", "buildSrc", "Pods"]);
const maxFileBytes = 1024 * 1024;
const maxSourceFiles = 2_000;

function readText(path: string): string {
  try {
    const stats = statSync(path);
    return stats.isFile() && stats.size <= maxFileBytes ? readFileSync(path, "utf8") : "";
  } catch {
    return "";
  }
}

function isFile(path: string): boolean {
  return statSync(path, { throwIfNoEntry: false })?.isFile() ?? false;
}

export function isDirectory(path: string): boolean {
  return statSync(path, { throwIfNoEntry: false })?.isDirectory() ?? false;
}

function subdirectories(dir: string): string[] {
  try {
    return readdirSync(dir, { withFileTypes: true })
      .filter((entry) => entry.isDirectory() && !entry.name.startsWith(".") && !skippedDirs.has(entry.name))
      .map((entry) => entry.name)
      .sort();
  } catch {
    return [];
  }
}

const findIn = (dir: string, names: string[]) => names.map((name) => join(dir, name)).find(isFile);

// --- Text -----------------------------------------------------------------

/** Removes `//` and `/* *\/` comments and leaves string literals alone. */
export function stripComments(source: string): string {
  return source.replace(
    /"""[\s\S]*?"""|'''[\s\S]*?'''|"(?:\\.|[^"\\\n])*"|'(?:\\.|[^'\\\n])*'|\/\/[^\n]*|\/\*[\s\S]*?\*\//g,
    (match) => (match.startsWith("/") ? " " : match),
  );
}

/** Bodies of every `<name> { ... }` block, including nested braces. */
export function blocks(source: string, name: RegExp): string[] {
  const found: string[] = [];
  for (const match of source.matchAll(new RegExp(`${name.source}\\s*\\{`, "g"))) {
    const start = match.index + match[0].length;
    let depth = 1;
    let end = start;
    for (; end < source.length && depth > 0; end += 1) {
      if (source[end] === "{") depth += 1;
      else if (source[end] === "}") depth -= 1;
    }
    found.push(source.slice(start, depth === 0 ? end - 1 : end));
  }
  return found;
}

// --- Version catalog ------------------------------------------------------

/** `compose-ui_tooling` and `compose.ui.tooling` name the same accessor. */
const accessor = (alias: string) => alias.replace(/[-_]/g, ".");

export function parseCatalog(text: string): Catalog {
  const catalog: Catalog = {
    versions: new Map(),
    libraries: new Map(),
    plugins: new Map(),
    bundles: new Map(),
  };
  const source = text.replace(/"[^"\n]*"|'[^'\n]*'|#[^\n]*/g, (match) =>
    match.startsWith("#") ? "" : match,
  );
  const sections = new Map<string, string>();
  const headers = [...source.matchAll(/^\s*\[([\w-]+)\]\s*$/gm)];
  for (const [index, header] of headers.entries()) {
    sections.set(header[1], source.slice(header.index + header[0].length, headers[index + 1]?.index));
  }
  const entries = (section: string): [string, string][] =>
    [
      ...(sections.get(section) ?? "").matchAll(
        /^\s*["']?([\w.-]+)["']?\s*=\s*(\[[\s\S]*?\]|\{[^\n]*\}|"[^"\n]*"|'[^'\n]*')/gm,
      ),
    ].map((match) => [accessor(match[1]), match[2]]);
  const unquote = (value: string) => value.slice(1, -1);
  const field = (value: string, key: string) =>
    value.match(new RegExp(`(?:^|[{,\\s])${key}\\s*=\\s*["']([^"']+)["']`))?.[1];
  const versionOf = (value: string): string | undefined => {
    const ref =
      field(value, "version\\.ref") ?? value.match(/version\s*=\s*\{\s*ref\s*=\s*["']([^"']+)["']/)?.[1];
    if (ref !== undefined) return catalog.versions.get(accessor(ref));
    return field(value, "version") ?? field(value, "strictly") ?? field(value, "require") ?? field(value, "prefer");
  };

  for (const [name, value] of entries("versions")) {
    const version = value.startsWith("{")
      ? (field(value, "strictly") ?? field(value, "require") ?? field(value, "prefer"))
      : unquote(value);
    if (version) catalog.versions.set(name, version);
  }
  for (const [name, value] of entries("libraries")) {
    if (value.startsWith("{")) {
      const group = field(value, "group");
      const artifact = field(value, "name");
      const module = field(value, "module") ?? (group && artifact ? `${group}:${artifact}` : undefined);
      if (module) catalog.libraries.set(name, { module, version: versionOf(value) });
    } else {
      const [group, artifact, version] = unquote(value).split(":");
      if (artifact) catalog.libraries.set(name, { module: `${group}:${artifact}`, version });
    }
  }
  for (const [name, value] of entries("plugins")) {
    if (value.startsWith("{")) {
      const id = field(value, "id");
      if (id) catalog.plugins.set(name, { id, version: versionOf(value) });
    } else {
      const [id, version] = unquote(value).split(":");
      catalog.plugins.set(name, { id, version });
    }
  }
  for (const [name, value] of entries("bundles")) {
    catalog.bundles.set(name, [...value.matchAll(/["']([^"']+)["']/g)].map((match) => accessor(match[1])));
  }
  return catalog;
}

// --- Settings -------------------------------------------------------------

/** Included modules, and whether some of them are computed and so unknown. */
export function parseSettings(settings: string): {
  includes: string[];
  projectDirs: Map<string, string>;
  dynamic: boolean;
} {
  const source = stripComments(settings);
  const includes = new Set<string>();
  let dynamic = /\bapply\s*\(?\s*from\b/.test(source);
  for (const match of source.matchAll(/(?<![\w.])include\b(?!\s*[:=])/g)) {
    const rest = source.slice(match.index + match[0].length);
    const list = rest.match(/^\s*\(?\s*((?:["'][^"'\n]*["']\s*,?\s*)+)/)?.[1];
    if (list === undefined) {
      dynamic = true;
      continue;
    }
    for (const [, name] of list.matchAll(/["']([^"'\n]*)["']/g)) {
      if (name.includes("$")) dynamic = true;
      else if (name) includes.add(name.startsWith(":") ? name : `:${name}`);
    }
  }
  const projectDirs = new Map<string, string>();
  for (const match of source.matchAll(
    /project\s*\(\s*["']([^"']+)["']\s*\)\s*\.\s*projectDir\s*=\s*([^\n;]+)/g,
  )) {
    const dir = [...match[2].matchAll(/["']([^"']+)["']/g)].pop()?.[1];
    if (dir && !dir.includes("$")) {
      projectDirs.set(match[1].startsWith(":") ? match[1] : `:${match[1]}`, dir);
    }
  }
  return { includes: [...includes], projectDirs, dynamic };
}

/** Directories below `root` with a build script, for settings that compute their modules. */
function scanForModules(root: string, depth = 4): string[] {
  const found: string[] = [];
  const visit = (dir: string, level: number) => {
    for (const name of subdirectories(dir)) {
      const child = join(dir, name);
      if (name === "src" || findIn(child, settingsFiles)) continue;
      if (findIn(child, buildFiles)) found.push(child);
      if (level < depth) visit(child, level + 1);
    }
  };
  visit(root, 1);
  return found;
}

// --- Modules --------------------------------------------------------------

function parsePlugins(source: string, catalog: Catalog, properties: Map<string, string>) {
  const applied = new Map<string, string | undefined>();
  const versions = new Map<string, string>();
  const add = (id: string, rest: string, catalogVersion?: string) => {
    const property = rest.match(/\bversion\s*\(?\s*extra\s*\[\s*["']([^"']+)["']/)?.[1];
    const version =
      rest.match(/\bversion\s*\(?\s*["']([^"'$]+)["']/)?.[1] ??
      (property ? properties.get(property) : catalogVersion);
    if (version) versions.set(id, version);
    if (!/\bapply\s*\(?\s*false\b/.test(rest)) applied.set(id, version);
  };
  for (const block of blocks(source, /(?<![\w.])plugins/)) {
    for (const match of block.matchAll(/(?<![\w.])id\s*\(?\s*["']([\w.-]+)["']([^\n;]*)/g)) {
      add(match[1], match[2]);
    }
    for (const match of block.matchAll(/(?<![\w.])kotlin\s*\(\s*["']([\w.-]+)["']([^\n;]*)/g)) {
      add(`org.jetbrains.kotlin.${match[1]}`, match[2]);
    }
    for (const match of block.matchAll(/(?<![\w.])alias\s*\(?\s*libs\.plugins\.([\w.]+)([^\n;]*)/g)) {
      const plugin = catalog.plugins.get(match[1]);
      if (plugin) add(plugin.id, match[2], plugin.version);
    }
  }
  const legacy: Record<string, string> = {
    kotlin: "org.jetbrains.kotlin.jvm",
    "kotlin-android": "org.jetbrains.kotlin.android",
    "kotlin-multiplatform": "org.jetbrains.kotlin.multiplatform",
  };
  for (const [, id] of source.matchAll(/\bapply\s*\(?\s*plugin\s*[:=]\s*["']([\w.-]+)["']/g)) {
    applied.set(legacy[id] ?? id, undefined);
  }
  return { applied, versions };
}

export type SourceFile = { path: string; package: string | null; usesCompose: boolean };

/** Paths of Kotlin and Java files below `dir`, in a stable order. */
function* sourcePaths(dir: string): Generator<string> {
  let entries;
  try {
    entries = readdirSync(dir, { withFileTypes: true });
  } catch {
    return;
  }
  for (const entry of entries.sort((a, b) => a.name.localeCompare(b.name))) {
    const path = join(dir, entry.name);
    if (entry.isDirectory()) yield* sourcePaths(path);
    else if (entry.isFile() && /\.(kt|java)$/.test(entry.name)) yield path;
  }
}

function* sourceFiles(dir: string): Generator<SourceFile> {
  let count = 0;
  for (const path of sourcePaths(dir)) {
    if ((count += 1) > maxSourceFiles) return;
    const text = stripComments(readText(path));
    yield {
      path,
      package: text.match(/^\s*package\s+([\w.`]+)/m)?.[1].replaceAll("`", "") ?? null,
      usesCompose: /^\s*import\s+androidx\.compose\./m.test(text),
    };
  }
}

/** Kotlin and Java files below `dir`, with their package. */
export const readSources = (dir: string): SourceFile[] => [...sourceFiles(dir)];

/** `Iterable.some`, which stops reading at the first match. */
function some<T>(values: Iterable<T>, matches: (value: T) => boolean): boolean {
  for (const value of values) if (matches(value)) return true;
  return false;
}

function findSourceRoot(dir: string, kind: SourceKind | null): string {
  if (kind === "multiplatform") return join(dir, "src/commonMain/kotlin");
  const roots = [join(dir, "src/main/kotlin"), join(dir, "src/main/java")];
  const holding = (extension: string) =>
    roots.find((root) => some(sourcePaths(root), (path) => path.endsWith(extension)));
  return holding(".kt") ?? holding(".java") ?? roots.find(isDirectory) ?? roots[0];
}

function readModule(
  path: string,
  dir: string,
  catalog: Catalog,
  properties: Map<string, string>,
): (GradleModule & { versions: Map<string, string> }) | null {
  const name = basename(dir);
  const buildFile = findIn(dir, [...buildFiles, `${name}.gradle.kts`, `${name}.gradle`]);
  if (!buildFile) return null;
  const build = stripComments(readText(buildFile));
  const { applied, versions } = parsePlugins(build, catalog, properties);
  const src = join(dir, "src");
  const has = (id: string) => applied.has(id);

  let kind: SourceKind | null = null;
  if (isDirectory(join(src, "commonMain")) || has("org.jetbrains.kotlin.multiplatform")) {
    // A web or desktop entry point is multiplatform too, but has no common code.
    const onlyOtherSets =
      !isDirectory(join(src, "commonMain")) && subdirectories(src).some((set) => set.endsWith("Main"));
    kind = onlyOtherSets ? null : "multiplatform";
  } else if (has("com.android.test")) {
    kind = null;
  } else if (
    has("com.android.application") ||
    has("com.android.library") ||
    has("com.android.dynamic-feature") ||
    isFile(join(src, "main/AndroidManifest.xml"))
  ) {
    kind = "android";
  } else if (has("org.jetbrains.kotlin.jvm") || isDirectory(join(src, "main/kotlin"))) {
    kind = "jvm";
  }

  const sourceRoot = findSourceRoot(dir, kind);
  const usesCompose =
    kind !== null &&
    (has("org.jetbrains.compose") ||
      has("org.jetbrains.kotlin.plugin.compose") ||
      blocks(build, /\bbuildFeatures/).some((block) => /\bcompose\s*=?\s*true\b/.test(block)) ||
      // A convention plugin can hide all of the above.
      some(sourceFiles(sourceRoot), (file) => file.usesCompose));
  return { path, dir, buildFile, build, plugins: applied, kind, sourceRoot, usesCompose, versions };
}

/** The Gradle build that `start` belongs to, or null. */
export function findGradleRoot(start: string): string | null {
  for (let dir = resolve(start); ; dir = dirname(dir)) {
    if (findIn(dir, settingsFiles)) return dir;
    if (dirname(dir) === dir) break;
  }
  return findIn(start, buildFiles) ? resolve(start) : null;
}

/** Gradle builds one or two levels below `dir`, for a hint when there is none here. */
export function gradleRootsBelow(dir: string): string[] {
  const found: string[] = [];
  for (const name of subdirectories(dir)) {
    if (findIn(join(dir, name), settingsFiles)) found.push(name);
    else {
      for (const child of subdirectories(join(dir, name))) {
        if (findIn(join(dir, name, child), settingsFiles)) found.push(`${name}/${child}`);
      }
    }
  }
  return found;
}

export function readGradleProject(start: string): GradleProject | null {
  const root = findGradleRoot(start);
  if (!root) return null;
  const catalog = parseCatalog(readText(join(root, "gradle/libs.versions.toml")));
  const properties = new Map(
    [...readText(join(root, "gradle.properties")).matchAll(/^\s*([\w.-]+)\s*[=:]\s*(\S+)\s*$/gm)].map(
      (match) => [match[1], match[2]],
    ),
  );
  const settingsFile = findIn(root, settingsFiles);
  const settings = settingsFile ? readText(settingsFile) : "";
  const { includes, projectDirs, dynamic } = parseSettings(settings);

  const dirs = new Map<string, string>([[":", root]]);
  for (const path of includes) {
    // `include(":a:b")` also creates `:a`.
    const names = path.split(":").filter(Boolean);
    for (let length = 1; length <= names.length; length += 1) {
      const current = `:${names.slice(0, length).join(":")}`;
      if (dirs.has(current)) continue;
      const parent = dirs.get(length === 1 ? ":" : `:${names.slice(0, length - 1).join(":")}`)!;
      const custom = projectDirs.get(current);
      dirs.set(current, custom ? resolve(root, custom) : join(parent, names[length - 1]));
    }
  }
  if (dynamic) {
    const known = new Set(dirs.values());
    for (const dir of scanForModules(root)) {
      if (!known.has(dir)) dirs.set(`:${relative(root, dir).split(sep).join(":")}`, dir);
    }
  }

  const pluginVersions = new Map<string, string>();
  for (const { id, version } of catalog.plugins.values()) if (version) pluginVersions.set(id, version);
  for (const [id, version] of parsePlugins(stripComments(settings), catalog, properties).versions) {
    pluginVersions.set(id, version);
  }
  const modules: GradleModule[] = [];
  for (const [path, dir] of dirs) {
    const module = readModule(path, dir, catalog, properties);
    if (!module) continue;
    const { versions, ...rest } = module;
    for (const [id, version] of versions) pluginVersions.set(id, version);
    modules.push(rest);
  }
  return { root, modules, catalog, pluginVersions };
}

/** The module that compiles `dir`, or null when no module of the build does. */
export function owningModule(project: GradleProject, dir: string): GradleModule | null {
  const owner = project.modules
    .filter((module) => module.dir === dir || isInside(module.dir, dir))
    .sort((a, b) => b.dir.length - a.dir.length)[0];
  if (!owner) return null;
  if (owner.path !== ":") return owner;
  // Everything is below the root project, but it only compiles its own sources.
  const inside = relative(owner.dir, dir).split(sep);
  const ownSources = owner.kind !== null && (inside[0] === "src" || !inside.includes("src"));
  return ownSources ? owner : null;
}

// --- Values ---------------------------------------------------------------

/** Replaces `libs.versions.x.y.get().toInt()` with the value from the catalog. */
function resolveVersions(source: string, catalog: Catalog): string {
  return source.replace(/\blibs\.versions\.([\w.]+?)\.get\(\)(?:\.\w+\(\))*/g, (match, name: string) =>
    catalog.versions.get(name) ?? match,
  );
}

/** `[major, minor]` of compileSdk, or null when it is not written down literally. */
export function readCompileSdk(project: GradleProject, module: GradleModule): [number, number] | null {
  const root = project.modules.find(({ path }) => path === ":");
  for (const build of [module.build, root?.build ?? ""]) {
    const source = resolveVersions(build, project.catalog);
    const release = source.match(/\bcompileSdk\b[^\n]*(?:\n[^\n]*)?\brelease\s*\(\s*(\d+)\s*\)/);
    const plain = source.match(
      /\bcompileSdk(?:Version)?\b\s*(?:=|\(|\.set\()?\s*["']?(?:android-)?(\d+)(?:\.(\d+))?/,
    );
    const major = release?.[1] ?? plain?.[1];
    if (major === undefined) continue;
    const minor = source.match(/\b(?:minorApiLevel|compileSdkMinor)\s*=\s*(\d+)/)?.[1] ?? plain?.[2] ?? "0";
    return [Number(major), Number(minor)];
  }
  return null;
}

/** Value of `key = "..."`, `key "..."`, `key("...")`, or `key.set("...")`. */
export function readString(build: string, key: string): string | null {
  return (
    build.match(
      new RegExp(`(?<![\\w.])${key}\\s*(?:=|\\(|\\.set\\()?\\s*["']([^"'$\\n]+)["']`),
    )?.[1] ?? null
  );
}

export function readManifestPackage(module: GradleModule): string | null {
  const manifest = readText(join(module.dir, "src/main/AndroidManifest.xml"));
  return manifest.match(/<manifest\b[^>]*\bpackage\s*=\s*"([^"]+)"/)?.[1] ?? null;
}
