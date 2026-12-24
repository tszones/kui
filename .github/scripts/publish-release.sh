#!/bin/bash
# Publishes the apps of a version as a GitHub release, or adds them to the release that is there already.
# Usage: publish-release.sh <directory with the apps> <version> <commit they were built from>
#
# The README links to the latest release. So a release becomes the latest one only when it has every file, and files that
# belong together appear together: when something fails on the way, none of them stay.
set -euo pipefail
cd "$1"
version=$2 commit=$3 tag=v$2

names=()
for end in android.apk android.aab linux-x64.tar.gz macos-arm64.zip macos-x64.zip windows-x64.zip; do
  [ -s "kui-showcase-$version-$end" ] || { echo "::error::kui-showcase-$version-$end is missing, so nothing is published."; exit 1; }
  names+=("kui-showcase-$version-$end")
done
sha256sum -- "${names[@]}" | tee SHA256SUMS
names+=(SHA256SUMS)

# Not for a preview, and not when a newer version has its files.
latest=false
newest=$(gh api "repos/$GH_REPO/releases/latest" --jq .tag_name 2> /dev/null) || newest=v0
if [[ $version != *-* ]] && [ "$(printf '%s\n' "$newest" "$tag" | sort -V | tail -1)" = "$tag" ]; then latest=true; fi

apps="## Showcase app

Every component in one app, to try without building anything. Nothing needs installing except the APK.

- **Windows**: unzip and start \`Kui Showcase.exe\`. It is not signed, so SmartScreen asks first: More info, Run anyway.
- **macOS**: unzip and open the app. It is not notarized, so allow it in System Settings, Privacy & Security. \`arm64\` is for Apple silicon, \`x64\` for Intel.
- **Linux**: unpack and start \`Kui Showcase/bin/Kui Showcase\`.
- **Android 7 or later**: install the APK. Uninstall 0.1.0 first, because it was signed with a temporary key. Later versions install over each other. The AAB is the same app for Google Play."
notes=$(mktemp)

if ! gh release view "$tag" > /dev/null 2>&1; then
  printf '%s\n\n%s\n' "Components: https://kui.tszones.com, or \`npx kui-kt@$version add button\`." "$apps" > "$notes"
  # gh keeps the release a draft until every file is there.
  gh release create "$tag" --target "$commit" --title "Kui $version" --notes-file "$notes" --latest="$latest" -- "${names[@]}"
else
  tagged=$(gh api "repos/$GH_REPO/commits/tags%2F$tag" --jq .sha)
  if [ "$tagged" != "$commit" ]; then
    echo "::error::$tag is on $tagged, but the apps were built from $commit. Run the workflow again: it builds from the tag."
    exit 1
  fi
  files() { gh release view "$tag" --json assets --jq '.assets[] | "\(.digest // "" | ltrimstr("sha256:"))  \(.name)"' | sort; }
  if [ "$(files | cut -c67- | grep -cxF "$(printf '%s\n' "${names[@]}")")" = "${#names[@]}" ]; then
    echo "$tag has all of its files, and they stay as they are." | tee -a "${GITHUB_STEP_SUMMARY:-/dev/null}"
  else
    trap 'for name in "${names[@]}"; do gh release delete-asset "$tag" "$name" --yes > /dev/null 2>&1 || true; done
      echo "::error::Not every file arrived, so all of them were taken out of $tag again."' EXIT
    gh release upload "$tag" --clobber -- "${names[@]}"
    for wait in 0 3 5 10; do
      sleep "$wait"
      missing=$(sha256sum -- "${names[@]}" | sort | comm -23 - <(files))
      [ -n "$missing" ] || break
    done
    [ -z "$missing" ] || { echo "Not on GitHub as they are here: $missing"; exit 1; }
    trap - EXIT
  fi
  gh release view "$tag" --json body --jq .body > "$notes"
  if ! grep -q '^## Showcase app' "$notes"; then
    printf '\n%s\n' "$apps" >> "$notes"
    gh release edit "$tag" --notes-file "$notes" > /dev/null
  fi
  if [ "$latest" = true ]; then gh release edit "$tag" --latest > /dev/null; fi
fi
gh release view "$tag" --json url,assets --jq '.url, (.assets[] | "\(.name) \(.size)")' | tee -a "${GITHUB_STEP_SUMMARY:-/dev/null}"
