#!/usr/bin/env python3
"""Check that every item and recipe id in the knowledge entries (and every item in quests/*.toml) exists in the instance's mod jars.

Usage: tools/check_entries.py [--instance PATH]
Reports missing items/recipes and recipe_patterns that match nothing. Exit 1 if anything is missing.
"""
import argparse, fnmatch, glob, io, json, os, re, sys, zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ENTRIES = os.path.join(ROOT, "mod/src/main/resources/data/codexforknowledge/codexforknowledge/knowledge")
DEFAULT = os.path.expanduser("~/.local/share/PrismLauncher/instances/Create- JustTheBeginning")


def jars(z, depth=0):
    yield z
    if depth < 2:
        for n in z.namelist():
            if n.endswith(".jar") and n.startswith("META-INF/jarjar/"):
                yield from jars(zipfile.ZipFile(io.BytesIO(z.read(n))), depth + 1)


def index(mods_dir):
    items, recipes = set(), set()
    for f in glob.glob(os.path.join(mods_dir, "*.jar")):
        try:
            for z in jars(zipfile.ZipFile(f)):
                for n in z.namelist():
                    m = re.match(r"assets/([^/]+)/models/item/(.+)\.json$", n)
                    if m:
                        items.add(f"{m.group(1)}:{m.group(2)}")
                    m = re.match(r"data/([^/]+)/recipes?/(.+)\.json$", n)
                    if m:
                        recipes.add(f"{m.group(1)}:{m.group(2)}")
        except zipfile.BadZipFile:
            pass
    return items, recipes


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--instance", default=DEFAULT)
    a = ap.parse_args()
    items, recipes = index(os.path.join(a.instance, "minecraft/mods"))
    bad = 0
    for path in sorted(glob.glob(os.path.join(ENTRIES, "**/*.json"), recursive=True)):
        rel = os.path.relpath(path, ENTRIES)
        if rel.startswith(("test/", "scribing/")):
            continue
        e = json.load(open(path))
        problems = []
        for key in ("machines", "materials"):
            problems += [f"{key}: {i}" for i in e.get(key, []) if i not in items]
        problems += [f"taught_by: {t['item']}" for t in e.get("taught_by", []) if t["item"] not in items]
        namespaces = {i.split(":")[0] for i in items} | {r.split(":")[0] for r in recipes}
        problems += [f"gates: no items or recipes from mod {m}" for m in e.get("gates", []) if m not in namespaces]
        problems += [f"recipes: {r}" for r in e.get("recipes", []) if r not in recipes]
        problems += [f"recipe_patterns (no match): {p}" for p in e.get("recipe_patterns", [])
                     if not any(fnmatch.fnmatchcase(r, p) for r in recipes)]
        for p in problems:
            print(f"{rel}: {p}")
        bad += len(problems)
    # Quest specs: every item named as an icon, task or reward.
    import tomllib
    for path in sorted(glob.glob(os.path.join(ROOT, "quests", "*.toml"))):
        spec = tomllib.load(open(path, "rb"))
        named = []
        for g in spec.get("groups", []):
            named.append(g.get("icon"))
        named.append(spec.get("chapter", {}).get("icon"))
        for q in spec.get("quests", []):
            named.append(q.get("icon"))
            named += [t.get("item") for t in q.get("tasks", [])]
            named += [r.get("item") for r in q.get("rewards", [])]
        for t in spec.get("reward_tables", []):
            named += [r.get("item") for r in t.get("rewards", [])]
        for i in named:
            if i and not i.startswith("#") and i not in items and not i.startswith("minecraft:"):
                print(f"quests/{os.path.basename(path)}: item {i}")
                bad += 1
    print(f"{bad} problem(s)")
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main())
