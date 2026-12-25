#!/usr/bin/env python3
"""Generate FTB Quests chapters from the TOML specs in quests/ (decision A5).

    python3 tools/gen_quests.py [--instance PATH] [--check]

Writes <instance>/minecraft/config/ftbquests/quests/chapters/<key>.snbt and merges titles/descriptions into
lang/en_us.snbt. IDs are derived from the spec keys (sha1), so regenerating keeps every player's progress, and
only objects this tool generated are replaced: chapters and quests made by hand in the editor are left alone.
--check only validates the specs.

Spec format: see quests/README.md.
"""
import argparse, hashlib, json, os, re, sys, tomllib

REPO = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SPECS = os.path.join(REPO, "quests")
DEFAULT_INSTANCE = os.environ.get("PRISM_INSTANCE", os.path.expanduser("~/.local/share/PrismLauncher/instances/Create- JustTheBeginning"))
KEY = re.compile(r"^[a-z0-9_]+$")
TASK_TYPES = {"checkmark", "item", "advancement", "biome", "structure", "custom", "kill", "dimension", "stat"}
REWARD_TYPES = {"item", "xp", "xp_levels", "custom", "command", "random"}


def oid(*parts):
    """Stable 16-hex FTB id from spec keys.

    FTB parses ids with the signed Long.parseLong(hex, 16): an id of 8000000000000000 or more fails to parse, and FTB
    silently replaces it with a random id on every load (breaking lang titles, groups and references). So the top bit
    is always cleared; ids that were already below it are unchanged. 0 and 1 are reserved by FTB.
    """
    v = int(hashlib.sha1(("codexforknowledge:" + "/".join(parts)).encode()).hexdigest()[:16], 16) & 0x7FFF_FFFF_FFFF_FFFF
    return f"{max(v, 2):016X}"


def check_id(hex_id, where):
    """Every id written must be one FTB keeps (see oid)."""
    v = int(hex_id, 16)
    if not 2 <= v < (1 << 63):
        raise ValueError(f"{where}: id {hex_id} is outside FTB's range (must be 2..7FFFFFFFFFFFFFFF)")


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


def ftb_text(v):
    """FTB reads '&' as a formatting code: a literal '&' must be written '\\&' (applied to every generated text)."""
    if isinstance(v, list):
        return [ftb_text(x) for x in v]
    return re.sub(r"(?<!\\)&", r"\\&", v) if isinstance(v, str) else v


def snbt_key(k):
    """Bare keys may use [A-Za-z0-9._+-]; anything else (e.g. a component id like patchouli:book) is quoted."""
    return k if re.fullmatch(r"[A-Za-z0-9._+-]+", k) else json.dumps(k)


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
        return "{\n" + "\n".join(f"{inner}{snbt_key(k)}: {snbt(x, indent + 1)}" for k, x in v.items()) + "\n" + pad + "}"
    raise TypeError(type(v))


def parse_lang(text):
    """Minimal reader for FTB's lang/en_us.snbt: { key: "str" | ["a", "b"] }."""
    out = {}
    for m in re.finditer(r'^\s*([A-Za-z0-9_.]+):\s*(\[[^\]]*\]|"(?:[^"\\]|\\.)*")\s*$', text, re.M | re.S):
        out[m.group(1)] = m.group(2)
    return out


# --- spec -> FTB objects ------------------------------------------------------------------------------------
def item(spec, count=1, components=None):
    d = {"count": count, "id": spec}
    if components:
        d["components"] = dict(components)
    return d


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
    elif typ == "stat":
        d["stat"] = t["stat"]  # a minecraft:custom stat, e.g. minecraft:walk_one_cm
        d["value"] = t["value"]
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
        d["item"] = item(r["item"], r.get("count", 1), r.get("components"))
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


def style(q, entry):
    """Consistent look (quests/README.md): explicit shape/size in the spec always win."""
    tags = [t for task in q.get("tasks", []) for t in task.get("tags", [])]
    rtags = [t for r in q.get("rewards", []) for t in r.get("tags", [])]
    shape, size = None, None
    if any(t.startswith("codex/mastery/") for t in tags):
        shape = "octagon"
    elif any(t.startswith("codex/knows/") for t in tags) or any(t.startswith(("codex/book/", "codex/teach/")) for t in rtags):
        shape = "hexagon"
    elif q.get("repeatable"):
        shape = "rsquare"
    elif q.get("optional"):
        shape = "square"
    if q.get("goal"):
        shape, size = "diamond", 1.25
    if entry:
        size = 1.5
    return q.get("shape", shape), q.get("size", size)


COL, ROW = 2.0, 1.75  # grid spacing in quest-book units (entry quests are 1.5 wide)


def is_side(q):
    """Mastery checks sit on a track above the main path (optional quests stay in the flow, drawn square)."""
    return any(
        t.startswith("codex/mastery/") for task in q.get("tasks", []) for t in task.get("tags", []))


def auto_layout(qs):
    """Left-to-right layout: column = dependency depth, rows centred and ordered by parents (fewer crossings).
    A quest with x/y in its spec keeps them (fine-tuning)."""
    by_key = {q["key"]: q for q in qs}
    depth = {}

    def d(k, seen=()):
        if k in depth:
            return depth[k]
        assert k not in seen, f"dependency cycle at {k}"
        internal = [x for x in by_key[k].get("depends", []) if ":" not in x]
        depth[k] = 1 + max((d(x, seen + (k,)) for x in internal), default=-1)
        return depth[k]

    pos = {}
    main = [q for q in qs if not is_side(q)]
    for col in sorted({d(q["key"]) for q in main}):
        column = [q for q in main if d(q["key"]) == col]

        def parent_y(q):
            ys = [pos[x][1] for x in q.get("depends", []) if x in pos]
            return sum(ys) / len(ys) if ys else 0

        column.sort(key=lambda q: (parent_y(q), qs.index(q)))
        n = len(column)
        for i, q in enumerate(column):
            pos[q["key"]] = (col * COL, (i - (n - 1) / 2) * ROW)
    top = min((y for _, y in pos.values()), default=0) - 1.5 * ROW
    used = set()
    for q in (q for q in qs if is_side(q)):
        col = max(d(q["key"]), 1)
        while col in used:
            col += 1
        used.add(col)
        pos[q["key"]] = (col * COL, top)
    return {k: (by_key[k].get("x", x), by_key[k].get("y", y)) for k, (x, y) in pos.items()}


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
    layout = auto_layout(spec.get("quests", []))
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
        x, y = layout[qk]
        d = {"id": qid, "x": D(x), "y": D(y)}
        if q.get("icon"):
            d["icon"] = item(q["icon"])
        entry = not any(":" not in dep for dep in q.get("depends", []))  # no dependency inside this chapter
        shape, size = style(q, entry)
        if shape:
            d["shape"] = shape
        if size:
            d["size"] = D(size)
        if deps:
            d["dependencies"] = deps
        if q.get("optional"):
            d["optional"] = True
        if q.get("min_deps"):
            # "any N of these dependencies" (FTB min_required_dependencies)
            assert q["min_deps"] <= len(deps), f"{ck}/{qk}: min_deps > dependencies"
            d["min_required_dependencies"] = q["min_deps"]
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
        "group": oid("group", c["group"]) if c.get("group") else "",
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


def build_groups(lang):
    """quests/_groups.toml -> chapter_groups entries (ordered). Titles go to lang chapter_group.<id>.title."""
    path = os.path.join(SPECS, "_groups.toml")
    if not os.path.exists(path):
        return []
    out = []
    for g in tomllib.load(open(path, "rb")).get("groups", []):
        gid = oid("group", g["key"])
        entry = {"id": gid}
        if g.get("icon"):
            entry["icon"] = item(g["icon"])
        out.append(entry)
        lang[f"chapter_group.{gid}.title"] = g["title"]
    return out


def split_top_level(list_body):
    """Split the inside of an SNBT list into its top-level { ... } elements (keeps hand-made groups intact)."""
    parts, depth, start = [], 0, None
    for i, ch in enumerate(list_body):
        if ch == "{":
            if depth == 0:
                start = i
            depth += 1
        elif ch == "}":
            depth -= 1
            if depth == 0 and start is not None:
                parts.append(list_body[start:i + 1])
    return parts


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--instance", default=DEFAULT_INSTANCE)
    ap.add_argument("--check", action="store_true")
    a = ap.parse_args()
    built, generated_lang, chapter_ids, all_tables = [], {}, set(), []
    for f in sorted(os.listdir(SPECS)):
        if f.endswith(".toml") and not f.startswith("_"):
            spec = tomllib.load(open(os.path.join(SPECS, f), "rb"))
            ck, chapter, lang, tables = build_chapter(spec, chapter_ids)
            built.append((ck, chapter))
            all_tables += tables
            generated_lang.update(lang)
    groups = build_groups(generated_lang)

    def ids_in(v, where):
        if isinstance(v, dict):
            for k, x in v.items():
                if k == "id" and isinstance(x, str) and re.fullmatch(r"[0-9A-F]{16}", x):
                    check_id(x, where)
                elif k == "dependencies":
                    for dep in x:
                        check_id(dep, where + " dependency")
                else:
                    ids_in(x, where)
        elif isinstance(v, list):
            for x in v:
                ids_in(x, where)

    for ck, chapter in built:
        ids_in(chapter, ck)
    ids_in(groups, "chapter groups")
    for t in all_tables:
        ids_in(t, "reward table")
    print(f"{len(built)} chapters, {sum(len(c['quests']) for _, c in built)} quests, {len(all_tables)} reward tables, "
          f"{len(groups)} chapter groups valid")
    if a.check:
        return
    qdir = os.path.join(a.instance, "minecraft", "config", "ftbquests", "quests")
    os.makedirs(os.path.join(qdir, "chapters"), exist_ok=True)
    for ck, chapter in built:
        open(os.path.join(qdir, "chapters", ck + ".snbt"), "w").write(snbt(chapter) + "\n")
    os.makedirs(os.path.join(qdir, "reward_tables"), exist_ok=True)
    for tk, table in all_tables:
        open(os.path.join(qdir, "reward_tables", tk + ".snbt"), "w").write(snbt(table) + "\n")
    # Chapter groups: ours first (in order), then any made in the editor.
    groups_path = os.path.join(qdir, "chapter_groups.snbt")
    ours_ids = {g["id"] for g in groups}
    kept = []
    if os.path.exists(groups_path):
        text = open(groups_path).read()
        body = text[text.find("[") + 1:text.rfind("]")] if "[" in text else ""
        kept = [blk for blk in split_top_level(body) if not any(f'"{i}"' in blk for i in ours_ids)]
    inner = [snbt(g, 2) for g in groups] + [blk.strip() for blk in kept]
    open(groups_path, "w").write("{\n\tchapter_groups: [\n" + "\n".join("\t\t" + x for x in inner) + "\n\t]\n}\n")
    # Lang: keep every existing key that isn't ours, then add ours.
    lang_path = os.path.join(qdir, "lang", "en_us.snbt")
    os.makedirs(os.path.dirname(lang_path), exist_ok=True)
    existing = parse_lang(open(lang_path).read()) if os.path.exists(lang_path) else {}
    ours = set(generated_lang)
    # Keep other keys only while their object still exists somewhere in the quest files (editor-made content);
    # keys of objects that are gone (e.g. ids FTB used to re-roll) are dropped.
    live = set()
    for root, _, files in os.walk(qdir):
        for f in files:
            if f.endswith(".snbt") and not root.endswith("lang"):
                live |= set(re.findall(r"\b[0-9A-F]{16}\b", open(os.path.join(root, f)).read()))

    def alive(key):
        m = re.match(r"[a-z_]+\.([0-9A-F]{16})\.", key)
        return m is None or m.group(1) in live

    lines = [f"\t{k}: {v}" for k, v in sorted(existing.items()) if k not in ours and alive(k)]
    lines += [f"\t{k}: {snbt(ftb_text(v), 1)}" for k, v in sorted(generated_lang.items())]
    open(lang_path, "w").write("{\n" + "\n".join(lines) + "\n}\n")
    print(f"wrote {len(built)} chapter files, {len(all_tables)} reward tables and {len(ours)} lang entries into {qdir}")


if __name__ == "__main__":
    sys.exit(main())
