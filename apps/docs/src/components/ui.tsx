export function cn(...parts: Array<string | false | null | undefined>) {
  return parts.filter(Boolean).join(" ");
}

type Variant = "default" | "secondary" | "outline" | "ghost" | "destructive" | "link";
type Size = "sm" | "default" | "lg";

const variantClass: Record<Variant, string> = {
  default: "bg-primary text-primary-foreground hover:bg-primary/90",
  secondary: "bg-secondary text-secondary-foreground hover:bg-secondary/80",
  outline: "border border-input bg-background hover:bg-accent hover:text-accent-foreground",
  ghost: "hover:bg-accent hover:text-accent-foreground",
  destructive: "bg-destructive text-destructive-foreground hover:bg-destructive/90",
  link: "text-primary underline-offset-4 hover:underline",
};

const sizeClass: Record<Size, string> = {
  sm: "h-8 px-3 text-xs",
  default: "h-9 px-4 text-sm",
  lg: "h-10 px-6 text-sm",
};

export function buttonClass(
  variant: Variant = "default",
  size: Size = "default",
  extra?: string,
) {
  return cn(
    "inline-flex items-center justify-center gap-2 rounded-md font-medium whitespace-nowrap transition-colors",
    "disabled:pointer-events-none",
    variant === "link" ? "h-auto px-0" : sizeClass[size],
    variantClass[variant],
    extra,
  );
}

const iconSizeClass: Record<Size, string> = {
  sm: "size-8",
  default: "size-9",
  lg: "size-10",
};

export function iconButtonClass(
  variant: Exclude<Variant, "link"> = "default",
  size: Size = "default",
  extra?: string,
) {
  return cn(
    "inline-flex items-center justify-center rounded-md transition-colors",
    "disabled:pointer-events-none",
    iconSizeClass[size],
    variantClass[variant],
    extra,
  );
}

export function badgeClass(
  variant: "default" | "secondary" | "outline" | "destructive" = "default",
  extra?: string,
) {
  const variantBadge: Record<"default" | "secondary" | "outline" | "destructive", string> = {
    default: "bg-primary text-primary-foreground",
    secondary: "bg-secondary text-secondary-foreground",
    outline: "border border-border text-foreground",
    destructive: "bg-destructive text-destructive-foreground",
  };
  return cn(
    "inline-flex items-center rounded-sm px-2 py-0.5 text-xs font-medium whitespace-nowrap",
    variantBadge[variant],
    extra,
  );
}
