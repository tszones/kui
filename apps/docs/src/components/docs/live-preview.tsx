import { useTheme } from "fumadocs-ui/provider/base";
import { LoaderCircle, Play } from "lucide-react";
import { type CSSProperties, type MouseEvent, type PointerEvent as ReactPointerEvent, useEffect, useRef, useState } from "react";
import { flushSync } from "react-dom";
import { cn } from "@/lib/cn";
import { ExamplesGone, loadExamples } from "@/lib/live-examples";
import { type Area, type Example, ExamplePicture, type Picture } from "./example-picture";

const MIN_HEIGHT = 176;
/** Leaves the bottom right corner free for `Status`, which would otherwise cover the example. */
const EXTRA_HEIGHT = 56;

/**
 * Which preview widths show a picture. The first two are `PreviewWidths` in `examples/`, plus the padding around them. The others
 * are for pictures with something open, in windows of the widths `OpenWindows`.
 */
const from: Record<number, string> = {
  448: "@max-[448px]:hidden",
  672: "@max-[672px]:hidden",
  322: "@max-[322px]:hidden",
  338: "@max-[338px]:hidden",
  354: "@max-[354px]:hidden",
  370: "@max-[370px]:hidden",
  386: "@max-[386px]:hidden",
  434: "@max-[434px]:hidden",
  450: "@max-[450px]:hidden",
  498: "@max-[498px]:hidden",
  514: "@max-[514px]:hidden",
  530: "@max-[530px]:hidden",
  658: "@max-[658px]:hidden",
  706: "@max-[706px]:hidden",
  722: "@max-[722px]:hidden",
  738: "@max-[738px]:hidden",
};
const until: Record<number, string> = {
  448: "@min-[448px]:hidden",
  672: "@min-[672px]:hidden",
  322: "@min-[322px]:hidden",
  338: "@min-[338px]:hidden",
  354: "@min-[354px]:hidden",
  370: "@min-[370px]:hidden",
  386: "@min-[386px]:hidden",
  434: "@min-[434px]:hidden",
  450: "@min-[450px]:hidden",
  498: "@min-[498px]:hidden",
  514: "@min-[514px]:hidden",
  530: "@min-[530px]:hidden",
  658: "@min-[658px]:hidden",
  706: "@min-[706px]:hidden",
  722: "@min-[722px]:hidden",
  738: "@min-[738px]:hidden",
};

function classFor(classes: Record<number, string>, container: number) {
  const value = classes[container];
  if (value === undefined) throw new Error(`No class for previews ${container}px wide`);
  return value;
}

const sizes = (picture: Picture) =>
  Object.fromEntries(picture.sizes.flatMap(([width, height], index) => [[`--w${index + 1}`, `${width}px`], [`--h${index + 1}`, `${height}px`]])) as CSSProperties;

/**
 * Lower right corner, or the upper one if that is where something may have opened. Touch screens have nothing to point with, so
 * there it also says that the example can run.
 */
function Status({ state, corner }: { state: "still" | "loading" | "failed"; corner: "top-3" | "bottom-3" }) {
  const badge = cn(corner, "absolute right-3 flex h-7 items-center gap-1.5 rounded-md border bg-background px-2.5 text-xs font-medium text-muted-foreground");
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

const covers = ([left, top, width, height]: Area, x: number, y: number) => x >= left && x < left + width && y >= top && y < top + height;

/**
 * A picture of the example, drawn by Compose when the site is built. Pointing at it, focusing it, or tapping it loads the
 * example itself, compiled to WebAssembly, and puts it in the same place. A click in the meantime is done when it is there.
 *
 * When the first control of the example opens something, such as a menu, the picture shows it open, and the example opens it
 * too before it takes over.
 *
 * With `openHeight`, the example starts closed, and the preview grows downwards to that height when it opens something. The
 * control that opens it stays where it is. If that has a text field, pointing at the picture or focusing it only loads the
 * example, because the text field takes the keyboard away from the rest of the page. A click, a tap, or Enter then opens it.
 */
export function LivePreview({ example, height, openHeight }: { example: Example; height?: number; openHeight?: number }) {
  const { resolvedTheme } = useTheme();
  const [state, setState] = useState<"still" | "loading" | "live" | "failed">("still");
  const [grown, setGrown] = useState(false);
  const host = useRef<HTMLDivElement>(null);
  const focusCanvas = useRef<(element: Element) => void>(null);
  const button = useRef<HTMLButtonElement>(null);
  const removed = useRef(false);
  const gone = useRef(false);
  const click = useRef<{ x: number; y: number; button: number; pointer: string }>(null);
  const release = useRef<Promise<void>>(null);
  const mouseInside = useRef(false);
  const enterAt = useRef<"first" | "last">("first");
  /** Where the example is while the preview is low. */
  const closed = useRef<Area>(null);

  const heightOf = (picture: Picture) => Math.max(height ?? MIN_HEIGHT, picture.sizes[0][1] + EXTRA_HEIGHT);
  const opens = example.pictures[0]?.open;

  useEffect(() => {
    removed.current = false;
    // Someone may have pointed at it, or tapped it, before the page could react.
    if (button.current?.matches(":hover, :focus")) approach();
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
      // While it loaded, someone may have gone on to another part of the page and be typing there.
      if (opens?.takesKeyboard && document.activeElement !== document.body && document.activeElement !== button.current) {
        click.current = null;
        return setState("still");
      }
      app.setDark(document.documentElement.classList.contains("dark"));
      const width = host.current.parentElement!.clientWidth;
      const picture = example.pictures.filter(({ container }, index) => index === 0 || container <= width).at(-1)!;
      const { open } = picture;
      if (openHeight) {
        const [exampleWidth, exampleHeight] = picture.sizes[0];
        closed.current = [-exampleWidth / 2, Math.trunc((heightOf(picture) - exampleHeight) / 2), exampleWidth, exampleHeight];
      }
      const middle = host.current.clientWidth / 2;
      const [x, y, mouseButton] = open?.click ?? [0, 0, 0];
      app.mount(host.current, example.name, open?.top ?? closed.current?.[1] ?? -1, open ? middle + x : -1, y, mouseButton, async () => {
        // The button that goes away now would take a click with it that is not over yet.
        while (release.current) await release.current;
        if (!host.current) return;
        // From now on a tooltip follows the mouse. Without one in here, nothing else would ever hide it.
        if (mouseButton === -1 && !mouseInside.current) app.leave(host.current);
        focusCanvas.current = (element) => app.focus(element, "none");
        // Keyboard users pressed Tab once to get here; the example takes over from the button. After a click or a tap it does not,
        // because its first control would get a focus ring that nobody asked for.
        if (button.current?.matches(":focus-visible")) app.focus(host.current, open && mouseButton !== -1 ? "none" : enterAt.current);
        // At once, or a press could still begin on the button and end on the example, where neither of them has a click.
        flushSync(() => setState("live"));
        const at = click.current;
        if (!at) return;
        // The canvas gets its new size with the next frame.
        if (growFor(at.x, at.y)) await new Promise((resolve) => requestAnimationFrame(() => requestAnimationFrame(resolve)));
        // Replaying the click focuses the canvas. Someone may have moved on while it loaded.
        if (!host.current || (document.activeElement !== document.body && !host.current.contains(document.activeElement))) return;
        // Next to what is open, it was only meant to start the example. So was a left click on something with a context menu.
        // A tooltip is in nobody's way.
        const areas = open && mouseButton !== -1 && (at.button === open.click[2] ? [open.control, open.card] : [open.card]);
        if (!areas || areas.some((area) => covers(area, at.x, at.y))) app.click(host.current, middle + at.x, at.y, at.button, at.pointer);
      });
    } catch (error) {
      console.error(error);
      gone.current = error instanceof ExamplesGone;
      if (!removed.current) setState("failed");
    }
  }

  /** Makes room for what a press on the example opens. Returns whether the preview has changed. */
  function growFor(x: number, y: number) {
    if (grown || !closed.current || !covers(closed.current, x, y)) return false;
    // At once, so that a menu is placed in the larger preview.
    flushSync(() => setGrown(true));
    return true;
  }

  function onPress(event: ReactPointerEvent<HTMLDivElement>) {
    // A finger that goes down may only scroll the page.
    if (state !== "live" || event.type !== (event.pointerType === "mouse" ? "pointerdown" : "pointerup")) return;
    // Compose handles a tap without the mouse event that normally focuses the canvas.
    // Keep its current control, including a menu item, and leave text fields alone.
    if (event.pointerType === "touch" && event.isPrimary && event.nativeEvent.composedPath()[0] instanceof HTMLCanvasElement) {
      if (host.current && !host.current.contains(document.activeElement)) focusCanvas.current?.(host.current);
    }
    const { left, top, width } = event.currentTarget.getBoundingClientRect();
    growFor(event.clientX - left - width / 2, event.clientY - top);
  }

  /** The mouse or the keyboard has come to the picture. */
  function approach() {
    if (opens?.takesKeyboard) loadExamples().catch(() => {});
    else void run();
  }

  function onPointerDown() {
    const released = new Promise<void>((resolve) => {
      // The click comes right after the pointer is up.
      const done = () => setTimeout(resolve);
      window.addEventListener("pointerup", done, { once: true });
      window.addEventListener("pointercancel", done, { once: true });
    }).then(() => {
      if (release.current === released) release.current = null;
    });
    release.current = released;
  }

  function onClick(event: MouseEvent<HTMLButtonElement>) {
    if (gone.current) return location.reload();
    // Enter and Space also click, but at no point.
    if (event.detail > 0) remember(event);
    void run();
  }

  function onContextMenu(event: MouseEvent<HTMLButtonElement>) {
    // The menu of the example, not that of the browser, which is about the picture.
    if (event.button !== 2 || opens?.click[2] !== 2) return;
    event.preventDefault();
    remember(event);
    void run();
  }

  function remember(event: MouseEvent<HTMLButtonElement>) {
    const { left, top, width } = event.currentTarget.getBoundingClientRect();
    const { pointerType } = event.nativeEvent as PointerEvent;
    // With x counted from the middle, as in the areas of the picture.
    click.current = { x: Math.round(event.clientX - left - width / 2), y: Math.round(event.clientY - top), button: event.button, pointer: pointerType || "mouse" };
  }

  const live = state === "live";
  return (
    // An even width, because half a pixel beside a dialog in the middle would be rounded in different ways.
    <div
      data-preview={example.name}
      data-state={state}
      onPointerDownCapture={onPress}
      onPointerUpCapture={onPress}
      onKeyDownCapture={({ key }) => {
        if (state === "live" && ["Enter", " ", "ArrowDown", "ArrowUp"].includes(key) && closed.current) setGrown(true);
      }}
      className="not-prose @container relative isolate w-[round(down,100%,2px)] overflow-hidden rounded-xl border bg-background"
    >
      {/* What opens can depend on the width of the window, so that has to be one that there is a picture of. */}
      <div
        ref={host}
        className={cn("absolute inset-0", opens && "supports-[width:round(up,1px,1px)]:inset-x-[calc((100%-round(up,100%,16px))/2)]")}
      />
      {example.pictures.map((picture, index) => {
        const next = example.pictures[index + 1];
        const { open } = picture;
        const backdrop = open && { "--backdrop": open.backdrop[0], "--backdrop-dark": open.backdrop[1] };
        return (
          <div
            key={picture.container}
            aria-hidden={live || undefined}
            className={cn("relative", open ? "bg-(--backdrop) dark:bg-(--backdrop-dark)" : "bg-background", index > 0 && classFor(from, picture.container), next && classFor(until, next.container), live && "invisible")}
            style={{ height: open ? picture.sizes[0][1] : Math.max(heightOf(picture), grown ? openHeight! : 0), ...backdrop } as CSSProperties}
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
          onPointerEnter={(event) => {
            if (event.pointerType !== "mouse") return;
            mouseInside.current = true;
            approach();
          }}
          onPointerLeave={() => {
            mouseInside.current = false;
          }}
          onFocus={({ currentTarget, relatedTarget }) => {
            // Shift+Tab comes from further down the page.
            const isAfter = relatedTarget instanceof Node && (currentTarget.compareDocumentPosition(relatedTarget) & Node.DOCUMENT_POSITION_FOLLOWING) !== 0;
            enterAt.current = isAfter ? "last" : "first";
            approach();
          }}
          onPointerDown={onPointerDown}
          onClick={onClick}
          onContextMenu={onContextMenu}
          className="absolute inset-0 rounded-[inherit] -outline-offset-2"
        >
          <Status state={state} corner={opens ? "top-3" : "bottom-3"} />
        </button>
      )}
    </div>
  );
}
