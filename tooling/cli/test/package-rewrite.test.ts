import { afterEach, beforeEach, describe, expect, test } from "bun:test";
import { existsSync, mkdtempSync, readFileSync, readdirSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { dirname, join, relative, sep } from "node:path";
import { readSourceRegistry } from "../src/registry";
import { createPackageMapping, rewritePackage, validatePackageName } from "../src/rewrite";
import { item, kui, makeProject, repoRoot, snapshot, sourceDir, writeArtifacts } from "./helpers";

type SourceItem = { name: string; registryDependencies: string[]; files: { path: string; target: string }[] };
const registryRoot = join(repoRoot, "registry");
const registryItems = (readSourceRegistry(registryRoot) as { items: SourceItem[] }).items;

const directories = { componentsDir: "ui/components", themeDir: "ui/theme" };
const mapping = createPackageMapping({ package: "com.example.app", ...directories });
const rewrite = (source: string, map = mapping) => rewritePackage(source, map, "Test.kt");

let temp: string;
beforeEach(() => {
  temp = mkdtempSync(join(tmpdir(), "kui-rewrite-"));
});
afterEach(() => rmSync(temp, { recursive: true, force: true }));

describe("rewritePackage", () => {
  test("rewrites package, imports, qualified names, KDoc, and aliases", () => {
    expect(
      rewrite(
        [
          "package dev.kui.components.card",
          "import dev.kui.theme.LocalKuiColors",
          "import dev.kui.theme.*",
          "import dev.kui.components.text.KuiText as T",
          "/** See [dev.kui.theme.KuiTheme]. */",
          "val c: dev.kui.theme.KuiColors = dev.kui.components.x.y(dev.kui.theme.z)",
          "package dev.kui.theme",
        ].join("\r\n"),
      ),
    ).toBe(
      [
        "package com.example.app.ui.components.card",
        "import com.example.app.ui.theme.LocalKuiColors",
        "import com.example.app.ui.theme.*",
        "import com.example.app.ui.components.text.KuiText as T",
        "/** See [com.example.app.ui.theme.KuiTheme]. */",
        "val c: com.example.app.ui.theme.KuiColors = com.example.app.ui.components.x.y(com.example.app.ui.theme.z)",
        "package com.example.app.ui.theme",
      ].join("\r\n"),
    );
  });

  test("leaves look-alikes alone", () => {
    const source = "org.dev.kui.theme mydev.kui.theme dev.kuia.theme dev.kuikit KuiTheme Kui";
    expect(rewrite(source)).toBe(source);
  });

  test("refuses references that have no destination", () => {
    for (const reference of ["dev.kui.Foo", "dev.kui.*", "dev.kui.themes.X", "dev.kui.componentsX", "dev.kui"]) {
      expect(() => rewrite(`package dev.kui.theme\nimport ${reference}\n`), reference).toThrow(/Test\.kt:2/);
    }
  });

  test("is a single pass, even when the user package contains dev.kui", () => {
    const own = createPackageMapping({ package: "dev.kui.demo", componentsDir: "c", themeDir: "." });
    expect(rewrite("dev.kui.components.a dev.kui.theme.B", own)).toBe("dev.kui.demo.c.a dev.kui.demo.B");
  });

  test("validates package names and directory segments", () => {
    for (const good of ["app", "com.example.app", "com.example_1.app", "com.example.data"]) {
      expect(() => validatePackageName(good)).not.toThrow();
    }
    for (const bad of ["", ".", "com.", ".com", "com..app", "com.1app", "com.my-app", "com.my app", "com.in.app", "com.`in`", "com._", "com/app", "com.app;x", "com.$1"]) {
      expect(() => validatePackageName(bad), bad).toThrow(/Invalid package/);
    }
    expect(() => createPackageMapping({ package: "app", ...directories, componentsDir: "ui-kit/c" })).toThrow(
      /"componentsDir".*"ui-kit" is not a valid Kotlin identifier/,
    );
    expect(() => createPackageMapping({ package: "app", ...directories, themeDir: "ui/object" })).toThrow(
      /"themeDir".*"object" is a Kotlin keyword/,
    );
  });
});

describe("every repository registry item", () => {
  for (const { name, files } of registryItems) {
    test(`${name}: no dev.kui reference is left and packages match directories`, () => {
      expect(files.length).toBeGreaterThan(0);
      for (const { path, target } of files) {
        const original = readFileSync(join(registryRoot, path), "utf8");
        const result = rewritePackage(original, mapping, target);
        expect(result).not.toMatch(/dev\s*\.\s*kui/);
        expect(result).toContain(`package com.example.app.${dirname(target).replaceAll("/", ".")}\n`);
        expect(result.split("\n").length).toBe(original.split("\n").length);
        expect(result.replaceAll("com.example.app.ui.", "dev.kui.")).toBe(original);
      }
    });
  }

  test("all of them install together through the CLI", async () => {
    // A build, because it makes the icons that the screens use.
    const registry = join(temp, "registry");
    expect(await Bun.spawn(["bun", join(repoRoot, "tooling/build-registry.ts"), "--out", registry], { stdout: "ignore" }).exited).toBe(0);
    const project = makeProject(join(temp, "p"), {
      package: "com.example.app",
      componentsDir: "design/widgets",
      themeDir: "design/tokens",
      screensDir: "design/pages",
    });
    const names = registryItems.map((entry) => entry.name);
    const result = await kui(["add", ...names, "--registry", registry], project);
    expect(result.stderr).toBe("");
    expect(result.exitCode).toBe(0);

    const installed = [sourceDir, sourceDir.replace("commonMain", "jvmMain")].flatMap((root) =>
      (readdirSync(join(project, root), { recursive: true }) as string[])
        .filter((file) => file.endsWith(".kt"))
        .map((file) => ({ root: join(project, root), file })),
    );
    const icons = new Set(registryItems.flatMap((entry) => entry.registryDependencies).filter((name) => name.startsWith("icon/")));
    expect(installed.length).toBe(registryItems.flatMap((entry) => entry.files).length + icons.size);
    for (const { root, file } of installed) {
      const text = readFileSync(join(root, file), "utf8");
      expect(text).not.toContain("dev.kui");
      expect(text).toContain(`package com.example.app.${relative(".", dirname(file)).split(sep).join(".")}\n`);
    }
  });
});

describe("kui with a package", () => {
  test("init --package writes the field, and rejects bad names without writing", async () => {
    const bad = await kui(["init", "--package", "com.my-app"], temp);
    expect(bad.exitCode).toBe(1);
    expect(bad.stderr).toContain("Invalid package");
    expect(existsSync(join(temp, "kui.json"))).toBe(false);

    expect((await kui(["init", "--package", "com.example.app"], temp)).exitCode).toBe(0);
    const config = JSON.parse(readFileSync(join(temp, "kui.json"), "utf8"));
    expect(config.package).toBe("com.example.app");
    expect(config.componentsDir).toBe("ui/components");
  });

  test("install, repeat, dry-run, and conflict all compare rewritten content", async () => {
    const project = makeProject(join(temp, "p"), { package: "com.example.app" });
    const before = snapshot(project);
    const dry = await kui(["add", "card", "--dry-run"], project);
    expect(dry.exitCode).toBe(0);
    expect(dry.stdout).toContain("dev.kui.components -> com.example.app.ui.components");
    expect(dry.stdout).toContain("dev.kui.theme -> com.example.app.ui.theme");
    expect(dry.stdout).toContain(`would write  ${sourceDir}/ui/components/card/KuiCard.kt`);
    expect(snapshot(project)).toEqual(before);

    expect((await kui(["add", "card"], project)).exitCode).toBe(0);
    const card = join(project, sourceDir, "ui/components/card/KuiCard.kt");
    const text = readFileSync(card, "utf8");
    expect(text).toContain("package com.example.app.ui.components.card\n");
    expect(text).toContain("import com.example.app.ui.theme.");

    const again = await kui(["add", "card"], project);
    expect(again.exitCode).toBe(0);
    expect(again.stdout).toContain("Done: 0 written");
    expect(again.stdout).toContain("0 conflict(s)");

    writeFileSync(card, `${text}// mine\n`);
    const conflict = await kui(["add", "card"], project);
    expect(conflict.exitCode).toBe(1);
    expect(conflict.stdout).toContain("1 conflict(s)");
    expect(readFileSync(card, "utf8")).toBe(`${text}// mine\n`);

    // The unrewritten source is different content too.
    writeFileSync(card, readFileSync(join(registryRoot, "components/card/files/KuiCard.kt")));
    expect((await kui(["add", "card"], project)).exitCode).toBe(1);
  });

  test("bad package or directory in kui.json, and unmappable sources, write nothing", async () => {
    const registry = writeArtifacts(join(temp, "r"), [
      item("a", { "ui/theme/Ok.kt": "package dev.kui.theme\n", "ui/components/a/A.kt": "import dev.kui.internal.X\n" }),
    ]);
    for (const [index, [config, message]] of (
      [
        [{ package: "com.in.app" }, /Kotlin keyword/],
        [{ package: "" }, /Invalid package/],
        [{ package: 1 }, /non-string "package"/],
        [{ package: "app", componentsDir: "my-ui" }, /"componentsDir".*not a valid Kotlin identifier/],
        [{ package: "app" }, /Cannot rewrite ui\/components\/a\/A\.kt:1/],
      ] as const
    ).entries()) {
      const project = makeProject(join(temp, `p${index}`), config);
      const before = snapshot(project);
      const result = await kui(["add", "a", "--registry", registry], project);
      expect(result.exitCode).toBe(1);
      expect(result.stderr).toMatch(message);
      expect(snapshot(project)).toEqual(before);
    }
    // Without a package the same directory name and sources are fine and untouched.
    const project = makeProject(join(temp, "plain"), { componentsDir: "my-ui" });
    expect((await kui(["add", "a", "--registry", registry], project)).exitCode).toBe(0);
    expect(readFileSync(join(project, sourceDir, "my-ui/a/A.kt"), "utf8")).toBe("import dev.kui.internal.X\n");
  });
});
