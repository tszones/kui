"use client";

import { useState } from "react";
import { buttonClass, cn } from "@/components/ui";

type Variant = "default" | "secondary" | "outline" | "ghost" | "destructive";
type Size = "sm" | "default" | "lg";

const variants: Array<{ id: Variant; label: string }> = [
  { id: "default", label: "Default" },
  { id: "secondary", label: "Secondary" },
  { id: "outline", label: "Outline" },
  { id: "ghost", label: "Ghost" },
  { id: "destructive", label: "Destructive" },
];

const sizes: Array<{ id: Size; label: string }> = [
  { id: "sm", label: "Small" },
  { id: "default", label: "Default" },
  { id: "lg", label: "Large" },
];

function Spinner() {
  return (
    <svg className="size-3.5 animate-spin" viewBox="0 0 16 16" aria-hidden="true">
      <circle cx="8" cy="8" r="6" fill="none" stroke="currentColor" strokeOpacity="0.35" strokeWidth="2" />
      <path d="M14 8a6 6 0 0 0-6-6" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" />
    </svg>
  );
}

export function ButtonPreview({ showLink = false }: { showLink?: boolean }) {
  const [size, setSize] = useState<Size>("default");
  const [message, setMessage] = useState("Click a button to see the event.");

  return (
    <div className="overflow-hidden rounded-xl border bg-background">
      <div className="flex flex-col gap-3 border-b px-4 py-3 sm:flex-row sm:items-center sm:justify-between">
        <p className="text-sm font-medium">Preview</p>
        <div role="radiogroup" aria-label="Size" className="flex gap-1">
          {sizes.map((item) => {
            const selected = size === item.id;
            return (
              <button
                key={item.id}
                type="button"
                role="radio"
                aria-checked={selected}
                onClick={() => setSize(item.id)}
                className={cn(
                  "rounded-md px-2.5 py-1 text-xs font-medium",
                  selected ? "bg-muted text-foreground" : "text-muted-foreground hover:text-foreground",
                )}
              >
                {item.label}
              </button>
            );
          })}
        </div>
      </div>
      <div className="space-y-8 px-4 py-10 sm:px-8">
        <div className="flex flex-wrap items-center justify-center gap-3">
          {variants.map((item) => (
            <button
              key={item.id}
              type="button"
              className={buttonClass(item.id, size)}
              onClick={() => setMessage(`${item.label} clicked.`)}
            >
              {item.label}
            </button>
          ))}
          {showLink ? (
            <button
              type="button"
              className={buttonClass("link", size)}
              onClick={() => setMessage("Link clicked.")}
            >
              Link
            </button>
          ) : null}
        </div>
        <div>
          <p className="mb-3 text-center text-sm text-muted-foreground">Disabled</p>
          <div className="flex flex-wrap items-center justify-center gap-3">
            {variants.map((item) => (
              <button key={item.id} type="button" className={buttonClass(item.id, size, "disabled:opacity-50")} disabled>
                {item.label}
              </button>
            ))}
          </div>
        </div>
        <div>
          <p className="mb-3 text-center text-sm text-muted-foreground">Loading</p>
          <div className="flex justify-center">
            <button
              type="button"
              className={buttonClass("default", size)}
              disabled
              aria-busy="true"
            >
              <Spinner />
              Saving
            </button>
          </div>
        </div>
      </div>
      <p role="status" aria-live="polite" className="border-t px-4 py-3 text-sm text-muted-foreground">
        {message}
      </p>
    </div>
  );
}
