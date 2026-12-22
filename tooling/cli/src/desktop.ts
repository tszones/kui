import type { KuiConfig } from "./config";
import { kindNames } from "./detect";
import { type GradleModule, isDirectory } from "./gradle";
import { join } from "node:path";
import { parseConfigDir } from "./paths";

/** The source set that is compiled for the desktop, or null when the module has no such target. */
export function desktopSourceSet(module: GradleModule): string | null {
  // `jvm("desktop")` and `jvm()`, but not `jvmToolchain(17)`.
  const named = module.build.match(/(?<![\w.])jvm\s*\(\s*["'](\w+)["']/)?.[1];
  if (named) return `${named}Main`;
  if (/(?<![\w.])jvm\s*(?:\(\s*\)|\{)/.test(module.build)) return "jvmMain";
  // A convention plugin can hold the target.
  return ["desktopMain", "jvmMain"].find((name) => isDirectory(join(module.dir, "src", name))) ?? null;
}

/**
 * Where the files of items that only exist for the desktop go, relative to the project directory.
 * It is next to `sourceDir`, in the source set for the desktop. An error says why there is none.
 */
export function desktopSourceDir(config: KuiConfig, module: GradleModule | null, items: { name: string }[]): string {
  const segments = parseConfigDir(config.sourceDir, "sourceDir");
  const names = items.map(({ name }) => name).join(" and ");
  const refuse = (problem: string): never => {
    throw new Error(`${names} ${items.length > 1 ? "are" : "is"} only for desktop apps, and ${problem}`);
  };
  const place = module?.path === ":" ? "this project" : `the module ${module?.path}`;

  if (module?.kind === "android") {
    refuse(
      `${place} is ${kindNames.android} only. Nothing was written.\n` +
        "It can go into a multiplatform module with a jvm() target, or into a module with the Kotlin JVM plugin. " +
        "For another module, run this in its directory or change sourceDir in kui.json.",
    );
  }
  const at = segments.findLastIndex((segment, index) => segments[index - 1] === "src" && segment.endsWith("Main"));
  // src/main/kotlin: everything in the module is for the desktop.
  if (at < 0) return segments.join("/");

  const sourceSet = module ? desktopSourceSet(module) : "jvmMain";
  if (sourceSet === null) {
    refuse(`${place} has no desktop target. Nothing was written.\nAdd jvm() to the kotlin block of its build script, and run this again.`);
  }
  if (segments[at] !== "commonMain" && segments[at] !== sourceSet) {
    refuse(`code for the desktop cannot use what is in ${segments[at]}. Nothing was written.\nSet sourceDir in kui.json to a directory in commonMain.`);
  }
  return segments.with(at, sourceSet!).join("/");
}
