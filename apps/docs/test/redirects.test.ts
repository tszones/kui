import { expect, test } from "bun:test";
import { createMemoryHistory, createRootRoute, createRoute, createRouter, parseSearchWith, stringifySearchWith } from "@tanstack/react-router";
import { Route } from "../src/routes/docs/introduction";
import { registryRootRedirect } from "../src/lib/registry-root";

/** A router with the same query parsing and writing as the site, and the page the old introduction address moves to. */
function router() {
  const root = createRootRoute();
  const docs = createRoute({ getParentRoute: () => root, path: "/docs/$" });
  return createRouter({
    routeTree: root.addChildren([docs]),
    history: createMemoryHistory({ initialEntries: ["/"] }),
    parseSearch: parseSearchWith((value) => value),
    stringifySearch: stringifySearchWith(String),
  });
}

/** The redirect that `/docs/introduction` throws, resolved to the address it sends the browser to. */
function movedIntroduction(search: Record<string, string>) {
  const beforeLoad = Route.options.beforeLoad;
  expect(typeof beforeLoad).toBe("function");
  let thrown: unknown;
  try {
    (beforeLoad as (context: { location: { search: Record<string, string> } }) => void)({ location: { search } });
  } catch (error) {
    thrown = error;
  }
  expect(thrown).toBeInstanceOf(Response);
  return (router() as unknown as { resolveRedirect: (redirect: Response) => Response }).resolveRedirect(thrown as Response);
}

test("the old /docs/introduction address keeps its query when it moves to /docs", () => {
  const moved = movedIntroduction({ utm_source: "juejin", utm_medium: "article", utm_campaign: "launch" });
  expect(moved.status).toBe(301);
  expect(moved.headers.get("location")).toBe("/docs?utm_source=juejin&utm_medium=article&utm_campaign=launch");
});

test("/docs/introduction without a query still moves to /docs", () => {
  const moved = movedIntroduction({});
  expect(moved.status).toBe(301);
  expect(moved.headers.get("location")).toBe("/docs");
});

test("the registry root sends people to its index and leaves the registry files alone", () => {
  for (const path of ["/r", "/r/"]) {
    const response = registryRootRedirect(path);
    expect(response?.status).toBe(301);
    expect(response?.headers.get("location")).toBe("/r/index.json");
  }
  for (const path of ["/r/index.json", "/r/button.json", "/r/history/index.json", "/r/history/abc.kt", "/docs", "/rr", "/"]) {
    expect(registryRootRedirect(path)).toBeUndefined();
  }
});
