#!/usr/bin/env bash
# The gate: the lab's Android versions agree (ds-mobile's versions.py), plugin descriptors
# validated, then TestKit builds a fixture app, library and JVM module with each plugin. --fast
# compiles and validates only. 77 without a JDK or the Android SDK.
set -euo pipefail
cd "$(dirname "$0")"

command -v java >/dev/null || { echo "no java on PATH" >&2; exit 77; }
[ -n "${ANDROID_HOME:-}" ] && [ -d "$ANDROID_HOME" ] || { echo "ANDROID_HOME unset or missing" >&2; exit 77; }

# The lab's Android builds agree on Gradle, AGP, Kotlin and every shared library: ds-mobile's gate.
LAB=$(git -C "$(pwd -P)/.." rev-parse --show-toplevel 2>/dev/null || true)
VERSIONS="$LAB/projects/design-system/ds-mobile/scripts/versions.py"
if [[ -f "$VERSIONS" ]]; then python3 "$VERSIONS" --app android-build
else echo "versions: no ds-mobile checkout in the lab, versions not compared"; fi

if [ "${1:-}" = "--fast" ]; then
  ./gradlew compileKotlin validatePlugins --console=plain -q
else
  ./gradlew validatePlugins test --console=plain -q
fi
echo "OK"
