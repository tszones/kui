import { createFileRoute } from "@tanstack/react-router";
import { CodeBlock } from "@/components/code-block";
import { DocPage, DocSection } from "@/components/doc-page";
import { themeExample } from "@/content/samples";

export const Route = createFileRoute("/docs/theming")({
  head: () => ({
    meta: [
      { title: "Design tokens · Kotlin UI" },
      { name: "description", content: "Neutral colors, type, radius, spacing, elevation, and motion." },
    ],
  }),
  component: ThemingPage,
});

const toc = [
  { id: "colors", label: "Colors" },
  { id: "type", label: "Typography" },
  { id: "radius", label: "Radius" },
  { id: "spacing", label: "Spacing" },
  { id: "elevation", label: "Elevation" },
  { id: "motion", label: "Motion" },
  { id: "appearance", label: "Light and dark" },
];

const colors = [
  ["background", "bg-background", "Page"],
  ["foreground", "bg-foreground", "Text"],
  ["card", "bg-card", "Surface"],
  ["primary", "bg-primary", "Default button"],
  ["secondary", "bg-secondary", "Secondary"],
  ["muted", "bg-muted", "Quiet fill"],
  ["accent", "bg-accent", "Hover"],
  ["destructive", "bg-destructive", "Danger"],
  ["border", "bg-border", "Hairline"],
  ["ring", "bg-ring", "Focus"],
] as const;

function ThemingPage() {
  return (
    <DocPage
      title="Design tokens"
      description="Neutral is the only theme in v0.1. Components read semantic names, not raw zinc steps. The swatches follow the theme toggle."
      toc={toc}
    >
      <DocSection id="colors" title="Colors">
        <p>
          Same names as the Kotlin <code className="font-mono">KuiColors</code> scaffold: background, foreground, card, primary, secondary, muted, accent, destructive, border, input, and ring, each with a foreground where the pair is meaningful.
        </p>
        <ul className="grid grid-cols-2 gap-3 sm:grid-cols-3">
          {colors.map(([name, swatch, role]) => (
            <li key={name} className="overflow-hidden rounded-lg border">
              <div className={`h-14 border-b ${swatch}`} />
              <div className="px-3 py-2">
                <p className="font-mono text-xs">{name}</p>
                <p className="text-xs text-muted-foreground">{role}</p>
              </div>
            </li>
          ))}
        </ul>
      </DocSection>
      <DocSection id="type" title="Typography">
        <p>The docs site uses Geist, installed as a font file with Bun, not fetched at build time from a CDN. Compose will not embed that font. The scale below is the documentation scale.</p>
        <div className="space-y-4 rounded-xl border p-5">
          <p className="text-3xl font-bold tracking-tight">Page title</p>
          <p className="text-2xl font-semibold tracking-tight">Section</p>
          <p className="text-base leading-7">Body at 16px. Long lines stay inside the column.</p>
          <p className="text-sm text-muted-foreground">Secondary text uses muted-foreground.</p>
          <p className="font-mono text-[13px]">kui add button</p>
        </div>
      </DocSection>
      <DocSection id="radius" title="Radius">
        <p>Base radius is 10px. Buttons use 8px. The homepage calls to action are fully rounded, matching the docs chrome, not the component radius.</p>
        <div className="flex flex-wrap gap-4">
          <div className="grid size-16 place-items-center rounded-sm border bg-muted text-xs">6</div>
          <div className="grid size-16 place-items-center rounded-md border bg-muted text-xs">8</div>
          <div className="grid size-16 place-items-center rounded-lg border bg-muted text-xs">10</div>
        </div>
      </DocSection>
      <DocSection id="spacing" title="Spacing">
        <p>4, 8, 12, 16, 24, 32. The bars are the token, not decoration.</p>
        <div className="space-y-2">
          {[4, 8, 12, 16, 24, 32].map((px) => (
            <div key={px} className="flex items-center gap-3">
              <span className="w-8 font-mono text-xs text-muted-foreground">{px}</span>
              <span className="h-2 rounded-sm bg-foreground" style={{ width: px * 4 }} />
            </div>
          ))}
        </div>
      </DocSection>
      <DocSection id="elevation" title="Elevation">
        <p>Two levels. Shadows stay small. Dark mode strengthens them because a hairline shadow disappears on zinc.</p>
        <div className="grid gap-4 sm:grid-cols-2">
          <div className="rounded-xl border bg-card p-4 shadow-[var(--shadow-sm)]">
            <p className="font-medium">sm</p>
            <p className="text-sm text-muted-foreground">1px offset, 2px blur.</p>
          </div>
          <div className="rounded-xl border bg-card p-4 shadow-[0_8px_24px_rgb(0_0_0/0.08)] dark:shadow-[0_8px_24px_rgb(0_0_0/0.45)]">
            <p className="font-medium">md</p>
            <p className="text-sm text-muted-foreground">8px offset, 24px blur.</p>
          </div>
        </div>
      </DocSection>
      <DocSection id="motion" title="Motion">
        <p>120ms for color and small state changes. 180ms for larger transitions. Easing is a standard ease-out. Reduced motion turns transitions off.</p>
      </DocSection>
      <DocSection id="appearance" title="Light and dark">
        <p>
          The header toggle writes <code className="font-mono">kui-theme</code> to localStorage. With no saved value, the first visit follows the system preference. In Compose, the same switch is <code className="font-mono">KuiAppearance.System</code>, <code className="font-mono">Light</code>, or <code className="font-mono">Dark</code>. The composable does not apply the colors yet.
        </p>
        <CodeBlock code={themeExample} language="kotlin" />
      </DocSection>
    </DocPage>
  );
}
