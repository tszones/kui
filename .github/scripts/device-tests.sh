#!/bin/bash
# Runs the tests of core/ui on the connected device or emulator: all of them, or the classes in a list with commas.
# Of such a list Gradle runs only the first class, and passes. So every class has a run of its own, and has to have a
# result. The results of all runs are in core/ui/build/device-tests.
#   device-tests.sh <all | class,class,...>
set -o pipefail
cd "$(git rev-parse --show-toplevel)" || exit
outputs=core/ui/build/outputs/androidTest-results reports=core/ui/build/device-tests failed=0
rm -rf "$reports"
for class in ${1//,/ }; do
  rm -rf "$outputs"
  only=()
  if [ "$class" != all ]; then only=("-Pandroid.testInstrumentationRunnerArguments.class=$class"); fi
  ./gradlew :core:ui:connectedAndroidDeviceTest "${only[@]}" || failed=1
  mkdir -p "$reports/$class"
  cp -R "$outputs" "$reports/$class/"
  if [ "$class" != all ] && ! grep -rqF "classname=\"$class\"" --include='*.xml' "$reports/$class"; then
    echo "::error::$class has no test results"
    failed=1
  fi
done
exit "$failed"
