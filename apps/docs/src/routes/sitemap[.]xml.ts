import { createFileRoute } from "@tanstack/react-router";
import { screens } from "@/lib/registry";
import { site } from "@/lib/site";
import { source } from "@/lib/source";

// Prerendered into a static asset by `vite build`, like the search index.
export const Route = createFileRoute("/sitemap.xml")({
  server: {
    handlers: {
      GET: () => {
        const urls = [site.url, `${site.url}/icons`, `${site.url}/themes`, `${site.url}/screens`, `${site.url}/pro`, ...screens.map(({ name }) => `${site.url}/screens/${name}`), `${site.url}/mcp`, `${site.url}/privacy`, `${site.url}/privacy/app`, ...source.getPages().map(({ url }) => `${site.url}${url}`)];
        // The build that made this file is the last time every URL on it was written.
        const lastmod = new Date().toISOString().slice(0, 10);
        const body = `<?xml version="1.0" encoding="UTF-8"?>\n<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">\n${urls.map((url) => `  <url><loc>${url}</loc><lastmod>${lastmod}</lastmod></url>\n`).join("")}</urlset>\n`;
        return new Response(body, { headers: { "content-type": "application/xml; charset=utf-8" } });
      },
    },
  },
});
