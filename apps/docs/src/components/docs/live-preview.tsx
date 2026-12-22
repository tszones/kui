import { useTheme } from "fumadocs-ui/provider/base";
import { LoaderCircle, Play } from "lucide-react";
import { type CSSProperties, useEffect, useRef, useState } from "react";
import { cn } from "@/lib/cn";
import { ExamplesGone, loadExamples } from "@/lib/live-examples";
import { type Example, ExamplePicture, type Picture } from "./example-picture";

const MIN_HEIGHT = 176;
/** Leaves the bottom right corner free for `Status`, which would otherwise cover the example. */
const EXTRA_HEIGHT = 56;

/** Which preview widths show a picture. The widths are `PreviewWidths` in `examples/`, plus the padding around them. */
const from: Record<number, string> = { 320: "", 448: "@max-[448px]:hidden", 672: "@max-[672px]:hidden" };
const until: Record<number, string> = { 448: "@min-[448px]:hidden", 672: "@min-[672px]:hidden" };

function classFor(classes: Record<number, string>, container: number) {
  const value = classes[container];
  if (value === undefined) throw new Error(`No class for previews ${container}px wide`);
  return value;
}

const sizes = (picture: Picture) =>
  Object.fromEntries(picture.sizes.flatMap(([width, height], index) => [[`--w${index + 1}`, `${width}px`], [`--h${index + 1}`, `${height}px`]])) as CSSProperties;

/** Bottom right corner. Touch screens have nothing to point with, so there it also says that the example can run. */
function Status({ state }: { state: "still" | "loading" | "failed" }) {
  const badge = "absolute right-3 bottom-3 flex h-7 items-center gap-1.5 rounded-md border bg-background px-2.5 text-xs font-medium text-muted-foreground";
  if (state === "loading") {
    return (
      <span className={cn(badge, "animate-[appear_150ms_300ms_both]")}>
        <LoaderCircle aria-hidden="true" className="size-3 animate-spin" />
        Loading
      </span>
    );
  }
  if (state === "failed") return <span className={badge}>Could not load. Try again</span>;
  return (
    <span className={cn(badge, "[@media(hover:hover)]:hidden")}>
      <Play aria-hidden="true" className="size-3" />
      Run
    </span>
  );
}

/**
 * A picture of the example, drawn by Compose when the site is built. Pointing at it, focusing it, or tapping it loads the
 * example itself, compiled to WebAssembly, and puts it in the same place.
 */
export function LivePreview({ example, height }: { example: Example; height?: number }) {
  const { resolvedTheme } = useTheme();
  const [state, setState] = useState<"still" | "loading" | "live" | "failed">("still");
  const host = useRef<HTMLDivElement>(null);
  const button = useRef<HTMLButtonElement>(null);
  const removed = useRef(false);
  const gone = useRef(false);

  useEffect(() => {
    removed.current = false;
    // Someone may have pointed at it, or tapped it, before the page could react.
    if (button.current?.matches(":hover, :focus")) void run();
    return () => {
      removed.current = true;
    };
  }, []);

  useEffect(() => {
    if (state !== "still" && state !== "failed") void loadExamples().then((app) => app.setDark(resolvedTheme === "dark"), () => {});
  }, [state, resolvedTheme]);

  async function run() {
    if (state === "loading" || state === "live") return;
    setState("loading");
    try {
      const app = await loadExamples();
      if (removed.current || !host.current) return;
      app.setDark(document.documentElement.classList.contains("dark"));
      app.mount(host.current, example.name, () => {
        // Keyboard users pressed Tab once to get here; the example takes over from the button. After a click or a tap it does not,
        // because its first control would get a focus ring that nobody asked for.
        if (host.current && button.current?.matches(":focus-visible")) app.focus(host.current);
        setState("live");
      });
    } catch (error) {
      console.error(error);
      gone.current = error instanceof ExamplesGone;
      if (!removed.current) setState("failed");
    }
  }

  const live = state === "live";
  return (
    <div data-preview={example.name} data-state={state} className="not-prose @container relative isolate overflow-hidden rounded-xl border bg-background">
      <div ref={host} className="absolute inset-0" />
      {example.pictures.map((picture, index) => {
        const next = example.pictures[index + 1];
        return (
          <div
            key={picture.container}
            aria-hidden={live || undefined}
            className={cn("relative bg-background", index > 0 && classFor(from, picture.container), next && classFor(until, next.container), live && "invisible")}
            style={{ height: Math.max(height ?? MIN_HEIGHT, picture.sizes[0][1] + EXTRA_HEIGHT) }}
          >
            <ExamplePicture picture={picture} alt={example.alt} className="kui-still" style={sizes(picture)} />
          </div>
        );
      })}
      {live ? null : (
        <button
          ref={button}
          type="button"
          aria-label="Run this example"
          onPointerEnter={(event) => event.pointerType === "mouse" && void run()}
          onFocus={() => void run()}
          onClick={() => (gone.current ? location.reload() : void run())}
          className="absolute inset-0 rounded-[inherit] -outline-offset-2"
        >
          <Status state={state} />
        </button>
      )}
    </div>
  );
}
