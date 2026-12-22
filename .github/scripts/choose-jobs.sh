#!/bin/bash
# Decides what CI has to do for a change, from the files in it. Needs EVENT, BEFORE and GH_TOKEN, and a checkout with
# fetch-depth 2: on a pull request HEAD is the merge commit, and its first parent is the base.
set -eo pipefail
cd "$(git rev-parse --show-toplevel)"
choose() {
  printf 'registry=%s\nkotlin=%s\ndocs=%s\n' "$@" | tee -a "$GITHUB_OUTPUT"
  exit 0
}
matches() { if grep -q "$@" <<< "$files"; then echo true; else echo false; fi; }
# Kotlin is skipped only when every file is known not to affect it, so new modules are covered.
kotlin() { matches -vE '^(apps/docs/|docs/|registry/|tooling/|\.githooks/|\.github/workflows/(compat|desktop|gradle|ios|platforms|release|release-notes|try-on-android|window|windows)\.yml$|\.github/scripts/((changed-since-last-run|device-tests)\.sh|phone\.py)$|\.github/ISSUE_TEMPLATE/)|\.md$|^(package\.json|LICENSE)$'; }
# The same goes for the site, which is deployed from the build in this run.
docs() { matches -vE '^(apps/(android|mobile|showcase)/|docs/|\.githooks/|\.github/workflows/(compat|desktop|gradle|ios|platforms|release|release-notes|try-on-android|window|windows)\.yml$|\.github/scripts/((changed-since-last-run|device-tests)\.sh|phone\.py)$|\.github/ISSUE_TEMPLATE/|\.git(ignore|attributes)$|mise\.toml$|gradlew(\.bat)?$)|^[^/]+\.md$'; }
diff() { files=$(git diff --name-only --no-renames "$1" HEAD); }

if [ "$EVENT" = pull_request ]; then
  diff HEAD^1
  printf '%s\n' "$files"
  choose true "$(kotlin)" "$(docs)"
fi
if [ "$EVENT" != push ]; then choose true true true; fi

# main moves on while its runs are waiting, and only the newest one of those runs. So a run is for everything since the
# last one that passed, and not only for its own commit.
runs="repos/$GITHUB_REPOSITORY/actions/workflows/ci.yml/runs"
last=$(gh api "$runs?branch=main&event=push&status=success&per_page=1" --jq '.workflow_runs[0].head_sha // ""') || last=
if [ -z "$last" ] || ! git fetch -q --depth=1 origin "$last"; then
  echo "::warning::No earlier run to compare with, so everything runs."
  choose true true true
fi
diff "$last"
printf 'Since %s:\n%s\n' "$last" "$files"
kotlin=$(kotlin) docs=$(docs) registry=true
# main moves by fast-forward, so a pull request has often passed with this very commit. What it ran is not repeated.
passed=$(gh api "$runs?head_sha=$GITHUB_SHA&event=pull_request&status=success" --jq .total_count) || passed=0
if [ "$passed" != 0 ] && git fetch -q --depth=1 origin "$BEFORE"; then
  echo "The pull request passed with this commit, so main runs only what it left out." | tee -a "$GITHUB_STEP_SUMMARY"
  registry=false
  diff "$BEFORE"
  if [ "$(kotlin)" = true ]; then kotlin=false; fi
  if [ "$(docs)" = true ]; then docs=false; fi
fi
choose "$registry" "$kotlin" "$docs"
