import excerpts from "virtual:kui-editable";
import { Pause, Play, RotateCcw } from "lucide-react";
import { type CSSProperties, type KeyboardEvent, type PointerEvent, useRef } from "react";
import { cn } from "@/lib/cn";
import { site } from "@/lib/site";
import { type EditKey, type Edits, isColor, type Mode, names, ranges, swatches } from "./use-edits";

type EditableLine = (typeof excerpts)[number]["lines"][number];

const fileName = (path: string) => path.slice(path.lastIndexOf("/") + 1);
const fileOf = (key: EditKey) => excerpts.find(({ lines }) => lines.some(({ edit }) => edit?.key === key))!.file;
const files = [...new Set(excerpts.map(({ file }) => file))];

const token =
  "relative -mx-0.5 inline-flex items-center rounded-[4px] px-1 leading-5 font-medium outline-offset-1 transition-colors select-none " +
  "after:absolute after:-inset-x-2 after:-inset-y-1 " +
  "bg-foreground/10 text-foreground hover:bg-foreground/20 data-active:bg-foreground data-active:text-background";

function NumberToken({ name, edits }: { name: Exclude<EditKey, "primary" | "border">; edits: Edits }) {
  const drag = useRef<{ x: number; value: number }>(undefined);
  const value = edits.values[name];
  const [min, max] = ranges[name];

  function onKeyDown(event: KeyboardEvent) {
    const next = {
      ArrowUp: value + 1,
      ArrowRight: value + 1,
      ArrowDown: value - 1,
      ArrowLeft: value - 1,
      PageUp: value + 4,
      PageDown: value - 4,
      Home: min,
      End: max,
    }[event.key];
    if (next === undefined) return;
    event.preventDefault();
    edits.set(name, next);
  }

  return (
    <span
      role="slider"
      tabIndex={0}
      aria-label={names[name]}
      aria-valuemin={min}
      aria-valuemax={max}
      aria-valuenow={value}
      aria-valuetext={`${value}.dp`}
      data-active={edits.active === name || undefined}
      onKeyDown={onKeyDown}
      onPointerDown={(event: PointerEvent) => {
        if (event.button !== 0) return;
        event.currentTarget.setPointerCapture(event.pointerId);
        drag.current = { x: event.clientX, value };
        edits.select(name);
      }}
      onPointerMove={(event) => drag.current && edits.set(name, drag.current.value + (event.clientX - drag.current.x) / 7)}
      onPointerUp={() => (drag.current = undefined)}
      onPointerCancel={() => (drag.current = undefined)}
      className={cn(token, "cursor-ew-resize touch-pan-y")}
    >
      {value}
    </span>
  );
}

function ColorToken({ name, mode, edits }: { name: "primary" | "border"; mode: Mode; edits: Edits }) {
  const value = edits.values[mode][name];
  const options = swatches[mode][name];
  return (
    <button
      type="button"
      aria-label={`${names[name]}, ${value}`}
      aria-pressed={edits.active === name}
      data-active={edits.active === name || undefined}
      onClick={() => {
        // A second press steps to the next color, so the token works without the row below.
        if (edits.active === name) edits.set(name, options[(options.indexOf(value) + 1) % options.length]!);
        else edits.select(name);
      }}
      className={cn(token, "gap-1.5")}
    >
      {value}
      <span aria-hidden="true" className="size-2.5 rounded-[2px] outline outline-current/40" style={{ backgroundColor: `#${value}` }} />
    </button>
  );
}

function Line({ line, mode, edits }: { line: EditableLine; mode?: Mode; edits: Edits }) {
  const key = line.edit?.key as EditKey | undefined;
  return (
    <>
      {line.folded > 0 ? (
        <div aria-hidden="true" className="flex h-3.5 items-center text-muted-foreground select-none">
          <span className="w-10 shrink-0 max-lg:hidden" />
          <span className="pl-4 text-[10px] leading-none tracking-widest">···</span>
        </div>
      ) : null}
      <div className={cn("flex h-[1.375rem] items-center", key === edits.active && "bg-foreground/5")}>
        <span aria-hidden="true" className={cn("w-10 shrink-0 pr-2 text-right text-xs select-none max-lg:hidden", key === edits.active ? "text-foreground" : "text-muted-foreground")}>{line.number}</span>
        <code className="whitespace-pre">
          <span dangerouslySetInnerHTML={{ __html: line.html }} />
          {key && line.edit ? (
            <>
              {isColor(key) ? <ColorToken name={key} mode={mode!} edits={edits} /> : <NumberToken name={key} edits={edits} />}
              <span dangerouslySetInnerHTML={{ __html: line.edit.rest }} />
            </>
          ) : null}
        </code>
      </div>
    </>
  );
}

/** The three files the interface reads, with real line numbers. Phones show the one being edited. */
function Files({ edits }: { edits: Edits }) {
  const current = fileOf(edits.active);
  return (
    <>
      <div role="group" aria-label="File" className="flex border-b px-1.5 lg:hidden">
        {files.map((file) => (
          <button
            key={file}
            type="button"
            aria-pressed={file === current}
            onClick={() => edits.select(excerpts.find((entry) => entry.file === file)!.lines.flatMap(({ edit }) => edit ?? []).at(-1)!.key as EditKey)}
            className="h-10 border-b-2 border-transparent px-2.5 font-mono text-xs text-muted-foreground -outline-offset-2 aria-pressed:border-foreground aria-pressed:text-foreground"
          >
            {fileName(file)}
          </button>
        ))}
      </div>
      <div className="kui-source fd-scroll-container overflow-x-auto font-mono text-xs max-lg:grid max-lg:py-2 lg:text-[13px]">
        {excerpts.map(({ file, target, appearance, lines }) => (
          <div
            key={file + appearance}
            className={cn(
              "min-w-max max-lg:col-start-1 max-lg:row-start-1 max-lg:px-4 md:max-lg:px-6 lg:border-t lg:py-2 lg:first:border-t-0",
              appearance === "light" && "dark:hidden",
              appearance === "dark" && "hidden dark:block",
              file !== current && "max-lg:invisible",
            )}
          >
            <a
              href={`${site.repo}/blob/main/registry/${file}`}
              className="mb-0.5 inline-block rounded-sm pl-10 text-xs leading-6 text-muted-foreground hover:text-foreground max-lg:hidden"
            >
              {target}
            </a>
            {lines.map((line) => (
              <Line key={line.number} line={line} mode={appearance} edits={edits} />
            ))}
          </div>
        ))}
      </div>
    </>
  );
}

function Control({ edits }: { edits: Edits }) {
  const { active, mode, values, set } = edits;
  if (!isColor(active)) {
    const [min, max] = ranges[active];
    return (
      <input
        type="range"
        aria-label={`${names[active]} in dp`}
        min={min}
        max={max}
        value={values[active]}
        onChange={(event) => set(active, event.target.valueAsNumber)}
        className="kui-range w-full min-w-0 md:max-w-56"
        style={{ "--fill": `${((values[active] - min) / (max - min)) * 100}%` } as CSSProperties}
      />
    );
  }
  return (
    <div role="radiogroup" aria-label={names[active]} className="flex items-center gap-1.5 md:gap-2">
      {swatches[mode][active].map((color) => (
        <label
          key={color}
          className="relative flex size-6 cursor-pointer items-center justify-center rounded-full border border-transparent has-checked:border-foreground has-focus-visible:outline-2 has-focus-visible:outline-offset-2 has-focus-visible:outline-muted-foreground"
        >
          <input
            type="radio"
            name={`edit-${active}`}
            aria-label={`#${color}`}
            checked={values[mode][active] === color}
            onChange={() => set(active, color)}
            className="absolute inset-0 cursor-pointer appearance-none opacity-0"
          />
          <span className="size-4 rounded-full outline outline-foreground/15" style={{ backgroundColor: `#${color}` }} />
        </label>
      ))}
    </div>
  );
}

const barButton =
  "inline-flex size-9 shrink-0 items-center justify-center rounded-lg text-muted-foreground transition-colors hover:bg-accent hover:text-foreground aria-disabled:cursor-default aria-disabled:opacity-40 aria-disabled:hover:bg-transparent aria-disabled:hover:text-muted-foreground [&_svg]:size-4";

export function SourceEditor({ edits, className }: { edits: Edits; className?: string }) {
  return (
    <div role="group" aria-label="Edit the source" className={className}>
      <Files edits={edits} />
      <div className="sticky bottom-0 mt-auto z-2 flex h-12 items-center gap-2 border-t bg-background pr-1.5 pl-4 md:pl-6 lg:pl-10">
        <span aria-hidden="true" className="w-24 shrink-0 truncate font-mono text-xs text-muted-foreground max-[25rem]:hidden md:w-32">{names[edits.active]}</span>
        <div className="flex min-w-0 flex-1 items-center">
          <Control edits={edits} />
        </div>
        <button type="button" aria-label="Reset values" title="Reset values" aria-disabled={!edits.changed} onClick={edits.reset} className={barButton}>
          <RotateCcw aria-hidden="true" />
        </button>
        <button type="button" data-demo-toggle aria-label={edits.auto ? "Pause demo" : "Play demo"} title={edits.auto ? "Pause demo" : "Play demo"} onClick={edits.toggleAuto} className={barButton}>
          {edits.auto ? <Pause aria-hidden="true" /> : <Play aria-hidden="true" />}
        </button>
      </div>
    </div>
  );
}
