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
