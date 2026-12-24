import { blocks, parseCatalog, stripComments } from "../cli/src/gradle";

export type Sources = Map<string, string>;
type Issue = { path: string; line: number; message: string; level: "error" | "review" };
type Item = {
  name: string;
  sourceSet?: string;
  dependencies?: string[];
  registryDependencies?: string[];
  files: { target: string }[];
};

const core = "core/ui/build.gradle.kts";
const catalog = "gradle/libs.versions.toml";
const manifest = /^registry\/(?:theme|(?:components|screens)\/[^/]+)\/item\.json$/;
const common = /\/src\/commonMain\/.*\.kt$/;
const copied = /^(?:core\/ui\/src\/(?:common|jvm)Main\/kotlin\/dev\/kui\/(?:components|theme)|examples\/src\/commonMain\/kotlin\/dev\/kui\/screens)\//;
export function inputs(path: string) {
  return common.test(path) || (copied.test(path) && path.endsWith(".kt")) ||
    manifest.test(path) || path === core || path === catalog;
}

// Keep offsets for diagnostics. KDoc often contains complete examples, and Kotlin block comments nest.
function codeOnly(source: string) {
  const tokens = /\/\*|\/\/[^\n]*|"""[\s\S]*?"""|"(?:\\.|[^"\\\n])*"|'(?:\\.|[^'\\\n])'/g;
  const comments = /\/\*|\*\//g;
  let start = 0;
  let code = "";
  for (let token; (token = tokens.exec(source)); ) {
    if (token[0] === "/*") {
      comments.lastIndex = tokens.lastIndex;
      let depth = 1;
      for (let next; depth && (next = comments.exec(source)); ) depth += next[0] === "/*" ? 1 : -1;
      tokens.lastIndex = depth ? source.length : comments.lastIndex;
    }
    code += source.slice(start, token.index) + source.slice(token.index, tokens.lastIndex).replace(/[^\n]/g, " ");
    start = tokens.lastIndex;
  }
  return code + source.slice(start);
}

const modules = ["animation", "foundation", "runtime", "ui"];
const coordinate = (name: string) => `org.jetbrains.compose.${name}:${name}`;
const allowed = new Set(modules.map(coordinate));

function registry(files: Sources, issues: Issue[]) {
  const items = new Map<string, Item>();
  const owners = new Map<string, Item>();
  const packages = new Map<string, Item>();
  for (const [path, source] of files) {
    if (!manifest.test(path)) continue;
    let item: Item;
    try {
      item = JSON.parse(source);
    } catch {
      throw new Error(`${path}: fix invalid registry JSON before checking dependencies.`);
    }
    items.set(item.name, item);
    for (const { target } of item.files) {
      const root = target.startsWith("ui/screens/") ? "examples" : "core/ui";
      const set = item.sourceSet === "desktop" ? "jvmMain" : "commonMain";
      const relative = target.slice(3);
      owners.set(`${root}/src/${set}/kotlin/dev/kui/${relative}`, item);
      packages.set(`dev.kui.${relative.slice(0, relative.lastIndexOf("/")).replaceAll("/", ".")}`, item);
    }
    for (const dependency of item.dependencies ?? []) {
      if (!allowed.has(dependency)) issues.push({
        path, line: 1, level: "error",
        message: `${item.name} requires ${dependency}. Keep copied source on the four Compose modules and move integrations to the host.`,
      });
    }
  }

  // Follow transitive installs too. The registry builder diagnoses cycles and unknown item names.
  function installed(item: Item, seen = new Set<Item>()) {
    if (seen.has(item)) return seen;
    seen.add(item);
    for (const name of item.registryDependencies ?? []) {
      const dependency = items.get(name);
      if (dependency) installed(dependency, seen);
    }
    return seen;
  }

  return { owners, packages, installed };
}

type Report = (at: number, message: string, level?: Issue["level"]) => void;

function checkBuild(source: string, libraries: ReturnType<typeof parseCatalog>["libraries"], report: Report) {
  const build = stripComments(source);
  const shared = blocks(build, /\bcommonMain(?:\.dependencies|\s+by\s+getting)?/);
  for (const block of shared) {
    for (const call of block.matchAll(/\b(?:api|implementation|compileOnly|runtimeOnly)\s*\(\s*([^\s)]+)/g)) {
      const arg = call[1];
      const module = libraries.get(arg.replace(/^libs\./, ""))?.module ?? arg.replace(/^"|"$/g, "").split(":").slice(0, 2).join(":");
      if (allowed.has(module) || modules.some((name) => arg === `compose.${name}`)) continue;
      const known = module.includes(":") || /^(?:compose\.|project\()/.test(arg);
      report(source.indexOf(call[0]), `Check commonMain dependency ${arg} (${module}). Use Compose Runtime, Foundation, UI and Animation here. Move integrations to the host.`, known ? "error" : "review");
    }
  }
}

function inspect(files: Sources) {
  const issues: Issue[] = [];
  const { owners, packages, installed } = registry(files, issues);
  const libraries = parseCatalog(files.get(catalog) ?? "").libraries;
  for (const [path, source] of files) {
    const report = (at: number, message: string, level: Issue["level"] = "error") => {
      issues.push({ path, line: source.slice(0, at).split("\n").length, message, level });
    };
    if (path === core) checkBuild(source, libraries, report);
    if (!path.endsWith(".kt")) continue;
    const code = codeOnly(source);
    if (common.test(path)) {
      const platform = /(?<![\w.])(?:(?:java|javax|android|platform\.[A-Z]\w*|kotlinx\.(?:cinterop|browser)|org\.w3c\.dom|androidx\.(?:activity|appcompat))\.[\w.*]+|androidx\.compose\.ui\.platform\.Local(?:Context|View|Configuration)\b)/g;
      for (const match of code.matchAll(platform)) {
        report(match.index, `${match[0]} is platform specific. Use a common API or move the implementation to its platform source set.`);
      }
    }
    if (!copied.test(path)) continue;
    for (const match of code.matchAll(/^[ \t]*import[ \t]+([\w.*]+)/gm)) {
      const name = match[1];
      if (!/^(?:kotlin|kotlinx\.coroutines|androidx\.compose|dev\.kui|java|javax|android|platform)\./.test(name)) {
        report(match.index + match[0].indexOf(name), `Cannot install ${name} with Kui. Use the Compose modules or move the integration to a host.`);
      }
    }
    const owner = owners.get(path);
    if (!owner) report(0, "Source missing from the registry. Add its ui/ target to item.json and run bun run registry:sync.");
    const available = owner && installed(owner);
    const missing = new Set<string>();
    for (const match of code.matchAll(/(?<![\w.])(?:androidx\.compose|dev\.kui)\.[\w.*]+/g)) {
      const name = match[0];
      const part = name.split(".")[2];
      if (name.startsWith("androidx.compose.") && /^material(?:3)?$/.test(part)) {
        report(match.index, `${name} uses Material. Use Compose Foundation or Kui and keep Material in host code.`);
      } else if (owner && available && name.startsWith("dev.kui.")) {
        const pkg = name.split(".").slice(0, part === "theme" ? 3 : 4).join(".");
        const provider = packages.get(pkg);
        if (missing.has(pkg) || (provider && available.has(provider))) continue;
        missing.add(pkg);
        const fix = provider ? `Add ${provider.name} to registryDependencies in ${owner.name}/item.json.`
          : "Use a published registry item or move the private API to the host.";
        report(match.index, `${owner.name} cannot install ${pkg}. ${fix}`);
      } else if (name.startsWith("androidx.compose.") && !modules.includes(part)) {
        report(match.index, `${name} is outside the four Compose modules. Move the integration to the host.`);
      } else if (owner && modules.includes(part) && !owner.dependencies?.includes(coordinate(part))) {
        if (missing.has(part)) continue;
        missing.add(part);
        report(match.index, `${owner.name} uses ${part}. Add ${coordinate(part)} to dependencies in its item.json.`);
      }
    }
    if (path.includes("/components/")) checkComponent(code, report);
  }
  return issues;
}

function checkComponent(code: string, report: Report) {
  const alias = code.match(/^\s*import androidx\.compose\.ui\.graphics\.Color as (\w+)/m)?.[1] ?? "Color";
  const literal = /\s*(?:\(\s*0[xX][\da-fA-F_]+[uUlL]*\s*\)|\.\s*(?:Red|Green|Blue|Yellow|Cyan|Magenta)\b)/;
  const fixedColor = new RegExp(`\\b(?:Color|${alias})${literal.source}`, "g");
  for (const match of code.matchAll(fixedColor)) {
    report(match.index, `${match[0]} fixes a component color. Read LocalKuiColors.current or accept a color from the caller.`);
  }
  for (const match of code.matchAll(/\b(LaunchedEffect|DisposableEffect)\s*\(/g)) {
    report(match.index, `Check ${match[1]} keys and cleanup. Avoid restarting expensive work on recomposition.`, "review");
  }
}

// Count individual occurrences so shifting an old line is harmless and copying it is visible.
export function check(before: Sources, after: Sources) {
  const previous = new Map<string, number>();
  const key = (issue: Issue) => `${issue.path}\0${issue.message}`;
  for (const issue of inspect(before)) previous.set(key(issue), (previous.get(key(issue)) ?? 0) + 1);
  const added = inspect(after).filter((issue) => {
    const count = previous.get(key(issue)) ?? 0;
    if (!count) return true;
    previous.set(key(issue), count - 1);
    return false;
  });
  const lines = (text = "") => text.trimEnd().split("\n").length;
  for (const [path, source] of after) {
    if (!copied.test(path) || !path.includes("/components/")) continue;
    const size = lines(source);
    if (size > 500 && size > lines(before.get(path))) added.push({
      path, line: 1, level: "review", message: `${size} lines. Consider extracting layout or state helpers.`,
    });
  }
  return added;
}
