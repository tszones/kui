import { relative, sep } from "node:path";
import { desktopSourceSet } from "./desktop";
import { type GradleModule, type GradleProject, blocks, readCompileSdk } from "./gradle";
import { type ComposeRequirement, isScreen, type RegistryIndex, type RegistryItem } from "./registry";

// --- Gradle dependencies --------------------------------------------------

const composeGroup = /^(?:org\.jetbrains|androidx)\.compose\.(runtime|foundation|ui|animation|material3?|desktop):/;

/** What a Compose module hands on to those who depend on it, through `api`. */
const provides: Record<string, string[]> = {
  "runtime:runtime": [],
  "ui:ui": ["runtime:runtime"],
  "animation:animation": ["runtime:runtime"],
  "foundation:foundation": ["runtime:runtime", "ui:ui", "animation:animation"],
  "material:material": ["foundation:foundation"],
  "material3:material3": ["foundation:foundation"],
  "desktop:desktop": ["foundation:foundation"],
};

function withProvided(names: Iterable<string>): Set<string> {
  const all = new Set<string>();
  const add = (name: string) => {
    if (all.has(name)) return;
    all.add(name);
    provides[name]?.forEach(add);
  };
  for (const name of names) add(name);
  return all;
}

/** `androidx.compose.ui:ui` and `org.jetbrains.compose.ui:ui` are the same API: `ui:ui`. */
function composeName(coordinate: string): string | null {
  const [group, artifact] = coordinate.split(":");
  const family = `${group}:`.match(composeGroup)?.[1];
  if (!family) return null;
  return family === "desktop" ? "desktop:desktop" : `${family}:${artifact}`;
}

const escaped = (text: string) => text.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");

type Declared = { module: string; version?: string };

/** Dependencies of the main source set that are written down in the build script or the catalog. */
function declaredDependencies(project: GradleProject, module: GradleModule): Declared[] {
  const main =
    module.kind === "multiplatform"
      ? blocks(module.build, /\bcommonMain\b(?:\s+by\s+\w+)?(?:\s*\.\s*dependencies)?/).join("\n")
      : module.build.replace(/\b(?:\w+(?:Implementation|Api|Only|Classpath)|ksp\w*|kapt\w*)\b[^\n]*/g, "");
  const found: Declared[] = [];
  for (const match of main.matchAll(/["']([\w.-]+:[\w.-]+)(?::([^"'$@]+))?["']/g)) {
    found.push({ module: match[1], version: match[2] });
  }
  const uses = (name: string) => new RegExp(`\\blibs\\.${escaped(name)}(?![\\w-]|\\.(?!get\\b))`).test(main);
  for (const [name, library] of project.catalog.libraries) if (uses(name)) found.push(library);
  for (const [name, members] of project.catalog.bundles) {
    if (!uses(`bundles.${name}`)) continue;
    for (const member of members) {
      const library = project.catalog.libraries.get(member);
      if (library) found.push(library);
    }
  }
  // Shortcuts of the Compose Multiplatform plugin. `compose.desktop { }` and `compose.desktop.application { }` are settings.
  const version = project.pluginVersions.get("org.jetbrains.compose");
  for (const [, name] of main.matchAll(/(?<![\w.])compose\.(runtime|foundation|ui|animation|material3?|desktop(?=\.(?!application|nativeApplication)))\b/g)) {
    found.push({ module: `org.jetbrains.compose.${name}:${name}`, version: name === "material3" ? undefined : version });
  }
  return found;
}

/** Negative when `a` is older than `b`. A pre-release is older than its release. */
export function compareVersions(a: string, b: string): number {
  const parse = (version: string) => {
    const [numbers, ...suffix] = version.split("-");
    return { parts: numbers.split(".").map(Number), released: suffix.length === 0 };
  };
  const left = parse(a);
  const right = parse(b);
  for (let i = 0; i < Math.max(left.parts.length, right.parts.length); i += 1) {
    const difference = (left.parts[i] ?? 0) - (right.parts[i] ?? 0);
    if (difference !== 0) return difference;
  }
  return Number(left.released) - Number(right.released);
}

/** What some items need from a project. */
export type ComposeNeeds = Pick<RegistryIndex, "compose" | "composeVersions"> & {
  items: { name: string; minCompose?: string; registryDependencies?: string[] }[];
};

type Column = "version" | "androidxVersion" | "androidxBom";

/** Looks up versions in the table of the registry. An older registry has only `compose`. */
function readNeeds({ compose, composeVersions = [], items }: ComposeNeeds) {
  const table = [...composeVersions].sort((a, b) => compareVersions(a.version, b.version));
  // Single icons do not say what they need. They come with `icon`, which does.
  const versioned = items.filter(({ minCompose }) => minCompose !== undefined);
  const needs = (versioned.length > 0 ? versioned : items).map(({ name, minCompose }) => ({
    name,
    row: table.find(({ version }) => version === minCompose) ?? compose ?? table.at(-1),
  }));
  const newer = (a?: ComposeRequirement, b?: ComposeRequirement) =>
    !a || (b && compareVersions(b.version, a.version) > 0) ? b : a;
  return {
    table,
    required: needs.map(({ row }) => row).reduce<ComposeRequirement | undefined>((a, b) => newer(a, b), undefined) ?? (items.length === 0 ? compose : undefined),
    newer,
    /** The entry for the Compose that a project has now. */
    rowOf: (column: Column, value: string) => table.findLast((row) => compareVersions(row[column], value) <= 0),
    /** Names the items that a requirement comes from, without what they brought along: the user has not asked for that. */
    because(needsMore: (row: ComposeRequirement) => boolean, requested: string[] = []): string {
      // Without versions for each item there is nothing to tell apart.
      if (versioned.length === 0) return "";
      const names = needs.filter(({ row }) => row && needsMore(row)).map(({ name }) => name);
      if (names.length === needs.length) return " Every component needs it.";
      const brought = new Set(items.filter(({ name }) => names.includes(name)).flatMap((item) => item.registryDependencies ?? []));
      const asked = names.filter((name) => requested.includes(name) || !brought.has(name));
      return ` Needed by ${asked.length > 1 ? `${asked.slice(0, -1).join(", ")} and ` : ""}${asked.at(-1)}.`;
    },
  };
}

export type GradleAdvice = {
  /** Build script to edit, relative to the project directory. */
  buildFile: string;
  /** A block that can be pasted at the end of the build script. */
  snippet: string[];
  /** Other things that have to change before the components compile. */
  requirements: string[];
  usesMaterial3: boolean;
};

export function adviseGradle(
  projectRoot: string,
  project: GradleProject | null,
  module: GradleModule | null,
  dependencies: string[],
  composeNeeds: ComposeNeeds,
  /** Whether something is installed that only exists for the desktop. */
  desktop = false,
  /** What the user asked for, as opposed to what came along with it. */
  requested?: string[],
): GradleAdvice {
  const requirements: string[] = [];
  const { table, required, newer, rowOf, because } = readNeeds(composeNeeds);
  const isAndroid = module?.kind === "android";
  const declared = project && module ? declaredDependencies(project, module) : [];
  const bom = declared.find((entry) => entry.module === "androidx.compose:compose-bom");
  // Android-only projects use Google's coordinates for the same modules.
  const useAndroidx = isAndroid && !module.plugins.has("org.jetbrains.compose");
  const column = useAndroidx ? "androidxVersion" : "version";
  const requiredVersion = required?.[column];

  const libraryVersion = declared.find(
    (entry) => entry.version && /^(runtime|foundation|ui|animation):/.test(composeName(entry.module) ?? ""),
  )?.version;
  const projectVersion =
    libraryVersion ?? (useAndroidx ? undefined : project?.pluginVersions.get("org.jetbrains.compose"));

  // Dependencies: only what the module does not already get.
  const has = withProvided(declared.flatMap((entry) => composeName(entry.module) ?? []));
  const missing = dependencies.filter((coordinate) => {
    const name = composeName(coordinate);
    if (name) return !has.has(name);
    const [group, artifact] = coordinate.split(":");
    return !declared.some((entry) => entry.module === `${group}:${artifact}`);
  });
  const needed = missing.filter((coordinate) => {
    const name = composeName(coordinate);
    return !name || !missing.some((other) => {
      const otherName = composeName(other);
      return otherName !== null && otherName !== name && withProvided([otherName]).has(name);
    });
  });
  // The Compose compiler plugin has the version of Kotlin.
  const kotlin = [...(project?.pluginVersions ?? [])].find(([id]) =>
    /^org\.jetbrains\.kotlin\.(jvm|android|multiplatform|plugin\.compose)$/.test(id),
  )?.[1];
  const setup = project && module ? androidSetup(project, module) : null;
  // A project without Compose gets the newest one that its Kotlin, compileSdk, and Android Gradle Plugin allow.
  const fits = (row: ComposeRequirement) =>
    (!kotlin || compareVersions(kotlin, row.kotlin) >= 0) &&
    (!setup?.agp || compareVersions(setup.agp, row.androidGradlePlugin) >= 0) &&
    (setup?.modules ?? []).every(({ sdk }) => compareVersions(sdk, row.androidCompileSdk) >= 0);
  const outdated =
    projectVersion !== undefined && requiredVersion !== undefined && compareVersions(projectVersion, requiredVersion) < 0;
  const version = outdated
    ? requiredVersion
    : (projectVersion ?? newer(required, table.findLast(fits))?.[column]);
  const isDesktopApp = module?.kind === "jvm" && module.plugins.has("org.jetbrains.compose");
  const lines = needed.map((coordinate) => {
    const [group, artifact, ownVersion] = coordinate.split(":");
    if (!composeName(coordinate)) {
      return `implementation("${group}:${artifact}:${ownVersion ?? "<version>"}")`;
    }
    const shownGroup = useAndroidx ? group.replace(/^org\.jetbrains\./, "androidx.") : group;
    if (useAndroidx && bom) return `implementation("${shownGroup}:${artifact}")`;
    return `implementation("${shownGroup}:${artifact}:${ownVersion ?? version ?? "<version>"}")`;
  });

  if (project && module && !module.usesCompose) {
    requirements.push(
      `Turn on Compose for this module, in its plugins block: id("org.jetbrains.kotlin.plugin.compose") version "${kotlin ?? "<your Kotlin version>"}"`,
    );
  }
  if (required) {
    if (bom?.version && compareVersions(bom.version, required.androidxBom) < 0) {
      requirements.push(
        `Update the Compose BOM from ${bom.version} to ${required.androidxBom} or later.` +
          because((row) => compareVersions(bom.version!, row.androidxBom) < 0, requested),
      );
    } else if (outdated) {
      requirements.push(
        `Update Compose from ${projectVersion} to ${requiredVersion} or later.` +
          because((row) => compareVersions(projectVersion, row[column]) < 0, requested),
      );
    }
    if (kotlin && compareVersions(kotlin, required.kotlin) < 0) {
      requirements.push(
        `Update Kotlin from ${kotlin} to ${required.kotlin} or later.` +
          because((row) => compareVersions(kotlin, row.kotlin) < 0, requested),
      );
      // Before 2.3.0, each KSP was made for one version of Kotlin and carries it in front: 2.1.21-2.0.2.
      const ksp = project?.pluginVersions.get("com.google.devtools.ksp");
      if (ksp?.startsWith(`${kotlin}-`)) {
        requirements.push(
          `Update KSP from ${ksp} together with Kotlin. Its version starts with the version of Kotlin that it is for.`,
        );
      }
    }
    // Compose is what asks for these. A project can already have a newer one than the components need.
    const current = projectVersion ? rowOf(column, projectVersion) : bom?.version ? rowOf("androidxBom", bom.version) : undefined;
    if (setup) requirements.push(...androidRequirements(setup, newer(required, current)!));
  }

  const indent = (depth: number) => "    ".repeat(depth);
  // Before Compose 1.13.0, this brings the part that draws on this computer. Since then, Foundation is enough, and the plugin
  // calls it deprecated. Any module can have it, because the app gets it from there.
  const hasDesktop = !version || compareVersions(version, "1.13.0") >= 0 || project?.modules.some(({ build }) => /\bcompose\.desktop\.(?!application|nativeApplication)\w|\borg\.jetbrains\.compose\.desktop:/.test(build));
  const desktopLines = [
    "// Compose brings Material along. Nothing here uses it.",
    "implementation(compose.desktop.currentOs) {",
    `${indent(1)}exclude(group${module?.buildFile.endsWith(".gradle") ? ":" : " ="} "org.jetbrains.compose.material")`,
    "}",
  ];
  const sourceSet = desktop && module?.kind === "multiplatform" && !hasDesktop ? desktopSourceSet(module) : null;
  // This has Foundation too, which stands for the rest.
  if (isDesktopApp && !hasDesktop && needed.some(composeName)) {
    lines.splice(0, lines.length, ...lines.filter((_, index) => !composeName(needed[index])), ...desktopLines);
  }
  // Older versions of the Kotlin plugin have no accessor for the source set of a named target.
  const [open, close] = sourceSet === "jvmMain" ? ["jvmMain.dependencies {", "}"] : [`named("${sourceSet}") { dependencies {`, "} }"];
  const snippet =
    lines.length === 0 && !sourceSet
      ? []
      : module?.kind === "multiplatform"
        ? [
            "kotlin {",
            `${indent(1)}sourceSets {`,
            ...(lines.length > 0
              ? [`${indent(2)}commonMain.dependencies {`, ...lines.map((line) => `${indent(3)}${line}`), `${indent(2)}}`]
              : []),
            ...(sourceSet
              ? [`${indent(2)}${open}`, ...desktopLines.map((line) => `${indent(3)}${line}`), `${indent(2)}${close}`]
              : []),
            `${indent(1)}}`,
            "}",
          ]
        : ["dependencies {", ...lines.map((line) => `${indent(1)}${line}`), "}"];
  return {
    buildFile: module ? relative(projectRoot, module.buildFile).split(sep).join("/") : "the build script of your module",
    snippet,
    requirements,
    usesMaterial3: declared.some((entry) => composeName(entry.module) === "material3:material3"),
  };
}

type AndroidSetup = { agp?: string; modules: { path: string; sdk: string }[] };

/** The Android versions that are written down, or null when the module is not for Android. */
function androidSetup(project: GradleProject, module: GradleModule): AndroidSetup | null {
  const isAndroid = [...module.plugins.keys()].some((id) => id.startsWith("com.android.")) || module.kind === "android";
  if (!isAndroid) return null;
  // An app that uses the shared module has to compile against the same API level.
  const affected = project.modules.filter(
    (candidate) => candidate === module || (module.kind === "multiplatform" && candidate.kind === "android"),
  );
  return {
    agp: [...project.pluginVersions].find(([id]) => id.startsWith("com.android."))?.[1],
    modules: affected.flatMap((candidate) => {
      const sdk = readCompileSdk(project, candidate);
      return sdk ? [{ path: candidate.path, sdk: sdk[1] > 0 ? sdk.join(".") : `${sdk[0]}` }] : [];
    }),
  };
}

function androidRequirements({ agp, modules }: AndroidSetup, required: ComposeRequirement): string[] {
  const result: string[] = [];
  const [major, minor = 0] = required.androidCompileSdk.split(".").map(Number);
  const setting = minor > 0 ? `compileSdk { version = release(${major}) { minorApiLevel = ${minor} } }` : `compileSdk = ${major}`;
  for (const { path, sdk } of modules) {
    if (compareVersions(sdk, required.androidCompileSdk) >= 0) continue;
    result.push(
      `Raise compileSdk in ${path} from ${sdk} to ${required.androidCompileSdk} or later, ` +
        `because Compose ${required.version} requires it: ${setting}`,
    );
  }
  if (agp && compareVersions(agp, required.androidGradlePlugin) < 0) {
    result.push(
      `Update the Android Gradle Plugin from ${agp} to ${required.androidGradlePlugin} or later, ` +
        `because Compose ${required.version} requires it.`,
    );
  }
  return result;
}

// --- Usage ----------------------------------------------------------------

/**
 * Code that uses the requested items: their registry examples, with imports for wherever this
 * project put them. Around them goes a `KuiTheme` when `withTheme` is true. An app that already has
 * one must not nest a second: without arguments, it would put the default colors back.
 */
export function usageExample(requested: RegistryItem[], installed: string[], withTheme = true): string[] {
  const examples = requested.filter(({ example }) => example);
  if (examples.length === 0) return [];
  const imports = new Set<string>();
  const linesOf = (items: RegistryItem[]) =>
    items.flatMap(({ example }) => example!).filter((line) => !line.startsWith("import ") || !imports.add(line));
  // A window goes around an app and not between other components, and a screen fills one.
  const alone = (item: RegistryItem) => item.sourceSet === "desktop" || isScreen(item);
  const windows = examples.filter(alone).map((item) => linesOf([item]));
  const others = examples.filter((item) => !alone(item));
  const body = linesOf(others);
  // KuiTheme does not arrange its content, so several examples would overlap.
  const stacked = others.length > 1;
  if (stacked) imports.add("import androidx.compose.foundation.layout.Column");
  const blocks = [
    ...windows,
    ...(others.length === 0 ? [] : [stacked ? ["Column {", ...body.map((line) => `    ${line}`), "}"] : body]),
  ];
  const code = blocks.flat().join("\n");
  const used = new Set([...(withTheme ? ["KuiTheme"] : []), ...(code.match(/\b(?:(?:Local)?Kui|kui[A-Z])\w+/g) ?? [])]);
  // An icon is an extension property, which needs an import of its own.
  for (const [, icon] of code.matchAll(/\bKuiIcons\.(\w+)/g)) used.add(icon);
  for (const name of used) {
    const declaration = new RegExp(`^(?:[a-z]+ )*(?:fun(?: <.*?>)?|class|object|interface|val) (?:\\w+\\.)?${name}\\b`, "m");
    const packageName = installed.find((source) => declaration.test(source))?.match(/^package (\S+)/m)?.[1];
    if (packageName) imports.add(`import ${packageName}.${name}`);
  }
  // The names of a screen have no prefix, and two screens can have the same one.
  for (const { example, files } of examples.filter(isScreen)) {
    const words = new Set(example!.join("\n").match(/\b[A-Za-z]\w+/g));
    const directory = files[0]!.target.split("/").at(-2);
    for (const source of installed) {
      const packageName = source.match(/^package (\S+)/m)?.[1];
      if (packageName?.split(".").at(-1) !== directory) continue;
      for (const [, name] of source.matchAll(/^(?:(?!private|internal)[a-z]+ )*(?:fun|class|object|interface|val) (?:\w+\.)?(\w+)/gm)) {
        if (words.has(name!)) imports.add(`import ${packageName}.${name}`);
      }
    }
  }
  const themed = (block: string[]) => (withTheme ? ["KuiTheme {", ...block.map((line) => `    ${line}`), "}"] : block);
  return [...[...imports].sort(), ...blocks.flatMap((block) => ["", ...themed(block)])];
}
