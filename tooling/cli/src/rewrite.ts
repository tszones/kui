import { parseConfigDir, screensDirOf } from "./paths";
import { sha256 } from "./text";

/** Hard keywords cannot be used as a bare package segment. */
const kotlinHardKeywords = new Set([
  "as", "break", "class", "continue", "do", "else", "false", "for", "fun", "if", "in",
  "interface", "is", "null", "object", "package", "return", "super", "this", "throw",
  "true", "try", "typealias", "typeof", "val", "var", "when", "while",
]);

export type PackageMapping = {
  root: string;
  /** Replaces `dev.kui.components`. */
  components: string;
  /** Replaces `dev.kui.theme`. */
  theme: string;
  /** Replaces `dev.kui.screens`. */
  screens: string;
};

function packageSegmentProblem(segment: string): string | null {
  if (segment === "") return "it has an empty segment";
  if (!/^[\p{L}_][\p{L}\p{Nd}_]*$/u.test(segment)) {
    return `"${segment}" is not a valid Kotlin identifier`;
  }
  if (/^_+$/.test(segment)) return `"${segment}" is reserved in Kotlin`;
  if (kotlinHardKeywords.has(segment)) return `"${segment}" is a Kotlin keyword`;
  return null;
}

export function validatePackageName(name: string): void {
  for (const segment of name.split(".")) {
    const problem = packageSegmentProblem(segment);
    if (problem) {
      throw new Error(
        `Invalid package ${JSON.stringify(name)}: ${problem}. Use a name such as com.example.app.`,
      );
    }
  }
}

export function isPackageName(name: string): boolean {
  return name.split(".").every((segment) => packageSegmentProblem(segment) === null);
}

export function createPackageMapping(config: {
  package: string;
  componentsDir: string;
  themeDir: string;
  screensDir?: string;
}): PackageMapping {
  validatePackageName(config.package);
  const toPackage = (key: "componentsDir" | "themeDir" | "screensDir") => {
    const directory = key === "screensDir" ? screensDirOf(config) : config[key];
    const segments = parseConfigDir(directory, key);
    for (const segment of segments) {
      const problem = packageSegmentProblem(segment);
      if (problem) {
        throw new Error(
          `kui.json "${key}" (${JSON.stringify(directory)}) cannot be part of a Kotlin package: ` +
            `${problem}. Rename the directory, or remove "package" to keep dev.kui.*.`,
        );
      }
    }
    return [config.package, ...segments].join(".");
  };
  return {
    root: config.package,
    components: toPackage("componentsDir"),
    theme: toPackage("themeDir"),
    screens: toPackage("screensDir"),
  };
}

const kuiReference =
  /(?<![\p{L}\p{N}_$.`])dev\.kui(?![\p{L}\p{N}_])(?:\.(components|theme|screens)(?![\p{L}\p{N}_]))?/gu;

/**
 * Rewrites every `dev.kui.components`, `dev.kui.theme`, and `dev.kui.screens` reference (package
 * declaration, imports, qualified names, KDoc links, strings) in one pass, so
 * the result never depends on what the user's own package is called. Any other
 * `dev.kui` reference has no destination and is an error.
 */
export function rewritePackage(source: string, mapping: PackageMapping, label: string): string {
  return source.replace(
    kuiReference,
    (match: string, root: "components" | "theme" | "screens" | undefined, offset: number) => {
      if (root) return mapping[root];
      const line = source.slice(0, offset).split("\n").length;
      throw new Error(
        `Cannot rewrite ${label}:${line} to package ${mapping.root}: only dev.kui.components, ` +
          `dev.kui.theme, and dev.kui.screens can be mapped, found "${match}".`,
      );
    },
  );
}

/**
 * Turns the package of the project back into `dev.kui`. It is a guess, because the project can use its own package in
 * a file too, so compare the result with a known SHA-256.
 */
export function restorePackage(source: string, mapping: PackageMapping): string {
  const names = new Map([
    [mapping.components, "dev.kui.components"],
    [mapping.theme, "dev.kui.theme"],
    [mapping.screens, "dev.kui.screens"],
  ]);
  // The longer name first: one can be the start of the other.
  const alternatives = [...names.keys()].sort((a, b) => b.length - a.length).map((name) => name.replaceAll(".", "\\."));
  const reference = new RegExp(`(?<![\\p{L}\\p{N}_$.\`])(?:${alternatives.join("|")})(?![\\p{L}\\p{N}_])`, "gu");
  return source.replace(reference, (match) => names.get(match)!);
}

/** The SHA-256 of what the registry had, if nothing but the package was changed. Otherwise a hash of no use. */
export function originalOf(text: string, mapping: PackageMapping | null, target: string): string {
  if (!mapping) return sha256(text);
  const original = restorePackage(text, mapping);
  try {
    // Both ways, so that it is the same file and not only a similar one.
    return rewritePackage(original, mapping, target) === text ? sha256(original) : "";
  } catch {
    return "";
  }
}
