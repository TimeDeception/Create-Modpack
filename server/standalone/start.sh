#!/usr/bin/env bash
# First run installs the NeoForge server, then starts it. Needs Java 21 on PATH.
set -euo pipefail
cd "$(dirname "$0")"
NEO=21.1.268
if [ ! -f run.sh ]; then
  echo "Installing NeoForge $NEO server..."
  curl -fLo installer.jar "https://maven.neoforged.net/releases/net/neoforged/neoforge/$NEO/neoforge-$NEO-installer.jar"
  java -jar installer.jar --installServer
  rm -f installer.jar installer.jar.log
fi
if ! grep -q 'eula=true' eula.txt 2>/dev/null; then
  echo "Read https://aka.ms/MinecraftEULA, then run:  echo eula=true > eula.txt"
  exit 1
fi
exec ./run.sh nogui
