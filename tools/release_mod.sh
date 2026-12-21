#!/usr/bin/env bash
# Build the mod and put the jar into the pack (served by packwiz on both client and server).
#   nix develop -c tools/release_mod.sh
set -euo pipefail
cd "$(dirname "$0")/.."
(cd mod && ./gradlew build --console=plain)
jar=$(ls -t mod/build/libs/codexforknowledge-*.jar | grep -vE -- '-(sources|javadoc)\.jar$' | head -1)
rm -f pack/mods/codexforknowledge-*.jar
cp "$jar" pack/mods/
(cd pack && packwiz refresh)
echo "Packed $(basename "$jar"). Commit pack/ and push to publish."
