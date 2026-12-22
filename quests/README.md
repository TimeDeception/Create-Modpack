# Quest specs

Each `*.toml` file here is one FTB Quests chapter. `python3 tools/gen_quests.py` turns them into FTB's files in the Prism instance (`minecraft/config/ftbquests/quests/`). Then `python3 tools/sync_from_prism.py` copies them into the pack.

- **Keys:** keep them stable. Each object's FTB id is derived from its chapter and quest keys, so renaming a key resets that quest for players.
- **Hand-made content is kept:** quests and chapters you make in the in-game editor are left alone. Only generated objects are rewritten, and generated objects get overwritten on the next run, so edit them here, not in game.
- **Codex tags:** `codex/...` tags are documented in `docs/QUESTS.md`.

```toml
[chapter]
key = "getting_started"          # a-z 0-9 _ ; also the file name
title = "Getting Started"
subtitle = "One line under the title"
icon = "minecraft:compass"
order = 0                        # position in the chapter list

[[quests]]
key = "suit_up"
title = "Suit Up"
subtitle = "optional line"
description = ["Paragraph one.", "", "Paragraph two."]
icon = "minecraft:iron_chestplate"
x = 6.5                          # grid position
y = 1
depends = ["hardware", "other_chapter:quest_key"]
optional = true                  # not needed to complete the chapter
tags = ["codex/mod/create"]
tasks = [
  { type = "advancement", advancement = "minecraft:story/obtain_armor" },
  { type = "item", item = "create:andesite_alloy", count = 4 },
  { type = "biome", biome = "#minecraft:is_forest", title = "A forest" },
  { type = "structure", structure = "#minecraft:village" },
  { type = "kill", entity = "minecraft:zombie", count = 5 },
  { type = "dimension", dimension = "minecraft:the_nether" },
  { type = "checkmark" },
  { type = "custom", tags = ["codex/mastery/create/25"], title = "Create: Apprentice" },
]
rewards = [
  { type = "xp", amount = 50 },
  { type = "xp_levels", amount = 2 },
  { type = "item", item = "minecraft:map", count = 8 },
  { type = "custom", tags = ["codex/book/create/kinetics_basics"], title = "Codex: Kinetics Basics" },
  { type = "command", command = "/say hi {p}" },
]
```

## Layout and look (automatic)

The generator places and styles every quest, so all chapters read the same way:

- **Layout:** left to right. A quest's column is its dependency depth; quests in a column are centred and ordered by where their parents sit, to keep lines from crossing. Mastery checks sit on a track above the main path. Set `x`/`y` on a quest only to fine-tune it.
- **Shapes:**
  - The **chapter's entry quest** (no dependency inside the chapter) is drawn larger.
  - **Hexagon:** a Codex or knowledge step (a `codex/knows/` task, or a Codex/teach reward).
  - **Octagon:** a mastery rank.
  - **Square:** optional.
  - **Rounded square:** repeatable.
  - **Diamond:** a `goal = true` milestone.
  - Set `shape`/`size` on a quest to override any of these.
- **Groups:** `_groups.toml` defines the folders in the chapter list (in order). A chapter joins one with `group = "<key>"`. Chapters without a group show at the top. Groups made in the in-game editor are kept.

## More fields

- **`stat` task:** `{ type = "stat", stat = "minecraft:walk_one_cm", value = 200000 }` (any `minecraft:custom` statistic).
- **Item components on a reward:** `components = { "patchouli:book" = "apotheosis:apoth_chronicle" }`, e.g. to hand out a Patchouli guide.
- **`min_deps = N`:** the quest opens when any N of its dependencies are done (FTB `min_required_dependencies`).
- **Check ids:** `python3 tools/check_entries.py` checks every item and recipe in the knowledge entries and every item in these specs against the instance's mod jars.
- **Check on a real server too:** after a full-pack server boot and clean stop, any item FTB couldn't find is saved as `ftbquests:missing_item`. To list them: `grep -rho '"ftbquests:missing_item": "[^"]*"' config/ftbquests/quests | sort | uniq -c`. `check_entries.py` can't catch everything this way finds: an item model in a jar doesn't prove the item exists. Bonded's "field guide", for example, is really a Patchouli book.
- **Ids:** the generator keeps every id between 2 and 7FFFFFFFFFFFFFFF. FTB reads ids as signed numbers and silently replaces bigger ones with random ids on every load.
- **`&` in text:** FTB reads `&` as a formatting code, so the generator writes every literal `&` as `\&`. Write a plain `&` in specs.
