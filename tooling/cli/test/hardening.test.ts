import { afterEach, beforeEach, describe, expect, test } from "bun:test";
import {
  existsSync,
  mkdirSync,
  mkdtempSync,
  readFileSync,
  readdirSync,
  rmSync,
  symlinkSync,
  writeFileSync,
} from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { pathToFileURL } from "node:url";
import { fillReadme } from "../fill-readme";
import { version } from "../package.json";
import { commitInstall, planInstall } from "../src/install";
import { parseConfigDir, parseTarget } from "../src/paths";
import { fetchJson, limits, resolveRegistryBase } from "../src/registry";
import { cliPath, item, kui, makeProject, repoRoot, snapshot, sourceDir, writeArtifacts } from "./helpers";

let temp: string;
let servers: { stop(force?: boolean): unknown }[];

beforeEach(() => {
  temp = mkdtempSync(join(tmpdir(), "kui-hardening-"));
  servers = [];
});

afterEach(() => {
  for (const server of servers) server.stop(true);
  rmSync(temp, { recursive: true, force: true });
});

function serve(fetch: (request: Request) => Response | Promise<Response>) {
  const server = Bun.serve({ port: 0, hostname: "127.0.0.1", fetch });
  servers.push(server);
  return `http://127.0.0.1:${server.port}`;
}

/** Runs add and proves that a refusal leaves the project byte-for-byte alone. */
async function expectRefused(project: string, args: string[], message: RegExp) {
  const before = snapshot(project);
  const result = await kui(["add", ...args], project);
  expect(result.stderr).toMatch(message);
  expect(result.exitCode).toBe(1);
  expect(snapshot(project)).toEqual(before);
}

describe("path safety", () => {
  test("registry targets are an allowlist", () => {
    expect(parseTarget("ui/components/card/KuiCard.kt")).toEqual({
      root: "components",
      rest: ["card", "KuiCard.kt"],
    });
    expect(parseTarget("ui/theme/KuiTheme.kt")).toEqual({ root: "theme", rest: ["KuiTheme.kt"] });
    for (const target of [
      "",
      "/etc/x.kt",
      "//server/share/x.kt",
      "C:/x.kt",
      "C:x.kt",
      "C:\\x.kt",
      "\\\\server\\share\\x.kt",
      "../x.kt",
      "ui/components/../../x.kt",
      "ui/components/..",
      "ui/components/./x.kt",
      "ui/components//x.kt",
      "ui/components/x.kt/",
      "ui\\components\\x.kt",
      "ui/components/a\\..\\..\\x.kt",
      "ui/components/C:/x.kt",
      "ui/components/a/x.kt:stream.kt",
      "ui/components/.. /x.kt",
      "ui/components/a./x.kt",
      "ui/components/.git/x.kt",
      "ui/components/NUL.kt",
      "ui/components/a\u0000.kt",
      "ui/components/a\n.kt",
      "ui/components",
      "ui/other/x.kt",
      "x.kt",
      "ui/components/x/run.sh",
      "ui/components/x/build.gradle.kts",
      "ui/components/x/x.KT",
      "ui/components/x/x.kt.sh",
    ]) {
      expect(() => parseTarget(target), target).toThrow(/Refusing unsafe registry target/);
    }
  });

  test("kui.json directories must stay in the project", async () => {
    expect(parseConfigDir("./src/./main/", "sourceDir")).toEqual(["src", "main"]);
    expect(parseConfigDir(".", "sourceDir")).toEqual([]);
    const registry = writeArtifacts(join(temp, "r"), [item("a")]);
    for (const value of ["/tmp/x", "../x", "a/../../x", "a/..", "a//b", "C:/x", "C:x", "a\\b", "..\\x", "a/.. /b", "a:b"]) {
      for (const key of ["sourceDir", "componentsDir", "themeDir"]) {
        expect(() => parseConfigDir(value, key), value).toThrow(key);
      }
    }
    for (const key of ["sourceDir", "componentsDir", "themeDir"]) {
      const project = makeProject(join(temp, key), { [key]: "../outside" });
      await expectRefused(project, ["a", "--registry", registry], new RegExp(`"${key}" is not usable`));
    }
  });

  test("symbolic links never redirect a write outside the project", async () => {
    const registry = writeArtifacts(join(temp, "r"), [item("a", { "ui/components/a/A.kt": "val a = 1\n" })]);
    const outside = join(temp, "outside");
    mkdirSync(outside);
    writeFileSync(join(outside, "A.kt"), "val a = 1\n");
    const before = snapshot(outside);
    const leaf = `${sourceDir}/ui/components/a/A.kt`;

    const cases: [string, string, string, RegExp][] = [
      ["parent", `${sourceDir}/ui`, outside, /leaves the project/],
      ["source-root", "src", outside, /leaves the project/],
      ["file", leaf, join(outside, "A.kt"), /leaves the project/],
      ["dangling-file", leaf, join(outside, "new.kt"), /broken symbolic link/],
      ["dangling-dir", `${sourceDir}/ui`, join(outside, "new"), /broken symbolic link/],
    ];
    for (const [name, link, target, message] of cases) {
      const project = makeProject(join(temp, name));
      mkdirSync(join(project, link, ".."), { recursive: true });
      symlinkSync(target, join(project, link));
      await expectRefused(project, ["a", "--registry", registry], message);
      await expectRefused(project, ["a", "--registry", registry, "--dry-run"], message);
    }
    expect(snapshot(outside)).toEqual(before);
  });

  test("links inside the project and a linked project root keep working", async () => {
    const registry = writeArtifacts(join(temp, "r"), [item("a", { "ui/components/a/A.kt": "val a = 1\n" })]);
    const project = makeProject(join(temp, "p"));
    mkdirSync(join(project, "shared"));
    mkdirSync(join(project, sourceDir), { recursive: true });
    symlinkSync(join(project, "shared"), join(project, sourceDir, "ui"));
    symlinkSync(project, join(temp, "linked"));

    expect((await kui(["add", "a", "--registry", registry], join(temp, "linked"))).exitCode).toBe(0);
    expect(readFileSync(join(project, "shared/components/a/A.kt"), "utf8")).toBe("val a = 1\n");
  });

  test("init does not write through a dangling kui.json link", async () => {
    const project = join(temp, "p");
    mkdirSync(project);
    symlinkSync(join(temp, "outside.json"), join(project, "kui.json"));
    const result = await kui(["init"], project);
    expect(result.exitCode).toBe(1);
    expect(result.stderr).toContain("already exists");
    expect(existsSync(join(temp, "outside.json"))).toBe(false);
  });

  test("a directory at the target and two items sharing a target are refused", async () => {
    const registry = writeArtifacts(join(temp, "r"), [
      item("a", { "ui/components/x/A.kt": "1" }, { registryDependencies: ["b"] }),
      item("b", { "ui/components/x/a.kt": "2" }),
    ]);
    await expectRefused(makeProject(join(temp, "p1")), ["a", "--registry", registry], /both install/);
    const project = makeProject(join(temp, "p2"));
    mkdirSync(join(project, sourceDir, "ui/components/x/a.kt"), { recursive: true });
    await expectRefused(project, ["b", "--registry", registry], /not a regular file/);
  });
});

describe("registry response validation", () => {
  const noContent = { path: "ui/components/a/A.kt", target: "ui/components/a/A.kt" };
  const { registryDependencies: _deps, ...noDependencies } = item("a");
  const { files: _files, ...noFiles } = item("a");
  const oversized = "x".repeat(limits.fileBytes + 1);

  const cases: [string, unknown, RegExp][] = [
    ["wrong name", item("b"), /expected item "a" but got "b"/],
    ["array", [], /must be an object/],
    ["null", null, /must be an object/],
    ["missing files", noFiles, /missing a "files" array/],
    ["missing dependencies", noDependencies, /missing a "registryDependencies" array/],
    ["missing title", { ...item("a"), title: undefined }, /missing a non-empty "title"/],
    ["missing content", { ...item("a"), files: [noContent] }, /missing a "content" string/],
    ["non-string content", item("a", { "ui/components/a/A.kt": 1 }), /missing a "content" string/],
    ["file not an object", { ...item("a"), files: ["x"] }, /must be an object/],
    ["dependency path", { ...item("a"), registryDependencies: ["../x"] }, /invalid entry/],
    ["gradle injection", { ...item("a"), dependencies: ["a:b\u001b[2J"] }, /invalid entry/],
    ["terminal escape", { ...item("a"), title: "\u001b[2Jx" }, /control characters/],
    ["binary content", item("a", { "ui/components/a/A.kt": "a\u0000b" }), /not plain text/],
    ["lone surrogate", item("a", { "ui/components/a/A.kt": "a\ud800b" }), /not plain text/],
    ["script file", item("a", { "ui/components/a/run.sh": "x" }), /only \.kt files/],
    ["file too large", item("a", { "ui/components/a/A.kt": oversized }), /larger than/],
    [
      "too many files",
      item("a", Object.fromEntries(Array.from({ length: limits.filesPerItem + 1 }, (_, i) => [`ui/components/a/F${i}.kt`, ""]))),
      /more than 100 entries/,
    ],
  ];
  for (const [name, response, message] of cases) {
    test(`item: ${name}`, async () => {
      const registry = writeArtifacts(join(temp, "r"), [item("a")]);
      writeFileSync(join(registry, "a.json"), JSON.stringify(response));
      await expectRefused(makeProject(join(temp, "p")), ["a", "--registry", registry], message);
    });
  }

  test("index: malformed, duplicate, and newer schema", async () => {
    const project = makeProject(join(temp, "p"));
    for (const [index, message] of [
      [{ items: undefined }, /missing a "items" array/],
      [{ version: 1 }, /missing a non-empty "version"/],
      [{ schemaVersion: 2 }, /Update the CLI/],
      [{ items: [item("a"), item("a")] }, /more than once/],
      [{ items: [{ ...item("a"), name: "../a" }] }, /invalid registry item name/],
      [{ items: [{ ...item("a"), name: "index" }] }, /invalid registry item name/],
    ] as const) {
      const registry = writeArtifacts(join(temp, "r"), [item("a")], index);
      await expectRefused(project, ["a", "--registry", registry], message);
    }
  });

  test("total install size is capped", async () => {
    const big = "x".repeat(limits.fileBytes);
    const count = limits.installBytes / limits.fileBytes / 4 + 1;
    const names = Array.from({ length: count }, (_, i) => `i${i}`);
    const registry = writeArtifacts(
      join(temp, "r"),
      names.map((name) => item(name, Object.fromEntries([0, 1, 2, 3].map((i) => [`ui/components/${name}/F${i}.kt`, big])))),
      { items: names.map((name) => item(name)) },
    );
    await expectRefused(makeProject(join(temp, "p")), [...names, "--registry", registry], /bytes at once/);
  });
});

describe("network", () => {
  test("plain HTTP needs --allow-http unless it is loopback", async () => {
    for (const ok of ["https://example.com/r/", "http://localhost:1/r", "http://127.0.0.1:1", "http://[::1]:1"]) {
      expect(resolveRegistryBase(ok, temp, false)).toBe(ok.replace(/\/$/, ""));
    }
    for (const bad of ["http://example.com/r", "HTTP://192.168.1.2/r", "http://127.0.0.1.example.com", "http://localhost.example.com"]) {
      expect(() => resolveRegistryBase(bad, temp, false), bad).toThrow(/--allow-http/);
      expect(resolveRegistryBase(bad, temp, true)).toMatch(/^http:/);
    }
    const result = await kui(["init", "--registry", "http://registry.invalid/r"], temp);
    expect(result.exitCode).toBe(1);
    expect(result.stderr).toContain("--allow-http");
    expect(existsSync(join(temp, "kui.json"))).toBe(false);
  });

  test("rejects credentials without echoing them, queries, and other schemes", () => {
    expect(() => resolveRegistryBase("https://user:s3cret@example.com", temp, false)).toThrow(
      /^(?!.*s3cret).*credentials/,
    );
    expect(() => resolveRegistryBase("https://example.com/r?x=1", temp, false)).toThrow(/query/);
    expect(() => resolveRegistryBase("ftp://example.com/r", temp, false)).toThrow(/Unsupported/);
    expect(() => resolveRegistryBase("file:///tmp/r", temp, false)).toThrow(/Unsupported/);
  });

  test("requests only the index and the needed items", async () => {
    const items = [item("a", undefined, { registryDependencies: ["b"] }), item("b"), item("unused")];
    const requests: string[] = [];
    const url = serve((request) => {
      const { pathname } = new URL(request.url);
      requests.push(`${request.method} ${pathname}`);
      if (pathname === "/index.json") return Response.json({ schemaVersion: 1, name: "f", version: "1", items });
      return Response.json(items.find((entry) => pathname === `/${entry.name}.json`));
    });
    const project = makeProject(join(temp, "p"));
    expect((await kui(["add", "a", "--registry", url], project)).exitCode).toBe(0);
    expect(requests).toEqual(["GET /index.json", "GET /a.json", "GET /b.json"]);
  });

  test("escape sequences in a bad response do not reach the terminal", async () => {
    const url = serve(() => new Response("\u001b[2J\u001b]0;x\u0007"));
    const result = await kui(["list", "--registry", url], temp);
    expect(result.exitCode).toBe(1);
    expect(result.stderr).toContain("Invalid JSON");
    expect(result.stderr).not.toContain("\u001b");
  });
});

// Bun and Node ship different fetch implementations, and users run both.
describe.each(["bun", "node"])("network limits under %s", (runtime) => {
  async function fetchVia(url: string, options: { timeoutMs?: number; maxBytes?: number } = {}) {
    if (runtime === "bun") return fetchJson(url, options);
    const module = join(temp, "registry.mjs");
    if (!existsSync(module)) {
      const source = join(cliPath, "../registry.ts");
      const build = Bun.spawnSync(["bun", "build", source, "--target=node", `--outfile=${module}`]);
      expect(build.exitCode).toBe(0);
    }
    const script = `
      const { fetchJson } = await import(process.argv[1]);
      await fetchJson(process.argv[2], JSON.parse(process.argv[3])).then(
        (value) => console.log(JSON.stringify({ value })),
        (error) => console.log(JSON.stringify({ error: error.message })),
      );`;
    const proc = Bun.spawn(
      ["node", "--input-type=module", "-e", script, pathToFileURL(module).href, url, JSON.stringify(options)],
      { stdout: "pipe", stderr: "inherit" },
    );
    const result = JSON.parse(await new Response(proc.stdout).text());
    if (result.error !== undefined) throw new Error(result.error);
    return result.value;
  }

  test("follows same-origin redirects only, with a limit", async () => {
    const other = serve(() => Response.json({ stolen: true }));
    const url = serve((request) => {
      const { pathname } = new URL(request.url);
      if (pathname === "/ok") return Response.json({ ok: true });
      if (pathname === "/same") return Response.redirect("/ok", 302);
      if (pathname === "/cross") return Response.redirect(`${other}/x`, 302);
      if (pathname === "/scheme") return new Response(null, { status: 302, headers: { location: "file:///etc/passwd" } });
      if (pathname === "/nowhere") return new Response(null, { status: 302 });
      return Response.redirect("/loop", 302);
    });
    expect(await fetchVia(`${url}/same`)).toEqual({ ok: true });
    await expect(fetchVia(`${url}/cross`)).rejects.toThrow(/Refusing registry redirect/);
    await expect(fetchVia(`${url}/scheme`)).rejects.toThrow(/Refusing registry redirect/);
    await expect(fetchVia(`${url}/nowhere`)).rejects.toThrow(/without a location/);
    await expect(fetchVia(`${url}/loop`)).rejects.toThrow(/more than 5 times/);
  }, 30_000); // Starts Node five times, which is slow on Windows.

  test("times out on stalled headers and stalled bodies", async () => {
    const url = serve((request) =>
      new URL(request.url).pathname === "/headers"
        ? new Promise<Response>(() => {})
        : new Response(new ReadableStream({ start: (controller) => controller.enqueue(new TextEncoder().encode("{")) })),
    );
    await expect(fetchVia(`${url}/headers`, { timeoutMs: 150 })).rejects.toThrow(/Timed out after 150ms/);
    await expect(fetchVia(`${url}/body`, { timeoutMs: 150 })).rejects.toThrow(/Timed out after 150ms/);
  });

  test("caps the decompressed response size and requires UTF-8", async () => {
    const url = serve((request) =>
      new URL(request.url).pathname === "/gzip"
        ? new Response(Bun.gzipSync(Buffer.alloc(200_000, 32)), { headers: { "content-encoding": "gzip" } })
        : new Response(new Uint8Array([0x22, 0xff, 0x22])),
    );
    await expect(fetchVia(`${url}/gzip`, { maxBytes: 100_000 })).rejects.toThrow(/larger than 100000/);
    await expect(fetchVia(`${url}/latin1`)).rejects.toThrow(/not valid UTF-8/);
  });
});

describe("dependency resolution", () => {
  test("reports the full cycle, self-dependency, and unknown dependencies", async () => {
    const registry = writeArtifacts(join(temp, "r"), [
      item("a", undefined, { registryDependencies: ["b"] }),
      item("b", undefined, { registryDependencies: ["c"] }),
      item("c", undefined, { registryDependencies: ["b"] }),
      item("self", undefined, { registryDependencies: ["self"] }),
      item("broken", undefined, { registryDependencies: ["ghost"] }),
    ]);
    const project = makeProject(join(temp, "p"));
    await expectRefused(project, ["a", "--registry", registry], /cycle detected: b -> c -> b/);
    await expectRefused(project, ["self", "--registry", registry], /self -> self/);
    await expectRefused(project, ["broken", "--registry", registry], /"broken" depends on unknown item "ghost"/);
    await expectRefused(project, ["ghost", "--registry", registry], /No registry item named "ghost"/);
  });

  test("adding several items reads only their installation records, once per unchanged record", async () => {
    const registry = writeArtifacts(join(temp, "r"), [
      item("left", undefined, { registryDependencies: ["base"] }),
      item("right", undefined, { registryDependencies: ["base"] }),
      item("base"),
      item("other"),
    ]);
    const project = makeProject(join(temp, "p"), { registry });
    expect((await kui(["add", "other"], project)).exitCode).toBe(0);
    const args = ["add", "left", "right", "left"];
    const first = await kui(args, project);
    expect(first.exitCode).toBe(0);
    expect(first.stdout).not.toContain("Commit it");
    writeFileSync(join(project, sourceDir, "ui/components/base/base.kt"), "// mine\n");
    const before = snapshot(project);

    // Count actual reads in the CLI process without patching the test runner's file system.
    const probe = join(temp, "reads.ts");
    writeFileSync(probe, `
      import { mock } from "bun:test";
      import * as fs from "node:fs";
      import { basename, dirname } from "node:path";
      const read = fs.readFileSync;
      mock.module("node:fs", () => ({ ...fs, readFileSync(path, ...args) {
        if (basename(dirname(path)) === ".kui") console.log("read " + basename(path));
        return read(path, ...args);
      }}));
      await import(${JSON.stringify(pathToFileURL(cliPath).href)});
    `);
    const again = await kui(args, project, { script: probe });
    expect(again.exitCode).toBe(0);
    expect(again.stdout).toContain("(base -> left -> right)");
    expect(again.stdout).toContain("1 kept");
    expect(again.stdout.match(/^read .+$/gm)?.sort()).toEqual(["read base.json", "read left.json", "read right.json"]);
    expect(snapshot(project)).toEqual(before);

    // Equal versions alone do not mean the bytes on disk match what add would write.
    const record = join(project, ".kui/base.json");
    writeFileSync(record, readFileSync(record, "utf8").trimEnd());
    expect((await kui(args, project)).exitCode).toBe(0);
    expect(snapshot(project)).toEqual(before);
  });

  test("diamonds install once in a stable order", async () => {
    const registry = writeArtifacts(join(temp, "r"), [
      item("top", undefined, { registryDependencies: ["right", "left"] }),
      item("left", undefined, { registryDependencies: ["base"] }),
      item("right", undefined, { registryDependencies: ["base"] }),
      item("base"),
    ]);
    const project = makeProject(join(temp, "p"));
    for (let i = 0; i < 2; i += 1) {
      const result = await kui(["add", "top", "base", "top", "--registry", registry, "--dry-run"], project);
      expect(result.stdout).toContain("(base -> right -> left -> top)");
      expect(result.stdout).toContain("4 to write");
    }
  });
});

describe("atomic writes", () => {
  test("a failure while staging leaves nothing behind", () => {
    const project = makeProject(join(temp, "p"));
    const config = { style: "s", platform: "p", sourceDir: "src", componentsDir: "c", themeDir: "t" };
    const items = [item("a", { "ui/theme/A.kt": "1", "ui/components/a/A.kt": "2" })] as never;

    const entries = planInstall(project, config, null, items);
    // The second file needs a directory where there is a file by now.
    mkdirSync(join(project, "src/c"), { recursive: true });
    writeFileSync(join(project, "src/c/a"), "mine");
    const before = snapshot(project);
    expect(() => commitInstall(entries)).toThrow(/no files were changed/);
    expect(snapshot(project)).toEqual(before);
  });

  test("a failure while renaming rolls back files already in place", async () => {
    // a.kt is both a file and a directory, which only surfaces during the commit.
    const registry = writeArtifacts(join(temp, "r"), [
      item("a", { "ui/components/a/First.kt": "1", "ui/components/a/a.kt": "2", "ui/components/a/a.kt/B.kt": "3" }),
    ]);
    await expectRefused(makeProject(join(temp, "p")), ["a", "--registry", registry], /no files were changed/);
  });

  test("a file or link that appears after planning is not overwritten", () => {
    const project = makeProject(join(temp, "p"));
    const config = { style: "s", platform: "p", sourceDir: "src", componentsDir: "c", themeDir: "t" };
    const items = [item("a", { "ui/components/a/A.kt": "1", "ui/components/a/B.kt": "2" })] as never;
    const target = join(project, "src/c/a/B.kt");

    const entries = planInstall(project, config, null, items);
    mkdirSync(join(project, "src/c/a"), { recursive: true });
    writeFileSync(target, "mine");
    expect(() => commitInstall(entries)).toThrow(/path changed during the install/);
    expect(readFileSync(target, "utf8")).toBe("mine");
    expect(readdirSync(join(project, "src/c/a"))).toEqual(["B.kt"]);

    rmSync(join(project, "src"), { recursive: true });
    mkdirSync(join(temp, "outside"));
    symlinkSync(join(temp, "outside"), join(project, "src"));
    expect(() => commitInstall(entries)).toThrow(/directory changed during the install/);
    expect(readdirSync(join(temp, "outside"))).toEqual([]);
  });

  test("success leaves no temporary files, and conflicts keep the other writes", async () => {
    const registry = writeArtifacts(join(temp, "r"), [
      item("a", { "ui/components/a/A.kt": "1", "ui/components/a/B.kt": "2" }),
    ]);
    const project = makeProject(join(temp, "p"));
    const dir = join(project, sourceDir, "ui/components/a");
    mkdirSync(dir, { recursive: true });
    writeFileSync(join(dir, "A.kt"), "mine");
    const result = await kui(["add", "a", "--registry", registry], project);
    expect(result.exitCode).toBe(1);
    expect(result.stdout).toContain("1 written, 0 identical, 1 conflict(s)");
    expect(snapshot(dir)).toEqual({ "A.kt": "mine", "B.kt": "2" });
  });
});

describe("command line", () => {
  test("help documents every command and option", async () => {
    for (const args of [[], ["help"], ["--help"], ["-h"], ["add", "--help"], ["init", "-h"]]) {
      const result = await kui(args, temp);
      expect(result.exitCode).toBe(0);
      for (const word of ["init", "add", "list", "--package", "--registry", "--allow-http", "--dry-run", "KUI_REGISTRY", "Exit codes"]) {
        expect(result.stdout).toContain(word);
      }
    }
    expect(readdirSync(temp)).toEqual([]);
  });

  test("unknown commands, options, and arguments fail without side effects", async () => {
    for (const [args, message] of [
      [["frobnicate"], /Unknown command: frobnicate/],
      [["constructor"], /Unknown command/],
      [["init", "--dry-run"], /Unknown option for kui init: --dry-run/],
      [["init", "extra"], /Unexpected argument/],
      [["init", "--registry"], /requires a value/],
      [["init", "--package="], /requires a value/],
      [["list", "extra"], /Unexpected argument/],
      [["add", "a", "--force"], /Unknown option for kui add: --force/],
      [["add", "a", "--dry-run=false"], /does not take a value/],
      [["add", "a", "--registry", "--dry-run"], /requires a value/],
      [["add"], /Usage: kui add/],
    ] as const) {
      const result = await kui([...args], temp);
      expect(result.exitCode, args.join(" ")).toBe(1);
      expect(result.stderr).toMatch(message);
      expect(readdirSync(temp)).toEqual([]);
    }
  });

  test("list reports a broken kui.json instead of silently using the default registry", async () => {
    writeFileSync(join(temp, "kui.json"), "{");
    const result = await kui(["list"], temp);
    expect(result.exitCode).toBe(1);
    expect(result.stderr).toContain("Could not parse");
  });
});

describe("package", () => {
  test("the README names this version for pnpm", () => {
    const readme = readFileSync(join(repoRoot, "tooling/cli/README.md"), "utf8");
    expect(readme).toContain(`pnpm dlx kui-kt@${version}`);
    expect(fillReadme(readme.replaceAll(version, "0.0.1"))).toBe(readme);
  });

  test("npm tarball holds only the bundle, README, LICENSE, and package.json", () => {
    const result = Bun.spawnSync(["npm", "pack", "--dry-run", "--json"], {
      cwd: join(cliPath, "../.."),
      env: { ...process.env, npm_config_cache: join(temp, "npm-cache"), npm_config_offline: "true" },
      stdout: "pipe",
      stderr: "pipe",
    });
    expect(result.exitCode).toBe(0);
    const output = result.stdout.toString();
    const [pack] = JSON.parse(output.slice(output.indexOf("[\n")));
    expect(pack.files.map((file: { path: string }) => file.path).sort()).toEqual([
      "LICENSE",
      "README.md",
      "dist/index.js",
      "package.json",
    ]);
  }, 60_000); // npm starts slowly on Windows.

  test("the packaged LICENSE is the repository LICENSE", () => {
    expect(readFileSync(join(cliPath, "../../LICENSE"), "utf8")).toBe(readFileSync(join(repoRoot, "LICENSE"), "utf8"));
  });
});

describe("registry:build safety", () => {
  const build = (...args: string[]) =>
    Bun.spawnSync(["bun", join(repoRoot, "tooling/build-registry.ts"), ...args], { stdout: "pipe", stderr: "pipe" });

  test("refuses to replace a directory that is not a previous build", () => {
    const out = join(temp, "public");
    mkdirSync(out);
    writeFileSync(join(out, "favicon.ico"), "keep");
    const result = build("--out", out);
    expect(result.exitCode).toBe(1);
    expect(result.stderr.toString()).toContain("refusing to replace");
    expect(readdirSync(out)).toEqual(["favicon.ico"]);
    expect(build("--out", join(out, "r")).exitCode).toBe(0);
    expect(build("--out", join(out, "r")).exitCode).toBe(0);
  });

  test("refuses items the CLI would refuse", () => {
    const source = join(temp, "source");
    mkdirSync(source);
    writeFileSync(join(source, "run.sh"), "x");
    writeFileSync(
      join(source, "registry.json"),
      JSON.stringify({
        name: "f",
        version: "1",
        items: [{ ...item("a"), files: [{ path: "run.sh", target: "ui/components/a/run.sh" }] }],
      }),
    );
    const result = build("--source", source, "--out", join(temp, "out"));
    expect(result.exitCode).toBe(1);
    expect(result.stderr.toString()).toContain("only .kt files");
    expect(existsSync(join(temp, "out"))).toBe(false);
  });
});
