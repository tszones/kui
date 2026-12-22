import project from "virtual:kui-project";
import { gradleModules, SOURCE_DIR } from "@/lib/registry";
import { Command } from "./command";
import { GradleDependencies } from "./gradle";
import { InstallFiles } from "./source-files";
import { UnderlineTabs } from "./tabs";

/** `<Installation name="card" />`: everything is derived from `registry/registry.json`. */
export function Installation({ name }: { name: string }) {
  return (
    <UnderlineTabs
      className="my-6"
      tabs={[
        { label: "CLI", content: <Command className="my-0">{`kui add ${name}`}</Command> },
        {
          label: "Manual",
          content: (
            <>
              <p>
                Add the Compose modules to <code>commonMain</code>:
              </p>
              <GradleDependencies modules={gradleModules(name)} version={project.compose} />
              <p>
                Copy these files into <code>{SOURCE_DIR}</code>:
              </p>
              <InstallFiles name={name} />
            </>
          ),
        },
      ]}
    />
  );
}
