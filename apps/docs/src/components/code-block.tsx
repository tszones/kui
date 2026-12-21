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
  const lines = code.replace(/\n$/, "").split("\n");

  async function copy() {
    await navigator.clipboard.writeText(code.replace(/\n$/, ""));
    setCopied(true);
    window.setTimeout(() => setCopied(false), 1500);
  }

  return (
    <div className={cn("max-w-full overflow-hidden rounded-xl border bg-muted/40", className)}>
      <div className="flex items-center justify-between border-b bg-muted/50 px-3 py-2">
        <span className="font-mono text-xs text-muted-foreground">{language}</span>
        <button
          type="button"
          onClick={() => void copy()}
          className="rounded-md px-2 py-1 text-xs font-medium text-muted-foreground hover:bg-background hover:text-foreground"
        >
          {copied ? "Copied" : "Copy"}
        </button>
      </div>
      <pre className="max-w-full overflow-x-auto p-4 text-[13px] leading-6">
        <code className="block min-w-full font-mono">
          {lines.map((line, index) => (
            <span key={`${index}-${line}`} className="flex w-max min-w-full">
              <span className="w-8 shrink-0 pr-4 text-right text-muted-foreground select-none">
                {index + 1}
              </span>
              <span className="whitespace-pre">{line.length ? line : " "}</span>
            </span>
          ))}
        </code>
      </pre>
    </div>
  );
}
