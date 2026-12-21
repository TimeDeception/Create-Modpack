1. Copy this folder to the server. Install Java 21.
2. ./start.sh            (first run downloads and installs NeoForge 21.1.268)
3. Accept the EULA:  echo eula=true > eula.txt   then ./start.sh again.
4. Pregenerate the world (Chunky is included):  chunky radius 3000  then  chunky start
5. Profile lag with spark:  /spark profiler start  ...  /spark profiler stop
allow-flight=true stops jetpacks/aircraft from being kicked for "flying".
Updating: rebuild the pack, then replace mods/ config/ defaultconfigs/ kubejs/ only;
keep world/, server.properties, eula.txt, ops.json, whitelist.json.
