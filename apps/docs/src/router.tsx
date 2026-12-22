import { createRouter, parseSearchWith, stringifySearchWith } from "@tanstack/react-router";
import { LoadError } from "@/components/site/load-error";
import { routeTree } from "./routeTree.gen";

export function getRouter() {
  return createRouter({
    routeTree,
    // Every value is text. As JSON, the color 866e00 is the number 866.
    parseSearch: parseSearchWith((value) => value),
    stringifySearch: stringifySearchWith(String),
    scrollRestoration: true,
    // `scroll-behavior: smooth` is for links within a page. A new page starts at its top.
    scrollRestorationBehavior: "instant",
    defaultPreload: "intent",
    defaultErrorComponent: LoadError,
  });
}

declare module "@tanstack/react-router" {
  interface Register {
    router: ReturnType<typeof getRouter>;
  }
}
