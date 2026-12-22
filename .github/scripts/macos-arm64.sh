#!/bin/bash
# Turns the app that an Intel Mac has built into one for Apple silicon.
# Usage: macos-arm64.sh <Kui Showcase.app> <JDK for arm64>, with JAVA_HOME at the same version for this machine
#
# Three things in the app depend on the processor: the Java runtime, the launcher, and the native library of Skiko. All of
# them exist ready-made for arm64. Compared with the app that Apple silicon built for 0.1.0, every binary is the same apart
# from its signature. What an Intel Mac cannot do is start the result.
set -euo pipefail
contents="$1/Contents"
arm=$2
name=$(basename "$1" .app)
work=$(mktemp -d)

home="$contents/runtime/Contents/Home"
modules=$(sed -n 's/^MODULES="\(.*\)"/\1/p' "$home/release" | tr ' ' ,)
"$JAVA_HOME/bin/jlink" --module-path "$arm/jmods" --add-modules "$modules" \
  --strip-debug --no-header-files --no-man-pages --strip-native-commands --output "$work/runtime"
rm -rf "$home"
mv "$work/runtime" "$home"
cp "$arm/lib/libjli.dylib" "$contents/runtime/Contents/MacOS/libjli.dylib"

"$JAVA_HOME/bin/jmod" extract --dir "$work/jpackage" "$arm/jmods/jdk.jpackage.jmod"
cp "$work/jpackage/classes/jdk/jpackage/internal/resources/jpackageapplauncher" "$contents/MacOS/$name"
chmod 755 "$contents/MacOS/$name"

skiko=$(cd "$contents/app" && ls skiko-awt-runtime-*.jar | sed -E 's/^skiko-awt-runtime-[a-z0-9-]*-([0-9]+(\.[0-9]+)+)-.*/\1/')
curl -sSfL --retry 3 -o "$work/skiko.jar" \
  "https://repo1.maven.org/maven2/org/jetbrains/skiko/skiko-awt-runtime-macos-arm64/$skiko/skiko-awt-runtime-macos-arm64-$skiko.jar"
rm "$contents"/app/libskiko-macos-x64.dylib*
unzip -oqj "$work/skiko.jar" 'libskiko-macos-arm64.dylib*' -d "$contents/app"
[ "$(shasum -a 256 "$contents/app/libskiko-macos-arm64.dylib" | cut -d' ' -f1)" = "$(cat "$contents/app/libskiko-macos-arm64.dylib.sha256")" ]

# Apple silicon starts nothing without a signature. These are the options and rights that the packager uses.
cat > "$work/entitlements.plist" <<'PLIST'
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
<plist version="1.0"><dict>
  <key>com.apple.security.cs.allow-jit</key><true/>
  <key>com.apple.security.cs.allow-unsigned-executable-memory</key><true/>
  <key>com.apple.security.cs.disable-library-validation</key><true/>
</dict></plist>
PLIST
sign() { codesign --force --options runtime --entitlements "$work/entitlements.plist" --sign - "$1"; }
binaries=0
while IFS= read -r -d '' file; do
  case "$(file -b "$file")" in
    Mach-O*)
      [ "$(lipo -archs "$file")" = arm64 ] || { echo "::error::$file is for $(lipo -archs "$file")"; exit 1; }
      sign "$file"
      binaries=$((binaries + 1)) ;;
  esac
done < <(find "$contents" -type f -print0)
sign "$contents/runtime"
sign "$1"
codesign --verify --deep --strict "$1"
echo "$binaries binaries, all for arm64 and signed"
[ "$binaries" -gt 20 ]
