import { Link } from "@tanstack/react-router";
import type { Node } from "fumadocs-core/page-tree";
import { useTreeContext } from "fumadocs-ui/contexts/tree";
import type { ReactNode } from "react";
import { previews, thumbnails } from "./previews";

const PREFIX = "/docs/components/";

function pages(nodes: Node[]): { url: string; name: ReactNode }[] {
  return nodes.flatMap((node) => {
    if (node.type === "folder") return pages(node.children);
    if (node.type !== "page" || !node.url.startsWith(PREFIX)) return [];
    return [{ url: node.url, name: node.name }];
  });
}

/** Every page under `content/docs/components`; new pages show up on their own. */
export function ComponentGrid() {
  const { full } = useTreeContext();
  return (
    <ul className="not-prose grid gap-4 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4">
      {pages(full.children).map(({ url, name }) => {
        const slug = url.slice(PREFIX.length);
        const Thumbnail = thumbnails[slug] ?? previews[slug];
        return (
          <li key={url} className="group relative overflow-hidden rounded-xl border transition-colors hover:border-foreground/25">
            <div inert className="flex h-40 items-center justify-center overflow-hidden border-b bg-subtle px-4">
              {Thumbnail ? <Thumbnail /> : null}
            </div>
            <Link to={url as string} className="block px-4 py-3 text-sm font-medium after:absolute after:inset-0 -outline-offset-2">
              {name}
            </Link>
          </li>
        );
      })}
    </ul>
  );
}
