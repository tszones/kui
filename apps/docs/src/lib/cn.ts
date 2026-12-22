import { extendTailwindMerge } from "tailwind-merge";

/** Without this, `rounded-full` would not replace `rounded-kui-md`. */
const twMerge = extendTailwindMerge({ extend: { theme: { radius: ["kui-sm", "kui-md", "kui-lg"] } } });

export function cn(...values: Array<string | false | null | undefined>) {
  return twMerge(values.filter(Boolean).join(" "));
}
