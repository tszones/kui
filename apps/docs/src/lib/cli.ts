import { name as packageName } from "../../../../tooling/cli/package.json";

/**
 * The one switch for how the site tells people to get `kui`.
 * Set it to true only once `tooling/cli` is on npm: every command and the setup text on the site follow.
 */
export const CLI_PUBLISHED: boolean = true;

export const CLI_PACKAGE = packageName;

/** The site can go live before npm. Update the pnpm example only after a fresh install from npm succeeds. */
export const CLI_PINNED = `${packageName}@0.9.0`;

/** Whether `kui <args>` puts files into a project. */
export function installs(args: string): boolean {
  return args.startsWith("add ") && !args.includes("--dry-run");
}

/** The full shell command for `kui <args>`. Until the package is published, `kui` is an alias to a checkout. */
export function kui(args: string): string {
  return CLI_PUBLISHED ? `npx ${CLI_PACKAGE}@latest ${args}` : `kui ${args}`;
}
