#!/usr/bin/env bash
# Runs a command, and runs it again after a pause if Maven Central refused a download. It answers 429 for a while
# when it gets too many requests from the machines of GitHub. Other failures are not repeated.
log=$(mktemp)
for pause in 60 120 240 0; do
  "$@" 2>&1 | tee "$log"
  status=${PIPESTATUS[0]}
  grep -q "status code 429" "$log" || break
  sleep "$pause"
done
exit "$status"
