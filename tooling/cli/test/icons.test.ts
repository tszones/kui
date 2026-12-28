import { afterAll, beforeAll, describe, expect, test } from "bun:test";
import { existsSync, mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { buildIcons } from "../../icons/build";
import { mirroredIcons } from "../../icons/mirrored";
import { suggestIcons } from "../src/suggest";
import { convertSvg, iconPropertyName, iconSource, normalizePath } from "../src/svg";
import { item, kui, makeProject, repoRoot, snapshot, sourceDir, writeArtifacts } from "./helpers";

const temp = mkdtempSync(join(tmpdir(), "kui-icons-"));
const registry = join(temp, "registry");
let count = 0;
const project = (config = {}) => makeProject(join(temp, `project-${(count += 1)}`), { package: "com.example.app", ...config });
const iconFile = (root: string, name: string) => join(root, sourceDir, "ui/components/icon", name);

beforeAll(() => {
  const result = Bun.spawnSync(["bun", join(repoRoot, "tooling/build-registry.ts"), "--out", registry]);
  if (result.exitCode !== 0) throw new Error(result.stderr.toString());
});
afterAll(() => rmSync(temp, { recursive: true, force: true }));

describe("kui add icon/<name>", () => {
  test("installs single icons next to components, in the package of the project", async () => {
    const root = project();
    const args = ["add", "badge", "icon/search", "icon/arrow-left", "--registry", registry];
    const { exitCode, stdout, stderr } = await kui(args, root);
    expect(stderr).toBe("");
    expect(exitCode).toBe(0);
    expect(readFileSync(iconFile(root, "Search.kt"), "utf8")).toBe(
      `// Lucide icon "search", ISC License: https://lucide.dev/license
package com.example.app.ui.components.icon

val KuiIcons.Search by lazy {
    kuiIcon("Search") {
        path("m21 21-4.34-4.34")
        circle(cx = 11f, cy = 11f, r = 8f)
    }
}
`,
    );
    expect(readFileSync(iconFile(root, "ArrowLeft.kt"), "utf8")).toContain("autoMirror = true");
    expect(existsSync(iconFile(root, "KuiIcon.kt"))).toBe(true);
    expect(stdout).toContain("import com.example.app.ui.components.icon.Search\n");
    expect(stdout).toContain('KuiIcon(KuiIcons.Search, contentDescription = "Search")');

    const again = await kui(args, root);
    expect(again.exitCode).toBe(0);
    expect(again.stdout).toContain("Done: 0 written");
  });

  test("an icon that was edited is a conflict and stays", async () => {
    const root = project();
    await kui(["add", "icon/x", "--registry", registry], root);
    writeFileSync(iconFile(root, "X.kt"), "// mine\n");
    const result = await kui(["add", "icon/x", "--registry", registry], root);
    expect(result.exitCode).toBe(1);
    expect(readFileSync(iconFile(root, "X.kt"), "utf8")).toBe("// mine\n");
  });

  test("an old name installs the icon that replaced it", async () => {
    const root = project();
    const { exitCode, stdout } = await kui(["add", "icon/home", "icon/house", "--registry", registry], root);
    expect(exitCode).toBe(0);
    expect(stdout).toContain("icon/home is called icon/house now.");
    expect(existsSync(iconFile(root, "House.kt"))).toBe(true);
  });

  test("wrong names get the closest ones, all at once, and nothing is written", async () => {
    const root = project();
    const before = snapshot(root);
    const { exitCode, stderr } = await kui(["add", "icon/serach", "icon/ChevronDown", "buton", "search", "--registry", registry], root);
    expect(exitCode).toBe(1);
    expect(stderr).toContain('No icon named "serach". Did you mean icon/search?');
    expect(stderr).toContain('No icon named "ChevronDown". Did you mean icon/chevron-down?');
    expect(stderr).toContain('No registry item named "buton". Did you mean button?');
    expect(stderr).toContain('No registry item named "search". Did you mean icon/search?');
    expect(snapshot(root)).toEqual(before);
  });

  test("finds icons by what people call them", () => {
    const { icons, aliases } = buildIcons();
    const index = { icons: new Map(icons.map(({ name, tags }) => [name, tags])), aliases: new Map(Object.entries(aliases)) };
    for (const [typed, expected] of [["close", "x"], ["bin", "trash"], ["gear", "settings"], ["profile", "user"], ["arow-left", "arrow-left"]]) {
      expect(suggestIcons(typed!, index)).toContain(expected!);
    }
    expect(suggestIcons("qqqqqq", index)).toEqual([]);
  });

  test("says so when a registry has no icons", async () => {
    const plain = writeArtifacts(join(temp, "plain"), [item("button")]);
    const remote = await kui(["add", "icon/search", "--registry", plain], project());
    expect(remote.exitCode).toBe(1);
    expect(remote.stderr).toContain("This registry has no icons.");
    const source = await kui(["add", "icon/search"], project());
    expect(source.exitCode).toBe(1);
    expect(source.stderr).toContain("bun run registry:build");
  });
});

test("kui list adds one line for all icons", async () => {
  const { items } = JSON.parse(readFileSync(join(registry, "index.json"), "utf8"));
  const { stdout } = await kui(["list", "--registry", registry], temp);
  // The registry address and version, one line per item, and the icon summary.
  expect(stdout.trimEnd().split("\n")).toHaveLength(items.length + 3);
  expect(stdout).toMatch(/^icon\/<name>\t.*\d{4} Lucide icons/m);
});

test("the index still suits kui-kt 0.1.0 and 0.2.0", () => {
  // They refuse the whole index for one name with a slash, or for more than 1000 items.
  const { items } = JSON.parse(readFileSync(join(registry, "index.json"), "utf8"));
  expect(items.length).toBeLessThan(1000);
  for (const { name, registryDependencies } of items) {
    for (const each of [name, ...registryDependencies]) expect(each).toMatch(/^[a-z0-9][a-z0-9-]{0,63}$/);
  }
});

describe("Lucide", () => {
  const { icons, aliases } = buildIcons();

  test("every icon is a short file of its own with its license", () => {
    expect(icons.length).toBeGreaterThan(2000);
    const files = new Set(icons.map(({ item: { files } }) => files[0]!.target.toLowerCase()));
    expect(files.size).toBe(icons.length);
    for (const { property, item: { files } } of icons) {
      const { content } = files[0]!;
      expect(content).toStartWith("// Lucide icon ");
      expect(content).toContain("ISC License");
      expect(content).toContain(`val KuiIcons.${property} by lazy {`);
      expect(content.length).toBeLessThan(2000);
    }
  });

  test("old names point at icons and do not hide one", () => {
    const names = new Set(icons.map(({ name }) => name));
    for (const [from, to] of Object.entries(aliases)) {
      expect(names.has(from)).toBe(false);
      expect(names.has(to)).toBe(true);
    }
  });

  test("a new arrow has to be sorted into flipped or not", () => {
    const names = icons.map(({ name }) => name);
    expect(() => mirroredIcons([...names, "rocket-left"])).toThrow("undecided: rocket-left");
    expect(() => mirroredIcons(names.filter((name) => name !== "arrow-left"))).toThrow("not in Lucide: arrow-left");
    const flips = mirroredIcons(names);
    for (const name of ["arrow-left", "chevron-right", "undo", "list", "panel-left"]) expect(flips.has(name)).toBe(true);
    for (const name of ["play", "clock", "check", "search", "list-ordered", "pilcrow-right"]) expect(flips.has(name)).toBe(false);
  });
});

describe("SVG to Kotlin", () => {
  const svg = (shapes: string, attributes = 'viewBox="0 0 24 24"') => `<svg xmlns="http://www.w3.org/2000/svg" ${attributes}>${shapes}</svg>`;
  const shapes = (content: string, attributes?: string) => convertSvg(svg(content, attributes)).shapes;

  test("follows the defaults of SVG, not those of Lucide", () => {
    expect(shapes('<path d="M0 0h4v4z"/>')).toEqual(['path("M0 0h4v4z", fill = Color.Black, stroke = null)']);
    expect(shapes('<path d="M0 0h4" fill="none" stroke="#000"/>')).toEqual([
      'path("M0 0h4", strokeWidth = 1f, strokeCap = StrokeCap.Butt, strokeJoin = StrokeJoin.Miter)',
    ]);
  });

  test("separates the flags of an arc", () => {
    expect(normalizePath("M2 2a2 2 0 012 2A.5.5 0 11.5.5z")).toBe("M2 2a2 2 0 0 1 2 2A.5 .5 0 1 1 .5 .5z");
    expect(normalizePath("M1e1 2l1-1.5.5.5")).toBe("M10 2l1 -1.5 .5 .5");
    expect(normalizePath("m21 21-4.34-4.34")).toBe("m21 21-4.34-4.34");
  });

  test("reads colors, styles, and what a group hands down", () => {
    const icon = convertSvg(
      svg('<g fill="#f60" style="stroke: rgb(0, 128, 255); stroke-width: 2px"><rect width="4" height="6" rx="1"/><circle r="3" fill="none" stroke="white" stroke-opacity=".5"/></g>'),
    );
    expect(icon.colored).toBe(true);
    expect(icon.shapes).toEqual([
      'path("M1 0h2a1 1 0 0 1 1 1v4a1 1 0 0 1 -1 1h-2a1 1 0 0 1 -1 -1v-4a1 1 0 0 1 1 -1z", fill = Color(0xFFFF6600), stroke = Color(0xFF0080FF), strokeCap = StrokeCap.Butt, strokeJoin = StrokeJoin.Miter)',
      "circle(cx = 0f, cy = 0f, r = 3f, stroke = Color(0x80FFFFFF))",
    ]);
  });

  test("keeps the grid of the file", () => {
    const icon = convertSvg(svg('<path d="M0-960h960"/>', 'viewBox="0 -960 960 960" width="24px" height="24px"'));
    expect(iconSource("Home", icon)).toContain('kuiIcon("Home", viewBox = "0 -960 960 960") {');
    expect(convertSvg(svg('<path d="M0 0h1"/>', 'width="16" height="8px"')).viewBox).toBe("0 0 16 8");
  });

  test("ignores the frame Figma clips to", () => {
    const clip = (width: number) => `<g clip-path="url(#a)"><path d="M0 0h1"/></g><defs><clipPath id="a"><rect width="${width}" height="24" fill="white"/></clipPath></defs>`;
    expect(shapes(clip(24))).toHaveLength(1);
    expect(() => shapes(clip(12))).toThrow("clip paths are not supported");
  });

  test.each([
    ['<path d="M0 0h1" fill="url(#a)"/>', "gradients"],
    ['<path d="M0 0h1" transform="scale(2)"/>', "transform is not supported"],
    ['<path d="M0 0h1" mask="url(#a)"/>', "the attribute mask"],
    ['<path d="M0 0h1" stroke-dasharray="1 2"/>', "the attribute stroke-dasharray"],
    ['<path d="M0 0h1" fill="tomato"/>', 'the color "tomato"'],
    ['<text x="1">Hi</text>', "<text> is not supported"],
    ["<style>.a{fill:red}</style>", "<style> is not supported"],
    ['<path d="M0 0h1"><animate attributeName="d"/></path>', "<animate> is not supported"],
    ['<g opacity=".5"><path d="M0 0h1"/></g>', "opacity on a group"],
    ['<path d="L0 0"/>', "path data is not valid"],
    ['<path d="M0 0a1 1 0 2 0 1 1"/>', "without its flags"],
    ['<path d="M0 0h1$x"/>', "path data is not valid"],
    ["", "it draws nothing"],
    ['<path d="M0 0h1">', "not valid"],
  ])("refuses %s", (content, message) => {
    if (message === "not valid") expect(() => shapes(content)).toThrow();
    else expect(() => shapes(content)).toThrow(message);
  });

  test("makes Kotlin names from file names", () => {
    expect(["my-logo", "my logo", "Übergrößen_2", "chevronDown"].map(iconPropertyName)).toEqual(["MyLogo", "MyLogo", "UbergroEn2", "ChevronDown"]);
    expect(["2fa", "图标", ""].map(iconPropertyName)).toEqual([null, null, null]);
  });

  test("kui add ./file.svg installs an icon of your own", async () => {
    const root = project();
    mkdirSync(join(root, "art"));
    writeFileSync(join(root, "art/acme-logo.svg"), svg('<circle cx="12" cy="12" r="12" fill="#0a84ff"/>'));
    const { exitCode, stdout, stderr } = await kui(["add", "./art/acme-logo.svg", "icon/x", "--registry", registry], root);
    expect(stderr).toBe("");
    expect(exitCode).toBe(0);
    expect(readFileSync(iconFile(root, "AcmeLogo.kt"), "utf8")).toBe(`package com.example.app.ui.components.icon

import androidx.compose.ui.graphics.Color

val KuiIcons.AcmeLogo by lazy {
    kuiIcon("AcmeLogo") {
        circle(cx = 12f, cy = 12f, r = 12f, fill = Color(0xFF0A84FF), stroke = null)
    }
}
`);
    expect(stdout).toContain('KuiIcon(KuiIcons.AcmeLogo, contentDescription = "AcmeLogo", color = Color.Unspecified)');
  });

  test("a file that cannot be converted writes nothing", async () => {
    const root = project();
    writeFileSync(join(root, "logo.svg"), svg('<path d="M0 0h1" fill="url(#a)"/>'));
    const before = snapshot(root);
    const { exitCode, stderr } = await kui(["add", "logo.svg", "--registry", registry], root);
    expect(exitCode).toBe(1);
    expect(stderr).toContain("Cannot use logo.svg: gradients and patterns are not supported. Nothing was written.");
    expect((await kui(["add", "missing.svg", "--registry", registry], root)).stderr).toContain("there is no such file");
    expect(snapshot(root)).toEqual(before);
  });
});
