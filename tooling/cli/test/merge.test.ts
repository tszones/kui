import { describe, expect, test } from "bun:test";
import { diffLines, hasConflictMarkers, merge3, similarity, splitLines, unifiedDiff } from "../src/merge";

const labels = { yours: "yours", update: "update" };
const text = (...lines: string[]) => lines.map((line) => `${line}\n`).join("");
const merge = (base: string, yours: string, update: string) => merge3(base, yours, update, labels);

describe("merge3", () => {
  const base = text("a", "b", "c", "d", "e", "f", "g");

  test("keeps changes in different places from both sides", () => {
    const yours = text("a", "mine", "c", "d", "e", "f", "g");
    const update = text("a", "b", "c", "d", "e", "new", "f", "g");
    expect(merge(base, yours, update)).toEqual({ text: text("a", "mine", "c", "d", "e", "new", "f", "g"), conflicts: 0 });
  });

  test("the same change on both sides is no conflict", () => {
    const both = text("a", "B", "c", "d", "e", "f", "g");
    expect(merge(base, both, both)).toEqual({ text: both, conflicts: 0 });
  });

  test("different changes to one line keep both, in the markers that editors know", () => {
    const result = merge(base, text("a", "mine", "c", "d", "e", "f", "g"), text("a", "new", "c", "d", "e", "f", "g"));
    expect(result.conflicts).toBe(1);
    expect(result.text).toBe(text("a", "<<<<<<< yours", "mine", "=======", "new", ">>>>>>> update", "c", "d", "e", "f", "g"));
    expect(hasConflictMarkers(result.text)).toBe(true);
  });

  test("a deleted line that the update changed is a conflict", () => {
    const result = merge(base, text("a", "c", "d", "e", "f", "g"), text("a", "new", "c", "d", "e", "f", "g"));
    expect(result).toEqual({ text: text("a", "<<<<<<< yours", "=======", "new", ">>>>>>> update", "c", "d", "e", "f", "g"), conflicts: 1 });
  });

  test("a file without a line ending at the end keeps its markers on lines of their own", () => {
    const result = merge("a\nb", "a\nmine", "a\nnew");
    expect(result.text).toBe("a\n<<<<<<< yours\nmine\n=======\nnew\n>>>>>>> update\n");
  });

  test("ordinary code is not taken for markers", () => {
    expect(hasConflictMarkers("// =======\nval a = b shl 7\n=======\n")).toBe(false);
    expect(hasConflictMarkers("<<<<<<< only one\n")).toBe(false);
  });

  // Small alphabets make many equal lines, which is where alignment goes wrong.
  test("laws that hold for any three files", () => {
    let seed = 1;
    const random = (below: number) => {
      seed = (seed * 1_103_515_245 + 12_345) & 0x7fffffff;
      return (seed >> 8) % below;
    };
    const file = () => Array.from({ length: random(12) }, () => `${"abcd"[random(4)]}\n`).join("") + (random(6) === 0 ? "z" : "");
    for (let round = 0; round < 20_000; round += 1) {
      const [base, yours, update] = [file(), file(), file()];
      const what = JSON.stringify({ base, yours, update });

      // A diff leads from one text to the other.
      const from = splitLines(base);
      const to = splitLines(yours);
      const rebuilt: string[] = [];
      let at = 0;
      for (const hunk of diffLines(from, to)) {
        rebuilt.push(...from.slice(at, hunk.aStart), ...to.slice(hunk.bStart, hunk.bEnd));
        at = hunk.aEnd;
      }
      if ([...rebuilt, ...from.slice(at)].join("") !== yours) throw new Error(`diff: ${what}`);

      // Without a change on one side, the other side wins.
      if (merge(base, yours, base).text !== yours || merge(base, base, update).text !== update) throw new Error(`one side: ${what}`);

      const result = merge(base, yours, update);
      if (result.conflicts > 0 !== hasConflictMarkers(result.text)) throw new Error(`markers: ${what}`);
      // Whoever comes first, the answer is the same.
      if (result.conflicts !== merge(base, update, yours).conflicts) throw new Error(`order: ${what}`);
      // After a kill the same update runs again, on files that already have it.
      const again = merge(base, result.text, update);
      if (result.conflicts === 0 && again.conflicts === 0 && again.text !== result.text) throw new Error(`again: ${what}`);
    }
  });

  test("unrelated files of thousands of lines take no time", () => {
    const lines = (word: string) => Array.from({ length: 8_000 }, (_, index) => `${word} ${index}\n`).join("");
    const started = performance.now();
    expect(merge(lines("base"), lines("mine"), lines("new")).conflicts).toBe(1);
    expect(similarity(lines("a"), lines("b"))).toBe(0);
    expect(performance.now() - started).toBeLessThan(5_000);
  });
});

test("unifiedDiff writes what patch reads", () => {
  expect(unifiedDiff(text("a", "b", "c", "d", "e", "f", "g", "h", "i", "j"), `${text("a", "B", "c", "d", "e", "f", "g", "h", "i")}J`)).toEqual([
    "@@ -1,5 +1,5 @@", " a", "-b", "+B", " c", " d", " e",
    "@@ -7,4 +7,4 @@", " g", " h", " i", "-j", "+J", "\\ No newline at end of file",
  ]);
  expect(unifiedDiff("", text("a"))).toEqual(["@@ -0,0 +1 @@", "+a"]);
  expect(unifiedDiff(text("a"), text("a"))).toEqual([]);
});
