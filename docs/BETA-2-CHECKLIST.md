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
2. Raise your world tier with Apotheosis's world-tier screen or `/apoth world_tier set`. Run `/codex skills` again; it should show the new multiplier. Then mine some stone: the XP per block should rise.
