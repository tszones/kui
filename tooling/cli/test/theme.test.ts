import { afterEach, beforeAll, beforeEach, describe, expect, test } from "bun:test";
import { cpSync, existsSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { checkContrast, minimumOf, palettes, parseThemeName, readableAccent, readTheme, resolveTheme, themeFile, themeName, type Themes, validateThemes } from "../src/theme";
import { kui, makeProject, repoRoot, snapshot, sourceDir } from "./helpers";

const original = readFileSync(join(repoRoot, "registry/theme/files/KuiThemeDefaults.kt"), "utf8").replaceAll("\r\n", "\n");
const themes = validateThemes(JSON.parse(readFileSync(join(repoRoot, "registry/theme/themes.json"), "utf8")), "themes.json");
const bases = Object.keys(themes.bases);
const accents = [undefined, ...Object.keys(themes.accents)];
const resolved = (name: string) => resolveTheme(readTheme(original), parseThemeName(name, themes), themes);

describe("names", () => {
  test("have one form, whatever the order and case", () => {
    for (const name of ["cool-blue-round-compact", "Compact-round-BLUE-cool"]) expect(themeName(parseThemeName(name, themes))).toBe("cool-blue-round-compact");
    expect(themeName(parseThemeName("neutral", themes))).toBe("neutral");
    expect(themeName(parseThemeName("neutral-blue", themes))).toBe("blue");
    expect(themeName(parseThemeName("7C3AED-warm", themes))).toBe("warm-7c3aed");
  });

  test("a wrong one lists what there is", () => {
    for (const name of ["bleu", "", "blue-", "blue-green", "cool-warm", "#7c3aed", "7c3ae", "constructor"]) expect(() => parseThemeName(name, themes)).toThrow("violet");
    expect(() => parseThemeName("blue-green", themes)).toThrow('"blue-green" has both blue and green');
  });
});

describe("the themes of the registry", () => {
  test.each(bases.flatMap((base) => accents.map((accent) => themeName({ base, accent }))))("%s can be read everywhere", (name) => {
    expect(checkContrast(resolved(name)).filter(({ passes }) => !passes)).toEqual([]);
  });

  test("the default is the file in the registry", () => {
    expect(themeFile(original, { base: "neutral" }, themes)).toBe(original);
  });

  test("the file says what was chosen, and only values change", () => {
    const text = themeFile(original, parseThemeName("cool-blue-round-touch", themes), themes);
    expect(readTheme(text)).toEqual(resolved("cool-blue-round-touch"));
    expect(text).toContain("// Theme: cool-blue-round-touch\n");
    expect(readTheme(text).radius).toEqual({ sm: 10, md: 14, lg: 18 });
    expect(text).toContain("controlSizes: KuiControlSizes = KuiControlSizes.Touch");
    const shape = (code: string) => code.replace(/^\/\/ Theme.*$/m, "").replace(/0xFF[0-9A-F]{6}|\d+\.dp|\.(Default|Touch)$/gm, "_");
    expect(shape(text)).toBe(shape(original));
  });

  test("every value that a theme names is in the file", () => {
    const known = readTheme(original);
    for (const [name, part] of Object.entries({ ...themes.bases, ...themes.accents })) {
      for (const palette of palettes) for (const role of Object.keys(part[palette] ?? {})) expect([name, role, known[palette][role] !== undefined]).toEqual([name, role, true]);
    }
    const constants = (file: string) => readFileSync(join(repoRoot, `registry/theme/files/${file}.kt`), "utf8");
    for (const { spacing, controlSizes } of Object.values(themes.sizes)) {
      if (spacing) expect(constants("KuiSpacing")).toContain(`val ${spacing}: KuiSpacing`);
      if (controlSizes) expect(constants("KuiControlSizes")).toContain(`val ${controlSizes}: KuiControlSizes`);
    }
  });

  test("nothing but values gets into the source", () => {
    const broken = (change: (value: any) => void) => {
      const value = structuredClone(themes) as Themes;
      change(value);
      return () => validateThemes(value, "x");
    };
    expect(broken((value) => (value.accents.blue.light.primary = '000000) /* "'))).toThrow("invalid color");
    expect(broken((value) => (value.accents.facade = value.accents.blue))).toThrow("invalid name");
    expect(broken((value) => (value.accents.cool = value.accents.blue))).toThrow("invalid name");
    expect(broken((value) => (value.corners.round.sm = "1.dp"))).toThrow("invalid size");
    expect(broken((value) => (value.sizes.touch.controlSizes = "Touch\nfun x()"))).toThrow("invalid scale");
    expect(broken((value) => (value.schemaVersion = 2))).toThrow("schemaVersion");
  });
});

describe("a color of your own", () => {
  test("is in the light palette as it is, and can be read in the other three", () => {
    for (const color of ["ffcc00", "ff0000", "7c3aed", "00ffff", "123456", "0f0f0f", "808080", "ffffff"]) {
      for (const base of bases) {
        const theme = resolved(`${base}-${color}`);
        expect(theme.light.primary).toBe(color.toUpperCase());
        // Whatever the color is, its label can be read, and so can the focus ring.
        const failed = checkContrast(theme).filter(({ passes }) => !passes);
        expect(failed.filter(({ palette, color }) => palette !== "light" || color !== "primary")).toEqual([]);
        const better = readableAccent(color, theme).toLowerCase();
        expect(checkContrast(resolved(`${base}-${better}`)).filter(({ passes }) => !passes)).toEqual([]);
        if (failed.length === 0) expect(better).toBe(color);
      }
    }
  });

  test("gives the same values in every version, because the command and the site have to agree", () => {
    expect(palettes.map((palette) => [resolved("7c3aed")[palette].primary, resolved("7c3aed")[palette].primaryForeground])).toMatchInlineSnapshot(`
      [
        [
          "7C3AED",
          "FFFFFF",
        ],
        [
          "9B77FD",
          "000000",
        ],
        [
          "6001C6",
          "FFFFFF",
        ],
        [
          "B9A7FE",
          "000000",
        ],
      ]
    `);
    expect(palettes.map((palette) => resolved("warm-ffcc00")[palette].primary)).toMatchInlineSnapshot(`
      [
        "FFCC00",
        "FFCC00",
        "5A4703",
        "FFCC00",
      ]
    `);
  });

  test("the checks find what cannot be read", () => {
    const failed = checkContrast(resolved("ffcc00")).filter(({ passes }) => !passes);
    expect(failed.map(({ palette, color, on }) => `${palette} ${color} on ${on}`)).toEqual(["light primary on background", "light primary on card", "light primary on muted"]);
    expect(failed[0]!.minimum).toBe(minimumOf("light").text);
  });
});

describe("--theme", () => {
  let temp: string;
  let project: string;
  beforeEach(() => {
    temp = mkdtempSync(join(tmpdir(), "kui-theme-"));
    project = makeProject(join(temp, "p"), { package: "com.example.app" });
  });
  afterEach(() => rmSync(temp, { recursive: true, force: true }));

  const path = () => join(project, sourceDir, "ui/theme/KuiThemeDefaults.kt");
  const read = () => readFileSync(path(), "utf8");
  const config = () => JSON.parse(readFileSync(join(project, "kui.json"), "utf8"));
  const inProject = (name: string) => themeFile(original, parseThemeName(name, themes), themes).replace("package dev.kui.theme", "package com.example.app.ui.theme");
  const run = async (...args: string[]) => kui(args, project);
  const ok = async (...args: string[]) => {
    const result = await run(...args);
    expect([result.stderr, result.exitCode]).toEqual(["", 0]);
    return result.stdout;
  };
  const statusOf = async (name = "theme") => JSON.parse(await ok("diff", "--json")).items.find((item: { name: string }) => item.name === name).status;

  test("add writes the theme and remembers it", async () => {
    const output = await ok("add", "theme", "--theme", "round-cool-blue");
    expect(read()).toBe(inProject("cool-blue-round"));
    expect(config()).toMatchObject({ theme: "cool-blue-round", sourceDir, package: "com.example.app" });
    expect(output).not.toContain("Hard to read");
    expect(await statusOf()).toBe("same");
    const before = read();
    expect(await ok("add", "button")).toContain("0 conflict(s)");
    expect(read()).toBe(before);
    expect(await ok("update")).toContain("Everything is up to date.");
  });

  test("works in the first command for a component, and a kui.json with a theme is enough", async () => {
    await ok("add", "button", "--theme", "warm-green");
    expect(read()).toBe(inProject("warm-green"));
    const other = makeProject(join(temp, "other"), { theme: "violet-sharp" });
    expect((await kui(["add", "badge"], other)).exitCode).toBe(0);
    expect(readFileSync(join(other, sourceDir, "ui/theme/KuiThemeDefaults.kt"), "utf8")).toContain("// Theme: violet-sharp\n");
  });

  test("replaces a theme that nobody changed, there and back", async () => {
    await ok("add", "button");
    expect(read()).toBe(inProject("neutral"));
    expect(config().theme).toBeUndefined();
    expect(await ok("add", "theme", "--theme", "blue")).toContain("replace   ui/theme/KuiThemeDefaults.kt (blue)");
    expect(read()).toBe(inProject("blue"));
    // Another line ending is not a change.
    writeFileSync(path(), read().replaceAll("\n", "\r\n"));
    await ok("add", "theme", "--theme", "orange");
    await ok("add", "theme", "--theme", "neutral");
    expect(read()).toBe(inProject("neutral"));
    expect(await statusOf()).toBe("same");
  });

  test("replaces one that has no record", async () => {
    await ok("add", "theme");
    rmSync(join(project, ".kui"), { recursive: true });
    await ok("add", "theme", "--theme", "blue");
    expect(read()).toBe(inProject("blue"));
  });

  test("never overwrites your changes, and update merges them", async () => {
    await ok("add", "theme", "--theme", "blue");
    writeFileSync(path(), read().replace("border = Color(0xFFE4E4E7)", "border = Color(0xFFABCDEF)"));
    const before = snapshot(project);
    const refused = await run("add", "theme", "--theme", "green");
    expect(refused.exitCode).toBe(1);
    expect(refused.stderr).toContain("has changes of yours, so it was not replaced. Nothing was written.");
    expect(refused.stderr).toContain("update theme --theme green");
    expect(snapshot(project)).toEqual(before);

    expect(await statusOf()).toBe("changed");
    await ok("update", "theme", "--theme", "green");
    expect(read()).toBe(inProject("green").replace("border = Color(0xFFE4E4E7)", "border = Color(0xFFABCDEF)"));
    expect(config().theme).toBe("green");
    expect(await statusOf()).toBe("changed");
  });

  test("marks a line that you and the theme both changed", async () => {
    await ok("add", "theme");
    writeFileSync(path(), read().replace("primary = Color(0xFF18181B)", "primary = Color(0xFF123456)"));
    const result = await run("update", "theme", "--theme", "blue");
    expect(result.exitCode).toBe(1);
    expect(read()).toContain("<<<<<<< yours");
    expect(read()).toContain("primary = Color(0xFF123456)");
    expect(read()).toContain("primary = Color(0xFF2563EB)");
  });

  test("another name in kui.json is an update", async () => {
    await ok("add", "theme", "--theme", "blue");
    writeFileSync(join(project, "kui.json"), JSON.stringify({ ...config(), theme: "pink" }));
    expect(await statusOf()).toBe("update");
    await ok("update");
    expect(read()).toBe(inProject("pink"));
  });

  test("a new version of the theme arrives in the chosen colors", async () => {
    await ok("add", "theme", "--theme", "blue");
    writeFileSync(path(), read().replace("lg = 10.dp", "lg = 12.dp"));
    const registry = join(temp, "registry");
    cpSync(join(repoRoot, "registry"), registry, { recursive: true });
    const file = join(registry, "theme/files/KuiThemeDefaults.kt");
    writeFileSync(file, original.replace(/(object KuiThemeDefaults \{\n)/, "$1    // New in this version.\n"));
    const changed = JSON.parse(readFileSync(join(registry, "theme/themes.json"), "utf8"));
    changed.accents.blue.dark.primary = "7CB2FF";
    writeFileSync(join(registry, "theme/themes.json"), JSON.stringify(changed));
    await ok("update", "--registry", registry);
    expect(read()).toContain("// New in this version.");
    expect(read()).toContain("primary = Color(0xFF7CB2FF)");
    expect(read()).toContain("primary = Color(0xFF2563EB)");
    expect(read()).toContain("lg = 12.dp");
  });

  test("a dry run changes nothing", async () => {
    await ok("add", "theme");
    const before = snapshot(project);
    expect(await ok("add", "theme", "--theme", "blue", "--dry-run")).toContain("would replace");
    await ok("update", "theme", "--theme", "blue", "--dry-run");
    expect(snapshot(project)).toEqual(before);
  });

  test("init saves the name, and the first add uses it", async () => {
    rmSync(join(project, "kui.json"));
    const output = await ok("init", "--source-dir", sourceDir, "--package", "com.example.app", "--theme", "Compact-cool");
    expect(output).toContain("theme      cool-compact");
    expect(existsSync(path())).toBe(false);
    await ok("add", "button");
    expect(read()).toBe(inProject("cool-compact"));
    expect((await run("init", "--theme", "blue")).stderr).toContain("add theme --theme blue");
  });

  test("a wrong name writes nothing", async () => {
    const before = snapshot(project);
    for (const command of [["add", "theme"], ["add", "button"]]) {
      const result = await run(...command, "--theme", "purple");
      expect([result.exitCode, result.stderr]).toEqual([1, expect.stringContaining('There is no "purple" in the themes.')]);
    }
    expect(snapshot(project)).toEqual(before);
  });

  test("says which colors are hard to read, and a better one", async () => {
    const output = await ok("add", "theme", "--theme", "ffcc00");
    expect(output).toContain("light: primary on background has a contrast of 1.5, needs 4.5");
    const better = output.match(/nearest color that can be read is ([0-9a-f]{6})/)![1]!;
    expect(await ok("add", "theme", "--theme", better)).not.toContain("Hard to read");
  });
});
