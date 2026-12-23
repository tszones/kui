import { expect, test } from "bun:test";
import { readFileSync } from "node:fs";
import { resolve } from "node:path";
import { createMemoryHistory, createRootRoute, createRouter, RouterProvider } from "@tanstack/react-router";
import { renderToStaticMarkup } from "react-dom/server";
import { SiteFooter } from "../src/components/site/site-footer";

test("the footer is a contentinfo landmark with the project links", async () => {
  const rootRoute = createRootRoute({ component: () => <SiteFooter /> });
  const router = createRouter({ routeTree: rootRoute, history: createMemoryHistory({ initialEntries: ["/"] }) });
  await router.load();
  const html = renderToStaticMarkup(<RouterProvider router={router} />);
  expect(html.startsWith('<footer class="border-t">')).toBe(true);
  expect(html.match(/<footer/g)?.length).toBe(1);
  for (const href of [
    "https://github.com/tszones/kui",
    "https://www.npmjs.com/package/kui-kt",
    "/llms.txt",
    "https://github.com/tszones/kui/blob/main/LICENSE",
    'href="/docs"',
    'href="/docs/components/button"',
  ]) expect(html).toContain(href);
});

test("the docs layout is the only place that adds a footer to docs pages", () => {
  const layout = readFileSync(resolve(import.meta.dir, "../src/routes/docs/route.tsx"), "utf8");
  expect(layout.match(/<SiteFooter \/>/g)?.length).toBe(1);
  expect(layout.indexOf("</DocsLayout>")).toBeLessThan(layout.indexOf("<SiteFooter />"));
  const page = readFileSync(resolve(import.meta.dir, "../src/routes/docs/$.tsx"), "utf8");
  expect(page).not.toContain("<SiteFooter");
  expect(page).not.toContain("<footer");
  // The footer has the subscribe form, so the page does not also link to it.
  expect(page).not.toContain("#subscribe");
});
