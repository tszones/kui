import project from "virtual:kui-project";
import { gradleModules, SOURCE_DIR } from "@/lib/registry";
import { Kui } from "./cli-setup";
import { GradleDependencies } from "./gradle";
import { InstallFiles } from "./source-files";
import { UnderlineTabs } from "./tabs";

/** `<Installation name="card" />`: everything is derived from `registry/registry.json`. */
export function Installation({ name }: { name: string }) {
  return (
    <UnderlineTabs
      className="my-6"
      tabs={[
        { label: "CLI", content: <Kui className="my-0">{`add ${name}`}</Kui> },
        {
          label: "Manual",
          content: (
            <>
              <p>
                Add the Compose modules to <code>commonMain</code>:
              </p>
              <GradleDependencies modules={gradleModules(name)} version={project.compose} />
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
  );
}
