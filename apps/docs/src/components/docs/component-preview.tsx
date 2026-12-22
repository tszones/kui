import type { ReactNode } from "react";
import type { Example } from "./example-picture";
import { LivePreview } from "./live-preview";
import { UnderlineTabs } from "./tabs";

/**
 * `<ComponentPreview name="ButtonVariants" />` shows an example from `examples/`. `vite-plugins/examples.ts` turns the name
 * into the pictures of the example and puts its source inside.
 *
 * `height` leaves room for something the example opens, such as a dialog.
 */
export function ComponentPreview({ example, height, children }: { example: Example; height?: number; children: ReactNode }) {
  return (
    <UnderlineTabs
      className="my-6"
      tabs={[
        { label: "Preview", keepMounted: true, content: <LivePreview example={example} height={height} /> },
        { label: "Code", keepMounted: true, content: <div className="*:my-0">{children}</div> },
      ]}
    />
  );
}
