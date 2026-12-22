import { describe, expect, test } from "bun:test";
import { versionsFor } from "../../compat/versions";

describe("Compose versions to run for a pull request", () => {
  const versions = ["1.8.0", "1.9.0", "1.10.0", "1.11.0"];
  const items = [
    { name: "theme", minCompose: "1.8.0", registryDependencies: [] },
    { name: "button", minCompose: "1.8.0", registryDependencies: ["theme"] },
    { name: "overlay", minCompose: "1.9.0", registryDependencies: ["theme"] },
    { name: "alert-dialog", minCompose: "1.10.0", registryDependencies: ["overlay", "button"] },
  ];
  const run = (...files: string[]) => versionsFor(files, versions, items);
  const tests = "core/ui/src/commonTest/kotlin/dev/kui";

  test("the oldest one, and what each changed component promises", () => {
    expect(run("docs/cli.md")).toEqual(["1.8.0"]);
    expect(run("registry/components/alert-dialog/item.json")).toEqual(["1.8.0", "1.10.0"]);
    expect(run(`${tests}/components/alertdialog/KuiAlertDialogTest.kt`)).toEqual(["1.8.0", "1.10.0"]);
  });

  test("also for what builds on a changed component", () => {
    expect(run("core/ui/src/commonMain/kotlin/dev/kui/components/overlay/KuiAnchor.kt")).toEqual(["1.8.0", "1.9.0", "1.10.0"]);
    expect(run("registry/components/button/files/KuiButton.kt")).toEqual(["1.8.0", "1.10.0"]);
    expect(run("registry/theme/files/KuiTheme.kt")).toEqual(["1.8.0", "1.9.0", "1.10.0"]);
  });

  test("for every component when the tests or this build change", () => {
    for (const file of [`${tests}/TestPlatform.kt`, "core/ui/src/jvmTest/kotlin/dev/kui/TestPlatform.jvm.kt", "tooling/compat/build.gradle.kts"]) {
      expect(run(file)).toEqual(["1.8.0", "1.9.0", "1.10.0"]);
    }
  });

  test("every version while a changed component does not say what it needs", () => {
    const fresh = [...items, { name: "tooltip", registryDependencies: ["overlay"] }];
    expect(versionsFor(["registry/components/tooltip/item.json"], versions, fresh)).toEqual(["1.8.0", "1.9.0", "1.10.0"]);
    expect(versionsFor(["registry/components/button/item.json"], versions, fresh)).toEqual(["1.8.0", "1.10.0"]);
  });
});
