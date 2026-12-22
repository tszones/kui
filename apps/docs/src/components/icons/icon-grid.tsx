import { type KeyboardEvent, type RefObject, useEffect, useLayoutEffect, useRef, useState } from "react";
import { cn } from "@/lib/cn";
import { IconSvg } from "./icon-svg";
import type { Icon } from "./search";

/** Every cell has this height, so that rows can be placed without measuring them. */
const ROW = 104;
/** Rows drawn above and below the window, for fast scrolling. */
const SPARE = 6;

const columnsClass = "grid grid-cols-3 sm:grid-cols-5 md:grid-cols-6 lg:grid-cols-8 xl:grid-cols-10";

type View = { columns: number; from: number; to: number };

function IconButton({ icon, onOpen, ...props }: { icon: Icon; onOpen: (name: string) => void } & Omit<React.ComponentProps<"button">, "children">) {
  return (
    <button
      type="button"
      onClick={() => onOpen(icon.name)}
      style={{ height: ROW }}
      {...props}
      className="flex w-full min-w-0 flex-col items-center justify-center gap-3 rounded-lg px-1.5 transition-colors hover:bg-accent -outline-offset-2"
    >
      <IconSvg shapes={icon.shapes} className="size-6 shrink-0" />
      <span className="w-full truncate text-center text-xs text-muted-foreground">{icon.name}</span>
    </button>
  );
}

/**
 * Icons in a grid that only draws the rows near the window. Tab stops at one icon; the arrow keys,
 * Home, End, Page Up, and Page Down move between them.
 *
 * `complete` is false while there are only the first icons: then it is a plain grid that the server
 * can draw without knowing how many columns there are.
 */
export function IconGrid({ icons, complete, onOpen, gridRef }: {
  icons: Icon[];
  complete: boolean;
  onOpen: (name: string) => void;
  gridRef: RefObject<HTMLDivElement | null>;
}) {
  const [view, setView] = useState<View>();
  const [active, setActive] = useState(0);
  const moved = useRef(false);

  // Another search starts again at its first icon.
  const [shown, setShown] = useState(icons);
  if (shown !== icons) {
    setShown(icons);
    setActive(0);
  }

  useLayoutEffect(() => {
    const grid = gridRef.current;
    if (!complete || !grid) return;
    const update = () => {
      const { top, width } = grid.getBoundingClientRect();
      if (width === 0) return;
      const columns = getComputedStyle(grid.querySelector("[data-columns]")!).gridTemplateColumns.split(" ").length;
      const from = Math.max(0, Math.floor(-top / ROW) - SPARE);
      const to = Math.max(0, Math.ceil((window.innerHeight - top) / ROW) + SPARE);
      setView((view) => (view && view.columns === columns && view.from === from && view.to === to ? view : { columns, from, to }));
    };
    update();
    const observer = new ResizeObserver(update);
    observer.observe(grid);
    window.addEventListener("scroll", update, { passive: true });
    window.addEventListener("resize", update);
    return () => {
      observer.disconnect();
      window.removeEventListener("scroll", update);
      window.removeEventListener("resize", update);
    };
  }, [complete, gridRef, icons]);

  useEffect(() => {
    if (!moved.current) return;
    moved.current = false;
    const button = gridRef.current?.querySelector<HTMLElement>(`[data-index="${active}"]`);
    button?.focus({ preventScroll: true });
    button?.scrollIntoView({ block: "nearest", behavior: "instant" });
  }, [active, gridRef]);

  function move(event: KeyboardEvent) {
    if (!view || event.ctrlKey || event.metaKey || event.altKey) return;
    const { columns } = view;
    const page = Math.max(1, Math.floor((window.innerHeight * 0.7) / ROW)) * columns;
    const steps: Record<string, number> = {
      ArrowRight: active + 1,
      ArrowLeft: active - 1,
      ArrowDown: active + columns,
      ArrowUp: active - columns,
      PageDown: active + page,
      PageUp: active - page,
      Home: 0,
      End: icons.length - 1,
    };
    const step = steps[event.key];
    if (step === undefined) return;
    event.preventDefault();
    const next = Math.min(icons.length - 1, Math.max(0, step));
    // Up and down stay in their column: at the edge there is nowhere to go.
    if (next === active || ((event.key === "ArrowUp" || event.key === "ArrowDown") && next !== step && Math.floor(next / columns) === Math.floor(active / columns))) return;
    moved.current = true;
    setActive(next);
  }

  if (!complete || !view) {
    return (
      <div ref={gridRef}>
        <div data-columns className={columnsClass}>
          {icons.slice(0, 120).map((icon) => (
            <IconButton key={icon.name} icon={icon} onOpen={onOpen} />
          ))}
        </div>
      </div>
    );
  }

  const { columns } = view;
  const rows = Math.ceil(icons.length / columns);
  const visible = new Set<number>();
  for (let row = view.from; row < Math.min(rows, view.to); row += 1) visible.add(row);
  // The one Tab stops at has to exist, wherever the page is scrolled to.
  if (icons.length > 0) visible.add(Math.floor(active / columns));

  return (
    <div
      ref={gridRef}
      // A grid without rows is not valid.
      {...(rows > 0 ? { role: "grid", "aria-label": "Icons", "aria-rowcount": rows, "aria-colcount": columns } : {})}
      onKeyDown={move}
      className="relative"
      style={{ height: rows * ROW }}
    >
      <div data-columns aria-hidden="true" className={cn(columnsClass, "invisible absolute inset-x-0 top-0")} />
      {[...visible].sort((a, b) => a - b).map((row) => (
        <div key={row} role="row" aria-rowindex={row + 1} className={cn(columnsClass, "absolute inset-x-0")} style={{ top: row * ROW }}>
          {icons.slice(row * columns, (row + 1) * columns).map((icon, column) => {
            const index = row * columns + column;
            return (
              <div key={icon.name} role="gridcell" aria-colindex={column + 1} className="min-w-0">
                <IconButton
                  icon={icon}
                  onOpen={onOpen}
                  data-index={index}
                  tabIndex={index === active ? 0 : -1}
                  onFocus={() => setActive(index)}
                />
              </div>
            );
          })}
        </div>
      ))}
    </div>
  );
}
