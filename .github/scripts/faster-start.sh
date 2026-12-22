#!/usr/bin/env bash
# faster-start.sh <program> <folder with "Kui Showcase.cfg">
# Lets the packaged app start with about half the work: Java takes its classes ready-made from one file instead of
# reading them from the jars (https://openjdk.org/jeps/483). It does not use the file if a jar has another date than here,
# so all of them get the date that `restoreDates` in the app knows.
set -euo pipefail
program=$1 config=$2
work=$(mktemp -d)
case "$OSTYPE" in msys*) work=$(cygpath -m "$work") ;; esac
java() { JAVA_TOOL_OPTIONS="$*" "$program" > "$work/log" 2>&1 || { tail -20 "$work/log"; exit 1; }; }

TZ=UTC touch -t 202601010000 "$config"/*.jar
java -Dkui.showcase.start=exit -XX:AOTMode=record "'-XX:AOTConfiguration=$work/classes'"
java -XX:AOTMode=create "'-XX:AOTConfiguration=$work/classes'" "'-XX:AOTCache=$config/classes.aot'"
rm -r "$work"
chmod u+w "$config/classes.aot"
ls -l "$config/classes.aot"
echo 'java-options=-XX:AOTCache=$APPDIR/classes.aot' >> "$config/Kui Showcase.cfg"
