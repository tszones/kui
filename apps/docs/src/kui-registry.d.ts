declare module "*?highlight" {
  const source: { code: string; html: string };
  export default source;
}

declare module "virtual:kui-tokens" {
  const tokens: import("../vite-plugins/kotlin-theme").KuiTokens;
  export default tokens;
}

declare module "virtual:kui-project" {
  const versions: { kotlin: string; compose: string; agp: string; gradle: string };
  export default versions;
}

declare module "virtual:kui-editable" {
  const excerpts: import("../vite-plugins/editable-source").EditableExcerpt[];
  export default excerpts;
}

declare module "virtual:kui-mcp-data" {
  const data: import("./lib/mcp").McpData;
  export default data;
}

declare module "virtual:kui-cli-run" {
  const run: import("../vite-plugins/cli-run").CliRun;
  export default run;
}

declare module "virtual:kui-icons" {
  const all: { icons: import("./components/icons/search").Icon[]; aliases: Record<string, string> };
  export default all;
}

declare module "virtual:kui-first-icons" {
  const first: { icons: import("./components/icons/search").Icon[]; count: number; version: string };
  export default first;
}

/** `examples/src/wasmJsMain/kotlin/dev/kui/examples/web/Main.kt` */
declare module "@examples/app/kui-examples.mjs" {
  export function start(geist: Int8Array): void;
  export function setDark(dark: boolean): void;
  export function mount(host: Element, name: string, top: number, x: number, y: number, button: number, onReady: () => void): void;
  export function setScreenSize(size: "phone" | "tablet" | "desktop"): void;
  export function mountScreen(host: Element, name: string, onReady: () => void): void;
  export function click(host: Element, x: number, y: number, button: number, pointer: string): void;
  export function focus(host: Element, control: "first" | "last" | "none"): void;
  export function leave(host: Element): void;
  export function mountThemed(host: Element, name: string, onReady: () => void): void;
  export function setTheme(light: string, dark: string, sm: number, md: number, lg: number, spacing: string, controlSizes: string): void;
}

declare module "@examples/app/*?url" {
  const url: string;
  export default url;
}

declare module "virtual:kui-example-tiles" {
  const tiles: Record<string, { alt: string; pictures: [import("./components/docs/example-picture").Tile] }>;
  export default tiles;
}

declare module "virtual:kui-screens" {
  type Window = { width: number; height: number; light: string; dark: string };
  const screens: Record<string, Record<"phone" | "tablet" | "desktop", Window>>;
  export default screens;
}
