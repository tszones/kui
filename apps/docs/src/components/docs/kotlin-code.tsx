import { cn } from "@/lib/cn";
import type { KotlinSource } from "@/lib/registry";

/** Kotlin highlighted at build time by `vite-plugins/registry-plugin.ts`. */
export function KotlinCode({ source, className }: { source: KotlinSource; className?: string }) {
  return (
    <div
      // Scrollable regions need to be reachable by keyboard.
      tabIndex={0}
      role="region"
      aria-label="Kotlin source"
      className={cn("kui-kotlin fd-scroll-container overflow-auto bg-code py-3.5 text-[13px] leading-6 -outline-offset-2", className)}
      dangerouslySetInnerHTML={{ __html: source.html }}
    />
  );
}
