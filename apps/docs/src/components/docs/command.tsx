import { asMarkdown } from "fumadocs-core/server";
import { cn } from "@/lib/cn";
import type { VisitAction } from "@/lib/visits";
import { CopyButton } from "./copy-button";

/** A shell command on one line, such as `kui add button`. */
export function Command({ children, action, className }: { children: string; action?: VisitAction; className?: string }) {
  if (asMarkdown()) return <pre data-lang="bash">{children}</pre>;
  return (
    <div className={cn("not-prose my-4 flex items-center rounded-xl border bg-code py-1.5 pr-2 pl-4 font-mono text-[13px]", className)}>
      <code tabIndex={0} className="fd-scroll-container flex-1 overflow-x-auto py-1 whitespace-pre">
        <span aria-hidden="true" className="mr-2.5 text-muted-foreground select-none">$</span>
        {children}
      </code>
      <CopyButton text={children} label="Copy command" action={action} />
    </div>
  );
}
