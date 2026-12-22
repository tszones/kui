import { spawnSync } from "node:child_process";
import { createHash } from "node:crypto";

/** One content that a file has had. `date` and `change` are those of the commit that brought it. */
export type HistoryVersion = { sha256: string; date?: string; change?: string };
/** Item name -> target of a file -> its contents, oldest first. */
export type History = Record<string, Record<string, HistoryVersion[]>>;

type Item = { name: string; files: { path: string; target: string }[] };

export const sha256 = (content: string | Buffer) => createHash("sha256").update(content).digest("hex");

function git(cwd: string, args: string[], input?: string): Buffer {
  // Dates in UTC, so that they can be compared and do not depend on this machine.
  const result = spawnSync("git", args, { cwd, input, env: { ...process.env, TZ: "UTC0" }, maxBuffer: 1024 * 1024 * 1024 });
  if (result.error) throw result.error;
  if (result.status !== 0) throw new Error(`git ${args[0]} failed: ${result.stderr.toString().trim()}`);
  return result.stdout;
}

/** Contents by object id, all from one git process. */
function readBlobs(cwd: string, ids: string[]): Map<string, Buffer> {
  const output = git(cwd, ["cat-file", "--batch"], ids.map((id) => `${id}\n`).join(""));
  const blobs = new Map<string, Buffer>();
  let at = 0;
  for (const id of ids) {
    const end = output.indexOf("\n", at);
    const size = Number(output.toString("utf8", at, end).split(" ")[2]);
    if (!Number.isSafeInteger(size)) throw new Error(`git has no object ${id}`);
    blobs.set(id, output.subarray(end + 1, end + 1 + size));
    at = end + 1 + size + 1;
  }
  return blobs;
}

/**
 * Every content that a file of the registry has had in the commits up to HEAD. A deployed site is a
 * commit of main, so whatever anybody installed is in here, and it depends on nothing but the commit.
 */
export function readHistory(sourceRoot: string): { history: History; contents: Map<string, string> } {
  const top = git(sourceRoot, ["rev-parse", "--show-toplevel"]).toString().trim();
  if (git(top, ["rev-parse", "--is-shallow-repository"]).toString().trim() !== "false") {
    throw new Error("this clone has only the newest commits, and older versions come from the others. Run: git fetch --unshallow");
  }
  const prefix = git(sourceRoot, ["rev-parse", "--show-prefix"]).toString().trim().replace(/\/$/, "");
  const commits = git(top, ["log", "--topo-order", "--reverse", "--no-merges", "--date=format-local:%Y-%m-%dT%H:%M:%SZ", "--format=%H%x09%cd%x09%s", "HEAD", "--", prefix || "."])
    .toString().split("\n").filter(Boolean)
    .map((line) => {
      const [id, date, ...subject] = line.split("\t");
      return { id: id!, date: date!, change: subject.join(" ") };
    });

  const trees = commits.map(({ id }) => {
    const tree = new Map<string, string>();
    for (const entry of git(top, ["ls-tree", "-r", "-z", id, "--", prefix || "."]).toString().split("\0").filter(Boolean)) {
      const [info, path] = entry.split("\t");
      tree.set(prefix ? path!.slice(prefix.length + 1) : path!, info!.split(" ")[2]!);
    }
    return tree;
  });
  const isManifest = (path: string) => /^(registry\.json|theme\/item\.json|(components|screens)\/[^/]+\/item\.json)$/.test(path);
  const wanted = new Set<string>();
  for (const tree of trees) for (const [path, id] of tree) if (isManifest(path) || path.endsWith(".kt")) wanted.add(id);
  const blobs = readBlobs(top, [...wanted]);

  const history: History = {};
  const contents = new Map<string, string>();
  for (const [index, tree] of trees.entries()) {
    const { date, change } = commits[index]!;
    for (const item of itemsIn(tree, blobs, isManifest)) {
      for (const { path, target } of item.files) {
        const id = tree.get(path);
        // A commit between two others can be incomplete. Nothing was built from it.
        if (id) addVersion(history, contents, item.name, target, blobs.get(id)!.toString("utf8"), { date, change });
      }
    }
  }
  return { history, contents };
}

function itemsIn(tree: Map<string, string>, blobs: Map<string, Buffer>, isManifest: (path: string) => boolean): Item[] {
  return [...tree].filter(([path]) => isManifest(path)).flatMap(([, id]) => {
    let parsed: Partial<Item> & { items?: Item[] };
    try {
      parsed = JSON.parse(blobs.get(id)!.toString("utf8"));
    } catch {
      return [];
    }
    return parsed.items ?? (parsed.name && parsed.files ? [parsed as Item] : []);
  });
}

/** Adds what a file contains now. A content that comes back counts as the newest. */
export function addVersion(
  history: History,
  contents: Map<string, string>,
  item: string,
  target: string,
  content: string,
  commit: { date?: string; change?: string } = {},
): void {
  // The CLI ignores line endings when it looks for a version, so there is only one of each.
  const text = content.replaceAll("\r\n", "\n");
  const digest = sha256(text);
  const versions = ((history[item] ??= {})[target] ??= []);
  if (versions.at(-1)?.sha256 === digest) return;
  const before = versions.findIndex((version) => version.sha256 === digest);
  if (before >= 0) versions.splice(before, 1);
  versions.push({ sha256: digest, ...commit });
  contents.set(digest, text);
}

/** Whether git has any file of `directory`. A registry somewhere else has no history to read. */
export function isTracked(directory: string): boolean {
  const files = spawnSync("git", ["ls-files", "--", "."], { cwd: directory, encoding: "utf8" });
  return files.status === 0 && files.stdout !== "";
}
