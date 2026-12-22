# 1.0.0-beta.2: what to check

Milestones 8–12 were built overnight (2026-12-22). For each milestone below:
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
