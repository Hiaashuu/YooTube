#!/usr/bin/env bash

set -euo pipefail
cd "$(dirname "$0")/.."

export JAVA_HOME="${JAVA_HOME:-/Applications/Android Studio.app/Contents/jbr/Contents/Home}"
GH="$(command -v gh || echo "$HOME/.local/bin/gh")"

: "${YOOTUBE_RELEASE_STORE_FILE:?Set YOOTUBE_RELEASE_STORE_FILE to the dedicated release keystore}"
: "${YOOTUBE_RELEASE_STORE_PASSWORD:?Set YOOTUBE_RELEASE_STORE_PASSWORD (never commit it)}"
: "${YOOTUBE_RELEASE_KEY_ALIAS:?Set YOOTUBE_RELEASE_KEY_ALIAS}"
: "${YOOTUBE_RELEASE_KEY_PASSWORD:?Set YOOTUBE_RELEASE_KEY_PASSWORD (never commit it)}"
[[ -f "$YOOTUBE_RELEASE_STORE_FILE" ]] || { echo "Release keystore not found: $YOOTUBE_RELEASE_STORE_FILE" >&2; exit 1; }

version="$(sed -n 's/.*versionName = "\(.*\)".*/\1/p' app/build.gradle.kts)"
tag="v$version"

section() { awk -v h="$1" '/^## /{ if (on) exit; on = (substr($0, 4) == h); next } on' CHANGELOG.md; }
from="$version"
notes="$(section "$version")"
if ! grep -q '^[-*] ' <<<"$notes"; then
  from="Unreleased"
  notes="$(section Unreleased)"
  grep -q '^[-*] ' <<<"$notes" || { echo "CHANGELOG.md has no notes for $version: add them under '## Unreleased'" >&2; exit 1; }
fi

[[ "${1:-}" == "--no-build" ]] || ./gradlew assembleRelease --console=plain --no-daemon

release_apk="app/build/outputs/apk/release/app-release.apk"
test -s "$release_apk" || { echo "Signed release APK missing: $release_apk" >&2; exit 1; }
sdk="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/Library/Android/sdk}}"
apksigner="$(find "$sdk" -path '*/build-tools/*/apksigner' -type f 2>/dev/null | sort -V | tail -n 1 || true)"
if [[ -n "$apksigner" ]]; then
  "$apksigner" verify --verbose --print-certs "$release_apk"
else
  echo "apksigner not found under $sdk; skipping signature verification" >&2
fi

apk="$(mktemp -d)/yootube.apk"
cp "$release_apk" "$apk"
body="$(dirname "$apk")/notes.md"
printf '%s\n\n---\n\nInstall yootube.apk on Android (allow installs from your browser or file manager). Installed copies update from the Update button on Home.\n' \
  "$(sed -e '/./,$!d' <<<"$notes")" >"$body"

if "$GH" release view "$tag" >/dev/null 2>&1; then
  "$GH" release upload "$tag" "$apk" --clobber
  "$GH" release edit "$tag" --latest --notes-file "$body"
else
  "$GH" release create "$tag" "$apk" --title "yootube $version" --latest --notes-file "$body"
fi

if [[ "$from" == "Unreleased" ]]; then
  V="$version" perl -0pi -e 's/^## Unreleased\n/## Unreleased\n\n## $ENV{V}\n/m' CHANGELOG.md
  echo "CHANGELOG.md: Unreleased is now $version (commit it)"
fi

repo="$("$GH" repo view --json nameWithOwner -q .nameWithOwner)"
echo "Published $tag: https://github.com/$repo/releases/latest/download/yootube.apk"
