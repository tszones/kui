#!/usr/bin/env bun

import { existsSync, mkdirSync, readFileSync, writeFileSync } from "node:fs";
import { dirname, resolve } from "node:path";
import { fileURLToPath } from "node:url";

type RegistryFile = {
  path: string;
  target: string;
};

type RegistryItem = {
  name: string;
  files: RegistryFile[];
};

type Registry = {
  items: RegistryItem[];
};

const repoRoot = resolve(dirname(fileURLToPath(import.meta.url)), "..");
const registryRoot = resolve(repoRoot, "registry");
const registry = JSON.parse(
  readFileSync(resolve(registryRoot, "registry.json"), "utf8"),
) as Registry;

const checkOnly = process.argv.includes("--check");
const sourceRoot = resolve(repoRoot, "core/ui/src/commonMain/kotlin/dev/kui");
let changed = 0;
let mismatched = 0;

for (const item of registry.items) {
  for (const file of item.files) {
    if (!file.target.startsWith("ui/")) {
      console.error(`Unsupported target (expected ui/ prefix): ${file.target}`);
      mismatched += 1;
      continue;
    }
    const sourcePath = resolve(sourceRoot, file.target.slice("ui/".length));
    const registryPath = resolve(registryRoot, file.path);

    if (!existsSync(sourcePath)) {
      console.error(`Missing source: ${sourcePath}`);
      mismatched += 1;
      continue;
    }
    if (checkOnly && !existsSync(registryPath)) {
      console.error(`Missing registry file: ${registryPath}`);
      mismatched += 1;
      continue;
    }

    const source = readFileSync(sourcePath, "utf8");
    const copy = existsSync(registryPath) ? readFileSync(registryPath, "utf8") : undefined;
    if (source === copy) continue;

    if (checkOnly) {
      console.error(`Out of sync: ${file.path} differs from ${sourcePath}`);
      mismatched += 1;
    } else {
      mkdirSync(dirname(registryPath), { recursive: true });
      writeFileSync(registryPath, source);
      console.log(`Synced: ${file.path}`);
      changed += 1;
    }
  }
}

if (mismatched > 0) {
  console.error(`Registry check failed: ${mismatched} mismatch(es).`);
  process.exitCode = 1;
} else if (checkOnly) {
  console.log("Registry matches core/ui.");
} else {
  console.log(`Registry sync complete: ${changed} file(s) updated.`);
}
