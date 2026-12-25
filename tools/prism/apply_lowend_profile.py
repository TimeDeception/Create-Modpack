#!/usr/bin/env python3
"""Apply the low-end client profile to this Prism instance.

Target: i5-8250U (4c/8t), Intel UHD 620, ~8 GB RAM shared with a browser.
Run only while Minecraft AND Prism Launcher are closed (both rewrite these files on exit).

    python3 tools/prism/apply_lowend_profile.py          # apply
    python3 tools/prism/apply_lowend_profile.py --undo   # restore the backups

Backups go to .local/backups/profile-backup/ (first run only, so --undo returns to the original).
"""
import os, re, shutil, subprocess, sys

HERE = os.path.dirname(os.path.abspath(__file__))          # tools/prism
REPO = os.path.dirname(os.path.dirname(HERE))
INST = os.environ.get("PRISM_INSTANCE", os.path.expanduser("~/.local/share/PrismLauncher/instances/Create- JustTheBeginning"))
GAME = os.path.join(INST, "minecraft")
BACKUP = os.path.join(REPO, ".local", "backups", "profile-backup")

FILES = {
    "instance.cfg": os.path.join(INST, "instance.cfg"),
    "options.txt": os.path.join(GAME, "options.txt"),
    "modernfix-mixins.properties": os.path.join(GAME, "config", "modernfix-mixins.properties"),
}

# Prism instance settings: 4 GB heap cap (measured live set ~2.6 GB + 0.5 GB metaspace),
# which leaves ~3 GB for Linux, the browser and the GPU driver instead of swapping.
INSTANCE = {
    "OverrideMemory": "true",
    "MinMemAlloc": "1024",
    "MaxMemAlloc": "3072",  # spark 2026-12-21: 1.8 GB heap in use with ModernFix dynamic resources
    "OverrideJavaArgs": "true",
    "JvmArgs": ("-XX:+UseG1GC -XX:MaxGCPauseMillis=50 -XX:+ParallelRefProcEnabled "
                "-XX:+UseStringDeduplication -XX:G1HeapRegionSize=4M "
                "-XX:+UnlockExperimentalVMOptions -XX:G1NewSizePercent=20 -XX:G1ReservePercent=20"),
}

# Video settings for an integrated GPU. Simulation distance also sets how far the
# integrated server ticks Create machines, which is the CPU cost on 4 cores.
OPTIONS = {
    "renderDistance": "8",
    "simulationDistance": "6",
    "graphicsMode": "0",          # Fast
    "biomeBlendRadius": "1",
    "mipmapLevels": "2",
    "entityShadows": "false",
    "particles": "1",             # Decreased
    "entityDistanceScaling": "0.75",
    "maxFps": "60",               # cap = less heat, less thermal throttling on a laptop
    "enableVsync": "false",
    "renderClouds": '"false"',
}

# ModernFix: load block/item models on demand instead of all at startup (large RAM saving
# in big packs).
MODERNFIX = {"mixin.perf.dynamic_resources": "true"}


def running():
    # Match the program itself (first word), not any process whose arguments mention the
    # PrismLauncher folder (file managers, editors, shells).
    out = subprocess.run(["ps", "-eo", "args"], capture_output=True, text=True).stdout
    hits = []
    for l in out.splitlines():
        exe = os.path.basename(l.split(" ", 1)[0]).lower()
        if exe.startswith("prismlauncher") or (exe == "java" and INST in l):
            hits.append(l)
    return hits


def set_kv(path, values, sep, section=None):
    lines = open(path).read().splitlines() if os.path.exists(path) else []
    seen = set()
    cur = None
    for i, l in enumerate(lines):
        if l.startswith("[") and l.rstrip().endswith("]"):
            cur = l.strip()
            continue
        k = l.split(sep, 1)[0].strip()
        if k in values and not l.lstrip().startswith("#") and (section is None or cur == section):
            lines[i] = f"{k}{sep}{values[k]}"
            seen.add(k)
    new = [f"{k}{sep}{v}" for k, v in values.items() if k not in seen]
    if section and section in lines:
        at = lines.index(section) + 1
        lines[at:at] = new
    else:
        lines += new
    open(path, "w").write("\n".join(lines) + "\n")


def main():
    if running():
        sys.exit("Close Minecraft and Prism Launcher first; both overwrite these files on exit.")
    if "--undo" in sys.argv:
        for name, path in FILES.items():
            b = os.path.join(BACKUP, name)
            if os.path.exists(b):
                shutil.copy2(b, path)
                print("restored", path)
        return
    os.makedirs(BACKUP, exist_ok=True)
    for name, path in FILES.items():
        b = os.path.join(BACKUP, name)
        if os.path.exists(path) and not os.path.exists(b):
            shutil.copy2(path, b)
    set_kv(FILES["instance.cfg"], INSTANCE, "=", section="[General]")
    set_kv(FILES["options.txt"], OPTIONS, ":")
    set_kv(FILES["modernfix-mixins.properties"], MODERNFIX, "=")
    print("Low-end profile applied. Backups in", BACKUP)


if __name__ == "__main__":
    main()
