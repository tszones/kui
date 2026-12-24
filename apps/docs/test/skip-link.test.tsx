import { expect, test } from "bun:test";
import { readFileSync } from "node:fs";
import { resolve } from "node:path";
import { renderToStaticMarkup } from "react-dom/server";
import { SiteShell } from "../src/components/site/site-shell";
import { isDocsPage } from "../src/lib/site";

/** A page as `routes/__root__.tsx` renders it. */
const page = (pathname: string) =>
  renderToStaticMarkup(
    <SiteShell pathname={pathname} header={<header><a href="/">Kui</a></header>}>
      <main>Page</main>
    </SiteShell>,
  );

const docsPages = ["/docs", "/docs/components/button", "/docs/shadcn-for-compose"];
const otherPages = ["/", "/themes", "/screens", "/icons", "/docs-other"];

test("a docs page starts with the skip link, inside a landmark and before the header", () => {
  for (const pathname of docsPages) {
    const html = page(pathname);
    expect(isDocsPage(pathname)).toBe(true);
    expect(html.startsWith('<nav aria-label="Skip links"><a href="#nd-page"')).toBe(true);
    expect(html).toContain(">Skip to Content</a>");
    expect(html.indexOf('aria-label="Skip links"')).toBeLessThan(html.indexOf("<header>"));
  }
});

test("the skip link is out of sight until it has focus", () => {
  expect(page("/docs")).toContain("not-focus-visible:sr-only");
});

test("pages without a #nd-page have no skip link to it", () => {
  for (const pathname of otherPages) {
    const html = page(pathname);
    expect(isDocsPage(pathname)).toBe(false);
    expect(html).not.toContain('href="#nd-page"');
    expect(html.indexOf("<header>")).toBeGreaterThanOrEqual(0);
    expect(html.indexOf("<header>")).toBeLessThan(html.indexOf("<main>"));
  }
});

test("the skip link of Fumadocs, inside the docs grid, stays hidden", () => {
  const css = readFileSync(resolve(import.meta.dir, "../src/styles/app.css"), "utf8");
  const rule = css.match(/#nd-docs-layout > a\[href="#nd-page"\]\s*\{([^}]*)\}/);
  expect(rule?.[1]).toContain("display: none");
});
