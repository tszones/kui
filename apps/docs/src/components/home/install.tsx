import run from "virtual:kui-cli-run";
import { FileCode2, Folder } from "lucide-react";
import { useEffect, useRef, useState } from "react";
import { cn } from "@/lib/cn";
import { kui } from "@/lib/cli";
import { SOURCE_DIR } from "@/lib/registry";

type Status = "write" | "skip" | "conflict";
const file = /^ {2}(write|skip|conflict) +(\S+)/;
const name = (path: string) => path.slice(path.lastIndexOf("/") + 1);

const views = [
  { label: "Add it", lines: run.add },
  { label: `Edit ${name(run.edited)}, add it again`, lines: run.again },
].map(({ label, lines }) => ({
  label,
  lines,
  files: lines.flatMap((line) => {
    const match = line.match(file);
    return match ? [{ status: match[1] as Status, path: match[2]!.replace(`${SOURCE_DIR}/`, "") }] : [];
  }),
}));

/** The files the run reported, grouped by folder. */
function folders(files: { status: Status; path: string }[]) {
  const groups = new Map<string, typeof files>();
  for (const entry of [...files].reverse()) {
    const folder = entry.path.slice(0, entry.path.lastIndexOf("/"));
    groups.set(folder, [entry, ...(groups.get(folder) ?? [])]);
  }
  return [...groups];
}

const marks: Record<Status, string> = { write: "new", skip: "same", conflict: "yours, kept" };

/** Output of the real CLI, captured by `vite-plugins/cli-run.ts` when the site is built. */
export function Install() {
  const [index, setIndex] = useState(0);
  const root = useRef<HTMLDivElement>(null);
  const { lines, files } = views[index]!;

  // The files slide into place the first time the section is seen and on every switch. They are readable from the start.
  useEffect(() => {
    const element = root.current!;
    if (window.matchMedia("(prefers-reduced-motion: reduce)").matches) return;
    const observer = new IntersectionObserver(
      ([entry]) => {
        if (!entry!.isIntersecting) return;
        observer.disconnect();
        element.querySelectorAll("[data-row]").forEach((row, order) =>
          row.animate([{ transform: "translateX(-1.25rem)", opacity: 0.4 }, { transform: "none", opacity: 1 }], {
            duration: 420,
            delay: order * 28,
            easing: "cubic-bezier(0.2, 0.8, 0.2, 1)",
            fill: "backwards",
          }),
        );
      },
      { threshold: 0.4 },
    );
    observer.observe(element);
    return () => observer.disconnect();
  }, [index]);

  return (
    <div ref={root} className="overflow-hidden rounded-xl border">
      <div role="group" aria-label="Run" className="flex gap-1 overflow-x-auto border-b p-1.5">
        {views.map(({ label }, at) => (
          <button
            key={label}
            type="button"
            aria-pressed={at === index}
            onClick={() => setIndex(at)}
            className="h-9 rounded-lg px-3 text-sm whitespace-nowrap text-muted-foreground transition-colors -outline-offset-2 hover:text-foreground aria-pressed:bg-secondary aria-pressed:font-medium aria-pressed:text-foreground"
          >
            {label}
          </button>
        ))}
      </div>
      <div className="grid lg:grid-cols-[minmax(0,1fr)_22rem]">
        <pre
          tabIndex={0}
          role="region"
          aria-label="Command output"
          className="overflow-x-auto bg-subtle p-4 font-mono text-xs leading-[1.375rem] text-muted-foreground -outline-offset-2 md:p-6 md:text-[13px]"
        >
          <span className="text-foreground">$ {kui(`add ${run.item}`)}</span>
          {"\n"}
          {lines.map((line, at) => (
            <span key={at} className={cn("block min-h-[1.375rem] w-max min-w-full", file.test(line) && "max-md:hidden", /^( {2}(write|conflict)|Done)/.test(line) && "text-foreground", line.startsWith("  conflict") && "bg-foreground/8 font-medium")}>
              {line}
            </span>
          ))}
        </pre>
        <div className="border-t p-4 font-mono text-[13px] leading-7 lg:border-t-0 lg:border-l lg:p-6">
          <p className="truncate text-xs leading-7 text-muted-foreground">{SOURCE_DIR}</p>
          {folders(files).map(([folder, entries]) => (
            <div key={folder}>
              <p data-row className="flex items-center gap-2">
                <Folder aria-hidden="true" className="size-3.5 text-muted-foreground" />
                {folder}
              </p>
              <ul>
                {entries.map(({ path, status }) => (
                  <li key={path} data-row className={cn("ml-5 flex items-center gap-2 rounded-md", status === "conflict" && "-mr-2 bg-foreground pr-2 pl-1 text-background", status === "skip" && "text-muted-foreground")}>
                    <FileCode2 aria-hidden="true" className="size-3.5 shrink-0 opacity-60" />
                    {name(path)}
                    <span className={cn("ml-auto text-xs", status !== "conflict" && "text-muted-foreground")}>{marks[status]}</span>
                  </li>
                ))}
              </ul>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}
