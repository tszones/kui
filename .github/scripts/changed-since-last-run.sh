#!/bin/bash
# For a workflow that looks at main every two hours: whether a file whose name matches the pattern has changed since its
# last run there with a result. A cancelled run has none, so its changes are still to be tested. When this cannot tell,
# the answer is yes. Needs GH_TOKEN and a checkout.
#   changed-since-last-run.sh <pattern>
set -eo pipefail
[ -n "$GITHUB_ACTIONS" ] || { echo "Only on GitHub: this makes the clone shallow." >&2; exit 1; }
answer() {
  echo "$2" | tee -a "$GITHUB_STEP_SUMMARY" >&2
  echo "$1"
  exit 0
}
workflow=${GITHUB_WORKFLOW_REF%@*}
runs=repos/$GITHUB_REPOSITORY/actions/workflows/${workflow##*/}/runs
last=$(gh api "$runs?branch=main&status=completed&per_page=100" --jq '[.workflow_runs[]
  | select(.event | IN("schedule", "workflow_dispatch"))
  | select(.conclusion | IN("success", "failure", "timed_out"))
  | select(.display_title | contains(", only ") | not)
  | .head_sha][0] // ""') || last=
if [ -z "$last" ] || ! git fetch -q --depth=1 origin "$last"; then
  answer true "No earlier run to compare with, so everything runs."
fi
if git diff --name-only --no-renames "$last" HEAD | grep -E "$1" >&2; then
  answer true "Testing the changes since $last."
fi
answer false "Nothing to test has changed since $last."
