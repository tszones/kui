import { Tabs } from "@base-ui/react/tabs";
import { useEffect, useState } from "react";
import { CopyButton } from "@/components/docs/copy-button";
import { KotlinCode } from "@/components/docs/kotlin-code";
import { type KotlinSource, loadSource, type RegistryFile } from "@/lib/registry";

const nameOf = (file: RegistryFile) => file.target.slice(file.target.lastIndexOf("/") + 1);

function Source({ file }: { file: RegistryFile }) {
  const [source, setSource] = useState<KotlinSource>();
  const [failed, setFailed] = useState(false);
  useEffect(() => {
    loadSource(file.path).then(setSource, () => setFailed(true));
  }, [file]);
  if (failed) return <p className="p-4 text-sm text-muted-foreground">Could not load this file. Reload the page to try again.</p>;
  return source ? <KotlinCode source={source} className="h-160" /> : <div className="h-160 bg-code" />;
}

/** The files of a screen, the one with the screen itself first. */
export function ScreenSource({ files }: { files: RegistryFile[] }) {
  const sorted = [...files].sort((a, b) => Number(b.target.endsWith("Screen.kt")) - Number(a.target.endsWith("Screen.kt")));
  const [open, setOpen] = useState(sorted[0]!.path);
  const current = sorted.find(({ path }) => path === open)!;
  return (
    <Tabs.Root value={open} onValueChange={setOpen} className="overflow-hidden rounded-xl border">
      <div className="flex items-center border-b pr-2">
        <Tabs.List className="fd-scroll-container flex min-w-0 flex-1 gap-5 overflow-x-auto px-4">
          {sorted.map((file) => (
            <Tabs.Tab
              key={file.path}
              value={file.path}
              className="-mb-px h-11 shrink-0 border-b border-transparent font-mono text-[13px] text-muted-foreground transition-colors -outline-offset-2 hover:text-foreground data-active:border-foreground data-active:text-foreground"
            >
              {nameOf(file)}
            </Tabs.Tab>
          ))}
        </Tabs.List>
        <CopyButton label={`Copy ${nameOf(current)}`} text={async () => (await loadSource(current.path)).code} />
      </div>
      {sorted.map((file) => (
        <Tabs.Panel key={file.path} value={file.path} className="-outline-offset-2">
          <Source file={file} />
        </Tabs.Panel>
      ))}
    </Tabs.Root>
  );
}
