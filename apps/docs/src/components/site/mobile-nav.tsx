import { Dialog } from "@base-ui/react/dialog";
import { Link } from "@tanstack/react-router";
import type { Node, Root } from "fumadocs-core/page-tree";
import { Menu, X } from "lucide-react";
import { useEffect, useState } from "react";
import { cn } from "@/lib/cn";
import { site } from "@/lib/site";
import { Logo } from "./logo";
import { iconButton } from "./site-header";

/** The list is longer than a phone screen, so it opens at the current page. */
const reveal = (link: HTMLAnchorElement | null) => link?.scrollIntoView({ block: "center", behavior: "instant" });

function NavNodes({ nodes, pathname, onSelect }: { nodes: Node[]; pathname: string; onSelect: () => void }) {
  return nodes.map((node, index) => {
    if (node.type === "separator") {
      return <p key={index} className="mt-6 mb-1 px-3 text-sm font-medium first:mt-0">{node.name}</p>;
    }
    if (node.type === "folder") {
      return <NavNodes key={index} nodes={node.children} pathname={pathname} onSelect={onSelect} />;
    }
    const active = pathname === node.url;
    return (
      <Link
        key={node.url}
        ref={active ? reveal : undefined}
        to={node.url as string}
        activeOptions={{ exact: true }}
        onClick={onSelect}
        aria-current={active ? "page" : undefined}
        className={cn("block rounded-lg px-3 py-2 text-[15px]", active ? "bg-secondary font-medium" : "text-muted-foreground hover:text-foreground")}
      >
        {node.name}
      </Link>
    );
  });
}

export function MobileNav({ tree, pathname }: { tree: Root; pathname: string }) {
  const [open, setOpen] = useState(false);

  // The drawer only exists below `md`; do not leave the page locked behind it after a resize.
  useEffect(() => {
    const wide = window.matchMedia("(width >= 48rem)");
    const close = () => wide.matches && setOpen(false);
    wide.addEventListener("change", close);
    return () => wide.removeEventListener("change", close);
  }, []);

  return (
    <Dialog.Root open={open} onOpenChange={setOpen}>
      <Dialog.Trigger aria-label="Open menu" className={cn(iconButton, "-mr-2 md:hidden")}>
        <Menu aria-hidden="true" />
      </Dialog.Trigger>
      <Dialog.Portal>
        <Dialog.Backdrop className="fixed inset-0 z-40 bg-fd-overlay transition-opacity duration-200 data-ending-style:opacity-0 data-starting-style:opacity-0" />
        <Dialog.Popup
          id="mobile-nav"
          className="fixed inset-y-0 right-0 z-50 flex w-[84%] max-w-80 flex-col border-l bg-background transition-transform duration-200 ease-out outline-none data-ending-style:translate-x-full data-starting-style:translate-x-full"
        >
          <div className="flex h-(--fd-banner-height) shrink-0 items-center justify-between border-b pr-2 pl-4">
            <Dialog.Title className="flex items-center gap-2.5 text-[15px] font-semibold tracking-tight">
              <Logo />
              {site.name}
            </Dialog.Title>
            <Dialog.Close aria-label="Close menu" className={iconButton}>
              <X aria-hidden="true" />
            </Dialog.Close>
          </div>
          <nav aria-label="Documentation" className="flex-1 overflow-y-auto overscroll-contain px-2 py-5">
            <NavNodes nodes={tree.children} pathname={pathname} onSelect={() => setOpen(false)} />
            <NavNodes nodes={[{ type: "separator", name: "More" }, { type: "page", name: "Screens", url: "/screens" }, { type: "page", name: "Pro", url: "/pro" }, { type: "page", name: "Icons", url: "/icons" }, { type: "page", name: "Themes", url: "/themes" }, { type: "page", name: "MCP", url: "/mcp" }]} pathname={pathname} onSelect={() => setOpen(false)} />
          </nav>
        </Dialog.Popup>
      </Dialog.Portal>
    </Dialog.Root>
  );
}
