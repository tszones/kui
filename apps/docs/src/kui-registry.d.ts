declare module "*?highlight" {
  const source: { code: string; html: string };
  export default source;
}

// A module wildcard cannot sit in the middle, so each `&fun=` import needs an entry.
declare module "*&fun=KuiCard" {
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
