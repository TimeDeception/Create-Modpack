#!/usr/bin/env bash
# Build the mod and copy it into the Prism instance to test it inside the full modpack.
#   nix develop -c tools/install_into_prism.sh [instance-dir]
set -euo pipefail
cd "$(dirname "$0")/.."
INST="${1:-$HOME/.local/share/PrismLauncher/instances/Create- JustTheBeginning}"
(cd mod && ./gradlew build --console=plain)
jar=$(ls -t mod/build/libs/codexforknowledge-*.jar | grep -vE -- '-(sources|javadoc)\.jar$' | head -1)
rm -f "$INST"/minecraft/mods/codexforknowledge-*.jar
cp "$jar" "$INST/minecraft/mods/"
echo "Installed $(basename "$jar") into $INST (restart the game to load it)."
