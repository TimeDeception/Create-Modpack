# Chapters (release plan)

**1.0 = Chapter One plus the opening of Chapter Two** (decided 2026-12-21; Chapter Two opening added 2026-12-25): Create plus 20 key mods. Its quests and rewards go up to **Uncommon** knowledge. Each later chapter update adds new Codices, recipes and quests for advanced machines and energy, so players get stronger and can explore and mine further.

## Chapters ↔ tiers ↔ world tiers (proposal)

| Chapter | Release | Knowledge tiers it teaches | Apotheosis world tier it's balanced for | Theme |
|---|---|---|---|---|
| **One: Foundations** | 1.0 | Common → **Uncommon** | Haven → Frontier | Create basics, clean energy, storage, small trade, gear |
| Two: Industry | opening in 1.0; rest 1.1 / 2.0 | **Rare** | Ascent | Advanced machines and energy grids, refining, bigger automation |
| Three: Frontier | next | **Epic** | Summit | Exploration and mining: aircraft, deep resources, defence |
| Four: Pinnacle | next | **Mythic** | Pinnacle | Endgame tech, mastery capstones |
| **Five: Sudo** | after the endgame | **Sudo** (red) | Beyond Pinnacle | Over-powered post-endgame content: what you build after "finishing" the pack |

## Locking outside the current chapter (decided 2026-12-21)

All mods are installed from 1.0, but **a mod that Chapter One doesn't cover is locked as a whole** until its chapter:
- **Lock:** an AStages mod-wide restriction, stage `chapter/<n>/<mod>`.
- **Submodule exceptions:** submodules unlock only their intro items (for example, Integrated Dynamics storage), by granting narrower stages through their Codex.
- **Chapter updates:** each update lifts the next chapter's mod locks for players who reach it.

Libraries and quality-of-life or client mods (EMI, Jade, graves, minimap) are never locked.

**How it's built (Milestone 4):**
- **Chapter files:** `data/codexforknowledge/codexforknowledge/chapter/{one..five}.json` list each chapter's mods. A pack can override them with the same id.
- **Current chapter:** set in the SERVER config, `config/codexforknowledge-server.toml` → `currentChapter` (default 1).
- **Testing or admin bypass:** `/astages add <player> codex.chapter.2` lifts Chapter 2's locks for that player.
- **Per player (1.0.0):** completing the Chip grants `codex.chapter.2` automatically (`chapter/ChapterGate.java`).

## Chapter One progress

| Part | Status |
|---|---|
| Getting Started (10 quests) | done: `quests/00_getting_started.toml` |
| **Create Core** (13 quests, 5 knowledge entries) | done: `quests/10_create_core.toml`, `knowledge/create/*.json` |
| Bonus: What's that Recipe?? (7 quests, 2 reward tables) | done: `quests/90_whats_that_recipe.toml` |
| **Submodule 1: Storage Network** (Create + Integrated Dynamics, 5 quests) | done: entries `integrateddynamics/menril` (taught by the ID guide) and `storage_network`; menril materials open even though ID is chapter-locked |
| **Submodule 2: First Electricity** (Create + Crafts & Additions, 5 quests) | done: entry `createaddition/electricity` (alternator, motor, accumulator, connectors, spools); opens after Crafting at Scale |
| **Submodule 3: Clean Power** (Create + New Age, 6 quests) | done: `create_new_age/clean_power` (Uncommon: basic motors, generator coil, brushes, solar heating, Stirling engine, basic energiser) and `advanced_power` (Rare, locked until a later chapter: advanced/reinforced machines, reactor) |
| **Submodule 6: The Mint** (Create + Numismatics, 5 quests) | done: coins are pressed with Create (CoinCraft); the Banking Guide teaches `numismatics/banking` (vendor, depositors, bank terminal, blaze banker, salepoint) |
| **Submodule 7: Open a Shop** (Create + Marketplace, 2 quests) | done: `create_marketplace/shops` (Registration Book) |
| **Submodules 4–5, 8–18** (Smart Storage, Pack for the Road, Enchanting Line, Gear Forging, Gear That Grows, Artifice, Farm Automation, Candy Shop, First Flight, Clockwork Implants, Fluids and Dyes, Create Builder, Out and About) | done: `quests/25`–`37`, one Uncommon entry each (Clockware also has a Rare masterwork entry). Apotheosis, Bonded and Enchantment Industry are taught by their own guides. Found artifacts always work; only crafting them needs the Codex |
| **Submodule 19: The Network** (CC: Tweaked + Radiologistics + Link Tablet, 7 quests, Milestone 17) | done: `quests/39_sub_network.toml`, entry `computercraft/network` (Uncommon: basic computers, modems, pocket computer, redstone link bridge); the rest of CC: Tweaked stays Chapter Two |
| **The Apiary** (Create + Productive Bees, 8 quests, 1.0.0) | done: `quests/17_sub_apiary.toml`, opens at the stone pickaxe and is optional (not in Eight Paths, not in the Chip). Entries `productivebees/beekeeping` (Common) and `apiary` (Uncommon: advanced hives, expansion boxes, centrifuge, bottler, catcher, incubator, gene indexer, honey generator). Create mills and crushes metal combs into crushed ore (`recipe/bees/`). The gene path has no quests: six hidden advancements (`advancement/apiary/secret/`, `bees/ApiarySecrets.java`) |
| **Mastery** (82 quests) | done: `quests/40_mastery.toml`. Ranks for 20 mods with B4 coin rewards plus skill points; **Eight Paths** (any 8 of 18 submodules) → **Foundations Laid** (goal: Chapter One complete) |
| **Chapter Two opening** (1.0.0, Milestone 18: 23 quests, 5 Rare entries) | done: `quests/50`–`54`. Plus **Industrial Apiary** (`quests/55_c2_apiary.toml`, 7 quests, Rare `productivebees/industrial_apiary`: powered and heated centrifuges, breeding chamber; steel, menril, fluxite and energite bees). Opens per player when their Chip is complete. Oritech first machines, TFMG steel, Integrated Dynamics logic and autocrafting, CC: Tweaked advanced computing. `oritech/heavy_industry` and `tfmg/petrochemicals` (Epic) keep the rest locked for Chapter Three |

All 18 submodules are written. The Apiary (Productive Bees) is an optional extra chapter beside them. In the quest book they're named **mod: what it covers**, e.g. "Integrated Dynamics: Early Storage Network" or "Stuff 'N Additions: Jetpacks, Drills & Drones". Rank quests moved out of the submodule chapters into Mastery.

Create Core entries:
- **Kinetics Basics** (Common): the gateway that submodule Codices require. Taught by the first Create quest.
- **Brass Working** (Uncommon): brass casing, funnels, tunnels, smart chute and fluid pipe, speed controller, sequenced gearshift, stockpile switch, content observer, display link and board, elevator pulley, redstone link.
- **Mechanical Crafting**, **Deployers** (deployer, mechanical arm, brass hand) and **Trains** (track, station, signal, observer, controls, schedule, railway casing): each Uncommon, each requires Brass Working.

The Codex books come from quests: The Brass Age → Brass Working; reading it → Mechanical Crafting and Deployers; Precision → Trains. Mastery quests: Apprentice (25%: 1 cog, 1 skill point) and Journeyman (50%: 1 crown, 2 skill points).

## Chapter One: Create core + submodules

Survival in 1.0 is **Chapter One** only. It is Create, plus **submodules** that introduce other mods through what they let you build *with* Create (decided 2026-12-21).

- **Core: Create.** Its own Codices and quests, from Common up to Uncommon.
- **Submodule = "Create + X: a machine use case".** Each submodule has:
  - its own quest sub-chapter, with hints and rewards
  - intro Codex knowledge for mod X, at Common and Uncommon
  - one or two machines built from Create plus X

  Deeper content from X (Rare and up) belongs to later chapters.

| # | Submodule | Machine / use case | Guide = first Codex? |
|---|---|---|---|
| 1 | **Create + Integrated Dynamics:** early storage | Belts and funnels feed an Integrated Dynamics storage network with a terminal | yes |
| 2 | Create + Crafts & Additions: first electricity | Rolling mill, alternator and charging station from rotational power | Codex |
| 3 | Create + New Age: clean power | Motors, energiser, solar heating | Codex |
| 4 | Create + Sophisticated Storage | Compacting and upgrades through the Create integration add-on | Codex |
| 5 | Create + Sophisticated Backpacks | Backpacks on contraptions (integration add-on) | Codex |
| 6 | Create + Numismatics: the mint | Pressing coins, then vendors and banking | yes |
| 7 | Create + Marketplace: open a shop | Registered shops and the market board (feeds companies, Milestone 11) | Codex |
| 8 | Create + Enchantment Industry: enchanting line | Automated XP and enchanting | yes |
| 9 | Create + Apotheosis: gear forging | Create-made gear meets affixes, gems and world tiers | yes |
| 10 | Create + Bonded: gear that grows | Create tools that level with use | yes |
| 11 | Create + Artifacts | Artifact crafting and merging through Create processing | Codex |
| 12 | Create + Slice & Dice: farm automation | Automatic slicing and harvesting lines | Codex |
| 13 | Create + Confectionery: food line | Candy and food production (food effects, decision D6) | Codex |
| 14 | Create + Stuff 'N Additions: first flight | Jetpacks and brass tools | Codex |
| 15 | Create + Clockware | Clockwork gear (kept by request) | Codex |
| 16 | Create + Dragons Plus: fluids and dyes | Fluid handling and dye lines | Codex |
| 17 | Create + Deco, Encased, Connected, Copycats+, Factory | Building and early automation blocks, grouped as one "Create Builder" submodule | Codex |
| 18 | **Create + Aeronautics & Offroad: transportation** | Basics of Create Aeronautics flying contraptions and Offroad ground vehicles. Its quests mostly **reward exploring**: visit biomes, find structures, travel distances | Codex |

**Later chapters** go deeper into the same mods and add the industrial ones:
- **Two:** Oritech, TFMG, Power Grid, Create Nuclear, deeper Integrated Dynamics, CC: Tweaked.
- **Three:** advanced aircraft (beyond the Chapter One transport basics), cannons, Create: Defensive, Gunsmithing, Radar.
- **Five (Sudo):** over-powered post-endgame tiers across all mods, including the gadget upgrades below.

## Chapter Five: Sudo gadgets (design input, 2026-12-21)

**Atlas upgrades.** The starter Atlas (Map Atlases, worn in its own Curios **Atlas slot**) grows into a **live radar map**:

| Upgrade | What it adds | Likely building blocks in the pack |
|---|---|---|
| Radar | Live entity and contraption tracking on the minimap | Create Radar, Map Atlases mob radar |
| Network link | Shows and controls a storage or logic network remotely | Integrated Dynamics, Integrated Terminals |
| Machine interactions | Read status of, and toggle, linked machines from the map | Create / Clockware redstone links, CC: Tweaked |
| Remote storage | Open linked storage from anywhere | Integrated Terminals, Sophisticated Storage |

**Clockware × Oritech cybernetics.** The upgrades come as **tech items**, gadgets or augments, for Clockware's clockwork gear and Oritech's cybernetic augments. They should be **interchangeable and combinable**: a Clockware gadget and an Oritech augment that do the same job are the same tier of upgrade and can be combined into one hybrid gadget.

Open (decision D7, before Chapter Five work starts):
- Does the Codex mod add its own "gadget" items that wrap both systems, or just recipes linking Clockware and Oritech items?
- Is the radar map our own screen, or Map Atlases' screen with markers added?

Recipe counts (scanned 2026-12-21):

| Mod | Recipe files |
|---|---|
| Create | 1,915 |
| Create Deco | 1,569 |
| Create: Defensive | 1,477 |
| Oritech | 975 |
| TFMG | 605 |
| Create Encased | 563 |
| Sophisticated Storage | 357 |
| Integrated Dynamics | 300 |
| Create: Connected | 275 |
