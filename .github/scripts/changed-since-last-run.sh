#!/bin/bash
# For a workflow that runs on a schedule: whether a file whose name matches the pattern has changed since its last
# scheduled run with a result. A cancelled run has none, so its changes are still to be tested. When this cannot tell,
# the answer is yes. Needs GH_TOKEN and a checkout.
#   changed-since-last-run.sh <pattern>
set -eo pipefail
answer() {
  echo "$2" | tee -a "$GITHUB_STEP_SUMMARY" >&2
  echo "$1"
  exit 0
}
workflow=${GITHUB_WORKFLOW_REF%@*}
runs=repos/$GITHUB_REPOSITORY/actions/workflows/${workflow##*/}/runs
last=$(gh api "$runs?branch=main&event=schedule&status=completed&per_page=50" \
  --jq '[.workflow_runs[] | select(.conclusion | IN("success", "failure", "timed_out")) | .head_sha][0] // ""') || last=
[ -n "$last" ] && git fetch -q --depth=1 origin "$last" || answer true "No earlier run to compare with, so everything runs."
if git diff --name-only --no-renames "$last" HEAD | grep -E "$1" >&2; then
  answer true "Testing the changes since $last."
fi
answer false "Nothing to test has changed since $last."
