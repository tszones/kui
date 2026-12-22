import { afterAll, beforeAll, describe, expect, setDefaultTimeout, test } from "bun:test";
import { existsSync, mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { dirname, join } from "node:path";
import { parseCatalog, parseSettings, readCompileSdk, readGradleProject } from "../src/gradle";
import { adviseGradle, compareVersions, usageExample } from "../src/guide";
import { candidateModules, moduleForSourceDir } from "../src/detect";
import { openRegistry, resolveInstallOrder, validateIndex, validateItem } from "../src/registry";
import { version } from "../package.json";
import { detectRunner, quote } from "../src/runner";
import { cliPath, item, kui, makeProject, repoRoot, snapshot, writeArtifacts } from "./helpers";

// Every test starts several processes, which takes a while on a busy machine.
setDefaultTimeout(30_000);

let temp: string;
beforeAll(() => {
  temp = mkdtempSync(join(tmpdir(), "kui-first-run-"));
});
afterAll(() => rmSync(temp, { recursive: true, force: true }));

let count = 0;
/** A project directory with these files. */
function project(files: Record<string, string>): string {
  const root = join(temp, `project-${(count += 1)}`);
  mkdirSync(root);
  for (const [path, content] of Object.entries(files)) {
    mkdirSync(dirname(join(root, path)), { recursive: true });
    writeFileSync(join(root, path), content);
  }
  return root;
}

const readConfig = (root: string) => JSON.parse(readFileSync(join(root, "kui.json"), "utf8"));

const catalog = `
[versions]
agp = "9.4.1"
compileSdk = "37"
compileSdkMinor = "1"
composeMultiplatform = "1.13.0" # shared
kotlin = "2.5.0"

[libraries]
compose-runtime = { module = "org.jetbrains.compose.runtime:runtime", version.ref = "composeMultiplatform" }
compose-foundation = { group = "org.jetbrains.compose.foundation", name = "foundation", version.ref = "composeMultiplatform" }
compose-ui = "org.jetbrains.compose.ui:ui:1.13.0"

[bundles]
compose = [
  "compose-runtime",
  "compose-foundation",
]

[plugins]
androidApplication = { id = "com.android.application", version.ref = "agp" }
androidLibrary = { id = "com.android.kotlin.multiplatform.library", version.ref = "agp" }
kotlin-multiplatform = { id = "org.jetbrains.kotlin.multiplatform", version.ref = "kotlin" }
kotlinJvm = { id = "org.jetbrains.kotlin.jvm", version.ref = "kotlin" }
composeCompiler = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }
composeMultiplatform = "org.jetbrains.compose:1.13.0"
`;

/** The layout of the Kotlin Multiplatform wizard: shared code plus one small module per platform. */
const multiplatform = {
  "settings.gradle.kts": `include(":androidApp")\ninclude(":desktopApp", ":webApp")\ninclude(":shared")\n`,
  "build.gradle.kts": `plugins {\n    alias(libs.plugins.kotlin.multiplatform) apply false\n}\n`,
  "gradle/libs.versions.toml": catalog,
  "shared/build.gradle.kts": `plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.composeMultiplatform)
}
kotlin {
    android {
        namespace = "org.example.project.shared"
        compileSdk {
            version = release(libs.versions.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
            }
        }
    }
    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
        }
    }
}
`,
  "shared/src/commonMain/kotlin/org/example/project/App.kt": "package org.example.project\n",
  "shared/src/commonMain/kotlin/org/example/project/data/Api.kt": "package org.example.project.data\n",
  "androidApp/build.gradle.kts": `plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
}
android {
    namespace = "org.example.project"
    compileSdk = 37
}
`,
  "androidApp/src/main/AndroidManifest.xml": "<manifest/>",
  "androidApp/src/main/kotlin/org/example/project/MainActivity.kt": "package org.example.project\n",
  "desktopApp/build.gradle.kts": `plugins {\n    alias(libs.plugins.kotlinJvm)\n    alias(libs.plugins.composeCompiler)\n}\n`,
  "desktopApp/src/main/kotlin/org/example/project/main.kt": "package org.example.project\n",
  "webApp/build.gradle.kts": `plugins {\n    alias(libs.plugins.kotlin.multiplatform)\n    alias(libs.plugins.composeCompiler)\n}\n`,
  "webApp/src/webMain/kotlin/org/example/project/main.kt": "package org.example.project\n",
};

const android = {
  "settings.gradle.kts": `rootProject.name = "App"\n// include(":old")\ninclude(":app")\n`,
  "app/build.gradle.kts": `plugins {
    id("com.android.application") version "9.4.1"
    id("org.jetbrains.kotlin.plugin.compose") version "2.5.0"
}
android {
    namespace = "com.example.app"
    compileSdk = 36
}
dependencies {
    implementation("androidx.activity:activity-compose:1.13.1")
}
`,
  "app/src/main/AndroidManifest.xml": "<manifest/>",
  "app/src/main/java/com/example/app/ui/MainActivity.kt": "package com.example.app.ui\n",
};

const groovy = {
  "settings.gradle": `include ':app'\n`,
  "build.gradle": `ext {\n    compileSdkVersion = 34\n}\n`,
  "app/build.gradle": `apply plugin: 'com.android.application'
apply plugin: 'org.jetbrains.kotlin.plugin.compose'
android {
    namespace 'com.acme.notes'
    compileSdkVersion rootProject.ext.compileSdkVersion
}
`,
  "app/src/main/java/com/acme/notes/MainActivity.kt": "package com.acme.notes\n",
};

const desktop = {
  "settings.gradle.kts": `rootProject.name = "Desk"\n`,
  "build.gradle.kts": `plugins {
    kotlin("jvm") version "2.5.0"
    id("org.jetbrains.kotlin.plugin.compose") version "2.5.0"
    id("org.jetbrains.compose") version "1.13.0"
}
dependencies {
    implementation(compose.desktop.currentOs)
}
`,
  "src/main/kotlin/desk/Main.kt": "package desk\n",
};

const twoModules = {
  "settings.gradle.kts": `include(":app", ":core:design")\n`,
  "app/build.gradle.kts": android["app/build.gradle.kts"],
  "app/src/main/java/com/example/app/MainActivity.kt": "package com.example.app\n",
  "core/design/build.gradle.kts": `plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.plugin.compose")
}
android { namespace = "com.example.design" }
`,
  "core/design/src/main/kotlin/com/example/design/Theme.kt": "package com.example.design\n",
};

describe("add without kui.json", () => {
  for (const [name, files, sourceDir, packageName] of [
    ["multiplatform", multiplatform, "shared/src/commonMain/kotlin/org/example/project", "org.example.project"],
    ["Android, Kotlin DSL", android, "app/src/main/java/com/example/app", "com.example.app"],
    ["Android, Groovy", groovy, "app/src/main/java/com/acme/notes", "com.acme.notes"],
    ["desktop", desktop, "src/main/kotlin/desk", "desk"],
  ] as const) {
    test(`${name}: installs into the right module and package`, async () => {
      const root = project(files);
      const result = await kui(["add", "button"], root);

      expect(result.stderr).toBe("");
      expect(result.exitCode).toBe(0);
      expect(readConfig(root)).toEqual({
        style: "neutral",
        package: packageName,
        sourceDir,
        componentsDir: "ui/components",
        themeDir: "ui/theme",
      });
      const button = readFileSync(join(root, sourceDir, "ui/components/button/KuiButton.kt"), "utf8");
      expect(button).toContain(`package ${packageName}.ui.components.button`);
      expect(result.stdout).toContain(`Into ${sourceDir}:`);
      expect(result.stdout).toContain(`import ${packageName}.ui.components.button.KuiButton\n`);
      expect(result.stdout).not.toContain("Warning");
      // Gradle files are the user's.
      for (const [path, content] of Object.entries(files)) {
        expect(readFileSync(join(root, path), "utf8")).toBe(content);
      }
      const again = await kui(["add", "button"], root);
      expect(again.stdout).toMatch(/0 written, \d+ identical, 0 conflict/);
    });
  }

  test("a Material app is told where KuiTheme goes, once", async () => {
    const files = {
      ...android,
      "app/build.gradle.kts": `${android["app/build.gradle.kts"]}\ndependencies { implementation("androidx.compose.material3:material3:1.4.0") }\n`,
    };
    const root = project(files);
    const first = await kui(["add", "button"], root);
    expect(first.stdout).toContain("Keep MaterialTheme and put KuiTheme inside it");
    expect(first.stdout).toContain("  KuiTheme {\n");
    // Pasted into the app, another KuiTheme would put the default colors back.
    const second = await kui(["add", "badge"], root);
    expect(second.stdout).not.toContain("MaterialTheme");
    expect(second.stdout).not.toContain("KuiTheme");
    expect(second.stdout).toContain("  KuiBadge");
    expect((await kui(["add", "button"], project(android))).stdout).not.toContain("MaterialTheme");
  });

  test("several modules: fails without a terminal and prints commands that work", async () => {
    const root = project(twoModules);
    const before = snapshot(root);
    for (const args of [["add", "button"], ["init"]]) {
      const result = await kui(args, root);
      expect(result.exitCode).toBe(1);
      expect(result.stderr).toContain("2 modules could hold the components");
      expect(snapshot(root)).toEqual(before);

      const commands = result.stderr.split("\n").filter((line) => line.startsWith("    ")).map((line) => line.trim());
      expect(commands).toEqual([
        `bun ${quote(cliPath)} ${args.join(" ")} --source-dir app/src/main/java/com/example/app --package com.example.app`,
        `bun ${quote(cliPath)} ${args.join(" ")} --source-dir core/design/src/main/kotlin/com/example/design --package com.example.design`,
      ]);
    }
    const listed = (await kui(["add", "button"], root)).stderr.split("\n").findLast((line) => line.startsWith("    "))!;
    const pasted = Bun.spawnSync(["sh", "-c", listed], { cwd: root, stdout: "pipe", stderr: "pipe" });
    expect(pasted.exitCode).toBe(0);
    expect(existsSync(join(root, "core/design/src/main/kotlin/com/example/design/ui/theme/KuiTheme.kt"))).toBe(true);
  });

  test("a large project lists the app first, and not everything", async () => {
    const files: Record<string, string> = {
      "settings.gradle.kts": Array.from({ length: 12 }, (_, i) => `include(":feature${i}")`).join("\n") + `\ninclude(":app")`,
      "app/build.gradle.kts": android["app/build.gradle.kts"],
    };
    for (let i = 0; i < 12; i += 1) files[`feature${i}/build.gradle.kts`] = twoModules["core/design/build.gradle.kts"];
    const { stderr } = await kui(["add", "button"], project(files));
    const listed = stderr.split("\n").filter((line) => /^  :/.test(line));
    expect(listed).toHaveLength(8);
    expect(listed[0]).toBe("  :app (Android)");
    expect(stderr).toContain("There are 5 more.");
  });

  test("never waits for input that cannot come", async () => {
    const root = project(twoModules);
    // stdin stays open and silent, as it does under an agent or a CI runner.
    const proc = Bun.spawn(["bun", cliPath, "add", "button"], { cwd: root, stdin: "pipe", stdout: "pipe", stderr: "pipe" });
    const timer = setTimeout(() => proc.kill(), 15_000);
    expect(await proc.exited).toBe(1);
    clearTimeout(timer);
  });

  test("a package nobody wrote down is asked for, not guessed", async () => {
    const root = project({ ...desktop, "src/main/kotlin/desk/Main.kt": "fun main() {}\n" });
    const before = snapshot(root);
    const result = await kui(["add", "button"], root);
    expect(result.exitCode).toBe(1);
    expect(result.stderr).toContain(`bun ${quote(cliPath)} add button --package com.example.app`);
    expect(snapshot(root)).toEqual(before);

    const named = await kui(["add", "button", "--package", "com.example.app"], root);
    expect(named.exitCode).toBe(0);
    // These sources leave the package out of the path, so Kui does too.
    expect(readConfig(root).sourceDir).toBe("src/main/kotlin");
  });

  test("outside a Gradle project it writes nothing and says where to run", async () => {
    const empty = project({});
    const result = await kui(["add", "button"], empty);
    expect(result.exitCode).toBe(1);
    expect(result.stderr).toContain("no Gradle project");
    expect(snapshot(empty)).toEqual({});

    const parent = project({ "mobile/settings.gradle.kts": "", "mobile/build.gradle.kts": "" });
    expect((await kui(["add", "button"], parent)).stderr).toContain(`cd mobile\n  bun ${quote(cliPath)} add button`);

    const inside = join(project(android), "app/src/main");
    expect((await kui(["add", "button"], inside)).stderr).toContain(`cd ../../..\n  bun ${quote(cliPath)} add button`);
  });

  test("an empty folder works with both options, and says that nothing compiles it", async () => {
    const root = project({});
    const args = ["add", "button", "--source-dir", "src/commonMain/kotlin", "--package", "com.example.app"];
    const result = await kui(args, root);
    expect(result.exitCode).toBe(0);
    expect(result.stdout).toContain("Warning: there is no Gradle project");
    expect(existsSync(join(root, "src/commonMain/kotlin/ui/components/button/KuiButton.kt"))).toBe(true);
  });

  test("dry-run and failed installs leave no kui.json behind", async () => {
    const root = project(android);
    const before = snapshot(root);
    const dry = await kui(["add", "button", "--dry-run"], root);
    expect(dry.exitCode).toBe(0);
    expect(dry.stdout).toContain("Would create kui.json");
    expect(snapshot(root)).toEqual(before);

    expect((await kui(["add", "nothing"], root)).exitCode).toBe(1);
    expect((await kui(["add", "button", "--source-dir", "../elsewhere"], root)).exitCode).toBe(1);
    expect(snapshot(root)).toEqual(before);

    // One long file name fails after kui.json was written.
    const registry = writeArtifacts(join(temp, "long-name"), [
      item("a", { "ui/components/a/A.kt": "val a = 1\n", [`ui/components/a/${"x".repeat(300)}.kt`]: "val b = 1\n" }),
    ]);
    const failed = await kui(["add", "a", "--registry", registry], root);
    expect(failed.exitCode).toBe(1);
    expect(snapshot(root)).toEqual(before);
  });
});

describe("the question", () => {
  /** Runs the CLI in a pseudo-terminal and types `answers`, one per prompt. */
  async function inTerminal(root: string, args: string[], answers: string[]) {
    let output = "";
    let prompts = 0;
    const { CI: _ci, KUI_REGISTRY: _registry, ...env } = process.env;
    const proc = Bun.spawn(["bun", cliPath, ...args], {
      cwd: root,
      env,
      terminal: {
        cols: 200,
        rows: 50,
        data(terminal, data) {
          output += new TextDecoder().decode(data);
          const seen = output.match(/Number \(1-\d\): |such as com\.example\.app: /g)?.length ?? 0;
          while (prompts < seen) terminal.write(answers[prompts++] ?? "\u0004");
        },
      },
    });
    const timer = setTimeout(() => proc.kill(), 15_000);
    const exitCode = await proc.exited;
    clearTimeout(timer);
    return { exitCode, output };
  }

  test.skipIf(process.platform === "win32")("takes a module number, and repeats after a wrong answer", async () => {
    const root = project(twoModules);
    const result = await inTerminal(root, ["add", "button"], ["7\r", "2\r"]);
    expect(result.output).toContain(":core:design (Android)");
    expect(result.exitCode).toBe(0);
    expect(readConfig(root).package).toBe("com.example.design");
  });

  test.skipIf(process.platform === "win32")("asks for a package that is not written down", async () => {
    const root = project({ ...desktop, "src/main/kotlin/desk/Main.kt": "fun main() {}\n" });
    const result = await inTerminal(root, ["init"], ["not a package\r", "com.acme.desk\r"]);
    expect(result.output).toContain("Invalid package");
    expect(result.exitCode).toBe(0);
    expect(readConfig(root)).toMatchObject({ package: "com.acme.desk", sourceDir: "src/main/kotlin" });
  });

  test.skipIf(process.platform === "win32")("writes nothing when it is cancelled", async () => {
    const root = project(twoModules);
    const before = snapshot(root);
    for (const key of ["\u0004", "\u0003"]) {
      const result = await inTerminal(root, ["add", "button"], [key]);
      expect(result.exitCode).toBe(1);
      expect(result.output).toContain("Nothing was written");
      expect(snapshot(root)).toEqual(before);
    }
  });
});

describe("init", () => {
  test("detects like add, and prints the next command", async () => {
    const root = project(android);
    const result = await kui(["init"], root);
    expect(result.exitCode).toBe(0);
    expect(readConfig(root)).toMatchObject({ package: "com.example.app", sourceDir: "app/src/main/java/com/example/app" });
    expect(result.stdout).toContain(":app (Android)");
    expect(result.stdout).toContain(`bun ${quote(cliPath)} add button`);
  });

  test("options win over detection", async () => {
    const root = project(twoModules);
    const result = await kui(["init", "--source-dir=./app/src/main/java/", "--package", "com.other"], root);
    expect(result.exitCode).toBe(0);
    expect(readConfig(root)).toMatchObject({ package: "com.other", sourceDir: "app/src/main/java" });

    // The package comes from the module that --source-dir points into.
    const inferred = project(twoModules);
    await kui(["init", "--source-dir", "core/design/src/main/kotlin"], inferred);
    expect(readConfig(inferred).package).toBe("com.example.design");

    for (const bad of ["/abs", "../up", "a\\b", "."]) {
      const refused = await kui(["init", "--source-dir", bad], project(android));
      expect(refused.exitCode, bad).toBe(1);
    }
  });
});

describe("an existing kui.json", () => {
  test("from 0.1.0 pointing at a missing module: warns and still installs", async () => {
    const root = makeProject(project(android), { sourceDir: "composeApp/src/commonMain/kotlin" });
    const config = readFileSync(join(root, "kui.json"), "utf8");
    const result = await kui(["add", "button"], root);
    expect(result.exitCode).toBe(0);
    expect(result.stdout).toContain("Warning: composeApp/src/commonMain/kotlin is not in any module");
    expect(result.stdout).toContain("Modules with Kotlin sources: :app");
    expect(readFileSync(join(root, "kui.json"), "utf8")).toBe(config);
    // The directory exists now; it is still not a module.
    expect((await kui(["add", "button"], root)).stdout).toContain("Warning");
  });

  test("is not overruled by options", async () => {
    const root = makeProject(project(android), { sourceDir: "app/src/main/java", package: "com.example.app" });
    const same = ["--source-dir", "app/src/main/java/", "--package", "com.example.app"];
    expect((await kui(["add", "button", "--dry-run", ...same], root)).exitCode).toBe(0);
    const result = await kui(["add", "button", "--package", "com.other"], root);
    expect(result.exitCode).toBe(1);
    expect(result.stderr).toContain('already has "package": "com.example.app"');
    expect(existsSync(join(root, "app/src/main/java/ui"))).toBe(false);
  });
});

describe("reading Gradle files", () => {
  test("settings: comments, Groovy, nested paths, custom directories, computed modules", () => {
    const parsed = parseSettings(`
      // include(":commented")
      /* include(":blocked") */
      include(
          ":app", // the app
          ":core:ui",
      )
      include 'lib', ':tools'
      includeBuild("build-logic")
      maven { url = uri("https://example.com") }
      project(":core:ui").projectDir = file("design/system")
    `);
    expect(parsed.includes).toEqual([":app", ":core:ui", ":lib", ":tools"]);
    expect([...parsed.projectDirs]).toEqual([[":core:ui", "design/system"]]);
    expect(parsed.dynamic).toBe(false);
    expect(parseSettings(`listOf("a", "b").forEach { include(":$it") }`).dynamic).toBe(true);
  });

  test("computed modules are found by their build scripts", () => {
    const root = project({
      ...android,
      "settings.gradle.kts": `file("apps").listFiles()?.forEach { include(":apps:\${it.name}") }\n`,
      "apps/one/build.gradle.kts": `plugins { id("com.android.application") }\nandroid { namespace = "com.example.one" }`,
    });
    const read = readGradleProject(root)!;
    expect(moduleForSourceDir(read, root, ["apps", "one", "src", "main", "java"])?.path).toBe(":apps:one");
  });

  test("a module in a custom directory, and one outside the project", () => {
    const root = project({
      "settings.gradle.kts": `include(":ui", ":up")\nproject(":ui").projectDir = file("libs/ui")\nproject(":up").projectDir = file("../up")\n`,
      "libs/ui/ui.gradle.kts": `plugins { kotlin("multiplatform") }`,
    });
    expect(readGradleProject(root)!.modules.map(({ path, kind }) => [path, kind])).toEqual([[":ui", "multiplatform"]]);
  });

  test("shared code without Compose does not win over the app that has it", () => {
    const root = project({
      ...android,
      "settings.gradle.kts": `include(":app", ":shared")`,
      "shared/build.gradle.kts": `plugins { kotlin("multiplatform") }`,
      "shared/src/commonMain/kotlin/A.kt": "package com.example.shared\n",
    });
    expect(candidateModules(readGradleProject(root)!, root).map(({ path }) => path)).toEqual([":app"]);
  });

  test("Compose applied by a convention plugin shows in the sources", () => {
    const root = project({
      "settings.gradle.kts": `include(":app", ":data")`,
      "app/build.gradle.kts": `plugins { id("my.android.app") }`,
      "app/src/main/AndroidManifest.xml": "<manifest/>",
      "app/src/main/kotlin/com/a/Main.kt": "package com.a\nimport androidx.compose.runtime.Composable\n",
      "data/build.gradle.kts": `plugins { id("my.library") }`,
      "data/src/main/kotlin/com/d/Data.kt": "package com.d\n",
    });
    expect(candidateModules(readGradleProject(root)!, root).map(({ path }) => path)).toEqual([":app"]);
  });

  test("version catalog", () => {
    const parsed = parseCatalog(catalog);
    expect(parsed.plugins.get("kotlin.multiplatform")).toEqual({ id: "org.jetbrains.kotlin.multiplatform", version: "2.5.0" });
    expect(parsed.libraries.get("compose.foundation")).toEqual({
      module: "org.jetbrains.compose.foundation:foundation",
      version: "1.13.0",
    });
    expect(parsed.bundles.get("compose")).toEqual(["compose.runtime", "compose.foundation"]);
  });

  test("compileSdk in every spelling", () => {
    for (const [line, expected] of [
      ["compileSdk = 36", [36, 0]],
      ["compileSdk 35", [35, 0]],
      ["compileSdkVersion(34)", [34, 0]],
      [`compileSdkVersion "android-33"`, [33, 0]],
      ["compileSdk { version = release(37) { minorApiLevel = 1 } }", [37, 1]],
      ["compileSdk {\n  version = release(libs.versions.compileSdk.get().toInt()) {\n    minorApiLevel = 2\n  }\n}", [37, 2]],
      ["compileSdk = libs.versions.compileSdk.get().toInt()", [37, 0]],
      ["compileSdk = Config.sdk", null],
    ] as const) {
      const root = project({
        "settings.gradle.kts": `include(":app")`,
        "gradle/libs.versions.toml": catalog,
        "app/build.gradle.kts": `plugins { id("com.android.application") }\nandroid {\n${line}\n}`,
      });
      const read = readGradleProject(root)!;
      const app = read.modules.find(({ path }) => path === ":app")!;
      expect(readCompileSdk(read, app), line).toEqual(expected as [number, number] | null);
    }
  });
});

describe("Gradle advice", () => {
  const row = (version: string, kotlin: string, androidxBom: string, androidCompileSdk: string, androidGradlePlugin: string) => ({
    version,
    kotlin,
    androidxVersion: version,
    androidxBom,
    androidCompileSdk,
    androidGradlePlugin,
  });
  const required = row("1.13.0", "2.2.0", "2026.11.01", "37.1", "9.1.0");
  const composeVersions = [
    row("1.8.0", "2.1.0", "2025.04.01", "35", "8.2.0"),
    row("1.11.0", "2.2.0", "2026.04.01", "35", "8.6.0"),
    row("1.12.0", "2.2.0", "2026.08.00", "37", "9.1.0"),
    required,
  ];
  const dependencies = [
    "org.jetbrains.compose.runtime:runtime",
    "org.jetbrains.compose.ui:ui",
    "org.jetbrains.compose.foundation:foundation",
    "org.jetbrains.compose.animation:animation",
  ];
  /** Without `items`, a registry that has one requirement for everything, as before version 0.4. */
  function advise(
    files: Record<string, string>,
    path: string,
    items?: Record<string, string | undefined>,
    brings: Record<string, string[]> = {},
    requested?: string[],
  ) {
    const root = project(files);
    const read = readGradleProject(root)!;
    const needs = items
      ? { compose: required, composeVersions, items: Object.entries(items).map(([name, minCompose]) => ({ name, minCompose, registryDependencies: brings[name] })) }
      : { compose: required, items: [{ name: "button" }] };
    return adviseGradle(root, read, read.modules.find((module) => module.path === path)!, dependencies, needs, false, requested);
  }
  const app = (dependency: string, compileSdk = "compileSdk { version = release(37) { minorApiLevel = 1 } }") => ({
    "settings.gradle.kts": `include(":app")`,
    "app/build.gradle.kts": `plugins { id("com.android.application") version "9.4.1"; id("org.jetbrains.kotlin.plugin.compose") }
android { ${compileSdk} }
dependencies {
    ${dependency}
}`,
  });

  test("multiplatform: nothing to add when foundation is there, but the Android app has to follow", () => {
    expect(advise(multiplatform, ":shared")).toEqual({
      buildFile: "shared/build.gradle.kts",
      snippet: [],
      requirements: [
        "Raise compileSdk in :androidApp from 37 to 37.1 or later, because Compose 1.13.0 requires it: compileSdk { version = release(37) { minorApiLevel = 1 } }",
      ],
      usesMaterial3: false,
    });
  });

  test("says whether the module has Material 3", () => {
    expect(advise(app(`implementation("androidx.compose.material3:material3:1.4.0")`), ":app").usesMaterial3).toBe(true);
    expect(advise(app(`implementation("androidx.compose.foundation:foundation:1.13.0")`), ":app").usesMaterial3).toBe(false);
    expect(advise(app(`androidTestImplementation("androidx.compose.material3:material3:1.4.0")`), ":app").usesMaterial3).toBe(false);
  });

  test("multiplatform: a block to paste, with the version the project already uses", () => {
    const files = {
      "settings.gradle.kts": `include(":shared")`,
      "shared/build.gradle.kts": `plugins {
    kotlin("multiplatform") version "2.5.0"
    id("org.jetbrains.kotlin.plugin.compose") version "2.5.0"
    id("org.jetbrains.compose") version "1.14.0"
}`,
    };
    expect(advise(files, ":shared").snippet).toEqual([
      "kotlin {",
      "    sourceSets {",
      "        commonMain.dependencies {",
      `            implementation("org.jetbrains.compose.foundation:foundation:1.14.0")`,
      "        }",
      "    }",
      "}",
    ]);
  });

  test("Android: Google's coordinates, and no version next to a BOM", () => {
    const plain = advise(app(""), ":app");
    expect(plain.snippet).toEqual(["dependencies {", `    implementation("androidx.compose.foundation:foundation:1.13.0")`, "}"]);
    expect(plain.requirements).toEqual([]);

    const bom = `implementation(platform("androidx.compose:compose-bom:2024.09.00"))`;
    const withBom = advise(app(bom), ":app");
    expect(withBom.snippet[1]).toBe(`    implementation("androidx.compose.foundation:foundation")`);
    expect(withBom.requirements).toEqual(["Update the Compose BOM from 2024.09.00 to 2026.11.01 or later."]);
    expect(advise(app(`${bom}\nimplementation("androidx.compose.material3:material3")`), ":app").snippet).toEqual([]);
    // Test and debug dependencies are not there for components.
    expect(advise(app(`debugImplementation("androidx.compose.foundation:foundation:1.13.0")`), ":app").snippet).toHaveLength(3);
  });

  test("Android: compileSdk, AGP, and the Compose plugin", () => {
    const files = {
      "settings.gradle.kts": `include(":app")`,
      "app/build.gradle.kts": `plugins {
    id("com.android.application") version "8.13.0"
    id("org.jetbrains.kotlin.android") version "2.2.0"
}
android { compileSdk = 36 }`,
    };
    expect(advise(files, ":app").requirements).toEqual([
      `Turn on Compose for this module, in its plugins block: id("org.jetbrains.kotlin.plugin.compose") version "2.2.0"`,
      "Raise compileSdk in :app from 36 to 37.1 or later, because Compose 1.13.0 requires it: compileSdk { version = release(37) { minorApiLevel = 1 } }",
      "Update the Android Gradle Plugin from 8.13.0 to 9.1.0 or later, because Compose 1.13.0 requires it.",
    ]);
  });

  test("desktop: versions from gradle.properties", () => {
    const { snippet, requirements } = advise(
      {
        "settings.gradle.kts": `pluginManagement { plugins { kotlin("jvm").version(extra["kotlin.version"] as String); id("org.jetbrains.compose").version(extra["compose.version"] as String) } }`,
        "gradle.properties": "kotlin.version=2.1.21\ncompose.version=1.8.2\n",
        "build.gradle.kts": `plugins {
    kotlin("jvm")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
}
dependencies { implementation(compose.desktop.currentOs) }`,
      },
      ":",
    );
    expect(snippet).toEqual([]);
    expect(requirements).toEqual([
      "Update Compose from 1.8.2 to 1.13.0 or later.",
      "Update Kotlin from 2.1.21 to 2.2.0 or later.",
    ]);
  });

  describe("with a version for each item", () => {
    const old = (compose: string, compileSdk = 35, agp = "8.6.0", kotlin = "2.1.0") => ({
      "settings.gradle.kts": `include(":app")`,
      "app/build.gradle.kts": `plugins {
    id("com.android.application") version "${agp}"
    id("org.jetbrains.kotlin.android") version "${kotlin}"
    id("org.jetbrains.kotlin.plugin.compose") version "${kotlin}"
}
android { compileSdk = ${compileSdk} }
dependencies {
    ${compose}
}`,
    });
    const foundation = (version: string) => `implementation("androidx.compose.foundation:foundation:${version}")`;
    const bom = (version: string) => `implementation(platform("androidx.compose:compose-bom:${version}"))\n    ${foundation("").replace(':"', '"')}`;

    test("an older project that is new enough has nothing to change", () => {
      expect(advise(old(foundation("1.8.3")), ":app", { theme: "1.8.0", button: "1.8.0" }).requirements).toEqual([]);
      expect(advise(old(bom("2025.06.00")), ":app", { theme: "1.8.0", button: "1.8.0" }).requirements).toEqual([]);
    });

    test("names the item that needs more, and how much", () => {
      expect(advise(old(foundation("1.8.3")), ":app", { theme: "1.8.0", input: "1.11.0", button: "1.8.0" }).requirements).toEqual([
        "Update Compose from 1.8.3 to 1.11.0 or later. Needed by input.",
        "Update Kotlin from 2.1.0 to 2.2.0 or later. Needed by input.",
      ]);
      expect(advise(old(bom("2025.06.00")), ":app", { theme: "1.8.0", input: "1.12.0", select: "1.11.0" }).requirements).toEqual([
        "Update the Compose BOM from 2025.06.00 to 2026.08.00 or later. Needed by input and select.",
        "Update Kotlin from 2.1.0 to 2.2.0 or later. Needed by input and select.",
        "Raise compileSdk in :app from 35 to 37 or later, because Compose 1.12.0 requires it: compileSdk = 37",
        "Update the Android Gradle Plugin from 8.6.0 to 9.1.0 or later, because Compose 1.12.0 requires it.",
      ]);
      expect(advise(old(foundation("1.7.8")), ":app", { theme: "1.8.0", button: "1.8.0" }).requirements).toEqual([
        "Update Compose from 1.7.8 to 1.8.0 or later. Every component needs it.",
      ]);
    });

    test("names the item that was asked for, not what it brings along", () => {
      const items = { theme: "1.8.0", modal: "1.11.0", dialog: "1.11.0" };
      expect(advise(old(foundation("1.8.3")), ":app", items, { dialog: ["theme", "modal"], modal: ["theme"] }).requirements[0]).toBe(
        "Update Compose from 1.8.3 to 1.11.0 or later. Needed by dialog.",
      );
    });

    test("names everything that was asked for, also when another item brings it along", () => {
      const items = { theme: "1.8.0", dialog: "1.11.0", "alert-dialog": "1.11.0" };
      const brings = { "alert-dialog": ["dialog"] };
      expect(advise(old(foundation("1.8.3")), ":app", items, brings, ["dialog", "alert-dialog"]).requirements[0]).toBe(
        "Update Compose from 1.8.3 to 1.11.0 or later. Needed by dialog and alert-dialog.",
      );
    });

    test("a KSP that belongs to the old Kotlin has to follow", () => {
      const withKsp = (ksp: string) => {
        const files = old(foundation("1.8.3"));
        return {
          ...files,
          "build.gradle.kts": `plugins { id("com.google.devtools.ksp") version "${ksp}" apply false }`,
        };
      };
      const items = { theme: "1.8.0", select: "1.11.0" };
      expect(advise(withKsp("2.1.0-1.0.29"), ":app", items).requirements).toEqual([
        "Update Compose from 1.8.3 to 1.11.0 or later. Needed by select.",
        "Update Kotlin from 2.1.0 to 2.2.0 or later. Needed by select.",
        "Update KSP from 2.1.0-1.0.29 together with Kotlin. Its version starts with the version of Kotlin that it is for.",
      ]);
      // From 2.3.0 on, KSP has a version of its own.
      expect(advise(withKsp("2.3.4"), ":app", items).requirements).toHaveLength(2);
      expect(advise(withKsp("2.1.0-1.0.29"), ":app", { theme: "1.8.0" }).requirements).toEqual([]);
    });

    test("a single icon needs what the icon component needs", () => {
      const items = { theme: "1.8.0", icon: "1.8.0", "icon/search": undefined };
      expect(advise(old(foundation("1.8.3")), ":app", items, { "icon/search": ["icon"] }).requirements).toEqual([]);
    });

    test("a newer Compose in the project brings its own compileSdk", () => {
      const files = old(foundation("1.13.1"), 36, "9.4.1", "2.5.0");
      expect(advise(files, ":app", { theme: "1.8.0" }).requirements).toEqual([
        "Raise compileSdk in :app from 36 to 37.1 or later, because Compose 1.13.0 requires it: compileSdk { version = release(37) { minorApiLevel = 1 } }",
      ]);
    });

    test("without Compose, suggests the newest that the rest of the project allows", () => {
      const suggested = (compileSdk: number, agp: string, kotlin: string) =>
        advise(old("", compileSdk, agp, kotlin), ":app", { theme: "1.8.0" }).snippet[1]?.match(/[\d.]+(?="\))/)?.[0];
      expect(suggested(36, "8.13.0", "2.3.0")).toBe("1.11.0");
      expect(suggested(37, "9.1.0", "2.3.0")).toBe("1.12.0");
      expect(suggested(36, "8.13.0", "2.1.0")).toBe("1.8.0");
      // Nothing fits, so this is the oldest that works. The rest is in the requirements.
      expect(suggested(34, "8.1.0", "2.0.0")).toBe("1.8.0");
    });
  });

  test("version order", () => {
    expect(compareVersions("1.13.0", "1.9.0")).toBeGreaterThan(0);
    expect(compareVersions("1.13.0-beta01", "1.13.0")).toBeLessThan(0);
    expect(compareVersions("2026.12.00", "2026.11.01")).toBeGreaterThan(0);
    expect(compareVersions("9.1", "9.1.0")).toBe(0);
  });
});

describe("commands in messages", () => {
  test("start the way the CLI was started", () => {
    const cwd = "/work/app";
    for (const [script, agent, expected] of [
      ["/work/a/.npm/_npx/0123/node_modules/.bin/kui", "npm/11.1.0 node/v24", "npx kui-kt@latest"],
      ["C:\\Users\\a\\AppData\\Local\\npm-cache\\_npx\\01\\node_modules\\kui-kt\\dist\\index.js", "npm/11", "npx kui-kt@latest"],
      ["/tmp/bunx-1000-kui-kt@latest/node_modules/.bin/kui", "bun/1.4.3", "bunx kui-kt@latest"],
      ["/work/a/.bun/install/cache/.bunx-1000/kui/node_modules/.bin/kui", "bun/1.5.0", "bunx kui-kt@latest"],
      ["/work/a/.cache/pnpm/dlx/abc/node_modules/.bin/kui", "pnpm/10", `pnpm dlx kui-kt@${version}`],
      ["/work/a/.cache/pnpm/dlx-123/node_modules/.bin/kui", "pnpm/9", `pnpm dlx kui-kt@${version}`],
      ["/tmp/xfs-1a2b/dlx-77/node_modules/kui-kt/dist/index.js", "yarn/4.5.0", `yarn dlx kui-kt@${version}`],
      ["/work/app/node_modules/.bin/kui", "npm/11", "npx kui"],
      ["/work/node_modules/.bin/kui", "pnpm/10", "pnpm exec kui"],
      ["/usr/lib/node_modules/kui-kt/dist/index.js", undefined, "kui"],
      ["/usr/local/bin/kui", undefined, "kui"],
    ] as const) {
      expect(detectRunner(script, { npm_config_user_agent: agent }, cwd, false), script).toBe(expected);
    }
  });

  test("quote arguments that need it", () => {
    expect(quote("app/src/main/java")).toBe("app/src/main/java");
    expect(quote("My App/src")).toBe('"My App/src"');
    expect(quote("D:\\kui\\registry")).toBe('"D:\\kui\\registry"');
  });
});

describe("registry metadata", () => {
  const registry = join(repoRoot, "registry");

  test("the newest Compose version is the one this repository builds with, and the others are in the matrix", async () => {
    const { index } = await openRegistry(registry, false);
    const listed = index.composeVersions!.map(({ version }) => version);
    const { versions } = parseCatalog(readFileSync(join(repoRoot, "gradle/libs.versions.toml"), "utf8"));
    expect(listed.at(-1)).toBe(versions.get("compose")!);
    const matrix = Bun.spawnSync(["bun", join(repoRoot, "tooling/compat/versions.ts")]).stdout.toString();
    expect(JSON.parse(matrix)).toEqual(listed.slice(0, -1));
  });

  test("every component has an example, and all its Kui names can be imported", async () => {
    const source = await openRegistry(registry, false);
    for (const { name } of source.index.items.filter(({ type }) => type === "registry:ui")) {
      const items = await resolveInstallOrder(source, [name]);
      const lines = usageExample(items.slice(-1), items.flatMap((entry) => entry.files.map((file) => file.content)));
      expect(lines.length, name).toBeGreaterThan(0);
      const code = lines.join("\n");
      for (const used of new Set(code.match(/\b(?:Local)?Kui\w+/g))) {
        expect(code, `${name}: ${used}`).toMatch(new RegExp(`^import dev\\.kui\\.[\\w.]+\\.${used}$`, "m"));
      }
    }
  });

  test("a function with a receiver is imported too", () => {
    const row = item("row", undefined, { example: ["KuiRow { KuiCell() }"] });
    const source = "package dev.kui.row\n\nfun KuiRow(content: RowScope.() -> Unit) {}\n\nfun RowScope.KuiCell() {}\n";
    expect(usageExample([row], [source]).slice(0, 2)).toEqual(["import dev.kui.row.KuiCell", "import dev.kui.row.KuiRow"]);
  });

  test("a second example does not bring a second theme", () => {
    const row = item("row", undefined, { example: ["KuiRow()"] });
    const source = "package dev.kui.row\n\nfun KuiRow() {}\n";
    expect(usageExample([row], [source], false)).toEqual(["import dev.kui.row.KuiRow", "", "KuiRow()"]);
  });

  test("bad versions and examples are refused before they are printed", () => {
    const index = { name: "x", version: "1", items: [] };
    expect(() => validateIndex({ ...index, compose: { version: "1.0", kotlin: "1.0" } }, "i")).toThrow("androidxVersion");
    const compose = { version: "1", kotlin: "1", androidxVersion: "1", androidxBom: "1", androidCompileSdk: "1", androidGradlePlugin: "1" };
    expect(validateIndex({ ...index, compose }, "i").compose).toEqual(compose);
    expect(() => validateIndex({ ...index, compose: { ...compose, version: "1; rm -rf" } }, "i")).toThrow("invalid");
    expect(validateIndex({ ...index, composeVersions: [compose] }, "i").composeVersions).toEqual([compose]);
    expect(() => validateIndex({ ...index, composeVersions: [{ ...compose, kotlin: "\u001b[2J" }] }, "i")).toThrow("kotlin");
    expect(() => validateItem(item("a", undefined, { minCompose: "1.8.0; x" }), "a", "i")).toThrow("minCompose");
    for (const example of ["text", [1], ["\u001b[2J"], Array(41).fill("a")]) {
      expect(() => validateItem(item("a", undefined, { example }), "a", "i")).toThrow("example");
    }
  });
});
