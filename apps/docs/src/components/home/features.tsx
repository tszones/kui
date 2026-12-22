import tokens from "virtual:kui-tokens";
import type { ReactNode } from "react";
import { KuiBadge, KuiButton, KuiCheckbox, KuiSwitch, KuiToggleRow } from "@/components/kui";
import { kui } from "@/lib/cli";
import { getItem, resolveItems } from "@/lib/registry";

function Palette() {
  const names = ["background", "card", "muted", "border", "ring", "mutedForeground", "primary", "destructive"];
  const colors = names.map((name) => tokens.colors.find((color) => color.name === name)!);
  return (
    <div aria-hidden="true" className="w-full overflow-hidden rounded-kui-md border">
      {(["light", "dark"] as const).map((mode) => (
        <div key={mode} className="grid grid-cols-8">
          {colors.map((color) => (
            <span key={color.name} className="h-10" style={{ backgroundColor: color[mode] }} />
          ))}
        </div>
      ))}
    </div>
  );
}

function CliOutput() {
  const order = resolveItems("card");
  const count = order.reduce((sum, item) => sum + item.files.length, 0);
  return (
    <pre className="w-full overflow-hidden font-mono text-xs leading-5 text-muted-foreground">
      <span className="whitespace-pre-wrap text-foreground">$ {kui("add card")}</span>
      {"\n"}
      {order.map((item) => `  write  ${item.files[0]!.target.split("/").pop()}\n`).join("")}
      {`Done: ${count} written`}
    </pre>
  );
}

function RegistryJson() {
  const item = getItem("card");
  const json = JSON.stringify({ name: item.name, registryDependencies: item.registryDependencies }, null, 2);
  return <pre className="w-full overflow-hidden font-mono text-xs leading-5 text-muted-foreground">{json}</pre>;
}

const features: { title: string; text: string; visual: ReactNode }[] = [
  {
    title: "Components",
    text: "Buttons, form controls, cards, and type drawn with Compose Foundation. No Material underneath.",
    visual: (
      <div inert className="flex flex-col gap-3 *:flex *:items-center *:gap-2.5">
        <div>
          <KuiButton size="small">Save</KuiButton>
          <KuiButton size="small" variant="outline">Cancel</KuiButton>
          <KuiButton size="small" variant="secondary" loading>Syncing</KuiButton>
        </div>
        <div>
          <KuiSwitch defaultChecked aria-label="Notifications" />
          <KuiToggleRow label="Remember me"><KuiCheckbox defaultChecked /></KuiToggleRow>
        </div>
        <div>
          <KuiBadge>New</KuiBadge>
          <KuiBadge variant="secondary">Draft</KuiBadge>
          <KuiBadge variant="outline">v2.4</KuiBadge>
        </div>
      </div>
    ),
  },
  {
    title: "Themes",
    text: "One set of semantic tokens. Light, dark, and system appearance share the same component API.",
    visual: <Palette />,
  },
  {
    title: "CLI",
    text: "Adds a component with everything it needs, and leaves files you have edited alone.",
    visual: <CliOutput />,
  },
  {
    title: "Registry",
    text: "Every item describes its files, Gradle modules, and dependencies in plain JSON.",
    visual: <RegistryJson />,
  },
];

export function Features() {
  return (
    <ul className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4 lg:gap-5">
      {features.map(({ title, text, visual }) => (
        <li key={title} className="flex flex-col overflow-hidden rounded-2xl border">
          <div className="flex h-52 items-center overflow-hidden border-b bg-subtle px-5">{visual}</div>
          <div className="p-5">
            <h3 className="font-medium">{title}</h3>
            <p className="mt-1.5 text-sm leading-6 text-muted-foreground">{text}</p>
          </div>
        </li>
      ))}
    </ul>
  );
}
