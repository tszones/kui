import type { ReactNode } from "react";
import { UnderlineTabs } from "./tabs";
import { previews } from "./previews";

/**
 * <ComponentPreview name="button-variants">
 * ```kotlin … ```
 * </ComponentPreview>
 */
export function ComponentPreview({ name, children }: { name: string; children: ReactNode }) {
  const Preview = previews[name];
  if (!Preview) throw new Error(`No preview named "${name}" in previews.tsx`);
  return (
    <UnderlineTabs
      className="my-6"
      tabs={[
        {
          label: "Preview",
          content: (
            <div data-preview={name} className="not-prose flex min-h-44 items-center justify-center rounded-xl border bg-background px-4 py-10 sm:px-10">
              <Preview />
            </div>
          ),
        },
        { label: "Code", keepMounted: true, content: <div className="*:my-0">{children}</div> },
      ]}
    />
  );
}
