import { afterAll, beforeAll, describe, expect, setDefaultTimeout, test } from "bun:test";
import { existsSync, mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { dirname, join } from "node:path";
import { desktopSourceSet } from "../src/desktop";
import { readGradleProject } from "../src/gradle";
import { usageExample } from "../src/guide";
import { item, kui, repoRoot, snapshot, writeArtifacts } from "./helpers";

setDefaultTimeout(30_000);

/** A registry with a component for the desktop and one that it needs. `value` is what their files contain. */
function publish(directory: string, value = 1): string {
  const compose = ["org.jetbrains.compose.foundation:foundation", "org.jetbrains.compose.ui:ui"];
  const file = (name: string) => ({ [`ui/components/${name}/${name}.kt`]: `val ${name} = ${value}\n` });
  const window = item("window", file("window"), { sourceSet: "desktop", registryDependencies: ["text"], dependencies: compose });
  writeArtifacts(directory, [item("text", file("text"), { dependencies: compose }), window]);
  // Where the build puts it. The file next to the others is for an older CLI.
  mkdirSync(join(directory, "desktop"));
  writeFileSync(join(directory, "desktop/window.json"), JSON.stringify(window));
  writeFileSync(join(directory, "window.json"), JSON.stringify({ ...window, dependencies: ["This needs a newer CLI."], files: [] }));
  return directory;
}

let temp: string;
let registry: string;
let newer: string;
beforeAll(() => {
  temp = mkdtempSync(join(tmpdir(), "kui-desktop-"));
  registry = publish(join(temp, "registry"));
  newer = publish(join(temp, "newer"), 2);
});
afterAll(() => rmSync(temp, { recursive: true, force: true }));

let count = 0;
function project(files: Record<string, string>): string {
  const root = join(temp, `project-${(count += 1)}`);
  for (const [path, content] of Object.entries(files)) {
    mkdirSync(dirname(join(root, path)), { recursive: true });
    writeFileSync(join(root, path), content);
  }
  return root;
}

const shared = (targets: string, more = "", compose = "1.13.0") => ({
  "settings.gradle.kts": `include(":shared")`,
  "shared/build.gradle.kts": `plugins {
    kotlin("multiplatform") version "2.5.0"
    id("org.jetbrains.kotlin.plugin.compose") version "2.5.0"
    id("org.jetbrains.compose") version "${compose}"
}
kotlin {
    jvmToolchain(17)
    ${targets}
}
${more}`,
  "shared/src/commonMain/kotlin/org/example/App.kt": "package org.example\n",
});
const add = (root: string, ...options: string[]) => kui(["add", "window", "--registry", registry, ...options], root);

describe("a component for the desktop", () => {
  test("has an example of its own next to those of other components", () => {
    const window = item("window", undefined, { sourceSet: "desktop", example: ["KuiWindow {", "}"] });
    const others = ["a", "b"].map((name) => item(name, undefined, { example: [`${name}()`] }));
    expect(usageExample([others[0], window, others[1]], [])).toEqual([
      "import androidx.compose.foundation.layout.Column",
      "",
      "KuiTheme {",
      "    KuiWindow {",
      "    }",
      "}",
      "",
      "KuiTheme {",
      "    Column {",
      "        a()",
      "        b()",
      "    }",
      "}",
    ]);
  });

  for (const [target, sourceSet] of [["jvm()", "jvmMain"], ['jvm("desktop")', "desktopMain"], ["jvm { }", "jvmMain"]]) {
    test(`goes into ${sourceSet} of a project with ${target}, and what it needs into commonMain`, async () => {
      const root = project(shared(target));
      const { exitCode, stdout } = await add(root);
      expect(exitCode).toBe(0);
      expect(existsSync(join(root, `shared/src/${sourceSet}/kotlin/org/example/ui/components/window/window.kt`))).toBe(true);
      expect(existsSync(join(root, "shared/src/commonMain/kotlin/org/example/ui/components/text/text.kt"))).toBe(true);
      expect(existsSync(join(root, "shared/src/commonMain/kotlin/org/example/ui/components/window"))).toBe(false);
      expect(stdout).toContain(`Into shared/src/${sourceSet}/kotlin/org/example:\n  write     ui/components/window/window.kt`);
      expect(stdout).toContain("Into shared/src/commonMain/kotlin/org/example:\n  write     ui/components/text/text.kt");
      // Again, with the kui.json that is there now.
      expect((await add(root)).stdout).toContain("0 written, 2 identical");
    });
  }

  test("rewrites dev.kui for other components and dev.kui.ui for the window", async () => {
    const directory = join(temp, "dev-kui");
    const text = item("text", {
      "ui/components/text/KuiText.kt": "package dev.kui.components.text\n\nval KuiText = 1\n",
    });
    const window = item(
      "window",
      {
        "ui/components/window/KuiWindow.kt":
          "package dev.kui.components.window\n\nimport dev.kui.components.text.KuiText\n\nval KuiWindow = KuiText\n",
      },
      { sourceSet: "desktop", registryDependencies: ["text"] },
    );
    writeArtifacts(directory, [text, window]);
    mkdirSync(join(directory, "desktop"));
    writeFileSync(join(directory, "desktop/window.json"), JSON.stringify(window));
    const root = project({
      ...shared('jvm("desktop")'),
      "kui.json": JSON.stringify({
        style: "neutral",
        package: "dev.kui",
        sourceDir: "shared/src/commonMain/kotlin",
        componentsDir: "ui/components",
        themeDir: "ui/theme",
      }),
    });
    const { exitCode, stderr } = await kui(["add", "window", "--registry", directory], root);
    expect(stderr).toBe("");
    expect(exitCode).toBe(0);
    const source = (path: string) => readFileSync(join(root, path), "utf8");
    expect(source("shared/src/desktopMain/kotlin/ui/components/window/KuiWindow.kt")).toBe(
      "package dev.kui.ui.components.window\n\nimport dev.kui.ui.components.text.KuiText\n\nval KuiWindow = KuiText\n",
    );
    expect(source("shared/src/commonMain/kotlin/ui/components/text/KuiText.kt")).toContain(
      "package dev.kui.ui.components.text\n",
    );
  });

  for (const compose of ["1.12.0", "1.13.0"]) {
    test(`goes next to everything else in a desktop project with Compose ${compose}, and leaves Material out`, async () => {
      const root = project({
        "settings.gradle.kts": "",
        "build.gradle.kts": `plugins {
    kotlin("jvm") version "2.5.0"
    id("org.jetbrains.kotlin.plugin.compose") version "2.5.0"
    id("org.jetbrains.compose") version "${compose}"
}
compose.desktop { application { mainClass = "org.example.MainKt" } }`,
        "src/main/kotlin/org/example/Main.kt": "package org.example\n",
      });
      const { exitCode, stdout } = await add(root);
      expect(exitCode).toBe(0);
      expect(existsSync(join(root, "src/main/kotlin/org/example/ui/components/window/window.kt"))).toBe(true);
      expect(stdout).toContain(
        compose === "1.13.0"
          ? `  dependencies {
      implementation("org.jetbrains.compose.foundation:foundation:1.13.0")
  }
`
          : `  dependencies {
      // Compose brings Material along. Nothing here uses it.
      implementation(compose.desktop.currentOs) {
          exclude(group = "org.jetbrains.compose.material")
      }
  }
`,
      );
    });
  }

  test("asks for the desktop part of an older Compose where the project has none", async () => {
    const { stdout } = await add(project(shared('jvm("desktop")', "", "1.12.0")));
    expect(stdout).toContain(`          named("desktopMain") { dependencies {
              // Compose brings Material along. Nothing here uses it.
              implementation(compose.desktop.currentOs) {
                  exclude(group = "org.jetbrains.compose.material")
              }
          } }
`);
    const app = { "app/build.gradle.kts": 'plugins { kotlin("jvm") }\ndependencies { implementation(compose.desktop.currentOs) }' };
    const files = { ...shared("jvm()", "", "1.12.0"), ...app, "settings.gradle.kts": `include(":shared", ":app")` };
    expect((await add(project(files))).stdout).not.toContain("currentOs");
  });

  test("is refused, with the reason, where there is no desktop", async () => {
    const android = project({
      "settings.gradle.kts": `include(":app")`,
      "app/build.gradle.kts": `plugins { id("com.android.application"); id("org.jetbrains.kotlin.plugin.compose") }\nandroid { namespace = "org.example" }`,
      "app/src/main/AndroidManifest.xml": "<manifest/>",
      "app/src/main/java/org/example/MainActivity.kt": "package org.example\n",
    });
    const phones = project(shared("iosArm64()\n    androidTarget()"));
    for (const [root, reason] of [
      [android, "window is only for desktop apps, and the module :app is Android only. Nothing was written."],
      [phones, "window is only for desktop apps, and the module :shared has no desktop target. Nothing was written.\nAdd jvm()"],
    ]) {
      const before = snapshot(root);
      const { exitCode, stderr } = await add(root);
      expect(exitCode).toBe(1);
      expect(stderr).toContain(reason);
      expect(snapshot(root)).toEqual(before);
    }
  });

  test("is updated where it is", async () => {
    const root = project(shared('jvm("desktop")'));
    await add(root);
    const from = ["--registry", newer];
    expect((await kui(["diff", ...from], root)).stdout).toMatch(/text.*\n.*window/);
    const { exitCode, stdout } = await kui(["update", "--yes", ...from], root);
    expect(exitCode).toBe(0);
    expect(stdout).toContain("In shared/src/commonMain/kotlin/org/example:\n  update    ui/components/text/text.kt\n");
    expect(stdout).toContain("In shared/src/desktopMain/kotlin/org/example:\n  update    ui/components/window/window.kt\n");
    const window = "kotlin/org/example/ui/components/window";
    expect(readFileSync(join(root, `shared/src/desktopMain/${window}/window.kt`), "utf8")).toBe("val window = 2\n");
    expect(existsSync(join(root, `shared/src/commonMain/${window}`))).toBe(false);
    expect((await kui(["update", ...from], root)).stdout).toContain("Everything is up to date.");
  });

  test("does not get in the way of an update where there is no desktop", async () => {
    const root = project(shared("iosArm64()"));
    expect((await kui(["add", "text", "--registry", registry], root)).exitCode).toBe(0);
    const { exitCode, stdout } = await kui(["update", "--yes", "--registry", newer], root);
    expect(exitCode).toBe(0);
    expect(stdout).toContain("1 updated");
    expect((await kui(["update", "window", "--registry", newer], root)).stderr).toContain("window is not installed here.");
  });

  test("the target can be in a convention plugin", () => {
    const files = { ...shared(""), "shared/src/desktopMain/kotlin/Main.kt": "" };
    const module = readGradleProject(project(files))!.modules.find(({ path }) => path === ":shared")!;
    expect(desktopSourceSet(module)).toBe("desktopMain");
  });

  test("the build has it in a directory of its own, and tells an older CLI to update", async () => {
    const out = join(temp, "built");
    const build = Bun.spawn(["bun", join(repoRoot, "tooling/build-registry.ts"), "--out", out], { stdout: "ignore" });
    expect(await build.exited).toBe(0);
    const read = (path: string) => JSON.parse(readFileSync(join(out, path), "utf8"));
    expect(read("desktop/window.json")).toMatchObject({ name: "window", sourceSet: "desktop" });
    expect(read("window.json")).toMatchObject({ files: [], dependencies: ["This needs a newer CLI. Run: npx kui-kt@latest add window"] });
    expect(read("index.json").items.find(({ name }: { name: string }) => name === "window").sourceSet).toBe("desktop");
  });
});
