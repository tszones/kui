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
