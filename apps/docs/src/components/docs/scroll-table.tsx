import { asMarkdown } from "fumadocs-core/server";
import { type HTMLAttributes, useEffect, useRef, useState } from "react";
import { cn } from "@/lib/cn";

/** Tables scroll sideways on narrow screens; the fade on an edge shows there is more in that direction. */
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
    element.addEventListener("scroll", measure, { passive: true });
    return () => {
      observer.disconnect();
      element.removeEventListener("scroll", measure);
    };
  }, []);

  const scrolls = edges.start || edges.end;
  const fade = "pointer-events-none absolute inset-y-0 w-14 from-background transition-opacity duration-200";
  return (
    <div className="relative my-6 overflow-hidden rounded-xl border">
      <div
        ref={ref}
        data-scroll-table=""
        className="fd-scroll-container overflow-x-auto -outline-offset-2"
        {...(scrolls ? { tabIndex: 0, role: "group", "aria-label": "Table, scrolls sideways" } : {})}
      >
        <table {...props} className={cn("kui-table", className)} />
      </div>
      <div aria-hidden="true" className={cn(fade, "left-0 bg-linear-to-r", edges.start ? "opacity-100" : "opacity-0")} />
      <div aria-hidden="true" data-fade-end="" className={cn(fade, "right-0 bg-linear-to-l", edges.end ? "opacity-100" : "opacity-0")} />
    </div>
  );
}
