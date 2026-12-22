import { expect, test } from "bun:test"
import { changelogSections, releaseNotes, usableVersions } from "./github-releases.ts"

test("reads the text of each version", () => {
  const sections = changelogSections("# Changelog\n\nIntro.\n\n## 1.10.0\n\n- Two\n- Three\n\n## 1.9.0\n\n- One\n")
  expect([...sections]).toEqual([
    ["1.10.0", "- Two\n- Three"],
    ["1.9.0", "- One"],
  ])
  expect(releaseNotes("1.9.0", "- One")).toStartWith("- One\n\n```bash\nnpx kui-kt@1.9.0 add button\n")
})

test("skips test and deprecated versions, and sorts by number", () => {
  const versions = { "1.10.0": {}, "0.0.0-stage": {}, "1.9.0": {}, "1.8.0": { deprecated: "broken" } }
  expect(usableVersions({ versions })).toEqual(["1.9.0", "1.10.0"])
})

test("CHANGELOG.md has the version of the CLI", async () => {
  const root = `${import.meta.dir}/../..`
  const { version } = await Bun.file(`${root}/tooling/cli/package.json`).json()
  expect(changelogSections(await Bun.file(`${root}/CHANGELOG.md`).text()).has(version)).toBe(true)
})
