import { existsSync, lstatSync, readFileSync, writeFileSync } from "node:fs";
import { resolve } from "node:path";
import type { FileChange } from "./install";
import { parseConfigDir, screensDirOf } from "./paths";
import { createPackageMapping } from "./rewrite";

export type KuiConfig = {
  style: string;
  package?: string;
  sourceDir: string;
  componentsDir: string;
  themeDir: string;
  /** Files written before 0.7 do not have it. */
  screensDir?: string;
  registry?: string;
  /** Name of the theme that `KuiThemeDefaults.kt` is made from. Without it that is the one of the registry. */
  theme?: string;
};

export const configFileName = "kui.json";

export const defaultConfig: KuiConfig = {
  style: "neutral",
  sourceDir: "composeApp/src/commonMain/kotlin",
  componentsDir: "ui/components",
  themeDir: "ui/theme",
  screensDir: "ui/screens",
};

function readConfigObject(projectRoot: string): Record<string, unknown> | null {
  const configPath = resolve(projectRoot, configFileName);
  if (!existsSync(configPath)) {
    if (lstatSync(configPath, { throwIfNoEntry: false })) {
      throw new Error(`${configPath} is a broken symbolic link.`);
    }
    return null;
  }
  let parsed: unknown;
  try {
    parsed = JSON.parse(readFileSync(configPath, "utf8"));
  } catch (error) {
    throw new Error(`Could not parse ${configPath}: ${(error as Error).message}`);
  }
  if (!parsed || typeof parsed !== "object" || Array.isArray(parsed)) {
    throw new Error(`${configPath} must contain a JSON object.`);
  }
  const record = parsed as Record<string, unknown>;
  if (record.registry !== undefined && typeof record.registry !== "string") {
    throw new Error(`${configPath} has a non-string "registry" field.`);
  }
  return record;
}

/** The configured registry, if there is a kui.json at all. */
export function readConfiguredRegistry(projectRoot: string): string | undefined {
  return readConfigObject(projectRoot)?.registry as string | undefined;
}

/** Null when there is no kui.json. */
export function readConfig(projectRoot: string): KuiConfig | null {
  const record = readConfigObject(projectRoot);
  if (!record) return null;
  for (const key of ["style", "sourceDir", "componentsDir", "themeDir"] as const) {
    const value = record[key];
    if (typeof value !== "string" || value.trim() === "") {
      throw new Error(`${configFileName} is missing a non-empty "${key}" string.`);
    }
  }
  if (record.screensDir !== undefined && (typeof record.screensDir !== "string" || record.screensDir.trim() === "")) {
    throw new Error(`${configFileName} has a "screensDir" that is not a non-empty string.`);
  }
  for (const key of ["package", "theme"] as const) {
    if (record[key] !== undefined && typeof record[key] !== "string") throw new Error(`${configFileName} has a non-string "${key}" field.`);
  }
  const config = record as unknown as KuiConfig;
  for (const key of ["sourceDir", "componentsDir", "themeDir"] as const) {
    parseConfigDir(config[key], key);
  }
  parseConfigDir(screensDirOf(config), "screensDir");
  if (config.package !== undefined) createPackageMapping({ ...config, package: config.package });
  return config;
}

/** Writes a new kui.json. Returns false, leaving it alone, if the path is taken. */
export function writeNewConfig(projectRoot: string, config: KuiConfig): boolean {
  const path = resolve(projectRoot, configFileName);
  // "wx" never overwrites, but on Windows it does create the target of a broken link.
  if (lstatSync(path, { throwIfNoEntry: false })) return false;
  try {
    writeFileSync(
      path,
      `${JSON.stringify(config, null, 2)}\n`,
      { flag: "wx" },
    );
    return true;
  } catch (error) {
    if ((error as NodeJS.ErrnoException).code === "EEXIST") return false;
    throw error;
  }
}

/** The change that puts `theme` into an existing kui.json, or null when it says that already. Everything else stays. */
export function themeChange(projectRoot: string, theme: string): FileChange | null {
  const physicalPath = resolve(projectRoot, configFileName);
  const before = readFileSync(physicalPath);
  const text = before.toString("utf8");
  const config = JSON.parse(text) as Partial<KuiConfig>;
  if (config.theme === theme) return null;
  const indent = text.match(/\n([ \t]+)"/)?.[1] ?? "  ";
  return { displayPath: configFileName, physicalPath, before, content: Buffer.from(`${JSON.stringify({ ...config, theme }, null, indent)}\n`) };
}
