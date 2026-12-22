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

  test("the one that the changed component promises", () => {
    expect(run("registry/components/alert-dialog/item.json")).toEqual(["1.10.0"]);
    expect(run(`${tests}/components/alertdialog/KuiAlertDialogTest.kt`)).toEqual(["1.10.0"]);
    expect(run("registry/theme/files/KuiTheme.kt")).toEqual(["1.8.0"]);
  });

  test("the oldest of several", () => {
    expect(run("registry/components/alert-dialog/item.json", "core/ui/src/commonMain/kotlin/dev/kui/components/overlay/KuiAnchor.kt")).toEqual(["1.9.0"]);
  });

  test("for a screen, which can use single icons", () => {
    const login = { name: "login-01", minCompose: "1.9.0", registryDependencies: ["button", "icon/eye"] };
    expect(versionsFor(["registry/screens/login-01/files/LoginState.kt"], versions, [...items, login])).toEqual(["1.9.0"]);
  });

  test("the oldest of all when the tests or this build change", () => {
    for (const file of [`${tests}/TestPlatform.kt`, "core/ui/src/jvmTest/kotlin/dev/kui/TestPlatform.jvm.kt", "tooling/compat/build.gradle.kts"]) {
      expect(run(file)).toEqual(["1.8.0"]);
    }
  });

  test("none for other files, and for a component that needs the newest version", () => {
    expect(run("docs/cli.md", "core/ui/README.md")).toEqual([]);
    const fresh = [...items, { name: "tooltip", minCompose: "1.11.0", registryDependencies: ["overlay"] }];
    expect(versionsFor(["registry/components/tooltip/item.json"], versions, fresh)).toEqual([]);
  });

  test("the oldest one while a changed component does not say what it needs", () => {
    const fresh = [...items, { name: "tooltip", registryDependencies: ["overlay"] }];
    expect(versionsFor(["registry/components/tooltip/item.json"], versions, fresh)).toEqual(["1.8.0"]);
  });
});
