/**
 * Hosted Model Context Protocol (MCP) server for Kui.
 *
 * It runs in the docs Worker as a stateless Streamable HTTP endpoint at `/mcp`: JSON-RPC 2.0 over POST, with no
 * sessions and no stream. The registry data is built into the server bundle by `vite-plugins/mcp-data.ts`; docs
 * Markdown is read from the site's own docs pages through the whitelist in `data.docs`.
 */

export const SITE_URL = "https://kui.tszones.com";
export const MCP_URL = `${SITE_URL}/mcp`;
export const SERVER_NAME = "kui";
export const INSTALL_COMMAND = "npx kui-kt@latest add";

export type McpFile = { path: string; target: string };

export type McpItem = {
  name: string;
  title: string;
  description: string;
  type: "component" | "screen" | "library" | "theme";
  category?: string;
  platforms: string[];
  dependencies: string[];
  registryDependencies: string[];
  minCompose?: string;
  sourceSet?: string;
  variants?: string[];
  sizes?: string[];
  example?: string[];
  files: McpFile[];
  docsUrl?: string;
  pageUrl?: string;
};

export type McpIconIndex = {
  version: string;
  tags: Record<string, string[]>;
  aliases: Record<string, string>;
};

export type McpData = {
  /** The registry version from `registry/registry.json`. */
  version: string;
  items: McpItem[];
  icons: McpIconIndex;
  /** The docs pages that `read_doc` may read, such as `/docs/installation` or `/docs/components/button`. */
  docs: string[];
};

export type McpContext = {
  data: McpData;
  /** Returns the processed Markdown at a docs address, such as `/docs/installation.md`. */
  readDoc: (path: string) => Promise<string | undefined>;
};

const PROTOCOL_VERSIONS = ["2025-11-25", "2025-06-18", "2025-03-26", "2024-11-05"];
const DEFAULT_PROTOCOL_VERSION = "2025-06-18";

const CORS_HEADERS: Record<string, string> = {
  "access-control-allow-origin": "*",
  "access-control-allow-methods": "POST, GET, OPTIONS",
  "access-control-allow-headers": "Content-Type, Accept, Authorization, MCP-Protocol-Version, MCP-Session-Id, Last-Event-ID",
  "access-control-expose-headers": "MCP-Protocol-Version, MCP-Session-Id",
  "access-control-max-age": "86400",
};

const INSTALL_HINT =
  "Check the components already in the project first. Run an install command from the Gradle project root, read kui.json for the package name, and compile the affected module.";

const SERVER_INSTRUCTIONS =
  "Kui is a source-first Compose Multiplatform component registry. Check which components the project already has first. Use search_items or list_components to find a component, screen, or icon, get_item for its metadata, dependencies, example, and docs URL, and read_doc for the installation, CLI, theming, or component guides. Install with the returned command (npx kui-kt@latest add <name>) from the Gradle project root, read kui.json for the package name, then compile the affected module.";

const READ_ONLY = {
  readOnlyHint: true,
  destructiveHint: false,
  idempotentHint: true,
  openWorldHint: false,
} as const;

const limitSchema = (maximum: number, fallback: number) => ({
  type: "integer",
  minimum: 1,
  maximum,
  default: fallback,
});

export const TOOLS = [
  {
    name: "search_items",
    title: "Search Kui items",
    description:
      "Search Kui components, screens, and Lucide icons by name, title, or description. Returns matching registry item names, their type, and the exact install command. Check the project for existing components first, then run an install command from the Gradle project root.",
    inputSchema: {
      type: "object",
      properties: {
        query: {
          type: "string",
          minLength: 1,
          description: 'Words from a name, title, or description, such as "button", "sign in", or "arrow left".',
        },
        type: {
          type: "string",
          enum: ["component", "screen", "icon"],
          description: "Only return this kind of item.",
        },
        limit: { ...limitSchema(50, 10), description: "Maximum number of results." },
      },
      required: ["query"],
      additionalProperties: false,
    },
    annotations: READ_ONLY,
  },
  {
    name: "list_components",
    title: "List Kui components",
    description:
      "List Kui's Compose Multiplatform components with titles, descriptions, categories, platforms, and install commands. Filter with a category such as form, layout, feedback, navigation, action, display, or typography.",
    inputSchema: {
      type: "object",
      properties: {
        category: {
          type: "string",
          minLength: 1,
          description: "Only return components in this category.",
        },
      },
      additionalProperties: false,
    },
    annotations: READ_ONLY,
  },
  {
    name: "get_item",
    title: "Get a Kui item",
    description:
      "Get one Kui registry item by name, such as \"button\", \"login-01\", or \"icon/search\". Returns its metadata, install command, documentation URL, Gradle dependencies, registry dependencies, files, and example Kotlin. Check the project for an existing component before adding it.",
    inputSchema: {
      type: "object",
      properties: {
        name: {
          type: "string",
          minLength: 1,
          description: "Registry item name, for example button, login-01, theme, or icon/search.",
        },
      },
      required: ["name"],
      additionalProperties: false,
    },
    annotations: READ_ONLY,
  },
  {
    name: "search_icons",
    title: "Search Kui icons",
    description:
      "Search Kui's 2,204 Lucide icons by name, tag, or old name. Matching ignores case and hyphens. Each result has the install command for adding that icon alone.",
    inputSchema: {
      type: "object",
      properties: {
        query: {
          type: "string",
          minLength: 1,
          description: 'Icon name or words, such as "search", "arrow left", or "ArrowLeft".',
        },
        limit: { ...limitSchema(100, 20), description: "Maximum number of results." },
      },
      required: ["query"],
      additionalProperties: false,
    },
    annotations: READ_ONLY,
  },
  {
    name: "read_doc",
    title: "Read Kui docs",
    description:
      "Read a Kui documentation page as Markdown. Pass a docs path such as /docs/installation, /docs/cli, /docs/theming, /docs/screens, /docs/assistants, /docs/components/button, or https://kui.tszones.com/docs/installation.md. Only Kui docs pages are allowed.",
    inputSchema: {
      type: "object",
      properties: {
        path: {
          type: "string",
          minLength: 1,
          description: "Kui docs path or URL, for example /docs/installation or /docs/components/button.",
        },
      },
      required: ["path"],
      additionalProperties: false,
    },
    annotations: READ_ONLY,
  },
] as const;

type SearchResultItem = {
  name: string;
  type: "component" | "screen" | "icon";
  title: string;
  description: string;
  install: string;
};

type ComponentListItem = {
  name: string;
  title: string;
  description: string;
  category?: string;
  platforms: string[];
  install: string;
};

type JsonRpcId = string | number | null;

type JsonRpcError = {
  jsonrpc: "2.0";
  id: JsonRpcId;
  error: { code: number; message: string; data?: unknown };
};

class InvalidParams extends Error {}

const isRecord = (value: unknown): value is Record<string, unknown> =>
  typeof value === "object" && value !== null && !Array.isArray(value);

const compact = (value: string) =>
  value
    .toLowerCase()
    .normalize("NFKD")
    .replace(/[^a-z0-9]/g, "");

const wordsOf = (value: string) =>
  value
    .replace(/([a-z0-9])([A-Z])/g, "$1-$2")
    .toLowerCase()
    .normalize("NFKD")
    .split(/[^a-z0-9]+/)
    .filter(Boolean);

const installOf = (name: string) => `${INSTALL_COMMAND} ${name}`;

const iconTitle = (name: string) => name.replaceAll("-", " ").replace(/^./, (letter) => letter.toUpperCase());

const iconProperty = (name: string) => {
  const words = name
    .normalize("NFKD")
    .replace(/[\u0300-\u036f]/g, "")
    .split(/[^a-zA-Z0-9]+/)
    .filter(Boolean);
  return words.map((word) => word[0]!.toUpperCase() + word.slice(1)).join("");
};

/** `buildIcons` gives this one icon a file name that is not its Kotlin property. */
const ICON_FILE_NAMES: Record<string, string> = { letters: "LettersIcon" };

const iconFile = (name: string, property: string) => `${ICON_FILE_NAMES[name] ?? property}.kt`;

function jsonResponse(body: unknown, status = 200, headers: Record<string, string> = {}): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      "content-type": "application/json; charset=utf-8",
      "cache-control": "no-store",
      ...CORS_HEADERS,
      ...headers,
    },
  });
}

function rpcError(id: JsonRpcId, code: number, message: string, data?: unknown, status = 200): Response {
  const error: JsonRpcError["error"] = { code, message, ...(data === undefined ? {} : { data }) };
  return jsonResponse({ jsonrpc: "2.0", id, error } satisfies JsonRpcError, status);
}

function accepted(): Response {
  return new Response(null, { status: 202, headers: { "cache-control": "no-store", ...CORS_HEADERS } });
}

function negotiateProtocolVersion(requested: unknown): string {
  return typeof requested === "string" && PROTOCOL_VERSIONS.includes(requested) ? requested : DEFAULT_PROTOCOL_VERSION;
}

/** A GET is a page unless the caller asks only for the MCP transport (JSON or an event stream). */
function wantsTransport(accept: string | null): boolean {
  if (!accept) return false;
  if (/\btext\/html\b/i.test(accept)) return false;
  return /\bapplication\/json\b|\btext\/event-stream\b/i.test(accept);
}

/** `tools/call` returns content blocks for the model, plus the same JSON as structured content. */
function jsonResult(payload: unknown): { content: { type: "text"; text: string }[]; structuredContent: unknown } {
  return {
    content: [{ type: "text", text: JSON.stringify(payload, null, 2) }],
    structuredContent: payload,
  };
}

function toolError(message: string): { content: { type: "text"; text: string }[]; isError: true } {
  return { content: [{ type: "text", text: message }], isError: true };
}

function itemScore(query: string, item: McpItem): number | undefined {
  const wanted = compact(query);
  if (!wanted) return undefined;
  const name = compact(item.name);
  const title = compact(item.title);
  if (name === wanted || title === wanted) return 0;
  if (name.startsWith(wanted)) return 10;
  if (title.startsWith(wanted)) return 11;
  if (name.includes(wanted)) return 20;
  if (title.includes(wanted)) return 21;
  const tokens = wordsOf(query);
  const text = [item.name, item.title, item.description, item.category ?? "", ...(item.variants ?? []), ...(item.sizes ?? []), item.type].join(" ");
  const haystack = text.toLowerCase();
  const hayWords = new Set(wordsOf(text));
  if (!tokens.every((token) => hayWords.has(token) || haystack.includes(token))) return undefined;
  const inName = tokens.filter((token) => name.includes(compact(token)) || title.includes(compact(token))).length;
  return 30 + (tokens.length - inName) * 6 + Math.min(item.name.length, 40) / 100;
}

type IconHit = { name: string; score: number };

function scoreIcons(data: McpData, query: string): IconHit[] {
  const wanted = compact(query);
  if (!wanted) return [];
  const tokens = wordsOf(query);
  const oldNames = new Map<string, string[]>();
  for (const [old, name] of Object.entries(data.icons.aliases)) {
    const list = oldNames.get(name);
    if (list) list.push(old);
    else oldNames.set(name, [old]);
  }
  const hits: IconHit[] = [];
  for (const [name, tags] of Object.entries(data.icons.tags)) {
    const compactName = compact(name);
    const compactOld = (oldNames.get(name) ?? []).map(compact);
    let score: number | undefined;
    if (compactName === wanted || compactOld.includes(wanted)) score = 1;
    else if (compactName.startsWith(wanted)) score = 12;
    else if (compactOld.some((old) => old.startsWith(wanted))) score = 13;
    else if (compactName.includes(wanted)) score = 24;
    else if (compactOld.some((old) => old.includes(wanted))) score = 25;
    else if (tags.some((tag) => compact(tag) === wanted)) score = 30;
    else if (tokens.length > 0) {
      const nameWords = wordsOf(name);
      const tagWords = new Set(tags.flatMap(wordsOf));
      if (tokens.every((token) => nameWords.includes(token))) score = 36;
      else if (tokens.every((token) => nameWords.includes(token) || tagWords.has(token))) score = 42;
    }
    if (score !== undefined) hits.push({ name, score });
  }
  return hits;
}

function iconResultItem(iconName: string): SearchResultItem {
  return {
    name: `icon/${iconName}`,
    type: "icon",
    title: iconTitle(iconName),
    description: `The ${iconName} icon of Lucide.`,
    install: installOf(`icon/${iconName}`),
  };
}

function searchItems(data: McpData, query: string, type: string | undefined, limit: number): SearchResultItem[] {
  type Hit = { score: number; kind: "item" | "icon"; name: string; item?: McpItem; icon?: string };
  const hits: Hit[] = [];
  if (type !== "icon") {
    for (const item of data.items) {
      if (type === "component" && item.type !== "component") continue;
      if (type === "screen" && item.type !== "screen") continue;
      if (type === undefined && item.type !== "component" && item.type !== "screen") continue;
      const score = itemScore(query, item);
      if (score === undefined) continue;
      hits.push({ score, kind: "item", name: item.name, item });
    }
  }
  if (type === undefined || type === "icon") {
    for (const { name, score } of scoreIcons(data, query)) hits.push({ score, kind: "icon", name, icon: name });
  }
  hits.sort(
    (left, right) =>
      left.score - right.score ||
      (left.kind === right.kind ? 0 : left.kind === "item" ? -1 : 1) ||
      left.name.length - right.name.length ||
      left.name.localeCompare(right.name),
  );
  return hits.slice(0, limit).map((hit) =>
    hit.kind === "item"
      ? {
          name: hit.item!.name,
          type: hit.item!.type === "screen" ? "screen" : "component",
          title: hit.item!.title,
          description: hit.item!.description,
          install: installOf(hit.item!.name),
        }
      : iconResultItem(hit.icon!),
  );
}

function listComponents(data: McpData, category: string | undefined): ComponentListItem[] {
  const wanted = category?.trim().toLowerCase();
  return data.items
    .filter((item) => item.type === "component")
    .filter((item) => wanted === undefined || (item.category ?? "").toLowerCase() === wanted)
    .sort((left, right) => left.title.localeCompare(right.title))
    .map((item) => ({
      name: item.name,
      title: item.title,
      description: item.description,
      ...(item.category === undefined ? {} : { category: item.category }),
      platforms: item.platforms,
      install: installOf(item.name),
    }));
}

function getIconItem(data: McpData, iconName: string): Record<string, unknown> | undefined {
  const tags = data.icons.tags[iconName];
  if (!tags) return undefined;
  const property = iconProperty(iconName);
  const file = iconFile(iconName, property);
  const title = iconTitle(iconName);
  return {
    name: `icon/${iconName}`,
    type: "icon",
    title,
    description: `The ${iconName} icon of Lucide.`,
    install: installOf(`icon/${iconName}`),
    docsUrl: `${SITE_URL}/docs/components/icon.md`,
    pageUrl: `${SITE_URL}/icons?icon=${encodeURIComponent(iconName)}`,
    dependencies: [],
    registryDependencies: ["icon"],
    example: `KuiIcon(KuiIcons.${property}, contentDescription = "${title}")`,
    tags,
    files: [{ path: `icon/${file}`, target: `ui/components/icon/${file}` }],
    hint: INSTALL_HINT,
  };
}

function getItem(data: McpData, name: string): Record<string, unknown> | undefined {
  const iconName = name.startsWith("icon/") ? name.slice("icon/".length) : undefined;
  if (iconName !== undefined) return getIconItem(data, iconName);
  const item = data.items.find((entry) => entry.name === name);
  if (item) {
    return {
      name: item.name,
      type: item.type,
      title: item.title,
      description: item.description,
      ...(item.category === undefined ? {} : { category: item.category }),
      platforms: item.platforms,
      install: installOf(item.name),
      ...(item.docsUrl === undefined ? {} : { docsUrl: item.docsUrl }),
      ...(item.pageUrl === undefined ? {} : { pageUrl: item.pageUrl }),
      dependencies: item.dependencies,
      registryDependencies: item.registryDependencies,
      ...(item.minCompose === undefined ? {} : { minCompose: item.minCompose }),
      ...(item.sourceSet === undefined ? {} : { sourceSet: item.sourceSet }),
      ...(item.variants === undefined ? {} : { variants: item.variants }),
      ...(item.sizes === undefined ? {} : { sizes: item.sizes }),
      ...(item.example === undefined ? {} : { example: item.example.join("\n") }),
      files: item.files,
      hint: INSTALL_HINT,
    };
  }
  // A bare icon name works too when no component or screen has that name.
  if (data.icons.tags[name]) return getIconItem(data, name);
  return undefined;
}

function missingItem(data: McpData, name: string) {
  const guesses = searchItems(data, name, undefined, 5).map((item) => item.name);
  const similar = guesses.length > 0 ? ` Similar items: ${guesses.join(", ")}.` : "";
  return toolError(
    `No Kui registry item named "${name}".${similar} Use search_items for components and screens, search_icons for icons, or pass an icon name as icon/<name>.`,
  );
}

/** Only docs paths from `data.docs` are allowed. No URL is fetched. */
function resolveDocPath(input: string, allowed: string[]): string | undefined {
  let value = input.trim();
  if (value === "") return undefined;
  if (/^[a-z][a-z0-9+.-]*:\/\//i.test(value)) {
    let parsed: URL;
    try {
      parsed = new URL(value);
    } catch {
      return undefined;
    }
    if (parsed.origin !== SITE_URL) return undefined;
    value = parsed.pathname;
  } else if (value.includes("://")) {
    return undefined;
  }
  value = value.replace(/[?#].*$/, "").replace(/\/+$/, "");
  if (value === "" || value === "/") value = "/docs";
  if (!value.startsWith("/")) value = value === "docs" || value.startsWith("docs/") ? `/${value}` : `/docs/${value}`;
  value = value.replace(/\.(?:md|mdx)$/i, "");
  if (value === "/docs/index") value = "/docs";
  return allowed.includes(value) ? value : undefined;
}

function requireString(args: Record<string, unknown>, key: string): string {
  const value = args[key];
  if (typeof value !== "string" || value.trim() === "") throw new InvalidParams(`"${key}" must be a non-empty string`);
  return value.trim();
}

function optionalLimit(args: Record<string, unknown>, key: string, fallback: number, maximum: number): number {
  const value = args[key];
  if (value === undefined) return fallback;
  if (typeof value !== "number" || !Number.isInteger(value) || value < 1 || value > maximum) {
    throw new InvalidParams(`"${key}" must be an integer from 1 to ${maximum}`);
  }
  return value;
}

function readType(args: Record<string, unknown>): "component" | "screen" | "icon" | undefined {
  const value = args.type;
  if (value === undefined) return undefined;
  if (typeof value !== "string") throw new InvalidParams('"type" must be component, screen, or icon');
  const normalized = value.trim().toLowerCase();
  if (["component", "components", "registry:ui", "ui"].includes(normalized)) return "component";
  if (["screen", "screens", "registry:screen"].includes(normalized)) return "screen";
  if (["icon", "icons", "registry:icon"].includes(normalized)) return "icon";
  throw new InvalidParams('"type" must be component, screen, or icon');
}

async function callTool(name: string, args: Record<string, unknown>, ctx: McpContext): Promise<unknown> {
  switch (name) {
    case "search_items": {
      const query = requireString(args, "query");
      const type = readType(args);
      const limit = optionalLimit(args, "limit", 10, 50);
      return jsonResult({ items: searchItems(ctx.data, query, type, limit), hint: INSTALL_HINT });
    }
    case "list_components": {
      const category = args.category;
      if (category !== undefined && (typeof category !== "string" || category.trim() === "")) {
        throw new InvalidParams('"category" must be a non-empty string');
      }
      return jsonResult({ items: listComponents(ctx.data, category as string | undefined), hint: INSTALL_HINT });
    }
    case "get_item": {
      const itemName = requireString(args, "name");
      const item = getItem(ctx.data, itemName);
      return item ? jsonResult(item) : missingItem(ctx.data, itemName);
    }
    case "search_icons": {
      const query = requireString(args, "query");
      const limit = optionalLimit(args, "limit", 20, 100);
      const items = scoreIcons(ctx.data, query)
        .sort((left, right) => left.score - right.score || left.name.length - right.name.length || left.name.localeCompare(right.name))
        .slice(0, limit)
        .map(({ name }) => iconResultItem(name));
      return jsonResult({ items, hint: INSTALL_HINT });
    }
    case "read_doc": {
      const requested = requireString(args, "path");
      const docPath = resolveDocPath(requested, ctx.data.docs);
      if (!docPath) {
        return toolError(
          `No Kui docs page matches "${requested}". Pass a docs path such as /docs/installation, /docs/cli, /docs/theming, /docs/screens, /docs/assistants, or /docs/components/button.`,
        );
      }
      const markdown = await ctx.readDoc(`${docPath}.md`);
      if (markdown === undefined) return toolError(`The Kui docs page ${docPath} is not available.`);
      return {
        content: [{ type: "text", text: markdown }],
        structuredContent: { path: docPath, url: `${SITE_URL}${docPath}.md`, markdown },
      };
    }
    default:
      throw new InvalidParams(`Unknown tool: ${name}`);
  }
}

async function handlePost(request: Request, ctx: McpContext): Promise<Response> {
  let raw: string;
  try {
    raw = await request.text();
  } catch {
    return rpcError(null, -32700, "Parse error", undefined, 400);
  }
  let message: unknown;
  try {
    message = JSON.parse(raw);
  } catch {
    return rpcError(null, -32700, "Parse error", undefined, 400);
  }
  if (!isRecord(message)) return rpcError(null, -32600, "Invalid Request", undefined, 400);
  const hasId = Object.prototype.hasOwnProperty.call(message, "id");
  const rawId = message.id;
  const id: JsonRpcId = typeof rawId === "string" || typeof rawId === "number" || rawId === null ? rawId : null;
  if (message.jsonrpc !== "2.0" || typeof message.method !== "string") {
    return rpcError(hasId ? id : null, -32600, "Invalid Request", undefined, 400);
  }
  // JSON-RPC notifications have no response body. `notifications/initialized` ends here with 202.
  if (!hasId) return accepted();

  try {
    switch (message.method) {
      case "initialize": {
        const params = isRecord(message.params) ? message.params : {};
        const protocolVersion = negotiateProtocolVersion(params.protocolVersion);
        return jsonResponse(
          {
            jsonrpc: "2.0",
            id,
            result: {
              protocolVersion,
              capabilities: { tools: { listChanged: false } },
              serverInfo: { name: SERVER_NAME, version: ctx.data.version },
              instructions: SERVER_INSTRUCTIONS,
            },
          },
          200,
          { "mcp-protocol-version": protocolVersion },
        );
      }
      case "ping":
        return jsonResponse({ jsonrpc: "2.0", id, result: {} });
      case "tools/list":
        return jsonResponse({ jsonrpc: "2.0", id, result: { tools: TOOLS } });
      case "tools/call": {
        if (!isRecord(message.params)) throw new InvalidParams("tools/call expects a params object");
        const toolName = message.params.name;
        if (typeof toolName !== "string" || toolName === "") throw new InvalidParams("tools/call requires a tool name");
        if (!TOOLS.some((tool) => tool.name === toolName)) throw new InvalidParams(`Unknown tool: ${toolName}`);
        const rawArgs = message.params.arguments;
        if (rawArgs !== undefined && rawArgs !== null && !isRecord(rawArgs)) {
          throw new InvalidParams("tools/call arguments must be an object");
        }
        const result = await callTool(toolName, isRecord(rawArgs) ? rawArgs : {}, ctx);
        return jsonResponse({ jsonrpc: "2.0", id, result });
      }
      default:
        return rpcError(id, -32601, `Method not found: ${message.method}`);
    }
  } catch (error) {
    if (error instanceof InvalidParams) return rpcError(id, -32602, error.message);
    console.error("[kui-mcp]", error);
    return rpcError(id, -32603, "Internal error");
  }
}

/**
 * Handles `/mcp` and returns `undefined` for a browser GET, which falls through to the Connect to AI page.
 * Every other path also returns `undefined` so the site's routes handle it.
 */
export async function handleMcpRequest(request: Request, ctx: McpContext): Promise<Response | undefined> {
  const url = new URL(request.url);
  if (url.pathname !== "/mcp" && url.pathname !== "/mcp/") return undefined;
  const method = request.method.toUpperCase();
  if (method === "OPTIONS") {
    return new Response(null, { status: 204, headers: { allow: "POST, GET, OPTIONS", ...CORS_HEADERS } });
  }
  if (method === "POST") return handlePost(request, ctx);
  if (method === "GET" || method === "HEAD") {
    if (wantsTransport(request.headers.get("accept"))) {
      return jsonResponse(
        {
          error: "Method not allowed",
          message:
            "POST JSON-RPC 2.0 requests to https://kui.tszones.com/mcp with Accept: application/json. This stateless server does not open a GET event stream. Open /mcp in a browser for client setup.",
        },
        405,
        { allow: "POST, OPTIONS" },
      );
    }
    return undefined;
  }
  return jsonResponse({ error: "Method not allowed" }, 405, { allow: "POST, OPTIONS" });
}
