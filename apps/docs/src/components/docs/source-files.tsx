import { Collapsible } from "@base-ui/react/collapsible";
import { asMarkdown } from "fumadocs-core/server";
import { ChevronRight } from "lucide-react";
import { useState } from "react";
import { getItem, type KotlinSource, loadSource, type RegistryFile, resolveItems } from "@/lib/registry";
import { site } from "@/lib/site";
import { CopyButton } from "./copy-button";
import { KotlinCode } from "./kotlin-code";

function SourceFile({ file }: { file: RegistryFile }) {
  const [source, setSource] = useState<KotlinSource>();
  const [failed, setFailed] = useState(false);
  const slash = file.target.lastIndexOf("/") + 1;

  function load() {
    setFailed(false);
    loadSource(file.path).then(setSource, () => setFailed(true));
  }

  return (
    <Collapsible.Root onOpenChange={(open) => open && !source && load()} className="border-t first:border-t-0">
      <div className="flex items-center pr-2">
        <Collapsible.Trigger
          onPointerEnter={() => source || load()}
          className="group flex min-w-0 flex-1 items-center gap-2 px-3 py-2.5 text-left font-mono text-[13px] -outline-offset-2"
        >
          <ChevronRight aria-hidden="true" className="size-3.5 shrink-0 text-muted-foreground transition-transform group-data-panel-open:rotate-90" />
          <span className="flex min-w-0 max-sm:flex-col sm:items-baseline">
            <span className="truncate text-muted-foreground max-sm:order-2 max-sm:text-xs">{file.target.slice(0, slash)}</span>
            <span className="shrink-0">{file.target.slice(slash)}</span>
          </span>
        </Collapsible.Trigger>
        <CopyButton label={`Copy ${file.target.slice(slash)}`} text={async () => (await loadSource(file.path)).code} />
      </div>
      <Collapsible.Panel className="border-t">
        {source ? <KotlinCode source={source} className="max-h-120" /> : null}
        {failed ? <p className="p-4 text-sm text-muted-foreground">Could not load this file. Reload the page to try again.</p> : null}
      </Collapsible.Panel>
    </Collapsible.Root>
  );
}

function FileGroup({ files }: { files: RegistryFile[] }) {
  return (
    <div className="not-prose my-4 overflow-hidden rounded-xl border">
      {files.map((file) => (
        <SourceFile key={file.path} file={file} />
      ))}
    </div>
  );
}

/** The files of one registry item, read from `registry/` at build time. */
export function ComponentSource({ name }: { name: string }) {
  if (asMarkdown()) {
    return (
      <ul>
        {getItem(name).files.map(({ path, target }) => (
          <li key={path}>
            <a href={`${site.repo}/blob/main/registry/${path}`}>{target}</a>
          </li>
        ))}
      </ul>
    );
  }
  return <FileGroup files={getItem(name).files} />;
}

/** The files of an item and everything it depends on, in install order. */
export function InstallFiles({ name }: { name: string }) {
  return <FileGroup files={resolveItems(name).flatMap((item) => item.files)} />;
}
