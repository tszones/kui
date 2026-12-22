import { getItem, gradleModules, minCompose, oldestCompose, SOURCE_DIR, suggestedCompose } from "@/lib/registry";
import { Kui } from "./cli-setup";
import { GradleDependencies } from "./gradle";
import { InstallFiles } from "./source-files";
import { UnderlineTabs } from "./tabs";

/** `<Installation name="card" />`: everything is derived from `registry/registry.json`. */
export function Installation({ name }: { name: string }) {
  const needed = minCompose(name);
  return (
    <>
      {needed !== oldestCompose.version && (
        <p>
          {getItem(name).title} needs Compose {needed} or later. See <a href="/docs/installation#supported-versions">supported versions</a>.
        </p>
      )}
      <UnderlineTabs
        className="my-6"
        tabs={[
          { label: "CLI", content: <Kui className="my-0">{`add ${name}`}</Kui> },
          {
            label: "Manual",
            content: (
              <>
                <p>
                  Add the Compose modules to <code>commonMain</code>, with the version you already use if there is one:
                </p>
                <GradleDependencies modules={gradleModules(name)} version={suggestedCompose(name).version} />
                <p>
                  Copy these files into your source directory, such as <code>{SOURCE_DIR}</code>:
                </p>
                <InstallFiles name={name} />
                <p>
                  Files copied by hand keep the <code>dev.kui</code> package. Rename it in all of them, or import from <code>dev.kui</code>.
                </p>
              </>
            ),
          },
        ]}
      />
    </>
  );
}
