/**
 * React replicas of the Kotlin components, used for previews only.
 *
 * Every number here mirrors `registry/components/<name>/files`: heights, paddings, type sizes, hover alphas and
 * the 50% alpha shared by disabled and loading. Colors and radii come from the parsed theme tokens.
 */
import type { ButtonHTMLAttributes, CSSProperties, HTMLAttributes, ReactNode } from "react";
import { cn } from "@/lib/cn";

type ActionVariant = "default" | "secondary" | "outline" | "ghost" | "destructive";
export type ButtonVariant = ActionVariant | "link";
export type ButtonSize = "small" | "medium" | "large" | "icon";
export type IconButtonSize = "small" | "medium" | "large";
export type BadgeVariant = "default" | "secondary" | "outline" | "destructive";
export type TextVariant = "display" | "heading" | "title" | "body" | "label" | "caption";

const action =
  "inline-flex shrink-0 select-none items-center justify-center rounded-kui-md border border-transparent font-medium whitespace-nowrap " +
  "transition-colors duration-(--kui-fast) ease-linear outline-none disabled:pointer-events-none disabled:opacity-50 " +
  "focus-visible:border-ring focus-visible:shadow-[inset_0_0_0_1px_var(--ring)]";

const actionVariants: Record<ActionVariant, string> = {
  default: "bg-primary bg-clip-border text-primary-foreground hover:bg-primary/90 active:bg-primary/80",
  secondary: "bg-secondary text-secondary-foreground hover:bg-secondary/80 active:bg-secondary/70",
  outline: "border-input bg-background text-foreground hover:bg-accent hover:text-accent-foreground",
  ghost: "text-foreground hover:bg-accent hover:text-accent-foreground",
  destructive: "bg-destructive text-destructive-foreground hover:bg-destructive/90 active:bg-destructive/80",
};

const buttonSizes: Record<ButtonSize, string> = {
  small: "h-8 px-3 text-xs",
  medium: "h-9 px-4 text-sm",
  large: "h-10 px-6 text-sm",
  icon: "size-9 text-sm",
};

const iconButtonSizes: Record<IconButtonSize, string> = {
  small: "size-8",
  medium: "size-9",
  large: "size-10",
};

function Spinner({ size }: { size: number }) {
  return (
    <svg width={size} height={size} viewBox="0 0 16 16" aria-hidden="true" className="animate-spin [animation-duration:800ms]">
      <circle cx="8" cy="8" r="7" fill="none" stroke="currentColor" strokeOpacity="0.35" strokeWidth="2" />
      <path d="M8 1a7 7 0 0 1 7 7" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" />
    </svg>
  );
}

type ButtonProps = ButtonHTMLAttributes<HTMLButtonElement> & {
  variant?: ButtonVariant;
  size?: ButtonSize;
  loading?: boolean;
};

export function KuiButton({ variant = "default", size = "medium", loading, disabled, className, children, ...props }: ButtonProps) {
  const text = size === "small" ? "text-xs" : "text-sm";
  return (
    <button
      type="button"
      {...props}
      disabled={disabled || loading}
      aria-busy={loading || undefined}
      className={cn(
        action,
        variant === "link"
          ? cn("rounded-kui-md py-1 text-primary underline-offset-2 hover:underline", text)
          : cn(actionVariants[variant], buttonSizes[size]),
        loading && "gap-2",
        className,
      )}
    >
      {loading ? <Spinner size={size === "icon" ? 16 : 14} /> : null}
      {loading && size === "icon" ? null : children}
    </button>
  );
}

type IconButtonProps = Omit<ButtonHTMLAttributes<HTMLButtonElement>, "aria-label"> & {
  label: string;
  variant?: ActionVariant;
  size?: IconButtonSize;
  loading?: boolean;
};

export function KuiIconButton({ label, variant = "default", size = "medium", loading, disabled, className, children, ...props }: IconButtonProps) {
  return (
    <button
      type="button"
      {...props}
      aria-label={label}
      aria-busy={loading || undefined}
      disabled={disabled || loading}
      className={cn(action, actionVariants[variant], iconButtonSizes[size], "[&_svg]:size-4", className)}
    >
      {loading ? <Spinner size={size === "small" ? 14 : size === "medium" ? 16 : 18} /> : children}
    </button>
  );
}

const badgeVariants: Record<BadgeVariant, string> = {
  default: "bg-primary text-primary-foreground",
  secondary: "bg-secondary text-secondary-foreground",
  outline: "text-foreground shadow-[inset_0_0_0_1px_var(--border)]",
  destructive: "bg-destructive text-destructive-foreground",
};

export function KuiBadge({ variant = "default", className, children }: { variant?: BadgeVariant; className?: string; children: ReactNode }) {
  return (
    <span className={cn("inline-flex shrink-0 items-center rounded-kui-sm px-2 py-0.5 text-xs leading-4 whitespace-nowrap", badgeVariants[variant], className)}>
      {children}
    </span>
  );
}

const textVariants: Record<TextVariant, string> = {
  display: "text-[30px] leading-9 font-semibold",
  heading: "text-2xl leading-8 font-semibold",
  title: "text-lg leading-6 font-semibold",
  body: "text-sm leading-5",
  label: "text-sm leading-5 font-medium",
  caption: "text-xs leading-4",
};

type TextProps = HTMLAttributes<HTMLParagraphElement> & { variant?: TextVariant; muted?: boolean };

export function KuiText({ variant = "body", muted, className, ...props }: TextProps) {
  return <p {...props} className={cn(textVariants[variant], muted ? "text-muted-foreground" : "text-foreground", className)} />;
}

export function KuiSurface({ className, ...props }: HTMLAttributes<HTMLDivElement>) {
  return <div {...props} className={cn("rounded-kui-lg border border-border bg-card text-card-foreground", className)} />;
}

export function KuiCard({ className, ...props }: HTMLAttributes<HTMLDivElement>) {
  return <KuiSurface {...props} className={cn("flex w-full flex-col gap-3 p-4", className)} />;
}

export function KuiCardHeader({ children }: { children: ReactNode }) {
  return <div className="flex flex-col gap-1">{children}</div>;
}

export function KuiCardTitle({ children }: { children: ReactNode }) {
  return <KuiText variant="title">{children}</KuiText>;
}

export function KuiCardDescription({ children }: { children: ReactNode }) {
  return <KuiText muted>{children}</KuiText>;
}

export function KuiCardContent({ className, children }: { className?: string; children: ReactNode }) {
  return <div className={cn("flex flex-col gap-2", className)}>{children}</div>;
}

export function KuiCardFooter({ children }: { children: ReactNode }) {
  return <div className="flex items-center justify-end gap-2">{children}</div>;
}

export function KuiSeparator({ orientation = "horizontal", className, style }: { orientation?: "horizontal" | "vertical"; className?: string; style?: CSSProperties }) {
  return (
    <div
      aria-hidden="true"
      style={style}
      className={cn("shrink-0 bg-border", orientation === "horizontal" ? "h-px w-full" : "w-px self-stretch", className)}
    />
  );
}
