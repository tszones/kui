import { afterEach, beforeAll, beforeEach, describe, expect, test } from "bun:test";
import { createHash } from "node:crypto";
import { cpSync, existsSync, mkdirSync, mkdtempSync, readdirSync, readFileSync, renameSync, rmSync, symlinkSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { dirname, join } from "node:path";
import { quote } from "../src/runner";
import { cliPath, type FixtureItem, item, kui, makeProject, snapshot, sourceDir, writeArtifacts } from "./helpers";

const windows = process.platform === "win32";
const sha256 = (text: string | Buffer) => createHash("sha256").update(text).digest("hex");

let temp: string;
let registry: string;
let servers: ReturnType<typeof Bun.serve>[] = [];

beforeEach(() => {
  temp = mkdtempSync(join(tmpdir(), "kui-update-"));
  registry = join(temp, "r");
});
afterEach(() => {
  for (const server of servers) server.stop(true);
  servers = [];
  rmSync(temp, { recursive: true, force: true });
});

/** Publishes releases of a registry, oldest first. The newest one is what it serves, and all are in its history. */
function publish(...releases: FixtureItem[][]) {
  const history: Record<string, Record<string, { sha256: string; date: string; change: string }[]>> = {};
  rmSync(registry, { recursive: true, force: true });
  writeArtifacts(registry, releases.at(-1)!, { version: String(releases.length) });
  mkdirSync(join(registry, "history"));
  for (const [index, items] of releases.entries()) {
    for (const { name, files } of items as (FixtureItem & { files: { target: string; content: string }[] })[]) {
      for (const { target, content } of files) {
        const versions = ((history[name] ??= {})[target] ??= []);
        const digest = sha256(content);
        if (versions.at(-1)?.sha256 === digest) continue;
        versions.push({ sha256: digest, date: `2026-12-0${index + 1}T00:00:00Z`, change: `release ${index + 1}` });
        writeFileSync(join(registry, "history", `${digest}.kt`), content);
      }
    }
  }
  writeFileSync(join(registry, "history/index.json"), JSON.stringify({ schemaVersion: 1, items: history }));
}

const button = (radius = "8", label = "Text", extra = "") => `package dev.kui.components.button

import dev.kui.theme.KuiTheme

/** Draws a button. */
fun KuiButton() {
    val radius = ${radius}
    val color = KuiTheme.colors.primary
    val padding = 12
    val gap = 4

    draw(radius, color)
    ${label}(gap)
${extra}}
`;
const theme = (primary = "black") => `package dev.kui.theme\n\nobject KuiTheme {\n    val primary = "${primary}"\n}\n`;

const buttonTarget = "ui/components/button/KuiButton.kt";
const themeTarget = "ui/theme/KuiTheme.kt";
const buttonItem = (content: string, more: Record<string, string> = {}, needs = ["theme"]) =>
  item("button", { [buttonTarget]: content, ...more }, { registryDependencies: needs });
const themeItem = (content = theme()) => item("theme", { [themeTarget]: content });

const pathOf = (project: string, target: string) => join(project, sourceDir, target);
const read = (project: string, target = buttonTarget) => readFileSync(pathOf(project, target), "utf8");
const write = (project: string, text: string, target = buttonTarget) => {
  mkdirSync(dirname(pathOf(project, target)), { recursive: true });
  writeFileSync(pathOf(project, target), text);
};
const edit = (project: string, from: string, to: string, target = buttonTarget) => {
  const before = read(project, target);
  expect(before).toContain(from);
  write(project, before.replace(from, to), target);
};
const run = (project: string, ...args: string[]) => kui([...args, "--registry", registry], project);
const record = (project: string, name = "button") => JSON.parse(readFileSync(join(project, `.kui/${name}.json`), "utf8"));
const statuses = async (project: string) => {
  const result = await run(project, "diff", "--json");
  expect(result.stderr).toBe("");
  return Object.fromEntries(JSON.parse(result.stdout).items.map((entry: { name: string; status: string }) => [entry.name, entry.status]));
};

/** A project with the first release of button and theme. */
async function installed(config: Record<string, unknown> = {}, name = "p"): Promise<string> {
  publish([buttonItem(button()), themeItem()]);
  const project = makeProject(join(temp, name), config);
  const result = await run(project, "add", "button");
  expect(result.stderr).toBe("");
  return project;
}

/** The same as if `kui-kt` 0.4 or older had installed it. */
const forget = (project: string) => rmSync(join(project, ".kui"), { recursive: true });

describe("the record", () => {
  test("add writes one file per item, with what the registry had", async () => {
    const project = await installed({ package: "com.example.app" });
    expect(record(project)).toEqual({ version: "1", files: { [buttonTarget]: sha256(button()) } });
    expect(readdirSync(join(project, ".kui")).sort()).toEqual(["button.json", "theme.json"]);
    // The file itself has the package of the project.
    expect(read(project)).toContain("package com.example.app.ui.components.button");
    const before = snapshot(project);
    const again = await run(project, "add", "button");
    expect(again.stdout).not.toContain("Commit it");
    expect(snapshot(project)).toEqual(before);
  });

  test("a dry run and a failed add leave none", async () => {
    publish([buttonItem(button()), themeItem()]);
    const project = makeProject(join(temp, "p"));
    await run(project, "add", "button", "--dry-run");
    expect(existsSync(join(project, ".kui"))).toBe(false);
  });

  test("add of something else keeps the version of an edited file", async () => {
    const project = await installed();
    edit(project, "= 8", "= 20");
    publish([buttonItem(button()), themeItem()], [buttonItem(button("8", "Label")), themeItem(), item("dialog", undefined, { registryDependencies: ["button"] })]);
    const result = await run(project, "add", "dialog");
    expect(result.exitCode).toBe(1);
    expect(result.stderr).toContain(`update button --registry ${quote(registry)}`);
    expect(record(project).files[buttonTarget]).toBe(sha256(button()));
    expect((await run(project, "update")).exitCode).toBe(0);
    expect(read(project)).toBe(button("20", "Label"));
  });

  test("two branches that add different items have nothing to merge", async () => {
    publish([item("alpha"), item("beta"), item("gamma")]);
    const project = makeProject(join(temp, "p"));
    await run(project, "add", "alpha");
    const one = snapshot(project);
    await run(project, "add", "beta");
    const two = snapshot(project);
    for (const [path, content] of Object.entries(one)) expect(two[path]).toBe(content);
  });
});

describe("kui update", () => {
  test("replaces what is unchanged, merges what is edited, and adds what is new", async () => {
    const project = await installed({ package: "com.example.app" });
    edit(project, "= 8", "= 20");
    publish(
      [buttonItem(button()), themeItem()],
      [
        buttonItem(button("8", "Label"), { "ui/components/button/KuiButtonSize.kt": "package dev.kui.components.button\n" }, ["theme", "spinner"]),
        themeItem(theme("blue")),
        item("spinner"),
      ],
    );
    expect(await statuses(project)).toEqual({ button: "both", theme: "update" });

    const before = snapshot(project);
    const dry = await run(project, "update", "--dry-run");
    expect(dry.exitCode).toBe(0);
    expect(dry.stdout).toMatch(/update +ui\/theme\/KuiTheme\.kt/);
    expect(dry.stdout).toMatch(/merge +ui\/components\/button\/KuiButton\.kt/);
    expect(dry.stdout).toMatch(/add +ui\/components\/spinner\/spinner\.kt/);
    expect(snapshot(project)).toEqual(before);

    const result = await run(project, "update");
    expect(result.stderr).toBe("");
    expect(result.exitCode).toBe(0);
    expect(result.stdout).toContain("Done: 1 updated, 1 merged with your changes, 2 added.");
    expect(read(project)).toBe(button("20", "Label").replaceAll("dev.kui", "com.example.app.ui"));
    expect(read(project, themeTarget)).toContain('"blue"');
    expect(await statuses(project)).toEqual({ button: "changed", spinner: "same", theme: "same" });

    const after = snapshot(project);
    expect((await run(project, "update")).stdout).toContain("Everything is up to date.");
    expect(snapshot(project)).toEqual(after);
    // The next one starts from what was merged, not from the first version.
    publish([buttonItem(button())], [buttonItem(button("8", "Label")), themeItem(theme("blue"))], [buttonItem(button("8", "Label", "    end()\n")), themeItem(theme("blue"))]);
    expect((await run(project, "update")).exitCode).toBe(0);
    expect(read(project)).toBe(button("20", "Label", "    end()\n").replaceAll("dev.kui", "com.example.app.ui"));
  });

  test("marks lines that both changed, and waits until that is resolved", async () => {
    const project = await installed();
    edit(project, "= 8", "= 20");
    publish([buttonItem(button()), themeItem()], [buttonItem(button("10", "Label")), themeItem()]);

    const dry = await run(project, "update", "--dry-run");
    expect(dry.exitCode).toBe(1);
    expect(dry.stdout).toContain("1 place to resolve");

    const result = await run(project, "update");
    expect(result.exitCode).toBe(1);
    expect(result.stderr).toContain(`${sourceDir}/${buttonTarget}:7`);
    expect(read(project)).toBe(button("8", "Label").replace("    val radius = 8\n", "<<<<<<< yours\n    val radius = 20\n=======\n    val radius = 10\n>>>>>>> update from Kui\n"));

    expect(await statuses(project)).toEqual({ button: "conflict", theme: "same" });
    const before = snapshot(project);
    const early = await run(project, "update");
    expect(early.exitCode).toBe(1);
    expect(early.stderr).toContain("still has conflict markers");
    expect(snapshot(project)).toEqual(before);

    write(project, button("20", "Label"));
    expect(await statuses(project)).toEqual({ button: "changed", theme: "same" });
    expect((await run(project, "update")).stdout).toContain("Everything is up to date.");
    expect(read(project)).toBe(button("20", "Label"));
  });

  test("a named item comes with what it needs, and says who else uses that", async () => {
    const card = item("card", { "ui/components/card/KuiCard.kt": "val card = 1\n" }, { registryDependencies: ["theme"] });
    const newCard = item("card", { "ui/components/card/KuiCard.kt": "val card = 2\n" }, { registryDependencies: ["theme"] });
    publish([buttonItem(button()), themeItem(), card]);
    const project = makeProject(join(temp, "p"));
    await run(project, "add", "button", "card");
    publish([buttonItem(button()), themeItem(), card], [buttonItem(button("8", "Label")), themeItem(theme("blue")), newCard]);
    const result = await run(project, "update", "button");
    expect(result.exitCode).toBe(0);
    expect(read(project, themeTarget)).toBe(theme("blue"));
    expect(read(project, "ui/components/card/KuiCard.kt")).toBe("val card = 1\n");
    expect(result.stdout).toContain("card also uses what changes here");
    expect(result.stdout).toContain(`update card --registry ${quote(registry)}`);
    expect((await run(project, "update", "card")).exitCode).toBe(0);
    expect(read(project, "ui/components/card/KuiCard.kt")).toBe("val card = 2\n");
  });

  test("a file that upstream removed is named and never deleted", async () => {
    const old = "ui/components/button/KuiButtonOld.kt";
    publish([buttonItem(button(), { [old]: "val old = 1\n" }), themeItem()]);
    const project = makeProject(join(temp, "p"));
    await run(project, "add", "button");
    publish([buttonItem(button(), { [old]: "val old = 1\n" }), themeItem()], [buttonItem(button()), themeItem()]);
    for (const forgotten of [false, true]) {
      if (forgotten) forget(project);
      const result = await run(project, "update");
      expect(result.exitCode).toBe(0);
      expect(await statuses(project)).toEqual({ button: "same", theme: "same" });
      expect((await run(project, "diff")).stdout).toContain("KuiButtonOld.kt: no longer part of it");
      expect(result.stdout).toContain(`${sourceDir}/${old} is no longer part of button. Delete it if nothing else uses it.`);
      expect(read(project, old)).toBe("val old = 1\n");
    }
    rmSync(pathOf(project, old));
    expect((await run(project, "update")).stdout).not.toContain("KuiButtonOld");
    expect(await statuses(project)).toEqual({ button: "same", theme: "same" });
  });

  test("a file that went to another item is updated there", async () => {
    const shared = "ui/components/button/KuiShared.kt";
    publish([buttonItem(button(), { [shared]: "val shared = 1\n// end\n" }), themeItem()]);
    const project = makeProject(join(temp, "p"));
    await run(project, "add", "button");
    edit(project, "// end", "// mine", shared);
    publish(
      [buttonItem(button(), { [shared]: "val shared = 1\n// end\n" }), themeItem()],
      [buttonItem(button(), {}, ["theme", "shared"]), themeItem(), item("shared", { [shared]: "// new\nval shared = 1\n// end\n" })],
    );
    const result = await run(project, "update", "button");
    expect(result.exitCode).toBe(0);
    expect(read(project, shared)).toBe("// new\nval shared = 1\n// mine\n");
    expect(Object.keys(record(project).files)).toEqual([buttonTarget]);
    expect(Object.keys(record(project, "shared").files)).toEqual([shared]);
  });

  test("an item that the registry no longer has stays, and the others are updated", async () => {
    const project = await installed();
    await run(project, "add", "theme");
    publish([buttonItem(button()), themeItem()], [themeItem(theme("blue"))]);
    expect(await statuses(project)).toEqual({ button: "gone", theme: "update" });
    const result = await run(project, "update");
    expect(result.exitCode).toBe(0);
    expect(result.stdout).toContain("button is no longer in the registry. Its files stay as they are.");
    expect(read(project)).toBe(button());
    expect(read(project, themeTarget)).toBe(theme("blue"));
  });

  test("names that are not installed or do not exist", async () => {
    const project = await installed();
    publish([buttonItem(button()), themeItem(), item("card")]);
    const absent = await run(project, "update", "card");
    expect(absent.exitCode).toBe(1);
    expect(absent.stderr).toContain(`card is not installed here.\nTo install:\n  bun ${quote(cliPath)} add card --registry ${quote(registry)}`);
    const typo = await run(project, "diff", "buton");
    expect(typo.exitCode).toBe(1);
    expect(typo.stderr).toContain("Did you mean button?");
    const empty = makeProject(join(temp, "empty"));
    expect((await run(empty, "update")).stderr).toContain("Nothing from Kui is in");
    mkdirSync(join(temp, "bare"));
    expect((await run(join(temp, "bare"), "diff")).stderr).toContain("There is no kui.json");
  });
});

describe("projects without a usable record", () => {
  const releases = [
    [buttonItem(button()), themeItem()],
    [buttonItem(button("8", "Label")), themeItem(theme("blue"))],
    [buttonItem(button("8", "Label", "    end()\n")), themeItem(theme("red"))],
  ];

  test("installed by an older CLI: the version is found by comparing, and the edits stay", async () => {
    const project = await installed({ package: "com.example.app" });
    forget(project);
    edit(project, "= 8", "= 20");
    publish(...releases);
    const diff = await run(project, "diff");
    expect(diff.stdout).toContain("There is no record of what was installed");
    expect(existsSync(join(project, ".kui"))).toBe(false);
    const result = await run(project, "update");
    expect(result.exitCode).toBe(0);
    expect(result.stdout).toContain("The installed versions are now in .kui/.");
    expect(read(project)).toBe(button("20", "Label", "    end()\n").replaceAll("dev.kui", "com.example.app.ui"));
    expect(record(project).files[buttonTarget]).toBe(sha256(button("8", "Label", "    end()\n")));
  });

  test("with nothing to update, the record is still written", async () => {
    const project = await installed();
    forget(project);
    edit(project, "= 8", "= 20");
    const result = await run(project, "update");
    expect(result.stdout).toContain("Everything is up to date.");
    expect(record(project)).toEqual({ version: "1", files: { [buttonTarget]: sha256(button()) } });
    expect(read(project)).toBe(button("20"));
  });

  const damage: Record<string, string> = {
    empty: "",
    truncated: '{\n  "version": "1",\n  "files": {\n    "ui/comp',
    "with conflict markers": "<<<<<<< HEAD\n{}\n=======\n{}\n>>>>>>> branch\n",
    "of another shape": '{"version":"1","files":[1]}',
    "with a wrong hash": `{"version":"1","files":{"${buttonTarget}":"abc"}}`,
    "with a path outside the project": `{"version":"1","files":{"ui/components/../../../../evil.kt":"${"0".repeat(64)}"}}`,
    "in binary": "\u0000\u0001\u0002",
  };
  for (const [name, content] of Object.entries(damage)) {
    test(`a record ${name} is rebuilt`, async () => {
      const project = await installed();
      edit(project, "= 8", "= 20");
      writeFileSync(join(project, ".kui/button.json"), content);
      publish(...releases);
      expect((await run(project, "diff")).stdout).toContain("Could not read .kui/button.json");
      expect((await run(project, "update")).exitCode).toBe(0);
      expect(read(project)).toBe(button("20", "Label", "    end()\n"));
      expect(record(project).files).toEqual({ [buttonTarget]: sha256(button("8", "Label", "    end()\n")) });
    });
  }

  test("a version that the registry has never had is not merged", async () => {
    const project = await installed();
    edit(project, "= 8", "= 20");
    writeFileSync(join(project, ".kui/button.json"), JSON.stringify({ version: "9", files: { [buttonTarget]: "0".repeat(64) } }));
    publish(...releases);
    const before = read(project);
    const result = await run(project, "update");
    expect(result.exitCode).toBe(1);
    expect(result.stdout).toContain("this registry does not have the version they were made on");
    expect(read(project)).toBe(before);
    // The rest is not held up.
    expect(read(project, themeTarget)).toBe(theme("red"));
    expect(record(project).files[buttonTarget]).toBe("0".repeat(64));
  });

  test("a file from another registry is not replaced with the one of this registry", async () => {
    const project = await installed({ package: "com.example.app" });
    const before = read(project);
    // Another registry has a button too.
    publish([buttonItem(button("1")), themeItem()], [buttonItem(button("2")), themeItem(theme("blue"))]);
    const result = await run(project, "update");
    expect(result.stdout).toContain("this registry has never had the version that was installed");
    expect(read(project)).toBe(before);
    expect(record(project).files[buttonTarget]).toBe(sha256(button()));
    expect(read(project, themeTarget)).toContain('"blue"');
  });

  test("a file that was put back with git, without its record, gets the update again", async () => {
    const project = await installed({ package: "com.example.app" });
    const before = read(project);
    publish(...releases);
    await run(project, "update");
    const after = read(project);
    write(project, before);
    expect(await statuses(project)).toEqual({ button: "update", theme: "same" });
    expect((await run(project, "update")).exitCode).toBe(0);
    expect(read(project)).toBe(after);
  });

  test("a package that was changed by hand is an edit", async () => {
    const project = await installed({ package: "com.example.app" });
    edit(project, "import com.example.app.ui.theme.KuiTheme", "import dev.kui.theme.KuiTheme");
    publish(...releases);
    expect(await statuses(project)).toEqual({ button: "both", theme: "update" });
    expect((await run(project, "update")).exitCode).toBe(0);
    expect(read(project)).toContain("import dev.kui.theme.KuiTheme");
  });

  test("a file of the user at the place of a new one is left alone", async () => {
    const project = await installed();
    const target = "ui/components/button/KuiButtonGroup.kt";
    write(project, "// My own file\nclass Mine\n", target);
    publish(...releases, [buttonItem(button(), { [target]: "package dev.kui.components.button\n\nfun KuiButtonGroup() {}\n" }), themeItem()]);
    const result = await run(project, "update");
    expect(result.exitCode).toBe(0);
    expect(result.stdout).toContain("KuiButtonGroup.kt stays as it is: it does not look like any version of this file");
    expect(read(project, target)).toBe("// My own file\nclass Mine\n");
  });

  test("a registry without history updates what is unchanged and leaves the rest", async () => {
    const project = await installed({ package: "com.example.app" });
    edit(project, "= 8", "= 20");
    publish(...releases);
    rmSync(join(registry, "history"), { recursive: true });
    const before = read(project);
    const result = await run(project, "update");
    expect(result.exitCode).toBe(1);
    expect(result.stderr).toContain("1 file could not be updated and was left as it is.");
    expect(read(project)).toBe(before);
    expect(read(project, themeTarget)).toContain('"red"');
  });
});

describe("files that are not where they were", () => {
  const next = () => publish([buttonItem(button()), themeItem()], [buttonItem(button("8", "Label")), themeItem(theme("blue"))]);

  for (const recorded of [true, false]) {
    test(`a moved file is found and not written a second time, ${recorded ? "with" : "without"} a record`, async () => {
      const project = await installed();
      const place = "design/KuiButton.kt";
      mkdirSync(join(project, sourceDir, "design"));
      renameSync(pathOf(project, buttonTarget), pathOf(project, place));
      edit(project, "package dev.kui.components.button", "package design", place);
      if (!recorded) forget(project);
      next();
      const before = read(project, place);
      const result = await run(project, "update");
      expect(result.exitCode).toBe(0);
      if (recorded) expect(result.stdout).toContain(`KuiButton.kt is at ${sourceDir}/${place} now.`);
      expect(existsSync(pathOf(project, buttonTarget))).toBe(false);
      expect(read(project, place)).toBe(before);
      expect(read(project, themeTarget)).toBe(theme("blue"));
      if (!recorded) return;
      // What the update would have done, to do it by hand.
      expect((await run(project, "diff", "button")).stdout).toContain("+    Label(gap)");
    });
  }

  test("a deleted item stays deleted, also when something else could bring it back", async () => {
    const project = await installed();
    rmSync(join(project, sourceDir, "ui/components/button"), { recursive: true });
    next();
    expect(await statuses(project)).toEqual({ button: "missing", theme: "update" });
    const result = await run(project, "update");
    expect(result.exitCode).toBe(0);
    expect(result.stdout).toContain("delete .kui/button.json too");
    expect(existsSync(pathOf(project, buttonTarget))).toBe(false);
    rmSync(join(project, ".kui/button.json"));
    expect(await statuses(project)).toEqual({ theme: "same" });
  });

  test("one deleted file of several is reported, and add brings it back", async () => {
    const size = "ui/components/button/KuiButtonSize.kt";
    publish([buttonItem(button(), { [size]: "val size = 1\n" }), themeItem()]);
    const project = makeProject(join(temp, "p"));
    await run(project, "add", "button");
    rmSync(pathOf(project, size));
    publish([buttonItem(button(), { [size]: "val size = 1\n" }), themeItem()], [buttonItem(button("8", "Label"), { [size]: "val size = 2\n" }), themeItem()]);
    const result = await run(project, "update");
    expect(result.stdout).toContain(`Missing and not put back: ${sourceDir}/${size}.`);
    expect(existsSync(pathOf(project, size))).toBe(false);
    expect(read(project)).toBe(button("8", "Label"));
    expect((await run(project, "add", "button")).exitCode).toBe(0);
    expect(read(project, size)).toBe("val size = 2\n");
    expect(await statuses(project)).toEqual({ button: "same", theme: "same" });
  });

  test.skipIf(windows)("a link out of the project stops everything", async () => {
    const project = await installed();
    next();
    const outside = join(temp, "outside");
    renameSync(join(project, sourceDir, "ui/components/button"), outside);
    symlinkSync(outside, join(project, sourceDir, "ui/components/button"));
    const before = { project: snapshot(project), outside: snapshot(outside) };
    const result = await run(project, "update");
    expect(result.exitCode).toBe(1);
    expect(result.stderr).toContain("leaves the project directory");
    expect({ project: snapshot(project), outside: snapshot(outside) }).toEqual(before);

    const linked = await installed({}, "linked");
    next();
    rmSync(join(linked, ".kui"), { recursive: true });
    mkdirSync(join(temp, "records"));
    symlinkSync(join(temp, "records"), join(linked, ".kui"));
    expect((await run(linked, "update")).exitCode).toBe(1);
    expect(readdirSync(join(temp, "records"))).toEqual([]);
    expect(read(linked)).toBe(button());
  });
});

describe("line endings and encodings", () => {
  const crlf = (text: string) => text.replaceAll("\n", "\r\n");

  test("CRLF files are compared without them and keep them", async () => {
    const project = await installed();
    write(project, crlf(button()));
    write(project, crlf(theme()), themeTarget);
    expect(await statuses(project)).toEqual({ button: "same", theme: "same" });
    edit(project, "= 8", "= 20");
    publish([buttonItem(button()), themeItem()], [buttonItem(button("8", "Label")), themeItem(theme("blue"))]);
    expect((await run(project, "update")).exitCode).toBe(0);
    expect(read(project)).toBe(crlf(button("20", "Label")));
    expect(read(project, themeTarget)).toBe(crlf(theme("blue")));
  });

  test("conflict markers in a CRLF file have CRLF too, and a byte order mark stays", async () => {
    const project = await installed();
    write(project, `\ufeff${crlf(button("20"))}`);
    publish([buttonItem(button()), themeItem()], [buttonItem(button("10")), themeItem()]);
    expect((await run(project, "update")).exitCode).toBe(1);
    const text = read(project);
    expect(text.startsWith("\ufeffpackage")).toBe(true);
    expect(text.slice(1).replaceAll("\r\n", "")).not.toContain("\n");
    expect(await statuses(project)).toEqual({ button: "conflict", theme: "same" });
  });

  test("records that git checked out with CRLF still work", async () => {
    const project = await installed();
    const path = join(project, ".kui/button.json");
    writeFileSync(path, crlf(readFileSync(path, "utf8")));
    publish([buttonItem(button()), themeItem()], [buttonItem(button("8", "Label")), themeItem()]);
    const result = await run(project, "update");
    expect(result.exitCode).toBe(0);
    expect(result.stdout).not.toContain("Could not read");
  });

  test("a file that is not UTF-8 is left alone", async () => {
    const project = await installed();
    const latin1 = Buffer.from(button("8", "Größe"), "latin1");
    writeFileSync(pathOf(project, buttonTarget), latin1);
    publish([buttonItem(button()), themeItem()], [buttonItem(button("8", "Label")), themeItem()]);
    expect((await run(project, "update")).stdout).toContain("it is not UTF-8 text");
    expect(readFileSync(pathOf(project, buttonTarget)).equals(latin1)).toBe(true);
  });
});

describe("a registry that fails", () => {
  function serve(answer: (path: string) => Response | undefined) {
    const server = Bun.serve({
      port: 0,
      hostname: "127.0.0.1",
      fetch(request) {
        const path = new URL(request.url).pathname.slice(1);
        const file = join(registry, path);
        return answer(path) ?? (existsSync(file) ? new Response(readFileSync(file)) : new Response("no", { status: 404 }));
      },
    });
    servers.push(server);
    return `http://127.0.0.1:${server.port}`;
  }

  test("without a connection nothing changes, at whatever request it breaks", async () => {
    const project = await installed();
    edit(project, "= 8", "= 20");
    publish([buttonItem(button()), themeItem()], [buttonItem(button("8", "Label")), themeItem(theme("blue"))]);
    const before = snapshot(project);
    const requests: string[] = [];
    const working = serve((path) => void requests.push(path));
    expect((await kui(["update", "--dry-run", "--registry", working], project)).exitCode).toBe(0);
    expect(requests).toContain(`history/${sha256(button())}.kt`);

    for (const broken of requests) {
      const url = serve((path) => (path === broken ? new Response("down", { status: 503 }) : undefined));
      const result = await kui(["update", "--registry", url], project);
      expect(result.exitCode, broken).toBe(1);
      expect(result.stderr, broken).toContain("503");
      expect(snapshot(project), broken).toEqual(before);
    }
    const url = serve(() => undefined);
    servers.at(-1)!.stop(true);
    for (const command of ["diff", "update"]) {
      const result = await kui([command, "--registry", url], project);
      expect(result.exitCode).toBe(1);
      expect(result.stderr).toContain("offline or connection failed");
      expect(snapshot(project)).toEqual(before);
    }
  });

  test("an old version with other content than its name says is refused", async () => {
    const project = await installed();
    edit(project, "= 8", "= 20");
    publish([buttonItem(button()), themeItem()], [buttonItem(button("8", "Label")), themeItem()]);
    writeFileSync(join(registry, "history", `${sha256(button())}.kt`), button("20"));
    const before = snapshot(project);
    const result = await run(project, "update");
    expect(result.exitCode).toBe(1);
    expect(result.stderr).toContain("is not the file its name says");
    expect(snapshot(project)).toEqual(before);
  });
});

describe("an update that is interrupted", () => {
  let bundle: string;
  let preload: string;
  beforeAll(() => {
    const directory = mkdtempSync(join(tmpdir(), "kui-bundle-"));
    bundle = join(directory, "index.js");
    preload = join(directory, "stop.mjs");
    const build = Bun.spawnSync(["bun", "build", cliPath, "--target=node", `--outfile=${bundle}`]);
    expect(build.exitCode).toBe(0);
    // Stops at the given call of a function that changes the disk, before or after it did its work.
    writeFileSync(preload, `
      import fs from "node:fs";
      import { syncBuiltinESMExports } from "node:module";
      const [name, at, how] = process.env.STOP_AT.split(":");
      const original = fs[name];
      let calls = 0;
      fs[name] = (...args) => {
        calls += 1;
        if (calls !== Number(at)) return original(...args);
        if (how === "fail") throw new Error("the disk is full");
        if (how === "after") original(...args);
        if (how === "torn") original(args[0], args[1].subarray(0, args[1].length / 2), args[2]);
        process.kill(process.pid, "SIGKILL");
      };
      syncBuiltinESMExports();
    `);
    return () => rmSync(directory, { recursive: true, force: true });
  });

  const second = "ui/components/button/KuiButtonSize.kt";
  /** An edited file, an unchanged one, and a conflict, plus one that is new. */
  async function outdated() {
    publish([buttonItem(button(), { [second]: "val size = 1\nval min = 1\nval end = 1\n" }), themeItem()]);
    const project = makeProject(join(temp, "p"));
    await run(project, "add", "button");
    edit(project, "= 8", "= 20");
    edit(project, "size = 1", "size = 5", second);
    publish(
      [buttonItem(button(), { [second]: "val size = 1\nval min = 1\nval end = 1\n" }), themeItem()],
      [buttonItem(button("8", "Label"), { [second]: "val size = 3\nval min = 1\nval end = 1\n" }, ["theme", "spinner"]), themeItem(theme("blue")), item("spinner")],
    );
    return project;
  }
  const stopped = (project: string, at: string) =>
    kui(["update", "--registry", registry], project, { runtime: "node", script: bundle, env: { STOP_AT: at, NODE_OPTIONS: `--import=${new URL(`file://${windows ? "/" : ""}${preload.replaceAll("\\", "/")}`)}` } });
  /** Everything but the files of the update itself. */
  const sources = (project: string) => Object.fromEntries(Object.entries(snapshot(join(project, "src"))).filter(([path]) => path.endsWith(".kt")));

  test("killed at any point: every file is whole, and running it again gets to the same end", async () => {
    const project = await outdated();
    const start = snapshot(project);
    const clean = join(temp, "clean");
    cpSync(project, clean, { recursive: true });
    await run(clean, "update");
    const end = snapshot(clean);
    const old = sources(project);
    const done = sources(clean);

    const points = [
      ...["before", "after"].flatMap((how) => [1, 2, 3, 4, 5, 6, 7, 8].map((at) => `renameSync:${at}:${how}`)),
      ...[1, 2, 4, 7].map((at) => `writeFileSync:${at}:torn`),
    ];
    let partial = 0;
    await Promise.all(points.map(async (point) => {
      const copy = join(temp, point.replaceAll(":", "-"));
      cpSync(project, copy, { recursive: true });
      const killed = await stopped(copy, point);
      if (killed.exitCode === 0 || killed.stderr.includes("You and Kui")) throw new Error(`${point} did not stop it: ${killed.stderr}`);
      const now = sources(copy);
      for (const [path, content] of Object.entries(now)) {
        if (content !== old[path] && content !== done[path]) throw new Error(`${point}: ${path} is neither old nor new:\n${content}`);
      }
      if (JSON.stringify(now) !== JSON.stringify(old) && JSON.stringify(now) !== JSON.stringify(done)) partial += 1;
      const inConflict = read(copy, second).includes("<<<<<<<");
      const again = await run(copy, "update");
      if (!inConflict) {
        // The conflict comes now, as it would have without the kill.
        expect(again.stderr, point).toContain("You and Kui changed the same lines");
        expect(snapshot(copy), point).toEqual(end);
        return;
      }
      // It was there before the kill. Resolving it is enough: the update does not ask again.
      expect(again.stderr, point).toContain("still has conflict markers");
      write(copy, "val size = 5\nval min = 1\nval end = 1\n", second);
      const last = await run(copy, "update");
      expect(last.stderr, point).toBe("");
      write(copy, read(clean, second), second);
      expect(snapshot(copy), point).toEqual(end);
    }));
    expect(partial).toBeGreaterThan(3);
    expect(snapshot(project)).toEqual(start);
  }, 120_000);

  test("a failure at any point puts everything back", async () => {
    const project = await outdated();
    // Without `.kui`, so that it has to go again too.
    forget(project);
    const start = snapshot(project);
    const points = [
      ...[1, 2, 3, 4, 5, 6, 7, 8].map((at) => `renameSync:${at}:fail`),
      ...[1, 2, 3, 6, 8].map((at) => `writeFileSync:${at}:fail`),
    ];
    await Promise.all(points.map(async (point) => {
      const copy = join(temp, point.replaceAll(":", "-"));
      cpSync(project, copy, { recursive: true });
      const failed = await stopped(copy, point);
      expect(failed.exitCode, point).toBe(1);
      expect(failed.stderr, point).toContain("no files were changed: the disk is full");
      expect(snapshot(copy), point).toEqual(start);
    }));
  }, 120_000);
});

describe("output", () => {
  test("a pipe gets plain text and JSON", async () => {
    const project = await installed();
    edit(project, "= 8", "= 20");
    publish([buttonItem(button()), themeItem()], [buttonItem(button("8", "Label")), themeItem(theme("blue"))]);
    for (const args of [["diff"], ["diff", "button"], ["update", "--dry-run"]]) {
      expect((await run(project, ...args)).stdout).not.toContain("\u001b");
    }
    const overview = JSON.parse((await run(project, "diff", "--json")).stdout);
    expect(overview).toMatchObject({ registry, version: "2" });
    expect(overview.items[0]).toEqual({
      name: "button",
      status: "both",
      recorded: true,
      changes: [{ date: "2026-12-02T00:00:00Z", change: "release 2" }],
      files: [{ path: `${sourceDir}/${buttonTarget}`, status: "both", edited: true, installed: sha256(button()), latest: sha256(button("8", "Label")) }],
    });
    const [detail] = JSON.parse((await run(project, "diff", "button", "--json")).stdout).items;
    expect(detail.files[0].yours).toContain("+    val radius = 20");
    expect(detail.files[0].update).toContain("+    Label(gap)");
    expect(detail.files[0].update).not.toContain("20");
  });

  test("the diff of a project can be applied", async () => {
    const project = await installed();
    edit(project, "= 8", "= 20");
    const patch = (await run(project, "diff", "button")).stdout;
    write(project, button());
    writeFileSync(join(project, "yours.patch"), patch);
    const applied = Bun.spawnSync(["git", "-c", "core.autocrlf=false", "apply", "-p0", "yours.patch"], { cwd: project, stderr: "pipe" });
    expect(applied.stderr.toString()).toBe("");
    expect(read(project)).toBe(button("20"));
  });

  test("says which files are not committed, and does without git", async () => {
    const project = await installed();
    const git = (...args: string[]) =>
      expect(Bun.spawnSync(["git", "-c", "user.name=t", "-c", "user.email=t@example.com", "-c", "commit.gpgsign=false", ...args], { cwd: temp }).exitCode).toBe(0);
    // The repository starts above the project.
    git("init", "-q");
    git("add", "-A");
    git("commit", "-q", "-m", "x");
    edit(project, "= 8", "= 20");
    publish([buttonItem(button()), themeItem()], [buttonItem(button("8", "Label")), themeItem(theme("blue"))]);
    const dirty = await run(project, "update", "--dry-run");
    expect(dirty.stdout).toContain(`Not committed to git yet:\n  ${sourceDir}/${buttonTarget}\nCommit first`);
    rmSync(join(temp, ".git"), { recursive: true, force: true });
    const plain = await run(project, "update");
    expect(plain.exitCode).toBe(0);
    expect(plain.stdout).not.toContain("git");
  });

  test("without a terminal, it does not merge into files that git could not give back", async () => {
    const project = await installed();
    const git = (...args: string[]) =>
      expect(Bun.spawnSync(["git", "-c", "user.name=t", "-c", "user.email=t@example.com", "-c", "commit.gpgsign=false", "-c", "maintenance.auto=false", ...args], { cwd: project }).exitCode).toBe(0);
    git("init", "-q");
    git("add", "-A");
    git("commit", "-q", "-m", "x");
    const releases = [[buttonItem(button()), themeItem()], [buttonItem(button("8", "Label")), themeItem(theme("blue"))]];
    publish(...releases);

    for (const ignored of [false, true]) {
      // Also when git does not know the file at all.
      if (ignored) {
        writeFileSync(join(project, ".gitignore"), "src/\n");
        git("rm", "-r", "-q", "--cached", "src");
        git("add", ".gitignore");
        git("commit", "-q", "-m", "ignored");
      } else edit(project, "= 8", "= 20");
      const before = snapshot(project);
      const stopped = await run(project, "update");
      expect(stopped.exitCode).toBe(1);
      expect(stopped.stderr).toContain(`Nothing was written. This file has changes of yours that are not committed to git, and there is no terminal to ask in:\n  ${sourceDir}/${buttonTarget}\n`);
      expect(stopped.stderr).toContain(`update --registry ${quote(registry)} --yes`);
      expect(snapshot(project)).toEqual(before);
      // Looking is always possible.
      expect((await run(project, "update", "--dry-run")).exitCode).toBe(0);
      expect(snapshot(project)).toEqual(before);
    }

    // What has no changes of the user is replaced as before, committed or not.
    expect((await run(project, "update", "theme")).exitCode).toBe(0);
    expect(read(project, themeTarget)).toBe(theme("blue"));
    expect((await run(project, "update", "--yes")).exitCode).toBe(0);
    expect(read(project)).toBe(button("20", "Label"));
  });

  test("without a terminal, committed changes are merged, and a conflict in others is not written", async () => {
    const project = await installed();
    const git = (...args: string[]) =>
      expect(Bun.spawnSync(["git", "-c", "user.name=t", "-c", "user.email=t@example.com", "-c", "commit.gpgsign=false", "-c", "maintenance.auto=false", ...args], { cwd: project }).exitCode).toBe(0);
    edit(project, "= 8", "= 20");
    git("init", "-q");
    publish([buttonItem(button()), themeItem()], [buttonItem(button("6")), themeItem()]);
    const before = snapshot(project);
    expect((await run(project, "update")).stderr).toStartWith("\nNothing was written.");
    expect(snapshot(project)).toEqual(before);
    git("add", "-A");
    git("commit", "-q", "-m", "x");
    const merged = await run(project, "update");
    expect(merged.stderr).toContain("You and Kui changed the same lines in 1 file");
    expect(read(project)).toContain("<<<<<<< yours\n    val radius = 20\n");
  });

  test.skipIf(windows)("asks in a terminal, and only yes writes", async () => {
    const project = await installed();
    publish([buttonItem(button()), themeItem()], [buttonItem(button("8", "Label")), themeItem()]);
    const inTerminal = async (answer: string, ...args: string[]) => {
      let output = "";
      let answered = false;
      const { CI: _ci, KUI_REGISTRY: _registry, NO_COLOR: _color, ...env } = process.env;
      const proc = Bun.spawn(["bun", cliPath, "update", "--registry", registry, ...args], {
        cwd: project,
        env: { ...env, TERM: "xterm" },
        terminal: {
          cols: 200,
          rows: 50,
          data(terminal, data) {
            output += new TextDecoder().decode(data);
            if (!answered && output.includes("(y/N) ")) {
              answered = true;
              terminal.write(answer);
            }
          },
        },
      });
      const timer = setTimeout(() => proc.kill(), 15_000);
      const exitCode = await proc.exited;
      clearTimeout(timer);
      return { exitCode, output, answered };
    };
    const before = snapshot(project);
    for (const answer of ["\r", "n\r", "\u0003"]) {
      const result = await inTerminal(answer);
      expect(result.output).toContain("Change 1 file?");
      expect(result.output).toContain("Nothing was written");
      expect(result.exitCode).toBe(1);
      expect(snapshot(project)).toEqual(before);
    }
    const yes = await inTerminal("y\r");
    expect(yes.exitCode).toBe(0);
    expect(yes.output).toContain("\u001b[36mupdate");
    expect(read(project)).toBe(button("8", "Label"));
    write(project, button());
    writeFileSync(join(project, ".kui/button.json"), JSON.stringify({ version: "1", files: { [buttonTarget]: sha256(button()) } }));
    expect(await inTerminal("", "--yes")).toMatchObject({ exitCode: 0, answered: false });
  });
});

describe("single icons", () => {
  const search = (path: string) => item("icon/search", { "ui/components/icon/Search.kt": `package dev.kui.components.icon\nval search = "${path}"\n` }, { registryDependencies: ["icon"] });
  const release = (path: string, name = "search") => {
    publish([item("icon")]);
    writeFileSync(join(registry, "index.json"), JSON.stringify({ schemaVersion: 1, name: "r", version: "1", icons: { name: "Lucide", version: "1", count: 1 }, items: [item("icon")] }));
    mkdirSync(join(registry, "icon"));
    writeFileSync(join(registry, "icon/index.json"), JSON.stringify({ icons: { [name]: [] }, aliases: name === "search" ? {} : { search: name } }));
    writeFileSync(join(registry, `icon/${name}.json`), JSON.stringify({ ...search(path), name: `icon/${name}` }));
  };

  test("an unchanged icon is updated, an edited one is left, and a renamed one is named", async () => {
    release("M1");
    const project = makeProject(join(temp, "p"), { package: "com.example.app" });
    const svg = '<svg viewBox="0 0 24 24"><path d="M0 0L9 9"/></svg>';
    writeFileSync(join(project, "logo.svg"), svg);
    expect((await run(project, "add", "icon/search", "./logo.svg")).exitCode).toBe(0);
    // Nobody will ever publish a new version of the user's own drawing.
    expect(readdirSync(join(project, ".kui"), { recursive: true }).sort()).toEqual(["icon", "icon.json", join("icon", "search.json")]);
    release("M2");
    expect(await statuses(project)).toEqual({ icon: "same", "icon/search": "update" });
    expect((await run(project, "update", "icon/search")).exitCode).toBe(0);
    const target = "ui/components/icon/Search.kt";
    expect(read(project, target)).toContain('"M2"');
    edit(project, "M2", "mine", target);
    release("M3");
    expect((await run(project, "update")).exitCode).toBe(1);
    expect(read(project, target)).toContain('"mine"');
    release("M4", "magnifier");
    expect((await run(project, "update")).stdout).toContain("icon/search is called icon/magnifier now.");
    expect(read(project, target)).toContain('"mine"');
  });
});
