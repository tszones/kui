import { type ReactNode, useEffect, useId, useState } from "react";
import { cn } from "@/lib/cn";
import type { ThemeChoice } from "../../../../../tooling/cli/src/theme";
import { themes, valuesOf } from "./themes";

type Part = keyof ThemeChoice;
type Set = (part: Part, value: string | undefined) => void;

const option =
  "relative flex cursor-pointer items-center gap-2 rounded-lg border bg-background px-2.5 text-sm transition-colors hover:border-foreground/30 " +
  "has-checked:border-foreground has-checked:font-medium has-focus-visible:outline-2 has-focus-visible:outline-offset-2 has-focus-visible:outline-muted-foreground";

function Options({ part, title, options, value, onChange, columns, children }: {
  part: Part;
  title: string;
  options: { name: string | undefined; title: string; mark?: ReactNode }[];
  value: string | undefined;
  onChange: Set;
  columns: string;
  children?: ReactNode;
}) {
  return (
    <fieldset>
      <legend className="mb-2 text-sm font-medium">{title}</legend>
      <div className={cn("grid gap-2", columns)}>
        {options.map(({ name, title, mark }) => (
          <label key={title} className={cn(option, "h-10")}>
            <input type="radio" name={part} checked={value === name} onChange={() => onChange(part, name)} className="sr-only" />
            {mark}
            {title}
          </label>
        ))}
      </div>
      {children}
    </fieldset>
  );
}

const css = (color: string | undefined) => `#${color}`;

/** Left as in light, right as in dark. */
function ColorMark({ choice }: { choice: ThemeChoice }) {
  const { light, dark } = valuesOf(choice);
  return (
    <span aria-hidden="true" className="flex size-4 shrink-0 overflow-hidden rounded-full border border-foreground/20">
      <span className="flex-1" style={{ background: css(light.primary) }} />
      <span className="flex-1" style={{ background: css(dark.primary) }} />
    </span>
  );
}

function GrayMark({ choice }: { choice: ThemeChoice }) {
  const { light, dark } = valuesOf(choice);
  return (
    <span aria-hidden="true" className="flex h-4 w-6 shrink-0 overflow-hidden rounded-[4px] border border-foreground/20">
      {[light.muted, light.input, dark.muted].map((color, index) => (
        <span key={index} className="flex-1" style={{ background: css(color) }} />
      ))}
    </span>
  );
}

function CornerMark({ choice }: { choice: ThemeChoice }) {
  return <span aria-hidden="true" className="size-4 shrink-0 border-t-[1.5px] border-l-[1.5px] border-current" style={{ borderTopLeftRadius: Math.min(16, valuesOf(choice).radius.md) }} />;
}

/** Three or six digits, with or without `#`. */
function readColor(text: string): string | undefined {
  const digits = text.trim().replace(/^#/, "").toLowerCase();
  if (/^[0-9a-f]{6}$/.test(digits)) return digits;
  return /^[0-9a-f]{3}$/.test(digits) ? [...digits].map((digit) => digit + digit).join("") : undefined;
}

function OwnColor({ value, onChange }: { value: string | undefined; onChange: (color: string) => void }) {
  const [text, setText] = useState(value ?? "");
  const id = useId();
  useEffect(() => {
    // Not while the same color is being typed in another way, such as with `#` or three digits.
    setText((current) => (readColor(current) === value ? current : (value ?? "")));
  }, [value]);
  const invalid = text.trim() !== "" && readColor(text) === undefined;
  return (
    <div className={cn("mt-2 flex h-10 items-center gap-2.5 rounded-lg border bg-background pl-2.5", value && "border-foreground")}>
      <span className="relative size-4 shrink-0 overflow-hidden rounded-full border border-foreground/20" style={value ? { background: css(value) } : undefined}>
        <input
          type="color"
          aria-label="Pick your color"
          value={css(value ?? "7c3aed")}
          onChange={(event) => onChange(event.target.value.slice(1).toLowerCase())}
          className="absolute -inset-3 size-10 cursor-pointer opacity-0"
        />
      </span>
      <label htmlFor={id} className="shrink-0 text-sm">Your color</label>
      <input
        id={id}
        value={text}
        placeholder="7c3aed"
        spellCheck={false}
        autoComplete="off"
        autoCapitalize="off"
        aria-invalid={invalid || undefined}
        onChange={(event) => {
          setText(event.target.value);
          const color = readColor(event.target.value);
          if (color) onChange(color);
        }}
        onBlur={() => setText(value ?? "")}
        className="h-full min-w-0 flex-1 rounded-r-lg bg-transparent pr-3 text-right font-mono text-base outline-offset-2 placeholder:text-muted-foreground aria-invalid:text-destructive sm:text-[13px]"
      />
    </div>
  );
}

const optionsOf = (parts: Record<string, { title: string }>) => Object.entries(parts).map(([name, { title }]) => ({ name, title }));

export function ThemeControls({ choice, onChange }: { choice: ThemeChoice; onChange: Set }) {
  // Colors from CSS are none of these. Choosing one of these replaces them.
  const own = <T,>(value: T) => (choice.packed === undefined ? value : "css");
  const named = choice.accent === undefined || Object.hasOwn(themes.accents, choice.accent);
  const [square, sharp, round] = optionsOf(themes.corners);
  const [compact, touch] = optionsOf(themes.sizes);
  return (
    <div className="flex flex-col gap-6">
      <Options
        part="accent"
        title="Color"
        columns="grid-cols-2 sm:grid-cols-3 lg:grid-cols-2"
        value={own(named ? choice.accent : "own")}
        onChange={onChange}
        options={[{ name: undefined, title: "Default" }, ...optionsOf(themes.accents)].map((entry) => ({
          ...entry,
          mark: <ColorMark choice={{ base: choice.base, accent: entry.name }} />,
        }))}
      >
        <OwnColor value={named ? undefined : choice.accent} onChange={(color) => onChange("accent", color)} />
      </Options>
      <Options
        part="base"
        title="Grays"
        columns="grid-cols-3 lg:grid-cols-1 xl:grid-cols-3"
        value={own(choice.base)}
        onChange={onChange}
        options={optionsOf(themes.bases).map((entry) => ({ ...entry, mark: <GrayMark choice={{ base: entry.name }} /> }))}
      />
      <Options
        part="corners"
        title="Corners"
        columns="grid-cols-2 sm:grid-cols-4 lg:grid-cols-2"
        value={own(choice.corners)}
        onChange={onChange}
        options={[square!, sharp!, { name: undefined, title: "Default" }, round!].map((entry) => ({
          ...entry,
          mark: <CornerMark choice={{ base: choice.base, corners: entry.name }} />,
        }))}
      />
      <Options
        part="sizes"
        title="Sizes"
        columns="grid-cols-3"
        value={choice.sizes}
        onChange={onChange}
        options={[compact!, { name: undefined, title: "Default" }, touch!]}
      />
    </div>
  );
}
