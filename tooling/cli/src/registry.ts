import { createHash } from "node:crypto";
import { existsSync, readFileSync, readdirSync, statSync } from "node:fs";
import { join, resolve } from "node:path";
import { hasControlCharacter, isInside, parseTarget } from "./paths";
import { suggestIcons, suggestNames } from "./suggest";
import { defaultBase, parseThemeName, themeFile, themeName, themeTarget, type ThemeChoice, type Themes, validateThemes } from "./theme";

export type RegistryFile = {
  path: string;
  target: string;
  type?: string;
  content: string;
  /** What the registry has, when `content` has the theme of the project in it. */
  original?: string;
};

export type RegistryIndexItem = {
  name: string;
  title: string;
  description: string;
  type: string;
  dependencies: string[];
  registryDependencies: string[];
  files: Omit<RegistryFile, "content" | "original">[];
  /** The oldest entry of `composeVersions` that the item works with. */
  minCompose?: string;
  /** "desktop" when the files do not compile for other platforms. Without it they are common code. */
  sourceSet?: string;
};

export type RegistryItem = Omit<RegistryIndexItem, "files"> & {
  files: RegistryFile[];
  /** Lines of Kotlin that use the item inside KuiTheme. Shown after an install. */
  example?: string[];
};

/** A Compose version, and the oldest of everything else that it works with. */
export type ComposeRequirement = {
  /** Compose Multiplatform. */
  version: string;
  kotlin: string;
  /** The androidx.compose artifacts with the same API. */
  androidxVersion: string;
  androidxBom: string;
  androidCompileSdk: string;
  androidGradlePlugin: string;
};

export type RegistryIndex = {
  schemaVersion?: number;
  name: string;
  version: string;
  /** What all items together need. The CLI before 0.4 reads only this. */
  compose?: ComposeRequirement;
  /** Oldest first. */
  composeVersions?: ComposeRequirement[];
  /** Set when single icons can be added as `icon/<name>`. They are not in `items`. */
  icons?: { name: string; version: string; count: number; homepage?: string };
  items: RegistryIndexItem[];
};

/** `icon/index.json`: every icon with the words it can be found by, and the old names of icons. */
export type IconIndex = { icons: Map<string, string[]>; aliases: Map<string, string> };

/** One content that a file of the registry has had, with the time in UTC and the title of the commit that brought it. */
export type FileVersion = { sha256: string; date?: string; change?: string };

/** `history/index.json`: item name -> target of a file -> its versions, oldest first. */
export type RegistryHistory = Map<string, Map<string, FileVersion[]>>;

export type RegistrySource = {
  kind: "remote" | "local-artifacts" | "local-source";
  root: string;
  allowHttp: boolean;
  index: RegistryIndex;
  /** Unvalidated examples by item name, only for "local-source": its index is the whole registry. */
  examples?: Map<string, unknown>;
  /** The theme of the project. Its files come from `loadItem` with the values of this theme. */
  theme?: { name: string; choice: ThemeChoice; themes: Themes };
};

export const limits = {
  timeoutMs: 10_000,
  redirects: 5,
  responseBytes: 4 * 1024 * 1024,
  indexItems: 1_000,
  filesPerItem: 100,
  fileBytes: 512 * 1024,
  installItems: 200,
  installBytes: 16 * 1024 * 1024,
  exampleLines: 40,
  composeVersions: 100,
};

const supportedSchemaVersion = 1;
const versionNumber = /^\d+(\.\d+)*(-[A-Za-z0-9.]+)?$/;
const iconPrefix = "icon/";
const sha256Hex = /^[0-9a-f]{64}$/;
const itemName = /^(?:icon\/)?[a-z0-9][a-z0-9-]{0,63}$/;
const gradleModule = /^[A-Za-z0-9_.-]+:[A-Za-z0-9_.-]+(:[A-Za-z0-9_.+-]+)?$/;

// --- Location -------------------------------------------------------------

export function isRemote(value: string): boolean {
  return /^https?:\/\//i.test(value);
}

function isLoopback(url: URL): boolean {
  const host = url.hostname;
  return (
    host === "localhost" ||
    host.endsWith(".localhost") ||
    host === "[::1]" ||
    /^127\.\d+\.\d+\.\d+$/.test(host)
  );
}

function assertAllowedProtocol(url: URL, allowHttp: boolean): void {
  if (url.protocol === "https:") return;
  if (url.protocol === "http:" && (allowHttp || isLoopback(url))) return;
  if (url.protocol === "http:") {
    throw new Error(
      `Refusing plain HTTP registry ${url.origin}: anyone on the network path could change the ` +
        "source code being installed. Use https://, or pass --allow-http if you accept that.",
    );
  }
  throw new Error(`Unsupported registry protocol "${url.protocol}".`);
}

/** Turns a --registry / KUI_REGISTRY / kui.json value into a base URL or directory. */
export function resolveRegistryBase(value: string, cwd: string, allowHttp: boolean): string {
  if (!isRemote(value)) {
    if (/^[a-z][a-z0-9+.-]*:\/\//i.test(value)) {
      throw new Error("Unsupported registry location: use an https:// URL or a local directory.");
    }
    return resolve(cwd, value);
  }
  let url: URL;
  try {
    url = new URL(value);
  } catch {
    throw new Error("The registry URL is not valid.");
  }
  // Do not echo the value: it may contain a password or token.
  if (url.username || url.password) {
    throw new Error("The registry URL must not contain credentials.");
  }
  if (url.search || url.hash) {
    throw new Error("The registry URL must not contain a query string or fragment.");
  }
  assertAllowedProtocol(url, allowHttp);
  return url.href.replace(/\/+$/, "");
}

// --- Network --------------------------------------------------------------

/**
 * Redirects may only stay on the same origin or upgrade the same host to
 * HTTPS, so the registry the user sees printed is the one that answers.
 */
function resolveRedirect(from: URL, location: string | null): URL {
  if (!location) throw new Error(`Registry sent a redirect without a location: ${from.href}`);
  let to: URL;
  try {
    to = new URL(location, from);
  } catch {
    throw new Error(`Registry sent an invalid redirect from ${from.href}`);
  }
  const upgrade =
    from.protocol === "http:" && to.protocol === "https:" && from.hostname === to.hostname;
  if (to.origin !== from.origin && !upgrade) {
    throw new Error(
      `Refusing registry redirect from ${from.origin} to ${to.origin}. ` +
        "If you trust the new location, pass it with --registry.",
    );
  }
  return to;
}

async function readLimited(response: Response, url: string, maxBytes: number): Promise<string> {
  if (!response.body) return "";
  const reader = response.body.getReader();
  const chunks: Uint8Array[] = [];
  let size = 0;
  for (;;) {
    const { done, value } = await reader.read();
    if (done) break;
    // Counts decompressed bytes, so a compressed response cannot bypass it.
    size += value.byteLength;
    if (size > maxBytes) {
      void reader.cancel().catch(() => {});
      throw new Error(`Registry response is larger than ${maxBytes} bytes: ${url}`);
    }
    chunks.push(value);
  }
  try {
    return new TextDecoder("utf-8", { fatal: true }).decode(Buffer.concat(chunks));
  } catch {
    throw new Error(`Registry response is not valid UTF-8: ${url}`);
  }
}

/** The registry answered, and has no such file. */
export class NotFoundError extends Error {}

type FetchOptions = { allowHttp?: boolean; timeoutMs?: number; maxBytes?: number };

export async function fetchJson(address: string, options: FetchOptions = {}): Promise<unknown> {
  const { text, url } = await fetchText(address, options);
  return parseJson(text, url);
}

async function fetchText(address: string, options: FetchOptions = {}): Promise<{ text: string; url: string }> {
  const { allowHttp = false, timeoutMs = limits.timeoutMs, maxBytes = limits.responseBytes } =
    options;
  // One deadline for the whole exchange: redirects, headers, and body.
  const signal = AbortSignal.timeout(timeoutMs);
  const attempt = async <T>(url: URL, action: () => Promise<T>): Promise<T> => {
    try {
      return await action();
    } catch (error) {
      if (signal.aborted) {
        throw new Error(`Timed out after ${timeoutMs}ms fetching ${url.href}`);
      }
      const { message, cause } = error as Error;
      if (message.startsWith("Registry response")) throw error;
      const detail = cause instanceof Error && cause.message ? `${message}: ${cause.message}` : message;
      throw new Error(
        `Could not reach registry at ${url.href} (offline or connection failed): ${detail}`,
      );
    }
  };

  let url = new URL(address);
  for (let redirects = 0; ; redirects += 1) {
    assertAllowedProtocol(url, allowHttp);
    const response = await attempt(url, () =>
      fetch(url, { signal, redirect: "manual", headers: { accept: "application/json" } }),
    );
    if ([301, 302, 303, 307, 308].includes(response.status)) {
      void response.body?.cancel().catch(() => {});
      if (redirects >= limits.redirects) {
        throw new Error(`Registry redirected more than ${limits.redirects} times: ${address}`);
      }
      url = resolveRedirect(url, response.headers.get("location"));
      continue;
    }
    if (!response.ok) {
      void response.body?.cancel().catch(() => {});
      if (response.status === 404) throw new NotFoundError(`Registry file not found (404): ${url.href}`);
      throw new Error(`Registry request failed (${response.status}) for ${url.href}`);
    }
    return { text: await attempt(url, () => readLimited(response, url.href, maxBytes)), url: url.href };
  }
}

// --- Validation -----------------------------------------------------------

function parseJson(text: string, source: string): unknown {
  try {
    return JSON.parse(text);
  } catch (error) {
    throw new Error(`Invalid JSON from ${source}: ${(error as Error).message}`);
  }
}

function asRecord(value: unknown, what: string): Record<string, unknown> {
  if (!value || typeof value !== "object" || Array.isArray(value)) {
    throw new Error(`${what} must be an object`);
  }
  return value as Record<string, unknown>;
}

/** Metadata is printed to a terminal, so control characters are refused. */
function requireText(record: Record<string, unknown>, key: string, what: string): string {
  const value = record[key];
  if (typeof value !== "string" || value === "") {
    throw new Error(`${what} is missing a non-empty "${key}" string`);
  }
  if (value.length > 4_000 || hasControlCharacter(value)) {
    throw new Error(`${what} has an unusable "${key}" (too long or contains control characters)`);
  }
  return value;
}

function requireVersion(record: Record<string, unknown>, key: string, what: string): string {
  const version = requireText(record, key, what);
  if (!versionNumber.test(version)) throw new Error(`${what} has an invalid "${key}": ${JSON.stringify(version)}`);
  return version;
}

function requireList(record: Record<string, unknown>, key: string, what: string, max: number) {
  const value = record[key];
  if (!Array.isArray(value)) throw new Error(`${what} is missing a "${key}" array`);
  if (value.length > max) throw new Error(`${what} has more than ${max} entries in "${key}"`);
  return value as unknown[];
}

function requireStrings(
  record: Record<string, unknown>,
  key: string,
  what: string,
  pattern: RegExp,
): string[] {
  return requireList(record, key, what, limits.installItems).map((value) => {
    if (typeof value !== "string" || !pattern.test(value)) {
      throw new Error(`${what} has an invalid entry in "${key}": ${JSON.stringify(value)}`);
    }
    return value;
  });
}

function validateMetadata(value: unknown, source: string): RegistryIndexItem {
  const record = asRecord(value, `${source}: registry item`);
  const name = requireText(record, "name", `${source}: registry item`);
  // "index" would collide with index.json.
  if (!itemName.test(name) || name === "index" || name === `${iconPrefix}index`) {
    throw new Error(`${source}: invalid registry item name ${JSON.stringify(name)}`);
  }
  const what = `${source}: item "${name}"`;
  return {
    name,
    title: requireText(record, "title", what),
    description: requireText(record, "description", what),
    type: requireText(record, "type", what),
    dependencies: requireStrings(record, "dependencies", what, gradleModule),
    registryDependencies: requireStrings(record, "registryDependencies", what, itemName),
    files: requireList(record, "files", what, limits.filesPerItem).map((entry) => {
      const file = asRecord(entry, `${what}: file`);
      return {
        path: requireText(file, "path", `${what}: file`),
        target: requireText(file, "target", `${what}: file`),
      };
    }),
    ...(record.minCompose !== undefined ? { minCompose: requireVersion(record, "minCompose", what) } : {}),
    ...(record.sourceSet !== undefined ? { sourceSet: requireText(record, "sourceSet", what) } : {}),
  };
}

/** A whole screen of an app. It is made to be changed, so `kui update` only touches it when it is named. */
export const isScreen = ({ type }: { type: string }): boolean => type === "registry:screen";

/**
 * Path of an item in a built registry. What an older CLI would refuse or put in the wrong place is in a
 * directory of its own.
 */
export const itemPath = ({ name, type, sourceSet }: { name: string; type: string; sourceSet?: string }): string =>
  [...(isScreen({ type }) ? ["screen"] : []), ...(sourceSet === undefined ? [] : [sourceSet]), `${name}.json`].join("/");

function validateCompose(value: unknown, what: string): ComposeRequirement {
  const record = asRecord(value, what);
  const read = (key: keyof ComposeRequirement) => requireVersion(record, key, what);
  return {
    version: read("version"),
    kotlin: read("kotlin"),
    androidxVersion: read("androidxVersion"),
    androidxBom: read("androidxBom"),
    androidCompileSdk: read("androidCompileSdk"),
    androidGradlePlugin: read("androidGradlePlugin"),
  };
}

function validateIcons(value: unknown, source: string): RegistryIndex["icons"] {
  const what = `${source}: "icons"`;
  const record = asRecord(value, what);
  if (!Number.isSafeInteger(record.count)) throw new Error(`${what} is missing a "count" number`);
  return {
    name: requireText(record, "name", what),
    version: requireText(record, "version", what),
    count: record.count as number,
    ...(record.homepage !== undefined ? { homepage: requireText(record, "homepage", what) } : {}),
  };
}

export function validateIconIndex(value: unknown, source: string): IconIndex {
  const what = `${source}: icon index`;
  const record = asRecord(value, what);
  const icons = new Map<string, string[]>();
  for (const [name, tags] of Object.entries(asRecord(record.icons, `${what}: "icons"`))) {
    if (!itemName.test(iconPrefix + name) || !Array.isArray(tags) || tags.some((tag) => typeof tag !== "string")) {
      throw new Error(`${what} has an invalid entry: ${JSON.stringify(name)}`);
    }
    icons.set(name, tags);
  }
  const aliases = new Map<string, string>();
  for (const [name, target] of Object.entries(asRecord(record.aliases ?? {}, `${what}: "aliases"`))) {
    if (typeof target !== "string" || !icons.has(target)) {
      throw new Error(`${what} has an invalid entry: ${JSON.stringify(name)}`);
    }
    aliases.set(name, target);
  }
  return { icons, aliases };
}

export function validateHistory(value: unknown, source: string): RegistryHistory {
  const what = `${source}: registry history`;
  const record = asRecord(value, what);
  if (record.schemaVersion !== supportedSchemaVersion) {
    throw new Error(`${what} uses schemaVersion ${JSON.stringify(record.schemaVersion)}, but this CLI supports ${supportedSchemaVersion}. Update the CLI.`);
  }
  const history: RegistryHistory = new Map();
  for (const [name, targets] of Object.entries(asRecord(record.items, `${what}: "items"`))) {
    if (!itemName.test(name)) throw new Error(`${what} has an invalid item name ${JSON.stringify(name)}`);
    const files = new Map<string, FileVersion[]>();
    for (const [target, versions] of Object.entries(asRecord(targets, `${what}: "${name}"`))) {
      parseTarget(target);
      if (!Array.isArray(versions)) throw new Error(`${what}: ${target} must have a list of versions`);
      files.set(target, versions.map((entry) => {
        const version = asRecord(entry, `${what}: ${target}`);
        if (typeof version.sha256 !== "string" || !sha256Hex.test(version.sha256)) throw new Error(`${what}: ${target} has an invalid "sha256"`);
        return {
          sha256: version.sha256,
          ...(version.date !== undefined ? { date: requireText(version, "date", `${what}: ${target}`) } : {}),
          ...(version.change !== undefined ? { change: requireText(version, "change", `${what}: ${target}`) } : {}),
        };
      }));
    }
    history.set(name, files);
  }
  return history;
}

function validateExample(value: unknown, what: string): string[] {
  const lines = requireList({ example: value }, "example", what, limits.exampleLines);
  return lines.map((line) => {
    if (typeof line !== "string" || line.length > 200 || hasControlCharacter(line)) {
      throw new Error(`${what} has an invalid line in "example"`);
    }
    return line;
  });
}

export function validateIndex(value: unknown, source: string): RegistryIndex {
  const what = `${source}: registry index`;
  const record = asRecord(value, what);
  if (record.schemaVersion !== undefined && record.schemaVersion !== supportedSchemaVersion) {
    throw new Error(
      `${what} uses schemaVersion ${JSON.stringify(record.schemaVersion)}, but this CLI supports ` +
        `${supportedSchemaVersion}. Update the CLI.`,
    );
  }
  const listed = requireList(record, "items", what, limits.indexItems).map((item) => validateMetadata(item, source));
  // The CLI before 0.7 stops at a target that it does not know, so the screens in `items` have no files there.
  const screens = record.screens === undefined ? [] : requireList(record, "screens", what, limits.indexItems).map((item) => validateMetadata(item, source));
  const complete = new Map(screens.map((item) => [item.name, item]));
  if (complete.size < screens.length) throw new Error(`${what} lists a screen more than once`);
  const items = listed.map((item) => complete.get(item.name) ?? item);
  const names = new Set<string>();
  for (const { name } of items) {
    if (names.has(name)) throw new Error(`${what} lists "${name}" more than once`);
    names.add(name);
  }
  return {
    name: requireText(record, "name", what),
    version: requireText(record, "version", what),
    ...(record.compose !== undefined ? { compose: validateCompose(record.compose, `${what}: "compose"`) } : {}),
    ...(record.composeVersions !== undefined
      ? {
          composeVersions: requireList(record, "composeVersions", what, limits.composeVersions).map((entry) =>
            validateCompose(entry, `${what}: "composeVersions"`),
          ),
        }
      : {}),
    ...(record.icons !== undefined ? { icons: validateIcons(record.icons, what) } : {}),
    items,
  };
}

export function validateItem(value: unknown, expectedName: string, source: string): RegistryItem {
  const metadata = validateMetadata(value, source);
  if (metadata.name !== expectedName) {
    throw new Error(`${source}: expected item "${expectedName}" but got "${metadata.name}"`);
  }
  const { files: rawFiles, example } = value as { files: Record<string, unknown>[]; example?: unknown };
  const files = metadata.files.map((file, index) => {
    const what = `${source}: ${file.target}`;
    if ((parseTarget(file.target).root === "screens") !== isScreen(metadata)) {
      throw new Error(`${what}: only a screen can have files in ui/screens/, and it has them nowhere else`);
    }
    const content = rawFiles[index].content;
    if (typeof content !== "string") throw new Error(`${what} is missing a "content" string`);
    if (Buffer.byteLength(content, "utf8") > limits.fileBytes) {
      throw new Error(`${what} is larger than ${limits.fileBytes} bytes`);
    }
    if (/[\u0000-\u0008\u000b\u000c\u000e-\u001f\u007f]|\p{Surrogate}/u.test(content)) {
      throw new Error(`${what} is not plain text`);
    }
    return { ...file, content };
  });
  return {
    ...metadata,
    files,
    ...(example !== undefined ? { example: validateExample(example, `${source}: item "${expectedName}"`) } : {}),
  };
}

// --- Loading --------------------------------------------------------------

function readLocal(path: string, maxBytes: number): string {
  const stats = statSync(path);
  if (!stats.isFile()) throw new Error(`Registry file is not a regular file: ${path}`);
  if (stats.size > maxBytes) throw new Error(`Registry file is larger than ${maxBytes} bytes: ${path}`);
  return readFileSync(path, "utf8");
}

function readLocalJson(path: string): unknown {
  return parseJson(readLocal(path, limits.responseBytes), path);
}

/** registry.json may omit empty dependency lists; built artifacts never do. */
function withSourceDefaults(value: unknown): unknown {
  const items = (value as { items?: unknown } | null)?.items;
  if (!Array.isArray(items)) return value;
  return {
    ...(value as object),
    items: items.map((item) => ({ dependencies: [], registryDependencies: [], ...item })),
  };
}

/** `registry.json` with its items: a list in the file itself, or else `theme/item.json` and every `item.json` in `components/` and `screens/`. */
export function readSourceRegistry(root: string): unknown {
  const head = asRecord(readLocalJson(join(root, "registry.json")), join(root, "registry.json"));
  if ("items" in head) return head;
  const inside = (directory: string) => (existsSync(join(root, directory)) ? readdirSync(join(root, directory)).sort().map((name) => join(root, directory, name, "item.json")) : []);
  const paths = [join(root, "theme/item.json"), ...inside("components"), ...inside("screens")];
  return { ...head, items: paths.filter((path) => existsSync(path)).map(readLocalJson) };
}

export async function openRegistry(base: string, allowHttp: boolean): Promise<RegistrySource> {
  if (isRemote(base)) {
    const url = `${base}/index.json`;
    const index = validateIndex(await fetchJson(url, { allowHttp }), url);
    return { kind: "remote", root: base, allowHttp, index };
  }
  const artifacts = resolve(base, "index.json");
  if (existsSync(artifacts)) {
    const index = validateIndex(readLocalJson(artifacts), artifacts);
    return { kind: "local-artifacts", root: base, allowHttp, index };
  }
  const source = resolve(base, "registry.json");
  if (existsSync(source)) {
    const raw = withSourceDefaults(readSourceRegistry(base));
    const index = validateIndex(raw, source);
    const examples = new Map(
      (raw as { items: { name: string; example?: unknown }[] }).items.map((item) => [item.name, item.example]),
    );
    return { kind: "local-source", root: base, allowHttp, index, examples };
  }
  throw new Error(`No index.json or registry.json found in registry directory ${base}`);
}

/** What the files of the registry were before, or null when it does not say. */
export async function loadHistory(source: RegistrySource): Promise<RegistryHistory | null> {
  // The screens are in a file of their own, because the CLI before 0.7 refuses their targets.
  const [components, screens] = await Promise.all([readHistory(source, "history/index.json"), readHistory(source, "history/screens.json")]);
  return components && new Map([...components, ...(screens ?? [])]);
}

async function readHistory(source: RegistrySource, file: string): Promise<RegistryHistory | null> {
  if (source.kind === "remote") {
    const url = `${source.root}/${file}`;
    try {
      return validateHistory(await fetchJson(url, { allowHttp: source.allowHttp }), url);
    } catch (error) {
      if (error instanceof NotFoundError) return null;
      throw error;
    }
  }
  const path = resolve(source.root, file);
  return existsSync(path) ? validateHistory(readLocalJson(path), path) : null;
}

/** One earlier content of a file, or null when the registry does not have it. */
export async function loadVersion(source: RegistrySource, digest: string): Promise<string | null> {
  if (!sha256Hex.test(digest)) throw new Error(`Not a SHA-256: ${digest}`);
  let text: string;
  let from: string;
  if (source.kind === "remote") {
    from = `${source.root}/history/${digest}.kt`;
    try {
      ({ text } = await fetchText(from, { allowHttp: source.allowHttp, maxBytes: limits.fileBytes }));
    } catch (error) {
      if (error instanceof NotFoundError) return null;
      throw error;
    }
  } else {
    from = resolve(source.root, `history/${digest}.kt`);
    if (!existsSync(from)) return null;
    text = readLocal(from, limits.fileBytes);
  }
  // Merging with anything but the version that was installed could undo changes.
  if (createHash("sha256").update(text).digest("hex") !== digest) throw new Error(`${from} is not the file its name says.`);
  return text;
}

/** The themes that the registry offers. */
export async function loadThemes(source: RegistrySource): Promise<Themes> {
  const none = `The registry ${source.root} has no themes to choose from.`;
  if (source.kind === "remote") {
    const url = `${source.root}/themes.json`;
    try {
      return validateThemes(await fetchJson(url, { allowHttp: source.allowHttp }), url);
    } catch (error) {
      if (error instanceof NotFoundError) throw new Error(none);
      throw error;
    }
  }
  const path = resolve(source.root, source.kind === "local-source" ? "theme/themes.json" : "themes.json");
  if (!existsSync(path)) throw new Error(none);
  return validateThemes(readLocalJson(path), path);
}

/** Gives the source the theme with this name, if there is one. The name comes back in its usual form. */
export async function chooseTheme(source: RegistrySource, name: string | undefined): Promise<RegistrySource> {
  if (name === undefined || name.trim().toLowerCase() === defaultBase) return { ...source, theme: undefined };
  const themes = await loadThemes(source);
  const choice = parseThemeName(name, themes);
  return { ...source, theme: { name: themeName(choice), choice, themes } };
}

/** The item with the values of the project's theme in the file that has them. */
function inTheme({ theme }: RegistrySource, item: RegistryItem): RegistryItem {
  if (!theme || item.name !== "theme") return item;
  const files = item.files.map((file) => {
    if (file.target !== themeTarget) return file;
    const original = file.content.replaceAll("\r\n", "\n");
    return { ...file, original, content: themeFile(original, theme.choice, theme.themes) };
  });
  return { ...item, files };
}

export async function loadIconIndex(source: RegistrySource): Promise<IconIndex> {
  if (source.kind === "remote") {
    const url = `${source.root}/icon/index.json`;
    return validateIconIndex(await fetchJson(url, { allowHttp: source.allowHttp }), url);
  }
  const path = resolve(source.root, "icon/index.json");
  if (!existsSync(path)) {
    throw new Error(
      source.kind === "local-source"
        ? `Icons are made when the registry is built, so ${source.root} has none. ` +
          "Run `bun run registry:build` there and add --registry dist/registry."
        : `Registry file missing: ${path}`,
    );
  }
  return validateIconIndex(readLocalJson(path), path);
}

/**
 * Checks the names someone typed before anything is fetched. Old names of icons become the new
 * ones, and a wrong name gets the closest ones that exist.
 */
export async function resolveNames(
  source: RegistrySource,
  names: string[],
  listCommand = "kui list",
): Promise<{ names: string[]; renamed: [from: string, to: string][] }> {
  const items = new Set(source.index.items.map(({ name }) => name));
  const unlisted = names.filter((name) => !items.has(name));
  if (unlisted.length === 0) return { names, renamed: [] };
  if (!source.index.icons && source.kind !== "local-source" && unlisted.some((name) => name.startsWith(iconPrefix))) {
    throw new Error("This registry has no icons. Nothing was written.");
  }

  const wantsIcons = unlisted.some((name) => name.startsWith(iconPrefix));
  // Someone who types `search` may mean the icon. That is only a hint, so failing to load it is fine.
  const icons = wantsIcons ? await loadIconIndex(source) : source.index.icons && (await loadIconIndex(source).catch(() => undefined));
  const renamed: [string, string][] = [];
  const problems: string[] = [];
  const resolved = names.map((name) => {
    if (items.has(name)) return name;
    const icon = name.startsWith(iconPrefix) ? name.slice(iconPrefix.length) : undefined;
    if (icon !== undefined && icons?.icons.has(icon)) return name;
    const current = icon !== undefined ? icons?.aliases.get(icon) : undefined;
    if (current !== undefined) {
      renamed.push([name, iconPrefix + current]);
      return iconPrefix + current;
    }
    let closest: string[];
    if (icon !== undefined) closest = suggestIcons(icon, icons!).map((found) => iconPrefix + found);
    else {
      closest = suggestNames(name, items);
      if (icons?.icons.has(name) || icons?.aliases.has(name)) closest.push(iconPrefix + (icons.aliases.get(name) ?? name));
    }
    problems.push(
      `No ${icon === undefined ? "registry item" : "icon"} named ${JSON.stringify(icon ?? name)}.` +
        (closest.length > 0 ? ` Did you mean ${closest.join(", ")}?` : ""),
    );
    return name;
  });
  if (problems.length > 0) {
    const { homepage } = source.index.icons ?? {};
    const help = [
      ...(unlisted.some((name) => !name.startsWith(iconPrefix)) ? [`Run \`${listCommand}\` to see what is available.`] : []),
      ...(wantsIcons && homepage ? [`Search all icons: ${homepage}`] : []),
      "Nothing was written.",
    ];
    throw new Error([...problems, ...help].join("\n"));
  }
  return { names: [...new Set(resolved)], renamed };
}

export async function loadItem(source: RegistrySource, name: string, listed?: RegistryIndexItem): Promise<RegistryItem> {
  return inTheme(source, await loadOriginal(source, name, listed));
}

async function loadOriginal(source: RegistrySource, name: string, listed?: RegistryIndexItem): Promise<RegistryItem> {
  if (listed?.sourceSet !== undefined && listed.sourceSet !== "desktop") {
    throw new Error(`This version of the CLI cannot install "${name}". Nothing was written. Use the newest one: npx kui-kt@latest add ${name}`);
  }
  const file = itemPath(listed ?? { name, type: "registry:icon" });
  if (source.kind === "remote") {
    const url = `${source.root}/${file}`;
    return validateItem(await fetchJson(url, { allowHttp: source.allowHttp }), name, url);
  }
  if (source.kind === "local-artifacts") {
    const path = resolve(source.root, file);
    if (!existsSync(path)) throw new Error(`Registry file missing for "${name}": ${path}`);
    return validateItem(readLocalJson(path), name, path);
  }
  if (!listed) throw new Error(`"${name}" is not in ${source.root}`);
  const files = listed.files.map((file) => {
    const path = resolve(source.root, file.path);
    if (!isInside(source.root, path) || !existsSync(path)) {
      throw new Error(`Registry file missing for "${name}": ${file.path}`);
    }
    return { ...file, content: readLocal(path, limits.fileBytes) };
  });
  return validateItem({ ...listed, files, example: source.examples?.get(name) }, name, source.root);
}

/** Dependencies first, each item once, in the order the registry lists them. */
export async function resolveInstallOrder(
  source: RegistrySource,
  rootNames: string[],
  listCommand = "kui list",
): Promise<RegistryItem[]> {
  const listed = new Map(source.index.items.map((item) => [item.name, item]));
  const order: RegistryItem[] = [];
  const done = new Set<string>();
  let bytes = 0;

  async function visit(name: string, trail: string[]): Promise<void> {
    if (done.has(name)) return;
    if (trail.includes(name)) {
      const cycle = [...trail.slice(trail.indexOf(name)), name].join(" -> ");
      throw new Error(`Registry dependency cycle detected: ${cycle}.`);
    }
    const entry = listed.get(name);
    // Says how to get the icons.
    if (!entry && name.startsWith(iconPrefix) && source.kind === "local-source") await loadIconIndex(source);
    if (!entry && !(name.startsWith(iconPrefix) && source.index.icons)) {
      const parent = trail[trail.length - 1];
      throw new Error(
        parent === undefined
          ? `No registry item named ${JSON.stringify(name)}. Run \`${listCommand}\` to see what is available.`
          : `Registry item "${parent}" depends on unknown item "${name}".`,
      );
    }
    if (done.size + trail.length >= limits.installItems) {
      throw new Error(`Refusing to install more than ${limits.installItems} registry items at once.`);
    }
    const item = await loadItem(source, name, entry);
    for (const file of item.files) bytes += Buffer.byteLength(file.content, "utf8");
    if (bytes > limits.installBytes) {
      throw new Error(`Refusing to install more than ${limits.installBytes} bytes at once.`);
    }
    for (const dependency of item.registryDependencies) await visit(dependency, [...trail, name]);
    done.add(name);
    order.push(item);
  }

  for (const name of rootNames) await visit(name, []);
  return order;
}
