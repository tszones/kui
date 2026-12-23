import { useTheme } from "fumadocs-ui/provider/base";
import { LoaderCircle, Monitor, Play, Smartphone, Tablet } from "lucide-react";
import { useEffect, useLayoutEffect, useRef, useState } from "react";
import windows from "virtual:kui-screens";
import { cn } from "@/lib/cn";
import { ExamplesGone, loadExamples } from "@/lib/live-examples";
import { WindowPicture } from "./window-picture";

type Size = "phone" | "tablet" | "desktop";

const sizes: { size: Size; label: string; Icon: typeof Monitor }[] = [
  { size: "phone", label: "Phone", Icon: Smartphone },
  { size: "tablet", label: "Tablet", Icon: Tablet },
  { size: "desktop", label: "Desktop", Icon: Monitor },
];

/**
 * A whole screen in a window of three widths. Like `LivePreview`, it starts as a picture that Compose drew when the site was
 * built, and runs as WebAssembly once someone points at it, focuses it, or taps it. Then another width keeps what is in it.
 *
 * A window that does not fit is drawn smaller, with the layout of its real width.
 */
export function ScreenPreview({ name, title }: { name: string; title: string }) {
  const { resolvedTheme } = useTheme();
  const [size, setSize] = useState<Size>("desktop");
  const [state, setState] = useState<"still" | "loading" | "live" | "failed">("still");
  const host = useRef<HTMLDivElement>(null);
  const button = useRef<HTMLButtonElement>(null);
  const removed = useRef(false);
  const gone = useRef(false);
  const window = windows[name]![size];
  const live = state === "live";

  // A desktop would be too small to read on a phone.
  useLayoutEffect(() => {
    if (matchMedia("(width < 48rem)").matches) setSize("phone");
  }, []);

  useEffect(() => {
    removed.current = false;
    return () => {
      removed.current = true;
    };
  }, []);

  useEffect(() => {
    if (state !== "live" && state !== "loading") return;
    void loadExamples().then((app) => {
      app.setDark(resolvedTheme === "dark");
      app.setScreenSize(size);
    }, () => {});
  }, [state, resolvedTheme, size]);

  async function run() {
    if (state === "loading" || state === "live") return;
    setState("loading");
    try {
      const app = await loadExamples();
      if (removed.current || !host.current) return;
      app.setDark(document.documentElement.classList.contains("dark"));
      app.setScreenSize(size);
      app.mountScreen(host.current, name, () => {
        if (host.current && button.current?.matches(":focus-visible")) app.focus(host.current, "first");
        setState("live");
      });
    } catch (error) {
      console.error(error);
      gone.current = error instanceof ExamplesGone;
      if (!removed.current) setState("failed");
    }
  }

  return (
    <div>
      <div role="radiogroup" aria-label="Window" className="mb-4 flex w-fit gap-1 rounded-lg border p-1">
        {sizes.map(({ size: value, label, Icon }) => (
          <label
            key={value}
            className={cn(
              "flex h-8 cursor-pointer items-center gap-2 rounded-md px-3 text-sm transition-colors has-focus-visible:outline-2 has-focus-visible:outline-offset-1 has-focus-visible:outline-muted-foreground",
              value === size ? "bg-secondary font-medium text-foreground" : "text-muted-foreground hover:text-foreground",
            )}
          >
            <input type="radio" name="window" value={value} checked={value === size} onChange={() => setSize(value)} className="sr-only" />
            <Icon aria-hidden="true" className="size-4" />
            {label}
          </label>
        ))}
      </div>
      <div className="flex justify-center rounded-xl border bg-subtle p-3 md:p-6">
        <div
          data-screen={name}
          data-state={state}
          className="relative isolate w-full overflow-hidden rounded-lg border bg-background"
          // The border is around the window and not a part of it.
          style={{ maxWidth: window.width + 2, aspectRatio: `${window.width} / ${window.height}` }}
        >
          <div ref={host} className="absolute inset-0" />
          <div aria-hidden={live || undefined} className={cn("absolute inset-0 bg-background", live && "invisible")}>
            <WindowPicture window={window} alt={`${title} in a ${size} window`} className="size-full" />
          </div>
          {live ? null : (
            <button
              ref={button}
              type="button"
              aria-label="Run this screen"
              onPointerEnter={(event) => event.pointerType === "mouse" && void run()}
              onFocus={() => void run()}
              onClick={() => (gone.current ? location.reload() : void run())}
              className="absolute inset-0 rounded-[inherit] -outline-offset-2"
            >
              <span
                className={cn(
                  "absolute right-3 bottom-3 flex h-7 items-center gap-1.5 rounded-md border bg-background px-2.5 text-xs font-medium text-muted-foreground",
                  state === "loading" && "animate-[appear_150ms_300ms_both]",
                  state === "still" && "[@media(hover:hover)]:hidden",
                )}
              >
                {state === "loading" ? <LoaderCircle aria-hidden="true" className="size-3 animate-spin" /> : state === "still" ? <Play aria-hidden="true" className="size-3" /> : null}
                {state === "loading" ? "Loading" : state === "still" ? "Run" : "Could not load. Try again"}
              </span>
            </button>
          )}
        </div>
      </div>
    </div>
  );
}
