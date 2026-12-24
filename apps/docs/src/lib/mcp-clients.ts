import { site } from "./site";

export const mcpEndpoint = `${site.url}/mcp`;

/** Shared by the homepage quick setup and the full MCP guide. */
export const mcpClients = [
  {
    id: "claude-code",
    name: "Claude Code",
    summary: "One terminal command",
    file: "Terminal",
    instruction: "Run this in your project, then reopen Claude Code.",
    config: `claude mcp add --transport http kui ${mcpEndpoint}`,
  },
  {
    id: "cursor",
    name: "Cursor",
    summary: "A project config file",
    file: ".cursor/mcp.json",
    instruction: "Add this to .cursor/mcp.json, then enable Kui in Cursor’s MCP settings.",
    config: JSON.stringify({ mcpServers: { kui: { url: mcpEndpoint } } }, null, 2),
  },
  {
    id: "vscode",
    name: "VS Code",
    summary: "One workspace file",
    file: ".vscode/mcp.json",
    instruction: "Add this to .vscode/mcp.json, then start Kui from the file’s server controls.",
    config: JSON.stringify({ servers: { kui: { type: "http", url: mcpEndpoint } } }, null, 2),
  },
  {
    id: "codex",
    name: "Codex CLI",
    summary: "One config block",
    file: "~/.codex/config.toml",
    instruction: "Add this to ~/.codex/config.toml, then start a new Codex session.",
    config: `[mcp_servers.kui]\nurl = "${mcpEndpoint}"`,
  },
  {
    id: "other",
    name: "Other MCP client",
    summary: "The same server URL",
    file: "Server URL",
    instruction: "Add a server named kui. Choose Streamable HTTP and paste this URL. Read-only, with no authentication.",
    config: mcpEndpoint,
  },
] as const;
