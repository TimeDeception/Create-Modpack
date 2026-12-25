#!/usr/bin/env python3
"""Build separate client and server packs from this Prism instance.

    python3 tools/prism/build_packs.py [--version 1.0.0] [--refresh]

Outputs (in dist/ at the repo root):
  <name>-<ver>-client.mrpack   Import into Prism / Modrinth App. Every mod, plus
                                configs, resource packs, shader packs, client defaults.
  <name>-<ver>-server/         Ready-to-run server folder (mods minus client-only,
                                config, defaultconfigs, kubejs, start script, JVM args).
  <name>-<ver>-server.zip      Same folder, zipped.

How a mod's side is decided (first match wins):
  1. tools/prism/side-overrides.json   {"<jar filename or slug>": "client|server|both"}
  2. Modrinth client_side/server_side (cached in .cache/sides-cache.json;
     --refresh re-queries). server_side == "unsupported" -> client-only.
  3. Anything not on Modrinth -> "both".
Only "client" mods are left out of the server. The client pack keeps every mod,
because singleplayer runs an integrated server that needs the server-side mods too.
"""
import argparse, hashlib, json, os, shutil, sys, tomllib, urllib.parse, urllib.request, zipfile

HERE = os.path.dirname(os.path.abspath(__file__))          # tools/prism
REPO = os.path.dirname(os.path.dirname(HERE))
INST = os.environ.get("PRISM_INSTANCE", os.path.expanduser("~/.local/share/PrismLauncher/instances/Create- JustTheBeginning"))
GAME = os.path.join(INST, "minecraft")
MODS = os.path.join(GAME, "mods")
DIST = os.path.join(REPO, "dist")
MC, LOADER, LOADER_VER = "1.21.1", "neoforge", "21.1.268"
UA = {"User-Agent": "modpack-builder/1.0", "Content-Type": "application/json"}

# Copied into both packs when present (paths relative to minecraft/).
COMMON_DIRS = ["config", "defaultconfigs", "kubejs"]
# Client pack only.
CLIENT_DIRS = ["resourcepacks", "shaderpacks"]
CLIENT_SKIP_IN_CONFIG = set()  # e.g. {"essential"} to keep personal state out


def safe_url(u):
    """Percent-encode spaces and the like (Modrinth file names can contain them); strict
    installers such as the Docker server's reject raw spaces. Already-encoded URLs are unchanged."""
    return urllib.parse.quote(u, safe=":/?#[]@!$&'()*+,;=%~")


def api(path, body=None):
    req = urllib.request.Request("https://api.modrinth.com/v2" + path,
                                 data=json.dumps(body).encode() if body else None,
                                 headers=UA, method="POST" if body else "GET")
    return json.load(urllib.request.urlopen(req, timeout=60))


def hashes(path):
    data = open(path, "rb").read()
    return hashlib.sha1(data).hexdigest(), hashlib.sha512(data).hexdigest(), len(data)


def load_sides(jars, refresh):
    cache_p = os.path.join(REPO, ".cache", "sides-cache.json")
    os.makedirs(os.path.dirname(cache_p), exist_ok=True)
    cache = json.load(open(cache_p)) if os.path.exists(cache_p) and not refresh else {}
    todo = {sha1: f for f, (sha1, _, _) in jars.items() if sha1 not in cache}
    if todo:
        found = api("/version_files", {"hashes": list(todo), "algorithm": "sha1"})
        pids = sorted({v["project_id"] for v in found.values()})
        projs = {}
        for i in range(0, len(pids), 100):
            for p in api("/projects?ids=" + urllib.parse.quote(json.dumps(pids[i:i + 100]))):
                projs[p["id"]] = p
        for sha1 in todo:
            v = found.get(sha1)
            if not v:
                cache[sha1] = None
                continue
            p = projs[v["project_id"]]
            f = next(x for x in v["files"] if x["hashes"]["sha1"] == sha1)
            cache[sha1] = {"slug": p["slug"], "client": p["client_side"], "server": p["server_side"], "url": f["url"]}
        json.dump(cache, open(cache_p, "w"), indent=1, sort_keys=True)
    return cache


def copy_tree(src, dst, skip=()):
    if not os.path.isdir(src):
        return
    for root, dirs, files in os.walk(src):
        dirs[:] = [d for d in dirs if d not in skip]
        for f in files:
            s = os.path.join(root, f)
            d = os.path.join(dst, os.path.relpath(s, src))
            os.makedirs(os.path.dirname(d), exist_ok=True)
            shutil.copy2(s, d)


def zip_dir(src, out, prefix=""):
    with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as z:
        for root, _, files in os.walk(src):
            for f in files:
                p = os.path.join(root, f)
                z.write(p, os.path.join(prefix, os.path.relpath(p, src)))


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--name", default="CodexForKnowledge")
    ap.add_argument("--version", default="0.1.0")
    ap.add_argument("--refresh", action="store_true", help="re-query Modrinth for mod sides")
    a = ap.parse_args()

    jars = {f: hashes(os.path.join(MODS, f)) for f in sorted(os.listdir(MODS)) if f.endswith(".jar")}
    info = load_sides(jars, a.refresh)
    ov_p = os.path.join(HERE, "side-overrides.json")
    overrides = json.load(open(ov_p)) if os.path.exists(ov_p) else {}

    plan = []
    for f, (sha1, sha512, size) in jars.items():
        m = info.get(sha1)
        side = overrides.get(f) or (m and overrides.get(m["slug"]))
        if not side:
            side = "client" if m and m["server"] == "unsupported" else "both"
        plan.append((f, side, m, sha1, sha512, size))

    os.makedirs(DIST, exist_ok=True)
    base = f"{a.name}-{a.version}"

    # ---------- client .mrpack ----------
    stage = os.path.join(DIST, ".client-stage")
    shutil.rmtree(stage, ignore_errors=True)
    files = []
    for f, side, m, sha1, sha512, size in plan:
        if m:  # Modrinth-hosted: referenced by URL, not bundled
            files.append({"path": f"mods/{f}", "hashes": {"sha1": sha1, "sha512": sha512},
                          "env": {"client": "required", "server": "unsupported" if side == "client" else "required"},
                          "downloads": [safe_url(m["url"])], "fileSize": size})
        else:  # not on Modrinth (e.g. CurseForge-only): bundled in overrides
            dst = os.path.join(stage, "overrides", "mods", f)
            os.makedirs(os.path.dirname(dst), exist_ok=True)
            shutil.copy2(os.path.join(MODS, f), dst)
    for d in COMMON_DIRS:
        copy_tree(os.path.join(GAME, d), os.path.join(stage, "overrides", d), skip=CLIENT_SKIP_IN_CONFIG)
    # Resource/shader packs: Modrinth-hosted ones are referenced by URL (keeps licences
    # like Complementary's, which forbid re-uploading the zip); the rest are bundled.
    for d in CLIENT_DIRS:
        src = os.path.join(GAME, d)
        if not os.path.isdir(src):
            continue
        meta = {}
        for mdir in (src, os.path.join(src, ".index")):
            for t in (os.listdir(mdir) if os.path.isdir(mdir) else []):
                if t.endswith(".pw.toml"):
                    m = tomllib.load(open(os.path.join(mdir, t), "rb"))
                    dl = m.get("download", {})
                    if dl.get("url", "").startswith("https://cdn.modrinth.com/") and dl.get("hash-format") == "sha512":
                        meta[m["filename"]] = (dl["url"], dl["hash"])
        for f in sorted(os.listdir(src)):
            p = os.path.join(src, f)
            if f.startswith(".") or f.endswith(".pw.toml") or not os.path.isfile(p):
                continue
            sha1, sha512, size = hashes(p)
            # Reference by URL only if the local file is still byte-identical to the
            # Modrinth download; locally patched packs (e.g. pack.mcmeta fixes) are bundled.
            if f in meta and meta[f][1] == sha512:
                files.append({"path": f"{d}/{f}", "hashes": {"sha1": sha1, "sha512": sha512},
                              "env": {"client": "required", "server": "unsupported"},
                              "downloads": [safe_url(meta[f][0])], "fileSize": size})
            else:
                dst = os.path.join(stage, "overrides", d, f)
                os.makedirs(os.path.dirname(dst), exist_ok=True)
                shutil.copy2(p, dst)
    copy_tree(os.path.join(HERE, "client-defaults"), os.path.join(stage, "client-overrides"))
    index = {"formatVersion": 1, "game": "minecraft", "versionId": a.version, "name": a.name,
             "summary": "Create-focused NeoForge pack", "files": files,
             "dependencies": {"minecraft": MC, LOADER: LOADER_VER}}
    json.dump(index, open(os.path.join(stage, "modrinth.index.json"), "w"), indent=1)
    mrpack = os.path.join(DIST, base + "-client.mrpack")
    zip_dir(stage, mrpack)
    shutil.rmtree(stage)

    # ---------- server folder + zip ----------
    srv = os.path.join(DIST, base + "-server")
    shutil.rmtree(srv, ignore_errors=True)
    os.makedirs(os.path.join(srv, "mods"))
    for f, side, *_ in plan:
        if side != "client":
            shutil.copy2(os.path.join(MODS, f), os.path.join(srv, "mods", f))
    for d in COMMON_DIRS:
        copy_tree(os.path.join(GAME, d), os.path.join(srv, d))
    copy_tree(os.path.join(REPO, "server", "standalone"), srv)
    for sh in ("start.sh",):
        p = os.path.join(srv, sh)
        if os.path.exists(p):
            os.chmod(p, 0o755)
    zip_dir(srv, os.path.join(DIST, base + "-server.zip"), prefix=base + "-server")

    client_only = sorted(f for f, s, *_ in plan if s == "client")
    report = os.path.join(DIST, base + "-sides.txt")
    with open(report, "w") as r:
        for f, side, m, *_ in sorted(plan, key=lambda x: (x[1], x[0].lower())):
            r.write(f"{side:7} {'modrinth' if m else 'bundled ':8} {f}\n")
    print(f"mods: {len(plan)} total, {len(client_only)} client-only, {len(plan) - len(client_only)} on server")
    print("client-only:", ", ".join(client_only))
    print("wrote", mrpack)
    print("wrote", srv, "(+ .zip)")
    print("wrote", report)


if __name__ == "__main__":
    sys.exit(main())
