import { expect, test } from "bun:test";
import { execFileSync } from "node:child_process";
import { existsSync, mkdtempSync, readFileSync, rmSync, statSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { buildAndroidStarter } from "../../android-starter/build";
import { checkContrast, packValues, readTheme, themeName } from "../src/theme";
import { readCss } from "../src/theme-css";
import { kui, repoRoot } from "./helpers";

test("the Android download opens login-01 and accepts shadcn colors in place", async () => {
  const dir = mkdtempSync(join(tmpdir(), "kui-starter-test-"));
  try {
    const registry = join(dir, "registry");
    execFileSync(process.execPath, [join(repoRoot, "tooling/build-registry.ts"), "--out", registry]);
    const archive = join(dir, "android.tgz");
    buildAndroidStarter(archive, registry);
    execFileSync("tar", ["-xzkf", "-"], { cwd: dir, input: readFileSync(archive) });
    const app = join(dir, "my-app");
    const read = (path: string) => readFileSync(join(app, path), "utf8");
    expect(read("settings.gradle.kts")).toContain(":composeApp");
    expect(existsSync(join(app, "gradle/wrapper/gradle-wrapper.jar"))).toBe(true);
    if (process.platform !== "win32") expect(statSync(join(app, "gradlew")).mode & 0o100).toBeTruthy();
    for (const path of ["local.properties", ".github", ".gradle"]) expect(existsSync(join(app, path))).toBe(false);
    const config = JSON.parse(read("kui.json"));
    expect(config.registry).toBeUndefined();
    const source = (file: string) => read(join(config.sourceDir, file));
    expect(source("App.kt")).toContain("LoginScreen(state");
    expect(source("ui/screens/login01/LoginScreen.kt")).toContain("fun LoginScreen(");
    const diff = await kui(["diff", "--json", "--registry", registry], app);
    expect(diff.exitCode).toBe(0);
    const items = JSON.parse(diff.stdout).items;
    expect(items.map((item: { name: string }) => item.name)).toContain("login-01");
    for (const item of items) expect(item.status).toBe("same");

    const defaults = "ui/theme/KuiThemeDefaults.kt";
    const guide = readFileSync(join(repoRoot, "apps/docs/content/docs/shadcn-for-compose.mdx"), "utf8");
    const home = readFileSync(join(repoRoot, "apps/docs/src/routes/index.tsx"), "utf8");
    const download = "curl -fsSL https://kui.tszones.com/android.tgz | tar -xzkf -";
    expect(home, "Use the same empty-folder command on the home page and in shadcn-for-compose.mdx").toContain(download);
    const commands = guide.split("```bash").slice(1).map((block) => block.split("```")[0]!.trim().replaceAll("\r\n", "\n"));
    const appId = read("composeApp/build.gradle.kts").match(/applicationId\s*=\s*"([\w.]+)"/)![1];
    const activity = read("composeApp/src/androidMain/AndroidManifest.xml").match(/<activity\b[^>]*android:name="([.\w]+)"/)![1];
    expect(read(`composeApp/src/androidMain/kotlin/${appId.replaceAll(".", "/")}/MainActivity.kt`)).toContain("App()");
    expect(commands, "Update the starter commands in shadcn-for-compose.mdx to match the download").toEqual(expect.arrayContaining([
      download,
      [
        "./gradlew :composeApp:assembleDebug",
        "adb -e install -r composeApp/build/outputs/apk/debug/composeApp-debug.apk",
        `adb -e shell am start -n ${appId}/${activity}`,
      ].join("\n"),
    ]));
    expect(guide).toContain("npx kui-kt@latest add theme");
    const css = guide.split("```css")[1]!.split("```")[0]!;
    const { values } = readCss(css, readTheme(source(defaults)));
    const name = themeName({ base: "neutral", packed: packValues(values) });
    const result = await kui(["add", "theme", "--theme", name, "--registry", registry], app);
    expect(result.exitCode).toBe(0);
    expect(checkContrast(readTheme(source(defaults))).filter(({ passes }) => !passes)).toEqual([]);
    expect(source(defaults)).toContain("0xFF6D28D9");
    expect(source(defaults)).toContain("0xFFC4B5FD");
  } finally {
    rmSync(dir, { recursive: true, force: true });
  }
}, 30_000);
