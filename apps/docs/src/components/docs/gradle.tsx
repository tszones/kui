import project from "virtual:kui-project";
import { asMarkdown } from "fumadocs-core/server";
import { Fragment } from "react";
import { components, composeVersions, minCompose, oldestCompose, suggestedCompose } from "@/lib/registry";
import { CodeBlock, Pre } from "./code-block";
import { ScrollTable } from "./scroll-table";
import { UnderlineTabs } from "./tabs";

/** Gradle script with its strings colored like the Kotlin samples. */
function GradleCode({ lines, title }: { lines: string[]; title?: string }) {
  if (asMarkdown()) return <pre data-lang="kotlin">{lines.join("\n")}</pre>;
  return (
    <CodeBlock title={title}>
      <Pre>
        <code>
          {lines.map((line, index) => (
            <Fragment key={index}>
              {/* Not visible, but part of what gets copied. */}
              {index > 0 && "\n"}
              <span className="line">
                {line.split(/("[^"]*")/).map((part, at) => (at % 2 ? <span key={at} className="kui-code-string">{part}</span> : part))}
              </span>
            </Fragment>
          ))}
        </code>
      </Pre>
    </CodeBlock>
  );
}

export function GradleDependencies({ modules, version }: { modules: string[]; version: string }) {
  asMarkdown();
  return <GradleCode lines={modules.map((module) => `implementation("${module}:${version}")`)} />;
}

const suggested = suggestedCompose("button");

/** The same blocks `kui add` prints, by project type. Foundation brings Runtime, UI, and Animation along. */
export function GradleSetup() {
  asMarkdown();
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
                `            implementation("org.jetbrains.compose.foundation:foundation:${suggested.version}")`,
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
                  "dependencies {",
                  `    implementation("androidx.compose.foundation:foundation:${suggested.androidxVersion}")`,
                  "}",
                ]}
              />
              <p>
                With the Compose BOM, leave the version out. The same lines work in <code>build.gradle</code>.
              </p>
            </>
          ),
        },
        {
          label: "Desktop",
          content: (
            <>
              <GradleCode
                title="build.gradle.kts"
                lines={["dependencies {", `    implementation("org.jetbrains.compose.foundation:foundation:${composeVersions.at(-1)!.version}")`, "}"]}
              />
              <p>
                Before Compose 1.13.0, a desktop app also needs <code>compose.desktop.currentOs</code>. It brings Material along, which Kui does not use:
              </p>
              <GradleCode
                title="build.gradle.kts"
                lines={[
                  "dependencies {",
                  "    implementation(compose.desktop.currentOs) {",
                  '        exclude(group = "org.jetbrains.compose.material")',
                  "    }",
                  "}",
                ]}
              />
            </>
          ),
        },
      ]}
    />
  );
}

const demanding = components.filter(({ name }) => minCompose(name) !== oldestCompose.version);

/** What the compatibility matrix found, from `composeVersions` and `minCompose` in the registry. */
export function SupportedVersions() {
  asMarkdown();
  return (
    <>
      <p>
        {demanding.length === 0 ? "Every component works" : "Components work"} with Compose {oldestCompose.version} and Kotlin {oldestCompose.kotlin}, or later.
        {demanding.length > 0 && (
          <> These need a newer Compose: {demanding.map(({ name, title }) => `${title} ${minCompose(name)}`).join(", ")}.</>
        )}{" "}
        On Android, Compose itself decides which <code>compileSdk</code> and Android Gradle Plugin you need:
      </p>
      <ScrollTable className="kui-table-facts">
        <thead>
          <tr>
            <th>Compose</th>
            <th>Compose BOM</th>
            <th>
              <code>compileSdk</code>
            </th>
            <th>Android Gradle Plugin</th>
            <th>Kotlin</th>
          </tr>
        </thead>
        <tbody>
          {composeVersions.slice(composeVersions.indexOf(oldestCompose)).map((row) => (
            <tr key={row.version}>
              <td>{row.version}</td>
              <td>{row.androidxBom}</td>
              <td>{row.androidCompileSdk}</td>
              <td>{row.androidGradlePlugin}</td>
              <td>{row.kotlin}</td>
            </tr>
          ))}
        </tbody>
      </ScrollTable>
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
  const entries = Object.entries(names) as [keyof typeof project, string][];
  if (asMarkdown()) return <ul>{entries.map(([key, name]) => <li key={key}>{`${name} ${project[key]}`}</li>)}</ul>;
  return (
    <dl className="not-prose my-6 grid grid-cols-2 overflow-hidden rounded-xl border sm:grid-cols-4">
      {entries.map(([key, name]) => (
        <div key={key} className="border-border p-4 max-sm:nth-[n+3]:border-t max-sm:even:border-l sm:not-first:border-l">
          <dt className="text-[13px] text-muted-foreground">{name}</dt>
          <dd className="mt-1 font-mono text-sm">{project[key]}</dd>
        </div>
      ))}
    </dl>
  );
}
