#!/usr/bin/env bun

import { readFileSync } from "node:fs";
import { dirname, resolve } from "node:path";
import { fileURLToPath } from "node:url";

type RegistryFile = {
  path: string;
  target: string;
};

type RegistryItem = {
  name: string;
  title: string;
  description: string;
  type: string;
  dependencies: string[];
  registryDependencies: string[];
  files: RegistryFile[];
};

type Registry = {
  name: string;
  version: string;
  items: RegistryItem[];
};

const repoRoot = resolve(dirname(fileURLToPath(import.meta.url)), "../../..");
const registry = JSON.parse(
  readFileSync(resolve(repoRoot, "registry/registry.json"), "utf8"),
) as Registry;

const [command = "help", ...rest] = process.argv.slice(2);

switch (command) {
  case "init":
    printInit();
    break;
  case "add":
    printAdd(rest[0]);
    break;
  case "list":
    printList();
    break;
  case "help":
  case "--help":
  case "-h":
    printHelp();
    break;
  default:
    console.error(`Unknown command: ${command}`);
    printHelp();
    process.exitCode = 1;
}

function printHelp(): void {
  console.log(`Kotlin UI CLI (v0.1 scaffold)

Usage:
  kui init
  kui add <item>
  kui list
  kui help

Reads registry/registry.json and prints the planned source install.
Does not copy files, write config, or modify a target project.
Not published to npm.
`);
}

function printInit(): void {
  console.log(`Planned: kui init

Would write a local kui.json like:

  style: neutral
  platform: multiplatform
  sourceDir: composeApp/src/commonMain/kotlin
  componentsDir: ui/components
  themeDir: ui/theme

Would then check for Compose runtime, foundation, and ui.
This scaffold does not write that file.
`);
}

function printList(): void {
  console.log(`${registry.name} ${registry.version}`);
  for (const item of registry.items) {
    console.log(`${item.name}\t${item.type}\t${item.title}`);
  }
}

function printAdd(name: string | undefined): void {
  if (!name) {
    console.error("Usage: kui add <item>");
    console.error(`Known items: ${registry.items.map((item) => item.name).join(", ")}`);
    process.exitCode = 1;
    return;
  }

  const item = registry.items.find((entry) => entry.name === name);
  if (!item) {
    console.error(`No registry item named "${name}".`);
    console.error(`Known items: ${registry.items.map((entry) => entry.name).join(", ")}`);
    process.exitCode = 1;
    return;
  }

  console.log(`Planned: kui add ${item.name}`);
  console.log(item.description);
  console.log(`type: ${item.type}`);
  console.log(
    `registryDependencies: ${item.registryDependencies.length ? item.registryDependencies.join(", ") : "(none)"}`,
  );
  console.log("gradle dependencies:");
  for (const dependency of item.dependencies) {
    console.log(`  ${dependency}`);
  }
  console.log("files:");
  for (const file of item.files) {
    console.log(`  ${file.path} -> ${file.target}`);
  }
  console.log("This scaffold does not copy those files.");
}
