import { expect, test } from "bun:test";
import { check, type Sources } from "./rules";

const src = "core/ui/src/commonMain/kotlin/dev/kui";
const button = `${src}/components/button/Button.kt`;
const spinner = `${src}/components/spinner/Spinner.kt`;
const manifest = "registry/components/button/item.json";
const gradle = "core/ui/build.gradle.kts";
const module = "org.jetbrains.compose.ui:ui";
function item(name: string, registryDependencies: string[] = [], dependencies = [module]) {
  return JSON.stringify({ name, registryDependencies, dependencies, files: [
    { target: `ui/components/${name}/${name[0].toUpperCase()}${name.slice(1)}.kt` },
  ] });
}
const project: Sources = new Map([
  [manifest, item("button", ["spinner"])],
  ["registry/components/spinner/item.json", item("spinner")],
  [button, "import dev.kui.components.spinner.Spinner\nimport androidx.compose.ui.graphics.Color"],
  [spinner, "package dev.kui.components.spinner"],
]);
const change = (path: string, source: string) => check(project, new Map(project).set(path, source));

test("common code keeps platform APIs in platform implementations", () => {
  for (const name of ["android.os.Build", "java.io.File", "platform.UIKit.UIView", "androidx.compose.ui.platform.LocalContext"]) {
    expect(change(button, `import ${name} as Platform`)[0]?.message).toContain("platform specific");
  }
  expect(change(button, "val file = java.io.File(path)")[0]?.message).toContain("java.io.File");
  expect(change(button, "expect class Clock")).toEqual([]);
  expect(change("apps/mobile/src/androidMain/kotlin/Clock.kt", "actual class Clock { val sdk = android.os.Build.VERSION.SDK_INT }")).toEqual([]);
});

test("Material stays in hosts, private imports stay out of copied source", () => {
  const material = "import androidx.compose.material3.Button as HostButton";
  expect(change(button, material)[0]?.message).toContain("Material");
  expect(change(button, "androidx.compose.material.Button {}")[0]?.message).toContain("Material");
  expect(change(button, "import dev.kui.showcase.Secret")[0]?.message).toContain("private API");
  expect(change(button, "import com.example.internal.Runtime")[0]?.message).toContain("host");
  expect(change("examples/src/commonMain/kotlin/Host.kt", material)).toEqual([]);
});

test("check components, leaving palette definitions, caller colors, comments and text alone", () => {
  const brand = "Color(0xFF_123456)";
  expect(change(button, `val fill =\n  ${brand}`)[0]).toMatchObject({ path: button, line: 2, level: "error" });
  expect(change(button, `import androidx.compose.ui.graphics.Color as Tint\nval fill = Tint(0xFF123456)`)[0]?.message).toContain("LocalKuiColors");
  expect(change(button, "Modifier.background(Color.Red)")[0]?.message).toContain("LocalKuiColors");
  const palette = `${src}/theme/Palette.kt`;
  const files = new Map(project).set("registry/theme/item.json", JSON.stringify({ name: "theme", files: [{ target: "ui/theme/Palette.kt" }] }));
  expect(check(files, new Map(files).set(palette, `val fill = ${brand}`))).toEqual([]);
  expect(change(button, `
    /** /* nested */ import android.view.View */
    // androidx.compose.material.Button
    val raw = """${brand}\njava.awt.Frame"""
    val label = "Color.Red"
    fun Chip(tint: Color = LocalKuiColors.current.primary) {
      Modifier.background(tint).semantics { contentDescription = label }
      drawRect(Color.Transparent)
    }
  `)).toEqual([]);
});

test("unchanged debt can move, but another occurrence or a different color fails", () => {
  const old = new Map(project).set(button, "val fill = Color.Red");
  expect(check(old, new Map(old).set(button, "\nval fill = Color.Red"))).toEqual([]);
  expect(check(old, new Map(old).set(button, "val fill = Color.Blue"))).toHaveLength(1);
  expect(check(old, new Map(old).set(button, "val fill = Color.Red\nval copy = Color.Red"))).toHaveLength(1);
});

test("manifest changes cannot drop an installed file, imported item or required Compose module", () => {
  expect(change(manifest, item("button"))[0]?.message).toContain("Add spinner");
  expect(change(manifest, item("button", ["spinner"], []))[0]?.message).toContain(module);
  expect(change(manifest, item("button", ["spinner"], [module, "private:runtime"]))[0]?.message).toContain("private:runtime");
  const missing = new Map(project);
  missing.delete(manifest);
  expect(check(project, missing)[0]?.message).toContain("registry:sync");
  expect(change(`${src}/components/button/Helper.kt`, "fun helper() {}")[0]?.message).toContain("item.json");
  const indirect = new Map(project).set(manifest, item("button", ["loading"])).set("registry/components/loading/item.json", item("loading", ["spinner"]));
  expect(check(new Map(), indirect)).toEqual([]);
});

test("only the core production dependencies are restricted, including changes behind a catalog alias", () => {
  const build = "commonMain.dependencies { implementation(libs.compose.ui) }\ncommonTest.dependencies { implementation(libs.test) }";
  const catalog = "gradle/libs.versions.toml";
  const files = new Map([[gradle, build], [catalog, `[libraries]\ncompose-ui = { module = "${module}" }`]]);
  expect(check(new Map(), files)).toEqual([]);
  expect(check(files, new Map(files).set(catalog, '[libraries]\ncompose-ui = { module = "private:runtime" }'))[0]?.message).toContain("private:runtime");
  expect(change(gradle, 'commonMain.dependencies { api("androidx.compose.material3:material3:1.0") }')[0]?.message).toContain("material3");
});

test("size and lifecycle effects are review prompts only", () => {
  const source = "// line\n".repeat(500) + "LaunchedEffect(key) {}\nDisposableEffect(key) { onDispose {} }";
  const issues = change(button, source);
  expect(issues.map((issue) => issue.level)).toEqual(["review", "review", "review"]);
  const previous = new Map(project).set(button, source);
  expect(check(previous, new Map(previous).set(button, source + "\n"))).toEqual([]);
  expect(check(previous, new Map(previous).set(button, source.slice(8)))).toEqual([]);
});
