# 1.0.0-beta.2: overnight build, and what to check

Built overnight on 2026-12-22: **Milestones 8, 9, 11, 10 and 12**. Chapter One is now feature-complete for the beta. This is the single note to work through; we'll refine it together into 1.0.0.

## Where things are

- **Git:** `main` is tagged **`v1.0.0-beta.2`** and pushed to `origin` with the milestone branches. Each milestone also has its own branch and merge commit.
- **Your instance:** it has the beta.2 mod jar, the regenerated quests (24 chapters, 199 quests) and the configs. Restart Prism before playing.
- **Packages:** in `dist/`, `CodexForKnowledge-1.0.0-beta.2-client.mrpack` and `CodexForKnowledge-1.0.0-beta.2-server.zip`. They're not in git.
- **Tests:** 47 game tests pass. The full pack was verified on a local server and in Docker.
- **GitHub Pages:** the "Publish pack" workflow is now **manual only**, as you asked. Your earlier push of `main` may have triggered it once, so check *Settings → Pages* if you don't want it live yet.

## Fastest way through (about 1 hour)

1. Restart Prism and make a **new survival world** (cheats on, for the commands below).
2. Work through each milestone's **You** list below, in order: 8, 9, 11, then 10.
3. Then the **two-player session** (Milestone 10, step 2) and the **playthrough** (Milestone 12).
4. Write down anything that feels off: numbers, texts, layouts. Those are what the refinement pass is for.

Each milestone below has three parts:
- **Built:** what changed.
- **Verified by me:** what I tested here (automated tests and a full-pack server).
- **You:** what needs your eyes or a player test.

Commands assume you're an operator in a test world.

## Milestone 8: world-tier link

**Built:**
- **XP scaling:** Apotheosis world tiers scale all skill XP: Haven ×1, Frontier ×1.25, Ascent ×1.5, Summit ×1.75, Pinnacle ×2. Set by `worldTierXpMultipliers` in the server config.
- **Codex loot cap:** the world tier caps which Codex tiers can drop: Haven Uncommon, Frontier Rare, Ascent Epic, Summit and Pinnacle Mythic. Sudo never drops. Milestone 9's loot uses this.
- **Loot condition:** a new `codexforknowledge:world_tier` condition (`{"min": "frontier"}`) that datapacks can use.
- **`/codex skills`:** now shows your world tier, its XP multiplier and the Codex loot cap.

**Verified by me:** 42 game tests pass, including XP ×1.5 at Ascent and the condition parsing.

**You:**
1. Run `/codex skills`. The header line should show `World tier: haven (skill XP ×1.00, Codex loot up to Uncommon)`.
2. Raise your world tier with `/apoth set_world_tier` (tab-complete the tier and player) or Apotheosis's world-tier screen. Run `/codex skills` again; it should show the new multiplier. Then mine some stone: the XP per block should rise.

## Milestone 9: loot and guides

**Built:**
- **Codex loot:** 12% of structure chests and 1% of hostile mobs killed by a player drop a Codex book.
  - Tier odds: Uncommon 60 / Rare 25 / Epic 10 / Mythic 5, never above your world tier's cap.
  - It picks knowledge you don't have yet, and never a mod from an unreleased chapter.
  - Tuning lives in `data/codexforknowledge/loot_modifiers/`.
- **No free guides on a fresh world:** Integrated Dynamics' guide was handed to every player on first spawn. That's off now (`obtainOnSpawn = false`), so its submodule quest gives it.
- **Docs:** [GUIDES.md](GUIDES.md) lists how each guide is obtained. It also fixes the Bonded row: Bonded's guide is a Patchouli book.

**Verified by me:**
- 44 game tests pass: the tier cap holds, unknown entries come first, and the loot-modifier file parses.
- On the full pack, 300 dungeon-chest rolls gave **29 Codices** (12% expected). That's within normal variation.

**You:**
1. **New world:** you should not receive the Integrated Dynamics guide on spawn.
2. **Chests:** open 10–15 structure chests, or run `/loot give @s loot minecraft:chests/simple_dungeon` a few dozen times. About 1 in 8 should contain a Codex, at Uncommon only while you're at Haven tier.
3. **Higher tier:** at Frontier (`/apoth set_world_tier`), Rare Codices should start to appear.
4. **Mob drops:** kill hostile mobs for a while. A Codex should drop roughly once per 100 kills.

## Milestone 11: economy and companies

**Built:**
- **Money is your Numismatics bank account,** in spurs. The mod calls Numismatics' bank API directly (spike S4) and has no hard dependency on it.
- **Commission Board** (crafted from planks, paper and Andesite Alloy). Right-click it for two tabs:
  - **Commissions:** 3 orders a day, the same for everyone; there are 12 in the pool. Delivering one takes the items and pays coins, skill XP and company reputation. Each order can be delivered once per day.
  - **Shop:** bread, torches, iron, Andesite Alloy; 100 XP for any of the 8 skills (at most 500 skill XP per day); and an Uncommon Codex you don't know yet for 1 crown. Everything is paid from your bank account.
- **Companies:**
  - `/codex company create <name>`; the founder sends `invite <player>`, and the invited player sends `join <name>`.
  - Also `leave`, `info`, `list`. Any member can `deposit <spurs>`; only the founder can `withdraw <spurs>`.
  - Commission pay goes to the company account. Reputation raises the company level (1 per 100 reputation, max 10), and each level adds +5% to commission pay.
  - When the founder leaves, the next member becomes founder. When the last member leaves, the company closes and its balance goes to that player.
- **Commands:** `/codex bank`, `/codex commissions [deliver <id>]`, `/codex shop [buy <id>]`.
- **Quests:** a new chapter, "Commerce: Commissions & Companies" (5 quests).
- **Server config:** `commissionsPerDay` (3) and `shopSkillXpPerDay` (500).

**Verified by me:**
- 47 game tests pass: deliveries (items taken, paid once a day, XP), the full company lifecycle with pay going to the company and its level bonus, and shop charging with the XP cap.
- On the full pack, the Numismatics bank hooked up ("Economy: using Numismatics bank accounts"). 12 commissions, 13 offers, and 24 chapters / 199 quests loaded with no missing items.

**You** (these use real Numismatics money, which the tests couldn't):
1. **Board and money:** craft and place a Commission Board, then right-click it. Your bank balance should show at the top right. Get some coins and put them in your bank at a Bank Terminal (or have an operator give you coins), then check `/codex bank`.
2. **Deliver:** carry the items for one of today's orders and click **Deliver**. The items should go, the pay should reach your bank, and the button should change to "Delivered ✔".
3. **Shop:** buy bread and some skill XP. Your balance should drop; after 500 XP the shop should refuse more for the day.
4. **New day:** sleep or `/time add 24000`. The orders should change.
5. **Two players:** create a company, invite the second player, and have them join. Deliver an order as the second player: the pay should land in the company account (`/codex company info`), and only the founder can withdraw.
6. **Look:** the board texture and the screen layout.

## Milestone 10: pack integration and release prep

**Built:**
- **Version:** 1.0.0-beta.2, for both the mod and the pack.
- **Pack fixes in `tools/sync_from_prism.py`:**
  - CurseForge entries had `url = ''`, which made packwiz-installer fail outright, so a fresh install or a Docker server could not download the pack at all. Fixed.
  - Metadata is now always checked against the jar's hash. Stale metadata is replaced by the jar's Modrinth download, found by exact hash.
  - Config backups (`*.bak`) are no longer shipped.
- **Configs:** Integrated Dynamics' free guide on spawn is off (from Milestone 9).
- **Packages** in `dist/`:
  - `CodexForKnowledge-1.0.0-beta.2-client.mrpack` (10 MB; import into Prism; mods download on import)
  - `CodexForKnowledge-1.0.0-beta.2-server.zip` (336 MB; 179 server mods; 29 client-only mods left out)
  - `…-sides.txt`, the client-only list

**Verified by me:**
- **Docker server from the packwiz pack**, with `docker-compose.yml`, `EULA=TRUE` set for this local test only, and a 3 GB heap. From an empty data folder it installed the pack (179 mods), started in 30 s and reported healthy. All 53 knowledge entries, 35 skill nodes, 6 classes, 13 food effects, 12 commissions, 13 shop offers and 199 quests loaded, and the Numismatics bank was hooked up.
  - One finding: on this NixOS machine the container couldn't reach the host's port 8080 over Docker's bridge network (the firewall), so I used host networking for the test. Your real server pulls the pack from GitHub Pages and isn't affected.
- **Fresh client install** with the official packwiz-installer-bootstrap, headless: all 522 files downloaded with exit code 0. The 208 mods match your instance exactly, plus 21 resource packs and 6 shader packs.

**You:**
1. **Import the client:** in Prism, *Add Instance → Import* `dist/CodexForKnowledge-1.0.0-beta.2-client.mrpack`. Give it 3 GB, launch, and create a world.
2. **Two-player test:** start the Docker server for real. Copy `server/.env.example` to `.env`, set `EULA=TRUE` yourself, and set `PACKWIZ_URL` to your GitHub Pages URL once Pages is on (see the end of this note). Run `docker compose up -d`, then join with two clients and run the Milestone 11 company test.
3. **KubeJS bindings** from the blueprint (`Codex.learn` and the like) are **not** built. Everything is reachable through commands and quest tags. Tell me if you want scripts to call the mod directly.


## Milestone 12: 1.0.0-beta.2 release

**Built:**
- Tag `v1.0.0-beta.2`, pushed with all branches.
- This note.
- The release packages (Milestone 10).

**Balance (first pass, by numbers; your play test decides):**
- **Money:** a day of 3 commissions pays about 100–250 spurs (2–4 cogs). An Uncommon Codex costs 1 crown (512 spurs), so roughly one every 3–4 days from commissions alone. Loot and quests also give Codices, so the shop is a top-up, not the main route.
- **Skill XP:** bought XP is capped at 500 a day, about one level at level 10 and under a third of a level at level 30. Fighting and crafting stay the main route, as designed.
- **Codex loot:** 12% of chests and 1% of hostile kills, capped by world tier, so Rare starts at Frontier.
- **Class tiers:** Uncommon needs both class skills at 15. That's about 4,000 XP per skill, a few play sessions per class.

**You: the 1.0 playthrough** (the 1.0 "done when"; doesn't need to be in one sitting):
1. **Spawn to Create:** a new world, then Getting Started into Create Core. Check that locks, Codices and EMI padlocks feel right.
2. **Submodules:** do at least 3 submodules. Note which feel too long or too short.
3. **Skills and class:** pick a class at the hint, then reach Uncommon.
4. **Economy:** deliver commissions on several days and buy one Codex.
5. **World tier:** raise to Frontier and check that loot and XP feel better but fair.
6. **Two-player session:** on the Docker server, form a company and play together.

## Not built (decide in the refinement pass)

- **KubeJS bindings** (`Codex.learn(...)` for scripts). Commands and quest tags cover everything today.
- **World-tier quest hints** (tier-specific advice in quests). The world tier currently affects XP and loot only.
- **Villager commissions:** commissions come from the Commission Board block. Villagers don't hand out orders themselves.
- **Rare+ Class Codices and Chapter Two content:** these come with the next chapter. In Chapter One, Rare+ Class Codices come only from loot or What's That Recipe.

## Fixed along the way

- **Fresh installs were broken.** CurseForge mods had an empty URL in their packwiz files, so packwiz-installer failed before downloading anything (players and the Docker server). Fixed in the sync tool, and verified with a real fresh install.
- **Docker on this NixOS machine:** the firewall blocks containers from reaching the host. Only the local test needed a workaround; a real server reads from GitHub Pages.
