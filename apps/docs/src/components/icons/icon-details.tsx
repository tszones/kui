import { Dialog } from "@base-ui/react/dialog";
import { X } from "lucide-react";
import { type ReactNode, type RefObject, useEffect, useState } from "react";
import { Command } from "@/components/docs/command";
import { CopyButton } from "@/components/docs/copy-button";
import { iconButton } from "@/components/site/site-header";
import { kui } from "@/lib/cli";
import { cn } from "@/lib/cn";
import { iconPropertyName } from "../../../../../tooling/cli/src/svg";
import { IconSvg } from "./icon-svg";
import type { Icon } from "./search";

type KotlinFile = { name: string; code: string };

const files = new Map<string, Promise<KotlinFile>>();

/** The file that `kui add icon/<name>` writes, from the same address the CLI reads. */
function loadFile(name: string): Promise<KotlinFile> {
  let file = files.get(name);
  if (!file) {
    file = fetch(`/r/icon/${name}.json`)
      .then((response) => {
        if (!response.ok) throw new Error(`${response.status} for ${name}`);
        return response.json() as Promise<{ files: { target: string; content: string }[] }>;
      })
      .then(({ files: [first] }) => ({ name: first!.target.split("/").pop()!, code: first!.content }));
    // A failed download can be tried again.
    file.catch(() => files.delete(name));
    files.set(name, file);
  }
  return file;
}

const colors = {
  comment: "text-[#59636e] dark:text-[#9198a1]",
  string: "text-[#0a3069] dark:text-[#a5d6ff]",
  keyword: "text-[#cf222e] dark:text-[#ff7b72]",
  number: "text-[#0550ae] dark:text-[#79c0ff]",
};

/** Icon files are simple enough to color here, instead of loading a highlighter. */
function highlight(code: string): ReactNode[] {
  const parts: ReactNode[] = [];
  let end = 0;
  for (const match of code.matchAll(/(\/\/.*)|("[^"]*")|\b(package|import|val|by|true|null)\b|\b(\d[\d.]*f|0x[0-9A-F]+)\b/g)) {
    const [text, comment, string, keyword] = match;
    parts.push(code.slice(end, match.index));
    parts.push(
      <span key={match.index} className={comment ? colors.comment : string ? colors.string : keyword ? colors.keyword : colors.number}>
        {text}
      </span>,
    );
    end = match.index + text.length;
  }
  parts.push(code.slice(end));
  return parts;
}

function Code({ title, code, copyLabel, failed }: { title: string; code: string | undefined; copyLabel: string; failed?: boolean }) {
  return (
    <div className="overflow-hidden rounded-xl border">
      <div className="flex h-10 items-center justify-between border-b pr-2 pl-4 font-mono text-[13px] text-muted-foreground">
        {title}
        {code ? <CopyButton text={code} label={copyLabel} /> : null}
      </div>
      {failed ? (
        <p className="p-4 text-sm text-muted-foreground">Could not load this file. Close and open the icon to try again.</p>
      ) : (
        <pre tabIndex={0} role="region" aria-label={title} className="fd-scroll-container min-h-42 overflow-auto bg-code px-4 py-3.5 font-mono text-[13px] leading-6 -outline-offset-2">
          <code>{code ? highlight(code) : null}</code>
        </pre>
      )}
    </div>
  );
}

function Details({ icon }: { icon: Icon }) {
  const [file, setFile] = useState<KotlinFile>();
  const [failed, setFailed] = useState(false);
  useEffect(() => {
    let current = true;
    loadFile(icon.name).then((file) => current && setFile(file), () => current && setFailed(true));
    return () => {
      current = false;
    };
  }, [icon.name]);

  const property = iconPropertyName(icon.name)!;
  const title = icon.name.replaceAll("-", " ").replace(/^./, (letter) => letter.toUpperCase());
  const call = `KuiIcon(KuiIcons.${property}, contentDescription = "${title}")`;
  const svg = `<svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">${icon.shapes}</svg>`;

  return (
    <div className="grid grid-cols-1 gap-4 p-4 sm:p-6">
      <div className="flex items-start gap-5">
        <div className="flex size-24 shrink-0 items-center justify-center rounded-xl border bg-subtle sm:size-28">
          <IconSvg shapes={icon.shapes} className="size-14 sm:size-16" />
        </div>
        <div className="min-w-0 flex-1">
          <Dialog.Title className="pr-10 text-xl font-semibold tracking-tight break-words">{icon.name}</Dialog.Title>
          {icon.tags.length > 0 ? <p className="mt-1.5 line-clamp-2 text-sm leading-6 text-muted-foreground">{icon.tags.join(", ")}</p> : null}
          {icon.mirrored ? <p className="mt-1.5 text-sm">Flips in right-to-left layouts</p> : null}
        </div>
      </div>
      <Command className="my-0">{kui(`add icon/${icon.name}`)}</Command>
      <div className="flex items-center rounded-xl border bg-code py-1.5 pr-2 pl-4 font-mono text-[13px]">
        <code tabIndex={0} className="fd-scroll-container flex-1 overflow-x-auto py-1 whitespace-pre">{highlight(call)}</code>
        <CopyButton text={call} label="Copy Kotlin call" />
      </div>
      <Code title={file?.name ?? `${property}.kt`} code={file?.code} copyLabel="Copy Kotlin file" failed={failed} />
      <div className="flex items-center rounded-xl border bg-code py-1.5 pr-2 pl-4 font-mono text-[13px]">
        <code tabIndex={0} className="fd-scroll-container flex-1 overflow-x-auto py-1 whitespace-pre">{svg}</code>
        <CopyButton text={svg} label="Copy SVG" />
      </div>
    </div>
  );
}

/** What can be copied of one icon. A sheet from below on phones, a dialog on wider screens. */
export function IconDetails({ icon, onClose, returnFocus }: { icon: Icon | undefined; onClose: () => void; returnFocus: RefObject<HTMLElement | null> }) {
  // The icon stays while the dialog fades out.
  const [last, setLast] = useState(icon);
  if (icon && icon !== last) setLast(icon);

  return (
    <Dialog.Root open={icon !== undefined} onOpenChange={(open) => open || onClose()}>
      <Dialog.Portal>
        <Dialog.Backdrop className="fixed inset-0 z-40 bg-fd-overlay transition-opacity duration-150 data-ending-style:opacity-0 data-starting-style:opacity-0" />
        <Dialog.Popup
          finalFocus={returnFocus}
          className="fixed inset-x-0 bottom-0 z-50 max-h-[88dvh] overflow-y-auto overscroll-contain rounded-t-2xl border-t bg-background outline-none transition-[opacity,translate] duration-150 data-ending-style:translate-y-4 data-ending-style:opacity-0 data-starting-style:translate-y-4 data-starting-style:opacity-0 sm:inset-x-auto sm:top-1/2 sm:bottom-auto sm:left-1/2 sm:w-[min(40rem,calc(100vw-3rem))] sm:-translate-x-1/2 sm:-translate-y-1/2 sm:rounded-2xl sm:border sm:data-ending-style:-translate-y-[calc(50%-0.5rem)] sm:data-starting-style:-translate-y-[calc(50%-0.5rem)]"
        >
          <Dialog.Close aria-label="Close" className={cn(iconButton, "absolute top-3 right-3")}>
            <X aria-hidden="true" />
          </Dialog.Close>
          {last ? <Details key={last.name} icon={last} /> : null}
        </Dialog.Popup>
      </Dialog.Portal>
    </Dialog.Root>
  );
}
