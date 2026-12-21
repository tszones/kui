"use client";

import { useState } from "react";
import { buttonClass } from "@/components/ui";

export function CardPreview() {
  const [message, setMessage] = useState("Activate a footer action to see the event.");

  return (
    <div className="overflow-hidden rounded-xl border bg-background">
      <div className="border-b px-4 py-3">
        <p className="text-sm font-medium">Preview</p>
      </div>
      <div className="flex justify-center bg-muted/40 px-4 py-6 sm:px-8">
        <div className="w-full max-w-sm rounded-lg border bg-card p-4 text-card-foreground">
          <div className="space-y-1">
            <h3 className="text-lg font-semibold tracking-tight">Create project</h3>
            <p className="text-sm text-muted-foreground">
              Start from the Neutral theme with source-owned components.
            </p>
          </div>
          <p className="mt-3 text-sm">
            Includes typography tokens, layout primitives, and interactive controls.
          </p>
          <hr className="my-4 border-border" />
          <div className="flex justify-end gap-2">
            <button
              type="button"
              className={buttonClass("outline", "sm")}
              onClick={() => setMessage("Cancel clicked.")}
            >
              Cancel
            </button>
            <button
              type="button"
              className={buttonClass("default", "sm")}
              onClick={() => setMessage("Create clicked.")}
            >
              Create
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
