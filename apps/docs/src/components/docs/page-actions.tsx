import { Check, Copy } from "lucide-react";
import { cn } from "@/lib/cn";
import { useCopy } from "./copy-button";

const action = "inline-flex h-8 items-center gap-2 rounded-md px-2.5 text-[13px] font-medium text-muted-foreground transition-colors hover:bg-accent hover:text-foreground [&_svg]:size-3.5";

/** Takes the page to an assistant: its Markdown version on the clipboard, or at its own URL. */
export function PageActions({ url }: { url: string }) {
  const markdown = `${url}.md`;
  const [copied, copy] = useCopy(async () => {
    const response = await fetch(markdown);
    if (!response.ok) throw new Error(`${markdown}: ${response.status}`);
    return response.text();
  });
  return (
    <div className="-mt-4 mb-8 -ml-2.5 flex gap-1">
      <button type="button" onClick={copy} className={cn(action, "min-w-28")}>
        {copied ? <Check aria-hidden="true" /> : <Copy aria-hidden="true" />}
        <span aria-live="polite">{copied ? "Copied" : "Copy page"}</span>
      </button>
      <a href={markdown} className={action}>
        Markdown
      </a>
    </div>
  );
}
