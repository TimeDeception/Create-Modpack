#!/usr/bin/env python3
"""Generate FTB Quests chapters from the TOML specs in quests/ (decision A5).

    python3 tools/gen_quests.py [--instance PATH] [--check]

Writes <instance>/minecraft/config/ftbquests/quests/chapters/<key>.snbt and merges titles/descriptions into
lang/en_us.snbt. IDs are derived from the spec keys (sha1), so regenerating keeps every player's progress, and
only objects this tool generated are replaced: chapters and quests made by hand in the editor are left alone.
--check only validates the specs.

Spec format: see quests/README.md.
"""
import argparse, hashlib, os, re, sys, tomllib

REPO = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SPECS = os.path.join(REPO, "quests")
DEFAULT_INSTANCE = os.environ.get("PRISM_INSTANCE", os.path.expanduser("~/.local/share/PrismLauncher/instances/1.21.1"))
KEY = re.compile(r"^[a-z0-9_]+$")
TASK_TYPES = {"checkmark", "item", "advancement", "biome", "structure", "custom", "kill", "dimension"}
REWARD_TYPES = {"item", "xp", "xp_levels", "custom", "command", "random"}


def oid(*parts):
    """Stable 16-hex FTB id from spec keys."""
    h = hashlib.sha1(("codexforknowledge:" + "/".join(parts)).encode()).hexdigest()[:16].upper()
    return h if h.strip("0") else "1" + h[1:]


# --- SNBT writer -------------------------------------------------------------------------------------------
class D(float):
    """A value FTB stores as a double (written with a 'd' suffix)."""


class F(float):
    """A value FTB stores as a float ('f' suffix): reward weights, empty_weight."""


class L(int):
    """A value FTB stores as a long ('L' suffix): random reward table_id."""


def id_as_long(hex_id):
    """FTB stores object references like table_id as the signed 64-bit value of the hex id."""
    v = int(hex_id, 16)
    return L(v - (1 << 64) if v >= (1 << 63) else v)


def snbt(v, indent=0):
    pad, inner = "\t" * indent, "\t" * (indent + 1)
    if isinstance(v, bool):
        return "true" if v else "false"
    if isinstance(v, D):
        return f"{float(v)}d"
    if isinstance(v, F):
        return f"{float(v)}f"
    if isinstance(v, L):
        return f"{int(v)}L"
    if isinstance(v, int):
        return str(v)
    if isinstance(v, float):
        return f"{v}d"
    if isinstance(v, str):
        return '"' + v.replace("\\", "\\\\").replace('"', '\\"') + '"'
    if isinstance(v, list):
        if not v:
            return "[ ]"
        if all(not isinstance(x, (dict, list)) for x in v):
            return "[" + ", ".join(snbt(x) for x in v) + "]"
        return "[\n" + "\n".join(inner + snbt(x, indent + 1) for x in v) + "\n" + pad + "]"
    if isinstance(v, dict):
        if not v:
            return "{ }"
        return "{\n" + "\n".join(f"{inner}{k}: {snbt(x, indent + 1)}" for k, x in v.items()) + "\n" + pad + "}"
    raise TypeError(type(v))


def parse_lang(text):
    """Minimal reader for FTB's lang/en_us.snbt: { key: "str" | ["a", "b"] }."""
    out = {}
    for m in re.finditer(r'^\s*([A-Za-z0-9_.]+):\s*(\[[^\]]*\]|"(?:[^"\\]|\\.)*")\s*$', text, re.M | re.S):
        out[m.group(1)] = m.group(2)
    return out


# --- spec -> FTB objects ------------------------------------------------------------------------------------
def item(spec, count=1):
    return {"count": count, "id": spec}


def build_task(ch, q, i, t, lang):
    typ = t.get("type")
    if typ not in TASK_TYPES:
        raise ValueError(f"{ch}/{q}: unknown task type {typ!r}")
    tid = oid(ch, q, "task", str(i))
    d = {"id": tid, "type": typ}
    if typ == "item":
        d["item"] = item(t["item"], 1)
        d["count"] = t.get("count", 1)
        if t.get("consume"):
            d["consume_items"] = True
    elif typ == "advancement":
        d["advancement"] = t["advancement"]
        d["criterion"] = t.get("criterion", "")
    elif typ == "biome":
        d["biome"] = t["biome"]
    elif typ == "structure":
        d["structure"] = t["structure"]
    elif typ == "kill":
        d["entity"] = t["entity"]
        d["value"] = t.get("count", 1)
    elif typ == "dimension":
        d["dimension"] = t["dimension"]
    if t.get("tags"):
        d["tags"] = list(t["tags"])
    if t.get("title"):
        lang[f"task.{tid}.title"] = t["title"]
    return d


def build_reward(ch, q, i, r, lang, tables=None):
    typ = r.get("type")
    if typ not in REWARD_TYPES:
        raise ValueError(f"{ch}/{q}: unknown reward type {typ!r}")
    rid = oid(ch, q, "reward", str(i))
    d = {"id": rid, "type": typ}
    if typ == "random":
        if tables is None or r["table"] not in tables:
            raise ValueError(f"{ch}/{q}: unknown reward table {r.get('table')!r}")
        d["table_id"] = id_as_long(tables[r["table"]])
    if typ == "item":
        d["item"] = item(r["item"], r.get("count", 1))
    elif typ in ("xp", "xp_levels"):
        d["xp" if typ == "xp" else "xp_levels"] = r["amount"]
    elif typ == "command":
        d["command"] = r["command"]
    if r.get("tags"):
        d["tags"] = list(r["tags"])
    if r.get("title"):
        lang[f"reward.{rid}.title"] = r["title"]
    return d


def build_tables(spec, ck, lang):
    """[[reward_tables]] -> (key -> id, list of FTB reward-table dicts)."""
    ids, out = {}, []
    for t in spec.get("reward_tables", []):
        tk = t["key"]
        assert KEY.match(tk), f"{ck}: bad reward table key {tk!r}"
        tid = oid(ck, "table", tk)
        ids[tk] = tid
        rewards = []
        for i, r in enumerate(t["rewards"]):
            rd = build_reward(ck, "table/" + tk, i, r, lang)
            rd["weight"] = F(r.get("weight", 1))
            rewards.append(rd)
        out.append((tk, {"empty_weight": F(t.get("empty_weight", 0)), "hide_tooltip": False, "id": tid,
                         "loot_size": t.get("loot_size", 1), "rewards": rewards, "use_title": False}))
        lang[f"reward_table.{tid}.title"] = t["title"]
    return ids, out


def build_chapter(spec, chapter_ids):
    c = spec["chapter"]
    ck = c["key"]
    assert KEY.match(ck), f"bad chapter key {ck!r}"
    # "id" adopts a chapter that already exists (made in the editor) instead of deriving a new one.
    cid = c.get("id") or oid(ck)
    lang = {f"chapter.{cid}.title": c["title"]}
    if c.get("subtitle"):
        lang[f"chapter.{cid}.chapter_subtitle"] = [c["subtitle"]]
    table_ids, tables = build_tables(spec, ck, lang)
    quests, keys = [], {q["key"] for q in spec.get("quests", [])}
    for q in spec.get("quests", []):
        qk = q["key"]
        assert KEY.match(qk), f"{ck}: bad quest key {qk!r}"
        qid = oid(ck, qk)
        deps = []
        for dep in q.get("depends", []):
            # "other_quest" (same chapter) or "chapter_key:quest_key"
            dc, dq = dep.split(":", 1) if ":" in dep else (ck, dep)
            if dc == ck and dq not in keys:
                raise ValueError(f"{ck}/{qk}: unknown dependency {dep!r}")
            deps.append(oid(dc, dq))
        d = {"id": qid, "x": D(q.get("x", 0)), "y": D(q.get("y", 0))}
        if q.get("icon"):
            d["icon"] = item(q["icon"])
        if q.get("shape"):
            d["shape"] = q["shape"]
        if q.get("size"):
            d["size"] = D(q["size"])
        if deps:
            d["dependencies"] = deps
        if q.get("optional"):
            d["optional"] = True
        if q.get("repeatable"):
            d["can_repeat"] = True
            if q.get("repeat_cooldown"):
                d["repeat_cooldown"] = q["repeat_cooldown"]
        if q.get("tags"):
            d["tags"] = list(q["tags"])
        d["tasks"] = [build_task(ck, qk, i, t, lang) for i, t in enumerate(q.get("tasks", [{"type": "checkmark"}]))]
        d["rewards"] = [build_reward(ck, qk, i, r, lang, table_ids) for i, r in enumerate(q.get("rewards", []))]
        lang[f"quest.{qid}.title"] = q["title"]
        if q.get("subtitle"):
            lang[f"quest.{qid}.quest_subtitle"] = q["subtitle"]
        if q.get("description"):
            lang[f"quest.{qid}.quest_desc"] = list(q["description"])
        quests.append(d)
    chapter = {
        "default_hide_dependency_lines": False,
        "default_quest_shape": c.get("default_shape", ""),
        "filename": ck,
        "group": "",
        "id": cid,
        "images": [],
        "order_index": c.get("order", 0),
        "progression_mode": c.get("progression", "default"),
        "quest_links": [],
        "quests": quests,
    }
    if c.get("icon"):
        chapter["icon"] = item(c["icon"])
    chapter_ids.add(cid)
    return ck, chapter, lang, tables


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--instance", default=DEFAULT_INSTANCE)
    ap.add_argument("--check", action="store_true")
    a = ap.parse_args()
    built, generated_lang, chapter_ids, all_tables = [], {}, set(), []
    for f in sorted(os.listdir(SPECS)):
        if f.endswith(".toml"):
            spec = tomllib.load(open(os.path.join(SPECS, f), "rb"))
            ck, chapter, lang, tables = build_chapter(spec, chapter_ids)
            built.append((ck, chapter))
            all_tables += tables
            generated_lang.update(lang)
    print(f"{len(built)} chapters, {sum(len(c['quests']) for _, c in built)} quests, {len(all_tables)} reward tables valid")
    if a.check:
        return
    qdir = os.path.join(a.instance, "minecraft", "config", "ftbquests", "quests")
    os.makedirs(os.path.join(qdir, "chapters"), exist_ok=True)
    for ck, chapter in built:
        open(os.path.join(qdir, "chapters", ck + ".snbt"), "w").write(snbt(chapter) + "\n")
    os.makedirs(os.path.join(qdir, "reward_tables"), exist_ok=True)
    for tk, table in all_tables:
        open(os.path.join(qdir, "reward_tables", tk + ".snbt"), "w").write(snbt(table) + "\n")
    # Lang: keep every existing key that isn't ours, then add ours.
    lang_path = os.path.join(qdir, "lang", "en_us.snbt")
    os.makedirs(os.path.dirname(lang_path), exist_ok=True)
    existing = parse_lang(open(lang_path).read()) if os.path.exists(lang_path) else {}
    ours = set(generated_lang)
    lines = [f"\t{k}: {v}" for k, v in sorted(existing.items()) if k not in ours]
    lines += [f"\t{k}: {snbt(v, 1)}" for k, v in sorted(generated_lang.items())]
    open(lang_path, "w").write("{\n" + "\n".join(lines) + "\n}\n")
    print(f"wrote {len(built)} chapter files, {len(all_tables)} reward tables and {len(ours)} lang entries into {qdir}")


if __name__ == "__main__":
    sys.exit(main())
