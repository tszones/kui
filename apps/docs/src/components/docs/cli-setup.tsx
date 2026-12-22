import { CLI_PACKAGE, CLI_PUBLISHED, kui } from "@/lib/cli";
import { site } from "@/lib/site";
import { Command } from "./command";

/** `<Kui>add button</Kui>`: a `kui` command in the form that works today. */
export function Kui({ children, className }: { children: string; className?: string }) {
  return <Command className={className}>{kui(children)}</Command>;
}

/** For the Status table. */
export function CliStatus() {
  return CLI_PUBLISHED ? <>On npm.</> : <>Not yet on npm.</>;
}

/** How to get `kui`. The state comes from `lib/cli.ts`. */
export function CliSetup() {
  if (CLI_PUBLISHED) {
    return (
      <>
        <p>
          There is nothing to install. Run the CLI from npm with Node 20 or later, or replace <code>npx</code> with <code>bunx</code>:
        </p>
        <Kui>help</Kui>
        <p>
          Where these pages write <code>kui</code> in a sentence, they mean <code>{`npx ${CLI_PACKAGE}@latest`}</code>.
        </p>
      </>
    );
  }
  return (
    <>
      <p>
        The CLI is not on npm yet. It runs from a clone of the <a href={site.repo}>{site.name} repository</a> with <a href="https://bun.sh">Bun</a>:
      </p>
      <Command>{`git clone ${site.repo}.git`}</Command>
      <p>In the same directory, point an alias at it. It lasts until you close the terminal:</p>
      <Command>{'alias kui="bun $PWD/kui/tooling/cli/src/index.ts"'}</Command>
    </>
  );
}
