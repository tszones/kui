import { expect, test } from "bun:test";
import { testsFor } from "../../device-tests";

const main = "core/ui/src/commonMain/kotlin/dev/kui";
const common = "core/ui/src/commonTest/kotlin/dev/kui";
const tests = ["components/KuiHoverTest.kt", "components/alertdialog/KuiAlertDialogTest.kt", "components/button/KuiButtonTest.kt", "components/tabs/KuiTabsTest.kt", "theme/KuiThemeTest.kt"];
const items = [
  { name: "button", registryDependencies: ["theme"] },
  { name: "alert-dialog", registryDependencies: ["modal", "button"] },
  { name: "roving-focus", registryDependencies: [] },
  { name: "tabs", registryDependencies: ["roving-focus"] },
];
const run = (...files: string[]) => testsFor(files, tests, items);

test("the tests of the changed components on an emulator", () => {
  expect(run(`${main}/components/button/KuiButton.kt`, "examples/src/commonMain/kotlin/dev/kui/examples/Tabs.kt")).toEqual(["dev.kui.components.button.KuiButtonTest"]);
  expect(run(`${main}/components/alertdialog/KuiAlertDialog.kt`)).toEqual(["dev.kui.components.alertdialog.KuiAlertDialogTest"]);
});

test("a changed test, but not one that was removed", () => {
  expect(run(`${common}/components/KuiHoverTest.kt`, `${common}/theme/KuiThemeTest.kt`)).toEqual(["dev.kui.components.KuiHoverTest", "dev.kui.theme.KuiThemeTest"]);
  expect(run(`${common}/components/KuiOldTest.kt`)).toEqual([]);
});

test("what uses a helper without tests of its own", () => {
  expect(run(`${main}/components/rovingfocus/KuiRovingFocus.kt`)).toEqual(["dev.kui.components.tabs.KuiTabsTest"]);
});

test("everything for shared code and the build", () => {
  for (const file of [`${main}/theme/KuiTheme.kt`, `${main}/components/overlay/KuiAnchored.kt`, `${main}/components/modal/KuiModalLayer.kt`, `${common}/TestPlatform.kt`, "core/ui/src/androidDeviceTest/kotlin/dev/kui/TestPlatform.android.kt", "core/ui/src/androidMain/AndroidManifest.xml", "core/ui/build.gradle.kts", "gradle/libs.versions.toml"]) {
    expect(run(file)).toBe("all");
  }
});

test("nothing for the site, the CLI, and other platforms", () => {
  expect(run("apps/docs/content/docs/cli.mdx", "core/ui/README.md", "tooling/cli/src/index.ts", "apps/android/build.gradle.kts", "core/ui/src/iosTest/kotlin/dev/kui/TestPlatform.ios.kt")).toEqual([]);
});
