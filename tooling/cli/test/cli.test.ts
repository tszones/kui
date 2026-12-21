import { afterEach, beforeEach, describe, expect, test } from "bun:test";
import {
  existsSync,
  mkdtempSync,
  readFileSync,
  rmSync,
  writeFileSync,
} from "node:fs";
import { tmpdir } from "node:os";
import { join, resolve } from "node:path";

const cliPath = resolve(import.meta.dir, "../src/index.ts");
const registryRoot = resolve(import.meta.dir, "../../../registry");

let workdir: string;

beforeEach(() => {
  workdir = mkdtempSync(join(tmpdir(), "kui-cli-test-"));
});

afterEach(() => {
  rmSync(workdir, { recursive: true, force: true });
});

function run(args: string[], cwd = workdir) {
  const result = Bun.spawnSync(["bun", cliPath, ...args], {
    cwd,
    stdout: "pipe",
    stderr: "pipe",
  });
  return {
    exitCode: result.exitCode,
    stdout: result.stdout.toString(),
    stderr: result.stderr.toString(),
  };
}

function readConfig() {
  return JSON.parse(readFileSync(join(workdir, "kui.json"), "utf8")) as Record<string, string>;
}

const themeFiles = [
  "composeApp/src/commonMain/kotlin/ui/theme/KuiColors.kt",
  "composeApp/src/commonMain/kotlin/ui/theme/KuiRadius.kt",
  "composeApp/src/commonMain/kotlin/ui/theme/KuiSpacing.kt",
  "composeApp/src/commonMain/kotlin/ui/theme/KuiMotion.kt",
  "composeApp/src/commonMain/kotlin/ui/theme/KuiTheme.kt",
];

const buttonFiles = [
  "composeApp/src/commonMain/kotlin/ui/components/button/KuiButton.kt",
  "composeApp/src/commonMain/kotlin/ui/components/button/KuiButtonVariant.kt",
  "composeApp/src/commonMain/kotlin/ui/components/button/KuiButtonSize.kt",
];

describe("kui init", () => {
  test("writes kui.json with the Neutral multiplatform defaults", () => {
    const result = run(["init"]);

    expect(result.exitCode).toBe(0);
    expect(readConfig()).toEqual({
      style: "neutral",
      platform: "multiplatform",
      sourceDir: "composeApp/src/commonMain/kotlin",
      componentsDir: "ui/components",
      themeDir: "ui/theme",
    });
  });

  test("does not overwrite an existing kui.json", () => {
    run(["init"]);
    const custom = `${JSON.stringify({ ...readConfig(), sourceDir: "custom/src" }, null, 2)}\n`;
    writeFileSync(join(workdir, "kui.json"), custom);

    const result = run(["init"]);

    expect(result.exitCode).not.toBe(0);
    expect(result.stderr).toContain("already exists");
    expect(readFileSync(join(workdir, "kui.json"), "utf8")).toBe(custom);
  });
});

describe("kui add", () => {
  test("fails without kui.json and points at kui init", () => {
    const result = run(["add", "button"]);

    expect(result.exitCode).not.toBe(0);
    expect(result.stderr).toContain("kui.json");
    expect(result.stderr).toContain("kui init");
  });

  test("fails for an unknown item", () => {
    run(["init"]);
    const result = run(["add", "dialog"]);

    expect(result.exitCode).not.toBe(0);
    expect(result.stderr).toContain('No registry item named "dialog"');
  });

  test("installs theme before button and copies registry contents", () => {
    run(["init"]);

    const result = run(["add", "button"]);

    expect(result.exitCode).toBe(0);
    expect(result.stdout).toContain("Installing button (theme -> button)");
    expect(result.stdout.indexOf("ui/theme/KuiColors.kt")).toBeLessThan(
      result.stdout.indexOf("ui/components/button/KuiButton.kt"),
    );

    for (const file of [...themeFiles, ...buttonFiles]) {
      expect(existsSync(join(workdir, file))).toBe(true);
    }

    const expectedTheme = readFileSync(join(registryRoot, "theme/files/KuiTheme.kt"), "utf8");
    expect(readFileSync(join(workdir, themeFiles[4]), "utf8")).toBe(expectedTheme);
    const expectedButton = readFileSync(
      join(registryRoot, "components/button/files/KuiButton.kt"),
      "utf8",
    );
    expect(readFileSync(join(workdir, buttonFiles[0]), "utf8")).toBe(expectedButton);
  });

  test("honors custom directories from kui.json", () => {
    writeFileSync(
      join(workdir, "kui.json"),
      JSON.stringify({
        style: "neutral",
        platform: "multiplatform",
        sourceDir: "src/commonMain/kotlin",
        componentsDir: "design/components",
        themeDir: "design/theme",
      }),
    );

    const result = run(["add", "button"]);

    expect(result.exitCode).toBe(0);
    expect(existsSync(join(workdir, "src/commonMain/kotlin/design/theme/KuiTheme.kt"))).toBe(true);
    expect(
      existsSync(join(workdir, "src/commonMain/kotlin/design/components/button/KuiButton.kt")),
    ).toBe(true);
  });

  test("is idempotent on a second run", () => {
    run(["init"]);
    run(["add", "button"]);

    const result = run(["add", "button"]);

    expect(result.exitCode).toBe(0);
    expect(result.stdout).toContain("0 written, 8 identical, 0 conflict(s)");
  });

  test("does not overwrite a modified file and reports the conflict", () => {
    run(["init"]);
    run(["add", "button"]);
    const target = join(workdir, buttonFiles[0]);
    const edited = `${readFileSync(target, "utf8")}\n// local edit`;
    writeFileSync(target, edited);

    const result = run(["add", "button"]);

    expect(result.exitCode).not.toBe(0);
    expect(result.stdout).toContain("conflict");
    expect(result.stdout).toContain("ui/components/button/KuiButton.kt");
    expect(result.stderr).toContain("not overwritten");
    expect(readFileSync(target, "utf8")).toBe(edited);
  });

  test("dry-run prints the plan without touching disk", () => {
    run(["init"]);

    const result = run(["add", "button", "--dry-run"]);

    expect(result.exitCode).toBe(0);
    expect(result.stdout).toContain("Dry run");
    expect(result.stdout).toContain("would write");
    expect(result.stdout).toContain("No files changed");
    expect(existsSync(join(workdir, "composeApp"))).toBe(false);
  });

  test("dry-run reports conflicts and exits non-zero", () => {
    run(["init"]);
    run(["add", "button"]);
    const target = join(workdir, buttonFiles[0]);
    const edited = `${readFileSync(target, "utf8")}\n// local edit`;
    writeFileSync(target, edited);

    const result = run(["add", "button", "--dry-run"]);

    expect(result.exitCode).not.toBe(0);
    expect(result.stdout).toContain("conflict");
    expect(result.stdout).toContain("No files changed");
    expect(readFileSync(target, "utf8")).toBe(edited);
  });
});

describe("kui list", () => {
  test("lists theme and button", () => {
    const result = run(["list"]);

    expect(result.exitCode).toBe(0);
    expect(result.stdout).toContain("theme");
    expect(result.stdout).toContain("button");
  });
});
