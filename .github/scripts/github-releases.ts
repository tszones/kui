// Creates the GitHub release of every kui-kt version on npm that has none yet, with the notes from CHANGELOG.md.
// Running it again changes nothing. `--dry-run` only prints them, and `--draft` creates drafts that visitors cannot see.
import { parseArgs } from "node:util"

export type Published = { versions: Record<string, { deprecated?: string }> }

/** What CHANGELOG.md says about each version. */
export function changelogSections(source: string): Map<string, string> {
  const sections = source.split(/^## (\d+\.\d+\.\d+)$/m).slice(1)
  return new Map(sections.flatMap((text, index) => (index % 2 ? [[sections[index - 1], text.trim()] as const] : [])))
}

/** The versions people can install, oldest first. */
export function usableVersions({ versions }: Published): string[] {
  return Object.keys(versions)
    .filter((version) => /^\d+\.\d+\.\d+$/.test(version) && !versions[version].deprecated)
    .sort((left, right) => left.localeCompare(right, "en", { numeric: true }))
}

export function releaseNotes(version: string, changes: string): string {
  return `${changes}\n\n\`\`\`bash\nnpx kui-kt@${version} add button\n\`\`\`\n\nComponents: https://kui.tszones.com\n`
}

if (import.meta.main) {
  const repository = "tszones/kui"
  const { values: options } = parseArgs({
    options: { "dry-run": { type: "boolean", default: false }, draft: { type: "boolean", default: false } },
  })
  const run = (command: string[], input = "") => {
    const result = Bun.spawnSync(command, { stdin: Buffer.from(input) })
    if (result.exitCode !== 0) throw new Error(`${command.slice(0, 3).join(" ")} failed: ${result.stderr.toString().trim()}`)
    return result.stdout.toString().trim()
  }
  const root = run(["git", "rev-parse", "--show-toplevel"])

  const response = await fetch("https://registry.npmjs.org/kui-kt")
  if (!response.ok) throw new Error(`npm answered ${response.status}`)
  const sections = changelogSections(await Bun.file(`${root}/CHANGELOG.md`).text())
  // Drafts are in this list too.
  const existing = run(["gh", "api", "--paginate", `repos/${repository}/releases?per_page=100`, "--jq", ".[].tag_name"])
  const missing = usableVersions((await response.json()) as Published).filter(
    (version) => !existing.split("\n").includes(`v${version}`),
  )

  for (const version of missing) {
    const changes = sections.get(version)
    // The tag goes to the commit that raised the version, not to the newest one.
    const [commit] = run(
      ["git", "-C", root, "log", "--reverse", "--format=%H", `-S"version": "${version}"`, "--", "tooling/cli/package.json"],
    ).split("\n")
    if (!changes || !commit) {
      console.log(`::warning::No release for ${version}: ${changes ? "no commit has that version" : "it is not in CHANGELOG.md"}`)
      continue
    }
    const notes = releaseNotes(version, changes)
    console.log(`v${version} at ${commit.slice(0, 7)}`)
    if (options["dry-run"]) {
      console.log(`\n${notes}`)
      continue
    }
    // README.md links to the latest release for the Showcase app, so release.yml makes it the latest with the files.
    const flags = ["--title", `Kui ${version}`, "--target", commit, "--latest=false", ...(options.draft ? ["--draft"] : [])]
    run(["gh", "release", "create", `v${version}`, "--repo", repository, ...flags, "--notes-file", "-"], notes)
  }
  if (missing.length === 0) console.log("Every version has its release")
}
