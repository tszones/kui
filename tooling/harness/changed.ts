import { execFileSync, spawnSync } from "node:child_process";
import { existsSync, readFileSync } from "node:fs";
import { check, inputs, type Sources } from "./rules";

function git(...args: string[]) {
  return execFileSync("git", args, { encoding: "utf8", maxBuffer: 32 * 1024 * 1024 });
}

const names = (output: string) => output.split("\0").filter(Boolean);

export function changes(ref: string) {
  // On a PR the checkout is the test merge. Its first parent is available even at depth two.
  const base = git("merge-base", "--", ref, "HEAD").trim();
  const untracked = names(git("ls-files", "--others", "--exclude-standard", "-z"));
  const paths = new Set([...names(git("diff", "--no-renames", "--name-only", "-z", base, "--")), ...untracked]);
  return { base, paths };
}

function snapshots(base: string, paths: Set<string>) {
  // A manifest-only change can break an unchanged consumer. Reuse unchanged inputs in both views.
  const before: Sources = new Map();
  const after: Sources = new Map();
  const tracked = new Set(names(git("ls-tree", "-r", "--name-only", "-z", base)));
  for (const path of new Set([...tracked, ...paths])) {
    if (!inputs(path)) continue;
    const current = existsSync(path) ? readFileSync(path, "utf8") : undefined;
    if (current !== undefined) after.set(path, current);
    if (tracked.has(path)) before.set(path, paths.has(path) ? git("show", `${base}:${path}`) : current!);
  }
  return { before, after };
}

function run(...args: string[]) {
  console.log(`bun ${args.join(" ")}`);
  const result = spawnSync(process.execPath, args, { stdio: "inherit" });
  if (result.error) throw result.error;
  if (result.status !== 0) process.exitCode = 1;
}

function main(args: string[]) {
  const ci = args.length === 1 && args[0] === "--pr";
  if (args.length && !ci && !(args.length === 2 && args[0] === "--base" && args[1])) {
    throw new Error("Use bun run harness:changed [--base <ref> | --pr]");
  }
  const ref = ci ? "HEAD^1" : args[1] ?? "origin/main";
  let diff: ReturnType<typeof changes>;
  try {
    diff = changes(ref);
  } catch (error) {
    throw new Error(`Cannot compare with ${ref}. Fetch the base and its history or supply --base <ref>. ${error}`);
  }
  const { paths, base } = diff;
  console.log(`Comparing ${base.slice(0, 12)} (${ref}) with the working tree, including untracked files: ${paths.size} changed.`);
  const touches = (match: RegExp) => [...paths].some((path) => match.test(path));
  if ([...paths].some(inputs)) {
    const { before, after } = snapshots(base, paths);
    for (const issue of check(before, after)) {
      console.error(`${issue.level} ${issue.path}:${issue.line} ${issue.message}`);
      if (issue.level === "error") process.exitCode = 1;
    }
  } else {
    console.log("No changes to shared Kotlin, its build or registry manifests.");
  }
  if (touches(/^(tooling\/harness\/|package\.json$|\.github\/workflows\/ci\.yml$)/)) run("test", "tooling/harness");
  // The following steps of the PR job already run sync, build and the entire CLI suite.
  if (ci) return;
  const registry = touches(/^(core\/ui\/src\/.*Main\/|examples\/src\/commonMain\/|registry\/|tooling\/(?:icons\/|(?:sync|build)-registry\.ts))/);
  const cli = touches(/^tooling\/(cli\/|history\.ts)/);
  if (registry) run("run", "check:registry");
  if (registry || cli || touches(/^(templates\/|tooling\/android-starter\/|apps\/docs\/(?:content\/docs\/shadcn-for-compose\.mdx|src\/routes\/index\.tsx))/)) {
    const tests = ["android-starter", "template"];
    if (registry || cli) tests.push("screens", "registry-distribution", "update");
    run("test", "--timeout", "30000", ...tests.map((name) => `tooling/cli/test/${name}.test.ts`));
  }
}

if (import.meta.main) main(process.argv.slice(2));
