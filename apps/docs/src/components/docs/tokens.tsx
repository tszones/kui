import tokens from "virtual:kui-tokens";
import { asMarkdown } from "fumadocs-core/server";

const heading = "bg-subtle px-4 py-2.5 text-left text-[13px] font-medium text-muted-foreground";

/** The Markdown version of the lists below. */
function list<T extends { name: string }>(items: T[], value: (item: T) => string) {
  return (
    <ul>
      {items.map((item) => (
        <li key={item.name}>
          <code>{item.name}</code>: {value(item)}
        </li>
      ))}
    </ul>
  );
}

/** Each value is shown on the background it is used with, whatever the site theme is. */
function ColorCell({ value, mode }: { value: string; mode: "light" | "dark" }) {
  if (asMarkdown()) return <td>{value}</td>;
  return (
    <td className={`${mode} border-l border-border bg-background px-2 py-2 text-foreground sm:px-4`}>
      <span className="flex items-center gap-1.5 sm:gap-3">
        <span
          aria-hidden="true"
          className="size-5 sm:size-7 shrink-0 rounded-kui-sm shadow-[inset_0_0_0_1px_color-mix(in_srgb,var(--foreground)_18%,transparent)]"
          style={{ backgroundColor: value }}
        />
        <code className="font-mono text-[11px] sm:text-[13px]">{value}</code>
      </span>
    </td>
  );
}

export function ColorTokens() {
  asMarkdown();
  return (
    <div className="not-prose my-6 overflow-hidden rounded-xl border">
      <table className="w-full table-fixed border-collapse text-sm">
        <thead>
          <tr>
            <th scope="col" className={`${heading} w-[49%] max-sm:px-3 sm:w-[40%]`}>Token</th>
            <th scope="col" className={`${heading} border-l max-sm:px-2`}>Light</th>
            <th scope="col" className={`${heading} border-l max-sm:px-2`}>Dark</th>
          </tr>
        </thead>
        <tbody>
          {tokens.colors.map(({ name, light, dark }) => (
            <tr key={name} className="border-t">
              <th scope="row" className="px-3 text-left font-mono text-[11px] font-medium sm:px-4 sm:text-[13px]">{name}</th>
              <ColorCell value={light} mode="light" />
              <ColorCell value={dark} mode="dark" />
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

const weights: Record<string, number> = { Normal: 400, Medium: 500, SemiBold: 600, Bold: 700 };

export function TypographyTokens() {
  if (asMarkdown()) return list(tokens.typography, ({ size, lineHeight, weight }) => `${size}sp, line height ${lineHeight}sp, ${weight}`);
  return (
    <ul className="not-prose my-6 divide-y overflow-hidden rounded-xl border">
      {tokens.typography.map(({ name, size, lineHeight, weight }) => (
        <li key={name} className="flex items-center justify-between gap-4 px-4 py-3.5">
          <span className="capitalize" style={{ fontSize: size, lineHeight: `${lineHeight}px`, fontWeight: weights[weight] }}>
            {name}
          </span>
          <span className="shrink-0 font-mono text-[13px] text-muted-foreground">
            {size} / {lineHeight} sp<span className="max-sm:hidden"> · {weight}</span>
          </span>
        </li>
      ))}
    </ul>
  );
}

/** Corners at 4 times their size, over the square corner they cut off. At 1x, 6, 8, and 10px look alike. */
const RADIUS_ZOOM = 4;

export function RadiusTokens() {
  if (asMarkdown()) return list(tokens.radius, ({ value }) => `${value}dp`);
  return (
    <ul className="not-prose my-6 grid grid-cols-3 divide-x overflow-hidden rounded-xl border">
      {tokens.radius.map(({ name, value }) => (
        <li key={name} className="flex flex-col gap-4 overflow-hidden pt-6">
          <span aria-hidden="true" className="relative ml-4 block h-24 sm:ml-6">
            <span className="absolute inset-0 border-t border-l border-dashed border-foreground/30" />
            <span className="absolute inset-0 border-t-2 border-l-2 border-foreground bg-muted" style={{ borderTopLeftRadius: value * RADIUS_ZOOM }} />
          </span>
          <span className="flex justify-between px-4 pb-3 font-mono text-[13px]">
            {name} <span className="text-muted-foreground">{value}dp</span>
          </span>
        </li>
      ))}
    </ul>
  );
}

export function SpacingTokens() {
  if (asMarkdown()) return list(tokens.spacing, ({ value }) => `${value}dp`);
  return (
    <ul className="not-prose my-6 divide-y overflow-hidden rounded-xl border">
      {tokens.spacing.map(({ name, value }) => (
        <li key={name} className="flex items-center gap-4 px-4 py-2.5 font-mono text-[13px]">
          <span className="w-10">{name}</span>
          <span className="w-12 text-muted-foreground">{value}dp</span>
          <span aria-hidden="true" className="h-3 rounded-[2px] bg-foreground/80" style={{ width: value * 4 }} />
        </li>
      ))}
    </ul>
  );
}

export function MotionTokens() {
  if (asMarkdown()) return list(tokens.motion, ({ value }) => `${value}ms`);
  return (
    <ul className="not-prose my-6 grid grid-cols-2 divide-x overflow-hidden rounded-xl border">
      {tokens.motion.map(({ name, value }) => (
        <li key={name} className="flex flex-wrap justify-between gap-x-4 px-4 py-3 font-mono text-[13px]">
          {name} <span className="text-muted-foreground">{value}ms</span>
        </li>
      ))}
    </ul>
  );
}
