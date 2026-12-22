export type Icon = {
  name: string;
  /** The elements inside `<svg>`, from Lucide at build time. */
  shapes: string;
  tags: string[];
  /** Flips in right-to-left layouts. */
  mirrored?: boolean;
};

export type IconSet = { icons: Icon[]; aliases: Record<string, string> };

/** How well one word fits an icon: 0 is its name, higher is worse, undefined is not at all. */
function rank(word: string, { name, tags }: Icon, oldNames: string[] | undefined): number | undefined {
  const flat = name.replaceAll("-", "");
  if (name === word || flat === word) return 0;
  if (oldNames?.includes(word)) return 1;
  if (name.startsWith(`${word}-`)) return 2;
  if (`-${name}-`.includes(`-${word}-`)) return 2.5;
  // Lucide lists the closest tags first.
  const tag = tags.indexOf(word);
  if (tag >= 0) return 3 + Math.min(tag, 9) / 10;
  if (name.startsWith(word) || flat.startsWith(word)) return 4;
  if (name.includes(`-${word}`)) return 5;
  if (oldNames?.some((old) => old.startsWith(word))) return 6;
  if (tags.some((tag) => tag.startsWith(word) || tag.includes(` ${word}`))) return 7;
  // One or two letters are inside almost everything.
  return word.length > 2 && (name.includes(word) || flat.includes(word)) ? 8 : undefined;
}

/** Icons that fit every word of `query`, by name, old name, and tag. The best ones come first. */
export function searchIcons({ icons, aliases }: IconSet, query: string): Icon[] {
  const text = query.trim().replace(/([a-z])([A-Z])/g, "$1-$2").toLowerCase().replace(/^icon\//, "");
  if (text === "") return icons;
  const oldNames = new Map<string, string[]>();
  for (const [old, name] of Object.entries(aliases)) oldNames.set(name, [...(oldNames.get(name) ?? []), old]);
  const whole = text.replace(/[\s_]+/g, "-");
  const words = text.split(/[\s_-]+/).filter(Boolean);
  return icons
    .map((icon) => {
      const old = oldNames.get(icon.name);
      if (icon.name === whole || old?.includes(whole)) return { icon, score: -1 };
      const ranks = words.map((word) => rank(word, icon, old));
      const score = ranks.reduce<number | undefined>((sum, value) => (sum === undefined || value === undefined ? undefined : sum + value), 0);
      return { icon, score };
    })
    .filter((entry): entry is { icon: Icon; score: number } => entry.score !== undefined)
    .sort((a, b) => a.score - b.score || a.icon.name.length - b.icon.name.length || (a.icon.name < b.icon.name ? -1 : 1))
    .map(({ icon }) => icon);
}
