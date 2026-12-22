import { join, relative, sep } from "node:path";
import type { KuiConfig } from "./config";
import {
  type GradleModule,
  type GradleProject,
  owningModule,
  readManifestPackage,
  readSources,
  readString,
  type SourceFile,
} from "./gradle";
import { isInside } from "./paths";
import { isPackageName } from "./rewrite";

export const kindNames = { multiplatform: "multiplatform", android: "Android", jvm: "JVM" } as const;

/** Where components would go in one module. */
export type Placement = {
  module: GradleModule;
  /** Relative to the project directory, with forward slashes. */
  sourceDir: string;
  /** Null when neither the build script nor the sources tell. */
  package: string | null;
};

/**
 * Modules that could hold components. Shared multiplatform code wins over the
 * Android and desktop entry points that use it, and modules with Compose win
 * over those without.
 */
export function candidateModules(project: GradleProject, projectRoot: string): GradleModule[] {
  const usable = project.modules.filter(
    ({ kind, dir }) => kind !== null && (dir === projectRoot || isInside(projectRoot, dir)),
  );
  // The app itself is the likeliest answer, so it is listed first.
  const isApp = ({ plugins }: GradleModule) => Number(plugins.has("com.android.application"));
  usable.sort((a, b) => isApp(b) - isApp(a));
  const compose = usable.filter(({ usesCompose }) => usesCompose);
  if (compose.length === 0) return usable;
  const shared = compose.filter(({ kind }) => kind === "multiplatform");
  return shared.length > 0 ? shared : compose;
}

/** Finds the source directory and package for `module`; `givenPackage` replaces the inferred one. */
export function placeInModule(
  project: GradleProject,
  projectRoot: string,
  module: GradleModule,
  config: Pick<KuiConfig, "componentsDir">,
  givenPackage?: string,
): Placement {
  const sources = readSources(module.sourceRoot);
  const name = givenPackage ?? inferPackage(project, module, sources, config);
  let directory = module.sourceRoot;
  // Follow the project: Kotlin also allows leaving the package out of the path.
  if (name !== null && (sources.length === 0 || sources.some((file) => isBelowItsPackage(module, file)))) {
    directory = join(directory, ...name.split("."));
  }
  return { module, sourceDir: relative(projectRoot, directory).split(sep).join("/"), package: name };
}

function isBelowItsPackage(module: GradleModule, file: SourceFile): boolean {
  if (file.package === null) return false;
  const path = relative(module.sourceRoot, file.path).split(sep).slice(0, -1).join(".");
  return path === file.package;
}

export function inferPackage(
  project: GradleProject,
  module: GradleModule,
  sources: SourceFile[],
  config: Pick<KuiConfig, "componentsDir">,
): string | null {
  const declared = [
    readString(module.build, "namespace"),
    readManifestPackage(module),
  ].find((name) => name !== null && isPackageName(name));
  const packages = [
    ...new Set(
      sources.flatMap((file) =>
        file.package && !/^dev\.kui(\.|$)/.test(file.package) ? [file.package] : [],
      ),
    ),
  ];

  // An Android namespace can differ from the sources: templates use
  // `com.example.app.shared` for code in `com.example.app`.
  const isUsed = packages.some((name) => name === declared || name.startsWith(`${declared}.`));
  if (declared && (packages.length === 0 || isUsed)) return declared;

  const common = commonPackage(packages, config.componentsDir.split("/")[0]);
  if (common) return common;

  const mainClass = readString(module.build, "mainClass");
  const root = project.modules.find(({ path }) => path === ":");
  const fallbacks = [
    declared ?? null,
    readString(module.build, "applicationId"),
    mainClass?.includes(".") ? mainClass.slice(0, mainClass.lastIndexOf(".")) : null,
    readString(module.build, "group"),
    root ? readString(root.build, "group") : null,
  ];
  return fallbacks.find((name) => name !== null && isPackageName(name)) ?? null;
}

function commonPackage(packages: string[], firstComponentsSegment: string): string | null {
  if (packages.length === 0) return null;
  let common = packages[0].split(".");
  for (const name of packages) {
    const segments = name.split(".");
    const length = common.findIndex((segment, index) => segment !== segments[index]);
    if (length >= 0) common = common.slice(0, length);
  }
  // Sources only in `com.example.app.ui` should not lead to `com.example.app.ui.ui`.
  if (common.length > 2 && common[common.length - 1] === firstComponentsSegment) common.pop();
  const name = common.join(".");
  // `com` or `org` on its own is shared by accident.
  if (common.length < 2 && !packages.includes(name)) return null;
  return isPackageName(name) ? name : null;
}

/** Null when no module of the build compiles `sourceDir`. */
export function moduleForSourceDir(
  project: GradleProject,
  projectRoot: string,
  sourceDir: string[],
): GradleModule | null {
  return owningModule(project, join(projectRoot, ...sourceDir));
}
