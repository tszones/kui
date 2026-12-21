"use client";

import { Link, useRouterState } from "@tanstack/react-router";
import { docNav, isDocItemActive } from "@/lib/nav";
import { cn } from "@/components/ui";

export function DocsSidebar() {
  const pathname = useRouterState({ select: (state) => state.location.pathname });

  return (
    <aside className="hidden border-r md:block">
      <nav
        aria-label="Documentation"
        className="sticky top-14 h-[calc(100svh-3.5rem)] overflow-y-auto px-3 py-6"
      >
        <ul className="space-y-6">
          {docNav.map((group) => (
            <li key={group.title}>
              <p className="px-2 text-xs text-muted-foreground">{group.title}</p>
              <ul className="mt-1">
                {group.items.map((item) => {
                  const active = isDocItemActive(pathname, item.to);
                  return (
                    <li key={item.to}>
                      <Link
                        to={item.to}
                        aria-current={active ? "page" : undefined}
                        className={cn(
                          "block rounded-md px-2 py-1.5 text-sm",
                          active ? "bg-muted font-medium text-foreground" : "text-foreground/80 hover:bg-muted hover:text-foreground",
                        )}
                      >
                        {item.label}
                      </Link>
                    </li>
                  );
                })}
              </ul>
            </li>
          ))}
        </ul>
      </nav>
    </aside>
  );
}
