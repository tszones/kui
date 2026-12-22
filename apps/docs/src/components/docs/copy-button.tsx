import { Check, Clipboard } from "lucide-react";
import { useEffect, useRef, useState } from "react";
import { cn } from "@/lib/cn";
import { countVisit, type VisitAction } from "@/lib/visits";

type CopyButtonProps = {
  /** A function is asked on the click. */
  text: string | (() => string | Promise<string>);
  label?: string;
  action?: VisitAction;
  className?: string;
};

export function CopyButton({ text, label = "Copy", action = "copy-code", className }: CopyButtonProps) {
  const [copied, setCopied] = useState(false);
  const timer = useRef<number>(undefined);
  useEffect(() => () => window.clearTimeout(timer.current), []);

  async function copy() {
    const value = typeof text === "string" ? text : text();
    if (typeof value === "string") {
      await navigator.clipboard.writeText(value);
    } else {
      // Safari only allows a late write when the promise itself is handed over during the click.
      const blob = value.then((code) => new Blob([code], { type: "text/plain" }));
      await navigator.clipboard.write([new ClipboardItem({ "text/plain": blob })]);
    }
    countVisit(action);
    setCopied(true);
    window.clearTimeout(timer.current);
    timer.current = window.setTimeout(() => setCopied(false), 1500);
  }

  return (
    <button
      type="button"
      onClick={copy}
      aria-label={copied ? "Copied" : label}
      data-copied={copied || undefined}
      className={cn(
        "inline-flex size-7 shrink-0 items-center justify-center rounded-md text-muted-foreground transition-colors hover:bg-accent hover:text-foreground [&_svg]:size-4",
        className,
      )}
    >
      {copied ? <Check aria-hidden="true" /> : <Clipboard aria-hidden="true" />}
    </button>
  );
}
