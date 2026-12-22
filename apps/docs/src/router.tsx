import { createRouter } from "@tanstack/react-router";
import { LoadError } from "@/components/site/load-error";
import { routeTree } from "./routeTree.gen";

export function getRouter() {
  return createRouter({
    routeTree,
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
