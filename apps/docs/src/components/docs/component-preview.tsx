import { asMarkdown } from "fumadocs-core/server";
import type { ReactNode } from "react";
import type { Example } from "./example-picture";
import { LivePreview } from "./live-preview";
import { UnderlineTabs } from "./tabs";

/**
 * `<ComponentPreview name="ButtonVariants" />` shows an example from `examples/`. `vite-plugins/examples.ts` turns the name
 * into the pictures of the example and puts its source inside.
 *
 * `height` leaves room for something that scrolls. `openHeight` is for an example that starts closed: the preview becomes that
 * high when the example opens something.
 */
export function ComponentPreview({ example, height, openHeight, children }: { example: Example; height?: number; openHeight?: number; children: ReactNode }) {
  if (asMarkdown()) {
    if (!children) throw new Error("An example has no source in the Markdown version of its page");
    return children;
  }
  return (
    <UnderlineTabs
      className="my-6"
      tabs={[
        { label: "Preview", keepMounted: true, content: <LivePreview example={example} height={height} openHeight={openHeight} /> },
        { label: "Code", keepMounted: true, content: <div className="*:my-0">{children}</div> },
      ]}
    />
  );
}
