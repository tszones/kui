import { Link } from "@tanstack/react-router";
import { ArrowRight } from "lucide-react";
import { useRef } from "react";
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
            <span className="block">Your shadcn site,</span> <span className="block">now on Android.</span>
          </h1>
          <p className="mt-2.5 text-[15px] leading-6 text-pretty text-muted-foreground md:text-base">
            Start with a native sign-in screen and bring over your shadcn/ui or tweakcn colors. One command creates the Android project with Kotlin source you can edit.
          </p>
          <div className="mt-4 flex flex-wrap gap-3">
            <Link to="/docs/$" params={{ _splat: "shadcn-for-compose" }} className={buttonLink()}>Start your Android app</Link>
            <Link to="/screens/$name" params={{ name: "login-01" }} className={buttonLink("outline")}>Preview sign-in</Link>
          </div>
          <div className="mt-3 flex flex-wrap gap-x-5 text-sm font-medium text-muted-foreground">
            <a href="#connect" className="inline-flex items-center gap-2 rounded-sm py-1 hover:text-foreground">
              Connect Kui to your AI agent <ArrowRight aria-hidden="true" className="size-3.5" />
            </a>
            <Link to="/pro" className="inline-flex items-center gap-2 rounded-sm py-1 hover:text-foreground">
              Try a Pro inventory count <ArrowRight aria-hidden="true" className="size-3.5" />
            </Link>
          </div>
        </div>
        <SourceEditor edits={edits} className="flex flex-1 flex-col border-t" />
      </div>
      <div className="kui-edited flex bg-subtle max-lg:border-t lg:border-l xl:col-span-2" style={edits.style}>
        <Order className="w-full" />
      </div>
    </section>
  );
}
