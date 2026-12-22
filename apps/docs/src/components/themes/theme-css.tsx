import { Collapsible } from "@base-ui/react/collapsible";
import { Link } from "@tanstack/react-router";
import { ChevronRight } from "lucide-react";
import { Fragment, type ReactNode, useId, useState } from "react";
import { packValues, type ThemeChoice } from "../../../../../tooling/cli/src/theme";
import { type FromCss, readCss, type Unused } from "../../../../../tooling/cli/src/theme-css";
import { defaultChoice, defaultValues } from "./themes";

const link = "rounded-sm text-foreground underline decoration-foreground/35 underline-offset-4 hover:decoration-current";

const reasons: Record<Unused["reason"], ReactNode> = {
  popover: "Menus and dialogs have the card colors.",
  sidebar: "The sidebar has the colors of the page.",
  chart: "Kui has no chart colors.",
  shadow: "Shadows are part of the components.",
  spacing: "Choose a size above.",
  tracking: "Set letterSpacing in KuiTypography.",
  font: <Link to="/docs/$" params={{ _splat: "theming" }} hash="your-own-font" className={link}>Add your font to KuiTheme</Link>,
  unknown: "Kui does not know these.",
};

/** What of the CSS is not in the theme, by name. */
function Report({ from }: { from: FromCss }) {
  const rows: { title: ReactNode; names: string[] }[] = [
    ...from.unreadable.map(({ name, value }) => ({ title: "Not a color or size that can be read, so the default is used.", names: [`${name}: ${value}`] })),
    ...from.missing.map(({ palette, names }) => ({ title: `Not in the CSS for ${palette}, so the default is used.`, names })),
    ...from.unused.map(({ reason, names }) => ({ title: reasons[reason], names })),
  ];
  if (rows.length === 0) return null;
  return (
    <div className="mt-3 text-sm">
      <p className="font-medium">Not taken over</p>
      <ul className="mt-2 flex flex-col gap-2.5">
        {rows.map(({ title, names }) => (
          <li key={names[0]} className="leading-5">
            {title}
            <span className="mt-0.5 block font-mono text-xs leading-5 break-words text-muted-foreground">
              {names.map((name, index) => (
                <Fragment key={name}>
                  <span className="inline-block max-w-full">
                    {name}
                    {index < names.length - 1 ? "," : null}
                  </span>{" "}
                </Fragment>
              ))}
            </span>
          </li>
        ))}
      </ul>
    </div>
  );
}

/** Colors and corners from the CSS variables of a web app. `children` are about the colors, and come before what was left out. */
export function ThemeCss({ choice, onChange, children }: { choice: ThemeChoice; onChange: (choice: ThemeChoice) => void; children?: ReactNode }) {
  const [open] = useState(choice.packed !== undefined);
  const [text, setText] = useState("");
  const [error, setError] = useState<string>();
  const [from, setFrom] = useState<FromCss>();
  const id = useId();

  function read(css: string) {
    setText(css);
    setError(undefined);
    if (css.trim() === "") return;
    try {
      const result = readCss(css, defaultValues);
      setFrom(result);
      onChange({ ...defaultChoice, sizes: choice.sizes, packed: packValues(result.values) });
    } catch (problem) {
      setError((problem as Error).message);
    }
  }

  return (
    <Collapsible.Root defaultOpen={open}>
      <Collapsible.Trigger className="group flex items-center gap-1.5 rounded-sm text-sm font-medium">
        <ChevronRight aria-hidden="true" className="size-4 text-muted-foreground transition-transform group-data-panel-open:rotate-90" />
        Colors from CSS
      </Collapsible.Trigger>
      <Collapsible.Panel className="pt-2">
        <label htmlFor={id} className="block text-sm leading-6 text-muted-foreground">
          Paste the variables of a shadcn/ui theme, such as one from{" "}
          <a href="https://tweakcn.com" className={link}>tweakcn</a>.
        </label>
        <textarea
          id={id}
          value={text}
          onChange={(event) => read(event.target.value)}
          placeholder={":root {\n  --background: oklch(1 0 0);\n  …\n}\n.dark {\n  …\n}"}
          spellCheck={false}
          autoCapitalize="off"
          autoComplete="off"
          aria-invalid={error ? true : undefined}
          className="mt-2 block h-36 w-full resize-y rounded-lg border border-input bg-background p-2.5 font-mono text-base leading-5 outline-offset-2 placeholder:text-muted-foreground sm:text-xs sm:leading-5"
        />
        <div role="status">
          {error ? <p className="mt-2 text-sm leading-5 text-destructive">{error}</p> : null}
        </div>
        {children}
        <div role="status">
          {from && !error && choice.packed !== undefined && text.trim() !== "" ? <Report from={from} /> : null}
        </div>
      </Collapsible.Panel>
    </Collapsible.Root>
  );
}
