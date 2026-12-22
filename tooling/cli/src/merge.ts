/** Lines of `a` from `aStart` up to `aEnd` are replaced by those of `b` from `bStart` up to `bEnd`. */
export type Hunk = { aStart: number; aEnd: number; bStart: number; bEnd: number };

/** Beyond this many differing lines, what is left counts as one change. It keeps memory small for unrelated files. */
const maxEdits = 2_000;

/** Lines with their line ending, so that a missing one at the end of the file counts as a difference. */
export const splitLines = (text: string): string[] => (text === "" ? [] : text.split(/(?<=\n)/));

/** The shortest list of changes from `a` to `b` (Myers, "An O(ND) Difference Algorithm"). */
export function diffLines(a: string[], b: string[]): Hunk[] {
  let start = 0;
  while (start < a.length && start < b.length && a[start] === b[start]) start += 1;
  let aEnd = a.length;
  let bEnd = b.length;
  while (aEnd > start && bEnd > start && a[aEnd - 1] === b[bEnd - 1]) {
    aEnd -= 1;
    bEnd -= 1;
  }
  const n = aEnd - start;
  const m = bEnd - start;
  if (n === 0 && m === 0) return [];
  const whole: Hunk = { aStart: start, aEnd, bStart: start, bEnd };
  if (n === 0 || m === 0) return settle([whole], a, b);

  // furthest[k + offset] is the furthest x reached on the diagonal k = x - y.
  const limit = Math.min(n + m, maxEdits);
  const offset = limit + 1;
  const furthest = new Int32Array(2 * limit + 3);
  const trace: Int32Array[] = [];
  for (let d = 0; d <= limit; d += 1) {
    trace.push(furthest.slice(offset - d - 1, offset + d + 2));
    for (let k = -d; k <= d; k += 2) {
      const down = k === -d || (k !== d && furthest[offset + k - 1] < furthest[offset + k + 1]);
      let x = down ? furthest[offset + k + 1] : furthest[offset + k - 1] + 1;
      let y = x - k;
      while (x < n && y < m && a[start + x] === b[start + y]) {
        x += 1;
        y += 1;
      }
      furthest[offset + k] = x;
      if (x >= n && y >= m) return settle(backtrack(trace, d, n, m, start), a, b);
    }
  }
  return [whole];
}

function backtrack(trace: Int32Array[], edits: number, n: number, m: number, start: number): Hunk[] {
  const hunks: Hunk[] = [];
  let x = n;
  let y = m;
  for (let d = edits; d > 0; d -= 1) {
    const reached = (k: number) => trace[d]![k + d + 1]!;
    const k = x - y;
    const down = k === -d || (k !== d && reached(k - 1) < reached(k + 1));
    const beforeX = down ? reached(k + 1) : reached(k - 1);
    const beforeY = beforeX - (down ? k + 1 : k - 1);
    const next = hunks[0];
    const edit = { aStart: start + beforeX, aEnd: start + beforeX + (down ? 0 : 1), bStart: start + beforeY, bEnd: start + beforeY + (down ? 1 : 0) };
    if (next && next.aStart === edit.aEnd && next.bStart === edit.bEnd) {
      next.aStart = edit.aStart;
      next.bStart = edit.bStart;
    } else {
      hunks.unshift(edit);
    }
    x = beforeX;
    y = beforeY;
  }
  return hunks;
}

/**
 * Between equal lines, an added or removed block can sit in several places. Git takes the last one, and both sides of
 * a merge have to choose alike.
 */
function settle(hunks: Hunk[], a: string[], b: string[]): Hunk[] {
  const settled: Hunk[] = [];
  for (let index = hunks.length - 1; index >= 0; index -= 1) {
    let hunk = hunks[index]!;
    const next = settled[0];
    const [lines, from, to, end] =
      hunk.aStart === hunk.aEnd ? [b, hunk.bStart, hunk.bEnd, next?.bStart ?? b.length]
      : hunk.bStart === hunk.bEnd ? [a, hunk.aStart, hunk.aEnd, next?.aStart ?? a.length]
      : [a, 0, 0, 0];
    let by = 0;
    while (to + by < end && lines[from + by] === lines[to + by]) by += 1;
    hunk = { aStart: hunk.aStart + by, aEnd: hunk.aEnd + by, bStart: hunk.bStart + by, bEnd: hunk.bEnd + by };
    if (next && hunk.aEnd === next.aStart && hunk.bEnd === next.bStart) {
      settled[0] = { aStart: hunk.aStart, aEnd: next.aEnd, bStart: hunk.bStart, bEnd: next.bEnd };
    } else {
      settled.unshift(hunk);
    }
  }
  return settled;
}

/** How much two texts have in common, from 0 to 1. */
export function similarity(one: string, other: string): number {
  const a = splitLines(one);
  const b = splitLines(other);
  if (a.length + b.length === 0) return 1;
  const changed = diffLines(a, b).reduce((sum, hunk) => sum + hunk.aEnd - hunk.aStart + hunk.bEnd - hunk.bStart, 0);
  return 1 - changed / (a.length + b.length);
}

export type MergeResult = { text: string; conflicts: number };

const marker = { yours: "<<<<<<<", middle: "=======", update: ">>>>>>>" };

/** Whether a merge left something to decide in this file. */
export const hasConflictMarkers = (text: string): boolean =>
  /^<<<<<<< .*\n(?:(?!>>>>>>> ).*\n)*?=======\n(?:(?!>>>>>>> ).*\n)*?>>>>>>> /m.test(text);

/**
 * Applies the changes from `base` to `update` on top of the changes from `base` to `yours`. Where both changed the same
 * lines, or lines next to each other, in different ways, both versions stay in the text between conflict markers.
 */
export function merge3(base: string, yours: string, update: string, labels: { yours: string; update: string }): MergeResult {
  const lines = { base: splitLines(base), yours: splitLines(yours), update: splitLines(update) };
  const changes = [
    ...diffLines(lines.base, lines.yours).map((hunk) => ({ side: "yours" as const, hunk })),
    ...diffLines(lines.base, lines.update).map((hunk) => ({ side: "update" as const, hunk })),
  ].sort((one, other) => one.hunk.aStart - other.hunk.aStart || one.hunk.aEnd - other.hunk.aEnd);

  const output: string[] = [];
  let conflicts = 0;
  let done = 0;
  /** How many lines later than in `base` the same line is, on each side. */
  const shift = { yours: 0, update: 0 };

  for (let index = 0; index < changes.length; ) {
    const from = changes[index]!.hunk.aStart;
    let to = changes[index]!.hunk.aEnd;
    const start = { yours: from + shift.yours, update: from + shift.update };
    const sides = new Set<"yours" | "update">();
    while (index < changes.length && changes[index]!.hunk.aStart <= to) {
      const { side, hunk } = changes[index]!;
      sides.add(side);
      to = Math.max(to, hunk.aEnd);
      shift[side] += hunk.bEnd - hunk.bStart - (hunk.aEnd - hunk.aStart);
      index += 1;
    }
    output.push(...lines.base.slice(done, from));
    done = to;
    const mine = lines.yours.slice(start.yours, to + shift.yours);
    const theirs = lines.update.slice(start.update, to + shift.update);
    if (!sides.has("update") || same(mine, theirs)) output.push(...mine);
    else if (!sides.has("yours")) output.push(...theirs);
    else {
      conflicts += 1;
      // What is equal at both ends is not part of the question.
      let head = 0;
      while (head < mine.length && head < theirs.length && mine[head] === theirs[head]) head += 1;
      let tail = 0;
      while (tail < mine.length - head && tail < theirs.length - head && mine.at(-1 - tail) === theirs.at(-1 - tail)) tail += 1;
      output.push(
        ...mine.slice(0, head),
        `${marker.yours} ${labels.yours}\n`,
        ...closed(mine.slice(head, mine.length - tail)),
        `${marker.middle}\n`,
        ...closed(theirs.slice(head, theirs.length - tail)),
        `${marker.update} ${labels.update}\n`,
        ...mine.slice(mine.length - tail),
      );
    }
  }
  output.push(...lines.base.slice(done));
  return { text: output.join(""), conflicts };
}

const same = (one: string[], other: string[]) => one.length === other.length && one.every((line, index) => line === other[index]);

/** A marker needs a line of its own. */
const closed = (lines: string[]) => lines.map((line) => (line.endsWith("\n") ? line : `${line}\n`));

/** A unified diff without the two lines for the file names, or nothing when the texts are equal. */
export function unifiedDiff(before: string, after: string, context = 3): string[] {
  const a = splitLines(before);
  const b = splitLines(after);
  const hunks = diffLines(a, b);
  const output: string[] = [];
  const put = (sign: string, lines: string[]) => {
    for (const line of lines) {
      output.push(sign + line.replace(/\n$/, ""));
      if (!line.endsWith("\n")) output.push("\\ No newline at end of file");
    }
  };
  for (let index = 0; index < hunks.length; ) {
    let last = index;
    while (last + 1 < hunks.length && hunks[last + 1]!.aStart - hunks[last]!.aEnd <= 2 * context) last += 1;
    const lead = Math.min(context, hunks[index]!.aStart);
    const aFrom = hunks[index]!.aStart - lead;
    const bFrom = hunks[index]!.bStart - lead;
    const trail = Math.min(context, a.length - hunks[last]!.aEnd);
    const range = (from: number, to: number) => `${to === from ? from : from + 1}${to - from === 1 ? "" : `,${to - from}`}`;
    output.push(`@@ -${range(aFrom, hunks[last]!.aEnd + trail)} +${range(bFrom, hunks[last]!.bEnd + trail)} @@`);
    let at = aFrom;
    for (const hunk of hunks.slice(index, last + 1)) {
      put(" ", a.slice(at, hunk.aStart));
      put("-", a.slice(hunk.aStart, hunk.aEnd));
      put("+", b.slice(hunk.bStart, hunk.bEnd));
      at = hunk.aEnd;
    }
    put(" ", a.slice(at, at + trail));
    index = last + 1;
  }
  return output;
}
