/**
 * React replicas of a few Kotlin components, for the demo on the home page, which repaints them as the visitor edits the
 * theme. Documentation pages show the real components instead, so this has only what the demo uses.
 *
 * Every number here mirrors `registry/components/<name>/files`: heights, paddings, type sizes, hover alphas and
 * the 50% alpha shared by disabled and loading. Colors and radii come from the parsed theme tokens.
 */
import { type ButtonHTMLAttributes, type HTMLAttributes, type InputHTMLAttributes, type LabelHTMLAttributes, type ReactNode, type TextareaHTMLAttributes, useRef } from "react";
import { cn } from "@/lib/cn";

type ActionVariant = "default" | "secondary" | "outline" | "ghost";
type ButtonSize = "small" | "medium";
type BadgeVariant = "default" | "secondary" | "outline";
type TextVariant = "title" | "body" | "label" | "caption";

const action =
  "inline-flex shrink-0 select-none items-center justify-center rounded-kui-md border border-transparent font-medium whitespace-nowrap " +
  "transition-colors duration-(--kui-fast) ease-linear outline-none disabled:pointer-events-none disabled:opacity-50 " +
  "focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring";

const actionVariants: Record<ActionVariant, string> = {
  default: "bg-primary bg-clip-border text-primary-foreground hover:bg-primary/90 active:bg-primary/80",
  secondary: "bg-secondary text-secondary-foreground hover:bg-secondary/80 active:bg-secondary/70",
  outline: "border-border bg-background text-foreground hover:bg-accent hover:text-accent-foreground",
  ghost: "text-foreground hover:bg-accent hover:text-accent-foreground",
};

const buttonSizes: Record<ButtonSize, string> = {
  small: "h-8 px-3 text-xs",
  medium: "h-9 px-4 text-sm",
};

/** Decorative, like `contentDescription = null` in Kotlin: the button says that it is busy. */
function KuiSpinner() {
  return (
    <svg width={14} height={14} viewBox="0 0 14 14" aria-hidden="true" className="shrink-0 animate-spin [animation-duration:800ms]">
      <circle cx={7} cy={7} r={6} fill="none" stroke="currentColor" strokeOpacity="0.35" strokeWidth="2" />
      <path d="M7 1a6 6 0 0 1 6 6" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" />
    </svg>
  );
}

type ButtonProps = ButtonHTMLAttributes<HTMLButtonElement> & {
  variant?: ActionVariant;
  size?: ButtonSize;
  loading?: boolean;
};

export function KuiButton({ variant = "default", size = "medium", loading, disabled, className, children, ...props }: ButtonProps) {
  return (
    <button
      type="button"
      {...props}
      disabled={disabled || loading}
      aria-busy={loading || undefined}
      className={cn(action, actionVariants[variant], buttonSizes[size], loading && "gap-2", className)}
    >
      {loading ? <KuiSpinner /> : null}
      {children}
    </button>
  );
}

type IconButtonProps = Omit<ButtonHTMLAttributes<HTMLButtonElement>, "aria-label"> & {
  label: string;
  variant?: ActionVariant;
};

export function KuiIconButton({ label, variant = "default", className, children, ...props }: IconButtonProps) {
  return (
    <button type="button" {...props} aria-label={label} className={cn(action, actionVariants[variant], "size-9 [&_svg]:size-4", className)}>
      {children}
    </button>
  );
}

const badgeVariants: Record<BadgeVariant, string> = {
  default: "bg-primary text-primary-foreground",
  secondary: "bg-secondary text-secondary-foreground",
  outline: "text-foreground shadow-[inset_0_0_0_1px_var(--border)]",
};

export function KuiBadge({ variant = "default", className, children }: { variant?: BadgeVariant; className?: string; children: ReactNode }) {
  return (
    <span className={cn("inline-flex shrink-0 items-center rounded-kui-sm px-2 py-0.5 text-xs leading-4 whitespace-nowrap", badgeVariants[variant], className)}>
      {children}
    </span>
  );
}

const textVariants: Record<TextVariant, string> = {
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

export function KuiSeparator({ className }: { className?: string }) {
  return <div aria-hidden="true" className={cn("h-px w-full shrink-0 bg-border", className)} />;
}

export function KuiLabel({ className, ...props }: LabelHTMLAttributes<HTMLLabelElement>) {
  return <label {...props} className={cn(textVariants.label, "text-foreground", className)} />;
}

/** While focused, the border takes the ring color and a 2px ring lies 2px outside. */
const field =
  "w-full rounded-kui-md bg-background text-sm leading-5 text-foreground transition-shadow duration-(--kui-fast) ease-linear [--field:var(--input)] " +
  "shadow-[inset_0_0_0_1px_var(--field)]";
const fieldText = "caret-foreground outline-none selection:bg-primary/20 placeholder:text-muted-foreground placeholder:opacity-100";

export function KuiInput({ className, ...props }: InputHTMLAttributes<HTMLInputElement>) {
  const input = useRef<HTMLInputElement>(null);
  return (
    <div
      // The whole frame belongs to the field: pressing the padding focuses it.
      onMouseDown={(event) => {
        if (event.target === input.current) return;
        event.preventDefault();
        input.current?.focus();
      }}
      className={cn(
        field,
        "flex min-h-9 cursor-text items-center gap-2 px-3 has-[input:focus]:outline-2 has-[input:focus]:outline-offset-2 has-[input:focus]:outline-ring has-[input:focus]:[--field:var(--ring)]",
        className,
      )}
    >
      <input {...props} ref={input} className={cn(fieldText, "min-w-0 flex-1 bg-transparent")} />
    </div>
  );
}

type TextareaProps = TextareaHTMLAttributes<HTMLTextAreaElement> & { minLines?: number; maxLines?: number };

export function KuiTextarea({ minLines = 3, maxLines, className, ...props }: TextareaProps) {
  // 20px lines and 8px of padding above and below.
  const height = (lines: number) => lines * 20 + 16;
  return (
    <textarea
      {...props}
      style={{ minHeight: height(minLines), maxHeight: maxLines ? height(maxLines) : undefined }}
      className={cn(
        field,
        fieldText,
        "block field-sizing-content resize-none px-3 py-2 focus:outline-2 focus:outline-offset-2 focus:outline-ring focus:[--field:var(--ring)]",
        className,
      )}
    />
  );
}

type ToggleProps = Omit<InputHTMLAttributes<HTMLInputElement>, "type" | "size">;

/** A real input lies invisibly over the drawing, so a `KuiToggleRow` label can name and toggle it. */
function Toggle({ type, className, inputProps, children }: { type: "checkbox" | "radio"; className: string; inputProps: ToggleProps; children?: ReactNode }) {
  return (
    <span
      className={cn(
        "group/toggle relative inline-flex shrink-0 items-center has-disabled:opacity-50 has-focus-visible:outline-2 has-focus-visible:outline-offset-2 has-focus-visible:outline-ring",
        "border transition-colors duration-(--kui-fast) ease-linear",
        className,
      )}
    >
      <input {...inputProps} type={type} className="absolute -inset-px z-1 m-0 cursor-pointer appearance-none opacity-0 disabled:cursor-default" />
      {children}
    </span>
  );
}

export function KuiCheckbox(props: ToggleProps) {
  return (
    <Toggle type="checkbox" inputProps={props} className="size-4 justify-center rounded-[min(var(--kui-radius-sm),4px)] border-primary bg-background has-checked:bg-primary">
      <svg viewBox="0 0 10 10" aria-hidden="true" className="hidden size-2.5 text-primary-foreground group-has-checked/toggle:block">
        <path d="M1.4 5.2 4 7.8l4.8-5.4" fill="none" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" strokeLinejoin="round" />
      </svg>
    </Toggle>
  );
}

export function KuiSwitch(props: ToggleProps) {
  return (
    <Toggle type="checkbox" inputProps={{ role: "switch", ...props }} className="h-5 w-9 rounded-full border-muted-foreground bg-muted has-checked:border-primary has-checked:bg-primary">
      <span
        className={
          "absolute left-0.5 size-3.5 rounded-full bg-muted-foreground group-has-checked/toggle:translate-x-4 group-has-checked/toggle:bg-primary-foreground " +
          "[transition:translate_var(--kui-base)_ease,background-color_var(--kui-fast)_linear]"
        }
      />
    </Toggle>
  );
}

export function KuiRadioGroup({ className, ...props }: HTMLAttributes<HTMLDivElement>) {
  return <div role="radiogroup" {...props} className={cn("flex flex-col gap-2", className)} />;
}

export function KuiRadioButton(props: ToggleProps) {
  return (
    <Toggle type="radio" inputProps={props} className="size-4 justify-center rounded-full border-primary bg-background">
      <span className="hidden size-2 rounded-full bg-primary group-has-checked/toggle:block" />
    </Toggle>
  );
}

/** The recommended Kotlin row: the row owns the toggle, so the text is part of the click target. */
export function KuiToggleRow({ label, className, children }: { label: string; className?: string; children: ReactNode }) {
  return (
    <KuiLabel className={cn("flex w-fit cursor-pointer items-center gap-2 select-none", className)}>
      {children}
      {label}
    </KuiLabel>
  );
}
