/**
 * `/r` and `/r/` are the address of the registry that a person types. The file they want is its index, which the CLI
 * asks for as `/r/index.json` itself. Send them there; every other path under `/r/` is a static asset or not there.
 */
export function registryRootRedirect(pathname: string): Response | undefined {
  if (pathname !== "/r" && pathname !== "/r/") return undefined;
  return new Response(null, {
    status: 301,
    headers: {
      location: "/r/index.json",
      "access-control-allow-origin": "*",
      "cache-control": "public, max-age=300, stale-while-revalidate=86400",
    },
  });
}
