import { execFileSync } from "node:child_process";
import { chmodSync, copyFileSync, mkdirSync, mkdtempSync, rmSync } from "node:fs";
import { tmpdir } from "node:os";
import { dirname, join, resolve } from "node:path";

const root = resolve(import.meta.dir, "../..");
const template = join(root, "templates/kmp-app");
const sources = "composeApp/src/commonMain/kotlin/dev/kui/starter";

/** Build a self-contained download using the same project and CLI as the rest of the site. */
export function buildAndroidStarter(archive: string, registry: string) {
  const stage = mkdtempSync(join(tmpdir(), "kui-android-"));
  const app = join(stage, "my-app");
  function copy(from: string, to: string) {
    const file = join(app, to);
    mkdirSync(dirname(file), { recursive: true });
    copyFileSync(from, file);
  }
  try {
    // Only project inputs. Never ship local.properties, build outputs, or release automation.
    for (const file of [
      ".gitignore", "kui.json", "build.gradle.kts", "settings.gradle.kts", "gradle.properties",
      "gradlew", "gradlew.bat", "gradle/libs.versions.toml", "gradle/wrapper/gradle-wrapper.jar",
      "gradle/wrapper/gradle-wrapper.properties", "composeApp/build.gradle.kts",
      "composeApp/src/androidMain/AndroidManifest.xml", "composeApp/src/androidMain/res/values/strings.xml",
      "composeApp/src/androidMain/kotlin/dev/kui/starter/MainActivity.kt",
      "composeApp/src/desktopMain/kotlin/dev/kui/starter/Main.kt",
    ]) copy(join(template, file), file);
    chmodSync(join(app, "gradlew"), 0o755);
    copy(join(root, "LICENSE"), "LICENSE");
    copy(join(root, "tooling/icons/LICENSE"), "LICENSE-lucide");
    copy(join(import.meta.dir, "App.kt"), `${sources}/App.kt`);
    const cli = join(root, "tooling/cli/src/index.ts");
    execFileSync(process.execPath, [cli, "add", "login-01", "--registry", resolve(registry)], { cwd: app });
    execFileSync("tar", ["-czf", resolve(archive), "-C", stage, "my-app"]);
  } finally {
    rmSync(stage, { recursive: true, force: true });
  }
}

if (import.meta.main) {
  const assets = join(root, "apps/docs/public");
  buildAndroidStarter(join(assets, "android.tgz"), join(assets, "r"));
}
