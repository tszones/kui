import { createFileRoute } from "@tanstack/react-router";
import { CodeBlock } from "@/components/code-block";
import { DocPage, DocSection } from "@/components/doc-page";
import { themeExample, typographyExample } from "@/content/samples";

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
  ["input", "bg-input", "Field border"],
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
          Same fields as the Kotlin <code className="font-mono">KuiColors</code> data class: background/foreground, card/cardForeground, primary/primaryForeground, secondary/secondaryForeground, muted/mutedForeground, accent/accentForeground, destructive/destructiveForeground, border, input, and ring. Light and Dark provide separate Neutral values for the same semantic names.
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
        <p>
          <code className="font-mono">KuiTypography</code> provides six Neutral text roles as Compose <code className="font-mono">TextStyle</code> tokens, supplied through <code className="font-mono">LocalKuiTypography</code>. <code className="font-mono">KuiTheme</code> takes a <code className="font-mono">typography</code> argument with <code className="font-mono">KuiTypography.Default</code>, so a subtree can override the scale without changing component APIs.
        </p>
        <ul>
          <li><code className="font-mono">display</code>: 30sp, SemiBold, 36sp line height.</li>
          <li><code className="font-mono">heading</code>: 24sp, SemiBold, 32sp line height.</li>
          <li><code className="font-mono">title</code>: 18sp, SemiBold, 24sp line height.</li>
          <li><code className="font-mono">body</code>: 14sp, Normal, 20sp line height.</li>
          <li><code className="font-mono">label</code>: 14sp, Medium, 20sp line height.</li>
          <li><code className="font-mono">caption</code>: 12sp, Normal, 16sp line height.</li>
        </ul>
        <p>
          <code className="font-mono">KuiText</code> maps <code className="font-mono">KuiTextVariant</code> to these tokens and defaults its color to the theme foreground. The docs site itself uses Geist, installed as a font file with Bun; Compose components use the platform default font.
        </p>
        <CodeBlock code={typographyExample} language="kotlin" />
        <div className="space-y-4 rounded-xl border p-5">
          <p className="text-2xl font-semibold tracking-tight">Heading</p>
          <p className="text-lg font-semibold tracking-tight">Title</p>
          <p className="text-sm leading-5">Body at 14px with a 20px line height.</p>
          <p className="text-sm text-muted-foreground">Default caption color uses muted-foreground.</p>
        </div>
      </DocSection>
      <DocSection id="radius" title="Radius">
        <p><code className="font-mono">KuiRadius</code> provides sm 6px, md 8px, and lg 10px. Buttons use md (8px). The homepage calls to action are fully rounded, matching the docs chrome, not the component radius.</p>
        <div className="flex flex-wrap gap-4">
          <div className="grid size-16 place-items-center rounded-sm border bg-muted text-xs">6</div>
          <div className="grid size-16 place-items-center rounded-md border bg-muted text-xs">8</div>
          <div className="grid size-16 place-items-center rounded-lg border bg-muted text-xs">10</div>
        </div>
      </DocSection>
      <DocSection id="spacing" title="Spacing">
        <p><code className="font-mono">KuiSpacing</code> provides xs 4, sm 8, md 12, lg 16, xl 24, and xxl 32. The bars are the token, not decoration.</p>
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
        <p><code className="font-mono">KuiMotion</code> provides fast 120ms for color and small state changes and base 180ms for larger transitions. Button color changes animate with the fast duration. The docs site turns CSS transitions off under reduced motion.</p>
      </DocSection>
      <DocSection id="appearance" title="Light and dark">
        <p>
          The header toggle writes <code className="font-mono">kui-theme</code> to localStorage. With no saved value, the first visit follows the system preference. In Compose, <code className="font-mono">KuiAppearance.System</code> follows the platform dark-mode setting, while <code className="font-mono">Light</code> and <code className="font-mono">Dark</code> select the Neutral palette. <code className="font-mono">KuiTheme</code> provides colors, radius, spacing, motion, and typography through CompositionLocals; passing an explicit <code className="font-mono">colors</code> argument overrides appearance.
        </p>
        <CodeBlock code={themeExample} language="kotlin" />
      </DocSection>
    </DocPage>
  );
}
