#!/usr/bin/env bash
# The gate: plugin descriptors validated, then TestKit builds a fixture app, library and JVM module
# with each plugin. --fast compiles and validates only. 77 without a JDK or the Android SDK.
set -euo pipefail
cd "$(dirname "$0")"

command -v java >/dev/null || { echo "no java on PATH" >&2; exit 77; }
[ -n "${ANDROID_HOME:-}" ] && [ -d "$ANDROID_HOME" ] || { echo "ANDROID_HOME unset or missing" >&2; exit 77; }

if [ "${1:-}" = "--fast" ]; then
  ./gradlew compileKotlin validatePlugins --console=plain -q
else
  ./gradlew validatePlugins test --console=plain -q
fi
echo "OK"
