import { createFileRoute } from "@tanstack/react-router";
import { createFromSource } from "fumadocs-core/search/server";
import { source } from "@/lib/source";

/** Rows of API tables read as noise in results, so everything under "API Reference" is found by its headings only. */
const search = createFromSource(source, {
  buildIndex: async ({ url, data }) => {
    const { headings, contents } = typeof data.structuredData === "function" ? await data.structuredData() : data.structuredData;
    const start = headings.findIndex(({ id }) => id === "api-reference");
    const api = new Set(start < 0 ? [] : headings.slice(start).map(({ id }) => id));
    return {
      id: url,
      url,
      title: data.title ?? url,
      description: data.description,
      structuredData: { headings, contents: contents.filter(({ heading, table }) => !(table && heading && api.has(heading))) },
    };
  },
});

// Prerendered into a static asset by `vite build`; the browser downloads it once and searches locally.
export const Route = createFileRoute("/search.json")({
  server: {
    handlers: {
      GET: () => search.staticGET(),
    },
  },
});
