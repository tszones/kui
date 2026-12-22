import type { IconIndex } from "./registry";

/** How many letters to add, drop, replace, or swap with their neighbor to get from `a` to `b`. */
function distance(a: string, b: string): number {
  let beforeLast: number[] = [];
  let last = Array.from({ length: b.length + 1 }, (_, index) => index);
  for (let i = 1; i <= a.length; i += 1) {
    const row = [i];
    for (let j = 1; j <= b.length; j += 1) {
      const same = a[i - 1] === b[j - 1];
      row[j] = Math.min(last[j] + 1, row[j - 1] + 1, last[j - 1] + (same ? 0 : 1));
      if (i > 1 && j > 1 && a[i - 1] === b[j - 2] && a[i - 2] === b[j - 1]) {
        row[j] = Math.min(row[j], beforeLast[j - 2] + 1);
      }
    }
    beforeLast = last;
    last = row;
  }
  return last[b.length];
}

/** `ChevronDown`, `chevron_down`, and `chevron-down` are the same. */
const compact = (name: string) => name.toLowerCase().replace(/[^a-z0-9]/g, "");
const wordsOf = (name: string) =>
  name.replace(/([a-z])([A-Z])/g, "$1-$2").toLowerCase().split(/[^a-z0-9]+/).filter(Boolean);

/** 0 is the same name; from 100 on the two have nothing to do with each other. */
function score(typed: string, name: string): number {
  const [a, b] = [compact(typed), compact(name)];
  if (a === b) return 0;
  const edits = distance(a, b);
  if (edits <= Math.max(1, Math.floor(a.length / 4))) return 5 * edits;
  const typedWords = wordsOf(typed);
  const nameWords = wordsOf(name);
  const shared = typedWords.filter((word) => nameWords.includes(word)).length;
  if (shared === typedWords.length) return 12 + nameWords.length - shared;
  if (shared > 0 && typedWords.length > 1) return 30 - shared + nameWords.length;
  return 100;
}

function best(scores: Map<string, number>, count: number): string[] {
  // When only case or hyphens differ, there is nothing to choose from.
  const limit = [...scores.values()].includes(0) ? 1 : 100;
  return [...scores]
    .filter(([, value]) => value < limit)
    .sort(([a, left], [b, right]) => left - right || a.length - b.length || a.localeCompare(b))
    .slice(0, count)
    .map(([name]) => name);
}

export function suggestNames(typed: string, names: Iterable<string>, count = 3): string[] {
  return best(new Map([...names].map((name) => [name, score(typed, name)])), count);
}

/** Also finds an icon by its old names and its tags: `magnifier` gives `search`. */
export function suggestIcons(typed: string, { icons, aliases }: IconIndex, count = 5): string[] {
  const scores = new Map<string, number>();
  for (const [name, tags] of icons) {
    // The first tags describe an icon best, and the plain icon comes before its variants.
    const tag = tags.findIndex((value) => compact(value) === compact(typed));
    scores.set(name, Math.min(score(typed, name), tag < 0 ? 100 : 4 + Math.min(tag, 8) / 2 + 3 * (wordsOf(name).length - 1)));
  }
  for (const [name, target] of aliases) scores.set(target, Math.min(scores.get(target)!, score(typed, name) + 1));
  return best(scores, count);
}
