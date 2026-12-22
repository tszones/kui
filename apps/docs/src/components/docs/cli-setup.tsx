import { asMarkdown, md } from "fumadocs-core/server";
import type { ReactNode } from "react";
import { CLI_PACKAGE, CLI_PINNED, CLI_PUBLISHED, installs, kui } from "@/lib/cli";
import { site } from "@/lib/site";
import { Command } from "./command";

/** `<Kui>add button</Kui>`: a `kui` command in the form that works today. */
export function Kui({ children, className }: { children: string; className?: string }): ReactNode {
  if (asMarkdown()) return md`${children}`.then((args) => <Command>{kui(args.trim())}</Command>);
  return <Command action={installs(children) ? "copy-install" : "copy-code"} className={className}>{kui(children)}</Command>;
}

/** For the Status table. */
export function CliStatus() {
  asMarkdown();
  return CLI_PUBLISHED ? <>On npm.</> : <>Not yet on npm.</>;
}

/** How to get `kui`. The state comes from `lib/cli.ts`. */
export function CliSetup() {
  asMarkdown();
  if (CLI_PUBLISHED) {
    return (
      <>
        <p>
          There is nothing to install: <code>npx</code> runs the CLI from npm. It needs Node 20 or later. <code>bunx</code> works too. Where these pages write <code>kui</code> in a sentence, they mean <code className="whitespace-nowrap">{`npx ${CLI_PACKAGE}@latest`}</code>.
        </p>
        <p>
          With pnpm, name the version: <code className="whitespace-nowrap">{`pnpm dlx ${CLI_PINNED}`}</code>. By default pnpm passes over versions that are less than a day old, so <code>@latest</code> can run an older one. Yarn does the same and also refuses a version you name, so use <code>npx</code> there.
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
