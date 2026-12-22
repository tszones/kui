import { loader } from "fumadocs-core/source";
import { pageSchema } from "fumadocs-core/source/schema";
import { defineDocs } from "fumadocs-mdx/macro";
import { z } from "zod";

const docs = defineDocs({
  dir: "content/docs",
  docs: {
    // `heading` replaces the page title where the sidebar needs a shorter name.
    schema: pageSchema.extend({ heading: z.string().optional() }),
    // The Markdown version of a page. `lib/markdown.tsx` renders it.
    postprocess: { includeProcessedMarkdown: { output: "function", headingIds: false } },
  },
});

export const docsClient = docs.client();

export const source = loader(docs.toFumadocsSource(), {
  baseUrl: "/docs",
  // By title. By file name, `alert-dialog.mdx` is before `alert.mdx`.
  pageTree: { sort: { by: "name" } },
});
