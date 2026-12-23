#!/usr/bin/env bun
// Packs the CLI, installs the tarball with npm like a user would, and runs `kui init` and `kui add` with Node.

import { existsSync, mkdirSync, mkdtempSync, readFileSync, readdirSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { dirname, join, resolve } from "node:path";
import { fileURLToPath } from "node:url";
import { openRegistry, resolveInstallOrder } from "./cli/src/registry";

const repoRoot = resolve(dirname(fileURLToPath(import.meta.url)), "..");
const windows = process.platform === "win32";
const temp = mkdtempSync(join(tmpdir(), "kui package ")); // The space is deliberate.

function run(command: string[], cwd: string, expected = 0): string {
  // npm and npx are .cmd files on Windows, which only a shell can start.
  const shell = windows ? ["cmd.exe", "/d", "/c", ...command] : command;
  const result = Bun.spawnSync(shell, { cwd, stdout: "pipe", stderr: "pipe" });
  const output = `${result.stdout}${result.stderr}`;
  console.log(`$ ${command.join(" ")}\n${output.trimEnd()}\n`);
  if (result.exitCode !== expected) throw new Error(`${command.join(" ")} exited with ${result.exitCode}, expected ${expected}`);
  return output;
}

function check(condition: boolean, message: string): void {
  if (!condition) throw new Error(message);
}

try {
  run(["npm", "pack", "--pack-destination", temp], join(repoRoot, "tooling/cli"));
  const tarball = readdirSync(temp).find((name) => name.endsWith(".tgz"));
  check(tarball !== undefined, "npm pack made no tarball");

  const project = join(temp, "my app");
  mkdirSync(project);
  writeFileSync(join(project, "package.json"), '{ "private": true }\n');
  run(["npm", "install", "--no-audit", "--no-fund", join(temp, tarball!)], project);

  // The built registry is what users get, with the icons that a screen depends on.
  run(["bun", "run", "registry:build"], repoRoot);
  const registry = join(repoRoot, "dist/registry");
  const source = await openRegistry(registry, false);
  const names = source.index.items.map(({ name }) => name);
  const items = await resolveInstallOrder(source, names);
  // From the directory of the project.
  const files = items.flatMap(({ sourceSet, files }) =>
    files.map(({ target }) => `composeApp/src/${sourceSet === "desktop" ? "jvmMain" : "commonMain"}/kotlin/${target}`),
  );
  // An absolute path with this system's separators, saved in kui.json by `init`.
  run(["npx", "--no-install", "kui", "init", "--package", "com.example.app", "--registry", registry], project);
  const added = run(["npx", "--no-install", "kui", "add", ...names], project);
  check(added.includes(`${files.length} written`), `expected ${files.length} written files`);

  for (const file of files) {
    const path = join(project, file);
    check(existsSync(path), `${file} was not installed`);
    const content = readFileSync(path, "utf8");
    check(!content.includes("dev.kui"), `${file} still mentions dev.kui`);
    check(!content.includes("\r"), `${file} has CRLF line endings`);
  }
  const leftovers = (readdirSync(join(project, "composeApp"), { recursive: true }) as string[]).filter((name) => name.endsWith(".tmp"));
  check(leftovers.length === 0, `temporary files remain: ${leftovers.join(", ")}`);
  check(run(["npx", "--no-install", "kui", "add", ...names], project).includes("0 written"), "a second add wrote files");

  // Git for Windows checks text files out with CRLF by default. That is not an edit.
  for (const file of files) {
    const path = join(project, file);
    writeFileSync(path, readFileSync(path, "utf8").replaceAll("\n", "\r\n"));
  }
  check(run(["npx", "--no-install", "kui", "add", ...names], project).includes("0 conflict"), "CRLF was reported as a conflict");

  writeFileSync(join(project, files[0]!), "// mine\n");
  run(["npx", "--no-install", "kui", "add", ...names], project, 1);
  check(readFileSync(join(project, files[0]!), "utf8") === "// mine\n", "an edited file was overwritten");
  console.log(`Package check passed on ${process.platform}: ${names.length} items, ${files.length} files.`);
} finally {
  rmSync(temp, { recursive: true, force: true, maxRetries: 5, retryDelay: 200 });
}
