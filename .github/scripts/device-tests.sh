#!/bin/bash
# Runs the tests of core/ui on the connected device or emulator: all of them, or the classes in a list with commas.
# Of such a list Gradle runs only the first class, and passes. So every class has a run of its own, and has to have a
# result. The results of all runs are in core/ui/build/device-tests.
# A test that never comes to rest would keep the machine until the job is stopped, and nobody would learn which one it
# is. So a class gets five minutes, and all of them together forty.
#   device-tests.sh <all | class,class,...>
set -o pipefail
cd "$(git rev-parse --show-toplevel)" || exit
outputs=core/ui/build/outputs/androidTest-results reports=core/ui/build/device-tests failed=0
rm -rf "$reports"
run() { # <class> <limit>: 0 passed, 1 failed, 2 stopped before the first test
  local only=() code last
  if [ "$1" != all ]; then only=("-Pandroid.testInstrumentationRunnerArguments.class=$1"); fi
  rm -rf "$outputs"
  adb logcat -c || true
  timeout --kill-after=10s "$2" ./gradlew :core:ui:connectedAndroidDeviceTest "${only[@]}"
  code=$?
  if [ "$code" != 124 ] && [ "$code" != 137 ]; then return $((code != 0)); fi
  # The runner writes `started: name(class)` and `finished: name(class)` for each test.
  last=$(adb logcat -d -s TestRunner | grep -oE '(started|finished): .*' | tail -n 1)
  ./gradlew --stop
  # Gradle does this after its tests, and cannot install them again when it is left out.
  adb uninstall dev.kui.test
  if [ -z "$last" ]; then echo "::warning::$1 was stopped after $2, before its first test"; return 2; fi
  echo "::error::$1 was stopped after $2. Last from the tests: $last"
  return 1
}
for class in ${1//,/ }; do
  limit=5m
  if [ "$class" = all ]; then limit=40m; fi
  run "$class" "$limit"
  code=$?
  # Now and then a new emulator does not get to the end of installing the tests. The second time takes seconds.
  if [ "$code" = 2 ]; then run "$class" "$limit"; code=$?; fi
  if [ "$code" != 0 ]; then failed=1; fi
  if [ ! -d "$outputs" ]; then echo "::error::$class has no test results"; failed=1; continue; fi
  mkdir -p "$reports/$class"
  cp -R "$outputs" "$reports/$class/"
  if [ "$class" != all ] && ! grep -rqF "classname=\"$class\"" --include='*.xml' "$reports/$class"; then
    echo "::error::$class has no test results"
    failed=1
  fi
done
exit "$failed"
