import { expect, test } from "bun:test";
import { resolve } from "node:path";
import { type McpContext, handleMcpRequest } from "../src/lib/mcp";
import { buildMcpData } from "../vite-plugins/mcp-data";

const endpoint = "https://kui.tszones.com/mcp";
const data = buildMcpData(resolve(import.meta.dir, "../../.."));
const readCalls: string[] = [];
const context: McpContext = {
  data,
  readDoc: async (path) => {
    readCalls.push(path);
    return `# ${path}\n`;
  },
};

type JsonRpcBody = {
  jsonrpc?: string;
  id?: unknown;
  result?: any;
  error?: { code: number; message: string; data?: unknown };
};

async function post(body: unknown, headers: Record<string, string> = {}): Promise<Response> {
  const response = await handleMcpRequest(
    new Request(endpoint, {
      method: "POST",
      headers: { "content-type": "application/json", accept: "application/json, text/event-stream", ...headers },
      body: typeof body === "string" ? body : JSON.stringify(body),
    }),
    context,
  );
  expect(response).toBeInstanceOf(Response);
  return response!;
}

async function json(response: Response): Promise<JsonRpcBody> {
  return (await response.json()) as JsonRpcBody;
}

async function rpc(method: string, params?: unknown, id: string | number = 1): Promise<{ response: Response; body: JsonRpcBody }> {
  const response = await post({ jsonrpc: "2.0", id, method, ...(params === undefined ? {} : { params }) });
  return { response, body: await json(response) };
}

async function callTool(name: string, args: Record<string, unknown> = {}) {
  return rpc("tools/call", { name, arguments: args });
}

function payload(body: JsonRpcBody) {
  const result = body.result as { content: { type: string; text: string }[]; structuredContent?: unknown; isError?: boolean };
  expect(result.isError).toBeUndefined();
  const parsed = JSON.parse(result.content[0]!.text);
  expect(result.structuredContent).toEqual(parsed);
  return parsed;
}

test("the baked index holds the registry items, docs whitelist, and all Lucide icons", () => {
  expect(data.version).toMatch(/^\d+\.\d+\.\d+$/);
  expect(data.items.some(({ name, type }) => name === "button" && type === "component")).toBe(true);
  expect(data.items.some(({ name, type }) => name === "login-01" && type === "screen")).toBe(true);
  expect(Object.keys(data.icons.tags).length).toBeGreaterThan(2200);
  expect(data.icons.version).toBe("1.95.0");
  for (const path of ["/docs/installation", "/docs/cli", "/docs/theming", "/docs/assistants", "/docs/screens", "/docs/components/button"]) {
    expect(data.docs).toContain(path);
  }
  expect(data.items.find(({ name }) => name === "button")?.docsUrl).toBe("https://kui.tszones.com/docs/components/button.md");
  expect(data.items.find(({ name }) => name === "login-01")).toMatchObject({
    docsUrl: "https://kui.tszones.com/docs/screens.md",
    pageUrl: "https://kui.tszones.com/screens/login-01",
  });
});

test("initialize returns the Kui server, protocol version, tools capability, and instructions", async () => {
  const { response, body } = await rpc("initialize", {
    protocolVersion: "2025-06-18",
    capabilities: {},
    clientInfo: { name: "test", version: "1.0.0" },
  });
  expect(response.status).toBe(200);
  expect(response.headers.get("content-type")).toContain("application/json");
  expect(response.headers.get("access-control-allow-origin")).toBe("*");
  expect(body.jsonrpc).toBe("2.0");
  expect(body.id).toBe(1);
  expect(body.result.protocolVersion).toBe("2025-06-18");
  expect(body.result.capabilities.tools).toBeDefined();
  expect(body.result.serverInfo).toEqual({ name: "kui", version: data.version });
  expect(body.result.instructions).toContain("npx kui-kt@latest add");
  expect(body.result.instructions).toContain("Gradle project root");

  const fallback = await rpc("initialize", { protocolVersion: "1999-01-01" });
  expect(fallback.body.result.protocolVersion).toBe("2025-06-18");
});

test("notifications are accepted with 202 and no body, and ping answers", async () => {
  const notification = await post({ jsonrpc: "2.0", method: "notifications/initialized" });
  expect(notification.status).toBe(202);
  expect(await notification.text()).toBe("");

  const { response, body } = await rpc("ping", undefined, "ping-1");
  expect(response.status).toBe(200);
  expect(body.id).toBe("ping-1");
  expect(body.result).toEqual({});
});

test("tools/list describes five read-only tools with object input schemas", async () => {
  const { body } = await rpc("tools/list");
  const tools = body.result.tools as { name: string; description: string; inputSchema: Record<string, unknown>; annotations: Record<string, unknown> }[];
  expect(tools.map(({ name }) => name)).toEqual(["search_items", "list_components", "get_item", "search_icons", "read_doc"]);
  for (const tool of tools) {
    expect(tool.description.length).toBeGreaterThan(30);
    expect(tool.inputSchema.type).toBe("object");
    expect(tool.annotations.readOnlyHint).toBe(true);
  }
});

test("search_items finds a component with its exact install command", async () => {
  const { body } = await callTool("search_items", { query: "button" });
  const result = payload(body);
  expect(result.items[0]).toMatchObject({
    name: "button",
    type: "component",
    title: "Button",
    install: "npx kui-kt@latest add button",
  });
  expect(result.items[0].description.length).toBeGreaterThan(20);
  expect(result.hint).toContain("Gradle project root");
  expect(result.hint).toContain("kui.json");

  const screen = payload((await callTool("search_items", { query: "sign in" })).body);
  expect(screen.items.some(({ name, type }: { name: string; type: string }) => name === "login-01" && type === "screen")).toBe(true);
});

test("search_items filters by type and respects the limit", async () => {
  const icons = payload((await callTool("search_items", { query: "search", type: "icon", limit: 5 })).body);
  expect(icons.items.length).toBeLessThanOrEqual(5);
  expect(icons.items.every(({ type }: { type: string }) => type === "icon")).toBe(true);
  expect(icons.items.some(({ name }: { name: string }) => name === "icon/search")).toBe(true);

  const components = payload((await callTool("search_items", { query: "button", type: "component" })).body);
  expect(components.items.every(({ type }: { type: string }) => type === "component")).toBe(true);
  expect(components.items.some(({ name }: { name: string }) => name === "button")).toBe(true);

  const limited = payload((await callTool("search_items", { query: "a", limit: 3 })).body);
  expect(limited.items.length).toBe(3);
});

test("list_components includes categories, platforms, and filters by category", async () => {
  const all = payload((await callTool("list_components")).body);
  expect(all.items.length).toBeGreaterThan(40);
  expect(all.items.find(({ name }: { name: string }) => name === "button")).toMatchObject({
    title: "Button",
    category: "action",
    install: "npx kui-kt@latest add button",
  });
  expect(all.items.find(({ name }: { name: string }) => name === "button").platforms).toContain("android");

  const form = payload((await callTool("list_components", { category: "form" })).body);
  expect(form.items.length).toBeGreaterThan(5);
  expect(form.items.every(({ category }: { category: string }) => category === "form")).toBe(true);
  expect(form.items.some(({ name }: { name: string }) => name === "button")).toBe(false);
});

test("get_item returns metadata, docs URL, dependencies, example Kotlin, and files", async () => {
  const button = payload((await callTool("get_item", { name: "button" })).body);
  expect(button).toMatchObject({
    name: "button",
    type: "component",
    title: "Button",
    install: "npx kui-kt@latest add button",
    docsUrl: "https://kui.tszones.com/docs/components/button.md",
  });
  expect(button.dependencies).toContain("org.jetbrains.compose.foundation:foundation");
  expect(button.registryDependencies).toContain("theme");
  expect(button.example).toContain("KuiButton");
  expect(button.files.length).toBeGreaterThan(0);
  expect(button.hint).toContain("Gradle project root");

  const screen = payload((await callTool("get_item", { name: "login-01" })).body);
  expect(screen).toMatchObject({
    name: "login-01",
    type: "screen",
    docsUrl: "https://kui.tszones.com/docs/screens.md",
    pageUrl: "https://kui.tszones.com/screens/login-01",
  });

  const icon = payload((await callTool("get_item", { name: "icon/search" })).body);
  expect(icon).toMatchObject({
    name: "icon/search",
    type: "icon",
    install: "npx kui-kt@latest add icon/search",
    docsUrl: "https://kui.tszones.com/docs/components/icon.md",
  });
  expect(icon.example).toContain("KuiIcons.Search");
  expect(icon.files[0].target).toBe("ui/components/icon/Search.kt");
});

test("get_item names an item that does not exist", async () => {
  const { body } = await callTool("get_item", { name: "no-such-item" });
  expect(body.result.isError).toBe(true);
  expect(body.result.content[0].text).toContain("no-such-item");
  expect(body.result.content[0].text).toContain("search_items");
});

test("search_icons ignores case and hyphens and returns installable icon names", async () => {
  for (const query of ["arrow left", "arrow-left", "ArrowLeft", "arrow_left"]) {
    const result = payload((await callTool("search_icons", { query, limit: 5 })).body);
    expect(result.items[0]).toMatchObject({
      name: "icon/arrow-left",
      type: "icon",
      install: "npx kui-kt@latest add icon/arrow-left",
    });
  }
  const search = payload((await callTool("search_icons", { query: "search", limit: 10 })).body);
  expect(search.items.some(({ name }: { name: string }) => name === "icon/search")).toBe(true);
  expect(search.hint).toContain("Gradle project root");

  const limited = payload((await callTool("search_icons", { query: "arrow", limit: 3 })).body);
  expect(limited.items.length).toBe(3);
});

test("read_doc reads whitelisted docs as Markdown and refuses everything else", async () => {
  readCalls.length = 0;
  const { body } = await callTool("read_doc", { path: "installation" });
  expect(body.result.isError).toBeUndefined();
  expect(body.result.content[0].text).toBe("# /docs/installation.md\n");
  expect(readCalls).toEqual(["/docs/installation.md"]);

  const viaUrl = await callTool("read_doc", { path: "https://kui.tszones.com/docs/components/button.md" });
  expect(viaUrl.body.result.isError).toBeUndefined();
  expect(readCalls).toEqual(["/docs/installation.md", "/docs/components/button.md"]);

  readCalls.length = 0;
  for (const path of ["https://example.com/docs/installation", "/docs/not-a-page", "../../etc/passwd", "/mcp"]) {
    const bad = await callTool("read_doc", { path });
    expect(bad.body.result.isError).toBe(true);
  }
  expect(readCalls).toEqual([]);
});

test("invalid JSON, unknown methods, unknown tools, and bad arguments return JSON-RPC errors", async () => {
  const parseError = await post("{not json");
  expect(parseError.status).toBe(400);
  expect((await json(parseError)).error?.code).toBe(-32700);
  expect((await json(await post("{not json"))).id).toBeNull();

  const invalidRequest = await post({ jsonrpc: "1.0", id: 7, method: "ping" });
  expect(invalidRequest.status).toBe(400);
  expect((await json(invalidRequest)).error?.code).toBe(-32600);

  const unknownMethod = await rpc("resources/list");
  expect(unknownMethod.response.status).toBe(200);
  expect(unknownMethod.body.error?.code).toBe(-32601);
  expect(unknownMethod.body.error?.message).toContain("resources/list");

  const unknownTool = await callTool("delete_everything");
  expect(unknownTool.body.error?.code).toBe(-32602);
  expect(unknownTool.body.error?.message).toContain("Unknown tool");

  const missingArgument = await callTool("get_item");
  expect(missingArgument.body.error?.code).toBe(-32602);

  const badLimit = await callTool("search_icons", { query: "search", limit: 0 });
  expect(badLimit.body.error?.code).toBe(-32602);

  const badType = await callTool("search_items", { query: "button", type: "folder" });
  expect(badType.body.error?.code).toBe(-32602);
});

test("GET serves the page unless the caller asks for a transport, and OPTIONS allows CORS", async () => {
  const options = await handleMcpRequest(new Request(endpoint, { method: "OPTIONS" }), context);
  expect(options?.status).toBe(204);
  expect(options?.headers.get("access-control-allow-origin")).toBe("*");
  expect(options?.headers.get("access-control-allow-methods")).toContain("POST");

  const headerSets: Record<string, string>[] = [{ accept: "text/html,application/xhtml+xml" }, {}, { accept: "*/*" }];
  for (const headers of headerSets) {
    const page = await handleMcpRequest(new Request(endpoint, { method: "GET", headers }), context);
    expect(page).toBeUndefined();
  }

  const transport = await handleMcpRequest(new Request(endpoint, { method: "GET", headers: { accept: "application/json, text/event-stream" } }), context);
  expect(transport?.status).toBe(405);
  expect(transport?.headers.get("allow")).toContain("POST");
  const body = (await transport!.json()) as { error?: string; message?: string };
  expect(body.error).toBe("Method not allowed");
  expect(body.message).toContain("POST");

  const elsewhere = await handleMcpRequest(new Request("https://kui.tszones.com/docs", { method: "POST" }), context);
  expect(elsewhere).toBeUndefined();
});
