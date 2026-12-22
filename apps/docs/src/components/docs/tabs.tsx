import { Tabs } from "@base-ui/react/tabs";
import { asMarkdown } from "fumadocs-core/server";
import { Fragment, type ReactNode } from "react";

/** The one tab style on the site: Preview / Code, CLI / Manual. */
export function UnderlineTabs({ tabs, className }: { tabs: { label: string; content: ReactNode; keepMounted?: boolean }[]; className?: string }) {
  if (asMarkdown()) {
    return tabs.map(({ label, content }) => (
      <Fragment key={label}>
        <p>{label}:</p>
        {content}
      </Fragment>
    ));
  }
  return (
    <Tabs.Root defaultValue={tabs[0]?.label} className={className}>
      <Tabs.List className="not-prose relative mb-3 flex gap-5 border-b">
        {tabs.map(({ label }) => (
          <Tabs.Tab
            key={label}
            value={label}
            className="-mb-px h-9 border-b border-transparent text-sm font-medium text-muted-foreground transition-colors hover:text-foreground data-active:border-foreground data-active:text-foreground"
          >
            {label}
          </Tabs.Tab>
        ))}
      </Tabs.List>
      {tabs.map(({ label, content, keepMounted }) => (
        <Tabs.Panel key={label} value={label} keepMounted={keepMounted} className="outline-offset-4">
          {content}
        </Tabs.Panel>
      ))}
    </Tabs.Root>
  );
}
