#!/usr/bin/env python3
"""Build an importable Prism Launcher instance that installs and auto-updates the pack from GitHub.

The instance holds no mods: a pre-launch command runs packwiz-installer-bootstrap, which syncs the
instance with pack/pack.toml on the given branch before every launch (client side only). Players
import the zip once; afterwards a push to that branch updates everyone on their next launch.

    python3 tools/prism/build_playtest_instance.py [--branch playtest]
"""
import argparse, hashlib, io, json, os, tomllib, urllib.request, zipfile

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
REPO = "TimeDeception/Create-Modpack"
BOOTSTRAP_URL = "https://github.com/packwiz/packwiz-installer-bootstrap/releases/download/v0.0.3/packwiz-installer-bootstrap.jar"
BOOTSTRAP_SHA256 = "a8fbb24dc604278e97f4688e82d3d91a318b98efc08d5dbfcbcbcab6443d116c"


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--branch", default="playtest")
    ap.add_argument("--memory", type=int, default=4096, help="max heap in MiB")
    a = ap.parse_args()

    pack = tomllib.load(open(os.path.join(ROOT, "pack", "pack.toml"), "rb"))
    version, mc = pack["version"], pack["versions"]["minecraft"]
    neoforge = pack["versions"]["neoforge"]
    pack_url = f"https://raw.githubusercontent.com/{REPO}/{a.branch}/pack/pack.toml"

    req = urllib.request.Request(BOOTSTRAP_URL, headers={"User-Agent": "codex-pack-builder"})
    bootstrap = urllib.request.urlopen(req, timeout=60).read()
    if hashlib.sha256(bootstrap).hexdigest() != BOOTSTRAP_SHA256:
        raise SystemExit("packwiz-installer-bootstrap.jar hash mismatch: refusing to package it")

    cfg = "\n".join([
        "[General]",
        "ConfigVersion=1.3",
        "InstanceType=OneSix",
        f"name=Codex for Knowledge ({a.branch})",
        "iconKey=default",
        "AutomaticJava=true",
        "OverrideCommands=true",
        f'PreLaunchCommand="$INST_JAVA" -jar packwiz-installer-bootstrap.jar {pack_url}',
        "OverrideMemory=true",
        "MinMemAlloc=1024",
        f"MaxMemAlloc={a.memory}",
        "",
    ])
    components = {"formatVersion": 1, "components": [
        {"uid": "net.minecraft", "version": mc, "important": True},
        {"uid": "net.neoforged", "version": neoforge},
    ]}

    out_dir = os.path.join(ROOT, "dist", f"playtest-{version}")
    os.makedirs(out_dir, exist_ok=True)
    out = os.path.join(out_dir, f"CodexForKnowledge-{a.branch}-prism.zip")
    with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as z:
        z.writestr("instance.cfg", cfg)
        z.writestr("mmc-pack.json", json.dumps(components, indent=4))
        z.writestr("minecraft/packwiz-installer-bootstrap.jar", bootstrap)
        # First-run client defaults (packwiz never touches files outside its index).
        defaults = os.path.join(HERE, "client-defaults")
        for root, _, files in os.walk(defaults):
            for f in files:
                p = os.path.join(root, f)
                z.write(p, os.path.join("minecraft", os.path.relpath(p, defaults)))
    print(f"wrote {out}\n  pack: {pack_url}\n  Minecraft {mc}, NeoForge {neoforge}, {a.memory} MiB")


if __name__ == "__main__":
    main()
