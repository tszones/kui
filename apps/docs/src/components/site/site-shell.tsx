import { ArrowRight } from "lucide-react";
import type { ReactNode } from "react";
import { isDocsPage } from "@/lib/site";
import { SkipLink } from "./skip-link";

/**
 * Docs start with a skip link; the homepage starts with its AI setup strip. The header follows both.
 * The skip link comes first in the DOM so that it is the first Tab stop, and docs pages are the ones with the `#nd-page` it jumps to.
 */
export function SiteShell({ pathname, header, children }: { pathname: string; header: ReactNode; children: ReactNode }) {
  return (
    <>
      {isDocsPage(pathname) ? <SkipLink /> : null}
      {pathname === "/" ? (
        <aside aria-label="Connect Kui to AI" className="border-b bg-subtle">
          <a href="#connect" className="flex min-h-9 items-center justify-center gap-2 px-4 py-2 text-xs font-medium transition-colors hover:bg-accent">
            Build your shadcn site’s Android app with an AI agent <span className="text-muted-foreground">· MCP</span>
            <ArrowRight aria-hidden="true" className="size-3.5 shrink-0" />
          </a>
        </aside>
      ) : null}
      {header}
      {children}
    </>
  );
}
