#!/usr/bin/env python3
"""Set the enabled resource packs and their order in minecraft/options.txt.

Run with Minecraft closed (the game rewrites options.txt when it quits).
List order = load order: later entries sit higher in the menu and win conflicts.
"vanilla" and "mod_resources" are the built-ins; the game re-adds any other required
built-in packs (KubeJS, Essential, mod-provided packs) by itself.

Installed but left OFF on purpose:
  Improved Create 32x       - 4x texture memory; too heavy for the UHD 620 / 3 GB heap
  Create style gui          - same look as Create Style Interface (491 files overlap)
  Legacy Create Darkmode    - made for Create 0.5 screens, misaligns on Create 6
  ccc                       - overlaps Create Computers (chosen instead)
"""
import json, os, subprocess, sys

HERE = os.path.dirname(os.path.abspath(__file__))          # tools/prism
REPO = os.path.dirname(os.path.dirname(HERE))
INST = os.environ.get("PRISM_INSTANCE", os.path.expanduser("~/.local/share/PrismLauncher/instances/Create- JustTheBeginning"))
OPTIONS = os.path.join(INST, "minecraft", "options.txt")
RP = os.path.join(INST, "minecraft", "resourcepacks")

ENABLED = [  # bottom -> top
    "Create_Ultra_2.8.zip",
    "Create Style Interface 1.21.zip",
    "Create_UI_1.21.zip",
    "CreatEnhanceDisplay.zip",
    "Create Utility.zip",
    "Create Computers 1.2.1 - 1.20.1 Resource Pack Only.zip",
    "CreateSophStorage.zip",
    "CreateSophBackpacks.zip",
    "Create Immersive Aircrafts Resource Pack 1.21.1 - 3.0.zip",
    "Create LootR Chest.zip",
    "create-trash-cans-1.2.zip",
    "createful_plaques-2.0.zip",
    "emissive-ores-1-21.zip",
    "LowOnFire v26.2§8.zip",
    "VUL's Create Cursors v1.0.zip",
    "FreshAnimations_v1.11.2_1.20+.zip",
    "FA+All_Extensions-v1.10.3.zip",  # must sit above Fresh Animations
]


def main():
    out = subprocess.run(["ps", "-eo", "args"], capture_output=True, text=True).stdout
    if any(os.path.basename(l.split(" ", 1)[0]) == "java" and INST in l for l in out.splitlines()):
        sys.exit("Close Minecraft first; it rewrites options.txt when it quits.")
    missing = [f for f in ENABLED if not os.path.exists(os.path.join(RP, f))]
    if missing:
        sys.exit("Missing packs: " + ", ".join(missing))
    packs = ["vanilla", "mod_resources"] + ["file/" + f for f in ENABLED]
    line = "resourcePacks:" + json.dumps(packs, ensure_ascii=False)
    lines = open(OPTIONS, encoding="utf-8").read().splitlines()
    lines = [l for l in lines if not l.startswith(("resourcePacks:", "incompatibleResourcePacks:"))]
    lines += [line, "incompatibleResourcePacks:[]"]
    open(OPTIONS, "w", encoding="utf-8").write("\n".join(lines) + "\n")
    print(f"Enabled {len(ENABLED)} resource packs.")


if __name__ == "__main__":
    main()
