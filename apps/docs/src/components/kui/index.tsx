/**
 * React replicas of the Kotlin components, used for previews only.
 *
 * Every number here mirrors `registry/components/<name>/files`: heights, paddings, type sizes, hover alphas and
 * the 50% alpha shared by disabled and loading. Colors and radii come from the parsed theme tokens.
 */
import { Dialog } from "@base-ui/react/dialog";
import { type ButtonHTMLAttributes, type CSSProperties, type HTMLAttributes, type InputHTMLAttributes, type LabelHTMLAttributes, type ReactNode, type TextareaHTMLAttributes, useRef } from "react";
import { cn } from "@/lib/cn";

type ActionVariant = "default" | "secondary" | "outline" | "ghost" | "destructive";
export type ButtonVariant = ActionVariant | "link";
export type ButtonSize = "small" | "medium" | "large" | "icon";
export type IconButtonSize = "small" | "medium" | "large";
export type BadgeVariant = "default" | "secondary" | "outline" | "destructive";
export type AlertVariant = "default" | "destructive";
export type TextVariant = "display" | "heading" | "title" | "body" | "label" | "caption";

const action =
  "inline-flex shrink-0 select-none items-center justify-center rounded-kui-md border border-transparent font-medium whitespace-nowrap " +
  "transition-colors duration-(--kui-fast) ease-linear outline-none disabled:pointer-events-none disabled:opacity-50 " +
  "focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring";

const actionVariants: Record<ActionVariant, string> = {
  default: "bg-primary bg-clip-border text-primary-foreground hover:bg-primary/90 active:bg-primary/80",
  secondary: "bg-secondary text-secondary-foreground hover:bg-secondary/80 active:bg-secondary/70",
  outline: "border-input bg-background text-foreground hover:bg-accent hover:text-accent-foreground",
  ghost: "text-foreground hover:bg-accent hover:text-accent-foreground",
  destructive: "bg-(--destructive-fill) text-destructive-foreground hover:bg-(--destructive-fill)/90 active:bg-(--destructive-fill)/82",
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

/** Without a `label` it is decorative, like `contentDescription = null` in Kotlin. The stroke is 2px at every size. */
export function KuiSpinner({ size = 16, label, className }: { size?: number; label?: string; className?: string }) {
  const center = size / 2;
  const radius = center - 1;
  return (
    <svg
      width={size}
      height={size}
      viewBox={`0 0 ${size} ${size}`}
      role={label ? "progressbar" : undefined}
      aria-label={label}
      aria-hidden={label ? undefined : true}
      className={cn("shrink-0 animate-spin text-foreground [animation-duration:800ms]", className)}
    >
      <circle cx={center} cy={center} r={radius} fill="none" stroke="currentColor" strokeOpacity="0.35" strokeWidth="2" />
      <path d={`M${center} 1a${radius} ${radius} 0 0 1 ${radius} ${radius}`} fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" />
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
      {loading ? <KuiSpinner size={size === "icon" ? 16 : 14} className="text-current" /> : null}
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
      {loading ? <KuiSpinner size={size === "small" ? 14 : size === "medium" ? 16 : 18} className="text-current" /> : children}
    </button>
  );
}

const badgeVariants: Record<BadgeVariant, string> = {
  default: "bg-primary text-primary-foreground",
  secondary: "bg-secondary text-secondary-foreground",
  outline: "text-foreground shadow-[inset_0_0_0_1px_var(--border)]",
  destructive: "bg-(--destructive-fill) text-destructive-foreground",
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

type LabelProps = LabelHTMLAttributes<HTMLLabelElement> & { disabled?: boolean };

export function KuiLabel({ disabled, className, ...props }: LabelProps) {
  return <label {...props} className={cn(textVariants.label, disabled ? "text-muted-foreground" : "text-foreground", className)} />;
}

/** While focused, the border takes the ring color and a 2px ring lies 2px outside. An error keeps the color of its border. */
const field =
  "w-full rounded-kui-md bg-background text-sm leading-5 text-foreground transition-shadow duration-(--kui-fast) ease-linear [--field:var(--input)] " +
  "shadow-[inset_0_0_0_1px_var(--field)]";
const fieldError = "[--field:var(--destructive)]!";
const fieldText = "caret-foreground outline-none selection:bg-primary/20 placeholder:text-muted-foreground placeholder:opacity-100";

type FieldProps = { error?: boolean; leading?: ReactNode; trailing?: ReactNode };

export function KuiInput({ error, leading, trailing, disabled, className, ...props }: InputHTMLAttributes<HTMLInputElement> & FieldProps) {
  const input = useRef<HTMLInputElement>(null);
  return (
    <div
      // The whole frame belongs to the field: pressing the padding or an icon focuses it.
      onMouseDown={(event) => {
        if (event.target === input.current || (event.target as Element).closest("button")) return;
        event.preventDefault();
        input.current?.focus();
      }}
      className={cn(
        field,
        "flex min-h-9 cursor-text items-center gap-2 px-3 has-[input:focus]:outline-2 has-[input:focus]:outline-offset-2 has-[input:focus]:outline-ring has-[input:focus]:[--field:var(--ring)]",
        error && fieldError,
        disabled && "pointer-events-none opacity-50",
        className,
      )}
    >
      {leading}
      <input {...props} ref={input} disabled={disabled} aria-invalid={error || undefined} className={cn(fieldText, "min-w-0 flex-1 bg-transparent")} />
      {trailing}
    </div>
  );
}

export function KuiPasswordInput({ visible, ...props }: Omit<InputHTMLAttributes<HTMLInputElement>, "type"> & FieldProps & { visible?: boolean }) {
  return <KuiInput autoComplete="off" {...props} type={visible ? "text" : "password"} />;
}

type TextareaProps = TextareaHTMLAttributes<HTMLTextAreaElement> & { error?: boolean; minLines?: number; maxLines?: number };

export function KuiTextarea({ error, minLines = 3, maxLines, disabled, className, ...props }: TextareaProps) {
  // 20px lines and 8px of padding above and below.
  const height = (lines: number) => lines * 20 + 16;
  return (
    <textarea
      {...props}
      disabled={disabled}
      aria-invalid={error || undefined}
      style={{ minHeight: height(minLines), maxHeight: maxLines ? height(maxLines) : undefined }}
      className={cn(
        field,
        fieldText,
        "block field-sizing-content resize-none px-3 py-2 focus:outline-2 focus:outline-offset-2 focus:outline-ring focus:[--field:var(--ring)]",
        error && fieldError,
        disabled && "pointer-events-none opacity-50",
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
export function KuiToggleRow({ label, disabled, className, children }: { label: string; disabled?: boolean; className?: string; children: ReactNode }) {
  return (
    <KuiLabel disabled={disabled} className={cn("flex w-fit items-center gap-2 select-none", !disabled && "cursor-pointer", className)}>
      {children}
      {label}
    </KuiLabel>
  );
}

/** `progress` runs from 0 to 1. The full-width bar slides in under the clip, so its end is always round. */
export function KuiProgress({ progress, label, className }: { progress: number; label: string; className?: string }) {
  const value = Math.min(1, Math.max(0, progress || 0));
  return (
    <div
      role="progressbar"
      aria-label={label}
      aria-valuenow={Math.round(value * 100)}
      aria-valuemin={0}
      aria-valuemax={100}
      className={cn("h-2 w-full overflow-hidden rounded-full bg-primary/20", className)}
    >
      <div
        className="size-full rounded-full bg-primary transition-transform duration-(--kui-base) ease-[cubic-bezier(0.4,0,0.2,1)]"
        style={{ transform: `translateX(${(value - 1) * 100}%)` }}
      />
    </div>
  );
}

/** `animate-pulse` is the Kotlin animation: to 50% and back in 2s with the same easing. */
export function KuiSkeleton({ className }: { className?: string }) {
  return <div className={cn("animate-pulse rounded-kui-md bg-muted-foreground/25", className)} />;
}

/** The Kotlin border is drawn over the 16 by 12dp padding; here it takes 1px of it. */
export function KuiAlert({ variant = "default", icon, className, children }: { variant?: AlertVariant; icon?: ReactNode; className?: string; children: ReactNode }) {
  const destructive = variant === "destructive";
  return (
    <KuiSurface
      role="status"
      className={cn("flex w-full gap-3 px-[15px] py-[11px] [--alert:var(--card-foreground)]", destructive && "border-destructive [--alert:var(--destructive)]", className)}
    >
      {icon ? <span className="flex h-5 shrink-0 items-center text-(--alert) [&_svg]:size-4">{icon}</span> : null}
      <div className="flex min-w-0 flex-1 flex-col items-start gap-1">{children}</div>
    </KuiSurface>
  );
}

export function KuiAlertTitle({ children }: { children: ReactNode }) {
  return <KuiText variant="label" className="text-(--alert)">{children}</KuiText>;
}

export function KuiAlertDescription({ children }: { children: ReactNode }) {
  return <KuiText muted>{children}</KuiText>;
}

type DialogProps = {
  open: boolean;
  onDismissRequest: () => void;
  dismissOnBackPress?: boolean;
  dismissOnClickOutside?: boolean;
  children: ReactNode;
};

/**
 * Focus, Tab, Escape, and the scrim come from Base UI, set up like the Kotlin dialog: focus starts on the box, and the
 * caller closes it. The box is 512px wide at most, 16px from the edges, with the content scrolling between the rest.
 */
export function KuiDialog({ open, onDismissRequest, dismissOnBackPress = true, dismissOnClickOutside = true, children }: DialogProps) {
  const popup = useRef<HTMLDivElement>(null);
  return (
    <Dialog.Root
      open={open}
      disablePointerDismissal={!dismissOnClickOutside}
      onOpenChange={(next, { reason }) => {
        if (!next && (reason !== "escape-key" || dismissOnBackPress)) onDismissRequest();
      }}
    >
      <Dialog.Portal>
        <Dialog.Backdrop className="fixed inset-0 z-50 bg-black/50 transition-opacity duration-(--kui-base) ease-[cubic-bezier(0.4,0,0.2,1)] data-ending-style:opacity-0 data-ending-style:duration-(--kui-fast) data-starting-style:opacity-0" />
        <Dialog.Viewport className="fixed inset-0 z-50 flex items-center justify-center p-4">
          <Dialog.Popup
            ref={popup}
            initialFocus={popup}
            className={
              "flex max-h-full w-full max-w-128 flex-col gap-4 overflow-y-auto rounded-kui-lg border border-border bg-card p-[23px] text-card-foreground outline-none " +
              "shadow-[0_10px_15px_-3px_rgb(0_0_0/0.1),0_4px_6px_-4px_rgb(0_0_0/0.1)] transition-[opacity,scale] duration-(--kui-base) ease-[cubic-bezier(0.4,0,0.2,1)] " +
              "data-ending-style:scale-95 data-ending-style:opacity-0 data-ending-style:duration-(--kui-fast) data-starting-style:scale-95 data-starting-style:opacity-0"
            }
          >
            {children}
          </Dialog.Popup>
        </Dialog.Viewport>
      </Dialog.Portal>
    </Dialog.Root>
  );
}

export function KuiDialogHeader({ children }: { children: ReactNode }) {
  return <div className="flex shrink-0 flex-col gap-1">{children}</div>;
}

export function KuiDialogTitle({ children }: { children: ReactNode }) {
  return <Dialog.Title render={<KuiText variant="title" />}>{children}</Dialog.Title>;
}

export function KuiDialogDescription({ children }: { children: ReactNode }) {
  return <Dialog.Description render={<KuiText muted />}>{children}</Dialog.Description>;
}

/** The 4px around the content make room for focus rings, like in Kotlin. Under 96px the whole box scrolls. */
export function KuiDialogContent({ children }: { children: ReactNode }) {
  return <div className="-mx-1 -my-1 flex min-h-24 flex-col gap-4 overflow-y-auto p-1">{children}</div>;
}

export function KuiDialogFooter({ children }: { children: ReactNode }) {
  return <div className="flex shrink-0 items-center justify-end gap-2">{children}</div>;
}
