import { afterAll, beforeAll, describe, expect, setDefaultTimeout, test } from "bun:test";
import { existsSync, mkdirSync, mkdtempSync, readdirSync, readFileSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { buildIcons } from "../../icons/build";
import { usageExample } from "../src/guide";
import { isScreen, loadHistory, openRegistry, type RegistryItem, readSourceRegistry, validateItem } from "../src/registry";
import { restorePackage, rewritePackage, createPackageMapping } from "../src/rewrite";
import { quote } from "../src/runner";
import { item, kui, makeProject, repoRoot, snapshot, sourceDir } from "./helpers";

setDefaultTimeout(30_000);

let temp: string;
let first: string;
let second: string;
let count = 0;

const screenFile = (value: number) =>
  `package dev.kui.screens.login01\n\nimport dev.kui.components.button.KuiButton\nimport dev.kui.theme.KuiTheme\n\nval title = "Welcome"\n\nval lines = listOf(\n    "one",\n    "two",\n    "three",\n)\n\nval version = ${value}\n`;

/** Commits a button and a screen that uses it, and builds the registry as the site does. */
async function build(name: string, button: number, screen: number): Promise<string> {
  const source = join(temp, "source/registry");
  const write = (path: string, content: string) => {
    mkdirSync(join(source, path, ".."), { recursive: true });
    writeFileSync(join(source, path), content);
  };
  const entry = (one: ReturnType<typeof item>, path: string) => ({ ...one, files: one.files && (one.files as { target: string }[]).map(({ target }) => ({ path, target })) });
  write("registry.json", JSON.stringify({ name: "fixture", version: "1" }));
  write("components/button/item.json", JSON.stringify(entry(item("button", { "ui/components/button/KuiButton.kt": "" }), "components/button/files/KuiButton.kt")));
  write("components/button/files/KuiButton.kt", `package dev.kui.components.button\n\nval button = ${button}\n`);
  const login = item("login-01", { "ui/screens/login01/LoginScreen.kt": "" }, { type: "registry:screen", registryDependencies: ["button"], example: ["LoginScreen()"] });
  write("screens/login-01/item.json", JSON.stringify(entry(login, "screens/login-01/files/LoginScreen.kt")));
  write("screens/login-01/files/LoginScreen.kt", screenFile(screen));
  const options = ["user.name=t", "user.email=t@example.com", "commit.gpgsign=false", "core.autocrlf=false", "maintenance.auto=false"].flatMap((option) => ["-c", option]);
  for (const args of [["init", "-q"], ["add", "-A"], ["commit", "-q", "-m", `feat: ${name}`]]) {
    expect((await run(["git", ...options, "-C", join(temp, "source"), ...args])).exitCode).toBe(0);
  }
  const out = join(temp, name);
  const { exitCode, stderr } = await run(["bun", join(repoRoot, "tooling/build-registry.ts"), "--source", source, "--out", out]);
  expect(stderr).toBe("");
  expect(exitCode).toBe(0);
  return out;
}

async function run(command: string[]) {
  const process = Bun.spawn(command, { stdout: "pipe", stderr: "pipe" });
  const [stdout, stderr, exitCode] = await Promise.all([new Response(process.stdout).text(), new Response(process.stderr).text(), process.exited]);
  return { stdout, stderr, exitCode };
}

const project = (config: Record<string, unknown> = {}) => makeProject(join(temp, `project-${(count += 1)}`), { package: "com.example.app", ...config });
const read = (root: string, path: string) => readFileSync(join(root, sourceDir, path), "utf8");

beforeAll(async () => {
  temp = mkdtempSync(join(tmpdir(), "kui-screens-"));
  mkdirSync(join(temp, "source"));
  first = await build("first", 1, 1);
  second = await build("second", 2, 2);
});
afterAll(() => rmSync(temp, { recursive: true, force: true }));

describe("a screen", () => {
  test("goes into ui/screens with everything it needs, in the package of the project", async () => {
    const root = project();
    const { exitCode, stdout } = await kui(["add", "login-01", "--registry", first], root);
    expect(exitCode).toBe(0);
    expect(stdout).toContain("write     ui/screens/login01/LoginScreen.kt");
    expect(read(root, "ui/screens/login01/LoginScreen.kt")).toStartWith("package com.example.app.ui.screens.login01\n\nimport com.example.app.ui.components.button.KuiButton\nimport com.example.app.ui.theme.KuiTheme\n");
    expect(existsSync(join(root, sourceDir, "ui/components/button/KuiButton.kt"))).toBe(true);
  });

  test("goes where kui.json says", async () => {
    const root = project({ screensDir: "features" });
    const dry = await kui(["add", "login-01", "--dry-run", "--registry", first], root);
    expect(dry.stdout).toContain("Package: dev.kui.screens -> com.example.app.features");
    expect((await kui(["add", "login-01", "--registry", first], root)).exitCode).toBe(0);
    expect(read(root, "features/login01/LoginScreen.kt")).toStartWith("package com.example.app.features.login01\n");
  });

  test("cannot go outside the project", async () => {
    for (const [screensDir, reason] of [["../elsewhere", '".." is not allowed'], ["/etc", "must be relative"], ["", "not a non-empty string"], ["a\\b", 'use "/"'], [3, "not a non-empty string"]]) {
      const root = project({ screensDir });
      const before = snapshot(root);
      const { exitCode, stderr } = await kui(["add", "login-01", "--registry", first], root);
      expect(exitCode).toBe(1);
      expect(stderr).toContain(reason as string);
      expect(snapshot(root)).toEqual(before);
    }
  });

  test("has its files in ui/screens, and nothing else has", () => {
    const load = (type: string, target: string) => () => validateItem(item("one", { [target]: "" }, { type }), "one", "one.json");
    expect(load("registry:screen", "ui/screens/one/One.kt")).not.toThrow();
    expect(load("registry:screen", "ui/components/button/KuiButton.kt")).toThrow("only a screen can have files in ui/screens/");
    expect(load("registry:ui", "ui/screens/one/One.kt")).toThrow("only a screen can have files in ui/screens/");
    expect(load("registry:screen", "ui/screens/../one.kt")).toThrow("Refusing unsafe registry target");
    expect(load("registry:screen", "ui/screens/one/build.gradle.kts")).toThrow("only .kt files");
  });

  test("changes its package there and back", () => {
    const mapping = createPackageMapping({ package: "com.example.app", componentsDir: "ui/components", themeDir: "ui/theme" });
    const rewritten = rewritePackage(screenFile(1), mapping, "LoginScreen.kt");
    expect(rewritten).not.toContain("dev.kui");
    expect(restorePackage(rewritten, mapping)).toBe(screenFile(1));
  });

  test("stays as it is in an update of everything, and is updated by name with the changes of the user", async () => {
    const root = project();
    await kui(["add", "login-01", "--registry", first], root);
    const path = join(root, sourceDir, "ui/screens/login01/LoginScreen.kt");
    writeFileSync(path, readFileSync(path, "utf8").replace("Welcome", "Good morning"));

    expect((await kui(["diff", "--registry", second], root)).stdout).toMatch(/login-01 +update available, changed by you/);
    const everything = await kui(["update", "--yes", "--registry", second], root);
    expect(everything.exitCode).toBe(0);
    expect(everything.stdout).toContain("There is a new version of login-01. A screen is yours to change, so it is only updated when you name it:");
    expect(everything.stdout).toContain(`update login-01 --registry ${quote(second)}`);
    expect(read(root, "ui/components/button/KuiButton.kt")).toContain("button = 2");
    expect(readFileSync(path, "utf8")).toContain("version = 1");

    // The version it was made from is in the second registry, as it would be on the site.
    const history = JSON.parse(readFileSync(join(second, "history/screens.json"), "utf8"));
    expect(Object.keys(history.items)).toEqual(["login-01"]);
    expect((await kui(["update", "login-01", "--yes", "--registry", second], root)).exitCode).toBe(0);
    expect(readFileSync(path, "utf8")).toContain("version = 2");
    expect(readFileSync(path, "utf8")).toContain("Good morning");
    const again = await kui(["update", "--yes", "--registry", second], root);
    expect(again.stdout).not.toContain("There is a new version");
  });
});

describe("the CLI before screens", () => {
  /** What it did with every target of the index and of the history. */
  const known = /^ui\/(theme|components)\//;

  test("finds no target that it would refuse", () => {
    const index = JSON.parse(readFileSync(join(second, "index.json"), "utf8"));
    const targets = index.items.flatMap(({ files }: { files: { target: string }[] }) => files.map(({ target }) => target));
    const history = JSON.parse(readFileSync(join(second, "history/index.json"), "utf8"));
    targets.push(...Object.values(history.items).flatMap((files) => Object.keys(files as object)));
    expect(targets.length).toBeGreaterThan(0);
    for (const target of targets) expect(target).toMatch(known);
  });

  test("is told to get a newer one", () => {
    const old = JSON.parse(readFileSync(join(second, "login-01.json"), "utf8"));
    expect(old.files).toEqual([]);
    expect(old.dependencies).toEqual(["This needs a newer CLI. Run: npx kui-kt@latest add login-01"]);
  });

  test("and this one still lists the screen with its files", async () => {
    const source = await openRegistry(second, false);
    expect(source.index.items.find(({ name }) => name === "login-01")!.files[0]!.target).toBe("ui/screens/login01/LoginScreen.kt");
    expect([...(await loadHistory(source))!.keys()].sort()).toEqual(["button", "login-01"]);
  });
});

describe("the screens of this repository", () => {
  const root = join(repoRoot, "registry");
  const { items } = readSourceRegistry(root) as { items: RegistryItem[] };
  const screens = items.filter(isScreen);
  const icons = new Map(buildIcons().icons.map(({ property, name }) => [property, `icon/${name}`]));
  const contents = (item: RegistryItem) => item.files.map(({ path }) => readFileSync(join(root, path), "utf8"));

  test("have a name for the package and the preview", () => {
    expect(screens.length).toBeGreaterThan(0);
    for (const { name, files } of screens) {
      const directory = name.replaceAll("-", "");
      expect(files.map(({ target }) => target)).toEqual(readdirSync(join(repoRoot, "examples/src/commonMain/kotlin/dev/kui/screens", directory)).sort().map((file) => `ui/screens/${directory}/${file}`));
      const preview = name.replace(/(?:^|-)(\w)/g, (_, letter: string) => letter.toUpperCase());
      expect(existsSync(join(repoRoot, `examples/src/commonMain/kotlin/dev/kui/previews/${preview}.kt`)), name).toBe(true);
    }
  });

  test("list exactly the components and icons that they import", () => {
    const byDirectory = new Map(items.filter(({ type }) => type === "registry:ui").map(({ name }) => [name.replaceAll("-", ""), name]));
    for (const screen of screens) {
      const needed = new Set(["theme"]);
      for (const [, directory, name] of contents(screen).join("\n").matchAll(/^import dev\.kui\.components\.(\w+)\.(\w+)$/gm)) {
        needed.add((directory === "icon" && icons.get(name!)) || byDirectory.get(directory!)!);
      }
      expect([...screen.registryDependencies].sort(), screen.name).toEqual([...needed].sort());
    }
  });

  test("have an example with every import it needs", () => {
    for (const screen of screens) {
      const code = usageExample([screen], contents(screen)).join("\n");
      const directory = screen.name.replaceAll("-", "");
      for (const name of new Set(screen.example!.join("\n").match(/\b(?:[A-Z]\w+(?:Screen|State|Account)|after|loaded)\b/g))) {
        expect(code).toContain(`import dev.kui.screens.${directory}.${name}\n`);
      }
    }
  });
});
