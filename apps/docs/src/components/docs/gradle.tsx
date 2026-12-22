import project from "virtual:kui-project";
import { CodeBlock, Pre } from "fumadocs-ui/components/codeblock";
import { gradleModules } from "@/lib/registry";

export function GradleDependencies({ modules, version = project.compose }: { modules?: string[]; version?: string }) {
  const lines = (modules ?? gradleModules("button")).map((module) => `implementation("${module}:${version}")`);
  return (
    <CodeBlock>
      <Pre>
        <code>
          {lines.map((line) => (
            <span key={line} className="line">
              implementation(<span className="kui-code-string">{line.slice("implementation(".length, -1)}</span>)
            </span>
          ))}
        </code>
      </Pre>
    </CodeBlock>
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
