import { createFileRoute } from "@tanstack/react-router";
import { createFromSource } from "fumadocs-core/search/server";
import { source } from "@/lib/source";

const search = createFromSource(source);

// Prerendered into a static asset by `vite build`; the browser downloads it once and searches locally.
export const Route = createFileRoute("/search.json")({
  server: {
    handlers: {
      GET: () => search.staticGET(),
    },
  },
});
