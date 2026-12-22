import project from "virtual:kui-project";
import { CodeBlock, Pre } from "fumadocs-ui/components/codeblock";
import { compose, gradleModules } from "@/lib/registry";
import { UnderlineTabs } from "./tabs";

/** Gradle script with its strings colored like the Kotlin samples. */
function GradleCode({ lines, title }: { lines: string[]; title?: string }) {
  return (
    <CodeBlock title={title}>
      <Pre>
        <code>
          {lines.map((line, index) => (
            <span key={index} className="line">
              {line.split(/("[^"]*")/).map((part, at) => (at % 2 ? <span key={at} className="kui-code-string">{part}</span> : part))}
            </span>
          ))}
        </code>
      </Pre>
    </CodeBlock>
  );
}

export function GradleDependencies({ modules, version = project.compose }: { modules?: string[]; version?: string }) {
  return <GradleCode lines={(modules ?? gradleModules("button")).map((module) => `implementation("${module}:${version}")`)} />;
}

const [sdk, minorSdk] = compose.androidCompileSdk.split(".");

/** The same blocks `kui add` prints, by project type. Foundation brings Runtime, UI, and Animation along. */
export function GradleSetup() {
  return (
    <UnderlineTabs
      className="my-6"
      tabs={[
        {
          label: "Multiplatform",
          content: (
            <GradleCode
              title="shared/build.gradle.kts"
              lines={[
                "kotlin {",
                "    sourceSets {",
                "        commonMain.dependencies {",
                `            implementation("org.jetbrains.compose.foundation:foundation:${compose.version}")`,
                "        }",
                "    }",
                "}",
              ]}
            />
          ),
        },
        {
          label: "Android",
          content: (
            <>
              <GradleCode
                title="app/build.gradle.kts"
                lines={[
                  "android {",
                  `    compileSdk { version = release(${sdk}) { minorApiLevel = ${minorSdk} } }`,
                  "}",
                  "",
                  "dependencies {",
                  `    implementation("androidx.compose.foundation:foundation:${compose.androidxVersion}")`,
                  "}",
                ]}
              />
              <p>
                With the Compose BOM, use {compose.androidxBom} or later and leave the version out. The same lines work in <code>build.gradle</code>.
              </p>
            </>
          ),
        },
        {
          label: "Desktop",
          content: (
            <GradleCode
              title="build.gradle.kts"
              lines={["dependencies {", "    implementation(compose.desktop.currentOs)", "}"]}
            />
          ),
        },
      ]}
    />
  );
}

/** The oldest Kotlin and Android setup that Compose accepts. */
export function Requirements() {
  return (
    <>
      Components need Compose {compose.version} and Kotlin {compose.kotlin}, or later. Android also needs <code>compileSdk</code> {compose.androidCompileSdk} and Android Gradle Plugin {compose.androidGradlePlugin}, or later. Compose itself requires them, and the build stops at the AAR metadata check without. <code>minSdk</code> and <code>targetSdk</code> do not have to change.
    </>
  );
}

const names: Record<keyof typeof project, string> = {
  kotlin: "Kotlin",
  compose: "Compose Multiplatform",
  agp: "Android Gradle Plugin",
  gradle: "Gradle",
};

/** Read from `gradle/libs.versions.toml` and the Gradle wrapper at build time. */
export function Versions() {
  return (
    <dl className="not-prose my-6 grid grid-cols-2 overflow-hidden rounded-xl border sm:grid-cols-4">
      {(Object.keys(names) as (keyof typeof project)[]).map((key) => (
        <div key={key} className="border-border p-4 max-sm:nth-[n+3]:border-t max-sm:even:border-l sm:not-first:border-l">
          <dt className="text-[13px] text-muted-foreground">{names[key]}</dt>
          <dd className="mt-1 font-mono text-sm">{project[key]}</dd>
        </div>
      ))}
    </dl>
  );
}
