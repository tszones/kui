import { Link } from "@tanstack/react-router";
import { ArrowRight } from "lucide-react";
import tokens from "virtual:kui-tokens";
import type { CSSProperties } from "react";
import { previews, thumbnails } from "@/components/docs/previews";
import { cn } from "@/lib/cn";
import { components } from "@/lib/registry";

const channel = (hex: string, at: number) => Number.parseInt(hex.slice(at, at + 2), 16);
const luma = (hex: string) => channel(hex, 1) * 0.3 + channel(hex, 3) * 0.59 + channel(hex, 5) * 0.11;

/** The distinct colors of one appearance, from its background to its foreground. */
function palette(mode: "light" | "dark") {
  const colors = [...new Set(tokens.colors.map((color) => color[mode]))].sort((a, b) => luma(b) - luma(a));
  return mode === "light" ? colors : colors.reverse();
}

/** Every component in the registry, in one sheet; the last cell takes what is left of its row. */
export function Catalog() {
  const rest = (columns: number) => columns - (components.length % columns);
  return (
    <ul
      className="grid grid-cols-2 gap-px overflow-hidden rounded-xl border bg-border md:grid-cols-3 xl:grid-cols-4"
      style={{ "--rest-2": rest(2), "--rest-3": rest(3), "--rest-4": rest(4) } as CSSProperties}
    >
      {components.map(({ name, title }) => {
        const Thumbnail = thumbnails[name] ?? previews[name];
        return (
          <li key={name} className="group relative flex flex-col bg-background transition-colors hover:bg-subtle has-focus-visible:bg-subtle">
            <div inert className="flex h-36 items-center justify-center overflow-hidden px-3 pt-4 md:h-44">
              <div className="flex w-full justify-center max-sm:scale-90">{Thumbnail ? <Thumbnail /> : null}</div>
            </div>
            <Link
              to="/docs/$"
              params={{ _splat: `components/${name}` }}
              className="flex items-center justify-between px-4 pt-2 pb-3.5 text-sm font-medium -outline-offset-2 after:absolute after:inset-0"
            >
              {title}
              <ArrowRight aria-hidden="true" className="size-4 -translate-x-1 text-muted-foreground opacity-0 transition-[opacity,translate] group-hover:translate-x-0 group-hover:opacity-100 group-has-focus-visible:translate-x-0 group-has-focus-visible:opacity-100" />
            </Link>
          </li>
        );
      })}
      <li className="relative col-[span_var(--rest-2)] flex bg-background transition-colors hover:bg-subtle md:col-[span_var(--rest-3)] xl:col-[span_var(--rest-4)]">
        <Link
          to="/docs/$"
          params={{ _splat: "theming" }}
          className="flex w-full flex-col text-sm font-medium -outline-offset-2"
        >
          {(["light", "dark"] as const).map((mode) => (
            <span key={mode} aria-hidden="true" className={cn("min-h-12 flex-1", mode === "light" ? "flex dark:hidden" : "hidden dark:flex")}>
              {palette(mode).map((color) => (
                <span key={color} className="flex-1" style={{ backgroundColor: color }} />
              ))}
            </span>
          ))}
          <span className="flex items-center justify-between gap-3 px-4 pt-2 pb-3.5">
            One theme for all {components.length} components
            <ArrowRight className="size-4 shrink-0 text-muted-foreground" aria-hidden="true" />
          </span>
        </Link>
      </li>
    </ul>
  );
}
