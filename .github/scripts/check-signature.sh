#!/usr/bin/env bash
# Fails if an APK isn't signed with the shared test key. Android only installs an update that's
# signed with the same key as the installed app, so a different key would cost people their data.
set -euo pipefail

EXPECTED="0dd38c6e1c9504c7bd5ee980f9a6b79988ed0c47eb6fd5efb017d098fa30b63f"

apksigner=$(ls -d "$ANDROID_HOME"/build-tools/*/ | sort -V | tail -1)apksigner
for apk in "$@"; do
  actual=$("$apksigner" verify --print-certs "$apk" | sed -nE 's/.*certificate SHA-256 digest: ([0-9a-f]+).*/\1/p' | head -1)
  if [ "$actual" != "$EXPECTED" ]; then
    echo "::error title=Wrong signing key::$apk is signed with '$actual', not the shared test key. It couldn't update installed copies of Mizu."
    exit 1
  fi
  echo "$apk is signed with the shared test key."
done
