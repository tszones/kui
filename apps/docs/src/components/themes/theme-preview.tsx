import { useTheme } from "fumadocs-ui/provider/base";
import { LoaderCircle, Moon, Sun } from "lucide-react";
import { useEffect, useRef, useState } from "react";
import { cn } from "@/lib/cn";
import { ExamplesGone, loadExamples } from "@/lib/live-examples";
import type { Colors, Theme } from "../../../../../tooling/cli/src/theme";

const screens = [
  { name: "login-01", title: "Sign in" },
  { name: "settings-01", title: "Settings" },
  { name: "orders-01", title: "List" },
  { name: "dashboard-01", title: "Dashboard" },
];

const codes = (colors: Colors) => Object.values(colors).join(" ");

const tab =
  "flex h-8 cursor-pointer items-center gap-2 rounded-md px-3 text-sm text-muted-foreground transition-colors hover:text-foreground " +
  "has-checked:bg-secondary has-checked:font-medium has-checked:text-foreground has-focus-visible:outline-2 has-focus-visible:outline-offset-1 has-focus-visible:outline-muted-foreground";

/** Whole screens in a theme, drawn by Compose. They keep what is in them when the theme changes. */
export function ThemePreview({ theme }: { theme: Theme }) {
  const { resolvedTheme } = useTheme();
  const [own, setOwn] = useState<"light" | "dark">();
  const [screen, setScreen] = useState(screens[0]!.name);
  const [state, setState] = useState<"loading" | "live" | "failed" | "gone">("loading");
  const [attempt, setAttempt] = useState(0);
  const host = useRef<HTMLDivElement>(null);
  const mode = own ?? (resolvedTheme === "dark" ? "dark" : "light");

  // Before the effect below, so that the first frame has the theme already.
  useEffect(() => {
    void loadExamples().then((app) => {
      app.setDark(mode === "dark");
      const { sm, md, lg } = theme.radius;
      app.setTheme(codes(theme.light), codes(theme.dark), sm, md, lg, theme.spacing, theme.controlSizes);
    }, () => {});
  }, [theme, mode, attempt]);

  useEffect(() => {
    let removed = false;
    setState("loading");
    loadExamples().then(
      (app) => {
        if (!removed) app.mountThemed(host.current!, screen, () => !removed && setState("live"));
      },
      (error: unknown) => {
        console.error(error);
        if (!removed) setState(error instanceof ExamplesGone ? "gone" : "failed");
      },
    );
    return () => {
      removed = true;
    };
  }, [screen, attempt]);

  return (
    <div>
      <div className="mb-3 flex flex-wrap items-center justify-between gap-2">
        <div role="radiogroup" aria-label="Screen" className="flex gap-1 rounded-lg border p-1 max-sm:w-full max-sm:justify-between">
          {screens.map(({ name, title }) => (
            <label key={name} className={cn(tab, "max-sm:px-2")}>
              <input type="radio" name="screen" checked={screen === name} onChange={() => setScreen(name)} className="sr-only" />
              {title}
            </label>
          ))}
        </div>
        <div role="radiogroup" aria-label="Appearance" className="flex gap-1 rounded-lg border p-1">
          {([["light", "Light", Sun], ["dark", "Dark", Moon]] as const).map(([value, title, Icon]) => (
            <label key={value} className={tab}>
              <input type="radio" name="appearance" checked={mode === value} onChange={() => setOwn(value)} className="sr-only" />
              <Icon aria-hidden="true" className="size-4" />
              {title}
            </label>
          ))}
        </div>
      </div>
      <div data-screen={screen} data-state={state} className="relative isolate h-160 overflow-hidden rounded-xl border lg:h-[max(36rem,calc(100dvh-13rem))]">
        <div key={`${screen} ${attempt}`} ref={host} className={cn("absolute inset-0", state !== "live" && "invisible")} />
        {state === "live" ? null : (
          <div className="absolute inset-0 flex items-center justify-center text-sm text-muted-foreground">
            {state === "loading" ? (
              <span className="flex animate-[appear_150ms_300ms_both] items-center gap-2">
                <LoaderCircle aria-hidden="true" className="size-4 animate-spin" />
                Loading
              </span>
            ) : (
              <button
                type="button"
                onClick={() => (state === "gone" ? location.reload() : setAttempt((count) => count + 1))}
                className="rounded-lg border bg-background px-3 py-1.5 text-foreground transition-colors hover:bg-accent"
              >
                Could not load. Try again
              </button>
            )}
          </div>
        )}
      </div>
    </div>
  );
}
