"use client";

import { useState } from "react";
import { cn } from "@/components/ui";

export function CodeBlock({
  code,
  language,
  className,
}: {
  code: string;
  language: string;
  className?: string;
}) {
  const [copied, setCopied] = useState(false);
  const source = code.replace(/\n$/, "");
  const lines = source.split("\n");

  async function copy() {
    await navigator.clipboard.writeText(source);
    setCopied(true);
    window.setTimeout(() => setCopied(false), 1500);
  }

  return (
    <div className={cn("min-w-0 max-w-full overflow-hidden rounded-lg border bg-muted", className)}>
      <div className="flex items-center justify-between border-b px-4 py-2">
        <span className="font-mono text-xs text-muted-foreground">{language}</span>
        <button
          type="button"
          onClick={() => void copy()}
          className="rounded-md px-2 py-1 font-mono text-xs text-muted-foreground hover:bg-background hover:text-foreground"
        >
          {copied ? "Copied" : "Copy"}
        </button>
      </div>
      <pre className="kui-code min-w-0 max-w-full overflow-x-auto px-4 py-4 text-sm leading-6 text-foreground">
        <code className="block min-w-0 font-mono">
          {lines.map((line, index) => (
            <span key={index} className="grid grid-cols-[1.25rem_minmax(0,1fr)] gap-x-4">
              <span className="text-right text-muted-foreground select-none">{index + 1}</span>
              <span className="min-w-0 whitespace-pre-wrap break-words">{line.length > 0 ? line : " "}</span>
            </span>
          ))}
        </code>
      </pre>
    </div>
  );
}
