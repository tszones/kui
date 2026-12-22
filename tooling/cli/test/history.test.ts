import { afterEach, beforeEach, describe, expect, test } from "bun:test";
import { createHash } from "node:crypto";
import { mkdirSync, mkdtempSync, readFileSync, readdirSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { dirname, join, resolve } from "node:path";
import { readHistory } from "../../history";
import { validateHistory } from "../src/registry";
import { repoRoot } from "./helpers";

const buildScript = resolve(import.meta.dir, "../../build-registry.ts");
const sha256 = (text: string) => createHash("sha256").update(text).digest("hex");

let temp: string;
let source: string;

const git = (...args: string[]) => {
  const result = Bun.spawnSync(
    ["git", "-c", "user.name=t", "-c", "user.email=t@example.com", "-c", "commit.gpgsign=false", "-c", "core.autocrlf=false", ...args],
    { cwd: temp, stdout: "pipe", stderr: "pipe" },
  );
  if (result.exitCode !== 0) throw new Error(result.stderr.toString());
  return result.stdout.toString().trim();
};

const write = (path: string, text: string) => {
  mkdirSync(dirname(join(source, path)), { recursive: true });
  writeFileSync(join(source, path), text);
};

const commit = (message: string) => {
  git("add", "-A");
  git("commit", "-q", "-m", message);
};

const manifest = (name: string, files: string[]) => ({
  name,
  title: name,
  description: name,
  type: "registry:ui",
  files: files.map((file) => ({ path: `components/${name}/files/${file}`, target: `ui/components/${name}/${file}` })),
});

function build(...args: string[]) {
  const out = join(temp, "out");
  const result = Bun.spawnSync(["bun", buildScript, "--source", source, "--out", out, ...args], { stdout: "pipe", stderr: "pipe" });
  return { exitCode: result.exitCode, stdout: result.stdout.toString(), stderr: result.stderr.toString(), out };
}

beforeEach(() => {
  temp = mkdtempSync(join(tmpdir(), "kui-history-"));
  source = join(temp, "registry");
  git("init", "-q");
  writeFileSync(join(temp, ".gitignore"), "out/\n");
  // The first layout: every item in registry.json.
  write("registry.json", JSON.stringify({ name: "r", version: "1", items: [manifest("a", ["A.kt", "Gone.kt"])] }));
  write("components/a/files/A.kt", "one\n");
  write("components/a/files/Gone.kt", "gone\n");
  commit("feat(a): first");
  write("components/a/files/A.kt", "two\n");
  commit("fix(a): second");
  // The layout of now, without one of the files.
  write("registry.json", JSON.stringify({ name: "r", version: "2" }));
  write("components/a/item.json", JSON.stringify(manifest("a", ["A.kt"])));
  rmSync(join(source, "components/a/files/Gone.kt"));
  commit("refactor(a): one file");
});

afterEach(() => rmSync(temp, { recursive: true, force: true }));

describe("the history of a registry", () => {
  test("has every version of every file, also of one that is gone, through a change of the layout", () => {
    const { exitCode, out } = build("--require-history");
    expect(exitCode).toBe(0);
    const history = validateHistory(JSON.parse(readFileSync(join(out, "history/index.json"), "utf8")), "test");
    const files = history.get("a")!;
    expect(files.get("ui/components/a/A.kt")!.map(({ sha256, change }) => [sha256, change])).toEqual([
      [sha256("one\n"), "feat(a): first"],
      [sha256("two\n"), "fix(a): second"],
    ]);
    expect(files.get("ui/components/a/Gone.kt")).toHaveLength(1);
    for (const text of ["one\n", "two\n", "gone\n"]) {
      expect(readFileSync(join(out, "history", `${sha256(text)}.kt`), "utf8")).toBe(text);
    }
  });

  test("a later build has all files of an earlier one", () => {
    const before = readdirSync(join(build().out, "history")).filter((name) => name.endsWith(".kt"));
    write("components/a/files/A.kt", "three\n");
    commit("feat(a): third");
    const after = new Set(readdirSync(join(build().out, "history")));
    expect(before.filter((name) => !after.has(name))).toEqual([]);
    expect(after.has(`${sha256("three\n")}.kt`)).toBe(true);
  });

  test("a version that comes back is the newest, and what is not committed is there too", () => {
    write("components/a/files/A.kt", "one\n");
    commit("revert(a): second");
    write("components/a/files/A.kt", "draft\n");
    const { out } = build();
    const history = validateHistory(JSON.parse(readFileSync(join(out, "history/index.json"), "utf8")), "test");
    expect(history.get("a")!.get("ui/components/a/A.kt")!.map((version) => [version.sha256, version.change])).toEqual([
      [sha256("two\n"), "fix(a): second"],
      [sha256("one\n"), "revert(a): second"],
      [sha256("draft\n"), undefined],
    ]);
  });

  test("a clone with only the newest commits is refused for the site", () => {
    const clone = join(temp, "out/clone");
    git("clone", "-q", "--depth=1", `file://${temp.replaceAll("\\", "/")}`, clone);
    source = join(clone, "registry");
    const required = build("--require-history", "--out", join(temp, "out/built"));
    expect(required.exitCode).toBe(1);
    expect(required.stderr).toContain("git fetch --unshallow");
  });
});

const shallow = Bun.spawnSync(["git", "rev-parse", "--is-shallow-repository"], { cwd: repoRoot }).stdout.toString().trim() !== "false";

// Somebody has these in a project. If one is missing, that project can no longer be updated.
test.skipIf(shallow)("the files that kui-kt 0.1.0 installed are still available", () => {
  const { contents } = readHistory(join(repoRoot, "registry"));
  for (const digest of [
    "fd611c52ceb7a3ef2a1dab3cef99bd55a19ed99727278faef676c3124d42fa35", // KuiButton.kt
    "53c152dc4f77745b019f1fe4dbe7ed0e56c62e7265e9f580b873b3f35690e764", // KuiButtonVariant.kt
    "16cbc88bc3db0a2f2e8f85e4a7bf28f170420f8a035227e4d1a8b6d72ccce530", // KuiButtonSize.kt
  ]) {
    expect(contents.has(digest)).toBe(true);
  }
}, 30_000);
