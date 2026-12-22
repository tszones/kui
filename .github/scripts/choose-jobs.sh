#!/bin/bash
# Decides which jobs of CI a change needs, from the files in it. Needs EVENT, BEFORE and GH_TOKEN, and a checkout with
# fetch-depth 2: on a pull request HEAD is the merge commit, and its first parent is the base.
set -eo pipefail
cd "$(git rev-parse --show-toplevel)"
choose() {
  printf 'registry=%s\nkotlin=%s\ndocs=%s\ncli=%s\n' "$@" | tee -a "$GITHUB_OUTPUT"
  exit 0
}
base=HEAD^1
if [ "$EVENT" != pull_request ]; then
  # main moves by fast-forward, so a pull request has often passed with this very commit.
  # Then only the jobs that it skipped are left to run.
  passed=0
  if [ "$EVENT" = push ]; then
    passed=$(gh api "repos/$GITHUB_REPOSITORY/actions/workflows/ci.yml/runs?head_sha=$GITHUB_SHA&event=pull_request&status=success" --jq .total_count) ||
      { echo "::warning::Could not look up earlier runs, so everything runs."; passed=0; }
  fi
  if [ "$passed" = 0 ] || ! git fetch -q --depth=1 origin "$BEFORE"; then
    choose true true true true
  fi
  base=$BEFORE
fi
files=$(git diff --name-only --no-renames "$base" HEAD)
printf '%s\n' "$files"
matches() { if grep -q "$@" <<< "$files"; then echo true; else echo false; fi; }
# Kotlin is skipped only when every file is known not to affect it, so new modules are covered.
kotlin=$(matches -vE '^(apps/docs/|docs/|registry/|tooling/|\.githooks/|\.github/workflows/(compat|gradle|ios|platforms|release|release-notes|try-on-android|window)\.yml$|\.github/scripts/((changed-since-last-run|device-tests)\.sh|phone\.py)$|\.github/ISSUE_TEMPLATE/)|\.md$|^(package\.json|LICENSE)$')
# The same goes for the site, which is deployed from the build in this run.
docs=$(matches -vE '^(apps/(android|mobile|showcase)/|docs/|\.githooks/|\.github/workflows/(compat|desktop|gradle|ios|platforms|release|release-notes|try-on-android|window)\.yml$|\.github/scripts/((changed-since-last-run|device-tests)\.sh|phone\.py)$|\.github/ISSUE_TEMPLATE/|\.git(ignore|attributes)$|mise\.toml$|gradlew(\.bat)?$)|^[^/]+\.md$')
cli=$(matches -E '^(registry/|tooling/|package\.json$|\.gitattributes$|\.github/(workflows/(ci|desktop)\.yml|scripts/choose-jobs\.sh)$)')
if [ "$EVENT" = push ]; then
  echo "The pull request passed with this commit. Running only what it skipped." | tee -a "$GITHUB_STEP_SUMMARY"
  not() { if [ "$1" = true ]; then echo false; else echo true; fi; }
  choose false "$(not "$kotlin")" "$(not "$docs")" "$(not "$cli")"
fi
choose true "$kotlin" "$docs" "$cli"
