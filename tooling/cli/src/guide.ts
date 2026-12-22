import { relative, sep } from "node:path";
import { type GradleModule, type GradleProject, blocks, readCompileSdk } from "./gradle";
import type { ComposeRequirement, RegistryItem } from "./registry";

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
  // Shortcuts of the Compose Multiplatform plugin.
  const version = project.pluginVersions.get("org.jetbrains.compose");
  for (const [, name] of main.matchAll(/(?<![\w.])compose\.(runtime|foundation|ui|animation|material3?|desktop)\b/g)) {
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

export type GradleAdvice = {
  /** Build script to edit, relative to the project directory. */
  buildFile: string;
  /** A block that can be pasted at the end of the build script. */
  snippet: string[];
  /** Other things that have to change before the components compile. */
  requirements: string[];
};

export function adviseGradle(
  projectRoot: string,
  project: GradleProject | null,
  module: GradleModule | null,
  dependencies: string[],
  required: ComposeRequirement | undefined,
): GradleAdvice {
  const requirements: string[] = [];
  const isAndroid = module?.kind === "android";
  const declared = project && module ? declaredDependencies(project, module) : [];
  const bom = declared.find((entry) => entry.module === "androidx.compose:compose-bom");
  // Android-only projects use Google's coordinates for the same modules.
  const useAndroidx = isAndroid && !module.plugins.has("org.jetbrains.compose");
  const requiredVersion = useAndroidx ? required?.androidxVersion : required?.version;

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
  const lines = needed.map((coordinate) => {
    const [group, artifact, ownVersion] = coordinate.split(":");
    if (!composeName(coordinate)) {
      return `implementation("${group}:${artifact}:${ownVersion ?? "<version>"}")`;
    }
    const shownGroup = useAndroidx ? group.replace(/^org\.jetbrains\./, "androidx.") : group;
    if (useAndroidx && bom) return `implementation("${shownGroup}:${artifact}")`;
    const newest =
      projectVersion && requiredVersion && compareVersions(projectVersion, requiredVersion) < 0
        ? requiredVersion
        : (projectVersion ?? requiredVersion);
    return `implementation("${shownGroup}:${artifact}:${ownVersion ?? newest ?? "<version>"}")`;
  });

  // The Compose compiler plugin has the version of Kotlin.
  const kotlin = [...(project?.pluginVersions ?? [])].find(([id]) =>
    /^org\.jetbrains\.kotlin\.(jvm|android|multiplatform|plugin\.compose)$/.test(id),
  )?.[1];
  if (project && module && !module.usesCompose) {
    requirements.push(
      `Turn on Compose for this module, in its plugins block: id("org.jetbrains.kotlin.plugin.compose") version "${kotlin ?? "<your Kotlin version>"}"`,
    );
  }
  if (required) {
    if (bom?.version && compareVersions(bom.version, required.androidxBom) < 0) {
      requirements.push(`Update the Compose BOM from ${bom.version} to ${required.androidxBom} or later.`);
    } else if (projectVersion && requiredVersion && compareVersions(projectVersion, requiredVersion) < 0) {
      requirements.push(`Update Compose from ${projectVersion} to ${requiredVersion} or later.`);
    }
    if (kotlin && compareVersions(kotlin, required.kotlin) < 0) {
      requirements.push(`Update Kotlin from ${kotlin} to ${required.kotlin} or later.`);
    }
  }
  if (project && module && required) requirements.push(...androidRequirements(project, module, required));

  const indent = (depth: number) => "    ".repeat(depth);
  const snippet =
    lines.length === 0
      ? []
      : module?.kind === "multiplatform"
        ? [
            "kotlin {",
            `${indent(1)}sourceSets {`,
            `${indent(2)}commonMain.dependencies {`,
            ...lines.map((line) => `${indent(3)}${line}`),
            `${indent(2)}}`,
            `${indent(1)}}`,
            "}",
          ]
        : ["dependencies {", ...lines.map((line) => `${indent(1)}${line}`), "}"];
  return {
    buildFile: module ? relative(projectRoot, module.buildFile).split(sep).join("/") : "the build script of your module",
    snippet,
    requirements,
  };
}

function androidRequirements(project: GradleProject, module: GradleModule, required: ComposeRequirement): string[] {
  const result: string[] = [];
  const isAndroid = (candidate: GradleModule) =>
    [...candidate.plugins.keys()].some((id) => id.startsWith("com.android.")) || candidate.kind === "android";
  if (!isAndroid(module)) return result;
  const [major, minor = 0] = required.androidCompileSdk.split(".").map(Number);
  // An app that uses the shared module has to compile against the same API level.
  const affected = project.modules.filter(
    (candidate) => candidate === module || (module.kind === "multiplatform" && candidate.kind === "android"),
  );
  for (const candidate of affected) {
    const sdk = readCompileSdk(project, candidate);
    if (!sdk || sdk[0] > major || (sdk[0] === major && sdk[1] >= minor)) continue;
    const current = sdk[1] > 0 ? sdk.join(".") : sdk[0];
    result.push(
      `Raise compileSdk in ${candidate.path} from ${current} to ${required.androidCompileSdk} or later: ` +
        `compileSdk { version = release(${major}) { minorApiLevel = ${minor} } }`,
    );
  }
  const agp = [...project.pluginVersions].find(([id]) => id.startsWith("com.android."))?.[1];
  if (agp && compareVersions(agp, required.androidGradlePlugin) < 0) {
    result.push(`Update the Android Gradle Plugin from ${agp} to ${required.androidGradlePlugin} or later.`);
  }
  return result;
}

// --- Usage ----------------------------------------------------------------

/**
 * Code that uses the requested items: their registry examples inside
 * `KuiTheme`, with imports for wherever this project put them.
 */
export function usageExample(requested: RegistryItem[], installed: string[]): string[] {
  const examples = requested.flatMap((item) => (item.example ? [item.example] : []));
  if (examples.length === 0) return [];
  // KuiTheme does not arrange its content, so several examples would overlap.
  const stacked = examples.length > 1;
  const imports = new Set<string>(stacked ? ["import androidx.compose.foundation.layout.Column"] : []);
  const body: string[] = [];
  for (const example of examples) {
    for (const line of example) {
      if (line.startsWith("import ")) imports.add(line);
      else body.push(line);
    }
  }
  const code = body.join("\n");
  const used = new Set(["KuiTheme", ...(code.match(/\b(?:(?:Local)?Kui|kui[A-Z])\w+/g) ?? [])]);
  // An icon is an extension property, which needs an import of its own.
  for (const [, icon] of code.matchAll(/\bKuiIcons\.(\w+)/g)) used.add(icon);
  for (const name of used) {
    const declaration = new RegExp(`^(?:[a-z]+ )*(?:fun|class|object|interface|val) (?:\\w+\\.)?${name}\\b`, "m");
    const packageName = installed.find((source) => declaration.test(source))?.match(/^package (\S+)/m)?.[1];
    if (packageName) imports.add(`import ${packageName}.${name}`);
  }
  return [
    ...[...imports].sort(),
    "",
    "KuiTheme {",
    ...(stacked ? ["    Column {", ...body.map((line) => `        ${line}`), "    }"] : body.map((line) => `    ${line}`)),
    "}",
  ];
}
