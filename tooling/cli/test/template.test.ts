import { describe, expect, test } from "bun:test";
import { join } from "node:path";
import { candidateModules, placeInModule } from "../src/detect";
import { readGradleProject } from "../src/gradle";
import { kui, repoRoot } from "./helpers";

/** The starting project that `templates/kmp-app` holds, checked as a user's project would be. */
const template = join(repoRoot, "templates/kmp-app");

type DiffResult = {
  items: { name: string; status: string; files: { path: string; status: string }[] }[];
};

describe("the KMP template", () => {
  test("its Kui components are the ones the registry has now", async () => {
    const { exitCode, stdout, stderr } = await kui(["diff", "--json"], template);
    expect(stderr).toBe("");
    expect(exitCode).toBe(0);
    const result = JSON.parse(stdout) as DiffResult;
    expect(result.items.map(({ name }) => name)).toEqual(["button", "spinner", "text", "theme"]);
    for (const item of result.items) {
      expect([item.name, item.status]).toEqual([item.name, "same"]);
      for (const file of item.files) expect([file.path, file.status]).toEqual([file.path, "same"]);
    }
  });

  test("adding components finds the module and the package, with nothing left to set up", async () => {
    const { exitCode, stdout, stderr } = await kui(["add", "theme", "button", "text", "--dry-run"], template);
    expect(stderr).toBe("");
    expect(exitCode).toBe(0);
    expect(stdout).toContain("Package: dev.kui.components -> dev.kui.starter.ui.components");
    expect(stdout).toMatch(/Dry run complete: 0 to write, \d+ identical, 0 conflict\(s\)\./);
    // The Gradle files of the template already have every dependency Kui asks for.
    expect(stdout).not.toContain("Change these first");
    expect(stdout).not.toContain("Add at the end of");
  });

  test("kui.json names the place the CLI finds by itself", () => {
    const project = readGradleProject(template);
    expect(project).not.toBeNull();
    const modules = candidateModules(project!, template);
    expect(modules.map(({ path }) => path)).toEqual([":composeApp"]);
    const place = placeInModule(project!, template, modules[0]!, { componentsDir: "ui/components" });
    expect(place.sourceDir).toBe("composeApp/src/commonMain/kotlin/dev/kui/starter");
    expect(place.package).toBe("dev.kui.starter");
  });
});
