import excerpts from "virtual:kui-editable";
import { useTheme } from "fumadocs-ui/provider/base";
import { type CSSProperties, type FocusEvent, type KeyboardEvent, type PointerEvent, type RefObject, useEffect, useMemo, useRef, useState } from "react";

export type Mode = "light" | "dark";
export type EditKey = "radiusSm" | "radiusMd" | "radiusLg" | "cardBorder" | "primary" | "border";
type NumberKey = Exclude<EditKey, "primary" | "border">;
type ColorKey = Extract<EditKey, "primary" | "border">;
type Values = Record<NumberKey, number> & Record<Mode, Record<ColorKey, string>>;

function sourceValue(key: EditKey, mode?: Mode): string {
  for (const { appearance, lines } of excerpts) {
    if (mode && appearance !== mode) continue;
    for (const { edit } of lines) if (edit?.key === key) return edit.value;
  }
  throw new Error(`No ${key} in virtual:kui-editable`);
}

/** The values the registry ships. */
export const defaults: Values = {
  radiusSm: Number(sourceValue("radiusSm")),
  radiusMd: Number(sourceValue("radiusMd")),
  radiusLg: Number(sourceValue("radiusLg")),
  cardBorder: Number(sourceValue("cardBorder")),
  light: { primary: sourceValue("primary", "light"), border: sourceValue("border", "light") },
  dark: { primary: sourceValue("primary", "dark"), border: sourceValue("border", "dark") },
};

/** `BorderStroke(0.dp)` still draws a hairline in Compose, so the border stops at 1. */
export const ranges: Record<NumberKey, [min: number, max: number]> = {
  radiusSm: [0, 12],
  radiusMd: [0, 20],
  radiusLg: [0, 28],
  cardBorder: [1, 4],
};

/** Each primary keeps at least 4.5:1 against the `primaryForeground` in the source. */
export const swatches: Record<Mode, Record<ColorKey, string[]>> = {
  light: {
    primary: [defaults.light.primary, "1D4ED8", "15803D", "C2410C", "BE185D"],
    border: [defaults.light.border, "A1A1AA", "93C5FD", "86EFAC", "FDBA74"],
  },
  dark: {
    primary: [defaults.dark.primary, "93C5FD", "86EFAC", "FDBA74", "F9A8D4"],
    border: [defaults.dark.border, "71717A", "1D4ED8", "15803D", "C2410C"],
  },
};

export const names: Record<EditKey, string> = {
  radiusSm: "radius.sm",
  radiusMd: "radius.md",
  radiusLg: "radius.lg",
  cardBorder: "BorderStroke",
  primary: "colors.primary",
  border: "colors.border",
};

export const isColor = (key: EditKey): key is ColorKey => key === "primary" || key === "border";

/** What plays while nobody touches it: numbers move one step at a time, as if dragged, and end where they began. */
const script: [EditKey, number][] = [
  ["radiusLg", 24],
  ["radiusMd", 18],
  ["primary", 1],
  ["cardBorder", 3],
  ["primary", 2],
  ["cardBorder", defaults.cardBorder],
  ["radiusMd", 2],
  ["radiusLg", 2],
  ["primary", 0],
  ["radiusMd", defaults.radiusMd],
  ["radiusLg", defaults.radiusLg],
];
const TICK = 50;
const REST = 1300;

export function useEdits(root: RefObject<HTMLElement | null>) {
  const mode: Mode = useTheme().resolvedTheme === "dark" ? "dark" : "light";
  const [values, setValues] = useState(defaults);
  const [active, setActive] = useState<EditKey>("radiusLg");
  const [auto, setAuto] = useState(false);
  const [held, setHeld] = useState(false);
  const [visible, setVisible] = useState(false);
  const step = useRef(0);
  const inside = useRef(false);

  useEffect(() => {
    if (!window.matchMedia("(prefers-reduced-motion: reduce)").matches) setAuto(true);
    let onScreen = false;
    const update = () => setVisible(onScreen && document.visibilityState === "visible");
    const observer = new IntersectionObserver(
      ([entry]) => {
        onScreen = entry!.isIntersecting;
        update();
      },
      { threshold: 0.35 },
    );
    observer.observe(root.current!);
    document.addEventListener("visibilitychange", update);
    return () => {
      observer.disconnect();
      document.removeEventListener("visibilitychange", update);
    };
  }, [root]);

  // While a value eases, the components' own color transitions would trail behind it, each by its own amount.
  const [easing, setEasing] = useState(false);
  useEffect(() => {
    if (values === defaults) return;
    setEasing(true);
    const timer = window.setTimeout(() => setEasing(false), 500);
    return () => window.clearTimeout(timer);
  }, [values]);

  const playing = auto && visible && !held;
  useEffect(() => {
    if (!playing) return;
    const [key, goal] = script[step.current]!;
    const color = isColor(key);
    const target = color ? swatches[mode][key][goal]! : goal;
    const current = color ? values[mode][key] : values[key];
    const arrived = current === target;
    // The token lights up first, then its value moves.
    const delay = arrived ? REST : active === key && !color ? TICK : 450;
    const timer = window.setTimeout(() => {
      if (arrived) {
        step.current = (step.current + 1) % script.length;
        setActive(script[step.current]![0]);
        return;
      }
      setActive(key);
      if (active !== key) return;
      setValues((now) =>
        color
          ? { ...now, [mode]: { ...now[mode], [key]: target } }
          : { ...now, [key]: now[key] + Math.sign(goal - now[key]) },
      );
    }, delay);
    return () => window.clearTimeout(timer);
  }, [playing, values, active, mode]);

  return useMemo(() => {
    const set = (key: EditKey, value: number | string) => {
      setAuto(false);
      setActive(key);
      setValues((now) => {
        if (isColor(key)) return { ...now, [mode]: { ...now[mode], [key]: String(value) } };
        const [min, max] = ranges[key];
        return { ...now, [key]: Math.min(max, Math.max(min, Math.round(Number(value)))) };
      });
    };
    return {
      values,
      mode,
      active,
      auto,
      changed: JSON.stringify(values) !== JSON.stringify(defaults),
      set,
      select(key: EditKey) {
        setAuto(false);
        setActive(key);
      },
      reset() {
        setAuto(false);
        setValues({ ...defaults });
        step.current = 0;
      },
      toggleAuto() {
        setHeld(false);
        setAuto((now) => !now);
      },
      /** On the element around the editor and the interface: looking closer holds the demo, touching anything ends it. */
      regionProps: {
        onPointerEnter: (event: PointerEvent) => {
          // WebKit enters again when the element under a still pointer is replaced, as the play icon is.
          if (event.pointerType !== "mouse" || inside.current) return;
          inside.current = true;
          setHeld(true);
        },
        onPointerLeave: () => {
          inside.current = false;
          setHeld(false);
        },
        onFocus: () => setHeld(true),
        onBlur: (event: FocusEvent) => event.currentTarget.contains(event.relatedTarget) || setHeld(false),
        onPointerDown: (event: PointerEvent) => (event.target as Element).closest("[data-demo-toggle]") || setAuto(false),
        onKeyDown: (event: KeyboardEvent) =>
          event.key === "Tab" || (event.target as Element).closest("[data-demo-toggle]") || setAuto(false),
      },
      /** `.kui-edited` in app.css maps these to the theme variables the components read. */
      style: {
        ...(easing ? { "--kui-fast": "0ms" } : {}),
        "--edit-radius-sm": `${values.radiusSm}px`,
        "--edit-radius-md": `${values.radiusMd}px`,
        "--edit-radius-lg": `${values.radiusLg}px`,
        "--edit-card-border": `${values.cardBorder}px`,
        "--edit-light-primary": `#${values.light.primary}`,
        "--edit-light-border": `#${values.light.border}`,
        "--edit-dark-primary": `#${values.dark.primary}`,
        "--edit-dark-border": `#${values.dark.border}`,
      } as CSSProperties,
    };
  }, [values, mode, active, auto, easing]);
}

export type Edits = ReturnType<typeof useEdits>;
