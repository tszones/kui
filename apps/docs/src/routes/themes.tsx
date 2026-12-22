import { createFileRoute, Link } from "@tanstack/react-router";
import { Check, Link2, RotateCcw } from "lucide-react";
import { useCallback, useDeferredValue, useEffect, useMemo, useRef, useState } from "react";
import { Kui } from "@/components/docs/cli-setup";
import { CopyButton, useCopy } from "@/components/docs/copy-button";
import { KotlinCode } from "@/components/docs/kotlin-code";
import { SiteFooter } from "@/components/site/site-footer";
import { ThemeControls } from "@/components/themes/theme-controls";
import { ThemeCss } from "@/components/themes/theme-css";
import { ThemePreview } from "@/components/themes/theme-preview";
import { choiceOf, defaultChoice, highlightedAs, kotlinOf, readName, valuesOf } from "@/components/themes/themes";
import { type KotlinSource, loadSource } from "@/lib/registry";
import { pageMeta, site } from "@/lib/site";
import { type Check as ContrastCheck, checkContrast, packValues, readableAccent, readableColors, type Theme, type ThemeChoice, themeName } from "../../../../tooling/cli/src/theme";

export const Route = createFileRoute("/themes")({
  validateSearch: (search: Record<string, unknown>): { theme?: string } => ({ theme: readName(search.theme) }),
  head: () =>
    pageMeta({
      title: `Themes – ${site.name}`,
      description: "Choose the colors, corners, and sizes of your app, see them in whole screens, and copy one command or one Kotlin file.",
      path: "/themes",
    }),
  component: Themes,
});

/** The choice, and the address that follows it. Back and forward change the choice. */
function useChoice(): [ThemeChoice, (choice: ThemeChoice) => void] {
  const { theme } = Route.useSearch();
  const navigate = Route.useNavigate();
  const [name, setName] = useState(theme);
  const written = useRef(theme);
  useEffect(() => {
    if (theme === written.current) return;
    written.current = theme;
    setName(theme);
  }, [theme]);
  useEffect(() => {
    if (name === written.current) return;
    // Dragging in a color picker changes it many times a second, and browsers allow few changes of the address.
    const timer = window.setTimeout(() => {
      written.current = name;
      void navigate({ search: { theme: name }, replace: true, resetScroll: false });
    }, 300);
    return () => window.clearTimeout(timer);
  }, [name, navigate]);
  return [useMemo(() => choiceOf(name), [name]), useCallback((choice: ThemeChoice) => setName(readName(themeName(choice))), [])];
}

const words = (role: string) => role.replace(/[A-Z]/g, (letter) => ` ${letter.toLowerCase()}`);
const palettes = { light: "light", dark: "dark", highContrastLight: "high contrast light", highContrastDark: "high contrast dark" };

/** One line for each color, with everything that it is hard to tell apart from. */
function group(failed: ContrastCheck[]) {
  const groups = new Map<string, ContrastCheck & { surfaces: string[] }>();
  for (const check of failed) {
    const key = `${check.palette} ${check.color}`;
    const known = groups.get(key);
    if (!known) groups.set(key, { ...check, surfaces: [check.on] });
    else groups.set(key, { ...(check.ratio < known.ratio ? check : known), surfaces: [...known.surfaces, check.on] });
  }
  return [...groups.values()];
}

const listFormat = new Intl.ListFormat("en-US", { type: "conjunction" });

/** The pairs of colors that are hard to tell apart, and the way out. */
function Contrast({ failed, theme, choice, onChange }: { failed: ContrastCheck[]; theme: Theme; choice: ThemeChoice; onChange: (choice: ThemeChoice) => void }) {
  const better = choice.accent && readableAccent(choice.accent, theme).toLowerCase();
  const button = "mt-3 flex h-8 items-center gap-2 rounded-md border px-2.5 text-sm transition-colors hover:bg-accent";
  return (
    <div role="status">
      {failed.length === 0 ? null : (
        <div className="rounded-lg border border-destructive p-3 text-sm">
          <p className="font-medium">Hard to read</p>
          <ul className="mt-2 flex flex-col gap-2">
            {group(failed).map(({ palette, color, on, surfaces, ratio, minimum }) => (
              <li key={`${palette} ${color}`} className="flex gap-2.5">
                <span
                  aria-hidden="true"
                  className="mt-0.5 flex h-7 w-9 shrink-0 items-center justify-center rounded-md border text-[13px] font-medium"
                  style={{ color: `#${theme[palette][color]}`, background: `#${theme[palette][on]}` }}
                >
                  Aa
                </span>
                <span className="leading-5">
                  {words(color)} on {listFormat.format(surfaces.map(words))}
                  <span className="block text-muted-foreground tabular-nums">
                    {palettes[palette]}, {(Math.floor(ratio * 10) / 10).toFixed(1)}:1, needs {minimum}:1
                  </span>
                </span>
              </li>
            ))}
          </ul>
          {better && better !== choice.accent ? (
            <button type="button" onClick={() => onChange({ ...choice, accent: better })} className={button}>
              <span aria-hidden="true" className="size-3.5 rounded-full" style={{ background: `#${better}` }} />
              Use <span className="font-mono text-[13px]">{better}</span>
            </button>
          ) : null}
          {choice.packed === undefined ? null : (
            <button
              type="button"
              onClick={() => onChange({ ...choice, packed: packValues({ light: readableColors(theme.light, "light"), dark: readableColors(theme.dark, "dark"), radius: theme.radius }) })}
              className={button}
            >
              Adjust these colors
            </button>
          )}
        </div>
      )}
    </div>
  );
}

function CopyLink() {
  const [copied, copy] = useCopy(() => location.href);
  return (
    <button type="button" onClick={copy} className="flex h-8 items-center gap-1.5 rounded-md px-2 text-sm text-muted-foreground transition-colors hover:bg-accent hover:text-foreground">
      {copied ? <Check aria-hidden="true" className="size-4" /> : <Link2 aria-hidden="true" className="size-4" />}
      {copied ? "Copied" : "Copy link"}
    </button>
  );
}

function ThemeSource({ choice }: { choice: ThemeChoice }) {
  const [source, setSource] = useState<KotlinSource>();
  const [failed, setFailed] = useState(false);
  const code = useDeferredValue(useMemo(() => kotlinOf(choice), [choice]));
  useEffect(() => {
    loadSource("theme/files/KuiThemeDefaults.kt").then(setSource, () => setFailed(true));
  }, []);
  const shown = useMemo(() => source && highlightedAs(source, code), [source, code]);
  return (
    <div className="overflow-hidden rounded-xl border">
      <div className="flex h-11 items-center justify-between border-b pr-2 pl-4 font-mono text-[13px]">
        KuiThemeDefaults.kt
        <CopyButton label="Copy KuiThemeDefaults.kt" text={() => kotlinOf(choice)} />
      </div>
      {failed ? <p className="p-4 text-sm text-muted-foreground">Could not load this file. Reload the page to try again.</p> : null}
      {shown ? <KotlinCode source={shown} className="h-120" /> : failed ? null : <div className="h-120 bg-code" />}
    </div>
  );
}

function Themes() {
  const [choice, setChoice] = useChoice();
  const theme = useMemo(() => valuesOf(choice), [choice]);
  const failed = useMemo(() => checkContrast(theme).filter(({ passes }) => !passes), [theme]);
  const name = themeName(choice);
  const contrast = <Contrast failed={failed} theme={theme} choice={choice} onChange={setChoice} />;
  const isDefault = name === themeName(defaultChoice);
  return (
    <>
      <main className="mx-auto w-full max-w-(--fd-layout-width) flex-1 px-4 pb-20 md:px-6">
        <div className="pt-10 pb-8 md:pt-14">
          <h1 className="text-3xl font-semibold tracking-[-0.035em] md:text-[2.75rem] md:leading-tight">Themes</h1>
          <p className="mt-3 max-w-2xl text-base leading-7 text-pretty text-muted-foreground">
            Choose how your app looks, then copy one command or one Kotlin file.{" "}
            <Link to="/docs/$" params={{ _splat: "theming" }} className="rounded-sm text-foreground underline decoration-foreground/35 underline-offset-4 hover:decoration-current">
              How themes work
            </Link>
          </p>
        </div>
        <div className="grid gap-x-8 gap-y-8 lg:grid-cols-[17rem_minmax(0,1fr)] xl:grid-cols-[20rem_minmax(0,1fr)]">
          <div className="flex flex-col gap-6">
            <ThemeControls choice={choice} onChange={(part, value) => setChoice({ ...choice, ...(part === "sizes" ? {} : { packed: undefined }), [part]: value })} />
            <div>
              {choice.packed === undefined ? <div className="*:not-empty:mb-6">{contrast}</div> : null}
              <ThemeCss choice={choice} onChange={setChoice}>
                {choice.packed === undefined ? null : <div className="*:not-empty:mt-3">{contrast}</div>}
              </ThemeCss>
            </div>
            <div className="-ml-2 flex items-center gap-1">
              <CopyLink />
              {isDefault ? null : (
                <button type="button" onClick={() => setChoice(defaultChoice)} className="flex h-8 items-center gap-1.5 rounded-md px-2 text-sm text-muted-foreground transition-colors hover:bg-accent hover:text-foreground">
                  <RotateCcw aria-hidden="true" className="size-4" />
                  Reset
                </button>
              )}
            </div>
          </div>
          <ThemePreview theme={theme} />
        </div>
        <div className="mt-14 grid gap-x-10 gap-y-6 lg:grid-cols-[minmax(0,1fr)_minmax(0,1.4fr)]">
          <div className="min-w-0">
            <h2 className="text-xl font-semibold tracking-tight">Use this theme</h2>
            <Kui className="mt-4 mb-3">{`add theme --theme ${name}`}</Kui>
            <p className="text-sm leading-6 text-muted-foreground">
              Works in a new project and in one that has components. If you have edited the theme, the command leaves it alone and says how to merge the two.
            </p>
            <p className="mt-3 text-sm leading-6 text-muted-foreground">
              Without the command, replace the content of <code className="font-mono text-[13px] text-foreground">KuiThemeDefaults.kt</code>. Keep the <code className="font-mono text-[13px] text-foreground">package</code> line of your file.
            </p>
          </div>
          <ThemeSource choice={choice} />
        </div>
      </main>
      <SiteFooter />
    </>
  );
}
