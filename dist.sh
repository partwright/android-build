#!/usr/bin/env bash
# The plugin jar with its descriptors; releases go to the Plugin Portal (docs/publishing.md).
set -euo pipefail
cd "$(dirname "$0")"
OUT="${LAB_DIST:-$(git rev-parse --show-toplevel)/dist/$(basename "$PWD")}"
mkdir -p "$OUT"
command -v java >/dev/null || { echo "no java on PATH" >&2; exit 77; }
./gradlew jar --console=plain -q
cp build/libs/*.jar "$OUT/"
