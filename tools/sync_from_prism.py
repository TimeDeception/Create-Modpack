#!/usr/bin/env python3
"""Mirror the Prism instance (the place you build and test the pack) into pack/ as a packwiz pack.

    nix develop -c python3 tools/sync_from_prism.py [--instance PATH]

What it copies:
  mods/          one .pw.toml per mod (from Prism's mods/.index); jars with no metadata are
                 copied as files. Disabled (*.disabled) mods are skipped.
  resourcepacks/ shaderpacks/   same rule (patched packs are copied as files).
  config/ defaultconfigs/ kubejs/   copied as files (player-specific folders excluded).
Side: client-only mods get side = "client", so `packwiz-installer -s server` (Docker) skips them.
The side decision is the same one tools/prism/build_packs.py uses
(side-overrides.json, then Modrinth server_side, else both).
Finishes with `packwiz refresh` to rebuild index.toml.
"""
import argparse, hashlib, json, os, re, shutil, subprocess, sys, tomllib

REPO = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
PACK = os.path.join(REPO, "pack")
DEFAULT_INSTANCE = os.path.expanduser("~/.local/share/PrismLauncher/instances/1.21.11")
FILE_DIRS = ["config", "defaultconfigs", "kubejs"]
SKIP_CONFIG = {"jei/world", "jei/server", "essential", "remi", "spark/tmp", "spark/tmp-client"}  # per-world / per-user state
SKIP_FILES = {"spark/activity.json"}  # personal data (player name, profiler history)
SKIP_DIRS_ANYWHERE = {"logs", "exported", "probe"}
META_DIRS = {"mods": "mods/.index", "resourcepacks": "resourcepacks/.index", "shaderpacks": "shaderpacks"}


def sha1(p):
    return hashlib.sha1(open(p, "rb").read()).hexdigest()


def load_side_rules(inst):
    cache_p = os.path.join(REPO, ".cache", "sides-cache.json")
    ov_p = os.path.join(REPO, "tools", "prism", "side-overrides.json")
    if not os.path.exists(cache_p):
        sys.exit("Run tools/prism/build_packs.py first (it creates .cache/sides-cache.json).")
    cache = json.load(open(cache_p))
    overrides = json.load(open(ov_p)) if os.path.exists(ov_p) else {}
    return cache, overrides


def side_for(jar, path, cache, overrides):
    m = cache.get(sha1(path))
    s = overrides.get(jar) or (m and overrides.get(m["slug"]))
    if s:
        return s
    return "client" if m and m.get("server") == "unsupported" else "both"


def set_side(text, side):
    if re.search(r"^side\s*=", text, re.M):
        return re.sub(r"^side\s*=.*$", f"side = '{side}'", text, count=1, flags=re.M)
    return f"side = '{side}'\n" + text


def sync_dir(inst_game, kind, cache, overrides):
    src = os.path.join(inst_game, kind)
    meta_dir = os.path.join(inst_game, META_DIRS[kind])
    dst = os.path.join(PACK, kind)
    shutil.rmtree(dst, ignore_errors=True)
    os.makedirs(dst)
    metas = {}
    if os.path.isdir(meta_dir):
        for t in os.listdir(meta_dir):
            if t.endswith(".pw.toml"):
                p = os.path.join(meta_dir, t)
                metas[tomllib.load(open(p, "rb"))["filename"]] = p
    n_meta = n_file = 0
    for f in sorted(os.listdir(src)):
        p = os.path.join(src, f)
        if not os.path.isfile(p) or f.startswith(".") or f.endswith((".pw.toml", ".disabled", ".txt")):
            continue
        side = side_for(f, p, cache, overrides) if kind == "mods" else "client"
        meta = metas.get(f)
        if meta:
            m = tomllib.load(open(meta, "rb"))
            dl = m.get("download", {})
            ok = dl.get("mode") == "metadata:curseforge" or (
                dl.get("hash-format") == "sha512" and dl.get("hash") == hashlib.sha512(open(p, "rb").read()).hexdigest()
            ) or dl.get("hash-format") == "sha1" and dl.get("hash") == sha1(p)
            if ok:  # metadata still describes this exact file
                text = set_side(open(meta).read(), side)
                open(os.path.join(dst, os.path.basename(meta)), "w").write(text)
                n_meta += 1
                continue
        shutil.copy2(p, os.path.join(dst, f))  # no (matching) metadata: ship the file itself
        n_file += 1
    print(f"{kind:14} {n_meta:4} by metadata, {n_file:3} as files")


def sync_files(inst_game):
    for d in FILE_DIRS:
        src, dst = os.path.join(inst_game, d), os.path.join(PACK, d)
        shutil.rmtree(dst, ignore_errors=True)
        if not os.path.isdir(src):
            continue
        for root, dirs, files in os.walk(src):
            rel = os.path.relpath(root, src)
            dirs[:] = [x for x in dirs if os.path.normpath(os.path.join(rel, x)) not in SKIP_CONFIG]
            dirs[:] = [x for x in dirs if x not in SKIP_DIRS_ANYWHERE]
            for f in files:
                if os.path.normpath(os.path.join(rel, f)) in SKIP_FILES:
                    continue
                s = os.path.join(root, f)
                t = os.path.join(dst, os.path.relpath(s, src))
                os.makedirs(os.path.dirname(t), exist_ok=True)
                shutil.copy2(s, t)
    # Client defaults (shaders off, etc.)
    cd = os.path.join(REPO, "tools", "prism", "client-defaults", "config")
    if os.path.isdir(cd):
        for f in os.listdir(cd):
            shutil.copy2(os.path.join(cd, f), os.path.join(PACK, "config", f))
    print("config/defaultconfigs/kubejs copied")


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--instance", default=DEFAULT_INSTANCE)
    a = ap.parse_args()
    game = os.path.join(a.instance, "minecraft")
    if not os.path.exists(os.path.join(PACK, "pack.toml")):
        sys.exit("pack/pack.toml missing: run the packwiz init command from docs/SETUP.md first.")
    cache, overrides = load_side_rules(a.instance)
    for kind in ("mods", "resourcepacks", "shaderpacks"):
        sync_dir(game, kind, cache, overrides)
    sync_files(game)
    subprocess.run(["packwiz", "refresh"], cwd=PACK, check=True)
    print("pack/ refreshed")


if __name__ == "__main__":
    main()
