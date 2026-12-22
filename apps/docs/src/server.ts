import handler from "@tanstack/react-start/server-entry";

export default {
  async fetch(request: Request) {
    // Existing registry files are static assets and never get here.
    if (new URL(request.url).pathname.startsWith("/r/")) {
      return Response.json({ error: "Not found" }, { status: 404, headers: { "access-control-allow-origin": "*", "cache-control": "no-store" } });
    }
    try {
      return await handler.fetch(request);
    } catch (error) {
      console.error("[kui-docs]", error);
      return new Response("Internal Server Error", {
        status: 500,
        headers: { "content-type": "text/plain; charset=utf-8" },
      });
    }
  },
};
