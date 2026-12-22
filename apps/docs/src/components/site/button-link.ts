import { cn } from "@/lib/cn";

/** Links styled as the large Button. */
export function buttonLink(variant: "primary" | "outline" = "primary") {
  return cn(
    "inline-flex h-10 items-center justify-center rounded-kui-md px-5 text-sm font-medium transition-colors",
    variant === "primary" ? "bg-primary text-primary-foreground hover:bg-primary/90" : "border border-border bg-background hover:bg-accent",
  );
}
