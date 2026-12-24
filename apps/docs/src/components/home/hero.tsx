import { Link } from "@tanstack/react-router";
import { ArrowRight } from "lucide-react";
import { useRef } from "react";
import { Kui } from "@/components/docs/cli-setup";
import { buttonLink } from "@/components/site/button-link";
import { Order } from "./order";
import { SourceEditor } from "./source-editor";
import { useEdits } from "./use-edits";

/** The page is the editor: source on the left, the interface it draws on the right. */
export function Hero() {
  const root = useRef<HTMLElement>(null);
  const edits = useEdits(root);
  return (
    <section
      ref={root}
      {...edits.regionProps}
      className="grid border-b lg:max-xl:grid-cols-[minmax(28rem,1fr)_minmax(0,47.5rem)] xl:grid-cols-[minmax(0,1fr)_minmax(0,35.5rem)_minmax(0,47.5rem)_minmax(0,1fr)]"
    >
      <div className="flex min-w-0 flex-col xl:col-start-2">
        <div className="px-4 pt-6 pb-5 md:px-6 md:pt-8 md:pb-6 lg:pl-10">
          <h1 className="overflow-x-clip text-[clamp(1.5rem,8vw,2.75rem)] lg:max-xl:text-4xl leading-[1.06] font-semibold tracking-[-0.045em]">
            {/* Two lines in any font, so nothing below moves when Geist arrives. */}
            <span className="block whitespace-nowrap">Compose Multiplatform</span> <span className="block whitespace-nowrap">components for mobile.</span>
          </h1>
          <p className="mt-2.5 text-[15px] leading-6 text-pretty text-muted-foreground md:text-base">Android first, with Kotlin Multiplatform iOS. The CLI copies the Kotlin source into your repo.</p>
          <p className="mt-1.5 text-[15px] leading-6 text-pretty text-muted-foreground md:text-base">
            Coming from shadcn/ui? See the{" "}
            <Link to="/docs/$" params={{ _splat: "shadcn-for-compose" }} className="rounded-sm text-foreground underline decoration-foreground/35 underline-offset-4 hover:decoration-current">
              copy-in model for Kotlin and Compose
            </Link>
            .
          </p>
          <div className="mt-4 flex gap-3 max-md:flex-col">
            <Kui className="my-0 h-10 min-w-0 rounded-kui-md py-0 md:flex-1">add button</Kui>
            <Link to="/docs/$" params={{ _splat: "installation" }} className={buttonLink()}>Get started</Link>
          </div>
          <a href="#connect" className="mt-3 inline-flex items-center gap-2 rounded-sm py-1 text-sm font-medium text-muted-foreground hover:text-foreground">
            Connect Kui to your AI agent <ArrowRight aria-hidden="true" className="size-3.5" />
          </a>
        </div>
        <SourceEditor edits={edits} className="flex flex-1 flex-col border-t" />
      </div>
      <div className="kui-edited flex bg-subtle max-lg:border-t lg:border-l xl:col-span-2" style={edits.style}>
        <Order className="w-full" />
      </div>
    </section>
  );
}
