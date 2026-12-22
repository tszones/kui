import { createHash } from "node:crypto";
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
  "composeApp/src/commonMain/kotlin/ui/theme/KuiLongPress.kt",
  "composeApp/src/commonMain/kotlin/ui/theme/KuiMotion.kt",
  "composeApp/src/commonMain/kotlin/ui/theme/KuiTypography.kt",
  "composeApp/src/commonMain/kotlin/ui/theme/KuiTheme.kt",
  "composeApp/src/commonMain/kotlin/ui/theme/KuiThemeDefaults.kt",
];

const textFiles = [
  "composeApp/src/commonMain/kotlin/ui/components/text/KuiText.kt",
  "composeApp/src/commonMain/kotlin/ui/components/text/KuiTextVariant.kt",
];

const surfaceFiles = [
  "composeApp/src/commonMain/kotlin/ui/components/surface/KuiSurface.kt",
];

const cardFiles = [
  "composeApp/src/commonMain/kotlin/ui/components/card/KuiCard.kt",
];

const iconButtonFiles = [
  "composeApp/src/commonMain/kotlin/ui/components/iconbutton/KuiIconButton.kt",
  "composeApp/src/commonMain/kotlin/ui/components/iconbutton/KuiIconButtonSize.kt",
  "composeApp/src/commonMain/kotlin/ui/components/iconbutton/KuiIconButtonVariant.kt",
];

const badgeFiles = [
  "composeApp/src/commonMain/kotlin/ui/components/badge/KuiBadge.kt",
  "composeApp/src/commonMain/kotlin/ui/components/badge/KuiBadgeVariant.kt",
];

const separatorFiles = [
  "composeApp/src/commonMain/kotlin/ui/components/separator/KuiSeparator.kt",
  "composeApp/src/commonMain/kotlin/ui/components/separator/KuiSeparatorOrientation.kt",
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
    const result = run(["add", "no-such-item"]);

    expect(result.exitCode).not.toBe(0);
    expect(result.stderr).toContain('No registry item named "no-such-item"');
  });

  test("installs theme before button and copies registry contents", () => {
    run(["init"]);

    const result = run(["add", "button"]);

    expect(result.exitCode).toBe(0);
    expect(result.stdout).toContain("Installing button (theme -> spinner -> button)");
    expect(result.stdout.indexOf("ui/theme/KuiColors.kt")).toBeLessThan(
      result.stdout.indexOf("ui/components/button/KuiButton.kt"),
    );

    for (const file of [...themeFiles, ...buttonFiles]) {
      expect(existsSync(join(workdir, file))).toBe(true);
    }

    const expectedTheme = readFileSync(join(registryRoot, "theme/files/KuiTheme.kt"), "utf8");
    expect(readFileSync(join(workdir, themeFiles[6]), "utf8")).toBe(expectedTheme);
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
    expect(result.stdout).toContain("0 written, 15 identical, 0 conflict(s)");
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

  test("a component you edited stays as it is when another one needs it", () => {
    run(["init"]);
    run(["add", "text"]);
    const target = join(workdir, "composeApp/src/commonMain/kotlin/ui/components/text/KuiText.kt");
    const edited = `${readFileSync(target, "utf8")}\n// local edit`;
    writeFileSync(target, edited);

    const plan = run(["add", "label", "--dry-run"]);
    expect(plan.exitCode).toBe(0);
    expect(plan.stdout).toMatch(/keep {9}\S+KuiText\.kt {2}\[text\] \(changed by you, no newer version\)/);

    const result = run(["add", "label"]);
    expect(result.stderr).not.toContain("Conflict");
    expect(result.exitCode).toBe(0);
    expect(result.stdout).toContain("KuiText.kt (changed by you, no newer version)");
    expect(result.stdout).toContain("1 kept, 0 conflict(s)");
    expect(readFileSync(target, "utf8")).toBe(edited);

    // An unfinished merge, and an edit of a version that is no longer the newest, still need attention.
    writeFileSync(target, `<<<<<<< yours\n=======\n>>>>>>> update from Kui\n${edited}`);
    expect(run(["add", "label"]).exitCode).toBe(1);
    writeFileSync(target, edited);
    const record = join(workdir, ".kui/text.json");
    writeFileSync(record, readFileSync(record, "utf8").replace(/("[^"]*KuiText\.kt": ")[0-9a-f]{64}/, `$1${"0".repeat(64)}`));
    expect(run(["add", "label"]).exitCode).toBe(1);
  });

  test("a file that is only older is not called a conflict", () => {
    run(["init"]);
    run(["add", "text"]);
    const target = join(workdir, "composeApp/src/commonMain/kotlin/ui/components/text/KuiText.kt");
    const older = readFileSync(target, "utf8").replace("@Composable", "// As it once was.\n@Composable");
    writeFileSync(target, older);
    const record = join(workdir, ".kui/text.json");
    const sha256 = createHash("sha256").update(older).digest("hex");
    writeFileSync(record, readFileSync(record, "utf8").replace(/("[^"]*KuiText\.kt": ")[0-9a-f]{64}/, `$1${sha256}`));

    const result = run(["add", "label"]);
    expect(result.exitCode).toBe(1);
    expect(result.stdout).toContain("KuiText.kt (there is a newer version; left unchanged)");
    expect(result.stdout).toContain("1 older, 0 conflict(s)");
    expect(result.stderr).toContain("A file you already have has a newer version, which label may need. To get it:\n");
    expect(result.stderr).toMatch(/update text( |$)/m);
    expect(result.stderr).not.toContain("Conflict");
    expect(readFileSync(target, "utf8")).toBe(older);
  });

  test("a file that only has other line endings is not a conflict", () => {
    run(["init"]);
    run(["add", "button"]);
    const target = join(workdir, buttonFiles[0]);
    const crlf = readFileSync(target, "utf8").replaceAll("\n", "\r\n");
    writeFileSync(target, crlf);

    const result = run(["add", "button"]);

    expect(result.exitCode).toBe(0);
    expect(result.stdout).toContain("0 written");
    expect(result.stdout).toContain("0 conflict(s)");
    expect(readFileSync(target, "utf8")).toBe(crlf);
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

describe("kui add new component items", () => {
  test("installs text, surface and card in dependency order", () => {
    run(["init"]);

    const result = run(["add", "card"]);

    expect(result.exitCode).toBe(0);
    expect(result.stdout).toContain("Installing card (theme -> text -> surface -> card)");
    for (const file of [...themeFiles, ...textFiles, ...surfaceFiles, ...cardFiles]) {
      expect(existsSync(join(workdir, file))).toBe(true);
    }
    const expectedCard = readFileSync(
      join(registryRoot, "components/card/files/KuiCard.kt"),
      "utf8",
    );
    expect(readFileSync(join(workdir, cardFiles[0]), "utf8")).toBe(expectedCard);
  });

  test("installs icon-button, badge and separator with theme", () => {
    run(["init"]);

    for (const [name, chain, files] of [
      ["icon-button", "theme -> spinner -> icon-button", iconButtonFiles],
      ["badge", "theme -> badge", badgeFiles],
      ["separator", "theme -> separator", separatorFiles],
    ] as const) {
      const result = run(["add", name]);
      expect(result.exitCode).toBe(0);
      expect(result.stdout).toContain(`Installing ${name} (${chain})`);
      for (const file of [...themeFiles, ...files]) {
        expect(existsSync(join(workdir, file))).toBe(true);
      }
    }
  });

  test("prints one example when many components are added", () => {
    run(["init"]);

    const few = run(["add", "badge", "separator", "card"]);
    expect(few.exitCode).toBe(0);
    expect(few.stdout).toContain("\nUse it:\n");
    expect(few.stdout).toContain("KuiCard {");

    const many = run(["add", "badge", "separator", "card", "button"]);
    expect(many.exitCode).toBe(0);
    expect(many.stdout).toContain("\nUse badge:\n");
    expect(many.stdout).toContain("KuiBadge {");
    expect(many.stdout).not.toContain("KuiCard {");
    expect(many.stdout).toContain("\nDocs, with examples of the others: https://kui.tszones.com/docs/components\n");
  });
});

describe("kui list", () => {
  test("lists every registry item", () => {
    const result = run(["list"]);

    expect(result.exitCode).toBe(0);
    for (const name of ["theme", "button", "text", "surface", "icon-button", "badge", "card", "separator"]) {
      expect(result.stdout).toContain(name);
    }
  });
});
