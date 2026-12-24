import { expect, test } from "bun:test";
import { execFileSync, spawnSync } from "node:child_process";
import { mkdirSync, mkdtempSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { dirname, join } from "node:path";
import { pathToFileURL } from "node:url";

// Real Git, including the two-parent merge and shallow history used by actions/checkout.
test("checks the working tree and the branch, and uses the base parent in PRs", () => {
  const dir = mkdtempSync(join(tmpdir(), "kui-changes-"));
  const repo = join(dir, "repo");
  const file = "apps/mobile/src/commonMain/kotlin/Example file.kt";
  const write = (path: string, text: string) => {
    mkdirSync(dirname(join(repo, path)), { recursive: true });
    writeFileSync(join(repo, path), text);
  };
  const git = (...args: string[]) => execFileSync("git", [
    "-c", "user.name=test", "-c", "user.email=test@example.com", "-c", "commit.gpgSign=false", ...args,
  ], { cwd: repo, encoding: "utf8" }).trim();
  const run = (cwd: string, ...args: string[]) => {
    const result = spawnSync(process.execPath, [join(import.meta.dir, "changed.ts"), ...args], { cwd, encoding: "utf8" });
    return { status: result.status, output: result.stdout + result.stderr };
  };
  try {
    write("README.md", "start");
    git("init", "-q", "-b", "main");
    git("add", ".");
    git("commit", "-qm", "start");
    expect(run(repo)).toMatchObject({ status: 1, output: expect.stringContaining("Fetch the base") });
    expect(run(repo, "--base", "main").status).toBe(0);
    git("update-ref", "refs/remotes/origin/main", "HEAD");
    expect(run(repo).output).toContain("0 changed");
    write("README.md", "unrelated");
    expect(run(repo)).toMatchObject({ status: 0, output: expect.stringContaining("1 changed") });
    git("checkout", "-qb", "branch");
    write(file, "import java.io.File");
    expect(run(repo)).toMatchObject({ status: 1, output: expect.stringContaining(`${file}:1`) });
    git("add", ".");
    expect(run(repo).status).toBe(1);
    git("commit", "-qm", "branch change");
    expect(run(repo).status).toBe(1);
    write(file, "expect class File");
    expect(run(repo).status).toBe(0);
    git("restore", file);
    git("checkout", "-q", "main");
    write("apps/mobile/src/commonMain/kotlin/Base.kt", "import android.os.Build");
    git("add", ".");
    git("commit", "-qm", "base advanced");
    git("merge", "-q", "--no-ff", "branch", "-m", "test merge");
    const shallow = join(dir, "pr");
    git("clone", "-q", "--depth=2", pathToFileURL(repo).href, shallow);
    const result = run(shallow, "--pr");
    expect(result.status).toBe(1);
    expect(result.output).toContain("java.io.File");
    expect(result.output).not.toContain("android.os.Build");
  } finally {
    rmSync(dir, { recursive: true, force: true });
  }
});
