# Chapters (release plan)

**1.0 = Chapter One plus the opening of Chapter Two** (decided 2026-12-21; Chapter Two opening added 2026-12-25): Create plus 20 key mods. Its quests and rewards go up to **Uncommon** knowledge. Each later chapter update adds new Codices, recipes and quests for advanced machines and energy, so players get stronger and can explore and mine further.

## Chapters ↔ tiers ↔ world tiers (proposal)

| Chapter | Release | Knowledge tiers it teaches | Apotheosis world tier it's balanced for | Theme |
|---|---|---|---|---|
| **One: Foundations** | 1.0 | Common → **Uncommon** (Rare and Epic add-on Codices can be found) | Haven → Frontier | All of base Create and Create Aeronautics, every form of Create power, and every Create add-on behind its own Codex; storage, trade, gear |
| Two: Industry | opening in 1.0; rest 1.1 / 2.0 | **Rare** | Ascent | Smarter, more logical machines and contraptions: Oritech, Integrated Dynamics logic and autocrafting, CC: Tweaked |
| Three: Frontier | next | **Epic** | Summit | Exploration beyond Create: Immersive Aircraft, Integrated Scripting, deep resources |
| Four: Pinnacle | next | **Mythic** | Pinnacle | Endgame tech, mastery capstones |
| **Five: Sudo** | after the endgame | **Sudo** (red) | Beyond Pinnacle | Over-powered post-endgame content: what you build after "finishing" the pack |

## How locks work (reorganised 2026-12-27)

Three kinds of lock, in this order:

1. **Base Create and Create Aeronautics are open.** No Codex for anything in `create`, `aeronautics`, `simulated` or `offroad`: every power source (hand crank, water wheels, windmills, steam engines, portable engines), andesite to brass, mechanical crafters, deployers, trains and flight. The old Brass Working, Mechanical Crafting, Deployers, Trains, Flight and Wheels Codices are retired.
2. **Every Create add-on is gated by one Codex.** A knowledge entry with `"gates": ["<modid>", ...]` locks those whole mods (AStages mod restriction on the entry's stage, `codexforknowledge/gate/<mod>`) until it is learned. Items another entry teaches, lists as materials or names as a guide stay exempt; ores and world blocks can still be mined. All of them sit in Chapter One: earn the Codex from its quest, or find it (Codex loot from chests and mobs, capped by world tier).
3. **Chapter locks** still lock whole non-Create mods of later chapters (stage `codex.chapter.<n>`) until that chapter opens. Chapter Two opens per player when their Chip is complete.

Never locked: libraries, quality-of-life and client mods (EMI, Jade, graves, minimap), and decoration or convenience Create add-ons (Create Deco, Copycats+, Designed Decor, Prismatic Shine, Oxidized, Create Goggles, Extended Wrenches, Sound of Steam, Clothes, Crowns, Coin Craft, structure and recipe-only packs, compat add-ons).

### Research Table (added 2026-12-28)

The other way to open a locked entry. The table (`codexforknowledge:research_table`, Chapter One quest "Learn by Taking Apart" after Power from Nature) studies one locked item at a time, powered by Create rotation from any touching kinetic block (work = RPM/16 per tick, 400 to finish: 20 s at 16 RPM). The item is destroyed.

- **Each studied item opens for that player on its own**, with its own recipes (gate locks only; an entry's machines count toward research but wait for the entry). AStages locks are server-wide, so the first time anyone studies an item it is split off its mod's gate at runtime into its own lock (`codexforknowledge/studied/<ns>/<path>`, stage `codex.item.<ns>.<path>`), held by everyone who studied it or knows the gating entry. The server remembers studied items (`codexforknowledge_studied_items` saved data), so the split is rebuilt on every reload.
- **Research pool** of an entry: every item of the mods it gates (minus exempt materials and guides) plus its machines. Learning needs 3 different items for Uncommon, 5 Rare, 8 Epic (never more than the pool). Finished research teaches the entry exactly as its Codex does; if prerequisites are missing it completes when they are learned.
- **Hints:** each study reveals two more items: a locked item made from the studied one (often another add-on), then others of the same entry.
- **Printing:** finished research can print its Codex at a turning table for 1 book + 1 ink sac.
- Items of later chapters can't be studied; neither can familiar items.

### Gated Create add-ons

| Codex (entry) | Tier | Gates | Where to earn it |
|---|---|---|---|
| First Electricity (`createaddition/electricity`) | Uncommon | Crafts & Additions | Submodule 2 |
| Clean Power (`create_new_age/clean_power`) | Uncommon | New Age (Advanced Power stays Rare) | Submodule 3 |
| Banking (`numismatics/banking`) | Uncommon | Numismatics (coins stay open as materials) | Submodule 6, Banking Guide |
| Shops (`create_marketplace/shops`) | Uncommon | Marketplace | Submodule 7 |
| Enchanting Line (`create_enchantment_industry/enchanting_line`) | Uncommon | Enchantment Industry | Submodule 8, its handbook |
| Farm Automation (`sliceanddice/farm_automation`) | Uncommon | Slice & Dice | Submodule 12 |
| The Candy Shop (`create_confectionery/candy_shop`) | Uncommon | Confectionery | Submodule 13 |
| First Flight (`create_sa/first_flight`) | Uncommon | Stuff 'N Additions | Submodule 14 |
| Clockwork Implants (`clockware/implants`) | Uncommon | Clockware (Masterwork stays Rare) | Submodule 15 |
| Fluid Logistics (`create_dragons_plus/fluid_logistics`) | Uncommon | Dragons Plus | Submodule 16 |
| Create Builder (`create_connected/builder`) | Uncommon | Create: Connected | Submodule 17 |
| Encased Machines | Uncommon | Create Encased | Create Add-ons |
| Food Factory | Uncommon | Create: Factory, Ultimate Factory | Create Add-ons |
| Odds and Ends | Uncommon | Things and Misc | Create Add-ons |
| Components and Additions | Uncommon | Create: Components and Additions | Create Add-ons |
| Storage Boxes | Uncommon | Create: Storage | Create Add-ons |
| Remote Logistics | Uncommon | Meta Logistics, Santa Logistics | Create Add-ons |
| Power by Light | Uncommon | Create Optical | Create Add-ons |
| Rainbow Compound | Uncommon | Rainbow Compound | Create Add-ons |
| Sensors | Uncommon | Create Sensors | Create Add-ons |
| Backtank Jetpack | Uncommon | Create Jetpack | Create Add-ons |
| Flight Systems | Uncommon | Flight Control, Modern Tech, Stabilized, Ballast, Assembly Line | Create Add-ons |
| Power Grid | Uncommon | Power Grid, Power Components | Create Add-ons |
| Hypertubes | Uncommon | Create Hypertube | Create Add-ons |
| Radars | Uncommon | Create: Radars | Create Add-ons |
| Steel (`tfmg/steel`) | Rare | TFMG (Oil and Engines stays Epic) | TFMG: Steel (now a Chapter One chapter) |
| Perpetual Engines | Rare | Fantasizing Again | Create Add-ons |
| Artillery | Rare | Big Cannons, CBC Advanced Technology, Ambush | Create Add-ons |
| Defenses | Rare | Create: Defensive | Create Add-ons |
| Gunsmithing | Rare | Create: Gunsmithing | Create Add-ons |
| Nuclear Reactor | Rare | Create Nuclear | Create Add-ons |
| Nuclear Tech | Epic | Create Nuclear Tech | Create Add-ons (after the reactor) |

Uncommon Codices drop from the first world tier (Haven), Rare from Frontier, Epic from Ascent.

**How it's built:**
- **Chapter files:** `data/codexforknowledge/codexforknowledge/chapter/{one..five}.json` list each chapter's mods. A pack can override them with the same id.
- **Gates:** the `gates` field of a knowledge entry (`knowledge/KnowledgeEntry.java`); enforced in `integration/astages/AStagesCompat.java`, shown in EMI through `knowledge/LockRules.java`.
- **Current chapter:** set in the SERVER config, `config/codexforknowledge-server.toml` → `currentChapter` (default 1).
- **Testing or admin bypass:** `/astages add <player> codex.chapter.2` lifts Chapter 2's locks for that player; `/codex learn` teaches an entry.
- **Per player (1.0.0):** completing the Chip grants `codex.chapter.2` automatically (`chapter/ChapterGate.java`).

## Chapter One progress

| Part | Status |
|---|---|
| Getting Started (10 quests) | done: `quests/00_getting_started.toml` |
| **Create Core** (16 quests, 1 knowledge entry) | done: `quests/10_create_core.toml`. Power: hand crank, water wheel, windmill, Portable Engine (Aeronautics), steam (Full Steam). Brass, crafters, deployers, precision and trains need no Codex |
| **Create Add-ons** (20 quests, 20 gate entries) | done: `quests/16_create_addons.toml`, one quest per add-on Codex (table above) |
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
| **Chapter Two opening** (1.0.0, Milestone 18: 23 quests, 5 Rare entries) | done: `quests/50`–`54` (TFMG: Steel moved to Chapter One on 2026-12-27; Chapter Two's capstone still asks for steel). Plus **Industrial Apiary** (`quests/55_c2_apiary.toml`, 7 quests, Rare `productivebees/industrial_apiary`: powered and heated centrifuges, breeding chamber; steel, menril, fluxite and energite bees). Opens per player when their Chip is complete. Oritech first machines, TFMG steel, Integrated Dynamics logic and autocrafting, CC: Tweaked advanced computing. `oritech/heavy_industry` and `tfmg/petrochemicals` (Epic) keep the rest locked for Chapter Three |

All 18 submodules are written. The Apiary (Productive Bees) is an optional extra chapter beside them. In the quest book they're named **mod: what it covers**, e.g. "Integrated Dynamics: Early Storage Network" or "Stuff 'N Additions: Jetpacks, Drills & Drones". Rank quests moved out of the submodule chapters into Mastery.

Create Core needs only **Kinetics Basics** (Common, known by everyone), the gateway that add-on Codices require. Mastery quests: Apprentice (25%: 1 cog, 1 skill point) and Journeyman (50%: 1 crown, 2 skill points).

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

**Later chapters** add the mods that aren't Create add-ons, and deeper Codices for the ones that are:
- **Two:** smarter and more logical machines: Oritech, deeper Integrated Dynamics (logic, autocrafting), CC: Tweaked.
- **Three:** Immersive Aircraft, Integrated Scripting, deep resources. (Cannons, Defensive, Gunsmithing, Radars, Power Grid, Nuclear and TFMG moved to Chapter One behind their Codices on 2026-12-27.)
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
