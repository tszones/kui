import type { ReactNode } from "react";
import { isDocsPage } from "@/lib/site";
import { SkipLink } from "./skip-link";

/**
 * The top of every page: the skip link, then the header, then the page.
 * The skip link comes first in the DOM so that it is the first Tab stop, and docs pages are the ones with the `#nd-page` it jumps to.
 */
export function SiteShell({ pathname, header, children }: { pathname: string; header: ReactNode; children: ReactNode }) {
  return (
    <>
      {isDocsPage(pathname) ? <SkipLink /> : null}
      {header}
      {children}
    </>
  );
}
