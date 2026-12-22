import fontUrl from "@examples/app/Geist.ttf?url";
import appUrl from "@examples/app/kui-examples.wasm?url";
import skikoUrl from "@examples/app/skiko.wasm?url";

type App = typeof import("@examples/app/kui-examples.mjs");

/** Not in the Worker, which would otherwise carry the WebAssembly too. */
const importApp = import.meta.env.SSR ? undefined : () => import("@examples/app/kui-examples.mjs");

let app: Promise<App> | undefined;

/** Downloads the examples compiled to WebAssembly. Every preview on the site shares them, so this happens once. */
export function loadExamples(): Promise<App> {
  app ??= load().catch((error: unknown) => {
    app = undefined;
    throw error;
  });
  return app;
}

async function load() {
  if (!importApp) throw new Error("Live examples only run in the browser");
  // The module starts its WebAssembly while it is imported, and a browser never imports a module again after that failed.
  // With the files in the browser's cache first, a lost connection fails here instead, where trying again helps.
  const [font] = await Promise.all([download(fontUrl), download(appUrl), download(skikoUrl)]);
  const module = await importApp();
  module.start(new Int8Array(font));
  return module;
}

/** A new release of the site has removed the files that this page would load. Only loading the page again helps. */
export class ExamplesGone extends Error {}

async function download(url: string) {
  const response = await fetch(url);
  if (!response.ok) throw new (response.status === 404 ? ExamplesGone : Error)(`${url}: ${response.status}`);
  return response.arrayBuffer();
}
