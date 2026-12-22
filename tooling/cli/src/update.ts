import { existsSync } from "node:fs";
import { join, relative, sep } from "node:path";
import { configFileName, themeChange } from "./config";
import type { GradleProject } from "./gradle";
import { uncommittedFiles } from "./git";
import { adviseGradle } from "./guide";
import { type FileChange, tempName } from "./install";
import { merge3, unifiedDiff } from "./merge";
import { confirm } from "./prompt";
import { commitWithJournal, finishJournal, type ItemRecord, recordChanges, recordDirectory, recordPath, themeOriginalChange } from "./record";
import { isScreen } from "./registry";
import { quote } from "./runner";
import { desktopDirOf, type FileState, type FileStatus, inspectItems, installedNames, type ItemState, sourceDirectory, withDependencies, type Workspace } from "./state";
import { writeSource } from "./text";

export type UpdateContext = Workspace & {
  /** What starts this CLI, for commands in messages. */
  runner: string;
  /** The options of this run that a follow-up command needs too, such as `--registry`. */
  sharedOptions: string[];
  project: GradleProject | null;
};

const command = ({ runner, sharedOptions }: UpdateContext, name: string, items: string[] = []) =>
  [runner, name, ...items, ...sharedOptions.map(quote)].join(" ");

// Colors only reach a terminal, so what a pipe gets is plain text.
const colorful = Boolean(process.stdout.isTTY && !process.env.NO_COLOR && process.env.TERM !== "dumb");
const paint = (code: number) => (text: string) => (colorful ? `\u001b[${code}m${text}\u001b[0m` : text);
const color = { red: paint(31), green: paint(32), yellow: paint(33), cyan: paint(36), dim: paint(2), bold: paint(1) };

const count = (number: number, noun: string) => `${number} ${noun}${number === 1 ? "" : "s"}`;
const list = (names: string[]) => (names.length > 1 ? `${names.slice(0, -1).join(", ")} and ${names.at(-1)}` : names.join(""));
const hasUpdate = ({ status }: FileState) => status === "update" || status === "both" || status === "new";
const isPresent = (item: ItemState) => item.files.some(({ existing }) => existing);

/** The names to look at, or an error for one that is not installed. */
function chooseItems(context: UpdateContext, names: string[]): string[] {
  const installed = installedNames(context);
  const known = new Set(installed);
  const listed = new Set(context.source.index.items.map(({ name }) => name));
  const absent = names.filter((name) => !known.has(name));
  if (absent.length > 0) {
    const available = absent.filter((name) => listed.has(name) || name.startsWith("icon/"));
    throw new Error(
      `${list(absent)} ${absent.length > 1 ? "are" : "is"} not installed here.` +
        (available.length > 0 ? `\nTo install:\n  ${command(context, "add", available)}` : "") +
        `\nTo see what is installed:\n  ${command(context, "diff")}`,
    );
  }
  if (installed.length === 0) {
    throw new Error(
      `Nothing from Kui is in ${sourceDirectory(context.config) || "."}.\n` +
        `If it is somewhere else, change "sourceDir" in ${configFileName}. To install something:\n  ${command(context, "add", ["button"])}`,
    );
  }
  return names.length > 0 ? [...new Set(names)] : installed;
}

// --- diff -------------------------------------------------------------------

/** One word for an item, for programs. `kui diff` prints `describe`. */
type ItemStatus = Exclude<FileStatus, "new" | "removed"> | "gone";

function statusOf(item: ItemState): ItemStatus {
  if (!item.item) return "gone";
  const has = (...statuses: FileStatus[]) => item.files.some(({ status }) => statuses.includes(status));
  if (has("conflict")) return "conflict";
  if (has("missing")) return "missing";
  const edited = item.files.some((file) => file.edited && file.status !== "unknown");
  if (has("update", "both", "new")) return edited ? "both" : "update";
  if (edited) return "changed";
  return has("unknown") ? "unknown" : "same";
}

function describe(item: ItemState): string {
  if (!item.item) return color.yellow(item.renamed ? `now called ${item.renamed}` : "no longer in the registry");
  const has = (status: FileStatus) => item.files.some((file) => file.status === status);
  const words = [
    ...(has("conflict") ? [color.red("conflict to resolve")] : []),
    ...(item.files.some(hasUpdate) ? [color.cyan("update available")] : []),
    ...(has("changed") || has("both") ? [color.yellow("changed by you")] : []),
    ...(has("missing") ? [color.red(isPresent(item) ? "file missing" : "files missing")] : []),
    ...(has("removed") ? [color.yellow("old file left")] : []),
    ...(has("unknown") ? [color.yellow("version unknown")] : []),
  ];
  return words.join(", ") || color.dim("up to date");
}

const fileNotes: Record<FileStatus, string> = {
  same: "up to date",
  changed: "changed by you",
  update: "update available",
  both: "update available, changed by you",
  new: "new in this version",
  missing: "missing",
  conflict: "conflict to resolve",
  removed: "no longer part of it",
  unknown: "version unknown",
};

function noteOf(file: FileState): string {
  if (file.status === "missing" && file.movedTo) return `missing, and there is one like it at ${file.movedTo}`;
  if (file.status === "removed" && file.edited) return `${fileNotes.removed}, changed by you`;
  return file.reason ? `${fileNotes[file.status]}: ${file.reason}` : fileNotes[file.status];
}

export async function runDiff(context: UpdateContext, names: string[], json: boolean): Promise<void> {
  const chosen = chooseItems(context, names);
  const states = await inspectItems(context, chosen);
  if (json) {
    console.log(JSON.stringify(toJson(context, states, names.length > 0), null, 2));
    return;
  }
  if (names.length > 0) printDetails(context, states);
  else printOverview(context, states);
  printRecordNotes(context, states);
}

function printOverview(context: UpdateContext, states: ItemState[]): void {
  const width = Math.max(...states.map(({ name }) => name.length)) + 2;
  for (const item of states) {
    console.log(`${item.name.padEnd(width)}${describe(item)}`);
    if (!item.item) continue;
    // Only what needs a look. The names of files that just get replaced come with `kui update`.
    for (const file of item.files) {
      if (!["same", "update", "new"].includes(file.status)) console.log(`${" ".repeat(width)}${color.dim(`${file.displayPath.split("/").at(-1)}: ${noteOf(file)}`)}`);
    }
    for (const line of changeLines(item, 3)) console.log(`${" ".repeat(width)}${color.dim(line)}`);
  }
  const outdated = states.filter((item) => item.item && item.files.some(hasUpdate));
  const edited = states.filter((item) => item.item && item.files.some((file) => file.edited && file.status !== "unknown" && file.status !== "conflict"));
  console.log(`\n${count(states.length, "item")} installed, ${outdated.length} with updates, ${edited.length} changed by you.`);
  if (printUnresolved(states)) return;
  const interesting = outdated.length > 0 ? outdated : edited;
  if (interesting.length > 0) console.log(`\nTo see the changes:\n  ${command(context, "diff", [interesting[0]!.name])}`);
  if (outdated.length > 0) console.log(`To update and keep your changes:\n  ${command(context, "update")}`);
}

/** Titles of the newest changes. A date is a moment in UTC, of which the day is enough. */
function changeLines(item: ItemState, most: number): string[] {
  const newest = item.changes.slice(-most).reverse().map(({ date, change }) => [date?.slice(0, 10), change].filter(Boolean).join("  "));
  const more = item.changes.length - newest.length;
  return more > 0 ? [...newest, `and ${count(more, "earlier change")}`] : newest;
}

/** Where an earlier update is waiting for a decision. That comes before anything else. */
function printUnresolved(states: ItemState[]): boolean {
  const places = states.flatMap(({ files }) => files.filter(({ status }) => status === "conflict")).flatMap((file) => conflictPlaces(file.displayPath, file.source!.text));
  if (places.length > 0) console.log(`\nTo resolve:\n${places.join("")}${howToResolve}`);
  return places.length > 0;
}

const conflictPlaces = (path: string, text: string) =>
  text.split("\n").flatMap((line, index) => (line.startsWith("<<<<<<< ") ? [`  ${path}:${index + 1}\n`] : []));

function printDiff(title: string, path: string, before: { name: string; text: string }, after: { name: string; text: string }): void {
  console.log(`\n${color.bold(`# ${title}`)}`);
  console.log(color.bold(`--- ${path}\t(${before.name})`));
  console.log(color.bold(`+++ ${path}\t(${after.name})`));
  for (const line of unifiedDiff(before.text, after.text)) {
    console.log(line.startsWith("@@") ? color.cyan(line) : line.startsWith("+") ? color.green(line) : line.startsWith("-") ? color.red(line) : line);
  }
}

function printDetails(context: UpdateContext, states: ItemState[]): void {
  for (const [index, item] of states.entries()) {
    console.log(`${index > 0 ? "\n" : ""}${color.bold(item.name)}: ${describe(item)}`);
    for (const line of changeLines(item, 20)) console.log(color.dim(`  ${line}`));
    for (const file of item.files) {
      const { displayPath, status, source, base, latest } = file;
      if (status === "same") continue;
      const quiet = status === "new" || status === "missing" || status === "unknown" || status === "conflict" || status === "removed";
      if (quiet) console.log(`\n# ${displayPath}: ${noteOf(file)}`);
      if (source && base !== null && file.edited) {
        printDiff("Your changes", displayPath, { name: "installed", text: base }, { name: "yours", text: source.text });
      }
      if (latest && base !== null && base !== latest.text) {
        printDiff("The update", displayPath, { name: "installed", text: base }, { name: "update", text: latest.text });
      }
      // Without the version in between, the only thing to show is how the two differ.
      if (latest && base === null && source && status !== "conflict") {
        printDiff("Yours and the newest version", displayPath, { name: "yours", text: source.text }, { name: "newest", text: latest.text });
      }
    }
  }
  if (printUnresolved(states)) return;
  const outdated = states.filter((item) => item.files.some(hasUpdate)).map(({ name }) => name);
  if (outdated.length > 0) console.log(`\n# To update and keep your changes:\n#   ${command(context, "update", outdated)}`);
}

/** Says when the versions are a conclusion, and not what a record says. */
function printRecordNotes({ records }: UpdateContext, states: ItemState[]): void {
  const damaged = states.filter(({ name }) => records.damaged.has(name)).map(({ name }) => recordPath(name));
  if (damaged.length > 0) console.log(`\n# Could not read ${list(damaged)}, so the installed version was found by comparing files.`);
  const unrecorded = states.filter(({ name, recorded, item }) => item && !recorded && !records.damaged.has(name));
  if (unrecorded.length > 0) {
    console.log(`\n# ${unrecorded.length === states.length ? "There is no record of what was installed" : `There is no record of ${list(unrecorded.map(({ name }) => name))}`}, so the installed version was found by comparing files. The next update writes it to ${recordDirectory}/.`);
  }
  if (records.unfinished) console.log("\n# An update was interrupted. Run it again to finish it.");
}

function toJson({ source }: UpdateContext, states: ItemState[], details: boolean) {
  return {
    registry: source.root,
    version: source.index.version,
    items: states.map((item) => ({
      name: item.name,
      status: statusOf(item),
      ...(item.renamed ? { renamed: item.renamed } : {}),
      recorded: item.recorded,
      changes: item.changes.map(({ date, change }) => ({ date, change })),
      files: item.files.map((file) => {
        const diff = (before: string | null, after: string | undefined) =>
          before === null || after === undefined || before === after ? null : unifiedDiff(before, after).join("\n");
        return {
          path: file.displayPath,
          status: file.status,
          edited: file.edited,
          installed: file.installed,
          latest: file.latest?.sha256 ?? null,
          ...(file.movedTo ? { movedTo: file.movedTo } : {}),
          ...(file.reason ? { reason: file.reason } : {}),
          ...(details ? { yours: diff(file.base, file.source?.text), update: diff(file.base, file.latest?.text) } : {}),
        };
      }),
    })),
  };
}

// --- update -----------------------------------------------------------------

type Action = {
  kind: "update" | "merge" | "conflict" | "add";
  file: FileState;
  content: Buffer;
  conflicts: number;
  /** Lines with a conflict, as `path:line`, which a terminal can open. */
  places: string[];
};

function planFile(file: FileState): Action | null {
  const { status, latest, source, base } = file;
  if (!latest) return null;
  const write = (kind: Action["kind"], text: string, conflicts = 0): Action => ({
    kind,
    file,
    content: writeSource(text, source),
    conflicts,
    places: conflicts > 0 ? conflictPlaces(file.displayPath, text) : [],
  });
  if (status === "new") return write("add", latest.text);
  if (status === "update") return write("update", latest.text);
  if (status !== "both" || base === null || !source) return null;
  const merged = merge3(base, source.text, latest.text, { yours: "yours", update: "update from Kui" });
  return write(merged.conflicts > 0 ? "conflict" : "merge", merged.text, merged.conflicts);
}

/** What the records say after the update. A file that was left alone keeps its version. */
function nextRecords(context: UpdateContext, states: ItemState[]): Map<string, ItemRecord> {
  const next = new Map<string, ItemRecord>();
  for (const { name, item, files } of states) {
    if (!item || !files.some(({ existing, status }) => existing || status === "new")) continue;
    const record = new Map<string, string>();
    for (const file of files) {
      const version = file.status === "same" || planFile(file) ? file.latest!.sha256 : file.installed;
      if (version) record.set(file.target, version);
    }
    const before = context.records.items.get(name);
    const same = before && before.files.size === record.size && [...record].every(([target, version]) => before.files.get(target) === version);
    next.set(name, same && before.version ? before : { version: context.source.index.version, files: record });
  }
  return next;
}

export async function runUpdate(context: UpdateContext, names: string[], options: { dryRun: boolean; yes: boolean; interactive: boolean }): Promise<void> {
  const { projectRoot, source, records } = context;
  const { dryRun } = options;
  if (!dryRun) finishJournal(projectRoot, records);

  const everything = chooseItems(context, names);
  // Somebody made a screen into a page of their own app, so a new version of it is an offer and not an update.
  const screens = names.length > 0 ? [] : everything.filter((name) => source.index.items.some((item) => item.name === name && isScreen(item)));
  const chosen = everything.filter((name) => !screens.includes(name));
  // What an item needs is updated with it: the new version is made for the new version of that.
  const owners = new Map(source.index.items.flatMap((item) => item.files.map(({ target }) => [target, item.name] as const)));
  const parts = chosen.flatMap((name) => [...(records.items.get(name)?.files.keys() ?? [])].flatMap((target) => owners.get(target) ?? []));
  const installed = new Set(installedNames(context));
  let states = await inspectItems(context, withDependencies(source, [...chosen, ...parts]));
  // An item that somebody removed stays removed, and so does what only that item needs.
  const removed = new Set(states.filter((item) => installed.has(item.name) && !isPresent(item)).map(({ name }) => name));
  if (removed.size > 0) {
    const kept = new Set(withDependencies(source, [...chosen, ...parts].filter((name) => !removed.has(name))));
    states = states.filter(({ name }) => kept.has(name) || removed.has(name));
  }

  const unresolved = states.flatMap(({ files }) => files.filter(({ status }) => status === "conflict"));
  if (unresolved.length > 0) {
    throw new Error(
      `${unresolved.length > 1 ? "These files still have" : "This file still has"} conflict markers from an earlier merge:\n` +
        unresolved.flatMap(({ displayPath, source }) => conflictPlaces(displayPath, source!.text)).join("") +
        `Nothing was written. ${howToResolve} Then run this again:\n  ${command(context, "update", names)}`,
    );
  }

  const files = states.flatMap(({ files }) => files);
  const paths = new Map<string, string>();
  for (const { physicalPath, displayPath, item } of files) {
    const other = paths.get(physicalPath.toLowerCase());
    if (other !== undefined) throw new Error(`Registry items "${other}" and "${item}" both install ${displayPath}.`);
    paths.set(physicalPath.toLowerCase(), item);
  }
  const actions = files.flatMap((file) => planFile(file) ?? []);
  const left = files.filter((file) => file.status === "both" && file.base === null);

  printPlan(context, states, actions, left);
  const active = new Set(actions.map(({ file }) => file.item));
  const items = states.flatMap(({ item, name }) => (item && active.has(name) ? [item] : []));
  if (items.length > 0) {
    const dependencies = [...new Set(items.flatMap((item) => item.dependencies))];
    const advice = adviseGradle(projectRoot, context.project, context.module, dependencies, { ...source.index, items }, items.some(({ sourceSet }) => sourceSet === "desktop"));
    if (advice.requirements.length > 0) {
      console.log("\nThe new versions need this in your project:");
      for (const line of advice.requirements) console.log(`  - ${line}`);
    }
    if (advice.snippet.length > 0) {
      console.log(`\nAdd at the end of ${advice.buildFile}:\n`);
      for (const line of advice.snippet) console.log(`  ${line}`);
    }
  }

  const uncommitted = actions.length > 0 ? uncommittedFiles(projectRoot, directoriesOf(context, states)) : null;
  const dirty = actions.filter(({ file }) => file.existing && uncommitted?.has(file.displayPath));
  // Nobody would see the question, and git could not give back what was there before the merge.
  const atRisk = dirty.filter(({ kind }) => kind === "merge" || kind === "conflict");
  if (atRisk.length > 0 && !dryRun && !options.yes && !options.interactive) {
    const again = command(context, "update", names);
    throw new Error(
      `\nNothing was written. ${atRisk.length > 1 ? "These files have changes of yours that are" : "This file has changes of yours that are"} not committed to git, and there is no terminal to ask in:\n` +
        `${atRisk.map(({ file }) => `  ${file.displayPath}`).join("\n")}\n` +
        `Commit ${atRisk.length > 1 ? "them" : "it"} and run this again:\n  ${again}\nOr merge without a commit to go back to:\n  ${again} --yes`,
    );
  }
  if (dirty.length > 0) {
    console.log(`\nNot committed to git yet:\n${dirty.map(({ file }) => `  ${file.displayPath}`).join("\n")}`);
    console.log("Commit first if you want to be able to go back to them.");
  }

  const offered = screens.length > 0 ? (await inspectItems(context, screens)).filter(({ files }) => files.some(hasUpdate)).map(({ name }) => name) : [];
  if (offered.length > 0) {
    console.log(`\nThere is a new version of ${list(offered)}. A screen is yours to change, so it is only updated when you name it:\n  ${command(context, "update", offered)}`);
  }

  const next = nextRecords(context, states);
  const theme = states.find(({ name }) => name === "theme")?.item ?? undefined;
  const newConfig = context.config.theme === undefined ? null : themeChange(projectRoot, context.config.theme);
  const newRecords = [
    ...recordChanges(projectRoot, next),
    ...themeOriginalChange(projectRoot, next.get("theme"), theme, source.theme !== undefined),
    ...(newConfig ? [newConfig] : []),
  ];
  const conflicts = actions.filter(({ kind }) => kind === "conflict");
  if (dryRun) {
    console.log("\nDry run: no files were changed.");
  } else {
    if (actions.length > 0 && options.interactive && !options.yes && !(await confirm(`\nChange ${count(actions.length, "file")}?`))) {
      throw new Error("Cancelled. Nothing was written.");
    }
    const installs = new Map<FileChange, { item: string; target: string; installed: string }>();
    const changes = actions.map(({ file, content }) => {
      const change = { displayPath: file.displayPath, physicalPath: file.physicalPath, before: file.existing, content, temp: tempName() };
      installs.set(change, { item: file.item, target: file.target, installed: file.latest!.sha256 });
      return change;
    });
    if (changes.length + newRecords.length > 0) {
      commitWithJournal(projectRoot, source.index.version, [...changes, ...newRecords.map((change) => ({ ...change, temp: tempName() }))], installs);
    }
    if (actions.length > 0) {
      const done = (kind: Action["kind"]) => actions.filter((action) => action.kind === kind).length;
      const words = [
        [done("update"), "updated"],
        [done("merge"), "merged with your changes"],
        [done("conflict"), "with conflicts"],
        [done("add"), "added"],
      ] as const;
      console.log(`\nDone: ${words.filter(([number]) => number > 0).map(([number, word]) => `${number} ${word}`).join(", ")}.`);
    }
    if (newRecords.length > 0 && !records.exists) {
      console.log(`${actions.length > 0 ? "" : "\n"}The installed versions are now in ${recordDirectory}/. Commit it with your code.`);
    }
  }

  if (conflicts.length > 0) {
    throw new Error(
      `\nYou and Kui changed the same lines in ${count(conflicts.length, "file")}${dryRun ? ". The update would mark them" : ""}:\n` +
        conflicts.map(({ file, places }) => (dryRun ? `  ${file.displayPath}\n` : places.join(""))).join("") +
        (dryRun ? "" : `${howToResolve}${checks(context, states, " Then check the result:\n")}`),
    );
  }
  if (!dryRun && actions.length > 0) console.log(checks(context, states, "\nCheck the result:\n"));
  if (left.length > 0) throw new Error(`\n${count(left.length, "file")} could not be updated and ${left.length > 1 ? "were" : "was"} left as ${left.length > 1 ? "they are" : "it is"}.`);
}

const howToResolve = "Between <<<<<<< and >>>>>>> are your lines and the new ones. Keep what you want and delete the markers.";

/** `sourceDir`, and the directory of the components that only exist for the desktop if there are any. */
function directoriesOf(context: UpdateContext, states: ItemState[]): string[] {
  return [...new Set([sourceDirectory(context.config), ...states.flatMap(({ name }) => desktopDirOf(context, name) ?? [])])];
}

function checks(context: UpdateContext, states: ItemState[], title: string): string {
  const { projectRoot, project, module } = context;
  const lines: string[] = [];
  const directories = directoriesOf(context, states);
  if (uncommittedFiles(projectRoot, directories)) lines.push(`git diff ${directories.map((directory) => quote(directory || ".")).join(" ")}`);
  if (project && module?.kind) {
    // "./gradlew" also works in PowerShell and Git Bash. Only cmd needs the other slash, and has PROMPT.
    const wrapper = process.platform === "win32" && process.env.PROMPT && !process.env.MSYSTEM ? ".\\gradlew" : "./gradlew";
    const above = relative(projectRoot, project.root).split(sep).join("/");
    const task = module.kind === "android" ? "assembleDebug" : "assemble";
    const hasWrapper = existsSync(join(project.root, "gradlew"));
    const start = `${hasWrapper ? (above === "" ? wrapper : quote(`${above}/gradlew`)) : "gradle"}${above === "" ? "" : ` -p ${quote(above)}`}`;
    lines.push(`${start} ${module.path === ":" ? "" : module.path}:${task}`);
  }
  return lines.length > 0 ? title + lines.map((line) => `  ${line}`).join("\n") : "";
}

function printPlan(context: UpdateContext, states: ItemState[], actions: Action[], left: FileState[]): void {
  if (actions.length === 0) {
    const current = states.every((item) => ["same", "changed"].includes(statusOf(item)));
    console.log(current ? "Everything is up to date." : "There is nothing to change.");
  } else {
    const labels = { update: color.cyan("update  "), merge: color.green("merge   "), conflict: color.red("conflict"), add: color.cyan("add     ") };
    const notes = {
      update: () => "",
      merge: () => " (keeps your changes)",
      conflict: ({ conflicts }: Action) => ` (${count(conflicts, "place")} to resolve, the rest is merged)`,
      add: ({ file }: Action) => ` (new, for ${file.item})`,
    };
    for (const directory of directoriesOf(context, states)) {
      const prefix = directory && `${directory}/`;
      const inside = actions.filter(({ file }) => file.displayPath.startsWith(prefix));
      if (inside.length > 0) console.log(`In ${directory || "."}:`);
      for (const action of inside) console.log(`  ${labels[action.kind]}  ${action.file.displayPath.slice(prefix.length)}${color.dim(notes[action.kind](action))}`);
    }
  }

  const notes: string[] = [];
  for (const file of left) {
    notes.push(
      `${file.displayPath} has your changes, and this registry does not have the version they were made on. It cannot be merged and stays as it is. ` +
        `To compare:\n  ${command(context, "diff", [file.item])}`,
    );
  }
  for (const item of states) {
    if (!item.item) {
      notes.push(`${item.name} is ${item.renamed ? `called ${item.renamed} now` : "no longer in the registry"}. Its files stay as they are.`);
      continue;
    }
    const missing = item.files.filter(({ status }) => status === "missing");
    const moved = missing.filter(({ movedTo }) => movedTo);
    if (missing.length > 0 && moved.length === 0 && !isPresent(item)) {
      notes.push(`The files of ${item.name} are gone. If you removed it on purpose, delete ${recordPath(item.name)} too. To get it back:\n  ${command(context, "add", [item.name])}`);
    } else {
      for (const { displayPath, movedTo } of moved) {
        notes.push(`${displayPath} is at ${movedTo} now. An update only reaches files in their place, so that one stays as it is. To see what is new in it:\n  ${command(context, "diff", [item.name])}`);
      }
      const lost = missing.filter(({ movedTo }) => !movedTo);
      if (lost.length > 0) notes.push(`Missing and not put back: ${list(lost.map(({ displayPath }) => displayPath))}. To get ${lost.length > 1 ? "them" : "it"} back:\n  ${command(context, "add", [item.name])}`);
    }
    for (const file of item.files) {
      if (file.status === "removed") notes.push(`${file.displayPath} is no longer part of ${item.name}. Delete it if ${file.edited ? "you do not need your changes" : "nothing else uses it"}.`);
      if (file.status === "unknown") {
        notes.push(
          `${file.displayPath} stays as it is: ${file.reason}. To see the difference:\n  ${command(context, "diff", [item.name])}\n` +
            `To take the version of the registry, delete the file and run:\n  ${command(context, "add", [item.name])}`,
        );
      }
    }
  }
  // What is not part of this update and uses something that is.
  const active = new Set(actions.map(({ file }) => file.item));
  const seen = new Set(states.map(({ name }) => name));
  const others = installedNames(context).filter((name) => !seen.has(name) && withDependencies(context.source, [name]).some((needed) => active.has(needed)));
  if (others.length > 0) {
    notes.push(`${list(others)} also use${others.length > 1 ? "" : "s"} what changes here. If ${others.length > 1 ? "they do" : "it does"} not compile afterwards, update ${others.length > 1 ? "them" : "it"} too:\n  ${command(context, "update", others)}`);
  }
  for (const note of notes) console.log(`\n${note}`);
}
