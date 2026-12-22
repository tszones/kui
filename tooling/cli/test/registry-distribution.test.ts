import { afterEach, beforeEach, describe, expect, test } from "bun:test";
import { existsSync, mkdirSync, mkdtempSync, readFileSync, readdirSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join, resolve } from "node:path";
import { itemPath, readSourceRegistry } from "../src/registry";

const cliPath = resolve(import.meta.dir, "../src/index.ts");
const buildScript = resolve(import.meta.dir, "../../build-registry.ts");
const repoRoot = resolve(import.meta.dir, "../../..");
const repoRegistry = resolve(repoRoot, "registry");

let tempRoot: string;
let fixtureSource: string;
let fixtureOut: string;

function run(args: string[], cwd = tempRoot, command = "bun", script = cliPath) {
  const result = Bun.spawnSync([command, script, ...args], {
    cwd,
    stdout: "pipe",
    stderr: "pipe",
  });
  return {
    exitCode: result.exitCode,
    stdout: result.stdout.toString(),
    stderr: result.stderr.toString(),
  };
}

async function runAsyncWithEnv(args: string[], cwd: string, env: Record<string, string>) {
  const proc = Bun.spawn(["bun", cliPath, ...args], {
    cwd,
    env: { ...process.env, ...env },
    stdout: "pipe",
    stderr: "pipe",
  });
  const [stdout, stderr, exitCode] = await Promise.all([
    new Response(proc.stdout).text(),
    new Response(proc.stderr).text(),
    proc.exited,
  ]);
  return { exitCode, stdout, stderr };
}

async function runAsync(args: string[], cwd = tempRoot, command = "bun", script = cliPath) {
  const proc = Bun.spawn([command, script, ...args], {
    cwd,
    stdout: "pipe",
    stderr: "pipe",
  });
  const [stdout, stderr, exitCode] = await Promise.all([
    new Response(proc.stdout).text(),
    new Response(proc.stderr).text(),
    proc.exited,
  ]);
  return { exitCode, stdout, stderr };
}

function buildFixture() {
  const result = Bun.spawnSync(
    ["bun", buildScript, "--source", fixtureSource, "--out", fixtureOut],
    { stdout: "pipe", stderr: "pipe" },
  );
  expect(result.exitCode).toBe(0);
}

function writeFixture() {
  mkdirSync(join(fixtureSource, "base/files"), { recursive: true });
  mkdirSync(join(fixtureSource, "alpha/files"), { recursive: true });
  mkdirSync(join(fixtureSource, "beta/files"), { recursive: true });
  writeFileSync(join(fixtureSource, "base/files/KuiBase.kt"), "package dev.kui.base\nval base = 1\n");
  writeFileSync(join(fixtureSource, "alpha/files/KuiAlpha.kt"), "package dev.kui.alpha\nval alpha = \"α\"\n");
  writeFileSync(join(fixtureSource, "beta/files/KuiBeta.kt"), "package dev.kui.beta\nval beta = 2\n");
  writeFileSync(
    join(fixtureSource, "registry.json"),
    JSON.stringify({
      name: "fixture-ui",
      version: "9.9.9",
      items: [
        {
          name: "alpha",
          title: "Alpha",
          description: "Alpha fixture",
          type: "registry:ui",
          dependencies: ["dep.alpha:alpha"],
          registryDependencies: ["base"],
          files: [{ path: "alpha/files/KuiAlpha.kt", target: "ui/components/alpha/KuiAlpha.kt", type: "registry:file" }],
        },
        {
          name: "base",
          title: "Base",
          description: "Base fixture",
          type: "registry:ui",
          dependencies: ["dep.base:base"],
          registryDependencies: [],
          files: [{ path: "base/files/KuiBase.kt", target: "ui/components/base/KuiBase.kt", type: "registry:file" }],
        },
        {
          name: "beta",
          title: "Beta",
          description: "Beta fixture",
          type: "registry:ui",
          dependencies: ["dep.beta:beta"],
          registryDependencies: ["base", "alpha"],
          files: [{ path: "beta/files/KuiBeta.kt", target: "ui/components/beta/KuiBeta.kt", type: "registry:file" }],
        },
      ],
    }),
  );
}

function writeConfig(dir: string, extra: Record<string, unknown> = {}) {
  writeFileSync(
    join(dir, "kui.json"),
    `${JSON.stringify(
      {
        style: "neutral",
        platform: "multiplatform",
        sourceDir: "src/commonMain/kotlin",
        componentsDir: "ui/components",
        themeDir: "ui/theme",
        ...extra,
      },
      null,
      2,
    )}\n`,
  );
}

function serveDirectory(dir: string) {
  return Bun.serve({
    port: 0,
    hostname: "127.0.0.1",
    fetch(request) {
      const url = new URL(request.url);
      const name = decodeURIComponent(url.pathname).replace(/^\/+/, "");
      if (!name || name.includes("..")) return new Response("not found", { status: 404 });
      const path = join(dir, name);
      if (!existsSync(path)) return new Response("not found", { status: 404 });
      return new Response(Bun.file(path));
    },
  });
}

beforeEach(() => {
  tempRoot = mkdtempSync(join(tmpdir(), "kui-dist-test-"));
  fixtureSource = join(tempRoot, "fixture-registry");
  fixtureOut = join(tempRoot, "fixture-dist");
  writeFixture();
  buildFixture();
});

afterEach(() => {
  rmSync(tempRoot, { recursive: true, force: true });
});

describe("registry:build", () => {
  test("minCompose becomes a compileSdk for each item and one requirement for all of them", () => {
    const file = join(fixtureSource, "registry.json");
    const source = JSON.parse(readFileSync(file, "utf8"));
    const row = (version: string, androidCompileSdk: string) => ({
      version,
      kotlin: "2.1.0",
      androidxVersion: version,
      androidxBom: "2026.01.00",
      androidCompileSdk,
      androidGradlePlugin: "8.6.0",
    });
    const composeVersions = [row("1.8.0", "35"), row("1.12.0", "37"), row("1.13.0", "37.1")];
    /** `minCompose` of alpha, base, and beta. Alpha uses base; beta uses both. */
    const build = (...minCompose: (string | undefined)[]) => {
      const items = source.items.map((item: object, at: number) => ({ ...item, minCompose: minCompose[at] }));
      const versions = composeVersions.map((entry) => ({ ...entry, gradle: "9.4.1" }));
      writeFileSync(file, JSON.stringify({ ...source, composeVersions: versions, items }));
      const result = Bun.spawnSync(["bun", buildScript, "--source", fixtureSource, "--out", fixtureOut], { stdout: "pipe", stderr: "pipe" });
      if (result.exitCode !== 0) return result.stderr.toString();
      const index = JSON.parse(readFileSync(join(fixtureOut, "index.json"), "utf8"));
      expect(index.composeVersions).toEqual(composeVersions);
      const beta = JSON.parse(readFileSync(join(fixtureOut, "beta.json"), "utf8"));
      expect([beta.minCompose, beta.minCompileSdk]).toEqual([index.items[2].minCompose, index.items[2].minCompileSdk]);
      return [index.compose.version, ...index.items.map((item: { minCompileSdk: string }) => item.minCompileSdk)];
    };
    expect(build("1.8.0", "1.8.0", "1.12.0")).toEqual(["1.12.0", "35", "35", "37"]);
    // An item that has not been tested with older versions needs the newest.
    expect(build("1.8.0", "1.8.0", undefined)).toEqual(["1.13.0", "35", "35", "37.1"]);
    expect(build("1.8.0", "1.8.0", "1.9.0")).toContain('"beta" has minCompose 1.9.0, which is not in composeVersions');
    expect(build("1.8.0", "1.12.0", "1.12.0")).toContain('"alpha" has minCompose 1.8.0, but "base" needs a newer Compose');
  });

  test("emits deterministic index and item files with byte-identical content", () => {
    const out1 = join(tempRoot, "out1");
    const out2 = join(tempRoot, "out2");
    for (const out of [out1, out2]) {
      const result = Bun.spawnSync(["bun", buildScript, "--out", out], {
        cwd: repoRoot,
        stdout: "pipe",
        stderr: "pipe",
      });
      expect(result.exitCode).toBe(0);
    }

    const sourceRegistry = readSourceRegistry(repoRegistry) as { items: { name: string; type: string; sourceSet?: string; files: { path: string }[] }[] };
    const index = JSON.parse(readFileSync(join(out1, "index.json"), "utf8"));
    expect(index.schemaVersion).toBe(1);
    expect(index.items.map((item: { name: string }) => item.name)).toEqual(
      sourceRegistry.items.map((item) => item.name).sort(),
    );
    for (const entry of [...index.items.filter((item: { type: string }) => item.type !== "registry:screen"), ...index.screens]) {
      expect(entry.files.length).toBeGreaterThan(0);
      for (const file of entry.files) {
        expect(typeof file.path).toBe("string");
        expect(typeof file.target).toBe("string");
        expect("content" in file).toBe(false);
      }
    }

    for (const item of sourceRegistry.items) {
      const itemJson = JSON.parse(readFileSync(join(out1, itemPath(item)), "utf8"));
      expect(itemJson.name).toBe(item.name);
      for (const file of item.files) {
        const built = itemJson.files.find((entry: { path: string }) => entry.path === file.path);
        expect(built).toBeDefined();
        const expected = readFileSync(join(repoRegistry, file.path), "utf8");
        expect(Buffer.from(built.content, "utf8").equals(Buffer.from(expected, "utf8"))).toBe(true);
      }
    }

    const files1 = (readdirSync(out1, { recursive: true }) as string[]).sort();
    const files2 = (readdirSync(out2, { recursive: true }) as string[]).sort();
    expect(files1).toEqual(files2);
    for (const name of files1.filter((name) => name.endsWith(".json"))) {
      expect(readFileSync(join(out1, name), "utf8")).toBe(readFileSync(join(out2, name), "utf8"));
    }
  });

  test("fails on missing file, unknown dependency, and cycle", () => {
    const missing = join(tempRoot, "missing");
    mkdirSync(join(missing, "a/files"), { recursive: true });
    writeFileSync(
      join(missing, "registry.json"),
      JSON.stringify({ name: "m", version: "1", items: [{ name: "a", title: "A", description: "A", type: "x", files: [{ path: "a/files/no.kt", target: "ui/components/a/no.kt" }] }] }),
    );
    expect(
      Bun.spawnSync(["bun", buildScript, "--source", missing, "--out", join(tempRoot, "o1")]).exitCode,
    ).not.toBe(0);

    const unknown = join(tempRoot, "unknown");
    mkdirSync(join(unknown, "a/files"), { recursive: true });
    writeFileSync(join(unknown, "a/files/a.kt"), "a");
    writeFileSync(
      join(unknown, "registry.json"),
      JSON.stringify({ name: "m", version: "1", items: [{ name: "a", title: "A", description: "A", type: "x", registryDependencies: ["nope"], files: [{ path: "a/files/a.kt", target: "ui/components/a/a.kt" }] }] }),
    );
    expect(
      Bun.spawnSync(["bun", buildScript, "--source", unknown, "--out", join(tempRoot, "o2")]).exitCode,
    ).not.toBe(0);

    const cycle = join(tempRoot, "cycle");
    mkdirSync(join(cycle, "a/files"), { recursive: true });
    mkdirSync(join(cycle, "b/files"), { recursive: true });
    writeFileSync(join(cycle, "a/files/a.kt"), "a");
    writeFileSync(join(cycle, "b/files/b.kt"), "b");
    writeFileSync(
      join(cycle, "registry.json"),
      JSON.stringify({
        name: "m",
        version: "1",
        items: [
          { name: "a", title: "A", description: "A", type: "x", registryDependencies: ["b"], files: [{ path: "a/files/a.kt", target: "ui/components/a/a.kt" }] },
          { name: "b", title: "B", description: "B", type: "x", registryDependencies: ["a"], files: [{ path: "b/files/b.kt", target: "ui/components/b/b.kt" }] },
        ],
      }),
    );
    expect(
      Bun.spawnSync(["bun", buildScript, "--source", cycle, "--out", join(tempRoot, "o3")]).exitCode,
    ).not.toBe(0);
  });
});

describe("names of the components", () => {
  /** Words of a name that are written in capitals. */
  const acronyms = ["api", "html", "otp", "qr", "ui", "url"];

  test("the registry and the site write them as words, such as Icon Button and Input OTP", () => {
    for (const name of readdirSync(join(repoRegistry, "components"))) {
      const title = name
        .split("-")
        .map((word) => (acronyms.includes(word) ? word.toUpperCase() : word[0].toUpperCase() + word.slice(1)))
        .join(" ");
      const item = JSON.parse(readFileSync(join(repoRegistry, "components", name, "item.json"), "utf8"));
      expect(item.title).toBe(title);
      // Items that only other components use have no page.
      const page = join(repoRoot, "apps/docs/content/docs/components", `${name}.mdx`);
      if (existsSync(page)) expect(readFileSync(page, "utf8")).toContain(`\ntitle: ${title}\n`);
    }
  });
});

describe("remote registry mode", () => {
  test("list reads index.json from a served build", async () => {
    const server = serveDirectory(fixtureOut);
    try {
      const result = await runAsync(["list", "--registry", `http://127.0.0.1:${server.port}`]);
      expect(result.exitCode).toBe(0);
      expect(result.stdout).toContain(`Registry: http://127.0.0.1:${server.port}`);
      expect(result.stdout).toContain("fixture-ui 9.9.9");
      expect(result.stdout).toContain("alpha");
      expect(result.stdout).toContain("beta");
    } finally {
      server.stop(true);
    }
  });

  test("adds one item with recursive dependencies and prints Gradle dependencies", async () => {
    const project = join(tempRoot, "project");
    mkdirSync(project);
    writeConfig(project);
    const server = serveDirectory(fixtureOut);
    try {
      const result = await runAsync(["add", "alpha", "--registry", `http://127.0.0.1:${server.port}`], project);
      expect(result.exitCode).toBe(0);
      expect(result.stdout).toContain("Installing alpha (base -> alpha)");
      expect(result.stdout).toContain("dep.base:base");
      expect(result.stdout).toContain("dep.alpha:alpha");
      expect(readFileSync(join(project, "src/commonMain/kotlin/ui/components/alpha/KuiAlpha.kt"), "utf8")).toBe(
        readFileSync(join(fixtureSource, "alpha/files/KuiAlpha.kt"), "utf8"),
      );
      expect(existsSync(join(project, "src/commonMain/kotlin/ui/components/base/KuiBase.kt"))).toBe(true);
    } finally {
      server.stop(true);
    }
  });

  test("adds multiple items deduplicated in dependency order", async () => {
    const project = join(tempRoot, "project-multi");
    mkdirSync(project);
    writeConfig(project);
    const server = serveDirectory(fixtureOut);
    try {
      const result = await runAsync(["add", "beta", "alpha", "--registry", `http://127.0.0.1:${server.port}`], project);
      expect(result.exitCode).toBe(0);
      expect(result.stdout).toContain("Installing beta, alpha (base -> alpha -> beta)");
      expect(result.stdout).toContain("3 written, 0 identical, 0 conflict(s)");
      const again = await runAsync(["add", "alpha", "beta", "--registry", `http://127.0.0.1:${server.port}`], project);
      expect(again.exitCode).toBe(0);
      expect(again.stdout).toContain("0 written, 3 identical, 0 conflict(s)");
    } finally {
      server.stop(true);
    }
  });

  test("conflicts are left untouched and dry-run writes nothing", async () => {
    const project = join(tempRoot, "project-conflict");
    mkdirSync(project);
    writeConfig(project);
    const server = serveDirectory(fixtureOut);
    const url = `http://127.0.0.1:${server.port}`;
    try {
      const dry = await runAsync(["add", "alpha", "--registry", url, "--dry-run"], project);
      expect(dry.exitCode).toBe(0);
      expect(dry.stdout).toContain("would write");
      expect(existsSync(join(project, "src"))).toBe(false);

      expect((await runAsync(["add", "alpha", "--registry", url], project)).exitCode).toBe(0);
      const target = join(project, "src/commonMain/kotlin/ui/components/alpha/KuiAlpha.kt");
      const edited = `${readFileSync(target, "utf8")}\n// edited`;
      writeFileSync(target, edited);
      const conflict = await runAsync(["add", "alpha", "--registry", url], project);
      expect(conflict.exitCode).not.toBe(0);
      expect(conflict.stdout).toContain("conflict");
      expect(conflict.stderr).toContain("not overwritten");
      expect(readFileSync(target, "utf8")).toBe(edited);

      const dryConflict = await runAsync(["add", "alpha", "--registry", url, "--dry-run"], project);
      expect(dryConflict.exitCode).not.toBe(0);
      expect(dryConflict.stdout).toContain("conflict");
    } finally {
      server.stop(true);
    }
  });

  test("reports 404, offline, and invalid JSON clearly", async () => {
    const project = join(tempRoot, "project-errors");
    mkdirSync(project);
    writeConfig(project);
    const server = Bun.serve({
      port: 0,
      hostname: "127.0.0.1",
      fetch(request) {
        const path = new URL(request.url).pathname;
        if (path === "/bad/index.json" || path === "/bad/alpha.json") {
          return new Response("{not json", { status: 200 });
        }
        return new Response("missing", { status: 404 });
      },
    });
    const url = `http://127.0.0.1:${server.port}`;
    try {
      const notFound = await runAsync(["add", "alpha", "--registry", `${url}/missing`], project);
      expect(notFound.exitCode).not.toBe(0);
      expect(notFound.stderr).toContain("404");

      const invalid = await runAsync(["add", "alpha", "--registry", `${url}/bad`], project);
      expect(invalid.exitCode).not.toBe(0);
      expect(invalid.stderr).toContain("Invalid JSON");
    } finally {
      server.stop(true);
    }

    const offline = await runAsync(["add", "alpha", "--registry", `http://127.0.0.1:${server.port}`], project);
    expect(offline.exitCode).not.toBe(0);
    expect(offline.stderr).toMatch(/offline|connection failed|Could not reach/i);
  });

  test("KUI_REGISTRY and kui.json registry fall back behind --registry", async () => {
    const project = join(tempRoot, "project-priority");
    mkdirSync(project);
    const server = serveDirectory(fixtureOut);
    const url = `http://127.0.0.1:${server.port}`;
    try {
      writeConfig(project, { registry: `${url}/nope` });
      const viaEnv = await runAsyncWithEnv(["list"], project, { KUI_REGISTRY: url });
      expect(viaEnv.exitCode).toBe(0);
      expect(viaEnv.stdout).toContain("Registry: " + url);

      const viaConfigResult = await runAsync(["list"], project);
      expect(viaConfigResult.exitCode).not.toBe(0);

      writeConfig(project, { registry: url });
      const viaConfig = await runAsync(["list"], project);
      expect(viaConfig.exitCode).toBe(0);
      expect(viaConfig.stdout).toContain("Registry: " + url);

      const viaFlag = await runAsync(["list", "--registry", url], project);
      expect(viaFlag.exitCode).toBe(0);
    } finally {
      server.stop(true);
    }
  });
});

describe("path safety", () => {
  test("rejects ../ and absolute target escapes", async () => {
    const artifacts = join(tempRoot, "unsafe-artifacts");
    mkdirSync(artifacts, { recursive: true });
    const item = (name: string, target: string) => ({
      name,
      title: name,
      description: name,
      type: "registry:ui",
      dependencies: [],
      registryDependencies: [],
      files: [{ path: `${name}.kt`, target, content: "evil" }],
    });
    writeFileSync(
      join(artifacts, "index.json"),
      JSON.stringify({
        schemaVersion: 1,
        name: "unsafe",
        version: "1",
        items: [item("dotdot", "ui/components/../../evil.kt"), item("absolute", "/tmp/evil.kt")],
      }),
    );
    writeFileSync(join(artifacts, "dotdot.json"), JSON.stringify(item("dotdot", "ui/components/../../evil.kt")));
    writeFileSync(join(artifacts, "absolute.json"), JSON.stringify(item("absolute", "/tmp/evil.kt")));

    for (const name of ["dotdot", "absolute"]) {
      const project = join(tempRoot, `project-${name}`);
      mkdirSync(project);
      writeConfig(project);
      const result = await runAsync(["add", name, "--registry", artifacts], project);
      expect(result.exitCode).not.toBe(0);
      expect(result.stderr).toMatch(/unsafe|escapes/i);
      expect(existsSync(join(project, "evil.kt"))).toBe(false);
      expect(existsSync(join(tempRoot, "evil.kt"))).toBe(false);
      expect(existsSync(join(project, "src"))).toBe(false);
    }
  });
});

describe("node bundle smoke", () => {
  test("built Node artifact runs help, init and remote add", async () => {
    const bundle = join(tempRoot, "bundle/index.js");
    mkdirSync(join(tempRoot, "bundle"));
    const build = Bun.spawnSync(
      ["bun", "build", cliPath, "--target=node", `--outfile=${bundle}`],
      { stdout: "pipe", stderr: "pipe" },
    );
    expect(build.exitCode).toBe(0);
    expect(readFileSync(bundle, "utf8").startsWith("#!/usr/bin/env node")).toBe(true);

    const server = serveDirectory(fixtureOut);
    try {
      const help = await runAsync(["--help"], tempRoot, "node", bundle);
      expect(help.exitCode).toBe(0);
      expect(help.stdout).toContain("Kui CLI");

      const project = join(tempRoot, "node-project");
      mkdirSync(project);
      const init = await runAsync(["init", "--registry", `http://127.0.0.1:${server.port}`], project, "node", bundle);
      expect(init.exitCode).toBe(0);
      expect(JSON.parse(readFileSync(join(project, "kui.json"), "utf8")).registry).toBe(
        `http://127.0.0.1:${server.port}`,
      );

      const add = await runAsync(["add", "alpha"], project, "node", bundle);
      expect(add.exitCode).toBe(0);
      expect(add.stdout).toContain("Installing alpha (base -> alpha)");
      expect(existsSync(join(project, "composeApp/src/commonMain/kotlin/ui/components/alpha/KuiAlpha.kt"))).toBe(true);
    } finally {
      server.stop(true);
    }
  });
});

test("the examples of two components can be used in one place", () => {
  const owners = new Map<string, string>();
  for (const component of readdirSync(join(repoRegistry, "components"))) {
    const item = JSON.parse(readFileSync(join(repoRegistry, "components", component, "item.json"), "utf8"));
    for (const [, name] of (item.example ?? []).join("\n").matchAll(/^va[lr] (\w+)/gm)) {
      expect(`${component}: ${name}`).toBe(`${owners.get(name) ?? component}: ${name}`);
      owners.set(name, component);
    }
  }
  expect(owners.size).toBeGreaterThan(5);
});
