import { relative, sep } from "node:path";
import { configFileName, defaultConfig, type KuiConfig } from "./config";
import { candidateModules, kindNames, moduleForSourceDir, type Placement, placeInModule } from "./detect";
import { type GradleModule, type GradleProject, gradleRootsBelow } from "./gradle";
import { parseConfigDir } from "./paths";
import { askText, choose } from "./prompt";
import { quote } from "./runner";
import { validatePackageName } from "./rewrite";

export type SetupRequest = {
  command: "init" | "add";
  projectRoot: string;
  project: GradleProject | null;
  sourceDir?: string;
  package?: string;
  registry?: string;
  interactive: boolean;
  /** The command being run, with these options added or replaced. */
  rerun: (options: { sourceDir?: string; package?: string }) => string;
};

export type Setup = {
  config: KuiConfig;
  /** The module that compiles `sourceDir`, when there is one. */
  module: GradleModule | null;
  /** False when `sourceDir` is only the default, with nothing to back it up. */
  detected: boolean;
};

const examplePackage = "com.example.app";
/** How many modules an error lists. A large app can have dozens that use Compose. */
const listedModules = 8;

/** Works out `sourceDir` and `package` for a project without kui.json, or explains why it cannot. */
export async function resolveSetup(request: SetupRequest): Promise<Setup> {
  const { projectRoot, project } = request;
  if (request.package !== undefined) validatePackageName(request.package);

  if (request.sourceDir !== undefined) {
    const segments = parseConfigDir(request.sourceDir, "sourceDir");
    if (segments.length === 0) throw new Error("--source-dir must name a directory below the project.");
    const module = project && moduleForSourceDir(project, projectRoot, segments);
    const known = project && module ? placeInModule(project, projectRoot, module, defaultConfig, request.package) : null;
    const name = request.package ?? known?.package ?? (await missingPackage(request, request.sourceDir));
    return { config: toConfig(request, segments.join("/"), name), module, detected: true };
  }

  if (!project) {
    if (request.command === "add") throw new Error(noProjectMessage(request));
    return {
      config: toConfig(request, defaultConfig.sourceDir, request.package),
      module: null,
      detected: false,
    };
  }

  const places = candidateModules(project, projectRoot).map((module) =>
    placeInModule(project, projectRoot, module, defaultConfig, request.package),
  );
  if (places.length === 0) throw new Error(noModuleMessage(request, project));
  const place = places.length === 1 ? places[0] : await pickPlace(request, places);
  const name = place.package ?? (await missingPackage(request, place.sourceDir));
  if (place.package === null && name !== undefined) {
    // Now that there is a package, its directories may belong in the path.
    const placed = placeInModule(project, projectRoot, place.module, defaultConfig, name);
    return { config: toConfig(request, placed.sourceDir, name), module: place.module, detected: true };
  }
  return { config: toConfig(request, place.sourceDir, name), module: place.module, detected: true };
}

function toConfig(request: SetupRequest, sourceDir: string, name?: string): KuiConfig {
  const { style, platform, componentsDir, themeDir } = defaultConfig;
  return {
    style,
    platform,
    ...(name !== undefined ? { package: name } : {}),
    sourceDir,
    componentsDir,
    themeDir,
    ...(request.command === "init" && request.registry !== undefined ? { registry: request.registry } : {}),
  };
}

const describe = ({ module, sourceDir }: Placement) =>
  `${module.path === ":" ? "root project" : module.path} (${module.kind ? kindNames[module.kind] : "unknown"})  ${sourceDir}`;

async function pickPlace(request: SetupRequest, places: Placement[]): Promise<Placement> {
  if (request.interactive) {
    return places[await choose("Which module should hold the components?", places.map(describe))];
  }
  const commands = places.slice(0, listedModules).map(
    (place) =>
      `  ${place.module.path} (${place.module.kind ? kindNames[place.module.kind] : "unknown"})\n` +
      `    ${request.rerun({ sourceDir: place.sourceDir, package: place.package ?? examplePackage })}`,
  );
  const unknown = places.some((place) => place.package === null);
  throw new Error(
    `${places.length} modules could hold the components. Nothing was written. Run the command for the one you want:\n\n` +
      commands.join("\n\n") +
      (places.length > listedModules
        ? `\n\nThere are ${places.length - listedModules} more. For one of those, change --source-dir and --package.`
        : "") +
      (unknown ? `\n\nReplace ${examplePackage} with your own package.` : ""),
  );
}

async function missingPackage(request: SetupRequest, sourceDir: string): Promise<string | undefined> {
  // init has always accepted this: the files then keep dev.kui.*.
  if (request.command === "init" && !request.project) return undefined;
  if (request.interactive) {
    return askText(`Kotlin package for ${sourceDir}, such as ${examplePackage}: `, (answer) => {
      try {
        validatePackageName(answer);
        return null;
      } catch (error) {
        return (error as Error).message;
      }
    });
  }
  throw new Error(
    `Could not tell the Kotlin package for ${sourceDir}. Nothing was written. ` +
      `Run this with your own package:\n  ${request.rerun({ package: examplePackage })}`,
  );
}

function sourceDirHint(request: SetupRequest): string {
  const command = request.rerun({
    sourceDir: request.sourceDir ?? "src/commonMain/kotlin",
    package: request.package ?? examplePackage,
  });
  return `Or name the source directory and package yourself:\n  ${command}`;
}

/** Two lines, because Windows PowerShell 5.1 has no `&&`. */
function runIn(dir: string, request: SetupRequest): string {
  return `  cd ${quote(dir)}\n  ${request.rerun({})}`;
}

function noProjectMessage(request: SetupRequest): string {
  const problem =
    `There is no ${configFileName} in ${request.projectRoot}, and no Gradle project for kui init to read. ` +
    "Nothing was written.";
  const below = gradleRootsBelow(request.projectRoot);
  if (below.length > 0) {
    const commands = below.map((dir) => runIn(dir, request));
    return `${problem}\n\nThere is a Gradle project in ${below.join(" and ")}. Run it there:\n${commands.join("\n\n")}`;
  }
  return (
    `${problem}\n\nRun this in the root of your project, the directory with settings.gradle.kts:\n` +
    `  ${request.rerun({})}\n\n${sourceDirHint(request)}`
  );
}

function noModuleMessage(request: SetupRequest, project: GradleProject): string {
  const up = relative(request.projectRoot, project.root).split(sep).join("/");
  if (up !== "" && candidateModules(project, project.root).length > 0) {
    return (
      `${request.projectRoot} is inside the Gradle project ${project.root}. Nothing was written. ` +
      `Run it from there:\n${runIn(up, request)}`
    );
  }
  return (
    `Found no module with Kotlin sources in ${project.root}. Nothing was written.\n\n${sourceDirHint(request)}`
  );
}
