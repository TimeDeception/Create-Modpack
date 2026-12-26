# Codex for Knowledge: project blueprint

**Goal:** a NeoForge 1.21.1 mod that turns a 200-mod Create pack into one progression. Players unlock recipes and mod guides by finding, crafting or earning **Codex** books. The quest book gives hints and rewards **mastery** per mod, from 0 to 100%: regular content gives 80% (Master, complete) and challenges the last 20%. Players grow **skills and stats** to keep pace with mobs that scale with **Apotheosis world tiers**.

This document covers architecture and the build order. No feature code exists yet: `mod/` is a clean skeleton that builds.

---

## 1. Systems at a glance

| System | What the player sees | Where it lives | Pack-side tools |
|---|---|---|---|
| **Knowledge** | Recipes and machines are locked until learned; EMI hides locked recipes | `knowledge/` + EMI plugin | Datapack JSON defines what each Codex teaches |
| **Codex books** | Books found in loot, crafted, or rewarded; reading one teaches its entries | `knowledge/CodexItem` + loot modifiers | Loot tables, KubeJS recipes, quest rewards |
| **Mastery** | % per mod, ranks Novice to Master (80%, complete) and Grandmaster (100%, challenges), shown in the quest book | `mastery/` | Weights per mod in JSON |
| **Skills** | Skill points from XP and use; stat and ability upgrades; mix-and-match paths | `skills/` | Skill trees in JSON |
| **World tier link** | Harder tiers drop higher Codex tiers, boost skill XP, unlock quest hints | `integration/apotheosis` | Apotheosis's own tier progression |
| **Economy & companies** | Earn coins by selling and crafting for players and villagers; found a company; buy items and XP | `economy/` + Numismatics integration | Numismatics vendors, Marketplace, commission JSON |
| **Quest book** | Chapters per mod and per path; hints and rewards | FTB Quests (data) + `integration/ftbquests` | FTB Quests editor in game |

The mod supplies **systems and hooks**. The pack supplies **content**: which recipes a Codex teaches, quest text, loot placement. Content stays in data files (`data/*/codexforknowledge/...`, KubeJS, FTB Quests). You can tune it without recompiling.

---

## 1a. Theme and pack-wide rules (design input, 2026-12-21)

- **Solarpunk, with light capitalism and automation.** Progress comes from clean energy, automation (Create) and cooperative trade, not from grinding.
  - Companies and markets exist, but stay small-scale and player-driven (section 1c).
  - Texture and resource pack choices, quest text, Codex art and commission themes follow this tone.
- **Graves, not item scatter.** On death, items go into a grave: **GraveStone Mod** (`gravestone-mod`), plus its Curios add-on so equipped curios are kept too.
  - Installed 2026-12-21.
  - Fits Death affinity (section 1b): dying is part of progression, not a loss of everything.
- **A mod's own guide is its first Codex.** Where a mod ships a guide book, reading it unlocks that mod's first knowledge (recipes, skill hints). Mods without a guide get a Codex book in their place. Inventory: [GUIDES.md](GUIDES.md).
- **Food has effects,** both temporary (buffs while fed) and permanent (lasting bonuses from a varied diet). Approach: decision D6.

## 1b. Progression model (design input, 2026-12-21)

- **Everyone starts with Common.** All Common-tier items and recipes are unlocked by default for every player, whatever their class. A Blacksmith and a Crafter both have every Common recipe from day one.
- **Tiers go up from Common.** From Uncommon upward, players must gather Codex books and knowledge to advance a *technology level* in any direction of the skill tree. Only content tagged Uncommon or higher needs a knowledge entry; untagged content counts as Common, which keeps 200 mods manageable.
- **Classes are chosen later,** not at spawn. Everyone starts in a Common (classless) variant. A class sets **affinities**: a Blacksmith gets more weapon crafting, plus skills that help in fighting. A class shapes what unlocks after Common and how cheaply; it doesn't remove Common access.
- **Skill points come from levelling skills.** Fighting and crafting give XP, which fills the player's *active/selected* skills; levelling a skill grants skill points.
- **Skills are passive.** Stats and bonuses come from the skill tree.
- **Skills hint at classes.** As skill levels grow, the mod points players toward the classes their play style suits: "Your Smithing and Combat suggest the Blacksmith…". Classes unlock from skill thresholds plus their quest.
- **Death is a skill too: Death affinity.** It accumulates when the player **kills mobs** and when the player **dies**. Dying many times is progress, not only a penalty, and it can lead toward death-themed classes.
- **Abilities come from gear,** meaning equipment and enchantments (Apotheosis affixes, gems, enchantments), not from the skill tree.
- **Mobs scale with Apotheosis world tiers.** Players keep up through tiers, skills and gear, following a quest-book path or mixing and matching.

Open questions on this model are tracked in Section 2.

## 1c. Economy and companies (design input, 2026-12-21)

Players earn money by selling and crafting, and spend it on items and XP. Players can **found a company** that earns items and XP through sales and crafting work for **players or villagers**.

| Piece | Already in the pack | Added by the Codex mod |
|---|---|---|
| Currency, bank accounts | Create: Numismatics (6 coins, bank terminal, cards); CoinCraft wallet | Read and charge balances for Codex systems |
| Player-to-player shops | Numismatics **Vendors** and Depositors; **Create: Marketplace** global shop board | Company-owned shops count toward company progress |
| Partners and staff | Numismatics ID cards (shared access to shops) | **Company**: members, a shared account, company level and reputation |
| Selling and crafting for villagers | Vanilla trades (emeralds) | **Commissions**: villager and NPC orders ("craft 16 Andesite Casings") paying coins, skill XP and reputation |
| Buying items and XP | none | Company and guild shops selling supplies, capped skill XP and low-tier Codex pages (D5) |

Commissions also feed the skill system: crafting for an order gives activity XP (Crafting and Smithing), the same as crafting for yourself.

## 2. Decisions to make before Milestone 3

**D1. Recipe gating: decided 2026-12-21. Use AStages** (spike S2 passed: crafting blocked, machine placement blocked, unlocks apply live).

| Layer | Owner |
|---|---|
| What a Codex teaches, tiers, per-player knowledge, team bonus, mastery | Codex mod |
| Blocking vanilla-type crafting (crafting, smelting, smithing, stonecutting, campfire) | AStages recipe restrictions |
| Blocking mod machines (placement and use) | AStages item restrictions. Create machine recipes are gated by gating the machine. |
| "Locked" hints in EMI (recipe overlay, item tooltip) | Codex mod. AStages item locks use `showInRecipeViewer()`, so locked items stay visible |

**Bridge:** each knowledge entry lists the AStages stages it grants. Learning grants them server-side. Milestone 3 starts with the `/astages add` command; it switches to AStages' Java API if one turns out to be published.

**Restrictions are generated from the knowledge data:** pack authors write one JSON per entry, never AStages scripts by hand. A KubeJS script reads the entries the mod exposes and registers the matching AStages restrictions.

**D2. Skills: build or integrate?** I found no NeoForge 1.21.1 build of Pufferfish's Skills on Modrinth. A small data-driven skill system built on Apothic Attributes (already in the pack) is the recommended path (Milestone 7).

**D4. Progression details: decided 2026-12-21.**

| Topic | Decision |
|---|---|
| Tiers | Match Apotheosis rarities: **Common → Uncommon → Rare → Epic → Mythic** (same names and colours as Apotheosis gear). Higher Codex tiers drop at higher world tiers (Haven to Pinnacle). Added 2026-12-21: **Sudo** (red), above Mythic, for Chapter Five's over-powered post-endgame content. |
| Sharing | **Per player, with a team bonus.** Knowledge is personal. If an FTB teammate already knows an entry, learning it is cheaper or faster (exact bonus decided in Milestone 3). |
| Classes | **Unlocked by quest, paid respec, multiclass.** A starter quest chapter introduces classes, and players pick one when ready. Changing later costs an item or XP, and skill points are refunded. A **secondary class** unlocks later at a high mastery rank. |
| Skill XP | **Activity-based.** XP goes to the skill matching the activity (fighting → Combat, smithing → Smithing). Selected skills get a bonus share. |

Still open: how an item's tier is assigned. Options: explicit per-mod lists, derived from the item's rarity component, or recipe depth. This gets decided while writing the first Codex entries in Milestone 3.

**D5. Economy: decided 2026-12-21; built in Milestone 11 (2026-12-22).** Company level perks: +5% commission pay per level, with level = 1 + reputation/100 (max 10). Shop skill XP is capped at 500 a day.

| Topic | Decision |
|---|---|
| Company | **Its own system,** separate from FTB Teams: members with roles (owner, manager, worker), a Numismatics bank account, a level and reputation. A player can quest with one FTB team and work for a different company. |
| Money buys | **Items and supplies, skill XP** (capped, so training doesn't replace fighting and crafting), and **Common/low-tier Codex pages.** Rare and higher knowledge must still be found, crafted or earned. |
| Villagers | **Commissions and coin trades.** Villagers post orders on a Commission Board that pay coins, XP and reputation, and villager trades use Numismatics coins instead of emeralds. |
| Still open | Company level perks; prices and the XP purchase cap (tuning, Milestone 11). |

**D6. Food effects: decided 2026-12-22 (the recommended option, built in Milestone 7b).**
- **Recommended:** the Codex mod handles food effects in data files.
  - Temporary effects per food.
  - A permanent "Gourmet" bonus when a player first eats each new food, giving small attribute gains with diminishing returns.
  - Eating also gives activity XP to a cooking/survival skill.
- **Alternative:** a nutrition mod such as *Nutritional Balance* (NeoForge 1.21.1, updated Nov 2026), with the Codex mod adding the permanent part.

**D3. License.** `mod_license` is still `All Rights Reserved` (the MDK default). Choose before publishing anywhere: MIT, LGPL-3.0 or ARR.

---

## 3. Code layout

```
dev.codexforknowledge
├── CodexForKnowledge            common entry: registries, config, event wiring
├── CodexForKnowledgeClient      client entry (Dist.CLIENT only)
├── Config                       SERVER config (lockRecipes, ...)
├── registry/                    ModItems, ModBlocks, ModDataComponents, ModAttachments, ModCreativeTabs
├── knowledge/                   Knowledge (record+codec), KnowledgeManager (reload listener),
│                                PlayerKnowledge (attachment), CodexItem, RecipeLocks (queries)
├── mastery/                     ModMastery (per-namespace score), MasteryRanks, MasteryEvents
├── skills/                      SkillDef, SkillTreeManager, PlayerSkills, SkillEffects, SkillXpSources
├── network/                     payloads: SyncKnowledge, SyncSkills, SyncMastery, Learned (toast)
├── command/                     /codex learn|forget|list|mastery|skills (debug + quest rewards)
├── mixin/                       crafting-result gate (only where no event exists)
├── integration/
│   ├── emi/                     CodexEmiPlugin: hide locked recipes, "Learn from" info pages   (client)
│   ├── ftbquests/               CustomTaskEvent / CustomRewardEvent handlers
│   ├── apotheosis/              WorldTier.getTier(player) adapters
│   └── kubejs/                  bindings: Codex.learn(player, id), Codex.mastery(player, mod)
└── client/                      toasts, Codex reading screen, skills screen
```

Each integration loads only when its mod is present (`ModList.get().isLoaded("emi")`). Its classes are never touched otherwise. This matters: Create: Defensive crashed the pack by loading JEI classes without checking.

---

## 4. Data model

**Knowledge entry:** `data/<namespace>/codexforknowledge/knowledge/<id>.json`. Any namespace works, so the pack, datapacks or KubeJS can add entries.

```json
{
  "mod": "create",
  "tier": 1,
  "title": "codex.create.kinetics_basics",
  "recipes": ["create:crafting/kinetics/shaft", "create:crafting/kinetics/cogwheel"],
  "recipe_patterns": ["create:pressing/*"],
  "machines": ["create:mechanical_press"],
  "materials": ["integrateddynamics:menril_log"],
  "requires": ["codexforknowledge:create/andesite_alloy"],
  "mastery": 5
}
```

**Codex item:** a single item, `codexforknowledge:codex`, with a data component listing knowledge IDs. Variants ("Codex of Create I", a loose page) are the same item with different components. The item's name, colour and tier come from its first entry.

**Player data:** NeoForge *data attachments* on the player, serialized with codecs and copied on death:
- `PlayerKnowledge`: learned knowledge IDs, plus derived sets of unlocked recipe IDs and machine block IDs.
- `PlayerSkills`: points, levels per skill, use-XP per category.
- `PlayerMastery`: cached % per mod, recomputed when its inputs change.

The server is the source of truth. The client gets a full sync at login, then small updates, which it needs for EMI and the screens.

---

## 5. How a recipe stays locked (enforcement layers)

| Where the recipe runs | Gate | Notes |
|---|---|---|
| Player crafting grid (inventory, crafting table) | Clear the result slot when the matched recipe is locked for that player (mixin on the menu's result update) | Vanilla's `doLimitedCrafting` gamerule is an alternative, but only for recipe-book recipes |
| EMI | A recipe decorator (`EmiRegistry.addRecipeDecorator`) covers locked recipes with a "Locked" panel, checked every frame | Public API, instant. Removing recipes instead would need a full EMI reload (about 40 s in this pack) to undo (spike S1) |
| Create and other automated machines | **Machine knowledge**: placing or using a machine requires its entry (place/interact events) | Machines have no "crafting player", so gate the machine, not each recipe |
| Mod guides (Patchouli books, Create Ponder, Integrated Dynamics infobook) | Remove free starting books (mod configs), make the guide items craftable only from a Codex, gate Ponder's open key (spike) | Each mod's guide gets an inventory row in Milestone 9 |

Turn `Config.lockRecipes` off while building content, so everything stays visible.

---

## 6. Mastery

Per mod namespace: `mastery = 0.5 × knowledge learned / knowledge available + 0.3 × quests completed in that mod's chapter / total + 0.2 × milestone stats` (items crafted from the mod, machines placed). Each source is normalized to 0–1. Per-mod weights can be overridden in `data/<ns>/codexforknowledge/mastery/<mod>.json`.

| Rank | Novice | Apprentice | Journeyman | Expert | Master |
|---|---|---|---|---|---|
| Mastery | 0% | 25% | 50% | 75% | 100% |

FTB Quests hooks (verified in FTB Quests 2101.1.42):
- **Custom task** "Reach X% in mod Y": FTB Quests fires `CustomTaskEvent` when a custom task is set up. The handler gives it a checker that reads `PlayerMastery`.
- **Custom reward** (Codex book, skill points, mastery bonus): `CustomRewardEvent` passes the reward and `ServerPlayer`. The reward's tags carry the payload, such as `codex:skill_points:3`.
- Fallback with no code: FTB's built-in *command reward* calls `/codex learn @p <id>`.

---

## 7. Skills and paths

- **Points:** 1 skill point per N player levels spent at a Codex Desk, plus quest rewards.
- **Use-XP:** separate XP per category (Combat, Engineering, Exploration, Scholarship), earned by doing the activity, raises that category's level and its cap.
- **Skill tree** in JSON: `data/<ns>/codexforknowledge/skills/<id>.json` sets path, cost, max level, prerequisites and effects.
  - Effects are attribute modifiers, using vanilla and Apothic Attributes stats (crit chance, life steal, armor pierce, mining speed).
  - Effects can also be ability flags the mod checks.
- **Paths** are quest-book chapters (Warrior, Engineer, Explorer, Scholar) whose milestones grant bonus points. Nothing locks a player into one path; mix and match is the default.
- Modifiers use fixed IDs (`codexforknowledge:skill/<id>`). They're re-applied on login, respawn and dimension change, so they never stack twice.

**World tier link:** `WorldTier.getTier(player)` (Apotheosis 8.9.1; HAVEN, FRONTIER, ASCENT, SUMMIT, PINNACLE).
- It scales use-XP.
- Codex loot tier: Codex tier N drops only at tier N or higher.
- Quest hints: tier-specific advice.

---

## 8. Build plan, step by step

Each step ends with something you can run. `runClient` means the dev client (`./gradlew runClient`). "Pack test" means `tools/install_into_prism.sh` followed by launching the Prism instance.

### Milestone 0: Spikes (done 2026-12-21, see MILESTONE-0.md)
1. **S1 EMI live lock:** an EMI decorator masks one recipe, toggled by a debug command. *Done when:* the mask appears and disappears without relogging. Round 1 (remove + reload) failed; see MILESTONE-0.md.
2. **S2 AStages evaluation (decision D1):** in the Prism instance, add AStages and lock one Create machine and one crafting recipe behind a stage. Test it with EMI open and with a Create mechanical crafter. *Done when:* D1 is decided and written into this file.
3. **S3 FTB Quests custom task:** register a `CustomTaskEvent` handler that completes when the player holds a diamond. *Done when:* the quest ticks in the pack test.

### Milestone 1: Skeleton and conventions (done 2026-12-21)
1. Create the `registry/` classes and move the `DeferredRegister`s there.
2. Add a creative tab once the first item exists.
3. Add `/codex` with a `ping` subcommand (proves command registration on both run types).
4. Set up datagen providers (lang, item models, recipes, loot), and run `./gradlew runData`.
- *Done when:* `runClient` and `runServer` both start; `/codex ping` answers.
- *Result:* `registry/` (blocks, items with a placeholder Codex item, creative tab), `/codex ping`, datagen (English names, item model), and headless game tests (`./gradlew runGameTestServer`: Codex item registered, `/codex ping` answers) that also run in CI.

### Milestone 2: Player data and sync (done 2026-12-21)
1. `ModAttachments`: `PlayerKnowledge` with codec, `copyOnDeath()`.
2. Payloads: `SyncKnowledge` (full) sent on login and respawn.
3. Commands: `/codex learn|forget|list <player> <id>`.
- *Done when:* learning persists across relog and death, and the client log shows the synced set.
- *Result:*
  - NeoForge's built-in attachment sync (`AttachmentType.Builder.sync`) replaces a custom packet; `setData` saves and syncs.
  - Sync goes only to the owning player, and only to real clients: fake players (Create Deployers) and mock players are skipped.
  - Game tests cover learn/forget, save/load (relog), death copy and the commands.
  - In-game check: `/codexclient knowledge` prints the client's synced copy.

### Milestone 3: Knowledge definitions, Codex books, mod guides (done 2026-12-21)
1. A reload listener reads `codexforknowledge/knowledge/*.json` into `KnowledgeManager` with codec validation. Errors name the file.
2. A data component holds the Codex contents, and `CodexItem` handles use: learn its entries, play a toast, consume it.
3. Expand `recipe_patterns` against the `RecipeManager` after each reload, into a lookup set.
4. Two example entries in `src/main/resources/data/codexforknowledge/...`.
- *Done when:* `/give` a Codex in game, use it, and `/codex list` shows the entries.
- *Result:*
  - Knowledge entries are a **synced data-pack registry** (`data/<ns>/codexforknowledge/knowledge/*.json`), with tiers matching Apotheosis.
  - Entries can teach through a **Codex** (contents component, not consumed so it can be lent) or a mod's **own guide** (`taught_by`, including Patchouli books by id).
  - Learning follows prerequisite order. `recipe_patterns` expand through `KnowledgeIndex`.
  - The mod ships starter entries for the 5 guides found in the pack (each conditional on its mod being loaded). The creative tab lists one Codex per entry.
  - 11 game tests pass. Full-pack server: 7 entries loaded, 5 guides active.

### Milestone 4: Enforcement through AStages (D1) (done 2026-12-21)
0. Chapter locks (CHAPTERS.md): a mod-wide AStages restriction for every mod outside the current chapter; submodule Codices grant narrow intro stages.
1. Generate AStages restrictions from the knowledge entries: recipe restrictions for vanilla-type recipes, item restrictions with `showInRecipeViewer()` for machines.
2. Learning or forgetting an entry grants or revokes its stages, and the stages are re-checked on login.
3. Gametest or manual check: a locked recipe can't be crafted and a locked machine can't be placed, until the Codex is read.
- *Done when:* a locked recipe can't be crafted, even with a modified client, and reading the Codex unlocks it live.
- *Result:*
  - `integration/astages/AStagesCompat` registers on AStages' `AddRestrictionEvent(RELOAD_STARTED)`, or at server start on the first load.
  - Entry locks: machines become item locks that stay visible in EMI, can be carried and stored, and can't be placed or used. Vanilla-type recipes become recipe locks.
  - Chapter locks: mods of chapters above `currentChapter` (SERVER config, default 1) get a mod-wide item lock plus recipe locks. Taught items, taught recipes and guide items are exempt.
  - Stages (`codex.<ns>.<path>`) are granted silently on learn, removed on forget, and reconciled on login.
  - Chapters are a data-pack registry (`data/*/codexforknowledge/chapter/*.json`; Chapters 1–5 ship in the mod).
  - Test fixtures load only on the game-test server (`codexforknowledge:gametest_only` condition). `TestPlayers` creates mock players with negotiated channels.
  - 17 game tests pass. Full pack: 19 chapter mod locks, 41 recipe locks, the Integrated Dynamics guide exempt.

### Milestone 5: EMI integration and onboarding (done 2026-12-21)
1. The `CodexEmiPlugin` (client) masks locked recipes with a decorator naming the Codex that teaches them, and adds a "Learn from: <Codex>" info page per locked output. Nothing reloads when a `Learned` packet arrives; the mask reads the synced knowledge every frame.
2. Item tooltips (NeoForge `ItemTooltipEvent`, also live) add "Locked: Uncommon, Codex of …" to locked items, so the EMI item grid and search show the lock without a reload.
3. The pack ships `show-recipe-decorators: true` in `config/emi.css`. The sync tool copies it, since it's part of `config/`.
- *Done when:* EMI's recipe list updates as you learn, in the pack test with all 200 mods.
- *Result:*
  - `knowledge/LockRules` is the single lock definition used by both the server (AStages) and the client, so the hints match what's enforced.
  - The EMI decorator names the reason (tier + entry, or the chapter). Each entry with machines gets an EMI info page saying where to learn it. Locked items get tooltip lines everywhere, including EMI search.
  - The S1 spike code is removed.
  - **Onboarding:** first-join starter kits from data (`starter_kit/*.json`, server config `giveStarterKit`): a Field Notes book (how the Atlas, knowledge, locks, chapters and graves work), plus an Atlas and 16 empty maps when Map Atlases is installed.
  - **Atlas Curios slot:** the Codex mod defines a dedicated slot, and Map Atlases scans every curios slot, so the atlas keeps working there.
  - 21 game tests pass. Mock players now get unique names, because commands resolve players by name.

### Milestone 6: Mastery and the quest book (systems and Chapter One content done 2026-12-21; awaiting in-game checks)
1. `ModMastery` scoring with JSON weights, cached and recomputed when its inputs change.
2. FTB Quests task and reward handlers (from S3).
3. One sample chapter (Create, Novice to Apprentice) with hints and a Codex reward.
- *Done when:* finishing the sample chapter raises Create mastery and its rank shows in the quest book.
- *Result so far:*
  - `mastery/` scores each mod from knowledge, quests (tag `codex/mod/<mod>`) and distinct crafted items, rescaled over the sources a mod has. Ranks run Novice → Master.
  - `/codex mastery`.
  - FTB tags (docs/QUESTS.md): mastery and knows tasks; teach and book rewards.
  - 25 game tests pass.
  - Chapter One content (docs/CHAPTERS.md):
    - Getting Started, Create Core, all 18 submodules, the Mastery chapter (with the Chapter One goal) and the What's That Recipe bonus.
    - 22 chapters, 175 quests, 29 knowledge entries.
    - `tools/check_entries.py` checks every id against the pack's jars.

**Decision (2026-12-21): mastery completion is 80%.**
- Regular content (knowledge, quests and crafting) gives up to 80%. That rank is Master, and the mod counts as complete.
- The last 20% comes from quests tagged `codex/challenge/<mod>` (challenges and puzzles). Finishing them gives Grandmaster (100%).
- Rank thresholds: Novice 0, Apprentice 20, Journeyman 40, Expert 60, Master 80, Grandmaster 100.
- The crafting share needs a set number of distinct items, not all of them: the server config `masteryCraftingTarget` (default 32).

### Milestone 7: Skills
**Decisions (2026-12-21):**
- **Skills:** 7 activity skills (Combat, Mining, Smithing, Engineering, Farming & Cooking, Exploration, Scholarship), plus Death affinity (kills and deaths).
- **Active skills:** 2, earning +50% XP; changing them is free.
- **Scope:** classes are split into the next milestone. Milestone 7 builds skills, skill points, the skill screen, Death affinity and class hints.
- **Class roster** (hinted now, built next):
  - Blacksmith: Combat + Smithing
  - Engineer: Engineering + Scholarship
  - Explorer: Exploration + Combat
  - Artisan: Smithing + Farming & Cooking
  - Prospector: Mining + Engineering
  - Revenant: Death + Combat
- **Skill points come from skill levels** (and quest rewards). This replaces the older "player levels spent at a Codex Desk" idea.

1. `PlayerSkills`, a skill-tree reload listener, `SkillEffects`, and re-application on login, respawn and dimension change.
2. Use-XP sources: kills, blocks mined, Create machines placed, Codex read.
3. A minimal skills screen (client) with a keybind; spending sends a request payload the server validates.
- *Done when:* buying a crit-chance skill shows up in the Apothic Attributes stat screen and survives relog.
- *Result so far (2026-12-21):*
  - Code in `skills/`:
    - `PlayerSkills` attachment (synced to its owner, kept through death).
    - `Levels`: L to L+1 costs 50 + 25·L XP, capped at level 50. Each level gives 1 skill point.
    - `SkillXpSources` for every activity.
    - `SkillNode` and `PlayerClass` data registries.
    - `SkillEffects`: fixed-id transient modifiers, re-applied on login, respawn, dimension change and reload.
  - Content: 23 nodes (8 of them need Apothic Attributes) and 6 classes. Class hints appear at level 10 in both of a class's skills.
  - Skill screen on **K**: levels, XP bars, active stars, buyable nodes with tooltips.
  - Commands: `/codex skills [player] | buy | active | xp | reset`.
  - 32 game tests pass.

### Milestone 8: World tier link
1. Apotheosis adapter: XP multiplier and Codex loot tier condition.
- *Done when:* switching tier with Apotheosis's `/worldtier` command changes the XP rate and the loot.

### Milestone 9: Loot and guides
1. Global Loot Modifiers put Codex books into structure chests and some mob drops, by tier.
2. Guide inventory: for each mod's guide, record how it's normally obtained and how it gets gated.
- *Done when:* a fresh world gives no free guides, and Codex books turn up in loot.

### Milestone 10: Pack integration and release
1. KubeJS bindings, the quest chapters for each path, and configs in the Prism instance.
2. `tools/sync_from_prism.py`, then `tools/release_mod.sh`, then push.
3. Docker dev server smoke test, then join from a fresh client.
- *Done when:* a friend installs through the packwiz pre-launch command and joins the Docker server.

### Milestone 11: Economy and companies (after D5)
1. **Spike S4:** check the Numismatics API from code: read a player's bank balance, charge it, and pay into it. Decide whether to call it directly or go through Numismatics blocks (Vendors, Depositors).
2. Company data: founder, members, shared account (Numismatics), level and reputation. Commands: `/codex company create|invite|leave|info`.
3. Commissions: JSON-defined villager and NPC orders, plus a Commission Board block. Completing one pays coins, skill XP and reputation.
4. Shops for skill XP and supplies. Purchases charge the player's or company's account.
- *Done when:* a two-player company fills a villager commission, and both members see the payout and reputation.

### Milestone 7c: Classes (decided 2026-12-21)

**Unlocking.** The class hint appears when both class skills reach level 10. That opens the class's quest in a "Choose a Path" chapter, and finishing it unlocks the class. The player then picks it on the skill screen.

**Changing class** costs coins (default 1 crown). Skill-node points are refunded. Each class keeps its own tier, so switching back loses nothing.

**Multiclass.** Reaching Master (80%) in any mod opens a secondary class slot. The secondary class gives half the perks.

**Perks** are scaled by the class tier's multiplier:
- +25% XP on the class's two skills.
- Class-skill nodes cost 1 point less per rank (minimum 1).
- Exclusive class nodes.
- Class stats.

**Class tiers.** Classes have their own tiers (Common → Uncommon → Rare → Epic → Mythic; Sudo in Chapter Five).
- To tier up, a player needs that tier's **Class Codex** (a knowledge entry `class/<class>/<tier>`) and both class skills at **15 / 25 / 35 / 45**.
- **Multiplier:** Common 1×, Uncommon 1.25×, Rare 1.5×, Epic 2×, Mythic 3×.
- **Blueprints:** reaching a tier teaches that tier's class knowledge entries.

**Abilities.** Each class has one signature ability from Uncommon, which gets stronger at each tier. This is an exception to "abilities come from gear".
- Blacksmith, **Field Repair**: mends held gear over time.
- Engineer, **Efficient Builder**: a chance to keep Create-family blocks when placing them.
- Explorer, **Pathfinder**: extra speed while sprinting.
- Artisan, **Bountiful Harvest**: a chance for extra crop drops.
- Prospector, **Rich Veins**: a chance for extra ore drops.
- Revenant, **Cheat Death**: survives a fatal hit, then a cooldown.

Chapter One teaches classes up to Uncommon. Higher Class Codices come in later chapters (and as What's-that-Recipe and loot rolls).

**Result (2026-12-21):**
- Code in `skills/`:
  - `ClassData` attachment.
  - `Classes`: unlock, choose with price and refund, secondary slot, tier-ups, blueprints, perk scaling.
  - `ClassAbilities`: all 6 abilities.
  - Class nodes: `class` and `class_tier` on `SkillNode`.
- Content:
  - 24 Class Codices, `knowledge/class/<class>/<tier>` (mastery 0; random-Codex rewards skip them).
  - 12 class nodes and 6 classes, each with stats, an ability and blueprints.
  - Quests: `quests/15_choose_a_path.toml` (19 quests). What's That Recipe can roll Uncommon Class Codices.
- FTB tags: `codex/class_hint/…`, `codex/skill_level/<skill>/<n>`, `codex/class_tier/<tier>/…` tasks, and the `codex/class_unlock/…` reward.
- Classes screen (K → Classes) and `/codex class [player] | choose | unlock | tier`.
- Config: `classChangeItem`/`classChangeCount` (default 1 numismatics:crown) and `secondaryClassAlwaysOpen`.
- 37 game tests pass.

### Milestone 7b: Food effects (after D6)
1. Food effects defined in data files: temporary effects per food.
2. Permanent "Gourmet" bonuses for each new food a player eats.
3. Eating gives activity XP to a cooking/survival skill.
- *Done when:* eating a new food grants its temporary effect and a one-time permanent bonus that survives relog and death.

**Milestone 7b result (2026-12-22):**
- Code in `food/`:
  - `FoodEffect` data registry (`food_effect/*.json`, synced): items or a tag, priority, effects, `first_taste` modifiers.
  - `Gourmet`: buffs on every bite, plus first-taste rewards (+10 Farming & Cooking XP, a permanent bonus, progress toward the milestones).
- Milestones at 5/10/20/35/50/75/100 different foods give +1 heart each.
- 13 food effects: tags for candy, cookie, cooked meat, fish, soup, bread, berry, fruit, vegetable, pie and golden (+1 permanent heart per golden food); Create sweets; Confectionery hot chocolate.
- Food tooltips show the buff and "New food!". Command: `/codex gourmet [player]`.
- 40 game tests pass.

### Milestone 12: 1.0 release (the "fully working pack" finish line)
1. **Content (Chapter One, see CHAPTERS.md):**
   - Knowledge entries up to Uncommon for Create and the 20 Chapter One mods.
   - A quest chapter per class path plus the core mods.
   - Commissions and shop prices.
2. **Pack:** solarpunk resource and texture pass, configs (graves, AStages, EMI), low-end client profile, server tuning.
3. **Test:** a full playthrough from spawn to Pinnacle tier, a two-player Docker server session, and a fresh install by someone else through packwiz.
- *Done when:* a new player can install, join the server, and progress through every system without admin commands, and the release is tagged `v1.0.0`.

## 8b. Roadmap and estimate (as of 2026-12-21)

The pace so far: Milestones 0–3 took about one day of working sessions, including your in-game tests. Code is the faster part. **Content** (tiering ~200 mods, writing quests) and **your play-testing time** are what set the calendar.

| Checkpoint | Milestones | What works | Estimate from now |
|---|---|---|---|
| **Playable alpha** | 4, 5 | Codex unlocks enforced (AStages), EMI hints, guide books, graves; client + Docker server | 2–4 sessions (≈ 1 week) |
| **Feature-complete beta** | 6, 7, 7b, 8, 9, 11 | Mastery + quests, skills, classes, Death affinity, food, world tiers, loot, economy and companies | 8–14 sessions (≈ 3–5 weeks) |
| **1.0 release** | 10, 12 | All content, balance, multiplayer playtest, public install | + 3–8 weeks, depending on content scope |

**Total to 1.0: roughly 1.5–3 months** at a few sessions a week.

**Scope decision (2026-12-21): 1.0 = Chapter One.** Create plus 20 key mods, with quests and rewards up to Uncommon. Later chapter updates add Codices and recipes for advanced machines, energy and exploration (Rare, then Epic, then Mythic). See [CHAPTERS.md](CHAPTERS.md). This puts the realistic 1.0 estimate at the **lower end, about 1.5–2 months**.

## 8c. Survival feedback roadmap (decided 2026-12-24 and 25)

The first survival play produced a new direction. **The goal: every player crafts a unique build.** They specialize in a tech, an element, stats, abilities, affinities, skills and chip upgrades, and **what they spend their time on steers that build**. Order decided: foundations first.

**Milestone 13: survival round 1 (done, 1.0.0-beta.3, 2026-12-25)**
- Spawners can be moved and picked up by contraptions.
- Tree felling, staged: a "Timber!" quest (hand crank + saw), then the Timber farming node.
- Jetpacks and Clockware implants are reachable before brass.
- Silent Gear (Common / Uncommon / Rare).
- Xaero's Minimap and World Map replace Map Atlases.
- **Gadgets & Gizmos is blocked:** it needs powergrid 0.6.2, which needs TFMG 1.3. TFMG 1.3 is unreleased: the source is at 1.4.0-dev, Modrinth stops at 1.2.0, CurseForge doesn't list it, and its licence forbids AI use, so we don't build it. Revisit when TFMG 1.3 ships. Until then, Milestone 17 uses CC: Tweaked.

**Milestone 14: spawn books, activity-earned classes, affinities**
- **Two books at spawn:**
  - **The Codex Guide:** our own book, with detailed recipe pages and pictures, and the quest-book key.
  - **A physical quest book.**
  - Both upgrade by **tiers** (Common → … unlock chapters and pages) and **sockets** (gems for perks, Apotheosis style).
- **Classes earned by activity:**
  - Every class has class XP fed by its activities. Common opens automatically past a low bar, and the player picks a primary from the classes they've earned.
  - Higher tiers keep the Class Codex + skill-level rule (7c).
- **Affinities:**
  - **Tech affinities**, grown by using that tech: Kinetic (Create), Electric (New Age, Crafts & Additions), Arcane (enchanting), Logic (Integrated Dynamics), Nature (farming).
  - **Elemental affinities** using Apothic's elemental damage: fire, cold, lightning…
  - **Death** stays.
- **Decided 2026-12-25:**
  - **The Guide is a Patchouli book.**
  - **Quest book:** FTB Quests' item, with the quest key defaulting to **J**.
  - **Book tiers:** from Codex progress (learning Uncommon knowledge raises the Guide to Uncommon…).
  - **Sockets:** 1 at Common, +1 per tier.
- **Gems** (crafted, one per socket):
  - **Insight:** locked recipes show their ingredients.
  - **Scholar:** +10% Scholarship XP.
  - **Pathfinder:** points to the pinned quest's target on Xaero's map.
  - **Fortune:** better Codex loot odds.
  - **Awareness:** a heartbeat sound and screen pulse near hostiles. Higher tiers add a brief glow through walls and Xaero's mob radar.
  - **Ponder:** ponder any machine: its Codex entry, inputs and outputs, power and connections. Higher tiers add recipe chains.
  - **Crafting:**
    - Pocket crafting, and crafting straight from book recipes.
    - Ingredient saving and bonus XP.
    - At higher tiers, it pulls from the backpack and linked storage, and unlocks ways to automate crafting with CC: Tweaked and Integrated Dynamics.
  - **Title gems:** hold crafted titles (Milestone 19).
- **Common classes:** open automatically once both of a class's skills reach level 5.
- **Affinities:**
  - **Tech:** stats, better insight into how a machine or recipe works (tooltips and Ponder), and early access to some Create items.
  - **Elemental:** resistance to seasons and temperature (**Tough As Nails** added). At high levels, an aura helps nearby machines: blaze burners burn longer, and water wheels make a little more stress units (SU).
  - **Death:** unchanged.

**Milestone 14: built 2026-12-25 (1.0.0-beta.4).** All 54 game tests pass, and the full-pack server boots with the aura mixin applied to Create's water wheel and windmill. Your checks:
1. **New world:** you get the Codex Guide and the Quest Book. J opens quests.
2. **The Guide:** right-click it.
   - Check the 7 chapters and the workshop recipes.
   - Learn an Uncommon Codex: the guide shows Uncommon, "The Brass Age" opens, and it has 2 sockets.
3. **Gems:**
   - Craft a rough gem (amethyst + copper) and a few gems.
   - Sneak + right-click the guide to open the sockets screen, then socket one from your off hand.
   - Try Awareness (heartbeat near mobs), Insight (EMI ingredients), Crafting (Pocket craft), Pathfinder (pin a quest, then Find target), and Ponder (tooltips).
4. **Classes:** both of a class's skills at 5 earn it (`/codex skills xp @s combat 400` etc.).
5. **Affinities:**
   - Skills screen → Affinities.
   - Build with Create (Kinetic), dive and swim (Water), and dig deep (Earth).
   - `/codex affinities xp @s water 6000` reaches level 25: a nearby water wheel should give about 10% more SU (check with Engineer's Goggles).
6. **Tough As Nails:** temperature and thirst feel fair.

Your result (2026-12-25): checks 1–6 pass, with two requests, fixed in **1.0.0-beta.5**:
- **Search for keybinds and settings:** Controlling (search in Controls, plus conflict filter), Reese's Sodium Options (searchable video settings), IrisSearch (shader settings) and Config Search (search every mod's config from the Mods screen). All client-only.
- **Temperature you can read:** the Tough As Nails gauge now has its name above it (Icy, Cold, Neutral, Warm, Hot, with an arrow while it changes). The Guide's "Seasons and Temperature" page explains the gauge, thirst, the Thermometer and canteens.

Checks for beta.5:
1. Options → Controls → Key Binds: type in the search box (for example "quest").
2. Options → Video Settings: the Sodium screen has a search bar.
3. Mods (title screen or pause menu): Config Search's magnifier finds a setting across mods.
4. In survival: the temperature name shows above the gauge, and changes near fire or in snow.

**Milestone 15: shared passive tree (Path of Exile style)**
- One big web. Each class starts in its own region, and abilities are keystone nodes.
- Nodes are data files with a position and links. Adding, splitting or removing a node keeps the tree working and refunds points that no longer connect.
- Replaces the per-skill node lists. The 7 skills and affinities feed points.

**Milestone 15: built 2026-12-25 (1.0.0-beta.6).** 57/57 game tests pass; the full pack boots with all 44 nodes.
- **Layout:** the centre, with 8 skill regions around it (Farming at the top, then clockwise Smithing, Combat, Death, Exploration, Scholarship, Engineering, Mining). Each region starts with a notable node linked to the centre.
- **Crossroads:** 8 new small nodes, each linking the start nodes of two neighbouring regions (`skill_node/crossroads/`).
- **Classes:** each class has a notable node (Common) and a keystone (Uncommon) between its two skills' regions, linked to the outermost node of both. Class nodes are visible to everyone; you need the class to buy them.
- **Rule:** buy a node if it's a start node or linked to a node you own, plus its skill level and any `requires`.
- **Data:** `"pos": [x, y]`, `"links": [...]` (both ways), `"start": true`, `"kind": small|notable|keystone`. Links to missing nodes are ignored, so nodes can be added, split, moved or removed. On login and `/reload`, owned nodes that no longer exist or no longer connect are refunded (1 point per rank for removed nodes). Nodes without `pos` keep the old `requires` rule and are drawn past their region.
- **Points:** skill levels (1 each), plus 1 for every 5 levels of each affinity.
- **Screen:** Skills (K) → Passive Tree. Drag to pan, scroll to zoom, click to buy.

Your checks:
1. K → Passive Tree: the web shows, regions are labelled, and owned nodes are gold-edged.
2. Buy a start node, then a linked one; a node that isn't linked says "Not connected".
3. Class nodes of a class you don't have show a purple edge and say which class.
4. `/codex affinities xp @s water 2000` (about level 10): +2 points, once.
5. A world from before beta.6: any node bought without its new neighbour is refunded with a chat message.

**Milestone 16: the Chip (end of Chapter One)**
- Crafted from **every Chapter One guide book**, so players must collect and keep them all. It absorbs the books and keeps their bonuses.
- **Upgrades:**
  - Crafted modules: Create andesite and brass-age modules; advanced ones from Oritech.
  - Class-tier modules.
  - Codex and mastery progress, which upgrades the stored guide books.

**Milestone 16: built 2026-12-25 (1.0.0-beta.7).** 60/60 game tests pass.
- **The Chip:** craft a blank one (brass sheets, electron tubes, redstone, precision mechanism), then right-click each guide book onto it in your inventory (or the Chip onto the book). It keeps them, and they stay readable from it.
- **Books it needs:** the Codex Guide, the Quest Book, and every mod guide that teaches Common or Uncommon knowledge (`taught_by` in a knowledge entry, vanilla items excluded). Today: Apotheosis, Bonded, Create Enchantment Industry, Integrated Dynamics and Numismatics. A pack adds a book by adding a `taught_by`. Every guide has a recipe; the Codex Guide's is new (book + copper ingot).
- **Absorbing a book** teaches its knowledge, as reading it does. The Codex Guide brings its gems: the Chip becomes the socket holder (sneak + right-click).
- **Complete:** when it holds every book, a "Chapter One Complete" title, and the hidden advancement `codexforknowledge:chapter_one/chip`, which the new **The Chip** quest (after Foundations Laid) checks.
- **Modules** (right-click onto the Chip; they wake when it's complete): **Andesite** +1 socket; **Brass** +1 socket and gems work one guide tier higher; **Class** +50% class XP bonus. Oritech modules come with Chapter Two.
- **Kept on death:** the Chip leaves the inventory before drops and graves, and comes back on respawn.
- **Guide:** The Brass Age → The Chip.

Your checks:
1. Craft the Chip (or `/give @s codexforknowledge:chip`). Right-click it: the list of books, all Missing.
2. In your inventory, right-click the Codex Guide onto the Chip: it's absorbed and its gems show on the Chip's tooltip. Sneak + right-click the Chip opens the sockets.
3. Add the Quest Book and a mod guide; press Read on each in the Chip screen: each opens as normal.
4. Fill it (quest rewards or the guide recipes): the title shows and The Chip quest completes. Install an Andesite module: one more socket.
5. Die with the Chip: it comes back on respawn, not in the grave.

**Milestone 17: communications network and remote control**
- Quests encourage players to build a network so players and machines can talk, and machines can be used remotely (CC: Tweaked modems and pocket computers, Create Radiologistics, CC Redstone Link).
- Later, the Chip links remotely to Create, Integrated Dynamics, drawers and Sophisticated Storage, and controls a company's machines.

**Milestone 17: built 2026-12-25 (1.0.0-beta.8).** 62/62 game tests pass; the full pack boots.
- **Submodule 19, "CC: Tweaked & Radio: The Network"** (quest chapter `sub_network`): redstone links → Codex: The Network → computer and monitor → wireless modems and a pocket computer → the CC redstone link bridge; side quests for the Link Tablet and Radiologistics' antenna and transmitter; then Remote Control with the Chip.
- **Knowledge `computercraft/network` (Uncommon):** opens basic CC: Tweaked (computer, monitor, cables, wired and wireless modems, disk drive and disks, speaker, printer, redstone relay, pocket computer with modem or speaker upgrades) and the CC redstone link bridge. The rest of CC: Tweaked (advanced computers, turtles, ender modem) stays Chapter Two.
- **Chip Network module** (wireless modem, brass sheets, electron tube): sneak + right-click blocks with a complete Chip to link up to 8. Chip → **Links** shows each one live: block, position, on/off, Create speed or overstressed, items, fluid, FE, redstone. Levers toggle and buttons press from the list.
- **Relays:** a linked machine is reachable when its chunk is loaded and a block in `#codexforknowledge:network_relays` (wireless modems, Radiologistics antenna and transmitter, the redstone link bridge) is within 8 blocks. Another dimension needs `#codexforknowledge:network_relays_interdimensional` (the ender modem, Chapter Two).
- The first remote flip grants `codexforknowledge:network/remote_control` (the Remote Control quest).
- Not yet: company-shared links and remote storage access (Chapter Two, with Integrated Dynamics and Sophisticated Storage).

Your checks:
1. Quest book → "CC: Tweaked & Radio: The Network": craft 2 redstone links, read the Codex, then a computer and monitor are craftable (advanced computers stay locked).
2. Craft a Network module and put it in your complete Chip; the Chip screen's Links button lights up.
3. Sneak + right-click a lever with the Chip: "Linked Lever (1 / 8)". In Links it says No signal; place a wireless modem within 8 blocks and it shows Off with a Toggle button.
4. Toggle it from far away (loaded chunks): the lever flips, and the Remote Control quest completes.
5. Link a Create machine and a chest: Links shows RPM (or Overstressed) and items.

**Release decision (2026-12-25):** the first official release, **1.0.0**, is Chapter One plus the playable opening of Chapter Two, so friends can play through Chapter One and keep going for a while. Shipped to the `playtest` branch on 2026-12-26. Cybernetics and relic classes move after the release (now Milestones 19 and 20); friends get them through auto-update.

**Milestone 18: Chapter Two opening (built 2026-12-25, 1.0.0)** 64/64 game tests pass.
- **The gate:** completing the Chip opens Chapter Two **for that player only** (AStages stage `codex.chapter.2`, granted when `codexforknowledge:chapter_one/chip` completes, and again on login for Chips completed earlier). The Chip's title subtitle says "Chapter Two: Industry is open", and a chat line explains it. Locked Chapter Two items say "Complete the Chip to open Chapter Two".
- **Chapter Two mods:** Oritech (+ Oritech Things), TFMG, the rest of Integrated Dynamics (Terminals, Tunnels, Crafting) and CC: Tweaked. Create Nuclear, Create Nuclear Tech, Powergrid and Integrated Scripting moved to Chapter Three.
- **Rare Codices** (opening, taught by quests): `oritech/first_machines` (pulverizer, powered furnace, foundry, basic generator, charger, assembler, centrifuge, fragment forge, energy storage, pipes, pump, tank, machine core 1, speed and efficiency addons), `tfmg/steel` (coke oven, blast furnace parts, fireproof bricks, casting basin, firebox, steel mechanism), `integrateddynamics/logic` (logic programmer, variable store, materializer, proxy, delay, inventory reader, redstone writer, item and fluid importers and exporters), `integrateddynamics/autocrafting` (crafting interface, crafting writer, crafting job terminal), `computercraft/advanced` (advanced computer and monitor, turtles, ender modem, advanced pocket computer).
- **Epic Codices that keep the rest locked** (no quest teaches them yet; Chapter Three): `oritech/heavy_industry` (laser arm, deep drill, atomic forge, accelerator, reactor, nukes, exo armor, augment stations, the bigger generators…) and `tfmg/petrochemicals` (pumpjack, distillation, engines, TFMG electricity, weapons).
- **Quests:** a new **Chapter Two: Industry** folder: Industry Opens (needs The Chip), then Oritech: First Machines (6), TFMG: Steel (5), Integrated Dynamics: Logic & Autocrafting (6), CC: Tweaked: Advanced Computing (5), and the **Industrialist** goal.
- **Chip Industry module** (Oritech motor, steel, machine core, battery): +1 gem socket, and the Network module links up to 16 machines.
- **Codex loot:** a player with Chapter Two open can find Chapter Two Codices.
- **Guide:** new category "Chapter Two: Industry" (opens with the Chip).
- **Server fix:** Integrated REST's web API (`startApi`) is now off. It listened on port 3000 on every network interface with no login, and a taken port stopped the server right after start (this also hit the Milestone 17 boot test).
- Mastery note: the new Rare entries count toward Integrated Dynamics and CC: Tweaked mastery, so their higher ranks now reach into Chapter Two.

Your checks:
1. Complete a Chip (or `/advancement grant @s only codexforknowledge:chapter_one/chip`): the title's subtitle and a chat line say Chapter Two is open. Oritech items stop saying "Locked until Chapter 2".
2. A second player without a Chip still sees Chapter Two locked.
3. Quest book → Chapter Two: Industry: Industry Opens completes; each chapter's first quest gives a Rare Codex; reading it opens its machines; the guide shows Rare and one more socket.
4. A Heavy Industry machine (e.g. `oritech:laser_arm_block`) stays locked, naming the Epic Codex.
5. Craft the Industry module and put it in the Chip: one more socket, and Links says "Up to 16 links".

**Milestone 19: cybernetics and implants (after 1.0.0)**
- Cybernetics fit the armor slots (mix and match like vanilla pieces, set synergy by use case) and are upgraded with Oritech.
- Clockware implants synergize with them.
- Netherite implants.
- Smithing trims and templates work on both.

**Milestone 20: relic classes and rituals (after 1.0.0)**
- Luck, Lootr and Artifacts feed **relic classes** (e.g. Relic Hunter, Luckbringer).
- Finding and mastering relics grants **titles**: stats and buffs that also benefit the holder's class.
- Later, relics are ritual ingredients for Mythic and the Sudo/root tier.

---

## 9. Risks

| Risk | Impact | Mitigation |
|---|---|---|
| Masked recipes still show in EMI lists and searches | Players see that a recipe exists, but not its contents | Intended as a hint. Hiding locked outputs from the item list is a later, optional step that needs EMI's reload |
| Mods that load other mods' classes without checking (Create: Defensive → JEI) | Crashes when a mod is removed | Guard every integration with `isLoaded`; keep JEI installed |
| Automated machines can't be gated per recipe | Players could bypass a Codex through automation | Gate machines, not their recipes (Section 5) |
| Laptop resources (UHD 620, 3 GB heap) | Dev client plus full pack is heavy | Iterate in `runClient`; run full-pack tests less often; keep shaders off |
| Content volume (thousands of recipes across 200 mods) | Writing every Codex entry by hand doesn't scale | Pattern entries (`create:pressing/*`) and per-mod tier templates; generate the first drafts from recipe dumps |
