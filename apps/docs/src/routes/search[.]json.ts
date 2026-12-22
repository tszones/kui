import { createFileRoute } from "@tanstack/react-router";
import { createFromSource } from "fumadocs-core/search/server";
import { pageIndex } from "@/lib/search";
import { source } from "@/lib/source";

const search = createFromSource(source, {
  buildIndex: async ({ url, data }) =>
    pageIndex({
      url,
      title: data.title ?? url,
      description: data.description,
      structuredData: typeof data.structuredData === "function" ? await data.structuredData() : data.structuredData,
    }),
});

// Prerendered into a static asset by `vite build`; the browser downloads it once and searches locally.
export const Route = createFileRoute("/search.json")({
  server: {
    handlers: {
      GET: () => search.staticGET(),
    },
  },
});
