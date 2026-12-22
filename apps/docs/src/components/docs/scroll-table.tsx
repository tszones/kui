import { asMarkdown } from "fumadocs-core/server";
import { createContext, type FocusEvent, type HTMLAttributes, useEffect, useRef, useState } from "react";
import { cn } from "@/lib/cn";

/** Whether something is in a table, where long code may wrap in more places. */
export const InTable = createContext(false);

/** Moves a link that got the focus from the keyboard out from under the first column. */
function uncover({ currentTarget: frame, target }: FocusEvent<HTMLElement>) {
  if (target === frame || !target.matches(":focus-visible")) return;
  // The browser scrolls first, and only as far as a part of the link is in the frame.
  requestAnimationFrame(() => {
    const column = target.closest("tr")?.cells[0];
    const covered = column && !column.contains(target) ? column.getBoundingClientRect().right + 8 - target.getBoundingClientRect().left : 0;
    if (covered > 0) frame.scrollLeft -= covered;
  });
}

/** Tables scroll sideways on narrow screens. The first column stays in view, and the fade shows that there is more. */
export function ScrollTable({ className, ...props }: HTMLAttributes<HTMLTableElement>) {
  if (asMarkdown()) return <table>{props.children}</table>;
  const ref = useRef<HTMLDivElement>(null);
  const [edges, setEdges] = useState({ start: false, end: false });

  useEffect(() => {
    const element = ref.current;
    if (!element) return;
    const measure = () => {
      const start = element.scrollLeft > 1;
      const end = element.scrollLeft + element.clientWidth < element.scrollWidth - 1;
      setEdges((prev) => (prev.start === start && prev.end === end ? prev : { start, end }));
    };
    measure();
    const observer = new ResizeObserver(measure);
    observer.observe(element);
    observer.observe(element.firstElementChild!);
    element.addEventListener("scroll", measure, { passive: true });
    return () => {
      observer.disconnect();
      element.removeEventListener("scroll", measure);
    };
  }, []);

  const scrolls = edges.start || edges.end;
  return (
    <div className="relative my-6 overflow-hidden rounded-xl border">
      <div
        ref={ref}
        data-scroll-table=""
        data-scrolled={edges.start || undefined}
        className="fd-scroll-container overflow-x-auto -outline-offset-2"
        onFocus={uncover}
        {...(scrolls ? { tabIndex: 0, role: "group", "aria-label": "Table, scrolls sideways" } : {})}
      >
        <InTable value={true}>
          <table {...props} className={cn("kui-table", className)} />
        </InTable>
      </div>
      <div
        aria-hidden="true"
        className={cn(
          "pointer-events-none absolute inset-y-0 right-0 w-14 bg-linear-to-l from-background transition-opacity duration-200",
          edges.end ? "opacity-100" : "opacity-0",
        )}
      />
    </div>
  );
}
