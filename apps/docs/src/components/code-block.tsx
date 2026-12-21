"use client";

import { useState } from "react";
import hljs from "highlight.js/lib/core";
import bash from "highlight.js/lib/languages/bash";
import css from "highlight.js/lib/languages/css";
import javascript from "highlight.js/lib/languages/javascript";
import json from "highlight.js/lib/languages/json";
import kotlin from "highlight.js/lib/languages/kotlin";
import typescript from "highlight.js/lib/languages/typescript";
import xml from "highlight.js/lib/languages/xml";
import { cn } from "@/components/ui";

// The docs snippets invoke the Bun CLI, which the stock bash grammar treats as a plain word.
hljs.registerLanguage("bash", (instance) => {
  const definition = bash(instance);
  const rawKeywords = definition.keywords;
  const keywords =
    rawKeywords && typeof rawKeywords === "object" && !Array.isArray(rawKeywords) ? rawKeywords : {};
  const existing = keywords.built_in;
  const builtIn =
    typeof existing === "string"
      ? [existing]
      : Array.isArray(existing)
        ? existing.filter((item): item is string => typeof item === "string")
        : [];
  return {
    ...definition,
    keywords: { ...keywords, built_in: [...builtIn, "bun"] },
  };
});
hljs.registerLanguage("css", css);
hljs.registerLanguage("javascript", javascript);
hljs.registerLanguage("json", json);
hljs.registerLanguage("kotlin", kotlin);
hljs.registerLanguage("typescript", typescript);
hljs.registerLanguage("xml", xml);

type Segment = { text: string; className: string };
type Line = Segment[];

const PLAIN_LANGUAGES = new Set(["", "text", "txt", "plain", "plaintext"]);

function decodeEntities(text: string): string {
  return text
    .replace(/&lt;/g, "<")
    .replace(/&gt;/g, ">")
    .replace(/&quot;/g, '"')
    .replace(/&#x27;/g, "'")
    .replace(/&#39;/g, "'")
    .replace(/&amp;/g, "&");
}

function highlightLines(source: string, language: string): Line[] | null {
  const normalized = language.trim().toLowerCase();
  if (PLAIN_LANGUAGES.has(normalized) || !hljs.getLanguage(normalized)) {
    return null;
  }

  let html: string;
  try {
    html = hljs.highlight(source, { language: normalized, ignoreIllegals: true }).value;
  } catch {
    return null;
  }

  const lines: Line[] = [];
  let current: Line = [];
  const stack: string[] = [];
  const tokenPattern = /<span class="([^"]*)">|<\/span>|([^<]+)/g;
  let match: RegExpExecArray | null;

  const pushText = (text: string) => {
    const className = stack.join(" ");
    const parts = decodeEntities(text).split("\n");
    parts.forEach((part, index) => {
      if (index > 0) {
        lines.push(current);
        current = [];
      }
      if (part.length > 0) {
        current.push({ text: part, className });
      }
    });
  };

  while ((match = tokenPattern.exec(html)) !== null) {
    if (match[1] !== undefined) {
      stack.push(match[1]);
    } else if (match[0] === "</span>") {
      stack.pop();
    } else if (match[2] !== undefined) {
      pushText(match[2]);
    }
  }
  lines.push(current);

  return lines.length === source.split("\n").length ? lines : null;
}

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
  const plainLines = source.split("\n");
  const highlighted = highlightLines(source, language);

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
          {(highlighted ?? plainLines.map((line) => (line.length > 0 ? [{ text: line, className: "" }] : []))).map(
            (line, index) => (
              <span key={index} className="grid grid-cols-[1.25rem_minmax(0,1fr)] gap-x-4">
                <span className="text-right text-muted-foreground select-none">{index + 1}</span>
                <span className="min-w-0 whitespace-pre-wrap break-words">
                  {line.length > 0
                    ? line.map((segment, segmentIndex) =>
                        segment.className ? (
                          <span key={segmentIndex} className={segment.className}>
                            {segment.text}
                          </span>
                        ) : (
                          <span key={segmentIndex}>{segment.text}</span>
                        ),
                      )
                    : " "}
                </span>
              </span>
            ),
          )}
        </code>
      </pre>
    </div>
  );
}
